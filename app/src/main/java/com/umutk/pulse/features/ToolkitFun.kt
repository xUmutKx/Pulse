package com.umutk.pulse.features

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.BarMeter
import com.umutk.pulse.FitText
import com.umutk.pulse.InfoRows
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSlider
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
private fun Note(s: String, color: Color = T.sub) = Text(s, Modifier.fillMaxWidth(), color = color, fontSize = 14.sp, textAlign = TextAlign.Center)

@Composable
private fun Big(s: String, size: Int = 40, color: Color = T.text) = FitText(s, color, size.sp, Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally), FontWeight.SemiBold)

/** A round icon button in the look's colours. */
@Composable
private fun RoundIcon(icon: String, size: Int = 48, on: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(if (on) Look.accent else T.line.copy(alpha = .45f)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        PIcon(icon, if (on) Color.White else T.text, (size * .5f).dp)
    }
}

/** Colours of the wheel's slices: the look's accent turned round the colour circle. */
private fun sliceColor(i: Int, n: Int): Color {
    val hsv = FloatArray(3); android.graphics.Color.colorToHSV(Look.accent.toArgb(), hsv)
    val h = (hsv[0] + 360f * i / n.coerceAtLeast(1)) % 360f
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(h, hsv[1].coerceIn(.45f, .8f), hsv[2].coerceIn(.65f, .9f))))
}

