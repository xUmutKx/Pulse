package com.umutk.pulse.extras.aone

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** After a boot: the back-tap / equaliser service when it is switched on, and the routines that have a time or start with the phone. Does nothing otherwise. */
class AOneBootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) return
        AOneCoreService.sync(c)
        RoutineStore.scheduleAll(c)
        RoutineStore.fire(c, "boot")
    }
}
