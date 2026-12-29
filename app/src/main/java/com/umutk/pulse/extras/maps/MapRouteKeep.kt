package com.umutk.pulse.extras.maps

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The ways found last, kept on the phone: asked for again with no connection they are there as they were, and a navigation the phone closed Maps under goes on
 * where it was. Only on the phone; the way being followed is forgotten when it ends.
 */
internal object RouteKeep {
    @Volatile private var dir: File? = null
    private fun dir(c: Context) = dir ?: File(c.filesDir, "maps/ways").also { it.mkdirs(); dir = it }
    @Volatile private var app: Context? = null
    fun open(c: Context) { app = c.applicationContext; dir(c) }
    fun online(): Boolean = app?.let { online(it) } ?: true

    private fun pts(l: List<DoubleArray>) = JSONArray().also { a -> l.forEach { a.put(Math.round(it[0] * 1e6)); a.put(Math.round(it[1] * 1e6)) } }
    private fun pts(a: JSONArray?) = (0 until (a?.length() ?: 0) / 2).map { doubleArrayOf(a!!.getLong(it * 2) / 1e6, a.getLong(it * 2 + 1) / 1e6) }
    private fun steps(l: List<RouteStep>) = JSONArray().also { a -> l.forEach { s -> a.put(JSONObject().put("t", s.text).put("a", s.lat).put("o", s.lon).put("k", s.type).put("m", s.modifier).put("i", s.idx).put("v", s.voice).put("l", s.leg).put("n", s.kind).put("x", s.exit)) } }
    private fun steps(a: JSONArray?) = (0 until (a?.length() ?: 0)).map { a!!.getJSONObject(it).let { s -> RouteStep(s.getString("t"), s.getDouble("a"), s.getDouble("o"), s.getString("k"), s.getString("m"), s.getInt("i"), s.getString("v"), s.getInt("l")).also { r -> r.kind = s.optInt("n", -1); r.exit = s.optString("x") } } }

    fun json(r: Route): JSONObject = JSONObject().put("c", pts(r.coords)).put("m", r.meters).put("s", r.seconds).put("st", steps(r.steps)).put("p", r.profile).put("toll", r.toll).put("u", r.usual).put("via", r.via)
        .put("le", r.leaves).put("ar", r.arrives).put("z", r.zone.id).put("ab", r.about).put("legs", JSONArray().also { a -> r.legs.forEach { l ->
            a.put(JSONObject().put("k", l.mode).put("c", pts(l.coords)).put("n", l.line).put("f", l.from).put("t", l.to).put("s", l.seconds).put("col", l.color).put("d", l.dep).put("a", l.arr).put("h", l.headsign).put("q", l.stops)
                .put("sp", JSONArray().also { p -> l.stopPts.forEach { p.put(it.first); p.put(it.second); p.put(it.third) } }).put("w", steps(l.walk)).put("ag", l.agency)) } })
    fun route(o: JSONObject): Route { val lg = o.getJSONArray("legs")
        val legs = (0 until lg.length()).map { lg.getJSONObject(it) }.map { l -> val p = l.getJSONArray("sp")
            Leg(l.getString("k"), pts(l.getJSONArray("c")), l.getString("n"), l.getString("f"), l.getString("t"), l.getDouble("s"), l.getString("col"), l.getString("d"), l.getString("a"), l.getString("h"), l.getInt("q"),
                (0 until p.length() / 3).map { Triple(p.getString(it * 3), p.getDouble(it * 3 + 1), p.getDouble(it * 3 + 2)) }, steps(l.optJSONArray("w"))).also { it.agency = l.optString("ag") } }
        return Route(pts(o.getJSONArray("c")), o.getDouble("m"), o.getDouble("s"), steps(o.getJSONArray("st")), o.getString("p"), legs, emptyList(), o.optString("toll"), o.optDouble("u", 0.0), o.optString("via"))
            .also { it.leaves = o.optLong("le"); it.arrives = o.optLong("ar"); it.zone = java.util.TimeZone.getTimeZone(o.optString("z")); it.about = o.optBoolean("ab") } }

    private fun via(t: Trip) = t.via.joinToString(";") { "%.4f,%.4f".format(java.util.Locale.US, it.lat, it.lon) }
    /** Keeps [r]; the twenty newest stay. */
    fun put(t: Trip, way: String, r: Route) { val d = dir ?: return
        runCatching { val to = "%.4f,%.4f".format(java.util.Locale.US, t.to.lat, t.to.lon); val f = File(d, "w" + Integer.toHexString("$way|$to|${via(t)}|${Math.round(t.from.first * 300)}|${Math.round(t.from.second * 300)}".hashCode()))
            Kept.write(f, JSONObject().put("way", way).put("to", to).put("via", via(t)).put("a", t.from.first).put("o", t.from.second).put("r", json(r)).toString())
            d.listFiles { x -> x.name.startsWith("w") && !x.name.endsWith(".tmp") }?.sortedByDescending { it.lastModified() }?.drop(20)?.forEach { it.delete() } } }
    /** The way kept for the same place from about here. */
    fun find(t: Trip, way: String): Route? { val d = dir ?: return null; val to = "%.4f,%.4f".format(java.util.Locale.US, t.to.lat, t.to.lon)
        return d.listFiles { x -> x.name.startsWith("w") && !x.name.endsWith(".tmp") }?.sortedByDescending { it.lastModified() }?.firstNotNullOfOrNull { f -> runCatching { val o = JSONObject(Kept.read(f)!!)
            if (o.getString("way") == way && o.getString("to") == to && o.getString("via") == via(t) && MapNav.meters(o.getDouble("a"), o.getDouble("o"), t.from.first, t.from.second) < 700) route(o.getJSONObject("r")) else null }.getOrNull() } }

    // ---- the way being followed
    class Going(val r: Route, val to: Place, val step: Int)
    fun going(c: Context, r: Route, to: Place) { runCatching { Kept.write(File(dir(c), "now"), JSONObject().put("n", to.name).put("d", to.detail).put("a", to.lat).put("o", to.lon).put("at", System.currentTimeMillis()).put("r", json(r)).toString()) } }
    /** The way that was being followed when Maps was closed under it, half an hour ago at the most since it was last seen. */
    fun left(c: Context): Going? = runCatching { val f = File(dir(c), "now"); if (!f.isFile || System.currentTimeMillis() - maxOf(f.lastModified(), c.getSharedPreferences("maps", 0).getLong("going_seen", 0L)) > 1_800_000L) return@runCatching null
        val o = JSONObject(Kept.read(f)!!); Going(route(o.getJSONObject("r")), Place(o.getString("n"), o.getString("d"), o.getDouble("a"), o.getDouble("o")), 0) }.getOrNull()
    fun over(c: Context) { runCatching { File(dir(c), "now").delete() } }

    fun online(c: Context): Boolean = runCatching { val cm = c.getSystemService(android.net.ConnectivityManager::class.java); cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true }.getOrDefault(true)
}
