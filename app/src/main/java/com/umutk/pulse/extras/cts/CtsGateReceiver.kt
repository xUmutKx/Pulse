package com.umutk.pulse.extras.cts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * The launcher runs in its own process, where Shizuku gives no binder (its provider lives in the main process): the hold-to-search settings are
 * switched off and back by the main process, which the launcher asks with this broadcast.
 */
class CtsGateReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val r = goAsync()
        Thread {
            runCatching {
                if (i.getBooleanExtra(EXTRA_BLOCK, false)) com.umutk.pulse.extras.keyboard.CtsGuard.block(c.applicationContext)
                else com.umutk.pulse.extras.keyboard.CtsGuard.restore(c.applicationContext)
                Thread.sleep(1500)
            }
            r.finish()
        }.start()
    }
    companion object { const val EXTRA_BLOCK = "block" }
}
