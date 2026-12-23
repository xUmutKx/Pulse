package com.umutk.pulse.extras.ytx

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/** Turns the periodic new-video check on or off to match the setting and the subscriptions. */
object NewVideoNotify {
    private const val NAME = "ytx_new_videos"

    fun sync(context: Context) {
        runCatching {
            val app = context.applicationContext
            val prefs = app.getSharedPreferences("ytx_subs", Context.MODE_PRIVATE)
            val on = prefs.getBoolean("notify", true) && prefs.getBoolean("local", true) && LocalSubs.read(app).first.isNotEmpty()
            val work = WorkManager.getInstance(app)
            if (!on) { work.cancelUniqueWork(NAME); return }
            // every three hours, only with a network and a battery that is not low: the system batches it with other work
            val request = PeriodicWorkRequestBuilder<NewVideoWorker>(3, TimeUnit.HOURS, 1, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build())
                .build()
            work.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}

/** Reads each subscribed channel's RSS feed and notifies about uploads newer than the last one seen. Uses nothing of the YouTube client's start-up. */
class NewVideoWorker(private val app: Context, params: WorkerParameters) : CoroutineWorker(app, params) {
    override suspend fun doWork(): Result = coroutineScope {
        val channels = LocalSubs.read(app).first
        if (channels.isEmpty()) return@coroutineScope Result.success()
        val stateFile = File(app.filesDir, "ytx_notified.json")
        val state = runCatching { JSONObject(stateFile.readText()) }.getOrDefault(JSONObject())
        val gate = Semaphore(4)
        val answers = channels.map { ch -> async(Dispatchers.IO) { gate.withPermit { ch to ChannelRss.uploads(ch) } } }.awaitAll()
        val cut = System.currentTimeMillis() - 48L * 3_600_000L
        val fresh = ArrayList<Upload>()
        for ((ch, list) in answers) {
            if (list.isNullOrEmpty()) continue
            val last = state.optLong(ch.id, -1L)
            // a channel seen for the first time only sets its mark: its older videos are not news
            if (last >= 0) fresh += list.filter { it.publishedMs > last && it.publishedMs > cut }
            state.put(ch.id, maxOf(last, list.maxOf { it.publishedMs }))
        }
        runCatching { stateFile.writeText(state.toString()) }
        val blocked = BlockWords.read(app)
        val news = fresh.filter { !blocked.hides(it.video) }.sortedByDescending { it.publishedMs }.take(6)
        if (news.isNotEmpty()) show(news)
        Result.success()
    }

    @SuppressLint("MissingPermission")
    private fun show(list: List<Upload>) {
        val manager = NotificationManagerCompat.from(app)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT).setName(tr("New videos", "Yeni videolar")).build(),
        )
        list.asReversed().forEach { u ->
            val open = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=${u.video.id}"))
                .setClassName(app.packageName, "com.umutk.pulse.extras.ytx.YtxActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val tap = PendingIntent.getActivity(app, u.video.id.hashCode(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val note = NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_play)
                .setContentTitle(u.video.channel)
                .setContentText(u.video.title)
                .setStyle(NotificationCompat.BigTextStyle().bigText(u.video.title))
                .setWhen(u.publishedMs)
                .setShowWhen(true)
                .setAutoCancel(true)
                .setGroup(CHANNEL)
                .setContentIntent(tap)
                .build()
            runCatching { manager.notify(u.video.id, 7310, note) }
        }
    }

    private companion object {
        const val CHANNEL = "ytx_new_videos"
    }
}
