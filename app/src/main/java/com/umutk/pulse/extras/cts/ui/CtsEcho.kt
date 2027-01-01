package com.umutk.pulse.extras.cts.ui

// An AI page sometimes shows the question it was sent (Pulse's own instruction and notes) where the answer should be. Those lines are never
// shown: every source's reply is compared with what was sent, and what only repeats it is taken out.

private val ECHO_MARKS = Regex("[*#>`_~|⟦⟧\"“”]+")
private val ECHO_SPACE = Regex("\\s+")
private val ECHO_SENTENCE = Regex("(?<=[.?!])\\s+|(?<=[;:])\\s+(?=\\p{Lu})")

private fun echoNorm(s: String) = s.replace(ECHO_MARKS, " ").replace(ECHO_SPACE, " ").trim().trimEnd('…', '.').lowercase()

/** [answer] without the lines and sentences that are only [prompt] said back. A short prompt (a plain search) takes nothing out. */
internal fun ctsDropEcho(answer: String, prompt: String): String {
    val sent = echoNorm(prompt)
    if (sent.length < 40 || answer.isBlank()) return answer
    val head = sent.take(48)
    fun echo(part: String): Boolean {
        val n = echoNorm(part)
        return (n.length >= 24 && sent.contains(n)) || n.contains(head)
    }
    return answer.split('\n').mapNotNull { line ->
        if (line.isBlank()) return@mapNotNull line
        if (echo(line)) return@mapNotNull null
        val parts = line.split(ECHO_SENTENCE)
        val kept = parts.filterNot { echo(it) }
        when {
            kept.size == parts.size -> line
            kept.isEmpty() -> null
            else -> kept.joinToString(" ")
        }
    }.joinToString("\n").trim()
}
