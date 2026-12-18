package com.umutk.pulse.extras.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.umutk.pulse.tr

/**
 * What Supernova (the :supernova module, the Material / AMOLED home) asks of Pulse. Supernova cannot see Pulse's classes at compile
 * time (Pulse builds without the module too), so it finds this object by name (com.supernova.launcher.PulseBridge) and calls these
 * methods by reflection: keep their names and parameter types as they are.
 */
@Suppress("unused")
object SupernovaBridge {

    /** Whether the home is still Supernova's (the look is Material or AMOLED). False: Supernova steps aside for Pulse's own look. */
    fun stillHome(c: Context): Boolean = runCatching { LauncherPrefs.load(c); SupernovaHome.on(LauncherPrefs.look) }.getOrDefault(true)

    /** Pulse's app lock has a PIN, password or pattern set. */
    fun lockReady(c: Context): Boolean = runCatching { com.umutk.pulse.features.AppLock.load(c); com.umutk.pulse.features.AppLock.hasSecret }.getOrDefault(false)

    fun isLocked(c: Context, pkg: String): Boolean = runCatching { com.umutk.pulse.features.AppLock.load(c); pkg in com.umutk.pulse.features.AppLock.locked }.getOrDefault(false)

    /** A locked app asks for Pulse's lock before it starts (true: the lock took the launch over; false: start it as usual). */
    fun gateLaunch(c: Context, pkg: String, target: Intent): Boolean = runCatching { com.umutk.pulse.applock.AppLockGate.start(c, pkg, target) }.getOrDefault(false)

    fun setLocked(c: Context, pkg: String, on: Boolean) { runCatching { com.umutk.pulse.features.AppLock.load(c); com.umutk.pulse.features.AppLock.setLocked(c, pkg, on) } }

    /**
     * Pulse's own lock screen (the App lock look, fingerprint first when it is on) over the launcher; [onOk] runs once it is unlocked.
     * False when no secret is set: the caller goes on without asking.
     */
    fun unlock(a: Activity, key: String, onOk: Runnable): Boolean {
        val lock = com.umutk.pulse.features.AppLock
        lock.load(a)
        if (!lock.hasSecret) return false
        val d = android.app.Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        var done = false
        val ok = { if (!done) { done = true; runCatching { d.dismiss() }; onOk.run() } }
        val tryUnlock = { s: String -> lock.checkSecret(s).also { if (it) a.runOnUiThread { ok() } } }
        val fa = a as? androidx.fragment.app.FragmentActivity
        val bioOk = fa != null && lock.useBio && runCatching {
            androidx.biometric.BiometricManager.from(a).canAuthenticate(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
        val bio: (() -> Unit)? = if (bioOk && fa != null) ({
            runCatching {
                androidx.biometric.BiometricPrompt(fa, androidx.core.content.ContextCompat.getMainExecutor(a), object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) { ok() }
                }).authenticate(androidx.biometric.BiometricPrompt.PromptInfo.Builder().setTitle(tr("Unlock", "Kilidi aç"))
                    .setNegativeButtonText(tr("Use PIN", "PIN kullan")).setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK).build())
            }
            Unit
        }) else null
        val cancel = { runCatching { d.dismiss() }; Unit }
        val pkg = key.ifBlank { a.packageName }
        val v = runCatching { com.umutk.pulse.applock.lockScreen(a, pkg, tryUnlock, bio, cancel) }
            .getOrElse { com.umutk.pulse.applock.lockScreen(a, pkg, tryUnlock, bio, cancel, look = "material") }
        d.setContentView(v)
        d.window?.let { w -> w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0xFF000000.toInt())); w.setWindowAnimations(0) }
        d.show()
        bio?.invoke()
        return true
    }

    /** The games Game Hub shows, which the drawer leaves out, also when one was shown again on the phone (they are in Game Hub, which Pulse opens). */
    fun games(c: Context): Set<String> = runCatching {
        if (!c.getSharedPreferences("gamehub", Context.MODE_PRIVATE).getBoolean("drawerHide", true)) return emptySet()
        com.umutk.pulse.extras.gamehub.gameHubPackages(c)
    }.getOrDefault(emptySet())

    private fun gameHubEntry(c: Context): android.content.ComponentName? = runCatching {
        c.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(c.packageName), 0)
            .firstOrNull { it.activityInfo.name.endsWith("GameHubLauncher") }?.let { android.content.ComponentName(it.activityInfo.packageName, it.activityInfo.name) }
    }.getOrNull()

    /** Opens Game Hub. False when it is not on this phone's Pulse. */
    fun openGameHub(c: Context): Boolean = runCatching {
        val cn = gameHubEntry(c) ?: return false
        c.startActivity(Intent(Intent.ACTION_MAIN).setComponent(cn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    }.getOrDefault(false)

    /** Pulse's own store, on the search for [query]. */
    fun openStore(c: Context, query: String): Boolean = runCatching {
        c.startActivity(Intent().setClassName(c.packageName, "com.umutk.pulse.ExtraToolActivity").putExtra("route", "store").putExtra("store_query", query)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    }.getOrDefault(false)

    /** Pulse's launcher settings (the look choice: Supernova or a Windows look). */
    /** The look choice (Supernova or a Windows look) over the launcher's settings. */
    fun openLauncherLooks(c: Context): Boolean = runCatching {
        c.startActivity(Intent(c, LauncherSettingsActivity::class.java).putExtra("looks", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    }.getOrDefault(false)

    /** Supernova's Wallpapers menu: Pulse's default picture (the dark mountain) goes back on the phone. */
    fun useDefaultWallpaper(c: Context): Boolean = runCatching { LauncherPrefs.load(c); PhoneWall.useDefault(c, LauncherPrefs.look); true }.getOrDefault(false)

    fun openLauncherSettings(c: Context): Boolean = runCatching {
        c.startActivity(Intent(c, LauncherSettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    }.getOrDefault(false)
}
