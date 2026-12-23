package com.umutk.pulse.extras.maps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr

/** "How do you want to go?": the four ways, what a car keeps off, and the plan (start, stops, when to leave). A tap on a way draws the route. */
@Composable
internal fun RouteAsk(
    now: String, noTolls: Boolean, noFerries: Boolean, noMotorways: Boolean, planning: Boolean,
    close: () -> Unit, go: (String) -> Unit, tolls: (Boolean) -> Unit, ferries: (Boolean) -> Unit, motorways: (Boolean) -> Unit, plan: (Boolean) -> Unit,
) {
    val w = LocalWindowLook.current
    WinAlert(
        onDismissRequest = close,
        title = { Text(tr("How do you want to go?", "Nasıl gitmek istersin?"), color = w.text) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                listOf("car" to tr("Car", "Araba"), "transit" to tr("Transit", "Toplu taşıma"), "foot" to tr("Walk", "Yürüyüş"), "bike" to tr("Bike", "Bisiklet")).forEach { (id, n) ->
                    Row(Modifier.fillMaxWidth().clickable { go(id) }.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        MapGlyph(id, if (now == id) T.accent else w.text, 24.dp); Spacer(Modifier.width(16.dp))
                        Text(n, color = if (now == id) T.accent else w.text, fontSize = 16.sp)
                    }
                }
                @Composable fun Keep(name: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(name, color = w.sub, fontSize = 14.sp, modifier = Modifier.weight(1f)); PSwitch(on, set)
                }
                Keep(tr("Car: no toll roads", "Araba: paralı yol yok"), noTolls, tolls)
                Keep(tr("Car: no ferries", "Araba: feribot yok"), noFerries, ferries)
                Keep(tr("Car: no motorways", "Araba: otoyol yok"), noMotorways, motorways)
                Row(Modifier.fillMaxWidth().clickable { plan(!planning) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("stopwatch", w.sub, 20.dp); Spacer(Modifier.width(12.dp))
                    Text(tr("Start, stops and time", "Başlangıç, duraklar ve saat"), color = w.sub, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    PSwitch(planning, plan)
                }
            }
        },
        confirmButton = {},
    )
}
