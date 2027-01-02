package com.umutk.pulse.extras.launcher

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot

/**
 * The pointer of the Windows and Linux desktops. Two settings that don't depend on each other:
 *  - how the cursor looks: when it shows (on a touch, always, never), its theme (Windows Aero, Adwaita, Breeze, DMZ ...), its colour, its size, trails, a ring on a click,
 *    and its shapes (the busy arrow while an app opens, the two-headed arrow while a window is resized); a real USB or Bluetooth mouse gets the same arrow;
 *  - how the mouse is worked: the screen touched directly, or the screen as a touchpad (a finger moves the cursor, a tap clicks under it, two fingers
 *    scroll, a two-finger tap is a right click, a tap and a held second touch drags), with its speed and scroll direction.
 * Saved in the Linux desktop's settings ("cur.*", "mouse.*"), shared by every Windows and Linux look.
 */
internal object DeskPointer {
    fun on(look: String) = look in com.umutk.pulse.loginLooks || look in LINUX_LOOKS

    fun show() = LauncherPrefs.lxStr("cur.show", "touch")
    fun theme(look: String): String {
        val t = LauncherPrefs.lxStr("cur.theme", "auto")
        if (t != "auto") return t
        if (look in LINUX_LOOKS && LinuxMix.of(look)?.id == "mix") return "space"
        return when { look == "kali" && !kaliXfce() -> "breeze"; look in LINUX_LOOKS -> "adwaita"; else -> "aero" }
    }
    fun size() = LauncherPrefs.lxInt("cur.size", 24)
    fun trail() = LauncherPrefs.lxOn("cur.trail", false)
    fun halo() = LauncherPrefs.lxOn("cur.click", false)
    fun pad() = LauncherPrefs.lxStr("mouse.mode", "touch") == "pad"
    fun speed() = LauncherPrefs.lxInt("mouse.speed", 3)
    fun tapClick() = LauncherPrefs.lxOn("mouse.tap", true)
    fun natural() = LauncherPrefs.lxOn("mouse.natural", true)
    fun busyOn() = LauncherPrefs.lxOn("cur.busy", true)
    fun colour() = LauncherPrefs.lxStr("cur.color", "theme")

    val COLOURS = listOf("theme", "blue", "cyan", "red", "green", "yellow", "white", "black")
    fun colourName(c: String) = when (c) {
        "theme" -> tr("The theme's own", "Temanın kendi"); "blue" -> tr("Blue", "Mavi"); "cyan" -> tr("Cyan", "Camgöbeği"); "red" -> tr("Red", "Kırmızı")
        "green" -> tr("Green", "Yeşil"); "yellow" -> tr("Yellow", "Sarı"); "white" -> tr("White", "Beyaz"); else -> tr("Black", "Siyah")
    }
    private fun colourOf(c: String): Color? = when (c) {
        "blue" -> Color(0xFF2E9BD6); "cyan" -> Color(0xFF00D0E0); "red" -> Color(0xFFE53935); "green" -> Color(0xFF43A047)
        "yellow" -> Color(0xFFFDD835); "white" -> Color.White; "black" -> Color.Black; else -> null
    }

    /** The cursor's shape now: "arrow", "busy" (an app is opening) or "resize" (a window's grip or edge is being dragged). */
    var shape by mutableStateOf("arrow")
    private var busyUntil = 0L
    /** An app is opening: the arrow gets the busy ring for a moment (the cursor shows itself for it). */
    fun busy() {
        if (!busyOn() || !on(LauncherPrefs.look)) return
        busyUntil = SystemClock.uptimeMillis() + 1600L
        shape = "busy"; tick++
        h.postDelayed({ if (SystemClock.uptimeMillis() >= busyUntil && shape == "busy") { shape = "arrow"; tick++ } }, 1650L)
    }
    /** A window's grip or edge is held (true) or let go (false). */
    fun resizing(on: Boolean) {
        if (on) { shape = "resize"; tick++ } else if (shape == "resize") { shape = "arrow"; tick++ }
    }

