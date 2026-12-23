package com.umutk.pulse

import com.umutk.pulse.features.collapsePanel
import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.media.AudioManager
import android.os.BatteryManager
import android.content.IntentFilter
import java.util.Date
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.umutk.pulse.features.TileActions
import kotlinx.coroutines.*

/** Keeps sampling when the app is closed: floating numbers over other apps, a live notification and threshold alerts. */
class MonitorService : Service() {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var job: Job? = null
    private var wm: WindowManager? = null
    private var tv: android.widget.LinearLayout? = null
    private var lp: WindowManager.LayoutParams? = null
    private val lastAlert = HashMap<String, Long>()
    private var lastKey: Pair<Boolean, List<Pair<String, String>>>? = null
    private var lastText = ""
    /** Woken when the screen comes on, so the sleep of a screen-off minute ends at once. */
    private val screenOn = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
    private val screenReceiver = object : android.content.BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) { screenOn.trySend(Unit) } }
    private var screenRegistered = false
    // automatic power saving: the battery reports its own changes, nothing is polled for it
    private val batteryReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { val app = c.applicationContext; scope.launch(Dispatchers.IO) { runCatching { com.umutk.pulse.features.PowerSaver.check(app, i) } } }
    }
    private var batteryRegistered = false
    private fun saver() = com.umutk.pulse.features.PowerSaver.enabled(this) || com.umutk.pulse.features.PowerSaver.active(this)

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Opt.load(this)
        val nm = getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(CH, com.umutk.pulse.tr("Monitor", "İzleyici"), NotificationManager.IMPORTANCE_LOW)) else Unit
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(CH_ALERT, com.umutk.pulse.tr("Alerts", "Uyarılar"), NotificationManager.IMPORTANCE_HIGH)) else Unit
        val n = build("Pulse monitor is running")
        if (Build.VERSION.SDK_INT >= 34) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(ID, n)
        if (!screenRegistered) { screenRegistered = true; runCatching { ContextCompat.registerReceiver(this, screenReceiver, android.content.IntentFilter(Intent.ACTION_SCREEN_ON), ContextCompat.RECEIVER_NOT_EXPORTED) } }
        if (saver()) {
            // registered anew so that a changed level is looked at at once
            if (batteryRegistered) runCatching { unregisterReceiver(batteryReceiver) }
            batteryRegistered = true; runCatching { ContextCompat.registerReceiver(this, batteryReceiver, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED) }
        }
        if (job == null) job = scope.launch { loop() }
        return START_STICKY
    }

    private fun build(text: String): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CH).setSmallIcon(android.R.drawable.stat_notify_more).setContentTitle("Pulse").setContentText(text)
            .setOngoing(true).setOnlyAlertOnce(true).setPriority(NotificationCompat.PRIORITY_LOW).setContentIntent(open).build()
    }

    private fun line(): String {
        val s = Sampler.snap.value
        val parts = ArrayList<String>()
        if ("cpu" in Opt.ovItems) parts += "CPU %${s.cpu}"
        if ("ram" in Opt.ovItems) parts += "RAM %${if (s.ramTotalMb == 0) 0 else 100 * s.ramUsedMb / s.ramTotalMb}"
        if ("gpu" in Opt.ovItems && s.gpu >= 0) parts += "GPU %${s.gpu}"
        if ("temp" in Opt.ovItems) parts += Opt.temp(s.cpuTemp)
        if ("bat" in Opt.ovItems) parts += "Bat ${s.batPct}% ${s.batMa}mA"
        if ("net" in Opt.ovItems) parts += "↓${rate(s.down.toFloat())} ↑${rate(s.up.toFloat())}"
        return parts.joinToString("  ·  ")
    }

    private fun items(): List<Pair<String, String>> {
        val s = Sampler.snap.value
        val l = ArrayList<Pair<String, String>>()
        if ("cpu" in Opt.ovItems) l += "cpu" to "%${s.cpu}"
        if ("ram" in Opt.ovItems) l += "ram" to "%${if (s.ramTotalMb == 0) 0 else 100 * s.ramUsedMb / s.ramTotalMb}"
        if ("gpu" in Opt.ovItems && s.gpu >= 0) l += "gpu" to "%${s.gpu}"
        if ("temp" in Opt.ovItems) l += "temp" to Opt.temp(s.cpuTemp)
        if ("bat" in Opt.ovItems) l += "bat" to "${s.batPct}% ${s.batMa}mA"
        if ("net" in Opt.ovItems) { l += "down" to rate(s.down.toFloat()); l += "up" to rate(s.up.toFloat()) }
        return l
    }

    private suspend fun loop() {
        while (true) {
            // the screen is off: nothing shows the readings, so without alert limits nothing is read at all (the service sleeps until the screen comes on), and with them every half minute
            val screenOff = !getSystemService(android.os.PowerManager::class.java).isInteractive
            val hasAlerts = Opt.alertTemp != 0 || Opt.alertBat != 0 || Opt.alertRam != 0
            // only the power saver wants the service: it listens to the battery, and nothing is sampled
            if (!hasAlerts && !Opt.ovOn && !Opt.notifOn && saver()) { withContext(Dispatchers.Main) { hideOverlay() }; lastKey = null; withTimeoutOrNull(10 * 60_000L) { screenOn.receive() }; delay(5000); continue }
            if (screenOff) {
                if (!hasAlerts && Opt.ovOn.not() && Opt.notifOn.not()) { stopSelf(); return }
                if (hasAlerts) { Sampler.sample(this); alerts() }
                withTimeoutOrNull(if (hasAlerts) 30_000L else 10 * 60_000L) { screenOn.receive() }
                continue
            }
            if (System.currentTimeMillis() - Sampler.lastSample > 2500) Sampler.sample(this)
            val text = line()
            val its = items()
            // the overlay and the notification are redrawn only when what they show has changed (the system UI does not like a new notification every second)
            val key = Pair(Opt.ovOn, its)
            if (key != lastKey) { lastKey = key; withContext(Dispatchers.Main) { showOverlay(its) } }
            if (Opt.notifOn && text != lastText) { lastText = text; getSystemService(NotificationManager::class.java).notify(ID, build(text)) }
            alerts()
            if (!Opt.ovOn && !Opt.notifOn && Opt.alertTemp == 0 && Opt.alertBat == 0 && Opt.alertRam == 0) { stopSelf(); return }
            // the screen is off: nothing is looked at, so the readings and the alert checks come every 5 s instead of every second
            val off = !getSystemService(android.os.PowerManager::class.java).isInteractive
            delay(maxOf(if (off) 5000L else 1000L, Sampler.interval))
        }
    }

    private fun alerts() {
        val s = Sampler.snap.value
        fun fire(key: String, msg: String) {
            val now = System.currentTimeMillis()
            if (now - (lastAlert[key] ?: 0L) < 300_000) return
            lastAlert[key] = now
            val n = NotificationCompat.Builder(this, CH_ALERT).setSmallIcon(android.R.drawable.stat_sys_warning).setContentTitle(tr("Pulse alert", "Pulse uyarısı")).setContentText(msg).setAutoCancel(true).build()
            getSystemService(NotificationManager::class.java).notify(key.hashCode(), n)
        }
        if (Opt.alertTemp > 0 && s.cpuTemp >= Opt.alertTemp) fire("temp", tr("Temperature ${Opt.temp(s.cpuTemp)} (limit ${Opt.alertTemp}°C)", "Sıcaklık ${Opt.temp(s.cpuTemp)} (sınır ${Opt.alertTemp}°C)"))
        if (Opt.alertBat > 0 && s.batPct <= Opt.alertBat && !s.charging) fire("bat", tr("Battery ${s.batPct}% (limit ${Opt.alertBat}%)", "Pil %${s.batPct} (sınır %${Opt.alertBat})"))
        val ram = if (s.ramTotalMb == 0) 0 else 100 * s.ramUsedMb / s.ramTotalMb
        if (Opt.alertRam > 0 && ram >= Opt.alertRam) fire("ram", tr("Memory $ram% (limit ${Opt.alertRam}%)", "Bellek %$ram (sınır %${Opt.alertRam})"))
    }

    private fun showOverlay(its: List<Pair<String, String>>) {
        if (!Opt.ovOn || !com.umutk.pulse.Compat.canOverlay(this)) { hideOverlay(); return }
        if (tv == null) {
            wm = getSystemService(WINDOW_SERVICE) as WindowManager
            val v = android.widget.LinearLayout(this)
            val p = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT)
            p.gravity = Gravity.TOP or Gravity.START; p.x = 16; p.y = 80
            var dx = 0f; var dy = 0f; var sx = 0; var sy = 0
            v.setOnTouchListener { _, e ->
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; sx = p.x; sy = p.y }
                    MotionEvent.ACTION_MOVE -> { p.x = sx + (e.rawX - dx).toInt(); p.y = sy + (e.rawY - dy).toInt(); wm?.updateViewLayout(v, p) }
                }
                true
            }
            try { wm?.addView(v, p); tv = v; lp = p } catch (e: Exception) { return }
        }
        tv?.let { OverlayUi.fill(it, its) }
    }

    private fun hideOverlay() { tv?.let { try { wm?.removeView(it) } catch (e: Exception) { } }; tv = null }

    override fun onDestroy() {
        if (screenRegistered) runCatching { unregisterReceiver(screenReceiver) }
        if (batteryRegistered) runCatching { unregisterReceiver(batteryReceiver) }
        job?.cancel(); scope.cancel()
        hideOverlay()
        super.onDestroy()
    }

    companion object {
        const val CH = "pulse_monitor"; const val CH_ALERT = "pulse_alert"; const val ID = 7
        fun start(c: Context) { try { ContextCompat.startForegroundService(c, Intent(c, MonitorService::class.java)) } catch (e: Exception) { } }
        fun stop(c: Context) { c.stopService(Intent(c, MonitorService::class.java)) }
        /** Starts or stops the service to match what is switched on. */
        fun sync(c: Context) { if (Opt.ovOn || Opt.notifOn || Opt.alertTemp > 0 || Opt.alertBat > 0 || Opt.alertRam > 0 || com.umutk.pulse.features.PowerSaver.enabled(c) || com.umutk.pulse.features.PowerSaver.active(c)) start(c) else stop(c) }
    }
}

