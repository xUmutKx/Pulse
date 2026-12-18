package com.umutk.pulse.watch.apps

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.umutk.pulse.watch.ui.W

/** One app of the watch: where it is opened, its name and icon, a line about it, and its page. */
class WatchApp(val route: String, val name: String, val icon: String, val about: String, val screen: @Composable () -> Unit)

object Apps {
    /** Opens another app page from inside a page (set by the navigation host). */
    var open: (String) -> Unit = {}
    val all = listOf(
        WatchApp("phone", "Phone", "📱", "Find it, its music and files") { PhoneScreen(onOpen = { Apps.open(it) }) },
        WatchApp("nowplaying", "Now playing", "🎵", "The phone's music") { NowPlayingScreen() },
        WatchApp("phonefiles", "Phone files", "📂", "Explore the phone, copy fast") { PhoneFilesScreen() },
        WatchApp("maps", "Maps", "🗺", "The map, places, turns on the wrist") { MapsScreen() },
        WatchApp("notifs", "Notifications", "🔔", "The phone's, answer and clear") { NotifsScreen() },
        WatchApp("controls", "Phone controls", "🎛", "Wi-Fi, Bluetooth, do not disturb, lock") { ControlsScreen() },
        WatchApp("music", "Music", "🎧", "Songs on the watch") { MusicScreen() },
        WatchApp("video", "Video", "🎬", "Videos on the watch") { VideoScreen() },
        WatchApp("youtube", "YouTube", "▶", "Search, play, save to the watch") { YouTubeScreen() },
        WatchApp("messages", "Messages", "💬", "The phone's SMS, answer by voice") { MessagesScreen() },
        WatchApp("remote", "Remote", "🎛", "The phone's music, volume, camera, slides") { RemoteScreen() },
        WatchApp("calendar", "Calendar", "📅", "The month and the day's events") { CalendarScreen() },
        WatchApp("games", "Games", "🎮", "Five games for the round screen") { GameHubScreen() },
        WatchApp("toolkit", "Toolkit", "🧰", "All the small tools") { ToolkitScreen() },
        WatchApp("stopwatch", "Stopwatch", "⏱", "Laps, to the hundredth") { StopwatchScreen() },
        WatchApp("timer", "Timer", "⏲", "Turn the crown to set it") { TimerScreen() },
        WatchApp("world", "World clock", "🌍", "Cities and their time") { WorldClockScreen() },
        WatchApp("pomodoro", "Pomodoro", "🍅", "Work 25, rest 5") { PomodoroScreen() },
        WatchApp("heart", "Heart rate", "❤", "From the watch's sensor") { HeartScreen() },
        WatchApp("steps", "Steps", "👣", "Since the watch started") { StepsScreen() },
        WatchApp("breathe", "Breathe", "🌬", "In, hold, out") { BreatheScreen() },
        WatchApp("compass", "Compass", "🧭", "North and the heading") { CompassScreen() },
        WatchApp("battery", "Battery & device", "🔋", "Charge, heat, memory") { BatteryScreen() },
        WatchApp("calc", "Calculator", "🧮", "Round keys") { CalculatorScreen() },
        WatchApp("notes", "Notes", "📝", "Speak or type") { NotesScreen() },
        WatchApp("counter", "Counter", "➕", "Count with the crown") { CounterScreen() },
        WatchApp("dice", "Dice & coin", "🎲", "Roll or flip") { DiceScreen() },
        WatchApp("metronome", "Metronome", "🎵", "Beats on the wrist") { MetronomeScreen() },
        WatchApp("light", "Flashlight", "🔦", "The whole screen white") { FlashlightScreen() },
        WatchApp("apps", "Apps", "📱", "Open what is on the watch") { AppsScreen() },
        WatchApp("files", "Files", "📁", "Explorer, send to the phone, APKs") { FilesScreen() },
        WatchApp("water", "Water", "💧", "Glasses today") { WaterScreen() },
        WatchApp("tip", "Tip", "💵", "Bill, tip and split") { TipScreen() },
        WatchApp("reaction", "Reaction", "⚡", "Tap on green") { ReactionScreen() },
        WatchApp("convert", "Convert", "🔁", "°C °F, km mi, kg lb, cm in") { ConvertScreen() },
        WatchApp("settings", "Settings", "⚙", "Accent, crown ticks, clock") { SettingsScreen() },
    )
    /** Pages opened from inside another page only (not in the list of apps). */
    val inner = listOf(
        WatchApp("files_rename", "Rename", "✏", "") { RenameScreen() },
    )
}

/** What the watch keeps: the settings, the notes, the counter, the cities. */
object Prefs {
    private var p: SharedPreferences? = null
    var crownTicks = true
    val ACCENTS = listOf(0xFF4FC3F7, 0xFF5BD68A, 0xFFFFB74D, 0xFFFF6E91, 0xFFB388FF, 0xFFFFFFFF)

    fun load(c: Context) {
        val s = c.getSharedPreferences("watch", Context.MODE_PRIVATE); p = s
        crownTicks = s.getBoolean("crownTicks", true)
        W.accent = Color(s.getLong("accent", ACCENTS[0]))
        W.glowOn = s.getBoolean("glow", false)
        W.font = s.getInt("font", 0)
    }
    fun setAccent(v: Long) { W.accent = Color(v); p?.edit()?.putLong("accent", v)?.apply() }
    fun setGlow(v: Boolean) { W.glowOn = v; p?.edit()?.putBoolean("glow", v)?.apply() }
    fun setFont(v: Int) { W.font = v; p?.edit()?.putInt("font", v)?.apply() }
    fun changeCrownTicks(v: Boolean) { crownTicks = v; p?.edit()?.putBoolean("crownTicks", v)?.apply() }
    fun string(key: String, def: String = ""): String = p?.getString(key, def) ?: def
    fun putString(key: String, v: String) { p?.edit()?.putString(key, v)?.apply() }
    fun int(key: String, def: Int = 0): Int = p?.getInt(key, def) ?: def
    fun putInt(key: String, v: Int) { p?.edit()?.putInt(key, v)?.apply() }
}
