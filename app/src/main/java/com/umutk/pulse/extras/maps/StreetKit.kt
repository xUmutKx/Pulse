package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** A corner of a room with its own directions: a runs along, e leads away from whoever looks at it. What is built in it stands against the far side and faces them. */
internal class SKit(val m: SMesh, val q: SWalls?, val ox: Float, val oy: Float, val ux: Float, val uy: Float, val z: Float = 0f, /** How round the round things are; less for rooms with very much in them. */ val fine: Float = 1f) {
    private fun few(n: Int) = if (fine >= 1f || n < 6) n else (n * fine).toInt().coerceAtLeast(5)
    val ix get() = -uy
    val iy get() = ux
    fun x(a: Float, e: Float) = ox + ux * a - uy * e
    fun y(a: Float, e: Float) = oy + uy * a + ux * e

    /** The same tools at another place, turned by quarters to the left. */
    fun at(a: Float, e: Float, turn: Int = 0, up: Float = 0f): SKit {
        val t = turn and 3
        val vx = when (t) { 0 -> ux; 1 -> -uy; 2 -> -ux; else -> uy }
        val vy = when (t) { 0 -> uy; 1 -> ux; 2 -> -uy; else -> -ux }
        return SKit(m, q, x(a, e), y(a, e), vx, vy, z + up, fine)
    }

    fun box(a: Float, e: Float, sa: Float, se: Float, z0: Float, z1: Float, c: Int, k: Float = 0f) = m.block(x(a, e), y(a, e), ux, uy, sa, se, z + z0, z + z1, c, k)
    fun stop(a: Float, e: Float, sa: Float, se: Float, high: Boolean = false) { val w = q ?: return; val from = w.n / 4; w.block(x(a, e), y(a, e), ux, uy, sa, se); if (high) (w.tall ?: java.util.BitSet().also { w.tall = it }).set(from, w.n / 4) }
    fun solid(a: Float, e: Float, sa: Float, se: Float, z0: Float, z1: Float, c: Int, k: Float = 0f) { box(a, e, sa, se, z0, z1, c, k); stop(a, e, sa, se, z1 > 1.2f) }

    /** One upright face from a0 to a1 at depth [e], looking at whoever stands before it. */
    /** Here somebody can play. */
    fun game(a: Float, e: Float) { (m.games ?: ArrayList<FloatArray>().also { m.games = it }) += floatArrayOf(x(a, e), y(a, e)) }
    /** A television's picture: whatever is on the air is shown there. */
    fun tube(a0: Float, a1: Float, e: Float, z0: Float, z1: Float) { val l = m.screens ?: ArrayList<FloatArray>().also { m.screens = it }; l += floatArrayOf(x(a0, e), y(a0, e), x(a1, e), y(a1, e), z + z0, z + z1) }
    fun face(a0: Float, a1: Float, e: Float, z0: Float, z1: Float, c: Int, k: Float = 0f) = m.wall(x(a0, e), y(a0, e), x(a1, e), y(a1, e), z + z0, z + z1, c, k, 0f, a1 - a0, 0f, z1 - z0)
    fun top(a0: Float, a1: Float, e0: Float, e1: Float, h: Float, c: Int, k: Float = 0f) = m.quad(x(a0, e0), y(a0, e0), z + h, x(a1, e0), y(a1, e0), z + h, x(a1, e1), y(a1, e1), z + h, x(a0, e1), y(a0, e1), z + h, c, k, 0f, 0f, a1 - a0, e1 - e0)

    /** A thing on a shelf: only the sides one sees. */
    fun item(a: Float, e: Float, sa: Float, se: Float, z0: Float, z1: Float, c: Int, k: Float = 0f) {
        val l = a - sa / 2; val r = a + sa / 2; val f = e - se / 2; val b = e + se / 2
        face(l, r, f, z0, z1, c, k)
        m.wall(x(r, f), y(r, f), x(r, b), y(r, b), z + z0, z + z1, c, k, 0f, se, 0f, z1 - z0)
        m.wall(x(l, b), y(l, b), x(l, f), y(l, f), z + z0, z + z1, c, k, 0f, se, 0f, z1 - z0)
        top(l, r, f, b, z1, c, k)
    }
    fun rod(a: Float, e: Float, z0: Float, r0: Float, z1: Float, r1: Float, c: Int, k: Float = 0f, n: Int = 6, lid: Boolean = true) = m.limb(x(a, e), y(a, e), z + z0, x(a, e), y(a, e), z + z1, r0, r0, r1, r1, few(n), c, k, lid)
    /** A bar between two points in the air. */
    fun bar(a0: Float, e0: Float, z0: Float, a1: Float, e1: Float, z1: Float, r: Float, c: Int, k: Float = 0f, n: Int = 5) = m.limb(x(a0, e0), y(a0, e0), z + z0, x(a1, e1), y(a1, e1), z + z1, r, r, r, r, n, c, k, false)
    fun ball(a: Float, e: Float, h: Float, r: Float, c: Int, k: Float = 0f, tall: Float = r, n: Int = 7, rows: Int = 4) = m.ball(x(a, e), y(a, e), z + h, r, r, tall, c, k, few(n), if (fine < 1f && rows > 3) max(3, (rows * fine).toInt()) else rows)
    /** A round thing standing up and looking at the one before it: a dial, a plate on the wall, a drum's door. */
    fun disc(a: Float, e: Float, h: Float, r: Float, c: Int, k: Float = 0f, n0: Int = 12) {
        val n = few(n0); val st = 2 * PI.toFloat() / n
        for (i in 0 until n) {
            val p = i * st; val s = p + st
            m.v(x(a, e), y(a, e), z + h, -ix, -iy, 0f, c, 0f, 0f, k)
            m.v(x(a + cos(p) * r, e), y(a + cos(p) * r, e), z + h + sin(p) * r, -ix, -iy, 0f, c, cos(p), sin(p), k)
            m.v(x(a + cos(s) * r, e), y(a + cos(s) * r, e), z + h + sin(s) * r, -ix, -iy, 0f, c, cos(s), sin(s), k)
        }
    }
    /** A ring lying down or, [up], standing across the view: tyres, hoops, simits. */
    fun ring(a: Float, e: Float, h: Float, r: Float, t: Float, c: Int, up: Boolean = false, n0: Int = 10, k: Float = 0f) {
        val n = few(n0); val st = 2 * PI.toFloat() / n
        for (i in 0 until n) for (j in 0 until 4) {
            fun p(i: Int, j: Int): FloatArray { val b = i * st; val g = j * PI.toFloat() / 2; val rr = r + cos(g) * t; val o = sin(g) * t; return if (up) floatArrayOf(a + cos(b) * rr, e + o, h + sin(b) * rr) else floatArrayOf(a + cos(b) * rr, e + sin(b) * rr, h + o) }
            val f = p(i, j); val g = p(i + 1, j); val s = p(i + 1, j + 1); val d = p(i, j + 1)
            val u = if (up) arrayOf(d, s, g, f) else arrayOf(f, g, s, d)
            m.quad(x(u[0][0], u[0][1]), y(u[0][0], u[0][1]), z + u[0][2], x(u[1][0], u[1][1]), y(u[1][0], u[1][1]), z + u[1][2], x(u[2][0], u[2][1]), y(u[2][0], u[2][1]), z + u[2][2], x(u[3][0], u[3][1]), y(u[3][0], u[3][1]), z + u[3][2], c, k)
        }
    }
    /** A whole model put here, its painted parts in [tint]; [size] makes it smaller. */
    fun model(o: SMesh, a: Float, e: Float, h: Float, tint: Int, size: Float = 1f) {
        val from = m.n; m.add(o); var i = from; val s = m.style; m.style = 255
        while (i < m.n) {
            val px = Float.fromBits(m.a[i]) * size; val py = Float.fromBits(m.a[i + 1]) * size
            m.a[i] = x(a + px, e + py).toRawBits(); m.a[i + 1] = y(a + px, e + py).toRawBits(); m.a[i + 2] = (z + h + Float.fromBits(m.a[i + 2]) * size).toRawBits()
            val n = m.a[i + 3]; val nx = (n shl 24 shr 24).toFloat(); val ny = (n shl 16 shr 24).toFloat()
            m.a[i + 3] = ((ux * nx - uy * ny).toInt() and 255) or (((uy * nx + ux * ny).toInt() and 255) shl 8) or (n and 0xff0000)
            val k = Float.fromBits(m.a[i + 7])
            if (k == K.TINT || k == K.PAINT || k == K.CAR) { m.a[i + 4] = (tint shr 16 and 255) or (tint and 0xff00) or ((tint and 255) shl 16) or (255 shl 24); m.a[i + 7] = K.PAINT0.toRawBits() }
            else if (k == K.TINT2) m.a[i + 7] = K.FLAT.toRawBits()
            else if (k == K.PANE || k == K.GLASS_SEE) m.a[i + 7] = K.GLASS.toRawBits()
            i += SMesh.STRIDE
        }
        m.style = s
    }
}

/** One sort of goods: its shape, how much room it takes, and the colours it comes in. */
internal class SGood(val shape: String, val w: Float, val d: Float, val h: Float, val cols: IntArray, /** Its name in the table. */ val id: String = "")

