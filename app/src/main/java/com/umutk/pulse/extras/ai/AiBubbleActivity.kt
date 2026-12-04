package com.umutk.pulse.extras.ai

import android.os.Bundle
import com.umutk.pulse.AiLook
import com.umutk.pulse.ChatBubbles
import com.umutk.pulse.ExtraToolActivity
import com.umutk.pulse.showAsBubble

/**
 * One Pulse AI chat shown as a chat bubble above other apps (the chat id comes in the "aiChat" extra). The bubble's page is see-through
 * with a tint of the look's colour, and its close (X) at the top right ends the bubble (its notification goes with it).
 */
class AiBubbleActivity : ExtraToolActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isFinishing) return
        val chat = intent.getStringExtra("aiChat").orEmpty()
        showAsBubble(AiLook.get(this), closeOnTop = true, onClose = {
            if (chat.isNotEmpty()) ChatBubbles.dismiss(this, "ai_$chat")
            finish()
        }) { AiHub(onBack = { finish() }) }
    }
}
