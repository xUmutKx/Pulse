package com.umutk.pulse.extras.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.SurfaceTexture
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CaptureRequest
import android.media.MediaActionSound
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.view.OrientationEventListener
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.focusable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSlider
import com.umutk.pulse.PSwitch
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ln
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt

private val Yellow = Color(0xFFFFC62E)

/** Pulse Camera: laid out like Samsung's camera (mode strip, round shutter, a quick-settings bar), with Photon-style multi-frame processing. */
/** The camera always draws plain white line icons: the Windows 11 colour pictures of the app's look do not leak into it. */
@Composable
fun CameraHub(back: () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(com.umutk.pulse.LocalIconStyleOverride provides "line", com.umutk.pulse.LocalFluentIcons provides false) { CameraHubBody(back) }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun CameraHubBody(back: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("camera", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val x = remember { CamX(prefs) }       // the further settings
    val sight = remember { CamSight() }    // what the camera notices by itself
    val engine = remember { CameraEngine(ctx) }
    DisposableEffect(Unit) { onDispose { engine.release() } }
    val sound = remember { MediaActionSound() }

    fun granted(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
    var camOk by remember { mutableStateOf(granted(Manifest.permission.CAMERA)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { camOk = granted(Manifest.permission.CAMERA) }
    LaunchedEffect(Unit) {
        val need = listOfNotNull(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO,
            if (Build.VERSION.SDK_INT < 29) Manifest.permission.WRITE_EXTERNAL_STORAGE else null).filter { !granted(it) }
        if (need.isNotEmpty()) ask.launch(need.toTypedArray())
    }

    val cams = remember(camOk) { if (camOk) engine.cameras() else emptyList() }
    var front by remember { mutableStateOf(x.keepFront && x.frontLast) }
    LaunchedEffect(front) { x.frontLast = front }
    val cam = cams.firstOrNull { it.front == front } ?: cams.firstOrNull()

    // started by another app or by the system as the phone's camera: a capture request hands its picture or clip back and closes
    val act = remember { generateSequence(ctx) { (it as? android.content.ContextWrapper)?.baseContext }.firstNotNullOfOrNull { it as? android.app.Activity } }
    val action = act?.intent?.action.orEmpty()
    val capture = when (action) { MediaStore.ACTION_IMAGE_CAPTURE, MediaStore.ACTION_IMAGE_CAPTURE_SECURE -> "image"; MediaStore.ACTION_VIDEO_CAPTURE -> "video"; else -> null }
    val captureOut = remember { if (Build.VERSION.SDK_INT >= 33) act?.intent?.getParcelableExtra(MediaStore.EXTRA_OUTPUT, Uri::class.java) else @Suppress("DEPRECATION") act?.intent?.getParcelableExtra<Uri>(MediaStore.EXTRA_OUTPUT) }
    // opened over the lock screen (double press of the power key): no gallery, nothing of the phone shows
    val secure = action.endsWith("_SECURE")
    LaunchedEffect(secure) { if (secure && Build.VERSION.SDK_INT >= 27) act?.setShowWhenLocked(true) }

    // settings, kept between visits
    var mode by remember { mutableStateOf(when {
        capture == "video" || action == MediaStore.INTENT_ACTION_VIDEO_CAMERA -> CamMode.VIDEO
        capture == null && prefs.getBoolean("keepmode", false) -> CamMode.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: CamMode.PHOTO
        else -> CamMode.PHOTO
    }) }
    var ratio by remember { mutableStateOf(prefs.getString("ratio_v2", "Full") ?: "Full") }      // Full (the whole screen), 9:16, 3:4, 1:1
    var highRes by remember { mutableStateOf(prefs.getBoolean("hires", false)) }
    var flash by remember { mutableIntStateOf(prefs.getInt("flash", 0)) }
    var timer by remember { mutableIntStateOf(0) }
    var motionOn by remember { mutableStateOf(prefs.getBoolean("motion", true)) }
    var grid by remember { mutableStateOf(prefs.getBoolean("grid", true)) }
    var level by remember { mutableStateOf(prefs.getBoolean("level", true)) }
    var peaking by remember { mutableStateOf(prefs.getBoolean("peaking", true)) }
    var histo by remember { mutableStateOf(prefs.getBoolean("histo", true)) }
    var shutterSound by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
    var watermark by remember { mutableStateOf(prefs.getBoolean("watermark", false)) }
    // enhance: a light automatic touch-up of every saved picture (a little contrast, colour and clarity, like the phone camera's own); it can be turned off
    var enhance by remember { mutableStateOf(prefs.getBoolean("enhance", true)) }
    var rawToo by remember { mutableStateOf(prefs.getBoolean("rawtoo", false)) }
    var stabilise by remember { mutableStateOf(prefs.getBoolean("stab", true)) }
    // Samsung Camera's other settings
    var keepMode by remember { mutableStateOf(prefs.getBoolean("keepmode", false)) }
    var volKey by remember { mutableIntStateOf(prefs.getInt("volkey", 0)) }        // 0 take picture / record, 1 zoom, 2 volume
    var mirror by remember { mutableStateOf(prefs.getBoolean("mirror", true)) }     // save selfies as previewed
    var geotag by remember { mutableStateOf(prefs.getBoolean("geotag", false)) }
    var motionLen by remember { mutableIntStateOf(prefs.getInt("motionlen", 1)) }   // 0 short, 1 standard, 2 long
    var quality by remember { mutableIntStateOf(prefs.getInt("quality", 0)) }       // 0 maximum, 1 high, 2 standard
    var hevc by remember { mutableStateOf(prefs.getBoolean("hevc", false)) }
    val jpegQ = when (quality) { 1 -> 92; 2 -> 85; else -> 95 }
    engine.jpegQuality = jpegQ
    engine.hevc = hevc
    engine.mic = x.mic; engine.zoomMic = x.zoomMic; engine.hdrVideo = x.hdr; CameraStore.card = x.card
    engine.motionBeforeUs = when (motionLen) { 0 -> 1_500_000L; 2 -> 3_500_000L; else -> 2_500_000L }
    engine.motionAfterMs = when (motionLen) { 0 -> 1_000L; 2 -> 2_000L; else -> 1_500L }
    val askLoc = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> if (r.values.none { it }) geotag = false }
    // AI alignment for Night and Unlimited: Photon's FlowNet, downloaded on request (FlowPack); off, or not downloaded, keeps the global shift
    var aiAlign by remember { mutableStateOf(prefs.getBoolean("aialign", true)) }
    var aiHave by remember { mutableStateOf(FlowPack.installed(ctx)) }
    var aiLoad by remember { mutableStateOf<Float?>(null) }
    fun saveSettings() = prefs.edit().putString("ratio_v2", ratio).putBoolean("hires", highRes).putInt("flash", flash).putBoolean("motion", motionOn)
        .putBoolean("grid", grid).putBoolean("level", level).putBoolean("peaking", peaking).putBoolean("histo", histo).putBoolean("sound", shutterSound)
        .putBoolean("watermark", watermark).putBoolean("enhance", enhance).putBoolean("rawtoo", rawToo).putBoolean("stab", stabilise)
        .putBoolean("keepmode", keepMode).putInt("volkey", volKey).putBoolean("mirror", mirror).putBoolean("geotag", geotag).putInt("motionlen", motionLen)
        .putInt("quality", quality).putBoolean("hevc", hevc).apply()

    // mode options
    var nightFrames by remember { mutableIntStateOf(8) }
    var portraitFx by remember { mutableIntStateOf(prefs.getInt("portrait_fx", Portrait.BLUR)) }
    var portraitLevel by remember { mutableIntStateOf(prefs.getInt("portrait_level", 4)) }
    var screenLight by remember { mutableStateOf(false) }; var blackout by remember { mutableStateOf(false) }   // the selfie flash; a black screen while a video goes on
    var rawFrames by remember { mutableIntStateOf(4) }
    var astroMin by remember { mutableIntStateOf(prefs.getInt("astro_min", 0)) }      // 0: the darkness decides
    var starMin by remember { mutableIntStateOf(prefs.getInt("star_min", 60)) }
    var live by remember { mutableStateOf<Bitmap?>(null) }  // Astro / Star trails: the picture as it gathers light
    var trailsSec by remember { mutableIntStateOf(30) }
    var hyperSpeed by remember { mutableIntStateOf(10) }
    var doubleMix by remember { mutableFloatStateOf(.5f) }
    var doubleFirst by remember { mutableStateOf<Bitmap?>(null) }
    var mine by remember { mutableStateOf(MyFilters.list(ctx)) }
    val filters = remember(mine) { CamFilters.all + mine }
    var filter by remember { mutableIntStateOf(if (x.keepFilter) filters.indexOfFirst { it.en == x.filterName }.coerceAtLeast(0) else 0) }
    LaunchedEffect(filter) { x.filterName = filters.getOrNull(filter)?.en.orEmpty() }
    fun look() = x.tune.over(filters.getOrNull(filter)?.m)
    var freeze by remember { mutableStateOf<Bitmap?>(null) }  // the last frame, held while the camera changes
    var flipping by remember { mutableStateOf(false) }
    var liveSince by remember { mutableStateOf(0L) }          // when the preview last began to move
    var shots by remember { mutableIntStateOf(0) }            // the pictures of a burst so far
    var bursting by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }          // focus and exposure held
    var paused by remember { mutableStateOf(0L) }             // when the recording was paused
    var pausedSum by remember { mutableStateOf(0L) }
    var bar by remember { mutableStateOf(false) }             // the quick settings are open
    var dualRec by remember { mutableStateOf(false) }

    var manual by remember { mutableStateOf(Manual()) }
    var proParam by remember { mutableStateOf("iso") }
    var tex by remember { mutableStateOf<SurfaceTexture?>(null) }
    val texView = remember { arrayOfNulls<TextureView>(1) }
    var busy by remember { mutableStateOf<String?>(null) }   // what a long shot is doing, shown over the preview
    var pending by remember { mutableIntStateOf(0) }         // pictures still being worked on behind the shutter
    var openLater by remember { mutableStateOf(false) }      // the small picture was pressed while its file was not there yet
    val longest = remember(cam?.id) { cam?.let { Detail.longest(ctx, it) } ?: 1f }
    var note by remember { mutableStateOf<String?>(null) }   // a short message that goes away by itself
    var running by remember { mutableStateOf(false) }        // Unlimited, Astro, Light trails, Panorama, recording
    var recStart by remember { mutableStateOf(0L) }
    var lastUri by remember { mutableStateOf<Uri?>(null) }
    var lastThumb by remember { mutableStateOf<Bitmap?>(null) }
    var sheet by remember { mutableStateOf<String?>(null) }   // "more", "settings", "filters"
    var quick by remember { mutableStateOf(false) }           // the quick-settings bar
    var focusAt by remember { mutableStateOf<Offset?>(null) }
    var flashScreen by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var roll by remember { mutableFloatStateOf(0f) }
    var hist by remember { mutableStateOf<IntArray?>(null) }
    var wave by remember { mutableStateOf<Pair<Bitmap?, Bitmap?>?>(null) }   // the waveform, or zebra / false colour over the picture
    var peak by remember { mutableStateOf<Bitmap?>(null) }
    var deviceDeg by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        val o = object : OrientationEventListener(ctx) { override fun onOrientationChanged(d: Int) { if (d >= 0) deviceDeg = ((d + 45) / 90 * 90) % 360 } }
        o.enable()
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { roll = Math.toDegrees(atan2(e.values[0].toDouble(), e.values[1].toDouble())).toFloat() }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(l, it, SensorManager.SENSOR_DELAY_UI) }
        onDispose { o.disable(); sm.unregisterListener(l) }
    }

    val turn = camTurn(deviceDeg)
    val dual = mode == CamMode.DIRECTOR
    val wide = ratio == "Full" || ratio == "9:16" || mode.video
    val full = ratio == "Full"
    val aspect = if (wide) 16f / 9f else 4f / 3f
    fun pictureSize(c: CamInfo): Size {
        val fit = c.jpegSizes.filter { abs(it.width.toFloat() / it.height - aspect) < .03f }.ifEmpty { c.jpegSizes }
        // the sensor's full 50 or 200 megapixels, where the phone gives them
        if (highRes && c.ultraSizes.isNotEmpty() && mode != CamMode.RAW && mode != CamMode.PANORAMA) c.ultraSizes.firstOrNull { abs(it.width.toFloat() / it.height - 4f / 3) < .03f }?.let { return it }
        return (if (highRes) fit.firstOrNull() else fit.firstOrNull { it.width.toLong() * it.height <= 13_000_000L }) ?: fit.firstOrNull() ?: Size(4000, 3000)
    }
    fun mpLabel(c: CamInfo?) = c?.let { val s = pictureSize(it); "${((s.width.toLong() * s.height) / 1_000_000.0).roundToInt()}M" } ?: "12M"

    // the photo session follows the camera, shape, size, RAW need and motion photo
    val wantRaw = mode == CamMode.RAW || (mode == CamMode.PRO && rawToo)
    val wantMotion = motionOn && (mode == CamMode.PHOTO || (mode == CamMode.PRO && !rawToo))
    LaunchedEffect(mode, keepMode) { if (keepMode && capture == null) prefs.edit().putString("mode", mode.name).apply() }
    LaunchedEffect(tex, cam?.id, wide, highRes, wantRaw, wantMotion, motionLen, running && mode.video, dual) {
        if (dual) { engine.closeAsync(); return@LaunchedEffect }
        val t = tex ?: return@LaunchedEffect; val c = cam ?: return@LaunchedEffect
        if (running && mode.video) return@LaunchedEffect
        sight.tracker = null; sight.box = null; locked = false; liveSince = 0L
        runCatching { engine.openPhoto(c, t, engine.previewSize(c, aspect), pictureSize(c), wantRaw, wantMotion); engine.set(manual) }
            .onFailure { note = tr("Camera unavailable", "Kamera kullanılamıyor") }
    }
    LaunchedEffect(manual) { engine.set(manual) }
    // a lens stop is reached by a short smooth zoom, not a jump: the phone moves between its cameras on the way, without the freeze of a jump
    var zoomJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    fun zoomTo(z: Float) {
        zoomJob?.cancel()
        val from = manual.zoom.coerceAtLeast(.1f)
        if (abs(from - z) < .01f) return
        zoomJob = scope.launch {
            val steps = 10
            for (k in 1..steps) {
                val t = k / steps.toFloat(); val e = 1 - (1 - t) * (1 - t)
                manual = manual.copy(zoom = from * (z / from).toDouble().pow(e.toDouble()).toFloat()); delay(16)
            }
            manual = manual.copy(zoom = z)
        }
    }
    // the night-sky modes pick their lens: the widest for star trails (more sky turning), the main one for Astro (the most light)
    LaunchedEffect(mode, cam?.id) {
        val c = cam ?: return@LaunchedEffect
        when (mode) {
            CamMode.STARTRAILS -> zoomTo(c.zoom.lower)
            CamMode.ASTRO -> zoomTo(1f.coerceIn(c.zoom.lower, c.zoom.upper))
            else -> {}
        }
    }
    LaunchedEffect(flash) { manual = manual.copy(flash = flash) }
    LaunchedEffect(stabilise, x.metering, x.steady, x.lensFix, x.autoFps) { manual = manual.copy(stabilise = stabilise, metering = x.metering, steady = x.steady, lensFix = x.lensFix, autoFps = x.autoFps) }
    // the last frame stays, out of focus, until the next camera shows its first
    fun hold(flip: Boolean = false) { camSoft(texView[0])?.let { flipping = flip; liveSince = 0L; freeze = it } }
    fun go(m: CamMode) { if (m != mode && !running) { if (m.video != mode.video || m == CamMode.DIRECTOR || mode == CamMode.DIRECTOR || ratio != "Full") hold(); mode = m; doubleFirst = null; locked = false; if (manual.lockAe) manual = manual.copy(lockAe = false) } }
    fun turnOver() { if (!running && busy == null && !dual) { hold(true); zoomJob?.cancel(); front = !front; manual = manual.copy(zoom = 1f, lockAe = false, ev = 0); focusAt = null; locked = false } }

    // histogram and focus peaking from a small copy of the preview
    LaunchedEffect(mode, peaking, histo, x.aid) {
        if (mode != CamMode.PRO && mode != CamMode.PROVIDEO && mode != CamMode.RAW) { hist = null; peak = null; wave = null; return@LaunchedEffect }
        while (isActive) {
            delay(300)
            val small = texView[0]?.getBitmap(180, (180 * aspect).toInt()) ?: continue
            val (h, p) = withContext(Dispatchers.Default) {
                val w = small.width; val hh = small.height; val px = IntArray(w * hh); small.getPixels(px, 0, w, 0, 0, w, hh)
                val l = IntArray(w * hh) { val c = px[it]; ((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29) shr 8 }
                val hg = IntArray(64); l.forEach { hg[it shr 2]++ }
                val pk = if (peaking) IntArray(w * hh).also { o -> for (y in 1 until hh - 1) for (x in 1 until w - 1) { val i = y * w + x
                    val g = abs(l[i + 1] - l[i - 1]) + abs(l[i + w] - l[i - w]); if (g > 70) o[i] = 0xFFFF2D55.toInt() } }.let { Bitmap.createBitmap(it, w, hh, Bitmap.Config.ARGB_8888) } else null
                when (x.aid) { CamAids.ZEBRA -> wave = null to CamAids.zebra(l, w, hh); CamAids.FALSE -> wave = null to CamAids.falseColour(l, w, hh); CamAids.WAVE -> wave = CamAids.wave(l, w, hh) to null; else -> wave = null }
                hg to pk
            }
            hist = if (histo) h else null; peak = p
        }
    }

    /** Everything that is done to a picture after it was taken, as it is set at this moment: it can run later while the camera is already set to something else. */
    fun finisher(): (Bitmap, String, android.graphics.ColorMatrix?, ByteArray?, Pair<java.io.File, Long>?) -> Uri? {
        val flip = cam?.front == true && mirror; val square = ratio == "1:1"; val m = mode; val beauty = x.beauty; val seen = look(); val grain = x.tune.grain
        val clean = enhance; val mark = watermark; val q = jpegQ; val geo = geotag; val heif = x.heif
        return { b, tag, extraFilter, from, clip ->
            var out = b
            if (flip) out = mirrored(out)
            if (square) { val s = minOf(out.width, out.height); out = Bitmap.createBitmap(out, (out.width - s) / 2, (out.height - s) / 2, s, s) }
            if (beauty.on && m in setOf(CamMode.PHOTO, CamMode.PORTRAIT, CamMode.NIGHT, CamMode.SINGLETAKE)) out = beauty.apply(out)
            // the noise goes before a filter could lift it, the film grain comes after
            if (clean && extraFilter == null && m != CamMode.RAW) out = Detail.enhance(out)
            out = Merge.filter(out, extraFilter ?: seen)
            if (extraFilter == null) out = MyFilters.grain(out, grain)
            if (mark) {
                if (!out.isMutable) out = out.copy(Bitmap.Config.ARGB_8888, true)
                camMark(out, x)
            }
            val u = (if (heif) CameraStore.heif(ctx, out, tag, q) else null) ?: run {
                val bytes = java.io.ByteArrayOutputStream().also { out.compress(Bitmap.CompressFormat.JPEG, q, it) }.toByteArray().let { if (from != null) CameraStore.details(ctx, from, it) else it }
                val all = if (geo) CameraStore.geotag(ctx, bytes) else bytes
                if (clip != null && !square) MotionRing.save(ctx, all, clip) else CameraStore.jpegBytes(ctx, all, tag)
            }
            clip?.first?.delete()
            lastThumb = Bitmap.createScaledBitmap(out, 160, (160f * out.height / out.width).toInt().coerceAtLeast(1), true); lastUri = u
            u
        }
    }
    fun finishPicture(b: Bitmap, tag: String, extraFilter: android.graphics.ColorMatrix? = null): Uri? = finisher()(b, tag, extraFilter, null, null)
    /** The camera roll at the last picture: Pulse's own viewer; a video or an unknown file goes to its app. */
    fun openLast() {
        if (pending > 0) { openLater = true; return }
        val u = lastUri ?: return
        val f = runCatching { ctx.contentResolver.query(u, arrayOf(android.provider.MediaStore.MediaColumns.DATA), null, null, null)?.use { cu -> if (cu.moveToFirst()) cu.getString(0) else null } }.getOrNull()
            ?.let { java.io.File(it) }?.takeIf { it.isFile }
        if (f != null && f.extension.lowercase() in com.umutk.pulse.IMG_EXTS) com.umutk.pulse.imgOpen(ctx, f)
        else runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    fun click() { if (shutterSound) runCatching { sound.play(MediaActionSound.SHUTTER_CLICK) }; scope.launch { flashScreen = true; delay(90); flashScreen = false } }

    // the shutter pulled down: pictures one after another for as long as it is held, or a GIF of them
    fun burst() {
        if (running || busy != null || bursting) return
        bursting = true; shots = 0
        scope.launch {
            try {
                if (x.swipeShutter == 0) {
                    while (bursting && shots < 100) {
                        val j = engine.shoot(deviceDeg, still = false) ?: break
                        shots++; if (shutterSound) runCatching { sound.play(MediaActionSound.SHUTTER_CLICK) }
                        val n = shots; val f = front && mirror
                        lastThumb = withContext(Dispatchers.Default) { Merge.decode(j, 120_000) }
                        camSaves.launch(Dispatchers.IO) { CameraStore.jpegBytes(ctx, if (f) java.io.ByteArrayOutputStream().also { mirrored(Merge.decode(j, 20_000_000)).compress(Bitmap.CompressFormat.JPEG, 94, it) }.toByteArray() else j, "BURST%03d".format(n))?.let { lastUri = it } }
                    }
                } else {
                    val frames = ArrayList<Bitmap>(); val m = look()
                    while (bursting && frames.size < 50) {
                        val tv = texView[0] ?: break
                        tv.getBitmap(400, (400f * tv.height / tv.width).toInt() and 1.inv())?.let { b -> frames += withContext(Dispatchers.Default) { Merge.filter(b, m) }; shots = frames.size }
                        delay(100)
                    }
                    if (frames.size > 2) { busy = "GIF"; val u = withContext(Dispatchers.Default) { CameraStore.save(ctx, "PULSE_${CameraStore.stamp()}.gif", "image/gif") { o ->
                        com.umutk.pulse.extras.mediatools.GifEncoder(o, frames[0].width, frames[0].height).let { g -> frames.forEach { g.add(it, 100) }; g.finish() } } }
                        lastThumb = frames.last(); lastUri = u }
                }
            } catch (t: Throwable) { note = tr("Couldn't take it", "Çekilemedi") } finally { bursting = false; shots = 0; busy = null }
        }
    }
    // a page in sight: taken, straightened along its edges and cleaned
    fun scanPage() {
        if (busy != null || running) return
        scope.launch { try {
            click(); busy = tr("Scanning", "Taranıyor")
            val j = engine.shoot(deviceDeg, focusFirst = true) ?: return@launch
            engine.releaseFocus()
            withContext(Dispatchers.Default) {
                val b = Merge.decode(j, 13_000_000); val q = com.umutk.pulse.docScanCorners(b)
                val o = com.umutk.pulse.docScanColor(if (q != null) com.umutk.pulse.docScanWarp(b, q) else b)
                val u = CameraStore.jpeg(ctx, o, "SCAN"); lastThumb = Bitmap.createScaledBitmap(o, 160, (160f * o.height / o.width).toInt().coerceAtLeast(1), true); lastUri = u
            }
        } catch (t: Throwable) { note = tr("Couldn't take it", "Çekilemedi") } finally { busy = null } }
    }
    // the selfie flash (no flash on the front): the whole screen lit warm white at full brightness while the picture is taken
    suspend fun frontLight(c: CamInfo): Boolean {
        if (!c.front || flash == 0 || (flash == 1 && engine.autoIso < 640)) return false
        screenLight = true
        act?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = 1f } }
        delay(550)  // the screen lit and the camera's exposure settled on it
        return true
    }
    fun frontLightOff() {
        screenLight = false
        act?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE } }
    }
    fun exposureFor(c: CamInfo, factor: Double, maxNs: Long): Pair<Int, Long> {
        val total = engine.autoIso.toDouble() * engine.autoExp * factor
        val e = minOf(maxNs, c.exposure.upper, (engine.autoExp * factor).toLong()).coerceAtLeast(c.exposure.lower)
        return (total / e).roundToInt().coerceIn(c.iso.lower, c.iso.upper) to e
    }

    /** More frames of a far subject for [Detail.zoom]. When a small bright thing (the moon, a far sign) is burnt out, all of them are taken anew with less light. */
    suspend fun farFrames(c: CamInfo, frames: ArrayList<ByteArray>) {
        var tune: ((android.hardware.camera2.CaptureRequest.Builder) -> Unit)? = null
        suspend fun hot(j: ByteArray) = withContext(Dispatchers.Default) { runCatching { val b = Merge.decode(j, 250_000); Detail.burnt(b).also { b.recycle() } }.getOrNull() }
        busy = "Zoom · 1/6"
        if (c.manual) {
            var f = 1.0; var k = hot(frames[0]); var n = 0
            while (k != null && n++ < 4) {
                f *= k; val (iso, e) = exposureFor(c, f, 30_000_000L); val t = { b: android.hardware.camera2.CaptureRequest.Builder -> engine.fixed(b, iso, e) }
                val j = engine.shoot(deviceDeg, tune = t) ?: break
                frames.clear(); frames += j; tune = t; k = hot(j)
            }
        }
        while (frames.size < 6) { busy = "Zoom · ${frames.size + 1}/6"; frames += engine.shoot(deviceDeg, tune = tune ?: {}) ?: break }
    }

    // the shutter for every mode
    fun shutter() {
        val c = cam ?: return
        if ((busy != null && !running) || countdown > 0) return
        note = null
        if (running) { running = false; return }  // a second press stops Unlimited, Astro, trails, panorama and recordings
        scope.launch {
          try {
            if (timer > 0 && !mode.video) for (s in timer downTo 1) { countdown = s; delay(1000) }
            countdown = 0
            try {
                when (mode) {
                    CamMode.PHOTO, CamMode.PRO, CamMode.FOOD -> {
                        click()
                        val lit = frontLight(c)
                        val j = (try { engine.shoot(deviceDeg, focusFirst = true) } finally { if (lit) frontLightOff() }) ?: return@launch
                        engine.releaseFocus()
                        if (capture == "image") { busy = tr("Saving", "Kaydediliyor"); withContext(Dispatchers.IO) { handBackPicture(act, j, captureOut) }; return@launch }
                        val ring = engine.motion
                        if (mode == CamMode.PRO && rawToo) withContext(Dispatchers.IO) { saveDng(ctx, engine, 1, deviceDeg) }
                        val far = enhance && x.farDetail && mode == CamMode.PHOTO && !c.front && filter == 0 && manual.zoom / longest >= 2f
                        if (!far && (mode == CamMode.PHOTO || (mode == CamMode.PRO && ring != null)) && filter == 0 && x.tune.plain && !x.beauty.on && !x.heif && !watermark && !enhance && ratio != "1:1") {
                            // the thumbnail at once and the shutter free again: the clip (it waits for the frames after the press) and the file are made in the background
                            lastThumb = withContext(Dispatchers.Default) { Merge.decode(j, 200_000).let { t -> if (c.front && mirror) mirrored(t) else t } }
                            val orient = engine.jpegOrientation(deviceDeg); val before = engine.motionBeforeUs; val after = engine.motionAfterMs
                            val front = c.front && mirror; val q = jpegQ; val geo = geotag
                            // not the screen's scope: leaving the camera must not lose the picture
                            camSaves.launch {
                                val clip = runCatching { ring?.clip(ctx.cacheDir, orient, before, after) }.getOrNull()
                                // a selfie as it was previewed (mirrored), and the place, go into the picture before the clip is added
                                val bytes = withContext(Dispatchers.Default) {
                                    var x = j
                                    if (front) x = java.io.ByteArrayOutputStream().also { mirrored(Merge.decode(j, 60_000_000)).compress(Bitmap.CompressFormat.JPEG, q, it) }.toByteArray()
                                    if (geo) x = CameraStore.geotag(ctx, x)
                                    x
                                }
                                withContext(Dispatchers.IO) { MotionRing.save(ctx, bytes, clip) }?.let { lastUri = it }
                            }
                        } else {
                            // the shutter is free again at once: the work goes on behind it, shown by the ring round the small picture
                            val food = mode == CamMode.FOOD; val end = finisher(); val seen = if (food) CamFilters.food else look()
                            lastThumb = withContext(Dispatchers.Default) { Merge.filter(Merge.decode(j, 200_000).let { t -> if (c.front && mirror) mirrored(t) else t }, seen) }
                            val orient = engine.jpegOrientation(deviceDeg); val before = engine.motionBeforeUs; val after = engine.motionAfterMs
                            val clip = if (food || ring == null) null else camSaves.async { runCatching { ring.clip(ctx.cacheDir, orient, before, after) }.getOrNull() }
                            pending++
                            val frames = arrayListOf(j)
                            // little light: some more frames, laid on one another behind it
                            val dim = if (far || food || lit || !enhance || mode != CamMode.PHOTO || flash != 0 || engine.autoIso < 400) 0 else if (engine.autoIso < 1200) 3 else 5
                            try { if (far) farFrames(c, frames) else while (frames.size < dim) { busy = tr("Hold still · ${frames.size + 1}/$dim", "Sabit tut · ${frames.size + 1}/$dim"); frames += engine.shoot(deviceDeg) ?: break } } finally {
                                // not the screen's scope: leaving the camera must not lose the picture
                                camSaves.launch {
                                    try {
                                        val film = clip?.await()
                                        Detail.turn.withLock { withContext(Dispatchers.Default) {
                                            val done = runCatching {
                                                val b = (if (frames.size > 1) runCatching { if (far) Detail.zoom(frames) else Detail.dim(frames) }.getOrNull() else null) ?: Merge.decode(frames[0], 60_000_000)
                                                end(b, if (food) "FOOD" else "", if (food) CamFilters.food else null, frames[0], film)
                                            }.getOrNull()
                                            // too big for this phone's memory, or anything else: the picture as the camera gave it is never lost
                                            if (done == null) CameraStore.jpegBytes(ctx, j, "")?.let { lastUri = it }
                                        } }
                                    } finally { pending--; if (openLater && pending == 0) { openLater = false; openLast() } }
                                }
                            }
                        }
                    }
                    CamMode.PORTRAIT -> {
                        click()
                        val lit = frontLight(c)
                        val j = (try { engine.shoot(deviceDeg, focusFirst = true) } finally { if (lit) frontLightOff() }) ?: return@launch
                        engine.releaseFocus()
                        busy = tr("Portrait", "Portre")
                        val fx = portraitFx; val lv = portraitLevel
                        val faces = withContext(Dispatchers.Default) {
                            val src = Merge.decode(j, 13_000_000)
                            val r = Portrait.apply(src, fx, lv); src.recycle()
                            finishPicture(r.bitmap, "PORTRAIT"); r.faces
                        }
                        if (faces == 0) note = tr("No face found: the middle was kept sharp", "Yüz bulunamadı: orta kısım net tutuldu")
                    }
                    CamMode.NIGHT, CamMode.UNLIMITED -> {
                        click(); running = mode == CamMode.UNLIMITED
                        val lit = mode == CamMode.NIGHT && frontLight(c)
                        val (iso, e) = exposureFor(c, if (mode == CamMode.NIGHT) 1.6 else 1.0, 125_000_000L)
                        var stack: Merge.Stack? = null; var n = 0
                        val total = if (mode == CamMode.NIGHT) nightFrames else 128
                        while (n < total && (mode == CamMode.NIGHT || running)) {
                            busy = if (mode == CamMode.NIGHT) tr("Hold still · ${n + 1}/$total", "Sabit tut · ${n + 1}/$total") else tr("Merging ${n + 1} frames", "${n + 1} kare birleşiyor")
                            val j = engine.shoot(deviceDeg) { engine.fixed(it, iso, e) } ?: break
                            withContext(Dispatchers.Default) { val b = Merge.decode(j, 8_000_000); (stack ?: Merge.Stack(b.width, b.height, net = if (aiAlign && aiHave) FlowNet.get(ctx) else null).also { stack = it }).add(b); b.recycle() }
                            n++
                        }
                        if (lit) frontLightOff()
                        running = false; busy = tr("Processing", "İşleniyor")
                        stack?.let { s -> withContext(Dispatchers.Default) { finishPicture(s.result(if (mode == CamMode.NIGHT) 1.08f else 1f), mode.name) } }
                    }
                    CamMode.HDRX -> {
                        click(); busy = tr("HDR", "HDR")
                        val frames = listOf(0.25, 1.0, 4.0).map { f -> val (iso, e) = exposureFor(c, f, 250_000_000L)
                            withContext(Dispatchers.Default) { Merge.decode(engine.shoot(deviceDeg) { engine.fixed(it, iso, e) } ?: return@withContext null, 12_000_000) } }.filterNotNull()
                        busy = tr("Processing", "İşleniyor")
                        if (frames.isNotEmpty()) withContext(Dispatchers.Default) { finishPicture(Merge.fuse(frames), "HDR") }
                    }
                    CamMode.RAW -> {
                        click(); busy = tr("Expert RAW · $rawFrames frames", "Expert RAW · $rawFrames kare")
                        var jpg: ByteArray? = null
                        val u = if (c.raw && engine.hasRaw) withContext(Dispatchers.IO) { saveDng(ctx, engine, rawFrames, deviceDeg) { jpg = it } } else null
                        // the JPEG beside the DNG is its own shot (one request for both was refused by many cameras)
                        if (u != null && jpg == null) jpg = engine.shoot(deviceDeg)
                        if (u != null) {
                            // the DNG for editing and a JPEG beside it, like Samsung's Expert RAW
                            jpg?.let { j -> withContext(Dispatchers.Default) { finishPicture(Merge.decode(j, 60_000_000), "EXPERTRAW") } } ?: run { lastUri = u; lastThumb = null }
                        } else {
                            // no RAW from this camera: the same frames merged into one clean JPEG
                            var stack: Merge.Stack? = null
                            repeat(rawFrames) { k ->
                                busy = tr("Expert RAW · ${k + 1}/$rawFrames", "Expert RAW · ${k + 1}/$rawFrames")
                                val j = engine.shoot(deviceDeg) ?: return@repeat
                                withContext(Dispatchers.Default) { val b = Merge.decode(j, 12_000_000); (stack ?: Merge.Stack(b.width, b.height).also { stack = it }).add(b); b.recycle() }
                            }
                            stack?.let { s -> busy = tr("Processing", "İşleniyor"); withContext(Dispatchers.Default) { finishPicture(s.result(), "EXPERTRAW") } }
                            note = if (c.raw) tr("RAW could not be taken: saved as JPEG", "RAW alınamadı: JPEG kaydedildi") else tr("This camera gives no RAW: saved as JPEG", "Bu kamera RAW vermiyor: JPEG kaydedildi")
                        }
                    }
                    CamMode.PANORAMA -> {
                        running = true
                        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
                        var yaw = 0.0; var last = 0L
                        val l = object : SensorEventListener {
                            override fun onSensorChanged(e: SensorEvent) { if (last != 0L) yaw += Math.toDegrees(e.values[1] * (e.timestamp - last) / 1e9); last = e.timestamp }
                            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
                        }
                        sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let { sm.registerListener(l, it, SensorManager.SENSOR_DELAY_GAME) }
                        val frames = ArrayList<Bitmap>(); var at = 0.0
                        try {
                            while (running && frames.size < 14) {
                                busy = tr("Turn slowly · ${frames.size} frames", "Yavaşça çevir · ${frames.size} kare")
                                if (frames.isEmpty() || abs(yaw - at) >= 14) {
                                    at = yaw
                                    val j = engine.shoot(deviceDeg, still = false) ?: break
                                    frames += withContext(Dispatchers.Default) { Merge.decode(j, 2_000_000) }
                                } else delay(60)
                            }
                        } finally { sm.unregisterListener(l) }
                        running = false
                        if (frames.size >= 2) { busy = tr("Joining", "Birleştiriliyor"); withContext(Dispatchers.Default) { finishPicture(Merge.panorama(if (yaw < 0) frames else frames.reversed()), "PANO") } }
                    }
                    CamMode.ASTRO, CamMode.STARTRAILS -> {
                        click(); running = true
                        val trailsMode = mode == CamMode.STARTRAILS
                        val zoom = manual.zoom
                        // a test frame measures the sky first (1 s, or the longest the sensor allows)
                        busy = tr("Measuring the sky", "Gökyüzü ölçülüyor")
                        val tExp = minOf(c.exposure.upper, 1_000_000_000L)
                        val tIso = (engine.autoIso.toDouble() * engine.autoExp / tExp).roundToInt().coerceIn(c.iso.lower, minOf(c.iso.upper, 1600))
                        val test = engine.shoot(deviceDeg) { Astro.tune(engine, c, it, tIso, tExp) } ?: return@launch
                        val m = withContext(Dispatchers.Default) { Merge.decode(test, 300_000).let { b -> Astro.meter(b).also { b.recycle() } } }
                        val plan = Astro.plan(c, zoom, tIso, tExp, m, trailsMode, if (trailsMode) starMin * 60 else astroMin.takeIf { it > 0 }?.let { it * 60 })
                        val sec = plan.expNs / 1e9
                        val shutterTxt = if (sec >= 1) "${"%.1f".format(sec).removeSuffix(".0")} s" else "1/${(1 / sec).roundToInt()}"
                        var stack: Astro.Stack? = null; var trails: Astro.Trails? = null; var video: FrameVideo? = null; var n = 0
                        val started = System.currentTimeMillis()
                        val vStep = (12_000_000_000.0 / plan.expNs).roundToInt().coerceAtLeast(1)
                        while (running && n < plan.frames) {
                            val left = if (trailsMode) ((starMin * 60_000L - (System.currentTimeMillis() - started)) / 1000).coerceAtLeast(0)
                                else ((plan.frames - n) * plan.expNs / 1_000_000_000L)
                            busy = (if (trailsMode) tr("Star trails", "Yıldız izi") else "Astro") + " · ${n}/${plan.frames} · ISO ${plan.iso} · $shutterTxt · ${left / 60}:${"%02d".format(left % 60)}"
                            val j = engine.shoot(deviceDeg) { Astro.tune(engine, c, it, plan.iso, plan.expNs) } ?: break
                            withContext(Dispatchers.Default) {
                                val b = Merge.decode(j, if (trailsMode) 4_000_000 else 5_000_000)
                                if (trailsMode) {
                                    val t = trails ?: Astro.Trails(b.width, b.height).also { trails = it }
                                    t.add(b)
                                    // the time-lapse: each frame is the trails so far
                                    if (video == null) CameraStore.video(ctx, "STARTRAILS")?.let { o -> video = runCatching { FrameVideo(o, if (b.width > b.height) 1920 else 1080, if (b.width > b.height) 1080 else 1920, fps = 25) }.getOrNull() }
                                    val f = t.result(maxOf(1, maxOf(b.width, b.height) / 1920))
                                    // one video frame for each 12 s of sky (shorter exposures skip frames), so 1 hour always plays in about 12 s
                                    if (n % vStep == 0) runCatching { video?.add(f) }
                                    live = Bitmap.createScaledBitmap(f, 720, (720f * f.height / f.width).toInt().coerceAtLeast(1), true); f.recycle()
                                } else {
                                    val s = stack ?: Astro.Stack(b.width, b.height).also { stack = it }
                                    s.add(b)
                                    live = s.result(maxOf(1, maxOf(b.width, b.height) / 720))
                                }
                                b.recycle()
                            }
                            n++
                            if (trailsMode && System.currentTimeMillis() - started >= starMin * 60_000L) break
                        }
                        running = false; busy = tr("Processing", "İşleniyor")
                        withContext(Dispatchers.Default) {
                            stack?.let { finishPicture(it.result(), "ASTRO") }
                            trails?.let { finishPicture(it.result(), "STARTRAILS") }
                            runCatching { video?.finish(n > 1) }
                        }
                        live = null
                    }
                    CamMode.TRAILS -> {
                        click(); running = true
                        val e = minOf(c.exposure.upper, 500_000_000L)
                        val iso = (engine.autoIso.toDouble() * engine.autoExp / e).roundToInt().coerceIn(c.iso.lower, c.iso.upper)
                        val end = System.currentTimeMillis() + trailsSec * 1000L
                        var trails: Merge.Trails? = null; var video: FrameVideo? = null; var n = 0
                        while (running && System.currentTimeMillis() < end) {
                            val left = ((end - System.currentTimeMillis()) / 1000).coerceAtLeast(0)
                            busy = tr("Light trails", "Işık izi") + " · $n · ${left / 60}:${"%02d".format(left % 60)}"
                            val j = engine.shoot(deviceDeg) { engine.fixed(it, iso, e) } ?: break
                            withContext(Dispatchers.Default) {
                                val b = Merge.decode(j, 4_000_000)
                                (trails ?: Merge.Trails(b.width, b.height).also { trails = it }).add(b)
                                // also a video of the trails being drawn, each frame the picture so far
                                if (video == null) CameraStore.video(ctx, "TRAILS")?.let { o -> video = runCatching { FrameVideo(o, if (b.width > b.height) 1920 else 1080, if (b.width > b.height) 1080 else 1920) }.getOrNull() }
                                trails?.result()?.let { r -> runCatching { video?.add(r) }; r.recycle() }
                                b.recycle()
                            }
                            n++
                        }
                        running = false; busy = tr("Processing", "İşleniyor")
                        withContext(Dispatchers.Default) {
                            trails?.let { finishPicture(it.result(), "TRAILS") }
                            runCatching { video?.finish(n > 1) }
                        }
                    }
                    CamMode.DOUBLE -> {
                        click()
                        val j = engine.shoot(deviceDeg, focusFirst = true) ?: return@launch
                        engine.releaseFocus()
                        val b = withContext(Dispatchers.Default) { Merge.decode(j, 13_000_000) }
                        val first = doubleFirst
                        if (first == null) doubleFirst = b
                        else { busy = tr("Blending", "Birleştiriliyor"); withContext(Dispatchers.Default) { finishPicture(Merge.double(first, b, doubleMix), "DOUBLE") }; doubleFirst = null }
                    }
                    else -> { // the video modes
                        val t = tex ?: return@launch
                        val hs = when (mode) { CamMode.SLOWMO -> c.highSpeedFor(120); CamMode.SUPERSLOW -> c.highSpeedFor(960); else -> null }
                        if ((mode == CamMode.SLOWMO || mode == CamMode.SUPERSLOW) && hs == null) { note = tr("This camera has no high-speed video", "Bu kamerada yüksek hızlı video yok"); return@launch }
                        // 120 frames a second at normal speed goes through the high-speed session too
                        val quick120 = if (hs == null && x.vfps == 120 && (mode == CamMode.VIDEO || mode == CamMode.PROVIDEO)) c.highSpeedFor(120)?.takeIf { it.second == 120 } else null
                        val size = hs?.first ?: quick120?.first ?: run {
                            val want = when { mode == CamMode.SINGLETAKE -> Size(1920, 1080); x.vres == 1 -> Size(3840, 2160); x.vres == 2 -> Size(7680, 4320); x.vres == 3 -> Size(1280, 720); else -> Size(1920, 1080) }
                            c.videoSizes.filter { it.width <= want.width && it.height <= want.height && abs(it.width.toFloat() / it.height - 16f / 9) < .03f }.maxByOrNull { it.width * it.height } ?: Size(1280, 720)
                        }
                        val fps = hs?.second ?: quick120?.second ?: if (mode == CamMode.HYPERLAPSE || mode == CamMode.SINGLETAKE) 30 else x.vfps.coerceAtMost(60)
                        val out = (if (capture == "video" && captureOut != null) runCatching { ctx.contentResolver.openFileDescriptor(captureOut, "rw") }.getOrNull()
                            ?.let { pfd -> CameraStore.VideoOut(pfd.fileDescriptor, null, captureOut) { runCatching { pfd.close() } } } else null)
                            ?: CameraStore.video(ctx, mode.name) ?: return@launch
                        val captureFps = when (mode) { CamMode.HYPERLAPSE -> 30.0 / hyperSpeed; CamMode.SLOWMO, CamMode.SUPERSLOW -> fps.toDouble(); else -> null }
                        val br = when { size.width >= 7680 -> 100_000_000; size.width >= 3840 -> 56_000_000; mode == CamMode.PROVIDEO -> 32_000_000; else -> (size.width * size.height * fps / 4).coerceAtMost(24_000_000) }.let { if (x.highBit) it * 2 else it }
                        if (shutterSound) runCatching { sound.play(MediaActionSound.START_VIDEO_RECORDING) }
                        running = true; recStart = System.currentTimeMillis(); paused = 0L; pausedSum = 0L; val snapSize = c.jpegSizes.firstOrNull { it.width <= 1920 && abs(it.width.toFloat() / it.height - 16f / 9) < .03f }
                        engine.startVideo(c, t, size, fps, out, granted(Manifest.permission.RECORD_AUDIO), captureFps, br, if (mode == CamMode.SINGLETAKE) size else snapSize, deviceDeg)
                        engine.set(manual)
                        val snaps = ArrayList<ByteArray>()
                        while (running) {
                            delay(if (mode == CamMode.SINGLETAKE) 2000 else 200)
                            if (mode == CamMode.SINGLETAKE) {
                                engine.shoot(deviceDeg, still = false)?.let { snaps += it }
                                if (System.currentTimeMillis() - recStart > 10_000) running = false
                            }
                        }
                        paused = 0L
                        val saved = engine.stopVideo()
                        // the first frame of the video goes into the gallery circle
                        if (saved && capture == null) { lastUri = out.uri; camSaves.launch(Dispatchers.IO) { runCatching { android.media.MediaMetadataRetriever().run { setDataSource(ctx, out.uri); getFrameAtTime(0).also { release() } } }.getOrNull()
                            ?.let { f -> lastThumb = Bitmap.createScaledBitmap(f, 160, (160f * f.height / f.width).toInt().coerceAtLeast(1), true) } } }
                        if (capture == "video") { act?.setResult(if (saved) android.app.Activity.RESULT_OK else android.app.Activity.RESULT_CANCELED,
                            Intent().setData(out.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)); act?.finish(); return@launch }
                        if (shutterSound) runCatching { sound.play(MediaActionSound.STOP_VIDEO_RECORDING) }
                        if (snaps.isNotEmpty()) withContext(Dispatchers.Default) {
                            // Single take: the clip plus its moments, each in another look
                            val looks = listOf(null, CamFilters.all[1].m, CamFilters.all[5].m, CamFilters.all[8].m, CamFilters.all[9].m)
                            snaps.forEachIndexed { i, s -> finishPicture(Merge.decode(s, 8_000_000), "TAKE${i + 1}", looks[i % looks.size]) }
                        }
                    }
                }
            } catch (t: Throwable) {
                running = false
                note = tr("Couldn't take it: ", "Çekilemedi: ") + (t.message ?: t.javaClass.simpleName)
            }
          } finally { busy = null; running = false; countdown = 0 }
        }
    }

    // a picture while the video goes on
    fun snap() { scope.launch { engine.shoot(deviceDeg, still = false)?.let { j -> click(); withContext(Dispatchers.IO) { CameraStore.jpegBytes(ctx, j, "SNAP")?.let { lastUri = it }; lastThumb = Merge.decode(j, 120_000) } } } }
    // the shutter held: a quick video, for as long as the finger stays
    var quickVideo by remember { mutableStateOf(false) }
    fun holdStart() { if (running || busy != null || mode != CamMode.PHOTO) return; quickVideo = true; mode = CamMode.VIDEO; shutter() }
    fun holdEnd() { if (!quickVideo) return; scope.launch { var n = 0; while (!running && n++ < 40) delay(50); while (System.currentTimeMillis() - recStart < 1200) delay(50); running = false; n = 0; while (busy != null && n++ < 60) delay(50); delay(250); quickVideo = false; mode = CamMode.PHOTO } }
    // by voice
    val voice = remember { CamVoice(ctx, { if (!running) shutter() }, { if (!running) { scope.launch { if (!mode.video) { mode = CamMode.VIDEO; delay(300) }; shutter() } } }) }
    DisposableEffect(x.voice, running, sheet, dual) { if (x.voice && !running && sheet == null && !dual && granted(Manifest.permission.RECORD_AUDIO)) voice.start() else voice.stop(); onDispose { voice.stop() } }

    // the modes of the strip (Pro, Photo, Video); a swipe on the preview moves one step, from a More mode it comes back to Photo
    // the bar's modes are the person's own list (held on a More mode to add it, held on a tab to take it off); Pro, Photo and Video at first
    var stripIds by remember { mutableStateOf(prefs.getString("strip", null)?.split(',')?.mapNotNull { id -> CamMode.values().firstOrNull { it.name == id } }?.takeIf { it.isNotEmpty() } ?: CamMode.strip) }
    fun saveStrip(l: List<CamMode>) { stripIds = l; prefs.edit().putString("strip", l.joinToString(",") { it.name }).apply() }
    fun stripModes(): List<CamMode> = stripIds
    fun stepMode(dir: Int) {
        if (running || capture != null || busy != null) return
        val order = stripModes(); val at = order.indexOf(mode)
        if (at < 0) { go(CamMode.PHOTO); return }
        val i = at + dir
        if (i in order.indices) go(order[i])
    }
    fun volumeKey(up: Boolean) {
        when (volKey) {
            0 -> shutter()
            1 -> cam?.let { c -> manual = manual.copy(zoom = (manual.zoom * if (up) 1.25f else 0.8f).coerceIn(c.zoom.lower, c.zoom.upper)) }
        }
    }
    val keys = remember { FocusRequester() }
    LaunchedEffect(sheet) { if (sheet == null) runCatching { keys.requestFocus() } }

    BackHandler {
        when {
            sheet != null -> sheet = null
            bar -> bar = false
            dualRec -> {}
            quick -> quick = false
            running -> running = false
            doubleFirst != null -> doubleFirst = null
            locked -> { locked = false; focusAt = null; manual = manual.copy(lockAe = false); engine.follow(null) }
            mode != CamMode.PHOTO -> go(CamMode.PHOTO)
            else -> back()
        }
    }
    LaunchedEffect(note) { if (note != null) { delay(3000); note = null } }

    if (!camOk) {
        Column(Modifier.fillMaxSize().background(Color.Black).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            PIcon("camera", Color.White, 48.dp)
            Text(tr("Camera permission is off.", "Kamera izni kapalı."), color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp))
            Text(tr("Allow", "İzin ver"), color = Yellow, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp).clickable { ask.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) })
        }
        return
    }

    val previewUi: @Composable (Modifier) -> Unit = { pm ->
                Box(pm
                    .pointerInput(cam?.id) {
                        // one finger: a tap focuses there, a sideways swipe changes the mode; two fingers zoom
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var dx = 0f; var dy = 0f; var multi = false; var swiped = false; var long = false; val t0 = System.currentTimeMillis()
                            val slop = viewConfiguration.touchSlop
                            val swipeAt = 64.dp.toPx()
                            while (true) {
                                // held still: the focus and the light stay as they are here
                                val ev = if (!long && !multi && !swiped && abs(dx) < slop && abs(dy) < slop) withTimeoutOrNull((550 - (System.currentTimeMillis() - t0)).coerceAtLeast(1)) { awaitPointerEvent() } else awaitPointerEvent()
                                if (ev == null) {
                                    long = true; focusAt = down.position; locked = true
                                    val n = camSpot(down.position, size, if (full) aspect else 0f)
                                    if (cam?.front == true) engine.focusAt(1 - n.y, 1 - n.x) else engine.focusAt(n.y, 1 - n.x)
                                    scope.launch { delay(700); if (locked) manual = manual.copy(lockAe = true) }
                                    continue
                                }
                                val pressed = ev.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    if (bar) bar = false
                                    else if (!multi && !swiped && !long && abs(dx) < slop && abs(dy) < slop) {
                                        val p = down.position
                                        focusAt = p; locked = false; if (manual.ev != 0 && !mode.pro || manual.lockAe) manual = manual.copy(ev = if (mode.pro) manual.ev else 0, lockAe = false)
                                        val n = camSpot(p, size, if (full) aspect else 0f)
                                        if (x.track) sight.tracker = CamTracker(n.x, n.y)
                                        else if (cam?.front == true) engine.focusAt(1 - n.y, 1 - n.x) else engine.focusAt(n.y, 1 - n.x)
                                    }
                                    break
                                }
                                if (pressed.size >= 2) {
                                    multi = true
                                    val z = ev.calculateZoom()
                                    cam?.let { c -> if (z != 1f) manual = manual.copy(zoom = (manual.zoom * z).coerceIn(c.zoom.lower, c.zoom.upper)) }
                                    ev.changes.forEach { it.consume() }
                                } else if (!multi) {
                                    val ch = pressed.first(); val d = ch.positionChange(); dx += d.x; dy += d.y
                                    if (!swiped && abs(dx) > swipeAt && abs(dx) > abs(dy) * 1.5f) { swiped = true; stepMode(if (dx < 0) 1 else -1) }
                                    // up or down changes between the back and the front camera
                                    if (!swiped && x.swipeFlip && !running && abs(dy) > swipeAt * 1.4f && abs(dy) > abs(dx) * 1.5f) { swiped = true; turnOver() }
                                    if (swiped) ch.consume()
                                }
                            }
                        }
                    }) {
                    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
                    val cw = if (full) maxOf(maxWidth, maxHeight * (1f / aspect)) else maxWidth
                    AndroidView({ c -> TextureView(c).also { tv ->
                        texView[0] = tv
                        tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int) { tex = s }
                            override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) {}
                            override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean { tex = null; engine.close(); return true }
                            override fun onSurfaceTextureUpdated(s: SurfaceTexture) { if (liveSince == 0L) liveSince = System.currentTimeMillis() }
                        }
                    } }, if (full) Modifier.requiredSize(cw, cw * aspect) else Modifier.fillMaxSize(), update = { tv ->
                        val m = if (mode == CamMode.FOOD) CamFilters.food else look()
                        tv.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, m?.let { Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(it) } })
                    })
                    // what lies over the picture itself, in its own measure
                    Box(if (full) Modifier.requiredSize(cw, cw * aspect) else Modifier.fillMaxSize()) {
                        wave?.second?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = androidx.compose.ui.graphics.FilterQuality.None) }
                        CamPage(sight.page); CamMarks(sight)
                    }
                    }
                    // dual exposure: the first picture over the preview
                    doubleFirst?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize().alpha(doubleMix * .8f), contentScale = ContentScale.Crop) }
                    peak?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
                    // Astro and Star trails: the picture as it gathers light
                    live?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    Canvas(Modifier.fillMaxSize()) {
                        val line = Color.White.copy(alpha = .45f)
                        if (grid) for (i in 1..2) {
                            drawLine(line, Offset(size.width * i / 3, 0f), Offset(size.width * i / 3, size.height), 1.5f)
                            drawLine(line, Offset(0f, size.height * i / 3), Offset(size.width, size.height * i / 3), 1.5f)
                        }
                        if (level) {
                            val tilt = if (abs(roll) < 45) roll else if (roll > 0) roll - 90 else roll + 90
                            val ok = abs(tilt) < 1.5f; val cx = size.width / 2; val cy = size.height / 2; val r = size.width / 5
                            val a = Math.toRadians(tilt.toDouble())
                            drawLine(if (ok) Yellow else Color.White, Offset(cx - r * kotlin.math.cos(a).toFloat(), cy - r * kotlin.math.sin(a).toFloat()), Offset(cx + r * kotlin.math.cos(a).toFloat(), cy + r * kotlin.math.sin(a).toFloat()), 2.5f)
                        }
                        if (mode == CamMode.FOOD) drawCircle(Color.White.copy(alpha = .6f), size.minDimension * .3f, center, style = Stroke(2f))
                    }
                    focusAt?.takeIf { sight.tracker == null }?.let { f -> CamFocus(f, locked, manual.ev, cam?.evRange?.lower ?: -8, cam?.evRange?.upper ?: 8) { manual = manual.copy(ev = it, lockAe = false) } }
                    LaunchedEffect(focusAt, locked, manual.ev) { if (focusAt != null && !locked) { delay(3000); focusAt = null } }
                    wave?.first?.let { Image(it.asImageBitmap(), null, Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 66.dp).size(150.dp, 80.dp), contentScale = ContentScale.FillBounds) }
                    hist?.let { hg ->
                        Canvas(Modifier.align(Alignment.TopStart).padding(10.dp).size(110.dp, 50.dp).background(Color(0x66000000))) {
                            val m = (hg.maxOrNull() ?: 1).coerceAtLeast(1); val bw = size.width / hg.size
                            hg.forEachIndexed { i, v -> val hh = size.height * v / m; drawRect(Color.White.copy(alpha = .8f), Offset(i * bw, size.height - hh), androidx.compose.ui.geometry.Size(bw, hh)) }
                        }
                    }
                    if (flashScreen) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)))
                    CamCount(countdown, turn, Modifier.align(Alignment.Center))
                    CamFreeze(freeze, flipping, liveSince > 0L) { freeze = null; flipping = false }
                    (busy ?: note)?.let { Text(it, color = Color.White, fontSize = 14.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = if (full) 90.dp else 12.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xAA000000)).padding(horizontal = 14.dp, vertical = 6.dp)) }
                    if (running && mode.video) {
                        val s by androidx.compose.runtime.produceState(0L, recStart, paused) { while (true) { value = ((if (paused > 0) paused else System.currentTimeMillis()) - recStart - pausedSum) / 1000; delay(500) } }
                        Text((if (paused > 0) "❚❚ " else "● ") + "${s / 60}:${"%02d".format(s % 60)}", color = Color(0xFFFF3B30), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = if (full) 48.dp else 12.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xAA000000)).padding(horizontal = 12.dp, vertical = 4.dp))
                        if (x.meterSound && mode != CamMode.HYPERLAPSE && mode != CamMode.SLOWMO && mode != CamMode.SUPERSLOW) CamLoud({ engine.loudness() }, Modifier.align(Alignment.TopEnd).padding(top = if (full) 84.dp else 48.dp, end = 12.dp))
                    }
                }
    }

    Box(Modifier.fillMaxSize().background(Color.Black).focusRequester(keys).focusable().onPreviewKeyEvent { e ->
        // the volume keys: take a picture (or start / stop a video), zoom, or stay the volume (Settings > Volume keys)
        val code = e.nativeKeyEvent.keyCode
        if (volKey == 2 || sheet != null || (code != android.view.KeyEvent.KEYCODE_VOLUME_UP && code != android.view.KeyEvent.KEYCODE_VOLUME_DOWN)) return@onPreviewKeyEvent false
        val ne = e.nativeKeyEvent
        if (ne.action == android.view.KeyEvent.ACTION_DOWN && (ne.repeatCount == 0 || volKey == 1)) volumeKey(code == android.view.KeyEvent.KEYCODE_VOLUME_UP)
        true
    }) {
        if (full && !dual) previewUi(Modifier.fillMaxSize())
        CamWatch(x, sight, engine, { texView[0] }, mode, cam?.front == true, sheet == null && !running && busy == null && !dual && !bursting, running, { if (countdown == 0) { if (timer == 0) timer = 3; shutter() } })
        Column(Modifier.fillMaxSize()) {
            // top: small signs of what is on, nothing to press (Samsung's order: the settings themselves open from the bottom)
            Row(Modifier.fillMaxWidth().then(if (full && !dual) Modifier.background(Color(0x33000000)) else Modifier).statusBarsPadding().height(40.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                @Composable fun sign(k: String, on: Boolean = true) = CamIcon(k, if (on) Yellow else Color.White, 18.dp, Modifier.graphicsLayer { rotationZ = turn })
                if (flash > 0) sign(if (flash == 1) "flashauto" else "flash"); if (timer > 0) sign("timer"); if (motionOn && mode == CamMode.PHOTO) sign("motion"); if (filter != 0) sign("filters"); if (x.beauty.on) sign("face")
                if (x.voice) sign("mic"); if (x.track) sign("track"); if (locked) sign("lock"); if (x.steady && mode.video) sign("steady"); if (x.framing && mode == CamMode.VIDEO) sign("frame")
                Spacer(Modifier.weight(1f))
                if (mode.video && !dual) Text(listOf("FHD", "UHD", "8K", "HD")[x.vres.coerceIn(0, 3)] + " · " + x.vfps + if (x.hdr && cam?.hlg == true) " · HDR" else "", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            if (dual) Box(Modifier.fillMaxWidth().weight(1f)) { CamDual(x, cams, deviceDeg, mirror, hevc, granted(Manifest.permission.RECORD_AUDIO), shutterSound, { u, b -> lastUri = u ?: lastUri; if (b != null) lastThumb = b }) { dualRec = it } }
            // the preview: the whole screen behind the controls in Full, else a box of the chosen shape
            else if (full) Spacer(Modifier.weight(1f)) else Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                previewUi(Modifier.fillMaxWidth().aspectRatio(if (ratio == "1:1" && !mode.video) 1f else 1f / aspect))
            }

            // what the camera noticed: a code to open, a page to scan, the dark
            if (!dual) Box(Modifier.fillMaxWidth().padding(bottom = 6.dp), contentAlignment = Alignment.Center) {
                val c = sight.code; var last by remember { mutableStateOf<CamCode?>(null) }; if (c != null) last = c
                CamPill(c != null && !running, last?.icon ?: "globe", last?.label.orEmpty(), close = { sight.shut = c?.raw.orEmpty(); sight.code = null }) { last?.open?.invoke(ctx) }
                CamPill(c == null && sight.page != null && !running && busy == null, "doc", tr("Scan", "Tara")) { scanPage() }
                CamPill(c == null && sight.page == null && sight.dark && x.smart && mode == CamMode.PHOTO && !running && busy == null, "moon", tr("Night", "Gece")) { go(CamMode.NIGHT) }
            }

            // Pro: ISO, speed, EV, focus, white balance
            if (mode == CamMode.PRO || mode == CamMode.PROVIDEO || mode == CamMode.RAW) cam?.let { c -> ProPanel(c, manual, proParam, { proParam = it }) { manual = it } }

            // mode options
            if (!running) ModeOptions(mode, nightFrames, { nightFrames = it }, rawFrames, { rawFrames = it }, astroMin, { astroMin = it; prefs.edit().putInt("astro_min", it).apply() },
                starMin, { starMin = it; prefs.edit().putInt("star_min", it).apply() }, trailsSec, { trailsSec = it },
                hyperSpeed, { hyperSpeed = it }, doubleMix, { doubleMix = it }, cam,
                portraitFx, { portraitFx = it; prefs.edit().putInt("portrait_fx", it).apply() }, portraitLevel, { portraitLevel = it; prefs.edit().putInt("portrait_level", it).apply() })

            // the lens stops, and at their right the quick settings, which open into one bar over them
            if (!dual) Box(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 12.dp)) {
                androidx.compose.animation.AnimatedVisibility(!bar, enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)), exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(100))) {
                    cam?.let { c -> CamZoom(c.zoom.lower, c.zoom.upper, manual.zoom, turn, x.haptic, { zoomTo(it) }) { zoomJob?.cancel(); manual = manual.copy(zoom = it) } }
                }
                if (!running) CamBar(bar, { bar = it }, turn, Modifier.align(Alignment.CenterEnd)) {
                    CamButton("gear", false, turn, size = 40.dp) { bar = false; sheet = "settings" }
                    if (cam?.flash == true || cam?.front == true) CamButton(when (flash) { 0 -> "flashoff"; 1 -> "flashauto"; else -> "flash" }, flash != 0, turn, if (flash == 3) "T" else null, 40.dp) { flash = if (cam?.front == true) (flash.coerceAtMost(2) + 1) % 3 else (flash + 1) % 4; saveSettings() }
                    if (!mode.video) CamButton("timer", timer > 0, turn, if (timer > 0) "$timer" else null, 40.dp) { timer = when (timer) { 0 -> 2; 2 -> 5; 5 -> 10; else -> 0 } }
                    if (!mode.video) CamWord(if (ratio == "Full") tr("Full", "Tam") else ratio, false, turn) { hold(); ratio = when (ratio) { "Full" -> "9:16"; "9:16" -> "3:4"; "3:4" -> "1:1"; else -> "Full" }; saveSettings() }
                    if (!mode.video) CamWord(mpLabel(cam), highRes, turn) { highRes = !highRes; saveSettings() }
                    if (mode.video) CamWord(listOf("FHD", "UHD", "8K", "HD")[x.vres.coerceIn(0, 3)], false, turn) { x.vres = when (x.vres) { 3 -> 0; 0 -> 1; 1 -> if (cam?.videoSizes?.any { it.width >= 7680 } == true) 2 else 3; else -> 3 } }
                    if (mode.video) CamWord("${x.vfps}", false, turn) { x.vfps = when (x.vfps) { 24 -> 30; 30 -> 60; 60 -> if (cam?.highSpeedFor(120)?.second == 120 && x.vres == 0) 120 else 24; else -> 24 } }
                    if (mode.video && cam?.superSteady == true) CamButton("steady", x.steady, turn, size = 40.dp) { x.steady = !x.steady }
                    if (mode == CamMode.VIDEO) CamButton("frame", x.framing, turn, size = 40.dp) { x.framing = !x.framing }
                    if (mode == CamMode.PHOTO || mode == CamMode.PRO) CamButton("motion", motionOn, turn, size = 40.dp) { motionOn = !motionOn; saveSettings() }
                    CamButton("filters", filter != 0 || !x.tune.plain, turn, size = 40.dp) { bar = false; sheet = "filters" }
                    if (!mode.video) CamButton("face", x.beauty.on, turn, size = 40.dp) { bar = false; sheet = "beauty" }
                    CamButton("track", x.track, turn, size = 40.dp) { x.track = !x.track; if (!x.track) { sight.tracker = null; sight.box = null; engine.follow(null) } }
                }
            }

            // gallery, shutter, switch; while a video records: pause, stop, and a picture
            if (!dual) Row(Modifier.fillMaxWidth().padding(horizontal = 34.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                if (running && mode.video) {
                    if (Build.VERSION.SDK_INT >= 24 && mode != CamMode.SINGLETAKE) CamButton(if (paused > 0) "play" else "pause", false, turn, size = 54.dp, back = true) {
                        if (paused > 0) { if (engine.resume()) { pausedSum += System.currentTimeMillis() - paused; paused = 0L } } else if (engine.pause()) paused = System.currentTimeMillis()
                    } else Spacer(Modifier.size(54.dp))
                } else if (secure || capture != null) Spacer(Modifier.size(54.dp)) else CamThumb(lastThumb, turn, pending > 0) { openLast() }
                CamShutter(mode.video, running, busy != null && !running, shots, capture == null && x.holdVideo && mode == CamMode.PHOTO && !running, x.haptic, act = ShutterDo({ if (bursting) bursting = false else shutter() }, { holdStart() }, { holdEnd() }, { burst() }, { bursting = false }))
                if (running && mode.video) { if (engine.canSnap && mode != CamMode.SINGLETAKE) Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White).clickable { snap() }) } else Spacer(Modifier.size(54.dp)) }
                else CamFlip(turn) { turnOver() }
            }

            // the modes run along the foot of the screen, the one in use in a soft pill; the rest are under More
            if (capture == null) Row(Modifier.fillMaxWidth().alpha(if (running || dualRec) 0f else 1f).navigationBarsPadding().padding(top = 7.dp, bottom = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                stripModes().forEach { m -> ModeTab(m.label, mode == m, hold = { if (!running && stripIds.size > 1) { saveStrip(stripIds - m); if (mode == m) go(stripIds.first()) } }) { if (!dualRec) go(m) } }
                ModeTab(if (mode.more && mode !in stripIds) mode.label else tr("More", "Daha fazla"), mode.more && mode !in stripIds) { if (!running && !dualRec) sheet = "more" }
            } else Spacer(Modifier.navigationBarsPadding().height(14.dp))
        }
        if (x.floating && !dual && sheet == null) CamFloat(x, mode.video) { shutter() }
        // the selfie flash: the whole screen warm white
        if (screenLight) Box(Modifier.fillMaxSize().background(Color(0xFFFFF3E0)))
        CamGlow(x.glow && cam?.front == true && !dual && busy == null && sheet == null && !screenLight && !blackout, screenLight || blackout, act, { engine.autoIso }, { engine.autoExp })
        if (running && mode.video && !blackout) CamDim(turn) { blackout = true }
        if (blackout && running) CamBlack(act, { (if (paused > 0) paused else System.currentTimeMillis()) - recStart - pausedSum }) { blackout = false }
        LaunchedEffect(running) { if (!running) blackout = false }

        // More modes, the camera settings and the filters
        when (sheet) {
            "settings" -> {
                // the phone's camera app: capture requests of other apps, the camera key and the double press of the power key open here
                var defRev by remember { mutableIntStateOf(0) }
                val isDef = remember(defRev) { com.umutk.pulse.extraIsDefault(ctx, "CameraLauncher") }
                val sections = listOf(
                    CamSection(tr("Pictures", "Fotoğraflar"), listOfNotNull(
                        CamSet.Toggle(tr("Motion photo", "Hareketli fotoğraf"), null, motionOn) { motionOn = it; saveSettings() },
                        CamSet.Choice(tr("Motion photo length", "Hareketli fotoğraf uzunluğu"), listOf(tr("Short (2.5 s)", "Kısa (2,5 sn)"), tr("Standard (4 s)", "Standart (4 sn)"), tr("Long (5.5 s)", "Uzun (5,5 sn)")), motionLen) { motionLen = it; saveSettings() },
                        CamSet.Choice(tr("Picture quality", "Fotoğraf kalitesi"), listOf(tr("Maximum", "En yüksek"), tr("High", "Yüksek"), tr("Standard", "Standart")), quality) { quality = it; saveSettings() },
                        CamSet.Toggle(tr("Save selfies as previewed", "Özçekimleri önizlendiği gibi kaydet"), null, mirror) { mirror = it; saveSettings() },
                        CamSet.Toggle(tr("Save RAW copies (Pro)", "RAW kopyaları kaydet (Pro)"), null, rawToo) { rawToo = it; saveSettings() },
                        CamSet.Toggle(tr("Enhance", "İyileştirme"), null, enhance) { enhance = it; saveSettings() },
                        if (enhance) CamSet.Toggle(tr("Far zoom detail", "Uzak yakınlaştırma ayrıntısı"), null, x.farDetail) { x.farDetail = it } else null,
                        if (Build.VERSION.SDK_INT >= 28) CamSet.Toggle(tr("High efficiency pictures", "Yüksek verimli fotoğraflar"), "HEIF", x.heif) { x.heif = it } else null,
                        CamSet.Toggle(camGlowName(), null, x.glow) { x.glow = it },
                        CamSet.Toggle(tr("Scene optimiser", "Sahne iyileştirici"), null, x.smart) { x.smart = it },
                        CamSet.Toggle(tr("Composition guide", "Kompozisyon kılavuzu"), null, x.guide) { x.guide = it },
                        CamSet.Toggle(tr("Scan QR codes", "QR kodlarını tara"), null, x.codes) { x.codes = it },
                        CamSet.Toggle(tr("Scan documents", "Belgeleri tara"), null, x.docs) { x.docs = it },
                        if (cam?.lensFix == true) CamSet.Toggle(tr("Lens distortion correction", "Lens bozulmasını düzelt"), null, x.lensFix) { x.lensFix = it } else null,
                    )),
                    CamSection(tr("Watermark", "Filigran"), listOfNotNull(
                        CamSet.Toggle(tr("Watermark", "Filigran"), null, watermark) { watermark = it; saveSettings() },
                        if (watermark) CamSet.Toggle(tr("Model name", "Model adı"), Build.MODEL, x.markModel) { x.markModel = it } else null,
                        if (watermark) CamSet.Toggle(tr("Date and time", "Tarih ve saat"), null, x.markDate) { x.markDate = it } else null,
                        if (watermark) CamSet.Action(tr("Text", "Yazı"), null, content = { CamText(x.markText) { x.markText = it } }) {} else null,
                        if (watermark) CamSet.Choice(tr("Place", "Yer"), listOf(tr("Bottom left", "Sol alt"), tr("Bottom centre", "Alt orta"), tr("Bottom right", "Sağ alt"), tr("Top left", "Sol üst")), x.markPlace) { x.markPlace = it } else null,
                    )),
                    CamSection(tr("Shutter", "Deklanşör"), listOf(
                        CamSet.Choice(tr("Swipe shutter down to", "Deklanşörü aşağı kaydırınca"), listOf(tr("Take burst shots", "Seri çekim yap"), tr("Create GIF", "GIF oluştur")), x.swipeShutter) { x.swipeShutter = it },
                        CamSet.Toggle(tr("Hold shutter for a quick video", "Basılı tutunca hızlı video"), null, x.holdVideo) { x.holdVideo = it },
                        CamSet.Toggle(tr("Floating shutter button", "Hareketli deklanşör düğmesi"), null, x.floating) { x.floating = it },
                        CamSet.Toggle(tr("Voice commands", "Sesli komutlar"), tr("Smile · Cheese · Record video", "Gülümse · Çek · Video çek"), x.voice) { x.voice = it },
                        CamSet.Toggle(tr("Show palm (selfie)", "Avuç göster (özçekim)"), null, x.palm) { x.palm = it },
                        CamSet.Toggle(tr("Vibration feedback", "Titreşim"), null, x.haptic) { x.haptic = it },
                    )),
                    CamSection(tr("Videos", "Videolar"), listOfNotNull(
                        CamSet.Choice(tr("Video size", "Video boyutu"), listOf("FHD 1080p", "UHD 4K", "8K", "HD 720p"), x.vres) { x.vres = it },
                        CamSet.Choice(tr("Frame rate", "Kare hızı"), listOf("24 fps", "30 fps", "60 fps", "120 fps"), listOf(24, 30, 60, 120).indexOf(x.vfps).coerceAtLeast(0)) { x.vfps = listOf(24, 30, 60, 120)[it] },
                        CamSet.Toggle(tr("Auto FPS", "Otomatik kare hızı"), null, x.autoFps) { x.autoFps = it },
                        CamSet.Toggle(tr("High bitrate", "Yüksek bit hızı"), null, x.highBit) { x.highBit = it },
                        if (cam?.hlg == true) CamSet.Toggle(tr("HDR video", "HDR video"), "HLG · 10 bit", x.hdr) { x.hdr = it } else null,
                        if (cam?.superSteady == true) CamSet.Toggle(tr("Super steady", "Süper sabit"), null, x.steady) { x.steady = it } else null,
                        CamSet.Toggle(tr("Auto framing", "Otomatik kadraj"), null, x.framing) { x.framing = it },
                        CamSet.Toggle(tr("High efficiency video", "Yüksek verimli video"), "HEVC", hevc) { hevc = it; saveSettings() },
                        CamSet.Toggle(tr("Video stabilisation", "Video sabitleme"), null, stabilise) { stabilise = it; saveSettings() },
                        CamSet.Choice(tr("Microphone", "Mikrofon"), listOf(tr("All around", "Her yön"), tr("Front", "Ön"), tr("Rear", "Arka"), tr("USB or Bluetooth", "USB veya Bluetooth")), x.mic) { x.mic = it },
                        if (Build.VERSION.SDK_INT >= 29) CamSet.Toggle(tr("Zoom-in mic", "Yakınlaşan mikrofon"), null, x.zoomMic) { x.zoomMic = it } else null,
                        CamSet.Toggle(tr("Audio level", "Ses düzeyi"), null, x.meterSound) { x.meterSound = it },
                    )),
                    CamSection(tr("Settings to keep", "Korunacak ayarlar"), listOf(
                        CamSet.Toggle(tr("Camera mode", "Kamera modu"), null, keepMode) { keepMode = it; saveSettings() },
                        CamSet.Toggle(tr("Filters", "Filtreler"), null, x.keepFilter) { x.keepFilter = it },
                        CamSet.Toggle(tr("Front or back camera", "Ön veya arka kamera"), null, x.keepFront) { x.keepFront = it },
                    )),
                    CamSection(tr("General", "Genel"), listOfNotNull(
                        CamSet.Toggle(tr("Tracking auto-focus", "Takipli otomatik odak"), null, x.track) { x.track = it; if (!it) { sight.tracker = null; sight.box = null; engine.follow(null) } },
                        CamSet.Choice(tr("Metering", "Ölçüm"), listOf(tr("Centre-weighted", "Merkez ağırlıklı"), tr("Matrix", "Matris"), tr("Spot", "Nokta")), x.metering) { x.metering = it },
                        CamSet.Toggle(tr("Swipe up or down to switch cameras", "Yukarı/aşağı kaydırarak kamera değiştir"), null, x.swipeFlip) { x.swipeFlip = it },
                        if (CameraStore.hasCard(ctx)) CamSet.Choice(tr("Storage location", "Depolama yeri"), listOf(tr("Internal storage", "Dahili depolama"), tr("SD card", "SD kart")), if (x.card) 1 else 0) { x.card = it == 1 } else null,
                        CamSet.Choice(tr("Volume keys", "Ses tuşları"), listOf(tr("Take pictures or record videos", "Fotoğraf çek veya video kaydet"), tr("Zoom in or out", "Yakınlaştır veya uzaklaştır"), tr("Control system volume", "Sistem sesini ayarla")), volKey) { volKey = it; saveSettings() },
                        CamSet.Toggle(tr("Grid lines", "Kılavuz çizgileri"), null, grid) { grid = it; saveSettings() },
                        CamSet.Toggle(tr("Level", "Su terazisi"), null, level) { level = it; saveSettings() },
                        CamSet.Toggle(tr("Location tags", "Konum etiketleri"), null, geotag) { on ->
                            geotag = on; saveSettings()
                            if (on && ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
                                ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                                askLoc.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION))
                        },
                        CamSet.Toggle(tr("Shutter sound", "Deklanşör sesi"), null, shutterSound) { shutterSound = it; saveSettings() },
                    )),
                    CamSection(tr("Pro", "Pro"), listOfNotNull(
                        CamSet.Toggle(tr("Focus peaking", "Odak vurgusu"), null, peaking) { peaking = it; saveSettings() },
                        CamSet.Toggle(tr("Histogram", "Histogram"), null, histo) { histo = it; saveSettings() },
                        CamSet.Choice(tr("Exposure monitor", "Pozlama monitörü"), listOf(tr("Off", "Kapalı"), tr("Zebra", "Zebra"), tr("False colour", "Yanlış renk"), tr("Waveform", "Dalga biçimi")), x.aid) { x.aid = it },
                        if (FlowPack.supported) CamSet.Action(tr("AI alignment (Night)", "Yapay zeka hizalama (Gece)"), content = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                            val load = aiLoad
                            when {
                                load != null -> Text((load * 100).toInt().let { tr("$it%", "%$it") }, color = Yellow, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                aiHave -> {
                                    Box(Modifier.size(36.dp).clip(CircleShape).clickable { FlowPack.delete(ctx); aiHave = false }, contentAlignment = Alignment.Center) { PIcon("delete", Color.White, 20.dp) }
                                    Spacer(Modifier.width(8.dp))
                                    PSwitch(aiAlign, { aiAlign = it; prefs.edit().putBoolean("aialign", it).apply() })
                                }
                                else -> Row(Modifier.clip(RoundedCornerShape(50)).clickable {
                                    aiLoad = 0f
                                    scope.launch {
                                        val ok = FlowPack.download(ctx) { p -> scope.launch { aiLoad = p } }
                                        aiLoad = null; aiHave = ok && FlowPack.installed(ctx)
                                        if (!ok) android.widget.Toast.makeText(ctx, tr("Download failed", "İndirilemedi"), android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PIcon("download", Yellow, 18.dp); Spacer(Modifier.width(6.dp))
                                    Text("${FlowPack.SIZE_MB} MB", color = Yellow, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                            }
                        }) {} else null,
                    )),
                    CamSection(tr("Other", "Diğer"), listOf(
                        CamSet.Action(tr("Default camera", "Varsayılan kamera"), if (isDef) tr("On", "Açık") else tr("Make default", "Varsayılan yap"), accent = !isDef) {
                            if (!isDef) com.umutk.pulse.extraSetDefault(ctx, "CameraLauncher") { defRev++ }
                        },
                        CamSet.Action(tr("Reset settings", "Ayarları sıfırla"), null, accent = false) {
                            motionOn = true; motionLen = 1; quality = 0; mirror = true; rawToo = false; watermark = false
                            x.reset(); filter = 0; hevc = false; stabilise = true
                            volKey = 0; keepMode = false; grid = true; level = true; geotag = false; shutterSound = true
                            peaking = true; histo = true
                            saveSettings()
                        },
                    )),
                )
                CameraSettingsPage(tr("Camera settings", "Kamera ayarları"), sections) { sheet = null }
            }
            "more" -> Sheet({ sheet = null }) {
                Text(tr("More", "Daha fazla"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
                CamMode.moreModes.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        row.forEach { m ->
                            val on = mode == m
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).combinedClickable(onLongClick = { saveStrip(if (m in stripIds) stripIds - m else stripIds + m) }) { go(m); sheet = null }.padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(52.dp).clip(CircleShape).background(if (on) Yellow else Color(0x33FFFFFF)).then(if (m in stripIds) Modifier.border(2.dp, Yellow, CircleShape) else Modifier), contentAlignment = Alignment.Center) {
                                    PIcon(m.icon, if (on) Color.Black else Color.White, 24.dp)
                                }
                                Text(m.label, color = if (on) Yellow else Color.White, fontSize = 11.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp))
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            "filters" -> Sheet({ sheet = null }) {
                val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u -> if (u != null) scope.launch {
                    // the colours of any picture become a filter
                    val l = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 8 }) }?.let { MyFilters.add(ctx, it) } }.getOrNull() }
                    if (l != null) { mine = l; filter = CamFilters.all.size + l.size - 1 }
                } }
                CamFilterSheet(filters, filter, mine.size, x.tune, lastThumb, { filter = it }, { x.tune = it }, { pick.launch("image/*") }) { k -> mine = MyFilters.remove(ctx, k); filter = 0 }
            }
            "beauty" -> Sheet({ sheet = null }) { CamBeautySheet(x.beauty) { x.beauty = it } }
        }
    }
}

