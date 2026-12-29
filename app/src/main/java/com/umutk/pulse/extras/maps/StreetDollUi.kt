package com.umutk.pulse.extras.maps

import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.umutk.pulse.tr

/** What the mirror shows for the modelled people: whole outfits, face, hair, what is worn with them, above and below. Each is a picture of the player with it on. */
internal object StreetDollUi {
    val CLOTHS = intArrayOf(0x0D0B0F, 0x2A2C30, 0x6E7478, 0xC9C1AE, 0xF7F6F3, 0x6D0F24, 0xB03030, 0xE07A9C, 0xF59CC4, 0xC9B3E8, 0x7A4A94, 0x23304A, 0x2F5D9E, 0x7D9CC4, 0x3F8F8A, 0x2E7A4A, 0x5D6148, 0xE0A030, 0xC8742E, 0x7C4C2A, 0x4B3427)
    val HAIR = intArrayOf(0x120E12, 0x2C1A16, 0x4A2F22, 0x6B4230, 0x8C4A2C, 0xA9672F, 0xD9A860, 0xE9E2DC, 0x8E8A86, 0x8A1420, 0xB3202E, 0xF2A3C7, 0xC9B3F5, 0x6A3FA0, 0x36C9FF, 0x2E6A9A, 0x2E7A5A)
    val SKIN = intArrayOf(0xECCABB, 0xE3B7A1, 0xE2B094, 0xC88D6B, 0x9A6242, 0x6C4029, 0x432619); val EYES = intArrayOf(0x3B2417, 0x6B4A2A, 0x8A5A2C, 0x6F7A44, 0x5C8F5A, 0x7F9AA6, 0x4D86C4, 0x46D0E8, 0x9A86D0, 0xB3202E)
    val LIPS = intArrayOf(-1, 0xC98474, 0xB06A62, 0xD8707A, 0xE07A9C, 0xC43A4E, 0x8C1226, 0x5C0D1C, 0x6A3A6A, 0x120A0E); val SHADS = intArrayOf(-1, 0xD79A7C, 0x5A3426, 0xE88FB4, 0x6A4A8A, 0x1B3A6A, 0x7FB4E6, 0x3A0A18, 0x1D0F18)

