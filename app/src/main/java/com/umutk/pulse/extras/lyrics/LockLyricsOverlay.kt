package com.umutk.pulse.extras.lyrics

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.umutk.pulse.Compat
import com.umutk.pulse.extras.music.MusicSettings
import com.umutk.pulse.features.CoverAccessibilityService

/**
 * The lyrics on the lock screen: the line being sung and the next one in a small window of plain views, with a soft dark
 * backdrop so white letters stay readable over a bright wallpaper. It is a window, not an activity: the lock screen keeps
 * its clock, its notifications and the unlock swipe (every touch goes through), and nothing freezes when the screen turns
 * off, because the line is set from the lyrics ticker and not from a screen that has to be drawn first.
 *
 * With the accessibility layer on (the Cover service) the window is drawn above the lock screen itself; without it the
 * normal overlay window is used, which Android may hide behind the lock screen on some phones.
 */
object LockLyricsOverlay {
    private var box: LinearLayout? = null
    private var now: TextView? = null
    private var next: TextView? = null
    /** The lines after the one sung (as many as the setting asks, 0 to 4). */
    private val more = ArrayList<TextView>()
    private var host: Context? = null
    private var lastSung = -1
    private var params: WindowManager.LayoutParams? = null

    val showing get() = box != null

    /** Set while a password, PIN or text field has the focus on the lock screen: the lyrics then stay away. Cleared when the screen goes off. */
    @Volatile var suppressed = false

    /** When the screen last came on (set by the Cover service); a focus right after waking is the lock screen's hidden PIN view, not the user. */
    @Volatile var screenOnAt = 0L
    @Volatile var suppressedAt = 0L

    /** A password or text field took the focus on the lock screen: the window goes at once and stays away until the screen goes off (or 30 s pass). */
    fun suppress(ctx: Context) {
        suppressed = true
        suppressedAt = android.os.SystemClock.elapsedRealtime()
        hide(ctx)
    }

    /** A focus event that really means the user opened the PIN / password entry: the field is on the screen and it is not the wake-up moment. */
    fun focusMeansTyping(e: android.view.accessibility.AccessibilityEvent): Boolean {
        if (!(e.isPassword || e.className?.contains("EditText") == true)) return false
        if (android.os.SystemClock.elapsedRealtime() - screenOnAt < 1500L) return false
        val src = runCatching { e.source }.getOrNull() ?: return true
        return runCatching { src.isVisibleToUser }.getOrDefault(true)
    }

    /** The PIN entry was left (back to the lock screen) a while ago: the lyrics come back. */
    /** When the window may first show after the lock screen came up (0: not locked yet). */
    @Volatile var readyAt = 0L

    fun maybeLift() { if (suppressed && android.os.SystemClock.elapsedRealtime() - suppressedAt > 30_000L) suppressed = false }

    /** Shows the window (or updates its lines): the one sung and [upcoming] after it. Returns false when no window can be drawn (no accessibility layer, no overlay permission). */
    // ---- its own watch: the player's state can stay "playing" when the sound stopped (Bluetooth headphones taken off), so the window
    // checks the phone's audio itself: 30 s with no music playing, or the phone unlocked, and it goes (and stays away until music plays again)
    private val watch = android.os.Handler(android.os.Looper.getMainLooper())
    private var quietSince = 0L
    @Volatile private var quietHidden = false
    private var unlockRx: android.content.BroadcastReceiver? = null
    private var watchCtx: Context? = null
    private fun musicOn(app: Context): Boolean =
        runCatching { (app.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).isMusicActive }.getOrDefault(true)
    private fun lockedNow(app: Context): Boolean =
        runCatching { (app.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager).isKeyguardLocked }.getOrDefault(true)
    private val tick = object : Runnable {
        override fun run() {
            val app = watchCtx ?: return
            if (box == null) return
            val t = android.os.SystemClock.elapsedRealtime()
            if (!lockedNow(app)) { hide(app); return }
            if (musicOn(app)) quietSince = 0L else if (quietSince == 0L) quietSince = t
            if (quietSince != 0L && t - quietSince > 30_000L) { quietHidden = true; hide(app); return }
            watch.postDelayed(this, 2000L)
        }
    }
    private fun startWatch(app: Context) {
        watchCtx = app; quietSince = 0L
        watch.removeCallbacks(tick); watch.postDelayed(tick, 2000L)
        if (unlockRx == null) {
            // unlocked, or a home screen came to the front (Pulse's launcher tells it from its own process): the window goes at once, not on the next check
            val rx = object : android.content.BroadcastReceiver() { override fun onReceive(c: Context, i: android.content.Intent) { if (i.action == HOME_SHOWN) homeShown(app) else hide(app) } }
            runCatching {
                val f = android.content.IntentFilter(android.content.Intent.ACTION_USER_PRESENT).apply { addAction(HOME_SHOWN) }
                if (android.os.Build.VERSION.SDK_INT >= 33) app.registerReceiver(rx, f, Context.RECEIVER_NOT_EXPORTED) else app.registerReceiver(rx, f)
                unlockRx = rx
            }
        }
    }
    private fun stopWatch() {
        watch.removeCallbacks(tick)
        val app = watchCtx; val rx = unlockRx
        if (app != null && rx != null) runCatching { app.unregisterReceiver(rx) }
        unlockRx = null
    }

