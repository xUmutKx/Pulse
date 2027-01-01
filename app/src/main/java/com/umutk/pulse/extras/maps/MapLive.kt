package com.umutk.pulse.extras.maps

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

/**
 * What may be called "live". A bus is live only while its own last report is fresh; one that is not is still shown where it was last seen, with that time.
 * Nothing here knows Android, so it is tested on its own (LiveAgeTest).
 */
object LiveAge {
    /** A report older than this is no longer live (the operators send one about every half minute). */
    const val LIVE = 120_000L
    /** Fresh reports from one and the same place for this long: the bus stands. */
    const val STILL = 180_000L
    /** Buses the operator stopped telling of stay on the map, as last seen, for this long. */
    const val KEEP = 30 * 60_000L
    /** Nearer than this is the same place (a standing bus drifts by a few metres). */
    const val SPOT = 15.0

    enum class Is { LIVE, STILL, OLD }

    /** How old what we know of [v] is. Not only by its own time: a time that has not gone on since we first read it is at least that old, whatever it says. */
    fun age(v: Tekulas.Vehicle, now: Long): Long = when {
        v.at > 0 && v.sure -> maxOf(now - v.at, now - v.told, 0L)
        // no time of its own, or one whose clock is not proven yet: only a move we saw ourselves counts
        v.moved > 0 -> maxOf(now - v.moved, 0L)
        else -> Long.MAX_VALUE
    }
    fun of(v: Tekulas.Vehicle, now: Long): Is = when {
        age(v, now) > LIVE -> Is.OLD
        v.here > 0 && now - v.here >= STILL -> Is.STILL
        else -> Is.LIVE
    }
    fun old(v: Tekulas.Vehicle, now: Long) = of(v, now) == Is.OLD
    /** When [v] was last heard of (0: nobody knows). */
    fun seen(v: Tekulas.Vehicle): Long = if (v.at > 0 && v.sure) v.at else v.moved

    class Count(val live: Int, val still: Int, val old: Int, val last: Long)
    fun count(l: List<Tekulas.Vehicle>, now: Long): Count { val s = l.map { of(it, now) }
        return Count(s.count { it == Is.LIVE }, s.count { it == Is.STILL }, s.count { it == Is.OLD }, l.maxOfOrNull { seen(it) } ?: 0L) }

    private val TZ = TimeZone.getTimeZone("Europe/Istanbul")
    /** "14:05"; with the day in front when it was not today. */
    fun clock(t: Long, now: Long): String { fun f(p: String, x: Long) = SimpleDateFormat(p, Locale.US).apply { timeZone = TZ }.format(x)
        return if (f("yyyyMMdd", t) == f("yyyyMMdd", now)) f("HH:mm", t) else f("dd.MM HH:mm", t) }
}

/**
 * The time a bus reports. Tekulaş writes a Z behind it but has been seen to mean Turkey's clock by it as well as UTC, three hours apart. Taking whichever reading lies nearer to now
 * (as Pulse did) makes a bus last heard of three hours ago look new, so the reading has to be proven: a time that would lie ahead of now is Turkey's clock, one that goes on
 * with ours is UTC. What one bus proved is taken for the others too, until they prove otherwise. [local]: what is known already (true: Turkey's clock).
 */
class StampClock(@Volatile var local: Boolean? = null, private val fixed: Boolean = false) {
    private val own = HashMap<String, Boolean>()

    /** The report's time and whether its reading is proven; 0 when there is none. [was]: the bus's time in an earlier answer, as [utc] gave it. */
    @Synchronized fun read(plate: String, u: Long, was: Long, now: Long): Pair<Long, Boolean> {
        if (u <= 0) return 0L to false
        if (!fixed) {
            if (u > now + 10 * 60_000L) prove(plate, true)
            else if (was in 1 until u && now - u in -60_000L..LiveAge.LIVE) prove(plate, false)
        }
        val l = own[plate] ?: local
        val t = if (l == true) u - TURKEY else u
        // still ahead of now: a broken clock tells nothing
        return if (t > now + 5 * 60_000L) 0L to false else minOf(t, now) to (l != null)
    }
    /** A bus proves its own reading at once; what is taken for all turns round only when three buses in a row say the opposite (one bus with a wrong clock made every other one three hours old). */
    private fun prove(plate: String, l: Boolean) { if (plate.isNotBlank()) { if (own.size > 2000) own.clear(); own[plate] = l }
        if (local == null || local == l) { local = l; against.clear() } else { against += plate; if (against.size >= 3) { local = l; against.clear() } } }
    private val against = HashSet<String>()

