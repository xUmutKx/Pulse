package com.umutk.pulse.extras.music

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.umutk.pulse.extras.lyrics.Lyrics
import com.umutk.pulse.extras.lyrics.LyricsFit
import com.umutk.pulse.extras.music.poweramp.PowerampCovers
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * What a song's info shows beyond its name: length, album, kind and the year it came out. The queue keeps only title, artist and album, so a phone song gets the rest from
 * the library's copy; what is still missing, and everything of an online song, comes from the song's own YouTube page ("Released on: ...") and the iTunes search. Kept once found.
 */
internal object SongFacts {
    class Facts(val artist: String?, val album: String?, val genre: String?, val year: Int)

    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("song_facts", Context.MODE_PRIVATE)
    private fun blank(s: String?) = s.isNullOrBlank() || s == "<unknown>"
    private fun key(t: Track) = OnlineMusic.ofUrl(t.path)?.second?.let { "yt:$it" } ?: t.path.takeIf { !it.startsWith("http") }

    /** [t] with what the library knows of it. */
    fun known(t: Track): Track {
        val l = AlbumIndex.byPath(t.path) ?: return t.copy(durationSec = (lengthMs(t) / 1000).toInt().takeIf { it > 0 } ?: -1)
        return l.copy(title = t.title ?: l.title, artist = t.artist?.takeIf { !blank(it) } ?: l.artist, album = t.album?.takeIf { !blank(it) } ?: l.album)
    }

    /** How long [t] plays in ms, 0 when nobody knows. A song of the queue carries no length: lyrics were looked up without one and another version's were taken. */
    fun lengthMs(t: Track): Long {
        Chapters.range(t.path)?.let { (a, b) -> if (b > a) return b - a }
        if (t.durationSec > 0) return t.durationSec * 1000L
        if (!Chapters.isChapter(t.path)) {
            AlbumIndex.byPath(t.path)?.durationSec?.takeIf { it > 0 }?.let { return it * 1000L }
            // the stream's own address tells it
            if (t.path.startsWith("http")) Regex("[?&]dur=([0-9.]+)").find(t.path)?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf { it > 1 }?.let { return (it * 1000).toLong() }
        }
        return 0L
    }

    private fun read(c: Context, k: String): Facts? = sp(c).getString(k, null)?.let { s -> runCatching { JSONObject(s) }.getOrNull() }?.let { o ->
        // a song nothing was found for is asked about again after a week
        if (o.optInt("y") == 0 && System.currentTimeMillis() - o.optLong("at") > 7 * 86_400_000L) null
        else Facts(o.optString("ar").ifBlank { null }, o.optString("al").ifBlank { null }, o.optString("ge").ifBlank { null }, o.optInt("y")) }
    private fun keep(c: Context, k: String, f: Facts) = sp(c).edit().putString(k, JSONObject().put("ar", f.artist ?: "").put("al", f.album ?: "").put("ge", f.genre ?: "").put("y", f.year).put("at", System.currentTimeMillis()).toString()).apply()

    /** The song's sheet YouTube writes for an official song: "Song · Artist", the album under it, "Released on: 2019-11-29" or "℗ 2019 ...". Null for any other description. */
    fun fromSheet(text: String): Facts? {
        if (!text.contains("Provided to YouTube", true)) return null
        val l = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val i = l.indexOfFirst { it.contains(" · ") }
        val year = Regex("(?i)Released on:\\s*(\\d{4})").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: Regex("℗\\s*(\\d{4})").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val artists = if (i >= 0) l[i].split(" · ").drop(1).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ") else ""
        val album = l.getOrNull(i + 1)?.takeIf { i >= 0 && !it.startsWith("℗") && !it.startsWith("Released on", true) && !it.startsWith("Auto-generated", true) }
        return Facts(artists.ifBlank { null }, album, null, year)
    }

    private fun youtube(id: String): Facts? = runCatching {
        val d = com.umutk.pulse.extras.ytx.StreamCache.getOrLoad(id).description?.content.orEmpty()
        fromSheet(androidx.core.text.HtmlCompat.fromHtml(d.replace("\n", "<br>"), androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY).toString())
    }.getOrNull()

    /** The same song in the iTunes search; the year is the earliest one it came out in (a best-of is later). Null: no answer from the net. */
    private fun itunes(title: String, artist: String, ms: Long): Facts? {
        var asked = false
        for (land in listOf("US", "TR")) {
            val res = runCatching { JSONObject(String(PowerampCovers.fetch("https://itunes.apple.com/search?term=${URLEncoder.encode("$artist $title".trim(), "UTF-8")}&media=music&entity=song&limit=20&country=$land"))).getJSONArray("results") }.getOrNull() ?: continue
            asked = true
            val fit = (0 until res.length()).map { res.getJSONObject(it) }.mapNotNull { o -> LyricsFit.score(title, artist, ms, o.optString("trackName"), o.optString("artistName"), o.optLong("trackTimeMillis"))?.let { o to it } }.sortedByDescending { it.second }
            val best = fit.firstOrNull() ?: continue
            val year = fit.filter { it.second >= best.second - .15f }.mapNotNull { it.first.optString("releaseDate").take(4).toIntOrNull() }.filter { it > 1900 }.minOrNull() ?: 0
            return best.first.let { Facts(it.optString("artistName").ifBlank { null }, it.optString("collectionName").ifBlank { null }, it.optString("primaryGenreName").ifBlank { null }, year) }
        }
        return if (asked) Facts(null, null, null, 0) else null
    }

    /** [t] with everything that can be found about it. */
    suspend fun full(c: Context, t: Track): Track = withContext(Dispatchers.IO) {
        val k = known(t); val online = OnlineMusic.ofUrl(t.path)
        if (k.year > 0 && !blank(k.genre) && !blank(k.artist)) return@withContext k
        val key = key(t)
        val f = key?.let { read(c, it) } ?: run {
            if (online == null && !MusicSettings.onlineTags(c)) return@withContext k
            val (title, artist) = Lyrics.real(k.title ?: k.path.substringAfterLast('/').substringBeforeLast('.'), k.artist.orEmpty().takeIf { !blank(it) }.orEmpty().replace(Regex("(?i)\\s*-\\s*topic$"), ""))
            val y = online?.let { youtube(it.second) }
            val i = itunes(title, y?.artist?.substringBefore(",") ?: artist, lengthMs(k))
            if (y == null && i == null) return@withContext k
            // a best-of or a remaster has a late date of its own: the earlier of the two is when the song came out
            val years = listOf(y?.year ?: 0, i?.year ?: 0).filter { it > 0 }
            Facts(y?.artist ?: i?.artist, y?.album ?: i?.album, i?.genre, years.minOrNull() ?: 0).also { if (key != null && i != null) keep(c, key, it) }
        }
        k.copy(artist = (if (online != null) f.artist else null) ?: k.artist?.takeIf { !blank(it) } ?: f.artist, album = k.album?.takeIf { !blank(it) } ?: f.album,
            genre = k.genre?.takeIf { !isVagueGenre(it) } ?: f.genre ?: k.genre, year = k.year.takeIf { it > 0 } ?: f.year)
    }

    /** [t] as known at once, and filled in when the rest is found. */
    @Composable fun remembered(t: Track): Track {
        val c = LocalContext.current
        val s by produceState(known(t), t.path) { value = known(t); value = runCatching { full(c, t) }.getOrDefault(value) }
        return s
    }
}
