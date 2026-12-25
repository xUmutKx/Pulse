package com.umutk.pulse.extras.launcher

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

/** What the deck's gauges show, read once a second while it is in sight. */
private class DeckNow(val cpu: Float, val mem: Float, val disk: Float, val batt: Int, val hot: Float, val net: Float, val netText: String)

/**
 * The command deck of the Linux desktops: a core in the middle that breathes, listens and speaks, the phone's own gauges around it, what was said beside it,
 * and one line for commands. It is the desktop assistant with a room of its own: the same commands, the same Pulse AI model.
 */
@Composable
fun CommandDeck() {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val look = LauncherPrefs.look
    val ac = if (look in LINUX_LOOKS) distro(look).accent else Color(0xFF00A8FF)
    val ink = Color(0xFFD8ECFF); val dim = Color(0xFF6F8BA6); val mono = FontFamily.Monospace
    var now by remember { mutableStateOf(DeckNow(0f, 0f, 0f, 0, 0f, 0f, "")) }
    com.umutk.pulse.LaunchedVisible(Unit) {
        var last = android.net.TrafficStats.getTotalRxBytes() + android.net.TrafficStats.getTotalTxBytes(); var t = System.nanoTime()
        while (true) {
            now = withContext(Dispatchers.IO) {
                val f = cpuFreqs(); val am = ctx.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                val m = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
                val st = runCatching { android.os.StatFs(android.os.Environment.getDataDirectory().path) }.getOrNull()
                val b = ctx.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
                val sum = android.net.TrafficStats.getTotalRxBytes() + android.net.TrafficStats.getTotalTxBytes(); val n = System.nanoTime()
                val per = ((sum - last) / ((n - t) / 1e9)).coerceAtLeast(0.0); last = sum; t = n
                DeckNow(if (f.isEmpty()) 0f else f.average().toFloat().coerceIn(0f, 1f), 1f - m.availMem.toFloat() / m.totalMem.coerceAtLeast(1L), if (st == null) 0f else 1f - st.availableBytes.toFloat() / st.totalBytes.coerceAtLeast(1L),
                    b?.getIntExtra("level", 0) ?: 0, (b?.getIntExtra("temperature", 0) ?: 0) / 10f, (per / 4_000_000).toFloat().coerceIn(0f, 1f), if (per > 1_000_000) "%.1f MB/s".format(per / 1e6) else "${(per / 1000).toInt()} KB/s")
            }
            delay(1000)
        }
    }
    var input by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(DeskBuddy.lines.size) { if (DeskBuddy.lines.isNotEmpty()) list.animateScrollToItem(DeskBuddy.lines.size - 1) }
    fun send(raw: String) {
        val text = raw.trim(); if (text.isEmpty() || DeskBuddy.thinking) return
        input = ""; DeskBuddy.lines += true to text
        val r = BuddyMind.reply(ctx, look, text)
        if (r != null) { DeskBuddy.lines += false to r; DeskBuddy.say(ctx, r); return }
        DeskBuddy.thinking = true
        scope.launch { val a = DeskBuddy.ask(ctx, text); DeskBuddy.thinking = false; DeskBuddy.lines += false to a; while (DeskBuddy.lines.size > 60) DeskBuddy.lines.removeAt(0); DeskBuddy.say(ctx, a) }
    }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok -> if (ok) DeskBuddy.listen(ctx, heard = { send(it) }, fail = { DeskBuddy.lines += false to it }) }
    fun mic() {
        if (DeskBuddy.listening) { DeskBuddy.stopListening(); return }
        DeskBuddy.hush()
        if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) DeskBuddy.listen(ctx, heard = { send(it) }, fail = { DeskBuddy.lines += false to it })
        else ask.launch(android.Manifest.permission.RECORD_AUDIO)
    }
    val plate = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
    @Composable fun gauge(name: String, text: String, v: Float, modifier: Modifier) {
        Column(modifier.padding(4.dp).clip(plate).background(Color(0xFF060C14)).border(1.dp, ac.copy(alpha = .35f), plate).padding(10.dp)) {
            Row { Text(name, color = dim, fontSize = 11.sp, fontFamily = mono, modifier = Modifier.weight(1f)); Text(text, color = ink, fontSize = 11.sp, fontFamily = mono) }
            Canvas(Modifier.fillMaxWidth().padding(top = 7.dp).size(1.dp, 8.dp)) {
                val n = 22; val w = size.width / n
                for (i in 0 until n) drawRect(if (i < v * n) (if (v > .88f) Color(0xFFFF5A4D) else ac) else ac.copy(alpha = .14f), Offset(i * w, 0f), Size(w * .66f, size.height))
            }
        }
    }
    @Composable fun core(modifier: Modifier) {
        val inf = rememberInfiniteTransition(label = "deck"); val busy = DeskBuddy.thinking || DeskBuddy.listening || DeskBuddy.voicing
        val a by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(if (busy) 5000 else 16000, easing = LinearEasing)), label = "a")
        val p by inf.animateFloat(0f, 6.28318f, infiniteRepeatable(tween(if (DeskBuddy.voicing || DeskBuddy.listening) 700 else 3200, easing = LinearEasing)), label = "p")
        val hue = if (DeskBuddy.listening) Color(0xFF39E58C) else if (DeskBuddy.thinking) Color(0xFFFFB13D) else ac
        Box(modifier.aspectRatio(1f).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { mic() }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                val r = size.minDimension / 2; val c = Offset(size.width / 2, size.height / 2); val beat = 1f + .05f * sin(p)
                fun arc(rad: Float, from: Float, sweep: Float, w: Float, al: Float) = drawArc(hue.copy(alpha = al), from, sweep, false, Offset(c.x - rad, c.y - rad), Size(rad * 2, rad * 2), style = Stroke(w))
                drawCircle(Brush.radialGradient(listOf(hue.copy(alpha = .30f), hue.copy(alpha = .05f), Color.Transparent), c, r), r, c)
                for (i in 0 until 72) { val t = i * 5f * .0174533f; val long = i % 6 == 0; drawLine(hue.copy(alpha = if (long) .8f else .35f), Offset(c.x + cos(t) * r * .97f, c.y + sin(t) * r * .97f), Offset(c.x + cos(t) * r * (if (long) .90f else .94f), c.y + sin(t) * r * (if (long) .90f else .94f)), if (long) 3f else 1.5f) }
                rotate(a, c) { arc(r * .84f, 0f, 70f, r * .035f, .9f); arc(r * .84f, 120f, 40f, r * .035f, .5f); arc(r * .84f, 220f, 95f, r * .035f, .7f) }
                rotate(-a * 1.6f, c) { arc(r * .70f, 10f, 140f, r * .012f, .9f); arc(r * .70f, 200f, 110f, r * .012f, .6f) }
                rotate(a * .7f, c) { for (k in 0 until 24) arc(r * .58f, k * 15f, 9f, r * .06f, if (k % 5 == 0) .75f else .22f) }
                // the voice: a ring of bars that move with it
                val loud = if (DeskBuddy.voicing || DeskBuddy.listening) 1f else if (DeskBuddy.thinking) .45f else .14f
                for (k in 0 until 60) { val t = k * .10472f; val h = r * (.03f + .11f * loud * kotlin.math.abs(sin(k * 1.7f + p * 3) * cos(k * .6f - p * 2))); drawLine(hue.copy(alpha = .85f), Offset(c.x + cos(t) * r * .38f, c.y + sin(t) * r * .38f), Offset(c.x + cos(t) * (r * .38f + h), c.y + sin(t) * (r * .38f + h)), r * .014f) }
                drawCircle(Brush.radialGradient(listOf(Color.White, hue, hue.copy(alpha = .15f), Color.Transparent), c, r * .33f * beat), r * .33f * beat, c)
            }
            PIcon("mic", if (DeskBuddy.listening) Color(0xFF04140B) else Color(0xFF02101C), 26.dp)
        }
    }
    @Composable fun gauges(modifier: Modifier) = Column(modifier) {
        Row { gauge("CPU", "${(now.cpu * 100).toInt()}%", now.cpu, Modifier.weight(1f)); gauge("RAM", "${(now.mem * 100).toInt()}%", now.mem, Modifier.weight(1f)) }
        Row { gauge(tr("DISK", "DİSK"), "${(now.disk * 100).toInt()}%", now.disk, Modifier.weight(1f)); gauge(tr("NET", "AĞ"), now.netText, now.net, Modifier.weight(1f)) }
        Row { gauge(tr("POWER", "PİL"), "${now.batt}%", now.batt / 100f, Modifier.weight(1f)); gauge(tr("HEAT", "ISI"), "%.0f°".format(now.hot), (now.hot / 60f).coerceIn(0f, 1f), Modifier.weight(1f)) }
    }
    @Composable fun log(modifier: Modifier) = LazyColumn(modifier.padding(4.dp).clip(plate).background(Color(0xFF04080E)).border(1.dp, ac.copy(alpha = .35f), plate).padding(horizontal = 10.dp), list, verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 10.dp)) {
        itemsIndexed(DeskBuddy.lines) { _, l -> Row { Text(if (l.first) "› " else "◆ ", color = if (l.first) dim else ac, fontSize = 12.5.sp, fontFamily = mono); Text(l.second, color = if (l.first) dim else ink, fontSize = 12.5.sp, fontFamily = mono) } }
    }
    @Composable fun line() = Row(Modifier.fillMaxWidth().padding(4.dp).clip(plate).background(Color(0xFF060C14)).border(1.dp, ac, plate).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$ ", color = ac, fontSize = 14.sp, fontFamily = mono)
        BasicTextField(input, { input = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 14.sp, fontFamily = mono), cursorBrush = SolidColor(ac), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(input) }), modifier = Modifier.weight(1f).padding(vertical = 13.dp))
        Box(Modifier.size(46.dp).clickable { send(input) }, contentAlignment = Alignment.Center) { PIcon("run", ac, 20.dp) }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).imePadding()) {
        Canvas(Modifier.fillMaxSize()) { val s = 28.dp.toPx(); var x = 0f; while (x < size.width) { drawLine(ac.copy(alpha = .05f), Offset(x, 0f), Offset(x, size.height), 1f); x += s }; var y = 0f; while (y < size.height) { drawLine(ac.copy(alpha = .05f), Offset(0f, y), Offset(size.width, y), 1f); y += s } }
        val low = maxHeight < 560.dp
        if (maxWidth > maxHeight && maxWidth > 560.dp) Row(Modifier.fillMaxSize().padding(6.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { core(Modifier.fillMaxHeight()) }; gauges(Modifier.fillMaxWidth()) }
            Column(Modifier.weight(1f).fillMaxHeight()) { log(Modifier.weight(1f).fillMaxWidth()); line() }
        } else Column(Modifier.fillMaxSize().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            core(Modifier.width(if (low) 150.dp else 230.dp)); gauges(Modifier.fillMaxWidth()); log(Modifier.weight(1f).fillMaxWidth()); line()
        }
    }
}