    companion object {
        private const val TURKEY = 3 * 3600_000L
        /** The written date and time read as if it were UTC (an offset such as +03:00 behind it is honoured); 0 when it is none. */
        fun utc(s: String): Long = runCatching {
            val t = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC"); isLenient = false }.parse(s.trim().replace('T', ' ').take(19))!!.time
            val o = Regex("([+-])(\\d{2}):?(\\d{2})$").find(s.trim().drop(19)) ?: return@runCatching t
            val (g, h, m) = o.destructured; t - (h.toInt() * 60 + m.toInt()) * 60_000L * (if (g == "-") -1 else 1)
        }.getOrDefault(0L)
    }
}

/** A bus as an operator's answer tells it; [stamp]: its time as [StampClock.utc] read it, 0 without one. */
class LiveRaw(val plate: String, val lat: Double, val lon: Double, val heading: Float, val speed: Int, val stamp: Long, val known: Boolean)

/** Remembers each bus from answer to answer: since when it stands where it is and since when its time has not gone on. */
class LiveTrack(val clock: StampClock) {
    private class Was(val lat: Double, val lon: Double, val here: Long, val moved: Long, val stamp: Long, val told: Long, val asked: Long)
    private val was = HashMap<String, Was>()

    @Synchronized fun see(l: List<LiveRaw>, now: Long): List<Tekulas.Vehicle> = l.mapIndexed { i, r ->
        val key = r.plate.ifBlank { "#$i" }; val w = was[key]?.takeIf { r.plate.isNotBlank() }
        val same = w != null && Tekulas.m(w.lat, w.lon, r.lat, r.lon) < LiveAge.SPOT
        // not looked at for a while: it may have been round and back since, so the standing is counted anew
        val watched = w != null && now - w.asked < LiveAge.STILL
        val here = if (same && watched) w!!.here else now
        val moved = if (w == null) 0L else if (same) w.moved else now
        val told = if (w != null && r.stamp > 0 && r.stamp == w.stamp) w.told else now
        val (at, sure) = clock.read(r.plate, r.stamp, w?.stamp ?: 0L, now)
        if (was.size > 3000) was.clear()
        // the place is kept from where it first stood, so that a slow drift adds up to a move
        was[key] = Was(if (same) w!!.lat else r.lat, if (same) w!!.lon else r.lon, here, moved, r.stamp, told, now)
        Tekulas.Vehicle(r.plate, r.lat, r.lon, r.heading, r.speed, at, r.known, sure, told, here, moved)
    }
}

/** The operator said no: too many asks or a closed door ([code]), and maybe how long to wait ([wait] in ms, else 0). */
class LiveRefused(val code: Int, val wait: Long) : java.io.IOException("HTTP $code")
/** An answer that is none (no list of buses in it). */
class LiveOdd : Exception()

/** How long an operator is left alone after it failed: longer each time in a row, forgotten at the first good answer. */
class LivePause(private val first: Long, private val most: Long) {
    var until = 0L; private set
    private var row = 0
    fun failed(now: Long, asked: Long = 0L) { val w = minOf(most, first shl minOf(row, 12)); row++; until = now + maxOf(w, minOf(asked, 3600_000L)) }
    fun fine() { row = 0; until = 0L }
    fun on(now: Long) = now < until
}

/** At most [most] asks in any minute; what nobody waits for ([aside]) leaves a quarter of them to the line that is open. */
class LiveBudget(private val most: Int) {
    private val asked = ArrayDeque<Long>()
    @Synchronized fun take(now: Long, aside: Boolean): Boolean {
        while (asked.isNotEmpty() && now - asked.first() >= 60_000L) asked.removeFirst()
        if (asked.size >= (if (aside) most * 3 / 4 else most)) return false
        asked.addLast(now); return true
    }
}

/**
 * The one door to an operator's live positions: every place that shows them (the open line, all buses, a stop, the route, the street) shares its answers, its minute's asks and its pauses.
 * A refusal is not asked round in another way: the operator is left alone for a while and the person is told so.
 */
class LiveFeed(private val share: Long, perMinute: Int, parallel: Int, private val time: () -> Long = System::currentTimeMillis) {
    enum class Why { FINE, REFUSED, DOWN, OFFLINE, ODD }
    /** How the last ask went; [again]: when it is tried next (0: at the next turn). */
    class State(val why: Why, val again: Long = 0L, val code: Int = 0)

