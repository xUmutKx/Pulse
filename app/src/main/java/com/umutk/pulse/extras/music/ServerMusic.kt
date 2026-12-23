package com.umutk.pulse.extras.music

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.TransferListener
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.share.DiskShare
import com.umutk.pulse.files.remote.Conn
import com.umutk.pulse.files.remote.ConnStore
import com.umutk.pulse.files.remote.RKind
import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.EnumSet
import java.util.concurrent.TimeUnit

/**
 * Music from the person's own server, read only: WebDAV and SMB (the connections saved in Files) and Subsonic (Navidrome, Airsonic …).
 * Queue paths: "pulseremote://<connection>/<file>" and "pulsesub://song/<id>.<type>"; the player reads them through [dataSourceFactory].
 */
object ServerMusic {
    private const val REMOTE = "pulseremote"
    private const val SUB = "pulsesub"
    private val AUDIO = setOf("mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "wma", "mka", "m4b", "amr", "aif", "aiff")

    fun isAudio(name: String) = name.substringAfterLast('.', "").lowercase() in AUDIO
    fun connections(c: Context): List<Conn> = ConnStore.all(c).filter { it.k == RKind.DAV || it.k == RKind.SMB }
    fun path(conn: Conn, file: String) = "$REMOTE://${conn.id}/" + file.trimStart('/').split('/').joinToString("/") { Uri.encode(it) }

    // ---- the data source of the player ----

    @androidx.annotation.OptIn(UnstableApi::class)
    fun dataSourceFactory(c: Context): DataSource.Factory {
        val app = c.applicationContext
        val base = DefaultDataSource.Factory(app)
        return DataSource.Factory { PulseSource(app, base.createDataSource()) }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    private class PulseSource(private val c: Context, private val upstream: DataSource) : DataSource {
        private var active: DataSource = upstream
        private val listeners = ArrayList<TransferListener>()

        override fun addTransferListener(transferListener: TransferListener) {
            listeners += transferListener
            upstream.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val u = dataSpec.uri
            active = upstream
            var spec = dataSpec
            when {
                u.scheme == SUB -> spec = dataSpec.buildUpon().setUri(Uri.parse(subStream(c, u.lastPathSegment.orEmpty().substringBeforeLast('.')))).build()
                u.scheme == REMOTE -> {
                    val conn = ConnStore.all(c).firstOrNull { it.id == u.authority } ?: throw IOException("no such server")
                    val file = "/" + u.pathSegments.joinToString("/")
                    if (conn.k == RKind.SMB) {
                        active = SmbSource(conn).also { s -> listeners.forEach { s.addTransferListener(it) } }
                    } else {
                        val base = conn.host.trim().let { if (it.startsWith("http")) it else "https://$it" }.trimEnd('/')
                        val url = base + file.split('/').joinToString("/") { if (it.isEmpty()) it else URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                        val b = dataSpec.buildUpon().setUri(Uri.parse(url))
                        if (conn.user.isNotBlank()) b.setHttpRequestHeaders(mapOf("Authorization" to Credentials.basic(conn.user, conn.secret, Charsets.UTF_8)))
                        spec = b.build()
                    }
                }
                u.host == "pulse.offline" -> {
                    val id = u.lastPathSegment.orEmpty()
                    val file = OfflineCache.file(c, id)
                    val to = if (file != null) Uri.fromFile(file) else Uri.parse(
                        com.umutk.pulse.extras.ytx.StreamSelection.selectAudio(com.umutk.pulse.extras.ytx.StreamCache.getOrLoad(id))?.content ?: throw IOException("song not available"),
                    )
                    spec = dataSpec.buildUpon().setUri(to).build()
                }
            }
            return active.open(spec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int = active.read(buffer, offset, length)
        override fun getUri(): Uri? = active.uri
        override fun getResponseHeaders(): Map<String, List<String>> = active.responseHeaders
        override fun close() = active.close()
    }

    private fun smbClient() = SMBClient(SmbConfig.builder().withTimeout(30, TimeUnit.SECONDS).withSoTimeout(60, TimeUnit.SECONDS).build())

    /** One file of a Windows share, read from any place (seeking works). */
    @androidx.annotation.OptIn(UnstableApi::class)
    private class SmbSource(private val conn: Conn) : androidx.media3.datasource.BaseDataSource(true) {
        private var client: SMBClient? = null
        private var file: com.hierynomus.smbj.share.File? = null
        private var spec: Uri? = null
        private var at = 0L
        private var left = 0L
        private var opened = false

        override fun open(dataSpec: DataSpec): Long {
            spec = dataSpec.uri
            transferInitializing(dataSpec)
            val share = conn.path.trim('/', '\\').replace('\\', '/').substringBefore('/')
            val cl = smbClient()
            client = cl
            val dom = if (conn.user.contains('\\')) conn.user.substringBefore('\\') else null
            val user = conn.user.substringAfter('\\')
            val auth = if (user.isBlank()) AuthenticationContext.guest() else AuthenticationContext(user, conn.secret.toCharArray(), dom)
            val disk = cl.connect(conn.host, if (conn.port > 0) conn.port else 445).authenticate(auth).connectShare(share) as? DiskShare ?: throw IOException("not a folder share")
            val f = disk.openFile(dataSpec.uri.pathSegments.joinToString("\\"), EnumSet.of(AccessMask.GENERIC_READ), null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN, null)
            file = f
            val size = f.fileInformation.standardInformation.endOfFile
            at = dataSpec.position
            left = if (dataSpec.length != C.LENGTH_UNSET.toLong()) dataSpec.length else (size - at).coerceAtLeast(0L)
            opened = true
            transferStarted(dataSpec)
            return left
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (length == 0) return 0
            if (left <= 0) return C.RESULT_END_OF_INPUT
            val n = file!!.read(buffer, at, offset, minOf(length.toLong(), left).toInt())
            if (n <= 0) return C.RESULT_END_OF_INPUT
            at += n
            left -= n
            bytesTransferred(n)
            return n
        }

        override fun getUri(): Uri? = spec

        override fun close() {
            runCatching { file?.close() }
            runCatching { client?.close() }
            file = null; client = null; spec = null
            if (opened) { opened = false; transferEnded() }
        }
    }

    // ---- Subsonic ----

    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("music_subsonic", Context.MODE_PRIVATE)
    fun subUrl(c: Context) = sp(c).getString("url", "").orEmpty()
    fun subUser(c: Context) = sp(c).getString("user", "").orEmpty()
    fun subSignOut(c: Context) = sp(c).edit().clear().apply()

    private val http by lazy { OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build() }
    private fun md5(s: String) = java.security.MessageDigest.getInstance("MD5").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun subRequest(c: Context, method: String, params: List<Pair<String, String>>): String {
        val base = subUrl(c).let { if (it.startsWith("http")) it else "https://$it" }.trimEnd('/')
        val b = "$base/rest/$method.view".toHttpUrl().newBuilder()
            .addQueryParameter("u", subUser(c)).addQueryParameter("t", sp(c).getString("token", "")).addQueryParameter("s", sp(c).getString("salt", ""))
            .addQueryParameter("v", "1.16.1").addQueryParameter("c", "Pulse").addQueryParameter("f", "json")
        params.forEach { b.addQueryParameter(it.first, it.second) }
        return b.build().toString()
    }

    private fun subStream(c: Context, id: String) = subRequest(c, "stream", listOf("id" to id))

    /** Blocking. The answer of [method], or an exception with the server's words. */
    fun sub(c: Context, method: String, vararg params: Pair<String, String>): JSONObject {
        val text = http.newCall(Request.Builder().url(subRequest(c, method, params.toList())).build()).execute().use {
            if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
            it.body!!.string()
        }
        val r = JSONObject(text).getJSONObject("subsonic-response")
        if (r.optString("status") != "ok") throw IOException(r.optJSONObject("error")?.optString("message") ?: "Subsonic")
        return r
    }

    /** Signs in (blocking): only a salted token is kept, never the password. Returns null, or what went wrong. */
    fun subSignIn(c: Context, url: String, user: String, password: String): String? {
        val salt = java.util.UUID.randomUUID().toString().replace("-", "").take(12)
        sp(c).edit().putString("url", url.trim()).putString("user", user.trim()).putString("salt", salt).putString("token", md5(password + salt)).commit()
        return runCatching { sub(c, "ping"); null }.getOrElse { subSignOut(c); it.message ?: it.javaClass.simpleName }
    }

    /** A song of a Subsonic answer as a queue entry, with its cover remembered. */
    fun subTrack(c: Context, o: JSONObject): Track {
        val id = o.getString("id")
        val path = "$SUB://song/${Uri.encode(id)}.${o.optString("suffix", "mp3")}"
        o.optString("coverArt").takeIf { it.isNotEmpty() }?.let { OnlineArt.app = c.applicationContext; OnlineArt.put(path, subRequest(c, "getCoverArt", listOf("id" to it, "size" to "544"))) }
        return Track(
            path = path, title = o.optString("title"), durationSec = o.optInt("duration", -1), artist = o.optString("artist"), album = o.optString("album"),
            trackNo = o.optInt("track"), discNo = o.optInt("discNumber"),
        )
    }
}
