package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.tr
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Shandu the buffalo and Gendu the rhinoceros: two guards in black suits who stand by the desktop's assistant, walk, sit, wave and talk to each other. */
internal object Guards {
    fun on(look: String) = look in LINUX_LOOKS && LauncherPrefs.lxOn("guards.on", false)
    fun size() = when (LauncherPrefs.lxStr("guards.size", "m")) { "s" -> 84f; "l" -> 178f; else -> 126f }
    fun chatty() = LauncherPrefs.lxOn("guards.talk", true)
    fun name(who: Int) = if (who == 0) "Shandu" else "Gendu"
    /** What each is saying ("" nothing): Shandu, Gendu, the assistant. */
    var says by mutableStateOf(listOf("", "", ""))
    /** Bumped to make one of them wave. */
    var waves by mutableStateOf(listOf(0, 0))
    private var busy = false

    /** [who]: 0 Shandu, 1 Gendu, 2 the assistant they guard. */
    class Line(val who: Int, val en: String, val tr: String)
    val SCENES: List<List<Line>> = listOf(
        listOf(Line(0, "Boss, we are on duty!", "Patron, görev başındayız!"), Line(1, "What is the plan today?", "Bugün program ne?"), Line(2, "Shandu, Gendu, all well?", "Shandu, Gendu, her şey yolunda mı?"), Line(0, "All under control!", "Her şey kontrol altında!")),
        listOf(Line(1, "The desktop looks great today.", "Masaüstü bugün pek güzel."), Line(0, "Stand up straight, Gendu!", "Dik dur Gendu!"), Line(1, "Mind your own job, Shandu!", "Sen kendi işine bak Shandu!"), Line(2, "Are you two at it again?", "Yine mi başladınız?")),
        listOf(Line(1, "Boss, is there a new mission?", "Patron, yeni görev var mı?"), Line(0, "Your word is an order!", "Emriniz başım üstüne!"), Line(1, "A royal entrance, then!", "O zaman kral gibi giriş!"), Line(2, "A little discipline, Gendu.", "Biraz disiplin Gendu."), Line(1, "Yes, boss.", "Tamam patron.")),
        listOf(Line(0, "Someone is here!", "Biri geldi!"), Line(1, "Hello and welcome!", "Merhaba, hoş geldin!")),
        listOf(Line(1, "May I say something too?", "Ben de bir şey söyleyebilir miyim?"), Line(2, "Go on, say it.", "Söyle bakalım."), Line(1, "I forgot it.", "Unuttum.")),
        listOf(Line(1, "Tell us a joke, boss!", "Patron bir fıkra anlat!"), Line(0, "Duty first, Gendu.", "Önce görev Gendu."), Line(1, "A laugh is part of it.", "Gülmek de işin parçası.")),
        listOf(Line(0, "Who goes there?", "Kim var orada?"), Line(1, "It is the mouse pointer.", "Fare imleci."), Line(0, "Has it got a pass?", "Kartı var mı?")),
        listOf(Line(1, "Your horns are in my way.", "Boynuzların önümü kapatıyor."), Line(0, "Look who is talking.", "Diyene bak hele.")),
        listOf(Line(0, "Why the sunglasses indoors?", "İçeride neden gözlük takıyoruz?"), Line(1, "The screen is bright.", "Ekran parlak.")),
        listOf(Line(1, "I counted all the icons.", "Bütün simgeleri saydım."), Line(0, "How many?", "Kaç tane?"), Line(1, "Enough.", "Yeterince.")),
        listOf(Line(0, "The recycle bin moved.", "Çöp kutusu kıpırdadı."), Line(1, "That was my foot.", "O benim ayağımdı.")),
        listOf(Line(0, "We are always on your team!", "Biz hep senin takımındayız!"), Line(2, "Then let us get to work!", "Hadi o zaman, iş başına!")))
    private val OWN = listOf(
        listOf(Line(0, "Nobody gets past me.", "Benden kimse geçemez."), Line(0, "Ready when you are.", "Sen hazırsan ben hazırım."), Line(0, "I am not asleep. The glasses hide it.", "Uyumuyorum. Gözlükten belli olmuyor."), Line(0, "This suit is custom made.", "Bu takım özel dikim.")),
        listOf(Line(1, "Hello, friend!", "Selam dostum!"), Line(1, "Careful, the horn is real.", "Dikkat, boynuz gerçek."), Line(1, "Is it lunch yet?", "Öğle yemeği olmadı mı?"), Line(1, "Best desktop I ever guarded.", "Koruduğum en güzel masaüstü.")))

