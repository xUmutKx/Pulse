package com.umutk.pulse.extras.island

import android.app.Dialog
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager

/**
 * The window the island lives in. Normally a plain overlay view; when the look's set asks for the launcher's blur (Android 12+, and the phone allows blur
 * between windows), the island moves into a window of its own whose background blurs what is under it, with the island's own corners.
 */
internal class IslandWindow(private val c: Context, private val v: IslandView) {
    private val wm = c.getSystemService(WindowManager::class.java)
    private val d = c.resources.displayMetrics.density
    private var dialog: Dialog? = null
    private var plain = false
    private var glass: GradientDrawable? = null
    private var lastR = -1f
    val blurred get() = dialog != null

    private val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

    private val lp = WindowManager.LayoutParams(1, 1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        title = "Pulse island"
    }

    /** Whether the look wants the blur and the phone can do it now. */
    private fun wantBlur(): Boolean = Build.VERSION.SDK_INT >= 31 && IslandStyle.of(c, v.look).blur && runCatching { wm.isCrossWindowBlurEnabled }.getOrDefault(false)

    private fun blurPx(): Int { val s = IslandStyle.of(c, v.look); return if (s.blurDp >= 0f) (s.blurDp * d).toInt().coerceIn(1, 150) else IslandStyle.launcherBlurPx(c) }

    /** Puts the island on the screen, blurred or plain; false when the system would not take the window. */
    fun attach(): Boolean {
        if (wantBlur() && attachBlurred()) return true
        v.blurHost = false
        return runCatching { wm.addView(v, lp); plain = true }.isSuccess
    }

    private fun attachBlurred(): Boolean = runCatching {
        val dl = Dialog(c, android.R.style.Theme_Translucent_NoTitleBar)
        val w = dl.window ?: return false
        w.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
        w.addFlags(flags)
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        w.setGravity(Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        if (Build.VERSION.SDK_INT >= 28) w.attributes = w.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES; title = "Pulse island" }
        dl.setCancelable(false); dl.setCanceledOnTouchOutside(false)
        (v.parent as? ViewGroup)?.removeView(v)
        dl.setContentView(v, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val g = GradientDrawable().apply { setColor(0x01000000); cornerRadius = 0f }
        glass = g; lastR = -1f
        w.setBackgroundDrawable(g)
        w.decorView.setPadding(0, 0, 0, 0)
        v.blurHost = true
        dl.show()
        if (Build.VERSION.SDK_INT >= 31) w.setBackgroundBlurRadius(blurPx())
        dialog = dl
        true
    }.getOrElse { v.blurHost = false; dialog = null; false }

    fun detach() {
        dialog?.let { runCatching { it.dismiss() } }; dialog = null
        if (plain) runCatching { wm.removeView(v) }; plain = false
        (v.parent as? ViewGroup)?.removeView(v)
    }

    /** The look's set changed: the blur may come or go. */
    fun restyle() {
        val want = wantBlur()
        if (want != blurred) { detach(); attach() }
        else dialog?.window?.let { if (Build.VERSION.SDK_INT >= 31) it.setBackgroundBlurRadius(blurPx()) }
    }

    /** The island's size this frame (and how far an opened notch-style card pulls the window up to the top edge and to the middle). */
    fun size(w: Int, h: Int) {
        val pull = v.notchPull
        lp.width = w; lp.height = h
        lp.x = (IslandPrefs.x * d * (1f - pull)).toInt(); lp.y = (IslandPrefs.top * d * (1f - pull)).toInt()
        val dl = dialog
        if (dl != null) {
            val win = dl.window ?: return
            win.attributes = win.attributes.apply { width = lp.width; height = lp.height; x = lp.x; y = lp.y }
            // the blur follows the island's corners (one radius for all four: the largest)
            val r = v.corners().max()
            if (kotlin.math.abs(r - lastR) > .75f) { lastR = r; glass?.cornerRadius = r; glass?.let { win.setBackgroundDrawable(it) } }
        } else if (plain) runCatching { wm.updateViewLayout(v, lp) }
    }
}
