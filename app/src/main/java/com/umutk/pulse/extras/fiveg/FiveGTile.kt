package com.umutk.pulse.extras.fiveg

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.umutk.pulse.Shell
import com.umutk.pulse.subtitleCompat

/**
 * 5G on / off from the quick panel (the idea of libxzr's FivegTile): the allowed network types of the data SIM get the NR bit set or cleared, through the phone
 * service's own shell command (Android 12+), with root or Shizuku. Nothing else of the network setting is touched, and the tile reads the real state back.
 */
object FiveG {
    /** TelephonyManager.NETWORK_TYPE_BITMASK_NR (1 << (NETWORK_TYPE_NR - 1)). */
    private const val NR = 1L shl 19

    private fun slot(c: android.content.Context): Int = runCatching {
        val sub = android.telephony.SubscriptionManager.getDefaultDataSubscriptionId()
        if (android.os.Build.VERSION.SDK_INT >= 29) android.telephony.SubscriptionManager.getSlotIndex(sub).coerceAtLeast(0) else 0
    }.getOrDefault(0)

    private fun sh(cmd: String): String {
        val r = runCatching { Shell.runRoot(cmd) }.getOrDefault("")
        if (r.isNotBlank() && !r.contains("not found", true) && !r.contains("denied", true)) return r
        return runCatching { if (Shell.shizukuOk()) Shell.run(cmd) else "" }.getOrDefault("")
    }

    /** The allowed types now (null when the phone did not answer). The command prints the mask in binary on most builds, in decimal on a few. */
    fun read(c: android.content.Context): Long? {
        val out = sh("cmd phone get-allowed-network-types-for-users -s ${slot(c)}")
        val bin = Regex("\\b[01]{12,}\\b").find(out)?.value
        if (bin != null) return bin.toLongOrNull(2)
        return Regex("\\b\\d{3,}\\b").findAll(out).lastOrNull()?.value?.toLongOrNull()
    }

    fun isOn(c: android.content.Context): Boolean? = read(c)?.let { it and NR != 0L }

    /** Sets 5G on or off; true when the read-back agrees. */
    fun set(c: android.content.Context, on: Boolean): Boolean {
        val now = read(c) ?: return false
        val want = if (on) now or NR else now and NR.inv()
        if (want == now) return true
        sh("cmd phone set-allowed-network-types-for-users -s ${slot(c)} ${java.lang.Long.toBinaryString(want)}")
        return isOn(c) == on
    }
}

@androidx.annotation.RequiresApi(24)
class FiveGTile : TileService() {
    @Volatile private var busy = false

    override fun onStartListening() { refresh() }

    override fun onClick() {
        if (busy) return
        busy = true
        val t = qsTile
        t?.subtitleCompat = "…"; t?.updateTile()
        Thread {
            val now = FiveG.isOn(this)
            val ok = now != null && FiveG.set(this, !now)
            busy = false
            if (!ok) android.os.Handler(mainLooper).post { qsTile?.let { it.subtitleCompat = com.umutk.pulse.tr("Needs root or Shizuku", "Root veya Shizuku gerekli"); it.state = Tile.STATE_UNAVAILABLE; it.updateTile() } }
            else refresh()
        }.start()
    }

    private fun refresh() {
        Thread {
            val on = FiveG.isOn(this)
            android.os.Handler(mainLooper).post {
                val t = qsTile ?: return@post
                t.label = "5G"
                t.icon = Icon.createWithBitmap(glyph())
                t.state = when (on) { true -> Tile.STATE_ACTIVE; false -> Tile.STATE_INACTIVE; null -> Tile.STATE_INACTIVE }
                t.subtitleCompat = when (on) { true -> com.umutk.pulse.tr("On", "Açık"); false -> com.umutk.pulse.tr("Off", "Kapalı"); null -> "—" }
                t.updateTile()
            }
        }.start()
    }

    /** "5G" written in bold, white (the panel tints it). */
    private fun glyph(): Bitmap {
        val px = (24 * resources.displayMetrics.density).toInt().coerceAtLeast(48)
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER; textSize = px * .62f }
        Canvas(b).drawText("5G", px / 2f, px / 2f - (p.descent() + p.ascent()) / 2f, p)
        return b
    }
}
