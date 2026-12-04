package com.umutk.pulse.extras.keyboard

import android.content.Context
import android.graphics.Paint
import java.util.Locale

/** One emoji (or kaomoji) of the picker: the text, its group (0..8 the Unicode groups, 10 and up kaomoji) and its words, in Turkish and English, for the search. */
class EmojiItem(val e: String, val group: Int, val kw: String)

internal fun insertEmojiAtCursor(text: String, start: Int, end: Int, emoji: String): Pair<String, Int> {
    val lo = start.coerceIn(0, text.length)
    val hi = end.coerceIn(lo, text.length)
    val prefix = text.substring(0, lo)
    val token = prefix.takeLastWhile { !it.isWhitespace() }
    val replaceWord = lo == hi && token.isNotEmpty() &&
        token.any(Char::isLetter) && token.all { it.isLetterOrDigit() || it == '\'' || it == '’' }
    val from = if (replaceWord) lo - token.length else lo
    return (text.substring(0, from) + emoji + text.substring(hi)) to (from + emoji.length)
}

/**
 * Every emoji of Unicode with its names and keywords (assets/kbd/emoji.txt: Unicode CLDR annotations in Turkish and English, the emoji list of the
 * unicode-emoji-json project), plus a set of kaomoji. Emoji this phone's font cannot draw are left out, so the picker shows no empty boxes.
 */
object EmojiData {
    @Volatile private var cache: List<EmojiItem>? = null

    fun norm(s: String): String = buildString(s.length) { s.lowercase(Locale.ROOT).forEach { append(KeyboardDictionary.fold(it)) } }

