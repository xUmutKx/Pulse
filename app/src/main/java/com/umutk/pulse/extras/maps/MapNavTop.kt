package com.umutk.pulse.extras.maps

import android.location.Location
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.T
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** The card at the top while navigating: the turn as the road really runs there, how far it is along the road, and what to do. */
object NavTop {
    /** Metres from here to step [i] along the line of the route, not through the houses. */
    fun left(r: Route, i: Int, me: Location): Double {
        val st = r.steps.getOrNull(i) ?: return 0.0; val c = r.coords; val straight = MapNav.meters(me.latitude, me.longitude, st.lat, st.lon)
        if (st.idx !in 1 until c.size) return straight
        val at = MapNav.onWay(me.latitude, me.longitude, c, max(0, (r.steps.getOrNull(i - 1)?.idx ?: 0) - 3)).coerceIn(0, c.size - 1)
        if (at >= st.idx) return straight
        var m = MapNav.meters(me.latitude, me.longitude, c[at + 1][1], c[at + 1][0])
        for (k in at + 1 until st.idx) m += MapNav.meters(c[k][1], c[k][0], c[k + 1][1], c[k + 1][0])
        return max(m, straight)
    }

    /** The line of the route round a turn, in metres, the way one comes from pointing up: the points, and which of them is the turn. Null when the line tells nothing. */
    fun shape(r: Route, i: Int): Pair<List<Offset>, Int>? {
        val st = r.steps.getOrNull(i) ?: return null; val c = r.coords; val t = st.idx; if (t !in 1 until c.size - 1) return null
        val la = c[t][1]; val lo = c[t][0]; val kx = 111_320.0 * cos(Math.toRadians(la)); val ky = 110_540.0
        fun p(k: Int) = doubleArrayOf((c[k][0] - lo) * kx, (c[k][1] - la) * ky)
        fun walk(step: Int, far: Double): List<DoubleArray> { val o = ArrayList<DoubleArray>(); var a = p(t); var gone = 0.0; var k = t + step
            while (k in c.indices && gone < far) { val b = p(k); val d = hypot(b[0] - a[0], b[1] - a[1]); if (d > .5) { val u = if (gone + d > far) (far - gone) / d else 1.0; val q = doubleArrayOf(a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u); o.add(q); gone += d; a = b }; k += step }
            return o }
        val round = st.type == "roundabout" || st.type == "rotary" || st.kind == 26
        val before = walk(-1, 34.0); val after = walk(1, if (round) 95.0 else 34.0); if (before.isEmpty() || after.isEmpty()) return null
        val near = before.first(); val far = before.last(); val from = if (hypot(near[0], near[1]) > 6) near else far
        val turn = atan2(-from[0], -from[1]); val co = cos(turn); val si = sin(turn)
        val all = before.reversed() + listOf(doubleArrayOf(0.0, 0.0)) + after
        return all.map { Offset((it[0] * co - it[1] * si).toFloat(), -(it[0] * si + it[1] * co).toFloat()) } to before.size
    }

