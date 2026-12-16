package com.umutk.pulse.extras.panels

import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.umutk.pulse.Shell
import com.umutk.pulse.tr

/** One thing a gesture, a handle or a panel item can do: its id, its name and its glyph ([PanelGlyph]). [toggle]: a switch with an on / off state. */
class PAction(val id: String, val en: String, val trName: String, val glyph: String, val toggle: Boolean = false) {
    val label get() = tr(en, trName)
}

/** What Panels can do, and the apps, contacts and links it starts. Root (su) is used where Android gives no other way, and only for the asked step. */
object PanelsActions {
    val ACTIONS = listOf(
        PAction("none", "Nothing", "Hiçbir şey", "close"),
        PAction("panel", "Open the panels", "Panelleri aç", "panel"),
        PAction("recents", "Recent apps", "Son uygulamalar", "recents"),
        PAction("home", "Home", "Ana ekran", "home"),
        PAction("back", "Back", "Geri", "back"),
        PAction("lastapp", "Previous app", "Önceki uygulama", "lastapp"),
        PAction("notifications", "Notifications", "Bildirimler", "notifications"),
        PAction("quick", "Quick settings", "Hızlı ayarlar", "quick"),
        PAction("split", "Split screen", "Bölünmüş ekran", "split"),
        PAction("screenshot", "Screenshot", "Ekran görüntüsü", "screenshot"),
        PAction("lock", "Lock screen", "Ekranı kilitle", "lock"),
        PAction("power", "Power menu", "Güç menüsü", "power"),
        PAction("kill", "Close the app in front", "Öndeki uygulamayı kapat", "kill"),
        PAction("torch", "Flashlight", "El feneri", "torch", true),
        PAction("wifi", "Wi-Fi", "Wi-Fi", "wifi", true),
        PAction("bluetooth", "Bluetooth", "Bluetooth", "bluetooth", true),
        PAction("data", "Mobile data", "Mobil veri", "data", true),
        PAction("airplane", "Airplane mode", "Uçak modu", "airplane", true),
        PAction("location", "Location", "Konum", "location", true),
        PAction("nfc", "NFC", "NFC", "nfc", true),
        PAction("saver", "Battery saver", "Pil tasarrufu", "saver", true),
        PAction("dnd", "Do not disturb", "Rahatsız etmeyin", "dnd", true),
        PAction("rotate", "Auto rotate", "Otomatik döndürme", "rotate", true),
        PAction("sound", "Sound mode", "Ses modu", "sound"),
        PAction("volup", "Volume up", "Sesi aç", "volup"),
        PAction("voldown", "Volume down", "Sesi kıs", "voldown"),
        PAction("camera", "Camera", "Kamera", "camera"),
        PAction("settings", "Panels settings", "Panels ayarları", "gear"),
    )
    fun action(id: String) = ACTIONS.firstOrNull { it.id == id }
    fun name(id: String) = action(id)?.label ?: if (id.startsWith("act:")) tr("Open ", "Aç: ") + id.removePrefix("act:").substringBefore('|').substringAfterLast('.') else id

    /** An app's own screen as a gesture's action (picked in an app's details): "act:pkg/cls", with "|action" when an intent action goes with it. */
    fun activityId(pkg: String, cls: String, action: String?) = "act:$pkg/$cls" + (action?.let { "|$it" } ?: "")

    private fun activity(c: Context, id: String) {
        val body = id.removePrefix("act:")
        val comp = body.substringBefore('|'); val act = body.substringAfter('|', "").ifEmpty { null }
        val cn = ComponentName.unflattenFromString(comp) ?: return
        val i = Intent(act ?: Intent.ACTION_MAIN).setComponent(cn)
        // a screen the app keeps to itself opens only with root
        if (!start(c, i)) root("am start -n ${cn.flattenToShortString()}" + (act?.let { " -a $it" } ?: ""))
    }
    /** The actions a gesture can have (the switches too: a handle can switch the flashlight). */
    val GESTURE_IDS get() = ACTIONS.map { it.id }

