package com.umutk.pulse.extras.lyrics

import android.graphics.Rect
import android.view.WindowManager

/**
 * The lyric strips of the status bar keep clear of the camera hole (a punch hole or a notch): a strip that would run over it ends before it,
 * or starts after it when there is no room before it.
 */
internal object CutoutFit {
    /** The camera cutouts at the top of the screen, in screen pixels (none before Android 10, or on a phone without one). */
    @Suppress("DEPRECATION")
    private fun topCutouts(wm: WindowManager, barH: Int): List<Rect> {
        if (android.os.Build.VERSION.SDK_INT < 29) return emptyList()
        val rects = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 30) wm.currentWindowMetrics.windowInsets.displayCutout?.boundingRects
            else wm.defaultDisplay.cutout?.boundingRects
        }.getOrNull().orEmpty()
        return rects.filter { it.top < barH && it.width() < it.height() * 6 }
    }

    /** [x] and [w] of a strip in the status bar moved and cut so it doesn't cover a camera hole; [minW] is the narrowest it may get before it moves past the hole. */
    fun fit(wm: WindowManager, screenW: Int, barH: Int, x: Int, w: Int, minW: Int, gap: Int): Pair<Int, Int> {
        var nx = x; var nw = w
        for (r in topCutouts(wm, barH).sortedBy { it.left }) {
            val a = r.left - gap; val b = r.right + gap
            if (nx + nw <= a || nx >= b) continue
            if (a - nx >= minW) nw = a - nx
            else { nx = b; nw = minOf(nw, screenW - gap - nx) }
        }
        return nx to nw.coerceAtLeast(minW / 2)
    }
}
