package com.umutk.pulse.extras.maps

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * A story one may live through, or leave alone: it begins in the telephone and can be put aside at any time. Every land has its own; the words stand in StreetTale*.kt.
 * A chapter is a row of beats, a beat something to do in the town (go, meet, ride, dance, work, take a picture) and what is said once it is done. What one answers is remembered.
 * Stepped by the game's own thread; the pictures only read, and answer through [StreetPlay.ask].
 */
internal class StreetStory(private val sp: android.content.SharedPreferences) {
    class Opt(val en: String, val tr: String, val gives: String, var reply: Say? = null)
    class Say(val who: String, val en: String, val tr: String, val gives: String, val need: String, val mail: Boolean, val opts: MutableList<Opt> = ArrayList()) { val text get() = tr(en, tr) }
    class Beat(val goal: String, val en: String, val tr: String, val n: Int, /** What is said on the way, while one goes on walking. */ val way: ArrayList<Say> = ArrayList(), val says: ArrayList<Say> = ArrayList())
    class Chapter(val en: String, val tr: String, val beats: ArrayList<Beat> = ArrayList())
    /** One story: where it begins and where it can be played. */
    class Tale(val id: String, val en: String, val tr: String, val lat: Double, val lon: Double, val fits: (Double, Double) -> Boolean, private val parts: () -> List<String>) {
        val chapters: List<Chapter> by lazy { read(parts()) }
        /** It can begin anywhere. */ val anywhere get() = lat == 0.0 && lon == 0.0 }

    /** The story that goes on, or null. */ var tale by mutableStateOf(TALES.firstOrNull { it.id == sp.getString("st_tale", "") }); private set
    /** Put aside for now. */ var paused by mutableStateOf(sp.getBoolean("st_paused", false)); private set
    var chapter by mutableIntStateOf(0); private set
    var beat by mutableIntStateOf(0); private set
    /** What is being said, and what has just been answered to an answer. */ var line by mutableStateOf<Say?>(null); private set
    /** What is said in passing, while one walks: it stops nobody. */ var chat by mutableStateOf<Say?>(null); private set
    /** What is to be done, and how far it is (metres, seconds) or -1. */ var aim by mutableStateOf(""); private set
    var far by mutableIntStateOf(-1); private set
    var part by mutableIntStateOf(0); private set
    /** The title of the chapter that has just begun, for a few seconds. */ var title by mutableStateOf(""); private set
    var done by mutableStateOf((sp.getString("st_done", "") ?: "").split(',').filter { it.isNotEmpty() }.toSet()); private set
    val on get() = tale != null && !paused
    /** One is asked to dance: any room will do. */ val dances get() = on && line == null && now()?.goal == "dance"

    private val marks = HashMap<String, Int>(); private val homes = HashMap<String, DoubleArray>()
    /** Which line of the beat comes next, -1 while its thing is still to be done. */ private var at = -1
    private var spot: DoubleArray? = null; private var spotOf = ""; private var spent = 0f; private var been = 0f; private var lone = 0f; private var titleFor = 0f; private var lx = 0f; private var ly = 0f; private var bought = -1; private var snap = false
    private var man: SWalker? = null; private var reply = false
    /** Those who go along; how many things have been said on the way, and how long the last one still stands. */ private val mates = ArrayList<SWalker>(); private var said = 0; private var chatFor = 0f; private var asked: SWalker? = null; private val askedAll = HashSet<SWalker>(); private var leftX = Float.NaN; private var leftY = 0f; private var leftWho = ""; private var manWho = ""
    init { tale?.let { load(it) } }

    fun now(): Beat? = tale?.chapters?.getOrNull(chapter)?.beats?.getOrNull(beat)
    /** How close somebody is, 0 to 5, for those that count. */
    fun hearts(): List<Pair<String, Int>> = marks.filter { it.value > 0 && it.key in FRIENDS }.map { it.key to it.value.coerceAtMost(8) }.sortedByDescending { it.second }.take(5)
    fun reached(t: Tale): Int = if (t === tale) chapter else (sp.getString("st_${t.id}", "") ?: "").substringBefore(',').toIntOrNull() ?: 0

