package com.umutk.pulse.features

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.MonitorService
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.ownPrefs
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Automatic power saving: at the chosen battery level everything that can be stopped is stopped, and put back as it was once the phone is
 * charging. Root or Shizuku does the work; without either only a notification that opens the system's battery saver is possible.
 */
object PowerSaver {
    private fun sp(c: Context) = ownPrefs(c, "power_saver")
    fun enabled(c: Context) = sp(c).getBoolean("on", false)
    fun level(c: Context) = sp(c).getInt("level", 5)
    fun active(c: Context) = sp(c).getBoolean("active", false)

    /** key, English, Turkish, on by default */
    class Act(val key: String, val en: String, val tr: String, val def: Boolean)
    val ACTS = listOf(
        Act("saver", "Android's battery saver", "Android pil tasarrufu", true),
        Act("screen", "Lowest brightness, screen off after 15 s", "En düşük parlaklık, ekran 15 sn'de kapansın", true),
        Act("refresh", "60 Hz screen", "60 Hz ekran", true),
        Act("anim", "No animations", "Animasyonlar kapalı", true),
        Act("apps", "Stop other apps", "Diğer uygulamaları durdur", true),
        Act("doze", "Force deep sleep while the screen is off", "Ekran kapalıyken derin uykuya zorla", true),
        Act("bt", "Bluetooth off", "Bluetooth kapalı", true),
        Act("location", "Location off", "Konum kapalı", true),
        Act("nfc", "NFC off", "NFC kapalı", true),
        Act("wifi", "Wi-Fi off", "Wi-Fi kapalı", false),
        Act("data", "Mobile data off", "Mobil veri kapalı", false),
        Act("google", "Stop Google services (notifications stop too)", "Google hizmetlerini durdur (bildirimler de durur)", false),
    )
    fun wants(c: Context, a: Act) = sp(c).getBoolean("do_" + a.key, a.def)

    fun set(c: Context, key: String, v: Boolean) { sp(c).edit().putBoolean(key, v).apply() }
    fun setLevel(c: Context, v: Int) { sp(c).edit().putInt("level", v).apply() }

