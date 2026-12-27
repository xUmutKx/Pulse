package com.umutk.pulse.extras.maps

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** A place in the street where a dare begins; [nx], [ny] is the crossing it belongs to. */
internal class SDare(val kind: Int, val x: Float, val y: Float, val nx: Float, val ny: Float, val key: String)
/** One of those who race against the player. */
internal class SRival(val car: SCar, val lane: Float, val skill: Float) { var s = 0f; var far = 0; /** Where beside the middle there is room, and where it is now. */ var way = lane; var now = lane; var look = 0f }
/** A dare under way. [aims] are what gold, silver and bronze take: seconds, points, km/h or places. */
internal class SDared(val of: SDare, val route: SRoute?, val gates: List<FloatArray>, val aims: IntArray) { var gate = 0; var time = 0f; var count = 3.4f; var score = 0f; var s = 0f; var place = 1; var left = 0f; val rivals = ArrayList<SRival>() }
/** What the screen tells of it. */
internal class SBoard(val kind: Int, val count: Int, val clock: String, val part: String, val aim: Int, val urgent: Boolean)
internal class SPrize(val kind: Int, val medal: Int, val line: String, val xp: Int, val money: Int, val best: Boolean, val again: SDare)
internal class SPop(val text: String, val points: Int, val bad: Boolean, val at: Long)
/** One of today's goals. */
internal class SGoal(val id: String, val name: String, val icon: String, val have: Int, val want: Int, val pay: Int)

/** What makes the streets a game: races, drifting, runs, points for daring driving, patrol cars that give chase, stars to pick up, goals for the day and a level that grows with all of it. */
internal class StreetThrill(private val sp: android.content.SharedPreferences) {
    // ---------------------------------------------------------------- kept on the phone
    var xp by mutableIntStateOf(sp.getInt("sg_xp", 0)); private set
    /** Whether patrol cars care. */ var cops by mutableStateOf(sp.getBoolean("sg_cops", true)); private set
    /** Whether the signs, stars and points show at all. */ var on by mutableStateOf(sp.getBoolean("sg_thrill", true)); private set
    private val medals = HashMap<String, Int>().also { m -> (sp.getString("sg_medals", "") ?: "").split(',').forEach { val k = it.substringBefore('='); if ('=' in it) m[k] = it.substringAfter('=').toIntOrNull() ?: 0 } }
    private var day = sp.getInt("sg_day", 0); private val got = HashSet<String>((sp.getString("sg_stars", "") ?: "").split(',').filter { it.isNotEmpty() })
    private val counts = HashMap<String, Float>().also { m -> (sp.getString("sg_counts", "") ?: "").split(',').forEach { if ('=' in it) m[it.substringBefore('=')] = it.substringAfter('=').toFloatOrNull() ?: 0f } }
    private val paid = HashSet<String>((sp.getString("sg_paid", "") ?: "").split(',').filter { it.isNotEmpty() }); private var dirty = 0f

    // ---------------------------------------------------------------- what the screen shows
    var offer by mutableStateOf<SDare?>(null); private set
    /** What gold, silver and bronze take there. */ var asks by mutableStateOf(IntArray(0)); private set
    var board by mutableStateOf<SBoard?>(null); private set
    var prize by mutableStateOf<SPrize?>(null)
    var pops by mutableStateOf<List<SPop>>(emptyList()); private set
    /** The points gathered in one go, how often they count, and how much time is left to add to them. */
    var chain by mutableIntStateOf(0); private set
    var times by mutableIntStateOf(1); private set
    var hold by mutableFloatStateOf(0f); private set
    var stars by mutableIntStateOf(0); private set
    /** Nobody of them sees the player any more. */ var lost by mutableStateOf(false); private set
    /** From 0 to 1: they have nearly got one. */ var nearly by mutableFloatStateOf(0f); private set
    var fuel by mutableFloatStateOf(.5f); private set
    /** The finger is on the button. */ @Volatile var push = false
    val goals: List<SGoal> get() { counted; return todays() }
    private var counted by mutableIntStateOf(0)

    // ---------------------------------------------------------------- for the street
    var dares: List<SDare> = emptyList(); private set
    var now: SDared? = null; private set
    class Star(val x: Float, val y: Float, val key: String)
    var gold: List<Star> = emptyList(); private set
    private var of: SWorld? = null; private var ways: SWays? = null; private var walks: SWays? = null; private val rnd = Random(System.nanoTime())
    private val o = FloatArray(4); private val at = FloatArray(2)