/** Everything the shops sell, drawn from a few dozen shapes. */
internal object StreetGoods {
    private val mix = StreetShapes::mix
    private val HUES = mapOf(
        "b" to intArrayOf(0xD9483B, 0xE8A33A, 0x4C9A5A, 0x3F78C0, 0xF0EBDD, 0x8A4FA3, 0xE07FA0, 0x3AA0A0, 0xF2D13A),
        "p" to intArrayOf(0xF2C6CF, 0xC9DDEB, 0xF4E7C0, 0xCFE3CB, 0xE2D3EA, 0xFAF6EE),
        "w" to intArrayOf(0xF6F5F1, 0xE9ECEE, 0xDDE4EA, 0xF3EBDC),
        "n" to intArrayOf(0xB9966A, 0x8A6A48, 0xD6C09A, 0x6E5438, 0xC9B18A),
        "d" to intArrayOf(0x22252B, 0x35302E, 0x1E2A3A, 0x3A2A2E, 0x474B50),
        "e" to intArrayOf(0x2F4A78, 0x23365A, 0x5B7CA8, 0x1C2436, 0x8FA8C6),
        "g" to intArrayOf(0x3F7A3A, 0x5E8A3C, 0x2F6040, 0x86A84A, 0x4C7A50),
        "r" to intArrayOf(0xA8323A, 0xC4453C, 0x8A2430, 0xD0604A, 0x6E1E28),
        "y" to intArrayOf(0xE8C24A, 0xD9A93A, 0xF0D890, 0xB98A2E, 0xE8D8B0),
        "s" to intArrayOf(0xC4CACF, 0xAEB6BC, 0xD8DCDF, 0x8E969C, 0xB8BCC0),
        "c" to intArrayOf(0xE8E0D2, 0x2A3A5A, 0x8E3A44, 0x5A7A6A, 0xD9B48A, 0x3A3E46, 0xB9C6D0, 0x9A6A7A),
        "o" to intArrayOf(0xC98A4A, 0xB5703A, 0xDDA964, 0x9A5C2E, 0xE2B878),
        "k" to intArrayOf(0x3A2418, 0x5A3622, 0x7A4A2C, 0xF0E4D0, 0x2A1A12),
    )
    private const val TABLE = """cereal box .17 .08 .25 b;tea box .1 .07 .14 b;pasta box .11 .06 .2 y;soap box .1 .07 .05 p;wash box .2 .12 .27 b;med box .1 .05 .07 w;medb box .09 .05 .11 b;sock box .1 .05 .18 c;bulb box .08 .08 .12 y;seed box .09 .02 .13 g;game box .13 .03 .17 d;parcel box .32 .26 .24 n;shoebox box .3 .19 .12 c;toybox box .24 .16 .26 b;tile box .3 .05 .3 p;choc box .16 .12 .04 k;cigar box .06 .04 .09 b;drill box .3 .14 .24 b;card box .1 .02 .15 b
milk carton .09 .09 .22 w;juice carton .08 .08 .2 b;can can .07 .07 .12 b;tin can .09 .09 .11 r;beans can .08 .08 .11 g;oil tin .16 .1 .28 y;motor tin .17 .1 .26 b;paint paint .19 .19 .2 b;spray can .06 .06 .18 b
bottle bottle .075 .075 .28 g;water bottle .085 .085 .3 p;wine bottle .08 .08 .31 r;beer bottle .07 .07 .23 o;raki bottle .08 .08 .3 w;soda bottle .08 .08 .26 b;shampoo bottle .08 .06 .2 p;olive bottle .08 .08 .3 g;syrup bottle .07 .07 .17 r
jar jar .09 .09 .13 r;honey jar .09 .09 .13 y;candy jar .16 .16 .24 b;pickle jar .14 .14 .22 g;spicej jar .07 .07 .1 o;cream jar .07 .07 .05 p;coffeej jar .15 .15 .3 k
chips bag .17 .08 .23 b;beanbag bag .13 .09 .24 k;flour bag .13 .1 .2 w;petfood bag .3 .16 .46 b;chicks bag .2 .14 .3 y;cement bag .42 .3 .16 n
loaf loaf .26 .13 .12 o;bagu loaf .08 .46 .07 o;bun bun .11 .11 .07 o;simit simit .15 .15 .04 o;pide loaf .34 .16 .04 y;borek tray .36 .3 .06 o;baklava tray .36 .3 .05 y;slice slice .1 .13 .08 p;cake cake .24 .24 .14 p;bigcake cake .34 .34 .3 w;cookie heap .2 .2 .1 o;lokum heap .2 .2 .1 p
nuts heap .3 .3 .14 o;snack box .15 .04 .11 b;croiss bun .19 .1 .07 o;pome fruit .34 .36 .13 r;lime fruit .32 .34 .11 g;kiwi fruit .32 .34 .11 n;avocado fruit .32 .34 .13 g;spice heap .26 .26 .15 r;herbs heap .28 .28 .13 g;tealeaf heap .28 .28 .12 k;olives heap .28 .28 .08 d;beansb heap .3 .3 .12 n;apple fruit .32 .34 .12 r;orange fruit .32 .34 .12 o;tomato fruit .32 .34 .12 r;lemon fruit .32 .34 .11 y;greens leafy .3 .32 .16 g;banana fruit .32 .34 .1 y;grape fruit .32 .34 .11 g;melon melon .34 .34 .26 g
cheese wheel .3 .3 .11 y;feta block .2 .16 .1 w;ham block .16 .24 .12 r;sausage links .12 .1 .5 r;meat meat .22 .18 .07 r;chicken bun .18 .2 .12 y;fish fish .34 .13 .06 s;prawn heap .3 .3 .08 r;egg tray .3 .3 .07 w;olivetub heap .24 .24 .1 g;icecream heap .24 .3 .1 p
cup cup .09 .09 .1 w;glass cup .08 .08 .13 s;plate plate .24 .24 .1 w;teaset cup .11 .11 .08 r;pan pan .3 .28 .06 d;pot pot .26 .26 .17 s;kettle pot .2 .2 .24 b;vase vase .17 .17 .34 p;bigvase vase .3 .3 .6 b;china vase .16 .16 .26 w;candle candle .07 .07 .18 p;cutlery box .09 .26 .04 s;bucket pot .26 .26 .26 b
fold fold .3 .32 .16 c;foldb fold .3 .32 .18 e;towel fold .32 .34 .2 p;blanket fold .42 .4 .24 c;shirt hang .07 .46 .72 c;dress hang .1 .46 1.15 p;gown gown .42 .42 1.5 w;suit hang .09 .46 .95 d;kid hang .06 .32 .5 b;jean hang .07 .4 .95 e;coat hang .11 .48 1.1 c;work hang .09 .46 1.0 y;bagged hang .1 .46 1.1 w;scarf hang .12 .1 .7 b;hat hat .3 .3 .14 c;tie hang .05 .05 .5 r
shoe shoe .13 .28 .11 c;heel shoe .11 .24 .13 r;boot boot .13 .28 .3 k;sneak shoe .13 .29 .12 w;slip shoe .13 .27 .06 p;handbag handbag .3 .13 .25 c;purse handbag .2 .09 .14 r;case case .42 .25 .62 b;belt ringup .14 .05 .14 k;umbrella stick .07 .07 .8 b
fabric roll .15 .15 1.1 b;bolt bolt .5 .18 .14 b;curtain drape .34 .1 2.0 p;yarn yarn .13 .13 .12 b;button jar .06 .06 .1 b;pillow pillow .44 .2 .32 p;carpet roll .24 .24 1.9 r;rug rugs .9 .1 1.7 r
lamp lamp .3 .3 .46 p;clock clock .3 .05 .3 w;frame frame .42 .05 .5 y;mirror frame .5 .05 .7 s;poster frame .5 .03 .7 b;statue bust .2 .2 .42 w;copper pot .24 .24 .2 o;radio radio .34 .18 .22 n;chest box .5 .34 .4 n;gramo gramo .36 .36 .5 y
washer washer .62 .6 .86 w;fridge fridge .68 .66 1.8 s;stove stove .6 .6 .88 w;hoover robot .34 .34 .1 d;heater radio .5 .16 .5 w;tv screen 1.0 .08 .6 d;monitor screen .56 .14 .42 d;laptop laptop .36 .26 .24 s;phone phone .085 .04 .16 d;tablet phone .2 .06 .16 d;speaker speaker .24 .24 .42 d;headset ringup .2 .09 .2 d;camera camera .16 .12 .12 d;lens can .08 .08 .11 d;console box .3 .24 .07 d;cable ringup .12 .04 .12 d;keyboard box .4 .14 .03 d;tower box .2 .42 .42 d
hammer tool .1 .05 .3 r;saw tool .16 .04 .42 o;spanner tool .06 .03 .24 s;brush tool .08 .04 .22 b;screw box .08 .06 .06 s;wire ringup .26 .08 .26 r;pipe stick .06 .06 1.7 s;tap tap .14 .16 .16 s;basin basin .52 .42 .18 w;switch box .09 .03 .09 w;fan fan .4 .2 .5 w;keyb key .04 .02 .08 y;lock lock .08 .05 .11 y;ladder ladder .44 .2 1.9 s;toolbox case .42 .22 .24 r
plant plant .32 .32 .6 g;cactus cactus .13 .13 .2 g;bouquet bouquet .3 .3 .6 b;rose bouquet .26 .26 .6 r;bigplant plant .46 .46 1.3 g;soil bag .4 .26 .5 k;potclay pot .28 .28 .26 o;hose ringup .36 .14 .36 g;cage cage .4 .34 .5 y;tank tank .7 .36 .42 b;petbed pillow .5 .4 .16 c;petball ball .1 .1 .1 b;collar ringup .1 .02 .1 r
book books .3 .18 .24 b;bookf mag .16 .04 .23 b;oldbook books .3 .18 .23 n;mag mag .22 .02 .29 b;note box .2 .16 .05 b;pen pens .09 .09 .16 b;globe globe .26 .26 .38 b;schoolbag handbag .32 .2 .42 b;file books .3 .24 .3 b;paperp box .22 .3 .1 w;map frame .7 .04 .5 p
bear bear .26 .22 .34 n;doll doll .1 .1 .3 p;car toycar .16 .28 .11 b;ball ball .22 .22 .22 b;block box .1 .1 .1 b;puzzle box .3 .06 .22 p;train toycar .13 .3 .13 r;robot box .14 .1 .22 s;figure doll .08 .08 .2 b
guitar guitar .36 .12 1.0 o;saz guitar .26 .16 1.05 n;violin guitar .22 .08 .6 k;drum drum .5 .5 .4 r;piano piano 1.4 .5 1.0 d;record mag .31 .02 .31 b;amp speaker .46 .28 .48 d;flute stick .04 .04 .6 s;trumpet gramo .24 .34 .3 y
ring ring .07 .07 .05 y;neck neck .17 .14 .24 y;watch watch .09 .08 .1 s;glasses glasses .17 .07 .06 d;shade glasses .17 .07 .06 r;perfume perf .08 .05 .13 p;perfumeb perf .07 .05 .11 y;lipstick candle .025 .025 .08 r;polish perf .035 .035 .07 r;powder box .08 .08 .02 p;wig wig .24 .24 .3 k;comb box .05 .02 .16 b
tyre tyre .66 .24 .66 d;rim rim .5 .2 .5 s;battery box .26 .18 .2 d;helmet helmet .28 .3 .28 b;chain ringup .22 .04 .22 s;wiper stick .04 .04 .6 d;mat box .5 .4 .03 d;seat pillow .5 .3 .6 d
trophy trophy .16 .16 .32 y;gift gift .22 .22 .2 b;gifts gift .13 .13 .1 b;balloon balloon .3 .3 .5 b;snow globe .14 .14 .16 p;magnet box .07 .02 .07 b;evil eye .14 .04 .14 b;turk lamp .24 .24 .3 b;flag box .3 .02 .2 r;shell bun .12 .12 .06 p
dumb dumb .3 .14 .13 d;yoga roll .13 .13 .6 b;racket racket .26 .04 .66 b;boxing bun .2 .22 .16 r;tent tent 1.5 1.3 .95 b;pack handbag .34 .26 .6 g;flask bottle .08 .08 .26 g;rod stick .04 .04 1.8 d;ski stick .1 .05 1.7 b;bat stick .07 .07 .8 n
crutch stick .08 .08 1.2 s;chair4 wheelchair .66 .9 .95 d;walker ladder .56 .4 .9 s;scale box .32 .32 .05 w;mask box .18 .1 .08 b;gown2 hang .09 .46 1.0 p;urn vase .34 .34 .8 k;quilt quilt .7 .1 1.2 p;basket basket .34 .3 .24 n;broom stick .08 .08 1.3 n"""
    private val all: Map<String, SGood> by lazy { val o = HashMap<String, SGood>(); for (l in TABLE.split('\n', ';')) { val p = l.trim().split(' '); if (p.size >= 6) o[p[0]] = SGood(p[1], p[2].toFloat(), p[3].toFloat(), p[4].toFloat(), HUES.getValue(p[5]), p[0]) }; o }
    val size get() = all.size
    fun of(n: String): SGood = all[n] ?: all.getValue("cereal")
    fun has(n: String) = n in all
    /** Whether it hangs from a rail or a hook rather than standing. */
    fun hangs(g: SGood) = g.shape in setOf("hang", "links", "drape", "rugs", "quilt")

