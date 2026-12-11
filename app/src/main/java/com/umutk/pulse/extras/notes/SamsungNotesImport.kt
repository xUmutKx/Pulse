package com.umutk.pulse.extras.notes

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.geometry.Offset
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.Shell
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

/**
 * Samsung Notes (.sdocx) read into Pulse Notes.
 *
 * The .sdocx layout (a zip: note.note, pageIdInfo.dat, one .page per page, media/) and its binary records were worked out
 * from the GPL-3.0 `sdocx` crate by twangodev (see THIRD_PARTY.md); this is a small Kotlin reading of the parts a note needs:
 * the title and body text, the pen strokes of every page (points, pressure, colour, width, pen kind), and the pictures and recordings.
 * Nothing of Samsung's own code is used.
 */
object Sdocx {
    class Stroke(val pts: List<Offset>, val pressure: List<Float>, val argb: Int?, val size: Float, val pen: String)
    class Page(val width: Int, val height: Int, val strokes: List<Stroke>)
    class Media(val name: String, val bytes: ByteArray)
    class Doc(
        val title: String, val body: String, val created: Long, val modified: Long,
        val pages: List<Page>, val media: List<Media>, val locked: Boolean,
    )

    /** A little-endian reader over a byte array; every read checks the end, so a damaged file stops the note, never the app. */
    private class R(val b: ByteArray, var p: Int = 0, val end: Int = b.size) {
        fun need(n: Int) { if (n < 0 || p + n > end) throw IllegalStateException("sdocx: short record") }
        fun u8(): Int { need(1); return b[p++].toInt() and 0xFF }
        fun u16(): Int { need(2); val v = (b[p].toInt() and 0xFF) or ((b[p + 1].toInt() and 0xFF) shl 8); p += 2; return v }
        fun i16(): Int = u16().toShort().toInt()
        fun i32(): Int { need(4); var v = 0; for (k in 0 until 4) v = v or ((b[p + k].toInt() and 0xFF) shl (8 * k)); p += 4; return v }
        fun u32(): Long = i32().toLong() and 0xFFFFFFFFL
        fun i64(): Long { need(8); var v = 0L; for (k in 0 until 8) v = v or ((b[p + k].toLong() and 0xFF) shl (8 * k)); p += 8; return v }
        fun f32(): Float = java.lang.Float.intBitsToFloat(i32())
        fun f64(): Double = java.lang.Double.longBitsToDouble(i64())
        fun bytes(n: Int): ByteArray { need(n); val v = b.copyOfRange(p, p + n); p += n; return v }
        fun skip(n: Int) { need(n); p += n }
        fun left() = end - p
        fun utf16(units: Int): String { need(units * 2); val s = String(b, p, units * 2, Charsets.UTF_16LE); p += units * 2; return s }
        /** A UTF-16 string with a u16 length (0xFFFF is "no string"). */
        fun str16(): String? { val n = u16(); return if (n == 0xFFFF) null else utf16(n) }
        fun str32(): String { val n = u32(); if (n > left() / 2) throw IllegalStateException("sdocx: text too long"); return utf16(n.toInt()) }
        fun utf8(): String { val n = u16(); need(n); val s = String(b, p, n, Charsets.UTF_8); p += n; return s }
    }

    private class Mask(val m: ByteArray) {
        fun has(bit: Int) = bit / 8 < m.size && (m[bit / 8].toInt() and (1 shl (bit % 8))) != 0
        fun empty() = m.all { it.toInt() == 0 }
        val size get() = m.size
    }
    private fun mask(r: R) = Mask(r.bytes(r.u8()))

    /** One frame: a type, two bit masks, a fixed part and a flexible part. */
    private class Frame(val kind: Int, val props: Mask, val fields: Mask, val fixed: ByteArray, val flex: ByteArray)

