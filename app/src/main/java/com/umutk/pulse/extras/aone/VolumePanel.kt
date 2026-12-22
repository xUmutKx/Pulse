package com.umutk.pulse.extras.aone

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.*
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.graphics.PathParser
import kotlin.math.roundToInt

/** A'nın kendi ses paneli ayarları. */
data class VpStyle(
    val left: Boolean, val y: Float, val width: Int, val height: Int, val radius: Int,
    val color: Int, val alpha: Float, val extra: List<Int>, val timeout: Int,
    val look: String, val anim: String,
) {
    /** Kapalıyken medya + zil; açılınca seçili diğerleri. */
    fun streams(expanded: Boolean) = if (expanded) BASE + extra else BASE

    companion object {
        val BASE = listOf(AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING)
        val COLORS = listOf("FFFFFF", "D71921", "00C853", "2962FF", "FFC400", "C51162")
        val LOOKS = listOf("pill" to "Dolgun", "line" to "İnce", "dots" to "Noktalı")
        val ANIMS = listOf("none" to "Yok", "rgb" to "RGB kenar", "glow" to "Parıltı")
        fun load(c: Context) = VpStyle(
            Rules.str(c, "vp_side", "right") == "left",
            Rules.str(c, "vp_y", "0.3").toFloat(),
            Rules.str(c, "vp_w", "48").toInt(),
            Rules.str(c, "vp_h", "230").toInt(),
            Rules.str(c, "vp_r", "26").toInt(),
            Color.parseColor("#" + Rules.str(c, "vp_color", "FFFFFF")),
            Rules.str(c, "vp_alpha", "0.92").toFloat(),
            listOfNotNull(
                AudioManager.STREAM_NOTIFICATION.takeIf { Rules.flag(c, "vp_notif", true) },
                AudioManager.STREAM_SYSTEM.takeIf { Rules.flag(c, "vp_system", true) },
                AudioManager.STREAM_ALARM.takeIf { Rules.flag(c, "vp_alarm", true) },
            ),
            Rules.str(c, "vp_timeout", "3").toInt(),
            Rules.str(c, "vp_look", "pill"),
            Rules.str(c, "vp_anim", "none"),
        )
    }
}

/** Material ikon yolları (24x24). */
private object Glyph {
    val music = "M12,3v10.55c-0.59,-0.34 -1.27,-0.55 -2,-0.55 -2.21,0 -4,1.79 -4,4s1.79,4 4,4 4,-1.79 4,-4V7h4V3h-6z"
    val ring = "M7.58,4.08L6.15,2.65C3.75,4.48 2.17,7.3 2.03,10.5h2c0.15,-2.65 1.51,-4.97 3.55,-6.42zM19.97,10.5h2c-0.15,-3.2 -1.73,-6.02 -4.12,-7.85l-1.42,1.43c2.02,1.45 3.39,3.77 3.54,6.42zM18,11c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2v-5zM12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.89,2 2,2z"
    val bell = "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.9,2 2,2zM18,16v-5c0,-3.07 -1.63,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.64,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"
    val alarm = "M22,5.72l-4.6,-3.86 -1.29,1.53 4.6,3.86zM7.88,3.39L6.6,1.86 2,5.71l1.29,1.53zM12.5,8H11v6l4.75,2.85 0.75,-1.23 -4,-2.37zM12,4c-4.97,0 -9,4.03 -9,9s4.02,9 9,9c4.97,0 9,-4.03 9,-9s-4.03,-9 -9,-9zM12,20c-3.87,0 -7,-3.13 -7,-7s3.13,-7 7,-7 7,3.13 7,7 -3.13,7 -7,7z"
    val system = "M17,1.01L7,1c-1.1,0 -2,0.9 -2,2v18c0,1.1 0.9,2 2,2h10c1.1,0 2,-0.9 2,-2V3c0,-1.1 -0.9,-1.99 -2,-1.99zM17,19H7V5h10v14z"
    val call = "M6.62,10.79c1.44,2.83 3.76,5.14 6.59,6.59l2.2,-2.2c0.27,-0.27 0.67,-0.36 1.02,-0.24 1.12,0.37 2.33,0.57 3.57,0.57 0.55,0 1,0.45 1,1V20c0,0.55 -0.45,1 -1,1 -9.39,0 -17,-7.61 -17,-17 0,-0.55 0.45,-1 1,-1h3.5c0.55,0 1,0.45 1,1 0,1.25 0.2,2.45 0.57,3.57 0.11,0.35 0.03,0.74 -0.25,1.02z"
    val mute = "M16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v2.21l2.45,2.45c0.03,-0.2 0.05,-0.41 0.05,-0.63zM4.27,3L3,4.27 7.73,9H3v6h4l5,5v-6.73l4.25,4.25c-0.67,0.52 -1.42,0.93 -2.25,1.18v2.06c1.38,-0.31 2.63,-0.95 3.69,-1.81L19.73,21 21,19.73l-9,-9L4.27,3zM12,4L9.91,6.09 12,8.18V4z"
    val more = "M7.41,8.59L12,13.17l4.59,-4.58L18,10l-6,6 -6,-6z"
    val less = "M7.41,15.41L12,10.83l4.59,4.58L18,14l-6,-6 -6,6z"
    fun of(stream: Int) = when (stream) {
        AudioManager.STREAM_MUSIC -> music; AudioManager.STREAM_RING -> ring; AudioManager.STREAM_ALARM -> alarm
        AudioManager.STREAM_SYSTEM -> system; AudioManager.STREAM_VOICE_CALL -> call; else -> bell
    }
    private val cache = HashMap<String, Path>()
    fun path(d: String) = cache.getOrPut(d) { PathParser.createPathFromPathData(d) }
}

