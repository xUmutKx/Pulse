package com.umutk.pulse.extras.island

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What the island is set to. Geometry is in dp, measured from the top centre of the screen, so it can be set against the phone's own camera hole. */
object IslandPrefs {
    private fun sp(c: Context) = c.getSharedPreferences("pulse_island", Context.MODE_PRIVATE)

    var on by mutableStateOf(false)
    var top by mutableFloatStateOf(6f)          // distance of the pill's top edge from the top of the screen
    var x by mutableFloatStateOf(0f)            // sideways shift from the centre
    var w by mutableFloatStateOf(126f)          // resting width
    var h by mutableFloatStateOf(36f)           // resting height
    var rest by mutableStateOf(true)            // draw the resting pill (it hides behind the camera); off = nothing until there is something to show
    var music by mutableStateOf(true)
    var notif by mutableStateOf(true)
    var charge by mutableStateOf(true)
    var headset by mutableStateOf(true)
    var volume by mutableStateOf(true)
    var torch by mutableStateOf(true)
    var uninstall by mutableStateOf(true)
    var shot by mutableStateOf(true)
    var style by mutableStateOf("black")        // black / accent / art (the colour of the cover)
    var collapse by mutableIntStateOf(6)        // seconds before an opened island closes by itself; 0 = never
    var haptic by mutableStateOf(true)
    var led by mutableStateOf(false)            // notification light around the camera
    var ledStyle by mutableStateOf("ring")      // ring / dot / glow
    var ledAnim by mutableStateOf("pulse")      // pulse / swirl / still
    var ledAuto by mutableStateOf(true)         // colour of the app, else ledColor
    var ledColor by mutableIntStateOf(0xFFFFFFFF.toInt())
    var ledWidth by mutableFloatStateOf(3f)
    var ledSilent by mutableStateOf(false)      // also light for silent notifications
    var peek by mutableStateOf(true)            // a new alert first shows as one wide line for a moment, then settles into the small pill
    var slide by mutableStateOf(true)           // a sideways slide on the pill: next / previous song, or away with the alert
    var pinClock by mutableStateOf(false)       // the time beside the camera while nothing else is shown
    var pinBattery by mutableStateOf(false)     // the battery beside the camera while nothing else is shown
    var hideWide by mutableStateOf(true)        // away while the phone lies on its side (games, videos)
    var artBack by mutableStateOf(true)         // the opened song card has its cover, softened, behind it
    var lyrics by mutableStateOf(true)          // the line being sung, word by word when the lyrics have word times, on the island
    var lyricsWords by mutableStateOf(false)    // only lyrics with word times (karaoke) are shown
    // the sources after Essentials (ess/EssSources)
    var otp by mutableStateOf(true)             // one-time codes with Copy
    var progress by mutableStateOf(true)        // downloads, uploads, installs
    var call by mutableStateOf(true)            // a call, with its buttons
    var timer by mutableStateOf(true)           // timers, stopwatches, a ringing alarm
    var nav by mutableStateOf(true)             // the next turn of a navigation app
    var system by mutableStateOf(true)          // Wi-Fi, hotspot, airplane mode, sound mode, low battery, Bluetooth battery
    // the events after Expressive Cutout
    var usb by mutableStateOf(false)            // a USB cable or device
    var unplug by mutableStateOf(true)          // the charger taken off
    var unlock by mutableStateOf(false)         // the phone unlocked
    // notifications (after Expressive Cutout)
    var autoExpand by mutableStateOf(false)     // a new notification opens the card by itself
    var ignoreSilent by mutableStateOf(true)    // silent notifications stay off the island
    var showActs by mutableStateOf(true)        // the notification's own buttons (reply, mark as read) on the card
    var showApp by mutableStateOf(true)         // the app's name above the title
    var showTime by mutableStateOf(false)       // when it came
    var dismissClears by mutableStateOf(false)  // sliding an alert away also clears the notification from the shade
    var blockApps by mutableStateOf(emptySet<String>())  // apps that never reach the island
    var quietApps by mutableStateOf(emptySet<String>())  // apps that only show the small pill, never the card
    /** Per event: a colour of its own (0 = its own colour) and how long it stays, in seconds (0 = the usual). */
    val evColor = mutableStateMapOf<String, Int>()
    val evSecs = mutableStateMapOf<String, Int>()
    // behaviour
    var hideLock by mutableStateOf(false)       // away on the lock screen
    var spinArt by mutableStateOf(true)         // the cover turns while a song plays
    var appTime by mutableStateOf(true)         // the opened song card shows the time played and left
    // gestures: none / expand / shrink / open (the app) / dismiss / skip (song: next/previous; alert: dismiss) / settings
    var gTap by mutableStateOf("expand")
    var gTapOpen by mutableStateOf("open")
    var gUp by mutableStateOf("shrink")
    var gDown by mutableStateOf("expand")
    var gLeft by mutableStateOf("skip")
    var gRight by mutableStateOf("skip")
    var gLong by mutableStateOf("settings")
    // the resting pill: none / clock / date / battery / network / unread / text, on each side
    var emptyLeft by mutableStateOf("none")
    var emptyRight by mutableStateOf("none")
    var emptyText by mutableStateOf("")
    var batLook by mutableStateOf("ring")       // ring / pill
    var batPct by mutableStateOf("inside")      // inside / next / none
    // privacy dots (root or Shizuku for location; the camera and the microphone need nothing)
    var dots by mutableStateOf(false)
    var dotCam by mutableStateOf(true)
    var dotMic by mutableStateOf(true)
    var dotLoc by mutableStateOf(true)
    var dotCamColor by mutableIntStateOf(0xFF34C759.toInt())
    var dotMicColor by mutableIntStateOf(0xFFFF453A.toInt())
    var dotLocColor by mutableIntStateOf(0xFF0A84FF.toInt())
    var dotSide by mutableStateOf("right")      // left / right
    var dotStack by mutableStateOf("row")       // row / column
    // the status bar (root or Shizuku)
    var sb by mutableStateOf(false)
    var sbIcons by mutableStateOf(true)         // the notification icons
    var sbInfo by mutableStateOf(false)         // the system icons (Wi-Fi, battery)
    var sbClock by mutableStateOf(false)
    var sbAlerts by mutableStateOf(false)       // the heads-up pop-ups (the island shows them instead)
    var sbMode by mutableStateOf("always")      // always / busy (only while the island shows something)
    var sbLock by mutableStateOf(true)          // keep the status bar whole on the lock screen
    var priv by mutableStateOf("auto")          // auto / root / shizuku

