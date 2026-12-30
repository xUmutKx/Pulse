package com.umutk.pulse.features

import android.content.Context
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.tr
import kotlin.math.abs

/** Every kind of code ZXing reads: QR, Data Matrix, Aztec, PDF417 and the shop and library barcodes. */
private val BARCODE_FORMATS = listOf(BarcodeFormat.QR_CODE, BarcodeFormat.DATA_MATRIX, BarcodeFormat.AZTEC, BarcodeFormat.PDF_417, BarcodeFormat.MAXICODE, BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A, BarcodeFormat.UPC_E, BarcodeFormat.CODE_128, BarcodeFormat.CODE_39, BarcodeFormat.CODE_93, BarcodeFormat.ITF, BarcodeFormat.CODABAR, BarcodeFormat.RSS_14, BarcodeFormat.RSS_EXPANDED)

/** Back camera into a preview surface plus a YUV reader; every frame's luminance goes to ZXing until a QR code reads. */
private class QrCamera(ctx: Context, private val preview: Surface, private val size: Size, private val onFail: (String) -> Unit = {}, private val onText: (String) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private val thread = HandlerThread("qr").apply { start() }
    private val bg = Handler(thread.looper)
    private val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var reader: ImageReader? = null
    @Volatile private var done = false
    private var frameNo = 0
    private val zx = MultiFormatReader().apply { setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to BARCODE_FORMATS, DecodeHintType.TRY_HARDER to true)) }

    fun start(id: String) = bg.post {
        try {
            val r = ImageReader.newInstance(size.width, size.height, ImageFormat.YUV_420_888, 2).also { reader = it }
            r.setOnImageAvailableListener({ frame(it) }, bg)
            cm.openCamera(id, object : CameraDevice.StateCallback() {
                override fun onOpened(d: CameraDevice) {
                    if (done) { d.close(); return }
                    device = d
                    @Suppress("DEPRECATION")
                    d.createCaptureSession(listOf(preview, r.surface), object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(s: CameraCaptureSession) {
                            if (done) return
                            session = s
                            val req = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                addTarget(preview); addTarget(r.surface)
                                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                            }
                            runCatching { s.setRepeatingRequest(req.build(), null, bg) }
                        }
                        override fun onConfigureFailed(s: CameraCaptureSession) { main.post { onFail("configure") } }
                    }, bg)
                }
                override fun onDisconnected(d: CameraDevice) { d.close() }
                override fun onError(d: CameraDevice, e: Int) { d.close(); main.post { onFail("error $e") } }
                override fun onClosed(d: CameraDevice) { thread.quitSafely() }
            }, bg)
        } catch (e: Exception) { main.post { onFail(e.javaClass.simpleName + (e.message?.let { ": $it" } ?: "")) } }
    }

    private fun frame(r: ImageReader) {
        val img = r.acquireLatestImage() ?: return
        try {
            if (done) return
            val p = img.planes[0]
            val buf = p.buffer
            val data = ByteArray(buf.remaining()).also { buf.get(it) }
            // the Y plane is the grey picture; rows may be padded, so the row stride is the data width
            val src = PlanarYUVLuminanceSource(data, p.rowStride, img.height, 0, 0, img.width, img.height, false)
            // the strong reading (QR's own reader, two binarizers, inverted, smaller, the middle enlarged, contrast), every code kind too
            var text = runCatching { com.umutk.pulse.extras.cts.utils.QrScanner.decodeLuma(src)?.text }.getOrNull()
            // a barcode held across the screen lies upright in the camera's (landscape) picture: every other frame is read turned a quarter
            if (text == null && (++frameNo and 1) == 0) {
                val w = img.width; val h = img.height; val rs = p.rowStride
                val rot = ByteArray(w * h)
                for (y in 0 until h) { val row = y * rs; for (x in 0 until w) rot[x * h + (h - 1 - y)] = data[row + x] }
                val rsrc = PlanarYUVLuminanceSource(rot, h, w, 0, 0, h, w, false)
                text = runCatching { zx.decodeWithState(BinaryBitmap(HybridBinarizer(rsrc))).text }.getOrNull(); zx.reset()
            }
            val found = text
            if (found != null) { done = true; main.post { onText(found) } }
        } finally { img.close() }
    }

    fun stop() {
        done = true
        bg.post {
            runCatching { session?.close(); device?.close(); reader?.close() }
            if (device == null) thread.quitSafely()
            session = null; device = null; reader = null
        }
    }

    companion object {
        fun backCamera(cm: CameraManager): String? = runCatching {
            cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK }
                ?: cm.cameraIdList.firstOrNull()
        }.getOrNull()

        /** A 16:9 size near 1280x720: sharp enough for small codes, light enough to decode every frame. */
        fun pick(cm: CameraManager, id: String): Size =
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)?.getOutputSizes(ImageFormat.YUV_420_888)
                ?.filter { it.width * 9 == it.height * 16 }?.minByOrNull { abs(it.width - 1280) } ?: Size(1280, 720)
    }
}