    private fun frame(r: R): Frame {
        val size = r.u32().toInt()
        if (size < 12) throw IllegalStateException("sdocx: bad frame")
        val data = r.bytes(size - 4)
        val h = R(data)
        val kind = h.i16()
        val flexOff = h.u32().toInt()
        val props = mask(h); val fields = mask(h)
        val fixedEnd = if (flexOff == 0 && fields.empty()) size else flexOff
        if (fixedEnd < h.p + 4 || fixedEnd > size) throw IllegalStateException("sdocx: bad frame offset")
        return Frame(kind, props, fields, data.copyOfRange(h.p, fixedEnd - 4), data.copyOfRange(fixedEnd - 4, data.size))
    }

    /** The common start of every object: what is left of its flexible part (after the rotation) and its field mask. */
    private class Base(val fields: Mask, val flexTail: ByteArray)

    private fun base(r: R): Base {
        val f = frame(r)
        if (f.kind != 0) throw IllegalStateException("sdocx: not an object base")
        val fl = R(f.flex)
        if (f.fields.has(0)) fl.f32()
        return Base(f.fields, f.flex.copyOfRange(fl.p, f.flex.size))
    }

    /** The plain text of a rich text object (title or body). */
    private fun text(bytes: ByteArray): String = runCatching {
        val r = R(bytes)
        base(r)
        frame(r) // the shape
        val t = frame(r)
        if (!t.fields.has(0)) return@runCatching ""
        val fl = R(t.flex)
        val n = fl.u32().toInt()
        R(fl.bytes(n)).str32()
    }.getOrDefault("")

    private class NoteHead(val title: String, val body: String, val created: Long, val modified: Long, val names: Map<Long, String>, val pageImage: Long)

    private fun note(b: ByteArray): NoteHead {
        val r = R(b)
        val flexOff = r.u32().toInt()
        val fx = R(b, r.p, flexOff.coerceIn(r.p, b.size))
        mask(fx); val fields = mask(fx)
        fx.u32(); fx.str16(); fx.u32()
        val created = fx.i64(); val modified = fx.i64()
        repeat(5) { fx.u32() }
        val title = text(fx.bytes(fx.u32().toInt()))
        val body = text(fx.bytes(fx.u32().toInt()))
        // the note's own data after the text: the names of the pens are kept here, by number
        val names = HashMap<Long, String>()
        var pageImage = -1L
        runCatching {
            val m = R(b, flexOff, (b.size - 32).coerceAtLeast(flexOff))
            for (bit in 0 until fields.size * 8) {
                if (!fields.has(bit)) continue
                when (bit) {
                    0, 6 -> m.str16()
                    1 -> { m.i32(); m.i32(); m.str16() }
                    2 -> { m.str16(); m.str16(); m.str16(); m.u32() }
                    3 -> { m.f64(); m.f64() }
                    7 -> m.i32()
                    9 -> { pageImage = m.u32(); m.i64() }
                    10 -> {
                        val t = R(m.bytes(m.u32().toInt()))
                        repeat(t.u16()) { val id = t.u32(); t.str16()?.let { names[id] = it } }
                    }
                    else -> return@runCatching
                }
                if (bit == 10) return@runCatching
            }
        }
        return NoteHead(title, body, micros(created), micros(modified), names, pageImage)
    }

    /** The note file keeps its times in microseconds in newer versions and in milliseconds in older ones. */
    private fun micros(t: Long) = if (t > 100_000_000_000_000L) t / 1000 else t

    private fun delta(raw: Int, div: Double): Double { val m = (raw and 0x7FFF) / div; return if (raw and 0x8000 != 0) -m else m }

