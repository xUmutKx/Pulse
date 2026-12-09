package com.umutk.pulse.extras.cts

import android.content.Context
import java.io.File

/**
 * The Windows looks of Pulse's launcher (95, XP, 7, 10, 11) have a taskbar at the bottom: holding it must not start Circle to Search. While such a
 * launcher is on screen a mark is kept (a file: the launcher runs in its own process), the assistant session of Pulse's Circle to Search does nothing
 * for a hold, and with root or Shizuku the phone's own hold-to-search is switched off too (CtsGuard). Circle to Search is opened on purpose from the
 * taskbar's Cortana button ([open]).
 */
object LauncherCtsGate {
    val WINDOWS = setOf("win11", "win10", "win10black", "win7", "xp", "win95")
    /** In the session's arguments: opened on purpose (a button), not by a hold. */
    const val FORCE = "pulse_force"
    private fun mark(c: Context) = File(c.filesDir, "cts_launcher_gate")

    /** The launcher came to the front with [look]: a Windows look blocks the hold, any other look lets it be. */
    fun shown(c: Context, look: String) { if (look in WINDOWS) enter(c) else leave(c) }

    fun enter(c: Context) {
        runCatching { mark(c).writeText(System.currentTimeMillis().toString()) }
        ask(c, true)
    }

    fun leave(c: Context) {
        val had = mark(c).exists()
        runCatching { mark(c).delete() }
        if (had) ask(c, false)
    }

    /** The settings are changed in the main process (Shizuku answers only there); the launcher's own process only asks. */
    private fun ask(c: Context, block: Boolean) {
        val sent = runCatching { c.sendBroadcast(android.content.Intent(c, CtsGateReceiver::class.java).putExtra(CtsGateReceiver.EXTRA_BLOCK, block)) }.isSuccess
        if (!sent) { if (block) com.umutk.pulse.extras.keyboard.CtsGuard.block(c) else com.umutk.pulse.extras.keyboard.CtsGuard.restore(c) }
    }

    /** A Windows launcher is on screen (a mark older than half a day was left by a process that died: it no longer counts). */
    fun blocked(c: Context): Boolean = mark(c).let { it.exists() && System.currentTimeMillis() - it.lastModified() < 12 * 3600_000L }

    /** The Cortana button: Pulse's Circle to Search now, on purpose (also from the launcher's own process). */
    fun open(c: Context) {
        runCatching {
            c.startActivity(android.content.Intent(c, TileTriggerActivity::class.java).putExtra(TileTriggerActivity.EXTRA_TILE_MODE, "cts").putExtra(TileTriggerActivity.EXTRA_FAST, true)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