    private fun shade(c: Int, f: Float) = StreetWorld.shade(c, f)

    /** One of them, standing on [h] (or hanging down from it) with its middle at [a],[e]; [n] chooses the colour. */
    fun put(k: SKit, g: SGood, a: Float, e: Float, h: Float, n: Int, s: Float = 1f, /** On a shelf of a great hall: only its front is ever seen. */ shelf: Boolean = false) { if (k.m.wares == null) { if (!shelf || !front(k, g, a, e, h, n, s)) lay(k, g, a, e, h, n, s); return }; StreetPrices.note(k, a, e, if (hangs(g)) h - g.h * s else h, g.w * s, g.h * s, null, g.id, mix(n, 11) % g.cols.size); if (!shelf || !front(k, g, a, e, h, n, s)) lay(k, g, a, e, h, n, s); StreetPrices.done(k) }
    /** Front and top of a thing with a label, rounded where it is round; false when it has a shape of its own. */
    private fun front(k: SKit, g: SGood, a: Float, e: Float, h: Float, n: Int, s: Float): Boolean { val c = g.cols[mix(n, 11) % g.cols.size]; val c2 = g.cols[(mix(n, 11) + 1 + mix(n, 5) % (g.cols.size - 1)) % g.cols.size]; val w = g.w * s * .92f; val d = g.d * s * .92f; val t = g.h * s; val pale = if ((c shr 8 and 255) > 170) 0x3A3E46 else 0xF6F2E8; val m = k.m; val f = e - d / 2
        fun bent(r: Float, z0: Float, z1: Float, q: Int, kd: Float = 0f) { val p = floatArrayOf(a - r, e, a - r * .45f, e - r * .86f, a + r * .45f, e - r * .86f, a + r, e); for (i in 0 until 3) m.wall(k.x(p[i * 2], p[i * 2 + 1]), k.y(p[i * 2], p[i * 2 + 1]), k.x(p[i * 2 + 2], p[i * 2 + 3]), k.y(p[i * 2 + 2], p[i * 2 + 3]), k.z + z0, k.z + z1, if (i == 1) q else shade(q, .88f), kd, 0f, r, 0f, z1 - z0) }
        when (g.shape) { "bottle" -> { bent(w * .46f, h, h + t * .66f, c); k.face(a - w * .16f, a + w * .16f, e - w * .2f, h + t * .66f, h + t, if (n % 2 == 0) 0x2B2E32 else c2); k.face(a - w * .2f, a + w * .2f, e - w * .4f, h + t * .18f, h + t * .46f, pale) }
            "jar", "can", "paint" -> { bent(w * .47f, h, h + t * .84f, c); k.face(a - w * .44f, a + w * .44f, e - w * .36f, h + t * .84f, h + t, 0xD8DCDF); k.face(a - w * .2f, a + w * .2f, e - w * .41f, h + t * .28f, h + t * .64f, pale) }
            "box", "carton", "bag", "tin", "books", "fold" -> { k.face(a - w / 2, a + w / 2, f, h, h + t * .96f, c); k.top(a - w / 2, a + w / 2, f, e + d / 2, h + t * .96f, shade(c, 1.08f)); k.face(a - w * .34f, a + w * .34f, f - .002f, h + t * .28f, h + t * .7f, if (n % 3 == 0 && c2 != c) c2 else pale) }
            else -> return false }; return true }
    private fun lay(k: SKit, g: SGood, a: Float, e: Float, h: Float, n: Int, s: Float) {
        val c = g.cols[mix(n, 11) % g.cols.size]; val c2 = g.cols[(mix(n, 11) + 1 + mix(n, 5) % (g.cols.size - 1)) % g.cols.size]; val w = g.w * s * .92f; val d = g.d * s * .92f; val t = g.h * s; val m = k.m; val pale = if ((c shr 8 and 255) > 170) 0x3A3E46 else 0xF6F2E8
        if (k.fine >= .6f || k.fine >= .3f && (g.id == "cake" || g.id == "bigcake" || g.id == "croiss")) when (g.id) { // what was scanned from the real thing
            "cake" -> if (StreetScans.fit(k, if (n % 2 == 0) "cake1" else "cake2", w, a, e, h)) return
            "bigcake" -> if (StreetScans.has("cake1")) { k.rod(a, e, h, w * .5f, h + .02f, w * .5f, 0xF2F0EA, K.PANEL, 14); k.rod(a, e, h + .02f, .03f, h + .13f, .03f, 0xF2F0EA, K.PANEL, 8); k.rod(a, e, h + .13f, w * .5f, h + .15f, w * .5f, 0xF2F0EA, K.PANEL, 14); StreetScans.fit(k, if (n % 2 == 0) "cake2" else "cake1", w * .86f, a, e, h + .15f); return }
            "croiss" -> if (StreetScans.fit(k, "croissant", w, a, e, h, turn = n and 1)) return
            "apple", "pome", "lime", "kiwi", "avocado" -> if (StreetScans.has(g.id)) { val u = w * (if (g.id == "pome") .3f else .25f); val c0 = if (g.id == "avocado") 0xFFFFFF else 0xF4F4F4; for (i in 0 until 3) for (j in 0 until 3) StreetScans.fit(k, g.id, u, a + (i - 1f) * u * 1.12f, e + (j - 1f) * u * 1.12f, h, shade(c0, .82f + mix(n + i, j) % 20 / 100f), mix(n + i, j + 7) and 3); for (i in 0 until 2) for (j in 0 until 2) StreetScans.fit(k, g.id, u, a + (i - .5f) * u * 1.15f, e + (j - .5f) * u * 1.15f, h + u * .72f, 0xFFFFFF, i + j); return }
            "plant" -> if (StreetScans.put(k, "plant2", a, e, h, size = t / .84f, turn = n and 3)) return
            "kettle" -> if (n % 3 == 0 && StreetScans.fit(k, "kettle", w * 1.2f, a, e, h)) return
            "crutch" -> {} }
        if (k.fine < .45f && w < .2f) when (g.shape) { // among hundreds nobody counts the sides
            "bottle" -> { k.item(a, e, w * .86f, w * .86f, h, h + t * .7f, c); k.item(a, e, w * .34f, w * .34f, h + t * .7f, h + t, if (n % 2 == 0) 0x2B2E32 else c2); k.face(a - w * .435f, a + w * .435f, e - w * .435f, h + t * .18f, h + t * .46f, pale); return }
            "jar", "can", "yarn", "candle", "cup", "heap", "perf" -> { k.item(a, e, w * .88f, w * .88f, h, h + t * .84f, c); k.item(a, e, w * .8f, w * .8f, h + t * .84f, h + t, if (g.shape == "can") c else if (g.shape == "yarn" || g.shape == "heap") shade(c, 1.1f) else 0xD8DCDF); if (g.shape == "can" || g.shape == "jar") k.face(a - w * .445f, a + w * .445f, e - w * .445f, h + t * .3f, h + t * .66f, pale); return }
        }
        when (g.shape) {
            "box" -> { k.item(a, e, w, d, h, h + t, c); if (w > .07f && t > .09f) k.face(a - w * .36f, a + w * .36f, e - d / 2 - .002f, h + t * .3f, h + t * .72f, if (n % 3 == 0) c2 else pale) }
            "carton" -> { k.item(a, e, w, d, h, h + t * .8f, c); k.item(a, e, w, d * .3f, h + t * .8f, h + t, c); k.face(a - w / 2, a + w / 2, e - d / 2 - .002f, h + t * .15f, h + t * .5f, if (c2 == c) 0x3F78C0 else c2) }
            "can" -> { k.rod(a, e, h, w / 2, h + t, w / 2, c, 0f, 7); k.rod(a, e, h + t * .3f, w * .51f, h + t * .7f, w * .51f, pale, 0f, 7, false) }
            "paint" -> { k.rod(a, e, h, w / 2, h + t, w / 2, 0xD8DCDF, K.PANEL, 9); k.rod(a, e, h + t * .2f, w * .51f, h + t * .75f, w * .51f, c, 0f, 9, false) }
            "tin" -> { k.item(a, e, w, d, h, h + t * .9f, c, K.PANEL); k.box(a + w * .25f, e, w * .2f, d * .3f, h + t * .9f, h + t, 0x2B2E32); k.face(a - w * .34f, a + w * .34f, e - d / 2 - .002f, h + t * .2f, h + t * .7f, c2) }
            "bottle" -> { k.rod(a, e, h, w / 2, h + t * .62f, w / 2, c, 0f, 7, false); k.rod(a, e, h + t * .62f, w / 2, h + t * .8f, w * .17f, c, 0f, 7, false); k.rod(a, e, h + t * .8f, w * .17f, h + t, w * .17f, if (n % 2 == 0) 0x2B2E32 else c2, 0f, 5); k.rod(a, e, h + t * .18f, w * .51f, h + t * .48f, w * .51f, pale, 0f, 7, false) }
            "jar" -> { k.rod(a, e, h, w * .48f, h + t * .82f, w * .48f, c, K.PANEL, 7, false); k.rod(a, e, h + t * .82f, w / 2, h + t, w / 2, if (g.h > .2f) 0xC9A45A else 0xD8DCDF, K.PANEL, 7) }
            "bag" -> { val f = e - d / 2; val b = e + d / 2; k.item(a, e, w, d, h, h + t * .78f, c); m.quad(k.x(a - w / 2, f), k.y(a - w / 2, f), k.z + h + t * .78f, k.x(a + w / 2, f), k.y(a + w / 2, f), k.z + h + t * .78f, k.x(a + w * .46f, e), k.y(a + w * .46f, e), k.z + h + t, k.x(a - w * .46f, e), k.y(a - w * .46f, e), k.z + h + t, shade(c, 1.1f)); k.face(a - w * .3f, a + w * .3f, f - .002f, h + t * .22f, h + t * .58f, if (c2 == c) pale else c2); if (b - f > .2f) k.top(a - w * .46f, a + w * .46f, e, b, h + t * .8f, c) }
            "loaf" -> { m.ball(k.x(a, e), k.y(a, e), k.z + h + t * .42f, if (kotlin.math.abs(k.ux) > .5f) w / 2 else d / 2, if (kotlin.math.abs(k.ux) > .5f) d / 2 else w / 2, t * .55f, c, K.PLASTER, 9, 5); if (w > d) for (j in -1..1) k.box(a + j * w * .22f, e, w * .05f, d * .5f, h + t * .84f, h + t * .97f, shade(c, 1.3f)) else for (j in -1..1) k.box(a, e + j * d * .22f, w * .6f, d * .05f, h + t * .84f, h + t * .97f, shade(c, 1.3f)) }
            "bun" -> k.ball(a, e, h + t * .45f, w / 2, c, K.PLASTER, t * .55f, 8, 4)
            "simit" -> { k.ring(a, e, h + .022f, w * .34f, .022f, c, false, 9); if (n % 2 == 0) k.ring(a + .01f, e, h + .06f, w * .34f, .022f, shade(c, .9f), false, 9) }
            "tray" -> { k.item(a, e, w, d, h, h + t * .45f, 0xB8BCC0, K.PANEL); val r = 4; for (i in 0 until r) for (j in 0 until 3) k.item(a + (i - 1.5f) * w * .22f, e + (j - 1f) * d * .28f, w * .18f, d * .23f, h + t * .45f, h + t, if ((i + j) % 2 == 0) c else shade(c, .86f), K.PLASTER) }
            "slice" -> { k.item(a, e, w, d, h, h + t * .5f, 0xE2B878); k.item(a, e, w, d, h + t * .5f, h + t * .86f, c); k.ball(a, e - d * .2f, h + t * .98f, .016f, 0xC4283A, K.PANEL, .016f, 5, 3) }
            "cake" -> { val tiers = if (g.h > .2f) 3 else 1; for (j in 0 until tiers) { val r = w / 2 * (1f - j * .28f); k.rod(a, e, h + t * j / tiers, r, h + t * (j + 1) / tiers * .98f, r, if (j % 2 == 0) c else c2, K.PLASTER, 12); for (i in 0 until 6) { val b = i * PI.toFloat() / 3; k.ball(a + cos(b) * r * .78f, e + sin(b) * r * .78f, h + t * (j + 1) / tiers, .02f, 0xC4283A, 0f, .02f, 5, 3) } } }
            "heap" -> { m.limb(k.x(a, e), k.y(a, e), k.z + h, k.x(a, e), k.y(a, e), k.z + h + t * .4f, w * .5f, w * .5f, w * .48f, w * .48f, 9, c, K.EARTH, false); m.limb(k.x(a, e), k.y(a, e), k.z + h + t * .4f, k.x(a, e), k.y(a, e), k.z + h + t, w * .48f, w * .48f, w * .1f, w * .1f, 9, c, K.EARTH) }
            "fruit" -> if (k.fine < .45f) { val r = w * .19f; for (i in 0 until 4) k.ball(a + (i % 2 - .5f) * r * 2.2f, e + (i / 2 - .5f) * r * 2.2f, h + r * .7f, r, if (mix(n + i, 3) % 3 == 0) shade(c, .86f) else c, 0f, r, 6, 3); k.ball(a, e, h + r * 1.75f, r, shade(c, 1.08f), 0f, r, 6, 3) } else { val r = w * .13f; for (i in 0 until 3) for (j in 0 until 3) k.ball(a + (i - 1f) * r * 2.35f, e + (j - 1f) * r * 2.3f, h + r * .7f, r, if (mix(n + i, j) % 3 == 0) shade(c, .86f) else c, 0f, r, 6, 3); for (i in 0 until 2) k.ball(a + (i - .5f) * r * 2.2f, e + (i % 2 - .4f) * r * 1.8f, h + r * 2.0f, r, shade(c, 1.08f), 0f, r, 6, 3) }
            "leafy" -> for (i in 0 until 4) k.ball(a + (i % 2 - .5f) * w * .48f, e + (i / 2 - .5f) * d * .48f, h + t * .4f, w * .27f, g.cols[(n + i) % g.cols.size], K.LEAF, t * .5f, 7, 4)
            "melon" -> { k.ball(a, e, h + t / 2, w * .46f, c, K.PLASTER, t / 2, 9, 6) }
            "wheel" -> { k.rod(a, e, h, w / 2, h + t, w / 2, c, K.PLASTER, 12); if (n % 2 == 0) k.rod(a + w * .06f, e, h + t, w * .4f, h + t * 1.8f, w * .4f, c2, K.PLASTER, 10) }
            "block" -> { k.item(a, e, w, d, h, h + t, c, K.PLASTER); k.item(a, e - d * .1f, w * 1.01f, d * .82f, h + t * .1f, h + t * .5f, shade(c, 1.12f), K.PLASTER) }
            "links" -> for (j in 0 until 5) k.ball(a + (j % 2 - .5f) * .035f, e, h - .06f - j * t / 5.4f, .028f, shade(c, .82f + j % 3 * .12f), K.PANEL, .055f, 6, 4)
            "meat" -> { k.ball(a, e, h + t * .4f, w * .5f, c, K.PANEL, t * .55f, 9, 4); k.ball(a - w * .1f, e - d * .2f, h + t * .5f, w * .3f, 0xF0DDD2, K.PLASTER, t * .5f, 7, 3) }
            "fish" -> { m.ball(k.x(a, e), k.y(a, e), k.z + h + t * .4f, if (kotlin.math.abs(k.ux) > .5f) w * .42f else d * .42f, if (kotlin.math.abs(k.ux) > .5f) d * .42f else w * .42f, t * .5f, c, K.PANEL, 9, 5); k.box(a + w * .45f, e, w * .12f, d * .8f, h + t * .25f, h + t * .5f, shade(c, .8f), K.PANEL); k.ball(a - w * .32f, e - d * .2f, h + t * .7f, .01f, 0x14161A, 0f, .01f, 4, 3) }
            "cup" -> { k.rod(a, e, h, w * .32f, h + t, w * .44f, c, K.PANEL, 8, false); k.rod(a, e, h + t * .8f, w * .4f, h + t * .82f, w * .4f, shade(c, .5f), 0f, 8); if (t < .11f) k.box(a + w * .5f, e, .012f, .02f, h + t * .3f, h + t * .75f, c) }
            "plate" -> for (j in 0 until 4) k.rod(a, e, h + j * t / 5, w * .3f, h + (j + .8f) * t / 5, w * .5f, if (j == 3) c else shade(c, .92f), K.PANEL, 11)
            "pan" -> { k.rod(a, e, h, w * .32f, h + t, w * .38f, c, K.PANEL, 11, false); k.rod(a, e, h + .008f, w * .33f, h + .012f, w * .33f, 0x3A3C40, 0f, 11); k.box(a, e - d * .55f, .03f, d * .42f, h + t * .7f, h + t * .95f, 0x17181B) }
            "pot" -> { k.rod(a, e, h, w * .42f, h + t * .84f, w * .46f, c, K.PANEL, 11, false); k.rod(a, e, h + t * .84f, w * .47f, h + t * .92f, w * .3f, shade(c, .9f), K.PANEL, 11); k.ball(a, e, h + t, .018f, 0x2B2E32, 0f, .02f, 5, 3); for (o in floatArrayOf(-1f, 1f)) k.box(a + o * w * .5f, e, w * .1f, w * .16f, h + t * .55f, h + t * .65f, 0x2B2E32) }
            "vase" -> { k.rod(a, e, h, w * .22f, h + t * .45f, w * .48f, c, K.PANEL, 10, false); k.rod(a, e, h + t * .45f, w * .48f, h + t * .8f, w * .16f, c, K.PANEL, 10, false); k.rod(a, e, h + t * .8f, w * .16f, h + t, w * .28f, c, K.PANEL, 10); k.rod(a, e, h + t * .4f, w * .485f, h + t * .5f, w * .485f, c2, K.PANEL, 10, false) }
            "candle" -> { k.rod(a, e, h, w * .45f, h + t, w * .45f, c, K.PLASTER, 7); if (g.h > .1f && n % 4 == 0) k.ball(a, e, h + t + .02f, .012f, 0xFFC85A, K.GLOW, .025f, 5, 3) }
            "fold" -> { val r = 3; for (j in 0 until r) k.item(a, e, w * (1f - j % 2 * .04f), d, h + j * t / r, h + (j + .86f) * t / r, g.cols[mix(n, 11 + j * 3) % g.cols.size], K.PLASTER) }
            "hang" -> { val b = h - t; k.item(a, e, w * .8f, d * .56f, b, h - t * .22f, c, K.PLASTER); k.item(a, e, w * .8f, d, h - t * .4f, h - t * .12f, c, K.PLASTER); k.item(a, e, .012f, d * .7f, h - t * .12f, h - t * .09f, 0xC4A27A); k.item(a, e, .008f, .008f, h - t * .1f, h, 0x8E969C) }
            "gown" -> { k.rod(a, e, h, w * .16f, h + .06f, w * .16f, 0xB9BDC2, K.PANEL, 8); k.rod(a, e, h + .06f, w * .95f, h + t * .64f, w * .27f, c, K.PLASTER, 12, false); k.rod(a, e, h + t * .64f, w * .27f, h + t * .86f, w * .4f, c2, K.PLASTER, 10); k.rod(a, e, h + t * .86f, .05f, h + t * .97f, .045f, 0xEDE6DA, 0f, 7) }
            "hat" -> { k.rod(a, e, h, w * .5f, h + .012f, w * .5f, c, K.PLASTER, 11); k.rod(a, e, h + .012f, w * .29f, h + t, w * .25f, c, K.PLASTER, 10); k.rod(a, e, h + .015f, w * .3f, h + t * .35f, w * .295f, c2, 0f, 10, false) }
            "shoe" -> for (o in floatArrayOf(-.26f, .26f)) { val b = a + o * w; k.item(b, e, w * .42f, d, h, h + .018f, 0x2A2A2C); k.item(b, e - d * .18f, w * .38f, d * .58f, h + .018f, h + t * .5f, c, K.PLASTER); k.item(b, e + d * .24f, w * .38f, d * .44f, h + .018f, h + t, if (n % 3 == 0) c2 else c, K.PLASTER) }
            "boot" -> for (o in floatArrayOf(-.26f, .26f)) { val b = a + o * w; k.item(b, e, w * .44f, d, h, h + .03f, 0x1E1E20); k.item(b, e - d * .15f, w * .4f, d * .62f, h + .03f, h + .1f, c, K.PLASTER); k.item(b, e + d * .22f, w * .4f, d * .42f, h + .03f, h + t, c, K.PLASTER) }
            "handbag" -> { k.item(a, e, w, d, h, h + t * .66f, c, K.PLASTER); k.face(a - w / 2, a + w / 2, e - d / 2 - .003f, h + t * .36f, h + t * .67f, shade(c, .82f), K.PLASTER); k.box(a, e - d / 2 - .006f, .03f, .008f, h + t * .32f, h + t * .4f, 0xD9B45A, K.PANEL); k.bar(a - w * .3f, e, h + t * .64f, a - w * .16f, e, h + t, .009f, shade(c, .7f)); k.bar(a - w * .16f, e, h + t, a + w * .16f, e, h + t, .009f, shade(c, .7f)); k.bar(a + w * .16f, e, h + t, a + w * .3f, e, h + t * .64f, .009f, shade(c, .7f)) }
            "case" -> { k.item(a, e, w, d, h + .04f, h + t * .84f, c, K.PANEL); for (o in 0 until 4) k.face(a - w * .4f + o * w * .23f, a - w * .34f + o * w * .23f, e - d / 2 - .003f, h + .08f, h + t * .8f, shade(c, .8f)); k.box(a, e, w * .4f, .03f, h + t * .96f, h + t, 0x2B2E32); for (o in floatArrayOf(-.18f, .18f)) k.box(a + o * w, e, .015f, .015f, h + t * .84f, h + t * .97f, 0x9AA0A6) }
            "ringup" -> k.ring(a, e, h + g.h * s / 2, w * .4f, w * .08f, c, true, 11)
            "stick" -> { k.rod(a, e, h, w * .3f, h + t * .82f, w * .3f, c, K.PANEL, 6); k.rod(a, e, h + t * .82f, w * .42f, h + t, w * .42f, c2, K.PANEL, 6) }
            "roll" -> { k.rod(a, e, h, w * .46f, h + t, w * .46f, c, K.PLASTER, 9); k.rod(a, e, h + t, w * .3f, h + t + .003f, w * .3f, c2, 0f, 9); k.rod(a, e, h + t * .86f, w * .47f, h + t * .9f, w * .47f, shade(c, 1.25f), 0f, 9, false) }
            "bolt" -> { k.item(a, e, w, d, h, h + t, c, K.PLASTER); k.item(a, e - d * .2f, w * .98f, d * .62f, h + t * .5f, h + t * 1.05f, shade(c, 1.12f), K.PLASTER) }
            "drape" -> for (j in 0 until 5) k.item(a - w / 2 + (j + .5f) * w / 5, e + (j % 2) * .03f, w / 5, d * .5f, h - t, h, if (j % 2 == 0) c else shade(c, .9f), K.PLASTER)
            "quilt" -> { k.item(a, e, w, d * .3f, h - t, h, c, K.PAPER); k.face(a - w * .42f, a + w * .42f, e - d * .16f, h - t * .92f, h - t * .1f, c2, K.PLASTER) }
            "rugs" -> { k.item(a, e, w, .03f, h - t, h, shade(c, .7f)); k.m.wall(k.x(a - w / 2, e - .02f), k.y(a - w / 2, e - .02f), k.x(a + w / 2, e - .02f), k.y(a + w / 2, e - .02f), k.z + h - t, k.z + h, intArrayOf(0x8E2A2E, 0x2A4A6E, 0x6A3A2A, 0x2F5A4A, 0x9A6A3A)[n % 5], K.RUG) }
            "yarn" -> { k.ball(a, e, h + t / 2, w / 2, c, K.PLASTER, t / 2, 8, 5); k.ring(a, e, h + t / 2, w * .44f, .012f, shade(c, .8f), n % 2 == 0, 8) }
            "pillow" -> { k.box(a, e, w * .86f, d * .5f, h, h + t, c, K.PLASTER); m.ball(k.x(a, e), k.y(a, e), k.z + h + t / 2, (if (kotlin.math.abs(k.ux) > .5f) w else d) * .5f, (if (kotlin.math.abs(k.ux) > .5f) d else w) * .5f, t * .46f, shade(c, 1.05f), K.PLASTER, 8, 5) }
            "lamp" -> { k.rod(a, e, h, w * .26f, h + .02f, w * .26f, 0x3A3430, 0f, 9); k.rod(a, e, h, .012f, h + t * .55f, .012f, 0xC9A45A, K.PANEL, 5); if (g.cols === HUES["b"]) k.ball(a, e, h + t * .75f, w * .42f, c, K.GLOW, w * .42f, 9, 6) else k.rod(a, e, h + t * .52f, w * .46f, h + t, w * .28f, shade(c, 1.02f), K.GLOW, 10) }
            "clock" -> { k.disc(a, e - .02f, h + t / 2, w * .5f, 0x2B2E32); k.disc(a, e - .025f, h + t / 2, w * .44f, 0xFAF8F2); k.box(a, e - .03f, .012f, .004f, h + t / 2, h + t * .86f, 0x17181B); k.box(a + w * .12f, e - .03f, w * .24f, .004f, h + t / 2 - .006f, h + t / 2 + .006f, 0x17181B) }
            "frame" -> { k.item(a, e, w, .03f, h, h + t, c, K.WOOD); val f = e - .018f; if (g.cols === HUES["s"]) k.face(a - w * .43f, a + w * .43f, f, h + t * .06f, h + t * .94f, 0xCFE0E6, K.GLASS) else { k.face(a - w * .42f, a + w * .42f, f, h + t * .08f, h + t * .92f, intArrayOf(0x9CC4DC, 0xE9C9A0, 0xBFD0B0, 0xE8D8D0, 0x4A6A8A)[n % 5]); k.face(a - w * .42f, a + w * .42f, f - .002f, h + t * .08f, h + t * (.3f + n % 4 * .06f), intArrayOf(0x3E6E8E, 0x8A5A3A, 0x4E7A4A, 0xA84A4A)[n % 4]); k.disc(a + w * .15f, f - .004f, h + t * .7f, w * .1f, 0xF6E6A8, 0f, 8) } }
            "bust" -> { k.rod(a, e, h, w * .35f, h + t * .15f, w * .3f, 0x6A5A4A, K.WOOD, 8); k.rod(a, e, h + t * .15f, w * .4f, h + t * .55f, w * .3f, c, K.MARBLE, 9); k.ball(a, e, h + t * .78f, w * .28f, c, K.MARBLE, t * .2f, 9, 6) }
            "radio" -> { k.item(a, e, w, d, h, h + t, c, K.WOOD); k.face(a - w * .42f, a + w * .1f, e - d / 2 - .003f, h + t * .15f, h + t * .85f, 0xD8C8A0, K.PAPER); k.disc(a + w * .28f, e - d / 2 - .006f, h + t * .3f, t * .12f, 0xC9A45A, K.PANEL, 8); k.disc(a + w * .28f, e - d / 2 - .006f, h + t * .7f, t * .12f, 0xC9A45A, K.PANEL, 8) }
            "gramo" -> { k.item(a, e, w * .8f, d * .8f, h, h + t * .3f, 0x6E4A2E, K.WOOD); m.limb(k.x(a, e), k.y(a, e), k.z + h + t * .4f, k.x(a - w * .1f, e - d * .3f), k.y(a - w * .1f, e - d * .3f), k.z + h + t, .03f, .03f, w * .45f, w * .45f, 10, c, K.PANEL, false) }
            "washer" -> { k.item(a, e, w, d, h + .03f, h + t, c, K.PLASTER); k.face(a - w / 2, a + w / 2, e - d / 2 - .003f, h + t * .84f, h + t * .97f, 0xE0E4E6); k.disc(a, e - d / 2 - .008f, h + t * .44f, w * .33f, 0x9AA2A8, K.PANEL, 14); k.disc(a, e - d / 2 - .014f, h + t * .44f, w * .25f, 0x24303A, K.GLASS, 14); k.disc(a + w * .32f, e - d / 2 - .01f, h + t * .9f, .03f, 0x3A3E44, 0f, 8); k.face(a - w * .4f, a - w * .1f, e - d / 2 - .006f, h + t * .87f, h + t * .94f, 0x3A8AC0, K.GLOW) }
            "fridge" -> { k.item(a, e, w, d, h + .04f, h + t, c, K.PANEL); k.face(a - w / 2, a + w / 2, e - d / 2 - .003f, h + t * .36f, h + t * .37f, 0x3A3E44); for (o in 0..1) k.box(a - w * .38f, e - d / 2 - .02f, .02f, .03f, h + t * (if (o == 0) .1f else .42f), h + t * (if (o == 0) .32f else .7f), 0x5A6066) }
            "stove" -> { k.item(a, e, w, d, h + .04f, h + t, c, K.PLASTER); k.face(a - w * .4f, a + w * .4f, e - d / 2 - .004f, h + t * .15f, h + t * .7f, 0x1E2226, K.GLASS); k.top(a - w * .46f, a + w * .46f, e - d * .46f, e + d * .46f, h + t + .004f, 0x17181B); for (i in 0 until 4) k.disc(a + (i - 1.5f) * w * .2f, e - d / 2 - .008f, h + t * .85f, .025f, 0x3A3E44, 0f, 8); for (i in 0 until 4) k.rod(a + (i % 2 - .5f) * w * .46f, e + (i / 2 - .5f) * d * .46f, h + t, .08f, h + t + .02f, .08f, 0x3A3C40, 0f, 9) }
            "robot" -> { k.rod(a, e, h, w * .5f, h + t, w * .47f, c, K.PANEL, 13); k.disc(a, e - w * .5f, h + t * .5f, .02f, 0x5AD8FF, K.GLOW, 6) }
            "screen" -> { val z0 = h + (if (g.w > .8f) .02f else t * .2f); k.item(a, e, w, .04f, z0, h + t, 0x101114); val l = intArrayOf(0x3A8AC0, 0x4A9A5A, 0xD0704A, 0x8A5AC0, 0x3AA0A0); k.face(a - w * .48f, a + w * .48f, e - .024f, z0 + t * .03f, h + t * .97f, l[n % 5], K.GLOW); k.face(a - w * .48f, a + w * .48f, e - .026f, z0 + t * .03f, z0 + t * .34f, shade(l[(n + 2) % 5], .6f), K.GLOW); k.disc(a + w * .2f, e - .028f, h + t * .72f, t * .1f, 0xFFF0C0, K.GLOW, 9); if (g.w > .8f) k.tube(a - w * .48f, a + w * .48f, e - .031f, z0 + t * .03f, h + t * .97f); if (g.w < .8f) { k.box(a, e + .03f, .05f, .03f, h, h + t * .4f, 0x2B2E32); k.box(a, e, w * .4f, d, h, h + .012f, 0x2B2E32) } }
            "laptop" -> { k.item(a, e, w, d, h, h + .018f, c, K.PANEL); k.top(a - w * .42f, a + w * .42f, e - d * .1f, e + d * .36f, h + .02f, 0x2B2E32); k.item(a, e + d * .5f, w, .014f, h + .015f, h + t, c, K.PANEL); k.face(a - w * .46f, a + w * .46f, e + d * .5f - .01f, h + .03f, h + t * .95f, intArrayOf(0x5AB0F0, 0xF08A5A, 0x7AD08A, 0xC88AF0)[n % 4], K.GLOW) }
            "phone" -> { k.item(a, e, w * .3f, d, h, h + t * .3f, 0xE8EAEC); k.item(a, e, w, .012f, h + t * .08f, h + t, c, K.PANEL); k.face(a - w * .45f, a + w * .45f, e - .008f, h + t * .12f, h + t * .96f, intArrayOf(0x5AB0F0, 0xF08A5A, 0x7AD08A, 0xC88AF0, 0xF0C84A)[n % 5], K.GLOW) }
            "speaker" -> { k.item(a, e, w, d, h, h + t, c, K.PLASTER); k.disc(a, e - d / 2 - .004f, h + t * .34f, w * .36f, 0x5A5E62, K.PANEL, 12); k.disc(a, e - d / 2 - .007f, h + t * .34f, w * .15f, 0x17181B, 0f, 8); k.disc(a, e - d / 2 - .004f, h + t * .78f, w * .17f, 0x5A5E62, K.PANEL, 9) }
            "camera" -> { k.item(a, e, w, d * .5f, h, h + t * .75f, c, K.PLASTER); k.item(a, e, w * .4f, d * .4f, h + t * .75f, h + t, c); k.disc(a, e - d * .55f, h + t * .38f, t * .3f, 0x5A6A7A, K.GLASS, 10); k.bar(a, e - d * .55f, h + t * .38f, a, e - d * .1f, h + t * .38f, t * .32f, 0x17181B, 0f, 9) }
            "tool" -> { k.item(a, e, w * .3f, d * .7f, h, h + t * .56f, c, K.PLASTER); if (g.w > .12f) k.item(a, e, w, d * .2f, h + t * .3f, h + t, 0xC4CACF, K.PANEL) else { k.item(a, e, .014f, .014f, h + t * .56f, h + t * .82f, 0xAEB6BC, K.PANEL); k.item(a, e, w, d, h + t * .82f, h + t, 0x8E969C, K.PANEL) } }
            "tap" -> { k.rod(a, e, h, .03f, h + t * .8f, .024f, c, K.PANEL, 7); k.bar(a, e, h + t * .8f, a, e - d * .7f, h + t * .72f, .016f, c, K.PANEL); k.box(a, e, w * .8f, .02f, h + t * .85f, h + t, c, K.PANEL) }
            "basin" -> { k.rod(a, e, h, w * .22f, h + t, w * .48f, c, K.PANEL, 12, false); k.rod(a, e, h + t * .8f, w * .4f, h + t * .81f, w * .4f, 0xD8E4E8, 0f, 12) }
            "fan" -> { k.rod(a, e, h, w * .3f, h + .02f, w * .3f, c, 0f, 9); k.rod(a, e, h, .015f, h + t * .5f, .015f, c, 0f, 5); k.ring(a, e, h + t * .7f, w * .36f, .012f, 0xAEB6BC, true, 12); for (i in 0 until 3) { val b = i * 2.094f; k.bar(a, e, h + t * .7f, a + cos(b) * w * .3f, e, h + t * .7f + sin(b) * w * .3f, .03f, 0x5A8AB0) } }
            "key" -> { k.disc(a, e - .01f, h + t * .72f, w * .5f, c, K.PANEL, 8); k.face(a - .006f, a + .006f, e - .012f, h, h + t * .7f, c, K.PANEL) }
            "lock" -> { k.item(a, e, w, d * .6f, h, h + t * .6f, c, K.PANEL); k.ring(a, e, h + t * .62f, w * .3f, .009f, 0xAEB6BC, true, 9) }
            "ladder" -> { for (o in floatArrayOf(-.42f, .42f)) k.item(a + o * w, e, .045f, .03f, h, h + t, c, K.PANEL); val r = max(2, (t / .3f).toInt()); for (i in 1..r) k.item(a, e, w * .8f, .025f, h + t * i / (r + 1), h + t * i / (r + 1) + .025f, c, K.PANEL) }
            "plant" -> { k.rod(a, e, h, w * .24f, h + t * .28f, w * .32f, intArrayOf(0xB56A42, 0xF1EFEA, 0x3A3E44, 0x8A9A8A)[n % 4], K.PLASTER, 9); val r = t * .4f; StreetShapes.bush(m, k.x(a, e), k.y(a, e), k.z + h + t * .26f, r.coerceAtMost(w * .75f), n); if (t > .9f) { k.rod(a, e, h + t * .28f, .025f, h + t * .7f, .02f, 0x6A5038, K.WOOD, 5); for (i in 0 until 4) k.ball(a + cos(i * 1.57f) * w * .25f, e + sin(i * 1.57f) * w * .25f, h + t * (.72f + i % 2 * .14f), w * .36f, c, K.LEAF, w * .3f, 7, 4) } }
            "cactus" -> { k.rod(a, e, h, w * .32f, h + t * .35f, w * .4f, intArrayOf(0xB56A42, 0xF1EFEA, 0xE0B24A)[n % 3], K.PLASTER, 8); k.ball(a, e, h + t * .6f, w * .3f, c, K.PLASTER, t * .34f, 8, 5); if (n % 3 == 0) k.ball(a, e, h + t * .95f, .018f, 0xE0508A, 0f, .018f, 5, 3) }
            "bouquet" -> { k.rod(a, e, h, w * .28f, h + t * .46f, w * .36f, 0x9AA6AC, K.PANEL, 9, false); k.ball(a, e, h + t * .6f, w * .46f, 0x4C7A3A, K.LEAF, t * .2f, 8, 4); for (i in 0 until 9) { val b = i * 2.4f; val r = w * (.12f + i % 3 * .14f); k.ball(a + cos(b) * r, e + sin(b) * r, h + t * (.82f + (i % 3) * .04f), .036f, if (i % 4 == 0) 0xF6F0E4 else c, 0f, .032f, 6, 3) } }
            "cage" -> { k.box(a, e, w, d, h, h + .04f, c); k.box(a, e, w, d, h + t * .85f, h + t * .88f, c); for (i in 0..8) { val o = -w / 2 + w * i / 8; for (f in floatArrayOf(-1f, 1f)) k.item(a + o, e + f * d / 2, .008f, .008f, h, h + t * .86f, c) }; k.bar(a, e, h + t * .88f, a, e, h + t, .012f, c); k.ball(a, e, h + t * .4f, .04f, 0xF2D13A, 0f, .055f, 6, 4) }
            "tank" -> { k.box(a, e, w, d, h, h + .03f, 0x17181B); k.face(a - w / 2, a + w / 2, e + d * .3f, h + .03f, h + t, 0x2A8AC0, K.GLOW); k.top(a - w / 2, a + w / 2, e - d / 2, e + d / 2, h + .05f, 0xD8C49A, K.EARTH); for (i in 0 until 6) { val x = a - w * .4f + mix(n, i) % 100 / 100f * w * .8f; val z = h + t * (.25f + mix(n, i + 9) % 60 / 100f); k.ball(x, e, z, .026f, intArrayOf(0xFF8A2A, 0xF2D13A, 0xE8E8F0, 0xE0408A)[i % 4], K.GLOW, .018f, 6, 4) }; for (i in 0 until 3) k.rod(a + (i - 1f) * w * .3f, e + d * .1f, h + .05f, .02f, h + t * (.5f + i % 2 * .2f), .004f, 0x3F8A3A, 0f, 5); k.box(a, e, w * 1.02f, d * 1.02f, h + t, h + t + .05f, 0x17181B); for (o in floatArrayOf(-.5f, .5f)) k.box(a + o * w, e - d / 2, .012f, .012f, h, h + t, 0x17181B) }
            "ball" -> { k.ball(a, e, h + t / 2, w / 2, c, K.PANEL, t / 2, 9, 6); if (w > .15f) k.ring(a, e, h + t / 2, w * .49f, .006f, pale, n % 2 == 0, 10) }
            "books" -> { var o = -w / 2; var i = 0; while (o < w / 2 - .02f) { val bw = .024f + mix(n + i, 3) % 24 / 1000f; val bh = t * (.72f + mix(n + i, 7) % 28 / 100f); val bc = g.cols[mix(n + i, 5) % g.cols.size]; k.item(a + o + bw / 2, e, bw, d, h, h + bh, bc); if (i % 2 == 0) k.face(a + o + bw * .2f, a + o + bw * .8f, e - d / 2 - .002f, h + bh * .62f, h + bh * .8f, 0xE8D8A0); o += bw + .002f; i++ } }
            "mag" -> { k.item(a, e, w, max(.012f, d), h, h + t, c); val f = e - max(.012f, d) / 2 - .002f; k.face(a - w * .42f, a + w * .42f, f, h + t * .72f, h + t * .92f, pale); if (g.w > .3f) { k.disc(a, f - .001f, h + t * .4f, w * .28f, 0x17181B, 0f, 12); k.disc(a, f - .003f, h + t * .4f, w * .08f, c2, 0f, 8) } else k.face(a - w * .3f, a + w * .3f, f, h + t * .15f, h + t * .6f, c2) }
            "pens" -> { k.rod(a, e, h, w * .4f, h + t * .55f, w * .4f, 0x3A3E44, 0f, 8, false); for (i in 0 until 5) k.item(a + (i - 2) * w * .14f, e + (i % 2 - .5f) * w * .3f, .008f, .008f, h + t * .3f, h + t * (.85f + i % 2 * .15f), g.cols[(n + i) % g.cols.size]) }
            "globe" -> { k.rod(a, e, h, w * .32f, h + t * .1f, w * .26f, if (g.h < .2f) 0x6E4A2E else 0x5A4030, K.WOOD, 9); k.ball(a, e, h + t * .58f, w * .42f, if (g.h < .2f) 0xDCEAF2 else 0x4A8AC0, K.PANEL, w * .42f, 11, 7); k.ball(a - w * .06f, e - w * .1f, h + t * .62f, w * .34f, 0x7AA05A, K.PLASTER, w * .3f, 8, 5) }
            "bear" -> { k.ball(a, e, h + t * .28f, w * .4f, c, K.PLASTER, t * .3f, 8, 5); k.ball(a, e, h + t * .7f, w * .32f, c, K.PLASTER, t * .22f, 8, 5); for (o in floatArrayOf(-1f, 1f)) { k.ball(a + o * w * .25f, e, h + t * .9f, w * .11f, shade(c, .8f), K.PLASTER, w * .11f, 6, 4); k.ball(a + o * w * .3f, e - d * .4f, h + t * .1f, w * .15f, shade(c, .9f), K.PLASTER, w * .13f, 6, 4) }; k.ball(a, e - w * .3f, h + t * .65f, w * .1f, 0xF0E0C8, K.PLASTER, w * .08f, 6, 4) }
            "doll" -> { k.rod(a, e, h, w * .45f, h + t * .55f, w * .2f, c, K.PLASTER, 8); k.ball(a, e, h + t * .75f, w * .26f, 0xF0C8A8, 0f, t * .14f, 7, 5); k.ball(a, e + w * .06f, h + t * .82f, w * .28f, intArrayOf(0x3A2A1E, 0xE8C24A, 0xA8442E)[n % 3], 0f, t * .13f, 7, 4) }
            "toycar" -> { k.item(a, e, w, d, h + t * .25f, h + t * .6f, c, K.PANEL); k.item(a, e + d * .05f, w * .8f, d * .5f, h + t * .6f, h + t, 0x9FC2CC, K.GLASS); for (o in floatArrayOf(-1f, 1f)) for (p in floatArrayOf(-.3f, .3f)) k.box(a + o * w * .45f, e + p * d, w * .16f, d * .2f, h, h + t * .45f, 0x17181B) }
            "guitar" -> { val b = h; k.ball(a, e, b + t * .2f, w * .5f, c, K.PANEL, t * .18f, 11, 5); k.ball(a, e, b + t * .42f, w * .37f, c, K.PANEL, t * .12f, 10, 5); k.disc(a, e - w * .5f + .005f, b + t * .32f, w * .14f, 0x17120E, 0f, 9); k.item(a, e - .06f, .05f, .03f, b + t * .4f, b + t * .9f, 0x3A2418, K.WOOD); k.item(a, e - .06f, .08f, .03f, b + t * .9f, b + t, 0x3A2418, K.WOOD) }
            "drum" -> { k.rod(a, e, h, w * .5f, h + t, w * .5f, c, K.PANEL, 14, false); k.rod(a, e, h + t, w * .5f, h + t + .005f, w * .5f, 0xF6F2E8, 0f, 14); k.rod(a, e, h + t * .9f, w * .52f, h + t, w * .52f, 0xC4CACF, K.PANEL, 14, false); k.rod(a + w * .7f, e, h, .01f, h + t * 1.9f, .01f, 0xAEB6BC, K.PANEL, 5); k.rod(a + w * .7f, e, h + t * 1.9f, w * .4f, h + t * 1.93f, .02f, 0xD9B45A, K.PANEL, 12) }
            "piano" -> { k.item(a, e + d * .15f, w, d * .7f, h, h + t, 0x17181B, K.PANEL); k.item(a, e - d * .3f, w * .96f, d * .5f, h + t * .55f, h + t * .66f, 0x17181B, K.PANEL); k.top(a - w * .46f, a + w * .46f, e - d * .53f, e - d * .22f, h + t * .665f, 0xF6F4EE); for (i in 0 until 24) if (i % 7 != 2 && i % 7 != 6) k.item(a - w * .44f + i * w * .037f, e - d * .3f, w * .018f, d * .2f, h + t * .66f, h + t * .685f, 0x101012) }
            "ring" -> { k.item(a, e, w, d, h, h + t * .5f, 0x2A2A44, K.PLASTER); k.ring(a, e, h + t * .75f, w * .24f, .006f, c, true, 9, K.PANEL); k.ball(a, e, h + t * 1.15f, .008f, 0xF4FAFF, K.GLOW, .008f, 5, 3) }
            "neck" -> { k.rod(a, e, h, w * .5f, h + t * .5f, w * .34f, 0x2A2A44, K.PLASTER, 9); k.rod(a, e, h + t * .5f, w * .34f, h + t, w * .16f, 0x2A2A44, K.PLASTER, 9); k.ring(a, e - w * .08f, h + t * .5f, w * .36f, .008f, c, false, 12, K.PANEL); k.ball(a, e - w * .46f, h + t * .42f, .014f, if (n % 2 == 0) 0xC4283A else 0xE8F4FF, K.GLOW, .018f, 6, 4) }
            "watch" -> { k.item(a, e, w * .5f, d, h, h + t * .4f, 0xF1EFEA, K.PLASTER); k.disc(a, e - d * .4f, h + t * .6f, w * .34f, c, K.PANEL, 10); k.disc(a, e - d * .4f - .004f, h + t * .6f, w * .26f, if (n % 2 == 0) 0xFAF8F2 else 0x1E2A3A, 0f, 10); k.item(a, e, w * .3f, .02f, h, h + t * 1.2f, 0x4A3226) }
            "glasses" -> { for (o in floatArrayOf(-.26f, .26f)) { k.disc(a + o * w, e, h + t * .55f, w * .22f, c, 0f, 9); k.disc(a + o * w, e - .003f, h + t * .55f, w * .17f, if (g.cols === HUES["r"]) 0x2A3440 else 0xBFD8E0, K.GLASS, 9); k.item(a + o * 1.8f * w, e + d * .5f, .006f, d, h + t * .55f, h + t * .7f, c) }; k.item(a, e, w * .12f, .006f, h + t * .55f, h + t * .7f, c) }
            "perf" -> { k.item(a, e, w, d, h, h + t * .68f, c, K.PANEL); k.item(a, e, w * .4f, d * .5f, h + t * .68f, h + t, if (n % 2 == 0) 0xD9B45A else 0x2B2E32, K.PANEL) }
            "wig" -> { k.rod(a, e, h, w * .2f, h + t * .3f, w * .14f, 0xEDE6DA, 0f, 8); k.ball(a, e, h + t * .6f, w * .3f, 0xEDD8C4, 0f, t * .3f, 8, 5); k.ball(a, e + w * .08f, h + t * .7f, w * .4f, c, K.PLASTER, t * .32f, 9, 5) }
            "tyre" -> { k.ring(a, e, h + t / 2, w * .38f, w * .115f, 0x232528, true, 16); k.disc(a, e - .01f, h + t / 2, w * .28f, 0xAEB6BC, K.PANEL, 12); k.disc(a, e - .02f, h + t / 2, w * .08f, 0x3A3E44, 0f, 8) }
            "rim" -> { k.ring(a, e, h + t / 2, w * .44f, w * .05f, c, true, 16, K.PANEL); for (i in 0 until 5) { val b = i * 1.2566f; k.bar(a, e, h + t / 2, a + cos(b) * w * .42f, e, h + t / 2 + sin(b) * w * .42f, .03f, c, K.PANEL) } }
            "helmet" -> { k.ball(a, e, h + t * .5f, w * .48f, c, K.PANEL, t * .48f, 11, 7); k.item(a, e - d * .36f, w * .7f, d * .26f, h + t * .42f, h + t * .68f, 0x1E2A34, K.GLASS); k.ring(a, e, h + t * .74f, w * .4f, .012f, c2, false, 10) }
            "trophy" -> { k.item(a, e, w * .6f, w * .6f, h, h + t * .2f, 0x3A2A20, K.WOOD); k.rod(a, e, h + t * .2f, .014f, h + t * .5f, .02f, c, K.PANEL, 6); k.rod(a, e, h + t * .5f, w * .16f, h + t, w * .4f, c, K.PANEL, 10, false); for (o in floatArrayOf(-1f, 1f)) k.ring(a + o * w * .42f, e, h + t * .76f, w * .12f, .008f, c, true, 8, K.PANEL) }
            "gift" -> { k.item(a, e, w, d, h, h + t, c); k.item(a, e, w * .14f, d * 1.02f, h, h + t * 1.01f, c2); k.item(a, e, w * 1.02f, d * .14f, h, h + t * 1.01f, c2); for (o in floatArrayOf(-1f, 1f)) k.ball(a + o * w * .15f, e, h + t * 1.1f, w * .13f, c2, 0f, w * .09f, 6, 4) }
            "balloon" -> for (i in 0 until 3) { val o = (i - 1) * w * .5f; k.ball(a + o, e + i % 2 * .12f, h + t * (.75f + i % 2 * .3f), .13f, g.cols[(n + i) % g.cols.size], K.PANEL, .16f, 9, 6); k.bar(a, e, h, a + o, e + i % 2 * .12f, h + t * (.45f + i % 2 * .3f), .003f, 0xE8E8E8, 0f, 3) }
            "eye" -> { k.disc(a, e - .01f, h + t / 2, w * .5f, 0x1A3AA0, K.PANEL, 12); k.disc(a, e - .013f, h + t / 2, w * .32f, 0xF6F6F2, 0f, 10); k.disc(a, e - .016f, h + t / 2, w * .2f, 0x5AB0E8, 0f, 9); k.disc(a, e - .019f, h + t / 2, w * .09f, 0x101218, 0f, 7) }
            "dumb" -> { k.bar(a - w * .4f, e, h + t / 2, a + w * .4f, e, h + t / 2, .014f, 0xAEB6BC, K.PANEL); for (o in floatArrayOf(-.36f, .36f)) k.item(a + o * w, e, w * .24f, d, h, h + t, c) }
            "racket" -> { k.ring(a, e, h + t * .72f, w * .42f, .012f, c, true, 12); k.face(a - w * .36f, a + w * .36f, e, h + t * .6f, h + t * .86f, 0xE8E8E0, K.PAPER); k.item(a, e, .03f, .03f, h, h + t * .5f, 0x2B2E32) }
            "tent" -> { val f = e - d / 2; val b = e + d / 2; for (o in floatArrayOf(-1f, 1f)) { val p = arrayOf(floatArrayOf(a + o * w / 2, f, h), floatArrayOf(a + o * w / 2, b, h), floatArrayOf(a, b, h + t), floatArrayOf(a, f, h + t)); val r = if (o > 0) p else arrayOf(p[1], p[0], p[3], p[2]); m.quad(k.x(r[0][0], r[0][1]), k.y(r[0][0], r[0][1]), k.z + r[0][2], k.x(r[1][0], r[1][1]), k.y(r[1][0], r[1][1]), k.z + r[1][2], k.x(r[2][0], r[2][1]), k.y(r[2][0], r[2][1]), k.z + r[2][2], k.x(r[3][0], r[3][1]), k.y(r[3][0], r[3][1]), k.z + r[3][2], c, K.PLASTER) }; m.quad(k.x(a - w / 2, f), k.y(a - w / 2, f), k.z + h, k.x(a + w / 2, f), k.y(a + w / 2, f), k.z + h, k.x(a + .01f, f), k.y(a + .01f, f), k.z + h + t, k.x(a - .01f, f), k.y(a - .01f, f), k.z + h + t, shade(c, .8f)) }
            "wheelchair" -> { for (o in floatArrayOf(-1f, 1f)) { val s1 = k.at(a + o * w * .46f, e, 1); s1.ring(0f, 0f, h + .3f, .28f, .016f, 0x232528, true, 14); s1.disc(0f, 0f, h + .3f, .05f, 0xAEB6BC, K.PANEL, 8); k.item(a + o * w * .4f, e, .03f, d * .5f, h + .62f, h + .66f, 0x2B2E32); k.rod(a + o * w * .4f, e + d * .24f, h + .3f, .014f, h + t, .014f, 0xAEB6BC, K.PANEL, 5) }; k.box(a, e, w * .74f, d * .46f, h + .44f, h + .5f, c); k.box(a, e + d * .23f, w * .74f, .04f, h + .5f, h + t * .95f, c); k.box(a, e - d * .42f, w * .6f, d * .16f, h + .1f, h + .13f, 0x2B2E32) }
            "basket" -> { k.rod(a, e, h, w * .34f, h + t * .6f, w * .48f, c, K.RAIL, 11, false); k.rod(a, e, h + .01f, w * .4f, h + t * .5f, w * .44f, shade(c, .8f), K.PAPER, 11); k.bar(a - w * .45f, e, h + t * .6f, a, e, h + t, .012f, c); k.bar(a, e, h + t, a + w * .45f, e, h + t * .6f, .012f, c) }
            else -> k.item(a, e, w, d, h, h + t, c)
        }
    }
}
