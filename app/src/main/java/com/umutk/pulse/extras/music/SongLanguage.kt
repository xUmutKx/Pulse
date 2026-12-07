package com.umutk.pulse.extras.music

import com.umutk.pulse.tr

/**
 * A guess of a song's language from its title, artist and album (no network, no model): the script first (Cyrillic, Arabic, Greek, Hebrew,
 * Japanese, Korean, Chinese, Devanagari), then for Latin text the letters only one language has and its most common small words.
 * Used by "Play a language" in the shuffle menu.
 */
object SongLanguage {
    data class Lang(val id: String, val en: String, val tr: String) { val label get() = tr(en, this.tr) }

    val all = listOf(
        Lang("tr", "Turkish", "Türkçe"), Lang("en", "English", "İngilizce"), Lang("es", "Spanish", "İspanyolca"), Lang("de", "German", "Almanca"),
        Lang("fr", "French", "Fransızca"), Lang("it", "Italian", "İtalyanca"), Lang("pt", "Portuguese", "Portekizce"), Lang("ru", "Russian", "Rusça"),
        Lang("ar", "Arabic", "Arapça"), Lang("ku", "Kurdish", "Kürtçe"), Lang("az", "Azerbaijani", "Azerbaycanca"), Lang("el", "Greek", "Yunanca"),
        Lang("he", "Hebrew", "İbranice"), Lang("ja", "Japanese", "Japonca"), Lang("ko", "Korean", "Korece"), Lang("zh", "Chinese", "Çince"),
        Lang("hi", "Hindi", "Hintçe"), Lang("other", "Other", "Diğer"),
    )

    private val words = mapOf(
        "tr" to setOf("ve", "bir", "bu", "ben", "sen", "seni", "beni", "aşk", "gel", "git", "yok", "var", "gibi", "ne", "değil", "için", "olsun", "kalbim", "sevgilim", "yar", "gönül", "dünya", "gece", "hayat", "bana", "sana", "neden", "nasıl", "türkü", "şarkı", "canım", "aman", "yalan", "gözler", "aşkım"),
        "en" to setOf("the", "you", "love", "me", "my", "your", "i", "and", "in", "of", "to", "it", "is", "on", "we", "be", "all", "for", "with", "baby", "night", "heart", "don't", "can't", "feat", "remix", "girl", "boy", "life", "time", "know"),
        "es" to setOf("el", "la", "los", "las", "que", "mi", "tu", "te", "amor", "corazón", "por", "para", "con", "una", "quiero", "vida", "cuando", "como", "eres", "noche", "bailar", "yo"),
        "de" to setOf("der", "die", "das", "und", "ich", "du", "nicht", "mein", "dein", "liebe", "ist", "ein", "eine", "mit", "auf", "wir", "für", "nacht", "herz"),
        "fr" to setOf("le", "les", "et", "je", "tu", "mon", "ma", "pas", "est", "une", "des", "pour", "avec", "amour", "moi", "toi", "c'est", "nous", "dans"),
        "it" to setOf("il", "lo", "gli", "che", "di", "non", "sono", "mio", "ti", "amore", "cuore", "per", "una", "sei", "della", "notte", "vita"),
        "pt" to setOf("o", "os", "da", "do", "não", "meu", "minha", "você", "eu", "amor", "coração", "com", "uma", "pra", "saudade", "nós"),
        "ku" to setOf("ez", "tu", "min", "te", "dilê", "yar", "lê", "çavên", "evîn", "were", "delal", "bê", "kurdî"),
        "az" to setOf("mən", "sən", "əziz", "gözəl", "ürək", "sevgi", "yarım", "məni", "səni"),
    )

    /** The language id of [t] (one of [all]). */
    fun of(t: Track): String {
        val text = listOfNotNull(t.title, t.artist, t.album).joinToString(" ").ifBlank { t.path.substringAfterLast('/') }
        return guess(text)
    }

    fun guess(text: String): String {
        var cyr = 0; var arab = 0; var greek = 0; var heb = 0; var kana = 0; var hangul = 0; var han = 0; var deva = 0; var latin = 0
        for (ch in text) {
            when (Character.UnicodeBlock.of(ch)) {
                Character.UnicodeBlock.CYRILLIC -> cyr++
                Character.UnicodeBlock.ARABIC -> arab++
                Character.UnicodeBlock.GREEK -> greek++
                Character.UnicodeBlock.HEBREW -> heb++
                Character.UnicodeBlock.HIRAGANA, Character.UnicodeBlock.KATAKANA -> kana++
                Character.UnicodeBlock.HANGUL_SYLLABLES, Character.UnicodeBlock.HANGUL_JAMO -> hangul++
                Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS -> han++
                Character.UnicodeBlock.DEVANAGARI -> deva++
                else -> if (ch.isLetter()) latin++
            }
        }
        val script = listOf("ru" to cyr, "ar" to arab, "el" to greek, "he" to heb, "ja" to kana, "ko" to hangul, "zh" to han, "hi" to deva).maxByOrNull { it.second }!!
        if (script.second > latin) return if (script.first == "zh" && kana > 0) "ja" else script.first
        val low = text.lowercase()
        // letters that belong to one language only
        if (low.any { it in "ğış" } || low.contains('ı')) return "tr"
        if (low.any { it in "ə" }) return "az"
        if (low.any { it in "êîû" } && low.any { it in "ç" } && !low.any { it in "éèà" }) return "ku"
        if (low.any { it in "ñ¿¡" }) return "es"
        if (low.contains('ß')) return "de"
        if (low.any { it in "ãõ" }) return "pt"
        val tokens = low.split(Regex("[^\\p{L}']+")).filter { it.isNotEmpty() }
        val score = words.mapValues { (_, set) -> tokens.count { it in set } }
        val best = score.maxByOrNull { it.value }
        if (best != null && best.value > 0) return best.key
        // Turkish letters shared with others (ç, ö, ü) lean Turkish on a Turkish phone's library
        if (low.any { it in "çöü" }) return "tr"
        return if (latin > 0) "en" else "other"
    }

    /** The languages present in [lib], with their song counts, most first. */
    fun present(lib: List<Track>): List<Pair<Lang, Int>> {
        val counts = lib.groupingBy { of(it) }.eachCount()
        return all.mapNotNull { l -> counts[l.id]?.let { l to it } }.sortedByDescending { it.second }
    }
}
