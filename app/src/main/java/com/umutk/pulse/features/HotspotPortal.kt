package com.umutk.pulse.features

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.umutk.pulse.R
import com.umutk.pulse.Shell
import com.umutk.pulse.tr
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.concurrent.Executors

/**
 * A sign-in page on the phone's own Wi-Fi hotspot (root), for the owner's guests: before they press Connect every web address answers with
 * Pulse's page (DNS on :5300 answers every name with the hotspot's address, port 80 goes to Pulse's page on :8080, everything else is dropped).
 * The page can carry a harmless joke (silly terms, a quiz, a button that runs away, a fake "scan", upside-down text, a waiting line).
 * Pressing Connect lets that guest out (a RETURN rule for their address). Only Pulse's own chains (PLS_*) are touched; Stop removes them all.
 * The idea and the chain layout follow Captivehotspot by Onlineraider (GPL-3.0, like Pulse); this code is Pulse's own.
 *
 * The same object lists who is on the hotspot (with or without the page): address, MAC, the name the device gave in DHCP, the maker from the
 * MAC's first half (IEEE list, fetched once), whether the MAC is a random one, and what the guest's browser told the page (model, system,
 * language, screen, time zone, battery).
 */
object HotspotPortal {
    const val DNS_PORT = 5300
    const val HTTP_PORT = 8080

    data class Dev(
        val mac: String, val ip: String, val online: Boolean, val host: String = "", val guest: String = "", val vendor: String = "",
        val random: Boolean = false, val ua: String = "", val model: String = "", val lang: String = "", val screen: String = "",
        val tz: String = "", val battery: String = "", val firstSeen: Long = 0L, val allowed: Boolean = false,
    )

    val devices = MutableStateFlow<List<Dev>>(emptyList())
    val running = MutableStateFlow(false)
    val iface = MutableStateFlow<Pair<String, String>?>(null)   // name, address
    val error = MutableStateFlow("")

    private fun sp(c: Context) = c.getSharedPreferences("hotspot_portal", Context.MODE_PRIVATE)
    fun prank(c: Context) = sp(c).getString("prank", "none") ?: "none"
    fun title(c: Context) = sp(c).getString("title", "") ?: ""
    fun message(c: Context) = sp(c).getString("msg", "") ?: ""
    fun quizQ(c: Context) = sp(c).getString("q", "") ?: ""
    fun quizA(c: Context) = sp(c).getString("a", "") ?: ""
    fun owner(c: Context) = sp(c).getString("owner", "") ?: ""
    fun save(c: Context, prank: String, title: String, msg: String, q: String, a: String, owner: String) =
        sp(c).edit().putString("prank", prank).putString("title", title).putString("msg", msg).putString("q", q).putString("a", a).putString("owner", owner).apply()

    private val allowed = HashMap<String, String>()   // ip -> mac
    private val info = HashMap<String, JSONObject>()  // mac -> what the guest's browser said, the guest's name

    // ------------------------------------------------------------------ the hotspot interface

    private val okName = Regex("^[A-Za-z0-9_.-]{1,15}$")
    private val ignored = Regex("^(lo|dummy.*|tun.*|ppp.*|rmnet.*|ccmni.*|v4-.*|clat.*|ifb.*|ip6.*|sit.*|p2p-.*|tap.*|wg.*)$")
    private val preferred = listOf("ap0", "swlan0", "softap0", "wlan1", "wlan2", "wlan0", "ncm0", "rndis0", "bt-pan")