    /** Called with every battery change. */
    fun check(c: Context, battery: Intent) {
        val scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) * 100 / scale
        val charging = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        if (pct < 0) return
        if (active(c)) { if (charging || (!enabled(c)) || pct > level(c) + 3) restore(c) }
        else if (enabled(c) && !charging && pct <= level(c)) start(c)
    }

    private fun sh(s: String) = Privilege.run(s).text.trim()

    // setting namespace to key: read before changing, put back afterwards
    private val KEEP = mapOf(
        "saver" to listOf("global low_power", "global low_power_sticky"),
        "screen" to listOf("system screen_brightness_mode", "system screen_brightness", "system screen_off_timeout"),
        "refresh" to listOf("system peak_refresh_rate", "system min_refresh_rate"),
        "anim" to listOf("global window_animation_scale", "global transition_animation_scale", "global animator_duration_scale"),
        "bt" to listOf("global bluetooth_on"), "location" to listOf("secure location_mode"), "nfc" to emptyList(),
        "wifi" to listOf("global wifi_on"), "data" to listOf("global mobile_data"),
    )

    @Synchronized fun start(c: Context) {
        if (active(c)) return
        if (Privilege.mode == Privilege.Mode.None) Privilege.detect()
        if (Privilege.mode == Privilege.Mode.None) { sp(c).edit().putBoolean("active", true).apply(); notice(c, false); return }
        val on = ACTS.filter { wants(c, it) }.map { it.key }.toSet()
        val e = sp(c).edit().putBoolean("active", true).putStringSet("did", on)
        for (k in on) for (s in KEEP[k].orEmpty()) e.putString("old " + s, sh("settings get $s"))
        e.apply()
        val script = StringBuilder()
        fun run(s: String) { script.append(s).append(" >/dev/null 2>&1\n") }
        if ("saver" in on) { run("settings put global low_power 1"); run("settings put global low_power_sticky 1") }
        if ("screen" in on) { run("settings put system screen_brightness_mode 0"); run("settings put system screen_brightness 1"); run("settings put system screen_off_timeout 15000") }
        if ("refresh" in on) { run("settings put system peak_refresh_rate 60.0"); run("settings put system min_refresh_rate 60.0") }
        if ("anim" in on) KEEP.getValue("anim").forEach { run("settings put $it 0") }
        if ("bt" in on) run("svc bluetooth disable")
        if ("location" in on) run("settings put secure location_mode 0")
        if ("nfc" in on) run("svc nfc disable")
        if ("wifi" in on) run("svc wifi disable")
        if ("data" in on) run("svc data disable")
        if ("apps" in on) stoppable(c).forEach { run("am force-stop $it") }
        if ("google" in on) listOf("com.google.android.gms", "com.android.vending", "com.google.android.googlequicksearchbox").forEach { run("am force-stop $it") }
        if ("doze" in on) run("dumpsys deviceidle force-idle deep")
        sh(script.toString())
        notice(c, true)
    }

    /** The person's own apps, without those the phone needs to stay a phone: the home screen, the keyboard, calls, messages, alarms, VPNs, helpers. */
    private fun stoppable(c: Context): List<String> {
        val keep = HashSet<String>()
        keep += c.packageName
        fun secure(k: String) = runCatching { Settings.Secure.getString(c.contentResolver, k) }.getOrNull().orEmpty()
        listOf("default_input_method", "enabled_accessibility_services", "enabled_notification_listeners").forEach { k -> secure(k).split(':').forEach { keep += it.substringBefore('/') } }
        runCatching { c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName?.let { keep += it } }
        runCatching { (c.getSystemService(Context.TELECOM_SERVICE) as android.telecom.TelecomManager).defaultDialerPackage?.let { keep += it } }
        runCatching { android.provider.Telephony.Sms.getDefaultSmsPackage(c)?.let { keep += it } }
        return sh("pm list packages -3").lineSequence().map { it.removePrefix("package:").trim() }
            .filter { p -> p.matches(Regex("[A-Za-z0-9._]+")) && p !in keep && listOf("clock", "alarm", "vpn", "shizuku", "magisk", "kernelsu").none { p.contains(it, true) } }.toList()
    }

    @Synchronized fun restore(c: Context) {
        if (!active(c)) return
        val p = sp(c)
        val did = p.getStringSet("did", emptySet()).orEmpty()
        if (did.isNotEmpty()) {
            if (Privilege.mode == Privilege.Mode.None) Privilege.detect()
            if (Privilege.mode == Privilege.Mode.None) return   // tried again at the next battery change
            val script = StringBuilder()
            fun run(s: String) { script.append(s).append(" >/dev/null 2>&1\n") }
            for (k in did) {
                for (s in KEEP[k].orEmpty()) {
                    val old = p.getString("old " + s, null) ?: continue
                    if (k in setOf("bt", "wifi", "data")) continue
                    if (old == "null" || old.isEmpty()) run("settings delete $s") else if (old.matches(Regex("[0-9.]+"))) run("settings put $s $old")
                }
                fun was() = KEEP[k]?.firstOrNull()?.let { p.getString("old $it", "0") } != "0"
                if (k == "bt" && was()) run("svc bluetooth enable")
                if (k == "wifi" && was()) run("svc wifi enable")
                if (k == "data" && was()) run("svc data enable")
                if (k == "nfc") run("svc nfc enable")
                if (k == "doze") run("dumpsys deviceidle unforce")
            }
            sh(script.toString())
        }
        p.edit().putBoolean("active", false).remove("did").apply()
        runCatching { (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(ID) }
    }

    private const val ID = 7741
    private fun notice(c: Context, done: Boolean) {
        runCatching {
            val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = "pulse_power"
            if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(android.app.NotificationChannel(ch, tr("Power saving", "Güç tasarrufu"), NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(c, 0, Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), PendingIntent.FLAG_IMMUTABLE)
            val b = if (android.os.Build.VERSION.SDK_INT >= 26) Notification.Builder(c, ch) else @Suppress("DEPRECATION") Notification.Builder(c)
            nm.notify(ID, b.setSmallIcon(android.R.drawable.ic_lock_idle_low_battery).setContentTitle(tr("Power saving mode", "Güç tasarrufu modu"))
                .setContentText(if (done) tr("On until the phone charges", "Telefon şarj olana kadar açık") else tr("No root or Shizuku: turn on the battery saver", "Root veya Shizuku yok: pil tasarrufunu aç"))
                .setContentIntent(open).setAutoCancel(true).build())
        }
    }
}

/** Settings > Monitor > Automatic power saving. */
@Composable
fun PowerSaverCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var rev by remember { mutableIntStateOf(0) }
    rev
    fun changed() { rev++; MonitorService.sync(ctx) }
    @Composable fun row(title: String, on: Boolean, set: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = T.text, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
            PSwitch(on, set)
        }
    }
    PCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PIcon("bolt", Look.accent, 20.dp)
            Text(tr("Automatic power saving", "Otomatik güç tasarrufu"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
            val on = rev.let { PowerSaver.enabled(ctx) }
            PSwitch(on, { v -> PowerSaver.set(ctx, "on", v); changed() })
        }
        if (rev.let { PowerSaver.enabled(ctx) }) Column {
            var lv by remember { mutableIntStateOf(PowerSaver.level(ctx)) }
            Text(tr("Starts at $lv%", "%$lv seviyesinde başlar"), color = T.sub, fontSize = 12.sp)
            Slider(lv.toFloat(), { lv = it.toInt() }, valueRange = 1f..30f, onValueChangeFinished = { PowerSaver.setLevel(ctx, lv); changed() })
            PowerSaver.ACTS.forEach { a -> row(tr(a.en, a.tr), rev.let { PowerSaver.wants(ctx, a) }) { v -> PowerSaver.set(ctx, "do_" + a.key, v); rev++ } }
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(tr("Start now", "Şimdi başlat")) { scope.launch(Dispatchers.IO) { PowerSaver.start(ctx); rev++ } }
                PButton(tr("Restore", "Geri al")) { scope.launch(Dispatchers.IO) { PowerSaver.restore(ctx); rev++ } }
            }
        }
    }
}
