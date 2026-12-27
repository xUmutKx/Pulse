package com.umutk.pulse.extras.maps

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** What the map knows of how a place really looks: the colour of a house and of its roof, what it is made of, the towers and set-backs it is put together from, and what a road is paved with. */
internal object StreetTrue {
    private val NAMES = mapOf("white" to 0xEDEBE6, "black" to 0x2A2B2E, "gray" to 0x9A9A98, "grey" to 0x9A9A98, "lightgray" to 0xC9C9C6, "lightgrey" to 0xC9C9C6, "light_grey" to 0xC9C9C6, "darkgray" to 0x6A6B6C, "darkgrey" to 0x6A6B6C, "dark_grey" to 0x6A6B6C, "silver" to 0xBFC3C6, "beige" to 0xDCCFB0, "cream" to 0xEDE2C6, "ivory" to 0xEFE9D8, "yellow" to 0xE0BE62, "lightyellow" to 0xEBDDA6, "gold" to 0xC9A24A,
        "orange" to 0xCF8248, "red" to 0xA8483C, "darkred" to 0x7A2F2A, "maroon" to 0x6E302C, "brown" to 0x7E5B44, "lightbrown" to 0xA98A6A, "tan" to 0xC8AB82, "pink" to 0xDBA8A2, "salmon" to 0xD59A84, "peach" to 0xE6BE9C, "purple" to 0x7A5E86, "violet" to 0x8A749A, "blue" to 0x5E7FA2, "lightblue" to 0xA8C0D0, "darkblue" to 0x354A66, "navy" to 0x2E3E58, "turquoise" to 0x74AAA6, "teal" to 0x4A8482, "green" to 0x6E8E68, "lightgreen" to 0xAEC2A0, "darkgreen" to 0x44604A, "olive" to 0x85835A, "wheat" to 0xDCC79C, "sand" to 0xD6C296, "linen" to 0xEAE0D0, "terracotta" to 0xB4694C)
    private val WALLS = mapOf("brick" to 0xA2614C, "bricks" to 0xA2614C, "stone" to 0xC2B69F, "limestone" to 0xD3C7AC, "sandstone" to 0xCDB38A, "marble" to 0xE2DED5, "granite" to 0x8E8986, "concrete" to 0xB4B1AA, "cement_block" to 0xAAA7A0, "wood" to 0x8A694E, "timber_framing" to 0xDDD2BC, "metal" to 0xA6ACB0, "steel" to 0x9EA5AA, "weathering_steel" to 0x8A5236, "copper" to 0x6FA08E, "adobe" to 0xC09A70, "mud" to 0xB08A62)
    private val ROOFS = mapOf("roof_tiles" to 0x9C5F48, "slate" to 0x565C64, "metal" to 0x8E969C, "metal_sheet" to 0x8E969C, "zinc" to 0x8A939A, "copper" to 0x72A492, "tar_paper" to 0x5E5C5A, "concrete" to 0x9C9A94, "glass" to 0x7E98A2, "grass" to 0x6C8A50, "thatch" to 0x8E7A52, "eternit" to 0x8C8B87, "asphalt" to 0x4E4E50, "asphalt_shingle" to 0x5C5854, "gravel" to 0xA19C92, "wood" to 0x7A6048, "stone" to 0x9A9284)

    /** A colour as it is written on the map, a name or a number; -1 for none. No wall is as loud as a paint chart: strong ones are drawn towards grey, and none is quite white or black. */
    fun colour(s: String): Int { val t = s.trim().lowercase().substringBefore(';').trim(); if (t.isEmpty()) return -1
        val c = NAMES[t.replace(' ', '_')] ?: NAMES[t.replace(" ", "").replace("_", "")] ?: run { val h = t.removePrefix("#"); if (!t.startsWith("#") || h.any { it !in "0123456789abcdef" }) return -1; when (h.length) { 6 -> h.toInt(16); 3 -> h.map { "$it$it" }.joinToString("").toInt(16); else -> return -1 } }
        val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255; val hi = max(r, max(g, b)); val lo = min(r, min(g, b)); val grey = (r * 3 + g * 6 + b) / 10; val k = if (hi - lo > 110) .34f else if (hi - lo > 70) .16f else 0f
        fun one(v: Int): Int { return (v + (grey - v) * k).toInt().coerceIn(26, 238) }
        return (one(r) shl 16) or (one(g) shl 8) or one(b) }
    /** Paint that has stood in the sun for years: the loud colours are drawn towards grey, the quiet ones stay as they are. */
    fun calm(c: Int): Int { val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255; val s = max(r, max(g, b)) - min(r, min(g, b)); if (s < 56) return c; val grey = (r * 3 + g * 6 + b) / 10 + 8; val k = ((s - 56) / 150f).coerceAtMost(.5f)
        fun one(v: Int): Int { return (v + (grey - v) * k).toInt().coerceIn(0, 255) }
        return (one(r) shl 16) or (one(g) shl 8) or one(b) }
    /** What a wall is painted with, or the colour of what it is made of; -1 where the map does not say. */
    fun wall(t: Map<String, String>): Int { if (t.isEmpty()) return -1; for (k in arrayOf("building:colour", "building:facade:colour", "facade:colour", "building:color", "colour")) t[k]?.let { val c = colour(it); if (c >= 0) return c }; return WALLS[t["building:material"] ?: t["building:facade:material"] ?: return -1] ?: -1 }
    fun roof(t: Map<String, String>): Int { if (t.isEmpty()) return -1; for (k in arrayOf("roof:colour", "building:roof:colour", "roof:color")) t[k]?.let { val c = colour(it); if (c >= 0) return c }; return ROOFS[t["roof:material"] ?: return -1] ?: -1 }

