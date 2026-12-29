package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Handler
import android.os.HandlerThread
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceHolder
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.LaunchedVisible
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The drawing of what lives on the desktop (space, the weather, the satellites, the penguin, the ring) by the graphics chip, on a thread of its own:
 * the desktop itself does nothing for it, so it stays smooth.
 */

/** What is drawn on one surface. Everything here runs on the drawing thread. */
internal abstract class GlStage {
    var w = 1; var h = 1
    /** Surfaces are drawn at this part of their size. */
    open val scale: Float get() = 1f
    open fun make() {}
    open fun sized() {}
    /** [t] seconds since it began, [dt] since the picture before. */
    abstract fun draw(t: Float, dt: Float)
    /** Milliseconds between two pictures. */
    open fun gap(): Long = 16
    /** False: nothing has changed, the last picture stays. */
    open fun moved(): Boolean = true
    /** Told how long a picture took against what it had: a stage that can be drawn coarser becomes so. */
    open fun late() {}
    /** It follows how the phone is held ([SkyTilt]). */
    open val leans: Boolean get() = false

    private var quad = 0
    /** A new surface: whatever the old one held on the chip is gone. */
    fun begin() { quad = buffer(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); make(); sized() }
    protected fun full(p: GlProg, x: Float = 0f, y: Float = 0f, kx: Float = 1f, ky: Float = 1f) {
        GLES20.glUniform4f(p["box"], x, y, kx, ky); GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quad); for (i in 1..3) GLES20.glDisableVertexAttribArray(i)
        GLES20.glEnableVertexAttribArray(0); GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0); GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }
    companion object {
        fun buffer(a: FloatArray): Int { val b: FloatBuffer = ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(a).also { it.position(0) }
            val id = IntArray(1); GLES20.glGenBuffers(1, id, 0); GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, id[0]); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, a.size * 4, b, GLES20.GL_STATIC_DRAW); return id[0] }
        /** A picture on the chip; one whose sides are powers of two repeats and has its smaller copies. */
        fun texture(b: Bitmap): Int { val id = IntArray(1); GLES20.glGenTextures(1, id, 0); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id[0]); val pot = b.width and (b.width - 1) == 0 && b.height and (b.height - 1) == 0
            val wrap = if (pot) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE; GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, if (pot) GLES20.GL_LINEAR_MIPMAP_LINEAR else GLES20.GL_LINEAR); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, b, 0); if (pot) GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D); return id[0] }
        fun bind(unit: Int, tex: Int) { GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex) }
        fun noise(): Bitmap = Bitmap.createBitmap(SkyBody.noise(), 256, 256, Bitmap.Config.ARGB_8888)
    }
}

internal class GlProg(v: String, f: String) {
    val id = GLES20.glCreateProgram(); private val at = HashMap<String, Int>()
    init {
        for ((t, s) in listOf(GLES20.GL_VERTEX_SHADER to v, GLES20.GL_FRAGMENT_SHADER to f)) { val o = GLES20.glCreateShader(t); GLES20.glShaderSource(o, s); GLES20.glCompileShader(o)
            val ok = IntArray(1); GLES20.glGetShaderiv(o, GLES20.GL_COMPILE_STATUS, ok, 0); check(ok[0] != 0) { GLES20.glGetShaderInfoLog(o) }; GLES20.glAttachShader(id, o) }
        listOf("p", "n", "uv", "c").forEachIndexed { i, n -> GLES20.glBindAttribLocation(id, i, n) }; GLES20.glLinkProgram(id)
        val ok = IntArray(1); GLES20.glGetProgramiv(id, GLES20.GL_LINK_STATUS, ok, 0); check(ok[0] != 0) { GLES20.glGetProgramInfoLog(id) }
    }
    operator fun get(n: String): Int = at.getOrPut(n) { GLES20.glGetUniformLocation(id, n) }
    fun use() = GLES20.glUseProgram(id)
}

