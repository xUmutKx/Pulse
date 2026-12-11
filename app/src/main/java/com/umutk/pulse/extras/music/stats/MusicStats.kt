package com.umutk.pulse.extras.music.stats

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.umutk.pulse.extras.music.Recommendations
import org.json.JSONObject
import kotlinx.coroutines.launch

/** Per-track numbers. [plays] counts a track once it has been heard for 30 s (or to its end). [parts] = plays per time of day (see Recommendations.partOfDay). */
data class TrackStat(val path: String, val title: String, val artist: String, val album: String, val plays: Int, val listenMs: Long, val lastPlayed: Long, val parts: List<Int> = emptyList())

/** Play counts, listening time, last played and favourites, kept as one JSON string in prefs. */
object MusicStats {
    private const val PREFS = "pulse_music_stats"
    private fun sp(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun read(c: Context) = runCatching { JSONObject(sp(c).getString("t", "{}") ?: "{}") }.getOrDefault(JSONObject())

    /** Adds [ms] of listening to a track; [counted] adds one play. */
    @Synchronized
    fun add(c: Context, path: String, title: String?, artist: String?, album: String?, ms: Long, counted: Boolean) {
        if (ms <= 0 && !counted) return
        val all = read(c)
        val o = all.optJSONObject(path) ?: JSONObject()
        o.put("ti", title ?: path.substringAfterLast('/').substringBeforeLast('.')).put("ar", artist ?: "").put("al", album ?: "")
        o.put("ms", o.optLong("ms") + ms)
        if (counted) {
            val now = System.currentTimeMillis()
            // the play also goes into its time-of-day bucket, so recommendations can follow the hour
            val part = Recommendations.partOfDay(java.util.Calendar.getInstance().apply { timeInMillis = now }.get(java.util.Calendar.HOUR_OF_DAY))
            o.put("n", o.optInt("n") + 1).put("last", now).put("tod$part", o.optInt("tod$part") + 1)
        }
        all.put(path, o)
        sp(c).edit().putString("t", all.toString()).apply()
        // every real listening is also noted with its time, for the recap (a Poweramp import adds plays without listening: ms = 0, not noted)
        if (ms > 0) PlayLog.add(c, System.currentTimeMillis(), ms, path, title ?: path.substringAfterLast('/').substringBeforeLast('.'), artist ?: "", counted)
    }

    fun all(c: Context): List<TrackStat> {
        val j = read(c)
        return j.keys().asSequence().map { p ->
            val o = j.getJSONObject(p)
            TrackStat(p, o.optString("ti"), o.optString("ar"), o.optString("al"), o.optInt("n"), o.optLong("ms"), o.optLong("last"), (0..3).map { o.optInt("tod$it") })
        }.toList()
    }

    fun mostPlayed(c: Context, n: Int = 20) = all(c).filter { it.plays > 0 }.sortedByDescending { it.plays }.take(n)
    fun recent(c: Context, n: Int = 20) = all(c).filter { it.lastPlayed > 0 }.sortedByDescending { it.lastPlayed }.take(n)
    fun totalMs(c: Context) = all(c).sumOf { it.listenMs }
    fun totalPlays(c: Context) = all(c).sumOf { it.plays }

    /** Top artists or albums by plays; blank names are left out. */
    fun top(c: Context, byArtist: Boolean, n: Int = 10): List<Pair<String, Int>> =
        all(c).filter { it.plays > 0 }.filter { byArtist || it.album.trim().lowercase() !in com.umutk.pulse.extras.music.FOLDER_ALBUMS }.groupBy { if (byArtist) it.artist else it.album }
            .filterKeys { it.isNotBlank() }.mapValues { e -> e.value.sumOf { it.plays } }
            .toList().sortedByDescending { it.second }.take(n)

    fun clear(c: Context) { sp(c).edit().remove("t").apply() }

    fun favourites(c: Context): Set<String> = sp(c).getStringSet("fav", emptySet()) ?: emptySet()
    fun isFavourite(c: Context, path: String) = path in favourites(c)
    fun toggleFavourite(c: Context, path: String) {
        val s = favourites(c).toMutableSet()
        if (!s.add(path)) s.remove(path)
        sp(c).edit().putStringSet("fav", s).apply()
    }

    /** Stars (1 to 5) per track path; a track without stars is absent. Stored one "stars<TAB>path" line each. */
    fun ratings(c: Context): Map<String, Int> =
        sp(c).getString("ratings", "").orEmpty().lines().mapNotNull { l -> l.substringBefore('\t').toIntOrNull()?.let { n -> l.substringAfter('\t') to n } }.toMap()

    fun setRating(c: Context, path: String, stars: Int) {
        val m = ratings(c).toMutableMap()
        if (stars in 1..5) m[path] = stars else m.remove(path)
        sp(c).edit().putString("ratings", m.entries.joinToString("\n") { "${it.value}\t${it.key}" }).apply()
        // the taste learns from the stars (an online song is known by its YouTube id, a song of the phone by its path)
        val ytId = com.umutk.pulse.extras.music.OnlineMusic.ofUrl(path)?.second ?: path.removePrefix("yt:").takeIf { path.startsWith("yt:") }
        runCatching { com.umutk.pulse.extras.music.ListenLog.rate(c, ytId ?: path, stars) }
        if (ytId != null) {
            // the stars of an online song are also kept by its id (for the recap), and they are its like on YouTube: 1 or 2 a dislike, 3 to 5 a like
            if (!path.startsWith("yt:")) { val r = ratings(c).toMutableMap(); if (stars in 1..5) r["yt:$ytId"] = stars else r.remove("yt:$ytId"); sp(c).edit().putString("ratings", r.entries.joinToString("\n") { "${it.value}\t${it.key}" }).apply() }
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                runCatching {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { com.umutk.pulse.extras.ytx.YTXTubeApplication.init(c) }
                    if (com.umutk.pulse.extras.ytx.Account.signedIn) com.umutk.pulse.extras.ytx.InnerTube.setLike(ytId,
                        when (stars) { in 1..2 -> com.umutk.pulse.extras.ytx.LikeStatus.Dislike; in 3..5 -> com.umutk.pulse.extras.ytx.LikeStatus.Like; else -> com.umutk.pulse.extras.ytx.LikeStatus.None })
                }
            }
        }
    }

