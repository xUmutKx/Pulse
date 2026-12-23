package com.umutk.pulse.extras.music

import android.content.Context
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Plays on a TV or speaker of the same network (DLNA / UPnP AVTransport, no Google libraries). The song is served to it by a small web
 * server on the phone while casting; the queue stays on the phone and moves on when the device finishes a song.
 */
object Caster {
    class Device(val name: String, val control: String)

    var device by mutableStateOf<Device?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    /** True while this class itself moves the silent player, so it is not sent back to the device. */
    private var syncing = false
    @Volatile var positionMs = 0
        private set
    @Volatile var durationMs = 0
        private set
    val active get() = device != null

    private val main = Handler(Looper.getMainLooper())
    private val io = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val http by lazy { OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build() }
    private var server: ServerSocket? = null
    private var lock: WifiManager.WifiLock? = null
    @Volatile private var token = ""
    @Volatile private var source = ""
    private var app: Context? = null
    private var sentAt = 0L
    private var seenPlaying = false

    /** Looks for players on the network (blocking, about three seconds). */
    fun discover(c: Context): List<Device> {
        val wifi = c.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val multicast = runCatching { wifi?.createMulticastLock("pulse-cast")?.apply { acquire() } }.getOrNull()
        val places = LinkedHashSet<String>()
        try {
            DatagramSocket().use { s ->
                s.soTimeout = 500
                val msg = ("M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\n" +
                    "ST: urn:schemas-upnp-org:service:AVTransport:1\r\n\r\n").toByteArray()
                val to = InetAddress.getByName("239.255.255.250")
                repeat(2) { s.send(DatagramPacket(msg, msg.size, to, 1900)) }
                val end = System.currentTimeMillis() + 3000
                val buf = ByteArray(2048)
                while (System.currentTimeMillis() < end) {
                    val p = DatagramPacket(buf, buf.size)
                    try { s.receive(p) } catch (e: java.net.SocketTimeoutException) { continue }
                    String(p.data, 0, p.length).lineSequence().firstOrNull { it.startsWith("location:", true) }?.substringAfter(':')?.trim()?.let { places += it }
                }
            }
        } catch (e: Exception) {
            // no network: an empty list
        } finally {
            runCatching { multicast?.release() }
        }
        return places.mapNotNull { describe(it) }.distinctBy { it.control }
    }

