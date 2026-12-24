package com.umutk.pulse.extras.maps

import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import org.json.JSONArray
import org.json.JSONObject

/**
 * The real metro and tram lines of any town, asked of OpenStreetMap once for each neighbourhood and then kept: their stops, their tracks, where they
 * run under the ground and where one goes down to them. Made into the same lines of text as map3d/lines.txt, which holds those of Türkiye (see scripts/streetlines.py).
 */
internal object StreetRails {
    private const val KINDS = "^(subway|light_rail|tram|monorail|funicular)$"
    private class P(val la: Double, val lo: Double)
    private class Piece(val id: Long, val p: List<P>)

    fun text(dir: File?, lat: Double, lon: Double): String { val a = floor(lat * 50).toInt(); val o = floor(lon * 50).toInt(); val f = dir?.let { File(it, "rails_${a}_$o.txt") }
        f?.let { q -> if (q.exists() && System.currentTimeMillis() - q.lastModified() < 90L * 86_400_000L) runCatching { return q.readText() } }
        val la = "%.3f".format(Locale.US, (a + .5) / 50); val lo = "%.3f".format(Locale.US, (o + .5) / 50)
        val ask = "[out:json][timeout:40];way(around:2300,$la,$lo)[railway~\"$KINDS\"];rel(bw)[type=route][route~\"$KINDS\"]->.r;.r out geom;way(r.r)[tunnel][tunnel!=no];out ids;node(r.r)[name];out tags;(node(around:3000,$la,$lo)[railway=subway_entrance];);out skel;"
        val t = make(JSONObject(Overpass.query(ask, 45000)).getJSONArray("elements")); f?.let { runCatching { it.parentFile?.mkdirs(); it.writeText(t) } }; return t }

    private fun dist(a: P, b: P) = hypot((a.lo - b.lo) * cos((a.la + b.la) / 2 * PI / 180) * 111320, (a.la - b.la) * 110540)
    /** Metres from [p] to the piece a-b and how far along it. */
    private fun off(p: P, a: P, b: P, o: DoubleArray) { val k = cos(p.la * PI / 180) * 111320; val ax = (a.lo - p.lo) * k; val ay = (a.la - p.la) * 110540; val dx = (b.lo - p.lo) * k - ax; val dy = (b.la - p.la) * 110540 - ay; val q = dx * dx + dy * dy; val t = if (q == 0.0) 0.0 else (-(ax * dx + ay * dy) / q).coerceIn(0.0, 1.0); o[0] = hypot(ax + dx * t, ay + dy * t); o[1] = t }

    fun make(all: JSONArray): String {
        val under = HashSet<Long>(); val names = HashMap<Long, String>(); val doors = ArrayList<P>(); val rel = ArrayList<JSONObject>()
        for (i in 0 until all.length()) { val e = all.getJSONObject(i); when (e.optString("type")) { "way" -> under += e.getLong("id"); "relation" -> rel += e; "node" -> if (e.has("lat")) doors += P(e.getDouble("lat"), e.getDouble("lon")) else e.optJSONObject("tags")?.let { t -> names[e.getLong("id")] = clean(t.optString("name")) } } }
        class Line(val kind: String, val ref: String, val color: String, val stops: List<Pair<String, Double>>, val p: List<P>, val under: List<DoubleArray>)
        val best = LinkedHashMap<String, Line>()
        for (r in rel) { val t = r.optJSONObject("tags") ?: continue; val ms = r.optJSONArray("members") ?: continue; val route = t.optString("route"); val ws = ArrayList<Piece>(); val st = ArrayList<Pair<String, P>>()
            for (i in 0 until ms.length()) { val m = ms.getJSONObject(i); val role = m.optString("role"); when (m.optString("type")) {
                "way" -> if (role in WAYS) m.optJSONArray("geometry")?.let { g -> val l = ArrayList<P>(g.length()); for (j in 0 until g.length()) g.optJSONObject(j)?.let { l += P(it.getDouble("lat"), it.getDouble("lon")) }; if (l.size > 1) ws += Piece(m.getLong("ref"), l) }
                "node" -> if (role != "platform" && m.has("lat")) st += (names[m.getLong("ref")] ?: "") to P(m.getDouble("lat"), m.getDouble("lon")) } }
            if (ws.isEmpty() || st.size < 2) continue
            val name = t.optString("name"); val ref = clean(t.optString("ref").ifBlank { name.substringBefore(':').substringBefore('(') }).take(18); val color = t.optString("colour").trimStart('#').uppercase().let { if (it.length == 3) "" + it[0] + it[0] + it[1] + it[1] + it[2] + it[2] else it }.takeIf { c -> c.length == 6 && c.all { it in "0123456789ABCDEF" } } ?: COLORS[StreetShapes.mix(ref.hashCode(), 5) % COLORS.size]
            val kind = when (route) { "tram" -> "tram"; "funicular" -> "funicular"; else -> "metro" }; val key = "$kind|$ref"
            if ((best[key]?.stops?.size ?: 0) >= st.size) continue
            val l = track(join(ws), st, if (kind == "tram") .8 else 2.5, under) ?: continue; if (l.first.size < 2 || l.first.size <= (best[key]?.stops?.size ?: 0)) continue
            best[key] = Line(kind, ref, color, l.first, l.second, l.third) }
        val o = StringBuilder(); if (doors.isNotEmpty()) o.append("E\t").append(pack(doors)).append('\n')
        for (l in best.values) o.append(l.kind).append('\t').append(l.ref).append('\t').append(l.stops.first().first).append(" – ").append(l.stops.last().first).append('\t').append(l.color).append('\t').append(l.stops.joinToString(";") { "${it.second.toInt()},${it.first}" }).append('\t').append(pack(l.p)).append('\t').append(l.under.filter { it[1] - it[0] > 30 }.joinToString(",") { "${max(0.0, it[0]).toInt()}-${it[1].toInt()}" }).append('\n')
        return o.toString() }
    private val WAYS = setOf("", "route", "forward", "backward"); private val COLORS = arrayOf("D7263D", "1F5FAE", "F28C28", "2E8B57", "8E44AD", "00A8E1", "9A6A3A")
    private fun clean(s: String) = s.replace(Regex("[|;,\\t\\n]"), " ").replace(Regex("\\s+(Underground Station|Station|station|Métro)$"), "").replace(Regex("\\s+"), " ").trim(' ', '-').take(40)

