package com.umutk.pulse.features.watch

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.RemoteInput
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.extras.maps.MapBookmarks
import com.umutk.pulse.extras.maps.MapNav
import com.umutk.pulse.extras.maps.MapProviders
import com.umutk.pulse.extras.maps.MapRecents
import com.umutk.pulse.extras.maps.Route
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject

/**
 * Maps on the watch (the phone side): the turn the phone's Pulse Maps is navigating to right now, the phone's location, the kept and recent places,
 * a search, a route for the watch to follow on its own, and "navigate there on the phone".
 */
object MapWatch {
    /** What Pulse Maps is navigating to now: Maps runs in a process of its own, so it leaves it in a small file here, and removes it when it stops. */
    private fun navFile(c: Context) = java.io.File(c.cacheDir, "mapnav.json")
    private var told = false
    fun stop(c: Context) { if (told) { told = false; runCatching { navFile(c).delete() } } }
    /** A navigation asked for by the watch starts by itself once its route is planned. */
    @Volatile var autoStart = false

    /** Called by Pulse Maps on every fix while navigating, and with null when it stops. */
    fun publish(c: Context, r: Route?, stepIdx: Int, lat: Double?, lon: Double?, dest: String) {
        if (r == null || lat == null || lon == null) { stop(c); return }
        val st = r.steps.getOrNull(stepIdx) ?: run { stop(c); return }
        val toStep = MapNav.meters(lat, lon, st.lat, st.lon)
        var left = toStep
        for (k in stepIdx until r.steps.size - 1) left += MapNav.stepMeters(r, k)
        val secs = if (r.meters > 0) r.seconds * (left / r.meters).coerceIn(0.0, 1.0) else 0.0
        val nav = JSONObject().put("on", true).put("text", st.text).put("dist", toStep).put("left", left).put("secs", secs)
            .put("angle", MapNav.turnAngle(st).toDouble()).put("type", st.type).put("step", stepIdx).put("dest", dest)
            .put("next", r.steps.getOrNull(stepIdx + 1)?.text.orEmpty()).put("lat", lat).put("lon", lon)
        told = true
        runCatching { val f = navFile(c); val t = java.io.File(f.path + ".new"); t.writeText(nav.toString()); t.renameTo(f) }
    }

    fun answer(c: Context, t: String, b: JSONObject): JSONObject = when (t) {
        // a navigation not heard of for a minute is over (the map was closed)
        "nav" -> navFile(c).takeIf { System.currentTimeMillis() - it.lastModified() < 60_000L }?.let { runCatching { JSONObject(it.readText()) }.getOrNull() } ?: JSONObject().put("on", false)
        "loc" -> location(c)
        "map_places" -> places(c)
        "map_search" -> search(b.optString("q"), b.optDouble("lat").takeIf { !it.isNaN() }, b.optDouble("lon").takeIf { !it.isNaN() })
        "map_route" -> route(b)
        "map_go" -> go(c, b.optDouble("lat"), b.optDouble("lon"), b.optString("n"), b.optString("mode", "car"))
        "map_keep" -> { MapBookmarks.toggle(c, com.umutk.pulse.extras.maps.Place(b.optString("n"), b.optString("d"), b.optDouble("lat"), b.optDouble("lon"))); places(c) }
        else -> JSONObject().put("err", "unknown")
    }

