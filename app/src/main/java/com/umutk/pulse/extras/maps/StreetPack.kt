package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Two words for one thing, English and Turkish; the one that suits is taken when it is asked for. */
internal class SWord(val en: String, val local: String) { val text get() = tr(en, local) }
/** A way into a house of a pack. Outside it stands at [u], [v] of the house's own plan and looks along [nx], [ny]; within at [x], [y] on [floor]. */
internal class SGate(val u: Float, val v: Float, val nx: Float, val ny: Float, val w: Float, val floor: Int, val x: Float, val y: Float, val name: SWord, val red: Boolean)
/** What somebody says and what one can say to it. */
internal class SSay(val ask: SWord, val answers: List<Pair<SWord, SWord>>)
internal class STalk(val who: SWord, val says: List<SSay>)
/** Somebody of a pack out in the street. */
internal class SFolk(val x: Float, val y: Float, val head: Float, val pose: Int, val job: Int, val talk: STalk?, /** From which hour to which they are there. */ val from: Float, val to: Float, val seed: Int)

/**
 * Real places that are fetched by whoever wants them (see [StreetPackUi]): each is a file of plans - outlines, floors with their rooms, ways in, what stands about, who is there -
 * and nothing in it is a program. [StreetPackOut] puts the houses into the street, [StreetPackIn] builds a floor when one goes in. Every room and thing they are made of is the game's own and stands in other houses too.
 */
internal object StreetPack {
    /** One storey: [area] what belongs to it (x0, y0, x1, y1), [rooms], what stands in its halls, where people walk. */
    class Floor(val name: SWord, val short: String, val line: Int, val wall: Int, val tile: Int, val high: Float, val area: List<FloatArray>, val rooms: List<Room>, val props: List<Prop>, val ways: List<FloatArray>, val lines: List<Pair<Int, FloatArray>>, val zones: List<Pair<FloatArray, SWord>>, val folk: List<Folk>, val glass: List<FloatArray>, /** Holes of halls that go through several storeys: x0, y0, x1, y1, and how many storeys lie open above and below. */ val open: List<FloatArray>)
    class Room(val kind: String, val x0: Float, val y0: Float, val x1: Float, val y1: Float, val side: Char, val name: SWord?)
    class Prop(val kind: String, val x: Float, val y: Float, val turn: Int, val text: SWord?, val size: Float)
    class Folk(val p: FloatArray, val job: Int, val pose: Int, val talk: String)
    class Part(val ring: FloatArray, val h: Float, val fl: Int, val colour: Int, val style: Int, val cell: Float, val roof: Int)
    class Bit(val kind: String, val n: FloatArray, val c: Int, val c2: Int, val text: String)
    class House(val id: String, val name: SWord, val kind: String, val lat: Double, val lon: Double, turn: Double, val levels: Int, val h: Float, val ring: FloatArray, val offX: Float, val offY: Float, val w: Float, val d: Float, val base: Int, val parts: List<Part>, val bits: List<Bit>, val gates: List<SGate>, val lifts: List<FloatArray>, val floors: List<Floor>, val clinic: Boolean, /** Paved before it: outline, colour, and what with. */ val yards: List<Triple<FloatArray, Int, Boolean>>, /** What it is built of within: plaster, or bare concrete and birch. */ val look: String) {
        val ux = cos(Math.toRadians(turn)).toFloat(); val uy = sin(Math.toRadians(turn)).toFloat(); val degrees = turn.toFloat()
        fun wx(ox: Float, u: Float, v: Float) = ox + ux * u - uy * v
        fun wy(oy: Float, u: Float, v: Float) = oy + uy * u + ux * v
    }
    class Known(val lat: Double, val lon: Double, val tags: Map<String, String>)
    class Thing(val kind: String, val lat: Double, val lon: Double, val head: Float, val text: String, val a: Float, val c: Int)
    class Person(val lat: Double, val lon: Double, val head: Float, val pose: Int, val job: Int, val talk: String, val from: Float, val to: Float)
    class Place(val id: String, val name: SWord, val about: SWord, val lat: Double, val lon: Double, val reach: Float, val houses: List<House>, val known: List<Known>, val things: List<Thing>, val people: List<Person>, val talks: Map<String, STalk>, /** More of the map, as Overpass would tell it. */ val osm: String, val lessons: List<StreetLessons.Talk>, /** Streets paved from house to house: their line (latitude, longitude), how wide, the colour. */ val paves: List<Triple<DoubleArray, Float, Int>> = emptyList())