/** Quick Settings tile: switches the floating monitor (or, without the overlay permission, the notification monitor) on and off. */
@androidx.annotation.RequiresApi(24)
class PulseTile : TileService() {
    override fun onStartListening() { Opt.load(this); paint() }
    private fun paint() { qsTile?.apply { state = if (Opt.ovOn || Opt.notifOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE; label = "Pulse"; subtitleCompat = if (Opt.ovOn) tr("Overlay", "Ekran üstü") else if (Opt.notifOn) tr("Notification", "Bildirim") else tr("Off", "Kapalı"); updateTile() } }
    override fun onClick() { try { click0() } finally { com.umutk.pulse.features.TilePop.play(this) } }
    private fun click0() {
        Opt.load(this)
        val on = !(Opt.ovOn || Opt.notifOn)
        if (on) { if (com.umutk.pulse.Compat.canOverlay(this)) Opt.ovOn = true else Opt.notifOn = true } else { Opt.ovOn = false; Opt.notifOn = false }
        Opt.save(this); MonitorService.sync(this); paint()
    }
}

private val DIRS = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

/** Long-pressing a tile opens Pulse on that tile's page (MainActivity handles ACTION_QS_TILE_PREFERENCES); keyed by the tile's class name. */
fun tilePage(cls: String): String = when (cls.substringAfterLast('.')) {
    "PulseTile" -> "settings"
    "DnsTile" -> "toolkit:wifi"   // the DNS tool of the Toolkit
    "RotationTile" -> "toolkit:rotate"
    "CoverTile" -> "cover"
    "FlashlightTile" -> "toolkit:flash"
    "StopwatchTile" -> "toolkit:stopwatch"
    "ToolkitTile" -> "toolkit"
    else -> if (android.os.Build.VERSION.SDK_INT >= 24) runCatching { (Class.forName(cls).getDeclaredConstructor().newInstance() as ToolkitTile).start }.getOrDefault("toolkit") else "toolkit"
}

/** Opens Pulse on [page] and closes the panel. */
@androidx.annotation.RequiresApi(24)
fun TileService.openPulse(page: String) {
    val i = Intent(this, MainActivity::class.java).putExtra("start", page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, page.hashCode(), i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
    else @Suppress("DEPRECATION") startActivityAndCollapse(i)
}

/** Quick Settings tile for one Toolkit tool; [start] is the "start" extra MainActivity reads. The plain Toolkit tile opens the Toolkit page.
 *  A tap does the tool's own job in the panel ([act]); a tile without one opens its tool. Sensor tiles switch their live reading on and off. */
@androidx.annotation.RequiresApi(24)
open class ToolkitTile : TileService() {
    open val start: String get() = "toolkit"
    /** Turkish name; the English one is the manifest label. */
    open val trName: String get() = "Araç kutusu"
    /** Sensor that feeds [subtitleFor]. Registered only while the tile is listening and switched on. */
    open val sensor: Int? get() = null
    /** Line under the tile name. [values] is the latest sensor reading, null otherwise. Null hides the line. */
    open fun subtitleFor(values: FloatArray?): String? = null
    /** Highlighted (ACTIVE) look, e.g. while charging or a timer runs. */
    open fun active(): Boolean = false
    /** The tile's own picture (the dice face). Null keeps the manifest icon. */
    open val picture: Int? get() = null
    /** Pictures shown one after the other for a moment after a tap (the die rolling, the coin turning); null for none. */
    open fun flicker(): List<Int>? = null
    private var frame: Int? = null
    // true while the pictures run after a tap: the tile is ACTIVE (white) so the change is seen on the tile itself
    private var flashing = false
    /** Repaint period while the panel is open, for readings that change on their own; 0 = only on open and tap. */
    open val refreshMs: Long get() = 0L
    /** The tile's own job, done in the panel. Returns true to repaint; a tile without one opens its tool. */
    open fun act(): Boolean = if (sensor != null) { live = !live; listen(); true } else { openPulse(start); false }

    protected val prefs get() = getSharedPreferences("p", Context.MODE_PRIVATE)
    protected val main = Handler(Looper.getMainLooper())
    protected fun batteryIntent(): Intent? = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    private val name by lazy { runCatching { packageManager.getServiceInfo(ComponentName(this, javaClass), 0).loadLabel(packageManager).toString() }.getOrDefault("Toolkit") }
    private var live: Boolean
        get() = prefs.getBoolean("qs_live_$start", true)
        set(v) { prefs.edit().putBoolean("qs_live_$start", v).apply() }
    private val sensorMgr get() = getSystemService(SensorManager::class.java)
    private var listening = false
    private var registered = false
    private val listener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) { qsTile?.apply { val s = subtitleFor(e.values); if (subtitle != s) { subtitleCompat = s; updateTile() } } }
        override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    }
    private val tick = object : Runnable { override fun run() { paint(); if (listening) main.postDelayed(this, refreshMs) } }

