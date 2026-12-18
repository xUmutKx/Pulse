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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit

/**
 * A Telegram channel or group as storage, like thecloud's TeleDrive, but through a bot (the Bot API over OkHttp, no TDLib: TDLib alone would add
 * tens of MB). The user makes a bot with @BotFather, adds it to a private channel as an admin, and gives Pulse the bot's token and the channel.
 * Files go up as documents (split in 19 MB parts: a bot can read back 20 MB at a time); the folder tree is a small index file that is pinned in
 * the channel, so another phone with the same bot sees the same folders. Pictures and files posted in the channel by hand show up in the top folder.
 */
class TgFs(ctx: Context, private val c: Conn) : RemoteFs {
    private val token = c.secret.trim()
    private val chat = c.path.trim()
    private val http = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS).writeTimeout(120, TimeUnit.SECONDS).build()
    private val local = File(ctx.filesDir, "remote/tg_${c.id}.json").also { it.parentFile?.mkdirs() }
    private var idx: JSONObject = runCatching { JSONObject(local.readText()) }.getOrDefault(JSONObject())
    private var synced = false

    override val home = "/"

    // ---------------------------------------------------------------- Bot API

    private fun api(method: String, body: RequestBody? = null, q: Map<String, Any?> = emptyMap()): Any? {
        val b = Request.Builder().url("https://api.telegram.org/bot$token/$method")
        if (body != null) b.post(body)
        else {
            val f = okhttp3.FormBody.Builder(); q.forEach { (k, v) -> if (v != null) f.add(k, v.toString()) }; b.post(f.build())
        }
        val text = http.newCall(b.build()).execute().use { it.body!!.string() }
        val o = JSONObject(text)
        if (!o.optBoolean("ok")) {
            val code = o.optInt("error_code")
            throw IOException(when (code) {
                401, 404 -> tr("The bot token is wrong", "Bot anahtarı yanlış")
                400 -> if (o.optString("description").contains("chat not found")) tr("Channel not found. Add the bot to it as an admin.", "Kanal bulunamadı. Botu kanala yönetici olarak ekle.") else o.optString("description")
                403 -> tr("The bot isn't allowed in this channel. Make it an admin.", "Botun bu kanalda izni yok. Yönetici yap.")
                else -> o.optString("description", "Telegram $code")
            })
        }
        return o.opt("result")
    }

    private fun download(fileId: String, out: OutputStream) {
        val fp = (api("getFile", q = mapOf("file_id" to fileId)) as JSONObject).getString("file_path")
        http.newCall(Request.Builder().url("https://api.telegram.org/file/bot$token/$fp").build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}"); r.body!!.byteStream().copyTo(out)
        }
    }

    private fun sendDoc(name: String, size: Long, caption: String, thumb: ByteArray?, open: () -> InputStream): JSONObject {
        val file = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun contentLength() = size
            override fun writeTo(sink: BufferedSink) { open().use { i -> val buf = ByteArray(64 * 1024); var left = size; while (left > 0) { val n = i.read(buf, 0, minOf(buf.size.toLong(), left).toInt()); if (n < 0) break; sink.write(buf, 0, n); left -= n } } }
        }
        val mb = MultipartBody.Builder().setType(MultipartBody.FORM).addFormDataPart("chat_id", chat).addFormDataPart("caption", caption.take(1000))
            .addFormDataPart("disable_notification", "true").addFormDataPart("disable_content_type_detection", "true").addFormDataPart("document", name, file)
        if (thumb != null) mb.addFormDataPart("thumbnail", "thumb.jpg", thumb.toRequestBody("image/jpeg".toMediaType()))
        return api("sendDocument", mb.build()) as JSONObject
    }

    // ---------------------------------------------------------------- the index

    private fun files(): JSONArray = idx.optJSONArray("files") ?: JSONArray().also { idx.put("files", it) }
    private fun dirs(): JSONArray = idx.optJSONArray("dirs") ?: JSONArray().also { idx.put("dirs", it) }
    private fun dirSet(): MutableSet<String> = (0 until dirs().length()).map { dirs().getString(it) }.toMutableSet()
    private fun setDirs(s: Set<String>) { idx.put("dirs", JSONArray(s.sorted())) }

    /** reads the pinned index and the channel's new posts, once per opening */
    @Synchronized private fun sync() {
        if (synced) return
        val ch = api("getChat", q = mapOf("chat_id" to chat)) as JSONObject
        val pin = ch.optJSONObject("pinned_message")
        val doc = pin?.optJSONObject("document")
        if (doc != null && doc.optString("file_name") == INDEX && pin.optLong("message_id") != idx.optLong("pin")) {
            val bo = java.io.ByteArrayOutputStream(); download(doc.getString("file_id"), bo)
            val remote = JSONObject(bo.toString("UTF-8"))
            if (remote.optLong("t") >= idx.optLong("t")) { idx = remote; idx.put("pin", pin.optLong("message_id")) }
        }
        runCatching { importPosts() }
        synced = true
        saveLocal()
    }

    /** files and pictures posted in the channel by hand (a bot sees the last 24 hours of posts) go to the top folder */
    private fun importPosts() {
        val ups = api("getUpdates", q = mapOf("offset" to idx.optLong("upd") + 1, "allowed_updates" to "[\"channel_post\",\"message\"]", "timeout" to 0)) as JSONArray
        var changed = false
        val known = (0 until files().length()).flatMap { i -> files().getJSONObject(i).optJSONArray("parts")?.let { p -> (0 until p.length()).map { p.getJSONObject(it).optLong("mid") } } ?: emptyList() }.toSet()
        for (i in 0 until ups.length()) {
            val u = ups.getJSONObject(i); idx.put("upd", u.optLong("update_id"))
            val m = u.optJSONObject("channel_post") ?: u.optJSONObject("message") ?: continue
            val chatId = m.optJSONObject("chat")?.let { it.optLong("id").toString() to "@" + it.optString("username") }
            if (chatId != null && chat != chatId.first && !chat.equals(chatId.second, true)) continue
            val mid = m.optLong("message_id"); if (mid in known) continue
            if (m.optString("caption").startsWith(CAP)) continue
            val date = m.optLong("date") * 1000
            val (fid, name, size, th) = when {
                m.has("document") -> m.getJSONObject("document").let { Quad(it.getString("file_id"), it.optString("file_name", "file_$mid"), it.optLong("file_size"), it.optJSONObject("thumbnail")?.optString("file_id").orEmpty()) }
                m.has("photo") -> m.getJSONArray("photo").let { a -> val big = a.getJSONObject(a.length() - 1); Quad(big.getString("file_id"), "IMG_$mid.jpg", big.optLong("file_size"), a.getJSONObject(0).getString("file_id")) }
                m.has("video") -> m.getJSONObject("video").let { Quad(it.getString("file_id"), it.optString("file_name", "VID_$mid.mp4"), it.optLong("file_size"), it.optJSONObject("thumbnail")?.optString("file_id").orEmpty()) }
                m.has("audio") -> m.getJSONObject("audio").let { Quad(it.getString("file_id"), it.optString("file_name", "audio_$mid.mp3"), it.optLong("file_size"), "") }
                else -> continue
            }
            files().put(JSONObject().put("p", uniq("/", name)).put("s", size).put("m", date).put("th", th)
                .put("parts", JSONArray().put(JSONObject().put("mid", mid).put("fid", fid))))
            changed = true
        }
        if (changed) push()
    }
    private data class Quad(val a: String, val b: String, val c: Long, val d: String)

    private fun uniq(dir: String, name: String): String {
        val taken = (0 until files().length()).map { files().getJSONObject(it).getString("p") }.toSet()
        var p = joinPath(dir, name); var n = 1
        while (p in taken) { p = joinPath(dir, name.substringBeforeLast('.') + " ($n)" + name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }); n++ }
        return p
    }

    private fun saveLocal() { runCatching { local.writeText(idx.toString()) } }

    /** keeps the index on the phone and posts it to the channel, pinned, in place of the old one */
    private fun push() {
        idx.put("t", System.currentTimeMillis()); idx.put("v", 1)
        val bytes = JSONObject(idx.toString()).apply { remove("pin"); remove("upd") }.toString().toByteArray()
        val old = idx.optLong("pin")
        val m = sendDoc(INDEX, bytes.size.toLong(), "$CAP index", null) { bytes.inputStream() }
        val mid = m.optLong("message_id")
        runCatching { api("pinChatMessage", q = mapOf("chat_id" to chat, "message_id" to mid, "disable_notification" to true)) }
        if (old > 0) runCatching { api("deleteMessage", q = mapOf("chat_id" to chat, "message_id" to old)) }
        idx.put("pin", mid)
        saveLocal()
    }

    // ---------------------------------------------------------------- RemoteFs

    @Synchronized override fun list(path: String): List<REntry> {
        sync()
        val dir = path.trimEnd('/').ifEmpty { "/" }
        val out = ArrayList<REntry>()
        val subs = HashSet<String>()
        fun under(p: String) { val rest = p.removePrefix(if (dir == "/") "/" else "$dir/"); if (rest != p && rest.isNotEmpty()) subs += rest.substringBefore('/') }
        dirSet().forEach { if (it.startsWith(if (dir == "/") "/" else "$dir/")) under(it) }
        val fs = files()
        for (i in 0 until fs.length()) {
            val f = fs.getJSONObject(i); val p = f.getString("p")
            val parent = p.substringBeforeLast('/').ifEmpty { "/" }
            if (parent == dir) {
                val name = p.substringAfterLast('/')
                out += REntry(name, p, false, f.optLong("s", -1), f.optLong("m"), thumb = f.optString("th"), video = isVid(name))
            } else under(p)
        }
        subs.forEach { out += REntry(it, joinPath(dir, it), true) }
        return out
    }

    private fun find(p: String): JSONObject? { val fs = files(); for (i in 0 until fs.length()) if (fs.getJSONObject(i).getString("p") == p) return fs.getJSONObject(i); return null }

    @Synchronized override fun read(e: REntry, out: OutputStream) {
        sync()
        val f = find(e.path) ?: throw IOException(tr("File not found in the channel", "Dosya kanalda bulunamadı"))
        val parts = f.getJSONArray("parts")
        for (i in 0 until parts.length()) download(parts.getJSONObject(i).getString("fid"), out)
    }

    @Synchronized override fun write(dir: String, up: Upload) {
        sync()
        val p = find(joinPath(dir, up.name))?.let { uniq(dir, up.name) } ?: joinPath(dir, up.name)
        val thumb = if (isPic(up.name)) runCatching { smallJpeg(up.open) }.getOrNull() else null
        val parts = JSONArray(); var th = ""
        val n = maxOf(1, ((up.size + PART - 1) / PART).toInt())
        for (k in 0 until n) {
            val off = k * PART; val len = if (up.size < 0) -1L else minOf(PART, up.size - off)
            val partName = if (n == 1) up.name else "${up.name}.part${k + 1}"
            val m = sendDoc(partName, len, "$CAP $p" + if (n > 1) " (${k + 1}/$n)" else "", if (k == 0) thumb else null) {
                up.open().also { s -> var skip = off; while (skip > 0) { val r = s.skip(skip); if (r <= 0) break; skip -= r } }
            }
            val d = m.getJSONObject("document")
            if (k == 0) th = d.optJSONObject("thumbnail")?.optString("file_id").orEmpty()
            parts.put(JSONObject().put("mid", m.optLong("message_id")).put("fid", d.getString("file_id")))
        }
        files().put(JSONObject().put("p", p).put("s", up.size).put("m", System.currentTimeMillis()).put("th", th).put("parts", parts))
        push()
    }

    private fun smallJpeg(open: () -> InputStream): ByteArray? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; open().use { BitmapFactory.decodeStream(it, null, o) }
        var s = 1; while (maxOf(o.outWidth, o.outHeight) / s > 640) s *= 2
        val b = open().use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) } ?: return null
        val k = 320f / maxOf(b.width, b.height); val t = if (k < 1) Bitmap.createScaledBitmap(b, (b.width * k).toInt().coerceAtLeast(1), (b.height * k).toInt().coerceAtLeast(1), true) else b
        return java.io.ByteArrayOutputStream().also { t.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
    }

    @Synchronized override fun delete(e: REntry) {
        sync()
        val fs = files(); val keep = JSONArray()
        val pre = e.path.trimEnd('/') + "/"
        for (i in 0 until fs.length()) {
            val f = fs.getJSONObject(i); val p = f.getString("p")
            if (p == e.path || (e.dir && p.startsWith(pre))) {
                val parts = f.optJSONArray("parts") ?: JSONArray()
                for (k in 0 until parts.length()) runCatching { api("deleteMessage", q = mapOf("chat_id" to chat, "message_id" to parts.getJSONObject(k).optLong("mid"))) }
            } else keep.put(f)
        }
        idx.put("files", keep)
        if (e.dir) setDirs(dirSet().filterNot { it == e.path || it.startsWith(pre) }.toSet())
        push()
    }

    @Synchronized override fun mkdir(dir: String, name: String) { sync(); setDirs(dirSet() + joinPath(dir, name)); push() }

    @Synchronized override fun rename(e: REntry, name: String) {
        sync()
        val np = joinPath(e.path.substringBeforeLast('/').ifEmpty { "/" }, name)
        val pre = e.path.trimEnd('/') + "/"
        val fs = files()
        for (i in 0 until fs.length()) {
            val f = fs.getJSONObject(i); val p = f.getString("p")
            if (p == e.path) f.put("p", np) else if (e.dir && p.startsWith(pre)) f.put("p", np + "/" + p.removePrefix(pre))
        }
        if (e.dir) setDirs(dirSet().map { if (it == e.path) np else if (it.startsWith(pre)) np + "/" + it.removePrefix(pre) else it }.toSet())
        push()
    }

    override fun thumb(e: REntry, px: Int): Bitmap? {
        if (e.thumb.isEmpty()) return null
        return runCatching { val bo = java.io.ByteArrayOutputStream(); download(e.thumb, bo); BitmapFactory.decodeByteArray(bo.toByteArray(), 0, bo.size()) }.getOrNull()
    }

    companion object {
        const val INDEX = "pulse-index.json"
        const val CAP = "#pulse"
        private const val PART = 19L * 1024 * 1024

        /** the chats the bot has seen lately (for the "find my channel" button): id to title */
        fun recentChats(token: String): List<Pair<String, String>> {
            val http = OkHttpClient.Builder().readTimeout(20, TimeUnit.SECONDS).build()
            val t = http.newCall(Request.Builder().url("https://api.telegram.org/bot${token.trim()}/getUpdates").build()).execute().use { it.body!!.string() }
            val o = JSONObject(t); if (!o.optBoolean("ok")) throw IOException(o.optString("description"))
            val a = o.getJSONArray("result"); val out = LinkedHashMap<String, String>()
            for (i in 0 until a.length()) {
                val u = a.getJSONObject(i)
                val ch = (u.optJSONObject("channel_post") ?: u.optJSONObject("message") ?: u.optJSONObject("my_chat_member"))?.optJSONObject("chat") ?: continue
                out[ch.optLong("id").toString()] = ch.optString("title").ifEmpty { ch.optString("username").ifEmpty { ch.optString("first_name") } }
            }
            return out.entries.map { it.key to it.value }
        }
    }
}
