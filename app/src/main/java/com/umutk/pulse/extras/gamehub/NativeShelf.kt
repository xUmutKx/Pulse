package com.umutk.pulse.extras.gamehub

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.tr
import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue

/** The shelf drawn by the Rust renderer (native/shelf3d, wgpu: Vulkan, or OpenGL ES where there is no Vulkan). [AVAILABLE] is false when libpulse_shelf.so is not in the APK. */
internal object NativeShelf {
    val AVAILABLE: Boolean = try { System.loadLibrary("pulse_shelf"); true } catch (t: Throwable) { false }
    @JvmStatic external fun create(surface: Surface, w: Int, h: Int): Long
    /** 0 the best graphics interface, 1 OpenGL ES, 2 Vulkan; read by the next [create]. */ @JvmStatic external fun prefer(i: Int)
    @JvmStatic external fun destroy(h: Long)
    @JvmStatic external fun resize(h: Long, w: Int, hh: Int)
    @JvmStatic external fun addGame(h: Long, front: ByteArray, fw: Int, fh: Int, back: ByteArray?, bw: Int, bh: Int, r: Float, g: Float, b: Float)
    @JvmStatic external fun commit(h: Long)
    @JvmStatic external fun drag(h: Long, di: Float)
    @JvmStatic external fun release(h: Long, v: Float)
    @JvmStatic external fun select(h: Long, i: Int)
    @JvmStatic external fun flip(h: Long, back: Boolean)
    @JvmStatic external fun selected(h: Long): Int
    @JvmStatic external fun flipped(h: Long): Boolean
    @JvmStatic external fun frame(h: Long, dt: Float): Boolean
    @JvmStatic external fun setCount(h: Long, n: Int)
    @JvmStatic external fun setBox(h: Long, i: Int, front: ByteArray, fw: Int, fh: Int, back: ByteArray?, bw: Int, bh: Int, r: Float, g: Float, b: Float)
    @JvmStatic external fun clearBox(h: Long, i: Int)
    @JvmStatic external fun startLaunch(h: Long)
    @JvmStatic external fun cancelLaunch(h: Long)
    @JvmStatic external fun launchDone(h: Long): Boolean
    @JvmStatic external fun restartIntro(h: Long)
    @JvmStatic external fun rotate(h: Long, d: Float)
    @JvmStatic external fun openCase(h: Long)
    @JvmStatic external fun closeCase(h: Long)
    @JvmStatic external fun setRoom(h: Long, back: Int, shelf: Int, light: Int, stand: Int, lite: Boolean, r: Float, g: Float, b: Float)
}

// the size of a box's printed pictures: finer ones on phones with memory to spare
private var ART_W = 256
private var ART_H = 384