    /** The hotspot's interface: a private IPv4 interface that carries no default route (the upstream has one). */
    fun detect(): Pair<String, String>? {
        val upstream = Shell.runRoot("ip -4 route show table all 2>/dev/null | grep '^default'").lineSequence()
            .mapNotNull { Regex("""\bdev\s+(\S+)""").find(it)?.groupValues?.get(1) }.toSet()
        val list = runCatching {
            NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback && okName.matches(it.name) && !ignored.matches(it.name) && it.name !in upstream }
                .flatMap { ni -> ni.interfaceAddresses.filter { it.address is Inet4Address && it.address.isSiteLocalAddress }.map { ni.name to (it.address.hostAddress ?: "") } }
        }.getOrDefault(emptyList())
        return list.sortedBy { preferred.indexOf(it.first).let { i -> if (i < 0) 99 else i } }.firstOrNull()
    }

    // ------------------------------------------------------------------ firewall

    private const val IPT = "iptables -w"
    private const val IP6T = "ip6tables -w"

    private fun cleanup(i: String) = """
        while $IPT -t nat -D PREROUTING -i $i -j PLS_PRE 2>/dev/null; do :; done
        while $IPT -D FORWARD -i $i -j PLS_FWD 2>/dev/null; do :; done
        while $IPT -D INPUT -i $i -j PLS_IN 2>/dev/null; do :; done
        while $IP6T -D FORWARD -i $i -j PLS_FWD6 2>/dev/null; do :; done
        $IPT -t nat -F PLS_PRE 2>/dev/null; $IPT -t nat -X PLS_PRE 2>/dev/null
        $IPT -F PLS_FWD 2>/dev/null; $IPT -X PLS_FWD 2>/dev/null
        $IPT -F PLS_IN 2>/dev/null; $IPT -X PLS_IN 2>/dev/null
        $IP6T -F PLS_FWD6 2>/dev/null; $IP6T -X PLS_FWD6 2>/dev/null
        true
    """.trimIndent()

    private fun rules(i: String) = """
        $IPT -t nat -N PLS_PRE && $IPT -t nat -A PLS_PRE -p udp --dport 53 -j REDIRECT --to-ports $DNS_PORT &&
        $IPT -t nat -A PLS_PRE -p tcp --dport 80 -j REDIRECT --to-ports $HTTP_PORT && $IPT -t nat -I PREROUTING 1 -i $i -j PLS_PRE &&
        $IPT -N PLS_FWD && $IPT -A PLS_FWD -p tcp -j REJECT --reject-with tcp-reset && $IPT -A PLS_FWD -j DROP && $IPT -I FORWARD 1 -i $i -j PLS_FWD &&
        $IPT -N PLS_IN && $IPT -A PLS_IN -p tcp --dport $HTTP_PORT -j ACCEPT && $IPT -A PLS_IN -p udp --dport $DNS_PORT -j ACCEPT && $IPT -I INPUT 1 -i $i -j PLS_IN &&
        echo __OK
        $IP6T -N PLS_FWD6 2>/dev/null && $IP6T -A PLS_FWD6 -j DROP && $IP6T -I FORWARD 1 -i $i -j PLS_FWD6 2>/dev/null; true
    """.trimIndent()

    private val ipRe = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    private val macRe = Regex("^[0-9a-f]{2}(:[0-9a-f]{2}){5}$")

    private fun allowCmd(ip: String, mac: String) = "$IPT -t nat -I PLS_PRE 1 -s $ip -j RETURN; $IPT -I PLS_FWD 1 -s $ip -j RETURN; " +
        (if (macRe.matches(mac)) "$IP6T -I PLS_FWD6 1 -m mac --mac-source $mac -j RETURN 2>/dev/null; " else "") + "true"

    private fun revokeCmd(ip: String, mac: String) = "while $IPT -t nat -D PLS_PRE -s $ip -j RETURN 2>/dev/null; do :; done; while $IPT -D PLS_FWD -s $ip -j RETURN 2>/dev/null; do :; done; " +
        (if (macRe.matches(mac)) "while $IP6T -D PLS_FWD6 -m mac --mac-source $mac -j RETURN 2>/dev/null; do :; done; " else "") + "conntrack -D -s $ip >/dev/null 2>&1; true"

    @Synchronized fun allow(ip: String, mac: String) {
        if (!ipRe.matches(ip) || allowed[ip] == mac) return
        allowed[ip]?.let { Shell.runRoot(revokeCmd(ip, it)) }
        Shell.runRoot(allowCmd(ip, mac)); allowed[ip] = mac
        devices.value = devices.value.map { if (it.ip == ip) it.copy(allowed = true) else it }
    }

    @Synchronized fun revoke(ip: String) {
        val mac = allowed.remove(ip) ?: return
        Shell.runRoot(revokeCmd(ip, mac))
        devices.value = devices.value.map { if (it.ip == ip) it.copy(allowed = false) else it }
    }

    // ------------------------------------------------------------------ start / stop

    private var dns: DatagramSocket? = null
    private var http: ServerSocket? = null
    private val pool = Executors.newFixedThreadPool(4)
    @Volatile private var appCtx: Context? = null

    /** Off the main thread. Sets the rules and opens the two small servers; false with [error] set when something is missing. */
    @Synchronized fun start(ctx: Context): Boolean {
        val c = ctx.applicationContext; appCtx = c
        if (running.value) return true
        if (Shell.root != true && !Shell.detectRoot()) { error.value = tr("Needs root.", "Root gerekir."); return false }
        val hs = detect() ?: run { error.value = tr("Switch the hotspot on first.", "Önce hotspot'u aç."); return false }
        iface.value = hs
        Shell.runRoot(cleanup(hs.first))
        val out = Shell.runRoot(rules(hs.first))
        if (!out.contains("__OK")) { Shell.runRoot(cleanup(hs.first)); error.value = tr("The firewall refused the rules: ", "Güvenlik duvarı kuralları reddetti: ") + out.lines().lastOrNull { it.isNotBlank() }.orEmpty(); return false }
        try {
            dns = DatagramSocket(null).apply { reuseAddress = true; bind(InetSocketAddress(DNS_PORT)) }
            http = ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress(HTTP_PORT)) }
        } catch (e: Exception) {
            stopNow(); error.value = tr("A port is busy: ", "Bir port meşgul: ") + e.message; return false
        }
        error.value = ""; running.value = true
        Thread({ dnsLoop(hs.second) }, "pls-dns").apply { isDaemon = true }.start()
        Thread({ httpLoop(c) }, "pls-http").apply { isDaemon = true }.start()
        return true
    }

    @Synchronized fun stopNow() {
        running.value = false
        runCatching { dns?.close() }; runCatching { http?.close() }; dns = null; http = null
        val i = iface.value?.first ?: detect()?.first
        if (i != null) Shell.runRoot(cleanup(i))
        allowed.clear()
        devices.value = devices.value.map { it.copy(allowed = false) }
    }

    // ------------------------------------------------------------------ DNS: every name is the hotspot (before Connect)

    private fun dnsLoop(own: String) {
        val ip = own.split('.').map { it.toInt().toByte() }.toByteArray()
        val s = dns ?: return
        val buf = ByteArray(512)
        while (running.value && !s.isClosed) {
            try {
                val p = DatagramPacket(buf, buf.size); s.receive(p)
                val q = p.data.copyOf(p.length)
                if (q.size < 12) continue
                var i = 12
                while (i < q.size && q[i].toInt() != 0) i += (q[i].toInt() and 0xFF) + 1
                if (i + 5 > q.size) continue
                val qEnd = i + 5
                val type = ((q[i + 1].toInt() and 0xFF) shl 8) or (q[i + 2].toInt() and 0xFF)
                val a = type == 1
                val r = java.io.ByteArrayOutputStream()
                r.write(q, 0, 2); r.write(0x81); r.write(0x80); r.write(0); r.write(1); r.write(0); r.write(if (a) 1 else 0); r.write(0); r.write(0); r.write(0); r.write(0)
                r.write(q, 12, qEnd - 12)
                if (a) { r.write(byteArrayOf(0xC0.toByte(), 0x0C, 0, 1, 0, 1, 0, 0, 0, 10, 0, 4)); r.write(ip) }
                val b = r.toByteArray()
                s.send(DatagramPacket(b, b.size, p.socketAddress))
            } catch (_: Exception) { if (s.isClosed) break }
        }
    }

    // ------------------------------------------------------------------ the page

    private fun httpLoop(c: Context) {
        val srv = http ?: return
        while (running.value && !srv.isClosed) {
            val sock = try { srv.accept() } catch (_: Exception) { break }
            pool.execute { runCatching { serve(c, sock) }; runCatching { sock.close() } }
        }
    }

    private fun serve(c: Context, sock: Socket) {
        sock.soTimeout = 8000
        val ins = BufferedInputStream(sock.getInputStream())
        fun line(): String { val sb = StringBuilder(); while (true) { val b = ins.read(); if (b < 0 || b == '\n'.code) break; if (b != '\r'.code) sb.append(b.toChar()) }; return sb.toString() }
        val req = line().split(' ')
        if (req.size < 2) return
        val method = req[0]; val path = req[1].substringBefore('?')
        var len = 0
        while (true) { val h = line(); if (h.isEmpty()) break; if (h.startsWith("content-length:", true)) len = h.substringAfter(':').trim().toIntOrNull()?.coerceIn(0, 65536) ?: 0 }
        val body = if (len > 0) { val b = ByteArray(len); var n = 0; while (n < len) { val r = ins.read(b, n, len - n); if (r < 0) break; n += r }; String(b, 0, n) } else ""
        val ip = (sock.inetAddress as? Inet4Address)?.hostAddress.orEmpty()
        val mac = macOf(ip)
        val out = sock.getOutputStream()
        fun send(code: String, type: String, text: String) {
            val b = text.toByteArray()
            out.write("HTTP/1.1 $code\r\nContent-Type: $type; charset=utf-8\r\nContent-Length: ${b.size}\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n".toByteArray())
            if (method != "HEAD") out.write(b); out.flush()
        }
        when {
            method == "POST" && path == "/pls/info" -> {
                runCatching { val j = JSONObject(body); synchronized(info) { info[mac.ifEmpty { ip }] = (info[mac.ifEmpty { ip }] ?: JSONObject()).also { o -> j.keys().forEach { k -> o.put(k, j.optString(k).take(300)) } } } }
                saveInfo(c); refresh(c)
                send("204 No Content", "text/plain", "")
            }
            method == "POST" && path == "/pls/login" -> {
                val f = body.split('&').associate { kv -> URLDecoder.decode(kv.substringBefore('='), "UTF-8") to URLDecoder.decode(kv.substringAfter('=', ""), "UTF-8") }
                val name = f["name"].orEmpty().trim().take(40)
                if (name.isNotEmpty()) synchronized(info) { info[mac.ifEmpty { ip }] = (info[mac.ifEmpty { ip }] ?: JSONObject()).put("guest", name) }
                if (prank(c) == "quiz" && quizA(c).isNotBlank() && !f["answer"].orEmpty().trim().equals(quizA(c).trim(), true)) {
                    send("200 OK", "text/html", PortalPage.html(c, wrong = true)); return
                }
                allow(ip, mac); saveInfo(c); refresh(c)
                send("200 OK", "text/html", PortalPage.done(c))
            }
            else -> send("200 OK", "text/html", PortalPage.html(c, wrong = false))
        }
    }

    // ------------------------------------------------------------------ who is on the hotspot

    private fun macOf(ip: String): String = if (!ipRe.matches(ip)) "" else
        Shell.runRoot("ip -4 neigh show $ip 2>/dev/null").let { Regex("lladdr ([0-9a-fA-F:]{17})").find(it)?.groupValues?.get(1)?.lowercase().orEmpty() }

    private fun saveInfo(c: Context) {
        val o = JSONObject(); synchronized(info) { info.forEach { (k, v) -> o.put(k, v) } }
        sp(c).edit().putString("info", o.toString()).apply()
    }

    private fun loadInfo(c: Context) {
        if (info.isNotEmpty()) return
        runCatching { val o = JSONObject(sp(c).getString("info", "{}") ?: "{}"); synchronized(info) { o.keys().forEach { k -> info[k] = o.getJSONObject(k) } } }
    }

    private val hostRe = Regex("""hostname\W{1,3}([^\s,;}\])"']+)""", RegexOption.IGNORE_CASE)

    /** The names devices gave in DHCP (Android's own hotspot list): read from dumpsys and the old dnsmasq lease file. */
    private fun hostnames(): Map<String, String> {
        val res = HashMap<String, String>()
        Shell.runRoot("dumpsys tethering 2>/dev/null; dumpsys network_stack 2>/dev/null | grep -i hostname; cat /data/misc/dhcp/dnsmasq.leases 2>/dev/null").lineSequence().forEach { raw ->
            val l = raw.trim()
            val mac = Regex("""\b([0-9a-fA-F]{2}(?::[0-9a-fA-F]{2}){5})\b""").find(l)?.groupValues?.get(1)?.lowercase() ?: return@forEach
            val p = l.split(Regex("\\s+"))
            val n = (if (p.size >= 5 && p[1].equals(mac, true) && p[0].all { it.isDigit() }) p[3] else hostRe.find(l)?.groupValues?.get(1))?.trim('"', '\'') ?: return@forEach
            if (n.lowercase() in setOf("null", "none", "unknown", "*", "-", "localhost") || n.length > 63) return@forEach
            res[mac] = n
        }
        return res
    }

    /** Reads the neighbour table of the hotspot and fills [devices]. Off the main thread; root. */
    fun refresh(c: Context) {
        loadInfo(c)
        val hs = iface.value ?: detect()?.also { iface.value = it }
        if (hs == null) { devices.value = emptyList(); return }
        val neigh = Shell.runRoot("ip -4 neigh show dev ${hs.first} 2>/dev/null").lineSequence().mapNotNull { l ->
            val m = Regex("""^(\d+\.\d+\.\d+\.\d+)\s+.*?lladdr\s+([0-9a-fA-F:]{17})\s+.*?([A-Z]+)\s*$""").find(l.trim()) ?: return@mapNotNull null
            Triple(m.groupValues[1], m.groupValues[2].lowercase(), m.groupValues[3])
        }.filter { it.third != "FAILED" && it.third != "INCOMPLETE" }.toList()
        val names = hostnames()
        val seen = sp(c).getString("seen", "") ?: ""
        val first = seen.split(';').mapNotNull { e -> e.split('=').takeIf { it.size == 2 }?.let { it[0] to (it[1].toLongOrNull() ?: 0L) } }.toMap(HashMap())
        val now = System.currentTimeMillis()
        val list = neigh.map { (ip, mac, state) ->
            first.putIfAbsent(mac, now)
            val j = synchronized(info) { info[mac] ?: info[ip] } ?: JSONObject()
            val ua = j.optString("ua")
            val randomMac = (mac.take(2).toInt(16) and 2) != 0
            Dev(mac, ip, state == "REACHABLE" || state == "DELAY" || state == "PROBE", names[mac].orEmpty(), j.optString("guest"),
                if (randomMac) "" else Oui.vendor(c, mac), randomMac, ua, uaModel(ua), j.optString("lang"), j.optString("screen"), j.optString("tz"), j.optString("battery"),
                first[mac] ?: now, allowed[ip] == mac)
        }
        sp(c).edit().putString("seen", first.entries.joinToString(";") { "${it.key}=${it.value}" }).apply()
        devices.value = list.sortedWith(compareByDescending<Dev> { it.online }.thenBy { it.ip })
    }

    /** The device and system from a browser's user agent ("Samsung SM-S911B · Android 14", "iPhone · iOS 17.1"). */
    fun uaModel(ua: String): String {
        if (ua.isEmpty()) return ""
        Regex("""\(iPhone; CPU iPhone OS ([\d_]+)""").find(ua)?.let { return "iPhone · iOS " + it.groupValues[1].replace('_', '.') }
        Regex("""\(iPad; CPU OS ([\d_]+)""").find(ua)?.let { return "iPad · iPadOS " + it.groupValues[1].replace('_', '.') }
        Regex("""Android ([\d.]+); ([^;)]+)""").find(ua)?.let { m ->
            val model = m.groupValues[2].substringBefore(" Build").trim()
            val brand = when {
                model.startsWith("SM-") -> "Samsung "; model.startsWith("Pixel") -> "Google "; model.startsWith("RMX") -> "realme "
                model.startsWith("CPH") -> "OPPO "; model.startsWith("Redmi") || model.startsWith("POCO") || model.startsWith("Mi ") -> "Xiaomi "
                else -> ""
            }
            return if (model == "K") "Android ${m.groupValues[1]}" else "$brand$model · Android ${m.groupValues[1]}"
        }
        Regex("""Android ([\d.]+)""").find(ua)?.let { return "Android " + it.groupValues[1] }
        if (ua.contains("Windows NT")) return "Windows"
        if (ua.contains("Macintosh")) return "Mac"
        if (ua.contains("Linux")) return "Linux"
        return ""
    }
}

