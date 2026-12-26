package com.umutk.pulse.extras.maps

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/** What differs from land to land: who wears a headscarf, skins and hair, and how the town's buses are painted. Set from the place one stands at. */
internal object StreetCulture {
    enum class Land { TURKEY, ARAB, BRITAIN, FRANCE, GERMAN, ITALY, IBERIA, NORTH, JAPAN, EASTASIA, INDIA, AFRICA, AMERICA, LATIN, OTHER }
    @Volatile var land = Land.OTHER; private set
    @Volatile private var lat = 0.0; @Volatile private var lon = 0.0
    private fun near(a: Double, o: Double, r: Double) = abs(lat - a) < r && abs(lon - o) < r * 1.5

    fun at(la: Double, lo: Double) { lat = la; lon = lo
        land = when { la in 35.8..42.2 && lo in 25.9..44.8 -> Land.TURKEY
            la in 49.8..60.9 && lo in -10.7..1.8 -> Land.BRITAIN
            la in 24.0..45.6 && lo in 128.0..146.0 && !(la in 33.0..43.0 && lo < 129.7) -> Land.JAPAN
            la in 12.0..37.5 && lo in 34.0..63.5 || la in 19.0..37.4 && lo in -13.0..34.0 && !(la > 35.9 && lo in -7.6..-1.0) && !(la > 34.5 && lo in 19.0..34.0) -> Land.ARAB
            la in 35.9..43.8 && lo in -9.6..-1.8 || la in 36.0..42.4 && lo in -1.8..3.4 -> Land.IBERIA
            la in 36.5..47.0 && lo in 6.7..18.6 && la < 46.4 -> Land.ITALY
            la in 42.3..51.1 && lo in -5.2..7.6 -> Land.FRANCE
            la in 46.3..55.0 && lo in 5.9..17.2 -> Land.GERMAN
            la in 54.5..71.5 && lo in 4.0..31.6 -> Land.NORTH
            la in 5.0..36.0 && lo in 66.0..92.5 -> Land.INDIA
            la in -11.0..54.0 && lo in 92.5..146.0 -> Land.EASTASIA
            la in -35.0..19.0 && lo in -18.0..51.5 -> Land.AFRICA
            la in 24.5..72.0 && lo in -170.0..-52.0 -> Land.AMERICA
            la in -56.0..24.5 && lo in -118.0..-34.0 -> Land.LATIN
            else -> Land.OTHER } }

    private val BARE = intArrayOf(3, 4, 6, 9, 11)
    /** What people are dressed for: 0 summer, 1 between, 2 winter. */ @Volatile var season = 1
    /** The looks for each season, women's and men's. */
    private val looks by lazy { Array(6) { q -> (StreetPeople.COUNT until StreetPeople.ALL).filter { n -> StreetPeople.woman(n) == (q < 3) && StreetPeople.season(n).let { it == q % 3 || it < 0 && q % 3 < 2 } }.toIntArray() } }
    /** The body for someone meant to be [who]; the same person ([seed]) always gets the same one. With [free] it may be any of the many looks of the season, else one the things of a trade fit on. One in a million wears a headscarf. */
    fun body(who: Int, seed: Int, free: Boolean = true): Int { val own = if (who != 5) who else if (StreetShapes.mix(seed, 71) % 1_000_000 == 0) return 5 else BARE[StreetShapes.mix(seed, 72) % BARE.size]
        if (!free || own == 7 || own >= StreetPeople.COUNT) return own; val t = season.let { s -> if (s == 2 && StreetShapes.mix(seed, 80) % 100 < 30) 0 else s }; val l = looks[t + (if (own in BARE) 0 else 3)]
        // some of the plain ones too; in winter three in ten go about as if it were summer
        return if (season < 2 && StreetShapes.mix(seed, 77) % 100 < 6) own else l[StreetShapes.mix(seed, 78) % l.size] }

