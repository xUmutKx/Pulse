package com.umutk.pulse.extras.camera

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.PSlider
import com.umutk.pulse.R
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

internal val CamYellow = Color(0xFFFFC62E)
internal val CamRed = Color(0xFFFF3B30)

/** The camera's further settings: each is remembered the moment it changes. */
internal class CamX(private val p: SharedPreferences) {
    private fun <T> of(get: () -> T, put: (SharedPreferences.Editor, T) -> Unit) = object : ReadWriteProperty<Any?, T> {
        private var v by mutableStateOf(get())
        override fun getValue(thisRef: Any?, property: KProperty<*>) = v
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) { v = value; p.edit().also { put(it, value) }.apply() }
    }
    private fun b(k: String, d: Boolean) = of({ p.getBoolean("x_$k", d) }) { e, v -> e.putBoolean("x_$k", v) }
    private fun i(k: String, d: Int) = of({ p.getInt("x_$k", d) }) { e, v -> e.putInt("x_$k", v) }
    private fun s(k: String, d: String) = of({ p.getString("x_$k", d) ?: d }) { e, v -> e.putString("x_$k", v) }

    var codes by b("codes", true)          // QR and bar codes read from the preview
    var docs by b("docs", true)            // a page in sight: straightened and cleaned
    var smart by b("smart", true)          // scene optimiser
    var farDetail by b("fardetail", true) // a far subject: several frames as one
    var guide by b("guide", false)         // where to put the subject
    var voice by b("voice", false)
    var palm by b("palm", false)
    var floating by b("floating", false)
    var floatX by i("fx", 780); var floatY by i("fy", 560)
    var haptic by b("haptic", true)
    var swipeFlip by b("swipeflip", true)
    var swipeShutter by i("swipeshutter", 0)   // 0 burst, 1 GIF
    var holdVideo by b("holdvideo", true)
    var track by b("track", false)
    var metering by i("metering", 1)
    var heif by b("heif", false)
    var lensFix by b("lensfix", true)
    var card by b("card", false)
    var vres by i("vres", if (p.getBoolean("v4k", false)) 1 else 0)    // 0 FHD, 1 UHD, 2 8K, 3 HD
    var vfps by i("vfps", if (p.getBoolean("v60", false)) 60 else 30)
    var autoFps by b("autofps", true)
    var highBit by b("highbit", false)
    var hdr by b("hdr", false); var glow by b("glow", true)
    var steady by b("steady", false)
    var framing by b("framing", false)
    var mic by i("mic", 0)
    var zoomMic by b("zoommic", false)
    var meterSound by b("metersound", true)
    var aid by i("aid", 0)
    var markModel by b("markmodel", true); var markDate by b("markdate", true); var markText by s("marktext", ""); var markPlace by i("markplace", 0)
    var keepFilter by b("keepfilter", false); var keepFront by b("keepfront", false)
    var filterName by s("filter", ""); var frontLast by b("frontlast", false)
    private var tuneText by s("tune", ""); private var beautyText by s("beauty", "")
    var tune: FilterTune get() = FilterTune.of(tuneText); set(v) { tuneText = v.text() }
    var beauty: Beauty get() = Beauty.of(beautyText); set(v) { beautyText = v.text() }
    var dualLayout by i("duallayout", 0); var dualApart by b("dualapart", false); var dualPair by i("dualpair", 0)

    fun reset() {
        glow = true; codes = true; docs = true; smart = true; guide = false; voice = false; palm = false; floating = false; haptic = true; swipeFlip = true; swipeShutter = 0; holdVideo = true; track = false; metering = 1
        heif = false; lensFix = true; card = false; vres = 0; vfps = 30; autoFps = true; highBit = false; hdr = false; steady = false; framing = false; mic = 0; zoomMic = false; meterSound = true; aid = 0
        markModel = true; markDate = true; markText = ""; markPlace = 0; keepFilter = false; keepFront = false; tune = FilterTune(); beauty = Beauty(); dualLayout = 0; dualApart = false; dualPair = 0
    }
}

private val icons = mapOf("flip" to R.drawable.cam_flip, "pause" to R.drawable.cam_pause, "play" to R.drawable.cam_play, "mic" to R.drawable.cam_mic, "lock" to R.drawable.cam_lock, "doc" to R.drawable.cam_doc,
    "track" to R.drawable.cam_track, "face" to R.drawable.cam_face, "spark" to R.drawable.cam_spark, "temp" to R.drawable.cam_temp, "pip" to R.drawable.cam_pip, "split" to R.drawable.cam_split, "one" to R.drawable.cam_one,
    "swap" to R.drawable.cam_swap, "add" to R.drawable.cam_add, "bin" to R.drawable.cam_bin, "ok" to R.drawable.cam_ok, "close" to R.drawable.cam_close, "moon" to R.drawable.cam_moon, "sun" to R.drawable.cam_sun,
    "filters" to R.drawable.cam_filters, "flash" to R.drawable.cam_flash, "flashauto" to R.drawable.cam_flashauto, "flashoff" to R.drawable.cam_flashoff, "timer" to R.drawable.cam_timer, "gear" to R.drawable.cam_gear,
    "motion" to R.drawable.cam_motion, "globe" to R.drawable.cam_globe, "mail" to R.drawable.cam_mail, "phone" to R.drawable.cam_phone, "chat" to R.drawable.cam_chat, "wifi" to R.drawable.cam_wifi, "map" to R.drawable.cam_map,
    "person" to R.drawable.cam_person, "open" to R.drawable.cam_open, "copy" to R.drawable.cam_copy, "steady" to R.drawable.cam_steady, "eyes" to R.drawable.cam_eyes, "drop" to R.drawable.cam_drop, "frame" to R.drawable.cam_frame)

@Composable
internal fun CamIcon(k: String, tint: Color = Color.White, size: Dp = 24.dp, modifier: Modifier = Modifier) =
    Image(painterResource(icons[k] ?: R.drawable.cam_spark), null, modifier.size(size), colorFilter = ColorFilter.tint(tint))

