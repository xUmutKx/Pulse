package com.umutk.pulse.extras.maps

import android.graphics.Bitmap
import android.graphics.Paint
import android.opengl.GLES20.*
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/** What the player chose; kept on the phone. */
internal class StreetSet(private val sp: android.content.SharedPreferences) {
    @Volatile var speed = sp.getFloat("sg_speed", 1f); @Volatile var look = sp.getFloat("sg_look", 1f); @Volatile var eye = sp.getFloat("sg_eye", 1.7f); @Volatile var fov = sp.getFloat("sg_fov", 62f)
    /** The hour, -1 for the clock's, -2 for an evening whose colours [mood] names (-1: another one each time); the sky (0 clear, 1 cloud, 2 rain, 3 snow, 4 fog, 5 storm), -1 for the weather there now, or -3 for one that keeps changing. */
    @Volatile var hour = sp.getFloat("sg_time", -2f); @Volatile var mood = sp.getInt("sg_mood", -1); @Volatile var sky = sp.getInt("sg_sky", -1); /** -1 by the weather, 0 summer, 1 between, 2 winter: what people have on. */ @Volatile var season = sp.getInt("sg_season", -1); @Volatile var first = sp.getBoolean("sg_first", false); @Volatile var crowd = sp.getFloat("sg_crowd", 1f)
    /** 0 by itself, 1 light, 2 full. */
    @Volatile var quality = sp.getInt("sg_quality", 0); @Volatile var who = sp.getInt("sg_who", FIRST)
    /** The animal the player is ([StreetBeasts]), -1 for a person. */ @Volatile var beast = sp.getInt("sg_beast", -1)
    /** The picture of an old game. */ @Volatile var old = sp.getBoolean("sg_old", false)
    /** Which of the hidden things were found. */ val found: MutableSet<Int> = java.util.Collections.synchronizedSet((sp.getString("sg_eggs", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }.toMutableSet())
    /** What the player wears. */ @Volatile var wear = sp.getString("sg_wear", null)?.let { SWear.read(it) } ?: START
    init { // whoever never chose anybody gets the new first one
        if (!sp.contains("sg_beast") && who == 0 && wear.copy(top = 0, low = 0) == SWear(top = 0, low = 0) || who == 48 && !sp.contains("sg_new") && wear == SWear(0x7C4C2A, 0x2F4870, weave = 2)) { who = FIRST; wear = START }; sp.edit().putBoolean("sg_new", true).apply() }
    val body get() = StreetBeasts.of(beast)
    /** The people who write to the player, the money, the bag. */ val errands = StreetErrands(sp)
    fun find(id: Int): Boolean { if (!found.add(id)) return false; sp.edit().putString("sg_eggs", found.toList().joinToString(",")).apply(); return true }
    /** How far one sees, in metres; the weather can bring it nearer. */
    @Volatile var far = sp.getFloat("sg_far", 700f)
    /** The round button that gets one on a bus. */ @Volatile var bus = sp.getBoolean("sg_bus", false)
    /** How loud the street is. */ @Volatile var sound = sp.getFloat("sg_sound", .6f)
    /** How far the picture had to be thinned out for this phone last time: hundredths of its dots, and a thousand for each step of less in the street. */
    var paced: Int get() = sp.getInt("sg_paced$quality", 0); set(v) { sp.edit().putInt("sg_paced$quality", v).apply() }
    fun keep() = sp.edit().putBoolean("sg_bus", bus).putFloat("sg_sound", sound).putFloat("sg_far", far).putFloat("sg_speed", speed).putFloat("sg_look", look).putFloat("sg_eye", eye).putFloat("sg_fov", fov).putFloat("sg_time", hour).putInt("sg_mood", mood).putInt("sg_sky", sky).putInt("sg_season", season).putBoolean("sg_first", first).putFloat("sg_crowd", crowd).putInt("sg_quality", quality).putInt("sg_who", who).putInt("sg_beast", beast).putBoolean("sg_old", old).putString("sg_wear", wear.text()).apply()
    companion object { /** Who one is before one has chosen: long pale hair, a buckled corset, a tiered skirt and platform boots, all in black. */ const val FIRST = 44; val START = SWear(0x1B1A20, 0x18171C) }
}

/** Stands for the player's own clothes where a colour is asked for. */ private const val ME = 1 shl 28
/** The street being played: who the player is and where, what moves round them, and the drawing of it all. */
internal class StreetPlay(private val dir: File?, val lat0: Double, val lon0: Double, val set: StreetSet, /** The lines of trams, trains and ferries (map3d/lines.txt). */ private val timetable: () -> String = { "" },
    /** The scanned surfaces' two atlases, by file name. */ private val photos: (String) -> Bitmap? = { null }) : GLSurfaceView.Renderer {
    val kx = 111320.0 * cos(Math.toRadians(lat0)); val ky = 110540.0
    // ---- what the screen shows
    var loading by mutableStateOf(true); var failed by mutableStateOf(false); var place by mutableStateOf(""); var kind by mutableStateOf("")
    /** What the round button does now: "", "in", "out", "car", "leave", "stop", "sit", "stand". */
    /** The lesson heard where the player is. */ var lesson by mutableStateOf<SLesson?>(null)
    var act by mutableStateOf(""); var lift by mutableIntStateOf(0); var kmh by mutableIntStateOf(0); var tick by mutableIntStateOf(0); var stop by mutableStateOf<SStop?>(null); var driving by mutableStateOf(false); var riding by mutableStateOf(false); /** On a board or on a roof. */ var rolling by mutableStateOf(false); private set; /** The board under the feet: 0 none, 1 a skateboard, 2 a scooter. */ var wheels by mutableIntStateOf(0); private set; /** What the smaller button does: "", "sit", "stand", "ring", "hail". */ var act2 by mutableStateOf(""); /** The way to the next stop can be cut short. */ var leap by mutableStateOf(false); /** What comes next where one waits: where it goes, and when. */ var coming by mutableStateOf<List<Pair<String, String>>>(emptyList()); /** The lines' vehicles and the ways down, for the small map: x, y, colour, 1 for a way down. */ @Volatile var dots: List<FloatArray> = emptyList(); /** The surprise just found. */ var egg by mutableStateOf<SEgg?>(null); /** What came up on the hook. */ var caught by mutableStateOf(""); var eggs by mutableIntStateOf(set.found.size); var indoors by mutableStateOf(false); var hourNow by mutableStateOf(12f)
    @Volatile var world: SWorld? = null; val life = StreetLife()
    // ---- what the fingers ask
    @Volatile var stickX = 0f; @Volatile var stickY = 0f; @Volatile var turnX = 0f; @Volatile var turnY = 0f; @Volatile var brake = false; private val asks = ConcurrentLinkedQueue<() -> Unit>()
    /** The weather there now, the hills round it and the aeroplanes over it, as told from outside. */
    @Volatile var air = SWeather.of(0); @Volatile var hills: ByteArray = SRidge.plain; val fliers = StreetPlanes(lat0, lon0); var sight by mutableStateOf<SSight?>(null); @Volatile var live: List<SLive>? = null; @Volatile var lines: List<SLine>? = null
    // ---- the player
    var x = 0f; var y = 0f; var z = 0f; var yaw = 0f; private var pitch = -4f; var head = 0f; private var vx = 0f; private var vy = 0f; private var vz = 0f; private var phase = 0f; private var pose = 0; private var yawV = 0f; private var idle = 0f; private var shake = 0f; private var sat: SSpot? = null
    private var room: SRoom? = null; private var door: SDoor? = null; private var floor = 0; private var fade = 0f; private var fadeTo = 1f; private var then: (() -> Unit)? = null; private var goal: FloatArray? = null; private var after: (() -> Unit)? = null; private var goalAge = 0f; private var fresh = true; private var luck = 0
    /** The player is being dressed: the camera comes round to the front, 1 for all of them and 2 for the head. */ var closet by mutableIntStateOf(0)
    fun dressUp(on: Boolean) { if (on == (closet > 0) || on && (life.drive != null || life.ride != null || sea != null || hall != null || crew != null)) return; closet = if (on) 1 else 0; if (on) { set.first = false; goal = null; yaw = wrap(head + 180f); pitch = -4f } else { yaw = head; pitch = -4f } }
    /** Something to put on is sold here. */ val dresser get() = indoors && StreetBoards.iconOf(place, kind) == "hanger"
    private var cam = 3.4f; private val eye = FloatArray(3); private val at = FloatArray(2); private var time = (System.nanoTime() / 1_000_000L % 100000L) / 1000f; private var last = 0L; private var said = 0f
    // ---- loading
    @Volatile private var came: SWorld? = null; @Volatile private var board: Bitmap? = null; @Volatile private var busy = false; @Volatile private var closed = false; private var again = 0f

    fun close() { closed = true }
    /** One thread for one kind of work, gone again when there has been nothing to do for a while. */
    private fun lane(name: String, how: Int) = java.util.concurrent.ThreadPoolExecutor(1, 1, 20L, java.util.concurrent.TimeUnit.SECONDS, java.util.concurrent.LinkedBlockingQueue()) { r -> Thread(r, name).apply { isDaemon = true; priority = how } }.apply { allowCoreThreadTimeOut(true) }
    fun ask(f: () -> Unit) { asks += f }
    fun retry() { failed = false; loading = true; tries = 0; load(x, y) }
    private var tries = 0; private var waited = 0f
    @Volatile private var retryAt = 0L
    private fun load(cx: Float, cy: Float) { if (busy || closed) return; busy = true
        Thread({ try { if (!told) { told = true; StreetPlace.tracks = null; runCatching { val l = SLines(timetable(), lat0, lon0); if (l.ways.isNotEmpty()) { StreetPlace.tracks = { a, b -> l.tracks(a, b, 700f) }; fleet = StreetFleet(l, lat0, lon0).also { it.clock = System.currentTimeMillis() / 1000 % 86400 + .0 } } else Thread({ // abroad: the town's own lines, asked of the map once
                for (go in 0 until 3) if (!closed && fleet == null) runCatching { if (go > 0) Thread.sleep(20_000L * go); val q = SLines(StreetRails.text(dir, lat0, lon0), lat0, lon0); if (q.ways.isNotEmpty() && !closed) { StreetPlace.tracks = { a, b -> q.tracks(a, b, 700f) }; fleet = StreetFleet(q, lat0, lon0).also { it.clock = System.currentTimeMillis() / 1000 % 86400 + .0 } }; return@Thread }.onFailure { android.util.Log.w("StreetPlay", "rails", it) } }, "rails").start() }.onFailure { android.util.Log.w("StreetPlay", "lines", it) } }; SNoise.soft; SNoise.fine; StreetVehicles.all; StreetTrees.all; val w = StreetWorld.load(dir, lat0, lon0, cx, cy, world == null, farI()); if (!closed) { board = boards(w.signs); w.ready(); came = w } } catch (e: Throwable) {
            // the first town is asked for again by itself: what was still on its way has mostly arrived by then
            android.util.Log.w("StreetPlay", "load", e)
            if (e is OutOfMemoryError) { CityTiles.forget(); StreetWorld.tight = true }; if (world == null) { if (tries < 3 && !closed) { tries++; retryAt = System.currentTimeMillis() + 2500L * tries } else { loading = false; failed = true } } else { again = 20f; if (hall == null) loading = false } } finally { busy = false } }, "street").apply { priority = Thread.MIN_PRIORITY + 1 }.start() }
    private var told = false; @Volatile private var fleet: StreetFleet? = null; private var fleetIn: SWorld? = null
    private fun boards(l: List<SSign>): Bitmap = StreetBoards.picture(l)

    // ================================================================ playing

    private fun wrap(a: Float): Float { var d = a % 360f; if (d > 180) d -= 360f; if (d < -180) d += 360f; return d }
    private fun sn(d: Float) = sin(d * PI.toFloat() / 180f); private fun cs(d: Float) = cos(d * PI.toFloat() / 180f)
    private fun through(f: () -> Unit) { if (then == null) { then = f; fadeTo = 0f } }

    fun goIn(d: SDoor, level: Int = 0) = through { luck = kotlin.random.Random.nextInt(1000); door = d; enterRoom(level); x = room!!.w / 2; y = .8f; yaw = 0f; head = 0f; pitch = -4f }
    /** The key of the house one stands in when it is one's own, or null. */ private var deed: String? = null; /** In a hotel's room that was paid for. */ private var guest = false
    /** Hours slept, on top of the real ones. */ private var slept = 0f
    var mine by mutableStateOf(false); private set
    /** The house is being furnished; [carried] is what one holds. */ var decor by mutableStateOf(false); private set; var carried by mutableStateOf<SPiece?>(null); private set; var steady by mutableStateOf(false); private set
    private var carryNew = false; private var carryBuf: Buf? = null; private var carryWas: SPiece? = null
    private fun inside(d: SDoor, level: Int): SRoom { if (guest) return StreetHomes.make(d, level, light.night, luck, inn = true); val h = if (d.kind == "home") set.errands.homeAt(this, d) else null; if (h == null) { deed = null; mine = false; return StreetRooms.make(d, level, light.night, luck) }
        val k = "%.5f,%.5f/%d".format(java.util.Locale.US, h.lat, h.lon, level); deed = k; mine = true; val o = set.errands.rooms.of(k); return StreetHomes.make(d, level, light.night, luck, own = true, bare = o.bare, look = o.look).also { StreetFurnish.fill(it, o.l) } }
    private fun again() { val d = door ?: return; room = inside(d, floor); roomNew = true }
    private fun stuff() = deed?.let { set.errands.rooms.of(it) }
    fun furnish(on: Boolean) { if (on && !mine) return; shut(); if (!on) letGo(); decor = on; if (on && sat != null) stand() }
    /** Takes a new piece into the hands; it is paid for once it stands. */
    fun hold(f: SFurn) { letGo(); carried = SPiece(f, x, y, set.errands.rooms.faced.let { if (it >= 0) it else Math.floorMod(Math.round(-yaw / 15f), 24) }).also { it.fresh = true }; carryNew = true }
    /** Takes up the piece before one's feet. */
    fun lift() { val h = stuff() ?: return; letGo(); val a = yaw * PI.toFloat() / 180f; val px = x + sin(a) * 1.1f; val py = y + cos(a) * 1.1f; val p = h.l.minByOrNull { hypot(it.x - px, it.y - py) - min(it.w, it.d) / 2 - (if (it.f.way == 3) .4f else 0f) } ?: return; if (hypot(p.x - px, p.y - py) > 1.7f + max(p.w, p.d) / 2) return; h.l.remove(p); carried = p; carryWas = p.same(); carryNew = true; again() }
    fun swing(n: Int) { carried?.let { it.turn = Math.floorMod(it.turn + n, 24); set.errands.rooms.faced = it.turn; carryNew = true } }
    /** Larger or smaller, within what still looks like the thing. */
    fun size(n: Int) { carried?.let { it.grow = (it.grow + n * .1f).coerceIn(.6f, 1.6f).let { v -> Math.round(v * 10) / 10f }; carryNew = true } }
    /** Another of the same: the one in the hands is put down first. */
    fun twin() { val p = carried ?: return; val f = p.f; if (putDown() && carried == null) hold(f); carried?.let { it.tint = p.tint; it.turn = p.turn; it.grow = p.grow; carryNew = true } }
    /** The walls (0), a wall of its own (1), the floor (2), the curtains (3). */
    fun paint(k: Int, n: Int) { val h = stuff() ?: return; h.look[k] = if (h.look[k] == n) -1 else n; set.errands.rooms.keep(); again() }
    val looks: IntArray get() = stuff()?.look ?: intArrayOf(-1, -1, -1, -1)
    fun dye(c: Int) { carried?.let { it.tint = c; carryNew = true } }
    /** Lets it stand where it is; false when there is no room or no money. */
    fun putDown(): Boolean { val p = carried ?: return false; val h = stuff() ?: return false; if (!p.fits) return false; if (p.fresh && !set.errands.pay(p.f.price)) return false; val again = p.fresh; p.fresh = false; h.l += p; carried = null; carryWas = null; set.errands.rooms.keep(); again(); if (again && p.f.way == 0 && p.f.sits == 1) hold(p.f).also { carried?.tint = p.tint; carried?.turn = p.turn; carried?.grow = p.grow }; return true }
    /** Half of what it cost comes back. */
    fun sell() { val p = carried ?: return; if (!p.fresh) set.errands.earn(p.f.price / 2); set.errands.back(p.goods); carried = null; carryWas = null; set.errands.rooms.keep() }
    private fun letGo() { val p = carried ?: return; carried = null; carryWas?.let { w -> stuff()?.l?.add(w); carryWas = null; again() }; if (p.fresh) carryWas = null }
    val bare get() = stuff()?.bare == true
    /** Out with everything that came with the house, or in again. */
    fun clearOut() { val h = stuff() ?: return; h.bare = !h.bare; set.errands.rooms.keep(); again() }
    private fun carry(r: SRoom) { val p = carried ?: return; val t = p.turn; val z0 = p.z; StreetFurnish.carry(r, p, stuff()?.l ?: return, x, y, yaw); if (p.turn != t || p.z != z0) carryNew = true; steady = p.fits }
    private fun carried(q: Prog) { val p = carried ?: return; if (carryNew) { carryNew = false; drop(carryBuf); val m = SMesh(1 shl 12); val s = SPiece(p.f, 0f, 0f, p.turn, p.tint).also { it.grow = p.grow }; StreetFurnish.build(s, m, null); carryBuf = buf(m) }; put(q, p.x, p.y, 0f, p.z + (if (p.fits) 0f else .12f + .03f * sin(time * 5f))); draw(carryBuf); put(q, 0f, 0f, 0f) }
    val stock get() = stuff()?.l?.size ?: 0
    fun picture(name: String) = photos(name)
    /** Those who are in the room now. */ fun guests(): List<SActor> = room?.actors ?: emptyList()
    /** A room for the night. */
    private fun checkIn() { if (!set.errands.take(com.umutk.pulse.tr("Hotel room", "Otel odası"), 85)) return; through { guest = true; luck = kotlin.random.Random.nextInt(1000); enterRoom(0); x = room!!.w / 2; y = .8f; yaw = 0f; head = 0f } }
    private fun sleep() = through { val h = hour(); if (set.hour >= 0) set.hour = 8f else slept = ((slept + 32f - h) % 24f); if (sat != null) stand() }

    /** The cupboard or chest that stands open. */ var opened by mutableStateOf<SPiece?>(null); private set
    /** What one's hands can do with the furniture here. */ private fun handy(): SPiece? = if (!mine || decor) null else stuff()?.let { StreetUse.at(it.l, x, y, yaw) }
    private fun useThing() { val p = handy() ?: return; when (StreetUse.sort(p.f)) { "hold" -> { if (opened === p) { shut(); return }; shut(); p.open = true; opened = p; again() }; "lamp" -> { p.on = 1 - p.on.coerceIn(0, 1); set.errands.rooms.keep(); again() }; "tv", "tune" -> { p.on = (p.on + 1) % 5; set.errands.rooms.keep(); again() } } }
    fun shut() { val p = opened ?: return; p.open = false; opened = null; if (room != null && mine) again() }
    /** From the bag into what stands open, or the other way. */
    fun stow(name: String) { val p = opened ?: return; if (p.goods.size >= StreetUse.room(p.f) || !set.errands.lose(name)) return; p.goods = p.goods + name; set.errands.rooms.keep(); again() }
    fun fetch(i: Int) { val p = opened ?: return; val n = p.goods.getOrNull(i) ?: return; p.goods = p.goods.filterIndexed { k, _ -> k != i }; set.errands.back(listOf(n)); set.errands.rooms.keep(); again() }

    private fun enterRoom(level: Int) { opened?.open = false; opened = null; carried = null; carryWas = null; val r = inside(door!!, level); floor = level; room = r; roomNew = true; stocked = StreetMarket.stamp; vx = 0f; vy = 0f; sat = null; pose = 0; goal = null; indoors = true; glide = null; life.inside = true }
    fun ride(up: Boolean) = rideTo((if (room != null) floor else floorNow) + if (up) 1 else -1)
    /** The lift, to the floor [n]. */
    fun rideTo(n: Int) { val r = room ?: run { hoist(n); return }; if (n == floor || n !in 0 until r.floors) return; through { if (r.storey == 0f) luck = kotlin.random.Random.nextInt(1000); enterRoom(n); x = room!!.lx; y = .8f; yaw = 0f; head = 0f } }
    /** On the moving stairs: which of them, and how far along. */
    private var glide: FloatArray? = null; private var glideS = 0f
    private fun glide(r: SRoom, g: FloatArray, dt: Float) { val l = abs(g[2] - g[1]); glideS = min(1f, glideS + dt * StreetMall.PACE / l); x += (g[0] - x) * min(1f, dt * 6f); y = g[1] + (g[2] - g[1]) * glideS; val up = g[4] > g[3]; z = if (up) StreetMall.H * StreetMall.climb(glideS) else -StreetMall.H * (1f - StreetMall.climb(1f - glideS)); vx = 0f; vy = 0f; vz = 0f; goal = null; head = if (g[2] > g[1]) 0f else 180f
        if (glideS >= 1f) { glide = null; enterRoom(floor + if (up) 1 else -1); z = 0f; vz = 0f; val s = if (g[2] > g[1]) 1f else -1f; y = g[2] + s * .35f; vy = s * 1.2f; goal = floatArrayOf(x, g[2] + s * 1.1f); goalAge = 0f } }
    /** Those who stand on the moving stairs. */
    private fun riders(p: Prog, r: SRoom) { for ((i, g) in r.rides.withIndex()) { val l = abs(g[2] - g[1]); for (k in 0 until 3) { val h = StreetShapes.mix(luck + i, k); if (h % 3 == 0) continue; val s = (time * StreetMall.PACE / l + k / 3f + h % 20 / 100f) % 1f; if (glide != null && abs(s - glideS) < .09f && glide!![0] == g[0] && g[3] == 0f) continue; val c = StreetMall.climb(if (g[4] > g[3]) s else 1f - s); val z0 = min(g[3], g[4]); person(p, h % 7, StreetRooms.TOPS[h / 7 % StreetRooms.TOPS.size], StreetRooms.LOWS[h / 11 % StreetRooms.LOWS.size], g[0] + (if (h % 2 == 0) .2f else -.2f), g[1] + (g[2] - g[1]) * s, if (g[2] > g[1]) 0f else 180f, z0 + StreetMall.H * c + .02f, 0f, 0f, 0, 1f) } } }
    var floors by mutableIntStateOf(0); var floorNow by mutableIntStateOf(0)
    fun goOut() { if (sea != null) { surfaced(); return }; val d = door ?: return; if (guest) { through { guest = false; enterRoom(0); x = room!!.w / 2; y = .9f; yaw = 0f; head = 0f }; return }; through { opened?.open = false; opened = null; mine = false; deed = null; decor = false; carried = null; carryWas = null; room = null; door = null; indoors = false; life.inside = false; at[0] = d.x + d.nx * .9f; at[1] = d.y + d.ny * .9f; life.body(at, .3f); x = at[0]; y = at[1]; yaw = Math.toDegrees(atan2(d.nx, d.ny).toDouble()).toFloat(); head = yaw; vx = 0f; vy = 0f; sat = null; pose = 0 } }
    /** Five quick taps on the jump button: one flies; five more: one comes down. */
    var flying = false; private set
    private var taps = 0; private var tapAt = 0L; private var hop = 0f; private var rise2 = 0f
    fun jump() { if (hall != null || crew != null || vault) return; if (rolls()) { hopOn(); return }; if (sat == null && roof == null && room == null && z < .5f && life.drive == null) climbable()?.let { grab(it); return }; if (sea != null) { vz = 3.2f; return }; if (sat != null) { stand(); return }; if (life.drive != null) return
        val now = System.currentTimeMillis(); taps = if (now - tapAt < 450L) taps + 1 else 1; tapAt = now
        if (taps >= 5 && room == null && life.ride == null) { taps = 0; flying = !flying; if (flying) { rise2 = max(6f, z + 5f); vz = 0f } else { land0(); vz = 0f }; return }
        if (flying) { rise2 = min(220f, max(rise2, z) + 3f); return }
        if (sunk > .3f) { vz = 4.6f; hop = .9f } else if (stood) vz = 4.1f }
    /** What is under the feet over the ground: a floor or stair of a house being built, a stair in a tower, a deck high up. */
    private var stood = true; private var under = 0f; private var well: Pair<Mark, SClimb>? = null
    private fun under(px: Float, py: Float, h: Float): Float { var o = world?.walls?.plates?.under(px, py, h) ?: 0f; well = null; if (room == null) o = max(max(o, pad(px, py)), roofUnder(px, py, h)); if (h > 60f && isleNear && hypot(px - isle[0], py - isle[1]) < StreetFolk.REACH) { val t = isle[2] - floorAt(px, py); if (h > t - .8f) return t }; if (famous.isEmpty()) return o; val g = floorAt(px, py)
        for (q in famous) { val m = q.m; if (m.climbs.isEmpty() && m.decks.isEmpty()) continue; val dx = px - q.x; val dy = py - q.y; if (abs(dx) + abs(dy) > m.reach * 1.6f) continue; val lx = m.ix(dx, dy); val ly = m.iy(dx, dy); val zz = g + h - q.z; for (c in m.climbs) if (c.near(lx, ly) || hypot(lx - c.cx, ly - c.cy) < c.out + 9f) { if (c.near(lx, ly)) well = q to c; o = max(o, c.floor(lx, ly, zz) + q.z - g) }
            for (d in m.decks) if (abs(lx - d[0]) < d[2] && abs(ly - d[1]) < d[3] && d[4] <= zz + .6f) o = max(o, d[4] + q.z - g) }; return o }
    /** High in a tower its own wall holds one, on a deck its railing. */
    private fun held(o: FloatArray, ox: Float, oy: Float) { val w = well; if (w != null) { val (q, c) = w; val m = q.m; val g = floorAt(o[0], o[1]) + z - q.z; val p = floatArrayOf(m.ix(o[0] - q.x, o[1] - q.y), m.iy(o[0] - q.x, o[1] - q.y)); c.keep(p, g, .3f); o[0] = q.x + m.ex(p[0], p[1]); o[1] = q.y + m.ey(p[0], p[1]); return }
        if (famous.any { q -> q.m.decks.any { d -> abs(floorAt(ox, oy) + z - q.z - d[4]) < 1.5f && abs(q.m.ix(ox - q.x, oy - q.y) - d[0]) < d[2] && abs(q.m.iy(ox - q.x, oy - q.y) - d[1]) < d[3] } } && under(o[0], o[1], z) < under - 1.5f) { o[0] = ox; o[1] = oy; vx = 0f; vy = 0f } }
    /** The lift of a great tower one stands at: its mark and the stop. */
    private fun cage(): Pair<Mark, Int>? { if (room != null || life.drive != null || flying) return null; for (q in famous) for ((i, l) in q.m.lifts.withIndex()) if (hypot(q.m.ix(x - q.x, y - q.y) - l[0], q.m.iy(x - q.x, y - q.y) - l[1]) < 5f && (if (i == 0) z < 2f else abs(floorAt(x, y) + z - q.z - l[2]) < 2f)) return q to i; return null }
    private fun hoist(n: Int) { val (q, i) = cage() ?: return; val l = q.m.lifts.getOrNull(n) ?: return; if (n != i) through { x = q.x + q.m.ex(l[0], l[1]); y = q.y + q.m.ey(l[0], l[1]); z = if (n == 0) 0f else q.z + l[2] - floorAt(x, y); under = z; vx = 0f; vy = 0f; vz = 0f } }
    /** Never come down inside a house. */
    /** Whether one can stand here: in no house, and in none of the great buildings. */
    private fun clear(w: SWorld, px: Float, py: Float) = w.free(px, py) && famous.none { q -> !q.m.afloat && q.m.span == null && hypot(px - q.x, py - q.y) < q.m.reach * 1.5f && q.m.solid.any { s -> s.size == 4 && abs(q.m.ix(px - q.x, py - q.y) - s[0]) < s[2] + .6f && abs(q.m.iy(px - q.x, py - q.y) - s[1]) < s[3] + .6f } }
    private fun land0() { val w = world ?: return; if (clear(w, x, y)) return; for (i in 1..80) { val a = i * 2.4f; val r = i * .6f; val px = x + cos(a) * r; val py = y + sin(a) * r; if (clear(w, px, py)) { x = px; y = py; return } }; begin(w) }
    private fun stand() { sat = null; pose = 0 }
    private fun sit(s: SSpot) { sat = s; pose = 1; x = s.x; y = s.y; head = s.head; vx = 0f; vy = 0f }
    fun getIn(c: SCar) { set.errands.took(this, c); life.mine(c); driving = true; goal = null; vx = 0f; vy = 0f; yaw = c.head; z = 0f }
    fun getOut() { val c = life.drive ?: return; if (abs(c.v) > 4f) { c.v *= .5f; return }; wheelLine = null; val p = outside(c, life.leave(c)); c.v = 0f; c.parked = true; life.drive = null; driving = false; x = p[0]; y = p[1]; head = c.head }
    /** On and off a bus, a minibus or a taxi of the others. */
    private fun board(c: SCar) { life.ride = life.seats.on(c); driving = false; goal = null; vx = 0f; vy = 0f; z = 0f; yaw = c.head; head = c.head - 90f }
    private var wantOff = false
    private fun alight() { val r = life.ride ?: return; if (!life.seats.stands(r.car)) { wantOff = true; life.seats.hail(r.car); return }; wantOff = false; val p = outside(r.car, life.seats.off(r)); life.ride = null; x = p[0]; y = p[1]; head = r.car.head + 90f; yaw = head; pose = 0; vx = 0f; vy = 0f }
    /** [p] as it is when it is in the open, else the first free place beside the vehicle: nobody steps out into a house. */
    private fun outside(c: SCar, p: FloatArray): FloatArray {
        val w = world ?: return p
        fun open(a: Float, b: Float) = w.free(a, b) && w.free(a + .4f, b) && w.free(a - .4f, b) && w.free(a, b + .4f) && w.free(a, b - .4f)
        if (open(p[0], p[1])) return p
        val o = FloatArray(2)
        for (side in floatArrayOf(1f, -1f)) for (along in floatArrayOf(0f, 2f, -2f, 4f, -4f, 6f, -6f)) { life.seats.spot(c, side * (c.hw + .75f), along, o); if (open(o[0], o[1])) return o }
        life.seats.spot(c, -(c.hw + .7f), 0f, o); return o
    }
    /** The line of the bus whose wheel was taken, kept so that its stops stay on the screen. */
    private var wheelLine: SLine? = null
    /** From a seat to the wheel: the bus is one's own to drive. */
    fun takeWheel() { val r = life.ride ?: return; val c = r.car; if (!life.seats.walks(c.type)) return; wheelLine = c.line; wantOff = false; life.ride = null; getIn(c) }
    /** A tour on a chosen line: its bus that is near, else one of it is put on the road. */
    fun tourOn(label: String, toward: String): Boolean {
        if (room != null || life.drive != null || life.ride != null || crew != null || hall != null) return false
        val c = life.busOn(label, toward) ?: return false
        sat = null; pose = 0; wantOff = false; board(c); c.hold = 0f
        val r = life.ride ?: return true
        (0 until StreetVehicles.places(c.type).size).firstOrNull { !life.seats.taken(c, it) }?.let { life.seats.sit(r, it) }
        return true
    }
    /** A bus tour: aboard the nearest bus that is on its way, on a free seat. */
    fun tour(): Boolean {
        if (room != null || life.drive != null || life.ride != null || crew != null || hall != null) return false
        val c = life.cars.filter { it.type == StreetShapes.BUS && !it.parked && it.path != null }.minByOrNull { hypot(it.x - x, it.y - y) + if (it.line == null) 400f else 0f } ?: return false
        sat = null; pose = 0; board(c); c.hold = 0f
        val r = life.ride ?: return true
        val places = StreetVehicles.places(c.type).size
        (0 until places).firstOrNull { !life.seats.taken(c, it) }?.let { life.seats.sit(r, it) }
        return true
    }
    fun honk() { StreetHorn.play() }
    /** The stops of the line one is riding, and the one that comes next. */
    var routeNames by mutableStateOf<List<String>>(emptyList()); var routeAt by mutableIntStateOf(0)
    private fun followRoute(c: SCar, l: SLine? = c.line) {
        if (l == null) { if (routeNames.isNotEmpty()) routeNames = emptyList(); return }
        if (routeNames !== l.names) routeNames = l.names
        var best = 0; var bd = Float.MAX_VALUE
        for (i in 0 until l.stops.size / 2) { val d = hypot(l.stops[i * 2] - c.x, l.stops[i * 2 + 1] - c.y); if (d < bd) { bd = d; best = i } }
        // the nearest one already lies behind: the next is the one after it
        if (bd > 8f && (l.stops[best * 2] - c.x) * c.sn + (l.stops[best * 2 + 1] - c.y) * c.cs < 0f && best < l.stops.size / 2 - 1) best++
        routeAt = best
    }
    /** The round button. */
    fun use() { hall?.let { h -> if (act == "sit") sitBelow(h) else if (act == "stand") riseBelow(h); return }; if (tackle != null) { tackle?.pull(); return }; when (act) { "dig", "strum", "zoom" -> work(); "fish" -> fish(); "dive" -> dive(); "rise" -> surfaced(); "in" -> nearDoor()?.let { goIn(it) }; "out" -> goOut(); "car" -> (life.near(x, y) ?: bridgeCar())?.let { getIn(it) }; "leave" -> getOut(); "stop" -> stop = nearStop(); "sit" -> (room?.let { roomSeat(it) } ?: nearSeat())?.let { sit(it) }; "sleep" -> if (guest || mine) sleep() else checkIn(); "stand" -> stand(); "board" -> near(1.6f)?.let { if (life.seats.stands(it)) board(it) else life.seats.hail(it) }; "off", "ring" -> alight(); "under" -> nearMouth()?.let { goUnder(it) }; "inside" -> getInside(); "aboard" -> fleet?.offer(x, y)?.let { getAboard(it) }; "ashore" -> goAshore() } }
    fun use2() { if (act2 in setOf("hold", "lamp", "tv", "tune")) { useThing(); return }; if (act2 == "reel") { reelIn(); return }; if (hall != null) { if (act2 == "line") change(); return }; crew?.let { q -> if (act2 == "stand") rise(q) else seatNear(q).let { i -> if (i >= 0) { q.seat = i; for (k in 0..2) q.at[k] = q.craft.deck.seats[i * 4 + k] } }; return }; val r = life.ride; when (act2) { "sit" -> if (r != null) life.seats.seat(r).let { if (it >= 0) life.seats.sit(r, it) }; "stand" -> if (r != null) life.seats.rise(r); "hail" -> near(26f)?.let { life.seats.hail(it) } } }
    private fun near(reach: Float) = life.seats.near(x, y, reach)
    /** The door at hand; a shop is entered anywhere along its front. */
    private fun nearDoor(): SDoor? { val l = world?.doors ?: return null; var best: SDoor? = null; var bd = 2.4f; for (d in l) { val dx = x - d.x; val dy = y - d.y; if (abs(dx) > 9f || abs(dy) > 9f) continue; val c = hypot(dx, dy); val out = dx * d.nx + dy * d.ny; val along = abs(dx * d.ny - dy * d.nx); val far = if (c < 2.4f) c else if (d.w > 3f && out in -.5f..1.9f && along < d.w / 2) 1.6f + along * .08f else 9f; if (far < bd) { bd = far; best = d } }; return best }
    private fun nearStop() = world?.stops?.filter { hypot(it.x - x, it.y - y) < 4.5f }?.minByOrNull { hypot(it.x - x, it.y - y) }
    private fun roomSeat(r: SRoom) = r.seats.minByOrNull { hypot(it.x - x, it.y - y) }?.takeIf { s -> !decor && hypot(s.x - x, s.y - y) < 1.05f && r.actors.none { hypot(it.x - s.x, it.y - s.y) < .45f } }
    private fun nearSeat() = world?.seats?.firstOrNull { s -> hypot(s.x - x, s.y - y) < 1.3f && life.men.none { it.seated && hypot(it.x - s.x, it.y - s.y) < .5f } }

    /** A tap at [u],[v] (0 to 1 from the top left): goes there, opens the door there, gets into that car, asks that stop, greets that person. */
    fun tap(u: Float, v: Float) { if (hall != null || crew != null || closet > 0) return; val inv = FloatArray(16); if (!Matrix.invertM(inv, 0, full, 0)) return; val a = FloatArray(4); Matrix.multiplyMV(a, 0, inv, 0, floatArrayOf(u * 2 - 1, 1 - v * 2, 1f, 1f), 0); val dx = a[0] / a[3] - eye[0]; val dy = a[1] / a[3] - eye[1]; val dz = a[2] / a[3] - eye[2]; val l = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz); val ux = dx / l; val uy = dy / l; val uz = dz / l
        // a touch on the player opens what they wear
        if (!set.first && sea == null && sunk < .1f && life.drive == null && life.ride == null) { val h2 = ux * ux + uy * uy; val n = ((x - eye[0]) * ux + (y - eye[1]) * uy) / max(1e-4f, h2); val high = eye[2] + uz * n - (if (room == null) lifted(x, y) + floorAt(x, y) else 0f) - z; if (n > 0f && hypot(eye[0] + ux * n - x, eye[1] + uy * n - y) < .20f && high in .15f..1.85f) { dressUp(true); return } }
        val r = room; var t = if (set.first) .3f else cam * .8f
        if (life.drive != null || life.ride != null) { fliers.near(eye, ux, uy, uz, 4f)?.let { fliers.pick(it) }; return }; stand()
        while (t < 70f) { t += if (t < 20) .12f else .3f; val px = eye[0] + ux * t; val py = eye[1] + uy * t; val pz = eye[2] + uz * t - (if (r == null) floorAt(px, py) else 0f)
            if (sea != null) return
            if (r != null) { if (pz < .02f || px < .1f || px > r.w - .1f || py < .05f || py > r.d - .1f) { if (py < .3f && abs(px - r.w / 2) < .8f) walk(r.w / 2, .7f) { goOut() } else if (py < .3f && r.floors > 1 && abs(px - r.lx) < .7f) walk(r.lx, .7f) { ride(floor == 0 || floor < r.floors - 1) } else walk(px.coerceIn(.4f, r.w - .4f), py.coerceIn(.4f, r.d - .4f), null); return }; continue }
            val w = world ?: return
            if (pz < 2.1f) { life.men.firstOrNull { hypot(it.x - px, it.y - py) < .38f }?.let { m -> greet(m); return }
                life.cars.firstOrNull { hypot(it.x - px, it.y - py) < it.hl + .3f && pz < StreetVehicles.high(it.type) && inside(it, px, py) }?.let { c -> if (!c.parked && (c.type == StreetShapes.BUS || c.type == StreetShapes.MINIBUS || c.type == StreetShapes.TAXI)) { life.seats.hail(c); walk(c.x + cs(c.head) * (c.hw + .8f), c.y - sn(c.head) * (c.hw + .8f)) { near(1.6f)?.let { if (life.seats.stands(it)) board(it) } } } else { if (!c.parked) c.stuck = 0f; val p = life.leave(c); walk(p[0], p[1]) { if (hypot(c.x - x, c.y - y) < c.hl + 2.5f) getIn(c) } }; return } }
            if (pz < 3f) w.stops.firstOrNull { hypot(it.x - px, it.y - py) < 1.7f }?.let { stop = it; return }
            val b = if (pz < 60f) w.buildings.firstOrNull { pz < it.height + 2f && it.has(px, py) } else null
            if (b != null) { val d = w.doors.filter { it.b === b }.minByOrNull { hypot(it.x - px, it.y - py) }; if (d != null) walk(d.x + d.nx * .7f, d.y + d.ny * .7f) { goIn(d) }; return }
            if (pz < .03f) { w.seats.firstOrNull { hypot(it.x - px, it.y - py) < .8f }?.let { s -> walk(s.x, s.y) { if (life.men.none { it.seated && hypot(it.x - s.x, it.y - s.y) < .5f }) sit(s) }; return }; walk(px, py, null); return } }; if (r == null) fliers.near(eye, ux, uy, uz, 4f)?.let { fliers.pick(it) } }
    private fun inside(c: SCar, px: Float, py: Float): Boolean { val dx = px - c.x; val dy = py - c.y; val s = sn(c.head); val k = cs(c.head); return abs(dx * s + dy * k) < c.hl + .1f && abs(dx * k - dy * s) < c.hw + .1f }
    private fun greet(m: SWalker) { m.hail = 3f; if (!m.seated) { m.wait = 3.2f; m.head = Math.toDegrees(atan2(x - m.x, y - m.y).toDouble()).toFloat() } }
    private fun walk(px: Float, py: Float, then: (() -> Unit)?) { goal = floatArrayOf(px, py); after = then; goalAge = 0f }

