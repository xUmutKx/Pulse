package com.umutk.pulse.features

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.PathParser
import com.umutk.pulse.FluentPaths
import com.umutk.pulse.R
import com.umutk.pulse.tr
import java.util.Date
import java.util.Locale

/** Screen cover: a black overlay over the whole screen, status and navigation bars included. Double-tap closes it.
 *  The clock, date, battery and own text stay visible when CoverStore allows; a swipe down from the top edge closes it and pulls the quick settings panel down.
 *  A long press starts a marching-ants selection: the dragged rectangle becomes an open window (a hole) in the cover, and touches there reach the app below.
 *  The cover is built from up to four black bands around the hole (one band when there is none), so the hole is not covered by any window of Pulse;
 *  every band draws its own part of one shared, detached content view (clock, date, battery, text).
 *  With a hole, a double-tap anywhere closes the hole (and a long press with no rectangle dragged); without one, a double-tap closes the cover.
 *  Used instead of AOD (CoverStore.aod), it opens when the screen goes off, wakes the screen dimmed and moves its clock a little every minute. */
class CoverService : Service() {
    private var wm: WindowManager? = null
    private var content: FrameLayout? = null
    private var column: LinearLayout? = null
    private val bands = ArrayList<View>()
    private var select: SelectView? = null
    private var clock: TextView? = null
    private var date: TextView? = null
    private var battery: TextView? = null
    private var style = "light"
    private var aod = false
    private var layerType = 0
    private var baseFlags = 0
    private var br = -1
    private var sw = 0; private var sh = 0
    /** The open window in screen pixels; null = closed everywhere. */
    private var hole: Rect? = null
    private val timeFormat by lazy { android.text.format.DateFormat.getTimeFormat(this) }
    private val datePattern by lazy { android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEE d MMMM") }
    private val main = Handler(Looper.getMainLooper())
    private val dp get() = resources.displayMetrics.density
    private val tick = object : Runnable {
        override fun run() {
            val now = Date()
            clock?.text = if (style == "stacked") android.text.format.DateFormat.format(if (android.text.format.DateFormat.is24HourFormat(this@CoverService)) "HH\nmm" else "hh\nmm", now) else timeFormat.format(now)
            date?.text = android.text.format.DateFormat.format(datePattern, now)
            battery?.text = batteryText()
            // as an always-on display the block moves a few pixels every minute, so nothing stays lit on the same pixels for hours
            if (aod) column?.let { c -> val r = 10 * dp; c.translationX = (Math.random().toFloat() * 2 - 1) * r; c.translationY = (Math.random().toFloat() * 2 - 1) * r }
            layoutContent()
            main.postDelayed(this, 60_000L - System.currentTimeMillis() % 60_000L) // wakes at the next minute
        }
    }
    // a downward fling that starts on the top edge is the way back to the status bar and quick settings
    private val gestures by lazy {
        GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (e1 == null || vy <= 0f || e1.rawY > topZone() || e2.rawY <= e1.rawY) return false
                openQuickPanel()
                return true
            }
        })
    }

    // Taps, the long press and the selection drag, all in screen coordinates (each band is a window of its own).
    // Two short taps within 600 ms close the cover, or only the hole when they land on its frame.
    private var downAt = 0L; private var downX = 0f; private var downY = 0f; private var lastTapAt = 0L; private var moved = false
    private var selecting = false
    private val longPress = Runnable { if (!moved) startSelection(downX, downY) }
    private fun onTouch(ev: MotionEvent) {
        val slop = 24f * dp
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downAt = ev.eventTime; downX = ev.rawX; downY = ev.rawY; moved = false
                main.removeCallbacks(longPress); main.postDelayed(longPress, android.view.ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> {
                if (kotlin.math.hypot(ev.rawX - downX, ev.rawY - downY) > slop) { moved = true; if (!selecting) main.removeCallbacks(longPress) }
                if (selecting) select?.drag(downX, downY, ev.rawX, ev.rawY)
            }
            MotionEvent.ACTION_UP -> {
                main.removeCallbacks(longPress)
                if (selecting) { endSelection(ev.rawX, ev.rawY); lastTapAt = 0L; return }
                if (ev.eventTime - downAt < 350 && !moved) {
                    if (ev.eventTime - lastTapAt < 600) { lastTapAt = 0L; doubleTap(ev.rawX, ev.rawY) } else lastTapAt = ev.eventTime
                } else lastTapAt = 0L
            }
            MotionEvent.ACTION_CANCEL -> { main.removeCallbacks(longPress); if (selecting) cancelSelection() }
        }
    }

    private fun doubleTap(x: Float, y: Float) {
        // with an open window, a double tap anywhere on the cover closes the window first (back to the plain cover); the next one closes the cover
        if (hole != null) { hole = null; rebuild(); return }
        stopSelf()
    }

    private fun startSelection(x: Float, y: Float) {
        if (selecting) return
        selecting = true
        performHapticFeedbackCompat()
        val s = SelectView(this)
        // drawn over the bands while the rectangle is dragged; it takes no touches, the band that got the press keeps the whole gesture
        runCatching { wm?.addView(s, params(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            baseFlags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT)) }
        s.drag(x, y, x, y)
        select = s
    }

    private fun endSelection(x: Float, y: Float) {
        val r = Rect(minOf(downX, x).toInt(), minOf(downY, y).toInt(), maxOf(downX, x).toInt(), maxOf(downY, y).toInt())
        cancelSelection()
        if (r.width() >= 48 * dp && r.height() >= 48 * dp) { r.intersect(0, 0, sw, sh); hole = r; rebuild() }
        // a press held by mistake (no rectangle dragged out): the plain cover, no window
        else if (hole != null) { hole = null; rebuild() }
    }

    private fun cancelSelection() {
        selecting = false
        select?.let { s -> s.stop(); runCatching { wm?.removeViewImmediate(s) } }
        select = null
    }

    private fun performHapticFeedbackCompat() {
        runCatching { bands.firstOrNull()?.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS) }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(CH, com.umutk.pulse.tr("Screen cover", "Ekran örtüsü"), NotificationManager.IMPORTANCE_MIN)) else Unit
        val n = NotificationCompat.Builder(this, CH).setSmallIcon(R.drawable.ic_qs_pulse).setContentTitle("Pulse")
            .setContentText(tr("Screen cover is on", "Ekran kapağı açık")).setOngoing(true).build()
        // startForeground first: the service was started as a foreground service and must not stop without it
        if (Build.VERSION.SDK_INT >= 34) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(ID, n)
        // the accessibility service, when it is on, draws the cover above everything (bars, keyboard, other overlays); otherwise the overlay permission is needed
        val acc = CoverAccessibilityService.instance
        if (acc == null && !com.umutk.pulse.Compat.canOverlay(this)) { stopSelf(); return }
        // drawn through the accessibility layer, the cover needs no notification: the accessibility service keeps the process alive, so the foreground
        // notification is taken away at once (it only had to be posted because the service was started as a foreground service)
        if (acc != null) runCatching { if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true) }

        wm = (acc ?: this).getSystemService(WindowManager::class.java)
        layerType = if (acc != null) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        @Suppress("DEPRECATION")
        baseFlags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or   // AOD-like: the screen stays on while the cover is up
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        val b = if (android.os.Build.VERSION.SDK_INT >= 30) wm!!.currentWindowMetrics.bounds else resources.displayMetrics.let { Rect(0, 0, it.widthPixels, it.heightPixels) }
        sw = b.width(); sh = b.height()
        buildContent()
        CoverStore.hole(this)?.let { h -> hole = Rect(h[0] * sw / 100, h[1] * sh / 100, h[2] * sw / 100, h[3] * sh / 100) }
        running = true
        refreshTile()
        rebuild()
        tick.run()
    }

    /** The clock block, never attached to a window: the bands draw it, each its own part. */
    private fun buildContent() {
        val v = FrameLayout(this)
        v.setBackgroundColor(Color.BLACK)
        // the centred items stack in one column: clock, date, battery, own text
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        fun line(sp: Float) = TextView(this).apply { setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); gravity = Gravity.CENTER }
        if (CoverStore.clock(this)) {
            // the design picked in the settings (the previews there use the same faces)
            style = CoverStore.style(this)
            clock = when (style) {
                "bold" -> line(80f).apply { typeface = Typeface.create("sans-serif-black", Typeface.NORMAL) }
                "digital" -> line(64f).apply { typeface = Typeface.MONOSPACE }
                "serif" -> line(72f).apply { typeface = Typeface.SERIF }
                "stacked" -> line(96f).apply { typeface = Typeface.create("sans-serif-light", Typeface.NORMAL); setLineSpacing(0f, .9f) }
                "small" -> line(40f)
                else -> line(72f).apply { typeface = Typeface.create("sans-serif-light", Typeface.NORMAL) }
            }
            // a 12-hour time with AM/PM must not wrap into two lines: one line, shrinking to fit the screen width
            if (style != "stacked") clock?.let { c ->
                c.maxLines = 1; c.setHorizontallyScrolling(false)
                val w = resources.displayMetrics.widthPixels - 2 * (40 * dp).toInt()
                c.layoutParams = LinearLayout.LayoutParams(w, LinearLayout.LayoutParams.WRAP_CONTENT)
                androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(c, 20, when (style) { "bold" -> 80; "digital" -> 64; "small" -> 40; else -> 72 }, 2, TypedValue.COMPLEX_UNIT_SP)
            }
            col.addView(clock)
        }
        if (CoverStore.date(this)) { date = line(18f); col.addView(date) }
        if (CoverStore.battery(this)) { battery = line(16f); col.addView(battery) }
        CoverStore.text(this).takeIf { it.isNotBlank() }?.let { col.addView(line(16f).apply { text = it }) }
        // the block sits where the settings put it: 3 x 3 spots, rows top / middle / bottom, columns left / centre / right
        val pos = CoverStore.pos(this)
        val gv = (when (pos / 3) { 0 -> Gravity.TOP; 2 -> Gravity.BOTTOM; else -> Gravity.CENTER_VERTICAL }) or (when (pos % 3) { 0 -> Gravity.START; 2 -> Gravity.END; else -> Gravity.CENTER_HORIZONTAL })
        col.gravity = when (pos % 3) { 0 -> Gravity.START; 2 -> Gravity.END; else -> Gravity.CENTER_HORIZONTAL }
        val m = (40 * dp).toInt()
        if (col.childCount > 0) v.addView(col, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, gv).apply { setMargins(m, m * 2, m, m * 2) })
        content = v; column = col
        layoutContent()
    }

    private fun layoutContent() {
        val v = content ?: return
        v.measure(View.MeasureSpec.makeMeasureSpec(sw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(sh, View.MeasureSpec.EXACTLY))
        v.layout(0, 0, sw, sh)
        bands.forEach { it.invalidate() }
    }

    private fun params(w: Int, h: Int, f: Int, fmt: Int) = WindowManager.LayoutParams(w, h, layerType, f, fmt).apply {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        if (br > 0) screenBrightness = br / 100f
    }

    /** Puts the bands up again around the current hole: one full-screen band without a hole, up to four around it. */
    private fun rebuild() {
        bands.forEach { runCatching { wm?.removeViewImmediate(it) } }; bands.clear()
        br = CoverStore.bright(this).let { if (aod && it < 0) 10 else it }
        val h = hole
        // touches inside the hole reach the apps below: no window of Pulse lies over it
        val flags = baseFlags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        fun band(x: Int, y: Int, w: Int, hh: Int) {
            if (w <= 0 || hh <= 0) return
            val band = BandView(this, x, y)
            val ok = runCatching { wm?.addView(band, params(w, hh, flags, PixelFormat.OPAQUE).apply { gravity = Gravity.TOP or Gravity.START; this.x = x; this.y = y }) }.isSuccess
            if (ok) bands.add(band)
        }
        if (h == null) band(0, 0, sw, sh)
        else { band(0, 0, sw, h.top); band(0, h.bottom, sw, sh - h.bottom); band(0, h.top, h.left, h.height()); band(h.right, h.top, sw - h.right, h.height()) }
        if (bands.isEmpty() && h != null) { hole = null; band(0, 0, sw, sh) }
    }

    /** One black band of the cover at (ox, oy) on the screen: it draws its part of the shared content and the hole's frame. */
    private inner class BandView(c: Context, private val ox: Int, private val oy: Int) : View(c) {
        private val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFFFFF; style = Paint.Style.STROKE; strokeWidth = 1.5f * dp
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(6 * dp, 6 * dp), 0f) }
        override fun onDraw(canvas: Canvas) {
            canvas.drawColor(Color.BLACK)
            canvas.save(); canvas.translate(-ox.toFloat(), -oy.toFloat())
            content?.draw(canvas)
            hole?.let { h -> val o = 2 * dp; canvas.drawRect(h.left - o, h.top - o, h.right + o, h.bottom + o, frame) }
            canvas.restore()
        }
        override fun dispatchTouchEvent(ev: MotionEvent): Boolean { if (!selecting) gestures.onTouchEvent(ev); onTouch(ev); return true }
    }

    /** The marching-ants rectangle shown while a hole is being dragged out. */
    private inner class SelectView(c: Context) : View(c) {
        private val r = android.graphics.RectF()
        private var phase = 0f
        private val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 2 * dp }
        private val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 2 * dp }
        private val march = object : Runnable { override fun run() { phase = (phase + 2 * dp) % (16 * dp); invalidate(); main.postDelayed(this, 60) } }
        init { main.post(march) }
        fun stop() = main.removeCallbacks(march)
        fun drag(x0: Float, y0: Float, x1: Float, y1: Float) { r.set(minOf(x0, x1), minOf(y0, y1), maxOf(x0, x1), maxOf(y0, y1)); invalidate() }
        override fun onDraw(canvas: Canvas) {
            val on = 8 * dp
            white.pathEffect = android.graphics.DashPathEffect(floatArrayOf(on, on), phase)
            black.pathEffect = android.graphics.DashPathEffect(floatArrayOf(on, on), phase + on)
            val loc = IntArray(2); getLocationOnScreen(loc)
            canvas.save(); canvas.translate(-loc[0].toFloat(), -loc[1].toFloat())
            canvas.drawRect(r, black); canvas.drawRect(r, white)
            canvas.restore()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // started by the screen going off: an always-on display, dimmed, its clock moving a little every minute
        if (intent?.getBooleanExtra("aod", false) == true && !aod) { aod = true; aodRunning = true; rebuild(); main.removeCallbacks(tick); tick.run() }
        // a cover must not come back on its own after the process was killed
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        aodRunning = false
        refreshTile()
        main.removeCallbacks(tick); main.removeCallbacks(longPress)
        cancelSelection()
        bands.forEach { b -> runCatching { wm?.removeViewImmediate(b) } }; bands.clear()
        content = null; column = null
        super.onDestroy()
    }

    /** Closed from the cover itself (double tap): the quick settings tile re-reads the state instead of staying lit. */
    private fun refreshTile() {
        if (android.os.Build.VERSION.SDK_INT >= 24) runCatching { android.service.quicksettings.TileService.requestListeningState(this, ComponentName(this, CoverTile::class.java)) }
    }

    private fun statusBarHeight(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else 0
    }

    /** The strip at the top where a swipe down counts as "pull the panel": the status bar, at least 24dp. */
    private fun topZone() = maxOf(statusBarHeight().toFloat(), 24 * dp)

    private fun batteryText(): String {
        val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return ""
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1); val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        return if (level < 0 || scale <= 0) "" else "${level * 100 / scale}%"
    }

    /** Closes the cover, then pulls the quick settings panel down. The pull runs as root (`cmd statusbar`); without root the cover only closes. */
    private fun openQuickPanel() {
        stopSelf()
        // shortcut: root shell call, no check for the panel actually opening; the cover closes either way, upgrade to StatusBarManager when the platform grants it
        main.postDelayed({ Thread { runCatching { if (com.umutk.pulse.BuildConfig.ROOT_ALLOWED) Runtime.getRuntime().exec(arrayOf("su", "-c", "cmd statusbar expand-settings")).waitFor() } }.start() }, 300L)
    }

    /** Closes the cover, then opens notification history through its launcher alias (ExtraToolActivity.routeOf maps it to "notifhist"). */
    private fun openNotifHist() {
        // the line icon's alias, or its glass twin when the home-screen icons are glass (only the one that is switched on can be started)
        for (n in listOf("com.umutk.pulse.NotifHistLauncher", "com.umutk.pulse.GlassNotifHistLauncher"))
            if (runCatching { startActivity(Intent().setComponent(ComponentName(this, n)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) break
        stopSelf()
    }

    companion object {
        const val CH = "pulse_cover"; const val ID = 2010
        /** True while the cover is on screen; the tile reads it. */
        @Volatile var running = false
        /** True while the cover was opened by the screen going off (the always-on use). */
        @Volatile var aodRunning = false
        fun start(c: Context) = ContextCompat.startForegroundService(c, Intent(c, CoverService::class.java))
        fun stop(c: Context) { c.stopService(Intent(c, CoverService::class.java)) }

        /** The screen went off. With the always-on option on, the cover opens and the screen comes back on, dimmed; when a cover was already up
         *  (a second press of the power key), it closes and the screen stays off. */
        fun onScreenOff(c: Context) {
            if (!CoverStore.aod(c)) return
            if (running) { stop(c); return }
            if (StandBy.showing) return
            aodRunning = true
            runCatching { ContextCompat.startForegroundService(c, Intent(c, CoverService::class.java).putExtra("aod", true)) }
            // the window's own "turn the screen on" flag does not work for every overlay layer: a short wake lock wakes the screen as well
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching {
                    val pm = c.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                    @Suppress("DEPRECATION")
                    pm.newWakeLock(android.os.PowerManager.SCREEN_DIM_WAKE_LOCK or android.os.PowerManager.ACQUIRE_CAUSES_WAKEUP, "pulse:cover").acquire(3000L)
                }
            }, 400L)
        }
    }
}

