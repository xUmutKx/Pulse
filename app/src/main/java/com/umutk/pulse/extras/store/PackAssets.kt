package com.umutk.pulse.extras.store

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.mutableIntStateOf
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pictures and pages that used to be in the APK and come on their first use now, so that the app is lighter: [STREET] the street game's surfaces and scanned things, [LINUX] the icons of
 * the Linux desktops, [GAMES] the page of the built-in games (made by scripts/srcpack.py). They are read by their old names; where one is missing its pack is fetched by itself.
 */
object PackAssets {
    const val STREET = "streetart"
    const val LINUX = "linuxart"
    const val GAMES = "megagames"
    /** The scenes and short films of the console shelf in Game Hub. */
    const val CONSOLE = "consoleart"
    /** Goes up when a pack has come in: whoever drew without it draws again. */
    val came = mutableIntStateOf(0)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val asked = ConcurrentHashMap<String, Long>()

    fun file(c: Context, pack: String, rel: String): File? = if (".." in rel) null else File(StoreInstaller.dataDir(c, pack), rel).takeIf { it.isFile }

    /** The pack on the phone is there and not older than this build needs. */
    fun ready(c: Context, pack: String): Boolean {
        if (!PackAuto.installed(c, pack)) return false
        val m = HdWalls.fallback(pack) ?: return true
        val v = StoreInstaller.installedVersion(c, m) ?: return true
        return compareVersions(m.surum, v) <= 0
    }

    /** Fetches the pack unless it is in or on its way; asked again a minute after a failed try at the earliest. */
    fun fetch(c: Context, pack: String) {
        val app = c.applicationContext
        val now = SystemClock.elapsedRealtime()
        if ((asked[pack] ?: Long.MIN_VALUE / 2) > now - 60_000) return
        asked[pack] = now
        scope.launch {
            if (ready(app, pack)) return@launch
            val m = HdWalls.fallback(pack) ?: return@launch
            runCatching { if (StoreInstaller.state(app, m) != ModuleState.DOWNLOADING) StoreInstaller.download(app, m) }
            // a dropped connection is not the end of it: tried again, further apart each time
            for (n in 1..6) {
                for (i in 0 until 600) { delay(500); if (ready(app, pack)) { came.intValue++; return@launch }; if (StoreInstaller.errors.value[pack] != null) break }
                delay(30_000L * n); asked[pack] = SystemClock.elapsedRealtime()
                runCatching { if (StoreInstaller.state(app, m) != ModuleState.DOWNLOADING) StoreInstaller.download(app, m) }
            }
        }
    }

    /** [rel] out of [pack]; throws when it is not on the phone yet (and has the pack fetched). */
    fun open(c: Context, pack: String, rel: String): InputStream {
        came.intValue
        file(c, pack, rel)?.let { f -> if (!ready(c, pack)) fetch(c, pack); return f.inputStream() }
        fetch(c, pack)
        // the icons a Linux desktop cannot do without are in the app too (assets/linuxcore): without them the desktop fell back to the Fluent ones until the pack came
        if (pack == LINUX && rel.endsWith(".png")) runCatching { c.assets.open("linuxcore/" + rel.removeSuffix(".png") + ".webp") }.getOrNull()?.let { return it }
        throw FileNotFoundException("$pack/$rel")
    }
}
