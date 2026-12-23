package com.umutk.pulse.extras.camera

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.MediaRecorder
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import android.view.Surface
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Dual recording: two cameras at once, drawn into one picture on the graphics chip (one small inside the other, side by side, or one alone)
 * and recorded as it is seen, or each camera into a video of its own.
 */
internal class DualCam(private val ctx: Context) {
    companion object {
        const val PIP = 0; const val SPLIT = 1; const val SINGLE = 2

        /** The pairs this phone can open together (Android 11 tells; before it the back and front are tried). */
        fun pairs(c: Context, cams: List<CamInfo>): List<Pair<CamInfo, CamInfo>> {
            val back = cams.filter { !it.front }; val front = cams.filter { it.front }
            if (back.isEmpty()) return emptyList()
            if (Build.VERSION.SDK_INT >= 30) {
                val sets = runCatching { (c.getSystemService(Context.CAMERA_SERVICE) as CameraManager).concurrentCameraIds }.getOrDefault(emptySet())
                val out = ArrayList<Pair<CamInfo, CamInfo>>()
                for (a in cams) for (b in cams) if (a !== b && !a.front && sets.any { a.id in it && b.id in it } && out.none { it.first === b && it.second === a }) out += a to b
                if (out.isNotEmpty()) return out.sortedBy { if (it.second.front) 0 else 1 }
            }
            return front.firstOrNull()?.let { listOf(back.first() to it) } ?: emptyList()
        }
    }

    @Volatile var layout = PIP
    /** The second camera is the large one. */
    @Volatile var swap = false
    /** Where the small picture sits: its middle, 0..1 of the frame. */
    @Volatile var px = .76f
    @Volatile var py = .2f
    @Volatile var mirror = true
    @Volatile var zoom = 1f

    private val thread = HandlerThread("pulse-dual").apply { start() }
    private val h = Handler(thread.looper)
    private class Cam(val info: CamInfo) { var tex = 0; var st: SurfaceTexture? = null; var surf: Surface? = null; var size = Size(1280, 720); val m = FloatArray(16); var fresh = false; var ready = false
        var jpeg: android.media.ImageReader? = null; var got: ((ByteArray) -> Unit)? = null
        var dev: CameraDevice? = null; var ses: CameraCaptureSession? = null }
    private class Rec(val r: MediaRecorder, val out: CameraStore.VideoOut, val egl: EGLSurface, val w: Int, val h: Int, val only: Int)

    private var dpy: EGLDisplay = EGL14.EGL_NO_DISPLAY; private var ectx: EGLContext = EGL14.EGL_NO_CONTEXT; private var cfg: EGLConfig? = null
    private var view: EGLSurface = EGL14.EGL_NO_SURFACE; private var viewW = 1; private var viewH = 1
    private var prog = 0
    private var cams = emptyList<Cam>()
    @Volatile private var recs = emptyList<Rec>()
    private var gone = false
    /** Nothing of a frame earlier than this is written (a paused recording). */
    private var t0 = 0L

