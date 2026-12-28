package com.umutk.pulse.extras.maps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.PButton
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.Style
import org.maplibre.android.snapshotter.MapSnapshotter
import kotlin.math.max
import kotlin.math.min

/** How the picture of a route looks: the map above, the colours of the part below it, and what is written there. */
internal data class ShareLook(val map: String = "seen", val tall: Int = 760, val paper: Int = 0xFF14213D.toInt(), val accent: Int = 0xFFFFB703.toInt(), val time: Boolean = true, val clock: Boolean = true, val far: Boolean = true,
                              val places: Boolean = true, val way: Boolean = true, val mark: Boolean = true, val title: String = "", val credit: String = "") {
    fun keep(c: Context) = sp(c).edit().putString("share_look", listOf(map, tall, paper, accent, time, clock, far, places, way, mark).joinToString("|")).apply()
    companion object {
        private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
        fun of(c: Context): ShareLook = runCatching { val l = sp(c).getString("share_look", null)!!.split('|'); ShareLook(l[0], l[1].toInt(), l[2].toInt(), l[3].toInt(), l[4].toBoolean(), l[5].toBoolean(), l[6].toBoolean(), l[7].toBoolean(), l[8].toBoolean(), l[9].toBoolean()) }.getOrDefault(ShareLook())
        /** Paper and accent that go together; the first is the one it starts with. */
        val PAIRS = listOf(0xFF14213D to 0xFFFFB703, 0xFFFFFFFF to 0xFF1A73E8, 0xFF000000 to 0xFF4FC3F7, 0xFFFFF4E0 to 0xFFD1495B, 0xFF10362B to 0xFF7BE0A0, 0xFF3A1D4A to 0xFFFF9BD2, 0xFF5A1E1E to 0xFFFFD0A0, 0xFFDDEFFB to 0xFF0B6E99, 0xFF2B2D33 to 0xFFB9F56B, 0xFFFFD84D to 0xFF6A2C00).map { it.first.toInt() to it.second.toInt() }
        val ACCENTS = listOf(0xFFFFB703, 0xFF1A73E8, 0xFF4FC3F7, 0xFF7BE0A0, 0xFF22A06B, 0xFFFF9BD2, 0xFFD1495B, 0xFFFF7A45, 0xFFB388FF, 0xFFFFFFFF, 0xFF16181C).map { it.toInt() }
    }
}

internal object MapShareUi {
    private const val W = 1080
    private const val OSM = "© OpenStreetMap"