/** Everything on the screen turns with the phone, the short way round. */
@Composable
internal fun camTurn(deviceDeg: Int): Float {
    var goal by remember { mutableIntStateOf(0) }
    LaunchedEffect(deviceDeg) { val want = -deviceDeg; var d = (want - goal) % 360; if (d > 180) d -= 360; if (d < -180) d += 360; goal += d }
    val a by animateFloatAsState(goal.toFloat(), spring(dampingRatio = .8f, stiffness = 260f), label = "turn")
    return a
}

/** A round button of the bars: it dips when pressed. */
@Composable
internal fun CamButton(icon: String, on: Boolean = false, turn: Float = 0f, badge: String? = null, size: Dp = 44.dp, back: Boolean = false, click: () -> Unit) {
    val src = remember { MutableInteractionSource() }; var down by remember { mutableStateOf(false) }
    val k by animateFloatAsState(if (down) .82f else 1f, spring(dampingRatio = .5f, stiffness = 600f), label = "b")
    val c by androidx.compose.animation.animateColorAsState(if (on) CamYellow else Color.White, tween(200), label = "c")
    LaunchedEffect(src) { src.interactions.collect { down = it is androidx.compose.foundation.interaction.PressInteraction.Press } }
    Box(Modifier.size(size).graphicsLayer { scaleX = k; scaleY = k; rotationZ = turn }.clip(CircleShape).then(if (back) Modifier.background(Color(0x55000000)) else Modifier).clickable(src, null) { click() }, contentAlignment = Alignment.Center) {
        // a changed icon grows out of the old one
        androidx.compose.animation.AnimatedContent(icon, transitionSpec = { (scaleIn(tween(200), .6f) + fadeIn(tween(200))) togetherWithIt (scaleOut(tween(140), .6f) + fadeOut(tween(140))) }, label = "i") { CamIcon(it, c, 23.dp) }
        if (badge != null) Text(badge, color = c, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp))
    }
}
private infix fun androidx.compose.animation.EnterTransition.togetherWithIt(o: androidx.compose.animation.ExitTransition) = androidx.compose.animation.ContentTransform(this, o)

/** What the shutter was asked. */
internal class ShutterDo(val tap: () -> Unit, val hold: () -> Unit, val holdEnd: () -> Unit, val pull: () -> Unit, val pullEnd: () -> Unit)

/**
 * The shutter: it gives under the finger, turns red and square while a video records, holds for a quick video and is pulled down for a burst.
 */
@Composable
internal fun CamShutter(video: Boolean, running: Boolean, busy: Boolean, burst: Int, canHold: Boolean, haptic: Boolean, size: Dp = 78.dp, act: ShutterDo) {
    val now by rememberUpdatedState(act); val hold by rememberUpdatedState(canHold); val buzz by rememberUpdatedState(haptic)
    val view = LocalView.current; val scope = rememberCoroutineScope()
    var down by remember { mutableStateOf(false) }; val pull = remember { Animatable(0f) }
    val press by animateFloatAsState(if (down) .86f else 1f, spring(dampingRatio = .55f, stiffness = 700f), label = "p")
    val inner by androidx.compose.animation.animateColorAsState(if (video || (running && !busy)) CamRed else Color.White, tween(260), label = "c")
    val sq by animateFloatAsState(if (running) 1f else 0f, spring(dampingRatio = .72f, stiffness = 380f), label = "s")
    val spin = remember { Animatable(0f) }
    LaunchedEffect(busy) { if (busy) while (isActive) { spin.animateTo(360f, tween(900, easing = androidx.compose.animation.core.LinearEasing)); spin.snapTo(0f) } }
    fun tick() { if (buzz) view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
    Box(Modifier.size(size).offset { IntOffset(0, pull.value.roundToInt()) }.pointerInput(Unit) {
        awaitEachGesture {
            val d = awaitFirstDown(); down = true; d.consume()
            val far = 34.dp.toPx(); var pulled = false; var held = false; val t0 = System.currentTimeMillis()
            try {
                while (true) {
                    val e = if (!pulled && !held && hold) withTimeoutOrNull(maxOf(1L, 420 - (System.currentTimeMillis() - t0))) { awaitPointerEvent() } else awaitPointerEvent()
                    if (e == null) { held = true; tick(); now.hold(); continue }
                    val c = e.changes.firstOrNull { it.id == d.id } ?: break
                    if (!c.pressed) { if (!held && !pulled) { tick(); now.tap() }; c.consume(); break }
                    val dy = c.position.y - d.position.y
                    if (!held && hold && dy > 0) { scope.launch { pull.snapTo(dy.coerceAtMost(far * 1.6f)) }; if (!pulled && dy > far) { pulled = true; tick(); now.pull() } }
                    c.consume()
                }
            } finally { down = false; if (held) now.holdEnd(); if (pulled) now.pullEnd(); scope.launch { pull.animateTo(0f, spring(dampingRatio = .5f, stiffness = 420f)) } }
        }
    }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2; val w = 4.dp.toPx()
            drawCircle(Color.White.copy(alpha = if (busy) .35f else 1f), r - w / 2, style = Stroke(w))
            if (busy) drawArc(CamYellow, spin.value - 90, 110f, false, Offset(w / 2, w / 2), Size(r * 2 - w, r * 2 - w), style = Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            val full = (r - w * 1.75f) * press; val half = full + (r * .3f - full) * sq; val corner = full + (r * .09f - full) * sq
            drawRoundRect(inner, Offset(center.x - half, center.y - half), Size(half * 2, half * 2), CornerRadius(corner.coerceAtLeast(1f)))
        }
        if (burst > 0) Text("$burst", color = Color.Black, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

/** The last picture: a new one drops into its circle. */
@Composable
internal fun CamThumb(b: Bitmap?, turn: Float, working: Boolean = false, click: () -> Unit) {
    val k = remember { Animatable(1f) }
    LaunchedEffect(b) { if (b != null) { k.snapTo(.35f); k.animateTo(1f, spring(dampingRatio = .55f, stiffness = 320f)) } }
    Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFF222222)).border(1.5.dp, Color.White.copy(alpha = .5f), CircleShape).clickable { click() }, contentAlignment = Alignment.Center) {
        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize().graphicsLayer { scaleX = k.value; scaleY = k.value; alpha = ((k.value - .35f) * 3f).coerceIn(0f, 1f); rotationZ = turn }.clip(CircleShape), contentScale = ContentScale.Crop)
        // the picture is still being worked on: a light ring runs round it and fades out when it is saved
        val on by androidx.compose.animation.core.animateFloatAsState(if (working) 1f else 0f, tween(260), label = "w")
        if (on > 0f) {
            val a by androidx.compose.animation.core.rememberInfiniteTransition(label = "w").animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(tween(1000, easing = androidx.compose.animation.core.LinearEasing)), label = "a")
            Canvas(Modifier.fillMaxSize()) {
                val w = 3.dp.toPx()
                drawCircle(Color.Black.copy(alpha = .35f * on))
                drawArc(Color.White.copy(alpha = on), a - 90, 100f, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
        }
    }
}

/** The camera switch: half a turn each time. */
@Composable
internal fun CamFlip(turn: Float, click: () -> Unit) {
    val a = remember { Animatable(0f) }; val scope = rememberCoroutineScope()
    Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFF222222)).clickable { click(); scope.launch { a.snapTo(0f); a.animateTo(180f, tween(420, easing = FastOutSlowInEasing)) } }, contentAlignment = Alignment.Center) {
        CamIcon("flip", Color.White, 26.dp, Modifier.graphicsLayer { rotationZ = turn - a.value })
    }
}