/** The bodies, sent to the chip as they are first needed. */
internal class GlBodies(private val fine: Boolean) {
    private val prog by lazy { GlProg(SkyShaders.BODY_V, SkyShaders.BODY_F) }
    private val kept = HashMap<String, Pair<Int, Int>>()
    private fun mesh(k: String): Pair<Int, Int> = kept.getOrPut(k) {
        val b = when { k == "station" -> SkyBody.station(false); k == "wings" -> SkyBody.station(true); k.startsWith("sat") -> SkyBody.satellite(k.drop(3).toInt()); k.startsWith("tux") -> SkyBody.tux(k.drop(3).toInt()); k.startsWith("guard") -> SkyBody.guard(k[5] - '0', k[6] - '0')
            else -> k.split(':').let { SkyBody.ring(it[1].toFloat(), it[2].toFloat(), it[3].toFloat(), it[4].toInt(), it[5].toInt()) } }
        GlStage.buffer(b.data()) to b.corners
    }
    /** One body: [m] its turn in rows, [o] a shift in its own units after the turn; ([x], [y]) in pixels from the upper left, [z] pixels to a unit. */
    class Piece(val mesh: String, val m: FloatArray, val x: Float, val y: Float, val z: Float, val o: FloatArray = ZERO, val shade: Float = 1f, val lamp: Boolean = true, val tint: Color = Color.White, val gloss: Float = 1f, /** In front of all before it. */ val over: Boolean = true, /** The colour its lights turn to. */ val led: Color? = null)
    fun draw(l: List<Piece>, w: Int, h: Int, sun: FloatArray) {
        if (l.isEmpty()) return
        val pics = l.filter { it.mesh == PHOTO }; if (pics.isNotEmpty()) { photos(pics, w, h); if (pics.size == l.size) return }
        if (l[0].mesh.startsWith("robot")) { robot(l, w, h, sun); return }
        prog.use(); GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glDepthFunc(GLES20.GL_LEQUAL); GLES20.glDepthMask(true); GLES20.glDisable(GLES20.GL_BLEND); GLES20.glUniform3f(prog["sun"], sun[0], sun[1], sun[2]); GLES20.glUniform1f(prog["fine"], if (fine) 1f else 0f)
        for (q in l) { if (q.mesh == PHOTO) continue; val (b, n) = mesh(q.mesh); if (q.over) GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, b); var at = 0; for (i in 0..3) { val k = SIZES[i]; GLES20.glEnableVertexAttribArray(i); GLES20.glVertexAttribPointer(i, k, GLES20.GL_FLOAT, false, SkyBody.FLOATS * 4, at); at += k * 4 }
            val m = q.m; GLES20.glUniformMatrix3fv(prog["m"], 1, false, floatArrayOf(m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]), 0); GLES20.glUniform3f(prog["o"], q.o[0], q.o[1], q.o[2])
            GLES20.glUniform2f(prog["at"], q.x / w * 2f - 1f, 1f - q.y / h * 2f); GLES20.glUniform2f(prog["z"], q.z * 2f / w, q.z * 2f / h); GLES20.glUniform1f(prog["shade"], q.shade); GLES20.glUniform1f(prog["lamp"], if (q.lamp) 1f else .15f)
            GLES20.glUniform1f(prog["gloss"], q.gloss); GLES20.glUniform3f(prog["tint"], q.tint.red, q.tint.green, q.tint.blue); GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, n) }
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
    }
    private val photoP by lazy { GlProg(SkyShaders.PHOTO_V, SkyShaders.PHOTO_F) }; private var photo = 0; private var quad = 0
    /** The real station: a photograph (assets/space/station.webp), [Piece.z] pixels to one of its two hundred units, turned by the first row of [Piece.m]. */
    private fun photos(l: List<Piece>, w: Int, h: Int) {
        if (photo == 0) { val c = app ?: return; val b = c.assets.open("space/station.webp").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { if (!fine) inSampleSize = 2 }) } ?: return; photo = GlStage.texture(b); b.recycle(); quad = GlStage.buffer(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)) }
        GLES20.glDisable(GLES20.GL_DEPTH_TEST); GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA); photoP.use(); GlStage.bind(0, photo); GLES20.glUniform1i(photoP["tex"], 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quad); for (i in 1..3) GLES20.glDisableVertexAttribArray(i); GLES20.glEnableVertexAttribArray(0); GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)
        for (q in l) { val r = q.z * 100f; GLES20.glUniform4f(photoP["box"], q.x / w * 2f - 1f, 1f - q.y / h * 2f, r * 2f / w, r * 2f / h); GLES20.glUniform2f(photoP["r"], q.m[0], q.m[1]); GLES20.glUniform1f(photoP["shade"], q.shade); GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4) }
        GLES20.glDisable(GLES20.GL_BLEND)
    }
    private val robotP by lazy { GlProg(RobotShaders.V, RobotShaders.F) }; private var model: RobotMesh? = null; private val chip = IntArray(2); private val skins = IntArray(4)
    /** Rivet: a baked model (assets/rivet), lit as in a studio. */
    private fun robot(l: List<Piece>, w: Int, h: Int, sun: FloatArray) {
        val g = model ?: run { val c = checkNotNull(app); val b = c.assets.open("rivet/rivet.bin").use { it.readBytes() }; val m = RobotMesh(b); GLES20.glGenBuffers(2, chip, 0); val d = ByteBuffer.allocateDirect(b.size).order(ByteOrder.nativeOrder()).put(b); d.position(0)
            for ((i, t) in intArrayOf(GLES20.GL_ARRAY_BUFFER, GLES20.GL_ELEMENT_ARRAY_BUFFER).withIndex()) { GLES20.glBindBuffer(t, chip[i]); GLES20.glBufferData(t, b.size, d, GLES20.GL_STATIC_DRAW) }
            for ((i, n) in listOf("c", "n", "m", "p").withIndex()) { val p = checkNotNull(c.assets.open("rivet/rivet_$n.webp").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { if (!fine) inSampleSize = 2 }) }); GLES20.glActiveTexture(GLES20.GL_TEXTURE0); skins[i] = GlStage.texture(p); p.recycle() }; model = m; m }
        val p = robotP; p.use(); GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glDepthFunc(GLES20.GL_LEQUAL); GLES20.glDepthMask(true); GLES20.glDisable(GLES20.GL_BLEND); GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        for (i in 0..3) { GlStage.bind(i, skins[i]); GLES20.glUniform1i(p[NAMES[i]], i) }; GLES20.glActiveTexture(GLES20.GL_TEXTURE0); GLES20.glUniform3f(p["sun"], sun[0], sun[1], sun[2])
        // its coat: the paint's colour (in light, not as it is written), how dark the bare parts are, the colour of its lights
        val c0 = l[0]
        fun lin(v: Float): Float { return Math.pow(v.toDouble(), 2.2).toFloat() }
        GLES20.glUniform3f(p["paint"], lin(c0.tint.red), lin(c0.tint.green), lin(c0.tint.blue)); GLES20.glUniform1f(p["dim"], c0.shade); val lamp = c0.led; GLES20.glUniform4f(p["led"], lin(lamp?.red ?: 1f), lin(lamp?.green ?: 1f), lin(lamp?.blue ?: 1f), if (lamp == null) 0f else 1f)
        // what throws shade: the two eyes and the case
        val balls = FloatArray(12); fun ball(i: Int, q: Piece, x: Float, y: Float, r: Float) { val v = SkyBody.move(q.m, floatArrayOf(x, y, 1f)); for (k in 0..2) balls[i * 4 + k] = v[k] + q.o[k]; balls[i * 4 + 3] = r }
        for (q in l) if (q.mesh == "robot1") { ball(0, q, -10.6f, -10.2f, 9f); ball(1, q, 9.8f, -10.2f, 7.8f) } else if (q.mesh == "robot0") ball(2, q, 0f, 13f, 16.5f)
        GLES20.glUniform4fv(p["ball"], 3, balls, 0); GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, chip[0]); GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, chip[1]); GLES20.glEnableVertexAttribArray(0); GLES20.glEnableVertexAttribArray(2); GLES20.glDisableVertexAttribArray(1); GLES20.glDisableVertexAttribArray(3)
        var set = -1
        for (q in l) { val id = q.mesh.substring(5).toInt(); val b = g.parts[id] ?: continue; if (id != set) { set = id; GLES20.glVertexAttribPointer(0, 3, GLES20.GL_SHORT, false, 10, b.at); GLES20.glVertexAttribPointer(2, 2, GLES20.GL_UNSIGNED_SHORT, true, 10, b.at + 6) }
            val m = q.m; GLES20.glUniformMatrix3fv(p["m"], 1, false, floatArrayOf(m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]), 0); GLES20.glUniform3f(p["o"], q.o[0], q.o[1], q.o[2]); GLES20.glUniform2f(p["at"], q.x / w * 2f - 1f, 1f - q.y / h * 2f); GLES20.glUniform2f(p["z"], q.z * 2f / w, q.z * 2f / h)
            val head = id == 1 || id == 7 || id == 8; GLES20.glUniform3f(p["use"], if (head) 0f else 1f, if (head) 0f else 1f, if (head || id == 0) 0f else 1f); GLES20.glUniform1f(p["glow"], if (id == 8) (if (q.lamp) 1.2f else .12f) else q.gloss); GLES20.glDrawElements(GLES20.GL_TRIANGLES, b.faces, GLES20.GL_UNSIGNED_SHORT, b.list) }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0); GLES20.glDisableVertexAttribArray(2); GLES20.glDisable(GLES20.GL_DEPTH_TEST)
    }
    companion object { @Volatile var app: Context? = null; private val NAMES = arrayOf("tc", "tn", "tm", "tp"); private const val PHOTO = "photo"
        /** The station as a photograph, leaning by [lean] (radians). */
        fun photo(x: Float, y: Float, z: Float, lean: Float, shade: Float) = Piece(PHOTO, floatArrayOf(kotlin.math.cos(lean), sin(lean), 0f, 0f, 0f, 0f, 0f, 0f, 0f), x, y, z, ZERO, shade)
        /** A photograph, or the body in three dimensions (Desktop settings, Space station). */
        fun real() = app != null && LauncherPrefs.lxStr("sky.ship", "photo") != "model"
        val ZERO = floatArrayOf(0f, 0f, 0f); private val SIZES = intArrayOf(3, 3, 2, 4)
        /** The station and its wings turned by [track] about the truss. */
        fun station(m: FloatArray, x: Float, y: Float, z: Float, track: Float, shade: Float, lamp: Boolean, gloss: Float, tint: Color = Color.White): List<Piece> { val own = SkyBody.times(m, SkyBody.turn(0f, track, 0f))
            return listOf(Piece("station", m, x, y, z, ZERO, shade, lamp, tint, gloss), Piece("wings", own, x, y, z, SkyBody.move(m, floatArrayOf(0f, 0f, SkyBody.TRUSS)), shade, lamp, tint, gloss, over = false)) } }
}

