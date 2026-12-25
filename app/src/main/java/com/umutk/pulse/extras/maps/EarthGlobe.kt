package com.umutk.pulse.extras.maps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Handler
import android.os.HandlerThread
import android.view.TextureView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.tr
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Earth as a ball, for a map that is zoomed out so far that a flat one makes no sense any more (Maps and the weather map). It looks at [lat], [lon]; [r] is
 * its radius in dp. A flat map of the same scale turns into it without a jump: [enter] takes the map's zoom, [zoom] gives it back.
 *
 * [worldDp] is the width of the flat map's whole world at zoom 0, in dp (512 for MapLibre, 256 for the weather map).
 */
@Stable
class GlobeState(private val worldDp: Double) {
    /** Out among the planets. */
    internal val space = SpaceState()
    /** Fingers are on the ball: it leads and the flat map under it comes after. */
    internal var held = false
    var on by mutableStateOf(false); internal set
    var lat by mutableDoubleStateOf(0.0); var lon by mutableDoubleStateOf(0.0); var r by mutableDoubleStateOf(170.0)
    private fun size(z: Double, at: Double) = worldDp * 2.0.pow(z) / (2 * PI * cos(Math.toRadians(at.coerceIn(-75.0, 75.0))))
    fun zoom(): Double = ln(r * 2 * PI * cos(Math.toRadians(lat.coerceIn(-75.0, 75.0))) / worldDp) / ln(2.0)
    /** The flat map moved to [z]: past [TO] the ball comes over it. While the same fingers go on with the map, only its scale is followed. */
    fun follow(at: Double, l: Double, z: Double) {
        if (held || space.on) return
        val s = size(z, at)
        if (s < TO) { lat = at.coerceIn(-85.0, 85.0); lon = l; r = s.coerceAtLeast(MIN); on = true } else on = false
    }
    fun leave() { on = false; space.on = false }
    /** Between [FROM] and [TO] the ball fades over the flat map, which has the same place and the same size there. */
    companion object { const val FROM = 400.0; const val TO = 560.0; const val MIN = 150.0; const val MAX = 2.0e6 }
}

/** Where the sun stands above the Earth: latitude and longitude in radians. */
private fun sunAt(now: Long = System.currentTimeMillis()): Pair<Double, Double> {
    val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = now }
    val day = c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.HOUR_OF_DAY) / 24.0; val h = c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60.0
    val b = 2 * PI * (day - 81) / 364; val eq = (9.87 * sin(2 * b) - 7.53 * cos(b) - 1.5 * sin(b)) / 60
    return Math.toRadians(23.44) * sin(2 * PI * (day - 80.5) / 365.25) to Math.toRadians((12 - h - eq) * 15)
}

/**
 * Draws [g] and lets the fingers turn it and zoom it; zoomed in past the ball, [onMap] gets the place and the zoom for the flat map. [live] puts the clouds the
 * satellites photographed yesterday on it (weather); [mark] is a place to show.
 */
