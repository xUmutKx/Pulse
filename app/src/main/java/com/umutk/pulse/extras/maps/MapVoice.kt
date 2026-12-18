package com.umutk.pulse.extras.maps

/**
 * What the navigation says out loud: the banner's words cut to what is needed on the move. "16:23 · Bus 32 towards 32/Dr. Sadık
 * Ahmet Yurdu-NKÜ; 4 stops, get off at NKÜ 2 (16:33)" is said as "Bus 32, 4 stops, get off at NKÜ 2": no clock times, no line's
 * end stop, nothing in brackets, long stop names cut to their first words, and never more than about a dozen words.
 */
object MapVoice {
    private const val MAX_WORDS = 13

    fun short(text: String): String {
        var t = text.trim()
        // a clock time at the start ("16:23 · ", "~16:23 · ")
        t = t.replace(Regex("^~?\\d{1,2}:\\d{2}\\s*·\\s*"), "")
        // anything in brackets: times, the line's full name, the direction
        t = t.replace(Regex("\\s*\\([^)]*\\)"), "")
        // "towards <end stop>;" and "(… yönü);" go: the line number says enough
        t = t.replace(Regex("\\s+towards\\s+[^;,]*([;,])", RegexOption.IGNORE_CASE), "$1")
        t = t.replace(Regex("\\s+[^;,]*\\s+yönü(nde)?([;,])", RegexOption.IGNORE_CASE), "$2")
        t = t.replace(";", ",")
        // stop names cut to their first two words ("Tekirdağ Namık Kemal Üniversitesi Veteriner Fakültesi" → "Tekirdağ Namık")
        t = t.replace(Regex("(get off at|to|at)\\s+([^,]+)", RegexOption.IGNORE_CASE)) { m -> m.groupValues[1] + " " + firstWords(m.groupValues[2], 3) }
        t = t.replace(Regex("([^,]+?)\\s+(durağında in|durağına|'de in|'da in)", RegexOption.IGNORE_CASE)) { m ->
            val lead = m.groupValues[1]; val head = lead.substringBeforeLast(", ", ""); val name = lead.substringAfterLast(", ")
            (if (head.isNotEmpty()) "$head, " else "") + firstWords(name, 3) + " " + m.groupValues[2]
        }
        t = t.replace(Regex("\\s{2,}"), " ").replace(Regex("\\s+,"), ",").trim().trimEnd(',', ';')
        val words = t.split(' ')
        return if (words.size <= MAX_WORDS) t else words.take(MAX_WORDS).joinToString(" ").trimEnd(',', ';')
    }

    private fun firstWords(s: String, n: Int): String {
        val w = s.trim().split(Regex("\\s+"))
        return if (w.size <= n) s.trim() else w.take(n).joinToString(" ")
    }
}