private val CamMode.pro get() = this == CamMode.PRO || this == CamMode.PROVIDEO || this == CamMode.RAW

/** A point of the preview box as 0..1 of the picture; [aspect] above 0 when the picture is wider than the box and cut at its sides. */
private fun camSpot(p: Offset, box: androidx.compose.ui.unit.IntSize, aspect: Float): Offset {
    if (aspect <= 0f) return Offset(p.x / box.width, p.y / box.height)
    val w = maxOf(box.width.toFloat(), box.height / aspect); val h = w * aspect
    return Offset(((p.x + (w - box.width) / 2) / w).coerceIn(0f, 1f), ((p.y + (h - box.height) / 2) / h).coerceIn(0f, 1f))
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun ModeTab(label: String, on: Boolean, hold: (() -> Unit)? = null, click: () -> Unit) {
    // the chosen mode brightens and grows a little, smoothly
    val k by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, androidx.compose.animation.core.tween(220), label = "mode")
    Text(label, color = Color.White.copy(alpha = .7f + .3f * k), fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = .2f * k)).combinedClickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onLongClick = hold) { click() }.padding(horizontal = 14.dp, vertical = 7.dp))
}

@Composable
private fun SetRow(label: String, on: Boolean, set: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f)); PSwitch(on, set)
    }