    @SuppressLint("MissingPermission")
    private fun location(c: Context): JSONObject {
        val lm = c.getSystemService(LocationManager::class.java) ?: return JSONObject().put("err", "none")
        val best = runCatching { lm.getProviders(true).mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }.maxByOrNull { it.time } }.getOrNull()
            ?: return JSONObject().put("err", "none")
        return JSONObject().put("lat", best.latitude).put("lon", best.longitude).put("acc", best.accuracy.toDouble()).put("at", best.time)
    }

    private fun placeJson(p: com.umutk.pulse.extras.maps.Place) = JSONObject().put("n", p.name).put("d", p.detail).put("lat", p.lat).put("lon", p.lon)

    private fun places(c: Context): JSONObject {
        val kept = JSONArray(); MapBookmarks.all(c).take(40).forEach { kept.put(placeJson(it)) }
        val recent = JSONArray(); MapRecents.all(c).take(12).forEach { recent.put(placeJson(it)) }
        return JSONObject().put("kept", kept).put("recent", recent)
    }

    private fun search(q: String, lat: Double?, lon: Double?): JSONObject {
        if (q.isBlank()) return JSONObject().put("items", JSONArray())
        val l = runCatching { runBlocking { MapProviders.search(q, lat, lon) } }.getOrDefault(emptyList())
        val a = JSONArray(); l.take(10).forEach { a.put(placeJson(it)) }
        return JSONObject().put("items", a)
    }

    /** A route for the watch: the line thinned to at most 400 points, and each turn with its place and arrow. */
    private fun route(b: JSONObject): JSONObject {
        val r = runCatching {
            runBlocking { MapNav.route(b.getDouble("flat"), b.getDouble("flon"), b.getDouble("tlat"), b.getDouble("tlon"), b.optString("mode", "foot")) }
        }.getOrNull() ?: return JSONObject().put("err", "no route")
        val every = (r.coords.size / 400 + 1).coerceAtLeast(1)
        val line = JSONArray()
        r.coords.forEachIndexed { i, p -> if (i % every == 0 || i == r.coords.size - 1) line.put(JSONArray().put(p[1]).put(p[0])) }
        val steps = JSONArray()
        r.steps.forEach { s -> steps.put(JSONObject().put("text", s.text).put("lat", s.lat).put("lon", s.lon).put("type", s.type).put("angle", MapNav.turnAngle(s).toDouble())) }
        return JSONObject().put("line", line).put("steps", steps).put("m", r.meters).put("s", r.seconds)
    }

    /** Opens Pulse Maps on the phone with a route to the place; it starts navigating by itself once the route is there. */
    private fun go(c: Context, lat: Double, lon: Double, name: String, mode: String): JSONObject {
        val m = when (mode) { "foot" -> "w"; "bike" -> "b"; else -> "d" }
        val label = name.replace("(", "").replace(")", "")
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$lat,$lon($label)&mode=$m"))
            .setComponent(ComponentName(c.packageName, "com.umutk.pulse.MapsActivity")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("autostart", true)
        val ok = runCatching { c.startActivity(i) }.isSuccess
        return JSONObject().put("ok", ok)
    }
}

/**
 * The phone's notifications on the watch (wear/PLAN.md part 8): the ones showing now, through the notification access Pulse's history already has;
 * dismiss one, answer one by its own reply action (a voice or keyboard answer from the watch), open one on the phone.
 */
object WatchNotifs {
    /** The history's listener while it is connected (set by NotifHistListener). */
    @Volatile var listener: NotificationListenerService? = null

    fun answer(c: Context, t: String, b: JSONObject): JSONObject {
        // the history's listener, or the island's (kept bound while the watch link is on)
        val l = listener ?: com.umutk.pulse.extras.island.IslandListenerService.live ?: return JSONObject().put("err", "access")
        return when (t) {
            "notifs" -> list(c, l)
            "notif_dismiss" -> { runCatching { l.cancelNotification(b.optString("k")) }; list(c, l) }
            "notif_clear" -> { runCatching { l.cancelAllNotifications() }; list(c, l) }
            "notif_reply" -> JSONObject().put("ok", reply(c, l, b.optString("k"), b.optString("text")))
            "notif_open" -> JSONObject().put("ok", runCatching { find(l, b.optString("k"))?.notification?.contentIntent?.send() != null }.getOrDefault(false))
            else -> JSONObject().put("err", "unknown")
        }
    }

    private fun find(l: NotificationListenerService, k: String) = runCatching { l.activeNotifications?.firstOrNull { it.key == k } }.getOrNull()

    private fun replyAction(n: Notification): Notification.Action? = n.actions?.firstOrNull { a -> a.remoteInputs?.any { it.allowFreeFormInput } == true }

