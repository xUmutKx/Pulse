package com.umutk.pulse.extras.video

import android.content.Context
import android.net.Uri
import android.net.wifi.WifiManager
import android.util.Xml
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/*
 * "Send to TV" with plain DLNA / UPnP, no Google libraries: TVs and boxes on the same Wi-Fi are found with SSDP, told the video's address
 * with AVTransport, and the phone serves a file of its own (or of a saved server) to them over HTTP. The picture is decoded by the TV.
 */

internal class TvDevice(val name: String, val control: String) {
    val host: String get() = runCatching { URL(control).host }.getOrDefault("")
}

/** Where the TV is in the video, in ms, and whether it plays. */
internal class TvStatus(val pos: Long, val dur: Long, val playing: Boolean)

private class Served(val length: Long, val mime: String, val open: (Long) -> InputStream)

/** A small HTTP server for the TV: GET and HEAD with byte ranges, under a random path so nobody guesses an address. */
private class TvServer {
    private val socket = ServerSocket(0)
    private val token = UUID.randomUUID().toString().replace("-", "").take(16)
    private val files = ConcurrentHashMap<String, Served>()
    /** sent with the video, so a TV that knows it loads the subtitle too */
    @Volatile var captionUrl: String? = null
    val port get() = socket.localPort

    init {
        Thread {
            while (!socket.isClosed) {
                val s = runCatching { socket.accept() }.getOrNull() ?: continue
                Thread { runCatching { serve(s) }; runCatching { s.close() } }.also { it.isDaemon = true }.start()
            }
        }.also { it.isDaemon = true }.start()
    }

    fun add(host: String, name: String, f: Served): String {
        val id = NetVideo.shortId(name)
        files[id] = f
        val ext = name.substringAfterLast('.', "").lowercase().filter { it.isLetterOrDigit() }.take(5)
        return "http://$host:$port/$token/$id" + (if (ext.isEmpty()) "" else ".$ext")
    }

    fun close() { runCatching { socket.close() }; files.clear() }

    private fun serve(s: Socket) {
        s.soTimeout = 30_000
        val input = s.getInputStream().bufferedReader(Charsets.ISO_8859_1)
        val first = input.readLine() ?: return
        var range: String? = null
        while (true) {
            val l = input.readLine() ?: break
            if (l.isEmpty()) break
            if (l.startsWith("Range:", true)) range = l.substringAfter(':').trim()
        }
        val out = s.getOutputStream()
        val parts = first.split(' ')
        val path = parts.getOrNull(1)?.trim('/')?.split('/')
        val f = if (path != null && path.size == 2 && path[0] == token) files[path[1].substringBefore('.')] else null
        if (f == null) { head(out, "404 Not Found", listOf("Content-Length: 0")); return }
        var from = 0L
        var to = f.length - 1
        val m = range?.let { Regex("bytes=(\\d*)-(\\d*)").find(it) }
        if (m != null && f.length > 0) {
            val a = m.groupValues[1].toLongOrNull()
            val b = m.groupValues[2].toLongOrNull()
            if (a != null) { from = a; if (b != null) to = minOf(b, f.length - 1) } else if (b != null) from = (f.length - b).coerceAtLeast(0L)
            if (from > to) { head(out, "416 Range Not Satisfiable", listOf("Content-Range: bytes */${f.length}", "Content-Length: 0")); return }
        }
        val headers = arrayListOf("Content-Type: ${f.mime}", "Accept-Ranges: bytes", "transferMode.dlna.org: Streaming",
            "contentFeatures.dlna.org: DLNA.ORG_OP=01;DLNA.ORG_CI=0;DLNA.ORG_FLAGS=01700000000000000000000000000000")
        if (f.length >= 0) headers.add("Content-Length: ${to - from + 1}")
        if (m != null && f.length > 0) headers.add("Content-Range: bytes $from-$to/${f.length}")
        captionUrl?.takeIf { f.mime.startsWith("video") }?.let { headers.add("CaptionInfo.sec: $it") }
        head(out, if (m != null && f.length > 0) "206 Partial Content" else "200 OK", headers)
        if (parts[0] == "HEAD") return
        f.open(from).use { stream ->
            val buf = ByteArray(1 shl 16)
            var left = if (f.length >= 0) to - from + 1 else Long.MAX_VALUE
            while (left > 0) {
                val n = stream.read(buf, 0, minOf(left, buf.size.toLong()).toInt())
                if (n < 0) break
                out.write(buf, 0, n); left -= n
            }
        }
        out.flush()
    }

