package com.umutk.pulse.features

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View

/**
 * The open window of the screen cover: a rectangle dragged out after a long press stays uncovered, so the app below shows and takes touches there.
 * The cover is then the main window (the pages, put in the largest black part that is left, so the clock and the widgets never lie over the window) and plain black bands
 * for the other parts. A double tap on the window's frame closes the window again; a long press with no drag (a rectangle too small) does the same.
 */
internal object StandByHole {
    /** The window, kept as thousandths of the screen so it stays in place when the phone turns. */
    fun load(c: Context): IntArray? = c.getSharedPreferences("standby", Context.MODE_PRIVATE).getString("hole", null)
        ?.split(',')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 4 && it[2] > it[0] && it[3] > it[1] }?.toIntArray()
    fun save(c: Context, r: Rect?, sw: Int, sh: Int) = c.getSharedPreferences("standby", Context.MODE_PRIVATE).edit().apply {
        if (r == null || sw <= 0 || sh <= 0) remove("hole")
        else putString("hole", listOf(r.left * 1000 / sw, r.top * 1000 / sh, r.right * 1000 / sw, r.bottom * 1000 / sh).joinToString(","))
    }.apply()
    fun toRect(h: IntArray, sw: Int, sh: Int) = Rect(h[0] * sw / 1000, h[1] * sh / 1000, h[2] * sw / 1000, h[3] * sh / 1000)

    /** The four black parts around the window (top, bottom, left, right), the empty ones left out. */
    fun parts(h: Rect, sw: Int, sh: Int): List<Rect> = listOf(
        Rect(0, 0, sw, h.top), Rect(0, h.bottom, sw, sh), Rect(0, h.top, h.left, h.bottom), Rect(h.right, h.top, sw, h.bottom),
    ).filter { it.width() > 0 && it.height() > 0 }

    /** True when a point lies on the window's frame (a strip just around it). */
    fun onFrame(h: Rect, x: Float, y: Float, ring: Float): Boolean =
        RectF(h.left - ring, h.top - ring, h.right + ring, h.bottom + ring).contains(x, y) && !RectF(h).apply { inset(ring, ring) }.contains(x, y)

    /** The dashed line around the window, drawn by each black part (in screen coordinates, the part's own corner at [ox], [oy]). */
    fun drawFrame(canvas: Canvas, h: Rect, ox: Int, oy: Int, dp: Float, paint: Paint) {
        val o = 2 * dp
        canvas.save(); canvas.translate(-ox.toFloat(), -oy.toFloat())
        canvas.drawRect(h.left - o, h.top - o, h.right + o, h.bottom + o, paint)
        canvas.restore()
    }

    fun framePaint(dp: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x66FFFFFF; style = Paint.Style.STROKE; strokeWidth = 1.5f * dp
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(6 * dp, 6 * dp), 0f)
    }
}

/** One plain black part of the cover around the window, at (ox, oy) on the screen: a double tap closes (or opens the window again on its frame), a long press starts a new window. */
internal class StandByBand(c: Context, val ox: Int, val oy: Int) : View(c) {
    private val dp = resources.displayMetrics.density
    private val frame = StandByHole.framePaint(dp)
    private var selecting = false
    private val gd = GestureDetector(c, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onDoubleTap(e: MotionEvent): Boolean { StandBy.doubleTapAt(context, e.rawX, e.rawY); return true }
        override fun onLongPress(e: MotionEvent) { selecting = true; StandBy.beginSelect(context, e.rawX, e.rawY) }
    })
    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)
        StandBy.hole?.let { StandByHole.drawFrame(canvas, it, ox, oy, dp, frame) }
    }
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (selecting) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> StandBy.moveSelect(ev.rawX, ev.rawY)
                MotionEvent.ACTION_UP -> { selecting = false; StandBy.endSelect(context) }
                MotionEvent.ACTION_CANCEL -> { selecting = false; StandBy.endSelect(context, cancel = true) }
            }
            return true
        }
        gd.onTouchEvent(ev)
        return true
    }
}

/** The screen while a window is dragged out: the cover steps aside, everything is dimmed and the rectangle is clear, with a marching outline. Takes no touches. */
internal class StandBySelectView(c: Context) : View(c) {
    private val dp = resources.displayMetrics.density
    private val r = RectF()
    private var phase = 0f
    private val main = Handler(Looper.getMainLooper())
    private val dim = Paint().apply { color = 0x99000000.toInt() }
    private val clear = Paint().apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR) }
    private val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 2 * dp }
    private val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 2 * dp }
    private val march = object : Runnable { override fun run() { phase = (phase + 2 * dp) % (16 * dp); invalidate(); main.postDelayed(this, 60) } }
    init { setLayerType(LAYER_TYPE_HARDWARE, null); main.post(march) }
    fun stop() = main.removeCallbacks(march)
    fun drag(x0: Float, y0: Float, x1: Float, y1: Float) { r.set(minOf(x0, x1), minOf(y0, y1), maxOf(x0, x1), maxOf(y0, y1)); invalidate() }
    override fun onDraw(canvas: Canvas) {
        val loc = IntArray(2); getLocationOnScreen(loc)
        canvas.save(); canvas.translate(-loc[0].toFloat(), -loc[1].toFloat())
        canvas.drawRect(loc[0].toFloat(), loc[1].toFloat(), loc[0] + width.toFloat(), loc[1] + height.toFloat(), dim)
        canvas.drawRect(r, clear)
        val on = 8 * dp
        white.pathEffect = android.graphics.DashPathEffect(floatArrayOf(on, on), phase)
        black.pathEffect = android.graphics.DashPathEffect(floatArrayOf(on, on), phase + on)
        canvas.drawRect(r, black); canvas.drawRect(r, white)
        canvas.restore()
    }
}
