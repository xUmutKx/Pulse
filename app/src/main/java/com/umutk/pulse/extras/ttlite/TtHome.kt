package com.umutk.pulse.extras.ttlite

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.FitText
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PProgress
import com.umutk.pulse.PUsageBar
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.bevel
import com.umutk.pulse.extras.ucuzbul.PkBar
import com.umutk.pulse.extras.ucuzbul.PkHead
import com.umutk.pulse.extras.ucuzbul.PkIcon
import com.umutk.pulse.extras.ucuzbul.PkNote
import com.umutk.pulse.extras.ucuzbul.PkTap
import com.umutk.pulse.extras.ucuzbul.pkBad
import com.umutk.pulse.oem
import com.umutk.pulse.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

private val accent: Color get() = Look.accent.copy(alpha = 1f)

private fun money(a: String): String {
    if (a.isEmpty()) return "—"
    return if (a.any { it.isDigit() } && "TL" !in a.uppercase(Locale.ROOT) && "₺" !in a) "$a ₺" else a
}

@Composable
private fun CardTitle(icon: Int, text: String, end: String = "") {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PkIcon(icon)
        PkHead(text, Modifier.weight(1f).padding(horizontal = 10.dp))
        if (end.isNotEmpty()) PkNote(end)
    }
}

@Composable
private fun Kv(k: String, v: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(k, color = T.sub, fontSize = 13.sp)
        Text(v.ifEmpty { "—" }, color = T.text, fontSize = 16.sp)
    }
}

@Composable
internal fun TtHome(m: TtModel, onBill: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (m.status.isNotEmpty()) PkNote(m.status, Modifier.padding(horizontal = 4.dp))
        val d = m.usage
        if (d == null) { if (m.busy) PProgress(null); return@Column }
        val rows = remember(d, m.order) { TtRow.parse(d, m.order) }
        when {
            rows.isEmpty() -> PCard {
                CardTitle(R.drawable.ttlite_ic_usage, tr("Usage", "Kullanım Detayları"))
                PkNote(tr("No usage data", "Kullanım verisi alınamadı"))
            }
            m.layout == 1 -> rows.forEach { r -> PCard { PkHead(r.name); PackStack(r.all) } }
            m.layout == 2 -> CompactCard(rows)
            else -> TabsCard(rows)
        }
        m.commitment?.takeIf { it.str("startDate").isNotEmpty() || it.str("endDate").isNotEmpty() }?.let { cm ->
            PCard {
                val left = cm.optInt("remainingDay", -1)
                CardTitle(R.drawable.ttlite_ic_doc, cm.str("commitmentLabel").ifEmpty { tr("Your tariff commitment", "Tarife Taahhüdünüz") }, if (left >= 0) tr("$left days left", "$left gün kaldı") else "")
                Row {
                    Kv(cm.str("startDateLabel").ifEmpty { tr("Start", "Taahhüt Başlangıç") }, TtRow.date(cm.optString("startDate"), false), Modifier.weight(1f))
                    Kv(cm.str("endDateLabel").ifEmpty { tr("End", "Taahhüt Bitiş") }, TtRow.date(cm.optString("endDate"), false), Modifier.weight(1f))
                }
            }
        }
        PCard {
            CardTitle(R.drawable.ttlite_ic_gift, "Sil Süpür")
            val g = remember(m.campaigns) { gifts(m.campaigns) }
            if (g.isEmpty()) PkNote(when {
                m.giftError.isNotEmpty() -> tr("The gifts did not come", "Hediyeler alınamadı") + "\n" + m.giftError
                m.campaigns == null -> if (m.busy) tr("Loading…", "Yükleniyor…") else tr("The gifts did not come", "Hediyeler alınamadı")
                else -> others(m.campaigns).let { n -> tr("No Sil Süpür gift right now", "Şu an Sil Süpür hakkı yok") + (if (n > 0) tr(" ($n paid or other offers left out)", " (ücretli ya da başka $n teklif gösterilmedi)") else "") }
            })
            g.forEach { (o, second) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(giftTitle(o), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(end = 10.dp))
                    var taken by remember(o) { mutableStateOf(false) }
                    if (o.optBoolean("activated")) PkNote(tr("Active", "Aktif"))
                    else if (!taken) PButton(tr("Scratch", "Kazı"), compact = true) { taken = true; m.take(o, second) }
                }
            }
        }
        if (d.optString("_t") == "post") PCard(Modifier.clickable(onClick = onBill)) { BillHead(d, true) }
        else PCard {
            CardTitle(R.drawable.ttlite_ic_bill, tr("Balance", "Bakiye"))
            FitText(money(d.str("_bal")), T.text, 32.sp, weight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BillHead(d: JSONObject, open: Boolean) {
    val month = d.str("monthName")
    val cut = d.str("cutOff").let { if (open) it.replace(Regex("\\s*\\d{1,2}:\\d{2}$"), "") else it }
    val left = d.optInt("kesimTarihiKalanGun", -1)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            CardTitle(R.drawable.ttlite_ic_bill, tr("Current bill", "Güncel Fatura") + if (month.isEmpty()) "" else "  •  $month")
            FitText(money(d.str("amount")), T.text, 32.sp, weight = FontWeight.Bold)
        }
        if (open) PkIcon(R.drawable.ttlite_ic_next, T.sub, 20.dp)
    }
    if (cut.isNotEmpty() || left >= 0) Row {
        Kv(tr("Cut-off", "Kesim tarihi"), cut, Modifier.weight(1f))
        Kv(tr("Time left", "Kalan süre"), if (left >= 0) tr("$left days", "$left gün") else "", Modifier.weight(1f))
    }
}