    private fun stroke(payload: ByteArray, names: Map<Long, String>): Stroke? {
        val r = R(payload)
        val b = base(r)
        val f = frame(r)
        if (f.kind != 1 || f.props.has(3)) return null // not a stroke, or an eraser's
        val x = R(f.fixed)
        val n = x.u16()
        if (n == 0) return null
        val packed = f.props.has(0)
        val pts = ArrayList<Offset>(n); val pr = ArrayList<Float>(n)
        if (packed) {
            var px = x.f64(); var py = x.f64(); pts += Offset(px.toFloat(), py.toFloat())
            for (i in 1 until n) { px += delta(x.u16(), 32.0); py += delta(x.u16(), 32.0); pts += Offset(px.toFloat(), py.toFloat()) }
            var v = x.f32().toDouble(); pr += v.toFloat()
            for (i in 1 until n) { v += delta(x.u16(), 4096.0); pr += v.toFloat() }
        } else {
            repeat(n) { pts += Offset(x.f64().toFloat(), x.f64().toFloat()) }
            repeat(n) { pr += x.f32() }
        }
        if (pts.any { !it.x.isFinite() || !it.y.isFinite() }) return null
        val st = R(f.flex)
        var legacy = -1L; var color: Int? = null; var size = 0.8f; var pen = -1L
        runCatching {
            if (f.fields.has(0)) legacy = st.i32().toLong()
            if (f.fields.has(1)) st.i32()
            if (f.fields.has(2)) color = st.i32()
            if (f.fields.has(3)) size = st.f32()
            if (f.fields.has(4)) st.u8()
            if (f.fields.has(5)) {
                val count = if (b.fields.m.isNotEmpty() && (b.fields.m[0].toInt() and 2) != 0) R(b.flexTail).u16() else 0
                st.skip(count * 4)
            }
            if (f.fields.has(7)) pen = st.i32().toLong()
        }
        val name = names[if (pen >= 0) pen else legacy].orEmpty()
        return Stroke(pts, pr, color, if (size.isFinite() && size > 0f) size else 0.8f, name)
    }

    /** Every object of a page's layers, children included, as (type, payload). */
    private fun objects(r: R, out: MutableList<Pair<Int, ByteArray>>, depth: Int) {
        if (depth > 32) throw IllegalStateException("sdocx: nested too deep")
        val type = r.u8(); val children = r.u16(); val size = r.u32().toInt()
        if (size < 32) throw IllegalStateException("sdocx: bad object")
        out += type to r.bytes(size - 32)
        r.skip(32)
        repeat(children) { objects(r, out, depth + 1) }
    }

    private fun page(b: ByteArray, names: Map<Long, String>): Page {
        val r = R(b)
        val layerOff = r.u32().toInt(); val propOff = r.u32().toInt()
        val headEnd = if (propOff == 0) layerOff else propOff
        val h = R(b, r.p, headEnd.coerceIn(r.p, b.size))
        mask(h); mask(h); h.u32()
        val w = h.u32().toInt(); val ht = h.u32().toInt()
        val strokes = ArrayList<Stroke>()
        runCatching {
            val l = R(b, layerOff)
            val count = l.u16(); l.u16()
            repeat(count) {
                l.skip(l.u32().toInt() - 4)
                val objs = ArrayList<Pair<Int, ByteArray>>()
                repeat(l.u32().toInt()) { objects(l, objs, 0) }
                l.skip(32)
                objs.forEach { (type, payload) -> if (type == 1) runCatching { stroke(payload, names) }.getOrNull()?.let(strokes::add) }
            }
        }
        return Page(w, ht, strokes)
    }

