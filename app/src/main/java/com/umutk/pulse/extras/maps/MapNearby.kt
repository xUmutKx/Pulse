package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Kinds of places near the map's middle (food, coffee, fuel, a cash machine...), from OpenStreetMap, nearest first: the row of chips under the search. */
object MapNearby {
    class Kind(val id: String, val en: String, val tr: String, val filter: String)
    val kinds = listOf(
        Kind("food", "Food", "Yemek", "[amenity~\"^(restaurant|fast_food|food_court)$\"]"),
        Kind("cafe", "Coffee", "Kafe", "[amenity=cafe]"),
        Kind("fuel", "Fuel", "Akaryakıt", "[amenity=fuel]"),
        Kind("market", "Groceries", "Market", "[shop~\"^(supermarket|convenience|greengrocer)$\"]"),
        Kind("atm", "Cash", "ATM", "[amenity~\"^(atm|bank)$\"]"),
        Kind("parking", "Parking", "Otopark", "[amenity=parking][access!=private]"),
        Kind("charge", "Charging", "Şarj", "[amenity=charging_station]"),
        Kind("hospital", "Hospital", "Hastane", "[amenity~\"^(hospital|clinic)$\"]"),
        Kind("hotel", "Hotels", "Otel", "[tourism~\"^(hotel|motel|hostel|guest_house)$\"]"),
    )

    private fun m(aLat: Double, aLon: Double, bLat: Double, bLon: Double) = Pharmacy.meters(aLat, aLon, bLat, bLon)

    suspend fun find(k: Kind, lat: Double, lon: Double): List<Place> = withContext(Dispatchers.IO) {
        for (r in listOf(1500, 5000)) {
            val q = "[out:json][timeout:25];nwr${k.filter}(around:$r,$lat,$lon);out center tags 80;"
            val a = runCatching { JSONObject(Overpass.query(q, 30000)).optJSONArray("elements") }.getOrNull() ?: continue
            val out = (0 until a.length()).mapNotNull { i ->
                val e = a.getJSONObject(i); val t = e.optJSONObject("tags") ?: JSONObject()
                val la = if (e.has("lat")) e.optDouble("lat") else e.optJSONObject("center")?.optDouble("lat") ?: return@mapNotNull null
                val lo = if (e.has("lon")) e.optDouble("lon") else e.optJSONObject("center")?.optDouble("lon") ?: return@mapNotNull null
                val name = t.optString("name:tr").ifBlank { t.optString("name") }.ifBlank { t.optString("brand") }.ifBlank { t.optString("operator") }
                    .ifBlank { tr(k.en, k.tr) }
                val d = m(lat, lon, la, lo)
                val extra = listOf(t.optString("cuisine").replace(';', ',').replace('_', ' '), t.optString("opening_hours").takeIf { it == "24/7" }?.let { tr("open 24 h", "24 saat açık") }.orEmpty(),
                    t.optString("addr:street")).filter { it.isNotBlank() }.joinToString(" · ")
                Place(name, MapNav.distText(d) + if (extra.isNotBlank()) " · $extra" else "", la, lo) to d
            }.sortedBy { it.second }.map { it.first }.distinctBy { it.name + "%.4f".format(it.lat) }.take(40)
            if (out.isNotEmpty()) return@withContext out
        }
        emptyList()
    }
}
