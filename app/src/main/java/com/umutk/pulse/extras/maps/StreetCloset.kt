package com.umutk.pulse.extras.maps

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSlider
import com.umutk.pulse.tr

/** The mirror: who the player is and what they wear. Every choice shows the player themself with it on, drawn by the game a moment after it comes into sight. */
internal object StreetCloset {
    private val line = Color(0x1FFFFFFF); private val on = Color(0xFF3D8BF0)
    /** Who can be chosen: girls in black first, one of each way of dressing, then everybody of the street. */
    private val folk: IntArray by lazy { val seen = HashSet<Int>(); val dark = (StreetPeople.SHOWN until StreetPeople.ALL).filter { StreetPeople.woman(it) && StreetPeople.pale(it) && seen.add(StreetPeople.kind(it)) }.take(48); val own = (0 until StreetPeople.SHOWN).toList(); (own.filter { StreetPeople.pale(it) } + dark.take(24) + own.filter { StreetPeople.woman(it) && !StreetPeople.pale(it) } + dark.drop(24) + own.filter { !StreetPeople.woman(it) }).toIntArray() }
    /** Whole outfits, one of each way of dressing, for women and for men. */
    private val sets: Array<IntArray> by lazy { Array(2) { k -> val seen = HashSet<Int>(); (StreetPeople.SHOWN until StreetPeople.ALL).filter { StreetPeople.woman(it) == (k == 1) && seen.add(StreetPeople.kind(it)) }.sortedBy { if (StreetPeople.pale(it)) 0 else 1 }.toIntArray() } }
    /** The modelled ones: those put together with care, then a crowd of others; numbered from [CAST]. */
    private const val CAST = 1_000_000; private val cast: List<SDoll> by lazy { StreetDoll.SETS.map { it.second } + StreetDoll.MEN.map { it.second } + List(60) { StreetDoll.chance(3000 + it * 7, it % 3 != 2, it % 5 % 3) } }
    @Composable private fun Label(i: Int) = Text(StreetBody.name(i), color = Color.White, fontSize = 12.sp, maxLines = 1, modifier = Modifier.width(92.dp))
    /** Measures by the part they belong to: each part folds open; a part that was changed can be put back, or shaken up. */
    private fun LazyGridScope.measures(pages: Array<StreetBody.Page>, form: List<Float>, man: Boolean, set: StreetSet, open: String, fold: (String) -> Unit, to: (List<Float>) -> Unit) { for (p in pages) { val on1 = open == p.en; val l = p.of.filter { it != 3 || !man }
            full("g" + p.en) { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(line).clickable { fold(if (on1) "" else p.en) }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { MapGlyph(p.icon, Color.White, 19.dp); Text(tr(p.en, p.tr), color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                if (on1) { Round(line, "shuffle") { val r = java.util.Random(); to(form.toMutableList().also { f -> for (i in l) f[i] = (r.nextGaussian().toFloat() * .45f).coerceIn(if (i == 1) 0f else -1f, 1f) }); set.keep() }; if (l.any { form[it] != 0f }) Round(line, "refresh") { to(form.toMutableList().also { f -> for (i in l) f[i] = 0f }); set.keep() } }; PIcon(if (on1) "up" else "down", Color.White, 16.dp) } }
            if (on1) for (i in l) full("m$i") { Slide({ Label(i) }, form[i], (if (i == 1) 0f else -1f)..1f, set) { v -> to(form.toMutableList().also { it[i] = v }) } } } }
    /** [i] as they come, the build one has kept. */
    private fun as0(i: Int, w: SWear) = if (i >= CAST) SWear(doll = cast[i - CAST], tall = w.tall) else SWear(StreetPeople.topOf(i).takeIf { it >= 0 } ?: 0x2F5D9E, StreetPeople.lowOf(i).takeIf { it >= 0 } ?: 0x2A2E38, 0, w.skin, 0f, tall = w.tall, weight = w.weight, muscle = w.muscle, real = w.real)
    /** The clothes of [i] on whoever wears [w]. */
    private fun dressed(i: Int, w: SWear): SWear { val o = StreetPeople.spec(i)?.second ?: return w; fun z(v: Int) = v.coerceAtLeast(0)
        return w.copy(doll = null, top = o.top.takeIf { it >= 0 } ?: w.top, low = o.low.takeIf { it >= 0 } ?: w.low, print = o.print, weave = o.weave, trim = z(o.trim), cut = z(o.cut), legs = z(o.legs), boots = z(o.boots), shoe = o.shoe, neck = z(o.neck), hat = z(o.hat), bag = z(o.bag), gem = z(o.gem), glass = z(o.glass)) }
    /** Somebody new altogether: a person with an outfit of their own, now and then an animal. */
    fun chance(set: StreetSet) { val r = java.util.Random(); if (r.nextInt(6) == 0) { set.beast = StreetBeasts.all[r.nextInt(StreetBeasts.all.size)].id; set.keep(); return }
        if (r.nextInt(5) > 0) { set.beast = -1; set.who = StreetSet.FIRST; set.wear = SWear(doll = StreetDoll.chance(r.nextInt(100000), r.nextInt(3) > 0, r.nextInt(3)), tall = .95f + r.nextFloat() * .1f); set.keep(); return }
        val i = StreetPeople.SHOWN + r.nextInt(StreetPeople.ALL - StreetPeople.SHOWN); set.beast = -1; set.who = i; set.wear = as0(i, SWear()).copy(skin = SWear.SKINS[r.nextInt(SWear.SKINS.size)], eyes = SWear.EYES[1 + r.nextInt(SWear.EYES.size - 1)], tall = .94f + r.nextFloat() * .12f, weight = r.nextFloat() * r.nextFloat() - .15f, muscle = r.nextFloat() * r.nextFloat()); set.keep() }

    @Composable fun BoxScope.Mirror(g: StreetPlay, set: StreetSet) {
        var w by remember { mutableStateOf(set.wear) }; var who by remember { mutableIntStateOf(set.who) }; var beast by remember { mutableIntStateOf(set.beast) }; var tab by remember { mutableIntStateOf(0) }; var web by remember { mutableStateOf(false) }; var open by remember { mutableStateOf("") }
        fun put(n: SWear) { w = n; set.wear = n }
        fun be(i: Int) { who = if (i >= CAST) StreetSet.FIRST else i; set.who = who; put(as0(i, w)) }
        val doll = w.doll; fun re(d: SDoll) { put(w.copy(doll = d)) }
        fun kind(b: Int) { beast = b; set.beast = b; if (b >= 0) tab = 0 }
        fun fresh() { w = set.wear; who = set.who; beast = set.beast }
        LaunchedEffect(tab, w.gem, beast) { g.closet = if (beast < 0 && tab in 2..4 && !(tab == 4 && (w.doll != null || w.gem in 6..8))) 2 else 1 }; DisposableEffect(Unit) { onDispose { set.keep() } }
        // whatever is chosen is kept by itself, a moment after
        LaunchedEffect(w, who, beast) { kotlinx.coroutines.delay(300); set.keep() }
        androidx.activity.compose.BackHandler { g.dressUp(false) }
        val wide = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
        Column((if (wide) Modifier.align(Alignment.CenterEnd).fillMaxHeight().statusBarsPadding().navigationBarsPadding().padding(10.dp).width(340.dp) else Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(10.dp).widthIn(max = 520.dp).fillMaxWidth().fillMaxHeight(.46f))
            .clip(RoundedCornerShape(26.dp)).background(Color(0xF2101214)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false) } }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (t in 0..6) if (beast < 0 || t == 0) Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (tab == t) Color.White else line).clickable { tab = t }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) { val c = if (tab == t) Color.Black else Color.White; when (t) { 0 -> PIcon("person", c, 20.dp); else -> MapGlyph(arrayOf("", "hanger", "facelook", "hairdo", "hatlook", "shirt", "trousers")[t], c, 20.dp) } }
                Round(line, "shuffle") { chance(set); fresh() }; if (beast < 0) Box(Modifier.size(36.dp).clip(CircleShape).background(line).clickable { web = true }, contentAlignment = Alignment.Center) { MapGlyph("market", Color.White, 20.dp) } }
            val lady = StreetPeople.woman(who); fun own(k: Int, v: Int) = if (v >= 0) v else StreetPeople.own(k, who)
            val hd = if (w.hairdo >= 0) w.hairdo else StreetPeople.hairdoOf(who); val near = w.copy(tall = 1f, weight = 0f, muscle = 0f)
            // what cannot be seen in a picture is left out of its name, so that it is not drawn again for nothing
            val face = near.copy(low = 0, legs = 0, boots = 0, shoe = 0, bag = 0, weave = 0); val low = near.copy(hat = 0, glass = 0, face = 0, eyes = 0, paint = 0, tone = 0, hairdo = 0, hair = 0f)
            val state = rememberLazyGridState(); LaunchedEffect(tab, beast < 0) { state.scrollToItem(0) }
            LazyVerticalGrid(GridCells.Adaptive(if (tab < 2) 66.dp else 74.dp), Modifier.weight(1f).fillMaxWidth(), state, horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                when (tab) {
                    0 -> { full("kinds") { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) { val b = StreetBeasts.of(beast)
                            for ((k, at) in listOf(-1, 0, 20, 40).withIndex()) { val now = when (k) { 0 -> beast < 0 && doll == null; else -> beast in at until at + 20 }; Box(Modifier.weight(1f).aspectRatio(1.25f)) { Shot(g, if (k == 0) SPose(if (doll == null) who else 0, if (doll == null) face else SWear(), 1) else SPose(0, SWear(), 0, if (now && b != null) b.id else at), now, Modifier.fillMaxSize()) { if (!now) { if (k == 0) { kind(-1); be(0) } else kind(at) } } } }
                            for (man in listOf(false, true)) { val now = beast < 0 && doll != null && doll.man == man; Box(Modifier.weight(1f).aspectRatio(1.25f)) { Shot(g, SPose(StreetSet.FIRST, SWear(doll = if (now) doll else if (man) StreetDoll.MEN[0].second else StreetDoll.SETS[0].second), 1), now, Modifier.fillMaxSize()) { if (!now) { kind(-1); be(CAST + if (man) StreetDoll.SETS.size else 0) } } } } } }
                        if (beast < 0 && doll != null) { val l = cast.indices.filter { cast[it].man == doll.man }; shots("q", g, l.size, l.indexOfFirst { cast[it] == doll }, .66f, { be(CAST + l[it]) }) { SPose(StreetSet.FIRST, SWear(doll = cast[l[it]]), 0) }
                            full("tall") { Slide({ PIcon("scale", Color.White, 20.dp) }, w.tall, .86f..1.12f, set) { put(w.copy(tall = it)) } }; 
                            val built = StreetBody.BUILDS.map { doll.copy(form = StreetBody.built(doll.form, it.second)) }; shots("build", g, built.size, built.indexOf(doll), .66f, { re(built[it]) }) { SPose(StreetSet.FIRST, SWear(doll = built[it]), 0) }
                            measures(StreetBody.BODY, doll.form, doll.man, set, open, { open = it }) { re(doll.copy(form = it)) } }
                        else if (beast < 0) { shots("p", g, folk.size, folk.indexOf(who), .66f, { be(folk[it]) }) { SPose(folk[it], as0(folk[it], SWear(skin = w.skin)), 0) }
                            full("tall") { Slide({ PIcon("scale", Color.White, 20.dp) }, w.tall, .86f..1.12f, set) { put(w.copy(tall = it)) } }; full("wide") { Slide({ MapGlyph("weight", Color.White, 20.dp) }, w.weight, -.6f..1f, set) { put(w.copy(weight = it)) } }; full("strong") { Slide({ MapGlyph("muscle", Color.White, 20.dp) }, w.muscle, 0f..1f, set) { put(w.copy(muscle = it)) } } }
                        else { val l = StreetBeasts.all.filter { it.id / 20 == beast / 20 }; shots("b${beast / 20}", g, l.size, l.indexOfFirst { it.id == beast }, 1f, { kind(l[it].id) }) { SPose(0, SWear(), 0, l[it].id) } } }
                    in 1..6 -> if (doll != null) with(StreetDollUi) { page(tab, doll, { d -> SPose(StreetSet.FIRST, SWear(doll = d), if (tab == 1) 0 else if (tab in 2..3) 1 else if (tab == 5) 2 else 3) }, { a, n, now, shape, pick, of -> shots(a, g, n, now, shape, pick, of) }, { k, c -> full(k, c) }, { s, p, f, to -> with(s) { measures(p, f, doll.man, set, open, { open = it }, to) } }, { n, now, pick, of -> Dots(n, now, pick, of) }, { d -> re(d) }) } else when (tab) {
                    1 -> { val l = sets[if (lady) 1 else 0]; shots("s", g, l.size, -1, .66f, { put(dressed(l[it], w)) }) { SPose(who, dressed(l[it], near), 0) } }
                    2 -> { shots("real", g, 2, w.real, 1f, { put(w.copy(real = it)) }) { SPose(who, face.copy(real = it, hat = 0, glass = 0), 1) }
                        shots("f", g, StreetShapes.PEOPLE, if (w.face >= 0) w.face else who, 1f, { put(w.copy(face = it)) }) { SPose(who, face.copy(face = it, hat = 0, glass = 0), 1) }
                        shots("m", g, SWear.PAINTS, w.paint.coerceAtLeast(0), 1f, { put(w.copy(paint = it)) }) { SPose(who, face.copy(paint = it, glass = 0), 1) }
                        full("eyes") { Dots(SWear.EYES.size, SWear.EYES.indexOf(w.eyes), { put(w.copy(eyes = SWear.EYES[it])) }) { SWear.EYES[it] } }
                        full("skin") { Dots(SWear.SKINS.size, SWear.SKINS.indices.minBy { kotlin.math.abs(SWear.SKINS[it] - w.skin) }, { put(w.copy(skin = SWear.SKINS[it])) }) { shade(StreetPeople.skinOf(who), SWear.SKINS[it]) } } }
                    3 -> { val order = if (lady) intArrayOf(16, 17, 18, 3, 15, 4, 6, 9, 11, 13, 5, 0, 1, 7, 8, 10, 2, 14) else intArrayOf(0, 1, 7, 8, 10, 13, 2, 14, 3, 16, 17, 18, 4, 15, 6, 9, 11, 5); shots("h", g, order.size, order.indexOf(hd), 1f, { put(w.copy(hairdo = order[it])) }) { SPose(who, face.copy(hairdo = order[it], hat = 0, glass = 0), 1) }
                        full("tones") { Dots(SWear.TONES.size, SWear.TONES.indexOf(w.tone), { put(w.copy(tone = SWear.TONES[it], hair = 0f)) }) { SWear.TONES[it] } }
                        shots("d", g, SWear.BEARDS, own(4, w.beard), 1f, { put(w.copy(beard = it)) }) { SPose(who, face.copy(beard = it, hat = 0, glass = 0), 1) } }
                    4 -> { shots("a", g, SWear.HATS, own(1, w.hat), 1f, { put(w.copy(hat = it)) }) { SPose(who, face.copy(hat = it), 1) }
                        shots("g", g, SWear.GLASSES, own(2, w.glass), 1f, { put(w.copy(glass = it)) }) { SPose(who, face.copy(glass = it), 1) }
                        shots("j", g, SWear.GEMS, w.gem.coerceAtLeast(0), 1f, { put(w.copy(gem = it)) }) { SPose(who, face.copy(gem = it, low = w.low), if (it == 6) 6 else if (it == 7 || it == 8) 7 else if (it == 4 || it == 5 || it == 9) 1 else 8) } }
                    5 -> { shots("c", g, SWear.CUTS, own(0, w.cut), .8f, { put(w.copy(cut = it)) }) { SPose(who, near.copy(cut = it, boots = 0, shoe = 0), 2) }
                        full("top") { Dots(SWear.TOPS.size, SWear.TOPS.indexOf(w.top), { put(w.copy(top = SWear.TOPS[it])) }) { SWear.TOPS[it] } }
                        shots("n", g, SWear.NECKS, w.neck.coerceAtLeast(0), .8f, { put(w.copy(neck = it)) }) { SPose(who, near.copy(neck = it, boots = 0, shoe = 0), 2) }
                        shots("r", g, SWear.PRINTS, w.print, .8f, { put(w.copy(print = it)) }) { SPose(who, near.copy(print = it, boots = 0, shoe = 0), 2) }
                        shots("t", g, SWear.TRIMS, w.trim.coerceAtLeast(0), .8f, { put(w.copy(trim = it)) }) { SPose(who, near.copy(trim = it, boots = 0, shoe = 0), 2) } }
                    else -> { shots("l", g, SWear.LEGS, w.legs.coerceAtLeast(0), .8f, { put(w.copy(legs = it)) }) { SPose(who, low.copy(legs = it), 3) }
                        full("low") { Dots(SWear.LOWS.size, SWear.LOWS.indexOf(w.low), { put(w.copy(low = SWear.LOWS[it])) }) { SWear.LOWS[it] } }
                        shots("w", g, SWear.WEAVES, w.weave.coerceAtLeast(0), .8f, { put(w.copy(weave = it)) }) { SPose(who, low.copy(weave = it), 3) }
                        shots("o", g, SWear.BOOTS, w.boots.coerceAtLeast(0), 1f, { put(w.copy(boots = it)) }) { SPose(who, low.copy(boots = it, print = 0, top = 0), 4) }
                        full("shoe") { Dots(SWear.SHOES.size, SWear.SHOES.indexOf(w.shoe), { put(w.copy(shoe = SWear.SHOES[it])) }) { SWear.SHOES[it] } }
                        shots("k", g, SWear.BAGS, own(3, w.bag), .8f, { put(w.copy(bag = it)) }) { SPose(who, near.copy(bag = it), 5) } } } } }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(on).clickable { set.keep(); g.dressUp(false) }.padding(vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) { PIcon("check", Color.White, 19.dp); Text(tr("Save", "Kaydet"), color = Color.White, fontSize = 15.sp) } }
        // the clothes shops of the web, paid with the game's money and put on
        if (web) with(StreetBuy) { DisposableEffect(Unit) { StreetStock.web(true); onDispose { StreetStock.web(false) } }; Counter(g, true) { web = false; fresh() } }
    }

    /** The telephone's list of who one can be: somebody by chance, the people, the cats, the dogs and the rest; [open] goes on to the wardrobe. */
    @Composable fun Cast(g: StreetPlay, set: StreetSet, open: () -> Unit) { var who by remember { mutableIntStateOf(set.who) }; var beast by remember { mutableIntStateOf(set.beast) }; fun fresh() { who = set.who; beast = set.beast }
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF1C1F24)).clickable { chance(set); fresh() }.padding(vertical = 11.dp), contentAlignment = Alignment.Center) { PIcon("shuffle", Color.White, 21.dp) }
                Box(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(on).clickable(onClick = open).padding(vertical = 11.dp), contentAlignment = Alignment.Center) { MapGlyph("hanger", Color.White, 21.dp) } }
            LazyVerticalGrid(GridCells.Adaptive(66.dp), Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                fun beasts(k: Int) { val l = StreetBeasts.all.filter { it.id / 20 == k }; shots("b$k", g, l.size, l.indexOfFirst { it.id == beast }, 1f, { set.beast = l[it].id; set.keep(); fresh() }) { SPose(0, SWear(), 0, l[it].id) } }
                fun people(k: String, l: List<Int>) = shots(k, g, l.size, if (beast < 0 && set.wear.doll == null) l.indexOf(who) else -1, .66f, { set.beast = -1; set.who = l[it]; set.wear = as0(l[it], set.wear); set.keep(); fresh() }) { SPose(l[it], as0(l[it], SWear()), 0) }
                shots("n", g, cast.size, if (beast < 0) cast.indexOf(set.wear.doll) else -1, .66f, { set.beast = -1; set.who = StreetSet.FIRST; set.wear = as0(CAST + it, set.wear); set.keep(); fresh() }) { SPose(StreetSet.FIRST, SWear(doll = cast[it]), 0) }; people("p", folk.take(12)); beasts(0); beasts(1); beasts(2); people("q", folk.drop(12)) } } }

    private fun LazyGridScope.full(key: String, c: @Composable () -> Unit) = item(key, { GridItemSpan(maxLineSpan) }) { c() }
    private fun LazyGridScope.shots(key: String, g: StreetPlay, n: Int, now: Int, shape: Float, pick: (Int) -> Unit, of: (Int) -> SPose) = items(n, { "$key$it" }, contentType = { 1 }) { i -> Shot(g, of(i), i == now, Modifier.fillMaxWidth().aspectRatio(shape)) { pick(i) } }
    @Composable private fun Round(c: Color, icon: String, go: () -> Unit) = Box(Modifier.size(36.dp).clip(CircleShape).background(c).clickable(onClick = go), contentAlignment = Alignment.Center) { PIcon(icon, Color.White, 19.dp) }
    @Composable private fun Slide(icon: @Composable () -> Unit, v: Float, r: ClosedFloatingPointRange<Float>, set: StreetSet, to: (Float) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { icon(); PSlider(v, to, r) { set.keep() } }

    /** One picture to choose; until a new one is drawn the one before it stays. */
    @Composable private fun Shot(g: StreetPlay, key: SPose, now: Boolean, size: Modifier, pick: () -> Unit) { val s = remember(key) { g.snap(key) }; DisposableEffect(s) { g.want(s, true); onDispose { g.want(s, false) } }; val last = remember { arrayOfNulls<android.graphics.Bitmap>(1) }; s.pic?.let { last[0] = it }
        val shape = RoundedCornerShape(16.dp); Box(size.clip(shape).background(Color(0xFF3B4049)).border(2.5.dp, if (now) on else Color.Transparent, shape).clickable(onClick = pick), contentAlignment = Alignment.Center) { val b = last[0]; if (b != null) { val im = remember(b) { b.asImageBitmap() }; Image(im, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } else PIcon("person", Color(0x40FFFFFF), 24.dp) } }

    /** How the shader darkens skin. */
    private fun shade(c: Int, k: Float): Int { fun h(s: Int, t: Float) = ((c shr s and 255) * (1 - k + k * t)).toInt().coerceIn(0, 255) shl s
            return h(16, .36f) or h(8, .29f) or h(0, .26f) }

    /** Colours to choose; one below 0 is the body's own. */
    @OptIn(ExperimentalLayoutApi::class)
    @Composable private fun Dots(n: Int, now: Int, pick: (Int) -> Unit, of: (Int) -> Int) = FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0 until n) { val c = of(i); Box(Modifier.size(33.dp).clip(CircleShape).border(2.dp, if (i == now) on else Color(0x33FFFFFF), CircleShape).clickable { pick(i) }.padding(4.dp).clip(CircleShape).background(if (c < 0) Color.Transparent else Color(0xFF000000 or c.toLong())), contentAlignment = Alignment.Center) { if (c < 0) PIcon("refresh", Color.White, 15.dp) } } }
}