    /** The page [tab]: [shots] puts up pictures to choose from, [dots] colours, [full] a whole row, [group] measures that fold open by their part; [re] is told the new look. */
    fun LazyGridScope.page(tab: Int, d: SDoll, pose: (SDoll) -> SPose, shots: (String, Int, Int, Float, (Int) -> Unit, (Int) -> SPose) -> Unit, full: (String, @Composable () -> Unit) -> Unit, group: (LazyGridScope, Array<StreetBody.Page>, List<Float>, (List<Float>) -> Unit) -> Unit, dots: @Composable (Int, Int, (Int) -> Unit, (Int) -> Int) -> Unit, re: (SDoll) -> Unit) {
        val calm = d.copy(acc = 0, over = SCloth())
        fun some(k: String, l: List<SDoll>, shape: Float, now: Int, of: (SDoll) -> SPose = pose) = shots(k, l.size, now, shape, { re(l[it]) }) { of(l[it]) }
        fun colours(k: String, a: IntArray, now: Int, to: (Int) -> SDoll) = full(k) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { dots(a.size, a.indexOf(now), { re(to(a[it])) }) { a[it] }; if (a[0] >= 0 && k != "skin") Mix(now) { re(to(it)) } } }
        /** Which, in what colour, with what on it and in which second colour. */
        fun cloth(k: String, n: Int, none: Boolean, now: SCloth, shape: Float, bare: Boolean, pose1: (SDoll) -> SPose = pose, put: (SDoll, SCloth) -> SDoll) { val from = if (none) 0 else 1; val look = if (bare) calm else d
            shots(k, n + 1 - from, now.k - from, shape, { re(put(d, now.copy(k = it + from))) }) { pose1(put(look, now.copy(k = it + from))) }; if (now.k == 0) return
            colours(k + "c", CLOTHS, now.c) { put(d, now.copy(c = it)) }; if (k != "k" || now.k > 3) shots(k + "f", StreetDoll.FABS, now.fab, shape, { i -> re(put(d, now.copy(fab = if (now.fab == i) -1 else i))) }) { pose1(put(look, now.copy(fab = it))) }; shots(k + "p", StreetDoll.PATS, now.pat, shape, { i -> re(put(d, now.copy(pat = i, c2 = if (now.c2 == 0xFFFFFF && now.c == 0xF7F6F3) 0x0D0B0F else now.c2))) }) { pose1(put(look, now.copy(pat = it))) }; if (now.pat in 1..5) colours(k + "e", CLOTHS, now.c2) { put(d, now.copy(c2 = it)) } }
        when (tab) {
            1 -> { val l = if (d.man) StreetDoll.MEN else StreetDoll.SETS; val on = l.map { val o = it.second; d.copy(top = o.top, over = o.over, low = o.low, sock = o.sock, shoe = o.shoe, acc = o.acc, accC = o.accC) }; some("s", on, .66f, on.indexOf(d))
                val more = List(24) { val o = StreetDoll.chance(9000 + it * 11, !d.man, it % 3); d.copy(top = o.top, over = o.over, low = o.low, sock = o.sock, shoe = o.shoe, acc = o.acc, accC = o.accC) }; some("t", more, .66f, more.indexOf(d)) }
            2 -> { val l = (if (d.man) StreetDoll.MEN else StreetDoll.SETS).map { val o = it.second; d.copy(lip = o.lip, lipA = o.lipA, shad = o.shad, shadA = o.shadA, blush = o.blush, liner = o.liner, brow = o.brow, paint = o.paint, freckle = o.freckle, eye = o.eye) }; some("m", l, 1f, l.indexOf(d)) { pose(it.copy(acc = 0)) }
                colours("skin", SKIN, d.tone) { d.copy(tone = it) }; colours("eye", EYES, d.eye) { d.copy(eye = it) }
                colours("lip", LIPS, if (d.lipA < .05f) -1 else d.lip) { if (it < 0) d.copy(lipA = 0f) else d.copy(lip = it, lipA = max(d.lipA, .7f)) }; colours("shad", SHADS, if (d.shadA < .05f) -1 else d.shad) { if (it < 0) d.copy(shadA = 0f) else d.copy(shad = it, shadA = max(d.shadA, .5f)) }
                val q = listOf(d.copy(liner = if (d.liner > .5f) 0f else 1f), d.copy(paint = !d.paint), d.copy(freckle = if (d.freckle > 0f) 0f else .7f), d.copy(ink = !d.ink)); shots("q", q.size, -1, 1f, { re(q[it]) }) { if (it == 3) SPose(StreetSet.FIRST, SWear(doll = q[it].copy(acc = 0, over = SCloth())), 2) else pose(q[it].copy(acc = 0)) }
                some("face", List(24) { d.copy(form = StreetBody.face(it, d.form)) }, 1f, -1) { SPose(StreetSet.FIRST, SWear(doll = it.copy(acc = 0)), 1) }
                group(this, StreetBody.FACES, d.form) { re(d.copy(form = it)) } }
            3 -> { some("h", StreetDoll.HAIRS.indices.map { d.copy(hair = it) }, 1f, d.hair) { pose(it.copy(acc = it.acc and 0b11000.inv() and 0b101000000.inv())) }; colours("hc", HAIR, d.hairC) { d.copy(hairC = it, tipC = if (d.tipC == d.hairC) it else d.tipC, brow = if (it == 0xE9E2DC) 0x3A2C2A else StreetWorld.shade(it, .5f)) }
                some("tip", listOf(d.copy(tipC = d.hairC), if (d.tipC == d.hairC) d.copy(tipC = 0xB3202E) else d), 1f, if (d.tipC == d.hairC) 0 else 1) { SPose(StreetSet.FIRST, SWear(doll = it), 2) }; if (d.tipC != d.hairC) colours("tc", HAIR, d.tipC) { d.copy(tipC = it) } }
            4 -> { val l = StreetDoll.ACC.indices.filter { !d.man || it !in intArrayOf(0, 1, 2) }; shots("a", l.size, -1, 1f, { re(d.copy(acc = d.acc xor (1 shl l[it]))) }) { i -> val k = l[i]; SPose(StreetSet.FIRST, SWear(doll = d.copy(acc = d.acc xor (1 shl k))), when (k) { 6, 7, 8, 9 -> 1; 3 -> 8; else -> 2 }) }; if (d.acc and 0b101000000 != 0) colours("ac", CLOTHS, d.accC) { d.copy(accC = it) } }
            5 -> { cloth("u", StreetDoll.TOPS.size, true, d.top, .8f, true) { o, c -> o.copy(top = c) }; cloth("o", StreetDoll.OVERS.size, true, d.over, .8f, false) { o, c -> o.copy(over = c) } }
            else -> { cloth("l", StreetDoll.LOWS.size, true, d.low, .8f, false) { o, c -> o.copy(low = c) }; cloth("k", StreetDoll.SOCKS.size, true, d.sock, .8f, false) { o, c -> o.copy(sock = c) }; cloth("b", StreetDoll.SHOES.size, true, d.shoe, 1f, false, { SPose(StreetSet.FIRST, SWear(doll = it), 4) }) { o, c -> o.copy(shoe = c) } } } }
    /** Any colour at all: its hue, how strong it is, how light. It is put on when the finger leaves. */
    @Composable private fun Mix(now: Int, to: (Int) -> Unit) { val v = remember(now) { FloatArray(3).also { android.graphics.Color.colorToHSV(0xFF000000.toInt() or now, it) } }; var n by remember(now) { mutableIntStateOf(0) }; val done by rememberUpdatedState(to)
        fun c(h: Float, s: Float, l: Float) = Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, l)))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { for (j in 0..2) Canvas(Modifier.fillMaxWidth().height(24.dp).pointerInput(now, j) { awaitEachGesture { val f = awaitFirstDown(); fun at(x: Float) { v[j] = (x / size.width).coerceIn(0f, 1f) * (if (j == 0) 359.9f else 1f); n++ }
            // a finger that goes up or down scrolls the page instead
            val was = v[j]; at(f.position.x); var mine = false; while (true) { val e = awaitPointerEvent(); val q = e.changes.firstOrNull { it.id == f.id } ?: break; if (!q.pressed) { mine = true; break }; if (q.isConsumed) break; val dx = q.position.x - f.position.x; val dy = q.position.y - f.position.y; if (kotlin.math.abs(dx) > viewConfiguration.touchSlop && kotlin.math.abs(dx) > kotlin.math.abs(dy)) mine = true; if (mine) { q.consume(); at(q.position.x) } }
            if (mine) done(android.graphics.Color.HSVToColor(v) and 0xFFFFFF) else { v[j] = was; n++ } } }) { n; val r = CornerRadius(size.height / 2)
            drawRoundRect(Brush.horizontalGradient(if (j == 0) List(13) { c(it * 30f % 360f, 1f, 1f) } else if (j == 1) listOf(c(v[0], 0f, v[2].coerceAtLeast(.35f)), c(v[0], 1f, v[2].coerceAtLeast(.35f))) else listOf(Color.Black, c(v[0], v[1], 1f))), cornerRadius = r)
            val h = size.height / 2; val x = h + (size.width - 2 * h) * (if (j == 0) v[0] / 360f else v[j]); drawCircle(Color.White, h * .92f, Offset(x, h)); drawCircle(c(v[0], v[1], v[2]), h * .70f, Offset(x, h)) } } }
    private fun max(a: Float, b: Float) = if (a > b) a else b
}
