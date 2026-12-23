package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.T

/** One thing in the map's menu: an icon with a word under it, tinted while it is on. */
internal class MenuTile(val name: String, val on: Boolean, val glyph: @Composable () -> Unit, val run: () -> Unit)

/** The map's menu as a small grid, so all of it is seen at once. */
@Composable
internal fun MenuTiles(ink: Color, shape: Shape, tiles: List<MenuTile>) = Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)) {
    tiles.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { t ->
                Column(Modifier.weight(1f).clip(shape).background(if (t.on) T.accent.copy(alpha = .18f) else Color.Transparent).clickable { t.run() }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    t.glyph()
                    Text(t.name, color = if (t.on) T.accent else ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
