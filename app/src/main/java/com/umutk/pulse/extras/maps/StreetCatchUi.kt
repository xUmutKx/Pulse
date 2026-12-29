package com.umutk.pulse.extras.maps

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Eye to eye with a creature: the ring that closes round it, the bead one throws with a finger, and what came of it. And the places that give beads, as a disc to spin. */
internal object StreetCatchUi {
    private val glass = Color(0xB3101418); private val gold = Color(0xFFFFC83D)
    /** The blue bead with its eye, as it hangs over doors. */
    private fun DrawScope.bead(c: Offset, r: Float, turn: Float = 0f) { drawCircle(Color(0x55000000), r * 1.02f, c + Offset(0f, r * .16f)); drawCircle(Brush.radialGradient(listOf(Color(0xFF5E93FF), Color(0xFF1F55C8), Color(0xFF0C2B78)), c - Offset(r * .35f, r * .4f), r * 1.7f), r, c)
        val e = c + Offset(sin(turn) * r * .34f, (1f - cos(turn)) * r * .30f); val k = .55f + .45f * abs(cos(turn)); drawCircle(Color(0xFFF4F7FA), r * .64f * k, e); drawCircle(Color(0xFF58B4EE), r * .42f * k, e); drawCircle(Color(0xFF101218), r * .20f * k, e); drawCircle(Color(0x8CFFFFFF), r * .16f, c - Offset(r * .42f, r * .50f)) }

