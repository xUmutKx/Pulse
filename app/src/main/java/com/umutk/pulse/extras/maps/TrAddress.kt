package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

/**
 * A Turkish address as it stands on an envelope: "X Mahallesi, Y Sokak, Z Apt. No: 35, İlçe / İl". The services find nothing for the whole of it (the building's
 * name in the middle and the door number are not in their data), so it is taken apart: the street is looked for in its quarter, then the door on that street.
 */
object TrAddress {
    /** [street] with its kind in full ("Y Sokak"), [bare] without it; [door] "35" or "35/A"; [rest]: district and city, as written. */
    class Parts(val quarter: String, val street: String, val bare: String, val door: String, val building: String, val rest: List<String>)

    private val TR = Locale("tr", "TR")
    private const val W = "[\\p{L}\\p{N}.'’\\-]"
    private val QUARTER = Regex("(?iu)((?:$W+\\s+){1,4}?)(?:mahallesi|mahalle|mah\\.?|mh\\.?)(?=[\\s,/]|$)")
    private val STREET = Regex("(?iu)((?:$W+\\s+){1,5}?)(sokağı|sokak|sok\\.?|sk\\.?|caddesi|cadde|cad\\.?|cd\\.?|bulvarı|bulvar|blv\\.?|bul\\.|yolu|çıkmazı|çıkmaz|çkm\\.?|meydanı)(?=[\\s,/]|$)")
    private val BUILDING = Regex("(?iu)((?:$W+\\s+){1,4}?)(?:apartmanı|apartman|apt\\.?|ap\\.|sitesi|site|sit\\.|konutları|rezidans|iş merkezi|iş hanı|plaza|binası)(?=[\\s,/]|$)")
    private val DOOR = Regex("(?iu)(?<!\\p{L})(?:kapı\\s*)?(?:no|numara|n)\\s*[:.]?\\s*(\\d{1,5}(?:\\s*[/\\-]\\s*[a-zçğıöşü](?![\\p{L}])|[a-zçğıöşü](?![\\p{L}]))?)")
    private val INNER = Regex("(?iu)(?:daire|d\\.|d:|kat|k\\.|k:|iç kapı(?: no)?|blok)\\s*[:.]?\\s*\\w{1,4}(?=[\\s,/]|$)")
    private val KINDS = listOf(listOf("Sokak", "Sokağı") to Regex("(?iu)^(sok|sk)"), listOf("Caddesi", "Cadde") to Regex("(?iu)^(cad|cd)"), listOf("Bulvarı", "Bulvar") to Regex("(?iu)^(bul|blv)"),
        listOf("Yolu") to Regex("(?iu)^yolu"), listOf("Çıkmazı", "Çıkmaz") to Regex("(?iu)^(çık|çkm)"), listOf("Meydanı") to Regex("(?iu)^meydan"))

    /** An address with a street, and a quarter or a door besides (a street's name alone is a search like any other); null for anything else. */
    fun parse(q: String): Parts? {
        var s = " " + q.trim().replace(Regex("[\\n;]+"), ", ").replace(Regex("\\s+"), " ") + " "
        val door = DOOR.find(s)?.also { m -> s = s.replaceRange(m.range, ", ") }?.groupValues?.get(1).orEmpty().replace(" ", "")
        while (true) { val m = INNER.find(s) ?: break; s = s.replaceRange(m.range, ", ") }
        // each part up to a comma on its own, so that a name never reaches back over it
        var quarter = ""; var street = ""; var bare = ""; var building = ""; var number = door; val rest = ArrayList<String>()
        for (part in s.split(',', '/').map { it.trim() }.filter { it.isNotEmpty() }) {
            var p = "$part "
            QUARTER.find(p)?.let { m -> if (quarter.isEmpty()) { quarter = m.groupValues[1].trim(); p = p.removeRange(m.range).trim() + " " } }
            STREET.find(p)?.let { m -> if (street.isEmpty()) { bare = m.groupValues[1].trim(); street = bare + " " + KINDS.first { it.second.containsMatchIn(m.groupValues[2]) }.first[0]; p = p.removeRange(m.range).trim() + " " } }
            BUILDING.find(p)?.let { m -> if (building.isEmpty()) { building = m.groupValues[1].trim(); p = p.removeRange(m.range).trim() + " " } }
            p = p.trim().trim('.', ':', '-').trim()
            // "Y Sokak 35": the number right behind the street
            val n = Regex("(?iu)^(\\d{1,5}(?:[/\\-]?[a-zçğıöşü])?)(?=\\s|$)").find(p)
            if (n != null && street.isNotEmpty()) { if (number.isEmpty()) number = n.groupValues[1]; p = p.removeRange(n.range).trim() }
            // the postcode says nothing the names do not
            p = p.replace(Regex("\\b\\d{5}\\b"), "").trim()
            if (p.isNotEmpty() && !p.equals("türkiye", true) && !p.equals("turkey", true)) rest += p
        }
        if (street.isEmpty() || (quarter.isEmpty() && number.isEmpty())) return null
        return Parts(quarter, street, bare, number, building, rest)
    }

