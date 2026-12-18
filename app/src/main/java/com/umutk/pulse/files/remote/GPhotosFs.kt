package com.umutk.pulse.files.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.umutk.pulse.tr
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.OutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Google Photos as a read-only source, through the photos.google.com web session the user signs in to in a WebView (no API key, no app of ours on
 * Google's side). The calls follow thecloud's Lumen web client (Apache-2.0, github.com/ra-rear/thecloud): the page's WIZ_global_data tokens, then
 * batchexecute RPCs (lcxiM library, Z5xsfc albums, snAcKc album items). [Conn.secret] holds the cookies, one JSON field per site.
 */
class GPhotosFs(private val ctx: Context, private val c: Conn) : RemoteFs {
    private val cookies: Map<String, String> = runCatching { JSONObject(c.secret).let { o -> o.keys().asSequence().associateWith { o.getString(it) } } }.getOrDefault(emptyMap())
    private val http = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS)
        .addInterceptor { ch ->
            val r = ch.request(); val host = r.url.host
            val ck = when {
                host.endsWith("googleusercontent.com") -> cookies["https://lh3.googleusercontent.com/"] ?: cookies["https://photos.google.com/"]
                host.endsWith("google.com") -> cookies["https://photos.google.com/"]
                else -> null
            }
            ch.proceed(r.newBuilder().header("User-Agent", UA).apply { if (!ck.isNullOrEmpty()) header("Cookie", ck) }.build())
        }.build()
    private var wiz: Array<String>? = null // at, f.sid, bl, path, rapt
    private val items = HashMap<String, Pair<String, Boolean>>() // path -> (picture address, video)

    override val home = "/"
    override val canWrite = false

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun session(force: Boolean = false): Array<String> {
        if (!force) wiz?.let { return it }
        val (url, html) = http.newCall(Request.Builder().url("https://photos.google.com/").header("Accept", "text/html").build()).execute().use { it.request.url.toString() to it.body!!.string() }
        if (!url.startsWith("https://photos.google.com") || url.contains("accounts.google")) throw IOException(SIGNIN)
        val i = html.indexOf("WIZ_global_data"); val b = if (i < 0) -1 else html.indexOf('{', i)
        if (b < 0) throw IOException(SIGNIN)
        var depth = 0; var inS = false; var esc = false; var end = -1
        for (k in b until minOf(html.length, b + 200_000)) {
            val ch = html[k]
            if (esc) { esc = false; continue }
            if (ch == '\\') { if (inS) esc = true; continue }
            if (ch == '"') { inS = !inS; continue }
            if (!inS) { if (ch == '{') depth++ else if (ch == '}') { depth--; if (depth == 0) { end = k + 1; break } } }
        }
        val j = runCatching { JSONObject(html.substring(b, end)) }.getOrNull() ?: throw IOException(SIGNIN)
        val at = j.optString("SNlM0e"); val sid = j.optString("FdrFJe"); val bl = j.optString("cfb2h")
        if (at.isBlank() || sid.isBlank() || bl.isBlank()) throw IOException(SIGNIN)
        val p = j.optString("eptZe", "/_/PhotosUi/").ifBlank { "/_/PhotosUi/" }.let { if (it.endsWith("/")) it else "$it/" }
        val rapt = j.optString("Dbw5Ud").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
        return arrayOf(at, sid, bl, p, rapt).also { wiz = it }
    }

    private fun rpc(id: String, payload: JSONArray): JSONArray? {
        for (attempt in 0..1) {
            val s = session(attempt > 0)
            val inner = JSONArray().put(id).put(payload.toString()).put(JSONObject.NULL).put("generic")
            val body = "f.req=" + enc(JSONArray().put(JSONArray().put(inner)).toString()) + "&at=" + enc(s[0]) + "&"
            val url = "https://photos.google.com${s[3]}data/batchexecute?rpcids=${enc(id)}&source-path=%2F&f.sid=${enc(s[1])}&bl=${enc(s[2])}&pageId=none&rt=c" +
                (if (s[4].isNotEmpty()) "&rapt=" + enc(s[4]) else "")
            val req = Request.Builder().url(url).post(body.toRequestBody("application/x-www-form-urlencoded;charset=UTF-8".toMediaType()))
                .header("Origin", "https://photos.google.com").header("Referer", "https://photos.google.com/").build()
            val text = http.newCall(req).execute().use { r ->
                if (r.code == 401 || r.code == 403) { if (attempt == 0) null else throw IOException(SIGNIN) }
                else if (!r.isSuccessful) throw IOException("HTTP ${r.code}") else r.body!!.string()
            } ?: continue
            val line = text.lineSequence().firstOrNull { it.contains("wrb.fr") } ?: if (attempt == 0) continue else throw IOException(SIGNIN)
            val env = JSONArray(line).optJSONArray(0) ?: return null
            val pl = env.optString(2, "")
            if (pl.isBlank() || pl == "null") return null
            return org.json.JSONTokener(pl).nextValue() as? JSONArray
        }
        return null
    }

    private fun ext(a: JSONArray): JSONObject? { for (i in a.length() - 1 downTo 0) a.optJSONObject(i)?.let { return it }; return null }

    private fun parseItems(arr: JSONArray?, dir: String, out: MutableList<REntry>, seen: MutableSet<String>) {
        if (arr == null) return
        val df = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US)
        for (i in 0 until arr.length()) {
            val it = arr.optJSONArray(i) ?: continue
            val key = it.optString(0).takeIf { k -> k.isNotBlank() && k != "null" } ?: continue
            if (!seen.add(key)) continue
            val th = it.optJSONArray(1)?.optString(0)?.takeIf { t -> t.isNotBlank() && t != "null" } ?: continue
            val ts = it.optLong(2, 0L)
            val dur = ext(it)?.optJSONArray("76647426")?.optLong(0, -1L) ?: -1L
            val video = dur > 0
            val name = (if (video) "VID_" else "IMG_") + df.format(java.util.Date(ts)) + "_" + key.takeLast(4) + if (video) ".mp4" else ".jpg"
            val p = "$dir/$key"
            items[p] = th to video
            out += REntry(name, p, false, -1L, ts, thumb = th, video = video)
        }
    }

    override fun list(path: String): List<REntry> {
        val out = ArrayList<REntry>(); val seen = HashSet<String>()
        when {
            path == "/" -> return listOf(REntry(tr("Library", "Kitaplık"), "/library", true), REntry(tr("Albums", "Albümler"), "/albums", true))
            path == "/library" -> {
                var page: String? = null
                do {
                    val d = rpc("lcxiM", JSONArray().put(page ?: JSONObject.NULL).put(JSONObject.NULL).put(200).put(JSONObject.NULL).put(1).put(1)) ?: break
                    parseItems(d.optJSONArray(0), path, out, seen)
                    page = d.optString(1).takeIf { it.isNotBlank() && it != "null" }
                } while (page != null && out.size < MAX)
            }
            path == "/albums" -> {
                var page: String? = null
                do {
                    val d = rpc("Z5xsfc", JSONArray().put(page ?: JSONObject.NULL).put(JSONObject.NULL).put(JSONObject.NULL).put(JSONObject.NULL).put(1)
                        .put(JSONObject.NULL).put(JSONObject.NULL).put(100).put(JSONArray().put(2)).put(5)) ?: break
                    val a = d.optJSONArray(0)
                    if (a != null) for (i in 0 until a.length()) {
                        val e = a.optJSONArray(i) ?: continue
                        val key = e.optString(0).takeIf { it.isNotBlank() && it != "null" } ?: continue
                        val meta = ext(e)?.optJSONArray("72930366")
                        val title = meta?.optString(1)?.takeIf { it.isNotBlank() && it != "null" } ?: tr("Untitled album", "Adsız albüm")
                        val auth = meta?.optString(5)?.takeIf { it.isNotBlank() && it != "null" }.orEmpty()
                        out += REntry(title, "/albums/$key" + if (auth.isNotEmpty()) "~$auth" else "", true, (meta?.optInt(3, 0) ?: 0).toLong(),
                            thumb = e.optJSONArray(1)?.optString(0).orEmpty())
                    }
                    page = d.optString(1).takeIf { it.isNotBlank() && it != "null" }
                } while (page != null)
            }
            path.startsWith("/albums/") -> {
                val k = path.removePrefix("/albums/"); val key = k.substringBefore('~'); val auth = k.substringAfter('~', "")
                var page: String? = null
                do {
                    val d = rpc("snAcKc", JSONArray().put(key).put(page ?: JSONObject.NULL).put(JSONObject.NULL).put(if (auth.isEmpty()) JSONObject.NULL else auth)) ?: break
                    parseItems(d.optJSONArray(1), path, out, seen)
                    page = d.optString(2).takeIf { it.isNotBlank() && it != "null" }
                } while (page != null && out.size < MAX)
            }
        }
        return out
    }

    override fun parent(path: String): String? = when {
        path == "/" -> null
        path == "/library" || path == "/albums" -> "/"
        path.startsWith("/albums/") && path.count { it == '/' } == 2 -> "/albums"
        else -> path.substringBeforeLast('/')
    }

    /** the picture's address at a size (picture address + "=w…-h…") */
    fun preview(e: REntry, px: Int) = "${e.thumb}=w$px-h$px-no"

    override fun read(e: REntry, out: OutputStream) {
        val u = e.thumb + if (e.video) "=dv" else "=d"
        http.newCall(Request.Builder().url(u).build()).execute().use { r -> if (!r.isSuccessful) throw IOException("HTTP ${r.code}"); r.body!!.byteStream().copyTo(out) }
    }

    override fun thumb(e: REntry, px: Int): Bitmap? {
        if (e.thumb.isEmpty()) return null
        return runCatching {
            http.newCall(Request.Builder().url("${e.thumb}=w$px-h$px-c-no").build()).execute().use { r -> if (r.isSuccessful) BitmapFactory.decodeStream(r.body!!.byteStream()) else null }
        }.getOrNull()
    }

    /** a bigger picture for the viewer, read through the signed-in session */
    fun bigPicture(e: REntry, px: Int): Bitmap? = runCatching {
        http.newCall(Request.Builder().url(preview(e, px)).build()).execute().use { r -> if (r.isSuccessful) BitmapFactory.decodeStream(r.body!!.byteStream()) else null }
    }.getOrNull()

    override fun write(dir: String, up: Upload) = throw IOException(RO)
    override fun delete(e: REntry) = throw IOException(RO)
    override fun mkdir(dir: String, name: String) = throw IOException(RO)
    override fun rename(e: REntry, name: String) = throw IOException(RO)

    companion object {
        const val UA = "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        private const val MAX = 1500
        private val SIGNIN get() = tr("Google Photos sign-in has ended. Edit the connection and sign in again.", "Google Fotoğraflar oturumu kapanmış. Bağlantıyı düzenleyip yeniden giriş yap.")
        private val RO get() = tr("Google Photos is read-only here", "Google Fotoğraflar burada salt okunur")
    }
}