    private fun load(t: Tale) { val p = (sp.getString("st_${t.id}", "") ?: "").split(','); chapter = p.getOrNull(0)?.toIntOrNull() ?: 0; beat = p.getOrNull(1)?.toIntOrNull() ?: 0; at = (p.getOrNull(2)?.toIntOrNull() ?: -1).let { if (it > 0) it - 1 else it }
        if (chapter >= t.chapters.size) { chapter = 0; beat = 0; at = -1 }; if (beat >= t.chapters[chapter].beats.size) { beat = 0; at = -1 }
        marks.clear(); for (q in (sp.getString("sm_${t.id}", "") ?: "").split(',')) if ('=' in q) marks[q.substringBefore('=')] = q.substringAfter('=').toIntOrNull() ?: 0
        homes.clear(); for (q in (sp.getString("sh_${t.id}", "") ?: "").split(';')) if ('=' in q) { val c = q.substringAfter('=').split(','); val a = c.getOrNull(0)?.toDoubleOrNull(); val o = c.getOrNull(1)?.toDoubleOrNull(); if (a != null && o != null) homes[q.substringBefore('=')] = doubleArrayOf(a, o) }
        fresh() }
    private fun save() { val t = tale; val e = sp.edit().putString("st_tale", t?.id ?: "").putBoolean("st_paused", paused).putString("st_done", done.joinToString(","))
        if (t != null) e.putString("st_${t.id}", "$chapter,$beat,$at").putString("sm_${t.id}", marks.entries.joinToString(",") { "${it.key}=${it.value}" }).putString("sh_${t.id}", homes.entries.joinToString(";") { "${it.key}=${it.value[0]},${it.value[1]}" }); e.apply() }
    private fun fresh() { line = null; chat = null; said = 0; asked = null; askedAll.clear(); reply = false; spot = null; spotOf = ""; spent = 0f; been = 0f; lone = 0f; bought = -1; snap = false; part = 0; far = -1; aim = now()?.let { tr(it.en, it.tr) } ?: "" }

    // ---------------------------------------------------------------- told by the telephone
    /** Begins [t], or takes it up where it was left; [again] from the very start. */
    fun begin(t: Tale, again: Boolean = false) { save(); if (again) sp.edit().putString("st_${t.id}", "").putString("sm_${t.id}", "").putString("sh_${t.id}", "").apply(); tale = t; paused = false; load(t); if (beat == 0 && at < 0) head(); save() }
    fun pause() { paused = !paused; line = null; chat = null; if (at >= 0) at = max0(at - 1); reply = false; save() }
    private fun max0(n: Int) = if (n < 0) 0 else n
    private fun head() { val c = tale?.chapters?.getOrNull(chapter) ?: return; title = tr(c.en, c.tr); titleFor = 5f }
    /** Where the next thing is on the earth. */ fun place(): DoubleArray? = if (line != null) null else spot ?: now()?.goal?.let { fixed(it) }
    private fun fixed(goal: String): DoubleArray? = if (!goal.startsWith("spot:")) null else goal.substringAfter(':').substringBefore(':').split(',').let { l -> val a = l.getOrNull(0)?.toDoubleOrNull(); val o = l.getOrNull(1)?.toDoubleOrNull(); if (a == null || o == null) null else doubleArrayOf(a, o) }
    fun target(g: StreetPlay): FloatArray? = if (!on) null else place()?.let { floatArrayOf(((it[1] - g.lon0) * g.kx).toFloat(), ((it[0] - g.lat0) * g.ky).toFloat()) }
    fun snapped() { snap = true }

