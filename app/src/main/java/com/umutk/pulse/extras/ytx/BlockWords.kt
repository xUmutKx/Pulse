package com.umutk.pulse.extras.ytx

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/**
 * Videos whose title or channel name holds a blocked word are left out of the lists. A word matches from the start of a word (so "maç" also hides
 * "maçı" but not "amaç"); text without spaces (Chinese, Japanese, Thai) matches anywhere. Kept in one small file, which the new-video worker reads too.
 */
object BlockWords {
    private const val FILE = "ytx_blocked.txt"
    private const val OFF = "#off"

    class Rules(val on: Boolean, val words: List<String>) {
        private val patterns by lazy {
            words.mapNotNull { w ->
                val f = fold(w)
                if (f.isBlank()) return@mapNotNull null
                val spaced = f.first().code < 0x2E80 && f.first().isLetterOrDigit() && f.first().code !in 0x0E00..0x0E7F
                Regex((if (spaced) "(?<![\\p{L}\\p{Nd}])" else "") + Regex.escape(f))
            }
        }

        fun hides(v: VideoItem): Boolean {
            if (!on || patterns.isEmpty()) return false
            val title = fold(v.title)
            val channel = fold(v.channel)
            return patterns.any { it.containsMatchIn(title) || it.containsMatchIn(channel) }
        }
    }

    /** Lower case with the Turkish dotted and dotless i treated as one letter. */
    private fun fold(s: String) = s.replace('İ', 'i').lowercase().replace('ı', 'i').trim()

    fun read(context: Context): Rules = runCatching {
        val lines = File(context.filesDir, FILE).readLines()
        Rules(lines.firstOrNull() != OFF, lines.filter { it.isNotBlank() && it != OFF })
    }.getOrDefault(Rules(true, emptyList()))

    private var state by mutableStateOf<Rules?>(null)

    // asked from the feed's worker threads too
    @Volatile private var cached: Rules? = null
    private val rules: Rules
        get() = cached ?: runCatching { read(YTXTubeApplication.appContext) }.getOrDefault(Rules(true, emptyList())).also { cached = it }

    /** For the screens: recomposes when the list changes. */
    val current: Rules get() = state ?: rules

    fun hides(v: VideoItem): Boolean = rules.hides(v)

    fun update(on: Boolean, words: List<String>) {
        val clean = words.map { it.trim() }.filter { it.isNotEmpty() && it != OFF }.distinct()
        val next = Rules(on, clean)
        cached = next
        state = next
        runCatching { File(YTXTubeApplication.appContext.filesDir, FILE).writeText((if (on) clean else listOf(OFF) + clean).joinToString("\n")) }
        Taste.changed()
    }
}
