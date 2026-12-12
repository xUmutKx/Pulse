package com.umutk.pulse.features

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.umutk.pulse.R
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

/**
 * Songs that were not found right away. What the microphone heard is kept on the phone (16 kHz mono, at most 13 s) and asked again in the
 * background: once the phone is online when it was heard offline, and twice more, each time through other services and other parts of the
 * sound, when nothing matched. A song that is found comes as a notification that plays it in YTXTube.
 */
object SongRetry {
    private const val CH = "song_found"
    private const val WORK = "song_retry"
    private fun dir(c: Context) = File(c.filesDir, "song_pending").apply { mkdirs() }

    fun online(c: Context): Boolean = runCatching {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    }.getOrDefault(true)

    /** Keeps [pcm] for later tries; the text to show for it. */
    fun afterMiss(c: Context, pcm: ShortArray = SongId.heard): String {
        if (pcm.size < 16_000 * 3) return tr("No match", "Eşleşme yok")
        val off = !online(c)
        save(c, pcm, if (off) 3 else 2)
        return if (off) tr("Saved, tries again when online", "Kaydedildi, internet gelince denenecek")
        else tr("No match, trying again in the background", "Eşleşme yok, arka planda tekrar denenecek")
    }

    private fun save(c: Context, pcm: ShortArray, tries: Int) {
        val b = ByteBuffer.allocate(pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN); pcm.forEach { b.putShort(it) }
        File(dir(c), "${System.currentTimeMillis()}_$tries.pcm").writeBytes(b.array())
        schedule(c, 0)
    }

    private fun schedule(c: Context, delayMin: Long) {
        val req = OneTimeWorkRequestBuilder<SongRetryWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(delayMin, TimeUnit.MINUTES)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(c).enqueueUniqueWork(WORK, if (delayMin == 0L) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, req)
    }

    fun pending(c: Context): Int = dir(c).listFiles()?.count { it.name.endsWith(".pcm") } ?: 0

    private fun read(f: File): ShortArray {
        val bb = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        return ShortArray(bb.remaining() / 2) { bb.short }
    }

    /** The same sound made louder where it was quiet (a far phone, a quiet room). */
    private fun louder(pcm: ShortArray): ShortArray {
        var peak = 1; pcm.forEach { peak = maxOf(peak, kotlin.math.abs(it.toInt())) }
        val g = (28_000f / peak).coerceIn(1f, 12f)
        return ShortArray(pcm.size) { (pcm[it] * g).toInt().coerceIn(-32768, 32767).toShort() }
    }

    /** One round over every kept sound; true when nothing failed for want of a connection. */
    internal fun round(c: Context): Boolean {
        val turkish = tr("en", "tr") == "tr"
        var again = false
        for (f in dir(c).listFiles()?.filter { it.name.endsWith(".pcm") }?.sortedBy { it.name } ?: emptyList()) {
            val left = f.name.substringAfter('_').substringBefore('.').toIntOrNull() ?: 1
            val pcm = runCatching { read(f) }.getOrNull() ?: run { f.delete(); continue }
            val rate = 16_000
            var netFail = false
            fun <T> ask(b: () -> T?): T? = runCatching(b).onFailure { if (it is java.io.IOException) netFail = true }.getOrNull()
            // a different part of the sound on each round: the last 12 s, then the first 8 s, then the middle, louder
            val parts = listOf(pcm.copyOfRange(maxOf(0, pcm.size - rate * 12), pcm.size), pcm.copyOfRange(0, minOf(pcm.size, rate * 8)),
                louder(pcm.copyOfRange(maxOf(0, pcm.size / 2 - rate * 5), minOf(pcm.size, pcm.size / 2 + rate * 5))), louder(pcm))
            var m: SongId.Match? = null
            for (p in parts) {
                if (p.size < rate * 3) continue
                m = ask { ShazamSig.identify(p, turkish) }?.let { SongId.Match(it.title, it.artist, it.album, it.link, it.cover) }
                if (m != null) break
            }
            if (m == null) {
                val wav = SongId.wavOf(pcm.copyOfRange(maxOf(0, pcm.size - rate * 10), pcm.size))
                m = ask { SongId.identify(c, SongId.key(c), wav) }
                if (m == null && SongId.acrKey(c).isNotBlank()) m = ask { SongId.identifyAcr(c, wav) }
            }
            when {
                m != null -> { f.delete(); SongHistory.add(c, m); notifyFound(c, m) }
                netFail && !online(c) -> again = true // the tries are kept for when the connection is back
                left <= 1 -> { f.delete(); notifyMiss(c) }
                else -> { f.renameTo(File(f.parentFile, f.name.substringBefore('_') + "_${left - 1}.pcm")); again = true }
            }
        }
        if (again) schedule(c, 3)
        return true
    }

    private fun channel(c: Context): NotificationManager {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CH) == null)
            nm.createNotificationChannel(NotificationChannel(CH, tr("Found songs", "Bulunan şarkılar"), NotificationManager.IMPORTANCE_DEFAULT))
        return nm
    }

    /** "Found": tapping it plays the song in YTXTube; the song's own page is the second button. */
    fun notifyFound(c: Context, m: SongId.Match) {
        val nm = channel(c)
        val q = listOf(m.artist, m.title).filter { it.isNotBlank() }.joinToString(" ")
        val code = q.hashCode()
        val play = PendingIntent.getActivity(c, code, Intent(c, SongPlayActivity::class.java).putExtra("q", q).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CH) else @Suppress("DEPRECATION") Notification.Builder(c)
        b.setSmallIcon(R.drawable.ic_notif_music).setContentTitle(m.title.ifBlank { q }).setContentText(listOf(m.artist, m.album).filter { it.isNotBlank() }.joinToString(" · "))
            .setSubText(tr("Song found", "Şarkı bulundu")).setContentIntent(play).setAutoCancel(true)
        @Suppress("DEPRECATION") b.addAction(Notification.Action.Builder(0, tr("Play in YTX", "YTX'te çal"), play).build())
        m.link.takeIf { it.startsWith("http") }?.let { l ->
            val pi = PendingIntent.getActivity(c, code + 1, Intent(Intent.ACTION_VIEW, android.net.Uri.parse(l)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
            @Suppress("DEPRECATION") b.addAction(Notification.Action.Builder(0, tr("Details", "Ayrıntı"), pi).build())
        }
        runCatching { nm.notify(7400 + (code and 0xff), b.build()) }
    }

    private fun notifyMiss(c: Context) {
        val nm = channel(c)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CH) else @Suppress("DEPRECATION") Notification.Builder(c)
        b.setSmallIcon(R.drawable.ic_notif_music).setContentTitle(tr("Song not found", "Şarkı bulunamadı")).setContentText(tr("Tried 3 times", "3 kez denendi")).setAutoCancel(true)
        runCatching { nm.notify(7399, b.build()) }
    }
}

class SongRetryWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result = runCatching { SongRetry.round(applicationContext) }.fold({ Result.success() }, { Result.retry() })
}

/** Opens the found song in YTXTube: its first YouTube Music hit is looked up, then this window (nothing on it) goes. */
class SongPlayActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val q = intent.getStringExtra("q").orEmpty()
        if (q.isBlank()) { finish(); return }
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { SongId.playFound(this@SongPlayActivity, q) }
            runOnUiThread { finish() }
        }
    }
}
