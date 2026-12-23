package com.umutk.pulse.extras.rotabul

import android.content.Context
import com.umutk.pulse.tr
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class SrcState(val state: Int = 0, val count: Int = 0, val min: Double = 0.0)

object Engine {
    /** Each source is a whole web page: a phone with little memory opens at most two at a time. */
    private fun lowMemory(c: Context) = (c.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)?.let { it.isLowRamDevice || it.memoryClass <= 128 } ?: false

    suspend fun scrapeSource(ctx: Context, s: Source, q: Query): List<Offer> {
        val url = s.url(q)
        val timeout = Store.settings.timeout * 1000L
        Fast.of(s, q).let { if (it.isNotEmpty()) return it }
        return if (s.parser == 1) {
            val raw = WebEngine.scrape(ctx, url, WebEngine.GF_JS, timeout) ?: return emptyList()
            Parse.gfOffers(Parse.gf(raw, parseDate(q.date)?.year ?: LocalDate.now().year), q)
        } else {
            val raw = WebEngine.scrape(ctx, url, WebEngine.GENERIC_JS.replace("__NT__", if (q.mode == Mode.HOTEL) "0" else "1"), timeout) ?: return emptyList()
            Parse.generic(s, raw, q.mode, q)
        }
    }

    /** Runs every enabled source in parallel; streams results. */
    suspend fun search(ctx: Context, q: Query, onOffers: (List<Offer>) -> Unit, onState: (String, SrcState) -> Unit) = coroutineScope {
        val sem = Semaphore(Store.settings.parallel.coerceIn(1, if (lowMemory(ctx)) 2 else 8))
        val list = Sources.active(q)
        list.forEach { onState(it.id, SrcState(0)) }
        // Google's plain answer comes in a second or two: its whole page is opened only when that failed
        val google = CompletableDeferred<Boolean>()
        if (q.mode != Mode.FLIGHT) google.complete(false)
        if (q.mode == Mode.BUS) launch {
            onState("kk", SrcState(1))
            val l = runCatching { Fast.kamilKoc(q) }.getOrDefault(emptyList())
            onOffers(l); onState("kk", SrcState(if (l.isEmpty()) 3 else 2, l.size, l.minOfOrNull { it.price } ?: 0.0))
        }
        if (q.mode == Mode.FLIGHT) {
            launch {
                onState("gf-http", SrcState(1))
                val g = runCatching { GFlights.fetch(q) }.getOrDefault(emptyList())
                val offers = Parse.gfOffers(g, q).map { it.copy(src = "gf-http", url = GFlights.url(q)) }
                onOffers(offers); onState("gf-http", SrcState(if (offers.isEmpty()) 3 else 2, offers.size, offers.minOfOrNull { it.price } ?: 0.0))
                google.complete(offers.isNotEmpty())
            }
            launch {
                onState("pgs-api", SrcState(1))
                val m = runCatching { Api.pegasusMonth(ctx, q.from, q.to, q.date) }.getOrDefault(emptyList())
                m.forEach { Store.record(Mode.FLIGHT, q.from, q.to, it.date, it.price) }
                val dep = m.firstOrNull { it.date == q.date }
                var offers = emptyList<Offer>()
                if (dep != null) {
                    val ret = if (q.ret.isNotEmpty()) runCatching { Api.pegasusMonth(ctx, q.to, q.from, q.ret) }.getOrDefault(emptyList()).also { l ->
                        l.forEach { Store.record(Mode.FLIGHT, q.to, q.from, it.date, it.price) } }.firstOrNull { it.date == q.ret } else null
                    if (q.ret.isEmpty() || ret != null) {
                        val p = (dep.price + (ret?.price ?: 0.0)) * q.adults
                        val camp = dep.campaign || ret?.campaign == true
                        offers = listOf(Offer("pgs-api", "Pegasus", p, Store.fee("pgs", p, q.adults), "Pegasus",
                            (if (camp) tr("Campaign price · ", "Kampanyalı fiyat · ") else "") + tr("lowest fare", "en düşük tarife") + if (ret != null) tr(" · out ${money(dep.price)} + return ${money(ret.price)}", " · gidiş ${money(dep.price)} + dönüş ${money(ret.price)}") else "",
                            url = Sources.byId("pgs")!!.url(q.copy(from = dep.from, to = dep.to)), fa = dep.from, ta = dep.to,
                            bag = BAG_CABIN, raw = "Pegasus"))
                    }
                }
                onOffers(offers); onState("pgs-api", SrcState(if (offers.isEmpty()) 3 else 2, offers.size, offers.minOfOrNull { it.price } ?: 0.0))
            }
            launch {
                onState("avs-cal", SrcState(1))
                // these are one-way prices of one person: no answer to a return trip
                val c = if (q.ret.isNotEmpty()) emptyList() else Api.calendar(q.from, q.to, q.date).filter { it.date == q.date && it.changes <= q.maxStops }
                val offers = c.map { Offer("avs-cal", tr("Aviasales (cache)", "Aviasales (önbellek)"), it.price * q.adults, 0.0, it.gate.ifEmpty { tr("Lowest on record", "En düşük kayıtlı") },
                    tr("From recent searches · not live", "Son aramalardan · canlı değil"), stops = it.changes, url = Sources.byId("avs")!!.url(q), cached = true) }
                onOffers(offers); onState("avs-cal", SrcState(2, offers.size, offers.minOfOrNull { it.price } ?: 0.0))
            }
            if (Store.settings.tpToken.isNotBlank()) launch {
                onState("tp", SrcState(1))
                val f = if (q.ret.isNotEmpty()) emptyList() else Api.tp(q.from, q.to, q.date).filter { it.transfers <= q.maxStops }
                val hm = DateTimeFormatter.ofPattern("HH:mm")
                val offers = f.map { Offer("tp", "Travelpayouts", it.price * q.adults, 0.0, it.airline + " " + it.num, "${it.from} → ${it.to}",
                    it.dep.format(hm), it.arr.format(hm), it.transfers, "", it.link) }
                onOffers(offers); onState("tp", SrcState(2, offers.size, offers.minOfOrNull { it.price } ?: 0.0))
            }
            if (Store.settings.serpKey.isNotBlank()) launch {
                onState("serp", SrcState(1)); val o = Api.serp(q); onOffers(o)
                onState("serp", SrcState(2, o.size, o.minOfOrNull { it.price } ?: 0.0))
            }
        }
        if (q.mode == Mode.HOTEL && Store.settings.serpKey.isNotBlank()) launch {
            onState("serph", SrcState(1)); val o = Api.serpHotels(q); onOffers(o)
            onState("serph", SrcState(2, o.size, o.minOfOrNull { it.price } ?: 0.0))
        }
        list.forEach { s ->
            launch {
                if (s.id == "gf" && google.await()) { onState(s.id, SrcState(4)); return@launch }
                sem.withPermit {
                    onState(s.id, SrcState(1))
                    val r = runCatching { scrapeSource(ctx, s, q) }.getOrDefault(emptyList())
                    onOffers(r)
                    onState(s.id, SrcState(if (r.isEmpty()) 3 else 2, r.size, r.minOfOrNull { it.price } ?: 0.0))
                }
            }
        }
    }