    /** How deep one is in the water (0 to 1), and how far one lies flat in it. */
    private var sunk = 0f; private var flow = 0f; private var wasX = Float.NaN; private var wasY = 0f
    private fun heed(dt: Float) { while (true) (asks.poll() ?: break)()
        time += dt; again = max(0f, again - dt); shake *= 1 - min(1f, dt * 6); fade += (fadeTo - fade).coerceIn(-dt * 4.5f, dt * 3.2f); if (fade <= .001f && then != null) { val f = then!!; then = null; fadeTo = 1f; f() }
        // looking about, eased so a finger's small jumps do not show
        val tx = turnX; turnX = 0f; turnY.let { turnY = 0f; pitch = (pitch + it * set.look).coerceIn(-62f, 58f) }; yawV += (tx * set.look - yawV) * min(1f, dt * 28f); yaw = wrap(yaw + yawV); idle = if (abs(tx) > .01f) 0f else idle + dt }
    private fun step(dt: Float) { heed(dt); if (hall != null) return
        val car = life.drive; val r = room; var run = 0f
        if (car != null) { val hit = life.drive(car, stickY, stickX, brake, dt); if (hit > 2.5f) shake = min(.5f, hit * .04f); trails(car, dt); x = car.x; y = car.y; head = car.head; if (idle > .7f) yaw = wrap(yaw + wrap(car.head - yaw) * min(1f, dt * 3.2f)) }
        else if (life.ride != null) aboard(life.ride!!, dt)
        else if (crew != null) { sail(crew!!, dt); if (hall != null) return }
        else if (r != null && sea != null) dived(r, dt)
        else if (r != null && glide != null) glide(r, glide!!, dt)
        else { val m = min(1f, hypot(stickX, stickY)); var wx = 0f; var wy = 0f
            if (flying && r != null) flying = false
            if (roof != null) roofed(); if (hop > 0f) { hop -= dt; if (hop <= 0f) land0() }
            if (r != null && z <= 0f) r.rides.firstOrNull { it[3] == 0f && abs(x - it[0]) < .55f && (y - it[1]) * (if (it[2] > it[1]) 1f else -1f) in -.45f..1f && vy * (if (it[2] > it[1]) 1f else -1f) > .2f }?.let { glide = it; glideS = 0f }
            if (m > .06f) { goal = null; if (sat != null) stand(); val sp = (if (m < .72f) m / .72f * 2.4f else 2.4f + (m - .72f) / .28f * 5f) * set.speed * (if (flying) 3.2f else if (r != null) .72f else if (hop > 0f) 1.3f else 1f - .62f * sunk); val a = yaw * PI.toFloat() / 180f; val nx = stickX / hypot(stickX, stickY); val ny = stickY / hypot(stickX, stickY); wx = (sin(a) * ny + cos(a) * nx) * sp; wy = (cos(a) * ny - sin(a) * nx) * sp }
            else goal?.let { g -> goalAge += dt; val dx = g[0] - x; val dy = g[1] - y; val d = hypot(dx, dy); val f = after; if (d < .25f || f != null && d < .5f || goalAge > 1f && hypot(vx, vy) < .25f || goalAge > 40f) { goal = null; after = null; if (f != null && d < 7f) f() } else { val sp = min(if (d > 9) 5.4f else 2.6f, d * 3f + .4f) * set.speed; wx = dx / d * sp; wy = dy / d * sp } }
            if (vault) heave(dt) else if (sat == null) { val v0x = vx; val v0y = vy; val e = min(1f, dt * (if (z > .01f && !stood) 2.5f else 13f)); vx += (wx - vx) * e; vy += (wy - vy) * e
                if (rolls()) { val s0 = hypot(wx, wy); val k = if (s0 < .1f) 0f else if (m > .06f) m * 8.4f * set.speed / s0 else 1f; val d = if (roof != null || z > .05f) 0f else floorAt(x - sn(head) * .5f, y - cs(head) * .5f) - floorAt(x + sn(head) * .5f, y + cs(head) * .5f); at[0] = v0x; at[1] = v0y; head = deckB.roll(at, head, wx * k, wy * k, d, stood, dt); vx = at[0]; vy = at[1]; wx = 0f; wy = 0f; if (deckB.step(dt, stood, vz) && z <= under + .01f) { vx *= .3f; vy *= .3f; shake = .4f; caught = "" } }
                if (flying) { // going forward, one goes where one looks: up or down
                    if (m > .06f) rise2 += sn(pitch) * stickY * 14f * dt; rise2 = rise2.coerceIn(.0f, 220f); vz = 0f; z += (rise2 - z) * min(1f, dt * 3f) }
                else { if (sunk > .3f && hop <= 0f) vz = min(vz, 0f); vz -= 11.5f * dt; z += vz * dt; under = if (r != null || hop > 0f) 0f else under(x, y, z); stood = z <= under + .001f || vz <= 0f && z - under < .32f && stood; if (stood) { z = under; vz = 0f } }
                val ox = x; val oy = y; val n = max(1, (hypot(vx, vy) * dt / .2f).toInt() + 1); at[0] = x; at[1] = y
                for (i in 0 until n) { at[0] += vx * dt / n; at[1] += vy * dt / n; if (r != null) { r.walls.push(at, .27f); at[0] = at[0].coerceIn(.25f, r.w - .25f); at[1] = at[1].coerceIn(.22f, r.d - .25f); for (q in r.actors) { val dx = at[0] - q.x; val dy = at[1] - q.y; val d = hypot(dx, dy); if (d < .5f && d > .001f) { at[0] += dx / d * (.5f - d); at[1] += dy / d * (.5f - d) } }; r.walls.push(at, .27f) } else if (z > 2.2f && !flying && (under > 0f || well != null)) { held(at, ox, oy); if (z > 60f && isleNear) StreetFolk.keep(at, isle) } else if (!(flying && z > 2.5f) && hop <= 0f) { life.body(at, .3f); against(at, .3f) } }
                x = at[0]; y = at[1]; run = if (dt > 0) hypot(x - ox, y - oy) / dt else 0f; if (run < hypot(vx, vy) * .6f) { vx *= .8f; vy *= .8f }; if (!rolls()) phase += run * dt * (if (run > 2.6f) 2.9f else 4.3f); if (hypot(wx, wy) > .1f) head = wrap(head + wrap(Math.toDegrees(atan2(wx, wy).toDouble()).toFloat() - head) * min(1f, dt * 11f)) else if (set.first && !rolls()) head = yaw } }
        val w0 = world; val over = r == null && car == null && life.ride == null && crew == null && aloft == null && z < .4f && hop <= 0f && w0 != null && w0.wet(x, y); sunk += ((if (over) 1f else 0f) - sunk) * min(1f, dt * 5f); if (sunk < .004f) sunk = 0f; if (over) phase += dt * 1.6f; flow += ((if (hypot(vx, vy) > .5f) 1f else 0f) - flow) * min(1f, dt * 4f)
        // a car stops at the edge of the water
        if (car != null && w0 != null && aloft == null && w0.wet(car.x + sn(car.head) * car.hl * (if (car.v < 0) -1f else 1f), car.y + cs(car.head) * car.hl * (if (car.v < 0) -1f else 1f))) { if (!wasX.isNaN()) { car.x = wasX; car.y = wasY; x = wasX; y = wasY }; car.v *= -.25f } else if (car != null) { wasX = car.x; wasY = car.y } else wasX = Float.NaN
        if (crew != null) { aloft = null; life.aloft = false; deck = null; deckHigh = 0f } else { onBridge(); onDeck() }; life.px = x; life.py = y; life.look = yaw; life.sees = min(170f, sees(light)); life.spare = thrift > 0 || set.quality == 1; if (r == null) life.step(dt) else if (sea == null) { actors(r, dt); if (carried != null) carry(r) }
        // the bus has moved since the walk inside it was taken: the eye goes with where it stands now, or it trails a frame behind and shakes
        life.ride?.let { rd -> val b = rd.car; life.seats.spot(b, rd.x, rd.y, at); x = at[0]; y = at[1]; yaw = wrap(yaw + wrap(b.head - rd.was)); rd.was = b.head; if (wantOff && life.seats.stands(b)) alight() }
        if (life.ride == null) wantOff = false
        if (r != null && r.actors.isEmpty().not() && goal == null && y < .34f && abs(x - r.w / 2) < .6f && stickY != 0f && vy < -.2f) goOut()
        lines?.let { life.boards = it.sortedBy { l -> l.board }.map { l -> l.label to l.toward }; life.lines(it); lines = null; platesOf = null }; live?.let { life.live(it); live = null }
        // a new piece of town once the edge comes near
        val w = world; if (w != null && w.rough && StreetWorld.late && r == null && came == null && !busy && stage.isEmpty()) { StreetWorld.late = false; load(w.cx, w.cy) }
        if (w != null && r == null && came == null && !busy && stage.isEmpty() && again <= 0f && hypot(x - w.cx, y - w.cy) > (if (car != null) 62f else if (life.ride != null || crew != null || roof != null) 68f else 75f)) { again = 3f; val on = car ?: life.ride?.car; val cr = crew?.craft ?: roof; val h = on?.head ?: cr?.head ?: head; val f = if (on != null) min(45f, abs(on.v) * 3f) else if (cr != null) min(60f, cr.v * 4f) else 12f; load(x + sn(h) * f, y + cs(h) * f) }
        said -= dt; if (said <= 0f) { said = .1f; tell(run); set.errands.step(this, .1f, if (room != null) door else null, wheelLine != null && life.drive != null) } }

    /** Inside a vehicle of the others: one walks up and down in it, sits, and goes along. */
    private fun aboard(r: SRide, dt: Float) { val c = r.car; yaw = wrap(yaw + wrap(c.head - r.was)); r.was = c.head; val m = min(1f, hypot(stickX, stickY)); goal = null; vx = 0f; vy = 0f
        if (r.seat < 0 && m > .08f && life.seats.walks(c.type)) { val a = (yaw - c.head) * PI.toFloat() / 180f; val v = 1.5f * m * dt; val nx = stickX / hypot(stickX, stickY); val ny = stickY / hypot(stickX, stickY); val gx = sin(a) * ny + cos(a) * nx; val gy = cos(a) * ny - sin(a) * nx; at[0] = r.x + gx * v; at[1] = r.y + gy * v; life.seats.keep(c.type, at); val w = hypot(at[0] - r.x, at[1] - r.y); r.x = at[0]; r.y = at[1]; phase += w * 4.6f; vy = if (dt > 0) w / dt else 0f; head = wrap(c.head + Math.toDegrees(atan2(gx, gy).toDouble()).toFloat()) }
        else if (r.seat >= 0) head = c.head + StreetVehicles.places(c.type)[r.seat][2]
        life.seats.spot(c, r.x, r.y, at); x = at[0]; y = at[1]; pose = if (r.seat >= 0) 1 else 0 }

    private var beat = 0
    private fun tell(run: Float) { if (thrift < 1 || ++beat % 2 == 0) tick++; hourNow = hour(); val r = room; val w = world; val c = life.drive; kmh = ((c?.v ?: life.ride?.car?.v ?: 0f).let { abs(it) } * 3.6f).toInt(); riding = life.ride != null || crew != null; rolling = false
        if (hall == null && crew == null && coming.isNotEmpty() && (r != null || c != null)) coming = emptyList(); leap = false
        if (sea != null) { floors = 1; lift = 0; act = "rise"; act2 = ""; place = com.umutk.pulse.tr("Under the sea", "Denizin altı"); kind = "sea"; return }
        lesson = r?.lessons?.firstOrNull { it.who != null && x > it.x0 && x < it.x1 && y > it.y0 + .3f }
        if (r != null) { val d = door!!; act2 = handy()?.let { StreetUse.sort(it.f) } ?: ""; opened?.let { if (hypot(it.x - x, it.y - y) > 2.3f + it.w / 2) shut() }; floors = r.floors; floorNow = floor; act = if (sat != null) "stand" else if (y < 2.2f && abs(x - r.w / 2) < 1.2f) "out" else if (!guest && d.kind == "hotel" && floor == 0 && abs(x - r.w * .28f) < 2f && y in r.d * .62f - 2.2f..r.d * .62f) "sleep" else if ((mine || guest) && r.beds.any { hypot(it[0] - x, it[1] - y) < 1.75f }) "sleep" else if (roomSeat(r) != null) "sit" else ""; lift = if (r.floors > 1 && hypot(x - r.lx, y) < 2f) (if (floor < r.floors - 1) 1 else 0) or (if (floor > 0) 2 else 0) else 0; place = d.name.ifBlank { StreetWorld.kindName(if (r.storey > 0f) "mall" else if (floor > 0 && d.kind in setOf("shop", "cafe", "restaurant", "market", "pharmacy")) "home" else d.kind) } + (if (r.floors > 1) "  ${if (floor == 0) com.umutk.pulse.tr("G", "Z") else floor}" else ""); kind = d.kind; return }
        val cg = cage(); lift = if (cg == null) 0 else { floors = cg.first.m.lifts.size; floorNow = cg.second; (if (cg.second < floors - 1) 1 else 0) or (if (cg.second > 0) 2 else 0) }; if (w == null) return; crew?.let { tellAboard(it); return }; val rd = life.ride; val own = life.drive; if (rd == null && own != null && wheelLine != null) followRoute(own, wheelLine) else if (rd == null && routeNames.isNotEmpty()) routeNames = emptyList(); if (rd != null) { followRoute(rd.car); act = if (life.seats.stands(rd.car)) "off" else "ring"; act2 = if (rd.seat >= 0 && life.seats.walks(rd.car.type)) "stand" else if (rd.seat < 0 && life.seats.seat(rd) >= 0) "sit" else ""; place = life.boards.getOrNull(rd.car.board)?.takeIf { rd.car.line != null }?.let { (it.first + "  " + it.second).trim() } ?: ""; kind = "bus"; return }
        if (tackle != null) { act = "pull"; act2 = "reel"; kind = "sea"; return }; roof?.let { q -> val v = q.way; kmh = (q.v * 3.6f).toInt(); rolling = true; act = if (stood && !vault) "inside" else ""; act2 = ""; place = (v.ref + "  " + v.dir(q.run.dir).names.last()).trim(); kind = kindOf(v); coming = emptyList(); return }; rolling = rolls(); if (rolling) kmh = (hypot(vx, vy) * 3.6f).toInt(); act2 = if (c == null && nearDoor() == null && near(26f)?.let { it.v > .4f && it.hold <= 0f } == true) "hail" else ""
        val fl = fleet?.takeIf { c == null && z < .5f }; val halt = fl?.halt(x, y); if (halt != null) { fl.call(halt, x, y); coming = nexts(fl, halt.way, halt.x, halt.y) } else if (coming.isNotEmpty()) coming = emptyList()
        act = if (c != null) "leave" else if (sunk > .5f && rd == null) "dive" else if (sat != null) "stand" else if (fl?.offer(x, y) != null) "aboard" else if (fl != null && nearMouth() != null) "under" else if (nearDoor() != null) "in" else if (near(1.6f)?.let { life.seats.stands(it) } == true) "board" else if (nearStop() != null) "stop" else if (life.near(x, y) != null || bridgeCar(false) != null) "car" else if (nearSeat() != null) "sit" else if (rd == null && shore(w) != null) "fish" else ""; if (c == null && rd == null && sat == null && (act.isEmpty() || act == "fish")) handAct().let { if (it.isNotEmpty()) act = it }
        var bd = 22f; var n = aloft?.m?.name ?: ""; if (n.isEmpty()) for (q in w.roads) if (q.name.isNotBlank()) { val d = StreetShapes.near(q.p, x, y); if (d < bd) { bd = d; n = q.name } }; place = halt?.let { (it.way.ref + "  " + it.name).trim() } ?: nearMouth()?.let { StreetStops.name(it).trim() } ?: n; kind = if (halt != null) kindOf(halt.way) else ""; fleet?.let { q -> dots = q.lines.doors.map { floatArrayOf(if (it.ready) it.px else it.x, if (it.ready) it.py else it.y, it.halts[0].way.color.toFloat(), 1f) } + q.crafts.filter { !it.sunk && !it.hidden }.map { floatArrayOf(it.x, it.y, it.way.color.toFloat(), 0f) } } }

    /** Those in the room: each goes to one of their places, stays a while, and goes on. */
    private fun actors(r: SRoom, dt: Float) { for (q in r.actors) { if (!q.walking) { q.wait -= dt; q.phase += dt * 1.3f; if (q.wait <= 0f && q.spots.size > 1) { q.at = (q.at + 1 + kotlin.random.Random.nextInt(q.spots.size - 1)) % q.spots.size; q.walking = true; q.pose = 0; q.z = 0f; q.stuck = 0f } else if (q.spots.size == 1) q.wait = 9f; continue }
            val s = q.spots[q.at]; val dx = s.x - q.x; val dy = s.y - q.y; val d = hypot(dx, dy); if (d < .12f || d < .8f && q.stuck > .5f && s.pose == 1) { q.x = s.x; q.y = s.y; q.head = s.head; q.pose = s.pose; q.z = s.z; q.walking = false; q.wait = 5f + kotlin.random.Random.nextFloat() * 14f; continue }
            val v = min(1.15f, d * 2f + .2f); at[0] = q.x + dx / d * v * dt; at[1] = q.y + dy / d * v * dt; if (d > .7f || s.pose != 1) r.walls.push(at, .22f); val px = at[0] - x; val py = at[1] - y; val pd = hypot(px, py); if (pd < .5f && pd > .001f) { at[0] += px / pd * (.5f - pd); at[1] += py / pd * (.5f - pd) }
            val g = hypot(at[0] - q.x, at[1] - q.y); if (g < v * dt * .4f) { q.stuck += dt; if (q.stuck > 1.6f) { q.walking = false; q.wait = .5f } }; q.head += wrap(Math.toDegrees(atan2(dx, dy).toDouble()).toFloat() - q.head) * min(1f, dt * 7); q.x = at[0]; q.y = at[1]; q.phase += g * (if (q.who >= 20) 9f else 4.6f) } }

