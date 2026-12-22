package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import android.content.Context
import android.graphics.*
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.xmlpull.v1.XmlPullParser

/** Theme Park / Hex tarzı ikon tasarımı: şekil, plaka (düz/gradyan), çerçeve, boyut, derinlik. */
data class Design(
    val shape: String = "orig", val plate: Int = 0, val plate2: Int = 0, val rim: Int = 0,
    val scale: Float = 1f, val depth: Boolean = false,
) { val isDefault get() = this == Design() }

val SHAPES = listOf("orig" to "Orijinal", "circle" to "Daire", "squircle" to "Squircle", "round" to "Yuvarlak kare", "tear" to "Damla", "hex" to "Altıgen", "shield" to "Kalkan")
val PLATES: List<Pair<Int, Int>> = listOf(
    0 to 0, 0xFF000000.toInt() to 0xFF000000.toInt(), 0xFFFFFFFF.toInt() to 0xFFFFFFFF.toInt(), 0xFF1C1C1E.toInt() to 0xFF3A3A3C.toInt(),
    0xFFE53935.toInt() to 0xFFFF6F60.toInt(), 0xFF3B9DC0.toInt() to 0xFF76A2F1.toInt(), 0xFF7E57C2.toInt() to 0xFFC097C5.toInt(),
    0xFF2E7D32.toInt() to 0xFF81C784.toInt(), 0xFFF19F8D.toInt() to 0xFFD399A6.toInt(), 0xFFFFB300.toInt() to 0xFFFFE082.toInt(),
)

private fun shapePath(shape: String, s: Float): Path {
    val p = Path(); val r = s / 2f
    when (shape) {
        "circle" -> p.addCircle(r, r, r, Path.Direction.CW)
        "round" -> p.addRoundRect(RectF(0f, 0f, s, s), s * 0.22f, s * 0.22f, Path.Direction.CW)
        "squircle" -> { // süper-elips n=4
            val n = 4.0; val pts = 120
            for (i in 0..pts) { val t = i * 2 * Math.PI / pts; val c = Math.cos(t); val sn = Math.sin(t)
                val x = r + r * Math.signum(c) * Math.pow(Math.abs(c), 2 / n); val y = r + r * Math.signum(sn) * Math.pow(Math.abs(sn), 2 / n)
                if (i == 0) p.moveTo(x.toFloat(), y.toFloat()) else p.lineTo(x.toFloat(), y.toFloat()) }
            p.close()
        }
        "tear" -> { p.addRoundRect(RectF(0f, 0f, s, s), floatArrayOf(r, r, r, r, r, r, s * 0.08f, s * 0.08f), Path.Direction.CW) }
        "hex" -> { for (i in 0 until 6) { val a = Math.PI / 3 * i - Math.PI / 2; val x = (r + r * Math.cos(a)).toFloat(); val y = (r + r * Math.sin(a)).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close() }
        "shield" -> { p.moveTo(s * .5f, s * .03f); p.quadTo(s * .75f, s * .12f, s * .91f, s * .14f); p.lineTo(s * .91f, s * .48f)
            p.cubicTo(s * .91f, s * .74f, s * .73f, s * .9f, s * .5f, s * .98f); p.cubicTo(s * .27f, s * .9f, s * .09f, s * .74f, s * .09f, s * .48f)
            p.lineTo(s * .09f, s * .14f); p.quadTo(s * .25f, s * .12f, s * .5f, s * .03f); p.close() }
        else -> p.addRect(0f, 0f, s, s, Path.Direction.CW)
    }
    return p
}

/** Çizgeyi kare bitmap'e çevirir; adaptif ikonlarda görünen orta bölge alınır. */
fun drawableBitmap(d: Drawable, size: Int = 192): Bitmap {
    val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888); val c = Canvas(b)
    if (android.os.Build.VERSION.SDK_INT >= 26 && d is AdaptiveIconDrawable) { val s = (size * 1.5f).toInt(); val o = -(s - size) / 2; d.setBounds(o, o, o + s, o + s) } else d.setBounds(0, 0, size, size)
    d.draw(c); return b
}