/** How the 3D shelf looks: the backdrop, the shelf, its lights, how the boxes stand, and the light mode for phones with little memory. Kali starts with its own black and blue room. */
internal object ShelfRoom {
    val rev = mutableIntStateOf(0)
    private fun kali() = com.umutk.pulse.extras.launcher.LauncherPrefs.look == "kali"
    fun small(c: Context): Boolean = runCatching { val am = c.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager; val m = android.app.ActivityManager.MemoryInfo(); am.getMemoryInfo(m); am.isLowRamDevice || m.totalMem < 3_300_000_000L }.getOrDefault(false)
    private fun strong(c: Context): Boolean = !com.umutk.pulse.BuildConfig.ABI32 && runCatching { val m = android.app.ActivityManager.MemoryInfo(); (c.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).getMemoryInfo(m); m.totalMem > 5_400_000_000L }.getOrDefault(false)
    /** The graphics asked for: 0 by the phone itself, 1 low, 2 medium, 3 high (the old light switch counts as low). */
    fun picked(c: Context) = prefs(c).getInt("room.gfx", if (prefs(c).getBoolean("room.lite", false)) 1 else 0).coerceIn(0, 3)
    fun level(c: Context): Int = picked(c).let { if (it > 0) it else if (small(c)) 1 else if (strong(c)) 3 else 2 }
    fun stepLevel(c: Context, d: Int) { prefs(c).edit().putInt("room.gfx", (picked(c) + d + 4) % 4).apply(); rev.intValue++ }
    fun levelName(c: Context): String { fun n(i: Int): String { return when (i) { 1 -> tr("Low", "Düşük"); 2 -> tr("Medium", "Orta"); else -> tr("High", "Yüksek") } }
        return if (picked(c) == 0) tr("Auto", "Otomatik") + " · " + n(level(c)) else n(picked(c)) }
    fun lite(c: Context) = level(c) == 1
    fun of(c: Context, k: String): Int = prefs(c).getInt("room.$k", if (kali()) when (k) { "back" -> 1; "shelf" -> 3; "light" -> 1; else -> 0 } else when (k) { "shelf" -> 2; "light" -> 1; else -> 0 }).coerceIn(0, names(k).size - 1)
    fun step(c: Context, k: String, d: Int) { val n = names(k).size; prefs(c).edit().putInt("room.$k", (of(c, k) + d + n) % n).apply(); rev.intValue++ }
    fun names(k: String): List<String> = when (k) {
        "back" -> listOf(tr("Waves", "Dalgalar"), tr("Hacker room", "Hacker odası"), tr("Gallery", "Galeri"), tr("Space", "Uzay"), tr("Black", "Siyah"))
        "shelf" -> listOf(tr("None", "Yok"), tr("Wood", "Ahşap"), tr("Glass", "Cam"), tr("Metal", "Metal"), tr("Stone", "Taş"))
        "light" -> listOf(tr("Even", "Düz"), tr("Cinema", "Sinema"), tr("Neon", "Neon"), tr("Warm", "Sıcak"))
        else -> listOf(tr("Fan", "Yelpaze"), tr("Spines", "Sırtlar"), tr("Ring", "Halka"), tr("Facing", "Yan yana"))
    }
    /** Game Hub opened by itself has not read the launcher's look yet. */
    fun ready(c: Context) { if (com.umutk.pulse.extras.launcher.LauncherPrefs.look == "material") runCatching { com.umutk.pulse.extras.launcher.LauncherPrefs.load(c) } }
    fun send(c: Context, h: Long) {
        val lk = com.umutk.pulse.extras.launcher.LauncherPrefs.look
        val a = if (lk in com.umutk.pulse.extras.launcher.LINUX_LOOKS) com.umutk.pulse.extras.launcher.distro(lk).accent else Color(0xFF2E7DF0)
        fun lin(v: Float) = Math.pow(v.toDouble(), 2.2).toFloat()
        // an older renderer without the call simply keeps its own look
        try { NativeShelf.setRoom(h, of(c, "back"), of(c, "shelf"), of(c, "light"), of(c, "stand"), lite(c), lin(a.red), lin(a.green), lin(a.blue)) } catch (_: UnsatisfiedLinkError) {}
    }
}

private fun decode(f: File): Bitmap? = if (f.isFile) runCatching {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, o)
    var s = 1
    while (o.outWidth / s > ART_W * 2 && o.outHeight / s > ART_H * 2) s *= 2
    BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
}.getOrNull() else null

