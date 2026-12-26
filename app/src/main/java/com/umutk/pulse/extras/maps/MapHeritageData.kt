package com.umutk.pulse.extras.maps

import org.json.JSONObject
import java.io.File
import kotlin.math.cos
import kotlin.math.floor

/**
 * What OpenStreetMap says about the old buildings round a place: the map's own data has their outlines only. Read once for each square of about a
 * kilometre and kept on the phone; without a network, or with the servers busy, the houses are told apart by where and how they stand.
 */
internal object MapHeritageData {
    private const val SIDE = .01
    private const val FRESH = 90 * 86_400_000L
    private val held = HashMap<Long, List<OldTag>>()
    @Volatile private var rest = 0L

    private fun file(dir: File, y: Int, x: Int) = File(dir, "o_${y}_$x.txt")
    private fun key(y: Int, x: Int) = (y.toLong() shl 32) xor (x.toLong() and 0xffffffffL)

    /** The squares the view's surroundings ([metres] round it) lie in. */
    private fun squares(lat: Double, lon: Double, metres: Double): List<IntArray> { val a = metres / 110540; val o = a / cos(Math.toRadians(lat)).coerceAtLeast(.1); val r = ArrayList<IntArray>()
        for (y in floor((lat - a) / SIDE).toInt()..floor((lat + a) / SIDE).toInt()) for (x in floor((lon - o) / SIDE).toInt()..floor((lon + o) / SIDE).toInt()) r += intArrayOf(y, x)
        return r }

    /** What is kept already; never waits for the network. */
    fun kept(dir: File, lat: Double, lon: Double): List<OldTag> = squares(lat, lon, 450.0).flatMap { (y, x) -> synchronized(held) { held[key(y, x)] } ?: file(dir, y, x).takeIf { it.exists() }?.let { f -> Kept.read(f)?.let { unpack(it) } }?.also { l -> synchronized(held) { if (held.size > 40) held.clear(); held[key(y, x)] = l } } ?: emptyList() }

    /** Asks for the squares that are missing; true when something new came. Blocks, for a worker thread. */
    fun fetch(dir: File, lat: Double, lon: Double): Boolean {
        val now = System.currentTimeMillis(); if (now < rest) return false; var new = false
        for ((y, x) in squares(lat, lon, 450.0)) { val f = file(dir, y, x); if (f.exists() && now - f.lastModified() < FRESH) continue
            val l = runCatching { parse(Overpass.query(ask(y * SIDE, x * SIDE), 25000)) }.getOrNull()
            // the servers are busy or away: not again for some minutes
            if (l == null) { rest = now + 10 * 60_000L; return new }
            dir.mkdirs(); runCatching { Kept.write(f, pack(l)) }; synchronized(held) { held[key(y, x)] = l }; if (l.isNotEmpty()) new = true }
        return new
    }

    fun ask(south: Double, west: Double): String { fun n(d: Double) = String.format(java.util.Locale.US, "%.4f", d)
        val box = "(${n(south)},${n(west)},${n(south + SIDE)},${n(west + SIDE)})"
        return "[out:json][timeout:20];(" + listOf("[historic]", "[heritage]", "[start_date]", "[\"building:architecture\"]", "[\"roof:shape\"]").joinToString("") { "nwr[building]$it$box;" } + "nwr[building~\"^(church|cathedral|chapel|basilica|monastery)$\"]$box;);out tags center 4000;" }

    fun parse(json: String): List<OldTag> { val e = JSONObject(json).getJSONArray("elements"); val out = ArrayList<OldTag>()
        for (i in 0 until e.length()) { val o = e.getJSONObject(i); val t = o.optJSONObject("tags") ?: continue; val c = o.optJSONObject("center") ?: o; val la = c.optDouble("lat"); val lo = c.optDouble("lon"); if (la.isNaN() || lo.isNaN()) continue
            fun v(k: String) = t.optString(k).lowercase(java.util.Locale.ROOT).replace(Regex("[\\t\\n]"), " ").take(40)
            val style = v("building:architecture"); val year = year(v("start_date"))
            val age = when { year != null -> if (year < 1940) 1 else -1; style.isNotEmpty() -> if (NEW.any { it in style }) -1 else 1
                v("historic").let { it.isNotEmpty() && it != "no" } || v("heritage").let { it.isNotEmpty() && it != "no" } -> 1; else -> 0 }
            out += OldTag(la, lo, age, style, v("roof:shape"), colour(v("building:colour")), v("building") in CHURCH) }
        return out }

    /** The year in "1892", "~1890", "1880s", "C19", "mid C19", "before 1900", "19th century"; null where there is none. */
    fun year(s: String): Int? = Regex("(?<!\\d)(1\\d{3}|20\\d{2})(?!\\d)|(1\\d{3}|20\\d{2})(?=s)").find(s)?.value?.toInt()
        ?: Regex("c(\\d{1,2})(?!\\d)").find(s)?.groupValues?.get(1)?.toInt()?.let { it * 100 - 50 } ?: Regex("(\\d{1,2})(st|nd|rd|th)").find(s)?.groupValues?.get(1)?.toInt()?.let { it * 100 - 50 }

    /** A wall's colour, softened to plaster; -1 for none. */
    fun colour(s: String): Int { val c = (if (s.startsWith("#") && s.length == 7) s.drop(1).toIntOrNull(16) else if (s.startsWith("#") && s.length == 4) s.drop(1).map { "$it$it" }.joinToString("").toIntOrNull(16) else NAMES[s]) ?: return -1
        fun m(sh: Int, to: Int) = (((c shr sh and 255) * 65 + to * 35) / 100) shl sh
        return m(16, 0xD8) or m(8, 0xCB) or m(0, 0xB0) }

    fun pack(l: List<OldTag>) = l.joinToString("\n") { "${it.lat}\t${it.lon}\t${it.age}\t${it.style}\t${it.roof}\t${it.wall}\t${if (it.church) 1 else 0}" }
    fun unpack(s: String) = s.lineSequence().mapNotNull { r -> val p = r.split('\t'); if (p.size != 7) null else runCatching { OldTag(p[0].toDouble(), p[1].toDouble(), p[2].toInt(), p[3], p[4], p[5].toInt(), p[6] == "1") }.getOrNull() }.toList()

    private val CHURCH = setOf("church", "cathedral", "chapel", "basilica", "monastery")
    private val NEW = listOf("modern", "contemporary", "international", "brutal", "functional", "high-tech", "hightech", "deconstruct", "minimal", "stalin")
    private val NAMES = mapOf("white" to 0xF2EFE8, "beige" to 0xE4D6B4, "yellow" to 0xE0B75A, "orange" to 0xD08848, "red" to 0xA8483A, "pink" to 0xDDA39A, "brown" to 0x8E6748, "grey" to 0xA9A6A0, "gray" to 0xA9A6A0, "cream" to 0xEBDDBD, "green" to 0x8FA68A, "blue" to 0x8FA6BC, "lightyellow" to 0xEADBA8, "tan" to 0xD2B48C)
}
