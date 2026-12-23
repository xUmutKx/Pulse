package com.umutk.pulse.extras.video

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.bevel
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * A-B repeat: the part between [a] and [b] plays again and again. It runs on the player itself, so it goes on in the mini window and in
 * the background, and ends with the video it was set for.
 */
internal object AbLoop {
    var a by mutableLongStateOf(0L)
        private set
    var b by mutableLongStateOf(0L)
        private set
    var on by mutableStateOf(false)
        private set
    private var player: ExoPlayer? = null
    private var media = ""
    private val handler = Handler(Looper.getMainLooper())
    private val tick: Runnable = object : Runnable {
        override fun run() {
            val p = player ?: return
            if (!on) return
            if (p.playbackState == Player.STATE_IDLE || p.currentMediaItem?.mediaId.orEmpty() != media) { stop(); return }
            val at = p.currentPosition
            // only when B is crossed: a jump far past it by hand is left alone
            if ((at >= b && at < b + 2000) || (p.playbackState == Player.STATE_ENDED && at >= a)) p.seekTo(a)
            handler.postDelayed(this, 30)
        }
    }

    /** The points chosen for the video [p] plays; they are dropped for another video. */
    fun belongsTo(p: ExoPlayer) = player === p && p.currentMediaItem?.mediaId.orEmpty() == media

    fun set(p: ExoPlayer, from: Long, to: Long) {
        if (!belongsTo(p)) { stop(); player = p; media = p.currentMediaItem?.mediaId.orEmpty() }
        val end = p.duration.takeIf { it > 0 }?.let { it - 100 } ?: Long.MAX_VALUE
        a = from.coerceIn(0L, (end - 200).coerceAtLeast(0L))
        b = to.coerceIn(a + 200, end.coerceAtLeast(a + 200))
    }

    fun run(p: ExoPlayer, loop: Boolean) {
        if (!loop) { stop(); return }
        if (!belongsTo(p) || b <= a) return
        p.setSeekParameters(SeekParameters.EXACT)
        on = true
        if (p.currentPosition < a || p.currentPosition >= b) p.seekTo(a)
        handler.removeCallbacks(tick); handler.post(tick)
    }

    fun stop() {
        handler.removeCallbacks(tick)
        on = false
    }

    fun clear() { stop(); a = 0L; b = 0L; player = null; media = "" }
}

/** m:ss.t */
private fun fine(ms: Long) = clock(ms) + "." + (ms.coerceAtLeast(0) % 1000 / 100)

/**
 * The panel that picks the two points: a bar with two handles (the picture follows the handle), steps of 1 s and 0.1 s for each point,
 * "here" for the moment on screen, a zoomed bar for fine work and a preview. It stays at the foot so the video is in sight.
 */
