package com.umutk.pulse.extras.maps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer

/**
 * The transit operators' own marks: each operator's short name on its own colours (İETT, Metro İstanbul, Tekulaş, Adana, EGO, ESHOT...),
 * on its lines in the transit sheet and on the stops of an open line. Drawn here (a name on a colour), no company artwork is copied.
 */
object Operators {
    class Op(val id: String, val short: String, val bg: Long, val fg: Long = 0xFFFFFFFF)

    private val known = listOf(
        Regex("metro ?istanbul|istanbul ulasim") to Op("metroist", "M", 0xFFE30613),
        Regex("\\biett\\b|istanbul elektrik") to Op("iett", "İETT", 0xFF00519E),
        Regex("sehir hatlari|\\bido\\b|turyol|dentur") to Op("ferry", "ŞH", 0xFF0B5EA8),
        Regex("marmaray|tcdd") to Op("tcdd", "TCDD", 0xFF1B3D8F),
        Regex("otobus a\\.?s|ozel halk otobus|\\boho\\b") to Op("oho", "ÖHO", 0xFF3A5BA9),
        Regex("tekula") to Op("tekulas", "TKL", 0xFF0072BC),
        Regex("adana") to Op("adana", "ADN", 0xFF0A7A3E),
        Regex("\\bego\\b|ankaray|ankara") to Op("ego", "EGO", 0xFF1A4E8F),
        Regex("eshot|izban|izdeniz|izmir") to Op("izmir", "İZM", 0xFF0067B1),
        Regex("burula|bursa") to Op("burulas", "BRL", 0xFFD71920),
        Regex("antalya|antray") to Op("antalya", "ANT", 0xFFE87511),
        Regex("konya") to Op("konya", "KNY", 0xFF7E2B8F),
        Regex("mersin") to Op("mersin", "MRS", 0xFF00838F),
        Regex("gaziula|gaziantep") to Op("gaziantep", "GZU", 0xFFB71C1C),
        Regex("kayseray|kayseri") to Op("kayseri", "KYS", 0xFF00695C),
        Regex("estram|eskisehir") to Op("eskisehir", "EST", 0xFF283593),
    )
    private val cityOp = mapOf("adana" to "adana", "ankara" to "ego", "izmir" to "izmir", "bursa" to "burulas", "antalya" to "antalya", "konya" to "konya",
        "mersin" to "mersin", "gaziantep" to "gaziantep", "kayseri" to "kayseri", "eskisehir" to "eskisehir", "ist" to "iett", "tek" to "tekulas")

    fun byId(id: String) = known.firstOrNull { it.second.id == id }?.second

    /** The operator of a line: from its operator's name, else from its kind and the city it runs in. */
    fun of(operator: String, kind: String = "", city: String = ""): Op? {
        val f = Pharmacy.fold(operator)
        known.firstOrNull { it.first.containsMatchIn(f) }?.second?.let { return it }
        if (city == "ist" && kind in setOf("subway", "light_rail", "tram", "funicular", "monorail")) return byId("metroist")
        if (city == "ist" && kind == "ferry") return byId("ferry")
        // a city's own buses, metro and tram are its municipality's (a minibus or dolmuş with no operator is a private line: no mark)
        cityOp[city]?.let { id -> if (kind in setOf("", "bus", "metrobus", "trolleybus", "subway", "light_rail", "tram")) return byId(id) }
        if (operator.isBlank()) return null
        // an operator Pulse does not know: its initials on a grey
        val ini = operator.split(Regex("[\\s.-]+")).filter { it.isNotBlank() && it[0].isLetter() }.take(3).joinToString("") { it.take(1).uppercase() }
        return if (ini.isBlank()) null else Op("x_$ini", ini, 0xFF546E7A)
    }

    @Composable
    fun Mark(op: Op?, modifier: Modifier = Modifier) {
        if (op == null) return
        Box(modifier.height(20.dp).widthIn(min = 20.dp).clip(RoundedCornerShape(5.dp)).background(Color(op.bg)).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
            Text(op.short, color = Color(op.fg), fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }

    fun bitmap(op: Op, dens: Float): Bitmap {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9.5f * dens; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        val h = 17 * dens; val w = maxOf(h, p.measureText(op.short) + 8 * dens)
        val b = Bitmap.createBitmap(w.toInt() + 2, h.toInt() + 2, Bitmap.Config.ARGB_8888); val c = Canvas(b)
        p.color = 0xFFFFFFFF.toInt(); c.drawRoundRect(RectF(0f, 0f, w + 2, h + 2), 5 * dens, 5 * dens, p)
        p.color = op.bg.toInt(); c.drawRoundRect(RectF(1.5f, 1.5f, w + .5f, h + .5f), 4 * dens, 4 * dens, p)
        p.color = op.fg.toInt(); c.drawText(op.short, (w + 2) / 2, (h + 2) / 2 - (p.descent() + p.ascent()) / 2, p)
        return b
    }

    const val LAYER = "pulse-tstops-op"
    /** The open line's operator mark beside each of its stops on the map (none: no mark). */
    fun showOnStops(s: Style?, op: Op?, dens: Float) {
        val st = s ?: return
        runCatching {
            if (st.getLayer(LAYER) == null) st.addLayerAbove(SymbolLayer(LAYER, "pulse-tstops").withProperties(
                PropertyFactory.iconImage("pulse-op-cur"), PropertyFactory.iconAllowOverlap(false), PropertyFactory.iconOptional(true),
                PropertyFactory.iconOffset(arrayOf(0f, -14f)), PropertyFactory.iconSize(0.9f)), "pulse-tstops-dot")
            if (op != null) st.addImage("pulse-op-cur", bitmap(op, dens))
            (st.getLayer(LAYER) as? SymbolLayer)?.setProperties(PropertyFactory.visibility(if (op != null) "visible" else "none"))
        }
    }
}
