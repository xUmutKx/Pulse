package com.umutk.pulse.extras.launcher

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.features.LinuxEnv
import com.umutk.pulse.features.LinuxSetupDialog
import com.umutk.pulse.features.LinuxX
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The software store of the Linux desktops, under each distribution's own name (App Center on Ubuntu, Software Manager on Mint, Software on Debian and Kali):
 * the packages of the Linux environment (apt, from Termux's repositories) to browse by kind, search, put in, take out and bring up to date.
 * Nothing of it is in the APK: every package comes down when it is put in.
 */
internal object LinuxPkgs {
    /** A package offered in the store: [x] a program with windows (from the x11 repository, opened on the Linux screen), else one for the terminal. */
    class Pkg(val name: String, val en: String, val trName: String, val run: String = name, val x: Boolean = false, val repo: String? = null)
    class Cat(val en: String, val trName: String, val icon: String, val pkgs: List<Pkg>)

    val CATS = listOf(
        Cat("Programs with windows", "Pencereli programlar", "apps", LinuxX.APPS.map { Pkg(it.pkg, it.en, it.trName, it.cmd, x = true) }),
        Cat("Development", "Geliştirme", "code", listOf(
            Pkg("git", "Version control", "Sürüm denetimi", "git --version"), Pkg("python", "Python 3", "Python 3", "python3"), Pkg("nodejs", "Node.js", "Node.js", "node"),
            Pkg("golang", "Go", "Go", "go version"), Pkg("rust", "Rust (cargo)", "Rust (cargo)", "cargo --version"), Pkg("clang", "C and C++ compiler", "C ve C++ derleyicisi", "clang --version"),
            Pkg("make", "Make", "Make", "make --version"), Pkg("cmake", "CMake", "CMake", "cmake --version"), Pkg("openjdk-17", "Java 17", "Java 17", "java -version"),
            Pkg("php", "PHP", "PHP", "php -a"), Pkg("ruby", "Ruby", "Ruby", "irb"), Pkg("lua54", "Lua", "Lua", "lua5.4"), Pkg("sqlite", "SQLite", "SQLite", "sqlite3"))),
        Cat("Editors", "Düzenleyiciler", "edit", listOf(
            Pkg("nano", "nano", "nano"), Pkg("vim", "Vim", "Vim"), Pkg("neovim", "Neovim", "Neovim", "nvim"), Pkg("micro", "micro", "micro"), Pkg("emacs", "Emacs", "Emacs"))),
        Cat("Internet", "İnternet", "browser", listOf(
            Pkg("curl", "curl", "curl", "curl --help"), Pkg("wget", "Wget", "Wget", "wget --help"), Pkg("aria2", "aria2 downloader", "aria2 indirici", "aria2c --help"),
            Pkg("w3m", "w3m text browser", "w3m metin tarayıcı", "w3m https://duckduckgo.com/lite"), Pkg("lynx", "Lynx text browser", "Lynx metin tarayıcı", "lynx https://duckduckgo.com/lite"),
            Pkg("weechat", "WeeChat (IRC)", "WeeChat (IRC)", "weechat"), Pkg("irssi", "Irssi (IRC)", "Irssi (IRC)", "irssi"), Pkg("rclone", "Cloud storage sync", "Bulut depolama eşitleme", "rclone config"),
            Pkg("openssh", "SSH client and server", "SSH istemci ve sunucu", "ssh -V"), Pkg("nmap", "Network scanner", "Ağ tarayıcı", "nmap"))),
        Cat("Sound and video", "Ses ve video", "music", listOf(
            Pkg("ffmpeg", "FFmpeg", "FFmpeg", "ffmpeg -hide_banner"), Pkg("imagemagick", "ImageMagick", "ImageMagick", "magick -version"), Pkg("mpv", "mpv player", "mpv oynatıcı", "mpv"),
            Pkg("sox", "SoX", "SoX", "sox --version"), Pkg("cmus", "cmus music player", "cmus müzik çalar", "cmus"))),
        Cat("Utilities", "Araçlar", "settings", listOf(
            Pkg("htop", "htop", "htop"), Pkg("fastfetch", "fastfetch", "fastfetch"), Pkg("neofetch", "neofetch", "neofetch"), Pkg("tmux", "tmux", "tmux"),
            Pkg("ranger", "ranger file manager", "ranger dosya yöneticisi", "ranger"), Pkg("mc", "Midnight Commander", "Midnight Commander", "mc"), Pkg("tree", "tree", "tree"),
            Pkg("zip", "zip", "zip", "zip -h"), Pkg("unzip", "unzip", "unzip", "unzip -h"), Pkg("7zip", "7-Zip", "7-Zip", "7z"), Pkg("jq", "jq (JSON)", "jq (JSON)", "jq --help"),
            Pkg("fzf", "fzf", "fzf"), Pkg("ripgrep", "ripgrep", "ripgrep", "rg --help"), Pkg("fd", "fd", "fd", "fd --help"), Pkg("bat", "bat", "bat", "bat --help"), Pkg("eza", "eza", "eza", "eza -l"))),
        // the Kali tools that Termux's repositories carry (root-repo ones need root to capture or send raw packets)
        Cat("Kali tools", "Kali araçları", "lock", listOf(
            Pkg("nmap", "Nmap network scanner", "Nmap ağ tarayıcı", "nmap"), Pkg("netcat-openbsd", "Netcat", "Netcat", "nc -h"), Pkg("socat", "socat", "socat", "socat -h"),
            Pkg("dnsutils", "dig, nslookup", "dig, nslookup", "dig kali.org"), Pkg("whois", "whois", "whois", "whois kali.org"), Pkg("traceroute", "traceroute", "traceroute", "traceroute kali.org"),
            Pkg("sslscan", "sslscan (TLS)", "sslscan (TLS)", "sslscan kali.org"), Pkg("openssl-tool", "OpenSSL", "OpenSSL", "openssl version"), Pkg("dirb", "DIRB web content scanner", "DIRB web içerik tarayıcı", "dirb"),
            Pkg("httrack", "HTTrack website copier", "HTTrack site kopyalayıcı", "httrack --help"), Pkg("iperf3", "iperf3 network speed", "iperf3 ağ hızı", "iperf3 --help"),
            Pkg("tor", "Tor", "Tor", "tor --version"), Pkg("torsocks", "torsocks", "torsocks", "torsocks --help"), Pkg("proxychains-ng", "ProxyChains-NG", "ProxyChains-NG", "proxychains4"),
            Pkg("crunch", "crunch wordlist generator", "crunch kelime listesi üretici", "crunch"), Pkg("steghide", "steghide (hide data in pictures)", "steghide (resme veri gizleme)", "steghide --help"),
            Pkg("exiftool", "ExifTool (file metadata)", "ExifTool (dosya üst verisi)", "exiftool"), Pkg("binwalk", "binwalk (firmware analysis)", "binwalk (yazılım çözümleme)", "binwalk"),
            Pkg("radare2", "radare2 reverse engineering", "radare2 tersine mühendislik", "r2 -h"), Pkg("rizin", "Rizin reverse engineering", "Rizin tersine mühendislik", "rizin -h"),
            Pkg("gdb", "GDB debugger", "GDB hata ayıklayıcı", "gdb"), Pkg("strace", "strace", "strace", "strace -h"), Pkg("ltrace", "ltrace", "ltrace", "ltrace -h"),
            Pkg("apktool", "Apktool", "Apktool", "apktool"), Pkg("jadx", "JADX (APK to Java)", "JADX (APK'dan Java'ya)", "jadx --help"), Pkg("dex2jar", "dex2jar", "dex2jar", "d2j-dex2jar.sh"),
            Pkg("tcpdump", "tcpdump (root)", "tcpdump (root)", "tcpdump --help", repo = "root-repo"), Pkg("tshark", "TShark / Wireshark CLI (root)", "TShark / Wireshark CLI (root)", "tshark -h", repo = "root-repo"),
            Pkg("mtr", "mtr (root)", "mtr (root)", "mtr --help", repo = "root-repo"), Pkg("hping3", "hping3 (root)", "hping3 (root)", "hping3 -h", repo = "root-repo"),
            Pkg("arp-scan", "arp-scan (root)", "arp-scan (root)", "arp-scan -h", repo = "root-repo"), Pkg("macchanger", "macchanger (root)", "macchanger (root)", "macchanger -h", repo = "root-repo"))),
        Cat("Games", "Oyunlar", "games", listOf(
            Pkg("nethack", "NetHack", "NetHack"), Pkg("moon-buggy", "Moon Buggy", "Moon Buggy"), Pkg("ninvaders", "nInvaders", "nInvaders"), Pkg("nsnake", "nSnake", "nSnake"),
            Pkg("bastet", "Bastet (blocks)", "Bastet (bloklar)"), Pkg("cmatrix", "cmatrix", "cmatrix"), Pkg("sl", "sl", "sl"), Pkg("cowsay", "cowsay", "cowsay", "cowsay Pulse"))),
    )

    fun find(name: String): Pkg? = CATS.firstNotNullOfOrNull { c -> c.pkgs.firstOrNull { it.name == name } }

    /** The packages put in, with their versions. */
    fun installed(c: Context): Map<String, String> {
        val m = LinkedHashMap<String, String>()
        runCatching { LinuxEnv.exec(c, "linux", "dpkg-query -W -f='\${Package}\\t\${Version}\\n' 2>/dev/null") { l -> l.trim().split('\t').takeIf { it.size == 2 }?.let { m[it[0]] = it[1] } } }
        return m
    }

    /** The search of the repositories: name and summary. */
    fun search(c: Context, q: String): List<Pair<String, String>> {
        val r = mutableListOf<Pair<String, String>>()
        val w = q.trim().replace(Regex("[^A-Za-z0-9+._-]"), "")
        if (w.isEmpty()) return r
        runCatching { LinuxEnv.exec(c, "linux", "apt-cache search $w 2>/dev/null | head -150") { l -> l.trim().split(" - ", limit = 2).takeIf { it.size == 2 }?.let { r += it[0] to it[1] } } }
        return r.sortedBy { if (it.first.startsWith(w)) 0 else 1 }
    }

    /** The packages that have a newer version, after reading the repositories again: name, new version. */
    fun upgradable(c: Context, out: (String) -> Unit): List<Pair<String, String>> {
        val r = mutableListOf<Pair<String, String>>()
        runCatching {
            LinuxEnv.exec(c, "linux", "apt update 2>&1 | tail -3", out)
            LinuxEnv.exec(c, "linux", "apt list --upgradable 2>/dev/null") { l ->
                val s = l.trim(); if ('/' in s && "upgradable" in s) r += s.substringBefore('/') to s.split(' ').getOrElse(1) { "" }
            }
        }
        return r
    }

    fun install(c: Context, p: String, out: (String) -> Unit): Int = runCatching {
        val pk = find(p)
        val x = pk?.x == true
        val repo = if (x) "x11-repo" else pk?.repo
        // a program with windows needs the X screen as well, so Open works right after Install
        val more = if (x && !LinuxX.serverInstalled(c)) " tigervnc xfwm4" else ""
        LinuxEnv.exec(c, "linux", (if (repo != null) "yes | pkg install -y $repo >/dev/null 2>&1; " else "") + "yes | pkg install -y $p$more 2>&1", out)
    }.getOrDefault(1)

    fun remove(c: Context, p: String, out: (String) -> Unit): Int = runCatching { LinuxEnv.exec(c, "linux", "yes | apt remove -y $p 2>&1", out) }.getOrDefault(1)

    fun upgrade(c: Context, out: (String) -> Unit): Int = runCatching { LinuxEnv.exec(c, "linux", "yes | pkg upgrade -y 2>&1", out) }.getOrDefault(1)

    /** A notification from the update manager (the store's window may be closed by then). */
    fun notify(c: Context, title: String, text: String) = runCatching {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel("linux_updates") == null)
            nm.createNotificationChannel(NotificationChannel("linux_updates", tr("Linux updates", "Linux güncellemeleri"), NotificationManager.IMPORTANCE_DEFAULT))
        nm.notify(7301, androidx.core.app.NotificationCompat.Builder(c, "linux_updates").setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title).setContentText(text).setAutoCancel(true).build())
    }

    /** Opens [p]: a program with windows on the Linux screen, the others in a terminal window. */
    fun open(ctx: Context, p: String) {
        val pk = find(p)
        if (pk?.x == true) { com.umutk.pulse.features.pendingLaunch = pk.run; openDesktopItem(ctx, "pulse:x:linux:x", LauncherPrefs.look); return }
        com.umutk.pulse.features.PtyTerm.pending = "cd ~/Pulse 2>/dev/null || cd ~; ${pk?.run ?: p}; exec bash -l"
        openDesktopItem(ctx, "pulse:x:page:terminal", LauncherPrefs.look)
    }
}

