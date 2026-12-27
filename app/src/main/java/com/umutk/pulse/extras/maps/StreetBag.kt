package com.umutk.pulse.extras.maps

import org.json.JSONObject

/** What the things in the bag are good for: something to eat or drink, something to put on (and take off again), or just a thing one has. */
internal class StreetBag(private val sp: android.content.SharedPreferences) {
    enum class Use { FOOD, DRINK, WEAR, THING }

    /** Of each thing by its name: the kind of goods and its colour, as they were when it was bought. */
    private val kinds = HashMap<String, Pair<String, Int>>().apply { for (l in (sp.getString("sg_kinds", "") ?: "").split('\n')) { val p = l.split('\t'); if (p.size > 2) put(p[0], p[1] to (p[2].toIntOrNull() ?: -1)) } }
    fun note(name: String, sort: String, c: Int) { if (sort.isEmpty()) return; if (kinds.size > 400) kinds.clear(); kinds[name] = sort to c; sp.edit().putString("sg_kinds", kinds.entries.joinToString("\n") { it.key.replace('\t', ' ').replace('\n', ' ') + "\t" + it.value.first + "\t" + it.value.second }).apply() }
    fun sort(name: String): String = kinds[name]?.first ?: StreetMarket.stock.entries.firstOrNull { e -> !e.key.startsWith("*") && e.value.any { it.name == name } }?.key ?: StreetPrices.idOf(name)
    private fun colour(name: String): Int = (kinds[name]?.second ?: -1).takeIf { it >= 0 } ?: StreetUse.item(name)?.c?.takeIf { it >= 0 } ?: CLOTH[(name.hashCode() and 0x7fffffff) % CLOTH.size]

    fun use(name: String): Use { val s = sort(name); return if (StreetTake.eaten(s)) Use.FOOD else if (StreetTake.drunk(s)) Use.DRINK else if (slot(s).isNotEmpty()) Use.WEAR else Use.THING }

    /** What is put on from the bag, by the place on the body: its name and the clothes as they were before it. */
    private val on = LinkedHashMap<String, Pair<String, String>>().apply { runCatching { val o = JSONObject(sp.getString("sg_worn", "{}") ?: "{}"); for (k in o.keys()) o.getJSONObject(k).let { put(k, it.getString("n") to it.getString("w")) } } }
    private fun keep() = sp.edit().putString("sg_worn", JSONObject().apply { for ((k, v) in on) put(k, JSONObject().put("n", v.first).put("w", v.second)) }.toString()).apply()
    fun worn(name: String) = on.values.any { it.first == name }

    /** Puts [name] on, or takes it off again; the clothes that come of it, null when it cannot be worn by this body. */
    fun wear(w: SWear, name: String): SWear? { val s = sort(name); val k = slot(s); if (k.isEmpty()) return null; val had = on[k]
        if (had?.first == name) { on.remove(k); keep(); return off(w, SWear.read(had.second), k, s in WHOLE) }
        val o = StreetBuy.worn(w, s, StreetMarket.Item(0, name, "", 1f, 1f, colour(name))) ?: return null
        on[k] = name to (had?.second ?: w.text()); if (s in WHOLE) on.remove("low"); keep(); return o }

    private fun off(w: SWear, q: SWear, k: String, whole: Boolean): SWear { val d = w.doll; val e = q.doll
        if (d != null && e != null) return w.copy(doll = when (k) { "up" -> d.copy(top = e.top, over = e.over, low = if (whole) e.low else d.low); "low" -> d.copy(low = e.low); "feet" -> d.copy(shoe = e.shoe); else -> d.copy(acc = e.acc) })
        return when (k) { "up" -> w.copy(cut = q.cut, top = q.top).let { if (whole) it.copy(low = q.low, legs = q.legs) else it }; "low" -> w.copy(low = q.low, legs = q.legs); "feet" -> w.copy(shoe = q.shoe, boots = q.boots); "head" -> w.copy(hat = q.hat); "eyes" -> w.copy(glass = q.glass); "bag" -> w.copy(bag = q.bag); else -> w.copy(gem = q.gem) } }

    private fun slot(s: String) = when (s) { "shirt", "fold", "suit", "coat", "dress", "gown", "gown2" -> "up"; "jean", "foldb" -> "low"; "shoe", "sneak", "heel", "boot", "slip" -> "feet"; "hat", "headset" -> "head"; "glasses" -> "eyes"; "handbag", "purse", "schoolbag", "pack" -> "bag"; "scarf", "watch", "belt" -> "neck"; else -> "" }
    private companion object { val WHOLE = setOf("suit", "dress", "gown", "gown2"); val CLOTH = intArrayOf(0x2F4A6E, 0x8A2F35, 0x3C5A44, 0x25272C, 0xC9B68F, 0x6B4A7A, 0xD8D4CB, 0xB5652E) }
}
