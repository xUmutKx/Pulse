package com.umutk.pulse.extras.video

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager
import com.umutk.pulse.tr

internal fun lowMemNames() = listOf(tr("Auto", "Otomatik"), tr("On", "Açık"), tr("Off", "Kapalı"))

/** True when the player should use its small buffer and small pictures: chosen in the settings, or (Auto) a phone with about 3 GB of memory or less. */
internal fun smallPhone(ctx: Context, p: VideoPrefs): Boolean = when (p.lowMemMode) {
    1 -> true
    2 -> false
    else -> runCatching {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        am.isLowRamDevice || mi.totalMem < 3_300L * 1024 * 1024
    }.getOrDefault(false)
}

/** True while the player should save work: the option is on and the phone saves battery or is getting hot. */
internal fun ecoNow(ctx: Context, p: VideoPrefs): Boolean = p.ecoOn && runCatching {
    val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
    pm.isPowerSaveMode || (android.os.Build.VERSION.SDK_INT >= 29 && pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE)
}.getOrDefault(false)
