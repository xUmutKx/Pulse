package com.umutk.pulse.extras.aone

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import kotlin.concurrent.thread

/**
 * Display Assistant (uygulama başına Hz / zaman aşımı / ekranı açık tut / parlaklık sınırı / döndürme),
 * Sound Assistant (uygulama başına medya sesi, ses tuşuyla müzik kontrolü) ve ekran perdesi.
 */
class AOneService : AccessibilityService() {
    companion object {
        @Volatile var instance: AOneService? = null
        fun setCurtain(on: Boolean) = instance?.main?.post { instance?.curtain(on) }
    }

    private val main = Handler(Looper.getMainLooper())
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }
    private val am by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private var keepView: View? = null
    private var curtainView: View? = null
    private var lastPkg = ""
    private var savedVol = -1

    private val power = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: android.content.Context, i: android.content.Intent) {
            if (i.action == android.content.Intent.ACTION_SCREEN_OFF) { curtain(false); return }
            RoutineStore.fire(c, "charge", if (i.action == android.content.Intent.ACTION_POWER_CONNECTED) "on" else "off")
        }
    }

    override fun onServiceConnected() {
        instance = this
        androidx.core.content.ContextCompat.registerReceiver(this, power, android.content.IntentFilter().apply {
            addAction(android.content.Intent.ACTION_POWER_CONNECTED); addAction(android.content.Intent.ACTION_POWER_DISCONNECTED); addAction(android.content.Intent.ACTION_SCREEN_OFF)
        }, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy() { instance = null; runCatching { unregisterReceiver(power) }; super.onDestroy() }
    override fun onInterrupt() {}

    private val IGNORE = setOf("com.android.systemui", "android", "com.samsung.android.honeyboard", "com.google.android.inputmethod.latin")

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        if (e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = e.packageName?.toString() ?: return
        if (pkg == lastPkg || pkg in IGNORE || pkg == packageName) return
        lastPkg = pkg
        runCatching { apply(pkg) }
        RoutineStore.fire(this, "app", pkg)
    }

    /** Yalnızca kuralı olan uygulamada ayar değiştirilir; çıkınca önceki değer geri yazılır. */
    private fun apply(pkg: String) {
        val r = Rules.get(this, pkg)
        val saved = getSharedPreferences("aone_applied", MODE_PRIVATE)
        val c = mutableListOf<String>()
        val edit = saved.edit()
        fun control(key: String, want: String?) {
            val prev = saved.getString(key, null)
            if (want != null) {
                if (prev == null) edit.putString(key, readSetting(Ns.SYSTEM, key) ?: "")
                c += put(Ns.SYSTEM, key, want)
            } else if (prev != null) {
                c += if (prev.isEmpty() || prev == "null") del(Ns.SYSTEM, key) else put(Ns.SYSTEM, key, prev)
                edit.remove(key)
            }
        }
        val hz = r.hz.takeIf { it > 0 }?.let { "$it.0" }
        control("peak_refresh_rate", hz)
        control("min_refresh_rate", hz)
        control("screen_off_timeout", r.timeoutSec.takeIf { it > 0 }?.let { "${it * 1000}" })
        control("accelerometer_rotation", r.rotate.takeIf { it >= 0 }?.toString())
        val bright = readSetting(Ns.SYSTEM, "screen_brightness")?.toIntOrNull() ?: 0
        if (r.brightMax < 0) control("screen_brightness", null)
        else if (bright > r.brightMax) control("screen_brightness", "${r.brightMax}")
        edit.apply()
        if (c.isNotEmpty()) { val cmd = c.joinToString("; "); thread { Root.execBlocking(cmd) } }

        // medya sesi (root gerekmez)
        try {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (r.mediaVol >= 0) {
                if (savedVol < 0) savedVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                am.setStreamVolume(AudioManager.STREAM_MUSIC, (r.mediaVol * max / 100f).toInt(), 0)
            } else if (savedVol >= 0) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, savedVol, 0); savedVol = -1
            }
        } catch (_: Exception) {}
        keepOn(r.keepOn || Rules.flag(this, "keep_on_global"))
    }

    private fun lp(w: Int, h: Int, flags: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START }

    fun keepOn(on: Boolean) {
        if (on && keepView == null) {
            keepView = View(this).also { runCatching { wm.addView(it, lp(1, 1, WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)) } }
        } else if (!on && keepView != null) {
            runCatching { wm.removeView(keepView) }; keepView = null
        }
    }

    /** Ekran perdesi: ekran siyah, dokunma çalışmaya devam eder. */
    fun curtain(on: Boolean) {
        if (on && curtainView == null) {
            curtainView = View(this).apply { setBackgroundColor(Color.BLACK) }
                .also { runCatching { wm.addView(it, lp(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, 0)) } }
        } else if (!on && curtainView != null) {
            runCatching { wm.removeView(curtainView) }; curtainView = null
        }
    }

    // ── ses tuşları: A ses paneli + uzun bas = sonraki / önceki parça ──
    private val panel by lazy { VolumePanel(this) }
    private var longFired = false
    private var pendingKey = 0
    private var taken = false
    private val longPress = Runnable {
        longFired = true
        media(if (pendingKey == KeyEvent.KEYCODE_VOLUME_UP) KeyEvent.KEYCODE_MEDIA_NEXT else KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun showPanel() = main.post { panel.show() }

    private fun step(key: Int, usePanel: Boolean) {
        val dir = if (key == KeyEvent.KEYCODE_VOLUME_UP) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        if (usePanel) {
            val stream = if (am.isMusicActive) AudioManager.STREAM_MUSIC else AudioManager.STREAM_RING
            runCatching { am.adjustStreamVolume(stream, dir, 0) }
            panel.show()
        } else am.adjustSuggestedStreamVolume(dir, AudioManager.USE_DEFAULT_STREAM_TYPE, AudioManager.FLAG_SHOW_UI)
    }

    override fun onKeyEvent(e: KeyEvent): Boolean {
        val k = e.keyCode
        if (k != KeyEvent.KEYCODE_VOLUME_UP && k != KeyEvent.KEYCODE_VOLUME_DOWN) return false
        val on = (getSystemService(POWER_SERVICE) as android.os.PowerManager).isInteractive
        if (Rules.flag(this, "vp_on").not() && Rules.flag(this, "vol_music").not()) return false
        // arama sırasında ve ekran kapalıyken sisteme bırak
        val usePanel = Rules.flag(this, "vp_on") && on && am.mode == AudioManager.MODE_NORMAL
        val music = Rules.flag(this, "vol_music") && (!Rules.flag(this, "vol_music_only_playing") || am.isMusicActive)
        if (e.action == KeyEvent.ACTION_DOWN) {
            if (e.repeatCount == 0) taken = usePanel || music
            if (!taken) return false
            if (music) {
                if (e.repeatCount == 0) { longFired = false; pendingKey = k; main.postDelayed(longPress, 450) }
            } else step(k, usePanel)
            return true
        }
        if (!taken) return false
        if (music) { main.removeCallbacks(longPress); if (!longFired) step(k, usePanel) }
        return true
    }

    private fun media(code: Int) {
        val t = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0))
        am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0))
    }
}

fun Context.a11yOn(): Boolean = readSetting(Ns.SECURE, "enabled_accessibility_services")?.contains(A11Y) == true
