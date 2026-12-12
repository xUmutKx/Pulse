package com.umutk.pulse.extras.keyboard

import java.util.Locale

/** The keyboard's offline text tidy (no model needed): case, spaces and the space around punctuation. */
object KbTidy {
    fun tidy(text: String, loc: Locale): String {
        var t = text.replace('\t', ' ')
        // one space between words, none at the end of a line
        t = t.lines().joinToString("\n") { it.replace(Regex(" {2,}"), " ").trimEnd() }
        // no space before , . ; : ! ? and one after them (not inside numbers like 3.5 or 1,000, nor in ... or links)
        t = t.replace(Regex(" +([,.;:!?])"), "$1")
        t = t.replace(Regex("([,;!?])(?=[\\p{L}])"), "$1 ")
        t = t.replace(Regex("(?<![.\\d/:])\\.(?=[\\p{Lu}])"), ". ")
        // a text written all in capitals: sentence case
        val letters = t.filter { it.isLetter() }
        if (letters.length >= 4 && letters.count { it.isUpperCase() } >= letters.length * .8) t = t.lowercase(loc)
        // a capital at the start and after . ! ? and a new line
        // (an end mark counts only with a space after it: example.com and 3.5 stay as they are)
        val sb = StringBuilder(t); var up = true; var mark = false
        for (i in sb.indices) {
            val ch = sb[i]
            if (mark) { mark = false; if (ch.isWhitespace()) up = true }
            if (up && ch.isLetter()) { sb.setCharAt(i, ch.toString().uppercase(loc).first()); up = false }
            else if (ch == '.' || ch == '!' || ch == '?') mark = true
            else if (ch == '\n') up = true
            else if (!ch.isWhitespace() && ch != '"' && ch != '\'' && ch != '(') up = false
        }
        return sb.toString().trim()
    }
}
