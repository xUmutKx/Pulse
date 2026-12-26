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
            repeat(600) { delay(500); if (ready(app, pack)) { came.intValue++; return@launch }; if (StoreInstaller.errors.value[pack] != null) return@launch }
        }
    }

    /** [rel] out of [pack]; throws when it is not on the phone yet (and has the pack fetched). */
    fun open(c: Context, pack: String, rel: String): InputStream {
        came.intValue
        file(c, pack, rel)?.let { f -> if (!ready(c, pack)) fetch(c, pack); return f.inputStream() }
        fetch(c, pack)
        throw FileNotFoundException("$pack/$rel")
    }
}