/** How the phone is held, against how it is held most of the time: what is near in the sky moves a little more than what is far. */
internal object SkyTilt : android.hardware.SensorEventListener {
    @Volatile var x = 0f; private set
    @Volatile var y = 0f; private set
    private var users = 0; private var mx = 0f; private var my = 0f; private var first = true
    @Synchronized fun on(c: Context) { if (users++ > 0) return; first = true; runCatching { val m = c.getSystemService(Context.SENSOR_SERVICE) as android.hardware.SensorManager; (m.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY) ?: m.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER))?.let { m.registerListener(this, it, 66_000) } } }
    @Synchronized fun off(c: Context) { if (--users > 0) return; users = 0; runCatching { (c.getSystemService(Context.SENSOR_SERVICE) as android.hardware.SensorManager).unregisterListener(this) } }
    override fun onSensorChanged(e: android.hardware.SensorEvent) { val a = e.values[0] / 9.81f; val b = e.values[1] / 9.81f; if (first) { mx = a; my = b; first = false }
        mx += (a - mx) * .01f; my += (b - my) * .01f; x += ((mx - a).coerceIn(-1f, 1f) - x) * .15f; y += ((b - my).coerceIn(-1f, 1f) - y) * .15f }
    override fun onAccuracyChanged(s: android.hardware.Sensor?, a: Int) {}
}

