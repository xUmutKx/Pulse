package com.umutk.pulse.extras.camera

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraConstrainedHighSpeedCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.DngCreator
import android.hardware.camera2.TotalCaptureResult
import android.media.Image
import android.media.ImageReader
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Range
import android.util.Size
import android.view.Surface
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** One camera of the phone and what it can do. */
class CamInfo(val id: String, val chars: CameraCharacteristics) {
    val front = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT
    val orientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
    val iso: Range<Int> = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE) ?: Range(100, 1600)
    val exposure: Range<Long> = chars.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE) ?: Range(100_000L, 100_000_000L)
    val minFocus = chars.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
    private val caps = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toList() ?: emptyList()
    val manual = CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR in caps
    val raw = CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW in caps
    val highSpeed = Build.VERSION.SDK_INT >= 23 && CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_CONSTRAINED_HIGH_SPEED_VIDEO in caps
    val flash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
    private val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
    val jpegSizes: List<Size> = map?.getOutputSizes(ImageFormat.JPEG)?.sortedByDescending { it.width.toLong() * it.height } ?: emptyList()
    val rawSize: Size? = map?.getOutputSizes(ImageFormat.RAW_SENSOR)?.maxByOrNull { it.width.toLong() * it.height }
    val previewSizes: List<Size> = map?.getOutputSizes(SurfaceTexture::class.java)?.toList() ?: emptyList()
    val videoSizes: List<Size> = map?.getOutputSizes(MediaRecorder::class.java)?.toList() ?: emptyList()
    /** The full pixels of a 50 or 200 megapixel sensor (Android 12+, where the phone gives them to other apps). */
    val ultraSizes: List<Size> = if (Build.VERSION.SDK_INT >= 31 && CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_ULTRA_HIGH_RESOLUTION_SENSOR in caps)
        chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION)?.let { m -> (m.getOutputSizes(ImageFormat.JPEG).orEmpty().toList() + m.getHighResolutionOutputSizes(ImageFormat.JPEG).orEmpty()) }
            ?.sortedByDescending { it.width.toLong() * it.height } ?: emptyList() else emptyList()
    /** Video in 10-bit HLG (Android 13+). */
    val hlg = Build.VERSION.SDK_INT >= 33 && CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DYNAMIC_RANGE_TEN_BIT in caps
    /** The strongest steadying: the preview and the video both cut from the middle (Android 13+). */
    val superSteady = Build.VERSION.SDK_INT >= 33 && chars.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)?.contains(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION) == true
    val lensFix = Build.VERSION.SDK_INT >= 28 && chars.get(CameraCharacteristics.DISTORTION_CORRECTION_AVAILABLE_MODES)?.contains(CaptureRequest.DISTORTION_CORRECTION_MODE_HIGH_QUALITY) == true
    val evRange: Range<Int> = chars.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE) ?: Range(-8, 8)
    val evStep = chars.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP)?.toFloat() ?: .5f
    val focal = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull() ?: 4f
    /** Lens zoom of a logical camera (0.6× to 10× on a Galaxy): moves between the wide, main and tele cameras by itself. */
    val zoom: Range<Float> = if (Build.VERSION.SDK_INT >= 30) chars.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE) ?: Range(1f, 1f) else Range(1f,
        chars.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f)
    val sensorRect: Rect? = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
    val ois = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.contains(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON) == true

    /** High-speed video: the fastest frame rate and its size (Slow motion takes 120, Super slow-mo the fastest). */
    fun highSpeedFor(maxFps: Int): Pair<Size, Int>? {
        if (!highSpeed || Build.VERSION.SDK_INT < 23) return null
        val m = map ?: return null
        val best = m.highSpeedVideoSizes.flatMap { s -> m.getHighSpeedVideoFpsRangesFor(s).filter { it.lower == it.upper && it.upper <= maxFps }.map { s to it.upper } }
        return best.maxWithOrNull(compareBy<Pair<Size, Int>> { it.second }.thenBy { minOf(it.first.width * it.first.height, 1920 * 1080) })
    }
}

/** What the person set in Pro (null = automatic). */
data class Manual(
    val iso: Int? = null, val exposureNs: Long? = null, val focus: Float? = null, val awb: Int = CaptureRequest.CONTROL_AWB_MODE_AUTO,
    val ev: Int = 0, val zoom: Float = 1f, val flash: Int = 0, // 0 off, 1 auto, 2 on, 3 torch
    val stabilise: Boolean = true,
    val kelvin: Int? = null,      // the white balance as a colour temperature
    val lockAe: Boolean = false,  // the exposure held where it is (a long press)
    val metering: Int = 1,        // 0 centre-weighted, 1 the whole picture, 2 spot
    val steady: Boolean = false, val lensFix: Boolean = false, val autoFps: Boolean = true,
)

/**
 * Pulse Camera's Camera2 engine: one camera at a time, a preview on a TextureView, JPEG and RAW pictures one by one
 * (so long exposures and bursts are the same code), and video through MediaRecorder (normal, high-speed and time-lapse).
 */
