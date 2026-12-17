package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.BarMeter
import com.umutk.pulse.Look
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PSwitch
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.net.InetAddress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Data used per site, per app (Bare and any other browser), split into Wi-Fi and mobile data. Android keeps no per-site count, so with root the kernel's
 * connection table (/proc/net/nf_conntrack, byte counting switched on) is read every 15 s (60 s with the screen off) and joined with the socket tables
 * (/proc/net/tcp, udp, v6 too) to know which app each connection belongs to. Each address is named by looking up the big sites' own names through the
 * phone's DNS (the same answers the browser gets), the Meta address blocks, and last the address's own name (PTR).
 * Off by default. Kept 30 days in one text file ("day uid net site rx tx" per line, added up when read).
 */
object SiteUsage {
    private fun sp(c: Context) = c.getSharedPreferences("site_usage", Context.MODE_PRIVATE)
    private fun file(c: Context) = File(c.filesDir, "site_usage.txt")
    fun on(c: Context) = sp(c).getBoolean("on", false)
    fun setOn(c: Context, v: Boolean) { sp(c).edit().putBoolean("on", v).apply(); if (v) start(c) }

    @Volatile private var thread: Thread? = null
    @Volatile var lastError = ""

    /** Starts the reader once per process; only the process that holds the lock file reads, so two processes never count twice. */
    fun start(ctx: Context) {
        val c = ctx.applicationContext
        if (!on(c) || thread?.isAlive == true) return
        thread = Thread({ loop(c) }, "site-usage").apply { isDaemon = true; priority = Thread.MIN_PRIORITY; start() }
    }

    private fun loop(c: Context) {
        val lock = runCatching { RandomAccessFile(File(c.filesDir, "site_usage.lock"), "rw").channel }.getOrNull() ?: return
        var held: java.nio.channels.FileLock? = null
        try {
            while (on(c)) {
                if (held == null) held = runCatching { lock.tryLock() }.getOrNull()
                if (held == null) { Thread.sleep(60_000); continue }
                runCatching { poll(c) }.onFailure { lastError = it.message.orEmpty() }
                val pm = c.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                Thread.sleep(if (pm.isInteractive) 15_000 else 60_000)
            }
        } catch (_: InterruptedException) {
        } finally { runCatching { held?.release(); lock.close() }; flush(c); thread = null }
    }

    // ------------------------------------------------------------------ reading the kernel tables

    private var acctSet = false
    private val last = HashMap<String, LongArray>()        // connection -> tx, rx already counted
    private val owner = HashMap<String, Int>()             // "lport|rip|rport" -> uid (kept after the socket closes)
    private val pending = HashMap<String, LongArray>()      // "day uid net site" -> rx, tx not written yet
    private var lastFlush = 0L