/** The thread and the surface of a stage. [target]: a SurfaceTexture or a SurfaceHolder. */
internal class GlLoop(private val target: Any, private val stage: GlStage, w0: Int, h0: Int, private val broken: () -> Unit = {}) : Choreographer.FrameCallback {
    private val thread = HandlerThread("desk-gl").also { it.start() }; private val hand = Handler(thread.looper)
    private var dpy: EGLDisplay = EGL14.EGL_NO_DISPLAY; private var ctx: EGLContext = EGL14.EGL_NO_CONTEXT; private var srf: EGLSurface = EGL14.EGL_NO_SURFACE
    private var up = false; private var on = false; private var dead = false; private var t = (System.currentTimeMillis() % 3_600_000L) / 1000f; private var last = 0L; private var slow = 0; private var due = 0L; private var first = true
    init { hand.post { if (!open()) { close(); broken(); return@post }
        size(w0, h0); runCatching { stage.begin() }.onFailure { android.util.Log.e("PulseGl", "stage", it); close(); broken(); return@post }; up = true; if (on) { on = false; wake(true) } } }
    private fun open(): Boolean = runCatching {
        dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); val v = IntArray(2); check(EGL14.eglInitialize(dpy, v, 0, v, 1))
        fun pick(samples: Int): EGLConfig? { val c = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
            EGL14.eglChooseConfig(dpy, intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_DEPTH_SIZE, 16, EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT, EGL14.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL14.EGL_SAMPLES, samples, EGL14.EGL_NONE), 0, c, 0, 1, n, 0); return c[0].takeIf { n[0] > 0 } }
        val cfg = pick(4) ?: pick(2) ?: pick(0) ?: error("no config")
        ctx = EGL14.eglCreateContext(dpy, cfg, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        srf = EGL14.eglCreateWindowSurface(dpy, cfg, target, intArrayOf(EGL14.EGL_NONE), 0); check(EGL14.eglMakeCurrent(dpy, srf, srf, ctx))
    }.onFailure { android.util.Log.e("PulseGl", "surface", it) }.isSuccess
    private fun size(w: Int, h: Int) { stage.w = w.coerceAtLeast(1); stage.h = h.coerceAtLeast(1); first = true }
    fun resize(w: Int, h: Int) { hand.post { if (up) { size(w, h); stage.sized() } else size(w, h) } }
    /** Draws while something can be seen; the thread sleeps else. */
    fun wake(v: Boolean) { hand.post { if (dead || on == v) return@post; on = v; if (up) { val c = Choreographer.getInstance(); c.removeFrameCallback(this); if (v) { last = 0L; c.postFrameCallback(this) } } } }
    override fun doFrame(now: Long) {
        if (dead || !on || !up) return
        Choreographer.getInstance().postFrameCallback(this)
        // even steps: a picture is due every so many of the screen's own
        val gap = stage.gap() * 1_000_000L; if (now < due - 3_000_000L) return; due = if (now - due > gap * 2) now + gap else due + gap
        if (!first && !stage.moved()) { last = now; return }
        val dt = if (last == 0L) .016f else ((now - last) / 1e9f).coerceIn(0f, .12f); last = now; t = (t + dt) % 7200f; first = false
        val a = System.nanoTime()
        runCatching { GLES20.glViewport(0, 0, stage.w, stage.h); stage.draw(t, dt) }.onFailure { android.util.Log.e("PulseGl", "draw", it); dead = true; broken(); return }
        if (!EGL14.eglSwapBuffers(dpy, srf)) { on = false; return }
        // too slow for a while: coarser
        if (System.nanoTime() - a > maxOf(gap, 15_000_000L) * 1.25f) { if (++slow > 40) { slow = 0; stage.late() } } else if (slow > 0) slow--
    }
    private fun close() { dead = true; runCatching { if (dpy != EGL14.EGL_NO_DISPLAY) { EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); if (srf != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(dpy, srf); if (ctx != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(dpy, ctx) } }; dpy = EGL14.EGL_NO_DISPLAY }
    /** Ends it; with [wait] the surface is free when this returns. */
    fun end(wait: Boolean) { hand.post { Choreographer.getInstance().removeFrameCallback(this); if (dpy != EGL14.EGL_NO_DISPLAY) close(); (target as? SurfaceTexture)?.let { runCatching { it.release() } } }; thread.quitSafely(); if (wait) runCatching { thread.join(800) } }
}

