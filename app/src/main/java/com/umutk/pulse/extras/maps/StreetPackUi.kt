package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.extras.store.ExtraModule
import com.umutk.pulse.extras.store.HdWalls
import com.umutk.pulse.extras.store.ModuleState
import com.umutk.pulse.extras.store.PackAssets
import com.umutk.pulse.extras.store.StoreCatalog
import com.umutk.pulse.extras.store.StoreInstaller
import com.umutk.pulse.extras.store.formatMb
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.hypot

/** The real places one can fetch for the street: which there are, which are on the phone, and their way into [StreetPack]. */
internal object StreetPacks {
    /** A place on offer: where one is put down when one goes there, how far round it the street itself speaks of it, and what is there to see. */
    class Offer(val pack: String, val id: String, val name: SWord, val about: SWord, val lat: Double, val lon: Double, val spot: DoubleArray, val reach: Float, val holds: List<SWord>)
    val offers = listOf(
        Offer("street-nku", "nku", SWord("Namık Kemal University", "Namık Kemal Üniversitesi"), SWord("Hospital, medical faculty, campus and Değirmenaltı", "Hastane, Tıp Fakültesi, kampüs ve Değirmenaltı"), 40.9912, 27.5832, doubleArrayOf(40.99560, 27.58740), 2500f,
            listOf(SWord("Hospital", "Hastane"), SWord("Medical faculty", "Tıp Fakültesi"), SWord("Social centre", "Sosyal merkez"), SWord("Library", "Kütüphane"), SWord("Değirmenaltı", "Değirmenaltı"))))

    /** Read from the phone and handed to the street. True when something in it changed. */
    fun load(c: Context): Boolean { var changed = false
        for (o in offers) { val f = PackAssets.file(c, o.pack, "place.json"); val there = StreetPack.all.any { it.id == o.id }
            if (f == null) { if (there) { StreetPack.drop(o.id); changed = true }; continue }
            val mark = "${f.lastModified()}/${f.length()}"; if (there && marks[o.id] == mark) continue
            runCatching { StreetPack.put(StreetPack.read(f.readText())) }.onSuccess { marks[o.id] = mark; changed = true } }
        return changed }
    private val marks = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun module(c: Context, o: Offer): ExtraModule? { val own = HdWalls.fallback(o.pack); val listed = StoreCatalog.load(c).firstOrNull { it.id == o.pack }; return if (own == null) listed else if (listed != null && com.umutk.pulse.extras.store.compareVersions(listed.surum, own.surum) > 0) listed else own }
    fun far(o: Offer, lat: Double, lon: Double) = hypot((o.lon - lon) * 111320.0 * cos(Math.toRadians(lat)), (o.lat - lat) * 110540.0)
}

/** The places of the street as a small shop on the telephone, the offer when one stands near one of them, and the talk with somebody who lives there. */
internal object StreetPackUi {
    private val dim = Color(0x99FFFFFF); private val card = Color(0xFF1C1F24); private val glass = Color(0xE6101214); private val lime = Color(0xFFB9C43A)

