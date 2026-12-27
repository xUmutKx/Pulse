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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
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

/** The telephone in the player's hand: a search that takes one to any place on earth, the buses round about, vehicles to send for, a camera, the weather and the hour, the aeroplanes overhead, music and who one is. */
internal object StreetPhone {
    private val dim = Color(0x99FFFFFF); private val card = Color(0xFF1C1F24)

    private val AWAY = setOf("google", "mapillary", "open")
    private class App(val id: String, val name: String, val a: Long, val b: Long, val icon: @Composable (Color, Int) -> Unit)
    private val apps get() = listOf(
        App("msg", tr("Messages", "Mesajlar"), 0xFF4CD964, 0xFF1FA83C) { c, s -> PIcon("chat", c, s.dp) }, App("job", tr("Jobs", "İşler"), 0xFFFF9F43, 0xFFD2541A) { c, s -> MapGlyph("story", c, s.dp) }, App("goal", tr("Goals", "Hedefler"), 0xFFFFC23A, 0xFFD9791A) { c, s -> PIcon("star", c, s.dp) }, App("home", tr("Homes", "Evler"), 0xFF5AC8B0, 0xFF1E7A78) { c, s -> MapGlyph("sofa", c, s.dp) },
        App("bag", tr("Bag", "Çanta"), 0xFFE0B040, 0xFFA86A1E) { c, s -> MapGlyph("work", c, s.dp) },
        App("go", tr("Maps", "Haritalar"), 0xFF34A853, 0xFF1E7BD8) { c, s -> PIcon("location", c, s.dp) }, App("bus", tr("Buses", "Otobüsler"), 0xFF14C4B4, 0xFF0A8A94) { c, s -> MapGlyph("bus", c, s.dp) }, App("car", tr("Garage", "Garaj"), 0xFFF2873A, 0xFFD0451E) { c, s -> MapGlyph("car", c, s.dp) },
        App("cam", tr("Camera", "Kamera"), 0xFF6A7280, 0xFF2B3038) { c, s -> PIcon("camera", c, s.dp) }, App("sky", tr("Weather", "Hava"), 0xFF56B7F2, 0xFF2A6BD8) { c, s -> MapGlyph("sun", c, s.dp) }, App("time", tr("Clock", "Saat"), 0xFF2A2D34, 0xFF08090B) { c, s -> PIcon("clock", c, s.dp) },
        App("fly", tr("Planes", "Uçaklar"), 0xFF7A8CF0, 0xFF3E48B8) { c, s -> MapGlyph("plane", c, s.dp) }, App("song", tr("Music", "Müzik"), 0xFFF0567A, 0xFFB01E5A) { c, s -> PIcon("music", c, s.dp) }, App("who", tr("Character", "Karakter"), 0xFFB57AE8, 0xFF6E3AB0) { c, s -> PIcon("person", c, s.dp) },
        App("hire", tr("Scooters", "Scooterlar"), 0xFF35C98A, 0xFF0E7F56) { c, s -> MapGlyph("kick", c, s.dp) }, App("roll", tr("Skateboard", "Kaykay"), 0xFFE86A8A, 0xFF9A2E5A) { c, s -> MapGlyph("skate", c, s.dp) }, App("view", tr("View", "Görünüm"), 0xFF4AA3A8, 0xFF1F5A6E) { c, s -> PIcon("eyeOn", c, s.dp) }, App("set", tr("Settings", "Ayarlar"), 0xFF8E949E, 0xFF4A4F58) { c, s -> PIcon("settings", c, s.dp) },
        App("google", "Google", 0xFFF6F7F9, 0xFFDDE1E7) { _, s -> MapGlyph("google", Color(0xFF3E7BF0), s.dp) }, App("mapillary", "Mapillary", 0xFF2FBF71, 0xFF0E7F4A) { c, s -> MapGlyph("street", c, s.dp) }, App("open", "Google Maps", 0xFF5B8DEF, 0xFF2C5BC4) { c, s -> PIcon("open", c, s.dp) })