    // ---------------------------------------------------------------- what is said
    private fun met(need: String): Boolean { if (need.isEmpty()) return true; val k = need.indexOfFirst { it == '>' || it == '<' }; if (k < 0) return true; val v = marks[need.substring(0, k)] ?: 0; val n = need.substring(k + 1).toIntOrNull() ?: 0; return if (need[k] == '>') v > n else v < n }
    private fun give(g: StreetPlay, s: String) { for (q in s.split(' ')) { val k = q.indexOfFirst { it == '+' || it == '-' }; if (k <= 0) continue; val n = q.substring(k).toIntOrNull() ?: continue; val id = q.substring(0, k); if (id == "para") g.set.errands.earn(n) else marks[id] = (marks[id] ?: 0) + n } }
    /** The next line, or the next beat once all is said. */
    fun next(g: StreetPlay) { if (tale == null || paused) return; val l = line; if (l != null && l.opts.isNotEmpty() && !reply) return; reply = false; say(g) }
    /** The answer number [i] is given. */
    fun choose(g: StreetPlay, i: Int) { val o = line?.opts?.getOrNull(i) ?: return; if (reply) return; give(g, o.gives); val r = o.reply; if (r == null) { save(); say(g) } else { give(g, r.gives); if (r.mail) { g.set.errands.write(called(r.who), r.text); save(); say(g) } else { reply = true; line = r; save() } } }
    private fun say(g: StreetPlay) { val b = now() ?: return
        while (true) { val s = b.says.getOrNull(at); if (s == null) { on(g); return }; at++; if (!met(s.need)) continue; give(g, s.gives); if (s.mail) { g.set.errands.write(called(s.who), s.text); continue }; line = s; save(); return } }
    private fun on(g: StreetPlay) { val t = tale ?: return; line = null; at = -1; val m0 = man; val old = mates.toList() + listOfNotNull(m0); m0?.let { leftX = it.x; leftY = it.y; leftWho = manWho }; clear(g); beat++; val coming = t.chapters.getOrNull(chapter)?.beats?.getOrNull(beat)?.goal ?: ""
        // they go their own way, unless they are wanted again at once
        if (!g.indoors && !coming.startsWith("with:") && !coming.startsWith("meet:")) for (m in old) { m.along = 0; m.fixed = false; m.speed = 1.3f; if (g.life.join(m)) g.life.men += m }
        if (beat >= t.chapters[chapter].beats.size) { beat = 0; chapter++; g.set.thrill.jobDone(g)
            if (chapter >= t.chapters.size) { done = done + t.id; sp.edit().putString("st_${t.id}", "").putString("sm_${t.id}", "").putString("sh_${t.id}", "").apply(); title = tr("The end", "Son") + "  ·  " + tr(t.en, t.tr); titleFor = 8f; tale = null; fresh(); save(); return }
            head() }
        fresh(); save() }

    // ---------------------------------------------------------------- as time goes by
    /** A tenth of a second or so on. [door] is the door of the house one is in; [under] while one is below the ground. */
    fun step(g: StreetPlay, dt: Float, door: SDoor?, under: Boolean = false) { if (titleFor > 0f) { titleFor -= dt; if (titleFor <= 0f) title = "" }
        val t = tale; if (t == null || paused) { clear(g); snap = false; return }
        val b = now() ?: return; val dx = g.x - lx; val dy = g.y - ly; lx = g.x; ly = g.y; val moved = hypot(dx, dy).let { if (it > 6f) 0f else it }
        if (at >= 0) { if (line == null) say(g); man?.let { face(g, it) }; snap = false; return }
        val foot = !under && g.life.drive == null && g.life.ride == null && !g.flying && !g.riding; val shut = under || door != null || g.indoors
        val goal = b.goal; var ok = false
        when {
            goal == "ride" -> { if (g.riding || g.driving || under && g.riding) spent += dt; been += moved; val n = b.n.coerceAtLeast(20); /* where nothing runs, a long walk does as well */ val k = spent / n + (if (foot && !shut) been / (n * 6f) else 0f); part = (k * 100).toInt(); ok = k >= 1f }
            goal == "walk" -> { if (foot && !shut) been += moved; val k = been / b.n.coerceAtLeast(20); part = (k * 100).toInt().coerceAtMost(99); ok = talk(g, b, k, dt, foot && !shut) && k >= 1f }
            goal.startsWith("with:") -> { val near = foot && !shut && company(g, goal.substring(5).split('+')); if (near) been += moved; val k = been / b.n.coerceAtLeast(20); part = (k * 100).toInt().coerceAtMost(99); ok = talk(g, b, k, dt, near) && k >= 1f }
            goal.startsWith("ask:") -> ok = asking(g, b, goal.substring(4).toIntOrNull() ?: b.way.size, dt, foot && !shut, moved)
            goal == "dance" -> { if (g.groove >= 0) spent += dt; part = (spent / b.n.coerceAtLeast(5) * 100).toInt(); ok = part >= 100 }
            goal == "photo" -> ok = snap
            goal == "buy" -> { val n = g.set.errands.bought; if (bought < 0) bought = n; ok = n > bought }
            else -> ok = reach(g, b, dt, door, foot, shut, moved) }
        snap = false; if (ok) { at = 0; part = 0; far = -1; save(); say(g) } }