    fun load(c: Context) {
        val p = sp(c)
        on = p.getBoolean("on", false); top = p.getFloat("top", 6f); x = p.getFloat("x", 0f); w = p.getFloat("w", 126f); h = p.getFloat("h", 36f); rest = p.getBoolean("rest", true)
        music = p.getBoolean("music", true); notif = p.getBoolean("notif", true); charge = p.getBoolean("charge", true); headset = p.getBoolean("headset", true)
        volume = p.getBoolean("volume", true); torch = p.getBoolean("torch", true); uninstall = p.getBoolean("uninstall", true); shot = p.getBoolean("shot", true)
        style = p.getString("style", "black") ?: "black"; collapse = p.getInt("collapse", 6); haptic = p.getBoolean("haptic", true)
        led = p.getBoolean("led", false); ledStyle = p.getString("ledStyle", "ring") ?: "ring"; ledAnim = p.getString("ledAnim", "pulse") ?: "pulse"; ledAuto = p.getBoolean("ledAuto", true)
        ledColor = p.getInt("ledColor", 0xFFFFFFFF.toInt()); ledWidth = p.getFloat("ledWidth", 3f); ledSilent = p.getBoolean("ledSilent", false)
        peek = p.getBoolean("peek", true); slide = p.getBoolean("slide", true); pinClock = p.getBoolean("pinClock", false); pinBattery = p.getBoolean("pinBattery", false)
        hideWide = p.getBoolean("hideWide", true); artBack = p.getBoolean("artBack", true); lyrics = p.getBoolean("lyrics", true); lyricsWords = p.getBoolean("lyricsWords", false)
        otp = p.getBoolean("otp", true); progress = p.getBoolean("progress", true); call = p.getBoolean("call", true); timer = p.getBoolean("timer", true)
        nav = p.getBoolean("nav", true); system = p.getBoolean("system", true)
        usb = p.getBoolean("usb", false); unplug = p.getBoolean("unplug", true); unlock = p.getBoolean("unlock", false)
        autoExpand = p.getBoolean("autoExpand", false); ignoreSilent = p.getBoolean("ignoreSilent", true); showActs = p.getBoolean("showActs", true)
        showApp = p.getBoolean("showApp", true); showTime = p.getBoolean("showTime", false); dismissClears = p.getBoolean("dismissClears", false)
        blockApps = p.getStringSet("blockApps", emptySet())?.toSet() ?: emptySet(); quietApps = p.getStringSet("quietApps", emptySet())?.toSet() ?: emptySet()
        evColor.clear(); evSecs.clear()
        p.all.forEach { (k, v) -> if (k.startsWith("ec.") && v is Int) evColor[k.drop(3)] = v; if (k.startsWith("es.") && v is Int) evSecs[k.drop(3)] = v }
        hideLock = p.getBoolean("hideLock", false); spinArt = p.getBoolean("spinArt", true); appTime = p.getBoolean("appTime", true)
        // the sideways slide used to be one switch
        val side = if (p.getBoolean("slide", true)) "skip" else "none"
        gTap = p.getString("gTap", "expand") ?: "expand"; gTapOpen = p.getString("gTapOpen", "open") ?: "open"; gUp = p.getString("gUp", "shrink") ?: "shrink"
        gDown = p.getString("gDown", "expand") ?: "expand"; gLeft = p.getString("gLeft", side) ?: side; gRight = p.getString("gRight", side) ?: side; gLong = p.getString("gLong", "settings") ?: "settings"
        // the clock and the battery beside the camera used to be two switches
        emptyLeft = p.getString("emptyLeft", if (pinClock) "clock" else "none") ?: "none"; emptyRight = p.getString("emptyRight", if (pinBattery) "battery" else "none") ?: "none"
        emptyText = p.getString("emptyText", "") ?: ""; batLook = p.getString("batLook", "ring") ?: "ring"; batPct = p.getString("batPct", "inside") ?: "inside"
        dots = p.getBoolean("dots", false); dotCam = p.getBoolean("dotCam", true); dotMic = p.getBoolean("dotMic", true); dotLoc = p.getBoolean("dotLoc", true)
        dotCamColor = p.getInt("dotCamColor", 0xFF34C759.toInt()); dotMicColor = p.getInt("dotMicColor", 0xFFFF453A.toInt()); dotLocColor = p.getInt("dotLocColor", 0xFF0A84FF.toInt())
        dotSide = p.getString("dotSide", "right") ?: "right"; dotStack = p.getString("dotStack", "row") ?: "row"
        sb = p.getBoolean("sb", false); sbIcons = p.getBoolean("sbIcons", true); sbInfo = p.getBoolean("sbInfo", false); sbClock = p.getBoolean("sbClock", false); sbAlerts = p.getBoolean("sbAlerts", false)
        sbMode = p.getString("sbMode", "always") ?: "always"; sbLock = p.getBoolean("sbLock", true); priv = p.getString("priv", "auto") ?: "auto"
        // the colour of the cover used to be a choice of its own; it is now a body of the phone looks
        if (style == "art" && !p.getBoolean("artMoved", false)) {
            p.edit().putBoolean("artMoved", true).apply()
            listOf("material", "amoled", "oneui", "coloros").forEach { l -> IslandStyle.save(c, l, IslandStyle.of(c, l).copy(bg = "art")) }
        }
    }