    fun wave(who: Int) { waves = waves.mapIndexed { i, v -> if (i == who) v + 1 else v } }
    /** Plays the lines one after the other, read aloud when the assistant's voice is on; the assistant's own only while there is one. */
    suspend fun play(c: Context, l: List<Line>) {
        if (busy) return; busy = true
        try { for (q in l) { if (q.who == 2 && (!DeskBuddy.on() || DeskBuddy.hidden)) continue; val t = tr(q.en, q.tr); says = List(3) { if (it == q.who) t else "" }; DeskBuddy.say(c, t, when (q.who) { 0 -> "shandu"; 1 -> "gendu"; else -> DeskBuddy.kind() }); delay(1500L + t.length * 60L) } }
        finally { says = listOf("", "", ""); busy = false }
    }
    suspend fun one(c: Context, who: Int) = play(c, listOf(OWN[who].random()))
}

@Composable
internal fun GuardsLayer(look: String) {
    if (!Guards.on(look) || LauncherSession.startOpen || deskCovered(look)) return
    val ctx = LocalContext.current; val side = Guards.size()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val den = ctx.resources.displayMetrics.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val s = side * den * 1.2f
        val floor = h - ((if (RingBar.alone(look) && look != "ubuntu") 6f else 46f) + if (RingBar.on(look)) 14f else if (linuxDockOn(look)) 46f else if (FloatBar.on(look)) 20f else 0f) * den
        val at = remember(w, h, side) { Array(2) { floatArrayOf(if (it == 0) -s else w, floor - s) } }
        for (who in 0..1) Guard(who, side, s, w, floor, den, at)
        if (Guards.chatty()) LaunchedVisible(Unit) { var last = -1; delay(6000); while (true) { if (!DeskBuddy.chat && !DeskBuddy.voicing) { var i = Guards.SCENES.indices.random(); if (i == last) i = (i + 1) % Guards.SCENES.size; last = i; Guards.play(ctx, Guards.SCENES[i]) }; delay(60_000L + (Math.random() * 90_000).toLong()) } }
        if (DeskBuddy.on() && !DeskBuddy.hidden) BuddyBubble(Guards.says[2], look, BuddyDuo.at.x + DeskBuddy.sizeDp() * den / 2, BuddyDuo.at.y, w)
    }
}

