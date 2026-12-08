package com.umutk.pulse.watch.apps

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import com.umutk.pulse.watch.link.PhoneLink
import com.umutk.pulse.watch.ui.Chip
import com.umutk.pulse.watch.ui.Page
import com.umutk.pulse.watch.ui.RoundButton
import com.umutk.pulse.watch.ui.T
import com.umutk.pulse.watch.ui.W
import com.umutk.pulse.watch.ui.crown
import com.umutk.pulse.watch.ui.tick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Calendar
import java.util.Date

// ---- Calendar: the month as a round grid (the crown turns the months), the days with events marked, the day's events under it ------------------

private class Event(val title: String, val begin: Long, val end: Long, val allDay: Boolean, val color: Int)

private fun events(c: android.content.Context, from: Long, to: Long): List<Event> = runCatching {
    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also { ContentUris.appendId(it, from); ContentUris.appendId(it, to) }.build()
    c.contentResolver.query(uri, arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END, CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.DISPLAY_COLOR),
        null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { q ->
        val out = ArrayList<Event>()
        while (q.moveToNext()) out.add(Event(q.getString(0).orEmpty(), q.getLong(1), q.getLong(2), q.getInt(3) == 1, q.getInt(4)))
        out
    } ?: emptyList()
}.getOrDefault(emptyList())

private val MONTH_NAMES = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

@Composable
fun CalendarScreen() {
    val ctx = LocalContext.current
    var ok by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok = it }
    LaunchedEffect(Unit) { if (!ok) runCatching { ask.launch(Manifest.permission.READ_CALENDAR) } }
    var offset by remember { mutableIntStateOf(0) }
    val today = remember { Calendar.getInstance() }
    var picked by remember { mutableIntStateOf(today.get(Calendar.DAY_OF_MONTH)) }
    val month = remember(offset) { (today.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, offset); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) } }
    var list by remember { mutableStateOf<List<Event>>(emptyList()) }
    LaunchedEffect(offset, ok) {
        if (!ok) return@LaunchedEffect
        val end = (month.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        list = withContext(Dispatchers.IO) { events(ctx, month.timeInMillis, end.timeInMillis) }
    }
    fun dayOf(t: Long) = Calendar.getInstance().apply { timeInMillis = t }.let { if (it.get(Calendar.MONTH) == month.get(Calendar.MONTH)) it.get(Calendar.DAY_OF_MONTH) else -1 }
    val busy = list.map { dayOf(it.begin) }.toSet()
    val isThisMonth = offset == 0
    Page(showTime = false, glow = Color(0xFF00BFA5)) {
        ScalingLazyColumn(Modifier.fillMaxSize().crown(stepPx = 70f) { d -> offset += d; picked = 1; tick(ctx) }) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("‹", color = W.sub, size = 18.sp, modifier = Modifier.clickable { offset--; picked = 1 }.padding(8.dp))
                    T(MONTH_NAMES[month.get(Calendar.MONTH)] + " " + month.get(Calendar.YEAR), color = Color(0xFF64FFDA), size = 14.sp, weight = FontWeight.Bold)
                    T("›", color = W.sub, size = 18.sp, modifier = Modifier.clickable { offset++; picked = 1 }.padding(8.dp))
                }
            }
            item {
                // the grid: Monday first, seven narrow columns that fit the round middle
                val first = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
                val days = month.getActualMaximum(Calendar.DAY_OF_MONTH)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row { listOf("M", "T", "W", "T", "F", "S", "S").forEach { T(it, color = W.sub, size = 9.sp, align = TextAlign.Center, modifier = Modifier.width(22.dp)) } }
                    for (week in 0 until 6) {
                        if (week * 7 - first + 1 > days) break
                        Row {
                            for (d in 0 until 7) {
                                val n = week * 7 + d - first + 1
                                val todayHere = isThisMonth && n == today.get(Calendar.DAY_OF_MONTH)
                                Box(Modifier.size(22.dp).clip(CircleShape)
                                    .background(when { n == picked -> Color(0xFF00BFA5); todayHere -> Color(0xFF00BFA5).copy(alpha = .3f); else -> Color.Transparent })
                                    .clickable(enabled = n in 1..days) { picked = n }, contentAlignment = Alignment.Center) {
                                    if (n in 1..days) {
                                        T("$n", color = if (n == picked) Color.Black else if (d >= 5) Color(0xFFFF8A80) else W.text, size = 10.sp, weight = if (todayHere) FontWeight.Bold else FontWeight.Normal)
                                        if (n in busy && n != picked) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(3.dp).clip(CircleShape).background(Color(0xFFFFD740)))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val dayEvents = list.filter { dayOf(it.begin) == picked }
            item { T("$picked " + MONTH_NAMES[month.get(Calendar.MONTH)].take(3), color = W.sub, size = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
            if (!ok) item { Chip("Calendar", "🔓", "Allow") { runCatching { ask.launch(Manifest.permission.READ_CALENDAR) } } }
            else if (dayEvents.isEmpty()) item { T("—", color = W.sub, size = 13.sp) }
            items(dayEvents) { e ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF1C2430)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(4.dp).height(30.dp).clip(RoundedCornerShape(2.dp)).background(if (e.color != 0) Color(e.color) else Color(0xFF00BFA5)))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        T(e.title.ifBlank { "(no title)" }, size = 13.sp, weight = FontWeight.Medium, maxLines = 2)
                        T(if (e.allDay) "All day" else DateFormat.getTimeFormat(ctx).format(Date(e.begin)) + " – " + DateFormat.getTimeFormat(ctx).format(Date(e.end)), color = W.sub, size = 11.sp)
                    }
                }
            }
        }
    }
}