/** The wheel of names: names typed in, a wheel cut into one slice each that turns and stops under the pointer; the picked name can leave the wheel. Shared with the Quick Settings tile. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun WheelTool() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var all by remember { mutableStateOf(FunTools.wheelAll(ctx)) }
    var names by remember { mutableStateOf(FunTools.wheelNames(ctx)) }
    var elim by remember { mutableStateOf(FunTools.wheelElim(ctx)) }
    var typed by remember { mutableStateOf("") }
    var winner by remember { mutableStateOf(FunTools.wheelLast(ctx)) }
    var spinning by remember { mutableStateOf(false) }
    val turn = remember { Animatable(0f) }
    fun add() {
        val new = FunTools.splitNames(typed).filter { it !in all }
        if (new.isEmpty()) { typed = ""; return }
        all = all + new; names = names + new; typed = ""
        FunTools.setWheel(ctx, all, names)
    }
    fun remove(n: String) {
        all = all - n; names = names - n
        FunTools.setWheel(ctx, all, names)
    }
    PCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PField(typed, { v -> if (v.contains('\n')) { typed = v; add() } else typed = v }, tr("Name", "İsim"), Modifier.weight(1f), onDone = { add() })
            RoundIcon("add", 44, on = typed.isNotBlank()) { add() }
        }
        if (all.isNotEmpty()) FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            all.forEach { n ->
                val inWheel = n in names
                Row(Modifier.clip(RoundedCornerShape(T.radius)).background(if (inWheel) sliceColor(names.indexOf(n), names.size).copy(alpha = .25f) else T.line.copy(alpha = .25f))
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(n, color = if (inWheel) T.text else T.sub, fontSize = 13.sp, maxLines = 1)
                    Box(Modifier.padding(start = 4.dp).size(22.dp).clip(CircleShape).clickable { remove(n) }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 14.dp) }
                }
            }
        }
    }
    PCard {
        Box(Modifier.align(Alignment.CenterHorizontally).padding(4.dp).size(240.dp)
            .pointerInput(names, spinning) { detectTapGestures { if (!spinning && names.size >= 2) spinNow(ctx, scope, turn, names, { spinning = it }, { w, left -> winner = w; names = left; haptic.performHapticFeedback(HapticFeedbackType.LongPress) }) } },
            contentAlignment = Alignment.Center) {
            val ink = T.text
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f - 6.dp.toPx()
                val c = center
                if (names.isEmpty()) { drawCircle(T.line.copy(alpha = .4f), r, c, style = Stroke(3.dp.toPx())); return@Canvas }
                val sweep = 360f / names.size
                rotate(turn.value, c) {
                    names.forEachIndexed { i, n ->
                        drawArc(sliceColor(i, names.size), -90f + i * sweep, sweep, true, Offset(c.x - r, c.y - r), Size(r * 2, r * 2))
                        // the name along the middle of its slice
                        val mid = Math.toRadians((-90f + (i + .5f) * sweep).toDouble())
                        drawContext.canvas.nativeCanvas.apply {
                            save()
                            translate(c.x, c.y); rotate(Math.toDegrees(mid).toFloat())
                            val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.WHITE; textSize = (if (names.size > 10) 11 else 14).sp.toPx()
                                typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = android.graphics.Paint.Align.RIGHT
                            }
                            val label = if (n.length > 12) n.take(11) + "…" else n
                            drawText(label, r - 10.dp.toPx(), p.textSize / 3f, p)
                            restore()
                        }
                    }
                }
                drawCircle(Color.Black.copy(alpha = .25f), r, c, style = Stroke(2.dp.toPx()))
                drawCircle(Color.White, r * .12f, c)
                drawCircle(ink.copy(alpha = .3f), r * .12f, c, style = Stroke(1.5.dp.toPx()))
                // the pointer at the top
                val tip = Path().apply { moveTo(c.x - 12.dp.toPx(), 0f); lineTo(c.x + 12.dp.toPx(), 0f); lineTo(c.x, 22.dp.toPx()); close() }
                drawPath(tip, ink)
            }
        }
        if (winner != null && !spinning) Big(winner!!, 30, Look.accent) else Note(if (spinning) "…" else if (names.size < 2) tr("Two names or more", "En az iki isim") else "")
        PButton(tr("Spin", "Çevir"), Modifier.fillMaxWidth()) {
            if (!spinning && names.size >= 2) spinNow(ctx, scope, turn, names, { spinning = it }, { w, left -> winner = w; names = left; haptic.performHapticFeedback(HapticFeedbackType.LongPress) })
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Remove the picked name", "Çıkan ismi çıkar"), Modifier.weight(1f), color = T.text, fontSize = 14.sp)
            PSwitch(elim, { elim = it; FunTools.setWheelElim(ctx, it) })
        }
        if (names.size < all.size) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("All names back", "Tüm isimler geri"), Modifier.weight(1f)) { FunTools.refillWheel(ctx); names = all }
        }
    }
}

private fun spinNow(ctx: Context, scope: kotlinx.coroutines.CoroutineScope, turn: Animatable<Float, AnimationVector1D>, names: List<String>, busy: (Boolean) -> Unit, done: (String, List<String>) -> Unit) {
    val i = FunTools.wheelPickIndex(ctx); if (i < 0) return
    val sweep = 360f / names.size
    // the pointer is at the top: slice i is under it when the wheel has turned by -(i + .5) slices (plus a little play inside the slice)
    val inSlice = (Random.nextFloat() - .5f) * sweep * .7f
    val want = ((360f - (i + .5f) * sweep - inSlice) % 360f + 360f) % 360f
    val now = ((turn.value % 360f) + 360f) % 360f
    val target = turn.value + 360f * Random.nextInt(4, 7) + ((want - now + 360f) % 360f)
    scope.launch {
        busy(true)
        turn.animateTo(target, tween(3600, easing = LinearOutSlowInEasing))
        val w = FunTools.commitWheel(ctx, i)
        busy(false)
        if (w != null) done(w, FunTools.wheelNames(ctx))
    }
}

/** The Magic 8 ball: a black ball with a window; it shakes and an answer floats up in the triangle. */
@Composable
internal fun EightBallTool() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var answer by remember { mutableIntStateOf(FunTools.ballLast(ctx)) }
    var busy by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val show = remember { Animatable(if (answer >= 0) 1f else 0f) }
    fun ask() {
        if (busy) return
        scope.launch {
            busy = true
            show.animateTo(0f, tween(150))
            shake.animateTo(0f, keyframes { durationMillis = 700; -14f at 80; 14f at 180; -11f at 280; 10f at 380; -6f at 480; 4f at 580; 0f at 700 })
            answer = FunTools.shakeBall(ctx)
            show.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            busy = false
        }
    }
    // shaking the phone asks too
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(android.hardware.SensorManager::class.java)
        var last = 0L
        val l = object : android.hardware.SensorEventListener {
            override fun onSensorChanged(e: android.hardware.SensorEvent) {
                val g = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]) / 9.81f
                val now = System.currentTimeMillis()
                if (g > 2.3f && now - last > 1500) { last = now; ask() }
            }
            override fun onAccuracyChanged(s: android.hardware.Sensor?, a: Int) {}
        }
        sm?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(l, it, android.hardware.SensorManager.SENSOR_DELAY_UI) }
        onDispose { sm?.unregisterListener(l) }
    }
    PCard {
        Box(Modifier.align(Alignment.CenterHorizontally).padding(8.dp).size(230.dp).graphicsLayer { translationX = shake.value * density; rotationZ = shake.value * .6f }
            .clip(CircleShape).clickable { ask() }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0xFF4A4A4E), Color(0xFF111113), Color.Black), center = Offset(size.width * .35f, size.height * .3f), radius = size.width * .75f))
                drawCircle(Color(0xFF0B0B2A), size.minDimension * .3f)
                drawCircle(Color.White.copy(alpha = .12f), size.minDimension * .3f, style = Stroke(2.dp.toPx()))
                // the blue triangle of the answer
                val mood = if (answer >= 0) FunTools.ballMood(answer) else 1
                val tri = Path().apply {
                    val r = size.minDimension * .25f; val c = center
                    moveTo(c.x, c.y + r); lineTo(c.x - r * .92f, c.y - r * .55f); lineTo(c.x + r * .92f, c.y - r * .55f); close()
                }
                val col = when (mood) { 0 -> Color(0xFF2E5BFF); 1 -> Color(0xFF6B4BFF); else -> Color(0xFF3A3AA8) }
                drawPath(tri, col.copy(alpha = show.value))
            }
            if (answer >= 0) Text(FunTools.ballText(answer).orEmpty().uppercase(), Modifier.width(96.dp).padding(bottom = 18.dp).graphicsLayer { alpha = show.value; scaleX = .85f + .15f * show.value; scaleY = scaleX },
                color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 13.sp)
            else Text("8", color = Color.Black, fontSize = 54.sp, fontWeight = FontWeight.Black, modifier = Modifier.background(Color.White, CircleShape).padding(horizontal = 18.dp))
        }
        PButton(tr("Ask", "Sor"), Modifier.fillMaxWidth()) { ask() }
    }
}

