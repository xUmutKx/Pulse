// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

/**
 * Typo-tolerant search: a word of the query that matches no known app name is replaced by the nearest known word (one wrong letter in
 * a short word, two in a long one), so "stram" finds Steam and "telgram" finds Telegram. The known words are the names of the apps in
 * the lists, on the phone and a set of well-known apps and games.
 */
object Fuzzy {
    private val common = listOf(
        "steam", "whatsapp", "telegram", "instagram", "youtube", "spotify", "discord", "netflix", "tiktok", "twitter", "facebook", "messenger",
        "chrome", "firefox", "brave", "opera", "minecraft", "roblox", "pubg", "fortnite", "genshin", "impact", "clash", "royale", "brawl", "stars",
        "subway", "surfers", "among", "candy", "crush", "pokemon", "free", "fire", "call", "duty", "mobile", "legends", "asphalt", "gmail",
        "google", "maps", "photos", "drive", "translate", "snapchat", "pinterest", "reddit", "twitch", "signal", "threads", "linkedin", "zoom",
        "teams", "outlook", "office", "word", "excel", "vlc", "mxplayer", "newpipe", "revanced", "morphe", "termux", "shizuku", "magisk",
        "obtainium", "fdroid", "aurora", "aptoide", "epic", "games", "valorant", "terraria", "stardew", "valley", "geometry", "dash", "chess",
        "duolingo", "shazam", "soundcloud", "deezer", "amazon", "prime", "video", "disney", "plus", "trendyol", "hepsiburada", "getir", "yemeksepeti",
        "samsung", "galaxy", "camera", "gallery", "keyboard", "launcher", "nova", "weather", "calculator", "notes", "files", "manager",
    )
    private var cacheKey = -1
    private var words: Set<String> = emptySet()

    private fun norm(x: String) = x.lowercase().replace('ı', 'i').replace('ş', 's').replace('ğ', 'g').replace('ü', 'u').replace('ö', 'o').replace('ç', 'c')

    @Synchronized
    private fun vocab(names: () -> List<String>, size: Int): Set<String> {
        if (size != cacheKey) {
            words = (common + names().flatMap { norm(it).split(Regex("[^a-z0-9]+")) }).filter { it.length >= 3 }.toHashSet()
            cacheKey = size
        }
        return words
    }

    /** The query with its misspelt words put right; the same query when every word is known or nothing is near enough. */
    fun fix(q: String, size: Int, names: () -> List<String>): String {
        val v = vocab(names, size)
        val parts = norm(q).trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return q
        var changed = false
        val out = parts.map { w ->
            if (w.length < 4 || w in v || v.any { it.startsWith(w) }) return@map w
            val max = if (w.length <= 6) 1 else 2
            var best: String? = null; var bestD = max + 1
            for (c in v) {
                if (kotlin.math.abs(c.length - w.length) > max) continue
                val d = dist(w, c, bestD)
                if (d < bestD || (d == bestD && best != null && c in common && best !in common)) { bestD = d; best = c }
            }
            if (best != null && bestD <= max) { changed = true; best } else w
        }
        return if (changed) out.joinToString(" ") else q
    }

    /** Damerau–Levenshtein distance (a swap of two letters counts once); stops early beyond [cap]. */
    private fun dist(a: String, b: String, cap: Int): Int {
        val n = a.length; val m = b.length
        val d = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) d[i][0] = i
        for (j in 0..m) d[0][j] = j
        for (i in 1..n) {
            var rowMin = Int.MAX_VALUE
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = minOf(v, d[i - 2][j - 2] + 1)
                d[i][j] = v; if (v < rowMin) rowMin = v
            }
            if (rowMin > cap) return cap + 1
        }
        return d[n][m]
    }
}
