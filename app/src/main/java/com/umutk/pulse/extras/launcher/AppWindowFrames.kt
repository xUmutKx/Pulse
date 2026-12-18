package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.compose.material3.Text

private class FrameOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val reg = LifecycleRegistry(this)
    private val ctl = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = reg
    override val savedStateRegistry: SavedStateRegistry get() = ctl.savedStateRegistry
    fun start() { ctl.performRestore(Bundle()); reg.currentState = Lifecycle.State.RESUMED }
    fun stop() { reg.currentState = Lifecycle.State.DESTROYED }
}

/**
 * The look's own window decoration over the phone's app windows: a title bar (the app's picture, its name, minimise / maximise / close as the
 * look draws them) over the phone's own bar at the top of each window, and the frame's edges around it, which also resize the window. Each part
 * is a small window of its own above the apps; the parts of a window that another window stands over are left out, so nothing draws over the
 * window in front and the touches there reach it.
 */
object AppWindowFrames {
    private const val TITLE = 0; private const val LEFT = 1; private const val RIGHT = 2; private const val BOTTOM = 3

    private class Piece(val win: DWin, val kind: Int, val view: ComposeView, val lp: WindowManager.LayoutParams, val owner: FrameOwner) {
        /** The whole part on the screen, and the stretch of it that is shown (what no window above covers). */
        var full by mutableStateOf(Rect())
        var seg by mutableStateOf(Rect())
        var added = false
    }

    private val pieces = HashMap<String, Piece>()

    private fun wm(c: Context) = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    /** Puts the frames where the windows are now: new ones added, moved ones moved, gone ones taken away. */
    fun sync(c: Context) {
        if (!com.umutk.pulse.Compat.canOverlay(c) || !AppWindows.running()) { clear(c); return }
        val d = AppWindows.density
        val e = (8 * d).toInt()
        val cover = (AppWinPrefs.cover() * d).toInt()
        val frames = AppWindows.framesNow()
        val want = HashSet<String>()
        frames.forEachIndexed { i, (w, r) ->
            // the windows above this one, with their frames
            val above = frames.drop(i + 1).map { (aw, ar) -> if (aw.max) Rect(ar) else Rect(ar.left - e, ar.top, ar.right + e, ar.bottom + e) }
            val parts = ArrayList<Pair<Int, Rect>>()
            parts += TITLE to Rect(r.left, r.top, r.right, r.top + cover)
            if (!w.max) {
                parts += LEFT to Rect(r.left - e, r.top, r.left, r.bottom)
                parts += RIGHT to Rect(r.right, r.top, r.right + e, r.bottom)
                parts += BOTTOM to Rect(r.left - e, r.bottom, r.right + e, r.bottom + e)
            }
            for ((kind, full) in parts) {
                val seg = visible(full, above, horizontal = kind != LEFT && kind != RIGHT) ?: continue
                val key = "${w.id}:$kind"
                want += key
                val p = pieces[key] ?: make(c, w, kind).also { pieces[key] = it }
                p.full = full; p.seg = seg
                p.lp.x = seg.left; p.lp.y = seg.top; p.lp.width = seg.width(); p.lp.height = seg.height()
                if (!p.added) { p.added = runCatching { wm(c).addView(p.view, p.lp) }.isSuccess }
                else runCatching { wm(c).updateViewLayout(p.view, p.lp) }
            }
        }
        pieces.keys.filter { it !in want }.forEach { k -> pieces.remove(k)?.let { drop(c, it) } }
    }

    fun clear(c: Context) {
        pieces.values.forEach { drop(c, it) }
        pieces.clear()
    }

    private fun drop(c: Context, p: Piece) {
        if (p.added) runCatching { wm(c).removeViewImmediate(p.view) }
        p.added = false
        p.owner.stop()
    }

    /** The longest stretch of [full] (along its length) that none of [above] covers, or null when all of it is covered. */
    private fun visible(full: Rect, above: List<Rect>, horizontal: Boolean): Rect? {
        val lo = if (horizontal) full.left else full.top
        val hi = if (horizontal) full.right else full.bottom
        val cuts = above.filter { Rect.intersects(it, full) }.map { if (horizontal) it.left to it.right else it.top to it.bottom }.sortedBy { it.first }
        var best = 0 to 0; var at = lo
        for ((a, b) in cuts) {
            if (a > at && a - at > best.second - best.first) best = at to minOf(a, hi)
            at = maxOf(at, b)
            if (at >= hi) break
        }
        if (hi - at > best.second - best.first) best = at to hi
        if (best.second - best.first < 4) return null
        return if (horizontal) Rect(best.first, full.top, best.second, full.bottom) else Rect(full.left, best.first, full.right, best.second)
    }

