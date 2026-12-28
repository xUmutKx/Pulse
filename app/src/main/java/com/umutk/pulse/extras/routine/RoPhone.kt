package com.umutk.pulse.extras.routine

import android.app.ActivityManager
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.KeyEvent
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.umutk.pulse.R
import com.umutk.pulse.Voice
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.tr
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The steps and the conditions on this phone. */
internal class RoPhone(private val c: Context, private val depth: Int) : Doer {
    private var voice: TextToSpeech? = null
    fun done() { voice?.let { runCatching { it.shutdown() } }; voice = null }

    /** The variables a run sees: what the trigger told, the phone's own (time, battery ...), and the kept ones. */
    class Live(private val c: Context, extra: Map<String, String>) : HashMap<String, String>(extra) {
        override fun get(key: String): String? = super.get(key) ?: RoStore.vars[key] ?: when (key) {
            "time" -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()); "date" -> SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
            "day" -> SimpleDateFormat("EEEE", if (tr("en", "tr") == "tr") Locale("tr") else Locale.ENGLISH).format(Date())
            "battery" -> "${battery(c)}"; "wifi" -> ssid(c); "app" -> front(c)?.let { appName(c, it) }; else -> null }
        // the counter of "repeat" belongs to the run, everything else set by a routine is kept
        override fun put(key: String, value: String): String? { if (key == "i") return super.put(key, value); super.remove(key); return RoStore.vars.put(key, value) }
    }

    override fun holds(c: Block, vars: Map<String, String>): Boolean { val x = this.c; val r = when (c.kind) {
        "time" -> Calendar.getInstance().let { When.between(it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE), When.mins(c.s("from", "09:00")), When.mins(c.s("till", "17:00"))) }
        "days" -> When.on(c.s("days", "1234567"), Calendar.getInstance())
        "level" -> battery(x).let { if (c.s("dir", "below") == "below") it < c.i("pct", 20) else it > c.i("pct", 20) }
        "plug" -> (x.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        "wifi" -> transport(x, NetworkCapabilities.TRANSPORT_WIFI) && c.s("ssid").let { it.isEmpty() || it.equals(ssid(x), true) }
        "net" -> online(x)
        "bt" -> Settings.Global.getInt(x.contentResolver, "bluetooth_on", 0) != 0
        "jack" -> { val a = audio(x); if (Build.VERSION.SDK_INT >= 23) a.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in setOf(3, 4, 8, 11, 22, 26) } else @Suppress("DEPRECATION") (a.isWiredHeadsetOn || a.isBluetoothA2dpOn) }
        "screen" -> (x.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive
        "locked" -> (x.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked
        "ringer" -> ringer(x) == c.s("to", "silent")
        "host" -> up(c.s("host"), c.i("port", 80)) != null
        "setting" -> read(x, c.s("key")).let { it != null && it != "0" && it != "false" }
        "music" -> audio(x).isMusicActive
        "dark" -> x.applicationContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        "app" -> front(x) == c.s("app")
        "var" -> compare(vars[c.s("name", "x")].orEmpty(), c.s("op", "="), c.s("val"))
        else -> false }
        return r != c.b("not") }

    override suspend fun act(b: Block, vars: MutableMap<String, String>): String? { val on = b.s("to", "on") == "on"
        when (b.kind) {
            "notify" -> { val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager; if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("routines", tr("Routine notifications", "Rutin bildirimleri"), NotificationManager.IMPORTANCE_DEFAULT))
                if (!androidx.core.app.NotificationManagerCompat.from(c).areNotificationsEnabled()) return tr("notifications are off", "bildirim izni yok")
                nm.notify("routine", (b.s("title") + b.s("text")).hashCode(), NotificationCompat.Builder(c, "routines").setSmallIcon(R.drawable.launch_routine_note).setContentTitle(b.s("title", tr("Routine", "Rutin"))).setContentText(b.s("text")).setStyle(NotificationCompat.BigTextStyle().bigText(b.s("text"))).setAutoCancel(true).build()) }
            "toast" -> withContext(Dispatchers.Main) { Toast.makeText(c, b.s("text"), Toast.LENGTH_LONG).show() }
            "say" -> return say(b.s("text"))
            "buzz" -> { @Suppress("DEPRECATION") val v = c.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator; val ms = b.i("ms", 400).coerceIn(1, 5000).toLong(); repeat(b.i("n", 1).coerceIn(1, 10)) { if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) else @Suppress("DEPRECATION") v.vibrate(ms); delay(ms + 200) } }
            "sound" -> { val u = RingtoneManager.getDefaultUri(when (b.s("which", "note")) { "alarm" -> RingtoneManager.TYPE_ALARM; "ring" -> RingtoneManager.TYPE_RINGTONE; else -> RingtoneManager.TYPE_NOTIFICATION }) ?: return tr("no such sound", "ses yok")
                val r = RingtoneManager.getRingtone(c, u) ?: return tr("no such sound", "ses yok"); try { r.play(); val stop = b.i("sec", 5).coerceIn(1, 120) * 10; for (i in 0 until stop) { delay(100); if (i > 5 && !r.isPlaying) break } } finally { runCatching { r.stop() } } }
            "volume" -> { val a = audio(c); val s = when (b.s("which", "music")) { "ring" -> AudioManager.STREAM_RING; "note" -> AudioManager.STREAM_NOTIFICATION; "alarm" -> AudioManager.STREAM_ALARM; "call" -> AudioManager.STREAM_VOICE_CALL; else -> AudioManager.STREAM_MUSIC }; a.setStreamVolume(s, Math.round(a.getStreamMaxVolume(s) * b.i("pct", 50).coerceIn(0, 100) / 100f), 0) }
            "ringer" -> audio(c).ringerMode = when (b.s("to", "silent")) { "silent" -> AudioManager.RINGER_MODE_SILENT; "vibrate" -> AudioManager.RINGER_MODE_VIBRATE; else -> AudioManager.RINGER_MODE_NORMAL }
            "dnd" -> { if (Build.VERSION.SDK_INT < 23) return "Android 6+"; val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager; if (!nm.isNotificationPolicyAccessGranted) return tr("no access", "izin yok")
                nm.setInterruptionFilter(when (b.s("to", "priority")) { "none" -> NotificationManager.INTERRUPTION_FILTER_NONE; "off" -> NotificationManager.INTERRUPTION_FILTER_ALL; else -> NotificationManager.INTERRUPTION_FILTER_PRIORITY }) }
            "bright" -> return sys { r -> if (b.s("mode", "set") == "auto") Settings.System.putInt(r, Settings.System.SCREEN_BRIGHTNESS_MODE, 1) else { Settings.System.putInt(r, Settings.System.SCREEN_BRIGHTNESS_MODE, 0); Settings.System.putInt(r, Settings.System.SCREEN_BRIGHTNESS, (b.i("pct", 50).coerceIn(1, 100) * 255 / 100).coerceAtLeast(1)) } }
            "turn" -> return sys { r -> val k = Settings.System.ACCELEROMETER_ROTATION; Settings.System.putInt(r, k, if (b.s("to") == "flip") 1 - Settings.System.getInt(r, k, 0) else if (on) 1 else 0) }
            "sleep" -> return sys { r -> Settings.System.putInt(r, Settings.System.SCREEN_OFF_TIMEOUT, b.i("sec", 60).coerceIn(15, 3600) * 1000) }
            "dark" -> return power("cmd uimode night " + if (on) "yes" else "no")
            "off" -> return power("input keyevent 223")
            "shot" -> { val f = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()); return power("mkdir -p /sdcard/Pictures/Screenshots; screencap -p /sdcard/Pictures/Screenshots/Routine_$f.png && am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/Screenshots/Routine_$f.png >/dev/null") }
            "torch" -> return torch(if (b.s("to") == "flip") !torchOn else on)
            "wifi" -> return power("svc wifi " + if (on) "enable" else "disable"); "bt" -> return power("svc bluetooth " + if (on) "enable" else "disable"); "data" -> return power("svc data " + if (on) "enable" else "disable")
            "air" -> return power("cmd connectivity airplane-mode " + if (on) "enable" else "disable")
            "saver" -> return power("cmd power set-mode " + if (on) "1" else "0")
            "gps" -> return power("settings put secure location_mode " + if (on) "3" else "0")
            "open" -> { val i = c.packageManager.getLaunchIntentForPackage(b.s("app")) ?: return tr("app not found", "uygulama yok"); return start(i) }
            "close" -> { val p = b.s("app"); if (!Regex("[A-Za-z0-9_.]+").matches(p)) return tr("app not found", "uygulama yok"); return power("am force-stop $p") }
            "web" -> { val u = Uri.parse(b.s("url").trim().let { if ("://" in it || it.startsWith("geo:") || it.startsWith("tel:")) it else "https://$it" }); return start(Intent(Intent.ACTION_VIEW, u)) }
            "home" -> return start(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
            "media" -> { val k = when (b.s("to", "play")) { "pause" -> KeyEvent.KEYCODE_MEDIA_PAUSE; "next" -> KeyEvent.KEYCODE_MEDIA_NEXT; "prev" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS; else -> KeyEvent.KEYCODE_MEDIA_PLAY }; audio(c).let { it.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, k)); it.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, k)) } }
            "sms" -> { if (!RoAccess.has(c, "smsout")) return tr("no SMS access", "SMS izni yok"); val to = b.s("to"); if (to.isBlank()) return tr("no number", "numara yok"); @Suppress("DEPRECATION") val m = android.telephony.SmsManager.getDefault(); m.sendMultipartTextMessage(to, null, m.divideMessage(b.s("text")), null, null) }
            "dial" -> return start(Intent(Intent.ACTION_CALL, Uri.fromParts("tel", b.s("to"), null)))
            "clip" -> withContext(Dispatchers.Main) { (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("", b.s("text"))) }
            "write" -> { val d = File(c.getExternalFilesDir(null) ?: c.filesDir, "routines").apply { mkdirs() }; File(d, b.s("file", "log.txt").replace(Regex("[/\\\\\u0000]"), "_").trimStart('.').ifEmpty { "log.txt" }).appendText(b.s("text") + "\n") }
            "alarm" -> return alarms(listOf(When.mins(b.s("at", "07:00"))), b.s("days", "1234567"), b.s("text"))
            "alarms" -> { val l = When.steps(b); if (l.isEmpty()) return tr("no time in it", "içinde saat yok"); return alarms(l, b.s("days", "1234567"), b.s("text")) }
            "timer" -> return start(Intent(android.provider.AlarmClock.ACTION_SET_TIMER).putExtra(android.provider.AlarmClock.EXTRA_LENGTH, b.i("min", 10).coerceIn(1, 1440) * 60).putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, b.s("text", tr("Routine", "Rutin"))).putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true))
            "ai" -> { val a = RoAi.ask(c, tr("Answer in the user's language, short, plain text without Markdown.", "Kullanıcının dilinde, kısa, Markdown'sız düz metinle yanıt ver."), b.s("text"), 700) ?: return tr("no Pulse AI model", "Pulse AI modeli yok"); vars[b.s("name", "answer")] = a.take(20_000)
                return when (b.s("to", "note")) { "note" -> act(Block("notify", mapOf("title" to "Pulse AI", "text" to a)), vars); "say" -> act(Block("say", mapOf("text" to a)), vars); "clip" -> act(Block("clip", mapOf("text" to a)), vars); else -> null } }
            "setting" -> { val k = b.s("key", Kinds.SWITCHES[0].first); if (Kinds.SWITCHES.none { it.first == k }) return "?"; val v = if (b.s("to") == "flip") (if (read(c, k).let { it != null && it != "0" }) "0" else "1") else if (on) "1" else "0"; return power("settings put ${k.substringBefore(':')} ${k.substringAfter(':')} $v") }
            "settingown" -> { val k = b.s("key").trim(); val t = b.s("table", "system"); if (!Regex("[A-Za-z0-9_.:-]+").matches(k) || t !in setOf("system", "secure", "global")) return tr("not a setting's name", "ayar adı değil"); return power("settings put $t $k '" + b.s("val").replace("'", "'\\''") + "'") }
            "freeze" -> { val p = b.s("app"); if (!Regex("[A-Za-z0-9_.]+").matches(p)) return tr("app not found", "uygulama yok"); return power(if (on) "pm disable-user --user 0 $p" else "pm enable $p") }
            "service" -> return when (b.s("which", "ui")) { "wifi" -> power("svc wifi disable; sleep 2; svc wifi enable"); "bt" -> power("svc bluetooth disable; sleep 3; svc bluetooth enable")
                "home" -> { val p = c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName ?: return "?"; power("am force-stop $p; input keyevent 3") }
                else -> power("pkill -f com.android.systemui") }
            "reboot" -> { RoStore.keepVars(); return power("svc power reboot || reboot") }
            "wol" -> return wake(b.s("mac"))
            "ping" -> { val ms = withContext(Dispatchers.IO) { up(b.s("host"), b.i("port", 443)) }; vars[b.s("name", "server")] = if (ms == null) "0" else "1" }
            "http" -> return http(b, vars)
            "shell" -> { val cmd = b.s("cmd"); val out = withContext(Dispatchers.IO) { if (b.b("su")) { if (Privilege.detect() == Privilege.Mode.None) return@withContext null; Privilege.run(cmd).text } else com.umutk.pulse.Shell.run(cmd).trim() } ?: return tr("no root or Shizuku", "root ya da Shizuku yok"); b.s("name").takeIf { it.isNotEmpty() }?.let { vars[it] = out.take(20_000) } }
            "run" -> { val r = RoStore.byName(b.s("name")) ?: return tr("no routine of that name", "bu adda rutin yok"); RoEngine.fire(c, r, tr("Another routine", "Başka rutin"), emptyMap(), force = true, depth = depth + 1); RoEngine.running[r.id]?.join() }
            "enable" -> { val r = RoStore.byName(b.s("name")) ?: return tr("no routine of that name", "bu adda rutin yok"); RoStore.enable(r.id, on) }
            else -> return "?"
        }
        return null
    }

    /** One alarm after the other in the phone's own clock app. */
    private suspend fun alarms(l: List<Int>, days: String, name: String): String? {
        val d = ArrayList(days.mapNotNull { ch -> (ch - '0').takeIf { it in 1..7 }?.let { it % 7 + 1 } })
        for (m in l) { val i = Intent(android.provider.AlarmClock.ACTION_SET_ALARM).putExtra(android.provider.AlarmClock.EXTRA_HOUR, m / 60).putExtra(android.provider.AlarmClock.EXTRA_MINUTES, m % 60).putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true).putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, name.ifEmpty { tr("Routine", "Rutin") })
            if (d.size in 1..7) i.putExtra(android.provider.AlarmClock.EXTRA_DAYS, d); start(i)?.let { return it }; delay(500) }
        return null
    }
    /** Milliseconds until [host] answered, null when it did not. */
    private fun up(host: String, port: Int): Long? { val h = host.trim().substringAfter("://").substringBefore('/'); if (h.isEmpty()) return null; val t = System.currentTimeMillis()
        // a condition can be asked on any thread, the network must not be on the screen's
        var ok = false; Thread { ok = runCatching { java.net.Socket().use { it.connect(java.net.InetSocketAddress(h.substringBefore(':'), h.substringAfter(':', "").toIntOrNull() ?: port), 2500) } }.isSuccess }.apply { isDaemon = true; start(); join(4000) }
        return if (ok) System.currentTimeMillis() - t else null }
    private fun read(x: Context, k: String): String? = runCatching { val r = x.contentResolver; val n = k.substringAfter(':'); when (k.substringBefore(':')) { "secure" -> Settings.Secure.getString(r, n); "global" -> Settings.Global.getString(r, n); else -> Settings.System.getString(r, n) } }.getOrNull()
    private suspend fun wake(mac: String): String? = withContext(Dispatchers.IO) { val h = mac.filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }; if (h.length != 12) return@withContext tr("not a MAC address", "MAC adresi değil")
        val m = ByteArray(6) { h.substring(it * 2, it * 2 + 2).toInt(16).toByte() }; val b = ByteArray(102) { if (it < 6) -1 else m[it % 6] }
        java.net.DatagramSocket().use { s -> s.broadcast = true; s.send(java.net.DatagramPacket(b, b.size, java.net.InetAddress.getByName("255.255.255.255"), 9)) }; null }
    private fun sys(f: (android.content.ContentResolver) -> Unit): String? { if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(c)) return tr("no access to system settings", "sistem ayarı izni yok"); f(c.contentResolver); return null }
    private suspend fun power(cmd: String): String? = withContext(Dispatchers.IO) { if (Privilege.detect() == Privilege.Mode.None) tr("no root or Shizuku", "root ya da Shizuku yok") else Privilege.run(cmd).text.let { t -> t.lineSequence().firstOrNull { "Exception" in it || "not found" in it || it.startsWith("Error") }?.take(160) } }
    private fun start(i: Intent): String? { if (Build.VERSION.SDK_INT >= 29 && !Settings.canDrawOverlays(c) && !inFront()) return tr("needs display over other apps", "diğer uygulamaların üzerinde gösterme izni gerek"); return try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); null } catch (e: Exception) { e.message ?: "!" } }
    private fun inFront(): Boolean { val s = ActivityManager.RunningAppProcessInfo(); ActivityManager.getMyMemoryState(s); return s.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND }

    private suspend fun say(words: String): String? { if (words.isBlank()) return null; val t = voice ?: run { val ready = CompletableDeferred<Boolean>(); val n = Voice.make(c) { ready.complete(it == TextToSpeech.SUCCESS) }; voice = n; if (withTimeoutOrNull(10_000L) { ready.await() } != true) return tr("no speech engine", "ses motoru yok"); n }
        Voice.prepare(c, t, Voice.localeOf(words)); val end = CompletableDeferred<Unit>()
        t.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() { override fun onStart(id: String?) {}; override fun onDone(id: String?) { end.complete(Unit) }; @Deprecated("Deprecated in Java") override fun onError(id: String?) { end.complete(Unit) }; override fun onError(id: String?, code: Int) { end.complete(Unit) } })
        if (t.speak(words.take(3900), TextToSpeech.QUEUE_FLUSH, null, "routine") != TextToSpeech.SUCCESS) return tr("no speech engine", "ses motoru yok"); withTimeoutOrNull(300_000L) { end.await() }; return null }

    private suspend fun http(b: Block, vars: MutableMap<String, String>): String? = withContext(Dispatchers.IO) { val u = b.s("url").trim(); if (!u.startsWith("http://") && !u.startsWith("https://")) return@withContext tr("not an address", "adres değil")
        val h = URL(u).openConnection() as HttpURLConnection; try { h.connectTimeout = 15_000; h.readTimeout = 30_000; h.requestMethod = b.s("how", "GET")
            if (h.requestMethod == "POST") { h.doOutput = true; val t = b.s("body"); h.setRequestProperty("Content-Type", if (t.trimStart().startsWith("{") || t.trimStart().startsWith("[")) "application/json" else "text/plain; charset=utf-8"); h.outputStream.use { it.write(t.toByteArray()) } }
            val code = h.responseCode; val t = (if (code < 400) h.inputStream else h.errorStream)?.use { s -> val o = java.io.ByteArrayOutputStream(); val buf = ByteArray(8192); while (o.size() < 200_000) { val n = s.read(buf); if (n < 0) break; o.write(buf, 0, n) }; o.toString("UTF-8") }.orEmpty()
            b.s("name").takeIf { it.isNotEmpty() }?.let { vars[it] = t.take(20_000) }; if (code >= 400) "HTTP $code" else null } finally { h.disconnect() } }

    private fun torch(on: Boolean): String? { if (Build.VERSION.SDK_INT < 23) return "Android 6+"; val m = c.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = m.cameraIdList.firstOrNull { m.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: return tr("no torch", "fener yok"); m.setTorchMode(id, on); torchOn = on; return null }

    companion object {
        /** Numbers by their size, anything else as text. */
        fun compare(a: String, op: String, b: String): Boolean { val x = a.trim().replace(',', '.').toDoubleOrNull(); val y = b.trim().replace(',', '.').toDoubleOrNull(); val n = if (x != null && y != null) x.compareTo(y) else a.compareTo(b, true)
            return when (op) { "!=" -> n != 0; ">" -> n > 0; "<" -> n < 0; "has" -> a.contains(b, true); else -> n == 0 } }
        @Volatile private var torchOn = false
        fun audio(c: Context) = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        fun ringer(c: Context) = when (audio(c).ringerMode) { AudioManager.RINGER_MODE_SILENT -> "silent"; AudioManager.RINGER_MODE_VIBRATE -> "vibrate"; else -> "normal" }
        fun battery(c: Context): Int = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let { it.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / it.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1) } ?: 0
        private fun caps(c: Context): List<NetworkCapabilities> { val m = c.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager; @Suppress("DEPRECATION") return m.allNetworks.mapNotNull { m.getNetworkCapabilities(it) } }
        fun transport(c: Context, t: Int) = caps(c).any { it.hasTransport(t) }
        fun online(c: Context) = caps(c).any { it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && (Build.VERSION.SDK_INT < 23 || it.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) }
        /** The name of the Wi-Fi; empty without the location access Android asks for. */
        fun ssid(c: Context): String = runCatching { @Suppress("DEPRECATION") (c.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager).connectionInfo.ssid.orEmpty().trim('"').takeIf { it != "<unknown ssid>" && it != "0x" } }.getOrNull().orEmpty()
        fun appName(c: Context, pkg: String): String = runCatching { c.packageManager.let { it.getApplicationLabel(it.getApplicationInfo(pkg, 0)).toString() } }.getOrDefault(pkg)
        fun front(c: Context): String? = runCatching { val now = System.currentTimeMillis(); val ev = (c.getSystemService("usagestats") as UsageStatsManager).queryEvents(now - 6 * 3600_000L, now); val e = UsageEvents.Event(); var f: String? = null; @Suppress("DEPRECATION") while (ev.hasNextEvent()) { ev.getNextEvent(e); if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) f = e.packageName }; f }.getOrNull()
        /** Where the phone last knew it was; kept, so the sun's times go on without asking again. */
        fun place(c: Context): Pair<Double, Double>? { val sp = c.getSharedPreferences("routines", Context.MODE_PRIVATE)
            if (c.checkCallingOrSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) runCatching { val m = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager; @Suppress("MissingPermission") m.getProviders(true).mapNotNull { m.getLastKnownLocation(it) }.maxByOrNull { it.time } }.getOrNull()?.let { sp.edit().putFloat("lat", it.latitude.toFloat()).putFloat("lon", it.longitude.toFloat()).apply() }
            return if (sp.contains("lat")) sp.getFloat("lat", 0f).toDouble() to sp.getFloat("lon", 0f).toDouble() else null }
    }
}