// ---- Remote: the phone in the hand of the watch: a round pad (volume, previous, next, play), and the phone's switches under it -------------------

@Composable
fun RemoteScreen() = NeedsLink {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var media by remember { mutableStateOf<JSONObject?>(null) }
    var status by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            PhoneLink.tryAsk(ctx, "media")?.let { media = it }
            PhoneLink.tryAsk(ctx, "status")?.let { status = it; Prefs.putInt("phoneBat", it.optInt("bat", -1)) }
            delay(2500L)
        }
    }
    fun send(t: String, b: JSONObject = JSONObject()) = scope.launch {
        tick(ctx); PhoneLink.tryAsk(ctx, t, b)
        PhoneLink.tryAsk(ctx, "media")?.let { media = it }; PhoneLink.tryAsk(ctx, "status")?.let { status = it }
    }
    fun cmd(c: String) = send("mcmd", JSONObject().put("c", c))
    var page by remember { mutableIntStateOf(0) }
    Page(showTime = false, glow = Color(0xFF2979FF)) {
        if (page == 0) Box(Modifier.fillMaxSize().crown { d -> cmd(if (d > 0) "volup" else "voldn") }) {
            // the pad: four arcs round a play button
            Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                val r = size.minDimension / 2; val sw = r * .36f
                for (k in 0 until 4) {
                    drawArc(Brush.sweepGradient(listOf(Color(0xFF243B6B), Color(0xFF16213A), Color(0xFF243B6B))), -135f + k * 90f + 3f, 84f, false,
                        Offset(sw / 2, sw / 2), Size(size.width - sw, size.height - sw), style = Stroke(sw))
                }
                drawCircle(Color.White.copy(alpha = .08f), r - sw, center, style = Stroke(2f))
                val vol = media?.let { it.optInt("vol").toFloat() / it.optInt("max", 1).coerceAtLeast(1) } ?: 0f
                drawArc(Color(0xFF448AFF), 135f, 270f * vol, false, Offset(2f, 2f), Size(size.width - 4f, size.height - 4f), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            }
            Box(Modifier.align(Alignment.TopCenter).padding(top = 18.dp).size(56.dp).clip(CircleShape).clickable { cmd("volup") }, contentAlignment = Alignment.Center) { T("🔊", size = 18.sp) }
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).size(56.dp).clip(CircleShape).clickable { cmd("voldn") }, contentAlignment = Alignment.Center) { T("🔉", size = 18.sp) }
            Box(Modifier.align(Alignment.CenterStart).padding(start = 18.dp).size(56.dp).clip(CircleShape).clickable { cmd("prev") }, contentAlignment = Alignment.Center) { T("⏮", size = 18.sp) }
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 18.dp).size(56.dp).clip(CircleShape).clickable { cmd("next") }, contentAlignment = Alignment.Center) { T("⏭", size = 18.sp) }
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(62.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF82B1FF), Color(0xFF2962FF)))).border(1.dp, Color.White.copy(alpha = .3f), CircleShape).clickable { cmd("toggle") },
                    contentAlignment = Alignment.Center) { T(if (media?.optBoolean("playing") == true) "⏸" else "▶", size = 22.sp) }
            }
            T(media?.optString("title").orEmpty().ifEmpty { "—" }, color = W.sub, size = 9.sp, maxLines = 1, align = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(top = 92.dp).width(110.dp))
            T("⋯", color = W.text, size = 16.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).clickable { page = 1 }.padding(6.dp))
        } else {
            androidx.activity.compose.BackHandler { page = 0 }
            val s = status
            ScalingLazyColumn(Modifier.fillMaxSize()) {
                item { T(s?.optString("name") ?: PhoneLink.phoneName, color = Color(0xFF82B1FF), size = 14.sp, weight = FontWeight.Bold) }
                item { T("${s?.optInt("bat", -1) ?: -1}%" + if (s?.optBoolean("chg") == true) " ⚡" else "", color = W.sub, size = 12.sp) }
                item { Chip("Mute", "🔇", tint = Color(0xFF546E7A)) { cmd("mute") } }
                item { Chip("Camera", "📷", "Open on the phone", tint = Color(0xFFFF6D00)) { send("open", JSONObject().put("what", "camera")) } }
                item { Chip("Take a photo", "⭕", "Shutter", tint = Color(0xFFD50000)) { send("open", JSONObject().put("what", "shutter")) } }
                item { val on = s?.optBoolean("torch") == true; Chip("Flashlight", "🔦", if (on) "On" else "Off", tint = Color(0xFFFFAB00)) { send("torch", JSONObject().put("on", !on)) } }
                item { val on = s?.optBoolean("find") == true; Chip(if (on) "Stop ringing" else "Find my phone", "🔔", tint = Color(0xFFFF1744)) { send("find", JSONObject().put("on", !on)) } }
                item {
                    val m = s?.optInt("ringer", 2) ?: 2
                    Chip("Ringer", "🔊", when (m) { 0 -> "Silent"; 1 -> "Vibrate"; else -> "Sound" }, tint = Color(0xFF00BFA5)) { send("ringer", JSONObject().put("m", (m + 2) % 3)) }
                }
                item { Chip("Slides", "🖥", "Next / previous with the pad", tint = Color(0xFF6200EA)) { page = 2 } }
            }
        }
        if (page == 2) {
            androidx.activity.compose.BackHandler { page = 1 }
            Row(Modifier.fillMaxSize().background(Color.Black), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                RoundButton("◀", size = 70.dp, color = Color(0xFF311B92)) { send("key", JSONObject().put("k", "left")) }
                RoundButton("▶", size = 70.dp, color = Color(0xFF6200EA)) { send("key", JSONObject().put("k", "right")) }
            }
        }
    }
}
