package com.umutk.pulse.extras.camera

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.view.Surface

/**
 * Turns pictures into an H.264 video, one picture at a time (the astro time-lapse: every long exposure becomes a frame).
 * Pictures are drawn on the encoder's own surface, so no colour conversion runs on the phone's processor.
 */
class FrameVideo(private val out: CameraStore.VideoOut, val w: Int, val h: Int, private val fps: Int = 30) {
    private val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    private val surface: Surface
    private val muxer = if (out.fd != null) MediaMuxer(out.fd, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4) else MediaMuxer(out.path!!, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    private var track = -1
    private var frames = 0L
    private var outN = 0L
    private val info = MediaCodec.BufferInfo()

    init {
        val f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, w * h * 6); setInteger(MediaFormat.KEY_FRAME_RATE, fps); setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        codec.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        surface = codec.createInputSurface()
        codec.start()
    }

    /** Adds [b] as the next frame, fitted inside the video with black bars. */
    fun add(b: Bitmap) {
        val c = surface.lockCanvas(null)
        try {
            c.drawColor(Color.BLACK)
            val s = minOf(w.toFloat() / b.width, h.toFloat() / b.height)
            val dw = (b.width * s).toInt(); val dh = (b.height * s).toInt()
            c.drawBitmap(b, null, Rect((w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2), null)
        } finally { surface.unlockCanvasAndPost(c) }
        frames++
        drain(false)
    }

    private fun drain(end: Boolean) {
        while (true) {
            val i = codec.dequeueOutputBuffer(info, if (end) 10_000 else 0)
            if (i == MediaCodec.INFO_TRY_AGAIN_LATER) { if (!end) return else continue }
            if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { track = muxer.addTrack(codec.outputFormat); muxer.start(); continue }
            if (i < 0) continue
            val buf = codec.getOutputBuffer(i)!!
            if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
            if (info.size > 0 && track >= 0) {
                info.presentationTimeUs = (outN++ * 1_000_000L) / fps
                muxer.writeSampleData(track, buf, info)
            }
            codec.releaseOutputBuffer(i, false)
            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
        }
    }

    /** Ends the video; [ok] false throws it away. */
    fun finish(ok: Boolean) {
        runCatching { codec.signalEndOfInputStream(); drain(true) }
        runCatching { codec.stop() }; codec.release(); surface.release()
        runCatching { if (track >= 0) muxer.stop() }; runCatching { muxer.release() }
        out.close(ok && frames > 0 && track >= 0)
    }
}