/**
 * The lens stops; dragged sideways they open into a dial that runs through every zoom between them.
 */
@Composable
internal fun CamZoom(lo: Float, hi: Float, z: Float, turn: Float, haptic: Boolean, to: (Float) -> Unit, set: (Float) -> Unit) {
    val stops = listOf(0.6f, 1f, 2f, 3f, 5f, 10f, 30f, 100f).filter { it >= lo - .05f && it <= hi + .05f }
    if (hi <= lo + .05f) return
    val zn by rememberUpdatedState(z); val view = LocalView.current
    var dial by remember { mutableStateOf(false) }; var touched by remember { mutableIntStateOf(0) }
    LaunchedEffect(touched) { if (dial) { delay(1100); dial = false } }
    fun fmt(v: Float) = String.format(java.util.Locale.US, if (v < 10) "%.1f" else "%.0f", v).removeSuffix(".0")
    Box(Modifier.fillMaxWidth().height(58.dp).pointerInput(lo, hi) {
        val per = 74.dp.toPx(); var v = 1f
        detectHorizontalDragGestures(onDragStart = { v = zn; dial = true }, onDragEnd = { touched++ }, onDragCancel = { touched++ }) { c, dx ->
            c.consume(); val was = v
            v = (exp(ln(v) - dx / per * .7f)).coerceIn(lo, hi)
            if (haptic && stops.any { (was < it) != (v < it) }) view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            set(v)
        }
    }, contentAlignment = Alignment.Center) {
        AnimatedVisibility(!dial, enter = fadeIn(tween(180)) + scaleIn(tween(220), .8f), exit = fadeOut(tween(120)) + scaleOut(tween(160), 1.25f)) {
            Row(Modifier.clip(RoundedCornerShape(24.dp)).background(Color(0x40000000)).padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                val at = stops.indexOfLast { it <= z + .05f }.coerceAtLeast(0)
                stops.forEachIndexed { i, s ->
                    val on = i == at; val w by animateDpAsState(if (on) 46.dp else 34.dp, spring(dampingRatio = .65f, stiffness = 420f), label = "z")
                    Box(Modifier.size(w).clip(CircleShape).background(if (on) Color(0x80000000) else Color.Transparent).clickable { to(s.coerceIn(lo, hi)) }, contentAlignment = Alignment.Center) {
                        Text(if (on) (if (abs(z - s) < .05f) fmt(s) else fmt(z)) + "×" else fmt(s), color = if (on) CamYellow else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.graphicsLayer { rotationZ = turn })
                    }
                }
            }
        }
        AnimatedVisibility(dial, enter = fadeIn(tween(160)) + scaleIn(tween(220), .85f), exit = fadeOut(tween(200))) {
            Box(Modifier.fillMaxWidth().height(58.dp), contentAlignment = Alignment.TopCenter) {
                Canvas(Modifier.fillMaxSize()) {
                    val per = 74.dp.toPx() / .7f; val mid = size.width / 2; val base = size.height - 6.dp.toPx()
                    var v = lo
                    // a line for each tenth up to 2, then wider apart; the stops stand taller
                    while (v <= hi * 1.001f) {
                        val x = mid + (ln(v) - ln(zn)) * per
                        if (x in -20f..size.width + 20f) {
                            val fade = 1f - (abs(x - mid) / mid).coerceIn(0f, 1f); val tall = stops.any { abs(it - v) < it * .012f }
                            drawLine(Color.White.copy(alpha = fade * if (tall) 1f else .5f), Offset(x, base), Offset(x, base - (if (tall) 16.dp else 9.dp).toPx()), (if (tall) 2.dp else 1.dp).toPx())
                        }
                        v = (v + if (v < 2f) .1f else if (v < 5f) .5f else if (v < 10f) 1f else if (v < 30f) 5f else 10f).let { (it * 10).roundToInt() / 10f }
                    }
                    drawLine(CamYellow, Offset(mid, base), Offset(mid, base - 22.dp.toPx()), 2.5.dp.toPx())
                }
                Text(fmt(z) + "×", color = CamYellow, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.graphicsLayer { rotationZ = turn })
            }
        }
    }
}

