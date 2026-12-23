package com.umutk.pulse.extras.music

import android.content.Context

/**
 * Albums as they were made: one key per real album (name plus album artist, or the folder when the file has no album artist, so two
 * albums with the same name stay apart), disc and track order, and a label that tells same-named albums apart.
 */
object AlbumIndex {
    private class Data(val source: List<Track>, val byPath: Map<String, Track>, val labels: Map<String, String>)

    @Volatile private var data: Data? = null

    private val discFolder = Regex("(?i)^(cd|disc|disk)\\s*[-_.]?\\s*\\d{1,2}$")

    private fun albumOf(t: Track): String? = t.album?.trim()?.takeIf { it.isNotEmpty() && it.lowercase() !in FOLDER_ALBUMS && !it.equals("<unknown>", true) }

    /** Null when the song has no album. */
    fun key(t: Track): String? {
        val album = albumOf(t) ?: return null
        val aa = t.albumArtist?.trim()?.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) }
        val who = aa ?: run {
            var dir = t.path.substringBeforeLast('/', "")
            if (discFolder.matches(dir.substringAfterLast('/'))) dir = dir.substringBeforeLast('/', "")
            // a folder where everything lands (Music, Download) says nothing about the album: the artist does
            if (dir.isEmpty() || dir.substringAfterLast('/').lowercase() in FOLDER_ALBUMS || t.path.startsWith("http")) t.artist.orEmpty() else dir
        }
        return album.lowercase() + "\u0001" + who.lowercase()
    }

    private fun of(): Data {
        val lib = MusicLibrary.tracks.value
        data?.takeIf { it.source === lib }?.let { return it }
        val byPath = lib.associateBy { it.path }
        val keys = HashMap<String, LinkedHashMap<String, MutableList<Track>>>()
        for (t in lib) {
            val k = key(t) ?: continue
            keys.getOrPut(albumOf(t)!!.lowercase()) { LinkedHashMap() }.getOrPut(k) { ArrayList() } += t
        }
        val labels = HashMap<String, String>()
        for (same in keys.values) {
            if (same.size < 2) continue
            for (list in same.values) {
                val first = list.first()
                val who = first.albumArtist?.takeIf { it.isNotBlank() } ?: first.artist?.takeIf { it.isNotBlank() } ?: first.path.substringBeforeLast('/', "").substringAfterLast('/')
                list.forEach { labels[it.path] = albumOf(it)!! + " \u00B7 " + who }
            }
        }
        return Data(lib, byPath, labels).also { data = it }
    }

    /** The library's copy of a song of the queue (the queue keeps only title, artist and album). */
    fun full(t: Track): Track = of().byPath[t.path] ?: t
    fun byPath(path: String): Track? = of().byPath[path]

    /** The album name as lists show it: with the artist when another album has the same name. */
    fun label(t: Track): String? = of().labels[t.path] ?: albumOf(t)

    val order: Comparator<Track> = compareBy<Track> { it.discNo.coerceAtLeast(1) }.thenBy { if (it.trackNo > 0) it.trackNo else Int.MAX_VALUE }

    /** Runs of songs of one album are put in disc and track order; [start] still points at the same song afterwards. */
    fun inAlbumOrder(c: Context, list: List<Track>, start: Int): Pair<List<Track>, Int> {
        if (!MusicSettings.albumOrder(c) || list.size < 2) return list to start
        val full = list.map { full(it) }
        val keys = full.map { key(it) }
        val out = ArrayList<Int>(list.size)
        var i = 0
        var changed = false
        while (i < full.size) {
            var j = i + 1
            while (keys[i] != null && j < full.size && keys[j] == keys[i]) j++
            val run = (i until j).toList()
            if (run.size > 1 && run.all { full[it].trackNo > 0 }) {
                val sorted = run.sortedWith { a, b -> order.compare(full[a], full[b]) }
                if (sorted != run) changed = true
                out += sorted
            } else out += run
            i = j
        }
        if (!changed) return list to start
        return out.map { list[it] } to out.indexOf(start).coerceAtLeast(0)
    }

    /** Two queue entries that follow one another on the same album: no fade between them. */
    fun continues(c: Context, a: String?, b: String?): Boolean {
        if (a == null || b == null || !MusicSettings.albumOrder(c) || (PlayModes.shuffle != ShuffleKind.OFF && PlayModes.shuffle != ShuffleKind.ALBUMS)) return false
        // the songs cut out of one long file belong together
        if (Chapters.isChapter(a) && Chapters.isChapter(b)) return Chapters.real(a) == Chapters.real(b)
        val x = byPath(a)?.let { key(it) } ?: return false
        return x == byPath(b)?.let { key(it) }
    }
}
