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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ln
import kotlin.math.exp
import kotlin.math.roundToInt

private val Yellow = Color(0xFFFFC62E)

/** Pulse Camera: laid out like Samsung's camera (mode strip, round shutter, a quick-settings bar), with Photon-style multi-frame processing. */
@Composable
fun CameraHub(back: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("camera", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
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
    var front by remember { mutableStateOf(false) }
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
    var mode by remember { mutableStateOf(if (capture == "video" || action == MediaStore.INTENT_ACTION_VIDEO_CAMERA) CamMode.VIDEO else CamMode.PHOTO) }
    var ratio by remember { mutableStateOf(prefs.getString("ratio", "3:4") ?: "3:4") }      // 3:4, 9:16, 1:1, Full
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
    var rawToo by remember { mutableStateOf(prefs.getBoolean("rawtoo", false)) }
    var video4k by remember { mutableStateOf(prefs.getBoolean("v4k", false)) }
    var video60 by remember { mutableStateOf(prefs.getBoolean("v60", false)) }
    var stabilise by remember { mutableStateOf(prefs.getBoolean("stab", true)) }
    // AI alignment for Night and Unlimited: Photon's FlowNet, downloaded on request (FlowPack); off, or not downloaded, keeps the global shift
    var aiAlign by remember { mutableStateOf(prefs.getBoolean("aialign", true)) }
    var aiHave by remember { mutableStateOf(FlowPack.installed(ctx)) }
    var aiLoad by remember { mutableStateOf<Float?>(null) }
    fun saveSettings() = prefs.edit().putString("ratio", ratio).putBoolean("hires", highRes).putInt("flash", flash).putBoolean("motion", motionOn)
        .putBoolean("grid", grid).putBoolean("level", level).putBoolean("peaking", peaking).putBoolean("histo", histo).putBoolean("sound", shutterSound)
        .putBoolean("watermark", watermark).putBoolean("rawtoo", rawToo).putBoolean("v4k", video4k).putBoolean("v60", video60).putBoolean("stab", stabilise).apply()

    // mode options
    var nightFrames by remember { mutableIntStateOf(8) }
    var rawFrames by remember { mutableIntStateOf(4) }
    var astroMin by remember { mutableIntStateOf(15) }
    var trailsSec by remember { mutableIntStateOf(30) }
    var hyperSpeed by remember { mutableIntStateOf(10) }
    var doubleMix by remember { mutableFloatStateOf(.5f) }
    var doubleFirst by remember { mutableStateOf<Bitmap?>(null) }
    var filter by remember { mutableIntStateOf(0) }

    var manual by remember { mutableStateOf(Manual()) }
    var proParam by remember { mutableStateOf("iso") }
    var tex by remember { mutableStateOf<SurfaceTexture?>(null) }
    val texView = remember { arrayOfNulls<TextureView>(1) }
    var busy by remember { mutableStateOf<String?>(null) }   // what a long shot is doing, shown over the preview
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

    val wide = ratio == "9:16" || ratio == "Full" || mode.video
    val aspect = if (wide) 16f / 9f else 4f / 3f
    fun pictureSize(c: CamInfo): Size {
        val fit = c.jpegSizes.filter { abs(it.width.toFloat() / it.height - aspect) < .03f }.ifEmpty { c.jpegSizes }
        return (if (highRes) fit.firstOrNull() else fit.firstOrNull { it.width.toLong() * it.height <= 13_000_000L }) ?: fit.firstOrNull() ?: Size(4000, 3000)
    }
    fun mpLabel(c: CamInfo?) = c?.let { val s = pictureSize(it); "${((s.width.toLong() * s.height) / 1_000_000.0).roundToInt()}M" } ?: "12M"

    // the photo session follows the camera, shape, size, RAW need and motion photo
    val wantRaw = mode == CamMode.RAW || (mode == CamMode.PRO && rawToo)
    val wantMotion = motionOn && mode == CamMode.PHOTO
    LaunchedEffect(tex, cam?.id, wide, highRes, wantRaw, wantMotion, running && mode.video) {
        val t = tex ?: return@LaunchedEffect; val c = cam ?: return@LaunchedEffect
        if (running && mode.video) return@LaunchedEffect
        runCatching { engine.openPhoto(c, t, engine.previewSize(c, aspect), pictureSize(c), wantRaw, wantMotion); engine.set(manual) }
            .onFailure { note = tr("Camera unavailable", "Kamera kullanılamıyor") }
    }
    LaunchedEffect(manual) { engine.set(manual) }
    LaunchedEffect(flash) { manual = manual.copy(flash = flash) }
    LaunchedEffect(stabilise) { manual = manual.copy(stabilise = stabilise) }

    // histogram and focus peaking from a small copy of the preview
    LaunchedEffect(mode, peaking, histo) {
        if (mode != CamMode.PRO && mode != CamMode.PROVIDEO) { hist = null; peak = null; return@LaunchedEffect }
        while (isActive) {
            delay(300)
            val small = texView[0]?.getBitmap(180, (180 * aspect).toInt()) ?: continue
            val (h, p) = withContext(Dispatchers.Default) {
                val w = small.width; val hh = small.height; val px = IntArray(w * hh); small.getPixels(px, 0, w, 0, 0, w, hh)
                val l = IntArray(w * hh) { val c = px[it]; ((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29) shr 8 }
                val hg = IntArray(64); l.forEach { hg[it shr 2]++ }
                val pk = if (peaking) IntArray(w * hh).also { o -> for (y in 1 until hh - 1) for (x in 1 until w - 1) { val i = y * w + x
                    val g = abs(l[i + 1] - l[i - 1]) + abs(l[i + w] - l[i - w]); if (g > 70) o[i] = 0xFFFF2D55.toInt() } }.let { Bitmap.createBitmap(it, w, hh, Bitmap.Config.ARGB_8888) } else null
                hg to pk
            }
            hist = if (histo) h else null; peak = p
        }
    }

    fun finishPicture(b: Bitmap, tag: String, extraFilter: android.graphics.ColorMatrix? = null): Uri? {
        var out = b
        if (ratio == "1:1") { val s = minOf(out.width, out.height); out = Bitmap.createBitmap(out, (out.width - s) / 2, (out.height - s) / 2, s, s) }
        out = Merge.filter(out, extraFilter ?: CamFilters.all[filter].m)
        if (watermark) {
            if (!out.isMutable) out = out.copy(Bitmap.Config.ARGB_8888, true)
            val c = android.graphics.Canvas(out); val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = out.width / 32f; setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK) }
            c.drawText("Pulse · " + SimpleDateFormat("d MMM yyyy HH:mm", Locale.getDefault()).format(Date()), out.width / 30f, out.height - out.width / 30f, p)
        }
        val u = CameraStore.jpeg(ctx, out, tag)
        lastThumb = Bitmap.createScaledBitmap(out, 160, (160f * out.height / out.width).toInt().coerceAtLeast(1), true); lastUri = u
        return u
    }
    fun click() { if (shutterSound) runCatching { sound.play(MediaActionSound.SHUTTER_CLICK) }; scope.launch { flashScreen = true; delay(90); flashScreen = false } }
    fun exposureFor(c: CamInfo, factor: Double, maxNs: Long): Pair<Int, Long> {
        val total = engine.autoIso.toDouble() * engine.autoExp * factor
        val e = minOf(maxNs, c.exposure.upper, (engine.autoExp * factor).toLong()).coerceAtLeast(c.exposure.lower)
        return (total / e).roundToInt().coerceIn(c.iso.lower, c.iso.upper) to e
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
                        val j = engine.shoot(deviceDeg) ?: return@launch
                        if (capture == "image") { busy = tr("Saving", "Kaydediliyor"); withContext(Dispatchers.IO) { handBackPicture(act, j, captureOut) }; return@launch }
                        val ring = engine.motion
                        if (mode == CamMode.PRO && rawToo) withContext(Dispatchers.IO) { saveDng(ctx, engine, 1, deviceDeg) }
                        if (mode == CamMode.PHOTO && filter == 0 && !watermark && ratio != "1:1") {
                            busy = if (ring != null) tr("Saving motion photo", "Hareketli fotoğraf kaydediliyor") else null
                            val clip = ring?.clip(ctx.cacheDir, engine.jpegOrientation(deviceDeg))
                            lastUri = withContext(Dispatchers.IO) { MotionRing.save(ctx, j, clip) }
                            lastThumb = withContext(Dispatchers.Default) { Merge.decode(j, 200_000) }
                        } else withContext(Dispatchers.Default) {
                            finishPicture(Merge.decode(j, 60_000_000), if (mode == CamMode.FOOD) "FOOD" else "", if (mode == CamMode.FOOD) CamFilters.food else null)
                        }
                    }
                    CamMode.NIGHT, CamMode.UNLIMITED -> {
                        click(); running = mode == CamMode.UNLIMITED
                        val (iso, e) = exposureFor(c, if (mode == CamMode.NIGHT) 1.6 else 1.0, 125_000_000L)
                        var stack: Merge.Stack? = null; var n = 0
                        val total = if (mode == CamMode.NIGHT) nightFrames else 128
                        while (n < total && (mode == CamMode.NIGHT || running)) {
                            busy = if (mode == CamMode.NIGHT) tr("Hold still · ${n + 1}/$total", "Sabit tut · ${n + 1}/$total") else tr("Merging ${n + 1} frames", "${n + 1} kare birleşiyor")
                            val j = engine.shoot(deviceDeg) { engine.fixed(it, iso, e) } ?: break
                            withContext(Dispatchers.Default) { val b = Merge.decode(j, 8_000_000); (stack ?: Merge.Stack(b.width, b.height, net = if (aiAlign && aiHave) FlowNet.get(ctx) else null).also { stack = it }).add(b); b.recycle() }
                            n++
                        }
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
                        val u = withContext(Dispatchers.IO) { saveDng(ctx, engine, rawFrames, deviceDeg) }
                        if (u == null) note = tr("This camera gives no RAW", "Bu kamera RAW vermiyor") else { lastUri = u; lastThumb = null }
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
                    CamMode.ASTRO, CamMode.TRAILS -> {
                        click(); running = true
                        val astro = mode == CamMode.ASTRO
                        val e = if (astro) minOf(c.exposure.upper, 30_000_000_000L) else minOf(c.exposure.upper, 500_000_000L)
                        val iso = if (astro) 800.coerceIn(c.iso.lower, c.iso.upper) else (engine.autoIso.toDouble() * engine.autoExp / e).roundToInt().coerceIn(c.iso.lower, c.iso.upper)
                        val end = System.currentTimeMillis() + if (astro) astroMin * 60_000L else trailsSec * 1000L
                        var stack: Merge.Stack? = null; var trails: Merge.Trails? = null; var video: FrameVideo? = null; var n = 0
                        while (running && System.currentTimeMillis() < end) {
                            val left = ((end - System.currentTimeMillis()) / 1000).coerceAtLeast(0)
                            busy = (if (astro) "Astro" else tr("Light trails", "Işık izi")) + " · $n · ${left / 60}:${"%02d".format(left % 60)}"
                            val j = engine.shoot(deviceDeg) { engine.fixed(it, iso, e) } ?: break
                            withContext(Dispatchers.Default) {
                                val b = Merge.decode(j, 4_000_000)
                                (trails ?: Merge.Trails(b.width, b.height).also { trails = it }).add(b)
                                if (astro) {
                                    (stack ?: Merge.Stack(b.width, b.height, align = false).also { stack = it }).add(b)
                                    // the time-lapse of the night sky, one frame per exposure
                                    if (video == null) CameraStore.video(ctx, "ASTRO")?.let { o -> video = runCatching { FrameVideo(o, if (b.width > b.height) 1920 else 1080, if (b.width > b.height) 1080 else 1920) }.getOrNull() }
                                    runCatching { video?.add(b) }
                                }
                                b.recycle()
                            }
                            n++
                        }
                        running = false; busy = tr("Processing", "İşleniyor")
                        withContext(Dispatchers.Default) {
                            stack?.let { finishPicture(it.result(1.15f), "ASTRO") }
                            trails?.let { finishPicture(it.result(), if (astro) "STARTRAILS" else "TRAILS") }
                            runCatching { video?.finish(n > 1) }
                        }
                    }
                    CamMode.DOUBLE -> {
                        click()
                        val j = engine.shoot(deviceDeg) ?: return@launch
                        val b = withContext(Dispatchers.Default) { Merge.decode(j, 13_000_000) }
                        val first = doubleFirst
                        if (first == null) doubleFirst = b
                        else { busy = tr("Blending", "Birleştiriliyor"); withContext(Dispatchers.Default) { finishPicture(Merge.double(first, b, doubleMix), "DOUBLE") }; doubleFirst = null }
                    }
                    else -> { // the video modes
                        val t = tex ?: return@launch
                        val hs = when (mode) { CamMode.SLOWMO -> c.highSpeedFor(120); CamMode.SUPERSLOW -> c.highSpeedFor(960); else -> null }
                        if ((mode == CamMode.SLOWMO || mode == CamMode.SUPERSLOW) && hs == null) { note = tr("This camera has no high-speed video", "Bu kamerada yüksek hızlı video yok"); return@launch }
                        val size = hs?.first ?: run {
                            val want = if (video4k && mode != CamMode.SINGLETAKE) Size(3840, 2160) else Size(1920, 1080)
                            c.videoSizes.filter { it.width <= want.width && it.height <= want.height && abs(it.width.toFloat() / it.height - 16f / 9) < .03f }.maxByOrNull { it.width * it.height } ?: Size(1280, 720)
                        }
                        val fps = hs?.second ?: if (video60 && mode != CamMode.HYPERLAPSE) 60 else 30
                        val out = (if (capture == "video" && captureOut != null) runCatching { ctx.contentResolver.openFileDescriptor(captureOut, "rw") }.getOrNull()
                            ?.let { pfd -> CameraStore.VideoOut(pfd.fileDescriptor, null, captureOut) { runCatching { pfd.close() } } } else null)
                            ?: CameraStore.video(ctx, mode.name) ?: return@launch
                        val captureFps = when (mode) { CamMode.HYPERLAPSE -> 30.0 / hyperSpeed; CamMode.SLOWMO, CamMode.SUPERSLOW -> fps.toDouble(); else -> null }
                        val br = when { size.width >= 3840 -> 56_000_000; mode == CamMode.PROVIDEO -> 32_000_000; else -> (size.width * size.height * fps / 4).coerceAtMost(24_000_000) }
                        if (shutterSound) runCatching { sound.play(MediaActionSound.START_VIDEO_RECORDING) }
                        running = true; recStart = System.currentTimeMillis()
                        engine.startVideo(c, t, size, fps, out, granted(Manifest.permission.RECORD_AUDIO), captureFps, br, if (mode == CamMode.SINGLETAKE) size else null)
                        engine.set(manual)
                        val snaps = ArrayList<ByteArray>()
                        while (running) {
                            delay(if (mode == CamMode.SINGLETAKE) 2000 else 200)
                            if (mode == CamMode.SINGLETAKE) {
                                engine.shoot(deviceDeg, still = false)?.let { snaps += it }
                                if (System.currentTimeMillis() - recStart > 10_000) running = false
                            }
                        }
                        val saved = engine.stopVideo()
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

    BackHandler {
        when {
            sheet != null -> sheet = null
            quick -> quick = false
            running -> running = false
            doubleFirst != null -> doubleFirst = null
            mode != CamMode.PHOTO -> mode = CamMode.PHOTO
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

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize()) {
            // top: the quick-settings icons (flash, timer, shape, size, motion photo, settings), like Samsung's
            Row(Modifier.fillMaxWidth().statusBarsPadding().height(52.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.size(44.dp).clickable { sheet = "settings" }, contentAlignment = Alignment.Center) { PIcon("settings", Color.White, 22.dp) }
                if (cam?.flash == true) Box(Modifier.size(44.dp).clickable { flash = (flash + 1) % 4; saveSettings() }, contentAlignment = Alignment.Center) {
                    PIcon("flash", if (flash == 0) Color.White.copy(alpha = .6f) else Yellow, 22.dp)
                    if (flash == 1) Text("A", color = Yellow, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp))
                }
                Box(Modifier.size(44.dp).clickable { timer = when (timer) { 0 -> 3; 3 -> 10; else -> 0 } }, contentAlignment = Alignment.Center) {
                    PIcon("timer", if (timer > 0) Yellow else Color.White, 22.dp)
                    if (timer > 0) Text("$timer", color = Yellow, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))
                }
                if (!mode.video) Text(if (ratio == "Full") tr("Full", "Tam") else ratio, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { ratio = when (ratio) { "3:4" -> "9:16"; "9:16" -> "1:1"; "1:1" -> "Full"; else -> "3:4" }; saveSettings() }.padding(8.dp))
                if (!mode.video) Text(mpLabel(cam), color = if (highRes) Yellow else Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { highRes = !highRes; saveSettings() }.padding(8.dp))
                Box(Modifier.size(44.dp).clickable { sheet = "filters" }, contentAlignment = Alignment.Center) { PIcon("palette", if (filter != 0) Yellow else Color.White, 22.dp) }
                if (mode == CamMode.PHOTO) Box(Modifier.size(44.dp).clickable { motionOn = !motionOn; saveSettings() }, contentAlignment = Alignment.Center) {
                    PIcon("play", if (motionOn) Yellow else Color.White.copy(alpha = .6f), 22.dp)
                }
            }

            // the preview
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().aspectRatio(if (ratio == "1:1" && !mode.video) 1f else 1f / aspect)
                    .pointerInput(cam?.id) {
                        detectTapGestures { p ->
                            focusAt = p
                            val x = p.x / size.width; val y = p.y / size.height
                            if (cam?.front == true) engine.focusAt(1 - y, 1 - x) else engine.focusAt(y, 1 - x)
                        }
                    }
                    .pointerInput(cam?.id) {
                        detectTransformGestures { _, _, z, _ -> val c = cam ?: return@detectTransformGestures
                            manual = manual.copy(zoom = (manual.zoom * z).coerceIn(c.zoom.lower, c.zoom.upper)) }
                    }) {
                    AndroidView({ c -> TextureView(c).also { tv ->
                        texView[0] = tv
                        tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int) { tex = s }
                            override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) {}
                            override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean { tex = null; engine.close(); return true }
                            override fun onSurfaceTextureUpdated(s: SurfaceTexture) {}
                        }
                    } }, Modifier.fillMaxSize(), update = { tv ->
                        val m = if (mode == CamMode.FOOD) CamFilters.food else CamFilters.all[filter].m
                        tv.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, m?.let { Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(it) } })
                    })
                    // dual exposure: the first picture over the preview
                    doubleFirst?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize().alpha(doubleMix * .8f), contentScale = ContentScale.Crop) }
                    peak?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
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
                        focusAt?.let { drawCircle(Yellow, 60f, it, style = Stroke(3f)) }
                        if (mode == CamMode.FOOD) drawCircle(Color.White.copy(alpha = .6f), size.minDimension * .3f, center, style = Stroke(2f))
                    }
                    LaunchedEffect(focusAt) { if (focusAt != null) { delay(1200); focusAt = null } }
                    hist?.let { hg ->
                        Canvas(Modifier.align(Alignment.TopStart).padding(10.dp).size(110.dp, 50.dp).background(Color(0x66000000))) {
                            val m = (hg.maxOrNull() ?: 1).coerceAtLeast(1); val bw = size.width / hg.size
                            hg.forEachIndexed { i, v -> val hh = size.height * v / m; drawRect(Color.White.copy(alpha = .8f), Offset(i * bw, size.height - hh), androidx.compose.ui.geometry.Size(bw, hh)) }
                        }
                    }
                    if (flashScreen) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .6f)))
                    if (countdown > 0) Text("$countdown", color = Color.White, fontSize = 96.sp, fontWeight = FontWeight.Light, modifier = Modifier.align(Alignment.Center))
                    (busy ?: note)?.let { Text(it, color = Color.White, fontSize = 14.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xAA000000)).padding(horizontal = 14.dp, vertical = 6.dp)) }
                    if (running && mode.video) {
                        val s by androidx.compose.runtime.produceState(0L, recStart) { while (true) { value = (System.currentTimeMillis() - recStart) / 1000; delay(500) } }
                        Text("● ${s / 60}:${"%02d".format(s % 60)}", color = Color(0xFFFF3B30), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xAA000000)).padding(horizontal = 12.dp, vertical = 4.dp))
                    }
                }
            }

            // Pro: ISO, speed, EV, focus, white balance
            if (mode == CamMode.PRO || mode == CamMode.PROVIDEO) cam?.let { c -> ProPanel(c, manual, proParam, { proParam = it }) { manual = it } }

            // mode options
            ModeOptions(mode, nightFrames, { nightFrames = it }, rawFrames, { rawFrames = it }, astroMin, { astroMin = it }, trailsSec, { trailsSec = it },
                hyperSpeed, { hyperSpeed = it }, doubleMix, { doubleMix = it }, cam)

            // zoom stops (0.6×, 1×, 3×, 10× on a Galaxy, by what the camera offers)
            cam?.let { c ->
                val stops = listOf(0.6f, 1f, 2f, 3f, 5f, 10f).filter { it >= c.zoom.lower - .05f && it <= c.zoom.upper + .05f }
                if (stops.size > 1) Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.Center) {
                    Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x33FFFFFF)).padding(3.dp)) {
                        stops.forEach { z ->
                            val on = abs(manual.zoom - z) < .05f
                            Box(Modifier.size(38.dp).clip(CircleShape).background(if (on) Color(0x66000000) else Color.Transparent)
                                .clickable { manual = manual.copy(zoom = z.coerceIn(c.zoom.lower, c.zoom.upper)) }, contentAlignment = Alignment.Center) {
                                Text(if (on) "${"%.1f".format(z).removeSuffix(".0")}×" else "%.1f".format(z).removeSuffix(".0"), color = if (on) Yellow else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // the mode strip
            val strip = if (capture != null) emptyList() else listOf(CamMode.NIGHT, CamMode.PRO, CamMode.PHOTO, CamMode.VIDEO)
            if (capture == null) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) {
                Spacer(Modifier.width(24.dp))
                strip.forEach { m -> ModeTab(m.label, mode == m) { if (!running) { mode = m; doubleFirst = null } } }
                if (mode.more) ModeTab(mode.label, true) {}
                ModeTab(tr("MORE", "DAHA"), false) { if (!running) sheet = "more" }
                Spacer(Modifier.width(24.dp))
            }

            // gallery, shutter, switch
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                if (secure || capture != null) Spacer(Modifier.size(54.dp)) else Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFF222222)).border(1.5.dp, Color.White.copy(alpha = .5f), CircleShape).clickable {
                    lastUri?.let { u -> runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                }, contentAlignment = Alignment.Center) { lastThumb?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: PIcon("image", Color.White, 22.dp) }
                val rec = mode.video
                Box(Modifier.size(78.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape).padding(7.dp).clip(CircleShape)
                    .background(if (rec) Color(0xFFFF3B30) else Color.White).clickable { shutter() }, contentAlignment = Alignment.Center) {
                    if (running) Box(Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(if (rec) Color.White else Color(0xFFFF3B30)))
                }
                Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFF222222)).clickable { if (!running) { front = !front; manual = manual.copy(zoom = 1f) } }, contentAlignment = Alignment.Center) {
                    PIcon("rotate", Color.White, 24.dp)
                }
            }
        }

        // More modes, the camera settings and the filters
        when (sheet) {
            "more" -> Sheet({ sheet = null }) {
                Text(tr("More modes", "Diğer modlar"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                CamMode.entries.filter { it.more }.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { m ->
                            Column(Modifier.weight(1f).clickable { mode = m; doubleFirst = null; sheet = null }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(48.dp).clip(CircleShape).border(1.5.dp, if (mode == m) Yellow else Color.White, CircleShape), contentAlignment = Alignment.Center) { PIcon(m.icon, if (mode == m) Yellow else Color.White, 22.dp) }
                                Text(m.label.uppercase(), color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp), maxLines = 2)
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            "settings" -> Sheet({ sheet = null }) {
                Text(tr("Camera settings", "Kamera ayarları"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                SetRow(tr("Motion photo", "Hareketli fotoğraf"), motionOn) { motionOn = it; saveSettings() }
                SetRow(tr("Grid lines", "Kılavuz çizgileri"), grid) { grid = it; saveSettings() }
                SetRow(tr("Level", "Su terazisi"), level) { level = it; saveSettings() }
                SetRow(tr("Focus peaking (Pro)", "Odak vurgusu (Pro)"), peaking) { peaking = it; saveSettings() }
                SetRow(tr("Histogram (Pro)", "Histogram (Pro)"), histo) { histo = it; saveSettings() }
                SetRow(tr("Save RAW too (Pro)", "RAW da kaydet (Pro)"), rawToo) { rawToo = it; saveSettings() }
                SetRow(tr("Watermark", "Filigran"), watermark) { watermark = it; saveSettings() }
                SetRow(tr("Shutter sound", "Deklanşör sesi"), shutterSound) { shutterSound = it; saveSettings() }
                SetRow(tr("4K video", "4K video"), video4k) { video4k = it; saveSettings() }
                SetRow(tr("60 fps video", "60 fps video"), video60) { video60 = it; saveSettings() }
                SetRow(tr("Video stabilisation", "Video sabitleme"), stabilise) { stabilise = it; saveSettings() }
                if (FlowPack.supported) Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("AI alignment (Night)", "Yapay zeka hizalama (Gece)"), color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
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
                // the phone's camera app: capture requests of other apps, the camera key and the double press of the power key open here
                var defRev by remember { mutableIntStateOf(0) }
                val isDef = remember(defRev) { com.umutk.pulse.extraIsDefault(ctx, "CameraLauncher") }
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Default camera", "Varsayılan kamera"), color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    if (isDef) PIcon("check", Yellow, 20.dp)
                    else Text(tr("Make default", "Varsayılan yap"), color = Yellow, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { com.umutk.pulse.extraSetDefault(ctx, "CameraLauncher") { defRev++ } }.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
            "filters" -> Sheet({ sheet = null }) {
                Text(tr("Filters", "Filtreler"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CamFilters.all.forEachIndexed { i, f ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { filter = i }) {
                            Box(Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).border(2.dp, if (filter == i) Yellow else Color.Transparent, RoundedCornerShape(12.dp))) {
                                lastThumb?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                                    colorFilter = f.m?.let { m -> androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(m.array)) }) }
                                    ?: Box(Modifier.fillMaxSize().background(Color(0xFF333333)))
                            }
                            Text(f.label, color = if (filter == i) Yellow else Color.White, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTab(label: String, on: Boolean, click: () -> Unit) =
    Text(label.uppercase(), color = if (on) Color.White else Color.White.copy(alpha = .55f), fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier.clickable { click() }.padding(horizontal = 12.dp, vertical = 6.dp))

@Composable
private fun SetRow(label: String, on: Boolean, set: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f)); PSwitch(on, set)
    }

@Composable
private fun Sheet(close: () -> Unit, content: @Composable () -> Unit) =
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable { close() }) {
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Color(0xFF121212))
            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {}.navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(18.dp)) { content() }
    }

@Composable
private fun Chip(label: String, on: Boolean, click: () -> Unit) =
    Text(label, color = if (on) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) Yellow else Color(0x33FFFFFF)).clickable { click() }.padding(horizontal = 12.dp, vertical = 6.dp))

/** The small options of a mode (frame count, duration, speed, blend). */
@Composable
private fun ModeOptions(mode: CamMode, night: Int, setNight: (Int) -> Unit, raw: Int, setRaw: (Int) -> Unit, astro: Int, setAstro: (Int) -> Unit,
                        trails: Int, setTrails: (Int) -> Unit, hyper: Int, setHyper: (Int) -> Unit, mix: Float, setMix: (Float) -> Unit, cam: CamInfo?) {
    val has = mode in setOf(CamMode.NIGHT, CamMode.RAW, CamMode.ASTRO, CamMode.TRAILS, CamMode.HYPERLAPSE, CamMode.SLOWMO, CamMode.SUPERSLOW, CamMode.DOUBLE)
    if (!has) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        when (mode) {
            CamMode.NIGHT -> listOf(4, 8, 16).forEach { n -> Chip(tr("$n frames", "$n kare"), night == n) { setNight(n) } }
            CamMode.RAW -> listOf(1, 4, 8).forEach { n -> Chip(tr("$n frames", "$n kare"), raw == n) { setRaw(n) } }
            CamMode.ASTRO -> listOf(5, 10, 15, 20, 30).forEach { n -> Chip(tr("$n min", "$n dk"), astro == n) { setAstro(n) } }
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
                "ev" to ("EV" to "%+.1f".format(m.ev / 2f)), "focus" to (tr("Focus", "Odak") to (m.focus?.let { if (it == 0f) "∞" else "%.0f".format(it * 100) } ?: "AF")),
                "wb" to ("WB" to when (m.awb) { CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT -> "☀"; CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT -> "☁"
                    CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT -> "💡"; CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT -> "▤"; CaptureRequest.CONTROL_AWB_MODE_SHADE -> "⛱"; else -> "A" })
            ).forEach { (id, p) ->
                Column(Modifier.clickable { setParam(id) }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(p.first, color = if (param == id) Yellow else Color.White.copy(alpha = .7f), fontSize = 11.sp)
                    Text(p.second, color = if (param == id) Yellow else Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("A", color = Yellow, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable {
                set(when (param) { "iso" -> m.copy(iso = null); "speed" -> m.copy(exposureNs = null); "ev" -> m.copy(ev = 0); "focus" -> m.copy(focus = null); else -> m.copy(awb = CaptureRequest.CONTROL_AWB_MODE_AUTO) })
            }.padding(10.dp))
            Box(Modifier.weight(1f)) {
                when (param) {
                    "iso" -> { val lo = ln(c.iso.lower.toFloat()); val hi = ln(c.iso.upper.toFloat())
                        PSlider(((ln((m.iso ?: 100).toFloat()) - lo) / (hi - lo)).coerceIn(0f, 1f), { v -> set(m.copy(iso = exp(lo + v * (hi - lo)).roundToInt())) }, 0f..1f) {} }
                    "speed" -> { val lo = ln(c.exposure.lower.toFloat()); val hi = ln(minOf(c.exposure.upper, 30_000_000_000L).toFloat())
                        PSlider(((ln((m.exposureNs ?: 10_000_000L).toFloat()) - lo) / (hi - lo)).coerceIn(0f, 1f), { v -> set(m.copy(exposureNs = exp(lo + v * (hi - lo)).toLong())) }, 0f..1f) {} }
                    "ev" -> PSlider(m.ev.toFloat(), { v -> set(m.copy(ev = v.roundToInt())) }, -8f..8f) {}
                    "focus" -> PSlider(m.focus ?: 0f, { v -> set(m.copy(focus = v)) }, 0f..1f) {}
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
private suspend fun saveDng(ctx: Context, engine: CameraEngine, n: Int, deviceDeg: Int): Uri? {
    val buf = java.io.ByteArrayOutputStream()
    if (!engine.rawStack(n, deviceDeg) { buf }) return null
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
