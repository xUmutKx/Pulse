package com.umutk.pulse.applock

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.Display
import android.view.Surface
import android.view.SurfaceControl
import androidx.annotation.RequiresApi

/**
 * The black in front of locked apps (Android 14+), in two parts:
 *
 *  - the covers: a black layer hung on the locked app's OWN window. It moves and shrinks with that window and is part of every picture Android takes of the app, so the closing
 *    animation, the live card and the stored card in recents are black. An overlay window of ours can do none of that: it is not part of the app.
 *  - the curtain: one black layer over the whole screen, ready and hidden. Showing it is a single call that needs no window, no layout and not the main thread, so it is up a frame
 *    after a locked app is seen and hides the app until the lock screen has drawn. It always comes down by itself after [CURTAIN_MS], whatever happens to the lock.
 *
 * Neither takes touches. All methods can be called from any thread. The layers are reused (a small pool): the system keeps a hold on every layer it was handed until the service stops.
 */
@RequiresApi(34)
class BlackCover(private val s: AccessibilityService) {
    private class Layer(name: String) {
        val sc: SurfaceControl = SurfaceControl.Builder().setName(name).setBufferSize(N, N).setFormat(PixelFormat.RGBX_8888).setOpaque(true).setHidden(true).build()
        private val surface = Surface(sc)
        init {
            val c = surface.lockCanvas(null)
            c.drawColor(Color.BLACK)
            surface.unlockCanvasAndPost(c)
        }
        /** One pixel past every edge, so the scaled picture has no soft rim. */
        fun size(w: Int, h: Int) = SurfaceControl.Transaction().use {
            it.setLayer(sc, Int.MAX_VALUE).setPosition(sc, -1f, -1f).setScale(sc, (w + 2f) / N, (h + 2f) / N).apply()
        }
        fun show(on: Boolean) = SurfaceControl.Transaction().use { it.setVisibility(sc, on).apply() }
        fun free() {
            runCatching { SurfaceControl.Transaction().use { it.setVisibility(sc, false).reparent(sc, null).apply() } }
            runCatching { surface.release(); sc.release() }
        }
    }

    private class Cover(val layer: Layer) {
        var pkg = ""
        var win = -1
        var w = 0
        var h = 0
        var on = false
        var ok = false          // the app's window has taken the layer
        var stale = true        // the window may have a new surface: hand the layer over again
        var tries = 0
        var sent = 0L
        var used = 0L
        var gen = 0
        var sure = false        // the window was really seen, not only remembered
    }

    private val thread = HandlerThread("applock-black", Process.THREAD_PRIORITY_DISPLAY).apply { start() }
    private val h = Handler(thread.looper)
    private val pool = ArrayList<Cover>()
    private var closed = false

    // ---- the curtain

    private var curtain: Layer? = null
    private var up = false
    private val lower = Runnable { curtainDown() }

    init {
        val b = s.getSystemService(android.view.WindowManager::class.java).maximumWindowMetrics.bounds
        val side = maxOf(b.width(), b.height())   // square: it covers after a turn too
        curtain = runCatching { Layer("Pulse App Lock curtain").also { it.size(side, side); s.attachAccessibilityOverlayToDisplay(Display.DEFAULT_DISPLAY, it.sc) } }
            .onFailure { Log.e("AppLock", "curtain failed", it) }.getOrNull()
    }

    @Synchronized fun curtainUp() {
        val c = curtain ?: return
        if (closed) return
        h.removeCallbacks(lower); h.postDelayed(lower, CURTAIN_MS)
        if (!up) { up = true; runCatching { c.show(true) } }
    }

    @Synchronized fun curtainDown() {
        h.removeCallbacks(lower)
        if (up) { up = false; runCatching { curtain?.show(false) } }
    }

    /** The lock screen's first frame is on its way: the curtain goes a moment after it. */
    fun curtainDownSoon() { h.removeCallbacks(lower); h.postDelayed(lower, 34) }

    // ---- the covers

    /** Window [win] of [pkg] is on the screen: gives it a cover, black when [on], otherwise ready but invisible. [w]/[h] 0: size not known now, keep the one it has. [sure] false: a remembered window, maybe gone. [fresh]: the window has just come up, maybe with a new surface. */
    @Synchronized fun put(pkg: String, win: Int, w: Int, h: Int, on: Boolean, sure: Boolean = true, fresh: Boolean = false) {
        if (closed || win < 0) return
        val now = SystemClock.uptimeMillis()
        val c = pool.firstOrNull { it.win == win && it.pkg == pkg } ?: take(pkg)?.also { it.pkg = pkg; it.win = win; it.w = 0; it.h = 0; it.stale = true; it.ok = false } ?: return
        if (sure) { c.used = now; c.sure = true }
        if (w > 0 && h > 0 && (w != c.w || h != c.h)) { c.w = w; c.h = h; runCatching { c.layer.size(w, h) } }
        turn(c, on)
        if (c.w == 0) return
        if (fresh && now - c.sent > 250) c.stale = true
        if (c.stale) { c.tries = 0; c.ok = false }
        if (c.stale || (!c.ok && c.tries < 6 && now - c.sent > 250)) { c.stale = false; c.tries++; c.sent = now; hand(c) }
    }