@Composable
private fun Guard(who: Int, side: Float, s: Float, w: Float, floor: Float, den: Float, all: Array<FloatArray>) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val lite = SatSys.lite(ctx); val at = all[who]; val look = LauncherPrefs.look
    // 0 fall, 1 held, 2 what it does (0 stands, 1 walks, 3 looks about, 4 sits), 3 time left, 4 stride, 5 walking, 6 facing, 7 wave, 8 seated, 9 goal, 10 jaw, 11 wave time
    val st = remember(side) { FloatArray(12) }; val stage = remember(lite, side) { BodyStage(!lite, if (lite) .75f else 1f) }; var tick by remember { mutableIntStateOf(0) }
    val waved = Guards.waves[who]; androidx.compose.runtime.LaunchedEffect(waved) { if (waved > 0) st[11] = 2.2f }
    LaunchedVisible(w, side, lite, floor) {
        val ground = floor - s; if (at[0] <= -s + 1 || at[0] >= w - 1) { st[2] = 1f; st[3] = 60f; st[9] = home(who, s, w) }
        var last = withFrameNanos { it }; var t = who * 3.1f; val rnd = java.util.Random(); val gap = if (SatSys.saving(ctx)) 45_000_000L else if (lite) 30_000_000L else 0L
        while (true) { val now = withFrameNanos { it }; if (now - last < gap) continue; val dt = ((now - last) / 1e9f).coerceAtMost(.05f); last = now; t += dt; val held = st[1] > 0f; val talks = Guards.says[who].isNotEmpty(); val other = Guards.says[1 - who].isNotEmpty()
            if (!held) { if (at[1] < ground - .5f) { st[0] += 1500f * den * dt; at[1] = minOf(ground, at[1] + st[0] * dt) } else { at[1] = ground; st[0] = 0f } }
            st[3] -= dt; if (st[11] > 0f) st[11] -= dt
            if (!held && st[3] <= 0f && !talks) { val was = st[2].toInt(); val pick = if (was == 1) listOf(0, 0, 3).random() else listOf(0, 1, 3, 4).random(); st[2] = pick.toFloat()
                if (pick == 1) { st[9] = if (rnd.nextInt(3) > 0) home(who, s, w) + (rnd.nextFloat() - .5f) * s * .5f else rnd.nextFloat() * (w - s); st[9] = st[9].coerceIn(0f, maxOf(0f, w - s)); if (abs(st[9] + 0f - all[1 - who][0]) < s * .7f) st[9] = at[0]; st[3] = 40f } else st[3] = 5f + rnd.nextFloat() * 9f }
            val walking = !held && st[2] == 1f && !talks; var face = 0f
            if (walking) { val d = st[9] - at[0]; if (abs(d) < 3f) st[3] = 0f else { val v = s * .30f * dt; at[0] += d.coerceIn(-v, v); face = if (d > 0) 1.15f else -1.15f } }
            else if (talks || other) face = if (all[1 - who][0] > at[0]) .6f else -.6f
            fun ease(i: Int, to: Float, k: Float) { st[i] += (to - st[i]) * (1f - exp(-dt * k)) }
            ease(5, if (walking) 1f else 0f, 7f); ease(6, face, 5f); ease(7, if (st[11] > 0f || held) 1f else 0f, 7f); ease(8, if (st[2] == 4f && !held && !walking) 1f else 0f, 5f); ease(10, if (talks) .5f + .5f * sin(t * 15f) * sin(t * 6.3f) else 0f, 22f); st[4] += dt * 7.4f * st[5]
            val about = if (st[2] == 3f) sin(t * .9f) * .6f else sin(t * .37f + who) * .16f; val nod = if (talks) sin(t * 5f) * .06f else sin(t * .6f) * .03f
            val parts = GuardPose.parts(who, st[6], st[4], st[5], st[8], st[7], 1f - st[8], st[10], about * (1f - st[5] * .7f), nod, t)
            stage.list = parts.mapIndexed { i, q -> GlBodies.Piece(q.mesh, q.m, s / 2, s * .535f, s / 146f, q.o, over = i == 0) }; tick++ }
    }
    Box(Modifier.offset { tick; IntOffset(at[0].toInt(), at[1].toInt()) }.size((side * 1.2f).dp)
        .pointerInput(who) { detectTapGestures(onLongPress = { DesktopWindows.open("page:buddy", tr("Desktop assistant", "Masaüstü asistanı")) }, onDoubleTap = { st[2] = if (st[2] == 4f) 0f else 4f; st[3] = 14f }, onTap = { Guards.wave(who); scope.launch { Guards.one(ctx, who) } }) }
        .pointerInput(w, floor, side) { detectDragGestures(onDragStart = { st[1] = 1f }, onDragEnd = { st[1] = 0f; st[2] = 0f; st[3] = 6f }, onDragCancel = { st[1] = 0f }) { c, d -> c.consume(); at[0] = (at[0] + d.x).coerceIn(0f, maxOf(0f, w - s)); at[1] = (at[1] + d.y).coerceIn(0f, floor - s) } }) { GlView(stage, Modifier.fillMaxSize(), false) }
    if (Guards.says[who].isNotEmpty()) { tick; BuddyBubble(Guards.says[who], look, at[0] + s / 2, at[1] + s * .06f, w) }
}

/** Beside the assistant, one on each hand; without one, at the two sides of the desktop. */
private fun home(who: Int, s: Float, w: Float): Float { val b = DeskBuddy.on() && !DeskBuddy.hidden; val mid = if (b) BuddyDuo.at.x.coerceIn(s, maxOf(s, w - s)) else w / 2; val out = if (b) s * .95f else w * .30f; return (mid + (if (who == 0) -out else out) - (if (b) 0f else s / 2)).coerceIn(0f, maxOf(0f, w - s)) }
