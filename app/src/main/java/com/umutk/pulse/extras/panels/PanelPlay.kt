package com.umutk.pulse.extras.panels

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
    private val PLAY = setOf("dice", "coinflip", "counter", "magic8ball", "rockpaperscissors")
    private val LIVE = setOf("battery", "memory")

    /** Last results, keyed by the item, and a roll tick that starts the tile's animation. */
    internal val result = mutableStateMapOf<String, String>()
    internal val tick = mutableStateMapOf<String, Int>()

    fun plays(key: String) = key in PLAY
    fun hasTile(key: String) = key in PLAY || key in LIVE

    /** The presets a tool offers when it is added (key to label); empty means none. */
    fun presets(key: String): List<Pair<String, String>> = when (key) {
        "dice" -> listOf("1" to tr("One die", "Bir zar"), "2" to tr("Two dice", "İki zar"), "3" to tr("Three dice", "Üç zar"), "d20" to "d20")
        else -> emptyList()
    }

    private fun id(it: PItem) = it.a + "|" + it.b

    /** Plays the tool in the panel; false when the tool has to open in Pulse. */
    fun tap(c: Context, it: PItem): Boolean {
        if (it.kind != "tool" || it.a !in PLAY) return false
        val k = id(it)
        result[k] = when (it.a) {
            "dice" -> if (it.b == "d20") "${(1..20).random()}" else List(it.b.toIntOrNull()?.coerceIn(1, 3) ?: 1) { (1..6).random() }.joinToString(",")
            "coinflip" -> (if (kotlin.random.Random.nextBoolean()) "Heads" else "Tails").also {
                c.getSharedPreferences("p", Context.MODE_PRIVATE).edit().putString("coin_last", it).apply(); FunTools.poke(c, "CoinTile")
            }
            "counter" -> "${FunTools.count(c) + 1}".also { FunTools.setCount(c, it.toInt()) }
            "magic8ball" -> "${FunTools.shakeBall(c)}"
            else -> "${FunTools.throwRps(c)}"
        }
        tick[k] = (tick[k] ?: 0) + 1
        runCatching { (c.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(android.os.VibrationEffect.createOneShot(18, 120)) }
        return true
    }

    /** A long press on the counter sets it back to nought. */
    fun reset(c: Context, it: PItem): Boolean {
        if (it.kind != "tool" || it.a != "counter") return false
        FunTools.setCount(c, 0); result[id(it)] = "0"; tick[id(it)] = (tick[id(it)] ?: 0) + 1
        return true
    }

    @Composable
    fun Tile(c: Context, it: PItem, s: Dp, bg: Color, ink: Color, accent: Color) {
        val k = id(it)
        val t = tick[k] ?: 0
        val spin = remember(k) { Animatable(0f) }
        LaunchedEffect(t) { if (t > 0) { spin.snapTo(0f); spin.animateTo(1f, tween(380)) } }
        val shown = result[k] ?: when (it.a) {
            "dice" -> if (it.b == "d20") "20" else List(it.b.toIntOrNull()?.coerceIn(1, 3) ?: 1) { 6 - it }.joinToString(",")
            "coinflip" -> c.getSharedPreferences("p", Context.MODE_PRIVATE).getString("coin_last", "Heads") ?: "Heads"
            "counter" -> "${FunTools.count(c)}"
            "magic8ball" -> "${FunTools.ballLast(c)}"
            "rockpaperscissors" -> "${FunTools.rpsLast(c)}"
            else -> ""
        }
        val roll = Modifier.graphicsLayer { rotationZ = if (spin.value in .01f..0.99f) spin.value * 360f else 0f; val sc = 1f + kotlin.math.sin(spin.value * Math.PI).toFloat() * .12f; scaleX = sc; scaleY = sc }
        Box(Modifier.size(s).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            when (it.a) {
                "dice" -> if (it.b == "d20") Box(roll.size(s * .66f).clip(RoundedCornerShape(s * .12f)).background(accent.copy(alpha = .25f)), contentAlignment = Alignment.Center) {
                    Text(shown, color = ink, fontSize = (s.value * .3f).sp, fontWeight = FontWeight.Bold)
                } else {
                    val faces = shown.split(',').mapNotNull { f -> f.toIntOrNull() }
                    val d = if (faces.size == 1) s * .56f else if (faces.size == 2) s * .36f else s * .27f
                    Row(roll, horizontalArrangement = Arrangement.spacedBy(s * .03f)) { faces.forEach { f -> DieFace(f, d, ink, accent) } }
                }
                "coinflip" -> Box(Modifier.graphicsLayer { scaleX = kotlin.math.cos(spin.value * Math.PI * 4).toFloat().let { v -> if (spin.value in .01f..0.99f) v else 1f } }
                    .size(s * .66f).clip(CircleShape).background(Color(0xFFE0B040)), contentAlignment = Alignment.Center) {
                    Text(if (shown == "Tails") tr("T", "Y") else tr("H", "T"), color = Color(0xFF5A3E00), fontSize = (s.value * .28f).sp, fontWeight = FontWeight.Bold)
                }
                "counter" -> Text(shown, Modifier.graphicsLayer { val sc = 1f + kotlin.math.sin(spin.value * Math.PI).toFloat() * .2f; scaleX = sc; scaleY = sc },
                    color = ink, fontSize = (s.value * (if (shown.length > 2) .26f else .36f)).sp, fontWeight = FontWeight.Bold)
                "magic8ball" -> Box(roll.size(s * .7f).clip(CircleShape).background(Color(0xFF111111)), contentAlignment = Alignment.Center) {
                    val i = shown.toIntOrNull() ?: -1
                    Text(if (i < 0) "8" else FunTools.ballText(i).orEmpty(), color = if (i < 0) Color.White else Color(0xFF5B8CFF), fontSize = (s.value * (if (i < 0) .3f else .09f)).sp,
                        textAlign = TextAlign.Center, lineHeight = (s.value * .1f).sp, maxLines = 4)
                }
                "rockpaperscissors" -> {
                    val i = shown.toIntOrNull() ?: -1
                    Text(when (i) { 0 -> "✊"; 1 -> "✋"; 2 -> "✌"; else -> "✊✋✌" }, roll, fontSize = (s.value * (if (i < 0) .16f else .4f)).sp, color = ink)
                }
                "battery" -> {
                    val pct by produceState(-1) { while (true) { value = (c.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY); delay(30_000) } }
                    Gauge(pct / 100f, "$pct%", s, ink, accent)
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
