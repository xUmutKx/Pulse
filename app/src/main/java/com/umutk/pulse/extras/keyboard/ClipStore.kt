package com.umutk.pulse.extras.keyboard

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * One thing the clipboard held: a text, a picture or another file (a video, a zip, a document: kept as a file of the app, its name in [text] and its type in [mime]);
 * pinned ones stay until unpinned.
 */
class ClipItem(val id: Long, val text: String, val image: String?, val time: Long, val pinned: Boolean, val src: String? = null, val mime: String? = null) {
    /** A copied file that is not a picture (a video, a zip, a document): it is pasted as a file and shown with its name. */
    val isFile: Boolean get() = image != null && mime != null && !mime.startsWith("image/")
}

/**
 * Everything copied while the keyboard is the input method, kept on the phone: texts and pictures, newest first, pinned ones on top. Unpinned ones are
 * dropped after the time set in the keyboard settings (an hour to a week, or never: the default).
 */
object ClipStore {
    private fun file(c: Context) = File(c.filesDir, "kbd_clips.json")
    private fun dir(c: Context) = File(c.filesDir, "clips")
    private var items = listOf<ClipItem>()
    private var loaded = false

    /** The files changed on disk (an import): read them again at the next use. */
    @Synchronized fun reload() { loaded = false; items = emptyList() }

