package com.umutk.pulse.extras.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.umutk.pulse.PField
import com.umutk.pulse.tr
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

private fun num(s: String) = s.replace(',', '.').trim().toDoubleOrNull()
private fun money(v: Double) = "%,.2f".format(v)

/** A loan: the instalment, what it costs in all, and the first rows of the schedule. */
@Composable
internal fun LoanTool() {
    var amount by rememberSaveable { mutableStateOf("100000") }
    var rate by rememberSaveable { mutableStateOf("3") }
    var months by rememberSaveable { mutableStateOf("24") }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PField(amount, { amount = it }, tr("Amount", "Tutar"), Modifier.weight(1f))
        PField(rate, { rate = it }, tr("Monthly rate %", "Aylık faiz %"), Modifier.weight(1f))
        PField(months, { months = it }, tr("Months", "Ay"), Modifier.weight(.7f))
    }
    val p = num(amount); val r = num(rate)?.div(100); val n = months.trim().toIntOrNull()
    if (p == null || r == null || n == null || n <= 0 || p <= 0) { Fact(tr("Result", "Sonuç"), "—"); return }
    val pay = if (r == 0.0) p / n else p * r / (1 - (1 + r).pow(-n))
    Sec(tr("Instalment", "Taksit"))
    Fact(tr("Monthly payment", "Aylık taksit"), money(pay))
    Fact(tr("Total paid", "Toplam ödeme"), money(pay * n))
    Fact(tr("Interest", "Faiz toplamı"), money(pay * n - p))
    Sec(tr("Schedule", "Ödeme planı"))
    var left = p
    for (i in 1..minOf(n, 12)) {
        val interest = left * r; val principal = pay - interest; left -= principal
        Fact("$i", money(pay) + "  ·  " + tr("principal", "anapara") + " " + money(principal) + "  ·  " + tr("left", "kalan") + " " + money(left.coerceAtLeast(0.0)))
    }
}

/** A bill: the tip, the total and what each person pays. */
@Composable
internal fun TipTool() {
    var bill by rememberSaveable { mutableStateOf("1200") }
    var tip by rememberSaveable { mutableStateOf("10") }
    var people by rememberSaveable { mutableStateOf("4") }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PField(bill, { bill = it }, tr("Bill", "Hesap"), Modifier.weight(1f))
        PField(tip, { tip = it }, tr("Tip %", "Bahşiş %"), Modifier.weight(.7f))
        PField(people, { people = it }, tr("People", "Kişi"), Modifier.weight(.7f))
    }
    val b = num(bill); val t = num(tip); val n = people.trim().toIntOrNull()
    if (b == null || t == null || n == null || n <= 0) { Fact(tr("Result", "Sonuç"), "—"); return }
    val tipV = b * t / 100
    Fact(tr("Tip", "Bahşiş"), money(tipV))
    Fact(tr("Total", "Toplam"), money(b + tipV))
    Fact(tr("Each person pays", "Kişi başı"), money((b + tipV) / n))
    Fact(tr("Each rounded up", "Kişi başı (yukarı yuvarlı)"), money(kotlin.math.ceil((b + tipV) / n)))
}

/** The days between two dates, and a date moved by a number of days. Dates are written 2026-12-31. */
@Composable
internal fun DateTool() {
    var d1 by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var d2 by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(100).toString()) }
    var add by rememberSaveable { mutableStateOf("30") }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PField(d1, { d1 = it }, tr("From (YYYY-MM-DD)", "Başlangıç (YYYY-AA-GG)"), Modifier.weight(1f))
        PField(d2, { d2 = it }, tr("To", "Bitiş"), Modifier.weight(1f))
    }
    val a = runCatching { LocalDate.parse(d1.trim()) }.getOrNull(); val b = runCatching { LocalDate.parse(d2.trim()) }.getOrNull()
    if (a == null || b == null) Fact(tr("Result", "Sonuç"), "—")
    else {
        val days = ChronoUnit.DAYS.between(a, b)
        Sec(tr("Between the dates", "İki tarih arası"))
        Fact(tr("Days", "Gün"), "$days")
        Fact(tr("Weeks", "Hafta"), "${days / 7}  +  ${abs(days % 7)} " + tr("days", "gün"))
        val per = java.time.Period.between(a, b)
        Fact(tr("Years, months, days", "Yıl, ay, gün"), "${per.years} / ${per.months} / ${per.days}")
        Fact(tr("Weekdays", "İş günü"), (0 until abs(days)).count { val d = (if (days >= 0) a else b).plusDays(it); d.dayOfWeek.value <= 5 }.toString())
    }
    Sec(tr("Move a date", "Tarihe gün ekle"))
    PField(add, { add = it }, tr("Days (− goes back)", "Gün (− geriye)"), Modifier)
    val k = add.trim().toLongOrNull()
    if (a != null && k != null) Fact(tr("Result", "Sonuç"), a.plusDays(k).toString() + "  ·  " + a.plusDays(k).dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault()))
}

