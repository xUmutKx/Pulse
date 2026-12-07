package com.umutk.pulse.extras.keyboard

import android.content.Context

/** One sign of the symbol tab: the character and its Unicode name (lower case, English), which the search reads. */
class Sign(val ch: String, val name: String)

/** The symbol tab: the signs of Unicode's symbol, punctuation, number, arrow, shape, music and Braille blocks in families, read once from assets/kbd/symbols.txt (tools/gen_symbols.py). */
object KeyboardSymbols {
    /** A family (flowers, arrows, ...) with its signs in sub-categories ("" when it has none). */
    class Family(val id: String, val en: String, val tr: String, val subs: List<Pair<String, List<Sign>>>) {
        val signs: List<Sign> get() = subs.flatMap { it.second }
    }

    private val names = mapOf(
        "Patterns" to ("Presets" to "Presetler"), "Special" to ("Special signs" to "Özel işaretler"),
        "Flowers" to ("Flowers" to "Çiçekler"), "Hearts" to ("Hearts" to "Kalpler"), "Stars" to ("Stars" to "Yıldızlar"), "Moon and sky" to ("Moon and sky" to "Ay ve gökyüzü"),
        "Lines" to ("Lines" to "Çizgiler"), "Brackets" to ("Brackets" to "Parantezler"), "Cute" to ("Cute" to "Süs"), "Arrows" to ("Arrows" to "Oklar"), "Math" to ("Math" to "Matematik"), "Shapes" to ("Shapes" to "Şekiller"),
        "Symbols" to ("Symbols" to "Semboller"), "Punctuation" to ("Punctuation" to "Noktalama"), "Currency" to ("Currency" to "Para"), "Numbers" to ("Numbers" to "Sayılar"),
        "Music" to ("Music" to "Müzik"), "Braille" to ("Braille" to "Braille"), "Cuneiform" to ("Cuneiform" to "Çivi yazısı"), "Hieroglyphs" to ("Hieroglyphs" to "Hiyeroglif"),
    )
    private val subNames = mapOf("Sparkles" to "Parıltılar", "Kaomoji" to "Kaomoji", "Boxes" to "Kutular", "Ancient" to "Antik", "Mixed" to "Karışık", "System and keys" to "Sistem ve tuşlar", "Security and warnings" to "Güvenlik ve uyarı", "Direction and flow" to "Yön ve akış", "Grids and frames" to "Izgara ve çerçeve", "Documents and badges" to "Belge ve rozetler", "Alchemy" to "Simya", "Egyptian hieroglyphs" to "Mısır hiyeroglifleri", "Aegean objects" to "Ege nesneleri", "Phaistos disc" to "Phaistos diski", "Anatolian hieroglyphs" to "Anadolu hiyeroglifleri", "Bamum" to "Bamum", "Vai" to "Vai", "Yi" to "Yi", "Linear B" to "Lineer B", "Cuneiform signs" to "Çivi yazısı işaretleri", "Old Italic, Phoenician, Coptic" to "Eski İtalik, Fenike, Kıpti", "Canadian syllabics" to "Kanada yerli yazısı", "Tifinagh" to "Tifinagh", "South Arabian" to "Güney Arabistan", "Brahmi" to "Brahmi", "Ethiopic" to "Etiyopya", "Cherokee" to "Çeroki", "Targets and lines" to "Hedef ve çizgiler", "Punctuation ornaments" to "Noktalama süsleri", "Map and route" to "Harita ve rota", "Dividers" to "Ayraçlar", "Frames" to "Çerçeveler", "Chains" to "Zincirler", "Wings and crowns" to "Kanat ve taçlar", "Sparkle borders" to "Parıltılı kenarlar", "Cute faces" to "Tatlı yüzler", "Hearts and ribbons" to "Kalp ve kurdele", "Classics" to "Klasikler", "Lines" to "Çizgiler", "Wings" to "Kanatlar", "Brackets" to "Parantezler", "Long" to "Uzunlar", "Text and art" to "Yazı ve sanat")

    /** The name of a sub-category in the app's language (the Unicode block names stay English). */
    fun subName(en: String): String = com.umutk.pulse.tr(en, subNames[en] ?: en)

    @Volatile private var cache: List<Family>? = null

