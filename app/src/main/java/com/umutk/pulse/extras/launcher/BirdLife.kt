package com.umutk.pulse.extras.launcher

import kotlin.math.max
import kotlin.math.min

/** One young bird: how far it has grown (0 just hatched, 1 ready to fly) and how hungry it is (0 full, 1 starving; it only grows slower then, it never dies). */
internal class Chick(var grown: Float, var hunger: Float)

/**
 * The life of the desktop bird's family, worked out from the clock alone, so it goes on while the phone is off: a nest is built twig by twig, eggs are laid
 * and kept warm, the chicks hatch, are fed and grow, the young birds stay about for a while and leave, and the nest is mended for the next family.
 */
internal class NestState(
    var twigs: Float = 0f, var eggs: Float = 0f, var goal: Int = 3, var warm: Float = 0f, val chicks: ArrayList<Chick> = ArrayList(),
    var young: Int = 0, var youngAge: Float = 0f, var families: Int = 0, var rest: Float = 0f, var last: Long = 0L,
) {
    enum class Phase { BUILD, LAY, BROOD, FEED, YOUNG }

    val phase: Phase get() = when {
        young > 0 -> Phase.YOUNG
        chicks.isNotEmpty() -> Phase.FEED
        twigs < TWIGS -> Phase.BUILD
        eggs < goal -> Phase.LAY
        else -> Phase.BROOD
    }

    /** Brings the family to [now]. [pace] 1 is the quickest life (a family in about a day); a clock set back changes nothing. */
    fun advance(now: Long, pace: Float) {
        if (last == 0L || now < last) { last = now; return }
        var h = min((now - last) / 3_600_000f, 24f * 60)
        last = now
        while (h > 0f) {
            val d = min(h, .1f / pace.coerceAtLeast(.01f)); h -= d
            step(d, d * pace)
        }
    }

    /** One small piece of time: [real] hours by the clock, [life] hours of the family's life. */
    private fun step(real: Float, life: Float) {
        when (phase) {
            // the birds work on when nobody looks, slower than what is seen on the desktop
            Phase.BUILD -> { if (rest > 0f) rest = max(0f, rest - life) else twigs = min(TWIGS, twigs + life * 4f) }
            Phase.LAY -> eggs = min(goal.toFloat(), eggs + life * 1.4f)
            Phase.BROOD -> {
                warm = min(1f, warm + life / 5f)
                if (warm >= 1f) { repeat(goal) { chicks.add(Chick(0f, .5f)) }; eggs = 0f; warm = 0f }
            }
            Phase.FEED -> {
                chicks.forEachIndexed { i, c ->
                    // the parents never let them starve: left alone they stay a little hungry
                    c.hunger = if (c.hunger < .62f) min(.62f, c.hunger + real * (1.1f + i * .12f)) else c.hunger
                    c.grown = min(1f, c.grown + life / 11f * (1f - .55f * c.hunger))
                }
                if (chicks.all { it.grown >= 1f }) { young = chicks.size; youngAge = 0f; chicks.clear() }
            }
            Phase.YOUNG -> {
                youngAge += life / 7f
                if (youngAge >= 1f) { young = 0; youngAge = 0f; families++; twigs = TWIGS * .55f; rest = 1.5f; goal = 2 + (families * 7 + 1) % 3 }
            }
        }
    }

    fun addTwig() { if (phase == Phase.BUILD) { rest = 0f; twigs = min(TWIGS, twigs + 1f) } }

    /** The hungriest chick gets the food; its place in the nest, or -1 when there is none. */
    fun feed(): Int {
        val i = chicks.indices.maxByOrNull { chicks[it].hunger } ?: return -1
        chicks[i].hunger = max(0f, chicks[i].hunger - .6f); return i
    }
    fun hungry(): Float = chicks.maxOfOrNull { it.hunger } ?: 0f

    fun write(): String = listOf(twigs, eggs, goal, warm, chicks.joinToString(",") { "${it.grown}:${it.hunger}" }, young, youngAge, families, rest, last).joinToString("|")

    companion object {
        const val TWIGS = 12f
        fun read(s: String): NestState? = runCatching {
            val p = s.split('|'); if (p.size != 10) return null
            fun f(i: Int, hi: Float) = p[i].toFloat().also { require(!it.isNaN()) }.coerceIn(0f, hi)
            NestState(f(0, TWIGS), f(1, 6f), p[2].toInt().coerceIn(2, 4), f(3, 1f),
                ArrayList(p[4].split(',').filter { it.isNotEmpty() }.take(4).map { c -> Chick(c.substringBefore(':').toFloat().coerceIn(0f, 1f), c.substringAfter(':').toFloat().coerceIn(0f, 1f)) }),
                p[5].toInt().coerceIn(0, 4), f(6, 1f), p[7].toInt().coerceAtLeast(0), f(8, 10f), p[9].toLong())
        }.getOrNull()
    }
}
