package com.umutk.pulse.extras.maps

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Own 3D models for the map: a small JSON a person (or an AI that was shown photos) writes, drawn from boxes, cylinders, cones, pyramids and domes.
 * Buildings (kinds tower, block, flat, row, house) stand on the real buildings of that kind on the 3D map, the density slider says how many of them;
 * "person" replaces the walking people, "car" the one on the marker. Positions are fractions of the footprint; heights of buildings are
 * fractions of the building's real height, those of a car or a person are metres. Pulse brings a few hundred of its own ([stock]).
 */
object Map3d {
    val kinds = listOf("tower", "block", "flat", "row", "house", "car", "person")
    fun kindName(k: String) = when (k) {
        "tower" -> com.umutk.pulse.tr("Skyscraper", "Gökdelen"); "block" -> com.umutk.pulse.tr("Apartment block", "Apartman")
        "flat" -> com.umutk.pulse.tr("Small block", "Küçük apartman"); "row" -> com.umutk.pulse.tr("Row building", "Bitişik bina")
        "house" -> com.umutk.pulse.tr("House", "Ev"); "car" -> com.umutk.pulse.tr("Car", "Araba"); else -> com.umutk.pulse.tr("Person", "İnsan")
    }
    fun isBuilding(k: String) = k != "car" && k != "person"

    class Part(val shape: String, val x: Double, val y: Double, val w: Double, val d: Double, val z: Double, val h: Double, val color: Int)
    class Model(val name: String, val kind: String, val parts: List<Part>, val group: String = "own") {
        private fun size(p: Part) = maxOf(p.w, p.d) * maxOf(p.h - p.z, minOf(p.w, p.d))
        private val mid by lazy { Model(name, kind, parts.filter { size(it) >= .04 }.ifEmpty { parts }, group) }
        private val least by lazy { Model(name, kind, parts.sortedByDescending { size(it) }.take(6), group) }
        /** The main wall's colour and the roof's, for a building drawn as a plain box. */
        val wall: Int by lazy { parts.filter { it.z <= .5 && it.h >= .5 }.maxByOrNull { it.w * it.d }?.color ?: parts.maxByOrNull { size(it) }!!.color }
        val roof: Int by lazy { val t = parts.maxOf { it.h }; parts.filter { it.h >= minOf(.96, t - .01) }.maxByOrNull { it.w * it.d }?.color ?: wall }
        private val far by lazy { Model(name, kind, parts.sortedByDescending { size(it) }.take(13), group) }
        /** The model for a building [dist] metres away: the small things (crates, sills, tables) only close by. */
        fun at(dist: Double) = if (!isBuilding(kind) || dist < 90) this else if (dist < 200) mid else if (dist < 340) far else least
        /** The colours seen from far away: low down, in the middle and on top (a person's trousers, shirt and face; a car's paint is the middle one). */
        val tones: IntArray by lazy {
            fun big(z: Double) = parts.filter { it.z <= z && it.h >= z }.maxByOrNull { it.w * it.d }?.color ?: parts.maxByOrNull { it.w * it.d * (it.h - it.z) }!!.color
            if (kind == "car") intArrayOf(big(.3), big(.62), big(1.3)) else { val t = parts.maxOf { it.h }; intArrayOf(big(t * .3), big(t * .68), big(t * .9)) }
        }
    }
    /** One drawn piece: a ring in metres around the footprint's middle, from [b] to [h] metres. */
    class Shape(val pts: List<Pair<Double, Double>>, val b: Double, val h: Double, val color: Int)

    @Volatile var models: List<Model> = emptyList()
    @Volatile var density: Map<String, Int> = emptyMap()
    @Volatile var enabled: Map<String, Boolean> = emptyMap()
    /** Apartments and towers are the ready models; off, the walk-through-the-streets fronts stand in their place. */
    @Volatile var ready = true
    private const val MAX_PARTS = 80

    /** Pulse's own models by kind and style (assets/map3d/models.txt, made by scripts/map3d_models.py), read once when the 3D map first needs them. */
    @Volatile var stock: Map<String, Map<String, List<Model>>> = emptyMap(); private set
    private val stockLock = Any()
    fun loadStock(c: Context) = synchronized(stockLock) {
        if (stock.isEmpty()) stock = runCatching { read(c.applicationContext.assets.open("map3d/models.txt").bufferedReader().use { it.readText() }) }.getOrDefault(emptyMap())
    }
    fun stockOf(kind: String): List<Model> = stock[kind]?.values?.flatten().orEmpty()
    private val letters = mapOf("b" to "box", "c" to "cyl", "o" to "cone", "p" to "pyramid", "d" to "dome")
    internal fun read(text: String): Map<String, Map<String, List<Model>>> {
        val out = LinkedHashMap<String, LinkedHashMap<String, ArrayList<Model>>>()
        for (l in text.lineSequence()) {
            val f = l.split('|'); if (f.size < 4) continue
            val parts = f[3].split(';').map { t -> val q = t.split(' '); Part(letters[q[0]] ?: "box", q[1].toDouble(), q[2].toDouble(), q[3].toDouble(), q[4].toDouble(), q[5].toDouble(), q[6].toDouble(), q[7].toInt(16) or (0xFF shl 24)) }
            out.getOrPut(f[0]) { LinkedHashMap() }.getOrPut(f[1]) { ArrayList() } += Model(f[2], f[0], parts, f[1])
        }
        return out
    }

    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("map3d", Context.MODE_PRIVATE)

