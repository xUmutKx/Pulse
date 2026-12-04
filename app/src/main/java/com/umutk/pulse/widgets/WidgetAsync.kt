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

    /** Runs [work] on the widget thread; [r] must be inside its onReceive (onUpdate and friends are). */
    fun run(r: BroadcastReceiver, work: () -> Unit) {
        val pending = r.goAsync()
        worker.execute {
            try { work() } catch (e: Throwable) { android.util.Log.e("WidgetAsync", "${r.javaClass.simpleName} work failed", e) }
            finally { runCatching { pending?.finish() } }
        }
    }

    /** Runs [work] on the widget thread without holding a broadcast (called from outside a receiver). */
    fun post(work: () -> Unit) {
        worker.execute { try { work() } catch (e: Throwable) { android.util.Log.e("WidgetAsync", "work failed", e) } }
    }
}
