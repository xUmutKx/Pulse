package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import java.io.File

/**
 * Which picture of the street the little person opens: Google's, our own streets as a game, or Mapillary's.
 * The map and the street are two processes, and each keeps its own copy of the preferences: a source picked in one was never seen by the other
 * (and written over by it). So it stands in a small file of its own that is read anew every time.
 */
internal object StreetPick {
    val ids = listOf("google", "game", "mapillary")
    /** Bumped when it changes here, so that what shows it draws again. */
    private var seen by mutableStateOf("")
    private fun file(c: Context) = File(c.applicationContext.filesDir, "street_view.txt")

    fun get(c: Context): String = runCatching { file(c).readText().trim() }.getOrNull()?.takeIf { it in ids }
        ?: c.getSharedPreferences("map3d", Context.MODE_PRIVATE).getString("street_view", null)?.takeIf { it in ids } ?: "google"
    fun set(c: Context, id: String) { if (id !in ids) return
        runCatching { val f = file(c); val t = File(f.path + ".new"); t.writeText(id); if (!t.renameTo(f)) f.writeText(id) }; seen = id }

    /** The source for something on the screen: what was last read; [look] reads it again. */
    fun shown(c: Context): String = seen.ifEmpty { get(c) }
    fun look(c: Context) { val now = get(c); if (now != seen) seen = now }

    fun name(id: String) = when (id) { "game" -> tr("Game", "Oyun"); "mapillary" -> "Mapillary"; else -> "Google" }
    fun glyph(id: String) = if (id == "mapillary") "road" else id

    /** The three sources by name, beside the button of the little person; the one in use is ticked. */
    @Composable
    fun Menu(now: String, ink: Color, shape: Shape, pick: (String) -> Unit, close: () -> Unit) {
        val beside = object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val y = anchorBounds.top + (anchorBounds.height - popupContentSize.height) / 2
                return IntOffset((anchorBounds.left - popupContentSize.width).coerceAtLeast(0), y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)))
            }
        }
        Popup(beside, close, PopupProperties(focusable = true)) {
            Column(Modifier.padding(end = 8.dp).clip(shape).background(if (ink == Color.White) Color(0xFF0B0B0C) else Color.White).border(1.dp, ink.copy(alpha = .16f), shape).padding(4.dp).width(168.dp)) {
                ids.forEach { id -> val on = id == now
                    Row(Modifier.clip(shape).background(if (on) T.accent.copy(alpha = .18f) else Color.Transparent).clickable { pick(id) }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MapGlyph(glyph(id), if (on) T.accent else ink, 20.dp)
                        Text(name(id), color = if (on) T.accent else ink, fontSize = 14.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, modifier = Modifier.weight(1f))
                        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) { if (on) PIcon("check", T.accent, 16.dp) }
                    }
                }
            }
        }
    }
}
