package com.umutk.pulse.extras.launcher

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr
import java.io.File

/**
 * What each distribution is known for, as things that work on the desktop: tiling and Night Light, snapshots, the settings as a text file, the privacy dashboard ...
 * Every distribution has fifteen of them ([of]); the window "linux:distro" shows them (DistroPages.kt) and [DistroLayer] does what stays on the desktop.
 */
internal object DistroKit {
    /** A row of the window: a switch ([key]), one of a few ([pick]), something done at once ([act]), a page of this window ([page]) or another program ([route]). */
    class Feat(val icon: String, val en: String, val trName: String, val key: String = "", val def: Boolean = false, val route: String = "", val page: String = "",
        val pick: (() -> List<Pair<String, String>>)? = null, val now: () -> String = { "" }, val put: (Context, String) -> Unit = { _, _ -> }, val act: ((Context) -> Unit)? = null)

    private fun flip(icon: String, en: String, trk: String, key: String, def: Boolean = false) = Feat(icon, en, trk, key = key, def = def)
    private fun go(icon: String, en: String, trk: String, route: String) = Feat(icon, en, trk, route = route)
    private fun page(icon: String, en: String, trk: String, page: String) = Feat(icon, en, trk, page = page)

    private val ALL: Map<String, Feat> = mapOf(
        "corners" to flip("expand", "Hot corners", "Etkin köşeler", "dk.corners"),
        "tile" to flip("tiles", "Tiling windows", "Döşenen pencereler", "dk.tile"),
        "night" to Feat("sleep", "Night Light", "Gece Işığı", pick = { listOf("" to tr("Off", "Kapalı"), "eve" to tr("Evenings", "Akşamları"), "on" to tr("Always", "Her zaman")) }, now = { LauncherPrefs.lxStr("dk.night", "") }, put = { c, v -> LauncherPrefs.setLx(c, "dk.night", v) }),
        "conky" to flip("gauge", "Conky", "Conky", "dk.conky"),
        "eyes" to flip("eye", "xeyes", "xeyes", "dk.eyes"),
        "awake" to flip("sunny", "Caffeine", "Kafein", "dk.awake"),
        "slide" to Feat("image", "Wallpaper slideshow", "Duvar kâğıdı gösterisi", pick = { listOf("0" to tr("Off", "Kapalı"), "5" to tr("5 min", "5 dk"), "15" to tr("15 min", "15 dk"), "60" to tr("1 h", "1 sa")) }, now = { LauncherPrefs.lxStr("dk.slide", "0") }, put = { c, v -> LauncherPrefs.setLx(c, "dk.slide", v) }),
        "ws" to Feat("window", "Workspaces", "Çalışma alanları", pick = { (1..8).map { "$it" to "$it" } }, now = { "${LinuxDesk.count()}" }, put = { c, v -> LinuxDesk.setCount(c, v.toInt()) }),
        "layout" to Feat("laptop", "Layout", "Düzen", pick = { listOf("panel" to "Panel", "dock" to tr("Dock", "Rıhtım"), "ring" to tr("Ring", "Halka"), "float" to tr("Floating", "Yüzen"), "space" to tr("Space", "Uzay")) }, now = { layout() }, put = { c, v -> layout(c, v) }),
        "gfx" to Feat("cube", "Graphics", "Grafik", pick = { levels() }, now = { level() }, put = { c, v -> level(c, v) }),
        "game" to Feat("games", "Game mode", "Oyun modu", pick = { listOf("" to tr("Off", "Kapalı"), "on" to tr("On", "Açık")) }, now = { if (LauncherPrefs.lxStr("dk.game", "").isEmpty()) "" else "on" }, put = { c, v -> game(c, v == "on") }),
        "dnd" to Feat("bell", "Do Not Disturb", "Rahatsız Etme", act = { quiet(it) }),
        "focus" to Feat("timer", "Focus 25 / 5", "Odak 25 / 5", act = { focus() }),
        "fortune" to page("chat", "fortune | cowsay", "fortune | cowsay", "fortune"),
        "snaps" to page("restore", "Snapshots", "Anlık görüntüler", "snaps"),
        "conf" to page("document", "Settings as text", "Metin olarak ayarlar", "conf"),
        "priv" to page("shield", "Privacy", "Gizlilik", "priv"),
        "pass" to page("key", "Password generator", "Parola üretici", "pass"),
        "arrange" to Feat("gridView", "Tile the windows now", "Pencereleri şimdi döşe", act = { arrange() }),
        "cascade" to Feat("copy", "Cascade the windows", "Pencereleri basamakla", act = { cascade() }),
        "desktop" to Feat("windows", "Show desktop", "Masaüstünü göster", act = { LinuxDesk.showDesktop(LauncherPrefs.look) }),
        "matrix" to flip("code", "Matrix rain", "Matrix yağmuru", "matrix"),
        "g3" to flip("cube", "3D glass windows", "3B cam pencereler", "g3.on"),
        "wx" to flip("rain", "Weather on the desktop", "Masaüstünde hava", "sky.wx"),
        "tux" to flip("bird", "Tux", "Tux", "tux.on"),
        "space" to flip("planet", "Space", "Uzay", "sky.wall"),
        "pkg" to go("package", "Package manager", "Paket yöneticisi", "page:terminal"),
        "tools" to go("lock", "Security tools", "Güvenlik araçları", "linux:kali"),
        "store" to go("download", "Software", "Yazılımlar", "linux:store"),
        "updates" to go("refresh", "Updates", "Güncellemeler", "linux:updates"),
        "mon" to go("performance", "System Monitor", "Sistem İzleyici", "linux:sysmon"),
        "disk" to go("disk", "Disk Usage", "Disk Kullanımı", "linux:disk"),
        "term" to go("palette", "Terminal colours", "Uçbirim renkleri", "linux:settings:term"),
        "panel" to go("align", "Panel", "Panel", "linux:settings:panel"),
        "cursor" to go("pointer", "Cursor", "İmleç", "page:pointer"),
        "hw" to go("info", "Hardware", "Donanım", "linux:settings:about"),
        "bleach" to go("clean", "Clean up", "Temizlik", "cache"),
        "startup" to go("startup", "Startup programs", "Başlangıç programları", "page:startup"),
        "services" to go("services", "Services", "Hizmetler", "page:services"),
        "net" to go("wifi", "Network", "Ağ", "netlab"),
        "usage" to go("histogram", "Data usage", "Veri kullanımı", "netusage"),
        "clip" to go("clipboard", "Clipboard", "Pano", "linux:clip"),
        "shot" to go("screenshot", "Screenshot", "Ekran görüntüsü", "linux:shot"),
        "files" to go("folder", "Files", "Dosyalar", "page:filestabs"),
        "code" to go("code", "Code editor", "Kod düzenleyici", "code"),
        "temps" to go("thermal", "Temperatures", "Sıcaklıklar", "tempgraph"),
        "power" to go("battery", "Power", "Güç", "battery"),
        "share" to go("share", "Send to a device", "Cihaza gönder", "localsend"),
        "hub" to go("palette", "Linux Mix", "Linux Mix", "linux:mix"),
        "games" to go("games", "Games", "Oyunlar", "gamehub"),
        "music" to go("music", "Music", "Müzik", "music"),
    )