    /** The pieces of a route end to end, each point with the piece it ends. A gap over 700 m is left out. */
    private fun join(ws: List<Piece>): List<Pair<P, Long>> { val o = ArrayList<Pair<P, Long>>(); ws[0].p.mapTo(o) { it to ws[0].id }
        if (ws.size > 1) { val n = ws[1].p; if (min(dist(o[0].first, n[0]), dist(o[0].first, n.last())) < min(dist(o.last().first, n[0]), dist(o.last().first, n.last()))) o.reverse() }
        for (k in 1 until ws.size) { val e = o.last().first; var p = ws[k].p; if (dist(e, p.last()) < dist(e, p[0])) p = p.asReversed(); val g = dist(e, p[0]); if (g > 700) continue; for (i in (if (g < 1) 1 else 0) until p.size) o += p[i] to ws[k].id }
        return o }

    /** Cut to the first and the last stop: the stops as metres along it, its points, its tunnels. */
    private fun track(path: List<Pair<P, Long>>, st: List<Pair<String, P>>, tol: Double, under: Set<Long>): Triple<List<Pair<String, Double>>, List<P>, List<DoubleArray>>? { val n = path.size; if (n < 2) return null; val cum = DoubleArray(n); for (i in 1 until n) cum[i] = cum[i - 1] + dist(path[i - 1].first, path[i].first)
        val at = ArrayList<Pair<String, Double>>(); var low = 0.0; val q = DoubleArray(2)
        for ((name, p) in st) { if (name.isEmpty()) continue; var bd = 1e9; var bs = 0.0; for (i in 0 until n - 1) { val s1 = cum[i + 1]; if (s1 < low - 30) continue; off(p, path[i].first, path[i + 1].first, q); val s = cum[i] + q[1] * (s1 - cum[i]); if (q[0] < 160 && s > low - 30 && q[0] < bd - 5) { bd = q[0]; bs = s } }; if (bd < 160 && (at.isEmpty() || bs > at.last().second + 60)) { at += name to bs; low = bs } }
        if (at.size < 2) return null; val a = at.first().second; val b = at.last().second
        fun spot(s: Double): P { for (i in 0 until n - 1) if (cum[i + 1] >= s) { val t = (s - cum[i]) / max(1e-6, cum[i + 1] - cum[i]); val u = path[i].first; val v = path[i + 1].first; return P(u.la + (v.la - u.la) * t, u.lo + (v.lo - u.lo) * t) }; return path.last().first }
        val cut = ArrayList<P>(); cut += spot(a); for (i in 0 until n) if (cum[i] > a && cum[i] < b) cut += path[i].first; cut += spot(b)
        val tun = ArrayList<DoubleArray>(); for (i in 0 until n - 1) if (path[i + 1].second in under && cum[i + 1] > a && cum[i] < b) { val f = max(a, cum[i]) - a; val t = min(b, cum[i + 1]) - a; if (tun.isNotEmpty() && f - tun.last()[1] < 60) tun.last()[1] = t else tun += doubleArrayOf(f, t) }
        return Triple(at.map { it.first to it.second - a }, thin(cut, tol), tun) }

    /** Fewer points, none of those left out further than [tol] metres from the line. */
    private fun thin(p: List<P>, tol: Double): List<P> { val keep = BooleanArray(p.size); keep[0] = true; keep[p.size - 1] = true; val st = ArrayDeque<IntArray>(); st += intArrayOf(0, p.size - 1); val q = DoubleArray(2)
        while (st.isNotEmpty()) { val (a, b) = st.removeLast(); var w = 0.0; var at = 0; for (i in a + 1 until b) { off(p[i], p[a], p[b], q); if (q[0] > w) { w = q[0]; at = i } }; if (w > tol) { keep[at] = true; st += intArrayOf(a, at); st += intArrayOf(at, b) } }
        return p.filterIndexed { i, _ -> keep[i] } }
    private fun pack(p: List<P>): String { val o = StringBuilder(); var la = 0L; var lo = 0L; fun put(d: Long) { var v = if (d < 0) (d shl 1).inv() else d shl 1; while (v >= 32) { o.append(((32L or (v and 31)) + 63).toInt().toChar()); v = v shr 5 }; o.append((v + 63).toInt().toChar()) }
        for (q in p) { val a = Math.round(q.la * 1e6); val b = Math.round(q.lo * 1e6); put(a - la); put(b - lo); la = a; lo = b }; return o.toString() }
}