    private fun read(c: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val a = JSONArray(file(c).readText())
            items = (0 until a.length()).map { i -> a.getJSONObject(i).let { o -> ClipItem(o.getLong("id"), o.optString("t"), o.optString("i").ifEmpty { null }, o.getLong("time"), o.optBoolean("pin"), o.optString("s").ifEmpty { null }, o.optString("m").ifEmpty { null }) } }
        }
    }

    private fun write(c: Context) {
        runCatching { file(c).writeText(JSONArray(items.map { JSONObject().put("id", it.id).put("t", it.text).put("i", it.image ?: "").put("time", it.time).put("pin", it.pinned).put("s", it.src ?: "").put("m", it.mime ?: "") }).toString()) }
    }

    /** The newest copied item (text or picture) comes first, then the pinned ones, then the rest, newest first. */
    private fun sorted(l: List<ClipItem>): List<ClipItem> {
        val first = l.maxByOrNull { it.time } ?: return l
        val rest = (l - first).sortedWith(compareByDescending<ClipItem> { it.pinned }.thenByDescending { it.time })
        return listOf(first) + rest
    }

    /** The items now (old unpinned ones dropped first). */
    @Synchronized fun load(c: Context, forceSourceCheck: Boolean = false): List<ClipItem> {
        read(c)
        // 0 hours = for ever; otherwise the unpinned ones older than that go
        // texts stay the chosen time (a week by default); pictures and screenshots at most four days (they are big), unless "never delete" was chosen
        val hours = KeyboardPrefs.clipHours
        val limit = if (hours <= 0) Long.MIN_VALUE else System.currentTimeMillis() - hours * 3_600_000L
        val imgLimit = if (hours <= 0) Long.MIN_VALUE else System.currentTimeMillis() - minOf(hours, IMAGE_HOURS) * 3_600_000L
        val nowMs = System.currentTimeMillis()
        val checkGone = forceSourceCheck || nowMs - lastGoneCheck > 20_000L
        if (checkGone) lastGoneCheck = nowMs
        // a picture whose original was deleted elsewhere (the gallery, Files) leaves the clipboard too
        // a picture whose own copy is gone (the app's storage was cleared, a cleaner took it) would stay as an empty tile: it leaves the list, pinned or not
        val keep = items.filter { (it.pinned || it.time >= (if (it.image != null) imgLimit else limit)) && !(checkGone && !it.pinned && it.src != null && originalGone(c, it.src)) && (it.image == null || File(it.image).let { f -> f.isFile && f.length() > 0 }) }
        if (keep.size != items.size) { drop(c, items - keep.toSet()); items = keep; write(c) }
        // the same text or the same picture copied again is one item (the newest time, pinned when any copy was): copies already saved are merged for good
        val merged = collapse(items)
        if (merged.size != items.size) { drop(c, items.filter { it.image != null && merged.none { m -> m.image == it.image } }); items = merged; write(c) }
        return sorted(items)
    }

    /** One item per text (spaces, invisible marks and Unicode forms not counted) or picture: the newest copy's text and time, the oldest id, the pin kept. */
    private fun collapse(l: List<ClipItem>): List<ClipItem> {
        val groups = LinkedHashMap<String, MutableList<ClipItem>>()
        l.forEach { groups.getOrPut(sameKey(it)) { mutableListOf() }.add(it) }
        if (groups.size == l.size) return l
        return groups.values.map { g ->
            if (g.size == 1) g[0] else {
                val newest = g.maxByOrNull { it.time }!!
                val keepId = g.minByOrNull { it.id }!!.id
                ClipItem(keepId, newest.text, newest.image, newest.time, g.any { it.pinned }, newest.src ?: g.firstNotNullOfOrNull { it.src }, newest.mime)
            }
        }
    }

    private val headKeys = java.util.concurrent.ConcurrentHashMap<String, String>()
    private fun sameKey(it: ClipItem): String = it.image?.let { path ->
        headKeys.getOrPut(path) {
            runCatching {
                // the start and the end of the file: two screenshots of one screen begin alike (the status bar, the top of the app), and were taken for one
                val f = File(path); val len = f.length()
                java.io.RandomAccessFile(f, "r").use { r ->
                    val head = ByteArray(minOf(len, 16_384L).toInt()); r.readFully(head)
                    val tail = ByteArray(minOf(len, 16_384L).toInt()); r.seek(len - tail.size); r.readFully(tail)
                    "img:$len:${head.contentHashCode()}:${tail.contentHashCode()}"
                }
            }.getOrDefault("img:$path")
        }
    } ?: "txt:${squash(it.text)}"

    private var lastGoneCheck = 0L
    /** How long an unpinned picture stays at most (four days). */
    const val IMAGE_HOURS = 96

    /** True when the file or media item the picture was copied from no longer exists. A source that cannot be asked about counts as there. */
    private fun originalGone(c: Context, src: String): Boolean = runCatching {
        val u = Uri.parse(src)
        when (u.scheme) {
            // a screenshot is first written as ".pending-<time>-name" and renamed when done: the finished name counts as the same picture
            "file" -> { val f = File(u.path.orEmpty()); !f.exists() && !File(f.parentFile, f.name.replace(Regex("^\\.(pending|trashed)-\\d+-"), "")).exists() && !f.name.startsWith(".pending-") }
            // only the gallery's own items can be asked: a screenshot's share link (System UI, a screenshot app) stops answering after a while, and the
            // picture is not gone because of that (the screenshots left the clipboard as soon as its list was opened)
            "content" -> u.authority == android.provider.MediaStore.AUTHORITY &&
                (c.contentResolver.query(u, arrayOf(android.provider.MediaStore.MediaColumns._ID), null, null, null)?.use { it.count == 0 } ?: false)
            else -> false
        }
    }.getOrDefault(false)

    /** Only the keyboard's own copies (in its clips folder) are ever deleted: never the picture the item was copied from. */
    private fun drop(c: Context, gone: List<ClipItem>) {
        val own = dir(c).canonicalPath + File.separator
        gone.forEach { g -> g.image?.let { p -> val f = File(p); if (f.canonicalPath.startsWith(own)) { f.delete(); f.parentFile?.takeIf { d -> d.canonicalPath + File.separator != own && d.listFiles().isNullOrEmpty() }?.delete() } } }
    }

    /** Two copies of one text being written: the same start (at least 60% of the shorter, 12+ letters) or one holds the other. */
    private fun sameDraft(a: String, b: String): Boolean {
        val short = minOf(a.length, b.length)
        if (short < 12) return false
        if (a.contains(b) || b.contains(a)) return true
        var i = 0; while (i < short && a[i] == b[i]) i++
        return i >= short * 6 / 10
    }

    private val invisible = Regex("[\\p{Cf}\\u00AD\\u034F\\u115F\\u1160\\u3164\\uFFA0\\uFE0E\\uFE0F]")
    private val anySpace = Regex("[\\s\\p{Z}\\u0085]+")
    /** The text as compared: one Unicode form (NFC), invisible marks (zero-width, BOM, soft hyphen, filler) out, every kind of space or line break one space, no ends. */
    fun squash(s: String): String = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFC).replace("\r\n", "\n").replace(invisible, "").replace(anySpace, " ").trim()
    /** True when two clipboard texts are the same copy. */
    fun sameText(a: String, b: String): Boolean = a == b || squash(a) == squash(b)

    @Synchronized fun addText(c: Context, t: String): List<ClipItem> {
        read(c)
        val text = t.trim()
        if (text.isEmpty() || text.length > 300_000) return load(c)
        val now = System.currentTimeMillis()
        // the same text, and (merge on, the default) every shorter copy the new one grows out of: the part copied first, or a copy of a few minutes
        // ago that the new one holds whole (the start the same and more around it); only the new, whole text is kept
        val n = squash(text)
        if (n.isEmpty()) return load(c)
        // the same text (pinned or not) is always the one item; the looser merges below never touch a pinned one
        val gone = items.filter { it.image == null }.filter { old ->
            // spaces and line breaks are not counted (a text written on and copied again often has one more or one less)
            val o = squash(old.text)
            // a pinned text written on and copied again (the new one starts with it): the pinned item is brought up to date, never a second one
            if (old.pinned) return@filter o == n || (o.length >= 4 && o.length < n.length && n.startsWith(o))
            o == n || (KeyboardPrefs.mergeClipPrefixes && o.length >= 4 && o.length < n.length &&
                (n.startsWith(o) || (now - old.time < 10 * 60_000L && n.contains(o)))) ||
                // a new version of the same text (edited and copied again within 10 minutes): it takes the old one's place instead of a fourth and fifth copy
                (KeyboardPrefs.mergeClipPrefixes && !old.pinned && now - old.time < 10 * 60_000L && sameDraft(o, n))
        }
        // the same thing copied twice in a row (Circle to Search copies the text and then the text once more, a part of it or with a line around it): a text of the last
        // two minutes that already holds the new one whole stays the one item (it only moves to the top), so one copy makes one item
        val nsq = n
        val holder = items.filter { it.image == null && it.id !in gone.map { g -> g.id } && now - it.time < 120_000L }.maxByOrNull { it.time }
            ?.takeIf { KeyboardPrefs.mergeClipPrefixes && nsq.length >= 2 && squash(it.text).let { o -> o.length > nsq.length && o.contains(nsq) } }
        if (holder != null) {
            items = items.filter { it !in gone }.map { if (it.id == holder.id) ClipItem(it.id, it.text, null, now, it.pinned || gone.any { g -> g.pinned }, it.src) else it }
            write(c); return load(c)
        }
        val keepPin = gone.any { it.pinned }
        // the item that held this very text keeps its id (a shortcut or an open menu still points at it); it only gets the new time and goes to the top
        val same = gone.filter { squash(it.text) == n }.minByOrNull { it.id }
        items = items.filter { it !in gone } + ClipItem(same?.id ?: now, text, null, now, keepPin, same?.src)
        trim(c); write(c)
        return load(c)
    }

    /** A picture copied: its bytes are kept in the app's files (the source may go away). Blocking: call off the main thread. */
    @Synchronized fun addImage(c: Context, uri: Uri): List<ClipItem> {
        read(c)
        val source = uri.toString()
        if (items.any { it.src == source && it.image?.let { path -> File(path).isFile } == true }) return load(c)
        runCatching {
            dir(c).mkdirs()
            // two pictures copied in the same moment (several screenshots, a few photos copied at once) never share an id or a file name
            val now = nextId()
            val f = File(dir(c), "$now.img")
            c.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } } ?: return load(c)
            if (f.length() == 0L || f.length() > 48_000_000L) { f.delete(); return load(c) }
            // a real picture file, not an ".img" no viewer opens: PNG or JPEG by the first bytes
            val head = ByteArray(12).also { b -> f.inputStream().use { it.read(b) } }
            // a HEIC / HEIF / AVIF photo (the camera's own format on many phones) is turned into a JPEG, so every app takes it
            val heif = String(head, 4, 4, Charsets.ISO_8859_1) == "ftyp" && String(head, 8, 4, Charsets.ISO_8859_1).lowercase().let { it.startsWith("hei") || it.startsWith("mif") || it.startsWith("avi") }
            if (heif) {
                val jpg = File(dir(c), "$now.jpg")
                val ok = runCatching {
                    // ImageDecoder turns the picture the way the camera held the phone (a photo taken upright stays upright); BitmapFactory leaves it on its side
                    val bmp = if (android.os.Build.VERSION.SDK_INT >= 28) android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(f)) { d, _, _ ->
                        d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE; d.setTargetSampleSize(2)
                    } else android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 })
                    bmp != null && jpg.outputStream().use { o -> bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, o) }
                }.getOrDefault(false)
                if (ok) { f.delete(); items = items + ClipItem(now, "", jpg.path, now, false, source); trim(c); write(c); return load(c) }
            }
            val real = File(dir(c), "$now." + if (head[0] == 0x89.toByte() && head[1] == 'P'.code.toByte()) "png" else "jpg")
            val path = if (f.renameTo(real)) real.path else f.path
            items = items + ClipItem(now, "", path, now, false, source)
            trim(c); write(c)
        }
        return load(c)
    }

    /** A time-based id no other item has (two copies in the same millisecond used to share one, and one of them was lost). */
    private fun nextId(): Long = maxOf(System.currentTimeMillis(), (items.maxOfOrNull { it.id } ?: 0L) + 1)

    /** A file that is still being written (a screenshot the moment it appears) is waited for until its size stops changing, at most about two seconds. Blocking. */
    fun settle(f: File) {
        var last = -1L
        for (i in 0 until 8) {
            val n = f.length()
            if (n > 0 && n == last) return
            last = n; Thread.sleep(250)
        }
    }

    /**
     * A copied file that is not a picture (a zip, a document, a video, music): kept in the app's files under its own name, so it can be pasted later from the clipboard
     * like a picture. Returns the list and the item, or a null item when it could not be read or is bigger than 512 MB. Blocking: call off the main thread.
     */
    @Synchronized fun addFile(c: Context, uri: Uri, mime: String): Pair<List<ClipItem>, ClipItem?> {
        read(c)
        val source = uri.toString()
        items.firstOrNull { it.src == source && it.image?.let { path -> File(path).isFile } == true }?.let { return load(c) to it }
        val item = runCatching {
            val name = (runCatching { c.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { q -> if (q.moveToFirst()) q.getString(0) else null } }.getOrNull()
                ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file").replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "file" }
            val size = runCatching { c.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)?.use { q -> if (q.moveToFirst() && !q.isNull(0)) q.getLong(0) else -1L } }.getOrNull() ?: -1L
            if (size > 512L * 1024 * 1024) return@runCatching null
            val now = nextId()
            val d = File(dir(c), "f$now").apply { mkdirs() }
            val f = File(d, name)
            c.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } } ?: run { d.deleteRecursively(); return@runCatching null }
            if (f.length() == 0L || f.length() > 512L * 1024 * 1024) { d.deleteRecursively(); return@runCatching null }
            ClipItem(now, name, f.path, now, false, source, mime.ifBlank { "application/octet-stream" }).also { items = items + it; trim(c); write(c) }
        }.getOrNull()
        val l = load(c)
        // the same file copied before is one item (collapse kept the older one)
        return l to (item?.let { n -> l.firstOrNull { it.id == n.id } ?: l.firstOrNull { it.isFile && it.text == n.text } })
    }

    private fun trim(c: Context) {
        val un = items.filter { !it.pinned }.sortedByDescending { it.time }
        // no limit unless the person set one in the keyboard settings (then that many unpinned items stay, the oldest go first)
        val max = if (KeyboardPrefs.clipLimitOn) KeyboardPrefs.clipLimit.coerceAtLeast(10) else Int.MAX_VALUE
        if (un.size > max) { val gone = un.drop(max); drop(c, gone); items = items - gone.toSet() }
    }

    /**
     * A picture pasted from the bar stays in the clipboard: it is added when it is not there yet, and it is no longer tied to its original
     * (a screenshot pasted and then deleted from the gallery used to leave the clipboard with it).
     */
    @Synchronized fun keepPasted(c: Context, f: File): List<ClipItem> {
        read(c)
        val source = Uri.fromFile(f).toString()
        if (items.none { it.src == source && it.image?.let { p -> File(p).isFile } == true }) addImage(c, Uri.fromFile(f))
        read(c)
        items = items.map { if (it.src == source) ClipItem(it.id, it.text, it.image, it.time, it.pinned, null, it.mime) else it }
        write(c)
        return load(c)
    }

    /** The clipboard item that was pasted no longer follows its original. */
    @Synchronized fun keepItem(c: Context, id: Long): List<ClipItem> {
        read(c)
        items = items.map { if (it.id == id && it.src != null) ClipItem(it.id, it.text, it.image, it.time, it.pinned, null, it.mime) else it }
        write(c)
        return load(c)
    }

    @Synchronized fun togglePin(c: Context, id: Long): List<ClipItem> {
        read(c); items = items.map { if (it.id == id) ClipItem(it.id, it.text, it.image, it.time, !it.pinned, it.src, it.mime) else it }; write(c); return load(c)
    }

    @Synchronized fun delete(c: Context, ids: Set<Long>): List<ClipItem> {
        read(c); val gone = items.filter { it.id in ids }; drop(c, gone); items = items - gone.toSet(); write(c); return load(c)
    }

    @Synchronized fun deleteSources(c: Context, sources: Set<String>): List<ClipItem> {
        read(c)
        val gone = items.filter { it.src in sources }
        drop(c, gone)
        items = items - gone.toSet()
        write(c)
        return load(c)
    }

    /** Everything that is not pinned. */
    @Synchronized fun clear(c: Context): List<ClipItem> {
        read(c); val gone = items.filter { !it.pinned }; drop(c, gone); items = items - gone.toSet(); write(c); return load(c)
    }
}

