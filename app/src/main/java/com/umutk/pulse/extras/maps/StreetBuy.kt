package com.umutk.pulse.extras.maps

import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/** What the shop one stands in sells today, with its real prices, bought with the game's money; clothes are put on. */
internal object StreetBuy {
    private val PLAIN = StreetMarket.Item(0, "", "", 1f, 1f, 0)
    private val dim = Color(0x99FFFFFF); private val card = Color(0xFF1C1F24)
    /** A price as it is written on the label, in whole liras. */
    fun lira(p: String): Int = p.substringBefore(',').filter { it.isDigit() }.toIntOrNull() ?: 0

    /** [w] with this on: a colour of its own from the picture. */
    fun worn(w: SWear, sort: String, i: StreetMarket.Item): SWear? { val c = i.c and 0xFFFFFF; w.doll?.let { d -> clothed(d, sort, c)?.let { return w.copy(doll = it) } }; return when (sort) {
        "shirt" -> w.copy(cut = 1, top = c); "fold" -> w.copy(cut = 0, top = c); "suit" -> w.copy(cut = 3, top = c, low = c); "coat" -> w.copy(cut = 20, top = c); "dress" -> w.copy(cut = 10, legs = 1, top = c, low = c); "gown", "gown2" -> w.copy(cut = 16, top = c, low = c)
        "jean", "foldb" -> w.copy(low = c, legs = 0); "belt" -> null; "hat" -> w.copy(hat = 5); "collar" -> null; "scarf" -> w.copy(gem = 11); "glasses" -> w.copy(glass = 2); "handbag" -> w.copy(bag = 11); "purse" -> w.copy(bag = 12); "schoolbag", "pack" -> w.copy(bag = 7)
        "shoe", "sneak" -> w.copy(shoe = c, boots = 0); "heel" -> w.copy(shoe = c, boots = 0); "boot" -> w.copy(shoe = c, boots = 1); "watch" -> w.copy(gem = 3); "headset" -> w.copy(hat = 3); else -> null } }

    /** The same for a modelled body: the nearest of its own clothes, in this colour; null for what only the old bodies can carry (bags, a watch). */
    private fun clothed(d: SDoll, sort: String, c: Int): SDoll? { fun bit(n: String): Int { return 1 shl StreetDoll.ACC.indexOf(n) }; fun top(n: String): SCloth { return SCloth(StreetDoll.TOPS.indexOf(n) + 1, c) }; fun low(n: String): SCloth { return SCloth(StreetDoll.LOWS.indexOf(n) + 1, c) }; fun with(n: String, off: Int = 0): SDoll { return d.copy(acc = (d.acc or bit(n)) and off.inv()) }
        val bare = d.acc and bit("corset").inv()
        return when (sort) { "shirt" -> d.copy(top = top("u_shirt"), over = SCloth(), acc = bare); "fold" -> d.copy(top = top("u_tee"), over = SCloth(), acc = bare); "suit" -> d.copy(top = top("u_shirt").copy(c = 0xF1EFEA), over = SCloth(2, c), low = low("a_wide"), acc = bare); "coat" -> d.copy(over = SCloth(1, c))
            "dress" -> if (d.man) null else d.copy(top = top("u_bodice"), over = SCloth(), low = low("a_flare"), acc = bare); "gown", "gown2" -> if (d.man) null else d.copy(top = top("u_bodice"), over = SCloth(), low = low("a_gown"), acc = bare); "jean", "foldb" -> d.copy(low = low("a_jeans").copy(pat = if (sort == "jean") 6 else 0))
            "belt" -> with("belt"); "hat" -> with("beanie", bit("phone")); "glasses" -> with("glass"); "headset" -> with("phone"); "shoe", "heel" -> d.copy(shoe = SCloth(4, c)); "sneak" -> d.copy(shoe = SCloth(3, c)); "boot" -> d.copy(shoe = SCloth(if (d.man) 2 else 1, c)); else -> null } }

    @Composable fun BoxScope.Counter(g: StreetPlay, web: Boolean = false, close: () -> Unit) { val e = g.set.errands; val sheet = StreetMarket.sheet
        val all = remember(StreetMarket.stamp) { val s = StreetMarket.here; StreetMarket.stock.filterKeys { !it.startsWith("*") && (if (web) worn(SWear(), it, PLAIN) != null else s.isEmpty() || it in s) }.flatMap { (k, l) -> l.map { k to it } } }
        var got by remember { mutableStateOf(-1) }
        Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { close() })
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(10.dp).widthIn(max = 560.dp).fillMaxWidth().heightIn(max = 460.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xF20E1013)).clickable(enabled = false) {}.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text(if (web) tr("Online clothes", "İnternetten giyim") else g.place, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("₺%,d".format(e.money), color = Color(0xFF7BE08A), fontSize = 15.sp, fontWeight = FontWeight.Bold); Box(Modifier.padding(start = 10.dp).size(34.dp).clip(CircleShape).background(card).clickable(onClick = close), contentAlignment = Alignment.Center) { PIcon("close", Color.White, 16.dp) } }
            if (web && all.isEmpty()) Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator(color = Color.White) }
            LazyVerticalGrid(GridCells.Adaptive(104.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { items(all, key = { it.second.n }) { (sort, i) -> val p = lira(i.price); val can = e.money >= p
                Column(Modifier.clip(RoundedCornerShape(16.dp)).background(card).clickable(enabled = can) { if (e.take(i.name, p)) { got = i.n; e.sack.note(i.name, sort, i.c); if (!e.sack.worn(i.name)) e.sack.wear(g.set.wear, i.name)?.let { w -> g.set.wear = w; g.set.keep() } } }.padding(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box { Canvas(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(11.dp)).background(Color.White)) { val s = StreetMarket.CELL; val x = i.n % StreetMarket.COLS * s; val y = i.n / StreetMarket.COLS * StreetMarket.TALL
                        if (sheet != null && !sheet.isRecycled) drawIntoCanvas { it.nativeCanvas.drawBitmap(sheet, Rect(x, y, x + s, y + StreetMarket.PIC), android.graphics.RectF(size.width * .05f, size.height * .07f, size.width * .95f, size.height * .93f), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)) } }
                        if (got == i.n) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(24.dp).clip(CircleShape).background(Color(0xFF1F9D55)), contentAlignment = Alignment.Center) { PIcon("check", Color.White, 14.dp) } }
                    Text(i.name, color = if (can) Color.White else dim, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(i.price, color = if (can) Color(0xFF7BE08A) else Color(0xFFFF8A80), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) } } }
        }
    }
}