    /** Hands the covers of [pkg] over again where the first try did not take (its window can be missing from the window list while the lock is over it). */
    @Synchronized fun again(pkg: String, on: Boolean) { for (c in pool.filter { it.pkg == pkg }) put(pkg, c.win, 0, 0, on, sure = false) }

    @Synchronized fun show(pkg: String, on: Boolean) { for (c in pool) if (c.pkg == pkg) turn(c, on) }

    /** The app came to the front: its windows may have been given new surfaces since. */
    @Synchronized fun fronted(pkg: String) { for (c in pool) if (c.pkg == pkg) forget(c) }

    @Synchronized fun frontedAll() { for (c in pool) forget(c) }

    private fun forget(c: Cover) { c.gen++; c.stale = true; c.ok = false; c.sure = false }

    /** Windows of [pkg] that are not on the screen now: handed over again when they return. */
    @Synchronized fun gone(pkg: String, present: Set<Int>) { for (c in pool) if (c.pkg == pkg && c.win !in present) c.stale = true }

    /** A window of [pkg] is black now, with the app having taken the cover: the lock screen can go and nothing shows. */
    @Synchronized fun ready(pkg: String) = pool.any { it.pkg == pkg && it.ok && it.on }

    @Synchronized fun isOn(pkg: String) = pool.any { it.pkg == pkg && it.on }

    @Synchronized fun pkgOf(win: Int): String? = pool.firstOrNull { it.win == win }?.pkg

    @Synchronized fun drop(pkg: String) { for (c in pool) if (c.pkg == pkg) idle(c) }

    /** Apps no longer locked lose their covers. */
    @Synchronized fun keep(pkgs: Set<String>) { for (c in pool) if (c.win >= 0 && c.pkg !in pkgs) idle(c) }

    @Synchronized fun close() {
        if (closed) return
        closed = true
        h.removeCallbacksAndMessages(null)
        for (c in pool) c.layer.free()
        pool.clear()
        curtain?.free(); curtain = null
        thread.quitSafely()
    }

    private fun turn(c: Cover, on: Boolean) { if (c.on != on) { c.on = on; runCatching { c.layer.show(on) } } }

    private fun idle(c: Cover) {
        forget(c); c.on = false; c.pkg = ""; c.win = -1; c.w = 0; c.h = 0; c.used = 0
        runCatching { SurfaceControl.Transaction().use { it.setVisibility(c.layer.sc, false).reparent(c.layer.sc, null).apply() } }
    }

    /** A free cover: an idle one, a new one while the pool is small, or the one not needed for the longest time (another app's first). */
    private fun take(pkg: String): Cover? {
        pool.firstOrNull { it.win < 0 }?.let { return it }
        if (pool.size < POOL) return runCatching { Cover(Layer("Pulse App Lock cover")) }.onFailure { Log.e("AppLock", "cover failed", it) }.getOrNull()?.also { pool.add(it) }
        return pool.minWithOrNull(compareBy<Cover>({ it.pkg == pkg }, { it.used }))?.also { idle(it) }
    }

    private fun hand(c: Cover) {
        val gen = ++c.gen
        val win = c.win
        fun took() = synchronized(this) { if (c.gen == gen) c.ok = true }
        fun tookMaybe() = synchronized(this) { if (c.gen == gen && c.sure) c.ok = true }
        h.post {
            if (synchronized(this) { closed || c.gen != gen }) return@post
            val told = Build.VERSION.SDK_INT >= 35 && runCatching {
                s.attachAccessibilityOverlayToWindow(win, c.layer.sc, { r -> h.post(r) }) { if (it == AccessibilityService.OVERLAY_RESULT_SUCCESS) took() else Log.d("AppLock", "cover refused: $it") }
            }.isSuccess
            if (!told) runCatching {
                // Android 14 gives no answer: taken as done after a moment, and handed over once more in case the window had no surface yet
                s.attachAccessibilityOverlayToWindow(win, c.layer.sc)
                h.postDelayed({ tookMaybe() }, 150)
                h.postDelayed({ if (synchronized(this) { !closed && c.gen == gen }) runCatching { s.attachAccessibilityOverlayToWindow(win, c.layer.sc) } }, 500)
            }.onFailure { Log.e("AppLock", "cover attach failed", it) }
        }
    }

    companion object {
        private const val N = 32              // side of the black picture, scaled up to the window
        private const val POOL = 12
        private const val CURTAIN_MS = 600L

        fun create(s: AccessibilityService): BlackCover? = if (Build.VERSION.SDK_INT < 34) null else runCatching { BlackCover(s) }.onFailure { Log.e("AppLock", "black cover failed", it) }.getOrNull()

        /**
         * Whether a full-size window of a locked app is black. [ask]: the app has to be unlocked first. [split]: split screen, both halves are in use. [homeUsed]: the home screen or
         * recents is being used. [front]: the app itself is. [was]: how it is now (something else is over it, for example another app's dialog: nothing changes).
         */
        fun rule(ask: Boolean, split: Boolean, homeUsed: Boolean, front: Boolean, was: Boolean): Boolean = when {
            ask -> true
            split -> false
            homeUsed -> true
            front -> false
            else -> was
        }
    }
}
