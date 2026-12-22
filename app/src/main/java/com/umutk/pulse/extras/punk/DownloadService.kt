// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import coil.request.ImageRequest

/** İndirmeler sürerken süreci canlı tutar (uygulama kapansa da devam eder); bildirimde indirilen uygulamanın ikonu ve adı görünür. */
class DownloadService : Service() {
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, flags: Int, startId: Int): Int {
        channel(this)
        running = this
        // the app being fetched already has its notification: the service takes that one over instead of adding a second
        val n = lastFg ?: build(this, null, "Punk Store", t("İndirmeler sürüyor", "Downloads in progress"), -1)
        // startForegroundService() çağrısı her durumda startForeground() ile karşılanmalı; yoksa sistem uygulamayı kapatır
        try { if (android.os.Build.VERSION.SDK_INT >= 29) startForeground(PunkInfo.NOTE_DOWNLOADS, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(PunkInfo.NOTE_DOWNLOADS, n) } catch (e: Throwable) { }
        // the processor and Wi-Fi stay awake: with the screen off the connection timed out and the download stopped by itself
        if (lock == null) lock = getSystemService(android.os.PowerManager::class.java).newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "punk:downloads").apply { setReferenceCounted(false) }
        if (lock?.isHeld == false) lock?.acquire(6 * 60 * 60 * 1000L)
        if (wifi == null) wifi = applicationContext.getSystemService(android.net.wifi.WifiManager::class.java)?.createWifiLock(android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF, "punk:downloads")?.apply { setReferenceCounted(false) }
        if (wifi?.isHeld == false) wifi?.acquire()
        if (wantStop) halt()
        return START_NOT_STICKY
    }

    private var lock: android.os.PowerManager.WakeLock? = null
    private var wifi: android.net.wifi.WifiManager.WifiLock? = null
    override fun onDestroy() { if (lock?.isHeld == true) lock?.release(); if (wifi?.isHeld == true) wifi?.release(); if (running === this) { running = null; fgPkg = null }; super.onDestroy() }
    private fun halt() { runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }; stopSelf() }

    companion object {
        @Volatile private var running: DownloadService? = null
        @Volatile private var wantStop = false
        private val icons = mutableMapOf<String, Bitmap>()
        private fun channel(c: Context) { c.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("punk_downloads", t("İndirmeler", "Downloads"), NotificationManager.IMPORTANCE_LOW)) }
        private fun build(c: Context, pkg: String?, title: String, text: String, pct: Int): Notification {
            val pi = PendingIntent.getActivity(c, 0, Intent(c, PunkActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            return NotificationCompat.Builder(c, "punk_downloads").setSmallIcon(android.R.drawable.stat_sys_download).setLargeIcon(pkg?.let { icons[it] })
                .setContentTitle(title).setContentText(text).setSubText("Punk Store")
                .setProgress(100, pct.coerceAtLeast(0), pct < 0).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(pi).build()
        }
        private fun canNotify(c: Context) = android.os.Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        fun start(c: Context) { wantStop = false; runCatching { ContextCompat.startForegroundService(c, Intent(c, DownloadService::class.java)) } }
        /** Servis henüz açılmadıysa onStartCommand önce startForeground'u çağırır, sonra kendini kapatır (anında stopService çökmesini önler). */
        fun stop(c: Context) { wantStop = true; running?.let { r -> runCatching { r.halt() } } }

        /** Uygulamanın ikonunu bildirim için bir kez yükler (katalog görseli ya da kuruluysa sistem ikonu). */
        suspend fun loadIcon(c: Context, a: AppItem) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val bmp = if (a.icon != null) (coil.Coil.imageLoader(c).execute(ImageRequest.Builder(c).data(a.icon).size(128).allowHardware(false).build()).drawable?.toBitmap(128, 128))
                          else c.packageManager.getApplicationIcon(a.pkg).toBitmap(128, 128)
                if (bmp != null) icons[a.pkg] = bmp
            }
        }

        private fun action(c: Context, act: String, pkg: String) = PendingIntent.getBroadcast(c, (act + pkg).hashCode(), Intent(c, DlActionReceiver::class.java).setAction(act).putExtra("pkg", pkg), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        private val lastPct = mutableMapOf<String, Int>()
        private val lastAt = mutableMapOf<String, Long>()
        /** The app whose progress is shown in the service's own notification (one notification instead of two for the first download). */
        @Volatile private var fgPkg: String? = null
        /** The last notification shown under the service's id, so the service starts with it rather than a second, generic one. */
        @Volatile private var lastFg: Notification? = null
        private fun post(c: Context, id: Int, n: Notification) {
            if (id == PunkInfo.NOTE_DOWNLOADS) lastFg = n
            c.getSystemService(NotificationManager::class.java).notify(id, n)
        }
        private fun idFor(pkg: String) = if (fgPkg == pkg) PunkInfo.NOTE_DOWNLOADS else pkg.hashCode()

        /**
         * Uygulama başına ilerleme bildirimi: yüzde, hız, kalan süre + Duraklat / İptal. At most about once a second and only when the
         * number changed: every 120 ms it was posted again (with the icon), which the system throttles and which made the phone lag.
         */
        @Synchronized
        fun progress(c: Context, pkg: String, name: String, pct: Int, speed: Long = 0, eta: Long = -1) {
            if (!canNotify(c)) return
            val now = System.currentTimeMillis()
            if (lastPct[pkg] == pct && now - (lastAt[pkg] ?: 0L) < 3000) return
            if (now - (lastAt[pkg] ?: 0L) < 1000 && pct < 100 && lastPct.containsKey(pkg)) return
            lastPct[pkg] = pct; lastAt[pkg] = now
            // the first app (and the next one once it is done) is shown in the service's own notification: one notification, not two
            if (fgPkg == null) { fgPkg = pkg; c.getSystemService(NotificationManager::class.java).cancel(pkg.hashCode()) }
            channel(c)
            val pi = PendingIntent.getActivity(c, 0, Intent(c, PunkActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val txt = buildString { append("%$pct"); if (speed > 0) append("  ·  ${sizeText(speed)}/s"); if (eta >= 0) append("  ·  ${etaText(eta)}") }
            post(c, idFor(pkg), NotificationCompat.Builder(c, "punk_downloads")
                .setSmallIcon(android.R.drawable.stat_sys_download).setLargeIcon(icons[pkg]).setContentTitle(name).setContentText(txt).setSubText("Punk Store")
                .setProgress(100, pct.coerceIn(0, 100), false).setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setContentIntent(pi)
                .addAction(0, t("Duraklat", "Pause"), action(c, "punk.PAUSE", pkg)).addAction(0, t("İptal", "Cancel"), action(c, "punk.CANCEL", pkg)).build())
        }
        /** The app in the service's notification finished or stopped: the next one to report takes it over (a plain "downloads in progress" posted here stayed as a second notification). */
        private fun releaseFg(pkg: String) {
            if (fgPkg != pkg) return
            fgPkg = null; lastFg = null
        }
        @Synchronized
        fun clear(c: Context, pkg: String) { lastPct.remove(pkg); lastAt.remove(pkg); c.getSystemService(NotificationManager::class.java).cancel(pkg.hashCode()); releaseFg(pkg) }
        /** Doğrulama / kurulum aşaması: belirsiz ilerleme çubuklu bildirim */
        @Synchronized
        fun installing(c: Context, pkg: String, name: String) {
            if (!canNotify(c)) return; channel(c); lastPct.remove(pkg); lastAt.remove(pkg)
            val pi = PendingIntent.getActivity(c, 0, Intent(c, PunkActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            post(c, idFor(pkg), NotificationCompat.Builder(c, "punk_downloads")
                .setSmallIcon(android.R.drawable.stat_sys_download).setLargeIcon(icons[pkg]).setContentTitle(name).setSubText("Punk Store")
                .setContentText(t("Kuruluyor…", "Installing…")).setProgress(0, 0, true).setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setContentIntent(pi).build())
        }
        /**
         * Android wants the install confirmed while the store is not on screen: the app's own download notification says so (no second
         * notification); a tap opens the store, which shows the installer at once.
         */
        @Synchronized
        fun ready(c: Context, pkg: String, name: String) {
            if (!canNotify(c)) return; channel(c)
            val nm = c.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel("punk_confirm", t("Kurulum onayı", "Install confirmation"), NotificationManager.IMPORTANCE_HIGH))
            val pi = PendingIntent.getActivity(c, 3, Intent(c, PunkActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = NotificationCompat.Builder(c, "punk_confirm").setSmallIcon(android.R.drawable.stat_sys_download_done).setLargeIcon(icons[pkg])
                .setContentTitle(name).setSubText("Punk Store").setContentText(t("İndirildi · kurmak için dokun", "Downloaded · tap to install"))
                .setOnlyAlertOnce(true).setAutoCancel(true).setContentIntent(pi).build()
            // the download's own notification turns into this one; it stays one notification
            if (running != null && (fgPkg == null || fgPkg == pkg)) { fgPkg = pkg; nm.cancel(pkg.hashCode()); post(c, PunkInfo.NOTE_DOWNLOADS, n) } else nm.notify(pkg.hashCode(), n)
        }
        /** Bitti (err == null) ya da hata bildirimi */
        @Synchronized
        fun done(c: Context, pkg: String, name: String, err: String?, okText: String? = null) {
            lastPct.remove(pkg); lastAt.remove(pkg)
            if (fgPkg == pkg) { c.getSystemService(NotificationManager::class.java).cancel(PunkInfo.NOTE_DOWNLOADS); releaseFg(pkg) }
            // while the store is on screen its own bar says it: no notification for every finished app
            if (err == null && AppState.foreground) { c.getSystemService(NotificationManager::class.java).cancel(pkg.hashCode()); icons.remove(pkg); return }
            if (!canNotify(c)) return
            channel(c)
            val pi = PendingIntent.getActivity(c, 0, Intent(c, PunkActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            c.getSystemService(NotificationManager::class.java).notify(pkg.hashCode(), NotificationCompat.Builder(c, "punk_downloads")
                .setSmallIcon(if (err == null) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error).setLargeIcon(icons[pkg])
                .setContentTitle(name).setSubText("Punk Store")
                .setContentText(if (err == null) okText ?: t("Kuruldu ✓", "Installed ✓") else t("Hata: ", "Error: ") + err).setOnlyAlertOnce(true).setSilent(err == null).setTimeoutAfter(if (err == null) 60_000L else 0L).setAutoCancel(true).setContentIntent(pi).build())
            icons.remove(pkg)
        }
    }
}