    /** The fifteen of each distribution; "id:Name" is the name the distribution itself uses. */
    private val SETS: Map<String, String> = mapOf(
        "mix" to "hub,layout,gfx,g3,space,wx,tux,tile,night,snaps,priv,tools,store,focus,game",
        "kali" to "tools,tile,night,snaps,conky,matrix,net,usage,pkg:apt,term,panel,pass,clip,shot,hw:inxi",
        "ubuntu" to "corners:Activities,night,tile:Tiling Assistant,store:App Center,updates:Software Updater,dnd,layout,ws,shot,startup,power,files,pkg:apt,share:Quick Share,hw:About",
        "parrot" to "priv,pass,usage,net,tools:Parrot Tools,bleach:BleachBit,clip,snaps:Timeshift,conky,dnd,services,pkg:parrot-upgrade,term,night,hw:inxi",
        "mint" to "snaps:Timeshift,updates:Update Manager,store:Software Manager,corners:Hot Corners,share:Warpinator,slide:Backgrounds,desktop,ws:Expo,night,panel,startup,bleach,disk,pkg:apt,hw:System Info",
        "arch" to "conf:dotfiles,pkg:pacman,tile,conky,fortune,hw:neofetch,services:systemctl,startup,snaps:Snapper,ws,layout,panel,cursor,term,mon:htop",
        "fedora" to "corners:Activities,night,updates:dnf upgrade,pkg:dnf,store:Software,ws,dnd,focus:Pomodoro,snaps:Btrfs Snapshots,code,power:Power Mode,files,shot,awake,hw:About",
        "zorin" to "layout:Zorin Appearance,share:Zorin Connect,store:Software,updates,desktop,night,g3,slide,corners,arrange:Window tiling,panel,startup,shot,music,hw:About",
        "debian" to "updates:Synaptic,pkg:apt,store:Software,services:systemctl,disk:Disk Usage Analyzer,snaps:Timeshift,startup,files,mon:System Monitor,net,power,corners:Activities,night,term,hw:About",
        "elementary" to "dnd,focus,store:AppCenter,corners:Hot Corners,night,desktop,ws:Multitasking View,slide,files,music,shot,code,share,power,hw:About",
        "blackarch" to "tools,pkg:pacman,matrix,tile,net,usage,pass,priv,conky,term,services:systemctl,clip,bleach,shot,hw:neofetch",
        "manjaro" to "pkg:pamac,updates,hw:Hardware Detection,snaps:Timeshift,layout:Layout Switcher,night,ws,panel,cursor,mon,services,startup,fortune,store:Pamac,term",
        "archcraft" to "tile,arrange,cascade,ws,conky,conf:dotfiles,pkg:pacman,term,focus,slide,eyes,panel,cursor,shot,hw:neofetch",
        "garuda" to "game:Garuda Gamer,snaps:Snapper,hub:Garuda Assistant,gfx,games,bleach:Stacer,pkg:pacman,g3,night,conky,mon:btop,temps,updates,startup,hw:neofetch",
        "mx" to "snaps:MX Snapshot,conky:Conky Manager,panel:MX Tweak,pkg:MX Package Installer,services,bleach:MX Cleanup,startup,usage,disk,updates,cascade,term,eyes,shot,hw:Quick System Info",
        "opensuse" to "hub:YaST,snaps:Snapper,pkg:zypper,updates,services,startup,net,disk:Partitioner,mon,ws,night,panel,store,conf,hw:Hardware Information",
        "nixos" to "conf:configuration.nix,snaps:Generations,pkg:nix-env,services:systemctl,startup,corners:Activities,ws,night,tile,code,term,store,disk,bleach:nix-collect-garbage,hw:About",
        "pop" to "tile:Pop Shell,arrange,ws,layout:Dock and Panel,game,gfx:Graphics Mode,store:Pop!_Shop,updates,corners:Hot Corner,night,power:Power Profiles,games,shot,awake,hw:About",
        "rocky" to "updates:dnf upgrade,pkg:dnf,services:systemctl,startup,net,disk:Disk Usage Analyzer,mon,snaps:Btrfs Snapshots,corners:Activities,ws,files,term,usage,power,hw:Cockpit",
        "alma" to "updates:dnf upgrade,pkg:dnf,services:systemctl,priv,net,disk:Disk Usage Analyzer,mon:Cockpit,snaps:Btrfs Snapshots,corners:Activities,ws,dnd,term,code,pass,hw:About",
        "lubuntu" to "gfx,panel:LXQt Panel,cascade,arrange,desktop,store:Discover,updates,pkg:apt,startup,mon:qps,shot:ScreenGrab,bleach,clip:Qlipper,ws,hw:About",
    )

