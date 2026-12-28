package com.umutk.pulse.extras.maps

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The map's own small line icons (travel modes, map looks and layers), drawn the same in every look like the bus and pharmacy signs:
 * a 24-unit grid, round strokes in [tint].
 */
@Composable
fun MapGlyph(kind: String, tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 24f
        val sw = 1.8f * u
        val st = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(vararg xy: Float) = Offset(xy[0] * u, xy[1] * u)
        fun line(vararg xy: Float) {
            val path = Path(); path.moveTo(xy[0] * u, xy[1] * u)
            var i = 2; while (i + 1 < xy.size) { path.lineTo(xy[i] * u, xy[i + 1] * u); i += 2 }
            drawPath(path, tint, style = st)
        }
        fun rect(l: Float, t: Float, r: Float, b: Float, rad: Float = 2f, fill: Boolean = false) =
            drawRoundRect(tint, Offset(l * u, t * u), Size((r - l) * u, (b - t) * u), CornerRadius(rad * u, rad * u), style = if (fill) androidx.compose.ui.graphics.drawscope.Fill else st)
        fun circle(x: Float, y: Float, r: Float, fill: Boolean = false) = drawCircle(tint, r * u, p(x, y), style = if (fill) androidx.compose.ui.graphics.drawscope.Fill else st)
        when (kind) {
            "weight" -> { rect(4f, 5f, 20f, 20f, 4f); drawArc(tint, 200f, 140f, false, Offset(8f * u, 8f * u), Size(8f * u, 8f * u), style = st); line(12f, 12f, 13.8f, 9.4f) }
            "muscle" -> { line(3.5f, 9f, 3.5f, 15f); line(6.5f, 6.5f, 6.5f, 17.5f); line(6.5f, 12f, 17.5f, 12f); line(17.5f, 6.5f, 17.5f, 17.5f); line(20.5f, 9f, 20.5f, 15f) }
            "hanger" -> { line(10f, 6.6f, 10.4f, 5f, 12f, 4.2f, 13.7f, 5.2f, 13.6f, 7.2f, 12f, 8.4f, 12f, 10f); line(12f, 10f, 21f, 16f, 20.4f, 18f, 3.6f, 18f, 3f, 16f, 12f, 10f) }
            "shirt" -> line(8.5f, 3.5f, 3f, 6.5f, 4.6f, 11f, 7f, 10.4f, 7f, 20.5f, 17f, 20.5f, 17f, 10.4f, 19.4f, 11f, 21f, 6.5f, 15.5f, 3.5f, 14.2f, 5.6f, 12f, 6.4f, 9.8f, 5.6f, 8.5f, 3.5f)
            "trousers" -> { line(7f, 3.5f, 17f, 3.5f, 18.4f, 20.5f, 13.8f, 20.5f, 12f, 10f, 10.2f, 20.5f, 5.6f, 20.5f, 7f, 3.5f); line(6.8f, 6.8f, 17.2f, 6.8f) }
            "shoe" -> { line(3f, 7f, 3f, 18f, 21f, 18f, 21f, 15.4f, 19f, 13.4f, 14.4f, 12f, 10.6f, 7.4f, 8f, 9f, 3f, 7f); line(3f, 15f, 21f, 15.6f) }
            "facelook" -> { circle(12f, 12f, 8.5f); circle(9f, 10.4f, 1.1f, true); circle(15f, 10.4f, 1.1f, true); line(8.6f, 14.6f, 10.4f, 16f, 13.6f, 16f, 15.4f, 14.6f) }
            "hairdo" -> { line(5f, 13f, 4.4f, 8.4f, 7f, 4.6f, 12f, 3.2f, 17f, 4.6f, 19.6f, 8.4f, 19f, 13f); line(5f, 13f, 7f, 9.4f, 10.6f, 9.8f, 14f, 7.4f, 17f, 9.6f, 19f, 13f); line(6.4f, 13.4f, 8f, 18.6f, 12f, 21f, 16f, 18.6f, 17.6f, 13.4f) }
            "hatlook" -> { line(3f, 16f, 21f, 16f); line(6.4f, 16f, 6.4f, 9.4f, 9f, 6.2f, 15f, 6.2f, 17.6f, 9.4f, 17.6f, 16f); line(6.4f, 12.8f, 17.6f, 12.8f) }
            "car" -> { line(4f, 13f, 6f, 7.5f, 18f, 7.5f, 20f, 13f); rect(3f, 13f, 21f, 18f, 2.5f); circle(7.5f, 15.5f, 1.2f, true); circle(16.5f, 15.5f, 1.2f, true); line(5f, 18f, 5f, 20f); line(19f, 18f, 19f, 20f) }
            "bus", "transit" -> { rect(5f, 3f, 19f, 18f, 3f); line(5f, 11f, 19f, 11f); line(9f, 6f, 15f, 6f); circle(8.5f, 14.5f, 1f, true); circle(15.5f, 14.5f, 1f, true); line(7f, 18f, 7f, 21f); line(17f, 18f, 17f, 21f) }
            "walk", "foot" -> { circle(13f, 4.5f, 1.8f, true); line(12f, 8f, 10f, 14f, 8f, 21f); line(10f, 14f, 14f, 16f, 15f, 21f); line(12f, 8f, 16f, 12f, 18f, 12f); line(11.5f, 8.5f, 8f, 11f, 7f, 13f) }
            "crane" -> { line(7f, 21f, 7f, 3f); line(3f, 6.5f, 21f, 6.5f); line(7f, 3f, 17f, 6.5f); line(7f, 3f, 3f, 6.5f, 3f, 9.5f); line(4f, 21f, 10f, 21f); line(17f, 6.5f, 17f, 13f); rect(14.5f, 13f, 19.5f, 17f, 1f) }
            "bike" -> { circle(6f, 16f, 3.6f); circle(18f, 16f, 3.6f); line(6f, 16f, 10f, 9f, 15f, 9f, 18f, 16f); line(10f, 9f, 12.5f, 16f, 15f, 9f); line(9f, 6.5f, 11.5f, 6.5f); line(15f, 9f, 14f, 6f, 16.5f, 6f) }
            "ferry" -> { line(3.5f, 14f, 20.5f, 14f, 18f, 19f, 6.5f, 19f, 3.5f, 14f); line(6f, 14f, 6f, 10f, 17f, 10f, 17f, 14f); line(10f, 10f, 10.5f, 5f, 14f, 5f, 14f, 10f); line(10.3f, 7f, 14f, 7f); line(3f, 22f, 6f, 21.2f, 9f, 22f, 12f, 21.2f, 15f, 22f, 18f, 21.2f, 21f, 22f) }
            "rail" -> { rect(6f, 3f, 18f, 17f, 3.5f); line(6f, 10f, 18f, 10f); circle(9.5f, 13.5f, 1f, true); circle(14.5f, 13.5f, 1f, true); line(8f, 21f, 10f, 17f); line(16f, 21f, 14f, 17f); line(9f, 19.5f, 15f, 19.5f) }
            "sun" -> { circle(12f, 12f, 4f); for (k in 0 until 8) { val a = Math.toRadians(k * 45.0); line(12f + 7f * Math.cos(a).toFloat(), 12f + 7f * Math.sin(a).toFloat(), 12f + 9.5f * Math.cos(a).toFloat(), 12f + 9.5f * Math.sin(a).toFloat()) } }
            "moon" -> { val path = Path(); path.moveTo(15f * u, 3.5f * u); path.cubicTo(8f * u, 4f * u, 4f * u, 11f * u, 7f * u, 16.5f * u); path.cubicTo(10f * u, 21.5f * u, 17.5f * u, 21.5f * u, 20.5f * u, 15.5f * u); path.cubicTo(14.5f * u, 17f * u, 10.5f * u, 10f * u, 15f * u, 3.5f * u); drawPath(path, tint, style = st) }
            "globe", "satellite" -> { circle(12f, 12f, 8.5f); drawOval(tint, Offset(8f * u, 3.5f * u), Size(8f * u, 17f * u), style = st); line(3.5f, 12f, 20.5f, 12f); line(5f, 7.5f, 19f, 7.5f); line(5f, 16.5f, 19f, 16.5f) }
            "amoled" -> { circle(12f, 12f, 8.5f); drawArc(tint, 90f, 180f, true, Offset(3.5f * u, 3.5f * u), Size(17f * u, 17f * u)) }
            "road", "streets" -> { line(8f, 3f, 4f, 21f); line(16f, 3f, 20f, 21f); line(12f, 4f, 12f, 7f); line(12f, 10.5f, 12f, 13.5f); line(12f, 17f, 12f, 20f) }
            "story" -> { circle(12f, 9f, 2.2f, true); for (k in 0 until 5) { val a = Math.toRadians(k * 72.0 - 90); circle(12f + 4f * Math.cos(a).toFloat(), 9f + 4f * Math.sin(a).toFloat(), 2.2f) }; line(12f, 14f, 12f, 21f); line(12f, 18f, 8.5f, 15.5f) }
            "game" -> { rect(3f, 7f, 21f, 18f, 5f); line(6.5f, 12.5f, 10.5f, 12.5f); line(8.5f, 10.5f, 8.5f, 14.5f); circle(15.5f, 11f, 1.1f, true); circle(17.5f, 13.8f, 1.1f, true) }
            "google" -> { drawArc(tint, 0f, 312f, false, Offset(4f * u, 4f * u), Size(16f * u, 16f * u), style = st); line(12.5f, 12f, 20f, 12f) }
            "more" -> { circle(6f, 12f, 1.7f, true); circle(12f, 12f, 1.7f, true); circle(18f, 12f, 1.7f, true) }
            "traffic" -> { rect(8f, 2.5f, 16f, 21.5f, 3f); circle(12f, 7f, 1.8f); circle(12f, 12f, 1.8f); circle(12f, 17f, 1.8f) }
            "cube", "3d" -> { line(12f, 3f, 20f, 7.5f, 20f, 16.5f, 12f, 21f, 4f, 16.5f, 4f, 7.5f, 12f, 3f); line(4f, 7.5f, 12f, 12f, 20f, 7.5f); line(12f, 12f, 12f, 21f) }
            "cloud", "weather" -> { val path = Path(); path.moveTo(7f * u, 18f * u); path.cubicTo(2.5f * u, 18f * u, 2.5f * u, 11.5f * u, 7f * u, 11.5f * u); path.cubicTo(7.5f * u, 5.5f * u, 16f * u, 5f * u, 17f * u, 10.5f * u); path.cubicTo(21.5f * u, 10.5f * u, 22f * u, 18f * u, 17f * u, 18f * u); path.close(); drawPath(path, tint, style = st) }
            "plane" -> line(12f, 2.8f, 13.6f, 5f, 13.6f, 9.4f, 21f, 14f, 21f, 16f, 13.6f, 13.8f, 13.6f, 17.8f, 15.6f, 19.4f, 15.6f, 21f, 12f, 20f, 8.4f, 21f, 8.4f, 19.4f, 10.4f, 17.8f, 10.4f, 13.8f, 3f, 16f, 3f, 14f, 10.4f, 9.4f, 10.4f, 5f, 12f, 2.8f)
            "rain" -> { line(8f, 4f, 6f, 9f); line(14f, 4f, 12f, 9f); line(20f, 4f, 18f, 9f); line(8f, 12f, 6f, 17f); line(14f, 12f, 12f, 17f); line(20f, 12f, 18f, 17f); line(11f, 19f, 10f, 21.5f) }
            "city" -> { line(3f, 21f, 21f, 21f); rect(4.5f, 10f, 10.5f, 21f, 1f); rect(10.5f, 4f, 17f, 21f, 1f); rect(17f, 13f, 20f, 21f, 0.8f); line(13f, 8f, 14.5f, 8f); line(13f, 12f, 14.5f, 12f); line(13f, 16f, 14.5f, 16f) }
            "lights" -> { circle(12f, 10f, 5.5f); line(10f, 17f, 14f, 17f); line(10.5f, 20f, 13.5f, 20f); line(12f, 2f, 12f, 3f) }
            "brick" -> { rect(3f, 5f, 21f, 19f, 1f); line(3f, 9.7f, 21f, 9.7f); line(3f, 14.3f, 21f, 14.3f); line(9f, 5f, 9f, 9.7f); line(15f, 5f, 15f, 9.7f); line(12f, 9.7f, 12f, 14.3f); line(6f, 9.7f, 6f, 14.3f); line(18f, 9.7f, 18f, 14.3f); line(9f, 14.3f, 9f, 19f); line(15f, 14.3f, 15f, 19f) }
            "life" -> { circle(8f, 6f, 2f, true); line(8f, 9f, 8f, 15f); line(8f, 15f, 6f, 21f); line(8f, 15f, 10f, 21f); line(5f, 11f, 11f, 11f); val path = Path(); path.moveTo(13f * u, 15f * u); path.cubicTo(15f * u, 12f * u, 19f * u, 12f * u, 21f * u, 15f * u); path.cubicTo(19f * u, 18f * u, 15f * u, 18f * u, 13f * u, 15f * u); drawPath(path, tint, style = st); line(13f, 15f, 12f, 13.5f); line(13f, 15f, 12f, 16.5f) }
            "pharmacy" -> { rect(4f, 4f, 20f, 20f, 3.5f); line(12f, 8f, 12f, 16f); line(8f, 12f, 16f, 12f) }
            "flat", "2d" -> { line(3f, 16f, 9f, 13f, 15f, 16f, 21f, 13f); line(3f, 16f, 3f, 8f, 9f, 5f, 15f, 8f, 21f, 5f, 21f, 13f); line(9f, 5f, 9f, 13f); line(15f, 8f, 15f, 16f) }
            "food" -> { line(7f, 3f, 7f, 21f); line(4.5f, 3f, 4.5f, 8f, 9.5f, 8f, 9.5f, 3f); line(16f, 21f, 16f, 3f, 19f, 6f, 19f, 13f, 16f, 13f) }
            "cafe" -> { line(4f, 9f, 16f, 9f, 16f, 15f); line(4f, 9f, 4f, 15f); line(4f, 15f, 7f, 19f, 13f, 19f, 16f, 15f); line(16f, 10.5f, 19f, 10.5f, 19f, 14f, 16f, 14f); line(8f, 3.5f, 8f, 6f); line(12f, 3.5f, 12f, 6f) }
            "fuel" -> { rect(4f, 4f, 14f, 21f, 1.5f); line(4f, 10f, 14f, 10f); line(14f, 8f, 18f, 11f, 18f, 18f, 20f, 18f, 20f, 9f, 17.5f, 6.5f) }
            "market" -> { line(3f, 5f, 6f, 5f, 8f, 16f, 18f, 16f, 20f, 8f, 7f, 8f); circle(9f, 19.5f, 1.3f, true); circle(17f, 19.5f, 1.3f, true) }
            "atm" -> { rect(3f, 6f, 21f, 18f, 2f); circle(12f, 12f, 2.6f); line(6f, 9f, 6f, 9f); line(18f, 15f, 18f, 15f) }
            "parking" -> { rect(4f, 3f, 20f, 21f, 3f); line(9.5f, 17f, 9.5f, 7f, 13.5f, 7f); val path = Path(); path.moveTo(13.5f * u, 7f * u); path.cubicTo(17.5f * u, 7f * u, 17.5f * u, 13f * u, 13.5f * u, 13f * u); path.lineTo(9.5f * u, 13f * u); drawPath(path, tint, style = st) }
            "heart" -> { val path = Path(); path.moveTo(12f * u, 20f * u); path.cubicTo(2f * u, 13f * u, 3f * u, 4f * u, 8.5f * u, 4.5f * u); path.cubicTo(10.5f * u, 4.7f * u, 11.5f * u, 6f * u, 12f * u, 7.5f * u); path.cubicTo(12.5f * u, 6f * u, 13.5f * u, 4.7f * u, 15.5f * u, 4.5f * u); path.cubicTo(21f * u, 4f * u, 22f * u, 13f * u, 12f * u, 20f * u); path.close(); drawPath(path, tint, style = st) }
            "pinplus" -> { val path = Path(); path.moveTo(11f * u, 21f * u); path.cubicTo(6f * u, 16f * u, 4f * u, 13f * u, 4f * u, 10f * u); path.cubicTo(4f * u, 1f * u, 18f * u, 1f * u, 18f * u, 10f * u); drawPath(path, tint, style = st); circle(11f, 10f, 2.3f); line(17.5f, 13.5f, 17.5f, 21.5f); line(13.5f, 17.5f, 21.5f, 17.5f) }
            "stop" -> { rect(4.5f, 3f, 19.5f, 13.5f, 3f); line(8f, 8.2f, 16f, 8.2f); circle(8.6f, 10.9f, .8f, true); circle(15.4f, 10.9f, .8f, true); line(12f, 13.5f, 12f, 21f); line(8.5f, 21f, 15.5f, 21f) }
            "flag" -> { line(5f, 21f, 5f, 3.5f); line(5f, 4f, 18.5f, 4f, 15.5f, 8.5f, 18.5f, 13f, 5f, 13f) }
            "quake" -> { line(2f, 12f, 6f, 12f, 8f, 7f, 10.5f, 18f, 13.5f, 4f, 16f, 15f, 18f, 12f, 22f, 12f) }
            "ruler" -> { line(3f, 16f, 16f, 3f, 21f, 8f, 8f, 21f, 3f, 16f); line(7f, 12f, 9f, 14f); line(10f, 9f, 12.5f, 11.5f); line(13f, 6f, 15f, 8f) }
            "stack" -> { rect(4f, 4f, 10.5f, 10.5f, 2f); rect(13.5f, 4f, 20f, 10.5f, 2f); rect(4f, 13.5f, 10.5f, 20f, 2f); rect(13.5f, 13.5f, 20f, 20f, 2f) }
            "home" -> { line(3f, 11.5f, 12f, 3.5f, 21f, 11.5f); line(5.5f, 9.5f, 5.5f, 20.5f, 18.5f, 20.5f, 18.5f, 9.5f); line(10f, 20.5f, 10f, 14.5f, 14f, 14.5f, 14f, 20.5f) }
            "work" -> { rect(3f, 7.5f, 21f, 20f, 2f); line(9f, 7.5f, 9f, 4.5f, 15f, 4.5f, 15f, 7.5f); line(3f, 13f, 21f, 13f); line(12f, 12f, 12f, 14.5f) }
            "charge" -> { line(13f, 3f, 6f, 13f, 11.5f, 13f, 10f, 21f, 18f, 10f, 12.5f, 10f, 13f, 3f) }
            "hospital" -> { rect(4f, 4f, 20f, 20f, 3f); line(12f, 8f, 12f, 16f); line(8f, 12f, 16f, 12f) }
            "sofa" -> { line(6f, 11f, 6f, 7.5f, 7.5f, 6f, 16.5f, 6f, 18f, 7.5f, 18f, 11f); line(3f, 18f, 3f, 12f, 4.5f, 10.8f, 6f, 12f, 6f, 14.5f, 18f, 14.5f, 18f, 12f, 19.5f, 10.8f, 21f, 12f, 21f, 18f, 3f, 18f); line(12f, 6f, 12f, 14.5f); line(5.5f, 18f, 5.5f, 20f); line(18.5f, 18f, 18.5f, 20f) }
            "hotel" -> { line(3f, 6f, 3f, 19f); line(3f, 15f, 21f, 15f, 21f, 19f); line(3f, 12f, 21f, 12f, 21f, 15f); circle(7f, 9.5f, 1.6f, true); line(10f, 12f, 10f, 9f, 18f, 9f, 21f, 12f) }
            "door" -> { line(6f, 21f, 6f, 3.5f); line(6f, 3.5f, 18f, 3.5f); line(18f, 3.5f, 18f, 21f); line(3f, 21f, 21f, 21f); circle(14.5f, 12.5f, 1f) }
            // someone in the air: arms up, knees drawn in, the ground below
            "fish" -> { line(3.2f, 20.8f, 13.6f, 3.4f); line(13.6f, 3.4f, 18.6f, 7.2f, 18.6f, 13.2f); circle(18.6f, 15.4f, 1.9f, true); line(14.2f, 20.4f, 16f, 19.4f, 17.8f, 20.4f, 19.6f, 19.4f, 21.4f, 20.4f) }
            "ticket" -> { line(3.4f, 7f, 20.6f, 7f, 20.6f, 10f, 19f, 12f, 20.6f, 14f, 20.6f, 17f, 3.4f, 17f, 3.4f, 14f, 5f, 12f, 3.4f, 10f, 3.4f, 7f); line(14.6f, 8.6f, 14.6f, 10f); line(14.6f, 11.3f, 14.6f, 12.7f); line(14.6f, 14f, 14.6f, 15.4f) }
            "dance" -> { circle(13.4f, 3.7f, 1.9f, true); line(4.6f, 7.6f, 8.2f, 10.2f, 12.6f, 8.6f, 16.6f, 9.6f, 19.4f, 5.4f); line(12.6f, 8.6f, 12f, 13.4f); line(7.4f, 20.6f, 9.6f, 17f, 12f, 13.4f, 15.8f, 15.6f, 14.8f, 20.6f) }
            "dance0" -> { circle(12f, 3.7f, 1.9f, true); line(7.4f, 13f, 8.6f, 9.4f, 12f, 8.4f, 15.4f, 9.4f, 17.6f, 11.6f); line(12f, 8.4f, 12f, 13.4f); line(7.6f, 20.6f, 9.4f, 16.8f, 12f, 13.4f, 14.6f, 17f, 14.6f, 20.6f) }
            "dance1" -> { circle(12f, 6.2f, 1.9f, true); line(7f, 2.6f, 9f, 7.6f, 12f, 10.4f, 15f, 7.6f, 17f, 2.6f); line(12f, 10.4f, 12f, 14.6f); line(8.6f, 21f, 9.6f, 17.6f, 12f, 14.6f, 14.4f, 17.6f, 15.4f, 21f) }
            "dance2" -> { circle(11f, 4.9f, 1.9f, true); line(18.4f, 2.4f, 15.4f, 6.6f, 11.4f, 9.2f, 7.4f, 11.4f, 10f, 13.8f); line(11.4f, 9.2f, 11.6f, 14f); line(7.6f, 21f, 9f, 17.4f, 11.6f, 14f, 15.4f, 16.2f, 14.6f, 21f) }
            "dance3" -> { circle(12f, 4.6f, 1.9f, true); line(6f, 10.6f, 9.4f, 11.6f, 12f, 9f, 15.6f, 10.4f, 18.4f, 13f); line(12f, 9f, 11f, 14f); line(8.4f, 21f, 7.2f, 17f, 11f, 14f, 15.4f, 17f, 17.4f, 21f) }
            "dance4" -> { circle(12f, 4.4f, 1.9f, true); line(3f, 7.4f, 8f, 9.6f, 12f, 9f, 16f, 9.6f, 21f, 7.4f); line(12f, 9f, 12f, 14f); line(11.4f, 21f, 11.4f, 17.6f, 12f, 14f, 17f, 13.8f, 16.2f, 18.4f) }
            "dance5" -> { circle(11f, 3.9f, 1.9f, true); line(5.8f, 9.4f, 8.4f, 11.4f, 11.2f, 8.6f, 14.6f, 11.4f, 17.4f, 9f); line(11.2f, 8.6f, 10.8f, 13.6f); line(7.6f, 20.8f, 9f, 17.2f, 10.8f, 13.6f, 15f, 15.6f, 19.6f, 18f) }
            "dance6" -> { circle(12f, 3.9f, 1.9f, true); line(7f, 13.6f, 7f, 9f, 12f, 9f, 17f, 9f, 17f, 4.6f); line(12f, 9f, 12f, 14f); line(9f, 21f, 9f, 14f, 15f, 14f, 15f, 21f) }
            "dance7" -> { circle(12f, 5.4f, 1.9f, true); line(9.4f, 2f, 5.4f, 5.6f, 9f, 9.4f, 12f, 9.8f, 15f, 9.4f, 18.6f, 5.6f, 14.8f, 2f); line(12f, 9.8f, 13.4f, 14.4f); line(9.4f, 21f, 10f, 17.4f, 13.4f, 14.4f, 14.4f, 17.6f, 13.6f, 21f) }
            "swap" -> { line(8f, 19.5f, 8f, 4.5f); line(4.6f, 8f, 8f, 4.5f, 11.4f, 8f); line(16f, 4.5f, 16f, 19.5f); line(12.6f, 16f, 16f, 19.5f, 19.4f, 16f) }
            "grip" -> { line(5f, 9f, 19f, 9f); line(5f, 15f, 19f, 15f) }
            "jump" -> { circle(12f, 3.9f, 1.9f, true); line(6.5f, 4.5f, 9.2f, 8.4f, 14.8f, 8.4f, 17.5f, 4.5f); line(12f, 8.4f, 12f, 12.6f); line(8.2f, 17.2f, 8.4f, 13.4f, 12f, 12.6f, 15.6f, 13.4f, 15.8f, 17.2f); line(7f, 21f, 17f, 21f) }
            "street" -> { circle(12f, 5f, 2.3f); line(12f, 8f, 12f, 15f); line(8f, 10.5f, 16f, 10.5f); line(12f, 15f, 9.5f, 21f); line(12f, 15f, 14.5f, 21f) }
            "wheelchair" -> { circle(10f, 4f, 1.8f, true); line(10f, 7f, 10f, 13f, 16f, 13f, 18.5f, 19f, 20.5f, 18.2f); line(10f, 10f, 14.5f, 10f); circle(10f, 16f, 5f) }
            "assembly" -> { rect(3.5f, 3.5f, 20.5f, 20.5f, 3f); circle(8f, 9f, 1.6f, true); circle(16f, 9f, 1.6f, true); circle(12f, 7f, 1.6f, true); line(6f, 17f, 8f, 12.5f, 10f, 17f); line(14f, 17f, 16f, 12.5f, 18f, 17f); line(10.2f, 15f, 12f, 10.5f, 13.8f, 15f) }
            "cone" -> { line(4f, 20f, 20f, 20f); line(7f, 20f, 11f, 4f, 13f, 4f, 17f, 20f); line(8.6f, 14f, 15.4f, 14f); line(9.8f, 9f, 14.2f, 9f) }
            "air" -> { line(3f, 9f, 15f, 9f, 17.5f, 6.5f, 15.5f, 4f, 13f, 5.5f); line(3f, 13f, 19f, 13f, 21f, 15.5f, 19f, 18f, 16.5f, 16.5f); line(3f, 17f, 11f, 17f) }
            "card" -> { rect(3f, 6f, 21f, 18f, 2.5f); line(3f, 10f, 21f, 10f); line(6f, 14.5f, 10f, 14.5f); circle(17f, 14.5f, 1.5f) }
            "clock" -> { circle(12f, 12f, 8.5f); line(12f, 7f, 12f, 12f, 15.5f, 14f) }
            "leaf" -> { line(5f, 19f, 13f, 11f); line(6.5f, 17.5f, 5.5f, 12f, 8.5f, 7f, 14f, 4.8f, 20f, 4f, 19.2f, 10f, 17f, 15.5f, 12f, 18.5f, 6.5f, 17.5f) }
            "mountain" -> { line(2.5f, 19f, 9f, 8f, 12.5f, 13f, 15.5f, 9f, 21.5f, 19f, 2.5f, 19f); line(7.3f, 11f, 9f, 12f, 10.6f, 10.8f) }
            "umbrella" -> { val path = Path(); path.moveTo(3f * u, 12f * u); path.cubicTo(3.5f * u, 1.5f * u, 20.5f * u, 1.5f * u, 21f * u, 12f * u); path.close(); drawPath(path, tint, style = st); line(12f, 12f, 12f, 19.5f, 10.5f, 21f, 8.8f, 19.5f) }
            "balloon" -> { drawOval(tint, Offset(6f * u, 2.5f * u), Size(12f * u, 13.5f * u), style = st); line(10.8f, 18f, 12f, 16f, 13.2f, 18f, 10.8f, 18f); line(12f, 18f, 11f, 20f, 12.5f, 22f) }
            "kite" -> { line(14f, 2.5f, 20.5f, 8f, 12f, 16f, 7f, 7f, 14f, 2.5f); line(14f, 2.5f, 12f, 16f); line(7f, 7f, 20.5f, 8f); line(12f, 16f, 9f, 17.5f, 9.5f, 20f, 5f, 21.5f) }
            "zoom" -> { circle(7f, 15.5f, 4f); circle(17f, 15.5f, 4f); line(4.2f, 12.5f, 6.5f, 5f, 9.5f, 5f, 10.5f, 13.5f); line(19.8f, 12.5f, 17.5f, 5f, 14.5f, 5f, 13.5f, 13.5f); line(10.5f, 9.5f, 13.5f, 9.5f) }
            "torch" -> { line(6f, 3f, 18f, 3f, 18f, 7f, 15f, 11f, 15f, 21f, 9f, 21f, 9f, 11f, 6f, 7f, 6f, 3f); line(6f, 7f, 18f, 7f); line(12f, 13f, 12f, 15.5f) }
            "skate" -> { line(5.5f, 11.5f, 18.5f, 11.5f); line(5.5f, 11.5f, 2.8f, 9.2f); line(18.5f, 11.5f, 21.2f, 9.2f); circle(7.4f, 15f, 1.9f); circle(16.6f, 15f, 1.9f) }
            "kick" -> { circle(5f, 18.4f, 2.1f); circle(18.6f, 18.4f, 2.1f); line(7.3f, 18f, 14.6f, 18f); line(14.6f, 18f, 17.6f, 13.6f); line(18.4f, 16.2f, 16.2f, 4.4f); line(13f, 4.4f, 18.6f, 4.4f) }
            "guitar" -> { circle(7.6f, 16.4f, 4.6f); circle(12.4f, 11.8f, 3f); line(14.5f, 9.6f, 19.5f, 4.5f); line(18f, 3f, 21f, 6f); circle(8.6f, 15.4f, 1.1f, true) }
            "detector" -> { line(17.5f, 3f, 20.5f, 4.5f); line(19f, 3.8f, 10.5f, 17f); drawOval(tint, Offset(3f * u, 15.5f * u), Size(13f * u, 5.5f * u), style = st); line(15f, 7.5f, 18f, 9.3f) }
            else -> circle(12f, 12f, 3f, true)
        }
    }
}

