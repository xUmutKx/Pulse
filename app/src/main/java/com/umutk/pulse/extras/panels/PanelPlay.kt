package com.umutk.pulse.extras.panels

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.features.FunTools
import com.umutk.pulse.tr
import kotlinx.coroutines.delay

/**
 * Toolkit tools that work right on the edge panel: a tap rolls the dice, flips the coin, counts, shakes the 8 ball or
 * throws rock-paper-scissors in place (the panel stays open). Battery and memory show their live value.
 * A preset rides in the item's `b`: the dice count ("1", "2", "3") or "d20".
 */
object PanelPlay {
    private val PLAY = setOf("dice", "coinflip", "counter", "magic8ball", "rockpaperscissors", "water", "stopwatch")
    private val LIVE = setOf("battery", "memory", "timer")
    /** Tools that are a switch: they work on the panel (lit while on) and the panel stays open. */
    private val TOGGLE = mapOf("flashlight" to "torch", "soundmode" to "sound", "screenrotation" to "rotate")
    /** Tools that do one thing at once: the panel closes and it is done, no window opens. */
    private val ONESHOT = setOf("screenshot", "powermenu", "floatingkeyboard", "qrreader")

    fun toggle(key: String) = TOGGLE[key]
    /** Whether a switch tool is on now (the ringer counts as on when it is not on full sound). */
    fun lit(c: Context, key: String): Boolean = when (key) {
        "soundmode" -> runCatching { (c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL }.getOrDefault(false)
        else -> TOGGLE[key]?.let { PanelsActions.state(c, it) } == true
    }

    /** Runs a one-shot tool straight away; false when the tool needs its window. */
    fun direct(c: Context, key: String): Boolean {
        when (key) {
            "screenshot" -> PanelsActions.run(c, "screenshot")
            "powermenu" -> PanelsActions.run(c, "power")
            "floatingkeyboard" -> runCatching { com.umutk.pulse.extras.keyboard.KeyboardPrefs.load(c); com.umutk.pulse.extras.keyboard.KbAnywhere.show(c) }
            "qrreader" -> runCatching { com.umutk.pulse.features.startQrReader(c) }
            else -> return false
        }
        return true
    }

    /** Last results, keyed by the item, and a roll tick that starts the tile's animation. */
    internal val result = mutableStateMapOf<String, String>()
    internal val tick = mutableStateMapOf<String, Int>()

    fun plays(key: String) = key in PLAY || key in TOGGLE
    fun hasTile(key: String) = key in PLAY || key in LIVE
    fun oneShot(key: String) = key in ONESHOT

    /** The presets a tool offers when it is added (key to label); empty means none. */
    fun presets(key: String): List<Pair<String, String>> = when (key) {
        "dice" -> listOf("1" to tr("One die", "Bir zar"), "2" to tr("Two dice", "İki zar"), "3" to tr("Three dice", "Üç zar"), "d20" to "d20")
        else -> emptyList()
    }

    private fun id(it: PItem) = it.a + "|" + it.b

    /** Plays the tool in the panel; false when the tool has to open in Pulse. */
    fun tap(c: Context, it: PItem): Boolean {
        if (it.kind != "tool") return false
        val k = id(it)
        TOGGLE[it.a]?.let { a ->
            PanelsActions.run(c, a); PanelsService.instance?.stateChanged()
            tick[k] = (tick[k] ?: 0) + 1
            runCatching { (c.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(android.os.VibrationEffect.createOneShot(18, 120)) }
            return true
        }
        if (it.a !in PLAY) { tick[k] = (tick[k] ?: 0) + 1; return false }
        result[k] = when (it.a) {
            "dice" -> if (it.b == "d20") "${(1..20).random()}" else List(it.b.toIntOrNull()?.coerceIn(1, 3) ?: 1) { (1..6).random() }.joinToString(",")
            "coinflip" -> (if (kotlin.random.Random.nextBoolean()) "Heads" else "Tails").also {
                c.getSharedPreferences("p", Context.MODE_PRIVATE).edit().putString("coin_last", it).apply(); FunTools.poke(c, "CoinTile")
            }
            "counter" -> "${FunTools.count(c) + 1}".also { FunTools.setCount(c, it.toInt()) }
            "magic8ball" -> "${FunTools.shakeBall(c)}"
            // a glass more today; the stopwatch starts or stops (the tile shows its running time)
            "water" -> "${FunTools.water(c) + 1}".also { FunTools.setWater(c, it.toInt()) }
            "stopwatch" -> "".also { com.umutk.pulse.Stopwatch.toggle(c) }
            else -> "${FunTools.throwRps(c)}"
        }
        tick[k] = (tick[k] ?: 0) + 1
        runCatching { (c.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(android.os.VibrationEffect.createOneShot(18, 120)) }
        return true
    }

    /** A long press on the counter sets it back to nought. */
    fun reset(c: Context, it: PItem): Boolean {
        if (it.kind != "tool" || it.a !in setOf("counter", "water", "stopwatch")) return false
        when (it.a) {
            "counter" -> { FunTools.setCount(c, 0); result[id(it)] = "0" }
            "water" -> { FunTools.setWater(c, 0); result[id(it)] = "0" }
            else -> com.umutk.pulse.Stopwatch.reset(c)
        }
        tick[id(it)] = (tick[id(it)] ?: 0) + 1
        return true
    }

    @Composable
    fun Tile(c: Context, it: PItem, s: Dp, bg: Color, ink: Color, accent: Color) {
        val k = id(it)
        val t = tick[k] ?: 0
        val spin = remember(k) { Animatable(0f) }
        LaunchedEffect(t) { if (t > 0) { spin.snapTo(0f); spin.animateTo(1f, tween(if (it.a == "coinflip") 900 else 720, easing = androidx.compose.animation.core.FastOutSlowInEasing)) } }
        val shown = result[k] ?: when (it.a) {
            "dice" -> if (it.b == "d20") "20" else List(it.b.toIntOrNull()?.coerceIn(1, 3) ?: 1) { 6 - it }.joinToString(",")
            "coinflip" -> c.getSharedPreferences("p", Context.MODE_PRIVATE).getString("coin_last", "Heads") ?: "Heads"
            "counter" -> "${FunTools.count(c)}"
            "magic8ball" -> "${FunTools.ballLast(c)}"
            "rockpaperscissors" -> "${FunTools.rpsLast(c)}"
            else -> ""
        }
        val v = spin.value
        val moving = v in .001f..0.999f
        val arc = kotlin.math.sin(v * Math.PI).toFloat()
        // a throw: the piece jumps up, tumbles over in 3D and lands with a small bounce
        val tumble = Modifier.graphicsLayer {
            cameraDistance = 10f * density
            if (moving) { rotationX = v * 720f; rotationY = v * 540f; translationY = -arc * s.toPx() * .28f }
            val sc = 1f + arc * .3f; scaleX = sc; scaleY = sc
        }
        Box(Modifier.size(s).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            when (it.a) {
                "dice" -> if (it.b == "d20") Box(tumble.size(s * .66f).clip(RoundedCornerShape(s * .12f)).background(accent.copy(alpha = .25f)), contentAlignment = Alignment.Center) {
                    Text(if (moving) "${(1..20).random()}" else shown, color = ink, fontSize = (s.value * .3f).sp, fontWeight = FontWeight.Bold)
                } else {
                    val faces = shown.split(',').mapNotNull { f -> f.toIntOrNull() }.map { f -> if (moving && v < .8f) (1..6).random() else f }
                    val d = if (faces.size == 1) s * .56f else if (faces.size == 2) s * .36f else s * .27f
                    Row(tumble, horizontalArrangement = Arrangement.spacedBy(s * .03f)) { faces.forEach { f -> DieFace(f, d, ink, accent) } }
                }
                // the coin spins over five times high in the air; its two sides show as it turns (the darker one is the back)
                "coinflip" -> {
                    val turn = if (moving) v * 1800f else 0f
                    val back = ((turn % 360f) + 360f) % 360f in 90f..270f
                    val face = if (moving) (if (back) "Tails" else "Heads") else shown
                    Box(Modifier.graphicsLayer {
                        cameraDistance = 8f * density; rotationX = turn
                        translationY = -arc * s.toPx() * .45f
                        val sc = 1f + arc * .4f; scaleX = sc; scaleY = sc
                    }.size(s * .66f).clip(CircleShape).background(if (back && moving) Color(0xFFB8862A) else Color(0xFFE0B040)), contentAlignment = Alignment.Center) {
                        Text(if (face == "Tails") tr("T", "Y") else tr("H", "T"), Modifier.graphicsLayer { if (back && moving) rotationX = 180f },
                            color = Color(0xFF5A3E00), fontSize = (s.value * .28f).sp, fontWeight = FontWeight.Bold)
                    }
                }
                "counter" -> Text(shown, Modifier.graphicsLayer { cameraDistance = 10f * density; if (moving) rotationY = v * 360f; val sc = 1f + arc * .35f; scaleX = sc; scaleY = sc },
                    color = ink, fontSize = (s.value * (if (shown.length > 2) .26f else .36f)).sp, fontWeight = FontWeight.Bold)
                // the ball is shaken hard, then the answer turns up on an orange triangle in white letters
                "magic8ball" -> Box(Modifier.graphicsLayer {
                    if (moving) { translationX = kotlin.math.sin(v * Math.PI * 12).toFloat() * s.toPx() * .1f * (1f - v); rotationZ = kotlin.math.sin(v * Math.PI * 8).toFloat() * 18f * (1f - v) }
                    val sc = 1f + arc * .2f; scaleX = sc; scaleY = sc
                }.size(s * .7f).clip(CircleShape).background(Color(0xFF111111)), contentAlignment = Alignment.Center) {
                    val i = shown.toIntOrNull() ?: -1
                    val reveal = if (moving) ((v - .55f) / .45f).coerceIn(0f, 1f) else 1f
                    if (i < 0) Text("8", color = Color.White, fontSize = (s.value * .3f).sp, fontWeight = FontWeight.Bold)
                    else Box(Modifier.size(s * .58f).graphicsLayer { alpha = reveal; rotationY = (1f - reveal) * 90f; cameraDistance = 8f * density }, contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(s * .58f)) {
                            val p = androidx.compose.ui.graphics.Path().apply { moveTo(size.width / 2f, size.height * .96f); lineTo(size.width * .02f, size.height * .1f); lineTo(size.width * .98f, size.height * .1f); close() }
                            drawPath(p, Color(0xFFFF8A00))
                        }
                        Text(FunTools.ballText(i).orEmpty(), Modifier.padding(bottom = s * .14f).size(s * .4f, s * .24f), color = Color.White, fontSize = (s.value * .075f).sp,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = (s.value * .085f).sp, maxLines = 3)
                    }
                }
                "rockpaperscissors" -> {
                    val i = shown.toIntOrNull() ?: -1
                    val g = if (moving && v < .75f) listOf("✊", "✋", "✌")[((v * 9).toInt()) % 3] else when (i) { 0 -> "✊"; 1 -> "✋"; 2 -> "✌"; else -> "✊✋✌" }
                    Text(g, Modifier.graphicsLayer { cameraDistance = 10f * density; if (moving) rotationY = v * 720f; translationY = -arc * s.toPx() * .2f; val sc = 1f + arc * .3f; scaleX = sc; scaleY = sc },
                        fontSize = (s.value * (if (i < 0 && !moving) .16f else .4f)).sp, color = ink)
                }
                "battery" -> {
                    val pct by produceState(-1) { while (true) { value = (c.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY); delay(30_000) } }
                    Gauge(pct / 100f, "$pct%", s, ink, accent)
                }
                // the glasses drunk today against the day's goal
                "water" -> {
                    val n = shown.toIntOrNull() ?: FunTools.water(c)
                    Gauge(n / FunTools.waterGoal(c).toFloat(), "$n/${FunTools.waterGoal(c)}", s, ink, Color(0xFF3BA7FF))
                }
                // the stopwatch's time, ticking while it runs
                "stopwatch" -> {
                    val ms by produceState(com.umutk.pulse.Stopwatch.elapsed(c), t) { while (true) { value = com.umutk.pulse.Stopwatch.elapsed(c); delay(if (com.umutk.pulse.Stopwatch.running(c)) 100 else 1_000) } }
                    val run = com.umutk.pulse.Stopwatch.running(c)
                    Text(com.umutk.pulse.Stopwatch.clock(ms).substringBeforeLast('.'), color = if (run) accent else ink, fontSize = (s.value * .19f).sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                // the timer's time left, and how much of it has gone
                "timer" -> {
                    val left by produceState(com.umutk.pulse.features.TimerClock.remaining(c)) { while (true) { value = com.umutk.pulse.features.TimerClock.remaining(c); delay(500) } }
                    val len = com.umutk.pulse.features.TimerClock.length(c).coerceAtLeast(1L)
                    Gauge(left.toFloat() / len, com.umutk.pulse.features.timerText(left), s, ink, accent)
                }
                "memory" -> {
                    val used by produceState(-1f) {
                        val am = c.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                        while (true) { val mi = android.app.ActivityManager.MemoryInfo(); am.getMemoryInfo(mi); value = 1f - mi.availMem.toFloat() / mi.totalMem; delay(4_000) }
                    }
                    Gauge(used, "${(used * 100).toInt()}%", s, ink, accent)
                }
            }
        }
    }

    /**
     * Every other tool's tile turns over in 3D when it is tapped (a full flip with a lift), so the tap is seen even when the tool opens its window.
     * [lit]: a switch tool that is on gets the accent behind it.
     */
    @Composable
    fun Flip(it: PItem, s: Dp, content: @Composable () -> Unit) {
        val k = id(it)
        val t = tick[k] ?: 0
        val a = remember(k) { Animatable(0f) }
        LaunchedEffect(t) { if (t > 0) { a.snapTo(0f); a.animateTo(1f, tween(620, easing = androidx.compose.animation.core.FastOutSlowInEasing)) } }
        val v = a.value
        val arc = kotlin.math.sin(v * Math.PI).toFloat()
        Box(Modifier.size(s).graphicsLayer {
            cameraDistance = 9f * density
            if (v in .001f..0.999f) rotationY = v * 360f
            val sc = 1f + arc * .25f; scaleX = sc; scaleY = sc
        }, contentAlignment = Alignment.Center) { content() }
    }

    @Composable
    private fun Gauge(f: Float, label: String, s: Dp, ink: Color, accent: Color) {
        Box(Modifier.size(s), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(s * .82f)) {
                drawArc(ink.copy(alpha = .2f), 135f, 270f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(size.minDimension * .1f))
                if (f >= 0f) drawArc(accent, 135f, 270f * f.coerceIn(0f, 1f), false, style = androidx.compose.ui.graphics.drawscope.Stroke(size.minDimension * .1f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
            if (f >= 0f) Text(label, color = ink, fontSize = (s.value * .2f).sp, fontWeight = FontWeight.Bold)
        }
    }

    @Composable
    private fun DieFace(n: Int, d: Dp, ink: Color, accent: Color) {
        Canvas(Modifier.size(d).clip(RoundedCornerShape(d * .2f)).background(Color.White)) {
            val r = size.minDimension * .09f; val a = size.width * .27f; val m = size.width / 2f; val b = size.width * .73f
            val pips = when (n) {
                1 -> listOf(m to m); 2 -> listOf(a to a, b to b); 3 -> listOf(a to a, m to m, b to b)
                4 -> listOf(a to a, b to a, a to b, b to b); 5 -> listOf(a to a, b to a, m to m, a to b, b to b)
                else -> listOf(a to a, b to a, a to m, b to m, a to b, b to b)
            }
            pips.forEach { (x, y) -> drawCircle(if (n == 1) Color(0xFFD03030) else Color(0xFF1A1A1A), r, Offset(x, y)) }
        }
    }

    /** The preview a picker row shows for a tool (its live tile, or its icon). */
    @Composable
    fun Preview(c: Context, key: String, s: Dp, bg: Color, ink: Color, accent: Color) {
        if (hasTile(key)) Tile(c, PItem("tool", key, if (key == "dice") "2" else ""), s, bg, ink, accent)
        else Box(Modifier.size(s).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            com.umutk.pulse.PIcon(com.umutk.pulse.features.ToolkitCatalog.find(key)?.icon ?: "toolbox", ink, s * .5f)
        }
    }
}
