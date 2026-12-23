package com.umutk.pulse.extras.music

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** All music player options in one prefs file. Players read them through the engine ([MusicPlayerEngine.reloadSettings]). */
object MusicSettings {
    private fun sp(c: Context) = c.getSharedPreferences("music_settings", Context.MODE_PRIVATE)

    /** Look up album art on the internet for tracks that have none (on by default). */
    fun onlineCovers(c: Context) = sp(c).getBoolean("online_covers", false)
    fun setOnlineCovers(c: Context, on: Boolean) = sp(c).edit().putBoolean("online_covers", on).apply()
    /** Fills the artist, album, genre and year a song is missing from the internet (OnlineTags). */
    fun onlineTags(c: Context) = sp(c).getBoolean("online_tags", true)
    fun setOnlineTags(c: Context, on: Boolean) = sp(c).edit().putBoolean("online_tags", on).apply()

    /** Fade length at each track change in seconds, 0 = off. */
    fun crossfade(c: Context) = sp(c).getInt("xfade", 3)
    /** Play and pause fade the volume in and out (on by default). */
    fun softFade(c: Context) = sp(c).getBoolean("soft_fade", true)
    fun setSoftFade(c: Context, on: Boolean) = sp(c).edit().putBoolean("soft_fade", on).apply()
    fun setCrossfade(c: Context, s: Int) = sp(c).edit().putInt("xfade", s.coerceIn(0, 12)).apply()
    /** When the sleep timer runs out, the track that is playing is finished first (the player stops at its end). */
    fun sleepFinishTrack(c: Context) = sp(c).getBoolean("sleep_finish", false)
    fun setSleepFinishTrack(c: Context, on: Boolean) = sp(c).edit().putBoolean("sleep_finish", on).apply()

    /** 0 off, 1 track gain, 2 album gain. */
    fun replayGain(c: Context) = sp(c).getInt("rg", 0)
    fun setReplayGain(c: Context, m: Int) = sp(c).edit().putInt("rg", m).apply()

    /** Gain for files without ReplayGain tags, dB. */
    fun rgFallback(c: Context) = sp(c).getInt("rgfb", -6)
    fun setRgFallback(c: Context, db: Int) = sp(c).edit().putInt("rgfb", db.coerceIn(-15, 0)).apply()

    /** Pre-amp in dB, -12..12. */
    fun preamp(c: Context) = sp(c).getInt("preamp", 0)
    fun setPreamp(c: Context, db: Int) = sp(c).edit().putInt("preamp", db.coerceIn(-12, 12)).apply()

    /** The AI button of the lyrics: timed lyrics made on the phone by Pulse AI for a song that has none. */
    fun aiLyrics(c: Context) = sp(c).getBoolean("aiLyrics", true)
    /** YouTube Music and Spotify songs in the search, after the ones on the phone (off by default). */
    /** After a tapped online song: songs of the same kind (YouTube Music's radio of it, the same genre and mood) instead of the rest of the list it was tapped in. On by default. */
    fun similarNext(c: Context) = sp(c).getBoolean("similarNext3", true)
    fun setSimilarNext(c: Context, on: Boolean) = sp(c).edit().putBoolean("similarNext3", on).apply()
    /** Those similar songs come in a shuffled order (off: the order YouTube Music put them in). */
    /** Songs of one album in a row: disc and track order, no fade between them (shuffle off). */
    fun albumOrder(c: Context) = sp(c).getBoolean("albumOrder", true)
    fun setAlbumOrder(c: Context, on: Boolean) = sp(c).edit().putBoolean("albumOrder", on).apply()
    /** Long tracks go on where they were left. */
    fun rememberLong(c: Context) = sp(c).getBoolean("rememberLong", true)
    fun setRememberLong(c: Context, on: Boolean) = sp(c).edit().putBoolean("rememberLong", on).apply()
    /** A long file or video with chapters or a time list is shown as its songs. */
    fun splitLong(c: Context) = sp(c).getBoolean("splitLong", true)
    fun setSplitLong(c: Context, on: Boolean) = sp(c).edit().putBoolean("splitLong", on).apply()
    /** Audio offload while the screen is off and nothing changes the sound. */
    fun batteryPlayback(c: Context) = sp(c).getBoolean("offload", true)
    fun setBatteryPlayback(c: Context, on: Boolean) = sp(c).edit().putBoolean("offload", on).apply()
    /** The library shown in Android Auto and other media browsers. */
    fun carBrowse(c: Context) = sp(c).getBoolean("carBrowse", true)
    fun setCarBrowse(c: Context, on: Boolean) = sp(c).edit().putBoolean("carBrowse", on).apply()
    fun similarShuffle(c: Context) = sp(c).getBoolean("similarShuffle", false)
    fun setSimilarShuffle(c: Context, on: Boolean) = sp(c).edit().putBoolean("similarShuffle", on).apply()
    fun onlineSearch(c: Context) = sp(c).getBoolean("onlineSearch", false)
    fun setOnlineSearch(c: Context, on: Boolean) = sp(c).edit().putBoolean("onlineSearch", on).apply()
    fun setAiLyrics(c: Context, on: Boolean) = sp(c).edit().putBoolean("aiLyrics", on).apply()

