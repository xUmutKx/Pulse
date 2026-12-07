package com.umutk.pulse.features

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr

/** The screen tests: each one fills the whole screen; a tap shows its next pattern, the back key leaves. */
private enum class ScreenTest(val en: String, val trName: String, val enSub: String, val trSub: String, val icon: String) {
    DEAD("Dead pixel", "Ölü piksel", "Solid colours", "Düz renkler", "fullscreen"),
    TOUCH("Touch screen", "Dokunmatik", "Dead zones", "Ölü bölgeler", "touch"),
    MULTI("Multi-touch", "Çoklu dokunma", "Fingers at once", "Aynı anda parmak", "pointer"),
    COLOR("Colour accuracy", "Renk doğruluğu", "Gradients, SMPTE bars", "Geçişler, SMPTE çubukları", "palette"),
    UNIFORM("Uniformity", "Tekdüzelik", "Backlight bleed", "Arka ışık sızması", "light"),
    CONTRAST("Contrast", "Kontrast", "Checkerboard, stripes", "Dama, çizgiler", "scale"),
    GRID("Grid lines", "Izgara", "Distortion", "Bozulma", "fullscreen"),
    RESPONSE("Response time", "Tepki süresi", "Ghosting", "Gölgelenme", "motion"),
    BRIGHT("Brightness", "Parlaklık", "0-100% steps", "%0-100 basamaklar", "light"),
    BURN("Burn-in", "Yanma", "Retention patterns", "İz kalma desenleri", "flash"),
}

@Composable
internal fun ScreenTestTool() {
    var running by remember { mutableStateOf<ScreenTest?>(null) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ScreenTest.entries.forEach { t ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(T.panel).clickable { running = t }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PIcon(t.icon, T.accent, 22.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr(t.en, t.trName), color = T.text, fontSize = 15.sp)
                    Text(tr(t.enSub, t.trSub), color = T.sub, fontSize = 12.sp)
                }
            }
        }
    }
    running?.let { t ->
        Dialog(onDismissRequest = { running = null }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            // the test fills the whole glass: the status bar, the camera cut-out and the corners too (the bars are hidden, the window reaches past them)
            val view = androidx.compose.ui.platform.LocalView.current
            androidx.compose.runtime.DisposableEffect(view) {
                val w = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
                if (w != null) {
                    androidx.core.view.WindowCompat.setDecorFitsSystemWindows(w, false)
                    w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                    w.addFlags(android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN or android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    w.setDimAmount(0f)
                    w.statusBarColor = android.graphics.Color.TRANSPARENT; w.navigationBarColor = android.graphics.Color.TRANSPARENT
                    if (android.os.Build.VERSION.SDK_INT >= 28) w.attributes = w.attributes.apply {
                        layoutInDisplayCutoutMode = if (android.os.Build.VERSION.SDK_INT >= 30) android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS else android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                    androidx.core.view.WindowInsetsControllerCompat(w, w.decorView).apply {
                        systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                    }
                }
                onDispose { }
            }
            Box(Modifier.fillMaxSize().background(Color.Black)) { RunTest(t) }
        }
    }
}

private val SOLIDS = listOf(Color.Black, Color.White, Color.Red, Color(0xFF00FF00), Color.Blue, Color(0xFF808080), Color.Cyan, Color.Magenta, Color.Yellow)

@Composable
private fun RunTest(t: ScreenTest) {
    var step by remember { mutableIntStateOf(0) }
    val tapNext = Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { step++ }
    when (t) {
        ScreenTest.DEAD -> Box(tapNext.background(SOLIDS[step % SOLIDS.size]))
        ScreenTest.TOUCH -> TouchGrid()
        ScreenTest.MULTI -> MultiTouch()
        ScreenTest.COLOR -> Canvas(tapNext) {
            if (step % 2 == 0) {
                val rows = listOf(Color.Red, Color(0xFF00FF00), Color.Blue, Color.White)
                val h = size.height / rows.size
                rows.forEachIndexed { i, c -> drawRect(Brush.horizontalGradient(listOf(Color.Black, c)), Offset(0f, i * h), Size(size.width, h)) }
            } else {
                // SMPTE colour bars: seven bars, then the small reverse row and the bottom blacks
                val top = listOf(0xFFC0C0C0, 0xFFC0C000, 0xFF00C0C0, 0xFF00C000, 0xFFC000C0, 0xFFC00000, 0xFF0000C0)
                val mid = listOf(0xFF0000C0, 0xFF131313, 0xFFC000C0, 0xFF131313, 0xFF00C0C0, 0xFF131313, 0xFFC0C0C0)
                val w = size.width / 7f
                top.forEachIndexed { i, c -> drawRect(Color(c), Offset(i * w, 0f), Size(w + 1f, size.height * .67f)) }
                mid.forEachIndexed { i, c -> drawRect(Color(c), Offset(i * w, size.height * .67f), Size(w + 1f, size.height * .08f)) }
                val low = listOf(0xFF00214C, 0xFFFFFFFF, 0xFF32006A, 0xFF131313, 0xFF090909, 0xFF131313, 0xFF1D1D1D)
                low.forEachIndexed { i, c -> drawRect(Color(c), Offset(i * w, size.height * .75f), Size(w + 1f, size.height * .25f)) }
            }
        }
        ScreenTest.UNIFORM -> {
            val levels = listOf(.05f, .1f, .25f, .5f, .75f, 1f)
            val l = levels[step % levels.size]
            Box(tapNext.background(Color(l, l, l)))
        }
        ScreenTest.CONTRAST -> Canvas(tapNext) {
            val cell = listOf(1f, 2f, 8f, 32f)[(step / 2) % 4]
            if (step % 2 == 0) {
                var y = 0f; var r = 0
                while (y < size.height) { var x = if (r % 2 == 0) 0f else cell; while (x < size.width) { drawRect(Color.White, Offset(x, y), Size(cell, cell)); x += cell * 2 }; y += cell; r++ }
            } else {
                var x = 0f; while (x < size.width) { drawRect(Color.White, Offset(x, 0f), Size(cell, size.height)); x += cell * 2 }
            }
        }
        ScreenTest.GRID -> Canvas(tapNext) {
            val g = listOf(20f, 50f, 100f)[step % 3]
            var x = 0f; while (x <= size.width) { drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 1f); x += g }
            var y = 0f; while (y <= size.height) { drawLine(Color.White, Offset(0f, y), Offset(size.width, y), 1f); y += g }
            val c = Offset(size.width / 2, size.height / 2)
            drawLine(Color.Red, Offset(0f, c.y), Offset(size.width, c.y), 3f); drawLine(Color.Red, Offset(c.x, 0f), Offset(c.x, size.height), 3f)
            for (k in 1..4) drawCircle(Color.Cyan, radius = minOf(size.width, size.height) * k / 9f, center = c, style = Stroke(2f))
        }
        ScreenTest.RESPONSE -> {
            var tNs by remember { mutableStateOf(0L) }
            LaunchedEffect(Unit) { while (true) withFrameNanos { tNs = it } }
            val speed = listOf(.5f, 1f, 2f)[step % 3]
            Canvas(tapNext) {
                val period = size.width * 2
                val p = ((tNs / 1_000_000L) * speed) % period
                val x = if (p < size.width) p else period - p
                for (row in 0 until 3) {
                    val y = size.height * (row + 1) / 4f
                    drawRect(listOf(Color.White, Color(0xFF808080), Color(0xFF00FF00))[row], Offset(x - 40f, y - 40f), Size(80f, 80f))
                }
            }
        }
        ScreenTest.BRIGHT -> Canvas(tapNext) {
            val n = 11
            val w = size.width / n
            for (i in 0 until n) { val v = i / 10f; drawRect(Color(v, v, v), Offset(i * w, 0f), Size(w + 1f, size.height)) }
        }
        ScreenTest.BURN -> {
            // the solid colours by themselves, two seconds each, then an inverted grid: a ghost that stays is burn-in
            var tick by remember { mutableIntStateOf(0) }
            LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(2000); tick++ } }
            val k = (tick + step) % (SOLIDS.size + 1)
            if (k < SOLIDS.size) Box(tapNext.background(SOLIDS[k]))
            else Canvas(tapNext.background(Color(0xFF808080))) {
                var y = 0f; while (y < size.height) { drawRect(Color(0xFF404040), Offset(0f, y), Size(size.width, 24f)); y += 48f }
            }
        }
    }
}