// ---------------------------------------------------------------- the packages

/** Look 1: internet, minutes and SMS on tabs, sideways between them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TabsCard(rows: List<TtRow>) {
    var tab0 by remember { mutableIntStateOf(0) }
    val tab = tab0.coerceIn(rows.indices)
    val step by rememberUpdatedState { d: Int -> tab0 = (tab + d + rows.size) % rows.size }
    PCard(Modifier.pointerInput(rows.size) {
        var sum = 0f
        detectHorizontalDragGestures(onDragStart = { sum = 0f }, onDragEnd = { if (rows.size > 1 && abs(sum) > 56.dp.toPx()) step(if (sum < 0) 1 else -1) }) { ch, x -> ch.consume(); sum += x }
    }) {
        CardTitle(R.drawable.ttlite_ic_usage, tr("Usage", "Kullanım Detayları"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { rows.forEachIndexed { i, r -> PChip(i == tab, r.name) { tab0 = i } } }
        androidx.compose.runtime.key(rows[tab].key) { PackStack(rows[tab].all) }
    }
}

/** The packages of one kind as a pile of cards: the open one in front, up and down between them. */
@Composable
private fun PackStack(ps: List<TtRow>) {
    val t = T
    val n = ps.size
    var idx0 by remember { mutableIntStateOf(0) }
    var dir by remember { mutableIntStateOf(1) }
    val idx = idx0.coerceIn(ps.indices)
    val step by rememberUpdatedState { d: Int -> dir = d; idx0 = (idx + d + n) % n }
    val shape = RoundedCornerShape(if (t.material || oem) 18.dp else t.radius)
    val base = t.panel.copy(alpha = 1f)
    fun tone(a: Float) = t.text.copy(alpha = a).compositeOver(base)
    val behind = (n - 1).coerceIn(0, 2)
    @Composable fun sheet(m: Modifier, a: Float, content: @Composable () -> Unit) =
        Box(m.background(if (t.bevel) base else tone(a), shape).then(if (t.bevel) Modifier.bevel(true) else if (t.material || oem) Modifier else Modifier.border(1.dp, t.line, shape))) { content() }
    Box(Modifier.fillMaxWidth().then(if (n < 2) Modifier else Modifier.pointerInput(n) {
        var sum = 0f
        detectVerticalDragGestures(onDragStart = { sum = 0f }, onDragEnd = { if (abs(sum) > 40.dp.toPx()) step(if (sum < 0) 1 else -1) }) { ch, y -> ch.consume(); sum += y }
    })) {
        for (i in behind downTo 1) sheet(Modifier.matchParentSize().padding(start = (10 * i).dp, end = (10 * i).dp, top = (8 * i).dp, bottom = (8 * (behind - i)).dp), if (i == 1) .11f else .16f) {}
        Box(Modifier.padding(bottom = (8 * behind).dp)) {
            AnimatedContent(idx, transitionSpec = { (slideInVertically(tween(260)) { it / 5 * dir } + fadeIn(tween(260))) togetherWith fadeOut(tween(120)) }, label = "pack") { i ->
                sheet(Modifier.fillMaxWidth(), .06f) { PackView(ps[i.coerceIn(ps.indices)], i, n) { step(it) } }
            }
        }
    }
}