    fun load(c: Context) {
        val p = sp(c)
        val arr = runCatching { JSONArray(p.getString("models", "[]")) }.getOrDefault(JSONArray())
        models = (0 until arr.length()).mapNotNull { runCatching { fromJson(arr.getJSONObject(it)) }.getOrNull() }
        density = kinds.associateWith { p.getInt("dens_$it", when (it) { "car" -> 45; "person" -> 35; else -> 85 }) }
        enabled = kinds.associateWith { p.getBoolean("on_$it", true) }
        ready = p.getBoolean("ready_on", true)
    }

    private fun save(c: Context) {
        val arr = JSONArray(); models.forEach { arr.put(toJson(it)) }
        sp(c).edit().putString("models", arr.toString()).apply()
    }

    fun add(c: Context, m: Model) { models = models + m; save(c) }
    fun remove(c: Context, m: Model) { models = models - m; save(c) }
    fun setDensity(c: Context, kind: String, v: Int) { density = density + (kind to v.coerceIn(0, 100)); sp(c).edit().putInt("dens_$kind", v.coerceIn(0, 100)).apply() }
    fun setOn(c: Context, kind: String, on: Boolean) { enabled = enabled + (kind to on); sp(c).edit().putBoolean("on_$kind", on).apply() }
    fun setReady(c: Context, on: Boolean) { ready = on; sp(c).edit().putBoolean("ready_on", on).apply() }
    fun of(kind: String) = models.filter { it.kind == kind }
    fun has(kind: String) = enabled[kind] != false && models.any { it.kind == kind }

    private fun hex(c: Int) = String.format("#%06X", 0xFFFFFF and c)
    private fun toJson(m: Model) = JSONObject().put("pulse3d", 1).put("name", m.name).put("kind", m.kind).put("parts", JSONArray().apply {
        m.parts.forEach { put(JSONObject().put("s", it.shape).put("x", it.x).put("y", it.y).put("w", it.w).put("d", it.d).put("z", it.z).put("h", it.h).put("c", hex(it.color))) }
    })

    private fun fromJson(o: JSONObject): Model? {
        val kind = o.optString("kind", "block").lowercase().let { if (it in kinds) it else "block" }
        val pa = o.optJSONArray("parts") ?: return null
        val parts = ArrayList<Part>()
        for (i in 0 until minOf(pa.length(), MAX_PARTS)) {
            val p = pa.optJSONObject(i) ?: continue
            val s = p.optString("s", "box").lowercase().let { if (it in setOf("box", "cyl", "cone", "pyramid", "dome")) it else "box" }
            val col = runCatching { android.graphics.Color.parseColor(p.optString("c", "#C8C8C8")) }.getOrDefault(0xFFC8C8C8.toInt())
            val w = p.optDouble("w", 1.0).coerceIn(0.01, 2.0); val d = p.optDouble("d", 1.0).coerceIn(0.01, 2.0)
            val z = p.optDouble("z", 0.0).coerceIn(0.0, 400.0); val h = p.optDouble("h", 1.0).coerceIn(0.01, 400.0)
            if (h <= z) continue
            parts += Part(s, p.optDouble("x", 0.0).coerceIn(-0.5, 1.5), p.optDouble("y", 0.0).coerceIn(-0.5, 1.5), w, d, z, h, col or (0xFF shl 24))
        }
        if (parts.isEmpty()) return null
        return Model(o.optString("name", kindName(kind)).take(40).ifBlank { kindName(kind) }, kind, parts)
    }

    /** The first JSON object in [text] (an AI often wraps it in a code fence or a sentence) as a model, or null when it is not one. */
    fun parse(text: String): Model? {
        val a = text.indexOf('{'); val b = text.lastIndexOf('}')
        if (a < 0 || b <= a) return null
        return runCatching { fromJson(JSONObject(text.substring(a, b + 1))) }.getOrNull()
    }