    private fun clear(g: StreetPlay) { man?.let { g.life.men.remove(it) }; man = null; if (mates.isNotEmpty()) { g.life.men.removeAll(mates.toSet()); mates.clear() }; asked = null }
    /** Shows [s] in passing for as long as it takes to read; one with answers stands longer. */
    private fun utter(g: StreetPlay, s: Say) { give(g, s.gives); if (s.mail) { g.set.errands.write(called(s.who), s.text); return }; chat = s; chatFor = 2.4f + s.text.length * .055f + (if (s.opts.isNotEmpty()) 11f else 0f) }
    /** Takes away what has stood long enough; true while something still stands. */
    private fun stands(dt: Float): Boolean { if (chat == null) return false; chatFor -= dt; if (chatFor > 0f) return true; chat = null; chatFor = .9f; return false }
    /** What is said on the way, spread over it: [k] of it is behind one. True once all of it has been said. */
    private fun talk(g: StreetPlay, b: Beat, k: Float, dt: Float, near: Boolean): Boolean { if (stands(dt)) return false; while (said < b.way.size && !met(b.way[said].need)) said++; if (said >= b.way.size) return true
        if (chatFor > 0f) { chatFor -= dt; return false }; if (near && k >= (said + .12f) / (b.way.size + .2f)) utter(g, b.way[said++]); return false }
    /** The answer number [i] to what was said in passing. */
    fun pick(g: StreetPlay, i: Int) { val o = chat?.opts?.getOrNull(i) ?: return; give(g, o.gives); val r = o.reply; if (r == null) { chat = null; chatFor = .6f } else { chat = null; utter(g, r) }; save() }
    /** Whether those named are here and near; they come up from behind, or go on from where they stood. */
    private fun company(g: StreetPlay, who: List<String>): Boolean { val w = g.world ?: return false; if (w.rough) return false
        for ((i, q) in who.withIndex()) { val old = mates.getOrNull(i); if (old != null && old in g.life.men) continue; val a = Math.toRadians(g.yaw + 180.0 + i * 24); val here = q == leftWho && !leftX.isNaN() && hypot(leftX - g.x, leftY - g.y) < 25f
            val f = if (here) floatArrayOf(leftX, leftY) else free(w, g.x + sin(a).toFloat() * 7f, g.y + cos(a).toFloat() * 7f) ?: floatArrayOf(g.x, g.y); val m = dress(q, f[0], f[1]); face(g, m); m.along = if (i % 2 == 0) 1 else -1; g.life.men += m; if (i < mates.size) mates[i] = m else mates += m }
        leftX = Float.NaN; return mates.isNotEmpty() && mates.any { hypot(it.x - g.x, it.y - g.y) < 9f } }
    /** Goes from one passer-by to the next until [n] have been asked; where nobody is about, somebody comes by after a while. */
    private fun asking(g: StreetPlay, b: Beat, n: Int, dt: Float, out: Boolean, moved: Float): Boolean { fun d(m: SWalker): Float { return hypot(m.x - g.x, m.y - g.y) }
        val a = asked; if (stands(dt)) { if (a != null && d(a) < 7f) { a.wait = 1.2f; if (!a.seated && !a.fixed) face(g, a) }; if (a != null && d(a) > 12f && out) chat = null; return false }
        if (chatFor > 0f) chatFor -= dt; if (said >= n || said >= b.way.size) return true; part = said * 100 / n; if (!out) { spot = null; far = -1; return false }
        var m = a; if (m == null || m in askedAll || m !in g.life.men || d(m) > 75f || m.bus != null) { m = g.life.men.filter { it !in askedAll && it.who < 7 && !it.wild && it.bus == null && it.job != StreetJobs.RIDER && it.along == 0 && it.z < 1f && d(it) < 60f }.minByOrNull { d(it) }; asked = m }
        if (m == null) { spot = null; far = -1; lone += moved; if (lone > 70f) { lone = 0f; utter(g, b.way[said++]) }; return false }
        spot = earth(g, m.x, m.y); far = d(m).toInt(); if (far < 9 && !m.seated && !m.fixed && d(m) > 2.2f) m.wait = max(m.wait, .5f)
        if (d(m) < 2.4f && chatFor <= 0f) { askedAll += m; m.hail = 1.2f; m.wait = 3f; if (!m.seated && !m.fixed) face(g, m); utter(g, b.way[said++]); lone = 0f }; return false }
    private fun max(a: Float, b: Float) = if (a > b) a else b

