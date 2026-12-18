package com.umutk.pulse.watch

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import com.umutk.pulse.watch.apps.Apps
import com.umutk.pulse.watch.ui.Chip
import com.umutk.pulse.watch.ui.Header
import com.umutk.pulse.watch.ui.Page
import com.umutk.pulse.watch.ui.RoundButton
import com.umutk.pulse.watch.ui.T
import com.umutk.pulse.watch.ui.W
import com.umutk.pulse.watch.ui.edge
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Date

/** The three pages of the home: quick controls (left), the time (middle, where it opens), every app (right). Dots at the bottom show the page. */
@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    val pager = rememberPagerState(initialPage = 1) { 3 }
    Box(Modifier.fillMaxSize().background(W.bg)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            when (page) {
                0 -> QuickPage(onOpen)
                1 -> FacePage(onOpen)
                else -> AppsPage(onOpen)
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(3) { i -> Box(Modifier.size(if (pager.currentPage == i) 7.dp else 5.dp).clip(CircleShape).background(if (pager.currentPage == i) W.text else W.sub.copy(alpha = .5f))) }
        }
    }
}

/** The watch face: ten faces (Glow, Classic, Ultra, Modular, Orbit, Neon and the Windows 11, 95, XP and 7 looks); a tap goes to the next, with the battery, steps, heart, phone and next event. */
@Composable
private fun FacePage(onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val now by produceState(System.currentTimeMillis()) { while (true) { value = System.currentTimeMillis(); delay(if (com.umutk.pulse.watch.apps.Prefs.int("face", 0) in setOf(0, 1, 4, 9)) 100L else 1000L) } }
    val info by produceState(FaceInfo(), now / 30_000L) { value = withContext(kotlinx.coroutines.Dispatchers.IO) { faceInfo(ctx) } }
    var face by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(com.umutk.pulse.watch.apps.Prefs.int("face", 0) % FACE_COUNT) }
    var shownName by androidx.compose.runtime.remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    Box(Modifier.fillMaxSize().background(W.bg).clickable { face = (face + 1) % FACE_COUNT; com.umutk.pulse.watch.apps.Prefs.putInt("face", face); shownName = System.currentTimeMillis() }) {
        WatchFace(face, now, info)
        if (now - shownName < 1200L) T(FACE_NAMES[face], color = W.accent, size = 13.sp, weight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))
    }
}

/** The battery of the watch, today's steps (from the Steps page's count), the last heart rate, the phone's battery and the next calendar event. */
internal fun faceInfo(ctx: android.content.Context): FaceInfo {
    val bat = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val l = bat?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1; val sc = bat?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val chg = (bat?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
    val P = com.umutk.pulse.watch.apps.Prefs
    val day = (System.currentTimeMillis() / 86_400_000L).toInt()
    val steps = if (P.int("stepsDay", -1) == day) P.int("stepsToday", -1) else -1
    val ev = runCatching {
        if (ctx.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED) return@runCatching ""
        val t = System.currentTimeMillis()
        val uri = android.provider.CalendarContract.Instances.CONTENT_URI.buildUpon().also { android.content.ContentUris.appendId(it, t); android.content.ContentUris.appendId(it, t + 2 * 86_400_000L) }.build()
        ctx.contentResolver.query(uri, arrayOf(android.provider.CalendarContract.Instances.TITLE, android.provider.CalendarContract.Instances.BEGIN), null, null, android.provider.CalendarContract.Instances.BEGIN + " ASC")?.use { c ->
            if (c.moveToFirst()) DateFormat.getTimeFormat(ctx).format(Date(c.getLong(1))) + "  " + c.getString(0).orEmpty() else ""
        } ?: ""
    }.getOrDefault("")
    return FaceInfo(if (l >= 0 && sc > 0) l * 100 / sc else -1, chg, steps, P.int("lastHeart", -1), P.int("phoneBat", -1), ev, DateFormat.is24HourFormat(ctx))
}

/** The quick controls: lit round buttons for what is used most. */
@Composable
private fun QuickPage(onOpen: (String) -> Unit) {
    Page(glow = androidx.compose.ui.graphics.Color(0xFF7C4DFF)) {
        Column(Modifier.align(Alignment.Center).padding(horizontal = edge()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                QuickButton("🎧", "music", onOpen); QuickButton("▶", "youtube", onOpen); QuickButton("🎮", "games", onOpen)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                QuickButton("🎛", "remote", onOpen); QuickButton("📱", "phone", onOpen); QuickButton("📅", "calendar", onOpen); QuickButton("🔦", "light", onOpen)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                QuickButton("🗺", "maps", onOpen); QuickButton("🔔", "notifs", onOpen); QuickButton("⏱", "stopwatch", onOpen); QuickButton("⚙", "settings", onOpen)
            }
        }
    }
}

@Composable
private fun QuickButton(icon: String, route: String, onOpen: (String) -> Unit) {
    Box(Modifier.clip(CircleShape).clickable { onOpen(route) }) { com.umutk.pulse.watch.ui.IconTile(icon, W.hue(route), 44.dp, 19.sp) }
}

/** Every app of the watch in a list that bends to the round screen; the crown scrolls it. */
@Composable
private fun AppsPage(onOpen: (String) -> Unit) {
    val state = rememberScalingLazyListState()
    Page {
        // a tap on the title switches between the round icons (three in a row) and the list
        var grid by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.umutk.pulse.watch.apps.Prefs.int("appsGrid", 1) == 1) }
        ScalingLazyColumn(modifier = Modifier.fillMaxSize(), state = state) {
            item { Box(Modifier.clickable { grid = !grid; com.umutk.pulse.watch.apps.Prefs.putInt("appsGrid", if (grid) 1 else 0) }) { Header("Apps") } }
            if (grid) items(Apps.all.chunked(3)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { app ->
                        Column(Modifier.size(width = 50.dp, height = 66.dp).clickable { onOpen(app.route) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            com.umutk.pulse.watch.ui.IconTile(app.icon, W.hue(app.route), 46.dp, 20.sp)
                            T(app.name, color = W.sub, size = 9.sp, align = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            } else items(Apps.all) { app -> Chip(app.name, icon = app.icon, secondary = app.about, tint = W.hue(app.route)) { onOpen(app.route) } }
        }
    }
}
