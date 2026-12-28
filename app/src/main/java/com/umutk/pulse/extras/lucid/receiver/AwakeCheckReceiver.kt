package com.umutk.pulse.extras.lucid.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.umutk.pulse.extras.lucid.service.AlarmAudioService

/** The awake check lives in [AlarmReceiver] now; this one passes on what an older version had already set. */
class AwakeCheckReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
        if (alarmId < 0) return
        val to = when (intent.action ?: ACTION_AWAKE_CHECK) {
            ACTION_AWAKE_CHECK -> AlarmReceiver.ACTION_AWAKE_STAGE1
            ACTION_MARK_AWAKE -> AlarmReceiver.ACTION_CONFIRM_AWAKE
            ACTION_AWAKE_EMERGENCY -> AlarmReceiver.ACTION_AWAKE_TIMEOUT
            else -> return
        }
        context.sendBroadcast(Intent(context, AlarmReceiver::class.java).apply {
            action = to
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        })
    }

    companion object {
        const val ACTION_AWAKE_CHECK = "com.umutk.pulse.extras.lucid.ACTION_AWAKE_CHECK"
        const val ACTION_MARK_AWAKE = "com.umutk.pulse.extras.lucid.ACTION_MARK_AWAKE"
        const val ACTION_AWAKE_EMERGENCY = "com.umutk.pulse.extras.lucid.ACTION_AWAKE_EMERGENCY"
        private const val EXTRA_ALARM_ID = "extra_alarm_id"

        fun startAwakeCheck(context: Context, alarmId: Int, minutesFromNow: Int) = AlarmAudioService.scheduleSingleAwakeCheck(context, alarmId, minutesFromNow)

        fun cancelAwakeCheck(context: Context, alarmId: Int) = AlarmAudioService.confirmAwake(context, alarmId)
    }
}