    /** The distribution the desktop wears: the mix, or the plain desktop's own. */
    fun distroId(look: String = LauncherPrefs.look): String = LinuxMix.of(look)?.id ?: when (look) { "linuxmint" -> "mint"; "debian", "ubuntu" -> look; else -> "kali" }
    fun name(id: String) = LinuxMix.ALL.firstOrNull { it.id == id }?.name ?: id
    fun of(id: String): List<Pair<Feat, String>> = SETS[id].orEmpty().split(',').mapNotNull { s -> val f = ALL[s.substringBefore(':')] ?: return@mapNotNull null; f to (s.substringAfter(':', "").ifEmpty { tr(f.en, f.trName) }) }

    // ---------------------------------------------------------------- graphics and layout
    fun levels() = listOf("low" to tr("Low", "Düşük"), "mid" to tr("Medium", "Orta"), "high" to tr("High", "Yüksek"))
    fun level(): String = if (LauncherPrefs.lxOn("lite", false)) "low" else if (LauncherPrefs.lxStr("sky.q", "mid") == "ultra") "high" else "mid"
    fun level(c: Context, v: String) {
        val p = LauncherPrefs
        p.lx = p.lx + mapOf("lite" to "${v == "low"}", "sky.lite" to "${v == "low"}", "g3.lite" to "${v == "low"}", "sky.q" to when (v) { "low" -> "low"; "high" -> "ultra"; else -> "mid" })
        if (v == "low") p.linuxGlass = false
        p.save(c); LinuxWalls.rev++
    }