    /** System settings pages that can be put on a panel. */
    val SETTINGS = listOf(
        Triple(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi", "Wi-Fi"), Triple(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth", "Bluetooth"),
        Triple(Settings.ACTION_DISPLAY_SETTINGS, "Display", "Ekran"), Triple(Settings.ACTION_SOUND_SETTINGS, "Sound", "Ses"),
        Triple(Settings.ACTION_BATTERY_SAVER_SETTINGS, "Battery saver", "Pil tasarrufu"), Triple(Settings.ACTION_AIRPLANE_MODE_SETTINGS, "Airplane mode", "Uçak modu"),
        Triple(Settings.ACTION_LOCATION_SOURCE_SETTINGS, "Location", "Konum"), Triple(Settings.ACTION_NFC_SETTINGS, "NFC", "NFC"),
        Triple(Settings.ACTION_DATA_ROAMING_SETTINGS, "Mobile networks", "Mobil ağlar"), Triple(Settings.ACTION_APPLICATION_SETTINGS, "Apps", "Uygulamalar"),
        Triple(Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "Storage", "Depolama"), Triple(Settings.ACTION_ACCESSIBILITY_SETTINGS, "Accessibility", "Erişilebilirlik"),
        Triple(Settings.ACTION_SECURITY_SETTINGS, "Security", "Güvenlik"), Triple(Settings.ACTION_DATE_SETTINGS, "Date and time", "Tarih ve saat"),
        Triple(Settings.ACTION_LOCALE_SETTINGS, "Language", "Dil"), Triple(Settings.ACTION_DEVICE_INFO_SETTINGS, "About phone", "Telefon hakkında"),
        Triple(Settings.ACTION_SETTINGS, "All settings", "Tüm ayarlar"), Triple("android.settings.HOTSPOT_SETTINGS", "Hotspot", "Erişim noktası"),
        Triple(Settings.ACTION_WIRELESS_SETTINGS, "Connections", "Bağlantılar"), Triple(Settings.ACTION_PRIVACY_SETTINGS, "Privacy", "Gizlilik"),
    )

    private val main = Handler(Looper.getMainLooper())
    fun rooted() = Shell.root == true
    private fun root(cmd: String) { Thread { runCatching { Shell.runRoot(cmd) } }.start() }

