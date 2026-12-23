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
    /** The same for the apps of the folder that stands open. */
    var onFolderChanged: (() -> Unit)? = null

    /** The open folder's window: it covers the whole screen, so the bar stands in it while it is open (behind it, a tap on the bar only closed the folder). */
    private var folder: FrameLayout? = null
    private var home: android.view.ViewGroup? = null
    private var group: com.supernova.launcher.data.DrawerGroup? = null
    fun folderOpened(root: FrameLayout?, of: com.supernova.launcher.data.DrawerGroup, changed: () -> Unit) { folder = root; group = of; onFolderChanged = changed; placeBar() }
    fun folderClosed(root: View?) { if (root != null && folder !== root) return; folder = null; group = null; onFolderChanged = null; placeBar() }
    private fun placeBar() {
        val b = bar ?: return
        val to = folder ?: home ?: return
        if (b.parent === to) return
        (b.parent as? android.view.ViewGroup)?.removeView(b)
        val bottom = (48 * b.resources.displayMetrics.density).toInt()
        to.addView(b, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = bottom })
    }

    private fun key(a: LaunchableApp) = "${a.userSerial}/${a.packageName}/${a.className}"
    fun isPicked(a: LaunchableApp) = active && key(a) in picked

    fun start(act: Activity, first: LaunchableApp, makeFolder: (List<LaunchableApp>, com.supernova.launcher.data.DrawerGroup?) -> Unit, uninstall: (LaunchableApp) -> Intent) {
        active = true; picked.clear(); picked[key(first)] = first
        showBar(act, makeFolder, uninstall); refresh()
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
        bar?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }; bar = null; count = null; home = null
        onChanged?.invoke(); onFolderChanged?.invoke()
    }

    private fun refresh() { count?.text = count?.context?.getString(R.string.select_count, picked.size) ?: picked.size.toString(); onChanged?.invoke(); onFolderChanged?.invoke() }

    /** The tick on a tile while picking: an empty ring on every tile, a filled circle with a check on the picked ones. */
    private class Badge(val on: Boolean, val d: Float) : android.graphics.drawable.Drawable() {
        private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: android.graphics.Canvas) {
            val b = bounds; val r = 11 * d; val cx = b.right - r - 6 * d; val cy = b.top + r + 6 * d
            p.style = android.graphics.Paint.Style.FILL; p.color = if (on) Color.rgb(0x3D, 0x8B, 0xFF) else Color.argb(90, 0, 0, 0)
            c.drawCircle(cx, cy, r, p)
            p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = 2 * d; p.color = Color.WHITE
            c.drawCircle(cx, cy, r, p)
            if (on) {
                p.strokeCap = android.graphics.Paint.Cap.ROUND; p.strokeJoin = android.graphics.Paint.Join.ROUND
                val path = android.graphics.Path().apply { moveTo(cx - r * .45f, cy); lineTo(cx - r * .1f, cy + r * .38f); lineTo(cx + r * .5f, cy - r * .35f) }
                c.drawPath(path, p)
            }
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
        @Deprecated("old") override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
    }

    /** How a tile looks while picking: its tick, and the picked ones a little smaller (pressed in). */
    fun dress(v: View, app: LaunchableApp) {
        if (android.os.Build.VERSION.SDK_INT >= 23) v.foreground = if (active) Badge(isPicked(app), v.resources.displayMetrics.density) else null
        val s = if (active && isPicked(app)) .9f else 1f
        v.animate().scaleX(s).scaleY(s).setDuration(120).start()
        v.alpha = 1f
    }

    private fun showBar(act: Activity, makeFolder: (List<LaunchableApp>, com.supernova.launcher.data.DrawerGroup?) -> Unit, uninstall: (LaunchableApp) -> Intent) {
        bar?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }
        val d = act.resources.displayMetrics.density
        fun px(v: Int) = (v * d).toInt()
        val root = act.findViewById<FrameLayout>(android.R.id.content)
        val row = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply { cornerRadius = px(28).toFloat(); setColor(Color.BLACK); setStroke(px(1), Color.argb(60, 255, 255, 255)) }
            setPadding(px(18), px(8), px(10), px(8)); elevation = px(24).toFloat(); isClickable = true
        }
        val n = TextView(act).apply { setTextColor(Color.WHITE); textSize = 15f; setPadding(px(4), 0, px(14), 0); typeface = android.graphics.Typeface.DEFAULT_BOLD }
        fun btn(icon: Int, desc: String, click: () -> Unit) = android.widget.ImageView(act).apply {
            setImageResource(icon); setColorFilter(Color.WHITE); contentDescription = desc
            setPadding(px(12), px(12), px(12), px(12)); setOnClickListener { click() }
            background = android.util.TypedValue().let { tv -> act.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true); act.getDrawable(tv.resourceId) }
        }
        row.addView(n)
        row.addView(btn(R.drawable.ic_menu_new_folder, act.getString(R.string.new_folder_group)) {
            val list = picked.values.toList(); val inside = group
            stop()
            if (list.isNotEmpty()) makeFolder(list, inside)
        })
        row.addView(btn(R.drawable.ic_menu_uninstall, act.getString(R.string.uninstall)) {
            val list = picked.values.toList()
            // the picked apps listed once, one Uninstall for all (root: silent)
            if (list.isNotEmpty()) BulkUninstall.ask(act, list, uninstall)
            stop()
        })
        row.addView(btn(R.drawable.ic_menu_dismiss, act.getString(android.R.string.cancel)) { stop() })
        bar = row; count = n; home = root
        placeBar()
    }
}
