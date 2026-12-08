package com.umutk.pulse.watch.link

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.coroutines.resume

/** Where the watch keeps what it got from the phone (songs, videos, files). */
fun watchMediaDir(c: Context): File = File(c.getExternalFilesDir(null), "Phone").apply { mkdirs() }

/** How a copy is going: the share done, the speed in bytes a second, and the way it goes (Wi-Fi or Bluetooth). */
class Progress(val done: Float, val bps: Long, val wifi: Boolean)

/**
 * The fast way to the phone: Wi-Fi is asked for (a watch keeps it off while Bluetooth is up), the phone opens a socket ("fast" over the Bluetooth link) and
 * the bytes go raw, several MB/s. Null when there is no Wi-Fi or the phone cannot be reached that way; then the copy goes over Bluetooth.
 */
private suspend fun fastSocket(c: Context): Socket? {
    val cm = c.getSystemService(ConnectivityManager::class.java) ?: return null
    val info = PhoneLink.tryAsk(c, "fast") ?: return null
    val ips = info.optJSONArray("ips") ?: return null
    val port = info.optInt("port"); if (port <= 0) return null
    val net: Network = withTimeoutOrNull(8_000L) {
        suspendCancellableCoroutine<Network?> { k ->
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(n: Network) { if (k.isActive) k.resume(n) }
            }
            val req = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
            runCatching { cm.requestNetwork(req, cb) }.onFailure { if (k.isActive) k.resume(null) }
            k.invokeOnCancellation { runCatching { cm.unregisterNetworkCallback(cb) } }
            FastNet.callbacks.add(cb)
        }
    } ?: return null
    for (i in 0 until ips.length()) {
        val s = runCatching { net.socketFactory.createSocket().also { it.connect(InetSocketAddress(ips.getString(i), port), 2_500); it.tcpNoDelay = true; it.soTimeout = 20_000 } }.getOrNull()
        if (s != null) { FastNet.key = info.optString("key"); return s }
    }
    return null
}

/** The Wi-Fi requests of the copies: let go when the copy ends, so the watch can turn Wi-Fi off again. */
private object FastNet {
    val callbacks = java.util.concurrent.CopyOnWriteArrayList<ConnectivityManager.NetworkCallback>()
    var key = ""
    fun release(c: Context) {
        val cm = c.getSystemService(ConnectivityManager::class.java) ?: return
        callbacks.forEach { runCatching { cm.unregisterNetworkCallback(it) } }; callbacks.clear()
    }
}

private fun line(o: JSONObject) = (o.toString() + "\n").toByteArray(Charsets.UTF_8)

/** Copies a file of the phone to the watch (into [dir]); it resumes where an earlier copy stopped. Wi-Fi when it can, Bluetooth else. */
suspend fun copyFromPhone(c: Context, phonePath: String, size: Long, dir: File = watchMediaDir(c), progress: (Progress) -> Unit): File? = withContext(Dispatchers.IO) {
    val out = File(dir, phonePath.substringAfterLast('/'))
    var off = if (out.length() in 1 until size) out.length() else 0L
    val t0 = System.currentTimeMillis(); val start = off
    fun rate() = (off - start) * 1000 / (System.currentTimeMillis() - t0).coerceAtLeast(1)
    // Wi-Fi
    val fast = runCatching {
        val s = fastSocket(c) ?: return@runCatching false
        s.use { sock ->
            sock.getOutputStream().apply { write(line(JSONObject().put("k", FastNet.key).put("op", "get").put("p", phonePath).put("off", off))); flush() }
            RandomAccessFile(out, "rw").use { w ->
                w.setLength(off); w.seek(off)
                val i = sock.getInputStream(); val buf = ByteArray(256 * 1024)
                var lastTick = 0L
                while (off < size) {
                    val n = i.read(buf); if (n <= 0) break
                    w.write(buf, 0, n); off += n
                    val now = System.currentTimeMillis(); if (now - lastTick > 150) { lastTick = now; progress(Progress(off.toFloat() / size, rate(), true)) }
                }
            }
        }
        off >= size
    }.getOrDefault(false)
    FastNet.release(c)
    if (fast) return@withContext out
    // Bluetooth, in pieces
    val ok = runCatching {
        RandomAccessFile(out, "rw").use { w ->
            off = if (out.length() in 1 until size) out.length() else off.coerceAtMost(out.length())
            w.setLength(off)
            while (off < size) {
                val r = PhoneLink.tryAsk(c, "get", JSONObject().put("p", phonePath).put("off", off)) ?: return@runCatching false
                val n = r.optInt("n"); if (n <= 0) return@runCatching false
                w.seek(off); w.write(Base64.decode(r.optString("data"), Base64.DEFAULT)); off += n
                progress(Progress(off.toFloat() / size, rate(), false))
            }
        }
        true
    }.getOrDefault(false)
    if (ok) out else null
}

/** Sends a file of the watch to the phone (Download/Pulse/Watch); it resumes a copy that stopped. Wi-Fi when it can, Bluetooth else. */
suspend fun sendToPhone(c: Context, f: File, progress: (Progress) -> Unit): Boolean = withContext(Dispatchers.IO) {
    val size = f.length()
    var off = PhoneLink.tryAsk(c, "putinfo", JSONObject().put("n", f.name))?.optLong("have")?.takeIf { it in 1 until size } ?: 0L
    val t0 = System.currentTimeMillis(); val start = off
    fun rate() = (off - start) * 1000 / (System.currentTimeMillis() - t0).coerceAtLeast(1)
    val fast = runCatching {
        val s = fastSocket(c) ?: return@runCatching false
        s.use { sock ->
            val o = sock.getOutputStream()
            o.write(line(JSONObject().put("k", FastNet.key).put("op", "put").put("n", f.name).put("off", off).put("size", size)))
            RandomAccessFile(f, "r").use { r ->
                r.seek(off); val buf = ByteArray(256 * 1024); var lastTick = 0L
                while (off < size) {
                    val n = r.read(buf); if (n <= 0) break
                    o.write(buf, 0, n); off += n
                    val now = System.currentTimeMillis(); if (now - lastTick > 150) { lastTick = now; progress(Progress(off.toFloat() / size, rate(), true)) }
                }
            }
            o.flush()
            val ack = sock.getInputStream().bufferedReader().readLine().orEmpty()
            runCatching { JSONObject(ack).optLong("have") }.getOrDefault(0L) >= size
        }
    }.getOrDefault(false)
    FastNet.release(c)
    if (fast) return@withContext true
    runCatching {
        RandomAccessFile(f, "r").use { r ->
            val buf = ByteArray(36 * 1024)
            while (off < size || size == 0L) {
                r.seek(off); val n = r.read(buf).coerceAtLeast(0)
                val ans = PhoneLink.tryAsk(c, "put", JSONObject().put("n", f.name).put("off", off).put("data", Base64.encodeToString(buf, 0, n, Base64.NO_WRAP))) ?: return@runCatching false
                if (ans.has("err")) return@runCatching false
                off += n
                progress(Progress(if (size == 0L) 1f else off.toFloat() / size, rate(), false))
                if (n == 0) break
            }
        }
        true
    }.getOrDefault(false)
}
