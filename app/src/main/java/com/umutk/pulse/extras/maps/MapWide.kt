package com.umutk.pulse.extras.maps

import android.content.res.Configuration
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.sin
import kotlin.math.sinh
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

/**
 * A screen lying on its side: the search and the sheets stand in one column at the left, from the top of the screen to its foot, and all the rest is the map.
 * The map goes on behind the column, but its middle (the person, the place, the way) is the middle of the part that is free. Upright nothing changes.
 */
internal class MapDock(val on: Boolean, val width: Dp) {
    /** The map's height. */
    var tall by mutableIntStateOf(0)
    /** How much of the column's top is taken (the search box, from and to, the turn card), in pixels. */
    var top by mutableIntStateOf(0)
    /** The sheet was pulled down: only its foot is left, with the name and the button that starts the way. */
    var down by mutableStateOf(false)
    val whole: Dp get() = width + 20.dp
    /** The column was swiped off the left edge: the map has the whole screen, a small tab at the edge brings it back. */
    var away by mutableStateOf(false)
    /** The finger is moving it. */
    var held by mutableStateOf(false)
    /** How far it stands out of its place, in pixels (0 or less). */
    var slid by mutableFloatStateOf(0f)
    /** What the column takes of the screen's width now. */
    val taken: Dp get() = if (on && !away) whole else 0.dp
    /** The finger is off after [far] pixels: a clear pull sends the column off or fetches it, a short one leaves it where it was. */
    fun rest(far: Float, px: Float) { if (far < -44 * px) away = true else if (far > 28 * px) away = false; held = false }

    companion object {
        /** The screen lies on its side, whether the column is in sight or not. */
        @Volatile var wide = false

        /** The width at the left that the column covers, in pixels; 0 when the screen stands upright. */
        @Volatile var side = 0

        /** The camera takes in all of [pts] beside the column. Only for a screen on its side: upright each caller has its own margins. */
        fun fit(m: MapLibreMap, pts: List<LatLng>, ms: Int) {
            if (pts.isEmpty()) return
            fun x(lon: Double) = (lon + 180) / 360
            fun y(lat: Double): Double { val s = sin(Math.toRadians(lat.coerceIn(-85.0, 85.0))); return .5 - ln((1 + s) / (1 - s)) / (4 * PI) }
            val x0 = pts.minOf { x(it.longitude) }; val x1 = pts.maxOf { x(it.longitude) }; val y0 = pts.minOf { y(it.latitude) }; val y1 = pts.maxOf { y(it.latitude) }
            val d = android.content.res.Resources.getSystem().displayMetrics.density.toDouble()
            // the buttons at the right and as much at the left stay free, and a little above and below
            val w = (m.width - side) / d - 2 * 78; val h = m.height / d - 2 * 44; if (w < 40 || h < 40) return
            val tilt = m.cameraPosition.tilt.coerceAtMost(45.0)
            val z = minOf(log2(w / (512 * (x1 - x0).coerceAtLeast(1e-9))), log2(h / (512 * (y1 - y0).coerceAtLeast(1e-9)))) - tilt / 90
            val my = (y0 + y1) / 2; val mid = LatLng(Math.toDegrees(atan(sinh(PI * (1 - 2 * my)))), (x0 + x1) / 2 * 360 - 180)
            runCatching { m.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder().target(mid).zoom(z.coerceIn(2.0, 17.5)).tilt(tilt).bearing(0.0).padding(doubleArrayOf(side.toDouble(), 0.0, 0.0, 0.0)).build()), ms) }
        }
    }
}

/** The column for a map of this size ([box] in pixels; not measured yet: the screen's own size). */
@Composable
internal fun rememberMapDock(box: IntSize): MapDock {
    val c = LocalConfiguration.current; val d = LocalDensity.current.density
    val w = if (box.width > 0) (box.width / d).toInt() else c.screenWidthDp; val h = if (box.height > 0) (box.height / d).toInt() else c.screenHeightDp
    val on = w >= 560 && w > h * 1.15f; val col = (w * .37f).toInt().coerceIn(290, 380)
    val dock = remember(on, col) { MapDock(on, col.dp) }
    SideEffect { if (dock.tall != h) dock.tall = h }
    // let go: it glides to the side it was pulled to
    LaunchedEffect(dock, dock.away, dock.held) {
        if (!dock.held) animate(dock.slid, if (dock.away) -dock.whole.value * d else 0f, animationSpec = tween(220)) { v, _ -> dock.slid = v }
    }
    return dock
}

/** The foot of the column, from under what stands at its top down to the bottom edge; upright the whole width of the screen. */
@Composable
internal fun Modifier.dockFoot(d: MapDock): Modifier {
    if (!d.on) return fillMaxWidth()
    val top = with(LocalDensity.current) { d.top.toDp() }
    return padding(top = min(top, d.tall.dp * .62f)).width(d.whole)
}