    private fun head(out: OutputStream, status: String, headers: List<String>) {
        out.write(("HTTP/1.1 $status\r\n" + headers.joinToString("") { "$it\r\n" } + "Connection: close\r\n\r\n").toByteArray(Charsets.ISO_8859_1))
        out.flush()
    }
}

internal object TvCast {
    /** the TV the video was sent to; null when nothing is being sent */
    var device by mutableStateOf<TvDevice?>(null)
        private set
    private var server: TvServer? = null
    private var wifi: WifiManager.WifiLock? = null

    /** The TVs and boxes that answer on this Wi-Fi within three seconds. Network work. */
    fun search(): List<TvDevice> {
        val found = LinkedHashMap<String, TvDevice>()
        val places = HashSet<String>()
        DatagramSocket().use { s ->
            s.soTimeout = 500
            val group = InetAddress.getByName("239.255.255.250")
            for (target in listOf("urn:schemas-upnp-org:device:MediaRenderer:1", "urn:schemas-upnp-org:service:AVTransport:1")) {
                val q = "M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\nST: $target\r\n\r\n".toByteArray()
                repeat(2) { s.send(DatagramPacket(q, q.size, group, 1900)) }
            }
            val until = System.currentTimeMillis() + 3000
            val buf = ByteArray(2048)
            while (System.currentTimeMillis() < until) {
                val p = DatagramPacket(buf, buf.size)
                try { s.receive(p) } catch (e: SocketTimeoutException) { continue }
                val at = String(buf, 0, p.length).lineSequence().firstOrNull { it.startsWith("LOCATION:", true) }?.substringAfter(':')?.trim() ?: continue
                places.add(at)
            }
        }
        places.take(24).forEach { at -> runCatching { describe(at) }.getOrNull()?.let { found[it.control] = it } }
        return found.values.sortedBy { it.name.lowercase() }
    }

