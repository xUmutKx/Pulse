package com.umutk.pulse.extras.maps

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.sinh
import kotlin.math.sin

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

    companion object {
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
    return dock
}

/** The foot of the column, from under what stands at its top down to the bottom edge; upright the whole width of the screen. */
@Composable
internal fun Modifier.dockFoot(d: MapDock): Modifier {
    if (!d.on) return fillMaxWidth()
    val top = with(LocalDensity.current) { d.top.toDp() }
    return padding(top = min(top, d.tall.dp * .62f)).width(d.whole)
}

/** The cards that rise from the bottom (a stop, a line, the buses, the pharmacies): in the column when the screen lies on its side, where they may be as tall as it. */
@Composable
internal fun BoxScope.DockCards(d: MapDock, content: @Composable BoxScope.() -> Unit) {
    val c = LocalConfiguration.current; val tall = d.tall
    // they measure themselves by the screen's height, a part of it: beside the map that part may be larger
    val own = remember(c, d.on, tall) { if (d.on) Configuration(c).apply { screenHeightDp = (tall * 1.7f).toInt() } else c }
    CompositionLocalProvider(LocalConfiguration provides own) {
        Box((if (d.on) Modifier.align(Alignment.BottomStart).dockFoot(d) else Modifier.fillMaxSize()), content = content)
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
