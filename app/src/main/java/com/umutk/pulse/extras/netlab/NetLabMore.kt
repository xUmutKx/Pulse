package com.umutk.pulse.extras.netlab

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.T
import com.umutk.pulse.features.NetPolicy
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlin.math.max
import kotlin.math.min

/** The more tools of the Network lab: Wi-Fi map, spectrum, traceroute, WHOIS, services, Bluetooth LE, latency under load. */
internal object NetLabMore {
    /** Each hop on the way to [host]: ping with a growing TTL; the router that answers at each step. */
    suspend fun traceroute(host: String): List<String> = withContext(Dispatchers.IO) {
        val h = host.trim()
        val out = ArrayList<String>()
        for (ttl in 1..24) {
            val t0 = System.nanoTime()
            val text = runCatching {
                val p = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "1", "-t", ttl.toString(), h).redirectErrorStream(true).start()
                p.inputStream.bufferedReader().readText().also { p.waitFor() }
            }.getOrDefault("")
            val ms = (System.nanoTime() - t0) / 1_000_000
            val from = Regex("[Ff]rom ([0-9a-fA-F.:]+)").find(text)?.groupValues?.get(1)
            val reached = Regex("bytes from ([0-9a-fA-F.:]+)").find(text)?.groupValues?.get(1)
            when {
                reached != null -> { out += "%2d  %-16s %d ms  ✓".format(ttl, reached.trimEnd(':'), ms); break }
                from != null -> out += "%2d  %-16s %d ms".format(ttl, from.trimEnd(':'), ms)
                else -> out += "%2d  *".format(ttl)
            }
            if (text.contains("unknown host")) { out.clear(); out += tr("Cannot find $h", "$h bulunamadı"); break }
        }
        out
    }

    /** Who owns a name or an address (RDAP, the modern WHOIS): registrar, dates, name servers, network. */
    suspend fun whois(q0: String): List<String> = withContext(Dispatchers.IO) {
        val q = q0.trim().removePrefix("https://").removePrefix("http://").substringBefore('/').removePrefix("www.")
        val ip = q.matches(Regex("[0-9.]+")) || q.contains(':')
        runCatching {
            val c = URL("https://rdap.org/" + (if (ip) "ip/" else "domain/") + q).openConnection() as HttpURLConnection
            c.connectTimeout = 10000; c.readTimeout = 10000; c.instanceFollowRedirects = true
            c.setRequestProperty("Accept", "application/rdap+json")
            val o = JSONObject(c.inputStream.bufferedReader().readText())
            val out = ArrayList<String>()
            out += (o.optString("ldhName").ifBlank { o.optString("name") }).ifBlank { q }
            o.optJSONArray("entities")?.let { es ->
                for (i in 0 until es.length()) {
                    val e = es.getJSONObject(i); val roles = e.optJSONArray("roles")?.toString().orEmpty()
                    val name = e.optJSONArray("vcardArray")?.optJSONArray(1)?.let { v -> (0 until v.length()).map { v.getJSONArray(it) }.firstOrNull { it.optString(0) == "fn" }?.optString(3) }.orEmpty()
                    if (name.isNotBlank()) out += (if ("registrar" in roles) tr("Registrar", "Kayıt firması") else if ("registrant" in roles) tr("Owner", "Sahip") else roles.trim('[', ']').replace("\"", "")) + "  ·  " + name
                }
            }
            o.optJSONArray("events")?.let { ev -> for (i in 0 until ev.length()) { val e = ev.getJSONObject(i); out += e.optString("eventAction") + "  ·  " + e.optString("eventDate").take(10) } }
            o.optJSONArray("nameservers")?.let { ns -> for (i in 0 until ns.length()) out += "NS  ·  " + ns.getJSONObject(i).optString("ldhName") }
            if (ip) { out += tr("Range", "Aralık") + "  ·  " + o.optString("startAddress") + " – " + o.optString("endAddress"); out += tr("Country", "Ülke") + "  ·  " + o.optString("country") }
            o.optJSONArray("status")?.let { out += tr("Status", "Durum") + "  ·  " + (0 until it.length()).joinToString(", ") { k -> it.getString(k) } }
            out
        }.getOrElse { listOf(tr("No record for $q", "$q için kayıt yok")) }
    }

    val services = listOf(22 to "SSH", 80 to "HTTP", 443 to "HTTPS", 1883 to "MQTT", 8883 to "MQTT TLS", 8123 to "Home Assistant", 445 to "SMB", 3389 to "RDP",
        554 to "RTSP camera", 9100 to "Printer", 631 to "IPP printer", 8080 to "HTTP alt", 5000 to "UPnP / Synology", 32400 to "Plex", 8009 to "Chromecast")

    /** Latency of a TCP connection to [host]:[port], ms or null. */
    fun rtt(host: String, port: Int): Long? = runCatching { val t0 = System.nanoTime(); Socket().use { it.connect(InetSocketAddress(host, port), 2000) }; (System.nanoTime() - t0) / 1_000_000 }.getOrNull()
}

