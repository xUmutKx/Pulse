package com.umutk.pulse.extras.netlab

import android.content.Context
import com.umutk.pulse.tr
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * The devices on this Wi-Fi with what they say about themselves: a name (the router's DNS, NetBIOS, mDNS or UPnP), the maker and model a TV or printer gives,
 * the MAC where the phone lets it be read, the reply time and the open ports, and a guess of the kind of device from them. Only the local network is asked.
 */
object NetDevices {
    data class Dev(
        val ip: String, val name: String?, val kind: String, val model: String?, val mac: String?,
        val ms: Int, val ports: List<Int>, val router: Boolean,
    )

    private val PORTS = intArrayOf(22, 53, 80, 139, 443, 445, 515, 548, 554, 631, 1883, 3389, 5000, 5353, 7000, 8008, 8009, 8080, 8443, 9100, 62078)

    fun scan(c: Context): List<Dev> {
        val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val lp = cm.activeNetwork?.let { cm.getLinkProperties(it) }
        val gw = lp?.routes?.firstOrNull { it.isDefaultRoute && it.gateway is java.net.Inet4Address }?.gateway?.hostAddress
        val ssdp = ConcurrentHashMap<String, String>()
        val ssdpThread = Thread { ssdp(ssdp) }.also { it.start() }
        val ips = com.umutk.pulse.features.NetPolicy.scanList(c).toMutableList()
        if (gw != null && gw !in ips) ips.add(0, gw)
        runCatching { ssdpThread.join(2500) }
        val arp = arpTable()
        val pool = Executors.newFixedThreadPool(24)
        try {
            val jobs = ips.map { ip -> pool.submit(Callable { one(ip, ip == gw, ssdp[ip], arp[ip]) }) }
            return jobs.mapNotNull { runCatching { it.get(15, TimeUnit.SECONDS) }.getOrNull() }
                .sortedWith(compareBy<Dev>({ !it.router }, { it.ip.substringAfterLast('.').toIntOrNull() ?: 0 }))
        } finally { pool.shutdownNow() }
    }

    private fun one(ip: String, router: Boolean, ssdpLoc: String?, mac0: String?): Dev {
        val addr = InetAddress.getByName(ip)
        val t0 = System.nanoTime()
        val up = runCatching { addr.isReachable(600) }.getOrDefault(false)
        var ms = if (up) ((System.nanoTime() - t0) / 1_000_000).toInt() else -1
        val open = PORTS.filter { p ->
            val s = Socket()
            val t = System.nanoTime()
            try { s.connect(InetSocketAddress(addr, p), 250); if (ms < 0) ms = ((System.nanoTime() - t) / 1_000_000).toInt(); true } catch (_: Exception) { false } finally { runCatching { s.close() } }
        }
        val nb = netbios(ip)
        val upnp = ssdpLoc?.let { upnp(it) }
        val name = upnp?.first ?: nb?.first ?: mdnsName(ip) ?: reverseDns(ip)
        val mac = mac0 ?: nb?.second
        val model = upnp?.second
        val low = listOfNotNull(name, model).joinToString(" ").lowercase()
        val kind = when {
            router -> tr("Router", "Modem / yönlendirici")
            62078 in open || "iphone" in low || "ipad" in low -> if ("ipad" in low) "iPad" else "iPhone"
            "macbook" in low || "imac" in low || (548 in open && 7000 in open) -> "Mac"
            8008 in open || 8009 in open || "chromecast" in low || "tv" in low || "bravia" in low || "tizen" in low -> tr("TV / media", "TV / medya")
            9100 in open || 631 in open || 515 in open || "printer" in low || "laserjet" in low || "epson" in low -> tr("Printer", "Yazıcı")
            554 in open || "camera" in low || "ipcam" in low -> tr("Camera", "Kamera")
            3389 in open || nb != null || 445 in open -> tr("Computer", "Bilgisayar")
            1883 in open -> tr("Smart home", "Akıllı ev")
            "android" in low || "galaxy" in low || "xiaomi" in low || "redmi" in low -> tr("Phone", "Telefon")
            else -> tr("Device", "Cihaz")
        }
        return Dev(ip, name, kind, model, mac, ms, open, router)
    }

    /** /proc/net/arp: readable on older Android only; empty elsewhere. */
    private fun arpTable(): Map<String, String> = runCatching {
        java.io.File("/proc/net/arp").readLines().drop(1).mapNotNull { l ->
            val p = l.trim().split(Regex("\\s+"))
            if (p.size >= 4 && p[3] != "00:00:00:00:00:00") p[0] to p[3].uppercase() else null
        }.toMap()
    }.getOrDefault(emptyMap())

    private fun reverseDns(ip: String): String? {
        val ex = Executors.newSingleThreadExecutor()
        return try {
            ex.submit(Callable { InetAddress.getByName(ip).canonicalHostName }).get(1500, TimeUnit.MILLISECONDS)?.takeIf { it != ip }?.removeSuffix(".")
        } catch (_: Exception) { null } finally { ex.shutdownNow() }
    }

    /** NetBIOS node status (Windows, Samba, many NAS): the computer name and the MAC it reports. */
    private fun netbios(ip: String): Pair<String?, String?>? = runCatching {
        val q = ByteArray(50)
        q[0] = 0x12; q[1] = 0x34; q[5] = 1
        q[12] = 0x20; q[13] = 'C'.code.toByte(); q[14] = 'K'.code.toByte()
        for (i in 15 until 45) q[i] = 'A'.code.toByte()
        q[45] = 0; q[47] = 0x21; q[49] = 1
        DatagramSocket().use { s ->
            s.soTimeout = 700
            s.send(DatagramPacket(q, q.size, InetAddress.getByName(ip), 137))
            val buf = ByteArray(1024); val p = DatagramPacket(buf, buf.size); s.receive(p)
            val n = buf[56].toInt() and 0xFF
            var name: String? = null
            for (i in 0 until n) {
                val o = 57 + i * 18
                val nm = String(buf, o, 15, Charsets.US_ASCII).trim()
                val suffix = buf[o + 15].toInt() and 0xFF
                val group = (buf[o + 16].toInt() and 0x80) != 0
                if (suffix == 0 && !group && name == null) name = nm
            }
            val mo = 57 + n * 18
            val mac = if (mo + 6 <= p.length) (0 until 6).joinToString(":") { "%02X".format(buf[mo + it]) }.takeIf { it != "00:00:00:00:00:00" } else null
            name to mac
        }
    }.getOrNull()

    /** mDNS reverse lookup sent straight to the device (iPhone, Mac, many Linux / Android boxes answer with their ".local" name). */
    private fun mdnsName(ip: String): String? = runCatching {
        val labels = ip.split('.').reversed() + listOf("in-addr", "arpa")
        val out = java.io.ByteArrayOutputStream()
        out.write(byteArrayOf(0, 1, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0))
        labels.forEach { l -> out.write(l.length); out.write(l.toByteArray()) }
        out.write(byteArrayOf(0, 0, 12, 0x80.toByte(), 1))
        val q = out.toByteArray()
        DatagramSocket().use { s ->
            s.soTimeout = 800
            s.send(DatagramPacket(q, q.size, InetAddress.getByName(ip), 5353))
            val buf = ByteArray(1500); val p = DatagramPacket(buf, buf.size); s.receive(p)
            // skip the question, read the first answer's PTR name
            var o = 12
            val qd = ((buf[4].toInt() and 0xFF) shl 8) or (buf[5].toInt() and 0xFF)
            repeat(qd) { o = skipName(buf, o) + 4 }
            o = skipName(buf, o)
            val rdl = ((buf[o + 8].toInt() and 0xFF) shl 8) or (buf[o + 9].toInt() and 0xFF)
            if (rdl <= 0) null else readName(buf, o + 10).removeSuffix(".local").removeSuffix(".").ifBlank { null }
        }
    }.getOrNull()

    private fun skipName(b: ByteArray, start: Int): Int {
        var o = start
        while (true) {
            val l = b[o].toInt() and 0xFF
            if (l == 0) return o + 1
            if (l and 0xC0 == 0xC0) return o + 2
            o += l + 1
        }
    }

    private fun readName(b: ByteArray, start: Int): String {
        val sb = StringBuilder(); var o = start; var jumps = 0
        while (jumps < 10) {
            val l = b[o].toInt() and 0xFF
            if (l == 0) break
            if (l and 0xC0 == 0xC0) { o = ((l and 0x3F) shl 8) or (b[o + 1].toInt() and 0xFF); jumps++; continue }
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(String(b, o + 1, l, Charsets.UTF_8)); o += l + 1
        }
        return sb.toString()
    }

    /** One SSDP search: the description address (LOCATION) of every UPnP device that answers. */
    private fun ssdp(into: MutableMap<String, String>) = runCatching {
        val q = "M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 1\r\nST: ssdp:all\r\n\r\n".toByteArray()
        DatagramSocket().use { s ->
            s.soTimeout = 300
            s.send(DatagramPacket(q, q.size, InetAddress.getByName("239.255.255.250"), 1900))
            val end = System.currentTimeMillis() + 2000
            val buf = ByteArray(2048)
            while (System.currentTimeMillis() < end) {
                try {
                    val p = DatagramPacket(buf, buf.size); s.receive(p)
                    val txt = String(buf, 0, p.length)
                    val loc = Regex("(?im)^location:\\s*(\\S+)").find(txt)?.groupValues?.get(1)
                    val ip = p.address.hostAddress
                    if (loc != null && ip != null && !into.containsKey(ip)) into[ip] = loc
                } catch (_: java.net.SocketTimeoutException) { }
            }
        }
    }

    /** The UPnP description: friendly name, and maker + model. */
    private fun upnp(loc: String): Pair<String?, String?>? = runCatching {
        val u = java.net.URL(loc)
        if (u.protocol != "http") return null
        val conn = u.openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = 1200; conn.readTimeout = 1500
        val xml = try { conn.inputStream.use { it.readBytes().take(64_000).toByteArray().toString(Charsets.UTF_8) } } finally { conn.disconnect() }
        fun tag(t: String) = Regex("<$t>([^<]{1,80})</$t>").find(xml)?.groupValues?.get(1)?.trim()
        val model = listOfNotNull(tag("manufacturer"), tag("modelName")).joinToString(" ").ifBlank { null }
        tag("friendlyName") to model
    }.getOrNull()
}
