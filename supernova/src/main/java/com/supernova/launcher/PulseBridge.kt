package com.supernova.launcher

import android.app.Activity
import android.content.Context
import android.util.Log

/**
 * Pulse inside Supernova: the module cannot see Pulse's classes at compile time, so Pulse's side
 * (com.umutk.pulse.extras.launcher.SupernovaBridge) is found by name and called by reflection. Every call has a safe answer
 * when Pulse is not there (a plain Supernova build).
 */
object PulseBridge {
    private const val CLS = "com.umutk.pulse.extras.launcher.SupernovaBridge"
    private val target: Any? by lazy { runCatching { Class.forName(CLS).getField("INSTANCE").get(null) }.getOrNull() }

    val present: Boolean get() = target != null

    private fun call(name: String, types: Array<Class<*>>, vararg args: Any?): Any? {
        val t = target ?: return null
        return runCatching { t.javaClass.getMethod(name, *types).invoke(t, *args) }
            .onFailure { Log.w("Supernova", "Pulse bridge $name", it) }.getOrNull()
    }

    private val CTX = Context::class.java
    private val STR = String::class.java

    /** False once Pulse's launcher look is no longer Material / AMOLED: Supernova steps aside. */
    fun stillHome(c: Context): Boolean = call("stillHome", arrayOf(CTX), c) as? Boolean ?: true

    /** Pulse's app lock is set up (a PIN, password or pattern). */
    fun lockReady(c: Context): Boolean = call("lockReady", arrayOf(CTX), c) as? Boolean ?: false

    fun isLocked(c: Context, pkg: String): Boolean = call("isLocked", arrayOf(CTX, STR), c, pkg) as? Boolean ?: false

    fun setLocked(c: Context, pkg: String, on: Boolean) {
        call("setLocked", arrayOf(CTX, STR, java.lang.Boolean.TYPE), c, pkg, on)
    }

    /** A locked app asks for Pulse's lock before it starts. True: Pulse took the launch over; false (not locked, or no Pulse): start it as usual. */
    fun gateLaunch(c: Context, pkg: String, target: android.content.Intent): Boolean =
        call("gateLaunch", arrayOf(CTX, STR, android.content.Intent::class.java), c, pkg, target) as? Boolean ?: false

    /** Pulse's lock screen, then [onOk]. Without a lock set (or without Pulse) [onOk] runs at once. */
    fun unlock(a: Activity, key: String, onOk: () -> Unit) {
        val shown = call("unlock", arrayOf(Activity::class.java, STR, Runnable::class.java), a, key, Runnable { onOk() }) as? Boolean ?: false
        if (!shown) onOk()
    }

    /** Opens Pulse's store on a search. False without Pulse. */
    fun openStore(c: Context, query: String): Boolean = call("openStore", arrayOf(CTX, STR), c, query) as? Boolean ?: false

    fun openGameHub(c: Context): Boolean = call("openGameHub", arrayOf(CTX), c) as? Boolean ?: false

    fun openLauncherLooks(c: Context): Boolean = call("openLauncherLooks", arrayOf(CTX), c) as? Boolean ?: false

    fun openLauncherSettings(c: Context): Boolean = call("openLauncherSettings", arrayOf(CTX), c) as? Boolean ?: false

    /** Pulse's default wallpaper back on the phone. False without Pulse. */
    fun useDefaultWallpaper(c: Context): Boolean = call("useDefaultWallpaper", arrayOf(CTX), c) as? Boolean ?: false

    // The games Game Hub holds, which the drawer leaves out. Read off the main thread and kept; the set object changes only when
    // its contents do, so the drawer's memo (compared by identity) re-sorts only then.
    @Volatile var games: Set<String> = emptySet()
        private set
    @Volatile private var gamesAt = 0L

    fun refreshGames(c: Context, force: Boolean = false) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (!present || (!force && now - gamesAt < 30_000L)) return
        gamesAt = now
        val app = c.applicationContext
        Thread {
            @Suppress("UNCHECKED_CAST")
            // the games Game Hub hid stay out too, even while one is shown for a moment (opened from Game Hub, or its name read)
            val hiddenByHub = runCatching { app.getSharedPreferences("gamehub", Context.MODE_PRIVATE).getStringSet("hidden", emptySet()).orEmpty() }.getOrDefault(emptySet())
            val g = ((call("games", arrayOf(CTX), app) as? Set<String>) ?: emptySet()) + hiddenByHub
            if (g != games) games = g
        }.start()
    }
}
