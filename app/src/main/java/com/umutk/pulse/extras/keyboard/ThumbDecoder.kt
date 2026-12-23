package com.umutk.pulse.extras.keyboard

import kotlin.math.min

/**
 * Reads a whole word from where the finger landed, not from the letters that came out: every touch is a cloud over the keys around it, and the word that explains all the
 * touches together best, weighed by how often it is written, wins. One thumb typing fast misses several keys of one word ("dğzwlt", "göxğkmek"); a rule that mends one slip
 * at a time cannot reach those. The list's words and the Turkish endings are one tree, walked by a beam, so an inflected word no list holds is reached with slips in its
 * base and in its ending alike; a missed space is a step of the same walk. No training, no model file: the word list is all it needs.
 */
class ThumbDecoder(words: Array<String>, score: FloatArray, tails: Collection<String>) {
    class Hit(val word: String, val cost: Float, val slip: Float)

    // the tree, as plain arrays: a node's letter, its first child, the next node beside it, the word's own weight (-1: no word ends here) and the best weight under it
    private var chr = ByteArray(1 shl 16); private var child = IntArray(1 shl 16); private var next = IntArray(1 shl 16)
    private var own = FloatArray(1 shl 16); private var best = FloatArray(1 shl 16); private var used = 1
    private val root = 0; private val tailRoot: Int

    init {
        own[0] = NONE; best[0] = NONE
        val order = words.indices.filter { score[it] >= MIN_SCORE && words[it].length in 1..24 && words[it].all { c -> id(c) >= 0 } }.sortedBy { key(words[it]) }
        for (i in order) add(root, words[i], score[i])
        tailRoot = node(); own[tailRoot] = NONE; best[tailRoot] = NONE
        for (t in tails.filter { it.isNotEmpty() && it.all { c -> id(c) >= 0 } }.sortedBy { key(it) }) add(tailRoot, t, 20f - t.length * .35f)
        chr = chr.copyOf(used); child = child.copyOf(used); next = next.copyOf(used); own = own.copyOf(used); best = best.copyOf(used)
    }

    private fun key(w: String): String = buildString { w.forEach { append((id(it) + 32).toChar()) } }
    private fun node(): Int {
        if (used == chr.size) { val n = used * 3 / 2; chr = chr.copyOf(n); child = child.copyOf(n); next = next.copyOf(n); own = own.copyOf(n); best = best.copyOf(n) }
        return used++
    }

    // (the words come sorted: a letter that is there already is always the first child, the last one added)
    private fun add(from: Int, w: String, s: Float) {
        var n = from; if (s > best[n]) best[n] = s
        for (c in w) {
            val k = id(c).toByte(); val f = child[n]
            n = if (f != 0 && chr[f] == k) f else { val x = node(); chr[x] = k; next[x] = f; child[x] = 0; own[x] = NONE; best[x] = NONE; child[n] = x; x }
            if (s > best[n]) best[n] = s
        }
        if (s > own[n]) own[n] = s
    }

    val size get() = used

    /** Every step of the walk, in one growing table: the node, the cost so far, the slips in it, the letter it wrote (or none, or a space) and the step before it. */
    private class Walk {
        var node = IntArray(1 shl 14); var cost = FloatArray(1 shl 14); var slip = FloatArray(1 shl 14); var from = IntArray(1 shl 14)
        var letter = ByteArray(1 shl 14); var vowel = ByteArray(1 shl 14); var mode = ByteArray(1 shl 14); var left = ByteArray(1 shl 14); var n = 0
        fun grow() { val m = n * 2; node = node.copyOf(m); cost = cost.copyOf(m); slip = slip.copyOf(m); from = from.copyOf(m); letter = letter.copyOf(m); vowel = vowel.copyOf(m); mode = mode.copyOf(m); left = left.copyOf(m) }
    }

    /** The steps standing at one touch, best first once [cut]; a step far behind the best is not kept at all. */
    private class Front { var a = LongArray(2048); var n = 0; var low = 1e9f
        fun add(rank: Float, step: Int) {
            if (rank > low + BAND) return
            if (rank < low) low = rank
            if (n == a.size) a = a.copyOf(n * 2)
            a[n++] = ((rank * 256f).toLong() shl 32) or step.toLong()
        }
    }