    fun show(ctx: Context, current: String, upcoming: List<String>, sung: Int = -1): Boolean {
        val app = ctx.applicationContext
        // put away for silence: back only when music really plays again (true: nothing to fall back to)
        if (quietHidden) { if (musicOn(app)) quietHidden = false else return true }
        if (!lockedNow(app)) { hide(app); return true }
        val want = LiveLyrics.lockLines(app) - 1
        // the number of lines changed in the settings: the window is made again with that many
        if (box != null && more.size != want) hide(app)
        if (box == null && !add(app)) return false
        // the place follows the setting at once, also while the window is up
        val lp = params
        val h = (host ?: app).resources.displayMetrics.heightPixels
        val y = (h * LiveLyrics.lockTop(app)).toInt()
        if (lp != null && lp.y != y) {
            lp.y = y
            runCatching { ((host ?: app).getSystemService(Context.WINDOW_SERVICE) as WindowManager).updateViewLayout(box, lp) }
        }
        // a line is set only when it changed: the window is not laid out again on every tick
        // the size follows the setting at once, also while the window is up
        val fs = fontSize(app)
        if (now != null && kotlin.math.abs(now!!.textSize / (app.resources.displayMetrics.scaledDensity.takeIf { it > 0f } ?: 1f) - fs) > .6f) { now?.textSize = fs; more.forEach { it.textSize = fs - 4f } }
        // with word times the words sung are white and the ones to come dimmer, so the line fills as it is sung
        val shown: CharSequence = if (sung >= 0) LiveLyrics.sungSpan(current, sung, Color.WHITE, 0x5CFFFFFF) else current
        val changed = now?.text?.toString() != current
        if (changed) {
            // a new line comes in the way chosen (as LockArt): the lines move up like a list, fade, zoom, or just change
            val anim = LiveLyrics.lockAnim(app)
            val d = app.resources.displayMetrics.density
            val all = listOfNotNull(now) + more
            all.forEach { v -> v.animate().cancel() }
            now?.text = shown
            more.forEachIndexed { i, v -> v.text = upcoming.getOrNull(i).orEmpty() }
            when (anim) {
                "none" -> all.forEach { it.alpha = 1f; it.translationY = 0f; it.scaleX = 1f; it.scaleY = 1f }
                "fade" -> all.forEachIndexed { i, v -> v.alpha = 0f; v.translationY = 0f; v.animate().alpha(1f).setStartDelay(i * 60L).setDuration(260).start() }
                "zoom" -> all.forEachIndexed { i, v -> v.alpha = 0f; v.scaleX = .86f; v.scaleY = .86f; v.translationY = 0f
                    v.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(i * 50L).setDuration(280).setInterpolator(android.view.animation.OvershootInterpolator(1.4f)).start() }
                else -> all.forEachIndexed { i, v -> v.alpha = if (i == 0) .4f else .2f; v.translationY = 22 * d
                    v.animate().alpha(1f).translationY(0f).setStartDelay(i * 40L).setDuration(320).setInterpolator(android.view.animation.DecelerateInterpolator()).start() }
            }
            lastSung = sung
        } else {
            if (sung != lastSung) { now?.text = shown; lastSung = sung }
            more.forEachIndexed { i, v -> val t = upcoming.getOrNull(i).orEmpty(); if (v.text?.toString() != t) v.text = t }
        }
        return true
    }