    fun skipSilence(c: Context) = sp(c).getBoolean("skipSil", false)
    /** The wave seek bar shows the song's real waveform (analysed once per song in the background) instead of a pattern. Off by default. */
    fun realWave(c: Context) = sp(c).getBoolean("realWave", false)
    fun setRealWave(c: Context, on: Boolean) = sp(c).edit().putBoolean("realWave", on).apply()
    fun setSkipSilence(c: Context, on: Boolean) = sp(c).edit().putBoolean("skipSil", on).apply()

    /** Playback speed 0.5..2.0 and whether pitch follows. */
    fun speed(c: Context) = sp(c).getFloat("speed", 1f)
    fun setSpeed(c: Context, v: Float) = sp(c).edit().putFloat("speed", v.coerceIn(.5f, 2f)).apply()
    fun pitchFollows(c: Context) = sp(c).getBoolean("pitchFollow", false)
    fun setPitchFollows(c: Context, on: Boolean) = sp(c).edit().putBoolean("pitchFollow", on).apply()

    /** Shortest track kept in the library, seconds. */
    fun minSeconds(c: Context) = sp(c).getInt("minSec", 10)
    fun setMinSeconds(c: Context, s: Int) = sp(c).edit().putInt("minSec", s.coerceIn(0, 120)).apply()

    fun showHidden(c: Context) = sp(c).getBoolean("hidden", false)
    fun setShowHidden(c: Context, on: Boolean) = sp(c).edit().putBoolean("hidden", on).apply()

    /** Folders left out of the library (path prefixes). */
    fun excluded(c: Context): Set<String> = sp(c).getStringSet("excl", emptySet()) ?: emptySet()
    fun setExcluded(c: Context, s: Set<String>) = sp(c).edit().putStringSet("excl", s).apply()

    /** Cover in the notification and on the lock screen. */
    fun notificationArt(c: Context) = sp(c).getBoolean("notifArt", true)
    fun setNotificationArt(c: Context, on: Boolean) = sp(c).edit().putBoolean("notifArt", on).apply()
    /** A song with no cover anywhere (file, picked, online) gets one drawn by the app (CoverArt): on by default (moved on once for everyone). */
    fun autoCovers(c: Context): Boolean {
        val p = sp(c)
        if (!p.getBoolean("autoCovers_v2", false)) p.edit().putBoolean("autoCovers", true).putBoolean("autoCovers_v2", true).apply()
        return p.getBoolean("autoCovers", true)
    }
    fun setAutoCovers(c: Context, on: Boolean) = sp(c).edit().putBoolean("autoCovers", on).apply()
    /** Names are shown without what is in brackets ("(feat. X)", "[Remix]"); the files are not touched. */
    fun hideBrackets(c: Context) = sp(c).getBoolean("hideBrackets", true)
    fun setHideBrackets(c: Context, on: Boolean) = sp(c).edit().putBoolean("hideBrackets", on).apply()
    /** The album name next to the artist under the title on the now-playing page: off by default (artist only). */
    fun showAlbum(c: Context) = sp(c).getBoolean("showAlbum", false)
    fun setShowAlbum(c: Context, on: Boolean) = sp(c).edit().putBoolean("showAlbum", on).apply()
    /** Drawn covers may show people (a figure in smoke, on a stage, a concert); off: only graphics, patterns and instruments. On by default. */
    fun coverPeople(c: Context) = sp(c).getBoolean("coverPeople", true)
    fun setCoverPeople(c: Context, on: Boolean) = sp(c).edit().putBoolean("coverPeople", on).apply()