    /** Sorted, one step a place (the cheapest way to the same node), the best [WIDTH]. */
    private fun cut(f: Front, w: Walk, seen: HashSet<Long>) {
        java.util.Arrays.sort(f.a, 0, f.n); seen.clear(); var k = 0
        val lim = ((f.low + BAND) * 256f).toLong()
        for (i in 0 until f.n) {
            if (k == WIDTH || (f.a[i] shr 32) > lim) break
            val s = f.a[i].toInt()
            if (seen.add((w.node[s].toLong() shl 8) or (w.mode[s].toLong() shl 4) or w.vowel[s].toLong())) f.a[k++] = f.a[i]
        }
        f.n = k
    }

    /**
     * The likeliest words for the touches of [typed], best first. [touch] gives what reading touch i as letter c costs (0: right on it; in nats, so 2 is "seven times less likely").
     * [after] says how much likelier a word is after the one before it. [stop] is asked now and then: true ends the walk with nothing.
     */
    fun decode(typed: String, touch: (Int, Char) -> Float, after: (String) -> Float = { 0f }, stop: () -> Boolean = { false }): List<Hit> {
        val n = typed.length
        if (n < 2 || n > 26) return emptyList()
        // the costs of this word, once: the walk asks for the same ones over and over
        val tab = Array(n) { i -> FloatArray(LETTERS.length) { k -> touch(i, LETTERS[k]) } }
        val w = Walk(); val fronts = Array(n + 1) { Front() }; val seen = HashSet<Long>()
        fun put(at: Int, nd: Int, cost: Float, slip: Float, from: Int, letter: Int, vowel: Int, mode: Int, left: Int): Int {
            if (w.n == w.node.size) w.grow()
            val s = w.n++
            w.node[s] = nd; w.cost[s] = cost; w.slip[s] = slip; w.from[s] = from; w.letter[s] = letter.toByte(); w.vowel[s] = vowel.toByte(); w.mode[s] = mode.toByte(); w.left[s] = left.toByte()
            if (at >= 0) fronts[at].add(cost + (if (mode % 2 == 0) lm(best[nd]) else tailLm(best[nd])), s)
            return s
        }
        fun word(s: Int) = w.cost[s] + if (w.mode[s] % 2 == 0) lm(own[w.node[s]]) else tailLm(own[w.node[s]])
        fun hopeless(at: Int, nd: Int, cost: Float, mode: Int) = cost + (if (mode % 2 == 0) lm(best[nd]) else tailLm(best[nd])) > fronts[at].low + BAND
        put(0, root, 0f, 0f, -1, -1, 0, 0, 0)
        for (i in 0..n) {
            if (stop()) return emptyList()
            val f = fronts[i]; cut(f, w, seen)
            // steps that take no touch: a letter left out, an ending begun, a space left out (they can follow one another, so the list grows as it is read)
            var q = 0
            while (q < f.n && q < WIDTH * 4) {
                val s = f.a[q++].toInt(); val nd = w.node[s]; val m = w.mode[s].toInt(); val co = w.cost[s]; val v = w.vowel[s].toInt()
                if (w.left[s] < 1) { var c = child[nd]; while (c != 0) { if (!hopeless(i, c, co + LEFT_OUT, m)) put(i, c, co + LEFT_OUT, w.slip[s] + 1f, s, chr[c].toInt(), vow(v, chr[c].toInt()), m, 1); c = next[c] } }
                if (own[nd] > NONE && i >= 2) {
                    if (m % 2 == 0 && v != 0) { val x = co + lm(own[nd]) + ENDING; if (!hopeless(i, tailRoot, x, 1)) put(i, tailRoot, x, w.slip[s], s, -1, v, m + 1, w.left[s].toInt()) }
                    if (m < 2 && i in 3..n - 3) { val x = word(s) + NO_SPACE; if (!hopeless(i, root, x, 2)) put(i, root, x, w.slip[s] + 1f, s, SPACE, 0, 2, w.left[s].toInt()) }
                }
            }
            if (i == n) break
            cut(f, w, seen)
            val row = tab[i]
            val brush = i > 0 && (typed[i] == typed[i - 1] || id(typed[i - 1]).let { it >= 0 && tab[i][it] < 3f }); val more = if (brush) BRUSH else EXTRA
            for (p in 0 until f.n) {
                val s = f.a[p].toInt(); val nd = w.node[s]; val co = w.cost[s]; val sl = w.slip[s]; val m = w.mode[s].toInt(); val v = w.vowel[s].toInt()
                var c = child[nd]
                while (c != 0) {
                    val k = chr[c].toInt(); val x = row[k] + if (m % 2 == 1 && clash(v, k)) HARMONY else 0f
                    if (x < FAR && !hopeless(i + 1, c, co + x, m)) put(i + 1, c, co + x, sl + if (x > .6f) 1f else 0f, s, k, vow(v, k), m, 0)
                    // two letters the wrong way round
                    if (i + 1 < n && tab[i + 1][k] < .3f && row[k] > .5f) {
                        var d = child[c]
                        while (d != 0) { val e = chr[d].toInt()
                            if (row[e] < .3f && !hopeless(i + 2, d, co + SWAP, m)) put(i + 2, d, co + SWAP, sl + 1f, put(-1, c, co, sl, s, k, vow(v, k), m, 0), e, vow(vow(v, k), e), m, 0)
                            d = next[d] }
                    }
                    c = next[c]
                }
                // a touch too many: cheap when it only brushed the key beside the last one
                if (!hopeless(i + 1, nd, co + more, m)) put(i + 1, nd, co + more, sl + 1f, s, -1, v, m, 1)
                // the thumb meant the space bar and hit the key above it
                if (own[nd] > NONE && m < 2 && typed[i] in "cvbnmöç" && i in 2..n - 3) { val x = word(s) + SPACE_HIT; if (!hopeless(i + 1, root, x, 2)) put(i + 1, root, x, sl + 1f, s, SPACE, 0, 2, 0) }
            }
        }
        val f = fronts[n]; val out = HashMap<String, Hit>()
        for (p in 0 until f.n) {
            val s = f.a[p].toInt(); if (own[w.node[s]] <= NONE) continue
            val sb = StringBuilder(); var x = s
            while (x >= 0) { val l = w.letter[x].toInt(); if (l == SPACE) sb.append(' ') else if (l >= 0) sb.append(LETTERS[l]); x = w.from[x] }
            val t = sb.reverse().toString(); val c = word(s) - (if (' ' in t) 0f else after(t))
            val old = out[t]; if (old == null || c < old.cost) out[t] = Hit(t, c, w.slip[s])
        }
        return out.values.sortedBy { it.cost }.take(6)
    }

