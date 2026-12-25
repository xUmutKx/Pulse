package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T

/** The line that was tapped on the map: what it is, where it runs and its stations in order. */
@Composable
internal fun RailLineCard(line: IstRail.RLine, glass: Color, ink: Color, modifier: Modifier, me: Pair<Double, Double>? = null, station: (Tekulas.TStop) -> Unit, whole: () -> Unit, close: () -> Unit) {
    val colour = runCatching { Color(android.graphics.Color.parseColor(line.color)) }.getOrDefault(T.accent)
    val stops = line.dirs.maxByOrNull { it.path.size }?.stops.orEmpty()
    val title = IstRail.lineText(line.kind, line.ref)
    androidx.activity.compose.BackHandler { close() }
    Column(modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(T.radius.coerceAtMost(22.dp))).background(glass).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(14.dp).clip(CircleShape).background(colour))
            Text(title, color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (line.kind == "marmaray") MarmarayTimes.Button(androidx.compose.runtime.remember { me?.let { MarmarayTimes.nearest(it.first, it.second) } ?: 0 }, ink)
            Box(Modifier.size(36.dp).clickable { whole() }, contentAlignment = Alignment.Center) { PIcon("fullscreen", ink, 20.dp) }
            Box(Modifier.size(36.dp).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 18.dp) }
        }
        val ends = if (stops.size > 1) stops.first().name + " – " + stops.last().name else line.name
        if (ends.isNotBlank()) Text(ends, color = ink.copy(alpha = .65f), fontSize = 13.sp)
        LazyColumn(Modifier.heightIn(max = 260.dp)) {
            items(stops) { s ->
                Row(Modifier.fillMaxWidth().clickable { station(s) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(colour))
                    Text(s.name, color = ink, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
