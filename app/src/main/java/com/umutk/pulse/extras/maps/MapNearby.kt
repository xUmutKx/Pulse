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

    // the words a search uses for each kind (folded: no Turkish letters, lower case)
    private val words = mapOf(
        "food" to listOf("yemek", "restoran", "restaurant", "lokanta", "food", "yemek yeri", "kebapci", "doner", "burger", "pizza"),
        "cafe" to listOf("kafe", "cafe", "kahve", "kahveci", "coffee", "kahvalti"),
        "fuel" to listOf("benzin", "benzinlik", "akaryakit", "fuel", "petrol", "benzin istasyonu", "lpg"),
        "market" to listOf("market", "bakkal", "supermarket", "manav", "grocery", "groceries"),
        "atm" to listOf("atm", "bankamatik", "banka", "bank"),
        "parking" to listOf("otopark", "park yeri", "parking"),
        "charge" to listOf("sarj", "sarj istasyonu", "charging", "charger"),
        "hospital" to listOf("hastane", "hospital", "klinik", "clinic", "acil"),
        "hotel" to listOf("otel", "hotel", "pansiyon", "motel", "hostel"),
    )
    /** A search that asks for a kind of place ("kahve", "en yakın market", "benzinlikler"): that kind; any other search: null. */
    fun kindFor(q: String): Kind? {
        var t = Pharmacy.fold(q).trim().replace(Regex("\\s+"), " ")
        t = t.replace(Regex("^(en yakin|yakindaki|yakinimdaki|yakinda|yakin|nearest|nearby|near me)\\s+"), "").replace(Regex("\\s+(nerede|near me|nearby|yakinda|yakinimda)$"), "")
        val id = words.entries.firstOrNull { (_, ws) -> ws.any { w -> t == w || (t.startsWith(w) && t.length - w.length <= 4 && Regex("^(ler|lar|ci|cu|si|leri|lari)?$").matches(t.substring(w.length))) } }?.key
        return kinds.firstOrNull { it.id == id }
    }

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
                val hours = t.optString("opening_hours")
                // open now or shut, from the place's own hours; the open ones come first
                val open = if (hours.isBlank()) null else if (hours == "24/7") true else runCatching { MapPlaceInfo.openNow(hours) }.getOrNull()
                val parking = if (k.id == "parking") listOf(
                    when (t.optString("fee")) { "yes" -> tr("paid", "ücretli"); "no" -> tr("free", "ücretsiz"); else -> "" },
                    t.optString("capacity").takeIf { it.isNotBlank() }?.let { tr("$it spaces", "$it araçlık") }.orEmpty(),
                    when (t.optString("parking")) { "multi-storey" -> tr("multi-storey", "katlı"); "underground" -> tr("underground", "kapalı"); else -> "" }) else emptyList()
                val fuel = if (k.id in setOf("fuel", "charge")) listOf(t.optString("brand").takeIf { it.isNotBlank() && it != name }.orEmpty(),
                    listOf("fuel:lpg" to "LPG", "fuel:diesel" to tr("diesel", "motorin"), "fuel:octane_95" to tr("petrol", "benzin")).filter { t.optString(it.first) == "yes" }.joinToString("/") { it.second }) else emptyList()
                val extra = (listOf(when (open) { true -> if (hours == "24/7") tr("open 24 h", "24 saat açık") else tr("open now", "şu an açık"); false -> tr("closed now", "şu an kapalı"); null -> "" },
                    t.optString("cuisine").replace(';', ',').replace('_', ' ')) + parking + fuel + t.optString("addr:street")).filter { it.isNotBlank() }.joinToString(" · ")
                Triple(Place(name, MapNav.distText(d) + if (extra.isNotBlank()) " · $extra" else "", la, lo), d, open)
            }.sortedWith(compareBy<Triple<Place, Double, Boolean?>> { if (it.third == false) 1 else 0 }.thenBy { it.second }).map { it.first }.distinctBy { it.name + "%.4f".format(it.lat) }.take(40)
            if (out.isNotEmpty()) return@withContext out
        }
        emptyList()
    }
}
