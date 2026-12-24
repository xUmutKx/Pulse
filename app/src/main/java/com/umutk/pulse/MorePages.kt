package com.umutk.pulse

import com.umutk.pulse.features.AppManagerScreen
import com.umutk.pulse.features.NetworksSection
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import com.umutk.pulse.PButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PHead(text: String, trailing: String = "", guide: String = "") {
    var info by remember { mutableStateOf(false) }
    if (info) com.umutk.pulse.features.GuideDialog(guide) { info = false }
    val infoBtn: @Composable () -> Unit = { if (guide.isNotEmpty()) androidx.compose.foundation.layout.Box(Modifier.size(32.dp).clickable { info = true }, contentAlignment = Alignment.Center) { PIcon("info", T.sub, 20.dp) } }
    if (oem) { OemTitle(text, infoBtn); return }
    // the page title lives in the bar at the top (back arrow + name); here only the small count line and the guide button remain
    if (trailing.isEmpty() && guide.isEmpty()) return
    Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(trailing, color = T.sub, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
        infoBtn()
    }
}

@Composable
private fun SecCard(sc: Section) = PCard {
    Text(sc.title, color = Look.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    InfoRows(sc.rows)
}

/** A scrolling page: a title, optional content on top, then cards of rows that reload every [everyMs] (0 = once). */
@Composable
fun LiveSections(title: String, everyMs: Long = 3000, top: @Composable ColumnScope.() -> Unit = {}, load: (android.content.Context) -> List<Section>) {
    val ctx = LocalContext.current
    var secs by remember { mutableStateOf<List<Section>>(emptyList()) }
    LaunchedEffect(Unit) {
        while (true) {
            secs = withContext(Dispatchers.IO) { try { load(ctx) } catch (e: Throwable) { listOf(Section("Error", listOf("Could not read" to (e.message ?: e.javaClass.simpleName)))) } }
            if (everyMs <= 0) break
            delay(everyMs)
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PHead(title)
        top()
        if (secs.isEmpty()) Text("Reading…", color = T.sub, fontSize = 13.sp)
        secs.forEach { SecCard(it) }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun Tile(label: String, value: String, color: Color, frac: Float, modifier: Modifier, onClick: () -> Unit = {}) {
    PCard(modifier.clickable { onClick() }) {
        Text(label, color = T.sub, fontSize = 12.sp)
        FitText(value, T.text, 24.sp)
        BarMeter(frac, color)
    }
}

// ---------------------------------------------------------------- dashboard

@Composable
fun DashboardPage(onOpen: (String) -> Unit = {}) {
    val ctx = LocalContext.current
    val s by Sampler.snap.collectAsState()
    val h by Sampler.history.collectAsState()
    NeedFastSamples()
    val storage = remember { try { val st = android.os.StatFs(android.os.Environment.getDataDirectory().path); 1f - st.availableBytes.toFloat() / st.totalBytes } catch (e: Exception) { 0f } }
    var msg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val ramPct = if (s.ramTotalMb == 0) 0 else 100 * s.ramUsedMb / s.ramTotalMb
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // every detail page of the overview needs its own short ad (play build; the foss build opens at once)
        val detailGate = com.umutk.pulse.ads.rememberAdGate(tr("Open details", "Ayrıntıları aç"), tr("Watch a short ad to open this.", "Bunu açmak için kısa bir reklam izle."), pass = false)
        val openGated: (String) -> Unit = { k -> detailGate { onOpen(k) } }
        PHead("Overview", if (s.root) "root" else "")
        com.umutk.pulse.features.DeviceHeader()
        val land = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val colA: @Composable () -> Unit = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("Processor", pct(s.cpu), resColor("cpu"), s.cpu / 100f, Modifier.weight(1f)) { openGated("cpu") }
            Tile("Memory", pct(ramPct), resColor("memory"), ramPct / 100f, Modifier.weight(1f)) { openGated("memory") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("Temperature", Opt.temp(s.cpuTemp), resColor("thermal"), (s.cpuTemp / 90f), Modifier.weight(1f)) { openGated("thermal") }
            Tile("Battery", pct(s.batPct), resColor("battery"), s.batPct / 100f, Modifier.weight(1f)) { openGated("battery") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("Storage", pct((storage * 100).toInt()), resColor("disk"), storage, Modifier.weight(1f)) { openGated("storage") }
            Tile("Graphics", if (s.gpu >= 0) pct(s.gpu) else "—", resColor("gpu"), s.gpu.coerceAtLeast(0) / 100f, Modifier.weight(1f))
        }
        PCard(Modifier.clickable { openGated("network") }) {
            Text("Network", color = T.sub, fontSize = 12.sp)
            Row { Text("↓ ${rate(s.down.toFloat())}", color = resColor("net"), fontSize = 16.sp, modifier = Modifier.weight(1f)); Text("↑ ${rate(s.up.toFloat())}", color = resColor("net"), fontSize = 16.sp) }
            Graph(listOf(h["down"].orEmpty(), h["up"].orEmpty()), listOf(resColor("net"), resColor("gpu")), maxOf(1024f, (h["down"].orEmpty() + h["up"].orEmpty()).maxOrNull() ?: 1f) * 1.2f, height = 70.dp)
        }
        } }
        val colB: @Composable () -> Unit = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Security: a card like the others, with its main facts; a tap opens the full page (root gives the protected ones too)
        val secRows by androidx.compose.runtime.produceState<List<Pair<String, String>>?>(null) {
            value = withContext(Dispatchers.IO) { runCatching { Hw.system(ctx).firstOrNull { it.title == "Security" }?.rows.orEmpty() }.getOrDefault(emptyList()) }
        }
        PCard(Modifier.fillMaxWidth().clickable { openGated("security") }) {
            // the title with its shield, drawn for the look like the other icons of the page
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                PIcon("shieldOk", T.sub, 16.dp)
                Text(tr("Security", "Güvenlik"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
            }
            val rows = secRows
            if (rows == null) Text(tr("Reading…", "Okunuyor…"), color = T.sub, fontSize = 13.sp)
            else rows.filter { it.first in setOf("SELinux", "Verified boot", "Encryption", "Bootloader lock", "Root") }.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    pair.forEach { (k, v) ->
                        Column(Modifier.weight(1f)) {
                            Text(k, color = T.sub, fontSize = 11.sp)
                            Text(v, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        // the Root manager stands under Security: root and Shizuku, then the Duck Detector scan in full, on the page itself
        if (BuildConfig.ROOT_ALLOWED) {
            var rootOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
            PCard(Modifier.fillMaxWidth().clickable { rootOpen = !rootOpen }) {
                androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                    PIcon("shieldOk", T.accent, 20.dp)
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        Text(tr("Root manager", "Root yöneticisi"), color = T.text, fontSize = 15.sp)
                        Text("Duck Detector", color = T.sub, fontSize = 12.sp)
                    }
                    PIcon(if (rootOpen) "up" else "down", T.sub, 20.dp)
                }
            }
            if (rootOpen) com.umutk.pulse.features.RootManagerTool()
        }
        PCard {
            Text("Processor history (60 s)", color = T.sub, fontSize = 12.sp)
            Graph(listOf(h["cpu"].orEmpty()), listOf(resColor("cpu")), 100f, height = 70.dp)
            Text("Memory history", color = T.sub, fontSize = 12.sp)
            Graph(listOf(h["ram"].orEmpty()), listOf(resColor("memory")), 100f, height = 70.dp)
        }
        PCard {
            Text("Quick actions", color = Look.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(if (s.root) "Root is available: these work." else "These need root.", color = T.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton("Drop RAM cache") { scope.launch { withContext(Dispatchers.IO) { Shell.run("sync; echo 3 > /proc/sys/vm/drop_caches") }; msg = "RAM cache dropped" } }
                PButton("App caches") { scope.launch { withContext(Dispatchers.IO) { Shell.run("pm trim-caches 999G") }; msg = "App caches trimmed" } }
                PButton("Kill background apps") { scope.launch { withContext(Dispatchers.IO) { Shell.run("am kill-all") }; msg = "Background apps killed" } }
            }
            if (msg.isNotEmpty()) Text(msg, color = Look.accent, fontSize = 12.sp)
        }
        PCard { InfoRows(listOf("Processes" to "${s.procs}", "Up time" to hms(android.os.SystemClock.elapsedRealtime()), "Swap" to "${s.swapUsedMb} / ${s.swapTotalMb} MB", "Cached" to mb(s.ramCachedMb))) }
        // the guardian pages, below the numbers: thermal, battery, storage, memory
        PCard {
            val st = remember { try { android.os.StatFs(android.os.Environment.getDataDirectory().path) } catch (e: Exception) { null } }
            val total = st?.totalBytes ?: 0L
            val free = st?.availableBytes ?: 0L
            Text("Storage", color = Look.accent, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            BarMeter(if (total > 0) 1f - free.toFloat() / total else 0f, resColor("disk"), h = 10.dp)
            Text("${Guard.gb(total - free)} of ${Guard.gb(total)} used · ${Guard.gb(free)} free", color = T.sub, fontSize = 12.sp)
        }
        } }
        if (land) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { Column(Modifier.weight(1f)) { colA() }; Column(Modifier.weight(1f)) { colB() } }
        else { colA(); colB() }
        Spacer(Modifier.height(12.dp))
    }
}

/** App lock, Authenticator and App history on their own Device tab: a shield and a ring that shows how many of the two protections are on. */
@Composable
fun SecurityPage() {
    val ctx = LocalContext.current
    val openTool = com.umutk.pulse.LocalOpenTool.current
    val lockedApps = com.umutk.pulse.features.AppLock.locked.size
    val accounts = remember { runCatching { com.umutk.pulse.features.AuthStore.load(ctx).size }.getOrDefault(0) }
    val on = (if (lockedApps > 0) 1 else 0) + (if (accounts > 0) 1 else 0)
    val ok = on > 0
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(104.dp)) {
                        val stroke = 12.dp.toPx()
                        val inset = stroke / 2
                        val arc = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                        val at = androidx.compose.ui.geometry.Offset(inset, inset)
                        drawArc(Look.accent.copy(alpha = .18f), -90f, 360f, false, at, arc, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                        drawArc(Look.accent, -90f, 360f * on / 2f, false, at, arc, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                    }
                    PIcon("shieldOk", if (ok) Look.accent else T.sub, 44.dp)
                }
                Column(Modifier.padding(start = 16.dp).weight(1f)) {
                    Text(if (ok) tr("Your device is secured", "Cihazınız güvende") else tr("Protection is off", "Koruma kapalı"),
                        color = T.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(tr("$on of 2 protections on", "2 korumadan $on tanesi açık"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        PCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple("applock", tr("App lock", "Uygulama kilidi"), { openTool("applock") }),
                    Triple("users", tr("Authenticator", "Kimlik doğrulayıcı"), { openTool("authenticator") }),
                    Triple("key", tr("Passwords", "Şifreler"), { openTool("vault") }),
                    Triple("history", tr("App history", "Uygulama geçmişi"), { com.umutk.pulse.widgets.WidgetOpen.page = "history" }),
                ).forEach { (icon, label, go) ->
                    Column(Modifier.weight(1f).clickable { go() }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        PIcon(icon, T.accent, 26.dp)
                        FitText(label, T.text, 13.sp, Modifier.padding(top = 6.dp), weight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- battery / network / thermal

@Composable
fun BatteryPage() {
    val h by Sampler.history.collectAsState()
    NeedFastSamples()
    LiveSections("Battery", 2000, top = {
        // the level as a big ring with the percentage inside, then which apps used the battery
        com.umutk.pulse.features.BatteryRingCard()
        com.umutk.pulse.features.BatteryAppsCard()
        com.umutk.pulse.features.PerfLogCard()
        // the charging power is part of the battery, not a tool of its own
        com.umutk.pulse.extras.charging.ChargingPowerSection()
        PCard {
            Text("Current (mA)", color = T.sub, fontSize = 12.sp)
            Graph(listOf(h["ma"].orEmpty()), listOf(resColor("battery")), maxOf(500f, (h["ma"].orEmpty().maxOrNull() ?: 0f) * 1.2f), height = 80.dp)
            Text("Level (%)", color = T.sub, fontSize = 12.sp)
            Graph(listOf(h["bat"].orEmpty()), listOf(resColor("cpu")), 100f, height = 60.dp)
        }
    }) { Hw.battery(it) }
}

@Composable
fun NetworkPage() {
    val h by Sampler.history.collectAsState()
    NeedFastSamples()
    val scope = rememberCoroutineScope()
    val openTool = com.umutk.pulse.LocalOpenTool.current
    LiveSections("Network", 4000, top = {
        // the graph opens the two network tools: they are reached from here only (the device count and per-app access card is gone from here)
        PCard(Modifier.clickable { openTool("netusage") }) {
            Graph(listOf(h["down"].orEmpty(), h["up"].orEmpty()), listOf(resColor("net"), resColor("gpu")), maxOf(1024f, (h["down"].orEmpty() + h["up"].orEmpty()).maxOrNull() ?: 1f) * 1.2f, height = 80.dp)
            Text("Orange: download · Blue: upload", color = T.sub, fontSize = 11.sp)
        // the internet speed of the last tests (the average of up to five), so the page shows it without running one
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val tests = remember { com.umutk.pulse.extras.speedtest.SpeedHistory.all(ctx).take(5) }
        if (tests.isNotEmpty()) Text(
            tr("Internet speed (average of ${tests.size} tests): ", "İnternet hızı (${tests.size} testin ortalaması): ") +
                "↓ %.1f  ↑ %.1f Mbit/s · %.0f ms".format(tests.map { it.down }.average(), tests.map { it.up }.average(), tests.map { it.pingMs }.average()),
            color = T.text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PButton(tr("Network usage", "Ağ kullanımı"), Modifier.weight(1f)) { openTool("netusage") }
            PButton(tr("Speed test", "Hız testi"), Modifier.weight(1f)) { openTool("speedtest") }
        }
        PButton(tr("Network lab", "Ağ laboratuvarı"), Modifier.fillMaxWidth()) { openTool("netlab") }
        }
        com.umutk.pulse.features.PortalLoginCard()
        com.umutk.pulse.features.HotspotPortalCard()
        NetworksSection()
    }) { Hw.network(it) }
}

@Composable
fun ThermalPage() {
    val h by Sampler.history.collectAsState()
    NeedFastSamples()
    LiveSections("Thermal", 2500, top = {
        PCard {
            Text("Hottest zone", color = T.sub, fontSize = 12.sp)
            Graph(listOf(h["temp"].orEmpty()), listOf(resColor("thermal")), 100f, height = 70.dp)
        }
    }) { Hw.thermal(it) }
}

// ---------------------------------------------------------------- display with frame rate meter

@Composable
fun DisplayPage() {
    var fps by remember { mutableStateOf(listOf<Float>()) }
    DisposableEffect(Unit) {
        val ch = android.view.Choreographer.getInstance()
        var frames = 0; var t0 = 0L
        val cb = object : android.view.Choreographer.FrameCallback {
            override fun doFrame(ns: Long) {
                if (t0 == 0L) t0 = ns
                frames++
                if (ns - t0 >= 1_000_000_000L) { fps = (fps + (frames * 1e9f / (ns - t0))).takeLast(60); frames = 0; t0 = ns }
                ch.postFrameCallback(this)
            }
        }
        ch.postFrameCallback(cb)
        onDispose { ch.removeFrameCallback(cb) }
    }
    LiveSections("Display", 5000, top = {
        PCard {
            Text("Frame rate (this screen): ${"%.0f".format(fps.lastOrNull() ?: 0f)} FPS", color = T.text, fontSize = 15.sp)
            Graph(listOf(fps), listOf(resColor("gpu")), 144f, height = 60.dp)
            Text("When the screen is still the system may lower the frame rate; scroll to see it rise.", color = T.sub, fontSize = 11.sp)
        }
        // the ten screen checks (dead pixels, touch, multi-touch, colour, uniformity, contrast, grid, response, brightness, burn-in)
        PCard {
            Text(com.umutk.pulse.tr("Screen test", "Ekran testi"), color = T.text, fontSize = 15.sp)
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
            com.umutk.pulse.features.ScreenTestTool()
        }
    }) { Hw.display(it) }
}

// ---------------------------------------------------------------- cores

@Composable
fun CoresPage() {
    val s by Sampler.snap.collectAsState()
    val h by Sampler.history.collectAsState()
    NeedFastSamples()
    var info by remember { mutableStateOf<List<Hw.CoreInfo>>(emptyList()) }
    LaunchedVisible(Unit) { while (true) { info = withContext(Dispatchers.IO) { Hw.cores() }; delay(3000) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PHead("Cores", "${s.cores.size} cores")
        // each core keeps its own colour; tapping a legend entry hides or shows that core's line
        var hidden by remember { mutableStateOf(setOf<Int>()) }
        val coreColor = { i: Int -> Color.hsv(i * 360f / maxOf(1, s.cores.size), .6f, .85f) }
        val visible = s.cores.indices.filter { it !in hidden }
        PCard {
            Graph(visible.map { h["c$it"].orEmpty() }, visible.map(coreColor), 100f, height = 90.dp)
            s.cores.indices.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { i ->
                        val on = i !in hidden
                        Row(Modifier.weight(1f).clickable { hidden = if (on) hidden + i else hidden - i }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).background(if (on) coreColor(i) else Color.Transparent, CircleShape).border(1.5.dp, coreColor(i), CircleShape))
                            Spacer(Modifier.width(5.dp))
                            Text("CPU $i", color = if (on) T.text else T.sub, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        s.cores.forEachIndexed { i, c ->
            val ci = info.getOrNull(i)
            PCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("CPU $i", color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(if (ci?.online == false) "offline" else "${c.mhz} MHz · ${pct(c.usage)}", color = T.sub, fontSize = 13.sp)
                }
                BarMeter(c.usage / 100f, resColor("cpu"))
                if (ci != null) Text("${ci.gov} · ${ci.minMhz}–${ci.maxMhz} MHz", color = T.sub, fontSize = 11.sp)
            }
        }
        PCard { InfoRows(Extra.cpuRows()) }
        Spacer(Modifier.height(12.dp))
    }
}

// ---------------------------------------------------------------- benchmark

@Composable
fun BenchPage() {
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("p", android.content.Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf("") }
    val res = remember { mutableStateMapOf<String, String>().also { m -> listOf("cpu1", "cpuN", "mem", "wr", "rd").forEach { k -> sp.getString("b_$k", null)?.let { v -> m[k] = v } } } }
    fun run(key: String, f: () -> String) { if (busy.isNotEmpty()) return; busy = key; scope.launch { val r = withContext(Dispatchers.Default) { f() }; res[key] = r; sp.edit().putString("b_$key", r).apply(); busy = "" } }
    fun cpu(threads: Int): String {
        val t = android.os.SystemClock.elapsedRealtime()
        val ex = java.util.concurrent.Executors.newFixedThreadPool(threads)
        val fs = (0 until threads).map { ex.submit<Int> { var c = 0; for (n in 2..150000) { var p = true; var d = 2; while (d * d <= n) { if (n % d == 0) { p = false; break }; d++ }; if (p) c++ }; c } }
        fs.forEach { it.get() }; ex.shutdown()
        val ms = (android.os.SystemClock.elapsedRealtime() - t).coerceAtLeast(1)
        return "${threads * 1_000_000L / ms} points ($ms ms)"
    }
    fun memory(): String {
        val a = ByteArray(32 shl 20); val b = ByteArray(32 shl 20)
        val t = android.os.SystemClock.elapsedRealtime()
        repeat(12) { a.copyInto(b) }
        val ms = (android.os.SystemClock.elapsedRealtime() - t).coerceAtLeast(1)
        return "${32 * 12 * 1000L / ms} MB/s"
    }
    fun disk(write: Boolean): String {
        val f = java.io.File(ctx.cacheDir, "pulse_bench.bin"); val chunk = ByteArray(1 shl 20) { it.toByte() }
        return try {
            if (write) {
                val t = android.os.SystemClock.elapsedRealtime()
                java.io.FileOutputStream(f).use { o -> repeat(96) { o.write(chunk) }; o.fd.sync() }
                "${96 * 1000L / (android.os.SystemClock.elapsedRealtime() - t).coerceAtLeast(1)} MB/s"
            } else {
                if (!f.exists()) return "run the write test first"
                val t = android.os.SystemClock.elapsedRealtime()
                java.io.FileInputStream(f).use { i -> while (i.read(chunk) > 0) { } }
                val r = "${f.length() / 1048576 * 1000L / (android.os.SystemClock.elapsedRealtime() - t).coerceAtLeast(1)} MB/s (may come from cache)"
                f.delete(); r
            }
        } catch (e: Exception) { "error: ${e.message}" }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PHead("Benchmark")
        Text("Short tests. Compare your own phone before and after a change, not against other phones.", color = T.sub, fontSize = 12.sp)
        listOf(
            Triple("cpu1", "Processor · single core", { cpu(1) }),
            Triple("cpuN", "Processor · all cores", { cpu(Runtime.getRuntime().availableProcessors()) }),
            Triple("mem", "Memory speed", { memory() }),
            Triple("wr", "Storage · write (96 MB)", { disk(true) }),
            Triple("rd", "Storage · read", { disk(false) }),
        ).forEach { (k, name, f) ->
            PCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, color = T.text, fontSize = 14.sp)
                        Text(if (busy == k) "running…" else res[k] ?: "not run yet", color = Look.accent, fontSize = 15.sp)
                    }
                    PButton("Run") { run(k, f) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

// ---------------------------------------------------------------- apps

@Composable
fun AppsPage() {
    val open = LocalOpenTool.current
    // tablet: app list on the left, the picked app's details on the right; phone: details open as a sub screen
    var sel by rememberSaveable { mutableStateOf("") }
    if (com.umutk.pulse.ui.winClass() == com.umutk.pulse.ui.WinClass.Expanded) com.umutk.pulse.ui.ListDetail(
        hasDetail = sel.isNotEmpty(), listWidth = 380.dp,
        list = { AppManagerScreen(onOpen = { sel = it }) },
        detail = { if (sel.isNotEmpty()) key(sel) { com.umutk.pulse.features.AppDetailsScreen(sel, { sel = "" }) } })
    else com.umutk.pulse.ui.MaxWidthBox {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) { AppManagerScreen(onOpen = { open("app:$it") }) }
        }
    }
}

// ---------------------------------------------------------------- searchable lists

@Composable
private fun SearchList(title: String, items: List<Pair<String, String>>) {
    var q by remember { mutableStateOf("") }
    val shown = remember(items, q) { items.filter { q.isBlank() || it.first.contains(q, true) || it.second.contains(q, true) } }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        item {
            PHead(title, "${shown.size} / ${items.size}")
            PField(q, { q = it }, "Search", Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
        }
        items(shown) { (k, v) -> Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) { Text(k, Modifier.weight(1f), color = T.sub, fontSize = 12.sp); Text(v, Modifier.weight(1f), color = T.text, fontSize = 12.sp) } }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
fun FeaturesPage() {
    val ctx = LocalContext.current
    var l by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(Unit) { l = withContext(Dispatchers.IO) { Hw.features(ctx).map { it to "present" } } }
    SearchList("Hardware features", l)
}

@Composable
fun PropsPage() {
    var l by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(Unit) { l = withContext(Dispatchers.IO) { Hw.props() } }
    SearchList("System properties", l)
}

// ---------------------------------------------------------------- storage with folder sizes

@Composable
fun StoragePage() {
    // the folder sizes moved to the Files app (Folder sizes), so they are not repeated here
    LiveSections("Storage", 0) { Hw.storage(it) }
}