/** The makers of network cards, by the first half of the MAC: the IEEE list, fetched once (a few MB) and kept as "AABBCC name" lines. */
object Oui {
    @Volatile private var map: Map<String, String>? = null
    @Volatile private var fetching = false
    private fun file(c: Context) = File(c.filesDir, "oui.txt")

    fun vendor(c: Context, mac: String): String {
        val m = map ?: load(c) ?: run { fetch(c); return "" }
        return m[mac.replace(":", "").take(6).uppercase()].orEmpty()
    }

    private fun load(c: Context): Map<String, String>? {
        val f = file(c); if (!f.exists()) return null
        return runCatching { f.readLines().associate { it.take(6) to it.drop(7) } }.getOrNull()?.also { map = it }
    }

    private fun fetch(c: Context) {
        if (fetching) return; fetching = true
        Thread {
            runCatching {
                val conn = java.net.URL("https://standards-oui.ieee.org/oui/oui.csv").openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 15000; conn.readTimeout = 30000
                val sb = StringBuilder()
                conn.inputStream.bufferedReader().useLines { lines ->
                    lines.drop(1).forEach { l ->
                        // MA-L,AABBCC,"Name, Inc.",address
                        val p = l.split(',', limit = 3); if (p.size < 3 || p[1].length != 6) return@forEach
                        val name = if (p[2].startsWith("\"")) p[2].drop(1).substringBefore('"') else p[2].substringBefore(',')
                        sb.append(p[1].uppercase()).append(' ').append(name.trim()).append('\n')
                    }
                }
                if (sb.length > 10_000) { file(c).writeText(sb.toString()); load(c) }
            }
            fetching = false
        }.start()
    }
}