    private fun listen() {
        if (registered) { sensorMgr.unregisterListener(listener); registered = false }
        val s = sensor?.let { sensorMgr.getDefaultSensor(it) } ?: return
        if (listening && live) registered = sensorMgr.registerListener(listener, s, SensorManager.SENSOR_DELAY_UI)
    }

    protected fun paint() {
        val noSensor = sensor?.let { sensorMgr.getDefaultSensor(it) == null } == true
        qsTile?.apply {
            label = tr(name, trName)
            state = when { noSensor -> Tile.STATE_UNAVAILABLE; (if (sensor != null) live else (flashing || active())) -> Tile.STATE_ACTIVE; else -> Tile.STATE_INACTIVE }
            subtitleCompat = when { noSensor -> tr("No sensor", "Sensör yok"); sensor != null && !live -> tr("Off", "Kapalı"); else -> subtitleFor(null) }
            (frame ?: picture)?.let { icon = Icon.createWithResource(this@ToolkitTile, it) }
            updateTile()
        }
    }

    override fun onStartListening() {
        Opt.load(this) // the language for tr()
        listening = true; paint(); listen()
        main.removeCallbacks(tick); if (refreshMs > 0) main.postDelayed(tick, refreshMs)
        // SystemUI can merge away the update sent right as the panel opens: the saved state (the last roll, the count, the picked name) is sent once more
        main.removeCallbacks(resend); main.postDelayed(resend, 220L)
    }
    override fun onStopListening() {
        listening = false; listen(); main.removeCallbacks(tick); main.removeCallbacks(resend); stopFrames()
        flick?.let(main::removeCallbacks); flick = null; settleFlick?.let(main::removeCallbacks); frame = null
    }

    /** Paints the tile from its saved state again; a tile with its own picture of the state (the glass, the number) draws that too. */
    protected open fun repaint() = paint()
    private val resend = Runnable { if (listening && !flashing && framesRun == null && flick == null) repaint() }
    /** How the tile's own icon moves after a tap when it has no pictures of its own ([flicker]): spin, wobble, shake, bounce, pulse or pop. */
    open val motion: String get() = "toolkit"

    /** The tile's icon moving for a moment on the tile itself (drawn frame by frame into a bitmap), then [then]. */
    protected fun animateIcon(kind: String, then: () -> Unit) {
        val res = picture ?: runCatching { packageManager.getServiceInfo(ComponentName(this, javaClass), 0).icon }.getOrDefault(0)
        val d = if (res != 0) androidx.core.content.ContextCompat.getDrawable(this, res)?.mutate() else null
        if (d == null) { then(); return }
        val size = 128; val frames = 8   // about 0.8 s: the longer run felt slow
        var i = 0
        flashing = true
        val step = object : Runnable {
            override fun run() {
                val t = i / frames.toFloat()
                val damp = 1f - t
                val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
                val cv = android.graphics.Canvas(bmp)
                val c = size / 2f
                // the tool's own drawing (TileArt); the moving icon is the fallback for one without
                if (TileArt.draw(kind, cv, size, t)) {
                    qsTile?.apply { state = Tile.STATE_ACTIVE; icon = Icon.createWithBitmap(bmp); updateTile() }
                    if (i < frames) { i++; main.postDelayed(this, 100L) } else { flashing = false; then() }
                    return
                }
                when (kind) {
                    "spin" -> cv.rotate(360f * (1f - damp * damp * damp), c, c)
                    "wobble" -> cv.rotate(18f * damp * kotlin.math.sin(t * 6f * Math.PI.toFloat()), c, c)
                    "shake" -> cv.translate(size * 0.12f * damp * kotlin.math.sin(t * 8f * Math.PI.toFloat()), 0f)
                    "bounce" -> cv.translate(0f, -size * 0.22f * kotlin.math.abs(kotlin.math.sin(t * 2f * Math.PI.toFloat())) * damp)
                    "pop" -> { val k = 1f - 0.35f * kotlin.math.sin(t * Math.PI.toFloat()); cv.scale(k, k, c, c) }
                    else -> { val k = 1f + (if (kind == "pulse") 0.08f else 0.22f) * kotlin.math.sin(t * 2f * Math.PI.toFloat()) * damp; cv.scale(k, k, c, c) }
                }
                // a little room round the icon so the move is not cut at the tile's edge
                val pad = if (kind == "pulse") size / 24 else size / 8   // the pulsing icon (Motion cues) fills the tile, a smaller move than the others
                d.setBounds(pad, pad, size - pad, size - pad); d.setTint(android.graphics.Color.WHITE); d.draw(cv)
                qsTile?.apply { state = Tile.STATE_ACTIVE; icon = Icon.createWithBitmap(bmp); updateTile() }
                if (i < frames) { i++; main.postDelayed(this, 100L) } else { flashing = false; then() }
            }
        }
        main.removeCallbacksAndMessages(null); main.post(step)
    }