/** The focus ring closes on the point; beside it a sun slides up and down for the light, and a lock shows a held focus. */
@Composable
internal fun CamFocus(at: Offset, locked: Boolean, ev: Int, lo: Int, hi: Int, setEv: (Int) -> Unit) {
    val k = remember(at) { Animatable(1.5f) }; LaunchedEffect(at) { k.animateTo(1f, spring(dampingRatio = .6f, stiffness = 380f)) }
    val now by rememberUpdatedState(ev); val r = 36.dp
    val c = if (locked) CamYellow else Color.White
    Box(Modifier.offset { IntOffset((at.x - r.toPx()).roundToInt(), (at.y - r.toPx()).roundToInt()) }.size(r * 2)) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { scaleX = k.value; scaleY = k.value; alpha = (2.4f - k.value * 1.4f).coerceIn(0f, 1f) }) { drawCircle(c, size.minDimension / 2 - 2, style = Stroke(1.6.dp.toPx())); if (!locked) drawCircle(c.copy(alpha = .18f), size.minDimension / 6) }
        if (locked) CamIcon("lock", CamYellow, 20.dp, Modifier.align(Alignment.Center))
    }
    var sum by remember { mutableFloatStateOf(0f) }
    Box(Modifier.offset { IntOffset((at.x + if (at.x > 220.dp.toPx()) -(r + 44.dp).toPx() else (r + 8.dp).toPx()).roundToInt(), (at.y - 60.dp.toPx()).roundToInt()) }.width(36.dp).height(120.dp).pointerInput(lo, hi) {
        val span = 100.dp.toPx() / (hi - lo).coerceAtLeast(1)
        detectVerticalDragGestures(onDragStart = { sum = now.toFloat() }) { ch, dy -> ch.consume(); sum = (sum - dy / span).coerceIn(lo.toFloat(), hi.toFloat()); setEv(sum.roundToInt()) }
    }) {
        val y = ((hi - ev).toFloat() / (hi - lo).coerceAtLeast(1)).coerceIn(0f, 1f)
        Canvas(Modifier.fillMaxSize()) { val gap = 14.dp.toPx(); val cy = gap + y * (size.height - gap * 2); val x = center.x
            if (cy - gap > 0) drawLine(c, Offset(x, 0f), Offset(x, cy - gap), 1.4.dp.toPx()); if (cy + gap < size.height) drawLine(c, Offset(x, cy + gap), Offset(x, size.height), 1.4.dp.toPx()) }
        CamIcon("sun", c, 20.dp, Modifier.align(Alignment.TopCenter).offset(y = 4.dp + 92.dp * y))
    }
}

/** The last frame, soft and out of focus, held over the preview while the camera changes; it turns over when the lens side does. */
@Composable
internal fun CamFreeze(b: Bitmap?, flip: Boolean, live: Boolean, done: () -> Unit) {
    if (b == null) return
    val a = remember(b) { Animatable(1f) }; val rot = remember(b) { Animatable(0f) }
    LaunchedEffect(b) { if (flip) rot.animateTo(180f, tween(420, easing = FastOutSlowInEasing)) }
    LaunchedEffect(b, live) { if (live) { delay(60); a.animateTo(0f, tween(260)); done() } else { delay(2500); a.animateTo(0f, tween(260)); done() } }
    Image(b.asImageBitmap(), null, Modifier.fillMaxSize().graphicsLayer { alpha = a.value; rotationY = if (rot.value > 90f) rot.value - 180f else rot.value; cameraDistance = 14f * density; val s = 1f + (1f - a.value) * .06f; scaleX = s; scaleY = s }, contentScale = ContentScale.Crop,
        filterQuality = androidx.compose.ui.graphics.FilterQuality.High)
}

/** A very small copy stretched over the screen is a cheap, even blur that every phone can draw. */
internal fun camSoft(tv: TextureView?): Bitmap? = runCatching { val s = tv?.getBitmap(36, (36f * tv.height / tv.width.coerceAtLeast(1)).toInt().coerceIn(16, 96)) ?: return null; Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(s, 18, s.height / 2, true), 144, s.height * 4, true) }.getOrNull()

/** The numbers of the timer, each falling into place. */
@Composable
internal fun CamCount(n: Int, turn: Float, modifier: Modifier) {
    if (n <= 0) return
    val k = remember(n) { Animatable(1.7f) }; LaunchedEffect(n) { k.animateTo(1f, spring(dampingRatio = .6f, stiffness = 300f)); k.animateTo(.8f, tween(450)) }
    Text("$n", color = Color.White, fontSize = 110.sp, fontWeight = FontWeight.Light, modifier = modifier.graphicsLayer { scaleX = k.value; scaleY = k.value; alpha = (2.6f - k.value * 1.5f).coerceIn(.35f, 1f); rotationZ = turn })
}

/** A pill over the preview that offers something: a code that was read, a page, the night mode. */
@Composable
internal fun CamPill(show: Boolean, icon: String, label: String, modifier: Modifier = Modifier, close: (() -> Unit)? = null, click: () -> Unit) {
    AnimatedVisibility(show, modifier, enter = fadeIn(tween(200)) + scaleIn(spring(dampingRatio = .65f, stiffness = 380f), .7f) + slideInVertically { it / 2 }, exit = fadeOut(tween(150)) + slideOutVertically { it / 2 }) {
        Row(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(50)).background(Color(0xE61C1C1E)).clickable { click() }.padding(start = 16.dp, end = if (close != null) 6.dp else 18.dp).height(46.dp), verticalAlignment = Alignment.CenterVertically) {
            CamIcon(icon, CamYellow, 20.dp); Spacer(Modifier.width(10.dp))
            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
            if (close != null) Box(Modifier.size(36.dp).clip(CircleShape).clickable { close() }, contentAlignment = Alignment.Center) { CamIcon("close", Color.White.copy(alpha = .7f), 16.dp) }
        }
    }
}