/** The page the guests see. */
object PortalPage {
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private const val INFO_JS = """
<script>
(function(){
  var d={ua:navigator.userAgent||'',lang:(navigator.languages||[navigator.language]).join(', '),screen:screen.width+'x'+screen.height+' @'+(window.devicePixelRatio||1),
    tz:(Intl.DateTimeFormat().resolvedOptions().timeZone||''),platform:navigator.platform||'',cores:String(navigator.hardwareConcurrency||''),memory:String(navigator.deviceMemory||'')};
  function send(){try{var x=new XMLHttpRequest();x.open('POST','/pls/info');x.setRequestHeader('Content-Type','application/json');x.send(JSON.stringify(d));}catch(e){}}
  if(navigator.getBattery){navigator.getBattery().then(function(b){d.battery=Math.round(b.level*100)+'%'+(b.charging?' +':'');send();},send);}else send();
})();
</script>"""

    private const val STYLE = """<style>
body{margin:0;font-family:system-ui,-apple-system,Roboto,sans-serif;background:#000;color:#fff;display:flex;min-height:100vh;align-items:center;justify-content:center}
.c{max-width:420px;width:88%;padding:24px 0}h1{font-size:26px;margin:0 0 8px}p{color:#bbb;line-height:1.45}
input[type=text]{width:100%;box-sizing:border-box;padding:14px;border-radius:12px;border:1px solid #333;background:#111;color:#fff;font-size:16px;margin:6px 0}
button{width:100%;padding:15px;border:0;border-radius:14px;background:#3d8bff;color:#fff;font-size:17px;font-weight:600;margin-top:10px;transition:transform .25s}
.terms{height:180px;overflow:auto;background:#111;border-radius:12px;padding:12px;font-size:13px;color:#999}.bar{height:10px;background:#222;border-radius:6px;overflow:hidden}
.bar i{display:block;height:100%;width:0;background:#3d8bff;transition:width .3s}.err{color:#ff6b6b}.small{font-size:12px;color:#777}
</style>"""

