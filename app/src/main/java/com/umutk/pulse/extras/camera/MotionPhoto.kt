package com.umutk.pulse.extras.camera

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.view.Surface
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer

/**
 * Motion photo: the camera keeps encoding the preview into a ring (the last few seconds), and a picture takes
 * the seconds before and after the shot (about 2.5 s and 1.5 s by default, like Samsung's own) as a video stored inside the JPEG
 * (Google's Motion Photo format, which Google Photos, Samsung Gallery and most galleries play).
 *
 * The ring always starts on a key frame and the encoder is asked for one every half second: before, the trimming could drop the
 * only key frame of the start, and the clip then began right at the shot (the "very short" motion photos in Samsung Gallery).
 */
class MotionRing(val w: Int, val h: Int, private val keepUs: Long = 6_000_000L) {
    private class Sample(val data: ByteArray, val pts: Long, val key: Boolean)
    private val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    val surface: Surface
    @Volatile private var format: MediaFormat? = null
    private val ring = ArrayDeque<Sample>()
    @Volatile private var running = true
    private val worker: Thread

    init {
        val f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, (w * h * 4).coerceIn(4_000_000, 10_000_000)); setInteger(MediaFormat.KEY_FRAME_RATE, 30); setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        codec.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        surface = codec.createInputSurface()
        codec.start()
        worker = Thread {
            val info = MediaCodec.BufferInfo()
            var lastSync = 0L
            while (running) {
                // a key frame every half second, whatever the encoder's own interval does with an uneven camera frame rate
                val now = System.currentTimeMillis()
                if (now - lastSync > 500) { lastSync = now; runCatching { codec.setParameters(android.os.Bundle().apply { putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME, 0) }) } }
                val i = runCatching { codec.dequeueOutputBuffer(info, 20_000) }.getOrDefault(MediaCodec.INFO_TRY_AGAIN_LATER)
                if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { format = codec.outputFormat; continue }
                if (i < 0) continue
                val b = codec.getOutputBuffer(i)
                if (b != null && info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                    val d = ByteArray(info.size); b.position(info.offset); b.get(d)
                    synchronized(ring) {
                        ring.addLast(Sample(d, info.presentationTimeUs, info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME != 0))
                        // keep [keepUs], and always start on a key frame: drop whole groups (a key frame and what follows it) only
                        while (ring.size > 2 && ring.last().pts - ring.first().pts > keepUs) {
                            val next = (1 until ring.size).firstOrNull { ring[it].key }
                            if (next != null) repeat(next) { ring.removeFirst() }
                            else if (ring.last().pts - ring.first().pts > keepUs * 2) ring.removeFirst()
                            else break
                        }
                    }
                }
                runCatching { codec.releaseOutputBuffer(i, false) }
            }
        }.apply { name = "pulse-motion"; start() }
    }

    /** Waits [afterMs], then writes the clip (from the key frame about [beforeUs] before the shot) to a file; returns it and the shot's time in it. */
    suspend fun clip(dir: File, orientation: Int, beforeUs: Long = 2_500_000L, afterMs: Long = 1_500L): Pair<File, Long>? {
        val shot = synchronized(ring) { ring.lastOrNull()?.pts } ?: return null
        delay(afterMs)
        val fmt = format ?: return null
        val list = synchronized(ring) { ring.toList() }
        val start = list.lastOrNull { it.key && it.pts <= shot - beforeUs } ?: list.firstOrNull { it.key } ?: return null
        val samples = list.filter { it.pts >= start.pts && it.pts <= shot + afterMs * 1000 }
        val f = File(dir, "motion_${System.nanoTime()}.mp4")
        return runCatching {
            val m = MediaMuxer(f.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            m.setOrientationHint(orientation)
            val t = m.addTrack(fmt); m.start()
            val info = MediaCodec.BufferInfo()
            samples.forEach { s ->
                info.set(0, s.data.size, s.pts - start.pts, if (s.key) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                m.writeSampleData(t, ByteBuffer.wrap(s.data), info)
            }
            m.stop(); m.release()
            f to (shot - start.pts)
        }.getOrNull()
    }

    fun release() {
        running = false
        runCatching { worker.join(300) }
        runCatching { codec.stop() }; runCatching { codec.release() }; runCatching { surface.release() }
    }

    companion object {
        /** A JPEG with the Motion Photo XMP put after its EXIF block, and the video appended. */
        fun pack(jpeg: ByteArray, mp4: ByteArray, shotUs: Long): ByteArray {
            val xmp = """<x:xmpmeta xmlns:x="adobe:ns:meta/"><rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">""" +
                """<rdf:Description rdf:about="" xmlns:GCamera="http://ns.google.com/photos/1.0/camera/" xmlns:Container="http://ns.google.com/photos/1.0/container/" """ +
                """xmlns:Item="http://ns.google.com/photos/1.0/container/item/" GCamera:MotionPhoto="1" GCamera:MotionPhotoVersion="1" GCamera:MotionPhotoPresentationTimestampUs="$shotUs">""" +
                """<Container:Directory><rdf:Seq><rdf:li rdf:parseType="Resource"><Container:Item Item:Mime="image/jpeg" Item:Semantic="Primary" Item:Length="0" Item:Padding="0"/></rdf:li>""" +
                """<rdf:li rdf:parseType="Resource"><Container:Item Item:Mime="video/mp4" Item:Semantic="MotionPhoto" Item:Length="${mp4.size}" Item:Padding="0"/></rdf:li>""" +
                """</rdf:Seq></Container:Directory></rdf:Description></rdf:RDF></x:xmpmeta>"""
            val ns = "http://ns.adobe.com/xap/1.0/\u0000".toByteArray(Charsets.ISO_8859_1)
            val body = xmp.toByteArray(Charsets.UTF_8)
            val len = 2 + ns.size + body.size
            val app1 = ByteArrayOutputStream().apply { write(0xFF); write(0xE1); write(len shr 8); write(len and 0xFF); write(ns); write(body) }.toByteArray()
            // after SOI and an EXIF APP1, if there is one
            var at = 2
            if (jpeg.size > 4 && jpeg[2] == 0xFF.toByte() && jpeg[3] == 0xE1.toByte()) at = 4 + ((jpeg[4].toInt() and 0xFF) shl 8 or (jpeg[5].toInt() and 0xFF))
            return ByteArrayOutputStream(jpeg.size + app1.size + mp4.size).apply {
                write(jpeg, 0, at); write(app1); write(jpeg, at, jpeg.size - at); write(mp4)
            }.toByteArray()
        }

        fun save(c: Context, jpeg: ByteArray, clip: Pair<File, Long>?) =
            if (clip == null) CameraStore.jpegBytes(c, jpeg, "")
            else CameraStore.save(c, "PULSE_${CameraStore.stamp()}.MP.jpg", "image/jpeg") { it.write(pack(jpeg, clip.first.readBytes(), clip.second)) }
                .also { clip.first.delete() }
    }
}
