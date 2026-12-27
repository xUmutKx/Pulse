package com.umutk.pulse.extras.maps

import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon

/** The bag on the game's telephone: what was bought, by what it is good for. A tap eats or drinks it, puts it on or takes it off; the things for the hand are bought and taken out here as before. */
internal object StreetBagUi {
    private val dim = Color(0x99FFFFFF); private val card = Color(0xFF1C1F24); private val blue = Color(0xFF1F7AE0); private val green = Color(0xFF7BE08A)

    @Composable fun Bag(g: StreetPlay) { val e = g.set.errands; var tab by remember { mutableIntStateOf(0) }; val stamp = e.stamp
        // the same thing twice is one square with its number on it; a night in a hotel is no thing
        val all = remember(e.things, stamp, StreetMarket.stamp) { e.things.map { it.first }.filter { it != "Hotel room" && it != "Otel odası" }.groupingBy { it }.eachCount().map { Triple(it.key, it.value, e.sack.use(it.key)) } }
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("₺%,d".format(e.money), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 4.dp))
                listOf("work", "food", "shirt", "umbrella").forEachIndexed { i, n -> Box(Modifier.size(36.dp).clip(CircleShape).background(if (tab == i) Color.White else card).clickable { tab = i }, contentAlignment = Alignment.Center) { MapGlyph(n, if (tab == i) Color.Black else Color.White, 19.dp) } } }
            if (tab == 3) Tools(g) else { val l = all.filter { tab == 0 || tab == 1 && (it.third == StreetBag.Use.FOOD || it.third == StreetBag.Use.DRINK) || tab == 2 && it.third == StreetBag.Use.WEAR }
                if (l.isEmpty()) Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) { MapGlyph(listOf("work", "food", "shirt")[tab], Color(0x44FFFFFF), 44.dp) }
                else LazyVerticalGrid(GridCells.Adaptive(76.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { items(l, key = { it.first }) { (n, k, u) -> Thing(n, k, u, u == StreetBag.Use.WEAR && e.sack.worn(n)) { g.useThing(n) } } } } } }

    @Composable private fun Thing(name: String, many: Int, use: StreetBag.Use, on: Boolean, tap: () -> Unit) { val sheet = StreetMarket.sheet; val i = remember(name, StreetMarket.stamp) { StreetUse.item(name) }
        Column(Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) blue else card).clickable(enabled = use != StreetBag.Use.THING, onClick = tap).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.size(58.dp)) {
                if (i != null && sheet != null) Canvas(Modifier.size(58.dp).clip(RoundedCornerShape(11.dp)).background(Color.White)) { val s = StreetMarket.CELL; val x = i.n % StreetMarket.COLS * s; val y = i.n / StreetMarket.COLS * StreetMarket.TALL
                    if (!sheet.isRecycled) drawIntoCanvas { it.nativeCanvas.drawBitmap(sheet, Rect(x, y, x + s, y + StreetMarket.PIC), android.graphics.RectF(size.width * .06f, size.height * .06f, size.width * .94f, size.height * .94f), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)) } }
                else Box(Modifier.size(58.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF2A2E35)), contentAlignment = Alignment.Center) { MapGlyph(when (use) { StreetBag.Use.FOOD -> "food"; StreetBag.Use.DRINK -> "cafe"; StreetBag.Use.WEAR -> "shirt"; else -> "work" }, Color.White, 27.dp) }
                if (on) Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(19.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { PIcon("check", blue, 12.dp) }
                else if (many > 1) Text("$many", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).clip(CircleShape).background(Color(0xCC000000)).padding(horizontal = 6.dp, vertical = 1.dp)) }
            Text(name, color = Color.White, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 2, minLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis) } }

    /** The things for the hand: what one has is taken out or put away, the others are bought. */
    @Composable private fun Tools(g: StreetPlay) { val e = g.set.errands
        LazyVerticalGrid(GridCells.Adaptive(76.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { items(StreetTools.all, key = { it.id }) { t -> val has = t.id in e.bag; val on = e.held == t.id; val can = has || e.money >= t.price
            Column(Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) blue else card).border(1.dp, if (has && !on) Color(0x40FFFFFF) else Color.Transparent, RoundedCornerShape(16.dp)).clickable(enabled = can) { g.ask { e.buy(t) } }.padding(8.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                MapGlyph(t.glyph, if (can) Color.White else dim, 30.dp); Text(t.name, color = if (can) Color.White else dim, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (has) PIcon("check", if (on) Color.White else dim, 13.dp) else Text("₺${t.price}", color = if (can) green else Color(0xFFFF8A80), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold) } } } }
}
