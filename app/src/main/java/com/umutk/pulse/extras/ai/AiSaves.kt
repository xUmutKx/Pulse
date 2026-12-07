package com.umutk.pulse.extras.ai

import android.content.Context
import com.umutk.pulse.extras.notes.PulseSaves
import com.umutk.pulse.tr

/**
 * Pulse AI and the shared saves ([PulseSaves]: what CTS, the keyboard, Notes and Pulse AI saved). A question about the saves
 * ("ask about my saves", "kayıtlarımda ne var") gets the matching saves in with it, so the local model answers from them.
 * CTS and the keyboard can ask the same way with [ask].
 */
object AiSaves {
    private fun sp(c: Context) = c.getSharedPreferences("ai_chat", Context.MODE_PRIVATE)
    /** Pulse AI may read the saves (on by default). */
    fun on(c: Context) = sp(c).getBoolean("saves_on", true)
    fun setOn(c: Context, v: Boolean) { sp(c).edit().putBoolean("saves_on", v).apply() }

    private val ASK = Regex(
        "\\b(saves?|saved|bookmarks?|my notes|kayıt|kayıtlar|kayıtlarım|kaydettiklerim|kaydettiğim|kaydedilen|yer imi|yer imleri|notlarım)",
        RegexOption.IGNORE_CASE,
    )

    /** The question is about the saves. */
    fun wants(q: String) = ASK.containsMatchIn(q)

    private val STOP = setOf("the", "and", "what", "about", "my", "saves", "saved", "save", "bookmarks", "bookmark", "with", "from", "that", "this", "have", "did", "ask",
        "bir", "ve", "ne", "neler", "hakkında", "kayıt", "kayıtlar", "kayıtlarım", "kaydettiğim", "kaydettiklerim", "için", "ile", "var", "mı", "mi")

    /**
     * The saves that fit [q] (most shared words first, then the newest), as a short list for the model, at most [maxChars].
     * Empty when nothing is saved.
     */
    fun context(c: Context, q: String, maxChars: Int = 3000): String {
        val all = PulseSaves.all(c)
        if (all.isEmpty()) return ""
        val words = q.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 && it !in STOP }.toSet()
        fun score(s: PulseSaves.PulseSave): Int {
            val hay = (s.text + " " + s.url.orEmpty()).lowercase()
            return words.count { hay.contains(it) }
        }
        val picked = if (words.isEmpty()) all else all.sortedWith(compareByDescending<PulseSaves.PulseSave> { score(it) }.thenByDescending { it.time })
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val sb = StringBuilder()
        for (s in picked) {
            val line = "- [" + fmt.format(java.util.Date(s.time)) + ", " + s.source + "] " + s.text.replace('\n', ' ').take(400) + (s.url?.let { " <$it>" } ?: "")
            if (sb.length + line.length > maxChars) break
            sb.append(line).append('\n')
        }
        return sb.toString().trimEnd()
    }

    /** [q] with the saves put in front of it, when Pulse AI may read them and the question is about them; else [q] as it is. */
    fun withSaves(c: Context, q: String, force: Boolean = false): String {
        if (!on(c) || !(force || wants(q))) return q
        val ctx = context(c, q)
        val head = tr("My saved items (bookmarks and notes from Pulse):", "Kaydettiklerim (Pulse'taki yer imleri ve notlar):")
        return if (ctx.isEmpty()) q + "\n\n(" + tr("Nothing is saved yet.", "Henüz kayıt yok.") + ")" else "$head\n$ctx\n\n$q"
    }

    /** One answer about the saves in a fresh conversation (for CTS, the keyboard and the notes); null without a model. */
    suspend fun ask(c: Context, question: String, max: Int = 600): String? =
        AiEngine.once(c, systemPrompt(c) + "\n" + tr("Answer from the user's saved items when they are given.", "Verildiğinde kullanıcının kayıtlarından yanıt ver."),
            withSaves(c, question, force = true), max)

    /** Keeps a Pulse AI answer in the shared saves. */
    fun keep(c: Context, text: String) = PulseSaves.add(c, text, "ai")
}