/** A stage in the desktop. It rests while it is not seen or [rest] says so. */
@Composable
internal fun GlView(stage: GlStage, modifier: Modifier, opaque: Boolean, rest: Boolean = false, broken: () -> Unit = {}) {
    val hold = remember(stage) { arrayOfNulls<GlLoop>(1) }; val want = remember(stage) { booleanArrayOf(false) }
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedVisible(stage, rest) { want[0] = !rest; hold[0]?.wake(!rest); val lean = !rest && stage.leans && GlBodies.real() && !SatSys.saving(app); if (lean) SkyTilt.on(app); try { kotlinx.coroutines.awaitCancellation() } finally { if (lean) SkyTilt.off(app); want[0] = false; hold[0]?.wake(false) } }
    androidx.compose.runtime.key(stage) { AndroidView({ c -> TextureView(c).apply { isOpaque = opaque; isClickable = false; isFocusable = false
        val main = Handler(android.os.Looper.getMainLooper())
        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            private fun sz(s: SurfaceTexture, w: Int, h: Int): Pair<Int, Int> { val k = stage.scale; val a = (w * k).toInt().coerceAtLeast(2); val b = (h * k).toInt().coerceAtLeast(2); s.setDefaultBufferSize(a, b); return a to b }
            override fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int) { val (a, b) = sz(s, w, h); hold[0] = GlLoop(s, stage, a, b) { main.post(broken) }.also { it.wake(want[0]) } }
            override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) { val (a, b) = sz(s, w, h); hold[0]?.resize(a, b) }
            override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean { hold[0]?.end(false) ?: return true; hold[0] = null; return false }
            override fun onSurfaceTextureUpdated(s: SurfaceTexture) {}
        } } }, modifier) }
}

/** Bodies the desktop itself moves about (the satellites, the penguin, the ring): it leaves a list, this draws it. */
internal class BodyStage(private val fine: Boolean, private val k: Float = 1f, private val pace: Long = 16) : GlStage() {
    @Volatile var list: List<GlBodies.Piece> = emptyList(); private var shown: List<GlBodies.Piece>? = null
    @Volatile var sun = norm(-.45f, -.62f, .66f)
    override val scale get() = k
    private var bodies = GlBodies(fine)
    override fun make() { bodies = GlBodies(fine); shown = null; GLES20.glClearColor(0f, 0f, 0f, 0f) }
    override fun moved() = list !== shown
    override fun gap() = pace
    override fun draw(t: Float, dt: Float) { val l = list; shown = l; GLES20.glClearColor(0f, 0f, 0f, 0f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT); bodies.draw(if (k == 1f) l else l.map { GlBodies.Piece(it.mesh, it.m, it.x * k, it.y * k, it.z * k, it.o, it.shade, it.lamp, it.tint, it.gloss, it.over, it.led) }, w, h, sun) }
    companion object { fun norm(x: Float, y: Float, z: Float): FloatArray { val l = sqrt(x * x + y * y + z * z); return floatArrayOf(x / l, y / l, z / l) } }
}

/** What the weather is, for its drawing. */
internal class Wx(val day: Float, val low: Float, val cover: Float, val moon: Float, val rain: Float, val snow: Float, val fog: Float, val wind: Float, val sunX: Float, val sunY: Float, val storm: Float, val leaves: Float, val rainbow: Float)