@Composable
private fun Sheet(close: () -> Unit, content: @Composable () -> Unit) {
    // it rises from the bottom and the scrim fades in (it used to appear at once)
    val k = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { k.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .86f, stiffness = 420f)) }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = k.value.coerceIn(0f, 1f) }.background(Color(0x33000000)).clickable { close() }) {
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().graphicsLayer { translationY = (1f - k.value) * 420.dp.toPx() }
            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Color(0x99000000))
            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {}.navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(18.dp)) { content() }
    }
}

@Composable
private fun Chip(label: String, on: Boolean, click: () -> Unit) =
    Text(label, color = if (on) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) Yellow else Color(0x33FFFFFF)).clickable { click() }.padding(horizontal = 12.dp, vertical = 6.dp))

/** The small options of a mode (frame count, duration, speed, blend). */
@Composable
private fun ModeOptions(mode: CamMode, night: Int, setNight: (Int) -> Unit, raw: Int, setRaw: (Int) -> Unit, astro: Int, setAstro: (Int) -> Unit,
                        star: Int, setStar: (Int) -> Unit, trails: Int, setTrails: (Int) -> Unit, hyper: Int, setHyper: (Int) -> Unit, mix: Float, setMix: (Float) -> Unit, cam: CamInfo?,
                        pfx: Int, setPfx: (Int) -> Unit, plv: Int, setPlv: (Int) -> Unit) {
    val has = mode in setOf(CamMode.PORTRAIT, CamMode.NIGHT, CamMode.RAW, CamMode.ASTRO, CamMode.STARTRAILS, CamMode.TRAILS, CamMode.HYPERLAPSE, CamMode.SLOWMO, CamMode.SUPERSLOW, CamMode.DOUBLE)
    if (!has) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        when (mode) {
            // Samsung's portrait effects: blur, studio (a dark blurred background), colour point (a grey background), low-key mono
            CamMode.PORTRAIT -> {
                listOf(Portrait.BLUR to tr("Blur", "Bulanık"), Portrait.STUDIO to tr("Studio", "Stüdyo"), Portrait.COLOR to tr("Color point", "Renk noktası"),
                    Portrait.LOWKEY to tr("Low-key mono", "Karanlık mono")).forEach { (id, t) -> Chip(t, pfx == id) { setPfx(id) } }
                if (pfx == Portrait.BLUR || pfx == Portrait.STUDIO) Box(Modifier.width(120.dp)) { PSlider(plv.toFloat(), { setPlv(it.roundToInt()) }, 1f..7f) {} }
            }
            CamMode.NIGHT -> listOf(4, 8, 16).forEach { n -> Chip(tr("$n frames", "$n kare"), night == n) { setNight(n) } }
            CamMode.RAW -> listOf(1, 4, 8).forEach { n -> Chip(tr("$n frames", "$n kare"), raw == n) { setRaw(n) } }
            CamMode.ASTRO -> listOf(0, 1, 2, 4, 8).forEach { n -> Chip(if (n == 0) tr("Auto", "Otomatik") else tr("$n min", "$n dk"), astro == n) { setAstro(n) } }
            // the time, and how long its time-lapse video plays (one 12 s frame each, 25 a second: 1 hour plays in 12 s)
            CamMode.STARTRAILS -> listOf(15, 30, 60, 120).forEach { n -> Chip((if (n < 60) tr("$n min", "$n dk") else tr("${n / 60} h", "${n / 60} sa")) + " · ${n / 5} s", star == n) { setStar(n) } }
            CamMode.TRAILS -> listOf(10, 30, 60, 120).forEach { n -> Chip(if (n < 60) tr("$n s", "$n sn") else tr("${n / 60} min", "${n / 60} dk"), trails == n) { setTrails(n) } }
            CamMode.HYPERLAPSE -> listOf(5, 10, 15, 30, 60).forEach { n -> Chip("${n}×", hyper == n) { setHyper(n) } }
            CamMode.SLOWMO, CamMode.SUPERSLOW -> Chip(cam?.highSpeedFor(if (mode == CamMode.SLOWMO) 120 else 960)?.second?.let { "$it fps" } ?: tr("Not supported", "Desteklenmiyor"), true) {}
            else -> { Text(tr("Blend", "Karışım"), color = Color.White, fontSize = 13.sp); Box(Modifier.width(200.dp)) { PSlider(mix, setMix, .1f..1f) {} } }
        }
    }
}

