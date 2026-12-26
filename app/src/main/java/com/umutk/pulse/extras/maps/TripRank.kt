package com.umutk.pulse.extras.maps

/**
 * What counts when ways by public transport are compared: the lines ridden ([lines], the same key for the same way at another time), when leaving was [asked],
 * the moments of leaving and arriving (walks included), the seconds walked in all and in the longest stretch, and how many vehicles are taken, [rails] of them
 * off the road.
 */
internal class TripFacts(val lines: String, val asked: Long, val leaves: Long, val arrives: Long, val walk: Int, val longest: Int, val rides: Int, val rails: Int) {
    val takes: Long get() = (arrives - leaves) / 1000
    val wait: Long get() = ((leaves - asked) / 1000).coerceAtLeast(0)
}

/** The order ways are offered in: by the effort they ask, not by the clock alone. */
internal object TripRank {
    /** As far as one walks without a second thought (each stretch), and a little over for the lights on the way. */
    const val WALK = 600; private const val OVER = 120
    fun near(f: TripFacts) = f.longest <= WALK + OVER

    /**
     * Seconds, as they feel: the wait before setting off and the way itself; trains a little shorter than buses (they do not stand in traffic); every minute
     * walked counts twice, one past the ten minutes of a stretch four times; every change four minutes.
     */
    fun effort(f: TripFacts): Double {
        val road = if (f.rides == 0) 1.0 else 1.0 - .15 * f.rails / f.rides
        return f.wait + f.takes * road + f.walk + maxOf(0, f.longest - WALK) * 2.0 + maxOf(0, f.rides - 1) * 240.0
    }

    /** Whether [b] has nothing over [a]: later, longer, further to walk and no fewer changes (with as many changes only when it is clearly so). */
    fun worse(b: TripFacts, a: TripFacts): Boolean {
        if (b.arrives <= a.arrives || b.takes <= a.takes || b.walk <= a.walk || b.rides < a.rides) return false
        return b.rides > a.rides || b.takes - a.takes >= 300 && b.walk - a.walk >= 180
    }

    /**
     * The ways worth offering, the easiest first: none that is worse in everything than another, none that takes far longer than the quickest, one with a long walk
     * only when no other is left (or the others are out of all measure), the same lines at most twice. The first to arrive, the one with the fewest changes and the one
     * with the least walking are always among them.
     */
    fun <T> pick(all: List<T>, most: Int = 10, facts: (T) -> TripFacts): List<T> {
        if (all.size < 2) return all
        val every = all.map { it to facts(it) }
        val near = every.filter { near(it.second) }
        fun first(l: List<Pair<T, TripFacts>>) = l.minOf { it.second.wait + it.second.takes }
        val fit = if (near.isEmpty()) every else if (near.size < every.size && first(near) > first(every) * 2 + 1800) near + every.filter { !near(it.second) }.sortedBy { effort(it.second) }.take(1) else near
        val quick = fit.minOf { it.second.takes }; val there = fit.minOf { it.second.wait + it.second.takes }
        // (nor one that only sets off hours after the first has arrived)
        val sane = fit.filter { (_, f) -> f.takes <= quick * 1.8 + 600 && f.rides <= 4 && f.wait + f.takes <= there + 7200 }.ifEmpty { fit }
        val good = sane.filter { b -> sane.none { a -> a !== b && worse(b.second, a.second) } }.sortedBy { effort(it.second) }
        val seen = HashMap<String, Int>()
        val list = good.filter { (_, f) -> val n = seen[f.lines] ?: 0; seen[f.lines] = n + 1; n < 2 }
        val must = marks(list.map { it.second }).withIndex().filter { it.value.isNotEmpty() }.map { it.index }.toSet()
        val rest = list.indices.filter { it !in must }.take((most - must.size).coerceAtLeast(0))
        return (must + rest).sorted().map { list[it].first }
    }

    /** What each way of a list is the best at: "fast", "direct", "walk"; nothing for a list where they do not differ. */
    fun marks(l: List<TripFacts>): List<Set<String>> {
        val out = List(l.size) { LinkedHashSet<String>() }; if (l.size < 2) return out
        fun best(name: String, v: (TripFacts) -> Long) { val lo = l.minOf(v); if (l.maxOf(v) > lo) out[l.indices.filter { v(l[it]) == lo }.minByOrNull { effort(l[it]) }!!] += name }
        best("fast") { it.wait + it.takes }; best("direct") { it.rides.toLong() }; best("walk") { it.walk / 60L }
        return out
    }
}