@Composable
fun EarthGlobe(g: GlobeState, live: Boolean, mark: Pair<Double, Double>? = null, onMap: (Double, Double, Double) -> Unit) {
    if (!g.on) return
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val text = rememberTextMeasurer(cacheSize = 64)
    val view = remember { GlobeView(ctx) }
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    var glide by remember { mutableStateOf<Job?>(null) }
    fun back() { onMap(g.lat, g.lon, g.zoom()); g.leave() }
    var ready by remember { mutableStateOf(false) }
    val sp = g.space
    fun move(at: Offset, pan: Offset, k: Float, w: Float, h: Float) {
        if (sp.on) { sp.move(((at.x - w / 2) / density).toDouble(), ((at.y - h / 2) / density).toDouble(), (pan.x / density).toDouble(), (pan.y / density).toDouble(), k.toDouble(), w / density)
            // close to the Earth again: it is the globe
            if (sp.at == SpaceState.EARTH) { g.lat = sp.lat; g.lon = sp.lon; g.r = sp.size(SpaceState.EARTH); if (g.r > GlobeState.MIN) sp.on = false }
            return }
        g.r = (g.r * k).coerceAtMost(GlobeState.MAX)
        val turn = Math.toDegrees(1.0 / (g.r * density))
        g.lon = wrap(g.lon - pan.x * turn / cos(Math.toRadians(g.lat)).coerceAtLeast(.2)); g.lat = (g.lat + pan.y * turn).coerceIn(-85.0, 85.0)
        // out past the smallest ball the other planets come; in past the biggest the flat map goes on under the same fingers
        if (g.r < GlobeState.MIN) sp.from(g.r, g.lat, g.lon) else if (g.r > GlobeState.FROM) onMap(g.lat, g.lon, g.zoom())
    }
    LaunchedEffect(Unit) {
        view.show(withContext(Dispatchers.IO) { EarthPictures.own(ctx) }); delay(60); ready = true
        withContext(Dispatchers.IO) { EarthPictures.day(ctx) }?.let { view.day(it) }
        if (live) withContext(Dispatchers.IO) { EarthPictures.now(ctx) }?.let { view.now(it) }
    }
    val sun = remember { sunAt() }
    val turkish = tr("en", "tr") == "tr"
    val names = remember(turkish) { val to = Locale(if (turkish) "tr" else "en"); LANDS.split(' ').map { l -> val f = l.split(','); Land(Locale("", f[0]).getDisplayCountry(to), f[1].toDouble(), f[2].toDouble(), f[3].toInt()) } }
    androidx.activity.compose.BackHandler(sp.on) { glide?.cancel(); glide = scope.launch { sp.fly(SpaceState.EARTH); g.lat = sp.lat; g.lon = sp.lon; g.r = sp.size(SpaceState.EARTH); sp.on = false } }
    val shown = if (sp.on || g.r <= GlobeState.FROM) 1f else (1 - (g.r - GlobeState.FROM) / (GlobeState.TO - GlobeState.FROM)).coerceIn(0.0, 1.0).toFloat().let { it * it * (3 - 2 * it) }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (ready) shown else 0f }
        // as long as a finger is down the ball keeps them, even when the flat map has taken over: one pinch goes all the way
        .pointerInput(g) { awaitEachGesture { awaitFirstDown(false, androidx.compose.ui.input.pointer.PointerEventPass.Initial); g.held = true
            try { do { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final) } while (e.changes.any { it.pressed }) } finally { g.held = false; if (g.r > GlobeState.FROM && !sp.on) back() } } }
        .pointerInput(g) {
            var last = 0L; var vx = 0f; var vy = 0f
            detectTransformGestures { at, pan, k, _ ->
                glide?.cancel()
                move(at, pan, k, size.width.toFloat(), size.height.toFloat())
                val t = System.nanoTime(); val dt = ((t - last) / 1e9f).coerceIn(.004f, .1f); last = t; vx = pan.x / dt; vy = pan.y / dt
                // it goes on turning a little when it is let go
                if (g.r < GlobeState.FROM) glide = scope.launch { delay(40); var a = vx.coerceIn(-9000f, 9000f); var b = vy.coerceIn(-9000f, 9000f)
                    while (isActive && a * a + b * b > 900f) { delay(16); move(Offset.Zero, Offset(a * .016f, b * .016f), 1f, size.width.toFloat(), size.height.toFloat()); a *= .94f; b *= .94f } }
            }
        }
        .pointerInput(g) { detectTapGestures(onTap = { p ->
            // among the planets: the first touch tells about one, the next goes there
            if (sp.on) { val i = sp.hit((p.x - size.width / 2f) / density, (p.y - size.height / 2f) / density)
                if (i >= 0 && i == sp.told && sp.size(i) < 90) { glide?.cancel(); glide = scope.launch { sp.fly(i) } } else sp.told = i }
        }, onDoubleTap = { p ->
            val c = Offset(size.width / 2f, size.height / 2f); glide?.cancel()
            if (sp.on) { val i = sp.hit((p.x - c.x) / density, (p.y - c.y) / density); if (i >= 0) { sp.told = i; glide = scope.launch { sp.fly(i) } } }
            else {
            // to the place under the finger
            val at = place(((p.x - c.x) / (g.r * density)).toFloat(), ((c.y - p.y) / (g.r * density)).toFloat(), g.lat, g.lon)
            glide = scope.launch { val r0 = g.r; val a0 = g.lat; val o0 = g.lon; val dl = at?.let { wrap(it.second - o0) } ?: 0.0; val da = (at?.first ?: a0) - a0; g.held = true
                try { for (i in 1..30) { val k = i / 30.0; val e = k * k * (3 - 2 * k); g.r = r0 * ((GlobeState.TO + 4) / r0).pow(e); g.lat = a0 + da * e; g.lon = wrap(o0 + dl * e); if (g.r > GlobeState.FROM) onMap(g.lat, g.lon, g.zoom()); delay(16) } } finally { g.held = false }
                back() } }
        }) }) {
        AndroidView({ view }, Modifier.fillMaxSize(), update = { it.look(g.lat, g.lon, (g.r * density).toFloat(), sun.first, sun.second, live) })
        if (!sp.on) Canvas(Modifier.fillMaxSize()) {
            val r = (g.r * density).toFloat(); val c = Offset(size.width / 2, size.height / 2)
            fun at(la: Double, lo: Double): Offset? { val a = Math.toRadians(la); val o = Math.toRadians(lo - g.lon); val t = Math.toRadians(g.lat)
                val z = sin(t) * sin(a) + cos(t) * cos(a) * cos(o); if (z < .28) return null
                return Offset(c.x + (cos(a) * sin(o) * r).toFloat(), c.y - ((cos(t) * sin(a) - sin(t) * cos(a) * cos(o)) * r).toFloat()) }
            val taken = ArrayList<androidx.compose.ui.geometry.Rect>()
            val rank = if (g.r < 150) 1 else if (g.r < 260) 2 else 3
            names.forEach { l -> if (l.rank > rank) return@forEach
                val p = at(l.lat, l.lon) ?: return@forEach
                val m = text.measure(l.name, TextStyle(Color.White.copy(alpha = .92f), if (l.rank == 1) 12.sp else 10.5.sp, FontWeight.Medium, shadow = Shadow(Color.Black, Offset(0f, 1f), 6f)))
                val o = Offset(p.x - m.size.width / 2f, p.y - m.size.height / 2f); val box = androidx.compose.ui.geometry.Rect(o.x - 6, o.y - 3, o.x + m.size.width + 6, o.y + m.size.height + 3)
                if (box.left < 0 || box.right > size.width || taken.any { it.overlaps(box) }) return@forEach
                taken += box; drawText(m, topLeft = o) }
            mark?.let { at(it.first, it.second) }?.let { p -> drawCircle(Color.White, 6.5.dp.toPx(), p); drawCircle(Color(0xFF1A73E8), 4.8.dp.toPx(), p) }
        }
        if (sp.on) SpaceSky(sp) { i -> glide?.cancel(); glide = scope.launch { sp.fly(i); if (i == SpaceState.EARTH) { g.lat = sp.lat; g.lon = sp.lon; g.r = sp.size(i); sp.on = false } } }
    }
}