    private fun make(c: Context, w: DWin, kind: Int): Piece {
        val lp = WindowManager.LayoutParams(
            1, 1,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            title = "PulseAppFrame"
            // the frames come and go with the windows: no fading in and out
            windowAnimations = 0
        }
        val o = FrameOwner().also { it.start() }
        lateinit var p: Piece
        val v = ComposeView(c).apply {
            setViewTreeLifecycleOwner(o); setViewTreeSavedStateRegistryOwner(o)
            setContent { Placed(p) }
        }
        p = Piece(w, kind, v, lp, o)
        return p
    }

    /** The whole part laid out at its full size, moved so the shown stretch lines up with the small window. */
    @Composable
    private fun Placed(p: Piece) {
        val full = p.full; val seg = p.seg
        Box(Modifier.fillMaxSize().layout { m, _ ->
            val pl = m.measure(Constraints.fixed(full.width().coerceAtLeast(1), full.height().coerceAtLeast(1)))
            layout(seg.width().coerceAtLeast(1), seg.height().coerceAtLeast(1)) { pl.place(full.left - seg.left, full.top - seg.top) }
        }) {
            if (p.kind == TITLE) TitleBar(p.win) else Edge(p.win, p.kind)
        }
    }

    // ---- the title bar ------------------------------------------------------------------------------------------------------------------------

