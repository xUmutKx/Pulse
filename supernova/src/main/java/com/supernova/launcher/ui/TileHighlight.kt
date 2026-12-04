package com.supernova.launcher.ui

import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.view.View
import android.widget.TextView
import com.supernova.launcher.R

// Pulse: the press / selection highlight of a drawer tile hugs the icon and
// its label (the text's own width), not the whole grid cell around them.
object TileHighlight {
    private const val PAD_DP = 6

    // Call once per bind; the listener is attached once per view.
    fun attach(root: View, icon: View, label: TextView) {
        if (root.getTag(R.id.tag_tile_highlight) == null) {
            val base: Drawable? = root.foreground
            root.setTag(R.id.tag_tile_highlight, base ?: Unit)
            root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> fit(root, icon, label) }
        }
        fit(root, icon, label)
    }

    private fun fit(root: View, icon: View, label: TextView) {
        val base = root.getTag(R.id.tag_tile_highlight) as? Drawable ?: return
        if (root.width <= 0 || icon.width <= 0) return
        val pad = (PAD_DP * root.resources.displayMetrics.density).toInt()
        val r = Rect(icon.left, icon.top, icon.right, icon.bottom)
        if (label.visibility == View.VISIBLE && label.width > 0) {
            val lay = label.layout
            var w = 0f
            if (lay != null) for (i in 0 until lay.lineCount) w = maxOf(w, lay.getLineWidth(i))
            val tw = if (lay != null) w.toInt() else label.width
            val cx = (label.left + label.right) / 2
            r.union(cx - tw / 2, label.top, cx + tw / 2, label.bottom)
        }
        r.inset(-pad, -pad)
        val l = r.left.coerceAtLeast(0)
        val t = r.top.coerceAtLeast(0)
        val rt = (root.width - r.right).coerceAtLeast(0)
        val b = (root.height - r.bottom).coerceAtLeast(0)
        val key = intArrayOf(l, t, rt, b)
        val old = root.getTag(R.id.tag_tile_highlight_key) as? IntArray
        if (old != null && old.contentEquals(key)) return
        root.setTag(R.id.tag_tile_highlight_key, key)
        // the same drawable again, inside the new insets
        root.foreground = InsetDrawable(base.constantState?.newDrawable()?.mutate() ?: base, l, t, rt, b)
    }
}
