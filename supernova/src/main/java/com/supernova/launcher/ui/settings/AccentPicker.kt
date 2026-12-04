package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp

// Pulse: the custom accent. A swatch that shows the colour as it is made, the hue and shade sliders and the hex field
// (CustomColorRows), and Save. The accent tints highlights only; the surfaces stay black.
object AccentPicker {

    fun show(context: Context, current: Int, onPick: (hex: String) -> Unit) {
        var picked = current or 0xFF000000.toInt()
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(20), context.dp(8), context.dp(20), 0)
        }
        val swatch = android.view.View(context).apply {
            background = GradientDrawable().apply { cornerRadius = context.dp(14).toFloat(); setColor(picked); setStroke(context.dp(1), 0x33FFFFFF) }
        }
        column.addView(swatch, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(44)))
        val rowsHost = FrameLayout(context)
        column.addView(rowsHost, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = context.dp(12) })
        val rows = CustomColorRows(context, rowsHost) { rgb, _ ->
            picked = rgb or 0xFF000000.toInt()
            (swatch.background as? GradientDrawable)?.setColor(picked)
        }
        rows.show(picked)
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.accent_custom)
            .setView(column)
            .setPositiveButton(R.string.save) { _, _ ->
                rows.remember()
                onPick(String.format(java.util.Locale.ROOT, "#%06X", picked and 0xFFFFFF))
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    fun parse(hex: String): Int = runCatching { Color.parseColor(hex.trim()) }.getOrDefault(Color.WHITE)
}