/** The picture cut to the box's 2:3 shape (the middle of it), ART_W x ART_H. */
private fun cover(src: Bitmap): Bitmap {
    val out = Bitmap.createBitmap(ART_W, ART_H, Bitmap.Config.ARGB_8888)
    val k = maxOf(ART_W / src.width.toFloat(), ART_H / src.height.toFloat())
    val w = src.width * k; val h = src.height * k
    Canvas(out).drawBitmap(src, null, android.graphics.RectF((ART_W - w) / 2, (ART_H - h) / 2, (ART_W + w) / 2, (ART_H + h) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
    return out
}

private fun rgba(b: Bitmap): ByteArray {
    val buf = java.nio.ByteBuffer.allocate(b.byteCount); b.copyPixelsToBuffer(buf); return buf.array()
}

private fun average(b: Bitmap): FloatArray {
    val s = Bitmap.createScaledBitmap(b, 1, 1, true); val p = s.getPixel(0, 0)
    return floatArrayOf(AColor.red(p) / 255f, AColor.green(p) / 255f, AColor.blue(p) / 255f)
}

/** The front of a game's box: its cover, or its icon on a dark gradient with its name when it has none. */
private fun frontOf(c: Context, g: GameRow): Bitmap {
    // the box in the chosen case (the console's top band with its logo and the title) first; the built-in and web games' boxes are drawn here when asked, never stored
    val st = CaseCover.styleOf(c, g.pkg)
    if (CaseCover.isLive(g.pkg)) {
        if (st != "plain") CaseCover.liveBox(c, g.pkg, st)?.let { b -> BitmapFactory.decodeByteArray(b, 0, b.size)?.let { return cover(it) } }
        val own = if (MegaGames.isMega(g.pkg)) MegaGames.cover(c, g.pkg.removePrefix(MegaGames.PREFIX)) else decode(HtmlGames.coverFile(c, HtmlGames.idOf(g.pkg)))
        own?.let { return CaseCover.standing(it, ART_W, ART_H) ?: cover(it) }
    }
    val file = listOf(caseFile(c, g.pkg), coverFile(c, g.pkg), steamCoverFile(c, g.pkg), playCoverFile(c, g.pkg)).firstOrNull { it.isFile }
    file?.let { decode(it) }?.let { return cover(it) }
    val out = Bitmap.createBitmap(ART_W, ART_H, Bitmap.Config.ARGB_8888)
    val cv = Canvas(out); val hue = (g.pkg.hashCode() and 0x7fffffff) % 360
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(0f, 0f, 0f, ART_H.toFloat(), AColor.HSVToColor(floatArrayOf(hue.toFloat(), .55f, .55f)), AColor.HSVToColor(floatArrayOf(((hue + 40) % 360).toFloat(), .6f, .22f)), Shader.TileMode.CLAMP)
    cv.drawRect(0f, 0f, ART_W.toFloat(), ART_H.toFloat(), p); p.shader = null
    runCatching {
        val icon = c.packageManager.getApplicationIcon(g.pkg)
        val s = ART_W * .5f; icon.setBounds(((ART_W - s) / 2).toInt(), (ART_H * .28f).toInt(), ((ART_W + s) / 2).toInt(), (ART_H * .28f + s).toInt()); icon.draw(cv)
    }
    p.color = AColor.WHITE; p.textSize = 34f * ART_W / 256f; p.textAlign = Paint.Align.CENTER; p.isFakeBoldText = true
    cv.drawText(g.name.take(18), ART_W / 2f, ART_H * .84f, p)
    return out
}

/** The back: the game's first screenshot at the top and its name, on the front's own colour. */
private fun backOf(c: Context, g: GameRow, side: FloatArray): Bitmap {
    // the spine goes along at the right end of the picture; the renderer finds it by the width
    val sp = ART_W / 7; val u = ART_W / 256f
    val out = Bitmap.createBitmap(ART_W + sp, ART_H, Bitmap.Config.ARGB_8888)
    val cv = Canvas(out); val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(0f, 0f, 0f, ART_H.toFloat(), AColor.rgb((side[0] * 140).toInt(), (side[1] * 140).toInt(), (side[2] * 140).toInt()), AColor.rgb((side[0] * 56).toInt(), (side[1] * 56).toInt(), (side[2] * 56).toInt()), Shader.TileMode.CLAMP)
    cv.drawRect(0f, 0f, ART_W.toFloat(), ART_H.toFloat(), p); p.shader = null
    p.color = AColor.WHITE; p.textSize = 26f * u; p.isFakeBoldText = true
    cv.drawText(android.text.TextUtils.ellipsize(g.name, android.text.TextPaint(p), ART_W - 40f * u, android.text.TextUtils.TruncateAt.END).toString(), 20f * u, 46f * u, p)
    decode(steamShotFile(c, g.pkg, 0))?.let { s ->
        val w = ART_W - 40f * u; val h = w * s.height / s.width
        cv.drawBitmap(s, null, android.graphics.RectF(20f * u, 66f * u, 20f * u + w, 66f * u + h), Paint(Paint.FILTER_BITMAP_FLAG))
    }
    // the spine: the game's own colour, a darker cap with its icon, and the name along it
    val hsv = FloatArray(3); AColor.colorToHSV(AColor.rgb((side[0] * 255).toInt(), (side[1] * 255).toInt(), (side[2] * 255).toInt()), hsv)
    hsv[1] = (hsv[1] * 1.25f).coerceAtMost(.85f); hsv[2] = hsv[2].coerceIn(.28f, .6f)
    val x0 = ART_W.toFloat(); val capH = sp * 1.5f
    p.isFakeBoldText = true; p.color = AColor.HSVToColor(hsv); cv.drawRect(x0, 0f, x0 + sp, ART_H.toFloat(), p)
    hsv[2] *= .45f; p.color = AColor.HSVToColor(hsv); cv.drawRect(x0, 0f, x0 + sp, capH, p)
    runCatching { val ic = c.packageManager.getApplicationIcon(g.pkg); val m = sp * .16f; ic.setBounds((x0 + m).toInt(), (capH / 2 - sp / 2f + m).toInt(), (x0 + sp - m).toInt(), (capH / 2 + sp / 2f - m).toInt()); ic.draw(cv) }
    p.color = AColor.WHITE; p.textSize = sp * .52f
    val name = android.text.TextUtils.ellipsize(g.name, android.text.TextPaint(p), ART_H - capH - sp * 1.2f, android.text.TextUtils.TruncateAt.END).toString()
    cv.save(); cv.rotate(90f, x0 + sp / 2f, capH + sp * .5f); cv.drawText(name, x0 + sp / 2f, capH + sp * .5f - (p.ascent() + p.descent()) / 2, p); cv.restore()
    return out
}

/** The surface and its render thread: every call into the Rust renderer happens on that thread. */
internal class NativeShelfView(c: Context, private val onSelected: (Int) -> Unit, private val onTapCentre: () -> Unit, private val onBroken: () -> Unit = {}) : SurfaceView(c), SurfaceHolder.Callback {
    private val jobs = ConcurrentLinkedQueue<(Long) -> Unit>()
    @Volatile private var run = false
    private var thread: Thread? = null
    private var handle = 0L
    private var sw = 1; private var sh = 1
    private val ui = Handler(Looper.getMainLooper())
    private var flung = false
    private var turning: Boolean? = null
    @Volatile private var launchCb: (() -> Unit)? = null
    private val unit get() = width * .42f

    private val detector = GestureDetector(c, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean { turning = null; return true }
        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
            // the gesture's first move decides: up/down on the middle box turns it round, sideways moves the shelf
            val t = turning ?: run {
                val x0 = (e1?.x ?: e2.x) / width
                val tx = kotlin.math.abs(e2.x - (e1?.x ?: e2.x)); val ty = kotlin.math.abs(e2.y - (e1?.y ?: e2.y))
                (ty > tx * 1.3f && x0 in .22f..(.78f)).also { turning = it }
            }
            if (t) post2 { NativeShelf.rotate(it, (dy - dx) / unit * 2.2f) } else { caseOpen = false; post2 { NativeShelf.drag(it, -dx / unit) } }
            return true
        }
        override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean { flung = true; val v = if (turning == true) 0f else vx / unit; post2 { NativeShelf.release(it, v) }; return true }
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            val x = e.x / width
            when {
                caseOpen && (x < .22f || x > .78f) -> closeCase()
                x < .22f -> post2 { NativeShelf.select(it, NativeShelf.selected(it) - 1) }
                x > .78f -> post2 { NativeShelf.select(it, NativeShelf.selected(it) + 1) }
                else -> ui.post { onTapCentre() }
            }
            return true
        }
    })

    private var level = ShelfRoom.level(c)
    private val lite get() = level == 1
    init { if (level > 2) { ART_W = 384; ART_H = 576 } else { ART_W = 256; ART_H = 384 }; holder.addCallback(this) }

    /** The look of the room again; the light mode draws fewer points, half as often. */
    fun room() { level = ShelfRoom.level(context); fit(); post2 { ShelfRoom.send(context, it) } }
    private fun fit() { if (width > 0) { if (level < 3) { val k = if (lite) 70 else 85; holder.setFixedSize(width * k / 100, height * k / 100) } else holder.setSizeFromLayout() } }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { super.onSizeChanged(w, h, ow, oh); if (level < 3) fit() }

    private fun post2(f: (Long) -> Unit) { jobs.add(f) }
    /** The middle box leaves the shelf towards you (the renderer animates it), then [done] runs (the game starts); the shelf settles back a moment later. */
    /** Whether the chosen box stands alone with its case open (first press); the next press puts the disc in. */
    var caseOpen by androidx.compose.runtime.mutableStateOf(false)
    fun openCase() { caseOpen = true; com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound.caseOpen(); post2 { NativeShelf.openCase(it) } }
    fun closeCase() { caseOpen = false; com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound.caseClose(); post2 { NativeShelf.closeCase(it) } }
    fun launchGame(done: () -> Unit) { caseOpen = false; com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound.go(); launchCb = done; post2 { NativeShelf.startLaunch(it) } }
    @Volatile var flipped = false
    fun flip() { flipped = !flipped; post2 { NativeShelf.flip(it, flipped) } }
    fun select(i: Int) { caseOpen = false; post2 { NativeShelf.select(it, i) } }

    private var games: List<GameRow> = emptyList()
    private val loaded = HashSet<Int>()
    private val loader = java.util.concurrent.Executors.newSingleThreadExecutor()

    /** The list of games: the renderer gets the count, and the pictures of the games near the middle one only (a shelf of hundreds of games held every picture at once and ran out of memory). */
    fun setGames(list: List<GameRow>) {
        synchronized(loaded) { games = list; loaded.clear() }
        post2 { h -> NativeShelf.setCount(h, 0); NativeShelf.setCount(h, list.size) }
        ensureWindow(0)
    }

    private fun ensureWindow(sel: Int) {
        val ctx = context.applicationContext
        val toLoad = ArrayList<Int>(); val toDrop = ArrayList<Int>()
        synchronized(loaded) {
            val n = games.size
            val near = if (lite) 4 else 6; for (i in (sel - near).coerceAtLeast(0)..(sel + near).coerceAtMost(n - 1)) if (loaded.add(i)) toLoad += i
            loaded.filter { it < sel - near - 3 || it > sel + near + 3 }.forEach { loaded.remove(it); toDrop += it }
        }
        toDrop.forEach { i -> post2 { h -> NativeShelf.clearBox(h, i) } }
        toLoad.forEach { i ->
            val g = games.getOrNull(i) ?: return@forEach
            loader.execute {
                runCatching {
                    val f = frontOf(ctx, g); val side = average(f); val b = backOf(ctx, g, side)
                    val fd = rgba(f); val bd = rgba(b); f.recycle(); b.recycle()
                    post2 { h -> NativeShelf.setBox(h, i, fd, ART_W, ART_H, bd, ART_W + ART_W / 7, ART_H, side[0], side[1], side[2]) }
                }
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) flung = false
        val r = detector.onTouchEvent(e)
        if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) { if (!flung) post2 { NativeShelf.release(it, 0f) } }
        return r || true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {}
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
        sw = w; sh = h
        if (thread == null) start(holder.surface) else post2 { NativeShelf.resize(it, sw, sh) }
    }
    override fun surfaceDestroyed(holder: SurfaceHolder) { stop() }

    private fun start(surface: Surface) {
        run = true
        thread = Thread {
            handle = 0L
            // the interfaces are tried one after the other until one opens
            while (run && way < ways.size) { try { NativeShelf.prefer(ways[way]) } catch (_: UnsatisfiedLinkError) { way = ways.size - 1 }; handle = NativeShelf.create(surface, sw, sh); if (handle != 0L) break; way++ }
            if (handle == 0L) { if (run) ui.post { onBroken() }; run = false; return@Thread }
            looks = 0; ui.removeCallbacks(look); ui.postDelayed(look, 3000); var misses = 0
            ShelfRoom.send(context, handle)
            ensureWindow(0)
            var last = System.nanoTime(); var lastSel = -1
            while (run) {
                while (true) { val j = jobs.poll() ?: break; j(handle) }
                if (lite) { val spent = (System.nanoTime() - last) / 1_000_000; if (spent < 32) Thread.sleep(32 - spent) }
                val now = System.nanoTime(); val dt = (now - last) / 1e9f; last = now
                if (!NativeShelf.frame(handle, dt)) { Thread.sleep(50); if (++misses == 40) ui.post { next() } } else misses = 0
                launchCb?.let { cb -> if (NativeShelf.launchDone(handle)) { launchCb = null; ui.post(cb); ui.postDelayed({ post2 { NativeShelf.cancelLaunch(it) } }, 1500) } }
                val sel = NativeShelf.selected(handle)
                if (sel != lastSel) { lastSel = sel; ensureWindow(sel); ui.post { onSelected(sel) } }
            }
            NativeShelf.destroy(handle); handle = 0L
        }.also { it.name = "native-shelf"; it.start() }
    }

    private fun stop() { run = false; ui.removeCallbacks(look); thread?.join(2000); thread = null }

    // ---- a picture that stays black: some drivers open and draw nothing. It is looked at after a few seconds, and then another interface is tried, at last the web shelf
    private val ways: IntArray = context.let { c -> val kept = prefs(c).getInt("shelf.way", -1); val all = if (com.umutk.pulse.BuildConfig.ABI32) intArrayOf(1, 2) else intArrayOf(0, 1); if (kept in all) intArrayOf(kept) + all.filter { it != kept } else all }
    @Volatile private var way = 0
    private var looks = 0
    private val look: Runnable = object : Runnable { override fun run() {
        if (!run || android.os.Build.VERSION.SDK_INT < 26 || !holder.surface.isValid || !isShown || games.isEmpty()) return
        val b = Bitmap.createBitmap(32, 48, Bitmap.Config.ARGB_8888); val again = this
        runCatching { android.view.PixelCopy.request(this@NativeShelfView, b, { r ->
            if (r == android.view.PixelCopy.SUCCESS && run) { val px = IntArray(32 * 48); b.getPixels(px, 0, 32, 0, 0, 32, 48)
                if (px.any { maxOf(AColor.red(it), AColor.green(it), AColor.blue(it)) > 10 }) prefs(context).edit().putInt("shelf.way", ways[way.coerceIn(0, ways.size - 1)]).apply()
                else if (++looks < 2) ui.postDelayed(again, 2500) else next() } }, ui) } } }
    private fun next() { if (!run) return; stop(); jobs.clear(); way++; if (way >= ways.size || !holder.surface.isValid) { if (way >= ways.size) prefs(context).edit().remove("shelf.way").apply(); onBroken(); return }
        val l = games; start(holder.surface); setGames(l) }
}

