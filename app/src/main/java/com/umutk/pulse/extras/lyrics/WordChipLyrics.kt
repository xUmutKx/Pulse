package com.umutk.pulse.extras.lyrics

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import com.umutk.pulse.Compat
import com.umutk.pulse.features.CoverAccessibilityService

/**
 * A lyrics type of its own, off by default: at the top left of the status bar, beside the live notification, the words of the line come one after another
 * as they are sung, in Pulse's font (Inter, as the player and the lyrics). The word being sung is white and the ones before it fade back; each new word
 * slides in from the right and a new line starts fresh. Only lyrics with word or syllable times show here (a song with line times only leaves it empty).
 * Touches go through it. Drawn as an accessibility window when the Cover service is on (above the status bar), else as an app overlay.
 */
object WordChipLyrics {
    private var view: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var lineKey: LyricLine? = null
    private var wordAt = -1
    private var idleSince = 0L

    val showing get() = view != null

    /** The word [wi] of [line] is being sung now. */
    fun show(ctx: Context, line: LyricLine, wi: Int) {
        val app = ctx.applicationContext
        if (view == null && !add(app)) return
        val v = view ?: return
        idleSince = 0L
        val newLine = line != lineKey
        if (!newLine && wi == wordAt) return
        lineKey = line; wordAt = wi
        v.text = text(line, wi)
        v.animate().cancel()
        val d = v.resources.displayMetrics.density
        if (newLine) {
            // a new line: the strip opens from its left end
            v.pivotX = 0f; v.scaleX = .6f; v.alpha = 0f; v.translationX = 0f
            v.animate().scaleX(1f).alpha(1f).setDuration(220).setInterpolator(DecelerateInterpolator(2f)).start()
        } else {
            // the next word: everything moves left as the word comes in from the right
            v.scaleX = 1f; v.translationX = 14f * d; v.alpha = .75f
            v.animate().translationX(0f).alpha(1f).setDuration(170).setInterpolator(DecelerateInterpolator()).start()
        }
    }

    /** No word being sung (a pause between lines): the last words stay two seconds, then the strip goes until the next word. */
    fun idle(ctx: Context) {
        if (view == null) return
        val t = android.os.SystemClock.elapsedRealtime()
        if (idleSince == 0L) idleSince = t else if (t - idleSince > 2000L) hide(ctx)
    }

    /** The words sung so far of the line, the one being sung white and the ones before it dimmer the further back they are. */
    private fun text(line: LyricLine, wi: Int): CharSequence {
        val words = line.words.take(wi + 1)
        val sb = SpannableStringBuilder()
        words.forEachIndexed { i, w ->
            val start = sb.length
            sb.append(w.text)
            val back = wi - i
            val a = when (back) { 0 -> 0xFF; 1 -> 0xB0; 2 -> 0x80; else -> 0x58 }
            sb.setSpan(ForegroundColorSpan(Color.argb(a, 255, 255, 255)), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        // the spaces the words carry at either end are dropped (the colours stay with their letters)
        while (sb.isNotEmpty() && sb[0].isWhitespace()) sb.delete(0, 1)
        while (sb.isNotEmpty() && sb[sb.length - 1].isWhitespace()) sb.delete(sb.length - 1, sb.length)
        return sb
    }

    /** Pulse's font, bold: Inter at weight 700 (the variable font's own bold). */
    private fun font(c: Context): Typeface {
        val inter = runCatching { androidx.core.content.res.ResourcesCompat.getFont(c, com.umutk.pulse.R.font.inter_regular) }.getOrNull() ?: return Typeface.DEFAULT_BOLD
        return if (android.os.Build.VERSION.SDK_INT >= 28) Typeface.create(inter, 700, false) else Typeface.create(inter, Typeface.BOLD)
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
            (d.widthPixels * .34f).toInt(), (sbH * .78f).toInt(), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            // top left, beside the clock and the live notification (the place is a setting)
            x = (d.widthPixels * LiveLyrics.wordChipX(app)).toInt(); y = (sbH * .11f).toInt()
            // clear of the camera hole
            CutoutFit.fit(wm, d.widthPixels, sbH, x, width, (d.widthPixels * .16f).toInt(), (6 * d.density).toInt()).let { (fx, fw) -> x = fx; width = fw }
            if (android.os.Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        val t = TextView(base).apply {
            setTextColor(Color.WHITE); typeface = font(base); textSize = 12.5f; maxLines = 1; isSingleLine = true; ellipsize = TextUtils.TruncateAt.START
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            includeFontPadding = false
            val p = (9 * d.density).toInt(); setPadding(p, 0, p, 0)
            // a dark chip like the live notification's, so the white words read on any status bar
            background = GradientDrawable().apply { setColor(0xE6000000.toInt()); cornerRadius = 40 * d.density }
        }
        if (runCatching { wm.addView(t, lp) }.isFailure) return false
        view = t; params = lp; lineKey = null; wordAt = -1; idleSince = 0L
        return true
    }

    /** The place setting changed: the strip moves at once. */
    fun place(ctx: Context) {
        val v = view ?: return
        val lp = params ?: return
        val wm = v.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = v.resources.displayMetrics
        val sbId = v.resources.getIdentifier("status_bar_height", "dimen", "android")
        val sbH = if (sbId > 0) v.resources.getDimensionPixelSize(sbId) else (24 * d.density).toInt()
        CutoutFit.fit(wm, d.widthPixels, sbH, (d.widthPixels * LiveLyrics.wordChipX(ctx)).toInt(), (d.widthPixels * .34f).toInt(), (d.widthPixels * .16f).toInt(), (6 * d.density).toInt())
            .let { (fx, fw) -> lp.x = fx; lp.width = fw }
        runCatching { wm.updateViewLayout(v, lp) }
    }

    fun hide(ctx: Context) {
        val v = view ?: return
        view = null; params = null; lineKey = null; wordAt = -1; idleSince = 0L
        runCatching { (v.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeViewImmediate(v) }
    }
}