/** One hand of rock paper scissors in a round frame; [shake] moves it up and down during the count, [hidden] shows a ready mark instead of the hand. */
@Composable
private fun RpsHand(pick: Int, shake: Float, hidden: Boolean, win: Boolean?, flip: Boolean = false) {
    val ring = when (win) { true -> Color(0xFF2EA043); false -> Color(0xFFE53935); else -> T.line }
    Box(Modifier.size(92.dp).graphicsLayer { translationY = shake; rotationZ = if (flip) 180f else 0f }.clip(CircleShape).background(T.line.copy(alpha = .3f))
        .border(3.dp, ring, CircleShape), contentAlignment = Alignment.Center) {
        when {
            hidden -> PIcon("check", Look.accent, 40.dp)
            pick >= 0 -> PIcon(FunTools.RPS_KEYS[pick], T.text, 52.dp)
            else -> PIcon("question", T.sub, 36.dp)
        }
    }
}

/** The three hands as buttons for one player; [flip] turns the row for the player across the table. */
@Composable
private fun RpsPicker(chosen: Int, enabled: Boolean, flip: Boolean = false, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().graphicsLayer { rotationZ = if (flip) 180f else 0f }, horizontalArrangement = Arrangement.SpaceEvenly) {
        FunTools.RPS_KEYS.forEachIndexed { i, k ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RoundIcon(k, 60, on = chosen == i) { if (enabled) onPick(i) }
                Text(FunTools.rpsName(i), color = T.sub, fontSize = 12.sp)
            }
        }
    }
}