    companion object {
        const val LETTERS = "abcçdefgğhıijklmnoöprsştuüvyzqwx"; private const val NONE = -1f; private const val WIDTH = 160; private const val SPACE = 100
        private const val MIN_SCORE = 2.5f; private const val BAND = 10f; private const val FAR = 7.5f
        private const val LEFT_OUT = 4.6f; private const val EXTRA = 5f; private const val BRUSH = 3.4f; private const val SWAP = 3f
        private const val ENDING = 2.6f; private const val NO_SPACE = 4.5f; private const val SPACE_HIT = 3.4f; private const val HARMONY = 5f
        private val ID = IntArray(512) { -1 }.also { t -> LETTERS.forEachIndexed { i, c -> t[c.code] = i } }
        fun id(c: Char) = if (c.code < 512) ID[c.code] else -1
        // a word's weight is the ln of its count in some hundred million written words
        private fun lm(s: Float) = (18.4f - s) * .8f
        private fun tailLm(s: Float) = 20f - s
        private val BACK = BooleanArray(128).also { t -> "aıou".forEach { t[id(it)] = true } }; private val FRONT = BooleanArray(128).also { t -> "eiöü".forEach { t[id(it)] = true } }
        private fun vow(v: Int, k: Int): Int = if (BACK[k]) 1 else if (FRONT[k]) 2 else v
        private fun clash(v: Int, k: Int) = v == 1 && FRONT[k] || v == 2 && BACK[k]

        // the Turkish Q keys in key widths (rows a key and a bit apart), for a word whose touches are not known
        private val X = FloatArray(LETTERS.length); private val Y = FloatArray(LETTERS.length)
        init { listOf("qwertyuıopğü" to 0f, "asdfghjklşi" to .45f, "zxcvbnmöç" to 1.45f).forEachIndexed { r, (l, x0) -> l.forEachIndexed { i, c -> X[id(c)] = x0 + i; Y[id(c)] = r * 1.15f } } }
        private val PLAIN = mapOf('c' to 'ç', 'g' to 'ğ', 'i' to 'ı', 'o' to 'ö', 's' to 'ş', 'u' to 'ü')

        /** What letter [c] costs when [a] was typed, by the place of the keys alone; a letter without its mark is cheap (many never write them). */
        fun keyCost(a: Char, c: Char): Float {
            if (a == c) return 0f
            val i = id(a); val j = id(c); if (i < 0 || j < 0) return 9f
            val dx = X[i] - X[j]; val dy = Y[i] - Y[j]
            return min(if (PLAIN[a] == c) 1f else if (PLAIN[c] == a) 2.4f else 9f, .4f + 1.9f * (dx * dx + dy * dy))
        }
    }
}
