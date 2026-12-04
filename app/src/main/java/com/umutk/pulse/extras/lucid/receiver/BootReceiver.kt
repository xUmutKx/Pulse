package com.umutk.pulse.extras.lucid.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.umutk.pulse.extras.lucid.AlarmApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {

            Log.d("BootReceiver", "${intent.action}: rescheduling alarms in the background.")

            // nothing on the main thread: the database (and the app object that opens it) is reached on the IO thread, and the broadcast ends when that is done
            val pending = goAsync()
            val appCtx = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repository = AlarmApplication.of(appCtx).repository
                    val activeAlarms = repository.getActiveAlarmsSync()
                    for (alarm in activeAlarms) {
                        runCatching { AlarmScheduler.scheduleAlarm(appCtx, alarm) }
                            .onFailure { e -> Log.e("BootReceiver", "Unable to reschedule alarm ${alarm.id}", e) }
                    }
                } catch (e: Exception) {
                    Log.e("BootReceiver", "Rescheduling failed", e)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
