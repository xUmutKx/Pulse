package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** A thing to do in the town: a parcel to carry, coins to pick up, or a place to get to. Runs on the drawing thread; the screen reads it with each tick. */
internal class StreetQuest {
    companion object {
        const val NONE = 0; const val PARCEL = 1; const val COINS = 2; const val PLACE = 3
        private val SPARKS = intArrayOf(0xFF4D5A, 0xFFD23F, 0x3FD0FF, 0x7CFF6B, 0xD67BFF, 0xFFFFFF)
        fun coin(): SMesh = SMesh().apply { ball(0f, 0f, 0f, .36f, .07f, .36f, 0xFFC928, K.GLOW, 14, 6); ball(0f, 0f, 0f, .15f, .09f, .22f, 0xFFF0A0, K.GLOW, 8, 5) }
        /** The column of light over where one has to be, seen over the roofs. */
        fun beacon(): SMesh = SMesh().apply {
            post(0f, 0f, .14f, 2.6f, 70f, 0x49E3FF, K.GLOW, 6)
            ball(0f, 0f, 2.3f, .45f, .45f, .6f, 0x49E3FF, K.GLOW, 8, 5)
            for (i in 0 until 12) { val a = i * PI.toFloat() / 6; box(cos(a) * 1.5f, sin(a) * 1.5f, .3f, .3f, .02f, .12f, 0x49E3FF, K.GLOW) }
        }
        fun balloon(i: Int): SMesh = SMesh().apply {
            val c = SPARKS[i % 5]
            ball(0f, 0f, 8f, 4.2f, 4.2f, 5f, c, K.FLAT, 16, 10)
            ball(0f, 0f, 8f, 4.26f, 4.26f, 1.1f, 0xF4F2EC, K.FLAT, 16, 4)
            for (e in floatArrayOf(-.7f, .7f)) for (f in floatArrayOf(-.7f, .7f)) limb(e, f, 1f, e * 2.2f, f * 2.2f, 4.4f, .03f, .03f, .03f, .03f, 4, 0x3A3F45, K.FLAT, false)
            box(0f, 0f, 1.6f, 1.6f, 0f, 1.1f, 0x7A5230, K.WOOD)
        }
        fun spark(i: Int): SMesh = SMesh().apply { ball(0f, 0f, 0f, .55f, .55f, .55f, SPARKS[i % SPARKS.size], K.GLOW, 6, 4) }
        const val SPARK_KINDS = 6
    }

    @Volatile var kind = NONE; private set
    @Volatile var money = 0
    @Volatile var tx = 0f; private set
    @Volatile var ty = 0f; private set
    @Volatile var name = ""; private set
    @Volatile var left = 0f; private set
    @Volatile var coins: List<FloatArray> = emptyList(); private set
    /** Goes up with every coin and every finished job: the screen buzzes and saves when it changes. */
    @Volatile var won = 0; private set
    @Volatile var far = 0f; private set
    private val rnd = Random(System.nanoTime())

    fun stop() { kind = NONE; coins = emptyList(); name = "" }

    /** A point on a street between [near] and [max] metres off, or null when there is none. */
    private fun spot(w: SWorld, x: Float, y: Float, near: Float, max: Float): FloatArray? {
        val roads = w.roads; if (roads.isEmpty()) return null
        repeat(600) {
            val r = roads[rnd.nextInt(roads.size)]
            val n = r.p.size / 2; if (n < 2) return@repeat
            val i = rnd.nextInt(n - 1); val t = rnd.nextFloat()
            val px = r.p[i * 2] + (r.p[i * 2 + 2] - r.p[i * 2]) * t
            val py = r.p[i * 2 + 1] + (r.p[i * 2 + 3] - r.p[i * 2 + 1]) * t
            val d = hypot(px - x, py - y)
            if (d in near..max && w.free(px, py)) return floatArrayOf(px, py)
        }
        return null
    }

    fun begin(what: Int, w: SWorld, x: Float, y: Float) {
        stop()
        when (what) {
            PARCEL -> { val p = spot(w, x, y, 130f, 420f) ?: spot(w, x, y, 40f, 420f) ?: return; aim(p[0], p[1], x, y); kind = PARCEL }
            COINS -> {
                val l = ArrayList<FloatArray>()
                repeat(60) { if (l.size < 12) spot(w, x, y, 12f, 110f)?.let { p -> if (l.none { hypot(it[0] - p[0], it[1] - p[1]) < 8f }) l += p } }
                if (l.isEmpty()) return
                coins = l; left = 90f; kind = COINS
            }
            PLACE -> {
                val d = w.doors.filter { it.name.isNotBlank() && hypot(it.x - x, it.y - y) in 60f..450f }.randomOrNull(rnd) ?: return begin(PARCEL, w, x, y)
                aim(d.x, d.y, x, y); name = d.name; kind = PLACE
            }
        }
    }

    private fun aim(px: Float, py: Float, x: Float, y: Float) { tx = px; ty = py; far = hypot(px - x, py - y); left = far / 3f + 25f }

    fun step(dt: Float, x: Float, y: Float, driving: Boolean) {
        if (kind == NONE) return
        left = (left - dt).coerceAtLeast(0f)
        if (kind == COINS) {
            val reach = if (driving) 3.2f else 1.6f
            val rest = coins.filter { hypot(it[0] - x, it[1] - y) > reach }
            if (rest.size != coins.size) {
                money += (coins.size - rest.size) * 5; coins = rest; won++
                if (rest.isEmpty()) { money += if (left > 0f) 50 else 10; kind = NONE }
            }
        } else {
            far = hypot(tx - x, ty - y)
            if (far < if (driving) 7f else 4f) { money += if (left > 0f) 100 else 40; won++; stop() }
        }
    }
}