    /** Reads the list once. Call from a background thread. */
    fun load(c: Context): List<EmojiItem> {
        cache?.let { return it }
        val paint = Paint()
        val out = ArrayList<EmojiItem>(2000)
        runCatching {
            c.assets.open("kbd/emoji.txt").bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val p = line.split('\t')
                    if (p.size < 2) return@forEach
                    val g = p[0].toIntOrNull() ?: return@forEach
                    val e = p[1]
                    if (g < 10 && android.os.Build.VERSION.SDK_INT >= 23 && !paint.hasGlyph(e)) return@forEach
                    out += EmojiItem(e, g, norm(p.getOrElse(2) { "" }))
                }
            }
        }
        cache = out
        return out
    }

    @Volatile private var wordIndex: Map<String, String>? = null
    @Volatile private var suggestionEmojis: Set<String>? = null
    private val vague = setOf("yüz", "face", "adam", "man", "woman", "kadın", "el", "hand", "kişi", "person", "işaret", "sign", "sembol", "symbol", "renk", "color", "kare", "square", "daire", "circle", "ok", "arrow", "the", "and", "ile", "bir", "one", "two", "iki").mapTo(HashSet()) { norm(it) }

    /** One emoji for a single word (a keyword of the emoji, in Turkish or English): the most specific emoji, the one with the fewest keywords. Call from a background thread. */
    fun index(c: Context): Map<String, String> {
        wordIndex?.let { return it }
        val best = HashMap<String, Pair<String, Int>>()
        val allowedSuggestions = HashSet<String>()
        runCatching {
            c.assets.open("kbd/emoji.txt").bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val p = line.split('\t')
                    if (p.size < 3) return@forEach
                    val g = p[0].toIntOrNull() ?: return@forEach
                    val emoji = p[1]
                    val item = EmojiItem(emoji, g, norm(p[2]))
                    if (!isUsefulSuggestion(item)) return@forEach
                    allowedSuggestions += emoji
                    val kws = p[2].split(';').map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
                    kws.forEach { k ->
                        val key = norm(k)
                        if (!isPredictionQuery(key) || key in vague) return@forEach
                        val cur = best[key]
                        if (cur == null || kws.size < cur.second) best[key] = p[1] to kws.size
                    }
                }
            }
        }
        suggestionEmojis = allowedSuggestions
        return best.mapValues { it.value.first }.also { wordIndex = it }
    }

    /** The emoji for [word] once the index is built (null before that, or when none fits). */
    fun forWord(word: String): String? = wordIndex?.get(norm(word)) ?: chem[word.lowercase(Locale.ROOT)]

    fun suggestionForWord(word: String): String? {
        if (!isPredictionQuery(word)) return null
        val candidate = KeyboardDictionary.emoji(word) ?: forWord(word) ?: return null
        val allowed = suggestionEmojis ?: return null
        return candidate.takeIf { it in allowed }
    }

    /**
     * Words with a family of emojis (kalp: about twenty hearts): each new word offers another few of them, so the bar does not always show the same three;
     * the same word typed on (the next letter, the second pass) keeps the pick it had.
     */
    private val varied: Map<String, List<String>> = buildMap {
        val hearts = listOf("❤️", "🧡", "💛", "💚", "💙", "💜", "🤎", "🖤", "🤍", "🩷", "🩵", "🩶", "💖", "💗", "💓", "💞", "💕", "💘", "💝", "❣️", "💟", "❤️‍🔥", "😍", "🥰", "♥️")
        listOf("kalp", "kalbim", "kalpler", "kalpli", "heart", "hearts", "love", "aşk", "aşkım", "sevgi", "sevgilim", "seviyorum").forEach { put(norm(it), hearts) }
        val shields = listOf("🛡️", "⛨")
        listOf("kalkan", "kalkanı", "shield", "koruma", "savunma").forEach { put(norm(it), shields) }
    }
    @Volatile private var variedFor = ""
    @Volatile private var variedPick: List<String> = emptyList()
    @Volatile private var variedTurn = 0

    private fun variedFor(normalized: String): List<String>? {
        val pool = varied[normalized] ?: return null
        if (pool.size <= 3) return pool
        if (normalized != variedFor) {
            // a fresh word: the next three of a shuffled turn through the family (never the same three twice in a row)
            variedTurn++
            val shuffled = pool.shuffled(java.util.Random(variedTurn * 7919L + System.currentTimeMillis() / 60_000L))
            variedPick = shuffled.take(3)
            variedFor = normalized
        }
        return variedPick
    }

    fun suggestions(c: Context, query: String): List<String> {
        val normalized = norm(query).trim()
        if (!isPredictionQuery(normalized)) return emptyList()
        variedFor(normalized)?.let { return it }
        val indexed = index(c)
        val direct = when (normalized) {
            "cool", "havali" -> "😎"
            else -> KeyboardDictionary.emoji(query) ?: exactKeywordSuggestion(normalized, indexed)
        }
        val matching = search(load(c), normalized, 12).asSequence()
            .filter { it.group in 0..8 }
            // the whole word has to be one of the emoji's words (or its stem, for a long word): "koy" (put) no longer offers the sheep of "koyun"
            .filter { e -> e.kw.split(';', ' ').any { t -> t == normalized || (normalized.length >= 5 && t.length >= 4 && t == stem(normalized)) } }
            .map { it.e }
            .toList()
        val emojis = chooseSuggestions(query, suggestionEmojis.orEmpty(), direct, matching, 3)
        // a chemistry word gives its sign first (benzen: the ring); symbols that fit the word (✫★✯⁺⋆✦ for a star) stand next to the emoji
        val chemSign = chem[query.lowercase(Locale.ROOT)] ?: chem[normalized]
        val syms = symbolsFor(query)
        return (listOfNotNull(chemSign) + emojis.take(if (syms.isEmpty()) 3 else 1) + syms + emojis.drop(1)).distinct().take(3)
    }

    /** Symbols offered for a word, like an emoji (the right place of the bar holds three). */
    fun symbolsFor(word: String): List<String> = symbols[word.lowercase(Locale.ROOT)] ?: symbols[norm(word)] ?: emptyList()

    /** A word the bar knows as a sign or a symbol: it is never "corrected" into another word (benzen stays benzen, not benzin). */
    fun isTermWord(word: String): Boolean { val l = word.lowercase(Locale.ROOT); return l in chem || l in symbols || norm(l) in symbols }

    private val symbols: Map<String, List<String>> = buildMap {
        val m = this
        fun add(list: String, vararg names: String) { val l = list.split(' ').filter { it.isNotEmpty() }; names.forEach { n -> m.put(n, l); m.put(norm(n), l) } }
        add("✫ ★ ✯ ⁺ ⋆ ✦ ☆ ✪ ✬ ✮", "star", "stars", "yıldız", "yildiz", "yıldızlar")
        add("✧ ✦ ⋆ ⁺ ✩ ˚", "sparkle", "sparkles", "parıltı", "pırıltı", "ışıltı", "parilti")
        add("♡ ♥ ❥ ❣ ღ", "heart", "love", "kalp", "aşk", "sevgi")
        add("✓ ✔ ☑", "check", "tick", "tamam", "onay", "doğru")
        add("✗ ✘ × ☒", "cross", "wrong", "yanlış", "çarpı")
        add("→ ➜ ⇒ ➤ ↳", "arrow", "sağa")
        add("← ⇐ ↞", "sola", "left")
        add("♪ ♫ ♬ ♩", "music", "song", "müzik", "şarkı", "nota")
        add("✿ ❀ ❁ ✾ ❃", "flower", "çiçek", "cicek")
        add("☀ ☼ ☉", "sun", "güneş", "gunes")
        add("☾ ☽ ◐", "moon", "ayışığı", "hilal")
        add("❄ ❅ ❆", "snow", "kar", "kış", "winter")
        add("☁ ☂ ☔", "cloud", "bulut", "yağmur", "rain", "umbrella", "şemsiye")
        add("∞", "infinity", "sonsuz", "sonsuzluk", "forever")
        add("° ℃ ℉", "degree", "derece")
        add("© ® ™", "copyright", "telif")
        add("• ◦ ∙ ·", "dot", "nokta", "bullet")
        add("◆ ◇ ♦ ❖", "diamond", "elmas", "karo")
        add("■ □ ▪ ▫", "square", "kare")
        add("● ○ ◉ ◎", "circle", "daire", "yuvarlak")
        add("☺ ☻ ☹", "smile", "gülümse", "gülücük", "mutlu")
        add("☎ ✆ ☏", "phone", "telefon")
        add("✉ ✎ ✏", "mail", "zarf", "mektup")
        add("✎ ✏ ✐", "pen", "pencil", "kalem")
        add("✂ ✄", "scissors", "makas")
        add("♔ ♕ ♛ ♚", "crown", "king", "queen", "kral", "kraliçe", "taç")
        add("♠ ♣ ♥ ♦", "cards", "kart", "iskambil")
        add("☮ ☯", "peace", "barış", "yinyang")
        add("⚡ ☇", "lightning", "şimşek", "yıldırım")
        add("€", "euro", "avro")
        add("₺", "lira", "tl")
        add("$ ¢", "dollar", "dolar")
        add("£", "pound", "sterlin")
        add("¥", "yen")
        add("½ ¼ ¾", "half", "yarım", "buçuk")
        add("± ≈ ≠ ≤ ≥", "math", "matematik")
        add("√ ∑ ∫ ∆", "formula", "formül")
        add("♂ ♀ ⚥", "gender", "cinsiyet")
        add("☠ ☢ ☣", "danger", "tehlike", "skull", "kurukafa")
        add("⌘ ⌥ ⇧ ⌫ ⏎", "mac", "command", "komut")
        add("⏰ ⌚ ⌛", "clock", "saat", "zaman", "time")
    }

    internal fun isPredictionQuery(query: String): Boolean {
        val normalized = norm(query).trim()
        return normalized.length >= 3 && normalized.all(Char::isLetter)
    }

    internal fun exactKeywordSuggestion(query: String, indexed: Map<String, String>): String? {
        val normalized = norm(query).trim()
        return indexed[normalized].takeIf { isPredictionQuery(normalized) }
    }

    internal fun isUsefulSuggestion(emoji: String, all: List<EmojiItem>): Boolean {
        val item = all.firstOrNull { it.e == emoji } ?: return false
        return isUsefulSuggestion(item)
    }

    private fun isUsefulSuggestion(item: EmojiItem): Boolean {
        return item.group in 0..8
    }

    internal fun chooseSuggestions(
        query: String,
        available: Set<String>,
        direct: String?,
        matching: List<String> = emptyList(),
        max: Int = 2,
    ): List<String> {
        val normalized = norm(query).trim()
        if (!isPredictionQuery(normalized)) return emptyList()
        val featured = if (normalized == "cool" || normalized == "havali") "😎" else null
        val first = featured?.takeIf { it in available }
            ?: direct?.takeIf { it in available }
        val remaining = max - listOfNotNull(first).size
        return (listOfNotNull(first) + matching.filter { it in available && it != first }.take(remaining))
            .distinct()
    }

    internal fun fixedSuggestionSlots(
        words: Array<String>,
        displayed: List<String>,
        emojiPredictions: Boolean,
    ): Pair<List<String>, Array<String>> {
        val pairs = displayed.zip(words.toList())
        // the emojis all share the right place of the bar (two or three, Settings); the words keep the left and the middle
        val emojis = pairs.filter { emojiPredictions && isSymbolSuggestion(it.first) }
            .distinctBy { it.first }
            .take(KeyboardPrefs.emojiSlotCount)
        val textPairs = pairs.filterNot { emojiPredictions && isSymbolSuggestion(it.first) || it.first.startsWith(EMOJI_PACK) }
            .take(if (emojis.isEmpty()) 3 else 2)
        val visible = textPairs.map { it.first } + List(3 - textPairs.size) { "" }
        val mapped = textPairs.map { it.second } + List(3 - textPairs.size) { "" }
        if (emojis.isEmpty()) return visible to mapped.toTypedArray()
        val v = visible.take(2) + pack(emojis.map { it.first })
        val m = mapped.take(2) + emojis.first().second
        return v to m.toTypedArray()
    }

    /** The right place of the bar holding several emojis: a mark, then the emojis split by [EMOJI_SEP]; each one is its own tap. */
    const val EMOJI_PACK = "\u0004"
    const val EMOJI_SEP = "\u001F"
    fun pack(list: List<String>): String = if (list.size <= 1) list.firstOrNull().orEmpty() else EMOJI_PACK + list.joinToString(EMOJI_SEP)
    fun unpack(slot: String): List<String> = if (slot.startsWith(EMOJI_PACK)) slot.drop(1).split(EMOJI_SEP).filter { it.isNotEmpty() } else listOf(slot)

    fun isSymbolSuggestion(text: String): Boolean {
        if (text.isBlank() || text.any(Char::isLetterOrDigit)) return false
        var i = 0
        while (i < text.length) {
            val cp = Character.codePointAt(text, i)
            val type = Character.getType(cp)
            if (type == Character.OTHER_SYMBOL.toInt() || type == Character.MATH_SYMBOL.toInt() || type == Character.OTHER_PUNCTUATION.toInt() || type == Character.CURRENCY_SYMBOL.toInt() || type == Character.MODIFIER_SYMBOL.toInt() || type == Character.MODIFIER_LETTER.toInt()) return true
            i += Character.charCount(cp)
        }
        return false
    }

    /** Chemistry words (Turkish and English) -> the sign or formula written for them: the benzene ring, formulas, the elements' symbols. Offered on the bar like an emoji. */
    private val chem: Map<String, String> = buildMap {
        // (a local function named put called itself: the map's own put is reached through the receiver)
        val m = this
        fun add(sym: String, vararg names: String) { names.forEach { m.put(it, sym) } }
        add("\u232C", "benzen", "benzene", "benzol")
        add("\u2B21", "heksagon", "hexagon", "altıgen")
        add("H\u2082O", "su", "water", "h2o")
        add("CO\u2082", "karbondioksit", "carbondioxide", "karbon dioksit", "carbon dioxide", "co2")
        add("O\u2082", "oksijen", "oxygen")
        add("H\u2082", "hidrojen", "hydrogen")
        add("N\u2082", "azot", "nitrogen")
        add("NaCl", "tuz", "salt", "sodyum klorür")
        add("CH\u2084", "metan", "methane")
        add("C\u2082H\u2085OH", "etanol", "ethanol", "alkol")
        add("C\u2086H\u2081\u2082O\u2086", "glikoz", "glucose", "glukoz")
        add("NH\u2083", "amonyak", "ammonia")
        add("H\u2082SO\u2084", "sülfürik asit", "sulfuric acid", "sülfürik")
        add("HCl", "hidroklorik asit", "hydrochloric acid", "tuz ruhu")
        add("NaOH", "sodyum hidroksit", "sodium hydroxide", "kostik")
        add("O\u2083", "ozon", "ozone")
        add("\u2697", "kimya", "chemistry", "simya", "alchemy")
        add("Fe", "demir", "iron"); add("Au", "altın", "gold"); add("Ag", "gümüş", "silver"); add("Cu", "bakır", "copper")
        add("Na", "sodyum", "sodium"); add("K", "potasyum", "potassium"); add("Ca", "kalsiyum", "calcium"); add("Mg", "magnezyum", "magnesium")
        add("Hg", "cıva", "mercury"); add("Pb", "kurşun"); add("Zn", "çinko", "zinc"); add("Al", "alüminyum", "aluminium", "aluminum")
        add("Cl", "klor", "chlorine"); add("He", "helyum", "helium"); add("Si", "silisyum", "silicon"); add("U", "uranyum", "uranium")
    }

    /** The items whose words contain every word of [query]. */
    /** Semantic emoji search (as in WM Keyboard): the words are matched whole, by their start, by their Turkish stem, by a near spelling and by meaning
     *  (groups of words that mean the same thing, Turkish and English), and the best matches come first. */
    fun search(all: List<EmojiItem>, query: String, max: Int = 150): List<EmojiItem> {
        val q = norm(query).split(' ').filter { it.isNotEmpty() }
        if (q.isEmpty()) return emptyList()
        // the fast path: every word is in the keywords as it is
        val plain = all.asSequence().filter { it.kw.isNotEmpty() && q.all { w -> it.kw.contains(w) } }.take(max).toList()
        if (plain.size >= 12) return plain
        val wants = q.map { w -> listOf(w, stem(w)) + (meaning[w] ?: meaning[stem(w)] ?: emptyList()) }
        val scored = all.mapNotNull { e ->
            if (e.kw.isEmpty()) return@mapNotNull null
            val toks = e.kw.split(';', ' ').filter { it.isNotEmpty() }
            var total = 0f
            for ((i, alts) in wants.withIndex()) {
                var best = 0f
                for (t in toks) {
                    for ((j, a) in alts.withIndex()) {
                        val sc = when {
                            t == a -> if (j == 0) 3f else if (j == 1) 2.5f else 2f
                            a.length >= 3 && t.startsWith(a) -> if (j == 0) 2f else 1.5f
                            a.length >= 5 && t.length >= 5 && near(t, a) -> 1f
                            else -> 0f
                        }
                        if (sc > best) best = sc
                    }
                }
                if (best == 0f) return@mapNotNull null
                total += best
                if (i > 6) break
            }
            e to (total - toks.size * .01f)
        }
        val seen = plain.toMutableSet()
        return (plain + scored.sortedByDescending { it.second }.map { it.first }.filter { seen.add(it) }).take(max)
    }

    private val sufs = listOf("lerimiz", "larımız", "leri", "ları", "ler", "lar", "lik", "lık", "luk", "lük", "siz", "sız", "suz", "süz", "li", "lı", "lu", "lü", "cik", "cık", "im", "ım", "in", "ın", "de", "da", "te", "ta", "yi", "yı", "i", "ı", "u", "ü", "s", "ing", "ed", "es").map { norm(it) }.distinct().sortedByDescending { it.length }
    private fun stem(w: String): String { for (s in sufs) if (w.length - s.length >= 3 && w.endsWith(s)) return w.dropLast(s.length); return w }
    /** One letter changed, added or left out. */
    private fun near(a: String, b: String): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0; var j = 0; var d = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) { i++; j++; continue }
            if (++d > 1) return false
            when { a.length > b.length -> i++; a.length < b.length -> j++; else -> { i++; j++ } }
        }
        return d + (a.length - i) + (b.length - j) <= 1
    }

    /** Words that mean the same thing (each word of a group finds the others). */
    private val meaning: Map<String, List<String>> by lazy {
        val groups = listOf(
            "sad üzgün mutsuz hüzün ağla cry tear gözyaşı upset kırgın unhappy depressed",
            "happy mutlu sevinç neşe joy glad smile gülümse güldü gül",
            "laugh kahkaha lol haha gül komik funny joke şaka",
            "love aşk sevgi seviyorum heart kalp romance romantik sevgili kiss öpücük",
            "angry kızgın sinirli öfke mad rage hırs furious",
            "scared korku korkmuş fear afraid panik dehşet horror",
            "tired yorgun uykulu sleepy sleep uyku bitkin exhausted",
            "sick hasta ill grip ateş fever virus mikrop",
            "food yemek yiyecek eat acıktım hungry aç meal",
            "drink içecek içmek thirsty susadım",
            "coffee kahve çay tea cup fincan",
            "beer bira alcohol alkol şarap wine cheers şerefe",
            "party parti kutlama celebrate celebration tebrik congrats doğumgünü birthday",
            "money para cash nakit zengin rich dolar euro lira bank banka",
            "work iş çalış office ofis job meslek",
            "school okul ders lesson study çalış sınav exam book kitap",
            "car araba oto vehicle araç drive sür",
            "travel seyahat tatil holiday vacation trip yolculuk uçak plane",
            "home ev house yuva",
            "weather hava güneş sun yağmur rain kar snow bulut cloud",
            "cold soğuk üşüdüm freezing buz ice",
            "hot sıcak heat ateş fire yanıyor",
            "music müzik şarkı song melody dinle listen",
            "sport spor futbol football soccer basketbol ball top maç match",
            "win kazan galibiyet trophy kupa victory zafer champion şampiyon",
            "ok tamam okay peki onay agree yes evet",
            "no hayır yok reddet refuse cross çarpı",
            "thanks teşekkür sağol thank grateful minnettar",
            "sorry özür pardon affet",
            "cat kedi kitten pisi",
            "dog köpek puppy kuçu",
            "baby bebek çocuk child kid",
            "night gece moon ay yıldız star",
            "morning sabah günaydın sunrise",
            "think düşün hmm thinking düşünce idea fikir",
            "strong güçlü kas muscle power",
            "cool havalı süper super awesome harika mükemmel perfect",
            "phone telefon mobil call ara",
            "time zaman saat clock watch",
            "gift hediye present paket",
            "flower çiçek gül rose bahar spring",
            "christmas yılbaşı noel santa",
            "ghost hayalet halloween cadı witch",
        )
        val m = HashMap<String, List<String>>()
        groups.forEach { g -> val ws = g.split(' ').map { norm(it) }.filter { it.isNotEmpty() }; ws.forEach { w -> m[w] = (m[w].orEmpty() + ws.filter { it != w }).distinct() } }
        m
    }
}