    fun pinned() = emptyLeft != "none" || emptyRight != "none"

    /** The colour an event is drawn in (0 = its own). */
    fun colorOf(kind: String) = evColor[kind] ?: 0
    /** How long a short alert of [kind] stays, in ms. */
    fun ttlOf(kind: String, usual: Long): Long = evSecs[kind]?.takeIf { it > 0 }?.let { it * 1000L } ?: usual

    fun save(c: Context) {
        sp(c).edit().putBoolean("on", on).putFloat("top", top).putFloat("x", x).putFloat("w", w).putFloat("h", h).putBoolean("rest", rest)
            .putBoolean("music", music).putBoolean("notif", notif).putBoolean("charge", charge).putBoolean("headset", headset).putBoolean("volume", volume)
            .putBoolean("torch", torch).putBoolean("uninstall", uninstall).putBoolean("shot", shot).putString("style", style).putInt("collapse", collapse).putBoolean("haptic", haptic)
            .putBoolean("led", led).putString("ledStyle", ledStyle).putString("ledAnim", ledAnim).putBoolean("ledAuto", ledAuto).putInt("ledColor", ledColor).putFloat("ledWidth", ledWidth).putBoolean("ledSilent", ledSilent)
            .putBoolean("peek", peek).putBoolean("slide", slide).putBoolean("pinClock", pinClock).putBoolean("pinBattery", pinBattery).putBoolean("hideWide", hideWide).putBoolean("artBack", artBack).putBoolean("lyrics", lyrics).putBoolean("lyricsWords", lyricsWords)
            .putBoolean("otp", otp).putBoolean("progress", progress).putBoolean("call", call).putBoolean("timer", timer).putBoolean("nav", nav).putBoolean("system", system)
            .putBoolean("usb", usb).putBoolean("unplug", unplug).putBoolean("unlock", unlock)
            .putBoolean("autoExpand", autoExpand).putBoolean("ignoreSilent", ignoreSilent).putBoolean("showActs", showActs).putBoolean("showApp", showApp).putBoolean("showTime", showTime)
            .putBoolean("dismissClears", dismissClears).putStringSet("blockApps", blockApps).putStringSet("quietApps", quietApps)
            .putBoolean("hideLock", hideLock).putBoolean("spinArt", spinArt).putBoolean("appTime", appTime)
            .putString("gTap", gTap).putString("gTapOpen", gTapOpen).putString("gUp", gUp).putString("gDown", gDown).putString("gLeft", gLeft).putString("gRight", gRight).putString("gLong", gLong)
            .putString("emptyLeft", emptyLeft).putString("emptyRight", emptyRight).putString("emptyText", emptyText).putString("batLook", batLook).putString("batPct", batPct)
            .putBoolean("dots", dots).putBoolean("dotCam", dotCam).putBoolean("dotMic", dotMic).putBoolean("dotLoc", dotLoc)
            .putInt("dotCamColor", dotCamColor).putInt("dotMicColor", dotMicColor).putInt("dotLocColor", dotLocColor).putString("dotSide", dotSide).putString("dotStack", dotStack)
            .putBoolean("sb", sb).putBoolean("sbIcons", sbIcons).putBoolean("sbInfo", sbInfo).putBoolean("sbClock", sbClock).putBoolean("sbAlerts", sbAlerts)
            .putString("sbMode", sbMode).putBoolean("sbLock", sbLock).putString("priv", priv)
            .also { e -> sp(c).all.keys.filter { it.startsWith("ec.") || it.startsWith("es.") }.forEach { e.remove(it) }; evColor.forEach { (k, v) -> if (v != 0) e.putInt("ec.$k", v) }; evSecs.forEach { (k, v) -> if (v > 0) e.putInt("es.$k", v) } }
            .apply()
    }

    fun enabled(kind: String) = when (kind) {
        "music" -> music; "notif" -> notif; "charge" -> charge; "headset", "bt" -> headset; "volume" -> volume; "torch" -> torch; "uninstall" -> uninstall; "shot" -> shot
        "otp" -> otp; "progress" -> progress; "call" -> call; "timer" -> timer; "nav" -> nav; "system" -> system
        "usb" -> usb; "unplug" -> unplug; "unlock" -> unlock; else -> true
    }
}