    /** Where the point is set down: on the pavement of the nearest street, looking at it. */
    private fun begin(w: SWorld) { var bd = 1e9f; var bx = 0f; var by = 0f; for (pass in 0..1) { for (r in w.roads) if (r.walk || pass == 1) for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val l = hypot(dx, dy); if (l < .5f) continue; val t = (-(x0 * dx + y0 * dy) / l / l).coerceIn(0f, 1f); val qx = x0 + dx * t; val qy = y0 + dy * t; val s = if (dx * -qy + dy * qx > 0) 1f else -1f; val o = if (r.rank >= 2) r.w / 2 + 1.3f else .3f
                for (e in floatArrayOf(-s, s)) { val ax = qx + dy / l * o * e; val ay = qy - dx / l * o * e; val d = hypot(ax, ay) + if (e == s) .5f else 0f; if (d < bd && clear(w, ax, ay)) { bd = d; bx = ax; by = ay } } }; if (bd < 1e8f) break }
        at[0] = bx; at[1] = by; life.body(at, .3f); x = at[0]; y = at[1]; yaw = if (hypot(x, y) > 1.5f) Math.toDegrees(atan2(-x, -y).toDouble()).toFloat() else 0f
        // a wall right in front is not a view: the street is
        if (!w.free(x + sn(yaw) * 9, y + cs(yaw) * 9)) { val best = (0 until 12).map { it * 30f }.maxByOrNull { a -> var g = 0f; while (g < 45f && w.free(x + sn(a) * g, y + cs(a) * g)) g += 2f; g - abs(wrap(a - yaw)) * .08f } ?: yaw; yaw = best }
        head = yaw }

    // ================================================================ by metro, tram, train and boat
    /** The player under the ground, or aboard something of the lines in the town above. */
    private var hall: SHall? = null; private var crew: SAboard? = null; private var gate: SMouth? = null; private var gateWay: SWay? = null; private var gateStop = -1
    private val there = FloatArray(3); private val wagons = HashMap<SRun, SCraft>(); private val sitting = ArrayList<FloatArray>()
    private class Posts(val m: SMesh, val l: List<StreetStops.Label>, val s: List<FloatArray>)
    private var stopsBuf: Buf? = null; private var stopsTex = 0; private val stopsMade = java.util.concurrent.atomic.AtomicReference<Posts?>(null); @Volatile private var stopsBusy = false; private var stopsAge = 0f
    private var hallBuf: Buf? = null; private var hallKey = ""; private var hallWant = ""; private var hallTex = 0; private var hallSaid = ""; private val hallMade = java.util.concurrent.atomic.AtomicReference<Pair<String, SMesh>?>(null); private var bore: Buf? = null; private var boreOf = -1

    private fun kindOf(w: SWay) = if (w.sea) "ferry" else if (w.kind == SWay.TRAM || w.kind == SWay.OLD) "tram" else "metro"
    private fun soon(t: Float) = if (t <= 0f) "•" else if (t < 60f) "${(t / 5).toInt() * 5 + 5} " + com.umutk.pulse.tr("s", "sn") else "${(t / 60f + .5f).toInt()} " + com.umutk.pulse.tr("min", "dk")
    /** Both ways of a line from the stop at a place, and when the next one comes. */
    private fun nexts(f: StreetFleet, w: SWay, px: Float, py: Float): List<Pair<String, String>> { val o = ArrayList<Pair<String, String>>(); for (d in 0..1) { val t = w.dir(d); val i = t.stops.indices.minByOrNull { t.at(t.stops[it], there); hypot(there[0] - px, there[1] - py) } ?: continue; if (i < t.stops.size - 1) o += t.names.last() to soon(w.soonest(d, i, f.clock).second) }; return o }
    /** The lines' vehicles go on by a step, and what is built at their stops is made again when it has to be. */
    private fun fleetOn(f: StreetFleet, dt: Float, mine: SCraft?) { val w = world ?: return; if (fleetIn !== w) { fleetIn = w; f.enter(w) }; f.step(x, y, dt, mine)
        stopsMade.getAndSet(null)?.let { q -> stopsBusy = false; f.built.clear(); f.built += q.s.filter { it.size == 6 }; pads = q.s.filter { it.size == 7 }; drop(stopsBuf); stopsBuf = if (q.m.n > 0) buf(q.m) else null
            stopsTex = words(stopsTex) { c, p -> q.l.forEachIndexed { i, t -> val px = i % StreetStops.COLS * 512f; val py = i / StreetStops.COLS * 64f; line(c, p, t.text, px, py, 512f, 64f, t.bg, t.fg) } } }
        stopsAge -= dt; if (f.stale && !stopsBusy && stopsAge <= 0f) { f.stale = false; stopsBusy = true; stopsAge = .7f; val px = x; val py = y
            makers.execute { val q = runCatching { val l = ArrayList<StreetStops.Label>(); val s = ArrayList<FloatArray>(); Posts(StreetStops.make(f, w, px, py, l, s), l, s) }.getOrNull(); if (q != null) stopsMade.set(q) else { f.stale = true; stopsBusy = false } } } }
    /** A picture of words, on the chip in the place of [old]. */
    private fun words(old: Int, paint: (android.graphics.Canvas, Paint) -> Unit): Int { val b = Bitmap.createBitmap(1024, 1024, Bitmap.Config.RGB_565); val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD) }; paint(android.graphics.Canvas(b), p)
        val t = if (old != 0) old else { glGenTextures(1, one, 0); one[0] }; glBindTexture(GL_TEXTURE_2D, t); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0); glGenerateMipmap(GL_TEXTURE_2D); b.recycle(); return t }
    private fun line(c: android.graphics.Canvas, p: Paint, t: String, px: Float, py: Float, w: Float, h: Float, bg: Int, fg: Int) { p.color = bg or (0xFF shl 24); c.drawRect(px, py, px + w, py + h, p); p.color = fg or (0xFF shl 24); p.textSize = h * .62f; while (p.measureText(t) > w * .94f && p.textSize > 12f) p.textSize -= 2f; c.drawText(t, px + w / 2, py + h / 2 - (p.ascent() + p.descent()) / 2, p) }
    /** What stands or lies there for the lines is not walked through: a tram, a shelter, the house over a stair. */
    private fun against(o: FloatArray, r: Float) { val f = fleet ?: return; for (q in f.solids) { val dx = o[0] - q[0]; val dy = o[1] - q[1]; if (abs(dx) + abs(dy) > 60f) continue; val u = dx * q[2] + dy * q[3]; val v = dx * q[3] - dy * q[2]; val a = q[4] + r - abs(u); val b = q[5] + r - abs(v); if (a <= 0f || b <= 0f) continue; if (a < b) { val e = if (u < 0) -a else a; o[0] += q[2] * e; o[1] += q[3] * e } else { val e = if (v < 0) -b else b; o[0] += q[3] * e; o[1] -= q[2] * e } } }

    // ---------------------------------------------------------------- aboard, in the open
    private fun getAboard(o: SOffer) { stand(); goal = null; crew = SAboard(o.craft, o.lx, o.ly).also { q -> o.craft.out(q.at[0], q.at[1], there); q.was = there[2] }; vx = 0f; vy = 0f; flying = false }
    private fun rise(q: SAboard) { q.seat = -1; q.craft.deck.settle(q.at) }
    private fun seatNear(q: SAboard): Int { val c = q.craft; val f = fleet ?: return -1; sitting.clear(); f.riders(c, 99, q.seat) { sitting += floatArrayOf(it.x, it.y) }; val s = c.deck.seats; return c.deck.seat(q.at[0], q.at[1], q.at[2]) { i -> sitting.any { abs(it[0] - s[i * 4]) + abs(it[1] - s[i * 4 + 1]) < .3f } } }
    private fun goAshore() { val q = crew ?: return; val f = fleet ?: return; val w = world ?: return; val o = f.leave(q) { a, b -> w.free(a, b) } ?: return; crew = null; x = o[0]; y = o[1]; head = o[2]; yaw = o[2]; z = 0f; vz = 0f; vx = 0f; vy = 0f; pose = 0; coming = emptyList() }
    private fun sail(q: SAboard, dt: Float) { val f = fleet ?: return; val c = q.craft; fleetOn(f, dt, c); if (c.turned) { q.at[0] = -q.at[0]; q.at[1] = -q.at[1] }; c.out(q.at[0], q.at[1], there); if (!c.turned) yaw = wrap(yaw + wrap(there[2] - q.was)); q.was = there[2]; vx = 0f; vy = 0f; vz = 0f; goal = null
        val m = min(1f, hypot(stickX, stickY)); if (m > .08f) { if (q.seat >= 0) rise(q); val a = (yaw - there[2]) * PI.toFloat() / 180f; val v = (if (m < .75f) 1.7f * m else 2.8f) * dt; val nx = stickX / hypot(stickX, stickY); val ny = stickY / hypot(stickX, stickY); val gx = sin(a) * ny + cos(a) * nx; val gy = cos(a) * ny - sin(a) * nx; val ox = q.at[0]; val oy = q.at[1]; c.deck.step(q.at, gx * v, gy * v); val w = hypot(q.at[0] - ox, q.at[1] - oy); phase += w * 4.6f; vy = if (dt > 0) w / dt else 0f; head = wrap(there[2] + Math.toDegrees(atan2(gx, gy).toDouble()).toFloat()); c.out(q.at[0], q.at[1], there); yaw = wrap(yaw + wrap(there[2] - q.was)); q.was = there[2] }
        else if (q.seat >= 0) head = there[2] + c.deck.seats[q.seat * 4 + 3]
        x = there[0]; y = there[1]; z = q.at[2] + (if (c.sea) .05f * sin(time * .8f + c.half) else 0f); pose = if (q.seat >= 0) 1 else 0
        if (!c.sea && c.kind != SWay.OLD && c.sunk) { val h = SHall(c.way, 0); h.aboard(c.run, q.at[0], q.at[1]); if (q.seat >= 0) h.seat[0] = q.seat.toFloat(); c.run.track.at(c.run.s, there); yaw = wrap(yaw - there[2] + (if (c.run.dir == 0) 0f else 180f)); goBelow(h) } }
    /** Whether the eye may be there: not in a wall of the vehicle, nor over its roof when one stands under it. */
    private fun airy(q: SAboard, px: Float, py: Float, pz: Float): Boolean { val c = q.craft; val top = c.deck.roof(q.at[0], q.at[1], q.at[2]); if (top > 50f) return true; c.out(q.at[0], q.at[1], there); val dx = px - there[0]; val dy = py - there[1]; val s = sn(there[2]); val k = cs(there[2]); val lx = q.at[0] + dx * k - dy * s; val ly = q.at[1] + dx * s + dy * k; return pz < top - .12f && c.deck.roof(lx, ly, q.at[2]) < 50f && abs(lx) < c.hw - .2f && abs(ly) < c.half - .4f }
    private fun tellAboard(q: SAboard) { val c = q.craft; val r = c.run; val f = fleet ?: return; val w = world; kmh = (c.v * 3.6f).toInt(); kind = kindOf(c.way); coming = emptyList(); routeNames = c.way.dir(r.dir).names; routeAt = if (r.stop >= 0) r.stop else r.next; place = (c.way.ref + "  " + routeNames.last()).trim(); act = if (w != null && f.leave(q) { a, b -> w.free(a, b) } != null) "ashore" else ""; act2 = if (q.seat >= 0) "stand" else if (seatNear(q) >= 0) "sit" else ""; leap = r.stop < 0 && r.eta > 40f }
    /** Out through the hatch, to stand on the roof. */
    fun hatch() { val q = crew ?: return; if (q.craft.sea || q.craft.kind == SWay.OLD) return; through { if (crew === q) { crew = null; roof = q.craft; q.craft.out(q.at[0].coerceIn(-q.craft.hw + .5f, q.craft.hw - .5f), q.at[1], there); x = there[0]; y = there[1]; local(q.craft, x, y, 9f, grip); z = top(q.craft, x, y); vz = 0f; vx = 0f; vy = 0f; pose = 0; stood = true } } }
    // ---------------------------------------------------------------- on the roof of a train
    /** The platforms of the stops in the street, and how high one stands on them there. */ private var pads: List<FloatArray> = emptyList()
    private fun pad(px: Float, py: Float): Float { for (q in pads) { val dx = px - q[0]; val dy = py - q[1]; if (abs(dx) + abs(dy) < 14f && abs(dx * q[2] + dy * q[3]) <= q[4] && abs(dx * q[3] - dy * q[2]) <= q[5]) return q[6] }; return 0f }
    private var roof: SCraft? = null; private val roofAt = FloatArray(4); private var vault = false; private val grip = FloatArray(2)
    /** Which car was the nearest at the last look, and the land it stands on. */ private var carNo = 0; private fun bed(c: SCraft) = land.at(c.at[carNo * 3], c.at[carNo * 3 + 1])
    /** A place of the town in the train's own measure; false when it is not over any of its cars, [wide] metres about. */
    private fun local(c: SCraft, px: Float, py: Float, wide: Float, o: FloatArray): Boolean { if (abs(px - c.x) + abs(py - c.y) > c.half * 1.5f + 12f) return false; var best = 9e9f; for (i in 0 until c.cars) { val h = c.at[i * 3 + 2]; val dx = px - c.at[i * 3]; val dy = py - c.at[i * 3 + 1]; val u = dx * cs(h) - dy * sn(h); val v = dx * sn(h) + dy * cs(h); val over = max(abs(u) - c.hw, abs(v) - c.form.l / 2); if (over < best) { best = over; carNo = i; o[0] = u; o[1] = v - c.half + c.form.l * (i + .5f) } }; return best < wide }
    private fun top(c: SCraft, px: Float, py: Float): Float = bed(c) + c.form.h - floorAt(px, py)
    private fun roofUnder(px: Float, py: Float, h: Float): Float { val f = fleet ?: return 0f; if (roof == null && h < 2.2f) return 0f; for (c in f.crafts) { if (c.sea || c.sunk || c.hidden || c.kind == SWay.OLD || !local(c, px, py, 0f, grip)) continue; val l = c.form.l; val v = (grip[1] + c.half) % l - l / 2; /* the boxes with the cooling stand on it */ val t = top(c, px, py) + (if (abs(grip[0]) < .8f && abs(abs(v) - l * .22f) < l * .11f + .08f) .22f else 0f); if (c !== roof && h < t - .8f) continue; if (roof !== c) { roof = c }; return t }; return 0f }
    /** Off its edge, or gone into the ground with it. */
    private fun roofed() { val c = roof ?: return; if (flying || z < 1.2f && !vault || !local(c, x, y, if (vault) 2f else .35f, grip)) { roof = null; vault = false; return }
        if (c.sunk || c.run.track.sunk(c.run.s + (if (c.v > .3f) 6f else 0f))) getInside() }
    private fun getInside() { val c = roof ?: return; if (!local(c, x, y, 2f, grip)) return; roof = null; vault = false; crew = SAboard(c, grip[0].coerceIn(-c.hw + .6f, c.hw - .6f), grip[1]).also { q -> c.out(q.at[0], q.at[1], there); q.was = there[2] }; vx = 0f; vy = 0f; vz = 0f; deckB.still() }
    /** Where one stands on it before it moves on, and after. */
    private fun hold(c: SCraft) { if (!local(c, x, y, 3f, roofAt)) { roof = null; return }; c.out(roofAt[0], roofAt[1], there); roofAt[2] = there[2]; roofAt[3] = floorAt(x, y) + z - bed(c) }
    private fun borne(c: SCraft) { if (roof !== c) return; if (c.turned) { roofAt[0] = -roofAt[0]; roofAt[1] = -roofAt[1]; carNo = c.cars - 1 - carNo }; c.out(roofAt[0], roofAt[1], there); x = there[0]; y = there[1]; if (!c.turned) { val d = wrap(there[2] - roofAt[2]); yaw = wrap(yaw + d); head = wrap(head + d); val s = sn(d); val k = cs(d); val ox = vx; vx = ox * k + vy * s; vy = vy * k - ox * s }; z = bed(c) + roofAt[3] - floorAt(x, y) }
    /** A train beside one that can be climbed. */
    private fun climbable(): SCraft? = fleet?.crafts?.firstOrNull { c -> !c.sea && !c.sunk && !c.hidden && c.kind != SWay.OLD && local(c, x, y, 1.1f, grip) }
    private fun grab(c: SCraft) { roof = c; vault = true; vx = 0f; vy = 0f; vz = 0f; goal = null; local(c, x, y, 2f, grip); head = wrap(yaw) }
    /** Up its side hand over hand, then in over the edge. */
    private fun heave(dt: Float) { val c = roof; if (c == null || !local(c, x, y, 2f, grip)) { vault = false; roof = null; return }; val t = top(c, x, y); phase += dt * 7f; stood = false; val s = if (grip[0] < 0f) -1f else 1f
        if (z < t - .12f) { z = min(t, z + 2.9f * dt); grip[0] += (s * (c.hw + .24f) - grip[0]) * min(1f, dt * 9f) } else { z = t; grip[0] -= s * 2.4f * dt; if (abs(grip[0]) < c.hw - .55f) { vault = false; stood = true; z = t; under = t; vz = 0f } }
        c.out(grip[0], grip[1], there); x = there[0]; y = there[1]; head = wrap(there[2] - s * 90f) }

    // ---------------------------------------------------------------- on a board
    private val deckB = StreetBoard(); private var boardBuf: Buf? = null; private var boardIs = 0
    private fun rolls() = deckB.kind > 0 && room == null && hall == null && crew == null && life.drive == null && life.ride == null && sea == null && !flying && sat == null && sunk < .1f && tackle == null && !vault && !carries()
    /** The skateboard, then the scooter, then on foot again. */
    fun roll(k: Int = (deckB.kind + 1) % 3) { if (room != null || hall != null || life.drive != null || life.ride != null) return; deckB.still(); deckB.kind = k; wheels = k; goal = null; if (sat != null) stand() }
    private fun hopOn() { if (stood) { vz = 5.1f; stood = false; if (hypot(vx, vy) > .4f) { caught = if (deckB.kind == 1) "Ollie" else "Bunny hop"; caughtFor = time + 1.4f }; StreetSound.hit(4, .25f); return }; deckB.start(stickX).let { if (it.isNotEmpty()) { caught = it; caughtFor = time + 1.8f } } }
    /** One stands across the skateboard and along the scooter, and leans into the bend. */
    private fun rider(p: Prog) { val b = deckB; val k = -b.bank * .01745f; val fresh = b.turned || boardIs != b.kind || boardBuf == null; if (fresh) { drop(boardBuf); boardBuf = buf(b.mesh(set.quality != 1)); boardIs = if (b.turned) -1 else b.kind }
        val lift = if (stood) 0f else .03f; val h = head + b.whirl; col(p, "uTint", 0xFFFFFF); col(p, "uTint2", 0x33404F); lean(p, k, 0f); put(p, x, y, h, z + lift); draw(boardBuf)
        val s = b.side * 74f; lean(p, k * cs(s), k * sn(s)); val low = .22f + b.low * .62f; crouch = 20f + (b.side * 10f + .5f).toInt().coerceIn(0, 10) * 2 + b.low.coerceIn(0f, 1f); val o = if (b.kind == 2) -.12f else 0f; person(p, set.who, ME, 0, x + sn(h) * o, y + cs(h) * o, h + s, z + lift + b.deck + (if (b.kind == 1) .012f else 0f) - .9f * (1f - cos(low)), b.push, 0f, if (b.kind == 2) 4 else 0, 1f); crouch = 0f; lean(p) }
    private var crouch = 0f
    /** On to just before the next stop. */
    fun skip() { val f = fleet ?: return; val h = hall; val r = h?.on; if (r != null) { through { h.way.hurry(r.k, (r.eta - 9f).coerceAtLeast(0f).toDouble()); h.way.step(f.clock) } } else crew?.let { q -> through { f.skip(q.craft)?.let { x = it[0]; y = it[1]; again = 0f; if (world?.let { w -> hypot(x - w.cx, y - w.cy) > 150f } == true) loading = true } } } }

    // ---------------------------------------------------------------- under the ground
    private fun nearMouth(): SMouth? { val f = fleet ?: return null; if (crew != null) return null; var b: SMouth? = null; var bd = 2.4f; for (d in f.lines.doors) { if (!d.ready && !d.none) continue; StreetStops.front(d, at); val q = hypot(at[0] - x, at[1] - y); if (q < bd) { bd = q; b = d } }; return b }
    private fun goUnder(d: SMouth) = through { val h = d.halts[0]; gate = d; gateWay = h.way; gateStop = h.stop; yaw = 0f; head = 0f; pitch = -4f; goBelow(SHall(h.way, h.stop)) }
    private fun goBelow(h: SHall) { hall = h; crew = null; indoors = true; life.inside = true; sat = null; pose = 0; z = 0f; vx = 0f; vy = 0f; sunk = 0f; aloft = null; goal = null; flying = false; exitOf = -1; wagons.clear(); coming = emptyList(); hallLook(h, true); hull(h.kind) }
    private var exitOf = -1; private var exitWay: SWay? = null; private val exitAt = FloatArray(2); private var exitDoor: SMouth? = null
    /** Where one comes up from this station. */
    private fun exit(h: SHall): FloatArray { val f = fleet!!; if (exitOf == h.stop && exitWay === h.way) return exitAt; exitOf = h.stop; exitWay = h.way; h.way.go.at(h.base, there); val sx = there[0]; val sy = there[1]; f.lines.around(sx, sy)
        exitDoor = gate?.takeIf { gateWay === h.way && gateStop == h.stop } ?: f.lines.doors.filter { d -> d.halts.any { it.way === h.way && it.name == h.name } }.minByOrNull { hypot(it.x - sx, it.y - sy) }; exitAt[0] = exitDoor?.x ?: sx; exitAt[1] = exitDoor?.y ?: sy; return exitAt }
    /** Whether the town round a place is there; asks for it when it is not. */
    private fun townAt(px: Float, py: Float): Boolean { val w = world; if (w != null && hypot(px - w.cx, py - w.cy) < 70f && ground != null) return true; if (came == null && !busy && stage.isEmpty() && again <= 0f) { again = 3f; load(px, py) }; return false }
    private fun leaveHall() { hall = null; indoors = false; life.inside = false; coming = emptyList(); routeNames = emptyList(); stopsAge = 0f; fleet?.stale = true; shX = 1e9f; pose = 0 }
    private fun surface(h: SHall) { val w = world ?: return; val d = exitDoor; leaveHall(); if (d != null) StreetStops.seat(d, w); if (d != null && d.ready) { StreetStops.front(d, at); x = at[0] - sn(d.head) * .9f; y = at[1] - cs(d.head) * .9f; yaw = wrap(d.head + 180f) } else { at[0] = exitAt[0]; at[1] = exitAt[1]; life.body(at, .3f); x = at[0]; y = at[1]; if (!clear(w, x, y) || w.wet(x, y)) land0() }; head = yaw; pitch = -4f; vx = 0f; vy = 0f; z = 0f; vz = 0f }
    /** The other lines of this station, one after the other. */
    private fun change() { val h = hall ?: return; val l = linesHere(h); val i = l.indexOfFirst { it.way === h.way }; if (l.size < 2) return; val n = l[(i + 1) % l.size]; through { goBelow(SHall(n.way, n.stop)); yaw = 0f; head = 0f } }
    private fun linesHere(h: SHall): List<SHalt> { val f = fleet ?: return emptyList(); exit(h); h.way.go.at(h.base, there); val sx = there[0]; val sy = there[1]; return f.lines.halts.filter { it.sunk && it.dir == 0 && hypot(it.x - sx, it.y - sy) < 260f }.sortedBy { hypot(it.x - sx, it.y - sy) }.distinctBy { it.way }.sortedBy { it.way.ref + it.way.name } }
    private fun taken(h: SHall, i: Int): Boolean { val r = h.on; val s = if (r != null) h.train.seats else h.deck.seats; val px = if (r != null) h.x(r, s[i * 4]) else s[i * 4]; val py = if (r != null) h.y(r, s[i * 4 + 1]) else s[i * 4 + 1]; return sitting.any { abs(it[0] - px) + abs(it[1] - py) < .35f } }
    private fun seatBelow(h: SHall) = (if (h.on != null) h.train else h.deck).seat(h.at[0], h.at[1], h.at[2]) { taken(h, it) }
    private fun sitBelow(h: SHall) { val i = seatBelow(h); if (i < 0) return; val s = (if (h.on != null) h.train else h.deck).seats; h.seat[0] = i.toFloat(); for (k in 0..2) h.at[k] = s[i * 4 + k]; head = s[i * 4 + 3] + (if (h.on?.dir == 1) 180f else 0f) }
    private fun riseBelow(h: SHall) { h.seat[0] = -1f; (if (h.on != null) h.train else h.deck).settle(h.at) }

    private fun under(h: SHall, dt: Float) { time += 0f; heed(dt); if (hall !== h) return; val f = fleet ?: return; f.clock += dt; h.way.step(f.clock); val on = h.on; val m = min(1f, hypot(stickX, stickY)); var wx = 0f; var wy = 0f
        if (m > .06f) { if (h.seat[0] >= 0) riseBelow(h); val sp = (if (m < .72f) m / .72f * 2f else 2f + (m - .72f) / .28f * 3.4f) * set.speed * (if (on != null) .7f else 1f); val a = yaw * PI.toFloat() / 180f; val nx = stickX / hypot(stickX, stickY); val ny = stickY / hypot(stickX, stickY); wx = (sin(a) * ny + cos(a) * nx) * sp; wy = (cos(a) * ny - sin(a) * nx) * sp; head = wrap(head + wrap(Math.toDegrees(atan2(wx, wy).toDouble()).toFloat() - head) * min(1f, dt * 11f)) }
        val e = min(1f, dt * 13f); vx += (wx - vx) * e; vy += (wy - vy) * e; if (h.seat[0] >= 0) { vx = 0f; vy = 0f }; val ox = h.at[0]; val oy = h.at[1]; val moved = h.step(vx * dt, vy * dt, dt); if (m > .06f && on === h.on) phase += min(hypot(h.at[0] - ox, h.at[1] - oy), 6f * dt) * (if (m > .8f) 2.9f else 4.3f)
        if (moved) hallLook(h, false)
        val r = h.on
        if (r == null) { // the next trains are not far off, as long as nobody sees one jump
            if (h.at[2] < .5f) for (d in 0..1) { val st = if (d == 0) h.stop else h.other; val (q, t) = h.way.soonest(d, st, f.clock); if (t > 34f + d * 14f && abs(h.place(q)) > h.train.half + 220f) h.way.hurry(q.k, (t - 22f - d * 14f).toDouble()) }
            val q = exit(h); val ready = townAt(q[0], q[1]); if (h.at[1] < StreetSub.back(h.kind) - 5.6f) { if (ready) { if (then == null) through { surface(h) } } else loading = true } else if (loading) loading = false }
        else { val t = r.track; val ahead = r.s + r.v * 14f; if (!t.sunk(r.s)) { t.at(r.s, there); val px = there[0]; val py = there[1]; val h0 = there[2]; if (townAt(px, py)) { x = px; y = py; f.step(x, y, 0f, null); f.crafts.firstOrNull { it.run === r && !it.sunk }?.let { c -> val seat = h.seat[0].toInt(); leaveHall(); crew = SAboard(c, h.at[0], h.at[1]).also { q -> q.seat = seat; c.out(q.at[0], q.at[1], there); q.was = there[2] }; yaw = wrap(yaw + h0 - (if (r.dir == 0) 0f else 180f)) } } } else if (!t.sunk(ahead)) { t.at(ahead, there); townAt(there[0], there[1]) } }
        said -= dt; if (said <= 0f && hall === h) { said = .1f; tellBelow(h, f) } }
    private fun tellBelow(h: SHall, f: StreetFleet) { tick++; hourNow = hour(); val r = h.on; riding = r != null; driving = false; lift = 0; kind = kindOf(h.way); place = (h.way.ref + "  " + h.name).trim(); kmh = ((r?.v ?: 0f) * 3.6f).toInt(); act = if (h.seat[0] >= 0) "stand" else if (seatBelow(h) >= 0) "sit" else ""; act2 = if (r == null && h.at[2] > 3f && linesHere(h).size > 1) "line" else ""; leap = r != null && r.stop < 0 && r.eta > 22f
        if (r != null) { routeNames = h.way.dir(r.dir).names; routeAt = if (r.stop >= 0) r.stop else r.next; coming = emptyList() } else { if (routeNames.isNotEmpty()) routeNames = emptyList(); coming = (0..1).mapNotNull { d -> val st = if (d == 0) h.stop else h.other; if (st >= h.way.dir(d).stops.size - 1) null else h.way.dir(d).names.last() to soon(h.way.soonest(d, st, f.clock).second) } } }

    /** The station's body, its names and its tunnel; [now] waits for it, else it is made aside while the train is on its way. */
    private fun hallLook(h: SHall, now: Boolean) { val s = StreetShapes.mix(h.name.hashCode() and 0xffff, h.kind * 7 + 3) % 4500; val key = "${h.kind} $s"
        hallMade.getAndSet(null)?.let { (k, m) -> if (k == key) { drop(hallBuf); hallBuf = buf(m); hallKey = k } else hallWant = "" }
        if (key != hallKey && (now || key != hallWant)) { hallWant = key; if (now) { drop(hallBuf); hallBuf = buf(StreetSub.station(h.kind, s)); hallKey = key } else { val kd = h.kind; makers.execute { runCatching { hallMade.set(key to StreetSub.station(kd, s)) } } } }
        if (boreOf != h.kind) { boreOf = h.kind; drop(bore); bore = buf(StreetSub.tunnel(h.kind)) }
        val say = "${h.way.ref}|${h.way.name}|${h.name}"; if (say != hallSaid) { hallSaid = say; val w = h.way; val c0 = w.color; val pale = (c0 shr 16 and 255) * 3 + (c0 shr 8 and 255) * 6 + (c0 and 255) > 1500; val ink = if (pale) 0x15181B else 0xFFFFFF
            hallTex = words(hallTex) { c, p -> listOf(Triple(h.name, 0x14181C, 0xFFFFFF), Triple("${w.go.names.last()}  →", 0x14181C, 0xFFFFFF), Triple("←  ${w.back.names.last()}", 0x14181C, 0xFFFFFF), Triple("↑  " + com.umutk.pulse.tr("Exit", "Çıkış"), 0x14181C, 0x7CF09A), Triple("${w.ref}  ${w.go.names.first()} – ${w.go.names.last()}".trim(), c0, ink), Triple(com.umutk.pulse.tr("Tickets", "Bilet"), 0x14324E, 0xFFFFFF)).forEachIndexed { i, (t, bg, fg) -> line(c, p, t, 0f, i * 128f, 1024f, 128f, bg, fg) } } } }
    /** One car of a train with its doors, and the nose at either end. */
    private fun wagon(p: Prog, b: Array<Buf>, q: StreetHulls.SForm, i: Int, cars: Int, ax: Float, ay: Float, h: Float, g: Float, open: Float, near: Boolean, glass: Boolean) { fun part(v: Buf) = if (glass) clear(v) else draw(v)
        put(p, ax, ay, h, g); part(b[0]); if (near) for (e in 0..1) { val k = h + e * 180f; for (w in 0..1) { val o = (if (w == 0) 1f else -1f) * open * StreetHulls.DOOR * .46f; put(p, ax + sn(k) * o, ay + cs(k) * o, k, g); part(b[1 + w]) } }
        val o = q.l / 2 - .12f; if (i == cars - 1) { put(p, ax + sn(h) * o, ay + cs(h) * o, h, g); part(b[3]) }; if (i == 0) { put(p, ax - sn(h) * o, ay - cs(h) * o, h + 180f, g); part(b[3]) } }
    /** The picture under the ground. */
    private fun dark(h: SHall, dt: Float, raw: Float) { under(h, dt); pace(raw); size(); hallLook(h, false); val l = light; for (i in 0..3) glEnableVertexAttribArray(i); glDisable(GL_BLEND); cov[3] = 0f; mirror(l)
        // ---- the eye
        val f = set.first; val px = h.px(); val py = h.py(); val pz = h.pz(); val seated = h.seat[0] >= 0; val e = pitch.coerceIn(-62f, 58f); val ce = cs(e); val se = sn(e); val tz = pz + set.eye - (if (seated) .5f else 0f) + (if (f) sin(phase * 2) * .02f * min(1f, hypot(vx, vy)) else .1f); var bx = px; var by = py
        if (!f) { val ox = px + cs(yaw) * .3f; val oy = py - sn(yaw) * .3f; if (h.clear(ox, oy, tz)) { bx = ox; by = oy } }; var d = 0f; while (!f && d < 2.8f && h.clear(bx - sn(yaw) * ce * (d + .2f), by - cs(yaw) * ce * (d + .2f), tz - se * (d + .2f))) d += .1f
        cam = if (d < cam) d else cam + (d - cam) * .12f; val k = if (f) 0f else cam; val rock = h.on?.let { min(1f, it.v / 12f) * .008f } ?: 0f; eye[0] = bx - sn(yaw) * ce * k + rock * sin(time * 9f); eye[1] = by - cs(yaw) * ce * k; eye[2] = tz - se * k + rock * sin(time * 13f); aim(yaw, ce, se, .06f)
        glBindFramebuffer(GL_FRAMEBUFFER, picFb); glViewport(0, 0, picW, picH); glDepthMask(true); glClearColor(.01f, .01f, .014f, 0f); glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT); glEnable(GL_DEPTH_TEST); on(2, soft); on(3, fine); on(4, dome); on(5, hillTex)
        val p = paint(whole(), l, true, false, 1f); glUniform1f(p["uStorey"], 0f); glUniform1f(p["uFog"], 420f); glBindTexture(GL_TEXTURE_2D, hallTex); fun tint() { col(p, "uTint", h.way.color); glUniform3f(p["uTint2"], 1f, .28f, .40f) }
        val r = h.deck.half; val b = hull(h.kind); sitting.clear(); glUniform4f(p["uMet"], r, StreetSub.foot(h.kind), StreetSub.head(h.kind), StreetSub.back(h.kind)); glUniform1f(p["uNight"], l.night)
        val lit = h.way.runs2.sortedBy { abs(h.place(it) - py) - (if (it === h.on) 1e6f else 0f) }; val cars = FloatArray(8); for (i in 0..1) lit.getOrNull(i)?.let { q -> cars[i * 4] = h.side(q) * StreetSub.TRACK; cars[i * 4 + 1] = h.place(q); cars[i * 4 + 2] = h.train.half; cars[i * 4 + 3] = StreetHulls.form(h.kind).w / 2 }; glUniform4fv(p["uCar"], 2, cars, 0); glUniform1f(p["uCarZ"], StreetHulls.form(h.kind).let { it.h - it.f - .2f })
        val feet = ArrayList<FloatArray>()
        fun trains(glass: Boolean) { if (b == null) return; for (q in h.way.runs2) { val at0 = h.place(q); if (abs(at0 - py) > h.train.half + 170f) continue; val s = h.side(q); val c = wagons.getOrPut(q) { SCraft(q) }; if (glass) tint() else { tint() }
                for (i in 0 until c.cars) { val yy = at0 + s * (-c.half + c.form.l * (i + .5f)); if (abs(yy - py) > 175f) continue; wagon(p, b, c.form, i, c.cars, s * StreetSub.TRACK, yy, if (s > 0) 0f else 180f, -c.form.f, q.door, abs(yy - py) < 120f, glass) }
                if (!glass) fleet?.riders(c, if (set.quality == 1) 16 else 40, if (h.on === q) h.seat[0].toInt() else -1) { v -> val yy = at0 + s * v.y; sitting += floatArrayOf(s * (StreetSub.TRACK + v.x), yy); if (abs(yy - py) < 45f) person(p, v.who, v.top, v.low, s * (StreetSub.TRACK + v.x), yy, v.head + (if (s > 0) 0f else 180f), (v.z - c.form.f).also { zz -> if (abs(yy - py) < 14f) feet += floatArrayOf(s * (StreetSub.TRACK + v.x), yy, zz) }, v.phase, v.pace, v.pose, v.size) } } }
        fun shell(q: Buf?, y0: Float, glass: Boolean) { if (q == null) return; tint(); put(p, 0f, y0, 0f); if (glass) clear(q) else draw(q) }
        fun all(glass: Boolean) { if (abs(py) < r + 190f) shell(hallBuf, 0f, glass); val n = StreetSub.TILE; var i = max(0, floor((py - 170f - r) / n).toInt()); while (r + i * n < py + 170f) shell(bore, r + n * i++, glass); i = max(0, floor((-py - 170f - r) / n).toInt()); while (-r - i * n > py - 170f) shell(bore, -r - n * ++i, glass); trains(glass) }
        all(false)
        if (abs(py) < r + 60f) h.people(fleet?.clock ?: 0.0) { v -> if (v.pose == 1) sitting += floatArrayOf(v.x, v.y); if (abs(v.y - py) < 26f && v.pose != 1) feet += floatArrayOf(v.x, v.y, v.z); if (abs(v.y - py) < 60f) person(p, v.who, v.top, v.low, v.x, v.y, v.head, v.z, v.phase, v.pace, v.pose, v.size) }
        if (eggHall !== h.way || eggStop != h.stop) { eggHall = h.way; eggStop = h.stop; eggsBelow = StreetEggs.hall(h, today()) }; for (q in eggsBelow) { oddity(p, q); if (h.on == null && abs(q.z - pz) < 2f && hypot(q.x - px, q.y - py) < StreetEggs.reach(q.egg)) seenEgg(q.egg) }
        if (!f && cam > .6f) person(p, set.who, ME, 0, px, py, head, pz, phase, if (seated) 0f else hypot(vx, vy), if (seated) 1 else 0, 1f)
        glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ZERO, GL_ONE)
        if (!f && !seated) feet += floatArrayOf(px, py, pz); for (q in feet) { glUniform4f(p["uAt"], q[0], q[1], 0f, 1f); glUniform4f(p["uMove"], 0f, 0f, 0f, .40f); glUniform1f(p["uZ"], q[2] + .014f); draw(blob) }; all(true); glDisable(GL_BLEND); finish(l, true) }

    // ---------------------------------------------------------------- under water
    private var sea: StreetDeep.Sea? = null; private val seaAt = FloatArray(3); private var gills = emptyArray<Buf?>(); private val fin = FloatArray(5)
    /** Down from where one swims; the bottom there is always the same. */
    private fun dive() { val w = world ?: return; if (room != null || sunk < .4f) return; seaAt[0] = x; seaAt[1] = y; seaAt[2] = head; through { val s = StreetShapes.mix(floor((x + lon0 * kx) / 70.0).toInt(), floor((y + lat0 * ky) / 70.0).toInt()); val d = SDoor(SBuilding(floatArrayOf(x - 1f, y - 1f, x + 1f, y - 1f, x + 1f, y + 1f, x - 1f, y + 1f), "sea", "", 3f, 1, s, emptyMap()), "sea", "", 0, 0f, 1f, x, y, 0f, 1f)
        val q = StreetDeep.make(s, d); sea = q; door = d; room = q.room; floor = 0; roomNew = true; indoors = true; life.inside = true; sat = null; pose = 0; goal = null; glide = null; flying = false; sunk = 0f; x = q.room.w / 2; y = q.room.d / 2; z = StreetDeep.TOP - 3f; vx = 0f; vy = 0f; vz = -1.4f; pitch = -14f; act = "rise" } }
    private fun surfaced() { if (sea == null) return; through { sea = null; room = null; door = null; indoors = false; life.inside = false; x = seaAt[0]; y = seaAt[1]; head = seaAt[2]; yaw = head; pitch = -4f; z = 0f; vx = 0f; vy = 0f; vz = 0f; sunk = 1f; pose = 0; shX = 1e9f } }
    /** Swimming where one looks, slowly come to rest by the water. */
    private fun dived(r: SRoom, dt: Float) { val q = sea ?: return; val m = min(1f, hypot(stickX, stickY)); var wx = 0f; var wy = 0f; var wz = 0f; if (m > .06f) { val sp = (1.4f + 3.2f * m) * set.speed; val a = yaw * PI.toFloat() / 180f; val nx = stickX / hypot(stickX, stickY); val ny = stickY / hypot(stickX, stickY); val c = cs(pitch); wx = (sin(a) * ny * c + cos(a) * nx) * sp; wy = (cos(a) * ny * c - sin(a) * nx) * sp; wz = sn(pitch) * ny * sp * 1.25f; head = wrap(head + wrap(Math.toDegrees(atan2(wx, wy).toDouble()).toFloat() - head) * min(1f, dt * 6f)) }
        val e = min(1f, dt * 2.6f); vx += (wx - vx) * e; vy += (wy - vy) * e; vz += (wz - vz) * min(1f, dt * 1.8f); at[0] = x + vx * dt; at[1] = y + vy * dt; if (z < 4.5f) r.walls.push(at, .5f); at[0] = at[0].coerceIn(5f, r.w - 5f); at[1] = at[1].coerceIn(5f, r.d - 5f); x = at[0]; y = at[1]; z = (z + vz * dt).coerceAtLeast(q.dunes(x, y) + .45f); phase += (1.1f + hypot(vx, vy) * .55f) * dt * 1.7f; if (z > r.high - .7f) { z = r.high - .7f; if (vz > .8f && then == null) surfaced() } }
    /** The fish, what rests on the bottom, and the diver's own bubbles. */
    private fun shoals(p: Prog) { val q = sea ?: return; if (gills.size != StreetDeep.COUNT) gills = arrayOfNulls(StreetDeep.COUNT); col(p, "uTint", 0xFFFFFF); col(p, "uTint2", 0x33404F)
        for (s in q.shoals) { val b = gills[s.kind] ?: buf(StreetDeep.mesh(s.kind)).also { gills[s.kind] = it }; val how = StreetDeep.beat(s.kind); for (i in 0 until s.n) { StreetDeep.at(s, i, time, x, y, z, q.dunes, fin); if (hypot(fin[0] - x, fin[1] - y) > 46f || !inView(fin[0], fin[1], fin[2], if (s.kind == StreetDeep.WHALE) 8f else 2f)) continue; val g = s.size * (.85f + StreetShapes.mix(i, s.kind) % 30 / 100f)
                when (how) { 0 -> put(p, fin[0], fin[1], fin[3] + sin(time * (if (s.kind >= StreetDeep.DOLPHIN) 3f else 9f) + i * 1.7f) * (if (s.kind >= StreetDeep.DOLPHIN) 4f else 9f), fin[2], size = g); 1 -> put(p, fin[0], fin[1], fin[3], fin[2], sin(time * 1.7f + i) * .8f, size = g); 2 -> put(p, fin[0], fin[1], fin[3], fin[2], sin(time * 1.9f + i) * .7f, size = g); 4 -> put(p, fin[0], fin[1], fin[3], fin[2], sin(time * 11f + i), size = g); else -> put(p, fin[0], fin[1], i * 57f + time * 5f, fin[2] + sin(time * .9f + i * 1.3f) * .35f * (if (s.kind == StreetDeep.OCTOPUS) 0f else 1f), size = g * (if (s.kind == StreetDeep.JELLY) 1f + .07f * sin(time * 2.2f + i) else 1f)) }; draw(b)
                if (s.kind == StreetDeep.MAID && hypot(fin[0] - x, fin[1] - y) < 14f) seenEgg(StreetEggs.people(3)) } }
        for (f in q.finds) { if (hypot(f.x - x, f.y - y) > 50f) continue; oddity(p, f); if (hypot(f.x - x, f.y - y) < 9f) seenEgg(f.egg) }; if (egg != null && time > eggFor) egg = null
        glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ZERO, GL_ONE); glDepthMask(false); glUniform3f(p["uTint"], .82f, .96f, 1f); for (i in 0 until 14) { val t = (time * .55f + i / 14f * 2.2f) % 2.2f; val o = floor((time * .55f + i / 14f * 2.2f) / 2.2f); val h = StreetShapes.mix(i, o.toInt()); glUniform3f(p["uTint2"], .55f * (1f - t / 2.4f), h % 100 / 100f, 0f); put(p, x + sn(head) * .5f + sin(t * 4f + i) * .10f + (h % 20 - 10) * .012f, y + cs(head) * .5f + cos(t * 3f + i) * .10f, yaw, z + .25f + t * 1.7f, size = .05f + h % 7 * .012f); draw(puff) }; glDepthMask(true); glDisable(GL_BLEND) }

    // ---------------------------------------------------------------- with a rod at the water's edge
    private var tackle: StreetTackle? = null; private var rodBuf: Buf? = null; private var rodX = 0f; private var rodY = 0f; private var caughtFor = 0f
    /** The nearest water in front of one, a few steps off: its way and how far; null where there is none. */
    private fun shore(w: SWorld): FloatArray? { if (sunk > .1f || flying || z > .6f && aloft == null) return null; for (d in floatArrayOf(1.6f, 3f, 4.5f, 6f)) for (k in 0 until 12) { val a = head + (if (k % 2 == 0) 1f else -1f) * ((k + 1) / 2) * 30f; val px = x + sn(a) * d; val py = y + cs(a) * d; if (!w.wet(px, py)) continue; val o = d + 4.2f; if (w.wet(x + sn(a) * o, y + cs(a) * o) && w.wet(x + sn(a) * (o + 1.5f), y + cs(a) * (o + 1.5f))) return floatArrayOf(a, o) }; return null }
    private fun fish() { val w = world ?: return; val q = shore(w) ?: return; stand(); goal = null; vx = 0f; vy = 0f; head = wrap(q[0]); yaw = wrap(q[0] + 22f); rodX = x; rodY = y; tackle = StreetTackle(q[1], (floorAt(x, y) + z - land.at(x + sn(q[0]) * q[1], y + cs(q[0]) * q[1])).coerceIn(-1f, 40f), floor(x * 7 + y).toInt()); caught = "" }
    private fun reelIn() { tackle = null; drop(rodBuf); rodBuf = null; caught = ""; pose = 0 }
    /** Rod, line, float and whatever hangs on the hook. */
    private fun angling(p: Prog, dt: Float) { if (caught.isNotEmpty() && time > caughtFor) caught = ""; val q = tackle ?: return; if (hypot(x - rodX, y - rodY) > .35f || room != null || crew != null || life.drive != null || life.ride != null || flying || sunk > .2f) { reelIn(); return }
        if (q.step(dt)) q.got?.let { caught = it.name; caughtFor = time + 6f; if (it.kind >= 0) set.errands.caught() }; q.place(time); drop(rodBuf); val b = buf(q.mesh()); rodBuf = b; col(p, "uTint", 0xFFFFFF); col(p, "uTint2", 0x33404F); lie(p, false); val g = floorAt(x, y) + z; put(p, x, y, head, g); draw(b)
        q.got?.takeIf { it.kind >= 0 }?.let { c -> if (gills.size != StreetDeep.COUNT) gills = arrayOfNulls(StreetDeep.COUNT); val f = gills[c.kind] ?: buf(StreetDeep.mesh(c.kind)).also { gills[c.kind] = it }; val wx = x + cs(head) * q.end[0] + sn(head) * q.end[1]; val wy = y - sn(head) * q.end[0] + cs(head) * q.end[1]; put(p, wx, wy, head + 90f + sin(time * 9f) * 14f * max(.15f, 1f - q.t * .2f), g + q.end[2], sin(time * 9f) * .5f, size = c.size); draw(f) }
        lie(p, true) }

    // ---------------------------------------------------------------- what is in the hand
    private val handBufs = HashMap<String, Buf>(); private var kiteBuf: Buf? = null; private var rayOf: Buf? = null; private var zoomed = false; private var near2 = 0f; private var wasFirst = false; private var strums = 0; private var strumAt = 0f; private var strumTo = 0f; private var tips = 0f; private var beepAt = 0f; private var seek: SFind? = null; private var seekAt = 0f
    /** Something is held out in front of one now. */
    private fun carries() = set.errands.held.isNotEmpty() && room == null && crew == null && life.drive == null && life.ride == null && !flying && sat == null && sunk < .2f && tackle == null
    /** What the round button does with it. */
    private fun handAct(): String = if (!carries()) "" else when (set.errands.held) { "detector" -> if (seek?.let { hypot(it.x - x, it.y - y) < 1.5f } == true) "dig" else ""; "guitar" -> "strum"; "glass" -> "zoom"; else -> "" }
    private fun work() { if (!carries()) return; when (set.errands.held) {
        "detector" -> { val q = seek ?: return; if (hypot(q.x - x, q.y - y) > 1.6f) return; seek = null; seekAt = 0f; caught = if (q.ring) com.umutk.pulse.tr(q.en, q.tr) else com.umutk.pulse.tr(q.en, q.tr) + "  +₺${q.worth}"; caughtFor = time + 5f; if (q.ring) set.errands.foundRing() else set.errands.dig(q.key, q.worth) }
        "guitar" -> { strumTo = if (strumTo > time) 0f else time + 60f; if (strumAt > time + 3f) strumAt = 0f }
        "glass" -> look(!zoomed) } }
    private fun look(on: Boolean) { if (on == zoomed) return; zoomed = on; if (on) { wasFirst = set.first; set.first = true } else set.first = wasFirst }
    /** The thing itself, drawn at the hands, and what it does by itself. */
    private fun inHand(p: Prog, l: SLight, dt: Float) { val id = set.errands.held; val on = carries(); if (zoomed && (!on || id != "glass")) look(false); near2 += ((if (zoomed) 1f else 0f) - near2) * min(1f, dt * 7f); if (near2 < .002f) near2 = 0f; if (!on) { strumTo = 0f; return }
        when (id) {
            "detector" -> { seekAt -= dt; val w = world; if (seekAt <= 0f && w != null) { seekAt = .4f; val ring = set.errands.lost(this)?.let { SFind("", it[0], it[1], "A ring", "Yüzük", 0, true) }; seek = ring?.takeIf { hypot(it.x - x, it.y - y) < 26f } ?: StreetTools.find(this, today(), { a, b -> w.free(a, b) && !w.wet(a, b) && w.roads.none { it.cars && StreetShapes.near(it.p, a, b) < it.w * .6f } }) { set.errands.isDug(it) } }
                seek?.let { val d = hypot(it.x - x, it.y - y); if (time > beepAt || beepAt > time + 3f) { beepAt = time + (.10f + d * .075f).coerceAtMost(2f); StreetTools.beep() } } }
            "guitar" -> if (strumTo > time) { if (time > strumAt) { strumAt = time + 1.35f; StreetTools.strum(strums++) }; set.errands.playing(dt); tips += dt; if (tips > 6f) { tips = 0f; val n = life.men.count { it.who < 20 && hypot(it.x - x, it.y - y) < 9f }; if (n > 0) { val m = 1 + kotlin.random.Random.nextInt(2 * n + 1); set.errands.earn(m); caught = "+₺$m"; caughtFor = time + 2.5f; life.men.filter { it.who < 20 && !it.fixed && hypot(it.x - x, it.y - y) < 9f }.randomOrNull()?.let { greet(it) } } } } }
        // through one's own eyes only what is over or before one shows
        if (set.first && id != "umbrella" && id != "kite" && id != "torch") return
        val g = floorAt(x, y) + z; col(p, "uTint", 0xFFFFFF); col(p, "uTint2", 0x33404F); lie(p, false)
        if (id == "kite") { drop(kiteBuf); val wd = l.wind; val ww = hypot(wd[0], wd[1]).coerceAtLeast(.01f); val ax = wd[0] / ww; val ay = wd[1] / ww; val b = buf(StreetTools.kite(time, ax * cs(head) - ay * sn(head), ax * sn(head) + ay * cs(head))); kiteBuf = b; put(p, x, y, head, g); draw(b) }
        else if (!(set.first && id == "torch")) { put(p, x, y, head + (if (id == "detector") sin(time * 1.6f) * 16f else 0f), g); draw(handBufs.getOrPut(id) { buf(StreetTools.mesh(id)) }) }
        if (id == "torch" && l.night > .15f) { glEnable(GL_BLEND); glBlendFuncSeparate(GL_ONE, GL_ONE, GL_ZERO, GL_ONE); glDepthMask(false); put(p, x, y, if (set.first) yaw else head, g); draw(rayOf ?: buf(StreetTools.ray()).also { rayOf = it }); glDepthMask(true); glDisable(GL_BLEND) }
        lie(p, true) }

    // ---------------------------------------------------------------- high up, and what rises there
    private val isle = FloatArray(4); private var isleNear = false; private var isleBuf: Buf? = null; private var isleOf = -1f; private var shipBuf: Buf? = null; private var rayBuf: Buf? = null; private val hi = FloatArray(4)
    /** The cloud with a town on it, the visitors, and the smoke of the chimneys. */
    private fun onHigh(p: Prog) { col(p, "uTint", 0xFFFFFF); col(p, "uTint2", 0x33404F); isleNear = StreetFolk.isle(x, y, lon0 * kx, lat0 * ky, isle); val eyeH = eye[2]
        if (isleNear) { val d = hypot(isle[0] - x, isle[1] - y); if (d < 900f && inView(isle[0], isle[1], isle[2], 26f)) { if (isleOf != isle[3]) { isleOf = isle[3]; drop(isleBuf); isleBuf = buf(StreetFolk.cloud(isle[3].toInt())) }; lie(p, false); put(p, isle[0], isle[1], 0f, isle[2] + sin(time * .25f) * .0f); draw(isleBuf)
                if (d < 160f) for (i in 0 until 11) { StreetFolk.strolls(i, time, hi); val k = StreetFolk.CLOUD - StreetWilds.FIRST + i % 2; put(p, isle[0] + hi[0], isle[1] + hi[1], hi[2], isle[2], sin(hi[3]) * .8f, size = StreetFolk.size(StreetFolk.CLOUD) * (.85f + i % 4 * .08f)); draw(herd[k] ?: buf(StreetWilds.beasts[k]).also { herd[k] = it }) }; lie(p, true); if (d < StreetFolk.REACH + 4f && abs(eyeH - isle[2]) < 9f) seenEgg(StreetEggs.people(2)) } }
        val n = floor(time / StreetFolk.EVERY); val t = time - n * StreetFolk.EVERY; val s = StreetShapes.mix(n.toInt() * 3 + 1, today() and 0xffff); if (t < StreetFolk.STAYS && s % 17 == 0) { if (callOf != s) { callOf = s; callX = x; callY = y }; StreetFolk.visit(s, t, callX, callY, hi); val g = floorAt(callX, callY); if (inView(hi[0], hi[1], g + hi[2] - 18f, 34f)) { lie(p, false); val b = shipBuf ?: buf(StreetFolk.saucer()).also { shipBuf = it }; put(p, hi[0], hi[1], time * 70f % 360f, g + hi[2]); draw(b); if (hi[3] > .5f) { // somebody goes up in the light, and comes down again
                        val k = StreetWilds.COW - StreetWilds.FIRST; val u = .5f - .5f * cos((t - 12f) * .24f); put(p, hi[0], hi[1], time * 40f % 360f, floorAt(hi[0], hi[1]) + u * (hi[2] - 6f), sin(time * 5f) * .5f, size = 3.2f * (1f - u * .35f)); draw(herd[k] ?: buf(StreetWilds.beasts[k]).also { herd[k] = it }); glEnable(GL_BLEND); glBlendFuncSeparate(GL_ONE, GL_ONE, GL_ZERO, GL_ONE); glDepthMask(false); put(p, hi[0], hi[1], 0f, g + hi[2] - 1.1f); draw(rayBuf ?: buf(StreetFolk.beam()).also { rayBuf = it }); glDepthMask(true); glDisable(GL_BLEND) }; lie(p, true); if (hypot(hi[0] - x, hi[1] - y) < 120f) seenEgg(StreetEggs.people(4)) } }
        world?.let { w -> for (q in w.peoples) if (hypot(q[0] - x, q[1] - y) < (if (q[2] > .5f) 9f else 5f)) seenEgg(StreetEggs.people(q[2].toInt()))
            if (thrift < 2) { glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ZERO, GL_ONE); glDepthMask(false); val wd = light.wind; for (q in w.fumes) { val d = hypot(q[0] - x, q[1] - y); if (d > (if (q[3] > 1f) 240f else 90f) || !seen(q[0], q[1], q[2] + 3f, 7f)) continue; val m = if (q[3] > 1f) 9 else 6; val life0 = if (q[3] < .2f) 3f else 6f; for (i in 0 until m) { val a = (time / life0 + i / m.toFloat() + q[0] * .13f).let { it - floor(it) }; val f = min(1f, a * 6f) * (1f - a); glUniform3f(p["uTint"], .74f, .74f, .76f); glUniform3f(p["uTint2"], f * .34f, i / m.toFloat(), 0f); put(p, q[0] + wd[0] * a * a * life0 * .10f, q[1] + wd[1] * a * a * life0 * .10f, yaw, q[2] + a * life0 * (if (q[3] < .2f) .28f else 1.1f), size = q[3] * (.7f + a * 3.2f)); draw(puff) } }; glDepthMask(true); glDisable(GL_BLEND) } } }
    private var tick0 = .016f; private var callOf = -1; private var callX = 0f; private var callY = 0f

    // ---------------------------------------------------------------- the hidden things
    private val oddSeen = HashSet<Int>(); private var eggHall: SWay? = null; private var eggStop = -1; private var eggsBelow: List<SHidden> = emptyList(); @Volatile private var eggsAbove: List<SHidden> = emptyList(); private var eggsOf: SWorld? = null; private val eggBuf = HashMap<Int, Buf>(); private var eggFor = 0f
    private fun today() = (System.currentTimeMillis() / 86_400_000L).toInt()
    private fun oddity(p: Prog, q: SHidden) { val e = q.egg; val b = eggBuf.getOrPut(e.id) { buf(e.mesh()) }; col(p, "uTint", 0xFFFFFF); col(p, "uTint2", 0x33404F); put(p, q.x, q.y, q.head + e.spin * time % 360f, q.z + (if (e.bob > 0f) e.bob * sin(time * 1.1f + e.id) else 0f)); draw(b) }
    private fun seenEgg(e: SEgg) { if (e.id >= 1000) { if (oddSeen.add(e.id)) { egg = e; eggFor = time + 4.5f } else if (egg != null && time > eggFor) egg = null; return }; if (set.find(e.id)) { egg = e; eggs = set.found.size; eggFor = time + 4.5f } else if (egg != null && time > eggFor) egg = null }
    private fun hidden(p: Prog, l: SLight) { val w = world ?: return; if (egg != null && time > eggFor) egg = null; if (eggsOf !== w) { eggsOf = w; val ox = lon0 * kx; val oy = lat0 * ky; makers.execute { runCatching { eggsAbove = StreetEggs.town(w, ox, oy, today()) } } }
        for (q in eggsAbove) { val d = hypot(q.x - x, q.y - y); val sky = q.egg.at == 'k'; if (d > (if (sky) 700f else 110f) || !seen(q.x, q.y, q.z + 2f, if (sky) 16f else 7f)) continue; oddity(p, q); if (d < StreetEggs.reach(q.egg) && (!sky || pitch > 6f || d < 60f)) seenEgg(q.egg) } }

    // ================================================================ drawing

    private val chance = java.util.Random().nextInt(SLight.EVES.size); private fun mood() = if (set.hour > -1.5f) -1 else if (set.mood in SLight.EVES.indices) set.mood else chance
    private var hourAt = 0L; private var hourOf = Float.NaN; private var hourSlept = 0f; private var hourKept = 0f; private var hourMood = -9
    /** What time it is there; the clock is read four times a second. */
    private fun hour(): Float { val now = System.nanoTime(); if (hourOf != set.hour || hourSlept != slept || hourMood != set.mood || now - hourAt > 250_000_000L || now < hourAt) { hourOf = set.hour; hourSlept = slept; hourMood = set.mood; hourAt = now; hourKept = clock() }; return hourKept }
    private fun clock(): Float = if (set.hour >= 0) set.hour else if (set.hour < -1.5f) SLight.evening(mood(), java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR), lat0.toFloat()) else { val c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")); ((c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60f + lon0.toFloat() / 15f) + 24f + slept) % 24f }
    /** The clouds an evening lights from below. */ private val EVENING = SWeather(1, 0f, .40f, .72f, 3f, 1.4f, 26000f, 0f)
    private var wasMood = -9; private var wasHour = -1; private var wasSky = -99; private var wasAir: SWeather? = null; private var light = SLight.of(12f, 150, 41f, 0, 0f); private var lightKey = ""
    /** A model on the graphics chip; its last [see] corners are glass one sees through, drawn after everything else. */
    private class Buf(val id: Int, val n: Int, val see: Int = 0)
    private class Up(val m: SMesh, val id: Int) { var at = 0 }
    private class Prog(val id: Int) { private val m = HashMap<String, Int>(256); operator fun get(n: String): Int { val i = m[n]; if (i != null) return i; val j = glGetUniformLocation(id, n); m[n] = j; return j } }
    // the chip is told only what is new to it: the model and the program in use now, and whether the lamps of a deck shine
    private var bound = 0; private var used = -1; private var deckNow = Float.NaN
    private fun glBindBuffer(target: Int, id: Int) { bound = 0; android.opengl.GLES20.glBindBuffer(target, id) }
    private fun glDeleteBuffers(n: Int, ids: IntArray, at: Int) { bound = 0; android.opengl.GLES20.glDeleteBuffers(n, ids, at) }
    private fun glUseProgram(id: Int) { if (id != used) { used = id; deckNow = Float.NaN; android.opengl.GLES20.glUseProgram(id) } }
    private val copy = ByteBuffer.allocateDirect(1 shl 21).order(ByteOrder.nativeOrder()); private val one = IntArray(1)
    /** The town's own two programs beside the whole one [ps]: [pt] for what stands still (it leaves out how bodies and wheels move, worked out for millions of corners for nothing), [pw] for what moves in the street; neither carries the light of rooms and stations. */
    private var pt: Prog? = null; private var pw: Prog? = null; /** As [pt], for what has no holes. */ private var pn: Prog? = null; private var ps: Prog? = null; private var pd: Prog? = null; private var pk: Prog? = null; private var pf: Prog? = null; private var pp: Prog? = null
    private var people = emptyArray<Buf>(); private var upper = emptyArray<Buf>(); private val gear = arrayOfNulls<Buf>(StreetJobs.COUNT * StreetJobs.SHADES); private var wetNow = false; private var lawn = false; private val balls = HashMap<Int, Buf>(); private val ballAt = FloatArray(4); private var rides = emptyArray<Array<Buf>>(); private var trees = emptyArray<Buf>(); private var bulbs = emptyArray<Buf>(); private var puff: Buf? = null; private var birds = emptyArray<Buf>(); private var cats = emptyArray<Buf>(); private val COATS = listOf(Triple(0xC98A4A, 0xF0E4D2, true), Triple(0x2A2826, 0xEDEAE4, false), Triple(0x8A8074, 0xD8D0C2, true), Triple(0xEFEAE0, 0xF6F2EA, false), Triple(0x8C8F94, 0xA2A5AA, false), Triple(0x201E1D, 0x2A2827, false)); private var dog: Buf? = null; private val herd = arrayOfNulls<Buf>(StreetWilds.COUNT); private var blob: Buf? = null; private var tri = 0
    private var ground: Buf? = null; private var pools: Buf? = null; private var solid: Buf? = null; private var far: Buf? = null; private var horizon: Buf? = null; private var chunks: List<SChunk> = emptyList(); private var order = Array(5) { emptyArray<SChunk>() }; private var squares = emptyArray<SChunk>();
    /** The lie of the land that is drawn now. Everything else reckons with a flat town; only what is drawn, seen and touched is lifted. */
    private var land = SHills.NONE; private var plates = 0; private var platesOf: List<Pair<String, String>>? = null;
    private var orderOf: List<SChunk>? = null; private var orderX = 0f; private var orderY = 0f; private var signs = 0; private val stage = ArrayList<Up>(); private var staged: SWorld? = null; private var stagedBoard: Bitmap? = null; private var roomBuf: Buf? = null; private var roomNew = false
    // ---- the noise, the sky's round mirror, the lawn's plan, the aeroplanes
    private var po: Prog? = null; private var pm: Prog? = null; private var pg: Prog? = null; private var soft = 0; private var fine = 0; private var hillTex = 0; private var hillsShown: ByteArray? = null; private var dome = 0; private var domeFb = 0; private var domeAt = 0; private var domeKey = ""; private var mask = 0; private var maskFb = 0; private var mX = 1e9f; private var mY = 0f; private var maskOf: Buf? = null
    private var blades: Buf? = null; private var flat: Buf? = null; private var liner: Buf? = null; private var light1: Buf? = null; private var lamps = emptyArray<Buf>(); private var trail: Buf? = null; private val drift = floatArrayOf(System.currentTimeMillis() / 3_600_000 % 89 * .37f, System.currentTimeMillis() / 3_600_000 % 53 * .41f, 0f, 0f); private val cov = FloatArray(4); private var flash = 0f; private var thrift = 0
    private var shadowTex = 0; private var shadowFb = 0; private var shadowRb = 0; private var shX = 1e9f; private var shY = 0f; private var shKey = 0; private var picTex = 0; private var picFb = 0; private var picRb = 0; private var picW = 0; private var picH = 0; private var vw = 1; private var vh = 1
    private val proj = FloatArray(16); private val view = FloatArray(16); private val full = FloatArray(16); private val lm = FloatArray(16); private val m1 = FloatArray(16); private val m2 = FloatArray(16); private val inv = FloatArray(16); private val planes = FloatArray(16); private var deep = 0x81A6
    private var scale = .8f; private var spent = 0f; private var frames = 0; private var ceil = 1.0f; private var calm = 0

    private fun prog(v: String, f: String): Prog { val p = glCreateProgram(); for ((t, s) in listOf(GL_VERTEX_SHADER to v, GL_FRAGMENT_SHADER to f)) { val h = glCreateShader(t); glShaderSource(h, s); glCompileShader(h); glAttachShader(p, h); glDeleteShader(h) }; listOf("aP", "aN", "aC", "aT").forEachIndexed { i, n -> glBindAttribLocation(p, i, n) }; if (v.contains("aQ")) glBindAttribLocation(p, 0, "aQ"); glLinkProgram(p); return Prog(p) }
    private fun buf(m: SMesh): Buf { val t = SMesh.STRIDE * 3; val see = (0 until m.n / t).count { Float.fromBits(m.a[it * t + 7]) == K.GLASS_SEE }; if (see > 0) { val b = IntArray(m.n); var o = 0; for (pass in 0..1) for (i in 0 until m.n / t) if ((Float.fromBits(m.a[i * t + 7]) == K.GLASS_SEE) == (pass == 1)) { System.arraycopy(m.a, i * t, b, o, t); o += t }; m.a = b }
        glGenBuffers(1, one, 0); val id = one[0]; glBindBuffer(GL_ARRAY_BUFFER, id); val b = ByteBuffer.allocateDirect(m.n * 4).order(ByteOrder.nativeOrder()); b.asIntBuffer().put(m.a, 0, m.n); glBufferData(GL_ARRAY_BUFFER, m.n * 4, b, GL_STATIC_DRAW); return Buf(id, m.corners, see * 3) }
    // ---- the famous buildings: each its own model, made off the drawing thread when one comes within sight of it, a plainer one from afar
    private class Mark(val m: SFamed, val x: Float, val y: Float) { var z = 0f; var g0 = Float.NaN; var g1 = 0f; var near: Buf? = null; var far: Buf? = null; @Volatile var made: Array<SMesh>? = null; var asked = false }
    private var drop = false
    private val famous = StreetMarks.near(lat0, lon0, 30_000.0).map { Mark(it, ((it.lon - lon0) * 111320.0 * kotlin.math.cos(Math.toRadians(lat0))).toFloat(), ((it.lat - lat0) * 110540.0).toFloat()) }
    private val makers by lazy { lane("street-marks", Thread.MIN_PRIORITY) }; private val markLand by lazy { SRelief.of(dir, lat0, lon0) }
    private fun marks(p: Prog, l: SLight?) { var given = false; for (q in famous) { val d = hypot(q.x - x, q.y - y); if (d > q.m.sight + q.m.reach) { if (d > q.m.sight * 1.4f + q.m.reach && q.near != null) { drop(q.near); drop(q.far); q.near = null; q.far = null; q.asked = false }; continue }
            if (!q.asked) { q.asked = true; makers.execute { runCatching { val m = q.m; val h = markLand; val t = m.stands { a, b -> h.at(q.x + a, q.y + b) }; if (m.span != null) { q.g1 = h.at(q.x + m.ex(0f, m.span.long), q.y + m.ey(0f, m.span.long)); q.g0 = h.at(q.x + m.ex(0f, -m.span.long), q.y + m.ey(0f, -m.span.long)) }; q.z = t; val up = { a: Float, b: Float -> h.at(q.x + a, q.y + b) - t }; q.made = arrayOf(m.mesh(true, up), m.mesh(false, up)) } } }
            val w = q.made; if (w != null && !given) { given = true; q.near = buf(w[0]); q.far = buf(w[1]); q.made = null }; if (q.near == null || l == null && d > 140f + q.m.reach) continue; if (l != null && !inView(q.x, q.y, q.z + 60f, q.m.reach + 130f)) continue
            put(p, q.x, q.y, q.m.head, q.z); if (l != null) glUniform2f(p["uFoot"], q.z, sees(l)); draw(if (d < (if (q.m.sight < 3000f) 130f else 260f) + q.m.reach) q.near else q.far); if (l != null && q.m.span != null && d < 3200f + q.m.reach) { decked = true; stream(p, q); decked = false; put(p, 0f, 0f, 0f) } } }
    // ---- trams, trains and ferries on their lines: each kind's body is made off the drawing thread the first time one is near
    private val hulls = arrayOfNulls<Array<Buf>>(8); private val hullsMade = java.util.concurrent.atomic.AtomicReferenceArray<Array<SMesh>?>(8); private val hullsAsked = BooleanArray(8)
    private fun hull(k: Int): Array<Buf>? { if (k !in 0..7) return null; hulls[k]?.let { return it }; hullsMade.getAndSet(k, null)?.let { m -> return Array(m.size) { buf(m[it]) }.also { hulls[k] = it } }
        if (!hullsAsked[k]) { hullsAsked[k] = true; makers.execute { runCatching { hullsMade.set(k, when { k >= SWay.FERRY -> StreetHulls.boat(k).let { arrayOf(it.mesh.copy(), it.far.copy()) }; k == SWay.OLD -> arrayOf(StreetHulls.oldTram()); else -> arrayOf(StreetHulls.car(k), StreetHulls.leaves(k, 1f), StreetHulls.leaves(k, -1f), StreetHulls.nose(k)) }) } } }; return null }
    private fun clear(b: Buf) { if (b.see > 0) { bind(b); glDrawArrays(GL_TRIANGLES, b.n - b.see, b.see) } }
    /** How high the ground or the water is under a craft. Beyond the net of heights round the player the net's own edge went on for ever, and ferries far off hung in the sky: there the map of heights is asked, off the drawing thread, now and then. */
    private fun ground(c: SCraft): Float { val h = land; if (c.x > h.ox + SHills.STEP && c.y > h.oy + SHills.STEP && c.x < h.x1 - SHills.STEP && c.y < h.y1 - SHills.STEP) { c.low = Float.NaN; return h.at(c.x, c.y) }
        if (time - c.lowAt > 1.5f || time < c.lowAt) { c.lowAt = time; val x = c.x; val y = c.y; makers.execute { runCatching { c.low = markLand.at(x, y) } } }; return c.low }
    /** The vehicles of the lines round the player, or the glass of the near ones. */
    private fun lines(p: Prog, l: SLight, glass: Boolean) { val f = fleet ?: return; if (f.crafts.isEmpty() && stopsBuf == null) return; val far = max(sees(l), min(2600f, l.fog * 3f)); lie(p, false); fade(p); lean(p); if (!glass) glUniform1f(p["uFog"], far)
        for (c in f.crafts) { if (c.hidden || c.sunk) continue; val d = hypot(c.x - x, c.y - y); if (d > far || glass && d > NEAR + c.half) continue; val z = ground(c); if (z.isNaN() || !inView(c.x, c.y, z + 4f, c.half + 8f)) continue; val b = hull(c.kind) ?: continue
            fun part(q: Buf) = if (glass) clear(q) else draw(q)
            col(p, "uTint", c.way.color); glUniform3f(p["uTint2"], if (light.night > .15f) 1f else .22f, .28f, .40f)
            if (c.sea) { put(p, c.x, c.y, c.head, z + .05f * sin(time * .8f + c.half)); part(b[if (d < 260f) 0 else 1]) } else if (c.kind == SWay.OLD) { put(p, c.x, c.y, c.head, z); part(b[0]) } else for (i in 0 until c.cars) { val ax = c.at[i * 3]; val ay = c.at[i * 3 + 1]; wagon(p, b, c.form, i, c.cars, ax, ay, c.at[i * 3 + 2], land.at(ax, ay), c.open, d < 220f, glass) }
            if (!glass && d < 70f + c.half) { val g = land.at(c.x, c.y); f.riders(c, if (set.quality == 1) 12 else 28, if (crew?.craft === c) crew!!.seat else -1) { q -> c.out(q.x, q.y, there); if (hypot(there[0] - x, there[1] - y) < 45f) person(p, q.who, q.top, q.low, there[0], there[1], there[2] + q.head, g + q.z, q.phase, q.pace, q.pose, q.size) } } }
        if (!glass) { lie(p, true); f.waiters(x, y, { a, b -> world?.free(a, b) != false }) { q -> person(p, q.who, q.top, q.low, q.x, q.y, q.head, q.z + pad(q.x, q.y), q.phase, q.pace, q.pose, q.size) } }
        stopsBuf?.let { b -> lie(p, true); put(p, 0f, 0f, 0f); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, stopsTex); if (glass) clear(b) else draw(b); glBindTexture(GL_TEXTURE_2D, signs) }
        if (!glass) glUniform1f(p["uFog"], sees(l)); lie(p, true); put(p, 0f, 0f, 0f) }
    /** How full the roads are: twice a day everyone is on the way at once. */
    private fun rush(h: Float) = when { h in 7.2f..9.4f -> 1.6f; h in 16.8f..20.4f -> 2f; h in 1f..5.5f -> .35f; h > 22.5f || h < 6.5f -> .7f; else -> 1f }
    /** The traffic on a bridge, where it is too far for the street's own. */
    private fun stream(p: Prog, q: Mark) { val s = q.m.span!!; if (q.g0.isNaN()) return
        lanes(s) { i, h, e, lane, yy, slow ->
            var x0 = e * (s.half - 2.6f - lane * 3.6f)
            // whoever comes up to the player goes round
            if (aloft === q) { val lx = q.m.ix(this.x - q.x, this.y - q.y); val ly = q.m.iy(this.x - q.x, this.y - q.y); val near = 1f - ((abs(yy - ly) - 9f) / 34f).coerceIn(0f, 1f); if (near > 0f && abs(x0 - lx) < 3.3f) x0 += (if (abs(x0) > s.half - 4f) -e else if (abs(x0) - 3.6f < 2f) e else if (x0 > lx) 1f else -1f) * 3.7f * near * near * (3 - 2 * near) }
            val x = q.x + q.m.ex(x0, yy); val yw = q.y + q.m.ey(x0, yy); val d = hypot(x - this.x, yw - this.y); if (d > 2600f || taken.contains(q.m.name + i)) return@lanes
            val t = rideOf(h); val z = s.high(yy, q.g0, q.g1, land.at(x, yw)); if (!inView(x, yw, z, 4f)) return@lanes; col(p, "uTint", tintOf(h)); glUniform3f(p["uTint2"], if (light.night > .15f) 1f else 0f, if (slow && e > 0) 1f else 0f, 0f); put(p, x, yw, q.m.head + (if (e > 0) 0f else 180f), z); draw(rides[t][2]) }
        put(p, 0f, 0f, 0f) }
    /** The cars on a bridge at this moment: each one's number, its look, its way (+1 or -1), its lane, where along the bridge it is, and whether the traffic crawls. */
    private inline fun lanes(s: SSpan, one: (Int, Int, Float, Int, Float, Boolean) -> Unit) { val slow = rush(hourNow) > 1.5f; val gap = if (slow) 13f else if (hourNow in 1f..5.5f) 130f else if (hourNow > 22f || hourNow < 6.5f) 52f else 30f; val n = (s.long * 2 / gap).toInt(); val lanes = if (s.half < 18f) 3 else 4; for (i in 0 until n) { val h = StreetShapes.mix(i * 31, 7); val e = if (i % 2 == 0) 1f else -1f; val lane = h % lanes; val v = if (slow) 7f - lane * 1.2f + (if (e > 0) 0f else 9f) else 25f - lane * 3f; val y = -s.long + Math.floorMod(((i * gap + h % 20 * gap / 40f + time * v) * 100).toLong(), (s.long * 200).toLong()) / 100f; one(i, h, e, lane, y * e, slow) } }
    private fun rideOf(h: Int) = intArrayOf(0, 1, 0, 4, 1, 0, 6, 5)[h / 7 % 8].coerceAtMost(rides.size - 1)
    private fun tintOf(h: Int) = intArrayOf(0xE9E9E6, 0x1E2124, 0x8E959A, 0xA3222A, 0x2B4A7A, 0xD8D3C6)[h / 3 % 6]
    /** Those taken out of the traffic. */
    private val taken = HashSet<String>()
    /** The car of the bridge's traffic beside the player, stopped and made one's own; with [take] false it is only looked for. */
    private fun bridgeCar(take: Boolean = true): SCar? { val q = aloft ?: return null; val s = q.m.span!!; if (q.g0.isNaN()) return null
        val lx = q.m.ix(x - q.x, y - q.y); val ly = q.m.iy(x - q.x, y - q.y); var best = 14f; var found: SCar? = null; var mark = ""
        lanes(s) { i, h, e, lane, yy, _ -> val x0 = e * (s.half - 2.6f - lane * 3.6f); val d = hypot(x0 - lx, yy - ly); if (d < best && !taken.contains(q.m.name + i)) { best = d; mark = q.m.name + i
            found = SCar(rideOf(h), tintOf(h), q.x + q.m.ex(x0, yy), q.y + q.m.ey(x0, yy), q.m.head + (if (e > 0) 0f else 180f)) } }
        val c = found ?: return null; if (take) { taken += mark; c.parked = true; life.cars += c }; return c }
    /** The bridge the player is on, high over what lies under it. */
    private var aloft: Mark? = null; private var rise = 0f
    // of the famous buildings of the whole city, those with a bridge or a paving round here: asked for every car of every picture
    private var spansNear = emptyArray<Mark>(); private var pavedNear = emptyArray<Mark>(); private var nearX = Float.NaN; private var nearY = 0f; private val spansAll by lazy { famous.filter { it.m.span != null }.toTypedArray() }; private val pavedAll by lazy { famous.filter { it.m.floors.isNotEmpty() }.toTypedArray() }
    private fun around(x: Float, y: Float): Boolean { if (abs(x - nearX) + abs(y - nearY) < 800f) return true; if (abs(x - this.x) + abs(y - this.y) > 400f) return false; nearX = this.x; nearY = this.y; val r = 1300f
        spansNear = spansAll.filter { abs(it.x - nearX) + abs(it.y - nearY) < it.m.reach * 1.5f + r }.toTypedArray(); pavedNear = pavedAll.filter { abs(it.x - nearX) + abs(it.y - nearY) < it.m.reach * 2f + r }.toTypedArray(); return true }
    private fun deckAt(x: Float, y: Float): Mark? { for (q in if (around(x, y)) spansNear else spansAll) { val s = q.m.span ?: continue; if (q.g0.isNaN()) continue; val dx = x - q.x; val dy = y - q.y; if (abs(dx) + abs(dy) < q.m.reach * 1.5f && abs(q.m.ix(dx, dy)) < s.half + 2f && abs(q.m.iy(dx, dy)) < s.long) return q }; return null }
    private fun rise(q: Mark, x: Float, y: Float): Float { val g = land.at(x, y); return q.m.span!!.high(q.m.iy(x - q.x, y - q.y), q.g0, q.g1, g) - g }
    /** The height of what the player walks on. */
    private fun floorAt(x: Float, y: Float) = land.at(x, y) + lifted(x, y)
    /** Keeps those on a bridge between its railings, and knows when one goes on or off it. */
    private fun onBridge() { if (famous.isEmpty() || room != null) { aloft = null; life.aloft = false; return }; val c = life.drive; val q = deckAt(x, y); if (q == null) aloft = null else if (aloft !== q) { val s = q.m.span!!; val r = rise(q, x, y); if (r < 6f && sunk <= 0f || drop && abs(q.m.iy(x - q.x, y - q.y)) < s.sea) aloft = q else if (flying && z >= r - 1f) { aloft = q; z = max(0f, z - r) } }; drop = false; life.aloft = aloft != null
        val a = aloft ?: return; val m = a.m; val s = m.span!!; if (life.ride != null) return; val lx = m.ix(x - a.x, y - a.y); val ly = m.iy(x - a.x, y - a.y); val w = s.half - (if (c != null) c.hw + .35f else .6f); if (abs(lx) > w) { val e = lx.coerceIn(-w, w); x = a.x + m.ex(e, ly); y = a.y + m.ey(e, ly); if (c != null) { c.x = x; c.y = y } } }
    /** The bridge over a road the player is on, and how high up it is. */
    private var deck: SFlyover? = null; private var deckHigh = 0f; private val deckAt2 = FloatArray(2)
    private fun onDeck() {
        val w = world; if (w == null || room != null || life.ride != null) { deck = null; deckHigh = 0f; return }
        val d = deck ?: w.decks.foot(x, y); if (d == null) { deckHigh = 0f; return }
        val c = life.drive; val h = w.decks.hold(d, x, y, if (c != null) c.hw + .2f else .5f, deckAt2)
        if (h < 0f || d !in w.decks.all) { deck = null; deckHigh = 0f; return }
        deck = d; deckHigh = h
        if (deckAt2[0] != x || deckAt2[1] != y) { x = deckAt2[0]; y = deckAt2[1]; if (c != null) { c.x = x; c.y = y } }
    }
    /** How far over the land the player is: on a great bridge or on one over a road. */
    private fun lifted(x: Float, y: Float) = aloft?.let { rise(it, x, y) } ?: max(deckHigh, paved(x, y))
    /** How far over the land a great mosque's paving is here (it stands level on the highest of the ground, so a slope falls away under it); eased up over three metres of steps round it. */
    private fun paved(x: Float, y: Float): Float {
        var up = 0f; for (q in if (around(x, y)) pavedNear else pavedAll) { val l = q.m.floors; val dx = x - q.x; val dy = y - q.y; if (abs(dx) + abs(dy) > q.m.reach * 2f) continue; val lx = q.m.ix(dx, dy); val ly = q.m.iy(dx, dy)
            for (f in l) { val out = max(0f, max(abs(lx - f[0]) - f[2], abs(ly - f[1]) - f[3])); if (out < 3f) up = max(up, max(0f, q.z + f[4] - land.at(x, y)) * (1f - out / 3f)) } }
        return up
    }
    /** How far over the land a vehicle goes: on a bridge if it runs along one. */
    private fun riseOf(c: SCar): Float { if (c === life.drive) return lifted(c.x, c.y); if (c === life.ride?.car) return aloft?.let { rise(it, c.x, c.y) } ?: c.level; if (famous.isEmpty()) return c.level; val q = deckAt(c.x, c.y) ?: return c.level; return if (q.m.over(c.x - q.x, c.y - q.y, sn(c.head), cs(c.head))) rise(q, c.x, c.y) else c.level }
    private fun drop(b: Buf?) { if (b != null) { one[0] = b.id; glDeleteBuffers(1, one, 0) } }

    override fun onSurfaceCreated(g: GL10?, c: EGLConfig?) { bound = 0; used = -1; deckNow = Float.NaN; ps = null; pt = prog("#define TOWN\n" + StreetShader.VS, "#define STREET\n" + StreetShader.FS); pn = prog("#define TOWN\n" + StreetShader.VS, "#define STREET\n" + StreetShader.FS.replace("discard;", "c=c;")); pw = prog(StreetShader.VS, "#define STREET\n" + StreetShader.FS); pd = prog("#define TOWN\n" + StreetShader.VS, StreetShader.DEPTH_FS); pk = prog(StreetShader.SKY_VS, StreetShader.SKY_FS); pf = prog(StreetShader.SKY_VS, StreetShader.FALL_FS); pp = prog(StreetShader.POST_VS, StreetShader.POST_FS); po = prog(StreetShader.POST_VS, StreetShader.DOME_FS); pm = prog("#define TOWN\n" + StreetShader.VS, StreetShader.MASK_FS); pg = prog(StreetShader.GRASS_VS, StreetShader.GRASS_FS)
        val albedo = scan("albedo.jpg"); val relief = scan("normal.jpg"); photo = if (albedo != 0 && relief != 0) 1f else 0f; on(8, albedo); on(9, relief); on(10, scan("scans.jpg")); shopTex = 0; shopStamp = -1
        soft = made(SNoise.soft, SNoise.N, SNoise.N, true); fine = made(SNoise.fine, SNoise.D, SNoise.D, true); hillTex = 0; hillsShown = null; dome = 0; domeAt = 0; mask = 0; mX = 1e9f; blades = buf(SGrass.mesh(4600)); flat = buf(SMesh(64).apply { flat(-1f, -1f, 1f, 1f, 0f, 0) }); liner = buf(StreetPlanes.liner()); light1 = buf(StreetPlanes.light()); lamps = Array(4) { buf(StreetPlanes.lamps(it >= 2, it % 2 == 1)) }; trail = buf(StreetPlanes.trail())
        gear.fill(null); balls.clear(); herd.fill(null); gills = emptyArray(); rodBuf = null; kiteBuf = null; rayOf = null; handBufs.clear(); finest.clear(); styles.forEach { it.clear() }; mineBuf = null; mineKey = ""; mineAsked = ""; beastB = null; beastIs = -1; backdrop = null; snapTex = 0; isleOf = -1f; isleBuf = null; shipBuf = null; rayBuf = null; people = Array(StreetShapes.PEOPLE * 2) { buf(StreetShapes.person(it % StreetShapes.PEOPLE, it < StreetShapes.PEOPLE)) }; upper = arrayOf(buf(StreetCulture.upper(true)), buf(StreetCulture.upper(false))); rides = Array(StreetShapes.RIDES) { StreetVehicles.all[it].let { v -> arrayOf(buf(v.near.copy()), buf(v.glass.copy()), buf(v.far.copy())) } }; trees = Array(StreetTrees.COUNT * 2) { buf(StreetTrees.all[it].copy()) }; plates = 0; platesOf = null; carpet = IntArray(StreetCarpet.SIDE * StreetCarpet.SIDE); carpetN = IntArray(carpet.size); carpetB = arrayOfNulls(carpet.size); carpetKey = LongArray(carpet.size) { Long.MIN_VALUE }; marksBuf = 0
        bulbs = Array(3) { i -> buf(SMesh().apply { for (e in floatArrayOf(-.145f, .145f)) ball(0f, e, 2.63f + i * .25f, .085f, .085f, .085f, intArrayOf(0x3CFF7A, 0xFFC23A, 0xFF3A2C)[i], K.GLOW, 8, 5) }) }; puff = buf(SMesh(64).apply { quad(-.5f, 0f, -.5f, .5f, 0f, -.5f, .5f, 0f, .5f, -.5f, 0f, .5f, 0xFFFFFF, K.PUFF) })
        birds = arrayOf(buf(StreetShapes.bird(0xF2F2F0, 0xC9CDD2, 0x3A3D42, 0xE8B23A)), buf(StreetShapes.bird(0x8A8F98, 0x9AA0A8, 0x3A3D42, 0x6A5A4A)), buf(StreetShapes.bird(0x2B2D33, 0x35383F, 0x1C1D21, 0x3A3A3A))); cats = Array(COATS.size * 2) { val (a, b, t) = COATS[it % COATS.size]; buf(if (it < COATS.size) StreetShapes.pet(false, a, b, t) else StreetShapes.sitting(a, b, t)) }; dog = buf(StreetShapes.pet(true, 0xB59468, 0xE8DCC8))
        beam = buf(SMesh(256).apply { for (i in 0 until 6) quad(-2.6f, i * 2f - 1f, .02f, 2.6f, i * 2f - 1f, .02f, 2.6f, i * 2f + 1f, .02f, -2.6f, i * 2f + 1f, .02f, 0xFFE9C4, K.POOL, 0f, i / 6f, 1f, (i + 1) / 6f) })
        blob = buf(SMesh(64).apply { quad(-1f, -1f, .03f, 1f, -1f, .03f, 1f, 1f, .03f, -1f, 1f, .03f, 0, K.SHADE, 0f, 0f, 1f, 1f) })
        glGenBuffers(1, one, 0); tri = one[0]; glBindBuffer(GL_ARRAY_BUFFER, tri); val q = ByteBuffer.allocateDirect(24).order(ByteOrder.nativeOrder()); q.asFloatBuffer().put(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f)); glBufferData(GL_ARRAY_BUFFER, 24, q, GL_STATIC_DRAW)
        for (q in famous) { q.near = null; q.far = null; q.made = null; q.asked = false }; hulls.fill(null); hullsAsked.fill(false); stopsBuf = null; stopsTex = 0; fleet?.stale = true; hallBuf = null; hallKey = ""; hallWant = ""; bore = null; boreOf = -1; hallTex = 0; hallSaid = ""; eggBuf.clear()
        glowTex = 0; ground = null; pools = null; solid = null; far = null; horizon = null; roomBuf = null; airBuf = null; carryBuf = null; carryNew = true; roomNew = room != null; stage.clear(); staged = null; signs = 0; picTex = 0; shadowTex = 0; picW = 0; shX = 1e9f; last = 0L
        // the drawing surface was lost with the town in it (its corners are let go once drawn): built again from the phone's copy
        if (world != null || !busy) load(world?.cx ?: x, world?.cy ?: y) }
    override fun onSurfaceChanged(g: GL10?, w: Int, h: Int) { vw = w; vh = h; picW = 0 }

    private fun tex(w: Int, h: Int, f: Int): Int { glGenTextures(1, one, 0); val t = one[0]; glBindTexture(GL_TEXTURE_2D, t); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, null); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, f); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, f); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); return t }
    private fun frame(t: Int, w: Int, h: Int): IntArray { val o = IntArray(2); glGenFramebuffers(1, o, 0); glBindFramebuffer(GL_FRAMEBUFFER, o[0]); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0); glGenRenderbuffers(1, o, 1); glBindRenderbuffer(GL_RENDERBUFFER, o[1]); glRenderbufferStorage(GL_RENDERBUFFER, deep, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, o[1])
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE && deep != GL_DEPTH_COMPONENT16) { deep = GL_DEPTH_COMPONENT16; glRenderbufferStorage(GL_RENDERBUFFER, deep, w, h) }; return o }
    private var photo = 0f
    /** One atlas of scanned surfaces put on the chip, sharp also when looked along (the street under one's feet). */
    private fun scan(name: String): Int { val b = runCatching { photos(name) }.getOrNull() ?: return 0; glGenTextures(1, one, 0); val t = one[0]; glBindTexture(GL_TEXTURE_2D, t); GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0); glGenerateMipmap(GL_TEXTURE_2D); b.recycle()
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); glTexParameterf(GL_TEXTURE_2D, 0x84FE, 4f); return t }
    /** One of the made pictures, put on the chip with its smaller copies. */
    private fun made(b: ByteArray, w: Int, h: Int, small: Boolean): Int { glGenTextures(1, one, 0); val t = one[0]; glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 4); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, SNoise.buffer(b)); if (small) glGenerateMipmap(GL_TEXTURE_2D); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, if (small) GL_LINEAR_MIPMAP_LINEAR else GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, if (small) GL_REPEAT else GL_CLAMP_TO_EDGE); return t }
    private fun plate(t: Int): Int { glGenFramebuffers(1, one, 0); glBindFramebuffer(GL_FRAMEBUFFER, one[0]); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0); return one[0] }
    private var glowTex = 0; private var glowX = 0f; private var glowY = 0f
    private fun glows(p: Prog) { on(7, glowTex); glUniform1i(p["uGlow"], 7); glUniform3f(p["uGlowAt"], glowX, glowY, 1f / SGlow.SIDE) }
    private var shopTex = 0; private var shopStamp = -1
    /** The sheet of what is on sale, put on the chip whenever there is a newer one; the shop one stands in is stocked again with it. */
    private fun stock() { val n = StreetMarket.stamp; if (n == shopStamp || room == null) return; val b = StreetMarket.sheet ?: return; val first = shopTex == 0; shopStamp = n; if (first) { glGenTextures(1, one, 0); shopTex = one[0] }; glBindTexture(GL_TEXTURE_2D, shopTex); GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0); glGenerateMipmap(GL_TEXTURE_2D)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); glTexParameterf(GL_TEXTURE_2D, 0x84FE, 4f); on(11, shopTex)
        if (stocked != n) { stocked = n; door?.let { d -> if (sea == null) again() } } }
    private var stocked = 0
    private fun on(unit: Int, t: Int) { glActiveTexture(GL_TEXTURE0 + unit); glBindTexture(GL_TEXTURE_2D, t); glActiveTexture(GL_TEXTURE0) }
    /** The sky as a mirror sees it: whole when the light has changed, else a strip a frame. */
    private fun mirror(l: SLight) { if (dome == 0) { dome = tex(DOME, DOME, GL_LINEAR); domeFb = plate(dome); domeKey = "" }; val whole = domeKey != lightKey; domeKey = lightKey; if (whole) domeAt = 0; val rows = if (whole) DOME else 8; if (domeAt >= DOME) { domeAt++; if (domeAt > DOME + (if (thrift > 0) 240 else 90)) domeAt = 0; return }
        glBindFramebuffer(GL_FRAMEBUFFER, domeFb); glViewport(0, 0, DOME, DOME); glDisable(GL_DEPTH_TEST); glEnable(GL_SCISSOR_TEST); glScissor(0, domeAt, DOME, rows); screen(po!!, l, l.moon, l.cloud); glDisable(GL_SCISSOR_TEST); domeAt += rows }
    /** Where lawn is round the player, from above. */
    private fun plan() { val b = ground ?: return; if (mask == 0) { mask = tex(256, 256, GL_LINEAR); maskFb = plate(mask); mX = 1e9f }; if (hypot(x - mX, y - mY) < 5f && maskOf === b) return; mX = x; mY = y; maskOf = b; val s = 2f / SGrass.MASK; Matrix.setIdentityM(m1, 0); m1[0] = s; m1[5] = s; m1[10] = -.01f; m1[12] = -x * s; m1[13] = -y * s
        val p = pm!!; glBindFramebuffer(GL_FRAMEBUFFER, maskFb); glViewport(0, 0, 256, 256); glClearColor(0f, 0f, 0f, 1f); glClear(GL_COLOR_BUFFER_BIT); glDisable(GL_DEPTH_TEST); glUseProgram(p.id); glUniformMatrix4fv(p["uM"], 1, false, m1, 0); on(2, soft); glUniform1i(p["uNoi"], 2); glUniform4f(p["uGrid"], 0f, 0f, 0f, 0f); fade(p); lean(p); put(p, 0f, 0f, 0f); draw(b) }
    private fun size(k: Float = scale) { val s = min(1f, (if (set.quality == 1) 720f else 1080f) / min(vw, vh)) * k; val w = max(64, (vw * s).toInt()); val h = max(64, (vh * s).toInt()); if (w == picW && h == picH && picTex != 0) return; if (picTex != 0) { one[0] = picTex; glDeleteTextures(1, one, 0); one[0] = picFb; glDeleteFramebuffers(1, one, 0); one[0] = picRb; glDeleteRenderbuffers(1, one, 0) }; picW = w; picH = h; picTex = tex(w, h, GL_LINEAR); val o = frame(picTex, w, h); picFb = o[0]; picRb = o[1] }

    /** A piece of town goes to the graphics chip two megabytes a frame, so walking on does not stop for it. */
    private fun take() { val w = came; if (w != null && staged == null) { came = null; staged = w; stagedBoard = board; board = null; for (m in listOf(w.ground, w.pools, w.solid, w.far, w.horizon)) { glGenBuffers(1, one, 0); glBindBuffer(GL_ARRAY_BUFFER, one[0]); glBufferData(GL_ARRAY_BUFFER, max(32, m.n * 4), null, GL_STATIC_DRAW); stage += Up(m, one[0]) } }
        val s = staged ?: return; for (pass in 0 until (if (ground == null) 6 else 1)) { val u = stage.firstOrNull { it.at < it.m.n } ?: break; val l = u.m.pieces; var n = min(if (ground == null) copy.capacity() / 4 else if (thrift > 0) 1 shl 16 else 1 shl 17, u.m.n - u.at); copy.clear(); if (l == null) copy.asIntBuffer().put(u.m.a, u.at, n) else { val i = u.at / SMesh.PIECE; val o = u.at % SMesh.PIECE; n = min(n, SMesh.PIECE - o); copy.asIntBuffer().put(l[i]!!, o, n); if (o + n >= SMesh.PIECE) l[i] = null }; copy.limit(n * 4); glBindBuffer(GL_ARRAY_BUFFER, u.id); glBufferSubData(GL_ARRAY_BUFFER, u.at * 4, n * 4, copy); u.at += n; if (u.at >= u.m.n) { u.m.a = IntArray(0); u.m.pieces = null } }
        if (stage.any { it.at < it.m.n }) return; if (room != null && world != null && ground != null) return   // swapped once back in the street
        listOf(ground, pools, solid, far, horizon).forEach { drop(it) }; if (glowTex != 0) { one[0] = glowTex; glDeleteTextures(1, one, 0) }; glowTex = made(s.glow ?: SGlow.none(), SGlow.N, SGlow.N, false); glowX = s.cx; glowY = s.cy; ground = Buf(stage[0].id, s.ground.corners); pools = Buf(stage[1].id, s.pools.corners); solid = Buf(stage[2].id, s.solid.corners); far = Buf(stage[3].id, s.far.corners); horizon = Buf(stage[4].id, s.horizon.corners); chunks = s.chunks; orderOf = null; land = s.hills; if (world?.rough == true) carpetKey.fill(Long.MIN_VALUE); stage.clear(); staged = null
        stagedBoard?.let { b -> if (signs != 0) { one[0] = signs; glDeleteTextures(1, one, 0) }; glGenTextures(1, one, 0); signs = one[0]; glBindTexture(GL_TEXTURE_2D, signs); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); glTexParameterf(GL_TEXTURE_2D, 0x84FE, 4f); GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0); glGenerateMipmap(GL_TEXTURE_2D); b.recycle() }; stagedBoard = null
        val low = set.quality == 1; world = s; life.enter(s, ((if (low) 7 else 12) * set.crowd * rush(hour())).toInt(), ((if (low) 32 else 80) * set.crowd).toInt()); shX = 1e9f; if (fresh) { fresh = false; begin(s); drop = true }; loading = false; failed = false }

    private fun bind(b: Buf) { if (b.id == bound) return; glBindBuffer(GL_ARRAY_BUFFER, b.id); bound = b.id; glVertexAttribPointer(0, 3, GL_FLOAT, false, 32, 0); glVertexAttribPointer(1, 4, GL_BYTE, false, 32, 12); glVertexAttribPointer(2, 4, GL_UNSIGNED_BYTE, false, 32, 16); glVertexAttribPointer(3, 3, GL_FLOAT, false, 32, 20) }
    private fun draw(b: Buf?) { if (b == null || b.n == 0) return; bind(b); glDrawArrays(GL_TRIANGLES, 0, b.n - b.see) }
    private fun put(p: Prog, x: Float, y: Float, h: Float, z: Float = 0f, swing: Float = 0f, knee: Float = 0f, pose: Float = 0f, size: Float = 1f) {
        // high on a bridge each thing stands level at the height of its own middle: bent corner by corner to the land far under it, it all came out crooked
        var up = z + rise; if (rise > 2f) { lie(p, false); up += land.at(x, y); unlaid = true } else if (unlaid) { lie(p, true); unlaid = false }
        glUniform4f(p["uAt"], x, y, sn(h), cs(h)); glUniform4f(p["uMove"], swing, knee, pose, size); glUniform1f(p["uZ"], up); val dk = if (rise > 20f || decked) .8f else 0f; if (dk != deckNow) { deckNow = dk; glUniform1f(p["uDeck"], dk) } }
    private var unlaid = false; private var airBuf: Buf? = null; private var decked = false; private var beam: Buf? = null
    private fun col(p: Prog, n: String, c: Int) = glUniform3f(p[n], (c shr 16 and 255) / 255f, (c shr 8 and 255) / 255f, (c and 255) / 255f)
    /** The land under what is drawn next: on for all that stands in the town, off for what has its height already. */
    private var laid = false
    /** The player's own clothes, skin and hair. */
    private fun dress(p: Prog, q: SWear = set.wear, who: Int = set.who) { col(p, "uTint", if (q.cut < 0 && (who == 1 || who == 10)) q.low else q.top); col(p, "uTint2", q.low); glUniform4f(p["uWear"], q.print + 10f * q.weave, q.skin, if (q.tone >= 0) 0f else q.hair, 3.7f); glUniform2f(p["uBuild"], q.weight, q.muscle) }
    private fun plain(p: Prog) = glUniform4f(p["uWear"], 0f, 0f, 0f, 0f)
    private fun lie(p: Prog, on: Boolean) { unlaid = false; laid = on; glUniform4f(p["uGrid"], land.ox, land.oy, 1f / SHills.STEP, if (on) 1f else 0f) }
    private fun ground(p: Prog) { glUniform4fv(p["uHill"], 81, land.h, 0); lie(p, true); fade(p); lean(p) }
    /** From where to where things sink away; turned round, where they come up. */
    private fun fade(p: Prog, a: Float = 0f, b: Float = 0f) = glUniform2f(p["uFade"], a, b)
    private fun lean(p: Prog, roll: Float = 0f, nod: Float = 0f) = glUniform4f(p["uLean"], roll, nod, 0f, 0f)
    private fun farI() = when { set.far < 450f -> 0; set.far < 850f -> 1; set.far < 1250f -> 2; set.far < 1750f -> 3; set.far < 2350f -> 4; else -> 5 }
    private fun seen(x: Float, y: Float, z: Float, r: Float) = inView(x, y, z + land.at(x, y), r)
    private fun inView(x: Float, y: Float, z: Float, r: Float): Boolean { for (i in 0 until 4) { val o = i * 4; if (planes[o] * x + planes[o + 1] * y + planes[o + 2] * z + planes[o + 3] < -r) return false }; return true }
    private fun cull() { for (i in 0 until 4) { val s = if (i % 2 == 0) 1f else -1f; val r = i / 2; val a = full[3] + s * full[r]; val b = full[7] + s * full[4 + r]; val c = full[11] + s * full[8 + r]; val d = full[15] + s * full[12 + r]; val l = kotlin.math.sqrt(a * a + b * b + c * c).coerceAtLeast(1e-6f); planes[i * 4] = a / l; planes[i * 4 + 1] = b / l; planes[i * 4 + 2] = c / l; planes[i * 4 + 3] = d / l } }
    /** Those who stand right before one, with every lash and fold: made aside when somebody first comes that near, null until it is there. */
    /** The many looks of people, made aside when first met and put away again when long unseen: far, near and right before one. */
    private inner class Wardrobe(val level: Int, val room: Int) { private val have = object : LinkedHashMap<Int, Buf>(32, .75f, true) {}; private val raw = java.util.concurrent.ConcurrentHashMap<Int, SMesh>(); private val asked: MutableSet<Int> = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<Int, Boolean>())
        fun of(i: Int): Buf? { have[i]?.let { return it }; raw.remove(i)?.let { m -> val b = buf(m); have[i] = b; if (have.size > room) { val e = have.entries.iterator(); val old = e.next(); e.remove(); drop(old.value); asked.remove(old.key) }; return b }
            if (asked.size < room + 6 && asked.add(i)) stylers.execute { runCatching { raw[i] = StreetPeople.make(i, level > 0, level > 1) }.onFailure { asked.remove(i) } }; return null }
        fun clear() { have.clear(); raw.clear(); asked.clear() } }
    private val stylers = lane("street-people", Thread.MIN_PRIORITY + 1)
    private val finest = Wardrobe(2, 7); private val styles = arrayOf(Wardrobe(0, 130), Wardrobe(1, 34))
    private fun faceOf(i: Int): Buf? = finest.of(i)
    /** The look [i], near or far; far off or not made yet the other one does, or its plain body. */
    private fun styled(i: Int, near: Boolean): Buf? = if (i < StreetPeople.COUNT) null else if (near) styles[1].of(i) ?: styles[0].of(i) else styles[0].of(i)
    /** The one being drawn has a trade's things on. */ private var working = false
    /** The player's own body, built anew aside whenever something of it is changed; the old one is worn until then. */
    private var mineBuf: Buf? = null; private var mineKey = ""; private var mineAsked = ""; @Volatile private var mineRaw: Pair<String, SMesh>? = null
    private fun mine(): Buf { val w = set.wear; val who = set.who.coerceIn(0, StreetPeople.ALL - 1); val key = "$who|${w.form}|${set.quality == 1}"; mineRaw?.let { (k, m) -> mineRaw = null; if (k == key) { drop(mineBuf); mineBuf = buf(m); mineKey = k } }
        if (mineKey != key && mineAsked != key) { mineAsked = key; val close = set.quality != 1; tailor.execute { if (mineAsked == key && !closed) runCatching { val m = StreetPeople.make(who, true, close, w); if (mineAsked == key) mineRaw = key to m } } }; return mineBuf ?: people[StreetPeople.base(who)] }
    /** One at a time makes the player's body, and only the last one asked for: a finger running over the wardrobe does not start twenty. */
    private val tailor = lane("street-tailor", Thread.NORM_PRIORITY - 1)
    private var beastIs = -1; private var beastB: Buf? = null
    private fun beastBuf(b: SBeast): Buf { beastB?.let { if (beastIs == b.id) return it }; drop(beastB); beastIs = b.id; return buf(b.make()).also { beastB = it } }

    // ------------------------------------------------------------ the wardrobe
    /** The small pictures of the wardrobe: made one by one, kept while there is room, asked for only while somebody looks at them. */
    private val snaps = LinkedHashMap<SPose, SSnap>(64, .75f, true); private val sewn = ConcurrentLinkedQueue<Pair<SSnap, SMesh>>()
    private val snapper = lane("street-snaps", Thread.MIN_PRIORITY + 1)
    fun snap(k: SPose): SSnap = synchronized(snaps) { snaps[k]?.let { return it }; val s = SSnap(k); snaps[k] = s; if (snaps.size > 360) { val i = snaps.values.iterator(); while (i.hasNext() && snaps.size > 300) if (i.next().users <= 0) i.remove() }; s }
    fun want(s: SSnap, on: Boolean) { synchronized(snaps) { s.users += if (on) 1 else -1; if (!on || s.pic != null || s.asked) return; s.asked = true }
        snapper.execute { var n = 0; while (sewn.size > 3 && !closed && n++ < 400) Thread.sleep(8); if (s.users <= 0 || closed) { s.asked = false; return@execute }; runCatching { val b = StreetBeasts.of(s.key.beast); sewn += s to (b?.make() ?: StreetPeople.make(s.key.who, true, false, s.key.wear)) }.onFailure { s.asked = false } } }
    private var snapTex = 0; private var snapFb = 0; private var snapOut = 0; private var snapOutFb = 0; private val snapDots by lazy { ByteBuffer.allocateDirect(SNAP * SNAP * 4).order(ByteOrder.nativeOrder()) }
    /** The light of the wardrobe: over the shoulder of whoever looks, wherever they stand. */
    private fun lamp(a: Float): SLight { val v = floatArrayOf(-sn(a) * .62f - cs(a) * .52f, -cs(a) * .62f + sn(a) * .52f, .66f); val q = kotlin.math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]); for (i in 0..2) v[i] /= q; return SLight(v, floatArrayOf(2.7f, 2.6f, 2.45f), floatArrayOf(1.28f, 1.31f, 1.40f), floatArrayOf(.80f, .83f, .88f), floatArrayOf(.62f, .66f, .73f), floatArrayOf(0f, 0f, 1f), 0f, 0f, 400f, 0f, 0f, 0, 1f) }
    private fun lookAt(a: Float, e: Float, fov: Float, asp: Float, tx: Float, ty: Float, tz: Float, far: Float) { val ce = cs(e); val se = sn(e); val fx = sn(a) * ce; val fy = cs(a) * ce; eye[0] = tx - fx * far; eye[1] = ty - fy * far; eye[2] = tz - se * far; Matrix.perspectiveM(proj, 0, fov, asp, .05f, 200f); Matrix.setLookAtM(view, 0, 0f, 0f, 0f, fx, fy, se, 0f, 0f, 1f); Matrix.multiplyMM(m1, 0, proj, 0, view, 0); Matrix.invertM(inv, 0, m1, 0); Matrix.setLookAtM(view, 0, eye[0], eye[1], eye[2], tx, ty, tz, 0f, 0f, 1f); Matrix.multiplyMM(full, 0, proj, 0, view, 0); cull() }
    /** Draws the next small picture and hands it over; one a frame. */
    private fun snapOne() { val (s, m) = sewn.poll() ?: return; if (s.users <= 0) { s.asked = false; return }; if (snapTex == 0) { snapTex = tex(SNAP * 2, SNAP * 2, GL_LINEAR); snapFb = frame(snapTex, SNAP * 2, SNAP * 2)[0]; snapOut = tex(SNAP, SNAP, GL_LINEAR); snapOutFb = plate(snapOut) }
        val k = s.key; val an = StreetBeasts.of(k.beast); val a = if (an != null) 232f else when (k.part) { 1, 8 -> 196f; 2 -> 188f; 4 -> 222f; 5 -> 334f; 6 -> 214f; 7 -> 146f; else -> 194f }
        val (z, span) = if (an != null) an.eye * .62f to an.eye * 2.1f else when (k.part) { 1 -> 1.625f to .45f; 8 -> 1.45f to .44f; 7 -> .86f to .34f; 2 -> 1.20f to .94f; 3 -> .47f to 1.12f; 4 -> .13f to .46f; 5 -> 1.10f to 1.05f; 6 -> .86f to .34f; else -> .93f to 1.98f }
        val tx = if (an != null) 0f else if (k.part == 6) -.24f else if (k.part == 7) .24f else 0f; lookAt(a, if (k.part == 4) -22f else if (an != null) -10f else -3f, 24f, 1f, tx, if (k.part == 4) .04f else 0f, z, span * 2.352f); val l = lamp(a)
        glBindFramebuffer(GL_FRAMEBUFFER, snapFb); glViewport(0, 0, SNAP * 2, SNAP * 2); glDepthMask(true); glDisable(GL_BLEND); glEnable(GL_DEPTH_TEST); glClearColor(.23f, .25f, .29f, 0f); glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT); on(2, soft); on(3, fine); on(4, dome); on(5, hillTex)
        for (i in 0..3) glEnableVertexAttribArray(i); val p = paint(whole(), l, false, false, 1f); lie(p, false); val b = buf(m); if (an != null) { plain(p); put(p, 0f, 0f, 0f, 0f, .25f, 0f, 0f, an.size) } else { dress(p, k.wear, k.who); put(p, 0f, 0f, 0f, 0f, 0f, 0f, .25f, 1f); glUniform1f(p["uSeed"], 3.7f) }; draw(b); plain(p); drop(b); bound = 0
        val q = pp!!; glBindFramebuffer(GL_FRAMEBUFFER, snapOutFb); glViewport(0, 0, SNAP, SNAP); glDisable(GL_DEPTH_TEST); glUseProgram(q.id); glUniform1f(q["uLite"], 1f); on(0, snapTex); glUniform1i(q["uTex"], 0); glUniform2f(q["uPx"], .5f / SNAP, .5f / SNAP); glUniform3f(q["uSunAt"], 0f, 0f, 0f); glUniform1f(q["uFade"], 1f); glUniform1f(q["uOld"], 0f); triangle()
        snapDots.clear(); glReadPixels(0, 0, SNAP, SNAP, GL_RGBA, GL_UNSIGNED_BYTE, snapDots); val w = if (k.part == 0 && an == null) SNAP * 5 / 8 else SNAP; val x0 = (SNAP - w) / 2; val o = IntArray(w * SNAP); for (y in 0 until SNAP) for (x in 0 until w) { val i = ((SNAP - 1 - y) * SNAP + x0 + x) * 4; o[y * w + x] = (255 shl 24) or ((snapDots.get(i).toInt() and 255) shl 16) or ((snapDots.get(i + 1).toInt() and 255) shl 8) or (snapDots.get(i + 2).toInt() and 255) }
        s.pic = Bitmap.createBitmap(o, w, SNAP, Bitmap.Config.RGB_565); s.asked = false }
    private var backdrop: Buf? = null
    /** While the player is being dressed only they are drawn, in a plain bright room: no street, no shadows, thirty pictures a second. That is what keeps the phone cool here. */
    private fun studio(dt: Float) { val t0 = System.nanoTime(); heed(dt); vx = 0f; vy = 0f; size(1f); for (i in 0..3) glEnableVertexAttribArray(i); glDisable(GL_BLEND); snapOne(); val b = set.body; val wide = vw > vh; val near = closet == 2 && b == null; val hold = if (b != null) max(1f, .5f + b.eye * (if (wide) 3.2f else 4.4f)) else if (near) 1.05f else if (wide) 3.0f else 3.5f; cam += (hold - cam) * min(1f, dt * 9f)
        val a = yaw; val e = pitch.coerceIn(-28f, 14f); val o = if (wide) hold * .38f else 0f; val tz = if (b != null) (if (wide) b.eye * .6f else b.eye * -.35f) else if (wide) (if (near) 1.60f else .95f) else if (near) 1.40f else .42f
        lookAt(a, e, if (wide) 44f else 52f, vw / vh.toFloat(), cs(a) * o, -sn(a) * o, tz, cam); val l = lamp(a); light0 = l
        glBindFramebuffer(GL_FRAMEBUFFER, picFb); glViewport(0, 0, picW, picH); glDepthMask(true); glEnable(GL_DEPTH_TEST); glClearColor(.60f, .63f, .68f, 0f); glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT); on(2, soft); on(3, fine); on(4, dome); on(5, hillTex)
        val p = paint(whole(), l, false, false, 1f); lie(p, false); rise = 0f; val f = backdrop ?: buf(SMesh().apply { val n = 120; val r = 4.6f; for (i in 0 until n) { val u = i * 2 * PI.toFloat() / n; val v = (i + 1) * 2 * PI.toFloat() / n; quad(0f, 0f, 0f, sin(v) * r, cos(v) * r, 0f, sin(u) * r, cos(u) * r, 0f, 0f, 0f, 0f, 0x7E848E, K.FLAT); quad(sin(v) * r, cos(v) * r, 0f, sin(u) * r, cos(u) * r, 0f, sin(u) * r, cos(u) * r, 4.4f, sin(v) * r, cos(v) * r, 4.4f, 0x8C939E, K.FLAT) } }).also { backdrop = it }
        put(p, 0f, 0f, 0f); draw(f); glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ZERO, GL_ONE); glDepthMask(false); put(p, 0f, 0f, 0f, 0f, size = if (b != null) max(.2f, b.eye * .55f) else .42f); draw(blob); glDepthMask(true); glDisable(GL_BLEND)
        person(p, set.who, ME, 0, 0f, 0f, head, 0f, 0f, 0f, 0, 1f); finish(l, true); val left = 32L - (System.nanoTime() - t0) / 1_000_000L; if (left > 1 && sewn.isEmpty()) Thread.sleep(min(left, 30L)) }
    private var light0: SLight? = null
    private fun person(p: Prog, who: Int, c: Int, c2: Int, x: Float, y: Float, h: Float, z: Float, phase: Float, pace: Float, pose: Int, size0: Float) { val size = if (c == ME) size0 * set.wear.tall else size0; person1(p, who, c, c2, x, y, h, z, phase, pace, pose, size, c == ME || who >= 20); glUniform4f(p["uWear"], 0f, 0f, 0f, 0f) }
    private fun person1(p: Prog, who: Int, c: Int, c2: Int, x: Float, y: Float, h: Float, z: Float, phase: Float, pace: Float, pose: Int, size0: Float, plain: Boolean) { val body = if (c == ME) set.who.coerceIn(0, StreetPeople.ALL - 1) else if (plain) who else StreetCulture.body(who, c * 31 + c2, !working); val size = if (plain || working || who == 7 || who >= 20) size0 else size0 * StreetCulture.tall(c * 31 + c2, StreetPeople.woman(body))
        if (!plain) { val s = c * 31 + c2; val k = StreetCulture.skin(s); glUniform4f(p["uWear"], StreetPeople.patternOf(body).let { if (it >= 0f) it else if (StreetPeople.topOf(body) >= 0) 0f else StreetCulture.shirt(s) }, if (StreetPeople.pale(body)) 0f else k, if (StreetPeople.ownHair(body)) 0f else StreetCulture.hair(s, k), s % 97 / 9f) }
        if (c == ME) dress(p) else { val own = StreetPeople.topOf(body); val low = StreetPeople.lowOf(body); col(p, "uTint", if (own >= 0) own else if (StreetPeople.base(body).let { it == 1 || it == 10 } && body < StreetPeople.COUNT) c2 else c); col(p, "uTint2", if (low >= 0) low else c2) }; val a = min(1.25f, pace * .62f); val own9 = if (c == ME) set.body else null; if (own9 != null) { plain(p); col(p, "uTint", 0xFFFFFF); put(p, x, y, h, z + (if (pose == 1 || pose == 4) .42f else 0f), sin(phase) * min(1f, pace), 0f, 0f, own9.size); draw(beastBuf(own9)) } else if (c != ME && who >= StreetWilds.FIRST) { val k = who - StreetWilds.FIRST; put(p, x, y, h, z, sin(phase) * min(1f, pace), 0f, 0f, size); draw(herd[k] ?: buf(StreetWilds.beasts[k]).also { herd[k] = it }) } else if (c != ME && who >= 20) { put(p, x, y, h, z, sin(phase) * min(1f, pace), 0f, 0f, 1f); (if (who == 20) cats.getOrNull((c and 0xffff) % COATS.size + (if (pose == 1) COATS.size else 0)) else dog)?.let { draw(it) } } else { val go = pose == 0 || pose == 5 || pose == 3 && pace > .15f; val s = if (crouch > 0f) phase else if (go) sin(phase) * a else sin(phase * 3) * .5f; put(p, x, y, h, z - (if (pose == 1) .42f * size else 0f), s, if (crouch > 0f) crouch else if (lawn) 7f else if (go) cos(phase) * a else if (pose == 3 || pose == 6) 9f else s, if (pose >= 0) pose + .25f else pose.toFloat(), size); glUniform1f(p["uSeed"], if (c == ME) 3.7f else ((c * 31 + c2) and 0xffff) % 97 / 9f); val on = laid; if (on) glUniform4f(p["uGrid"], land.ox, land.oy, 1f / SHills.STEP, 2f); val away = hypot(x - eye[0], y - eye[1]); val w9 = body.coerceIn(0, StreetPeople.ALL - 1); val b9 = StreetPeople.base(w9); draw(if (c == ME) mine() else (if (set.quality != 1 && away < 5f) faceOf(w9) else null) ?: styled(w9, away < (if (set.quality == 1) 7f else 14f)) ?: people[b9 + if (away > (if (set.quality == 1) 7f else 14f)) StreetShapes.PEOPLE else 0]); if (on) glUniform4f(p["uGrid"], land.ox, land.oy, 1f / SHills.STEP, 1f) } }

    /** Whether a piece of the town, [r] metres round its middle, can throw its shadow into the lit square at all. */
    private fun cast(cx: Float, cy: Float, r: Float): Boolean { val z = land.at(cx, cy) + 20f; val k = (r + 26f) / 62f; return abs(lm[0] * cx + lm[4] * cy + lm[8] * z + lm[12]) < 1f + k && abs(lm[1] * cx + lm[5] * cy + lm[9] * z + lm[13]) < 1f + k }
    private fun shadows(l: SLight) { val key = ((l.sun[0] * 100).toInt() * 1000 + (l.sun[1] * 100).toInt()) * 1000 + (l.sun[2] * 100).toInt(); val step = if (thrift > 1) 16f else 11f; if (key == shKey && hypot(x - shX, y - shY) < step) return; shX = x; shY = y; shKey = key; val n = if (set.quality == 1) 1024 else 2048
        if (shadowTex == 0) { shadowTex = tex(n, n, GL_NEAREST); val o = frame(shadowTex, n, n); shadowFb = o[0]; shadowRb = o[1] }
        val s = if (l.night > .9f) l.moon else l.sun; val h = max(.25f, s[2]); Matrix.orthoM(m1, 0, -62f, 62f, -62f, 62f, 10f, 330f); val gz = floorAt(x, y); Matrix.setLookAtM(m2, 0, x + s[0] * 170, y + s[1] * 170, gz + h * 170, x, y, gz, 0f, .01f, 1f); Matrix.multiplyMM(lm, 0, m1, 0, m2, 0)
        val p = pd!!; glBindFramebuffer(GL_FRAMEBUFFER, shadowFb); glViewport(0, 0, n, n); glClearColor(1f, 1f, 1f, 1f); glDepthMask(true); glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT); glEnable(GL_DEPTH_TEST); glUseProgram(p.id); glUniformMatrix4fv(p["uM"], 1, false, lm, 0); glUniformMatrix4fv(p["uLight"], 1, false, lm, 0); glUniform1f(p["uTime"], time); ground(p); put(p, 0f, 0f, 0f)
        solid?.let { b -> bind(b); for (c in chunks) if (c.tier != 3 && hypot(c.x - x, c.y - y) < (if (c.tier == 2) 34f else if (c.tier == 1) 70f else 105f) && cast(c.x, c.y, 29f)) glDrawArrays(GL_TRIANGLES, c.first, c.count) }; for (c in life.cars) if (c.parked && c !== life.drive && hypot(c.x - x, c.y - y) < 60f) { put(p, c.x, c.y, c.head); draw(rides[c.type][2]) }; standing(p, 66f, true); if (famous.isNotEmpty()) { lie(p, false); fade(p); marks(p, null); lie(p, true) } }

    // ------------------------------------------------------------ what is heard
    private var toldAt = 0f; private var half = 0; private var bolt = false; private var rang = false; private val before = HashMap<SCar, Float>()
    private fun side(px: Float, py: Float): Float { val a = wrap(Math.toDegrees(atan2(px - eye[0], py - eye[1]).toDouble()).toFloat() - yaw); return sin(a * PI.toFloat() / 180f) }
    private fun listen(dt: Float) { StreetSound.volume = set.sound; if (set.sound <= .01f) return; StreetSound.feed(); val h = StreetSound.heard; val r = room; val out = r == null && hall == null && sea == null; val foot = out && life.drive == null && life.ride == null && crew == null && aloft == null && z < .4f || r != null && sea == null
        // the steps of the player and of those who pass close by
        if (foot && sat == null && !rolls() && hypot(vx, vy) > .35f) { val n = floor(phase / PI.toFloat()).toInt(); if (n != half) { half = n; val w = world; val s = if (r != null) 2 else if (sunk > .3f) 3 else if (w?.soil?.at(x, y).let { it == G.LAWN || it == G.WOOD || it == G.MEADOW || it == G.SCRUB || it == G.STUBBLE }) 1 else 0; StreetSound.hit(s, if (hypot(vx, vy) > 3f) .75f else .5f) } }
        val storm = flash > .5f; if (storm && !bolt) StreetSound.hit(5, if (out) .9f else .4f); bolt = storm; if ((r != null && sea == null) != rang) { rang = !rang; val k = door?.kind ?: ""; if (k != "home" && k != "mosque" && k != "church" && (rang || k != "")) StreetSound.hit(4, .6f) }
        toldAt += dt; if (toldAt < .1f) return; toldAt = 0f; val l = light; val far = if (out) 1f else .16f; h.under = sea != null
        val near = life.cars.asSequence().filter { !it.parked && it.type != StreetShapes.BIKE && it !== life.drive && it !== life.ride?.car }.map { it to hypot(it.x - eye[0], it.y - eye[1]) }.filter { it.second < 75f }.sortedBy { it.second }.take(4).toList()
        for (i in 0..3) { val q = near.getOrNull(i); val e = h.near[i]; if (q == null) e[0] = 0f else { val c = q.first; e[0] = far * .75f / (1f + q.second * q.second / 60f); e[1] = side(c.x, c.y); e[2] = c.v; e[3] = motor(c.type).toFloat() } }
        // doors of a bus that has just stopped; a horn from one that has to stand
        for ((c, d) in near) { val v0 = before[c]; if (v0 != null && v0 > .4f && c.v <= .4f && c.type == StreetShapes.BUS && d < 28f) StreetSound.hit(6, far * .7f / (1f + d / 9f), side(c.x, c.y)); if (v0 != null && v0 > 4f && c.v < 1f && d < 40f && kotlin.random.Random.nextInt(3) == 0) StreetSound.hit(7, far * .8f / (1f + d / 12f), side(c.x, c.y)) }; before.clear(); for ((c, _) in near) before[c] = c.v
        val rail = h.near[4]; rail[0] = 0f; if (room == null) fleet?.crafts?.filter { !it.sunk && !it.hidden }?.minByOrNull { hypot(it.x - eye[0], it.y - eye[1]) }?.let { c -> val d = hypot(c.x - eye[0], c.y - eye[1]); if (d < 160f) { rail[0] = far * .9f / (1f + d * d / 700f); rail[1] = side(c.x, c.y); rail[2] = c.v; rail[3] = if (c.sea) 4f else 3f } }
        val mine = life.drive ?: life.ride?.car; h.own = if (mine == null || motor(mine.type) < 0) -1f else mine.v; if (mine != null) h.ownKind = max(0, motor(mine.type))
        val n = life.men.count { it.who < 20 && hypot(it.x - eye[0], it.y - eye[1]) < 16f }; h.crowd = if (out) min(1f, n / 11f) * .8f else if (r != null && !h.under) min(1f, r.actors.count { it.who < 20 } / 6f) * .7f else if (hall != null) .6f else 0f
        val w = world; h.town = if (w != null && w.buildings.size > 60) far * .8f else far * .15f; h.wind = far * (.22f + min(.7f, hypot(l.wind[0], l.wind[1]) * .05f) + min(.4f, max(0f, eye[2] - 12f) / 90f)); h.rain = if (l.fall == 1 || flash > 0f) far * min(1.4f, l.power.coerceAtLeast(.5f)) else 0f; h.night = if (out && l.night > .6f) (if ((w?.buildings?.size ?: 0) < 90) 1f else .45f) * (1f - h.rain).coerceAtLeast(0f) else 0f
        var shore = 0f; if (w != null && (w.sea || w.water.isNotEmpty())) { for (k in 0 until 8) for (d in 1..3) if (w.wet(x + sin(k * .7854f) * d * 14f, y + cos(k * .7854f) * d * 14f)) { shore += (4 - d) / 14f } }; h.sea = min(1f, shore) * far; h.gulls = if (w?.sea == true && l.night < .5f) far * (.25f + .75f * min(1f, shore)) else 0f; h.birds = if (l.night < .45f && h.rain < .2f) far * .85f else 0f
        h.dog = 0f; h.cat = 0f; for (m in life.men) if (m.who == 20 || m.who == 21) { val d = hypot(m.x - eye[0], m.y - eye[1]); if (d < 14f) { val q = far / (1f + d / 4f); if (m.who == 20) h.cat = max(h.cat, q) else h.dog = max(h.dog, q) } }
        val g = life.gigs.filter { it.kind <= StreetGig.DANCE }.minByOrNull { hypot(it.x - eye[0], it.y - eye[1]) / (if (it.kind == StreetGig.CONCERT) 2.4f else 1f) }; val gd = if (g == null) 9e9f else hypot(g.x - eye[0], g.y - eye[1])
        val reach = if (g?.kind == StreetGig.CONCERT) 15f else 7f; val shop = r != null && !h.under && (door?.kind ?: "") in SHOPS; h.till = shop
        val tune = if (this@StreetPlay.mine) stuff()?.l?.filter { it.on > 0 && StreetUse.sort(it.f) == "tune" }?.minByOrNull { hypot(it.x - x, it.y - y) } else null; if (tune != null) { val td = hypot(tune.x - x, tune.y - y); h.music = tune.on; h.musicLoud = .6f / (1f + td * td / 14f); h.musicSide = if (td < 1f) 0f else side(tune.x, tune.y); h.fans = 0f } else if (shop) { h.music = 4; h.musicLoud = .30f; h.musicSide = 0f; h.fans = 0f } else if (g != null && gd < reach * 9f && !h.under) { h.music = g.kind + 1; h.musicLoud = far * .85f / (1f + gd * gd / (reach * reach)); h.musicSide = if (gd < 3f) 0f else side(g.x, g.y); h.fans = if ((time * .5f).toInt() % 23 < 3 && g.kind != StreetGig.DANCE) h.musicLoud else 0f } else { h.music = 0; h.musicLoud = 0f; h.fans = 0f } }
    private val SHOPS = setOf("cafe", "restaurant", "shop", "market", "hotel", "pharmacy")
    private fun motor(t: Int) = when (t) { StreetShapes.BUS, 6, 7, StreetShapes.TRACTOR -> 1; StreetShapes.SCOOTER, StreetShapes.MOTO -> 2; StreetShapes.BIKE -> -1; else -> 0 }

    /** How warm the phone is, as it says itself: 0 cool, 1 warm, 2 hot, 3 very hot. */
    @Volatile var heat = 0
    private var still9 = 0f
    /** Half as many pictures: when hot, and when nobody has moved or looked about for a while. */
    private val halved get() = heat >= 2 || still9 > 14f
    override fun onDrawFrame(g: GL10?) { val from = System.nanoTime(); val t0 = android.os.Debug.threadCpuTimeNanos(); frame(); work += android.os.Debug.threadCpuTimeNanos() - t0
        still9 = if (stickX != 0f || stickY != 0f || idle < .5f || life.drive != null || life.ride != null || crew != null || hall != null || fade < 1f || goal != null || rolls() && hypot(vx, vy) > .3f || roof != null || stage.isNotEmpty() || set.quality == 2) 0f else still9 + .017f * (if (halved) 2f else 1f)
        if (halved) { val left = 29L - (System.nanoTime() - from) / 1_000_000L; if (left > 1L) runCatching { Thread.sleep(left) } } }
    private fun frame() { val now = System.nanoTime(); val raw = if (last == 0L) .016f else (now - last) / 1e9f; last = now; val dt = raw.coerceIn(.001f, .05f); take()
        // a wheel never turns for ever: after a good minute it gives way to the button that tries again, and what still comes later is taken all the same
        if (loading && !failed) { waited += dt; if (waited > 75f) { waited = 0f; loading = false; if (world == null) failed = true } } else waited = 0f
        val r0 = world; if (r0 == null || ground == null) { if (r0 == null && retryAt != 0L && !busy && System.currentTimeMillis() >= retryAt) { retryAt = 0L; load(x, y) }; glBindFramebuffer(GL_FRAMEBUFFER, 0); glViewport(0, 0, vw, vh); glClearColor(.62f, .76f, .9f, 1f); glClear(GL_COLOR_BUFFER_BIT); return }
        listen(dt); hall?.let { h -> dark(h, dt, raw); return }
        if (closet > 0) { studio(dt); return }
        if (sewn.isNotEmpty()) { for (i in 0..3) glEnableVertexAttribArray(i); snapOne() }
        tick0 = dt; step(dt); if (room == null && crew == null && hall == null) fleet?.let { f -> val c = roof; if (c != null) hold(c); fleetOn(f, dt, c); if (c != null) borne(c) }; pace(raw); size(); stock(); if (roomNew) { roomNew = false; drop(airBuf); airBuf = room?.air?.let { buf(it) }; drop(roomBuf); roomBuf = room?.let { b -> buf(b.mesh).also { b.mesh.a = IntArray(0) } } }
        val h = hour(); val md = mood(); val turn = if (set.sky == -3) turning() else null; val w = turn ?: if (set.sky >= 0) SWeather.of(set.sky) else if (md >= 0) EVENING else air; dressFor(w); val sky = w.sky; if (md != wasMood || (h * 20).toInt() != wasHour || set.sky != wasSky || w !== wasAir || lightKey.isEmpty()) { wasMood = md; wasHour = (h * 20).toInt(); wasSky = set.sky; wasAir = w; lightKey = "$md $wasHour $wasSky ${System.identityHashCode(w)}"; val day = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR); val ms = System.currentTimeMillis(); val clock = ((ms / 3_600_000.0 + lon0 / 15) % 24).toFloat(); light = SLight.of(h, day, lat0.toFloat(), sky, w.power, w, SMoon.at(ms + ((h - clock) * 3_600_000).toLong(), lat0, lon0), md) }
        wetNow = (sky == 2 || sky == 3 || sky == 5) && room == null; val r = room; val l = if (sea != null) StreetDeep.light(light) else light; val shade = l.sunC[0] + l.sunC[2] > .02f && r == null; drift[0] += l.wind[0] * dt * .0024f; drift[1] += l.wind[1] * dt * .0024f; drift[2] = l.passing; drift[3] = l.passFrom; hills.let { q -> if (q !== hillsShown) { hillsShown = q; if (hillTex != 0) { one[0] = hillTex; glDeleteTextures(1, one, 0) }; hillTex = made(q, 64, 1, false); domeKey = "" } }
        // lightning: twice in quick turn, now and then
        flash = if (sky != 5) 0f else { val q = time % 11.3f; val o = floor(time / 11.3f); if (sin(o * 7.7f) < -.3f) 0f else if (q < .10f) 1f else if (q in .16f.. .42f) (.42f - q) * 3f else 0f }; for (i in 0..3) cov[i] = l.cov[i]; if (flash > 0f) cov[3] = 1f + flash
        for (i in 0..3) glEnableVertexAttribArray(i); glDisable(GL_BLEND); if (shade) shadows(l); mirror(l); val lush = r == null && set.quality != 1 && thrift < 2; if (lush) plan(); camera(r); if (r == null) { fliers.step(dt, eye[0], eye[1]); look(); if (price != null) price = null } else { if (sight != null) sight = null; shelf(r) }
        glBindFramebuffer(GL_FRAMEBUFFER, picFb); glViewport(0, 0, picW, picH); glDepthMask(true); val lit = 1f + flash * 1.1f
        glClearColor(l.low[0], l.low[1], l.low[2], 0f); glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT); on(2, soft); on(3, fine); on(4, dome); on(5, hillTex)
        val p = paint(if (r == null) pw!! else whole(), l, r != null && sea == null, shade, lit); if (sea != null) lie(p, false)
        if (r != null) inRoom(p, r, l) else inStreet(p, l, lush)
        // the player, unless seen through their own eyes or sitting in a car
        val rd = life.ride; if (r == null && (life.drive != null || rd != null)) { rise = life.ride?.car?.let { riseOf(it) } ?: lifted(x, y); sitters(p); rise = 0f } else if (!set.first && cam > .75f) { val v = hypot(vx, vy); rise = if (crew != null) 0f else lifted(x, y); if (set.body != null && (sea != null || sunk > .4f)) person(p, set.who, ME, 0, x, y, head, if (sea != null) z - .3f else -.12f, phase * 2f, 1f, 0, 1f) else if (sea != null) { dress(p); put(p, x, y, head, z - 1f + .05f * sin(time * 1.4f), sin(phase * 2.4f) * .8f, (phase * .9f) % 6.2831855f, -6f); draw(mine()); plain(p) } else if (sunk > .4f) { dress(p); put(p, x, y, head, -1.35f + .42f * flow + .05f * sin(time * 1.7f), sin(phase * 2.4f), (phase * 1.15f) % 6.2831855f, -5f - flow); draw(mine()); plain(p) } else if (rolls() && set.body == null) rider(p) else person(p, set.who, ME, 0, x, y, head, z, phase, if (vault) 1f else if (sat != null) 0f else v, if (tackle != null || carries()) 5 else if (vault) 3 else if (z > .05f && sat == null) 0 else pose, 1f); rise = 0f }
        if (r == null) above(p, l)
        if (r == null && l.fall > 0) { glDisable(GL_DEPTH_TEST); glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ZERO, GL_ONE); screen(pf!!, l, floatArrayOf(l.fall - 1f, (l.wind[0] * cs(yaw) - l.wind[1] * sn(yaw)) * .05f, 0f), l.power); glDisable(GL_BLEND) }
        finish(l, r != null); shot?.let { f -> shot = null; runCatching { f(vw, vh) } } }
    /** Asked by the telephone's camera: told on the picture's own thread once the next one is on the screen, with its size. */
    @Volatile var shot: ((Int, Int) -> Unit)? = null
    /** Turns the eyes to a point of the sky. */
    fun gaze(turn: Float, up: Float) { yaw = turn; pitch = up.coerceIn(-30f, 60f) }
    /** Stands one somewhere else in the same town. */
    fun place(px: Float, py: Float) { if (indoors || life.drive != null || life.ride != null || crew != null) return; through { x = px; y = py; z = 0f; vz = 0f; stand(); goal = null } }
    /** A vehicle of the player's own is brought before them, on the nearest road if there is one. Only from the game's own thread. */
    fun bring(type: Int, tint: Int): Boolean { if (indoors || life.drive != null || life.ride != null) return false; val w = world ?: return false; var bx = x + sn(yaw) * 6f; var by = y + cs(yaw) * 6f; var bh = yaw + 90f; var bd = 45f
        for (r in w.roads) if (r.cars) for (i in 0 until r.p.size / 2 - 1) { val ax = r.p[i * 2]; val ay = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - ax; val dy = r.p[i * 2 + 3] - ay; val l = hypot(dx, dy); if (l < 4f) continue; val t = (((x - ax) * dx + (y - ay) * dy) / (l * l)).coerceIn(.1f, .9f); val qx = ax + dx * t; val qy = ay + dy * t; val dd = hypot(qx - x, qy - y); if (dd < bd && life.cars.none { hypot(it.x - qx, it.y - qy) < 4.5f }) { bd = dd; val o = r.w * .22f; bx = qx + dy / l * o; by = qy - dx / l * o; bh = Math.toDegrees(kotlin.math.atan2(dx, dy).toDouble()).toFloat() } }
        if (!w.free(bx, by) || w.wet(bx, by)) return false; life.cars.removeAll { it.tag == "own" && it !== life.drive }; life.cars += SCar(type, tint, bx, by, bh).also { it.parked = true; it.mine = true; it.tag = "own" }; if (bd < 45f) { x = bx - sn(bh) * 0f + cs(bh) * -2.4f; y = by + sn(bh) * 2.4f }; return true }

    /** Sets the street's shader for this frame: the light, the pictures, the land. */
    private fun whole() = ps ?: prog(StreetShader.VS, StreetShader.FS).also { ps = it }
    private fun paint(p: Prog, l: SLight, inside: Boolean, shade: Boolean, lit: Float): Prog {
        glUseProgram(p.id); deckNow = Float.NaN; glUniformMatrix4fv(p["uM"], 1, false, full, 0); glUniform1i(p["uPhA"], 8); glUniform1i(p["uScan"], 10); glUniform1i(p["uShop"], 11); glUniform1i(p["uPhN"], 9); glUniform1f(p["uPhoto"], photo); glUniformMatrix4fv(p["uLight"], 1, false, lm, 0); glUniform3fv(p["uEye"], 1, eye, 0); glUniform3fv(p["uSun"], 1, l.sun, 0); glUniform3fv(p["uSunC"], 1, if (inside) l.indoor else l.sunC, 0); glUniform3f(p["uAmb"], l.amb[0] * lit, l.amb[1] * lit, l.amb[2] * lit); glUniform1i(p["uNoi"], 2); glUniform1i(p["uDet"], 3); glUniform1i(p["uDome"], 4); glUniform4fv(p["uDrift"], 1, drift, 0); glUniform1f(p["uFine"], if (set.quality == 1 || thrift > 0) 0f else 1f); glUniform3fv(p["uLow"], 1, l.low, 0); glUniform3fv(p["uHigh"], 1, l.high, 0)
        glUniform1f(p["uNight"], if (inside) 0f else l.night); glUniform1f(p["uFog"], sees(l)); glUniform1f(p["uTime"], time); glUniform1f(p["uWet"], if (inside) l.night else l.wet); glUniform1f(p["uSnow"], if (inside) 0f else l.snow); glUniform1f(p["uIn"], if (inside) 1f else 0f); glUniform1f(p["uShade"], if (shade) 1f else 0f); glUniform1f(p["uPanes"], 0f); glUniform1i(p["uTex"], 0); glUniform1i(p["uMap"], 1); glows(p)
        glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, shadowTex); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, signs); col(p, "uTint", 0xFFFFFF); col(p, "uTint2", 0x33404F); ground(p); if (inside) lie(p, false); put(p, 0f, 0f, 0f); glUniform4f(p["uMet"], 0f, 0f, 0f, 0f); return p }

    /** The game's own weather: every few minutes another one, now and then a summer's day out of nowhere. */
    private var turnAt = -1L; private var turned = SWeather.of(0); private var turnSeason = 0
    private fun turning(): SWeather { val k = System.currentTimeMillis() / 240_000L; if (k != turnAt) { turnAt = k; val h = StreetShapes.mix((k % 100_000).toInt(), 41) % 12; turnSeason = if (h < 5) 0 else if (h < 8) 1 else 2; turned = SWeather.of(when (h) { 0, 1, 2 -> 0; 3 -> 1; 4 -> 5; 5 -> 1; 6 -> 2; 7 -> 4; 8, 9, 10 -> 3; else -> 0 }) }; return turned }
    /** What people have on follows the season: as set, by the snow, by the air's warmth, else by the month. */
    private var dressAt = 0L
    private fun dressFor(w: SWeather) { val now = System.currentTimeMillis(); if (now - dressAt < 700) return; dressAt = now
        val m = (java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + (if (lat0 < 0) 6 else 0)) % 12
        StreetCulture.season = if (set.season >= 0) set.season else if (w.sky == 3 || w.lying > .3f) 2 else if (set.sky == -3) turnSeason else if (!warmth.isNaN()) (if (warmth >= 20f) 0 else if (warmth >= 11f) 1 else 2) else if (m in 5..8) 0 else if (m == 11 || m < 2) 2 else 1 }
    /** The air's warmth there now, in degrees. */ @Volatile var warmth = Float.NaN
    /** How far one sees now: as set, or as the weather lets one. */
    private fun sees(l: SLight) = min(set.far.coerceIn(150f, 3000f) * 1.2f * (if (thrift > 2) .55f else if (thrift > 1) .75f else 1f), l.fog)
    /** What is drawn once the town stands: the ground's depth, the sky behind it all, the aeroplanes, and the glass one sees through. */
    private fun above(p: Prog, l: SLight) { glUseProgram(p.id); lie(p, false); fade(p)
        glDepthMask(false); glDepthFunc(GL_LEQUAL); screen(pk!!, l, l.moon, l.cloud); glDepthFunc(GL_LESS); glUseProgram(p.id)
        if (pitch > LOOK_UP && fliers.all.isNotEmpty() && l.cov[2] < .9f) { glUniform1f(p["uFog"], 5000f); glUniform1f(p["uShade"], 0f); glUniform3f(p["uTint"], 1f, 1f, 1f); glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ZERO, GL_ONE)
            for (q in fliers.all) if (q.h > 7600f && !q.small) { val a = q.track + q.turn; val b = 22f * q.grown; put(p, q.at[0] - sn(a) * b, q.at[1] - cs(a) * b, a, q.at[2], min(700f, 24000f * q.at[3]), size = 13f * q.grown); glUniform3f(p["uTint"], .75f * (1f - .6f * l.cov[2]), 1f, 1f); draw(trail) }; glDisable(GL_BLEND); glDepthMask(true)
            if (pitch > LOOK_UP) for (q in fliers.all) { if (!inView(q.at[0], q.at[1], q.at[2], 25f * q.grown)) continue; col(p, "uTint", 0xFFFFFF); put(p, q.at[0], q.at[1], q.track + q.turn, q.at[2], size = q.grown); if (!q.small) col(p, "uTint", TAILS[Math.floorMod(q.call.take(3).hashCode(), TAILS.size)]); draw(if (q.small) light1 else liner); if (l.night > .25f) { val k = if (q.small) 1 else 0; draw(lamps[k]); if ((time * .9f + q.id.hashCode() % 7 * .3f) % 1f < .09f) draw(lamps[2 + k]) } }
            glUniform1f(p["uFog"], sees(l)); glUniform1f(p["uShade"], if (l.sunC[0] + l.sunC[2] > .02f) 1f else 0f); glDepthMask(false) }
        lie(p, true); glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ZERO, GL_ONE); for (c in life.cars) { val d = hypot(c.x - x, c.y - y); if (d > NEAR) continue; rise = riseOf(c); if (!seen(c.x, c.y, 1f + rise, c.hl + .5f)) continue; pose(p, c); draw(rides[c.type][1]) }; rise = 0f; lean(p); glUniform4f(p["uBand"], 0f, 0f, 0f, 0f); lines(p, l, true); smoke(p); glDisable(GL_BLEND); glDepthMask(true) }
    var price by mutableStateOf<SPrice?>(null); private var shelfAt = 0f
    /** The thing on a shelf one looks at: its name and price stand over it. */
    private fun shelf(r: SRoom) { val l = r.mesh.wares; if (l.isNullOrEmpty() || sea != null) { if (price != null) price = null; return }; if (time - shelfAt < .05f && time >= shelfAt) return; shelfAt = time; val ce = cs(pitch); val away = if (set.first) 0f else hypot(eye[0] - x, eye[1] - y); val w = StreetPrices.seen(l, eye, x, y, sn(yaw) * ce, cs(yaw) * ce, sn(pitch), 2.4f + away); val t = w?.let { StreetPrices.of(it) }; if (w == null || t == null) { if (price != null) price = null; return }
        val q = FloatArray(4); Matrix.multiplyMV(q, 0, full, 0, floatArrayOf(w.x, w.y, w.z + w.hh, 1f), 0); if (q[3] <= 0f) { price = null; return }; val u = q[0] / q[3] * .5f + .5f; val v = .5f - q[1] / q[3] * .5f; val had = price; if (had == null || had.name != t.first || had.price != t.second || abs(had.u - u) + abs(had.v - v) > .002f) price = SPrice(u, v, t.first, t.second) }
    /** The aeroplane one looks at (through one's own eyes) or has touched. */
    private fun look() { val ce = cs(pitch); val p = if (pitch <= LOOK_UP) null else fliers.picked ?: if (set.first && fliers.all.isNotEmpty()) fliers.near(eye, sn(yaw) * ce, cs(yaw) * ce, sn(pitch), 5f) else null; if (p == null) { if (sight != null) sight = null; return }; val q = FloatArray(4); Matrix.multiplyMV(q, 0, full, 0, floatArrayOf(p.at[0], p.at[1], p.at[2], 1f), 0); if (q[3] <= 0f) { if (sight != null) sight = null; return }; sight = SSight(q[0] / q[3] * .5f + .5f, .5f - q[1] / q[3] * .5f, p.call, p.h.toInt(), (p.speed * 3.6f).toInt()) }

    private fun screen(p: Prog, l: SLight, moon: FloatArray, cloud: Float) { glUseProgram(p.id); on(2, soft); on(5, hillTex); glUniform1i(p["uNoi"], 2); glUniform1i(p["uHill"], 5); glUniform4fv(p["uCov"], 1, cov, 0); glUniform4fv(p["uDrift"], 1, drift, 0); glUniform3fv(p["uSol"], 1, l.sol, 0); glUniform1f(p["uFine"], if (set.quality == 1 || thrift > 0) 0f else 1f); glUniform1f(p["uBare"], if (p === po) 0f else 1f)
        glDepthMask(false); glUniformMatrix4fv(p["uInv"], 1, false, inv, 0); glUniform3fv(p["uSun"], 1, l.sun, 0); glUniform3fv(p["uSunC"], 1, l.sunC, 0); glUniform3fv(p["uLow"], 1, l.low, 0); glUniform3fv(p["uHigh"], 1, l.high, 0); glUniform3fv(p["uMoon"], 1, moon, 0); glUniform1f(p["uNight"], l.night); glUniform1f(p["uTime"], time); glUniform1f(p["uCloud"], cloud); triangle(); for (i in 0..3) glEnableVertexAttribArray(i) }
    private fun triangle() { for (i in 1..3) glDisableVertexAttribArray(i); glEnableVertexAttribArray(0); glBindBuffer(GL_ARRAY_BUFFER, tri); glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, 0); glDrawArrays(GL_TRIANGLES, 0, 3) }

    private fun inStreet(p: Prog, l: SLight, lush: Boolean) { val low = set.quality == 1; val reach = min((if (low) 130f else if (set.quality == 2) 230f else 130f + 100f * scale) * (set.far / 700f).coerceIn(.5f, 2.2f) * (if (thrift > 2) .5f else if (thrift > 1) .7f else 1f), l.fog * 1.1f)
        glEnable(GL_DEPTH_TEST); if (orderOf !== chunks || hypot(x - orderX, y - orderY) > 9f) { orderOf = chunks; orderX = x; orderY = y; val l = chunks.map { it to hypot(it.x - x, it.y - y) }.sortedBy { it.second }.map { it.first }; order = Array(5) { t -> l.filter { it.tier == t }.toTypedArray() }; squares = (world?.squares ?: emptyList()).sortedByDescending { hypot(it.x - x, it.y - y) }.toTypedArray() }
        val f = farI(); val thin = if (thrift > 2) .5f else if (low || thrift > 1) .7f else if (thrift > 0) .85f else 1f; val near = SView.trees[f] * thin
        val shade = l.sunC[0] + l.sunC[2] > .02f; val lit = 1f + flash * 1.1f; val t = paint(pt!!, l, false, shade, lit); val n = paint(pn!!, l, false, shade, lit)
        // first all that has no holes, the nearest first, so the chip passes over what is hidden; then the leaves, railings and tufts
        fun pieces(q: Prog, holes: Boolean) { val b = solid ?: return; bind(b); for (t in 0..4) { var end = 9e9f; when (t) { 1 -> { end = SView.props[f] * thin; fade(q, end * .8f, end) }; 2 -> { end = SView.FINE * thin; fade(q, end * .75f, end) }; 3 -> fade(q, near + 8f, near - 5f); 4 -> { end = if (thrift > 1) 180f else 260f; fade(q) }; else -> fade(q) }
            for (c in order[t]) { val some = if (holes) c.count - c.base else c.base; if (some == 0) continue; val d = hypot(c.x - x, c.y - y); if (d > end + 28f) break; if (t == 3 && d < near - 34f) continue; if (seen(c.x, c.y, 12f, 40f)) glDrawArrays(GL_TRIANGLES, if (holes) c.first + c.base else c.first, some) } }; fade(q) }
        pieces(n, false); draw(far); glUseProgram(t.id); pieces(t, true); standing(t, near, false); glUseProgram(n.id); put(n, 0f, 0f, 0f)
        // the land: each square's lowest layer lays down the depth, the paint on it comes after; those before one first, for only what is seen is reckoned
        glEnable(GL_POLYGON_OFFSET_FILL); ground?.let { b -> bind(b); glDepthMask(true); glPolygonOffset(2f, 4f); for (k in squares.indices.reversed()) { val q = squares[k]; if (inView(q.x, q.y, land.at(q.x, q.y), 78f)) glDrawArrays(GL_TRIANGLES, q.first, q.base) }
            glDepthMask(false); glPolygonOffset(1f, 2f); for (q in squares) if (q.count > q.base && inView(q.x, q.y, land.at(q.x, q.y), 78f)) glDrawArrays(GL_TRIANGLES, q.first + q.base, q.count - q.base)
            if (squares.isEmpty()) draw(b) }
        glDepthMask(true); glPolygonOffset(2f, 4f); lie(n, false); draw(horizon); if (famous.isNotEmpty()) { glUseProgram(t.id); lie(t, false); glDisable(GL_POLYGON_OFFSET_FILL); glUniform1f(t["uFog"], max(sees(l), min(4200f, l.fog * 3f))); marks(t, l); glUniform2f(t["uFoot"], 0f, 0f); put(t, 0f, 0f, 0f); glUniform1f(t["uFog"], sees(l)); glEnable(GL_POLYGON_OFFSET_FILL); glUseProgram(n.id) }; lie(n, true)
        glDepthMask(false); glPolygonOffset(1f, 2f); glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ZERO, GL_ONE); draw(pools); glUseProgram(p.id); if (l.night > .15f) for (c in life.cars) { if (c.parked && c !== life.drive || c.man < 0 && c !== life.drive || hypot(c.x - x, c.y - y) > 95f || !seen(c.x, c.y, 1f, c.hl + 11f)) continue; rise = riseOf(c); put(p, c.x + sn(c.head) * c.hl, c.y + cs(c.head) * c.hl, c.head, .02f); draw(beam) }; rise = 0f; put(p, 0f, 0f, 0f); skids(p)
        fun blot(x: Float, y: Float, h: Float, w: Float, d: Float) { glUniform4f(p["uAt"], x, y, sn(h) , cs(h)); glUniform4f(p["uMove"], 0f, 0f, 0f, max(w, d)); glUniform1f(p["uZ"], .012f + rise); draw(blob) }
        for (c in life.cars) { if (hypot(c.x - x, c.y - y) > 70f) continue; rise = riseOf(c); if (!seen(c.x, c.y, .5f + rise, c.hl)) continue; val n = if (c.hl > 3f) 3 else 2; if (c.type < 8) for (i in 0 until n) { val o = (i - (n - 1) / 2f) * (c.hl * 2 / n); blot(c.x + sn(c.head) * o, c.y + cs(c.head) * o, c.head, c.hw * 1.25f, c.hw * 1.25f) } else blot(c.x, c.y, c.head, .5f, .5f) }; rise = 0f
        for (m in life.men) if (hypot(m.x - x, m.y - y) < 45f && !m.seated && seen(m.x, m.y, .1f, 1f)) blot(m.x, m.y, 0f, if (m.wild) m.size * .16f else .42f, if (m.wild) m.size * .24f else .42f); if (life.drive == null && life.ride == null && crew == null && aloft == null) blot(x, y, 0f, .45f - min(.2f, z * .2f), .45f)
        glDisable(GL_BLEND); glDisable(GL_POLYGON_OFFSET_FILL); glDepthMask(true); crops(p, thin); if (lush) grass(l); glUseProgram(p.id); put(p, 0f, 0f, 0f); lights(p); lines(p, l, false)
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, platesNow()); for (c in life.cars) { val d = hypot(c.x - x, c.y - y); if (d > reach) continue; rise = riseOf(c); if (!seen(c.x, c.y, 1f + rise, c.hl + .5f)) continue; pose(p, c); val fine = d < NEAR * (if (low || thrift > 1) .5f else if (thrift > 0) .7f else 1f); draw(rides[c.type][if (fine) 0 else 2]); if (StreetCulture.double(c)) draw(upper[if (fine) 0 else 1]) }; rise = 0f
        lean(p); glUniform4f(p["uBand"], 0f, 0f, 0f, 0f); glBindTexture(GL_TEXTURE_2D, signs); for (c in life.cars) if (!c.parked && c !== life.drive && hypot(c.x - x, c.y - y) < 42f && seen(c.x, c.y, 1f + riseOf(c), c.hl)) { rise = riseOf(c); if (c.man >= 0) driver(p, c, c.man, 0x46566A, 0x2A2E38); for (q in c.riders) { life.seats.spot(c, q.x, q.y, at); person(p, q.who, q.tint, q.tint2, at[0], at[1], c.head + q.head, StreetVehicles.floor(c.type) - (if (life.seats.walks(c.type)) 0f else .15f), q.phase, q.pace, q.pose, q.size) } }
        rise = 0f; for (m in life.men) { val d = hypot(m.x - x, m.y - y); if (d > (if (low || thrift > 1) 60f else if (thrift > 0) 82f else 105f) || !seen(m.x, m.y, 1f, 1.2f) || d > 30f && behind(m)) continue; val wet = wetNow && !m.seated && m.who < 20 && (m.job == 0 || m.job == StreetJobs.TOTE || m.job == StreetJobs.PACK) && m.tint * 7 % 5 != 0; val job = if (m.seated) 0 else if (wet) StreetJobs.UMBRELLA else m.job
            val pose = if (m.hail > 0f && !m.seated && job != StreetJobs.PRAM && job != StreetJobs.HANDCART && job != StreetJobs.PORTER) 3 else if (m.seated) 1 else if (job == StreetJobs.RIDER) 4 else if (job > 0 && job != StreetJobs.PLAYER) StreetJobs.pose(job, m.phase) else m.pose; lawn = m.seated && m.job == StreetJobs.LAWN; working = job > 0 && StreetJobs.cloth(job, 0) != null; val worn = if (m.who < 20 && !working) StreetCulture.body(m.who, m.tint * 31 + m.tint2) else -1; person(p, m.who, m.tint, m.tint2, m.x, m.y, m.head, (if (job == StreetJobs.RIDER) m.z + .06f else m.z) + (if (pads.isEmpty()) 0f else pad(m.x, m.y)), if (job == StreetJobs.RIDER) m.phase * .21f else m.phase, m.pace, pose, m.size); working = false; lawn = false; if (job == StreetJobs.RIDER && d < 70f) { col(p, "uTint", intArrayOf(0x2F6E8A, 0xB8322A, 0x24262A, 0x4E7A4A, 0xE0A83A)[(m.tint xor m.tint2 and 0xffff) % 5]); glUniform4f(p["uWear"], 0f, 0f, 0f, 0f); put(p, m.x, m.y, m.head, m.z, m.phase * .64f); draw(rides[StreetShapes.BIKE][if (d < 25f) 0 else 2]); continue }
            // who has a bag of their own on carries no second one; to stand and listen takes nothing
            if (job > 0 && d < (if (job == StreetJobs.DRUMS) 105f else 60f) && job !in StreetJobs.CHEER..StreetJobs.PLAYER && !((job == StreetJobs.BAGS || job == StreetJobs.TOTE || job == StreetJobs.CASE || job == StreetJobs.PACK || job == StreetJobs.CAMERA) && worn >= StreetPeople.COUNT && StreetPeople.own(3, worn) > 0)) { val k = job * StreetJobs.SHADES + (if (m.shade >= 0) m.shade else if (job == StreetJobs.COURIER || job == StreetJobs.SWEEPER || job == StreetJobs.WAITER || job == StreetJobs.HUNTER || job == StreetJobs.WOODCUTTER) StreetJobs.shade(job, m.tint) else (m.tint xor (m.tint shr 7)) and 0x7fffffff) % StreetJobs.SHADES; draw(gear[k] ?: buf(StreetPeople.settle(StreetJobs.mesh(job, k % StreetJobs.SHADES))).also { gear[k] = it }) } }
        world?.games?.forEach { g -> if (hypot(g.x - x, g.y - y) < 60f) { g.at(life.traffic.time.toFloat(), ballAt); if (seen(ballAt[0], ballAt[1], ballAt[2], .3f)) { put(p, ballAt[0], ballAt[1], (ballAt[0] + ballAt[1]) * 140f % 360f, ballAt[2]); draw(balls.getOrPut(g.c) { buf(StreetParks.ball(g.c)) }) } } }
        for (b in life.birds) if (seen(b.x, b.y, b.z, .8f)) { put(p, b.x, b.y, b.head, b.z, if (b.ground) -1.2f else sin(b.flap), 0f, 0f, if (b.kind == 0) 1f else .62f); draw(birds[b.kind]) }; hidden(p, l); onHigh(p); angling(p, tick0); inHand(p, l, tick0) }

    /** Whether houses stand between the eye and this one: looked up a few times a second, each in their own turn, and no body is drawn for it. */
    private fun behind(m: SWalker): Boolean { if (z > 5f || aloft != null || crew != null || m.z > 4f) return false; if (time > m.askedAt || time < m.askedAt - 1f) { m.askedAt = time + .3f + (m.tint and 7) * .03f; m.unseen = life.hidden(m.x, m.y) }; return m.unseen }
    /** Someone at the wheel, or astride. */
    private fun driver(p: Prog, c: SCar, who: Int, t: Int, t2: Int) { val q = StreetVehicles.seat(c.type); val two = c.type == StreetShapes.SCOOTER || c.type == StreetShapes.BIKE || c.type == StreetShapes.MOTO; life.seats.spot(c, q[0], q[1], at); person(p, who, t, t2, at[0], at[1], c.head, if (two) q[2] - .86f else q[2] - .45f, c.spin * .8f, if (c.type == StreetShapes.BIKE) min(1f, c.v) else 0f, if (two) 4 else 1, .97f) }
    /** The player in a vehicle, seen from outside it. */
    private fun sitters(p: Prog) { if (set.first) return; val c = life.drive; val r = life.ride; if (c != null) driver(p, c, set.who, ME, 0) else if (r != null) person(p, set.who, ME, 0, x, y, head, StreetVehicles.floor(r.car.type) - (if (life.seats.walks(r.car.type)) 0f else .15f), phase, vy, if (r.seat >= 0) 1 else 0, 1f) }
    /** A vehicle's place, its wheels, lamps, plate and lean. */
    private fun pose(p: Prog, c: SCar) { val lv = StreetCulture.livery(c); col(p, "uTint", lv?.c ?: c.tint); if (lv != null && lv.how != 0) { val k = lv.c2; glUniform4f(p["uBand"], (k shr 16 and 255) / 255f, (k shr 8 and 255) / 255f, (k and 255) / 255f, lv.how.toFloat()); glUniform1f(p["uBandZ"], land.at(c.x, c.y) + rise); glUniform2f(p["uAlong"], sn(c.head), cs(c.head))
            glUniform4f(p["uSlope"], c.x, c.y, (land.at(c.x + 2, c.y) - land.at(c.x - 2, c.y)) / 4f, (land.at(c.x, c.y + 2) - land.at(c.x, c.y - 2)) / 4f) } else glUniform4f(p["uBand"], 0f, 0f, 0f, 0f)
         val on = !c.parked && c.man >= 0 || c === life.drive; val b = if (c.blink != 0 && time % .8f < .4f) (if (c.blink > 0) .8f else .4f) else 0f; glUniform3f(p["uTint2"], if (on && light.night > .15f) 1f else 0f, if (on && c.brake) 1f else 0f, b)
        val n = Math.floorMod(c.plate.hashCode(), if (c.type == StreetShapes.TAXI) 2 else 12); val k = Math.floorMod(c.board, 8); glUniform4f(p["uBoard"], n % 2 * .25f, n / 2 * .125f, if (k < 7) .5f else 0f, if (k < 7) (k + 1) * .125f else .75f)
        val walks = life.seats.walks(c.type); val sway = if (c === life.drive) shake * sin(time * 60) * .1f else 0f; put(p, c.x, c.y, c.head, abs(sway), (c.spin / StreetVehicles.WHEEL[c.type]) % 6.2831855f, c.steer, if (walks) c.door else min(270f, abs(c.v) * 4.7f)); lean(p, c.roll, -c.pitch) }
    /** The trees near by, each where it stands. */
    private var plantsOf: FloatArray? = null; private var plantsX = 0f; private var plantsY = 0f; private var plantsNear = FloatArray(0)
    /** Of all the town's trees only those round about, looked out again every few metres. */
    private fun plantsBy(a: FloatArray): FloatArray { if (plantsOf === a && hypot(x - plantsX, y - plantsY) < 12f) return plantsNear; plantsOf = a; plantsX = x; plantsY = y; val s = StreetTrees.STRIDE; val r = 195f; var n = 0; for (i in 0 until a.size / s) if (abs(a[i * s] - x) < r && abs(a[i * s + 1] - y) < r) n++; val o = FloatArray(n * s); n = 0; for (i in 0 until a.size / s) if (abs(a[i * s] - x) < r && abs(a[i * s + 1] - y) < r) { System.arraycopy(a, i * s, o, n, s); n += s }; plantsNear = o; return o }
    private fun standing(p: Prog, end: Float, shade: Boolean) { val a = plantsBy(world?.plants ?: return); val whole = if (thrift > 0) 20f else 34f; val fine = !shade && set.quality != 1 && thrift < 2; if (!shade) fade(p, end - 4f, end + 9f); var i = 0; while (i < a.size) { val tx = a[i]; val ty = a[i + 1]; val d = hypot(tx - x, ty - y); if (d < end + 9f && (if (shade) cast(tx, ty, 6f) else seen(tx, ty, 4f, 6f))) { put(p, tx, ty, a[i + 2], 0f, size = a[i + 3]); val v = a[i + 4].toInt(); draw(trees[v * 2 + if (fine && d < whole) 0 else 1]) }; i += StreetTrees.STRIDE }; fade(p) }

    // ---- grass, corn and weeds, square by square round the player
    private var carpet = IntArray(0); private var carpetN = IntArray(0); private var carpetB = arrayOfNulls<Buf>(0); private var carpetKey = LongArray(0); private val weave = SMesh(1 shl 14)
    private fun crops(p: Prog, thin: Float) { val w = world ?: return; if (w.soil == null || set.quality == 1 && thrift > 1) return; val s = StreetCarpet.SIDE; val c = StreetCarpet.CELL; val ix = floor(x / c).toInt(); val iy = floor(y / c).toInt(); val end = SView.GRASS * thin; var made = 0; put(p, 0f, 0f, 0f); fade(p, end * .7f, end)
        for (ring in 0..(s / 2 - 1)) for (dx in -ring..ring) for (dy in -ring..ring) { if (max(abs(dx), abs(dy)) != ring) continue; val cx = ix + dx; val cy = iy + dy; val mx = (cx + .5f) * c; val my = (cy + .5f) * c; val d = hypot(mx - x, my - y); if (d > end + 6f) continue; val k = Math.floorMod(cx, s) * s + Math.floorMod(cy, s); val key = (cx.toLong() shl 32) xor (cy.toLong() and 0xffffffffL)
            if (carpetKey[k] != key) { if (made > 2 && ring > 1) continue; made++; StreetCarpet.make(w, cx, cy, weave); if (carpet[k] == 0) { glGenBuffers(1, one, 0); carpet[k] = one[0] }; copy.clear(); val n = min(weave.n, copy.capacity() / 4 / (SMesh.STRIDE * 3) * SMesh.STRIDE * 3); copy.asIntBuffer().put(weave.a, 0, n); copy.limit(n * 4); glBindBuffer(GL_ARRAY_BUFFER, carpet[k]); if (n > 0) glBufferData(GL_ARRAY_BUFFER, n * 4, copy, GL_DYNAMIC_DRAW); carpetN[k] = n / SMesh.STRIDE; carpetKey[k] = key }
            val n = carpetN[k]; if (n == 0 || !seen(mx, my, .5f, 7f)) continue; var b = carpetB[k]; if (b == null || b.id != carpet[k]) { b = Buf(carpet[k], n); carpetB[k] = b }; bind(b); glDrawArrays(GL_TRIANGLES, 0, if (d > 34f || thrift > 0) n / 24 * 12 else n) }
        fade(p) }

    // ---- tyre marks and dust
    private val marks = ArrayList<FloatArray>(); private var marksBuf = 0; private var marksN = 0; private val puffs = ArrayList<FloatArray>(); private var puffAt = 0f; private val lastMark = FloatArray(4) { Float.NaN }
    /** What the player's own wheels leave behind. */
    private fun trails(c: SCar, dt: Float) { val rear = StreetVehicles.REAR[c.type]; puffAt -= dt; for (q in puffs) { q[3] += dt; q[2] += dt * .5f }; puffs.removeAll { it[3] > it[4] }
        if (c.dust > .1f && puffAt <= 0f) { puffAt = .09f; life.seats.spot(c, (kotlin.random.Random.nextFloat() - .5f) * c.hw * 1.8f, rear - .3f, at); puffs += floatArrayOf(at[0], at[1], .25f, 0f, 1.1f, if (c.rough) 1f else 0f, kotlin.random.Random.nextFloat(), c.dust) }
        if (c.skid > .2f) { val p = FloatArray(4); life.seats.spot(c, -c.hw * .82f, rear, at); p[0] = at[0]; p[1] = at[1]; life.seats.spot(c, c.hw * .82f, rear, at); p[2] = at[0]; p[3] = at[1]; if (!lastMark[0].isNaN()) { val d = hypot(p[0] - lastMark[0], p[1] - lastMark[1]); if (d > .35f) { if (d < 4f) for (e in 0..1) marks += floatArrayOf(lastMark[e * 2], lastMark[e * 2 + 1], p[e * 2], p[e * 2 + 1], c.skid); while (marks.size > 360) marks.removeAt(0); marksN = -1; p.copyInto(lastMark) } } else p.copyInto(lastMark) } else lastMark[0] = Float.NaN }
    private fun skids(p: Prog) { if (marks.isEmpty()) return; if (marksBuf == 0) { glGenBuffers(1, one, 0); marksBuf = one[0]; marksN = -1 }
        if (marksN < 0) { weave.n = 0; for (q in marks) { val dx = q[2] - q[0]; val dy = q[3] - q[1]; val l = hypot(dx, dy).coerceAtLeast(.01f); val nx = -dy / l * .09f; val ny = dx / l * .09f; weave.style = (q[4] * 170).toInt().coerceIn(0, 254); weave.quad(q[0] - nx, q[1] - ny, .01f, q[2] - nx, q[3] - ny, .01f, q[2] + nx, q[3] + ny, .01f, q[0] + nx, q[1] + ny, .01f, 0x111111, K.SKID) }; weave.style = 255; copy.clear(); copy.asIntBuffer().put(weave.a, 0, weave.n); copy.limit(weave.n * 4); glBindBuffer(GL_ARRAY_BUFFER, marksBuf); glBufferData(GL_ARRAY_BUFFER, weave.n * 4, copy, GL_DYNAMIC_DRAW); marksN = weave.corners }
        put(p, 0f, 0f, 0f); draw(Buf(marksBuf, marksN)) }
    private fun smoke(p: Prog) { for (q in puffs) { val t = q[3] / q[4]; if (q[5] > .5f) glUniform3f(p["uTint"], .52f, .44f, .33f) else glUniform3f(p["uTint"], .62f, .62f, .64f); glUniform3f(p["uTint2"], (1 - t) * .5f * q[7], q[6], 0f); put(p, q[0], q[1], yaw, .15f + q[2], size = .7f + t * 2.2f); draw(puff) } }

    private val signalOf = java.util.IdentityHashMap<FloatArray, SSignal>(); private var signalsOf: Any? = null; private val NO_SIGNAL = SSignal(0f, 0f, 0f, 0f, 0f)
    /** The lamps of the traffic lights that are lit now. */
    private fun lights(p: Prog) { val w = world ?: return; val n = life.net ?: return; if (signalsOf !== n) { signalsOf = n; signalOf.clear() }; for (b in w.beacons) { if (hypot(b[0] - x, b[1] - y) > 140f || !seen(b[0], b[1], 3f, 1f)) continue; val s = signalOf.getOrPut(b) { var o: SSignal? = null; var bd = 40f; for (q in n.signals) { val d = hypot(q.x - b[0], q.y - b[1]); if (d < bd) { bd = d; o = q } }; o ?: NO_SIGNAL }.takeIf { it !== NO_SIGNAL }; val k = s?.state(b[2], b[3], life.traffic.time) ?: 0; put(p, b[0], b[1], Math.toDegrees(atan2(b[2], b[3]).toDouble()).toFloat()); draw(bulbs[k]) } }

    /** Number plates, the taxi's sign and the boards of the bus lines, on one picture. */
    private fun platesNow(): Int { val l = life.boards; if (plates != 0 && platesOf === l) return plates; platesOf = l; val b = Bitmap.createBitmap(1024, 1024, Bitmap.Config.RGB_565); val c = android.graphics.Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD) }; val town = StreetPlates.town(lat0, lon0); val r = kotlin.random.Random(town * 31 + 7)
        fun say(t: String, x: Float, y: Float, w: Float, size: Float, c0: Int) { p.color = c0; p.textSize = size; while (p.measureText(t) > w && p.textSize > 14f) p.textSize -= 2f; c.drawText(t, x, y - (p.ascent() + p.descent()) / 2, p) }
        for (i in 0 until 12) { val px = i % 2 * 256f; val py = i / 2 * 128f; p.color = -1; c.drawRect(px, py, px + 256, py + 128, p); p.color = 0xFF1B4FA0.toInt(); c.drawRect(px, py, px + 26, py + 128, p); say(StreetPlates.text(town, r, i < 2), px + 140, py + 64, 214f, 62f, 0xFF111111.toInt()) }
        for (i in 0 until 2) { val px = 512f + i * 256; p.color = 0xFFFFD21F.toInt(); c.drawRect(px, 0f, px + 256, 128f, p); say(com.umutk.pulse.tr("TAXI", "TAKSİ"), px + 128, 64f, 230f, 74f, 0xFF111111.toInt()) }
        for (i in 0 until 8) { val q = l.getOrNull(i); val px = if (i < 7) 512f else 0f; val py = if (i < 7) (i + 1) * 128f else 768f; p.color = 0xFF14120E.toInt(); c.drawRect(px, py, px + 512, py + 128, p); if (q != null) { say(q.first, px + 64, py + 64, 118f, 74f, 0xFFFFB52E.toInt()); say(q.second, px + 320, py + 64, 372f, 58f, 0xFFFFB52E.toInt()) } }
        if (plates == 0) { glGenTextures(1, one, 0); plates = one[0] }; glBindTexture(GL_TEXTURE_2D, plates); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0); glGenerateMipmap(GL_TEXTURE_2D); b.recycle(); return plates }

    /** The blades round the player, bent by the wind there is. */
    private fun grass(l: SLight) { val b = blades ?: return; val g = pg!!; glUseProgram(g.id); glUniformMatrix4fv(g["uM"], 1, false, full, 0); glUniformMatrix4fv(g["uLight"], 1, false, lm, 0); glUniform3fv(g["uEye"], 1, eye, 0); glUniform3fv(g["uSun"], 1, l.sun, 0); glUniform3fv(g["uSunC"], 1, l.sunC, 0); glUniform3fv(g["uAmb"], 1, l.amb, 0); glUniform3fv(g["uLow"], 1, l.low, 0); glUniform3fv(g["uHigh"], 1, l.high, 0)
        val v = hypot(l.wind[0], l.wind[1]).coerceAtLeast(.1f); glUniform4f(g["uMid"], eye[0] + sn(yaw) * 9f, eye[1] + cs(yaw) * 9f, SGrass.HALF, l.snow); glUniform4f(g["uBlow"], l.wind[0] / v, l.wind[1] / v, min(1f, v / 12f), 0f); glUniform1f(g["uTime"], time); glUniform1f(g["uNight"], l.night); glUniform1f(g["uSnow"], l.snow); glUniform1f(g["uShade"], if (l.sunC[0] + l.sunC[2] > .02f) 1f else 0f); glUniform4f(g["uMask"], mX, mY, 1f / SGrass.MASK, 0f); glUniform4fv(g["uHill"], 81, land.h, 0); lie(g, true)
        on(6, mask); glows(g); glUniform1i(g["uGround"], 6); glUniform1i(g["uNoi"], 2); glUniform1i(g["uMap"], 1); bind(b); glDrawArrays(GL_TRIANGLES, 0, if (thrift > 0) b.n / 12 * 5 else if (scale < .7f) b.n / 12 * 8 else b.n) }

    private fun inRoom(p: Prog, r: SRoom, l: SLight) { val d = door!!; val n = min(8, r.panes.size / 6); val a = FloatArray(32); val zs = FloatArray(16); for (i in 0 until n) { for (j in 0..3) a[i * 4 + j] = r.panes[i * 6 + j]; zs[i * 2] = r.panes[i * 6 + 4]; zs[i * 2 + 1] = r.panes[i * 6 + 5] }; glUniform1f(p["uStorey"], r.storey); if (r.storey > 0f) glUniform3f(p["uGlowAt"], r.floor + d.b.seed % 50 * 10f, 0f, 1f)
        val fx = -d.nx; val fy = -d.ny; var u = l.sun[0] * fy - l.sun[1] * fx; var v = l.sun[0] * fx + l.sun[1] * fy; if (abs(u) < .02f) u = .02f; if (abs(v) < .02f) v = .02f
        glUniform4fv(p["uPane"], 8, a, 0); glUniform2fv(p["uPaneZ"], 8, zs, 0); glUniform1f(p["uPanes"], n.toFloat()); glUniform3f(p["uRay"], u, v, max(.18f, l.sun[2])); glEnable(GL_DEPTH_TEST); draw(roomBuf); if (carried != null) carried(p)
        if (sea != null) shoals(p); for (q in r.actors) person(p, q.who, q.tint, q.tint2, q.x, q.y, q.head, q.z, q.phase, if (q.walking) 1.1f else 0f, q.pose, q.size); riders(p, r); if (r.air != null && airBuf != null) { put(p, 0f, 0f, 0f); glEnable(GL_BLEND); glBlendFuncSeparate(GL_ONE, GL_ONE, GL_ZERO, GL_ONE); glDepthMask(false); draw(airBuf); glDepthMask(true); glDisable(GL_BLEND) } }

    private fun camera(r: SRoom?) { val rd = life.ride; val car = life.drive ?: rd?.car; val f = set.first; val hold = if (car != null) (if (f) 0f else car.hl * 1.5f + 3f) else if (f) 0f else if (sea != null) 3.6f else if (closet > 0) (if (closet == 2) 1.05f else if (r != null) 2.6f else 3.2f) else set.body?.let { if (r != null) min(2.1f, 1.1f + it.eye) else 1.5f + it.eye * 1.9f } ?: if (r != null) 2.1f else if (vw > vh) 4.1f else 3.6f; val cr = crew; val a = yaw; val e = if (closet > 0) pitch.coerceIn(-28f, 14f) else pitch.coerceIn(-70f, 70f); val ce = cs(e); val se = sn(e)
        val tz = if (closet > 0) z + (if (vw > vh) (if (closet == 2) 1.60f else .95f) else if (closet == 2) 1.36f else .52f) else if (car != null) (if (!f) max(1.75f, StreetVehicles.high(car.type) * .95f) else if (rd == null) StreetVehicles.seat(car.type)[2] + .7f else StreetVehicles.floor(car.type) + (if (rd.seat < 0) set.eye - .05f + sin(phase * 2) * .02f else if (life.seats.walks(car.type)) 1.17f else 1.02f)) else if (sea != null) z + .55f else (set.body?.let { it.eye + (if (f) .02f else .22f) } ?: set.eye) - sunk * (1.32f - .1f * flow - .05f * sin(time * 1.7f)) + z - (if (sat != null || cr != null && cr.seat >= 0) .42f else 0f) + (if (f && r == null) sin(phase * 2) * .02f * min(1f, hypot(vx, vy)) else 0f) + (if (f) 0f else .12f)
        var bx = x; var by = y; if (car != null && f) { if (rd == null) { val q = StreetVehicles.seat(car.type); life.seats.spot(car, q[0], q[1] + .02f, at); bx = at[0]; by = at[1] } } else if (car != null) { bx = car.x; by = car.y } else if (!f && car == null) { val o = if (closet > 0) (if (vw > vh) (if (closet == 2) .42f else 1.25f) else 0f) else if (r != null) .25f else .38f; bx += cs(a) * o; by -= sn(a) * o; at[0] = bx; at[1] = by; if (cr == null) (r?.walls ?: world!!.walls).push(at, .14f); bx = at[0]; by = at[1] }
        // the camera is pulled in by whatever stands between it and the head
        var d = 0f; val ws = r?.walls ?: world!!.walls; val gz = if (r != null) 0f else floorAt(bx, by); if (closet > 0) d = min(.9f, hold); while (d < hold) { val q = d + .2f; at[0] = bx - sn(a) * ce * q; at[1] = by - cs(a) * ce * q; val qz = tz - se * q + gz - (if (r != null) 0f else floorAt(at[0], at[1])); if (qz < .25f || r != null && (qz > r.high - .15f || at[0] < .15f || at[0] > r.w - .15f || at[1] < .12f || at[1] > r.d - .15f)) break; if (well != null && r == null && cr == null) { val (wq, wc) = well!!; if (!wc.sees(wq.m.ix(bx - wq.x, by - wq.y), wq.m.iy(bx - wq.x, by - wq.y), wq.m.ix(at[0] - wq.x, at[1] - wq.y), wq.m.iy(at[0] - wq.x, at[1] - wq.y)) || q > 2.6f && z > 3f && qz < z + .3f) break }; if (cr != null) { if (!airy(cr, at[0], at[1], qz)) break; d = q; continue }; if (r == null && aloft == null && (qz < 6f && !world!!.free(at[0], at[1]) || qz < 1f && ws.push(at, .1f) || car == null && life.cars.any { c -> abs(c.x - at[0]) < 7f && abs(c.y - at[1]) < 7f && qz < StreetVehicles.high(c.type) + .15f && inside(c, at[0], at[1]) }) || r != null && qz < 1.9f && ws.push(at, .1f)) break; d = q }
        d = min(d, hold); cam = if (d < cam) d else cam + (d - cam) * .12f; val k = if (f) 0f else cam; eye[0] = bx - sn(a) * ce * k; eye[1] = by - cs(a) * ce * k; eye[2] = gz + tz - se * k + shake * .06f * sin(time * 70)
        aim(a, ce, se, if (r != null || cr != null || f && car != null) .06f else .13f) }
    /** The eye looks along [a], up by the sine [se]. */
    private fun aim(a: Float, ce: Float, se: Float, near: Float) {
        val fx = sn(a) * ce; val fy = cs(a) * ce; val asp = vw / vh.toFloat(); val fv = (if (asp < 1f) set.fov * 1.12f else set.fov * .82f) * (1f - .8f * near2); Matrix.perspectiveM(proj, 0, fv, asp, near, 14000f); Matrix.setLookAtM(view, 0, 0f, 0f, 0f, fx, fy, se, 0f, 0f, 1f); Matrix.multiplyMM(m1, 0, proj, 0, view, 0); Matrix.invertM(inv, 0, m1, 0); Matrix.setLookAtM(view, 0, eye[0], eye[1], eye[2], eye[0] + fx, eye[1] + fy, eye[2] + se, 0f, 0f, 1f); Matrix.multiplyMM(full, 0, proj, 0, view, 0); cull() }

    private val sunAt = FloatArray(3); private val far4 = FloatArray(4); private val seen4 = FloatArray(4)
    private fun finish(l: SLight, inside: Boolean) { val p = pp!!; val s = sunAt; s.fill(0f); if (!inside && l.night < .9f) { val q = seen4; for (i in 0..2) far4[i] = eye[i] + l.sun[i] * 900; far4[3] = 1f; Matrix.multiplyMV(q, 0, full, 0, far4, 0); if (q[3] > 0f) { s[0] = q[0] / q[3] * .5f + .5f; s[1] = q[1] / q[3] * .5f + .5f; s[2] = ((1.3f - max(abs(s[0] - .5f), abs(s[1] - .5f))) / .5f).coerceIn(0f, 1f) } }
        // the window is wiped first: a phone's chip then does not fetch back the picture before, only to paint over it
        glBindFramebuffer(GL_FRAMEBUFFER, 0); glViewport(0, 0, vw, vh); glClear(GL_COLOR_BUFFER_BIT); glDisable(GL_DEPTH_TEST); glDisable(GL_BLEND); glUseProgram(p.id); glUniform1f(p["uLite"], if (set.quality == 1 || thrift > 0) 1f else 0f); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, picTex); glUniform1i(p["uTex"], 0); glUniform2f(p["uPx"], 1f / picW, 1f / picH); glUniform3fv(p["uSunAt"], 1, s, 0); glUniform3fv(p["uSunC"], 1, l.sunC, 0); glUniform1f(p["uFade"], fade); glUniform1f(p["uOld"], if (set.old) 1f else 0f); triangle() }

    /** Keeps the picture moving: fewer dots when the phone falls behind, then less in the street; more again when it has room. How far it had to go is kept, so the next walk starts there and not with a minute of stutter. */
    private fun pace(dt: Float) { val low = set.quality == 1; val floor0 = if (low) .5f else .45f; val top = if (heat > 0) max(floor0 + .05f, .95f - .15f * heat) else 1f; if (heat > thrift && set.quality != 2) thrift = min(3, heat)
        if (!begun) { begun = true; val k = set.paced; if (k > 0) { scale = (k % 1000 / 100f).coerceIn(floor0, top); thrift = (k / 1000).coerceIn(0, 3); ceil = min(1f, scale + .15f) } else { // the first walk on this phone: a modest beginning by what it has, and up from there when it keeps pace
                val cores = Runtime.getRuntime().availableProcessors(); val heap = Runtime.getRuntime().maxMemory() shr 20; val weak = cores < 8 || heap < 256; scale = if (low) .65f else if (weak) .6f else .75f; if (weak && set.quality != 2) thrift = 1 } }
        if (set.quality == 2) thrift = 0
        if (dt > .4f || stage.isNotEmpty() || time < 1.5f) { work = 0L; spent = 0f; frames = 0; return }; spent += dt; frames++; if (spent < (if (spent / frames > .034f) .45f else 1.1f)) return
        val a = spent / frames / (if (halved) 2f else 1f); val own = work / 1e9f / frames; spent = 0f; frames = 0; work = 0L; val s0 = scale; val t0 = thrift
        if (set.quality == 2) { scale = if (a > .040f) max(.7f, scale - .1f) else if (a < .019f) min(1f, scale + .05f) else scale; return }
        // the phone's own reckoning, not the dots, may be what takes the time: then less is put in the street at once
        if (a > .0225f) { calm = 0; if (own > a * .7f && thrift < 3 || scale <= floor0 + .01f && thrift < 3) thrift++ else if (scale > floor0) { ceil = max(floor0 + .05f, scale - .05f); scale = (scale * kotlin.math.sqrt((.0172f / a).coerceIn(.4f, 1f))).coerceIn(floor0, max(floor0, scale - .04f)); if (a > .040f && thrift < 2) thrift++ } }
        else if (a < .0185f) { if (++calm > 5) { if (scale + .05f <= min(ceil, top)) { scale += .05f; calm = 0 } else if (calm > 14 && thrift > heat && a < .0176f) { thrift--; calm = -10 } else if (calm > 40 && ceil < top) { ceil += .05f; calm = 0 } } } else calm = 0
        scale = scale.coerceIn(floor0, top); if (scale != s0 || thrift != t0) set.paced = thrift * 1000 + (scale * 100).toInt() }
    private var begun = false; private var work = 0L

    private companion object { /** How many dots a small picture of the wardrobe has each way. */ const val SNAP = 176; /** The sky's aeroplanes show once one looks up this far (degrees). */ const val LOOK_UP = 14f; const val DOME = 256; const val NEAR = 48f; val TAILS = intArrayOf(0xC8102E, 0x1B4F9C, 0xE8A317, 0x14243C, 0x2E8B57, 0xD9541E, 0x6A7A8C) }
}
