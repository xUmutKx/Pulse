package com.umutk.pulse

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** More saved choices: general look, which pages show, the floating monitor and the alerts. */
object Opt {
    var startPage by mutableStateOf("processes")
    var amoledBg by mutableStateOf(true)    // Windows 11 dark: black background (on) or dark grey (off)
    var lang by mutableStateOf("auto")       // "auto" (phone language), "en" or "tr"
    var hidden by mutableStateOf(setOf<String>())
    var tempF by mutableStateOf(false)
    var keepOn by mutableStateOf(false)
    var crt by mutableStateOf(false)         // the old-monitor filter over the app
    var signIn by mutableStateOf(false)      // on: the look's sign-in screen at start; off: Pulse opens directly
    var startSound by mutableStateOf(false)   // the look's start-up sound (Windows) when the app opens; off until it is switched on
    var splashLen by mutableStateOf(1)       // the opening animation's length: 0 short, 1 normal, 2 long
    var splash by mutableStateOf(true)       // on: the opening animation at start; off: Pulse opens straight to its first page
    /** Old designs (default): Windows 95 / XP / 7 / 10 / 11 pop-ups drawn like the real systems. Off: the earlier, plainer menus. */
    var oldPopups by mutableStateOf(true)
    /** The same switch read as "the classic looks are drawn like the real systems" (95, XP, 7 windows, bars, controls). */
    val authentic: Boolean get() = oldPopups
    /** Windows 11 left menu: the first icon set (default) or the new Fluency one. */
    var oldNavIcons by mutableStateOf(true)
    var filesFull by mutableStateOf(true)    // Files page opens as a full-screen window with its own frame
    var recycle by mutableStateOf(false)     // off: deleted files are gone at once; on: they go to the Recycle Bin page first
    var fontScale by mutableFloatStateOf(1f)
    var compact by mutableStateOf(false)

    var ovOn by mutableStateOf(false)         // floating monitor over other apps
    var notifOn by mutableStateOf(false)      // live numbers in a notification
    var ovAlpha by mutableFloatStateOf(.75f)
    var ovSize by mutableFloatStateOf(11f)
    var ovItems by mutableStateOf(setOf("cpu", "ram", "temp", "net"))
    var alertTemp by mutableIntStateOf(0)     // °C, 0 = off
    var alertBat by mutableIntStateOf(0)      // % at or below, 0 = off
    var alertRam by mutableIntStateOf(0)      // % at or above, 0 = off
    /** Windows 11 windows and dialog boxes: how see-through they are, 0..70 percent, and whether the screen behind is frosted (blurred) where the phone can. */
    var glass by mutableIntStateOf(40)
    var frosted by mutableStateOf(true)
    /** The tint alpha of a Windows 11 window body from [glass]. */
    fun glassAlpha(): Float = 1f - glass.coerceIn(0, 70) / 100f

    private fun sp(c: Context) = ownPrefs(c, "pulse_settings")

    fun loadLang(c: Context) { lang = sp(c).getString("lang", "auto") ?: "auto" }

    fun load(c: Context) {
        val p = sp(c)
        startPage = p.getString("start", "processes") ?: "processes"
        lang = p.getString("lang", "auto") ?: "auto"
        amoledBg = true // Windows 11 dark is always black now (the dark grey choice is gone)
        hidden = p.getStringSet("hidden", emptySet()) ?: emptySet()
        tempF = p.getBoolean("tempF", false); keepOn = p.getBoolean("keepOn", false); signIn = p.getBoolean("signIn", false); splash = p.getBoolean("splash", true); splashLen = p.getInt("splashLen", 1).coerceIn(0, 2); startSound = p.getBoolean("startSound", false); crt = p.getBoolean("crt", false); oldPopups = p.getBoolean("oldPopups", true); recycle = p.getBoolean("recycle", false); oldNavIcons = p.getBoolean("oldNavIcons", true); filesFull = p.getBoolean("filesFull", true)
        fontScale = p.getFloat("fontScale", 1f); compact = p.getBoolean("compact", false);
        ovOn = p.getBoolean("ovOn", false); notifOn = p.getBoolean("notifOn", false)
        ovAlpha = p.getFloat("ovAlpha", .75f); ovSize = p.getFloat("ovSize", 11f)
        ovItems = p.getStringSet("ovItems", setOf("cpu", "ram", "temp", "net")) ?: emptySet()
        alertTemp = p.getInt("alertTemp", 0); alertBat = p.getInt("alertBat", 0); alertRam = p.getInt("alertRam", 0)
        glass = p.getInt("glass", 40).coerceIn(0, 70); frosted = p.getBoolean("frosted", true)
    }

    fun save(c: Context) {
        sp(c).edit().putInt("splashLen", splashLen).apply()
        sp(c).edit().putBoolean("amoledBg", amoledBg).putString("lang", lang).putString("start", startPage).putStringSet("hidden", hidden).putBoolean("tempF", tempF).putBoolean("keepOn", keepOn).putBoolean("signIn", signIn).putBoolean("splash", splash).putBoolean("startSound", startSound).putBoolean("crt", crt).putBoolean("oldPopups", oldPopups).putBoolean("recycle", recycle).putBoolean("oldNavIcons", oldNavIcons).putBoolean("filesFull", filesFull)
            .putFloat("fontScale", fontScale).putBoolean("compact", compact).putBoolean("ovOn", ovOn).putBoolean("notifOn", notifOn)
            .putFloat("ovAlpha", ovAlpha).putFloat("ovSize", ovSize).putStringSet("ovItems", ovItems)
            .putInt("alertTemp", alertTemp).putInt("alertBat", alertBat).putInt("alertRam", alertRam).putInt("glass", glass).putBoolean("frosted", frosted).apply()
    }

    /** A temperature in the chosen unit. */
    fun temp(c: Float) = if (tempF) "%.1f°F".format(c * 9f / 5f + 32f) else "%.1f°C".format(c)
}

/** A percentage as the language writes it: 91% in English, %91 in Turkish. */
fun pct(n: Number): String = tr("$n%", "%$n")

/** Turkish or English text: the Language setting decides, "auto" follows the phone. Reads Opt.lang, so screens redraw when it changes. */
fun tr(en: String, turkish: String): String =
    if (Opt.lang == "tr" || (Opt.lang == "auto" && java.util.Locale.getDefault().language == "tr")) turkish else en

/** The Turkish name of a page in the side menu (its English label is kept for anything not listed). */
fun pageName(id: String, en: String): String = when (id) {
    "processes" -> tr(en, "İşlemler"); "performance" -> tr(en, "Performans"); "history" -> tr(en, "Uygulama geçmişi")
    "startup" -> tr(en, "Başlangıç uygulamaları"); "details" -> tr(en, "Ayrıntılar"); "services" -> tr(en, "Hizmetler")
    "apps" -> tr(en, "Uygulamalar"); "widgets" -> tr(en, "Widget'lar"); "downloads" -> tr(en, "İndirilenler"); "files" -> tr(en, "Dosyalar")
    "device" -> tr(en, "Cihaz"); "health" -> tr(en, "Sağlık"); "terminal" -> tr(en, "Terminal"); "settings" -> tr(en, "Ayarlar")
    else -> en
}