    /** How tall someone is against the others. */
    fun tall(seed: Int, lady: Boolean): Float { val a = StreetShapes.mix(seed, 81) % 1000 / 1000f; val b = StreetShapes.mix(seed, 82) % 1000 / 1000f; return (if (lady) .885f else .94f) + .16f * (a + b) / 2 }

    /** How much darker the skin is (0 to 1) and the hair's own tone (0.05 near black, to 1 fair; 0 leaves it). */
    fun skin(seed: Int): Float { val h = StreetShapes.mix(seed, 73) % 100; val v = StreetShapes.mix(seed, 74) % 100 / 100f
        val dark = when (land) { Land.AFRICA -> 92; Land.INDIA -> 85; Land.BRITAIN, Land.FRANCE, Land.AMERICA -> 26; Land.LATIN -> 45; Land.ARAB -> 40; Land.GERMAN, Land.NORTH, Land.IBERIA, Land.ITALY -> 11; Land.TURKEY -> 8; else -> 5 }
        return if (h < dark) (if (land == Land.INDIA || land == Land.ARAB) .28f + .35f * v else .35f + .60f * v) else .10f * v }
    fun hair(seed: Int, skin: Float): Float { val v = StreetShapes.mix(seed, 75) % 100 / 100f
        val fair = when (land) { Land.NORTH -> 1f; Land.BRITAIN, Land.GERMAN, Land.AMERICA -> .85f; Land.FRANCE, Land.OTHER -> .7f; Land.TURKEY, Land.ITALY, Land.IBERIA, Land.LATIN -> .45f; else -> .12f }
        if (skin < .2f && StreetShapes.mix(seed, 79) % 100 < 9 + 26 * fair) return .72f + .28f * v; return if (skin > .25f) .05f + .10f * v else .05f + fair * v * v.coerceAtLeast(.35f) }
    /** What is on a shirt: 0 plain, 1 stripes, 2 checks, 3 a band over the chest, 4 pinstripes, 5 dots, 6 other shoulders, 7 a print. */
    fun shirt(seed: Int): Float { val h = StreetShapes.mix(seed, 76) % 24; return if (h < 8) h.toFloat() else 0f }

    /** The flag of the land in patches: x0, y0, x1, y1 (0 to 1) and the colour; none where it is not told apart. */
    fun flag(): List<FloatArray> { fun down(vararg c: Int): List<FloatArray> { return c.mapIndexed { i, q -> floatArrayOf(i / c.size.toFloat(), 0f, (i + 1f) / c.size, 1f, q.toFloat()) } }
        fun flat(vararg c: Int): List<FloatArray> { return c.mapIndexed { i, q -> floatArrayOf(0f, 1f - (i + 1f) / c.size, 1f, 1f - i / c.size.toFloat(), q.toFloat()) } }
        fun cross(bg: Int, a: Int, b: Int, x: Float): List<FloatArray> { return listOf(floatArrayOf(0f, 0f, 1f, 1f, bg.toFloat()), floatArrayOf(0f, .36f, 1f, .64f, a.toFloat()), floatArrayOf(x - .09f, 0f, x + .09f, 1f, a.toFloat()), floatArrayOf(0f, .42f, 1f, .58f, b.toFloat()), floatArrayOf(x - .055f, 0f, x + .055f, 1f, b.toFloat())) }
        return when (land) { Land.FRANCE -> down(0x21409A, 0xF4F4F2, 0xD0202E); Land.ITALY -> down(0x2F8A4A, 0xF4F4F2, 0xC8303A); Land.GERMAN -> if (lat > 47.8 && lon < 14.9) flat(0x17181A, 0xC8202A, 0xF2C020) else emptyList(); Land.BRITAIN -> if (lat < 55.0 && lon > -3.2) cross(0xF4F4F2, 0xC8202E, 0xC8202E, .5f) else emptyList()
            Land.IBERIA -> if (lon > -6.9) listOf(floatArrayOf(0f, 0f, 1f, 1f, 0xC0202A.toFloat()), floatArrayOf(0f, .25f, 1f, .75f, 0xF2BE1A.toFloat())) else emptyList(); Land.NORTH -> if (lon in 11.0..24.0 && lat < 69.0) cross(0x1F5FA8, 0xF2C81E, 0xF2C81E, .36f) else emptyList()
            else -> emptyList() } }

