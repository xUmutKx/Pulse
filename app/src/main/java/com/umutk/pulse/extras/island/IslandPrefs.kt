package com.umutk.pulse.extras.island

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
    }

    fun save(c: Context) {
        sp(c).edit().putBoolean("on", on).putFloat("top", top).putFloat("x", x).putFloat("w", w).putFloat("h", h).putBoolean("rest", rest)
            .putBoolean("music", music).putBoolean("notif", notif).putBoolean("charge", charge).putBoolean("headset", headset).putBoolean("volume", volume)
            .putBoolean("torch", torch).putBoolean("uninstall", uninstall).putBoolean("shot", shot).putString("style", style).putInt("collapse", collapse).putBoolean("haptic", haptic)
            .putBoolean("led", led).putString("ledStyle", ledStyle).putString("ledAnim", ledAnim).putBoolean("ledAuto", ledAuto).putInt("ledColor", ledColor).putFloat("ledWidth", ledWidth).putBoolean("ledSilent", ledSilent)
            .putBoolean("peek", peek).putBoolean("slide", slide).putBoolean("pinClock", pinClock).putBoolean("pinBattery", pinBattery).putBoolean("hideWide", hideWide).putBoolean("artBack", artBack).putBoolean("lyrics", lyrics).putBoolean("lyricsWords", lyricsWords)
            .putBoolean("otp", otp).putBoolean("progress", progress).putBoolean("call", call).putBoolean("timer", timer).putBoolean("nav", nav).putBoolean("system", system).apply()
    }

    fun enabled(kind: String) = when (kind) {
        "music" -> music; "notif" -> notif; "charge" -> charge; "headset", "bt" -> headset; "volume" -> volume; "torch" -> torch; "uninstall" -> uninstall; "shot" -> shot
        "otp" -> otp; "progress" -> progress; "call" -> call; "timer" -> timer; "nav" -> nav; "system" -> system; else -> true
    }
}