/**
 * Rock paper scissors in two modes. Against the phone: you pick, both hands shake through "rock, paper, scissors, shoot" and open together, the round goes into the
 * row of the last rounds and the score. Two players on one phone: each picks on their own half (the top half is turned for the player across), the picks stay hidden
 * until both are in, then the same count and reveal.
 */
@Composable
internal fun RpsTool() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pvp by remember { mutableStateOf(false) }
    // the two hands of this round (in PvE the second is the phone's), and the count step: -1 idle, 0..3 the words, 4 open
    var a by remember { mutableIntStateOf(-1) }
    var b by remember { mutableIntStateOf(-1) }
    var step by remember { mutableIntStateOf(-1) }
    var score by remember { mutableStateOf(FunTools.rpsScore(ctx)) }
    var duel by remember { mutableStateOf(0 to 0) }
    val rounds = remember { mutableStateListOf<Triple<Int, Int, Int>>() }
    val shake = remember { Animatable(0f) }
    val busy = step in 0..3
    fun reveal() {
        scope.launch {
            step = 0
            for (k in 0..3) {
                step = k
                shake.animateTo(-26f, tween(120)); shake.animateTo(0f, tween(150))
            }
            if (!pvp) b = FunTools.throwRps(ctx)
            step = 4
            val r = FunTools.rpsResult(a, b)
            rounds.add(0, Triple(a, b, r)); if (rounds.size > 8) rounds.removeAt(rounds.lastIndex)
            if (pvp) { if (r > 0) duel = duel.first + 1 to duel.second else if (r < 0) duel = duel.first to duel.second + 1 }
            else { FunTools.addRpsScore(ctx, r); score = FunTools.rpsScore(ctx) }
        }
    }
    fun newRound() { a = -1; b = -1; step = -1 }
    val words = listOf(tr("Rock", "Taş"), tr("Paper", "Kâğıt"), tr("Scissors", "Makas"), tr("Shoot!", "Hadi!"))
    val r = if (step == 4 && a >= 0 && b >= 0) FunTools.rpsResult(a, b) else null
    val names = if (pvp) tr("Player 1", "Oyuncu 1") to tr("Player 2", "Oyuncu 2") else tr("You", "Sen") to tr("Phone", "Telefon")
    PCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1f)) { PChip(!pvp, tr("Vs phone", "Telefona karşı")) { if (!busy) { pvp = false; newRound(); rounds.clear() } } }
            Box(Modifier.weight(1f)) { PChip(pvp, tr("Two players", "İki oyuncu")) { if (!busy) { pvp = true; newRound(); rounds.clear() } } }
        }
        // player 2 sits across the table: their buttons are on top, turned to face them
        if (pvp) RpsPicker(b, !busy && step != 4 && b < 0, flip = true) { b = it; if (a >= 0) reveal() }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RpsHand(if (step == 4) a else -1, shake.value, hidden = step < 4 && a >= 0 && pvp, win = r?.let { if (it == 0) null else it > 0 })
                Text(names.first, color = T.sub, fontSize = 12.sp)
            }
            val sc = if (pvp) duel else score
            Text("${sc.first} : ${sc.second}", color = T.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { if (pvp) duel = 0 to 0 else { FunTools.resetRpsScore(ctx); score = 0 to 0 }; rounds.clear() })
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RpsHand(if (step == 4) b else -1, shake.value, hidden = step < 4 && b >= 0, win = r?.let { if (it == 0) null else it < 0 }, flip = pvp)
                Text(names.second, color = T.sub, fontSize = 12.sp)
            }
        }
        Note(when {
            busy -> words[step]
            r == 1 -> tr("${names.first} wins", "${names.first} kazandı")
            r == -1 -> tr("${names.second} wins", "${names.second} kazandı")
            r == 0 -> tr("Draw", "Berabere")
            else -> ""
        }, when (r) { 1 -> Color(0xFF2EA043); -1 -> Color(0xFFE53935); else -> T.text })
        // against the phone a new pick starts the next round at once; two players press Next round so neither sees the other pick early
        RpsPicker(a, !busy && (!pvp || (step != 4 && a < 0))) { if (step == 4) newRound(); a = it; if (!pvp || b >= 0) reveal() }
        if (step == 4 && pvp) PButton(tr("Next round", "Sonraki tur"), Modifier.fillMaxWidth()) { newRound() }
        // the last rounds, newest first: both hands and who took it
        if (rounds.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            rounds.forEach { (x, y, w) ->
                Column(Modifier.clip(RoundedCornerShape(T.radius)).background(when (w) { 1 -> Color(0x332EA043); -1 -> Color(0x33E53935); else -> T.line.copy(alpha = .25f) }).padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    PIcon(FunTools.RPS_KEYS[x], T.text, 16.dp)
                    PIcon(FunTools.RPS_KEYS[y], T.sub, 16.dp)
                }
            }
        }
    }
}