/** The accesses the blocks need: which are there, and where they are given. */
internal object RoAccess {
    fun of(r: Routine): List<String> = (r.starts.mapNotNull { Kinds.start(it.kind) } + r.conds.mapNotNull { Kinds.cond(it.kind) } + r.steps.mapNotNull { Kinds.step(it.kind) }).flatMap { it.needs }.toMutableList().also { l ->
        // the name of a Wi-Fi network is only told with the location access
        if ((r.starts + r.conds + r.steps).any { it.kind.endsWith("wifi") && it.s("ssid").isNotEmpty() }) l.add("place"); if (r.steps.any { it.kind == "shell" && it.b("su") }) l.add("root") }.filter { it != "watch" }.distinct()
    private fun perm(c: Context, p: String) = c.checkCallingOrSelfPermission(p) == PackageManager.PERMISSION_GRANTED
    fun perms(k: String): List<String> = when (k) { "post" -> if (Build.VERSION.SDK_INT >= 33) listOf(android.Manifest.permission.POST_NOTIFICATIONS) else emptyList(); "place" -> listOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)
        "bt" -> if (Build.VERSION.SDK_INT >= 31) listOf(android.Manifest.permission.BLUETOOTH_CONNECT) else emptyList(); "smsin" -> listOf(android.Manifest.permission.RECEIVE_SMS); "smsout" -> listOf(android.Manifest.permission.SEND_SMS); "callout" -> listOf(android.Manifest.permission.CALL_PHONE); else -> emptyList() }
    fun has(c: Context, k: String): Boolean = when (k) {
        "alarm" -> Build.VERSION.SDK_INT < 31 || (c.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms()
        "usage" -> runCatching { @Suppress("DEPRECATION") (c.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager).checkOpNoThrow("android:get_usage_stats", android.os.Process.myUid(), c.packageName) == 0 }.getOrDefault(false)
        "notes" -> com.umutk.pulse.ListenerAccess.granted(c)
        "dnd" -> Build.VERSION.SDK_INT < 23 || (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).isNotificationPolicyAccessGranted
        "write" -> Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(c)
        "over" -> Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c)
        "root" -> Privilege.mode != Privilege.Mode.None
        else -> perms(k).let { l -> l.isEmpty() || l.any { perm(c, it) } } }
    fun name(k: String) = when (k) { "alarm" -> tr("Exact alarms", "Tam zamanlı alarm"); "usage" -> tr("Usage access", "Kullanım erişimi"); "notes" -> tr("Notification access", "Bildirim erişimi"); "dnd" -> tr("Do not disturb access", "Rahatsız etme erişimi"); "write" -> tr("Change system settings", "Sistem ayarlarını değiştirme")
        "over" -> tr("Display over other apps", "Diğer uygulamaların üzerinde gösterme"); "root" -> tr("Root or Shizuku", "Root ya da Shizuku"); "post" -> tr("Notifications", "Bildirimler"); "place" -> tr("Location", "Konum"); "bt" -> tr("Nearby devices", "Yakındaki cihazlar"); "smsin", "smsout" -> "SMS"; "callout" -> tr("Phone", "Telefon"); else -> k }
    /** The settings page of an access that is not asked in a window of its own. */
    fun page(c: Context, k: String): Intent? { val u = Uri.parse("package:${c.packageName}"); return when (k) { "alarm" -> if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, u) else null; "usage" -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS); "notes" -> Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
        "dnd" -> Intent("android.settings.NOTIFICATION_POLICY_ACCESS_SETTINGS"); "write" -> Intent("android.settings.action.MANAGE_WRITE_SETTINGS", u); "over" -> Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION", u); else -> null } }
}