    fun layout(): String = when { LauncherPrefs.lxOn("float.on", false) -> "float"; LauncherPrefs.lxOn("ring.on", false) -> "ring"; LauncherPrefs.lxOn("sky.bar", false) -> "space"; LauncherPrefs.lxOn("dock", true) && lxXfce(LauncherPrefs.look) -> "dock"; else -> "panel" }
    fun layout(c: Context, v: String) {
        val p = LauncherPrefs
        p.lx = p.lx + mapOf("ring.on" to "${v == "ring"}", "float.on" to "${v == "float"}", "sky.bar" to "${v == "space"}", "dock" to "${v == "dock"}")
        p.dockShown = true; p.save(c)
        // the dock is Xfce's: a desktop without one changes to it
        val d = distro(p.look.takeIf { it in LINUX_LOOKS } ?: return)
        if (v == "dock" && !lxXfce(d)) setLxDesk(c, d, "xfce")
    }

    /** Low graphics while a game is on; off puts the level of before back. */
    fun game(c: Context, on: Boolean) {
        val was = LauncherPrefs.lxStr("dk.game", "")
        if (on && was.isEmpty()) { val l = level(); level(c, "low"); LauncherPrefs.setLx(c, "dk.game", l) }
        else if (!on && was.isNotEmpty()) { LauncherPrefs.setLx(c, "dk.game", ""); level(c, was) }
    }

