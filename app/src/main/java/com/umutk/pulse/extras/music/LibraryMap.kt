package com.umutk.pulse.extras.music

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.music.stats.MusicStats
import com.umutk.pulse.extras.ui.TIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The library as a map (the idea of LatentJam's Map page, drawn our own way): every song is a dot, songs of one kind of music gather into a
 * region with its name, and the regions of a similar energy lie near each other. Four lenses colour the same map: Worlds (each region its own
 * colour), Plays (brighter = played more), Never played, and Skips. A region is picked with a tap; its songs play or shuffle from the bottom bar.
 */
object LibraryMap {
    /** The region a song belongs to: its first genre, cleaned ("Hip-Hop/Rap; Trap" -> "hip-hop"), or null when it has none. */
    fun regionOf(t: Track): String? {
        val g = t.genre?.trim().orEmpty()
        if (g.isEmpty() || g.all { it.isDigit() || it == '(' || it == ')' }) return null
        val first = g.split(';', '/', ',', '|').first().trim().lowercase()
        return first.takeIf { it.isNotEmpty() && it != "unknown" && it != "other" && it != "genre" }
    }

    class Region(val key: String, val name: String, val tracks: List<Track>, val cx: Float, val cy: Float, val spread: Float, val hue: Float)
    class Dot(val track: Track, val x: Float, val y: Float, val region: Int)
    class Model(val regions: List<Region>, val dots: List<Dot>, val total: Int, val byArtist: Boolean)

    private fun h(s: String): Int { var x = 0x811C9DC5.toInt(); for (c in s) { x = x xor c.code; x *= 16777619 }; return x }

    fun build(tracks: List<Track>): Model {
        val byGenre = tracks.groupBy { regionOf(it) }
        // a library with few genre tags: the artists make the regions instead (two songs or more), so the map is never empty
        val tagged = tracks.size - (byGenre[null]?.size ?: 0)
        val byArtist = tagged < tracks.size * .4f
        val groups: Map<String, List<Track>> = if (!byArtist) byGenre.filterKeys { it != null }.mapKeys { it.key!! }
            else tracks.filter { !it.artist.isNullOrBlank() }.groupBy { it.artist!!.lowercase().substringBefore(",").substringBefore(" feat").trim() }.filterValues { it.size >= 2 }
        // calm kinds on one side, loud on the other, the rest between: neighbours on the map sound alike
        fun side(k: String): Int = when (Recommendations.energyOf(k)) { false -> 0; null -> 1; true -> 2 }
        val ordered = groups.entries.sortedWith(compareBy<Map.Entry<String, List<Track>>>({ if (byArtist) 1 else side(it.key) }, { -it.value.size }))
        val regions = ArrayList<Region>(ordered.size)
        val golden = 2.39996323f
        ordered.forEachIndexed { i, (k, l) ->
            // a sunflower spiral: the first (largest) region in the middle, the others around it, each side of energy in its own arc
            val r = 0.11f * sqrt(i + .6f)
            val a = i * golden + (if (byArtist) 0f else side(k) * 2.1f)
            val name = (l.firstNotNullOfOrNull { t -> if (byArtist) t.artist else t.genre?.split(';', '/', ',', '|')?.first()?.trim() } ?: k)
            regions += Region(k, name.replaceFirstChar { it.uppercase() }, l, .5f + r * cos(a), .5f + r * sin(a), (.012f + .0065f * sqrt(l.size.toFloat())).coerceAtMost(.09f),
                ((h(k) ushr 1) % 360).toFloat())
        }
        val dots = ArrayList<Dot>()
        regions.forEachIndexed { ri, rg ->
            rg.tracks.forEach { t ->
                val hv = h(t.path)
                val u = ((hv ushr 8) and 0xFFFF) / 65535f; val v = (hv and 0xFF) / 255f
                val rr = rg.spread * sqrt(u); val aa = v * 6.2831855f + u * 3f
                dots += Dot(t, rg.cx + rr * cos(aa), rg.cy + rr * sin(aa), ri)
            }
        }
        return Model(regions, dots, tracks.size, byArtist)
    }
}

/**
 * The map page. [bg], [fg], [sub] and [accent] are the player's own colours, so it sits in every look of the player.
 * [pageBg] fills the page behind the map; a player whose lists sit on its blurred/blended cover passes a clear colour so the cover shows through
 * (the name tags keep [bg] behind them, so they stay readable).
 */
@Composable
fun LibraryMapPage(tracks: List<Track>, bg: Color, fg: Color, sub: Color, accent: Color, onPlay: (List<Track>, Boolean) -> Unit, onClose: (() -> Unit)? = null, pageBg: Color = bg) {
    val ctx = LocalContext.current
    var rev by remember { mutableIntStateOf(0) }
    val model by produceState<LibraryMap.Model?>(null, tracks, rev) { value = withContext(Dispatchers.Default) { LibraryMap.build(tracks) } }
    val plays by produceState(emptyMap<String, Int>(), rev) { value = withContext(Dispatchers.IO) { MusicStats.all(ctx).associate { it.path to it.plays } } }
    val skips by produceState(emptyMap<String, Int>(), rev) { value = withContext(Dispatchers.IO) { ListenLog.skips(ctx) } }
    var lens by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<Int?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val m = model
    val maxPlays = remember(plays) { (plays.values.maxOrNull() ?: 0).coerceAtLeast(1) }
    val headline = when {
        m == null -> ""
        lens == 0 -> tr("${m.dots.size} of ${m.total} tracks across ${m.regions.size} regions", "${m.total} şarkının ${m.dots.size} tanesi ${m.regions.size} bölgede")
        lens == 1 -> {
            val counts = m.dots.map { plays[it.track.path] ?: 0 }.sortedDescending(); val sum = counts.sum()
            if (sum == 0) tr("Nothing played yet", "Henüz bir şey çalınmadı")
            else { var acc = 0; var n = 0; while (acc * 2 < sum && n < counts.size) { acc += counts[n]; n++ }
                tr("Half of all plays come from $n tracks — ${n * 100 / counts.size.coerceAtLeast(1)}% of them", "Çalmaların yarısı $n şarkıdan — %${n * 100 / counts.size.coerceAtLeast(1)}") }
        }
        lens == 2 -> m.dots.count { (plays[it.track.path] ?: 0) == 0 }.let { tr("$it tracks never played", "$it şarkı hiç çalınmadı") }
        else -> m.dots.count { (skips[it.track.path] ?: 0) >= 2 }.let { tr("$it tracks often skipped", "$it şarkı sık atlanıyor") }
    }
    Column(Modifier.fillMaxSize().background(pageBg)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(headline, color = sub, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable { rev++; zoom = 1f; pan = Offset.Zero; picked = null }, contentAlignment = Alignment.Center) { TIcon("repeat", fg, 22.dp) }
            if (onClose != null) Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) { TIcon("close", fg, 22.dp) }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(tr("Worlds", "Dünyalar"), tr("Plays", "Çalmalar"), tr("Never played", "Hiç çalınmayan"), tr("Skips", "Atlananlar")).forEachIndexed { i, n ->
                val on = lens == i
                Text(n, color = if (on) bg else fg, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) fg else Color.Transparent).border(1.dp, if (on) fg else sub.copy(alpha = .5f), RoundedCornerShape(50))
                        .clickable { lens = i }.padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }
        val measurer = rememberTextMeasurer()
        val panel = fg.copy(alpha = .05f)
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp).clip(RoundedCornerShape(24.dp)).background(panel)) {
            if (m == null) return@Box
            Canvas(Modifier.fillMaxSize()
                .pointerInput(m) { detectTransformGestures { c, p, z, _ -> val nz = (zoom * z).coerceIn(.7f, 8f); pan = (pan + p) + (c - pan) * (1 - nz / zoom); zoom = nz } }
                .pointerInput(m, zoom, pan) {
                    detectTapGestures { t ->
                        val s = minOf(size.width, size.height) * .92f
                        val ox = (size.width - s) / 2f; val oy = (size.height - s) / 2f
                        fun scr(x: Float, y: Float) = Offset(ox + x * s, oy + y * s) * zoom + pan
                        picked = m.regions.indices.minByOrNull { (scr(m.regions[it].cx, m.regions[it].cy) - t).getDistance() }
                            ?.takeIf { (scr(m.regions[it].cx, m.regions[it].cy) - t).getDistance() < (m.regions[it].spread * s * zoom + 60f) }
                    }
                }) {
                val s = minOf(size.width, size.height) * .92f
                val ox = (size.width - s) / 2f; val oy = (size.height - s) / 2f
                fun scr(x: Float, y: Float) = Offset(ox + x * s, oy + y * s) * zoom + pan
                val r = (2.2.dp.toPx() * sqrt(zoom)).coerceAtMost(6.dp.toPx())
                m.dots.forEach { d ->
                    val p = scr(d.x, d.y)
                    if (p.x < -10 || p.y < -10 || p.x > size.width + 10 || p.y > size.height + 10) return@forEach
                    val pl = plays[d.track.path] ?: 0
                    val c = when (lens) {
                        0 -> Color.hsv(m.regions[d.region].hue, .45f, .95f)
                        1 -> androidx.compose.ui.graphics.lerp(fg.copy(alpha = .22f), fg, (pl.toFloat() / maxPlays).let { sqrt(it) })
                        2 -> if (pl == 0) accent else fg.copy(alpha = .16f)
                        else -> (skips[d.track.path] ?: 0).let { k -> if (k >= 2) Color(0xFFE5484D) else if (k == 1) Color(0xFFF5A524) else fg.copy(alpha = .16f) }
                    }
                    drawCircle(if (picked != null && picked != d.region) c.copy(alpha = c.alpha * .35f) else c, r, p)
                }
                // the names of the regions: the larger ones first, as many as fit on screen without covering each other; zooming in shows more
                val maxLabels = (16 * zoom).toInt().coerceIn(12, 80)
                val placed = ArrayList<Rect>()
                val gap = 4.dp.toPx()
                val bySize = m.regions.indices.sortedByDescending { m.regions[it].tracks.size }
                val order = (listOfNotNull(picked) + bySize).distinct()
                var shown = 0
                for ((rank, i) in order.withIndex()) {
                    if (shown >= maxLabels) break
                    val rg = m.regions[i]
                    val c = scr(rg.cx, rg.cy)
                    if (c.x < 0f || c.y < 0f || c.x > size.width || c.y > size.height) continue
                    val big = rank < 6 || i == picked
                    val lay = measurer.measure(rg.name, TextStyle(color = fg, fontSize = if (big) 15.sp else 12.sp,
                        fontWeight = if (i == picked) FontWeight.Bold else FontWeight.Medium), maxLines = 1)
                    val pad = (if (big) 8 else 6).dp.toPx()
                    val w = lay.size.width + pad * 2; val hh = lay.size.height + pad
                    // keep the tag inside the map: a region near the edge gets its tag pushed in, not cut off
                    val left = (c.x - w / 2f).coerceIn(0f, (size.width - w).coerceAtLeast(0f))
                    val top = (c.y - hh / 2f).coerceIn(0f, (size.height - hh).coerceAtLeast(0f))
                    val box = Rect(left, top, left + w, top + hh)
                    if (i != picked && placed.any { it.overlaps(box.inflate(gap)) }) continue
                    placed += box
                    shown++
                    drawRoundRect(bg.copy(alpha = if (big) .82f else .72f), box.topLeft, box.size, CornerRadius(pad * 1.4f))
                    if (i == picked) drawRoundRect(fg, box.topLeft, box.size, CornerRadius(pad * 1.4f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                    drawText(lay, topLeft = Offset(box.left + pad, box.top + pad / 2f))
                }
            }
        }
        // the legend of the lens
        if (lens != 0) Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(when (lens) { 3 -> tr("never skipped", "atlanmadı"); else -> tr("never played", "hiç çalınmadı") }, color = sub, fontSize = 13.sp)
            Spacer(Modifier.width(8.dp))
            (0..5).forEach { k ->
                val c = when (lens) { 1 -> androidx.compose.ui.graphics.lerp(fg.copy(alpha = .22f), fg, k / 5f); 2 -> if (k == 0) accent else fg.copy(alpha = .16f + k * .04f); else -> if (k < 2) fg.copy(alpha = .16f) else if (k < 4) Color(0xFFF5A524) else Color(0xFFE5484D) }
                Box(Modifier.padding(horizontal = 2.dp).size(18.dp, 12.dp).clip(RoundedCornerShape(3.dp)).background(c))
            }
            Spacer(Modifier.width(8.dp))
            Text(when (lens) { 3 -> tr("skipped often", "sık atlandı"); else -> tr("played often", "sık çalındı") }, color = sub, fontSize = 13.sp)
        }
        val rg = picked?.let { m?.regions?.getOrNull(it) }
        if (rg != null) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(rg.name, color = fg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${rg.tracks.size} " + tr("tracks", "şarkı"), color = sub, fontSize = 13.sp)
            }
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).clickable { onPlay(rg.tracks, true) }, contentAlignment = Alignment.Center) { TIcon("shuffle", fg, 24.dp) }
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).background(accent).clickable { onPlay(rg.tracks, false) }, contentAlignment = Alignment.Center) { TIcon("play", bg, 24.dp) }
        }
    }
}