/** Samsung Pro's row: tap a setting, slide it; "A" puts it back to automatic. */
@Composable
private fun ProPanel(c: CamInfo, m: Manual, param: String, setParam: (String) -> Unit, set: (Manual) -> Unit) {
    fun shutterText(ns: Long) = if (ns >= 1_000_000_000L) "${"%.1f".format(ns / 1e9).removeSuffix(".0")}\"" else "1/${(1e9 / ns).roundToInt()}"
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("iso" to ("ISO" to (m.iso?.toString() ?: "A")), "speed" to (tr("Speed", "Hız") to (m.exposureNs?.let { shutterText(it) } ?: "A")),
                "ev" to ("EV" to "%+.1f".format(m.ev * c.evStep)), "focus" to (tr("Focus", "Odak") to (m.focus?.let { if (it == 0f) "∞" else "%.0f".format(it * 100) } ?: "AF")),
                "wb" to ("WB" to when (m.awb) { CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT -> "☀"; CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT -> "☁"
                    CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT -> "💡"; CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT -> "▤"; CaptureRequest.CONTROL_AWB_MODE_SHADE -> "⛱"; else -> m.kelvin?.let { "${it}K" } ?: "A" })
            ).forEach { (id, p) ->
                Column(Modifier.clickable { setParam(id) }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(p.first, color = if (param == id) Yellow else Color.White.copy(alpha = .7f), fontSize = 11.sp)
                    Text(p.second, color = if (param == id) Yellow else Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            // the ready-made lights beside the temperature
            if (param == "wb") Text("☀", color = Color.White, fontSize = 16.sp, modifier = Modifier.clickable { val l = listOf(CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT, CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT, CaptureRequest.CONTROL_AWB_MODE_SHADE, CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT, CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT)
                set(m.copy(kelvin = null, awb = l[(l.indexOf(m.awb) + 1) % l.size])) }.padding(6.dp))
            Text("A", color = Yellow, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable {
                set(when (param) { "iso" -> m.copy(iso = null); "speed" -> m.copy(exposureNs = null); "ev" -> m.copy(ev = 0); "focus" -> m.copy(focus = null); else -> m.copy(awb = CaptureRequest.CONTROL_AWB_MODE_AUTO, kelvin = null) })
            }.padding(10.dp))
            Box(Modifier.weight(1f)) {
                when (param) {
                    "iso" -> { val lo = ln(c.iso.lower.toFloat()); val hi = ln(c.iso.upper.toFloat())
                        PSlider(((ln((m.iso ?: 100).toFloat()) - lo) / (hi - lo)).coerceIn(0f, 1f), { v -> set(m.copy(iso = exp(lo + v * (hi - lo)).roundToInt())) }, 0f..1f) {} }
                    "speed" -> { val lo = ln(c.exposure.lower.toFloat()); val hi = ln(minOf(c.exposure.upper, 30_000_000_000L).toFloat())
                        PSlider(((ln((m.exposureNs ?: 10_000_000L).toFloat()) - lo) / (hi - lo)).coerceIn(0f, 1f), { v -> set(m.copy(exposureNs = exp(lo + v * (hi - lo)).toLong())) }, 0f..1f) {} }
                    "ev" -> PSlider(m.ev.toFloat(), { v -> set(m.copy(ev = v.roundToInt())) }, c.evRange.lower.toFloat()..c.evRange.upper.toFloat().coerceAtLeast(c.evRange.lower + 1f)) {}
                    "focus" -> PSlider(m.focus ?: 0f, { v -> set(m.copy(focus = v)) }, 0f..1f) {}
                    "wb" -> PSlider((m.kelvin ?: 5500).toFloat(), { v -> set(m.copy(kelvin = (v / 100).roundToInt() * 100)) }, 2300f..10000f) {}
                    else -> Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(CaptureRequest.CONTROL_AWB_MODE_AUTO to "Auto", CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT to tr("Daylight", "Gün ışığı"),
                            CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT to tr("Cloudy", "Bulutlu"), CaptureRequest.CONTROL_AWB_MODE_SHADE to tr("Shade", "Gölge"),
                            CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT to tr("Bulb", "Ampul"), CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT to tr("Fluorescent", "Floresan"))
                            .forEach { (v, n) -> Chip(n, m.awb == v) { set(m.copy(awb = v)) } }
                    }
                }
            }
        }
    }
}