class CameraEngine(private val ctx: Context) {
    private val mgr = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val thread = HandlerThread("pulse-cam").apply { start() }
    private val h = Handler(thread.looper)
    /** Opening, closing and re-requesting run on the camera's own thread: closing a camera can block for half a second, and on the
     *  main thread that froze the screen when switching lenses or cameras. */
    private val camThread = h.asCoroutineDispatcher()
    @Volatile private var device: CameraDevice? = null
    @Volatile private var session: CameraCaptureSession? = null
    @Volatile private var preview: Surface? = null
    @Volatile private var jpeg: ImageReader? = null
    @Volatile private var rawReader: ImageReader? = null
    private val jpegOut = Channel<ByteArray>(Channel.UNLIMITED)
    private val rawOut = Channel<Image>(Channel.UNLIMITED)
    @Volatile var info: CamInfo? = null; private set
    @Volatile var manual = Manual(); private set
    /** The automatic exposure the camera chose last (shown in Pro, and the start of Night and HDR's own exposures). */
    @Volatile var autoIso = 100; private set
    @Volatile var autoExp = 10_000_000L; private set
    @Volatile private var recorder: MediaRecorder? = null
    private var videoOut: CameraStore.VideoOut? = null
    @Volatile private var highSpeed = false
    /** The motion-photo ring while it runs. */
    @Volatile var motion: MotionRing? = null; private set
    /** The last focus state of the preview (CaptureResult.CONTROL_AF_STATE). */
    @Volatile var afState = CaptureResult.CONTROL_AF_STATE_INACTIVE; private set
    /** A tap put focus on a point: the shots keep that focus (one-shot AF) instead of going back to scanning. */
    @Volatile private var tapFocus = false
    /** JPEG quality of the pictures (Settings > Picture quality). */
    @Volatile var jpegQuality = 97
    /** Where the microphone listens: 0 all around, 1 the front, 2 the back, 3 a USB or Bluetooth microphone. */
    @Volatile var mic = 0
    /** The microphone narrows as the picture zooms in. */
    @Volatile var zoomMic = false
    /** 10-bit HLG video. */
    @Volatile var hdrVideo = false
    /** A place of the picture (0..1 of the sensor) kept in focus and exposed for; null: the camera decides. */
    @Volatile private var spot: Pair<Float, Float>? = null
    /** Auto framing: the part of the picture that is kept (0..1 of the sensor), null for all of it. */
    @Volatile private var frame: android.graphics.RectF? = null
    private var recFps = 30
    // one camera opens at a time: a video started while the photo session was still opening closed the wrong one
    private val gate = kotlinx.coroutines.sync.Mutex()
    /** Encode 1080p video as HEVC too (smaller files), not only 4K. */
    @Volatile var hevc = false
    /** The clip length of the motion photo: seconds before and after the shot. */
    @Volatile var motionBeforeUs = 2_500_000L
    @Volatile var motionAfterMs = 1_500L

    fun cameras(): List<CamInfo> = runCatching { mgr.cameraIdList.map { CamInfo(it, mgr.getCameraCharacteristics(it)) } }.getOrDefault(emptyList())
        .sortedBy { if (it.front) 1 else 0 }

