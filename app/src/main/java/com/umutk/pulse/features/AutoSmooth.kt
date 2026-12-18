package com.umutk.pulse.features

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.WindowRecomposerFactory
import androidx.compose.ui.platform.WindowRecomposerPolicy
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr

/**
 * Pulse lightens itself when it stutters. Every Pulse window (the keyboard's too) is watched through the frame times Android reports for it; when many frames
 * in a row miss their deadline, [light] turns on in that process:
 *  - every Compose animation of the process runs with a duration scale of 0 (as with Android's "Remove animations"): a moving animation jumps to its end and the
 *    endless ones (glows, RGB light, shimmer, spinning art) stop drawing frames altogether, until the stutter is gone. Scrolling and flings keep their speed (Compose
 *    runs them with a scale of its own).
 *  - the heavy extras that read [light] themselves (the keyboard's effects, YTX's previews and motion, the music player's moving art) are switched off.
 * After two smooth minutes it lets go again; a process that had to lighten three times stays light until it restarts. Settings > Monitor turns it off.
 */
object AutoSmooth {
    private const val PREFS = "pulse_autosmooth"
    private const val BUCKET = 60                 // frames looked at together
    private const val ENTER_PCT = 25              // a bucket this janky (in %) ...
    private const val ENTER_BUCKETS = 2           // ... this many times in a row turns light mode on
    private const val LEAVE_PCT = 6               // a bucket smoother than this, after the minimum time, turns it off
    private const val MIN_LIGHT_MS = 120_000L
    private const val SETTLE_MS = 1_500L          // the first frames of a window (its opening, the first composition) are not counted
    private const val STICKY_AFTER = 3

    /** On while the process stutters: read it in composition (it is Compose state) or anywhere else. */
    var light by mutableStateOf(false)
        private set
    /** How many times this process lightened itself. */
    var entries = 0
        private set

    private val main = Handler(Looper.getMainLooper())
    private var lightSince = 0L
    private val thread by lazy { android.os.HandlerThread("pulse-smooth", android.os.Process.THREAD_PRIORITY_BACKGROUND).apply { start() } }

    // Android's own animator scale (developer options / "Remove animations"), followed while light mode is off
    private var systemScale by mutableFloatStateOf(1f)

    /** The duration scale every Compose window of the process gets (see [install]). Compose state, so endless animations wake up again when it changes. */
    private object Scale : MotionDurationScale {
        override val scaleFactor: Float get() = if (light) 0f else systemScale
    }

    fun enabled(c: Context): Boolean = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("on", true)
    fun setEnabled(c: Context, on: Boolean) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply()
        if (!on) main.post { light = false }
    }

    /** From PulseApp.onCreate, before the first window: every Compose window of this process runs its animations with [Scale]. */
    @OptIn(InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
    fun install(app: Context) {
        runCatching {
            readSystemScale(app)
            app.contentResolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false,
                object : android.database.ContentObserver(main) { override fun onChange(selfChange: Boolean) { readSystemScale(app) } })
        }
        runCatching {
            WindowRecomposerPolicy.setFactory(WindowRecomposerFactory { root -> root.createLifecycleAwareWindowRecomposer(coroutineContext = Scale) })
        }
    }

    private fun readSystemScale(c: Context) {
        systemScale = runCatching { Settings.Global.getFloat(c.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
    }

    /** Starts watching [w]'s frames; the returned function stops it. Does nothing below Android 7 or with the setting off. */
    fun attach(c: Context, w: Window?): () -> Unit {
        if (w == null || android.os.Build.VERSION.SDK_INT < 24 || !enabled(c)) return {}
        val start = SystemClock.uptimeMillis()
        // ~1.5 frames of the display's refresh, for Android 7 to 11 (12 and newer report each frame's own deadline)
        val fallbackNs = runCatching {
            @Suppress("DEPRECATION") val hz = w.windowManager.defaultDisplay.refreshRate.takeIf { it > 1f } ?: 60f
            (1_500_000_000L / hz).toLong()
        }.getOrDefault(25_000_000L)
        var frames = 0
        var janky = 0
        var badRuns = 0
        val l = Window.OnFrameMetricsAvailableListener { _, m, _ ->
            if ((android.os.Build.VERSION.SDK_INT >= 26 && m.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L) || SystemClock.uptimeMillis() - start < SETTLE_MS) return@OnFrameMetricsAvailableListener
            val total = m.getMetric(FrameMetrics.TOTAL_DURATION)
            val limit = if (android.os.Build.VERSION.SDK_INT >= 31) m.getMetric(FrameMetrics.DEADLINE).takeIf { it > 0 }?.let { it * 3 / 2 } ?: fallbackNs else fallbackNs
            frames++
            if (total > limit) janky++
            if (frames >= BUCKET) {
                val pct = janky * 100 / frames
                frames = 0; janky = 0
                if (pct >= ENTER_PCT) badRuns++ else badRuns = 0
                when {
                    badRuns >= ENTER_BUCKETS -> { badRuns = 0; main.post { enter() } }
                    pct < LEAVE_PCT -> main.post { maybeLeave() }
                }
            }
        }
        return runCatching {
            w.addOnFrameMetricsAvailableListener(l, Handler(thread.looper))
            val stop: () -> Unit = { runCatching { w.removeOnFrameMetricsAvailableListener(l) } }
            stop
        }.getOrDefault {}
    }

    private val leaveCheck = Runnable { maybeLeave() }

    private fun enter() {
        if (light) { lightSince = SystemClock.uptimeMillis(); main.removeCallbacks(leaveCheck); main.postDelayed(leaveCheck, MIN_LIGHT_MS + 1_000L); return }
        light = true
        entries++
        lightSince = SystemClock.uptimeMillis()
        android.util.Log.i("Pulse", "AutoSmooth: frames were slow, animations lightened (${entries}x)")
        // with the animations stopped few frames are drawn: the time alone lets go, checked again after the minimum
        main.removeCallbacks(leaveCheck); main.postDelayed(leaveCheck, MIN_LIGHT_MS + 1_000L)
    }

    private fun maybeLeave() {
        if (!light || entries >= STICKY_AFTER) return
        if (SystemClock.uptimeMillis() - lightSince < MIN_LIGHT_MS) return
        light = false
        android.util.Log.i("Pulse", "AutoSmooth: smooth again, animations back")
    }
}

/** Settings > Monitor: the switch of [AutoSmooth]. */
@Composable
fun AutoSmoothCard() {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(AutoSmooth.enabled(ctx)) }
    PCard {
        Row(Modifier.fillMaxWidth().clickable { on = !on; AutoSmooth.setEnabled(ctx, on) }, verticalAlignment = Alignment.CenterVertically) {
            PIcon("performance", T.text, 22.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(tr("Lighten when it stutters", "Kasınca hafifle"), color = T.text, fontSize = 15.sp)
                Text(tr("When frames come slowly, Pulse turns its animations and heavy effects off until it is smooth again",
                    "Kareler yavaş gelince Pulse animasyonları ve ağır efektleri akıcı olana kadar kapatır"), color = T.sub, fontSize = 12.sp)
                if (on && AutoSmooth.light) Text(tr("Light right now", "Şu an hafif modda"), color = T.sub, fontSize = 12.sp)
            }
            PSwitch(on, { on = it; AutoSmooth.setEnabled(ctx, it) })
        }
    }
}
