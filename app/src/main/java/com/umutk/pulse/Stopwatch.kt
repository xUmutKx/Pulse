package com.umutk.pulse

import android.content.Context
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Stopwatch time kept in preferences: the Toolkit page and the Quick Settings tile share one clock, and it survives a restart. */
object Stopwatch {
    private fun p(c: Context) = c.getSharedPreferences("p", Context.MODE_PRIVATE)

    /** Time counted before the current run; [sw_start] is the wall-clock start of the current run, 0 when stopped. */
    fun running(c: Context) = p(c).getLong("sw_start", 0L) > 0L

    fun elapsed(c: Context): Long {
        val s = p(c)
        val st = s.getLong("sw_start", 0L)
        return s.getLong("sw_base", 0L) + if (st > 0L) System.currentTimeMillis() - st else 0L
    }

    fun toggle(c: Context) {
        val now = System.currentTimeMillis()
        val s = p(c)
        val st = s.getLong("sw_start", 0L)
        if (st > 0L) s.edit().putLong("sw_base", s.getLong("sw_base", 0L) + now - st).putLong("sw_start", 0L).apply()
        else s.edit().putLong("sw_start", now).apply()
        note(c)
    }

    fun reset(c: Context) { p(c).edit().putLong("sw_base", 0L).putLong("sw_start", 0L).apply(); note(c) }

    private const val NOTE_ID = 4131
    private const val CHANNEL = "pulse_stopwatch"
    const val ACT_TOGGLE = "com.umutk.pulse.stopwatch.TOGGLE"
    const val ACT_RESET = "com.umutk.pulse.stopwatch.RESET"

    /**
     * The stopwatch as a live notification while it runs or holds a time: on Android 16 it is the chip beside the clock (it ticks by
     * itself, nothing is posted every second), with pause / resume and reset. Gone after a reset.
     */
    fun note(c: Context) {
        val nm = c.getSystemService(android.app.NotificationManager::class.java) ?: return
        val ms = elapsed(c)
        val run = running(c)
        if (!run && ms <= 0L) { runCatching { nm.cancel(NOTE_ID) }; return }
        LiveNote.channel(c, CHANNEL, tr("Stopwatch", "Kronometre"))
        fun act(a: String, rq: Int) = android.app.PendingIntent.getBroadcast(c, rq, android.content.Intent(c, StopwatchNoteReceiver::class.java).setAction(a),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        val open = c.packageManager.getLaunchIntentForPackage(c.packageName)?.let {
            android.app.PendingIntent.getActivity(c, 4132, it, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val shown = clock(ms).substringBeforeLast('.')
        val b = androidx.core.app.NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_qs_stopwatch)
            .setContentTitle(tr("Stopwatch", "Kronometre"))
            .setOngoing(run).setOnlyAlertOnce(true).setSilent(true)
            .setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(androidx.core.app.NotificationCompat.CATEGORY_STOPWATCH)
            .addAction(0, if (run) tr("Pause", "Duraklat") else tr("Resume", "Devam"), act(ACT_TOGGLE, 4133))
            .addAction(0, tr("Reset", "Sıfırla"), act(ACT_RESET, 4134))
        if (open != null) b.setContentIntent(open)
        if (run) b.setUsesChronometer(true).setWhen(System.currentTimeMillis() - ms).setShowWhen(true)
        else b.setUsesChronometer(false).setShowWhen(false).setContentText(tr("Paused", "Duraklatıldı") + " · " + shown)
        var n = b.build()
        n = if (run) LiveNote.promote(c, n, shown, System.currentTimeMillis() - ms, countDown = false)
            else LiveNote.promote(c, n, shown)
        runCatching { nm.notify(NOTE_ID, n) }
    }

    /** mm:ss.cc, with hours in front from the first hour on. */
    fun clock(ms: Long): String { val t = ms / 10; return if (t >= 360000) "%d:%02d:%02d.%02d".format(t / 360000, t / 6000 % 60, t / 100 % 60, t % 100) else "%02d:%02d.%02d".format(t / 6000, t / 100 % 60, t % 100) }
}

/** Quick Settings tile: a tap starts or stops the stopwatch right there, without opening the app. The line under the name shows the time. */
@androidx.annotation.RequiresApi(24)
class StopwatchTile : TileService() {
    private val main = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() { paint(); main.postDelayed(this, 1000) }
    }

    override fun onStartListening() { Opt.load(this); paint(); restartTicking() }
    override fun onStopListening() { main.removeCallbacks(tick) }

    override fun onClick() { try { click0() } finally { com.umutk.pulse.features.TilePop.play(this) } }
    private fun click0() {
        Stopwatch.toggle(this)
        paint()
        restartTicking()
    }

    private fun restartTicking() {
        main.removeCallbacks(tick)
        if (Stopwatch.running(this)) main.postDelayed(tick, 1000)
    }

    private fun paint() {
        qsTile?.apply {
            val on = Stopwatch.running(this@StopwatchTile)
            state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            icon = Icon.createWithResource(this@StopwatchTile, if (on) R.drawable.qs_pause else R.drawable.qs_play)
            label = tr("Stopwatch", "Kronometre")
            subtitleCompat = Stopwatch.clock(Stopwatch.elapsed(this@StopwatchTile))
            updateTile()
        }
    }
}

/** The stopwatch notification's buttons. */
class StopwatchNoteReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(c: Context, i: android.content.Intent) {
        when (i.action) {
            Stopwatch.ACT_TOGGLE -> Stopwatch.toggle(c)
            Stopwatch.ACT_RESET -> Stopwatch.reset(c)
        }
        if (android.os.Build.VERSION.SDK_INT >= 24) runCatching { TileService.requestListeningState(c, android.content.ComponentName(c, StopwatchTile::class.java)) }
    }
}
