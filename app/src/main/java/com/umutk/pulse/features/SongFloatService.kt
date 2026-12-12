package com.umutk.pulse.features

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.umutk.pulse.MainActivity
import com.umutk.pulse.R
import com.umutk.pulse.tr

/**
 * Song search from the quick panel without opening Pulse: a small floating pill listens (Shazam's fingerprint, then AudD/ACRCloud),
 * shows the song for a few seconds and fades; the result also stays as a notification that can be swiped away.
 */
class SongFloatService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private var pill: LinearLayout? = null
    private var label: TextView? = null
    @Volatile private var cancel = false
    @Volatile private var running = false

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (running) { cancel = true; return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(CH, tr("Song search", "Şarkı bul"), NotificationManager.IMPORTANCE_LOW))
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(android.app.NotificationChannel(CH_DONE, tr("Found songs", "Bulunan şarkılar"), NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null) })
        val n = note(CH, tr("Listening…", "Dinleniyor…"), "", null)
        runCatching {
            if (Build.VERSION.SDK_INT >= 30) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) else startForeground(ID, n)
        }.onFailure { openPage(); stopSelf(); return START_NOT_STICKY }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { openPage(); stopSelf(); return START_NOT_STICKY }
        showPill(tr("Listening…", "Dinleniyor…"))
        running = true; cancel = false; searching = true
        Thread {
            val turkish = tr("en", "tr") == "tr"
            val m = runCatching {
                SongId.listenFree(turkish, { cancel }) { lv -> main.post { label?.alpha = .6f + (lv * 3f).coerceAtMost(.4f) } }
                    ?.let { SongId.Match(it.title, it.artist, it.album, it.link, it.cover) }
                    ?: run {
                        if (cancel || SongId.lastPcm.size < 16_000 * 3) null
                        else {
                            main.post { label?.text = tr("Searching…", "Aranıyor…") }
                            val wav = SongId.wavOf(SongId.lastPcm)
                            runCatching { SongId.identify(this, SongId.key(this), wav) }.getOrNull()
                                ?: if (SongId.acrKey(this).isNotBlank()) runCatching { SongId.identifyAcr(this, wav) }.getOrNull() else null
                        }
                    }
            }.getOrNull()
            if (m != null) SongHistory.add(this, m)
            // nothing found: what was heard is kept and asked again in the background (when online, through other services)
            val miss = if (m == null && !cancel) SongRetry.afterMiss(this) else null
            main.post { done(m, miss) }
        }.start()
        return START_NOT_STICKY
    }

    private fun done(m: SongId.Match?, miss: String? = null) {
        running = false; searching = false
        val nm = getSystemService(NotificationManager::class.java)
        val text = m?.let { listOf(it.title, it.artist).filter { s -> s.isNotBlank() }.joinToString(" · ") } ?: miss ?: tr("No match", "Eşleşme yok")
        if (m != null) SongRetry.notifyFound(this, m)
        label?.text = text
        pill?.let { p -> p.animate().setStartDelay(3500).alpha(0f).setDuration(600).withEndAction { removePill(); stopSelf() }.start() } ?: stopSelf()
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
    }

    private fun note(ch: String, title: String, text: String, m: SongId.Match?): Notification {
        val open = PendingIntent.getActivity(this, 7302, Intent(this, MainActivity::class.java).putExtra("start", "toolkit:song").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, ch) else @Suppress("DEPRECATION") Notification.Builder(this)
        b.setSmallIcon(R.drawable.ic_notif_music).setContentTitle(title).setContentText(text).setContentIntent(open).setAutoCancel(true)
        if (m == null) b.setOngoing(true)
        else m.link.takeIf { it.startsWith("http") }?.let { l ->
            val pi = PendingIntent.getActivity(this, 7303, Intent(Intent.ACTION_VIEW, android.net.Uri.parse(l)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
            @Suppress("DEPRECATION") b.addAction(Notification.Action.Builder(0, tr("Open", "Aç"), pi).build())
        }
        return b.build()
    }

    private fun showPill(text: String) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) return
        val d = resources.displayMetrics.density
        val wm = getSystemService(WindowManager::class.java)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding((14 * d).toInt(), (10 * d).toInt(), (18 * d).toInt(), (10 * d).toInt())
            background = GradientDrawable().apply { cornerRadius = 28 * d; setColor(0xEE111111.toInt()); setStroke((1 * d).toInt(), 0x33FFFFFF) }
            elevation = 8 * d
            addView(ImageView(context).apply { setImageResource(R.drawable.ic_notif_music); setColorFilter(Color.WHITE) }, LinearLayout.LayoutParams((22 * d).toInt(), (22 * d).toInt()))
            val t = TextView(context).apply { setTextColor(Color.WHITE); textSize = 14f; this.text = text; maxLines = 2; setPadding((10 * d).toInt(), 0, 0, 0) }
            addView(t); label = t
            setOnClickListener { if (running) cancel = true else { removePill(); stopSelf() } }
            alpha = 0f; translationY = -20 * d
        }
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = (64 * d).toInt()
        }
        if (runCatching { wm.addView(row, lp) }.isSuccess) { pill = row; row.animate().alpha(1f).translationY(0f).setDuration(220).start() }
    }

    private fun removePill() { pill?.let { p -> runCatching { getSystemService(WindowManager::class.java).removeView(p) } }; pill = null; label = null }

    private fun openPage() { SongId.autoListen = true; runCatching { startActivity(Intent(this, MainActivity::class.java).putExtra("start", "toolkit:song").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    override fun onDestroy() { cancel = true; removePill(); super.onDestroy() }

    companion object {
        private const val CH = "song_float"
        private const val CH_DONE = "song_found"
        private const val ID = 7310
        private const val ID_DONE = 7311
        @Volatile var searching = false
        fun start(c: Context) {
            val i = Intent(c, SongFloatService::class.java)
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
        }
    }
}
