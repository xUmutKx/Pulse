package com.supernova.launcher.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp

/**
 * Pulse: several drawer apps picked at once (from an app's menu, "Select"), then removed together.
 * While it is on, a tap on an app picks or drops it instead of opening it; the bar at the bottom counts them.
 */
object DrawerSelect {
    private val picked = LinkedHashMap<String, LaunchableApp>()
    var active = false; private set
    private var bar: View? = null
    private var count: TextView? = null
    /** Called after the picked set changed, so the drawer redraws its tiles. */
    var onChanged: (() -> Unit)? = null

    private fun key(a: LaunchableApp) = "${a.userSerial}/${a.packageName}/${a.className}"
    fun isPicked(a: LaunchableApp) = active && key(a) in picked

    fun start(act: Activity, first: LaunchableApp, uninstall: (LaunchableApp) -> Intent) {
        active = true; picked.clear(); picked[key(first)] = first
        showBar(act, uninstall); refresh()
    }

    /** True when the tap was taken by the selection. */
    fun tap(app: LaunchableApp): Boolean {
        if (!active) return false
        val k = key(app)
        if (picked.remove(k) == null) picked[k] = app
        refresh(); return true
    }

    fun stop() {
        active = false; picked.clear()
        bar?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }; bar = null; count = null
        onChanged?.invoke()
    }

    private fun refresh() { count?.text = picked.size.toString(); onChanged?.invoke() }

    private fun showBar(act: Activity, uninstall: (LaunchableApp) -> Intent) {
        bar?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }
        val d = act.resources.displayMetrics.density
        fun px(v: Int) = (v * d).toInt()
        val root = act.findViewById<FrameLayout>(android.R.id.content)
        val row = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply { cornerRadius = px(28).toFloat(); setColor(Color.argb(235, 18, 18, 18)); setStroke(px(1), Color.argb(60, 255, 255, 255)) }
            setPadding(px(18), px(8), px(10), px(8)); elevation = px(8).toFloat()
        }
        val n = TextView(act).apply { setTextColor(Color.WHITE); textSize = 16f; setPadding(0, 0, px(14), 0) }
        fun btn(icon: Int, desc: String, click: () -> Unit) = android.widget.ImageView(act).apply {
            setImageResource(icon); setColorFilter(Color.WHITE); contentDescription = desc
            setPadding(px(12), px(12), px(12), px(12)); setOnClickListener { click() }
            background = android.util.TypedValue().let { tv -> act.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true); act.getDrawable(tv.resourceId) }
        }
        row.addView(n)
        row.addView(btn(R.drawable.ic_menu_uninstall, act.getString(R.string.uninstall)) {
            val list = picked.values.toList()
            if (list.isNotEmpty()) runCatching { act.startActivities(list.map(uninstall).reversed().toTypedArray()) }
            stop()
        })
        row.addView(btn(R.drawable.ic_menu_remove_item, act.getString(android.R.string.cancel)) { stop() })
        root.addView(row, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = px(48) })
        bar = row; count = n
    }
}
