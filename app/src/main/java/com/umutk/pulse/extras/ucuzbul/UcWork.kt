package com.umutk.pulse.extras.ucuzbul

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
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.umutk.pulse.R
import com.umutk.pulse.tr
import kotlinx.coroutines.CancellationException
import java.util.Locale
import java.util.concurrent.TimeUnit

/** The followed products are priced again every three hours; a lower price or a reached target gives a notification. */
internal object UcWork {
    const val EXTRA = "ucuzbul_url"
    private const val NAME = "ucuzbul_check"
    private const val CH = "ucuzbul_price"

    /** The job exists only while something is followed. */
    fun sync(c: Context) {
        val wm = WorkManager.getInstance(c.applicationContext)
        if (UcStore.load(c).isEmpty()) { wm.cancelUniqueWork(NAME); return }
        wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<UcCheckWorker>(3, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
    }

    suspend fun checkAll(c: Context) {
        for (t in UcStore.load(c)) try {
            val m = compare(t.title, null).offers.firstOrNull() ?: continue
            val old = UcStore.find(c, t.url)?.last ?: continue // no longer followed
            UcStore.record(c, t.url, m.price)
            if (m.price < old - 0.5 || (t.target > 0 && m.price <= t.target && old > t.target)) notify(c, t, m, old)
        } catch (e: CancellationException) { throw e } catch (e: Exception) { /* the next product may still work */ }
    }

    fun canNotify(c: Context) = Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun notify(c: Context, t: Tracked, m: Offer, old: Double) {
        if (!canNotify(c)) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(CH, tr("Price drops", "Fiyat düşüşü"), NotificationManager.IMPORTANCE_DEFAULT))
        val id = t.url.hashCode()
        // the data makes each product's request its own, so a tap opens that product and not the page that is already open
        val i = Intent().setComponent(ComponentName(c, "com.umutk.pulse.ExtraToolActivity")).setData(Uri.parse("pulse-ucuzbul://item/$id"))
            .putExtra("route", "ucuzbul").putExtra(EXTRA, t.url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val pct = if (old > 0) " (↓ %" + String.format(Locale.US, "%.1f", (1 - m.price / old) * 100) + ")" else ""
        nm.notify(CH, id, NotificationCompat.Builder(c, CH).setSmallIcon(R.drawable.ucuzbul_ic_stat).setContentTitle(t.title.take(60))
            .setContentText(tl(m.price) + " · " + m.shop + pct).setContentIntent(pi).setAutoCancel(true).build())
    }
}

class UcCheckWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        Uc.init(applicationContext)
        UcWork.checkAll(applicationContext)
        return Result.success()
    }
}