    /** Letters alone, so that "Altıntaş Sk." and "ALTINTAS SOKAK" are one. */
    fun fold(s: String) = java.text.Normalizer.normalize(s.lowercase(TR).replace('ı', 'i'), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9]+"), " ").trim()

    private class Hit(val name: String, val said: String, val lat: Double, val lon: Double, val door: String, val near: Boolean)

    private fun ask(q: String, lat: Double?, lon: Double?): List<Hit> = runCatching {
        var u = "https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=10&countrycodes=tr&q=" + URLEncoder.encode(q, "UTF-8")
        if (lat != null && lon != null) u += "&viewbox=${lon - 0.6},${lat + 0.6},${lon + 0.6},${lat - 0.6}"
        val a = JSONArray(MapNav.get(u))
        (0 until a.length()).map { i -> val o = a.getJSONObject(i); val d = o.optJSONObject("address")
            Hit(d?.optString("road").orEmpty().ifBlank { o.optString("name") }, o.optString("display_name"), o.getString("lat").toDouble(), o.getString("lon").toDouble(), d?.optString("house_number").orEmpty(), false) }
    }.getOrDefault(emptyList())

    private fun photon(q: String, lat: Double?, lon: Double?): List<Hit> = runCatching {
        var u = "https://photon.komoot.io/api/?limit=10&q=" + URLEncoder.encode(q, "UTF-8"); if (lat != null && lon != null) u += "&lat=$lat&lon=$lon"
        val a = JSONObject(MapNav.get(u)).optJSONArray("features") ?: JSONArray()
        (0 until a.length()).mapNotNull { i -> val f = a.getJSONObject(i); val p = f.optJSONObject("properties") ?: return@mapNotNull null; val c = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@mapNotNull null
            if (p.optString("countrycode") != "TR") return@mapNotNull null
            Hit(p.optString("street").ifBlank { p.optString("name") }, listOf(p.optString("name"), p.optString("street"), p.optString("locality"), p.optString("district"), p.optString("city"), p.optString("county"), p.optString("state")).filter { it.isNotBlank() }.distinct().joinToString(", "), c.getDouble(1), c.getDouble(0), p.optString("housenumber"), false) }
    }.getOrDefault(emptyList())

    /** What stands behind a building's own name: "Deniz Apt." is not the Deniz Museum. */
    private val BLOCKS = listOf("apt", "apartmani", "apartman", "ap", "sitesi", "site", "sit", "konutlari", "rezidans", "is merkezi", "is hani", "plaza", "binasi", "blok")

    /** The door, the building or a neighbour's door on the street that was found: OpenStreetMap's own numbers and names round it. */
    private fun doors(p: Parts, at: Hit): Place? {
        val o = runCatching { JSONObject(Overpass.query("[out:json][timeout:12];(nwr(around:700,${at.lat},${at.lon})[\"addr:housenumber\"];nwr(around:700,${at.lat},${at.lon})[building][name];);out center tags 1500;", 14000)).optJSONArray("elements") }.getOrNull() ?: return null
        class D(val no: String, val road: String, val name: String, val la: Double, val lo: Double)
        val all = (0 until o.length()).mapNotNull { i -> val e = o.getJSONObject(i); val t = e.optJSONObject("tags") ?: return@mapNotNull null; val c = e.optJSONObject("center") ?: e
            if (!c.has("lat")) null else D(t.optString("addr:housenumber"), t.optString("addr:street"), t.optString("name"), c.getDouble("lat"), c.getDouble("lon")) }
        val b = fold(p.bare); val here = all.filter { it.road.isNotBlank() && same(it.road, b) }
        val tail = detail(p, at)
        if (p.door.isNotEmpty()) here.firstOrNull { fold(it.no) == fold(p.door) }?.let { return Place("${at.name} No: ${it.no}", tail, it.la, it.lo) }
        if (p.building.length > 2) { val want = fold(p.building); all.firstOrNull { it.name.isNotBlank() && (" " + fold(it.name) + " ").let { f -> f == " $want " || BLOCKS.any { k -> f.contains(" $want $k ") } } && (it.road.isBlank() || same(it.road, b)) }?.let { return Place(it.name, tail, it.la, it.lo) } }
        // the nearest number on the same side of the street (odd with odd)
        val n = p.door.takeWhile { it.isDigit() }.toIntOrNull() ?: return null
        val by = here.mapNotNull { d -> d.no.takeWhile { it.isDigit() }.toIntOrNull()?.let { it to d } }.filter { Math.abs(it.first - n) <= 12 }.minByOrNull { Math.abs(it.first - n) + (if (it.first % 2 == n % 2) 0 else 5) } ?: return null
        return Place(at.name, tr("No: ${p.door} is not on the map, No: ${by.second.no} is the closest", "No: ${p.door} haritada yok, en yakını No: ${by.second.no}") + " · " + tail, by.second.la, by.second.lo)
    }