/** The sky of the desktop: space when [space], the weather over it (or alone, on nothing) when there is some. */
internal class SkyStage(private val ctx: Context, private val space: Boolean, private val level: Int, private val glow: Color) : GlStage() {
    @Volatile var wx: Wx? = null
    /** The station and the satellites belong to this picture unless the desktop's own fly. */
    @Volatile var station = true
    @Volatile var crew = true
    @Volatile var tint: Color? = null
    override val scale get() = if (level == 0) .6f else if (level == 1) .85f else 1f
    private var part = if (level == 0) .34f else if (level == 1) .5f else .7f
    private var bodies = GlBodies(level > 0); private var still = 0; private var day = 0; private var aux = 0; private var noise = 0; private var small = 0; private var frame = 0; private var fw = 0; private var fh = 0
    private lateinit var stillP: GlProg; private lateinit var earthP: GlProg; private lateinit var wxP: GlProg; private lateinit var copyP: GlProg
    private var set = Dials(); private var read = -9f; private var wind = 0f; private var orbit = 0f; private var spin = 0f; private var pace = 16L
    private val sun = BodyStage.norm(.55f, -.42f, .62f)

    /** The control centre's settings. */
    class Dials(val size: Float = 1f, val speed: Float = 1f, val spin: Boolean = true, val panels: Boolean = true, val angle: Float = 0f, val zoom: Float = 1f, val far: Float = 1f, val earth: String = "corner", val gloss: Float = 1f, val count: Int = 5) {
        companion object {
            fun f(k: String, d: Float) = LauncherPrefs.lxStr(k, "").toFloatOrNull() ?: d
            fun read() = Dials(f("sp.size", 1f), f("sp.speed", 1f), LauncherPrefs.lxOn("sp.spin", true), LauncherPrefs.lxOn("sp.panels", true), f("sp.angle", 0f), f("sp.zoom", 1f), f("sp.far", 1f), LauncherPrefs.lxStr("sp.earth", "corner"), if (LauncherPrefs.lxOn("sp.gloss", true)) 1f else 0f, f("sp.count", 5f).toInt())
        }
    }

