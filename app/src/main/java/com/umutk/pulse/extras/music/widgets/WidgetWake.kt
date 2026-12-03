package com.umutk.pulse.extras.music.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.umutk.pulse.widgets.music.MusicWidget

/**
 * The player widgets redraw themselves: when the app process starts (opening any Pulse app), when the screen comes on and
 * when the phone is unlocked, so a widget the home screen left blank (the process had been killed) fills again without a tap.
 * Nothing runs when no player widget is on the home screen.
 */
object WidgetWake {
    @Volatile private var on = false
    private val main = Handler(Looper.getMainLooper())

    private val KINDS = listOf(PowerampWidget::class.java, WindowsPlayerWidget::class.java, MusicWidget::class.java,
        com.umutk.pulse.widgets.music.MusicWidgetSquare::class.java, com.umutk.pulse.widgets.music.MusicWidgetBig::class.java, com.umutk.pulse.widgets.music.MusicWidgetSlim::class.java)

    private fun hasAny(c: Context): Boolean = runCatching {
        val m = AppWidgetManager.getInstance(c)
        KINDS.any { m.getAppWidgetIds(ComponentName(c, it)).isNotEmpty() }
    }.getOrDefault(false)

    fun refreshAll(c: Context) {
        runCatching { PowerampWidget.refresh(c) }
        runCatching { WindowsPlayerWidget.refresh(c) }
        runCatching { MusicWidget.refresh(c) }
    }

    /** Draws now and again a moment later (the player engine may still be loading the last track the first time). */
    fun kick(c: Context) {
        val app = c.applicationContext
        main.post { refreshAll(app) }
        main.postDelayed({ refreshAll(app) }, 1500)
        main.postDelayed({ refreshAll(app) }, 5000)
    }

    fun install(c: Context) {
        if (on) return
        val app = c.applicationContext
        if (!hasAny(app)) return
        on = true
        kick(app)
        val r = object : BroadcastReceiver() { override fun onReceive(x: Context, i: Intent) = kick(app) }
        runCatching {
            ContextCompat.registerReceiver(app, r, IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_USER_PRESENT) }, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        // opening any Pulse screen while the process already lives redraws them too (at most every 10 s)
        (app as? android.app.Application)?.registerActivityLifecycleCallbacks(object : android.app.Application.ActivityLifecycleCallbacks {
            private var last = 0L
            override fun onActivityStarted(a: android.app.Activity) {
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - last > 10_000) { last = now; kick(app) }
            }
            override fun onActivityCreated(a: android.app.Activity, b: android.os.Bundle?) {}
            override fun onActivityResumed(a: android.app.Activity) {}
            override fun onActivityPaused(a: android.app.Activity) {}
            override fun onActivityStopped(a: android.app.Activity) {}
            override fun onActivitySaveInstanceState(a: android.app.Activity, b: android.os.Bundle) {}
            override fun onActivityDestroyed(a: android.app.Activity) {}
        })
    }
}
