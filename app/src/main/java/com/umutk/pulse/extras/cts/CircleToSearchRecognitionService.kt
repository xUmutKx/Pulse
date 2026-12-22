/*
 *
 *  * Copyright (C) 2025 AKS-Labs (original author)
 *  *
 *  * This program is free software: you can redistribute it and/or modify
 *  * it under the terms of the GNU General Public License as published by
 *  * the Free Software Foundation, either version 3 of the License, or
 *  * (at your option) any later version.
 *  *
 *  * This program is distributed in the hope that it will be useful,
 *  * but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  * GNU General Public License for more details.
 *  *
 *  * You should have received a copy of the GNU General Public License
 *  * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 */

package com.umutk.pulse.extras.cts

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.SpeechRecognizer
import com.umutk.pulse.extras.keyboard.SpeechEngines
import com.umutk.pulse.extras.keyboard.SpeechRun

/**
 * An assistant has to name a recognition service, and Android then makes it the phone's default one. This one used to answer nothing, so voice typing
 * stayed empty in every app that uses the default while Pulse was the assistant: it now hands the request to a real engine of the phone and passes the answer back.
 */
class CircleToSearchRecognitionService : RecognitionService() {
    private val main = Handler(Looper.getMainLooper())
    private var run: SpeechRun? = null
    private var turn = 0

    override fun onStartListening(intent: Intent?, callback: Callback?) {
        val cb = callback ?: return
        run?.cancel(); run = null
        val me = ++turn; val ask = Intent(intent ?: Intent())
        Thread {
            val engines = SpeechEngines.order(this)
            main.post {
                if (me != turn) return@post
                fun tell(f: () -> Unit) { runCatching(f) }
                run = SpeechRun(this, engines, ask, object : RecognitionListener {
                    override fun onReadyForSpeech(p: Bundle?) = tell { cb.readyForSpeech(p ?: Bundle()) }
                    override fun onBeginningOfSpeech() = tell { cb.beginningOfSpeech() }
                    override fun onRmsChanged(v: Float) = tell { cb.rmsChanged(v) }
                    override fun onBufferReceived(b: ByteArray?) = tell { if (b != null) cb.bufferReceived(b) }
                    override fun onEndOfSpeech() = tell { cb.endOfSpeech() }
                    override fun onError(e: Int) = tell { run = null; cb.error(e) }
                    override fun onResults(b: Bundle?) = tell { run = null; cb.results(b ?: Bundle()) }
                    override fun onPartialResults(b: Bundle?) = tell { cb.partialResults(b ?: Bundle()) }
                    override fun onEvent(t: Int, b: Bundle?) {}
                }).also { it.start() }
            }
        }.start()
    }

    override fun onStopListening(callback: Callback?) { run?.stop() ?: runCatching { turn++; callback?.error(SpeechRecognizer.ERROR_NO_MATCH) } }

    override fun onCancel(callback: Callback?) { turn++; run?.cancel(); run = null }

    override fun onDestroy() { turn++; run?.cancel(); run = null; super.onDestroy() }
}
