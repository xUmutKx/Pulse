package com.umutk.pulse.extras.maps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSlider
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A fixed pseudo-random in 0..1 for a grid cell, so the preview city does not flicker while the slider moves. */
private fun cellRnd(i: Int, j: Int, salt: Int): Double { var h = i * 73856093 xor j * 19349663 xor salt * 83492791; h = h xor (h ushr 13); h *= 1274126177; return ((h ushr 8) and 0xFFFF) / 65535.0 }

/** Draws [pieces] (already placed in metres) as an isometric picture, turned by [turn] radians, into the canvas. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.iso(pieces: List<Triple<Map3d.Shape, Double, Double>>, turn: Double, scale: Float, cx: Float, cy: Float, bg: Color) {
    val ca = cos(turn); val sa = sin(turn); val tilt = 0.55f
    class P(val x: Float, val y: Float, val z: Double)
    fun proj(x: Double, y: Double, z: Double): Offset {
        val rx = x * ca - y * sa; val ry = x * sa + y * ca
        return Offset(cx + (rx * scale).toFloat(), cy + (ry * scale * tilt - z * scale * 0.82).toFloat())
    }
    fun depth(x: Double, y: Double) = x * sa + y * ca
    // far pieces first
    val sorted = pieces.sortedBy { (s, ox, oy) -> depth(ox + s.pts.sumOf { it.first } / s.pts.size, oy + s.pts.sumOf { it.second } / s.pts.size) }
    for ((s, ox, oy) in sorted) {
        val base = Color(s.color)
        val n = s.pts.size
        // walls of this piece, far ones first
        val walls = (0 until n).map { i -> val a = s.pts[i]; val b = s.pts[(i + 1) % n]; Triple(a, b, depth(ox + (a.first + b.first) / 2, oy + (a.second + b.second) / 2)) }.sortedBy { it.third }
        for ((a, b, _) in walls) {
            val nx = b.second - a.second; val ny = -(b.first - a.first)   // outward normal for a clockwise-in-screen ring
            val ang = atan2n(nx * ca - ny * sa, nx * sa + ny * ca)
            val shade = (0.62f + 0.38f * (0.5f + 0.5f * ang)).coerceIn(0.5f, 1f)
            val path = Path().apply {
                val p1 = proj(ox + a.first, oy + a.second, s.b); val p2 = proj(ox + b.first, oy + b.second, s.b)
                val p3 = proj(ox + b.first, oy + b.second, s.h); val p4 = proj(ox + a.first, oy + a.second, s.h)
                moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); close()
            }
            // a wall that faces away is hidden by the others; draw only those that face the viewer (rotated normal pointing to +y on screen)
            val facing = (nx * sa + ny * ca)
            if (facing >= -0.0001) drawPath(path, Color(base.red * shade, base.green * shade, base.blue * shade, 1f))
        }
        val top = Path().apply {
            s.pts.forEachIndexed { i, p -> val q = proj(ox + p.first, oy + p.second, s.h); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }
            close()
        }
        drawPath(top, Color((base.red * 1.08f).coerceAtMost(1f), (base.green * 1.08f).coerceAtMost(1f), (base.blue * 1.08f).coerceAtMost(1f), 1f))
    }
}
private fun atan2n(x: Double, y: Double): Float { val l = kotlin.math.hypot(x, y); return if (l < 1e-9) 0f else (x / l).toFloat() }

/** A model as a small still picture. */
@Composable
internal fun Map3dPicture(m: Map3d.Model, modifier: Modifier) {
    val pieces = remember(m) {
        val (l, w, h) = when (m.kind) { "car" -> Triple(4.5, 1.9, 0.0); "person" -> Triple(.6, .4, 0.0); "tower" -> Triple(26.0, 24.0, 90.0); "block" -> Triple(25.0, 16.0, 20.0); "row" -> Triple(8.0, 13.0, 14.0); "flat" -> Triple(14.0, 13.0, 13.0); else -> Triple(10.5, 9.0, 6.2) }
        Map3d.shapes(m, l, w, h, round = 10, tiers = 4).map { sh -> Triple(Map3d.Shape(sh.pts.map { it.first to -it.second }.asReversed(), sh.b, sh.h, sh.color), 0.0, 0.0) }
    }
    val top = remember(pieces) { pieces.maxOf { it.first.h } }; val wide = remember(pieces) { pieces.maxOf { p -> p.first.pts.maxOf { kotlin.math.hypot(it.first, it.second) } } * 2 }
    Canvas(modifier) {
        val scale = minOf(size.width / wide.toFloat(), size.height / (top * .82 + wide * .55).toFloat()) * .94f
        iso(pieces, -.6, scale, size.width / 2, size.height / 2 + (top * .41 * scale).toFloat(), Color.Transparent)
    }
}