private class Land(val name: String, val lat: Double, val lon: Double, val rank: Int)
private fun wrap(l: Double) = ((l + 180) % 360 + 360) % 360 - 180
/** The place at ([x], [y]) of the ball (its radius is 1), null beside it. */
private fun place(x: Float, y: Float, lat: Double, lon: Double): Pair<Double, Double>? {
    val q = x * x + y * y; if (q >= 1f) return null
    val z = sqrt(1.0 - q); val t = Math.toRadians(lat); val my = y * cos(t) + z * sin(t); val mz = z * cos(t) - y * sin(t)
    return Math.toDegrees(asin(my.coerceIn(-1.0, 1.0))) to wrap(Math.toDegrees(atan2(x.toDouble(), mz)) + lon)
}

/** Countries by code, with a point in their middle and how early they are named. */
private const val LANDS = "TR,39,35,1 US,39.5,-98,1 CA,57,-106,1 BR,-10,-53,1 RU,61,95,1 CN,35.5,103,1 IN,22,79,1 AU,-25,134,1 SA,24,45,1 DZ,28,3,1 GL,73,-41,1 AR,-35,-65,1 ZA,-30,24,1 KZ,48,67,1 ID,-2,113,1 MX,24,-102,1 " +
    "EG,26.5,29.5,2 LY,27,17,2 IR,32.5,54,2 FR,46.6,2.4,2 ES,40,-3.5,2 DE,51,10.3,2 UA,49,31.5,2 SE,63,16,2 GB,53.5,-1.8,2 IT,42.8,12.6,2 PL,52,19.3,2 JP,36.5,138.5,2 MN,46.8,103,2 PK,29.5,69,2 SD,15.5,30,2 ET,8.8,39.5,2 NG,9.5,8,2 CD,-3,23.5,2 " +
    "AO,-12.3,17.5,2 NA,-22,17,2 MG,-19.5,46.7,2 TD,15.5,18.7,2 NE,17.5,9.5,2 ML,18,-2,2 MA,31.8,-6.5,2 KE,.5,38,2 TZ,-6.3,34.8,2 PE,-9.5,-75,2 CO,3.8,-73,2 BO,-16.7,-64.7,2 CL,-31,-71,2 VE,7,-66,2 TH,15.5,101,2 PH,12,122.5,2 NZ,-42,172.5,2 PG,-6.5,144,2 IS,65,-18.6,2 FI,64,26.5,2 NO,61.3,9,2 " +
    "IQ,33,43.5,3 SY,35,38.5,3 GR,39.3,22,3 BG,42.7,25.3,3 RO,45.8,25,3 GE,42.1,43.6,3 AZ,40.4,47.8,3 PT,39.6,-8.1,3 IE,53.2,-8,3 AT,47.5,14.4,3 HU,47.1,19.4,3 RS,44,20.8,3 BY,53.5,28,3 LT,55.3,23.9,3 LV,56.9,25,3 EE,58.7,25.6,3 CZ,49.8,15.5,3 CH,46.8,8.2,3 " +
    "JO,31.2,36.5,3 YE,15.6,47.6,3 OM,21,57,3 AE,23.7,54.3,3 AF,33.8,66,3 UZ,41.7,63.5,3 TM,39.2,59.3,3 KG,41.5,74.7,3 TJ,38.6,71,3 NP,28.3,84,3 BD,24,90.2,3 MM,21,96.3,3 VN,16,107.5,3 MY,4,102,3 KR,36.4,127.9,3 KP,40.2,127,3 LK,7.6,80.7,3 " +
    "TN,34,9.6,3 MR,20.3,-10.4,3 SN,14.5,-14.5,3 CI,7.6,-5.6,3 GH,7.9,-1.2,3 CM,5.7,12.7,3 CF,6.6,20.5,3 SS,7.3,30.2,3 SO,5.5,46,3 UG,1.3,32.4,3 ZM,-13.5,27.8,3 ZW,-19,29.8,3 MZ,-17.5,36,3 BW,-22.2,23.8,3 GA,-.7,11.8,3 " +
    "CU,21.6,-79,3 GT,15.6,-90.3,3 NI,12.9,-85,3 PA,8.5,-80,3 EC,-1.4,-78.4,3 PY,-23.3,-58.4,3 UY,-32.8,-56,3 GY,4.8,-58.9,3 DO,18.9,-70.5,3"