    // ---- buses: the body's colour, the second one, and how it is laid on (0 none, 1 the skirt, 2 a band under the windows, 3 the back slanting, 4 the roof's edge, 5 skirt and roof's edge)
    class Livery(val c: Int, val c2: Int, val how: Int)
    private val RED = Livery(0xB3141B, 0x8E1016, 1)
    private fun of(vararg l: Livery) = arrayOf(*l)
    private fun set(): Array<Livery> = when (land) {
        Land.TURKEY -> when { near(41.03, 28.95, .55) -> of(Livery(0xF0B81C, 0x2A2E33, 1), Livery(0xE8E9E6, 0xC8202A, 2), Livery(0x2F78B8, 0xE8E9E6, 3)); near(39.93, 32.85, .5) -> of(Livery(0xC0262C, 0xE8E9E6, 2), Livery(0x2F62A8, 0xE8E9E6, 2)); near(38.42, 27.14, .45) -> of(Livery(0xEDEEEA, 0x2C8FA8, 3), Livery(0xEDEEEA, 0xC8202A, 1))
            near(37.0, 35.32, .45) -> of(Livery(0x3E9A5C, 0xE8E9E6, 2)); near(40.98, 27.51, .4) -> of(Livery(0x2F6EB0, 0xE8E9E6, 2)); else -> of(Livery(0xE8E9E6, 0x3E9A5C, 1), Livery(0xE8E9E6, 0x2F6EB0, 3), Livery(0x3E9A5C, 0xE8E9E6, 2), Livery(0xE8E9E6, 0xD07A22, 2)) }
        Land.BRITAIN -> if (near(51.5, -.12, .3)) of(RED) else of(Livery(0x2A4C9A, 0xE8E9E6, 3), Livery(0xE6E2D0, 0x1F5A3C, 5), Livery(0x6A2A7A, 0xE8E9E6, 2), Livery(0xF0B81C, 0x24272B, 1))
        Land.FRANCE -> if (near(48.86, 2.35, .35)) of(Livery(0xEDEFEC, 0x64B8A2, 5), Livery(0xEDEFEC, 0x64B8A2, 1), Livery(0x5FB39E, 0xEDEFEC, 2)) else of(Livery(0xEDEFEC, 0xC8303A, 3), Livery(0xEDEFEC, 0x2F6EB0, 1), Livery(0xD9DBDC, 0x7AAE3C, 2))
        Land.GERMAN -> if (near(52.52, 13.4, .35)) of(Livery(0xF2C417, 0x3A3D42, 1), Livery(0xF2C417, 0xF2C417, 0)) else of(Livery(0xEDEFEC, 0xC41E28, 1), Livery(0x2F5FA8, 0xEDEFEC, 2), Livery(0xC41E28, 0xEDEFEC, 4))
        Land.ITALY -> of(Livery(0xA42A34, 0xC9CBCB, 5), Livery(0xE07A1E, 0xEDEFEC, 2), Livery(0xD8DADA, 0x2F6EB0, 1)); Land.IBERIA -> if (near(40.42, -3.7, .4)) of(Livery(0x2A5FB0, 0xEDEFEC, 2), Livery(0x2A5FB0, 0x7FB0DC, 3)) else of(Livery(0xC8202A, 0xEDEFEC, 5), Livery(0xEDEFEC, 0xC8202A, 1))
        Land.JAPAN -> of(Livery(0xEFE8CF, 0x2F8A5A, 5), Livery(0xE6EEF0, 0x3A78B8, 2), Livery(0xEFE8CF, 0xC0392B, 2), Livery(0xA8D05A, 0xEDEFEC, 1)); Land.EASTASIA -> of(Livery(0x2F9A5A, 0xEDEFEC, 2), Livery(0x2A62B8, 0xEDEFEC, 5), Livery(0xD0342C, 0xF0D060, 2)); Land.INDIA -> of(Livery(0xC03A2A, 0xF0E0B0, 5), Livery(0x2F9A5A, 0xF0E0B0, 5), Livery(0x2F6EB0, 0xEDEFEC, 2))
        Land.NORTH -> of(Livery(0x2A62B0, 0xEDEFEC, 0), Livery(0xC41E28, 0xEDEFEC, 4), Livery(0x3FA05A, 0xEDEFEC, 1)); Land.AMERICA -> of(Livery(0xEDEFEC, 0x2A5FB0, 2), Livery(0xEDEFEC, 0xC8202A, 5), Livery(0xE8842A, 0xEDEFEC, 4)); Land.LATIN -> of(Livery(0xD0342C, 0xF0C030, 5), Livery(0x2F9A5A, 0xF0C030, 3), Livery(0xEDEFEC, 0x2F6EB0, 5)); Land.ARAB -> of(Livery(0xC41E28, 0xEDEFEC, 5), Livery(0xEDEFEC, 0x2F9A8A, 1)); Land.AFRICA -> of(Livery(0xEDEFEC, 0xD07A22, 5), Livery(0x2F6EB0, 0xF0C030, 2))
        else -> of(Livery(0xE8E9E6, 0x3E9A5C, 1), Livery(0xE8E9E6, 0x2F6EB0, 3), Livery(0xC8202A, 0xEDEFEC, 5)) }
    fun livery(c: SCar): Livery? { if (c.tag == "police") return Livery(0xF2F4F6, 0x1F3F8A, 1); if (c.type != StreetShapes.BUS || c.tag == "coach") return null; val s = set(); return s[Math.floorMod(c.board * 7 + c.plate.hashCode() / 16, s.size)] }
    /** Two storeys: nearly every bus in London, some elsewhere in Britain and round Hong Kong and Singapore. */
    fun double(c: SCar): Boolean { if (c.type != StreetShapes.BUS || c.tag == "coach") return false; val h = Math.floorMod(c.plate.hashCode() / 32 + c.board, 10); return when { land == Land.BRITAIN -> h < if (near(51.5, -.12, .3)) 9 else 4; near(22.3, 114.17, .3) || near(1.33, 103.85, .3) -> h < 7; near(52.52, 13.4, .35) -> h < 3; else -> false } }

