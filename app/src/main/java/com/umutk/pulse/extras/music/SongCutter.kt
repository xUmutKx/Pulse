package com.umutk.pulse.extras.music

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.umutk.pulse.tr
import java.io.File
import java.nio.ByteOrder
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * Cuts a long sound with many songs in it into its songs when nobody wrote down their times: a few seconds are listened to every so often and looked up ([SongPrint]),
 * which gives the name and the very second the song began; what nobody knows is cut by its key, colour, beat and pauses ([SongCuts]) and is called another song.
 */
internal object SongCutter {
    /** How far it is, 0 to 100; -1 while nothing is being cut. */
    val progress = kotlinx.coroutines.flow.MutableStateFlow(-1)
    @Volatile var stop = false

    private const val STEP = 40_000L

    /** Blocking. Empty when it is one song only, or cannot be read. */
    fun cut(c: Context, path: String): List<Chapters.Chapter> { stop = false; progress.value = 0; return try { work(Sound(c, path)) } finally { progress.value = -1 } }

    /** What a cut is kept under: the video, or the file. */
    fun key(path: String) = OnlineMusic.ofUrl(path)?.second?.let { "yt:$it" } ?: Chapters.real(path)
    fun refuse(c: Context, key: String) { runCatching { file(c, key).writeText("no") } }
    fun refused(c: Context, key: String) = runCatching { file(c, key).let { it.isFile && it.length() < 8 && it.readText() == "no" } }.getOrDefault(false)

    private fun work(sound: Sound): List<Chapters.Chapter> { sound.use { s ->
        val dur = s.durMs; if (dur < 6 * 60_000L) return emptyList(); val at = (0 until (dur - 12_000L) / STEP + 1).map { it * STEP + 6_000L }.filter { it < dur - 10_000L }
        val pool = Executors.newFixedThreadPool(3); var fails = 0; val heard = try {
            val jobs = ArrayList<Pair<Long, java.util.concurrent.Future<SongPrint.Hit?>>>()
            for ((n, t) in at.withIndex()) { if (stop) return emptyList(); val pcm = runCatching { s.piece(t, 9_000L) }.getOrNull() ?: continue
                jobs += t to pool.submit(Callable { var h: SongPrint.Hit? = null; for (k in 0..2) { val r = runCatching { SongPrint.ask(pcm) }; if (r.isSuccess) { h = r.getOrNull(); break }; if (k == 2) fails++ else Thread.sleep(1500L * (k + 1)) }; h }); progress.value = n * 70 / at.size
                // no connection at all: it is cut by ear alone
                if (n == 5 && jobs.all { j -> runCatching { j.second.get() }.getOrNull() == null } && fails >= 5) break }
            jobs.map { SongCuts.Companion.Heard(it.first, runCatching { it.second.get() }.getOrNull()) } } finally { pool.shutdownNow() }
        val parts = if (fails >= 5 && heard.none { it.hit != null }) listOf(SongCuts.Companion.Part(0L, null, 0L, dur)) else SongCuts.join(heard, STEP)
        val out = ArrayList<Chapters.Chapter>(); var other = 0
        for ((n, p) in parts.withIndex()) { if (stop) return emptyList(); progress.value = 70 + n * 30 / parts.size.coerceAtLeast(1)
            // where the song did not say when it began: the quietest second between the two
            var from = p.fromMs; if (from < 0L) { val lo = parts[n - 1].lastMs + 9_000L; from = if (p.firstMs - lo < 2_000L) lo else lo + runCatching { SongCuts().also { c -> s.read(lo, p.firstMs) { b, k -> c.feed(b, k); !stop } }.hush() }.getOrDefault(0) * 1000L }
            if (p.hit != null) { out += Chapters.Chapter(from, p.hit.title, p.hit.artist.ifBlank { null }); continue }
            val end = parts.getOrNull(n + 1)?.let { if (it.fromMs >= 0) it.fromMs else it.firstMs } ?: dur; fun one(ms: Long) { other++; out += Chapters.Chapter(ms, tr("Another song", "Farklı şarkı") + " $other", null) }; one(from)
            if (end - from > 150_000L) runCatching { val c = SongCuts(); s.read(from, end) { b, k -> c.feed(b, k); if (parts.size == 1) progress.value = (70 + 30 * c.seconds * 1000L / (end - from)).toInt().coerceAtMost(99); !stop }; c.cuts().forEach { one(from + it * 1000L) } } }
        return if (out.size < 2 || stop) emptyList() else out } }