    private val last = ConcurrentHashMap<String, List<Tekulas.Vehicle>>()
    private val goodAt = ConcurrentHashMap<String, Long>()
    /** Since when the operator tells of no bus on the line. */
    private val emptyAt = ConcurrentHashMap<String, Long>()
    private val states = ConcurrentHashMap<String, State>()
    private val locks = ConcurrentHashMap<String, Mutex>()
    private val gate = Semaphore(parallel)
    private val budget = LiveBudget(perMinute)
    private val refused = LivePause(30_000L, 600_000L); private val down = LivePause(5_000L, 120_000L)
    private val odd = ConcurrentHashMap<String, LivePause>()
    private var refusal = 0; private var failedAt = 0L

    /** The operator turned us away and is being left alone. */
    fun resting() = synchronized(refused) { refused.on(time()) }
    /** How the line's last ask went; null while it has never been asked. */
    fun state(code: String): State? {
        val now = time()
        synchronized(refused) { if (refused.on(now)) return State(Why.REFUSED, refused.until, refusal) }
        return states[code]
    }
    /** The buses last told of; when the operator has told of none for half an hour they are let go. */
    fun kept(code: String): List<Tekulas.Vehicle> = if (time() - (emptyAt[code] ?: Long.MAX_VALUE) > LiveAge.KEEP) emptyList() else last[code].orEmpty()

    /** The line's buses. [force]: the person pressed refresh, so only a refusal holds it back. [aside]: nobody waits for it. */
    suspend fun ask(code: String, force: Boolean = false, aside: Boolean = false, fetch: suspend (Long) -> List<Tekulas.Vehicle>): List<Tekulas.Vehicle> {
        fun fresh() = time() - (goodAt[code] ?: 0L) < if (force) 2_000L else share
        if (fresh()) return kept(code)
        return locks.getOrPut(code) { Mutex() }.withLock {
            if (fresh() || rests(code, force)) return@withLock kept(code)
            gate.withPermit {
                // the asks that waited in the queue while the operator refused one do not go out after it
                if (rests(code, force) || !budget.take(time(), aside)) return@withPermit
                val began = time()
                try {
                    val got = fetch(began); val now = time()
                    // no bus told of any more: the last ones stay as last seen and age by themselves
                    if (got.isNotEmpty()) { last[code] = got; emptyAt.remove(code) } else emptyAt.putIfAbsent(code, now)
                    goodAt[code] = now; states[code] = State(Why.FINE); odd.remove(code)
                    // an answer to an ask from before a refusal does not lift it
                    synchronized(refused) { if (began >= failedAt) { refused.fine(); down.fine() } }
                } catch (e: kotlinx.coroutines.CancellationException) { throw e
                } catch (e: Exception) { failed(code, e, began) }
            }
            kept(code)
        }
    }

    private fun rests(code: String, force: Boolean): Boolean { val now = time()
        return synchronized(refused) { refused.on(now) || !force && down.on(now) } || !force && odd[code]?.on(now) == true }

    private fun failed(code: String, e: Exception, began: Long) { val now = time()
        // several asks out at once and all turned away are one refusal, not a row of them
        fun LivePause.once(wait: Long = 0L) { if (began > failedAt || !on(now)) { failed(now, wait); failedAt = now } }
        states[code] = when (e) {
            is LiveRefused -> synchronized(refused) { refused.once(e.wait); refusal = e.code; State(Why.REFUSED, refused.until, e.code) }
            is LiveOdd -> odd.getOrPut(code) { LivePause(15_000L, 300_000L) }.let { it.failed(now); State(Why.ODD, it.until) }
            // the phone itself has no way out: nothing to spare the operator from
            is java.net.UnknownHostException, is java.net.NoRouteToHostException -> State(Why.OFFLINE)
            else -> synchronized(refused) { down.once(); State(Why.DOWN, down.until) }
        }
    }

    companion object {
        /** The body of an answer, or why there is none. */
        fun body(c: java.net.HttpURLConnection, now: Long = System.currentTimeMillis()): String {
            val k = c.responseCode
            val w = wait(c.getHeaderField("Retry-After"), now)
            if (k == 403 || k == 429 || k == 503 && w > 0) throw LiveRefused(k, w)
            if (k !in 200..299) throw java.io.IOException("HTTP $k")
            return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        /** Retry-After: seconds or a date, in ms from [now]. */
        fun wait(s: String?, now: Long): Long { val t = s?.trim().orEmpty(); if (t.isEmpty()) return 0L
            t.toLongOrNull()?.let { return it.coerceIn(0L, 3600L) * 1000 }
            return runCatching { SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).parse(t)!!.time - now }.getOrDefault(0L).coerceIn(0L, 3600_000L) }
    }
}
