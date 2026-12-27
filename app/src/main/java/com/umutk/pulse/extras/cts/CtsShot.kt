package com.umutk.pulse.extras.cts

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import com.umutk.pulse.extras.cts.utils.ImageUtils
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

/**
 * One picture of the screen, whatever the phone is busy with. The system turns a capture down when one was made a moment before, or
 * when it is loaded; that used to end the search with no picture. Here a refusal is asked again after the wait the system wants, an
 * answer that never comes is raced by root's screencap, and a picture the assistant was handed meanwhile counts too ([offer]).
 * The first good picture wins; [done] is called exactly once, with null only when there is truly nothing to show.
 */
internal class CtsShot(private val svc: AccessibilityService, private val on: Executor, private val done: (Bitmap?) -> Unit) {
    private val over = AtomicBoolean(false)
    private val rooting = AtomicBoolean(false)
    private val main = Handler(Looper.getMainLooper())
    private var tries = 0

    val busy get() = !over.get()

    fun start(): CtsShot {
        main.postDelayed({ if (busy && com.umutk.pulse.Shell.root == true) root(last = false) }, SLOW_MS)
        main.postDelayed({ finish(null) }, GIVE_UP_MS)
        if (Build.VERSION.SDK_INT >= 30) ask() else root(last = true)
        return this
    }

    /** A picture from another way (the assistant's own). */
    fun offer(b: Bitmap) { if (busy) on.execute {
        runCatching { if (b.config == Bitmap.Config.ARGB_8888) b else b.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()?.let { if (!CtsSecureShot.looksBlank(it)) finish(it) }
    } }

    private fun finish(b: Bitmap?) { if (over.compareAndSet(false, true)) done(b) }

    @androidx.annotation.RequiresApi(30)
    private fun ask() {
        if (!busy) return
        tries++
        runCatching {
            svc.takeScreenshot(Display.DEFAULT_DISPLAY, on, object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(r: AccessibilityService.ScreenshotResult) {
                    val copy = runCatching {
                        val hb = r.hardwareBuffer
                        try { Bitmap.wrapHardwareBuffer(hb, r.colorSpace)?.copy(Bitmap.Config.ARGB_8888, false) } finally { hb.close() }
                    }.getOrNull()
                    when {
                        !busy -> copy?.recycle()
                        copy == null -> again(120L)
                        // a protected app: black to the last pixel
                        CtsSecureShot.looksBlank(copy) -> { copy.recycle(); root(last = true) }
                        else -> finish(ImageUtils.uprightShot(svc, copy))
                    }
                }
                override fun onFailure(code: Int) = when (code) {
                    // asked too soon after the one before: a third of a second between two (a whole one on Android 11)
                    AccessibilityService.ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT -> again(if (Build.VERSION.SDK_INT >= 31) 120L else 350L)
                    AccessibilityService.ERROR_TAKE_SCREENSHOT_INTERNAL_ERROR -> again(90L)
                    else -> root(last = true)
                }
            })
        }.onFailure { root(last = true) }
    }

    @androidx.annotation.RequiresApi(30)
    private fun again(ms: Long) { if (tries < MAX_TRIES) main.postDelayed({ ask() }, ms) else root(last = true) }

    /** Root's screencap beside or after the system's. [last]: the system has said its last word, so nothing is waited for after this. */
    private fun root(last: Boolean) {
        if (!busy) return
        if (!rooting.compareAndSet(false, true)) { if (last) ended = true; return }
        if (last) ended = true
        Thread({
            val b = CtsSecureShot.viaRoot()
            if (b != null) finish(b) else { rooting.set(false); if (ended) finish(null) }
        }, "cts-shot").apply { priority = Thread.MAX_PRIORITY }.start()
    }
    @Volatile private var ended = false

    private companion object {
        const val SLOW_MS = 1_200L
        const val GIVE_UP_MS = 6_000L
        const val MAX_TRIES = 8
    }
}