/** The Earth's pictures: a small one in the app, NASA's sharp one and yesterday's clouds (GIBS, public domain, no key), both kept on the phone. */
internal object EarthPictures {
    private const val FROM = "https://gibs.earthdata.nasa.gov/wms/epsg4326/best/wms.cgi?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetMap&SRS=EPSG:4326&BBOX=-180,-90,180,90&STYLES=&FORMAT=image/jpeg&LAYERS="
    private fun asset(c: Context, n: String): Bitmap = c.assets.open("space/$n.webp").use { BitmapFactory.decodeStream(it) }!!
    private var kept: java.lang.ref.SoftReference<Pair<Bitmap, Bitmap>>? = null
    fun own(c: Context): Pair<Bitmap, Bitmap>? = kept?.get() ?: runCatching { asset(c, "earth_day") to asset(c, "earth_aux") }.getOrNull()?.also { kept = java.lang.ref.SoftReference(it) }
    private fun dir(c: Context) = File(c.cacheDir, "globe").apply { mkdirs() }
    fun day(c: Context): Bitmap? { val low = (c.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).isLowRamDevice
        return get(File(dir(c), "day.jpg"), FROM + "BlueMarble_ShadedRelief_Bathymetry&WIDTH=4096&HEIGHT=2048", if (low) 2 else 1) }
    fun now(c: Context): Bitmap? {
        val f = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        // a day is whole a few hours after it ended
        val d = f.format(java.util.Date(System.currentTimeMillis() - 30 * 3600_000L)); val to = File(dir(c), "now-$d.jpg")
        dir(c).listFiles()?.forEach { if (it.name.startsWith("now-") && it != to) it.delete() }
        return get(to, FROM + "VIIRS_NOAA20_CorrectedReflectance_TrueColor&TIME=$d&WIDTH=2048&HEIGHT=1024", 1)
    }
    private fun get(f: File, url: String, sample: Int): Bitmap? = runCatching {
        if (!f.isFile) { val t = File(f.path + ".part"); val con = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            try { con.connectTimeout = 15000; con.readTimeout = 40000; if (con.responseCode != 200 || con.contentType?.startsWith("image/") != true) return null
                con.inputStream.use { i -> t.outputStream().use { i.copyTo(it) } } } finally { con.disconnect() }
            t.renameTo(f) }
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.RGB_565 }) ?: run { f.delete(); null }
    }.getOrNull()
}

