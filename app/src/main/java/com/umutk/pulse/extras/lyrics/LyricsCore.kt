package com.umutk.pulse.extras.lyrics

import android.content.Context
import org.json.JSONObject
import java.io.File

/** One LRCLIB record. [syncedLyrics] is LRC text (`[mm:ss.xx]line`), [plainLyrics] is the unsynced text. */
data class LyricsRecord(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val albumName: String?,
    val instrumental: Boolean,
    val plainLyrics: String?,
    val syncedLyrics: String?,
    /** The length of the song the lyrics were written for, 0 when the source does not say it. */
    val durationMs: Long = 0L,
) {
    val hasLyrics get() = !instrumental && (!syncedLyrics.isNullOrBlank() || !plainLyrics.isNullOrBlank())
    /** The words (or syllables) have their own times. */
    val hasWords get() = syncedLyrics?.let { WordLyrics.hasWordTags(it) } == true

    companion object {
        /** A text of the JSON: null for a missing or JSON-null value (org.json would give the text "null" for it, and a song with no lyrics showed "null"). */
        private fun JSONObject.text(k: String): String? = if (!has(k) || isNull(k)) null else optString(k, "").trim().takeIf { it.isNotEmpty() && !it.equals("null", true) }

        fun fromJson(o: JSONObject) = LyricsRecord(
            id = o.optLong("id"),
            trackName = o.text("trackName").orEmpty(),
            artistName = o.text("artistName").orEmpty(),
            albumName = o.text("albumName"),
            instrumental = o.optBoolean("instrumental"),
            plainLyrics = o.text("plainLyrics"),
            // a record with word timing (LRCLIB's "lyricsfile") gives its lyrics as an enhanced LRC, so the words keep their times everywhere the text goes
            syncedLyrics = (if (o.optBoolean("hasWordSync")) o.text("lyricsfile")?.let { WordLyrics.fromLyricsFile(it) } else null) ?: o.text("syncedLyrics"),
            durationMs = (o.optDouble("duration", 0.0).takeIf { it > 0 } ?: 0.0).times(1000).toLong(),
        )
    }
}

/** A word (or syllable) of a line, the moment it starts and (when known) the moment it ends: from the word tags of an enhanced LRC (`<00:12.30>word`; a tag with no word after it ends the word before). */
data class LyricWord(val timeMs: Long, val text: String, val endMs: Long = 0L)

data class LrcLine(val timeMs: Long, val text: String, val words: List<LyricWord> = emptyList())

private val wordTag = Regex("""<\d+:\d{1,2}(?:[.:]\d{1,3})?>""")
private val onlyNumbers = Regex("""[\d:.,\s\-–>\[\]]+""")
private val stamp = Regex("""\[(\d+):(\d{1,2})(?:[.:](\d{1,3}))?]""")

// a line of only dots, notes or dashes ("...", "♪ ♪", "—") is not a lyric: the live view moves on to the next sung words instead
private val onlyMarks = Regex("""[\s.…·•♪♫♬♩\-–—_*~()\[\]]+""")
// credits and source lines the sites put among the lyrics ("Lyrics by …", "Official lyrics provided by Musixmatch", "作词 : …", "Söz: …")
private val credit = Regex(
    """^\s*(?:\(?\s*(?:official\s+)?lyrics?\s+(?:by|provided|from|powered|licensed|courtesy)\b.*|.*\b(?:musixmatch|lyricfind|genius\.com|netease|lrclib)\b.*|(?:written|composed|produced|arranged|mixed|mastered)\s+by\b.*|(?:lyrics?|music|composer|producer|arranger|writer|vocals?|paroles|musique|söz(?:ler)?|müzik|beste|düzenleme|yapımcı|作词|作曲|编曲|制作人|词|曲)\s*[:：].*|\[(?:verse|chorus|pre-chorus|hook|bridge|intro|outro|refrain|nakarat)[^\]]*]|\((?:verse|chorus|hook|bridge|intro|outro)[^)]*\))\s*$""",
    RegexOption.IGNORE_CASE,
)

/** True for a line that is no lyric at all: only dots or notes, or a credit / source / section line. Such lines are dropped everywhere. */
fun isLyricJunk(text: String): Boolean = text.isNotEmpty() && (onlyMarks.matches(text) || credit.matches(text))

/** Plain lyrics without the dot-only lines, credits and section headers. */
fun cleanPlainLyrics(s: String): String =
    s.lines().filterNot { isLyricJunk(it.trim()) }.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()

private fun tagMs(t: String): Long {
    val m = Regex("""(\d+):(\d{1,2})(?:[.:](\d{1,3}))?""").matchEntire(t) ?: return 0L
    return m.groupValues[1].toLong() * 60_000 + m.groupValues[2].toLong() * 1_000 + m.groupValues[3].padEnd(3, '0').toLong()
}

