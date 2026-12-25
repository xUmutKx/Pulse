package com.umutk.pulse.extras.maps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSlider

/** The mirror: who the player is and what they wear, chosen from small drawings while the camera stands before them. */
internal object StreetCloset {
    private val line = Color(0x1FFFFFFF); private val on = Color(0xFF3D8BF0)

    @Composable fun BoxScope.Mirror(g: StreetPlay, set: StreetSet) {
        var w by remember { mutableStateOf(set.wear) }; var who by remember { mutableIntStateOf(set.who) }; var tab by remember { mutableIntStateOf(0) }
        fun put(n: SWear) { w = n; set.wear = n }
        fun be(i: Int) { who = i; set.who = i; put(SWear(StreetPeople.topOf(i).takeIf { it >= 0 } ?: w.top, StreetPeople.lowOf(i).takeIf { it >= 0 } ?: w.low, if (StreetPeople.topOf(i) >= 0) 0 else w.print, w.skin, w.hair, tall = w.tall, weight = w.weight, muscle = w.muscle)) }
        LaunchedEffect(tab, w.gem) { g.closet = if (tab in 1..3 && !(tab == 3 && w.gem in 6..8)) 2 else 1 }; DisposableEffect(Unit) { onDispose { set.keep() } }
        androidx.activity.compose.BackHandler { g.dressUp(false) }
        val wide = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
        Column((if (wide) Modifier.align(Alignment.CenterEnd).fillMaxHeight().statusBarsPadding().navigationBarsPadding().padding(10.dp).width(340.dp) else Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(10.dp).widthIn(max = 520.dp).fillMaxWidth().fillMaxHeight(.46f))
            .clip(RoundedCornerShape(26.dp)).background(Color(0xF2101214)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false) } }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (t in 0..5) Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (tab == t) Color.White else line).clickable { tab = t }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) { val c = if (tab == t) Color.Black else Color.White; when (t) { 0 -> PIcon("person", c, 21.dp); else -> MapGlyph(arrayOf("", "facelook", "hairdo", "hatlook", "shirt", "trousers")[t], c, 21.dp) } }
                Box(Modifier.size(38.dp).clip(CircleShape).background(line).clickable { val r = java.util.Random(); fun n(k: Int) = r.nextInt(k)
            val i = n(StreetPeople.SHOWN); val lady = StreetPeople.woman(i); who = i; set.who = i
                    put(SWear(SWear.TOPS[n(SWear.TOPS.size)], SWear.LOWS[n(SWear.LOWS.size)], if (n(3) == 0) n(8) else 0, SWear.SKINS[n(SWear.SKINS.size)], 0f, if (lady) n(SWear.CUTS) else intArrayOf(0, 1, 2, 3, 4, 6, 7, 8, 9, 11, 12, 13, 14, 17, 18, 19, 20, 21, 22)[n(19)], if (lady) intArrayOf(3, 4, 6, 9, 11, 13, 15, 16, 17)[n(9)] else intArrayOf(0, 1, 7, 8, 10, 13, 14)[n(7)], if (lady) 0 else n(4), if (n(3) == 0) n(SWear.HATS) else 0, if (n(3) == 0) n(SWear.GLASSES) else 0, if (n(2) == 0) n(SWear.BAGS) else 0, SWear.SHOES[1 + n(SWear.SHOES.size - 1)], SWear.EYES[1 + n(SWear.EYES.size - 1)], n(StreetShapes.PEOPLE), SWear.TONES[1 + n(10)], .94f + r.nextFloat() * .12f, if (lady) n(SWear.LEGS) else n(3) * 3, n(SWear.BOOTS), if (lady) n(4) else 0, if (lady) n(3) else 0, if (n(2) == 0) n(SWear.GEMS) else 0, r.nextFloat() * r.nextFloat() - .15f, r.nextFloat() * r.nextFloat())) }, contentAlignment = Alignment.Center) { PIcon("shuffle", Color.White, 19.dp) }
                Box(Modifier.size(38.dp).clip(CircleShape).background(on).clickable { g.dressUp(false) }, contentAlignment = Alignment.Center) { PIcon("check", Color.White, 20.dp) } }
            val skin = Color(0xFF000000 or shade(StreetPeople.skinOf(who), w.skin).toLong()); val hair = Color(0xFF000000 or (if (w.tone >= 0) w.tone else StreetPeople.hairOf(who)).toLong())
            fun own(k: Int, v: Int, i: Int = who) = if (v >= 0) v else StreetPeople.own(k, i)
            val hd = if (w.hairdo >= 0) w.hairdo else StreetPeople.hairdoOf(who); val bd = own(4, w.beard); val ht = own(1, w.hat); val gl = own(2, w.glass)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (tab) {
                    0 -> { Tiles(StreetPeople.SHOWN, who, { be(it) }) { i -> head(StreetPeople.hairdoOf(i), StreetPeople.own(4, i), StreetPeople.own(1, i), StreetPeople.own(2, i), Color(0xFF000000 or StreetPeople.hairOf(i).toLong()), Color(0xFF000000 or shade(StreetPeople.skinOf(i), w.skin).toLong()), i) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { PIcon("scale", Color.White, 20.dp); PSlider(w.tall, { put(w.copy(tall = it)) }, .86f..1.12f) { set.keep() } }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { MapGlyph("weight", Color.White, 20.dp); PSlider(w.weight, { put(w.copy(weight = it)) }, -.6f..1f) { set.keep() } }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { MapGlyph("muscle", Color.White, 20.dp); PSlider(w.muscle, { put(w.copy(muscle = it)) }, 0f..1f) { set.keep() } } }
                    1 -> { Tiles(StreetShapes.PEOPLE, if (w.face >= 0) w.face else who, { put(w.copy(face = it)) }) { i -> head(14, 0, 0, 0, hair, skin, i) }
                        Tiles(SWear.PAINTS, w.paint.coerceAtLeast(0), { put(w.copy(paint = it)) }) { i -> face(i, skin) }
                        Dots(SWear.EYES.size, SWear.EYES.indexOf(w.eyes), { put(w.copy(eyes = SWear.EYES[it])) }) { SWear.EYES[it] }
                        Dots(SWear.SKINS.size, SWear.SKINS.indices.minBy { kotlin.math.abs(SWear.SKINS[it] - w.skin) }, { put(w.copy(skin = SWear.SKINS[it])) }) { shade(StreetPeople.skinOf(who), SWear.SKINS[it]) } }
                    2 -> { val order = intArrayOf(0, 1, 7, 8, 10, 13, 2, 14, 3, 16, 17, 4, 15, 6, 9, 11, 5); Tiles(order.size, order.indexOf(hd), { put(w.copy(hairdo = order[it])) }) { i -> head(order[i], 0, 0, 0, hair, skin, if (order[i] in listOf(3, 4, 5, 6, 9, 11, 15, 16, 17)) 3 else 0) }
                        Dots(SWear.TONES.size, SWear.TONES.indexOf(w.tone), { put(w.copy(tone = SWear.TONES[it], hair = 0f)) }) { SWear.TONES[it] }
                        Tiles(SWear.BEARDS, bd, { put(w.copy(beard = it)) }) { i -> head(if (hd == 5) 0 else hd, i, 0, 0, hair, skin, 0) } }
                    3 -> { Tiles(SWear.HATS, ht, { put(w.copy(hat = it)) }) { i -> head(if (hd == 5) 0 else hd, 0, i, 0, hair, skin, who, Color(0xFF000000 or w.top.toLong())) }
                        Tiles(SWear.GLASSES, gl, { put(w.copy(glass = it)) }) { i -> head(hd, bd, 0, i, hair, skin, who) }
                        Tiles(SWear.GEMS, w.gem.coerceAtLeast(0), { put(w.copy(gem = it)) }) { i -> gem(i, skin) } }
                    4 -> { val top = Color(0xFF000000 or w.top.toLong()); Tiles(SWear.CUTS, own(0, w.cut), { put(w.copy(cut = it)) }) { i -> cloth(i, if (w.top == 0x1E2022) Color(0xFF3A3E44) else top) }
                        Tiles(SWear.NECKS, w.neck.coerceAtLeast(0), { put(w.copy(neck = it)) }) { i -> neck(i, if (w.top == 0x1E2022) Color(0xFF3A3E44) else top, skin) }
                        Dots(SWear.TOPS.size, SWear.TOPS.indexOf(w.top), { put(w.copy(top = SWear.TOPS[it])) }) { SWear.TOPS[it] }
                        Tiles(8, w.print, { put(w.copy(print = it)) }) { i -> print(i, if (w.top == 0x1E2022) Color(0xFF3A3E44) else top) } }
                    else -> { val low = Color(0xFF000000 or w.low.toLong()).let { if (it.red + it.green + it.blue < .5f) Color(0xFF454B58) else it }; val shoe = Color(0xFF000000 or (if (w.shoe >= 0) w.shoe else 0x6A4A34).toLong()).let { if (it.red + it.green + it.blue < .5f) Color(0xFF4A4648) else it }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { Box(Modifier.weight(1f)) { Tiles(SWear.LEGS, w.legs.coerceAtLeast(0), { put(w.copy(legs = it)) }) { i -> legs(i, low, skin) } }; Box(Modifier.weight(1f)) { Tiles(SWear.BOOTS, w.boots.coerceAtLeast(0), { put(w.copy(boots = it)) }) { i -> boot(i, shoe) } } }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { MapGlyph("trousers", Color.White, 22.dp); Dots(SWear.LOWS.size, SWear.LOWS.indexOf(w.low), { put(w.copy(low = SWear.LOWS[it])) }) { SWear.LOWS[it] } }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { MapGlyph("shoe", Color.White, 22.dp); Dots(SWear.SHOES.size, SWear.SHOES.indexOf(w.shoe), { put(w.copy(shoe = SWear.SHOES[it])) }) { SWear.SHOES[it] } }
                        Tiles(SWear.BAGS, own(3, w.bag), { put(w.copy(bag = it)) }) { i -> bag(i) } } } } }
    }

    /** How the shader darkens skin, for the drawings. */
    private fun shade(c: Int, k: Float): Int { fun h(s: Int, t: Float) = ((c shr s and 255) * (1 - k + k * t)).toInt().coerceIn(0, 255) shl s
            return h(16, .36f) or h(8, .29f) or h(0, .26f) }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable private fun Tiles(n: Int, now: Int, pick: (Int) -> Unit, draw: DrawScope.(Int) -> Unit) = FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        for (i in 0 until n) Box(Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)).background(line).border(2.dp, if (i == now) on else Color.Transparent, RoundedCornerShape(16.dp)).clickable { pick(i) }, contentAlignment = Alignment.Center) { Canvas(Modifier.size(46.dp)) { draw(i) } } }

    /** Colours to choose; one below 0 is the body's own. */
    @OptIn(ExperimentalLayoutApi::class)
    @Composable private fun Dots(n: Int, now: Int, pick: (Int) -> Unit, of: (Int) -> Int) = FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0 until n) { val c = of(i); Box(Modifier.size(33.dp).clip(CircleShape).border(2.dp, if (i == now) on else Color(0x33FFFFFF), CircleShape).clickable { pick(i) }.padding(4.dp).clip(CircleShape).background(if (c < 0) Color.Transparent else Color(0xFF000000 or c.toLong())), contentAlignment = Alignment.Center) { if (c < 0) PIcon("refresh", Color.White, 15.dp) } } }

    // ---- the drawings, on a grid of 24
    private fun DrawScope.u() = size.width / 24f
    private fun DrawScope.shape(c: Color, vararg p: Float) { val u = u(); val q = Path(); q.moveTo(p[0] * u, p[1] * u); var i = 2; while (i + 5 < p.size) { q.cubicTo(p[i] * u, p[i + 1] * u, p[i + 2] * u, p[i + 3] * u, p[i + 4] * u, p[i + 5] * u); i += 6 }; q.close(); drawPath(q, c) }
    private fun DrawScope.poly(c: Color, vararg p: Float) { val u = u(); val q = Path(); q.moveTo(p[0] * u, p[1] * u); for (i in 1 until p.size / 2) q.lineTo(p[i * 2] * u, p[i * 2 + 1] * u); q.close(); drawPath(q, c) }
    private fun DrawScope.oval(c: Color, x: Float, y: Float, rx: Float, ry: Float) { val u = u(); drawOval(c, Offset((x - rx) * u, (y - ry) * u), Size(rx * 2 * u, ry * 2 * u)) }
    private fun DrawScope.stroke(c: Color, w: Float, x: Float, y: Float, x1: Float, y1: Float) { val u = u(); drawLine(c, Offset(x * u, y * u), Offset(x1 * u, y1 * u), w * u, StrokeCap.Round) }
    private fun dark(c: Color, k: Float = .7f) = Color(c.red * k, c.green * k, c.blue * k)

    /** A head from the front: hair behind it, the face, what grows and sits on it. */
    private fun DrawScope.head(hairdo: Int, beard: Int, hat: Int, glass: Int, hair: Color, skin: Color, face: Int, cap: Color = Color(0xFFB03030)) {
        val f = StreetPeople.faceOf(face); val lady = StreetPeople.woman(face); val g = if (lady) .95f else 1f; val jaw = 4.7f * (1 + (f[0] - 1) * 2.2f) * g; val ch = 6.1f * (1 + (f[1] - 1) * 2.2f) * g; val top = 6.0f * (1 + (f[2] - 1) * 2.2f) * g; val low = 12f + 8.3f * (1 + (f[3] - 1) * 1.6f)
        when (hairdo) { 3, 16, 17 -> shape(dark(hair), 4.6f, 9f, 4f, 0f, 20f, 0f, 19.4f, 9f, 20f, 15f, 21f, 20f, 19.6f, 23f, 14f, 24f, 10f, 24f, 4.4f, 23f, 3f, 20f, 4f, 15f, 4.6f, 9f); 11 -> shape(dark(hair), 4.6f, 9f, 4f, 0f, 20f, 0f, 19.4f, 9f, 20f, 13f, 20.6f, 17f, 19f, 19f, 14f, 20f, 10f, 20f, 5f, 19f, 3.4f, 17f, 4f, 13f, 4.6f, 9f); 6 -> shape(dark(hair), 4.6f, 9f, 4f, 0f, 20f, 0f, 19.4f, 9f, 20f, 12f, 20f, 15f, 18.6f, 17f, 14f, 17.5f, 10f, 17.5f, 5.4f, 17f, 4f, 15f, 4f, 12f, 4.6f, 9f)
            4 -> { oval(dark(hair), 12f, 2.4f, 3f, 2.2f); shape(dark(hair), 17f, 6f, 21f, 8f, 21f, 16f, 19f, 21f, 18f, 17f, 18f, 10f, 17f, 6f) }; 9 -> oval(dark(hair), 12f, 2.2f, 3.2f, 2.6f); 15 -> for (e in intArrayOf(-1, 1)) shape(dark(hair), 12f + e * 5.6f, 5f, 12f + e * 11f, 3f, 12f + e * 11.4f, 14f, 12f + e * 9.6f, 22f, 12f + e * 8f, 17f, 12f + e * 7.6f, 10f, 12f + e * 5.6f, 5f); 13 -> for (a in 0 until 11) { val t = Math.PI * (a / 10.0) ; oval(dark(hair, .8f), 12f - 6.6f * kotlin.math.cos(t).toFloat(), 9f - 6f * kotlin.math.sin(t).toFloat(), 2.5f, 2.5f) } }
        poly(dark(skin, .85f), 9.6f, 18f, 14.4f, 18f, 15f, 24f, 9f, 24f); if (hairdo != 5) for (e in intArrayOf(-1, 1)) oval(dark(skin, .9f), 12f + e * (ch + .1f), 12.6f, 1.1f, 1.7f)
        shape(skin, 12f - top, 8f, 12f - top, 1.6f, 12f + top, 1.6f, 12f + top, 8f, 12f + ch + .3f, 13f, 12f + jaw + .6f, 17f, 12f + jaw * .55f, low - 1f, 12f + 1.6f, low + .5f, 12f - 1.6f, low + .5f, 12f - jaw * .55f, low - 1f, 12f - jaw - .6f, 17f, 12f - ch - .3f, 13f, 12f - top, 8f)
        if (beard > 1) { val c = if (beard == 3) hair.copy(alpha = .5f) else hair; shape(c, 12f - ch, 12.5f, 12f - jaw - .8f, 17f, 12f - jaw * .6f, low - .6f, 12f - jaw * .5f, low - .4f, 12f - 1.6f, low + 1.2f, 12f + 1.6f, low + 1.2f, 12f + jaw * .5f, low - .4f, 12f + jaw * .6f, low - .6f, 12f + jaw + .8f, 17f, 12f + ch, 12.5f, 12f + ch * .8f, 16f, 15f, 15.6f, 12f, 15.4f, 9f, 15.6f, 12f - ch * .8f, 16f, 12f - ch, 12.5f) }
        for (e in intArrayOf(-1, 1)) { oval(Color.White, 12f + e * 2.5f, 11.2f, 1.25f, .8f); oval(Color(0xFF2A1C14), 12f + e * 2.5f, 11.2f, .68f, .72f); stroke(dark(hair, .8f), .6f, 12f + e * 1.4f, 9.3f, 12f + e * 3.6f, 9.1f) }
        stroke(dark(skin, .72f), .5f, 12.5f, 11.6f, 12.7f, 14f); stroke(dark(skin, .72f), .5f, 12.7f, 14f, 11.4f, 14.2f); stroke(if (lady) Color(0xFFB5504C) else dark(skin, .6f), .7f, 10.5f, 16.6f, 13.5f, 16.6f); if (beard == 1 || beard == 2) stroke(hair, 1.1f, 9.9f, 15.4f, 14.1f, 15.4f)
        when (hairdo) { 14 -> {}
            5 -> { val c = Color(0xFF55607A); val q = Path(); val u = u(); q.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd; q.addOval(androidx.compose.ui.geometry.Rect(4.2f * u, 1.2f * u, 19.8f * u, 22.8f * u)); q.addOval(androidx.compose.ui.geometry.Rect(7f * u, 5.6f * u, 17f * u, 20.6f * u)); drawPath(q, c); poly(dark(c, .85f), 6f, 19f, 9f, 20.8f, 15f, 20.8f, 18f, 19f, 21f, 24f, 3f, 24f) }
            15, 16 -> shape(hair, 12f - top - .8f, 13f, 3.8f, 0f, 20.2f, 0f, 12f + top + .8f, 13f, 18f, 10f, 17.4f, 8.6f, 16.6f, 8f, 14f, 8.8f, 10f, 8.8f, 7.4f, 8f, 6.6f, 8.6f, 6f, 10f, 12f - top - .8f, 13f)
            3, 4, 9, 11, 17 -> shape(hair, 12f - top - .7f, 11f, 4.6f, 1f, 19.4f, 1f, 12f + top + .7f, 11f, 17.4f, 8f, 14f, 6.6f, 12.6f, 5f, 10.4f, 7.4f, 7f, 8f, 12f - top - .7f, 11f)
            6 -> shape(hair, 12f - top - .8f, 14f, 3.8f, 0f, 20.2f, 0f, 12f + top + .8f, 14f, 18f, 11f, 17.6f, 9f, 17f, 7.8f, 14f, 8.6f, 10f, 8.6f, 7f, 7.8f, 6.4f, 9f, 6f, 11f, 12f - top - .8f, 14f)
            13 -> for (a in 0..6) oval(hair, 7.2f + a * 1.6f, 5.4f - 1.4f * kotlin.math.sin(Math.PI * a / 6).toFloat(), 1.9f, 1.9f)
            2 -> shape(hair, 12f - top - .4f, 11f, 5f, 4f, 9f, 1.8f, 12f, 1.8f, 15f, 1.8f, 19f, 4f, 12f + top + .4f, 11f, 17f, 6f, 14f, 4f, 12f, 3.6f, 10f, 4f, 7f, 6f, 12f - top - .4f, 11f)
            10 -> shape(hair, 12f - top - .4f, 10f, 5f, 0f, 20f, 0f, 12f + top + .4f, 10f, 17.6f, 7f, 17f, 6f, 16f, 5f, 13f, 5.4f, 9f, 5f, 8f, 4f, 7f, 6f, 6.6f, 8f, 12f - top - .4f, 10f)
            1, 7 -> { shape(hair, 12f - top - .6f, 11f, 3.6f, -.6f, 20.4f, -.6f, 12f + top + .6f, 11f, 18f, 8f, 17f, 7f, 16.4f, 6.2f, 14f, 7.2f, 9.4f, 7.2f, 7.6f, 6.2f, 7f, 7f, 6.2f, 8f, 12f - top - .6f, 11f) }
            8 -> shape(hair, 12f - top - .3f, 10f, 5f, 1f, 19f, 1f, 12f + top + .3f, 10f, 17.6f, 7f, 16.6f, 5.8f, 16f, 5.4f, 14f, 5f, 10f, 5f, 8f, 5.4f, 7.4f, 5.8f, 6.4f, 7f, 12f - top - .3f, 10f)
            else -> { shape(hair, 12f - top - .5f, 10.6f, 4.4f, 0f, 19.6f, 0f, 12f + top + .5f, 10.6f, 17.8f, 8f, 17f, 6.4f, 16f, 5.6f, 14f, 6.6f, 11f, 5.4f, 8.4f, 6.8f, 7.4f, 6.6f, 6.4f, 8f, 12f - top - .5f, 10.6f); poly(hair, 8f, 5f, 9.4f, 8f, 11f, 5f); poly(hair, 11.6f, 5f, 13.4f, 7.6f, 14.8f, 5f) } }
        when (hat) { 1 -> { shape(cap, 5.4f, 7f, 5.4f, -.4f, 18.6f, -.4f, 18.6f, 7f, 14f, 6f, 10f, 6f, 5.4f, 7f); shape(dark(cap), 6f, 6.8f, 9f, 5.4f, 15f, 5.4f, 18f, 6.8f, 17f, 9f, 7f, 9f, 6f, 6.8f) }
            2 -> { shape(Color(0xFF6A655E), 4.6f, 6.4f, 4f, .4f, 20f, .4f, 19.4f, 6.4f, 15f, 7.6f, 9f, 7.6f, 4.6f, 6.4f); stroke(Color(0xFF4A4640), 1.1f, 7f, 7.2f, 17f, 7.2f) }
            3 -> { val u = u(); drawArc(Color(0xFF9AA4B0), 180f, 180f, false, Offset(5.2f * u, 1.2f * u), Size(13.6f * u, 17f * u), style = Stroke(1.2f * u)); for (e in intArrayOf(-1, 1)) oval(Color(0xFF9AA4B0), 12f + e * 7f, 12f, 1.6f, 2.8f) }
            4 -> { shape(Color(0xFF9A443C), 5.6f, 6f, 5.4f, -1f, 18.6f, -1f, 18.4f, 6f, 14f, 6f, 10f, 6f, 5.6f, 6f); poly(Color(0xFFB45A50), 5.2f, 5f, 18.8f, 5f, 18.8f, 8f, 5.2f, 8f); oval(Color(0xFFE8E2D6), 12f, 1.2f, 1.5f, 1.3f) }
            6 -> { shape(Color(0xFF4A3448), 5.6f, 6.6f, 2f, 3f, 8f, -1f, 14f, .2f, 20f, .8f, 22.6f, 4.6f, 18.4f, 6.8f, 14f, 6f, 10f, 6f, 5.6f, 6.6f); stroke(Color(0xFF4A3448), .9f, 13f, 1f, 13.6f, -.4f) }
            7, 10 -> { val c = if (hat == 7) Color(0xFF5E5852) else Color(0xFF9A6A40); val w = if (hat == 7) 9f else 11.6f; shape(c, 6.6f, 6f, 6.6f, -1.6f, 9.6f, -.6f, 12f, .4f, 14.4f, -.6f, 17.4f, -1.6f, 17.4f, 6f, 14f, 6.6f, 10f, 6.6f, 6.6f, 6f); shape(dark(c, .85f), 12f - w, 4.6f, 12f - w * .6f, 6f, 9f, 5.8f, 12f, 5.8f, 15f, 5.8f, 12f + w * .6f, 6f, 12f + w, 4.6f, 12f + w * .7f, 8.4f, 12f - w * .7f, 8.4f, 12f - w, 4.6f); poly(Color(0xFF1C1614), 6.6f, 3.8f, 17.4f, 3.8f, 17.4f, 5.6f, 6.6f, 5.6f) }
            8 -> { val c = Color(0xFF6E7C62); poly(c, 7.4f, -.2f, 16.6f, -.2f, 17.6f, 5f, 6.4f, 5f); poly(dark(c, .85f), 6.4f, 4.6f, 17.6f, 4.6f, 20.4f, 8.8f, 3.6f, 8.8f) }
            9 -> poly(Color(0xFFC03A44), 5.4f, 4.2f, 18.6f, 4.2f, 18.8f, 7f, 5.2f, 7f)
            11 -> shape(Color(0xFF565E6E), 5.4f, 7f, 5f, 0f, 8f, -2f, 15f, -1f, 20f, -1f, 21.4f, 3f, 18.6f, 7f, 14f, 6.2f, 10f, 6.2f, 5.4f, 7f)
            12 -> for (a in 0..6) { oval(arrayOf(Color(0xFFE8E2EE), Color(0xFFD9708E), Color(0xFFF0C860), Color(0xFF9A6AC0))[a % 4], 5.6f + a * 2.13f, 5.6f - 1.5f * kotlin.math.sin(Math.PI * a / 6).toFloat(), 1.5f, 1.5f); oval(Color(0xFFB07A20), 5.6f + a * 2.13f, 5.6f - 1.5f * kotlin.math.sin(Math.PI * a / 6).toFloat(), .5f, .5f) }
            13 -> { shape(Color(0xFF3A3542), 12f, 1.6f, 9f, -1.6f, 6f, -1f, 6.4f, 1.6f, 6f, 4.6f, 9f, 5f, 12f, 1.6f); shape(Color(0xFF3A3542), 12f, 1.6f, 15f, -1.6f, 18f, -1f, 17.6f, 1.6f, 18f, 4.6f, 15f, 5f, 12f, 1.6f); oval(Color(0xFF55505E), 12f, 1.7f, 1.2f, 1.3f) }
            17 -> for ((x, y, q) in listOf(Triple(7f, 4f, 2.6f), Triple(4.6f, 7.4f, 1.8f), Triple(17.6f, 4.8f, 2.2f))) { val p = Path(); val u = u(); for (k in 0..9) { val a = k * .62832f; val rr = if (k % 2 == 0) q else q * .42f; val px = (x + kotlin.math.sin(a) * rr) * u; val py = (y - kotlin.math.cos(a) * rr) * u; if (k == 0) p.moveTo(px, py) else p.lineTo(px, py) }; p.close(); drawPath(p, Color(0xFFF2DFA0)) }
            14 -> { val c = Color(0xFF6A5442); poly(c, 5f, -1f, 19f, -1f, 19.4f, 6f, 4.6f, 6f); for (e in floatArrayOf(4.6f, 19.4f)) oval(c, e, 9f, 2.2f, 5f); for (k in 0..6) stroke(dark(c, 1.35f), .7f, 6f + k * 2f, 1f, 5.6f + k * 2f, 4.4f) }
            15 -> { val c = Color(0xFFC85A72); for (k in 0..11) { val a = Math.PI * k / 12; val b = Math.PI * (k + 1) / 12; stroke(dark(c), 1.3f, 12f - 7.6f * kotlin.math.cos(a).toFloat(), 9f - 10f * kotlin.math.sin(a).toFloat(), 12f - 7.6f * kotlin.math.cos(b).toFloat(), 9f - 10f * kotlin.math.sin(b).toFloat()) }; for (e in floatArrayOf(4.4f, 19.6f)) oval(c, e, 11f, 2.4f, 3.6f) }
            16 -> { val c = Color(0xFFB03A3A); shape(c, 5.2f, 5f, 5.4f, -1f, 9f, -3f, 12f, -3f, 15f, -3f, 18.6f, -1f, 18.8f, 5f, 15f, 5f, 9f, 5f, 5.2f, 5f); poly(dark(c, .82f), 4.8f, 3.4f, 19.2f, 3.4f, 19.2f, 7.2f, 4.8f, 7.2f); for (k in 0..6) stroke(c, .5f, 5.8f + k * 2f, 3.6f, 5.8f + k * 2f, 7f) }
            5 -> { shape(Color(0xFFD9BE8A), 7f, 6f, 7f, -1f, 17f, -1f, 17f, 6f, 14f, 6.4f, 10f, 6.4f, 7f, 6f); oval(Color(0xFFC9AC76), 12f, 6.6f, 11f, 1.7f); poly(Color(0xFF3A2C24), 6.9f, 4.4f, 17.1f, 4.4f, 17.2f, 6f, 6.8f, 6f) } }
        if (glass > 0) { val u = u(); val g = StreetPeople.glassOf(glass); val fr = Color(0xFF000000 or g[4].toLong()); for (e in intArrayOf(-1, 1)) { val cx = 12f + e * 2.7f; val q = Path(); for (k in 0..24) { val a = k * Math.PI / 12; fun p(v: Double): Float { return (Math.signum(v) * Math.pow(Math.abs(v), 2.0 / g[2])).toFloat() }; val dx = p(kotlin.math.cos(a)); val dy = p(kotlin.math.sin(a)); val x = (cx + dx * g[0] * 108f) * u; val y = (11.3f - dy * g[1] * 108f - g[6] * 108f * maxOf(0f, e * dx) * maxOf(0f, .4f + dy)) * u; if (k == 0) q.moveTo(x, y) else q.lineTo(x, y) }; q.close(); if (g[5] >= 0) drawPath(q, Color(0xFF000000 or g[5].toLong())); drawPath(q, fr, style = Stroke(maxOf(.35f, g[3] * 230f) * u)); stroke(fr, .45f, 12f + e * (2.7f + g[0] * 108f), 11f, 12f + e * 6f, 10.8f) }; stroke(fr, .45f, 11.6f, 10.9f, 12.4f, 10.9f) } }

    /** What is worn above, by its cut. */
    private fun DrawScope.cloth(cut: Int, c: Color) { val d = dark(c); val white = Color(0xFFEDEBE6)
        if (cut >= 24) { when (cut) { 24 -> { stroke(c, 2f, 8.4f, 4f, 8.2f, 10f); stroke(c, 2f, 15.6f, 4f, 15.8f, 10f); poly(c, 7f, 8.6f, 10f, 9.8f, 14f, 9.8f, 17f, 8.6f, 17f, 17f, 7f, 17f); stroke(d, .7f, 7f, 16.4f, 17f, 16.4f) }
            25 -> { poly(d, 6.4f, 7f, 2.6f, 9f, 3.4f, 14f, 7f, 13f); poly(d, 17.6f, 7f, 21.4f, 9f, 20.6f, 14f, 17f, 13f); poly(c, 6.4f, 7.4f, 17.6f, 7.4f, 17f, 18f, 7f, 18f); for (k in 0..6) { oval(dark(c, 1.15f), 6.8f + k * 1.75f, 7.6f, 1.1f, 1.2f); oval(d, 7.2f + k * 1.6f, 18f, 1f, 1f) } }
            26 -> { poly(d, 6.6f, 3.6f, 2f, 8f, .8f, 19f, 5.4f, 20f, 7f, 11f); poly(d, 17.4f, 3.6f, 22f, 8f, 23.2f, 19f, 18.6f, 20f, 17f, 11f); poly(white, 9f, 3.6f, 15f, 3.6f, 15f, 18f, 9f, 18f); poly(c, 6.4f, 3.4f, 9.4f, 3.4f, 9.8f, 21.6f, 5f, 21.6f); poly(c, 17.6f, 3.4f, 14.6f, 3.4f, 14.2f, 21.6f, 19f, 21.6f); for (k in 0..3) oval(d, 15.2f, 9f + k * 3.2f, .6f, .6f) }
            else -> { poly(d, 7f, 4f, 3.4f, 8f, 1f, 16f, 6.4f, 17f, 7.6f, 10f); poly(d, 17f, 4f, 20.6f, 8f, 23f, 16f, 17.6f, 17f, 16.4f, 10f); poly(c, 7.4f, 3.6f, 16.6f, 3.6f, 15.6f, 11.4f, 20f, 21f, 4f, 21f, 8.4f, 11.4f); for (y in floatArrayOf(16.4f, 21f)) for (k in 0..6) { val h = if (y > 20f) 7.4f else 5f; oval(dark(c, 1.25f), 12f - h + k * h / 3f, y, 1.3f, 1f) }; oval(Color(0xFF1B1D21), 12f, 3.8f, 2.8f, 1.8f) } }; return }
        val long = cut != 0 && cut != 7 && cut < 9 || cut > 10 && cut != 15; val end = if (cut == 4 || cut == 5 || cut == 12 || cut == 13 || cut == 16 || cut == 18 || cut == 20) 23f else if (cut == 3) 21f else if (cut == 10) 22f else 20f
        if (long) { poly(d, 7f, 3.6f, 3.6f, 7f, 2f, 18f, 5f, 18.4f, 7f, 10f); poly(d, 17f, 3.6f, 20.4f, 7f, 22f, 18f, 19f, 18.4f, 17f, 10f) } else if (cut == 0 || cut == 15) { poly(d, 7f, 3.6f, 2f, 7.4f, 4f, 11f, 7f, 9.4f); poly(d, 17f, 3.6f, 22f, 7.4f, 20f, 11f, 17f, 9.4f) }
        when (cut) { 9 -> { stroke(c, 1.6f, 8.6f, 2.6f, 8.4f, 9f); stroke(c, 1.6f, 15.4f, 2.6f, 15.6f, 9f); poly(c, 7.6f, 8f, 10f, 9f, 14f, 9f, 16.4f, 8f, 17.2f, 20f, 6.8f, 20f) }; 10 -> { stroke(c, 1.2f, 9f, 1.6f, 8.8f, 7f); stroke(c, 1.2f, 15f, 1.6f, 15.2f, 7f); poly(c, 8f, 6f, 10.4f, 7f, 13.6f, 7f, 16f, 6f, 15.4f, 12f, 19.6f, 22f, 4.4f, 22f, 8.6f, 12f); stroke(d, .7f, 8.8f, 12f, 15.2f, 12f) }; 5, 16 -> poly(c, 7f, 3.4f, 17f, 3.4f, 16f, 11f, 20f, 23f, 4f, 23f, 8f, 11f); 4, 12, 13, 18, 20 -> poly(c, 6.6f, 3.4f, 17.4f, 3.4f, 18.4f, end, 5.6f, end); else -> poly(c, 6.6f, 3.4f, 17.4f, 3.4f, 17.4f, end, 6.6f, end) }
        when (cut) { 0, 5, 6 -> oval(Color(0xFF1B1D21), 12f, 3.3f, 2.8f, 1.6f)
            11 -> { for (k in 0..4) stroke(d, .7f, 6.6f, 6.6f + k * 2.9f, 17.4f, 6.6f + k * 2.9f); poly(d, 8.4f, 1.6f, 15.6f, 1.6f, 15.8f, 5f, 8.2f, 5f); stroke(Color(0xFF17181B), .8f, 12f, 4f, 12f, 20f) }
            12 -> { stroke(d, .6f, 12f, 6f, 12f, 23f); poly(d, 7.4f, 14f, 10.4f, 14f, 10.4f, 18f, 7.4f, 18f); poly(d, 13.6f, 14f, 16.6f, 14f, 16.6f, 18f, 13.6f, 18f); for (k in 0..8) oval(Color(0xFFD8C8AC), 7.2f + k * 1.2f, 4.2f + 2.2f * kotlin.math.sin(Math.PI * k / 8).toFloat(), 1.5f, 1.5f) }
            13 -> { for (r in 0..5) for (k in 0..4) stroke(if ((r + k) % 2 == 0) d else dark(c, 1.2f), .8f, 7.4f + k * 2.2f, 5.4f + r * 3f, 7.9f + k * 2.2f, 7.4f + r * 3f); for (k in 0..6) oval(dark(c, 1.15f), 7.8f + k * 1.4f, 3.8f + 1.6f * kotlin.math.sin(Math.PI * k / 6).toFloat(), 1.5f, 1.4f) }
            14 -> { poly(d, 9f, 1.4f, 15f, 1.4f, 15.4f, 5f, 8.6f, 5f); for (e in floatArrayOf(9f, 12f, 15f)) for (k in 0..4) stroke(d, .6f, e - .7f, 6.6f + k * 2.6f, e + .7f, 8.8f + k * 2.6f) }
            15 -> { poly(Color(0xFF2A2430), 7f, 10f, 17f, 10f, 17f, 19f, 12f, 20.6f, 7f, 19f); for (k in 0..2) { stroke(Color(0xFFD0D5DA), .5f, 10.6f, 11.4f + k * 2.4f, 13.4f, 13.6f + k * 2.4f); stroke(Color(0xFFD0D5DA), .5f, 13.4f, 11.4f + k * 2.4f, 10.6f, 13.6f + k * 2.4f) }; oval(Color(0xFF1B1D21), 12f, 3.6f, 3.4f, 2.4f) }
            16 -> { for (k in 0..2) stroke(d, .8f, 7.4f - k * 1.4f, 13.4f + k * 3.2f, 16.6f + k * 1.4f, 13.4f + k * 3.2f); poly(Color(0xFF2A2430), 8f, 10f, 16f, 10f, 16f, 11.6f, 8f, 11.6f); oval(Color(0xFF1B1D21), 12f, 3.4f, 3f, 1.9f) }
            17 -> { poly(white, 10f, 3f, 14f, 3f, 14f, 20f, 10f, 20f); poly(d, 9f, 3f, 11f, 9f, 7.4f, 9f, 7.6f, 4f); poly(d, 15f, 3f, 13f, 9f, 16.6f, 9f, 16.4f, 4f); stroke(Color(0xFFC4CACF), .6f, 10f, 9f, 10f, 20f); stroke(Color(0xFFC4CACF), .6f, 14f, 9f, 14f, 20f) }
            18 -> { poly(d, 9f, 3f, 12f, 9f, 8f, 9f, 7.6f, 4f); poly(d, 15f, 3f, 12f, 9f, 16f, 9f, 16.4f, 4f); poly(d, 6.2f, 12.6f, 17.8f, 12.6f, 17.9f, 14.4f, 6.1f, 14.4f); for (e in floatArrayOf(10.4f, 13.6f)) for (y in floatArrayOf(10.8f, 16.4f, 19f)) oval(Color(0xFF2A2320), e, y, .6f, .6f) }
            19 -> { poly(white, 8f, 3f, 12f, 9f, 16f, 3f); for (k in 0..2) for (e in 0..1) poly(d, 9.4f + e * 5.2f, 9f + k * 3.6f, 11f + e * 5.2f - .2f, 10.8f + k * 3.6f, 9.4f + e * 5.2f, 12.6f + k * 3.6f, 7.8f + e * 5.2f, 10.8f + k * 3.6f); stroke(d, .8f, 6.6f, 19.4f, 17.4f, 19.4f) }
            20 -> { poly(white, 10f, 3f, 14f, 3f, 14.6f, 15f, 9.4f, 15f); poly(Color(0xFF2A2E38), 9.4f, 15f, 14.6f, 15f, 15f, 23f, 9f, 23f); poly(d, 9f, 3f, 10.4f, 11f, 7.4f, 9f, 7.6f, 4f); poly(d, 15f, 3f, 13.6f, 11f, 16.6f, 9f, 16.4f, 4f) }
            21 -> { poly(Color(0xFF8A9A8C), 10f, 3f, 14f, 3f, 14f, 20f, 10f, 20f); for (k in 0..4) for (e in 0..1) stroke(d, .7f, 6.6f + e * 7.4f, 6.4f + k * 2.9f, 10f + e * 7.4f, 6.4f + k * 2.9f) }
            22 -> { for (k in 0..5) stroke(d, .5f, 7.6f + k * 1.8f, 17.6f, 7.6f + k * 1.8f, 20f); oval(Color(0xFF1B1D21), 12f, 3.5f, 3.4f, 1.7f); stroke(d, .5f, 6.6f, 17.4f, 17.4f, 17.4f) }
            23 -> { oval(Color(0xFF1B1D21), 12f, 3.4f, 3.6f, 2.6f); stroke(d, .5f, 7.6f, 9f, 8.6f, 19f); stroke(d, .5f, 16.4f, 9f, 15.4f, 19f) }
            1 -> { poly(white, 9f, 3f, 12f, 5.4f, 10f, 7f, 8f, 4f); poly(white, 15f, 3f, 12f, 5.4f, 14f, 7f, 16f, 4f); stroke(d, .5f, 12f, 6f, 12f, 19.4f); for (i in 0..3) oval(white, 12f, 8.4f + i * 3f, .5f, .5f) }
            2 -> { oval(d, 12f, 3.8f, 4.4f, 2.6f); oval(Color(0xFF1B1D21), 12f, 4f, 2.6f, 1.6f); stroke(white, .5f, 10.8f, 6.4f, 10.8f, 10f); stroke(white, .5f, 13.2f, 6.4f, 13.2f, 10f); poly(d, 9f, 14f, 15f, 14f, 16.4f, 18f, 7.6f, 18f) }
            3 -> { poly(white, 9.4f, 3.4f, 14.6f, 3.4f, 12f, 13f); poly(Color(0xFF8A2A36), 11.4f, 4.4f, 12.6f, 4.4f, 12.9f, 10.6f, 12f, 12.4f, 11.1f, 10.6f); poly(d, 9.4f, 3.4f, 7.6f, 6.6f, 12f, 14f); poly(d, 14.6f, 3.4f, 16.4f, 6.6f, 12f, 14f); stroke(d, .5f, 12f, 14f, 12f, 20.6f); oval(Color(0xFF15161A), 12.8f, 15.4f, .5f, .5f) }
            4 -> { poly(d, 9f, 3.4f, 15f, 3.4f, 13f, 8f, 11f, 8f); stroke(d, .6f, 12f, 8f, 12f, 22.6f); for (i in 0..3) oval(Color(0xFF15161A), 13f, 9.6f + i * 3.4f, .55f, .55f) }
            7 -> { oval(Color(0xFF1B1D21), 12f, 3.3f, 2.8f, 1.6f); for (y in floatArrayOf(10f, 14.6f)) poly(white, 6.6f, y, 17.4f, y, 17.4f, y + 1.8f, 6.6f, y + 1.8f) }
            8 -> { poly(white, 9.6f, 3.4f, 14.4f, 3.4f, 14.4f, 20f, 9.6f, 20f); for (i in 0..3) oval(Color(0xFFB0AAA0), 12f, 7f + i * 3.4f, .45f, .45f) } } }

    /** A patch of the shirt with its pattern, as the shader lays it on. */
    private fun DrawScope.print(i: Int, c: Color) { val u = u(); val l = Color(0xCCFFFFFF); drawRoundRect(c, Offset(3f * u, 3f * u), Size(18f * u, 18f * u), androidx.compose.ui.geometry.CornerRadius(3f * u))
        when (i) { 1 -> for (k in 0..3) poly(l, 3f, 5f + k * 4.4f, 21f, 5f + k * 4.4f, 21f, 7f + k * 4.4f, 3f, 7f + k * 4.4f); 2 -> for (k in 0..3) { poly(l.copy(alpha = .4f), 3f, 5f + k * 4.4f, 21f, 5f + k * 4.4f, 21f, 7f + k * 4.4f, 3f, 7f + k * 4.4f); poly(l.copy(alpha = .4f), 5f + k * 4.4f, 3f, 7f + k * 4.4f, 3f, 7f + k * 4.4f, 21f, 5f + k * 4.4f, 21f) }
            3 -> poly(l, 3f, 9f, 21f, 9f, 21f, 14.6f, 3f, 14.6f); 4 -> for (k in 0..6) stroke(l, .45f, 4.8f + k * 2.4f, 3.6f, 4.8f + k * 2.4f, 20.4f); 5 -> for (a in 0..3) for (b in 0..3) oval(l, 5.4f + a * 4.4f, 5.4f + b * 4.4f, .95f, .95f); 6 -> poly(l, 4.2f, 3f, 19.8f, 3f, 21f, 4.2f, 21f, 9f, 3f, 9f, 3f, 4.2f); 7 -> { oval(l, 12f, 12f, 4.6f, 4.6f); oval(c, 12f, 12f, 2.4f, 2.4f) } } }

    private fun DrawScope.face(i: Int, skin: Color) { val lip = if (i == 0) dark(skin, .78f) else if (i == 1) Color(0xFFC02036) else Color(0xFF4A1830); oval(skin, 12f, 12f, 9.6f, 11f); for (e in intArrayOf(-1, 1)) { if (i == 2) oval(Color(0xFF3A2632), 12f + e * 4f, 9.2f, 3f, 2.2f); oval(Color.White, 12f + e * 4f, 9.6f, 2.1f, 1.2f); oval(Color(0xFF2A1C14), 12f + e * 4f, 9.6f, 1.1f, 1.15f); stroke(Color(0xFF17100E), if (i == 0) .5f else .9f, 12f + e * 2f, 8.7f, 12f + e * 6.4f, 8.3f) }; shape(lip, 8f, 17f, 10f, 15f, 11.4f, 15.2f, 12f, 15.8f, 12.6f, 15.2f, 14f, 15f, 16f, 17f, 14f, 19.6f, 10f, 19.6f, 8f, 17f) }
    private fun DrawScope.neck(i: Int, c: Color, skin: Color) { poly(skin, 9f, 1f, 15f, 1f, 15f, 9f, 9f, 9f); poly(c, 9f, 6.6f, 3f, 9f, 2f, 23f, 22f, 23f, 21f, 9f, 15f, 6.6f); if (i == 1 || i == 2) shape(skin, 8.4f, 6.6f, 8f, 12f, 10f, 14.6f, 12f, 14.6f, 14f, 14.6f, 16f, 12f, 15.6f, 6.6f, 12f, 5f, 12f, 5f, 8.4f, 6.6f); if (i > 1) { poly(Color(0xFF141216), 8.9f, 3.6f, 15.1f, 3.6f, 15.1f, 5.4f, 8.9f, 5.4f); oval(Color(0xFFD0D5DA), 12f, 6f, .8f, 1f) } }
    private fun DrawScope.legs(i: Int, c: Color, skin: Color) {
        if (i == 8) { val d = dark(c); poly(c, 6.6f, 2f, 17.4f, 2f, 20f, 22.5f, 12.9f, 22.5f, 12f, 9f, 11.1f, 22.5f, 4f, 22.5f); for (x in floatArrayOf(4.4f, 15.8f)) { poly(d, x, 11f, x + 3.8f, 11f, x + 3.8f, 16f, x, 16f); poly(dark(c, .6f), x - .2f, 11f, x + 4f, 11f, x + 4f, 12.4f, x - .2f, 12.4f) }; poly(Color(0xFF17161A), 6.6f, 2f, 17.4f, 2f, 17.6f, 4f, 6.4f, 4f); for (k in 0..5) oval(Color(0xFFC4CACF), 7.6f + k * 1.76f, 3f, .5f, .5f); return }
        if (i == 10) { for (e in intArrayOf(-1, 1)) { poly(Color(0xFFDEDAD6), 12f + e * 1.2f, 12f, 12f + e * 5.2f, 12f, 12f + e * 4.4f, 22.5f, 12f + e * 1.8f, 22.5f); stroke(c, 1.3f, 12f + e * 3.4f, 6f, 12f + e * 3.8f, 1f) }; poly(c, 8f, 5.6f, 16f, 5.6f, 19.6f, 15.4f, 4.4f, 15.4f); stroke(dark(c), .8f, 8f, 6f, 16f, 6f); return }
        if (i == 7 || i == 9) { for (e in intArrayOf(-1, 1)) { poly(skin, 12f + e * 1.2f, 10f, 12f + e * 5.2f, 10f, 12f + e * 4.4f, 22.5f, 12f + e * 1.8f, 22.5f); poly(Color(0xFFF2F0EB), 12f + e * 1.4f, 15f, 12f + e * 5f, 15f, 12f + e * 4.4f, 22.5f, 12f + e * 1.8f, 22.5f) }; poly(c, 8f, 2f, 16f, 2f, 19.6f, 12.6f, 4.4f, 12.6f); if (i == 9) { stroke(Color(0xFFF4F1EC), .6f, 5.6f, 10f, 18.4f, 10f); stroke(Color(0xFFF4F1EC), .6f, 5.1f, 11.3f, 18.9f, 11.3f) }; return }; if (i == 3) { for (e in intArrayOf(-1, 1)) poly(skin, 12f + e * 1.4f, 10f, 12f + e * 5.4f, 10f, 12f + e * 4.4f, 22.5f, 12f + e * 1.8f, 22.5f); poly(c, 6.5f, 2f, 17.5f, 2f, 18.6f, 13f, 12.8f, 13f, 12f, 8f, 11.2f, 13f, 5.4f, 13f) } else if (i == 0) { poly(c, 6.5f, 2f, 17.5f, 2f, 18.6f, 22.5f, 13.4f, 22.5f, 12f, 9f, 10.6f, 22.5f, 5.4f, 22.5f) } else if (i == 4) { poly(c, 8f, 2f, 16f, 2f, 20f, 22.5f, 4f, 22.5f); for (k in 1..3) stroke(dark(c), .5f, 8f + k * 2f, 3f, 4f + k * 4f, 22f) } else if (i == 6) { poly(c, 7f, 2f, 17f, 2f, 20.4f, 22.5f, 12.8f, 22.5f, 12f, 9f, 11.2f, 22.5f, 3.6f, 22.5f) } else { val l = if (i == 1) skin else Color(0xFF26242B); poly(l, 7.4f, 9f, 11.4f, 9f, 10.6f, 22.5f, 8f, 22.5f); poly(l, 12.6f, 9f, 16.6f, 9f, 16f, 22.5f, 13.4f, 22.5f); poly(c, 8f, 2f, 16f, 2f, 19.6f, 13f, 4.4f, 13f); for (k in 1..3) stroke(dark(c), .5f, 8f + k * 2f, 3f, 4.4f + k * 3.8f, 12.6f); if (i == 5) { for (k in 0..2) for (x in floatArrayOf(7.8f, 13f)) poly(Color(0xFFD9D4DC), x, 14.4f + k * 2.9f, x + 3f, 14.4f + k * 2.9f, x + 3f, 15.8f + k * 2.9f, x, 15.8f + k * 2.9f); stroke(dark(c), .9f, 6f, 9f, 18f, 9f) } } }
    private fun DrawScope.boot(i: Int, c: Color) { val t = if (i == 0) 13f else if (i == 1) 8f else 2f; poly(c, 5f, t, 11.6f, t, 12f, 14.4f, 18f, 16f, 21f, 18.4f, 21f, 20.4f, 5f, 20.4f); poly(if (i == 0) Color.White else dark(c, .5f), 4.8f, 20f, 21.2f, 20f, 21.2f, 22f, 4.8f, 22f); if (i == 3) for (k in 0..3) oval(Color(0xFFE9E1D2), 5.4f + k * 2f, 2.8f, 1.7f, 1.9f); if (i == 4) poly(dark(c, .6f), 4.8f, 18.6f, 21.4f, 18.6f, 21.4f, 23f, 4.8f, 23f); if (i in 1..2 || i == 4) for (k in 0 until (if (i == 1) 2 else 4)) stroke(Color(0xFFD0D5DA), .5f, 8.6f, t + 2f + k * 3f, 11.4f, t + 2.6f + k * 3f) }
    private fun DrawScope.none() { val u = u(); drawCircle(Color(0x99FFFFFF), 7f * u, Offset(12f * u, 12f * u), style = Stroke(1.6f * u)); stroke(Color(0x99FFFFFF), 1.6f, 7.2f, 16.8f, 16.8f, 7.2f) }
    private fun DrawScope.gem(i: Int, skin: Color) { val u = u(); val gold = Color(0xFFD9B250); val steel = Color(0xFFC8CED4); fun ring(c: Color, x: Float, y: Float, rx: Float, ry: Float, w: Float) = drawOval(c, Offset((x - rx) * u, (y - ry) * u), Size(rx * 2 * u, ry * 2 * u), style = Stroke(w * u))
        fun arm() { poly(skin, 8f, 1f, 16f, 1f, 15.4f, 15f, 18f, 23f, 6.4f, 23f, 8.6f, 15f) }; fun ear() = shape(skin, 8f, 4f, 13f, 0f, 19f, 5f, 16f, 11f, 15f, 14f, 13f, 17f, 10f, 15f, 9f, 12f, 8f, 8f, 8f, 4f)
        when (i) { 12, 13 -> { drawArc(steel, 10f, 160f, false, Offset(4f * u, -7f * u), Size(16f * u, 21f * u), style = Stroke(.8f * u)); if (i == 13) for (k in 0..12) { val a = Math.PI * (k + .5) / 13; oval(Color(0xFF3A3640), 12f - 9.4f * kotlin.math.cos(a).toFloat(), 3f + 18f * kotlin.math.sin(a).toFloat(), 1f, 1f) }; poly(steel, 11.3f, 13f, 12.7f, 13f, 12.7f, 20f, 11.3f, 20f); poly(steel, 9.6f, 14.8f, 14.4f, 14.8f, 14.4f, 16.1f, 9.6f, 16.1f) }
            0 -> none(); 1 -> drawArc(gold, 10f, 160f, false, Offset(4f * u, -4f * u), Size(16f * u, 22f * u), style = Stroke(1.1f * u)); 2 -> { drawArc(steel, 10f, 160f, false, Offset(4f * u, -6f * u), Size(16f * u, 21f * u), style = Stroke(.8f * u)); oval(Color(0xFF3A7AC0), 12f, 18f, 2.2f, 3.2f) }; 3 -> for (k in 0..10) { val a = Math.PI * (k + .5) / 11; oval(Color(0xFFF2ECE2), 12f - 8f * kotlin.math.cos(a).toFloat(), 5f + 11f * kotlin.math.sin(a).toFloat(), 1.35f, 1.35f) }
            4 -> { ear(); ring(gold, 12.4f, 19f, 3.4f, 3.8f, 1f) }; 5 -> { ear(); oval(Color.White, 12.4f, 15f, 1.4f, 1.4f) }; 6 -> { poly(Color(0xFF3A3238), 9f, 1f, 15f, 1f, 15f, 23f, 9f, 23f); oval(steel, 12f, 12f, 5.6f, 5.6f); oval(Color(0xFFF4F4F0), 12f, 12f, 4.4f, 4.4f); stroke(Color(0xFF202020), .7f, 12f, 12f, 12f, 9f); stroke(Color(0xFF202020), .7f, 12f, 12f, 14.2f, 13f) }
            7 -> { arm(); for (k in 0..3) stroke(if (k % 2 == 0) gold else steel, 1.1f, 8.4f, 10f + k * 1.9f, 15.6f, 10f + k * 1.9f) }; 8 -> { arm(); poly(Color(0xFF1C191E), 8.2f, 10f, 15.8f, 10f, 15.5f, 15f, 8.5f, 15f); for (k in 0..2) poly(steel, 9.2f + k * 2.4f, 12.6f, 10f + k * 2.4f, 10.8f, 10.8f + k * 2.4f, 12.6f, 10f + k * 2.4f, 14f) }
            9 -> { shape(skin, 10f, 2f, 9f, 10f, 5f, 15f, 7f, 18f, 9f, 20f, 15f, 20f, 17f, 18f, 19f, 15f, 15f, 10f, 14f, 2f, 13f, 1f, 11f, 1f, 10f, 2f); ring(steel, 15.8f, 18.6f, 2f, 2f, .8f) }; 11 -> { val c = Color(0xFFB03A3A); oval(c, 12f, 6f, 8f, 4.4f); oval(Color(0xFF1B1D21), 12f, 4.6f, 4.6f, 1.9f); poly(dark(c, .85f), 12.6f, 9f, 17f, 9f, 17.4f, 21f, 13f, 21f); for (k in 0..3) stroke(c, .5f, 13.4f + k * 1.2f, 21f, 13.4f + k * 1.2f, 23.4f); poly(Color(0xFFF0ECE2), 12.7f, 12f, 17.1f, 12f, 17.2f, 14f, 12.8f, 14f) }; else -> { val c = Color(0xFFC04A6A); oval(c, 12f, 7f, 7f, 3.6f); oval(Color(0xFF1B1D21), 12f, 6f, 4.4f, 1.8f); poly(dark(c, .85f), 11f, 9f, 14f, 9f, 17f, 21f, 12f, 21f); poly(c, 10f, 9f, 12.6f, 9f, 11.4f, 18f, 7.6f, 18f) } } }
    private fun DrawScope.bag(i: Int) { val u = u(); fun pack(c: Color, x: Float, y: Float, w: Float, h: Float) { stroke(dark(c), 1.3f, 10f, y, 14f, y); drawRoundRect(c, Offset(x * u, y * u), Size(w * u, h * u), androidx.compose.ui.geometry.CornerRadius(4.6f * u)); drawRoundRect(dark(c), Offset((x + 2f) * u, (y + h * .55f) * u), Size((w - 4f) * u, h * .36f * u), androidx.compose.ui.geometry.CornerRadius(2f * u)) }
        fun box(c: Color, x: Float, y: Float, w: Float, h: Float, rr: Float) = drawRoundRect(c, Offset(x * u, y * u), Size(w * u, h * u), androidx.compose.ui.geometry.CornerRadius(rr * u))
        when (i) { 3 -> { val c = Color(0xFF7A5238); stroke(dark(c), 1f, 5f, 12f, 19f, 1f); stroke(dark(c), 1f, 19f, 12f, 19f, 1f); box(c, 4f, 11f, 16f, 11f, 2f); box(dark(c, .8f), 4f, 11f, 16f, 6f, 2f); oval(Color(0xFFD9B250), 12f, 17f, 1.1f, 1.1f) }
        4 -> { val c = Color(0xFFE4D8BE); drawArc(dark(c), 180f, 180f, false, Offset(8f * u, 1f * u), Size(8f * u, 14f * u), style = Stroke(1.2f * u)); poly(c, 4f, 8f, 20f, 8f, 19f, 22.6f, 5f, 22.6f) }; 5 -> { val c = Color(0xFF7A4E30); drawArc(dark(c), 180f, 180f, false, Offset(8.6f * u, 3f * u), Size(6.8f * u, 7f * u), style = Stroke(1.5f * u)); box(c, 2f, 7f, 20f, 13.6f, 2f); stroke(dark(c), .8f, 2.6f, 12.4f, 21.4f, 12.4f); oval(Color(0xFFD9B250), 12f, 12.6f, 1.2f, 1.2f) }
        6 -> { stroke(Color(0xFF70767F), 1.7f, 1.4f, 10f, 22.6f, 10f); box(Color(0xFF4E545E), 5f, 7.6f, 14f, 9.4f, 3.4f); stroke(Color(0xFFC8CED4), .7f, 7.4f, 11f, 16.6f, 11f) }; 11 -> { val c = Color(0xFFA8743E); drawArc(dark(c), 180f, 180f, false, Offset(5f * u, 2f * u), Size(14f * u, 20f * u), style = Stroke(1.3f * u)); shape(c, 3f, 11f, 9f, 12f, 15f, 12f, 21f, 11f, 21f, 17f, 17f, 19f, 12f, 19f, 7f, 19f, 3f, 17f, 3f, 11f); oval(Color(0xFFD9B250), 12f, 13.4f, 1.6f, .9f) }; 12 -> { val c = Color(0xFF94405A); drawArc(dark(c), 180f, 180f, false, Offset(8f * u, 2.6f * u), Size(8f * u, 11f * u), style = Stroke(1.4f * u)); poly(c, 5.4f, 8f, 18.6f, 8f, 21f, 21f, 3f, 21f); oval(Color(0xFFD9B250), 12f, 12f, 1.6f, .9f) }; 7 -> pack(Color(0xFF94405A), 6.4f, 6f, 11.2f, 14f); 8 -> { box(Color(0xFFB4703C), 3f, 1f, 18f, 4.4f, 2.2f); pack(Color(0xFF66864E), 4f, 5f, 16f, 18f) }
        9 -> { val c = Color(0xFF50505A); poly(c, 10.6f, 1f, 13.4f, 1f, 13.2f, 10f, 10.8f, 10f); oval(c, 12f, 12f, 4.2f, 3.4f); oval(c, 12f, 18f, 5.6f, 5f); poly(dark(c, 1.3f), 10f, .4f, 14f, .4f, 13.8f, 3.4f, 10.2f, 3.4f) }; 10 -> { val c = Color(0xFF3E62B0); drawArc(dark(c), 180f, 180f, false, Offset(7f * u, 2f * u), Size(10f * u, 14f * u), style = Stroke(1.3f * u)); box(c, 1.6f, 8.6f, 20.8f, 11.6f, 5f); stroke(Color(0xCCFFFFFF), .6f, 5f, 10.8f, 19f, 10.8f) }
 0 -> none()
        1 -> { val c = Color(0xFF3F6492); stroke(dark(c), 1.4f, 10f, 3f, 14f, 3f); drawRoundRect(c, Offset(5f * u, 3f * u), Size(14f * u, 18f * u), androidx.compose.ui.geometry.CornerRadius(5f * u)); drawRoundRect(dark(c), Offset(7f * u, 12f * u), Size(10f * u, 7f * u), androidx.compose.ui.geometry.CornerRadius(2f * u)); stroke(Color(0xCCFFFFFF), .6f, 7.6f, 9f, 16.4f, 9f) }
        else -> { val c = Color(0xFF9A5238); drawArc(dark(c), 180f, 180f, false, Offset(7f * u, 2f * u), Size(10f * u, 16f * u), style = Stroke(1.3f * u)); drawRoundRect(c, Offset(4f * u, 10f * u), Size(16f * u, 11f * u), androidx.compose.ui.geometry.CornerRadius(2.6f * u)); stroke(dark(c), .8f, 4.8f, 13.6f, 19.2f, 13.6f); oval(Color(0xFFE0B860), 12f, 14f, 1f, 1f) } } }
}