    /** Cheapest single price for alarms: fast APIs first, then Google Flights / first web source. */
    suspend fun quickPrice(ctx: Context, q: Query): Double? {
        var best: Double? = null
        fun take(v: Double?) { if (v != null && v > 0 && (best == null || v < best!!)) best = v }
        if (q.mode == Mode.FLIGHT) {
            take(Api.serp(q).minOfOrNull { it.price })
            take(runCatching { GFlights.fetch(q) }.getOrDefault(emptyList()).filter { it.stops <= q.maxStops }.minOfOrNull { it.price })
            if (q.ret.isEmpty()) take(Api.tp(q.from, q.to, q.date).filter { it.transfers <= q.maxStops }.minOfOrNull { it.price * q.adults })
            val gf = runCatching { scrapeSource(ctx, Sources.byId("gf")!!, q) }.getOrDefault(emptyList())
            take(gf.minOfOrNull { it.price })
            if (best == null && q.ret.isEmpty()) take(Api.calendar(q.from, q.to, q.date).filter { it.date == q.date && it.changes <= q.maxStops }.minOfOrNull { it.price * q.adults })
        } else {
            if (q.mode == Mode.HOTEL) take(Api.serpHotels(q).minOfOrNull { it.price })
            for (s in Sources.active(q).take(2)) {
                take(runCatching { scrapeSource(ctx, s, q) }.getOrDefault(emptyList()).minOfOrNull { it.price })
            }
        }
        return best
    }
}