    var quietRev by mutableIntStateOf(0)
    private fun nm(c: Context) = c.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    fun isQuiet(c: Context): Boolean = android.os.Build.VERSION.SDK_INT >= 23 && runCatching { val f = nm(c)?.currentInterruptionFilter; f != null && f != NotificationManager.INTERRUPTION_FILTER_ALL && f != NotificationManager.INTERRUPTION_FILTER_UNKNOWN }.getOrDefault(false)
    /** The phone's own Do Not Disturb; the phone's page for it opens when Pulse may not change it yet. */
    fun quiet(c: Context) {
        if (android.os.Build.VERSION.SDK_INT < 23) return
        val n = nm(c) ?: return
        if (!n.isNotificationPolicyAccessGranted) { runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }; return }
        runCatching { n.setInterruptionFilter(if (isQuiet(c)) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY) }; quietRev++
    }

    // ---------------------------------------------------------------- windows
    /** The room of the windows in dp, told by the window layer. */
    var areaW by mutableFloatStateOf(0f)
    var areaH by mutableFloatStateOf(0f)
    fun here(look: String) = DesktopWindows.list.filter { !it.min && it.leave == 0 && !it.above && !it.shade && it.start != "win:pc" && !AppWindows.isTask(it) && LinuxDesk.shows(it, look) }

    /** One big window and the others beside it (under it on an upright phone), as tiling desktops put them. The newest window is the big one. */
    fun arrange(look: String = LauncherPrefs.look) {
        val l = here(look).sortedByDescending { it.id }; val w = areaW; val h = areaH
        if (l.isEmpty() || w <= 0f || h <= 0f) return
        val g = 6f
        fun put(d: DWin, x: Float, y: Float, ww: Float, hh: Float) {
            if (d.restore == null && !d.max) d.restore = floatArrayOf(d.x, d.y, d.wDp, d.hDp)
            d.max = false; d.x = x; d.y = y; d.wDp = ww; d.hDp = hh
        }
        if (l.size == 1) { put(l[0], g, g, w - 2 * g, h - 2 * g); return }
        val rest = l.drop(1)
        if (w > h) {
            val half = (w - 3 * g) / 2; put(l[0], g, g, half, h - 2 * g)
            val hh = ((h - g) / rest.size - g).coerceAtLeast(120f)
            rest.forEachIndexed { i, d -> put(d, half + 2 * g, g + i * (hh + g), half, hh) }
        } else {
            val half = (h - 3 * g) / 2; put(l[0], g, g, w - 2 * g, half)
            // two beside each other at the most: a phone is narrow
            val cols = if (rest.size > 1) 2 else 1; val rows = (rest.size + cols - 1) / cols; val ww = (w - g) / cols - g; val hh = ((half + g) / rows - g).coerceAtLeast(120f)
            rest.forEachIndexed { i, d -> val last = i == rest.size - 1 && rest.size % cols != 0; put(d, g + (i % cols) * (ww + g), half + 2 * g + (i / cols) * (hh + g), if (last) w - 2 * g else ww, hh) }
        }
    }
    fun untile() { DesktopWindows.list.forEach { DesktopWindows.unsnap(it) } }
    fun cascade() {
        val l = here(LauncherPrefs.look).sortedBy { it.z }; if (l.isEmpty() || areaW <= 0f) return
        val ww = areaW * .78f; val hh = areaH * .66f; val sx = (areaW - ww) / l.size.coerceAtLeast(2); val sy = ((areaH - hh) / l.size.coerceAtLeast(2)).coerceAtMost(34f)
        l.forEachIndexed { i, d -> d.restore = null; d.max = false; d.x = i * sx; d.y = i * sy; d.wDp = ww; d.hDp = hh }
    }

    // ---------------------------------------------------------------- focus timer
    /** When the running part ends (elapsedRealtime, 0 = off) and whether it is the work or the break. */
    var focusEnd by mutableLongStateOf(0L)
    var focusWork by mutableStateOf(true)
    fun focus() { if (focusEnd != 0L) focusEnd = 0L else { focusWork = true; focusEnd = android.os.SystemClock.elapsedRealtime() + 25 * 60_000L } }

    // ---------------------------------------------------------------- night light
    fun nightOn(): Boolean = when (LauncherPrefs.lxStr("dk.night", "")) { "on" -> true; "eve" -> java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY).let { it >= 20 || it < 7 }; else -> false }

    // ---------------------------------------------------------------- snapshots of the launcher's settings
    var snapRev by mutableIntStateOf(0)
    private fun dir(c: Context) = File(c.filesDir, "desk_snapshots")
    fun snaps(c: Context): List<File> = dir(c).listFiles { f -> f.name.endsWith(".properties") }.orEmpty().sortedByDescending { it.name.substringBefore('.').toLongOrNull() ?: 0L }
    /** Keeps the settings as they are now; the newest twenty stay. */
    fun snap(c: Context) {
        runCatching { LauncherPrefs.save(c); dir(c).mkdirs(); File(c.filesDir, "launcher.properties").copyTo(File(dir(c), "${System.currentTimeMillis()}.properties"), true); snaps(c).drop(20).forEach { it.delete() } }
        snapRev++
    }
    fun back(c: Context, f: File) {
        runCatching { val to = File(c.filesDir, "launcher.properties"); val tmp = File(to.path + ".snap"); f.copyTo(tmp, true); if (!tmp.renameTo(to)) { tmp.copyTo(to, true); tmp.delete() }; LauncherPrefs.load(c) }
        LinuxWalls.rev++
    }

    // ---------------------------------------------------------------- the settings as text
    fun text(): String = LauncherPrefs.lx.toSortedMap().entries.filter { '\n' !in it.value }.joinToString("\n") { "${it.key} = ${it.value}" }
    /** Puts the text in place: a line taken out goes back to its default. The number of the first line that can't be read, or 0. */
    fun apply(c: Context, t: String): Int {
        val m = HashMap<String, String>()
        t.lines().forEachIndexed { i, s0 ->
            val s = s0.trim(); if (s.isEmpty() || s.startsWith("#")) return@forEachIndexed
            val k = s.substringBefore('=').trim(); if ('=' !in s || !KEY.matches(k)) return i + 1
            m[k] = s.substringAfter('=').trim()
        }
        snap(c)
        LauncherPrefs.lx = LauncherPrefs.lx.filter { '\n' in it.value } + m; LauncherPrefs.save(c); LinuxWalls.rev++
        return 0
    }
    private val KEY = Regex("[A-Za-z0-9_.\\-]+")

    // ---------------------------------------------------------------- privacy: which apps may use what
    class Guard(val icon: String, val en: String, val trName: String, vararg val perms: String)
    val GUARDS = listOf(
        Guard("camera", "Camera", "Kamera", "android.permission.CAMERA"),
        Guard("mic", "Microphone", "Mikrofon", "android.permission.RECORD_AUDIO"),
        Guard("location", "Location", "Konum", "android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"),
        Guard("person", "Contacts", "Kişiler", "android.permission.READ_CONTACTS"),
        Guard("messages", "SMS", "SMS", "android.permission.READ_SMS", "android.permission.RECEIVE_SMS"),
        Guard("phone", "Phone and calls", "Telefon ve aramalar", "android.permission.READ_CALL_LOG", "android.permission.READ_PHONE_STATE", "android.permission.CALL_PHONE"),
        Guard("calendar", "Calendar", "Takvim", "android.permission.READ_CALENDAR"),
        Guard("image", "Photos and files", "Fotoğraflar ve dosyalar", "android.permission.READ_EXTERNAL_STORAGE", "android.permission.READ_MEDIA_IMAGES", "android.permission.READ_MEDIA_VIDEO"))
    class Has(val pkg: String, val label: String)
    fun guard(c: Context): Map<Guard, List<Has>> {
        val pm = c.packageManager
        val all = runCatching { pm.getInstalledPackages(PackageManager.GET_PERMISSIONS) }.getOrDefault(emptyList()).filter { p -> p.applicationInfo?.let { it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 } == true }
        val names = HashMap<String, String>()
        return GUARDS.associateWith { g ->
            all.filter { p -> p.requestedPermissions?.withIndex()?.any { (i, n) -> n in g.perms && ((p.requestedPermissionsFlags?.getOrNull(i) ?: 0) and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0 } == true }
                .map { p -> Has(p.packageName, names.getOrPut(p.packageName) { p.applicationInfo?.loadLabel(pm)?.toString() ?: p.packageName }) }.sortedBy { it.label.lowercase() }
        }
    }

    fun password(n: Int, signs: Boolean): String {
        val sets = listOf("abcdefghijkmnopqrstuvwxyz", "ABCDEFGHJKLMNPQRSTUVWXYZ", "23456789") + if (signs) listOf("!@#$%&*+-=?") else emptyList()
        val r = java.security.SecureRandom(); val all = sets.joinToString("")
        // one of each kind at least, in a random order
        val out = sets.map { it[r.nextInt(it.length)] }.toMutableList()
        while (out.size < n) out += all[r.nextInt(all.length)]
        for (i in out.size - 1 downTo 1) { val j = r.nextInt(i + 1); val t = out[i]; out[i] = out[j]; out[j] = t }
        return out.joinToString("")
    }
}
