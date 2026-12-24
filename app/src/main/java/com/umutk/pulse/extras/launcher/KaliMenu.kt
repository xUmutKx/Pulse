package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
import com.umutk.pulse.features.TermMono
import com.umutk.pulse.tr

/**
 * A tool of Kali's menu: what it is called, the program [bin] it runs, how it is put in the Linux environment the first time ([install], a shell line:
 * Termux's packages, pip, go install or a git checkout), what shows when it opens ([run], its help as Kali's menu entries do) and [check], how to
 * tell it is there. [root]: it needs root on Android to do its work.
 */
internal class KaliTool(val name: String, val en: String, val trName: String, val bin: String, val install: String, val run: String = "$bin -h",
                        val check: String = "command -v $bin", val root: Boolean = false)

/** A group of Kali's menu (Kali's menu follows MITRE ATT&CK since 2025.2), with the picture Kali gives it. */
internal class KaliGroup(val num: String, val en: String, val trName: String, val pic: String, val tools: List<KaliTool>)

private fun pkg(name: String, en: String, trName: String, bin: String = name, p: String = name, run: String = "$bin -h") =
    KaliTool(name, en, trName, bin, "yes | pkg install -y $p", run)
private fun rootPkg(name: String, en: String, trName: String, bin: String = name, p: String = name, run: String = "$bin -h") =
    KaliTool(name, en, trName, bin, "yes | pkg install -y root-repo && yes | pkg install -y $p", run, root = true)
private fun pip(name: String, en: String, trName: String, bin: String, p: String, run: String = "$bin -h", extra: String = "") =
    KaliTool(name, en, trName, bin, "yes | pkg install -y python python-pip $extra && pip install $p", run)
private fun go(name: String, en: String, trName: String, bin: String, path: String, run: String = "$bin -h") =
    KaliTool(name, en, trName, bin, "yes | pkg install -y golang && go install -v $path", run)
private fun git(name: String, en: String, trName: String, dir: String, url: String, deps: String, run: String, after: String = "") =
    KaliTool(name, en, trName, dir, "yes | pkg install -y git $deps && rm -rf ~/tools/$dir && git clone --depth 1 $url ~/tools/$dir" + (if (after.isNotEmpty()) " && $after" else ""),
        run, check = "test -e ~/tools/$dir/.git")

// the same tool can stand in more than one group, as on Kali
private val NMAP = pkg("nmap", "Network scanner", "Ağ tarayıcı")
private val DIG = pkg("dig", "DNS lookup", "DNS sorgusu", p = "dnsutils")
private val WHOIS = pkg("whois", "Domain owner lookup", "Alan adı sahibi sorgusu", run = "whois --help")
private val TRACEROUTE = pkg("traceroute", "Route to a host", "Bir sunucuya giden yol", run = "traceroute --help")
private val SSLSCAN = pkg("sslscan", "TLS/SSL scanner", "TLS/SSL tarayıcı", run = "sslscan --help")
private val SUBFINDER = go("subfinder", "Subdomain finder", "Alt alan adı bulucu", "subfinder", "github.com/projectdiscovery/subfinder/v2/cmd/subfinder@latest")
private val HTTPX = go("httpx", "HTTP prober", "HTTP yoklayıcı", "httpx", "github.com/projectdiscovery/httpx/cmd/httpx@latest")
private val NUCLEI = go("nuclei", "Template-based vulnerability scanner", "Şablonlu zafiyet tarayıcı", "nuclei", "github.com/projectdiscovery/nuclei/v3/cmd/nuclei@latest")
private val WHATWEB = git("whatweb", "Web technology fingerprinting", "Web teknolojisi tanıma", "whatweb", "https://github.com/urbanadventurer/WhatWeb", "ruby",
    "ruby ~/tools/whatweb/whatweb -h", "cd ~/tools/whatweb && gem install bundler && bundle install")