    /** Notification buttons in display order (ids from notif.NotifBtn); Android shows at most 5. */
    fun notificationButtonIds(c: Context): List<String> =
        sp(c).getString("notifBtn", null)?.split(',')?.filter { it.isNotBlank() } ?: com.umutk.pulse.extras.music.notif.NotifBtn.DEFAULT.map { it.id }
    fun setNotificationButtonIds(c: Context, ids: List<String>) = sp(c).edit().putString("notifBtn", ids.joinToString(",")).apply()

    /** Pause when headphones are unplugged. */
    fun pauseOnUnplug(c: Context) = sp(c).getBoolean("unplug", true)
    fun setPauseOnUnplug(c: Context, on: Boolean) = sp(c).edit().putBoolean("unplug", on).apply()

    fun resumeWired(c: Context) = sp(c).getBoolean("resumeWired", false)
    fun setResumeWired(c: Context, on: Boolean) = sp(c).edit().putBoolean("resumeWired", on).apply()

    fun pauseUsbDac(c: Context) = sp(c).getBoolean("pauseUsb", false)
    /** The song stops when the media volume is turned down to zero. */
    fun pauseAtZeroVolume(c: Context) = sp(c).getBoolean("pauseZero", false)
    fun setPauseAtZeroVolume(c: Context, v: Boolean) = sp(c).edit().putBoolean("pauseZero", v).apply()
    fun setPauseUsbDac(c: Context, on: Boolean) = sp(c).edit().putBoolean("pauseUsb", on).apply()

    /** The equalizer preset follows the genre of the song that plays. */
    fun autoEq(c: Context) = sp(c).getBoolean("autoEq", false)
    fun setAutoEq(c: Context, v: Boolean) = sp(c).edit().putBoolean("autoEq", v).apply()

    fun respondButtons(c: Context) = sp(c).getBoolean("buttons", true)
    fun setRespondButtons(c: Context, on: Boolean) = sp(c).edit().putBoolean("buttons", on).apply()

    fun audioFocus(c: Context) = sp(c).getBoolean("focus", true)
    fun setAudioFocus(c: Context, on: Boolean) = sp(c).edit().putBoolean("focus", on).apply()

    fun countStats(c: Context) = sp(c).getBoolean("stats", true)
    fun setCountStats(c: Context, on: Boolean) = sp(c).edit().putBoolean("stats", on).apply()

    /** Resume where playback stopped when the player opens. */
    fun resume(c: Context) = sp(c).getBoolean("resume", true)
    fun setResume(c: Context, on: Boolean) = sp(c).edit().putBoolean("resume", on).apply()

    /** The shuffle follows mood, energy and ratings (on) or is plain chance (off). */
    fun smartShuffle(c: Context) = sp(c).getBoolean("smartShuffle", true)
    fun setSmartShuffle(c: Context, on: Boolean) = sp(c).edit().putBoolean("smartShuffle", on).apply()
    /** 0 = follows the taste closely, 100 = nearly plain chance. */
    fun shuffleRandomness(c: Context) = sp(c).getInt("shuffleRandom", 35)
    fun setShuffleRandomness(c: Context, v: Int) = sp(c).edit().putInt("shuffleRandom", v.coerceIn(0, 100)).apply()

