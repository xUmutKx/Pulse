// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Currency
import java.util.Date
import java.util.Locale

internal fun moneyOf(cur: String, cents: Int): String {
    val c = runCatching { Currency.getInstance(cur) }.getOrNull()
    val digits = c?.defaultFractionDigits?.takeIf { it >= 0 } ?: 2
    return NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
        if (c != null) currency = c
        minimumFractionDigits = digits; maximumFractionDigits = digits
    }.format(cents / Math.pow(10.0, digits.toDouble()))
}

/** On a Steam game's page: the prices seen for it, its lowest, and a small chart. Kept for wishlist games. */
@Composable
fun PriceHistoryCard(s: Store, a: AppItem, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val id = a.pkg.removePrefix("steam:").takeIf { it.isNotBlank() && it.all(Char::isDigit) } ?: return
    val wished = s.isWished(a)
    var pts by remember(id) { mutableStateOf(PriceHistory.of(ctx, id)) }
    LaunchedEffect(id, wished) { if (wished) { PriceHistory.refresh(ctx, id); pts = PriceHistory.of(ctx, id) } }
    val steam = s.design.steam
    val box = if (steam) Steam.box else MaterialTheme.colorScheme.surfaceContainerHigh
    val text = if (steam) Steam.text else MaterialTheme.colorScheme.onSurface
    val dim = if (steam) Steam.dim else MaterialTheme.colorScheme.onSurfaceVariant
    val line = if (steam) Steam.link else MaterialTheme.colorScheme.primary
    val good = Color(0xFF8CC63F)
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(if (steam) Steam.corner.dp else 12.dp)).background(box).padding(14.dp)) {
        Text(t("Fiyat geçmişi", "Price history"), color = text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (!wished && pts.isEmpty()) { Text(t("İstek listene ekle, fiyatını her gün kaydedeyim.", "Add it to your wishlist and its price is kept every day."), Modifier.padding(top = 4.dp), color = dim, fontSize = 13.sp); return@Column }
        if (pts.isEmpty()) { Text(t("Fiyatı okunuyor…", "Reading the price…"), Modifier.padding(top = 4.dp), color = dim, fontSize = 13.sp); return@Column }
        val cur = PriceHistory.curOf(ctx, id)
        val low = pts.minBy { it.cents }; val high = pts.maxOf { it.cents }; val now = pts.last()
        val df = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
        Row(Modifier.padding(top = 8.dp)) {
            listOf(t("Şimdi", "Now") to moneyOf(cur, now.cents), t("En düşük", "Lowest") to moneyOf(cur, low.cents), t("En yüksek", "Highest") to moneyOf(cur, high)).forEach { (k, v) ->
                Column(Modifier.weight(1f)) {
                    Text(k, color = dim, fontSize = 12.sp)
                    Text(v, color = if (k == t("En düşük", "Lowest")) good else text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (pts.size >= 2) {
            Canvas(Modifier.fillMaxWidth().height(70.dp).padding(top = 10.dp)) {
                val d0 = pts.first().day.toFloat(); val span = (pts.last().day - pts.first().day).coerceAtLeast(1).toFloat()
                val lo = low.cents.toFloat(); val range = (high - low.cents).coerceAtLeast(1).toFloat()
                fun at(p: PriceHistory.Pt) = Offset((p.day - d0) / span * size.width, size.height - (p.cents - lo) / range * size.height * .9f - size.height * .05f)
                // a step line: a price holds until the next one seen
                val path = Path().apply {
                    var y = at(pts[0]).y
                    moveTo(0f, y)
                    pts.drop(1).forEach { p -> val o = at(p); lineTo(o.x, y); lineTo(o.x, o.y); y = o.y }
                    lineTo(size.width, y)
                }
                val fill = Path().apply { addPath(path); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
                drawPath(fill, Brush.verticalGradient(listOf(line.copy(alpha = .25f), Color.Transparent)))
                drawPath(path, line, style = Stroke(2.dp.toPx()))
                drawCircle(good, 3.5.dp.toPx(), at(low))
            }
        }
        Text(t("${pts.size} gün kayıtlı · en düşük ${df.format(Date(low.day * 86_400_000L))}", "${pts.size} days kept · lowest on ${df.format(Date(low.day * 86_400_000L))}") +
            if (now.cents <= low.cents && pts.size > 1) t(" · şu an en düşükte", " · at its lowest now") else "",
            Modifier.padding(top = 6.dp), color = dim, fontSize = 12.sp)
    }
}