    fun html(c: Context, wrong: Boolean): String {
        val owner = esc(HotspotPortal.owner(c).ifBlank { tr("the hotspot owner", "hotspot sahibi") })
        val title = esc(HotspotPortal.title(c).ifBlank { tr("Welcome", "Hoş geldin") })
        val msg = esc(HotspotPortal.message(c))
        val prank = HotspotPortal.prank(c)
        val extra = when (prank) {
            "terms" -> """<div class="terms">${tr(
                "1. By connecting you agree that $owner is the coolest person in this room.<br>2. Every meme you open will be judged.<br>3. Buffering is your own fault.<br>4. You owe $owner one (1) snack.<br>5. Clause 5 intentionally left blank.<br>6. Scrolling this far proves you read terms. Nobody reads terms.",
                "1. Bağlanarak $owner'ın bu odadaki en havalı kişi olduğunu kabul edersin.<br>2. Açtığın her meme değerlendirilecek.<br>3. Donma senin suçun.<br>4. $owner'a bir (1) atıştırmalık borçlusun.<br>5. Madde 5 bilerek boş bırakıldı.<br>6. Buraya kadar okuduysan tebrikler, kimse şartları okumaz.")}</div>
                <p><label><input type="checkbox" id="ok"> ${tr("I accept all of this, sadly", "Hepsini kabul ediyorum, maalesef")}</label></p>"""
            "quiz" -> """<p>${esc(HotspotPortal.quizQ(c).ifBlank { tr("What is the owner's favourite colour?", "Sahibinin en sevdiği renk ne?") })}</p>
                <input type="text" name="answer" placeholder="${tr("Answer", "Cevap")}" form="f">${if (wrong) "<p class=err>${tr("Wrong. Try again 😄", "Yanlış. Bir daha dene 😄")}</p>" else ""}"""
            "scan" -> """<p id="s">${tr("Checking your device…", "Cihazın kontrol ediliyor…")}</p><div class="bar"><i id="b"></i></div>"""
            "wait" -> """<p id="w">${tr("You are number 7 in the queue.", "Sırada 7. kişisin.")}</p>"""
            else -> ""
        }
        val js = when (prank) {
            "terms" -> """<script>document.getElementById('f').onsubmit=function(){if(!document.getElementById('ok').checked){alert('${tr("Read the terms first 😄", "Önce şartları oku 😄")}');return false;}};</script>"""
            "runaway" -> """<script>(function(){var n=0,b=document.getElementById('go');b.addEventListener('click',function(e){if(n<5){e.preventDefault();n++;b.style.transform='translate('+(Math.random()*160-80)+'px,'+(Math.random()*160-80)+'px)';b.textContent=['${tr("Nope", "Yok")}','${tr("Too slow", "Çok yavaş")}','${tr("Almost", "Az kaldı")}','${tr("Try again", "Tekrar dene")}','${tr("Okay okay", "Tamam tamam")}'][n-1];}});})();</script>"""
            "scan" -> """<script>(function(){var go=document.getElementById('go');go.disabled=true;go.style.opacity=.4;var t=['${tr("Counting your selfies…", "Selfie'lerin sayılıyor…")}','${tr("Measuring your meme quality…", "Meme kaliten ölçülüyor…")}','${tr("Found 3 cringe photos…", "3 utanç verici fotoğraf bulundu…")}','${tr("Just kidding 😄 nothing was checked.", "Şaka 😄 hiçbir şeye bakılmadı.")}'],i=0,p=0;var h=setInterval(function(){p+=5;document.getElementById('b').style.width=p+'%';if(p%25==0&&i<t.length)document.getElementById('s').textContent=t[i++];if(p>=100){clearInterval(h);go.disabled=false;go.style.opacity=1;}},250);})();</script>"""
            "wait" -> """<script>(function(){var go=document.getElementById('go');go.disabled=true;go.style.opacity=.4;var n=7;var h=setInterval(function(){n--;document.getElementById('w').textContent=n>0?'${tr("You are number ", "Sırada ")}'+n+'${tr(" in the queue.", ". kişisin.")}':'${tr("Your turn!", "Sıra sende!")}';if(n<=0){clearInterval(h);go.disabled=false;go.style.opacity=1;}},1500);})();</script>"""
            else -> ""
        }
        val flip = if (prank == "upside") "<style>.c{transform:rotate(180deg)}</style>" else ""
        return """<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><title>$title</title>$STYLE$flip</head><body><div class="c">
            <h1>$title</h1>${if (msg.isNotEmpty()) "<p>$msg</p>" else ""}
            $extra
            <form id="f" method="post" action="/pls/login">
            <input type="text" name="name" maxlength="40" placeholder="${tr("Your name (optional)", "Adın (isteğe bağlı)")}">
            <button id="go" type="submit">${tr("Connect", "Bağlan")}</button></form>
            <p class="small">${tr("Wi-Fi of $owner", "$owner'ın Wi-Fi'si")}</p></div>$js$INFO_JS</body></html>"""
    }

