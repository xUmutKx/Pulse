package com.umutk.pulse.extras.ytx

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Stands while YTXTube downloads: without it the phone put the process to sleep a few seconds after its window (or the music player that asked for a song) had gone,
 * and the download was simply no more.
 */
class YtxDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var last = 0
    private var cpu: android.os.PowerManager.WakeLock? = null
    private var wifi: android.net.wifi.WifiManager.WifiLock? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        last = startId
        YTXTubeApplication.init(applicationContext)
        val up = runCatching { val n = Downloads.note(this); if (Build.VERSION.SDK_INT >= 29) startForeground(Downloads.noteId(), n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(Downloads.noteId(), n) }
        if (up.isFailure) { stopSelf(startId); return START_NOT_STICKY }
        running = true
        if (job?.isActive != true) job = scope.launch {
            hold(true)
            val nm = NotificationManagerCompat.from(this@YtxDownloadService)
            // a moment's grace, so one that follows at once finds the service still here
            var idle = 0
            while (idle < 2) { if (Downloads.busy) { idle = 0; @Suppress("MissingPermission") runCatching { nm.notify(Downloads.noteId(), Downloads.note(this@YtxDownloadService)) } } else idle++; delay(if (idle > 0) 400 else 1000) }
            finish()
        }
        return START_NOT_STICKY
    }

    private fun finish() {
        running = false; hold(false)
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
        Downloads.tellEnd(applicationContext)
        stopSelfResult(last)
    }

    private fun hold(on: Boolean) = runCatching {
        if (on) {
            cpu = (cpu ?: (getSystemService(POWER_SERVICE) as android.os.PowerManager).newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "pulse:ytxdl").apply { setReferenceCounted(false) }).also { it.acquire(3 * 60 * 60 * 1000L) }
            @Suppress("DEPRECATION")
            wifi = (wifi ?: (applicationContext.getSystemService(WIFI_SERVICE) as android.net.wifi.WifiManager).createWifiLock(android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF, "pulse:ytxdl").apply { setReferenceCounted(false) }).also { it.acquire() }
        } else { cpu?.let { if (it.isHeld) it.release() }; wifi?.let { if (it.isHeld) it.release() } }
    }

    /** Android 15 lets this kind of service stand six hours a day. */
    override fun onTimeout(startId: Int, fgsType: Int) { job?.cancel(); finish() }

    override fun onDestroy() { running = false; hold(false); scope.cancel(); super.onDestroy() }

    companion object { @Volatile var running = false }
}
