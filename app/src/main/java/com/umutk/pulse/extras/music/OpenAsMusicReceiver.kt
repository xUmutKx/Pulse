package com.umutk.pulse.extras.music

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * "Open as Music" from a video of YTXTube (which runs in its own process): the song is played in Pulse's music player, as one of YouTube Music's (its audio stream, its
 * own queue, notification and look). The video's id, title, channel and picture come in the broadcast.
 */
class OpenAsMusicReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val id = i.getStringExtra("id") ?: return
        val hit = OnlineMusic.Hit(i.getStringExtra("title").orEmpty(), i.getStringExtra("channel").orEmpty().replace(" - Topic", "", true).trim(), i.getStringExtra("thumb"), "yt", id)
        // written into the music player's online history at once, whether or not the song starts
        runCatching { OnlineHistory.record(ctx.applicationContext, id, hit.title, hit.artist, hit.thumb) }
        // it is started in the music player's own scope: tied to this broadcast, a slow line ran out of the broadcast's time and the song never came.
        // the broadcast itself is let go after a few seconds at the latest (the music page is on the screen by then and keeps the process alive)
        val pending = goAsync()
        var done = false
        fun finish() { if (!done) { done = true; runCatching { pending.finish() } } }
        // held "Music player" in YTXTube: the song joins the queue (after the playing one, or at the end) and nothing that plays stops
        when (i.getStringExtra("mode")) {
            "next", "queue" -> {
                OnlineMusic.enqueue(ctx.applicationContext, hit, next = i.getStringExtra("mode") == "next") { ok ->
                    if (!ok) android.widget.Toast.makeText(ctx.applicationContext, com.umutk.pulse.tr("Could not open the song", "Şarkı açılamadı"), android.widget.Toast.LENGTH_SHORT).show()
                    finish()
                }
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ finish() }, 9_000)
                return
            }
        }
        OnlineMusic.start(ctx.applicationContext, listOf(hit), 0, ready = i.getStringExtra("audio")?.takeIf { it.startsWith("http") }, fromMs = i.getIntExtra("at", 0), begun = { finish() })
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ finish() }, 7_000)
    }

    companion object {
        const val ACTION = "com.umutk.pulse.OPEN_AS_MUSIC"
    }
}