    /** What lies on a road: 1 asphalt, 2 slabs, 3 setts, 4 concrete, 5 bare earth and gravel; 0 where nobody wrote it down. */
    fun ground(s: String): Int = when (s) { "asphalt", "chipseal" -> 1; "paving_stones", "tiles", "bricks" -> 2; "sett", "cobblestone", "unhewn_cobblestone" -> 3; "concrete", "concrete:plates", "concrete:lanes" -> 4; "ground", "dirt", "earth", "unpaved", "gravel", "fine_gravel", "compacted", "sand", "pebblestone", "mud", "grass" -> 5; else -> 0 }
    fun tint(g: Int, stone: Boolean, or: Int): Int = when (g) { 2 -> if (stone) 0xAFA79B else or; 3 -> if (stone) 0x8B857C else or; 4 -> 0x8F8E8A; 5 -> 0x9A8464; else -> or }

    // ------------------------------------------------------------ houses put together from parts
    /** A part of a house that stands on the rest: its outline, from where to where, how it ends (0 flat, 1 a point, 2 a dome). */
    class Over(val p: FloatArray, val z0: Float, val z1: Float, val end: Int, val wall: Int, val roof: Int, val seed: Int) { val body = SBuilding(p, "", "", z1, 1, seed, emptyMap()) }
    fun metres(t: Map<String, String>, high: String, levels: String): Float? = t[high]?.removeSuffix("m")?.trim()?.replace(',', '.')?.toFloatOrNull() ?: t[levels]?.toFloatOrNull()?.let { it * 3.05f + (if (it > 0f) .5f else 0f) }
    fun over(p: FloatArray, t: Map<String, String>, seed: Int): Over? { val z1 = metres(t, "height", "building:levels") ?: return null; val z0 = metres(t, "min_height", "building:min_level") ?: 0f; if (z1 - z0 < .4f || z1 > 900f) return null
        return Over(p, z0, z1, when (t["roof:shape"]) { "pyramidal", "hipped", "cone" -> 1; "dome", "onion", "round" -> 2; else -> 0 }, wall(t), roof(t), seed) }

    /** The parts on top of a house: walls with windows, a ledge at their head, a roof. */
    fun raise(o: Over, m: SMesh, wall: Int, style: Int) { val p = o.p; val n = p.size / 2; val c = if (o.wall >= 0) o.wall else wall; val b = o.body; val r = sqrt(b.area); val tip = if (o.end == 0) 0f else min((o.z1 - o.z0) * .5f, r * .45f); val z1 = o.z1 - tip; val high = z1 - o.z0; val fl = max(1, (high / 3.05f + .3f).toInt()); val top = if (o.roof >= 0) o.roof else if (o.end > 0) 0x7C848A else 0x8C8A86
        for (i in 0 until n) { val j = (i + 1) % n; val x0 = p[i * 2]; val y0 = p[i * 2 + 1]; val x1 = p[j * 2]; val y1 = p[j * 2 + 1]; val l = hypot(x1 - x0, y1 - y0); if (l < .05f) continue; val cells = max(1, (l / 2.95f).toInt()); val u = (StreetShapes.mix(o.seed, i) % 90) * 12f
            if (high > 2.7f && l > 2.3f) { m.style = style; m.wall(x0, y0, x1, y1, o.z0, z1, c, K.FACADE, u, u + cells, 1f, 1f + fl); m.style = 255 } else m.wall(x0, y0, x1, y1, o.z0, z1, c, K.PLASTER)
            if (o.end == 1) m.quad(x0, y0, z1, x1, y1, z1, b.mx, b.my, o.z1, b.mx, b.my, o.z1, top, K.PLASTER) }
        when (o.end) { 0 -> m.fill(p, z1 + .02f, top, K.PLASTER); 2 -> m.ball(b.mx, b.my, z1, (b.x1 - b.x0) / 2, (b.y1 - b.y0) / 2, tip, top, K.PANEL, 14, 6, .5f) } }
}
