package com.umutk.pulse.extras.music.poweramp

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.umutk.pulse.extras.music.OnlineArt
import com.umutk.pulse.extras.music.Track

enum class PowerampBackdrop { BLACK, BLURRED_ART, SOLID }

/** Seek bar look: waveform bars, evenly spaced blocks, or a thin line. */
enum class PowerampSeek { WAVE, BARS, LINE }

/** Bottom dock look: floating pill, flat full-width bar, or flat bar with an underline under the open tab. */
enum class PowerampTabs { PILL, FLAT, UNDERLINE }

/** Transport buttons: bare glyph (as in Poweramp), accent circle, accent rounded square, accent soft square. */
enum class PowerampButtons { PLAIN, ROUND, SOFT, SQUARE }

/**
 * Colours and backdrop of the Poweramp-style player. Pass explicit values to theme it;
 * [materialYou] takes the accent and button colours from the system palette.
 */
data class PowerampStyle(
    val text: Color = Color.White,
    val textDim: Color = Color(0xFF9A9A9A),
    val panel: Color = Color(0xFF1A1A1A),
    val accent: Color = Color(0xFF1DE9A8),
    val onAccent: Color = Color.Black,
    val backdrop: PowerampBackdrop = PowerampBackdrop.BLACK,
    val solid: Color = Color.Black,
    /** Fill for the title/folder chips and mode buttons. */
    val chip: Color = Color(0xFF2B2B2B),
    /** When set with a SOLID backdrop, the backdrop is a vertical gradient from [solid] to this. */
    val gradientTo: Color? = null,
    /** Corner of the big cover. A large value makes it a circle. */
    val artCorner: Dp = 16.dp,
    val seek: PowerampSeek = PowerampSeek.WAVE,
    val tabs: PowerampTabs = PowerampTabs.PILL,
    val buttons: PowerampButtons = PowerampButtons.PLAIN,
) {
    /** Text colour that stays readable on the backdrop. Only a light solid colour flips it to black. */
    val onBackdrop: Color
        get() = if (backdrop == PowerampBackdrop.SOLID && solid.luminance() > .5f) Color.Black else text

    /** Transport icon family follows the button shape: bare/filled, rounded, thin line, sharp (pixel when also square-cornered). */
    val icons: com.umutk.pulse.extras.ui.IconStyle
        get() = when (buttons) {
            PowerampButtons.PLAIN -> com.umutk.pulse.extras.ui.IconStyle.FILLED
            PowerampButtons.ROUND -> com.umutk.pulse.extras.ui.IconStyle.ROUNDED
            PowerampButtons.SOFT -> com.umutk.pulse.extras.ui.IconStyle.LINE
            PowerampButtons.SQUARE -> if (artCorner == 0.dp) com.umutk.pulse.extras.ui.IconStyle.PIXEL else com.umutk.pulse.extras.ui.IconStyle.SHARP
        }

    companion object {
        @Composable
        fun materialYou(backdrop: PowerampBackdrop = PowerampBackdrop.BLACK, solid: Color = Color.Black): PowerampStyle {
            val c = MaterialTheme.colorScheme
            return PowerampStyle(
                panel = Color.White.copy(alpha = .10f),
                accent = c.primary,
                onAccent = c.onPrimary,
                backdrop = backdrop,
                solid = solid,
            )
        }
    }
}

/** m:ss for a position in milliseconds. */
fun formatMs(ms: Int): String {
    val s = ms.coerceAtLeast(0) / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

/** The song's own name: the "Artist - " in front and video words like "(Official Video)" are left out. For lyrics, covers and tags; the screen shows [displayName]. */
fun Track.songName(): String {
    val raw = title ?: path.substringAfterLast('/').substringBeforeLast('.')
    return songNames.getOrPut(raw) {
        if (songNames.size > 4000) songNames.clear()
        val clean = com.umutk.pulse.extras.music.stripVideoWords(raw)
        com.umutk.pulse.extras.music.splitArtistTitle(clean)?.second ?: clean.ifEmpty { raw }
    }
}

// a list asks for the name of every row at every draw, a sort for every song: worked out once per name
private val songNames = java.util.concurrent.ConcurrentHashMap<String, String>()

/** [songName] as the screen shows it: what is in brackets is left out while that setting is on (the default). */
fun Track.displayName(): String {
    if (com.umutk.pulse.extras.music.TitleStyle.hide) return com.umutk.pulse.extras.music.TitleStyle.strip(songName())
    val raw = title ?: path.substringAfterLast('/').substringBeforeLast('.')
    return com.umutk.pulse.extras.music.splitArtistTitle(raw)?.second ?: raw
}

/** Name of the folder that holds the file, shown as the folder chip. */
fun Track.folderName(): String {
    // an online song (and each song cut out of a long video) shows its artist at once
    if (OnlineArt.isOnline(path)) return artist?.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }.orEmpty()
    val dir = path.substringBeforeLast('/', "").substringAfterLast('/')
    // a storage folder with a plain name ("audio", "Music", "Download", a cache) says nothing about the song: its artist is shown instead
    return if (dir.lowercase().trimStart('.') in GENERIC_DIRS) artist?.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) } ?: dir else dir
}

private val GENERIC_DIRS = setOf("audio", "audios", "music", "musics", "media", "download", "downloads", "files", "cache", "songs", "tracks", "sounds", "ytmusic", "yt", "offline")

/**
 * The artist: the tag, or, when the tag is blank, the part of the file name before " - " ("Artist - Title.mp3").
 * A leading number ("01 - Title") is a track number, not an artist.
 */
fun Track.artistTag(): String? {
    artist?.takeIf { it.isNotBlank() }?.let { return it }
    val name = path.substringAfterLast('/').substringBeforeLast('.')
    val head = name.substringBefore(" - ", "").trim()
    return head.takeIf { it.isNotEmpty() && name.contains(" - ") && !head.all { c -> c.isDigit() } }
}

/** The engine's copy of a track has only title, artist and album; the library copy also has genre, year and composer. */
fun Track.inLibrary(library: List<Track>): Track = library.firstOrNull { it.path == path } ?: this