/** The ball itself: one shader over the whole view, drawn only when something changed. */
internal class GlobeView(c: Context, private val code: String = BALL) : TextureView(c), TextureView.SurfaceTextureListener {
    private var gl: Handler? = null; private var thread: HandlerThread? = null
    private var dpy = EGL14.EGL_NO_DISPLAY; private var ectx = EGL14.EGL_NO_CONTEXT; private var surf = EGL14.EGL_NO_SURFACE
    private var prog = 0; private val tex = IntArray(3); private var w = 1; private var h = 1
    private var own: Pair<Bitmap, Bitmap>? = null; private var sharp: Bitmap? = null; private var clouds: Bitmap? = null; @Volatile private var hasNow = false
    /** The planets instead of the one ball: where each is, its light and how it is turned, four, three and two numbers each. */
    class Sky(val at: FloatArray, val light: FloatArray, val turn: FloatArray, val x: Float, val y: Float)
    @Volatile private var sky: Sky? = null
    fun sky(s: Sky) { sky = s; ask() }
    private class Look(val lat: Float, val lon: Float, val r: Float, val sx: Float, val sy: Float, val sz: Float, val amb: Float)
    @Volatile private var at: Look? = null; private val draw = Runnable { frame() }
    init { surfaceTextureListener = this; isOpaque = true }

    fun look(lat: Double, lon: Double, r: Float, sunLat: Double, sunLon: Double, live: Boolean) {
        at = Look(Math.toRadians(lat).toFloat(), Math.toRadians(lon).toFloat(), r, (cos(sunLat) * sin(sunLon)).toFloat(), sin(sunLat).toFloat(), (cos(sunLat) * cos(sunLon)).toFloat(), if (live) .2f else .34f); ask()
    }
    private fun ask() { gl?.let { it.removeCallbacks(draw); it.post(draw) } }
    fun show(p: Pair<Bitmap, Bitmap>?) { own = p ?: return; gl?.post { put(0, sharp ?: p.first); put(1, p.second); put(2, clouds ?: p.first); frame() } }
    fun day(b: Bitmap) { sharp = b; gl?.post { put(0, b); frame() } }
    fun now(b: Bitmap) { clouds = b; hasNow = true; gl?.post { put(2, b); frame() } }