    // SystemUI drops tile updates that come faster than about a tenth of a second (the last one too): frames are spaced for it,
    // and the final picture is sent once more a little later
    private var framesRun: Runnable? = null
    private val settles = ArrayList<Runnable>()
    /** Draws [count] frames ([frame] gives each picture, [gap] the wait after it), then [show] the result (three times, a moment apart). */
    protected fun playFrames(count: Int, frame: (Int) -> android.graphics.Bitmap?, gap: (Int) -> Long, show: () -> Unit) {
        stopFrames()
        flashing = true
        var i = 0
        val r = object : Runnable {
            override fun run() {
                if (i >= count) {
                    framesRun = null; flashing = false
                    show()
                    for (ms in longArrayOf(300L, 900L)) Runnable { if (framesRun == null) show() }.also { settles += it; main.postDelayed(it, ms) }
                    return
                }
                frame(i)?.let { bmp -> qsTile?.apply { state = Tile.STATE_ACTIVE; icon = Icon.createWithBitmap(bmp); updateTile() } }
                val wait = gap(i); i++
                main.postDelayed(this, wait)
            }
        }
        framesRun = r
        main.post(r)
    }
    protected fun stopFrames() {
        framesRun?.let(main::removeCallbacks); framesRun = null
        settles.forEach(main::removeCallbacks); settles.clear()
        flashing = false
    }
    protected val animating get() = framesRun != null

    override fun onClick() {
        val f0 = flicker()
        // Tools without their own frames perform their normal action without a generic icon animation.
        if (f0.isNullOrEmpty()) { act(); paint(); if (listening && refreshMs > 0) { main.removeCallbacks(tick); main.postDelayed(tick, refreshMs) }; return }
        if (!act()) return
        val f = flicker()
        if (f.isNullOrEmpty()) { paint(); return }
        // the result is already stored: the tile lights up and shows a few pictures, then settles on the real one.
        // A tap while the pictures run starts them again from the new result (the old run is stopped, so two runs never fight over the tile)
        flick?.let(main::removeCallbacks); settleFlick?.let(main::removeCallbacks)
        flashing = true
        var i = 0
        val step = object : Runnable { override fun run() {
            if (i < f.size) { frame = f[i++]; paint(); main.postDelayed(this, 100) }
            else { flick = null; frame = null; flashing = false; paint(); settleFlick = Runnable { paint() }.also { main.postDelayed(it, 350L) } }
        } }
        flick = step
        main.post(step)
    }
    private var flick: Runnable? = null
    private var settleFlick: Runnable? = null
}

@androidx.annotation.RequiresApi(24)
class CompassTile : ToolkitTile() {
    override val motion: String get() = "compass"
    override val start: String get() = "toolkit:compass"
    override val trName: String get() = "Pusula"
    override val sensor: Int? get() = Sensor.TYPE_ROTATION_VECTOR
    override fun subtitleFor(values: FloatArray?): String? {
        if (values == null) return null
        val m = FloatArray(9); val o = FloatArray(3)
        SensorManager.getRotationMatrixFromVector(m, values); SensorManager.getOrientation(m, o)
        val deg = (Math.toDegrees(o[0].toDouble()) + 360) % 360
        return "%.0f° %s".format(deg, DIRS[((deg + 22.5) / 45).toInt() % 8])
    }
}
@androidx.annotation.RequiresApi(24)
class LevelTile : ToolkitTile() {
    override val motion: String get() = "level"
    override val start: String get() = "toolkit:level"
    override val trName: String get() = "Su terazisi"
    override val sensor: Int? get() = Sensor.TYPE_ACCELEROMETER
    override fun subtitleFor(values: FloatArray?): String? = values?.let {
        tr("Tilt %.0f°", "Eğim %.0f°").format(Math.toDegrees(Math.atan2(Math.hypot(it[0].toDouble(), it[1].toDouble()), it[2].toDouble())))
    }
}
@androidx.annotation.RequiresApi(24)
class LuxTile : ToolkitTile() {
    override val motion: String get() = "lux"
    override val start: String get() = "toolkit:light"
    override val trName: String get() = "Işık ölçer"
    override val sensor: Int? get() = Sensor.TYPE_LIGHT
    override fun subtitleFor(values: FloatArray?): String? = values?.let { "%.0f lx".format(it[0]) }
}
@androidx.annotation.RequiresApi(24)
class DiceTile : ToolkitTile() {
    override val start: String get() = "toolkit:dice"
    override val trName: String get() = "Zar"
    override fun subtitleFor(values: FloatArray?): String? = prefs.getInt("dice_last", 0).takeIf { it > 0 }?.toString()
    // a tap rolls in the panel; the tile shows the face that came up
    override fun act(): Boolean { prefs.edit().putInt("dice_last", (1..6).random()).apply(); return true }
    override val picture: Int? get() = prefs.getInt("dice_last", 0).takeIf { it in 1..6 }?.let { DICE_FACES[it - 1] }
    // the die tumbles (eight frames, turning and changing face), then settles on the face that came up
    override fun flicker(): List<Int> = DICE_SPIN.toList() + listOfNotNull(picture)
}
@androidx.annotation.RequiresApi(24)
class BottleTile : ToolkitTile() {
    override val start: String get() = "toolkit:bottle"
    override val trName: String get() = "Şişe çevirme"
    // a tap spins in the panel: the tile shows the angle the bottle stops at (0 is up)
    override fun subtitleFor(values: FloatArray?): String? = prefs.getInt("bottle_last", -1).takeIf { it >= 0 }?.let { "$it°" }
    override fun act(): Boolean { prefs.edit().putInt("bottle_last", (0..359).random()).apply(); return true }
    private var spinStep: Runnable? = null
    private val settle = ArrayList<Runnable>()

