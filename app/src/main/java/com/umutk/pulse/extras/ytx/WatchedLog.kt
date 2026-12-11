package com.umutk.pulse.extras.ytx

import org.json.JSONArray
import org.json.JSONObject

/**
 * Videos watched in this player, kept on the phone (newest first, 200): the History page shows them when no account is signed in
 * (a signed-in account keeps its own history at YouTube). Music mode has its own list ([RecentMusic]).
 */
object WatchedLog {
    private const val MAX = 200
    private const val RECENT_RECOMMENDATION_EXCLUSIONS = 12
    private val prefs by lazy { YTXTubeApplication.appContext.getSharedPreferences("watched_log", android.content.Context.MODE_PRIVATE) }

    @Synchronized fun all(): List<VideoItem> = runCatching {
        val a = JSONArray(prefs.getString("list", "[]"))
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id"); if (id.isBlank()) return@mapNotNull null
            VideoItem(id, o.optString("title"), o.optString("channel"), null, o.optString("thumb").takeIf { it.isNotBlank() }, null, o.optLong("duration"), -1, null)
        }
    }.getOrDefault(emptyList())

    @Synchronized fun record(v: VideoItem) {
        if (v.id.length != 11 || v.localUri != null) return
        val l = (listOf(v) + all().filter { it.id != v.id }).take(MAX)
        val a = JSONArray()
        l.forEach { a.put(JSONObject().put("id", it.id).put("title", it.title).put("channel", it.channel).put("thumb", it.thumbnail ?: "").put("duration", it.durationSec)) }
        prefs.edit().putString("list", a.toString()).apply()
    }

    @Synchronized fun recentIds(limit: Int = RECENT_RECOMMENDATION_EXCLUSIONS): Set<String> =
        all().asSequence().take(limit.coerceAtLeast(0)).mapTo(HashSet()) { it.id }
}

internal fun freshRecommendations(
    currentId: String,
    candidates: List<VideoItem>,
    recentlyWatched: Set<String>,
): List<VideoItem> {
    val seen = HashSet<String>()
    return FeedMix.diversify(candidates.filter { it.id.isNotBlank() && it.id != currentId && it.id !in recentlyWatched && seen.add(it.id) }, cap = 4)
}

/**
 * Keeps a feed varied: one watched video must not turn the whole page into that channel. Every card is scored against what is already
 * placed (the same channel close by, the same channel many times, a title on the same subject as the last few, a channel just watched)
 * and the least repetitive of the next dozen goes next; a channel over its cap waits, and only fills in when the page would be too short.
 */
internal object FeedMix {
    private val STOP = setOf("with", "this", "that", "from", "your", "what", "when", "have", "will", "about", "official", "video", "videos", "full",
        "episode", "part", "new", "best", "ile", "için", "nasıl", "bölüm", "şimdi", "olan", "gibi", "kadar", "daha", "çok", "neden")
    private fun key(v: VideoItem) = (v.channelUrl?.takeIf { it.isNotBlank() } ?: v.channel).lowercase().trim()
    private fun words(t: String) = t.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 3 && it !in STOP }.toSet()

    /** The channels of the last few videos watched here: they get at most one card per page. */
    fun hotChannels(n: Int = 3): Set<String> = WatchedLog.all().take(n).map { key(it) }.filter { it.isNotBlank() }.toSet()

    fun diversify(list: List<VideoItem>, before: List<VideoItem> = emptyList(), hot: Set<String> = emptySet(), cap: Int = 2): List<VideoItem> {
        if (list.size < 3) return list
        val per = HashMap<String, Int>()
        before.takeLast(24).forEach { per.merge(key(it), 1, Int::plus) }
        val recent = ArrayDeque<Pair<String, Set<String>>>()
        before.takeLast(4).forEach { recent.addLast(key(it) to words(it.title)) }
        val pool = list.toMutableList()
        val out = ArrayList<VideoItem>(list.size)
        val waiting = ArrayList<VideoItem>()
        while (pool.isNotEmpty()) {
            var bi = 0; var best = Double.MAX_VALUE
            for (i in 0 until minOf(12, pool.size)) {
                val v = pool[i]; val k = key(v); val w = words(v.title)
                var pen = i * .18 + (per[k] ?: 0) * 1.3
                if (k in hot) pen += 2.0
                recent.forEachIndexed { j, (rk, rw) ->
                    if (rk == k) pen += 2.5 + j
                    val o = (w intersect rw).size
                    if (o >= 2) pen += o * .7
                }
                if (pen < best) { best = pen; bi = i }
            }
            val v = pool.removeAt(bi); val k = key(v)
            if ((per[k] ?: 0) >= (if (k in hot) 1 else cap)) { waiting += v; continue }
            out += v; per.merge(k, 1, Int::plus)
            recent.addLast(k to words(v.title)); if (recent.size > 4) recent.removeFirst()
        }
        // a page that would be too short takes back a few of the held ones, spread out
        if (out.size < 10 && waiting.isNotEmpty()) waiting.take(10 - out.size).forEachIndexed { i, v -> out.add(minOf(out.size, 3 + i * 4), v) }
        return out
    }
}