    override fun make() {
        GlBodies.app = ctx.applicationContext; bodies = GlBodies(level > 0); frame = 0; small = 0; fw = 0; still = 0; read = -9f; noise = texture(noise())
        copyP = GlProg(SkyShaders.QUAD_V, SkyShaders.COPY_F); wxP = GlProg(SkyShaders.QUAD_V, SkyShaders.WEATHER_F)
        if (space) { stillP = GlProg(SkyShaders.QUAD_V, SkyShaders.STILL_F); earthP = GlProg(SkyShaders.QUAD_V, SkyShaders.EARTH_F)
            fun pic(n: String): Int { val b = ctx.assets.open("space/$n.webp").use { BitmapFactory.decodeStream(it) }; return texture(b).also { b.recycle() } }; day = pic("earth_day"); aux = pic("earth_aux") }
    }
    override fun sized() {
        if (!space) return
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val px = (minOf(w, h) / 420f).coerceAtLeast(1f)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(b.asImageBitmap()), androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat())) { with(SpaceArt) { sky(SpaceArt.Sky(w.toFloat(), h.toFloat(), level), glow, px) } }
        if (still != 0) GLES20.glDeleteTextures(1, intArrayOf(still), 0); still = texture(b); b.recycle()
    }
    override fun gap(): Long = pace
    override val leans get() = space && station
    override fun late() { part = (part * .75f).coerceAtLeast(.2f); fw = 0 }

    private fun earth(): Triple<Float, Float, Float> { val land = w > h; val s = minOf(w, h).toFloat()
        val (x, y, r) = when (set.earth) { "whole" -> Triple(w * .5f, h * (if (land) .5f else .46f), s * .34f); "near" -> Triple(w * .5f, h * 1.02f + s * .55f, s * .95f); "off" -> Triple(w * .5f, h * .42f, 0f); else -> if (land) Triple(w * .77f, h * .86f, h * .62f) else Triple(w * .68f, h * .76f, w * .58f) }
        return Triple(x, y, r * set.zoom) }

    override fun draw(t: Float, dt: Float) {
        if (kotlin.math.abs(t - read) > .6f) { read = t; set = Dials.read(); pace = SpaceKit.gap(ctx, level) }
        val x = wx
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        if (space) {
            GLES20.glClearColor(.008f, .016f, .04f, 1f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT); GLES20.glDisable(GLES20.GL_BLEND)
            stillP.use(); bind(0, still); bind(1, noise); GLES20.glUniform1i(stillP["tex"], 0); GLES20.glUniform1i(stillP["noise"], 1); GLES20.glUniform1f(stillP["t"], t); full(stillP)
            val run = if (set.spin) dt * set.speed else 0f; orbit += run; spin += run
            val (cx0, cy0, r) = earth(); val cx = cx0 + SkyTilt.x * w * .012f; val cy = cy0 + SkyTilt.y * h * .006f; val ro = if (r > 0f) (if (set.earth == "near") minOf(w, h) * .62f else r / set.zoom) else minOf(w, h) * .4f; val mid = if (set.earth == "near") androidx.compose.ui.geometry.Offset(w * .5f, h * .42f) else androidx.compose.ui.geometry.Offset(cx, cy)
            val cam = set.angle * PI.toFloat() / 180f
            fun things(front: Boolean): List<GlBodies.Piece> = buildList {
                if (station) { val (o, near) = SpaceArt.orbit(orbit, mid, ro); if ((near >= .5f) == front) { val z = minOf(w, h) / 560f * (.42f + near * .75f) * set.size * set.zoom / set.far; val dark = if (r > 0f && near < .35f) ((o.x - cx) + (o.y - cy)) / r else 0f
                    if (GlBodies.real()) add(GlBodies.photo(o.x + SkyTilt.x * w * .03f, o.y + SkyTilt.y * h * .015f + sin(t * .25f) * h * .006f, z * .95f, sin(t * .23f) * .045f + set.angle * .003f, if (dark > .4f) .4f else 1f)) else {
                    val m = SkyBody.turn(.42f + sin(t * .03f) * .52f, .98f + sin(t * .041f) * .14f + cam, -.28f + sin(t * .022f) * .10f); addAll(GlBodies.station(m, o.x, o.y, z, if (set.panels) sin(t * .02f) * .9f else 0f, if (dark > .4f) .4f else 1f, (t * 1.2f).toInt() % 2 == 0, set.gloss)) } } }
                if (crew) for (i in 0 until set.count.coerceIn(0, 5)) { val (o, near) = SpaceArt.orbit(orbit, mid, ro, 46f + i * 13f, 1.18f + i * .13f, -.9f + i * .5f, i * 1.7f); if ((near >= .5f) != front) continue
                    val z = minOf(w, h) / 900f * (.34f + near * .5f) * set.size * set.zoom / set.far; add(GlBodies.Piece("sat$i", SkyBody.turn(.5f + sin(t * .07f + i) * .8f, .35f + sin(t * .05f + i * 2) * .3f + cam, .15f * sin(t * .09f + i)), o.x, o.y, z, lamp = (t * 1.5f + i * .4f).toInt() % 3 == 0, tint = tint ?: SkyFleet.COLOURS[i], gloss = set.gloss)) }
            }
            bodies.draw(things(false), w, h, sun)
            if (r > 0f) { GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA); earthP.use(); bind(0, day); bind(1, aux); GLES20.glUniform1i(earthP["day"], 0); GLES20.glUniform1i(earthP["aux"], 1)
                GLES20.glUniform2f(earthP["rot"], ((.12f - spin / 600f) % 1f + 1f) % 1f, ((.15f - spin / 520f) % 1f + 1f) % 1f); GLES20.glUniform3f(earthP["sun"], sun[0], sun[1], sun[2]); GLES20.glUniform1f(earthP["px"], r); full(earthP, cx / w * 2f - 1f, 1f - cy / h * 2f, r * 2.32f / w, r * 2.32f / h) }
            bodies.draw(things(true), w, h, sun)
        } else { GLES20.glClearColor(0f, 0f, 0f, 0f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT) }
        if (x != null) weather(x, t, dt)
    }

    /** The weather is soft, so it is drawn small and laid over large. */
    private fun weather(x: Wx, t: Float, dt: Float) {
        if (frame == 0 || fw == 0) {
            fw = (w * part).toInt().coerceAtLeast(8); fh = (h * part).toInt().coerceAtLeast(8); val a = IntArray(1); if (small != 0) GLES20.glDeleteTextures(1, intArrayOf(small), 0)
            GLES20.glGenTextures(1, a, 0); small = a[0]; bind(0, small); GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, fw, fh, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
            for ((k, v) in listOf(GLES20.GL_TEXTURE_MIN_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_MAG_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_WRAP_S to GLES20.GL_CLAMP_TO_EDGE, GLES20.GL_TEXTURE_WRAP_T to GLES20.GL_CLAMP_TO_EDGE)) GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, k, v)
            if (frame == 0) { GLES20.glGenFramebuffers(1, a, 0); frame = a[0] }; GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, frame); GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, small, 0); GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0) }
        wind += dt
        // a flash every seven seconds or so, a short one and a longer after it
        var flash = 0f; val k = floor(t / 7f); if (x.storm > .5f) { val r = kotlin.random.Random(k.toInt()).nextFloat(); val q = t - k * 7f - r * 4f; flash = if (q in 0f..(.09f)) .9f else if (q in .15f..(.55f)) (.55f - q) * 2.4f else 0f }
        val hit = .15f + .7f * kotlin.random.Random(k.toInt() * 7 + 3).nextFloat()
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, frame); GLES20.glViewport(0, 0, fw, fh); GLES20.glDisable(GLES20.GL_BLEND); wxP.use(); bind(0, noise); GLES20.glUniform1i(wxP["noise"], 0); GLES20.glUniform2f(wxP["res"], fw.toFloat(), fh.toFloat()); GLES20.glUniform1f(wxP["t"], wind)
        GLES20.glUniform4f(wxP["d"], x.day, x.low, x.cover, x.moon); GLES20.glUniform4f(wxP["w"], x.rain, x.snow, x.fog, x.wind); GLES20.glUniform4f(wxP["s"], x.sunX, x.sunY, flash, hit); GLES20.glUniform4f(wxP["e"], x.storm, x.leaves, x.rainbow, if (level == 0) 0f else 1f); full(wxP)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0); GLES20.glViewport(0, 0, w, h); GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA); copyP.use(); bind(0, small); GLES20.glUniform1i(copyP["tex"], 0); full(copyP)
    }
}

