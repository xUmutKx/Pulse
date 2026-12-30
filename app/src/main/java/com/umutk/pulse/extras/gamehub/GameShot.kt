package com.umutk.pulse.extras.gamehub

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.View
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/*
 * Covers taken from the games themselves: while a game runs its frames are grabbed now and then, each is scored for how much is going on
 * (detail, colour, movement since the last one), and the busiest becomes the game's cover. A later play replaces it only with a clearly
 * busier frame, so the covers get better as the games are played. A web game you add is opened once for a few seconds right away
 * (with taps and keys of its own) so it has a cover from the start; the same run can go through all the mini games from the settings.
 * The games that came with a picture of their own (assets/megacovers, or the cover.jpg of a game of the pack) keep it.
 */
internal object GameShot {
    private const val W = 400
    private const val H = 600

    private fun dir(c: Context) = File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "shots").apply { mkdirs() }
    private fun safe(s: String) = s.replace(Regex("[^A-Za-z0-9_]"), "_")
    private fun sp(c: Context) = c.getSharedPreferences("gameshots", Context.MODE_PRIVATE)

    fun megaFile(c: Context, id: String) = File(dir(c), "mega_" + safe(id) + ".jpg")

    /** Where the cover taken from [pkg] is kept: a mini game's in its own file, a web game's as that game's cover. */
    fun target(c: Context, pkg: String): File? = when {
        MegaGames.isMega(pkg) -> megaFile(c, pkg.removePrefix(MegaGames.PREFIX))
        // a game of the pack that came with a cover of its own keeps it: only a box drawn on the phone is ever replaced by a frame
        HtmlGames.isHtml(pkg) -> HtmlGames.idOf(pkg).let { id -> if (ArcadePack.owns(id) && !HtmlGames.drawnCover(c, id)) null else HtmlGames.coverFile(c, id) }
        else -> null
    }

    /** True when a frame of the game is its cover already. */
    fun has(c: Context, pkg: String): Boolean = sp(c).getFloat(pkg, -1f) >= 0f && target(c, pkg)?.isFile == true

    /** The frame the game shows now, cut to a 2:3 box around the middle and made small; null when it can not be read. */
    fun grab(a: Activity, v: View, done: (Bitmap?) -> Unit) {
        val vw = v.width; val vh = v.height
        if (vw <= 0 || vh <= 0 || a.isFinishing) { done(null); return }
        if (Build.VERSION.SDK_INT >= 26) {
            val full = runCatching { Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888) }.getOrNull() ?: run { done(null); return }
            val loc = IntArray(2); v.getLocationInWindow(loc)
            runCatching {
                PixelCopy.request(a.window, Rect(loc[0], loc[1], loc[0] + vw, loc[1] + vh), full, { r ->
                    done(if (r == PixelCopy.SUCCESS) box(full) else { full.recycle(); null })
                }, Handler(Looper.getMainLooper()))
            }.onFailure { full.recycle(); done(null) }
        } else {
            val full = runCatching { Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888) }.getOrNull() ?: run { done(null); return }
            runCatching { v.draw(Canvas(full)) }.onFailure { full.recycle(); done(null); return }
            done(box(full))
        }
    }

    private fun box(full: Bitmap): Bitmap {
        val fw = full.width; val fh = full.height
        val src = if (fw * 3 < fh * 2) { val ch = fw * 3 / 2; Rect(0, (fh - ch) / 2, fw, (fh - ch) / 2 + ch) } else { val cw = fh * 2 / 3; Rect((fw - cw) / 2, 0, (fw - cw) / 2 + cw, fh) }
        val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(full, src, Rect(0, 0, W, H), Paint(Paint.FILTER_BITMAP_FLAG))
        full.recycle()
        return out
    }

    /** One run of a game: keeps the busiest frame offered to it. */
    class Session(val pkg: String) {
        private var best: Bitmap? = null
        var bestScore = 0f; private set
        private var prev: IntArray? = null

        @Synchronized
        fun offer(b: Bitmap) {
            val (sc, lum) = score(b, prev)
            prev = lum
            if (sc > bestScore) { best?.recycle(); best = b; bestScore = sc } else b.recycle()
        }

        /** Keeps the best frame as the cover when there is none yet or it is clearly busier than the one there; true when it did. */
        @Synchronized
        fun save(c: Context): Boolean {
            val b = best ?: return false
            best = null
            try {
                if (bestScore < MIN_SCORE) return false
                val old = sp(c).getFloat(pkg, -1f)
                if (old >= 0f && target(c, pkg)?.isFile == true && bestScore < old * 1.15f) return false
                val f = target(c, pkg) ?: return false
                f.parentFile?.mkdirs()
                val tmp = File(f.parentFile, f.name + ".tmp")
                FileOutputStream(tmp).use { b.compress(Bitmap.CompressFormat.JPEG, 84, it) }
                if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
                sp(c).edit().putFloat(pkg, bestScore).apply()
                forget(pkg)
                return true
            } finally { b.recycle() }
        }

        @Synchronized
        fun drop() { best?.recycle(); best = null }
    }

    /** Below this a frame is a blank, a fade or a plain menu: never a cover. */
    private const val MIN_SCORE = 14f

    /** How much is going on in a frame: spread of light, edges, colour, and change since the frame before. */
    private fun score(b: Bitmap, prev: IntArray?): Pair<Float, IntArray> {
        val sw = 32; val sh = 48
        val s = Bitmap.createScaledBitmap(b, sw, sh, true)
        val px = IntArray(sw * sh); s.getPixels(px, 0, sw, 0, 0, sw, sh); s.recycle()
        val lum = IntArray(px.size)
        var sum = 0.0; var chroma = 0.0
        for (i in px.indices) {
            val c = px[i]; val r = (c shr 16) and 255; val g = (c shr 8) and 255; val bl = c and 255
            lum[i] = (r * 299 + g * 587 + bl * 114) / 1000
            sum += lum[i]; chroma += (max(r, max(g, bl)) - min(r, min(g, bl)))
        }
        val mean = sum / lum.size
        var v = 0.0; for (l in lum) v += (l - mean) * (l - mean)
        val std = sqrt(v / lum.size)
        var edges = 0.0
        for (y in 0 until sh - 1) for (x in 0 until sw - 1) { val i = y * sw + x; edges += abs(lum[i] - lum[i + 1]) + abs(lum[i] - lum[i + sw]) }
        edges /= ((sw - 1) * (sh - 1)).toDouble()
        var motion = 0.0
        if (prev != null && prev.size == lum.size) { for (i in lum.indices) motion += abs(lum[i] - prev[i]); motion /= lum.size }
        // a dark or flat frame (a loading screen, a fade) scores nothing whatever moves in it
        val sc = if (std < 6.0 || mean < 8.0) 0.0 else std * .8 + edges * 1.6 + (chroma / lum.size) * .35 + min(motion, 40.0) * 1.2
        return sc.toFloat() to lum
    }

    /** The shelf reads the game's picture again. */
    fun forget(pkg: String) {
        CdArt.cache.remove(pkg); CdArt.fallback.remove(pkg)
        CaseCover.forgetLive(pkg)
        Handler(Looper.getMainLooper()).post { GameArt.version.intValue++ }
        ShelfSync.bump()
    }
}