    @Composable fun BoxScope.Catch(g: StreetPlay, m: SImp) { val set = g.set; var t by remember(m) { mutableFloatStateOf(0f) }; LaunchedEffect(m) { val a = withFrameNanos { it }; while (true) withFrameNanos { t = (it - a) / 1e9f } }
        var hand by remember { mutableStateOf<Offset?>(null) }; val done = g.catchEnd
        androidx.activity.compose.BackHandler { g.leaveCatch() }
        Canvas(Modifier.fillMaxSize().pointerInput(m) { awaitEachGesture { val f = awaitFirstDown(); f.consume(); if (g.catchEnd != 0) return@awaitEachGesture; val home = Offset(size.width / 2f, size.height * .86f); if (StreetImps.toss != null || set.beads <= 0 || (f.position - home).getDistance() > size.height * .16f) return@awaitEachGesture
            val v = VelocityTracker(); v.addPosition(f.uptimeMillis, f.position); hand = f.position; while (true) { val e = awaitPointerEvent(); val q = e.changes.firstOrNull { it.id == f.id } ?: break; v.addPosition(q.uptimeMillis, q.position); q.consume(); if (!q.pressed) { val s = v.calculateVelocity(); val up = -s.y / size.height; if (up > .45f) g.ask { g.throwBead(s.x / size.height, up) }; break }; hand = q.position }; hand = null } }) {
            t; val a = g.catchAt; val flying = StreetImps.toss != null; val c = Offset(a[0] * size.width, a[1] * size.height); val r = a[2] * size.height
            if (done == 0 && m.show > .9f && a[2] > 0f) { drawCircle(Color(0xCCFFFFFF), r, c, style = Stroke(2.5.dp.toPx())); val k = g.catchRing; val hue = if (m.id % 3 == 0) Color(0xFF6BE07A) else if (m.id % 3 == 1) Color(0xFFFFC23D) else Color(0xFFFF5A4A); drawCircle(hue, r * k, c, style = Stroke(4.dp.toPx())) }
            if (done == 0 && !flying && set.beads > 0) { val home = Offset(size.width / 2, size.height * .86f + sin(t * 2.2f) * 3.dp.toPx()); bead(hand ?: home, 40.dp.toPx(), if (hand != null) t * 9f else sin(t * .9f) * .5f) }
            // stars fly up when it is caught
            if (done == 1) { val u = (t - g.catchDoneAt.let { if (it < 0f) { g.catchDoneAt = t; t } else it }).coerceIn(0f, 2f); for (i in 0 until 16) { val an = i * .3927f; val d = size.minDimension * .42f * (1f - 1f / (1f + u * 4f)); val q = Offset(size.width / 2 + cos(an) * d, size.height * .46f + sin(an) * d + u * u * 60.dp.toPx()); drawCircle((if (i % 3 == 0) Color.White else gold).copy(alpha = (1f - u / 2f).coerceIn(0f, 1f)), (if (i % 2 == 0) 6 else 3.5f.toInt()).dp.toPx(), q) } } }
        Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 16.dp, start = 74.dp, end = 74.dp).clip(RoundedCornerShape(20.dp)).background(glass).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(StreetImps.name(m.id), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); repeat(m.id % 3 + 1) { PIcon("star", gold, 14.dp) } }
        Box(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp).size(48.dp).clip(CircleShape).background(glass).clickable { g.leaveCatch() }, contentAlignment = Alignment.Center) { PIcon("back", Color.White, 23.dp) }
        g.catchSaid.takeIf { it.isNotEmpty() && done == 0 }?.let { Text(it, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color(0xCC000000), Offset(0f, 3f), 10f)), modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 82.dp)) }
        if (done == 0) { Row(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(20.dp).clip(RoundedCornerShape(22.dp)).background(glass).padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { g.tick; Canvas(Modifier.size(22.dp)) { bead(center, size.minDimension / 2) }; Text("${set.beads}", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            if (set.sweets > 0 || g.catchSweet) Row(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp).clip(RoundedCornerShape(22.dp)).background(if (g.catchSweet) gold else glass).clickable { g.ask { g.giveSweet() } }.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { val ink = if (g.catchSweet) Color(0xFF15181B) else Color.White; PIcon("heart", ink, 21.dp); Text("${set.sweets}", color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold) } }
        else Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(26.dp).widthIn(max = 330.dp).clip(RoundedCornerShape(28.dp)).background(glass).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) { Text(if (done == 1) tr("Caught!", "Yakaladın!") else tr("It got away", "Kaçtı"), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (done == 1) Text("+₺${g.catchPay}", color = gold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { if (done == 1) Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0x29FFFFFF)).clickable { g.leaveCatch(); g.playing = "imp" + m.id }, contentAlignment = Alignment.Center) { PIcon("games", Color.White, 25.dp) }; Box(Modifier.size(54.dp).clip(CircleShape).background(Color.White).clickable { g.leaveCatch() }, contentAlignment = Alignment.Center) { PIcon("check", Color(0xFF15181B), 26.dp) } } } }

    /** A place that gives beads: its name and a disc; a push sideways sets it going and what it gives comes out. */
    @Composable fun BoxScope.Spin(g: StreetPlay, p: SPost, close: () -> Unit) { val turn = remember(p) { Animatable(0f) }; val pop = remember(p) { Animatable(0f) }; val sc = rememberCoroutineScope(); var got by remember(p) { mutableStateOf<IntArray?>(null) }; androidx.activity.compose.BackHandler { close() }
        fun go(v: Float) { sc.launch { turn.animateDecay(if (abs(v) < 700f) (if (v < 0) -1500f else 1500f) else v.coerceIn(-5200f, 5200f), exponentialDecay(.7f)) }; if (got == null) { got = StreetCatch.take(g.set, p); if (got != null) { StreetSound.hit(4, 1f); sc.launch { pop.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) } } } }
        Box(Modifier.fillMaxSize().background(Color(0x80000000)).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { close() })
        Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) { Text(p.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Box(contentAlignment = Alignment.Center) { val full = got != null || StreetCatch.open(p)
                Canvas(Modifier.size(230.dp).pointerInput(p) { awaitEachGesture { val f = awaitFirstDown(); f.consume(); val v = VelocityTracker(); v.addPosition(f.uptimeMillis, f.position); while (true) { val e = awaitPointerEvent(); val q = e.changes.firstOrNull { it.id == f.id } ?: break; v.addPosition(q.uptimeMillis, q.position); val d = q.position.x - q.previousPosition.x; q.consume(); if (!q.pressed) { go(v.calculateVelocity().x); break }; sc.launch { turn.snapTo(turn.value + d) } } } }) {
                    val a = Math.toRadians(turn.value * .9 % 360).toFloat(); val k = abs(cos(a)).coerceAtLeast(.04f); val c = if (full) Color(0xFF39A8FF) else Color(0xFF8A7BB8); val r = size.minDimension / 2 - 8.dp.toPx(); fun oval(q: Float, col: Color, w: Float = 0f) { val s = androidx.compose.ui.geometry.Size(q * 2 * k, q * 2); val o = Offset(center.x - q * k, center.y - q); if (w > 0f) drawOval(col, o, s, style = Stroke(w)) else drawOval(col, o, s) }
                    oval(r, c.copy(alpha = .22f)); oval(r, c, 9.dp.toPx()); oval(r * .70f, Color(0xFF1F55C8)); oval(r * .46f, Color(0xFFF4F7FA)); oval(r * .30f, Color(0xFF58B4EE)); oval(r * .14f, Color(0xFF101218)) }
                got?.let { w -> val u = pop.value; val l = List(w[0]) { 0 } + List(w[1]) { 1 } + 2; l.forEachIndexed { i, kind -> val an = -1.57f + (i - (l.size - 1) / 2f) * (4.2f / l.size.coerceAtLeast(4)); Box(Modifier.offset((cos(an) * 152 * u).dp, (sin(an) * 152 * u).dp).size(46.dp).clip(CircleShape).background(glass.copy(alpha = u * .8f)), contentAlignment = Alignment.Center) { if (kind == 0) Canvas(Modifier.size(28.dp)) { bead(center, size.minDimension / 2 * u.coerceAtLeast(.01f)) } else if (kind == 1) PIcon("heart", gold, 24.dp) else Text("₺${w[2]}", color = gold, fontSize = 14.sp, fontWeight = FontWeight.Bold) } } } }
            if (got == null && !StreetCatch.open(p)) Box(Modifier.size(190.dp, 6.dp).clip(CircleShape).background(Color(0x33FFFFFF))) { Box(Modifier.size((190 * StreetCatch.ready(p)).dp, 6.dp).clip(CircleShape).background(Color(0xFF8A7BB8))) } } }
}