    /** The front of the faculty in a few strokes: pale panels, green blinds in no order, dark glass between. */
    @Composable private fun Front(m: Modifier) = Canvas(m) { val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF7FB4E6), Color(0xFFDCEBF4)))); val foot = h * .86f; drawRect(Color(0xFF5E7F48), Offset(0f, foot), Size(w, h - foot))
        fun house(x: Float, wide: Float, top: Float, n: Int, seed: Int) { drawRect(Color(0xFFE6E3DA), Offset(x, top), Size(wide, foot - top)); drawRect(Color(0xFFB9B5AA), Offset(x, top), Size(wide, h * .018f)); val cw = wide / n; val rows = 3; val ch = (foot - top) / rows
            for (r in 0 until rows) for (i in 0 until n) { val k = (i * 7 + r * 5 + seed) % 6; if (k == 0) continue; val gx = x + i * cw + cw * (if (k % 2 == 0) .16f else .3f); drawRect(if (k == 2 || k == 5) Color(0xFF9FAA22) else Color(0xFF3C4C56), Offset(gx, top + r * ch + ch * .24f), Size(cw * .46f, ch * .6f)) }
            for (r in 1 until rows) drawRect(Color(0xFFCBC7BC), Offset(x, top + r * ch), Size(wide, h * .012f)) }
        house(w * .02f, w * .44f, h * .2f, 9, 1); house(w * .58f, w * .4f, h * .3f, 8, 4)
        drawRect(Color(0xFF24454C), Offset(w * .46f, h * .26f), Size(w * .12f, foot - h * .26f)); for (i in 1..3) drawRect(Color(0x55FFFFFF), Offset(w * (.46f + i * .03f), h * .26f), Size(w * .003f, foot - h * .26f)); drawRect(Color(0xFFF4F2EC), Offset(w * .44f, h * .62f), Size(w * .16f, h * .035f)); drawRect(Color(0xFFC03A34), Offset(w * .465f, h * .56f), Size(w * .11f, h * .045f))
        for (q in listOf(.1f to .13f, .9f to .16f)) { drawRect(Color(0xFF6B4A32), Offset(w * q.first - w * .006f, h * .66f), Size(w * .012f, h * .22f)); drawCircle(Color(0xFF7A2E3E), h * q.second, Offset(w * q.first, h * .6f)); drawCircle(Color(0xFF94404F), h * q.second * .6f, Offset(w * q.first - w * .012f, h * .56f)) } }

    private fun size(n: Long) = if (n < 1_000_000L) "${(n + 999) / 1000} KB" else formatMb(n)
    @Composable private fun Pill(text: String, fill: Color, ink: Color, m: Modifier = Modifier, on: () -> Unit) = Box(m.heightIn(min = 40.dp).clip(RoundedCornerShape(13.dp)).background(fill).clickable(onClick = on).padding(horizontal = 13.dp), contentAlignment = Alignment.Center) { Text(text, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }

    /** The page of the telephone. */
    @Composable fun Shop(go: (Double, Double) -> Unit) { val ctx = LocalContext.current; val rev by StoreInstaller.rev.collectAsState(); val done by StoreInstaller.progress.collectAsState(); val wrong by StoreInstaller.errors.collectAsState()
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Places", "Yerler"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, top = 2.dp))
            for (o in StreetPacks.offers) { val m = remember(o, rev) { StreetPacks.module(ctx, o) } ?: continue; val st = remember(m, rev, done) { StoreInstaller.state(ctx, m) }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(card)) {
                    Front(Modifier.fillMaxWidth().height(96.dp))
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(o.name.text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(o.holds.joinToString("  ·  ") { it.text }, color = dim, fontSize = 12.sp, lineHeight = 16.sp)
                        if (st == ModuleState.DOWNLOADING) { val p = done[m.id] ?: 0f; Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color(0x26FFFFFF))) { Box(Modifier.fillMaxWidth(p.coerceIn(.02f, 1f)).fillMaxHeight().background(lime)) } }
                        else if (st == ModuleState.FAILED) Text(wrong[m.id] ?: tr("Could not download", "İndirilemedi"), color = Color(0xFFFF8A80), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val here = PackAssets.file(ctx, o.pack, "place.json") != null
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (here) { Pill(tr("Go", "Git"), Color.White, Color(0xFF15181B), Modifier.weight(1f)) { go(o.spot[0], o.spot[1]) }
                                if (st == ModuleState.UPDATE) Pill(tr("Update", "Güncelle"), lime, Color(0xFF15181B)) { StoreInstaller.download(ctx, m) }
                                Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color(0x1FFFFFFF)).clickable { StoreInstaller.remove(ctx, m) }, contentAlignment = Alignment.Center) { PIcon("delete", Color.White, 19.dp) } }
                            else if (st == ModuleState.DOWNLOADING) Pill(tr("Cancel", "İptal"), Color(0x1FFFFFFF), Color.White, Modifier.weight(1f)) { StoreInstaller.cancel(m.id) }
                            else Pill((if (st == ModuleState.FAILED) tr("Try again", "Tekrar dene") else tr("Download", "İndir")) + "  " + size(m.boyut), lime, Color(0xFF15181B), Modifier.weight(1f)) { StoreInstaller.download(ctx, m) } } } } } } }

    /** Near a place that is not on the phone yet it is offered once; put away it stays in the telephone. */
    @Composable fun BoxScope.Near(lat: Double, lon: Double, set: android.content.SharedPreferences) { val ctx = LocalContext.current; val rev by StoreInstaller.rev.collectAsState(); val done by StoreInstaller.progress.collectAsState(); var away by remember { mutableStateOf(false) }
        val o = remember(lat, lon, rev) { StreetPacks.offers.firstOrNull { StreetPacks.far(it, lat, lon) < it.reach && PackAssets.file(ctx, it.pack, "place.json") == null && !set.getBoolean("no-${it.pack}", false) } } ?: return; if (away) return
        val m = remember(o) { StreetPacks.module(ctx, o) } ?: return; val p = done[m.id]
        Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 60.dp, start = 122.dp, end = 74.dp).widthIn(max = 380.dp).clip(RoundedCornerShape(18.dp)).background(glass).padding(start = 13.dp, end = 5.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f, false)) { Text(o.name.text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(if (p != null) "${(p * 100).toInt()}%" else size(m.boyut), color = dim, fontSize = 11.sp, maxLines = 1) }
            if (p == null) Box(Modifier.size(40.dp).clip(CircleShape).background(lime).clickable { StoreInstaller.download(ctx, m) }, contentAlignment = Alignment.Center) { PIcon("download", Color(0xFF15181B), 20.dp) }
            Box(Modifier.size(36.dp).clip(CircleShape).clickable { away = true; set.edit().putBoolean("no-${o.pack}", true).apply() }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 16.dp) } } }

    /** The talk: what they say, and under it what one can say to it. */
    @Composable fun BoxScope.Talk(g: StreetPlay, t: STalk) { var n by remember { mutableIntStateOf(0) }; var back by remember { mutableStateOf<String?>(null) }; val s = t.says.getOrNull(n)
        if (s == null) { LaunchedEffect(Unit) { g.talk = null }; return }
        // whoever walks off has ended it
        val from = remember { floatArrayOf(g.x, g.y) }; LaunchedEffect(Unit) { while (true) { delay(300); if (hypot(g.x - from[0], g.y - from[1]) > 3.4f || g.driving || g.riding) g.talk = null } }
        fun on() { back = null; if (n + 1 < t.says.size) n++ else g.talk = null }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 14.dp).padding(bottom = 20.dp).widthIn(max = 460.dp).fillMaxWidth().heightIn(max = 340.dp).clip(RoundedCornerShape(24.dp)).background(glass).border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(24.dp)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false) } }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0x1FFFFFFF)), contentAlignment = Alignment.Center) { PIcon("person", Color.White, 18.dp) }
                Text(t.who.text, color = lime, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); Box(Modifier.size(34.dp).clip(CircleShape).clickable { g.talk = null }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 17.dp) } }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(back ?: s.ask.text, color = Color.White, fontSize = 15.sp, lineHeight = 21.sp)
                @Composable fun say(words: String, f: () -> Unit) = Text(words, color = Color.White, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x1AFFFFFF)).clickable(onClick = f).padding(horizontal = 13.dp, vertical = 11.dp))
                if (back != null || s.answers.isEmpty()) say(if (n + 1 < t.says.size) tr("Go on", "Devam") else tr("Goodbye", "Görüşürüz")) { on() }
                else for ((mine, theirs) in s.answers) say(mine.text) { if (theirs.text.isEmpty()) on() else back = theirs.text } } } }
}