/** Short names for a copied text: typing the name offers the whole text (an address, a number, a phrase). */
object KeyShortcuts {
    private fun sp(c: Context) = c.getSharedPreferences("pulse_kb_shortcuts", Context.MODE_PRIVATE)
    /** A shortcut's text; {date}, {time} and {clip} in it become today's date, the time now and the last copied text. */
    fun find(c: Context, name: String): String? = sp(c).getString(name, null)?.takeIf { it.isNotEmpty() }?.let { fill(c, it) }
    private fun fill(c: Context, t: String): String {
        if ('{' !in t) return t
        val now = java.util.Date()
        var out = t.replace("{date}", android.text.format.DateFormat.getDateFormat(c).format(now)).replace("{time}", android.text.format.DateFormat.getTimeFormat(c).format(now))
        if ("{clip}" in out) {
            val clip = runCatching { (c.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).primaryClip?.getItemAt(0)?.coerceToText(c)?.toString() }.getOrNull().orEmpty()
            out = out.replace("{clip}", clip)
        }
        return out
    }
    fun put(c: Context, name: String, text: String) { sp(c).edit().putString(name, text).apply() }
    fun all(c: Context): Map<String, String> = sp(c).all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()
    fun remove(c: Context, name: String) { sp(c).edit().remove(name).apply() }
}