/** Touch: a grid of cells over the screen; each cell a finger passes turns green, so a strip that never turns is a dead zone. */
@Composable
private fun TouchGrid() {
    val hit = remember { mutableStateMapOf<Int, Boolean>() }
    val cols = 12
    var rows by remember { mutableIntStateOf(20) }
    Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val e = awaitPointerEvent()
                e.changes.forEach { ch ->
                    val cw = size.width / cols.toFloat(); val chh = size.height / rows.toFloat()
                    val c = (ch.position.x / cw).toInt().coerceIn(0, cols - 1); val r = (ch.position.y / chh).toInt().coerceIn(0, rows - 1)
                    hit[r * cols + c] = true
                    ch.consume()
                }
            }
        }
    }) {
        rows = (cols * size.height / size.width).toInt().coerceAtLeast(1)
        val cw = size.width / cols; val ch = size.height / rows
        for (r in 0 until rows) for (c in 0 until cols) {
            val on = hit[r * cols + c] == true
            drawRect(if (on) Color(0xFF1DB954) else Color(0xFF202020), Offset(c * cw + 1f, r * ch + 1f), Size(cw - 2f, ch - 2f))
        }
    }
    Text("${hit.size * 100 / (cols * rows).coerceAtLeast(1)}%", color = Color.White, fontSize = 18.sp, modifier = Modifier.padding(16.dp))
}

/** Multi-touch: a circle and its number under every finger, and the most fingers seen at once. */
@Composable
private fun MultiTouch() {
    val points = remember { mutableStateListOf<Pair<Long, Offset>>() }
    var most by remember { mutableIntStateOf(0) }
    val palette = listOf(Color.Red, Color(0xFF00FF00), Color.Blue, Color.Yellow, Color.Cyan, Color.Magenta, Color.White, Color(0xFFFF9900), Color(0xFF9966FF), Color(0xFF66FFCC))
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val e = awaitPointerEvent()
                    val down = e.changes.filter { it.pressed }
                    points.clear(); down.forEach { points.add(it.id.value to it.position); it.consume() }
                    if (down.size > most) most = down.size
                }
            }
        }) {
            points.forEachIndexed { i, (_, p) ->
                drawCircle(palette[i % palette.size], radius = 70f, center = p, style = Stroke(6f))
                drawLine(palette[i % palette.size].copy(alpha = .4f), Offset(0f, p.y), Offset(size.width, p.y), 2f)
                drawLine(palette[i % palette.size].copy(alpha = .4f), Offset(p.x, 0f), Offset(p.x, size.height), 2f)
            }
        }
        Text("${points.size} / $most", color = Color.White, fontSize = 28.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp))
    }
}
