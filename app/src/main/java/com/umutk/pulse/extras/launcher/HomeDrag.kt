package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.umutk.pulse.T
import kotlin.math.abs

/**
 * The one drag of the launcher's home. The home grid's items and the apps of the apps list (drawer) are picked up by the same code:
 * a long press picks the thing up, a release without moving opens its menu, a move carries it. Carried out of the drawer, the drawer
 * steps aside (it stays composed, see-through, so the finger's gesture goes on) and the home grid puts the app where it is dropped.
 */
internal object HomeDrag {
    /** The key of the carried thing ("app:<pkg>" or "f:<id>"); null = nothing is carried. */
    var key by mutableStateOf<String?>(null)
    /** The finger in window (root) coordinates, and how far it has moved (px). */
    var finger by mutableStateOf(Offset.Zero)
    var moved by mutableFloatStateOf(0f)
    /** The picture that follows the finger. */
    var picture by mutableStateOf<LaunchApp?>(null)
    /** An app carried out of the drawer: it is not on the home yet. */
    var outside by mutableStateOf<LaunchApp?>(null)
    /** The drawer is see-through while one of its apps is carried over the home. */
    var drawerHidden by mutableStateOf(false)
    /** Set by the home grid while it is on screen: puts the carried thing down. False when it did not take it. */
    var homeDrop: (() -> Boolean)? = null

    fun clear() { key = null; picture = null; outside = null; drawerHidden = false; moved = 0f }
}

/**
 * The shared pick-up gesture: [key] names the item, [app] is drawn under the finger. [onDrop] runs when the finger lifts after a move;
 * [onMenu] runs when the finger is held still (while it is still down). [fromDrawer]: the item is an app of the drawer, which hides once the app has moved away.
 */
internal fun Modifier.homeDrag(key: String, app: LaunchApp, fromDrawer: Boolean, onMenu: () -> Unit, onDrop: () -> Unit): Modifier = composed {
    val view = LocalView.current
    val density = LocalDensity.current.density
    var bounds by remember { mutableStateOf(Rect.Zero) }
    onGloballyPositioned { bounds = it.boundsInRoot() }
        .pointerInput(key, fromDrawer) {
            // a short hold arms the pick-up: moved after it, the app is carried at once (no second press); held still longer,
            // the menu opens while the finger is down, like a context menu. A move before the hold is the list's own scroll.
            val slop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val t0 = System.currentTimeMillis()
                val arm = 200L; val menuAt = 500L
                var dragging = false; var menu = false
                var pos = down.position; var last = down.position
                while (true) {
                    val dt = System.currentTimeMillis() - t0
                    val wait = if (dragging || menu) Long.MAX_VALUE else if (dt < arm) arm - dt else (menuAt - dt).coerceAtLeast(1L)
                    val ev = if (wait == Long.MAX_VALUE) awaitPointerEvent(PointerEventPass.Initial) else withTimeoutOrNull(wait) { awaitPointerEvent(PointerEventPass.Initial) }
                    val now = System.currentTimeMillis() - t0
                    if (ev == null) {
                        // the timer ran out with the finger still: past the menu time the menu opens
                        if (now >= menuAt && !dragging && !menu) {
                            menu = true
                            if (LauncherPrefs.haptic) view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                            LauncherSession.pressAt = bounds.topLeft + pos
                            onMenu()
                        }
                        continue
                    }
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    pos = ch.position
                    if (!ch.pressed) {
                        if (dragging) { ch.consume(); onDrop() } else if (menu) ch.consume()
                        break
                    }
                    if (menu) { ch.consume(); continue }
                    val far = (ch.position - down.position).getDistance() > slop
                    if (!dragging) {
                        if (now < arm) { if (far) break else continue }   // moved before the hold: a scroll or a swipe, not ours
                        ch.consume()   // held: the list does not scroll under the finger
                        if (!far) continue
                        dragging = true
                        if (LauncherPrefs.haptic) view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                        HomeDrag.key = key; HomeDrag.moved = 0f; HomeDrag.picture = app
                        HomeDrag.finger = bounds.topLeft + ch.position
                        HomeDrag.outside = if (fromDrawer) app else null
                        last = ch.position
                        continue
                    }
                    val d = ch.position - last; last = ch.position
                    ch.consume(); HomeDrag.finger += d; HomeDrag.moved += abs(d.x) + abs(d.y)
                    if (fromDrawer && HomeDrag.moved > 24f * density) HomeDrag.drawerHidden = true
                }
            }
        }
}

/** Puts an app carried out of the drawer on the home: the home grid takes it where it was dropped, else it joins the home's things. */
internal fun dropFromDrawer(ctx: android.content.Context) {
    val app = HomeDrag.outside
    val took = HomeDrag.homeDrop?.invoke() ?: false
    if (!took && app != null) placeOnHome(ctx, app)
    HomeDrag.clear()
    LauncherSession.startOpen = false
}

/** The app is shown on the home: no longer hidden there, and (when the home shows only what was put on it) added to the home's things. */
internal fun placeOnHome(ctx: android.content.Context, app: LaunchApp) {
    LauncherPrefs.homeHidden = LauncherPrefs.homeHidden - app.pkg
    val link = "app:" + app.pkg
    if (!LauncherPrefs.homeApps && link !in LauncherPrefs.links) LauncherPrefs.links = LauncherPrefs.links + link
    LauncherPrefs.save(ctx)
}

/** The carried picture, over everything, under the finger. */
@Composable
internal fun HomeDragLayer(iconDp: Int) {
    val app = HomeDrag.picture ?: return
    if (HomeDrag.key == null) return
    val density = LocalDensity.current.density
    val sz = iconDp * 1.2f
    Box(Modifier.offset { IntOffset((HomeDrag.finger.x - sz * density / 2f).toInt(), (HomeDrag.finger.y - sz * density / 2f).toInt()) }.size(sz.dp).alpha(.92f)) {
        LaunchAppPicture(app, sz.dp, T.panel, T.text)
    }
}
