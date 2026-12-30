package com.umutk.pulse.extras.maps

import android.opengl.GLSurfaceView
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.umutk.pulse.PIcon
import androidx.compose.runtime.collectAsState
import com.umutk.pulse.extras.store.StoreInstaller
import com.umutk.pulse.extras.store.PackAssets
import com.umutk.pulse.PSlider
import com.umutk.pulse.PSwitch
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The street as a game: the real buildings, shops, roads and stops round the point (OpenStreetMap), walked and driven through.
 * A finger on the left opens a stick, any other turns the camera, a tap goes to that spot, door, car or stop. The town, its light and
 * its people are drawn from numbers with OpenGL ES 2 ([StreetPlay], [StreetWorld], [StreetShader]); there are no picture files.
 */
object StreetGame {
    private val glass = Color(0xD9101214); private val dim = Color(0xB3FFFFFF)

    /** Something of the game lies over its lower edge: the telephone, the wardrobe, a shop, a cupboard. Whatever stands round the game then makes room. */
    var covered by mutableStateOf(false); private set; /** The street could not be put up: the other pictures of it are offered on the screen, there is no telephone to choose them on. */ var broken by mutableStateOf(false); private set

    /** The street, once its surfaces are on the phone (they come by themselves the first time); without a connection it starts bare. */
    @Composable
    fun View(from: Pair<Double, Double>, turn: (String) -> Unit) = androidx.compose.runtime.CompositionLocalProvider(Ways provides turn) { Whole(from) }
    /** To the other pictures of the street ("google", "mapillary") or out to the Google Maps app ("open"); they stand on the telephone. */
    val Ways = androidx.compose.runtime.staticCompositionLocalOf<(String) -> Unit> { {} }
    @Composable
    private fun Whole(from: Pair<Double, Double>) {
        val app = LocalContext.current.applicationContext; var go by remember { mutableStateOf(PackAssets.ready(app, PackAssets.STREET)) }
        // the real places that were fetched are read before the street is put up, and again when one comes or goes
        val rev by StoreInstaller.rev.collectAsState(); var packs by remember { mutableIntStateOf(0) }; LaunchedEffect(rev) { val c = withContext(Dispatchers.IO) { StreetPacks.load(app) }; if (packs == 0 || c) packs++ }
        if (go && packs > 0) return Street(from, packs)
        val done by StoreInstaller.progress.collectAsState(); LaunchedEffect(Unit) { PackAssets.fetch(app, PackAssets.STREET); var n = 0; while (!PackAssets.ready(app, PackAssets.STREET) && n < 240 && StoreInstaller.errors.value[PackAssets.STREET] == null) { delay(500); if (StoreInstaller.progress.value[PackAssets.STREET] == null) n += 4 else n++ }; go = true }
        val p = done[PackAssets.STREET] ?: 0f; Opening(p, strait(from))
    }
    /** The opening: the sky of this hour and a town passing before it, from the first moment until the street itself stands there. */
    private fun strait(p: Pair<Double, Double>) = p.first in 40.75..41.35 && p.second in 28.4..29.6
    /** The picture while the town is built (see [StreetOpening]); only the wheel at the foot says how far it is. */
    @Composable
    private fun Opening(p: Float, bosphorus: Boolean = true) {
        val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }; var t by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(Unit) { val first = androidx.compose.runtime.withFrameNanos { it }; while (true) { androidx.compose.runtime.withFrameNanos { }; kotlinx.coroutines.delay(24); androidx.compose.runtime.withFrameNanos { t = (it - first) / 1e9f } } }
        val path = remember { androidx.compose.ui.graphics.Path() }
        Box(Modifier.fillMaxSize().background(Color(0xFF17224A))) {
            Canvas(Modifier.fillMaxSize()) { val d = this
                StreetOpening.draw(object : StreetOpening.Ink {
                    private fun lay(q: FloatArray, shut: Boolean) { path.rewind(); path.moveTo(q[0], q[1]); for (i in 1 until q.size / 2) path.lineTo(q[i * 2], q[i * 2 + 1]); if (shut) path.close() }
                    override fun fade(x0: Float, y0: Float, x1: Float, y1: Float, top: Int, bottom: Int) = d.drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(top), Color(bottom)), y0, y1), Offset(x0, y0), androidx.compose.ui.geometry.Size(x1 - x0, y1 - y0))
                    override fun poly(p: FloatArray, c: Int) { if (p.size == 8 && p[1] == p[3] && p[5] == p[7] && p[0] == p[6] && p[2] == p[4]) { if (p[4] > 0f && p[0] < d.size.width) d.drawRect(Color(c), Offset(p[0], p[1]), androidx.compose.ui.geometry.Size(p[4] - p[0], p[5] - p[1])) } else { lay(p, true); d.drawPath(path, Color(c)) } }
                    override fun disc(x: Float, y: Float, r: Float, c: Int) = d.drawCircle(Color(c), r, Offset(x, y))
                    override fun glow(x: Float, y: Float, r: Float, c: Int) { if (r > .5f && x + r > 0f && x - r < d.size.width) d.drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(c), Color(c and 0xffffff)), Offset(x, y), r), r, Offset(x, y)) }
                    override fun line(p: FloatArray, w: Float, c: Int) { if (p.size == 4) d.drawLine(Color(c), Offset(p[0], p[1]), Offset(p[2], p[3]), w, androidx.compose.ui.graphics.StrokeCap.Round) else { lay(p, false); d.drawPath(path, Color(c), style = Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)) } }
                }, size.width, size.height, t, hour, bosphorus) }
            val m = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).size(26.dp)
            if (p > 0f) CircularProgressIndicator({ p.coerceIn(0f, 1f) }, m, color = Color.White, strokeWidth = 2.5.dp) else CircularProgressIndicator(m, color = Color.White, strokeWidth = 2.5.dp) }
    }
    @Composable
    private fun Street(from: Pair<Double, Double>, packs: Int) {
        // the telephone can take one anywhere: the street then starts there
        var at by remember(from) { mutableStateOf(from) }; var phone by remember { mutableStateOf(false) }
        val ctx = LocalContext.current; val app = ctx.applicationContext
        val set = remember { StreetSet(app.getSharedPreferences("map3d", android.content.Context.MODE_PRIVATE)) }
        remember { StreetBoards.letters = { n -> LETTERS[n]?.let { androidx.core.content.res.ResourcesCompat.getFont(app, it) } }; 0 }
        val g = remember(at, packs) { StreetPlay(File(app.cacheDir, "maps").apply { mkdirs() }, at.first, at.second, set, { app.assets.open("map3d/lines.txt").bufferedReader().use { it.readText() } }) { name -> PackAssets.open(app, PackAssets.STREET, name).use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inScaled = false }) } } }
        remember(at) { StreetHeads.open = { runCatching { PackAssets.open(app, PackAssets.STREET, "heads.bin").use { it.readBytes() } }.getOrNull() }; StreetDoll.open = { runCatching { PackAssets.open(app, PackAssets.STREET, "dolls.bin").use { it.readBytes() } }.getOrNull() }; StreetScans.open = { runCatching { PackAssets.open(app, PackAssets.STREET, "scans.bin").use { it.readBytes() } }.getOrNull() }; StreetStock.start(app, at.first, at.second) }
        var gl by remember { mutableStateOf<GLSurfaceView?>(null) }; var shop by remember { mutableStateOf(false) }
        val owner = LocalLifecycleOwner.current
        DisposableEffect(owner, gl) {
            val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_PAUSE) gl?.onPause() else if (e == Lifecycle.Event.ON_RESUME) gl?.onResume() }
            owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
        }
        // a phone that grows warm is spared: less in the street, then half as many pictures
        val warm = remember(g) { intArrayOf(0, 0, 0) }
        // not every phone says how warm it is; its battery does
        LaunchedEffect(g) { while (true) { val t = runCatching { app.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0) }.getOrNull() ?: 0; warm[1] = if (t >= 450) 3 else if (t >= 425) 2 else if (t >= 395) 1 else 0; warm[2] = if (runCatching { app.getSystemService(android.os.PowerManager::class.java).isPowerSaveMode }.getOrDefault(false)) 1 else 0; g.heat = maxOf(warm[0], warm[1], warm[2]); delay(20_000) } }
        DisposableEffect(g) { if (android.os.Build.VERSION.SDK_INT < 29) onDispose { } else { val pm = app.getSystemService(android.os.PowerManager::class.java); val l = android.os.PowerManager.OnThermalStatusChangedListener { s -> warm[0] = s.coerceIn(0, 3); g.heat = maxOf(warm[0], warm[1], warm[2]) }; runCatching { pm.addThermalStatusListener(l) }; onDispose { runCatching { pm.removeThermalStatusListener(l) } } } }
        val airs = remember(g) { StreetAir(app).also { g.airs = it } }; DisposableEffect(airs) { onDispose { g.airs = null; airs.close() } }
        DisposableEffect(g) { onDispose { g.close(); StreetHorn.release(); StreetTools.release() } }
        // the weather there now, and the real buses of the lines that stop near by
        LaunchedEffect(g) { while (true) { runCatching { MapSky.at(at.first, at.second) }.getOrNull()?.let { n -> g.air = SWeather.of(n); g.warmth = n.warmth }; delay(600_000) } }
        LaunchedEffect(g) { withContext(Dispatchers.IO) { runCatching { SRidge.of(File(app.cacheDir, "maps"), at.first, at.second) }.getOrNull()?.let { g.hills = it } } }
        // the real aeroplanes over the place, only while the game is before one's eyes
        LaunchedEffect(g) { while (true) { if (!owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) { delay(3_000); continue }; withContext(Dispatchers.IO) { StreetPlanes.fetch(at.first, at.second) }?.let { g.fliers.got(it) }; delay(StreetPlanes.WAIT) } }
        LaunchedEffect(g) { if (!Tekulas.inArea(at.first, at.second)) { StreetBuses.follow(app, g, at.first, at.second, ::off); return@LaunchedEffect }
            var known = "-"; var ways: List<SLine> = emptyList()
            while (true) { val w = g.world
                if (w != null) withContext(Dispatchers.IO) { runCatching { Tekulas.init(app); val la = at.first + w.cy / g.ky; val lo = at.second + w.cx / g.kx
                    val near = Tekulas.linesAt(la, lo, 260.0).take(6).map { it.first }.distinctBy { it.id }
                    // the ways of these lines through the streets, so their buses drive them and stop where they really stop
                    val key = near.joinToString { "${it.id}" }; if (key != known) { val out = ArrayList<SLine>(); for (l in near) { val q = Tekulas.route(l) ?: continue; for (d in 0..1) { val t = q.dir(d); if (t.path.size < 3) continue
                                out += SLine("${l.id}|$d", l.short, t.stops.lastOrNull()?.name ?: t.label, FloatArray(t.path.size * 2) { i -> val p = t.path[i / 2]; if (i % 2 == 0) ((p[0] - at.second) * g.kx).toFloat() else ((p[1] - at.first) * g.ky).toFloat() }, FloatArray(t.stops.size * 2) { i -> val p = t.stops[i / 2]; if (i % 2 == 0) ((p.lon - at.second) * g.kx).toFloat() else ((p.lat - at.first) * g.ky).toFloat() }, t.stops.map { it.name }).also { it.board = out.size % 8 } } }
                        if (out.isNotEmpty() || near.isEmpty()) { known = key; ways = out; g.lines = out } }
                    val seen = HashSet<String>(); val out = ArrayList<SLive>()
                    for (l in near) { val code = Tekulas.detail(l)?.code ?: continue; for (v in Tekulas.live(code)) { if (LiveAge.old(v, System.currentTimeMillis()) || !seen.add(v.plate)) continue; val x = ((v.lon - at.second) * g.kx).toFloat(); val y = ((v.lat - at.first) * g.ky).toFloat(); val way = ways.filter { it.id.startsWith("${l.id}|") }.minByOrNull { off(it.p, x, y, if (v.known) v.heading else -1f) } ?: continue; out += SLive(v.plate, way.id, x, y) } }
                    g.live = out } }
                delay(if (w == null) 3_000 else 20_000) } }
        androidx.compose.runtime.SideEffect { broken = g.failed; covered = phone || shop || g.talk != null || g.closet > 0 || g.decor || g.opened != null || g.playing.isNotEmpty(); g.veiled = phone || shop || g.playing.isNotEmpty() }; DisposableEffect(Unit) { onDispose { covered = false } }
        var origin by remember { mutableStateOf<Offset?>(null) }; var knob by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            key(g) { AndroidView({ c -> GLSurfaceView(c).apply { setEGLContextClientVersion(2); setEGLConfigChooser(StreetWindow); preserveEGLContextOnPause = true; setRenderer(g); renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY; gl = this
                // the window has no more dots than the street is drawn with at its best; the screen itself makes it larger, for nothing
                addOnLayoutChangeListener { _, l, t, r, b, _, _, _, _ -> val s = minOf(r - l, b - t); val most = if (set.quality == 1) 720 else 1080; if (s > 0) { if (s > most) holder.setFixedSize((r - l) * most / s, (b - t) * most / s) else holder.setSizeFromLayout() } }
                // sixty pictures a second are wanted, on a screen of a hundred and twenty too: twice the work would only make the phone hot and then slow
                holder.addCallback(object : android.view.SurfaceHolder.Callback { override fun surfaceCreated(h: android.view.SurfaceHolder) { if (android.os.Build.VERSION.SDK_INT >= 30) { val tune = { runCatching { h.surface.setFrameRate(if (set.rate == 120) 120f else 60f, android.view.Surface.FRAME_RATE_COMPATIBILITY_DEFAULT) }; Unit }; tune(); g.retune = tune } }; override fun surfaceChanged(h: android.view.SurfaceHolder, f: Int, w: Int, i: Int) {}; override fun surfaceDestroyed(h: android.view.SurfaceHolder) {} }) } }, Modifier.fillMaxSize(), onRelease = { it.onPause() }) }
            Canvas(Modifier.fillMaxSize().pointerInput(g) {
                val reach = 58.dp.toPx(); val slop = 9.dp.toPx(); val turn = 118f / minOf(size.width, size.height)
                awaitEachGesture {
                    // each finger has its own work: one that lands on the left is the stick, any other one turns the camera; a short touch that stays put is a tap
                    val first = awaitFirstDown(); val base = HashMap<PointerId, Offset>(); val since = HashMap<PointerId, Long>(); val moved = HashSet<PointerId>(); var stick: PointerId? = null; var apart = 0f
                    base[first.id] = first.position; since[first.id] = first.uptimeMillis; if (g.closet == 0 && first.position.x < size.width * .45f) stick = first.id; first.consume()
                    while (true) { val e = awaitPointerEvent()
                        // from above, two fingers put down together bring the street nearer or push it away
                        val two = if (g.pinches && g.closet == 0) e.changes.filter { it.pressed } else emptyList()
                        if (apart > 0f || two.size == 2 && kotlin.math.abs((since[two[0].id] ?: two[0].uptimeMillis) - (since[two[1].id] ?: two[1].uptimeMillis)) < 220 && g.stickX == 0f && g.stickY == 0f) { if (two.size == 2) { val d = (two[0].position - two[1].position).getDistance().coerceAtLeast(1f); if (apart > 0f) { g.pinch(d / apart); g.turnX += ((two[0].position.x - two[0].previousPosition.x) + (two[1].position.x - two[1].previousPosition.x)) / 2 * turn }; apart = d; stick = null; origin = null; knob = Offset.Zero }
                            e.changes.forEach { it.consume() }; if (two.isEmpty()) { set.keep(); break }; continue }
                        for (c in e.changes) {
                            if (c.pressed && !c.previousPressed) { base[c.id] = c.position; since[c.id] = c.uptimeMillis; if (g.closet == 0 && stick == null && c.position.x < size.width * .45f) stick = c.id }
                            val b = base[c.id] ?: continue; if ((c.position - b).getDistance() > slop) moved += c.id
                            if (!c.pressed) { if (c.id == stick) { stick = null; origin = null; knob = Offset.Zero; g.stickX = 0f; g.stickY = 0f }
                                if (c.id !in moved && c.uptimeMillis - (since[c.id] ?: 0L) < 320) { val u = c.position.x / size.width; val v = c.position.y / size.height; g.ask { g.tap(u, v) } }; base.remove(c.id); moved.remove(c.id)
                            } else if (c.id == stick) { if (c.id in moved) { var v = (c.position - b) / reach; val l = v.getDistance(); if (l > 1f) { // the stick follows a finger that goes on past its edge
                                        if (l > 1.5f) base[c.id] = c.position - v / l * reach * 1.5f; v /= l }; origin = base[c.id]; knob = v; g.stickX = v.x; g.stickY = -v.y } }
                            else if (c.id in moved) { val m = c.position - c.previousPosition; g.turnX += m.x * turn; g.turnY -= m.y * turn * .8f }
                            c.consume() }
                        if (e.changes.none { it.pressed }) break }
                    origin = null; knob = Offset.Zero; g.stickX = 0f; g.stickY = 0f } }) {
                val o = origin ?: return@Canvas; val r = 58.dp.toPx()
                drawCircle(Color(0x12FFFFFF), r, o, style = Stroke(1.dp.toPx())); drawCircle(Color(0x24FFFFFF), 15.dp.toPx(), o + knob * r) }
            androidx.compose.animation.AnimatedVisibility(g.loading && !g.failed, Modifier.fillMaxSize(), enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)), exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(900)) + androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(900), targetScale = 1.25f)) { Opening(0f, strait(at)) }
            if (g.failed) Box(Modifier.align(Alignment.Center).size(56.dp).clip(CircleShape).background(glass).clickable { g.retry() }, contentAlignment = Alignment.Center) { PIcon("refresh", Color.White, 26.dp) }
            if (!g.loading && !g.failed && g.closet > 0) with(StreetCloset) { Mirror(g, set) } else if (g.decor) with(StreetFurnishUi) { Furnish(g) } else if (!g.loading && !g.failed && g.catching != null) g.catching?.let { m -> with(StreetCatchUi) { Catch(g, m) } } else if (!g.loading && !g.failed && set.story.line != null && !phone && !shop) with(StreetStoryUi) { Scene(g) } else if (!g.loading && !g.failed && g.talk != null && !phone && !shop) g.talk?.let { t -> key(t) { with(StreetPackUi) { Talk(g, t) } } } else if (!g.loading && !g.failed) { Hud(g, set, { phone = !phone }, { shop = true }); if (!phone && !g.indoors) with(StreetPackUi) { Near(at.first, at.second, app.getSharedPreferences("map3d", android.content.Context.MODE_PRIVATE)) } }
            with(StreetStoryUi) { Title(g) }
            g.sight?.let { s -> Sight(s) }; g.price?.let { s -> Price(s, g::grab) }
            g.lesson?.let { l -> if (g.closet == 0 && !g.loading) key(l) { with(StreetLessonUi) { Said(g, set, l) } } }
            // what was just found or caught, for a few seconds
            (g.caught.ifEmpty { g.egg?.let { e -> tr(e.en, e.tr) } ?: "" }).takeIf { it.isNotEmpty() }?.let { n -> Text(n, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 62.dp, start = 122.dp, end = 74.dp).clip(RoundedCornerShape(16.dp)).background(glass).padding(horizontal = 13.dp, vertical = 7.dp)) }
            g.stop?.let { s -> key(s) { Board(g, s, at) } }
            if (shop && g.indoors) with(StreetBuy) { Counter(g) { shop = false } } else if (shop) shop = false
            g.spin?.let { p -> if (!g.loading) with(StreetCatchUi) { Spin(g, p) { g.spin = null } } }
            if (g.teller) with(StreetTellerUi) { Machine(set.errands) { g.teller = false } }
            if (g.playing.startsWith("imp")) StreetArcadeUi.Hunt(g.playing.drop(3)) { g.playing = "" } else if (g.playing.isNotEmpty()) StreetArcadeUi.Shelf(g.playing == "cards") { g.playing = "" }
            g.opened?.let { p -> if (!g.loading) key(p) { with(StreetUseUi) { Inside(g, p) } } }
            if (phone && !g.loading) with(StreetPhone) { Phone(g, at, { la, lo -> at = la to lo }, { phone = false }) }
        }
    }

    /** How badly a line's way fits a bus: metres off it, and more when it drives the other way. */
    private fun off(p: FloatArray, x: Float, y: Float, head: Float): Float { var b = 1e9f; for (i in 0 until p.size / 2 - 1) { var d = StreetShapes.dist(x, y, p[i * 2], p[i * 2 + 1], p[i * 2 + 2], p[i * 2 + 3]); if (d > b) continue; if (head >= 0f) { val h = Math.toDegrees(kotlin.math.atan2(p[i * 2 + 2] - p[i * 2], p[i * 2 + 3] - p[i * 2 + 1]).toDouble()).toFloat(); if (kotlin.math.abs(StreetShapes.turn(h, head)) > 90f) d += 40f }; if (d < b) b = d }; return b }
    @Composable private fun Round(size: Int = 50, on: () -> Unit, c: @Composable () -> Unit) = Box(Modifier.size(size.dp).clip(CircleShape).background(glass).clickable(onClick = on), contentAlignment = Alignment.Center) { c() }

    /** Over the thing on the shelf: its name, its price below. */
    @Composable private fun Price(s: SPrice, on: () -> Unit) = androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) { val w = maxWidth; val h = maxHeight; val wide = 168.dp
        Box(Modifier.align(Alignment.TopStart).padding(start = (w * s.u - wide / 2).coerceIn(4.dp, (w - wide - 4.dp).coerceAtLeast(4.dp)), top = (h * s.v - 62.dp).coerceIn(4.dp, (h - 60.dp).coerceAtLeast(4.dp))).size(wide, 56.dp), contentAlignment = Alignment.BottomCenter) {
            Row(Modifier.clip(RoundedCornerShape(16.dp)).background(glass).clickable(onClick = on).padding(start = 9.dp, end = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (s.sign.isNotEmpty()) MapGlyph(s.sign, Color.White, 19.dp)
                Column { Text(s.name, color = Color.White, fontSize = if (s.price.isEmpty()) 13.sp else 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); if (s.price.isNotEmpty()) Text(s.price, color = Color(0xFF7BE08A), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1) } } } }

    /** What the aeroplane one looks at is: a thin mark round it, its flight, how high and how fast. */
    @Composable private fun Sight(s: SSight) = androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) { val w = maxWidth; val h = maxHeight; val left = s.u > .6f
        Canvas(Modifier.fillMaxSize()) { val c = Offset(s.u * size.width, s.v * size.height); val r = 21.dp.toPx(); for (i in 0..3) drawArc(Color(0xD9FFFFFF), 25f + i * 90f, 40f, false, Offset(c.x - r, c.y - r), androidx.compose.ui.geometry.Size(r * 2, r * 2), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round)) }
        Row(Modifier.align(Alignment.TopStart).padding(start = (w * s.u + (if (left) (-176).dp else 30.dp)).coerceIn(4.dp, (w - 60.dp).coerceAtLeast(4.dp)), top = (h * s.v - 20.dp).coerceIn(4.dp, (h - 50.dp).coerceAtLeast(4.dp))).clip(RoundedCornerShape(13.dp)).background(glass).padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { MapGlyph("plane", Color.White, 18.dp)
            Column { Text(s.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1); Text("${"%,d".format(s.metres / 10 * 10)} m   ${s.kmh} km/h", color = dim, fontSize = 11.sp, maxLines = 1) } } }

    @Composable private fun BoxScope.Hud(g: StreetPlay, set: StreetSet, phone: () -> Unit, shop: () -> Unit) {
        // what the shop sells comes a moment after one is in it
        val wares by androidx.compose.runtime.produceState(false, g.indoors) { while (g.indoors) { value = StreetMarket.stock.keys.any { it in StreetMarket.here }; kotlinx.coroutines.delay(600) }; value = false }
        // ---- the street's name, the hour, the settings
        Column(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 12.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { if (!g.indoors) { Radar(g); StreetThrillUi.Purse(g) }; StreetStoryUi.Aim(g)
            if (g.driving || g.riding || g.rolling) Row(Modifier.clip(RoundedCornerShape(16.dp)).background(glass).padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.Bottom) { Text("${g.kmh}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text(" km/h", color = dim, fontSize = 11.sp, modifier = Modifier.padding(bottom = 3.dp)) } }
        if (!g.indoors) with(StreetThrillUi) { Over(g) }; if (!g.driving && !g.riding) with(StreetStoryUi) { Passing(g) }
        if (g.place.isNotEmpty() && (g.indoors || !StreetThrillUi.busy(g))) Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 14.dp, start = 122.dp, end = 74.dp).clip(RoundedCornerShape(18.dp)).background(glass).padding(horizontal = 13.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            MapGlyph(glyph(g.kind), Color.White, 17.dp); Text(g.place, color = Color.White, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Column(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 12.dp, top = 62.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) { 
            if (g.indoors && wares) Round(44, shop) { MapGlyph("work", Color.White, 21.dp) }
            if (g.mine) Round(44, { g.ask { g.furnish(true) } }) { MapGlyph("sofa", Color.White, 23.dp) }
            if (g.dresser) Round(44, { g.dressUp(true) }) { MapGlyph("hanger", Color.White, 22.dp) } }
        // ---- aboard: the line's stops, the next one lit
        if ((g.riding || g.driving) && g.routeNames.isNotEmpty()) {
            var all by remember { mutableStateOf(false) }
            val names = g.routeNames; val at = g.routeAt.coerceIn(0, names.lastIndex)
            Column(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 12.dp, bottom = 16.dp).widthIn(max = 230.dp).heightIn(max = 300.dp).clip(RoundedCornerShape(18.dp)).background(glass).clickable { all = !all }.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (i in if (all) names.indices else at..minOf(names.lastIndex, at + 2)) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(if (i == at) 10.dp else 6.dp).clip(CircleShape).background(if (i == at) Color(0xFFFFC83D) else if (i < at) dim.copy(alpha = .35f) else Color.White))
                    Text(names[i], color = if (i == at) Color.White else dim, fontSize = if (i == at) 13.5.sp else 12.sp, fontWeight = if (i == at) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        // ---- the channel or the station that was switched to, for a moment
        (g.airs as? StreetAir)?.let { airs -> var on by remember { mutableStateOf(false) }; LaunchedEffect(airs.turns) { if (airs.turns > 0) { on = true; delay(2_600); on = false } }
            if (on) Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp).clip(RoundedCornerShape(18.dp)).background(glass).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { PIcon(if (airs.tv) "video" else "music", Color.White, 18.dp); Text(airs.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
        // ---- what can be done here
        Column(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(11.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            var pick by remember(g.floorNow) { mutableStateOf(false) }
            if (g.lift != 0 && g.floors > 2) { if (pick) Column(Modifier.heightIn(max = 260.dp).clip(RoundedCornerShape(22.dp)).background(glass).verticalScroll(rememberScrollState()).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) { for (n in g.floors - 1 downTo 0) Box(Modifier.size(42.dp).clip(CircleShape).background(if (n == g.floorNow) Color.White else Color.Transparent).clickable { pick = false; g.ask { g.rideTo(n) } }, contentAlignment = Alignment.Center) { Text(g.storeyName(n), color = if (n == g.floorNow) Color(0xFF15181B) else Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) } }
                Round(on = { pick = !pick }) { Text(g.storeyName(g.floorNow), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) } }
            if (g.lift and 1 != 0) Round(on = { g.ask { g.ride(true) } }) { PIcon("up", Color.White, 23.dp) }; if (g.lift and 2 != 0) Round(on = { g.ask { g.ride(false) } }) { PIcon("down", Color.White, 23.dp) }
            if (g.driving) Box { Box(Modifier.offset(x = (-70).dp)) { StreetThrillUi.Boost(g) }; Box(Modifier.size(58.dp).clip(CircleShape).background(glass).pointerInput(g) { awaitEachGesture { awaitFirstDown().consume(); g.brake = true; do { val e = awaitPointerEvent(); e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed }); g.brake = false } }, contentAlignment = Alignment.Center) { PIcon("stop", Color(0xFFFF6B5E), 26.dp) } }
            if (g.flying) Round(on = { g.ask { g.touchdown() } }) { PIcon("down", Color.White, 23.dp) }
            if (!g.driving && g.lift == 0 && !g.riding) Round(54, { g.ask { g.jump() } }) { MapGlyph("jump", Color.White, 28.dp) }
            // dancing: the eight ways as little figures, the one that goes on is white; the button itself ends it
            if (!g.driving && !g.riding && g.lift == 0) { var moves by remember { mutableStateOf(false) }; var now by remember { mutableIntStateOf(-1) }; var floor by remember { mutableStateOf(false) }; LaunchedEffect(moves) { while (true) { now = g.groove; floor = g.dancing; if (!floor && now < 0) moves = false; kotlinx.coroutines.delay(300) } }
                if (floor || now >= 0) Box { if (moves) Column(Modifier.offset(x = (-112).dp).clip(RoundedCornerShape(24.dp)).background(glass).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { for (r in 0 until 4) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { for (k in r * 2..r * 2 + 1) Box(Modifier.size(46.dp).clip(CircleShape).background(if (now == k) Color.White else Color.Transparent).clickable { val on = now != k; now = if (on) k else -1; g.ask { g.dance(if (on) k else -1) } }, contentAlignment = Alignment.Center) { MapGlyph("dance$k", if (now == k) Color(0xFF15181B) else Color.White, 28.dp) } } }
                    Round(54, { if (now >= 0) { now = -1; moves = false; g.ask { g.dance(-1) } } else moves = !moves }) { if (now >= 0) PIcon("stop", Color(0xFFFFD27A), 25.dp) else MapGlyph("dance", Color.White, 28.dp) } } }
            if (g.riding && g.kind != "bus" && g.kind != "ferry" && !g.indoors) Round(54, { g.ask { g.hatch() } }) { PIcon("up", Color.White, 25.dp) }
            if (g.driving) Round(54, { g.ask { g.station() } }) { PIcon("music", if (g.airs?.radio == true) Color(0xFFFFD27A) else Color.White, 25.dp) }
            if (g.riding || g.driving) Round(54, { g.honk() }) { PIcon("volume", Color.White, 25.dp) }
            else if (set.bus && !g.indoors && g.act2 != "hail") {
                // the tour: the lines that run here are offered, so that one knows which bus one gets on and where it goes
                var lineList by remember { mutableStateOf(false) }
                val lines = g.life.boards.distinct()
                if (lineList && lines.isNotEmpty()) Column(Modifier.widthIn(max = 250.dp).heightIn(max = 260.dp).clip(RoundedCornerShape(22.dp)).background(glass).verticalScroll(rememberScrollState()).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for ((label, toward) in lines) Row(Modifier.clip(RoundedCornerShape(14.dp)).clickable { lineList = false; g.ask { if (!g.tourOn(label, toward)) g.tour() } }.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LineBadge(label, "bus"); Text(toward, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                Round(54, { if (lines.isEmpty()) g.ask { g.tour() } else lineList = !lineList }) { MapGlyph("bus", Color.White, 26.dp) }
            }
            Round(54, phone) { PIcon("phone", Color.White, 25.dp) }
            if (g.riding && g.kind == "bus") Round(54, { g.ask { g.takeWheel() } }) { MapGlyph("car", Color.White, 26.dp) }
            if (g.act2.isNotEmpty()) Round(54, { g.ask { g.use2() } }) { when (g.act2) { "hail" -> MapGlyph("bus", Color.White, 26.dp); "stand" -> MapGlyph("walk", Color.White, 27.dp); "hold" -> PIcon("extract", Color.White, 25.dp); "lamp" -> PIcon("light", Color.White, 25.dp); "tv" -> PIcon("video", Color.White, 25.dp); "play" -> PIcon("games", Color.White, 26.dp); "imp" -> PIcon("paw", Color(0xFFFFC83D), 27.dp); "spin" -> PIcon("refresh", Color(0xFF6CC0FF), 26.dp); "talk" -> PIcon("chat", Color.White, 25.dp); "tune" -> PIcon("music", Color.White, 25.dp); "reel" -> PIcon("close", Color.White, 23.dp); "park" -> MapGlyph("walk", Color.White, 27.dp); else -> PIcon("down", Color.White, 24.dp) } }
            if (g.act.isNotEmpty()) Box(Modifier.size(66.dp).clip(CircleShape).background(Color.White).clickable { g.ask { g.use() } }, contentAlignment = Alignment.Center) { val ink = Color(0xFF15181B)
                when (g.act) { "in", "out", "inside" -> MapGlyph("door", ink, 30.dp); "car" -> MapGlyph("car", ink, 30.dp); "ride" -> MapGlyph("kick", ink, 30.dp); "crane" -> MapGlyph("crane", ink, 30.dp); "bank" -> PIcon("coin", ink, 28.dp); "lower" -> PIcon("down", ink, 28.dp); "hoist" -> PIcon("up", ink, 28.dp); "leave", "stand", "off" -> MapGlyph("walk", ink, 30.dp); "ring" -> PIcon("bell", ink, 28.dp); "stop", "board" -> MapGlyph("bus", ink, 30.dp); "sleep" -> MapGlyph("hotel", ink, 31.dp); "fish" -> MapGlyph("fish", ink, 32.dp); "strum" -> PIcon("music", ink, 28.dp); "zoom" -> PIcon("search", ink, 28.dp); "pull", "rise" -> PIcon("up", ink, 28.dp); else -> PIcon("down", ink, 28.dp) } } }
    }
    private fun glyph(k: String) = when (k) { "restaurant" -> "food"; "cafe" -> "cafe"; "market", "shop" -> "market"; "pharmacy" -> "pharmacy"; "hotel" -> "hotel"; "hospital" -> "hospital"; "home" -> "home"; "" -> "road"; "bus" -> "bus"; "ferry" -> "ferry"; "crane" -> "crane"; else -> "city" }

    /** The town from above as a picture, [half] metres each way round [x], [y], [s] dots to the metre. */
    private class Sheet(val of: SWorld, val x: Float, val y: Float, val half: Float, val s: Float, val image: androidx.compose.ui.graphics.ImageBitmap)
    /** Drawn once and aside: the little map only turns it and moves it along, instead of drawing every house and road ten times a second. */
    private fun sheet(w: SWorld, x: Float, y: Float, half: Float, s: Float): Sheet { val n = (half * 2 * s).toInt().coerceIn(16, 2400); val k = n / (half * 2); val b = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val p = android.graphics.Path(); val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG); val line = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE; strokeCap = android.graphics.Paint.Cap.ROUND }
        fun u(q: Float): Float { return (q - x + half) * k }
        fun v(q: Float): Float { return (half - q + y) * k }
        fun area(a: FloatArray, col: Int) { p.reset(); for (i in 0 until a.size / 2) if (i == 0) p.moveTo(u(a[0]), v(a[1])) else p.lineTo(u(a[i * 2]), v(a[i * 2 + 1])); p.close(); fill.color = col; c.drawPath(p, fill) }
        fun way(a: FloatArray, wide: Float, col: Int) { line.color = col; line.strokeWidth = wide * k; for (i in 0 until a.size / 2 - 1) { val x0 = a[i * 2]; val y0 = a[i * 2 + 1]; val x1 = a[i * 2 + 2]; val y1 = a[i * 2 + 3]; if (minOf(x0, x1) - x > half + wide || x - maxOf(x0, x1) > half + wide || minOf(y0, y1) - y > half + wide || y - maxOf(y0, y1) > half + wide) continue; c.drawLine(u(x0), v(y0), u(x1), v(y1), line) } }
        // the land: lawns, fields and woods, so that it is not empty where no road runs
        w.soil?.let { q -> val st = 6f; fill.isAntiAlias = false; var gy = kotlin.math.floor((y - half) / st) * st; while (gy < y + half) { var gx = kotlin.math.floor((x - half) / st) * st; while (gx < x + half) { val t = when (q.at(gx + 3f, gy + 3f)) { G.NONE -> 0; G.WOOD -> 0xFF20402B; G.LAWN, G.MEADOW -> 0xFF2F4A33; G.WHEAT, G.STUBBLE, G.SUN, G.RAPE -> 0xFF55502F; G.PLOUGH, G.ROWS -> 0xFF463A2D; else -> 0xFF374A32 }.toInt(); if (t != 0) { fill.color = t; c.drawRect(u(gx), v(gy + st), u(gx + st) + 1f, v(gy) + 1f, fill) }; gx += st }; gy += st }; fill.isAntiAlias = true }
        for (r in w.water) area(r, 0xFF2A6F97.toInt()); for (r in w.isles) area(r, 0xFF1B2024.toInt()); for (q in w.canals) way(q.p, q.w, 0xFF3C8DBB.toInt())
        for (q in w.buildings) if (q.x1 > x - half && q.x0 < x + half && q.y1 > y - half && q.y0 < y + half) area(q.p, if (q.kind == "home") 0xFF3A4249.toInt() else 0xFF55606A.toInt())
        for (r in w.roads) way(r.p, if (r.cars) r.w else 1.6f, if (r.cars) 0xFF9AA5AE.toInt() else 0xFF6E7A70.toInt())
        return Sheet(w, x, y, half, k, b.asImageBitmap()) }
    /** The town from above, turned the way one looks: streets, houses, stops, buses. */
    @Composable private fun Radar(g: StreetPlay) { val p = remember { Path() }
        // a touch makes the little map large and shows much more of the town
        var big by remember { mutableStateOf(false) }; var sheet by remember { mutableStateOf<Sheet?>(null) }; val dots = with(androidx.compose.ui.platform.LocalDensity.current) { if (big) 320.dp.toPx() / 420f else 104.dp.toPx() / 150f }
        LaunchedEffect(big, dots) { val half = (if (big) 210f else 75f) * 1.42f + 40f; var old: Sheet? = null; while (true) { val w = g.world; val o = old; val x = g.x; val y = g.y; if (w != null && (o == null || o.of !== w || kotlin.math.abs(x - o.x) > 18f || kotlin.math.abs(y - o.y) > 18f)) { val n = withContext(Dispatchers.Default) { runCatching { sheet(w, x, y, half, dots) }.getOrNull() }; if (n != null) { old = n; sheet = n } }; delay(250) } }
        Canvas(Modifier.size(if (big) 320.dp else 104.dp).clip(if (big) RoundedCornerShape(28.dp) else CircleShape).background(Color(0xE61B2024)).clickable { big = !big }) { g.tick; val w = g.world ?: return@Canvas; val s = size.width / if (big) 420f else 150f; val c = Offset(size.width / 2, size.height / 2)
            rotate(-g.yaw) { fun o(x: Float, y: Float) = Offset(c.x + (x - g.x) * s, c.y - (y - g.y) * s)
                sheet?.let { q -> val at = o(q.x - q.half, q.y + q.half); withTransform({ translate(at.x, at.y); scale(s / q.s, s / q.s, Offset.Zero) }) { drawImage(q.image) } }
                // the way of the race, the places that dare one, the others on the road
                val th = g.set.thrill; if (th.on) { val run = th.now; run?.route?.let { r -> for (i in 0 until r.x.size - 1) if (r.s[i + 1] > run.s) drawLine(StreetThrillUi.colour(run.of.kind), o(r.x[i], r.y[i]), o(r.x[i + 1], r.y[i + 1]), 3.2.dp.toPx(), StrokeCap.Round) }
                    if (run == null) for (d in th.dares) { val q = o(d.x, d.y); drawCircle(Color.White, 4.6.dp.toPx(), q); drawCircle(StreetThrillUi.colour(d.kind), 3.5.dp.toPx(), q) } else for (q in run.rivals) drawCircle(Color.White, 3.2.dp.toPx(), o(q.car.x, q.car.y))
                    if (big && run == null) for (q in th.gold) drawCircle(Color(0xFFFFC83D), 2.2.dp.toPx(), o(q.x, q.y))
                    if (th.stars > 0) for (q in g.life.cars.toTypedArray()) if (q != null && q.tag == "police") drawCircle(if (System.currentTimeMillis() / 260 % 2 == 0L) Color(0xFFFF4238) else Color(0xFF3F7DFF), 4.4.dp.toPx(), o(q.x, q.y)) }
                if (g.set.imps) for (q in StreetCatch.posts) { val a = o(q.x, q.y); val k = 4.2.dp.toPx(); rotate(45f, a) { drawRect(Color.White, Offset(a.x - k, a.y - k), androidx.compose.ui.geometry.Size(k * 2, k * 2)); val i = k * .74f; drawRect(if (StreetCatch.open(q)) Color(0xFF39A8FF) else Color(0xFF8A7BB8), Offset(a.x - i, a.y - i), androidx.compose.ui.geometry.Size(i * 2, i * 2)) } }
                for (q in StreetImps.out) drawCircle(Color(0xFFFFE25A), 3.4.dp.toPx(), o(q.x, q.y))
                for (q in w.stops) drawCircle(Color(0xFF49A6FF), 3.4.dp.toPx(), o(q.x, q.y)); if (big) for (q in g.hire.left + w.hires) drawCircle(Color(0xFF35C98A), 3.2.dp.toPx(), o(q[0], q[1])); for (q in g.life.cars.toTypedArray()) if (q != null && q.tag == "live") drawCircle(Color(0xFFFFC83D), 3.8.dp.toPx(), o(q.x, q.y)) }
            // where one is wanted: on the edge when it is farther off than the little map shows
            (g.hire.want ?: g.set.thrill.target() ?: g.set.story.target(g) ?: g.set.errands.target(g))?.let { t -> val a = Math.toRadians(-g.yaw.toDouble()); var dx = (t[0] - g.x) * s; var dy = -(t[1] - g.y) * s; val l = hypot(dx, dy); val m = size.width / 2 - 7.dp.toPx(); if (l > m) { dx *= m / l; dy *= m / l }; val q = Offset(c.x + (dx * kotlin.math.cos(a) - dy * kotlin.math.sin(a)).toFloat(), c.y + (dx * kotlin.math.sin(a) + dy * kotlin.math.cos(a)).toFloat()); drawCircle(Color.White, 5.4.dp.toPx(), q); drawCircle(Color(0xFFFF7A1A), 4.dp.toPx(), q) }
            p.reset(); val r = 6.5.dp.toPx(); p.moveTo(c.x, c.y - r); p.lineTo(c.x + r * .72f, c.y + r * .8f); p.lineTo(c.x, c.y + r * .4f); p.lineTo(c.x - r * .72f, c.y + r * .8f); p.close(); drawPath(p, Color.White); if (!big) drawCircle(Color(0x66FFFFFF), size.width / 2 - 1.dp.toPx(), c, style = Stroke(1.5.dp.toPx())) } }

    /** What one line shows once it is opened. */
    private class Line(val toward: String, val next: List<String>, val stops: List<String>)
    /** The stop's own board: the lines, what is coming, and for an opened line its way and its next departures. */
    @Composable private fun BoxScope.Board(g: StreetPlay, s: SStop, at: Pair<Double, Double>) { val ctx = LocalContext.current.applicationContext; val lat = at.first + s.y / g.ky; val lon = at.second + s.x / g.kx
        var lines by remember { mutableStateOf<List<Tekulas.TLine>?>(null) }; var coming by remember { mutableStateOf<List<StopArrivals.Coming>?>(null) }; var open by remember { mutableStateOf<Tekulas.TLine?>(null) }; var more by remember { mutableStateOf<Line?>(null) }
        LaunchedEffect(s) { lines = withContext(Dispatchers.IO) { runCatching { if (Tekulas.inArea(lat, lon)) { Tekulas.init(ctx); Tekulas.linesAt(lat, lon, 110.0).map { it.first }.distinctBy { it.id } } else emptyList() }.getOrDefault(emptyList()) }; while (true) { coming = runCatching { StopArrivals.at(ctx, lat, lon) }.getOrNull() ?: coming ?: emptyList(); delay(20_000) } }
        LaunchedEffect(open) { more = null; val l = open ?: return@LaunchedEffect; more = withContext(Dispatchers.IO) { runCatching { val r = Tekulas.route(l) ?: return@runCatching null
            // the direction that stops here
            fun near(d: Tekulas.TDir): Double { return d.stops.minOfOrNull { Tekulas.m(lat, lon, it.lat, it.lon) } ?: 1e9 }; val i = if (near(r.go) <= near(r.back)) 0 else 1; val d = r.dir(i); val k = d.stops.indices.minByOrNull { Tekulas.m(lat, lon, d.stops[it].lat, d.stops[it].lon) } ?: 0; Line(d.label, Tekulas.nextTimes(Tekulas.detail(l), i, 5), d.stops.drop(k).map { it.name }) }.getOrNull() } }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 12.dp).padding(bottom = 22.dp).widthIn(max = 460.dp).fillMaxWidth().heightIn(max = 380.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xF2101214)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false) } }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF0FB5B8)), contentAlignment = Alignment.Center) { MapGlyph("bus", Color.White, 22.dp) }
                Text(s.name.ifBlank { tr("Bus stop", "Otobüs durağı") }, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); Box(Modifier.size(34.dp).clip(CircleShape).clickable { g.stop = null }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 19.dp) } }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) { val c = coming; val l = lines
                if (c == null || l == null) CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp).align(Alignment.CenterHorizontally), color = Color.White, strokeWidth = 2.dp)
                else { c.forEach { x -> val line = l.firstOrNull { it.short == x.line }; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = line != null) { open = if (open === line) null else line }.padding(vertical = 7.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LineBadge(x.line, line?.kind ?: "bus", tekirdag = line != null); Text(x.toward, color = Color.White, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.End) { Text(if (x.minutes <= 0) tr("now", "geliyor") else tr("${x.minutes} min", "${x.minutes} dk"), color = Color(0xFF7CE38B), fontSize = 14.sp, fontWeight = FontWeight.Bold); Text(tr("${x.stops} stops", "${x.stops} durak"), color = dim, fontSize = 11.sp) } } }
                    l.forEach { q -> val on = open === q; Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) Color(0x1FFFFFFF) else Color.Transparent).clickable { open = if (on) null else q }.padding(vertical = 7.dp, horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { LineBadge(q.short, q.kind, tekirdag = true); Text(q.name, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); PIcon(if (on) "up" else "down", dim, 15.dp) }
                        if (on) more?.let { m -> if (m.next.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { MapGlyph("clock", dim, 16.dp); Text(m.next.joinToString("   "), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
                            m.stops.take(24).forEachIndexed { i, n -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.padding(start = 6.dp)) { Box(Modifier.size(if (i == 0) 10.dp else 7.dp).clip(CircleShape).background(if (i == 0) Color(0xFF49A6FF) else dim)); Text(n, color = if (i == 0) Color.White else dim, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } } } } }
                    if (c.isEmpty() && l.isEmpty()) Text(tr("No live buses for this stop", "Bu durak için canlı otobüs yok"), color = dim, fontSize = 13.sp) } } }
    }

    /** The letters of the boards in the street. */
    private val LETTERS = mapOf("inter" to com.umutk.pulse.R.font.inter_regular, "montserrat" to com.umutk.pulse.R.font.sb_montserrat, "barlow" to com.umutk.pulse.R.font.sb_barlow, "saira" to com.umutk.pulse.R.font.sb_saira, "rubik" to com.umutk.pulse.R.font.sb_rubik, "numans" to com.umutk.pulse.R.font.sb_numans, "russo" to com.umutk.pulse.R.font.punk_russo_one, "economica" to com.umutk.pulse.R.font.sb_economica, "antonio" to com.umutk.pulse.R.font.sb_antonio, "bebas" to com.umutk.pulse.R.font.bebasneue_regular, "juliett" to com.umutk.pulse.R.font.sb_juliett, "bodoni" to com.umutk.pulse.R.font.sb_bodoni_moda, "playfair" to com.umutk.pulse.R.font.sb_playfair_display, "dmserif" to com.umutk.pulse.R.font.sb_dm_serif_display, "newsreader" to com.umutk.pulse.R.font.newsreader_regular, "montagu" to com.umutk.pulse.R.font.sb_montagu_slab, "besley" to com.umutk.pulse.R.font.sb_besley, "pacifico" to com.umutk.pulse.R.font.pacifico_regular, "lobster" to com.umutk.pulse.R.font.lobster_regular, "edu" to com.umutk.pulse.R.font.sb_edu_sa_beginner, "righteous" to com.umutk.pulse.R.font.righteous_regular, "lilita" to com.umutk.pulse.R.font.sb_lilita, "neonderthaw" to com.umutk.pulse.R.font.sb_neonderthaw, "jersey" to com.umutk.pulse.R.font.sb_jersey10, "press" to com.umutk.pulse.R.font.pressstart2p_regular, "kode" to com.umutk.pulse.R.font.sb_kode_mono, "league" to com.umutk.pulse.R.font.sb_league_gothic, "hachicro" to com.umutk.pulse.R.font.sb_hachicro)
    /** The settings, a page of the telephone. */
    @Composable internal fun Options(g: StreetPlay, set: StreetSet) { var n by remember { mutableFloatStateOf(0f) }; fun touch() { n += 1f }
        DisposableEffect(Unit) { onDispose { set.keep() } }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { n
            @Composable fun head(icon: @Composable () -> Unit, name: String, value: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { icon(); Text(name, color = Color.White, fontSize = 14.5.sp, modifier = Modifier.weight(1f)); Text(value, color = dim, fontSize = 13.sp) }
            @Composable fun slide(icon: @Composable () -> Unit, name: String, value: String, v: Float, r: ClosedFloatingPointRange<Float>, on: (Float) -> Unit) = Column { head(icon, name, value); PSlider(v, { on(it); touch() }, r) { set.keep() } }
            @Composable fun pick(items: List<Pair<Int, @Composable (Color) -> Unit>>, now: Int, on: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { items.forEach { (i, d) -> Box(Modifier.weight(1f).heightIn(min = 42.dp).clip(RoundedCornerShape(13.dp)).background(if (now == i) Color.White else Color(0x1AFFFFFF)).clickable { on(i); set.keep(); touch() }, contentAlignment = Alignment.Center) { d(if (now == i) Color.Black else Color.White) } } }
            val h = if (set.hour >= 0) set.hour else g.hourNow
            val own = if (set.hour < -1.5f) 0 else if (set.hour < 0) 1 else 2
            head({ MapGlyph("sun", Color.White, 21.dp) }, tr("Light", "Işık"), when (own) { 0 -> tr("Sunset", "Gün batımı"); 1 -> tr("Real time", "Gerçek saat"); else -> "%02d:%02d".format(h.toInt(), (h % 1 * 60).toInt()) })
            pick(listOf(0 to { c -> Dusk(c) }, 1 to { c -> MapGlyph("clock", c, 20.dp) }, 2 to { c -> MapGlyph(if (h in 6f..19f) "sun" else "moon", c, 20.dp) }), own) { set.hour = when (it) { 0 -> -2f; 1 -> -1f; else -> h } }
            if (own == 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (i in -1..4) Box(Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(11.dp)).background(if (i < 0) androidx.compose.ui.graphics.Brush.horizontalGradient(EVES.map { it.second }) else androidx.compose.ui.graphics.Brush.verticalGradient(listOf(EVES[i].first, EVES[i].second))).border(2.dp, if (set.mood == i) Color.White else Color.Transparent, RoundedCornerShape(11.dp)).clickable { set.mood = i; set.keep(); touch() }, contentAlignment = Alignment.Center) { if (i < 0) PIcon("shuffle", Color.Black, 17.dp) } }
            if (own == 2) slide({ MapGlyph("clock", Color.White, 21.dp) }, tr("Time", "Saat"), "%02d:%02d".format(h.toInt(), (h % 1 * 60).toInt()), h, 0f..23.98f) { set.hour = it }
            head({ MapGlyph("cloud", Color.White, 21.dp) }, tr("Weather", "Hava"), when (set.sky) { -1 -> if (own == 0) tr("Clear", "Açık") else tr("Now", "Şu an"); 0 -> tr("Clear", "Açık"); 1 -> tr("Cloudy", "Bulutlu"); 2 -> tr("Rain", "Yağmur"); 3 -> tr("Snow", "Kar"); 4 -> tr("Fog", "Sis"); -3 -> tr("Changing", "Değişken"); else -> tr("Storm", "Fırtına") })
            pick(listOf(-1 to { c -> MapGlyph("clock", c, 20.dp) }, 0 to { c -> MapGlyph("sun", c, 20.dp) }, 1 to { c -> MapGlyph("cloud", c, 20.dp) }, 2 to { c -> MapGlyph("rain", c, 20.dp) }, 3 to { c -> Snow(c) }, 4 to { c -> MapGlyph("air", c, 20.dp) }, 5 to { c -> PIcon("bolt", c, 20.dp) }, -3 to { c -> PIcon("shuffle", c, 18.dp) }), set.sky) { set.sky = it }
            slide({ MapGlyph("walk", Color.White, 21.dp) }, tr("Walking speed", "Yürüme hızı"), "%.1f×".format(set.speed), set.speed, .5f..3f) { set.speed = it }
            slide({ PIcon("touch", Color.White, 20.dp) }, tr("Camera speed", "Kamera hızı"), "%.1f×".format(set.look), set.look, .3f..2.5f) { set.look = it }
            slide({ PIcon("scale", Color.White, 20.dp) }, tr("Eye height", "Göz yüksekliği"), "%.2f m".format(set.eye), set.eye, 1.1f..2.2f) { set.eye = it }
            slide({ PIcon("zoomIn", Color.White, 20.dp) }, tr("Field of view", "Görüş açısı"), "${set.fov.toInt()}°", set.fov, 45f..85f) { set.fov = it }
            if (set.iso) slide({ PIcon("layers", Color.White, 20.dp) }, tr("Distance from above", "İzometrik uzaklık"), "%.1f×".format(set.isoFar), set.isoFar, .5f..2.8f) { set.isoFar = it }
            slide({ PIcon("eyeOn", Color.White, 20.dp) }, tr("View distance", "Görüş mesafesi"), "${set.far.toInt()} m", set.far, 150f..3000f) { set.far = Math.round(it / 25f) * 25f }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { MapGlyph("bus", Color.White, 20.dp); Text(tr("Bus button", "Otobüs düğmesi"), color = Color.White, fontSize = 14.5.sp, modifier = Modifier.weight(1f)); PSwitch(set.bus, { on -> set.bus = on; set.keep(); touch() }) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { PIcon("paw", Color.White, 20.dp); Text(tr("Imps in the street", "Sokakta yumurcaklar"), color = Color.White, fontSize = 14.5.sp, modifier = Modifier.weight(1f)); PSwitch(set.imps, { on -> set.imps = on; set.keep(); touch() }) }
            slide({ PIcon("volume", Color.White, 20.dp) }, tr("Sound", "Ses"), "${(set.sound * 100).toInt()}%", set.sound, 0f..1f) { set.sound = it }
            slide({ MapGlyph("car", Color.White, 21.dp) }, tr("Crowd", "Kalabalık"), "%.1f×".format(set.crowd), set.crowd, 0f..2f) { set.crowd = it }
            val folk = listOf(tr("Old", "Eski"), tr("New", "Yeni"), tr("Mixed", "Karışık")); head({ PIcon("person", Color.White, 20.dp) }, tr("People", "İnsanlar"), folk[set.folk])
            pick(folk.mapIndexed { i, n -> i to { c -> Text(n, color = c, fontSize = 13.sp, maxLines = 1) } }, set.folk) { set.people(it) }
            head({ PIcon("settings", Color.White, 20.dp) }, tr("Picture", "Görüntü"), when (set.quality) { 1 -> tr("Light", "Hafif"); 2 -> tr("Full", "Tam"); else -> tr("Automatic", "Otomatik") })
            pick(listOf(0 to { c -> Text(tr("Auto", "Oto"), color = c, fontSize = 13.sp) }, 1 to { c -> Text(tr("Light", "Hafif"), color = c, fontSize = 13.sp) }, 2 to { c -> Text(tr("Full", "Tam"), color = c, fontSize = 13.sp) }), set.quality) { set.quality = it }
            head({ PIcon("speed", Color.White, 20.dp) }, tr("Frame rate", "Kare hızı"), if (set.rate == 0) tr("Automatic", "Otomatik") else "${set.rate} fps")
            pick(listOf(0, 30, 60, 120).map { n -> n to { c -> Text(if (n == 0) tr("Auto", "Oto") else "$n", color = c, fontSize = 13.sp) } }, set.rate) { set.rate = it; g.retune?.invoke() }
            val tones = listOf(tr("Natural", "Doğal"), tr("Film", "Film"), tr("Warm", "Sıcak"), tr("Vivid", "Canlı"), tr("Drawn", "Çizgi")); head({ PIcon("image", Color.White, 20.dp) }, tr("Style", "Tarz"), tones[set.tone])
            pick(tones.mapIndexed { i, n -> i to { c -> Text(n, color = c, fontSize = 12.sp, maxLines = 1) } }, set.tone) { set.tone = it }
            val views = listOf(tr("Behind", "Arkadan"), tr("Own eyes", "Gözünden"), tr("From above", "İzometrik")); val seen = if (set.iso) 2 else if (set.first) 1 else 0; head({ PIcon("camera", Color.White, 20.dp) }, tr("View", "Görünüm"), views[seen])
            pick(views.mapIndexed { i, n -> i to { c -> Text(n, color = c, fontSize = 12.5.sp, maxLines = 1) } }, seen) { set.view(it) }
        }
    }
    private val EVES = listOf(Color(0xFF6F8FC9) to Color(0xFFF7C66B), Color(0xFF6A74B0) to Color(0xFFFF9A3D), Color(0xFF6A4E8E) to Color(0xFFFF5A3A), Color(0xFF8E86D6) to Color(0xFFFF9FB0), Color(0xFF4A469A) to Color(0xFFE08AC0))
    /** The sun half under the horizon. */
    @Composable private fun Dusk(c: Color) = Canvas(Modifier.size(20.dp)) { val w = 1.6.dp.toPx(); val u = size.width; drawLine(c, Offset(u * .06f, u * .74f), Offset(u * .94f, u * .74f), w, StrokeCap.Round); drawArc(c, 180f, 180f, false, Offset(u * .27f, u * .46f), androidx.compose.ui.geometry.Size(u * .46f, u * .5f), style = androidx.compose.ui.graphics.drawscope.Stroke(w)); for (a in listOf(-60f, 0f, 60f)) rotate(a, Offset(u / 2, u * .7f)) { drawLine(c, Offset(u / 2, u * .12f), Offset(u / 2, u * .27f), w, StrokeCap.Round) }; drawLine(c, Offset(u * .28f, u * .92f), Offset(u * .72f, u * .92f), w, StrokeCap.Round) }
    @Composable private fun Snow(c: Color) = Canvas(Modifier.size(20.dp)) { for (i in 0 until 3) rotate(i * 60f) { drawLine(c, Offset(size.width / 2, size.height * .08f), Offset(size.width / 2, size.height * .92f), 1.6.dp.toPx(), StrokeCap.Round); for (e in listOf(-1f, 1f)) for (s in listOf(-1f, 1f)) drawLine(c, Offset(size.width / 2, size.height * (.5f + s * .26f)), Offset(size.width * (.5f + e * .15f), size.height * (.5f + s * .4f)), 1.6.dp.toPx(), StrokeCap.Round) } }
}

/** The window the finished picture is laid on: neither depth nor smoothing of its own, for the street is drawn and smoothed on a picture apart, and four dots kept for each one here only cost time. */
private object StreetWindow : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: javax.microedition.khronos.egl.EGL10, display: javax.microedition.khronos.egl.EGLDisplay): javax.microedition.khronos.egl.EGLConfig {
        val all = arrayOfNulls<javax.microedition.khronos.egl.EGLConfig>(64); val n = IntArray(1); val v = IntArray(1); val e = javax.microedition.khronos.egl.EGL10.EGL_NONE
        val want = intArrayOf(javax.microedition.khronos.egl.EGL10.EGL_RED_SIZE, 8, javax.microedition.khronos.egl.EGL10.EGL_GREEN_SIZE, 8, javax.microedition.khronos.egl.EGL10.EGL_BLUE_SIZE, 8, javax.microedition.khronos.egl.EGL10.EGL_RENDERABLE_TYPE, 4, e)
        if (!egl.eglChooseConfig(display, want, all, all.size, n) || n[0] < 1) throw IllegalStateException("no picture to draw on")
        fun of(c: javax.microedition.khronos.egl.EGLConfig, k: Int) = if (egl.eglGetConfigAttrib(display, c, k, v)) v[0] else 0
        // the lightest of them: few bits a dot, no depth, no stencil, one sample
        return all.take(n[0]).filterNotNull().minByOrNull { of(it, javax.microedition.khronos.egl.EGL10.EGL_SAMPLES) * 1000 + of(it, javax.microedition.khronos.egl.EGL10.EGL_DEPTH_SIZE) + of(it, javax.microedition.khronos.egl.EGL10.EGL_STENCIL_SIZE) + of(it, javax.microedition.khronos.egl.EGL10.EGL_RED_SIZE) * 100 + of(it, javax.microedition.khronos.egl.EGL10.EGL_ALPHA_SIZE) }!!
    }
}
