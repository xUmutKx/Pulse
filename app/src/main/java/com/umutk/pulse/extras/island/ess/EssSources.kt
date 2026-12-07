/*
 * The island's extra sources, after the plugins of Essentials by Sameera Sandakelum (github.com/sameerasw/essentials, MIT License,
 * Copyright (c) 2025 Sameera Sandakelum): one-time codes, progress, calls, timers, navigation, network, hotspot, airplane mode,
 * ringer mode, low battery and Bluetooth device battery. Rewritten for Pulse's island (IslandItem / IslandService.post).
 */
package com.umutk.pulse.extras.island.ess

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import com.umutk.pulse.extras.island.IslandAct
import com.umutk.pulse.extras.island.IslandItem
import com.umutk.pulse.extras.island.IslandPrefs
import com.umutk.pulse.extras.island.IslandService
import com.umutk.pulse.tr

internal object EssSources {
    private val keys = HashMap<String, String>() // notification key -> island item id

    private fun appIcon(s: IslandService, pkg: String): Bitmap? = runCatching { s.packageManager.getApplicationIcon(pkg).toBitmap(96, 96) }.getOrNull()

    private fun acts(s: IslandService, n: Notification): List<IslandAct> = n.actions.orEmpty().take(3).mapNotNull { a ->
        val t = a.title?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        IslandAct(t) { runCatching { a.actionIntent?.send() } }
    }

    private fun tap(s: IslandService, sbn: StatusBarNotification): () -> Unit = {
        runCatching { sbn.notification.contentIntent?.send() ?: s.packageManager.getLaunchIntentForPackage(sbn.packageName)?.let { s.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }

    /** A notification of another app: true when one of these sources took it (the plain notification card is then not shown). */
    fun onPosted(s: IslandService, sbn: StatusBarNotification): Boolean {
        if (sbn.packageName == s.packageName) return false
        val n = sbn.notification
        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        val ongoing = n.flags and Notification.FLAG_ONGOING_EVENT != 0

        // a call: who, how long, and its own buttons (answer, hang up)
        if (IslandPrefs.call && n.category == Notification.CATEGORY_CALL) {
            val id = "call"; keys[sbn.key] = id
            val since = if (n.`when` > 0 && ongoing) " · " + mmss(System.currentTimeMillis() - n.`when`) else ""
            s.post(IslandItem(id, "call", title.ifEmpty { tr("Call", "Arama") }, text + since, (ex.getParcelable(Notification.EXTRA_LARGE_ICON) as? Bitmap) ?: appIcon(s, sbn.packageName),
                acts = acts(s, n), prio = 5, onTap = tap(s, sbn)))
            return true
        }
        // navigation: the next turn
        if (IslandPrefs.nav && n.category == Notification.CATEGORY_NAVIGATION) {
            val id = "nav"; keys[sbn.key] = id
            s.post(IslandItem(id, "nav", title, text, (ex.getParcelable(Notification.EXTRA_LARGE_ICON) as? Bitmap) ?: appIcon(s, sbn.packageName), prio = 3, onTap = tap(s, sbn)))
            return true
        }
        // a timer or a stopwatch (an ongoing notification that counts), or an alarm ringing
        if (IslandPrefs.timer && (n.category == Notification.CATEGORY_ALARM || n.category == Notification.CATEGORY_STOPWATCH ||
                (ongoing && ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) && n.category != Notification.CATEGORY_CALL))) {
            val id = "t:" + sbn.key; keys[sbn.key] = id
            s.post(IslandItem(id, "timer", title.ifEmpty { tr("Timer", "Zamanlayıcı") }, text, appIcon(s, sbn.packageName), acts = acts(s, n),
                prio = if (n.category == Notification.CATEGORY_ALARM) 5 else 2, onTap = tap(s, sbn)))
            return true
        }
        // a download, an upload, an install: the bar fills on the island
        val max = ex.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val indet = ex.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)
        if (IslandPrefs.progress && (max > 0 || indet) && (ongoing || n.category == Notification.CATEGORY_PROGRESS)) {
            val id = "p:" + sbn.key; keys[sbn.key] = id
            val p = if (max > 0) (ex.getInt(Notification.EXTRA_PROGRESS, 0).toFloat() / max).coerceIn(0f, 1f) else -1f
            s.post(IslandItem(id, "progress", title.ifEmpty { tr("In progress", "Sürüyor") }, if (p >= 0f) "${(p * 100).toInt()}%" else text, appIcon(s, sbn.packageName),
                progress = p, prio = 2, onTap = tap(s, sbn)))
            return true
        }
        // a one-time code: shown big with Copy (the code is put on the clipboard with a tap)
        if (IslandPrefs.otp && !ongoing) {
            val code = OtpExtractor.extract("$title $text")
            if (code != null) {
                val id = "otp:" + sbn.key; keys[sbn.key] = id
                val copy = { copyText(s, code) }
                s.post(IslandItem(id, "otp", code, title.ifEmpty { tr("Code", "Kod") }, appIcon(s, sbn.packageName), ttl = 30_000, prio = 4,
                    acts = listOf(IslandAct(tr("Copy", "Kopyala")) { copy() }), onTap = { copy() }))
                return true
            }
        }
        return false
    }

