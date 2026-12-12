package com.supernova.launcher

import android.app.Application
import android.util.Log
import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.ui.AnimationScale
import com.supernova.launcher.ui.theme.ThemeEngine
import com.supernova.launcher.ui.theme.ThemeMode
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File

// Inside Pulse, Supernova has no Application of its own (Pulse's is the process's). This holder builds the services on first use and
// runs Supernova's start-up once, before its first activity draws: the stored theme and its animation switch. Pulse keeps its own crash handler.
class SupernovaApp private constructor(private val app: Application) {

    // The app's one set of services (AppGraph); every screen draws from it.
    val graph: AppGraph by lazy { AppGraph(app) }

    private fun start() {
        Diagnostics.install(app)
        com.supernova.launcher.data.StoreRecovery.install(app)
        applyStoredTheme()
        followLauncherAnimations()
    }

    // The launcher's animations follow its own switch, whatever the
    // system's animation setting (ui/AnimationScale).
    private fun followLauncherAnimations() {
        AnimationScale.install(app)
        MainScope().launch {
            graph.preferences.flow.map { !it.disableAnimations }.distinctUntilChanged()
                .collect(AnimationScale::setLauncherAnimations)
        }
    }

    // Night mode must be set before the first activity inflates anything, so
    // this one preference read is deliberately synchronous.
    private fun applyStoredTheme() {
        runLogged("apply stored theme") {
            val preferences = graph.preferences
            val prefs = runBlocking {
                preferences.applyDeviceProfileOnce(DeviceProfile.forDevice(app))
                preferences.applyPulseLookOnce()
                com.supernova.launcher.data.StoreRecovery.recover(
                    app, graph.repository, preferences, graph.catalog
                )
                preferences.snapshot()
            }
            ThemeEngine.applyMode(app, prefs)
        }
    }

    companion object {
        @Volatile private var one: SupernovaApp? = null

        /** Supernova's services for this process, started on the first call (from any of its activities or services). */
        fun get(context: android.content.Context): SupernovaApp = one ?: synchronized(this) {
            one ?: SupernovaApp(context.applicationContext as Application).also { one = it; it.start() }
        }

        // Every entry opens with this marker, so a count of lines starting
        // with it is the number of crashes on record.
        const val CRASH_ENTRY = "=== "

        // Settings > About shares it: without a crash reporter, it is the
        // only way a tester's stack traces get back to the developer.
        fun crashLog(context: android.content.Context): File =
            File(context.filesDir, "supernova_crash.log")

        fun crashCount(context: android.content.Context): Int = runCatching {
            crashLog(context).takeIf { it.exists() }
                ?.useLines { lines -> lines.count { it.startsWith(CRASH_ENTRY) } }
        }.getOrNull() ?: 0

        // "0.1 (1)": versionName and versionCode, as About shows them.
        fun versionLabel(context: android.content.Context): String? = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info)})"
        }.getOrNull()
    }
}
