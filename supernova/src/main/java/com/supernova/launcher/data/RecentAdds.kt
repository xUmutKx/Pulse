package com.supernova.launcher.data

import android.content.Context

// Pulse: when an app shortcut, a home shortcut or a drawer shortcut was added, so the pickers
// (swipe actions, gestures, card actions) can put what is new at the top for an hour.
// Apps carry their own install time; this keeps the rest. A key the store has never seen
// counts as added now, except on the first look, which takes everything there as old.
object RecentAdds {
    const val WINDOW_MS = 60 * 60 * 1000L
    private const val FILE = "pulse_recent_adds"
    private const val SEEDED = "#seeded"

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun shortcutKey(serial: Long, pkg: String, id: String) = "sc:$serial/$pkg/$id"
    fun itemKey(id: String) = "item:$id"

    fun mark(c: Context, key: String) {
        runCatching { prefs(c).edit().putLong(key, System.currentTimeMillis()).apply() }
    }

    // When each key was added (0: before this store existed).
    fun addedAt(c: Context, keys: Collection<String>): Map<String, Long> = runCatching {
        val p = prefs(c)
        val seeded = p.getBoolean(SEEDED, false)
        val now = System.currentTimeMillis()
        val edit = p.edit()
        val out = keys.associateWith { k ->
            if (p.contains(k)) p.getLong(k, 0L) else (if (seeded) now else 0L).also { edit.putLong(k, it) }
        }
        if (!seeded) edit.putBoolean(SEEDED, true)
        edit.apply()
        out
    }.getOrDefault(emptyMap())

    fun isRecent(at: Long): Boolean = at > 0 && System.currentTimeMillis() - at in 0..WINDOW_MS
}