    private fun list(c: Context, l: NotificationListenerService): JSONObject {
        val pm = c.packageManager
        val a = JSONArray()
        runCatching { l.activeNotifications?.toList() }.getOrNull().orEmpty()
            .filter { it.isClearable && !it.isOngoing && it.packageName != c.packageName && (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
            .sortedByDescending { it.postTime }.take(40).forEach { s ->
                val e = s.notification.extras
                val title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = (e.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: e.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
                if (title.isBlank() && text.isBlank()) return@forEach
                val app = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(s.packageName, 0)).toString() }.getOrDefault(s.packageName)
                a.put(JSONObject().put("k", s.key).put("app", app).put("pkg", s.packageName).put("title", title).put("text", text.take(600))
                    .put("time", s.postTime).put("reply", replyAction(s.notification) != null))
            }
        return JSONObject().put("items", a)
    }

    private fun reply(c: Context, l: NotificationListenerService, k: String, text: String): Boolean {
        if (text.isBlank()) return false
        val s = find(l, k) ?: return false
        val act = replyAction(s.notification) ?: return false
        val inputs = act.remoteInputs ?: return false
        val data = Bundle(); inputs.forEach { data.putCharSequence(it.resultKey, text) }
        val fill = Intent()
        RemoteInput.addResultsToIntent(inputs, fill, data)
        return runCatching { act.actionIntent.send(c, 0, fill) }.isSuccess
    }
}

/**
 * The phone's switches and shortcuts from the watch (wear/PLAN.md part 5): Wi-Fi, Bluetooth, mobile data, Do not disturb, auto-rotate and battery saver
 * (through root or Shizuku, like the launcher's quick settings, where Android does not let an app switch them), lock, screenshot, home.
 */
object WatchPhone {
    private fun priv(cmd: String): Boolean {
        if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
        return Privilege.run(cmd).code == 0
    }

    @SuppressLint("MissingPermission")
    fun state(c: Context): JSONObject {
        val wifi = runCatching { c.applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled == true }.getOrDefault(false)
        val bt = runCatching { c.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true }.getOrDefault(false)
        val data = runCatching { Settings.Global.getInt(c.contentResolver, "mobile_data", 0) == 1 }.getOrDefault(false)
        val dnd = runCatching { c.getSystemService(NotificationManager::class.java).currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL }.getOrDefault(false)
        val rot = runCatching { Settings.System.getInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1 }.getOrDefault(false)
        val saver = runCatching { c.getSystemService(PowerManager::class.java).isPowerSaveMode }.getOrDefault(false)
        return JSONObject().put("wifi", wifi).put("bt", bt).put("data", data).put("dnd", dnd).put("rotate", rot).put("saver", saver)
            .put("power", Privilege.mode != Privilege.Mode.None)
    }

    fun toggle(c: Context, what: String, on: Boolean): JSONObject {
        val v = if (on) "enable" else "disable"
        when (what) {
            "wifi" -> priv("svc wifi $v")
            "bt" -> priv(if (on) "svc bluetooth enable || cmd bluetooth_manager enable" else "svc bluetooth disable || cmd bluetooth_manager disable")
            "data" -> priv("svc data $v")
            "dnd" -> {
                val nm = c.getSystemService(NotificationManager::class.java)
                if (nm.isNotificationPolicyAccessGranted) runCatching { nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL) }
                else priv("cmd notification set_dnd " + if (on) "priority" else "off")
            }
            "rotate" -> if (Settings.System.canWrite(c)) runCatching { Settings.System.putInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (on) 1 else 0) }
                else priv("settings put system accelerometer_rotation " + if (on) 1 else 0)
            "saver" -> priv("settings put global low_power " + if (on) 1 else 0)
        }
        runCatching { Thread.sleep(400L) }
        return state(c)
    }

    fun act(what: String): JSONObject {
        val ok = when (what) {
            "lock" -> priv("input keyevent 223")
            "screenshot" -> priv("input keyevent 120")
            "home" -> priv("input keyevent 3")
            "wake" -> priv("input keyevent 224")
            else -> false
        }
        return JSONObject().put("ok", ok)
    }
}
