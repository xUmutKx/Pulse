package com.umutk.pulse.extras.maps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/**
 * A building's inside, as a doll's-house floor plan seen from above: rooms, walls, a lobby on some ground floors, furniture in a
 * few layouts and a few colour sets. Everything here is a formula on a hash of where the building stands and which floor is shown,
 * never a stored picture or a data file, so a few small building "kinds" and a handful of layouts and palettes combine into far
 * more than a hundred different insides, at no extra size in the app. The same address always opens on the same rooms again.
 */
object MapInterior {
    // "home" stands for most of a city's buildings; the others are rarer, same as in a real street
    private val KINDS = listOf("home", "home", "home", "home", "restaurant", "cafe", "shop", "hotel", "office")
    private val PALETTES = listOf(
        intArrayOf(0xB03A3A, 0x3A5A8A, 0x2F6B4A), intArrayOf(0xC98A3C, 0x4A4A8A, 0x6B8E5A),
        intArrayOf(0x8A3C6B, 0x3C6B8A, 0xC9A23C), intArrayOf(0x4A6B8A, 0xC96A3C, 0x3C8A6B),
        intArrayOf(0x6B4A8A, 0x8A6B3C, 0x3C8A4A),
    )

    private fun mix(a: Int, b: Int): Int { var h = a * 73856093 xor b * 19349663; h = h xor (h ushr 13); h *= 1274126177; return (h xor (h ushr 16)) and 0x7fffffff }
    private fun hashOf(lat: Double, lon: Double) = mix((lat * 5e4).toInt(), (lon * 5e4).toInt())
    private fun kindOf(hash: Int) = KINDS[(hash ushr 4) % KINDS.size]
    private fun kindName(k: String) = when (k) {
        "restaurant" -> tr("Restaurant", "Restoran"); "cafe" -> tr("Café", "Kafe"); "shop" -> tr("Shop", "Dükkan")
        "hotel" -> tr("Hotel", "Otel"); "office" -> tr("Office", "Ofis"); else -> tr("Home", "Ev")
    }

    /** How many floors this building's inside shows, and whether the ground floor is a lobby. */
    private fun plan(kind: String, hash: Int): Pair<Int, Boolean> {
        val base = when (kind) { "hotel" -> 3 + hash % 4; "office" -> 2 + hash % 3; "shop" -> 1; "restaurant", "cafe" -> 1 + hash % 2; else -> 1 + hash % 3 }
        val lobby = (kind == "hotel" || kind == "office") && hash % 5 != 0
        return base.coerceIn(1, 6) to lobby
    }

    private class Room(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val label: String)
    private class Item(val x: Float, val y: Float, val w: Float, val d: Float, val color: Int, val round: Boolean = false)
    private class Floor(val name: String, val rooms: List<Room>, val items: List<Item>, val walls: List<FloatArray>)