    // ================================================================ the level
    val level get() = levelOf(xp)
    private fun levelOf(x: Int): Int { var l = 1; while (need(l + 1) <= x) l++; return l }
    /** The points at which level [l] begins. */
    private fun need(l: Int) = 50 * (l - 1) * (l + 2)
    val part: Float get() { val l = level; return (xp - need(l)) / (need(l + 1) - need(l)).toFloat() }
    val rank: String get() = when (level) { in 0..2 -> tr("Newcomer", "Acemi"); in 3..5 -> tr("Local", "Mahalleli"); in 6..9 -> tr("Street-wise", "Sokak kurdu"); in 10..14 -> tr("Driver", "Usta şoför"); in 15..21 -> tr("Star", "Yıldız"); in 22..30 -> tr("Champion", "Şampiyon"); else -> tr("Legend", "Efsane") }
    val gilt get() = medals.values.count { it == 3 }
    val silver get() = medals.values.count { it == 2 }
    val bronze get() = medals.values.count { it == 1 }
    fun best(d: SDare) = medals[d.key] ?: 0
    private fun gain(g: StreetPlay, n: Int) { if (n <= 0) return; val was = level; xp += n; val l = level; if (l > was) { val m = 40 + l * 20; g.set.errands.earn(m); say(tr("Level $l", "Seviye $l"), 0, false); say("+₺$m", 0, false); StreetSound.hit(13, .8f) }; dirty = min(dirty, 2f).coerceAtLeast(.5f) }
    fun police() { cops = !cops; if (!cops) calm(); save() }
    fun show() { on = !on; if (!on) { calm(); dares = emptyList(); gold = emptyList(); offer = null; breakUp() } else of = null; save() }
    private fun save() { sp.edit().putInt("sg_xp", xp).putBoolean("sg_cops", cops).putBoolean("sg_thrill", on).putString("sg_medals", medals.entries.joinToString(",") { it.key + "=" + it.value }).putInt("sg_day", day).putString("sg_stars", got.toList().takeLast(900).joinToString(",")).putString("sg_counts", counts.entries.joinToString(",") { it.key + "=" + it.value }).putString("sg_paid", paid.joinToString(",")).apply() }

    /** Something eaten or drunk gives new strength. */
    fun eat(text: String, much: Float) { fuel = min(1f, fuel + much); say(text, 0, false) }
    private fun say(text: String, points: Int, bad: Boolean) { val t = System.currentTimeMillis(); pops = (pops.filter { t - it.at < 2600 } + SPop(text, points, bad, t)).takeLast(4) }

    // ================================================================ points for daring
    /** Something daring was done: it goes into the chain, which counts the more the longer it is not broken. */
    fun daring(text: String, points: Int) { if (!on) return; chain += points; links++; times = (1 + links / 3).coerceAtMost(5); hold = 1f; fuel = min(1f, fuel + points / 260f); say(text, points, false) }
    private var links = 0
    private fun cash(g: StreetPlay) { if (chain > 0) { val sum = chain * times; gain(g, sum / 8); count(g, "combo", 0f, sum.toFloat()); if (sum >= 400) { val m = sum / 40; g.set.errands.earn(m); say("₺$m", sum, false) } }; chain = 0; links = 0; times = 1; hold = 0f }
    private fun broke() { if (chain > 60) say(tr("Combo lost", "Kombo gitti"), 0, true); chain = 0; links = 0; times = 1; hold = 0f }

    // ================================================================ today's goals
    private class Aim(val id: String, val name: String, val icon: String, val want: Int, val pay: Int)
    private fun aims() = listOf(Aim("miss", tr("Pass cars by a hair", "Araçları kıl payı geç"), "car", 15, 120), Aim("drift", tr("Drift, metres", "Drift at, metre"), "road", 400, 140), Aim("win", tr("Win gold", "Altın madalya kazan"), "flag", 2, 200), Aim("star", tr("Collect stars", "Yıldız topla"), "pinplus", 15, 100), Aim("run", tr("Run, metres", "Koş, metre"), "walk", 900, 90), Aim("drive", tr("Drive, metres", "Araba sür, metre"), "car", 4000, 100),
        Aim("flee", tr("Shake off the patrol", "Polisi atlat"), "lights", 1, 180), Aim("job", tr("Finish jobs", "İş bitir"), "work", 2, 150), Aim("top", tr("Reach km/h", "Hıza ulaş, km/sa"), "bolt", 115, 110), Aim("hop", tr("Jump", "Zıpla"), "jump", 30, 60), Aim("combo", tr("Points in one combo", "Tek komboda puan"), "torch", 900, 160), Aim("dare", tr("Finish dares", "Meydan okuma bitir"), "flag", 4, 130))
    private fun picked(): List<Aim> { val l = aims(); val r = java.util.Random(day * 7919L + 13); return l.shuffled(r).take(3) }
    private fun todays() = picked().map { SGoal(it.id, it.name, it.icon, (counts[it.id] ?: 0f).toInt().coerceAtMost(it.want), it.want, it.pay) }
    /** [add] more of one thing done, or the most of it so far. */
    private fun count(g: StreetPlay, id: String, add: Float, most: Float = 0f) { val was = counts[id] ?: 0f; val v = if (most > 0f) max(was, most) else was + add; if (v == was) return; counts[id] = v; val a = pick.firstOrNull { it.id == id } ?: return; if (v >= a.want && paid.add(id)) { g.set.errands.earn(a.pay); say(a.name, 0, false); say("+₺${a.pay}", 0, false); StreetSound.hit(13, .7f); gain(g, 60); counted++ } }
    private var pick: List<Aim> = emptyList()
    fun jobDone(g: StreetPlay) { count(g, "job", 1f); gain(g, 40) }
    fun hopped(g: StreetPlay) = count(g, "hop", 1f)
    fun trick(name: String) { if (name.isNotEmpty()) daring(name, 35) }
    /** The things of a day begin again with the next. */
    private fun newDay() { val d = ((System.currentTimeMillis() + java.util.TimeZone.getDefault().rawOffset) / 86_400_000L).toInt(); if (d != day) { day = d; got.clear(); counts.clear(); paid.clear(); pick = picked(); counted++; save() } else if (pick.isEmpty()) pick = picked() }

