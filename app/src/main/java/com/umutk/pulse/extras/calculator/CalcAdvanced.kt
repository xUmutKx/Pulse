package com.umutk.pulse.extras.calculator

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import java.math.BigInteger
import kotlin.math.abs
import kotlin.math.sqrt

/** Which panes stand beside the calculator on a wide screen (three in one), chosen in the menu. */
internal object CalcSides {
    val ALL = listOf("scientific", "advanced", "graph", "convert", "programmer", "history")
    private const val DEF = "scientific,advanced"
    fun get(c: Context): List<String> = (c.getSharedPreferences("calc_prefs", Context.MODE_PRIVATE).getString("sides", DEF) ?: DEF)
        .split(',').filter { it in ALL }.take(2)
    fun set(c: Context, l: List<String>) { c.getSharedPreferences("calc_prefs", Context.MODE_PRIVATE).edit().putString("sides", l.take(2).joinToString(",")).apply() }
}

/** Number facts and operations with integers, fractions, lists and complex numbers. */
internal object NumberMath {
    fun factors(n0: Long): List<Pair<Long, Int>> {
        var n = abs(n0); val out = mutableListOf<Pair<Long, Int>>()
        if (n < 2) return out
        var p = 2L
        while (p * p <= n) { var k = 0; while (n % p == 0L) { n /= p; k++ }; if (k > 0) out += p to k; p += if (p == 2L) 1 else 2 }
        if (n > 1) out += n to 1
        return out
    }
    fun factorText(n: Long): String = factors(n).joinToString(" × ") { (p, k) -> if (k == 1) "$p" else "$p${sup(k)}" }.ifEmpty { "$n" }
    private fun sup(k: Int) = k.toString().map { "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString("")
    fun isPrime(n: Long): Boolean = n >= 2 && BigInteger.valueOf(n).isProbablePrime(30)
    fun divisors(n0: Long): List<Long> {
        val n = abs(n0); if (n == 0L) return emptyList()
        val lo = mutableListOf<Long>(); val hi = mutableListOf<Long>()
        var i = 1L
        while (i * i <= n) { if (n % i == 0L) { lo += i; if (i != n / i) hi += n / i }; i++; if (i > 3_000_000) break }
        return lo + hi.reversed()
    }
    fun gcd(a: Long, b: Long): Long = BigInteger.valueOf(a).gcd(BigInteger.valueOf(b)).toLong()
    fun lcm(a: Long, b: Long): BigInteger = if (a == 0L || b == 0L) BigInteger.ZERO else BigInteger.valueOf(a).multiply(BigInteger.valueOf(b)).abs().divide(BigInteger.valueOf(gcd(a, b)))
    fun fact(n: Int): BigInteger = (2..n).fold(BigInteger.ONE) { acc, i -> acc.multiply(BigInteger.valueOf(i.toLong())) }
    fun nCr(n: Int, r: Int): BigInteger = if (r < 0 || r > n) BigInteger.ZERO else fact(n).divide(fact(r).multiply(fact(n - r)))
    fun nPr(n: Int, r: Int): BigInteger = if (r < 0 || r > n) BigInteger.ZERO else fact(n).divide(fact(n - r))
    fun roman(n: Int): String {
        if (n !in 1..3999) return "—"
        val v = intArrayOf(1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1)
        val s = arrayOf("M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I")
        var x = n; val b = StringBuilder()
        v.forEachIndexed { i, d -> while (x >= d) { b.append(s[i]); x -= d } }
        return b.toString()
    }
    fun isFib(n: Long): Boolean { fun sq(x: Long): Boolean { if (x < 0) return false; val r = sqrt(x.toDouble()).toLong(); return (r - 1..r + 1).any { it * it == x } }; return n >= 0 && (sq(5 * n * n + 4) || sq(5 * n * n - 4)) }
    fun collatz(n0: Long): Int { var n = n0; var k = 0; if (n < 1) return -1; while (n != 1L && k < 10000) { n = if (n % 2 == 0L) n / 2 else 3 * n + 1; k++ }; return k }
    /** A decimal as a fraction (continued fractions, up to a denominator of a million). */
    fun fraction(x: Double): String {
        if (!x.isFinite()) return "—"
        var h1 = 1L; var h0 = 0L; var k1 = 0L; var k0 = 1L; var b = x
        repeat(40) {
            val a = kotlin.math.floor(b).toLong()
            val h2 = a * h1 + h0; val k2 = a * k1 + k0
            if (k2 > 1_000_000) return@repeat
            h0 = h1; h1 = h2; k0 = k1; k1 = k2
            if (abs(x - h1.toDouble() / k1) < 1e-12) return if (k1 == 1L) "$h1" else "$h1/$k1"
            val f = b - a; if (f < 1e-15) return if (k1 == 1L) "$h1" else "$h1/$k1"
            b = 1 / f
        }
        return if (k1 == 1L) "$h1" else "$h1/$k1"
    }

    /** A complex number written like 3+4i, -2i, 5. */
    fun complex(s0: String): Pair<Double, Double>? = runCatching {
        val s = s0.replace(" ", "").replace("j", "i").replace("−", "-")
        if (s.isEmpty()) return null
        if (!s.endsWith("i")) return s.toDouble() to 0.0
        val body = s.dropLast(1)
        val cut = body.indexOfLast { it == '+' || it == '-' }.takeIf { it > 0 && body[it - 1] != 'e' && body[it - 1] != 'E' } ?: -1
        val re = if (cut > 0) body.substring(0, cut).toDouble() else 0.0
        val imS = if (cut > 0) body.substring(cut) else body
        val im = when (imS) { "", "+" -> 1.0; "-" -> -1.0; else -> imS.toDouble() }
        re to im
    }.getOrNull()
    fun cshow(c: Pair<Double, Double>): String {
        val (a, b) = c
        val re = Sci.show(a); val im = Sci.show(abs(b))
        return when { b == 0.0 -> re; a == 0.0 -> (if (b < 0) "−" else "") + im + "i"; else -> "$re ${if (b < 0) "−" else "+"} ${im}i" }
    }
}

/**
 * Math tools: write a number (or two, or a list, or complex numbers) and the facts about it show at once, sorted under short headings;
 * the last two tabs are the graph of y = f(x) and the 3D surface z = f(x, y).
 */
@Composable
internal fun AdvancedPane() {
    var tab by rememberSaveable { mutableStateOf("number") }
    var a by rememberSaveable { mutableStateOf("360") }
    var b by rememberSaveable { mutableStateOf("84") }
    var list by rememberSaveable { mutableStateOf("4, 8, 15, 16, 23, 42") }
    var z1 by rememberSaveable { mutableStateOf("3+4i") }
    var z2 by rememberSaveable { mutableStateOf("1-2i") }
    val tabs = listOf(
        "number" to ("calc" to tr("Number", "Sayı")), "two" to ("function" to tr("Two numbers", "İki sayı")), "list" to ("performance" to tr("Statistics", "İstatistik")),
        "complex" to ("rotate" to tr("Complex", "Karmaşık")), "graph" to ("performance" to tr("Graph", "Grafik")), "3d" to ("globe" to tr("3D graph", "3B grafik")),
        "loan" to ("disk" to tr("Loan", "Kredi")), "tip" to ("star" to tr("Tip and split", "Bahşiş")), "date" to ("history" to tr("Dates", "Tarih")),
        "solve" to ("function" to tr("Equation", "Denklem")), "matrix" to ("grid" to tr("Matrix", "Matris")), "calculus" to ("performance" to tr("Calculus", "Türev")),
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
        // the tabs in two rows of three, so every name reads whole
        tabs.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (k, v) ->
                    val on = tab == k
                    Row(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (on) Look.accent.copy(alpha = .18f) else T.panel).clickable { tab = k }.padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        PIcon(v.first, if (on) Look.accent else T.text, 18.dp)
                        Spacer(Modifier.size(6.dp))
                        Text(v.second, color = if (on) Look.accent else T.text, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.size(4.dp))
        if (tab == "graph" || tab == "3d") {
            // the graphs need the room that is left (no scroll around them: a finger on them pans, pinches and turns)
            Box(Modifier.weight(1f).fillMaxWidth()) { androidx.compose.runtime.key(tab) { GraphPane(start3d = tab == "3d") } }
            return@Column
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when (tab) {
                "number" -> {
                    com.umutk.pulse.PField(a, { a = it }, tr("Number", "Sayı"), Modifier.fillMaxWidth())
                    val x = a.replace(',', '.').trim().toDoubleOrNull()
                    val n = x?.takeIf { it == kotlin.math.floor(it) && abs(it) < 9e15 }?.toLong()
                    if (x == null) Fact(tr("Result", "Sonuç"), "—")
                    else {
                        if (n != null) {
                            Sec(tr("About the number", "Sayının özellikleri"))
                            Fact(tr("Prime", "Asal"), if (NumberMath.isPrime(n)) tr("Yes", "Evet") else tr("No", "Hayır"))
                            Fact(tr("Even / odd", "Çift / tek"), if (n % 2 == 0L) tr("Even", "Çift") else tr("Odd", "Tek"))
                            Fact(tr("Fibonacci number", "Fibonacci sayısı"), if (NumberMath.isFib(n)) tr("Yes", "Evet") else tr("No", "Hayır"))
                            Fact(tr("Digit sum", "Rakamlar toplamı"), abs(n).toString().sumOf { it - '0' }.toString())
                            if (n in 1..1_000_000_000) Fact(tr("Collatz steps", "Collatz adımı"), NumberMath.collatz(n).toString())
                            Sec(tr("Factors", "Çarpanlar"))
                            Fact(tr("Prime factors", "Asal çarpanlar"), NumberMath.factorText(n))
                            val dv = if (abs(n) <= 1_000_000_000_000L) NumberMath.divisors(n) else emptyList()
                            if (dv.isNotEmpty()) {
                                Fact(tr("Divisors", "Bölenler") + " (${dv.size})", dv.take(60).joinToString(", ") + if (dv.size > 60) " …" else "")
                                val s = dv.sum()
                                Fact(tr("Sum of divisors", "Bölenler toplamı"), "$s" + if (s - abs(n) == abs(n)) "  · " + tr("perfect number", "mükemmel sayı") else "")
                            }
                            Sec(tr("Written other ways", "Başka yazılışlar"))
                            if (n in 1..3999) Fact(tr("Roman", "Roma rakamı"), NumberMath.roman(n.toInt()))
                            Fact(tr("Binary", "İkilik"), java.lang.Long.toBinaryString(n), mono = true)
                            Fact(tr("Octal", "Sekizlik"), java.lang.Long.toOctalString(n), mono = true)
                            Fact(tr("Hex", "Onaltılık"), java.lang.Long.toHexString(n).uppercase(), mono = true)
                        } else { Sec(tr("Written other ways", "Başka yazılışlar")); Fact(tr("As a fraction", "Kesir olarak"), NumberMath.fraction(x)) }
                        Sec(tr("Powers and roots", "Üsler ve kökler"))
                        Fact("x²", Sci.show(x * x)); Fact("x³", Sci.show(x * x * x))
                        Fact("√x", if (x >= 0) Sci.show(sqrt(x)) else NumberMath.cshow(0.0 to sqrt(-x)))
                        Fact("∛x", Sci.show(Math.cbrt(x)))
                        if (x != 0.0) Fact("1/x", Sci.show(1 / x) + "  = " + NumberMath.fraction(1 / x))
                        if (n != null && n in 0..2000) Fact("n!", NumberMath.fact(n.toInt()).toString().let { if (it.length > 60) it.take(12) + "…  (${it.length} " + tr("digits", "basamak") + ")" else it })
                        Sec(tr("Logarithms and angles", "Logaritma ve açılar"))
                        if (x > 0) { Fact("ln x", Sci.show(kotlin.math.ln(x))); Fact("log₁₀ x", Sci.show(kotlin.math.log10(x))); Fact("log₂ x", Sci.show(kotlin.math.log2(x))) }
                        Fact("eˣ", Sci.show(kotlin.math.exp(x)))
                        Fact("sin / cos / tan (°)", listOf(kotlin.math.sin(Math.toRadians(x)), kotlin.math.cos(Math.toRadians(x)), kotlin.math.tan(Math.toRadians(x))).joinToString("  ·  ") { Sci.show(it) })
                    }
                }
                "two" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.umutk.pulse.PField(a, { a = it }, "a", Modifier.weight(1f))
                        com.umutk.pulse.PField(b, { b = it }, "b", Modifier.weight(1f))
                    }
                    val x = a.replace(',', '.').trim().toDoubleOrNull(); val y = b.replace(',', '.').trim().toDoubleOrNull()
                    if (x == null || y == null) Fact(tr("Result", "Sonuç"), "—")
                    else {
                        val m = x.takeIf { it == kotlin.math.floor(it) && abs(it) < 9e15 }?.toLong(); val k = y.takeIf { it == kotlin.math.floor(it) && abs(it) < 9e15 }?.toLong()
                        Sec(tr("Division", "Bölme"))
                        if (y != 0.0) Fact("a / b", Sci.show(x / y) + "  = " + NumberMath.fraction(x / y))
                        if (m != null && k != null) {
                            if (k != 0L) Fact(tr("Whole division", "Tam bölme"), "${m / k}  " + tr("remainder", "kalan") + " ${m % k}")
                            if (k != 0L) Fact("a mod b", Math.floorMod(m, k).toString())
                            Fact(tr("GCD", "EBOB"), NumberMath.gcd(m, k).toString())
                            Fact(tr("LCM", "EKOK"), NumberMath.lcm(m, k).toString())
                            Fact(tr("Coprime", "Aralarında asal"), if (NumberMath.gcd(m, k) == 1L) tr("Yes", "Evet") else tr("No", "Hayır"))
                        }
                        Sec(tr("Percent", "Yüzde"))
                        if (y != 0.0) Fact(tr("a is what % of b", "a, b'nin yüzde kaçı"), Sci.show(x / y * 100) + " %")
                        Fact(tr("a % of b", "b'nin %a'sı"), Sci.show(y * x / 100))
                        if (x != 0.0) Fact(tr("Change a → b", "Değişim a → b"), Sci.show((y - x) / abs(x) * 100) + " %")
                        Sec(tr("Powers and logarithms", "Üs ve logaritma"))
                        Fact("aᵇ", Sci.show(Math.pow(x, y)))
                        if (x > 0 && y != 0.0) Fact("ᵇ√a", Sci.show(Math.pow(x, 1 / y)))
                        if (x > 0 && y > 0 && y != 1.0) Fact("log_b a", Sci.show(kotlin.math.ln(x) / kotlin.math.ln(y)))
                        if (m != null && k != null && m in 0..2000 && k in 0..2000) {
                            Sec(tr("Counting", "Sayma"))
                            Fact("C(a, b)", NumberMath.nCr(m.toInt(), k.toInt()).toString()); Fact("P(a, b)", NumberMath.nPr(m.toInt(), k.toInt()).toString())
                        }
                        Sec(tr("Geometry", "Geometri"))
                        Fact(tr("Hypotenuse √(a²+b²)", "Hipotenüs √(a²+b²)"), Sci.show(kotlin.math.hypot(x, y)))
                        Fact(tr("Rectangle area a×b", "Dikdörtgen alanı a×b"), Sci.show(x * y))
                    }
                }
                "list" -> {
                    com.umutk.pulse.PField(list, { list = it }, tr("Numbers (comma or space)", "Sayılar (virgül ya da boşluk)"), Modifier.fillMaxWidth())
                    val v = list.split(Regex("[,;\\s]+")).mapNotNull { it.trim().toDoubleOrNull() }
                    if (v.isEmpty()) Fact(tr("Result", "Sonuç"), "—")
                    else {
                        val s = v.sorted(); val n = v.size; val mean = v.average()
                        val med = if (n % 2 == 1) s[n / 2] else (s[n / 2 - 1] + s[n / 2]) / 2
                        val varP = v.sumOf { (it - mean) * (it - mean) } / n
                        val varS = if (n > 1) v.sumOf { (it - mean) * (it - mean) } / (n - 1) else 0.0
                        val modeV = v.groupingBy { it }.eachCount().let { c -> val mx = c.values.max(); if (mx < 2) emptyList() else c.filter { it.value == mx }.keys.sorted() }
                        Sec(tr("Totals", "Toplamlar"))
                        Fact(tr("Count", "Adet"), "$n"); Fact(tr("Sum", "Toplam"), Sci.show(v.sum()))
                        Fact(tr("Min / max", "En küçük / en büyük"), Sci.show(s.first()) + "  /  " + Sci.show(s.last()))
                        Sec(tr("Averages", "Ortalamalar"))
                        Fact(tr("Mean", "Ortalama"), Sci.show(mean)); Fact(tr("Median", "Ortanca"), Sci.show(med))
                        Fact(tr("Mode", "Tepe değer"), if (modeV.isEmpty()) "—" else modeV.joinToString(", ") { Sci.show(it) })
                        if (v.all { it > 0 }) Fact(tr("Geometric mean", "Geometrik ortalama"), Sci.show(Math.exp(v.sumOf { kotlin.math.ln(it) } / n)))
                        if (v.all { it != 0.0 }) Fact(tr("Harmonic mean", "Harmonik ortalama"), Sci.show(n / v.sumOf { 1 / it }))
                        Sec(tr("Spread", "Yayılım"))
                        Fact(tr("Range", "Açıklık"), Sci.show(s.last() - s.first()))
                        Fact(tr("Std dev (population)", "Std sapma (kitle)"), Sci.show(sqrt(varP)))
                        Fact(tr("Std dev (sample)", "Std sapma (örneklem)"), Sci.show(sqrt(varS)))
                        Fact(tr("Variance", "Varyans"), Sci.show(varP))
                        Sec(tr("Other", "Diğer"))
                        Fact(tr("Sorted", "Sıralı"), s.joinToString(", ") { Sci.show(it) })
                        val ints = v.filter { it == kotlin.math.floor(it) }.map { it.toLong() }
                        if (ints.size == n && n > 1) { Fact(tr("GCD", "EBOB"), ints.reduce { p, q -> NumberMath.gcd(p, q) }.toString()); Fact(tr("LCM", "EKOK"), ints.fold(BigInteger.ONE) { p, q -> if (q == 0L) BigInteger.ZERO else p.multiply(BigInteger.valueOf(q)).abs().divide(p.gcd(BigInteger.valueOf(q)).max(BigInteger.ONE)) }.toString()) }
                    }
                }
                "loan" -> LoanTool()
                "tip" -> TipTool()
                "date" -> DateTool()
                "solve" -> SolveTool()
                "matrix" -> MatrixTool()
                "calculus" -> CalculusTool()
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.umutk.pulse.PField(z1, { z1 = it }, "z₁ (3+4i)", Modifier.weight(1f))
                        com.umutk.pulse.PField(z2, { z2 = it }, "z₂", Modifier.weight(1f))
                    }
                    val p = NumberMath.complex(z1); val q = NumberMath.complex(z2)
                    if (p == null) Fact(tr("Result", "Sonuç"), "—")
                    else {
                        val (a1, b1) = p
                        Sec("z₁")
                        Fact("|z₁|", Sci.show(kotlin.math.hypot(a1, b1)))
                        Fact("arg z₁", Sci.show(Math.toDegrees(kotlin.math.atan2(b1, a1))) + "°")
                        Fact(tr("Conjugate", "Eşlenik"), NumberMath.cshow(a1 to -b1))
                        Fact(tr("Polar", "Kutupsal"), Sci.show(kotlin.math.hypot(a1, b1)) + " ∠ " + Sci.show(Math.toDegrees(kotlin.math.atan2(b1, a1))) + "°")
                        Fact("z₁²", NumberMath.cshow(a1 * a1 - b1 * b1 to 2 * a1 * b1))
                        run { val r = sqrt(kotlin.math.hypot(a1, b1)); val t = kotlin.math.atan2(b1, a1) / 2; Fact("√z₁", NumberMath.cshow(r * kotlin.math.cos(t) to r * kotlin.math.sin(t))) }
                        if (q != null) {
                            val (a2, b2) = q
                            Sec("z₁ " + tr("and", "ve") + " z₂")
                            Fact("z₁ + z₂", NumberMath.cshow(a1 + a2 to b1 + b2))
                            Fact("z₁ − z₂", NumberMath.cshow(a1 - a2 to b1 - b2))
                            Fact("z₁ × z₂", NumberMath.cshow(a1 * a2 - b1 * b2 to a1 * b2 + b1 * a2))
                            val d = a2 * a2 + b2 * b2
                            if (d != 0.0) Fact("z₁ ÷ z₂", NumberMath.cshow((a1 * a2 + b1 * b2) / d to (b1 * a2 - a1 * b2) / d))
                        }
                    }
                }
            }
            Spacer(Modifier.size(12.dp))
        }
    }
}

/** A short heading over a group of facts. */
@Composable
internal fun Sec(title: String) = Text(title, color = Look.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp, start = 4.dp))

/** One fact: its name on the left, the value on the right (a tap copies the value). */
@Composable
internal fun Fact(name: String, value: String, mono: Boolean = false) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(T.panel)
            .clickable { runCatching { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText(name, value)) } }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, color = T.sub, fontSize = 13.sp, modifier = Modifier.weight(.42f))
        Box(Modifier.weight(.58f), contentAlignment = Alignment.CenterEnd) {
            Text(value, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default)
        }
    }
}
