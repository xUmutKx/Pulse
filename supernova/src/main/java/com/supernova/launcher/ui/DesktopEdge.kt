package com.supernova.launcher.ui

// Pulse: the home page's "Horizontal page padding" is the room between the screen's edge and the outermost icons, not a
// margin added on top of the cells' own slack. A margin of 20 dp plus half a cell's spare width left the icons about
// 40 dp in from the edges (half a stock Galaxy S23 home screen's look). The page's margin is worked out so the first and
// last columns' icons sit exactly the padding in from the edges, and the columns between them share the rest evenly.
object DesktopEdge {

    // The canvas margin at each side, in px. `widthPx` is the page's width, `iconPx` the drawn icon box.
    // With m the margin and w = (W - 2m) / cols the cell, the icon's edge sits at m + (w - icon) / 2 = padding.
    fun marginPx(paddingDp: Int, cols: Int, iconPx: Int, widthPx: Int, density: Float): Int {
        val pad = paddingDp * density
        if (cols <= 1 || widthPx <= 0) return pad.toInt().coerceAtLeast(0)
        val m = (pad + iconPx / 2f - widthPx / (2f * cols)) / (1f - 1f / cols)
        return m.toInt().coerceIn(0, pad.toInt().coerceAtLeast(0))
    }
}
