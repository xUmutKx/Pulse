package com.umutk.pulse.extras.maps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.tr
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** What the screen shows of the dares, the points and the patrol: the level, the clock of a race, what was won, today's goals. */
internal object StreetThrillUi {
    private val glass = Color(0xD9101214); private val dim = Color(0xB3FFFFFF); private val gold = Color(0xFFFFC83D)
    /** Bronze, silver and gold, dark and light. */
    private val METAL = listOf(Color(0xFF3A3F46) to Color(0xFF5A606A), Color(0xFF9A5A2C) to Color(0xFFE6A46C), Color(0xFF8A929C) to Color(0xFFE9EEF3), Color(0xFFC98A12) to Color(0xFFFFE07A))
    /** The colour each kind of dare has in the street and on the map. */
    fun colour(kind: Int): Color { val c = StreetThrillArt.COLOURS[kind % StreetThrillArt.COLOURS.size]; return Color(0xFF000000 or (c.toLong() and 0xFFFFFF)) }
    @Composable fun Ic(name: String, tint: Color, size: Dp) = if (name == "bolt" || name == "star") PIcon(name, tint, size) else MapGlyph(name, tint, size)

    private fun DrawScope.star(c: Offset, r: Float, col: Color, part: Float = 1f) { val p = Path(); for (i in 0..9) { val a = Math.toRadians(-90.0 + i * 36); val q = if (i % 2 == 0) r else r * .44f; val x = c.x + (cos(a) * q).toFloat(); val y = c.y + (sin(a) * q).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close(); drawPath(p, col.copy(alpha = col.alpha * part)) }
    /** A medal on its ribbon; nothing won yet is an empty ring. */
    @Composable fun Medal(n: Int, size: Dp) = Canvas(Modifier.size(size)) { val w = this.size.width; val c = Offset(w / 2, w * .60f); val r = w * .33f; val (lo, hi) = METAL[n.coerceIn(0, 3)]
        if (n == 0) { drawCircle(Color(0x59FFFFFF), r, c, style = Stroke(w * .05f)); return@Canvas }
        for (e in floatArrayOf(-1f, 1f)) { val p = Path(); p.moveTo(c.x + e * w * .02f, c.y - r * .5f); p.lineTo(c.x + e * w * .30f, 0f); p.lineTo(c.x + e * w * .10f, 0f); p.lineTo(c.x - e * w * .08f, c.y - r * .7f); p.close(); drawPath(p, if (e < 0) Color(0xFFD23B3B) else Color(0xFFF05A4E)) }
        drawCircle(lo, r * 1.08f, c); drawCircle(Brush.linearGradient(listOf(hi, lo), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)), r * .98f, c); drawCircle(hi.copy(alpha = .8f), r * .74f, c, style = Stroke(w * .025f)); star(c, r * .52f, hi) }

    // ---------------------------------------------------------------- always there
    /** The level in its ring, and what is in the purse. */
    @Composable fun Purse(g: StreetPlay) { val t = g.set.thrill; if (!t.on) return; val part by animateFloatAsState(t.part.coerceIn(0f, 1f), tween(700), label = "level")
        Row(Modifier.clip(CircleShape).background(glass).padding(start = 3.dp, top = 3.dp, bottom = 3.dp, end = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) { Canvas(Modifier.size(30.dp)) { val b = 3.dp.toPx(); val s = Size(size.width - b, size.height - b); drawArc(Color(0x33FFFFFF), 0f, 360f, false, Offset(b / 2, b / 2), s, style = Stroke(b)); drawArc(gold, -90f, 360f * part, false, Offset(b / 2, b / 2), s, style = Stroke(b, cap = StrokeCap.Round)) }; Text("${t.level}", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold) }
            Text("₺%,d".format(g.set.errands.money), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) } }

