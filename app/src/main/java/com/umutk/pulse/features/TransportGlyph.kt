package com.umutk.pulse.features

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp

/**
 * The plain player buttons of the screen cover (play, pause, previous, next): flat filled shapes in one colour (white on the cover), not the Fluent icons, which drew them
 * in their own blue and showed "next" as a chevron pointing down.
 */
@Composable
fun TransportGlyph(kind: String, color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        fun tri(x0: Float, x1: Float, top: Float, bottom: Float) {
            // a triangle pointing at x1 (right when x1 > x0, left when x1 < x0)
            drawPath(Path().apply { moveTo(x0, top); lineTo(x1, (top + bottom) / 2f); lineTo(x0, bottom); close() }, color)
        }
        val r = CornerRadius(w * .04f, w * .04f)
        when (kind) {
            "play" -> tri(w * .26f, w * .84f, h * .16f, h * .84f)
            "pause" -> {
                drawRoundRect(color, Offset(w * .22f, h * .18f), Size(w * .2f, h * .64f), r)
                drawRoundRect(color, Offset(w * .58f, h * .18f), Size(w * .2f, h * .64f), r)
            }
            "prev" -> {
                drawRoundRect(color, Offset(w * .16f, h * .22f), Size(w * .11f, h * .56f), r)
                tri(w * .82f, w * .27f, h * .22f, h * .78f)
            }
            else -> {
                tri(w * .18f, w * .73f, h * .22f, h * .78f)
                drawRoundRect(color, Offset(w * .73f, h * .22f), Size(w * .11f, h * .56f), r)
            }
        }
    }
}