    private fun poll(c: Context) {
        if (Shell.root != true && !Shell.detectRoot()) { lastError = "root"; return }
        if (!acctSet) {
            Shell.runRoot("sysctl -w net.netfilter.nf_conntrack_acct=1 >/dev/null 2>&1 || echo 1 > /proc/sys/net/netfilter/nf_conntrack_acct")
            acctSet = true
        }
        val out = Shell.runRoot("cat /proc/net/nf_conntrack 2>/dev/null; echo @@SOCK; for f in tcp tcp6 udp udp6; do cat /proc/net/\$f 2>/dev/null; done")
        val ct = out.substringBefore("@@SOCK")
        if (ct.isBlank()) { lastError = "conntrack"; return }
        if (!ct.contains("bytes=")) { lastError = "acct"; return }
        lastError = ""
        // the sockets: who owns which connection
        out.substringAfter("@@SOCK").lineSequence().forEach { l ->
            val f = l.trim().split(Regex("\\s+"))
            if (f.size < 8 || !f[1].contains(':') || f[0] == "sl") return@forEach
            val uid = f[7].toIntOrNull() ?: return@forEach
            val lp = f[1].substringAfter(':').toIntOrNull(16) ?: return@forEach
            val r = f[2]; val rip = hexIp(r.substringBefore(':')) ?: return@forEach
            val rp = r.substringAfter(':').toIntOrNull(16) ?: return@forEach
            if (rp == 0) return@forEach
            owner["$lp|$rip|$rp"] = uid
        }
        val net = netType(c)
        val day = DAY.format(Date())
        val seen = HashSet<String>()
        ct.lineSequence().forEach { l ->
            val t = l.trim().split(Regex("\\s+"))
            if (t.size < 6) return@forEach
            val proto = t[2]
            if (proto != "tcp" && proto != "udp") return@forEach
            fun at(k: String, n: Int): String? { var i = 0; t.forEach { w -> if (w.startsWith("$k=")) { if (i == n) return w.substringAfter('='); i++ } }; return null }
            val src = at("src", 0) ?: return@forEach; val dst = norm(at("dst", 0) ?: return@forEach)
            val sport = at("sport", 0)?.toIntOrNull() ?: return@forEach; val dport = at("dport", 0)?.toIntOrNull() ?: return@forEach
            if (dport == 53 || isLocal(dst)) return@forEach
            val tx = at("bytes", 0)?.toLongOrNull() ?: return@forEach; val rx = at("bytes", 1)?.toLongOrNull() ?: 0L
            val key = "$proto|$src|$sport|$dst|$dport"
            seen += key
            val prev = last[key]
            last[key] = longArrayOf(tx, rx)
            val dTx = if (prev == null) tx else (tx - prev[0]).coerceAtLeast(0); val dRx = if (prev == null) rx else (rx - prev[1]).coerceAtLeast(0)
            if (dTx + dRx == 0L) return@forEach
            val uid = owner["$sport|$dst|$dport"] ?: return@forEach
            val k = "$day $uid $net ${name(dst)}"
            synchronized(this) { val p = pending.getOrPut(k) { LongArray(2) }; p[0] += dRx; p[1] += dTx }
        }
        last.keys.retainAll(seen)
        if (owner.size > 20_000) owner.clear()
        if (System.currentTimeMillis() - lastFlush > 60_000) flush(c)
    }

    @Synchronized private fun flush(c: Context) {
        lastFlush = System.currentTimeMillis()
        if (pending.isEmpty()) return
        val text = pending.entries.joinToString("") { (k, v) -> "$k ${v[0]} ${v[1]}\n" }
        pending.clear()
        runCatching { file(c).appendText(text) }
        // squeezed once a day: one line per key, nothing older than 30 days
        if (lastFlush - sp(c).getLong("packed", 0L) > 24 * 3600_000L) runCatching {
            sp(c).edit().putLong("packed", lastFlush).apply()
            val cut = DAY.format(Date(lastFlush - 30L * 24 * 3600_000L))
            val m = LinkedHashMap<String, LongArray>()
            file(c).readLines().forEach { l ->
                val p = l.split(' '); if (p.size < 6 || p[0] < cut) return@forEach
                val k = p.subList(0, p.size - 2).joinToString(" ")
                val a = m.getOrPut(k) { LongArray(2) }; a[0] += p[p.size - 2].toLongOrNull() ?: 0; a[1] += p[p.size - 1].toLongOrNull() ?: 0
            }
            file(c).writeText(m.entries.joinToString("") { (k, v) -> "$k ${v[0]} ${v[1]}\n" })
        }
    }

