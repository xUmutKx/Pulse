package com.umutk.pulse.widgets

import android.content.BroadcastReceiver
import java.util.concurrent.Executors

/**
 * Widget work off the main thread: a broadcast (APPWIDGET_UPDATE, a minute alarm, a tap) keeps its receiver alive with goAsync(), the drawing and the reading of
 * files and saved data run on one background thread, and the broadcast is finished as soon as that is done. Network fetches never run here: they are queued as
 * WorkManager jobs, so a broadcast never waits on the network and cannot time out.
 */
object WidgetAsync {
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "pulse-widgets").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 } }

    private val timer = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "pulse-widgets-timer").apply { isDaemon = true } }
    private val queued = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    /** Runs [work] on the widget thread; [r] must be inside its onReceive (onUpdate and friends are). The broadcast is let go after 8 s at most, so a slow
     *  or stuck job on the queue never makes the system report the app as not responding; [key] drops a second copy of the same job while one waits. */
    fun run(r: BroadcastReceiver, key: String? = null, work: () -> Unit) {
        if (key != null && queued.putIfAbsent(key, true) != null) return
        val pending = r.goAsync()
        val done = java.util.concurrent.atomic.AtomicBoolean(false)
        val finish: () -> Unit = { if (done.compareAndSet(false, true)) { runCatching { pending?.finish() } } }
        timer.schedule(Runnable { finish() }, 8, java.util.concurrent.TimeUnit.SECONDS)
        worker.execute {
            if (key != null) queued.remove(key)
            try { work() } catch (e: Throwable) { android.util.Log.e("WidgetAsync", "${r.javaClass.simpleName} work failed", e) }
            finally { finish() }
        }
    }

    /** Runs [work] on the widget thread without holding a broadcast (called from outside a receiver). */
    fun post(work: () -> Unit) {
        worker.execute { try { work() } catch (e: Throwable) { android.util.Log.e("WidgetAsync", "work failed", e) } }
    }
}
