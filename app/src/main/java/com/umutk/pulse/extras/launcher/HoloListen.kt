package com.umutk.pulse.extras.launcher

import android.app.Activity
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.umutk.pulse.QuietChannel
import com.umutk.pulse.tr
import java.util.Locale

/** The voice helper from anywhere: a quiet notification that stays, and a tap on it listens over whatever app is in front. */
internal object HoloNote {
    private const val ID = 0x4010
    private const val CHANNEL = "pulse_helper"

    fun show(c: Context, on: Boolean) {
        val nm = NotificationManagerCompat.from(c)
        if (!on) { nm.cancel(ID); return }
        runCatching {
            c.getSystemService(NotificationManager::class.java).createNotificationChannel(QuietChannel(CHANNEL, tr("Voice helper", "Sesli yardımcı"), NotificationManager.IMPORTANCE_LOW))
            val ask = PendingIntent.getActivity(c, ID, Intent(c, HoloListenActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            nm.notify(ID, NotificationCompat.Builder(c, CHANNEL).setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle(tr("Voice helper", "Sesli yardımcı"))
                .setContentIntent(ask).setOngoing(true).setSilent(true).build())
        }
    }
}

class HoloListenActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val ask = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, tr("Hello, how can I help?", "Merhaba, nasıl yardım edeyim?"))
        @Suppress("DEPRECATION")
        runCatching { startActivityForResult(ask, 1) }.onFailure { tell(tr("No speech service on this phone", "Bu telefonda konuşma tanıma yok")); finish() }
    }

    private fun tell(text: String) = Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).show()

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val said = if (resultCode == RESULT_OK) data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() else null
        if (said != null) {
            val apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { it.loadLabel(packageManager).toString() to it.activityInfo }
            val hit = Holo.pick(said, apps) { it.first }
            if (hit == null) tell(tr("I could not find that app", "O uygulamayı bulamadım"))
            else runCatching { startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(hit.second.packageName, hit.second.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        finish()
    }
}