/** Glasses of water today: a glass that fills toward the day's goal, plus and minus; starts again at midnight. Shared with the tile. */
@Composable
internal fun WaterTool() {
    val ctx = LocalContext.current
    var n by remember { mutableIntStateOf(FunTools.water(ctx)) }
    var goal by remember { mutableIntStateOf(FunTools.waterGoal(ctx)) }
    var ml by remember { mutableIntStateOf(FunTools.glassMl(ctx)) }
    val fill by animateFloatAsState((n / goal.toFloat()).coerceIn(0f, 1f), tween(500), label = "water")
    val water = Color(0xFF3BA7FF)
    PCard {
        Box(Modifier.align(Alignment.CenterHorizontally).size(170.dp).clickable { n++; FunTools.setWater(ctx, n) }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val s = size.minDimension / 24f
                fun pt(x: Float, y: Float) = Offset(x * s, y * s)
                val inside = Path().apply { moveTo(pt(6.7f, 4.5f).x, pt(6.7f, 4.5f).y); lineTo(pt(8.1f, 20.5f).x, pt(8.1f, 20.5f).y); lineTo(pt(15.9f, 20.5f).x, pt(15.9f, 20.5f).y); lineTo(pt(17.3f, 4.5f).x, pt(17.3f, 4.5f).y); close() }
                val glass = Path().apply { moveTo(pt(5f, 3f).x, pt(5f, 3f).y); lineTo(pt(19f, 3f).x, pt(19f, 3f).y); lineTo(pt(17.2f, 22f).x, pt(17.2f, 22f).y); lineTo(pt(6.8f, 22f).x, pt(6.8f, 22f).y); close() }
                drawPath(glass, T.line.copy(alpha = .35f))
                drawPath(inside, if (T.id == "amoled") Color.Black else Color.White.copy(alpha = .6f))
                clipPath(inside) {
                    val top = (20.5f - 16f * fill) * s
                    drawRect(water, Offset(0f, top), Size(size.width, size.height - top))
                    drawRect(Color.White.copy(alpha = .25f), Offset(0f, top), Size(size.width, 1.2f * s))
                }
                drawPath(glass, T.text.copy(alpha = .5f), style = Stroke(1.5.dp.toPx()))
            }
        }
        Big("$n / $goal")
        Note("${n * ml} ml")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PButton("−", Modifier.weight(1f)) { if (n > 0) { n--; FunTools.setWater(ctx, n) } }
            PButton("+", Modifier.weight(1f)) { n++; FunTools.setWater(ctx, n) }
        }
        Text(tr("Goal", "Hedef") + "  $goal", color = T.text, fontSize = 13.sp)
        PSlider(goal.toFloat(), { goal = it.roundToInt().coerceIn(1, 20) }, 1f..20f) { FunTools.setWaterGoal(ctx, goal) }
        Text(tr("Glass", "Bardak") + "  $ml ml", color = T.text, fontSize = 13.sp)
        PSlider(ml.toFloat(), { ml = (it / 50f).roundToInt() * 50 }, 100f..750f) { FunTools.setGlassMl(ctx, ml) }
    }
}

