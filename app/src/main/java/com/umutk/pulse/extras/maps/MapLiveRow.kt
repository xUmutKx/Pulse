package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import kotlinx.coroutines.delay

/**
 * How live a line's buses are, in words: "live" only for those whose own report is fresh, the time the others were last seen, and under it why there is nothing newer.
 * [who]: the operator; [tick]: the seconds to the next ask, below 0 for none.
 */
@Composable
internal fun LiveRow(buses: List<Tekulas.Vehicle>, how: LiveFeed.State?, who: String, ink: Color, soft: Color, tick: Int = -1) {
    // the buses age while the row stands there
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1_000) } }
    LiveRowAt(buses, how, who, ink, soft, tick, now)
}

@Composable
internal fun LiveRowAt(buses: List<Tekulas.Vehicle>, how: LiveFeed.State?, who: String, ink: Color, soft: Color, tick: Int, now: Long) {
    val c = LiveAge.count(buses, now)
    val main = when {
        c.live > 0 -> listOfNotNull(tr("${c.live} live", "${c.live} araç canlı"), if (c.still > 0) tr("${c.still} standing", "${c.still} duruyor") else null, if (c.old > 0) tr("${c.old} not live", "${c.old} canlı değil") else null).joinToString("  ·  ")
        c.still > 0 -> listOfNotNull(tr("${c.still} standing in one place", "${c.still} araç yerinde duruyor"), if (c.old > 0) tr("${c.old} not live", "${c.old} canlı değil") else null).joinToString("  ·  ")
        // the operator keeps telling of buses it last heard of days ago: that is no bus on the line
        c.old > 0 && c.last > 0 && now - c.last > 12 * 3600_000L -> tr("$who shares no live bus of this line", "$who bu hattın canlı konumunu vermiyor")
        c.old > 0 && c.last > 0 -> tr("Not live  ·  last seen ", "Canlı değil  ·  son görülme ") + LiveAge.clock(c.last, now)
        c.old > 0 -> tr("Checking how new the place is", "Konum yeni mi, bakılıyor")
        how == null -> "…"
        how.why == LiveFeed.Why.FINE -> tr("No bus on the line now", "Şu an hatta araç yok")
        else -> tr("No bus places came", "Araç konumu gelmedi")
    }
    val again = how?.again?.takeIf { it > now }?.let { t -> val s = ((t - now + 999) / 1000).toInt(); if (s < 90) tr(", again in $s s", ", $s sn sonra yeniden") else tr(", again at ", ", yeniden ") + LiveAge.clock(t, now) }.orEmpty()
    val why = when (how?.why) {
        LiveFeed.Why.REFUSED -> (if (how.code == 429) tr("$who limits the asks", "$who istek sınırı koydu") else tr("$who refused the ask", "$who isteği geri çevirdi")) + again
        LiveFeed.Why.DOWN -> tr("$who does not answer", "$who yanıt vermiyor") + again
        LiveFeed.Why.ODD -> tr("$who sent an answer without places", "$who konumsuz bir yanıt verdi") + again
        LiveFeed.Why.OFFLINE -> tr("No connection", "Bağlantı yok")
        else -> if (c.live + c.still == 0 && c.old > 0 && c.last > 0) (if (now - c.last > 12 * 3600_000L) tr("last place ", "son konum ") + LiveAge.clock(c.last, now) else tr("$who sends nothing newer", "$who daha yenisini göndermiyor")) else null
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (c.live > 0) Color(0xFF1E8E52) else if (c.still > 0) Color(0xFFD9A21B) else soft))
            Text(main + if (tick >= 0 && why == null) "  ·  $tick s" else "", color = if (c.live > 0) soft else ink, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
        }
        if (why != null) Text(why, color = soft, fontSize = 12.sp, modifier = Modifier.padding(start = 16.dp, top = 2.dp))
    }
}
