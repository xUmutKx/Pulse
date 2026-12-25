package com.umutk.pulse.extras.maps

import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

/** What lies in the cupboard that stands open, and below it what one carries; a touch moves a thing from one to the other. */
internal object StreetUseUi {
    private val card = Color(0xFF1C1F24); private val dim = Color(0x99FFFFFF)
    @Composable private fun Thing(name: String, can: Boolean, on: () -> Unit) { val sheet = StreetMarket.sheet; val i = remember(name, StreetMarket.stamp) { StreetUse.item(name) }
        Column(Modifier.width(78.dp).clip(RoundedCornerShape(15.dp)).background(card).clickable(enabled = can, onClick = on).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (i != null && sheet != null) Canvas(Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)) { val s = StreetMarket.CELL; val x = i.n % StreetMarket.COLS * s; val y = i.n / StreetMarket.COLS * StreetMarket.TALL
                if (!sheet.isRecycled) drawIntoCanvas { it.nativeCanvas.drawBitmap(sheet, Rect(x, y, x + s, y + StreetMarket.PIC), android.graphics.RectF(size.width * .06f, size.height * .06f, size.width * .94f, size.height * .94f), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)) } }
            else Box(Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF2A2E35)), contentAlignment = Alignment.Center) { MapGlyph("work", if (can) Color.White else dim, 25.dp) }
            Text(name, color = if (can) Color.White else dim, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } }

    @Composable fun BoxScope.Inside(g: StreetPlay, p: SPiece) { val e = g.set.errands; val stamp = e.rooms.stamp; val inside = remember(p, stamp) { p.goods }; val room = remember(p) { StreetUse.room(p.f) }
        // a night in a hotel is no thing to put away
        val bag = remember(e.things) { e.things.map { it.first }.filter { it != "Hotel room" && it != "Otel odası" } }
        androidx.activity.compose.BackHandler { g.ask { g.shut() } }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(8.dp).widthIn(max = 640.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xE60E1013)).clickable(enabled = false) {}.padding(vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) { PIcon("extract", Color.White, 20.dp); Text(p.f.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); Text("${inside.size}/$room", color = dim, fontSize = 13.sp)
                Box(Modifier.size(38.dp).clip(CircleShape).background(card).clickable { g.ask { g.shut() } }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 17.dp) } }
            LazyRow(Modifier.fillMaxWidth().height(82.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(horizontal = 12.dp)) { itemsIndexed(inside) { i, n -> Thing(n, true) { g.ask { g.fetch(i) } } } }
            Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(Color(0x26FFFFFF)))
            LazyRow(Modifier.fillMaxWidth().height(82.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(horizontal = 12.dp)) { itemsIndexed(bag) { _, n -> Thing(n, inside.size < room) { g.ask { g.stow(n) } } } } }
    }
}
