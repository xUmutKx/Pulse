package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.withContext
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.frame
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.umutk.pulse.produceStateVisible

/** Time and date at the top of the home screen; ticks every second so the minute is never late. */
@Composable
fun ClockHeader(modifier: Modifier) {
    val now by produceStateVisible(System.currentTimeMillis()) { while (true) { delay(1000); value = System.currentTimeMillis() } }
    val d = Date(now)
    val edge = LocalLauncherEdge.current
    val gctx = androidx.compose.ui.platform.LocalContext.current
    Column(modifier.pointerInput(Unit) {
        // a drag on the clock: up, down, left or right (each a setting)
        var sx = 0f; var sy = 0f
        detectDragGestures(onDragStart = { sx = 0f; sy = 0f }, onDragEnd = {
            val key = when {
                sy < -80f && kotlin.math.abs(sy) > kotlin.math.abs(sx) -> "clock_up"
                sy > 80f && kotlin.math.abs(sy) > kotlin.math.abs(sx) -> "clock_down"
                sx < -80f -> "clock_left"
                sx > 80f -> "clock_right"
                else -> null
            }
            if (key != null) runGesture(gctx, gxAction(key))
        }) { _, d -> sx += d.x; sy += d.y }
    }.padding(horizontal = maxOf(20.dp, edge), vertical = 12.dp)) {
        Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(d), color = T.text, fontSize = 44.sp, fontWeight = FontWeight.Light)
        Text(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(d), color = T.text, fontSize = 14.sp)
        // "At a glance": the next alarm, the next event of the calendar and the battery, in one quiet line
        if (LauncherPrefs.glance) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val line by produceStateVisible("") { while (true) { value = withContext(kotlinx.coroutines.Dispatchers.IO) { glanceLine(ctx) }; delay(30_000) } }
            if (line.isNotEmpty()) Text(line, color = T.text.copy(alpha = .75f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** The pieces of the "At a glance" line, joined with a dot: the next alarm clock, the next event of the calendar (when the calendar may be read), the battery while it is charging or low. */
private fun glanceLine(ctx: Context): String {
    val parts = ArrayList<String>()
    runCatching {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        am.nextAlarmClock?.let { parts.add("\u23F0 " + SimpleDateFormat("EEE HH:mm", Locale.getDefault()).format(Date(it.triggerTime))) }
    }
    if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) runCatching {
        val now = System.currentTimeMillis()
        val uri = android.provider.CalendarContract.Instances.CONTENT_URI.buildUpon().also { android.content.ContentUris.appendId(it, now); android.content.ContentUris.appendId(it, now + 24L * 3600_000L) }.build()
        ctx.contentResolver.query(uri, arrayOf(android.provider.CalendarContract.Instances.TITLE, android.provider.CalendarContract.Instances.BEGIN), null, null, android.provider.CalendarContract.Instances.BEGIN + " ASC")?.use { c ->
            if (c.moveToFirst()) parts.add(c.getString(0).orEmpty().take(24) + " " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(c.getLong(1))))
        }
    }
    runCatching {
        val b = ctx.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val pct = b?.let { 100 * it.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, 0) / it.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1) } ?: -1
        val plugged = (b?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        if (pct >= 0 && (plugged || pct <= 20)) parts.add((if (plugged) "\u26A1 " else "\uD83D\uDD0B ") + "$pct%")
    }
    return parts.joinToString("  \u00B7  ")
}

/** One dot per home page; the current one is larger and stronger. */
@Composable
fun PageDots(current: Int, count: Int, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            val on = i == current
            Box(Modifier.size(if (on) 7.dp else 5.dp).clip(CircleShape).background(T.text.copy(alpha = if (on) .9f else .4f)))
        }
    }
}

/** A round icon button over the home screen (settings, the apps list when the dock is hidden). */
@Composable
fun HomeChip(icon: String, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).background(T.panel.copy(alpha = .7f)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        PIcon(icon, T.text, 22.dp)
    }
}

