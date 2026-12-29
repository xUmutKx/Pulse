package com.umutk.pulse.extras.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The second assistant of the desktop and what the two do together: Sheru Bhai, a lion in a jacket and sunglasses, walks, jumps, dances and flies on two
 * small jets beside the first one; now and then one starts a conversation, a joke or a friendly quarrel and the other answers. Off until it is turned on.
 */
internal object BuddyDuo {
    fun on() = DeskBuddy.on() && LauncherPrefs.lxOn("duo.on", false)
    fun kind() = LauncherPrefs.lxStr("duo.kind", "sheru").let { k -> if (k == DeskBuddy.kind()) (if (k == "sheru") "aria" else "sheru") else k }
    /** They speak up by themselves. */
    fun chatty() = LauncherPrefs.lxOn("duo.talk", true)
    /** What each is saying in its bubble ("" nothing), and what it is doing: jump, dance, jet or nothing. */
    var first by mutableStateOf(""); var second by mutableStateOf("")
    var act1 by mutableStateOf(""); var act2 by mutableStateOf("")
    /** The feeling on Sheru's face: happy, sad, excited, cross, surprised, shy, laugh, care. */
    var mood by mutableStateOf("happy")
    /** Where the first one stands, in pixels. */
    var at by mutableStateOf(Offset.Zero)

    /** A small scene: who speaks (1 or 2), what, the feeling and the movement. */
    class Line(val who: Int, val en: String, val tr: String, val mood: String = "happy", val act: String = "")
    val SCENES: List<List<Line>> = listOf(
        listOf(Line(2, "Why do programmers like the dark?", "Yazılımcılar karanlığı neden sever?", "excited"), Line(1, "Tell me.", "Söyle bakalım."), Line(2, "Light attracts bugs!", "Işık böcek çeker!", "laugh", "jump")),
        listOf(Line(1, "Can you fly?", "Uçabiliyor musun?"), Line(2, "Watch this.", "İzle şimdi.", "excited", "jet"), Line(1, "Show-off!", "Hava atma!")),
        listOf(Line(2, "I closed all the windows.", "Bütün pencereleri kapattım.", "happy"), Line(1, "Which ones?", "Hangilerini?"), Line(2, "The room was cold.", "Oda soğuktu.", "shy")),
        listOf(Line(1, "Dance break!", "Dans molası!", act = "dance"), Line(2, "I was born ready.", "Ben buna doğuştan hazırım.", "excited", "dance")),
        listOf(Line(2, "You moved my icon.", "Simgemin yerini değiştirmişsin.", "cross"), Line(1, "It looked lonely there.", "Orada yalnız duruyordu."), Line(2, "Fine. It is better there.", "Peki. Orada daha iyi.", "shy")),
        listOf(Line(1, "Did you drink some water?", "Biraz su içtin mi?"), Line(2, "Good idea. You too, friend.", "Güzel fikir. Sen de iç dostum.", "care")),
        listOf(Line(2, "I tried to catch the fog.", "Sisi yakalamaya çalıştım.", "sad"), Line(1, "And?", "Ee?"), Line(2, "I mist.", "Elimden kaydı gitti, sis işte.", "laugh", "jump")),
        listOf(Line(1, "Race you to the taskbar.", "Görev çubuğuna kadar yarış."), Line(2, "I have jets.", "Bende jet var.", "excited", "jet"), Line(1, "That is not fair.", "Haksızlık bu.")),
        listOf(Line(2, "What was that?!", "O neydi?!", "surprised", "jump"), Line(1, "A notification.", "Bildirim geldi."), Line(2, "I knew that.", "Biliyordum zaten.", "shy")),
        listOf(Line(1, "Too many open windows today.", "Bugün çok pencere açık."), Line(2, "That is why it is breezy.", "Ondan esiyor demek.", "laugh")),
        listOf(Line(2, "I told the terminal a joke.", "Uçbirime fıkra anlattım.", "happy"), Line(1, "Did it laugh?", "Güldü mü?"), Line(2, "Command not found.", "Komut bulunamadı dedi.", "sad")),
        listOf(Line(1, "You have been quiet.", "Pek sessizsin."), Line(2, "Even lions think.", "Aslanlar da düşünür.", "care")))

