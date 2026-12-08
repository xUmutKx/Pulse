package com.umutk.pulse

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState

/**
 * Whether any sound is playing right now (so the volume keys stay the volume keys and do not open Pulse's panels):
 * the media stream of any app, any player Android lists as playing, a media session that says "playing" (seen through Pulse's
 * notification access), or a call / voice chat in progress.
 */
object MediaNow {
    private val listeners = listOf(
        "com.umutk.pulse.extras.notifhist.NotifHistListener", "com.umutk.pulse.extras.island.IslandListenerService", "com.umutk.pulse.extras.lyrics.LyricsListenerService",
    )

    fun playing(c: Context): Boolean = runCatching {
        val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (am.isMusicActive) return@runCatching true
        if (am.mode != AudioManager.MODE_NORMAL) return@runCatching true
        if (android.os.Build.VERSION.SDK_INT >= 26 && am.activePlaybackConfigurations.any { cfg ->
                // the player's state is public from Android 11 on; before it, a listed player counts as playing
                if (android.os.Build.VERSION.SDK_INT >= 30) runCatching { cfg.javaClass.getMethod("getPlayerState").invoke(cfg) == 2 }.getOrDefault(true) else true
            }) return@runCatching true
        val msm = c.getSystemService(MediaSessionManager::class.java) ?: return@runCatching false
        for (cls in listeners) {
            val list = runCatching { msm.getActiveSessions(ComponentName(c, cls)) }.getOrNull() ?: continue
            return@runCatching list.any { it.playbackState?.state == PlaybackState.STATE_PLAYING || it.playbackState?.state == PlaybackState.STATE_BUFFERING }
        }
        false
    }.getOrDefault(false)
}
