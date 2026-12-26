package com.umutk.pulse.extras.keyboard

import android.content.Context
import java.io.File
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt

/** Lower case for the keys of the word lists: a capital İ becomes a plain i (Locale.ROOT leaves "i" and a combining dot, so "İyi" never matched "iyi"). */
internal fun String.lowRoot(): String = lowercase(Locale.ROOT).replace("\u0307", "")

/**
 * Word lists (assets/kbd/<lang>.txt: the most used words with their counts), the words and word pairs the user types, and the correction and
 * completion maths. A typo costs less when the wrong key sits next to the right one, or when only an accent is missing (i for ı, s for ş).
 */
object KeyboardDictionary {
    private class Lex(val words: Array<String>, val score: FloatArray) {
        val sorted: IntArray = words.indices.sortedBy { words[it] }.toIntArray()
        val index: HashMap<String, Int> = HashMap<String, Int>(words.size * 2).also { m -> words.forEachIndexed { i, w -> m[w] = i } }
        // the word numbers by length (up to 28 letters, the longest a correction looks at): a correction only reads the lengths near the typed word
        val byLen: Array<IntArray> = run {
            val lists = Array(29) { ArrayList<Int>() }
            words.forEachIndexed { i, w -> if (w.length <= 28) lists[w.length].add(i) }
            Array(29) { lists[it].toIntArray() }
        }
        // by length and by the accent-free first letter, and by length and accent-free second letter: a correction only reads the words that can start like the typed one
        val byFirst: Array<HashMap<Char, IntArray>> = Array(29) { len -> HashMap<Char, IntArray>().also { m ->
            byLen[len].groupBy { foldc(words[it][0]) }.forEach { (ch, l) -> m[ch] = l.toIntArray() } } }
        val bySecond: Array<HashMap<Char, IntArray>> = Array(29) { len -> HashMap<Char, IntArray>().also { m ->
            byLen[len].filter { words[it].length > 1 }.groupBy { foldc(words[it][1]) }.forEach { (ch, l) -> m[ch] = l.toIntArray() } } }
    }

    // ---- work that a newer keystroke makes useless stops by itself ----------------------------------------------------------------------------------
    @Volatile private var seq = 0L
    private val mine = ThreadLocal<Long>()
    /** Called at every keystroke: the correction work still running for an older word stops at its next check. */
    fun touch() { seq++ }
    /** Called where a piece of correction work starts: it belongs to the keystroke that is the latest now. */
    fun begin() { mine.set(seq) }
    private val noCancel = ThreadLocal<Boolean>()
    private fun cancelled() = noCancel.get() != true && mine.get()?.let { it != seq } == true
    /** Runs [block] to its end whatever is typed meanwhile (a late correction of a word that was already left behind). */
    fun <T> uncancelled(block: () -> T): T { noCancel.set(true); try { return block() } finally { noCancel.set(false) } }

    private val lexes = ConcurrentHashMap<String, Lex>()
    private val user = ConcurrentHashMap<String, Int>()
    private val pairs = ConcurrentHashMap<String, ConcurrentHashMap<String, Int>>()
    private var userLoaded = false
    private fun d(l: String) = KeyboardLayouts.dict(l)
    fun dictOf(code: String) = d(code)
    private var dirty = 0

    /** A candidate word with its score (bigger is better) and how far it is from what was typed (0 = the typed word itself). */
    class Cand(val word: String, val score: Float, val cost: Float)

    private val emojiFor = mapOf(
        "love" to "❤️", "aşk" to "❤️", "sevgi" to "❤️", "happy" to "😊", "mutlu" to "😊", "sad" to "😢", "üzgün" to "😢", "lol" to "😂", "haha" to "😂", "fire" to "🔥", "ateş" to "🔥",
        "yes" to "👍", "evet" to "👍", "ok" to "👌", "tamam" to "👌", "thanks" to "🙏", "teşekkürler" to "🙏", "please" to "🙏", "birthday" to "🎂", "doğum" to "🎂", "pizza" to "🍕",
        "coffee" to "☕", "kahve" to "☕", "cat" to "🐱", "kedi" to "🐱", "dog" to "🐶", "köpek" to "🐶", "sun" to "☀️", "güneş" to "☀️", "sleep" to "😴", "uyku" to "😴", "party" to "🎉", "parti" to "🎉",
    )

    fun emoji(word: String): String? = emojiFor[word.lowRoot()]

    /** Names of people and places (Turkish): a Turkish ending on one of them takes its apostrophe (Adana'da, Pelin'den). */
    val properNouns = java.util.Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
    /** English first names and places (kbd/proper_en.txt): a typed one is written with its capital, as Turkish names are. */
    val properNamesEn = java.util.Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

    /** Names that are also ordinary words (Güzel = beautiful, İpek = silk): never capitalised or given an apostrophe by the keyboard. */
    val commonNames = setOf("mutlu", "zeki", "özgür", "adil", "onur", "hakkı", "sadık", "zafer", "duygu", "ömür", "hatun", "saygın", "güzel", "ipek",
        // ordinary words that only start a sentence now and then: they never become "names" written with a capital
        "bir", "iyi", "bu", "şu", "o", "ben", "sen", "biz", "siz", "ve", "ama", "fakat", "çok", "az", "evet", "hayır", "tamam", "ne", "neden", "nasıl", "hani", "belki",
        "yeni", "eski", "büyük", "küçük", "hep", "her", "hiç", "şimdi", "sonra", "önce", "bugün", "yarın", "dün", "lütfen", "teşekkürler", "merhaba", "selam", "günaydın",
        "the", "and", "but", "you", "yes", "no", "good", "new", "old", "now", "then", "this", "that", "what", "why", "how", "well", "ok", "okay", "please", "thanks", "hello", "hi")

    /** Brands, apps and creators written their own way (kbd/brands.txt): the plain key ("mcdonalds") -> the written form ("McDonald's"). */
    val brands = ConcurrentHashMap<String, String>()

    /** The key a brand is found by: lower case, without apostrophes, dots, hyphens, ampersands, plus signs and spaces. */
    fun brandKey(w: String): String = w.lowRoot().filter { it.isLetterOrDigit() }

    /** The written form of a brand for a typed word: the same letters, or (a word the dictionary does not know, 5 letters or more) one letter off. */
    fun brandFor(typed: String, known: Boolean): String? {
        if (brands.isEmpty()) return null
        val k = brandKey(typed)
        if (k.length < 2) return null
        brands[k]?.let { return it }
        if (known || k.length < 5) return null
        return brands.entries.firstOrNull { (bk, _) -> kotlin.math.abs(bk.length - k.length) <= 1 && bk.length >= 5 && oneOff(bk, k) }?.value
    }

    /** Two keys one change apart (a letter added, dropped, swapped or two neighbours turned around). */
    private fun oneOff(a: String, b: String): Boolean {
        if (a == b) return true
        if (a.length == b.length) {
            val diff = a.indices.filter { a[it] != b[it] }
            return diff.size == 1 || diff.size == 2 && diff[1] == diff[0] + 1 && a[diff[0]] == b[diff[1]] && a[diff[1]] == b[diff[0]]
        }
        val (l, s) = if (a.length > b.length) a to b else b to a
        var i = 0
        while (i < s.length && l[i] == s[i]) i++
        return l.substring(i + 1) == s.substring(i)
    }

    /** Reads the word list of [lang] (and the learned words once). Call from a background thread. */
    fun load(c: Context, code: String) {
        val lang = d(code)
        if (brands.isEmpty()) runCatching {
            c.assets.open("kbd/brands.txt").bufferedReader().useLines { ls -> ls.forEach { l -> val f = l.trim(); if (f.isNotEmpty() && !f.startsWith("#")) brands.putIfAbsent(brandKey(f), f) } }
        }
        if (lang == "en") runCatching { c.assets.open("kbd/proper_en.txt").bufferedReader().useLines { ls -> ls.forEach { if (it.isNotBlank()) properNamesEn += it.trim().lowercase(Locale.ENGLISH) } } }
        if (lang == "tr") runCatching { c.assets.open("kbd/proper_tr.txt").bufferedReader().useLines { ls -> ls.forEach { if (it.isNotBlank()) it.trim().lowercase(Locale("tr", "TR")).let { n -> if (n !in commonNames) properNouns += n } } } }
        loadAbbr(c)
        loadSpell(c, lang)
        if (!userLoaded) loadUser(c)
        // a capital learned earlier for an ordinary word (Güzel) is dropped: the word is written as typed
        commonNames.forEach { forms.remove(it) }
        if (lexes.containsKey(lang)) return
        val ws = ArrayList<String>(); val sc = ArrayList<Float>()
        // a list downloaded in the settings first, else the one inside the app
        val file = File(c.filesDir, "kbd/$lang.txt")
        // the slips and accent-less doubles a subtitle list holds (dd, vr, tğm, cok ...) are left out, so they are never taken for words nor offered
        val junk = HashSet<String>()
        runCatching { c.assets.open("kbd/junk_$lang.txt").bufferedReader().useLines { ls -> ls.forEach { l -> val w = l.trim(); if (w.isNotEmpty() && !w.startsWith("#")) junk += w } } }
        runCatching {
            (if (file.exists()) file.inputStream() else c.assets.open("kbd/$lang.txt")).bufferedReader().useLines { lines ->
                lines.forEach { line -> val i = line.indexOf(' '); if (i > 0) { val w = line.substring(0, i); if (w !in junk) { ws += w; sc += ln((line.substring(i + 1).toDoubleOrNull() ?: 1.0) + 1.0).toFloat() } } }
            }
        }
        // the cleaned everyday words (assets/kbd/base_<lang>.txt: real words of everyday writing, phone and app words): known from the start, with a middling score
        runCatching {
            val have = HashSet<String>(ws)
            c.assets.open("kbd/base_$lang.txt").bufferedReader().useLines { ls -> ls.forEach { l -> val w = l.trim(); if (w.isNotEmpty() && !w.startsWith("#") && w !in junk && have.add(w)) { ws += w; sc += 7f } } }
        }
        if (ws.isNotEmpty()) lexes[lang] = Lex(ws.toTypedArray(), sc.toFloatArray())
        // the whole-word reader for fast one-thumb typing (a tree of the same words, about 7 MB): not on phones with very little memory
        if (lang == "tr" && ws.isNotEmpty() && (c.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)?.isLowRamDevice != true)
            runCatching { thumb = ThumbDecoder(ws.toTypedArray(), sc.toFloatArray(), chainSet) }
        if (lang == "tr") learnAllBlocked(c)
        cleanLearnedOnce(c)
        // the word pairs of real sentences (treebanks, CC BY-SA): what follows what before the person has written anything
        runCatching {
            c.assets.open("kbd/bi_$lang.txt").bufferedReader().useLines { lines ->
                lines.forEach { l ->
                    val p = l.split(' ')
                    if (p.size == 3) basePairs.getOrPut(p[0]) { ConcurrentHashMap() }[p[1]] = p[2].toIntOrNull() ?: 1
                }
            }
        }
    }