private val NIKTO = git("nikto", "Web server scanner", "Web sunucusu tarayıcı", "nikto", "https://github.com/sullo/nikto", "perl", "perl ~/tools/nikto/program/nikto.pl -H")
private val SQLMAP = pip("sqlmap", "SQL injection", "SQL enjeksiyonu", "sqlmap", "sqlmap")
private val COMMIX = git("commix", "Command injection", "Komut enjeksiyonu", "commix", "https://github.com/commixproject/commix", "python", "python3 ~/tools/commix/commix.py -h")
private val HYDRA = KaliTool("hydra", "Online password attacks", "Çevrim içi parola saldırıları", "hydra",
    "yes | pkg install -y git clang make openssl libssh && rm -rf ~/tools/hydra && git clone --depth 1 https://github.com/vanhauser-thc/thc-hydra ~/tools/hydra && cd ~/tools/hydra && ./configure --prefix=\$PREFIX && make -j4 && make install")
private val JOHN = KaliTool("john", "John the Ripper (password cracker)", "John the Ripper (parola kırıcı)", "john",
    "yes | pkg install -y git clang make openssl && rm -rf ~/tools/john && git clone --depth 1 https://github.com/openwall/john ~/tools/john && cd ~/tools/john/src && ./configure && make -s -j4 && ln -sf ~/tools/john/run/john \$PREFIX/bin/john",
    run = "john --list=build-info | head -20")
private val CRUNCH = pkg("crunch", "Wordlist generator", "Kelime listesi üretici", run = "crunch")
private val CEWL = git("cewl", "Wordlist from a website", "Bir siteden kelime listesi", "cewl", "https://github.com/digininja/CeWL", "ruby",
    "ruby ~/tools/cewl/cewl.rb -h", "cd ~/tools/cewl && gem install bundler && bundle install")
private val HASHID = pip("hashid", "Hash type identifier", "Özet türü tanıma", "hashid", "hashid")
private val NTH = pip("name-that-hash", "Hash type identifier (nth)", "Özet türü tanıma (nth)", "nth", "name-that-hash", run = "nth --help")
private val SEARCHSPLOIT = git("searchsploit", "Exploit-DB search (large download)", "Exploit-DB araması (büyük indirme)", "exploitdb",
    "https://gitlab.com/exploit-database/exploitdb", "", "searchsploit -h", "ln -sf ~/tools/exploitdb/searchsploit \$PREFIX/bin/searchsploit")
private val SET = git("setoolkit", "Social-Engineer Toolkit", "Sosyal Mühendislik Araç Seti", "set", "https://github.com/trustedsec/social-engineer-toolkit",
    "python python-pip", "cd ~/tools/set && python3 setoolkit", "pip install -r ~/tools/set/requirements.txt")
private val SOCAT = pkg("socat", "Relay between two connections", "İki bağlantı arasında aktarım")
private val NC = pkg("nc", "Netcat", "Netcat", p = "netcat-openbsd")
private val NCAT = pkg("ncat", "Ncat (from Nmap)", "Ncat (Nmap'ten)", p = "nmap")
private val SSH = pkg("ssh", "OpenSSH client and server", "OpenSSH istemci ve sunucu", p = "openssh", run = "ssh -V; echo; echo 'sshd: start the server, port 8022'")
private val TMUX = pkg("tmux", "Terminal multiplexer", "Uçbirim çoklayıcı", run = "tmux -V")
private val LYNIS = git("lynis", "Security auditing", "Güvenlik denetimi", "lynis", "https://github.com/CISOfy/lynis", "", "cd ~/tools/lynis && ./lynis show commands")
private val LINPEAS = KaliTool("linpeas", "Privilege escalation checks", "Yetki yükseltme denetimleri", "linpeas",
    "mkdir -p ~/tools && curl -fL https://github.com/peass-ng/PEASS-ng/releases/latest/download/linpeas.sh -o ~/tools/linpeas.sh && chmod +x ~/tools/linpeas.sh",
    run = "sh ~/tools/linpeas.sh -h", check = "test -x ~/tools/linpeas.sh")
