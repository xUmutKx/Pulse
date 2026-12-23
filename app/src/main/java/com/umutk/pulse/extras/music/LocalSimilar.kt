package com.umutk.pulse.extras.music

import android.content.Context
import com.umutk.pulse.extras.music.stats.MusicStats
import kotlin.math.abs

/** Songs on the phone that are like [seed]: same artist, genre, mood, energy and years, what was skipped often left out. Works without internet. */
object LocalSimilar {
    fun of(c: Context, library: List<Track>, seed: Track, count: Int = 30): List<Track> {
        val moods = Recommendations.moodsOf(seed).toSet()
        val energy = Recommendations.energyOf(seed.genre)
        val artist = seed.artist?.lowercase()?.trim().orEmpty()
        val genre = seed.genre?.lowercase()?.trim().orEmpty()
        val skips = ListenLog.skips(c)
        val ratings = MusicStats.ratings(c)
        val rnd = java.util.Random()
        val scored = library.mapNotNull { t ->
            if (t.path == seed.path || (ratings[t.path] ?: 5) <= 2) return@mapNotNull null
            var w = 0.0
            if (artist.isNotEmpty() && t.artist?.lowercase()?.trim() == artist) w += 3.0
            if (genre.isNotEmpty() && t.genre?.lowercase()?.trim() == genre) w += 4.0
            if (moods.isNotEmpty() && Recommendations.moodsOf(t).any { it in moods }) w += 1.5
            val e = Recommendations.energyOf(t.genre)
            if (energy != null && e != null) w += if (e == energy) 1.0 else -2.0
            if (seed.year > 0 && t.year > 0 && abs(seed.year - t.year) <= 5) w += 1.0
            if (w <= 0.0) return@mapNotNull null
            w -= (skips[t.path] ?: 0).coerceAtMost(6) * .5
            t to (w + rnd.nextDouble() * 1.5)
        }.sortedByDescending { it.second }
        // at most four songs of one artist, so it does not turn into one person's discography
        val per = HashMap<String, Int>()
        return scored.asSequence().map { it.first }.filter { t ->
            val a = t.artist?.lowercase().orEmpty()
            val n = per[a] ?: 0
            per[a] = n + 1
            a.isEmpty() || n < 4
        }.take(count).toList()
    }
}