    fun done(c: Context): String = """<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">$STYLE</head><body><div class="c">
        <h1>${tr("You're online", "İnternettesin")}</h1><p>${tr("Have fun. Close this page.", "İyi eğlenceler. Bu sayfayı kapatabilirsin.")}</p></div></body></html>"""
}

/** Keeps the page running while the screen is off (a foreground notification, Stop on it). */
class HotspotPortalService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) { Thread { HotspotPortal.stopNow() }.start(); stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(CH, com.umutk.pulse.tr("Hotspot page", "Erişim noktası sayfası"), NotificationManager.IMPORTANCE_MIN))
        val stop = android.app.PendingIntent.getService(this, 1, Intent(this, HotspotPortalService::class.java).setAction(STOP), android.app.PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(this, CH).setSmallIcon(R.drawable.ic_qs_pulse).setContentTitle(tr("Hotspot page is on", "Hotspot sayfası açık"))
            .setOngoing(true).addAction(0, tr("Stop", "Durdur"), stop).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(ID, n)
        Thread {
            if (!HotspotPortal.start(this)) { stopSelf(); return@Thread }
            // the list stays fresh while the page runs; the page stops by itself when the hotspot goes off
            while (HotspotPortal.running.value) {
                runCatching { HotspotPortal.refresh(this) }
                if (HotspotPortal.detect() == null) { HotspotPortal.stopNow(); stopSelf(); break }
                Thread.sleep(5000)
            }
        }.start()
        return START_NOT_STICKY
    }

    override fun onDestroy() { if (HotspotPortal.running.value) Thread { HotspotPortal.stopNow() }.start(); super.onDestroy() }

    companion object {
        private const val CH = "hotspot_portal"
        private const val ID = 7341
        private const val STOP = "com.umutk.pulse.HOTSPOT_PORTAL_STOP"
        fun start(c: Context) = ContextCompat.startForegroundService(c, Intent(c, HotspotPortalService::class.java))
        fun stop(c: Context) = runCatching { c.startService(Intent(c, HotspotPortalService::class.java).setAction(STOP)) }
    }
}