    private fun reach(g: StreetPlay, b: Beat, dt: Float, door: SDoor?, foot: Boolean, shut: Boolean, moved: Float): Boolean { val p = b.goal.split(':'); val key = "$chapter/$beat"; val w = g.world
        val who = if (p[0] == "meet") p.getOrElse(1) { "" } else if (p[0] == "spot") p.getOrElse(2) { "" } else ""
        val kind = if (p[0] == "meet") p.getOrElse(2) { "any" } else p[0]
        if (p[0] == "spot") { if (spotOf != key) { val f = fixed(b.goal) ?: return true; spot = f; spotOf = key }; val q = here(g, spot!!); val d = hypot(q[0] - g.x, q[1] - g.y); far = d.toInt()
            if (who.isEmpty()) return d < 38f && (foot || g.life.drive?.let { kotlin.math.abs(it.v) < 2f } == true)
            if (w == null || w.rough || d > 110f) return false
            // the point may lie in a wall or in the water: the one who waits stands on the nearest free ground
            if (man == null || man !in g.life.men) { val f = free(w, q[0], q[1]) ?: return d < 38f; spot = earth(g, f[0], f[1]); stand(g, who, f[0], f[1]) }; man?.let { face(g, it) }; return foot && !shut && d < 3.2f }
        // a door of the right kind: one's home and one's school stay the same, the others are looked for near by
        var s = spot
        if (s == null || spotOf != key || kind !in KEEP && here(g, s).let { hypot(it[0] - g.x, it[1] - g.y) } > 700f) { val old = homes[kind]
            if (kind in KEEP && old != null && here(g, old).let { hypot(it[0] - g.x, it[1] - g.y) } < 60_000f) s = old
            else { if (w == null || w.rough) return false; val d = find(g, w, kind); if (d == null) { lone += moved; far = -1; return lone > 160f }; s = earth(g, d.x + d.nx * 1.2f, d.y + d.ny * 1.2f); if (kind in KEEP) homes[kind] = s }
            spot = s; spotOf = key; man?.let { g.life.men.remove(it) }; man = null; save() }
        val q = here(g, s); val d = hypot(q[0] - g.x, q[1] - g.y); far = d.toInt(); val inside = door != null && hypot(q[0] - door.x, q[1] - door.y) < 6f
        if (who.isNotEmpty()) { if (w != null && d < 90f && (man == null || man !in g.life.men)) { val f = free(w, q[0], q[1]); if (f != null) stand(g, who, f[0], f[1]) }; man?.let { face(g, it) }
            return inside || foot && !shut && (man?.let { hypot(it.x - g.x, it.y - g.y) < 2.8f } ?: (d < 3f)) }
        if (inside) far = -1
        if (b.n <= 0) return inside || foot && !shut && d < 2.6f
        if (inside || foot && !shut && d < 2.6f) spent += dt; part = (spent / b.n * 100).toInt(); return spent >= b.n }

