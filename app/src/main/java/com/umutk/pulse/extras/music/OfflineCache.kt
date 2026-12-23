package com.umutk.pulse.extras.music

import android.content.Context
import android.net.ConnectivityManager
import android.net.Uri
import android.os.StatFs
import androidx.compose.runtime.mutableIntStateOf
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Online songs kept on the phone, never past the chosen size: the ones just played, and (on by default) the ones listened to most,
 * fetched by themselves over Wi-Fi. A kept song plays without internet; its queue path is [PREFIX] + its YouTube id.
 */
object OfflineCache {
    const val PREFIX = "https://pulse.offline/"
    /** A song played this many times counts as one of the most listened. */
    private const val OFTEN = 3
    private const val LOW_STORAGE = 1024L * 1024 * 1024

    @Volatile var app: Context? = null
    val rev = mutableIntStateOf(0)

    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "music-cache").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }
    private val http by lazy { OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build() }
    private val waiting: MutableSet<String> = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("music_offline", Context.MODE_PRIVATE)
    private fun dir(c: Context) = File(c.filesDir, "music_offline").apply { mkdirs() }

    fun enabled(c: Context) = sp(c).getBoolean("on", true)
    fun setEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("on", v).apply()
    fun autoOften(c: Context) = sp(c).getBoolean("auto", true)
    fun setAutoOften(c: Context, v: Boolean) = sp(c).edit().putBoolean("auto", v).apply()
    fun wifiOnly(c: Context) = sp(c).getBoolean("wifi", true)
    fun setWifiOnly(c: Context, v: Boolean) = sp(c).edit().putBoolean("wifi", v).apply()
    fun limitMb(c: Context) = sp(c).getInt("mb", 500)
    fun setLimitMb(c: Context, v: Int) { sp(c).edit().putInt("mb", v.coerceIn(100, 8000)).apply(); worker.execute { trim(c.applicationContext, 0, null) } }

    private fun meta(c: Context, id: String): JSONObject? = sp(c).getString("m_$id", null)?.let { runCatching { JSONObject(it) }.getOrNull() }
    private fun plays(c: Context, id: String) = meta(c, id)?.optInt("n") ?: 0

    fun file(c: Context, id: String): File? = dir(c).listFiles()?.firstOrNull { it.name.substringBeforeLast('.') == id && it.extension != "part" && it.length() > 0 }
    fun idOfPath(path: String): String? = if (path.startsWith(PREFIX)) Chapters.real(path).removePrefix(PREFIX) else null

    /** Where the player reads a kept song from; null for every other path. */
    fun uriFor(path: String): Uri? {
        val id = idOfPath(path) ?: return null
        val c = app ?: return null
        return file(c, id)?.let { it.setLastModified(System.currentTimeMillis()); Uri.fromFile(it) }
    }

    /** The song of a kept path, for the history, the radio and the cover (after a restart too). */
    fun hit(path: String): Pair<OnlineMusic.Hit, String>? {
        val id = idOfPath(path) ?: return null
        val m = app?.let { meta(it, id) } ?: return null
        return OnlineMusic.Hit(m.optString("t"), m.optString("a"), m.optString("p").ifEmpty { null }, "yt", id) to id
    }

    fun usedBytes(c: Context): Long = dir(c).listFiles()?.sumOf { it.length() } ?: 0L
    fun count(c: Context): Int = dir(c).listFiles()?.count { it.extension != "part" } ?: 0

    fun clear(c: Context) { dir(c).listFiles()?.forEach { it.delete() }; rev.intValue++ }

    /** An online song started: its play is counted, and it is fetched when it should be kept. */
    fun played(c: Context, id: String, title: String, artist: String, thumb: String?) {
        val a = c.applicationContext
        worker.execute {
            runCatching {
                val n = plays(a, id) + 1
                sp(a).edit().putString("m_$id", JSONObject().put("t", title).put("a", artist).put("p", thumb.orEmpty()).put("n", n).toString()).apply()
                if (enabled(a)) queue(a, id)
                if (autoOften(a)) fetchOften(a)
            }
        }
    }

    /** The most listened songs that are not on the phone yet, the most played first. */
    private fun fetchOften(c: Context) {
        sp(c).all.keys.filter { it.startsWith("m_") }.map { it.removePrefix("m_") }
            .map { it to plays(c, it) }.filter { it.second >= OFTEN && file(c, it.first) == null }
            .sortedByDescending { it.second }.take(5).forEach { queue(c, it.first) }
    }

    private fun queue(c: Context, id: String) {
        if (file(c, id) != null || !allowed(c) || !waiting.add(id)) return
        worker.execute {
            // the radio and the player come first: the download starts a little later
            runCatching { Thread.sleep(5_000); if (allowed(c)) download(c, id) }
            waiting.remove(id)
        }
    }

    private fun allowed(c: Context): Boolean {
        val cm = c.getSystemService(ConnectivityManager::class.java) ?: return false
        if (cm.activeNetworkInfo?.isConnected != true) return false
        if (wifiOnly(c) && cm.isActiveNetworkMetered) return false
        return runCatching { StatFs(c.filesDir.path).availableBytes > LOW_STORAGE }.getOrDefault(false)
    }

    /** Makes room for [need] bytes: the oldest songs that are not among the most listened go first. False when it cannot fit. */
    private fun trim(c: Context, need: Long, keep: String?): Boolean {
        val limit = limitMb(c) * 1024L * 1024
        if (need > limit) return false
        var used = usedBytes(c)
        if (used + need <= limit) return true
        val files = dir(c).listFiles()?.filter { it.extension != "part" }.orEmpty()
            .sortedWith(compareBy<File> { if (autoOften(c) && plays(c, it.nameWithoutExtension) >= OFTEN) 1 else 0 }.thenBy { it.lastModified() })
        // a song played once never pushes out a most listened one
        val newOften = keep != null && plays(c, keep) >= OFTEN
        for (f in files) {
            if (used + need <= limit) break
            if (keep != null && !newOften && autoOften(c) && plays(c, f.nameWithoutExtension) >= OFTEN) return false
            used -= f.length()
            f.delete()
        }
        rev.intValue++
        return used + need <= limit
    }

    private fun download(c: Context, id: String) {
        val stream = com.umutk.pulse.extras.ytx.StreamSelection.selectAudio(com.umutk.pulse.extras.ytx.StreamCache.getOrLoad(id)) ?: return
        val url = stream.content?.takeIf { it.startsWith("http") && ".m3u8" !in it } ?: return
        val part = File(dir(c), "$id.part")
        val ext = stream.format?.suffix?.takeIf { it.isNotBlank() } ?: "m4a"
        var at = 0L
        var total = -1L
        val step = 1024L * 1024
        try {
            part.outputStream().use { out ->
                while (total < 0 || at < total) {
                    if (!allowed(c)) return
                    // asked for piece by piece: one long request is slowed down to the playing speed
                    http.newCall(Request.Builder().url(url).header("Range", "bytes=$at-${at + step - 1}").build()).execute().use { r ->
                        if (!r.isSuccessful) throw java.io.IOException("HTTP ${r.code}")
                        if (total < 0) {
                            total = r.header("Content-Range")?.substringAfter('/')?.toLongOrNull() ?: r.body!!.contentLength()
                            if (total <= 0 || !trim(c, total, id)) return
                        }
                        val got = r.body!!.byteStream().copyTo(out)
                        if (got <= 0) throw java.io.IOException("empty")
                        at += if (r.code == 200) total else got
                    }
                }
            }
            if (part.length() == total) { part.renameTo(File(dir(c), "$id.$ext")); rev.intValue++ }
        } finally {
            if (part.exists()) part.delete()
        }
    }
}