    /** The upper storey, standing on the plain bus. */
    fun upper(near: Boolean): SMesh = SMesh(1 shl 10).apply { val n = if (near) 48 else 24
        fun x(i: Int, q: Float): Float { val c = cos(i * 6.2831855f / n); return 1.25f * q * sign(c) * abs(c).pow(.28f) }
        fun y(i: Int, q: Float): Float { val v = sin(i * 6.2831855f / n); return (5.72f - 1.25f + 1.25f * q) * sign(v) * abs(v).pow(.10f) }
        fun band(z0: Float, z1: Float, s0: Float, s1: Float, c: Int, k: Float) { for (i in 0 until n) quad(x(i, s0), y(i, s0), z0, x(i + 1, s0), y(i + 1, s0), z0, x(i + 1, s1), y(i + 1, s1), z1, x(i, s1), y(i, s1), z1, c, k) }
        band(2.80f, 3.22f, .985f, 1f, 0xFFFFFF, K.PAINT); band(3.22f, 3.90f, .997f, .985f, 0x141A1F, K.GLASS); band(3.90f, 4.12f, .987f, .965f, 0xFFFFFF, K.PAINT); band(4.12f, 4.24f, .965f, .90f, 0xFFFFFF, K.PAINT); box(0f, 0f, 2.24f, 11.1f, 4.2f, 4.25f, 0xFFFFFF, K.PAINT)
        // the posts between its windows, and the two of its front
        val ink = 0x17191C; for (sd in floatArrayOf(-1f, 1f)) { var y = -4.9f; while (y < 5.2f) { quad(sd * 1.256f, y, 3.2f, sd * 1.256f, y + .09f, 3.2f, sd * 1.24f, y + .09f, 3.92f, sd * 1.24f, y, 3.92f, ink); y += 1.42f }; if (near) quad(sd * 1.254f, -5.2f, 3.70f, sd * 1.254f, 5.2f, 3.70f, sd * 1.253f, 5.2f, 3.715f, sd * 1.253f, -5.2f, 3.715f, 0x3A3E43) }
        quad(-.04f, 5.735f, 3.2f, .04f, 5.735f, 3.2f, .04f, 5.68f, 3.92f, -.04f, 5.68f, 3.92f, ink) }
}