// ------------------------------------------------------------------
// Smart connections: the cheapest chain of separate tickets (self-transfer).
// ------------------------------------------------------------------

data class Leg(val from: String, val to: String, val date: String, val price: Double, val dep: String = "", val arr: String = "", val airline: String = "", val url: String = "", val exact: Boolean = false)

data class Combo(val legs: List<Leg>, val direct: Double?) {
    val total get() = legs.sumOf { it.price }
    val save get() = if (direct != null && direct > 0) direct - total else 0.0
    val via get() = legs.dropLast(1).joinToString(" · ") { (Places.get(it.to)?.city ?: it.to) + " (${it.to})" }
    val verified get() = legs.all { it.exact }
}

object Smart {
    private fun next(date: String, n: Long) = parseDate(date)?.plusDays(n)?.toString() ?: date

    suspend fun find(q: Query, progress: (String) -> Unit): List<Combo> = coroutineScope {
        val o = Places.get(q.from) ?: return@coroutineScope emptyList()
        val d = Places.get(q.to) ?: return@coroutineScope emptyList()
        val st = Store.settings
        val base = Places.km(o, d).coerceAtLeast(300.0)
        val hubs = Places.all.filter { h ->
            h.metro != o.metro && h.metro != d.metro && Places.km(o, h) > 200 && Places.km(h, d) > 200 &&
                (Places.km(o, h) + Places.km(h, d)) <= base * st.detour
        }.sortedBy { Places.km(o, it) + Places.km(it, d) }.take(28)
        progress(tr("Checking ${hubs.size} connection points", "${hubs.size} aktarma noktası taranıyor"))
        val sem = Semaphore(6)
        val useTp = st.tpToken.isNotBlank()
        val mct = st.mct.toLong()

        val direct = async { Api.calendar(q.from, q.to, q.date).filter { it.date == q.date }.minOfOrNull { it.price } }

        if (useTp) {
            // exact times available -> real MCT check (UTC)
            val res = hubs.map { h ->
                async {
                    sem.withPermit {
                        val l1 = Api.tp(q.from, h.code, q.date)
                        if (l1.isEmpty()) return@withPermit null
                        val l2 = Api.tp(h.code, q.to, q.date) + if (st.overnight) Api.tp(h.code, q.to, next(q.date, 1)) else emptyList()
                        var best: Combo? = null
                        for (a in l1.sortedBy { it.price }.take(12)) for (b in l2) {
                            val extra = if (a.to != b.from) 120 * 60 else 0
                            if (b.depS - a.arrS < mct * 60 + extra) continue
                            if (b.depS - a.arrS > 26 * 3600) continue
                            val c = Combo(listOf(leg(a, q.date), leg(b, b.dep.toLocalDate().toString())), null)
                            if (best == null || c.total < best!!.total) best = c
                        }
                        best
                    }
                }
            }.awaitAll().filterNotNull()
            val dp = direct.await()
            progress("")
            return@coroutineScope res.map { party(it, dp, q.adults) }.sortedBy { it.total }.take(12)
        }

        // date-level estimate from cached calendar, refined later with Google Flights
        val first = HashMap<String, Leg>(); val last = HashMap<String, Leg>()
        val days = if (st.overnight) listOf(q.date, next(q.date, 1)) else listOf(q.date)
        hubs.map { h ->
            async {
                sem.withPermit {
                    val a = Api.calendar(q.from, h.code, q.date).firstOrNull { it.date == q.date && it.changes == 0 }
                    val b = Api.calendar(h.code, q.to, q.date).filter { it.date in days && it.changes == 0 }.minByOrNull { it.price }
                    synchronized(first) {
                        if (a != null) first[h.code] = Leg(q.from, h.code, q.date, a.price, airline = a.gate)
                        if (b != null) last[h.code] = Leg(h.code, q.to, b.date, b.price, airline = b.gate)
                    }
                }
            }
        }.awaitAll()
        val out = ArrayList<Combo>()
        first.keys.filter { last.containsKey(it) }.forEach { k -> out.add(Combo(listOf(first[k]!!, last[k]!!), null)) }

        if (q.maxStops >= 2 && first.isNotEmpty() && last.isNotEmpty()) {
            progress(tr("Two-stop combinations", "2 aktarmalı kombinasyonlar"))
            val h1s = first.values.sortedBy { it.price }.take(4)
            val h2s = last.values.sortedBy { it.price }.take(4)
            val two = h1s.flatMap { l1 ->
                h2s.filter { it.from != l1.to }.map { l3 ->
                    async {
                        sem.withPermit {
                            val mDays = listOf(q.date, next(q.date, 1))
                            val m = Api.calendar(l1.to, l3.from, q.date).filter { it.date in mDays && it.changes == 0 }.minByOrNull { it.price }
                                ?: return@withPermit null
                            if (l3.date < m.date) return@withPermit null
                            Combo(listOf(l1, Leg(l1.to, l3.from, m.date, m.price, airline = m.gate), l3), null)
                        }
                    }
                }
            }.awaitAll().filterNotNull()
            out.addAll(two)
        }
        val dp = direct.await()
        progress("")
        out.map { party(it, dp, q.adults) }.sortedBy { it.total }.take(12)
    }