/**
 * Small pictures of the clipboard and the quick-paste slot, decoded once off the main thread at a small size (the longest side about [max] pixels) and kept
 * (the list scrolled and the bar redrawn decoded every picture again, from the full screenshot, which made the keyboard lag).
 */
object KbThumbs {
    private val cache = android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(48)

    fun cached(path: String, max: Int = 320): androidx.compose.ui.graphics.ImageBitmap? = cache.get("$max|$path")

    private val videoExt = setOf("mp4", "m4v", "mkv", "webm", "3gp", "mov", "avi")
    /** A video kept in the clipboard (by its name). */
    fun isVideo(path: String) = File(path).extension.lowercase() in videoExt
    /** A picture kept in the clipboard: the pictures are kept as .png, .jpg (or .img), a copied file keeps its own name. */
    fun isPicture(path: String) = File(path).extension.lowercase() in setOf("png", "jpg", "jpeg", "img", "webp", "gif", "heic", "heif", "bmp")

    /** Blocking: call off the main thread. */
    fun load(path: String, max: Int = 320): androidx.compose.ui.graphics.ImageBitmap? {
        val key = "$max|$path"
        cache.get(key)?.let { return it }
        // a copied video shows its first frame
        if (isVideo(path)) {
            val frame = runCatching {
                val r = android.media.MediaMetadataRetriever()
                try { r.setDataSource(path); r.getFrameAtTime(0)?.let { b -> android.graphics.Bitmap.createScaledBitmap(b, max, maxOf(1, max * b.height / maxOf(1, b.width)), true) } } finally { runCatching { r.release() } }
            }.getOrNull() ?: return null
            return frame.asImageBitmap().also { cache.put(key, it) }
        }
        if (!isPicture(path)) return null
        val bmp = runCatching {
            val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(path, o)
            var ss = 1
            while (maxOf(o.outWidth, o.outHeight) / (ss * 2) >= max) ss *= 2
            android.graphics.BitmapFactory.decodeFile(path, android.graphics.BitmapFactory.Options().apply { inSampleSize = ss; inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888; if (android.os.Build.VERSION.SDK_INT >= 26) inPreferredColorSpace = android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB) })
                ?: if (android.os.Build.VERSION.SDK_INT >= 28) android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(File(path))) { d, info, _ ->
                    d.setTargetSampleSize(maxOf(1, maxOf(info.size.width, info.size.height) / max)); d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE } else null
        }.getOrNull() ?: return null
        val img = bmp.asImageBitmap()
        cache.put(key, img)
        return img
    }
}