    private val WAYS = setOf("sokak", "sokagi", "sok", "sk", "cadde", "caddesi", "cad", "cd", "bulvar", "bulvari", "blv", "bul", "yolu", "cikmaz", "cikmazi", "meydani", "meydan")
    /** "Moda Caddesi" for "moda", but not "Moda Bostanı Sokağı". */
    private fun same(road: String, bare: String): Boolean { val f = fold(road); return f == bare || f.startsWith("$bare ") && f.removePrefix("$bare ") in WAYS }
    private fun detail(p: Parts, h: Hit): String { val skip = fold(h.name); val all = h.said.split(',').map { it.trim() }
        // (what comes before the street is a shop or a number at that spot, not where the street is)
        return all.drop(all.indexOfFirst { fold(it) == skip } + 1).filter { it.isNotEmpty() && fold(it) != skip && !it.equals("Türkiye", true) && !it.matches(Regex("\\d{5}|\\d+\\S?")) }.distinct().take(4).joinToString(", ").ifBlank { p.quarter } }

    /** The address's place first: the door, else the building, else a neighbour's door, else the street with a word that the number is not there. */
    suspend fun find(p: Parts, lat: Double?, lon: Double?): List<Place> = withContext(Dispatchers.IO) {
        val b = fold(p.bare); val qu = fold(p.quarter); val tail = p.rest.joinToString(", ")
        val kind = p.street.removePrefix(p.bare).trim(); val other = KINDS.firstOrNull { it.first[0] == kind }?.first?.getOrNull(1)?.let { p.bare + " " + it }
        fun score(h: Hit): Double {
            val f = " " + fold(h.said) + " "; var s = 0.0
            if (qu.isNotEmpty() && f.contains(" $qu ")) s += 40
            for (r in p.rest) { val w = fold(r).split(' ').filter { it.length > 2 }; if (w.isNotEmpty() && w.all { f.contains(" $it ") }) s += 25 }
            if (p.door.isNotEmpty() && fold(h.door) == fold(p.door)) s += 15
            if (lat != null && lon != null) s -= minOf(20.0, MapNav.meters(lat, lon, h.lat, h.lon) / 5000)
            return s
        }
        suspend fun look(qs: List<String>): List<Hit> = coroutineScope {
            val ph = async { photon(qs[0], lat, lon) }
            // (one after the other: Nominatim asks for no more than one question a second)
            val no = ArrayList<Hit>(); for ((i, q) in qs.withIndex()) { if (i > 0) kotlinx.coroutines.delay(1100); no += ask(q, lat, lon); if (no.any { same(it.name, b) && (qu.isEmpty() || (" " + fold(it.said) + " ").contains(" $qu ")) }) break }
            (no + ph.await()).filter { same(it.name, b) }
        }
        fun of(vararg s: String?) = s.filter { !it.isNullOrBlank() }.joinToString(", ")
        val q = p.quarter.ifBlank { null }?.let { "$it Mahallesi" }
        val door = p.door.ifBlank { null }?.let { "${p.street} $it" }
        val hits = look(listOfNotNull(door?.let { of(it, q, tail) }, of(p.street, q, tail), other?.let { of(it, q, tail) }, if (q != null) of(p.street, p.quarter, tail) else null, if (tail.isNotBlank()) of(p.street, tail) else p.street).distinct())
            .sortedByDescending { score(it) }
        val best = hits.firstOrNull() ?: run {
            // the street is in nobody's data: the quarter at least, said plainly
            if (q == null) return@withContext emptyList(); kotlinx.coroutines.delay(1100)
            val at = (ask(of(q, tail), lat, lon) + (if (tail.isEmpty()) emptyList() else photon(of(q, tail), lat, lon))).filter { (" " + fold(it.said) + " ").contains(" $qu ") }.maxByOrNull { score(it) } ?: return@withContext emptyList()
            return@withContext listOf(Place(q, tr("${p.street} is not on the map, this is the quarter", "${p.street} haritada yok, mahallenin kendisi") + " · " + detail(p, at), at.lat, at.lon))
        }
        val sure = qu.isEmpty() || (" " + fold(best.said) + " ").contains(" $qu ")
        val out = ArrayList<Place>()
        if (p.door.isNotEmpty() && fold(best.door) == fold(p.door)) out += Place("${best.name} No: ${best.door}", detail(p, best), best.lat, best.lon)
        else (if (p.door.isNotEmpty() || p.building.isNotEmpty()) doors(p, best) else null)?.let { out += it }
        if (out.isEmpty()) out += Place(best.name, (if (p.door.isNotEmpty()) tr("No: ${p.door} is not on the map, this is the street", "No: ${p.door} haritada yok, sokağın kendisi") + " · " else "") + detail(p, best), best.lat, best.lon)
        if (!sure) out[0] = Place(out[0].name, tr("In another quarter: ", "Başka mahallede: ") + out[0].detail, out[0].lat, out[0].lon)
        // streets of the same name elsewhere, in case the quarter was meant differently
        hits.drop(1).forEach { h -> if (out.none { MapNav.meters(it.lat, it.lon, h.lat, h.lon) < 400 } && out.size < 5) out += Place(h.name, detail(p, h), h.lat, h.lon) }
        out
    }
}