    /** Reads the files once (the Unicode families, then the extra file: the special signs and more presets, which join the families of the same name); call off the main thread. */
    fun load(c: Context): List<Family> {
        cache?.let { return it }
        val out = LinkedHashMap<String, Family>()
        runCatching {
            for (file in listOf("kbd/symbols.txt", "kbd/symbols_more.txt")) {
                var id = ""; var subs = ArrayList<Pair<String, List<Sign>>>(); var subName = ""; var list = ArrayList<Sign>()
                fun closeSub() { if (list.isNotEmpty()) subs += subName to list; list = ArrayList() }
                fun close() {
                    closeSub()
                    if (id.isNotEmpty()) {
                        val n = names[id] ?: (id to id)
                        val old = out[id]
                        out[id] = if (old == null) Family(id, n.first, n.second, subs) else Family(id, n.first, n.second, old.subs + subs)
                    }
                    subs = ArrayList()
                }
                c.assets.open(file).bufferedReader().useLines { lines ->
                    lines.forEach { l ->
                        when {
                            l.startsWith("##") -> { closeSub(); subName = l.substring(2) }
                            l.startsWith("#") -> { close(); id = l.substring(1); subName = "" }
                            else -> { val t = l.indexOf('\t'); if (t > 0) list += Sign(l.substring(0, t), l.substring(t + 1)) }
                        }
                    }
                }
                close()
            }
        }
        // the signs this phone's fonts cannot draw are left out (they showed as empty cells); the presets are whole texts and stay as they are
        val paint = android.graphics.Paint()
        val res = out.values.map { f ->
            if (f.id == "Patterns" || android.os.Build.VERSION.SDK_INT < 23) f
            else Family(f.id, f.en, f.tr, f.subs.map { (n, l) -> n to l.filter { paint.hasGlyph(it.ch) } }.filter { it.second.isNotEmpty() })
        }.filter { it.subs.isNotEmpty() }
        // one level only: the sub-categories of a family are put together into the family itself (a category under a category under a category was too deep);
        // the "Text and art" tool of the presets becomes a family of its own beside them
        val flat = ArrayList<Family>()
        for (f in res) {
            val art = f.subs.filter { it.first == "Text and art" }
            val rest = f.subs.filter { it.first != "Text and art" }
            if (rest.isNotEmpty()) flat += Family(f.id, f.en, f.tr, listOf("" to (if (f.id == "Patterns") mixPresets(rest.flatMap { it.second }.distinctBy { it.ch }) else rest.flatMap { it.second }.distinctBy { it.ch })))
            if (art.isNotEmpty()) flat += Family("TextArt", "Text and art", "Yazı ve sanat", listOf("Text and art" to art.flatMap { it.second }))
        }
        cache = flat
        return flat
    }

    private val weather = Regex("[☁☾☽☀☂☔❄⛅☃🌙🌧🌦🌤⛈🌩🌨☼☉]|cloud|moon|rain|snow|weather")

    /**
     * The presets: the hearts stay on top, the weather ones (there were far too many) are cut to a dozen, and the rest comes in a new mixed order every day,
     * so music, cats, food, frames and faces show up next to each other.
     */
    private fun mixPresets(all: List<Sign>): List<Sign> {
        val hearts = all.take(24)
        val rest = all.drop(24)
        val (wet, dry) = rest.partition { weather.containsMatchIn(it.ch) || weather.containsMatchIn(it.name) }
        val day = (System.currentTimeMillis() / 86_400_000L)
        val r = java.util.Random(day)
        return hearts + (dry + wet.shuffled(r).take(12)).shuffled(r)
    }

    private val plain = setOf("black", "white", "heavy", "light", "bold", "small", "large", "medium", "rightwards", "leftwards", "upwards", "downwards", "left", "right", "up", "down", "outlined", "open", "negative", "squared", "circled", "ornament", "ornamental", "very", "double", "triple", "north", "south", "east", "west", "northeast", "northwest", "southeast", "southwest")
    private val variantCache = HashMap<String, Map<String, List<String>>>()

    /** The signs of a family that are the same drawing in another weight, colour or direction (black star, white star, ...): a sign points to the list it belongs to, by its reduced name. */
    fun variants(f: Family): Map<String, List<String>> = synchronized(variantCache) {
        variantCache.getOrPut(f.id) {
            val m = LinkedHashMap<String, MutableList<String>>()
            f.signs.forEach { sg -> m.getOrPut(reduce(sg.name)) { ArrayList() } += sg.ch }
            m.filter { it.value.size > 1 && it.key.isNotEmpty() }
        }
    }

    fun reduce(name: String): String = name.split(' ').filter { it !in plain }.joinToString(" ")

    /** Single symbol characters whose Unicode name has every word of [q], first 120. */
    fun search(all: List<Family>, q: String): List<Sign> {
        val aliases = mapOf("cicek" to "flower", "kalp" to "heart", "yildiz" to "star")
        val w = EmojiData.norm(q).split(' ').filter { it.isNotEmpty() }.map { aliases[it] ?: it }
        if (w.isEmpty()) return emptyList()
        return all.asSequence().flatMap { it.signs.asSequence() }
            .filter { sign -> isSearchableCharacter(sign.ch) && w.all { word -> EmojiData.norm(sign.name).contains(word) } }
            .distinctBy { it.ch }
            .take(120)
            .toList()
    }

    fun suggestions(all: List<Family>, query: String, max: Int = 8): List<Sign> {
        val aliases = mapOf("cicek" to "flower", "kalp" to "heart", "yildiz" to "star")
        val words = EmojiData.norm(query).split(' ').filter { it.isNotEmpty() }.map { aliases[it] ?: it }
        if (words.isEmpty()) return emptyList()
        return all.asSequence().flatMap { it.signs.asSequence() }
            .filter { sign ->
                val name = EmojiData.norm(sign.name).split(' ')
                isSearchableCharacter(sign.ch) && words.all { word -> name.any { it.contains(word) } }
            }
            .distinctBy { it.ch }
            .sortedWith(compareByDescending<Sign> { sign ->
                val name = EmojiData.norm(sign.name).split(' ')
                words.count { word -> word in name }
            }.thenBy { it.name.length })
            .take(max).toList()
    }

    private fun isSearchableCharacter(value: String): Boolean {
        if (Character.codePointCount(value, 0, value.length) > 2) return false
        var index = 0
        while (index < value.length) {
            val codePoint = Character.codePointAt(value, index)
            if (Character.isLetterOrDigit(codePoint) || Character.isWhitespace(codePoint)) return false
            index += Character.charCount(codePoint)
        }
        return true
    }
}