/** A small square tile: the glyph over a short name; [on] fills it with the accent. Used in a two-row grid in the layers panel. */
@Composable
fun MapTile(kind: String, name: String, on: Boolean, accent: Color, ink: Color, sub: Color, modifier: Modifier = Modifier, preview: (@Composable (Modifier) -> Unit)? = null, click: () -> Unit) {
    val sh = RoundedCornerShape(12.dp)
    Column(modifier.clip(sh).background(if (on) accent.copy(alpha = .18f) else sub.copy(alpha = .08f))
        .border(if (on) 1.5.dp else 0.dp, if (on) accent else Color.Transparent, sh)
        .clickable { click() }.padding(vertical = 8.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // a map style shows a small picture of itself; the rest their glyph
        if (preview != null) preview(Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(34.dp).clip(RoundedCornerShape(8.dp)))
        else MapGlyph(kind, if (on) accent else ink, 22.dp)
        Text(name, color = if (on) accent else sub, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
    }
}

/** A city's own small picture for the transit sheet: Adana a kebab on its skewer, İzmir its clock tower, Ankara Anıtkabir. Null: the city goes by its name. */
fun cityPicture(id: String): Boolean = id in setOf("adana", "izmir", "ankara")

@Composable
fun CityGlyph(id: String, size: Dp = 26.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        when (id) {
            "adana" -> {
                // the skewer, the meat in three pieces, a green pepper at the end
                drawLine(Color(0xFFB0BEC5), p(2f, 20f), p(22f, 4f), 1.6f * u, StrokeCap.Round)
                drawCircle(Color(0xFFB0BEC5), 1.6f * u, p(21.5f, 4.4f))
                listOf(6.5f to 16.4f, 10.5f to 13.2f, 14.5f to 10f).forEach { (x, y) ->
                    drawOval(Color(0xFF8D4A24), p(x - 2.6f, y - 2.2f), Size(5.2f * u, 4.4f * u))
                    drawOval(Color(0xFFC0672F), p(x - 1.6f, y - 1.6f), Size(2.6f * u, 1.6f * u))
                }
                drawOval(Color(0xFF43A047), p(16.6f, 5.4f), Size(4.4f * u, 3.2f * u))
                drawOval(Color(0xFFD32F2F), p(2.8f, 16.6f), Size(2.6f * u, 2.6f * u))
            }
            "izmir" -> {
                // the clock tower: a wider foot, the shaft, the clock, a small dome
                val stone = Color(0xFFE6C9A0); val line = Color(0xFF8D6E4C)
                drawRect(stone, p(6f, 19f), Size(12f * u, 3f * u))
                drawRect(stone, p(8f, 9f), Size(8f * u, 10.5f * u))
                drawRect(line, p(8f, 9f), Size(8f * u, 10.5f * u), style = Stroke(0.8f * u))
                drawRect(line, p(6f, 19f), Size(12f * u, 3f * u), style = Stroke(0.8f * u))
                drawCircle(Color.White, 2.6f * u, p(12f, 12.6f))
                drawCircle(line, 2.6f * u, p(12f, 12.6f), style = Stroke(0.8f * u))
                drawLine(line, p(12f, 12.6f), p(12f, 10.8f), 0.7f * u)
                drawLine(line, p(12f, 12.6f), p(13.4f, 12.6f), 0.7f * u)
                drawRect(line, p(10.5f, 16f), Size(3f * u, 3.5f * u))
                val dome = Path().apply { moveTo(7.5f * u, 9f * u); cubicTo(9f * u, 4.5f * u, 15f * u, 4.5f * u, 16.5f * u, 9f * u); close() }
                drawPath(dome, Color(0xFF90A4AE))
                drawLine(line, p(12f, 4.5f), p(12f, 2f), 0.9f * u)
            }
            "ankara" -> {
                // Anıtkabir: the steps, the row of columns, the flat roof
                val stone = Color(0xFFE0D6C2); val line = Color(0xFF7D7365)
                drawRect(stone, p(2f, 18f), Size(20f * u, 4f * u))
                drawRect(stone, p(4f, 8f), Size(16f * u, 3f * u))
                for (i in 0..5) drawRect(stone, p(4.6f + i * 2.8f, 11f), Size(1.6f * u, 7f * u))
                drawRect(line, p(4f, 8f), Size(16f * u, 3f * u), style = Stroke(0.7f * u))
                drawRect(line, p(2f, 18f), Size(20f * u, 4f * u), style = Stroke(0.7f * u))
                drawRect(Color(0xFFE53935), p(11.4f, 3f), Size(0.6f * u, 5f * u))
                drawRect(Color(0xFFE53935), p(12f, 3f), Size(3.2f * u, 2.2f * u))
            }
        }
    }
}