    /** One floor's rooms, walls and furniture, every number from [seed] so the same floor always looks the same again. */
    private fun floor(kind: String, lobby: Boolean, w: Float, d: Float, seed: Int): Floor {
        fun m(n: Int) = mix(seed, n)
        val palette = PALETTES[m(1) % PALETTES.size]
        val items = ArrayList<Item>(); val rooms = ArrayList<Room>()
        val walls = arrayListOf(floatArrayOf(0f, 0f, w, 0f), floatArrayOf(w, 0f, w, d), floatArrayOf(w, d, 0f, d), floatArrayOf(0f, d, 0f, 0f))
        if (lobby) {
            rooms += Room(0f, 0f, w, d, tr("Lobby", "Lobi"))
            items += Item(w * .16f, d * .45f, w * .24f, d * .16f, 0x8A5A32)
            items += Item(w * .55f, d * .78f, w * .34f, d * .2f, palette[0])
            items += Item(w * .55f, d * .55f, w * .12f, d * .12f, 0x4A4A4A)
            for (i in 0 until 3) items += Item(w * (.62f + i * .11f), d * .14f, w * .07f, d * .07f, 0x2F6B4A, round = true)
            return Floor(tr("Lobby", "Lobi"), rooms, items, walls)
        }
        when (kind) {
            "restaurant", "cafe" -> {
                rooms += Room(0f, d * .78f, w, d, tr("Kitchen", "Mutfak")); walls += floatArrayOf(0f, d * .78f, w, d * .78f)
                items += Item(w * .5f, d * .9f, w * .86f, d * .14f, 0xB8B4A8)
                when (m(2) % 3) {
                    0 -> for (iy in 0 until 3) for (ix in 0 until 3) {
                        val cx = w * (.15f + ix * .35f); val cy = d * (.13f + iy * .19f)
                        items += Item(cx, cy, w * .1f, d * .09f, palette[1], round = true)
                        items += Item(cx - w * .07f, cy, w * .035f, d * .035f, palette[2], round = true); items += Item(cx + w * .07f, cy, w * .035f, d * .035f, palette[2], round = true)
                    }
                    1 -> { items += Item(w * .12f, d * .42f, w * .1f, d * .58f, 0x6A4A2E); for (i in 0 until 5) items += Item(w * .24f, d * (.12f + i * .11f), w * .1f, d * .07f, palette[1], round = true) }
                    else -> for (i in 0 until 4) { val cy = d * (.12f + i * .15f); items += Item(w * .2f, cy, w * .32f, d * .1f, palette[0]); items += Item(w * .65f, cy, w * .25f, d * .1f, palette[0]) }
                }
            }
            "shop" -> { items += Item(w * .5f, d * .1f, w * .9f, d * .08f, 0x4A4A4A); for (r in 0 until 2 + m(3) % 2) items += Item(w * .5f, d * (.34f + r * .18f), w * .84f, d * .06f, palette[r % palette.size]) }
            "office" -> if (m(4) % 2 == 0) { for (iy in 0 until 3) for (ix in 0 until 3) items += Item(w * (.18f + ix * .3f), d * (.2f + iy * .3f), w * .16f, d * .12f, palette[0]) }
            else { for (i in 0 until 3) { val x0 = w * i / 3; val x1 = w * (i + 1) / 3; rooms += Room(x0, 0f, x1, d, tr("Office", "Oda")); items += Item((x0 + x1) / 2, d * .5f, (x1 - x0) * .5f, d * .14f, palette[1]); if (i > 0) walls += floatArrayOf(x0, 0f, x0, d) } }
            "hotel" -> { val n = 3 + m(5) % 2; for (i in 0 until n) { val x0 = w * i / n; val x1 = w * (i + 1) / n; rooms += Room(x0, 0f, x1, d, tr("Room", "Oda")); items += Item((x0 + x1) / 2, d * .6f, (x1 - x0) * .5f, d * .3f, palette[0]); if (i > 0) walls += floatArrayOf(x0, 0f, x0, d) } }
            else -> when (m(6) % 3) {   // home: a living room, a bedroom and a kitchen corner, arranged a few different ways
                0 -> {
                    rooms += Room(0f, 0f, w * .6f, d, tr("Living room", "Oturma odası")); rooms += Room(w * .6f, 0f, w, d * .5f, tr("Bedroom", "Yatak odası")); rooms += Room(w * .6f, d * .5f, w, d, tr("Kitchen", "Mutfak"))
                    walls += floatArrayOf(w * .6f, 0f, w * .6f, d); walls += floatArrayOf(w * .6f, d * .5f, w, d * .5f)
                    items += Item(w * .25f, d * .65f, w * .35f, d * .18f, palette[0]); items += Item(w * .8f, d * .2f, w * .3f, d * .3f, palette[1]); items += Item(w * .8f, d * .75f, w * .3f, d * .3f, 0xB8B4A8)
                }
                1 -> {
                    rooms += Room(0f, 0f, w, d * .55f, tr("Living room", "Oturma odası")); rooms += Room(0f, d * .55f, w * .5f, d, tr("Bedroom", "Yatak odası")); rooms += Room(w * .5f, d * .55f, w, d, tr("Kitchen", "Mutfak"))
                    walls += floatArrayOf(0f, d * .55f, w, d * .55f); walls += floatArrayOf(w * .5f, d * .55f, w * .5f, d)
                    items += Item(w * .5f, d * .25f, w * .5f, d * .22f, palette[0]); items += Item(w * .25f, d * .78f, w * .35f, d * .3f, palette[1]); items += Item(w * .75f, d * .78f, w * .35f, d * .3f, 0xB8B4A8)
                }
                else -> {
                    rooms += Room(0f, 0f, w, d, tr("Studio", "Stüdyo"))
                    items += Item(w * .22f, d * .3f, w * .3f, d * .2f, palette[0]); items += Item(w * .75f, d * .25f, w * .35f, d * .3f, palette[1]); items += Item(w * .78f, d * .78f, w * .3f, d * .3f, 0xB8B4A8)
                }
            }
        }
        return Floor(kindName(kind), rooms, items, walls)
    }

