package com.supernova.launcher.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref

/**
 * Pulse: the places of the dock and of the home's apps, set over the real home screen. Each slider writes its setting as it moves, so
 * the home under the panel moves with it. The panel hangs from the top of the screen (no dimming), so the dock and the bottom of the
 * grid stay in view while they change; the settings page's sliders are the same values.
 */
object PositionSheet {
    const val EXTRA = "pulse_positions"

    /** From the settings page: back to the home screen with the sheet open over it. */
    // the settings page the sheet was opened from: it comes back there when the sheet closes
    private var backSection = 0

    fun openFrom(a: Activity) {
        backSection = (a as? com.supernova.launcher.SettingsActivity)?.openSectionTitle ?: 0
        a.startActivity(Intent().setClassName(a.packageName, "com.supernova.launcher.LauncherActivity")
            .putExtra(EXTRA, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        a.finish()
    }

    fun show(a: Activity, viewModel: LauncherViewModel) {
        val d = a.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val prefs = viewModel.state.value.prefs
        val dark = (a.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        val bg = if (dark) Color.BLACK else Color.WHITE
        val fg = if (dark) Color.WHITE else Color.BLACK
        val box = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(20))
            background = GradientDrawable().apply { setColor(bg); cornerRadii = floatArrayOf(dp(20).toFloat(), dp(20).toFloat(), dp(20).toFloat(), dp(20).toFloat(), 0f, 0f, 0f, 0f) }
        }

        fun row(title: Int, min: Int, max: Int, start: Int, unit: (Int) -> String, set: (Int) -> Unit) {
            val label = TextView(a).apply { setTextColor(fg); textSize = 14f }
            fun say(v: Int) { label.text = "${a.getString(title)}  ${unit(v)}" }
            say(start)
            box.addView(label, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
            box.addView(SeekBar(a).apply {
                this.max = max - min
                progress = start - min
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) { if (fromUser) { say(p + min); set(p + min) } }
                    override fun onStartTrackingTouch(s: SeekBar) {}
                    override fun onStopTrackingTouch(s: SeekBar) {}
                })
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)))
        }
        fun toggle(title: Int, start: Boolean, set: (Boolean) -> Unit) {
            box.addView(android.widget.Switch(a).apply {
                text = a.getString(title)
                setTextColor(fg)
                textSize = 14f
                isChecked = start
                setOnCheckedChangeListener { _, on -> set(on) }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)).apply { topMargin = dp(4) })
        }
        val dpUnit = { v: Int -> "$v dp" }
        val plain = { v: Int -> "$v" }
        // the grid and the dock's slots first: the change shows right away on the home under the panel
        row(R.string.grid_cols, 2, com.supernova.launcher.data.GridLimits.DESKTOP_BIG, prefs.gridCols, plain) { viewModel.set(Pref.gridCols, it) }
        row(R.string.grid_rows, 2, com.supernova.launcher.data.GridLimits.DESKTOP_BIG, prefs.gridRows, plain) { viewModel.set(Pref.gridRows, it) }
        row(R.string.dock_count, 3, com.supernova.launcher.data.GridLimits.DOCK_BIG, prefs.dockCount, plain) { viewModel.set(Pref.dockCount, it) }
        row(R.string.dock_lift, 0, 30, prefs.dockLift, { "%$it" }) { viewModel.set(Pref.dockLift, it) }
        row(R.string.dock_padding_v, 0, 48, prefs.dockPaddingV, dpUnit) { viewModel.set(Pref.dockPaddingV, it) }
        row(R.string.desktop_offset_v, -48, 48, prefs.desktopOffsetV, dpUnit) { viewModel.set(Pref.desktopOffsetV, it) }
        row(R.string.desktop_offset_h, -48, 48, prefs.desktopOffsetH, dpUnit) { viewModel.set(Pref.desktopOffsetH, it) }
        row(R.string.desktop_padding_v, 0, 48, prefs.desktopPaddingV, dpUnit) { viewModel.setDesktopPadding(viewModel.state.value.prefs.desktopPaddingH, it) }
        row(R.string.desktop_padding_h, 0, 48, prefs.desktopPaddingH, dpUnit) { viewModel.setDesktopPadding(it, viewModel.state.value.prefs.desktopPaddingV) }
        // the rest of the home screen, live too
        val pct = { v: Int -> "%$v" }
        row(R.string.dock_padding_h, 0, 48, prefs.dockPaddingH, dpUnit) { viewModel.set(Pref.dockPaddingH, it) }
        row(R.string.icon_size, 70, 200, (prefs.iconScale * 100f).toInt(), pct) { viewModel.set(Pref.iconScale, it / 100f) }
        row(R.string.dock_icon_scale, 70, 200, (prefs.dockIconScale * 100f).toInt(), pct) { viewModel.set(Pref.dockIconScale, it / 100f) }
        row(R.string.label_size, 9, 18, prefs.labelSize, { "$it sp" }) { viewModel.set(Pref.labelSize, it) }
        row(R.string.widget_padding, 0, 24, prefs.widgetPadding, dpUnit) { viewModel.set(Pref.widgetPadding, it) }
        toggle(R.string.dock_overlay, prefs.dockOverlay) { viewModel.set(Pref.dockOverlay, it) }
        toggle(R.string.show_labels, prefs.showLabels) { viewModel.set(Pref.showLabels, it) }
        toggle(R.string.dock_labels, prefs.dockLabels) { viewModel.set(Pref.dockLabels, it) }

        // a close button at the end of the rows: with touches passing through, a tap outside no longer closes the panel
        box.addView(TextView(a).apply {
            text = a.getString(R.string.ok)
            setTextColor(fg)
            textSize = 15f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { setColor(Color.argb(40, Color.red(fg), Color.green(fg), Color.blue(fg))); cornerRadius = dp(22).toFloat() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)).apply { topMargin = dp(16) })
        val closeButton = box.getChildAt(box.childCount - 1)
        val dialog = android.app.Dialog(a)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        OpenDialogs.track(dialog)
        // the rows scroll inside a panel at the top, so the dock and the grid's bottom rows stay in view under it
        val panelH = (a.resources.displayMetrics.heightPixels * 0.42f).toInt()
        val scroll = android.widget.ScrollView(a).apply { addView(box) }
        box.background = null
        scroll.background = GradientDrawable().apply { setColor(bg); cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, dp(20).toFloat(), dp(20).toFloat(), dp(20).toFloat(), dp(20).toFloat()) }
        dialog.setContentView(scroll, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, panelH))
        dialog.setCanceledOnTouchOutside(true)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, panelH)
            setGravity(Gravity.TOP)
            setDimAmount(0f)
            clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            // touches below the panel reach the home screen, so the dock can be looked at and swiped while it changes
            addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
        }
        closeButton.setOnClickListener { dialog.dismiss() }
        // closed: back to the settings, on the same page and at the Positions row
        dialog.setOnDismissListener {
            runCatching {
                a.startActivity(Intent(a, com.supernova.launcher.SettingsActivity::class.java)
                    .putExtra(com.supernova.launcher.SettingsActivity.EXTRA_SECTION_TITLE_RES, backSection)
                    .putExtra(com.supernova.launcher.SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, R.string.positions_live))
            }
        }
        dialog.show()
    }
}
