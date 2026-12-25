package com.umutk.pulse.extras.maps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr

/**
 * The junction view of a motorway exit or a fork, as car navigators draw it: the road ahead in perspective splitting in two, its
 * lanes painted, the lanes to be in shown in blue and the way to take marked with an arrow; the exit's sign on top. Shown from 800 m.
 */
object Junction {
    /** a step worth the big view: a ramp, a fork or a numbered motorway exit (not a roundabout's) */
    fun wants(st: RouteStep?): Boolean {
        if (st == null) return false
        val round = st.type == "roundabout" || st.type == "rotary" || st.type == "turn" && (st.text.contains("kavşak", true) || st.text.contains("roundabout", true))
        if (round) return false
        return st.type in setOf("fork", "off ramp", "on ramp", "ramp", "exit") || st.exit.isNotEmpty() ||
            (st.lanes.size >= 3 && st.modifier.startsWith("slight"))
    }

    @Composable
    fun View(st: RouteStep, metres: Double, modifier: Modifier = Modifier) {
        val right = !st.modifier.contains("left")
        val n = st.lanes.size.coerceIn(2, 6)
        val on = if (st.lanes.isNotEmpty()) st.lanes.map { it.on } else List(n) { i -> if (right) i == n - 1 else i == 0 }
        Box(modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF7FB2E5), Color(0xFFBFD9F2), Color(0xFF6E8B5A))))) {
            Canvas(Modifier.fillMaxWidth().height(170.dp)) {
                val w = size.width; val h = size.height; val hz = h * .34f
                // the ground
                drawRect(Color(0xFF5F7F4C), Offset(0f, hz), androidx.compose.ui.geometry.Size(w, h - hz))
                // the main road: wide at the bottom, narrowing to the horizon
                val bl = w * .08f; val br = w * .92f; val tl = w * .44f; val tr0 = w * .56f
                val mainR = if (right) tr0 - (tr0 - tl) * .45f else tr0
                val mainL = if (right) tl else tl + (tr0 - tl) * .45f
                val road = Path().apply { moveTo(bl, h); lineTo(mainL, hz); lineTo(mainR, hz); lineTo(br, h); close() }
                drawPath(road, Color(0xFF3B3F45))
                // the branch: curving off to the side
                val branch = Path().apply {
                    if (right) { moveTo(w * .55f, h * .62f); cubicTo(w * .66f, h * .5f, w * .8f, hz + 8f, w * .98f, hz + 4f); lineTo(w, hz + 26f); cubicTo(w * .86f, h * .5f, w * .8f, h * .62f, br, h); lineTo(w * .7f, h); close() }
                    else { moveTo(w * .45f, h * .62f); cubicTo(w * .34f, h * .5f, w * .2f, hz + 8f, w * .02f, hz + 4f); lineTo(0f, hz + 26f); cubicTo(w * .14f, h * .5f, w * .2f, h * .62f, bl, h); lineTo(w * .3f, h); close() }
                }
                drawPath(branch, Color(0xFF3B3F45))
                // the lanes: dashed lines between them, the ones to be in tinted blue
                for (i in 0 until n) {
                    val x0 = bl + (br - bl) * i / n; val x1 = bl + (br - bl) * (i + 1) / n
                    val t0 = mainL + (mainR - mainL) * i / n; val t1 = mainL + (mainR - mainL) * (i + 1) / n
                    if (on.getOrElse(i) { false }) drawPath(Path().apply { moveTo(x0 + 3, h); lineTo(t0, hz + 2); lineTo(t1, hz + 2); lineTo(x1 - 3, h); close() }, Color(0x993D8BFF))
                    if (i > 0) drawLine(Color.White.copy(alpha = .85f), Offset(x0, h), Offset(t0, hz), 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 16f)))
                }
                drawLine(Color.White, Offset(bl, h), Offset(mainL, hz), 4f); drawLine(Color.White, Offset(br, h), Offset(mainR, hz), 4f)
                // the way to take: a thick arrow into the branch
                val arrow = Path().apply {
                    if (right) { moveTo(w * .7f, h * .98f); cubicTo(w * .7f, h * .72f, w * .74f, h * .58f, w * .86f, h * .47f) }
                    else { moveTo(w * .3f, h * .98f); cubicTo(w * .3f, h * .72f, w * .26f, h * .58f, w * .14f, h * .47f) }
                }
                drawPath(arrow, Color(0xFF1A73E8), style = Stroke(w * .045f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                val tip = if (right) Offset(w * .86f, h * .47f) else Offset(w * .14f, h * .47f)
                val hd = w * .05f; val sx = if (right) -1f else 1f
                drawPath(Path().apply { moveTo(tip.x + sx * -hd * .2f, tip.y - hd * .9f); lineTo(tip.x + sx * -hd * 1.1f, tip.y + hd * .5f); lineTo(tip.x + sx * hd * .9f, tip.y + hd * .6f); close() }, Color(0xFF1A73E8))
            }
            // the sign: exit number and where it goes
            Box(Modifier.align(if (right) Alignment.TopEnd else Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0B6B3A)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text((if (st.exit.isNotEmpty()) tr("Exit ", "Çıkış ") + st.exit + "  " else "") + st.text.take(42), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 2)
            }
            Text(MapNav.distText(metres), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x99000000)).padding(horizontal = 8.dp, vertical = 2.dp))
        }
    }
}