/** The station's and the satellites' own controls: how big, how fast, turning or not, their wings, the camera, the Earth behind them. */
@Composable
internal fun SpaceControls(ink: Color, dim: Color, accent: Color) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    @Composable fun Slide(icon: String, name: String, key: String, def: Float, range: ClosedFloatingPointRange<Float>, text: (Float) -> String) {
        val now = SkyStage.Dials.f(key, def); val f = ((now - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            com.umutk.pulse.PIcon(icon, dim, 15.dp); androidx.compose.material3.Text(name, color = ink, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp).width(84.dp))
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).height(30.dp).pointerInput(key) {
                fun put(x: Float) { val v = range.start + (range.endInclusive - range.start) * (x / size.width).coerceIn(0f, 1f); LauncherPrefs.setLx(ctx, key, "%.2f".format(java.util.Locale.US, v)) }
                awaitEachGesture { val d = awaitFirstDown(); d.consume(); put(d.position.x); while (true) { val c = awaitPointerEvent().changes.firstOrNull() ?: break; if (!c.pressed) break; c.consume(); put(c.position.x) } }
            }, contentAlignment = androidx.compose.ui.Alignment.CenterStart) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { val y = size.height / 2; val r = 7 * density; val x = r + (size.width - 2 * r) * f; val wd = 3.5f * density
                    drawLine(dim.copy(alpha = .4f), androidx.compose.ui.geometry.Offset(r, y), androidx.compose.ui.geometry.Offset(size.width - r, y), wd, androidx.compose.ui.graphics.StrokeCap.Round); drawLine(accent, androidx.compose.ui.geometry.Offset(r, y), androidx.compose.ui.geometry.Offset(x, y), wd, androidx.compose.ui.graphics.StrokeCap.Round); drawCircle(Color.White, r, androidx.compose.ui.geometry.Offset(x, y)); drawCircle(accent, r * .55f, androidx.compose.ui.geometry.Offset(x, y)) }
            }
            androidx.compose.material3.Text(text(now), color = dim, fontSize = 11.sp, maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.width(42.dp))
        }
    }
    @Composable fun Knob(icon: String, name: String, key: String) { val on = LauncherPrefs.lxOn(key, true)
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().clickable { LauncherPrefs.setLx(ctx, key, !on) }.padding(vertical = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { com.umutk.pulse.PIcon(icon, dim, 15.dp); androidx.compose.material3.Text(name, color = ink, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp).weight(1f))
            Box(Modifier.size(36.dp, 19.dp).clip(CircleShape).background(if (on) accent else Color(0xFF46546A)), contentAlignment = if (on) androidx.compose.ui.Alignment.CenterEnd else androidx.compose.ui.Alignment.CenterStart) { Box(Modifier.padding(3.dp).size(13.dp).clip(CircleShape).background(Color.White)) } } }
    val times = { v: Float -> "%.1f×".format(v) }
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth()) {
        Slide("cube", tr("Size", "Boyut"), "sp.size", 1f, .4f..2.5f, times); Slide("gauge", tr("Speed", "Hız"), "sp.speed", 1f, 0f..4f, times); Slide("rotate", tr("Angle", "Açı"), "sp.angle", 0f, -80f..80f) { "${it.toInt()}°" }
        Slide("zoomin", tr("Zoom", "Yakınlaştır"), "sp.zoom", 1f, .5f..2f, times); Slide("expand", tr("Distance", "Uzaklık"), "sp.far", 1f, .5f..3f, times); if (SpaceKit.wall()) Slide("satellite", tr("Satellites", "Uydular"), "sp.count", 5f, 0f..5f) { "${it.toInt()}" }
        Knob("refresh", tr("Rotation", "Dönüş"), "sp.spin"); Knob("sunny", tr("Moving panels", "Paneller hareketli"), "sp.panels"); Knob("sparkle", tr("Reflections", "Yansımalar"), "sp.gloss")
        val cur = LauncherPrefs.lxStr("sp.earth", "corner")
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).horizontalScroll(rememberScrollState())) { listOf("corner" to tr("Corner", "Köşede"), "whole" to tr("Whole Earth", "Tüm Dünya"), "near" to tr("Horizon", "Ufuk"), "off" to tr("No Earth", "Dünyasız")).forEach { (k, n) ->
            Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(6.dp)).background(if (cur == k) accent else dim.copy(alpha = .22f)).clickable { LauncherPrefs.setLx(ctx, "sp.earth", k) }.padding(horizontal = 11.dp, vertical = 7.dp)) { androidx.compose.material3.Text(n, color = ink, fontSize = 12.sp, maxLines = 1) } } }
    }
}