/** Full-screen camera finder; [onText] gets the first QR code read, then the window closes. Needs the camera permission. */
@Composable
fun QrScanDialog(onText: (String) -> Unit, onPhoto: (() -> Unit)? = null, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) { QrFinder(onText, onPhoto, onClose) }
}

/**
 * The camera finder drawn in place (the scanner activity shows it over its page, no extra window): the back camera's picture, the frame, Cancel, and — when the
 * camera cannot start, or for a code that does not read live — [onPhoto], which takes a still picture with the camera app and reads the code in it.
 */
@Composable
fun QrFinder(onText: (String) -> Unit, onPhoto: (() -> Unit)? = null, onClose: () -> Unit) {
    var cam by remember { mutableStateOf<QrCamera?>(null) }
    // a camera that cannot give the first size (some phones refuse 16:9 with a second stream) is opened again at 640 x 480; what failed is shown, never a black screen
    var err by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { cam?.stop() } }
    // the picture and its frame stand under the front camera, never behind it
    Box(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.Center) {
            AndroidView(factory = { c ->
                TextureView(c).apply {
                    var tries = 0
                    fun open(st: SurfaceTexture) {
                        val cm = c.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                        val id = QrCamera.backCamera(cm) ?: run { err = tr("No camera found", "Kamera bulunamadı"); return }
                        val size = if (tries == 0) runCatching { QrCamera.pick(cm, id) }.getOrDefault(Size(1280, 720)) else Size(640, 480)
                        st.setDefaultBufferSize(size.width, size.height)
                        cam?.stop()
                        cam = QrCamera(c, Surface(st), size, onFail = { why ->
                            if (tries++ == 0) open(st) else err = tr("The camera could not start ($why)", "Kamera açılamadı ($why)")
                        }) { onText(it); onClose() }.also { it.start(id) }
                    }
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) { open(st) }
                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean { cam?.stop(); cam = null; return true }
                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                    }
                    // the surface may be ready before the listener is set: the camera opens at once then
                    surfaceTexture?.let { if (isAvailable) open(it) }
                }
            }, modifier = Modifier.fillMaxWidth().aspectRatio(9f / 16f))   // the phone is upright: the 16:9 picture stands as 9:16
            Box(Modifier.size(240.dp).clip(RoundedCornerShape(16.dp)).border(3.dp, Look.accent, RoundedCornerShape(16.dp)))
            err?.let { androidx.compose.material3.Text(it, color = Color.White, modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(24.dp)) }
        Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onPhoto != null) PButton(tr("Photo", "Fotoğraf")) { cam?.stop(); cam = null; onPhoto() }
            PButton(tr("Cancel", "İptal")) { onClose() }
        }
    }
}

/**
 * Reads a code from a picture (a photo taken by the camera app, or one picked from the gallery): scaled down to about 1600 pixels, then ZXing tries it as it is,
 * inverted, and turned a quarter (a barcode lying across the photo). Runs on the calling thread: call it off the main thread.
 */
fun decodeQrImage(ctx: Context, uri: android.net.Uri): String? = runCatching {
    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
    var sample = 1
    while (o.outWidth / sample > 1600 || o.outHeight / sample > 1600) sample *= 2
    val bmp = ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
    val zx = MultiFormatReader().apply { setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to BARCODE_FORMATS, DecodeHintType.TRY_HARDER to true)) }
    fun read(b: android.graphics.Bitmap): String? {
        val px = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
        val src = com.google.zxing.RGBLuminanceSource(b.width, b.height, px)
        return runCatching { com.umutk.pulse.extras.cts.utils.QrScanner.decodeLuma(src, deep = true, strict = false)?.text }.getOrNull()
            ?: runCatching { zx.decodeWithState(BinaryBitmap(HybridBinarizer(src.invert()))).text }.getOrNull().also { zx.reset() }
    }
    read(bmp) ?: read(android.graphics.Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, android.graphics.Matrix().apply { postRotate(90f) }, true))
}.getOrNull()