    /** Held down, the car pulls harder for as long as there is something in the bottle; the ring tells how much. */
    @Composable fun Boost(g: StreetPlay) { val t = g.set.thrill; if (!t.on) return; var down by remember { mutableStateOf(false) }; DisposableEffect(Unit) { onDispose { t.push = false } }; val blue = Color(0xFF45C8FF)
        Box(Modifier.size(58.dp).graphicsLayer { val s = if (down) .92f else 1f; scaleX = s; scaleY = s }.clip(CircleShape).background(if (down && t.fuel > .01f) Color(0xE6124A66) else glass).pointerInput(g) { awaitEachGesture { awaitFirstDown().consume(); down = true; t.push = true; do { val e = awaitPointerEvent(); e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed }); t.push = false; down = false } }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(58.dp)) { val b = 3.5.dp.toPx(); val i = b * .5f + 2.dp.toPx(); val s = Size(size.width - i * 2, size.height - i * 2); drawArc(Color(0x26FFFFFF), 0f, 360f, false, Offset(i, i), s, style = Stroke(b)); drawArc(blue, -90f, 360f * t.fuel, false, Offset(i, i), s, style = Stroke(b, cap = StrokeCap.Round)) }
            PIcon("bolt", if (t.fuel > .02f) blue else dim, 25.dp) } }

    // ---------------------------------------------------------------- over the street
    private val shade = TextStyle(shadow = Shadow(Color(0xB3000000), Offset(0f, 2f), 7f))
    /** Whether the top of the screen is taken, so that the street's name makes room. */
    fun busy(g: StreetPlay) = g.set.thrill.let { it.board != null || it.stars > 0 }

    @Composable fun BoxScope.Over(g: StreetPlay) { val t = g.set.thrill; if (!t.on) return
        Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp, start = 122.dp, end = 70.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            t.board?.let { b -> Row(Modifier.clip(RoundedCornerShape(20.dp)).background(glass).padding(start = 12.dp, top = 5.dp, bottom = 5.dp, end = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Ic(StreetThrill.icon(b.kind), colour(b.kind), 19.dp); Text(b.clock, color = if (b.urgent) Color(0xFFFF6B5E) else Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    if (b.part.isNotEmpty()) Text(b.part, color = dim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false); Medal(b.aim, 22.dp)
                    Box(Modifier.size(32.dp).clip(CircleShape).clickable { g.ask { t.quit() } }, contentAlignment = Alignment.Center) { PIcon("close", dim, 15.dp) } } }
            if (t.stars > 0) Patrol(t) }
        // three, two, one
        t.board?.count?.takeIf { it > 0 }?.let { n -> key(n) { val a = remember { Animatable(1.7f) }; LaunchedEffect(Unit) { a.animateTo(1f, spring(.55f, 420f)) }; Text("$n", color = Color.White, fontSize = 92.sp, fontWeight = FontWeight.Black, style = shade, modifier = Modifier.align(Alignment.Center).graphicsLayer { scaleX = a.value; scaleY = a.value; alpha = (1.9f - a.value).coerceIn(0f, 1f) }) } }
        // the points of one go
        Column(Modifier.align(Alignment.CenterEnd).padding(end = 96.dp, bottom = 150.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (t.chain > 0) { Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(7.dp)) { if (t.times > 1) Text("x${t.times}", color = gold, fontSize = 26.sp, fontWeight = FontWeight.Black, style = shade); Text("%,d".format(t.chain), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, style = shade) }
                Box(Modifier.size(92.dp, 4.dp).clip(CircleShape).background(Color(0x4D000000)), contentAlignment = Alignment.CenterEnd) { Box(Modifier.fillMaxWidth(t.hold.coerceIn(0f, 1f)).height(4.dp).clip(CircleShape).background(gold)) } }
            for (p in t.pops) key(p.at, p.text) { val a = remember { Animatable(0f) }; LaunchedEffect(Unit) { a.animateTo(1f, tween(170)); kotlinx.coroutines.delay(1500); a.animateTo(0f, tween(600)) }
                Text(p.text + (if (p.points > 0) "   +${p.points}" else ""), color = if (p.bad) Color(0xFFFF8A80) else Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, style = shade, maxLines = 1, modifier = Modifier.graphicsLayer { alpha = a.value; translationX = (1f - a.value) * 40f }) } }
        // what one stands at, and what came of it
        var last by remember { mutableStateOf<SDare?>(null) }; t.offer?.let { last = it }
        AnimatedVisibility(t.offer != null && t.prize == null, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 22.dp, start = 12.dp, end = 92.dp), enter = slideInVertically { it / 2 } + fadeIn(), exit = slideOutVertically { it / 2 } + fadeOut()) { last?.let { Offer(g, it) } }
        var won by remember { mutableStateOf<SPrize?>(null) }; t.prize?.let { won = it }
        AnimatedVisibility(t.prize != null, Modifier.align(Alignment.Center), enter = scaleIn(spring(.62f, 340f), .7f) + fadeIn(), exit = scaleOut(targetScale = .85f) + fadeOut()) { won?.let { Prize(g, it) } } }

    /** How much they want the player: the stars blink while nobody sees them, and a bar fills when one of them stands close. */
    @Composable private fun Patrol(t: StreetThrill) { val run = androidx.compose.animation.core.rememberInfiniteTransition(label = "patrol"); val k = run.animateFloat0()
        Column(Modifier.clip(RoundedCornerShape(16.dp)).background(glass).padding(horizontal = 11.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Canvas(Modifier.size(104.dp, 17.dp)) { val s = size.width / 5; for (i in 0..4) star(Offset(s * (i + .5f), size.height * .53f), size.height * .52f, if (i < t.stars) (if (t.lost) gold.copy(alpha = if (k() > .5f) 1f else .28f) else if ((k() > .5f) == (i % 2 == 0)) Color(0xFFFF5247) else Color(0xFF4C8DFF)) else Color(0x33FFFFFF)) }
            if (t.nearly > .02f) Box(Modifier.size(104.dp, 4.dp).clip(CircleShape).background(Color(0x33FFFFFF))) { Box(Modifier.fillMaxWidth(t.nearly).height(4.dp).background(Color(0xFFFF5247))) } } }
    @Composable private fun androidx.compose.animation.core.InfiniteTransition.animateFloat0(): () -> Float { val v = animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(620, easing = androidx.compose.animation.core.LinearEasing)), label = "blink"); return { v.value } }

    @Composable private fun Offer(g: StreetPlay, d: SDare) { val t = g.set.thrill; val best = t.best(d); val c = colour(d.kind); val aims = t.asks
        Row(Modifier.clip(RoundedCornerShape(24.dp)).background(glass).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(Brush.verticalGradient(listOf(c, androidx.compose.ui.graphics.lerp(c, Color.Black, .35f)))), contentAlignment = Alignment.Center) { Ic(StreetThrill.icon(d.kind), Color.White, 27.dp) }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { Text(StreetThrill.name(d.kind), color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1); if (best > 0) Medal(best, 19.dp) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { aims.forEachIndexed { i, a -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) { Box(Modifier.size(9.dp).clip(CircleShape).background(METAL[3 - i].second)); Text(StreetThrill.aim(d.kind, a), color = dim, fontSize = 11.5.sp, maxLines = 1) } } } }
            Box(Modifier.size(50.dp).clip(CircleShape).background(Color.White).clickable { g.ask { t.begin(g, d) } }, contentAlignment = Alignment.Center) { PIcon("play", Color(0xFF15181B), 26.dp) } } }

    @Composable private fun Prize(g: StreetPlay, p: SPrize) { val t = g.set.thrill; val win = p.medal > 0
        Column(Modifier.widthIn(min = 210.dp).clip(RoundedCornerShape(30.dp)).background(Color(0xF2101214)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (win) Medal(p.medal, 92.dp) else Box(Modifier.size(64.dp).clip(CircleShape).background(Color(0x1FFFFFFF)), contentAlignment = Alignment.Center) { Ic(StreetThrill.icon(p.kind), dim, 34.dp) }
            Text(StreetThrill.name(p.kind), color = dim, fontSize = 13.sp); Text(p.line, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) { PIcon("star", gold, 17.dp); Text("+${p.xp}", color = gold, fontSize = 15.sp, fontWeight = FontWeight.Bold) }; if (p.money > 0) Text("+₺${p.money}", color = Color(0xFF7BE08A), fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) { Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0x26FFFFFF)).clickable { t.prize = null }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 22.dp) }; Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White).clickable { t.prize = null; g.ask { t.begin(g, p.again) } }, contentAlignment = Alignment.Center) { PIcon("refresh", Color(0xFF15181B), 24.dp) } } } }

    // ---------------------------------------------------------------- on the telephone
    @Composable fun Goals(g: StreetPlay) { val t = g.set.thrill; val card = Color(0xFF1C1F24)
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFFE0951E), Color(0xFFB4481E)))).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(t.rank, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("%,d".format(t.xp), color = Color(0xD9FFFFFF), fontSize = 12.sp) }; Text("${t.level}", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black) }
                Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(Color(0x40000000))) { Box(Modifier.fillMaxWidth(t.part.coerceIn(0f, 1f)).height(7.dp).clip(CircleShape).background(Color.White)) }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { for ((m, n) in listOf(3 to t.gilt, 2 to t.silver, 1 to t.bronze)) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) { Medal(m, 24.dp); Text("$n", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) } } }
            for (q in t.goals) { val done = q.have >= q.want; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(card).padding(horizontal = 11.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Ic(q.icon, if (done) Color(0xFF7BE08A) else gold, 23.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) { Row { Text(q.name, color = Color.White, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); Text("%,d / %,d".format(q.have, q.want), color = dim, fontSize = 11.sp, maxLines = 1) }
                        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0x26FFFFFF))) { Box(Modifier.fillMaxWidth(min(1f, q.have / q.want.toFloat())).height(5.dp).clip(CircleShape).background(if (done) Color(0xFF7BE08A) else gold)) } }
                    if (done) PIcon("check", Color(0xFF7BE08A), 18.dp) else Text("₺${q.pay}", color = Color(0xFF7BE08A), fontSize = 12.5.sp, fontWeight = FontWeight.Bold) } }
            for ((icon, name, on, flip) in listOf(Four("flag", tr("Dares and stars", "Meydan okumalar ve yıldızlar"), t.on) { t.show() }, Four("lights", tr("Patrol cars", "Devriye arabaları"), t.cops) { t.police() })) if (icon == "flag" || t.on) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(card).padding(horizontal = 11.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { MapGlyph(icon, Color.White, 21.dp); Text(name, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); PSwitch(on, { g.ask { flip() } }) } } }
    private data class Four(val icon: String, val name: String, val on: Boolean, val flip: () -> Unit)
}