    fun onRemoved(s: IslandService, key: String) { keys.remove(key)?.let { s.remove(it) } }

    private fun copyText(c: Context, t: String) {
        (c.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("code", t))
        android.widget.Toast.makeText(c, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun mmss(ms: Long): String { val t = (ms / 1000).coerceAtLeast(0); return if (t >= 3600) "%d:%02d:%02d".format(t / 3600, t / 60 % 60, t % 60) else "%d:%02d".format(t / 60, t % 60) }

    // ---- the system's own changes ----
    private var receiver: BroadcastReceiver? = null
    private var netCb: ConnectivityManager.NetworkCallback? = null
    private var lastWifi: Boolean? = null

    fun register(s: IslandService) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                if (!IslandPrefs.system) return
                when (i.action) {
                    AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                        val m = i.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
                        val name = when (m) { AudioManager.RINGER_MODE_SILENT -> tr("Silent", "Sessiz"); AudioManager.RINGER_MODE_VIBRATE -> tr("Vibrate", "Titreşim"); AudioManager.RINGER_MODE_NORMAL -> tr("Ring", "Zil"); else -> return }
                        s.post(IslandItem("sound", "system", tr("Sound mode", "Ses modu"), name, ttl = 2200, prio = 4))
                    }
                    Intent.ACTION_AIRPLANE_MODE_CHANGED -> s.post(IslandItem("air", "system", tr("Airplane mode", "Uçak modu"),
                        if (i.getBooleanExtra("state", false)) tr("On", "Açık") else tr("Off", "Kapalı"), ttl = 2500, prio = 4))
                    Intent.ACTION_BATTERY_LOW -> s.post(IslandItem("low", "system", tr("Battery low", "Pil azaldı"), tr("Plug in the charger", "Şarja tak"), ttl = 6000, prio = 4))
                    "android.net.wifi.WIFI_AP_STATE_CHANGED" -> when (i.getIntExtra("wifi_state", -1)) {
                        13 -> s.post(IslandItem("hotspot", "system", tr("Hotspot", "Erişim noktası"), tr("On", "Açık"), prio = 2))
                        11 -> s.remove("hotspot")
                    }
                    "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> {
                        val lvl = i.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                        if (lvl < 0) return
                        val dev = if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra("android.bluetooth.device.extra.DEVICE", android.bluetooth.BluetoothDevice::class.java)
                            else @Suppress("DEPRECATION") i.getParcelableExtra<android.bluetooth.BluetoothDevice>("android.bluetooth.device.extra.DEVICE")
                        val name = try { dev?.name } catch (e: SecurityException) { null }
                        s.post(IslandItem("btbat", "system", name ?: "Bluetooth", "$lvl%", level = lvl / 100f, ttl = 3500, prio = 3))
                    }
                }
            }
        }
        val f = IntentFilter().apply {
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION); addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED); addAction(Intent.ACTION_BATTERY_LOW)
            addAction("android.net.wifi.WIFI_AP_STATE_CHANGED"); addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
        }
        runCatching { if (Build.VERSION.SDK_INT >= 33) s.registerReceiver(r, f, Context.RECEIVER_EXPORTED) else s.registerReceiver(r, f) }
        receiver = r
        // Wi-Fi joined or left (the name when the phone may read it)
        runCatching {
            val cm = s.getSystemService(ConnectivityManager::class.java)
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { wifi(s, caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) }
                override fun onLost(network: Network) { wifi(s, cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) }
            }
            if (Build.VERSION.SDK_INT >= 24) cm.registerDefaultNetworkCallback(cb)
            netCb = cb
        }
    }

    private fun wifi(s: IslandService, on: Boolean) {
        val was = lastWifi; lastWifi = on
        if (was == null || was == on || !IslandPrefs.system) return
        s.post(IslandItem("net", "system", "Wi-Fi", if (on) tr("Connected", "Bağlandı") else tr("Disconnected", "Bağlantı kesildi"), ttl = 2500, prio = 3))
    }

    fun unregister(s: IslandService) {
        receiver?.let { runCatching { s.unregisterReceiver(it) } }; receiver = null
        netCb?.let { cb -> runCatching { s.getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(cb) } }; netCb = null
        lastWifi = null; keys.clear()
    }
}
