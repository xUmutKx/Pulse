package com.umutk.pulse.extras.music

import android.content.Context
import java.io.File
import java.io.RandomAccessFile

/**
 * One long file (or video) that holds many songs: CUE sheets, chapters of an online video, or a list of times in its description,
 * a text file beside it or its own comment. A song cut out this way is the same file with its start and end in the path.
 */
object Chapters {
    private const val MARK = "#cue="
    class Chapter(val startMs: Long, val title: String, val artist: String?)

    fun isChapter(path: String) = MARK in path
    fun real(path: String): String = path.substringBefore(MARK)
    fun path(file: String, startMs: Long, endMs: Long) = "$file$MARK$startMs,$endMs"
    /** Start and end (0 = to the end) of a cut song, or null. */
    fun range(path: String): Pair<Long, Long>? {
        if (!isChapter(path)) return null
        val p = path.substringAfter(MARK).split(',')
        return (p.getOrNull(0)?.toLongOrNull() ?: return null) to (p.getOrNull(1)?.toLongOrNull() ?: 0L)
    }

    private val stamp = Regex("(?<![\\d:])(?:(\\d{1,2}):)?(\\d{1,3}):([0-5]\\d)(?![\\d:])")

    /** "0:00 Intro / 3:45 Artist - Song" lists (the time first or last on the line). At least three times, rising from the start. */
    fun fromText(text: String): List<Chapter> {
        val out = ArrayList<Chapter>()
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            val m = stamp.find(line) ?: continue
            val ms = ((m.groupValues[1].toLongOrNull() ?: 0L) * 3600 + m.groupValues[2].toLong() * 60 + m.groupValues[3].toLong()) * 1000
            var name = line.removeRange(m.range)
            // "[3:45]", "3:45 -", "01." and the like around the name are dropped
            name = name.replace(Regex("[\\[(]\\s*[\\])]"), "").trim().trim('-', '\u2013', '\u2014', '|', ':', '.', ' ')
            name = name.replace(Regex("^\\d{1,3}\\s*[.)\\]]\\s*"), "").trim()
            if (name.isEmpty()) continue
            if (out.isNotEmpty() && ms <= out.last().startMs) {
                // a second list, or a time written inside a sentence: keep what rose so far
                if (ms == 0L && out.size < 3) out.clear() else continue
            }
            out += chapter(ms, name)
        }
        if (out.size < 3 || out.first().startMs > 90_000L) return emptyList()
        return out
    }

    private fun chapter(ms: Long, name: String): Chapter {
        val i = name.indexOf(" - ")
        return if (i > 0) Chapter(ms, name.substring(i + 3).trim(), name.substring(0, i).trim()) else Chapter(ms, name, null)
    }

    /** CUE sheet: the tracks of the file named [fileName] (or of the only file of the sheet). */
    fun fromCue(text: String, fileName: String): List<Chapter> {
        class Cue(var file: String, var title: String = "", var artist: String? = null, var startMs: Long = -1)
        val tracks = ArrayList<Cue>()
        var file = ""
        var album = ""
        var albumArtist: String? = null
        var cur: Cue? = null
        fun value(s: String) = s.substringAfter(' ').trim().trim('"')
        for (raw in text.removePrefix("\uFEFF").lineSequence()) {
            val line = raw.trim()
            val up = line.uppercase()
            when {
                up.startsWith("FILE ") -> { file = line.substring(5).trim().substringBeforeLast(' ').trim('"').substringAfterLast('\\').substringAfterLast('/'); cur = null }
                up.startsWith("TRACK ") -> { cur = Cue(file); tracks += cur!! }
                up.startsWith("TITLE ") -> cur?.let { it.title = value(line) } ?: run { album = value(line) }
                up.startsWith("PERFORMER ") -> cur?.let { it.artist = value(line) } ?: run { albumArtist = value(line) }
                up.startsWith("INDEX 01 ") -> {
                    val p = line.substring(9).trim().split(':')
                    if (p.size == 3) cur?.startMs = (p[0].toLongOrNull() ?: 0) * 60_000 + (p[1].toLongOrNull() ?: 0) * 1000 + (p[2].toLongOrNull() ?: 0) * 1000 / 75
                }
            }
        }
        val names = tracks.map { it.file.lowercase() }.distinct()
        val mine = if (names.size == 1) tracks else tracks.filter { it.file.substringBeforeLast('.').equals(fileName.substringBeforeLast('.'), true) }
        val out = mine.filter { it.startMs >= 0 }.mapIndexed { i, t -> Chapter(t.startMs, t.title.ifBlank { "${album.ifBlank { fileName }} ${i + 1}" }, t.artist ?: albumArtist) }
        return if (out.size >= 2) out else emptyList()
    }

    private fun readText(f: File): String? = runCatching {
        if (!f.isFile || f.length() > 200_000) return@runCatching null
        val b = f.readBytes()
        val s = String(b, Charsets.UTF_8)
        if ('\uFFFD' in s) String(b, charset("windows-1254")) else s
    }.getOrNull()

    private fun fromFile(path: String): List<Chapter> {
        val f = File(path)
        val dir = f.parentFile ?: return emptyList()
        val base = f.nameWithoutExtension
        readText(File(dir, "$base.cue"))?.let { fromCue(it, f.name) }?.takeIf { it.isNotEmpty() }?.let { return it }
        readText(File(dir, "${f.name}.cue"))?.let { fromCue(it, f.name) }?.takeIf { it.isNotEmpty() }?.let { return it }
        // a sheet with another name that points at this file
        dir.listFiles { x -> x.extension.equals("cue", true) }?.forEach { cue ->
            val text = readText(cue) ?: return@forEach
            if (text.contains(f.name, true)) fromCue(text, f.name).takeIf { it.isNotEmpty() }?.let { return it }
        }
        for (n in listOf("$base.chapters.txt", "$base.txt")) readText(File(dir, n))?.let { fromText(it) }?.takeIf { it.isNotEmpty() }?.let { return it }
        return fromText(id3Comments(f))
    }

    /** The comment frames of an ID3v2.3 / 2.4 tag (where a list of times is sometimes kept). */
    private fun id3Comments(f: File): String = runCatching {
        RandomAccessFile(f, "r").use { r ->
            val h = ByteArray(10)
            r.readFully(h)
            if (String(h, 0, 3, Charsets.ISO_8859_1) != "ID3") return@runCatching ""
            val v4 = h[3].toInt() == 4
            fun sync(b: ByteArray, o: Int) = (b[o].toInt() and 127 shl 21) or (b[o + 1].toInt() and 127 shl 14) or (b[o + 2].toInt() and 127 shl 7) or (b[o + 3].toInt() and 127)
            val size = sync(h, 6)
            if (size <= 0 || size > 4_000_000) return@runCatching ""
            val tag = ByteArray(size)
            r.readFully(tag)
            val out = StringBuilder()
            var p = 0
            while (p + 10 <= tag.size && tag[p].toInt() != 0) {
                val id = String(tag, p, 4, Charsets.ISO_8859_1)
                val n = if (v4) sync(tag, p + 4) else ((tag[p + 4].toInt() and 255) shl 24) or ((tag[p + 5].toInt() and 255) shl 16) or ((tag[p + 6].toInt() and 255) shl 8) or (tag[p + 7].toInt() and 255)
                if (n <= 0 || p + 10 + n > tag.size) break
                if (id == "COMM" || id == "TXXX") {
                    val enc = tag[p + 10].toInt()
                    val from = p + 11 + if (id == "COMM") 3 else 0
                    val cs = when (enc) { 1 -> Charsets.UTF_16; 2 -> Charsets.UTF_16BE; 3 -> Charsets.UTF_8; else -> Charsets.ISO_8859_1 }
                    if (from < p + 10 + n) out.append(String(tag, from, p + 10 + n - from, cs).replace('\u0000', '\n').replace('\r', '\n')).append('\n')
                }
                p += 10 + n
            }
            out.toString()
        }
    }.getOrDefault("")

    /** The songs inside [path] (blocking: call off the main thread). Empty when there are none. */
    fun find(c: Context, path: String, /** Asks the comments and the picture of an online video too. */ wide: Boolean = false): List<Chapter> = runCatching {
        if (isChapter(path)) return@runCatching emptyList<Chapter>()
        val online = OnlineMusic.ofUrl(path)
        if (online != null) ofVideo(c, online.second, wide)
        else if (path.startsWith("/")) fromFile(path) else emptyList()
    }.getOrDefault(emptyList())

    /** The songs inside YouTube video [id]: its chapters, the list in its description, or ([wide]) the one in its comments or its picture. Blocking. */
    fun ofVideo(c: Context, id: String, wide: Boolean = false): List<Chapter> = runCatching {
        val info = com.umutk.pulse.extras.ytx.StreamCache.getOrLoad(id)
        val own = info.streamSegments.orEmpty().map { chapter(it.startTimeSeconds * 1000L, it.title.orEmpty()) }.filter { it.title.isNotBlank() }
        if (own.size >= 3) return@runCatching own
        // the description is HTML: its line breaks become real ones before the tags go
        val told = fromText(androidx.core.text.HtmlCompat.fromHtml(info.description?.content.orEmpty().replace("\n", "<br>"), androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY).toString())
        if (told.isNotEmpty() || !wide) told else shown(c, id, info.duration * 1000L)
    }.getOrDefault(emptyList())

    /** The list somebody wrote under the video, or the one that stands in its picture. */
    private fun shown(c: Context, id: String, durMs: Long): List<Chapter> {
        fun fits(l: List<Chapter>) = l.size >= 3 && (durMs <= 0L || l.last().startMs < durMs && l.last().startMs > durMs / 2)
        runCatching { kotlinx.coroutines.runBlocking { kotlinx.coroutines.withTimeoutOrNull(15_000L) { com.umutk.pulse.extras.ytx.CommentFeed.first(id).comments.map { fromText(it.text) }.filter(::fits).maxByOrNull { it.size } } } }.getOrNull()?.let { return it }
        for (n in listOf("maxresdefault", "hqdefault")) {
            val pic = runCatching { java.net.URL("https://i.ytimg.com/vi/$id/$n.jpg").openStream().use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull() ?: continue
            val text = runCatching { kotlinx.coroutines.runBlocking { kotlinx.coroutines.withTimeoutOrNull(25_000L) { com.umutk.pulse.ai.Ocr.read(c, pic) } } }.getOrNull() ?: continue
            return fromText(text).takeIf(::fits) ?: emptyList()
        }
        return emptyList()
    }

    /** The songs of [chapters] as queue entries of [whole] (its length [durationMs]). */
    fun tracks(whole: Track, chapters: List<Chapter>, durationMs: Long): List<Track> {
        val album = whole.title ?: whole.path.substringAfterLast('/').substringBeforeLast('.')
        // the artist the video names ("Manifest - Tüm Şarkılar"), not the channel that uploaded it
        val owner = collectionArtist(album)
        val list = chapters.filter { it.startMs < durationMs - 2000L }
        return list.mapIndexed { i, ch ->
            val start = if (i == 0 && ch.startMs < 5000L) 0L else ch.startMs
            val end = list.getOrNull(i + 1)?.startMs ?: 0L
            whole.copy(
                path = path(whole.path, start, end), title = ch.title, artist = ch.artist ?: owner ?: whole.artist, album = album, albumArtist = owner ?: whole.albumArtist,
                durationSec = (((if (end > 0) end else durationMs) - start) / 1000).toInt(), trackNo = i + 1,
            )
        }
    }
}