    /** The zip entries; read as a stream, since the file carries Samsung's own end record after the zip. */
    private fun entries(file: ByteArray): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        var total = 0L
        ZipInputStream(ByteArrayInputStream(file)).use { z ->
            var e = z.nextEntry
            while (e != null) {
                if (!e.isDirectory && !e.name.contains("..")) {
                    val bytes = z.readBytes()
                    total += bytes.size
                    if (total > 400L * 1024 * 1024) break
                    out[e.name] = bytes
                }
                e = z.nextEntry
            }
        }
        return out
    }

    fun read(file: ByteArray): Doc? = runCatching {
        // a locked note is not a plain zip (Samsung Notes keeps it encrypted)
        if (!looksZip(file)) return@runCatching Doc("", "", 0, 0, emptyList(), emptyList(), locked = true)
        val all = entries(file)
        val noteBytes = all["note.note"]
        val head = noteBytes?.let { runCatching { note(it) }.getOrNull() }
        if (noteBytes != null && head == null) return@runCatching Doc("", "", 0, 0, emptyList(), emptyList(), locked = true)
        val names = head?.names.orEmpty()
        val order = all["pageIdInfo.dat"]?.let { m ->
            runCatching { val r = R(m); r.skip(32); List(r.u16()) { r.str16().orEmpty().also { r.skip(32) } } }.getOrNull()
        }?.filter { all.containsKey("$it.page") }?.map { "$it.page" }
            ?: all.keys.filter { it.endsWith(".page") }.sorted()
        val pages = order.mapNotNull { k -> all[k]?.let { runCatching { page(it, names) }.getOrNull() } }
        val media = all.filterKeys { it.startsWith("media/") && it != "media/mediaInfo.dat" }
            .filterKeys { k -> head == null || head.pageImage < 0 || k.substringAfter('/').substringBefore('@') != head.pageImage.toString() }
            .map { (k, v) -> Media(k.substringAfter('/'), v) }
        Doc(head?.title.orEmpty(), head?.body.orEmpty(), head?.created ?: 0, head?.modified ?: 0, pages, media, locked = false)
    }.getOrNull()

    private fun looksZip(b: ByteArray) = b.size > 4 && b[0] == 'P'.code.toByte() && b[1] == 'K'.code.toByte()

    private val audioExt = setOf("m4a", "amr", "3gp", "aac", "mp3", "wav", "ogg")
    private val imageExt = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

    /** The note's text as Pulse keeps it: the places of pictures and other inline objects dropped, the line ends plain. */
    fun cleanText(s: String) = s.replace("￼", "").replace("\u0000", "").replace("\r\n", "\n").replace('\r', '\n')
        .replace(' ', '\n').replace(' ', '\n').replace(Regex("\n{3,}"), "\n\n").trim()

    /**
     * The Pulse note of [d]: the pages' strokes stacked one under another and scaled to [widthPx] (the width of the note's paper),
     * the pictures and recordings copied in as attachments.
     */
    fun toNote(c: Context, d: Doc, widthPx: Float, title: String, folder: String, created: Long, updated: Long): Note {
        val strokes = ArrayList<InkStroke>()
        var top = 0f
        for (pg in d.pages) {
            val pw = (if (pg.width > 0) pg.width else 2000).toFloat()
            val k = widthPx / pw
            for (s in pg.strokes) {
                val low = s.pen.lowercase(Locale.ROOT)
                val marker = "marker" in low || "highlighter" in low
                val argb = s.argb ?: 0xFF000000.toInt()
                val dark = (argb ushr 24) > 0x80 && ((argb shr 16) and 0xFF) < 0x30 && ((argb shr 8) and 0xFF) < 0x30 && (argb and 0xFF) < 0x30
                val color = when {
                    marker -> (argb and 0x00FFFFFF) or (0x66 shl 24)
                    dark -> 0 // black follows the paper, as in Samsung Notes' dark mode
                    else -> argb or (0xFF shl 24)
                }
                val pts = s.pts.map { Offset(it.x * k, top + it.y * k) }
                val varied = !marker && ("fountain" in low || "brush" in low || "pencil" in low || "calligraphy" in low) &&
                    s.pressure.size == pts.size && s.pressure.any { it > 0f }
                val rel = if (varied) s.pressure.map { (0.35f + 1.1f * it.coerceIn(0f, 1f)).coerceIn(0.3f, 1.5f) } else emptyList()
                strokes += InkStroke(color, (s.size * k * (if (marker) 1f else .85f)).coerceIn(1f, 120f), pts, rel, if (marker) 1 else 0)
            }
            top += (if (pg.height > 0) pg.height else 2828) * k
        }
        val files = ArrayList<String>()
        for (m in d.media) {
            val ext = m.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val prefix = when (ext) { in imageExt -> "im_"; in audioExt -> "au_"; else -> null } ?: continue
            val name = "$prefix${UUID.randomUUID()}.$ext"
            runCatching { File(NotesStore.attachments(c), name).writeBytes(m.bytes); files += name }
        }
        val body = cleanText(d.body)
        val t = title.ifBlank { cleanText(d.title) }
        return Note(UUID.randomUUID().toString(), t, body, updated, created, folder = folder, files = files,
            ink = if (strokes.isEmpty()) "" else NotesInk.encode(strokes))
    }

    /** The width of a note's paper on this screen, in pixels, so the imported ink fills the page as it did in Samsung Notes. */
    fun paperWidth(c: Context): Float {
        val dm = c.resources.displayMetrics
        return (minOf(dm.widthPixels, dm.heightPixels) - (2 * 16 + 2 * 14) * dm.density).coerceAtLeast(200f)
    }
}

