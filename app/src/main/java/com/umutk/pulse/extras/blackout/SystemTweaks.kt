package com.umutk.pulse.extras.blackout

import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.view.SurfaceView
import android.view.Window
import android.view.WindowManager

/**
 * Root tweaks run by the same LSPosed module as the colours. Each one is off until its switch in BlackOut > Module is on.
 * - "android" (System framework in the LSPosed scope): signature/downgrade checks (CorePatch-like), backup of every app.
 * - the tethering module: no carrier hotspot check.
 * - every app: screenshots allowed (no FLAG_SECURE).
 * - WhatsApp: always dark, and its dark greys pure black.
 * Hooks that are missing on a given Android version are skipped; nothing is sent anywhere.
 */
object SystemTweaks {
    const val SIG = "tw_sig"; const val DOWN = "tw_down"; const val BACKUP = "tw_backup"
    const val SECURE = "tw_secure"; const val TETHER = "tw_tether"; const val WA_DARK = "tw_wa_dark"; const val WA_BLACK = "tw_wa_black"

    val waPkgs = setOf("com.whatsapp", "com.whatsapp.w4b")

    /**
     * WhatsApp's own dark palette (backgrounds, bars, input, sheets) → black, as built-in colour rules, plus what WaDeepDark (MIT, Dhangofa) does on top:
     * the bars, the incoming bubbles and the sheets a near-black grey (#151515) so they still stand apart from the black page, and the dark teal of the
     * outgoing bubbles (old and new palette) a much darker teal. The drawing hooks of the rules (Paint/Canvas) reach the bubbles too; the alpha of each colour is kept.
     */
    fun waRules(): List<Recolor.Rule> = listOf(0xFF0B141A, 0xFF111B21, 0xFF121B22, 0xFF1F2C34, 0xFF202C33, 0xFF182229, 0xFF2A3942, 0xFF1D282F)
        .map { Recolor.Rule(it.toInt(), if (it == 0xFF2A3942 || it == 0xFF202C33 || it == 0xFF1F2C34) 0xFF151515.toInt() else 0xFF000000.toInt(), 3) } +
        listOf(0xFF005C4B to 0xFF0A2E27, 0xFF144D37 to 0xFF0B2A1F, 0xFF134D37 to 0xFF0B2A1F, 0xFF103629 to 0xFF0A2219, 0xFF233138 to 0xFF151515, 0xFF0C1317 to 0xFF000000)
            .map { (a, b) -> Recolor.Rule(a.toInt(), b.toInt(), 3) }

    private fun cls(loader: ClassLoader?, name: String): Class<*>? = try { Class.forName(name, false, loader) } catch (_: Throwable) { null }
    private fun safe(f: () -> Unit) { try { f() } catch (t: Throwable) { Hooks.log("Pulse tweaks: $t") } }

    private fun answer(v: Any?) = object : Hook() { override fun beforeHookedMethod(param: HookParam) { param.result = v } }
    private val nothing = object : Hook() { override fun beforeHookedMethod(param: HookParam) { param.result = null } }

    private fun all(loader: ClassLoader?, cn: String, method: String, h: Hook) = safe { cls(loader, cn)?.let { Hooks.all(it, method, h) } }

    fun run(pkg: String, loader: ClassLoader?, sp: SharedPreferences) {
        fun on(k: String) = try { sp.getBoolean(k, false) } catch (_: Throwable) { false }
        if (pkg == "android") {
            if (on(SIG)) {
                // the update / reinstall checks: a package signed with another key is accepted
                all(loader, "com.android.server.pm.PackageManagerServiceUtils", "verifySignatures", answer(false))
                all(loader, "com.android.server.pm.PackageManagerServiceUtils", "compareSignatures", answer(0))
                all(loader, "com.android.server.pm.PackageManagerService", "compareSignatures", answer(0))
                all(loader, "com.android.server.pm.InstallPackageHelper", "doesSignatureMatchForPermissions", answer(true))
                all(loader, "android.content.pm.SigningDetails", "checkCapability", answer(true))
                all(loader, "android.content.pm.PackageParser\$SigningDetails", "checkCapability", answer(true))
                all(loader, "android.util.apk.ApkSignatureVerifier", "getMinimumSignatureSchemeVersionForTargetSdk", answer(0))
                all(loader, "com.android.server.pm.ScanPackageUtils", "assertMinSignatureSchemeIsValid", nothing)
                all(loader, "com.android.server.pm.PackageManagerService", "assertMinSignatureSchemeIsValid", nothing)
            }
            if (on(DOWN)) {
                all(loader, "com.android.server.pm.PackageManagerServiceUtils", "checkDowngrade", nothing)
                all(loader, "com.android.server.pm.PackageManagerService", "checkDowngrade", nothing)
            }
            if (on(BACKUP)) {
                all(loader, "com.android.server.backup.utils.BackupEligibilityRules", "appIsEligibleForBackup", answer(true))
                all(loader, "com.android.server.backup.utils.AppBackupUtils", "appIsEligibleForBackup", answer(true))
                all(loader, "com.android.server.backup.utils.BackupEligibilityRules", "isAppBackupAllowed", answer(true))
            }
            if (on(SECURE)) secureOff(loader)
            return
        }
        if (on(TETHER) && pkg.contains("tethering")) {
            all(loader, "com.android.networkstack.tethering.EntitlementManager", "isTetherProvisioningRequired", answer(false))
            all(loader, "com.android.networkstack.tethering.TetheringConfiguration", "checkDunRequired", answer(false))
            all(loader, "com.android.networkstack.tethering.TetheringConfiguration", "isDunRequired", answer(false))
        }
        if (on(SECURE)) {
            val clear = object : Hook() {
                override fun beforeHookedMethod(param: HookParam) {
                    val a = param.args
                    if (a.isNotEmpty() && a[0] is Int) a[0] = (a[0] as Int) and WindowManager.LayoutParams.FLAG_SECURE.inv()
                }
            }
            safe { Hooks.all(Window::class.java, "setFlags", clear) }
            safe { Hooks.all(Window::class.java, "addFlags", clear) }
            safe { Hooks.all(SurfaceView::class.java, "setSecure", object : Hook() { override fun beforeHookedMethod(param: HookParam) { if (param.args.isNotEmpty()) param.args[0] = false } }) }
        }
        if (pkg in waPkgs && on(WA_DARK)) {
            // WhatsApp follows the configuration's night bit: answer "night" everywhere in its process
            safe {
                Hooks.one(Resources::class.java, "getConfiguration", object : Hook() {
                    override fun afterHookedMethod(param: HookParam) {
                        val c = param.result as? Configuration ?: return
                        if (c.uiMode and Configuration.UI_MODE_NIGHT_MASK != Configuration.UI_MODE_NIGHT_YES)
                            c.uiMode = (c.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
                    }
                })
            }
        }
    }

    /** System side of the screenshot switch: the window manager no longer treats secure windows as secure. */
    private fun secureOff(loader: ClassLoader?) {
        all(loader, "com.android.server.wm.WindowState", "isSecureLocked", answer(false))
        all(loader, "com.android.server.wm.WindowManagerService", "isSecureLocked", answer(false))
    }
}
