package com.umutk.pulse.features.doctor

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.extras.blackout.Privilege

/** Turkish or English, by Pulse's Language setting. */
internal fun tx(en: String, tr: String) = com.umutk.pulse.tr(en, tr)

/** Sections of the catalog, in display order. */
internal enum class TGroup(val en: String, val tr: String, val icon: String) {
    SPEED("Slow, stuck or hot", "Yavaş, donan, ısınan", "performance"),
    BATTERY("Battery & charging", "Pil ve şarj", "battery"),
    STORAGE("Storage & files", "Depolama ve dosyalar", "storage"),
    APPS("Apps", "Uygulamalar", "apps"),
    PULSE("Pulse", "Pulse", "wrench"),
    NOTIFY("Notifications & permissions", "Bildirimler ve izinler", "bell"),
    AUDIO("Sound & microphone", "Ses ve mikrofon", "volume"),
    NETWORK("Internet, Wi-Fi & Bluetooth", "İnternet, Wi-Fi ve Bluetooth", "wifi"),
    PHONE("Phone & SIM", "Telefon ve SIM", "phone"),
    INPUT("Keyboard, home screen & touch", "Klavye, ana ekran ve dokunma", "keyboard"),
    DISPLAY("Display", "Ekran", "palette"),
    CAMERA("Camera & photos", "Kamera ve fotoğraflar", "camera"),
    LOCATION("Time & location", "Saat ve konum", "location"),
    SECURITY("Security & system", "Güvenlik ve sistem", "shield"),
}

internal enum class Lv { OK, INFO, WARN, BAD }

/** What a check found, in plain words. */
internal class Finding(val lv: Lv, val text: String)

/**
 * One button under a problem. Exactly one of [main] (opens something, on the main thread), [work] (runs off the main thread and
 * returns what happened) or [tool] (a Pulse page) is set. [confirm] is asked first; [show] hides the button when it does not apply.
 */
internal class Fix(
    val en: String, val tr: String, val icon: String,
    val main: ((Context) -> Unit)? = null,
    val work: ((Context) -> String)? = null,
    val tool: String? = null,
    val confirmEn: String = "", val confirmTr: String = "",
    val show: (Context) -> Boolean = { true },
)

/** The parts a problem shows below its buttons. */
internal enum class TExtra { NONE, APP, BACKUPS }

/** One everyday problem. [check] reads the real state; [quick] is false when it is not part of "Check everything". */
internal class Trouble(
    val id: String, val group: TGroup,
    val en: String, val tr: String,
    val keywords: String,
    val whyEn: String, val whyTr: String,
    val check: ((Context) -> Finding)? = null,
    val fixes: List<Fix> = emptyList(),
    val extra: TExtra = TExtra.NONE,
    /** A read-only command whose raw output is offered under "Technical details". */
    val details: String? = null,
    val quick: Boolean = true,
)

/** Starts [i] from anywhere; false when no screen of the phone takes it. */
internal fun start(c: Context, i: Intent): Boolean = runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

/** Opens the first of the system screens that exists, else the main Settings. */
internal fun openFirst(c: Context, vararg intents: Intent) {
    if (intents.none { start(c, it) }) start(c, Intent(Settings.ACTION_SETTINGS))
}

internal fun screen(en: String, tr: String, vararg actions: String, icon: String = "settings", show: (Context) -> Boolean = { true }) =
    Fix(en, tr, icon, main = { c -> openFirst(c, *actions.map { Intent(it) }.toTypedArray()) }, show = show)

/** A system screen of one package (app info, all files access ...). */
internal fun pkgScreen(c: Context, action: String, pkg: String = c.packageName) =
    openFirst(c, Intent(action, Uri.parse("package:$pkg")), Intent(action), Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))

internal fun tool(en: String, tr: String, id: String, icon: String, show: Boolean = BuildConfig.APP_CORE) = Fix(en, tr, icon, tool = id, show = { show })

internal fun noShell() = tx("Needs root or Shizuku. Use the settings button instead.", "Root veya Shizuku gerekir. Ayar düğmesini kullan.")

/** True when root or Shizuku is there; asked only when the person presses a button (the root manager may show its question). */
internal fun hasShell(): Boolean {
    if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
    return Privilege.mode != Privilege.Mode.None
}

/** A button that needs root or Shizuku; it is not shown in the builds that may not use them. */
internal fun shellFix(en: String, tr: String, script: String, doneEn: String, doneTr: String, confirmEn: String = "", confirmTr: String = "", icon: String = "bolt") =
    Fix(en, tr, icon, work = { _ -> if (!hasShell()) noShell() else { Privilege.run(script); tx(doneEn, doneTr) } },
        confirmEn = confirmEn, confirmTr = confirmTr, show = { BuildConfig.ROOT_ALLOWED })