    private fun put(i: Int, b: Bitmap) {
        if (prog == 0) return
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + i); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[i])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, b, 0)
    }
    private fun start(s: SurfaceTexture) {
        dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); EGL14.eglInitialize(dpy, IntArray(1), 0, IntArray(1), 0)
        val cfg = arrayOfNulls<android.opengl.EGLConfig>(1)
        EGL14.eglChooseConfig(dpy, intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_NONE), 0, cfg, 0, 1, IntArray(1), 0)
        ectx = EGL14.eglCreateContext(dpy, cfg[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        surf = EGL14.eglCreateWindowSurface(dpy, cfg[0], s, intArrayOf(EGL14.EGL_NONE), 0)
        if (!EGL14.eglMakeCurrent(dpy, surf, surf, ectx)) return
        fun sh(t: Int, src: String) = GLES20.glCreateShader(t).also { GLES20.glShaderSource(it, src); GLES20.glCompileShader(it) }
        prog = GLES20.glCreateProgram(); GLES20.glAttachShader(prog, sh(GLES20.GL_VERTEX_SHADER, "attribute vec2 a; void main() { gl_Position = vec4(a, 0., 1.); }")); GLES20.glAttachShader(prog, sh(GLES20.GL_FRAGMENT_SHADER, code))
        GLES20.glBindAttribLocation(prog, 0, "a"); GLES20.glLinkProgram(prog); GLES20.glUseProgram(prog)
        val q = java.nio.ByteBuffer.allocateDirect(24).order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer().apply { put(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f)); position(0) }
        GLES20.glEnableVertexAttribArray(0); GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, q)
        GLES20.glGenTextures(3, tex, 0); listOf("uDay", "uAux", "uNow").forEachIndexed { i, n -> GLES20.glUniform1i(GLES20.glGetUniformLocation(prog, n), i) }
        own?.let { put(0, sharp ?: it.first); put(1, it.second); put(2, clouds ?: it.first) }
    }
    private fun frame() {
        if (prog == 0 || own == null) return
        fun u(n: String) = GLES20.glGetUniformLocation(prog, n)
        GLES20.glViewport(0, 0, w, h)
        sky?.let { GLES20.glUniform2f(u("uC"), w / 2f, h / 2f); GLES20.glUniform2f(u("uAt"), it.x, it.y); GLES20.glUniform4fv(u("uB"), 10, it.at, 0); GLES20.glUniform3fv(u("uL"), 10, it.light, 0); GLES20.glUniform2fv(u("uT"), 10, it.turn, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3); EGL14.eglSwapBuffers(dpy, surf); return }
        val l = at ?: return
        GLES20.glUniform2f(u("uC"), w / 2f, h / 2f); GLES20.glUniform1f(u("uR"), l.r); GLES20.glUniform2f(u("uAt"), l.lat, l.lon); GLES20.glUniform3f(u("uSun"), l.sx, l.sy, l.sz)
        GLES20.glUniform1f(u("uAmb"), l.amb); GLES20.glUniform1f(u("uLive"), if (hasNow) 1f else 0f); GLES20.glUniform1f(u("uA"), 1f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3); EGL14.eglSwapBuffers(dpy, surf)
    }
    override fun onSurfaceTextureAvailable(s: SurfaceTexture, width: Int, height: Int) { w = width; h = height
        thread = HandlerThread("globe").also { it.start(); gl = Handler(it.looper) }; gl?.post { runCatching { start(s) }; frame() } }
    override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, width: Int, height: Int) { w = width; h = height; ask() }
    override fun onSurfaceTextureUpdated(s: SurfaceTexture) {}
    override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean {
        val t = thread; gl?.removeCallbacks(draw)
        gl?.post { runCatching { EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); EGL14.eglDestroySurface(dpy, surf); EGL14.eglDestroyContext(dpy, ectx) }; prog = 0; s.release(); t?.quitSafely() }
        gl = null; thread = null; return false
    }
}

