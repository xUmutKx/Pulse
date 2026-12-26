package com.umutk.pulse.extras.maps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The furniture shop inside one's own house: what is touched is carried before one's feet, turned, dyed and put down. The rest of the screen stays free to walk and look round in. */
internal object StreetFurnishUi {
    private val dim = Color(0x99FFFFFF); private val card = Color(0xFF1C1F24); private val good = Color(0xFF7BE08A)
    @Volatile private var sheet: IntArray? = null; @Volatile private var side = 0
    /** The scans' own picture, a quarter as wide: enough for the small ones. */
    private fun sheet(g: StreetPlay): IntArray? = synchronized(this) { sheet ?: runCatching { val b = g.picture("scans.jpg") ?: return null; val s = android.graphics.Bitmap.createScaledBitmap(b, 512, 512, true); val o = IntArray(512 * 512); s.getPixels(o, 0, 512, 0, 0, 512, 512); if (s !== b) s.recycle(); b.recycle(); side = 512; o }.getOrNull()?.also { sheet = it } }

    @Composable private fun Shot(g: StreetPlay, f: SFurn, tint: Int, size: Int) { val b by produceState(StreetFurnish.shot(f.id, tint), f.id, tint) { if (value == null || StreetFurnish.shot(f.id, tint) == null) value = withContext(Dispatchers.Default) { runCatching { StreetFurnish.snap(f, tint, sheet(g), side) }.getOrNull() } else value = StreetFurnish.shot(f.id, tint) }
        Box(Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFD9DDE1)), contentAlignment = Alignment.Center) { b?.let { Image(it.asImageBitmap(), null, Modifier.size(size.dp)) } } }
    @Composable private fun Key(size: Int = 46, back: Color = card, on: () -> Unit, c: @Composable () -> Unit) = Box(Modifier.size(size.dp).clip(CircleShape).background(back).clickable(onClick = on), contentAlignment = Alignment.Center) { c() }

    /** A little piece of the stuff itself: bricks, boards, tiles, veins or plain paint. */
    @Composable private fun Swatch(c: Int, sort: Float, on: Boolean, pick: () -> Unit) = Box(Modifier.size(42.dp, 34.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF000000 or c.toLong())).border(if (on) 3.dp else 1.dp, if (on) Color.White else Color(0x33FFFFFF), RoundedCornerShape(9.dp)).clickable(onClick = pick)) {
        androidx.compose.foundation.Canvas(Modifier.size(42.dp, 34.dp)) { val w = size.width; val h = size.height; val ink = Color(0x3A000000); val t = 1.2.dp.toPx(); fun ln(x0: Float, y0: Float, x1: Float, y1: Float) = drawLine(ink, androidx.compose.ui.geometry.Offset(x0 * w, y0 * h), androidx.compose.ui.geometry.Offset(x1 * w, y1 * h), t)
            when (sort) { K.BRICK -> for (i in 0..3) { ln(0f, i * .25f, 1f, i * .25f); for (j in 0..2) { val a = j * .4f + (if (i % 2 == 0) .1f else .3f); ln(a, i * .25f, a, i * .25f + .25f) } }; K.BOARDS -> for (i in 1..3) { ln(0f, i * .25f, 1f, i * .25f); val a = (i * 37 % 10) / 10f; ln(a, i * .25f, a, i * .25f + .25f) }; K.TILES -> for (i in 1..2) { ln(i / 3f, 0f, i / 3f, 1f); ln(0f, i / 3f, 1f, i / 3f) }; K.WOOD -> for (i in 1..4) ln(i * .2f, 0f, i * .2f, 1f); K.PAPER -> for (i in 0..4) ln(i * .22f + .05f, 0f, i * .22f + .05f, 1f); K.MARBLE -> { ln(0f, .3f, .5f, .55f); ln(.5f, .55f, 1f, .4f); ln(.3f, 1f, .5f, .55f) }; K.CLOTH -> for (i in 0..5) ln(i * .18f, 0f, i * .18f + .02f, 1f) } } }

    @Composable fun BoxScope.Furnish(g: StreetPlay) { val e = g.set.errands; var room by remember { mutableIntStateOf(0) }; val p = g.carried; var tint by remember(p) { mutableIntStateOf(p?.tint ?: -1) }; var bare by remember { mutableStateOf(g.bare) }; var paint by remember { mutableStateOf(false) }
        androidx.activity.compose.BackHandler { if (paint && g.carried == null) paint = false else if (g.carried != null) g.ask { g.furnish(false); g.furnish(true) } else g.ask { g.furnish(false) } }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(8.dp).widthIn(max = 640.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xE60E1013)).clickable(enabled = false) {}.padding(vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (p != null) { Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) { Text(p.f.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(if (p.fresh) "₺%,d".format(p.f.price) else "+₺%,d".format(p.f.price / 2), color = if (!p.fresh || e.money >= p.f.price) good else Color(0xFFFF8A80), fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) { for (c in StreetFurnish.TINTS) { val v = if (c == -1) p.f.c else c; Box(Modifier.size(31.dp).clip(CircleShape).background(Color(0xFF000000 or v.toLong())).border(if (c == tint) 3.dp else 1.dp, if (c == tint) Color.White else Color(0x33FFFFFF), CircleShape).clickable { tint = c; g.ask { g.dye(c) } }) } }
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) { Key(40, on = { g.ask { g.size(-1) } }) { MapGlyph("sofa", Color.White, 14.dp) }; Key(40, on = { g.ask { g.size(1) } }) { MapGlyph("sofa", Color.White, 25.dp) }
                    Key(40, if (g.steady) card else Color(0xFF15171B), { g.ask { g.twin() } }) { PIcon("dupes", if (g.steady) Color.White else dim, 19.dp) } }
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) { Key(on = { g.ask { g.sell() } }) { PIcon("delete", if (p.fresh) Color.White else Color(0xFFFF8A80), 21.dp) }; Key(on = { g.ask { g.swing(1) } }) { PIcon("undo", Color.White, 21.dp) }
                    val can = g.steady && (!p.fresh || e.money >= p.f.price); Key(60, if (can) Color(0xFF1F9D55) else card, { g.ask { g.putDown() } }) { PIcon("check", if (can) Color.White else dim, 27.dp) }
                    Key(on = { g.ask { g.swing(-1) } }) { PIcon("redo", Color.White, 21.dp) }; Key(on = { g.ask { g.furnish(false); g.furnish(true) } }) { PIcon("close", Color.White, 20.dp) } }
            } else { Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text("₺%,d".format(e.money), color = good, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    // take one up again; the house empty or as it was; done
                    Key(40, on = { g.ask { g.lift() } }) { PIcon("move", Color.White, 19.dp) }; Key(40, if (paint) Color(0xFF1F7AE0) else card, { paint = !paint }) { PIcon("palette", Color.White, 19.dp) }; Key(40, if (bare) Color(0xFF1F7AE0) else card, { bare = !bare; g.ask { g.clearOut() } }) { MapGlyph("home", Color.White, 19.dp) }; Key(40, on = { g.ask { g.furnish(false) } }) { PIcon("close", Color.White, 18.dp) } }
                if (paint) { val look = remember(e.rooms.stamp) { g.looks.copyOf() }
                    // the walls, a wall of its own colour, the floor, the curtains
                    for (k in 0..3) { val l = when (k) { 0, 1 -> StreetFurnish.WALLS.map { it.first to it.second }; 2 -> StreetFurnish.FLOORS; else -> StreetFurnish.DRAPES.map { it to K.CLOTH } }
                        Text(when (k) { 0 -> tr("Walls", "Duvarlar"); 1 -> tr("Accent wall", "Renkli duvar"); 2 -> tr("Floor", "Zemin"); else -> tr("Curtains", "Perdeler") }, color = dim, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 14.dp))
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { l.forEachIndexed { i, (c, sort) -> val on = look[k] == i; Swatch(c, sort, on) { g.ask { g.paint(k, i) } } } } }
                } else {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) { StreetFurnish.ROOMS.forEachIndexed { i, n -> Column(Modifier.clickable { room = i }, horizontalAlignment = Alignment.CenterHorizontally) { Text(n, color = if (i == room) Color.White else dim, fontSize = 13.sp, fontWeight = if (i == room) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1); Box(Modifier.padding(top = 4.dp).size(18.dp, 2.5.dp).clip(CircleShape).background(if (i == room) Color.White else Color.Transparent)) } } }
                val l = remember(room) { StreetFurnish.all.filter { it.room == room } }
                key(room) { LazyRow(Modifier.fillMaxWidth().height(128.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp)) { items(l, key = { it.id }) { f -> val can = e.money >= f.price
                    Column(Modifier.width(104.dp).clip(RoundedCornerShape(16.dp)).background(card).clickable { g.ask { g.hold(f) } }.padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) { Shot(g, f, -1, 74); Text(f.name, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("₺%,d".format(f.price), color = if (can) good else Color(0xFFFF8A80), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1) } } } } } } }
    }
}