    /** The part of the map that lies free over the sheet, as it is seen now. */
    private fun cut(b: Bitmap, shown: Float): Bitmap = runCatching { Bitmap.createBitmap(b, 0, 0, b.width, (b.height * shown.coerceIn(.2f, 1f)).toInt().coerceAtLeast(1)) }.getOrDefault(b)
    /** The way over a head of [w] by [h]; [at] says where a place lies on it. */
    private fun way(c: Canvas, r: Route, paper: Int, accent: Int, at: (Double, Double) -> Pair<Float, Float>) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
        fun line(l: List<DoubleArray>, col: Int, dotted: Boolean) { if (l.size < 2) return; val q = Path(); l.forEachIndexed { i, a -> val (x, y) = at(a[1], a[0]); if (i == 0) q.moveTo(x, y) else q.lineTo(x, y) }
            p.pathEffect = null; if (!dotted) { p.color = 0xCCFFFFFF.toInt(); p.strokeWidth = 17f; c.drawPath(q, p) } else p.pathEffect = android.graphics.DashPathEffect(floatArrayOf(1f, 17f), 0f); p.color = col; p.strokeWidth = 10f; c.drawPath(q, p); p.pathEffect = null }
        val rides = r.legs.any { it.mode != "walk" }
        if (rides) for (l in r.legs) line(l.coords, if (l.mode == "walk") MapShare.mix(accent, paper, .15f) else MapShare.color(l), l.mode == "walk") else line(r.coords, accent, false)
        p.style = Paint.Style.FILL
        for ((k, a) in listOf(r.coords.first(), r.coords.last()).withIndex()) { val (x, y) = at(a[1], a[0]); p.color = 0xFFFFFFFF.toInt(); c.drawCircle(x, y, if (k == 0) 15f else 19f, p); p.color = if (k == 0) 0xFF1A73E8.toInt() else 0xFFE5484D.toInt(); c.drawCircle(x, y, if (k == 0) 9f else 13f, p) }
    }
    /** The way alone on plain ground, with a faint net of streets' width behind it: nothing has to be fetched. */
    private fun drawn(r: Route, k: ShareLook): Bitmap { val w = W; val h = k.tall; val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); val ground = MapShare.mix(k.paper, if (MapShare.lum(k.paper) > .5f) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(), .07f); c.drawColor(ground)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MapShare.mix(ground, if (MapShare.lum(ground) > .5f) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(), .06f); strokeWidth = 3f }
        var x = -h.toFloat(); while (x < w) { c.drawLine(x, h.toFloat(), x + h * .6f, 0f, p); x += 90f }; var y = 40f; while (y < h + 200) { c.drawLine(0f, y, w.toFloat(), y - 130f, p); y += 100f }
        val la = r.coords.minOf { it[1] } to r.coords.maxOf { it[1] }; val lo = r.coords.minOf { it[0] } to r.coords.maxOf { it[0] }; val f = kotlin.math.cos(Math.toRadians((la.first + la.second) / 2)); val sx = max((lo.second - lo.first) * f, 1e-5); val sy = max(la.second - la.first, 1e-5); val z = min((w - 220) / sx, (h - 180) / sy)
        way(c, r, k.paper, k.accent) { a, o -> (w / 2 + ((o - (lo.first + lo.second) / 2) * f * z).toFloat()) to (h / 2 - ((a - (la.first + la.second) / 2) * z).toFloat()) }; return b }
    /** Another map than the one on the screen, drawn for the picture with the whole way in it. */
    private suspend fun taken(ctx: Context, r: Route, k: ShareLook, src: MapSource): Bitmap? { if (!withContext(Dispatchers.IO) { MapSources.prepare(ctx, src) }) return null; val uri = withContext(Dispatchers.IO) { MapSources.styleUri(ctx, src, false) }
        return withContext(Dispatchers.Main) { kotlinx.coroutines.withTimeoutOrNull(20_000) { suspendCancellableCoroutine { go -> val la = r.coords.minOf { it[1] } to r.coords.maxOf { it[1] }; val lo = r.coords.minOf { it[0] } to r.coords.maxOf { it[0] }; val pa = max((la.second - la.first) * .16, .0012); val po = max((lo.second - lo.first) * .16, .0014)
            val box = LatLngBounds.Builder().include(LatLng(la.first - pa, lo.first - po)).include(LatLng(la.second + pa, lo.second + po)).build()
            val shot = MapSnapshotter(ctx, MapSnapshotter.Options(W / 2, k.tall / 2).withPixelRatio(2f).withRegion(box).withLogo(false).withStyleBuilder(Style.Builder().fromUri(uri)))
            go.invokeOnCancellation { runCatching { shot.cancel() } }
            shot.start(object : MapSnapshotter.SnapshotReadyCallback { override fun onSnapshotReady(snapshot: org.maplibre.android.snapshotter.MapSnapshot) { val s = snapshot; val b = runCatching { val b = s.bitmap.copy(Bitmap.Config.ARGB_8888, true); val c = Canvas(b)
                val t = s.pixelForLatLng(LatLng(la.second + pa, lo.first - po)); val e = s.pixelForLatLng(LatLng(la.first - pa, lo.second + po)); val full = max((e.x - t.x) / b.width, (e.y - t.y) / b.height); val q = if (full > .7f) 1f else 2f // the box fills one side: some builds answer in the picture's own dots, some in half of them
                way(c, r, k.paper, k.accent) { a, o -> s.pixelForLatLng(LatLng(a, o)).let { it.x * q to it.y * q } }; b }.getOrNull(); if (go.isActive) go.resumeWith(Result.success(b)) } }, object : MapSnapshotter.ErrorHandler { override fun onError(error: String) { if (go.isActive) go.resumeWith(Result.success(null)) } }) } } } }

    /** The picture as it will be sent, and under it everything that can be changed on it. [now] is the map on the screen, [shown] how much of its height lies free. */
    @Composable
    fun Sheet(now: Bitmap?, shown: Float, r: Route, from: String, stops: List<Place>, to: Place, words: String, credit: String, close: () -> Unit) { val ctx = LocalContext.current; val scope = rememberCoroutineScope()
        var k by remember { mutableStateOf(ShareLook.of(ctx)) }; var head by remember { mutableStateOf<Bitmap?>(null) }; var pic by remember { mutableStateOf<Bitmap?>(null) }; var busy by remember { mutableStateOf(false) }; var tint by remember { mutableStateOf("") }
        val seen = remember(now) { now?.let { cut(it, shown) } }
        fun set(n: ShareLook) { k = n; n.keep(ctx) }
        val kind = if (k.map == "seen" && seen == null) "way" else k.map
        LaunchedEffect(kind, k.tall, if (kind == "seen" || kind == "none") 0 else k.accent, if (kind == "way") k.paper else 0) { busy = true
            head = when (kind) { "none" -> null; "seen" -> seen; "way" -> withContext(Dispatchers.Default) { runCatching { drawn(r, k) }.getOrNull() }
                else -> runCatching { taken(ctx, r, k, MapSources.byId(ctx, when (kind) { "light" -> "positron"; "dark" -> "dark"; "photo" -> "hybrid"; else -> "liberty" })) }.getOrNull() ?: withContext(Dispatchers.Default) { runCatching { drawn(r, k) }.getOrNull() } }; busy = false }
        LaunchedEffect(head, k) { val mark = when (kind) { "way", "none" -> ""; "seen" -> credit; "photo" -> "Esri, Maxar · $OSM"; else -> OSM }
            withContext(Dispatchers.Default) { runCatching { MapShare.picture(head, k.copy(map = if (head == null) "none" else kind, credit = mark), r, from, stops, to) }.getOrNull() }?.let { pic = it } }
        Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().background(T.bg).padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(42.dp).clip(CircleShape).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
                    Text(tr("Share route", "Rotayı paylaş"), color = T.text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    PButton(tr("Share", "Paylaş")) { pic?.let { b -> scope.launch(Dispatchers.IO) { MapShare.send(ctx, b, words) } } } }
                Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp), contentAlignment = Alignment.Center) { pic?.let { b -> Image(b.asImageBitmap(), null, Modifier.clip(RoundedCornerShape(14.dp)).border(1.dp, T.sub.copy(alpha = .25f), RoundedCornerShape(14.dp)), contentScale = ContentScale.Fit) }
                    if (busy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(30.dp), color = T.accent, strokeWidth = 3.dp) }
                Column(Modifier.fillMaxWidth().heightIn(max = 330.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tabs(listOf("seen" to tr("On screen", "Ekrandaki"), "light" to tr("Light", "Açık"), "dark" to tr("Dark", "Koyu"), "streets" to tr("Streets", "Sokak"), "photo" to tr("Satellite", "Uydu"), "way" to tr("Route only", "Yalnız rota"), "none" to tr("No map", "Haritasız")).filter { it.first != "seen" || seen != null }, kind) { set(k.copy(map = it)) }
                    if (kind != "none") Tabs(listOf("520" to tr("Low", "Alçak"), "760" to tr("Medium", "Orta"), "1080" to tr("Square", "Kare"), "1400" to tr("Tall", "Uzun")), k.tall.toString()) { set(k.copy(tall = it.toInt())) }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                        for ((a, b) in ShareLook.PAIRS) { val on = k.paper == a && k.accent == b; Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(Color(a)).border(if (on) 2.5.dp else 1.dp, if (on) T.accent else T.sub.copy(alpha = .35f), RoundedCornerShape(11.dp)).clickable { set(k.copy(paper = a, accent = b)) }, contentAlignment = Alignment.Center) { Box(Modifier.size(15.dp).background(Color(b), CircleShape)) } }
                        for (w in listOf("paper", "accent")) Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).border(if (tint == w) 2.5.dp else 1.dp, if (tint == w) T.accent else T.sub.copy(alpha = .35f), RoundedCornerShape(11.dp)).clickable { tint = if (tint == w) "" else w }, contentAlignment = Alignment.Center) { PIcon(if (w == "paper") "palette" else "edit", T.text, 20.dp) } }
                    if (tint == "accent") Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) { for (a in ShareLook.ACCENTS) Box(Modifier.size(30.dp).background(Color(a), CircleShape).border(if (k.accent == a) 2.5.dp else 1.dp, if (k.accent == a) T.accent else T.sub.copy(alpha = .35f), CircleShape).clip(CircleShape).clickable { set(k.copy(accent = a)) }) }
                    if (tint.isNotEmpty()) com.umutk.pulse.extras.palette.ColorPicker(if (tint == "paper") k.paper else k.accent) { c -> set(if (tint == "paper") k.copy(paper = c) else k.copy(accent = c)) }
                    PField(k.title, { k = k.copy(title = it.take(60)) }, tr("Title", "Başlık"), Modifier.fillMaxWidth(), icon = null)
                    Line(tr("Duration", "Süre"), "stopwatch", k.time) { set(k.copy(time = it)) }; if (r.leaves > 0) Line(tr("Clock times", "Saatler"), "clock", k.clock) { set(k.copy(clock = it)) }
                    Line(tr("Distance", "Mesafe"), "ruler", k.far) { set(k.copy(far = it)) }; Line(tr("From and to", "Nereden nereye"), "pin", k.places) { set(k.copy(places = it)) }
                    Line(if (r.legs.any { it.mode != "walk" }) tr("Lines and stops", "Hatlar ve duraklar") else tr("Turns", "Dönüşler"), "road", k.way) { set(k.copy(way = it)) }; Line("Pulse", "star", k.mark) { set(k.copy(mark = it)) } } } } }

    @Composable private fun Line(name: String, icon: String, on: Boolean, put: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().clickable { put(!on) }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        when (icon) { "stopwatch", "pin", "star" -> PIcon(icon, T.text, 21.dp); else -> MapGlyph(icon, T.text, 21.dp) }; Text(name, color = T.text, fontSize = 15.sp, modifier = Modifier.padding(start = 14.dp).weight(1f)); PSwitch(on, put) }
    /** One of several, in a row under a thin line for the chosen one. */
    @Composable private fun Tabs(l: List<Pair<String, String>>, now: String, pick: (String) -> Unit) = Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        for ((id, n) in l) Column(Modifier.clickable { pick(id) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(n, color = if (id == now) T.accent else T.sub, fontSize = 14.sp, fontWeight = if (id == now) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1); Box(Modifier.padding(top = 4.dp).size(width = 22.dp, height = 2.5.dp).background(if (id == now) T.accent else Color.Transparent, RoundedCornerShape(2.dp))) } }

    /** What is being shared: set by the button on the route's card. */
    class Ask(val now: Bitmap?, val shown: Float, val r: Route, val from: String, val stops: List<Place>, val to: Place, val words: String, val credit: String)
    var ask by mutableStateOf<Ask?>(null)
    @Composable fun Host() { val a = ask ?: return; Sheet(a.now, a.shown, a.r, a.from, a.stops, a.to, a.words, a.credit) { ask = null } }
}