    private fun start(c: Context, i: Intent): Boolean = runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)

    /** Runs [id]; [svc] is the accessibility service for the system gestures (null: those do nothing). */
    fun run(c: Context, id: String, svc: AccessibilityService? = PanelsService.instance) {
        val g = { a: Int -> svc?.performGlobalAction(a) }
        when (id) {
            "none", "" -> {}
            "panel" -> PanelsService.instance?.openPanel()
            "recents" -> PanelsService.instance?.openRecents() ?: g(AccessibilityService.GLOBAL_ACTION_RECENTS)
            "home" -> g(AccessibilityService.GLOBAL_ACTION_HOME)
            "back" -> g(AccessibilityService.GLOBAL_ACTION_BACK)
            "notifications" -> g(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            "quick" -> g(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            "power" -> g(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            "split" -> if (Build.VERSION.SDK_INT >= 24) g(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            "lock" -> if (Build.VERSION.SDK_INT >= 28) g(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) else root("input keyevent 26")
            // the panel is closed first, so it is not in the picture
            "screenshot" -> main.postDelayed({ if (Build.VERSION.SDK_INT >= 28) g(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT) else root("input keyevent 120") }, 380)
            "lastapp" -> previousApp(c)
            "kill" -> PanelsService.instance?.front?.let { p -> if (p != c.packageName && p != "com.android.systemui") { closeApp(c, p); g(AccessibilityService.GLOBAL_ACTION_HOME) } }
            "torch" -> torch(c)
            "wifi" -> switch(c, id, "svc wifi enable", "svc wifi disable",
                if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS))
            "bluetooth" -> switch(c, id, "svc bluetooth enable", "svc bluetooth disable", Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            "data" -> switch(c, id, "svc data enable", "svc data disable",
                if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) else Intent(Settings.ACTION_DATA_ROAMING_SETTINGS))
            "airplane" -> switch(c, id, "cmd connectivity airplane-mode enable || (settings put global airplane_mode_on 1; am broadcast -a android.intent.action.AIRPLANE_MODE --ez state true)",
                "cmd connectivity airplane-mode disable || (settings put global airplane_mode_on 0; am broadcast -a android.intent.action.AIRPLANE_MODE --ez state false)",
                Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
            "location" -> switch(c, id, "cmd location set-location-enabled true || settings put secure location_mode 3",
                "cmd location set-location-enabled false || settings put secure location_mode 0", Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            "nfc" -> switch(c, id, "svc nfc enable", "svc nfc disable", Intent(Settings.ACTION_NFC_SETTINGS))
            "saver" -> switch(c, id, "cmd power set-mode 1 || settings put global low_power 1", "cmd power set-mode 0 || settings put global low_power 0",
                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
            "dnd" -> dnd(c)
            "rotate" -> rotate(c)
            "sound" -> ringer(c)
            "volup", "voldown" -> runCatching {
                (c.getSystemService(Context.AUDIO_SERVICE) as AudioManager).adjustStreamVolume(AudioManager.STREAM_MUSIC,
                    if (id == "volup") AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
            }
            "camera" -> start(c, Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            "settings" -> openSettings(c)
            else -> if (id.startsWith("act:")) activity(c, id)
        }
    }

    fun openSettings(c: Context) {
        start(c, Intent(Intent.ACTION_MAIN).setClassName(c, "com.umutk.pulse.ExtraToolActivity").putExtra("route", "panels"))
    }

    /** A switch: with root it is set straight away, without it the system's own page (or the small panel of Android 10+) opens. */
    private fun switch(c: Context, id: String, on: String, off: String, page: Intent) {
        if (rooted()) { val now = state(c, id) ?: false; root(if (now) off else on); PanelsService.instance?.stateChanged(); return }
        start(c, page)
    }

    /** Whether a switch is on now; null when it cannot be read. */
    fun state(c: Context, id: String): Boolean? = runCatching {
        when (id) {
            "torch" -> torchOn
            "wifi" -> (c.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager).isWifiEnabled
            "bluetooth" -> (c.getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager).adapter?.isEnabled
            "data" -> Settings.Global.getInt(c.contentResolver, "mobile_data", 0) == 1
            "airplane" -> Settings.Global.getInt(c.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
            "location" -> if (Build.VERSION.SDK_INT >= 28) (c.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager).isLocationEnabled else null
            "nfc" -> android.nfc.NfcAdapter.getDefaultAdapter(c)?.isEnabled
            "saver" -> (c.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).isPowerSaveMode
            "dnd" -> (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            "rotate" -> Settings.System.getInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
            else -> null
        }
    }.getOrNull()

    @Volatile var torchOn = false
    private var torchWatch = false
    private fun torch(c: Context) {
        val cm = c.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        if (!torchWatch) {
            torchWatch = true
            runCatching { cm.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) { torchOn = enabled; PanelsService.instance?.stateChanged() }
            }, main) }
        }
        runCatching {
            val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: return
            cm.setTorchMode(id, !torchOn); torchOn = !torchOn
        }
    }

    private fun dnd(c: Context) {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val on = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        if (nm.isNotificationPolicyAccessGranted) nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        else if (rooted()) root("cmd notification set_dnd ${if (on) "off" else "priority"}")
        else start(c, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        PanelsService.instance?.stateChanged()
    }

    private fun rotate(c: Context) {
        val on = state(c, "rotate") == true
        if (Settings.System.canWrite(c)) runCatching { Settings.System.putInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (on) 0 else 1) }
        else if (rooted()) root("settings put system accelerometer_rotation ${if (on) 0 else 1}")
        else start(c, Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${c.packageName}")))
        PanelsService.instance?.stateChanged()
    }

    /** Sound → vibrate → silent (silent needs the do-not-disturb access) → sound. */
    private fun ringer(c: Context) = runCatching {
        val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        am.ringerMode = when (am.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> if (nm.isNotificationPolicyAccessGranted) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
            else -> AudioManager.RINGER_MODE_NORMAL
        }
    }

    // ---- items ----

    /** Opens what a panel item points at. */
    fun open(c: Context, it: PItem) {
        when (it.kind) {
            "app" -> launch(c, it.a)
            "pair" -> pair(c, it.a, it.b)
            "contact" -> contact(c, it)
            "action" -> run(c, it.a)
            "setting" -> start(c, Intent(it.a))
            "web" -> start(c, Intent(Intent.ACTION_VIEW, Uri.parse(if (it.a.contains("://")) it.a else "https://${it.a}")))
            // a Toolkit tool never brings Pulse forward: a one-shot one just runs, the others open in a small window over the app in front
            "tool" -> if (!PanelPlay.direct(c, it.a)) com.umutk.pulse.features.ToolkitCatalog.pop(c, it.a)
        }
    }

    fun launch(c: Context, comp: String, adjacent: Boolean = false): Boolean {
        // an app of Secure Folder or another profile: started in its own user
        PanelsIcons.userOf(comp)?.let { u ->
            val target = ComponentName.unflattenFromString(PanelsIcons.bare(comp)) ?: return false
            val la = c.getSystemService(android.content.pm.LauncherApps::class.java)
            val h = runCatching { la.profiles.firstOrNull { (it.javaClass.getMethod("getIdentifier").invoke(it) as Int) == u } }.getOrNull()
            if (h != null && runCatching { la.startMainActivity(target, h, null, null); true }.getOrDefault(false)) return true
            if (rooted()) { root("am start --user $u -n '${target.flattenToShortString()}'"); return true }
            return false
        }
        val cn = ComponentName.unflattenFromString(comp)
        val i = if (cn != null) Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(cn)
            else c.packageManager.getLaunchIntentForPackage(comp) ?: return false
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        if (adjacent) i.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        return runCatching { c.startActivity(i); true }.getOrElse {
            // a launcher entry that is gone (the app was updated): its package's own start
            c.packageManager.getLaunchIntentForPackage(comp.substringBefore('/'))?.let { l -> runCatching { c.startActivity(l.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false) } ?: false
        }
    }

    /** Two apps side by side: the first full, then the second next to it (Android 12L and newer put them in split screen). */
    fun pair(c: Context, a: String, b: String) {
        launch(c, a)
        main.postDelayed({ launch(c, b, adjacent = true) }, 650)
    }

    /** An app in a small window above the others (Samsung's pop-up view), with root. */
    fun popup(c: Context, comp: String) {
        if (!rooted()) { freeform(c, comp); return }
        val cn = ComponentName.unflattenFromString(comp)
        val target = cn?.flattenToShortString() ?: (c.packageManager.getLaunchIntentForPackage(comp)?.component?.flattenToShortString() ?: return)
        root("am start --windowingMode 5 -n '$target'")
    }

    /** Without root: the app is asked to open as a window (the system's freeform mode, One UI's pop-up view); where the phone ignores it, it opens as usual. */
    private fun freeform(c: Context, comp: String) {
        val cn = ComponentName.unflattenFromString(comp)
        val i = (if (cn != null) Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(cn) else c.packageManager.getLaunchIntentForPackage(comp)) ?: return
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        val dm = c.resources.displayMetrics
        val w = (dm.widthPixels * .8f).toInt(); val h = (dm.heightPixels * .55f).toInt()
        val l = (dm.widthPixels - w) / 2; val t = (dm.heightPixels - h) / 3
        val o = android.app.ActivityOptions.makeBasic().setLaunchBounds(android.graphics.Rect(l, t, l + w, t + h))
        runCatching { android.app.ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(o, 5) }
        if (runCatching { c.startActivity(i, o.toBundle()) }.isFailure) launch(c, comp)
    }

    fun appInfo(c: Context, pkg: String) { start(c, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))) }

    private fun contact(c: Context, it: PItem) {
        val tap = PanelsCfg.contactTap
        val number = it.a
        when {
            tap == "call" && number.isNotBlank() -> {
                val i = Intent(if (c.checkSelfPermission(android.Manifest.permission.CALL_PHONE) == android.content.pm.PackageManager.PERMISSION_GRANTED) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)))
                start(c, i)
            }
            tap == "message" && number.isNotBlank() -> start(c, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number))))
            it.b.isNotBlank() -> start(c, Intent(Intent.ACTION_VIEW, Uri.parse(it.b)))
            number.isNotBlank() -> start(c, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))))
        }
    }

    // ---- recent apps ----

    private val skip = setOf("com.android.systemui", "com.sec.android.app.launcher", "com.google.android.apps.nexuslauncher", "android")

    private fun homePackage(c: Context): String? = runCatching {
        c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName
    }.getOrNull()

    /** The apps used last, newest first (packages with a launcher entry; Panels' own window and the home screen left out). */
    fun recentPackages(c: Context, days: Int = PanelsCfg.recDays, max: Int = PanelsCfg.recMax): List<String> {
        val home = homePackage(c)
        val launchable = runCatching {
            c.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).map { it.activityInfo.packageName }.toSet()
        }.getOrDefault(emptySet())
        fun keep(p: String) = p !in skip && p != home && p in launchable
        if (PanelsCfg.recSource == "auto" && rooted()) systemRecents().filter(::keep).distinct().take(max).takeIf { it.isNotEmpty() }?.let { return it }
        val um = c.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyList()
        val end = System.currentTimeMillis()
        val last = HashMap<String, Long>()
        runCatching {
            val ev = um.queryEvents(end - days * 86_400_000L, end)
            val e = UsageEvents.Event()
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e)
                @Suppress("DEPRECATION")
                if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) last[e.packageName] = e.timeStamp
            }
        }
        return last.entries.sortedByDescending { it.value }.map { it.key }.filter(::keep).filter { it !in PanelsService.dismissed }.take(max)
    }

    /** The system's own list of recent tasks, read with root ("dumpsys activity recents"), newest first. */
    fun systemRecents(): List<String> = runCatching {
        val out = Shell.runRoot("dumpsys activity recents")
        val re = Regex("""Recent #\d+: Task\{[0-9a-f]+ #\d+ type=(\w+) (?:A=\d+:|I=)([A-Za-z0-9_.]+)""")
        out.lineSequence().mapNotNull { l -> re.find(l)?.let { m -> if (m.groupValues[1] == "home" || m.groupValues[1] == "recents") null else m.groupValues[2] } }.toList()
    }.getOrDefault(emptyList())

    /** The app used before the one in front. */
    fun previousApp(c: Context) {
        val front = PanelsService.instance?.front
        val list = recentPackages(c, 2, 6)
        val target = list.firstOrNull { it != front } ?: return
        launch(c, target)
    }

    /** Stops an app (root), or asks Android to end its background work; it leaves Pulse's recent list either way. */
    fun closeApp(c: Context, pkg: String) {
        PanelsService.dismissed += pkg
        PanelsService.thumbs.remove(pkg)
        if (PanelsCfg.recKill && rooted()) root("am force-stop '$pkg'")
        else runCatching { (c.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).killBackgroundProcesses(pkg) }
    }

    // ---- the system's navigation (Samsung keys; root) ----

    /** Samsung's full-screen gestures without a bar: the gesture area stays working while the bar is hidden, and the hint line under apps. */
    fun samsungGestures(hint: Boolean) { root("settings put global navigation_bar_gesture_while_hidden 1; settings put global navigation_bar_gesture_hint ${if (hint) 1 else 0}") }
    /** Back to Samsung's buttons. */
    fun samsungButtons() { root("settings put global navigation_bar_gesture_while_hidden 0; settings put global navigation_bar_gesture_hint 1") }
    /** Android's own navigation modes (the overlays every phone has): gestural, 2button, 3button. */
    fun androidNavMode(mode: String) { root("cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.$mode") }

    /** The current value of a global setting (root, so Samsung's own keys can be read too). */
    fun readGlobal(key: String): String = runCatching { Shell.runRoot("settings get global $key").trim() }.getOrDefault("")
}