    /** Plays a scene: bubbles one after the other, read aloud when the voice is on. */
    suspend fun play(c: android.content.Context, s: List<Line>) {
        try { for (l in s) { val text = tr(l.en, l.tr); if (l.who == 1) { second = ""; first = text; act1 = l.act } else { first = ""; second = text; act2 = l.act; mood = l.mood }
            DeskBuddy.say(c, text, if (l.who == 1) DeskBuddy.kind() else kind()); delay(1500L + text.length * 55L); if (l.who == 1) act1 = "" else act2 = "" }
        } finally { first = ""; second = ""; act1 = ""; act2 = ""; mood = "happy" }
    }

    /** Sheru in a 100 x 100 box. */
    fun DrawScope.sheru(accent: Color, pose: String, ph: Float, blink: Boolean, right: Boolean, talking: Boolean, mood: String) {
        val u = size.minDimension / 100f; val s = (ph * 6.28318f); val walk = pose == "walk"; val sit = pose == "sit"; val sleep = pose == "sleep"; val fly = pose == "fly"
        val fur = Color(0xFFE3A24A); val furD = Color(0xFFB9742A); val mane = Color(0xFF8A4A1C); val maneL = Color(0xFFB66A2A); val coat = Color(0xFF1E232C); val ink = Color(0xFF2A160A)
        val bob = if (walk) abs(sin(s)) * 2.4f else sin(s) * .8f; val low = if (sit) 12f else if (sleep) 14f else 0f; val top = low - bob
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        fun limb(x0: Float, y0: Float, x1: Float, y1: Float, w: Float, c: Color) = drawLine(c, o(x0, y0), o(x1, y1), w * u, StrokeCap.Round)
        withTransform({ if (!right) scale(-1f, 1f, Offset(size.width / 2f, size.height / 2f)) }) {
            drawOval(Brush.radialGradient(listOf(Color(0x66000000), Color.Transparent), o(50f, 94f), 26 * u), o(24f, 90f), Size(52 * u, 8 * u))
            // the tail with its tuft
            val wag = sin(s) * 5f; drawPath(Path().apply { moveTo(38 * u, (74 + top) * u); cubicTo(20 * u, (78 + top) * u, 14 * u, (62 + top + wag) * u, 19 * u, (55 + top + wag) * u) }, furD, style = Stroke(3 * u, cap = StrokeCap.Round)); drawCircle(mane, 3.6f * u, o(19f, 54f + top + wag))
            // legs in jeans, white shoes
            val step = if (walk) sin(s) * 7f else 0f
            for (k in 0..1) { val x = 44f + k * 12f; val dx = if (k == 0) step else -step; if (sit || sleep) { limb(x, 80f, x + 12f, 84f, 8f, Color(0xFF2F4A7A)); limb(x + 12f, 84f, x + 13f, 89f, 7f, Color(0xFF2F4A7A)); drawRoundRect(Color(0xFFF2F2F2), o(x + 9f, 88f), Size(11 * u, 5 * u), CornerRadius(2.5f * u)) }
                else { limb(x, 70f + top, x + dx, 88f - abs(dx) * .2f, 8.5f, if (k == 0) Color(0xFF28406B) else Color(0xFF35558C)); drawRoundRect(Color(0xFFF2F2F2), o(x + dx - 4.5f, 87f - abs(dx) * .2f), Size(11.5f * u, 5.5f * u), CornerRadius(2.6f * u)); drawLine(accent, o(x + dx - 3f, 90.4f - abs(dx) * .2f), o(x + dx + 5f, 90.4f - abs(dx) * .2f), 1.2f * u) } }
            // the arm behind, the jacket over a shirt, the arm in front
            val arm = if (walk) -step else if (fly) -9f else sin(s) * 1.2f; limb(39f, 54f + top, 34f - arm * .5f, 69f + top, 7f, Color(0xFF14181F)); drawCircle(fur, 3.6f * u, o(34f - arm * .5f, 71f + top))
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF10131A), coat, Color(0xFF343C4A)), 34 * u, 66 * u), o(36f, 47f + top), Size(28 * u, 28 * u), CornerRadius(9 * u)); drawPath(Path().apply { moveTo(46 * u, (47 + top) * u); lineTo(58 * u, (47 + top) * u); lineTo(54 * u, (75 + top) * u); lineTo(49 * u, (75 + top) * u); close() }, Color(0xFFF4F1EA)); drawLine(accent, o(45f, 48f + top), o(49f, 74f + top), 1.4f * u); drawLine(accent, o(59f, 48f + top), o(54f, 74f + top), 1.4f * u)
            drawPath(Path().apply { moveTo(48 * u, (49 + top) * u); quadraticBezierTo(52 * u, (58 + top) * u, 56 * u, (49 + top) * u) }, Color(0xFFF2C230), style = Stroke(1.3f * u)); drawCircle(Color(0xFFF2C230), 1.5f * u, o(52f, 54.5f + top))
            val care = mood == "care"; val wave = mood == "excited" || mood == "laugh"; val hx = if (care) 54f else if (wave) 76f else 67f + arm * .5f; val hy = if (care) 60f else if (wave) 40f + sin(s * 2) * 3f else 69f; limb(62f, 53f + top, hx, hy + top, 7.4f, coat); drawCircle(fur, 3.8f * u, o(hx, hy + 1.5f + top))
            // the mane, two layers of tufts, then ears and face
            val c = o(52f, 29f + top); for (l in 0..1) for (i in 0 until 18) { val a = i * .34907f + l * .17f + sin(s) * .02f; val r = (if (l == 0) 19.5f else 15.5f) * u; drawCircle(if (l == 0) mane else maneL, (if (l == 0) 5.6f else 5f) * u, Offset(c.x + cos(a) * r, c.y + sin(a) * r)) }; drawCircle(maneL, 17 * u, c)
            for (e in floatArrayOf(-1f, 1f)) { drawCircle(furD, 4.6f * u, Offset(c.x + e * 11 * u, c.y - 12.5f * u)); drawCircle(Color(0xFF7A3E22), 2.4f * u, Offset(c.x + e * 11 * u, c.y - 12.2f * u)) }
            drawOval(Brush.radialGradient(listOf(Color(0xFFF6C57A), fur, furD), Offset(c.x - 3 * u, c.y - 5 * u), 21 * u), Offset(c.x - 13.5f * u, c.y - 13 * u), Size(27 * u, 27 * u))
            drawOval(Color(0xFFF9E3BE), Offset(c.x - 6.5f * u, c.y + 2.2f * u), Size(15 * u, 9.6f * u)); drawPath(Path().apply { moveTo(c.x - 2 * u, c.y + 1.6f * u); lineTo(c.x + 4 * u, c.y + 1.6f * u); lineTo(c.x + 1 * u, c.y + 5 * u); close() }, ink)
            if (mood == "shy" || mood == "care") for (e in floatArrayOf(-8f, 10f)) drawOval(Color(0x66F0506A), Offset(c.x + (e - 2.6f) * u, c.y + 1.4f * u), Size(5.6f * u, 3 * u))
            // eyes under the glasses: they are pushed up when he is surprised, sad or caring
            val up = mood == "surprised" || mood == "sad" || mood == "care" || sleep; val gy = if (up) -9.5f else -4f
            if (up) for (e in floatArrayOf(-5f, 7f)) { val shut = blink || sleep; if (shut) drawLine(ink, Offset(c.x + (e - 2.4f) * u, c.y - 2 * u), Offset(c.x + (e + 2.4f) * u, c.y - 2 * u), 1.3f * u, StrokeCap.Round) else { val r = if (mood == "surprised") 3.4f else 2.7f; drawCircle(Color.White, r * u, Offset(c.x + e * u, c.y - 2.4f * u)); drawCircle(Color(0xFF5A3410), r * .55f * u, Offset(c.x + (e + .4f) * u, c.y - 2.2f * u)); drawCircle(Color.White, .6f * u, Offset(c.x + (e + 1f) * u, c.y - 3 * u)) } }
            for (e in floatArrayOf(-5.4f, 7f)) { drawRoundRect(Brush.linearGradient(listOf(Color(0xFF3B424E), Color(0xFF07080B)), Offset(c.x + (e - 5) * u, c.y + gy * u - 3 * u), Offset(c.x + (e + 5) * u, c.y + gy * u + 5 * u)), Offset(c.x + (e - 5.2f) * u, c.y + (gy - 2.6f) * u), Size(10.4f * u, 6.6f * u), CornerRadius(2.8f * u)); drawLine(Color(0x88FFFFFF), Offset(c.x + (e - 2.6f) * u, c.y + (gy - 1.2f) * u), Offset(c.x + (e - .4f) * u, c.y + (gy - 1.2f) * u), .9f * u, StrokeCap.Round) }; drawLine(Color(0xFF07080B), Offset(c.x - .6f * u, c.y + (gy - .6f) * u), Offset(c.x + 2.2f * u, c.y + (gy - .6f) * u), 1.4f * u)
            val tilt = when (mood) { "cross" -> 2.2f; "sad" -> -2f; "surprised" -> 0f; else -> .3f }; val by = if (up) -5.6f else -8.6f; for (e in floatArrayOf(-1f, 1f)) { val x0 = if (e < 0) -8f else 10f; val x1 = if (e < 0) -2.4f else 4.4f; val lift = if (mood == "surprised") 1.4f else 0f; if (!up || mood != "care") drawLine(ink, Offset(c.x + x0 * u, c.y + (by - lift) * u), Offset(c.x + x1 * u, c.y + (by + tilt - lift) * u), 1.5f * u, StrokeCap.Round) }
            // the mouth: talking opens it, else the feeling shapes it
            val my = c.y + 7f * u; val open = if (talking) 1.4f + abs(sin(s * 3)) * 2.6f else 0f
            when { open > 0f || mood == "laugh" || mood == "surprised" -> { val h = if (mood == "laugh") maxOf(open, 3.6f) else if (mood == "surprised") maxOf(open, 3f) else open; val w = if (mood == "surprised") 4f else 7.4f; drawOval(Color(0xFF5A1518), Offset(c.x + 1 * u - w / 2 * u, my - .6f * u), Size(w * u, h * u)); drawOval(Color(0xFFE8737A), Offset(c.x + 1 * u - w * .28f * u, my + h * u * .45f), Size(w * .56f * u, h * u * .4f)) }
                else -> { val k = when (mood) { "sad", "cross" -> -2.2f; "excited" -> 3f; else -> 1.8f }; drawPath(Path().apply { moveTo(c.x - 3.4f * u, my + (if (k < 0) 2f else 0f) * u); quadraticBezierTo(c.x + 1 * u, my + (if (k < 0) 2f + k else k + 1f) * u, c.x + 5.4f * u, my + (if (k < 0) 2f else 0f) * u) }, ink, style = Stroke(1.2f * u, cap = StrokeCap.Round)) } }
            for (e in floatArrayOf(-1f, 1f)) for (i in 0..1) drawLine(Color(0x88FFFFFF), Offset(c.x + (1f + e * 6f) * u, c.y + (5f + i * 1.6f) * u), Offset(c.x + (1f + e * 14f) * u, c.y + (4f + i * 3f) * u), .5f * u)
            if (mood == "sad") drawOval(Color(0xFF7FC8FF), Offset(c.x + 8 * u, c.y + (1f + ph * 7f) * u), Size(2 * u, 3 * u))
        }
    }

    /** Two jets on the back with a flame that shakes. */
    fun DrawScope.jets(ph: Float) { val u = size.minDimension / 100f; for (e in floatArrayOf(-1f, 1f)) { val x = 50f + e * 17f; val l = 17f + abs(sin(ph * 40f + e)) * 9f
        drawOval(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFD34D), Color(0xCCFF6A1A), Color.Transparent), 70 * u, (70 + l) * u), Offset((x - 3.6f) * u, 69 * u), Size(7.2f * u, l * u)); drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF7A828E), Color(0xFFE6EAEF), Color(0xFF6A717C)), (x - 4) * u, (x + 4) * u), Offset((x - 4) * u, 50 * u), Size(8 * u, 21 * u), CornerRadius(3.4f * u)) } }
    /** How a movement shifts the character. */
    fun lift(act: String, ph: Float): Triple<Float, Float, Float> = when (act) { "jump" -> Triple(0f, -abs(sin(ph * 6.28318f)) * .42f, 0f); "dance" -> Triple(sin(ph * 12.566f) * .09f, -abs(sin(ph * 12.566f)) * .1f, sin(ph * 12.566f) * 11f); "jet" -> Triple(sin(ph * 6.28318f) * .12f, -.9f + sin(ph * 12.566f) * .07f, sin(ph * 6.28318f) * 6f); else -> Triple(0f, 0f, 0f) }
}