private val plain = listOf(0xFFB8BEC8.toInt(), 0xFFC9C2B6.toInt(), 0xFFA9B4C0.toInt(), 0xFFD6D0C4.toInt())

/** The preview scene: a few streets of buildings of the kind (the slider decides how many carry the own model), or the one car / person. */
private fun scene(kind: String, model: Map3d.Model?, density: Int): Pair<List<Triple<Map3d.Shape, Double, Double>>, Double> {
    val out = ArrayList<Triple<Map3d.Shape, Double, Double>>()
    if (!Map3d.isBuilding(kind)) {
        val (l, w) = Map3d.footprint(kind)
        val m = model
        if (m != null) Map3d.shapes(m, l, w, 0.0).forEach { out += Triple(it, 0.0, 0.0) }
        else out += Triple(Map3d.Shape(listOf(-l / 2 to -w / 2, l / 2 to -w / 2, l / 2 to w / 2, -l / 2 to w / 2), 0.0, if (kind == "car") 1.4 else 1.7, 0xFFB8BEC8.toInt()), 0.0, 0.0)
        return out to (if (kind == "car") 8.0 else 2.2)
    }
    val n = 5; val step = 26.0
    val hMain = when (kind) { "tower" -> 70.0; "block" -> 22.0; "row", "flat" -> 13.0; else -> 7.0 }
    for (i in 0 until n) for (j in 0 until n) {
        val ox = (i - n / 2) * step; val oy = (j - n / 2) * step
        val len = 14.0 + cellRnd(i, j, 1) * 6; val wid = 12.0 + cellRnd(i, j, 2) * 6
        val h = hMain * (0.7 + cellRnd(i, j, 3) * 0.7)
        val own = model != null && cellRnd(i, j, 4) * 100 < density
        if (own) Map3d.shapes(model!!, len, wid, h).forEach { out += Triple(it, ox, oy) }
        else out += Triple(Map3d.Shape(listOf(-len / 2 to -wid / 2, len / 2 to -wid / 2, len / 2 to wid / 2, -len / 2 to wid / 2), 0.0, h, plain[(i + j) % plain.size]), ox, oy)
    }
    return out to (n * step * 1.1)
}