    private fun frame(angle: Float): android.graphics.Bitmap? {
        val d = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.ic_qs_bottle)?.mutate() ?: return null
        val size = 128
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(bmp)
        cv.rotate(angle, size / 2f, size / 2f)
        d.setBounds(size / 10, size / 10, size - size / 10, size - size / 10)
        d.setTint(android.graphics.Color.WHITE)
        d.draw(cv)
        return bmp
    }

    /** The bottle at rest, pointing where it stopped. */
    private fun showAngle(angle: Int) {
        val bmp = frame(angle.toFloat()) ?: return
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            icon = Icon.createWithBitmap(bmp)
            subtitleCompat = "$angle°"
            updateTile()
        }
    }

    private fun clearPending() {
        spinStep?.let(main::removeCallbacks); spinStep = null
        settle.forEach(main::removeCallbacks); settle.clear()
    }

    override fun onStartListening() {
        super.onStartListening() // paints the manifest icon: the turned bottle goes back on top of it
        val last = prefs.getInt("bottle_last", -1)
        if (spinStep == null && last >= 0) {
            showAngle(last)
            // sent right after the base paint, the turned picture can be merged away: once more a moment later
            Runnable { if (spinStep == null) showAngle(last) }.also { settle += it; main.postDelayed(it, 180L) }
        }
    }

    override fun onStopListening() {
        clearPending()
        super.onStopListening()
    }

    // The tile turns through two revolutions, slowing down, then stays on the saved result. SystemUI shows a tile
    // update only every ~100 ms (faster ones are dropped, the last one too), so the frames are spaced to be seen and
    // the final picture is sent again a little later.
    override fun onClick() {
        clearPending()
        val start = prefs.getInt("bottle_last", -1).takeIf { it >= 0 } ?: 0
        val target = (0..359).random()
        prefs.edit().putInt("bottle_last", target).apply()
        // one turn and a bit, at an even pace a little above what SystemUI shows (~100 ms a frame): about a second, with no slow tail;
        // a frame that came out empty (no tile yet) is sent again on the next step instead of leaving the tile blank
        val frames = 10
        val delta = ((target - start + 540) % 360) - 180
        val travel = 360f + delta
        var i = 0
        val step = object : Runnable {
            override fun run() {
                if (i >= frames) {
                    spinStep = null
                    showAngle(target)
                    for (ms in longArrayOf(150L, 450L)) Runnable { if (spinStep == null) showAngle(target) }.also { settle += it; main.postDelayed(it, ms) }
                    return
                }
                val progress = (i + 1) / frames.toFloat()
                val eased = 1f - (1f - progress) * (1f - progress)
                val tile = qsTile
                val bmp = frame(start + travel * eased)
                if (bmp != null && tile != null) { tile.state = Tile.STATE_ACTIVE; tile.icon = Icon.createWithBitmap(bmp); tile.subtitleCompat = null; tile.updateTile(); i++ }
                else if (tile == null) i++
                main.postDelayed(this, 105L)
            }
        }
        spinStep = step
        main.post(step)
    }
}
private val DICE_FACES = intArrayOf(R.drawable.ic_dice_1, R.drawable.ic_dice_2, R.drawable.ic_dice_3, R.drawable.ic_dice_4, R.drawable.ic_dice_5, R.drawable.ic_dice_6)
private val DICE_SPIN = intArrayOf(R.drawable.ic_dice_spin_0, R.drawable.ic_dice_spin_1, R.drawable.ic_dice_spin_2, R.drawable.ic_dice_spin_3,
    R.drawable.ic_dice_spin_4, R.drawable.ic_dice_spin_5, R.drawable.ic_dice_spin_6, R.drawable.ic_dice_spin_7)
private val COIN_SPIN = intArrayOf(R.drawable.ic_coin_spin_0, R.drawable.ic_coin_spin_1, R.drawable.ic_coin_spin_2, R.drawable.ic_coin_spin_3,
    R.drawable.ic_coin_spin_4, R.drawable.ic_coin_spin_5, R.drawable.ic_coin_spin_6, R.drawable.ic_coin_spin_7)
