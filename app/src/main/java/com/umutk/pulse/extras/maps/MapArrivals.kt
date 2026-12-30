package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * The buses coming to a stop, live: in Tekirdağ every line kept on the phone that stops here, in Istanbul the starred İETT lines.
 * A bus counts when it is on the line before this stop; its minutes come from the road left to drive (about 18 km/h with the stops).
 */
object StopArrivals {
    class Coming(val line: String, val toward: String, val minutes: Int, val stops: Int)

    internal fun minutesFor(d: Tekulas.TDir, k: Int, vs: List<Tekulas.Vehicle>): List<Pair<Int, Int>> = vs.mapNotNull { v ->
        // minutes only from a bus that is live and drives: an old place, or one standing at its terminus, tells nothing about when it comes
        if (LiveAge.of(v, System.currentTimeMillis()) != LiveAge.Is.LIVE) return@mapNotNull null
        // the stop the bus has passed last: the nearest stop on this direction, within 300 m of the bus
        val near = d.stops.indices.minByOrNull { Tekulas.m(v.lat, v.lon, d.stops[it].lat, d.stops[it].lon) } ?: return@mapNotNull null
        if (Tekulas.m(v.lat, v.lon, d.stops[near].lat, d.stops[near].lon) > 300 || near >= k) return@mapNotNull null
        val s = d.metres(near, k) / 5.0 + (k - near) * 12.0
        (s / 60).toInt() to (k - near)
    }

    private fun stopIndex(d: Tekulas.TDir, lat: Double, lon: Double) =
        d.stops.indices.filter { Tekulas.m(lat, lon, d.stops[it].lat, d.stops[it].lon) < 90 }.minByOrNull { Tekulas.m(lat, lon, d.stops[it].lat, d.stops[it].lon) }

    suspend fun at(c: Context, lat: Double, lon: Double): List<Coming> = withContext(Dispatchers.IO) {
        val out = ArrayList<Coming>()
        if (Iett.inArea(lat, lon)) {
            Iett.init(c)
            for (f in TransitFavs.all(c).filter { it.src == "i" }.take(8)) runCatching {
                val l = Iett.ILine(f.key, f.name); val r = Iett.route(l) ?: return@runCatching
                val ks = listOf(r.go, r.back).map { stopIndex(it, lat, lon) }
                if (ks.all { it == null }) return@runCatching
                val vs = Iett.live(l)
                for ((d, kk) in listOf(r.go, r.back).zip(ks)) { val k = kk ?: continue
                    minutesFor(d, k, vs).forEach { (m, n) -> out += Coming(f.short.ifBlank { f.key }, d.label, m, n) } }
            }
        } else if (Tekulas.inArea(lat, lon)) {
            Tekulas.init(c)
            for ((l, _) in Tekulas.linesAt(lat, lon, 90.0).take(10)) runCatching {
                val r = Tekulas.route(l, offline = true) ?: return@runCatching
                val code = Tekulas.detail(l)?.code ?: return@runCatching
                val vs = Tekulas.live(code)
                for (d in listOf(r.go, r.back)) { val k = stopIndex(d, lat, lon) ?: continue
                    minutesFor(d, k, vs).forEach { (m, n) -> out += Coming(l.short, d.label, m, n) } }
            }
        }
        out.sortedBy { it.minutes }.take(10)
    }

    fun covers(lat: Double, lon: Double) = Iett.inArea(lat, lon) || Tekulas.inArea(lat, lon)

    /** the place card's list, read again every 30 seconds while it is open */
    @Composable
    fun Card(p: Place, ink: Color) {
        if (!covers(p.lat, p.lon)) return
        val ctx = LocalContext.current
        var l by remember(p) { mutableStateOf<List<Coming>?>(null) }
        LaunchedEffect(p) { while (true) { MapSeen.wait(); l = runCatching { at(ctx, p.lat, p.lon) }.getOrNull(); delay(30_000) } }
        val v = l ?: return
        if (v.isEmpty()) return
        // shut: one line with the next one; a tap shows them all
        var all by remember(p) { mutableStateOf(false) }
        fun due(x: Coming) = if (x.minutes <= 0) tr("arriving", "geliyor") else tr("${x.minutes} min", "${x.minutes} dk")
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().clickable { all = !all }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Coming", "Yaklaşanlar"), color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(if (all) "" else v.first().line + " · " + due(v.first()), color = ink.copy(alpha = .75f), fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
                com.umutk.pulse.PIcon(if (all) "up" else "down", ink.copy(alpha = .7f), 16.dp)
            }
            if (all) v.forEach { x ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(x.line, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(end = 8.dp))
                    Text(x.toward, color = ink.copy(alpha = .8f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(if (x.minutes <= 0) tr("arriving", "geliyor") else tr("${x.minutes} min · ${x.stops} stops", "${x.minutes} dk · ${x.stops} durak"), color = ink, fontSize = 13.sp)
                }
            }
        }
    }
}
