package com.umutk.pulse.extras.voice

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.umutk.pulse.R
import com.umutk.pulse.tr

/** The ongoing notification that shows while the voice recorder holds the microphone (it goes away the moment the take ends). */
class VoiceRecService : Service() {
    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel("pulse_voice_rec", tr("Voice recorder", "Ses kaydı"), NotificationManager.IMPORTANCE_LOW))
        val open = packageManager.getLaunchIntentForPackage(packageName)?.let { PendingIntent.getActivity(this, 7410, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "pulse_voice_rec") else @Suppress("DEPRECATION") Notification.Builder(this)
        b.setSmallIcon(R.drawable.ic_notif_music).setContentTitle(tr("Recording", "Kayıt yapılıyor")).setOngoing(true).setContentIntent(open)
        val n = b.build()
        runCatching {
            if (Build.VERSION.SDK_INT >= 30) startForeground(7411, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) else startForeground(7411, n)
        }.onFailure { stopSelf() }
        return START_NOT_STICKY
    }

    companion object {
        fun on(c: Context) { runCatching { androidx.core.content.ContextCompat.startForegroundService(c, Intent(c, VoiceRecService::class.java)) } }
        fun off(c: Context) { runCatching { c.stopService(Intent(c, VoiceRecService::class.java)) } }
    }
}