/**
 * Bringing all of Samsung Notes over, so it can be removed without losing a note.
 * With root its own database and note files are read (folders, favourites, the recycle bin, reminders and locks come along),
 * and a copy of every original .sdocx and the database stays in Pulse's own storage (notes/samsung), whatever happens to Samsung Notes.
 * Without root, .sdocx files picked by hand are read (Samsung Notes can export them, and they lie in a backup).
 */
object SamsungNotesImport {
    const val PKG = "com.samsung.android.app.notes"

    class Result(val notes: List<Note>, val skipped: Int, val locked: Int, val error: String? = null)

    private fun done(c: Context) = c.getSharedPreferences("notes_samsung", Context.MODE_PRIVATE)
    private fun imported(c: Context): Set<String> = done(c).getStringSet("uuids", emptySet()).orEmpty()
    fun markImported(c: Context, ids: Collection<String>) { if (ids.isNotEmpty()) done(c).edit().putStringSet("uuids", imported(c) + ids).apply() }

    /** Where the originals are kept. */
    fun backupDir(c: Context) = File(c.filesDir, "notes/samsung").apply { mkdirs() }

    fun installed(c: Context) = runCatching { c.packageManager.getPackageInfo(PKG, 0); true }.getOrDefault(false)

    private fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"

    /** A file of another app, read through root as raw bytes (cat to our side of the pipe, so no copy is left behind with the wrong owner). */
    private fun rootBytes(path: String, mode: Int): ByteArray? = if (!BuildConfig.ROOT_ALLOWED) null else runCatching {
        val cmd = "cat " + q(path)
        val p = ProcessBuilder(Shell.rootCommand(cmd, mode)).start()
        runCatching { p.outputStream.close() }
        Thread { runCatching { p.errorStream.readBytes() } }.apply { isDaemon = true; start() }
        val out = p.inputStream.readBytes()
        if (p.waitFor() == 0) out else null
    }.getOrNull()

    /** Reads everything of Samsung Notes through root. [paperPx] is the width the ink is scaled to. */
    fun fromRoot(c: Context, paperPx: Float): Result {
        if (!BuildConfig.ROOT_ALLOWED) return Result(emptyList(), 0, 0, "root")
        val why = StringBuilder()
        val (mode, base) = Shell.rootSee(Shell.dataPaths(PKG), why) ?: return Result(emptyList(), 0, 0, "notfound")
        val listing = Shell.runRoot("cd ${q(base)} && find . -type f \\( -name 'sdoc.db*' -o -name '*.sdocx' -o -name '*.spd' \\) 2>/dev/null", mode)
        val files = listing.lines().map { it.trim() }.filter { it.startsWith("./") }.map { base + it.removePrefix(".") }
        val dbFiles = files.filter { it.substringAfterLast('/').startsWith("sdoc.db") }
        val docs = files.filter { it.endsWith(".sdocx") }
        if (dbFiles.isEmpty() && docs.isEmpty()) return Result(emptyList(), 0, 0, "empty")

        // the originals first, so they are safe in Pulse before anything is read
        val keep = backupDir(c)
        val dbDir = File(keep, "db").apply { mkdirs() }
        for (f in dbFiles) rootBytes(f, mode)?.let { File(dbDir, f.substringAfterLast('/')).writeBytes(it) }
        val byName = HashMap<String, File>()
        for (f in docs) {
            val name = f.substringAfterLast('/')
            val local = File(keep, name)
            if (!local.exists() || local.length() == 0L) rootBytes(f, mode)?.let { local.writeBytes(it) }
            if (local.exists()) byName[name] = local
        }
        return fromFiles(c, File(dbDir, "sdoc.db").takeIf { it.exists() }, byName, paperPx)
    }

