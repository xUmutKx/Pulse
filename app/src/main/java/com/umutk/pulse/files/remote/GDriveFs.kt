package com.umutk.pulse.files.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.umutk.pulse.tr
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import okio.source
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.OutputStream
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Google Drive without the Drive app or Google Play services: the drive.google.com web session (the shared Google sign-in, [GoogleWeb]) and the
 * calls Drive's own web page makes (clients6 v2internal, SAPISIDHASH). [Conn.path] may hold a folder link or id to start in.
 * Paths are "/", "/~shared" (Shared with me) and chains of folder ids ("/<id>/<id>"); a file's path ends with its own id.
 */
class GDriveFs(private val ctx: Context, private val c: Conn) : RemoteFs {
    private val cookies: Map<String, String> = GoogleWeb.parse(c.secret)
    private val http = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS).writeTimeout(120, TimeUnit.SECONDS)
        .addInterceptor { ch ->
            val r = ch.request()
            val ck = GoogleWeb.cookieFor(cookies, r.url.host)
            ch.proceed(r.newBuilder().header("User-Agent", GoogleWeb.UA).apply { if (ck.isNotEmpty()) header("Cookie", ck) }.build())
        }.build()
    private var key: String? = null
    private val meta = HashMap<String, Pair<String, String>>() // file id -> (mime, thumbnail)

    override val home: String = GoogleWeb.folderId(c.path)?.let { "/$it" } ?: "/"
    override val canWrite = true

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun idOf(path: String) = path.trimEnd('/').substringAfterLast('/').ifEmpty { "root" }

    /** the web page's own API key (it is in every Drive page), read once */
    private fun key(): String {
        key?.let { return it }
        val (url, html) = http.newCall(Request.Builder().url("https://drive.google.com/drive/my-drive").header("Accept", "text/html").build()).execute()
            .use { it.request.url.toString() to it.body!!.string() }
        if (url.contains("accounts.google") || url.contains("ServiceLogin")) throw IOException(SIGNIN)
        val k = Regex("\"(AIza[0-9A-Za-z_\\-]{35})\"").find(html)?.groupValues?.get(1) ?: throw IOException(SIGNIN)
        return k.also { key = it }
    }

    private fun authed(b: Request.Builder): Request.Builder {
        val sid = GoogleWeb.sapisid(cookies) ?: throw IOException(SIGNIN)
        val ts = System.currentTimeMillis() / 1000
        val h = MessageDigest.getInstance("SHA-1").digest("$ts $sid $ORIGIN".toByteArray()).joinToString("") { "%02x".format(it) }
        return b.header("Authorization", "SAPISIDHASH ${ts}_$h").header("X-Origin", ORIGIN).header("X-Referer", ORIGIN)
            .header("Origin", ORIGIN).header("Referer", "$ORIGIN/").header("X-Goog-AuthUser", "0")
    }

    private fun call(b: Request.Builder): String = http.newCall(authed(b).build()).execute().use { r ->
        if (r.code == 401 || r.code == 403) throw IOException(SIGNIN)
        if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
        r.body!!.string()
    }

    override fun list(path: String): List<REntry> {
        val out = ArrayList<REntry>()
        val shared = path == "/~shared"
        if (path == "/") out += REntry(tr("Shared with me", "Benimle paylaşılanlar"), "/~shared", true)
        val q = if (shared) "sharedWithMe=true and trashed=false" else "'${idOf(path)}' in parents and trashed=false"
        var page: String? = null
        do {
            val url = "$API/files?q=${enc(q)}&maxResults=500&orderBy=${enc("folder,title")}" +
                "&fields=${enc("nextPageToken,items(id,title,mimeType,fileSize,modifiedDate,thumbnailLink)")}" +
                (if (page != null) "&pageToken=${enc(page)}" else "") + "&supportsAllDrives=true&includeItemsFromAllDrives=true&key=${key()}"
            val o = JSONObject(call(Request.Builder().url(url)))
            val a = o.optJSONArray("items") ?: JSONArray()
            for (i in 0 until a.length()) {
                val f = a.getJSONObject(i)
                val id = f.getString("id"); val mime = f.optString("mimeType")
                val dir = mime == FOLDER
                val native = !dir && mime.startsWith("application/vnd.google-apps.")
                if (native && mime !in EXPORT) continue
                val th = f.optString("thumbnailLink")
                meta[id] = mime to th
                val name = f.optString("title") + (EXPORT[mime]?.second ?: "")
                val mt = runCatching { java.time.OffsetDateTime.parse(f.optString("modifiedDate")).toInstant().toEpochMilli() }.getOrDefault(0L)
                out += REntry(name, path.trimEnd('/') + "/" + id, dir, f.optString("fileSize").toLongOrNull() ?: -1L, mt,
                    thumb = if (th.isNotEmpty()) th else "", video = mime.startsWith("video/"))
            }
            page = o.optString("nextPageToken").takeIf { it.isNotBlank() }
        } while (page != null && out.size < 5000)
        return out
    }

    override fun parent(path: String): String? = when {
        path == "/" -> null
        else -> path.trimEnd('/').substringBeforeLast('/').ifEmpty { "/" }
    }

    override fun read(e: REntry, out: OutputStream) {
        val id = idOf(e.path); val mime = meta[id]?.first.orEmpty()
        val url = EXPORT[mime]?.let { "$API/files/$id/export?mimeType=${enc(it.first)}&key=${key()}" } ?: "$API/files/$id?alt=media&supportsAllDrives=true&key=${key()}"
        val ok = http.newCall(authed(Request.Builder().url(url)).build()).execute().use { r ->
            if (r.isSuccessful) { r.body!!.byteStream().copyTo(out); true } else false
        }
        if (ok) return
        // the download address the web page itself uses
        http.newCall(Request.Builder().url("https://drive.usercontent.google.com/download?id=$id&export=download&confirm=t&authuser=0").build()).execute().use { r ->
            if (!r.isSuccessful || r.body!!.contentType()?.subtype == "html") throw IOException("HTTP ${r.code}")
            r.body!!.byteStream().copyTo(out)
        }
    }

    override fun thumb(e: REntry, px: Int): Bitmap? {
        if (e.thumb.isEmpty()) return null
        val u = e.thumb.replace(Regex("=s\\d+$"), "") + "=s$px"
        return runCatching {
            http.newCall(Request.Builder().url(u).build()).execute().use { r -> if (r.isSuccessful) BitmapFactory.decodeStream(r.body!!.byteStream()) else null }
        }.getOrNull()
    }

    override fun write(dir: String, up: Upload) {
        if (dir == "/~shared") throw IOException(tr("Pick a folder of your own", "Kendi klasörlerinden birini seç"))
        val metaBody = JSONObject().put("title", up.name).put("parents", JSONArray().put(JSONObject().put("id", idOf(dir)))).toString()
            .toRequestBody("application/json; charset=UTF-8".toMediaType())
        val data = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun contentLength() = up.size
            override fun writeTo(sink: BufferedSink) { up.open().use { sink.writeAll(it.source()) } }
        }
        val body = MultipartBody.Builder().setType("multipart/related".toMediaType()).addPart(metaBody).addPart(data).build()
        call(Request.Builder().url("$UPLOAD/files?uploadType=multipart&supportsAllDrives=true&key=${key()}").post(body))
    }

    override fun delete(e: REntry) {
        call(Request.Builder().url("$API/files/${idOf(e.path)}/trash?supportsAllDrives=true&key=${key()}").post(ByteArray(0).toRequestBody(null)))
    }

    override fun mkdir(dir: String, name: String) {
        val j = JSONObject().put("title", name).put("mimeType", FOLDER).put("parents", JSONArray().put(JSONObject().put("id", idOf(dir))))
        call(Request.Builder().url("$API/files?supportsAllDrives=true&key=${key()}").post(j.toString().toRequestBody("application/json; charset=UTF-8".toMediaType())))
    }

    override fun rename(e: REntry, name: String) {
        val j = JSONObject().put("title", name)
        call(Request.Builder().url("$API/files/${idOf(e.path)}?supportsAllDrives=true&key=${key()}").patch(j.toString().toRequestBody("application/json; charset=UTF-8".toMediaType())))
    }

    companion object {
        private const val ORIGIN = "https://drive.google.com"
        private const val API = "https://clients6.google.com/drive/v2internal"
        private const val UPLOAD = "https://clients6.google.com/upload/drive/v2internal"
        private const val FOLDER = "application/vnd.google-apps.folder"
        /** Google's own document kinds, read as a file of this type */
        private val EXPORT = mapOf(
            "application/vnd.google-apps.document" to ("application/vnd.openxmlformats-officedocument.wordprocessingml.document" to ".docx"),
            "application/vnd.google-apps.spreadsheet" to ("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" to ".xlsx"),
            "application/vnd.google-apps.presentation" to ("application/vnd.openxmlformats-officedocument.presentationml.presentation" to ".pptx"),
            "application/vnd.google-apps.drawing" to ("application/pdf" to ".pdf"),
        )
        private val SIGNIN get() = tr("Google sign-in has ended. Edit the connection and sign in again.", "Google oturumu kapanmış. Bağlantıyı düzenleyip yeniden giriş yap.")
    }
}
