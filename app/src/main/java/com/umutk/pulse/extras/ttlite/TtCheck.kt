package com.umutk.pulse.extras.ttlite

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.umutk.pulse.QuietChannel
import com.umutk.pulse.R
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/** The hourly check behind the widgets, the usage warnings and the news of a free gift. */
internal object TtCheck {
    private const val HOURLY = "ttlite_check"
    private const val NOW = "ttlite_now"
    private const val FRIDAY = "ttlite_friday"
    private const val WEEK = 7 * 86_400_000L
    /** Friday 2 January 1970, 06:00 in Turkey: the gifts are new every week at that hour. */
    private const val FIRST = 27 * 3_600_000L
    private const val CH = "ttlite_usage"
    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun thresholdName(i: Int) = when (i) { 2 -> tr("Only when used up", "Sadece bitince"); 1 -> tr("90% and used up", "%90 ve bitince"); else -> tr("80%, 90%, used up", "%80, %90, bitince") }
    private fun thresholds(i: Int) = when (i) { 2 -> listOf(100); 1 -> listOf(90, 100); else -> listOf(80, 90, 100) }

    /** The check exists only while a line is signed in. */
    fun sync(c: Context) {
        val wm = WorkManager.getInstance(c.applicationContext)
        if (!TtStore(c).loggedIn()) { wm.cancelUniqueWork(HOURLY); wm.cancelUniqueWork(NOW); wm.cancelUniqueWork(FRIDAY); return }
        wm.enqueueUniquePeriodicWork(HOURLY, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<TtCheckWorker>(1, TimeUnit.HOURS).setConstraints(online).build())
        wm.enqueueUniqueWork(FRIDAY, ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<TtCheckWorker>().setInitialDelay(WEEK - Math.floorMod(System.currentTimeMillis() - FIRST, WEEK) + 120_000L, TimeUnit.MILLISECONDS).setConstraints(online).build())
    }

    /** Once, as soon as there is a connection: a widget was added. */
    fun now(c: Context) {
        if (!TtStore(c).loggedIn()) return
        sync(c)
        WorkManager.getInstance(c.applicationContext).enqueueUniqueWork(NOW, ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<TtCheckWorker>().setConstraints(online).build())
    }

    fun run(c: Context) {
        val s = TtStore(c)
        if (!s.loggedIn()) { TtWidget.update(c); return }
        // the Friday check is laid again after it has run
        sync(c)
        val gen = s.gen
        val api = TtApi(s)
        val notif = s.flag("notif", true)
        runCatching {
            val d = api.usage()
            s.putIn(gen, "snap", d.toString())
            s.putIn(gen, "snapT", System.currentTimeMillis().toString())
            TtWidget.update(c)
            if (gen != s.gen || !notif) return
            val th = thresholds(s.int("nthr", 0))
            for (p in TtRow.parse(d, s.flag("porder", false)).flatMap { it.all }) {
                if (p.unl || p.pct < 0) continue
                val lvl = th.lastOrNull { p.pct >= it } ?: 0
                val k = "al_" + p.key + "_" + Integer.toHexString(p.name.hashCode())
                val prev = s.int(k, 0)
                if (lvl > prev) post(c, k.hashCode(), if (lvl >= 100) tr("${p.name} is used up", "${p.name} bitti") else tr("${p.name}: $lvl% used", "${p.name} %$lvl kullanıldı"),
                    tr("Left: ", "Kalan: ") + p.left + (if (p.total.isEmpty()) "" else " / " + p.total))
                if (lvl != prev) s.putInt(k, lvl)
            }
        }
        if (!notif || !s.flag("nss", true) || gen != s.gen) return
        runCatching {
            val seen = s.get("ssSeen")
            var now = seen
            for ((o, _) in gifts(api.campaigns())) {
                // the same number in a new week is a new gift
                val id = Math.floorDiv(System.currentTimeMillis() - FIRST, WEEK).toString() + ":" + o.str("campaignDetailId").ifEmpty { giftTitle(o) }
                if (o.optBoolean("activated") || "|$id|" in seen) continue
                post(c, 100 + id.hashCode(), tr("Your Sil Süpür gift is ready", "Sil Süpür hakkın hazır"), giftTitle(o))
                now += "|$id|"
            }
            s.putIn(gen, "ssSeen", now.takeLast(600))
        }
    }

    fun canNotify(c: Context) = Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Opens TT Lite: from its widgets and notifications. */
    fun open(c: Context): PendingIntent = PendingIntent.getActivity(c, 7,
        Intent().setComponent(ComponentName(c, "com.umutk.pulse.ExtraToolActivity")).setData(Uri.parse("pulse-ttlite://open")).putExtra("route", "ttlite").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun post(c: Context, id: Int, title: String, text: String) {
        if (!canNotify(c)) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(QuietChannel(CH, tr("Usage", "Kullanım"), NotificationManager.IMPORTANCE_DEFAULT))
        nm.notify(CH, id, NotificationCompat.Builder(c, CH).setSmallIcon(R.drawable.ttlite_ic_stat).setContentTitle(title).setContentText(text)
            .setContentIntent(open(c)).setAutoCancel(true).build())
    }
}

class TtCheckWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        withContext(Dispatchers.IO) { TtCheck.run(applicationContext) }
        return Result.success()
    }
}