/** Long press on empty home space opens the home sheet; the grid below still gets its taps and drags. */
fun Modifier.homeLongPress(onLong: () -> Unit): Modifier = composed {
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    onGloballyPositioned { origin = it.positionInRoot() }
        .pointerInput(onLong) {
            detectTapGestures(
                onLongPress = { if (LauncherPrefs.haptic) view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); LauncherSession.pressAt = origin + it; onLong() },
                onDoubleTap = { runGesture(ctx, LauncherPrefs.gDouble) },
            )
        }
        .rightClick({ origin }) { onLong() }
        .pointerInput(Unit) {
            // two fingers pinched in or spread out on the home (each a setting, nothing by default)
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var start = 0f; var done = false
                var mid0: androidx.compose.ui.geometry.Offset? = null
                do {
                    val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    val ps = ev.changes.filter { it.pressed }
                    if (ps.size >= 2 && !done) {
                        val d = (ps[0].position - ps[1].position).getDistance()
                        // two fingers moving the same way: a swipe up, down, left or right (each a setting)
                        val mid = (ps[0].position + ps[1].position) / 2f
                        val m0 = mid0
                        if (m0 == null) mid0 = mid
                        else if (start != 0f && kotlin.math.abs(d - start) < start * .25f) {
                            val dx = mid.x - m0.x; val dy = mid.y - m0.y
                            val act = when {
                                dy < -150f && kotlin.math.abs(dy) > kotlin.math.abs(dx) -> LauncherPrefs.gDualUp
                                dy > 150f && kotlin.math.abs(dy) > kotlin.math.abs(dx) -> LauncherPrefs.gDualDown
                                dx < -150f -> LauncherPrefs.gDualLeft
                                dx > 150f -> LauncherPrefs.gDualRight
                                else -> "none"
                            }
                            if (act != "none") { done = true; runGesture(ctx, act) }
                        }
                        if (start == 0f) start = d
                        else if (d < start * .6f && LauncherPrefs.gPinchIn != "none") { done = true; runGesture(ctx, LauncherPrefs.gPinchIn) }
                        else if (d > start * 1.6f && LauncherPrefs.gPinchOut != "none") { done = true; runGesture(ctx, LauncherPrefs.gPinchOut) }
                    }
                } while (ev.changes.any { it.pressed })
            }
        }
        .pointerInput(Unit) {
            // three fingers moving the same way: a swipe up, down, left or right (each a setting)
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var m0: androidx.compose.ui.geometry.Offset? = null; var done = false
                do {
                    val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    val ps = ev.changes.filter { it.pressed }
                    if (ps.size >= 3 && !done) {
                        val mid = ps.map { it.position }.reduce { a, b -> a + b } / ps.size.toFloat()
                        val s = m0
                        if (s == null) m0 = mid else {
                            val dx = mid.x - s.x; val dy = mid.y - s.y
                            val key = when {
                                dy < -140f && kotlin.math.abs(dy) > kotlin.math.abs(dx) -> "tri_up"
                                dy > 140f && kotlin.math.abs(dy) > kotlin.math.abs(dx) -> "tri_down"
                                dx < -140f -> "tri_left"
                                dx > 140f -> "tri_right"
                                else -> null
                            }
                            if (key != null && gxAction(key) != "none") { done = true; ps.forEach { it.consume() }; runGesture(ctx, gxAction(key)) }
                        }
                    }
                } while (ev.changes.any { it.pressed })
            }
        }
        .pointerInput(Unit) {
            // a long swipe on the home: down opens the notification shade, up opens the apps list (each is a setting)
            var total = 0f
            detectVerticalDragGestures(onDragStart = { total = 0f }, onDragEnd = {
                if (total > 140f) runGesture(ctx, LauncherPrefs.gDown) else if (total < -140f) runGesture(ctx, LauncherPrefs.gUp)
            }) { _, d -> total += d }
        }
}

