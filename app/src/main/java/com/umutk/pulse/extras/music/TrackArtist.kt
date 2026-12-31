package com.umutk.pulse.extras.music

import com.umutk.pulse.tr

/** Folder names that say nothing about who made the music. */
private val GENERIC_FOLDERS = setOf("download", "downloads", "music", "musics", "audio", "media", "sdcard", "emulated", "0", "storage", "documents")

private val VIDEO_WORDS = Regex("(?i)\\s*[\\(\\[](official[^\\)\\]]*|lyrics?[^\\)\\]]*|audio|video|hd|hq|4k|visuali[sz]er|music video|mv)[\\)\\]]")
private val NOT_A_TITLE = Regex("(?i)^(remaster\\w*|live|radio edit|mono|stereo|version|edit|single version|album version|acoustic|instrumental|demo|bonus track).*")

/** A title without the words a video upload adds: "(Official Video)", "[Lyrics]", "(HD)". */
fun stripVideoWords(s: String): String = s.replace(VIDEO_WORDS, "").replace(LOOSE_VIDEO_WORDS, "").trim().trimEnd('-', '–', '|', ' ')

/** The same words with no brackets: "Song - Official Music Video", "Song | Official Audio", "Song official video". */
private val LOOSE_VIDEO_WORDS = Regex("(?i)\\s*[-–|:]?\\s*\\b(official\\s+([\\p{L}]+\\s+)?(video|audio|lyric video|visuali[sz]er|clip|performance|teaser|trailer)|(dance|performance|live)\\s+video|music video|lyric video|lyrics video|resmi klip|resmi video|resm[iî] ses|full hd|4k video)\\b.*$")

/** What stands in brackets in a song's name: "(feat. X)", "[Remix]", also one left open at the end of a cut name. */
private val BRACKETS = Regex("\\s*[\\(\\[\\{（【][^\\(\\)\\[\\]\\{\\}（）【】]*[\\)\\]\\}）】]")
private val OPEN_BRACKET = Regex("\\s*[\\(\\[\\{（【][^\\)\\]\\}）】]*$")

/**
 * The setting "hide what is in brackets" (on by default). The names are shown without them, and the songs of the phone and the downloads get the clean title in their own tags too ([TagTidy]).
 */
object TitleStyle {
    private val state = androidx.compose.runtime.mutableStateOf<Boolean?>(null)
    private val kept = java.util.concurrent.ConcurrentHashMap<String, String>()

    val hide: Boolean get() = state.value ?: (com.umutk.pulse.Compat.app?.let { MusicSettings.hideBrackets(it) } ?: true)

    fun set(c: android.content.Context, on: Boolean) { MusicSettings.setHideBrackets(c, on); state.value = on }

    /** [raw] without its bracketed parts; the whole name when nothing else would be left. Kept, because lists ask for it in every row. */
    fun strip(raw: String): String {
        if (raw.none { it in "([{（【" }) return raw
        if (kept.size > 4000) kept.clear()
        return kept.getOrPut(raw) {
            var s = raw
            // brackets inside brackets go from the inside out
            while (true) { val n = s.replace(BRACKETS, ""); if (n == s) break; s = n }
            s = s.replace(OPEN_BRACKET, "").replace(Regex("\\s{2,}"), " ").trim().trim('-', '–', '|', ' ')
            s.ifEmpty { raw }
        }
    }
}

/** A song's name as it is shown (see [TitleStyle]). */
fun shownTitle(raw: String): String = if (TitleStyle.hide) TitleStyle.strip(raw) else raw

/** "Artist - Title" in a song's name: the two parts, or null when the part after the dash is not a title ("Song - Remastered 2011"). */
fun splitArtistTitle(name: String): Pair<String, String>? {
    val i = name.indexOf(" - ").takeIf { it > 0 } ?: name.indexOf(" – ").takeIf { it > 0 } ?: return null
    val a = name.substring(0, i).trim(); val t = name.substring(i + 3).trim()
    if (a.isEmpty() || t.isEmpty() || a.length > 60 || NOT_A_TITLE.matches(t) || a.all { it.isDigit() || it == '.' || it == ' ' }) return null
    return a to t
}

