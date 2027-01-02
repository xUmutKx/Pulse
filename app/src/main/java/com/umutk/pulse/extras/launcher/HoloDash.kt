package com.umutk.pulse.extras.launcher

import android.app.ActivityManager
import android.content.Context
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.delay

private val holoGlass = Color(0xB80A1420)
private val holoBlue = Color(0xFF38C8FF)

private fun Modifier.holoPanel() = clip(RoundedCornerShape(12.dp)).background(holoGlass).border(1.dp, holoBlue.copy(alpha = .45f), RoundedCornerShape(12.dp))

/** The phone as it is now, on a pane of glass: processor speed, memory, storage, battery and the network, each read from Android. */
@Composable
internal fun HoloMonitor(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var rows by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    val ram = remember { mutableStateListOf<Float>() }
    val net = remember { mutableStateListOf<Float>() }
    LaunchedVisible(Unit) {
        var last = TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes()
        while (true) {
            // Android keeps the load of the processor to itself: how fast its cores run, of what they can, is what an app may read
            fun khz(i: Int, n: String) = runCatching { java.io.File("/sys/devices/system/cpu/cpu$i/cpufreq/$n").readText().trim().toFloat() }.getOrNull()
            val cores = 0 until Runtime.getRuntime().availableProcessors()
            val speeds = cores.mapNotNull { i -> val now = khz(i, "scaling_cur_freq"); val top = khz(i, "cpuinfo_max_freq"); if (now != null && top != null && top > 0f) now / top else null }
            val mi = ActivityManager.MemoryInfo().also { (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }
            val used = 1f - mi.availMem.toFloat() / mi.totalMem.coerceAtLeast(1)
            val disk = runCatching { StatFs(Environment.getDataDirectory().path).let { 1f - it.availableBytes.toFloat() / it.totalBytes } }.getOrDefault(0f)
            val battery = (ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val total = TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes()
            val kb = ((total - last).coerceAtLeast(0) / 2048f); last = total
            ram.add(used); if (ram.size > 40) ram.removeAt(0)
            net.add(kb); if (net.size > 40) net.removeAt(0)
            rows = listOf("CPU" to if (speeds.isEmpty()) "${cores.count()} ×" else "%${(speeds.average() * 100).toInt()}", "RAM" to "%${(used * 100).toInt()}",
                tr("Disk", "Disk") to "%${(disk * 100).toInt()}", tr("Battery", "Pil") to "%$battery", tr("Network", "Ağ") to if (kb > 1024f) "%.1f MB/s".format(kb / 1024f) else "${kb.toInt()} KB/s")
            delay(2000)
        }
    }
    Column(modifier.holoPanel().width(140.dp).padding(10.dp)) {
        rows.forEach { (k, v) -> Row { Text(k, color = holoBlue, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f)); Text(v, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace) } }
        Canvas(Modifier.fillMaxWidth().height(40.dp).padding(top = 6.dp)) {
            fun line(v: List<Float>, top: Float, c: Color) {
                if (v.size < 2) return
                val path = Path()
                v.forEachIndexed { i, x -> val p = Offset(size.width * i / 39f, size.height * (1f - (x / top).coerceIn(0f, 1f))); if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
                drawPath(path, c, style = Stroke(1.5.dp.toPx()))
            }
            line(ram, 1f, holoBlue)
            line(net, maxOf(64f, net.maxOrNull() ?: 0f), Color(0xFF6CFFB0))
        }
    }
}

/** The keys on the right: the phone's settings, the terminal, files, the browser and all programs, with a sweeping radar over them. */
@Composable
internal fun HoloKeys(look: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedVisible(Unit) { val from = withFrameNanos { it }; while (true) { withFrameNanos { t = (it - from) / 1e9f }; delay(40) } }
    Column(modifier.holoPanel().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(36.dp)) {
            val r = size.width / 2
            drawCircle(holoBlue.copy(alpha = .5f), r, style = Stroke(1.dp.toPx())); drawCircle(holoBlue.copy(alpha = .3f), r * .5f, style = Stroke(1.dp.toPx()))
            drawArc(holoBlue.copy(alpha = .55f), t * 120f % 360f, 55f, true)
        }
        fun open(id: String) = openDesktopItem(ctx, id, look)
        @Composable fun key(icon: String, onClick: () -> Unit) = Box(Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { PIcon(icon, Color.White, 20.dp) }
        key("settings") { runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        key("terminal") { open("pulse:x:page:terminal") }
        key("folder") { open("pulse:x:page:filestabs") }
        key("globe") { open("pulse:x:browser") }
        key("apps") { LauncherSession.startOpen = true }
    }
}

/** Focus: one tap puts a still dark page over the desktop with the time and the few programs of the dock; the animations behind it stop. */
internal object FocusMode {
    fun on(look: String) = look in LINUX_LOOKS && LauncherPrefs.lxOn("focus.on", false)
    fun set(c: Context, v: Boolean) = LauncherPrefs.setLx(c, "focus.on", v.toString())
}

@Composable
internal fun FocusLayer(state: LauncherState, look: String) {
    val ctx = LocalContext.current
    var now by remember { mutableStateOf(java.util.Date()) }
    LaunchedEffect(Unit) { while (true) { now = java.util.Date(); delay(10_000) } }
    Column(Modifier.fillMaxSize().background(Color(0xFF000000)).clickable(remember { MutableInteractionSource() }, null) {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(android.text.format.DateFormat.getTimeFormat(ctx).format(now), color = Color.White, fontSize = 54.sp)
        Row(Modifier.padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            state.dock.take(5).forEach { app ->
                Box(Modifier.size(52.dp).clip(CircleShape).clickable { if (app.pkg.startsWith("pulse:")) openDesktopItem(ctx, app.pkg, look) else state.open(app) }, contentAlignment = Alignment.Center) {
                    LaunchAppPicture(app, 42.dp, holoBlue, Color.White)
                }
            }
        }
        Box(Modifier.padding(top = 40.dp).size(48.dp).clip(CircleShape).border(1.dp, Color(0x55FFFFFF), CircleShape).clickable { FocusMode.set(ctx, false) }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 22.dp) }
    }
}