private val PROXYCHAINS = pkg("proxychains4", "Proxy chains", "Vekil sunucu zinciri", p = "proxychains-ng", run = "proxychains4 --help")
private val TOR = pkg("tor", "Tor", "Tor", run = "tor --version")
private val TORSOCKS = pkg("torsocks", "Run a program over Tor", "Bir programı Tor üzerinden çalıştır", run = "torsocks --help")
private val MACCHANGER = rootPkg("macchanger", "MAC address changer", "MAC adresi değiştirici", run = "macchanger --help")
private val ARPSCAN = rootPkg("arp-scan", "ARP scanner", "ARP tarayıcı", run = "arp-scan --help")
private val FEROX = pkg("feroxbuster", "Content discovery", "İçerik keşfi")
private val GOBUSTER = go("gobuster", "Directory and DNS brute forcing", "Dizin ve DNS kaba kuvvet", "gobuster", "github.com/OJ/gobuster/v3@latest")
private val FFUF = go("ffuf", "Web fuzzer", "Web bulanıklaştırıcı", "ffuf", "github.com/ffuf/ffuf/v2@latest")
private val DIRB = pkg("dirb", "Web content scanner", "Web içerik tarayıcı", run = "dirb")
private val IMPACKET = pip("impacket", "Impacket (network protocols)", "Impacket (ağ protokolleri)", "secretsdump.py", "impacket", run = "secretsdump.py -h", extra = "python-cryptography")
private val TCPDUMP = rootPkg("tcpdump", "Packet capture", "Paket yakalama", run = "tcpdump --help")
private val TSHARK = rootPkg("tshark", "Wireshark (terminal)", "Wireshark (uçbirim)", run = "tshark -h | head -30")
private val TERMSHARK = rootPkg("termshark", "Wireshark-like terminal UI", "Wireshark benzeri uçbirim arayüzü")
private val CURL = KaliTool("curl", "Transfer data with URLs", "Adreslerle veri aktarımı", "curl", "yes | pkg install -y curl", run = "curl --help")
private val WGET = pkg("wget", "Download files", "Dosya indirme", run = "wget --help | head -30")
private val ARIA2 = pkg("aria2c", "Fast downloader", "Hızlı indirici", p = "aria2", run = "aria2c --help")
private val HTTPIE = pkg("http", "HTTPie", "HTTPie", p = "httpie", run = "http --help | head -30")
private val RCLONE = pkg("rclone", "Cloud storage sync", "Bulut depolama eşitleme", run = "rclone --help | head -30")
private val HPING = rootPkg("hping3", "Packet crafting", "Paket hazırlama")
private val IPERF = pkg("iperf3", "Network throughput", "Ağ hızı ölçümü")
private val BINWALK = pkg("binwalk", "Firmware analysis", "Aygıt yazılımı çözümleme")
private val EXIFTOOL = pkg("exiftool", "File metadata", "Dosya üst verisi", run = "exiftool -ver")
private val SLEUTH = pkg("fls", "The Sleuth Kit", "The Sleuth Kit", p = "sleuthkit", run = "fls -V")
private val STEGHIDE = pkg("steghide", "Hidden data in pictures", "Resimlerde gizli veri", run = "steghide --help")
private val YARA = pkg("yara", "Malware pattern matching", "Kötü amaçlı yazılım desen eşleme")
private val DDRESCUE = pkg("ddrescue", "Data recovery", "Veri kurtarma")
private val TESTDISK = rootPkg("testdisk", "Partition recovery", "Bölüm kurtarma", run = "testdisk /help")
private val HASHDEEP = pkg("hashdeep", "Recursive hashing", "Özyinelemeli özet")
private val R2 = pkg("r2", "radare2", "radare2", p = "radare2")
private val RIZIN = pkg("rizin", "Rizin", "Rizin")
private val GDB = pkg("gdb", "GNU debugger", "GNU hata ayıklayıcı", run = "gdb --version")
private val STRACE = pkg("strace", "System call tracer", "Sistem çağrısı izleyici")
private val LTRACE = pkg("ltrace", "Library call tracer", "Kütüphane çağrısı izleyici")
private val APKTOOL = pkg("apktool", "APK reverse engineering", "APK tersine mühendislik", run = "apktool --version")
private val JADX = pkg("jadx", "Dex to Java decompiler", "Dex'ten Java'ya çözücü")
private val DEX2JAR = pkg("d2j-dex2jar", "dex2jar", "dex2jar", p = "dex2jar")
private val NASM = pkg("nasm", "Assembler", "Birleştirici")
private val HEXEDIT = pkg("hexedit", "Hex editor", "Onaltılık düzenleyici", run = "hexedit --help")
private val VIM = pkg("vim", "Vim", "Vim", run = "vim --version | head -5")
private val PANDOC = pkg("pandoc", "Document converter", "Belge dönüştürücü", run = "pandoc --version | head -3")
private val ASCIINEMA = pkg("asciinema", "Terminal recorder", "Uçbirim kaydedici")
private val SQLITE = pkg("sqlite3", "SQLite shell", "SQLite kabuğu", p = "sqlite", run = "sqlite3 -version")