    /** The size of the lines: the setting of the lock screen lyrics, else the lyrics size of the player. */
    private fun fontSize(app: Context): Float = LiveLyrics.lockFont(app).takeIf { it > 0 }?.toFloat() ?: MusicSettings.lyricsFont(app).coerceIn(12, 30).toFloat()

    @Volatile private var triedA11y = false

    private fun add(app: Context): Boolean {
        val acc = CoverAccessibilityService.instance
        // an app overlay is drawn under the lock screen, only the accessibility layer is above it: with root or Shizuku it is switched on here (once per run)
        if (acc == null && !triedA11y) {
            triedA11y = true
            Thread { runCatching { com.umutk.pulse.features.A11yRepair.setOn(app, CoverAccessibilityService::class.java.name, true) } }.start()
        }
        if (acc == null && !Compat.canOverlay(app)) return false
        val base: Context = acc ?: app
        val wm = base.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = base.resources.displayMetrics
        val type = if (acc != null) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val lp = WindowManager.LayoutParams(
            (d.widthPixels * 0.86f).toInt(), WindowManager.LayoutParams.WRAP_CONTENT, type,
            // never takes the keys or a touch: the lock screen under it works as if it was not there
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            // its top edge sits at the place the user chose (under the date, or just above the lock screen's bottom line)
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (d.heightPixels * LiveLyrics.lockTop(app)).toInt()
        }
        params = lp
        // the size is the lyrics size of the music player (its setting), a little under what the player draws
        val size = fontSize(app)
        val pad = (12 * d.density).toInt()
        val l = LinearLayout(base).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply { setColor(0x73000000); cornerRadius = 18 * d.density }
        }
        val a = TextView(base).apply {
            setTextColor(Color.WHITE); textSize = size; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; maxLines = 3; minLines = 2
            setShadowLayer(6f, 0f, 2f, 0xE6000000.toInt())
        }
        l.addView(a, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        // the lines after it (the setting: 1 to 5 lines in all), each a little dimmer than the one before
        val extra = (LiveLyrics.lockLines(app) - 1).coerceIn(0, 4)
        val made = (0 until extra).map { i ->
            TextView(base).apply {
                setTextColor(android.graphics.Color.argb((0x88 - i * 0x18).coerceAtLeast(0x30), 255, 255, 255)); textSize = size - 4f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; maxLines = 2; minLines = 1
                setShadowLayer(6f, 0f, 2f, 0xE6000000.toInt())
                setPadding(0, (4 * d.density).toInt(), 0, 0)
            }.also { l.addView(it, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)) }
        }
        if (runCatching { wm.addView(l, lp) }.isFailure) return false
        box = l; now = a; next = made.firstOrNull(); more.clear(); more.addAll(made); host = base
        startWatch(app)
        return true
    }

    /** Sent by Pulse's launcher (its own process) each time the home screen comes to the front. */
    const val HOME_SHOWN = "com.umutk.pulse.action.HOME_SHOWN"

    /** The home screen is in front: whatever the lock state still says during the unlock animation, the lyrics go now and stay away until the screen goes off. */
    fun homeShown(ctx: Context) {
        // the very moment of waking, with the lock screen still up, is not the home screen in front (a launcher may stir behind the lock screen then)
        if (android.os.SystemClock.elapsedRealtime() - screenOnAt < 1500L && lockedNow(ctx.applicationContext)) return
        suppress(ctx)
    }

    /** Pulse's launcher came to the front: tells the window (it lives in the music's process) to go. */
    fun tellHomeShown(ctx: Context) {
        runCatching { ctx.sendBroadcast(android.content.Intent(HOME_SHOWN).setPackage(ctx.packageName)) }
    }

    fun hide(ctx: Context) {
        stopWatch()
        val v = box ?: return
        runCatching { ((host ?: ctx.applicationContext).getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) }
        box = null; now = null; next = null; more.clear(); host = null; params = null
    }
}
