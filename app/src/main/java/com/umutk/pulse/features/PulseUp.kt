package com.umutk.pulse.features

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pulse as its own UnifiedPush distributor, so no other app (ntfy) is needed: an app that speaks UnifiedPush asks Pulse for an address, Pulse makes a private
 * random topic for it on a ntfy server (ntfy.sh by default, nothing for the person to set up or subscribe to) and keeps one connection open for all of them;
 * what comes in is handed on to the app. The server is a setting in [PulseUp.server].
 */
object PulseUp {
    const val SERVER_DEFAULT = "https://ntfy.sh"
    private fun p(c: Context) = c.getSharedPreferences("pulseup", Context.MODE_PRIVATE)
    fun server(c: Context): String = (p(c).getString("server", SERVER_DEFAULT) ?: SERVER_DEFAULT).trimEnd('/')
    fun setServer(c: Context, s: String) { p(c).edit().putString("server", s.trim().ifEmpty { SERVER_DEFAULT }).apply() }

    /** token -> (app package, topic) */
    fun subs(c: Context): Map<String, Pair<String, String>> = runCatching {
        val o = JSONObject(p(c).getString("subs", "{}") ?: "{}")
        o.keys().asSequence().associateWith { k -> o.getJSONObject(k).let { it.getString("app") to it.getString("topic") } }
    }.getOrDefault(emptyMap())
    private fun save(c: Context, m: Map<String, Pair<String, String>>) {
        val o = JSONObject(); m.forEach { (t, v) -> o.put(t, JSONObject().put("app", v.first).put("topic", v.second)) }
        p(c).edit().putString("subs", o.toString()).apply()
    }
    fun add(c: Context, token: String, app: String): String {
        val m = subs(c).toMutableMap()
        val topic = m[token]?.second ?: ("pulse-" + java.util.UUID.randomUUID().toString().replace("-", ""))
        m[token] = app to topic; save(c, m); return topic
    }
    fun remove(c: Context, token: String) { save(c, subs(c) - token) }
    fun endpoint(c: Context, topic: String) = "${server(c)}/$topic?up=1"

    fun start(c: Context) {
        if (subs(c).isEmpty()) { c.stopService(Intent(c, PulseUpService::class.java)); return }
        runCatching { androidx.core.content.ContextCompat.startForegroundService(c, Intent(c, PulseUpService::class.java)) }
    }

    /** A message for an app: UnifiedPush's connector action, with the body as bytes and as text (the older connectors read the text). */
    fun deliver(c: Context, app: String, token: String, body: ByteArray) {
        c.sendBroadcast(Intent("org.unifiedpush.android.connector.MESSAGE").setPackage(app)
            .putExtra("token", token).putExtra("bytesMessage", body).putExtra("message", String(body)).putExtra("id", java.util.UUID.randomUUID().toString()))
    }
}

/** UnifiedPush's REGISTER / UNREGISTER from the apps, and the phone starting up. */
class PulseUpReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val app = c.applicationContext
        when (i.action) {
            "org.unifiedpush.android.distributor.REGISTER" -> {
                val token = i.getStringExtra("token") ?: return
                // the newer connector names itself with a PendingIntent of its own ("pi"), the older one in "application"
                @Suppress("DEPRECATION") val pkg = i.getParcelableExtra<android.app.PendingIntent>("pi")?.creatorPackage ?: i.getStringExtra("application") ?: return
                val topic = PulseUp.add(app, token, pkg)
                app.sendBroadcast(Intent("org.unifiedpush.android.connector.NEW_ENDPOINT").setPackage(pkg)
                    .putExtra("token", token).putExtra("endpoint", PulseUp.endpoint(app, topic)))
                PulseUp.start(app)
            }
            "org.unifiedpush.android.distributor.UNREGISTER" -> {
                val token = i.getStringExtra("token") ?: return
                val pkg = PulseUp.subs(app)[token]?.first
                PulseUp.remove(app, token)
                if (pkg != null) app.sendBroadcast(Intent("org.unifiedpush.android.connector.UNREGISTERED").setPackage(pkg).putExtra("token", token))
                PulseUp.start(app)
            }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> PulseUp.start(app)
        }
    }
}

/**
 * `unifiedpush://link`: how an app (a browser too) finds the phone's distributor and takes it by itself, with no choosing. The answer carries
 * a PendingIntent of Pulse's, which tells the app who answered.
 */
class PulseUpLinkActivity : android.app.Activity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        val pi = android.app.PendingIntent.getBroadcast(this, 0, Intent("com.umutk.pulse.PUSH_LINK").setPackage(packageName), android.app.PendingIntent.FLAG_IMMUTABLE)
        setResult(RESULT_OK, Intent().putExtra("pi", pi))
        finish()
    }
}

/** One open connection to the server for every topic: lines of JSON, a "message" event for each push. Comes back by itself after a break. */
class PulseUpService : Service() {
    @Volatile private var run = false
    private var thread: Thread? = null
    @Volatile private var conn: HttpURLConnection? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("pulseup", com.umutk.pulse.tr("Push", "Anlık bildirim"), NotificationManager.IMPORTANCE_MIN))
        val n = (if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "pulseup") else @Suppress("DEPRECATION") Notification.Builder(this))
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim).setContentTitle("Pulse").setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(7411, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(7411, n)
        if (thread?.isAlive != true) {
            run = true
            thread = Thread { loop() }.also { it.isDaemon = true; it.start() }
        } else runCatching { conn?.disconnect() }   // the topics changed: reconnect with the new list
        return START_STICKY
    }

    private fun loop() {
        var wait = 2000L
        while (run) {
            val subs = PulseUp.subs(this)
            if (subs.isEmpty()) { stopSelf(); return }
            val byTopic = subs.entries.groupBy({ it.value.second }, { it.key to it.value.first })
            try {
                val c = URL(PulseUp.server(this) + "/" + byTopic.keys.joinToString(",") + "/json").openConnection() as HttpURLConnection
                conn = c; c.connectTimeout = 15000; c.readTimeout = 0
                BufferedReader(InputStreamReader(c.inputStream, Charsets.UTF_8)).use { r ->
                    wait = 2000L
                    while (run) {
                        val line = r.readLine() ?: break
                        val o = runCatching { JSONObject(line) }.getOrNull() ?: continue
                        if (o.optString("event") != "message") continue
                        // a binary body (an encrypted web push) comes as base64
                        val body = if (o.optString("encoding") == "base64") runCatching { android.util.Base64.decode(o.optString("message"), android.util.Base64.DEFAULT) }.getOrNull() ?: continue else o.optString("message").toByteArray()
                        byTopic[o.optString("topic")]?.forEach { (token, app) -> PulseUp.deliver(this, app, token, body) }
                    }
                }
            } catch (_: Throwable) { }
            if (run) { runCatching { Thread.sleep(wait) }; wait = (wait * 2).coerceAtMost(60_000L) }
        }
    }

    override fun onDestroy() { run = false; runCatching { conn?.disconnect() }; super.onDestroy() }
}