    fun start(a: CamInfo, b: CamInfo, screen: SurfaceTexture, w: Int, hh: Int, failed: () -> Unit) = h.post {
        runCatching {
            viewW = w; viewH = hh; screen.setDefaultBufferSize(w, hh)
            egl(Surface(screen)); prog = program()
            cams = listOf(a, b).map { Cam(it) }
            cams.forEach { c ->
                val id = IntArray(1); GLES20.glGenTextures(1, id, 0); c.tex = id[0]
                GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, c.tex)
                for (p in intArrayOf(GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_TEXTURE_MAG_FILTER)) GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, p, GLES20.GL_LINEAR)
                for (p in intArrayOf(GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_TEXTURE_WRAP_T)) GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, p, GLES20.GL_CLAMP_TO_EDGE)
                // two at once are promised at 1440 x 1080 or 720p at most
                c.size = c.info.previewSizes.filter { it.width <= 1920 && it.height <= 1080 && kotlin.math.abs(it.width * 9 - it.height * 16) < 160 }.let { l -> l.filter { it.width <= 1280 }.maxByOrNull { it.width } ?: l.minByOrNull { it.width } } ?: Size(1280, 720)
                c.st = SurfaceTexture(c.tex).apply { setDefaultBufferSize(c.size.width, c.size.height); setOnFrameAvailableListener({ c.fresh = true; draw() }, h) }
                c.surf = Surface(c.st)
                // pictures of both: full HD beside the preview is what two cameras at once are promised
                c.info.jpegSizes.firstOrNull { it.width <= 1920 && kotlin.math.abs(it.width * 9 - it.height * 16) < 160 }?.let { z -> c.jpeg = android.media.ImageReader.newInstance(z.width, z.height, android.graphics.ImageFormat.JPEG, 2).apply {
                    setOnImageAvailableListener({ r -> r.acquireNextImage()?.use { i -> val b = i.planes[0].buffer; val a = ByteArray(b.remaining()).also { b.get(it) }; val g = c.got; c.got = null; g?.invoke(a) } }, h) } }
            }
            cams.forEach { open(it, failed) }
        }.onFailure { failed() }
    }

    @SuppressLint("MissingPermission") @Suppress("DEPRECATION")
    private fun open(c: Cam, failed: () -> Unit) {
        (ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager).openCamera(c.info.id, object : CameraDevice.StateCallback() {
            override fun onOpened(d: CameraDevice) {
                if (gone) { d.close(); return }
                c.dev = d
                fun session(l: List<Surface>, refused: () -> Unit) { runCatching { d.createCaptureSession(l, object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(s: CameraCaptureSession) { c.ses = s; request(c) }
                    override fun onConfigureFailed(s: CameraCaptureSession) { refused() }
                }, h) }.onFailure { refused() } }
                session(listOfNotNull(c.surf, c.jpeg?.surface)) { c.jpeg?.close(); c.jpeg = null; session(listOf(c.surf!!)) { failed() } }
            }
            override fun onDisconnected(d: CameraDevice) { d.close(); c.dev = null }
            override fun onError(d: CameraDevice, e: Int) { d.close(); c.dev = null; if (!gone) failed() }
        }, h)
    }

    private fun request(c: Cam) {
        val d = c.dev ?: return; val s = c.ses ?: return
        runCatching { s.setRepeatingRequest(d.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
            addTarget(c.surf!!); set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO); set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO)
            if (Build.VERSION.SDK_INT >= 30 && !c.info.front) set(CaptureRequest.CONTROL_ZOOM_RATIO, zoom.coerceIn(c.info.zoom.lower, c.info.zoom.upper))
        }.build(), null, h) }
    }
    fun zoomTo(z: Float) { zoom = z; h.post { cams.filter { !it.info.front }.take(1).forEach { request(it) } } }

    private fun egl(s: Surface) {
        dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); val v = IntArray(2); check(EGL14.eglInitialize(dpy, v, 0, v, 1))
        val cf = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
        EGL14.eglChooseConfig(dpy, intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, 0x3142 /* EGL_RECORDABLE_ANDROID */, 1, EGL14.EGL_NONE), 0, cf, 0, 1, n, 0)
        check(n[0] > 0); cfg = cf[0]
        ectx = EGL14.eglCreateContext(dpy, cfg, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        view = EGL14.eglCreateWindowSurface(dpy, cfg, s, intArrayOf(EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(dpy, view, view, ectx))
    }

    private fun program(): Int {
        fun sh(t: Int, s: String) = GLES20.glCreateShader(t).also { GLES20.glShaderSource(it, s); GLES20.glCompileShader(it) }
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, sh(GLES20.GL_VERTEX_SHADER, "attribute vec2 a; uniform vec4 box; uniform vec2 cut; uniform float flip; uniform mat4 m; varying vec2 uv; varying vec2 q;\n" +
            "void main(){ q=a; vec2 t=(a-.5)*cut; t.x*=flip; uv=(m*vec4(t+.5,0.,1.)).xy; gl_Position=vec4(box.xy+(a*2.-1.)*box.zw,0.,1.); }"))
        GLES20.glAttachShader(p, sh(GLES20.GL_FRAGMENT_SHADER, "#extension GL_OES_EGL_image_external : require\nprecision mediump float; uniform samplerExternalOES s; uniform vec2 px; uniform float rad; varying vec2 uv; varying vec2 q;\n" +
            "void main(){ vec4 c=texture2D(s,uv); if(rad>0.){ vec2 d=abs((q-.5)*px)-px*.5+rad; float e=length(max(d,0.))-rad; c.rgb=mix(c.rgb,vec3(1.),smoothstep(-3.5,-2.5,e)); c.a=1.-smoothstep(-1.,0.,e);} gl_FragColor=vec4(c.rgb,c.a); }"))
        GLES20.glLinkProgram(p); return p
    }
    private val quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f)); position(0) }

    // cx, cy: the middle of the box, 0..1 from the top left; w, hh: its share of the frame
    private fun put(c: Cam, cx: Float, cy: Float, w: Float, hh: Float, sw: Int, sH: Int, round: Boolean) {
        if (!c.ready) return
        val bw = w * sw; val bh = hh * sH; val src = c.size.height / c.size.width.toFloat(); val dst = bw / bh
        fun u(n: String) = GLES20.glGetUniformLocation(prog, n)
        GLES20.glUniform4f(u("box"), cx * 2 - 1, 1 - cy * 2, w, hh)
        GLES20.glUniform2f(u("cut"), if (dst < src) dst / src else 1f, if (dst > src) src / dst else 1f)
        GLES20.glUniform1f(u("flip"), if (c.info.front && !mirror) -1f else 1f)
        GLES20.glUniform2f(u("px"), bw, bh); GLES20.glUniform1f(u("rad"), if (round) bw * .1f else 0f)
        GLES20.glUniformMatrix4fv(u("m"), 1, false, c.m, 0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, c.tex)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun scene(w: Int, hh: Int, only: Int) {
        GLES20.glViewport(0, 0, w, hh); GLES20.glClearColor(0f, 0f, 0f, 1f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(prog); GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        val a = GLES20.glGetAttribLocation(prog, "a"); GLES20.glEnableVertexAttribArray(a); GLES20.glVertexAttribPointer(a, 2, GLES20.GL_FLOAT, false, 0, quad)
        if (only >= 0) { put(cams[only], .5f, .5f, 1f, 1f, w, hh, false); return }
        val one = cams[if (swap) 1 else 0]; val two = cams[if (swap) 0 else 1]
        when (layout) {
            SPLIT -> { put(one, .5f, .25f, 1f, .5f, w, hh, false); put(two, .5f, .75f, 1f, .5f, w, hh, false) }
            SINGLE -> put(one, .5f, .5f, 1f, 1f, w, hh, false)
            else -> { put(one, .5f, .5f, 1f, 1f, w, hh, false); put(two, px, py, .32f, .32f, w, hh, true) }
        }
    }

    private fun draw() {
        if (gone) return
        runCatching {
            EGL14.eglMakeCurrent(dpy, view, view, ectx)
            cams.forEach { if (it.fresh) { it.st!!.updateTexImage(); it.st!!.getTransformMatrix(it.m); it.fresh = false; it.ready = true } }
            scene(viewW, viewH, -1); EGL14.eglSwapBuffers(dpy, view)
            val now = System.nanoTime()
            // 30 a second at most: both cameras wake the drawing
            if (recs.isNotEmpty() && now - t0 > 30_000_000L) { t0 = now
                recs.forEach { r -> EGL14.eglMakeCurrent(dpy, r.egl, r.egl, ectx); scene(r.w, r.h, r.only); EGLExt.eglPresentationTimeANDROID(dpy, r.egl, now); EGL14.eglSwapBuffers(dpy, r.egl) }
            }
        }
    }

    /** Starts recording what is seen, or ([apart]) each camera into its own file. */
    fun record(apart: Boolean, sound: Boolean, hevc: Boolean, turn: Int, done: (Boolean) -> Unit) = h.post {
        val made = ArrayList<Rec>()
        val ok = runCatching {
            for (only in if (apart) listOf(0, 1) else listOf(-1)) {
                val out = CameraStore.video(ctx, if (only < 0) "DUAL" else if (cams[only].info.front) "DUAL_FRONT" else "DUAL_BACK$only") ?: error("file")
                val w = 1080; val hh = 1920
                val r = (if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else @Suppress("DEPRECATION") MediaRecorder())
                try {
                    if (sound && only < 1) r.setAudioSource(MediaRecorder.AudioSource.CAMCORDER)
                    r.setVideoSource(MediaRecorder.VideoSource.SURFACE); r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    if (out.fd != null) r.setOutputFile(out.fd) else r.setOutputFile(out.path)
                    r.setVideoSize(w, hh); r.setVideoFrameRate(30); r.setVideoEncodingBitRate(16_000_000)
                    r.setVideoEncoder(if (hevc && Build.VERSION.SDK_INT >= 24) MediaRecorder.VideoEncoder.HEVC else MediaRecorder.VideoEncoder.H264)
                    if (sound && only < 1) { r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC); r.setAudioEncodingBitRate(192_000); r.setAudioSamplingRate(48_000) }
                    r.setOrientationHint(turn); r.prepare()
                    val e = EGL14.eglCreateWindowSurface(dpy, cfg, r.surface, intArrayOf(EGL14.EGL_NONE), 0)
                    r.start(); made += Rec(r, out, e, w, hh, only)
                } catch (e: Throwable) { r.release(); out.close(false); throw e }
            }
        }.isSuccess
        if (!ok) { made.forEach { end(it, false) }; made.clear() }
        recs = made; done(ok)
    }

    /** A picture of both cameras as they are seen, or ([apart]) one of each. */
    fun photo(apart: Boolean, turn: Int, done: (android.net.Uri?, android.graphics.Bitmap?) -> Unit) = h.post {
        val got = arrayOfNulls<ByteArray>(2); var left = cams.size; var ended = false
        fun finish() {
            if (ended) return; ended = true
            val lay = layout; val sw = swap; val x = px; val y = py; val mir = mirror; val front = cams.map { it.info.front }
            Thread { runCatching {
                val b = got.mapIndexed { i, j -> j?.let { a -> Merge.decode(a, 4_000_000).let { q -> if (front[i] && mir) android.graphics.Bitmap.createBitmap(q, 0, 0, q.width, q.height, android.graphics.Matrix().apply { preScale(-1f, 1f) }, true) else q } } }
                fun up(q: android.graphics.Bitmap) = if (turn == 0) q else android.graphics.Bitmap.createBitmap(q, 0, 0, q.width, q.height, android.graphics.Matrix().apply { postRotate(turn.toFloat()) }, true)
                if (apart) { var u: android.net.Uri? = null; b.forEachIndexed { i, q -> if (q != null) u = CameraStore.jpeg(ctx, up(q), if (front[i]) "DUAL_FRONT" else "DUAL_BACK$i") }; done(u, b.firstOrNull { it != null }?.let { android.graphics.Bitmap.createScaledBitmap(it, 160, 160 * it.height / it.width, true) }); return@runCatching }
                val o = android.graphics.Bitmap.createBitmap(1080, 1920, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(o); c.drawColor(android.graphics.Color.BLACK)
                val p = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
                fun put(q: android.graphics.Bitmap?, r: android.graphics.RectF, round: Float) { q ?: return
                    val k = maxOf(r.width() / q.width, r.height() / q.height); val cw = r.width() / k; val ch = r.height() / k
                    c.save(); if (round > 0) c.clipPath(android.graphics.Path().apply { addRoundRect(r, round, round, android.graphics.Path.Direction.CW) }) else c.clipRect(r)
                    c.drawBitmap(q, android.graphics.Rect(((q.width - cw) / 2).toInt(), ((q.height - ch) / 2).toInt(), ((q.width + cw) / 2).toInt(), ((q.height + ch) / 2).toInt()), r, p); c.restore()
                    if (round > 0) c.drawRoundRect(r, round, round, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE; strokeWidth = 5f; color = android.graphics.Color.WHITE }) }
                val one = b[if (sw) 1 else 0]; val two = b[if (sw) 0 else 1]
                when (lay) {
                    SPLIT -> { put(one, android.graphics.RectF(0f, 0f, 1080f, 960f), 0f); put(two, android.graphics.RectF(0f, 960f, 1080f, 1920f), 0f) }
                    SINGLE -> put(one, android.graphics.RectF(0f, 0f, 1080f, 1920f), 0f)
                    else -> { put(one, android.graphics.RectF(0f, 0f, 1080f, 1920f), 0f); put(two, android.graphics.RectF((x - .16f) * 1080, (y - .16f) * 1920, (x + .16f) * 1080, (y + .16f) * 1920), 35f) }
                }
                val r = up(o); done(CameraStore.jpeg(ctx, r, "DUAL"), android.graphics.Bitmap.createScaledBitmap(r, 160, 160 * r.height / r.width, true))
            }.onFailure { done(null, null) } }.start()
        }
        cams.forEachIndexed { i, c ->
            val d = c.dev; val s = c.ses; val j = c.jpeg
            if (d == null || s == null || j == null) { if (--left == 0) finish(); return@forEachIndexed }
            c.got = { a -> got[i] = a; if (--left == 0) finish() }
            runCatching { s.capture(d.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply { addTarget(j.surface); set(CaptureRequest.JPEG_ORIENTATION, c.info.orientation); set(CaptureRequest.JPEG_QUALITY, 96.toByte())
                if (Build.VERSION.SDK_INT >= 30 && !c.info.front) set(CaptureRequest.CONTROL_ZOOM_RATIO, zoom.coerceIn(c.info.zoom.lower, c.info.zoom.upper)) }.build(), null, h) }.onFailure { c.got = null; if (--left == 0) finish() }
        }
        h.postDelayed({ finish() }, 4000)
    }

    private fun end(r: Rec, keep: Boolean): Boolean { val ok = runCatching { r.r.stop() }.isSuccess && keep; EGL14.eglMakeCurrent(dpy, view, view, ectx); EGL14.eglDestroySurface(dpy, r.egl); r.r.release(); r.out.close(ok); return ok }
    fun stop(done: (android.net.Uri?) -> Unit) = h.post { val l = recs; recs = emptyList(); done(l.filter { end(it, true) }.firstOrNull()?.out?.uri) }
    fun loudness() = runCatching { (recs.firstOrNull()?.r?.maxAmplitude ?: 0) / 32767f }.getOrDefault(0f)

    fun release() {
        h.post {
            gone = true
            recs.forEach { end(it, true) }; recs = emptyList()
            cams.forEach { c -> runCatching { c.ses?.close() }; runCatching { c.dev?.close() }; runCatching { c.jpeg?.close() }; runCatching { c.surf?.release() }; runCatching { c.st?.release() } }
            if (dpy != EGL14.EGL_NO_DISPLAY) runCatching {
                EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (view != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(dpy, view)
                EGL14.eglDestroyContext(dpy, ectx); EGL14.eglReleaseThread(); EGL14.eglTerminate(dpy)
            }
            thread.quitSafely()
        }
    }
}