    /** The telephone comes up from the lower right corner; the street stays free to walk and look round in. Lying screens turn it on its side. */
    @Composable
    fun BoxScope.Phone(g: StreetPlay, at: Pair<Double, Double>, go: (Double, Double) -> Unit, close: () -> Unit) = androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        var page by remember { mutableStateOf("") }; var again by remember { mutableIntStateOf(0) }; val lies = maxWidth > maxHeight; val up = remember { androidx.compose.animation.core.Animatable(1f) }; LaunchedEffect(Unit) { up.animateTo(0f, androidx.compose.animation.core.spring(.82f, 380f)) }
        val ways = StreetGame.Ways.current
        androidx.activity.compose.BackHandler { if (page.isEmpty()) close() else page = "" }
        val w = if (lies) minOf(440.dp, maxWidth * .56f) else minOf(278.dp, maxWidth * .8f); val h = if (lies) minOf(262.dp, maxHeight - 24.dp) else minOf(548.dp, maxHeight - 90.dp)
        Column(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().imePadding().padding(end = 14.dp, bottom = 12.dp).graphicsLayer { translationY = up.value * (size.height + 60f); rotationZ = up.value * 9f }.size(w, h).clip(RoundedCornerShape(34.dp)).background(Color(0xFF05060A)).border(2.5.dp, Brush.linearGradient(listOf(Color(0xFF7A808A), Color(0xFF24272C), Color(0xFF5A6068))), RoundedCornerShape(34.dp)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false) } }.padding(6.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF2B3F78), Color(0xFF5A2A6A), Color(0xFF14101E))))) {
            Column(Modifier.weight(1f).fillMaxWidth().background(if (page.isEmpty()) Color.Transparent else Color(0xFF0B0D11))) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { g.tick; val t = if (g.set.hour >= 0) g.set.hour else g.hourNow
                    Text("%02d:%02d".format(t.toInt() % 24, (t % 1 * 60).toInt()), color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)); Box(Modifier.size(9.dp).clip(CircleShape).background(Color.Black)); Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { PIcon("wifi", Color.White, 14.dp) } }
                Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) { when (page) {
                    "" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(if (lies) 10.dp else 18.dp, Alignment.CenterVertically)) { for (r in apps.chunked(if (lies) 5 else 3)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        for (a in r) Column(Modifier.width(66.dp).clip(RoundedCornerShape(14.dp)).clickable { if (a.id in AWAY) { close(); ways(a.id) } else if (a.id == "view") { g.set.view(); again++ } else if (a.id == "roll") { close(); g.ask { g.roll() } } else page = a.id }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) { Box(Modifier.size(54.dp).clip(RoundedCornerShape(15.dp)).background(Brush.verticalGradient(listOf(Color(a.a), Color(a.b)))), contentAlignment = Alignment.Center) { if (a.id == "view" && again >= 0 && (g.set.first || g.set.iso)) PIcon(if (g.set.iso) "layers" else "person", Color.White, 28.dp) else a.icon(Color.White, 28); val news = if (a.id == "msg") g.set.errands.unread else 0; if (news > 0) Box(Modifier.align(Alignment.TopEnd).padding(3.dp).height(17.dp).widthIn(min = 17.dp).clip(CircleShape).background(Color(0xFFFF3B30)).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) { Text("$news", color = Color.White, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold) } }; Text(a.name, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        repeat((if (lies) 5 else 3) - r.size) { Box(Modifier.width(66.dp)) } } }
                    "go" -> Search(g, at) { la, lo -> close(); go(la, lo) }
                    "msg" -> Notes(g, at, go, close); "bag" -> Bag(g); "job" -> Jobs(g); "goal" -> StreetThrillUi.Goals(g); "home" -> Homes(g, go, close) { page = "msg" }
                    "bus" -> Stops(g, close); "car" -> Garage(g, lies, close); "hire" -> Hire(g, close); "cam" -> Cam(g); "sky" -> Sky(g, lies); "time" -> Clock(g); "fly" -> Planes(g); "song" -> Song(); "set" -> StreetGame.Options(g, g.set); else -> StreetCloset.Cast(g, g.set) { close(); g.dressUp(true) } } } }
            // the button in the middle: out of what is open to the home screen, and from there the telephone goes away
            Box(Modifier.fillMaxWidth().height(50.dp).background(if (page.isEmpty()) Color.Transparent else Color(0xFF0B0D11)).clickable { if (page.isEmpty()) close() else page = "" }, contentAlignment = Alignment.Center) { Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0x30FFFFFF)).border(2.dp, Color(0xE6FFFFFF), CircleShape), contentAlignment = Alignment.Center) { PIcon(if (page.isEmpty()) "close" else "home", Color.White, 17.dp) } }
        }
    }

    @Composable private fun Line(onClick: () -> Unit, c: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(card).clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), content = c)

    @Composable private fun Search(g: StreetPlay, at: Pair<Double, Double>, go: (Double, Double) -> Unit) {
        var q by remember { mutableStateOf("") }; var found by remember { mutableStateOf<List<Place>?>(null) }; var busy by remember { mutableStateOf(false) }
        LaunchedEffect(q) { if (q.trim().length < 2) { found = null; busy = false; return@LaunchedEffect }; busy = true; delay(450); found = try { MapProviders.search(q.trim(), at.first + g.y / g.ky, at.second + g.x / g.kx) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { emptyList() }; busy = false }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().clip(CircleShape).background(card).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) { PIcon("search", dim, 17.dp)
                BasicTextField(q, { q = it }, Modifier.weight(1f), singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(Color.White), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), decorationBox = { f -> Box { if (q.isEmpty()) Text(tr("Search a place", "Yer ara"), color = dim, fontSize = 14.sp); f() } })
                if (busy) CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp) else if (q.isNotEmpty()) Box(Modifier.size(18.dp).clickable { q = "" }, contentAlignment = Alignment.Center) { PIcon("close", dim, 15.dp) } }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val l = found?.map { Triple(it.name, it.detail, it.lat to it.lon) } ?: if (q.isBlank()) FAMED else emptyList()
                for ((name, about, p) in l) Line({ go(p.first, p.second) }) { PIcon("location", Color(0xFFFF6B5E), 19.dp); Column(Modifier.weight(1f)) { Text(name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis); if (about.isNotBlank()) Text(about, color = dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
                if (found?.isEmpty() == true && !busy) Text(tr("Nothing found", "Bulunamadı"), color = dim, fontSize = 13.sp, modifier = Modifier.padding(12.dp)) } }
    }

    @Composable private fun Stops(g: StreetPlay, close: () -> Unit) = Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // the lines that drive here now, to get on at once
        val lines = g.life.boards.distinct(); for ((label, toward) in lines.take(6)) Line({ close(); g.ask { if (!g.tourOn(label, toward)) g.tour() } }) { LineBadge(label, "bus"); Text(toward, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        val w = g.world; val near = remember(w) { w?.stops?.distinctBy { it.name.ifBlank { "${it.x}" } + (it.x / 40).toInt() }?.sortedBy { hypot(it.x - g.x, it.y - g.y) }?.take(14) ?: emptyList() }
        if (near.isEmpty() && lines.isEmpty()) Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) { MapGlyph("bus", dim, 40.dp) }
        for (s in near) Line({ g.stop = s; close() }) { Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF0FB5B8)), contentAlignment = Alignment.Center) { MapGlyph("bus", Color.White, 19.dp) }
            Column(Modifier.weight(1f)) { Text(s.name.ifBlank { tr("Bus stop", "Otobüs durağı") }, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${hypot(s.x - g.x, s.y - g.y).toInt()} m", color = dim, fontSize = 11.sp) }
            Box(Modifier.size(34.dp).clip(CircleShape).clickable { close(); g.ask { if (!g.indoors && !g.driving && !g.riding) { g.x = s.x + s.nx * 1.4f; g.y = s.y + s.ny * 1.4f } } }, contentAlignment = Alignment.Center) { MapGlyph("walk", Color(0xFF7CC4FF), 20.dp) } }
    }

    private val PAINTS = intArrayOf(0xF2F2F0, 0x17181B, 0xB3262A, 0x1F4F9C, 0x2E6B4A, 0xE8A72A, 0x8A9099, 0x6A3A8A)
    /** Sends for a vehicle: it stands on the nearest road a moment later. */
    @Composable private fun Garage(g: StreetPlay, lies: Boolean, close: () -> Unit) { var paint by remember { mutableIntStateOf(0) }; val kinds = listOf(StreetShapes.SEDAN to tr("Saloon", "Sedan"), StreetShapes.HATCH to tr("Hatchback", "Hatchback"), StreetShapes.SUV to "SUV", StreetShapes.VAN to tr("Van", "Minibüs"), StreetShapes.OLD to tr("Classic", "Klasik"), StreetShapes.TAXI to tr("Taxi", "Taksi"), StreetShapes.BUS to tr("Bus", "Otobüs"), StreetShapes.TRUCK to tr("Lorry", "Kamyon"), StreetShapes.SCOOTER to tr("Scooter", "Scooter"), StreetShapes.BIKE to tr("Bicycle", "Bisiklet"), StreetShapes.MOTO to tr("Motorcycle", "Motosiklet"))
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { PAINTS.forEachIndexed { i, c -> Box(Modifier.size(25.dp).clip(CircleShape).background(Color(0xFF000000 or c.toLong())).border(if (i == paint) 2.5.dp else 1.dp, if (i == paint) Color.White else Color(0x55FFFFFF), CircleShape).clickable { paint = i }) } }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { for (r in kinds.chunked(if (lies) 2 else 1)) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for ((t, n) in r) Box(Modifier.weight(1f)) { Line({ close(); g.ask { g.bring(t, PAINTS[paint]) } }) { if (t == StreetShapes.BIKE || t == StreetShapes.SCOOTER || t == StreetShapes.MOTO) MapGlyph("bike", Color(0xFFFFA35A), 22.dp) else MapGlyph(if (t == StreetShapes.BUS) "bus" else "car", Color(0xFFFFA35A), 22.dp); Text(n, color = Color.White, fontSize = 13.5.sp, maxLines = 1) } }; if (r.size == 1 && lies) Box(Modifier.weight(1f)) } } } }

    /** The scooters for hire: the ride that is on, or those that stand near with their batteries. */
    @Composable private fun Hire(g: StreetPlay, close: () -> Unit) { val h = g.hire; val e = g.set.errands; val green = Color(0xFF7BE08A); fun cell(n: Int) = if (n > 40) green else if (n > 15) Color(0xFFFFC23A) else Color(0xFFFF8A80)
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text("₺%,d".format(e.money), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
            if (h.on) { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF12704E)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { MapGlyph("kick", Color.White, 30.dp); Text("%d:%02d".format(h.secs / 60, h.secs % 60), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 12.dp)); Text("₺${h.due}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(Color(0x40FFFFFF))) { Box(Modifier.fillMaxWidth(h.charge / 100f).height(7.dp).background(cell(h.charge))) }; Text(tr("${h.charge}%", "%${h.charge}"), color = Color.White, fontSize = 12.sp); Text("%.2f km".format(h.metres / 1000f), color = Color.White, fontSize = 12.sp) } }
                Line({ close(); g.ask { g.hireEnd() } }) { PIcon("close", Color(0xFFFF8A80), 20.dp); Text(tr("End the ride", "Sürüşü bitir"), color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium) } }
            else { val can = e.money >= StreetHire.BROUGHT; Line({ if (can) { close(); g.ask { g.hireNow(null) } } }) { MapGlyph("kick", if (can) green else dim, 24.dp); Text(tr("Bring one here", "Buraya getir"), color = if (can) Color.White else dim, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f)); Text("₺${StreetHire.BROUGHT}", color = if (can) green else dim, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                g.tick; val open = e.money >= StreetHire.OPEN
                for (q in h.near(g.world, g.x, g.y, 260f).take(8)) Line({ if (open) { close(); g.ask { g.hireThat(q) } } }) { val n = h.battery(q); PIcon("location", if (open) Color(0xFF35C98A) else dim, 19.dp); Text("${hypot(q[0] - g.x, q[1] - g.y).toInt()} m", color = if (open) Color.White else dim, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f)); PIcon("bolt", cell(n), 15.dp); Text(tr("$n%", "%$n"), color = cell(n), fontSize = 12.5.sp); Text("₺${StreetHire.OPEN}", color = if (open) green else dim, fontSize = 13.sp, fontWeight = FontWeight.Bold) } } } }

    /** The picture of the street as it is on the screen, without the buttons; it is kept in Pictures/Pulse. */
    @Composable private fun Cam(g: StreetPlay) { val ctx = androidx.compose.ui.platform.LocalContext.current.applicationContext; var last by remember { mutableStateOf<android.graphics.Bitmap?>(null) }; var flash by remember { mutableStateOf(false) }; LaunchedEffect(flash) { if (flash) { delay(90); flash = false } }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) { Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (flash) Color.White else Color.Black), contentAlignment = Alignment.Center) { last?.let { b -> if (!flash) androidx.compose.foundation.Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit) } ?: PIcon("camera", dim, 40.dp) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) { Box(Modifier.size(42.dp).clip(CircleShape).background(card).clickable { g.set.view() }, contentAlignment = Alignment.Center) { PIcon("person", Color.White, 20.dp) }
                Box(Modifier.size(58.dp).clip(CircleShape).background(Color.White).clickable { flash = true; g.ask { g.set.errands.snapped() }; g.shot = { w, h -> val b = grab(w, h); Thread { keep(ctx, b); last = b }.start() } }.padding(4.dp).border(2.dp, Color.Black, CircleShape)); Box(Modifier.size(42.dp)) } } }
    /** The screen's points, turned the right way up. Only on the picture's own thread. */
    private fun grab(w: Int, h: Int): android.graphics.Bitmap { val b = java.nio.ByteBuffer.allocateDirect(w * h * 4).order(java.nio.ByteOrder.nativeOrder()); android.opengl.GLES20.glPixelStorei(android.opengl.GLES20.GL_PACK_ALIGNMENT, 1); android.opengl.GLES20.glReadPixels(0, 0, w, h, android.opengl.GLES20.GL_RGBA, android.opengl.GLES20.GL_UNSIGNED_BYTE, b); val raw = ByteArray(w * h * 4); b.get(raw); val o = IntArray(w * h)
        for (y in 0 until h) { var i = (h - 1 - y) * w * 4; for (x in 0 until w) { o[y * w + x] = -0x1000000 or ((raw[i].toInt() and 255) shl 16) or ((raw[i + 1].toInt() and 255) shl 8) or (raw[i + 2].toInt() and 255); i += 4 } }; return android.graphics.Bitmap.createBitmap(o, w, h, android.graphics.Bitmap.Config.ARGB_8888) }
    private fun keep(ctx: android.content.Context, b: android.graphics.Bitmap) = runCatching { val name = "Pulse_street_${System.currentTimeMillis()}.jpg"
        if (android.os.Build.VERSION.SDK_INT >= 29) { val v = android.content.ContentValues().apply { put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name); put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/jpeg"); put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/Pulse") }; ctx.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)?.let { u -> ctx.contentResolver.openOutputStream(u)?.use { b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 93, it) } } }
        else { val d = java.io.File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PICTURES), "Pulse").apply { mkdirs() }; val f = java.io.File(d, name); f.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 93, it) }; android.media.MediaScannerConnection.scanFile(ctx, arrayOf(f.path), null, null) }; Unit }

    @Composable private fun Sky(g: StreetPlay, lies: Boolean) { var n by remember { mutableIntStateOf(g.set.sky) }; var wear by remember { mutableIntStateOf(g.set.season) }; val l = listOf(Triple(-1, "globe", tr("Now", "Şu an")), Triple(-3, "shuffle", tr("Changing", "Değişken")), Triple(0, "sun", tr("Clear", "Açık")), Triple(1, "cloud", tr("Cloudy", "Bulutlu")), Triple(2, "rain", tr("Rain", "Yağmur")), Triple(3, "snow", tr("Snow", "Kar")), Triple(4, "air", tr("Fog", "Sis")), Triple(5, "bolt", tr("Storm", "Fırtına")))
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) { for (r in l.chunked(if (lies) 4 else 2)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for ((i, ic, t) in r) Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (n == i) Color(0xFF2F7BEA) else card).clickable { n = i; g.set.sky = i; g.set.keep() }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) { if (ic == "bolt") PIcon("bolt", Color.White, 27.dp) else if (ic == "shuffle") PIcon("shuffle", Color.White, 27.dp) else if (ic == "snow") Flake() else MapGlyph(ic, Color.White, 27.dp); Text(t, color = Color.White, fontSize = 12.5.sp, maxLines = 1) }; repeat((if (lies) 4 else 2) - r.size) { Box(Modifier.weight(1f)) } }
            // the time of the year people dress for
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for ((i, t) in listOf(-1 to tr("Auto", "Oto"), 0 to tr("Summer", "Yaz"), 1 to tr("Spring", "Bahar"), 2 to tr("Winter", "Kış"))) Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (wear == i) Color(0xFF2F7BEA) else card).clickable { wear = i; g.set.season = i; g.set.keep() }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) { if (i == 2) Flake() else MapGlyph(if (i < 0) "shirt" else if (i == 0) "sun" else "tree", Color.White, 24.dp); Text(t, color = Color.White, fontSize = 11.5.sp, maxLines = 1) } } } }

    @Composable private fun Flake() = androidx.compose.foundation.Canvas(Modifier.size(27.dp)) { val c = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2); val r = size.width * .42f; for (i in 0 until 6) { val a = i * 1.0472f; fun p(k: Float, t: Float): androidx.compose.ui.geometry.Offset { return androidx.compose.ui.geometry.Offset(c.x + kotlin.math.sin(a + t) * r * k, c.y - kotlin.math.cos(a + t) * r * k) }
        drawLine(Color.White, c, p(1f, 0f), 4f, androidx.compose.ui.graphics.StrokeCap.Round); for (t in floatArrayOf(-.32f, .32f)) drawLine(Color.White, p(.55f, 0f), p(.85f, t), 4f, androidx.compose.ui.graphics.StrokeCap.Round) } }

    @Composable private fun Clock(g: StreetPlay) { var n by remember { mutableFloatStateOf(g.set.hour) }; g.tick; val t = if (n >= 0f) n else g.hourNow
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
            androidx.compose.foundation.Canvas(Modifier.weight(1f, false).size(170.dp)) { val r = size.minDimension / 2; val c = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2); fun p(a: Float, k: Float): androidx.compose.ui.geometry.Offset { return androidx.compose.ui.geometry.Offset(c.x + r * k * kotlin.math.sin(a * 6.28318f), c.y - r * k * kotlin.math.cos(a * 6.28318f)) }
        drawCircle(Color(0xFF1C1F24), r, c); for (i in 0 until 60) drawLine(if (i % 5 == 0) Color.White else Color(0x55FFFFFF), p(i / 60f, .95f), p(i / 60f, if (i % 5 == 0) .84f else .91f), if (i % 5 == 0) 5f else 2f, androidx.compose.ui.graphics.StrokeCap.Round); drawLine(Color.White, c, p(t % 12 / 12f, .5f), 11f, androidx.compose.ui.graphics.StrokeCap.Round); drawLine(Color.White, c, p(t % 1f, .76f), 7f, androidx.compose.ui.graphics.StrokeCap.Round); drawCircle(Color(0xFFFF9F0A), 8f, c) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for ((v, ic) in listOf(-1f to "clock", 7f to "sunrise", 13f to "sun", 19.3f to "dusk", 23f to "moon")) Box(Modifier.size(42.dp).clip(CircleShape).background(if (n == v) Color(0xFFFF9F0A) else card).clickable { n = v; g.set.hour = v; g.set.keep() }, contentAlignment = Alignment.Center) { if (ic == "clock") PIcon("clock", Color.White, 20.dp) else if (v == 7f || v == 19.3f) Text("${v.toInt()}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) else MapGlyph(ic, Color.White, 20.dp) } }
            com.umutk.pulse.PSlider(t, { n = it; g.set.hour = it }, 0f..23.98f) { g.set.keep() } } }

    /** The real aeroplanes in the sky here, the nearest first, with the way to look. */
    @Composable private fun Planes(g: StreetPlay) { var n by remember { mutableIntStateOf(0) }; LaunchedEffect(Unit) { while (true) { delay(1000); n++ } }; n
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { val l = g.fliers.all.sortedBy { hypot(it.x - g.x, it.y - g.y) }; if (l.isEmpty()) Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) { MapGlyph("plane", dim, 40.dp) }
            for (p in l) { val dx = p.at[0] - g.x; val dy = p.at[1] - g.y; val turn = Math.toDegrees(kotlin.math.atan2(dx, dy).toDouble()).toFloat(); Line({ g.ask { g.gaze(turn, Math.toDegrees(kotlin.math.atan2(p.at[2], hypot(dx, dy)).toDouble()).toFloat()); g.fliers.pick(p) } }) { Box(Modifier.graphicsLayer { rotationZ = p.track - g.yaw }) { MapGlyph("plane", Color(0xFF9FB0FF), 22.dp) }; Column(Modifier.weight(1f)) { Text(p.call, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1); Text("${p.h.toInt() / 10 * 10} m   ${(p.speed * 3.6f).toInt()} km/h", color = dim, fontSize = 11.sp, maxLines = 1) }; Text("${(hypot(p.x - g.x, p.y - g.y) / 1000).toInt()} km", color = dim, fontSize = 12.sp) } } } }

    /** Whatever plays music on the phone is told to go on, stop or change. */
    @Composable private fun Song() { val ctx = androidx.compose.ui.platform.LocalContext.current; val am = remember { ctx.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }; var on by remember { mutableStateOf(am.isMusicActive) }; LaunchedEffect(Unit) { while (true) { delay(700); on = am.isMusicActive } }
        fun send(k: Int) { for (a in intArrayOf(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP)) am.dispatchMediaKeyEvent(android.view.KeyEvent(a, k)) }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)) { Box(Modifier.weight(1f, false).size(150.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color(0xFFF0567A), Color(0xFF5A1E8A)))), contentAlignment = Alignment.Center) { PIcon("music", Color.White, 64.dp) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { @Composable fun b(s: Int, c: Color, k: Int, d: @Composable () -> Unit) = Box(Modifier.size(s.dp).clip(CircleShape).background(c).clickable { send(k); if (k == android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) on = !on }, contentAlignment = Alignment.Center) { d() }
                b(48, card, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS) { PIcon("back", Color.White, 22.dp) }; b(64, Color.White, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) { PIcon(if (on) "pause" else "play", Color.Black, 28.dp) }; b(48, card, android.view.KeyEvent.KEYCODE_MEDIA_NEXT) { PIcon("forward", Color.White, 22.dp) } } } }

    /** What people wrote, and the words to answer with. The houses one owns stand under the last message; a touch takes one there. */
    @Composable private fun Notes(g: StreetPlay, at: Pair<Double, Double>, go: (Double, Double) -> Unit, close: () -> Unit) { val e = g.set.errands; val l = e.notes; val st = androidx.compose.foundation.lazy.rememberLazyListState(); LaunchedEffect(l.size) { if (l.isNotEmpty()) st.scrollToItem(l.size); e.seen() }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text("₺%,d".format(e.money), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Box(Modifier.size(34.dp).clip(CircleShape).background(if (e.quiet) card else Color(0xFF1FA83C)).clickable { g.ask { e.hush() } }, contentAlignment = Alignment.Center) { PIcon("bell", if (e.quiet) dim else Color.White, 18.dp) } }
            androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).fillMaxWidth(), st, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (l.isEmpty()) item { Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) { PIcon("chat", dim, 40.dp) } }
                items(l.size) { i -> val n = l[i]; Column(Modifier.fillMaxWidth(), horizontalAlignment = if (n.mine) Alignment.End else Alignment.Start) { if (!n.mine && (i == 0 || l[i - 1].mine || l[i - 1].who != n.who)) Text(n.who, color = dim, fontSize = 11.sp, modifier = Modifier.padding(start = 10.dp, top = 5.dp, bottom = 2.dp))
                    Text(n.text, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(start = if (n.mine) 34.dp else 0.dp, end = if (n.mine) 0.dp else 34.dp).clip(RoundedCornerShape(17.dp)).background(if (n.mine) Color(0xFF1F7AE0) else Color(0xFF262A31)).padding(horizontal = 12.dp, vertical = 8.dp)) } }
                item { Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) { for (h in e.homes) Line({ close(); val x = ((h.lon - g.lon0) * g.kx).toFloat(); val y = ((h.lat - g.lat0) * g.ky).toFloat(); if (hypot(x - g.x, y - g.y) < 60f) g.ask { g.place(x, y) } else go(h.lat, h.lon) }) { MapGlyph("home", Color(0xFFF2B62E), 20.dp); Text(h.name, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } } } }
            e.replies?.let { (_, w) -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (t in w) Box(Modifier.weight(1f).clip(RoundedCornerShape(15.dp)).border(1.dp, Color(0xFF3D8BF0), RoundedCornerShape(15.dp)).clickable { g.ask { e.reply(g, t) } }.padding(horizontal = 8.dp, vertical = 10.dp), contentAlignment = Alignment.Center) { Text(t, color = Color(0xFF7CB6FF), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) } } } } }

    /** The work there is: the one that was taken with how far it is, and all the others. */
    @Composable private fun Jobs(g: StreetPlay) { val e = g.set.errands; val on = e.at
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text("₺%,d".format(e.money), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
            if (on != null) { val w = e.works.firstOrNull { it.id == on.first }; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFD2641E)).padding(start = 12.dp, end = 7.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) { MapGlyph(w?.glyph ?: "car", Color.White, 23.dp)
                Column(Modifier.weight(1f)) { Text(w?.name ?: tr("Car", "Araba"), color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1); Text(on.second, color = Color(0xE6FFFFFF), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis); if (on.third.isNotEmpty()) Text(on.third, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0x33000000)).clickable { g.ask { e.leave(g) } }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 17.dp) } } }
            for (w in e.works) if (w.id != on?.first) { val tool = when (w.id) { "BUSK" -> "guitar"; "RING" -> "detector"; else -> "" }; val can = on == null && w.id != e.none && (tool.isEmpty() || tool in e.bag)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(card).clickable(enabled = can) { g.ask { e.want(g, w.id) } }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) { MapGlyph(w.glyph, if (can) Color.White else dim, 22.dp)
                    Text(w.name, color = if (can) Color.White else dim, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); if (tool.isNotEmpty() && tool !in e.bag) MapGlyph(tool, Color(0xFFFF8A80), 18.dp) else Text(w.pay, color = if (can) Color(0xFF7BE08A) else dim, fontSize = 12.5.sp, fontWeight = FontWeight.Bold) } } } }

    /** The houses one owns; the agent looks for another. */
    @Composable private fun Homes(g: StreetPlay, go: (Double, Double) -> Unit, close: () -> Unit, ask: () -> Unit) { val e = g.set.errands
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text("₺%,d".format(e.money), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF1E7A78)).clickable { g.ask { e.seek(g) }; ask() }, contentAlignment = Alignment.Center) { PIcon("add", Color.White, 19.dp) } }
            if (e.homes.isEmpty()) Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) { MapGlyph("sofa", dim, 42.dp) }
            for (h in e.homes) { val x = ((h.lon - g.lon0) * g.kx).toFloat(); val y = ((h.lat - g.lat0) * g.ky).toFloat(); val m = hypot(x - g.x, y - g.y); Line({ close(); if (m < 60f) g.ask { g.place(x, y) } else go(h.lat, h.lon) }) { MapGlyph("home", Color(0xFFF2B62E), 21.dp); Column(Modifier.weight(1f)) { Text(h.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("₺%,d".format(h.price), color = dim, fontSize = 11.sp) }; Text(if (m < 1000f) "${m.toInt()} m" else "${(m / 1000).toInt()} km", color = dim, fontSize = 12.sp) } } } }

    /** The things for the hand: what one has is taken out or put away, the others are bought. */
    @Composable private fun Bag(g: StreetPlay) { val e = g.set.errands
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text("₺%,d".format(e.money), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
            for (t in StreetTools.all) { val has = t.id in e.bag; val on = e.held == t.id; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (on) Color(0xFF1F7AE0) else card).clickable(enabled = has || e.money >= t.price) { g.ask { e.buy(t) } }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                MapGlyph(t.glyph, if (has || e.money >= t.price) Color.White else dim, 23.dp); Text(t.name, color = if (has || e.money >= t.price) Color.White else dim, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); if (!has) Text("₺${t.price}", color = if (e.money >= t.price) Color(0xFF7BE08A) else Color(0xFFFF8A80), fontSize = 13.sp, fontWeight = FontWeight.SemiBold) else if (on) PIcon("check", Color.White, 18.dp) } }
            for ((n, p) in e.things) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(card).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) { MapGlyph("work", dim, 19.dp); Text(n, color = Color.White, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); Text(p, color = dim, fontSize = 12.sp) } } }

    /** Where one may like to go when nothing is typed yet. */
    private val FAMED = listOf(Triple("Galata Kulesi", "İstanbul", 41.02505 to 28.97405), Triple("Sultanahmet", "İstanbul", 41.0062 to 28.9760), Triple("Dolmabahçe Sarayı", "İstanbul", 41.0394 to 28.9990), Triple("Haydarpaşa", "İstanbul", 40.9972 to 29.0190), Triple("Tour Eiffel", "Paris", 48.8566 to 2.2968), Triple("Times Square", "New York", 40.7580 to -73.9855), Triple("Piazza Navona", "Roma", 41.8990 to 12.4731), Triple("Shibuya", "Tokyo", 35.6595 to 139.7005), Triple("Tower Bridge", "London", 51.5067 to -.0754), Triple("Dam", "Amsterdam", 52.3731 to 4.8926))
}