/** The look of a shop's rooms apart from what it sells: floor, walls, lamps. The window shows the same room one walks into. */
internal object StreetMoods {
    private val EAT = arrayOf("wood brick pend", "chek green pend", "herr cream many", "conc grey neon", "ston white ring", "dark wine chan", "tile blue lant", "oak white spot", "wood yell pend", "chek red neon", "dark dark many", "carp gold chan", "herr green spot", "conc brick many", "tile pink ring", "oak wood lant", "ston warm pend", "wood blue many", "dark wood pend", "chek white strip")
    private val SELL = arrayOf("oak white spot", "conc grey strip", "ston cream ring", "herr white pend", "dark dark spot", "carp blue spot", "tile white strip", "wood warm spot", "conc brick pend", "chek pink ring", "ston gold chan", "oak green pend", "carp wine many", "herr grey neon", "wood wood lant", "tile yell strip", "conc dark neon", "ston white chan", "oak blue ring", "dark red spot")
    private val KEEP = setOf("super", "sofa", "cars", "gym", "bowl", "white", "arcade", "cinema", "garden", "beds", "butcher", "fish", "tyres", "parts")
    fun dress(t: STrade, seed: Int): STrade { val h = StreetShapes.mix(seed, 501); if (h % 5 == 0 || t.id in KEEP || t.kind == "pharmacy") return t; val l = if (t.kind == "cafe" || t.kind == "restaurant") EAT else SELL
        return STrade(t.id, t.en, t.tr, t.icon, t.kind, l[h / 5 % l.size], t.till, t.back, t.side, t.mid, t.win).also { it.n = t.n } }
    /** For the window's shader: the wall's colour in the upper five bits of each byte; below them the lamps, the floor and what the wall is covered with. */
    fun code(t: STrade, seed: Int): Int { val w = ShopFit.wall(t).first
        val lamp = when (t.lamp) { "strip" -> 0; "pend" -> 1; "spot" -> 2; "ring" -> 3; "neon" -> 4; "chan" -> 5; "lant" -> 6; else -> 7 }
        val floor = when (t.floor) { "wood", "oak" -> 0; "chek" -> 1; "ston" -> 2; "dark" -> 3; "conc", "rubb" -> 4; "tile" -> 5; "herr" -> 6; else -> 7 }
        val skin = when (t.wall) { "brick" -> 1; "wood" -> 2; "blue", "pink" -> if (seed % 2 == 0) 3 else 4; "green", "gold" -> 4; "red", "wine", "warm" -> 5; "grey", "dark" -> 6; else -> intArrayOf(0, 0, 3, 5)[seed and 3] }
        fun b(sh: Int, v: Int) = ((w shr sh and 0xF8) or v) shl sh
        return b(16, lamp) or b(8, floor) or b(0, skin) }
}
