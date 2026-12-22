package com.umutk.pulse.extras.aone

import com.umutk.pulse.R
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import kotlin.concurrent.thread
import kotlin.math.abs

/** RegiStar Back‑Tap + Sound Assistant ekolayzırını ayakta tutan ön plan servisi. */
class AOneCoreService : Service(), SensorEventListener {
    companion object {
        private const val CHANNEL = "aone_core"
        private const val NOTE = 71401
        fun start(c: Context) {
            val i = Intent(c, AOneCoreService::class.java)
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
        }
        fun stop(c: Context) = c.stopService(Intent(c, AOneCoreService::class.java))
        fun needed(c: Context) = Rules.flag(c, "backtap") || Rules.flag(c, "eq_on")
        fun sync(c: Context) { runCatching { if (needed(c)) start(c) else stop(c) } }

        var eq: Equalizer? = null; var bass: BassBoost? = null
        var virt: Virtualizer? = null; var loud: LoudnessEnhancer? = null

        fun applyEq(c: Context) {
            if (!Rules.flag(c, "eq_on")) { releaseEq(); return }
            try {
                if (eq == null) eq = Equalizer(1000, 0)
                if (bass == null) bass = BassBoost(1000, 0)
                if (virt == null) virt = Virtualizer(1000, 0)
                if (loud == null) loud = LoudnessEnhancer(0)
                val e = eq!!
                for (b in 0 until e.numberOfBands) e.setBandLevel(b.toShort(), Rules.str(c, "eq_b$b", "0").toShort())
                e.enabled = true
                bass!!.setStrength(Rules.str(c, "eq_bass", "0").toShort()); bass!!.enabled = true
                virt!!.setStrength(Rules.str(c, "eq_virt", "0").toShort()); virt!!.enabled = true
                loud!!.setTargetGain(Rules.str(c, "eq_loud", "0").toInt()); loud!!.enabled = true
            } catch (_: Exception) {}
        }
        fun releaseEq() {
            listOf(eq, bass, virt, loud).forEach { runCatching { it?.release() } }
            eq = null; bass = null; virt = null; loud = null
        }
    }

    private var sm: SensorManager? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CHANNEL, "A", NotificationManager.IMPORTANCE_MIN))
        @Suppress("DEPRECATION")
        val n = (if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)).setSmallIcon(R.drawable.aone_tile)
            .setContentTitle(tl("A çalışıyor")).setContentText(tl("Back‑Tap · Ekolayzır")).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTE, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTE, n)

        sm?.unregisterListener(this)
        if (Rules.flag(this, "backtap")) {
            sm = getSystemService(SENSOR_SERVICE) as SensorManager
            sm!!.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)?.let { sm!!.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
                ?: sm!!.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sm!!.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        }
        applyEq(this)
        if (!needed(this)) stopSelf()
        return START_STICKY
    }

    override fun onDestroy() { sm?.unregisterListener(this); releaseEq(); super.onDestroy() }

    // ── Back‑Tap: z ekseninde kısa sert darbeler ──
    private val taps = ArrayDeque<Long>()
    private var lastSpike = 0L
    private var lastZ = 0f

    override fun onSensorChanged(e: SensorEvent) {
        val z = e.values[2]
        val sens = Rules.str(this, "backtap_sens", "2").toInt()           // 1 düşük · 2 orta · 3 yüksek
        val th = when (sens) { 1 -> 6.5f; 3 -> 2.8f; else -> 4.2f }
        val jerk = abs(z - lastZ); lastZ = z
        val now = SystemClock.uptimeMillis()
        // yan eksenler sakinken z'de sıçrama → arkaya dokunma
        if (jerk > th && abs(e.values[0]) < th && abs(e.values[1]) < th && now - lastSpike > 120) {
            lastSpike = now
            taps.addLast(now)
            while (taps.isNotEmpty() && now - taps.first() > 650) taps.removeFirst()
        }
        if (taps.isNotEmpty() && now - taps.last() > 400) {
            val count = taps.size; taps.clear()
            val key = when { count >= 3 -> "backtap_triple"; count == 2 -> "backtap_double"; else -> null } ?: return
            val cmd = Rules.str(this, key, "")
            if (cmd.isNotBlank()) thread { Root.execBlocking(cmd) }
        }
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
