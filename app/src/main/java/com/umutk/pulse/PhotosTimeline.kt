package com.umutk.pulse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * The gallery's time zoom, as on the iPhone: Years (one card a year), Months (one card a month), Days (one card a day with its
 * best few pictures), then All (the grid). A pinch out goes one step finer, a pinch in one step coarser; a tap on a card opens
 * the next finer step at that year, month or day.
 */
internal object PhotoSpan { const val YEARS = 0; const val MONTHS = 1; const val DAYS = 2; const val ALL = 3 }

private fun keyOf(t: Long, span: Int): Long {
    val c = Calendar.getInstance().apply { timeInMillis = t }
    return when (span) {
        PhotoSpan.YEARS -> c.get(Calendar.YEAR).toLong()
        PhotoSpan.MONTHS -> c.get(Calendar.YEAR) * 100L + c.get(Calendar.MONTH)
        else -> c.get(Calendar.YEAR) * 10000L + c.get(Calendar.MONTH) * 100L + c.get(Calendar.DAY_OF_MONTH)
    }
}

/** A pinch on the timeline: out (spread) one step finer, in one step coarser. */
internal fun Modifier.spanPinch(span: Int, onSpan: (Int) -> Unit): Modifier = pointerInput(span) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var acc = 1f
        do {
            val ev = awaitPointerEvent(PointerEventPass.Initial)
            if (ev.changes.count { it.pressed } >= 2) {
                acc *= ev.calculateZoom()
                ev.changes.forEach { it.consume() }
                if (acc > 1.35f && span < PhotoSpan.ALL) { onSpan(span + 1); acc = 1f; break }
                if (acc < .74f && span > PhotoSpan.YEARS) { onSpan(span - 1); acc = 1f; break }
            }
        } while (ev.changes.any { it.pressed })
    }
}

/** Years, months or days as cards; [onPick] gets the span to open and the first picture of the card (to scroll to). */
@Composable
internal fun PhotoTimeline(items: List<Ph>, span: Int, loc: Locale, scrollTo: Long?, onSpan: (Int) -> Unit, onPick: (Int, Ph) -> Unit) {
    val groups = remember(items, span) { items.groupBy { keyOf(it.date, span) }.entries.toList() }
    val fmt = remember(loc, span) {
        when (span) { PhotoSpan.YEARS -> SimpleDateFormat("yyyy", loc); PhotoSpan.MONTHS -> SimpleDateFormat("MMMM yyyy", loc); else -> SimpleDateFormat("EEEE, d MMMM yyyy", loc) }
    }
    val st = rememberLazyListState()
    // opened from a coarser card: the list starts at the first card inside it
    LaunchedEffect(groups, scrollTo) {
        val t = scrollTo ?: return@LaunchedEffect
        val i = groups.indexOfFirst { g -> g.value.any { it.date <= t } && g.value.any { it.date >= t } }.takeIf { it >= 0 }
            ?: groups.indexOfFirst { g -> keyOf(g.value[0].date, PhotoSpan.YEARS) == keyOf(t, PhotoSpan.YEARS) }
        if (i >= 0) st.scrollToItem(i)
    }
    LazyColumn(Modifier.fillMaxSize().spanPinch(span, onSpan), state = st, contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 170.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        itemsIndexed(groups, key = { _, g -> g.key }) { _, g ->
            val list = g.value
            // the card's picture: a picture (not a video) from the middle of the group, so a year is not always its 1st of January
            val hero = list.filter { !it.video }.let { p -> p.getOrNull(p.size / 2) } ?: list[0]
            val title = fmt.format(Date(hero.date)).replaceFirstChar { it.titlecase(loc) }
            val shape = RoundedCornerShape(if (T.material) 22.dp else T.radius.coerceAtLeast(4.dp))
            Box(Modifier.fillMaxWidth().aspectRatio(if (span == PhotoSpan.YEARS) 1.1f else if (span == PhotoSpan.MONTHS) 1.35f else 1.6f).clip(shape)
                .border(1.dp, T.line, shape).clickable { onPick(span + 1, list.first()) }) {
                if (span == PhotoSpan.DAYS && list.size >= 3) {
                    // a day: its picture large and two more beside it
                    val more = list.filter { it !== hero }.take(2)
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        ImgThumb(hero.src, Modifier.weight(2f).fillMaxSize(), 520)
                        Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            more.forEach { ImgThumb(it.src, Modifier.weight(1f).fillMaxWidth(), 260) }
                        }
                    }
                } else ImgThumb(hero.src, Modifier.fillMaxSize(), 720)
                Box(Modifier.fillMaxWidth().height(90.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .55f), Color.Transparent))))
                Column(Modifier.padding(16.dp)) {
                    Text(title, color = Color.White, fontSize = if (span == PhotoSpan.YEARS) 30.sp else 22.sp, fontWeight = FontWeight.Bold)
                    if (span != PhotoSpan.YEARS) Text(tr("${list.size} items", "${list.size} öğe"), color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                }
            }
        }
    }
}

/** The Years · Months · Days · All switch over the gallery. */
@Composable
internal fun PhotoSpanBar(span: Int, onSpan: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(if (T.material) 20.dp else T.radius.coerceAtLeast(4.dp))
    Row(modifier.heightIn(min = 40.dp).clip(shape).background(T.panel).border(1.dp, T.line, shape).padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(tr("Years", "Yıllar"), tr("Months", "Aylar"), tr("Days", "Günler"), tr("All", "Tümü")).forEachIndexed { i, n ->
            val on = i == span
            Box(Modifier.clip(shape).background(if (on) Look.accent.copy(alpha = .25f) else Color.Transparent).clickable { onSpan(i) }.padding(horizontal = 12.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                Text(n, color = if (on) T.text else T.sub, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}
