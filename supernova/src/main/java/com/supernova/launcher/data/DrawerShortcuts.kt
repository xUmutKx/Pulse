package com.supernova.launcher.data

// App shortcuts the user put in the app drawer instead of on the home screen
// (the pin request's "Add to app drawer"). Each is a LaunchableApp whose class
// name is "@shortcut/<id>": the drawer lists it, a tap opens the shortcut, and
// its icon is its app's.
object DrawerShortcuts {

    const val PREFIX = "@shortcut/"
    private const val SEP = '\u001F'

    fun encode(serial: Long, packageName: String, id: String, label: String): String =
        listOf(serial.toString(), packageName, id, label).joinToString(SEP.toString())

    fun apps(stored: Set<String>): List<LaunchableApp> = stored.mapNotNull { entry ->
        val parts = entry.split(SEP)
        if (parts.size < 4) return@mapNotNull null
        LaunchableApp(
            packageName = parts[1],
            className = PREFIX + parts[2],
            label = parts.drop(3).joinToString(SEP.toString()),
            userSerial = parts[0].toLongOrNull() ?: 0L
        )
    }

    fun isShortcut(app: LaunchableApp): Boolean = app.className.startsWith(PREFIX)

    fun idOf(app: LaunchableApp): String = app.className.removePrefix(PREFIX)

    /** The stored set without [app]'s entry (the drawer's Remove takes the shortcut out, never its app). */
    fun without(stored: Set<String>, app: LaunchableApp): Set<String> = stored.filterNot { entry ->
        val parts = entry.split(SEP)
        parts.size >= 4 && parts[1] == app.packageName && parts[2] == idOf(app) && (parts[0].toLongOrNull() ?: 0L) == app.userSerial
    }.toSet()
}