@androidx.annotation.RequiresApi(24)
class CoinTile : ToolkitTile() {
    override val start: String get() = "toolkit:coin"
    override val trName: String get() = "Yazı tura"
    // stored in English (shared with the Toolkit page): heads is "tura" in Turkish, tails "yazı"
    override fun subtitleFor(values: FloatArray?): String? = prefs.getString("coin_last", null)?.let { tr(it, if (it == "Heads") "Tura" else "Yazı") }
    override fun act(): Boolean { prefs.edit().putString("coin_last", if ((0..1).random() == 0) "Heads" else "Tails").apply(); return true }
    // the side that came up; before the first toss the tile shows heads
    override val picture: Int? get() = if (prefs.getString("coin_last", "Heads") == "Tails") R.drawable.ic_coin_tails else R.drawable.ic_coin_heads
    // the coin turns over (its width goes to the edge and back), then lands on the side that came up
    override fun flicker(): List<Int> = COIN_SPIN.toList() + listOfNotNull(picture)
}
@androidx.annotation.RequiresApi(24)
class ScreenshotTile : ToolkitTile() {
    override val motion: String get() = "shot"
    override val start: String get() = "toolkit:screenshot"
    override val trName: String get() = "Ekran görüntüsü"
    private var failed = false
    // with root/Shizuku the panel closes and the screen is captured; without them the tool opens
    override fun act(): Boolean {
        if (!TileActions.screenshot(this) { ok -> failed = !ok; paint(); if (!ok) openPulse(start) }) { openPulse(start); return false }
        return false
    }
    override fun subtitleFor(values: FloatArray?): String? = if (failed) tr("Failed", "Olmadı") else prefs.getLong("shot_last", 0).takeIf { it > 0 }
        ?.let { android.text.format.DateFormat.getTimeFormat(this).format(Date(it)) }
}
@androidx.annotation.RequiresApi(24)
class SoundModeTile : ToolkitTile() {
    override val motion: String get() = "sound"
    override val start: String get() = "toolkit:vibrate"
    override val trName: String get() = "Ses modu"
    override val refreshMs: Long get() = 1000L // follows the volume keys
    override fun active(): Boolean = getSystemService(AudioManager::class.java).ringerMode == AudioManager.RINGER_MODE_NORMAL
    override fun subtitleFor(values: FloatArray?): String? = when (getSystemService(AudioManager::class.java).ringerMode) {
        AudioManager.RINGER_MODE_NORMAL -> tr("Normal", "Normal"); AudioManager.RINGER_MODE_VIBRATE -> tr("Vibrate", "Titreşim"); else -> tr("Silent", "Sessiz")
    }
    // Normal, Vibrate, Silent in turn; Silent needs Do Not Disturb access, without it the cycle skips Silent, and a refused change opens the tool (it asks for that access)
    override fun act(): Boolean {
        val am = getSystemService(AudioManager::class.java)
        val dnd = getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
        val next = when (am.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> if (dnd) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        return try { am.ringerMode = next; true } catch (e: SecurityException) { openPulse(start); false }
    }
}
@androidx.annotation.RequiresApi(24)
class ClipboardTile : ToolkitTile() {
    override val motion: String get() = "clip"
    override val start: String get() = "toolkit:clipboard"
    override val trName: String get() = "Pano"
    private var text: String? = null
    override fun subtitleFor(values: FloatArray?): String? = text?.replace('\n', ' ')?.take(40)
    // Android hands the clipboard only to the foreground app, so this is mostly null: the tap then opens the tool
    override fun act(): Boolean { text = TileActions.clipboardText(this)?.takeIf { it.isNotBlank() } ?: run { openPulse(start); return false }; return true }
}
@androidx.annotation.RequiresApi(24)
class SensorsOffTile : ToolkitTile() {
    override val motion: String get() = "sensors"
    override val start: String get() = "toolkit:sensors"
    override val trName: String get() = "Sensörler kapalı"
    private var busy = false
    private var off: Boolean? = null // read in the background (dumpsys), so kept here instead of asking on every paint
    override fun active(): Boolean = off == true
    override fun subtitleFor(values: FloatArray?): String? = if (busy) "…" else when (off) { true -> tr("Mic + camera off", "Mikrofon + kamera kapalı"); false -> tr("On", "Açık"); null -> null }
    override fun onStartListening() { super.onStartListening(); TileActions.refreshSensors(this) { off = it ?: off; paint() } }
    override fun act(): Boolean {
        if (busy) return false
        if (!TileActions.toggleSensorsOff(this) { now -> busy = false; off = now ?: off; paint(); if (now == null) openPulse(start) }) { openPulse(start); return false }
        busy = true; return true
    }
}
@androidx.annotation.RequiresApi(24)
class BatteryTile : ToolkitTile() {
    override val motion: String get() = "battery"
    override val start: String get() = "toolkit:battery"
    override val trName: String get() = "Pil"
    override val refreshMs: Long get() = 3000L
    override fun act(): Boolean = true // the reading is the job; a tap refreshes it
    override fun active(): Boolean = batteryIntent()?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)?.let { it != 0 } == true
    override fun subtitleFor(values: FloatArray?): String? = batteryIntent()?.let { i ->
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        "${i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) * 100 / scale}%" + if (active()) tr(" · charging", " · şarjda") else ""
    }
}
@androidx.annotation.RequiresApi(24)
class MemoryTile : ToolkitTile() {
    override val motion: String get() = "memory"
    override val start: String get() = "toolkit:memory"
    override val trName: String get() = "Bellek"
    override val refreshMs: Long get() = 3000L
    override fun act(): Boolean = true // the reading is the job; a tap refreshes it
    override fun subtitleFor(values: FloatArray?): String? {
        val m = ActivityManager.MemoryInfo().also { getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
        return tr("%d%% used", "%%%d dolu").format((m.totalMem - m.availMem) * 100 / m.totalMem)
    }
}
@androidx.annotation.RequiresApi(24)
class TemperatureTile : ToolkitTile() {
    override val motion: String get() = "thermal"
    override val start: String get() = "toolkit:thermal"
    override val trName: String get() = "Sıcaklık"
    override val refreshMs: Long get() = 3000L
    override fun act(): Boolean = true // the reading is the job; a tap refreshes it
    override fun subtitleFor(values: FloatArray?): String? = batteryIntent()?.let { Opt.temp(it.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f) }
}
@androidx.annotation.RequiresApi(24)
class VolumeTile : ToolkitTile() {
    override val motion: String get() = "volume"
    override val start: String get() = "toolkit:volume"
    override val trName: String get() = "Ses düzeyi"
    override val refreshMs: Long get() = 1000L // follows the volume panel and keys
    override fun act(): Boolean { TileActions.volumePanel(this); return true }
    override fun subtitleFor(values: FloatArray?): String? {
        val am = getSystemService(AudioManager::class.java)
        return tr("Media", "Medya") + " ${am.getStreamVolume(AudioManager.STREAM_MUSIC)}/${am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)}"
    }
}
/** A switch tile run through root or Shizuku ([on] / [off] shell lines); without either a tap opens the system page [page]. */
@androidx.annotation.RequiresApi(24)
abstract class ShellSwitchTile : ToolkitTile() {
    abstract fun isOn(): Boolean
    abstract val on: String
    abstract val off: String
    abstract val page: String
    override fun active(): Boolean = runCatching { isOn() }.getOrDefault(false)
    override fun subtitleFor(values: FloatArray?): String? = if (active()) tr("On", "Açık") else tr("Off", "Kapalı")
    override fun act(): Boolean {
        val want = !active()
        Thread {
            if (com.umutk.pulse.extras.blackout.Privilege.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) com.umutk.pulse.extras.blackout.Privilege.detect()
            val ok = com.umutk.pulse.extras.blackout.Privilege.run(if (want) on else off).code == 0
            main.post { if (ok) { paint(); main.postDelayed({ paint() }, 700L) } else openSystem() }
        }.start()
        return true
    }
    private fun openSystem() {
        val i = Intent(page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, page.hashCode(), i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        else @Suppress("DEPRECATION") startActivityAndCollapse(i)
    }
}
@androidx.annotation.RequiresApi(24)
class MobileDataTile : ShellSwitchTile() {
    override val trName: String get() = "Mobil veri"
    override fun isOn() = android.provider.Settings.Global.getInt(contentResolver, "mobile_data", 0) == 1
    override val on = "svc data enable"; override val off = "svc data disable"
    override val page = android.provider.Settings.ACTION_DATA_ROAMING_SETTINGS
}
@androidx.annotation.RequiresApi(24)
class BluetoothTile : ShellSwitchTile() {
    override val trName: String get() = "Bluetooth"
    override fun isOn() = (getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager).adapter?.isEnabled == true
    override val on = "svc bluetooth enable || cmd bluetooth_manager enable"; override val off = "svc bluetooth disable || cmd bluetooth_manager disable"
    override val page = android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
}
@androidx.annotation.RequiresApi(24)
class LocationTile : ShellSwitchTile() {
    override val trName: String get() = "Konum"
    override fun isOn() = android.provider.Settings.Secure.getInt(contentResolver, android.provider.Settings.Secure.LOCATION_MODE, 0) != 0
    override val on = "cmd location set-location-enabled true || settings put secure location_mode 3"
    override val off = "cmd location set-location-enabled false || settings put secure location_mode 0"
    override val page = android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS
}
/** Timer tile: while a timer runs, its remaining time is the subtitle and the icon turns to an hourglass. The Toolkit timer writes its end time (ms) to prefs "timer", key "end". A tap opens the timer. */
@androidx.annotation.RequiresApi(24)
class TimerTile : ToolkitTile() {
    override val motion: String get() = "timer"
    override val start: String get() = "toolkit:timer"
    override val trName: String get() = "Zamanlayıcı"
    override val refreshMs: Long get() = 1000L
    private fun remainingMs(): Long = getSharedPreferences("timer", Context.MODE_PRIVATE).getLong("end", 0L) - System.currentTimeMillis()
    override fun active(): Boolean = remainingMs() > 0
    override val picture: Int? get() = if (active()) R.drawable.qs_hourglass else R.drawable.ic_qs_timer
    override fun subtitleFor(values: FloatArray?): String? = remainingMs().takeIf { it > 0 }?.let { ms ->
        val s = (ms + 999) / 1000 // round up, so the last second shows 00:01
        "%02d:%02d".format(s / 60, s % 60)
    }
}
@androidx.annotation.RequiresApi(24)
class CalculatorTile : ToolkitTile() { override val motion: String get() = "calc"; override val start: String get() = "calculator"; override val trName: String get() = "Hesap makinesi" }
/** Network type tile (5G only, LTE only ...): a tap switches to the next mode picked in the Toolkit, as root; without root it opens the screen. */
@androidx.annotation.RequiresApi(24)
class NetModeTile : ToolkitTile() {
    override val motion: String get() = "net"
    override val start: String get() = "toolkit:globe"
    override val trName: String get() = "Ağ türü"
    override val refreshMs: Long get() = 3000L
    private var busy = false
    override fun subtitleFor(values: FloatArray?): String? = if (busy) "…" else com.umutk.pulse.features.NetMode.current(this)?.let { com.umutk.pulse.features.NetMode.label(it) }
    override fun active(): Boolean = com.umutk.pulse.features.NetMode.current(this) in setOf(23, 24)
    override fun act(): Boolean {
        if (busy) return false
        if (Shell.root != true) { openPulse(start); return false }
        busy = true
        com.umutk.pulse.features.NetMode.apply(this, com.umutk.pulse.features.NetMode.next(this)) { ok -> busy = false; paint(); if (!ok) openPulse(start) }
        return true
    }
}
/** Big text: opens the tool that shows a line in letters as big as the screen allows (the first tool with the "document" picture is Big text). */
@androidx.annotation.RequiresApi(24)
class BigTextTile : ToolkitTile() { override val motion: String get() = "pop"; override val start: String get() = "toolkit:document"; override val trName: String get() = "Büyük yazı" }
@androidx.annotation.RequiresApi(24)
class FinderTile : ToolkitTile() { override val motion: String get() = "find"; override val start: String get() = "toolkit:search"; override val trName: String get() = "Bulucu" }
@androidx.annotation.RequiresApi(24)
class DinkTile : ToolkitTile() { override val motion: String get() = "dink"; override val start: String get() = "toolkit:dink"; override val trName: String get() = "Dink" }
@androidx.annotation.RequiresApi(24)
class ScaleTile : ToolkitTile() {
    override val motion: String get() = "scale"
    override val start: String get() = "toolkit:scale"
    override val trName: String get() = "Ekran ölçeği"
    override fun subtitleFor(values: FloatArray?): String? = tr("Text ", "Yazı ") + TileActions.scaleLabel(this)
    // the next font size step (as TileActions.scaleNext), but with a callback: through the shell the answer comes later
    override fun act(): Boolean {
        val cur = TileActions.fontScale(this)
        val next = TileActions.scales.firstOrNull { it > cur + .01f } ?: TileActions.scales[0]
        if (!TileActions.setFontScale(this, next) { ok -> paint(); if (!ok) openPulse(start) }) { openPulse(start); return false }
        return true
    }
}
@androidx.annotation.RequiresApi(24)
class RotationTile : ToolkitTile() {
    override val motion: String get() = "rotate"
    override val start: String get() = "toolkit:rotate"
    override val trName: String get() = "Ekran yönü"
    // taps go Off → 90° → 180° → 270° → Off …: Off gives the system's own setting back (auto-rotate on again if it was on);
    // an angle keeps the system's setting aside and locks the screen there
    private val order = intArrayOf(-1, 1, 2, 3)
    private var steps = 0
    private var baseIdx = 0
    private fun target() = order[(baseIdx + steps) % order.size]
    private val apply = Runnable {
        val t = target(); steps = 0
        if (t == TileActions.turned(this)) paint()
        else if (t < 0) TileActions.turnOff(this) { paint() } else TileActions.turnTo(this, t) { paint() }
    }
    private fun label(r: Int) = if (r < 0) tr("Off", "Kapalı") else TileActions.rotationLabel(r)
    override fun subtitleFor(values: FloatArray?): String? =
        label(if (steps > 0) target() else TileActions.turned(this))
    // lit only while the screen is turned to 90°, 180° or 270°
    override fun active(): Boolean = (if (steps > 0) target() else TileActions.turned(this)) in 1..3
    override val picture: Int? get() = null
    override fun act(): Boolean {
        if (steps == 0) baseIdx = order.indexOf(TileActions.turned(this)).coerceAtLeast(0)
        steps++
        prefs.edit().putLong("rot_tap", System.currentTimeMillis()).apply()
        main.removeCallbacks(apply); main.postDelayed(apply, 250)
        val t = target()
        qsTile?.apply {
            state = if (t in 1..3) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            // the tile's own picture stays upright: a turned copy looked broken in the panel
            icon = android.graphics.drawable.Icon.createWithResource(this@RotationTile, R.drawable.ic_qs_rotate)
            subtitleCompat = label(t)
            updateTile()
        }
        return true
    }
    /** The tile's own picture turned to [deg], so each tap visibly turns the phone. */
    private fun turned(deg: Float): android.graphics.Bitmap {
        val d = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.ic_qs_rotate)!!
        val sz = 96
        val b = android.graphics.Bitmap.createBitmap(sz, sz, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        c.rotate(deg, sz / 2f, sz / 2f); d.setBounds(0, 0, sz, sz); d.draw(c)
        return b
    }
}
@androidx.annotation.RequiresApi(24)
class TouchesTile : ToolkitTile() {
    override val motion: String get() = "touch"
    override val start: String get() = "toolkit:touch"
    override val trName: String get() = "Dokunma noktaları"
    override fun active(): Boolean = TileActions.flagOn(this, "show_touches")
    override fun act(): Boolean {
        if (!TileActions.toggleFlag(this, "show_touches") { ok -> paint(); if (!ok) openPulse(start) }) { openPulse(start); return false }
        return true
    }
}
@androidx.annotation.RequiresApi(24)
class PointerTile : ToolkitTile() {
    override val motion: String get() = "pointer"
    override val start: String get() = "toolkit:pointer"
    override val trName: String get() = "Dokunma çizgileri"
    override fun active(): Boolean = TileActions.flagOn(this, "pointer_location")
    override fun act(): Boolean {
        if (!TileActions.toggleFlag(this, "pointer_location") { ok -> paint(); if (!ok) openPulse(start) }) { openPulse(start); return false }
        return true
    }
}
@androidx.annotation.RequiresApi(24)
class MotionCueTile : ToolkitTile() {
    override val motion: String get() = "pulse" // its own round icon, pulsing (the drawing of a phone with dots is gone)
    override val start: String get() = "toolkit:motion"
    override val trName: String get() = "Hareket noktaları"
    override fun active(): Boolean = MotionCueService.running
    override fun act(): Boolean { if (!MotionCueService.toggle(this)) { openPulse(start); return false }; main.postDelayed({ paint() }, 300); collapsePanel(); return true }
}
@androidx.annotation.RequiresApi(24)
class PowerMenuTile : ToolkitTile() {
    override val motion: String get() = "power"
    override val start: String get() = "toolkit:power"
    override val trName: String get() = "Güç menüsü"
    override fun act(): Boolean { if (!TileActions.powerMenu()) openPulse(start); return false }
}
/** Quick Settings tile "last played": shows the last track or mix ([QuickTileContract]); a tap resumes it through MainActivity. */
@androidx.annotation.RequiresApi(24)
class LastPlayedTile : TileService() {
    override fun onStartListening() { Opt.load(this); paint() }
    private fun paint() {
        val last = com.umutk.pulse.extras.watchdog.QuickTileContract.load(this)
        qsTile?.apply {
            label = com.umutk.pulse.extras.watchdog.QuickTileContract.label(this@LastPlayedTile)
            state = if (last != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            subtitleCompat = last?.let { if (it.kind == com.umutk.pulse.extras.watchdog.QuickTileContract.Kind.MIX) tr("Mix", "Karışım") else tr("Track", "Parça") }
            updateTile()
        }
    }
    override fun onClick() { try { click0() } finally { com.umutk.pulse.features.TilePop.play(this) } }
    private fun click0() {
        val i = com.umutk.pulse.extras.watchdog.QuickTileContract.resumeIntent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        else @Suppress("DEPRECATION") startActivityAndCollapse(i)
    }
}

/** The system power menu: through the App lock accessibility service when it runs, otherwise a long power-key press with root/Shizuku. */
object PowerMenu {
    fun show(): Boolean {
        com.umutk.pulse.applock.LockService.instance?.let { if (it.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)) return true }
        if (Shell.root != true && !Shell.shizukuOk()) return false
        Thread { Shell.run("cmd statusbar collapse; input keyevent --longpress 26") }.start()
        return true
    }
}

/** Quick Settings tile that toggles the torch; the tile follows the torch, also when another app or the system changes it. */
@androidx.annotation.RequiresApi(24)
class FlashlightTile : TileService() {
    private val cm by lazy { getSystemService(CameraManager::class.java) }
    private val camId: String? by lazy {
        try { cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } }
        catch (e: CameraAccessException) { null }
    }
    private var torchOn = false
    private var busy = false // the camera is in use by another app: the torch cannot be switched now
    private val torch = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) { if (cameraId == camId) { torchOn = enabled; busy = false; paint() } }
        override fun onTorchModeUnavailable(cameraId: String) { if (cameraId == camId) { busy = true; paint() } }
    }
    private val blinkWatch = { paint() }
    override fun onStartListening() { Opt.load(this); cm.registerTorchCallback(torch, null); com.umutk.pulse.features.TorchModes.listen(blinkWatch); paint() }
    override fun onStopListening() { cm.unregisterTorchCallback(torch); com.umutk.pulse.features.TorchModes.unlisten(blinkWatch) }
    private fun paint() {
        val mode = com.umutk.pulse.features.TorchModes.mode(this)
        val blinking = com.umutk.pulse.features.TorchModes.blinking != null
        val on = torchOn || blinking
        qsTile?.apply {
            label = tr("Flashlight", "El feneri")
            // the screen light needs no flash: the tile stays usable on a phone without one
            state = if (camId == null && mode != "screen") Tile.STATE_UNAVAILABLE else if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            subtitleCompat = when {
                camId == null && mode != "screen" -> tr("No flash", "Flaş yok")
                busy -> tr("Camera in use", "Kamera kullanımda")
                mode != "torch" -> com.umutk.pulse.features.TorchModes.label(mode) + (if (on) " · " + tr("On", "Açık") else "")
                torchOn -> tr("On", "Açık")
                else -> tr("Off", "Kapalı")
            }
            icon = Icon.createWithResource(this@FlashlightTile, if (on) R.drawable.ic_qs_flashlight else R.drawable.qs_flashlight_off)
            updateTile()
        }
    }
    override fun onClick() { try { click0() } finally { com.umutk.pulse.features.TilePop.play(this) } }
    private fun click0() {
        val modes = com.umutk.pulse.features.TorchModes
        val mode = modes.mode(this)
        // a blink is running: a tap stops it, whatever the mode
        if (modes.blinking != null) { modes.stop(this); paint(); return }
        when (mode) {
            "screen" -> {
                val i = Intent(this, com.umutk.pulse.features.ScreenLightActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 7301, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                else @Suppress("DEPRECATION") startActivityAndCollapse(i)
            }
            "sos", "strobe" -> { if (camId == null) return; if (torchOn) runCatching { cm.setTorchMode(camId!!, false) }; modes.start(this, mode); paint() }
            else -> {
                val id = camId ?: return
                try { cm.setTorchMode(id, !torchOn) } catch (e: Exception) { busy = true; paint() }
            }
        }
    }
}