/** What a character says, in a bubble over its head. */
@Composable
internal fun BuddyBubble(text: String, look: String, x: Float, y: Float, wPx: Float) { if (text.isEmpty()) return; val d = LocalDensity.current; val linux = look in LINUX_LOOKS; val w = with(d) { 190.dp.toPx() }
    Box(Modifier.offset { IntOffset((x - w / 2).coerceIn(4f, (wPx - w - 4f).coerceAtLeast(4f)).toInt(), (y - 58.dp.toPx()).coerceAtLeast(4f).toInt()) }.widthIn(max = 190.dp).clip(RoundedCornerShape(10.dp)).background(if (linux) Color(0xF01F2229) else Color(0xFFFFFFE1)).border(1.dp, if (linux) distro(look).accent else Color(0xFF8A8A6A), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 7.dp)) { Text(text, color = if (linux) Color(0xFFEDEDED) else Color(0xFF111111), fontSize = 12.5.sp, lineHeight = 16.sp) } }

/** The second assistant and the conversations of the two. */
@Composable
internal fun BuddyDuoLayer(look: String) {
    if (!BuddyDuo.on() || DeskBuddy.hidden) return
    val ctx = LocalContext.current; val d = LocalDensity.current; val scope = rememberCoroutineScope(); val kind = BuddyDuo.kind()
    BoxWithConstraints(Modifier.fillMaxSize()) { val wPx = with(d) { maxWidth.toPx() }; val hPx = with(d) { maxHeight.toPx() }; val sz = DeskBuddy.sizeDp().dp + 10.dp; val s = with(d) { sz.toPx() }
        val x = remember { Animatable((LauncherPrefs.lxStr("duo.x", "0.5").toFloatOrNull() ?: .5f) * wPx) }; val y = remember { Animatable((LauncherPrefs.lxStr("duo.y", "0.7").toFloatOrNull() ?: .7f) * hPx) }; var right by remember { mutableStateOf(true) }; var pose by remember { mutableStateOf("idle") }; var blink by remember { mutableStateOf(false) }
        LaunchedEffect(s, wPx, hPx) { x.snapTo(x.value.coerceIn(0f, (wPx - s).coerceAtLeast(0f))); y.snapTo(y.value.coerceIn(0f, (hPx - s).coerceAtLeast(0f))) }
        fun keep() { LauncherPrefs.setLx(ctx, "duo.x", (x.value / wPx).coerceIn(0f, 1f)); LauncherPrefs.setLx(ctx, "duo.y", (y.value / hPx).coerceIn(0f, 1f)) }
        val inf = rememberInfiniteTransition(label = "duo"); val act = BuddyDuo.act2; val ph by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(if (pose == "walk") 560 else if (act.isNotEmpty()) 900 else 1500, easing = LinearEasing), RepeatMode.Restart), label = "ph")
        LaunchedEffect(Unit) { while (true) { delay(2400L + (Math.random() * 3200).toLong()); blink = true; delay(140); blink = false } }
        // walks, sits, and now and then takes off
        com.umutk.pulse.LaunchedVisible(kind, wPx) { while (true) { delay(6000L + (Math.random() * 10000).toLong()); if (DeskBuddy.chat || BuddyDuo.second.isNotEmpty() || BuddyDuo.first.isNotEmpty() || !DeskBuddy.walks()) continue
            val to = (Math.random().toFloat() * (wPx - s)).coerceIn(0f, (wPx - s).coerceAtLeast(0f)); right = to > x.value
            if (Math.random() < .28) { pose = "fly"; BuddyDuo.act2 = "jet"; val ty = (hPx * .2f + Math.random().toFloat() * hPx * .5f).coerceIn(0f, (hPx - s).coerceAtLeast(0f)); launch { y.animateTo(ty, tween(2600)) }; x.animateTo(to, tween(2600)); BuddyDuo.act2 = "" }
            else { pose = "walk"; x.animateTo(to, tween((abs(to - x.value) / with(d) { 55.dp.toPx() } * 1000).toInt().coerceIn(500, 9000), easing = LinearEasing)) }; pose = if (Math.random() < .3) "sit" else "idle"; keep() } }
        // one of them speaks up
        com.umutk.pulse.LaunchedVisible(BuddyDuo.chatty()) { if (!BuddyDuo.chatty()) return@LaunchedVisible; var last = -1; delay(8000); while (true) { if (!DeskBuddy.chat && !LauncherSession.startOpen && DeskBuddy.pose != "sleep") { var i = BuddyDuo.SCENES.indices.random(); if (i == last) i = (i + 1) % BuddyDuo.SCENES.size; last = i
            right = BuddyDuo.at.x > x.value; pose = "idle"; BuddyDuo.play(ctx, BuddyDuo.SCENES[i]) }; delay(75_000L + (Math.random() * 120_000).toLong()) } }
        val l = BuddyDuo.lift(act, ph)
        Box(Modifier.offset { IntOffset(x.value.toInt(), y.value.toInt()) }.size(sz).graphicsLayer { translationX = l.first * size.width; translationY = l.second * size.height; rotationZ = l.third }
            .pointerInput(wPx, hPx) { detectDragGestures(onDragStart = { pose = "idle"; scope.launch { x.stop(); y.stop() } }, onDragEnd = { keep() }) { c, p -> c.consume(); if (p.x != 0f) right = p.x > 0; scope.launch { x.snapTo((x.value + p.x).coerceIn(0f, (wPx - s).coerceAtLeast(0f))); y.snapTo((y.value + p.y).coerceIn(0f, (hPx - s).coerceAtLeast(0f))) } } }
            .pointerInput(Unit) { detectTapGestures(onLongPress = { DesktopWindows.open("page:buddy", tr("Desktop assistant", "Masaüstü asistanı")) }, onTap = { if (BuddyDuo.second.isEmpty() && BuddyDuo.first.isEmpty()) scope.launch { BuddyDuo.play(ctx, BuddyDuo.SCENES.random()) } }) }) {
            Canvas(Modifier.fillMaxSize()) { if (act == "jet") with(BuddyDuo) { jets(ph) }; if (kind != Rivet.KIND) with(DeskBuddy) { drawBuddy(kind, look, pose, ph, blink, right, BuddyDuo.second.isNotEmpty()) } }; if (kind == Rivet.KIND) RivetView(pose, right, blink, BuddyDuo.second.isNotEmpty(), false, false, { Offset(-1f, -1f) }, Modifier.fillMaxSize()) }
        BuddyBubble(BuddyDuo.second, look, x.value + s / 2, y.value + l.second * s, wPx)
        BuddyBubble(BuddyDuo.first, look, BuddyDuo.at.x + s / 2, BuddyDuo.at.y, wPx)
    }
}