/**
 * Panelin kendisi. Hem gerçek katmanda hem de ayar ekranındaki canlı önizlemede aynı görünüm çizilir.
 */
class VolumeBars(
    c: Context,
    var style: VpStyle,
    private val level: (Int) -> Float,
    private val set: (Int, Float) -> Unit,
    private val touched: () -> Unit = {},
    private val resized: () -> Unit = {},
) : View(c) {
    var expanded = false
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    private val d = resources.displayMetrics.density
    private val gap = 8 * d
    private val foot = 34 * d
    private var drag = -1

    val panelWidth get() = style.streams(expanded).size.let { (style.width * d * it + gap * (it + 1)).toInt() }
    val panelHeight get() = (style.height * d + foot).toInt()

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(panelWidth, panelHeight)

    private fun icon(c: Canvas, data: String, cx: Float, cy: Float, size: Float, color: Int) {
        p.shader = null; p.style = Paint.Style.FILL; p.color = color
        c.save(); c.translate(cx - size / 2, cy - size / 2); c.scale(size / 24f, size / 24f); c.drawPath(Glyph.path(data), p); c.restore()
    }

    override fun onDraw(canvas: Canvas) {
        val s = style
        val t = (System.currentTimeMillis() % 4000) / 4000f
        val rad = s.radius * d
        r.set(0f, 0f, width.toFloat(), height.toFloat())
        p.shader = null; p.style = Paint.Style.FILL; p.color = Color.BLACK; p.alpha = (s.alpha * 235).toInt()
        canvas.drawRoundRect(r, rad, rad, p)
        if (s.anim != "none") {
            p.style = Paint.Style.STROKE; p.strokeWidth = 3 * d; p.alpha = 255
            r.inset(1.5f * d, 1.5f * d)
            if (s.anim == "rgb") {
                val m = Matrix().apply { setRotate(t * 360f, width / 2f, height / 2f) }
                p.shader = SweepGradient(width / 2f, height / 2f, intArrayOf(Color.RED, Color.MAGENTA, Color.BLUE, Color.CYAN, Color.GREEN, Color.YELLOW, Color.RED), null).apply { setLocalMatrix(m) }
            } else {
                p.color = s.color; p.alpha = (110 + 145 * (0.5 + 0.5 * Math.sin(t * 2 * Math.PI))).toInt()
            }
            canvas.drawRoundRect(r, rad, rad, p)
            p.shader = null; p.style = Paint.Style.FILL
        }
        val bw = s.width * d
        val bottom = height - foot
        val inner = (rad - gap).coerceAtLeast(6 * d)
        s.streams(expanded).forEachIndexed { i, st ->
            val x = gap + i * (bw + gap)
            val cx = x + bw / 2
            val lv = level(st).coerceIn(0f, 1f)
            val h = bottom - gap
            p.style = Paint.Style.FILL; p.shader = null
            when (s.look) {
                "line" -> {
                    val top = gap + 10 * d; val end = bottom - 30 * d
                    val y = end - (end - top) * lv
                    p.color = Color.WHITE; p.alpha = 45; r.set(cx - 2.5f * d, top, cx + 2.5f * d, end); canvas.drawRoundRect(r, 3 * d, 3 * d, p)
                    p.color = s.color; r.set(cx - 2.5f * d, y, cx + 2.5f * d, end); canvas.drawRoundRect(r, 3 * d, 3 * d, p)
                    canvas.drawCircle(cx, y, 9 * d, p)
                    icon(canvas, if (lv == 0f) Glyph.mute else Glyph.of(st), cx, bottom - 12 * d, 20 * d, Color.WHITE)
                }
                "dots" -> {
                    val n = 14
                    val top = gap + 6 * d; val end = bottom - 30 * d
                    val lit = (lv * n).roundToInt()
                    for (k in 0 until n) {
                        p.color = if (k < lit) s.color else Color.WHITE; p.alpha = if (k < lit) 255 else 40
                        canvas.drawCircle(cx, end - (end - top) * k / (n - 1), minOf(bw / 7, (end - top) / n / 2.4f), p)
                    }
                    icon(canvas, if (lv == 0f) Glyph.mute else Glyph.of(st), cx, bottom - 12 * d, 20 * d, Color.WHITE)
                }
                else -> {
                    r.set(x, gap, x + bw, bottom)
                    p.color = Color.WHITE; p.alpha = 36
                    canvas.drawRoundRect(r, inner, inner, p)
                    p.color = s.color; p.alpha = (s.alpha * 255).toInt()
                    canvas.save(); canvas.clipRect(x, gap + h * (1 - lv), x + bw, bottom); canvas.drawRoundRect(r, inner, inner, p); canvas.restore()
                    icon(canvas, if (lv == 0f) Glyph.mute else Glyph.of(st), cx, bottom - 18 * d, 20 * d, if (lv > 0.16f) Color.BLACK else Color.WHITE)
                }
            }
        }
        icon(canvas, if (expanded) Glyph.less else Glyph.more, width / 2f, height - foot / 2, 22 * d, Color.WHITE)
        if (s.anim != "none" && isShown) postInvalidateOnAnimation()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val s = style
        if (e.action == MotionEvent.ACTION_DOWN) {
            parent?.requestDisallowInterceptTouchEvent(true)
            if (e.y > height - foot) { expanded = !expanded; requestLayout(); invalidate(); resized(); touched(); return true }
            val list = s.streams(expanded)
            drag = ((e.x - gap / 2) / (s.width * d + gap)).toInt().coerceIn(0, list.lastIndex)
        }
        val list = s.streams(expanded)
        if (drag in list.indices && (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE)) {
            val bottom = height - foot
            set(list[drag], 1f - ((e.y - gap) / (bottom - gap)).coerceIn(0f, 1f))
            invalidate(); touched()
        }
        if (e.action == MotionEvent.ACTION_UP || e.action == MotionEvent.ACTION_CANCEL) drag = -1
        return true
    }
}

