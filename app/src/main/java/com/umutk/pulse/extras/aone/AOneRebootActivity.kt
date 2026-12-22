package com.umutk.pulse.extras.aone

import android.app.Activity
import android.os.Bundle
import kotlin.concurrent.thread

/** The extra buttons of the power menu. Guarded by the REBOOT permission in the manifest: only the system (SystemUI) can open it. */
class AOneRebootActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val cmd = when (intent.action) {
            "restart_recovery" -> "reboot recovery"
            "restart_download" -> "reboot download"
            "soft_reboot" -> "setprop ctl.restart zygote"
            else -> null
        }
        if (cmd != null) thread { Root.execBlocking(cmd) }
        finish()
    }
}