    /** Pulse's own backup of the favourites and the stars (the song paths are the phone's own). */
    fun backupJson(c: Context): String = JSONObject().apply {
        put("pulse_backup", 1)
        put("favourites", org.json.JSONArray(favourites(c).sorted()))
        put("ratings", JSONObject().apply { ratings(c).forEach { (k, v) -> put(k, v) } })
    }.toString(2)

    /** How many favourites and stars a backup holds, before the user says whether to add them. */
    fun backupCounts(json: String): Pair<Int, Int> = runCatching {
        val o = JSONObject(json)
        val f = o.optJSONArray("favourites")?.length() ?: 0
        val r = o.optJSONObject("ratings")?.length() ?: 0
        f to r
    }.getOrDefault(0 to 0)

    /** Adds the backup's favourites and stars to the ones on this phone; nothing that is already set is removed. */
    fun restoreJson(c: Context, json: String) {
        val o = JSONObject(json)
        o.optJSONArray("favourites")?.let { a ->
            val s = favourites(c).toMutableSet()
            for (i in 0 until a.length()) s.add(a.getString(i))
            sp(c).edit().putStringSet("fav", s).apply()
        }
        o.optJSONObject("ratings")?.let { r ->
            val m = ratings(c).toMutableMap()
            r.keys().forEach { k -> val n = r.optInt(k, 0); if (n in 1..5) m[k] = n }
            sp(c).edit().putString("ratings", m.entries.joinToString("\n") { "${it.value}\t${it.key}" }).apply()
        }
    }
}

/** Attach once to the engine's player: measures real playing time per track, even with the screen off. */
class StatsListener(private val app: Context, private val player: Player) : Player.Listener {
    private var item: MediaItem? = null
    private var since = 0L
    private var heard = 0L
    private var counted = false

    private fun flush() {
        val it = item ?: return
        if (since != 0L) { heard += System.currentTimeMillis() - since; since = 0L }
        val n = !counted && heard >= 30_000
        if (n) counted = true
        val m = it.mediaMetadata
        // an online song is kept by its YouTube id (its stream address changes every time), so its plays add up and reach the recap
        val key = com.umutk.pulse.extras.music.OnlineMusic.ofUrl(it.mediaId)?.second?.let { id -> "yt:$id" } ?: it.mediaId
        MusicStats.add(app, key, m.title?.toString(), m.artist?.toString(), m.albumTitle?.toString(), heard, n)
        heard = 0
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (item == null) item = player.currentMediaItem
        if (isPlaying) since = System.currentTimeMillis() else flush()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        flush()
        item = mediaItem; counted = false
        since = if (player.isPlaying) System.currentTimeMillis() else 0L
    }
}