/** Kali's menu: the MITRE ATT&CK groups of Kali 2025, each with the tools that run in the Linux environment on Android. */
internal val KALI_MENU = listOf(
    KaliGroup("01", "Reconnaissance", "Keşif", "reconnaissance", listOf(NMAP, DIG, WHOIS, TRACEROUTE, SUBFINDER, HTTPX, WHATWEB, SSLSCAN, NIKTO, NUCLEI)),
    KaliGroup("02", "Resource Development", "Kaynak Geliştirme", "resource-development", listOf(SEARCHSPLOIT, CRUNCH, CEWL)),
    KaliGroup("03", "Initial Access", "İlk Erişim", "initial-access", listOf(SQLMAP, COMMIX, HYDRA, SET)),
    KaliGroup("04", "Execution", "Yürütme", "execution", listOf(SOCAT, NC, NCAT)),
    KaliGroup("05", "Persistence", "Kalıcılık", "persistence", listOf(SSH, TMUX)),
    KaliGroup("06", "Privilege Escalation", "Yetki Yükseltme", "privilege-escalation", listOf(LINPEAS, LYNIS)),
    KaliGroup("07", "Defense Evasion", "Savunmadan Kaçınma", "defense-evasion", listOf(PROXYCHAINS, TOR, TORSOCKS, MACCHANGER)),
    KaliGroup("08", "Credential Access", "Kimlik Bilgisi Erişimi", "credential-access", listOf(JOHN, HYDRA, HASHID, NTH, CRUNCH, CEWL)),
    KaliGroup("09", "Discovery", "Keşif (ağ içi)", "discovery", listOf(NMAP, ARPSCAN, FEROX, GOBUSTER, FFUF, DIRB, NUCLEI)),
    KaliGroup("10", "Lateral Movement", "Yanal Hareket", "lateral-movement", listOf(IMPACKET, SSH, PROXYCHAINS)),
    KaliGroup("11", "Collection", "Toplama", "collection", listOf(TCPDUMP, TSHARK, TERMSHARK, SQLITE)),
    KaliGroup("12", "Command and Control", "Komuta ve Kontrol", "command-and-control", listOf(SOCAT, NCAT, NC, TOR)),
    KaliGroup("13", "Exfiltration", "Veri Sızdırma", "exfiltration", listOf(CURL, WGET, ARIA2, HTTPIE, RCLONE)),
    KaliGroup("14", "Impact", "Etki", "impact", listOf(HPING, IPERF)),
    KaliGroup("15", "Forensics", "Adli Bilişim", "forensics", listOf(BINWALK, EXIFTOOL, SLEUTH, STEGHIDE, YARA, DDRESCUE, TESTDISK, HASHDEEP)),
    KaliGroup("16", "Reporting Tools", "Raporlama Araçları", "reporting-tools", listOf(PANDOC, ASCIINEMA)),
    KaliGroup("17", "Services and Other Tools", "Hizmetler ve Diğer Araçlar", "services-and-other-tools", listOf(R2, RIZIN, GDB, STRACE, LTRACE, APKTOOL, JADX, DEX2JAR, NASM, HEXEDIT, VIM, TMUX)),
)

private fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"

/** The shell line that puts [t] in the first time, shows its help, and leaves a Linux shell open, as Kali's menu entries do ("tool -h; exec bash"). */
internal fun kaliToolScript(t: KaliTool): String {
    val b = "printf '\\033[94m[*]\\033[0m %s\\n'"
    return "export PATH=\"\$PATH:\$HOME/go/bin:\$HOME/.local/bin\"; mkdir -p ~/tools; " +
        "if ! (${t.check}) >/dev/null 2>&1; then $b ${q(tr("Installing ${t.name} …", "${t.name} kuruluyor …"))}; " +
        "( ${t.install} ) || printf '\\033[91m[!]\\033[0m %s\\n' ${q(tr("${t.name} could not be installed", "${t.name} kurulamadı"))}; fi; " +
        (if (t.root) "printf '\\033[93m[!]\\033[0m %s\\n' ${q(tr("${t.name} needs root on Android to capture or send raw packets", "${t.name} ham paket yakalamak ya da göndermek için Android'de root ister"))}; " else "") +
        "cd ~/Pulse 2>/dev/null || cd ~; echo; ${t.run}; echo; exec bash -l"
}

/** Opens [t] in a Linux terminal window of the desktop (the environment is set up first when it isn't yet). */
internal fun openKaliTool(ctx: Context, t: KaliTool) {
    com.umutk.pulse.features.PtyTerm.pending = kaliToolScript(t)
    openDesktopItem(ctx, "pulse:x:page:terminal", LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali")
}

/** Kali's menu groups and their tools, as in Kali's Whisker menu: the groups on the left, the tools of the picked one beside them. */
@Composable
internal fun KaliMenuTools(d: Distro) {
    val ctx = LocalContext.current
    var group by remember { mutableIntStateOf(0) }
    val mono = TermMono
    val blue = Color(0xFF5FB3FF)
    val tops = remember { KaliBook.tops(ctx) }
    val g = tops.getOrNull(group) ?: return
    Row(Modifier.fillMaxWidth().fillMaxHeight().background(Color(0xFF0E1117))) {
        LazyColumn(Modifier.width(190.dp).fillMaxHeight().background(Color(0xFF10141B))) {
            items(tops.size) { i ->
                val on = i == group
                Row(Modifier.fillMaxWidth().background(if (on) d.accent.copy(alpha = .35f) else Color.Transparent).clickable { group = i }.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    KaliPicture("menu/${tops[i].id}.png", 20.dp) { FlatRemixIcon("kali", 20.dp) }
                    Spacer(Modifier.width(8.dp))
                    Text(tops[i].label, color = if (on) Color.White else d.sub, fontSize = 12.sp, maxLines = 2)
                }
            }
        }
        // the group's own tools, then those of each menu inside it under its name
        LazyColumn(Modifier.weight(1f).fillMaxHeight().padding(4.dp)) {
            (listOf(g) + KaliBook.inside(ctx, g.id)).forEach { s ->
                if (s !== g) item { Text(s.label, color = d.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp)) }
                items(KaliBook.of(ctx, s.id)) { t ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).clickable { KaliBook.open(ctx, t) }.padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        KaliEntryPicture(t, g.id, 28.dp, d)
                        Column(Modifier.padding(start = 10.dp).weight(1f)) {
                            Text(t.name, color = blue, fontFamily = mono, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            if (t.note.isNotEmpty()) Text(t.note, color = d.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
