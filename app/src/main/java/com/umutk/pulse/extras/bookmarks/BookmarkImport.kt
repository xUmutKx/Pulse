package com.umutk.pulse.extras.bookmarks

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.TimeZone
import java.util.zip.ZipInputStream

/**
 * Links brought in from elsewhere, on the phone:
 * - Telegram Desktop's chat export (Settings > Advanced > Export Telegram data, or a chat's ⋮ > Export chat history), in its JSON form (result.json) or its
 *   HTML form (messages.html, messages2.html ...): every link of every message, with the message's text as the note, its #hashtags as tags, its date,
 *   and the picture of the post when the export's folder or its .zip is picked (photos/…_thumb.jpg).
 * - A browser's bookmarks file (the Netscape HTML that Chrome, Firefox and the others export): its folders become tags.
 * - Pulse's own export (bookmarks JSON), and any text file: every address in it.
 */
object BookmarkImport {

    class Result(val items: List<Bookmark>, val media: Map<String, String>, val chats: Int, val messages: Int)

    private class Src(val name: String, val text: String)

    /** Reads the picked files (a .zip, result.json, messages*.html, a bookmarks .html, .txt...) into bookmarks; pictures are copied where they can be reached. */
    fun fromFiles(c: Context, uris: List<Uri>): Result {
        // (a lone result.json or messages.html has no folder beside it: its pictures cannot be reached, only the links come in)
        val all = ArrayList<Bookmark>(); var chats = 0; var msgs = 0
        for (u in uris) {
            val name = displayName(c, u).lowercase()
            if (name.endsWith(".zip") || c.contentResolver.getType(u)?.contains("zip") == true) {
                val r = fromZip(c, u); all += r.items; chats += r.chats; msgs += r.messages
                continue
            }
            val text = runCatching { c.contentResolver.openInputStream(u)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull() ?: continue
            val r = parse(listOf(Src(name, text)))
            all += r.items; chats += r.chats; msgs += r.messages
        }
        return Result(all, emptyMap(), chats, msgs)
    }

    /** The export's whole folder (picked with the system's folder picker): its result.json or messages*.html, and the pictures beside them. */
    fun fromTree(c: Context, tree: Uri): Result {
        val root = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val files = HashMap<String, Uri>()
        fun walk(doc: Uri, prefix: String, depth: Int) {
            if (depth > 3) return
            val kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(doc))
            runCatching {
                c.contentResolver.query(kids, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE), null, null, null)?.use { cur ->
                    while (cur.moveToNext()) {
                        val id = cur.getString(0); val n = cur.getString(1) ?: continue; val mime = cur.getString(2).orEmpty()
                        val u = DocumentsContract.buildDocumentUriUsingTree(tree, id)
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            // the folders of a Telegram export that hold what is linked: the pictures; the chats of a full export
                            if (n == "photos" || n == "video_files" || n == "files" || n == "chats" || n.startsWith("chat_")) walk(u, "$prefix$n/", depth + 1)
                        } else files["$prefix$n"] = u
                    }
                }
            }
        }
        walk(root, "", 0)
        val texts = files.filterKeys { k -> val n = k.substringAfterLast('/'); n == "result.json" || (n.startsWith("messages") && n.endsWith(".html")) || (n.endsWith(".json") || n.endsWith(".txt")) && !k.contains('/') }
            .map { (k, u) -> Src(k, runCatching { c.contentResolver.openInputStream(u)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull().orEmpty()) }
            .sortedWith(compareBy({ it.name.count { ch -> ch == '/' } }, { htmlOrder(it.name) }))
        val r = parse(texts)
        val got = copyMedia(c, r) { path -> files[path]?.let { u -> c.contentResolver.openInputStream(u) } }
        return Result(r.items.map { b -> got[b.id]?.let { b.copy(image = it) } ?: b }, emptyMap(), r.chats, r.messages)
    }

    private fun fromZip(c: Context, u: Uri): Result {
        // first pass: the texts (the pictures are only known once the messages are read)
        val texts = ArrayList<Src>()
        runCatching {
            c.contentResolver.openInputStream(u)?.use { ins ->
                ZipInputStream(ins.buffered()).use { z ->
                    var e = z.nextEntry
                    while (e != null) {
                        val n = e.name.substringAfterLast('/')
                        if (!e.isDirectory && (n == "result.json" || (n.startsWith("messages") && n.endsWith(".html")) || n.endsWith(".json") || n.endsWith(".txt")) && e.size < 200L * 1024 * 1024)
                            texts += Src(stripTop(e.name), z.readBytes().toString(Charsets.UTF_8))
                        e = z.nextEntry
                    }
                }
            }
        }
        texts.sortWith(compareBy({ it.name.count { ch -> ch == '/' } }, { htmlOrder(it.name) }))
        val r = parse(texts)
        if (r.media.isEmpty()) return r
        // second pass: only the pictures the links point to
        val want = r.media.entries.groupBy({ it.value }, { it.key })
        val got = HashMap<String, String>()
        runCatching {
            c.contentResolver.openInputStream(u)?.use { ins ->
                ZipInputStream(ins.buffered()).use { z ->
                    var e = z.nextEntry
                    while (e != null) {
                        val ids = want[stripTop(e.name)]
                        val bytes = if (!e.isDirectory && ids != null) readCapped(z) else null
                        if (bytes != null && ids != null) for (id in ids) { val f = File(Bookmarks.mediaDir(c), "$id.jpg"); f.writeBytes(bytes); got[id] = Uri.fromFile(f).toString() }
                        e = z.nextEntry
                    }
                }
            }
        }
        return Result(r.items.map { b -> got[b.id]?.let { b.copy(image = it) } ?: b }, emptyMap(), r.chats, r.messages)
    }

    /** A zip made of the export's folder keeps the folder's name in front of every path ("ChatExport_2024-01-01/photos/…"): the paths of the messages have none. */
    private fun stripTop(p: String): String {
        val parts = p.split('/')
        return if (parts.size > 1 && (parts[0].startsWith("ChatExport") || parts[0].startsWith("Telegram") || parts[0].startsWith("DataExport"))) parts.drop(1).joinToString("/") else p
    }

    private fun htmlOrder(n: String): Int = Regex("messages(\\d*)\\.html$").find(n)?.groupValues?.get(1)?.let { if (it.isEmpty()) 1 else it.toIntOrNull() ?: 0 } ?: 0

    private fun readCapped(ins: java.io.InputStream, cap: Int = 4 * 1024 * 1024): ByteArray? {
        val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(16 * 1024); var total = 0
        while (true) { val n = ins.read(buf); if (n < 0) break; total += n; if (total > cap) return null; out.write(buf, 0, n) }
        return out.toByteArray()
    }

    private fun copyMedia(c: Context, r: Result, open: (String) -> java.io.InputStream?): Map<String, String> {
        val got = HashMap<String, String>()
        for ((id, path) in r.media) runCatching {
            val bytes = open(path)?.use { readCapped(it) } ?: return@runCatching
            val f = File(Bookmarks.mediaDir(c), "$id.jpg"); f.writeBytes(bytes); got[id] = Uri.fromFile(f).toString()
        }
        return got
    }

    fun displayName(c: Context, u: Uri): String = runCatching {
        c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: u.lastPathSegment.orEmpty().substringAfterLast('/')

    // ---------- parsing ----------

    private class Acc { val items = ArrayList<Bookmark>(); val media = HashMap<String, String>(); var chats = 0; var msgs = 0 }

    private fun parse(srcs: List<Src>): Result {
        val a = Acc()
        for (s in srcs) {
            val t = s.text.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
            when {
                t.startsWith("{") || t.startsWith("[") -> parseJson(t, a)
                t.contains("NETSCAPE-Bookmark-file", true) || Regex("(?i)<DT>\\s*<A\\s+HREF=").containsMatchIn(t) -> parseNetscape(t, a)
                t.contains("class=\"message ") || t.contains("class=\"history\"") -> parseTelegramHtml(t, s.name, a)
                WA_LINE.containsMatchIn(t.take(4000)) -> parseWhatsApp(t, s.name, a)
                else -> parsePlain(t, a)
            }
        }
        return Result(a.items, a.media, a.chats, a.msgs)
    }

    private fun parseJson(t: String, a: Acc) {
        val root: Any = runCatching { if (t.startsWith("[")) JSONArray(t) else JSONObject(t) }.getOrNull() ?: return
        if (root is JSONArray) {
            // Pulse's own export: a list of bookmarks
            for (i in 0 until root.length()) root.optJSONObject(i)?.let(Bookmark::from)?.let { a.items += it.copy(id = java.util.UUID.randomUUID().toString(), source = it.source.ifBlank { "import" }) }
            return
        }
        root as JSONObject
        if (root.optString("app") == "pulse-bookmarks") { root.optJSONArray("items")?.let { parseJson(it.toString(), a) }; return }
        // a full Telegram export holds many chats; a chat's own export is one chat
        val chats = ArrayList<JSONObject>()
        root.optJSONObject("chats")?.optJSONArray("list")?.let { l -> for (i in 0 until l.length()) l.optJSONObject(i)?.let { chats += it } }
        root.optJSONObject("left_chats")?.optJSONArray("list")?.let { l -> for (i in 0 until l.length()) l.optJSONObject(i)?.let { chats += it } }
        if (root.has("messages")) chats += root
        for (ch in chats) {
            val msgs = ch.optJSONArray("messages") ?: continue
            a.chats++
            val chatName = if (ch.optString("type") == "saved_messages") "" else ch.optString("name")
            for (i in 0 until msgs.length()) {
                val m = msgs.optJSONObject(i) ?: continue
                if (m.optString("type", "message") != "message") continue
                a.msgs++
                val ents = m.optJSONArray("text_entities") ?: (m.opt("text") as? JSONArray)
                val plain = StringBuilder(); val links = ArrayList<Pair<String, String>>(); val tags = ArrayList<String>()
                if (ents != null) for (j in 0 until ents.length()) {
                    val e = ents.opt(j)
                    if (e is String) { plain.append(e); continue }
                    val o = e as? JSONObject ?: continue
                    val tx = o.optString("text"); plain.append(tx)
                    when (o.optString("type")) {
                        "link" -> links += (if (tx.contains("://")) tx else "https://$tx") to ""
                        "text_link" -> links += o.optString("href") to tx
                        "hashtag" -> tags += tx.removePrefix("#")
                    }
                } else plain.append(m.optString("text"))
                val text = plain.toString()
                // addresses written in the text without an entity (old exports)
                for (u in Bookmarks.linksIn(text)) if (links.none { Bookmarks.normalize(it.first) == Bookmarks.normalize(u) }) links += u to ""
                if (links.isEmpty()) continue
                val time = m.optString("date_unixtime").toLongOrNull()?.times(1000) ?: isoTime(m.optString("date"))
                val pic = m.optString("thumbnail").ifBlank { m.optString("photo") }.takeIf { it.isNotBlank() && !it.startsWith("(") }
                addMessage(a, links, text, (tags + Bookmarks.hashtagsIn(text)).distinctBy { Bookmarks.fold(it) }, time, chatName, m.optString("forwarded_from"), pic)
            }
        }
    }

    private fun parseTelegramHtml(t: String, name: String, a: Acc) {
        if (htmlOrder(name.substringAfterLast('/')) <= 1) a.chats++
        val chatName = Regex("<div class=\"text bold\">\\s*(.*?)\\s*</div>", RegexOption.DOT_MATCHES_ALL).find(t.substringBefore("class=\"history\""))?.groupValues?.get(1)?.let { unescape(strip(it)) }.orEmpty()
        val parts = t.split("<div class=\"message ")
        for (p in parts.drop(1)) {
            if (p.startsWith("service")) continue
            a.msgs++
            val textHtml = Regex("<div class=\"text\">(.*?)</div>", RegexOption.DOT_MATCHES_ALL).findAll(p).map { it.groupValues[1] }.joinToString("\n")
            val links = ArrayList<Pair<String, String>>()
            Regex("<a[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>", RegexOption.DOT_MATCHES_ALL).findAll(textHtml).forEach { m ->
                val href = unescape(m.groupValues[1]); val label = unescape(strip(m.groupValues[2])).trim()
                if (href.startsWith("http", true)) links += href to (if (label.contains("://") || Bookmarks.normalize(label) == Bookmarks.normalize(href)) "" else label)
            }
            val text = unescape(strip(textHtml.replace(Regex("(?i)<br\\s*/?>"), "\n"))).trim()
            for (u in Bookmarks.linksIn(text)) if (links.none { Bookmarks.normalize(it.first) == Bookmarks.normalize(u) }) links += u to ""
            if (links.isEmpty()) continue
            val time = Regex("title=\"(\\d{2})\\.(\\d{2})\\.(\\d{4}) (\\d{2}):(\\d{2}):(\\d{2})(?: UTC([+-]\\d{2}):(\\d{2}))?\"").find(p)?.groupValues?.let { g ->
                val tz = if (g[7].isNotEmpty()) TimeZone.getTimeZone("GMT${g[7]}:${g[8]}") else TimeZone.getDefault()
                Calendar.getInstance(tz).apply { set(g[3].toInt(), g[2].toInt() - 1, g[1].toInt(), g[4].toInt(), g[5].toInt(), g[6].toInt()); set(Calendar.MILLISECOND, 0) }.timeInMillis
            } ?: System.currentTimeMillis()
            val fwd = Regex("<div class=\"forwarded body\">.*?<div class=\"from_name\">\\s*(.*?)\\s*(?:<span|</div>)", RegexOption.DOT_MATCHES_ALL).find(p)?.groupValues?.get(1)?.let { unescape(strip(it)).trim() }.orEmpty()
            val pic = Regex("<img class=\"(?:photo|video_file|sticker)\"[^>]*src=\"([^\"]+)\"").find(p)?.groupValues?.get(1)?.let { unescape(it) }
                ?: Regex("<a class=\"photo_wrap[^\"]*\" href=\"([^\"]+)\"").find(p)?.groupValues?.get(1)?.let { unescape(it) }
            addMessage(a, links, text, Bookmarks.hashtagsIn(text), time, chatName, fwd, pic?.takeIf { !it.startsWith("http") })
        }
    }

    private fun addMessage(a: Acc, links: List<Pair<String, String>>, text: String, tags: List<String>, time: Long, chat: String, fwd: String, pic: String?, app: String = "Telegram", sender: String = "") {
        // the message without its addresses is the note (a message that is only the link has no note)
        var note = text
        for ((u, _) in links) note = note.replace(u, " ")
        for (u in Bookmarks.linksIn(note)) note = note.replace(u, " ")
        note = note.lines().joinToString("\n") { it.trim().replace(Regex("\\s{2,}"), " ") }.replace(Regex("\n{3,}"), "\n\n").trim().take(2000)
        if (fwd.isNotBlank()) note = if (note.isEmpty()) "↪ $fwd" else "↪ $fwd\n$note"
        val src = listOf(app, chat, sender).filter { it.isNotBlank() }.distinct().joinToString(" · ")
        links.distinctBy { Bookmarks.normalize(it.first) }.forEachIndexed { i, (u, label) ->
            val b = Bookmarks.of(u, note, title = label, added = time + i, source = src, tags = tags)
            a.items += b
            if (pic != null) a.media[b.id] = pic
        }
    }

    // a line that starts a WhatsApp message: "12.03.2024 14:22 - Ad: ..." (Android), "[12.03.24, 14:22:05] Ad: ..." (iPhone), "3/12/24, 2:22 PM - Name: ..." (English)
    private val WA_LINE = Regex("""(?m)^\u200E?\[?(\d{1,2})[./-](\d{1,2})[./-](\d{2,4}),? (\d{1,2}):(\d{2})(?::(\d{2}))?(?:\s?([AaPp])\.?[Mm]\.?)?\]?(?: -|:)? ([^:\n]{1,60}): ?(.*)$""")
    private val WA_FILE = Regex("""(?i)([\w-]+\.(?:jpe?g|png|webp|gif))\s*\((?:file attached|dosya ekli)\)|<(?:attached|ekli): ([^>]+\.(?:jpe?g|png|webp|gif))>""")

    /**
     * WhatsApp's "Export chat" (the chat's ⋮ > More > Export chat): a .txt, or a .zip with the .txt and the pictures. Every link of every message comes in,
     * with the message as the note, the sender beside it, and the message's picture where the zip holds it.
     */
    private fun parseWhatsApp(t: String, name: String, a: Acc) {
        a.chats++
        val chat = name.substringAfterLast('/').removeSuffix(".txt").replace(Regex("(?i)^WhatsApp (Chat with|Sohbeti -|ile sohbet)\\s*"), "").replace(Regex("(?i)^WhatsApp\\s*"), "").trim()
        val starts = WA_LINE.findAll(t).toList()
        // day and month order: a first number above 12 anywhere means day first (Turkish and most of Europe); a second above 12, month first (US)
        val dayFirst = starts.any { it.groupValues[1].toInt() > 12 } || starts.none { it.groupValues[2].toInt() > 12 }
        starts.forEachIndexed { i, m ->
            val body = (m.groupValues[9] + t.substring(m.range.last + 1, if (i + 1 < starts.size) starts[i + 1].range.first else t.length)).trim()
            a.msgs++
            val links = Bookmarks.linksIn(body).map { it to "" }
            if (links.isEmpty()) return@forEachIndexed
            val g = m.groupValues
            val (d, mo) = if (dayFirst) g[1].toInt() to g[2].toInt() else g[2].toInt() to g[1].toInt()
            var y = g[3].toInt(); if (y < 100) y += 2000
            var h = g[4].toInt(); val ap = g[7].lowercase(); if (ap == "p" && h < 12) h += 12; if (ap == "a" && h == 12) h = 0
            val time = Calendar.getInstance().apply { set(y, mo - 1, d, h, g[5].toInt(), g[6].toIntOrNull() ?: 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
            val pic = WA_FILE.find(body)?.let { f -> f.groupValues[1].ifEmpty { f.groupValues[2] } }
            val text = body.replace(WA_FILE, "").trim()
            addMessage(a, links, text, Bookmarks.hashtagsIn(text), time, chat, "", pic, "WhatsApp", g[8].trim())
        }
    }

    private fun parseNetscape(t: String, a: Acc) {
        val folders = ArrayList<String>()
        val tok = Regex("(?is)<H3[^>]*>(.*?)</H3>|<A\\s([^>]*)>(.*?)</A>|</DL>")
        for (m in tok.findAll(t)) {
            when {
                m.value.startsWith("</", true) -> if (folders.isNotEmpty()) folders.removeAt(folders.size - 1)
                m.groupValues[1].isNotEmpty() || m.value.startsWith("<H3", true) -> folders += unescape(strip(m.groupValues[1])).trim()
                else -> {
                    val attrs = m.groupValues[2]
                    fun attr(n: String) = Regex("(?i)\\b$n\\s*=\\s*\"([^\"]*)\"").find(attrs)?.groupValues?.get(1)?.let { unescape(it) }.orEmpty()
                    val href = attr("HREF"); if (!href.startsWith("http", true)) continue
                    val added = attr("ADD_DATE").toLongOrNull()?.let { if (it > 100_000_000_000L) it / 1000 else it * 1000 } ?: System.currentTimeMillis()
                    // the browser's own top folders ("Bookmarks bar", "Other bookmarks") are not tags
                    val skip = setOf("bookmarks bar", "other bookmarks", "mobile bookmarks", "bookmarks toolbar", "bookmarks menu", "yer işaretleri çubuğu", "diğer yer işaretleri", "mobil yer işaretleri")
                    val tags = (folders.filter { it.isNotBlank() && it.lowercase() !in skip } + attr("TAGS").split(',').map { it.trim() }.filter { it.isNotEmpty() }).distinctBy { Bookmarks.fold(it) }
                    a.items += Bookmarks.of(href, title = unescape(strip(m.groupValues[3])), added = added, source = "Browser", tags = tags)
                }
            }
        }
    }

    private fun parsePlain(t: String, a: Acc) {
        val now = System.currentTimeMillis()
        t.lines().forEachIndexed { i, line ->
            for (u in Bookmarks.linksIn(line)) {
                val note = line.replace(u, " ").trim().trim('-', '*', '•', ':', '|').trim()
                a.items += Bookmarks.of(u, note, added = now - i, source = "import", tags = Bookmarks.hashtagsIn(line))
            }
        }
    }

    /** Text shared to Pulse (one message, or many forwarded at once from Telegram): one bookmark per address. */
    fun fromSharedText(text: String, subject: String = ""): List<Bookmark> {
        val links = Bookmarks.linksIn(text)
        var note = text; for (u in links) note = note.replace(u, " ")
        note = note.lines().joinToString("\n") { it.trim() }.replace(Regex("\n{3,}"), "\n\n").trim()
        val tags = Bookmarks.hashtagsIn(text)
        val now = System.currentTimeMillis()
        return links.mapIndexed { i, u ->
            // several links shared at once: each keeps only its own line as the note, not the whole message
            val own = if (links.size > 1) text.lines().firstOrNull { it.contains(u) }?.replace(u, " ")?.trim()?.trim('-', '*', '•', ':', '|')?.trim().orEmpty() else note
            Bookmarks.of(u, own.take(2000), title = if (links.size == 1) subject.takeIf { s -> s.isNotBlank() && !s.contains("://") }.orEmpty() else "", added = now - i, tags = tags)
        }
    }

    private fun isoTime(s: String): Long = runCatching {
        val m = Regex("(\\d{4})-(\\d{2})-(\\d{2})T(\\d{2}):(\\d{2}):(\\d{2})").find(s)!!.groupValues
        Calendar.getInstance().apply { set(m[1].toInt(), m[2].toInt() - 1, m[3].toInt(), m[4].toInt(), m[5].toInt(), m[6].toInt()); set(Calendar.MILLISECOND, 0) }.timeInMillis
    }.getOrDefault(System.currentTimeMillis())

    private fun strip(h: String) = h.replace(Regex("<[^>]+>"), "")

    fun unescape(s: String): String = s.replace(Regex("&(#x[0-9a-fA-F]+|#\\d+|[a-zA-Z]+);")) { m ->
        val v = m.groupValues[1]
        when {
            v.startsWith("#x") || v.startsWith("#X") -> v.drop(2).toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
            v.startsWith("#") -> v.drop(1).toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
            else -> when (v) { "amp" -> "&"; "lt" -> "<"; "gt" -> ">"; "quot" -> "\""; "apos" -> "'"; "nbsp" -> " "; "ndash" -> "–"; "mdash" -> "—"; "hellip" -> "…"; "laquo" -> "«"; "raquo" -> "»"; else -> m.value }
        }
    }
}
