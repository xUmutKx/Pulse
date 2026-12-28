package com.umutk.pulse.extras.maps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sin

/** The small map over the street's picture: where one stands and which way one looks. A touch makes it larger or small again. */
@Composable
internal fun StreetMini(lat: Double, lon: Double, heading: Float, modifier: Modifier) {
    var big by rememberSaveable { mutableStateOf(false) }
    val side = if (big) 236.dp else 128.dp; val shape = RoundedCornerShape(18.dp); val c = LocalContext.current
    val z = 17; val n = 1 shl z; val tile = 118f
    val x = (lon + 180) / 360 * n; val s = sin(Math.toRadians(lat)); val y = (.5 - ln((1 + s) / (1 - s)) / (4 * PI)) * n
    Box(modifier.size(side).clip(shape).background(Color(0xFFE9E5DC)).clickable { big = !big }) {
        val half = side.value / 2 / tile
        for (tx in floor(x - half).toInt()..floor(x + half).toInt()) for (ty in floor(y - half).toInt()..floor(y + half).toInt()) key(tx, ty) {
            AsyncImage(ImageRequest.Builder(c).data("https://tile.openstreetmap.org/$z/$tx/$ty.png").addHeader("User-Agent", "Pulse-Maps/1.0 (Android)").build(), null,
                Modifier.offset((side.value / 2 + (tx - x) * tile).toFloat().dp, (side.value / 2 + (ty - y) * tile).toFloat().dp).requiredSize(tile.dp + .5.dp))
        }
        Canvas(Modifier.size(side)) {
            val m = Offset(size.width / 2, size.height / 2); val r = 46.dp.toPx(); val blue = Color(0xFF1A73E8)
            drawArc(Brush.radialGradient(listOf(blue.copy(alpha = .6f), blue.copy(alpha = 0f)), m, r), heading - 90 - 38, 76f, true, m - Offset(r, r), Size(r * 2, r * 2))
            drawCircle(Color.White, 8.dp.toPx(), m); drawCircle(blue, 5.6.dp.toPx(), m); drawCircle(Color(0x33000000), 8.dp.toPx(), m, style = Stroke(1.dp.toPx()))
        }
        Text("© OpenStreetMap", color = Color(0xCC000000), fontSize = 7.5.sp, lineHeight = 9.sp, modifier = Modifier.align(Alignment.BottomEnd).background(Color(0x99FFFFFF)).padding(horizontal = 4.dp, vertical = 1.dp))
        Box(Modifier.size(side).border(1.5.dp, Color(0x55000000), shape))
    }
}