    private fun describe(location: String): Device? = runCatching {
        val xml = http.newCall(Request.Builder().url(location).build()).execute().use { it.body!!.string() }
        val name = Regex("<friendlyName>([^<]*)</friendlyName>").find(xml)?.groupValues?.get(1)?.let { unescape(it) } ?: URL(location).host
        val service = Regex("<service>.*?</service>", RegexOption.DOT_MATCHES_ALL).findAll(xml).map { it.value }.firstOrNull { "service:AVTransport" in it } ?: return@runCatching null
        val control = Regex("<controlURL>([^<]*)</controlURL>").find(service)?.groupValues?.get(1)?.trim() ?: return@runCatching null
        val base = Regex("<URLBase>([^<]*)</URLBase>").find(xml)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() } ?: location
        Device(name, URL(URL(base), control).toString())
    }.getOrNull()

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    private fun unescape(s: String) = s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")

    private fun soap(d: Device, action: String, args: String): String? = runCatching {
        val body = "<?xml version=\"1.0\" encoding=\"utf-8\"?><s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
            "<s:Body><u:$action xmlns:u=\"urn:schemas-upnp-org:service:AVTransport:1\"><InstanceID>0</InstanceID>$args</u:$action></s:Body></s:Envelope>"
        val req = Request.Builder().url(d.control).header("SOAPACTION", "\"urn:schemas-upnp-org:service:AVTransport:1#$action\"")
            .post(body.toByteArray().toRequestBody("text/xml; charset=\"utf-8\"".toMediaType())).build()
        http.newCall(req).execute().use { if (it.isSuccessful) it.body!!.string() else null }
    }.getOrNull()

    private fun clock(ms: Long) = "%02d:%02d:%02d".format(ms / 3600000, ms / 60000 % 60, ms / 1000 % 60)
    private fun ms(clock: String): Int = clock.substringBefore('.').split(':').fold(0) { a, p -> a * 60 + (p.toIntOrNull() ?: 0) } * 1000

    /**
     * Starts casting the song that is loaded, at its position. The player of the phone goes on silently beside the device, so every skin,
     * the notification and the queue work as always and the device follows them.
     */
    fun start(c: Context, d: Device) {
        val engine = MusicPlayerEngine.get(c)
        app = c.applicationContext
        // the phone stays silent while the TV or speaker plays
        engine.player.volume = 0f
        device = d
        lock = runCatching { (app!!.getSystemService(Context.WIFI_SERVICE) as WifiManager).createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "pulse-cast").apply { acquire() } }.getOrNull()
        engine.refresh()
        engine.player.play()
        send(engine.player.currentPosition)
        main.removeCallbacks(poll)
        main.postDelayed(poll, 2000L)
    }

    /** Sends the player's current song to the device. */
    fun send(atMs: Long = 0L) {
        val d = device ?: return
        val c = app ?: return
        val item = MusicPlayerEngine.get(c).player.currentMediaItem ?: return
        val path = item.mediaId
        val title = item.mediaMetadata.title?.toString().orEmpty()
        val artist = item.mediaMetadata.artist?.toString().orEmpty()
        val cut = Chapters.range(path)
        val from = (cut?.first ?: 0L) + atMs
        val uri = item.localConfiguration?.uri ?: return
        sentAt = System.currentTimeMillis()
        seenPlaying = false
        val play = MusicPlayerEngine.get(c).player.playWhenReady
        playing = play
        positionMs = atMs.toInt()
        io.execute {
            runCatching {
                source = uri.toString()
                token = java.util.UUID.randomUUID().toString()
                val port = serve(c)
                val name = Chapters.real(path).substringBefore('?')
                val ext = name.substringAfterLast('.', "").lowercase().takeIf { it in MIME } ?: "mp3"
                val url = "http://${localAddress(d)}:$port/$token.$ext"
                val didl = "<DIDL-Lite xmlns=\"urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:upnp=\"urn:schemas-upnp-org:metadata-1-0/upnp/\">" +
                    "<item id=\"0\" parentID=\"-1\" restricted=\"1\"><dc:title>${esc(title)}</dc:title><upnp:artist>${esc(artist)}</upnp:artist><upnp:class>object.item.audioItem.musicTrack</upnp:class>" +
                    "<res protocolInfo=\"http-get:*:${MIME[ext]}:*\">${esc(url)}</res></item></DIDL-Lite>"
                soap(d, "Stop", "")
                soap(d, "SetAVTransportURI", "<CurrentURI>${esc(url)}</CurrentURI><CurrentURIMetaData>${esc(didl)}</CurrentURIMetaData>")
                if (play) soap(d, "Play", "<Speed>1</Speed>")
                if (from > 3000L) { Thread.sleep(1500); soap(d, "Seek", "<Unit>REL_TIME</Unit><Target>${clock(from)}</Target>") }
            }
        }
    }

    /** The phone's player was started or paused: the device does the same. */
    fun follow(play: Boolean) {
        val d = device ?: return
        if (play == playing) return
        playing = play
        io.execute { if (play) soap(d, "Play", "<Speed>1</Speed>") else soap(d, "Pause", "") }
    }

    fun seek(toMs: Long) {
        val d = device ?: return
        if (syncing) return
        val c = app ?: return
        val start = MusicPlayerEngine.get(c).player.currentMediaItem?.mediaId?.let { Chapters.range(it)?.first } ?: 0L
        positionMs = toMs.toInt()
        sentAt = System.currentTimeMillis()
        io.execute { soap(d, "Seek", "<Unit>REL_TIME</Unit><Target>${clock(start + toMs)}</Target>") }
    }

    /** Ends casting; the phone holds the place, paused. */
    fun stop() {
        val d = device ?: return
        val c = app
        device = null
        playing = false
        main.removeCallbacks(poll)
        if (c != null) MusicPlayerEngine.get(c).let { it.player.pause(); it.player.volume = 1f; it.refresh() }
        io.execute {
            soap(d, "Stop", "")
            runCatching { server?.close() }
            server = null
            runCatching { lock?.release() }
            lock = null
        }
    }

    private val poll = object : Runnable {
        override fun run() {
            val d = device ?: return
            val c = app ?: return
            io.execute {
                val pos = soap(d, "GetPositionInfo", "")
                val state = soap(d, "GetTransportInfo", "")?.let { Regex("<CurrentTransportState>([^<]*)<").find(it)?.groupValues?.get(1) }
                main.post {
                    if (device !== d) return@post
                    val engine = MusicPlayerEngine.get(c)
                    val cut = engine.player.currentMediaItem?.mediaId?.let { Chapters.range(it) }
                    pos?.let { p ->
                        Regex("<RelTime>([0-9:.]+)<").find(p)?.let { positionMs = (ms(it.groupValues[1]) - (cut?.first ?: 0L)).coerceAtLeast(0L).toInt() }
                        Regex("<TrackDuration>([0-9:.]+)<").find(p)?.let { durationMs = ms(it.groupValues[1]) }
                    }
                    val settled = System.currentTimeMillis() - sentAt > 4000L
                    if (state == "PLAYING") {
                        seenPlaying = true
                        // the silent player is kept beside the device, so the seek bar shows the device's place
                        if (settled && positionMs > 0 && kotlin.math.abs(engine.player.currentPosition - positionMs) > 2500L) {
                            syncing = true
                            engine.player.seekTo(positionMs.toLong())
                            syncing = false
                        }
                    } else if ((state == "STOPPED" || state == "NO_MEDIA_PRESENT") && seenPlaying && playing && settled) {
                        // finished by itself: the next one
                        seenPlaying = false
                        if (engine.player.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE) send()
                        else if (engine.player.hasNextMediaItem()) engine.player.seekToNextMediaItem()
                        else engine.player.pause()
                    }
                    main.postDelayed(this, 1500L)
                }
            }
        }
    }

    private fun localAddress(d: Device): String = DatagramSocket().use {
        it.connect(InetAddress.getByName(URL(d.control).host), 1900)
        it.localAddress.hostAddress!!
    }

    private val MIME = mapOf("mp3" to "audio/mpeg", "m4a" to "audio/mp4", "mp4" to "audio/mp4", "aac" to "audio/aac", "flac" to "audio/flac", "ogg" to "audio/ogg", "opus" to "audio/ogg", "wav" to "audio/wav", "webm" to "audio/webm", "wma" to "audio/x-ms-wma")

    /** The web server the device reads the song from; it answers only the address made for the current song. */
    private fun serve(c: Context): Int {
        server?.takeIf { !it.isClosed }?.let { return it.localPort }
        val s = ServerSocket(0)
        server = s
        Thread {
            while (!s.isClosed) {
                val client = runCatching { s.accept() }.getOrNull() ?: break
                Thread { runCatching { client.use { answer(c, it) } } }.start()
            }
        }.apply { isDaemon = true }.start()
        return s.localPort
    }

    private fun answer(c: Context, s: Socket) {
        s.soTimeout = 15000
        val input = s.getInputStream().bufferedReader(Charsets.ISO_8859_1)
        val first = input.readLine()?.split(' ') ?: return
        var range: String? = null
        while (true) {
            val l = input.readLine() ?: break
            if (l.isEmpty()) break
            if (l.startsWith("range:", true)) range = l.substringAfter(':').trim()
        }
        val out = s.getOutputStream()
        val name = first.getOrNull(1)?.removePrefix("/").orEmpty()
        if (token.isEmpty() || name.substringBeforeLast('.') != token) { out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\n\r\n".toByteArray()); return }
        val type = MIME[name.substringAfterLast('.')] ?: "audio/mpeg"
        val body = first[0] != "HEAD"
        val src = source
        val uri = Uri.parse(src)
        if (uri.scheme == "http" || uri.scheme == "https") {
            val req = Request.Builder().url(src)
            range?.let { req.header("Range", it) }
            http.newCall(req.build()).execute().use { r ->
                head(out, if (r.code == 206) "206 Partial Content" else "200 OK", type, r.body!!.contentLength(), r.header("Content-Range"))
                if (body) r.body!!.byteStream().copyTo(out)
            }
            return
        }
        // a file, a content address or a server of the person: read through the player's own data source
        val source = ServerMusic.dataSourceFactory(c).createDataSource()
        val from = range?.removePrefix("bytes=")?.substringBefore('-')?.toLongOrNull() ?: 0L
        try {
            val left = source.open(androidx.media3.datasource.DataSpec.Builder().setUri(uri).setPosition(from).build())
            val total = if (left >= 0) left + from else -1L
            head(out, if (range != null && total > 0) "206 Partial Content" else "200 OK", type, left, if (range != null && total > 0) "bytes $from-${total - 1}/$total" else null)
            if (body) {
                val buf = ByteArray(64 * 1024)
                while (true) { val n = source.read(buf, 0, buf.size); if (n < 0) break; out.write(buf, 0, n) }
            }
        } finally {
            runCatching { source.close() }
        }
    }

    private fun head(out: OutputStream, status: String, type: String, length: Long, contentRange: String?) {
        val h = StringBuilder("HTTP/1.1 $status\r\nContent-Type: $type\r\nAccept-Ranges: bytes\r\nConnection: close\r\ntransferMode.dlna.org: Streaming\r\n")
        if (length >= 0) h.append("Content-Length: $length\r\n")
        contentRange?.let { h.append("Content-Range: $it\r\n") }
        out.write(h.append("\r\n").toString().toByteArray())
    }
}
