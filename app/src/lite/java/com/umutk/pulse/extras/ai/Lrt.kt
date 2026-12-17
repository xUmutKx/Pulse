package com.umutk.pulse.extras.ai

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** The lite build has no LiteRT-LM: the same calls, none of them runs a model. */
object Lrt {
    const val available = false
    val loadedPath: String? = null
    val backend: String = ""
    val maxTokens: Int = 0
    val vision = false
    val audio = false
    fun order(pick: String): List<String> = emptyList()
    fun load(c: Context, path: String, pick: String, wantVision: Boolean, wantAudio: Boolean, tokens: Int): String? = "Not in this build"
    fun newChat(system: String, temperature: Double = 1.0, topK: Int = 64, topP: Double = .95): Boolean = false
    fun tokens(): Int = 0
    fun ask(text: String, pictures: List<ByteArray> = emptyList(), clips: List<ByteArray> = emptyList(), max: Int? = null): Flow<String> = emptyFlow()
    fun stop() {}
    fun close() {}
}
