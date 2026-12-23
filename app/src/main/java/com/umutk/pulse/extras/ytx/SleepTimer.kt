package com.umutk.pulse.extras.ytx

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.umutk.pulse.tr

/**
 * Stops the video after a time or at the end of the one playing. It lives beside the player in the playback service (the same process as the window),
 * so it also works with the window closed. Main thread only.
 */
object SleepTimer {
    /** When it stops (elapsedRealtime), 0 = no timed stop. */
    var endAt by mutableLongStateOf(0L)
        private set
    var atVideoEnd by mutableStateOf(false)
        private set
    /** The timer has just stopped the player at the end of a video: the next one is not started by itself. */
    private var holdNext = false
    private val main = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private val fire = Runnable { endAt = 0L; player?.pause() }

    private val listener = object : Player.Listener {
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (atVideoEnd && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) finish()
            else if (playWhenReady) holdNext = false
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (atVideoEnd && playbackState == Player.STATE_ENDED) finish()
        }
    }

    private fun finish() {
        holdNext = true
        atVideoEnd = false
        player?.pauseAtEndOfMediaItems = false
    }

    fun attach(p: ExoPlayer) { player = p; p.addListener(listener); p.pauseAtEndOfMediaItems = atVideoEnd }

    fun detach() { off(); player = null }

    fun start(minutes: Int) {
        off()
        endAt = SystemClock.elapsedRealtime() + minutes * 60_000L
        main.postDelayed(fire, minutes * 60_000L)
    }

    fun untilVideoEnd() {
        off()
        atVideoEnd = true
        player?.pauseAtEndOfMediaItems = true
    }

    fun off() {
        main.removeCallbacks(fire)
        endAt = 0L
        atVideoEnd = false
        holdNext = false
        player?.pauseAtEndOfMediaItems = false
    }

    /** True once after the timer stopped at a video's end. */
    fun takeHold(): Boolean = holdNext.also { holdNext = false }

    fun label(): String = when {
        atVideoEnd -> tr("End of video", "Video sonu")
        endAt > 0L -> "${((endAt - SystemClock.elapsedRealtime() + 59_999L) / 60_000L).coerceAtLeast(1L)} " + tr("min", "dk")
        else -> tr("Off", "Kapalı")
    }
}