    private fun netType(c: Context): String {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        return if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) "m" else "w"
    }

    private val DAY get() = SimpleDateFormat("yyyyMMdd", Locale.US)

    /** /proc/net hex address (IPv4: 8 digits, IPv6: 32, each 4-byte word little-endian) to the normal written form. */
    private fun hexIp(h: String): String? = runCatching {
        val words = h.chunked(8).map { w -> w.chunked(2).reversed().map { it.toInt(16).toByte() } }
        val b = words.flatten().toByteArray()
        // an IPv4 address inside IPv6 (::ffff:a.b.c.d)
        if (b.size == 16 && b.take(10).all { it == 0.toByte() } && b[10] == 0xFF.toByte() && b[11] == 0xFF.toByte()) InetAddress.getByAddress(b.copyOfRange(12, 16)).hostAddress
        else InetAddress.getByAddress(b).hostAddress
    }.getOrNull()

    private fun norm(ip: String) = runCatching { InetAddress.getByName(ip).hostAddress ?: ip }.getOrDefault(ip)   // a literal: no DNS asked

    private fun isLocal(ip: String) = ip.startsWith("127.") || ip.startsWith("10.") || ip.startsWith("192.168.") || ip.startsWith("169.254.") || ip == "::1" ||
        ip.startsWith("fe80") || Regex("^172\\.(1[6-9]|2\\d|3[01])\\.").containsMatchIn(ip)

    // ------------------------------------------------------------------ naming an address

    /** The big sites by their own host names: looked up through the phone's DNS every 30 minutes, so their current addresses are known. */
    private val KNOWN = linkedMapOf(
        "YouTube" to listOf("youtube.com", "www.youtube.com", "m.youtube.com", "youtubei.googleapis.com", "i.ytimg.com", "yt3.ggpht.com", "redirector.googlevideo.com", "s.ytimg.com", "music.youtube.com"),
        "Instagram" to listOf("instagram.com", "www.instagram.com", "i.instagram.com", "graph.instagram.com", "scontent.cdninstagram.com", "static.cdninstagram.com"),
        "Facebook" to listOf("facebook.com", "www.facebook.com", "m.facebook.com", "static.xx.fbcdn.net", "scontent.xx.fbcdn.net"),
        "Reddit" to listOf("reddit.com", "www.reddit.com", "old.reddit.com", "gql.reddit.com", "oauth.reddit.com", "i.redd.it", "v.redd.it", "preview.redd.it", "external-preview.redd.it", "styles.redditmedia.com", "www.redditstatic.com"),
        "TikTok" to listOf("tiktok.com", "www.tiktok.com", "m.tiktok.com", "v16-webapp-prime.tiktok.com", "v19-webapp-prime.tiktok.com"),
        "X (Twitter)" to listOf("x.com", "twitter.com", "api.x.com", "pbs.twimg.com", "video.twimg.com", "abs.twimg.com"),
        "Twitch" to listOf("twitch.tv", "www.twitch.tv", "static-cdn.jtvnw.net", "usher.ttvnw.net"),
        "Discord" to listOf("discord.com", "cdn.discordapp.com", "media.discordapp.net"),
        "WhatsApp" to listOf("web.whatsapp.com", "mmg.whatsapp.net"),
        "Netflix" to listOf("netflix.com", "www.netflix.com"),
    )
    private val known = ConcurrentHashMap<String, String>()
    private var knownAt = 0L
    private val names = ConcurrentHashMap<String, String>()

    /** Meta's own address blocks (Instagram and Facebook share them). */
    private val META = listOf("157.240.", "31.13.", "179.60.19", "185.60.21", "66.220.1", "69.63.1", "69.171.", "129.134.", "102.132.", "163.70.", "2a03:2880:")

    private fun refreshKnown() {
        if (System.currentTimeMillis() - knownAt < 30 * 60_000L) return
        knownAt = System.currentTimeMillis()
        KNOWN.forEach { (site, hosts) -> hosts.forEach { h -> runCatching { InetAddress.getAllByName(h).forEach { a -> a.hostAddress?.let { known[it] = site } } } } }
    }

    private fun name(ip: String): String {
        names[ip]?.let { return it }
        refreshKnown()
        val n = known[ip]
            ?: if (META.any { ip.startsWith(it) }) "Instagram / Facebook" else null
            ?: fromPtr(runCatching { InetAddress.getByName(ip).canonicalHostName }.getOrNull().orEmpty(), ip)
        names[ip] = n
        return n
    }

    /** The address's own name (PTR), shortened to its site; the address itself when it has none. */
    private fun fromPtr(h: String, ip: String): String {
        val host = h.lowercase()
        if (host.isEmpty() || host == ip) return ip
        return when {
            host.contains("googlevideo") || host.contains("youtube") || host.contains("ytimg") -> "YouTube"
            host.endsWith("1e100.net") || host.contains("google") -> "Google (YouTube, Search…)"
            host.contains("fbcdn") || host.contains("facebook") || host.contains("instagram") -> "Instagram / Facebook"
            host.contains("reddit") || host.contains("redd.it") -> "Reddit"
            host.contains("tiktok") || host.contains("bytedance") || host.contains("byteoversea") -> "TikTok"
            host.contains("twimg") || host.contains("twitter") -> "X (Twitter)"
            host.contains("fastly") -> "Fastly (Reddit, GitHub…)"
            host.contains("cloudflare") -> "Cloudflare (many sites)"
            host.contains("akamai") -> "Akamai (many sites)"
            host.contains("amazonaws") || host.contains("cloudfront") -> "Amazon (many sites)"
            else -> host.split('.').takeLast(if (Regex("\\.(com|net|org|gov|edu|gen|bel|k12)\\.[a-z]{2}$").containsMatchIn(host)) 3 else 2).joinToString(".")
        }
    }

    // ------------------------------------------------------------------ reading the record

    class Site(val site: String, val rx: Long, val tx: Long) { val total get() = rx + tx }

    /** Totals of the last [days] days (today included), for [uids] (empty: every app), net "w", "m" or "" (both). Pending lines count too. */
    fun read(c: Context, days: Int, uids: Set<Int>, net: String): Pair<List<Site>, Set<Int>> {
        flush(c)
        val cut = DAY.format(Date(System.currentTimeMillis() - (days - 1) * 24L * 3600_000L))
        val m = HashMap<String, LongArray>(); val apps = HashSet<Int>()
        runCatching { file(c).readLines() }.getOrDefault(emptyList()).forEach { l ->
            val p = l.split(' '); if (p.size < 6 || p[0] < cut) return@forEach
            val uid = p[1].toIntOrNull() ?: return@forEach
            apps += uid
            if (uids.isNotEmpty() && uid !in uids) return@forEach
            if (net.isNotEmpty() && p[2] != net) return@forEach
            val site = p.subList(3, p.size - 2).joinToString(" ")
            val a = m.getOrPut(site) { LongArray(2) }; a[0] += p[p.size - 2].toLongOrNull() ?: 0; a[1] += p[p.size - 1].toLongOrNull() ?: 0
        }
        return m.map { (k, v) -> Site(k, v[0], v[1]) }.sortedByDescending { it.total } to apps
    }

    /** The browsers on the phone (every app that opens web links), by uid. */
    fun browsers(c: Context): Map<Int, String> = runCatching {
        val pm = c.packageManager
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")), android.content.pm.PackageManager.MATCH_ALL)
            .mapNotNull { r -> runCatching { pm.getApplicationInfo(r.activityInfo.packageName, 0) }.getOrNull() }
            .associate { it.uid to pm.getApplicationLabel(it).toString() }
    }.getOrDefault(emptyMap())

    fun label(c: Context, uid: Int): String = runCatching {
        val pm = c.packageManager
        val pkg = pm.getPackagesForUid(uid)?.firstOrNull() ?: return "uid $uid"
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault("uid $uid")
}

