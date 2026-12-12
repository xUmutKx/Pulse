package com.umutk.pulse.extras.island

import android.graphics.Bitmap

/** A button on the opened island. */
class IslandAct(val label: String, val run: () -> Unit)

/**
 * One thing the island shows: a song, a charger, a headset, a notification. [prio] decides which one is in front when several are there (higher first);
 * [ttl] is how long a short alert stays, in ms (0 = until its source takes it away, like the torch or a song).
 */
class IslandItem(
    val id: String, val kind: String, val title: String, val sub: String = "", val icon: Bitmap? = null, val color: Int = 0,
    val progress: Float = -1f, val level: Float = -1f, val acts: List<IslandAct> = emptyList(), val ttl: Long = 0L, val prio: Int = 1,
    val playing: Boolean = false, val onTap: (() -> Unit)? = null, val at: Long = System.currentTimeMillis(),
    /** The lyric line being sung (a song with timed lyrics), and how many of its letters are sung already (-1: the line has no word times). */
    val lyric: String? = null, val sung: Int = -1,
    /** The app it came from (its name is shown above the title) and its package (for the per-app rules and clearing it from the shade). */
    val app: String = "", val pkg: String = "",
    /** The notification's key in the shade, so sliding it away can clear it there too. */
    val key: String? = null,
    /** A song's played and whole length, in ms (-1: unknown). */
    val pos: Long = -1L, val dur: Long = -1L,
    /** A coloured light turns around the island's edge while this is in front (Pulse AI while it answers). */
    val glow: Boolean = false,
)