    /**
     * The pieces of [m] for a footprint [len] × [wid] metres (and [height] metres tall for buildings), centred on (0,0). [grow] pushes the
     * outer faces out a little so the model covers the real building under it.
     */
    fun shapes(m: Model, len: Double, wid: Double, height: Double, grow: Double = 0.0, dim: Float = 1f, round: Int = 14, tiers: Int = 5): List<Shape> {
        val out = ArrayList<Shape>()
        val rel = isBuilding(m.kind)
        fun col(c: Int): Int {
            if (dim >= .999f) return c
            val r = ((c shr 16 and 255) * dim).toInt(); val g = ((c shr 8 and 255) * dim).toInt(); val b = ((c and 255) * dim).toInt()
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        for (p in m.parts) {
            var x0 = (p.x - .5) * len; var x1 = (p.x + p.w - .5) * len; var y0 = (p.y - .5) * wid; var y1 = (p.y + p.d - .5) * wid
            if (grow != 0.0) {
                if (p.x <= 0.001) x0 -= grow; if (p.x + p.w >= .999) x1 += grow
                if (p.y <= 0.001) y0 -= grow; if (p.y + p.d >= .999) y1 += grow
            }
            val b = if (rel) p.z * height else p.z
            val t = if (rel) p.h * height else p.h
            val cx = (x0 + x1) / 2; val cy = (y0 + y1) / 2; val rx = (x1 - x0) / 2; val ry = (y1 - y0) / 2
            val c = col(p.color)
            fun rect(f: Double) = listOf(cx - rx * f to cy - ry * f, cx + rx * f to cy - ry * f, cx + rx * f to cy + ry * f, cx - rx * f to cy + ry * f)
            fun ell(f: Double) = (0 until round).map { val a = it * 2 * PI / round; cx + rx * f * cos(a) to cy + ry * f * sin(a) }
            when (p.shape) {
                "box" -> out += Shape(rect(1.0), b, t, c)
                "cyl" -> out += Shape(ell(1.0), b, t, c)
                else -> {
                    val n = tiers
                    for (i in 0 until n) {
                        val f = when (p.shape) { "dome" -> sqrt(1.0 - (i.toDouble() / n) * (i.toDouble() / n)); else -> 1.0 - i.toDouble() / n }
                        val lo = b + (t - b) * i / n; val hi = b + (t - b) * (i + 1) / n
                        out += Shape(if (p.shape == "pyramid") rect(f) else ell(f), lo, hi, c)
                    }
                }
            }
        }
        return out
    }

    /** The text given to an AI: the format, the kind, and how to look at the photos. */
    fun prompt(kind: String, style: String): String {
        val b = isBuilding(kind)
        val kindLine = when (kind) {
            "tower" -> "a skyscraper (tall tower; the footprint is the base of the whole tower, the height 1.0 is the roof of the main shaft)"
            "block" -> "an apartment block / mid-rise building"
            "flat" -> "a small, squarish apartment building of three to five floors with its roof"
            "row" -> "a building in a closed row (narrow front on y = 0, blind walls on both sides where the neighbours stand)"
            "house" -> "a small house (one to three floors, with its roof)"
            "car" -> "a car seen from above and the side (footprint = 4.5 m long on x, 1.9 m wide on y; heights in metres, roof about 1.4 m)"
            else -> "a standing person (footprint = 0.6 m on x, 0.4 m on y; heights in metres, about 1.75 m tall: legs, body, arms, head)"
        }
        return """You write 3D models for a map app. Look at the attached photo(s) and model ${kindLine}, so that its shape, proportions, colours, roof and details are recognisable from the photos.${if (style.isNotBlank()) "\nExtra wishes: $style" else ""}

Reply with ONLY one JSON object, no explanation and no code fence:
{"pulse3d":1,"name":"short name","kind":"$kind","parts":[ {"s":"box","x":0,"y":0,"w":1,"d":1,"z":0,"h":${if (b) "1" else "1.2"},"c":"#B0B8C4"} , ... ]}

Rules:
- Every part is one solid piece. "s" is one of: box, cyl (cylinder), cone, pyramid, dome.
- x, y = where the part's corner is across the footprint, from 0 to 1 (x along the length, y along the width). w, d = its size in the same fractions (1 = the whole footprint).
- z = bottom and h = top of the part, ${if (b) "as fractions of the building's height (0 = ground, 1 = the roof of the main body; a spire or a roof ridge may go above 1, up to 1.6)" else "in metres above the ground"}.
- c = colour as #RRGGBB. Use several parts and colours for walls, windows bands, roof, balconies, towers, wheels, glass, etc.
- The main body must fill the footprint (x 0, y 0, w 1, d 1) so it covers the real building.
- Use between 6 and 60 parts. Keep the numbers short (at most 3 decimals).
- The front of the model is at y = 0."""
    }

    /** True when [kind] models are placed by a footprint of the real world. */
    fun footprint(kind: String): Pair<Double, Double> = when (kind) { "car" -> 4.5 to 1.9; "person" -> 0.6 to 0.4; else -> 12.0 to 12.0 }

}