    fun keepScreenOn(c: Context) = sp(c).getBoolean("screenOn", true)
    fun setKeepScreenOn(c: Context, on: Boolean) = sp(c).edit().putBoolean("screenOn", on).apply()

    /** Poweramp: art as a full-width square. */
    /** Lyrics over the whole player page (cover, title and artist across the top) instead of only over the cover square. */
    fun lyricsFull(c: Context) = sp(c).getBoolean("lyricsFull", false)
    /** An online song's video behind the now-playing page (its canvas); on by default. */
    /** The library as a Spotify-style home (chips, quick tiles, shelves of covers). Off by default. */
    fun spotiLibrary(c: Context) = sp(c).getBoolean("spotiLibrary", false)
    fun setSpotiLibrary(c: Context, v: Boolean) = sp(c).edit().putBoolean("spotiLibrary", v).apply()
    /** YouTube Music (inside the player) in the Spotify look: quick tiles and shelves of covers. Off by default. */
    fun spotiOnline(c: Context) = sp(c).getBoolean("spotiOnline", false)
    fun setSpotiOnline(c: Context, v: Boolean) = sp(c).edit().putBoolean("spotiOnline", v).apply()
    /** The page behind the Spotify look: "gray" (Spotify's own), "black" or "blended" (the blurred cover). */
    // blended by default (the cover, blurred); "black" is smoked black, "spotify" the cover's own colour as Spotify fades it, "gray" Spotify's grey
    fun spotiTone(c: Context): String = sp(c).getString("spotiTone", "spotify")?.takeIf { it in listOf("gray", "black", "blended", "spotify") } ?: "spotify"
    fun setSpotiTone(c: Context, v: String) = sp(c).edit().putString("spotiTone", v).apply()
    /** Bumped when the canvas is turned on or off, so every player follows at once. */
    val canvasVer = androidx.compose.runtime.mutableIntStateOf(0)
    fun videoCanvas(c: Context) = canvasVer.intValue.let { sp(c).getBoolean("videoCanvas2", true) }
    fun setVideoCanvas(c: Context, v: Boolean) { sp(c).edit().putBoolean("videoCanvas2", v).apply(); canvasVer.intValue++ }
    fun setLyricsFull(c: Context, on: Boolean) = sp(c).edit().putBoolean("lyricsFull", on).apply()
    fun lyricsFont(c: Context) = sp(c).getInt("lyricsFont", 18)
    fun setLyricsFont(c: Context, v: Int) = sp(c).edit().putInt("lyricsFont", v.coerceIn(12, 30)).apply()
}

/**
 * One gain stage in the audio pipeline: pre-amp, ReplayGain, track fade and sleep fade multiplied together.
 * PCM 16-bit and float are handled; the result is clipped, never wrapped.
 */
object AudioGain {
    @Volatile var gain = 1f
    @Volatile var fade = 1f
    @Volatile var sleepFade = 1f
    val processor = Proc()

    class Proc : BaseAudioProcessor() {
        @Throws(UnhandledAudioFormatException::class)
        override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
            if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) throw UnhandledAudioFormatException(inputAudioFormat)
            return inputAudioFormat
        }

        override fun queueInput(inputBuffer: ByteBuffer) {
            val size = inputBuffer.remaining()
            if (size == 0) return
            val out = replaceOutputBuffer(size)
            val g = gain * fade * sleepFade
            val saved = inputBuffer.order()
            inputBuffer.order(ByteOrder.nativeOrder())
            if (g > .999f && g < 1.001f) out.put(inputBuffer)
            else if (inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT) {
                while (inputBuffer.remaining() >= 4) out.putFloat((inputBuffer.getFloat() * g).coerceIn(-1f, 1f))
            } else {
                while (inputBuffer.remaining() >= 2) out.putShort((inputBuffer.getShort() * g).toInt().coerceIn(-32768, 32767).toShort())
            }
            inputBuffer.order(saved)
            out.flip()
        }
    }
}