    /** The calendars know the price of one person: the chain is shown for everybody, as the live check does. */
    private fun party(c: Combo, direct: Double?, n: Int) = Combo(c.legs.map { it.copy(price = it.price * n) }, direct?.let { it * n })

    private fun leg(f: TpFlight, date: String): Leg {
        val hm = DateTimeFormatter.ofPattern("HH:mm")
        return Leg(f.from, f.to, date, f.price, f.dep.format(hm), f.arr.format(hm), f.airline + " " + f.num, f.link, true)
    }

    /** Validates a combo with live Google Flights data and real connection times. */
    suspend fun verify(ctx: Context, c: Combo, q: Query): Combo? = withContext(Dispatchers.Main) {
        val mct = Store.settings.mct.toLong()
        val year = parseDate(q.date)?.year ?: LocalDate.now().year
        val legsLive = c.legs.map { l ->
            val lq = q.copy(from = l.from, to = l.to, date = l.date, ret = "", maxStops = 0)
            val raw = WebEngine.scrape(ctx, Sources.byId("gf")!!.url(lq), WebEngine.GF_JS, Store.settings.timeout * 1000L + 6000)
            Triple(l, lq, raw?.let { Parse.gf(it, year) }.orEmpty().filter { it.stops == 0 && it.dep != null && it.arr != null })
        }
        if (legsLive.any { it.third.isEmpty() }) return@withContext null
        // DP over legs choosing cheapest feasible chain
        var paths: List<Pair<List<Parse.GfFlight>, Double>> = legsLive[0].third.take(15).map { listOf(it) to it.price }
        for (i in 1 until legsLive.size) {
            val nextL = legsLive[i].third.take(15)
            val np = ArrayList<Pair<List<Parse.GfFlight>, Double>>()
            for (p in paths) {
                val arr: LocalDateTime = p.first.last().arr!!
                for (f in nextL) {
                    val gap = java.time.Duration.between(arr, f.dep!!).toMinutes()
                    if (gap >= mct && gap <= 26 * 60) np.add(p.first + f to p.second + f.price)
                }
            }
            paths = np.sortedBy { it.second }.take(20)
        }
        val best = paths.minByOrNull { it.second } ?: return@withContext null
        val hm = DateTimeFormatter.ofPattern("HH:mm")
        Combo(best.first.mapIndexed { i, f ->
            val l = legsLive[i]
            Leg(l.first.from, l.first.to, f.dep!!.toLocalDate().toString(), f.price, f.dep.format(hm), f.arr!!.format(hm), f.airline, Sources.byId("gf")!!.url(l.second.copy(date = f.dep.toLocalDate().toString())), true)
        }, c.direct)
    }
}