/** The outline of a page, sliding with it. [q]: eight numbers, 0..1 across the preview. */
@Composable
internal fun CamPage(q: FloatArray?) {
    if (q == null) return
    val pts = List(8) { animateFloatAsState(q[it], spring(stiffness = Spring.StiffnessMediumLow), label = "q").value }
    Canvas(Modifier.fillMaxSize()) {
        val p = Path().apply { moveTo(pts[0] * size.width, pts[1] * size.height); for (i in 1..3) lineTo(pts[i * 2] * size.width, pts[i * 2 + 1] * size.height); close() }
        drawPath(p, CamYellow.copy(alpha = .14f)); drawPath(p, CamYellow, style = Stroke(2.5.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** What the camera sees on its own: codes, a page, darkness, a hand, the thing being followed, faces for the framing and the guide. */
internal class CamSight {
    var code by mutableStateOf<CamCode?>(null)
    var page by mutableStateOf<FloatArray?>(null)
    var dark by mutableStateOf(false)
    var box by mutableStateOf<Offset?>(null)       // the followed thing
    var best by mutableStateOf<Pair<Offset, Offset>?>(null)  // the subject, and where it would sit better
    var tracker: CamTracker? = null
    var shut = ""                                  // a code that was waved away
    fun clear() { page = null; box = null; best = null; tracker = null }
}

/** The small pictures of the preview are taken into the same few bitmaps again and again, or the phone is busy throwing them away for as long as the camera is open. */
private class CamCups { private val l = arrayOfNulls<Bitmap>(12)
    fun of(v: TextureView, i: Int, w: Int, h: Int): Bitmap? { if (!v.isAvailable) return null; val b = l[i]?.takeIf { it.width == w && it.height == h && !it.isRecycled } ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { l[i] = it }; return v.getBitmap(b) } }

@Composable
internal fun CamWatch(x: CamX, s: CamSight, e: CameraEngine, view: () -> TextureView?, mode: CamMode, front: Boolean, idle: Boolean, recording: Boolean, palm: () -> Unit) {
    val hand by rememberUpdatedState(palm); val cups = remember { CamCups() }
    val photo = mode == CamMode.PHOTO
    val codes = x.codes && idle && (photo || mode == CamMode.PRO) && !front; val pages = x.docs && idle && photo && !front; val hands = x.palm && idle && front && !mode.video
    val framing = x.framing && mode == CamMode.VIDEO; val guide = x.guide && idle && photo; val smart = x.smart && idle && photo
    if (!codes) LaunchedEffect(Unit) { s.code = null }
    if (!pages) LaunchedEffect(Unit) { s.page = null }
    if (!guide) LaunchedEffect(Unit) { s.best = null }
    LaunchedEffect(framing, front, mode) { if (!framing) return@LaunchedEffect
        var f = android.graphics.RectF(0f, 0f, 1f, 1f)
        try { while (isActive) {
            delay(350); val b = view()?.let { cups.of(it, 0, 240, 426) } ?: continue
            val all = withContext(Dispatchers.Default) { faces(b) }
            // everybody, with room around them; nobody: slowly back to all of it
            val want = if (all.isEmpty()) android.graphics.RectF(0f, 0f, 1f, 1f) else {
                val l = all.minOf { it.first.x - it.second * 2.4f }; val r = all.maxOf { it.first.x + it.second * 2.4f }; val t = all.minOf { it.first.y - it.second * 2.2f }; val d = all.maxOf { it.first.y + it.second * 4.5f }
                val k = maxOf((r - l) / 240f, (d - t) / 426f).coerceIn(.45f, 1f); val cx = ((l + r) / 480f).coerceIn(k / 2, 1 - k / 2); val cy = ((t + d) / 852f).coerceIn(k / 2, 1 - k / 2)
                // the preview is upright, the sensor lies on its side
                val sx = if (front) 1 - cy else cy; val sy = 1 - cx
                android.graphics.RectF(sx - k / 2, sy - k / 2, sx + k / 2, sy + k / 2)
            }
            f = android.graphics.RectF(f.left + (want.left - f.left) * .22f, f.top + (want.top - f.top) * .22f, f.right + (want.right - f.right) * .22f, f.bottom + (want.bottom - f.bottom) * .22f); e.framing(f)
        } } finally { e.framing(null) }
    }
    LaunchedEffect(s.tracker) { val t = s.tracker ?: return@LaunchedEffect
        var n = 0
        while (isActive) {
            val b = view()?.let { cups.of(it, 1, 108, (108f * it.height / it.width.coerceAtLeast(1)).toInt().coerceIn(80, 240)) }
            if (b != null) {
                if (!withContext(Dispatchers.Default) { t.step(b) }) { s.tracker = null; s.box = null; e.follow(null); return@LaunchedEffect }
                s.box = Offset(t.x, t.y)
                if (n++ % 5 == 0) { if (front) e.follow(1 - t.y, 1 - t.x) else e.follow(t.y, 1 - t.x) }
            }
            delay(60)
        }
    }
    val any = codes || pages || hands || guide || smart
    LaunchedEffect(any, codes, pages, hands, guide, smart) { if (!any) return@LaunchedEffect
        var n = 0; var miss = 0; var held = 0; var seen: FloatArray? = null
        while (isActive) {
            delay(260); n++
            val v = view() ?: continue; val ar = v.height.toFloat() / v.width.coerceAtLeast(1)
            if (smart) s.dark = e.autoIso.toDouble() * e.autoExp / 1e6 > 26_000
            if (codes && n % 2 == 0) {
                val b = cups.of(v, 3, 560, (560 * ar).toInt().coerceIn(300, 1200))
                val t = b?.let { withContext(Dispatchers.Default) { CamCode.read(it) } }
                if (t != null) { miss = 0; if (t != s.shut && s.code?.raw != t) s.code = CamCode.of(t) } else if (++miss > 8) { s.code = null; if (miss > 24) s.shut = "" }
            }
            if (pages && n % 3 == 0) {
                val b = cups.of(v, 4, 400, (400 * ar).toInt().coerceIn(400, 900))
                val q = b?.let { withContext(Dispatchers.Default) { runCatching { com.umutk.pulse.docScanCorners(it) }.getOrNull()?.let { c -> FloatArray(8) { i -> c[i] / if (i % 2 == 0) it.width else it.height } } } }
                    // a page fills a good part of the picture and is not the picture itself
                    ?.takeIf { c -> var a = 0f; for (i in 0..3) { val j = (i + 1) % 4; a += c[i * 2] * c[j * 2 + 1] - c[j * 2] * c[i * 2 + 1] }; abs(a) / 2 in .16f..0.93f && s.code == null }
                // seen twice in the same place: a page, not a passing edge
                val still = q != null && seen != null && q.indices.all { abs(q[it] - seen!![it]) < .06f }
                seen = q; s.page = if (still) q else if (q == null) null else s.page
            }
            if (hands && n % 2 == 0) {
                val b = cups.of(v, 5, 120, (120 * ar).toInt().coerceIn(80, 260))
                if (b != null && withContext(Dispatchers.Default) { CamPalm.seen(b) }) { if (++held == 2) hand() } else held = 0
            }
            if (guide && n % 3 == 1) {
                val b = cups.of(v, 6, 240, (240 * ar).toInt().coerceIn(160, 520))
                val f = b?.let { withContext(Dispatchers.Default) { faces(it) } }.orEmpty().maxByOrNull { it.second }
                s.best = f?.let { (p, d) ->
                    val at = Offset(p.x / b!!.width, (p.y + d * .3f) / b.height)
                    // one person stands well on a third of the width, the eyes on the upper third
                    val to = Offset(listOf(1f / 3, .5f, 2f / 3).minByOrNull { abs(it - at.x) }!!, 1f / 3); at to to
                }
            }
        }
    }
}

private fun faces(b: Bitmap): List<Pair<android.graphics.PointF, Float>> = runCatching {
    val w = b.width and 1.inv(); val g = Bitmap.createBitmap(b, 0, 0, w, b.height).copy(Bitmap.Config.RGB_565, false)
    val a = arrayOfNulls<android.media.FaceDetector.Face>(5); val n = android.media.FaceDetector(w, b.height, 5).findFaces(g, a)
    a.take(n).filterNotNull().filter { it.confidence() > .35f }.map { android.graphics.PointF().also(it::getMidPoint) to it.eyesDistance() }
}.getOrDefault(emptyList())

/** The followed thing's brackets and the guide's two circles, which join when the picture sits well. */
@Composable
internal fun CamMarks(s: CamSight) {
    val b = s.box; val g = s.best
    if (b == null && g == null) return
    Canvas(Modifier.fillMaxSize()) {
        if (b != null) { val r = size.width * .09f; val c = Offset(b.x * size.width, b.y * size.height); val l = r * .5f; val w = 2.5.dp.toPx()
            for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) { val p = Offset(c.x + sx * r, c.y + sy * r); drawLine(CamYellow, p, p - Offset(sx * l, 0f), w); drawLine(CamYellow, p, p - Offset(0f, sy * l), w) } }
        if (g != null) { val a = Offset(g.first.x * size.width, g.first.y * size.height); val t = Offset(g.second.x * size.width, g.second.y * size.height); val near = (a - t).getDistance() < size.width * .05f
            val c = if (near) CamYellow else Color.White; drawCircle(c, 15.dp.toPx(), t, style = Stroke(2.dp.toPx())); drawCircle(c, 6.dp.toPx(), if (near) t else a)
            if (!near) drawLine(c.copy(alpha = .5f), a, t, 1.dp.toPx()) }
    }
}

/** The microphone's loudness, as two rows of bars. */
@Composable
internal fun CamLoud(level: () -> Float, modifier: Modifier) {
    var v by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (isActive) { val n = kotlin.math.sqrt(level().coerceIn(0f, 1f)); v = if (n > v) n else v * .82f + n * .18f; delay(60) } }
    Row(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x66000000)).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CamIcon("mic", Color.White, 14.dp); Spacer(Modifier.width(6.dp))
        Canvas(Modifier.width(90.dp).height(8.dp)) { val n = 18; val w = size.width / n; for (i in 0 until n) drawRect(if (i / n.toFloat() >= v) Color.White.copy(alpha = .25f) else if (i > 15) CamRed else if (i > 12) CamYellow else Color(0xFF4CD964), Offset(i * w, 0f), Size(w * .66f, size.height)) }
    }
}