    private fun col(c: Int) = Color((0xFF000000.toInt()) or c)

    @Composable
    fun View(at: Pair<Double, Double>, close: () -> Unit) {
        val hash = remember(at) { hashOf(at.first, at.second) }
        val kind = remember(at) { kindOf(hash) }
        val (nFloors, lobby) = remember(at) { plan(kind, hash) }
        val w = 11f + hash % 9; val d = 8f + (hash / 7) % 7
        val floors = remember(at) { (0 until nFloors).map { i -> floor(kind, lobby && i == 0, w, d, mix(hash, i + 50)) } }
        var level by remember(at) { mutableStateOf(nFloors - 1) }
        var zoom by remember(at) { mutableStateOf(1f) }; var ox by remember(at) { mutableStateOf(0f) }; var oy by remember(at) { mutableStateOf(0f) }
        Box(Modifier.fillMaxSize().background(Color(0xFF17171A))) {
            Canvas(Modifier.fillMaxSize().pointerInput(at) {
                detectTransformGestures { _, pan, z, _ -> zoom = (zoom * z).coerceIn(.6f, 4f); ox += pan.x; oy += pan.y }
            }) {
                val f = floors[level]
                val pad = 48f; val s = minOf((size.width - pad * 2) / w, (size.height - pad * 2) / d) * zoom
                translate(ox + (size.width - w * s) / 2f, oy + (size.height - d * s) / 2f) {
                    drawRect(Color(0xFFEDE7DA), Offset.Zero, Size(w * s, d * s))
                    f.items.forEach { it2 -> if (it2.round) drawCircle(col(it2.color), it2.w * s / 2, Offset(it2.x * s, it2.y * s)) else drawRect(col(it2.color), Offset((it2.x - it2.w / 2) * s, (it2.y - it2.d / 2) * s), Size(it2.w * s, it2.d * s)) }
                    f.walls.forEach { wl -> drawLine(Color(0xFF2B2B2E), Offset(wl[0] * s, wl[1] * s), Offset(wl[2] * s, wl[3] * s), strokeWidth = 7f) }
                }
            }
            Row(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xE6000000)).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 18.dp) }
                Text(kindName(kind) + "  ·  " + floors[level].name, color = Color.White, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xB3000000)).padding(horizontal = 12.dp, vertical = 8.dp))
            }
            if (nFloors > 1) Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 30.dp).fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xCC000000)).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in nFloors - 1 downTo 0) {
                        val label = if (lobby && i == 0) tr("L", "L") else "${i + (if (lobby) 0 else 1)}"
                        Text(label, color = if (level == i) Color.Black else Color.White, fontSize = 13.sp,
                            modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (level == i) Color.White else Color.Transparent).clickable { level = i }.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
        }
    }
}