/** A part of the column: it moves with the others, and a sideways pull on it (where nothing of its own slides sideways) takes the whole column along. */
@Composable
internal fun Modifier.dockSlide(d: MapDock): Modifier {
    if (!d.on) return this
    val px = LocalDensity.current.density
    // a row that could slide sideways but has nothing more to show hands the pull on to the column; one that did move keeps it to itself
    val row = remember(d, px) { object : NestedScrollConnection {
        var far = 0f; var own = false
        fun by(x: Float): Offset { far += x; d.slid = (d.slid + x).coerceIn(-d.whole.value * px, 0f); return Offset(x, 0f) }
        override fun onPreScroll(available: Offset, source: NestedScrollSource) = if (source == NestedScrollSource.UserInput && d.held && far != 0f && available.x != 0f) by(available.x) else Offset.Zero
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            if (consumed.x != 0f) own = true
            if (own || available.x >= 0f) return Offset.Zero
            d.held = true; return by(available.x)
        }
        override suspend fun onPreFling(available: Velocity): Velocity {
            val mine = far != 0f; if (mine) { d.rest(far, px); far = 0f }; own = false
            return if (mine) available else Velocity.Zero
        }
    } }
    return graphicsLayer { translationX = d.slid }.nestedScroll(row).dockPull(d)
}

private fun Modifier.dockPull(d: MapDock) = pointerInput(d) {
    val full = d.whole.toPx(); var far = 0f
    detectHorizontalDragGestures(onDragStart = { far = 0f; d.held = true }, onDragCancel = { d.held = false }, onDragEnd = { d.rest(far, density) }) { c, x -> c.consume(); far += x; d.slid = (d.slid + x).coerceIn(-full, 0f) }
}

/** The small tab at the column's edge: a tap or a pull sends the column off the screen and brings it back. [say]: a word for the person, whose own place went with the column. */
@Composable
internal fun BoxScope.DockTab(d: MapDock, show: Boolean, say: String, glass: Color, ink: Color) {
    if (!d.on || !(show || d.away || d.held)) return
    Box(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(bottom = 14.dp).offset { IntOffset((d.width + 10.dp).roundToPx() + d.slid.toInt().coerceAtLeast(-(d.width + 10.dp).roundToPx()), 0) }
        // (at the edge the phone's own back gesture would take the pull)
        .systemGestureExclusion().size(width = 34.dp, height = 56.dp).dockPull(d).clickable(remember { MutableInteractionSource() }, null) { d.away = !d.away }, contentAlignment = Alignment.CenterStart) {
        Box(Modifier.size(width = 22.dp, height = 56.dp).clip(RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)).background(glass), contentAlignment = Alignment.Center) { PIcon("up", ink, 16.dp, Modifier.rotate(if (d.away) 90f else -90f)) }
    }
    if (d.away && say.isNotBlank()) Text(say, color = Color.White, fontSize = 13.sp, modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp).clip(RoundedCornerShape(50)).background(Color(0xCC000000)).padding(horizontal = 14.dp, vertical = 6.dp))
}

/** A panel at the left that a pull to the left shuts. */
@Composable
internal fun Modifier.slideShut(on: Boolean, shut: () -> Unit): Modifier {
    if (!on) return this
    var x by remember { mutableFloatStateOf(0f) }; var held by remember { mutableStateOf(false) }; val done by rememberUpdatedState(shut)
    LaunchedEffect(held) { if (!held && x != 0f) animate(x, 0f, animationSpec = tween(180)) { v, _ -> x = v } }
    return graphicsLayer { translationX = x }.pointerInput(Unit) {
        detectHorizontalDragGestures(onDragStart = { held = true }, onDragCancel = { held = false }, onDragEnd = { if (x < -44.dp.toPx()) done() else held = false }) { c, dx -> c.consume(); x = (x + dx).coerceAtMost(0f) }
    }
}

/** The cards that rise from the bottom (a stop, a line, the buses, the pharmacies): in the column when the screen lies on its side, where they may be as tall as it. */
@Composable
internal fun BoxScope.DockCards(d: MapDock, content: @Composable BoxScope.() -> Unit) {
    val c = LocalConfiguration.current; val tall = d.tall
    // they measure themselves by the screen's height, a part of it: beside the map that part may be larger
    val own = remember(c, d.on, tall) { if (d.on) Configuration(c).apply { screenHeightDp = (tall * 1.7f).toInt() } else c }
    CompositionLocalProvider(LocalConfiguration provides own) {
        Box((if (d.on) Modifier.align(Alignment.BottomStart).dockFoot(d).dockSlide(d) else Modifier.fillMaxSize()), content = content)
    }
}

/** What is left of a sheet that was pulled down: the name, how long and how far, and the button that goes on. */
@Composable
internal fun DockSlim(name: String, told: String, ink: Color, button: String?, go: () -> Unit, close: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(name, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (told.isNotBlank()) Text(told, color = ink.copy(alpha = .75f), fontSize = 12.5.sp, maxLines = 1)
        }
        if (button != null) PButton(button) { go() }
        Box(Modifier.size(36.dp).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 16.dp) }
    }
}