@Composable
internal fun AbPanel(player: ExoPlayer, modifier: Modifier = Modifier, onClose: () -> Unit) {
    var dur by remember { mutableLongStateOf(player.duration.coerceAtLeast(0L)) }
    var pos by remember { mutableLongStateOf(player.currentPosition) }
    var zoom by remember { mutableStateOf(false) }
    var lo by remember { mutableLongStateOf(0L) }
    var hi by remember { mutableLongStateOf(1L) }
    var dragging by remember { mutableStateOf(false) }
    fun frame() {
        val d = dur.coerceAtLeast(1L)
        if (!zoom) { lo = 0L; hi = d; return }
        val pad = ((AbLoop.b - AbLoop.a) / 2).coerceAtLeast(5_000L)
        lo = (AbLoop.a - pad).coerceAtLeast(0L); hi = (AbLoop.b + pad).coerceAtMost(d).coerceAtLeast(lo + 1)
    }
    LaunchedEffect(player) {
        if (!AbLoop.belongsTo(player) || AbLoop.b <= AbLoop.a) AbLoop.set(player, player.currentPosition, player.currentPosition + 10_000L)
        while (true) {
            pos = player.currentPosition
            val d = player.duration.coerceAtLeast(0L)
            if (d != dur) { dur = d; frame() }
            delay(100)
        }
    }
    LaunchedEffect(zoom) { frame() }
    // shows the picture of a point: A is held still on its frame, before B the last second and a half plays up to it
    fun show(isA: Boolean) {
        player.setSeekParameters(SeekParameters.EXACT)
        if (AbLoop.on) { player.seekTo(if (isA) AbLoop.a else (AbLoop.b - 1500).coerceAtLeast(AbLoop.a)); player.play() }
        else { player.pause(); player.seekTo(if (isA) AbLoop.a else AbLoop.b) }
    }
    fun nudge(isA: Boolean, by: Long) {
        if (isA) AbLoop.set(player, (AbLoop.a + by).coerceAtMost(AbLoop.b - 200), AbLoop.b) else AbLoop.set(player, AbLoop.a, AbLoop.b + by)
        frame(); show(isA)
    }
    val shape = RoundedCornerShape(if (T.bevel) 0.dp else T.radius.coerceAtMost(16.dp))
    val maxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * .62f).dp
    Column(
        modifier.fillMaxWidth().background(T.panel.copy(alpha = .96f), shape).then(if (T.bevel) Modifier.bevel(true) else Modifier.border(1.dp, T.line, shape))
            .pointerInput(Unit) { detectTapGestures {} }.heightIn(max = maxH).verticalScroll(rememberScrollState()).padding(12.dp),
    ) {
        val accent = Look.accent.copy(alpha = 1f)
        val line = T.line
        val mark = T.text
        val lowNow by rememberUpdatedState(lo)
        val highNow by rememberUpdatedState(hi)
        Canvas(Modifier.fillMaxWidth().height(44.dp).pointerInput(player) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                val span = (highNow - lowNow).coerceAtLeast(1L)
                val from = lowNow
                fun at(x: Float) = from + ((x / size.width).coerceIn(0f, 1f) * span).toLong()
                val first = at(down.position.x)
                // the nearer handle is taken
                val isA = abs(first - AbLoop.a) <= abs(first - AbLoop.b)
                dragging = true
                val wasOn = AbLoop.on
                AbLoop.stop()
                player.setSeekParameters(SeekParameters.EXACT)
                player.pause()
                var lastSeek = 0L
                fun move(x: Float) {
                    val t = at(x)
                    if (isA) AbLoop.set(player, t.coerceAtMost(AbLoop.b - 200), AbLoop.b) else AbLoop.set(player, AbLoop.a, t)
                    val now = android.os.SystemClock.uptimeMillis()
                    if (now - lastSeek > 120) { lastSeek = now; player.seekTo(if (isA) AbLoop.a else AbLoop.b) }
                }
                move(down.position.x)
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!c.pressed) break
                    c.consume(); move(c.position.x)
                }
                dragging = false
                frame()
                if (wasOn) { AbLoop.run(player, true); show(isA) } else player.seekTo(if (isA) AbLoop.a else AbLoop.b)
            }
        }) {
            val w = size.width; val cy = size.height / 2
            val span = (hi - lo).coerceAtLeast(1L).toFloat()
            fun x(t: Long) = ((t - lo) / span).coerceIn(0f, 1f) * w
            drawRoundRect(line, Offset(0f, cy - 3.dp.toPx()), Size(w, 6.dp.toPx()), CornerRadius(3.dp.toPx()))
            drawRect(accent, Offset(x(AbLoop.a), cy - 3.dp.toPx()), Size((x(AbLoop.b) - x(AbLoop.a)).coerceAtLeast(0f), 6.dp.toPx()))
            drawRect(mark, Offset(x(pos) - 1.dp.toPx(), cy - 8.dp.toPx()), Size(2.dp.toPx(), 16.dp.toPx()))
            // A hangs to the left of its point and B to the right, so they can be told apart and grabbed when close
            drawRoundRect(accent, Offset((x(AbLoop.a) - 14.dp.toPx()).coerceAtLeast(0f), cy - 17.dp.toPx()), Size(14.dp.toPx(), 34.dp.toPx()), CornerRadius(if (T.bevel) 0f else 5.dp.toPx()))
            drawRoundRect(accent, Offset(x(AbLoop.b).coerceAtMost(w - 14.dp.toPx()), cy - 17.dp.toPx()), Size(14.dp.toPx(), 34.dp.toPx()), CornerRadius(if (T.bevel) 0f else 5.dp.toPx()))
        }
        listOf(true, false).forEach { isA ->
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text((if (isA) "A  " else "B  ") + fine(if (isA) AbLoop.a else AbLoop.b), Modifier.width(92.dp), color = T.text, fontSize = 14.sp)
                PButton("-1s", compact = true) { nudge(isA, -1000) }
                PButton("-0.1", compact = true) { nudge(isA, -100) }
                PButton("+0.1", compact = true) { nudge(isA, 100) }
                PButton("+1s", compact = true) { nudge(isA, 1000) }
                PButton(tr("Here", "Burası"), compact = true) {
                    val here = player.currentPosition
                    if (isA) AbLoop.set(player, here, maxOf(AbLoop.b, here + 1000)) else AbLoop.set(player, minOf(AbLoop.a, (here - 1000).coerceAtLeast(0L)), here)
                    frame()
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("restore", T.text, 20.dp); Spacer(Modifier.width(8.dp))
            Text(tr("Repeat", "Tekrarla"), color = T.text, fontSize = 14.sp); Spacer(Modifier.width(8.dp))
            PSwitch(AbLoop.on, { AbLoop.run(player, it); if (it) player.play() })
            Spacer(Modifier.width(16.dp))
            PIcon("search", T.text, 20.dp); Spacer(Modifier.width(8.dp))
            PSwitch(zoom, { zoom = it })
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Preview", "Önizle"), Modifier.weight(1f), compact = true) { AbLoop.run(player, true); player.seekTo(AbLoop.a); player.play() }
            PButton(tr("Clear", "Temizle"), Modifier.weight(1f), compact = true) { AbLoop.clear(); onClose() }
            PButton(tr("Done", "Tamam"), Modifier.weight(1f), compact = true) { onClose() }
        }
    }
}