/** a·x² + b·x + c = 0 (a = 0: a line); the roots, real or complex. */
@Composable
internal fun SolveTool() {
    var a by rememberSaveable { mutableStateOf("1") }
    var b by rememberSaveable { mutableStateOf("-3") }
    var c by rememberSaveable { mutableStateOf("2") }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PField(a, { a = it }, "a  (x²)", Modifier.weight(1f)); PField(b, { b = it }, "b  (x)", Modifier.weight(1f)); PField(c, { c = it }, "c", Modifier.weight(1f))
    }
    val x = num(a); val y = num(b); val z = num(c)
    if (x == null || y == null || z == null) { Fact(tr("Result", "Sonuç"), "—"); return }
    if (x == 0.0) {
        if (y == 0.0) Fact(tr("Result", "Sonuç"), if (z == 0.0) tr("every x", "her x") else tr("no solution", "çözüm yok"))
        else Fact("x", Sci.show(-z / y))
        return
    }
    val d = y * y - 4 * x * z
    Fact(tr("Discriminant", "Diskriminant"), Sci.show(d))
    if (d >= 0) {
        Fact("x₁", Sci.show((-y + sqrt(d)) / (2 * x))); Fact("x₂", Sci.show((-y - sqrt(d)) / (2 * x)))
    } else {
        val re = -y / (2 * x); val im = sqrt(-d) / (2 * x)
        Fact("x₁", NumberMath.cshow(re to abs(im))); Fact("x₂", NumberMath.cshow(re to -abs(im)))
    }
    Fact(tr("Vertex", "Tepe noktası"), "(" + Sci.show(-y / (2 * x)) + ", " + Sci.show(z - y * y / (4 * x)) + ")")
}

/** A 2×2 or 3×3 matrix (rows split by ;, numbers by spaces): determinant, transpose, inverse and A × A. */
@Composable
internal fun MatrixTool() {
    var src by rememberSaveable { mutableStateOf("2 1 0; 1 3 1; 0 1 4") }
    PField(src, { src = it }, tr("Rows split by ;", "Satırlar ; ile ayrılır"), Modifier)
    val m = src.trim().split(Regex("[;\\n]")).map { l -> l.trim().split(Regex("[\\s,;]+")).mapNotNull { num(it) } }.filter { it.isNotEmpty() }
    val n = m.size
    if (n !in 2..3 || m.any { it.size != n }) { Fact(tr("Result", "Sonuç"), tr("a 2×2 or 3×3 matrix", "2×2 ya da 3×3 matris")); return }
    fun det(a: List<List<Double>>): Double = if (a.size == 2) a[0][0] * a[1][1] - a[0][1] * a[1][0]
        else a[0][0] * (a[1][1] * a[2][2] - a[1][2] * a[2][1]) - a[0][1] * (a[1][0] * a[2][2] - a[1][2] * a[2][0]) + a[0][2] * (a[1][0] * a[2][1] - a[1][1] * a[2][0])
    fun rows(a: List<List<Double>>) = a.joinToString("\n") { r -> r.joinToString("   ") { Sci.show(it) } }
    val d = det(m)
    Fact(tr("Determinant", "Determinant"), Sci.show(d))
    Fact(tr("Transpose", "Devrik"), rows(List(n) { i -> List(n) { j -> m[j][i] } }))
    Fact("A × A", rows(List(n) { i -> List(n) { j -> (0 until n).sumOf { k -> m[i][k] * m[k][j] } } }))
    if (abs(d) < 1e-12) Fact(tr("Inverse", "Ters"), tr("none (determinant 0)", "yok (determinant 0)"))
    else {
        val inv = if (n == 2) listOf(listOf(m[1][1] / d, -m[0][1] / d), listOf(-m[1][0] / d, m[0][0] / d))
        else List(3) { i -> List(3) { j ->
            val r = (0..2).filter { it != j }; val c = (0..2).filter { it != i }
            val minor = m[r[0]][c[0]] * m[r[1]][c[1]] - m[r[0]][c[1]] * m[r[1]][c[0]]
            (if ((i + j) % 2 == 0) minor else -minor) / d
        } }
        Fact(tr("Inverse", "Ters"), rows(inv))
    }
}

/** The slope and the area of f(x): f'(x) at a point and the integral between two points, worked out numerically. */
@Composable
internal fun CalculusTool() {
    var f by rememberSaveable { mutableStateOf("x^2 + sin(x)") }
    var at by rememberSaveable { mutableStateOf("1") }
    var lo by rememberSaveable { mutableStateOf("0") }
    var hi by rememberSaveable { mutableStateOf("3") }
    PField(f, { f = it }, "f(x)", Modifier)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PField(at, { at = it }, tr("Derivative at x =", "Türev, x ="), Modifier.weight(1f))
        PField(lo, { lo = it }, tr("From", "Alt sınır"), Modifier.weight(1f)); PField(hi, { hi = it }, tr("To", "Üst sınır"), Modifier.weight(1f))
    }
    val fn = Sci.compile(f)
    if (fn == null) { Fact(tr("Result", "Sonuç"), "—"); return }
    num(at)?.let { x ->
        val h = 1e-5 * maxOf(1.0, abs(x))
        val d1 = (-fn.at(x + 2 * h) + 8 * fn.at(x + h) - 8 * fn.at(x - h) + fn.at(x - 2 * h)) / (12 * h)
        val d2 = (fn.at(x + h) - 2 * fn.at(x) + fn.at(x - h)) / (h * h)
        Fact("f(x)", Sci.show(fn.at(x))); Fact("f′(x)", Sci.show(d1)); Fact("f″(x)", Sci.show(d2))
    }
    val a = num(lo); val b = num(hi)
    if (a != null && b != null && a != b) {
        // Simpson's rule on 2000 slices
        val n = 2000; val w = (b - a) / n
        var sum = fn.at(a) + fn.at(b)
        for (i in 1 until n) sum += fn.at(a + i * w) * (if (i % 2 == 1) 4 else 2)
        Fact("∫ f(x) dx", Sci.show(sum * w / 3))
    }
}