/** Does what a gesture of the home was given (see [GESTURE_ACTIONS]). */
fun runGesture(ctx: Context, key: String) {
    when (key) {
        "lock" -> globalAction(ctx, android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        "shade" -> globalAction(ctx, android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        "quick" -> globalAction(ctx, android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
        "recents" -> globalAction(ctx, android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_RECENTS)
        "power" -> globalAction(ctx, android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
        "apps" -> LauncherSession.startOpen = true
        "news" -> LauncherSession.newsOpen = true
        "search" -> LauncherSession.searchOpen = true
        "settings" -> openLauncherSettings(ctx)
        "bigger" -> { LauncherPrefs.drawerColumns = (LauncherPrefs.drawerColumns - 1).coerceAtLeast(3); LauncherPrefs.save(ctx) }
        "smaller" -> { LauncherPrefs.drawerColumns = (LauncherPrefs.drawerColumns + 1).coerceAtMost(8); LauncherPrefs.save(ctx) }
    }
}

/** Asks Pulse's accessibility service (it lives in the main process, the launcher is a process of its own) to do a system action: lock the screen, open the shade. */
fun globalAction(ctx: Context, action: Int) {
    val on = android.provider.Settings.Secure.getString(ctx.contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
    val cover = android.content.ComponentName(ctx, com.umutk.pulse.features.CoverAccessibilityService::class.java).flattenToString()
    if (on.split(':').any { it.equals(cover, true) }) {
        ctx.sendBroadcast(Intent("com.umutk.pulse.action.GLOBAL").setPackage(ctx.packageName).putExtra("g", action))
        return
    }
    // the accessibility service is off (a settings change could turn it off): the shade still comes down, through the status bar itself, or root / Shizuku
    val notif = action == android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
    val quick = action == android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
    if (!notif && !quick) { ctx.sendBroadcast(Intent("com.umutk.pulse.action.GLOBAL").setPackage(ctx.packageName).putExtra("g", action)); return }
    val done = runCatching {
        @android.annotation.SuppressLint("WrongConstant") val sb = ctx.getSystemService("statusbar")
        sb!!.javaClass.getMethod(if (notif) "expandNotificationsPanel" else "expandSettingsPanel").invoke(sb); true
    }.getOrDefault(false)
    if (!done) kotlin.concurrent.thread { runCatching { com.umutk.pulse.extras.blackout.Privilege.run(if (notif) "cmd statusbar expand-notifications" else "cmd statusbar expand-settings") } }
}

/** A small menu beside the finger, like a right-click menu: to the right of the press, or to its left when there is no room. */
@Composable
fun ContextPopup(menuW: androidx.compose.ui.unit.Dp, menuH: androidx.compose.ui.unit.Dp, onDismiss: () -> Unit, above: Boolean = false, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val w = LocalWindowLook.current
    val d = androidx.compose.ui.platform.LocalDensity.current.density
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val at = LauncherSession.pressAt
    val sw = cfg.screenWidthDp * d; val sh = cfg.screenHeightDp * d
    val mw = menuW.value * d; val mh = menuH.value * d; val gap = 10f * d
    // [above]: the taskbar's menu opens right over the place that was held, as on Windows (centred on the finger, its foot on the bar)
    val x = (if (above) at.x - mw / 2f else if (at.x + gap + mw <= sw) at.x + gap else at.x - gap - mw).coerceIn(0f, (sw - mw).coerceAtLeast(0f))
    val y = (if (above) at.y - mh - gap * 2.4f else at.y - mh / 3f).coerceIn(0f, (sh - mh).coerceAtLeast(0f))
    androidx.compose.ui.window.Popup(
        alignment = Alignment.TopStart, offset = androidx.compose.ui.unit.IntOffset(x.toInt(), y.toInt()), onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true),
    ) {
        val sk = menuSkin(w.id, w.dark)
        if (sk == null) Column(Modifier.width(menuW).shadow(8.dp).background(w.panel).border(1.dp, w.line).padding(horizontal = 14.dp, vertical = 6.dp), content = content)
        else androidx.compose.runtime.CompositionLocalProvider(LocalMenuSkin provides sk) {
            // Windows 11: the menu is acrylic, the blurred desktop shows through it (as the taskbar and the flyouts)
            if (w.id == "win11") AcrylicBox("win11", (if (w.dark) androidx.compose.ui.graphics.Color(0xFF2C2C2C) else androidx.compose.ui.graphics.Color(0xFFF3F3F3)).copy(alpha = (.72f - LauncherPrefs.glass / 200f).coerceIn(.35f, .9f)),
                Modifier.width(menuW).shadow(sk.shadow, RoundedCornerShape(sk.radius)).border(sk.borderW, sk.border, RoundedCornerShape(sk.radius)), RoundedCornerShape(sk.radius), 30.dp,
                origin = androidx.compose.ui.geometry.Offset(x, y)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = sk.padH, vertical = sk.padV), content = content)
            }
            // each Windows look draws its own context menu: Windows 11 rounded and soft, 10 flat, 7 Aero with a gutter, XP and 95 the classic bar
            else Column(Modifier.width(menuW).shadow(sk.shadow, RoundedCornerShape(sk.radius)).clip(RoundedCornerShape(sk.radius)).background(sk.bg).border(sk.borderW, sk.border, RoundedCornerShape(sk.radius)).padding(horizontal = sk.padH, vertical = sk.padV), content = content)
        }
    }
}

/** Search field at the top of the apps list; it filters the names, nothing else is read. */
@Composable
fun DrawerSearch(query: String, onChange: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(40.dp).background(T.panel).frame(T).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PIcon("search", T.sub, 20.dp)
        Spacer(Modifier.width(8.dp))
        val fr = remember { androidx.compose.ui.focus.FocusRequester() }
        androidx.compose.runtime.LaunchedEffect(Unit) { if (LauncherPrefs.searchFocus) runCatching { fr.requestFocus() } }
        BasicTextField(query, onChange, singleLine = true, textStyle = TextStyle(color = T.text, fontSize = 15.sp),
            cursorBrush = SolidColor(Look.accent), modifier = Modifier.weight(1f).focusRequester(fr),
            decorationBox = { inner ->
                if (query.isEmpty()) Text(tr("Search apps", "Uygulama ara"), color = T.sub, fontSize = 15.sp)
                inner()
            })
    }
}

/** Dock pin list: the pinned apps, or the automatic first three when nothing is pinned. Max 5 pinned. */
fun togglePin(ctx: Context, pkg: String, auto: List<String>) {
    val base = LauncherPrefs.dock.ifEmpty { auto }.toMutableList()
    if (pkg in base) base.remove(pkg) else if (base.size < 5) base.add(pkg)
    LauncherPrefs.dock = base
    LauncherPrefs.save(ctx)
}

@Composable
internal fun ActionRow(icon: String, label: String, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    val sk = LocalMenuSkin.current
    if (sk != null) {
        Row(Modifier.fillMaxWidth().height(sk.rowH).clip(RoundedCornerShape(sk.rowRadius)).clickable(onClick = onClick).padding(horizontal = sk.rowPad), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(sk.gutter), contentAlignment = Alignment.CenterStart) { PIcon(icon, sk.text, sk.icon) }
            Text(label, color = sk.text, fontSize = sk.font, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        return
    }
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, tint, 22.dp)
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, fontSize = 15.sp)
    }
}