/** Erişilebilirlik katmanında ses paneli. */
class VolumePanel(private val service: AccessibilityService) {
    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val am = service.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val main = Handler(Looper.getMainLooper())
    private var view: VolumeBars? = null
    private var lp: WindowManager.LayoutParams? = null
    private val hide = Runnable { dismiss() }

    fun show() {
        val s = VpStyle.load(service)
        val d = service.resources.displayMetrics.density
        val old = view
        if (old == null) {
            lateinit var v: VolumeBars
            v = object {
                fun make() = VolumeBars(service, s,
                    { st -> am.getStreamVolume(st) / am.getStreamMaxVolume(st).coerceAtLeast(1).toFloat() },
                    { st, l -> runCatching { am.setStreamVolume(st, (l * am.getStreamMaxVolume(st)).roundToInt(), 0) } },
                    { schedule() },
                    { lp?.let { it.width = v.panelWidth; runCatching { wm.updateViewLayout(v, it) } } })
            }.make()
            v.setOnTouchListener { _, e -> if (e.action == MotionEvent.ACTION_OUTSIDE) { dismiss(); true } else false }
            val params = WindowManager.LayoutParams(
                v.panelWidth, v.panelHeight, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, PixelFormat.TRANSLUCENT)
            params.gravity = Gravity.TOP or if (s.left) Gravity.START else Gravity.END
            params.x = (8 * d).toInt()
            params.y = (service.resources.displayMetrics.heightPixels * s.y).toInt()
            v.alpha = 0f
            v.translationX = (if (s.left) -1 else 1) * 40 * d
            runCatching { wm.addView(v, params); view = v; lp = params }
            v.animate().alpha(1f).translationX(0f).setDuration(180).start()
        } else old.invalidate()
        schedule()
    }

    fun dismiss() {
        main.removeCallbacks(hide)
        val v = view ?: return
        view = null
        v.animate().alpha(0f).setDuration(150).withEndAction { runCatching { wm.removeView(v) } }.start()
    }

    private fun schedule() { main.removeCallbacks(hide); main.postDelayed(hide, (view?.style?.timeout ?: 3) * 1000L) }
}
