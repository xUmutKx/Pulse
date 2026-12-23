package com.umutk.pulse.extras.rotabul

import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/** The bus sources that answer without a browser: one plain request each, about a second instead of a whole page. */
internal object Fast {
    private const val FLIX = "https://global.api.flixbus.com/search/"
    private val cities = ConcurrentHashMap<String, String>()

    private suspend fun city(name: String): String? = cities[name] ?: run {
        val a = Http.get(FLIX + "autocomplete/cities?q=${URLEncoder.encode(name, "UTF-8")}&lang=tr&country=tr&flixbus_cities_only=false", 8000)?.let { runCatching { JSONArray(it) }.getOrNull() } ?: return null
        val all = (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("country") == "tr" }
        val n = Places.norm(name)
        (all.firstOrNull { Places.norm(it.optString("name")) == n } ?: all.firstOrNull { Places.norm(it.optString("name")).startsWith(n) })?.optString("id")?.also { cities[name] = it }
    }

    private fun hm(iso: String) = iso.substringAfter('T', "").take(5)
    private fun long(h: Int, m: Int) = tr("${h}h ${m}m", "${h}sa ${m}dk")

    /** Kamil Koç's own live timetable of the wanted day (it is sold by FlixBus). */
    suspend fun kamilKoc(q: Query): List<Offer> = coroutineScope {
        val f = async { city(q.fromName) }; val t = async { city(q.toName) }
        val from = f.await() ?: return@coroutineScope emptyList()
        val to = t.await() ?: return@coroutineScope emptyList()
        val day = fmtDate(q.date, "dd.MM.yyyy")
        val body = Http.get(FLIX + "service/v4/search?from_city_id=$from&to_city_id=$to&departure_date=$day&products=" + URLEncoder.encode("{\"adult\":${q.adults}}", "UTF-8") +
            "&currency=TRY&locale=tr&search_by=cities&include_after_midnight_rides=1", 10000) ?: return@coroutineScope emptyList()
        val o = JSONObject(body)
        val stations = o.optJSONObject("stations")
        val url = "https://shop.flixbus.com.tr/search?departureCity=$from&arrivalCity=$to&rideDate=$day&adult=${q.adults}"
        val out = ArrayList<Offer>()
        val trips = o.optJSONArray("trips") ?: JSONArray()
        for (i in 0 until trips.length()) {
            val r = trips.getJSONObject(i).optJSONObject("results") ?: continue
            for (k in r.keys()) {
                val x = r.getJSONObject(k)
                if (x.optString("status") != "available") continue
                val dep = x.getJSONObject("departure"); val arr = x.getJSONObject("arrival")
                if (!dep.optString("date").startsWith(q.date)) continue
                val p = x.getJSONObject("price").optDouble("total", 0.0)
                if (p <= 0) continue
                fun place(s: JSONObject) = stations?.optJSONObject(s.optString("station_id"))?.optString("name").orEmpty()
                val d = x.optJSONObject("duration"); val left = x.optJSONObject("available")?.optInt("seats", 0) ?: 0
                out.add(Offer("kk", "Kamil Koç", p, 0.0, "Kamil Koç", listOf(place(dep), place(arr)).filter { it.isNotEmpty() }.joinToString(" → ") + if (left in 1..9) tr(" · $left seats left", " · son $left koltuk") else "",
                    hm(dep.optString("date")), hm(arr.optString("date")), (x.optJSONArray("legs")?.length() ?: 1) - 1, if (d == null) "" else long(d.optInt("hours"), d.optInt("minutes")), url))
            }
        }
        out.sortedBy { it.price }
    }

    private suspend fun page(url: String) = withContext(Dispatchers.IO) { Http.get(url, 10000)?.let { Jsoup.parse(it, url) } }

    /** Enuygun writes the cheapest coaches of the next eight days into the page itself. */
    private suspend fun enuygun(s: Source, q: Query): List<Offer> {
        val doc = page(s.url(q)) ?: return emptyList()
        val out = ArrayList<Offer>()
        for (e in doc.select("script[type=application/ld+json]")) {
            if ("BusTrip" !in e.data()) continue
            val a = runCatching { JSONArray(e.data()) }.getOrNull() ?: continue
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                if (o.optString("@type") != "BusTrip" || !o.optString("departureTime").startsWith(q.date)) continue
                val p = o.optJSONObject("offers")?.optDouble("price", 0.0) ?: 0.0
                if (p <= 0) continue
                fun stop(k: String) = o.optJSONObject(k)?.optString("name").orEmpty()
                out.add(Offer(s.id, s.name, p * q.adults, Store.fee(s.id, p * q.adults, q.adults), o.optJSONObject("provider")?.optString("name").orEmpty().ifEmpty { s.name },
                    listOf(stop("departureBusStop"), stop("arrivalBusStop")).filter { it.isNotEmpty() }.joinToString(" → "), hm(o.optString("departureTime")), hm(o.optString("arrivalTime")), 0, "", s.url(q)))
            }
        }
        return out.sortedBy { it.price }
    }

    private val TIME = Regex("\\b\\d{2}:\\d{2}\\b")

    /** Obilet's list of the route: today's coaches with their hours and prices. */
    private suspend fun obilet(s: Source, q: Query): List<Offer> {
        val doc = page(s.url(q)) ?: return emptyList()
        val today = java.time.LocalDate.now().toString() == q.date
        return doc.select("li[itemprop=busTrip]").mapNotNull { e ->
            val p = e.selectFirst("[data-price]")?.attr("data-price")?.toDoubleOrNull() ?: return@mapNotNull null
            val t = TIME.findAll(e.select(".hour").text()).map { it.value }.toList()
            val stops = e.select("[itemprop=departureBusStop] [itemprop=name], [itemprop=arrivalBusStop] [itemprop=name]").map { it.text() }
            Offer(s.id, s.name, p * q.adults, Store.fee(s.id, p * q.adults, q.adults), e.selectFirst("[itemprop=provider] [itemprop=name]")?.text().orEmpty().ifEmpty { s.name },
                (if (today) "" else tr("Daily service · today's price · ", "Günlük sefer · bugünün fiyatı · ")) + stops.joinToString(" → "), t.getOrElse(0) { "" }, t.getOrElse(1) { "" }, 0, "", s.url(q), cached = !today)
        }.sortedBy { it.price }
    }

    /** The answer of [s] without a browser; empty when it has none or the site refused. */
    suspend fun of(s: Source, q: Query): List<Offer> = runCatching {
        when (s.id) { "enuygunb" -> enuygun(s, q); "obilet" -> obilet(s, q); else -> emptyList() }
    }.getOrDefault(emptyList())

    /** The same journey sold by several sites is one row, with the cheapest seller; the other sellers are counted. */
    fun merge(l: List<Offer>): List<Pair<Offer, Int>> {
        val g = LinkedHashMap<String, ArrayList<Offer>>()
        for (o in l) {
            val firm = Places.norm(o.title).replace(NOISE, "").filter { it.isLetterOrDigit() }.take(7)
            // without an hour (a hotel, a calendar price) the name and the price tell
            g.getOrPut(if (o.dep.isEmpty()) "$firm|${Places.norm(o.title)}|${if (o.lat != 0.0) "" else o.price.toInt()}" else "$firm|${o.dep}|${o.arr}|${o.dep2}") { ArrayList() }.add(o)
        }
        return g.values.map { v -> v.minWith(compareBy({ it.cached }, { it.total })) to v.map { it.srcName }.distinct().size - 1 }
    }
    private val NOISE = Regex("turk hava yollari|turizm|seyahat|airlines|hava yollari")
}
