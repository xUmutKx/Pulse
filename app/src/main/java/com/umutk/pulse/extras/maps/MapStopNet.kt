package com.umutk.pulse.extras.maps

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

/**
 * What a tapped stop asks for: what is coming, which lines pass, and a line's whole way. Tekirdağ answers from Tekulaş, İstanbul from İETT's own public
 * stop pages, everywhere else Transitous (the agencies' timetables, live where they send it); OpenStreetMap knows the lines nobody else lists.
 * All of them are keyless and only ever told which stop or line is asked about.
 */
internal object StopNet {
    private const val DAY = 86_400_000L
    private const val TRANSIT = "https://api.transitous.org/api/v1"
    private const val IETT = "https://iett.istanbul"
    private val TZ: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")

    fun dir(c: Context) = File(com.umutk.pulse.BigFiles.dir(c.applicationContext, "transit"), "stops")
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun get(u: String, read: Int = 20_000): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "Pulse-Maps/1.0 (Android)"); c.connectTimeout = 10_000; c.readTimeout = read
        try { if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}"); return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() } } finally { c.disconnect() }
    }
    /** An answer kept on the phone: a young one is used as it is, an old one when nothing new comes. [ok] says whether what came is worth keeping. */
    private fun kept(f: File, age: Long, ok: (String) -> Boolean, ask: () -> String): String? {
        if (f.exists() && System.currentTimeMillis() - f.lastModified() < age) Kept.read(f)?.let { return it }
        val s = runCatching { ask() }.getOrNull()?.takeIf { runCatching { ok(it) }.getOrDefault(false) }
        if (s != null) { Kept.write(f, s); return s }
        return if (f.exists()) Kept.read(f) else null
    }
    private fun safe(s: String) = s.replace(Regex("[^A-Za-z0-9_.-]"), "_").take(60) + "_" + Integer.toHexString(s.hashCode())

    /** The timetables' stops in a square, or null when they do not answer. Blocking. */
    fun stopsIn(b: DoubleArray): List<MStop>? = runCatching { StopData.transitousStops(get("$TRANSIT/map/stops?min=${b[0]},${b[1]}&max=${b[2]},${b[3]}")) }.getOrNull()

    // ---------------------------------------------------------------- İETT

    /** İETT's number of a stop: the timetable told it, or it is looked up once by its name and place. */
    private suspend fun codeOf(c: Context, s: MStop): String {
        if (s.code.isNotEmpty()) return s.code
        if (s.kind != "bus" || s.name.isBlank() || !Iett.inArea(s.lat, s.lon)) return ""
        val f = File(dir(c), "code_" + safe(s.key))
        if (f.exists() && System.currentTimeMillis() - f.lastModified() < 60 * DAY) Kept.read(f)?.let { return it }
        val near = runCatching {
            fun find(n: String) = StopData.iettFound(get("$IETT/tr/RouteStation/GetSearchItems?langid=1&key=" + enc(n)), s.name)
            val codes = find(s.name).ifEmpty { s.name.split(' ').filter { it.length > 2 }.let { w -> if (w.size > 1) find(w.take(w.size - 1).joinToString(" ")) else emptyList() } }.take(8)
            coroutineScope { codes.map { k -> async(Dispatchers.IO) { runCatching { StopData.iettWhere(get("$IETT/StationDetail?dkod=$k&stationname=a")) }.getOrNull()?.let { w -> k to StopData.m(s.lat, s.lon, w.first, w.second) } } }.awaitAll() }
                .filterNotNull().minByOrNull { it.second }
        }.getOrNull()
        // no answer is asked again next time; an answer with nothing near is not
        val code = near?.takeIf { it.second < 90 }?.first ?: ""
        if (near != null) Kept.write(f, code)
        return code
    }

    // ---------------------------------------------------------------- a stop

    private class Pass(val line: MLine, val dir: Tekulas.TDir, val d: Int, val k: Int, val live: suspend () -> List<Tekulas.Vehicle>, val deps: suspend (Calendar) -> List<Int>)

    private fun passes(line: MLine, r: Tekulas.TRoute, s: MStop, live: suspend () -> List<Tekulas.Vehicle>, deps: suspend (Int, Calendar) -> List<Int>): List<Pass> {
        fun nearest(d: Tekulas.TDir): Pair<Int, Double> { var k = -1; var b = 1e9; d.stops.forEachIndexed { i, x -> val e = Tekulas.m(s.lat, s.lon, x.lat, x.lon); if (e < b) { b = e; k = i } }; return k to b }
        val (kg, dg) = nearest(r.go); val (kb, db) = nearest(r.back); val (go, back) = StopData.sides(dg, db)
        return listOfNotNull(if (go) Pass(line, r.go, 0, kg, live) { deps(0, it) } else null, if (back) Pass(line, r.back, 1, kb, live) { deps(1, it) } else null)
    }
    private fun toward(d: Tekulas.TDir) = StopData.nice(d.stops.lastOrNull()?.name.orEmpty().ifBlank { d.label })
    private suspend fun soonLive(ps: List<Pass>): List<StopSoon> = coroutineScope {
        ps.map { p -> async(Dispatchers.IO) { runCatching { StopArrivals.minutesFor(p.dir, p.k, p.live()).map { (m, _) -> StopSoon(p.line, toward(p.dir), System.currentTimeMillis() + m * 60_000L, true) } }.getOrDefault(emptyList()) } }.awaitAll().flatten()
    }
    private suspend fun soonPlanned(ps: List<Pass>): List<StopSoon> = coroutineScope {
        ps.map { p -> async(Dispatchers.IO) { runCatching {
            val now = System.currentTimeMillis(); var out = emptyList<StopSoon>()
            // today's, and tomorrow's first when none is left
            for (ahead in 0..1) { val c = Calendar.getInstance(TZ).apply { add(Calendar.DAY_OF_YEAR, ahead); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
                out = StopData.planned(p.line, toward(p.dir), p.deps(c), c.timeInMillis, p.dir.metres(0, p.k) / 5.0 + p.k * 12.0, now); if (out.isNotEmpty()) break }
            out }.getOrDefault(emptyList()) } }.awaitAll().flatten()
    }

    /**
     * Everything about a stop, told as it comes: [tell] is called with the list of what is coming (null: not known yet) and with the lines. Goes on until it is
     * cancelled: the live times are read again every half minute, and an answer that fails leaves what was there.
     */
    suspend fun follow(ctx: Context, s0: MStop, tell: (List<StopSoon>, List<MLine>, Boolean) -> Unit) = coroutineScope {
        val lock = Any(); var live = emptyList<StopSoon>(); var plan = emptyList<StopSoon>(); val lines = LinkedHashMap<String, MLine>(); var open = 1
        fun push() { val a: List<StopSoon>; val b: List<MLine>; val done: Boolean
            synchronized(lock) { a = StopData.mix(live, plan, System.currentTimeMillis()); b = lines.values.sortedWith(StopData.byNumber); done = open <= 0 }
            launch(Dispatchers.Main) { tell(a, b, done) } }
        // a line is listed once whatever tells of it; one with its operator's own number is kept over the map's
        fun add(l: List<MLine>) = synchronized(lock) { l.forEach { x -> val k = x.short.uppercase() + (if (x.src == "m") "|" + x.name else ""); val o = lines[k]
            if (x.src == "o" && lines.values.any { it.src != "o" && it.short.equals(x.short, true) }) return@forEach
            if (o == null || o.src == "o" && x.src != "o") { if (x.src != "o") lines.entries.removeAll { it.value.src == "o" && it.value.short.equals(x.short, true) }; lines[k] = x } } }
        fun part(f: suspend () -> Unit) { synchronized(lock) { open++ }; launch(Dispatchers.IO) { try { runCatching { f() } .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it } } finally { synchronized(lock) { open-- } }; push() } }

        // a pole the timetables know under its neighbour's number (the other platform of the same stop)
        val s = if (s0.tid.isNotEmpty() || s0.tek) s0 else MapStops.twin(s0)?.let { t -> MStop(s0.name, s0.lat, s0.lon, s0.kind, t.tid, s0.code, false) } ?: s0
        val ist = s.kind == "bus" && Iett.inArea(s.lat, s.lon)

        // Tekirdağ
        if (Tekulas.inArea(s.lat, s.lon)) part {
            Tekulas.init(ctx)
            val ps = Tekulas.lines().flatMap { l -> val r = Tekulas.route(l, offline = true) ?: return@flatMap emptyList<Pass>()
                passes(MLine("t", l.id.toString(), l.short, StopData.nice(l.name), l.kind, if (l.kind == "bus") CityBus.TEK_BLUE else "", operator = "Tekulaş"), r, s, { Tekulas.detail(l)?.code?.let { Tekulas.live(it) }.orEmpty() }) { d, c -> Tekulas.departures(Tekulas.detail(l), d, c) } }
            if (ps.isEmpty()) return@part
            add(ps.map { it.line }.distinctBy { it.id }); push()
            soonPlanned(ps.take(24)).let { x -> synchronized(lock) { plan = plan + x } }; push()
            launch(Dispatchers.IO) { while (true) { MapSeen.wait(); val x = soonLive(ps.take(24)); synchronized(lock) { live = x }; push(); delay(40_000) } }
        }
        // İstanbul
        if (ist) part {
            val code = codeOf(ctx, s); if (code.isEmpty()) return@part
            val now = kept(File(dir(ctx), "il_$code"), 7 * DAY, { StopData.iettLines(it).isNotEmpty() }) { get("$IETT/tr/RouteStationAgent/GetRouteByStation?langid=1&dcode=$code") }
            now?.let { add(StopData.iettLines(it)) }; push()
            suspend fun read() { val t = runCatching { get("$IETT/tr/RouteStation/GetStationInfo?langid=1&dcode=$code") }.getOrNull() ?: return
                val x = StopData.iettSoon(t, System.currentTimeMillis()); add(x.map { it.line }); synchronized(lock) { live = x }; push() }
            read()
            launch(Dispatchers.IO) { while (true) { delay(30_000); MapSeen.wait(); read() } }
            // no timetable of its own at Transitous: İETT's planned departures, for the first few lines
            if (s.tid.isEmpty()) launch(Dispatchers.IO) { runCatching {
                Iett.init(ctx)
                val ps = synchronized(lock) { lines.values.filter { it.src == "i" }.take(8) }.flatMap { l -> val il = Iett.ILine(l.id, l.name); val r = Iett.route(il) ?: return@flatMap emptyList<Pass>()
                    passes(l, r, s, { emptyList() }) { d, c -> Iett.departures(il, d, c) } }
                val x = soonPlanned(ps); if (x.isNotEmpty()) { synchronized(lock) { plan = plan + x }; push() } } }
        }
        // the agencies' timetables, everywhere
        if (s.tid.isNotEmpty()) part {
            suspend fun read(): Boolean { val t = runCatching { get("$TRANSIT/stoptimes?n=60&stopId=" + enc(s.tid)) }.getOrNull() ?: return false
                val (x, l) = runCatching { StopData.transitousTimes(t, System.currentTimeMillis()) }.getOrNull() ?: return false; add(l)
                synchronized(lock) { plan = x.filter { !it.live || ist } + plan.filter { it.line.src == "t" }; if (!ist && !Tekulas.inArea(s.lat, s.lon)) live = x.filter { it.live } }; push(); return x.any { it.live } }
            val moving = read()
            // the lines that do not run at this hour: a working day's morning says which else stop here
            runCatching { val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1); while (get(Calendar.DAY_OF_WEEK).let { it == Calendar.SATURDAY || it == Calendar.SUNDAY }) add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 8); set(Calendar.MINUTE, 0) }
                val at = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(c.time)
                val f = File(dir(ctx), "tl_" + safe(s.tid))
                kept(f, 14 * DAY, { StopData.transitousTimes(it, 0L).second.isNotEmpty() }) { get("$TRANSIT/stoptimes?n=120&stopId=" + enc(s.tid) + "&time=" + enc(at)) }?.let { add(StopData.transitousTimes(it, 0L).second) } }
            launch(Dispatchers.IO) { while (true) { delay(if (moving) 30_000L else 240_000L); MapSeen.wait(); read() } }
        }
        // the rail network and the ferries are on the phone already
        if (s.kind != "bus") part {
            val rl = if (s.kind == "ferry") Ferries.lines().filter { l -> l.dirs.any { d -> d.stops.any { Tekulas.m(s.lat, s.lon, it.lat, it.lon) < 260 } } }
                else IstRail.stationNear(s.lat, s.lon, 130.0)?.lines.orEmpty().filter { it.kind != "metrobus" }
            add(rl.map { MLine(if (s.kind == "ferry") "f" else "r", it.id, it.ref.ifBlank { if (s.kind == "ferry") "•" else it.name.take(8) }, it.name, it.kind, it.color, operator = it.operator) }.distinctBy { it.short + it.name })
        }
        // the map's own lines, where the others said nothing, and for İstanbul's and Tekirdağ's dolmuş lines and trams
        part {
            var waited = 0; while (waited < 8 && synchronized(lock) { lines.isEmpty() && open > 2 }) { delay(500); waited++ }
            if (s.tid.isNotEmpty() && !ist && synchronized(lock) { lines.isNotEmpty() }) return@part
            val r = if (s.kind == "bus" || s.kind == "tram") 40 else 130
            val q = "[out:json][timeout:25];nwr(around:$r,${s.lat},${s.lon})[~\"^(highway|public_transport|railway|amenity)$\"~\"^(bus_stop|platform|stop_position|tram_stop|station|halt|ferry_terminal)$\"]->.a;" +
                "(rel(bn.a)[type=route][route~\"^(bus|minibus|trolleybus|tram|share_taxi|subway|light_rail|train|monorail|ferry|funicular)$\"];rel(bw.a)[type=route][route~\"^(bus|minibus|trolleybus|tram|share_taxi|ferry)$\"];);out tags;"
            kept(File(dir(ctx), "ol_" + safe(s.key)), 14 * DAY, { org.json.JSONObject(it).has("elements") }) { Overpass.query(q, 25_000) }?.let { add(StopData.osmLines(it)) }
        }
        synchronized(lock) { open-- }; push()
    }

    // ---------------------------------------------------------------- a line

    private val shapes = ConcurrentHashMap<String, List<LineWay>>()
    private fun way(d: Tekulas.TDir, kind: String) = LineWay(d.label.ifBlank { StopData.nice(d.stops.firstOrNull()?.name.orEmpty()) + " → " + StopData.nice(d.stops.lastOrNull()?.name.orEmpty()) }, d.stops.map { MStop(StopData.nice(it.name), it.lat, it.lon, kind) }, d.path)
    private fun full(l: List<LineWay>) = l.filter { it.stops.size > 1 || it.path.size > 1 }

    /** The whole line both ways, the way that stops at [s] first; empty when it cannot be had. */
    suspend fun ways(ctx: Context, l: MLine, s: MStop): List<LineWay> = withContext(Dispatchers.IO) {
        val k = l.src + l.id + (if (l.src == "m") l.name else "")
        val all = shapes[k] ?: runCatching { when (l.src) {
            "t" -> tek(ctx, l)?.let { Tekulas.route(it) }?.let { full(listOf(way(it.go, "bus"), way(it.back, "bus"))) }
            "r", "f" -> (IstRail.byId(l.id) ?: Ferries.lines().firstOrNull { it.id == l.id })?.let { r -> full(r.dirs.map { way(it, if (l.src == "f") "ferry" else "rail") }) }
            "m" -> StopData.transitousTrip(get("$TRANSIT/trip?tripId=" + enc(l.trip)))?.let { listOf(it) }
            "o" -> osm(ctx, l.id)?.let { listOf(it) }
            // İETT has no way for some of its lines: the timetables' trip of it that calls here
            else -> iett(ctx, l).ifEmpty { val t = l.trip.ifBlank { if (s.tid.isEmpty()) "" else StopData.transitousTimes(get("$TRANSIT/stoptimes?n=150&stopId=" + enc(s.tid)), 0L).second.firstOrNull { it.src == "i" && it.short.equals(l.short, true) }?.trip.orEmpty() }
                (if (t.isBlank()) emptyList() else listOfNotNull(StopData.transitousTrip(get("$TRANSIT/trip?tripId=" + enc(t))))).ifEmpty { mapped(ctx, l, s) } }
        } }.getOrNull().orEmpty().also { if (it.isNotEmpty()) { if (shapes.size > 40) shapes.clear(); shapes[k] = it } }
        fun off(w: LineWay) = w.stops.minOfOrNull { StopData.m(s.lat, s.lon, it.lat, it.lon) } ?: 1e9
        // İETT drives a line in several ways: for each direction the one that comes by here, the longest of them
        val best = if (l.src != "i") all else all.groupBy { it.label.substringBefore('|') }.values.mapNotNull { v -> v.filter { off(it) < 90 }.maxByOrNull { it.stops.size } ?: v.maxByOrNull { it.stops.size } }
            .map { LineWay(it.label.substringAfter('|'), it.stops, it.path) }
        // the direction one can still get on for: not the one that ends here
        best.sortedBy { w -> val d = off(w); val last = w.stops.lastOrNull()?.let { StopData.m(s.lat, s.lon, it.lat, it.lon) < 60 } == true; d + (if (last) 40 else 0) }
    }

    /** İETT's line with the streets it drives, from its own line page; the open service's stops stand in when the page does not answer. A way's label starts with its direction and a bar. */
    private suspend fun iett(ctx: Context, l: MLine): List<LineWay> {
        val f = File(dir(ctx), "iw_" + safe(l.id))
        if (f.exists() && System.currentTimeMillis() - f.lastModified() < 14 * DAY) runCatching { StopData.wayFrom(Kept.read(f)!!) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }
        val got = runCatching {
            val codes = StopData.iettWays(get("$IETT/tr/RouteStation/GetAllRoute?rcode=" + enc(l.id))).take(8)
            coroutineScope { codes.map { k -> async(Dispatchers.IO) { runCatching { StopData.iettWay(get("$IETT/tr/RouteStation/GetRoutePinV2?q=" + enc(k)))?.let { LineWay((if (k.contains("_G_")) "G|" else "D|") + it.label, it.stops, it.path) } }.getOrNull() } }.awaitAll().filterNotNull() }
        }.getOrDefault(emptyList())
        if (got.isNotEmpty()) { Kept.write(f, StopData.wayJson(got)); return got }
        if (f.exists()) runCatching { StopData.wayFrom(Kept.read(f)!!) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }
        Iett.init(ctx); val il = Iett.ILine(l.id, l.name); val r = Iett.roads(il) ?: Iett.route(il) ?: return emptyList()
        return full(listOf(way(r.go, "bus"), way(r.back, "bus"))).mapIndexed { i, w -> LineWay((if (i == 0) "G|" else "D|") + w.label, w.stops, w.path) }
    }

    /** The same line as the map has it, near the stop. */
    private fun mapped(ctx: Context, l: MLine, s: MStop): List<LineWay> {
        val ref = l.short.replace(Regex("[^\\p{L}\\p{N}/ -]"), "")
        val t = kept(File(dir(ctx), "oi_" + safe(l.short)), 14 * DAY, { org.json.JSONObject(it).has("elements") }) { Overpass.query("[out:json][timeout:25];rel(around:400,${s.lat},${s.lon})[type=route][route~\"^(bus|minibus)$\"][ref=\"$ref\"];out tags 2;", 25_000) } ?: return emptyList()
        return StopData.osmLines(t).mapNotNull { osm(ctx, it.id) }.map { LineWay(it.label + "|" + it.label, it.stops, it.path) }
    }
    private fun osm(ctx: Context, id: String): LineWay? = kept(File(dir(ctx), "ow_$id"), 14 * DAY, { StopData.osmWay(it) != null }) { Overpass.query("[out:json][timeout:60];rel($id)->.r;.r out geom;node(r.r)[name];out tags qt;way(r.r)[name][public_transport];out tags qt;", 45_000) }?.let { StopData.osmWay(it) }

    private suspend fun tek(ctx: Context, l: MLine): Tekulas.TLine? { Tekulas.init(ctx); return Tekulas.lines().firstOrNull { it.id.toString() == l.id } }

    /** How the last ask for the line's vehicles went, and who was asked. */
    suspend fun liveState(ctx: Context, l: MLine): Pair<LiveFeed.State?, String> = when (l.src) {
        "t" -> tek(ctx, l)?.let { Tekulas.detail(it) }?.code?.let { Tekulas.feed.state(it) } to "Tekulaş"
        "i" -> Iett.feed.state(l.id) to "İETT"
        else -> null to ""
    }
    /** Where a line's vehicles were last told to be (LiveAge says which are live); null where nobody says. */
    suspend fun vehicles(ctx: Context, l: MLine): List<Tekulas.Vehicle>? = when (l.src) {
        "t" -> tek(ctx, l)?.let { Tekulas.detail(it) }?.code?.let { Tekulas.live(it) }
        "i" -> { Iett.init(ctx); Iett.live(Iett.ILine(l.id, l.name)) }
        else -> null
    }
}
