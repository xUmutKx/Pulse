package com.umutk.pulse.features

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout

/**
 * Widgets on the lock screen (as LockscreenWidgets does it): any app's home-screen widgets in a card over the lock screen.
 * The card is an accessibility window of the Cover service, so it sits above the keyguard; it comes up with a short rise and
 * fade when the screen turns on locked, goes when the phone is unlocked or turned off, and touches outside it reach the lock screen.
 * The widgets are bound to the launcher's own widget host, so their ids and updates are the same everywhere.
 */
object LockWidgets {
    private fun sp(c: Context) = c.getSharedPreferences("lock_widgets", Context.MODE_PRIVATE)
    fun on(c: Context) = sp(c).getBoolean("on", false)
    fun setOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("on", v).apply()
    /** Where the card's top edge sits, as a part of the screen height. */
    fun top(c: Context) = sp(c).getFloat("top", .42f)
    fun setTop(c: Context, v: Float) = sp(c).edit().putFloat("top", v).apply()
    /** "rise" (up and fade), "fade", "scale" or "none". */
    fun anim(c: Context) = sp(c).getString("anim", "rise") ?: "rise"
    fun setAnim(c: Context, v: String) = sp(c).edit().putString("anim", v).apply()
    fun ids(c: Context): List<Int> = sp(c).getString("ids", "").orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }
    private fun setIds(c: Context, l: List<Int>) = sp(c).edit().putString("ids", l.joinToString(",")).apply()
    fun add(c: Context, id: Int) = setIds(c, ids(c) + id)
    fun remove(c: Context, id: Int) {
        runCatching { com.umutk.pulse.extras.launcher.LauncherWidgetHost.get(c).deleteAppWidgetId(id) }
        setIds(c, ids(c) - id)
    }

    private var root: View? = null
    private var wmOf: WindowManager? = null

    private fun locked(c: Context) = runCatching { (c.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager).isKeyguardLocked }.getOrDefault(false)

    /** Screen and unlock events from the Cover service. */
    fun onEvent(acc: android.accessibilityservice.AccessibilityService, action: String?) {
        when (action) {
            Intent.ACTION_SCREEN_ON -> if (on(acc) && locked(acc)) show(acc)
            Intent.ACTION_SCREEN_OFF, Intent.ACTION_USER_PRESENT -> hide()
        }
    }

    fun show(acc: android.accessibilityservice.AccessibilityService) {
        if (root != null) return
        val list = ids(acc).filter { AppWidgetManager.getInstance(acc).getAppWidgetInfo(it) != null }
        if (list.isEmpty()) return
        val host = com.umutk.pulse.extras.launcher.LauncherWidgetHost.get(acc)
        runCatching { host.startListening() }
        val wm = acc.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = acc.resources.displayMetrics
        val w = (d.widthPixels * .92f).toInt()
        val mgr = AppWidgetManager.getInstance(acc)
        val row = LinearLayout(acc).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val pad = (10 * d.density).toInt()
        var tallest = 0
        for (id in list) {
            val info = mgr.getAppWidgetInfo(id) ?: continue
            // each widget is the card's width, as tall as its maker asked (at most 42% of the screen)
            val ww = w - 2 * pad
            val hh = (info.minHeight.coerceAtLeast(60) * d.density).toInt().coerceAtMost((d.heightPixels * .42f).toInt())
            tallest = maxOf(tallest, hh)
            val v = runCatching { host.createView(acc.applicationContext, id, info) }.getOrNull() ?: continue
            runCatching { v.updateAppWidgetSize(android.os.Bundle(), (ww / d.density).toInt(), (hh / d.density).toInt(), (ww / d.density).toInt(), (hh / d.density).toInt()) }
            row.addView(v, LinearLayout.LayoutParams(ww, hh).apply { marginEnd = pad })
        }
        if (row.childCount == 0) return
        // more than one: they scroll sideways, one card wide each
        val scroller = HorizontalScrollView(acc).apply { isHorizontalScrollBarEnabled = false; addView(row) }
        val card = FrameLayout(acc).apply {
            setPadding(pad, pad, 0, pad)
            background = GradientDrawable().apply { setColor(0x59000000); cornerRadius = 24 * d.density }
            addView(scroller)
        }
        val lp = WindowManager.LayoutParams(
            w, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            // touches on the card reach the widgets, the rest go to the lock screen; it never takes the keys
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = (d.heightPixels * top(acc)).toInt() }
        if (runCatching { wm.addView(card, lp) }.isFailure) return
        root = card; wmOf = wm
        when (anim(acc)) {
            "none" -> Unit
            "fade" -> { card.alpha = 0f; card.animate().alpha(1f).setDuration(240).start() }
            "scale" -> { card.alpha = 0f; card.scaleX = .86f; card.scaleY = .86f; card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(280).setInterpolator(android.view.animation.OvershootInterpolator(1.2f)).start() }
            else -> { card.alpha = 0f; card.translationY = 60 * d.density; card.animate().alpha(1f).translationY(0f).setDuration(320).setInterpolator(android.view.animation.DecelerateInterpolator(2f)).start() }
        }
    }

    fun hide() {
        val v = root ?: return
        val wm = wmOf
        root = null; wmOf = null
        runCatching { wm?.removeViewImmediate(v) }
    }
}