/** The store's name on the distribution in view. */
internal fun linuxStoreName(look: String = LauncherPrefs.look): String = when (look) {
    "ubuntu" -> "App Center"; "linuxmint" -> tr("Software Manager", "Yazılım Yöneticisi"); else -> tr("Software", "Yazılımlar")
}

/** The store's window; [start] 2 opens it on the updates (Update Manager). */
@Composable
fun LinuxStore(start: Int = 0) {
    val k = lxKit()
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    val scope = rememberCoroutineScope()
    var ready by remember { mutableStateOf(LinuxEnv.ready(ctx)) }
    var setup by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(start) }
    var cat by remember { mutableIntStateOf(0) }
    var q by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var have by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var ups by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var log by remember { mutableStateOf("") }
    fun refresh() = scope.launch { have = withContext(Dispatchers.IO) { LinuxPkgs.installed(app) } }
    LaunchedEffect(ready) { if (ready) refresh() }
    fun job(label: String, work: ((String) -> Unit) -> Unit) {
        if (busy != null) return
        busy = label; log = ""
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { work { l -> scope.launch { log = (log + l).takeLast(6000) } } }.onFailure { e -> scope.launch { log += (e.message ?: e.javaClass.simpleName) + "\n" } } }
            have = withContext(Dispatchers.IO) { LinuxPkgs.installed(app) }
            busy = null
        }
    }
    fun checkUpdates(notify: Boolean) = job(tr("Checking for updates", "Güncellemeler denetleniyor")) { out ->
        val l = LinuxPkgs.upgradable(app, out); scope.launch { ups = l }
        if (notify && l.isNotEmpty()) LinuxPkgs.notify(app, tr("Updates are ready", "Güncellemeler hazır"), tr("${l.size} packages can be updated", "${l.size} paket güncellenebilir"))
    }
    LaunchedEffect(tab, ready) { if (ready && tab == 2 && ups == null) checkUpdates(false) }

    if (setup) LinuxSetupDialog { ok -> setup = false; if (ok) ready = true }

    LxBody(k) {
        if (!ready) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                PIcon("download", k.accent, 48.dp)
                Text(linuxStoreName(), color = k.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                Text(tr("Programs come from the Linux environment, which is set up once.", "Programlar bir kez kurulan Linux ortamından gelir."), color = k.sub, fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 10.dp))
                LxButton(k, tr("Set up the Linux environment", "Linux ortamını kur"), primary = true) { setup = true }
            }
            return@LxBody
        }
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            LxField(k, q, tr("Search packages", "Paket ara"), Modifier.weight(1f), onGo = {
                val s = q; if (s.isNotBlank()) scope.launch { found = withContext(Dispatchers.IO) { LinuxPkgs.search(app, s) }; tab = 0 }
            }) { q = it; if (it.isBlank()) found = null }
        }
        LxTabs(k, listOf(tr("Explore", "Keşfet"), tr("Installed", "Yüklü") + " (${have.size})", tr("Updates", "Güncellemeler") + (ups?.let { " (${it.size})" } ?: "")), tab) { tab = it }
        busy?.let { b ->
            Text("$b …", color = k.accent, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp))
            LxLog(k, log, Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            @Composable fun PkgRow(name: String, desc: String, ver: String? = null) {
                val inst = have[name]
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp).clip(k.shape).background(k.panel).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, color = k.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(desc, color = k.sub, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val v = ver ?: inst
                        if (v != null) Text(v, color = k.sub, fontSize = 11.sp, maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                    if (inst == null) LxButton(k, tr("Install", "Yükle"), primary = true, enabled = busy == null) { job(tr("Installing $name", "$name yükleniyor")) { LinuxPkgs.install(app, name, it) } }
                    else Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LxButton(k, tr("Open", "Aç")) { LinuxPkgs.open(ctx, name) }
                        LxButton(k, tr("Remove", "Kaldır"), enabled = busy == null) { job(tr("Removing $name", "$name kaldırılıyor")) { LinuxPkgs.remove(app, name, it) } }
                    }
                }
            }
            when {
                tab == 0 && found != null -> LazyColumn(Modifier.fillMaxSize()) {
                    if (found!!.isEmpty()) item { Text(tr("Nothing found", "Bir şey bulunamadı"), color = k.sub, fontSize = 13.sp, modifier = Modifier.padding(16.dp)) }
                    items(found!!, key = { it.first }) { (n, d) -> PkgRow(n, d) }
                }
                tab == 0 -> Column(Modifier.fillMaxSize()) {
                    LazyRow(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LinuxPkgs.CATS.size) { i ->
                            val on = i == cat
                            Row(Modifier.clip(k.shape).background(if (on) k.accent.copy(alpha = .45f) else k.panel)
                                .clickable { cat = i }.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                PIcon(LinuxPkgs.CATS[i].icon, k.text, 15.dp)
                                Text(tr(LinuxPkgs.CATS[i].en, LinuxPkgs.CATS[i].trName), color = k.text, fontSize = 13.sp,
                                    modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp)) {
                        items(LinuxPkgs.CATS[cat].pkgs, key = { it.name }) { p -> PkgRow(p.name, tr(p.en, p.trName)) }
                    }
                }
                tab == 1 -> LazyColumn(Modifier.fillMaxSize()) {
                    val list = have.keys.sorted()
                    items(list, key = { it }) { n -> PkgRow(n, LinuxPkgs.find(n)?.let { tr(it.en, it.trName) } ?: "") }
                }
                else -> Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val n = ups?.size ?: 0
                        Text(when { ups == null -> tr("Not checked yet", "Henüz denetlenmedi"); n == 0 -> tr("Everything is up to date", "Her şey güncel"); else -> tr("$n updates", "$n güncelleme") },
                            color = k.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        LxButton(k, tr("Check", "Denetle"), enabled = busy == null) { checkUpdates(true) }
                        LxButton(k, tr("Update all", "Tümünü güncelle"), primary = true, enabled = busy == null && n > 0) {
                            job(tr("Updating", "Güncelleniyor")) { out ->
                                val code = LinuxPkgs.upgrade(app, out)
                                scope.launch { ups = if (code == 0) emptyList() else ups }
                                LinuxPkgs.notify(app, if (code == 0) tr("Linux is up to date", "Linux güncel") else tr("Some updates failed", "Bazı güncellemeler yapılamadı"), linuxStoreName())
                            }
                        }
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                        items(ups.orEmpty(), key = { it.first }) { (n, v) -> PkgRow(n, tr("New version", "Yeni sürüm") + " $v", have[n]) }
                    }
                }
            }
        }
    }
}
