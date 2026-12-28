package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
    private val all = listOf("google", "game", "mapillary")
    /** What there is to choose from: Google and the game; Mapillary only once it is switched on in the map's settings. */
    fun ids(c: Context) = if (extra(c)) all else all.dropLast(1)
    private fun mark(c: Context) = File(c.applicationContext.filesDir, "street_mapillary")
    fun extra(c: Context) = mark(c).exists()
    fun extra(c: Context, on: Boolean) { runCatching { if (on) mark(c).writeText("1") else mark(c).delete() }; seen = get(c) }
    /** Bumped when it changes here, so that what shows it draws again. */
    private var seen by mutableStateOf("")
    private fun file(c: Context) = File(c.applicationContext.filesDir, "street_view.txt")

    fun get(c: Context): String = runCatching { file(c).readText().trim() }.getOrNull()?.takeIf { it in ids(c) }
        ?: c.getSharedPreferences("map3d", Context.MODE_PRIVATE).getString("street_view", null)?.takeIf { it in ids(c) } ?: "google"
    fun set(c: Context, id: String) { if (id !in all) return
        runCatching { val f = file(c); val t = File(f.path + ".new"); t.writeText(id); if (!t.renameTo(f)) f.writeText(id) }; seen = id }

    /** The source for something on the screen: what was last read; [look] reads it again. */
    fun shown(c: Context): String = seen.ifEmpty { get(c) }
    fun look(c: Context) { val now = get(c); if (now != seen) seen = now }

    fun name(id: String) = when (id) { "game" -> tr("Game", "Oyun"); "mapillary" -> "Mapillary"; else -> "Google Street View" }
    fun glyph(id: String) = if (id == "mapillary") "road" else id

    /** The switch in the map's settings. */
    @Composable
    fun ExtraRow(c: Context) { var on by androidx.compose.runtime.remember { mutableStateOf(extra(c)) }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Mapillary in street view", "Sokak görünümünde Mapillary"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            com.umutk.pulse.PSwitch(on, { on = it; extra(c, it) })
        }
    }

    /** The sources by name, beside the button of the little person; the one in use is ticked. */
    @Composable
    fun Menu(now: String, ink: Color, shape: Shape, pick: (String) -> Unit, close: () -> Unit) {
        val beside = object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val y = anchorBounds.top + (anchorBounds.height - popupContentSize.height) / 2
                return IntOffset((anchorBounds.left - popupContentSize.width).coerceAtLeast(0), y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)))
            }
        }
        Popup(beside, close, PopupProperties(focusable = true)) {
            Column(Modifier.padding(end = 8.dp).clip(shape).background(if (ink == Color.White) Color(0xFF0B0B0C) else Color.White).border(1.dp, ink.copy(alpha = .16f), shape).padding(4.dp).width(214.dp)) {
                ids(androidx.compose.ui.platform.LocalContext.current).forEach { id -> val on = id == now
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