/** Words of a video that holds many songs of one artist: "Tüm Şarkıları", "Full Album", "Greatest Hits" and what follows them. */
private val COLLECTION = Regex("(?iu)\\s*[-–|:•]?\\s*(t[üu]m [şs]ark[ıi]lar[ıi]?|b[üu]t[üu]n [şs]ark[ıi]lar[ıi]?|en (iyi|g[üu]zel|sevilen|pop[üu]ler) [şs]ark[ıi]lar[ıi]?|se[çc]me [şs]ark[ıi]lar|[şs]ark[ıi]lar[ıi]|full alb[üu]m|tam alb[üu]m|alb[üu]m[üu]?|full album|album|all songs|greatest hits|best songs|playlist|kar[ıi][şs][ıi]k|non ?stop|mix)\\b.*$")

/**
 * The artist of a long video of many songs, from its own name: "Manifest - Tüm Şarkılar" and "MANIFEST Tüm Şarkıları (2024)" are Manifest's,
 * whoever uploaded it. Null when the name does not say.
 */
fun collectionArtist(videoTitle: String?): String? {
    if (videoTitle.isNullOrBlank()) return null
    val clean = stripVideoWords(videoTitle).replace(BRACKETS, " ").replace(Regex("\\s{2,}"), " ").trim()
    // "Artist - Album", "Artist – Album", "Artist | Album"
    for (sep in listOf(" - ", " – ", " | ", " • ")) {
        val i = clean.indexOf(sep)
        if (i > 0) { val a = clean.substring(0, i).trim(); if (a.length in 1..50 && !COLLECTION.matches(a)) return a }
    }
    // "Artist Tüm Şarkılar"
    val m = COLLECTION.find(clean) ?: return null
    return clean.substring(0, m.range.first).trim().trim('-', '–', '|', ':', ' ').takeIf { it.length in 1..50 }
}

/** The artist named in front of the title ("Midlake - Small Mountain" -> Midlake), when the tag's artist is not part of the name (an uploader's channel name). */
fun Track.titleArtist(): String? {
    val raw = stripVideoWords(title ?: path.substringAfterLast('/').substringBeforeLast('.'))
    val (a, _) = splitArtistTitle(raw) ?: return null
    val tag = artist?.trim().orEmpty()
    if (tag.isNotEmpty() && !tag.equals("<unknown>", true) && (a.equals(tag, true) || raw.contains(tag, true))) return null
    return a
}

/**
 * The artist to show for a track, never blank: the tag (MediaStore's "<unknown>" counts as none), else the "Artist - Title"
 * part of the title or file name, else the folder name when it is not a generic one, else "Unknown artist".
 */
fun Track.shownArtist(): String {
    titleArtist()?.let { return it }
    artist?.trim()?.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) && !it.equals("unknown", true) }?.let { return it }
    val name = (title ?: path.substringAfterLast('/').substringBeforeLast('.')).trim()
    if (name.contains(" - ")) name.substringBefore(" - ").trim().takeIf { it.isNotEmpty() }?.let { return it }
    if (!path.contains("://")) {
        val folder = path.substringBeforeLast('/', "").substringAfterLast('/').trim()
        if (folder.isNotEmpty() && folder.lowercase() !in GENERIC_FOLDERS) return folder
    }
    return tr("Unknown artist", "Bilinmeyen sanatçı")
}

private val tagArtists = java.util.concurrent.ConcurrentHashMap<String, String>()

/**
 * [shownArtist] with the file's own tag as a last resort before "Unknown artist": the track the player holds may carry no artist (a widget, a restored queue),
 * while the file and the library know it. Read once per file and kept.
 */
fun Track.artistFor(ctx: android.content.Context): String {
    titleArtist()?.let { return it }
    val plain = artist?.trim()?.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) && !it.equals("unknown", true) }
    if (plain != null) return plain
    // the scanned library has it
    MusicLibrary.tracks.value.firstOrNull { it.path == path }?.artist?.trim()?.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) && !it.equals("unknown", true) }?.let { return it }
    tagArtists[path]?.let { if (it.isNotEmpty()) return it }
    if (!path.contains("://") && !tagArtists.containsKey(path)) {
        val a = runCatching {
            val r = android.media.MediaMetadataRetriever()
            try { r.setDataSource(path); (r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)).orEmpty().trim() } finally { r.release() }
        }.getOrDefault("")
        tagArtists[path] = a
        if (a.isNotEmpty()) return a
    }
    return shownArtist()
}