/** A counter: the big number goes up with a tap; holding it sets it back to nought. Shared with the tile (which resets on a long press too). */
@Composable
internal fun CounterTool() {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var n by remember { mutableIntStateOf(FunTools.count(ctx)) }
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    PCard {
        Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(T.radius)).background(Look.accent.copy(alpha = .14f))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { n++; FunTools.setCount(ctx, n); haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); scope.launch { pop.snapTo(1.12f); pop.animateTo(1f, tween(180)) } },
                    onLongPress = { n = 0; FunTools.setCount(ctx, 0); haptic.performHapticFeedback(HapticFeedbackType.LongPress); scope.launch { pop.snapTo(.8f); pop.animateTo(1f, tween(260)) } },
                )
            }, contentAlignment = Alignment.Center) {
            Text("$n", Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }, color = T.text, fontSize = 88.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PButton("−", Modifier.weight(1f)) { if (n > 0) { n--; FunTools.setCount(ctx, n) } }
            PButton("+", Modifier.weight(1f)) { n++; FunTools.setCount(ctx, n) }
        }
    }
}

/**
 * The sound meter: the microphone's level in decibels (an estimate: phones are not calibrated), with the lowest, highest and average
 * and a line of the last seconds. The microphone is read only while this is open.
 */
@Composable
internal fun SoundMeterTool() {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    if (!granted) {
        PCard {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(12.dp)) { PIcon("decibel", Look.accent, 56.dp) }
            PButton(tr("Allow the microphone", "Mikrofona izin ver"), Modifier.fillMaxWidth()) { ask.launch(Manifest.permission.RECORD_AUDIO) }
        }
        return
    }
    var db by remember { mutableFloatStateOf(0f) }
    var lo by remember { mutableFloatStateOf(Float.NaN) }
    var hi by remember { mutableFloatStateOf(Float.NaN) }
    var sum by remember { mutableDoubleStateOf(0.0) }
    var cnt by remember { mutableIntStateOf(0) }
    val hist = remember { mutableStateListOf<Float>() }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val rate = 44100
            val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(2048)
            val rec = try {
                @Suppress("MissingPermission")
                AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 2)
            } catch (e: Exception) { null }
            if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) { failed = true; rec?.release(); return@withContext }
            val buf = ShortArray(min)
            try {
                rec.startRecording()
                var smooth = Float.NaN
                while (isActive) {
                    val r = rec.read(buf, 0, buf.size)
                    if (r <= 0) { delay(50); continue }
                    var acc = 0.0
                    for (k in 0 until r) { val v = buf[k].toDouble(); acc += v * v }
                    val rms = sqrt(acc / r).coerceAtLeast(1.0)
                    // dBFS lifted by 90: about the sound level a phone microphone meets in a room (not calibrated)
                    val d = (20 * log10(rms / 32767.0) + 90.0).toFloat().coerceIn(0f, 130f)
                    smooth = if (smooth.isNaN()) d else smooth + (d - smooth) * .3f
                    val s = smooth
                    withContext(Dispatchers.Main) {
                        db = s
                        if (lo.isNaN() || s < lo) lo = s
                        if (hi.isNaN() || s > hi) hi = s
                        sum += s; cnt++
                        hist.add(s); if (hist.size > 120) hist.removeAt(0)
                    }
                }
            } finally { runCatching { rec.stop() }; rec.release() }
        }
    }
    if (failed) { PCard { Note(tr("The microphone is in use", "Mikrofon kullanımda")) }; return }
    fun f(v: Float) = if (v.isNaN()) "—" else "%.0f dB".format(v)
    val col = when { db < 50 -> Color(0xFF2EA043); db < 75 -> Color(0xFFF2B01E); db < 90 -> Color(0xFFFF7A1A); else -> Color(0xFFE53935) }
    PCard {
        Big(f(db), 48, col)
        Note(when { db < 30 -> tr("Very quiet", "Çok sessiz"); db < 50 -> tr("Quiet", "Sessiz"); db < 65 -> tr("Talking", "Konuşma"); db < 80 -> tr("Loud", "Gürültülü"); db < 95 -> tr("Very loud", "Çok gürültülü"); else -> tr("Harmful", "Zararlı") })
        BarMeter((db / 120f).coerceIn(0f, 1f), col)
        Canvas(Modifier.fillMaxWidth().height(80.dp)) {
            if (hist.size < 2) return@Canvas
            val step = size.width / 119f
            val p = Path()
            hist.forEachIndexed { i, v -> val x = i * step; val y = size.height * (1f - (v / 120f).coerceIn(0f, 1f)); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
            drawPath(p, col, style = Stroke(2.dp.toPx()))
        }
        InfoRows(listOf(tr("Min", "En düşük") to f(lo), tr("Average", "Ortalama") to f(if (cnt > 0) (sum / cnt).toFloat() else Float.NaN), tr("Max", "En yüksek") to f(hi)))
        PButton(tr("Reset", "Sıfırla"), Modifier.fillMaxWidth()) { lo = db; hi = db; sum = 0.0; cnt = 0; hist.clear() }
    }
}

