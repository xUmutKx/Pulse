package com.umutk.pulse.extras.island

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.umutk.pulse.Cfg
import com.umutk.pulse.LookHost
import com.umutk.pulse.PButton
import com.umutk.pulse.PField
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr

/**
 * The quick reply of an island notification: a small dialog in the current look with one field,
 * the text goes back to the app through the notification's own RemoteInput (as the shade's reply does).
 * Idea from Expressive Cutout by Evan Koehler (GPL-3.0), written again for Pulse.
 */
class IslandReplyActivity : ComponentActivity() {
    companion object {
        /** the reply actions handed over by the island, by a short id (an Action can't ride in an Intent extra) */
        val pending = HashMap<String, Notification.Action>()
        const val EXTRA = "id"
        const val EXTRA_TITLE = "title"
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Cfg.load(this)
        val id = intent.getStringExtra(EXTRA).orEmpty()
        val act = pending[id]
        if (act == null) { finish(); return }
        val who = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        setContent {
            LookHost(transparent = true) { _ ->
                var text by remember { mutableStateOf("") }
                val send = {
                    if (text.isNotBlank() && send(act, text)) { pending.remove(id); finish() }
                }
                WinAlert(
                    onDismissRequest = { finish() },
                    title = { Text(who.ifBlank { act.title?.toString().orEmpty() }) },
                    text = { PField(text, { text = it }, tr("Reply", "Yanıtla"), icon = "chat", onDone = { send() }) },
                    confirmButton = { PButton(tr("Send", "Gönder")) { send() } },
                    dismissButton = { Row { PButton(tr("Cancel", "İptal")) { finish() }; Spacer(Modifier.width(4.dp)) } },
                    iconKey = "chat",
                )
            }
        }
    }

    private fun send(act: Notification.Action, text: String): Boolean {
        val inputs = act.remoteInputs ?: return false
        val fill = Intent()
        val res = Bundle()
        inputs.forEach { res.putCharSequence(it.resultKey, text) }
        RemoteInput.addResultsToIntent(inputs, fill, res)
        return try { act.actionIntent.send(this, 0, fill); true } catch (e: Exception) {
            Toast.makeText(this, tr("Couldn't send", "Gönderilemedi"), Toast.LENGTH_SHORT).show(); false
        }
    }
}