    private fun here(g: StreetPlay, p: DoubleArray) = floatArrayOf(((p[1] - g.lon0) * g.kx).toFloat(), ((p[0] - g.lat0) * g.ky).toFloat())
    private fun earth(g: StreetPlay, x: Float, y: Float) = doubleArrayOf(g.lat0 + y / g.ky, g.lon0 + x / g.kx)
    private fun find(g: StreetPlay, w: SWorld, kind: String): SDoor? { fun d(it: SDoor): Float { return hypot(it.x - g.x, it.y - g.y) }
        for (k in listOf(kind) + (ELSE[kind] ?: emptyList()) + "") { val l = w.doors.filter { (k.isEmpty() || k == "any" || it.kind == k) && d(it) > 14f }; if (l.isEmpty()) continue
            return l.filter { d(it) in 45f..230f }.ifEmpty { l }.sortedBy { if (it.name.isBlank()) 1 else 0 }.take(8).random() }
        return null }
    private fun free(w: SWorld, x: Float, y: Float): FloatArray? { for (r in 0..24) for (i in 0 until if (r == 0) 1 else 12) { val a = i * .5236f; val px = x + cos(a) * r * 2f; val py = y + sin(a) * r * 2f; if (w.free(px, py) && !w.wet(px, py) && w.roads.none { it.cars && StreetShapes.near(it.p, px, py) < it.w / 2 + .4f }) return floatArrayOf(px, py) }; return null }
    private fun dress(who: String, x: Float, y: Float): SWalker { val l = LOOKS[who] ?: intArrayOf(StreetShapes.mix(who.hashCode(), 5) % 5, 0x6A7F9A, 0x2C3340); return SWalker(l[0], l[1], l[2], 1f, x, y, 0f).also { it.fixed = true; it.dressed = true } }
    private fun stand(g: StreetPlay, who: String, x: Float, y: Float) { manWho = who; man = dress(who, x, y).also { face(g, it); g.life.men += it } }
    private fun face(g: StreetPlay, m: SWalker) { m.head = Math.toDegrees(atan2(g.x - m.x, g.y - m.y).toDouble()).toFloat() }

