package com.umutk.pulse.extras.music

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Scrobbling: ListenBrainz (the person's user token), Last.fm (the person's own API key and secret, then one sign-in; only the
 * session key is kept) and the broadcast other scrobbler apps listen for. Nothing is sent until one of them is set up.
 */
object Scrobbler {
    class Listen(val artist: String, val title: String, val album: String, val at: Long, val durationSec: Long)

    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("music_scrobble", Context.MODE_PRIVATE)
    fun listenBrainzToken(c: Context) = sp(c).getString("lb", "").orEmpty()
    fun setListenBrainzToken(c: Context, v: String) = sp(c).edit().putString("lb", v.trim()).apply()
    fun lastKey(c: Context) = sp(c).getString("lfKey", "").orEmpty()
    private fun lastSecret(c: Context) = sp(c).getString("lfSecret", "").orEmpty()
    fun lastUser(c: Context) = sp(c).getString("lfUser", "").orEmpty()
    private fun lastSession(c: Context) = sp(c).getString("lfSk", "").orEmpty()
    fun lastSignOut(c: Context) = sp(c).edit().remove("lfSk").remove("lfUser").remove("lfKey").remove("lfSecret").apply()
    fun broadcast(c: Context) = sp(c).getBoolean("broadcast", false)
    fun setBroadcast(c: Context, v: Boolean) = sp(c).edit().putBoolean("broadcast", v).apply()
    private fun any(c: Context) = listenBrainzToken(c).isNotEmpty() || lastSession(c).isNotEmpty() || broadcast(c)

    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "scrobble").apply { isDaemon = true } }
    private val http by lazy { OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build() }
    private const val LASTFM = "https://ws.audioscrobbler.com/2.0/"

    /** Signs in to Last.fm (blocking). The password is used once and not kept. Returns null, or what went wrong. */
    fun lastSignIn(c: Context, key: String, secret: String, user: String, password: String): String? = runCatching {
        val r = lastCall(mapOf("method" to "auth.getMobileSession", "username" to user.trim(), "password" to password, "api_key" to key.trim()), secret.trim())
        val sk = r.optJSONObject("session")?.optString("key").orEmpty()
        if (sk.isEmpty()) r.optString("message").ifEmpty { "Last.fm" }
        else {
            sp(c).edit().putString("lfKey", key.trim()).putString("lfSecret", secret.trim()).putString("lfUser", user.trim()).putString("lfSk", sk).apply()
            null
        }
    }.getOrElse { it.message ?: it.javaClass.simpleName }

    private fun lastCall(params: Map<String, String>, secret: String): JSONObject {
        val sig = params.toSortedMap().entries.joinToString("") { it.key + it.value } + secret
        val md5 = java.security.MessageDigest.getInstance("MD5").digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        val body = FormBody.Builder()
        params.forEach { (k, v) -> body.add(k, v) }
        body.add("api_sig", md5).add("format", "json")
        return http.newCall(Request.Builder().url(LASTFM).post(body.build()).build()).execute().use { JSONObject(it.body!!.string()) }
    }

    private fun sendListenBrainz(c: Context, type: String, l: Listen): Boolean {
        val meta = JSONObject().put("artist_name", l.artist).put("track_name", l.title)
        if (l.album.isNotBlank()) meta.put("release_name", l.album)
        meta.put("additional_info", JSONObject().put("media_player", "Pulse").put("submission_client", "Pulse"))
        val listen = JSONObject().put("track_metadata", meta)
        if (type != "playing_now") listen.put("listened_at", l.at)
        val body = JSONObject().put("listen_type", type).put("payload", JSONArray().put(listen)).toString()
        val req = Request.Builder().url("https://api.listenbrainz.org/1/submit-listens")
            .header("Authorization", "Token " + listenBrainzToken(c)).post(body.toRequestBody("application/json".toMediaType())).build()
        // a refused listen (400) would be refused forever: it is not kept
        return http.newCall(req).execute().use { it.isSuccessful || it.code == 400 }
    }

    private fun sendLast(c: Context, method: String, l: Listen): Boolean {
        val p = hashMapOf("method" to method, "artist" to l.artist, "track" to l.title, "api_key" to lastKey(c), "sk" to lastSession(c))
        if (l.album.isNotBlank()) p["album"] = l.album
        if (l.durationSec > 0) p["duration"] = l.durationSec.toString()
        if (method == "track.scrobble") p["timestamp"] = l.at.toString()
        val error = lastCall(p, lastSecret(c)).optInt("error")
        // 11, 16 and 29 are "try again later"
        return error !in listOf(11, 16, 29)
    }

    // listens that could not be sent wait in a file and go with the next one
    private fun waitingFile(c: Context) = File(c.filesDir, "scrobble_waiting.tsv")
    private fun line(service: String, l: Listen) = listOf(service, l.artist, l.title, l.album, l.at, l.durationSec).joinToString("\t") { it.toString().replace('\t', ' ').replace('\n', ' ') }

    private fun submit(c: Context, l: Listen) {
        val lines = runCatching { waitingFile(c).readLines() }.getOrDefault(emptyList()).toMutableList()
        if (listenBrainzToken(c).isNotEmpty()) lines += line("lb", l)
        if (lastSession(c).isNotEmpty()) lines += line("lf", l)
        val left = ArrayList<String>()
        var offline = false
        for (row in lines.takeLast(400)) {
            val f = row.split('\t')
            if (f.size < 6) continue
            val x = Listen(f[1], f[2], f[3], f[4].toLongOrNull() ?: continue, f[5].toLongOrNull() ?: 0)
            val on = if (f[0] == "lb") listenBrainzToken(c).isNotEmpty() else lastSession(c).isNotEmpty()
            if (!on) continue
            val ok = !offline && runCatching { if (f[0] == "lb") sendListenBrainz(c, "single", x) else sendLast(c, "track.scrobble", x) }.getOrElse { offline = true; false }
            if (!ok) left += row
        }
        runCatching { if (left.isEmpty()) waitingFile(c).delete() else waitingFile(c).writeText(left.joinToString("\n")) }
    }

    private fun announce(c: Context, l: Listen, playing: Boolean) {
        if (!broadcast(c)) return
        // Simple Last.fm Scrobbler's intent and the old music app's, which most scrobblers read
        c.sendBroadcast(Intent("com.adam.aslfms.notify.playstatechanged").putExtra("app-name", "Pulse").putExtra("app-package", c.packageName)
            .putExtra("state", if (playing) 0 else 2).putExtra("artist", l.artist).putExtra("track", l.title).putExtra("album", l.album).putExtra("duration", l.durationSec.toInt()))
        c.sendBroadcast(Intent(if (playing) "com.android.music.metachanged" else "com.android.music.playstatechanged")
            .putExtra("artist", l.artist).putExtra("track", l.title).putExtra("album", l.album).putExtra("duration", l.durationSec * 1000).putExtra("playing", playing))
    }

    /** Follows the player: "now playing" at the start, a scrobble after half the song or four minutes. */
    fun listener(context: Context, player: Player): Player.Listener = object : Player.Listener {
        private val c = context.applicationContext
        private var current: Listen? = null
        private var heard = 0L
        private var since = 0L
        private val handler = android.os.Handler(android.os.Looper.getMainLooper())
        private val start = Runnable { begin() }

        private fun tally() {
            if (since > 0) heard += SystemClock.elapsedRealtime() - since
            since = if (player.isPlaying) SystemClock.elapsedRealtime() else 0L
        }

        private fun finish() {
            tally()
            val l = current ?: return
            current = null
            val enough = minOf(240_000L, if (l.durationSec > 0) l.durationSec * 500 else 240_000L)
            if ((l.durationSec == 0L || l.durationSec > 30) && heard >= enough) worker.execute { runCatching { submit(c, l) } }
        }

        private fun begin() {
            if (current != null || !any(c)) return
            val item = player.currentMediaItem ?: return
            val m = item.mediaMetadata
            var title = m.extras?.getString(com.umutk.pulse.extras.music.notif.NotifArt.KEY_TITLE) ?: m.title?.toString()
                ?: item.mediaId.substringAfterLast('/').substringBeforeLast('.')
            var artist = m.artist?.toString().orEmpty()
            if ((artist.isBlank() || artist == "<unknown>") && " - " in title) { artist = title.substringBefore(" - "); title = title.substringAfter(" - ") }
            if (artist.isBlank() || artist == "<unknown>") return
            val d = player.duration.takeIf { it > 0 }?.div(1000) ?: 0L
            val l = Listen(artist, title, m.albumTitle?.toString().orEmpty(), System.currentTimeMillis() / 1000, d)
            current = l
            heard = 0; since = if (player.isPlaying) SystemClock.elapsedRealtime() else 0L
            announce(c, l, true)
            worker.execute {
                runCatching { if (listenBrainzToken(c).isNotEmpty()) sendListenBrainz(c, "playing_now", l) }
                runCatching { if (lastSession(c).isNotEmpty()) sendLast(c, "track.updateNowPlaying", l) }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            finish()
            // the length is known a moment after the song starts
            handler.removeCallbacks(start)
            if (player.isPlaying) handler.postDelayed(start, 2000L)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            tally()
            val l = current
            if (l == null) { handler.removeCallbacks(start); if (isPlaying) handler.postDelayed(start, 2000L) }
            else announce(c, l, isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) { if (playbackState == Player.STATE_ENDED) finish() }
    }
}