// ------------------------------------------------------------------
// Suggestions: another day, an airport or a city nearby
// ------------------------------------------------------------------

data class Tip(val kind: Int, val text: String, val price: Double, val q: Query?)

object Suggest {
    private fun shiftRet(q: Query, days: Long) = if (q.ret.isEmpty()) "" else parseDate(q.ret)?.plusDays(days)?.toString() ?: q.ret

    /** Prices of the tips are for one person, one way: they are compared with each other, never with a found offer. */
    suspend fun build(ctx: Context, q: Query): List<Tip> = coroutineScope {
        val out = ArrayList<Tip>()
        val d0 = parseDate(q.date) ?: return@coroutineScope out
        val today = LocalDate.now()
        if (q.mode == Mode.FLIGHT) {
            val cal = async {
                val pg = runCatching { Api.pegasusMonth(ctx, q.from, q.to, q.date) }.getOrDefault(emptyList()).map { CalPrice(it.date, it.price, 0, if (it.campaign) tr("Pegasus campaign", "Pegasus kampanya") else "Pegasus") }
                (Api.calendar(q.from, q.to, q.date).filter { it.changes <= q.maxStops } + pg).groupBy { it.date }.map { e -> e.value.minBy { it.price } }
            }
            val alts = (Places.nearby(q.from, Mode.FLIGHT, 380.0).map { Triple(it.first, it.second, true) } +
                Places.nearby(q.to, Mode.FLIGHT, 380.0).map { Triple(it.first, it.second, false) })
                .filter { (p, _, isFrom) -> p.code != (if (isFrom) q.to else q.from) }
            val altPrices = alts.map { (p, km, isFrom) ->
                async {
                    val o = if (isFrom) p.code else q.from; val d = if (isFrom) q.to else p.code
                    val c = Api.calendar(o, d, q.date).filter { it.date == q.date && it.changes <= q.maxStops }.minByOrNull { it.price }
                    if (c == null) null else Tip(1, tr("${if (isFrom) "From" else "To"} ${p.city} ${p.code} · $km km", "${p.city} ${p.code} ${if (isFrom) "kalkışlı" else "inişli"} · $km km"), c.price,
                        if (isFrom) q.copy(from = p.code, fromName = p.city) else q.copy(to = p.code, toName = p.city))
                }
            }
            val c = cal.await()
            val base = c.firstOrNull { it.date == q.date && it.changes <= q.maxStops }?.price
            c.filter { x ->
                val d = parseDate(x.date)
                d != null && !d.isBefore(today) && d != d0 && Math.abs(java.time.temporal.ChronoUnit.DAYS.between(d0, d)) <= 3 && x.changes <= q.maxStops
            }.minByOrNull { it.price }?.let { x ->
                if (base == null || x.price < base * 0.93) {
                    val delta = java.time.temporal.ChronoUnit.DAYS.between(d0, parseDate(x.date))
                    out.add(0, Tip(0, tr("Leave on ${longDate(x.date)}", "${longDate(x.date)} gidersen") + (if (x.gate.startsWith("Pegasus")) " (${x.gate})" else "") + (if (base != null) tr(" · ${money(base - x.price)} cheaper", " · ${money(base - x.price)} ucuz") else ""), x.price,
                        q.copy(date = x.date, ret = shiftRet(q, delta))))
                }
            }
            altPrices.awaitAll().filterNotNull().filter { base == null || it.price < base * 0.92 }.sortedBy { it.price }.take(3).forEach { out.add(it) }
        }
        out
    }
}