/** The flashlight's ways of shining (torch, SOS, strobe, the screen in a colour), shown under the torch switch. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun TorchModeCard() {
    val ctx = LocalContext.current
    var mode by remember { mutableStateOf(TorchModes.mode(ctx)) }
    var blinking by remember { mutableStateOf(TorchModes.blinking) }
    var colour by remember { mutableIntStateOf(TorchModes.color(ctx)) }
    DisposableEffect(Unit) {
        val l = { blinking = TorchModes.blinking }
        TorchModes.listen(l); onDispose { TorchModes.unlisten(l) }
    }
    PCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TorchModes.MODES.forEach { m -> Box(Modifier.weight(1f)) { PChip(mode == m, TorchModes.label(m)) { mode = m; TorchModes.setMode(ctx, m) } } }
        }
        when (mode) {
            "sos", "strobe" -> {
                val on = blinking == mode
                Box(Modifier.align(Alignment.CenterHorizontally).size(96.dp).clip(CircleShape).background(if (on) Look.accent else T.line.copy(alpha = .5f))
                    .clickable { if (on) TorchModes.stop(ctx) else TorchModes.start(ctx, mode) }, contentAlignment = Alignment.Center) {
                    if (mode == "sos") Text("SOS", color = if (on) Color.White else T.text, fontSize = 22.sp, fontWeight = FontWeight.Bold) else PIcon("bolt", if (on) Color.White else T.sub, 44.dp)
                }
                Note(if (on) tr("On", "Açık") else tr("Off", "Kapalı"))
            }
            "screen" -> {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TorchModes.COLORS.forEach { c ->
                        Box(Modifier.size(38.dp).clip(CircleShape).background(Color(c)).border(if (c == colour) 3.dp else 1.dp, if (c == colour) Look.accent else T.line, CircleShape)
                            .clickable { colour = c; TorchModes.setColor(ctx, c) })
                    }
                }
                PButton(tr("Light the screen", "Ekranı yak"), Modifier.fillMaxWidth()) { TorchModes.openScreen(ctx) }
            }
            else -> {}
        }
    }
}