    // ---- the spell dictionary: downloaded in the settings (as Termux's hunspell / aspell packages are), a word it holds is a real word and is never "corrected" ----
    // Turkish: the Hunspell dictionary of Harun Reşit Zafer (MIT, through wooorm/dictionaries), its stems, with the keyboard's own endings on them;
    // English: SCOWL's Hunspell list (en_US, free to use and share), its stems, with the plain English endings.
    // kept as one sorted text and the starts of its words (a few MB, not a set of 370 000 strings)
    private class Sorted(val all: String, val at: IntArray) {
        val size get() = at.size
        fun contains(w: String): Boolean {
            var lo = 0; var hi = at.size - 1
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                val st = at[mid]; val en = (if (mid + 1 < at.size) at[mid + 1] else all.length) - 1
                var i = 0; var cmp = 0
                while (cmp == 0) {
                    val a = if (st + i < en) all[st + i] else null; val b = if (i < w.length) w[i] else null
                    cmp = when { a == null && b == null -> return true; a == null -> -1; b == null -> 1; else -> a.compareTo(b) }
                    i++
                }
                if (cmp < 0) lo = mid + 1 else hi = mid - 1
            }
            return false
        }
    }
    private val spell = ConcurrentHashMap<String, Sorted>()
    private fun spellFile(c: Context, lang: String) = File(c.filesDir, "kbd/spell_$lang.txt")
    /** Whether the spell dictionary of [code] was downloaded, and how many words it holds (0 when it is not read yet). */
    fun hasSpell(c: Context, code: String) = spellFile(c, d(code)).exists()
    fun spellCount(code: String) = spell[d(code)]?.size ?: 0
    fun spellKnown(lang: String, l: String) = spell[lang]?.contains(l) == true
    private fun loadSpell(c: Context, lang: String) {
        if (spell.containsKey(lang)) return
        val f = spellFile(c, lang); if (!f.exists()) return
        runCatching {
            val words = f.readLines().filter { it.isNotEmpty() }
            val sb = StringBuilder(); val at = IntArray(words.size)
            words.forEachIndexed { i, w -> at[i] = sb.length; sb.append(w).append('\n') }
            spell[lang] = Sorted(sb.toString(), at)
        }
    }
    /** English endings on a stem of the spell dictionary (books, boxes, tried, making, quickly, bigger, the dog's ...). */
    private fun enKnown(l: String): Boolean {
        val s = spell["en"] ?: return false
        fun has(w: String) = w.length >= 2 && s.contains(w)
        if (l.endsWith("'s")) return has(l.dropLast(2))
        if (l.endsWith("ies") && has(l.dropLast(3) + "y")) return true
        if (l.endsWith("es") && has(l.dropLast(2))) return true
        if (l.endsWith("s") && has(l.dropLast(1))) return true
        if (l.endsWith("ied") && has(l.dropLast(3) + "y")) return true
        if (l.endsWith("ed") && (has(l.dropLast(2)) || has(l.dropLast(1)) || (l.length > 4 && l[l.length - 3] == l[l.length - 4] && has(l.dropLast(3))))) return true
        if (l.endsWith("ing") && (has(l.dropLast(3)) || has(l.dropLast(3) + "e") || (l.length > 5 && l[l.length - 4] == l[l.length - 5] && has(l.dropLast(4))))) return true
        if (l.endsWith("ily") && has(l.dropLast(3) + "y")) return true
        if (l.endsWith("ly") && has(l.dropLast(2))) return true
        if (l.endsWith("er") && (has(l.dropLast(2)) || has(l.dropLast(1)))) return true
        if (l.endsWith("est") && (has(l.dropLast(3)) || has(l.dropLast(2)))) return true
        return false
    }
    /** Downloads the spell dictionary of [code] and reads it. Call from a background thread; the number of words, 0 when it did not work. */
    fun downloadSpell(c: Context, code: String): Int = runCatching {
        val lang = d(code)
        val conn = (java.net.URL("https://raw.githubusercontent.com/wooorm/dictionaries/main/dictionaries/$lang/index.dic").openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 90000 }
        val loc = if (lang == "tr") Locale("tr", "TR") else Locale.ROOT
        val set = java.util.TreeSet<String>()
        conn.inputStream.bufferedReader().useLines { lines ->
            lines.forEachIndexed { i, ln ->
                if (i == 0 && ln.trim().all { it.isDigit() }) return@forEachIndexed
                // a Hunspell line: the word, then /its affix flags (and a tab with notes)
                val w = ln.substringBefore('\t').substringBefore('/').trim().lowercase(loc)
                if (w.length in 2..30 && w.all { it.isLetter() || it == '\'' || it == '-' }) set += w
            }
        }
        if (set.size < 1000) return@runCatching 0
        File(c.filesDir, "kbd").mkdirs()
        spellFile(c, lang).writeText(set.joinToString("\n") + "\n")
        spell.remove(lang); loadSpell(c, lang)
        set.size
    }.getOrDefault(0)
    fun removeSpell(c: Context, code: String) { val lang = d(code); spellFile(c, lang).delete(); spell.remove(lang) }

    /** Whether a word list exists for [code]: inside the app or downloaded. */
    fun hasList(c: Context, code: String): Boolean = File(c.filesDir, "kbd/${d(code)}.txt").exists() || runCatching { c.assets.open("kbd/${d(code)}.txt").close(); true }.getOrDefault(false)

    /** Downloads the most used words of [code] (FrequencyWords, CC BY-SA 4.0) into the app's files and loads them. Call from a background thread; true when it worked. */
    fun download(c: Context, code: String): Boolean = runCatching {
        val lang = d(code)
        // the full list (every form of every word seen in the subtitles, the commonest 150 000) first: Turkish and German need the inflected forms; else the 50 000 list
        var out = fetch(lang, "${lang}_full.txt", 150000)
        if (out.size < 500) out = fetch(lang, "${lang}_50k.txt", 50000)
        if (out.size < 500) return@runCatching false
        File(c.filesDir, "kbd").mkdirs()
        File(c.filesDir, "kbd/$lang.txt").writeText(out.joinToString("\n") + "\n")
        File(c.filesDir, "kbd/$lang.up").writeText("1")
        lexes.remove(lang)
        load(c, lang)
        true
    }.getOrDefault(false)

    private fun fetch(lang: String, file: String, cap: Int): List<String> = runCatching {
        val url = java.net.URL("https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018/$lang/$file")
        val out = ArrayList<String>()
        val conn = (url.openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 60000 }
        conn.inputStream.bufferedReader().useLines { lines ->
            for (ln in lines) {
                val i = ln.indexOf(' ')
                if (i <= 0) continue
                val w = ln.substring(0, i)
                val n = ln.substring(i + 1).toIntOrNull() ?: 0
                if (n < 2) break
                if (w.length in 1..24 && w.all { it.isLetter() || it == '\'' } && !(w.length == 1 && lang != "tr" && lang != "en" && w.none { it in "aeiouyàáâéèêíóúyà" })) out += ln
                if (out.size >= cap) break
            }
        }
        out
    }.getOrDefault(emptyList())

    /** The bundled list is small: once, when there is a connection, the full one replaces it. Call from a background thread. */
    fun upgradeOnce(c: Context, code: String) {
        val lang = d(code)
        if (File(c.filesDir, "kbd/$lang.up").exists()) return
        val cm = c.getSystemService(android.net.ConnectivityManager::class.java)
        val online = cm?.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (online) download(c, code)
    }

    // words of the phone and of Pulse that the subtitle word list lacks: known from the start, so they are not "corrected"
    private val seedWords = "derle derlendi derlemek derleyip derlenmedi ikonlar widget widgetlar temalar launcher güncelle ekolayzır tıklayınca tıkladım arkaplanı ayarlardan klavyeyi uygulamayı animasyonlar".split(' ')

    /** Reads the learned data when it has not been read yet (the settings page shows numbers before the keyboard has run in this process). */
    fun ensureUser(c: Context) { if (!userLoaded) loadUser(c) }

    private fun loadUser(c: Context) {
        userLoaded = true
        seedWords.forEach { if ((user[it] ?: 0) < 3) user[it] = 3 }
        runCatching { File(c.filesDir, "kbd_user.txt").forEachLine { l -> val p = l.split(' '); if (p.size == 2) user[p[0]] = p[1].toIntOrNull() ?: 1 } }
        runCatching { File(c.filesDir, "kbd_touch.txt").forEachLine { l -> val p = l.split(' '); if (p.size == 3 && p[0].length == 1) bias[p[0][0]] = floatArrayOf(p[1].toFloatOrNull() ?: 0f, p[2].toFloatOrNull() ?: 0f) } }
        runCatching { File(c.filesDir, "kbd_keys.txt").forEachLine { l -> val p = l.split(' '); if (p.size == 2 && p[0].length == 1) keyCounts[p[0][0]] = p[1].toIntOrNull() ?: 0 } }
        runCatching { File(c.filesDir, "kbd_rejects.txt").forEachLine { l -> val p = l.split(' '); if (p.size == 2) rejects[p[0]] = p[1].toIntOrNull() ?: 1 } }
        runCatching { File(c.filesDir, "kbd_banned.txt").forEachLine { l -> if (l.isNotBlank()) banned += bk(l.trim()) } }
        runCatching { File(c.filesDir, "kbd_forgot.txt").forEachLine { l -> if (l.isNotBlank()) forgot += l.trim() } }
        runCatching { File(c.filesDir, "kbd_near.txt").forEachLine { l -> val p = l.split(' '); if (p.size == 2) nearClass[p[0]] = p[1].toIntOrNull() ?: 0 } }
        forgot.forEach { user.remove(it) }
        // blocked words that were learned anyway (an older version let them back in) leave the learned words
        banned.forEach { b -> if (user.remove(b) != null) dirty = 1 }
        // the slips of one person's everyday writing that no near-word rule mends (two or three letters wrong in the same word): a small list inside the app, under what is learned
        runCatching { c.assets.open("kbd/habits.txt").bufferedReader().useLines { it.forEach { l -> val p = l.split(' '); if (p.size == 2) typos[p[0]] = p[1] } } }
        // the slips the owner's typing showed (typed -> fixed), the corrections the owner undid, and the words the owner types as they are: bundled, so a new install has them too
        runCatching { c.assets.open("kbd/habits_user_add.txt").bufferedReader().useLines { it.forEach { l -> val p = l.split(' '); if (p.size == 2) typos.putIfAbsent(p[0], p[1]) } } }
        runCatching { c.assets.open("kbd/kbd_rejected.txt").bufferedReader().useLines { it.forEach { l -> val p = l.split(' '); if (p.size == 2) rejects.putIfAbsent(p[0], (p[1].toIntOrNull() ?: 1).coerceAtLeast(9)) } } }
        // the letters the owner presses for others (typed, meant), counted from their slips: each such swap costs a fifth of a neighbour key
        runCatching { c.assets.open("kbd/confusion_user.txt").bufferedReader().useLines { it.forEach { l -> val p = l.split(' '); if (p.size == 2 && p[0].length == 2) confusion.putIfAbsent(p[0], p[1].toIntOrNull() ?: 1) } } }
        // and the ones learned on this phone since (from the suggestions tapped and the words blocked)
        runCatching { File(c.filesDir, "kbd_confusion.txt").forEachLine { l -> val p = l.split(' '); if (p.size == 2 && p[0].length == 2) confusion[p[0]] = maxOf(confusion[p[0]] ?: 0, p[1].toIntOrNull() ?: 1) } }
        subReset()
        runCatching { c.assets.open("kbd/kbd_keep.txt").bufferedReader().useLines { it.forEach { l -> if (l.isNotBlank()) kept += l.trim().lowRoot() } } }
        runCatching { File(c.filesDir, "kbd_typos.txt").forEachLine { l -> val p = l.split(' '); if (p.size == 2) typos[p[0]] = p[1] } }
        runCatching { File(c.filesDir, "kbd_typo_seen.txt").forEachLine { l -> val p = l.split(' '); if (p.size == 2) typoSeen[p[0]] = p[1].toIntOrNull() ?: 1 } }
        // the capitals learned before (one stray shift made ordinary words start with a capital in the suggestions): cleared once
        if (!File(c.filesDir, "kbd_forms_fix").exists()) { File(c.filesDir, "kbd_forms.txt").delete(); File(c.filesDir, "kbd_forms_fix").writeText("1") }
        runCatching { File(c.filesDir, "kbd_forms.txt").forEachLine { l -> val p = l.split(' '); if (p.size == 2) forms[p[0]] = p[1] } }
        runCatching { File(c.filesDir, "kbd_pairs.txt").forEachLine { l -> val p = l.split(' '); if (p.size == 3) pairs.getOrPut(p[0]) { ConcurrentHashMap() }[p[1]] = p[2].toIntOrNull() ?: 1 } }
    }

    // how often each letter was typed (the heat map of the keyboard settings)
    private val keyCounts = ConcurrentHashMap<Char, Int>()
    fun keyCount(ch: Char) = keyCounts[ch] ?: 0
    /** Some of the slips learned (typed > meant), for the statistics. */
    fun someTypos(n: Int = 8): List<Pair<String, String>> = typos.entries.take(n).map { it.key to it.value }
    /** Numbers for the statistics page: learned words, learned typos, undone corrections, word pairs, letters typed. */
    fun stats(): List<Pair<String, Int>> = listOf("words" to user.size, "typos" to typos.size, "rejects" to rejects.size, "pairs" to pairs.values.sumOf { it.size }, "letters" to keyCounts.values.sum())

    private val saver = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "kbd-save").apply { priority = Thread.MIN_PRIORITY; isDaemon = true } }

    /** Writes what was learned. The five files are sorted and written on a thread of their own (this is called from the typing path every 25 words: on the main thread it stopped the keys); [force] writes at once. */
    fun saveUser(c: Context, force: Boolean = false) {
        if (dirty == 0 && !force) return
        dirty = 0
        if (force) { writeUser(c); return }
        // a long message makes many saves in a row (every 25 words), each one sorting and writing five files: one write follows a few seconds after the burst instead,
        // and it writes what is known by then (the typing after a long message was slow while those writes ran)
        if (!savePending.compareAndSet(false, true)) return
        saver.execute { try { Thread.sleep(4000) } catch (_: InterruptedException) {}; savePending.set(false); writeUser(c) }
    }
    private val savePending = java.util.concurrent.atomic.AtomicBoolean(false)

    private fun writeUser(c: Context) {
        runCatching {
            File(c.filesDir, "kbd_keys.txt").writeText(keyCounts.entries.joinToString("\n") { "${it.key} ${it.value}" })
            File(c.filesDir, "kbd_touch.txt").writeText(bias.entries.joinToString("\n") { "${it.key} ${it.value[0]} ${it.value[1]}" })
            File(c.filesDir, "kbd_user.txt").writeText(user.byValueDesc().take(8000).joinToString("\n") { "${it.key} ${it.value}" })
            File(c.filesDir, "kbd_forms.txt").writeText(forms.entries.take(2000).joinToString("\n") { "${it.key} ${it.value}" })
            File(c.filesDir, "kbd_pairs.txt").writeText(pairs.entries.flatMap { (a, m) -> m.entries.map { Triple(a, it.key, it.value) } }.sortedByDescending { it.third }.take(8000).joinToString("\n") { "${it.first} ${it.second} ${it.third}" })
        }
    }

    /** Forgets everything learned from the user (settings > factory settings, and the "Clear learned words" row). */
    fun forgetUser(c: Context) {
        user.clear(); pairs.clear(); forms.clear(); typos.clear(); dirty = 0
        File(c.filesDir, "kbd_user.txt").delete(); File(c.filesDir, "kbd_forms.txt").delete(); File(c.filesDir, "kbd_pairs.txt").delete(); File(c.filesDir, "kbd_typos.txt").delete(); File(c.filesDir, "kbd_banned.txt").delete(); banned.clear(); File(c.filesDir, "kbd_rejects.txt").delete(); rejects.clear(); File(c.filesDir, "kbd_keys.txt").delete(); keyCounts.clear()
    }

    /** Reads the learned data again from the files (after an import). */
    fun reloadUser(c: Context) {
        user.clear(); pairs.clear(); forms.clear(); typos.clear(); banned.clear(); bias.clear(); subReset()
        userLoaded = false; loadUser(c)
    }

    /** The words that count as learned: typed three times or more (or added by hand); a word seen once or twice is only a candidate and is not counted (the count used to be every word ever typed, up to the 8000 kept). */
    fun learnedCount() = user.keys.count { learned(it) }

    /** Words taken from another keyboard: each becomes a known word (counted three times, so it is not "corrected" away). */
    fun importUser(c: Context, words: List<String>) {
        if (!userLoaded) loadUser(c)
        words.forEach { w -> val l = w.lowRoot(); if (l !in banned && l !in forgot && (user[l] ?: 0) < 3) { user[l] = 3; nearClass[l] = 1 } }
        dirty = 1; saveUser(c)
    }

    /** A word the user finished: it counts towards the completions, and the pair with the word before it towards the next-word suggestions. */
    /** Learns the word with the two words before it (the pair key is "first_second"), so a word is judged by its two-word context. */
    fun learn(c: Context, prev2: String?, prev: String?, word: String) {
        learn(c, prev, word)
        if (!prev2.isNullOrEmpty() && !prev.isNullOrEmpty()) {
            val w = word.lowRoot()
            if (w.length >= 2 && w.none { it.isDigit() }) { val m = pairs.getOrPut(prev2.lowRoot() + "_" + prev.lowRoot()) { ConcurrentHashMap() }; m[w] = (m[w] ?: 0) + 1 }
        }
    }

    /** Names and other words the person writes with a capital in the middle of a sentence (Umut, Kıvanç, Şahin): lower case -> the way it was written. */
    private val forms = ConcurrentHashMap<String, String>()
    /** How often each word came with a capital in the middle of a sentence (this run). */
    private val capSeen = ConcurrentHashMap<String, Int>()
    /** The written form of a learned word ("umut" -> "Umut"), or the word itself. */
    fun form(w: String): String = forms[w.lowRoot()] ?: w

    fun learn(c: Context, prev: String?, word: String) {
        val w = word.lowRoot()
        // a blocked word is never learned again (it came back as a learned word after being typed a few times)
        if (w.length < 2 || w.any { it.isDigit() } || w in banned || w in forgot) return
        // behind another word and still capitalised: a name, so the suggestions give it its capital again
        // (a capital that comes back: one shift left on by mistake must not capitalise the word for ever)
        if (!prev.isNullOrEmpty() && word[0].isUpperCase() && word.drop(1).none { it.isUpperCase() } && w !in commonNames) {
            val n = (capSeen[w] ?: 0) + 1
            capSeen[w] = n
            if (n >= 3) forms[w] = word
        }
        // the learning mode: words (the vocabulary and the names), sentences (which word follows which), both, or nothing
        if (KeyboardPrefs.learnWords || (user[w] ?: 0) > 0) {
            val n = (user[w] ?: 0) + 1
            user[w] = n
            // a word no list holds, kept the third time: whether it is a form of a known word or a near miss of one is worked out once, off the typing path
            if (n >= LEARNED_AT && !nearClass.containsKey(w) && !inAnyLexicon(w)) classify(c, w)
        }
        if (KeyboardPrefs.learnPairs && !prev.isNullOrEmpty()) { val m = pairs.getOrPut(prev.lowRoot()) { ConcurrentHashMap() }; m[w] = (m[w] ?: 0) + 1 }
        if (++dirty >= 25) saveUser(c)
    }

    /** The words kept for the person, the most used first (the "Learned words" list of the settings). */
    fun userWords(): List<Pair<String, Int>> = user.entries.filter { learned(it.key) }.map { it.key to it.value }.sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })

    /** One learned word forgotten (and the pairs that lead to it). */
    fun removeUser(c: Context, w: String) {
        if (!userLoaded) loadUser(c)
        val k = w.lowRoot()
        user.remove(k); forms.remove(k); typos.entries.removeAll { it.value == k }
        pairs.values.forEach { it.remove(k) }
        // a word taken out of the learned words is never learned again by typing it (it can still be added by hand)
        forgot += k; runCatching { File(c.filesDir, "kbd_forgot.txt").writeText(forgot.joinToString("\n")) }
        dirty = 1; saveUser(c)
    }

    /** A word added by hand: known from now on (counted three times), so it is never "corrected" away. */
    fun addUser(c: Context, w: String) {
        val k = w.trim().lowRoot()
        if (k.length < 2 || k.any { it.isDigit() || it.isWhitespace() }) return
        if (!userLoaded) loadUser(c)
        if (forgot.remove(k)) runCatching { File(c.filesDir, "kbd_forgot.txt").writeText(forgot.joinToString("\n")) }
        user[k] = maxOf(user[k] ?: 0, 3); nearClass[k] = 1
        if (w.trim()[0].isUpperCase()) forms[k] = w.trim()
        dirty = 1; saveUser(c)
    }

    /** The learned words as plain text, one per line (the export), and the other way (the import). */
    fun exportUser(): String = userWords().joinToString("\n") { it.first }
    fun importText(c: Context, text: String): Int {
        val ws = text.lines().map { it.trim() }.filter { it.length in 2..30 && it.none { ch -> ch.isWhitespace() || ch.isDigit() } }
        importUser(c, ws); return ws.size
    }

    /** A word the person is known to use (a contact name, a word of the phone's dictionary): counted [times] times. */
    fun learnWord(word: String, times: Int) {
        val w = word.lowRoot()
        if (w.length < 2 || w.any { it.isDigit() } || w in banned || w in forgot) return
        user[w] = maxOf(user[w] ?: 0, times)
        // a word given on purpose (a contact, the phone's dictionary, a correction undone twice) is a word: no near-miss check
        if (times >= LEARNED_AT) nearClass[w] = 1
        dirty++
    }

    /** A written text (a message): its words and the pairs of words that follow each other count, as when they were typed. */
    fun learnText(c: Context, text: String) {
        if (!userLoaded) loadUser(c)
        var prev: String? = null
        for (raw in text.lowRoot().split(Regex("[^\\p{L}'’]+"))) {
            val w = raw.trim('\'', '’')
            if (w.length < 2 || w.length > 24 || w in banned || w in forgot) { prev = null; continue }
            user[w] = (user[w] ?: 0) + 1
            val p = prev
            if (p != null) { val m = pairs.getOrPut(p) { ConcurrentHashMap() }; m[w] = (m[w] ?: 0) + 1 }
            prev = w
        }
        dirty++
    }

    /** Word pairs of ordinary sentences (both languages): previous word -> next word -> how often. Smaller weight than the person's own pairs. */
    private val basePairs = ConcurrentHashMap<String, ConcurrentHashMap<String, Int>>()

    /** How much more likely [w] is right after [prev], from what the person wrote (0 when it never followed). */
    fun pairBoost(prev: String?, w: String, prev2: String? = null): Float {
        if (prev.isNullOrEmpty()) return 0f
        val lw = w.lowRoot()
        val n = pairs[prev.lowRoot()]?.get(lw) ?: 0
        // the two words before it count double: a longer context says more
        val t = if (!prev2.isNullOrEmpty()) pairs[prev2.lowRoot() + "_" + prev.lowRoot()]?.get(lw) ?: 0 else 0
        val b = basePairs[prev.lowRoot()]?.get(lw) ?: 0
        if (n == 0 && t == 0 && b == 0) return 0f
        return (if (n > 0) 1.5f + ln(1f + n) * 1.2f else 0f) + (if (t > 0) 2f + ln(1f + t) * 2f else 0f) + (if (b > 0) .8f + ln(1f + b) * .7f else 0f)
    }

    /** A random common word of the language (4 to 9 letters) for the typing practice. */
    fun practiceWord(code: String): String? {
        val lx = lexes[d(code)] ?: return null
        val top = lx.words.indices.sortedByDescending { lx.score[it] }.take(6000).map { lx.words[it] }.filter { it.length in 4..9 && it.all { c -> c.isLetter() } }
        return top.randomOrNull()
    }

    private val shortWords = setOf("bir", "bu", "ne", "de", "da", "mi", "mı", "mu", "mü", "ve", "ki", "ben", "sen", "çok", "her", "şu", "o",
        "a", "i", "an", "as", "at", "be", "by", "do", "go", "he", "if", "in", "is", "it", "me", "my", "no", "of", "on", "or", "so", "to", "up", "us", "we")

    /** Two words typed without the space between them ("birdahaki"): the split whose two parts are known words and likeliest together, or null. */
    fun splitWords(code: String, w: String, own: Float = 0f, minPart: Int = KeyboardPrefs.splitMin): String? {
        if (!KeyboardPrefs.splitOn) return null
        val mp = minPart.coerceIn(2, 8)
        if (w.length < mp * 2 || w.length < 5 || w.length > 24) return null
        // a word of the list, an inflected form of one, or a learned word is never split
        if (own > 0f || isWord(code, w)) return null
        // a Turkish word with endings ("baksana", "gelsene", "yapsalar") is one word, whether or not its base made the list
        if (d(code) == "tr" && trSuffixed(w)) return null
        var best: String? = null; var bestScore = -1f
        fun pair(a: String, b: String) {
            // every part is a word of three letters or more, and the last one is not an ending (siz, den, nin...): "dikkatsiz" and "olandan" are one word
            // never a part shorter than four letters ("sıfırlayınca" is not "sıfır layınca"), and both parts real words of the list (a learned word does not count)
            if (a.length < mp || b.length < mp || endingLike(b)) return
            // a short part (under four letters, when the setting allows it) only splits off a common short word ("bir", "ben", "çok"), never a piece
            if ((a.length < 4 && a !in shortWords) || (b.length < 4 && b !in shortWords)) return
            if (!inLexicon(code, a) || !inLexicon(code, b)) return
            // both parts must be common words (a brand or a rare word that happens to split is left alone). The cheap look-up goes first: a word of the list scores
            // at once, and only then is the (slow) check of inflected Turkish forms asked, so a long run-together word no longer takes a long time
            if (score(code, a) < 8f || score(code, b) < 8f) return
            if (!isWord(code, a) || !isWord(code, b)) return
            val sc = minOf(score(code, a), score(code, b)) + (a.length + b.length) * .05f
            // a word of the list itself is split only when its parts are far likelier than it is ("birdaha" 6, "bir" and "daha" 13): a real word stays
            if (minOf(score(code, a), score(code, b)) < own + 4f) return
            if (own > 0f && (own >= 7.5f || minOf(score(code, a), score(code, b)) < 11f)) return
            if (sc > bestScore) { bestScore = sc; best = "$a $b" }
        }
        for (i in 1 until w.length) pair(w.substring(0, i), w.substring(i))
        // a letter typed in place of the space, one of the keys under the thumb (z x c v b n m): "selamncanım" is "selam canım"
        for (i in maxOf(3, mp) until w.length - 2) if (w[i] in "zxcvbnm") pair(w.substring(0, i), w.substring(i + 1))
        if (best != null) return best
        // three words run together ("bugünhavaçok"): each part a common word of three letters or more (or one of the short ones)
        if (w.length < maxOf(12, mp * 3)) return null
        fun ok(x: String) = x.length >= maxOf(4, mp) && score(code, x) >= 9f && inLexicon(code, x)
        var bestSc = -1f
        for (i in 4 until w.length - 7) for (j in i + 4 until w.length - 3) {
            val a = w.substring(0, i); val b = w.substring(i, j); val c = w.substring(j)
            if (!ok(a) || !ok(b) || !ok(c) || c in chainSet) continue
            val sc = minOf(score(code, a), score(code, b), score(code, c))
            if (sc < own + 4f || (own > 0f && (own >= 7.5f || sc < 11f))) continue
            if (sc > bestSc) { bestSc = sc; best = "$a $b $c" }
        }
        return best
    }

    /** Words that are also Turkish endings: the imperative -sana/-sene, -salar/-seler, the question -mısın, the person endings. Never split off as a word of their own. */
    private val endingWords = setOf("sana", "sene", "sanıza", "senize", "sanız", "seniz", "salar", "seler", "salardı", "selerdi", "sınız", "siniz", "sunuz", "sünüz",
        "mısın", "misin", "musun", "müsün", "mısınız", "misiniz", "musunuz", "müsünüz", "mıyım", "miyim", "muyum", "müyüm", "mıyız", "miyiz", "muyuz", "müyüz",
        "dır", "dir", "dur", "dür", "tır", "tir", "tur", "tür", "lar", "ler", "ları", "leri", "daki", "deki", "dan", "den", "tan", "ten", "sın", "sin", "sun", "sün")

    /** One of the short everyday words ("bir", "ben", "çok", "the") that a split may leave on its own. */
    fun isShortWord(w: String): Boolean = w.lowercase(Locale("tr", "TR")) in shortWords

    /** An ending (or a word that is also one), which a split must never leave standing alone: "baksana" is not "bak sana". */
    fun endingLike(w: String): Boolean { val l = w.lowercase(Locale("tr", "TR")); return l in endingWords || l in chainSet }

    /** A Turkish word with endings on a base of the lists (also the imperative and conditional forms the ending table leaves out, -sana, -sene, -salar). */
    fun trSuffixed(w: String): Boolean {
        val l = w.lowercase(Locale("tr", "TR"))
        if (trKnown(l)) return true
        val lx = lexes["tr"] ?: return false
        for (e in endingWords) if (e.length >= 3 && l.length - e.length >= 2 && l.endsWith(e)) {
            val base = l.dropLast(e.length)
            if (harmony(base, e) && (trBaseWord(lx, base) || trKnown(base))) return true
        }
        return false
    }

    /** A word of either language (the word lists, the endings, or a word the person already uses). */
    /** Whether [a] is one slip from [b] (a neighbouring key, an accent, a swap, a letter more or less). */
    fun similar(a: String, b: String): Boolean {
        if (a.length > 30 || b.length > 30) return false
        return distance(a, b, 1.05f, FloatArray(32), FloatArray(32), FloatArray(32)) <= 1.05f
    }

    /** Two slips apart: the word deleted whole and typed again may differ by more than one letter. */
    fun similarLoose(a: String, b: String): Boolean {
        if (a.length > 30 || b.length > 30 || a.length < 4) return false
        return distance(a, b, 2.2f, FloatArray(32), FloatArray(32), FloatArray(32)) <= 2.1f
    }

    /** The score a word has in the word list itself (not the learned words), 0 when it is not in it. */
    fun baseScore(code: String, w: String): Float { val lx = lexes[d(code)] ?: return 0f; return lx.index[w]?.let { lx.score[it] } ?: 0f }
    fun rejectCount(typed: String, corrected: String) = rejects[typed + ">" + corrected] ?: 0
    /** [b] is [a] with two neighbouring letters swapped. */
    fun isSwap(a: String, b: String): Boolean {
        if (a.length != b.length || a.length < 2 || a == b) return false
        val i = a.indices.first { a[it] != b[it] }
        return i + 1 < a.length && a[i] == b[i + 1] && a[i + 1] == b[i] && a.substring(i + 2) == b.substring(i + 2)
    }

    fun isKnown(w: String): Boolean = isWord("tr", w) || isWord("en", w)

    // ---- abbreviations and chemical names (assets/kbd/abbr.txt): a light knowledge that keeps them from being "corrected", and gives the capitals back ----
    private val abbr = ConcurrentHashMap<String, String>()
    private val abbrWords = ConcurrentHashMap.newKeySet<String>()
    private fun abbrKey(w: String) = w.map { when (it) { 'İ', 'I', 'ı' -> 'i'; 'Ü', 'ü' -> 'u'; 'Ö', 'ö' -> 'o'; 'Ş', 'ş' -> 's'; 'Ç', 'ç' -> 'c'; 'Ğ', 'ğ' -> 'g'; else -> it.lowercaseChar() } }.joinToString("")
    private fun loadAbbr(c: Context) {
        if (abbr.isNotEmpty()) return
        runCatching { c.assets.open("kbd/abbr.txt").bufferedReader().useLines { ls -> ls.forEach { l -> val w = l.trim(); if (w.isNotEmpty()) { abbr[abbrKey(w)] = w; if (w.none { it.isUpperCase() }) abbrWords += w.lowercase(Locale("tr", "TR")) } } } }
    }
    /** The way an abbreviation or a formula is written (TBMM, TÜBİTAK, NaCl, H2O) when [typed] is it typed in small letters; null for anything else (and for ordinary words that look like one: ram, pin). */
    fun abbrFix(typed: String): String? {
        if (typed.length < 3) return null
        val canon = abbr[abbrKey(typed)] ?: return null
        if (canon == typed || canon.none { it.isUpperCase() }) return null
        val l = typed.lowRoot()
        val real = (lexes["tr"]?.index?.containsKey(l) == true) || (lexes["en"]?.index?.containsKey(l) == true)
        if (real) return null
        // an abbreviation that is also an ordinary word in small letters (İYİ, the party, is "iyi"): never put in for the word
        val tr = Locale("tr", "TR")
        if (isKnown(canon.lowercase(tr)) || isKnown(canon.lowRoot()) || canon.lowercase(tr) in kept) return null
        // a Turkish letter typed that the abbreviation does not have ("iyı" is a slip of "iyi", not İYİ)
        if (typed.any { it in "ıçğöşü" } && typed.lowercase(tr) != canon.lowercase(tr)) return null
        return canon
    }
    /** The word list's own score of [w] (ln of its count), 0 when the list does not have it; what the person typed does not count here. */
    fun lexScore(code: String, w: String): Float { val lx = lexes[d(code)] ?: return 0f; return lx.index[w.lowRoot()]?.let { lx.score[it] } ?: 0f }

    /** How often the person wrote [w] (the learned words; typos left uncorrected are learned too, so this is a hint, not proof of a word). */
    fun userCount(w: String): Int { val l = w.lowRoot(); return if (inAnyLexicon(l) || learned(l)) user[l] ?: 0 else 0 }

    /** A word of the built-in list (or, in Turkish, a listed base with its endings): learned words do not count here. */
    fun inLexicon(code: String, w: String): Boolean {
        val lang = d(code); val l = w.lowRoot()
        return lexes[lang]?.index?.containsKey(l) == true || (lang == "tr" && trKnown(l))
    }

    /** How often a word that no list holds must be typed before it counts as a word (twice made a slip such as "napçaz" a word after two mistakes; an explicit keep or an added word is counted three or more at once). */
    private const val LEARNED_AT = 3
    /** A near miss of a listed word ("dğzelt" for "düzelt") must be kept this many times before it counts: it looks like a slip. */
    private const val LEARNED_NEAR = 30
    /** The cost of a letter too many or too few beside its double or a neighbouring key (measured on a person's own chat: 0.5 corrected the most and changed the fewest right words). */
    private const val LOOSE_INDEL = .5f

    /** Words the person took out of the learned words: never learned again by typing. */
    private val forgot: MutableSet<String> = ConcurrentHashMap.newKeySet()
    /** Unlisted words kept three times: 1 a word of its own (a name, a new word, a form of a listed word), 2 a near miss of a listed word (likely a slip). */
    private val nearClass = ConcurrentHashMap<String, Int>()

    /** A word the person's typing made a word: a listed word typed, or an unlisted one kept three times (eight when it is a near miss of a listed word). */
    fun learned(w: String): Boolean {
        val n = user[w] ?: return false
        if (n < LEARNED_AT || w in banned) return false
        // 3: one letter off a common word ("bşr", "eşy"): a slip however often it was typed, never a word of the person's
        return when (nearClass[w]) { 1 -> true; 2 -> n >= LEARNED_NEAR; 3 -> false; else -> inAnyLexicon(w) || n >= LEARNED_NEAR }
    }

    private fun inAnyLexicon(w: String): Boolean = lexes.values.any { it.index.containsKey(w) } || (lexes["tr"] != null && trKnown(w))

    /** The edit likeness of two words, 0..100 (letters that need no change, of the longer word). */
    private fun likeness(a: String, b: String): Int {
        val d = distance(a, b, 3f, FloatArray(32), FloatArray(32), FloatArray(32))
        return (100f * (1f - d / maxOf(a.length, b.length).toFloat())).toInt().coerceIn(0, 100)
    }

    /**
     * Sorts a word kept three times that no list holds: at least the "dictionary match" share (85% by default) like a listed word, it is a form of that word and counts at once;
     * nearer than that but still close (a letter or two off), it is a near miss and must be kept more often; nothing near, it is a new word (a name) and counts at once.
     */
    private fun classify(c: Context, w: String) {
        if (w.length < 3 || w.length > 30) { nearClass[w] = 1; return }
        saver.execute {
            runCatching {
                val near = (lexes.keys.toList()).flatMap { lang -> correctAll(lang, w, 2.1f, null) }.filter { it.word != w }
                val best = near.maxOfOrNull { likeness(w, it.word) } ?: 0
                // only a word that is like no listed word is a word of its own (a name, a new word); one that is close to a listed word is a slip of it
                // (a close one counted at once as "a form of the word" before, so the person's slips were learned the third time they were typed)
                nearClass[w] = if (slipOfCommon(w)) 3 else if (best < 55) 1 else 2
                File(c.filesDir, "kbd_near.txt").writeText(nearClass.entries.take(6000).joinToString("\n") { "${it.key} ${it.value}" })
            }
        }
    }

    /** A word just written was taken back (deleted, or opened again and changed): one keeping less. A listed word is left alone. */
    fun unlearn(w0: String) {
        val w = w0.lowRoot()
        if (w.length < 2 || inAnyLexicon(w)) return
        val n = (user[w] ?: return) - 1
        if (n <= 0) user.remove(w) else user[w] = n
        dirty++
    }

    /**
     * Once: the learned words that are neither a word of the lists (with the cleaned base list and the Turkish endings) nor a name kept with its capital are dropped
     * (an older version learned every slip typed three times: "aöık", "dğxelt"). They come back only by being kept again.
     */
    private fun cleanLearnedOnce(c: Context) {
        cleanV2(c)
        cleanSlipsOnce(c)
        cleanSlipsV4(c)
    }

    /**
     * Once more, with this version: every learned word no list holds that is one or two letters from a listed word is a kept slip ("keşime", "kırma" mistyped) and goes,
     * however often it was typed; names and words like no listed word stay, and so do the names kept with their capital and the abbreviations.
     */
    private fun cleanSlipsOnce(c: Context) {
        if (lexes["tr"] == null || File(c.filesDir, "kbd_clean_v5").exists()) return
        if (!KeyboardPrefs.langList().map { KeyboardLayouts.dict(it) }.all { lexes.containsKey(it) }) return
        if (!userLoaded) loadUser(c)
        File(c.filesDir, "kbd_clean_v5").writeText("0")
        saver.execute {
            runCatching {
                uncancelled {
                    val langs = lexes.keys.toList()
                    val gone = user.keys.filter { w ->
                        !inAnyLexicon(w) && !forms.containsKey(w) && w !in abbrWords && w !in properNouns && w !in seedWords && w !in commonNames && w !in kept && w.length >= 3 &&
                            langs.any { lang -> correctAll(lang, w, 2.1f, null).any { it.word != w && likeness(w, it.word) >= 55 } }
                    }
                    gone.forEach { user.remove(it); nearClass[it] = 2 }
                    pairs.values.forEach { m -> gone.forEach { m.remove(it) } }
                    typos.entries.removeAll { (_, t) -> !inAnyLexicon(t) }
                    File(c.filesDir, "kbd_typos.txt").writeText(typos.entries.take(4000).joinToString("\n") { "${it.key} ${it.value}" })
                    File(c.filesDir, "kbd_near.txt").writeText(nearClass.entries.take(6000).joinToString("\n") { "${it.key} ${it.value}" })
                    File(c.filesDir, "kbd_clean_v5").writeText("${gone.size}")
                    dirty = 1; writeUser(c)
                }
            }
        }
    }

    // the 3000 most used Turkish words: a word no list holds that is one letter off one of these is a slip of it, not a word
    @Volatile private var topTr: Set<String> = emptySet()
    private fun commonWords(): Set<String> {
        if (topTr.isNotEmpty()) return topTr
        val lx = lexes["tr"] ?: return emptySet()
        return lx.words.indices.sortedByDescending { lx.score[it] }.take(3000).map { lx.words[it] }.toHashSet().also { topTr = it }
    }

    /** One letter more, less, swapped or changed off one of the most used words ("bşr" for "bir", "eşy" for "şey", "falaj" for "falan"). */
    fun slipOfCommon(w: String): Boolean {
        // the lists only, not the endings: "falna" reads as fal + na to them, and is still "falan" typed wrong
        if (w.length < 3 || lexes.values.any { it.index.containsKey(w) } || w in abbrWords || w in properNouns || w in seedWords || w in commonNames || forms.containsKey(w)) return false
        val top = commonWords(); if (top.isEmpty()) return false
        for (i in w.indices) if (w.removeRange(i, i + 1) in top) return true
        for (i in 0 until w.length - 1) if (w.substring(0, i) + w[i + 1] + w[i] + w.substring(i + 2) in top) return true
        val letters = "abcçdefgğhıijklmnoöprsştuüvyzqwx"
        for (i in 0..w.length) for (ch in letters) {
            if (i < w.length && ch != w[i] && (w.substring(0, i) + ch + w.substring(i + 1)) in top) return true
            if ((w.substring(0, i) + ch + w.substring(i)) in top) return true
        }
        return false
    }

    /** Once: the learned "words" that are slips of the most used ones ("bşr" typed ninety times was learned and then never corrected) are dropped and kept from coming back. */
    private fun cleanSlipsV4(c: Context) {
        if (lexes["tr"] == null || File(c.filesDir, "kbd_clean_v4").exists()) return
        if (!KeyboardPrefs.langList().map { KeyboardLayouts.dict(it) }.all { lexes.containsKey(it) }) return
        if (!userLoaded) loadUser(c)
        File(c.filesDir, "kbd_clean_v4").writeText("0")
        saver.execute {
            runCatching {
                uncancelled {
                    val gone = user.keys.filter { slipOfCommon(it) }
                    gone.forEach { user.remove(it); nearClass[it] = 3 }
                    pairs.values.forEach { m -> gone.forEach { m.remove(it) } }
                    File(c.filesDir, "kbd_near.txt").writeText(nearClass.entries.take(6000).joinToString("\n") { "${it.key} ${it.value}" })
                    File(c.filesDir, "kbd_clean_v4").writeText("${gone.size}")
                    dirty = 1; writeUser(c)
                }
            }
        }
    }

    private fun cleanV2(c: Context) {
        // only once every language's list is in (an English word must not go for want of the English list)
        if (lexes["tr"] == null || File(c.filesDir, "kbd_clean_v2").exists()) return
        if (!KeyboardPrefs.langList().map { KeyboardLayouts.dict(it) }.all { lexes.containsKey(it) }) return
        if (!userLoaded) loadUser(c)
        runCatching {
            // a word kept ten times or more (a name, a word of the person's own) stays
            val gone = user.keys.filter { w -> (user[w] ?: 0) < 10 && !inAnyLexicon(w) && !forms.containsKey(w) && w !in abbrWords && w !in properNouns && w !in seedWords }
            gone.forEach { user.remove(it) }
            // the learned slips that lead to no word go too
            typos.entries.removeAll { (_, t) -> !inAnyLexicon(t) }
            File(c.filesDir, "kbd_typos.txt").writeText(typos.entries.take(4000).joinToString("\n") { "${it.key} ${it.value}" })
            File(c.filesDir, "kbd_clean_v2").writeText("${gone.size}")
            dirty = 1; saveUser(c)
        }
    }

    fun isWord(code: String, w: String): Boolean {
        val lang = d(code)
        val l = w.lowRoot()
        // a word the person blocked is a slip of theirs, never a word: it is corrected like any other typo
        if (l in banned) return false
        return lexes[lang]?.index?.containsKey(l) == true || learned(l) || spellKnown(lang, l) || (lang == "tr" && trKnown(l)) || (lang == "en" && enKnown(l)) || l in abbrWords
    }

    /** A word the keyboard learned from the person that no word list of the language holds (and no ending explains): it may be a slip that was kept, so the bar marks it. */
    fun suspect(code: String, w: String): Boolean {
        val l = w.trim('"').lowRoot()
        // a word of four letters or more that the person has typed, that no list knows (a listed word, an ending explains it, a name, an abbreviation)...
        if (l.length < 4 || (user[l] ?: 0) <= 0) return false
        val lang = d(code)
        // (a list that is not read yet says nothing: nothing is marked then)
        if (lexes[lang]?.index == null) return false
        if (lexes[lang]?.index?.containsKey(l) == true || l in abbrWords || l in properNouns || l in commonNames) return false
        if (lang == "tr" && trKnown(l)) return false
        // ...and that is one slip away from a listed word: that is what a kept mistake looks like (a word that is only unlisted, a name, a new word, gets no mark)
        return correct(code, l, 1.05f).any { it.word != l && it.cost <= 1.05f }
    }

    private fun score(code: String, w: String): Float {
        val lang = d(code)
        val lx = lexes[lang]
        val base = lx?.index?.get(w)?.let { lx.score[it] } ?: 0f
        // the words this person wrote weigh more than the language's own list, but only a real word (a listed one) or a learned one: a word typed once or twice
        // that no list knows is most often a slip, and it must not stand before the real words
        val u = if (base > 0f || learned(w)) (user[w] ?: 0) else 0
        return maxOf(base, if (u > 0) 9f + ln(1f + u) * 2.2f else 0f) + if (u > 0) 1.5f else 0f
    }

    /** Words that start with [prefix] (lowercase), the likeliest first. */
    fun complete(code: String, prefix: String, n: Int): List<Cand> {
        val lang = d(code)
        val out = ArrayList<Cand>()
        val lx = lexes[lang]
        if (lx != null) {
            var lo = 0; var hi = lx.sorted.size
            while (lo < hi) { val mid = (lo + hi) ushr 1; if (lx.words[lx.sorted[mid]] < prefix) lo = mid + 1 else hi = mid }
            var i = lo; var seen = 0
            while (i < lx.sorted.size && seen < 4000) {
                val w = lx.words[lx.sorted[i]]
                if (!w.startsWith(prefix)) break
                out += Cand(w, lx.score[lx.sorted[i]] - 0.35f * (w.length - prefix.length), 0f); i++; seen++
            }
        }
        user.forEach { (w, _) -> if (w.startsWith(prefix) && learned(w) && out.none { it.word == w }) out += Cand(w, score(lang, w) - 0.35f * (w.length - prefix.length), 0f) }
        // a blocked word is gone from every list, not only from the ones that remembered to ask
        return out.filter { !isBanned(it.word) }.sortedByDescending { it.score }.take(n)
    }

    /** Words close to [typed] (lowercase): the typed word itself when it is one, and the ones a typo or a missing accent away. */
    fun correct(code: String, typed: String, maxCost: Float, tc: TouchCtx? = null): List<Cand> {
        // the same word read again a moment later (the stems of a Turkish word are the typed word's own beginnings, asked for again by every key) is answered from the last reading;
        // the touches that count are the first ones, so a word being typed keeps its key while only a letter is added to its end
        val key = StringBuilder(typed.length + 24).append(d(code)).append('|').append(typed).append('|').append(maxCost).append('|')
            .append(if (tc == null) 0 else tc.pts.take(typed.length).hashCode()).toString()
        val now = System.currentTimeMillis()
        stemCache[key]?.let { (at, list) -> if (now - at < 4000L) return list }
        var out = correctAll(code, typed, maxCost, tc).filter { !isBanned(it.word) }
        // the space bar missed: a letter just above it (c, v, b, n) typed where a space was meant joins two words into one ("açılanvekran" for "açılan ekran");
        // when the typed word is none and both sides of such a letter are words, the two words are offered (and mended to) with the space back in
        val tl = typed.lowRoot()
        val mp = maxOf(4, KeyboardPrefs.splitMin)
        if (KeyboardPrefs.splitOn && tl.length >= mp * 2 + 1 && !isWord(code, tl) && (out.isEmpty() || out.first().cost > .35f)) {
            val splits = (mp..tl.length - mp - 1).filter { tl[it] in "cvbn" }.mapNotNull { i ->
                val a = tl.substring(0, i); val b = tl.substring(i + 1)
                if (a.length >= mp && b.length >= mp && !endingLike(b) && inLexicon(code, a) && inLexicon(code, b)) Cand("$a $b", minOf(score(code, a), score(code, b)), .25f) else null
            }
            if (splits.isNotEmpty()) out = (splits.sortedByDescending { it.score } + out).take(maxOf(out.size, 1) + splits.size)
        }
        // a reading that was stopped by the next key is not kept (it is cut short)
        if (!cancelled()) { if (stemCache.size > 96) stemCache.clear(); stemCache[key] = now to out }
        return out
    }

    private val stemCache = ConcurrentHashMap<String, Pair<Long, List<Cand>>>()

    /**
     * Words whose beginning is near what was typed (a slip in the first letters of a longer word: "keşime" for "kelimeler"): the typed letters are matched against the
     * beginning of each listed word that starts like them, the rest of the word is free. Without it a word with a slip had no completion at all until the person deleted
     * back to the slip, and then the right word was there at once. Only listed words (never a learned slip).
     */
    fun fuzzyComplete(code: String, typed: String, maxCost: Float, n: Int): List<Cand> {
        val lang = d(code)
        val lx = lexes[lang] ?: return emptyList()
        val t = typed.lowRoot()
        if (t.length < 4 || t.length > 24) return emptyList()
        val key = "fz|$lang|$t|$maxCost"
        val now = System.currentTimeMillis()
        stemCache[key]?.let { (at, list) -> if (now - at < 4000L) return list.take(n) }
        val f0 = foldc(t[0])
        val m = t.length
        val prev = FloatArray(m + 3); val cur = FloatArray(m + 3)
        val out = ArrayList<Cand>()
        var count = 0
        for (ch in "abcdefghijklmnopqrstuvwxyzçğıöşü") {
            if (foldc(ch) != f0) continue
            val pre = ch.toString()
            var lo = 0; var hi = lx.sorted.size
            while (lo < hi) { val mid = (lo + hi) ushr 1; if (lx.words[lx.sorted[mid]] < pre) lo = mid + 1 else hi = mid }
            var i = lo
            while (i < lx.sorted.size) {
                val idx = lx.sorted[i]; val w = lx.words[idx]; i++
                if (w.isEmpty() || w[0] != ch) break
                if ((++count and 1023) == 0 && cancelled()) return emptyList()
                if (w.length < m || w == t || isBanned(w)) continue
                // edit cost of the typed letters against the first m-1..m+1 letters of the word (rows: the word's letters, columns: the typed ones)
                val cols = minOf(w.length, m + 1)
                for (j in 0..m) prev[j] = j.toFloat()
                var bestEnd = if (m <= 0) 0f else Float.MAX_VALUE
                var dead = false
                for (r in 1..cols) {
                    cur[0] = r.toFloat()
                    var rowMin = cur[0]
                    for (j in 1..m) {
                        val v = minOf(prev[j] + 1f, cur[j - 1] + 1f, prev[j - 1] + sub(t[j - 1], w[r - 1]))
                        cur[j] = v; if (v < rowMin) rowMin = v
                    }
                    if (r >= m - 1 && cur[m] < bestEnd) bestEnd = cur[m]
                    if (rowMin > maxCost) { dead = true; break }
                    System.arraycopy(cur, 0, prev, 0, m + 1)
                }
                if (dead || bestEnd > maxCost || bestEnd <= 0f) continue
                out += Cand(w, lx.score[idx] - 4f * bestEnd - 0.2f * (w.length - m), bestEnd)
            }
        }
        val res = out.sortedByDescending { it.score }.distinctBy { it.word }.take(8)
        if (!cancelled()) { if (stemCache.size > 96) stemCache.clear(); stemCache[key] = now to res }
        return res.take(n)
    }

    /** Every word within [maxCost] of [typed], the likeliest first (one pass over the list: a caller that needs a near and a wider reach reads both from it). */
    fun correctAll(code: String, typed: String, maxCost: Float, tc: TouchCtx? = null): List<Cand> {
        val lang = d(code)
        val lx = lexes[lang] ?: return emptyList()
        val t = typed
        // (a word of one or two letters has no near words: it is what was typed)
        if (t.length < 3) return emptyList()
        val best = ArrayList<Cand>()
        val d0 = FloatArray(32); val d1 = FloatArray(32); val d2 = FloatArray(32)
        val f0 = foldc(t[0]); val f1 = if (t.length > 1) foldc(t[1]) else f0
        val tt = if (tc != null && t.length < 31) TouchTab(tc, t.length) else null
        // a letter more or less costs 1: a word that many letters longer or shorter than the reach is out of it, and is not read at all
        val span = minOf(2, maxCost.toInt())
        fun consider(w: String, base: Float) {
            if (abs(w.length - t.length) > span || w.length > 28) return
            // a typo is rarely on the first letter: the word starts like the typed one, with a neighbour key, or is one letter longer or shorter at the start
            if (t.length >= 3) { val w0 = foldc(w[0]); if (w0 != f0 && w0 != f1 && !near(w[0], t[0]) && !(w.length > 1 && foldc(w[1]) == f0)) return }
            val cost = distance(t, w, maxCost, d0, d1, d2, tt)
            if (cost > maxCost) return
            best += Cand(w, base - 4f * cost, cost)
        }
        var n = 0
        for (len in maxOf(1, t.length - span)..minOf(28, t.length + span)) {
            // the first letter of a word within reach: the typed one (accent-free), the second one (a letter was dropped before it), or a key next to the first
            val firsts = HashSet<Char>(); firsts += f0; firsts += f1
            for (ch in "abcdefghijklmnopqrstuvwxyzçğıöşü") if (near(ch, t[0])) firsts += foldc(ch)
            for (ch in firsts) lx.byFirst[len][ch]?.let { ids -> for (i in ids) { if ((++n and 1023) == 0 && cancelled()) return emptyList(); consider(lx.words[i], lx.score[i]) } }
            // a word that has one more letter at the start ("ello" for "hello"): its second letter is the typed first one
            lx.bySecond[len][f0]?.let { ids -> for (i in ids) { if (foldc(lx.words[i][0]) in firsts) continue; if ((++n and 1023) == 0 && cancelled()) return emptyList(); consider(lx.words[i], lx.score[i]) } }
        }
        // the person's own words that the list does not hold (a listed word was read above)
        user.forEach { (w, _) -> if (w.isNotEmpty() && !lx.index.containsKey(w) && learned(w)) consider(w, score(lang, w)) }
        return best.sortedByDescending { it.score }
    }

    // ---- Turkish endings ---------------------------------------------------------------------------------------------------------------------------
    // The lists hold the base words; an inflected word ("yanlışlıkları") is a base word with a chain of endings. A typed word counts as known when it splits
    // into a known base and a chain of endings, and a mistyped one is mended on both sides: the base word by the typo cost, the ending to the nearest chain.

    private val endings = listOf("lar", "ler", "ım", "im", "um", "üm", "ın", "in", "un", "ün", "ı", "i", "u", "ü", "a", "e", "da", "de", "ta", "te", "dan", "den", "tan", "ten",
        "nın", "nin", "nun", "nün", "ya", "ye", "yı", "yi", "yu", "yü", "lı", "li", "lu", "lü", "sız", "siz", "suz", "süz", "ki", "ken", "mış", "miş", "muş", "müş",
        "dı", "di", "du", "dü", "tı", "ti", "tu", "tü", "yor", "ıyor", "iyor", "uyor", "üyor", "acak", "ecek", "mak", "mek", "ma", "me", "m", "n", "k", "nız", "niz", "nuz", "nüz",
        "ız", "iz", "uz", "üz", "lık", "lik", "luk", "lük", "cı", "ci", "cu", "cü", "çı", "çi", "çu", "çü", "la", "le", "ca", "ce", "ça", "çe", "dır", "dir", "dur", "dür",
        "tır", "tir", "tur", "tür", "sın", "sin", "sun", "sün", "sı", "si", "su", "sü", "nı", "ni", "nu", "nü", "na", "ne", "nda", "nde", "ndan", "nden", "mız", "miz", "muz", "müz",
        "ları", "leri", "larım", "lerim", "ımız", "imiz", "dım", "dim", "tım", "tim", "dık", "dik", "tık", "tik", "sa", "se", "mı", "mi", "mu", "mü", "bil", "ebil", "abil", "madı", "medi",
        // more of the ordinary endings: the person and the copula (-yım, -sınız, -ydı, -ymış, -ysa), the tenses, the participles and the links between clauses
        "yım", "yim", "yum", "yüm", "yız", "yiz", "yuz", "yüz", "sınız", "siniz", "sunuz", "sünüz", "ydı", "ydi", "ydu", "ydü", "ymış", "ymiş", "ymuş", "ymüş", "ysa", "yse",
        "ır", "ir", "ur", "ür", "ar", "er", "maz", "mez", "ınca", "ince", "unca", "ünce", "yınca", "yince", "yunca", "yünce", "yıp", "yip", "yup", "yüp", "yarak", "yerek", "arak", "erek", "ıp", "ip", "up", "üp", "dığı", "diği", "duğu", "düğü", "tığı", "tiği",
        "acağ", "eceğ", "ayım", "eyim", "alım", "elim", "daki", "deki", "taki", "teki", "mıştı", "mişti", "muştu", "müştü", "mıştır", "miştir", "ıyordu", "iyordu", "uyordu", "üyordu",
        "dığım", "diğim", "ası", "esi", "ışı", "işi", "uşu", "üşü", "ıcı", "ici", "ucu", "ücü", "gın", "gin", "gun", "gün", "ğı", "ği", "ğu", "ğü",
        // the spoken forms of everyday writing: yapıyom, geliyon, gidiyoz, yapıcam, gitçem, görüşmicem
        "yom", "yon", "yoz", "ıyom", "iyom", "uyom", "üyom", "ıyon", "iyon", "uyon", "üyon", "ıyoz", "iyoz", "uyoz", "üyoz", "cam", "cem", "caz", "cez", "çam", "çem", "çaz", "çez",
        "ıcam", "icem", "ucam", "ücem", "ıcaz", "icez", "mıcam", "micem", "mıcaz", "micez", "mıyom", "miyom", "muyom", "müyom", "mıyon", "miyon",
        "micam", "mıcem", "micaz", "mıcez", "mucam", "mücem", "amıyom", "emiyom", "amıyon", "emiyon", "amıyoz", "emiyoz", "amıcam", "emicem")
    private val common = listOf("lar", "ler", "ı", "i", "u", "ü", "ın", "in", "da", "de", "dan", "den", "a", "e", "ya", "ye", "lı", "li", "sız", "siz", "ım", "im", "mız", "miz", "ları", "leri", "ki", "la", "le", "lık", "lik", "yor", "mak", "mek")

    /** Endings by length: single ones, two in a row, and three in a row from the common ones. */
    private val chains: Array<List<String>> by lazy {
        val set = LinkedHashSet<String>()
        set += ""
        endings.forEach { set += it }
        for (a in endings) for (b in endings) if (a.length + b.length <= 9) set += a + b
        for (a in common) for (b in common) for (c in common) if (a.length + b.length + c.length <= 9) set += a + b + c
        val by = Array(10) { ArrayList<String>() }
        set.forEach { if (it.length < 10) by[it.length] += it }
        Array(10) { by[it] }
    }
    private val chainSet: Set<String> by lazy { chains.flatMap { it }.toHashSet() }

    /** The ending chains by their first letter and by their first two, the shorter ones first: for completing a word as its endings are typed. */
    private val chainsBy1: Map<Char, List<String>> by lazy { chains.flatMap { it }.filter { it.isNotEmpty() }.groupBy { it[0] } }
    private val chainsBy2: Map<String, List<String>> by lazy { chains.flatMap { it }.filter { it.length >= 2 }.groupBy { it.substring(0, 2) } }

    /**
     * Completions of a Turkish word typed with its endings ("kitaplarımı" from "kitaplarım", "gelecekler" from "gelecek"): the list holds the base words only,
     * so a long inflected word had nothing that began like it and the bar stayed empty. A base of the list and an ending chain that begins as typed.
     */
    fun trComplete(prefix: String, n: Int): List<Cand> {
        val lx = lexes["tr"] ?: return emptyList()
        val p = prefix.lowercase(Locale("tr", "TR"))
        if (p.length < 5 || p.length > 30 || p.any { !it.isLetter() }) return emptyList()
        val out = ArrayList<Cand>(); val seen = HashSet<String>()
        var bases = 0
        for (k in p.length - 1 downTo 3) {
            if (cancelled()) return emptyList()
            val base = p.substring(0, k); val part = p.substring(k)
            if (part.length > 8 || !trBaseWord(lx, base)) continue
            bases++
            val bs = score("tr", base)
            val list = (if (part.length >= 2) chainsBy2[part.substring(0, 2)] else chainsBy1[part[0]]) ?: emptyList()
            var taken = 0
            for (c in list) {
                if (c.length <= part.length || c.length - part.length > 6 || !c.startsWith(part) || !harmony(base, c)) continue
                val w = base + c
                if (!seen.add(w) || isBanned(w)) continue
                out += Cand(w, bs - .35f * (c.length - part.length) - .2f * c.length, 0f)
                if (++taken >= 24) break
            }
            // the two longest bases are enough ("yapabilecek": "yap" is all there is; "kitaplar": "kitap")
            if (bases >= 2) break
        }
        return out.sortedByDescending { it.score }.take(n)
    }

    private fun backVowel(c: Char) = c in "aıou"
    private fun frontVowel(c: Char) = c in "eiöü"

    /** The ending agrees with the last vowel of the base (back or front vowels), as Turkish endings do. */
    private fun harmony(stem: String, tail: String): Boolean {
        if (tail.isEmpty()) return true
        if ("yor" in tail || "ki" in tail || "ken" in tail || "yom" in tail || "yon" in tail || "yoz" in tail) return true
        // the spoken negatives mix the vowels (uyumicam, görüşmicem): a tail that starts with the question or negative "mi" and holds a c is taken as it is
        if (tail.length >= 5 && tail[0] == 'm' && 'c' in tail && tail[1] in "ıiuü") return true
        val v = stem.lastOrNull { backVowel(it) || frontVowel(it) } ?: return true
        val back = backVowel(v)
        return tail.none { if (back) frontVowel(it) else backVowel(it) }
    }

    private fun trBaseWord(lx: Lex, w: String): Boolean = lx.index.containsKey(w) || learned(w) || spellKnown("tr", w)

    /** A base word and a chain of endings: the word is a real (inflected) Turkish word. */
    fun trKnown(w: String): Boolean {
        val lx = lexes["tr"] ?: return false
        if (w.length < 5) return false
        for (k in w.length - 1 downTo 3) {
            val tail = w.substring(k)
            if (tail.length > 9) break
            if (tail in chainSet && harmony(w.substring(0, k), tail) && trBaseWord(lx, w.substring(0, k))) return true
            // a softened last consonant (kitap -> kitabı, çocuk -> çocuğu)
            val stem = w.substring(0, k)
            val hard = when (stem.last()) { 'b' -> "p"; 'c' -> "ç"; 'd' -> "t"; 'ğ' -> "k"; else -> null }
            if (hard != null && tail.isNotEmpty() && (tail[0] in "aeıioöuü") && tail in chainSet && trBaseWord(lx, stem.dropLast(1) + hard)) return true
        }
        return false
    }

    /** Mended inflected words: the base mended by [correct], the ending mended to the nearest chain that agrees with it. */
    fun trCorrect(typed: String, n: Int, tc: TouchCtx? = null): List<Cand> {
        val lx = lexes["tr"] ?: return emptyList()
        if (typed.length < 5 || typed.length > 26) return emptyList()
        val out = ArrayList<Cand>()
        val a = FloatArray(32); val b = FloatArray(32); val c = FloatArray(32)
        for (k in typed.length - 1 downTo maxOf(3, typed.length - 6)) {
            if (cancelled()) return emptyList()
            val stemT = typed.substring(0, k); val tailT = typed.substring(k)
            // the nearest ending chains
            var bestTail: String? = null; var bestCost = .65f
            val ties = ArrayList<String>()   // endings as near as the best one (micam and micem for "micsm"): the one that agrees with the base's vowel wins below
            // (an ending a letter longer or shorter is a whole slip away, more than an ending may cost: only the endings of the typed length are read)
            if (tailT.length <= 9) for (tail in chains[tailT.length]) {
                // an ending that starts nothing like the typed one (not the same letter, not a neighbour key, not with a letter dropped) is far away: no need to measure it
                if (tail.isNotEmpty() && tailT.isNotEmpty() && tail != tailT) {
                    val t0 = foldc(tailT[0]); val e0 = foldc(tail[0])
                    if (e0 != t0 && !near(tail[0], tailT[0]) && !(tailT.length > 1 && e0 == foldc(tailT[1])) && !(tail.length > 1 && foldc(tail[1]) == t0)) continue
                }
                val cst = if (tail == tailT) 0f else distance(tailT, tail, bestCost, a, b, c)
                if (cst < bestCost) { bestCost = cst; bestTail = tail; ties.clear(); ties += tail }
                else if (cst == bestCost && bestTail != null && cst > 0f) ties += tail
                if (cst == 0f) break
            }
            if (bestTail == null) continue
            val stems = correct("tr", stemT, if (bestCost == 0f) 1.05f else .55f, tc)   // the ending is right: the base may miss a whole letter ("ıkışındayım" -> "çıkışındayım")
            for (st in stems) {
                val tail = ties.firstOrNull { t -> val v = st.word.lastOrNull { backVowel(it) || frontVowel(it) }; val tv = t.lastOrNull { backVowel(it) || frontVowel(it) }; v == null || tv == null || backVowel(v) == backVowel(tv) } ?: bestTail
                if (!harmony(st.word, tail) || st.word.length < 3) continue
                val cost = st.cost + bestCost
                // one slip in all: a mended word that differs in two places is a guess, not a correction
                if (cost > 1.05f) continue
                out += Cand(st.word + tail, st.score - 4f * cost - .6f, cost)
            }
        }
        return out.sortedByDescending { it.score }.distinctBy { it.word }.take(n)
    }

    // ---- what the user's own typos turned out to mean ------------------------------------------------------------------------------------------------

    private val typos = ConcurrentHashMap<String, String>()

    // corrections the person undid: "typed>corrected" -> how often. A correction undone once is not made again; twice, the typed word counts as one of their words.
    private val rejects = ConcurrentHashMap<String, Int>()
    fun isRejected(typed: String, corrected: String) = (rejects["$typed>$corrected"] ?: 0) > 0

    /** The word was taken back from ANY correction once: it is never corrected again, to this word or to another (the pair alone let a second target, or a swap, bring it back). */
    /** The correction of [typed] was undone at least [n] times (to anything): it is left as typed from then on. The bundled ones count as always. */
    fun rejectedAtLeast(typed: String, n: Int): Boolean { val pre = typed.lowRoot() + ">"; return rejects.entries.any { it.key.startsWith(pre) && it.value >= n } }
    fun rejectedAny(typed: String): Boolean { val pre = typed.lowRoot() + ">"; return rejects.keys.any { it.startsWith(pre) } }

    /** How many times, in all, a correction was taken back (by any way: the undo, a backspace into the word, a retyped word). */
    fun rejectTotal(): Int = rejects.values.sum()

    /** Words the keyboard never corrects (the common ones the owner types as they are: ya, da, ben, falan ...). */
    private val kept: MutableSet<String> = ConcurrentHashMap.newKeySet()
    fun isKept(typed: String): Boolean = typed.lowRoot() in kept
    fun reject(c: Context, typed: String, corrected: String) {
        if (!userLoaded) loadUser(c)
        val k = typed.lowRoot() + ">" + corrected.lowRoot()
        val n = (rejects[k] ?: 0) + 1
        rejects[k] = n
        // the correction was undone: a learned slip that made it is forgotten
        if (typos[typed.lowRoot()] == corrected.lowRoot()) { typos.remove(typed.lowRoot()); runCatching { File(c.filesDir, "kbd_typos.txt").writeText(typos.entries.take(4000).joinToString("\n") { "${it.key} ${it.value}" }) } }
        if (n >= KeyboardPrefs.undoToKeep) learnWord(typed, 3)
        runCatching { File(c.filesDir, "kbd_rejects.txt").writeText(rejects.entries.take(3000).joinToString("\n") { "${it.key} ${it.value}" }) }
    }

    // words the person asked never to see as a suggestion again
    private val banned: MutableSet<String> = ConcurrentHashMap.newKeySet()
    /** The key a blocked word is kept under: lower case without the dot a capital İ leaves behind ("İyi" blocked as "i̇yi̇" never matched "iyi"). */
    private fun bk(w: String) = w.lowRoot()
    /** With a capital I the word has two readings (Işık is ışık in Turkish, ink in English): both are kept, so the block holds however the word is written. */
    private fun bk2(w: String): String? = if ('I' in w) w.lowercase(Locale("tr")).replace("\u0307", "") else null
    fun isBanned(w: String) = banned.isNotEmpty() && (bk(w) in banned || bk2(w)?.let { it in banned } == true)
    /** [w] is blocked, or it is a few words written together of which one is. */
    fun anyBanned(w: String): Boolean = isBanned(w) || (' ' in w && w.length < 60 && w.split(' ').any { it.length > 1 && isBanned(it.trim(',', '.', '!', '?')) })
    /** The blocked suggestions, for the list in the settings. */
    fun bannedList(c: Context): List<String> { if (!userLoaded) loadUser(c); return banned.sorted() }
    /** Brings a blocked suggestion back. */
    fun unban(c: Context, w: String) {
        if (!userLoaded) loadUser(c)
        banned -= bk(w); bk2(w)?.let { banned -= it }
        runCatching { File(c.filesDir, "kbd_banned.txt").writeText(banned.joinToString("\n")) }
    }
    fun ban(c: Context, w: String) {
        if (!userLoaded) loadUser(c)
        val k = bk(w)
        banned += k; bk2(w)?.let { banned += it; user.remove(it) }
        // a blocked word is a slip: it leaves the learned words (else it would count as a word and never be corrected) and teaches which keys the finger slipped to
        user.remove(k); dirty = 1; saveUser(c)
        runCatching { File(c.filesDir, "kbd_banned.txt").writeText(banned.joinToString("\n")) }
        Thread { runCatching { learnFromBlocked(c, k) } }.start()
    }

    /**
     * What a blocked word teaches: the nearest real word is what was meant (açılmıyor for açılöıyor), so the slip is kept as a typo to mend at once, and the letters that differ
     * (ö typed for m) count as this person's slips, which then cost little in every other word. E-mail addresses on the list are left alone.
     */
    private fun learnFromBlocked(c: Context, w: String) {
        if ('@' in w || w.length < 3 || w.any { it.isDigit() }) return
        val best = (correctAll("tr", w, 1.4f, null) + correctAll("en", w, 1.0f, null))
            .filter { it.word != w && !isBanned(it.word) && (isWord("tr", it.word) || isWord("en", it.word)) }
            .minByOrNull { it.cost - it.score * .02f }?.word ?: return
        typos.putIfAbsent(w, best)
        if (best.length == w.length) {
            val diffs = w.indices.filter { w[it] != best[it] }
            if (diffs.size in 1..3) diffs.forEach { i -> val key = "" + w[i] + best[i]; confusion[key] = (confusion[key] ?: 0) + 2 }
            subReset()
        }
        saveConfusion(c)
        runCatching { File(c.filesDir, "kbd_typos.txt").writeText(typos.entries.take(4000).joinToString("\n") { "${it.key} ${it.value}" }) }
    }

    private fun saveConfusion(c: Context) {
        runCatching { File(c.filesDir, "kbd_confusion.txt").writeText(confusion.entries.joinToString("\n") { "${it.key} ${it.value}" }) }
    }

    // the blocked words of before are read once the word lists are in, so the slips they show count from now on
    @Volatile private var blockedLearned = false
    private fun learnAllBlocked(c: Context) {
        if (blockedLearned || lexes["tr"] == null) return
        blockedLearned = true
        Thread { banned.toList().forEach { runCatching { learnFromBlocked(c, it) } } }.start()
    }

    /** The word this exact typo was turned into before (by tapping the suggestion), or null. */
    fun typoFix(c: Context, typed: String): String? {
        if (!userLoaded) loadUser(c)
        // a learned slip only leads to a real word (a junk target such as "uae" for "uar", learned from an accident, is never offered)
        return typos[typed]?.takeIf { t -> t !in banned && (inAnyLexicon(t) || learned(t)) }
    }

    // how often a pair was seen as "typed>word": a typed word that is itself a real word needs three sightings before it counts as a slip of the finger, a non-word one
    private val typoSeen = ConcurrentHashMap<String, Int>()

    /** A correction the person wrote down by hand: [typed] always becomes [word], at once (no sightings needed). */
    fun teach(c: Context, typed: String, word: String) {
        if (!userLoaded) loadUser(c)
        val t = typed.trim().lowRoot(); val w = word.trim().lowRoot()
        if (t.isEmpty() || w.isEmpty() || t == w || t.contains(' ') || w.contains(' ')) return
        typos[t] = w
        rejects.remove("$t>$w")
        runCatching { File(c.filesDir, "kbd_typos.txt").writeText(typos.entries.take(4000).joinToString("\n") { "${it.key} ${it.value}" }) }
    }

    /** [force]: the person got to [word] in two or more steps from [typed] (a pick that was still wrong, then the right one): that is certain enough to be kept at once. */
    fun learnTypo(c: Context, typed: String, word: String, force: Boolean = false) {
        if (typed.length < 3 || typed == word || word.startsWith(typed)) return
        if (!userLoaded) loadUser(c)
        if (typos[typed] != word) {
            val k = "$typed>$word"
            val n = (typoSeen[k] ?: 0) + 1
            typoSeen[k] = n
            runCatching { File(c.filesDir, "kbd_typo_seen.txt").writeText(typoSeen.entries.take(3000).joinToString("\n") { "${it.key} ${it.value}" }) }
            if (!force && n < (if (isKnown(typed)) 5 else 1)) return
        }
        typos[typed] = word
        // one letter wrong in a word of the same length: that letter pair is this person's slip
        if (typed.length == word.length) { val d = typed.indices.filter { typed[it] != word[it] }; if (d.size == 1) { confusion["" + typed[d[0]] + word[d[0]]] = (confusion["" + typed[d[0]] + word[d[0]]] ?: 0) + 1; subReset(); saveConfusion(c) } }
        runCatching { File(c.filesDir, "kbd_typos.txt").writeText(typos.entries.take(4000).joinToString("\n") { "${it.key} ${it.value}" }) }
    }

    /**
     * The words a swipe over the letters [seq] could mean: they start and end on the swiped first and last letter and their letters come in order
     * among the swiped ones (a double letter needs only one pass). Likelier and longer words come first, words that skip many swiped letters last.
     */
    fun glide(code: String, seq: String, n: Int): List<String> {
        if (seq.length < 2) return emptyList()
        val lang = d(code)
        val lx = lexes[lang]
        val out = ArrayList<Cand>()
        fun consider(w: String, base: Float) {
            if (w.length < 2 || w[0] != seq[0] || w.last() != seq.last()) return
            var i = 0
            var prev = '\u0000'
            var len = 0
            for (ch in w) {
                if (ch == prev) continue
                prev = ch; len++
                while (i < seq.length && seq[i] != ch) i++
                if (i >= seq.length) return
                i++
            }
            out += Cand(w, base + .9f * len - .35f * (seq.length - len), 0f)
        }
        if (lx != null) for (k in lx.words.indices) consider(lx.words[k], lx.score[k])
        user.forEach { (w, _) -> if (learned(w)) consider(w, score(lang, w)) }
        return out.sortedByDescending { it.score }.map { it.word }.distinct().take(n)
    }

    /** What follows [prev] in what the user typed, then the commonest words of the language. */
    fun next(code: String, prev: String?, n: Int, prev2: String? = null): List<String> {
        val lang = d(code)
        val out = ArrayList<String>()
        // what the person wrote after these two words, then after the last one, then the words they write most; only then the language's own pairs
        if (!prev.isNullOrEmpty() && !prev2.isNullOrEmpty()) pairs[prev2.lowRoot() + "_" + prev.lowRoot()]?.byValueDesc()?.forEach { if (out.size < n && it.key !in out) out += it.key }
        if (!prev.isNullOrEmpty()) pairs[prev.lowRoot()]?.byValueDesc()?.forEach { if (out.size < n && it.key !in out) out += it.key }
        user.entries.filter { learned(it.key) && it.key.length >= 2 }.sortedByDescending { it.value }.take(6).forEach { if (out.size < n && it.key !in out) out += it.key }
        if (!prev.isNullOrEmpty() && out.size < n) basePairs[prev.lowRoot()]?.byValueDesc()?.forEach { if (out.size < n && it.key !in out) out += it.key }
        val seed = if (lang == "tr") listOf("bir", "bu", "ben", "ve", "ne", "çok") else listOf("I", "the", "you", "it", "to", "a")
        seed.forEach { if (out.size < n && it !in out) out += it }
        return out.filter { !isBanned(it) }
    }

    // ---- the typo cost -------------------------------------------------------------------------------------------------------------------------------

    private val foldT = CharArray(512) { computeFold(it.toChar()) }
    private fun foldc(c: Char): Char = if (c.code < 512) foldT[c.code] else computeFold(c)
    private fun computeFold(c: Char): Char = when (c) {
        'ı' -> 'i'; 'ş' -> 's'; 'ç' -> 'c'; 'ğ' -> 'g'; 'ö' -> 'o'; 'ü' -> 'u'; 'İ' -> 'i'
        else -> if (c.code < 128) c else Normalizer.normalize(c.toString(), Normalizer.Form.NFD).firstOrNull() ?: c
    }

    private val grid: Map<Char, Pair<Float, Float>> = HashMap<Char, Pair<Float, Float>>().also { m ->
        listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç").forEachIndexed { r, row -> row.forEachIndexed { i, ch -> m[ch] = (i + if (r == 1) .25f else if (r == 2) .75f else 0f) to r.toFloat() } }
        m['x'] = m['x'] ?: (2.75f to 2f); m['i'] = m['i'] ?: (10.25f to 1f)
    }

    private val nearIdx = IntArray(512) { -1 }
    private val nearT: Array<BooleanArray> = run {
        val keys = grid.keys.filter { it.code < 512 }
        keys.forEachIndexed { i, ch -> nearIdx[ch.code] = i }
        Array(keys.size) { i -> BooleanArray(keys.size) { j ->
            val p = grid.getValue(keys[i]); val q = grid.getValue(keys[j]); val dx = p.first - q.first; val dy = p.second - q.second
            sqrt(dx * dx + dy * dy) <= 1.45f
        } }
    }

    private fun near(a: Char, b: Char): Boolean {
        if (a.code >= 512 || b.code >= 512) return false
        val i = nearIdx[a.code]; val j = nearIdx[b.code]
        return i >= 0 && j >= 0 && nearT[i][j]
    }

    /** The accent-free form of a letter (ı -> i, ş -> s, é -> e). */
    fun fold(c: Char): Char = when (c) {
        'ı' -> 'i'; 'ş' -> 's'; 'ç' -> 'c'; 'ğ' -> 'g'; 'ö' -> 'o'; 'ü' -> 'u'; 'İ' -> 'i'
        else -> if (c.code < 128) c else Normalizer.normalize(c.toString(), Normalizer.Form.NFD).firstOrNull() ?: c
    }

    /**
     * The touch model: where each letter of the typed word was touched (screen coordinates), where the keys are, and how this person's finger drifts from the
     * key centres. A letter touched near the edge of the next key costs less to read as that key's letter than one touched in the middle of its own key.
     */
    class TouchCtx(val pts: List<androidx.compose.ui.geometry.Offset?>, val centers: Map<Char, androidx.compose.ui.geometry.Offset>, val keyW: Float)

    private val bias = ConcurrentHashMap<Char, FloatArray>()   // dx, dy in key widths, running average of this person's touches

    /** A letter was typed: the average drift of the finger from that key's centre is updated (two percent of each new touch). */
    fun learnTouch(ch: Char, p: androidx.compose.ui.geometry.Offset, center: androidx.compose.ui.geometry.Offset, keyW: Float) {
        if (keyW <= 0f) return
        keyCounts[ch] = (keyCounts[ch] ?: 0) + 1
        val b = bias.getOrPut(ch) { FloatArray(2) }
        val dx = (p.x - center.x) / keyW; val dy = (p.y - center.y) / keyW
        // how widely this person's touches scatter around the drifted centre of the key (the variance of the touch model, per key)
        val rx = dx - b[0]; val ry = dy - b[1]
        spread[ch] = ((spread[ch] ?: TOUCH_VAR) * .98f + ((rx * rx + ry * ry) / 2f) * .02f).coerceIn(.03f, .2f)
        // a new key's drift is learned quickly from its first touches (one in six at first), then slowly (two in a hundred)
        val cnt = (touchN[ch] ?: 0) + 1; touchN[ch] = minOf(cnt, 1000)
        val rate = maxOf(.02f, 1f / (cnt + 5))
        b[0] = (b[0] * (1f - rate) + dx * rate).coerceIn(-.4f, .4f)
        b[1] = (b[1] * (1f - rate) + dy * rate).coerceIn(-.4f, .4f)
    }

    private val touchN = ConcurrentHashMap<Char, Int>()

    /**
     * Words the touches themselves point to: a letter touched near the edge of its key could have been the next key's, so for each such place the neighbouring keys that the touch
     * is close to (up to two at a time) are tried in its place, and the words that come out are the candidates, each with the touch cost of its changes. This finds the word
     * the finger meant even when more than one letter sits on a key's edge, which the plain edit distance reaches only by luck.
     */
    fun touchCands(code: String, typed: String, tc: TouchCtx, n: Int): List<Cand> {
        val lang = d(code)
        if (typed.length < 3 || typed.length > 14 || tc.pts.size < typed.length) return emptyList()
        val alts = typed.indices.map { i ->
            val a = typed[i]
            if (tc.pts.getOrNull(i) == null) emptyList() else tc.centers.keys.filter { it != a && it.isLetter() }
                .map { b -> b to touchSub(i, a, b, tc) }.filter { it.second <= .55f }.sortedBy { it.second }.take(2)
        }
        val out = ArrayList<Cand>()
        fun test(w: String, cost: Float) { if (w != typed && !isBanned(w) && isWord(code, w)) out += Cand(w, score(lang, w) - 4f * cost, cost) }
        for (i in alts.indices) for ((b, c) in alts[i]) test(typed.substring(0, i) + b + typed.substring(i + 1), c)
        for (i in alts.indices) for (j in i + 1 until alts.size) for ((b, c) in alts[i]) for ((e, f) in alts[j])
            test(typed.substring(0, i) + b + typed.substring(i + 1, j) + e + typed.substring(j + 1), c + f)
        return out.sortedByDescending { it.score }.distinctBy { it.word }.take(n)
    }

    // ---- the whole word read from its touches (ThumbDecoder) ---------------------------------------------------------------------------------------
    @Volatile private var thumb: ThumbDecoder? = null
    @Volatile private var thumbLast: Pair<String, List<ThumbDecoder.Hit>>? = null
    val hasThumb get() = thumb != null

    /** What the touches of [typed] (small letters) most likely meant, best first; the bar and the space key share one reading. */
    fun thumbReads(typed: String, tc: TouchCtx?, prev: String?): List<ThumbDecoder.Hit> {
        val d = thumb ?: return emptyList()
        if (typed.length !in 4..24 || typed.any { !it.isLetter() }) return emptyList()
        val key = typed + "|" + prev + "|" + (tc?.pts?.hashCode() ?: 0)
        thumbLast?.let { if (it.first == key) return it.second }
        val pts = tc?.pts?.takeIf { it.size >= typed.length }
        // the nats of every key for a touch, less the nearest key's: how far the finger was from each, by this person's own drift and scatter
        val low = FloatArray(typed.length) { -1f }
        fun nats(i: Int, c: Char): Float {
            val p = pts?.getOrNull(i) ?: return -1f; val at = tc.centers[c] ?: return -1f; if (tc.keyW <= 0f) return -1f
            val b = bias[c]; val dx = (p.x - at.x) / tc.keyW - (b?.get(0) ?: 0f); val dy = (p.y - at.y) / tc.keyW - (b?.get(1) ?: 0f)
            return (dx * dx + dy * dy * .7f) / (2f * maxOf(spread[c] ?: TOUCH_VAR, .1f))
        }
        val hits = d.decode(typed, { i, c ->
            val plain = ThumbDecoder.keyCost(typed[i], c); val n = nats(i, c)
            // half the place of the finger, half the place of the keys: a thumb in a hurry also hits a wrong key right in its middle
            if (n < 0f) plain else {
                if (low[i] < 0f) low[i] = tc!!.centers.keys.minOf { k -> nats(i, k).let { if (it < 0f) 99f else it } }
                minOf(plain, 8f) * .5f + (n - low[i]).coerceIn(0f, 6f) * .5f
            }
        }, { w -> minOf(pairBoost(prev, w), 5f) * .8f + if (userCount(w) > 2) 1.2f else 0f }, { cancelled() }).filter { !isBanned(it.word) }
        if (!cancelled()) thumbLast = key to hits
        return hits
    }

    /** The reading a space may write in place of [typed]: likely enough for its length, clearly ahead of the next one. Of 82 real slips of the owner's own messages: 57 read this surely, 51 of them right. */
    fun thumbFix(typed: String, tc: TouchCtx?, prev: String?): String? {
        val r = thumbReads(typed, tc, prev); val t = r.firstOrNull() ?: return null
        if (t.word == typed || t.cost > 7f + 1.1f * typed.length || t.slip > 1f + typed.length / 3f) return null
        if ((r.getOrNull(1)?.cost ?: 99f) - t.cost < 1.3f) return null
        return t.word.takeIf { rejectCount(typed, it) == 0 }
    }

    private const val TOUCH_VAR = .09f   // about a third of a key width of scatter, until the person's own is known
    private val spread = ConcurrentHashMap<Char, Float>()   // per key: variance of the touches around the key's centre, in key widths squared

    private fun touchSub(i: Int, a: Char, b: Char, tc: TouchCtx): Float {
        if (a == b) return 0f
        val p = tc.pts.getOrNull(i) ?: return sub(a, b)
        val cb = tc.centers[b] ?: return sub(a, b)
        val bi = bias[a]
        val px = p.x - (bi?.get(0) ?: 0f) * tc.keyW; val py = p.y - (bi?.get(1) ?: 0f) * tc.keyW
        val base = sub(a, b)
        // the accent-only difference stays cheap
        if (base <= .15f) return base
        val ex = (px - cb.x) / tc.keyW; val ey = (py - cb.y) / tc.keyW
        val db2 = ex * ex + ey * ey
        val ca = tc.centers[a]
        val da2 = if (ca != null) { val fx = (px - ca.x) / tc.keyW; val fy = (py - ca.y) / tc.keyW; fx * fx + fy * fy } else 0f
        val sa = spread[a] ?: TOUCH_VAR; val sb = spread[b] ?: TOUCH_VAR
        // how much likelier the touch is for key b than for the key that was hit (two gaussians, one per key): in the middle of the hit key the
        // other letter costs a lot, near the edge between the two keys it costs little
        val llr = (db2 / (2f * sb) + ln(sb)) - (da2 / (2f * sa) + ln(sa))
        return (.15f + llr / 8f).coerceIn(.15f, 1f)
    }

    // letters this person mistypes for others (typed, meant), learned from the suggestions tapped; "ds" is one they named (d for s, as in -din for -sin)
    private val confusion = ConcurrentHashMap<String, Int>().also { it["ds"] = 3 }

    // the cost of every letter for every other, worked out once (the distance asks for it millions of times a word); emptied when a new slip of the person is learned
    private val subT = FloatArray(512 * 512) { -1f }
    private fun subReset() { java.util.Arrays.fill(subT, -1f) }
    private fun sub(a: Char, b: Char): Float {
        if (a == b) return 0f
        if (a.code >= 512 || b.code >= 512) return subSlow(a, b)
        val k = (a.code shl 9) or b.code
        val v = subT[k]
        if (v >= 0f) return v
        return subSlow(a, b).also { subT[k] = it }
    }

    private fun subSlow(a: Char, b: Char): Float {
        // the slips this person makes most (o for ı, ğ for ü, p for o) cost less, by how often they were seen: a learned pair of keys that are
        // neither neighbours nor the same letter without its accent ("a" for "n") only costs a little less than any other letter, or a word
        // with two such slips ("timamm" -> "reklam") came out cheaper than the meant one
        val fa = foldc(a); val fb = foldc(b)
        confusion["" + a + b]?.let { n ->
            if (fa == fb) return if (n >= 50) .1f else .15f
            if (near(a, b) || near(fa, fb)) return if (n >= 50) .3f else if (n >= 10) .4f else .5f
            if (n >= 20) return .7f
        }
        return if (fa == fb) .15f else if (near(a, b) || near(fa, fb)) .5f else 1f
    }

    /** The touch cost of each typed letter read as each other letter, worked out once for a word (the distance asks for the same pair again for every word of the list). */
    private class TouchTab(val tc: TouchCtx, n: Int) { val rows = Array(n) { FloatArray(512) { -1f } } }

    private fun touchCost(tt: TouchTab, i: Int, a: Char, b: Char): Float {
        if (a == b) return 0f
        if (b.code >= 512 || i >= tt.rows.size) return touchSub(i, a, b, tt.tc)
        val row = tt.rows[i]
        val v = row[b.code]
        if (v >= 0f) return v
        return touchSub(i, a, b, tt.tc).also { row[b.code] = it }
    }

    /**
     * Weighted edit distance (substitution, insertion, deletion, swap of two neighbours); stops early beyond [limit].
     * A letter more or less costs at least [LOOSE_INDEL], so a path within [limit] never leaves the band of limit / LOOSE_INDEL places beside the diagonal: only the band is worked out.
     */
    private fun distance(a: String, b: String, limit: Float, r0: FloatArray, r1: FloatArray, r2: FloatArray, tt: TouchTab? = null): Float {
        val n = a.length; val m = b.length
        if (n >= 31 || m >= 31) return limit + 1
        // a letter more or less costs 1, or LOOSE_INDEL when it doubles its neighbour or sits on a key next to it: the band is as wide as that allows
        val k = (limit / LOOSE_INDEL).toInt()
        if (abs(n - m) > k) return limit + 1
        val far = 1e9f
        var prev2 = r0; var prev = r1; var cur = r2
        for (j in 0..minOf(m, k + 1)) prev[j] = if (j <= k) j.toFloat() else far
        for (i in 1..n) {
            val lo = maxOf(1, i - k); val hi = minOf(m, i + k)
            cur[lo - 1] = if (lo == 1 && i <= k) i.toFloat() else far
            var rowMin = cur[lo - 1]
            val ai = a[i - 1]
            for (j in lo..hi) {
                val bj = b[j - 1]
                // a typed letter too many is cheap when it repeats or touches the letter beside it ("gelirr", "fslna"); a letter missing, when it was a double
                val extra = if ((i > 1 && (a[i - 2] == ai || near(a[i - 2], ai))) || (i < n && (a[i] == ai || near(a[i], ai)))) LOOSE_INDEL else 1f
                val missing = if (j > 1 && b[j - 2] == bj) LOOSE_INDEL else 1f
                var v = minOf(prev[j - 1] + (if (ai == bj) 0f else if (tt != null) touchCost(tt, i - 1, ai, bj) else sub(ai, bj)), prev[j] + extra, cur[j - 1] + missing)
                if (i > 1 && j > 1 && ai == b[j - 2] && a[i - 2] == bj) v = minOf(v, prev2[j - 2] + .6f)
                cur[j] = v
                if (v < rowMin) rowMin = v
            }
            if (hi < m) cur[hi + 1] = far
            if (rowMin > limit) return limit + 1
            val t = prev2; prev2 = prev; prev = cur; cur = t
        }
        return prev[m]
    }
}

/** The entries of a map that other threads update, copied before they are sorted by value (a value that changes during the sort made it stop with "Comparison method violates its general contract"). */
internal fun <K, V : Comparable<V>> Map<K, V>.byValueDesc(): List<Map.Entry<K, V>> =
    entries.map { java.util.AbstractMap.SimpleEntry(it.key, it.value) as Map.Entry<K, V> }.sortedByDescending { it.value }