// ---------------------------------------------------------------- Wi-Fi map

/**
 * Wi-Fi map: a floor grid; standing in a place, its cell is tapped and the signal there is measured and coloured (green strong, red weak).
 * Under it the access points the phone roamed between (BSSID log).
 */
@Composable
internal fun WifiMapPage() {
    val ctx = LocalContext.current
    val cols = 6; val rows = 9
    val cells = remember { mutableStateMapOf<Int, Int>() }
    var measuring by remember { mutableStateOf(-1) }
    val roam = remember { mutableStateListOf<String>() }
    var now by remember { mutableStateOf(NetLab.info(ctx)) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        var last: String? = null
        val fmt = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
        while (isActive) {
            now = withContext(Dispatchers.IO) { NetLab.info(ctx) }
            @Suppress("DEPRECATION") val b = runCatching { (ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).connectionInfo.bssid }.getOrNull()
            if (b != null && b != "02:00:00:00:00:00" && b != last) { roam.add(0, fmt.format(System.currentTimeMillis()) + "  " + b + "  " + now.rssi + " dBm  " + if (now.mhz > 4000) "5 GHz" else "2.4 GHz"); last = b }
            delay(1500)
        }
    }
    fun colour(r: Int): Color { val k = ((r + 90f) / 40f).coerceIn(0f, 1f); return Color(1f - k, k, .15f) }
    PCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Wi-Fi map", "Wi-Fi haritası"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${now.rssi} dBm", color = Look.accent, fontSize = 15.sp, fontFamily = FontFamily.Monospace)
        }
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (r in 0 until rows) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (c in 0 until cols) {
                    val i = r * cols + c; val v = cells[i]
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(4.dp)).background(v?.let { colour(it) } ?: T.text.copy(alpha = .07f))
                        .clickable(enabled = measuring < 0) {
                            measuring = i
                            scope.launch {
                                val s = ArrayList<Int>(); repeat(4) { s += withContext(Dispatchers.IO) { NetLab.info(ctx).rssi }; delay(400) }
                                cells[i] = s.average().toInt(); measuring = -1
                            }
                        }, contentAlignment = Alignment.Center) {
                        Text(if (measuring == i) "…" else v?.toString() ?: "", color = Color.White, fontSize = 10.sp)
                    }
                }
            }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (cells.isNotEmpty()) Text(tr("best ${cells.values.max()} · worst ${cells.values.min()} dBm", "en iyi ${cells.values.max()} · en kötü ${cells.values.min()} dBm"), color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
            else Box(Modifier.weight(1f))
            PButton(tr("Clear", "Temizle"), compact = true) { cells.clear() }
        }
    }
    if (roam.isNotEmpty()) PCard {
        Text(tr("Access points", "Erişim noktaları"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        roam.take(20).forEach { Text(it, color = T.sub, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(vertical = 2.dp)) }
    }
}

// ---------------------------------------------------------------- spectrum

/** The channel spectrum of the networks around, per band (2.4 / 5 / 6 GHz): each network a hill as wide as its channel, as tall as its signal. */
@Composable
internal fun SpectrumPage() {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var nets by remember { mutableStateOf<List<android.net.wifi.ScanResult>>(emptyList()) }
    var band by remember { mutableStateOf(0) }
    LaunchedEffect(granted) {
        if (granted) while (isActive) {
            @Suppress("DEPRECATION")
            nets = withContext(Dispatchers.IO) { runCatching { (ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).let { it.startScan(); it.scanResults } }.getOrDefault(emptyList()) }
            delay(5000)
        }
    }
    if (!granted) { PCard { PButton(tr("Allow location to see networks", "Ağları görmek için konuma izin ver")) { ask.launch(Manifest.permission.ACCESS_FINE_LOCATION) } }; return }
    val (lo, hi) = when (band) { 0 -> 2400 to 2490; 1 -> 5150 to 5900; else -> 5925 to 7125 }
    val inBand = nets.filter { it.frequency in lo..hi }
    val text = T.text; val sub = T.sub
    val palette = listOf(0xFF1E88E5, 0xFFE53935, 0xFF43A047, 0xFFFB8C00, 0xFF8E24AA, 0xFF00ACC1, 0xFFFDD835, 0xFF6D4C41).map { Color(it) }
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER } }
    PCard {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("2.4 GHz", "5 GHz", "6 GHz").forEachIndexed { i, n ->
                Text(n, color = if (band == i) Color.White else T.text, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (band == i) Look.accent else T.text.copy(alpha = .08f)).clickable { band = i }.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
        Canvas(Modifier.fillMaxWidth().height(220.dp).padding(top = 10.dp)) {
            val w = size.width; val h = size.height - 18.dp.toPx()
            fun x(mhz: Float) = (mhz - lo) / (hi - lo) * w
            fun y(dbm: Int) = h - ((dbm + 100f) / 70f).coerceIn(0f, 1f) * h
            for (d in listOf(-90, -70, -50, -30)) drawLine(sub.copy(alpha = .2f), Offset(0f, y(d)), Offset(w, y(d)))
            paint.color = sub.toArgb(); paint.textSize = 10.sp.toPx()
            val chans = if (band == 0) (1..13).map { it to 2407 + it * 5 } else (0..((hi - lo) / 20)).map { k -> val f = lo + 10 + k * 20; (if (band == 1) (f - 5000) / 5 else (f - 5950) / 5) to f }
            chans.forEachIndexed { k, (ch, f) -> if (band == 0 || k % 2 == 0) drawContext.canvas.nativeCanvas.drawText("$ch", x(f.toFloat()), size.height - 2.dp.toPx(), paint) }
            inBand.sortedBy { it.level }.forEachIndexed { i, n ->
                val bw = if (Build.VERSION.SDK_INT >= 23) when (n.channelWidth) { 1 -> 40; 2 -> 80; 3, 4 -> 160; 5 -> 320; else -> 20 } else 20
                val cf = if (Build.VERSION.SDK_INT >= 23 && n.centerFreq0 > 0) n.centerFreq0 else n.frequency
                val col = palette[i % palette.size]
                val l = x(cf - bw / 2f); val r = x(cf + bw / 2f); val top = y(n.level)
                val p = Path().apply { moveTo(l, h); cubicTo(l + (r - l) * .15f, top, r - (r - l) * .15f, top, r, h) }
                drawPath(p, col.copy(alpha = .18f)); drawPath(p, col, style = Stroke(2.dp.toPx()))
                @Suppress("DEPRECATION") val ssid = n.SSID.ifBlank { "·" }
                paint.color = col.toArgb(); paint.textSize = 10.sp.toPx()
                drawContext.canvas.nativeCanvas.drawText(ssid.take(12), (l + r) / 2, top + (h - top) * .25f - 2, paint)
            }
            drawLine(text.copy(alpha = .4f), Offset(0f, h), Offset(w, h))
        }
        Text(tr("${inBand.size} networks in this band", "Bu bantta ${inBand.size} ağ"), color = T.sub, fontSize = 12.sp)
    }
}