    private class Row(
        val uuid: String, val title: String, val text: String, val created: Long, val modified: Long, val category: String,
        val file: String, val fav: Boolean, val lock: Boolean, val remind: Long, val binned: Long,
    )

    private fun rows(db: File): List<Row>? = runCatching {
        SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READWRITE).use { d ->
            val cols = d.rawQuery("PRAGMA table_info(sdoc)", null).use { cur -> buildSet { while (cur.moveToNext()) add(cur.getString(1)) } }
            fun col(n: String, fallback: String) = if (n in cols) "`$n`" else fallback
            val sql = "SELECT UUID, ${col("title", "''")}, ${col("strippedContent", "NULL")}, ${col("createdAt", "0")}, ${col("lastModifiedAt", "0")}, " +
                "${col("categoryUUID", "''")}, ${col("filePath", "''")}, ${col("isFavorite", "0")}, ${col("isLock", "0")}, " +
                "${col("reminderTriggerTime", "0")}, ${col("recycle_bin_time_moved", "0")} FROM sdoc WHERE ${col("isDeleted", "0")} = 0"
            d.rawQuery(sql, null).use { cur ->
                buildList {
                    while (cur.moveToNext()) {
                        val stripped = runCatching { if (cur.getType(2) == android.database.Cursor.FIELD_TYPE_BLOB) cur.getBlob(2)?.let { b -> String(b, Charsets.UTF_8) } else cur.getString(2) }.getOrNull().orEmpty()
                        add(Row(cur.getString(0).orEmpty(), cur.getString(1).orEmpty(), stripped.takeIf { s -> s.count { it == '�' || (it < ' ' && it != '\n' && it != '\t') } < s.length / 20 + 1 }.orEmpty(),
                            cur.getLong(3), cur.getLong(4), cur.getString(5).orEmpty(), cur.getString(6).orEmpty(),
                            cur.getInt(7) != 0, cur.getInt(8) != 0, cur.getLong(9), cur.getLong(10)))
                    }
                }
            }
        }
    }.getOrNull()

    /** Folder paths by their id ("Work/Projects"), from the folder tree of newer versions or the flat list of older ones. */
    private fun folders(db: File): Map<String, String> = runCatching {
        SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READONLY).use { d ->
            val tables = d.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { cur -> buildSet { while (cur.moveToNext()) add(cur.getString(0)) } }
            val parent = HashMap<String, String?>(); val name = HashMap<String, String>()
            if ("category_tree" in tables) d.rawQuery("SELECT UUID, parentUUID, displayName FROM category_tree WHERE isDeleted = 0", null).use { cur ->
                while (cur.moveToNext()) { val id = cur.getString(0) ?: continue; parent[id] = cur.getString(1); name[id] = cur.getString(2).orEmpty() }
            }
            fun path(id: String, depth: Int = 0): String {
                val n = name[id]?.trim()?.replace('/', '-').orEmpty()
                val p = parent[id]
                val up = if (p != null && p != id && depth < 12 && name.containsKey(p)) path(p, depth + 1) else ""
                return listOf(up, n).filter { it.isNotBlank() }.joinToString("/")
            }
            name.keys.associateWith { path(it) }.filterValues { it.isNotBlank() }
        }
    }.getOrDefault(emptyMap())

    /**
     * The notes of the database rows (when there is a database) with their .sdocx files by name, or of the files alone.
     * Notes brought over before are skipped, so running it again only adds what is new.
     */
    fun fromFiles(c: Context, db: File?, files: Map<String, File>, paperPx: Float): Result {
        val seen = imported(c)
        val out = ArrayList<Note>(); val ids = ArrayList<String>()
        var skipped = 0; var locked = 0
        val rows = db?.let { rows(it) }
        val now = System.currentTimeMillis()
        if (rows != null) {
            val dirs = folders(db)
            val used = HashSet<String>()
            for (row in rows) {
                if (row.uuid in seen) { skipped++; continue }
                val fname = row.file.substringAfterLast('/')
                val f = files[fname] ?: files.entries.firstOrNull { it.key.substringBeforeLast('.') == row.uuid }?.value
                f?.let { used += it.name }
                val doc = if (row.lock) null else f?.let { runCatching { Sdocx.read(it.readBytes()) }.getOrNull() }
                val folder = dirs[row.category].orEmpty()
                val created = row.created.takeIf { it > 0 } ?: doc?.created?.takeIf { it > 0 } ?: now
                val updated = row.modified.takeIf { it > 0 } ?: doc?.modified?.takeIf { it > 0 } ?: created
                var n = if (doc != null && !doc.locked) Sdocx.toNote(c, doc, paperPx, Sdocx.cleanText(row.title), folder, created, updated)
                    else Note(UUID.randomUUID().toString(), Sdocx.cleanText(row.title), "", updated, created, folder = folder)
                if (n.body.isBlank() && row.text.isNotBlank()) n = n.copy(body = Sdocx.cleanText(row.text))
                if (row.lock || doc == null || doc.locked) {
                    locked += if (row.lock || doc?.locked == true) 1 else 0
                    // a locked note keeps what Samsung Notes showed of it; its original stays in the backup folder
                    if (n.body.isBlank() && n.ink.isEmpty()) n = n.copy(body = "(" + com.umutk.pulse.tr("Locked in Samsung Notes; the original file is kept in Pulse", "Samsung Notes'ta kilitliydi; asıl dosya Pulse'ta saklı") + (f?.let { ": ${it.name}" } ?: "") + ")")
                }
                n = n.copy(
                    pinned = row.fav,
                    remindAt = if (row.remind > now) row.remind else 0L,
                    trashedAt = if (row.binned > 0) now else 0L,
                )
                if (n.title.isBlank() && n.body.isBlank() && n.ink.isEmpty() && n.files.isEmpty()) continue
                out += n; ids += row.uuid
            }
            // files the database does not list (a copy left in a folder): read them too
            for ((name, f) in files) {
                if (name in used) continue
                val r = one(c, f, paperPx, seen)
                if (r == null) { if (name.substringBeforeLast('.') in seen) skipped++; continue }
                out += r.second; ids += r.first
            }
        } else {
            for ((_, f) in files) {
                val r = one(c, f, paperPx, seen)
                if (r == null) { if (f.name.substringBeforeLast('.') in seen) skipped++; continue }
                if (r.second.body.startsWith("(")) locked++
                out += r.second; ids += r.first
            }
        }
        markImported(c, ids)
        return Result(out, skipped, locked)
    }

    /** One .sdocx on its own, keyed by its file name (Samsung Notes names the file after the note's id). */
    private fun one(c: Context, f: File, paperPx: Float, seen: Set<String>): Pair<String, Note>? {
        val id = f.name.substringBeforeLast('.')
        if (id in seen) return null
        val doc = runCatching { Sdocx.read(f.readBytes()) }.getOrNull() ?: return null
        val now = System.currentTimeMillis()
        val created = doc.created.takeIf { it in 1..now + 86_400_000L } ?: f.lastModified()
        val updated = doc.modified.takeIf { it in 1..now + 86_400_000L } ?: created
        val n = if (doc.locked) Note(UUID.randomUUID().toString(), id, "(" + com.umutk.pulse.tr("Locked in Samsung Notes; the original file is kept in Pulse", "Samsung Notes'ta kilitliydi; asıl dosya Pulse'ta saklı") + ")", updated, created, folder = "Samsung Notes")
            else Sdocx.toNote(c, doc, paperPx, "", "Samsung Notes", created, updated)
        if (n.title.isBlank() && n.body.isBlank() && n.ink.isEmpty() && n.files.isEmpty()) return null
        return id to n
    }

    /** Picked .sdocx files (no root needed): each is kept in the backup folder too, then read. */
    fun fromPicked(c: Context, picked: List<Pair<String, ByteArray>>, paperPx: Float): Result {
        val keep = backupDir(c)
        val files = LinkedHashMap<String, File>()
        for ((name, bytes) in picked) {
            val safe = name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "${UUID.randomUUID()}.sdocx" }
            val f = File(keep, safe)
            runCatching { f.writeBytes(bytes); files[safe] = f }
        }
        return fromFiles(c, null, files, paperPx)
    }
}