    @Volatile var all: List<Place> = emptyList(); private set
    /** Changes whenever a place comes or goes. */ @Volatile var stamp = 0; private set
    fun put(p: Place) { all = all.filter { it.id != p.id } + p; stamp++ }
    fun drop(id: String) { if (all.any { it.id == id }) { all = all.filter { it.id != id }; stamp++ } }
    fun near(lat: Double, lon: Double, r: Float): List<Place> = all.filter { val kx = 111320.0 * cos(Math.toRadians(it.lat)); hypot((it.lon - lon) * kx, (it.lat - lat) * 110540.0) < it.reach + r }
    fun house(key: String): Pair<Place, House>? { val a = key.substringBefore('/'); val b = key.substringAfter('/'); val p = all.firstOrNull { it.id == a } ?: return null; return p.houses.firstOrNull { it.id == b }?.let { p to it } }

    // ------------------------------------------------------------ reading

    private fun JSONArray.floats() = FloatArray(length()) { getDouble(it).toFloat() }
    private fun <T> JSONArray?.each(f: (JSONArray) -> T): List<T> = if (this == null) emptyList() else List(length()) { f(getJSONArray(it)) }
    private fun <T> JSONArray?.all(f: (JSONObject) -> T): List<T> = if (this == null) emptyList() else List(length()) { f(getJSONObject(it)) }
    private fun hex(s: String?, or: Int = 0) = if (s.isNullOrEmpty()) or else s.toInt(16)
    private fun word(o: JSONObject, k: String = ""): SWord { val t = o.optString(k + "tr"); return SWord(o.optString(k + "en").ifEmpty { t }, t) }
    private fun word(s: String): SWord? = if (s.isEmpty()) null else SWord(s.substringAfter('~', s), s.substringBefore('~'))
    /**
     * The faculty of medicine as those know it who study there: one comes into an empty hall, no desk in the way, and to the right, round the opening in the middle, lie the lecture theatres.
     * The students' block is turned about end for end so that its theatres are by the gallery and not at the far end of a corridor; hardly a plant stands in the halls.
     */
    private fun birch(f: Floor, n: Int): Floor { val rooms = f.rooms.map { r -> if (n < 3 && !(n == 2 && r.kind.isNotEmpty()) && r.y0 > 48.9f && r.x0 > 19.9f && r.x1 < 55.6f) Room(r.kind, 75.5f - r.x1, r.y0, 75.5f - r.x0, r.y1, r.side, r.name) else if (n == 1 && r.kind == "library") Room("amphi", r.x0, r.y0, r.x1, r.y1, r.side, SWord("Lecture theatre 5", "Amfi 5")) else if (n == 2 && r.y0 > 48.9f && r.x0 > 19.9f && r.x1 < 55.6f && r.kind.isNotEmpty()) Room("amphi", 75.5f - r.x1, r.y0, 75.5f - r.x0, r.y1, r.side, (6 + (if (r.y0 > 60f) 0 else 2) + (if (r.x0 > 45f) 1 else 0)).let { SWord("Lecture theatre $it", "Amfi $it") }) else r }
        val props = f.props.filter { p -> p.kind != "plant" && p.kind != "trough" && !(n == 1 && p.x > 62f && p.x < 73f && p.y > 36f && p.kind in setOf("info", "guide", "bust")) }
        val folk = f.folk.map { q -> if (q.talk == "gorevli") Folk(floatArrayOf(63.4f, 40.6f, 90f), q.job, 0, q.talk) else q }
        return Floor(f.name, f.short, f.line, f.wall, f.tile, f.high, f.area, rooms, props, f.ways, f.lines, f.zones, folk, f.glass, f.open) }
    /** The hospital's hall: open from the lowest storey to the roof, with straight stairs from each storey to the next in place of the winding one. */
    private fun straight(f: Floor, n: Int, all: Int): Floor { val o = floatArrayOf(63f, 51f, 73f, 63f); return Floor(f.name, f.short, f.line, f.wall, f.tile, 3.4f, f.area, f.rooms, f.props.filter { it.kind != "spiral" && it.kind != "tree" && !(it.x > o[0] - 3.4f && it.x < o[2] + 3.4f && it.y > o[1] - 3.4f && it.y < o[3] + 3.4f) }, f.ways, f.lines, f.zones, f.folk, f.glass, listOf(floatArrayOf(o[0], o[1], o[2], o[3], (all - 1 - n).toFloat(), n.toFloat()))) }
    fun read(text: String): Place { val o = JSONObject(text)
        val houses = o.optJSONArray("houses").all { h -> val ring = h.getJSONArray("ring").floats(); val off = h.getJSONArray("off").floats()
            House(h.getString("id"), word(h), h.getString("kind"), h.getDouble("lat"), h.getDouble("lon"), h.optDouble("turn", 0.0), h.getInt("levels"), h.getDouble("h").toFloat(), ring, off[0], off[1], h.getDouble("w").toFloat(), h.getDouble("d").toFloat(), h.optInt("base"),
                h.optJSONArray("parts").all { p -> Part(p.getJSONArray("r").floats(), p.getDouble("h").toFloat(), p.getInt("fl"), hex(p.optString("c"), 0xE8E8E4), p.optInt("st"), p.optDouble("cell", 2.95).toFloat(), hex(p.optString("roof"), 0x9A9C9A)) },
                h.optJSONArray("bits").each { b -> Bit(b.getString(0), b.getJSONArray(1).floats(), hex(b.optString(2)), hex(b.optString(3)), b.optString(4)) },
                h.optJSONArray("gates").all { g -> val n = g.getJSONArray("n").floats(); val u = g.getDouble("u").toFloat(); val v = g.getDouble("v").toFloat(); SGate(u, v, n[0], n[1], g.getDouble("w").toFloat(), g.getInt("fl"), g.optDouble("x", (u - off[0]).toDouble()).toFloat(), g.optDouble("y", (v - off[1]).toDouble()).toFloat(), word(g), g.optBoolean("red")) },
                h.optJSONArray("lifts").each { it.floats() },
                h.optJSONArray("floors").all { f -> Floor(word(f), f.optString("s"), hex(f.optString("line"), 0x5AA6C8), hex(f.optString("wall"), 0xEEF4F4), hex(f.optString("tile"), 0xD5DFE1), f.optDouble("high", 3.2).toFloat(), f.getJSONArray("area").each { it.floats() },
                    f.optJSONArray("rooms").each { r -> Room(r.getString(0), r.getDouble(1).toFloat(), r.getDouble(2).toFloat(), r.getDouble(3).toFloat(), r.getDouble(4).toFloat(), r.getString(5)[0], word(r.optString(6))) },
                    f.optJSONArray("props").each { r -> Prop(r.getString(0), r.getDouble(1).toFloat(), r.getDouble(2).toFloat(), r.optInt(3), word(r.optString(4)), r.optDouble(5, 0.0).toFloat()) },
                    f.optJSONArray("ways").each { it.floats() }, f.optJSONArray("lines").each { hex(it.getString(0)) to it.getJSONArray(1).floats() }, f.optJSONArray("zones").each { z -> FloatArray(4) { z.getDouble(it).toFloat() } to (word(z.getString(4)) ?: SWord("", "")) },
                    f.optJSONArray("folk").each { q -> Folk(q.getJSONArray(0).floats(), q.optInt(1), q.optInt(2), q.optString(3)) }, f.optJSONArray("glass").each { it.floats() }, f.optJSONArray("open").let { q -> if (q == null) emptyList() else if (q.optJSONArray(0) == null) listOf(q.floats()) else q.each { it.floats() } }) }.mapIndexed { n, f -> if (h.getString("id") == "tip") birch(f, n) else if (h.getString("id") == "hastane") straight(f, n, h.getJSONArray("floors").length()) else f }, h.optBoolean("clinic"), h.optJSONArray("yards").each { y -> Triple(y.getJSONArray(0).floats(), hex(y.optString(1), 0xB9B2A6), y.optString(2) == "road") }, h.optString("look")) }
        val talks = HashMap<String, STalk>(); o.optJSONObject("talks")?.let { t -> for (k in t.keys()) { val q = t.getJSONObject(k); talks[k] = STalk(word(q), q.getJSONArray("says").all { s -> SSay(word(s), s.optJSONArray("a").each { a -> (word(a.getString(0)) ?: SWord("", "")) to (word(a.optString(1)) ?: SWord("", "")) }) }) } }
        return Place(o.getString("id"), word(o), word(o, "about_"), o.getDouble("lat"), o.getDouble("lon"), o.getDouble("reach").toFloat(), houses,
            o.optJSONArray("known").each { k -> val t = k.getJSONObject(2); Known(k.getDouble(0), k.getDouble(1), t.keys().asSequence().associateWith { t.getString(it) }) },
            o.optJSONArray("things").each { t -> Thing(t.getString(0), t.getDouble(1), t.getDouble(2), t.optDouble(3, 0.0).toFloat(), t.optString(4), t.optDouble(5, 0.0).toFloat(), hex(t.optString(6))) },
            o.optJSONArray("people").each { t -> Person(t.getDouble(0), t.getDouble(1), t.optDouble(2, 0.0).toFloat(), t.optInt(3), t.optInt(4), t.optString(5), t.optDouble(6, 0.0).toFloat(), t.optDouble(7, 24.0).toFloat()) }, talks, o.optJSONArray("osm")?.let { "{\"elements\":$it}" } ?: "",
            o.optJSONArray("lessons").all { l -> StreetLessons.Talk(true, word(l).text, l.getJSONArray("board").let { b -> List(b.length()) { word(b.getString(it))!!.text } }, l.getJSONArray("says").let { b -> List(b.length()) { word(b.getString(it))!!.text } }) },
            o.optJSONArray("paves").each { q -> val l = q.getJSONArray(0); Triple(DoubleArray(l.length()) { l.getDouble(it) }, q.getDouble(1).toFloat(), hex(q.optString(2), 0xB9B2A6)) }) }
}
