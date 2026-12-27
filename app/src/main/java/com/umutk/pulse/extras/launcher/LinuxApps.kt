package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.features.TermMono
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The apps each Linux desktop comes with, drawn in that desktop's own skin and opened in its windows: the terminal, the file manager, the text editor, the system
 * monitor, and on Kali the tools menu with its numbered groups. Their names follow the distribution (Konsole and Dolphin on Kali's Plasma, Mousepad on Xfce ...).
 */
internal object LinuxApps {
    /** [desk]: shown among the desktop's own icons too (the rest are in the menus). */
    data class App(val id: String, val en: String, val trName: String, val icon: String, val route: String, val desk: Boolean = true)

    fun of(look: String): List<App> {
        // Kali on Xfce (its default) has Xfce's apps with QTerminal; Kali on Plasma has KDE's
        val kali = look == "kali"; val plasma = Plasma.on(look); val e17 = E17.on(look); val xfce = lxXfce(look) || (look == "debian" && !debGnome()); val mint = look == "linuxmint"
        val term = when { e17 -> "Terminology"; kali -> "QTerminal"; xfce -> "Xfce Terminal"; isDebGnome(look) -> "Console"; else -> "Terminal" }
        val files = when { plasma -> "Dolphin"; xfce -> "Thunar"; mint -> "Nemo"; else -> "Files" }
        val edit = when { plasma -> "KWrite"; xfce -> "Mousepad"; mint -> "Xed"; else -> "Text Editor" }
        val mon = when { plasma -> "KSysGuard"; xfce -> "Task Manager"; else -> "System Monitor" }
        return listOfNotNull(
            if (kali) App("kali", "Kali Tools", "Kali Araçları", "lock", "linux:kali") else null,
            App("term", term, when (term) { "Terminal" -> "Uçbirim"; "Console" -> "Konsol"; else -> term }, "terminal", "page:terminal"),
            App("files", files, if (files == "Files") "Dosyalar" else files, "folder", "page:filestabs"),
            App("edit", edit, if (edit == "Text Editor") "Metin Düzenleyici" else edit, "notes", "linux:edit"),
            App("mon", mon, if (mon == "KSysGuard") mon else tr("System Monitor", "Sistem İzleyici"), "performance", "linux:sysmon"),
            App("mix", "Linux Mix", "Linux Mix", "palette", "linux:mix"),
            DistroKit.name(DistroKit.distroId(look)).let { App("distro", it, it, "sparkle", "linux:distro") },
            App("deck", "Command Deck", "Kumanda Merkezi", "mic", "linux:deck"),
            App("pc", "Windows 11 PC", "Windows 11 Bilgisayar", "laptop", "win:pc"),
            App("x", "Linux Programs", "Linux Programları", "apps", "linux:apps"),
            App("store", linuxStoreName(look), linuxStoreName(look), "download", "linux:store"),
            App("updates", if (look == "ubuntu") "Software Updater" else "Update Manager", if (look == "ubuntu") "Yazılım Güncelleyici" else "Güncelleme Yöneticisi", "download", "linux:updates", desk = false),
            App("disk", "Disk Usage Analyzer", "Disk Kullanım Çözümleyici", "disk", "linux:disk", desk = false),
            App("shot", if (xfce || kali) "Screenshooter" else "Screenshot", "Ekran Görüntüsü", "camera", "linux:shot", desk = false),
            App("clip", if (xfce || kali) "Clipman" else "Clipboard", if (xfce || kali) "Clipman" else "Pano", "clipboard", "linux:clip", desk = false),
            App("notify", "Notifications", "Bildirimler", "bell", "linux:notify", desk = false),
        ) + more(look, kali, xfce, mint)
    }

    /**
     * The rest of a Linux desktop's programs, each one a real Pulse app in a window of the desktop (named as that desktop names the program). They are in the
     * menus and in "Linux Programs"; only the browser is among the desktop's own icons. [route] is a page of Pulse (the ones the launcher's windows can open).
     */
    private fun more(look: String, kali: Boolean, xfce: Boolean, mint: Boolean): List<App> {
        val gnome = !xfce && !kali && !mint
        fun a(id: String, en: String, tr: String, icon: String, route: String, desk: Boolean = false) = App(id, en, tr, icon, route, desk)
        return listOf(
            *(if (kali) arrayOf(a("kalidesk", "Kali Linux Desktop", "Kali Linux Masaüstü", "laptop", "kalidesk"), a("kalitweaks", "Kali Tweaks", "Kali Tweaks", "tune", "kalitweaks"), a("kaliroot", "Kali Linux Shell", "Kali Linux Kabuğu", "terminal", "kaliroot"), a("undercover", "Kali Undercover Mode", "Kali Gizli Mod", "shieldOk", "undercover")) else emptyArray<App>()),
            a("web", if (kali || xfce) "Firefox ESR" else "Web", if (kali || xfce) "Firefox ESR" else "Web", "globe", "browser", desk = true),
            a("calc", if (gnome) "Calculator" else if (kali) "Qalculate!" else "Calculator", "Hesap Makinesi", "calc", "calculator"),
            a("img", if (xfce || kali) "Ristretto" else if (mint) "Image Viewer" else "Image Viewer", if (xfce || kali) "Ristretto" else "Resim Görüntüleyici", "image", "win:gallery"),
            a("music", if (gnome) "Rhythmbox" else "Parole", if (gnome) "Rhythmbox" else "Parole", "music", "music"),
            a("video", if (mint) "Celluloid" else "VLC", if (mint) "Celluloid" else "VLC", "play", "video"),
            a("code", "Geany", "Geany", "code", "code"),
            a("office", "LibreOffice", "LibreOffice", "document", "office"),
            a("draw", "Drawing", "Çizim", "edit", "paint"),
            a("gimp", "GIMP", "GIMP", "image", "studio:photo"),
            a("cheese", "Cheese", "Cheese", "camera", "camera"),
            a("book", "Document Viewer", "Belge Görüntüleyici", "document", "ebook"),
            a("rec", "SimpleScreenRecorder", "Ekran Kaydedici", "play", "screenrec"),
            a("clock", "Clocks", "Saatler", "stopwatch", "clock"),
            a("maps", "Maps", "Haritalar", "location", "maps"),
            a("chat", "Pidgin", "Pidgin", "notes", "messages"),
            a("mail", "Thunderbird", "Thunderbird", "bell", "tempmail"),
            a("bleach", "BleachBit", "BleachBit", "delete", "cache"),
            a("psensor", "Psensor", "Psensor", "performance", "tempgraph"),
            a("power", "Power Statistics", "Güç İstatistikleri", "power", "battery"),
            a("qr", "ZBar QR", "ZBar QR", "selectAll", "qr"),
            a("hw", "HardInfo", "HardInfo", "memory", "toolkit"),
            a("dl", "Transmission", "Transmission", "download", "downloads"),
            a("game", "GNOME Games", "Oyunlar", "play", "gamehub"),
            a("warp", "Warpinator", "Warpinator", "share", "localsend"),
            a("noise", "Noise Player", "Gürültü Çalar", "volume", "whitenoise"),
            a("assist", if (kali) "Dragon Assistant" else "Assistant", if (kali) "Ejderha Asistan" else "Asistan", "voice", "ai"),
            a("health", "Health", "Sağlık", "touch", "health"),
            a("services", "Services", "Hizmetler", "settings", "page:services"),
            a("startup", "Session and Startup", "Oturum ve Başlangıç", "power", "page:startup"),
            a("htop", "Process Viewer", "İşlem Görüntüleyici", "terminal", "page:processes"),
            a("notifs", "Notification History", "Bildirim Geçmişi", "history", "notifhist"),
        )
    }

    /** The launcher's entries for the apps of [look] (empty for a look that is not Linux). */
    fun entries(look: String, deskOnly: Boolean = false): List<LaunchApp> = if (look !in LINUX_LOOKS) emptyList() else of(look).filter { !deskOnly || it.desk }.map { LaunchApp(tr(it.en, it.trName), "pulse:x:" + it.route, null, iconKey = it.icon) }
}

/** The colours of a Linux app's window: the distribution's dark theme, with a pure black body for the terminal parts. */
private fun dcol(): Distro = distro(LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali")

// ---------------------------------------------------------------- Kali tools

private class KTool(val cmd: String, val en: String, val trName: String, val hint: String, val go: suspend (Context, String, (String) -> Unit) -> Unit)

private fun sh(cmd: Array<String>, out: (String) -> Unit) {
    val p = ProcessBuilder(*cmd).redirectErrorStream(true).start()
    p.inputStream.bufferedReader().useLines { s -> s.forEach(out) }
    p.waitFor()
}

private val PORTS = listOf(21 to "ftp", 22 to "ssh", 23 to "telnet", 25 to "smtp", 53 to "domain", 80 to "http", 110 to "pop3", 111 to "rpcbind", 135 to "msrpc", 139 to "netbios-ssn",
    143 to "imap", 443 to "https", 445 to "microsoft-ds", 465 to "smtps", 587 to "submission", 993 to "imaps", 995 to "pop3s", 1433 to "ms-sql-s", 1883 to "mqtt", 3306 to "mysql",
    3389 to "ms-wbt-server", 5000 to "upnp", 5432 to "postgresql", 5555 to "adb", 5900 to "vnc", 6379 to "redis", 8000 to "http-alt", 8080 to "http-proxy", 8443 to "https-alt", 9100 to "jetdirect", 27017 to "mongodb")

private fun hostOf(s: String) = s.trim().removePrefix("https://").removePrefix("http://").substringBefore('/').substringBefore(' ')

private fun hashOf(alg: String, s: String) = java.security.MessageDigest.getInstance(alg).digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

private val KALI_GROUPS: List<Pair<String, List<KTool>>> by lazy { listOf(
    "01 - Information Gathering" to listOf(
        KTool("nmap", "Port scan", "Port tarama", "192.168.1.1") { _, a, o ->
            val h = hostOf(a); val ip = java.net.InetAddress.getByName(h)
            o("Starting Nmap-style scan for $h (${ip.hostAddress})"); var open = 0; val t0 = System.currentTimeMillis()
            o("PORT      STATE  SERVICE")
            for ((p, n) in PORTS) runCatching { java.net.Socket().use { it.connect(java.net.InetSocketAddress(ip, p), 350) }; open++; o("%-9s open   %s".format("$p/tcp", n)) }
            o("Not shown: ${PORTS.size - open} closed ports"); o("Scan done: 1 IP address scanned in %.2f seconds".format((System.currentTimeMillis() - t0) / 1000f))
        },
        KTool("ping", "Ping", "Ping", "kali.org") { _, a, o -> sh(arrayOf("ping", "-c", "4", hostOf(a)), o) },
        KTool("dig", "DNS lookup", "DNS sorgusu", "kali.org") { _, a, o ->
            val h = hostOf(a); o(";; QUESTION SECTION:"); o(";$h.\t\tIN\tA"); o(""); o(";; ANSWER SECTION:")
            java.net.InetAddress.getAllByName(h).forEach { o("$h.\t300\tIN\t${if (it is java.net.Inet6Address) "AAAA" else "A"}\t${it.hostAddress}") }
        },
        KTool("whois", "Whois", "Whois", "kali.org") { _, a, o ->
            fun ask(server: String, q: String): String = java.net.Socket(server, 43).use { s -> s.soTimeout = 8000; s.getOutputStream().write("$q\r\n".toByteArray()); s.getInputStream().bufferedReader().readText() }
            val h = hostOf(a); val first = ask("whois.iana.org", h)
            val refer = Regex("(?m)^refer:\\s*(\\S+)").find(first)?.groupValues?.get(1)
            (if (refer != null) ask(refer, h) else first).lines().filter { it.isNotBlank() && !it.startsWith("%") }.take(80).forEach(o)
        },
        KTool("ip a", "Interfaces", "Arayüzler", "") { _, _, o ->
            java.net.NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().forEachIndexed { i, n ->
                o("${i + 1}: ${n.name}: <${if (n.isUp) "UP" else "DOWN"}${if (n.isLoopback) ",LOOPBACK" else ""}> mtu ${runCatching { n.mtu }.getOrDefault(0)}")
                n.hardwareAddress?.let { m -> o("    link/ether " + m.joinToString(":") { "%02x".format(it) }) }
                n.interfaceAddresses.forEach { ad -> o("    ${if (ad.address is java.net.Inet6Address) "inet6" else "inet"} ${ad.address.hostAddress?.substringBefore('%')}/${ad.networkPrefixLength}") }
            }
        },
    ),
    "02 - Vulnerability Analysis" to listOf(
        KTool("sslscan", "TLS certificate", "TLS sertifikası", "kali.org") { _, a, o ->
            val h = hostOf(a)
            (javax.net.ssl.SSLSocketFactory.getDefault().createSocket(h, 443) as javax.net.ssl.SSLSocket).use { s ->
                s.soTimeout = 8000; s.startHandshake(); val ss = s.session
                o("Protocol: ${ss.protocol}"); o("Cipher:   ${ss.cipherSuite}")
                (ss.peerCertificates.firstOrNull() as? java.security.cert.X509Certificate)?.let { c ->
                    o("Subject:  ${c.subjectX500Principal.name}"); o("Issuer:   ${c.issuerX500Principal.name}")
                    o("Valid:    ${c.notBefore} → ${c.notAfter}"); o("Key:      ${c.publicKey.algorithm}")
                    val days = (c.notAfter.time - System.currentTimeMillis()) / 86_400_000L
                    o(if (days < 0) "[!] Certificate expired" else if (days < 21) "[!] Expires in $days days" else "[+] Expires in $days days")
                }
            }
        },
        KTool("headers", "Security headers", "Güvenlik başlıkları", "https://kali.org") { _, a, o ->
            val u = if (a.trim().startsWith("http")) a.trim() else "https://" + a.trim()
            val c = (java.net.URL(u).openConnection() as java.net.HttpURLConnection).apply { requestMethod = "HEAD"; connectTimeout = 8000; readTimeout = 8000; instanceFollowRedirects = true }
            o("HTTP ${c.responseCode} ${c.responseMessage ?: ""}")
            listOf("Strict-Transport-Security", "Content-Security-Policy", "X-Frame-Options", "X-Content-Type-Options", "Referrer-Policy", "Permissions-Policy").forEach { k ->
                o((if (c.getHeaderField(k) != null) "[+] " else "[-] missing ") + k + (c.getHeaderField(k)?.let { ": " + it.take(80) } ?: ""))
            }
            c.getHeaderField("Server")?.let { o("[i] Server: $it") }
            c.disconnect()
        },
    ),
    "03 - Web Application Analysis" to listOf(
        KTool("curl -I", "HTTP headers", "HTTP başlıkları", "https://kali.org") { _, a, o ->
            val u = if (a.trim().startsWith("http")) a.trim() else "https://" + a.trim()
            val c = (java.net.URL(u).openConnection() as java.net.HttpURLConnection).apply { requestMethod = "HEAD"; connectTimeout = 8000; readTimeout = 8000; instanceFollowRedirects = false }
            o("HTTP/1.1 ${c.responseCode} ${c.responseMessage ?: ""}")
            c.headerFields.filterKeys { it != null }.forEach { (k, v) -> o("$k: ${v.joinToString(", ")}") }
            c.disconnect()
        },
        KTool("robots", "robots.txt", "robots.txt", "kali.org") { _, a, o ->
            val c = (java.net.URL("https://" + hostOf(a) + "/robots.txt").openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 8000 }
            o("HTTP ${c.responseCode}"); if (c.responseCode == 200) c.inputStream.bufferedReader().readLines().take(120).forEach(o)
            c.disconnect()
        },
    ),
    "04 - Password Attacks" to listOf(
        KTool("hashid", "Hash identifier", "Hash tanıma", "5f4dcc3b5aa765d61d8327deb882cf99") { _, a, o ->
            val s = a.trim(); val hex = s.matches(Regex("[0-9a-fA-F]+"))
            o("Analyzing '$s'")
            val g = when {
                s.startsWith("\$2a$") || s.startsWith("\$2b$") || s.startsWith("\$2y$") -> listOf("bcrypt")
                s.startsWith("\$6$") -> listOf("SHA-512 Crypt"); s.startsWith("\$5$") -> listOf("SHA-256 Crypt"); s.startsWith("\$1$") -> listOf("MD5 Crypt")
                s.startsWith("\$argon2") -> listOf("Argon2")
                hex && s.length == 32 -> listOf("MD5", "MD4", "NTLM", "LM"); hex && s.length == 40 -> listOf("SHA-1", "RIPEMD-160")
                hex && s.length == 56 -> listOf("SHA-224", "SHA3-224"); hex && s.length == 64 -> listOf("SHA-256", "SHA3-256", "BLAKE2s")
                hex && s.length == 96 -> listOf("SHA-384", "SHA3-384"); hex && s.length == 128 -> listOf("SHA-512", "SHA3-512", "Whirlpool", "BLAKE2b")
                hex && s.length == 8 -> listOf("CRC-32", "Adler-32")
                else -> emptyList()
            }
            if (g.isEmpty()) o("[-] Unknown hash") else g.forEach { o("[+] $it") }
        },
        KTool("hash", "Hash text", "Metin özeti", "password") { _, a, o ->
            listOf("MD5", "SHA-1", "SHA-256", "SHA-512").forEach { o("%-8s %s".format(it, hashOf(it, a))) }
        },
    ),
    "05 - Wireless Attacks" to listOf(
        KTool("iwconfig", "Wi-Fi link", "Wi-Fi bağlantısı", "") { c, _, o ->
            val w = c.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
            @Suppress("DEPRECATION") val i = w.connectionInfo
            o("wlan0     IEEE 802.11  ESSID:${i.ssid}"); o("          Frequency:${i.frequency / 1000f} GHz  Access Point: ${i.bssid ?: "Not-Associated"}")
            o("          Bit Rate=${i.linkSpeed} Mb/s"); o("          Link Quality=${android.net.wifi.WifiManager.calculateSignalLevel(i.rssi, 70)}/70  Signal level=${i.rssi} dBm")
        },
    ),
    "06 - Sniffing & Spoofing" to listOf(
        KTool("netstat", "Connections", "Bağlantılar", "") { _, _, o ->
            val st = mapOf("01" to "ESTABLISHED", "02" to "SYN_SENT", "06" to "TIME_WAIT", "08" to "CLOSE_WAIT", "0A" to "LISTEN")
            fun addr(h: String): String { val (ip, port) = h.split(':'); val p = port.toInt(16)
                return if (ip.length == 8) ip.chunked(2).reversed().joinToString(".") { it.toInt(16).toString() } + ":$p" else "[v6]:$p" }
            var any = false
            o("Proto Local Address          Foreign Address        State")
            for (f in listOf("/proc/net/tcp", "/proc/net/tcp6")) runCatching {
                java.io.File(f).readLines().drop(1).forEach { l -> val c = l.trim().split(Regex("\\s+")); any = true
                    o("%-5s %-22s %-22s %s".format(if (f.endsWith("6")) "tcp6" else "tcp", addr(c[1]), addr(c[2]), st[c[3]] ?: c[3])) }
            }
            if (!any) o("netstat: /proc/net is closed to apps on this Android")
        },
    ),
    "07 - Forensics" to listOf(
        KTool("base64", "Base64 encode", "Base64 kodla", "hello") { _, a, o -> o(android.util.Base64.encodeToString(a.toByteArray(), android.util.Base64.NO_WRAP)) },
        KTool("base64 -d", "Base64 decode", "Base64 çöz", "aGVsbG8=") { _, a, o -> o(String(android.util.Base64.decode(a.trim(), android.util.Base64.DEFAULT))) },
        KTool("sha256sum", "File checksum", "Dosya özeti", "/sdcard/Download/file.iso") { _, a, o ->
            val f = java.io.File(a.trim()); val md = java.security.MessageDigest.getInstance("SHA-256"); val buf = ByteArray(1 shl 16)
            f.inputStream().use { s -> while (true) { val n = s.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
            o(md.digest().joinToString("") { "%02x".format(it) } + "  " + f.name)
        },
    ),
) }

/**
 * Kali's tools as an app: the real tools of Kali's menu (each put in the Linux environment the first time and run in a terminal window), or the
 * quick tools that run at once without setting anything up.
 */
@Composable
fun KaliToolsApp() {
    val d = dcol()
    var quick by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF151A22)).padding(horizontal = 6.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(false to tr("Kali tools", "Kali araçları"), true to tr("Quick tools", "Hızlı araçlar")).forEach { (q, label) ->
                Text(label, color = if (q == quick) Color.White else d.sub, fontSize = 12.sp,
                    modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(if (q == quick) d.accent.copy(alpha = .4f) else Color.Transparent).clickable { quick = q }.padding(horizontal = 10.dp, vertical = 5.dp))
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { if (quick) KaliQuickTools() else KaliMenuTools(d) }
    }
}

/** The quick tools: the numbered groups on the left, the tools of a group, and a terminal that runs the picked one. */
@Composable
private fun KaliQuickTools() {
    val d = dcol()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var group by remember { mutableStateOf(0) }
    var tool by remember { mutableStateOf<KTool?>(null) }
    var arg by remember { mutableStateOf("") }
    val out = remember { mutableStateListOf<String>() }
    var job by remember { mutableStateOf<Job?>(null) }
    val list = rememberLazyListState()
    LaunchedEffect(out.size) { if (out.isNotEmpty()) list.scrollToItem(out.size - 1) }
    val mono = TermMono
    val blue = Color(0xFF5FB3FF)
    fun run() {
        val t = tool ?: return
        job?.cancel()
        out += "┌──(kali㉿pulse)-[~]"; out += "└─$ ${t.cmd} ${arg.trim()}".trimEnd()
        job = scope.launch {
            withContext(Dispatchers.IO) { runCatching { t.go(ctx, arg) { line -> scope.launch { out += line } } }.onFailure { e -> scope.launch { out += "${t.cmd}: ${e.message ?: e.javaClass.simpleName}" } } }
            out += ""
        }
    }
    Row(Modifier.fillMaxSize().background(Color.Black)) {
        LazyColumn(Modifier.width(150.dp).fillMaxHeight().background(Color(0xFF10141B))) {
            items(KALI_GROUPS.size) { i ->
                val on = i == group
                Text(KALI_GROUPS[i].first, color = if (on) Color.White else d.sub, fontSize = 11.sp, fontFamily = mono, maxLines = 2,
                    modifier = Modifier.fillMaxWidth().background(if (on) d.accent.copy(alpha = .35f) else Color.Transparent).clickable { group = i }.padding(horizontal = 8.dp, vertical = 8.dp))
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF151A22)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    KALI_GROUPS[group].second.forEach { t ->
                        val on = t === tool
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(if (on) d.accent.copy(alpha = .3f) else Color.Transparent)
                            .clickable { tool = t; arg = t.hint }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(t.cmd, color = blue, fontFamily = mono, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(96.dp))
                            Text(tr(t.en, t.trName), color = d.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), state = list) {
                items(out.size) { i ->
                    val l = out[i]
                    Text(l, color = when { l.startsWith("┌") || l.startsWith("└") -> d.accent; l.startsWith("[+]") -> Color(0xFF6BE27A); l.startsWith("[-]") || l.startsWith("[!]") -> Color(0xFFFF6B6B); else -> d.text },
                        fontFamily = mono, fontSize = 12.sp)
                }
            }
            tool?.let { t ->
                Row(Modifier.fillMaxWidth().border(1.dp, d.accent.copy(alpha = .4f)).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$ ${t.cmd} ", color = blue, fontFamily = mono, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    BasicTextField(arg, { arg = it }, singleLine = true, textStyle = TextStyle(color = d.text, fontFamily = mono, fontSize = 13.sp), cursorBrush = SolidColor(d.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, autoCorrect = false), keyboardActions = KeyboardActions(onGo = { run() }), modifier = Modifier.weight(1f))
                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(4.dp)).clickable { if (job?.isActive == true) job?.cancel() else run() }, contentAlignment = Alignment.Center) {
                        PIcon(if (job?.isActive == true) "close" else "play", d.accent, 18.dp)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- system monitor

internal fun cpuFreqs(): List<Float> = (0 until Runtime.getRuntime().availableProcessors()).map { i ->
    runCatching {
        val cur = java.io.File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq").readText().trim().toFloat()
        val max = java.io.File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq").readText().trim().toFloat()
        (cur / max).coerceIn(0f, 1f)
    }.getOrDefault(0f)
}

/** GNOME's System Monitor (KSysGuard on Kali, the Xfce Task Manager on Debian): the processes, the CPU / memory / network graphs, the file systems. */
@Composable
fun LinuxSystemMonitor() {
    val d = dcol()
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(1) }
    val cpu = remember { mutableStateListOf<List<Float>>() }
    val mem = remember { mutableStateListOf<Float>() }
    val rx = remember { mutableStateListOf<Float>() }
    var memText by remember { mutableStateOf("") }
    var netText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        var lastRx = android.net.TrafficStats.getTotalRxBytes(); var lastTx = android.net.TrafficStats.getTotalTxBytes()
        while (isActive) {
            val f = withContext(Dispatchers.IO) { cpuFreqs() }
            cpu += f; if (cpu.size > 60) cpu.removeAt(0)
            val mi = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            val used = (mi.totalMem - mi.availMem).toFloat() / mi.totalMem
            mem += used; if (mem.size > 60) mem.removeAt(0)
            memText = "%.1f GiB (%.0f%%) / %.1f GiB".format((mi.totalMem - mi.availMem) / 1073741824f, used * 100, mi.totalMem / 1073741824f)
            val r = android.net.TrafficStats.getTotalRxBytes(); val t = android.net.TrafficStats.getTotalTxBytes()
            val dr = (r - lastRx).coerceAtLeast(0); val dt = (t - lastTx).coerceAtLeast(0); lastRx = r; lastTx = t
            rx += dr.toFloat(); if (rx.size > 60) rx.removeAt(0)
            netText = tr("Receiving", "Alınan") + " ${dr / 1024} KiB/s   " + tr("Sending", "Gönderilen") + " ${dt / 1024} KiB/s"
            delay(1000)
        }
    }
    val procs = remember { mutableStateListOf<Triple<String, String, String>>() }
    LaunchedEffect(tab) {
        if (tab == 0) {
            val l = withContext(Dispatchers.IO) { runCatching {
                val r = mutableListOf<Triple<String, String, String>>()
                sh(arrayOf("ps", "-A", "-o", "PID,RSS,NAME")) { line -> val c = line.trim().split(Regex("\\s+")); if (c.size >= 3 && c[0] != "PID") r += Triple(c[2], c[0], "${(c[1].toLongOrNull() ?: 0) / 1024} MiB") }
                r.sortedByDescending { it.third.removeSuffix(" MiB").toLongOrNull() ?: 0 }
            }.getOrDefault(emptyList()) }
            procs.clear(); procs += l
        }
    }
    val tabs = listOf(tr("Processes", "İşlemler"), tr("Resources", "Kaynaklar"), tr("File Systems", "Dosya Sistemleri"))
    Column(Modifier.fillMaxSize().background(Color(0xFF1A1A1A))) {
        Row(Modifier.fillMaxWidth().padding(6.dp).clip(RoundedCornerShape(if (d.gnome) 8.dp else 3.dp)).background(Color(0xFF2A2A2A))) {
            tabs.forEachIndexed { i, s ->
                Text(s, color = if (i == tab) Color.White else d.sub, fontSize = 13.sp, fontWeight = if (i == tab) FontWeight.Bold else FontWeight.Normal, maxLines = 1,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(if (d.gnome) 8.dp else 3.dp)).background(if (i == tab) d.accent.copy(alpha = .45f) else Color.Transparent).clickable { tab = i }.padding(vertical = 7.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        when (tab) {
            0 -> LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp)) {
                item { Row(Modifier.padding(vertical = 4.dp)) { Text(tr("Process name", "İşlem adı"), color = d.sub, fontSize = 12.sp, modifier = Modifier.weight(1f)); Text("ID", color = d.sub, fontSize = 12.sp, modifier = Modifier.width(60.dp)); Text(tr("Memory", "Bellek"), color = d.sub, fontSize = 12.sp, modifier = Modifier.width(70.dp)) } }
                items(procs.size) { i -> val p = procs[i]
                    Row(Modifier.fillMaxWidth().background(if (i % 2 == 0) Color.Transparent else Color(0xFF222222)).padding(vertical = 3.dp)) {
                        Text(p.first, color = d.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(p.second, color = d.text, fontSize = 12.sp, modifier = Modifier.width(60.dp)); Text(p.third, color = d.text, fontSize = 12.sp, modifier = Modifier.width(70.dp))
                    }
                }
            }
            1 -> Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 10.dp)) {
                val cores = cpu.lastOrNull()?.size ?: 0
                val colors = listOf(d.accent, Color(0xFF6BE27A), Color(0xFFF6D32D), Color(0xFFFF7B63), Color(0xFFC061CB), Color(0xFF62A0EA), Color(0xFFFFA348), Color(0xFF8FF0A4))
                Text(tr("CPU", "İşlemci"), color = d.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
                Graph((0 until cores).map { c -> cpu.map { it.getOrElse(c) { 0f } } }, colors, 1f)
                Row(Modifier.padding(vertical = 4.dp)) { (0 until cores).forEach { c -> Box(Modifier.size(8.dp).background(colors[c % colors.size])); Text(" CPU${c + 1}  ", color = d.sub, fontSize = 10.sp) } }
                Text(tr("Memory", "Bellek"), color = d.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                Graph(listOf(mem.toList()), listOf(d.accent), 1f)
                Text(memText, color = d.sub, fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp))
                Text(tr("Network", "Ağ"), color = d.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                Graph(listOf(rx.toList()), listOf(Color(0xFF62A0EA)), (rx.maxOrNull() ?: 1f).coerceAtLeast(1f))
                Text(netText, color = d.sub, fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp))
                // the battery, read again with every tick of the graphs
                val bat = remember(memText) { runCatching { ctx.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)) }.getOrNull() }
                if (bat != null) {
                    val lvl = bat.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) * 100 / bat.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val st = bat.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
                    val charging = st == android.os.BatteryManager.BATTERY_STATUS_CHARGING || st == android.os.BatteryManager.BATTERY_STATUS_FULL
                    val temp = bat.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
                    val volt = bat.getIntExtra(android.os.BatteryManager.EXTRA_VOLTAGE, 0) / 1000f
                    Text(tr("Battery", "Pil"), color = d.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                    Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF333333))) {
                        Box(Modifier.fillMaxWidth(lvl.coerceIn(0, 100) / 100f).fillMaxHeight().background(if (lvl <= 15 && !charging) Color(0xFFFF6B6B) else Color(0xFF6BE27A)))
                    }
                    Text("$lvl%   " + (if (charging) tr("Charging", "Şarj oluyor") else tr("On battery", "Pilde")) + "   %.1f °C   %.2f V".format(temp, volt),
                        color = d.sub, fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp))
                }
            }
            else -> Column(Modifier.weight(1f).fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("/" to android.os.Environment.getRootDirectory(), "/data" to android.os.Environment.getDataDirectory(), "/sdcard" to android.os.Environment.getExternalStorageDirectory()).forEach { (n, f) ->
                    val s = runCatching { android.os.StatFs(f.path) }.getOrNull() ?: return@forEach
                    val tot = s.totalBytes; val free = s.availableBytes; val frac = if (tot > 0) (tot - free).toFloat() / tot else 0f
                    Column {
                        Row { PIcon("disk", d.text, 16.dp); Text("  $n", color = d.text, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text("%.1f / %.1f GB".format((tot - free) / 1e9, tot / 1e9), color = d.sub, fontSize = 12.sp) }
                        Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF333333))) {
                            Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(d.accent))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Graph(series: List<List<Float>>, colors: List<Color>, top: Float) {
    Canvas(Modifier.fillMaxWidth().height(110.dp).background(Color.Black).border(1.dp, Color(0xFF3A3A3A))) {
        val grid = Color(0xFF2A2A2A)
        for (k in 1..3) drawLine(grid, Offset(0f, size.height * k / 4f), Offset(size.width, size.height * k / 4f))
        for (k in 1..5) drawLine(grid, Offset(size.width * k / 6f, 0f), Offset(size.width * k / 6f, size.height))
        series.forEachIndexed { si, s ->
            if (s.size < 2) return@forEachIndexed
            val p = Path(); val step = size.width / 59f; val x0 = size.width - (s.size - 1) * step
            s.forEachIndexed { i, v -> val x = x0 + i * step; val y = size.height * (1f - (v / top).coerceIn(0f, 1f)); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
            drawPath(p, colors[si % colors.size], style = Stroke(width = 2.dp.toPx()))
        }
    }
}

/**
 * The icons of a Linux desktop: Home, the Trash, the distribution's own apps and the shortcuts the person added. Each can be dragged anywhere
 * (its place is kept), renamed, taken off the desktop; press and hold gives its menu, a tap opens it in a window of that desktop.
 */
@Composable @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal fun LinuxDesktopIcons(look: LauncherLook, iconDp: Int, links: List<LaunchApp>, open: (LaunchApp) -> Unit) {
    val mint = look.id == "linuxmint"
    val ctx = LocalContext.current
    val lx = LauncherPrefs.lx
    val hidden = LauncherPrefs.lxStr("icon.hide." + look.id, "").split(',').filter { it.isNotBlank() }.toSet()
    val added = LauncherPrefs.lxStr("desk.add." + look.id, "").split(',').filter { it.isNotBlank() }
    val all = remember(look.id) { LinuxApps.entries(look.id) }
    // Mint has Nemo's Computer, Home and Trash and keeps its apps in the menu; what the person pinned (apps, files, web addresses) is on all four
    val items = remember(look.id, lx, links) {
        ((if (mint) listOf(LaunchApp(tr("Computer", "Bilgisayar"), "mint:computer", null, iconKey = "computer"), LaunchApp(tr("Home", "Ev"), "mint:home", null, iconKey = "folder"),
            LaunchApp(tr("Trash", "Çöp"), "mint:trash", null, iconKey = "delete"))
        else listOf(LaunchApp(tr("Home", "Ev"), "pulse:files", null, iconKey = "folder"), LaunchApp(tr("Trash", "Çöp"), "pulse:recycle", null, iconKey = "delete")) +
            (if (E17.on(look.id)) listOf(LaunchApp(tr("Root", "Kök"), "file:/", null, iconKey = "folder"), LaunchApp(tr("Temp", "Geçici"), "file:" + ctx.cacheDir.path, null, iconKey = "folder")) else emptyList()) +
            LinuxApps.entries(look.id, deskOnly = true)) + added.mapNotNull { k -> all.firstOrNull { it.pkg == k } } + links)
            .distinctBy { it.pkg }.filter { it.pkg !in hidden }
            .map { a -> LauncherPrefs.lxStr("icon.name." + a.pkg, "").takeIf { it.isNotBlank() }?.let { a.copy(label = it) } ?: a }
    }
    val runNow: (LaunchApp) -> Unit = { a -> if (a.pkg.startsWith("mint:")) mintDeskOpen(a.pkg) else if (a.pkg.startsWith("pulse:") && !a.pkg.startsWith("pulse:extra:")) openDesktopItem(ctx, a.pkg, look.id) else open(a) }
    // with the discs the program goes by way of the player
    val run: (LaunchApp) -> Unit = { a -> if (!DeskShape.take(look.id, a) { runNow(a) }) runNow(a) }
    var renaming by remember { mutableStateOf<LaunchApp?>(null) }
    var adding by remember { mutableStateOf(false) }
    val cellW = iconDp + 40; val cellH = iconDp + 50
    // the Desktop satellite's ripple: the icons hop one after another
    val hop = remember { androidx.compose.animation.core.Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(SkyFleet.ripple) { if (SkyFleet.ripple > 0) { hop.snapTo(0f); hop.animateTo(1f, androidx.compose.animation.core.tween(1600, easing = androidx.compose.animation.core.LinearEasing)) } }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val perCol = ((maxHeight.value - 16) / cellH).toInt().coerceAtLeast(1)
        items.forEachIndexed { i, a ->
            val key = "icon.pos." + look.id + "." + a.pkg
            val saved = LauncherPrefs.lxStr(key, "").split(',').mapNotNull { it.toFloatOrNull() }.takeIf { it.size == 2 }
            var x by remember(a.pkg, saved) { mutableStateOf(saved?.get(0) ?: (4f + (i / perCol) * (cellW + 4))) }
            var y by remember(a.pkg, saved) { mutableStateOf(saved?.get(1) ?: (8f + (i % perCol) * cellH)) }
            var menu by remember { mutableStateOf(false) }
            var origin by remember { mutableStateOf(Offset.Zero) }
            val dens = androidx.compose.ui.platform.LocalDensity.current.density
            Box(Modifier.offset(x.dp, y.dp).width(cellW.dp).birdPlace("icon:" + a.pkg)
                .graphicsLayer { val k = (hop.value * 2.4f - i.toFloat() / items.size.coerceAtLeast(1) * 1.4f).coerceIn(0f, 1f); val e = kotlin.math.sin(k * Math.PI).toFloat(); translationY = -e * 18.dp.toPx(); scaleX = 1 + e * .14f; scaleY = 1 + e * .14f; rotationZ = kotlin.math.sin(k * 2 * Math.PI).toFloat() * 9f }.onGloballyPositioned { origin = it.positionInRoot() }
                .pointerInput(a.pkg) {
                    detectDragGestures(onDragEnd = {
                        // the icon stays where it was let go, inside the desktop
                        x = x.coerceIn(0f, maxWidth.value - cellW); y = y.coerceIn(0f, maxHeight.value - cellH)
                        LauncherPrefs.setLx(ctx, key, "${x.toInt()},${y.toInt()}")
                    }) { c, d -> c.consume(); x += d.x / dens; y += d.y / dens }
                }) {
                // a press and hold gives the icon's right-click menu (as a right click would), a tap opens it
                val cell = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                    .combinedClickable(onLongClick = { LauncherSession.pressAt = origin + Offset(cellW * dens / 2f, iconDp * dens / 2f); menu = true }) { DeskShape.from = origin + Offset(cellW * dens / 2f, (iconDp + 14) * dens / 2f); run(a) }
                if (a.pkg.startsWith("mint:")) MintDeskCell(a, iconDp, cell) else look.IconCell(a, iconDp, cell)
                if (menu) LinuxMenu({ menu = false }, 230.dp) {
                    LxItem("run", tr("Open", "Aç")) { menu = false; run(a) }
                    if (a.pkg.startsWith("pulse:x:")) LxItem("apps", tr("Open in a new window", "Yeni pencerede aç")) { menu = false; DesktopWindows.open(a.pkg.removePrefix("pulse:x:"), a.label) }
                    val phoneApp = links.any { it.pkg == a.pkg } && ':' !in a.pkg
                    if (phoneApp) {
                        LxItem("info", tr("App info", "Uygulama bilgisi")) { menu = false; openAppPage(ctx, a.pkg) }
                        if (!a.system) LxItem("delete", tr("Uninstall", "Kaldır")) { menu = false; com.umutk.pulse.features.AppUninstall.run(ctx, a.pkg) { ok -> if (ok) DeskPins.forget(ctx, a.pkg) } }
                    }
                    LxSep()
                    LxItem("rename", tr("Rename…", "Yeniden adlandır…")) { menu = false; renaming = a }
                    LxItem("plus", tr("Add a shortcut…", "Kısayol ekle…")) { menu = false; adding = true }
                    LxItem("refresh", tr("Arrange icons", "Simgeleri düzenle")) {
                        menu = false
                        LauncherPrefs.lx = LauncherPrefs.lx.filterKeys { !it.startsWith("icon.pos." + look.id + ".") }; LauncherPrefs.save(ctx)
                    }
                    if (a.pkg != "pulse:recycle" && a.pkg != "mint:trash") LxItem("eyeOff", tr("Remove from desktop", "Masaüstünden kaldır")) { menu = false; DeskPins.put(ctx, a.pkg, false, look.id) }
                }
            }
        }
    }
    renaming?.let { a ->
        var name by remember(a.pkg) { mutableStateOf(a.label) }
        LinuxDialogLook {
            com.umutk.pulse.WinAlert(onDismissRequest = { renaming = null },
                title = { Text(tr("Rename", "Yeniden adlandır")) },
                text = { com.umutk.pulse.PField(name, { name = it }, a.label, icon = "rename") },
                confirmButton = { com.umutk.pulse.PButton(tr("Rename", "Yeniden adlandır")) { LauncherPrefs.setLx(ctx, "icon.name." + a.pkg, name.trim()); renaming = null } },
                dismissButton = { com.umutk.pulse.PButton(tr("Cancel", "Vazgeç")) { renaming = null } })
        }
    }
    if (adding) LinuxDialogLook {
        com.umutk.pulse.WinAlert(onDismissRequest = { adding = false },
            title = { Text(tr("Add a shortcut", "Kısayol ekle")) },
            text = {
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    // an app of the phone: the launcher's own picker
                    com.umutk.pulse.PButton(tr("Apps", "Uygulamalar"), Modifier.fillMaxWidth().padding(bottom = 6.dp)) { adding = false; HomeSheetState.pickApp = true }
                    // every program of this desktop (and one that was taken off the desktop) can come back as an icon
                    all.filter { e -> items.none { it.pkg == e.pkg } }.forEach { e ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable {
                            DeskPins.put(ctx, e.pkg, true, look.id)
                            adding = false
                        }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(e.label, fontSize = 14.sp, maxLines = 1)
                        }
                    }
                    if (hidden.isNotEmpty()) com.umutk.pulse.PButton(tr("Bring back Home and the removed icons", "Ev ve kaldırılan simgeleri geri getir"), Modifier.padding(top = 8.dp)) {
                        LauncherPrefs.setLx(ctx, "icon.hide." + look.id, ""); adding = false
                    }
                }
            },
            confirmButton = { com.umutk.pulse.PButton(tr("Close", "Kapat")) { adding = false } })
    }
}
