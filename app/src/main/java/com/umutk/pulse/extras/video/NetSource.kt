package com.umutk.pulse.extras.video

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.media3.common.C
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.share.DiskShare
import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.umutk.pulse.files.remote.Conn
import com.umutk.pulse.files.remote.ConnStore
import com.umutk.pulse.files.remote.RKind
import com.umutk.pulse.files.remote.REntry
import com.umutk.pulse.files.remote.openFs
import com.umutk.pulse.tr
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.EnumSet
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager

/*
 * Videos on the servers saved in Files (SMB, FTP / FTPS, SFTP, WebDAV), played from any position without downloading them first. The
 * address of such a video is pnet://<connection id>/<path>?s=<size>. Files' own classes list the folders; reading from the middle of a
 * file, which playing needs, is done here with the same libraries and the same saved logins and pinned keys.
 */
internal object NetVideo {
    const val SCHEME = "pnet"
    val KINDS = setOf(RKind.SMB, RKind.FTP, RKind.FTPS, RKind.SFTP, RKind.DAV)

    fun uriOf(c: Conn, e: REntry): Uri = Uri.Builder().scheme(SCHEME).authority(c.id).path(e.path).appendQueryParameter("s", e.size.toString()).build()
    fun isNet(u: Uri) = u.scheme == SCHEME
    fun sizeOf(u: Uri): Long = u.getQueryParameter("s")?.toLongOrNull() ?: -1L

    /** The subtitle files lying beside a video that was picked from a server's folder. */
    val beside = ConcurrentHashMap<String, List<REntry>>()

    fun conn(ctx: Context, id: String?): Conn = ConnStore.all(ctx).firstOrNull { it.id == id }
        ?: throw IOException(tr("This server is no longer saved", "Bu sunucu artık kayıtlı değil"))

    /** Downloads a small file of a server (a subtitle) into the cache; null when it cannot be read. Network work. */
    fun fetch(ctx: Context, connId: String?, e: REntry): File? = runCatching {
        val c = conn(ctx, connId)
        val out = File(ctx.cacheDir, "netsub_" + (e.path.hashCode().toLong() and 0xffffffffL) + "." + e.name.substringAfterLast('.', "srt"))
        openFs(ctx, c) { ConnStore.put(ctx, it) }.use { fs -> out.outputStream().use { fs.read(e, it) } }
        out
    }.getOrNull()

    /** A stream of the file of [u] that starts [offset] bytes in. Closing it frees what it holds. Network work. */
    fun open(ctx: Context, u: Uri, offset: Long): InputStream {
        val c = conn(ctx, u.authority)
        val path = u.path ?: throw IOException("path")
        return when (c.k) {
            RKind.SMB -> smb(c, path, offset)
            RKind.SFTP -> sftp(c, path, offset)
            RKind.FTP, RKind.FTPS -> ftp(c, path, offset)
            RKind.DAV -> dav(c, path, offset)
            else -> throw IOException(tr("This kind of connection cannot play videos", "Bu bağlantı türünden video oynatılamaz"))
        }
    }

    // ---- SMB ----
    private val smbClient by lazy { SMBClient(SmbConfig.builder().withTimeout(30, TimeUnit.SECONDS).withSoTimeout(60, TimeUnit.SECONDS).build()) }
    private val shares = HashMap<Conn, DiskShare>()

    private fun share(c: Conn): DiskShare = synchronized(shares) {
        shares[c]?.takeIf { it.isConnected } ?: connectShare(c)
    }

    private fun connectShare(c: Conn): DiskShare {
        val name = c.path.trim('/', '\\').substringBefore('/').substringBefore('\\')
        val cn = smbClient.connect(c.host, if (c.port > 0) c.port else 445)
        val dom = if (c.user.contains('\\')) c.user.substringBefore('\\') else null
        val user = c.user.substringAfter('\\')
        val auth = if (user.isBlank()) AuthenticationContext.guest() else AuthenticationContext(user, c.secret.toCharArray(), dom)
        val d = cn.authenticate(auth).connectShare(name) as? DiskShare ?: throw IOException(tr("$name is not a folder share", "$name bir klasör paylaşımı değil"))
        shares[c] = d
        return d
    }

