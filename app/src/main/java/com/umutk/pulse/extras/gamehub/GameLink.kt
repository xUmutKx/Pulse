package com.umutk.pulse.extras.gamehub

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicReference

/**
 * Two people at one table. The phone that has the game opens a small web page on its own Wi-Fi or hotspot address: the other one scans the code and plays in a
 * browser with nothing installed, or, with Pulse there too, picks the table from the list, over Wi-Fi or Bluetooth. Only this one game's own page is served, only
 * while its "Two phones" page or a game with someone is open, and only one other person can sit down. Nothing leaves the local network.
 */
@SuppressLint("MissingPermission")
internal class GameLink(private val act: Activity, private val web: WebView, private val game: String, private val base: File) {
    /** The other side, however it is reached. */
    private class Peer(val name: String, val host: Boolean, val from: InputStream, val to: OutputStream, val line: Closeable, val ws: Boolean) {
        val out = LinkedBlockingQueue<String>(600)
    }
    private val peer = AtomicReference<Peer?>(null)
    @Volatile private var open = false
    private var server: ServerSocket? = null
    private var udp: DatagramSocket? = null
    private var bt: BluetoothServerSocket? = null
    private var lock: WifiManager.MulticastLock? = null
    /** Tables seen on the network: address -> name, port, when. */
    private class Near(val name: String, val port: Int, val at: Long)
    private val near = java.util.concurrent.ConcurrentHashMap<String, Near>()
    private val me = (Build.MODEL ?: "Pulse").filter { it.isLetterOrDigit() || it in " -_." }.take(24).ifBlank { "Pulse" }
    private fun clean(s: String) = s.filter { it.isLetterOrDigit() || it in " -_." }.take(24).ifBlank { tr("Friend", "Arkadaş") }

    private fun tell(o: JSONObject) { val s = o.toString(); act.runOnUiThread { runCatching { web.evaluateJavascript("window.Link&&Link.event($s)", null) } } }
    private fun go(name: String, f: () -> Unit) = Thread({ runCatching { f() } }, "gamelink-$name").apply { isDaemon = true; start() }