/** The filters: the built-in ones, the person's own, and how each is laid on. */
@Composable
internal fun CamFilterSheet(all: List<CamFilter>, at: Int, own: Int, tune: FilterTune, sample: Bitmap?, pick: (Int) -> Unit, set: (FilterTune) -> Unit, add: () -> Unit, remove: (Int) -> Unit) {
    var part by remember { mutableIntStateOf(0) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        all.forEachIndexed { i, f ->
            val on = at == i; val k by animateFloatAsState(if (on) 1f else .9f, spring(dampingRatio = .6f), label = "f")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(66.dp).graphicsLayer { scaleX = k; scaleY = k }.clip(RoundedCornerShape(14.dp)).border(2.dp, if (on) CamYellow else Color.Transparent, RoundedCornerShape(14.dp)).background(Color(0xFF333333)).clickable { pick(i) }) {
                    sample?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = f.m?.let { m -> ColorFilter.colorMatrix(ColorMatrix(m.array)) }) }
                    if (on && i >= all.size - own) Box(Modifier.align(Alignment.TopEnd).size(26.dp).clip(CircleShape).background(Color(0xAA000000)).clickable { remove(i - (all.size - own)) }, contentAlignment = Alignment.Center) { CamIcon("bin", Color.White, 15.dp) }
                }
                Text(f.label, color = if (on) CamYellow else Color.White, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Box(Modifier.size(66.dp).graphicsLayer { scaleX = .9f; scaleY = .9f }.clip(RoundedCornerShape(14.dp)).background(Color(0x33FFFFFF)).clickable { add() }, contentAlignment = Alignment.Center) { CamIcon("add", Color.White, 26.dp) }
    }
    val names = listOf(tr("Strength", "Güç"), tr("Contrast", "Kontrast"), tr("Colour", "Renk"), tr("Warmth", "Sıcaklık"), tr("Grain", "Gren"))
    val v = when (part) { 0 -> tune.strength; 1 -> tune.contrast; 2 -> tune.sat; 3 -> tune.warm; else -> tune.grain }
    Row(Modifier.padding(top = 14.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { names.forEachIndexed { i, n -> CamChip(n, part == i) { part = i } } }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { PSlider(v, { n -> set(when (part) { 0 -> tune.copy(strength = n); 1 -> tune.copy(contrast = n); 2 -> tune.copy(sat = n); 3 -> tune.copy(warm = n); else -> tune.copy(grain = n) }) }, if (part == 0 || part == 4) 0f..1f else -1f..1f) {} }
        Text("${(v * 100).roundToInt()}", color = Color.White, fontSize = 13.sp, modifier = Modifier.width(44.dp).padding(start = 10.dp))
    }
}

