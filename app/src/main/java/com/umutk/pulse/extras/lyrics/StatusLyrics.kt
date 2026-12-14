package com.umutk.pulse.extras.lyrics

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import com.umutk.pulse.Compat
import com.umutk.pulse.features.CoverAccessibilityService

/**
 * The line being sung in the status bar, where the notification icons sit: a small dark pill right of the clock that writes the
 * line word by word (each new word slides in), and opens with a short grow when a line starts. Touches go through it.
 * Drawn as an accessibility window when the Cover service is on (above the status bar), else as an app overlay.
 */
object StatusLyrics {
    private var view: TextView? = null
    private var shown = ""
    private var lineKey = ""

    fun show(ctx: Context, line: String, sungText: String) {
        val app = ctx.applicationContext
        if (view == null && !add(app)) return
        val v = view ?: return
        val text = sungText.ifBlank { line.substringBefore(' ') }
        if (text == shown) return
        val newLine = line != lineKey
        shown = text; lineKey = line
        v.text = text
        if (newLine) {
            // a new line: the pill grows open from its left end
            v.pivotX = 0f; v.scaleX = .4f; v.alpha = 0f
            v.animate().scaleX(1f).alpha(1f).setDuration(260).setInterpolator(android.view.animation.DecelerateInterpolator(2f)).start()
        } else {
            // a word more: the text nudges up into place
            v.translationY = 6f * v.resources.displayMetrics.density; v.alpha = .7f
            v.animate().translationY(0f).alpha(1f).setDuration(160).start()
        }
    }

    private fun add(app: Context): Boolean {
        val acc = CoverAccessibilityService.instance
        if (acc == null && !Compat.canOverlay(app)) return false
        val base: Context = acc ?: app
        val wm = base.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = base.resources.displayMetrics
        val sbId = base.resources.getIdentifier("status_bar_height", "dimen", "android")
        val sbH = if (sbId > 0) base.resources.getDimensionPixelSize(sbId) else (24 * d.density).toInt()
        val type = if (acc != null) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val lp = WindowManager.LayoutParams(
            (d.widthPixels * .46f).toInt(), (sbH * .8f).toInt(), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            // right of the clock, over the notification icons
            x = (d.widthPixels * .17f).toInt(); y = (sbH * .1f).toInt()
            // clear of the camera hole
            CutoutFit.fit(wm, d.widthPixels, sbH, x, width, (d.widthPixels * .18f).toInt(), (6 * d.density).toInt()).let { (fx, fw) -> x = fx; width = fw }
            if (android.os.Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        val t = TextView(base).apply {
            setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; textSize = 12f; maxLines = 1; ellipsize = TextUtils.TruncateAt.START
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            val p = (8 * d.density).toInt(); setPadding(p, 0, p, 0)
            background = GradientDrawable().apply { setColor(0xD9000000.toInt()); cornerRadius = 40 * d.density }
        }
        if (runCatching { wm.addView(t, lp) }.isFailure) return false
        view = t; shown = ""; lineKey = ""
        return true
    }

    fun hide(ctx: Context) {
        val v = view ?: return
        view = null; shown = ""; lineKey = ""
        runCatching { (v.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeViewImmediate(v) }
    }
}
