package com.umutk.pulse.extras.maps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import org.maplibre.android.maps.MapLibreMap

/** The map's settings row for the 3D buildings: the old houses with their stone fronts, or plain as they were. */
@Composable
internal fun HeritageRow(onChange: () -> Unit) {
    val c = LocalContext.current
    var on by remember { mutableStateOf(MapCustom3d.detailed(c)) }
    var ask by remember { mutableStateOf(false) }
    fun name(d: Boolean) = if (d) tr("Detailed", "Ayrıntılı") else tr("Plain", "Sade")
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { ask = true }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        MapGlyph("city", T.text, 20.dp)
        Text(tr("Historic buildings", "Tarihi binalar"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
        Text(name(on), color = T.sub, fontSize = 13.sp)
        Spacer(Modifier.width(6.dp))
        PIcon("chevron", T.sub, 18.dp, Modifier.graphicsLayer { rotationZ = -90f })
    }
    if (ask) {
        val w = LocalWindowLook.current
        WinAlert(onDismissRequest = { ask = false }, title = { Text(tr("Historic buildings", "Tarihi binalar"), color = w.text) }, text = {
            Column { listOf(true, false).forEach { d ->
                val act = { ask = false; if (d != on) { on = d; MapCustom3d.detailed(c, d); onChange() } }
                Row(Modifier.fillMaxWidth().clickable(onClick = act).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    PRadio(on == d, act)
                    Text(name(d), color = w.text, fontSize = 15.sp, modifier = Modifier.padding(start = 6.dp))
                }
            } }
        }, confirmButton = { PButton(tr("Close", "Kapat"), compact = true) { ask = false } })
    }
}

/** When the map rests close to the ground, asks once for what is known of the old buildings there; [onNew] when it has something to show. */
@Composable
internal fun HeritageAsk(map: MapLibreMap?, tick: Int, active: Boolean, onNew: () -> Unit) {
    val c = LocalContext.current.applicationContext; val now by rememberUpdatedState(onNew)
    LaunchedEffect(map, tick, active) {
        if (!active) return@LaunchedEffect
        delay(3000)
        val p = map?.cameraPosition ?: return@LaunchedEffect; val at = p.target ?: return@LaunchedEffect
        if (p.zoom >= 15.0 && MapHeritage.on && MapCustom3d.learn(c, at)) now()
    }
}
