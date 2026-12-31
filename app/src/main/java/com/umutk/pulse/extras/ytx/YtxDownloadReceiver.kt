package com.umutk.pulse.extras.ytx

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Runs in YTXTube's own process (":ytx"): a song download asked for by Pulse's music player is queued in YTXTube's downloader there,
 * so both share one download list (the music player's process had a second, separate list that the YTXTube process overwrote).
 */
class YtxDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getStringExtra("id") ?: return
        YTXTubeApplication.init(c)
        Downloads.init(c.applicationContext)
        val v = VideoItem(id = id, title = i.getStringExtra("title").orEmpty(), channel = i.getStringExtra("artist").orEmpty(), channelUrl = null,
            thumbnail = i.getStringExtra("thumb"), avatar = null, durationSec = i.getLongExtra("dur", 0L), views = -1, uploaded = null)
        Downloads.enqueueMusic(v, ask = false)
    }

    companion object {
        fun send(c: Context, id: String, title: String, artist: String, thumb: String?, dur: Long) {
            c.sendBroadcast(Intent(c, YtxDownloadReceiver::class.java).putExtra("id", id).putExtra("title", title).putExtra("artist", artist)
                .putExtra("thumb", thumb).putExtra("dur", dur))
        }
    }
}