@Composable
fun Map3dStudio(onChange: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var rev by remember { mutableIntStateOf(0) }
    var kind by remember { mutableStateOf("tower") }
    var pick by remember { mutableIntStateOf(0) }
    var notes by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    // a ready model that is only looked at (not one of the person's own)
    var look by remember { mutableStateOf<Map3d.Model?>(null) }
    var stockRead by remember { mutableStateOf(Map3d.stock.isNotEmpty()) }
    androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { Map3d.loadStock(ctx) }; stockRead = true }
    val ready = remember(kind, stockRead) { Map3d.stockOf(kind) + Map3dReady.of(kind) }
    val list = remember(rev, kind) { Map3d.of(kind) }
    val model = look?.takeIf { it.kind == kind } ?: list.getOrNull(pick.coerceIn(0, (list.size - 1).coerceAtLeast(0))) ?: ready.firstOrNull()
    val dens = Map3d.density[kind] ?: 85
    val turn by rememberInfiniteTransition(label = "m3").animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart), label = "t")
    val sc = remember(kind, model, dens) { scene(kind, model, dens) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(T.bg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
                Text0(tr("3D models", "3D modeller"), 20)
            }
            // the live picture
            Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)).background(if (T.dark) Color(0xFF15171B) else Color(0xFFE9EDF2))) {
                Canvas(Modifier.fillMaxSize()) {
                    val extent = sc.second.toFloat()
                    val scale = size.minDimension / extent * 0.95f
                    iso(sc.first, turn.toDouble(), scale, size.width / 2, size.height * 0.55f, Color.Transparent)
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Map3d.kinds.forEach { k ->
                    Column(Modifier.clip(RoundedCornerShape(12.dp)).background(if (k == kind) T.accent.copy(alpha = .16f) else Color.Transparent)
                        .border(if (k == kind) 2.dp else 1.dp, if (k == kind) T.accent else T.sub.copy(alpha = .3f), RoundedCornerShape(12.dp))
                        .clickable { kind = k; pick = 0; look = null }.padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        PIcon(when (k) { "car" -> "car"; "person" -> "person"; "house" -> "home"; else -> "cube" }, if (k == kind) T.accent else T.text, 24.dp)
                        Text0(Map3d.kindName(k), 12, if (k == kind) T.accent else T.text)
                    }
                }
            }
            val prompt = remember(kind, notes) { Map3d.prompt(kind, notes) }
            PCard {
                PField(notes, { notes = it }, tr("Style, details", "Stil, ayrıntı"), icon = null)
                Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(10.dp)).background(T.sub.copy(alpha = .10f)).verticalScroll(rememberScrollState()).padding(10.dp)) {
                    Text0(prompt, 11, T.sub, mono = true)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PButton(tr("Copy prompt", "İstemi kopyala"), Modifier.weight(1f), icon = null) {
                        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Pulse 3D prompt", prompt))
                        Toast.makeText(ctx, tr("Copied", "Kopyalandı"), Toast.LENGTH_SHORT).show()
                    }
                    PButton(tr("Paste model", "Modeli yapıştır"), Modifier.weight(1f), icon = null) {
                        val t = (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
                        val m = Map3d.parse(t)
                        if (m == null) msg = tr("That is not a Pulse 3D model.", "Bu bir Pulse 3D modeli değil.")
                        else { Map3d.add(ctx, m); look = null; kind = m.kind; pick = Map3d.of(m.kind).lastIndex; rev++; msg = tr("Added: ", "Eklendi: ") + m.name; onChange() }
                    }
                }
                if (msg.isNotBlank()) Text0(msg, 13, T.sub)
            }
            PCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text0(tr("On the map", "Haritada"), 15, modifier = Modifier.weight(1f))
                    PSwitch(Map3d.enabled[kind] != false, { Map3d.setOn(ctx, kind, it); rev++; onChange() })
                }
                if (Map3d.isBuilding(kind) && kind != "house") Row(verticalAlignment = Alignment.CenterVertically) {
                    Text0(tr("Ready-made models", "Hazır modeller"), 15, modifier = Modifier.weight(1f))
                    var readyOn by remember { mutableStateOf(Map3d.ready) }
                    PSwitch(readyOn, { readyOn = it; Map3d.setReady(ctx, it); onChange() })
                }
                run {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PIcon("cube", T.sub, 18.dp)
                        Box(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            PSlider(dens.toFloat(), { Map3d.setDensity(ctx, kind, it.toInt()); rev++ }, 0f..100f, onDone = { onChange() })
                        }
                        Text0("$dens%", 14)
                    }
                }
            }
            // the models that come with Pulse, already on the map: a tap shows one above, + makes it one of the person's own (seen more often)
            if (ready.isNotEmpty()) PCard {
                androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ready.size) { i ->
                        val m = ready[i]; val on = m === model
                        Box(Modifier.size(104.dp).clip(RoundedCornerShape(12.dp)).background(if (on) T.accent.copy(alpha = .14f) else T.sub.copy(alpha = .08f)).clickable { look = m }) {
                            Map3dPicture(m, Modifier.fillMaxSize().padding(6.dp))
                            if (on && list.none { it.name == m.name }) Box(Modifier.align(Alignment.TopEnd).size(32.dp).clip(RoundedCornerShape(50)).background(T.accent).clickable { Map3d.add(ctx, m); look = null; pick = Map3d.of(kind).lastIndex; rev++; onChange() }, contentAlignment = Alignment.Center) { PIcon("add", if (T.dark) Color.Black else Color.White, 18.dp) }
                        }
                    }
                }
                look?.let { Text0(it.name, 13, T.sub) }
            }
            if (list.isNotEmpty()) PCard {
                list.forEachIndexed { i, m ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (i == pick && look == null) T.accent.copy(alpha = .14f) else Color.Transparent).clickable { look = null; pick = i }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text0(m.name, 15, modifier = Modifier.weight(1f)); Text0("${m.parts.size}", 12, T.sub)
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(50)).clickable { Map3d.remove(ctx, m); pick = 0; rev++; onChange() }, contentAlignment = Alignment.Center) { PIcon("delete", T.sub, 18.dp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Text0(s: String, size: Int, color: Color = T.text, mono: Boolean = false, modifier: Modifier = Modifier) {
    androidx.compose.material3.Text(s, modifier, color = color, fontSize = size.sp, fontFamily = if (mono) FontFamily.Monospace else null)
}