    val THEMES = listOf("auto", "aero", "win10", "win11", "classic", "aero-black", "adwaita", "breeze", "dmz-white", "kali", "space", "custom")

    /** The picture the person imported as the cursor (PNG with see-through edges; its top-left corner is the tip). */
    var custom: android.graphics.Bitmap? = null
    var customRev by mutableIntStateOf(0)
    fun customFile(c: android.content.Context) = java.io.File(c.filesDir, "cursor_custom.png")
    fun loadCustom(c: android.content.Context) { custom = runCatching { android.graphics.BitmapFactory.decodeFile(customFile(c).path) }.getOrNull() }
    /** Saves the picked picture, scaled so its long side is 128 px, and uses it. */
    fun importCustom(c: android.content.Context, uri: android.net.Uri): Boolean = runCatching {
        val src = c.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) } ?: return false
        val k = 128f / maxOf(src.width, src.height)
        val b = if (k < 1f) android.graphics.Bitmap.createScaledBitmap(src, (src.width * k).toInt().coerceAtLeast(1), (src.height * k).toInt().coerceAtLeast(1), true) else src
        customFile(c).outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        custom = b; customRev++; true
    }.getOrDefault(false)
    fun themeName(t: String) = when (t) {
        "auto" -> tr("The desktop's own", "Masaüstünün kendi"); "aero" -> "Windows 7 (Aero)"; "aero-black" -> tr("Windows Black", "Windows Siyah")
        "adwaita" -> "Adwaita"; "breeze" -> "Breeze"; "dmz-white" -> "DMZ-White"; "win10" -> "Windows 10"; "win11" -> "Windows 11"
        "space" -> tr("Space", "Uzay"); "classic" -> tr("Classic (Windows 95)", "Klasik (Windows 95)"); "custom" -> tr("My own picture", "Kendi resmim"); else -> tr("Kali blue", "Kali mavisi")
    }

    /** Where the cursor is, in the window's own coordinates. */
    var pos by mutableStateOf<Offset?>(null)
    var down by mutableStateOf(false)
    var tick by mutableIntStateOf(0)
    val trailPts = mutableStateListOf<Offset>()
    val halos = mutableStateListOf<Pair<Offset, Long>>()
    var now by mutableLongStateOf(0L)

    private fun moveTo(o: Offset) {
        val old = pos
        pos = o
        if (old != null && trail()) { trailPts.add(0, old); while (trailPts.size > 7) trailPts.removeAt(trailPts.size - 1) }
    }

    private fun clickRing(o: Offset) { if (halo()) halos.add(o to SystemClock.uptimeMillis()) }

    private var tx = 0f; private var ty = 0f

    /** A touch that goes on to the desktop as it is: only the cursor follows it. */
    fun track(ev: MotionEvent) {
        if (ev.getToolType(0) != MotionEvent.TOOL_TYPE_FINGER) return
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> { trailPts.clear(); tx = ev.x; ty = ev.y; pos = Offset(ev.x, ev.y); down = true; tick++ }
            MotionEvent.ACTION_MOVE -> moveTo(Offset(ev.x, ev.y))
            MotionEvent.ACTION_UP -> { down = false; tick++; if (hypot(ev.x - tx, ev.y - ty) < 24) clickRing(Offset(ev.x, ev.y)); trailPts.clear() }
            MotionEvent.ACTION_CANCEL -> { down = false; tick++; trailPts.clear() }
        }
    }

    // ---------------------------------------------------------------- the screen as a touchpad
    private val h = android.os.Handler(android.os.Looper.getMainLooper())
    private var sx = 0f; private var sy = 0f; private var lx = 0f; private var ly = 0f
    private var t0 = 0L; private var moved = false; private var fingers = 0
    private var pressing = false; private var lastTap = 0L; private var injDown = 0L; private var wheel = 0f
    private var pendingUp: Runnable? = null

    private fun inject(touch: (MotionEvent) -> Boolean, action: Int, at: Offset) {
        val t = SystemClock.uptimeMillis()
        if (action == MotionEvent.ACTION_DOWN) injDown = t
        val e = MotionEvent.obtain(injDown, t, action, at.x, at.y, 0)
        e.source = InputDevice.SOURCE_TOUCHSCREEN
        try { touch(e) } finally { e.recycle() }
    }

    private fun scroll(generic: (MotionEvent) -> Boolean, at: Offset, v: Float) {
        val t = SystemClock.uptimeMillis()
        val pp = arrayOf(MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_MOUSE })
        val pc = arrayOf(MotionEvent.PointerCoords().apply { x = at.x; y = at.y; setAxisValue(MotionEvent.AXIS_VSCROLL, v) })
        val e = MotionEvent.obtain(t, t, MotionEvent.ACTION_SCROLL, 1, pp, pc, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0)
        try { generic(e) } finally { e.recycle() }
    }

    private var hovering = false
    /** The cursor moved over the desktop without a press: what is under it gets a hover (the highlight a real mouse gives). */
    private fun hover(generic: (MotionEvent) -> Boolean, at: Offset, action: Int) {
        val t = SystemClock.uptimeMillis()
        val pp = arrayOf(MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_MOUSE })
        val pc = arrayOf(MotionEvent.PointerCoords().apply { x = at.x; y = at.y })
        val e = MotionEvent.obtain(t, t, action, 1, pp, pc, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0)
        try { generic(e) } finally { e.recycle() }
    }

    private fun flushUp() { pendingUp?.let { h.removeCallbacks(it); it.run() }; pendingUp = null }

    private fun endHover(generic: (MotionEvent) -> Boolean, at: Offset) {
        if (!hovering) return
        hovering = false
        runCatching { hover(generic, at, MotionEvent.ACTION_HOVER_EXIT) }
    }

    /** A real touch while the screen is a touchpad: it moves the cursor, and what it means goes to the desktop at the cursor. */
    fun pad(ev: MotionEvent, w: Int, hgt: Int, touch: (MotionEvent) -> Boolean, generic: (MotionEvent) -> Boolean): Boolean {
        if (ev.getToolType(0) != MotionEvent.TOOL_TYPE_FINGER) return touch(ev)
        val p = pos ?: Offset(w / 2f, hgt / 2f).also { pos = it }
        fun avgX() = (0 until ev.pointerCount).sumOf { ev.getX(it).toDouble() }.toFloat() / ev.pointerCount
        fun avgY() = (0 until ev.pointerCount).sumOf { ev.getY(it).toDouble() }.toFloat() / ev.pointerCount
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                flushUp()
                sx = ev.x; sy = ev.y; lx = ev.x; ly = ev.y; t0 = ev.eventTime; moved = false; fingers = 1; wheel = 0f; down = true; tick++; trailPts.clear()
                // a touch soon after a tap holds the button: lifted at once it is a double click, moved it drags
                if (ev.eventTime - lastTap < 260) { endHover(generic, p); inject(touch, MotionEvent.ACTION_DOWN, p); pressing = true }
            }
            MotionEvent.ACTION_POINTER_DOWN -> { fingers = maxOf(fingers, ev.pointerCount); lx = avgX(); ly = avgY() }
            MotionEvent.ACTION_POINTER_UP -> { lx = avgX(); ly = avgY() }
            MotionEvent.ACTION_MOVE -> {
                if (ev.pointerCount >= 2) {
                    val y = avgY(); val dy = y - ly; ly = y; lx = avgX()
                    if (abs(dy) > 0.5f) moved = true
                    wheel += dy
                    val step = 28f
                    while (abs(wheel) >= step) {
                        val sgn = if (wheel > 0) 1f else -1f
                        wheel -= sgn * step
                        scroll(generic, p, if (natural()) sgn else -sgn)
                    }
                } else {
                    val dx = ev.x - lx; val dy = ev.y - ly; lx = ev.x; ly = ev.y
                    if (!moved && hypot(ev.x - sx, ev.y - sy) > 12f) moved = true
                    if (moved) {
                        val f = 0.55f + speed() * 0.3f
                        val n = Offset((p.x + dx * f).coerceIn(0f, w - 1f), (p.y + dy * f).coerceIn(0f, hgt - 1f))
                        moveTo(n)
                        if (pressing) inject(touch, MotionEvent.ACTION_MOVE, n)
                        else runCatching {
                            if (!hovering) { hover(generic, n, MotionEvent.ACTION_HOVER_ENTER); hovering = true }
                            hover(generic, n, MotionEvent.ACTION_HOVER_MOVE)
                        }
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                down = false; tick++
                val quick = ev.eventTime - t0 < 300
                when {
                    pressing -> { inject(touch, MotionEvent.ACTION_UP, p); pressing = false; lastTap = 0L; clickRing(p) }
                    !moved && fingers >= 2 && quick -> {
                        // two fingers tapped: a right click, which the desktops take as a held touch
                        endHover(generic, p)
                        inject(touch, MotionEvent.ACTION_DOWN, p)
                        val up = Runnable { inject(touch, MotionEvent.ACTION_UP, p); pendingUp = null }
                        pendingUp = up; h.postDelayed(up, 650)
                        clickRing(p)
                    }
                    !moved && fingers == 1 && quick && tapClick() -> {
                        endHover(generic, p)
                        inject(touch, MotionEvent.ACTION_DOWN, p); inject(touch, MotionEvent.ACTION_UP, p)
                        lastTap = ev.eventTime; clickRing(p)
                    }
                }
                trailPts.clear()
            }
            MotionEvent.ACTION_CANCEL -> { down = false; tick++; if (pressing) { inject(touch, MotionEvent.ACTION_CANCEL, p); pressing = false } }
        }
        return true
    }

    // ---------------------------------------------------------------- the cursor pictures (24 px, the hot spot at the tip)
    private fun arrow(kind: String): Path = Path().apply {
        when (kind) {
            // Windows 95: the square, stepped arrow
            "classic" -> { moveTo(0f, 0f); lineTo(0f, 16f); lineTo(3.6f, 12.4f); lineTo(6f, 18f); lineTo(8.2f, 17f); lineTo(5.8f, 11.6f); lineTo(10.8f, 11.6f); close() }
            // Windows 10: slim arrow, straight edges
            "win10" -> { moveTo(0f, 0f); lineTo(0f, 18f); lineTo(4.4f, 14f); lineTo(7.4f, 20.6f); lineTo(10f, 19.4f); lineTo(7.1f, 12.9f); lineTo(12.6f, 12.9f); close() }
            // Windows 11: the same arrow with softened corners
            "win11" -> { moveTo(.6f, .2f); quadraticBezierTo(0f, 0f, 0f, .8f); lineTo(0f, 16.6f); quadraticBezierTo(0f, 17.6f, .8f, 16.8f); lineTo(4.4f, 13.4f); lineTo(7.2f, 19.4f); quadraticBezierTo(7.5f, 20f, 8.2f, 19.7f); lineTo(9.6f, 19f); quadraticBezierTo(10.3f, 18.7f, 10f, 18f); lineTo(7.2f, 12.2f); lineTo(11.6f, 12.2f); quadraticBezierTo(12.6f, 12.2f, 11.9f, 11.5f); lineTo(.9f, .3f); close() }
            // a ship seen from above: a slim nose, two wings and the cut of its engines
            "space" -> { moveTo(0f, 0f); lineTo(3.4f, 17.2f); lineTo(6.9f, 13.4f); lineTo(9.6f, 18.4f); lineTo(12.4f, 12.4f); lineTo(18.4f, 9.6f); lineTo(13.4f, 6.9f); lineTo(17.2f, 3.4f); close() }
            "breeze" -> { moveTo(0f, 0f); lineTo(0f, 17.5f); lineTo(4.6f, 13.3f); lineTo(7.6f, 19.8f); lineTo(10.2f, 18.6f); lineTo(7.3f, 12.4f); lineTo(12.8f, 12.4f); close() }
            "adwaita", "dmz-white", "kali" -> { moveTo(0f, 0f); lineTo(0f, 16f); lineTo(3.8f, 12.6f); lineTo(6.5f, 18.6f); lineTo(8.9f, 17.6f); lineTo(6.3f, 11.7f); lineTo(11.3f, 11.7f); close() }
            else -> { moveTo(0f, 0f); lineTo(0f, 17f); lineTo(4.2f, 13.2f); lineTo(7.2f, 20f); lineTo(9.8f, 18.9f); lineTo(6.9f, 12.3f); lineTo(12f, 12.3f); close() }
        }
    }

    private fun colours(kind: String): Pair<Color, Color> {
        // a colour of its own fills the arrow, with a dark or light outline that stands out against it
        colourOf(colour())?.let { f -> return f to if (f.luminance() > .5f) Color.Black else Color.White }
        return when (kind) {
            "aero", "win10", "win11", "classic" -> Color.White to Color.Black
            "dmz-white" -> Color.White to Color(0xFF4A4A4A)
            "kali" -> Color(0xFF0B0F14) to Color(0xFF2E9BD6)
            "space" -> Color(0xFF0C1838) to Color(0xFF6FE0FF)
            else -> Color.Black to Color.White
        }
    }

    /** The two-headed diagonal arrow of a window's corner grip, its middle on the hot spot. */
    private fun resizePath(): Path = Path().apply {
        moveTo(-9f, -9f); lineTo(-1.5f, -9f); lineTo(-4.3f, -6.2f); lineTo(6.2f, 4.3f); lineTo(9f, 1.5f); lineTo(9f, 9f)
        lineTo(1.5f, 9f); lineTo(4.3f, 6.2f); lineTo(-6.2f, -4.3f); lineTo(-9f, -1.5f); close()
    }

    /** The arrow as a picture, for a real mouse's own pointer (Android draws it, so it never lags). */
    fun bitmap(kind: String, px: Int): android.graphics.Bitmap {
        custom?.takeIf { kind == "custom" }?.let { c -> val k = px / maxOf(c.width, c.height).toFloat(); return android.graphics.Bitmap.createScaledBitmap(c, (c.width * k).toInt().coerceAtLeast(1), (c.height * k).toInt().coerceAtLeast(1), true) }
        val pad = 2
        val bmp = android.graphics.Bitmap.createBitmap(px + pad * 2, px + pad * 2, android.graphics.Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(bmp)
        val k = px / 24f
        cv.translate(pad.toFloat(), pad.toFloat()); cv.scale(k, k)
        val path = arrow(kind).asAndroidPath()
        val (fill, line) = colours(kind)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.style = android.graphics.Paint.Style.FILL; paint.color = fill.toArgb(); cv.drawPath(path, paint)
        paint.style = android.graphics.Paint.Style.STROKE; paint.strokeWidth = 1.2f; paint.strokeJoin = android.graphics.Paint.Join.ROUND; paint.color = line.toArgb(); cv.drawPath(path, paint)
        return bmp
    }

    fun DrawScope.drawCursor(kind: String, at: Offset, px: Float, a: Float, form: String = "arrow", spin: Float = 0f) {
        val k = px / 24f
        val (fill, line) = colours(kind)
        custom?.takeIf { kind == "custom" }?.let { c ->
            val s = px / maxOf(c.width, c.height).toFloat()
            drawImage(c.asImageBitmap(), IntOffset.Zero, IntSize(c.width, c.height), IntOffset(at.x.toInt(), at.y.toInt()), IntSize((c.width * s).toInt().coerceAtLeast(1), (c.height * s).toInt().coerceAtLeast(1)), alpha = a)
            return
        }
        translate(at.x, at.y) {
            scale(k, k, Offset.Zero) {
                if (form == "resize") {
                    val path = resizePath()
                    drawPath(path, fill.copy(alpha = a))
                    drawPath(path, line.copy(alpha = a), style = Stroke(width = 1.2f, join = StrokeJoin.Round))
                    return@scale
                }
                val path = arrow(kind)
                drawPath(path, fill.copy(alpha = a))
                drawPath(path, line.copy(alpha = a), style = Stroke(width = 1.2f, join = StrokeJoin.Round))
                if (kind == "space") {
                    // the lit spine and the flame behind it
                    drawLine(line.copy(alpha = a * .75f), Offset(2.6f, 2.6f), Offset(9.6f, 9.6f), .9f, androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(Color(0xFFFFB04A).copy(alpha = a * .9f), Offset(12.6f, 12.6f), Offset(16.2f, 16.2f), 2.4f, androidx.compose.ui.graphics.StrokeCap.Round)
                }
                if (form == "busy") {
                    // the working ring beside the arrow, turning, as the desktops show while a program starts
                    val c = Offset(15f, 17f)
                    drawCircle(line.copy(alpha = a * .35f), radius = 4.2f, center = c, style = Stroke(width = 2.2f))
                    drawArc(if (kind == "kali" || colour() != "theme") line.copy(alpha = a) else Color(0xFF2E9BD6).copy(alpha = a), startAngle = spin, sweepAngle = 110f, useCenter = false,
                        topLeft = c - Offset(4.2f, 4.2f), size = androidx.compose.ui.geometry.Size(8.4f, 8.4f), style = Stroke(width = 2.2f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
            }
        }
    }
}

/** The desktops' pointer drawn over [content]; the touches themselves are handled by the launcher (see [DeskPointer.pad] and [DeskPointer.track]). */
@Composable
fun WindowsCursor(look: String, content: @Composable () -> Unit) {
    val enabled = DeskPointer.on(look)
    val alpha = remember { Animatable(0f) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val pad = enabled && DeskPointer.pad()
    val show = DeskPointer.show()
    LaunchedEffect(DeskPointer.tick, pad, show) {
        if (!enabled) return@LaunchedEffect
        when {
            pad -> alpha.snapTo(1f)
            DeskPointer.tick == 0 -> {}
            DeskPointer.shape != "arrow" && show != "off" -> alpha.snapTo(1f)
            show == "always" -> alpha.snapTo(1f)
            show == "off" -> alpha.snapTo(0f)
            else -> { alpha.snapTo(1f); if (!DeskPointer.down) { delay(900); alpha.animateTo(0f, tween(400)) } }
        }
    }
    // the busy ring turns while an app opens
    var spin by remember { mutableStateOf(0f) }
    LaunchedEffect(DeskPointer.shape) {
        if (DeskPointer.shape != "busy") return@LaunchedEffect
        val t0 = SystemClock.uptimeMillis()
        while (DeskPointer.shape == "busy") { withFrameMillis { }; spin = ((SystemClock.uptimeMillis() - t0) * .45f) % 360f }
    }
    // a real mouse's own pointer wears the same arrow (theme, colour, size); text fields keep their I-beam
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val cctx = LocalContext.current
    LaunchedEffect(Unit) { if (DeskPointer.custom == null) DeskPointer.loadCustom(cctx) }
    val theme = DeskPointer.theme(look); val colourKey = DeskPointer.colour(); val sizeKey = DeskPointer.size()
    val sysIcon = remember(enabled, theme, colourKey, sizeKey, density, DeskPointer.customRev) {
        if (!enabled || android.os.Build.VERSION.SDK_INT < 24) null
        else runCatching { androidx.compose.ui.input.pointer.PointerIcon(android.view.PointerIcon.create(DeskPointer.bitmap(theme, (sizeKey * density).toInt()), 2f, 2f)) }.getOrNull()
    }
    // the rings of clicks grow and fade
    LaunchedEffect(DeskPointer.halos.size) {
        while (DeskPointer.halos.isNotEmpty()) {
            withFrameMillis { }
            DeskPointer.now = SystemClock.uptimeMillis()
            DeskPointer.halos.removeAll { DeskPointer.now - it.second > 400 }
        }
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }.then(if (sysIcon != null) Modifier.pointerHoverIcon(sysIcon) else Modifier)) {
        content()
        val p = DeskPointer.pos
        // a real mouse has the system's own pointer (unless the screen is a touchpad), so two arrows never show
        if (enabled && p != null && (pad || !mouseConnected())) Canvas(Modifier.fillMaxSize()) {
            val form = DeskPointer.shape
            val a = if (pad || form != "arrow") 1f else alpha.value
            val kind = DeskPointer.theme(look)
            val px = DeskPointer.size() * density
            DeskPointer.halos.forEach { (o, t) ->
                val f = ((DeskPointer.now - t) / 400f).coerceIn(0f, 1f)
                drawCircle(Color(0xFF2E9BD6).copy(alpha = (1f - f) * .7f), radius = (8f + 22f * f) * density, center = o - origin, style = Stroke(2f * density))
            }
            if (a > 0.01f) with(DeskPointer) {
                trailPts.forEachIndexed { i, o -> drawCursor(kind, o - origin, px, a * (0.5f - i * 0.06f).coerceAtLeast(0.05f)) }
                drawCursor(kind, p - origin, px, a, form, spin)
            }
        }
    }
}

/** True while a mouse (not a virtual one) is connected: the system then draws its own pointer, and a second arrow would be drawn beside it. */
private fun mouseConnected(): Boolean = runCatching {
    InputDevice.getDeviceIds().any { id ->
        InputDevice.getDevice(id)?.let { dev -> !dev.isVirtual && (dev.sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE } == true
    }
}.getOrDefault(false)

/**
 * Mouse and cursor settings, the same for every Windows and Linux look: the cursor's look on one side, the mouse's working on the other, each changed alone.
 */
@Composable
fun PointerSettingsPage() {
    val ctx = LocalContext.current
    val look = LauncherPrefs.look
    val linux = look in LINUX_LOOKS
    val accent = if (linux) distro(look).accent else Color(0xFF0078D4)
    val bg = if (linux) Color(0xFF1B1E24) else Color(0xFF202020)
    val ink = Color(0xFFEDEDED); val dim = Color(0xFF9A9A9A)
    @Composable fun Head(s: String) = Text(s, color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp, bottom = 6.dp))
    @Composable fun Label(s: String) = Text(s, color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
    @Composable fun Choice(opts: List<Pair<String, String>>, cur: String, set: (String) -> Unit) {
        Column {
            opts.chunked(3).forEach { row ->
                Row {
                    row.forEach { (k, n) ->
                        Box(Modifier.padding(end = 6.dp, bottom = 6.dp).clip(RoundedCornerShape(6.dp)).background(if (k == cur) accent else Color(0xFF2E3138))
                            .clickable { set(k) }.padding(horizontal = 12.dp, vertical = 7.dp)) { Text(n, color = ink, fontSize = 13.sp) }
                    }
                }
            }
        }
    }
    @Composable fun Toggle(name: String, key: String, def: Boolean) {
        val on = LauncherPrefs.lxOn(key, def)
        Row(Modifier.fillMaxWidth().clickable { LauncherPrefs.setLx(ctx, key, !on) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(38.dp, 20.dp).clip(RoundedCornerShape(10.dp)).background(if (on) accent else Color(0xFF4A4D55)), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                Box(Modifier.padding(3.dp).size(14.dp).clip(RoundedCornerShape(7.dp)).background(Color.White))
            }
        }
    }
    Column(Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp)) {
        Head(tr("Cursor", "İmleç"))
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF2E3138)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            DeskPointer.THEMES.drop(1).forEach { t ->
                Canvas(Modifier.size(36.dp).clickable { LauncherPrefs.setLx(ctx, "cur.theme", t) }) {
                    if (DeskPointer.theme(look) == t) drawCircle(accent.copy(alpha = .35f))
                    with(DeskPointer) { drawCursor(t, Offset(size.width * .3f, size.height * .15f), 24 * density, 1f) }
                }
            }
        }
        Label(tr("Theme", "Tema"))
        Choice(DeskPointer.THEMES.map { it to DeskPointer.themeName(it) }, LauncherPrefs.lxStr("cur.theme", "auto")) { LauncherPrefs.setLx(ctx, "cur.theme", it) }
        val pickCursor = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
            if (uri != null && DeskPointer.importCustom(ctx, uri)) LauncherPrefs.setLx(ctx, "cur.theme", "custom")
        }
        Box(Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(6.dp)).background(accent).clickable { pickCursor.launch("image/*") }.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(tr("Use my own picture (PNG)", "Kendi resmimi kullan (PNG)"), color = ink, fontSize = 13.sp)
        }
        Label(tr("Shown", "Görünme"))
        Choice(listOf("touch" to tr("While touching", "Dokunurken"), "always" to tr("Always", "Her zaman"), "off" to tr("Never", "Hiçbir zaman")), DeskPointer.show()) { LauncherPrefs.setLx(ctx, "cur.show", it) }
        Label(tr("Colour", "Renk"))
        Choice(DeskPointer.COLOURS.map { it to DeskPointer.colourName(it) }, DeskPointer.colour()) { LauncherPrefs.setLx(ctx, "cur.color", it) }
        Label(tr("Size", "Boyut"))
        Choice(listOf("24" to tr("Normal", "Normal"), "32" to tr("Large", "Büyük"), "48" to tr("Extra large", "Çok büyük"), "64" to "XXL", "96" to "XXXL"), DeskPointer.size().toString()) { LauncherPrefs.setLx(ctx, "cur.size", it) }
        // any size from small up to half the screen's width, with the arrow as it will be shown under the slider
        val widest = (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 2).coerceAtLeast(96)
        var drag by remember(DeskPointer.size()) { mutableStateOf(DeskPointer.size().toFloat()) }
        androidx.compose.material3.Slider(drag.coerceIn(16f, widest.toFloat()), { drag = it }, Modifier.fillMaxWidth(), valueRange = 16f..widest.toFloat(),
            onValueChangeFinished = { LauncherPrefs.setLx(ctx, "cur.size", drag.toInt().toString()) },
            colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent))
        Canvas(Modifier.fillMaxWidth().height((drag * 1.1f + 8f).coerceAtMost(widest * 1.1f).dp)) { with(DeskPointer) { drawCursor(theme(look), Offset(8f, 4f), drag * density, 1f) } }
        Toggle(tr("Pointer trails", "İşaretçi izleri"), "cur.trail", false)
        Toggle(tr("Ring on a click", "Tıklamada halka"), "cur.click", false)
        Toggle(tr("Busy ring while an app opens", "Uygulama açılırken meşgul halkası"), "cur.busy", true)

        Head(tr("Mouse and touchpad", "Fare ve dokunmatik yüzey"))
        Label(tr("The screen works as", "Ekran şöyle çalışır"))
        Choice(listOf("touch" to tr("Touch screen", "Dokunmatik ekran"), "pad" to tr("Touchpad", "Dokunmatik yüzey")), if (DeskPointer.pad()) "pad" else "touch") { LauncherPrefs.setLx(ctx, "mouse.mode", it) }
        Label(tr("Pointer speed", "İşaretçi hızı"))
        Choice((1..5).map { it.toString() to it.toString() }, DeskPointer.speed().toString()) { LauncherPrefs.setLx(ctx, "mouse.speed", it) }
        Toggle(tr("Tap to click", "Dokunarak tıkla"), "mouse.tap", true)
        Toggle(tr("Natural scrolling", "Doğal kaydırma"), "mouse.natural", true)
    }
}