    private fun smb(c: Conn, path: String, offset: Long): InputStream {
        val f = share(c).openFile(path.trim('/').replace('/', '\\'), EnumSet.of(AccessMask.GENERIC_READ), null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN, null)
        return object : InputStream() {
            private var at = offset
            override fun read(): Int { val one = ByteArray(1); return if (read(one, 0, 1) < 1) -1 else one[0].toInt() and 0xff }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val n = f.read(b, at, off, len)
                if (n > 0) at += n
                return n
            }
            override fun close() { runCatching { f.close() } }
        }
    }

    // ---- SFTP ----
    private val sessions = HashMap<Conn, Session>()

    private fun session(c: Conn): Session = synchronized(sessions) {
        sessions[c]?.takeIf { it.isConnected } ?: connectSession(c)
    }

    private fun connectSession(c: Conn): Session {
        val jsch = JSch()
        val key = c.extraJson().optString("key")
        if (key.isNotBlank()) jsch.addIdentity("pulse", key.toByteArray(), null, c.secret.takeIf { it.isNotEmpty() }?.toByteArray())
        val s = jsch.getSession(c.user.ifBlank { "root" }, c.host, if (c.port > 0) c.port else 22)
        if (key.isBlank()) s.setPassword(c.secret)
        s.setConfig("StrictHostKeyChecking", "no")
        s.setConfig("PreferredAuthentications", "publickey,keyboard-interactive,password")
        s.setServerAliveInterval(20_000)
        s.connect(15_000)
        val fp = s.hostKey?.getFingerPrint(jsch).orEmpty()
        val known = c.extraJson().optString("hostkey")
        // the folder list learnt the server's key: another key now means another server
        if (known.isNotEmpty() && fp.isNotEmpty() && known != fp) { s.disconnect(); throw IOException(tr("The server's key has changed", "Sunucunun anahtarı değişti")) }
        sessions[c] = s
        return s
    }

    private fun sftp(c: Conn, path: String, offset: Long): InputStream {
        val ch = session(c).openChannel("sftp") as ChannelSftp
        ch.connect(15_000)
        val raw = ch.get(path, null, offset)
        return object : FilterInputStream(raw) {
            override fun close() { runCatching { ch.disconnect() } }
        }
    }

    // ---- FTP / FTPS ----
    private fun tlsContext(c: Conn): SSLContext {
        val tm = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val cert = chain?.firstOrNull() ?: throw java.security.cert.CertificateException("no certificate")
                val fp = MessageDigest.getInstance("SHA-256").digest(cert.encoded).joinToString(":") { "%02X".format(it) }
                // pinned by Files the first time the folder was listed
                if (c.extraJson().optString("cert") != fp) throw java.security.cert.CertificateException(tr("The server's certificate is not the saved one", "Sunucunun sertifikası kayıtlı olan değil"))
            }
        }
        return SSLContext.getInstance("TLS").also { it.init(null, arrayOf(tm), null) }
    }

    private fun ftp(c: Conn, path: String, offset: Long): InputStream {
        val tls = c.k == RKind.FTPS
        val factory = if (tls) tlsContext(c).socketFactory else null
        var ctl = Socket()
        var data: Socket? = null
        try {
            ctl.connect(InetSocketAddress(c.host, if (c.port > 0) c.port else 21), 15_000); ctl.soTimeout = 30_000
            var rd = BufferedReader(InputStreamReader(ctl.getInputStream(), Charsets.UTF_8))
            var wr = OutputStreamWriter(ctl.getOutputStream(), Charsets.UTF_8)
            fun reply(): Pair<Int, String> {
                var line = rd.readLine() ?: throw IOException(tr("The server closed the connection", "Sunucu bağlantıyı kapattı"))
                if (line.length > 3 && line[3] == '-') {
                    val code = line.substring(0, 3)
                    while (true) { line = rd.readLine() ?: break; if (line.startsWith("$code ")) break }
                }
                return (line.take(3).toIntOrNull() ?: 0) to line
            }
            fun cmd(s: String): Pair<Int, String> { wr.write(s + "\r\n"); wr.flush(); return reply() }
            fun ok(s: String, good: Int): String { val (k, m) = cmd(s); if (k / 100 != good) throw IOException(m); return m }
            reply().let { (k, m) -> if (k / 100 != 2) throw IOException(m) }
            if (factory != null) {
                ok("AUTH TLS", 2)
                val ss = factory.createSocket(ctl, c.host, ctl.port, true) as SSLSocket
                ss.startHandshake(); ctl = ss
                rd = BufferedReader(InputStreamReader(ss.getInputStream(), Charsets.UTF_8))
                wr = OutputStreamWriter(ss.getOutputStream(), Charsets.UTF_8)
            }
            val (u, um) = cmd("USER " + c.user.ifBlank { "anonymous" })
            if (u / 100 == 3) ok("PASS " + c.secret.ifBlank { if (c.user.isBlank()) "pulse@" else "" }, 2) else if (u / 100 != 2) throw IOException(um)
            if (tls) { ok("PBSZ 0", 2); ok("PROT P", 2) }
            runCatching { cmd("OPTS UTF8 ON") }
            ok("TYPE I", 2)
            val (ek, em) = cmd("EPSV")
            val port = (if (ek == 229) Regex("\\(\\|\\|\\|(\\d+)\\|\\)").find(em)?.groupValues?.get(1)?.toInt() else null) ?: run {
                val pm = ok("PASV", 2)
                val n = Regex("(\\d+),(\\d+),(\\d+),(\\d+),(\\d+),(\\d+)").find(pm)?.groupValues ?: throw IOException(pm)
                n[5].toInt() * 256 + n[6].toInt()
            }
            var d = Socket().also { data = it }
            d.connect(InetSocketAddress(c.host, port), 15_000); d.soTimeout = 60_000
            if (factory != null) d = (factory.createSocket(d, c.host, port, true) as SSLSocket).also { it.useClientMode = true; data = it }
            if (offset > 0) ok("REST $offset", 3)
            val (rk, rm) = cmd("RETR $path")
            if (rk / 100 != 1) throw IOException(rm)
            (d as? SSLSocket)?.startHandshake()
            val control = ctl
            val channel = d
            return object : FilterInputStream(channel.getInputStream()) {
                override fun close() { runCatching { channel.close() }; runCatching { control.close() } }
            }
        } catch (t: Throwable) {
            runCatching { data?.close() }; runCatching { ctl.close() }
            throw t
        }
    }

    // ---- WebDAV ----
    private val http by lazy { OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build() }

    private fun dav(c: Conn, path: String, offset: Long): InputStream {
        val base = c.host.trim().let { if (it.startsWith("http")) it else "https://$it" }.trimEnd('/')
        val url = base + path.split('/').joinToString("/") { if (it.isEmpty()) it else URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        val req = Request.Builder().url(url)
        if (c.user.isNotBlank()) req.header("Authorization", Credentials.basic(c.user, c.secret, Charsets.UTF_8))
        if (offset > 0) req.header("Range", "bytes=$offset-")
        val res = http.newCall(req.build()).execute()
        if (!res.isSuccessful) { res.close(); throw IOException("HTTP ${res.code}") }
        val body = res.body ?: run { res.close(); throw IOException("empty") }
        val stream = body.byteStream()
        // a server that ignores the range sends the whole file: the bytes before the position are passed over
        if (offset > 0 && res.code != 206) {
            var left = offset
            val waste = ByteArray(1 shl 16)
            while (left > 0) { val n = stream.read(waste, 0, minOf(left, waste.size.toLong()).toInt()); if (n < 0) break; left -= n }
        }
        return object : FilterInputStream(stream) {
            override fun close() { runCatching { res.close() } }
        }
    }

    /** A short stable id for a path, used in names of files and addresses. */
    fun shortId(s: String): String = Base64.encodeToString(MessageDigest.getInstance("MD5").digest(s.toByteArray()), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
}

/** The player's source of a server file. */
private class NetDataSource(private val ctx: Context) : BaseDataSource(true) {
    private var uri: Uri? = null
    private var stream: InputStream? = null
    private var left = C.LENGTH_UNSET.toLong()
    private var started = false

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        transferInitializing(dataSpec)
        val total = NetVideo.sizeOf(dataSpec.uri)
        left = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            total >= 0 -> (total - dataSpec.position).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }
        stream = if (left == 0L) null else try { NetVideo.open(ctx, dataSpec.uri, dataSpec.position) }
        catch (e: IOException) { throw e }
        catch (e: Exception) { throw IOException(e.message ?: e.javaClass.simpleName, e) }
        transferStarted(dataSpec)
        started = true
        return left
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (left == 0L) return C.RESULT_END_OF_INPUT
        val want = if (left == C.LENGTH_UNSET.toLong()) length else minOf(left, length.toLong()).toInt()
        val n = try { stream?.read(buffer, offset, want) ?: -1 } catch (e: IOException) { throw e } catch (e: Exception) { throw IOException(e.message, e) }
        if (n < 0) return C.RESULT_END_OF_INPUT
        if (left != C.LENGTH_UNSET.toLong()) left -= n
        bytesTransferred(n)
        return n
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        runCatching { stream?.close() }
        stream = null
        uri = null
        if (started) { started = false; transferEnded() }
    }
}

/** [base] for every address, the server source for pnet ones. */
internal class NetDataSourceFactory(private val ctx: Context, private val base: DataSource.Factory) : DataSource.Factory {
    override fun createDataSource(): DataSource = object : DataSource {
        private val listeners = ArrayList<TransferListener>()
        private var real: DataSource? = null
        override fun addTransferListener(transferListener: TransferListener) { listeners.add(transferListener); real?.addTransferListener(transferListener) }
        override fun open(dataSpec: DataSpec): Long {
            val s = if (NetVideo.isNet(dataSpec.uri)) NetDataSource(ctx.applicationContext) else base.createDataSource()
            listeners.forEach { s.addTransferListener(it) }
            real = s
            return s.open(dataSpec)
        }
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int = real!!.read(buffer, offset, length)
        override fun getUri(): Uri? = real?.uri
        override fun getResponseHeaders(): Map<String, List<String>> = real?.responseHeaders ?: emptyMap()
        override fun close() { real?.close(); real = null }
    }
}
