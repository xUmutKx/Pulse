package com.umutk.pulse.extras.maps

import android.content.Context

/** Home and work: one place each, kept on the phone, routed to with one tap. */
object MapHomeWork {
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)

    fun get(c: Context, id: String): Place? {
        val v = sp(c).getString("hw_$id", null) ?: return null
        val f = v.split('\u0001')
        if (f.size < 4) return null
        val lat = f[2].toDoubleOrNull() ?: return null
        val lon = f[3].toDoubleOrNull() ?: return null
        return Place(f[0], f[1], lat, lon)
    }

    fun isIt(c: Context, id: String, p: Place) = get(c, id)?.let { MapNav.meters(it.lat, it.lon, p.lat, p.lon) < 25 } == true

    /** sets the place, or takes it off when it is already the one; true when it is set afterwards */
    fun toggle(c: Context, id: String, p: Place): Boolean {
        if (isIt(c, id, p)) { sp(c).edit().remove("hw_$id").apply(); MapsWidgetProvider.update(c); return false }
        sp(c).edit().putString("hw_$id", listOf(p.name, p.detail, p.lat.toString(), p.lon.toString()).joinToString("\u0001")).apply()
        MapsWidgetProvider.update(c)
        return true
    }
}
