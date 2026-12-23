package com.umutk.pulse.extras.lyrics

/**
 * Whether lyrics found somewhere are the lyrics of the song that plays. A song's name alone is not enough ("Defa" is not "Son Defa", and ten artists have
 * a song of the same name): the name and the artist must both fit. Used by every source, so none can give another song's lyrics.
 */
internal object LyricsFit {
    private val tail = Regex("""(?i)\s+(official\s+)?((music|lyrics?)\s+)?(video|audio|klip|clip|visuali[sz]er|lyrics?|hd|4k)\s*$""")
    private val dash = Regex("""\s+[-–—|]\s+""")
    private val kinds = listOf("remix", "live", "canlı", "acoustic", "akustik", "instrumental", "karaoke", "cover", "sped up", "slowed", "nightcore", "enstrümantal")

    private fun clean(t: String): String = Lyrics.cleanTitle(t).let { c -> if (c.isBlank()) t else c }.replace(tail, "").trim()
    private fun known(a: String) = a.isNotBlank() && !a.equals("<unknown>", true) && !a.equals("unknown artist", true) && !a.equals("unknown", true)
    private fun artistName(a: String) = a.replace(Regex("""(?i)\s*(-\s*topic|vevo|official)\s*$"""), "").trim()

    /** The names a song may have: as given, and when the title is a video's ("Artist - Title") its two halves. */
    fun names(title: String, artist: String): List<Pair<String, List<String>>> = buildList {
        val a = if (known(artist)) (listOf(artistName(artist)) + Lyrics.splitArtists(artistName(artist))).distinct() else emptyList()
        add(clean(title) to a)
        val p = title.split(dash, 2).map { it.trim() }
        if (p.size == 2 && p.all { clean(it).isNotEmpty() }) {
            add(clean(p[1]) to (listOf(p[0]) + Lyrics.splitArtists(p[0])).distinct())
            add(clean(p[0]) to (listOf(p[1]) + Lyrics.splitArtists(p[1])).distinct())
        }
    }.filter { it.first.isNotBlank() }

    /** 0..1 for two song names; a name inside a longer one counts only for the part it fills. */
    fun title(a: String, b: String): Float {
        val x = Lyrics.fold(clean(a)); val y = Lyrics.fold(clean(b))
        if (x.isEmpty() || y.isEmpty()) return 0f
        if (x == y) return 1f
        if (x.filter(Char::isDigit) != y.filter(Char::isDigit)) return 0f
        if (x.contains(y) || y.contains(x)) return minOf(x.length, y.length).toFloat() / maxOf(x.length, y.length)
        return Lyrics.alike(x, y)
    }

    private fun artist(want: List<String>, got: String): Float {
        val g = (listOf(got) + Lyrics.splitArtists(got)).filter { it.isNotBlank() }
        return want.maxOfOrNull { w -> g.maxOfOrNull { x ->
            val f = Lyrics.fold(w); val h = Lyrics.fold(x)
            // a short name inside another word is no match ("Ed" in "Teddy")
            if (f != h && minOf(f.length, h.length) < 4 && (f.contains(h) || h.contains(f))) 0f else Lyrics.alike(w, x)
        } ?: 0f } ?: 0f
    }

    private fun latin(s: String) = s.none { it.isLetter() && Character.UnicodeBlock.of(it).toString().let { b -> !b.startsWith("BASIC_LATIN") && !b.startsWith("LATIN") } }
    private fun kindsOf(s: String) = s.lowercase().let { l -> kinds.filter { Regex("""(^|[^\p{L}])""" + Regex.escape(it) + """($|[^\p{L}])""").containsMatchIn(l) }.toSet() }

    /** How well a find fits the song (more is better), or null when it is another song. Lengths in milliseconds, 0 when not known. */
    fun score(title: String, artist: String, durationMs: Long, gotTitle: String, gotArtist: String, gotMs: Long): Float? {
        val off = if (durationMs > 0 && gotMs > 0) kotlin.math.abs(durationMs - gotMs) else -1L
        var best: Float? = null
        for ((t, artists) in names(title, artist)) {
            val ts = title(t, gotTitle)
            if (ts < .8f) continue
            val s = when {
                artists.isNotEmpty() -> {
                    val ars = artist(artists, gotArtist)
                    when {
                        ars >= .72f -> ts * .6f + ars * .4f
                        // the same song written in another alphabet ("Кино" / "Kino"): the length must be the same
                        ts == 1f && off in 0..2_500 && latin(artists.first()) != latin(gotArtist) -> .75f
                        else -> null
                    }
                }
                // no artist is known: only the very same name and the same length
                ts == 1f && off in 0..3_000 -> .7f
                else -> null
            } ?: continue
            if (best == null || s > best) best = s
        }
        val b = best ?: return null
        val kind = if (kindsOf(title) == kindsOf(gotTitle)) 0f else -.2f
        val len = when { off < 0 -> 0f; off <= 3_000 -> .12f; off <= 8_000 -> .05f; off <= 20_000 -> -.05f; else -> -.2f }
        return b + kind + len
    }

    fun fits(title: String, artist: String, durationMs: Long, r: LyricsRecord) = score(title, artist, durationMs, r.trackName, r.artistName, r.durationMs) != null
}
