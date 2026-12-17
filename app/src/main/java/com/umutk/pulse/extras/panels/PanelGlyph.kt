package com.umutk.pulse.extras.panels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The line glyphs of the panels' switches and actions (24 px grid, drawn with a round 1.8 px line, in the style of Fluent's regular icons).
 * Drawn here rather than through the look's icon set, because the panel window is not one of Pulse's pages: it keeps the panel's own colours.
 */
object PanelGlyphs {
    val paths = mapOf(
        "wifi" to "M2.5 9a14 14 0 0 1 19 0 M5.5 12.2a9.5 9.5 0 0 1 13 0 M8.6 15.4a5 5 0 0 1 6.8 0 M12 19h.01",
        "bluetooth" to "M7 7l10 10-5 4V3l5 4L7 17",
        "torch" to "M8 3h8v4l-2 3v11h-4V10L8 7z M12 13v2",
        "rotate" to "M4 12a8 8 0 0 1 14-5.3 M18 3v4h-4 M20 12a8 8 0 0 1-14 5.3 M6 21v-4h4",
        "dnd" to "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M8 12h8",
        "sound" to "M11 5L6 9H3v6h3l5 4z M15.5 8.5a5 5 0 0 1 0 7 M18.5 5.5a9 9 0 0 1 0 13",
        "location" to "M12 21s-6-5.5-6-11a6 6 0 0 1 12 0c0 5.5-6 11-6 11z M12 8a2 2 0 1 0 0 4a2 2 0 1 0 0-4z",
        "airplane" to "M12 2.5c.8 0 1.5.7 1.5 1.5v5.5l7.5 4.5v2l-7.5-2.3V18l2 1.5V21L12 20l-3.5 1v-1.5l2-1.5v-4.3L3 16v-2l7.5-4.5V4c0-.8.7-1.5 1.5-1.5z",
        "data" to "M7 20V5 M4 8l3-3 3 3 M17 4v15 M14 16l3 3 3-3",
        "saver" to "M8 4h8a1 1 0 0 1 1 1v15a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z M10 2h4 M12.5 8l-2 5h3l-2 5",
        "nfc" to "M7 4h10a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z M9 16V8l6 8V8",
        "screenshot" to "M4 8V5a1 1 0 0 1 1-1h3 M16 4h3a1 1 0 0 1 1 1v3 M20 16v3a1 1 0 0 1-1 1h-3 M8 20H5a1 1 0 0 1-1-1v-3",
        "lock" to "M6 11h12v9H6z M8.5 11V8a3.5 3.5 0 0 1 7 0v3",
        "power" to "M12 3v8 M6.3 6.8a8 8 0 1 0 11.4 0",
        "notifications" to "M6 17v-6a6 6 0 0 1 12 0v6l1.5 2h-15z M10 21h4",
        "quick" to "M4 4h7v7H4z M13 4h7v7h-7z M4 13h7v7H4z M13 13h7v7h-7z",
        "split" to "M5 3h14a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z M4 12h16",
        "back" to "M15 5l-7 7 7 7",
        "home" to "M4 11l8-7 8 7 M6 9.5V20h12V9.5",
        "recents" to "M6 6h12v14H6z M8 3h8",
        "lastapp" to "M4 8h13l-3-3 M20 16H7l3 3",
        "panel" to "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z M15 3v18 M18 8v.01 M18 12v.01 M18 16v.01",
        "kill" to "M6 6l12 12 M18 6L6 18",
        "close" to "M6 6l12 12 M18 6L6 18",
        "volup" to "M11 5L6 9H3v6h3l5 4z M17 9v6 M14 12h6",
        "voldown" to "M11 5L6 9H3v6h3l5 4z M14 12h6",
        "play" to "M7 4l13 8-13 8z",
        "pause" to "M7 4h3v16H7z M14 4h3v16h-3z",
        "next" to "M5 4l10 8-10 8z M18 4v16",
        "prev" to "M19 4L9 12l10 8z M6 4v16",
        "search" to "M10.5 4a6.5 6.5 0 1 0 0 13a6.5 6.5 0 1 0 0-13z M15.5 15.5L20 20",
        "gear" to "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z M12 2v3 M12 19v3 M2 12h3 M19 12h3 M4.9 4.9L7 7 M17 17l2.1 2.1 M4.9 19.1L7 17 M17 7l2.1-2.1",
        "folder" to "M3 6a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
        "web" to "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M3 12h18 M12 3c3 3 3 15 0 18 M12 3c-3 3-3 15 0 18",
        "person" to "M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8z M4 21a8 8 0 0 1 16 0",
        "list" to "M9 6h11 M9 12h11 M9 18h11 M4.5 6h.01 M4.5 12h.01 M4.5 18h.01",
        "grid" to "M4 4h6v6H4z M14 4h6v6h-6z M4 14h6v6H4z M14 14h6v6h-6z",
        "check" to "M5 12.5l4.5 4.5L19 7",
        "add" to "M12 5v14 M5 12h14",
        "edit" to "M4 20h4L19 9l-4-4L4 16z",
        "clipboard" to "M9 4h6v3H9z M9 5.5H7a1 1 0 0 0-1 1V20a1 1 0 0 0 1 1h10a1 1 0 0 0 1-1V6.5a1 1 0 0 0-1-1h-2 M9 11h6 M9 15h4",
        "pin" to "M14.5 3.5l6 6-2.5 1-3.5 3.5.5 4-1.5 1.5-4-4-4.5 4.5 M9 15l-4-4 1.5-1.5 4 .5L14 6.5z",
        "copy" to "M9 8h10a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1z M16 8V5a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h3",
        "share" to "M18 3a3 3 0 1 0 0 6a3 3 0 1 0 0-6z M6 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z M18 15a3 3 0 1 0 0 6a3 3 0 1 0 0-6z M8.6 10.7l6.8-3.4 M8.6 13.3l6.8 3.4",
        "toolbox" to "M3 9h18v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z M8 9V6a1 1 0 0 1 1-1h6a1 1 0 0 1 1 1v3 M3 13h18 M10 12v2 M14 12v2",
        "image" to "M4 5h16v14H4z M4 16l5-5 4 4 2-2 5 5 M15 9h.01",
        "music" to "M9 18V5l11-2v13 M9 18a3 3 0 1 1-6 0a3 3 0 1 1 6 0z M20 16a3 3 0 1 1-6 0a3 3 0 1 1 6 0z",
        "apps" to "M5 5h3v3H5z M10.5 5h3v3h-3z M16 5h3v3h-3z M5 10.5h3v3H5z M10.5 10.5h3v3h-3z M16 10.5h3v3h-3z M5 16h3v3H5z M10.5 16h3v3h-3z M16 16h3v3h-3z",
        "widgets" to "M4 4h7v7H4z M14.5 3.5l5 5-5 5-5-5z M4 14h7v7H4z M14 14h7v7h-7z",
        "clock" to "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M12 7v5l3 2",
        "pair" to "M3 5h8v14H3z M13 5h8v14h-8z",
        "camera" to "M4 8h3l2-3h6l2 3h3v12H4z M12 10a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7z",
        "setting" to "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z M12 2v3 M12 19v3 M2 12h3 M19 12h3",
        "popup" to "M4 4h16v16H4z M9 9h11 M9 9v11",
        "info" to "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M12 11v6 M12 7.5v.01",
        "trash" to "M4 7h16 M9 7V4h6v3 M6 7l1 13h10l1-13",
        "chevron" to "M6 9l6 6 6-6",
        "up" to "M6 15l6-6 6 6",
        "down" to "M6 9l6 6 6-6",
    )
    private val cache = HashMap<String, Path>()
    fun path(k: String): Path? = cache[k] ?: paths[k]?.let { runCatching { PathParser().parsePathString(it).toPath() }.getOrNull() }?.also { cache[k] = it }
}

@Composable
fun PanelGlyph(key: String, tint: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    val p = remember(key) { PanelGlyphs.path(key) ?: PanelGlyphs.path("panel") }
    Canvas(modifier.size(size)) {
        if (p == null) return@Canvas
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            drawPath(p, tint, style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