    /** That line drawn as an arrow: the way there faint, the way out bright. */
    @Composable fun Mark(r: Route, i: Int, size: Dp, ink: Color = Color.White) {
        val st = r.steps.getOrNull(i) ?: return
        if (st.type == "arrive") { PIcon("location", ink, size * .8f); return }
        if (r.profile == "transit") { TripGlyph(r, st, ink, size * .8f); return }
        val s = remember(r, i) { shape(r, i) }
        if (s == null) { PIcon("back", ink, size * .8f, Modifier.rotate(MapNav.turnAngle(st))); return }
        Canvas(Modifier.size(size)) {
            val (l, at) = s; val w = this.size.width; val pad = w * .15f
            val x0 = l.minOf { it.x }; val x1 = l.maxOf { it.x }; val y0 = l.minOf { it.y }; val y1 = l.maxOf { it.y }
            val k = (w - pad * 2) / max(max(x1 - x0, y1 - y0), 24f); val ox = w / 2 - (x0 + x1) / 2 * k; val oy = w / 2 - (y0 + y1) / 2 * k
            val q = l.map { Offset(it.x * k + ox, it.y * k + oy) }; val pen = w * .135f
            fun line(a: Int, b: Int) = Path().apply { moveTo(q[a].x, q[a].y); for (n in a + 1..b) lineTo(q[n].x, q[n].y) }
            val head = w * .25f; val end = q.last()
            // which way the arrow points: from a place a little back on the line, so a short last bit does not turn it
            var b = q.size - 2; while (b > 0 && hypot((end.x - q[b].x).toDouble(), (end.y - q[b].y).toDouble()) < head) b--
            val a = atan2((end.y - q[b].y).toDouble(), (end.x - q[b].x).toDouble()); val ca = cos(a).toFloat(); val sa = sin(a).toFloat()
            drawPath(line(0, at), ink.copy(alpha = .42f), style = Stroke(pen, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(line(at, q.size - 1), ink, style = Stroke(pen, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(Path().apply { moveTo(end.x + ca * head * .62f, end.y + sa * head * .62f); lineTo(end.x - ca * head * .42f - sa * head * .72f, end.y - sa * head * .42f + ca * head * .72f); lineTo(end.x - ca * head * .42f + sa * head * .72f, end.y - sa * head * .42f - ca * head * .72f); close() }, ink)
        }
    }

    /** "Turn left" on its own, for a turn whose way is known. */
    private fun word(st: RouteStep): String? = when (st.modifier) {
        "left" -> tr("Turn left", "Sola dön"); "right" -> tr("Turn right", "Sağa dön"); "sharp left" -> tr("Sharp left", "Keskin sola dön"); "sharp right" -> tr("Sharp right", "Keskin sağa dön")
        "slight left" -> tr("Keep left", "Soldan devam et"); "slight right" -> tr("Keep right", "Sağdan devam et"); "straight" -> tr("Straight on", "Düz git"); "uturn" -> tr("Turn round", "Geri dön"); else -> null }

    @Composable fun Card(r: Route?, stepIdx: Int, me: Location?, amoled: Boolean, shape: Shape, lanes: Int, setStep: (Int) -> Unit) {
        val black = amoled || T.dark; val small = MapDock.wide
        // in the train or on the bus there is one thing to know: where to get off
        val on = RideNow.riding(r, stepIdx, me); val leg = r?.legs?.getOrNull(on)
        if (r != null && leg != null) { val c = androidx.compose.ui.platform.LocalContext.current; val fare = remember(r, on, Fares.city(c), Fares.who(c)) { rideFare(c, r, leg) }
            Row(Modifier.fillMaxWidth().clip(shape).background(if (black) Color.Black else Color(0xFF0B5D3B)).then(if (black) Modifier.border(1.dp, Color(0x33FFFFFF), shape) else Modifier).padding(horizontal = 14.dp, vertical = if (small) 8.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { MapGlyph(glyphOf(leg.mode), Color.White, if (small) 26.dp else 34.dp) }
                Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(RideNow.out(leg), color = Color.White, fontSize = if (small) 17.sp else 21.sp, lineHeight = if (small) 20.sp else 25.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val more = RideNow.line(leg, me); if (more.isNotEmpty()) Text(more, color = Color.White.copy(alpha = .85f), fontSize = 14.sp, maxLines = 1)
                    Text(listOfNotNull(rideName(leg), fare).joinToString(" · "), color = Color.White.copy(alpha = .62f), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(19.dp)).clickable { RideNow.off(); setStep(minOf(RideNow.step(r, on, stepIdx) + 1, r.steps.size - 1)) }, contentAlignment = Alignment.Center) { PIcon("close", Color.White.copy(alpha = .8f), 15.dp) } }
            return }
        val st = r?.steps?.getOrNull(stepIdx)
        val d = if (r != null && st != null && me != null) left(r, stepIdx, me) else null
        Column(Modifier.fillMaxWidth().clip(shape).background(if (black) Color.Black else Color(0xFF0B5D3B)).then(if (black) Modifier.border(1.dp, Color(0x33FFFFFF), shape) else Modifier)) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = if (small) 7.dp else 12.dp, bottom = if (small) 6.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
                val mark = if (small) 42.dp else 64.dp; Box(Modifier.size(mark), contentAlignment = Alignment.Center) { if (r != null && st != null) Mark(r, stepIdx, mark) }
                Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    if (d != null) Text(MapNav.distText(d), color = Color.White, fontSize = if (small) 21.sp else 30.sp, lineHeight = if (small) 24.sp else 33.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    val w = if (st == null || st.type == "arrive" || st.type == "depart" || r.profile == "transit" || st.exit.isNotEmpty()) null else word(st)
                    val told = st?.text.orEmpty(); val twice = w == null || told.length <= w.length + 2
                    if (!twice) Text(w!!, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(told, color = if (twice) Color.White else Color.White.copy(alpha = .72f), fontSize = if (twice) 17.sp else 14.sp, fontWeight = if (twice) FontWeight.SemiBold else FontWeight.Normal, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                val last = (r?.steps?.size ?: 1) - 1
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(19.dp)).clickable { if (stepIdx > 0) setStep(stepIdx - 1) }, contentAlignment = Alignment.Center) { PIcon("back", Color.White.copy(alpha = if (stepIdx > 0) 1f else .3f), 18.dp, Modifier.rotate(90f)) }
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(19.dp)).clickable { if (stepIdx < last) setStep(stepIdx + 1) }, contentAlignment = Alignment.Center) { PIcon("back", Color.White.copy(alpha = if (stepIdx < last) 1f else .3f), 18.dp, Modifier.rotate(270f)) }
                }
            }
            // every lane of the road before the turn, the ones to be in bright
            key(lanes) { NavExtras.LanesRow(st, 38.dp, Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) }
            // the turn after this one, when it follows at once
            if (r != null && stepIdx + 1 < r.steps.size && r.profile != "transit") { val m = MapNav.stepMeters(r, stepIdx)
                if (m in 1.0..220.0) Row(Modifier.fillMaxWidth().background(Color(0x1FFFFFFF)).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Mark(r, stepIdx + 1, 26.dp)
                    Text(MapNav.distText(m) + "  ·  " + r.steps[stepIdx + 1].text, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp)) } }
            // how much of the way to the turn is behind
            if (r != null && d != null && stepIdx > 0) { val whole = MapNav.stepMeters(r, stepIdx - 1); if (whole > 30) Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0x22FFFFFF))) { Box(Modifier.fillMaxWidth((1 - d / whole).coerceIn(0.0, 1.0).toFloat()).height(3.dp).background(Color(0xFF4C8DF6))) } }
        }
    }
}

/** "Marmaray → Gebze": the line one sits in and where it goes. */
private fun rideName(l: Leg): String { val n = if (l.mode == "marmaray" || l.line.contains("Marmaray", true)) "Marmaray" else l.line.ifBlank { MapProviders.kindName(l.mode) }; return n + (if (l.headsign.isNotBlank()) " → " + l.headsign else "") }