/** Timed lines sorted by time. A line with several stamps is repeated for each one. Header tags like `[ti:...]` are skipped. */
fun parseLrc(lrc: String): List<LrcLine> {
    val out = ArrayList<LrcLine>()
    for (raw in lrc.lines()) {
        val stamps = stamp.findAll(raw).toList()
        if (stamps.isEmpty()) continue
        // the word-by-word LRC that puts a [mm:ss.xx] before every word instead of a <mm:ss.xx> ("[00:12.30]Hello [00:12.80]world[00:13.40]"): the stamps at the start
        // are the line's, the ones after its first word are the words' (read as the usual word tags; a line that only repeats stamps at its start is not this shape)
        val lead = run { var pos = raw.length - raw.trimStart().length; var n = 0; while (n < stamps.size && stamps[n].range.first == pos) { pos = stamps[n].range.last + 1; n++ }; n }
        if (lead in 1 until stamps.size && raw.substring(stamps[lead - 1].range.last + 1, stamps[lead].range.first).isNotBlank()) {
            val asTags = raw.substring(0, stamps[lead - 1].range.last + 1) + "<" + stamps[lead - 1].value.trim('[', ']') + ">" +
                raw.substring(stamps[lead - 1].range.last + 1).replace(stamp) { "<" + it.value.trim('[', ']') + ">" }
            out += parseLrc(asTags)
            continue
        }
        // word-by-word tags <00:12.30>, stray stamps in the text, and lines that are only numbers (a broken file shows seconds) are not lyrics
        val body = raw.substring(stamps.last().range.last + 1)
        val text = body.replace(wordTag, "").replace(stamp, "").trim()
        if (text.isNotEmpty() && onlyNumbers.matches(text)) continue
        if (isLyricJunk(text)) continue
        // the word tags give the moment each word (or syllable) starts
        val tags = wordTag.findAll(body).toList()
        val words = tags.mapIndexedNotNull { i, t ->
            val seg = body.substring(t.range.last + 1, if (i + 1 < tags.size) tags[i + 1].range.first else body.length)
            // the end of a word is the next tag (the last word is ended by a closing tag with no text, when the file has one)
            val end = if (i + 1 < tags.size) tagMs(tags[i + 1].value.trim('<', '>')) else 0L
            if (seg.isBlank()) null else LyricWord(tagMs(t.value.trim('<', '>')), seg, end)
        }
        for (m in stamps) {
            val fraction = m.groupValues[3].padEnd(3, '0').toLong() // "05" is 50 ms, "5" is 500 ms
            val ms = m.groupValues[1].toLong() * 60_000 + m.groupValues[2].toLong() * 1_000 + fraction
            out += LrcLine(ms, text, if (stamps.size == 1 && words.size >= 2) words else emptyList())
        }
    }
    return out.sortedBy { it.timeMs }
}

/** Index of the line that is current at [posMs], or -1 before the first line. */
fun lineIndexAt(lines: List<LrcLine>, posMs: Long): Int = lines.indexOfLast { it.timeMs <= posMs }

private val illegal = Regex("""[/\\:*?"<>|\p{Cntrl}]""")

/** "Artist - Track" with forbidden characters removed, the whole name (extension included) at most 200 characters. */
fun lyricsFileName(artist: String, track: String, ext: String, n: Int = 1): String {
    val suffix = if (n > 1) " ($n)" else ""
    val base = listOf(artist, track).map { it.replace(illegal, " ").replace(Regex("\\s+"), " ").trim() }
        .filter { it.isNotEmpty() }.joinToString(" - ").ifEmpty { "lyrics" }
    val room = 200 - suffix.length - ext.length - 1
    return base.take(room).trimEnd() + suffix + "." + ext
}

/** Writes the synced lyrics as .lrc, or the plain text as .txt. Null for instrumental tracks or when there is no text. */
fun saveLyrics(dir: File, record: LyricsRecord): File? {
    if (record.instrumental) return null
    val synced = record.syncedLyrics?.takeIf { it.isNotBlank() }
    val (ext, body) = when {
        synced != null -> "lrc" to synced
        record.plainLyrics != null -> "txt" to record.plainLyrics
        else -> return null
    }
    dir.mkdirs()
    var n = 1
    var target = File(dir, lyricsFileName(record.artistName, record.trackName, ext, n))
    while (target.exists()) {
        n++
        target = File(dir, lyricsFileName(record.artistName, record.trackName, ext, n))
    }
    target.writeText(body, Charsets.UTF_8)
    return target
}

/** Saved lyrics go to app storage, which needs no permission and is removed with the app. */
fun defaultLyricsDir(ctx: Context): File = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "lyrics")