    /** The device's description page: its name and where its AVTransport takes orders. */
    private fun describe(at: String): TvDevice? {
        val c = URL(at).openConnection() as HttpURLConnection
        c.connectTimeout = 2500; c.readTimeout = 2500
        val xml = try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
        val p = Xml.newPullParser()
        p.setInput(xml.reader())
        var tag = ""; var name = ""; var type = ""; var control = ""; var base = ""; var found: String? = null
        while (p.eventType != XmlPullParser.END_DOCUMENT) {
            when (p.eventType) {
                XmlPullParser.START_TAG -> tag = p.name
                XmlPullParser.TEXT -> {
                    val v = p.text.trim()
                    if (v.isNotEmpty()) when (tag) {
                        "friendlyName" -> if (name.isEmpty()) name = v
                        "serviceType" -> type = v
                        "controlURL" -> control = v
                        "URLBase" -> base = v
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (p.name == "service") {
                        if (type.contains(":service:AVTransport:") && control.isNotEmpty()) found = control
                        type = ""; control = ""
                    }
                    tag = ""
                }
            }
            p.next()
        }
        val ctl = found ?: return null
        return TvDevice(name.ifBlank { URL(at).host }, URL(URL(base.ifBlank { at }), ctl).toString())
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun soap(d: TvDevice, action: String, body: String): String {
        val env = "<?xml version=\"1.0\" encoding=\"utf-8\"?><s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
            "<s:Body><u:$action xmlns:u=\"urn:schemas-upnp-org:service:AVTransport:1\"><InstanceID>0</InstanceID>$body</u:$action></s:Body></s:Envelope>"
        val c = URL(d.control).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 4000; c.readTimeout = 8000
            c.setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"")
            c.setRequestProperty("SOAPACTION", "\"urn:schemas-upnp-org:service:AVTransport:1#$action\"")
            c.outputStream.use { it.write(env.toByteArray()) }
            val code = c.responseCode
            if (code != 200) throw IOException("$action: HTTP $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }

    private fun mimeOf(name: String) = when (name.substringAfterLast('.', "").lowercase()) {
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "avi" -> "video/x-msvideo"
        "mov" -> "video/quicktime"
        "ts", "m2ts" -> "video/mp2t"
        "3gp" -> "video/3gpp"
        "wmv" -> "video/x-ms-wmv"
        "srt" -> "text/srt"
        "m3u8" -> "application/vnd.apple.mpegurl"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        else -> "video/mp4"
    }

    /** The phone's address on the network the TV is on. */
    private fun myAddress(tv: String): String = DatagramSocket().use { it.connect(InetAddress.getByName(tv), 9); it.localAddress.hostAddress.orEmpty() }

    private fun served(ctx: Context, u: Uri, name: String): Served? {
        val app = ctx.applicationContext
        return when {
            NetVideo.isNet(u) -> Served(NetVideo.sizeOf(u), mimeOf(name)) { at -> NetVideo.open(app, u, at) }
            u.scheme == "file" || u.scheme == null -> {
                val f = File(u.path ?: return null)
                if (!f.isFile) null else Served(f.length(), mimeOf(name)) { at -> FileInputStream(f).also { it.channel.position(at) } }
            }
            u.scheme == "content" -> {
                val size = app.contentResolver.openFileDescriptor(u, "r")?.use { it.statSize } ?: return null
                Served(size, app.contentResolver.getType(u)?.takeIf { it.startsWith("video") } ?: mimeOf(name)) { at ->
                    val pfd = app.contentResolver.openFileDescriptor(u, "r") ?: throw IOException("closed")
                    android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).also { it.channel.position(at) }
                }
            }
            else -> null
        }
    }

    /**
     * Gives the TV [u] and starts it at [atMs]. [sub] is a subtitle file (.srt) to go with it, for TVs that take one. Throws with a
     * readable message when it cannot be done. Network work.
     */
    fun send(ctx: Context, d: TvDevice, u: Uri, name: String, title: String, atMs: Long, sub: Uri?) {
        release()
        var caption: String? = null
        val direct = u.scheme == "http" || u.scheme == "https"
        val url = if (direct) u.toString() else {
            val file = served(ctx, u, name) ?: throw IOException(tr("This video cannot be sent to a TV", "Bu video televizyona gönderilemiyor"))
            val s = TvServer().also { server = it }
            val host = myAddress(d.host)
            sub?.path?.takeIf { it.endsWith(".srt", true) }?.let { path ->
                val f = File(path)
                if (f.isFile) caption = s.add(host, "sub.srt", Served(f.length(), "text/srt") { at -> FileInputStream(f).also { it.channel.position(at) } })
            }
            s.captionUrl = caption
            s.add(host, name.ifBlank { "video.mp4" }, file)
        }
        val mime = mimeOf(name.ifBlank { u.lastPathSegment.orEmpty() })
        val subRes = caption?.let { "<sec:CaptionInfoEx sec:type=\"srt\">${esc(it)}</sec:CaptionInfoEx><res protocolInfo=\"http-get:*:text/srt:*\">${esc(it)}</res>" }.orEmpty()
        val meta = "<DIDL-Lite xmlns=\"urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:upnp=\"urn:schemas-upnp-org:metadata-1-0/upnp/\" xmlns:sec=\"http://www.sec.co.kr/\">" +
            "<item id=\"0\" parentID=\"-1\" restricted=\"1\"><dc:title>${esc(title)}</dc:title><upnp:class>object.item.videoItem</upnp:class>" +
            "<res protocolInfo=\"http-get:*:$mime:DLNA.ORG_OP=01\">${esc(url)}</res>$subRes</item></DIDL-Lite>"
        runCatching { soap(d, "Stop", "") }
        soap(d, "SetAVTransportURI", "<CurrentURI>${esc(url)}</CurrentURI><CurrentURIMetaData>${esc(meta)}</CurrentURIMetaData>")
        play(d)
        device = d
        runCatching {
            val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            wifi = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "pulse:tv").also { it.acquire() }
        }
        // a TV takes a moment before it can jump
        if (atMs > 5000) { Thread.sleep(2500); runCatching { seek(d, atMs) } }
    }

    fun play(d: TvDevice) { soap(d, "Play", "<Speed>1</Speed>") }
    fun pause(d: TvDevice) { soap(d, "Pause", "") }
    fun seek(d: TvDevice, ms: Long) {
        val s = ms.coerceAtLeast(0L) / 1000
        soap(d, "Seek", "<Unit>REL_TIME</Unit><Target>%d:%02d:%02d</Target>".format(java.util.Locale.US, s / 3600, s / 60 % 60, s % 60))
    }

    private fun tag(xml: String, name: String) = xml.substringAfter("<$name>", "").substringBefore("</$name>").trim()
    private fun time(t: String): Long = t.substringBefore('.').split(':').mapNotNull { it.toLongOrNull() }.fold(0L) { a, v -> a * 60 + v } * 1000

    fun status(d: TvDevice): TvStatus {
        val p = soap(d, "GetPositionInfo", "")
        val state = tag(soap(d, "GetTransportInfo", ""), "CurrentTransportState")
        return TvStatus(time(tag(p, "RelTime")), time(tag(p, "TrackDuration")), state == "PLAYING" || state == "TRANSITIONING")
    }

    /** Stops the TV and the serving. Network work. */
    fun stop() {
        device?.let { runCatching { soap(it, "Stop", "") } }
        release()
    }

    private fun release() {
        device = null
        server?.close(); server = null
        runCatching { wifi?.release() }; wifi = null
    }
}
