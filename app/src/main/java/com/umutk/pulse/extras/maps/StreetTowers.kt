package com.umutk.pulse.extras.maps

import kotlin.math.cos
import kotlin.math.hypot

/** Where the towers of the Turkish cities stand. Many of them are on the map without a height and came out as low houses; the known ones get their own, and in their quarters a part of the big plots without a number is built high. */
internal object StreetTowers {
    /** Metres, by a piece of the name. */
    private val KNOWN = listOf("merkez bankası" to 353f, "metropol istanbul" to 301f, "skyland" to 284f, "sapphire" to 261f, "varyap meridian" to 188f, "spine tower" to 202f, "iş kulesi" to 181f, "iş kuleleri" to 181f, "tekfen tower" to 118f, "kanyon ofis" to 118f, "sabancı center" to 158f, "trump tower" to 155f, "anthill" to 210f, "mistral" to 216f, "folkart towers" to 200f, "ege perla" to 180f, "sun plaza" to 147f, "şişli plaza" to 170f, "polat tower" to 152f, "torun center" to 155f, "quasar" to 168f, "akasya kule" to 190f, "allianz tower" to 186f, "palladium tower" to 180f, "nurol tower" to 200f, "tat towers" to 143f, "süzer plaza" to 154f, "maslak 42" to 150f, "diamond of istanbul" to 270f)
    /** Middle, how far it goes, how many of a hundred big plots at its heart are towers, the lowest and the highest in floors. */
    private class Quarter(val lat: Double, val lon: Double, val r: Float, val share: Int, val low: Int, val high: Int)
    private val QUARTERS = listOf(
        Quarter(41.0800, 29.0105, 800f, 55, 20, 48), Quarter(41.1115, 29.0205, 1000f, 60, 18, 45), Quarter(41.0670, 28.9935, 650f, 40, 16, 40), Quarter(41.0590, 28.9800, 400f, 40, 18, 38), Quarter(40.9925, 29.1230, 1000f, 60, 20, 50), Quarter(40.9760, 29.0990, 650f, 40, 14, 32), Quarter(40.9935, 29.0520, 750f, 45, 16, 32),
        Quarter(41.0130, 28.6600, 1900f, 35, 14, 34), Quarter(40.9000, 29.2060, 800f, 40, 16, 34), Quarter(40.9810, 28.9035, 350f, 45, 20, 32), Quarter(41.0310, 28.8240, 1200f, 35, 14, 30), Quarter(39.9105, 32.8010, 1100f, 50, 18, 42), Quarter(38.4490, 27.1760, 900f, 50, 18, 44))

    /** How high the house at [lat], [lon] is in truth or in all likelihood; null where nothing speaks for a tower. The place alone decides, so it is the same from afar and near by. */
    fun height(name: String, lat: Double, lon: Double, b: SBuilding, sort: String): Float? {
        if (lat !in 36.0..42.2 || lon !in 26.0..45.0) return null
        if (name.isNotBlank() && b.area > 250f) { val n = name.lowercase(java.util.Locale("tr")); KNOWN.firstOrNull { it.first in n }?.let { return it.second } }
        if (b.area !in 380f..2600f || sort !in SORTS) return null
        val q = QUARTERS.firstOrNull { far(it, lat, lon) < it.r } ?: return null; val w = b.x1 - b.x0; val h = b.y1 - b.y0; if (minOf(w, h) < maxOf(w, h) * .38f || b.area < w * h * .42f) return null
        val s = StreetFronts.seed(lat, lon); val near = 1f - far(q, lat, lon) / q.r; if (StreetShapes.mix(s, 61) % 100 >= q.share * (.35f + .65f * near)) return null
        return (q.low + StreetShapes.mix(s, 67) % (((q.high - q.low) * (.45f + .55f * near)).toInt() + 1)) * 3.4f + 4f }
    private fun far(q: Quarter, lat: Double, lon: Double) = hypot((lat - q.lat) * 110540.0, (lon - q.lon) * 111320.0 * cos(q.lat * Math.PI / 180)).toFloat()
    private val SORTS = setOf("yes", "office", "commercial", "apartments", "residential", "hotel", "tower")
}