    companion object {
        private val KEEP = setOf("home", "school")
        private val ELSE = mapOf("school" to listOf("office", "shop"), "market" to listOf("shop", "cafe"), "cafe" to listOf("restaurant", "shop"), "restaurant" to listOf("cafe", "shop"), "office" to listOf("school", "shop"), "shop" to listOf("market", "cafe"), "pharmacy" to listOf("market", "shop"), "hospital" to listOf("pharmacy", "office"), "hotel" to listOf("home"), "home" to listOf("hotel"))
        /** Body, top and trousers of those one meets; anybody else gets theirs by the name. */
        private val LOOKS = mapOf("Nermin" to intArrayOf(3, 0x7A4A62, 0x3A3440), "Mert" to intArrayOf(1, 0x2F6A4A, 0x2A3140), "Elif" to intArrayOf(4, 0xC9A24A, 0x2B2E38), "Cemil" to intArrayOf(2, 0x5A4A3A, 0x33302C), "Deniz" to intArrayOf(0, 0x3E6E9A, 0x30343C), "Aylin" to intArrayOf(6, 0x31343E, 0x24262C),
            "Dede" to intArrayOf(2, 0x3C4048, 0x4A4238), "Suna" to intArrayOf(3, 0xA8323A, 0x2C2E36), "Naz" to intArrayOf(5, 0x8A9A6A, 0x3A3630), "Yuki" to intArrayOf(4, 0xE4DCD0, 0x2E3440), "Kenji" to intArrayOf(1, 0x2A2E3A, 0x22252C), "Femke" to intArrayOf(5, 0x2F5A78, 0x3A4450), "Dolores" to intArrayOf(6, 0x7A2F4A, 0x26242C), "Ada" to intArrayOf(4, 0xD08A4A, 0x36506A), "Viktor" to intArrayOf(2, 0x6A5A48, 0x3A3834))
        /** Those whose friendship is shown. */ private val FRIENDS = setOf("mert", "elif", "deniz", "cemil", "nermin", "dede", "suna")
        fun called(who: String) = when (who) { "Anne" -> tr("Mum", "Annem"); "Dede" -> tr("Grandfather", "Dedem"); "Dinleyen" -> tr("Listener", "Dinleyen"); "Nermin" -> tr("Aunt Nermin", "Nermin Teyze"); "Cemil" -> "Cemil Usta"; "Aylin" -> tr("Prof. Aylin Soylu", "Aylin Hoca"); else -> who }

        val TALES: List<Tale> = listOf(
            Tale("istanbul", "The Wednesday ferry", "Çarşamba vapuru", 40.9972, 29.0190, { a, o -> a in 40.80..41.35 && o in 28.45..29.55 }) { StreetTaleCity.PARTS + StreetTaleCity2.PARTS + StreetTaleCity3.PARTS },
            Tale("anatolia", "Grandfather's shop", "Dedenin dükkânı", 39.7650, 30.5255, { a, o -> a in 35.8..42.2 && o in 25.9..44.8 }) { StreetTaleWorld.ANATOLIA },
            Tale("japan", "The wrong umbrella", "Yanlış şemsiye", 35.6595, 139.7005, { a, o -> a in 24.0..45.6 && o in 128.0..146.0 }) { StreetTaleWorld.JAPAN },
            Tale("europe", "The lost notebook", "Kayıp defter", 48.8566, 2.2968, { a, o -> a in 36.0..71.5 && o in -10.7..25.8 }) { StreetTaleWorld.EUROPE },
            Tale("america", "Night shift", "Gece vardiyası", 40.7580, -73.9855, { a, o -> a in 24.5..72.0 && o in -170.0..-52.0 }) { StreetTaleWorld.AMERICA },
            Tale("world", "New in town", "Mahallede yeni", 0.0, 0.0, { _, _ -> true }) { StreetTaleWorld.WORLD })

        /** Reads the words of a story; a line that makes no sense is left out. */
        fun read(parts: List<String>): List<Chapter> { val o = ArrayList<Chapter>(); var opt: Opt? = null
            fun line(raw: String): Say? { var s = raw; var need = ""; if (s.startsWith("[")) { val e = s.indexOf(']'); if (e < 0) return null; need = s.substring(1, e); s = s.substring(e + 1).trim() }
                val mail = s.startsWith("*"); if (mail) s = s.substring(1); val k = s.indexOf(": "); if (k < 0) return null; val f = s.substring(k + 2).split('|'); if (f.size < 2) return null; return Say(s.substring(0, k).trim().let { if (it == ".") "" else it }, f[0].trim(), f[1].trim(), f.getOrElse(2) { "" }.trim(), need, mail) }
            var onWay = false
            for (p in parts) for (r in p.lineSequence()) { val s = r.trim(); if (s.isEmpty()) continue
                if (s.startsWith("##")) { val f = s.substring(2).split('|'); o += Chapter(f[0].trim(), f.getOrElse(1) { f[0] }.trim()); opt = null; continue }
                val c = o.lastOrNull() ?: continue
                if (s.startsWith(">")) { val f = s.substring(1).split('|'); if (f.size >= 3) c.beats += Beat(f[0].trim(), f[1].trim(), f[2].trim(), f.getOrNull(3)?.trim()?.toIntOrNull() ?: 0); opt = null; onWay = false; continue }
                // what comes before the first thing to do is said at once
                if (c.beats.isEmpty()) c.beats += Beat("walk", "Look around", "Çevrene bak", 20)
                val b = c.beats.last(); val into = if (onWay) b.way else b.says
                if (s.startsWith("?")) { val f = s.substring(1).split('|'); if (f.size < 2) continue; val q = Opt(f[0].trim(), f[1].trim(), f.getOrElse(2) { "" }.trim()); val l = into.lastOrNull(); val host = if (l == null || l.mail || l.need.isNotEmpty() && l.opts.isEmpty()) Say("", "", "", "", "", false).also { into += it } else l; host.opts += q; opt = q; continue }
                if (s.startsWith("=")) { opt?.reply = line(s.substring(1).trim()); opt = null; continue }
                onWay = s.startsWith("~"); if (onWay) line(s.substring(1).trim())?.let { b.way += it } else line(s)?.let { b.says += it }; opt = null }
            return o.filter { it.beats.isNotEmpty() } }
    }
}