    @Composable
    private fun TitleBar(w: DWin) {
        val skin = frameSkin(LauncherPrefs.look)
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val icon = remember(w.id) { AppWindows.icon(ctx, AppWindows.pkgOf(w)) }
        val align = linuxTitleAlign(skin)
        val drag = remember(w.id) { TitleDrag(w) }
        Row(Modifier.fillMaxSize().background(skin.title).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) Image(icon, null, Modifier.size(18.dp)) else Spacer(Modifier.size(18.dp))
            Box(Modifier.weight(1f).fillMaxHeight().padding(start = 8.dp, end = 4.dp).touches(drag::touch), contentAlignment = if (align == TextAlign.Center) Alignment.Center else Alignment.CenterStart) {
                Text(w.title, color = skin.titleInk, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontWeight = if (skin.kind == "xp" || skin.kind == "95" || skin.kind == "gnome") FontWeight.Bold else FontWeight.Normal, textAlign = align)
            }
            Caption(skin, 0) { DesktopWindows.minimize(w) }
            Caption(skin, 1) { toggleMax(w) }
            Caption(skin, 2) { DesktopWindows.close(w) }
        }
    }

    private fun toggleMax(w: DWin) {
        if (w.max) { w.max = false } else { DesktopWindows.unsnap(w); w.max = true }
        w.min = false; DesktopWindows.front(w)
    }

    /** Dragging the title moves the window (by the finger's place on the screen, as the bar itself moves); a double tap maximises; dropped at the
     *  top it fills the desktop, at a side it takes that half. */
    private class TitleDrag(val w: DWin) {
        var downX = 0f; var downY = 0f; var x0 = 0f; var y0 = 0f; var moved = false; var lastTap = 0L
        fun touch(ev: MotionEvent): Boolean {
            val d = AppWindows.density
            val a = AppWindows.area
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX; downY = ev.rawY; x0 = w.x; y0 = w.y; moved = false
                    w.min = false; DesktopWindows.front(w)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX - downX; val dy = ev.rawY - downY
                    if (!moved && kotlin.math.hypot(dx, dy) > 10 * d) {
                        moved = true
                        // a maximised or snapped window comes off at its own size, under the finger
                        if (w.max || w.restore != null) {
                            val wasMax = w.max
                            if (!DesktopWindows.unsnap(w) && wasMax) w.max = false
                            if (w.wDp <= 0f) { w.wDp = a.width() * .8f / d; w.hDp = a.height() * .6f / d }
                            w.x = (ev.rawX - a.left) / d - w.wDp / 2f; w.y = ((ev.rawY - a.top) / d - 16f).coerceAtLeast(0f)
                            x0 = w.x; y0 = w.y; downX = ev.rawX; downY = ev.rawY
                        }
                    }
                    if (moved) {
                        val aw = a.width() / d; val ah = a.height() / d
                        w.x = (x0 + dx / d).coerceIn(-w.wDp + 60f, aw - 60f)
                        w.y = (y0 + dy / d).coerceIn(0f, (ah - 40f).coerceAtLeast(0f))
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val now = SystemClock.uptimeMillis()
                        if (now - lastTap < 320) { toggleMax(w); lastTap = 0L } else lastTap = now
                    } else {
                        val edge = 12 * d
                        val aw = a.width() / d
                        when {
                            ev.rawY <= a.top + edge -> w.max = true
                            ev.rawX <= a.left + edge -> DesktopWindows.snap(w, -1, aw)
                            ev.rawX >= a.right - edge -> DesktopWindows.snap(w, 1, aw)
                        }
                    }
                }
            }
            return true
        }
    }

    // ---- the edges ----------------------------------------------------------------------------------------------------------------------------

    @Composable
    private fun Edge(w: DWin, kind: Int) {
        val skin = frameSkin(LauncherPrefs.look)
        val drag = remember(w.id, kind) { EdgeDrag(w, kind) }
        val thick = when (skin.kind) { "7", "xp" -> 4.dp; "95" -> 3.dp; else -> skin.frameWidth.coerceAtLeast(1.dp) }
        Canvas(Modifier.fillMaxSize().touches(drag::touch)) {
            val t = thick.toPx()
            val e = size
            when (kind) {
                LEFT -> drawRect(skin.frame, Offset(e.width - t, 0f), Size(t, e.height))
                RIGHT -> drawRect(skin.frame, Offset(0f, 0f), Size(t, e.height))
                else -> {
                    // the bottom edge runs under the side edges' corners too
                    val side = 8.dp.toPx()
                    drawRect(skin.frame, Offset(side - t, 0f), Size(e.width - 2 * side + 2 * t, t))
                }
            }
            if (skin.kind == "7" || skin.kind == "xp") drawRect(Color.Black.copy(alpha = .25f), when (kind) {
                LEFT -> Offset(e.width - t, 0f); RIGHT -> Offset(t - 1f, 0f); else -> Offset(0f, t - 1f)
            }, if (kind == BOTTOM) Size(e.width, 1f) else Size(1f, e.height))
        }
    }

    /** Dragging an edge resizes the window: the frame follows the finger, the app gets its new size when the finger lifts. The bottom edge's
     *  ends are the corners and resize both ways. */
    private class EdgeDrag(val w: DWin, val kind: Int) {
        var downX = 0f; var downY = 0f; var x0 = 0f; var w0 = 0f; var h0 = 0f; var corner = 0
        fun touch(ev: MotionEvent): Boolean {
            val d = AppWindows.density
            val a = AppWindows.area
            val id = AppWindows.taskId(w)
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val r = AppWindows.rectOf(w)
                    downX = ev.rawX; downY = ev.rawY; x0 = w.x; w0 = r.width() / d; h0 = r.height() / d
                    w.restore = null
                    corner = if (kind == BOTTOM) { val cz = 28 * d; if (ev.rawX < r.left + cz) -1 else if (ev.rawX > r.right - cz) 1 else 0 } else 0
                    w.min = false; DesktopWindows.front(w)
                    AppWindows.resizing = id
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - downX) / d; val dy = (ev.rawY - downY) / d
                    val minW = 200f; val minH = 160f
                    val aw = a.width() / d; val ah = a.height() / d
                    val left = kind == LEFT || corner < 0
                    val right = kind == RIGHT || corner > 0
                    if (right) w.wDp = (w0 + dx).coerceIn(minW, aw - w.x.coerceAtLeast(0f))
                    if (left) {
                        val nw = (w0 - dx).coerceIn(minW, x0 + w0)
                        w.x = x0 + w0 - nw; w.wDp = nw
                    }
                    if (kind == BOTTOM) w.hDp = (h0 + dy).coerceIn(minH, (ah - w.y).coerceAtLeast(minH))
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> AppWindows.resizing = 0
            }
            return true
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private fun Modifier.touches(f: (MotionEvent) -> Boolean): Modifier = pointerInteropFilter(onTouchEvent = f)
}