/** The native shelf with its header (title, count, clock, search and buttons), the title of the middle game under it and the play button. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun NativeShelfScreen(own: List<GameRow>, modifier: Modifier = Modifier, onLaunch: (String) -> Unit, onDetails: (String) -> Unit, onBroken: () -> Unit = {}, onSettings: () -> Unit = {}) {
    val ctx0 = androidx.compose.ui.platform.LocalContext.current
    remember { ShelfRoom.ready(ctx0) }
    // every game, or one kind of them
    var rack by WebRacks.chosen(own); val more by WebRacks.extras(); val games = WebRacks.pick(rack, own, more)
    // opens on the game played last
    val first = remember { lastGame(ctx0)?.let { p -> games.indexOfFirst { it.pkg == p } }?.coerceAtLeast(0) ?: 0 }
    var sel by remember { mutableIntStateOf(first) }
    var view by remember { mutableStateOf<NativeShelfView?>(null) }
    var searching by remember { mutableStateOf(false) }
    var dressing by remember { mutableStateOf(false) }
    LaunchedEffect(ShelfRoom.rev.intValue) { if (ShelfRoom.rev.intValue > 0) view?.room() }
    var query by remember { mutableStateOf("") }
    val shown = remember(games, query) { if (query.isBlank()) games else games.filter { it.name.contains(query, true) } }
    // the games that are not apps are read a moment later: the shelf then goes to the one played last, once
    var placed by remember { mutableStateOf(false) }
    LaunchedEffect(shown) { val v = view ?: return@LaunchedEffect; v.setGames(shown); if (query.isNotBlank()) return@LaunchedEffect
        val at = if (placed) -1 else lastGame(ctx0).let { p -> shown.indexOfFirst { it.pkg == p } }; if (at > 0) { v.select(at); sel = at }; if (at >= 0 || more.isNotEmpty()) placed = true }
    val g = shown.getOrNull(sel)
    val clock by androidx.compose.runtime.produceState("") {
        while (true) {
            val f = java.text.SimpleDateFormat("EEE, MMM d   h:mm a", java.util.Locale.getDefault())
            value = f.format(java.util.Date()); kotlinx.coroutines.delay(15_000)
        }
    }
    fun play() { g?.let { gg -> val v = view; if (v == null) onLaunch(gg.pkg) else if (!v.caseOpen) v.openCase() else v.launchGame { onLaunch(gg.pkg) } } }
    Box(modifier.fillMaxSize()) {
        androidx.activity.compose.BackHandler(enabled = view?.caseOpen == true) { view?.closeCase() }
        AndroidView(factory = { c -> NativeShelfView(c, { sel = it }, { play() }, onBroken).also { view = it; it.setGames(shown); if (first > 0 && query.isBlank()) it.select(first) } }, modifier = Modifier.fillMaxSize())
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(tr("GAMES", "OYUNLAR"), color = Color.White, fontSize = 30.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = 3.sp)
                    Text(WebRacks.name(rack).uppercase(), color = Color(0xB3FFFFFF), fontSize = 12.sp, letterSpacing = 3.sp)
                    Text("${shown.size} " + tr("GAMES", "OYUN"), color = Color(0x99FFFFFF), fontSize = 12.sp, letterSpacing = 3.sp, modifier = Modifier.padding(top = 6.dp))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(clock, color = Color.White, fontSize = 14.sp)
                    Text("${if (shown.isEmpty()) 0 else sel + 1} / ${shown.size}", color = Color.White, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                @Composable fun pill(ic: String, on: Boolean = false, hold: (() -> Unit)? = null, f: () -> Unit) {
                    Box(Modifier.padding(start = 8.dp).size(width = 52.dp, height = 40.dp).then(if (hold == null) Modifier.clickable { f() } else Modifier.combinedClickable(onLongClick = hold) { f() })
                        .background(if (on) Color(0x33FFFFFF) else Color.Transparent, androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                        .border(1.dp, Color(0x66FFFFFF), androidx.compose.foundation.shape.RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) { FluentIcon(ic, Color.White, 22.dp) }
                }
                var held by remember { mutableStateOf(false) }
                Box { pill("search", searching, { held = true }) { searching = !searching; if (!searching) query = "" }; HubShortcuts(held, below = true) { held = false } }
                pill("info") { g?.let { onDetails(it.pkg) } }
                pill("refresh", view?.flipped == true) { view?.flip() }
                pill("palette", dressing) { dressing = !dressing }
                pill("menu") { onSettings() }
            }
            WebRacks.Switch(rack, Modifier.padding(top = 10.dp)) { rack = it; sel = 0; placed = true }
            if (searching) androidx.compose.foundation.text.BasicTextField(query, { query = it; sel = 0 }, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 17.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).background(Color(0x33000000), androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).border(1.dp, Color(0x55FFFFFF), androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 10.dp))
        }
        Column(Modifier.fillMaxSize().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.layout.Spacer(Modifier.weight(.70f))
            Text(g?.name ?: "", color = Color.White, fontSize = 28.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
            Text(tr("Game", "Oyun"), color = Color(0xB3FFFFFF), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
            androidx.compose.foundation.layout.Spacer(Modifier.weight(.30f))
            Box(Modifier.padding(bottom = 18.dp).androidx_clickable { play() }) { FluentIcon("play", Color.White, 40.dp) }
        }
        androidx.activity.compose.BackHandler(enabled = dressing) { dressing = false }
        androidx.compose.animation.AnimatedVisibility(dressing, Modifier.align(Alignment.BottomCenter), enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut()) { ShelfRoomPanel() }
    }
}

private fun Modifier.androidx_clickable(f: () -> Unit): Modifier = this.then(Modifier.clickable { f() })

/** The shelf's own look, changed while it is seen: one row for each part, the arrows go through its kinds. */
@Composable
private fun ShelfRoomPanel() {
    val c = androidx.compose.ui.platform.LocalContext.current
    val rev = ShelfRoom.rev.intValue
    Column(Modifier.fillMaxWidth().background(Color(0xF2000000), androidx.compose.foundation.shape.RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
        .border(1.dp, Color(0x33FFFFFF), androidx.compose.foundation.shape.RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
        @Composable fun line(icon: String, title: String, value: String, back: () -> Unit, next: () -> Unit) {
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                FluentIcon(icon, Color.White, 20.dp)
                Text(title, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                Box(Modifier.size(40.dp).androidx_clickable(back), contentAlignment = Alignment.Center) { Box(Modifier.graphicsLayer { rotationZ = 90f }) { FluentIcon("chevron", Color.White, 18.dp) } }
                Text(value, color = Color.White, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.size(width = 104.dp, height = 22.dp), maxLines = 1)
                Box(Modifier.size(40.dp).androidx_clickable(next), contentAlignment = Alignment.Center) { Box(Modifier.graphicsLayer { rotationZ = -90f }) { FluentIcon("chevron", Color.White, 18.dp) } }
            }
        }
        val parts = remember(rev) { listOf(Triple("back", "image", tr("Backdrop", "Arka plan")), Triple("shelf", "table", tr("Shelf", "Raf")), Triple("light", "light", tr("Lights", "Işıklar")), Triple("stand", "apps", tr("Boxes", "Kutular"))) }
        parts.forEach { (k, ic, t) -> line(ic, t, ShelfRoom.names(k)[ShelfRoom.of(c, k)], { ShelfRoom.step(c, k, -1) }, { ShelfRoom.step(c, k, 1) }) }
        val level = remember(ShelfRoom.rev.intValue) { ShelfRoom.levelName(c) }
        line("speed", tr("Graphics", "Grafik"), level, { ShelfRoom.stepLevel(c, -1) }, { ShelfRoom.stepLevel(c, 1) })
    }
}