private fun siteBytes(b: Long): String = when {
    b >= 1L shl 30 -> "%.2f GB".format(b / 1073741824.0)
    b >= 1L shl 20 -> "%.1f MB".format(b / 1048576.0)
    else -> "%.0f KB".format(b / 1024.0)
}

/** The per-site page inside Network usage: the switch, the app (browsers first, Bare included), Wi-Fi / mobile, the range and the sites. */
@Composable
fun SiteUsagePanel() {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(SiteUsage.on(ctx)) }
    var days by remember { mutableIntStateOf(1) }
    var net by remember { mutableStateOf("") }
    var app by remember { mutableIntStateOf(-1) }       // -1: every browser, 0: every app, else one uid
    var rev by remember { mutableIntStateOf(0) }
    val browsers = remember { SiteUsage.browsers(ctx) }
    var data by remember { mutableStateOf<Pair<List<SiteUsage.Site>, Set<Int>>?>(null) }
    LaunchedEffect(on) { if (on) SiteUsage.start(ctx); while (on) { delay(30_000); rev++ } }
    LaunchedEffect(days, net, app, rev) {
        data = withContext(Dispatchers.IO) { SiteUsage.read(ctx, days, when (app) { -1 -> browsers.keys; 0 -> emptySet(); else -> setOf(app) }, net) }
    }
    val apps = remember(data) { (data?.second.orEmpty()).associateWith { browsers[it] ?: SiteUsage.label(ctx, it) }.entries.sortedBy { if (it.key in browsers) 0 else 1 } }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            PCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.PIcon("globe", Look.accent, 20.dp)
                    Text(tr("Record data per site (root)", "Site başına veriyi kaydet (root)"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
                    PSwitch(on, { v -> on = v; SiteUsage.setOn(ctx, v) })
                }
                val err = SiteUsage.lastError
                if (on && err.isNotEmpty()) Text(when (err) {
                    "root" -> tr("Needs root: Android keeps no per-site count for apps.", "Root gerekir: Android uygulamalar için site başına sayım tutmuyor.")
                    "conntrack", "acct" -> tr("This kernel does not show its connection table with byte counts.", "Bu çekirdek bağlantı tablosunu bayt sayılarıyla göstermiyor.")
                    else -> err
                }, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to tr("Today", "Bugün"), 7 to tr("7 days", "7 gün"), 30 to tr("30 days", "30 gün")).forEach { (d, n) -> PChip(days == d, n) { days = d } }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("" to tr("Both", "Hepsi"), "w" to "Wi-Fi", "m" to tr("Mobile data", "Mobil veri")).forEach { (k, n) -> PChip(net == k, n) { net = k } }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PChip(app == -1, tr("Browsers", "Tarayıcılar")) { app = -1 }
                PChip(app == 0, tr("All apps", "Tüm uygulamalar")) { app = 0 }
                apps.forEach { (uid, n) -> PChip(app == uid, n) { app = uid } }
            }
            val list = data?.first.orEmpty()
            val total = list.sumOf { it.total }
            if (list.isNotEmpty()) Text(tr("Total ", "Toplam ") + siteBytes(total), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
            else Text(if (on) tr("Nothing recorded in this range yet.", "Bu aralıkta henüz kayıt yok.") else tr("Off. Counting starts when it is switched on.", "Kapalı. Sayım açılınca başlar."), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        }
        val list = data?.first.orEmpty()
        val top = list.firstOrNull()?.total?.coerceAtLeast(1L) ?: 1L
        items(list.take(80), key = { it.site }) { s ->
            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.site, Modifier.weight(1f), color = T.text, fontSize = 14.sp, maxLines = 1)
                    Text(siteBytes(s.total), color = T.text, fontSize = 13.sp)
                }
                BarMeter(s.total.toFloat() / top, if (s.site in SOCIAL) Color(0xFFFF8A3D) else Look.accent, h = 6.dp)
                Text("↓ ${siteBytes(s.rx)}  ↑ ${siteBytes(s.tx)}", color = T.sub, fontSize = 11.sp)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** Shown in orange: the sites a social media data package usually covers. */
private val SOCIAL = setOf("YouTube", "Instagram", "Facebook", "Instagram / Facebook", "Reddit", "TikTok", "X (Twitter)", "Twitch", "Discord", "WhatsApp")