@Composable
internal fun CamBeautySheet(b: Beauty, set: (Beauty) -> Unit) {
    val names = listOf(tr("Smoothness", "Pürüzsüzlük"), tr("Tone", "Ton"), tr("Eyes", "Gözler"), tr("Jawline", "Çene hattı")); val v = listOf(b.smooth, b.tone, b.eyes, b.jaw)
    names.forEachIndexed { i, n -> Row(verticalAlignment = Alignment.CenterVertically) {
        Text(n, color = Color.White, fontSize = 14.sp, modifier = Modifier.width(104.dp))
        Box(Modifier.weight(1f)) { PSlider(v[i].toFloat(), { f -> val k = f.roundToInt(); set(when (i) { 0 -> b.copy(smooth = k); 1 -> b.copy(tone = k); 2 -> b.copy(eyes = k); else -> b.copy(jaw = k) }) }, 0f..8f) {} }
        Text("${v[i]}", color = if (v[i] > 0) CamYellow else Color.White, fontSize = 13.sp, modifier = Modifier.width(26.dp).padding(start = 10.dp))
    } }
}

@Composable
internal fun CamChip(label: String, on: Boolean, click: () -> Unit) = Text(label, color = if (on) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) CamYellow else Color(0x33FFFFFF)).clickable { click() }.padding(horizontal = 12.dp, vertical = 6.dp))

/** A second shutter that is dragged anywhere. */
@Composable
internal fun CamFloat(x: CamX, video: Boolean, click: () -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); var p by remember { mutableStateOf(Offset(x.floatX / 1000f, x.floatY / 1000f)) }
        Box(Modifier.offset { IntOffset((p.x * w - 30.dp.toPx()).roundToInt(), (p.y * h - 30.dp.toPx()).roundToInt()) }.size(60.dp).pointerInput(Unit) {
            detectDragGestures(onDragEnd = { x.floatX = (p.x * 1000).toInt(); x.floatY = (p.y * 1000).toInt() }) { c, d -> c.consume(); p = Offset((p.x + d.x / w).coerceIn(.08f, .92f), (p.y + d.y / h).coerceIn(.08f, .92f)) }
        }.clip(CircleShape).background(Color(0x33000000)).border(3.dp, Color.White, CircleShape).clickable { click() }.padding(9.dp).clip(CircleShape).background((if (video) CamRed else Color.White).copy(alpha = .75f)))
    }
}

/** Dual recording, on a screen of its own: both cameras live, the small one dragged about, a tap on it changes places. */
@Composable
internal fun CamDual(x: CamX, cams: List<CamInfo>, deviceDeg: Int, mirror: Boolean, hevc: Boolean, sound: Boolean, clicks: Boolean, saved: (android.net.Uri?, Bitmap?) -> Unit, running: (Boolean) -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val turn = camTurn(deviceDeg)
    val pairs = remember(cams) { DualCam.pairs(ctx, cams) }
    val pair = pairs.getOrNull(x.dualPair) ?: pairs.firstOrNull()
    var fail by remember { mutableStateOf(pair == null) }; var rec by remember { mutableStateOf(false) }; var shot by remember { mutableStateOf(false) }; var t0 by remember { mutableStateOf(0L) }
    var dual by remember { mutableStateOf<DualCam?>(null) }; var tex by remember { mutableStateOf<Triple<SurfaceTexture, Int, Int>?>(null) }
    var pip by remember { mutableStateOf(Offset(.76f, .2f)) }; var swap by remember { mutableStateOf(false) }
    DisposableEffect(tex, pair) {
        val t = tex; val p = pair
        // the other session lets go of its camera first
        val job = if (t != null && p != null) scope.launch { delay(350); fail = false; dual = DualCam(ctx).also { d -> d.layout = x.dualLayout; d.mirror = mirror; d.swap = swap; d.px = pip.x; d.py = pip.y; d.start(p.first, p.second, t.first, t.second, t.third) { scope.launch { fail = true } } } } else null
        onDispose { job?.cancel(); dual?.release(); dual = null }
    }
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Box(Modifier.aspectRatio(9f / 16f, true).clip(RoundedCornerShape(18.dp)).pointerInput(Unit) {
            awaitEachGesture {
                val d = awaitFirstDown(); val at = Offset(d.position.x / size.width, d.position.y / size.height)
                val on = x.dualLayout == DualCam.PIP && abs(at.x - pip.x) < .17f && abs(at.y - pip.y) < .17f; var moved = false
                while (true) { val c = awaitPointerEvent().changes.firstOrNull { it.id == d.id } ?: break
                    val n = Offset(c.position.x / size.width, c.position.y / size.height)
                    if (!moved && (c.position - d.position).getDistance() > viewConfiguration.touchSlop) moved = true
                    if (on && moved) { pip = Offset(n.x.coerceIn(.19f, .81f), n.y.coerceIn(.18f, .82f)); dual?.px = pip.x; dual?.py = pip.y }
                    if (!c.pressed) { if (!moved && (on || x.dualLayout == DualCam.SPLIT)) { swap = !swap; dual?.swap = swap }; break } }
            }
        }) {
            AndroidView({ c -> TextureView(c).apply { surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int) { tex = Triple(s, w, h) }
                override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) { tex = Triple(s, w, h) }
                override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean { tex = null; return false }
                override fun onSurfaceTextureUpdated(s: SurfaceTexture) {}
            } } }, Modifier.fillMaxSize())
            if (fail) Text(tr("This phone can't open two cameras at once", "Bu telefon iki kamerayı birden açamıyor"), color = Color.White, fontSize = 15.sp, modifier = Modifier.align(Alignment.Center).padding(24.dp))
            if (rec) { val s by androidx.compose.runtime.produceState(0L, t0) { while (true) { value = (System.currentTimeMillis() - t0) / 1000; delay(300) } }
                Text("● ${s / 60}:${"%02d".format(s % 60)}", color = CamRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xAA000000)).padding(horizontal = 12.dp, vertical = 4.dp))
                if (x.meterSound) CamLoud({ dual?.loudness() ?: 0f }, Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)) }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (!rec) Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0x99000000)).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("pip" to DualCam.PIP, "split" to DualCam.SPLIT, "one" to DualCam.SINGLE).forEach { (i, l) -> CamButton(i, x.dualLayout == l, turn) { x.dualLayout = l; dual?.layout = l } }
                CamButton("swap", false, turn) { swap = !swap; dual?.swap = swap }
                CamButton("copy", x.dualApart, turn) { x.dualApart = !x.dualApart }
                if (pairs.size > 1) CamButton("flip", false, turn) { x.dualPair = (pairs.indexOf(pair) + 1) % pairs.size }
            }
            Spacer(Modifier.height(10.dp))
            // both at once: the round white one takes a picture of the two together, the red one records them
            if (!fail) Row(Modifier.fillMaxWidth().padding(horizontal = 34.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(46.dp).clip(CircleShape).border(3.dp, Color.White, CircleShape).padding(6.dp).clip(CircleShape).background(Color.White).clickable(enabled = !shot) {
                    shot = true; if (clicks) runCatching { android.media.MediaActionSound().play(android.media.MediaActionSound.SHUTTER_CLICK) }
                    dual?.photo(x.dualApart, deviceDeg) { u, b -> scope.launch { shot = false; saved(u, b) } } ?: run { shot = false } }) }
            CamShutter(true, rec, false, 0, false, x.haptic, act = ShutterDo({
                val d = dual
                if (d != null) if (!rec) d.record(x.dualApart, sound, hevc, (360 - deviceDeg) % 360) { ok -> scope.launch { rec = ok; running(ok); t0 = System.currentTimeMillis() } }
                else { rec = false; d.stop { u -> scope.launch { running(false); saved(u, null) } } }
            }, {}, {}, {}, {})); Spacer(Modifier.size(54.dp)) }
        }
    }
}

