package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap

/**
 * Saving an area for offline use, in two steps: first the area is chosen (the map is moved to it; the bar shows how big it will be),
 * then it downloads with its progress, a pause and a cancel. Nothing downloads before Download is tapped.
 */
@Composable
fun OfflineBar(map: MapLibreMap?, idleTick: Int, maxZ: Int, glass: Color, ink: Color, saving: Float?, paused: Boolean,
               start: (LatLngBounds, Int) -> Unit, pause: () -> Unit, cancel: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(20.dp)).background(glass).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (saving == null) {
            // choosing: what is on the screen now, with its size
            val est = remember(idleTick, map) {
                val b = map?.projection?.visibleRegion?.latLngBounds ?: return@remember null
                val z = MapOffline.fitZoom(b, 0, maxZ); val n = MapOffline.tiles(b, 0, z)
                Triple(b, z, n)
            }
            Text(tr("Save an area offline", "Bir alanı çevrimdışı kaydet"), color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(tr("Move and zoom the map until the area you want fills the screen.", "Haritayı kaydırıp yakınlaştır; istediğin alan ekranı doldursun."), color = ink.copy(alpha = .7f), fontSize = 13.sp)
            if (est != null) {
                // about 25 KB a tile, a fair middle for both street maps and photo maps
                val mb = est.third * 25.0 / 1024
                Text(tr("About ", "Yaklaşık ") + (if (mb < 1) "1" else "%.0f".format(mb)) + " MB · " + tr("down to zoom ${est.second}", "yakınlaştırma ${est.second}'e kadar"),
                    color = T.accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PButton(tr("Cancel", "Vazgeç"), Modifier.weight(1f), icon = null) { cancel() }
                PButton(tr("Download", "İndir"), Modifier.weight(1f), icon = null) { est?.let { start(it.first, it.second) } }
            }
        } else {
            // downloading: the progress, a pause (or go on) and a cancel that takes the half-saved area away
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (paused) tr("Paused", "Duraklatıldı") else tr("Saving the area…", "Alan kaydediliyor…"), color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("${(saving * 100).toInt()}%", color = T.accent, fontSize = 13.sp)
                }
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(21.dp)).clickable { pause() }, contentAlignment = Alignment.Center) { PIcon(if (paused) "play" else "pause", ink, 22.dp) }
                Spacer(Modifier.size(4.dp))
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(21.dp)).clickable { cancel() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 20.dp) }
            }
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = .15f))) {
                Box(Modifier.fillMaxWidth(saving.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(T.accent))
            }
        }
    }
}
