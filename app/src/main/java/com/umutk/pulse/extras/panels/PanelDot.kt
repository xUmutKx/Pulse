package com.umutk.pulse.extras.panels

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.compose.ui.graphics.asAndroidPath
import kotlin.math.hypot

/** The dot as it is set, on any canvas: the same drawing on the screen and in the settings. */
internal object PanelDotArt {
    val ICONS = listOf("panel", "none", "ring", "apps", "grid", "home", "add", "search", "clipboard", "toolbox", "recents", "list", "gear", "music", "camera", "folder", "widgets", "back")

    fun draw(c: Canvas, s: Float, density: Float) {
        val a = (PanelsCfg.dotAlpha * 255).toInt().coerceIn(0, 255)
        val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PanelsCfg.dotBack; alpha = a }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PanelsCfg.dotColor; alpha = a; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        val r = RectF(0f, 0f, s, s)
        when (PanelsCfg.dotShape) {
            "square" -> c.drawRoundRect(r, s * .08f, s * .08f, back)
            "squircle" -> c.drawRoundRect(r, s * .3f, s * .3f, back)
            "ring" -> { back.style = Paint.Style.STROKE; back.strokeWidth = s * .09f; c.drawCircle(s / 2, s / 2, s * .455f, back) }
            else -> c.drawCircle(s / 2, s / 2, s / 2, back)
        }
        when (PanelsCfg.dotIcon) {
            "none" -> {}
            "ring" -> { ink.style = Paint.Style.FILL; for ((k, f) in listOf(.38f to .25f, .29f to .35f, .19f to .9f)) { ink.alpha = (a * f).toInt(); c.drawCircle(s / 2, s / 2, s * k, ink) } }
            else -> PanelGlyphs.path(PanelsCfg.dotIcon)?.let { p ->
                val g = s * .54f
                c.save(); c.translate((s - g) / 2, (s - g) / 2); c.scale(g / 24f, g / 24f)
                ink.strokeWidth = 1.7f; c.drawPath(p.asAndroidPath(), ink); c.restore()
            }
        }
    }
}

/** The floating dot of the Panels service: a tap opens the panel at once, it is carried anywhere by the finger and rests at an edge. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
internal class PanelDot(c: Context, private val wm: WindowManager, private val screen: () -> Pair<Int, Int>, private val fire: (View, String, String) -> Unit) : View(c) {
    private val d = resources.displayMetrics.density
    /** The window is at least a comfortable touch size, however small the dot is drawn. */
    val box = (maxOf(PanelsCfg.dotSize, 40) * d).toInt()
    private val art = PanelsCfg.dotSize * d
    private val slop = ViewConfiguration.get(c).scaledTouchSlop

    private var x0 = 0f; private var y0 = 0f; private var lx = 0; private var ly = 0
    private var moved = false; private var held = false; private var lastTap = 0L
    private var glide: android.animation.ValueAnimator? = null

    private fun side() = if (PanelsCfg.dotX < .5f) "left" else "right"
    /** How far the window may stand outside the edge: the touch margin around a small dot, and half of the dot when it hides. */
    private fun out() = if (PanelsCfg.dotSnap) ((box - art) / 2 + if (PanelsCfg.dotHide) art / 2 else 0f).toInt() else 0

    fun place(lp: WindowManager.LayoutParams) = lp.apply {
        val (sw, sh) = screen()
        x = if (PanelsCfg.dotSnap) (if (PanelsCfg.dotX < .5f) -out() else sw - box + out()) else (PanelsCfg.dotX * (sw - box)).toInt()
        y = (PanelsCfg.dotY * (sh - box)).toInt()
    }

    override fun onDraw(c: Canvas) { val m = (box - art) / 2; c.save(); c.translate(m, m); PanelDotArt.draw(c, art, d); c.restore() }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        // the phone's back gesture shares the edge
        if (android.os.Build.VERSION.SDK_INT >= 29) systemGestureExclusionRects = listOf(android.graphics.Rect(0, 0, width, height))
    }

    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); glide?.cancel(); removeCallbacks(hold); removeCallbacks(tap) }

    private val hold = Runnable { if (!moved) { held = true; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); fire(this, PanelsCfg.dotHold, side()) } }
    private val tap = Runnable { fire(this, PanelsCfg.dotTap, side()) }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val lp = layoutParams as? WindowManager.LayoutParams ?: return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                glide?.cancel(); x0 = e.rawX; y0 = e.rawY; lx = lp.x; ly = lp.y; moved = false; held = false
                animate().scaleX(.9f).scaleY(.9f).setDuration(80).start()
                if (PanelsCfg.dotHold != "none") postDelayed(hold, PanelsCfg.holdMs.toLong())
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.rawX - x0; val dy = e.rawY - y0
                if (!moved && !held && hypot(dx, dy) > slop) { moved = true; removeCallbacks(hold) }
                if (moved) {
                    val (sw, sh) = screen()
                    lp.x = (lx + dx).toInt().coerceIn(0, (sw - box).coerceAtLeast(0)); lp.y = (ly + dy).toInt().coerceIn(0, (sh - box).coerceAtLeast(0))
                    runCatching { wm.updateViewLayout(this, lp) }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(hold); animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                if (moved) {
                    val (sw, sh) = screen()
                    PanelsCfg.dotX = (lp.x / (sw - box).toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f); PanelsCfg.dotY = (lp.y / (sh - box).toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    PanelsCfg.saveDot(context); settle(lp)
                } else if (!held && e.actionMasked == MotionEvent.ACTION_UP) {
                    val now = android.os.SystemClock.uptimeMillis()
                    // no double-tap action: the panel comes with no wait at all
                    if (PanelsCfg.dotDbl == "none") tap.run()
                    else if (now - lastTap < 280) { removeCallbacks(tap); lastTap = 0; fire(this, PanelsCfg.dotDbl, side()) }
                    else { lastTap = now; postDelayed(tap, 280) }
                }
            }
        }
        return true
    }

    private fun settle(lp: WindowManager.LayoutParams) {
        if (!PanelsCfg.dotSnap) return
        val (sw, _) = screen()
        glide = android.animation.ValueAnimator.ofInt(lp.x, if (PanelsCfg.dotX < .5f) -out() else sw - box + out()).apply {
            duration = 240; interpolator = android.view.animation.DecelerateInterpolator(1.6f)
            addUpdateListener { lp.x = it.animatedValue as Int; runCatching { wm.updateViewLayout(this@PanelDot, lp) } }
            start()
        }
    }
}
