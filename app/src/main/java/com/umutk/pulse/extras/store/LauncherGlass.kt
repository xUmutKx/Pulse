package com.umutk.pulse.extras.store

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The home-screen icons of the extra apps and of Pulse itself, as REAL launcher icons. Each extra app has its line icon (its plain launcher alias)
 * and one Material glass twin for each of eight colours ("Glass" + the colour + the alias name: the tool is found by the END of the name, so it is
 * the same one). While an app has an icon at all, exactly one of them is switched on. Pulse's own icon is the same with IconDefault and
 * IconGlass<Colour>. The look of each app is its own choice (the icon chooser's Apply); until it is made, a tablet (smallest width 600 dp) gets blue
 * glass and a phone the line icons. Components change one by one with DONT_KILL_APP, off the main thread, and only when their state differs.
 */
object LauncherGlass {
    /** Pulse's own icon: the key of its look. */
    const val MAIN = "pulse"
    const val LINE = "line"
    /** The alias texts and shares reach Messages by (other apps show its icon); it follows the look of the Messages icon. */
    private const val COMPOSE = "MsgComposeLauncher"

    /** A glass colour: its id (the stored look), the end of the alias names ("" for the first) and its colour. */
    class Tone(val id: String, val suffix: String, val argb: Int)

    val TONES = listOf(
        Tone("blue", "", 0xFF3F7BFF.toInt()),
        // two lighter blues whose glass ground lets the wallpaper through (the C and D of the chooser)
        Tone("navy", "Navy", 0xFF1E365C.toInt()), Tone("sky", "Sky", 0xFF284674.toInt()),
        Tone("purple", "Purple", 0xFFB388FF.toInt()), Tone("pink", "Pink", 0xFFFF80AB.toInt()),
        Tone("cyan", "Cyan", 0xFF9DBBED.toInt()), Tone("green", "Green", 0xFFB9F6CA.toInt()), Tone("amber", "Amber", 0xFFFFD180.toInt()),
    )

    /** The extra apps' launcher aliases that have glass twins. */
    val ALIASES = listOf(
        "FilesLauncher", "CalendarLauncher", "ContactsLauncher", "ArtCraftLauncher", "PhotosLauncher", "IslandLauncher", "MusicLauncher", "VideoLauncher",
        "WhiteNoiseLauncher", "VoiceLauncher", "NotesLauncher", "PaintLauncher", "BrowserLauncher", "OfficeLauncher", "CalculatorLauncher", "ClockLauncher",
        "EbookLauncher", "TempMailLauncher", "KeyboardLauncher", "AiLauncher", "WeatherLauncher", "MessagesLauncher", "ScreenRecLauncher",
        "CodeLauncher", "HealthLauncher", "NotifHistLauncher", "ExtraStoreLauncher", "LocalSendLauncher", "PaletteLauncher", "GameHubLauncher", "BlackOutLauncher", "PanelsLauncher", "WidgetsLauncher", "ToolkitLauncher",
        "YtxLauncher", "CtsLauncher", "TerminalLauncher", "CameraLauncher", "MapsLauncher", "PunkLauncher",
        "UcuzBulLauncher", "RotaBulLauncher", "RoutineLauncher", "TtLiteLauncher", "TcMiniLauncher",
    ).filter { (it != "ArtCraftLauncher" && it != "PunkLauncher") || (com.umutk.pulse.BuildConfig.APK_INSTALL && !com.umutk.pulse.BuildConfig.SAFE && (it != "PunkLauncher" || android.os.Build.VERSION.SDK_INT >= 26)) } // the Play build has no ArtCraft (its icons are not in its manifest)

    /** Pulse's other icons (the Windows looks): they are off while a default or glass icon is applied. */
    private val MAIN_OTHERS = listOf("IconWin95", "IconXp", "IconWin7", "IconWin10", "IconWin11")

    private fun sp(c: Context) = c.getSharedPreferences("launcher_glass", Context.MODE_PRIVATE)

    private fun glassOf(alias: String, t: Tone) = if (alias == MAIN) "IconGlass${t.suffix}" else "Glass${t.suffix}$alias"
    private fun lineOf(alias: String) = if (alias == MAIN) "IconDefault" else alias

    /** Every component an app's icon can be: the line one and the six glass ones. */
    private fun variants(alias: String): List<String> = listOf(lineOf(alias)) + TONES.map { glassOf(alias, it) }

    private fun nameFor(alias: String, look: String): String = TONES.firstOrNull { it.id == look }?.let { glassOf(alias, it) } ?: lineOf(alias)

    fun supported(alias: String) = alias == MAIN || alias in ALIASES

    /** The look of an app's home-screen icon: the person's choice ([LINE] or a colour id), else blue glass on a tablet and the line icon on a phone. */
    fun lookOf(c: Context, alias: String): String =
        // an app on its own (its own APK) starts with its black AMOLED line icon on every phone and tablet; glass is the person's choice
        sp(c).getString("look_$alias", null)?.takeIf { it == LINE || TONES.any { t -> t.id == it } } ?: LINE // never switched on its own: a switch greyed out the icons already on the home screen (issue #61)

    private fun cn(c: Context, a: String) = ComponentName(c, "com.umutk.pulse.$a")

    /** On when switched on, or never touched and on in the manifest (only Pulse's default icon is; every other alias starts off). */
    private fun enabled(c: Context, a: String): Boolean = runCatching {
        val st = c.packageManager.getComponentEnabledSetting(cn(c, a))
        // never touched: what the manifest says (a standalone app's own line icon is on there; counting it as off left it beside the glass one: two icons)
        st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || (st == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && (a == COMPOSE || onInManifest(c, a)))
    }.getOrDefault(false)

    private fun onInManifest(c: Context, a: String): Boolean = runCatching {
        @Suppress("DEPRECATION")
        val flags = if (android.os.Build.VERSION.SDK_INT >= 24) PackageManager.MATCH_DISABLED_COMPONENTS else PackageManager.GET_DISABLED_COMPONENTS
        c.packageManager.getActivityInfo(cn(c, a), flags).enabled
    }.getOrDefault(a == "IconDefault")

    /** An app left with two icons on the home screen (its line one beside the chosen glass one) goes back to the chosen one. */
    fun fixTwins(c: Context) {
        (ALIASES + MAIN).forEach { al -> if (variants(al).count { enabled(c, it) } > 1) only(c, al, nameFor(al, lookOf(c, al))) }
    }

    private fun set(c: Context, a: String, on: Boolean, swap: Boolean = false) {
        // a standalone app: Pulse's icons stay off, and its own icon is never switched off, except for its own glass twin that is already on in its place ([swap])
        if (com.umutk.pulse.Standalone.on && (a.startsWith("Icon") || (!on && a == com.umutk.pulse.Standalone.ALIAS && !swap))) return
        if (enabled(c, a) == on) return
        runCatching {
            c.packageManager.setComponentEnabledSetting(
                cn(c, a), if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }

    /** Switches [want] on first and the others of the app off after it, so the app always has an icon. */
    private fun only(c: Context, alias: String, want: String) {
        set(c, want, true)
        val wantOn = enabled(c, want)
        variants(alias).filter { it != want }.forEach { set(c, it, false, swap = wantOn) }
    }

    /** Whether the app has an icon on the home screen: its line icon or one of its glass ones. */
    fun shown(c: Context, alias: String): Boolean = if (alias in ALIASES) variants(alias).any { enabled(c, it) } else enabled(c, alias)

    /** Puts the app's icon on the home screen or takes it off; on, it is in the app's own look. */
    fun setShown(c: Context, alias: String, show: Boolean) {
        if (alias !in ALIASES) { set(c, alias, show); return }
        if (show) only(c, alias, nameFor(alias, lookOf(c, alias))) else variants(alias).forEach { set(c, it, false) }
    }

    /** Whether Pulse's own icon is a glass one. */
    fun mainGlassShown(c: Context): Boolean = TONES.any { enabled(c, glassOf(MAIN, it)) }

    /** Pulse's own default icon follows its look; another look of it (Windows and so on) that is on is left alone. */
    fun applyMain(c: Context) {
        if (variants(MAIN).none { enabled(c, it) }) return
        only(c, MAIN, nameFor(MAIN, lookOf(c, MAIN)))
    }

    /** The Messages entry other apps show (the Message button of a contact, the share list) takes the look of the Messages icon. */
    private fun syncCompose(c: Context) = only(c, COMPOSE, nameFor(COMPOSE, lookOf(c, "MessagesLauncher")))

    /** Every icon on the home screen takes its look. */
    fun applyAll(c: Context) {
        ALIASES.forEach { if (shown(c, it)) setShown(c, it, true) }
        applyMain(c)
        syncCompose(c)
    }

    /** The icon chooser's Apply: the app's icon is on the home screen in [look] ([LINE] or a colour id), for real (not a shortcut). */
    fun apply(c: Context, alias: String, look: String) {
        if (!supported(alias)) return
        sp(c).edit().putString("look_$alias", look).apply()
        Thread {
            only(c, alias, nameFor(alias, look))
            if (alias == MAIN) MAIN_OTHERS.forEach { set(c, it, false) }
            if (alias == "MessagesLauncher") syncCompose(c)
        }.start()
    }

    /** The real launcher picture of one of an app's home-screen icons (its line icon or a glass colour), as the manifest gives it (switched on or not). */
    fun variantIcon(c: Context, alias: String, look: String): android.graphics.drawable.Drawable? = runCatching {
        @Suppress("DEPRECATION")
        val flags = if (android.os.Build.VERSION.SDK_INT >= 24) PackageManager.MATCH_DISABLED_COMPONENTS else PackageManager.GET_DISABLED_COMPONENTS
        cn(c, nameFor(alias, look)).let { n -> com.umutk.pulse.extras.gamehub.GameHubIcon.of(c, n.packageName, n.className) ?: c.packageManager.getActivityInfo(n, flags).loadIcon(c.packageManager) }
    }.getOrNull()

    /** Every app at once: Pulse's own icon and every extra app's home-screen icon take [look]; apps with no icon on the home screen keep none (they get the look when shown). */
    fun applyEveryone(c: Context, look: String) {
        val e = sp(c).edit()
        (ALIASES + MAIN).forEach { e.putString("look_$it", look) }
        e.apply()
        Thread {
            ALIASES.forEach { if (shown(c, it)) only(c, it, nameFor(it, look)) }
            if (variants(MAIN).any { enabled(c, it) }) only(c, MAIN, nameFor(MAIN, look))
            syncCompose(c)
        }.start()
    }

    /** The look all of them share, or null when they differ. */
    fun commonLook(c: Context): String? = (ALIASES + MAIN).map { lookOf(c, it) }.distinct().singleOrNull()

    /** At the start of the app, once: a tablet's icons become blue glass (a phone keeps its line icons). */
    fun startOnce(c: Context) {
        if (sp(c).getBoolean("applied", false)) return
        sp(c).edit().putBoolean("applied", true).apply()
        Thread { applyAll(c) }.start()
    }

    /** After a pick of Pulse's own icon in the list of looks: the default one follows its look, any other look leaves the glass ones off. */
    fun afterMainPick(c: Context, picked: String) {
        if (picked == "IconDefault") applyMain(c) else TONES.forEach { set(c, glassOf(MAIN, it), false) }
    }
}