    // ------------------------------------------------------------------ what the page may ask for
    /** Opens the table and looks for others. */
    @JavascriptInterface fun start() {
        if (open) return
        open = true
        val s = runCatching { ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress(8765)) } }.getOrNull() ?: runCatching { ServerSocket(0) }.getOrNull()
        server = s
        if (s != null) go("web") { while (open) { val c = s.accept(); go("guest") { greet(c) } } }
        val ip = address()
        if (s != null) announce(s.localPort)
        val o = JSONObject().put("e", "me").put("name", me)
        if (ip != null && s != null) { val url = "http://$ip:${s.localPort}/"; o.put("url", url).put("qr", qr(url)) }
        tell(o)
        blue(false)
    }
    /** Paired phones, after asking for the permission when it is missing. */
    @JavascriptInterface fun bluetooth() = blue(true)
    @JavascriptInterface fun join(id: String) {
        go("join") {
            val ok = runCatching {
                if (id.startsWith("bt:")) {
                    val d = adapter()!!.getRemoteDevice(id.substring(3))
                    val c = d.createInsecureRfcommSocketToServiceRecord(uuid)
                    try { c.connect() } catch (e: Exception) { runCatching { c.close() }; throw e }
                    c.outputStream.write("PULSE $game $me\n".toByteArray()); c.outputStream.flush()
                    seat(Peer(clean(d.name ?: ""), false, BufferedInputStream(c.inputStream), c.outputStream, c, false))
                } else {
                    val n = near[id] ?: error("gone")
                    val c = Socket(); c.connect(InetSocketAddress(id, n.port), 4000); c.tcpNoDelay = true
                    c.getOutputStream().write("PULSE $game $me\n".toByteArray()); c.getOutputStream().flush()
                    seat(Peer(n.name, false, BufferedInputStream(c.getInputStream()), c.getOutputStream(), c, false))
                }
            }.getOrDefault(false)
            if (!ok) tell(JSONObject().put("e", "no"))
        }
    }
    @JavascriptInterface fun send(text: String) { val p = peer.get() ?: return; if (!p.out.offer(text)) drop(p) }
    @JavascriptInterface fun stop() { shut(); peer.get()?.let { drop(it, false) } }
    @JavascriptInterface fun settings() { act.runOnUiThread { runCatching { act.startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) } } }

    /** The way to an online table, to be sent to someone: only an address of our own games' site. */
    @JavascriptInterface fun share(say: String, url: String) {
        if (!url.startsWith("https://xumutkx.github.io/Pulse/") || url.length > 200) return
        act.runOnUiThread { runCatching { act.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, say.take(80) + "\n" + url), null)) } }
    }

    // ------------------------------------------------------------------ the one other person
    private fun seat(p: Peer): Boolean {
        if (!peer.compareAndSet(null, p)) { runCatching { p.line.close() }; return false }
        shut()
        go("send") { while (peer.get() === p) { val t = p.out.poll(1, java.util.concurrent.TimeUnit.SECONDS) ?: continue; try { if (p.ws) frame(p.to, 1, t.toByteArray()) else p.to.write((t + "\n").toByteArray()); p.to.flush() } catch (e: Exception) { drop(p); break } } }
        go("read") { try { while (peer.get() === p) { val t = (if (p.ws) unframe(p) else line(p.from, 1 shl 20)) ?: break; if (t.isNotEmpty()) tell(JSONObject().put("e", "msg").put("t", t)) } } catch (_: Exception) { } finally { drop(p) } }
        tell(JSONObject().put("e", "up").put("host", p.host).put("name", p.name))
        return true
    }
    private fun drop(p: Peer, say: Boolean = true) { if (!peer.compareAndSet(p, null)) return; runCatching { p.line.close() }; if (say) tell(JSONObject().put("e", "down")) }
    /** No more guests: the page is not served and not announced any longer. */
    private fun shut() {
        open = false
        runCatching { server?.close() }; server = null
        runCatching { udp?.close() }; udp = null
        runCatching { bt?.close() }; bt = null
        runCatching { lock?.takeIf { it.isHeld }?.release() }; lock = null
        near.clear()
    }
    fun close() = stop()

    // ------------------------------------------------------------------ the page for a browser
    private fun line(i: InputStream, max: Int): String? { val b = java.io.ByteArrayOutputStream(); while (true) { val c = i.read(); if (c < 0) return null; if (c == 10) break; if (c != 13) b.write(c); if (b.size() > max) return null }; return b.toString("UTF-8") }
    private fun greet(c: Socket) {
        c.soTimeout = 8000; c.tcpNoDelay = true
        val i = BufferedInputStream(c.getInputStream()); val o = c.getOutputStream(); val first = line(i, 2000)
        if (first == null) { c.close(); return }
        if (first.startsWith("PULSE ")) {
            val q = first.split(' ', limit = 3)
            if (q.getOrNull(1) != game) { c.close(); return }
            c.soTimeout = 0; seat(Peer(clean(q.getOrElse(2) { "" }), true, i, o, c, false)); return
        }
        val head = HashMap<String, String>()
        while (head.size < 80) { val l = line(i, 8000) ?: break; if (l.isEmpty()) break; head[l.substringBefore(':').trim().lowercase()] = l.substringAfter(':').trim() }
        val part = first.split(' '); val path = part.getOrElse(1) { "/" }.substringBefore('?').trimStart('/')
        val key = head["sec-websocket-key"]
        // the page of another web site must not sit down at the table: a browser says where the page came from
        if (path == "ws" && key != null && head["origin"]?.substringAfter("://") == head["host"]) {
            val ac = android.util.Base64.encodeToString(java.security.MessageDigest.getInstance("SHA-1").digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").toByteArray()), android.util.Base64.NO_WRAP)
            o.write("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: $ac\r\n\r\n".toByteArray()); o.flush()
            c.soTimeout = 0; seat(Peer(tr("Friend", "Arkadaş"), true, i, o, c, true)); return
        }
        val name = path.ifEmpty { "index.html" }
        val f = File(base, name)
        val ok = part.firstOrNull() == "GET" && f.isFile && f.canonicalPath.startsWith(base.canonicalPath + File.separator)
        val type = when (f.extension.lowercase()) { "html" -> "text/html; charset=utf-8"; "js" -> "application/javascript"; "jpg" -> "image/jpeg"; "png" -> "image/png"; "webp" -> "image/webp"; else -> "application/octet-stream" }
        o.write((if (ok) "HTTP/1.1 200 OK\r\nContent-Type: $type\r\nContent-Length: ${f.length()}\r\n" else "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\n").plus("X-Content-Type-Options: nosniff\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n").toByteArray())
        if (ok) f.inputStream().use { it.copyTo(o) }
        o.flush(); c.close()
    }
    private fun frame(o: OutputStream, op: Int, b: ByteArray) {
        val h = java.io.ByteArrayOutputStream(b.size + 10); h.write(0x80 or op)
        when { b.size < 126 -> h.write(b.size); b.size < 65536 -> { h.write(126); h.write(b.size shr 8); h.write(b.size and 255) }; else -> { h.write(127); for (k in 7 downTo 0) h.write((b.size.toLong() shr (k * 8)).toInt() and 255) } }
        h.write(b); synchronized(o) { o.write(h.toByteArray()); o.flush() }
    }
    /** One message of the browser; "" for a ping, null when it has gone. */
    private fun unframe(p: Peer): String? {
        val d = java.io.DataInputStream(p.from); val all = java.io.ByteArrayOutputStream()
        while (true) {
            val a = d.readUnsignedByte(); val b = d.readUnsignedByte(); val op = a and 15
            var n = (b and 127).toLong(); if (n == 126L) n = d.readUnsignedShort().toLong() else if (n == 127L) n = d.readLong()
            if (n < 0 || n + all.size() > (1 shl 20) || b and 128 == 0) return null
            val m = ByteArray(4); d.readFully(m); val v = ByteArray(n.toInt()); d.readFully(v); for (k in v.indices) v[k] = (v[k].toInt() xor m[k and 3].toInt()).toByte()
            if (op == 8) return null
            if (op == 9) { frame(p.to, 10, v); return "" }
            if (op == 10) return ""
            all.write(v); if (a and 128 != 0) return all.toString("UTF-8")
        }
    }

    // ------------------------------------------------------------------ finding each other
    private fun nets() = runCatching { NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback && !it.isPointToPoint } }.getOrDefault(emptyList())
    /** This phone's address on the Wi-Fi, or on its own hotspot. */
    private fun address(): String? = nets().sortedByDescending { n -> n.name.let { if (it.startsWith("wlan") || it.startsWith("swlan") || it.startsWith("ap")) 2 else if (it.startsWith("rmnet") || it.startsWith("ccmni")) 0 else 1 } }
        .filterNot { it.name.startsWith("rmnet") || it.name.startsWith("ccmni") }
        .flatMap { it.inetAddresses.toList() }.firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
    private fun announce(port: Int) {
        lock = runCatching { (act.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).createMulticastLock("pulse-table").apply { setReferenceCounted(false); acquire() } }.getOrNull()
        val u = runCatching { DatagramSocket(null).apply { reuseAddress = true; broadcast = true; bind(InetSocketAddress(47811)) } }.getOrNull() ?: return
        udp = u
        val own = nets().flatMap { it.inetAddresses.toList() }.mapNotNull { it.hostAddress }.toSet()
        go("call") {
            val m = "PULSETABLE|$game|$port|$me".toByteArray()
            while (open) {
                (nets().flatMap { it.interfaceAddresses }.mapNotNull { it.broadcast } + InetAddress.getByName("255.255.255.255")).distinct().forEach { a -> runCatching { u.send(DatagramPacket(m, m.size, a, 47811)) } }
                val now = System.currentTimeMillis(); if (near.entries.removeAll { now - it.value.at > 6000 }) show()
                Thread.sleep(1500)
            }
        }
        go("hear") {
            val b = ByteArray(300)
            while (open) {
                val p = DatagramPacket(b, b.size); u.receive(p); val from = p.address.hostAddress ?: continue
                val q = String(p.data, 0, p.length, Charsets.UTF_8).split('|'); if (from in own || q.size < 4 || q[0] != "PULSETABLE" || q[1] != game) continue
                val fresh = near.put(from, Near(clean(q[3]), q[2].toIntOrNull()?.takeIf { it in 1..65535 } ?: continue, System.currentTimeMillis())) == null; if (fresh) show()
            }
        }
    }
    private fun show() { tell(JSONObject().put("e", "near").put("l", JSONArray().also { l -> near.forEach { (k, v) -> l.put(JSONObject().put("id", k).put("name", v.name)) } })) }

    // ------------------------------------------------------------------ Bluetooth: phones that are paired already
    private val uuid = UUID.nameUUIDFromBytes("pulse-table-$game".toByteArray())
    private fun adapter(): BluetoothAdapter? = (act.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    private fun may() = Build.VERSION.SDK_INT < 31 || act.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    fun allowed() = blue(false)
    private fun blue(ask: Boolean) {
        runCatching {
            if (!may()) { if (ask && Build.VERSION.SDK_INT >= 31) act.runOnUiThread { act.requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), ASK) }; return }
            val a = adapter() ?: return
            if (!a.isEnabled) { if (ask) settings(); return }
            tell(JSONObject().put("e", "bt").put("l", JSONArray().also { l -> a.bondedDevices.orEmpty().filter { d -> d.bluetoothClass?.majorDeviceClass.let { it == null || it == android.bluetooth.BluetoothClass.Device.Major.PHONE || it == android.bluetooth.BluetoothClass.Device.Major.COMPUTER || it == android.bluetooth.BluetoothClass.Device.Major.UNCATEGORIZED } }
                .forEach { d -> l.put(JSONObject().put("id", "bt:" + d.address).put("name", clean(d.name ?: ""))) } }))
            if (bt != null || !open) return
            val s = a.listenUsingInsecureRfcommWithServiceRecord("Pulse", uuid); bt = s
            go("bt") { while (open) { val c = s.accept(); go("btguest") { val i = BufferedInputStream(c.inputStream); val q = line(i, 200)?.split(' ', limit = 3)
                if (q == null || q.getOrNull(0) != "PULSE" || q.getOrNull(1) != game) c.close() else seat(Peer(clean(q.getOrElse(2) { "" }), true, i, c.outputStream, c, false)) } } }
        }
    }

    /** The code of the address, as rows of 0 and 1. */
    private fun qr(s: String): String = runCatching {
        val m = com.google.zxing.qrcode.QRCodeWriter().encode(s, com.google.zxing.BarcodeFormat.QR_CODE, 0, 0, mapOf(com.google.zxing.EncodeHintType.MARGIN to 0))
        (0 until m.height).joinToString("/") { y -> (0 until m.width).joinToString("") { x -> if (m.get(x, y)) "1" else "0" } }
    }.getOrDefault("")

    companion object { const val ASK = 4711 }
}
