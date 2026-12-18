package com.umutk.pulse.files.remote

import com.umutk.pulse.tr
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

/**
 * A small FTP client of its own (no library): passive data channels, MLSD with a LIST fallback, and explicit TLS (FTPS: AUTH TLS, PROT P).
 * A server's certificate is trusted the first time and pinned in the connection ([Conn.extra] "cert"), like an SSH host key.
 */
class FtpFs(private var c: Conn, private val tls: Boolean, private val save: (Conn) -> Unit) : RemoteFs {
    private var ctl: Socket? = null
    private var rd: BufferedReader? = null
    private var wr: OutputStreamWriter? = null
    private var mlsd = true
    private var sslf: SSLSocketFactory? = null

    override val home: String = c.path.ifBlank { "/" }

    private fun tlsFactory(): SSLSocketFactory {
        sslf?.let { return it }
        val tm = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val cert = chain?.firstOrNull() ?: throw java.security.cert.CertificateException("no certificate")
                val fp = MessageDigest.getInstance("SHA-256").digest(cert.encoded).joinToString(":") { "%02X".format(it) }
                val known = c.extraJson().optString("cert")
                if (known.isEmpty()) { c = c.withExtra("cert", fp); save(c) }
                else if (known != fp) throw java.security.cert.CertificateException(tr("The server's certificate changed. If you trust it, remove and add the connection again.", "Sunucunun sertifikası değişti. Güveniyorsan bağlantıyı silip yeniden ekle."))
            }
        }
        val ctx = SSLContext.getInstance("TLS"); ctx.init(null, arrayOf(tm), null)
        return ctx.socketFactory.also { sslf = it }
    }

    private fun reply(): Pair<Int, String> {
        val r = rd ?: throw IOException("closed")
        var line = r.readLine() ?: throw IOException(tr("The server closed the connection", "Sunucu bağlantıyı kapattı"))
        val sb = StringBuilder(line)
        if (line.length > 3 && line[3] == '-') {
            val code = line.substring(0, 3)
            while (true) { line = r.readLine() ?: break; sb.append('\n').append(line); if (line.startsWith("$code ")) break }
        }
        return (line.take(3).toIntOrNull() ?: 0) to sb.toString()
    }

    private fun cmd(s: String): Pair<Int, String> { wr!!.write(s + "\r\n"); wr!!.flush(); return reply() }
    private fun ok(s: String, vararg good: Int): String { val (k, m) = cmd(s); if (good.none { k / 100 == it }) throw IOException(m); return m }

    private fun wire(s: Socket) { rd = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8)); wr = OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8); ctl = s }

    private fun connect() {
        if (ctl?.isConnected == true && ctl?.isClosed == false) return
        val s = Socket(); s.connect(InetSocketAddress(c.host, if (c.port > 0) c.port else 21), 15_000); s.soTimeout = 30_000
        wire(s)
        val (k, m) = reply(); if (k / 100 != 2) throw IOException(m)
        if (tls) {
            ok("AUTH TLS", 2)
            val ss = tlsFactory().createSocket(s, c.host, s.port, true) as SSLSocket
            ss.startHandshake(); wire(ss)
        }
        val (u, um) = cmd("USER " + c.user.ifBlank { "anonymous" })
        if (u / 100 == 3) ok("PASS " + c.secret.ifBlank { if (c.user.isBlank()) "pulse@" else "" }, 2)
        else if (u / 100 != 2) throw IOException(um)
        if (tls) { ok("PBSZ 0", 2); ok("PROT P", 2) }
        runCatching { cmd("OPTS UTF8 ON") }
        ok("TYPE I", 2)
    }

    /** opens a passive data channel; the control host is used (servers behind NAT often name a private address) */
    private fun data(): Socket {
        val (k, m) = cmd("EPSV")
        val port = if (k == 229) Regex("\\(\\|\\|\\|(\\d+)\\|\\)").find(m)?.groupValues?.get(1)?.toInt() else null
        val p = port ?: run {
            val pm = ok("PASV", 2)
            val n = Regex("(\\d+),(\\d+),(\\d+),(\\d+),(\\d+),(\\d+)").find(pm)?.groupValues ?: throw IOException(pm)
            n[5].toInt() * 256 + n[6].toInt()
        }
        val s = Socket(); s.connect(InetSocketAddress(c.host, p), 15_000); s.soTimeout = 60_000
        if (!tls) return s
        return (tlsFactory().createSocket(s, c.host, p, true) as SSLSocket).also { it.useClientMode = true }
    }

    private fun <T> transfer(command: String, body: (Socket) -> T): T {
        connect()
        val d = data()
        val (k, m) = cmd(command)
        if (k / 100 != 1) { d.close(); throw IOException(m) }
        val r = try { d.use { (it as? SSLSocket)?.startHandshake(); body(it) } } catch (t: Throwable) { runCatching { reply() }; throw t }
        val (k2, m2) = reply(); if (k2 / 100 != 2) throw IOException(m2)
        return r
    }

    @Synchronized override fun list(path: String): List<REntry> {
        val out = ArrayList<REntry>()
        if (mlsd) {
            val r = runCatching { transfer("MLSD $path") { it.getInputStream().bufferedReader(Charsets.UTF_8).readLines() } }
            if (r.isSuccess) {
                r.getOrThrow().forEach { l ->
                    val sp = l.indexOf(' '); if (sp < 0) return@forEach
                    val name = l.substring(sp + 1); if (name == "." || name == "..") return@forEach
                    val f = l.substring(0, sp).split(';').mapNotNull { kv -> kv.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0].lowercase() to it[1] } }.toMap()
                    val type = f["type"]?.lowercase() ?: "file"
                    if (type == "cdir" || type == "pdir") return@forEach
                    val mt = f["modify"]?.let { m -> runCatching { java.text.SimpleDateFormat("yyyyMMddHHmmss", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.parse(m.take(14))!!.time }.getOrNull() } ?: 0L
                    out += REntry(name, joinPath(path, name), type == "dir", f["size"]?.toLongOrNull() ?: -1L, mt)
                }
                return out
            }
            mlsd = false
        }
        transfer("LIST -a $path") { it.getInputStream().bufferedReader(Charsets.UTF_8).readLines() }.forEach { l ->
            // unix: drwxr-xr-x 1 u g 4096 Jan 1 12:00 name ; windows: 01-01-24 12:00PM <DIR> name
            val unix = Regex("^([\\-dl])\\S+\\s+\\d+\\s+\\S+\\s+\\S+\\s+(\\d+)\\s+\\w{3}\\s+\\d+\\s+[\\d:]+\\s+(.+)$").find(l)
            if (unix != null) {
                var name = unix.groupValues[3]; val t = unix.groupValues[1]
                if (t == "l") name = name.substringBefore(" -> ")
                if (name == "." || name == "..") return@forEach
                out += REntry(name, joinPath(path, name), t == "d" || (t == "l" && !name.contains('.')), unix.groupValues[2].toLongOrNull() ?: -1L)
            } else {
                val win = Regex("^\\S+\\s+\\S+\\s+(<DIR>|\\d+)\\s+(.+)$").find(l) ?: return@forEach
                val name = win.groupValues[2]
                out += REntry(name, joinPath(path, name), win.groupValues[1] == "<DIR>", win.groupValues[1].toLongOrNull() ?: -1L)
            }
        }
        return out
    }

    @Synchronized override fun read(e: REntry, out: OutputStream) { transfer("RETR ${e.path}") { it.getInputStream().copyTo(out) } }
    @Synchronized override fun write(dir: String, up: Upload) { transfer("STOR ${joinPath(dir, up.name)}") { s -> up.open().use { i: InputStream -> s.getOutputStream().let { o -> i.copyTo(o); o.flush() } } } }
    @Synchronized override fun delete(e: REntry) {
        connect()
        if (!e.dir) { ok("DELE ${e.path}", 2); return }
        list(e.path).forEach { delete(it) }
        ok("RMD ${e.path}", 2)
    }
    @Synchronized override fun mkdir(dir: String, name: String) { connect(); ok("MKD ${joinPath(dir, name)}", 2) }
    @Synchronized override fun rename(e: REntry, name: String) {
        connect(); ok("RNFR ${e.path}", 3); ok("RNTO ${joinPath(parent(e.path) ?: "/", name)}", 2)
    }
    override fun close() { runCatching { wr?.write("QUIT\r\n"); wr?.flush() }; runCatching { ctl?.close() } }
}