    // ================================================================ what lies in the streets
    private fun enter(g: StreetPlay, w: SWorld) { of = w; val v = SWays(w, false); ways = v; walks = null; hunt = null; huntAge = 0f; newDay()
        fun hash(x: Float, y: Float) = StreetShapes.mix(((g.lon0 + x / g.kx) * 40000).toInt(), ((g.lat0 + y / g.ky) * 40000).toInt())
        val l = ArrayList(dares.filter { hypot(it.x - g.x, it.y - g.y) < 330f })
        for (i in (0 until v.n).filter { v.arms(it) > 0 && hypot(v.x(it) - w.cx, v.y(it) - w.cy) < 200f }.sortedWith(compareBy({ if (v.arms(it) > 2) 0 else 1 }, { hash(v.x(it), v.y(it)) }))) { if (l.size >= 12) break
            val x = v.x(i); val y = v.y(i); if (l.any { hypot(it.nx - x, it.ny - y) < 62f }) continue; val h = hash(x, y); var spot: FloatArray? = null
            for (k in 0 until 24) { val a = (k * 137 + h % 360) * PI.toFloat() / 180f; val r = v.wide(i) / 2 + 1.6f + k * .22f; val px = x + cos(a) * r; val py = y + sin(a) * r; if (!w.free(px, py) || w.wet(px, py) || w.roads.any { it.cars && it.rank >= 2 && StreetShapes.near(it.p, px, py) < it.w / 2 + .5f }) continue; at[0] = px; at[1] = py; if (w.walls.push(at, .8f)) continue; spot = floatArrayOf(px, py); break }
            val q = spot ?: continue; l += SDare(KINDS[h / 7 % KINDS.size], q[0], q[1], x, y, h.toString(36)) }
        dares = l
        val s = ArrayList<Star>(); for (r in w.roads) { if (!r.walk || s.size > 60) continue; for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val h = hash(x0, y0); if (h % 3 != 0) continue; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val d = hypot(dx, dy); if (d < 9f) continue; val t = .25f + h / 3 % 50 / 100f; val e = if (h / 200 % 2 == 0) 1f else -1f; val a = if (r.cars) r.w / 2 + 1.0f else 0f
            val px = x0 + dx * t + dy / d * a * e; val py = y0 + dy * t - dx / d * a * e; if (hypot(px - w.cx, py - w.cy) > 200f || !w.free(px, py) || w.wet(px, py) || s.any { hypot(it.x - px, it.y - py) < 24f }) continue; at[0] = px; at[1] = py; if (w.walls.push(at, .5f)) continue; s += Star(px, py, h.toString(36)) } }
        gold = s.filter { it.key !in got } }

    // ================================================================ a dare
    private class Plan(val key: String, val of: SWorld, val route: SRoute?, val at: Int, val aims: IntArray)
    private var ready: Plan? = null
    /** The way of a dare and what its medals ask for; the last one is kept, so that what was offered is what is driven. */
    private fun plan(g: StreetPlay, d: SDare): Plan? { val w = g.world ?: return null; ready?.let { if (it.key == d.key + d.kind && it.of === w) return it }; val foot = d.kind == RUN; val v = if (foot) walks ?: SWays(w, true).also { walks = it } else ways ?: return null
        val a = v.near(d.nx, d.ny, 40f); if (a < 0) return null; val route = if (d.kind == RACE || d.kind == TIME || foot) { var r: SRoute? = null; var least = 1e9f; for (k in 0..11) { val q = v.route(a, (if (foot) 260f else 760f) * (1f - k / 3 * .14f), (d.key.hashCode() + k) % 2 == 0, Random(d.key.hashCode() + k)) ?: continue; val n = shut(w, q, if (foot) .3f else 1.05f) + k * .4f; if (n < least) { least = n; r = q }; if (n < 1f) break }; r ?: return null } else null
        val pace = g.set.speed.coerceAtLeast(1f)
        val aims = when (d.kind) { RACE -> intArrayOf(1, 2, 3); TIME -> (route!!.end / 11.5f + 3f).let { intArrayOf(it.toInt(), (it * 1.2f).toInt(), (it * 1.5f).toInt()) }; RUN -> (route!!.end / (4.9f * pace) + 1.5f).let { intArrayOf(it.toInt(), (it * 1.2f).toInt(), (it * 1.55f).toInt()) }; DRIFT -> intArrayOf(1500, 900, 400); CHASE -> intArrayOf(35, 60, 95); else -> intArrayOf(112, 95, 75) }
        return Plan(d.key + d.kind, w, route, a, aims).also { ready = it } }
    /** Begins the one the player stands at, or the same once more. */
    fun begin(g: StreetPlay, d: SDare) { if (now != null || g.indoors || g.life.ride != null) return; val p = plan(g, d) ?: return; val foot = d.kind == RUN; val route = p.route; val aims = p.aims; val a = p.at; val v = (if (foot) walks else ways) ?: return
        val run = SDared(d, route, route?.gates(foot) ?: emptyList(), aims); run.left = when (d.kind) { DRIFT -> 50f; SPEED -> 30f; else -> 0f }; prize = null; offer = null; cash(g); calm()
        g.through { if (now != null) return@through; if (foot) { if (g.life.drive != null) g.quit(); route!!.at(1f, o); g.stands(o[0], o[1], route.head(1f)) } else line(g, run, v, a); now = run; fuel = max(fuel, .6f) } }
    /** In how many places something stands in the way. */
    private fun shut(w: SWorld, r: SRoute, wide: Float): Float { var n = 0; var q = 2f; while (q < r.end) { r.at(q, o); at[0] = o[0]; at[1] = o[1]; if (!w.free(o[0], o[1]) || w.walls.push(at, wide) && hypot(at[0] - o[0], at[1] - o[1]) > .35f) n++; q += 2.4f }; return n.toFloat() }
    /** Everybody to the line. */
    private fun line(g: StreetPlay, r: SDared, v: SWays, a: Int) { val life = g.life; val rt = r.route; var x = v.x(a); var y = v.y(a); var h: Float
        if (rt != null) { rt.at(6f, o); x = o[0]; y = o[1]; h = rt.head(6f) } else { val b = v.next(a).maxByOrNull { hypot(v.x(it) - x, v.y(it) - y) } ?: return; h = Math.toDegrees(atan2(v.x(b) - x, v.y(b) - y).toDouble()).toFloat(); val l = hypot(v.x(b) - x, v.y(b) - y); val t = min(8f, l / 2) / l; x += (v.x(b) - x) * t; y += (v.y(b) - y) * t }
        val c = life.drive ?: SCar(StreetShapes.SEDAN, 0xE2462E, x, y, h).also { life.cars.removeAll { q -> q.tag == "own" }; it.mine = true; it.tag = "own"; life.cars += it }
        val gone = life.cars.filter { it !== c && it !== life.ride?.car && !it.mine && (hypot(it.x - x, it.y - y) < 14f || rt != null && near(rt, it.x, it.y) < (if (it.parked) 2.9f else 5f)) }; for (q in gone) { life.traffic.free(q); life.cars.remove(q) }
        c.x = x; c.y = y; c.head = h; c.v = 0f; c.drift = 0f; if (life.drive !== c) g.getIn(c); g.faces(h)
        if (r.of.kind == RACE && rt != null) for (i in 0..2) { val s = 6f + (i + 1) * 7f; rt.at(min(s, rt.end * .3f), o); val side = if (i % 2 == 0) 1.25f else -1.25f; val k = SCar(intArrayOf(StreetShapes.HATCH, StreetShapes.SEDAN, StreetShapes.SUV)[i], intArrayOf(0xF2B705, 0x2E8BE2, 0x2FB56A)[i], o[0] + o[3] * side, o[1] - o[2] * side, rt.head(s)); k.pilot = true; k.tag = "rival"; k.man = 1 + rnd.nextInt(6); life.cars += k; r.rivals += SRival(k, side, .9f + i * .05f + rnd.nextFloat() * .06f).also { it.s = s } } }
    private fun near(r: SRoute, x: Float, y: Float): Float { var m = 1e9f; for (i in 0 until r.x.size - 1) m = min(m, StreetShapes.dist(x, y, r.x[i], r.y[i], r.x[i + 1], r.y[i + 1])); return m }
    /** Gives it up. */
    fun quit() { breakUp(); calm() }
    private fun breakUp() { now?.let { for (q in it.rivals) { q.car.pilot = false; q.car.tag = "gone" } }; now = null; board = null }
    private fun finish(g: StreetPlay, r: SDared, medal: Int, line: String) { breakUp(); calm(); val b = medal > best(r.of); if (b) { medals[r.of.key] = medal }; val x = intArrayOf(10, 45, 75, 120)[medal]; val m = (intArrayOf(0, 30, 60, 100)[medal] * (if (r.of.kind == RACE) 1.5f else 1f) * (if (b) 1f else .5f)).toInt(); if (m > 0) g.set.errands.earn(m); prize = SPrize(r.of.kind, medal, line, x, m, b && medal > 0, r.of); StreetSound.hit(if (medal > 0) 13 else 15, .8f); gain(g, x); if (medal > 0) count(g, "dare", 1f); if (medal == 3) count(g, "win", 1f); save() }
    private fun clock(t: Float) = "%d:%04.1f".format((t / 60).toInt(), t % 60)
    private fun medal(v: Float, a: IntArray, less: Boolean): Int = a.indices.firstOrNull { if (less) v <= a[it] else v >= a[it] }?.let { 3 - it } ?: 0

    private fun dared(g: StreetPlay, r: SDared, dt: Float) { val c = g.life.drive; val foot = r.of.kind == RUN
        if (r.count > 0f) { val was = r.count.toInt(); r.count -= dt; if (r.count.toInt() != was || r.count <= 0f) StreetSound.hit(if (r.count <= 0f) 11 else 12, .8f); c?.let { it.v = 0f }; if (r.count > 0f) return; if (r.of.kind == CHASE) heat = 3f }
        if (if (foot) c != null || g.indoors else c == null) { finish(g, r, 0, tr("Given up", "Vazgeçildi")); return }
        r.time += dt; val px = g.x; val py = g.y
        r.route?.let { w -> r.s = w.along(px, py, r.s); val q = r.gates[r.gate]; val h = q[2] * PI.toFloat() / 180f; val dx = px - q[0]; val dy = py - q[1]; val on = dx * sin(h) + dy * cos(h); val off = abs(dx * cos(h) - dy * sin(h)); if (off < q[3] + 1.6f && on > -1.5f && on < 9f) { r.gate++; StreetSound.hit(11, .5f); if (r.gate < r.gates.size && !foot) fuel = min(1f, fuel + .08f) }
            r.place = 1 + r.rivals.count { it.s > r.s + .5f || it.far == 2 }
            if (r.gate >= r.gates.size) { when (r.of.kind) { RACE -> finish(g, r, (4 - r.place).coerceIn(0, 3), "${r.place}.   " + clock(r.time)); else -> finish(g, r, medal(r.time, r.aims, true), clock(r.time)) }; return }
            if (r.time > (if (r.of.kind == RACE) w.end / 4f + 40f else r.aims[2] * 1.6f + 10f)) { finish(g, r, 0, clock(r.time)); return } }
        when (r.of.kind) {
            DRIFT -> { r.left -= dt; c?.let { if (abs(it.drift) > .1f) r.score += abs(it.drift) * abs(it.v) * dt * 11f }; if (r.left <= 0f) finish(g, r, medal(r.score, r.aims, false), "%,d".format(r.score.toInt())) }
            SPEED -> { r.left -= dt; r.score = max(r.score, abs(c?.v ?: 0f) * 3.6f); if (r.left <= 0f || r.score >= r.aims[0]) finish(g, r, medal(r.score, r.aims, false), "${r.score.toInt()} km/h") }
            CHASE -> if (heat <= 0f) { if (r.time < 1f) heat = 3f else finish(g, r, if (busted) 0 else medal(r.time, r.aims, true), if (busted) tr("Caught", "Yakalandın") else clock(r.time)) } else if (r.time > r.aims[2] + 30f) finish(g, r, 0, clock(r.time)) } }

    // ================================================================ others at the wheel
    /** Steers [c] for the point [tx], [ty] at up to [want] metres a second, round what stands in the way. */
    private fun steer(g: StreetPlay, c: SCar, tx: Float, ty: Float, want: Float, dt: Float) { var dx = tx - c.x; var dy = ty - c.y; val d = hypot(dx, dy).coerceAtLeast(.1f); val ux = c.sn; val uy = c.cs; var slow = want
        for (q in g.life.cars) { if (q === c || q === g.life.drive && c.tag == "police") continue; val ex = q.x - c.x; val ey = q.y - c.y; val on = ex * ux + ey * uy; if (on < 0f || on > 7f + max(0f, c.v) * .9f) continue; val off = ex * uy - ey * ux; val room = c.hw + q.hw + .7f; if (abs(off) > room) continue; val e = if (off > 0f) -1f else 1f; val need = (room - abs(off)) * e * min(1f, d / max(3f, on)); dx += uy * need; dy -= ux * need; if (on < 9f && q.v < c.v) slow = min(slow, max(5f, q.v + 3f)) }
        val a = StreetShapes.turn(c.head, Math.toDegrees(atan2(dx, dy).toDouble()).toFloat())
        if (c.back > 0f) { c.back -= dt; g.life.drive(c, -1f, if (a > 0f) -1f else 1f, false, dt) } else { if (abs(a) > 115f && c.v < 5f) c.back = .9f; val lim = max(4f, slow * (1f - min(.72f, abs(a) / 75f))); g.life.drive(c, if (c.v < lim) 1f else if (c.v > lim + 2f) -1f else 0f, (a / 30f).coerceIn(-1f, 1f), false, dt); if (abs(c.v) < .9f && want > 3f) { c.stuck += dt; if (c.stuck > 1.1f) { c.stuck = 0f; if (c.tag == "police") c.slip = 1.6f else c.back = 1.2f } } else c.stuck = 0f }
        c.level = g.world?.decks?.rise(c.x, c.y, c.sn, c.cs) ?: 0f }
    /** How far beside the middle of the way there is room for a car, as near as can be to where it would like to be. */
    fun lane(here: SWorld, w: SRoute, s: Float, like: Float, half: Float, v: Float): Float { var best = 0f; var least = 1e9f; for (i in 0..12) { val l = -2.7f + i * .45f; var c = abs(l - like) * .35f; if (c >= least) continue; for (k in 0..3) { w.at(min(w.end, s + k * (2.6f + v * .16f)), o); at[0] = o[0] + o[3] * l; at[1] = o[1] - o[2] * l; val bx = at[0]; val by = at[1]; if (!here.free(bx, by)) c += 9f else if (here.walls.push(at, half + .2f)) c += 1f + min(2f, hypot(at[0] - bx, at[1] - by)) * 2f }; if (c < least) { least = c; best = l } }; return best }
    private fun race(g: StreetPlay, r: SDared, dt: Float) { val w = r.route ?: return; for (q in r.rivals) { val c = q.car; if (r.count > 0f) { c.v = 0f; continue }; if (q.far == 2) { steer(g, c, c.x + c.sn * 20f, c.y + c.cs * 20f, 6f, dt); continue }
            q.s = w.along(c.x, c.y, q.s); if (q.s > w.end - 3f) { q.far = 2; continue }; val ahead = 5f + max(0f, c.v) * .55f; w.at(min(w.end, q.s + ahead), o); val here = g.world; var lane = q.lane; val ax = o[0]; val ay = o[1]; val ux = o[2]; val uy = o[3]
            // where the street narrows one keeps clear of what stands at its side
            q.look -= dt; if (here != null && q.look <= 0f) { q.look = .12f; q.way = lane(here, w, q.s, q.lane, c.hw, max(0f, c.v)) }; q.now += (q.way - q.now).coerceIn(-dt * 3.2f, dt * 3.2f); lane = q.now
            val tx = ax + uy * lane; val ty = ay - ux * lane
            // how fast the bends that come allow; those far behind hurry, those far ahead take their time
            var v = 30f; var k = 6f; while (k < 48f) { val a = abs(StreetShapes.turn(w.head(min(w.end - .1f, q.s + k - 6f)), w.head(min(w.end - .1f, q.s + k + 8f)))) * .01745f; if (a > .12f) v = min(v, sqrt(5.2f * 15f / a + 2 * 5.5f * max(0f, k - 6f))); k += 6f }; val aside = (c.x - ax) * uy - (c.y - ay) * ux; if (abs(aside) < w.wide(q.s) / 2f + .6f) c.slip = .3f; val gap = (r.s - q.s).coerceIn(-90f, 90f) / 100f; v *= q.skill * (1f + gap * (if (gap > 0f) .35f else .30f)); c.push = if (gap > .25f) .5f else 0f; steer(g, c, tx, ty, v, dt)
            // one that hangs fast far from the player is set back on the way
            if (abs(c.v) < 1.2f) { q.car.dwell += dt; if (q.car.dwell > (if (g.life.hidden(c.x, c.y)) 2.5f else 5f)) { val to = min(w.end - 8f, q.s + 9f); w.at(to, o); if (hypot(o[0] - g.x, o[1] - g.y) > 6f) { c.x = o[0]; c.y = o[1]; c.head = w.head(to); c.v = 5f; c.back = 0f; c.stuck = 0f }; q.car.dwell = 0f } } else q.car.dwell = 0f } }

    // ================================================================ the patrol
    private var heat = 0f; private var blind = 0f; private var close = 0f; private var busted = false; /** Whether they have had the player in sight at all. */ private var met = false; private var hunt: SWays.Tree? = null; private var huntAge = 0f; private var next = 0f
    /** Something the patrol does not like. */
    private fun wanted(n: Float) { if (!cops || !on || now?.of?.kind == RACE) return; val was = heat; heat = min(5f, heat + n * .6f); if (was < 1f && heat >= 1f) next = 14f }
    private fun calm() { heat = 0f; met = false; blind = 0f; close = 0f; stars = 0; lost = false; nearly = 0f; StreetSound.heard.siren = 0f }
    private fun patrol(g: StreetPlay, dt: Float) { val life = g.life; val cars = life.cars.filter { it.tag == "police" }; val n = heat.toInt()
        if (n < 1) { heat = max(0f, heat - dt * .02f); for (c in cars) { c.pilot = false; c.tag = "gone" }; StreetSound.heard.siren = 0f; return }
        busted = false; val v = ways ?: return; val px = g.x; val py = g.y; val me = life.drive; huntAge -= dt
        if (huntAge <= 0f) { huntAge = 1f; v.near(px, py, 90f).let { hunt = if (it >= 0) v.tree(it) else null } }; val t = hunt
        // more of them come, from where the player does not look
        next -= dt; val want = min(4, n + (if (n > 2) 1 else 0)); if (cars.size < want && next <= 0f && t != null) { next = 1.6f; val l = (0 until v.n).filter { t.far[it] in 48f..150f && hypot(v.x(it) - px, v.y(it) - py) > 38f && life.hidden(v.x(it), v.y(it)) && life.cars.none { c -> hypot(c.x - v.x(it), c.y - v.y(it)) < 6f } }; if (l.isNotEmpty()) { val i = l.sortedBy { t.far[it] }.let { q -> q[rnd.nextInt((q.size + 1) / 2)] }; val b = t.before[i]; if (b >= 0) life.cars += SCar(StreetShapes.SEDAN, 0xF2F4F6, v.x(i), v.y(i), Math.toDegrees(atan2(v.x(b) - v.x(i), v.y(b) - v.y(i)).toDouble()).toFloat()).also { it.tag = "police"; it.pilot = true; it.man = 1 + rnd.nextInt(5); it.v = 12f } } }
        var sees = false; var near = 1e9f; val still = me == null || abs(me.v) < 1.8f
        for (c in cars) { val dx = px - c.x; val dy = py - c.y; val d = hypot(dx, dy); val open = d < 75f && clear(g, c.x, c.y, px, py); if (open) sees = true; near = min(near, d); if (d > 330f) { c.pilot = false; c.tag = "gone"; continue }
            if (open && (d < 45f || t == null)) { val lead = if (me != null) min(1.1f, d / 26f) else 0f; val v0 = me?.v ?: 0f; val s = if (me != null) me.sn * v0 * lead else 0f; val k = if (me != null) me.cs * v0 * lead else 0f; c.push = if (d > 16f) .55f else .1f; val stop = still && d < 9f; if (stop) { c.v *= 1 - min(1f, dt * 4f); steer(g, c, px, py, 0f, dt) } else steer(g, c, px + s, py + k, max(9f, abs(v0) + (if (d > 10f) 9f else 2.5f)), dt) }
            else if (t != null) { // along the streets towards where they are
                // the corner that lies best on the way there, among those it can drive straight to
                c.seekAge -= dt; val near0 = c.seek >= 0 && c.seek < v.n && hypot(v.x(c.seek) - c.x, v.y(c.seek) - c.y) < 7f; if (c.seekAge <= 0f || c.seek >= v.n || near0) { c.seekAge = .5f; val l = (0 until v.n).filter { t.far[it] < 1e8f && hypot(v.x(it) - c.x, v.y(it) - c.y) in 7f..75f }.sortedBy { hypot(v.x(it) - c.x, v.y(it) - c.y) * .94f + t.far[it] }; c.seek = l.take(7).firstOrNull { clear(g, c.x, c.y, v.x(it), v.y(it)) } ?: v.near(c.x, c.y, 90f) }
                val j = c.seek; if (j in 0 until v.n) { val k = t.before[j]; val to = Math.toDegrees(atan2(v.x(j) - c.x, v.y(j) - c.y).toDouble()).toFloat(); val bend = if (k >= 0) abs(StreetShapes.turn(to, Math.toDegrees(atan2(v.x(k) - v.x(j), v.y(k) - v.y(j)).toDouble()).toFloat())) else 0f; val dd = hypot(v.x(j) - c.x, v.y(j) - c.y); c.push = .45f; c.slip = .25f; steer(g, c, v.x(j), v.y(j), min(30f, sqrt((if (bend > 35f) 60f else 500f) + 11f * dd)), dt) } else steer(g, c, px, py, 12f, dt) } }
        if (sees) met = true; val gain = if (!met) .25f else if (near < 45f) .35f else 1f
        blind = if (sees) 0f else blind + dt * gain; lost = met && blind > 1.5f; if (sees) heat = min(5f, heat + dt * .012f)
        StreetSound.heard.siren = (1f - near / 130f).coerceIn(0f, 1f)
        if (near < (if (me != null) 7.5f else 3.4f) && still && !g.indoors) close += dt / 3.2f else close = max(0f, close - dt); nearly = close.coerceIn(0f, 1f)
        if (close >= 1f) { val m = min(g.set.errands.money, 50 * n); if (m > 0) g.set.errands.earn(-m); busted = true; say(tr("Busted", "Yakalandın") + (if (m > 0) "  -₺$m" else ""), 0, true); StreetSound.hit(15, .8f); broke(); calm(); busted = true; for (c in cars) { c.pilot = false; c.tag = "gone" } }
        else if (blind > 7f + n * 2.5f) { val s = n; calm(); say(tr("Shaken off", "Atlattın"), 100 * s, false); gain(g, 40 * s); count(g, "flee", 1f); StreetSound.hit(13, .7f) } }
    private fun clear(g: StreetPlay, ax: Float, ay: Float, bx: Float, by: Float): Boolean { val w = g.world ?: return true; val d = hypot(bx - ax, by - ay); var q = 3f; while (q < d) { if (!w.free(ax + (bx - ax) * q / d, ay + (by - ay) * q / d)) return false; q += 4f }; return true }

    // ================================================================ as time goes by
    /** Told by the game: the car ran into something. */
    fun crash(g: StreetPlay, hard: Float) { if (!on || hard < 3.5f) return; val c = g.life.drive ?: return; broke(); if (now?.count ?: 0f > 0f) return; StreetSound.hit(14, (hard / 14f).coerceIn(.25f, 1f)); if (now?.of?.kind == RACE) return; val q = g.life.cars.firstOrNull { it !== c && !it.pilot && hypot(it.x - c.x, it.y - c.y) < it.hl + c.hl + .8f }; if (q != null && hard > 5f) wanted(.34f) else if (hard > 5f && g.life.cars.any { it.tag == "police" && hypot(it.x - c.x, it.y - c.y) < 7f }) wanted(.4f) }
    /** Somebody's car was got into while others looked on. */
    fun took(g: StreetPlay, c: SCar) { if (c.mine || c.tag == "own" || c.tag == "mine") return; if (g.life.men.count { !it.wild && it.who < 20 && hypot(it.x - c.x, it.y - c.y) < 14f } > 1) wanted(1.05f) }

    private var tell = 0f; private var slid = 0f; private var fast = 0f; private val passed = HashMap<SCar, Float>(); private var clean = 0f; private var ox = 0f; private var oy = 0f
    /** One picture on. The cars of the others are moved here, before the street's own. */
    fun step(g: StreetPlay, dt: Float) { val w = g.world ?: return; if (!on || dt <= 0f) return; val c = g.life.drive; if (of !== w && !w.rough) enter(g, w); c?.push = if (push && fuel > 0f && c != null) { fuel = max(0f, fuel - dt / 4.2f); 1f } else 0f
        if (c == null) push = false; now?.let { race(g, it, dt) }; now?.let { dared(g, it, dt) }; patrol(g, dt); val moved = hypot(g.x - ox, g.y - oy).let { if (it > 4f) 0f else it }; ox = g.x; oy = g.y
        g.life.cars.removeAll { it.tag == "gone" && it !== c && (g.life.hidden(it.x, it.y) || it.dwell > 40f).also { h -> if (!h) { it.dwell += dt; it.v *= 1 - min(1f, dt * 2f) } } }
        if (c != null && (now?.count ?: 0f) <= 0f) { val v = abs(c.v); fuel = min(1f, fuel + dt * (if (v > 12f) .022f else .008f)); count(g, "drive", moved); if (v > 12f) count(g, "top", 0f, v * 3.6f)
            // sliding through a bend
            if (abs(c.drift) > .16f && v > 6f) { slid += v * dt; fuel = min(1f, fuel + dt * .09f); hold = max(hold, .6f) } else if (slid > 0f) { if (slid > 9f) { count(g, "drift", slid); daring("Drift  ${slid.toInt()} m", (slid * 2.2f).toInt().coerceAtMost(260)) }; slid = 0f }
            // by a hair
            if (v > 9f) for (q in g.life.cars) { if (q === c || q.parked && v < 13f || abs(q.x - c.x) > 9f || abs(q.y - c.y) > 9f) continue; val dx = q.x - c.x; val dy = q.y - c.y; val on = dx * c.sn + dy * c.cs; val off = abs(dx * c.cs - dy * c.sn) - c.hw - q.hw; val rel = v - q.v * (q.sn * c.sn + q.cs * c.cs); if (abs(on) < c.hl && off > .05f && off < .95f && rel > 8f && (passed[q] ?: -9f) < tells - 4f) { passed[q] = tells; count(g, "miss", 1f); daring(if (off < .4f) tr("By a hair", "Kıl payı") else tr("Close pass", "Yakın geçiş"), if (off < .4f) 60 else 35) } }
            if (v * 3.6f > 95f) { fast += dt; if (fast > 3f) { fast = 0f; daring(tr("Speeding", "Tam gaz"), 40) } } else fast = 0f }
        else if (!g.indoors && g.life.ride == null && moved > 0f && moved / dt > 3f && moved / dt < 12f) count(g, "run", moved)
        shutAge -= dt; if (shutAge <= 0f || shutIn !== w) { shutAge = .4f; shutIn = w; now?.route?.let { r -> if (now?.of?.kind != RUN) for (q in g.life.cars.filter { it.parked && !it.mine && it !== c && near(r, it.x, it.y) < 2.9f || !it.parked && !it.pilot && it !== c && it.line == null && it !== g.life.ride?.car && near(r, it.x, it.y) < 5f && (hypot(it.x - g.x, it.y - g.y) > 42f || g.life.hidden(it.x, it.y)) }) { g.life.traffic.free(q); g.life.cars.remove(q) } } }
        tells += dt; if (passed.size > 40) passed.entries.removeAll { it.value < tells - 6f }
        if (hold > 0f) { hold -= dt / 4f; if (hold <= 0f) cash(g) }
        // the stars
        if (!g.indoors && g.z < 2f) { val r = if (c != null) 2.4f else 1.15f; for (s in gold) if (abs(s.x - g.x) < r && abs(s.y - g.y) < r) { gold = gold.filter { it !== s }; got += s.key; g.set.errands.earn(5); count(g, "star", 1f); daring(tr("Star", "Yıldız") + "  +₺5", 15); StreetSound.hit(10, .7f); break } }
        dirty -= dt; if (dirty < -20f) { dirty = 0f; save() }
        tell -= dt; if (tell > 0f) return; tell = .1f
        val s = heat.toInt(); if (stars != s) { if (s > stars) StreetSound.hit(12, .6f); stars = s }; if (System.currentTimeMillis() - (pops.lastOrNull()?.at ?: Long.MAX_VALUE) > 2600) pops = emptyList(); if (counted >= 0 && s0++ % 20 == 0) counted++
        val r = now; board = r?.let { q -> SBoard(q.of.kind, if (q.count > 0f) q.count.toInt().coerceAtLeast(1) else 0, when (q.of.kind) { DRIFT, SPEED -> clock(max(0f, q.left)); else -> clock(q.time) }, when (q.of.kind) { RACE -> "${q.place}/${q.rivals.size + 1}   ${q.gate}/${q.gates.size}"; TIME, RUN -> "${q.gate}/${q.gates.size}"; DRIFT -> "%,d".format(q.score.toInt()); SPEED -> "${q.score.toInt()} km/h"; else -> "" }, when (q.of.kind) { RACE -> (4 - q.place).coerceIn(0, 3); DRIFT, SPEED -> medal(q.score, q.aims, false); else -> medal(q.time, q.aims, true) }, (q.of.kind == DRIFT || q.of.kind == SPEED) && q.left < 8f) }
        val stood = if (r != null || prize != null || g.indoors || g.life.ride != null || s > 0) null else { val reach = if (c != null) 9f else 3.4f; if (c != null && abs(c.v) > 7f) null else dares.minByOrNull { hypot(it.x - g.x, it.y - g.y) }?.takeIf { hypot(it.x - g.x, it.y - g.y) < reach } }
        if (stood !== offer) { if (stood != null) { val p = plan(g, stood); asks = p?.aims ?: IntArray(0); offer = if (p == null) null else stood } else offer = null } }
    private var tells = 0f; private var shutAge = 0f; private var shutIn: SWorld? = null; private var s0 = 0
    /** Where one has to go now, for the little map. */
    fun target(): FloatArray? = now?.let { r -> if (r.count > 0f) null else r.gates.getOrNull(r.gate) }

    companion object { const val RACE = 0; const val TIME = 1; const val DRIFT = 2; const val RUN = 3; const val CHASE = 4; const val SPEED = 5
        private val KINDS = intArrayOf(RACE, TIME, DRIFT, RUN, CHASE, SPEED, RACE, RUN, DRIFT)
        fun name(k: Int) = when (k) { RACE -> tr("Street race", "Sokak yarışı"); TIME -> tr("Time trial", "Zamana karşı"); DRIFT -> "Drift"; RUN -> tr("City run", "Şehir koşusu"); CHASE -> tr("Getaway", "Kaçış"); else -> tr("Top speed", "Son sürat") }
        fun icon(k: Int) = when (k) { RACE -> "flag"; TIME -> "clock"; DRIFT -> "road"; RUN -> "walk"; CHASE -> "lights"; else -> "charge" }
        /** What a medal asks for, in short. */
        fun aim(k: Int, v: Int) = when (k) { RACE -> "$v."; DRIFT -> "%,d".format(v); SPEED -> "$v km/h"; else -> "%d:%02d".format(v / 60, v % 60) } }
}