// ---------------------------------------------------------------- services scan

/** Every device on this Wi-Fi with its open services marked: SSH, web, MQTT, Home Assistant, printers, cameras… */
@Composable
internal fun ServicesPage() {
    val ctx = LocalContext.current
    var rows by remember { mutableStateOf<List<Pair<String, List<String>>>?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun scan() {
        busy = true; rows = null
        scope.launch {
            rows = withContext(Dispatchers.IO) {
                val hosts = NetPolicy.scanList(ctx).map { it.trim().substringBefore(' ') }.filter { it.isNotBlank() }
                coroutineScope {
                    hosts.map { h -> async { h to coroutineScope { NetLabMore.services.map { (p, n) -> async { if (runCatching { Socket().use { s -> s.connect(InetSocketAddress(h, p), 500) }; true }.getOrDefault(false)) "$n ($p)" else null } }.awaitAll().filterNotNull() } } }.awaitAll()
                }
            }
            busy = false
        }
    }
    PCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Services on this network", "Bu ağdaki servisler"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            PButton(if (busy) "…" else tr("Scan", "Tara"), compact = true) { if (!busy) scan() }
        }
        if (rows != null) Text(tr("${rows!!.size} devices", "${rows!!.size} cihaz"), color = T.sub, fontSize = 12.sp)
    }
    rows?.sortedByDescending { it.second.size }?.forEach { (h, s) ->
        PCard {
            Text(h, color = T.text, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
            Text(s.joinToString("  ·  ").ifEmpty { tr("no common service open", "yaygın servis açık değil") }, color = if (s.any { "SSH" in it || "RDP" in it || "SMB" in it }) Color(0xFFE53935) else T.sub, fontSize = 12.sp)
        }
    }
}