/**
 * Takes frames of a running game on a timer and gives the busiest to its [GameShot.Session]. [auto] plays by itself for a few seconds
 * (taps over the middle of the screen, a swipe now and then, arrow keys and space) and grabs often; otherwise the person plays and a frame
 * is grabbed every few seconds for the first minute. [inGame] says whether the game (not a menu of the page) is on screen.
 */
internal class ShotRunner(
    private val a: Activity, private val v: View, pkg: String, private val auto: Boolean,
    private val inGame: ((Boolean) -> Unit) -> Unit, private val onDone: () -> Unit,
) {
    private val h = Handler(Looper.getMainLooper())
    private val session = GameShot.Session(pkg)
    private val rnd = java.util.Random()
    private var stopped = false
    private val times = if (auto) longArrayOf(1800, 2600, 3400, 4200, 5000, 5800, 6600) else longArrayOf(5000, 9000, 14000, 20000, 28000, 38000, 50000, 65000)

    fun start() {
        times.forEachIndexed { i, t -> h.postDelayed({ shoot(i == times.lastIndex) }, t) }
        if (auto) h.postDelayed({ poke() }, 700)
    }

    private fun shoot(last: Boolean) {
        if (stopped) return
        inGame(check@{ ok ->
            if (stopped) return@check
            if (!ok) { if (last) end(); return@check }
            GameShot.grab(a, v) { b ->
                if (b != null) { if (stopped) b.recycle() else session.offer(b) }
                if (last) end()
            }
        })
    }

    private fun poke() {
        if (stopped) return
        val w = v.width.toFloat(); val hh = v.height.toFloat()
        if (w > 0f && hh > 0f) {
            val x = w * (.2f + rnd.nextFloat() * .6f); val y = hh * (.32f + rnd.nextFloat() * .5f)
            val t = SystemClock.uptimeMillis()
            MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0).also { v.dispatchTouchEvent(it); it.recycle() }
            val swipe = rnd.nextInt(3) == 0
            val x2 = if (swipe) (x + (rnd.nextFloat() - .5f) * w * .5f).coerceIn(1f, w - 1f) else x
            val y2 = if (swipe) (y + (rnd.nextFloat() - .5f) * hh * .2f).coerceIn(1f, hh - 1f) else y
            h.postDelayed({
                if (!stopped) {
                    val t2 = SystemClock.uptimeMillis()
                    if (swipe) MotionEvent.obtain(t, t2, MotionEvent.ACTION_MOVE, (x + x2) / 2f, (y + y2) / 2f, 0).also { v.dispatchTouchEvent(it); it.recycle() }
                    MotionEvent.obtain(t, t2 + 16, MotionEvent.ACTION_UP, x2, y2, 0).also { v.dispatchTouchEvent(it); it.recycle() }
                }
            }, if (swipe) 120L else 60L)
            if (rnd.nextBoolean()) {
                val code = KEYS[rnd.nextInt(KEYS.size)]
                v.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
                h.postDelayed({ if (!stopped) v.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code)) }, 90)
            }
        }
        h.postDelayed({ poke() }, 330L + rnd.nextInt(200))
    }

    private fun end() {
        if (stopped) return
        stop(save = true)
        onDone()
    }

    /** Stops grabbing; with [save] the best frame so far is kept as the cover (when it is good enough). */
    fun stop(save: Boolean) {
        if (stopped) return
        stopped = true
        h.removeCallbacksAndMessages(null)
        val app = a.applicationContext
        if (save) Thread { runCatching { session.save(app) } }.start() else session.drop()
    }

    private companion object {
        val KEYS = intArrayOf(KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_ENTER)
    }
}