    // ---- what was found once is kept, by the video's id or the file ----
    private fun file(c: Context, key: String) = File(File(c.filesDir, "songcuts").apply { mkdirs() }, java.security.MessageDigest.getInstance("MD5").digest(key.toByteArray()).joinToString("") { "%02x".format(it) })
    fun kept(c: Context, key: String): List<Chapters.Chapter> = runCatching { file(c, key).takeIf { it.isFile }?.readLines()?.mapNotNull { l -> val p = l.split('\t'); p.getOrNull(1)?.let { Chapters.Chapter(p[0].toLong(), it, p.getOrNull(2)?.ifBlank { null }) } } }.getOrNull().orEmpty()
    fun keep(c: Context, key: String, l: List<Chapters.Chapter>) { runCatching { fun w(s: String): String { return s.replace('\t', ' ').replace('\n', ' ') }; file(c, key).writeText(l.joinToString("\n") { "${it.startMs}\t${w(it.title)}\t${w(it.artist.orEmpty())}" }) } }

    /** A sound that can be read from anywhere in it, as one channel of [SongPrint.RATE]. */
    private class Sound(c: Context, path: String) : AutoCloseable {
        private val ex = MediaExtractor(); private val fmt: MediaFormat; val durMs: Long
        init { val real = Chapters.real(path); val kept = OfflineCache.uriFor(real); if (kept != null) ex.setDataSource(c, kept, null) else if (real.startsWith("content:")) ex.setDataSource(c, android.net.Uri.parse(real), null) else ex.setDataSource(real); val t = (0 until ex.trackCount).first { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }; ex.selectTrack(t); fmt = ex.getTrackFormat(t); durMs = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) / 1000 else 0L }
        override fun close() = ex.release()

        fun piece(at: Long, len: Long): ShortArray { val o = ShortArray((len * SongPrint.RATE / 1000).toInt()); var n = 0; read(at, at + len + 200) { b, k -> val m = minOf(k, o.size - n); System.arraycopy(b, 0, o, n, m); n += m; n < o.size }; return if (n == o.size) o else o.copyOf(n) }

        /** Reads from [from] to [to]; [take] gets a buffer and how much of it is filled, and says whether to go on. */
        fun read(from: Long, to: Long, take: (ShortArray, Int) -> Boolean) {
            ex.seekTo(from * 1000, MediaExtractor.SEEK_TO_CLOSEST_SYNC); val codec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
            try { codec.configure(fmt, null, null, 0); codec.start(); val info = MediaCodec.BufferInfo(); var rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT); var float = false; var ended = false; var idle = 0
                val out = ShortArray(4096); var n = 0; var sum = 0f; var cnt = 0; var pos = 0f
                while (idle < 1500) {
                    if (!ended) { val i = codec.dequeueInputBuffer(5_000); if (i >= 0) { val k = ex.readSampleData(codec.getInputBuffer(i)!!, 0); if (k < 0 || ex.sampleTime > to * 1000 + 100_000) { codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); ended = true } else { codec.queueInputBuffer(i, 0, k, ex.sampleTime, 0); ex.advance() } } }
                    val o = codec.dequeueOutputBuffer(info, 5_000)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { val f = codec.outputFormat; rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT); float = f.containsKey(MediaFormat.KEY_PCM_ENCODING) && f.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT }
                    if (o < 0) { idle++; continue }; idle = 0
                    val b = codec.getOutputBuffer(o)!!; b.position(info.offset); b.limit(info.offset + info.size); val bb = b.slice().order(ByteOrder.nativeOrder()); val step = SongPrint.RATE / rate.toFloat(); var on = true
                    val fb = if (float) bb.asFloatBuffer() else null; val sb = if (float) null else bb.asShortBuffer(); val frames = (fb?.remaining() ?: sb!!.remaining()) / ch.coerceAtLeast(1)
                    for (f in 0 until frames) { var v = 0f; for (c in 0 until ch) v += if (fb != null) fb.get() * 32767f else sb!!.get().toFloat(); sum += v / ch; cnt++; pos += step
                        while (pos >= 1f) { pos -= 1f; if (cnt > 0) out[n] = (sum / cnt).toInt().coerceIn(-32768, 32767).toShort() else out[n] = if (n > 0) out[n - 1] else 0; if (pos < 1f) { sum = 0f; cnt = 0 }; if (++n == out.size) { on = take(out, n); n = 0; if (!on) break } }; if (!on) break }
                    val end = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0; codec.releaseOutputBuffer(o, false); if (!on) return; if (end) { if (n > 0) take(out, n); return } }
            } finally { runCatching { codec.stop() }; codec.release() } }
    }
}