// ---------------------------------------------------------------- Bluetooth LE

private class Ble(val addr: String, val name: String, val rssi: Int, val seen: Long)

/** Bluetooth LE explorer: the devices around by signal; one opened shows its GATT services and characteristics. */
@SuppressLint("MissingPermission")
@Composable
internal fun BlePage() {
    val ctx = LocalContext.current
    val perms = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    fun ok() = perms.all { androidx.core.content.ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }
    var granted by remember { mutableStateOf(ok()) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted = ok() }
    val devs = remember { mutableStateMapOf<String, Ble>() }
    var open by remember { mutableStateOf<String?>(null) }
    var gatt by remember { mutableStateOf<List<String>>(emptyList()) }
    val adapter = remember { (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager).adapter }
    if (adapter == null) { PCard { Text(tr("No Bluetooth", "Bluetooth yok"), color = T.sub) }; return }
    if (!granted) { PCard { PButton(tr("Allow Bluetooth scanning", "Bluetooth taramasına izin ver")) { ask.launch(perms) } }; return }
    DisposableEffect(granted) {
        val sc = adapter.bluetoothLeScanner
        val cb = object : android.bluetooth.le.ScanCallback() {
            override fun onScanResult(callbackType: Int, r: android.bluetooth.le.ScanResult) {
                val n = runCatching { r.device.name }.getOrNull() ?: r.scanRecord?.deviceName ?: ""
                devs[r.device.address] = Ble(r.device.address, n, r.rssi, System.currentTimeMillis())
            }
        }
        runCatching { sc?.startScan(cb) }
        onDispose { runCatching { sc?.stopScan(cb) } }
    }
    val known = mapOf("1800" to "Generic Access", "1801" to "Generic Attribute", "180a" to "Device Information", "180f" to "Battery", "180d" to "Heart Rate", "1812" to "HID", "181a" to "Environmental Sensing", "fe9f" to "Google", "fd6f" to "Exposure", "feaa" to "Eddystone")
    DisposableEffect(open) {
        val a = open
        var g: android.bluetooth.BluetoothGatt? = null
        if (a != null) {
            gatt = listOf(tr("Connecting…", "Bağlanıyor…"))
            g = runCatching {
                adapter.getRemoteDevice(a).connectGatt(ctx, false, object : android.bluetooth.BluetoothGattCallback() {
                    override fun onConnectionStateChange(gt: android.bluetooth.BluetoothGatt, status: Int, newState: Int) {
                        if (newState == android.bluetooth.BluetoothProfile.STATE_CONNECTED) gt.discoverServices() else if (newState == android.bluetooth.BluetoothProfile.STATE_DISCONNECTED) gatt = listOf(tr("Disconnected", "Bağlantı kesildi"))
                    }
                    override fun onServicesDiscovered(gt: android.bluetooth.BluetoothGatt, status: Int) {
                        gatt = gt.services.flatMap { s ->
                            val short = s.uuid.toString().substring(4, 8)
                            listOf("■ " + (known[short] ?: s.uuid.toString())) + s.characteristics.map { ch ->
                                val pr = ch.properties
                                "    " + ch.uuid.toString().substring(4, 8) + "  " + listOfNotNull("R".takeIf { pr and 2 != 0 }, "W".takeIf { pr and 8 != 0 || pr and 4 != 0 }, "N".takeIf { pr and 16 != 0 }, "I".takeIf { pr and 32 != 0 }).joinToString("")
                            }
                        }
                    }
                })
            }.getOrNull()
        }
        onDispose { runCatching { g?.disconnect(); g?.close() } }
    }
    PCard {
        Text(tr("${devs.size} Bluetooth LE devices", "${devs.size} Bluetooth LE cihazı"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
    devs.values.sortedByDescending { it.rssi }.take(40).forEach { d ->
        PCard(Modifier.clickable { open = if (open == d.addr) null else d.addr }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(d.name.ifBlank { tr("(no name)", "(adsız)") }, color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(d.addr, color = T.sub, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                Text("${d.rssi} dBm", color = if (d.rssi > -60) Look.accent else T.sub, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
            }
            if (open == d.addr) gatt.forEach { Text(it, color = T.text, fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
        }
    }
}

// ---------------------------------------------------------------- latency under load (bufferbloat)

/** Latency while idle and while the line is full (a big download): the extra delay is bufferbloat; graded A to F. */
@Composable
internal fun BloatPage() {
    val scope = rememberCoroutineScope()
    var idle by remember { mutableStateOf<List<Long>>(emptyList()) }
    var load by remember { mutableStateOf<List<Long>>(emptyList()) }
    var mbps by remember { mutableStateOf<Double?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun run() {
        busy = true; idle = emptyList(); load = emptyList(); mbps = null
        scope.launch {
            withContext(Dispatchers.IO) {
                val a = ArrayList<Long>(); repeat(8) { NetLabMore.rtt("1.1.1.1", 443)?.let { a += it }; idle = a.toList(); Thread.sleep(150) }
                var bytes = 0L; var stop = false; val t0 = System.nanoTime()
                val dl = Thread {
                    runCatching {
                        val c = URL("https://speed.cloudflare.com/__down?bytes=60000000").openConnection() as HttpURLConnection
                        c.connectTimeout = 8000; c.readTimeout = 8000
                        c.inputStream.use { i -> val buf = ByteArray(64 * 1024); while (!stop) { val n = i.read(buf); if (n < 0) break; bytes += n } }
                        c.disconnect()
                    }
                }.apply { start() }
                Thread.sleep(1500)
                val b = ArrayList<Long>(); repeat(10) { NetLabMore.rtt("1.1.1.1", 443)?.let { b += it }; load = b.toList(); Thread.sleep(250) }
                stop = true; dl.join(3000)
                mbps = bytes * 8 / 1e6 / max(.5, (System.nanoTime() - t0) / 1e9)
            }
            busy = false
        }
    }
    val i = idle.sorted().getOrNull(idle.size / 2); val l = load.sorted().getOrNull(load.size / 2)
    val extra = if (i != null && l != null) max(0L, l - i) else null
    val grade = extra?.let { when { it < 5 -> "A+"; it < 30 -> "A"; it < 60 -> "B"; it < 200 -> "C"; it < 400 -> "D"; else -> "F" } }
    PCard {
        Text(tr("Latency under load", "Yük altında gecikme"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(grade ?: "—", color = Look.accent, fontSize = 48.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(listOfNotNull(i?.let { tr("idle $it ms", "boşta $it ms") }, l?.let { tr("loaded $it ms", "yükte $it ms") }, extra?.let { "+$it ms" }, mbps?.let { "%.0f Mbit/s".format(it) }).joinToString("  ·  "),
            color = T.sub, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        // the two series of samples
        val sub = T.sub; val acc = Look.accent
        if (idle.isNotEmpty() || load.isNotEmpty()) Canvas(Modifier.fillMaxWidth().height(90.dp).padding(top = 8.dp)) {
            val all = idle + load; val top = max(20L, all.maxOrNull() ?: 20L).toFloat()
            val n = all.size.coerceAtLeast(1); val bw = size.width / n
            all.forEachIndexed { k, v -> val hh = v / top * size.height; drawRect(if (k < idle.size) sub else acc, Offset(k * bw + 1, size.height - hh), androidx.compose.ui.geometry.Size(bw - 2, hh)) }
        }
        PButton(if (busy) tr("Measuring…", "Ölçülüyor…") else tr("Start", "Başlat"), Modifier.fillMaxWidth().padding(top = 8.dp)) { if (!busy) run() }
    }
}

@Suppress("unused") private fun clamp(v: Int) = min(max(v, -100), 0)
