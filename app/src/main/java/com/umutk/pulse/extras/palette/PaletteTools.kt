package com.umutk.pulse.extras.palette

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlin.math.pow

/** What a palette becomes outside Pulse: CSS variables, an Android colours.xml and a CSS gradient, and how readable a colour is on white and black. */
object PaletteTools {
    private fun hex(c: Int) = "#%06X".format(c and 0xFFFFFF)

    fun css(colors: List<Int>) = ":root {\n" + colors.mapIndexed { i, c -> "  --color-${i + 1}: ${hex(c)};" }.joinToString("\n") + "\n}"
    fun xml(colors: List<Int>) = "<resources>\n" + colors.mapIndexed { i, c -> "    <color name=\"palette_${i + 1}\">${hex(c)}</color>" }.joinToString("\n") + "\n</resources>"
    fun gradient(colors: List<Int>) = "background: linear-gradient(135deg, " + colors.joinToString(", ") { hex(it) } + ");"

    private fun lin(v: Int): Double { val s = v / 255.0; return if (s <= .03928) s / 12.92 else ((s + .055) / 1.055).pow(2.4) }
    fun luminance(c: Int) = .2126 * lin((c shr 16) and 255) + .7152 * lin((c shr 8) and 255) + .0722 * lin(c and 255)
    /** WCAG contrast ratio of two colours, 1 … 21. */
    fun contrast(a: Int, b: Int): Double { val x = luminance(a); val y = luminance(b); return (maxOf(x, y) + .05) / (minOf(x, y) + .05) }
    fun grade(r: Double) = when { r >= 7 -> "AAA"; r >= 4.5 -> "AA"; r >= 3 -> "AA large"; else -> "—" }

    fun copy(c: Context, label: String, text: String) { runCatching { (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(label, text)) } }
}

/** A colour's readability on white and on black. */
@Composable
fun ContrastRow(color: Int) {
    val onWhite = PaletteTools.contrast(color, 0xFFFFFFFF.toInt()); val onBlack = PaletteTools.contrast(color, 0xFF000000.toInt())
    Row {
        Text(tr("On white ", "Beyaz üstünde ") + "%.1f".format(onWhite) + " · " + PaletteTools.grade(onWhite), color = T.sub, fontSize = 12.sp)
        Text("     " + tr("On black ", "Siyah üstünde ") + "%.1f".format(onBlack) + " · " + PaletteTools.grade(onBlack), color = T.sub, fontSize = 12.sp, modifier = Modifier)
    }
}