/** RAW frames averaged into one DNG in DCIM/Pulse; null when the camera gives no RAW. */
private suspend fun saveDng(ctx: Context, engine: CameraEngine, n: Int, deviceDeg: Int, jpegTo: ((ByteArray) -> Unit)? = null): Uri? {
    val buf = java.io.ByteArrayOutputStream()
    if (!engine.rawStack(n, deviceDeg, jpegTo) { buf }) return null
    return CameraStore.save(ctx, "PULSE_${CameraStore.stamp()}_RAW.dng", "image/x-adobe-dng") { it.write(buf.toByteArray()) }
}

/**
 * Hands a capture request's picture back: written to the address the app gave (EXTRA_OUTPUT), or, with none, a small picture in "data".
 * The picture is not put in the gallery: it belongs to the app that asked.
 */
private fun handBackPicture(act: android.app.Activity?, jpeg: ByteArray, out: Uri?) {
    act ?: return
    val ok = if (out != null) runCatching { act.contentResolver.openOutputStream(out, "w")?.use { it.write(jpeg) } != null }.getOrDefault(false) else true
    val data = Intent()
    if (out == null) runCatching {
        val o = BitmapFactory.Options().apply { inSampleSize = 8 }
        // small, so it fits in the answer to the app (an intent carries well under a megabyte)
        val b = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, o) ?: return@runCatching
        val k = 320f / maxOf(b.width, b.height)
        data.putExtra("data", if (k < 1f) Bitmap.createScaledBitmap(b, (b.width * k).toInt().coerceAtLeast(1), (b.height * k).toInt().coerceAtLeast(1), true) else b)
    } else data.setData(out)
    act.runOnUiThread { act.setResult(if (ok) android.app.Activity.RESULT_OK else android.app.Activity.RESULT_CANCELED, data); act.finish() }
}

/** The picture flipped left to right, the way a selfie looked on the preview. */
private fun mirrored(b: Bitmap): Bitmap =
    Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { preScale(-1f, 1f) }, true).also { if (it !== b) b.recycle() }

/** Saves that go on after the camera screen is left (a motion photo waits for its clip). */
private val camSaves = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main)
