package com.umutk.pulse.extras.routine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.umutk.pulse.ExtraToolActivity
import com.umutk.pulse.R
import com.umutk.pulse.tr

/** Watches the phone while a routine that is on needs it, and holds the app awake while one runs; gone otherwise. */
class RoService : Service() {
    private val ui = Handler(Looper.getMainLooper())
    private var got: BroadcastReceiver? = null; private var net: ConnectivityManager.NetworkCallback? = null; private var ears: SensorEventListener? = null; private var polls = false
    private var kinds = emptySet<String>()
    override fun onBind(i: Intent?): IBinder? = null
    override fun onCreate() { super.onCreate(); live = this; RoStore.open(this) }
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val ok = runCatching { if (Build.VERSION.SDK_INT >= 34) startForeground(NOTE, note(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(NOTE, note()) }.isSuccess
        if (!ok) { stopSelf(); return START_NOT_STICKY }
        refresh(); return if (RoEngine.watching()) START_STICKY else START_NOT_STICKY
    }
    override fun onDestroy() { live = null; drop(); ui.removeCallbacksAndMessages(null); super.onDestroy() }

    private fun note(): Notification {
        if (Build.VERSION.SDK_INT >= 26) (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(NotificationChannel(CH, tr("Routines", "Rutinler"), NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false) })
        val p = PendingIntent.getActivity(this, 0, Intent(this, ExtraToolActivity::class.java).putExtra("route", "routines").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        return NotificationCompat.Builder(this, CH).setSmallIcon(R.drawable.launch_routine_note).setContentTitle(tr("Routines", "Rutinler")).setPriority(NotificationCompat.PRIORITY_MIN).setOngoing(true).setShowWhen(false).setContentIntent(p).build()
    }

    private fun drop() {
        got?.let { runCatching { unregisterReceiver(it) } }; got = null
        net?.let { n -> runCatching { (getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager).unregisterNetworkCallback(n) } }; net = null
        ears?.let { (getSystemService(SENSOR_SERVICE) as SensorManager).unregisterListener(it) }; ears = null
        polls = false; ui.removeCallbacks(poll); kinds = emptySet()
    }

    /** Listens to exactly what the routines that are on ask for. */
    internal fun refresh() {
        val want = RoStore.list.value.filter { it.on }.flatMap { it.starts }.map { it.kind }.filter { "watch" in (Kinds.start(it)?.needs ?: emptyList()) }.toSet()
        if (want.isEmpty() && RoEngine.running.isEmpty()) { drop(); runCatching { @Suppress("DEPRECATION") stopForeground(true) }; stopSelf(); return }
        if (want == kinds) return
        drop(); kinds = want; if (want.isEmpty()) return
        val f = IntentFilter()
        if ("plug" in want) { f.addAction(Intent.ACTION_POWER_CONNECTED); f.addAction(Intent.ACTION_POWER_DISCONNECTED) }
        if ("level" in want) f.addAction(Intent.ACTION_BATTERY_CHANGED)
        if ("bt" in want) { f.addAction(BluetoothDevice.ACTION_ACL_CONNECTED); f.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED) }
        if ("jack" in want) f.addAction(AudioManager.ACTION_HEADSET_PLUG)
        if ("air" in want) f.addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        if ("screen" in want || "app" in want) { f.addAction(Intent.ACTION_SCREEN_ON); f.addAction(Intent.ACTION_SCREEN_OFF); f.addAction(Intent.ACTION_USER_PRESENT) }
        if ("ringer" in want) f.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        val r = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { runCatching { heard(i, isInitialStickyBroadcast) } } }
        if (f.countActions() > 0) { ContextCompat.registerReceiver(this, r, f, ContextCompat.RECEIVER_EXPORTED); got = r }
        // only the phone itself may tell of a message
        if ("sms" in want) { ContextCompat.registerReceiver(this, r, IntentFilter("android.provider.Telephony.SMS_RECEIVED"), "android.permission.BROADCAST_SMS", null, ContextCompat.RECEIVER_EXPORTED); got = r }
        if ("pkg" in want) { val g = IntentFilter().apply { addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED); addDataScheme("package") }; ContextCompat.registerReceiver(this, r, g, ContextCompat.RECEIVER_EXPORTED); got = r }
        if ("wifi" in want) wifi()
        if ("shake" in want || "face" in want) sense("shake" in want, "face" in want)
        if ("app" in want) { polls = true; front = null; seen = System.currentTimeMillis(); ui.post(poll) }
    }

    private var pct = -1
    private fun heard(i: Intent, old: Boolean) { val c = this
        fun state(kind: String, on: Boolean) = RoEngine.event(c, kind) { it.s("to", "on") == if (on) "on" else "off" }
        when (i.action) {
            Intent.ACTION_POWER_CONNECTED -> state("plug", true); Intent.ACTION_POWER_DISCONNECTED -> state("plug", false)
            Intent.ACTION_BATTERY_CHANGED -> { val n = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1); val o = pct; pct = n
                if (o >= 0 && o != n) RoEngine.event(c, "level", mapOf("battery" to "$n")) { b -> val at = b.i("pct", 20); if (b.s("dir", "below") == "below") o > at && n <= at else o < at && n >= at } }
            BluetoothDevice.ACTION_ACL_CONNECTED, BluetoothDevice.ACTION_ACL_DISCONNECTED -> { val on = i.action == BluetoothDevice.ACTION_ACL_CONNECTED
                @Suppress("DEPRECATION") val d = i.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE); val n = runCatching { d?.name }.getOrNull().orEmpty()
                RoEngine.event(c, "bt", mapOf("device" to n)) { b -> b.s("to", "on") == (if (on) "on" else "off") && b.s("name").let { it.isEmpty() || n.contains(it, true) } } }
            AudioManager.ACTION_HEADSET_PLUG -> if (!old) state("jack", i.getIntExtra("state", 0) == 1)
            Intent.ACTION_AIRPLANE_MODE_CHANGED -> state("air", i.getBooleanExtra("state", false))
            Intent.ACTION_SCREEN_ON -> { if (polls) { ui.removeCallbacks(poll); ui.post(poll) }; RoEngine.event(c, "screen") { it.s("to", "on") == "on" } }
            Intent.ACTION_SCREEN_OFF -> { ui.removeCallbacks(poll); RoEngine.event(c, "screen") { it.s("to") == "off" } }
            Intent.ACTION_USER_PRESENT -> RoEngine.event(c, "screen") { it.s("to") == "unlock" }
            AudioManager.RINGER_MODE_CHANGED_ACTION -> if (!old) { val m = RoPhone.ringer(c); RoEngine.event(c, "ringer") { it.s("to", "silent") == m } }
            "android.provider.Telephony.SMS_RECEIVED" -> { val m = android.provider.Telephony.Sms.Intents.getMessagesFromIntent(i) ?: return; val from = m.firstOrNull()?.displayOriginatingAddress.orEmpty(); val text = m.joinToString("") { it.displayMessageBody.orEmpty() }
                RoEngine.event(c, "sms", mapOf("from" to from, "text" to text)) { b -> b.s("from").let { it.isEmpty() || from.replace(" ", "").contains(it.replace(" ", ""), true) } && b.s("has").let { it.isEmpty() || text.contains(it, true) } } }
            Intent.ACTION_PACKAGE_ADDED, Intent.ACTION_PACKAGE_REMOVED -> if (!i.getBooleanExtra(Intent.EXTRA_REPLACING, false)) { val p = i.data?.schemeSpecificPart.orEmpty(); val on = i.action == Intent.ACTION_PACKAGE_ADDED; RoEngine.event(c, "pkg", mapOf("app" to RoPhone.appName(c, p))) { it.s("to", "on") == if (on) "on" else "off" } }
        }
    }

    private fun wifi() { val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager; val on = HashSet<Network>(); var name = RoPhone.ssid(this); var first = true; ui.postDelayed({ first = false }, 2000)
        fun tell(state: String) { val was = name; ui.postDelayed({ if (state == "on") name = RoPhone.ssid(this); val n = if (state == "on") name else was
            RoEngine.event(this, "wifi", mapOf("wifi" to n)) { b -> b.s("to", "on") == state && b.s("ssid").let { it.isEmpty() || it.equals(n, true) } } }, if (state == "on") 1200 else 0) }
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(n: Network) { ui.post { val none = on.isEmpty(); on.add(n); if (none && !first) tell("on") } }
            override fun onLost(n: Network) { ui.post { on.remove(n); if (on.isEmpty()) tell("off") } } }
        runCatching { cm.registerNetworkCallback(android.net.NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), cb); net = cb } }

    private fun sense(shake: Boolean, face: Boolean) { val sm = getSystemService(SENSOR_SERVICE) as SensorManager; val s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        var hits = 0; var at = 0L; var side = 0; var held = 0L; var known = 0
        val l = object : SensorEventListener { override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            override fun onSensorChanged(e: SensorEvent) { val x = e.values[0]; val y = e.values[1]; val z = e.values[2]; val g = kotlin.math.sqrt(x * x + y * y + z * z) / 9.81f; val t = android.os.SystemClock.elapsedRealtime()
                if (shake && g > 1.7f) { if (t - at > 900) hits = 0; if (t - at > 120) { hits++; at = t; if (hits >= 4) { hits = 0; at = t + 1500; val f = g; RoEngine.event(this@RoService, "shake") { b -> f > when (b.s("force", "mid")) { "low" -> 1.7f; "high" -> 3.0f; else -> 2.2f } } } } }
                if (face) { val n = if (z < -8.5f) -1 else if (z > 8.5f) 1 else 0; if (n != side) { side = n; held = t } else if (n != 0 && n != known && t - held > 700) { val was = known; known = n; if (was != 0) RoEngine.event(this@RoService, "face") { it.s("to", "down") == if (n < 0) "down" else "up" } } } } }
        // slow readings, gathered by the sensor itself
        sm.registerListener(l, s, SensorManager.SENSOR_DELAY_UI, 200_000); ears = l }

    private var front: String? = null; private var seen = 0L
    private val poll = object : Runnable { override fun run() {
        if (!polls || !(getSystemService(POWER_SERVICE) as PowerManager).isInteractive) return
        runCatching { val now = System.currentTimeMillis(); val ev = (getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager).queryEvents(seen - 500, now); val e = UsageEvents.Event(); var f = front; seen = now
            @Suppress("DEPRECATION") while (ev.hasNextEvent()) { ev.getNextEvent(e); if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) f = e.packageName }
            val o = front; if (f != null && f != o) { front = f; if (o != null) { RoEngine.event(this@RoService, "app", mapOf("app" to RoPhone.appName(this@RoService, f))) { b -> if (b.s("to", "on") == "on") b.s("app") == f else b.s("app") == o } } } }
        ui.postDelayed(this, 1500) } }

    companion object {
        private const val NOTE = 74721; private const val CH = "routines_watch"
        @Volatile internal var live: RoService? = null
        fun start(c: Context) { val s = live; if (s != null) { s.ui.post { s.refresh() }; return }; runCatching { ContextCompat.startForegroundService(c, Intent(c, RoService::class.java)) } }
        /** Something ended: the service goes when nothing needs it. */
        fun look(c: Context) { live?.let { s -> s.ui.post { s.refresh() } } }
    }
}
