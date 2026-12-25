package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlin.math.hypot

/** The telephone in the player's hand: the stops round about with their buses, and a search that takes one to any place on earth. */
internal object StreetPhone {
    private val dim = Color(0x99FFFFFF); private val card = Color(0xFF1C1F24)

    @Composable
    fun BoxScope.Phone(g: StreetPlay, at: Pair<Double, Double>, go: (Double, Double) -> Unit, close: () -> Unit) {
        var page by remember { mutableIntStateOf(0) }; var q by remember { mutableStateOf("") }; var found by remember { mutableStateOf<List<Place>?>(null) }; var busy by remember { mutableStateOf(false) }
        LaunchedEffect(q) { if (q.trim().length < 2) { found = null; busy = false; return@LaunchedEffect }; busy = true; delay(450); found = runCatching { MapProviders.search(q.trim(), at.first + g.y / g.ky, at.second + g.x / g.kx) }.getOrDefault(emptyList()); busy = false }
        Box(Modifier.fillMaxSize().clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClick = close))
        Column(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().imePadding().statusBarsPadding().padding(end = 14.dp, bottom = 14.dp).width(286.dp).heightIn(max = 520.dp).height(520.dp).clip(RoundedCornerShape(38.dp)).background(Color(0xFF05060A)).border(2.dp, Color(0xFF3A3E45), RoundedCornerShape(38.dp)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false) } }.padding(5.dp).clip(RoundedCornerShape(33.dp)).background(Brush.verticalGradient(listOf(Color(0xFF16233A), Color(0xFF0B0D12))))) {
            // the bar of the hour and the camera
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { val h = if (g.set.hour >= 0) g.set.hour else g.hourNow
                Text("%02d:%02d".format(h.toInt() % 24, (h % 1 * 60).toInt()), color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)); Box(Modifier.size(10.dp).clip(CircleShape).background(Color.Black)); Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { PIcon("wifi", Color.White, 14.dp) } }
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
                if (page == 0) Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val w = g.world; val near = remember(w, page) { w?.stops?.distinctBy { it.name.ifBlank { "${it.x}" } + (it.x / 40).toInt() }?.sortedBy { hypot(it.x - g.x, it.y - g.y) }?.take(14) ?: emptyList() }
                    if (near.isEmpty()) Box(Modifier.fillMaxWidth().padding(top = 120.dp), contentAlignment = Alignment.Center) { MapGlyph("bus", dim, 40.dp) }
                    for (s in near) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(card).clickable { g.stop = s; close() }.padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF0FB5B8)), contentAlignment = Alignment.Center) { MapGlyph("bus", Color.White, 19.dp) }
                        Column(Modifier.weight(1f)) { Text(s.name.ifBlank { tr("Bus stop", "Otobüs durağı") }, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${hypot(s.x - g.x, s.y - g.y).toInt()} m", color = dim, fontSize = 11.sp) }
                        Box(Modifier.size(38.dp).clip(CircleShape).clickable { close(); g.ask { if (!g.indoors && !g.driving && !g.riding) { g.x = s.x + s.nx * 1.4f; g.y = s.y + s.ny * 1.4f } } }, contentAlignment = Alignment.Center) { MapGlyph("walk", Color(0xFF7CC4FF), 20.dp) } }
                } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth().clip(CircleShape).background(card).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) { PIcon("search", dim, 17.dp)
                        BasicTextField(q, { q = it }, Modifier.weight(1f), singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Color.White), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), decorationBox = { f -> Box { if (q.isEmpty()) Text(tr("Search a place", "Yer ara"), color = dim, fontSize = 14.sp); f() } })
                        if (busy) CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp) else if (q.isNotEmpty()) Box(Modifier.size(18.dp).clickable { q = "" }, contentAlignment = Alignment.Center) { PIcon("close", dim, 15.dp) } }
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val l = found?.map { Triple(it.name, it.detail, it.lat to it.lon) } ?: if (q.isBlank()) FAMED else emptyList()
                        for ((name, about, p) in l) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(card).clickable { close(); go(p.first, p.second) }.padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { PIcon("location", Color(0xFFFF6B5E), 19.dp)
                            Column(Modifier.weight(1f)) { Text(name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis); if (about.isNotBlank()) Text(about, color = dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
                        if (found?.isEmpty() == true && !busy) Text(tr("Nothing found", "Bulunamadı"), color = dim, fontSize = 13.sp, modifier = Modifier.padding(12.dp)) } }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) { for (i in 0..1) Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(if (page == i) (if (i == 0) Color(0xFF0FB5B8) else Color(0xFF2F7BEA)) else card).clickable { page = i }, contentAlignment = Alignment.Center) { if (i == 0) MapGlyph("bus", Color.White, 26.dp) else PIcon("search", Color.White, 23.dp) } }
        }
    }

    /** Where one may like to go when nothing is typed yet. */
    private val FAMED = listOf(Triple("Galata Kulesi", "İstanbul", 41.02505 to 28.97405), Triple("Sultanahmet", "İstanbul", 41.0062 to 28.9760), Triple("Dolmabahçe Sarayı", "İstanbul", 41.0394 to 28.9990), Triple("Haydarpaşa", "İstanbul", 40.9972 to 29.0190), Triple("Tour Eiffel", "Paris", 48.8566 to 2.2968), Triple("Times Square", "New York", 40.7580 to -73.9855), Triple("Piazza Navona", "Roma", 41.8990 to 12.4731), Triple("Shibuya", "Tokyo", 35.6595 to 139.7005), Triple("Tower Bridge", "London", 51.5067 to -.0754), Triple("Dam", "Amsterdam", 52.3731 to 4.8926))
}