@Composable
private fun PackView(r: TtRow, idx: Int, n: Int, step: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.title, color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (n > 1) {
                PkTap(tr("Previous package", "Önceki paket"), Modifier.size(32.dp), { step(-1) }) { PkIcon(R.drawable.ttlite_ic_up, T.text, 18.dp) }
                PkNote("${idx + 1}/$n")
                PkTap(tr("Next package", "Sonraki paket"), Modifier.size(32.dp), { step(1) }) { PkIcon(R.drawable.ttlite_ic_down, T.text, 18.dp) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row {
                    Kv(tr("Used", "Kullanılan"), r.used, Modifier.weight(1f))
                    Kv(tr("Total", "Toplam"), r.total, Modifier.weight(1f))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(T.line))
                Kv(tr("Renewal / end", "Yenileme / Bitiş Tarihi"), r.date)
            }
            Ring(r)
        }
        if (n > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            val dot = if (T.material || oem || T.id == "win11") CircleShape else RoundedCornerShape(0.dp)
            repeat(n) { Box(Modifier.size(6.dp).background(if (it == idx) accent else T.sub.copy(alpha = .4f), dot)) }
        }
    }
}

/** What is left, as a ring: the gradient in the Material looks, one flat colour in the Windows ones. */
@Composable
private fun Ring(r: TtRow) {
    val to = r.leftFrac
    val a = remember { Animatable(0f) }
    LaunchedEffect(to) { a.animateTo(to, tween(800)) }
    val soft = T.material || oem
    val track = T.text.copy(alpha = .14f)
    val ink = if (soft) Brush.sweepGradient(0f to Color(0xFF00C2E0), .55f to Color(0xFF5B4FCF), .85f to Color(0xFFE0245E), 1f to Color(0xFF00C2E0)) else SolidColor(accent)
    Box(Modifier.size(118.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().rotate(-90f)) {
            val w = 10.dp.toPx()
            val s = Size(size.width - w, size.height - w)
            val o = Offset(w / 2, w / 2)
            drawArc(track, 0f, 360f, false, o, s, style = Stroke(w))
            if (a.value > 0f) drawArc(ink, 0f, 360f * a.value, false, o, s, style = Stroke(w, cap = if (soft) StrokeCap.Round else StrokeCap.Butt))
        }
        Column(Modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(tr("Left", "Kalan"), color = T.sub, fontSize = 13.sp)
            FitText(r.left.ifEmpty { "—" }, T.text, if (r.unl) 34.sp else 19.sp, weight = FontWeight.Bold)
        }
    }
}

/** Look 3: every package in one card, with bars. */
@Composable
private fun CompactCard(rows: List<TtRow>) {
    PCard {
        CardTitle(R.drawable.ttlite_ic_usage, tr("Usage", "Kullanım Detayları"))
        rows.forEach { r ->
            Text(r.name, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            r.all.forEach { p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.title, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    Text(if (p.unl) TtRow.INF else p.left + (if (p.total.isEmpty()) "" else " / " + p.total), color = if (p.unl) T.text else T.sub, fontSize = 13.sp)
                }
                if (!p.unl && p.pct >= 0) PUsageBar(p.pct.coerceAtLeast(2) / 100f, if (p.pct >= 90) pkBad else if (p.pct >= 70) Color(0xFFFFB300) else accent, Modifier.fillMaxWidth(), 8.dp)
                if (p.date.isNotEmpty()) PkNote(p.date)
            }
        }
    }
}

/** A small drawing of the chosen layout. */
@Composable
internal fun LayoutPreview(kind: Int) {
    val t = T
    val shape = RoundedCornerShape(if (t.material || oem) 6.dp else 0.dp)
    @Composable fun Block(m: Modifier, a: Float) = Box(m.background(t.text.copy(alpha = a), shape))
    Column(Modifier.fillMaxWidth().background(t.text.copy(alpha = .06f), shape).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        when (kind) {
            0 -> {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { repeat(3) { Block(Modifier.weight(1f).height(10.dp), if (it == 0) .8f else .2f) } }
                Block(Modifier.fillMaxWidth().height(30.dp), .14f)
            }
            1 -> repeat(3) { Block(Modifier.fillMaxWidth().height(14.dp), .14f) }
            else -> repeat(3) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Block(Modifier.weight(1f).height(5.dp), .4f); Block(Modifier.weight(2f + it).height(5.dp), .18f) } }
        }
    }
}

// ---------------------------------------------------------------- the bill