fun applyDesign(src: Bitmap, d: Design, size: Int = 192): Bitmap {
    if (d.isDefault) return Bitmap.createScaledBitmap(src, size, size, true)
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888); val c = Canvas(out); val s = size.toFloat()
    val path = shapePath(d.shape, s)
    c.save(); c.clipPath(path)
    if (d.plate != 0 || d.plate2 != 0) c.drawRect(0f, 0f, s, s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, s, s, d.plate, d.plate2, Shader.TileMode.CLAMP) })
    val k = (if (d.shape == "orig" && d.plate == 0) 1f else 0.78f) * d.scale
    val w = s * k; val o = (s - w) / 2
    c.drawBitmap(src, null, RectF(o, o, o + w, o + w), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    if (d.depth) c.drawRect(0f, 0f, s, s, Paint().apply { shader = LinearGradient(0f, 0f, 0f, s, 0x33FFFFFF, 0x33000000, Shader.TileMode.CLAMP) })
    c.restore()
    if (d.rim != 0) c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * 0.03f; color = d.rim })
    return out
}

@Composable
fun DesignControls(d: Design, onChange: (Design) -> Unit) {
    ChoiceRow("Şekil", SHAPES, d.shape, "Category") { onChange(d.copy(shape = it)) }
    Text(tl("Plaka"), style = Ty.labelSmall)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PLATES.forEach { (a, b) ->
            val sel = d.plate == a && d.plate2 == b
            Box(Modifier.size(26.dp).clip(CircleShape).background(if (a == 0) Color(0xFF444444) else Color(a)).border(if (sel) 2.dp else 1.dp, if (sel) Hot else Cs.outline, CircleShape)
                .clickable { onChange(d.copy(plate = a, plate2 = b)) }, Alignment.Center) { if (a == 0) Text("∅", fontSize = 12.sp, color = Color.White) }
        }
    }
    ChoiceRow("Çerçeve", listOf(0 to "Yok", 0xFFFFFFFF.toInt() to "Beyaz", 0xFF000000.toInt() to "Siyah", 0xFFE53935.toInt() to "Kırmızı"), d.rim, "RadioButtonUnchecked") { onChange(d.copy(rim = it)) }
    SwitchRow("3B derinlik", null, d.depth, "Layers") { onChange(d.copy(depth = it)) }
    ValueSlider("Boyut", d.scale, 0.6f..1.2f, fmt = { "${(it * 100).toInt()}%" }, onChange = { onChange(d.copy(scale = it)) }) {}
}

/** İkon paketinden (ADW/Nova appfilter.xml) uygulama → çizim adı eşlemesi. */
fun packMap(ctx: Context, pack: String): Map<String, String> = runCatching {
    val res = ctx.packageManager.getResourcesForApplication(pack)
    val parser: XmlPullParser = res.getIdentifier("appfilter", "xml", pack).takeIf { it != 0 }?.let { res.getXml(it) }
        ?: android.util.Xml.newPullParser().also { it.setInput(res.assets.open("appfilter.xml"), null) }
    val m = HashMap<String, String>()
    var e = parser.eventType
    while (e != XmlPullParser.END_DOCUMENT) {
        if (e == XmlPullParser.START_TAG && parser.name == "item") {
            val comp = parser.getAttributeValue(null, "component"); val dr = parser.getAttributeValue(null, "drawable")
            val pkg = comp?.substringAfter("ComponentInfo{", "")?.substringBefore('/')
            if (!pkg.isNullOrBlank() && !dr.isNullOrBlank() && pkg !in m) m[pkg] = dr
        }
        e = parser.next()
    }
    m
}.getOrDefault(emptyMap())

fun packDrawable(ctx: Context, pack: String, name: String): Drawable? = runCatching {
    val res = ctx.packageManager.getResourcesForApplication(pack)
    res.getIdentifier(name, "drawable", pack).takeIf { it != 0 }?.let { res.getDrawable(it, null) }
}.getOrNull()
