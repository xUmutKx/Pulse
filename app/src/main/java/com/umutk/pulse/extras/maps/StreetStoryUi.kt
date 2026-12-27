package com.umutk.pulse.extras.maps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.delay

/** The story on the screen: what is said at the foot of the picture with the answers under it, what is to be done beside the little map, and its page in the telephone. */
internal object StreetStoryUi {
    private val dim = Color(0x99FFFFFF); private val card = Color(0xFF1C1F24); private val gold = Color(0xFFFFD27A); private val glass = Color(0x8C101216)
    private val inks = longArrayOf(0xFFFFB38A, 0xFF8AD0FF, 0xFFB9E58A, 0xFFE7A6FF, 0xFFFFD27A, 0xFF8AE5D0)
    private fun ink(who: String) = Color(inks[Math.floorMod(who.hashCode(), inks.size)])

    @Composable fun BoxScope.Scene(g: StreetPlay) { val s = g.set.story; val l = s.line ?: return; val all = l.text; var n by remember(l) { mutableIntStateOf(0) }
        LaunchedEffect(l) { while (n < all.length) { delay(16); n = minOf(all.length, n + 1) } }
        val full = n >= all.length
        Box(Modifier.matchParentSize().clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { if (!full) n = all.length else if (l.opts.isEmpty()) g.ask { if (s.line === l) s.next(g) } })
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9000000), Color(0xF2000000)))).navigationBarsPadding().padding(start = 22.dp, end = 22.dp, top = 54.dp, bottom = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 620.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (l.who.isNotEmpty()) Text(StreetStory.called(l.who), color = ink(l.who), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (all.isNotEmpty()) Text(all.take(n), color = Color.White, fontSize = 17.sp, lineHeight = 24.sp, fontStyle = if (l.who.isEmpty()) FontStyle.Italic else FontStyle.Normal)
                if (full && l.opts.isNotEmpty()) Column(Modifier.heightIn(max = 230.dp).verticalScroll(rememberScrollState()).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { l.opts.forEachIndexed { i, o ->
                    Text(tr(o.en, o.tr), color = Color.White, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x33FFFFFF)).clickable { g.ask { if (s.line === l) s.choose(g, i) } }.padding(horizontal = 16.dp, vertical = 12.dp)) } }
                else Box(Modifier.align(Alignment.End).size(22.dp), contentAlignment = Alignment.Center) { if (full) PIcon("down", dim, 16.dp) } } } }

    /** What is said in passing, low on the left beside the buttons: one goes on walking, and may answer or not. */
    @Composable fun BoxScope.Passing(g: StreetPlay) { val s = g.set.story; val l = s.chat; var last by remember { mutableStateOf(l) }; if (l != null) last = l
        AnimatedVisibility(l != null, Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 14.dp, end = 96.dp, bottom = 26.dp), enter = fadeIn(androidx.compose.animation.core.tween(180)), exit = fadeOut(androidx.compose.animation.core.tween(260))) { val q = last ?: return@AnimatedVisibility
            Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xB3101216)).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { if (q.who.isNotEmpty()) Text(StreetStory.called(q.who), color = ink(q.who), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(q.text, color = Color.White, fontSize = 14.5.sp, lineHeight = 20.sp, fontStyle = if (q.who.isEmpty()) FontStyle.Italic else FontStyle.Normal) }
                q.opts.forEachIndexed { i, o -> Text(tr(o.en, o.tr), color = Color.White, fontSize = 13.5.sp, modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xCC3A4350)).clickable { g.ask { if (s.chat === q) s.pick(g, i) } }.padding(horizontal = 14.dp, vertical = 11.dp)) } } } }

    /** What is to be done now, small, beside the map; the title of a chapter as it begins. */
    @Composable fun Aim(g: StreetPlay) { val s = g.set.story; if (!s.on || s.aim.isEmpty()) return
        Row(Modifier.widthIn(max = 210.dp).clip(RoundedCornerShape(14.dp)).background(glass).padding(horizontal = 11.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { PIcon("book", gold, 15.dp)
            Text(s.aim, color = Color.White, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false)); val t = if (s.part > 0) tr("${s.part}%", "%${s.part}") else if (s.far >= 0) far(s.far) else ""; if (t.isNotEmpty()) Text(t, color = gold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) } }
    private fun far(m: Int) = if (m < 1000) "$m m" else "%.1f km".format(m / 1000f)

    @Composable fun BoxScope.Title(g: StreetPlay) { val now = g.set.story.title; var last by remember { mutableStateOf(now) }; if (now.isNotEmpty()) last = now
        AnimatedVisibility(now.isNotEmpty(), Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 150.dp, start = 24.dp, end = 24.dp), enter = fadeIn(androidx.compose.animation.core.tween(700)), exit = fadeOut(androidx.compose.animation.core.tween(900))) { Text(last, color = Color.White, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x66000000)).padding(horizontal = 22.dp, vertical = 12.dp)) } }

    /** The telephone's page: the story that goes on, with its chapters, and those of other places. */
    @Composable fun Tales(g: StreetPlay, at: Pair<Double, Double>, go: (Double, Double) -> Unit, close: () -> Unit) { val s = g.set.story; val la = at.first; val lo = at.second; g.tick
        val fit = remember(la, lo) { StreetStory.TALES.firstOrNull { it.fits(la, lo) } }; var sure by remember { mutableStateOf("") }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            s.tale?.let { t -> val c = t.chapters.getOrNull(s.chapter)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFF8A3A5E), Color(0xFF33203E)))).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(tr(t.en, t.tr), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (c != null) Text("${s.chapter + 1} / ${t.chapters.size}  ·  " + tr(c.en, c.tr), color = Color(0xCCFFFFFF), fontSize = 12.5.sp)
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0x33FFFFFF))) { Box(Modifier.fillMaxWidth(((s.chapter + (if (c != null) s.beat / c.beats.size.toFloat() else 0f)) / t.chapters.size).coerceIn(0f, 1f)).height(5.dp).background(gold)) }
                    if (s.aim.isNotEmpty()) Text(s.aim, color = Color.White, fontSize = 13.5.sp, lineHeight = 18.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Knob(if (s.paused) "play" else "pause") { g.ask { s.pause() } }
                        val p = if (s.paused) null else s.place(); if (p != null) Knob("location") { close(); val x = ((p[1] - g.lon0) * g.kx).toFloat(); val y = ((p[0] - g.lat0) * g.ky).toFloat(); if (kotlin.math.hypot(x - g.x, y - g.y) < 60f) g.ask { g.place(x, y) } else go(p[0], p[1]) } } }
                val h = s.hearts(); if (h.isNotEmpty()) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(card).padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { for ((who, n) in h) Row(verticalAlignment = Alignment.CenterVertically) { Text(StreetStory.called(who.replaceFirstChar { it.uppercase() }), color = Color.White, fontSize = 12.5.sp, modifier = Modifier.weight(1f)); Box(Modifier.size(90.dp, 5.dp).clip(CircleShape).background(Color(0x26FFFFFF))) { Box(Modifier.size((90 * n / 8f).dp, 5.dp).background(ink(who))) } } } }
            for (t in StreetStory.TALES) if (t !== s.tale) { val here = t === fit || t.anywhere; val open = sure == t.id
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (open) Color(0xFF3A2A4A) else card).clickable { if (s.tale != null && !open) sure = t.id else { sure = ""; close(); g.ask { s.begin(t) }; if (!here) go(t.lat, t.lon) } }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) { PIcon("book", if (here) gold else dim, 20.dp)
                    Column(Modifier.weight(1f)) { Text(tr(t.en, t.tr), color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(where(t.id) + (if (s.reached(t) > 0) "  ·  " + tr("Chapter ${s.reached(t) + 1}", "${s.reached(t) + 1}. bölüm") else ""), color = dim, fontSize = 11.sp, maxLines = 1) }
                    PIcon(if (open) "play" else if (t.id in s.done) "check" else if (here) "play" else "location", if (t.id in s.done && !open) Color(0xFF7BE08A) else Color.White, 16.dp) } } } }
    private fun where(id: String) = when (id) { "istanbul" -> "İstanbul"; "anatolia" -> tr("Türkiye", "Türkiye"); "japan" -> tr("Japan", "Japonya"); "europe" -> tr("Europe", "Avrupa"); "america" -> tr("America", "Amerika"); else -> tr("Anywhere", "Her yer") }
    @Composable private fun Knob(icon: String, on: () -> Unit) = Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0x33FFFFFF)).clickable(onClick = on), contentAlignment = Alignment.Center) { PIcon(icon, Color.White, 19.dp) }
}
