package com.umutk.pulse.extras.ai

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import com.umutk.pulse.QuietChannel
import com.umutk.pulse.tr
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** One thing the agent did, shown under its answer: an icon key, a short line, and how it went (0 going on, 1 done, 2 failed). */
class AiStep(val icon: String, text: String, state: Int = 0) {
    var text by mutableStateOf(text)
    var state by mutableStateOf(state)
}

/** A question of the agent for the person: shown as a card in the chat and, when the chat is not in front, over the other apps. */
class AiQuestion(val title: String, val detail: String, val choices: List<String>, private val done: CompletableDeferred<String>) {
    fun answer(s: String) { done.complete(s) }
}

/**
 * The answers being written. They belong to the app, not to the screen: closing the chat, or Pulse, does not stop them. A quiet notification with Stop
 * stands while one runs, so Android leaves it alone.
 */
object AiRuns {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val jobs = LinkedHashSet<Job>()
    /** The question waiting for an answer. */
    var question by mutableStateOf<AiQuestion?>(null); private set
    /** The chat is on the screen: its own card is enough. */
    @Volatile var chatShown = 0

    fun launch(c: Context, block: suspend CoroutineScope.() -> Unit): Job {
        val app = c.applicationContext
        val j = scope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY, block = block)
        synchronized(jobs) { jobs += j }
        AiRunService.start(app)
        j.invokeOnCompletion {
            val none = synchronized(jobs) { jobs -= j; jobs.isEmpty() }
            if (none) app.stopService(Intent(app, AiRunService::class.java))
        }
        j.start()
        return j
    }

    fun stopAll() { synchronized(jobs) { jobs.toList() }.forEach { it.cancel() } }

    /** Asks and waits. Stopping the run takes the question away. */
    suspend fun ask(title: String, detail: String, choices: List<String>): String {
        val d = CompletableDeferred<String>()
        val q = AiQuestion(title, detail, choices, d)
        question = q
        if (chatShown <= 0) AiHands.live?.card(q)
        try { return d.await() } finally { if (question === q) question = null; AiHands.live?.card(null) }
    }
}

/** Keeps Pulse alive while Pulse AI answers or works on the phone (see [AiRuns]). */
class AiRunService : Service() {
    companion object {
        fun start(c: Context) { runCatching { androidx.core.content.ContextCompat.startForegroundService(c, Intent(c, AiRunService::class.java)) } }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(QuietChannel("ai_run", tr("Pulse AI is working", "Pulse AI çalışıyor"), NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 2, Intent(this, AiRunService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val open = PendingIntent.getActivity(this, 3, Intent().setClassName(this, "com.umutk.pulse.ExtraToolActivity").putExtra("route", "ai").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n: Notification = NotificationCompat.Builder(this, "ai_run").setSmallIcon(android.R.drawable.stat_notify_chat).setOngoing(true).setSilent(true)
            .setContentTitle(tr("Pulse AI is working", "Pulse AI çalışıyor")).setContentIntent(open).addAction(0, tr("Stop", "Durdur"), stop).build()
        runCatching { if (Build.VERSION.SDK_INT >= 29) startForeground(7466, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(7466, n) }.onFailure { stopSelf() }
    }

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "stop") { AiRuns.stopAll(); stopSelf() }
        return START_NOT_STICKY
    }

    // Android 15 gives this kind of service a daily limit: it ends quietly there
    override fun onTimeout(startId: Int, fgsType: Int) { stopSelf() }
}