private const val BALL = """precision highp float;
uniform vec2 uC; uniform float uR; uniform vec2 uAt; uniform vec3 uSun; uniform float uAmb; uniform float uLive; uniform float uA;
uniform sampler2D uDay; uniform sampler2D uAux; uniform sampler2D uNow;
float h(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
void main() {
  vec2 p = (gl_FragCoord.xy - uC) / uR; float q = dot(p, p); float d = sqrt(q); float e = 1.5 / uR;
  float cl = cos(uAt.x), sl = sin(uAt.x);
  // the sky: stars that turn with the globe, and the haze of the air about it
  vec3 c = vec3(0.); vec2 g = gl_FragCoord.xy / 34. + vec2(uAt.y, -uAt.x) * 9.; vec2 id = floor(g); float s = h(id);
  if (s > .82) { vec2 o = fract(g) - .2 - .6 * vec2(h(id + 7.), h(id + 13.)); c = vec3(.75, .84, 1.) * smoothstep(.075 * s, 0., length(o)) * (s - .8) * 4.5; }
  vec3 vs = vec3(uSun.x * cos(uAt.y) - uSun.z * sin(uAt.y), 0., uSun.x * sin(uAt.y) + uSun.z * cos(uAt.y)); vs = vec3(vs.x, uSun.y * cl - vs.z * sl, uSun.y * sl + vs.z * cl);
  if (d > 1. - e) { float a = max(d - 1., 0.); float w = .35 + .65 * smoothstep(-.7, .6, dot(p / d, vs.xy) + vs.z * .4); c += (vec3(.30, .62, 1.) * exp(-a * 26.) * .85 + vec3(.12, .32, .85) * exp(-a * 7.) * .28) * w; }
  if (d < 1. + e) {
    float z = sqrt(max(1. - q, 0.)); vec3 n = vec3(p, z);
    // the eye's axes to the Earth's: tipped by the latitude, turned by the longitude
    vec3 m = vec3(n.x, n.y * cl + n.z * sl, n.z * cl - n.y * sl);
    float lon = atan(m.x, m.z) + uAt.y; vec2 t = vec2(lon / 6.2831853 + .5, .5 - asin(clamp(m.y, -1., 1.)) / 3.1415927);
    vec3 b = texture2D(uDay, t).rgb; vec3 x = texture2D(uAux, t).rgb;
    float sea = smoothstep(.02, .14, b.b - b.r); b = pow(b, vec3(.86)) * 1.12;
    float l = dot(n, vs); float day = smoothstep(-.12, .22, l);
    vec3 v = texture2D(uNow, t).rgb; float lo = min(v.r, min(v.g, v.b)); float seen = smoothstep(.2, .36, cos(asin(clamp(m.y, -1., 1.)) - asin(uSun.y))) * uLive;
    // the day's own clouds where the satellite saw daylight, drawn ones elsewhere
    float k = mix(x.g * .75, smoothstep(.30, .85, lo) * .92, seen);
    vec3 hv = normalize(vs + vec3(0., 0., 1.)); b += sea * (1. - k) * pow(max(dot(n, hv), 0.), 60.) * .45 * day;
    b = mix(b, vec3(.96, .98, 1.), k);
    vec3 lit = b * mix(uAmb, .42 + .66 * clamp(l * 1.3, 0., 1.), day) * mix(vec3(.62, .76, 1.12), vec3(1.), day);
    lit += vec3(1., .78, .42) * smoothstep(.17, .55, x.r) * (1. - day) * (1. - k * .7) * 1.1;
    float r = pow(1. - z, 3.2); lit = mix(lit, vec3(.42, .70, 1.), r * (.22 + .6 * day));
    c = mix(c, lit, 1. - smoothstep(1. - e, 1. + e, d));
  }
  gl_FragColor = vec4(c * uA, uA);
}
"""
