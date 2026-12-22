package com.umutk.pulse.extras.rotabul

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.umutk.pulse.ExtraToolActivity
import com.umutk.pulse.Opt
import com.umutk.pulse.R
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** The price alarms: every few hours the watched routes are priced again. The job is persisted, so it goes on after a restart of the phone. */
class AlarmJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        runCatching { Opt.load(this) } // the language of the notifications
        Store.init(this)
        if (Store.alarms.none { it.on }) return false
        job = scope.launch {
            runCatching { checkAll(this@AlarmJob) }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean { job?.cancel(); return true }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    companion object {
        private const val ID = 74711
        const val CH = "rotabul_price"

        fun schedule(ctx: Context) {
            val js = ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (Store.alarms.none { it.on }) { js.cancel(ID); return }
            val every = Store.settings.alarmHours.coerceIn(1, 24) * 3600_000L
            // already waiting with the same period: scheduling it again would start its period from the beginning at every opening
            if (js.allPendingJobs.any { it.id == ID && it.isPeriodic && it.intervalMillis == every }) return
            runCatching {
                js.schedule(JobInfo.Builder(ID, ComponentName(ctx, AlarmJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(every).setPersisted(ctx.checkCallingOrSelfPermission(android.Manifest.permission.RECEIVE_BOOT_COMPLETED) == android.content.pm.PackageManager.PERMISSION_GRANTED).build())
            }
        }

        suspend fun checkAll(ctx: Context) {
            channel(ctx)
            for (a in Store.alarms.toList()) {
                // a day that has passed has no price any more
                if (!a.on || a.q.date < java.time.LocalDate.now().toString()) continue
                val p = Engine.quickPrice(ctx, a.q) ?: continue
                val idx = Store.alarms.indexOfFirst { it.id == a.id }
                if (idx < 0) continue
                val prev = a.last
                // the row as it is now: it may have been switched off while the price was read
                Store.alarms[idx] = Store.alarms[idx].copy(last = p, checked = System.currentTimeMillis(), hist = (a.hist + p).takeLast(30))
                Store.record(a.q, p)
                Store.save()
                when {
                    p <= a.target -> notify(ctx, a, tr("Target price reached: ${money(p)}", "Hedef fiyat yakalandı: ${money(p)}"), a.q.label() + tr(" · target ", " · hedef ") + money(a.target))
                    prev > 0 && p < prev * 0.98 -> notify(ctx, a, tr("Price dropped ↓ ${money(p)}", "Fiyat düştü ↓ ${money(p)}"), a.q.label() + tr(" · was ", " · önce ") + money(prev))
                    a.rise && prev > 0 && p > prev * 1.05 -> notify(ctx, a, tr("Price rose ↑ ${money(p)}", "Fiyat yükseldi ↑ ${money(p)}"), a.q.label() + tr(" · was ", " · önce ") + money(prev))
                }
            }
        }

        private fun nm(ctx: Context) = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        private fun channel(ctx: Context) {
            if (Build.VERSION.SDK_INT >= 26) nm(ctx).createNotificationChannel(NotificationChannel(CH, tr("Price alarms", "Fiyat alarmları"), NotificationManager.IMPORTANCE_HIGH))
        }

        private fun notify(ctx: Context, a: Alarm, title: String, text: String) {
            // "notif_open" is an extra ExtraToolActivity already knows: the page still counts as a plain start (one card in the recent apps)
            val open = Intent(ctx, ExtraToolActivity::class.java).putExtra("route", "rotabul").putExtra("notif_open", "alarms").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val pi = PendingIntent.getActivity(ctx, 74711, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = NotificationCompat.Builder(ctx, CH).setSmallIcon(R.drawable.rotabul_notif).setContentTitle(title).setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH).setContentIntent(pi).setAutoCancel(true).build()
            runCatching { nm(ctx).notify("rotabul", a.id.toInt(), n) }
        }
    }
}