private fun billHead(h: String) = when (h) {
    "TARIFF_FESS" -> tr("Tariff fee", "Tarife ücreti"); "TARIFF" -> tr("Tariff", "Tarife"); "ADDITIONAL_SERVICES" -> tr("Extra services", "Ek hizmetler")
    "DISCOUNTS" -> tr("Discounts", "İndirimler"); "TAX_FESS" -> tr("Taxes", "Vergiler"); "OTHER_FESS" -> tr("Other fees", "Diğer ücretler")
    "ROAMING_FEE" -> "Roaming"; "ABROAD_FESS" -> tr("Abroad", "Yurt dışı"); "SUM_FESS" -> tr("Total", "Toplam"); else -> h.replace('_', ' ')
}

/** One bill period: how it is written on its chip and what is asked for it. */
private class Period(val label: String, val ask: List<String?>)

/** The last twelve periods, from the month of the cut-off date back. */
private fun periods(cutOff: String): List<Period> {
    val now = Calendar.getInstance()
    val m0 = TtRow.MONTHS_TR.indexOfLast { it in cutOff }.let { if (it < 0) now.get(Calendar.MONTH) else it }
    val y0 = Regex("20\\d\\d").find(cutOff)?.value?.toInt() ?: now.get(Calendar.YEAR)
    fun ym(back: Int) = (y0 * 12 + m0 - back).let { it / 12 to it % 12 }
    fun code(back: Int) = ym(back).let { (y, m) -> "$y" + String.format(Locale.US, "%02d", m + 1) }
    return (0 until 12).map { i ->
        val (y, m) = ym(i)
        // the newest bill may still carry the month before
        Period(TtRow.month(m).take(3) + " " + y % 100, if (i == 0) listOf(code(0), code(1), null) else listOf(code(i)))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TtBill(m: TtModel, back: () -> Unit) {
    val d = m.usage ?: return
    val list = remember(d) { periods(d.str("cutOff")) }
    var sel by remember { mutableIntStateOf(0) }
    var bill by remember { mutableStateOf<List<Pair<String, List<Pair<String, String>>>>?>(null) }
    var msg by remember { mutableStateOf("") }
    LaunchedEffect(sel, list) {
        bill = null
        msg = ""
        try {
            val a = withContext(Dispatchers.IO) { m.api.invoice(list[sel].ask) }.optJSONArray("invoiceDetailList")
            val out = ArrayList<Pair<String, List<Pair<String, String>>>>()
            if (a != null) for (i in 0 until a.length()) {
                val g = a.optJSONObject(i) ?: continue
                val it = g.optJSONArray("items") ?: continue
                val lines = (0 until it.length()).mapNotNull { j -> it.optJSONObject(j) }.map { o -> o.str("itemDescription") to money(o.str("invoiceAmount")) }
                if (lines.isNotEmpty()) out.add(billHead(g.str("header")) to lines)
            }
            bill = out
            if (out.isEmpty()) msg = tr("No bill lines for this period", "Bu dönem için fatura kalemi yok")
        } catch (e: CancellationException) { throw e } catch (e: Exception) { bill = emptyList(); msg = e.message ?: tr("Error", "Hata") }
    }
    Column(Modifier.fillMaxSize()) {
        PkBar(tr("Bill", "Fatura"), back)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PCard {
                BillHead(d, false)
                m.autopay?.let { AutoPay(it) }
            }
            PCard {
                CardTitle(R.drawable.ttlite_ic_list, tr("Periods", "Dönemler"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { list.forEachIndexed { i, p -> PChip(i == sel, p.label) { sel = i } } }
            }
            PCard {
                CardTitle(R.drawable.ttlite_ic_doc, tr("Lines", "Kalemler"))
                if (bill == null) PProgress(null)
                if (msg.isNotEmpty()) PkNote(msg)
                bill.orEmpty().forEach { (h, lines) ->
                    Text(h, color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                    lines.forEach { (k, v) ->
                        Row {
                            Text(k, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(end = 10.dp))
                            Text(v, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoPay(ap: JSONObject) {
    val o = ap.optJSONArray("postpaidOrderList")?.optJSONObject(0)
    Row(verticalAlignment = Alignment.CenterVertically) {
        PkIcon(R.drawable.ttlite_ic_card, T.sub)
        Column(Modifier.padding(start = 10.dp)) {
            Text(tr("Standing payment order", "Otomatik ödeme talimatı"), color = T.sub, fontSize = 13.sp)
            Text(if (o != null) tr("Yes", "Var") else tr("No", "Yok"), color = T.text, fontSize = 16.sp)
            val more = listOf("cardNo", "channelName", "orderDate").mapNotNull { k -> o?.optJSONObject(k)?.str("content")?.ifEmpty { null } }
            if (more.isNotEmpty()) PkNote(more.joinToString(" • "))
        }
    }
}
