package com.umutk.pulse.extras.aone

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.roundToInt

/** A'nın kendi ses paneli ayarları. */
data class VpStyle(
    val left: Boolean, val y: Float, val width: Int, val height: Int, val radius: Int,
    val color: Int, val alpha: Float, val streams: List<Int>, val timeout: Int,
) {
    companion object {
        val COLORS = listOf("FFFFFF", "D71921", "00C853", "2962FF", "FFC400", "C51162")
        fun load(c: Context) = VpStyle(
            Rules.str(c, "vp_side", "right") == "left",
            Rules.str(c, "vp_y", "0.35").toFloat(),
            Rules.str(c, "vp_w", "44").toInt(),
            Rules.str(c, "vp_h", "220").toInt(),
            Rules.str(c, "vp_r", "22").toInt(),
            Color.parseColor("#" + Rules.str(c, "vp_color", "FFFFFF")),
            Rules.str(c, "vp_alpha", "0.92").toFloat(),
            listOfNotNull(
                AudioManager.STREAM_MUSIC,
                AudioManager.STREAM_RING.takeIf { Rules.flag(c, "vp_ring", true) },
                AudioManager.STREAM_NOTIFICATION.takeIf { Rules.flag(c, "vp_notif") },
                AudioManager.STREAM_ALARM.takeIf { Rules.flag(c, "vp_alarm") },
            ),
            Rules.str(c, "vp_timeout", "3").toInt(),
        )
    }
}

/** Erişilebilirlik katmanında dikey ses çubukları. */
class VolumePanel(private val service: AccessibilityService) {
    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val am = service.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val main = Handler(Looper.getMainLooper())
    private var view: View? = null
    private var style: VpStyle? = null
    private val hide = Runnable { dismiss() }

    fun show() {
        val s = VpStyle.load(service).also { style = it }
        val d = service.resources.displayMetrics.density
        if (view == null) {
            val v = Bars(service)
            val w = ((s.width * s.streams.size + 8 * (s.streams.size + 1)) * d).toInt()
            val lp = WindowManager.LayoutParams(
                w, (s.height * d).toInt(), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT
            )
            lp.gravity = Gravity.TOP or if (s.left) Gravity.START else Gravity.END
            lp.x = (8 * d).toInt()
            lp.y = (service.resources.displayMetrics.heightPixels * s.y).toInt()
            v.alpha = 0f
            v.translationX = (if (s.left) -1 else 1) * 40 * d
            runCatching { wm.addView(v, lp); view = v }
            v.animate().alpha(1f).translationX(0f).setDuration(180).start()
        }
        view?.invalidate()
        schedule()
    }

    fun dismiss() {
        main.removeCallbacks(hide)
        val v = view ?: return
        view = null
        v.animate().alpha(0f).setDuration(150).withEndAction { runCatching { wm.removeView(v) } }.start()
    }

    private fun schedule() { main.removeCallbacks(hide); main.postDelayed(hide, (style?.timeout ?: 3) * 1000L) }

    private inner class Bars(c: Context) : View(c) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val r = RectF()

        override fun onDraw(canvas: Canvas) {
            val s = style ?: return
            val d = resources.displayMetrics.density
            p.color = Color.BLACK; p.alpha = (s.alpha * 235).toInt()
            r.set(0f, 0f, width.toFloat(), height.toFloat())
            canvas.drawRoundRect(r, s.radius * d, s.radius * d, p)
            val gap = 8 * d
            val bw = s.width * d
            s.streams.forEachIndexed { i, st ->
                val x = gap + i * (bw + gap)
                val rad = (s.radius * d - gap).coerceAtLeast(4 * d)
                p.color = Color.WHITE; p.alpha = 36
                r.set(x, gap, x + bw, height - gap)
                canvas.drawRoundRect(r, rad, rad, p)
                val max = am.getStreamMaxVolume(st).coerceAtLeast(1)
                val level = am.getStreamVolume(st) / max.toFloat()
                p.color = s.color; p.alpha = (s.alpha * 255).toInt()
                canvas.save()
                canvas.clipRect(x, gap + (height - 2 * gap) * (1 - level), x + bw, height - gap)
                canvas.drawRoundRect(r, rad, rad, p)
                canvas.restore()
                p.color = if (level > 0.12f) Color.BLACK else Color.WHITE; p.alpha = 255
                p.textAlign = Paint.Align.CENTER; p.textSize = 14 * d
                val glyph = when (st) { AudioManager.STREAM_MUSIC -> "♪"; AudioManager.STREAM_RING -> "☎"; AudioManager.STREAM_ALARM -> "⏰"; else -> "✉" }
                canvas.drawText(glyph, x + bw / 2, height - gap - 8 * d, p)
            }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            val s = style ?: return false
            if (e.action == MotionEvent.ACTION_OUTSIDE) { dismiss(); return false }
            val d = resources.displayMetrics.density
            val gap = 8 * d
            val i = ((e.x - gap / 2) / (s.width * d + gap)).toInt().coerceIn(0, s.streams.lastIndex)
            val st = s.streams[i]
            val level = 1f - ((e.y - gap) / (height - 2 * gap)).coerceIn(0f, 1f)
            runCatching { am.setStreamVolume(st, (level * am.getStreamMaxVolume(st)).roundToInt(), 0) }
            invalidate(); schedule()
            return true
        }
    }
}
