package com.umutk.pulse.extras.launcher

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.umutk.pulse.R

/** The launcher's sound effects (played at the media volume, so they are heard when the ring and notification volumes are down): each Windows look plays its own start-up sound and its own menu click, the Linux looks share one set (res/raw/snd_*). */
object LauncherSounds {
    private var pool: SoundPool? = null
    private val clicks = HashMap<String, Int>()
    private var loadedFor = ""

    // "material", "amoled", "oneui" and "coloros" (the default launcher look among them) had no key at all, so the
    // launcher was silent on every phone that had not been switched to one of the Windows looks — the Win11 set
    // (Fluent, the most modern one already here) stands in until each of those gets sounds of its own
    private fun key(lookId: String) = when (lookId) {
        "win95" -> "95"; "xp" -> "xp"; "win7" -> "7"; "win11" -> "11"; "win10", "win10black", "winphone", "winphoneamoled" -> "10"
        "material", "amoled", "oneui", "coloros" -> "11"
        // the Linux looks (Kali, Debian, Ubuntu, Mint): a soft rising chime at sign-in and a quiet tick, as a desktop's sound theme plays them
        "kali", "debian", "ubuntu", "linuxmint" -> "lx"
        else -> ""
    }
    private fun startRes(k: String) = when (k) { "95" -> R.raw.snd_start_95; "xp" -> R.raw.snd_start_xp; "7" -> R.raw.snd_start_7; "10" -> R.raw.snd_start_10; "11" -> R.raw.snd_start_11; "lx" -> R.raw.snd_start_lx; else -> 0 }
    private fun clickRes(k: String) = when (k) { "95" -> R.raw.snd_click_95; "xp" -> R.raw.snd_click_xp; "7" -> R.raw.snd_click_7; "10" -> R.raw.snd_click_10; "11" -> R.raw.snd_click_11; "lx" -> R.raw.snd_click_lx; else -> 0 }
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

    /** The look's start-up sound, when the launcher's sounds are on. */
    fun startup(c: Context, lookId: String) {
        if (!LauncherPrefs.sounds) return
        play(c, lookId)
    }

    /** The look's start-up sound whatever the launcher's setting says: for the Pulse app's own opening (its option is off until it is switched on). */
    private var lastStart = 0L
    fun play(c: Context, lookId: String) {
        val res = startRes(key(lookId)).takeIf { it != 0 } ?: return
        // the same start-up sound is never played twice in a row (two screens asking at once, or a screen redrawn)
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastStart < 4000L) return
        lastStart = now
        runCatching {
            MediaPlayer().apply {
                setAudioAttributes(attrs)
                c.resources.openRawResourceFd(res).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                setOnCompletionListener { it.release() }
                prepare(); start()
            }
        }
    }

    /** Loads the look's click so [click] plays at once. */
    fun prepare(c: Context, lookId: String) {
        if (!LauncherPrefs.sounds || loadedFor == lookId) return
        loadedFor = lookId
        val res = clickRes(key(lookId)).takeIf { it != 0 } ?: return
        if (pool == null) pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attrs).build()
        clicks[lookId] = pool!!.load(c, res, 1)
    }

    /** Loads the look's click whatever the launcher's sound setting says (for screens that keep their own switch, like Game Hub's shelf). */
    fun preloadAlways(c: Context, lookId: String) {
        val res = clickRes(key(lookId)).takeIf { it != 0 } ?: return
        if (pool == null) pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attrs).build()
        clicks.getOrPut("always:$lookId") { pool!!.load(c, res, 1) }
    }

    /** The look's click, played whatever the launcher's sound setting says. */
    fun clickAlways(c: Context, lookId: String) {
        preloadAlways(c, lookId)
        clicks["always:$lookId"]?.let { pool?.play(it, 1f, 1f, 1, 0, 1f) }
    }

    /** The look's click when something opens. */
    fun click(lookId: String) {
        if (!LauncherPrefs.sounds) return
        clicks[lookId]?.let { pool?.play(it, 1f, 1f, 1, 0, 1f) }
    }
}