/** The notification bell, drawn from the same Fluent outline the Notifications page uses. */
private class BellView(c: Context) : View(c) {
    private val path = Path().apply { FluentPaths.map.getValue("notifications").forEach { d -> PathParser.createPathFromPathData(d)?.let { addPath(it) } } }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    override fun onDraw(canvas: Canvas) { canvas.scale(width / 24f, height / 24f); canvas.drawPath(path, paint) }
}


/**
 * Lets the screen cover draw as an accessibility overlay, the topmost layer there is: above the status and navigation bars, the keyboard and other overlays.
 * It reads nothing: no events, no window content. The cover uses it while this service is switched on in Accessibility settings.
 */
class CoverAccessibilityService : android.accessibilityservice.AccessibilityService() {
    // the automatic trigger of the advanced cover: this service stays alive, so it can watch the charger and the screen's direction
    private val power = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            // the launcher (another process) asks for a system action: lock the screen, open the notification shade
            if (i.action == "com.umutk.pulse.action.GLOBAL") { performGlobalAction(i.getIntExtra("g", 0)); return }
            // widgets on the lock screen: up when the screen comes on locked, away on unlock or screen off
            runCatching { LockWidgets.onEvent(this@CoverAccessibilityService, i.action) }
            if (i.action == Intent.ACTION_USER_PRESENT) return
            // the screen went off: the cover can stand in for the always-on display
            if (i.action == Intent.ACTION_SCREEN_OFF) { tick.removeCallbacks(idleCheck); CoverService.onScreenOff(this@CoverAccessibilityService); com.umutk.pulse.extras.launcher.PcMode.onScreenOff(this@CoverAccessibilityService); return }
            // the idle count only runs while the screen is on: with it off the service does not wake the phone every few seconds
            if (i.action == Intent.ACTION_SCREEN_ON) { tick.removeCallbacks(idleCheck); tick.postDelayed(idleCheck, 3000); applyFilters(force = true) }
            if (i.action == Intent.ACTION_SCREEN_ON) { com.umutk.pulse.extras.lyrics.LockLyricsOverlay.screenOnAt = android.os.SystemClock.elapsedRealtime(); com.umutk.pulse.extras.lyrics.LockLyricsOverlay.suppressed = false; lastTouch = android.os.SystemClock.uptimeMillis(); lastTrigger = false }
            autoCheck()
            // the charger plugged in: the animation of the cover's setting plays over everything (the cover, if it starts, is under it); with the screen off it waits for the screen
            val now = android.os.SystemClock.uptimeMillis()
            if (i.action == Intent.ACTION_POWER_CONNECTED) {
                // with the screen on it only plays when the setting asks for it; with the screen off it waits for the screen
                if ((getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).isInteractive) { if (StandByPrefs.chargeScreenOn(this@CoverAccessibilityService)) ChargeAnim.show(this@CoverAccessibilityService) } else {
                    // the screen off: most phones do not wake for a charger, so the screen is woken here and the animation plays when it is on
                    chargeAt = now
                    if (StandByPrefs.chargeAnimOn(this@CoverAccessibilityService)) runCatching {
                        @Suppress("DEPRECATION")
                        (getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).newWakeLock(android.os.PowerManager.SCREEN_DIM_WAKE_LOCK or android.os.PowerManager.ACQUIRE_CAUSES_WAKEUP, "pulse:charge").acquire(5000L)
                    }
                }
            } else if (i.action == Intent.ACTION_SCREEN_ON && chargeAt != 0L) {
                if (now - chargeAt < 30_000L) ChargeAnim.show(this@CoverAccessibilityService)
                chargeAt = 0L
            }
        }
    }

    // the idle trigger: a touch anywhere (the system tells this service when a touch starts and ends) restarts the count
    @Volatile private var lastTouch = android.os.SystemClock.uptimeMillis()
    @Volatile private var chargeAt = 0L
    private val tick = android.os.Handler(android.os.Looper.getMainLooper())
    private val idleCheck = object : Runnable {
        override fun run() {
            val now = android.os.SystemClock.uptimeMillis()
            val sec = StandByPrefs.idleSec(this@CoverAccessibilityService)
            touchEvents(sec > 0)
            applyFilters()
            if (StandBy.showing) lastTouch = now
            else if (sec > 0 && now - lastTouch >= sec * 1000L) {
                val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                val km = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
                if (pm.isInteractive && !km.isKeyguardLocked) StandBy.show(this@CoverAccessibilityService)
                lastTouch = now
            }
            // the charger and the turn are looked at every few seconds too: a broadcast alone missed a phone that was laid down sideways after it was plugged in
            val on = runCatching { (getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).isInteractive }.getOrDefault(true)
            if (!on) return
            runCatching { autoCheck() }
            // nothing to watch (no idle time, no charger trigger): look again only once a minute, a setting turned on is seen within it
            tick.postDelayed(this, if (sec > 0 || StandByPrefs.autoCharge(this@CoverAccessibilityService)) 3000L else 60_000L)
        }
    }

    /**
     * What else the service hears is set from what is switched on, looked at again once a minute: the focus changes of every app only with the lock screen lyrics
     * (a text field takes them down), the keys of a physical keyboard only while Pulse's Windows launcher is the home screen (Win key, Alt+Tab).
     * Both came all day from every app with neither in use.
     */
    private var filtersAt = 0L
    private fun applyFilters(force: Boolean = false) {
        val now = android.os.SystemClock.uptimeMillis()
        if (!force && now - filtersAt < 60_000L) return
        filtersAt = now
        runCatching {
            val i = serviceInfo ?: return
            val f = android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED
            val wantFocus = runCatching { com.umutk.pulse.extras.lyrics.LiveLyrics.lockScreen(this) }.getOrDefault(true)
            val types = if (wantFocus) i.eventTypes or f else i.eventTypes and f.inv()
            val k = android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            mineAt = 0L
            val flags = if (winKeyMine()) i.flags or k else i.flags and k.inv()
            if (types != i.eventTypes || flags != i.flags) { i.eventTypes = types; i.flags = flags; serviceInfo = i }
        }
    }

    // the touch start/end events come only while the idle trigger is on: without it every touch on the phone would wake this service for nothing
    private var touchOn: Boolean? = null
    private fun touchEvents(on: Boolean) {
        if (touchOn == on) return
        runCatching {
            val i = serviceInfo ?: return
            val t = android.view.accessibility.AccessibilityEvent.TYPE_TOUCH_INTERACTION_START or android.view.accessibility.AccessibilityEvent.TYPE_TOUCH_INTERACTION_END
            i.eventTypes = if (on) i.eventTypes or t else i.eventTypes and t.inv()
            serviceInfo = i
            touchOn = on
        }
    }

    /** Starts the advanced cover when the phone charges (and, if asked, lies sideways); closes it again once the trigger no longer holds. */
    private fun autoCheck() {
        if (!StandByPrefs.autoCharge(this)) return
        val charging = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0)?.let { it != 0 } == true
        // the screen's real turn (the service's own configuration does not follow it while a portrait app is in front)
        val rot = runCatching { (getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.rotation }.getOrDefault(0)
        val sideways = !StandByPrefs.sideways(this) || rot == android.view.Surface.ROTATION_90 || rot == android.view.Surface.ROTATION_270 ||
            resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        // it opens when the trigger comes true (an edge), not on every look: a cover the person closed stays closed until the charger or the turn changes
        val trigger = charging && sideways
        if (trigger && !lastTrigger) { if (!StandBy.showing) StandBy.show(this, auto = true) }
        else if (!trigger && StandBy.showing && StandBy.autoStarted) StandBy.hide(this)
        lastTrigger = trigger
    }
    private var lastTrigger = false

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) { super.onConfigurationChanged(newConfig); autoCheck() }

    // The Windows key of a physical keyboard: One UI opens its own launcher on it even when Pulse is the home app. With Pulse's launcher as home (Windows 10 / 11 look) this
    // service takes the key before the system does and hands it to the launcher: the key alone is the Start menu, with a letter it is the Windows shortcut (Win+E, Win+D, ...).
    private var metaDown = false
    private var metaUsed = false
    private var comboKey = -1
    private var mineAt = 0L
    private var mine = false
    private fun winKeyMine(): Boolean {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - mineAt > 4000L) {
            mineAt = now
            mine = runCatching {
                val home = packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == packageName
                if (!home) false else {
                    com.umutk.pulse.extras.launcher.LauncherPrefs.load(this)
                    com.umutk.pulse.extras.launcher.LauncherPrefs.look.let { it == "win11" || it == "win10" || it == "win10black" }
                }
            }.getOrDefault(false)
        }
        return mine
    }
    private fun sendWin(code: Int) {
        runCatching {
            startActivity(Intent().setClassName(packageName, "com.umutk.pulse.extras.launcher.LauncherActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT).putExtra("winkey", code))
        }
    }
    // Alt+Tab: Android's own app switch is answered here instead while Pulse's launcher is the window in front, so the launcher's switcher (its own windows) opens
    @Volatile private var launcherFront = false
    private val altCommit = Runnable { sendWin(-3) }
    /** Alt+Tab from an on-screen or floating keyboard (no Alt is held down): each press goes one window on, and the pick is taken 0.9 s after the last press. False when the launcher is not the window in front. */
    fun altTabFromKeyboard(): Boolean {
        if (!(launcherFront && winKeyMine() && com.umutk.pulse.extras.launcher.LauncherPrefs.blockAltTab)) return false
        sendWin(-2)
        tick.removeCallbacks(altCommit); tick.postDelayed(altCommit, 900L)
        return true
    }
    private var altDown = false
    private var altTabActive = false
    override fun onKeyEvent(e: android.view.KeyEvent): Boolean {
        val k = e.keyCode
        if (k == android.view.KeyEvent.KEYCODE_ALT_LEFT || k == android.view.KeyEvent.KEYCODE_ALT_RIGHT) {
            if (e.action == android.view.KeyEvent.ACTION_DOWN) altDown = true
            else { altDown = false; if (altTabActive) { altTabActive = false; sendWin(-3) } }
            return false
        }
        if (k == android.view.KeyEvent.KEYCODE_TAB && altDown && launcherFront && winKeyMine() && com.umutk.pulse.extras.launcher.LauncherPrefs.blockAltTab) {
            if (e.action == android.view.KeyEvent.ACTION_DOWN) { altTabActive = true; if (e.repeatCount == 0) sendWin(-2) }
            return true
        }
        val meta = k == android.view.KeyEvent.KEYCODE_META_LEFT || k == android.view.KeyEvent.KEYCODE_META_RIGHT
        if (!meta && !(metaDown && (e.action == android.view.KeyEvent.ACTION_DOWN || k == comboKey))) return false
        if (!winKeyMine()) return false
        if (meta) {
            if (e.action == android.view.KeyEvent.ACTION_DOWN) { if (e.repeatCount == 0) { metaDown = true; metaUsed = false } }
            else { metaDown = false; if (!metaUsed) sendWin(-1) }
            return true
        }
        if (e.action == android.view.KeyEvent.ACTION_UP) { comboKey = -1; return true }
        val known = k in intArrayOf(android.view.KeyEvent.KEYCODE_X, android.view.KeyEvent.KEYCODE_R, android.view.KeyEvent.KEYCODE_E, android.view.KeyEvent.KEYCODE_I, android.view.KeyEvent.KEYCODE_S,
            android.view.KeyEvent.KEYCODE_Q, android.view.KeyEvent.KEYCODE_D, android.view.KeyEvent.KEYCODE_L, android.view.KeyEvent.KEYCODE_V, android.view.KeyEvent.KEYCODE_SLASH, android.view.KeyEvent.KEYCODE_F1, android.view.KeyEvent.KEYCODE_M, android.view.KeyEvent.KEYCODE_A,
            android.view.KeyEvent.KEYCODE_DPAD_UP, android.view.KeyEvent.KEYCODE_DPAD_DOWN, android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT, android.view.KeyEvent.KEYCODE_TAB)
        if (!known) return false
        metaUsed = true; comboKey = k
        if (e.repeatCount == 0) sendWin(if (e.isCtrlPressed && (k == android.view.KeyEvent.KEYCODE_DPAD_LEFT || k == android.view.KeyEvent.KEYCODE_DPAD_RIGHT)) k + 2000 else if (e.isShiftPressed) k + 1000 else k)
        return true
    }

    override fun onServiceConnected() {
        instance = this
        runCatching { PortalLogin.watch(this) }
        runCatching { SiteUsage.start(this) }
        // Pulse's edge panel lives on this helper (no overlay permission, never killed while it runs)
        runCatching { EdgePanel.show(this) }
        lastTouch = android.os.SystemClock.uptimeMillis(); tick.removeCallbacks(idleCheck); tick.postDelayed(idleCheck, 3000)
        applyFilters(force = true)
        runCatching {
            androidx.core.content.ContextCompat.registerReceiver(this, power, android.content.IntentFilter().apply { addAction(Intent.ACTION_POWER_CONNECTED); addAction(Intent.ACTION_POWER_DISCONNECTED); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT); addAction("com.umutk.pulse.action.GLOBAL") }, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        }
    }
    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) {
        lastTouch = android.os.SystemClock.uptimeMillis()
        // the camera opened (the swipe from the lock screen, or the camera app): the cover and the lock screen lyrics close, they must not stay over the viewfinder
        if (event?.eventType == android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val p = event.packageName?.toString().orEmpty(); val k = event.className?.toString().orEmpty()
            // whether Pulse's launcher is the window in front (the keyboard and the system's own panels do not count as another app)
            if (p == packageName && k.contains("LauncherActivity")) { if (!launcherFront) applyFilters(force = true); launcherFront = true }
            else if (p != packageName && !p.contains("systemui", true) && !p.contains("inputmethod", true) && !p.contains("keyboard", true)) launcherFront = false
            // a home screen came to the front (Pulse's launcher or any other): the lock screen lyrics go at once, they must not stay over the home screen while the unlock finishes
            if ((p == packageName && k.contains("LauncherActivity")) || (p != packageName && p in homePackages())) com.umutk.pulse.extras.lyrics.LockLyricsOverlay.homeShown(this)
            // the phone's recent apps screen: on a desktop look with the switch on, its own Task View comes up instead
            if (k.contains("Recents", true)) com.umutk.pulse.extras.launcher.PcMode.onWindow(this, p, k)
            // the lock screen itself has a camera shortcut (a window or view with "camera" in its name, drawn the moment the screen wakes): that is not the camera opening
            val sys = p.contains("systemui", true) || p.contains("keyguard", true) || p.contains("lockscreen", true) || p.contains("launcher", true)
            if (p != packageName && !sys && (p.contains("camera", true) || k.contains("camera", true))) {
                com.umutk.pulse.extras.lyrics.LockLyricsOverlay.suppress(this)
                if (StandBy.showing) StandBy.hide(this)
            }
        }
        // a password or text field got the focus (the PIN, the password, an edit): the lock screen lyrics step aside until the screen goes off
        if (event?.eventType == android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED &&
            com.umutk.pulse.extras.lyrics.LockLyricsOverlay.focusMeansTyping(event)) com.umutk.pulse.extras.lyrics.LockLyricsOverlay.suppress(this)
    }
    private var homes: Set<String>? = null
    /** The apps that can be the home screen (asked once). */
    private fun homePackages(): Set<String> = homes ?: runCatching {
        packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            .map { it.activityInfo.packageName }.filter { it != "android" && it != packageName }.toSet()
    }.getOrDefault(emptySet()).also { homes = it }
    override fun onInterrupt() {}
    override fun onUnbind(intent: Intent?): Boolean { runCatching { EdgePanel.hide(this) }; tick.removeCallbacks(idleCheck); if (instance === this) instance = null; runCatching { unregisterReceiver(power) }; return super.onUnbind(intent) }
    override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }
    /** Closes the quick panel (a tile was tapped there): asked twice, a moment apart, so a panel that was still opening closes too. */
    fun collapseShade() {
        val go = Runnable { performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE) }
        tick.postDelayed(go, 200); tick.postDelayed(go, 600)
    }

    companion object { @Volatile var instance: CoverAccessibilityService? = null }
}