    private val meter = object : CameraCaptureSession.CaptureCallback() {
        override fun onCaptureCompleted(s: CameraCaptureSession, r: CaptureRequest, res: TotalCaptureResult) {
            res.get(CaptureResult.CONTROL_AF_STATE)?.let { afState = it }
            if (r.get(CaptureRequest.CONTROL_AWB_MODE) != CaptureRequest.CONTROL_AWB_MODE_OFF) res.get(CaptureResult.COLOR_CORRECTION_TRANSFORM)?.let { colour = it }
            if (r.get(CaptureRequest.CONTROL_AE_MODE) != CaptureRequest.CONTROL_AE_MODE_OFF) {
                res.get(CaptureResult.SENSOR_SENSITIVITY)?.let { autoIso = it }
                res.get(CaptureResult.SENSOR_EXPOSURE_TIME)?.let { autoExp = it }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun openDevice(id: String): CameraDevice = suspendCancellableCoroutine { k ->
        mgr.openCamera(id, object : CameraDevice.StateCallback() {
            override fun onOpened(d: CameraDevice) { if (k.isActive) k.resume(d) else d.close() }
            override fun onDisconnected(d: CameraDevice) { d.close(); if (k.isActive) k.resumeWithException(IllegalStateException("disconnected")) }
            override fun onError(d: CameraDevice, e: Int) { d.close(); if (k.isActive) k.resumeWithException(IllegalStateException("camera error $e")) }
        }, h)
    }

    @Suppress("DEPRECATION")
    private suspend fun makeSession(d: CameraDevice, surfaces: List<Surface>, fast: Boolean, hlg: Surface? = null, ultra: Surface? = null): CameraCaptureSession = suspendCancellableCoroutine { k ->
        val cb = object : CameraCaptureSession.StateCallback() {
            override fun onConfigured(s: CameraCaptureSession) { if (k.isActive) k.resume(s) }
            override fun onConfigureFailed(s: CameraCaptureSession) { if (k.isActive) k.resumeWithException(IllegalStateException("session")) }
        }
        if ((hlg != null && Build.VERSION.SDK_INT >= 33) || (ultra != null && Build.VERSION.SDK_INT >= 31)) {
            // the outputs named one by one: which is 10-bit, which is the sensor's full pixels
            val plain = Build.VERSION.SDK_INT < 33 || hlg == null || runCatching { info!!.chars.get(CameraCharacteristics.REQUEST_AVAILABLE_DYNAMIC_RANGE_PROFILES)!!
                .getProfileCaptureRequestConstraints(android.hardware.camera2.params.DynamicRangeProfiles.HLG10).let { it.isEmpty() || android.hardware.camera2.params.DynamicRangeProfiles.STANDARD in it } }.getOrDefault(true)
            val outs = surfaces.map { sf -> android.hardware.camera2.params.OutputConfiguration(sf).apply {
                if (Build.VERSION.SDK_INT >= 33 && hlg != null && (sf === hlg || !plain)) dynamicRangeProfile = android.hardware.camera2.params.DynamicRangeProfiles.HLG10
                if (Build.VERSION.SDK_INT >= 31 && sf === ultra) addSensorPixelModeUsed(CaptureRequest.SENSOR_PIXEL_MODE_MAXIMUM_RESOLUTION)
            } }
            d.createCaptureSession(android.hardware.camera2.params.SessionConfiguration(android.hardware.camera2.params.SessionConfiguration.SESSION_REGULAR, outs, java.util.concurrent.Executor { h.post(it) }, cb))
        } else if (fast && Build.VERSION.SDK_INT >= 23) d.createConstrainedHighSpeedCaptureSession(surfaces, cb, h) else d.createCaptureSession(surfaces, cb, h)
    }

    /** The preview size: the largest of the picture's shape that is not bigger than the screen needs. */
    fun previewSize(c: CamInfo, aspect: Float): Size =
        c.previewSizes.filter { it.width <= 1920 && it.height <= 1440 && kotlin.math.abs(it.width.toFloat() / it.height - aspect) < .02f }.maxByOrNull { it.width * it.height }
            ?: c.previewSizes.filter { it.width <= 1920 }.maxByOrNull { it.width * it.height } ?: Size(1280, 960)

    /** Opens [c] for pictures: preview on [tex], a JPEG reader of [picture] and, when [wantRaw], a RAW reader. */
    suspend fun openPhoto(c: CamInfo, tex: SurfaceTexture, pv: Size, picture: Size, wantRaw: Boolean, motionOn: Boolean = false) = gate.withLock { withContext(camThread) {
        close()
        motion = if (motionOn) runCatching { MotionRing(pv.width, pv.height, keepUs = motionBeforeUs + motionAfterMs * 1000 + 2_000_000L) }.getOrNull() else null
        tapFocus = false; spot = null; frame = null
        info = c; ultra = picture !in c.jpegSizes && picture in c.ultraSizes
        tex.setDefaultBufferSize(pv.width, pv.height)
        val p = Surface(tex); preview = p
        jpeg = ImageReader.newInstance(picture.width, picture.height, ImageFormat.JPEG, 3).apply {
            setOnImageAvailableListener({ r -> r.acquireNextImage()?.use { img -> val b = img.planes[0].buffer; jpegOut.trySend(ByteArray(b.remaining()).also { b.get(it) }) } }, h)
        }
        rawReader = if (wantRaw && c.raw && c.rawSize != null) ImageReader.newInstance(c.rawSize.width, c.rawSize.height, ImageFormat.RAW_SENSOR, 3).apply {
            setOnImageAvailableListener({ r -> r.acquireNextImage()?.let { rawOut.trySend(it) } }, h)
        } else null
        val d = openDevice(c.id); device = d
        val big = if (ultra) jpeg?.surface else null
        session = runCatching { makeSession(d, listOfNotNull(p, jpeg?.surface, rawReader?.surface, motion?.surface), false, ultra = big) }.getOrElse {
            // a camera that can't add the motion stream takes pictures without it
            motion?.release(); motion = null
            runCatching { makeSession(d, listOfNotNull(p, jpeg?.surface, rawReader?.surface), false, ultra = big) }.getOrElse {
                // nor RAW beside the full-size JPEG: pictures without RAW (Expert RAW then merges JPEG frames) instead of no camera at all
                runCatching { rawReader?.close() }; rawReader = null
                makeSession(d, listOfNotNull(p, jpeg?.surface), false, ultra = big)
            }
        }
        highSpeed = false
        repeat()
    } }
    /** The open picture size is the sensor's full pixels. */
    @Volatile private var ultra = false

    /** Opens [c] for video, recording into [out] at [size]. [fps] above 60 uses the high-speed session (slow motion);
     *  [captureFps] below [fps] makes a time-lapse (Hyperlapse), above it a slow-motion file that plays at 30. */
    @Suppress("DEPRECATION")
    suspend fun startVideo(c: CamInfo, tex: SurfaceTexture, size: Size, fps: Int, out: CameraStore.VideoOut, sound: Boolean, captureFps: Double?, bitrate: Int, snapshot: Size?, turn: Int = 0) = gate.withLock { withContext(camThread) {
        close()
        info = c; recFps = fps; ultra = false; spot = null; frame = null
        val hlg = hdrVideo && c.hlg && fps <= 60
        val fast = fps > 60
        val rec = (if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else MediaRecorder()).apply {
            val lapse = captureFps != null
            if (sound && !lapse) setAudioSource(if (mic == 3) MediaRecorder.AudioSource.MIC else MediaRecorder.AudioSource.CAMCORDER)
            setVideoSource(MediaRecorder.VideoSource.SURFACE)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            if (out.fd != null) setOutputFile(out.fd) else setOutputFile(out.path)
            setVideoEncodingBitRate(bitrate)
            setVideoSize(size.width, size.height)
            if (lapse) { setCaptureRate(captureFps!!); setVideoFrameRate(30) } else setVideoFrameRate(fps)
            setVideoEncoder(if ((hevc || hlg || size.width * size.height > 1920 * 1088) && !fast && Build.VERSION.SDK_INT >= 24) MediaRecorder.VideoEncoder.HEVC else MediaRecorder.VideoEncoder.H264)
            if (hlg && Build.VERSION.SDK_INT >= 33) runCatching { setVideoEncodingProfileLevel(android.media.MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10,
                if (size.width >= 3840) android.media.MediaCodecInfo.CodecProfileLevel.HEVCMainTierLevel51 else android.media.MediaCodecInfo.CodecProfileLevel.HEVCMainTierLevel41) }
            if (sound && !lapse) { setAudioEncoder(MediaRecorder.AudioEncoder.AAC); setAudioEncodingBitRate(192_000); setAudioSamplingRate(48_000) }
            // held sideways, the video is a sideways one too
            setOrientationHint(if (c.front) (c.orientation - turn + 360) % 360 else (c.orientation + turn) % 360)
            prepare()
            if (sound && !lapse) microphone(this)
        }
        recorder = rec; videoOut = out
        tex.setDefaultBufferSize(size.width, size.height)
        val p = Surface(tex); preview = p
        jpeg = snapshot?.let { s -> ImageReader.newInstance(s.width, s.height, ImageFormat.JPEG, 3).apply {
            setOnImageAvailableListener({ r -> r.acquireNextImage()?.use { img -> val b = img.planes[0].buffer; jpegOut.trySend(ByteArray(b.remaining()).also { b.get(it) }) } }, h)
        } }
        val d = openDevice(c.id); device = d
        val ten = if (hlg) rec.surface else null
        session = runCatching { makeSession(d, listOfNotNull(p, rec.surface, jpeg?.surface), fast, hlg = ten) }.getOrElse {
            // no picture stream beside the video on this camera
            runCatching { jpeg?.close() }; jpeg = null
            makeSession(d, listOf(p, rec.surface), fast, hlg = ten)
        }
        highSpeed = fast
        val b = d.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
            addTarget(p); addTarget(rec.surface)
            controls(this, video = true)
        }
        val s = session!!
        if (fast && Build.VERSION.SDK_INT >= 23) (s as CameraConstrainedHighSpeedCaptureSession).let { hs -> hs.setRepeatingBurst(hs.createHighSpeedRequestList(b.build()), null, h) }
        else s.setRepeatingRequest(b.build(), meter, h)
        rec.start()
    } }

    /** The direction of the phone's own microphones (Android 10+), or a microphone that is plugged in. */
    private fun microphone(r: MediaRecorder) {
        if (Build.VERSION.SDK_INT >= 29) {
            if (mic == 1 || mic == 2) runCatching { r.setPreferredMicrophoneDirection(if (mic == 1) android.media.MicrophoneDirection.MIC_DIRECTION_TOWARDS_USER else android.media.MicrophoneDirection.MIC_DIRECTION_AWAY_FROM_USER) }
            zoomSound(r)
        }
        if (mic == 3 && Build.VERSION.SDK_INT >= 28) runCatching {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            am.getDevices(android.media.AudioManager.GET_DEVICES_INPUTS).firstOrNull { it.type in intArrayOf(android.media.AudioDeviceInfo.TYPE_USB_DEVICE, android.media.AudioDeviceInfo.TYPE_USB_HEADSET,
                android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET, android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO, 26 /* TYPE_BLE_HEADSET */) }?.let { r.preferredDevice = it }
        }
    }
    private fun zoomSound(r: MediaRecorder) {
        if (Build.VERSION.SDK_INT >= 29 && zoomMic) runCatching { r.setPreferredMicrophoneFieldDimension(((manual.zoom - 1f) / 5f).coerceIn(0f, 1f)) }
    }

    /** How loud the microphone is now, 0..1. */
    fun loudness(): Float = runCatching { (recorder?.maxAmplitude ?: 0) / 32767f }.getOrDefault(0f)
    fun pause(): Boolean = Build.VERSION.SDK_INT >= 24 && runCatching { recorder!!.pause() }.isSuccess
    fun resume(): Boolean = Build.VERSION.SDK_INT >= 24 && runCatching { recorder!!.resume() }.isSuccess
    /** A picture can be taken while the video records. */
    val canSnap get() = recorder != null && jpeg != null && !highSpeed

    /** Keeps [x], [y] sharp and well lit while it moves (tracking); null lets go. */
    fun follow(x: Float?, y: Float = 0f) { spot = if (x == null) null else x to y; tapFocus = false; h.post { applyManual() } }
    /** Auto framing: shows only [r] of the picture (0..1 of the sensor). */
    fun framing(r: android.graphics.RectF?) { frame = r; h.post { applyManual() } }

    /** Ends the recording; true when a video was saved. */
    fun stopVideo(): Boolean {
        val ok = runCatching { session?.stopRepeating(); recorder?.stop(); true }.getOrDefault(false)
        runCatching { recorder?.release() }; recorder = null
        videoOut?.close(ok); videoOut = null
        return ok
    }

    private fun controls(b: CaptureRequest.Builder, video: Boolean) {
        val m = manual; val c = info ?: return
        b.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        if ((m.iso != null || m.exposureNs != null) && c.manual) {
            b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
            b.set(CaptureRequest.SENSOR_SENSITIVITY, (m.iso ?: autoIso).coerceIn(c.iso.lower, c.iso.upper))
            b.set(CaptureRequest.SENSOR_EXPOSURE_TIME, (m.exposureNs ?: autoExp).coerceIn(c.exposure.lower, if (video) minOf(c.exposure.upper, 33_000_000L) else c.exposure.upper))
        } else {
            b.set(CaptureRequest.CONTROL_AE_MODE, when (if (c.flash) m.flash else 0) { 1 -> CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH; 2 -> CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH; else -> CaptureRequest.CONTROL_AE_MODE_ON })
            b.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, m.ev.coerceIn(c.evRange.lower, c.evRange.upper))
            b.set(CaptureRequest.CONTROL_AE_LOCK, m.lockAe)
        }
        if (video) b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, Range(if (highSpeed || recFps > 60 || !m.autoFps) recFps else minOf(recFps, 30).coerceAtLeast(recFps / 2), recFps))
        // where the light is measured, and what stays sharp
        c.sensorRect?.let { r ->
            fun box(x: Float, y: Float, k: Float): Array<android.hardware.camera2.params.MeteringRectangle> {
                val hw = (r.width() * k / 2).toInt(); val hh = (r.height() * k / 2).toInt()
                val cx = (r.left + x * r.width()).toInt().coerceIn(r.left + hw, r.right - hw); val cy = (r.top + y * r.height()).toInt().coerceIn(r.top + hh, r.bottom - hh)
                return arrayOf(android.hardware.camera2.params.MeteringRectangle(cx - hw, cy - hh, hw * 2, hh * 2, android.hardware.camera2.params.MeteringRectangle.METERING_WEIGHT_MAX - 1))
            }
            val at = spot
            if (at != null) box(at.first, at.second, .16f).let { b.set(CaptureRequest.CONTROL_AF_REGIONS, it); b.set(CaptureRequest.CONTROL_AE_REGIONS, it) }
            else if (m.metering != 1) b.set(CaptureRequest.CONTROL_AE_REGIONS, box(.5f, .5f, if (m.metering == 0) .5f else .08f))
        }
        if (c.lensFix && Build.VERSION.SDK_INT >= 28) b.set(CaptureRequest.DISTORTION_CORRECTION_MODE, if (m.lensFix) CaptureRequest.DISTORTION_CORRECTION_MODE_HIGH_QUALITY else CaptureRequest.DISTORTION_CORRECTION_MODE_OFF)
        b.set(CaptureRequest.FLASH_MODE, if (m.flash == 3 && c.flash) CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF)
        if (m.focus != null && c.minFocus > 0) {
            b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF); b.set(CaptureRequest.LENS_FOCUS_DISTANCE, m.focus * c.minFocus)
        } else b.set(CaptureRequest.CONTROL_AF_MODE, when {
            video -> CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO
            // after a tap the focus stays where it was put: switching back to continuous here made the shot scan again (soft pictures)
            tapFocus -> CaptureRequest.CONTROL_AF_MODE_AUTO
            else -> CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
        })
        // optical stabilisation for pictures (the lens moves against the hand), where the lens has it
        if (!video && c.ois) b.set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON)
        if (m.kelvin != null && c.manual) {
            b.set(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_OFF)
            b.set(CaptureRequest.COLOR_CORRECTION_MODE, CaptureRequest.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX)
            b.set(CaptureRequest.COLOR_CORRECTION_GAINS, warmth(m.kelvin))
            colour?.let { b.set(CaptureRequest.COLOR_CORRECTION_TRANSFORM, it) }
        } else b.set(CaptureRequest.CONTROL_AWB_MODE, m.awb)
        if (video) b.set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, if (m.steady && c.superSteady) 2 /* PREVIEW_STABILIZATION */ else if (m.stabilise) CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON else CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF)
        if (Build.VERSION.SDK_INT >= 30) b.set(CaptureRequest.CONTROL_ZOOM_RATIO, m.zoom.coerceIn(c.zoom.lower, c.zoom.upper))
        else c.sensorRect?.let { r -> val z = m.zoom.coerceIn(1f, c.zoom.upper); val w = (r.width() / z).toInt(); val hh = (r.height() / z).toInt()
            b.set(CaptureRequest.SCALER_CROP_REGION, Rect(r.centerX() - w / 2, r.centerY() - hh / 2, r.centerX() + w / 2, r.centerY() + hh / 2)) }
        frame?.let { f -> c.sensorRect?.let { r -> if (Build.VERSION.SDK_INT >= 30)
            b.set(CaptureRequest.SCALER_CROP_REGION, Rect((r.left + f.left * r.width()).toInt(), (r.top + f.top * r.height()).toInt(), (r.left + f.right * r.width()).toInt(), (r.top + f.bottom * r.height()).toInt())) } }
    }

    /** The colour matrix the camera chose last: a set temperature keeps it. */
    @Volatile private var colour: android.hardware.camera2.params.ColorSpaceTransform? = null

    /** Red and blue gains for light of [k] kelvin: warm light needs more blue, a blue sky more red. */
    private fun warmth(k: Int): android.hardware.camera2.params.RggbChannelVector {
        val t = k / 100.0
        val r = if (t <= 66) 255.0 else 329.698727446 * Math.pow(t - 60, -0.1332047592)
        val g = if (t <= 66) 99.4708025861 * Math.log(t) - 161.1195681661 else 288.1221695283 * Math.pow(t - 60, -0.0755148492)
        val b = if (t >= 66) 255.0 else if (t <= 19) 1.0 else 138.5177312231 * Math.log(t - 10) - 305.0447927307
        // a sensor sees green about twice as strongly as red or blue in daylight
        val rr = (g / r.coerceIn(1.0, 255.0) * 2.0).toFloat().coerceIn(1f, 4f); val bb = (g / b.coerceIn(1.0, 255.0) * 1.7).toFloat().coerceIn(1f, 4f)
        return android.hardware.camera2.params.RggbChannelVector(rr, 1f, 1f, bb)
    }

    private fun repeat() {
        val d = device ?: return; val s = session ?: return; val p = preview ?: return
        if (highSpeed) return
        runCatching {
            val b = d.createCaptureRequest(if (recorder != null) CameraDevice.TEMPLATE_RECORD else CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(p); recorder?.surface?.let { addTarget(it) }; motion?.surface?.let { addTarget(it) }; controls(this, recorder != null)
            }
            s.setRepeatingRequest(b.build(), meter, h)
        }
    }

    @Volatile private var setPending = false
    /** New settings: the request is rebuilt on the camera thread, at most once per pass (a pinch or a zoom ramp sends many). */
    fun set(m: Manual) {
        // a new focus distance, or a new lens, goes back to continuous focus; zoom and exposure keep a tapped focus point
        if (m.focus != manual.focus || m.zoom != manual.zoom) tapFocus = false
        val z = m.zoom != manual.zoom
        manual = m
        if (z && zoomMic) h.post { recorder?.let { zoomSound(it) } }
        if (setPending) return
        setPending = true
        h.post { setPending = false; applyManual() }
    }

    private fun applyManual() {
        if (highSpeed) { // a high-speed session takes only a burst; zoom and focus still follow
            val d = device ?: return; val s = session ?: return; val p = preview ?: return; val r = recorder ?: return
            if (Build.VERSION.SDK_INT >= 23) runCatching {
                val b = d.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply { addTarget(p); addTarget(r.surface); controls(this, true) }
                (s as CameraConstrainedHighSpeedCaptureSession).let { hs -> hs.setRepeatingBurst(hs.createHighSpeedRequestList(b.build()), null, h) }
            }
        } else repeat()
    }

    /** Closes the camera on its own thread (leaving the screen, or before another camera opens). */
    suspend fun closeAsync() = withContext(camThread) { close() }

    /** Focus and exposure on a point of the preview ([x], [y] 0..1 across the sensor's picture); a later setting change goes back to continuous focus. */
    fun focusAt(x: Float, y: Float) {
        val d = device ?: return; val s = session ?: return; val p = preview ?: return; val r = info?.sensorRect ?: return
        if (highSpeed) return
        val cx = (r.left + x * r.width()).toInt(); val cy = (r.top + y * r.height()).toInt(); val half = r.width() / 12
        tapFocus = manual.focus == null; spot = null
        val region = arrayOf(android.hardware.camera2.params.MeteringRectangle(maxOf(r.left, cx - half), maxOf(r.top, cy - half), half * 2, half * 2, android.hardware.camera2.params.MeteringRectangle.METERING_WEIGHT_MAX - 1))
        runCatching {
            val b = d.createCaptureRequest(if (recorder != null) CameraDevice.TEMPLATE_RECORD else CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(p); recorder?.surface?.let { addTarget(it) }; motion?.surface?.let { addTarget(it) }; controls(this, recorder != null)
                set(CaptureRequest.CONTROL_AF_REGIONS, region); set(CaptureRequest.CONTROL_AE_REGIONS, region)
                if (manual.focus == null) set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
            }
            s.setRepeatingRequest(b.build(), meter, h)
            if (manual.focus == null) { b.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START); s.capture(b.build(), meter, h) }
        }
    }

    /** JPEG orientation for a phone turned [deviceDeg] degrees. */
    fun jpegOrientation(deviceDeg: Int): Int { val c = info ?: return 0; return if (c.front) (c.orientation - deviceDeg + 360) % 360 else (c.orientation + deviceDeg) % 360 }

    /** One picture. [tune] can change the request (a bracket's exposure, a long exposure); returns the JPEG. */
    suspend fun shoot(deviceDeg: Int, still: Boolean = true, focusFirst: Boolean = false, tune: (CaptureRequest.Builder) -> Unit = {}): ByteArray? {
        val d = device ?: return null; val s = session ?: return null; val j = jpeg ?: return null
        while (jpegOut.tryReceive().isSuccess) {}
        if (focusFirst && recorder == null) precapture()
        val b = d.createCaptureRequest(if (recorder != null) CameraDevice.TEMPLATE_VIDEO_SNAPSHOT else CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
            addTarget(j.surface); preview?.let { addTarget(it) }; recorder?.surface?.let { addTarget(it) }
            controls(this, recorder != null)
            set(CaptureRequest.JPEG_ORIENTATION, jpegOrientation(deviceDeg)); set(CaptureRequest.JPEG_QUALITY, jpegQuality.coerceIn(50, 100).toByte())
            if (still) { set(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY); set(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_HIGH_QUALITY) }
            if (ultra && Build.VERSION.SDK_INT >= 31) { set(CaptureRequest.SENSOR_PIXEL_MODE, CaptureRequest.SENSOR_PIXEL_MODE_MAXIMUM_RESOLUTION)
                // the full-pixel mode takes the whole sensor and only its own output
                preview?.let { removeTarget(it) }; set(CaptureRequest.CONTROL_AF_REGIONS, null); set(CaptureRequest.CONTROL_AE_REGIONS, null) }
            tune(this)
        }
        s.capture(b.build(), null, h)
        val exp = b.build().get(CaptureRequest.SENSOR_EXPOSURE_TIME) ?: 0L
        return withTimeout(8_000L + exp / 1_000_000L * 2) { jpegOut.receive() }
    }

    /**
     * Before a picture, like the phone's own camera: when the lens is not sharp yet (still scanning, or never focused), focus once
     * and wait for it (at most about 0.8 s); with the flash on or automatic, meter for it first. Then the picture is taken in focus,
     * not in the middle of a focus scan.
     */
    private suspend fun precapture() {
        val d = device ?: return; val s = session ?: return; val p = preview ?: return; val c = info ?: return
        if (manual.focus != null || c.minFocus <= 0f) return
        val sharp = afState == CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED || afState == CaptureResult.CONTROL_AF_STATE_PASSIVE_FOCUSED
        val flashMeter = c.flash && (manual.flash == 1 || manual.flash == 2)
        if (sharp && !flashMeter) return
        runCatching {
            val b = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(p); motion?.surface?.let { addTarget(it) }; controls(this, false)
                if (!sharp) set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START)
                if (flashMeter) set(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER, CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_START)
            }
            s.capture(b.build(), meter, h)
        }
        val until = System.currentTimeMillis() + 800
        while (System.currentTimeMillis() < until) {
            val st = afState
            if (st == CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED || st == CaptureResult.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED ||
                (sharp && st == CaptureResult.CONTROL_AF_STATE_PASSIVE_FOCUSED)) break
            kotlinx.coroutines.delay(30)
        }
        if (flashMeter) kotlinx.coroutines.delay(150)
    }

    /** After a picture that locked focus: back to continuous focus, unless a tap holds a point. */
    fun releaseFocus() {
        if (tapFocus) return
        val d = device ?: return; val s = session ?: return; val p = preview ?: return
        if (highSpeed || recorder != null) return
        runCatching {
            val b = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(p); motion?.surface?.let { addTarget(it) }; controls(this, false)
                set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_CANCEL)
            }
            s.capture(b.build(), meter, h)
        }
        repeat()
    }

    /** Sets a fixed exposure on a request (AE off). */
    fun fixed(b: CaptureRequest.Builder, iso: Int, expNs: Long) {
        val c = info ?: return
        b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
        b.set(CaptureRequest.SENSOR_SENSITIVITY, iso.coerceIn(c.iso.lower, c.iso.upper))
        b.set(CaptureRequest.SENSOR_EXPOSURE_TIME, expNs.coerceIn(c.exposure.lower, c.exposure.upper))
        b.set(CaptureRequest.SENSOR_FRAME_DURATION, expNs.coerceIn(c.exposure.lower, c.exposure.upper))
    }

    /**
     * Expert RAW: [n] RAW frames averaged into one 16-bit DNG (less noise, full dynamic range), written to [out].
     * With n = 1 it is a plain RAW picture.
     */
    suspend fun rawStack(n: Int, deviceDeg: Int, jpegTo: ((ByteArray) -> Unit)? = null, out: () -> OutputStream?): Boolean {
        val d = device ?: return false; val s = session ?: return false; val rr = rawReader ?: return false; val c = info ?: return false
        while (true) { val r = rawOut.tryReceive().getOrNull() ?: break; r.close() }
        while (jpegOut.tryReceive().isSuccess) {}
        var sum: IntArray? = null; var w = 0; var hh = 0; var first: CaptureResult? = null
        var frame: ShortArray? = null; var ref: IntArray? = null; var sw = 0; var sh = 0
        var lx = 0; var ly = 0
        repeat(n) { k ->
            val done = CompletableDeferred<TotalCaptureResult>()
            // the first frame also gives the JPEG beside the DNG (Expert RAW saves both)
            val withJpeg = false   // RAW and full-size JPEG in one request is refused by many cameras (the capture never came): the JPEG is taken on its own after
            val b = d.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(rr.surface); preview?.let { addTarget(it) }; if (withJpeg) addTarget(jpeg!!.surface); controls(this, false)
                set(CaptureRequest.JPEG_ORIENTATION, jpegOrientation(deviceDeg)); set(CaptureRequest.JPEG_QUALITY, jpegQuality.coerceIn(50, 100).toByte())
                set(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_OFF)
                set(CaptureRequest.STATISTICS_LENS_SHADING_MAP_MODE, CaptureRequest.STATISTICS_LENS_SHADING_MAP_MODE_ON)
            }
            s.capture(b.build(), object : CameraCaptureSession.CaptureCallback() {
                override fun onCaptureCompleted(x: CameraCaptureSession, r: CaptureRequest, res: TotalCaptureResult) { done.complete(res) }
            }, h)
            val img = withTimeoutOrNull(6_000) { rawOut.receive() } ?: return false
            val res = withTimeoutOrNull(6_000) { done.await() } ?: run { img.close(); return false }
            if (withJpeg) runCatching { withTimeout(4_000) { jpegOut.receive() } }.getOrNull()?.let { jpegTo!!(it) }
            if (first == null) first = res
            img.use { im ->
                w = im.width; hh = im.height
                val p = im.planes[0]; val buf = p.buffer.order(ByteOrder.LITTLE_ENDIAN); val rs = p.rowStride
                val f = frame ?: ShortArray(w * hh).also { frame = it }
                for (y in 0 until hh) { val o = y * rs; for (x in 0 until w) f[y * w + x] = buf.getShort(o + x * 2) }
            }
            val f = frame!!
            // hand-held: each frame is moved onto the first by whole Bayer quads (even pixels), found on a small grey copy
            val q = 8; sw = w / q; sh = hh / q
            val small = IntArray(sw * sh) { i -> val x = (i % sw) * q; val y = (i / sw) * q
                (f[y * w + x].toInt() and 0xFFFF) + (f[y * w + x + 1].toInt() and 0xFFFF) + (f[(y + 1) * w + x].toInt() and 0xFFFF) + (f[(y + 1) * w + x + 1].toInt() and 0xFFFF) }
            var dx = 0; var dy = 0
            val rf = ref
            if (rf == null) ref = small else {
                var best = Long.MAX_VALUE; val r = 6
                for (oy in -r..r) for (ox in -r..r) {
                    var acc = 0L; var y = r; while (y < sh - r) { var x = r; while (x < sw - r) { acc += kotlin.math.abs(rf[y * sw + x] - small[(y + oy) * sw + x + ox]); x += 2 }; y += 2 }
                    if (acc < best) { best = acc; lx = ox; ly = oy }
                }
                dx = lx * q; dy = ly * q
            }
            val acc = sum ?: IntArray(w * hh).also { sum = it }
            for (y in 0 until hh) { val yy = (y + dy).coerceIn(0, hh - 1).let { if ((it - y) % 2 != 0) y else it }
                for (x in 0 until w) { val xx = (x + dx).coerceIn(0, w - 1).let { if ((it - x) % 2 != 0) x else it }
                    acc[y * w + x] += f[yy * w + xx].toInt() and 0xFFFF } }
        }
        val acc = sum ?: return false; val res = first ?: return false
        val bb = ByteBuffer.allocateDirect(w * hh * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (v in acc) bb.putShort((v / n).toShort())
        bb.rewind()
        val o = out() ?: return false
        return runCatching {
            DngCreator(c.chars, res).use { dng ->
                dng.setOrientation(when (jpegOrientation(deviceDeg)) { 90 -> android.media.ExifInterface.ORIENTATION_ROTATE_90; 180 -> android.media.ExifInterface.ORIENTATION_ROTATE_180
                    270 -> android.media.ExifInterface.ORIENTATION_ROTATE_270; else -> android.media.ExifInterface.ORIENTATION_NORMAL })
                o.use { dng.writeByteBuffer(it, Size(w, hh), bb, 0) }
            }
            true
        }.getOrDefault(false)
    }

    /** True when the open photo session has a RAW stream. */
    val hasRaw get() = rawReader != null

    fun close() {
        runCatching { session?.close() }; session = null
        runCatching { device?.close() }; device = null
        runCatching { preview?.release() }; preview = null
        runCatching { jpeg?.close() }; jpeg = null
        runCatching { rawReader?.close() }; rawReader = null
        motion?.release(); motion = null
        if (recorder != null) stopVideo()
    }

    fun release() { h.post { close(); thread.quitSafely() } }
}