/** The quick settings: a small pill with three dots that grows to the left into a row of its own, and shrinks back. */
@Composable
internal fun CamBar(open: Boolean, set: (Boolean) -> Unit, turn: Float, modifier: Modifier, items: @Composable () -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth().height(46.dp), contentAlignment = Alignment.CenterEnd) {
        val w by animateDpAsState(if (open) maxWidth else 36.dp, tween(400, easing = androidx.compose.animation.core.CubicBezierEasing(.22f, .25f, 0f, 1f)), label = "w")
        Row(Modifier.width(w).height(46.dp).clip(RoundedCornerShape(25.dp)).background(Color(if (open) 0xCC1C1C1E else 0x40000000)), verticalAlignment = Alignment.CenterVertically) {
            if (w > 60.dp) Row(Modifier.weight(1f).graphicsLayer { alpha = ((w - 60.dp) / 160.dp).coerceIn(0f, 1f) }.horizontalScroll(rememberScrollState()).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) { items() }
            Box(Modifier.width(36.dp).height(46.dp).clickable(remember { MutableInteractionSource() }, null) { set(!open) }, contentAlignment = Alignment.Center) {
                val k by animateFloatAsState(if (open) 1f else 0f, tween(300), label = "x")
                Canvas(Modifier.size(18.dp)) {
                    // the dots draw out into a cross
                    val r = 1.9.dp.toPx(); val c = center
                    for (i in -1..1) drawCircle(Color.White.copy(alpha = 1f - k), r, Offset(c.x, c.y + i * 6.dp.toPx() * (1 - k)))
                    val l = size.width * .36f * k
                    if (k > 0f) { drawLine(Color.White, c - Offset(l, l), c + Offset(l, l), 1.8.dp.toPx()); drawLine(Color.White, c + Offset(l, -l), c + Offset(-l, l), 1.8.dp.toPx()) }
                }
            }
        }
    }
}

@Composable
internal fun CamWord(t: String, on: Boolean, turn: Float, click: () -> Unit) = Box(Modifier.size(44.dp, 40.dp).clip(CircleShape).clickable { click() }, contentAlignment = Alignment.Center) {
    Text(t, color = if (on) CamYellow else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.graphicsLayer { rotationZ = turn }) }

/** The watermark's own words. */
@Composable
internal fun CamText(v: String, set: (String) -> Unit) {
    var t by remember { mutableStateOf(v) }
    androidx.compose.foundation.text.BasicTextField(t, { t = it.take(40); set(t) }, Modifier.width(180.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x22888888)).padding(horizontal = 12.dp, vertical = 9.dp), singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(Color(0xFF8AB4F8), 15.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(0xFF8AB4F8)))
}

/** Writes the watermark into the picture: the phone's name in bold, then the date and the person's words. */
internal fun camMark(out: Bitmap, x: CamX) {
    val u = minOf(out.width, out.height) / 30f; val c = android.graphics.Canvas(out)
    val big = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = u * 1.25f; typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD); setShadowLayer(u * .2f, 0f, 0f, 0x99000000.toInt()) }
    val small = android.graphics.Paint(big).apply { textSize = u * .85f; typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL) }
    val lines = listOfNotNull(if (x.markModel) android.os.Build.MODEL to big else null, x.markText.takeIf { it.isNotBlank() }?.let { it to small },
        if (x.markDate) java.text.SimpleDateFormat("d MMM yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date()) to small else null).ifEmpty { listOf("Pulse" to big) }
    val align = when (x.markPlace) { 1 -> android.graphics.Paint.Align.CENTER; 2 -> android.graphics.Paint.Align.RIGHT; else -> android.graphics.Paint.Align.LEFT }
    val px = when (x.markPlace) { 1 -> out.width / 2f; 2 -> out.width - u * 1.4f; else -> u * 1.4f }
    var y = if (x.markPlace == 3) u * 1.2f else out.height - u * 1.2f - lines.sumOf { (it.second.textSize * 1.3f).toDouble() }.toFloat()
    lines.forEach { (t, p) -> p.textAlign = align; y += p.textSize * 1.3f; c.drawText(t, px, y - p.textSize * .3f, p) }
}
