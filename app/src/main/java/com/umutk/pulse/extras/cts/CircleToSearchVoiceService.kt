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

import android.service.voice.VoiceInteractionService

/**
 * Main VoiceInteractionService
 * This makes the app appear in Android's assistant selection settings.
 * The actual assist handling is done by AssistSessionService.
 */
class CircleToSearchVoiceService : VoiceInteractionService() {

    companion object {
        /** Live instance while the system has this service ready as the active assistant. */
        var instance: CircleToSearchVoiceService? = null
            private set
    }

    override fun onCreate() {
        super.onCreate()
        android.util.Log.d("CircleToSearchVoiceService", "VoiceService onCreate")
    }

    override fun onReady() {
        super.onReady()
        instance = this
        android.util.Log.d("CircleToSearchVoiceService", "VoiceService Ready")
        // the system binds the assistant again after a force stop (which also switches off the accessibility service): it is put back at once, so a call comes here again
        val app = applicationContext
        kotlin.concurrent.thread(name = "cts-heal", isDaemon = true) { runCatching { CtsSystem.ensureHold(app, force = false) } }
    }

    override fun onShutdown() {
        super.onShutdown()
        android.util.Log.d("CircleToSearchVoiceService", "VoiceService Shutdown")
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}
