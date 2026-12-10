package com.supernova.launcher.data

import android.content.Context

/** Apps hidden from search as well as from the drawer (the Hide row held down): search never shows them, whatever the "hidden apps in search" setting says. */
object SearchHide {
    private fun prefs(c: Context) = c.getSharedPreferences("sn_search_hide", Context.MODE_PRIVATE)
    fun keys(c: Context): Set<String> = prefs(c).getStringSet("keys", emptySet()).orEmpty()
    fun set(c: Context, key: String, on: Boolean) {
        val now = keys(c).toMutableSet()
        if (on) now += key else now -= key
        prefs(c).edit().putStringSet("keys", now).apply()
    }
}
