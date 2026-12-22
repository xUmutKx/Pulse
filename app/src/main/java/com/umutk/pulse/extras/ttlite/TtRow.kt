package com.umutk.pulse.extras.ttlite

import com.umutk.pulse.tr
import org.json.JSONObject
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** One line of usage: internet, minutes or SMS as a whole, or one package of it. */
internal class TtRow(val key: String, var name: String) {
    var left = ""
    var total = ""
    var used = ""
    var pack = ""
    var date = ""
    /** Used, in percent; -1 when it is not known. */
    var pct = -1
    var unl = false
    val packs = ArrayList<TtRow>()

    /** The packages, or the line itself when it has none. */
    val all: List<TtRow> get() = packs.ifEmpty { listOf(this) }
    val title: String get() = pack.ifEmpty { name }
    /** What is left, 0..1. */
    val leftFrac: Float get() = if (unl) 1f else if (pct < 0) 0f else (100 - pct) / 100f

    private fun inf(): TtRow { unl = true; left = INF; total = INF; pct = -1; return this }

    /** When "used" and "left" agree, the total and the percentage come from them (the server's total is sometimes wrong or missing). */
    private fun reconcile() {
        if (unl) return
        val u = base(used) ?: return
        val l = base(left) ?: return
        if (u.second != l.second) return
        val sum = u.first + l.first
        if (sum <= 0) return
        val t = base(total)
        if (t == null || t.second != u.second || abs(t.first - sum) > max(0.02 * sum, 0.05)) total = num2(sum) + (if (u.second.isEmpty()) "" else " " + u.second)
        pct = (u.first * 100 / sum).roundToInt()
    }

    companion object {
        const val INF = "∞"
        private val TR = Locale.forLanguageTag("tr")
        /** The server's words for the months; the cut-off date comes with them. */
        val MONTHS_TR = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        private val MONTHS_EN = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        fun month(i: Int) = tr(MONTHS_EN[i], MONTHS_TR[i])

        private fun ok(a: String) = a.isNotBlank() && a != "null"
        private fun first(vararg a: String) = a.firstOrNull { ok(it) } ?: ""
        private fun suffix(t: String) = t.replace(Regex("[0-9.,\\s]"), "")

        fun num(s: String): Double {
            var t = s.replace(Regex("[^0-9,.\\-]"), "")
            t = if (',' in t && '.' in t) t.replace(".", "").replace(',', '.') else t.replace(',', '.')
            return t.toDoubleOrNull() ?: Double.NaN
        }

        private fun fmt(v: Double) = if (v.isNaN()) "" else if (v == round(v)) v.toLong().toString() else String.format(Locale.US, "%.2f", v)
        private fun num2(v: Double) = fmt((v * 100).roundToLong() / 100.0)

        /** A bare number with its unit: 1 minutes, 2 bytes (or MB), 3 SMS. */
        private fun unit(v: Double, um: String): String = when {
            v.isNaN() -> ""
            um == "2" -> num2(if (v > 1e7) v / 1073741824.0 else v / 1024.0) + " GB"
            um == "1" -> v.roundToLong().toString() + " DK" // the server gives minutes: a 3000 DK package is 3000
            um == "3" -> fmt(v) + " SMS"
            else -> fmt(v)
        }

        private fun unlimited(vararg t: String) = t.any { x -> val l = x.lowercase(TR); listOf("sınırsız", "sinirsiz", "limitsiz", "unlimited", INF).any { it in l } }

        /** A quota too big to be one (999999 GB) means unlimited as well. */
        private fun huge(g: Double, um: String) = when (um) { "2" -> g >= 1e15 || (g < 1e7 && g >= 1e6); "1" -> g >= 6e6; "3" -> g >= 1e5; else -> false }

        /** A text to its number and unit; data always in GB. */
        private fun base(t: String): Pair<Double, String>? {
            val sx = suffix(t).uppercase(Locale.ROOT)
            var n = t.replace(Regex("[^0-9,.]"), "")
            // minutes and SMS are whole numbers: "2.887" has a thousands separator
            if (!sx.endsWith("B") && n.matches(Regex("\\d{1,3}([.,]\\d{3})+"))) n = n.replace(Regex("[.,]"), "")
            val v = num(n)
            if (v.isNaN()) return null
            return when (sx) { "MB" -> v / 1024 to "GB"; "KB" -> v / 1048576 to "GB"; "TB" -> v * 1024 to "GB"; else -> v to sx }
        }

        private fun dbl(u: JSONObject, vararg k: String): Double {
            for (x in k) {
                val v = u.optDouble(x, Double.NaN)
                if (!v.isNaN()) return v
                val n = num(u.optString(x))
                if (!n.isNaN()) return n
            }
            return Double.NaN
        }

        /** One package of a line paid afterwards (result[]). */
        private fun postPack(o: JSONObject, key: String, um: String): TtRow {
            val r = TtRow(key, first(o.optString("rpeDes"), o.optString("packageType"), tr("Package", "Paket")))
            r.pack = r.name
            val g = dbl(o, "grantedUnits", "granted_units")
            val a = dbl(o, "appliedUnits", "applied_units")
            val gt = first(o.optString("granted_unitsText"), o.optString("grantedUnitsText"))
            r.total = first(gt, unit(g, um))
            r.used = first(o.optString("applied_unitsText"), o.optString("appliedUnitsText"), unit(a, um))
            r.left = first(o.optString("remaingText"))
            if (r.left.isEmpty() && g > 0 && !a.isNaN()) r.left = unit(max(0.0, g - a), um)
            if (g > 0 && !a.isNaN()) r.pct = (a * 100 / g).roundToInt().coerceAtMost(100)
            r.date = date(o.optString("endDate"), true)
            if (unlimited(gt, r.name, o.optString("packageType"), o.optString("remaingText")) || huge(g, um)) r.inf()
            r.reconcile()
            return r
        }

        /** One package of a prepaid line (packages[].packageList[]). */
        private fun prePack(e: JSONObject, name: String, key: String): TtRow {
            val r = TtRow(key, first(name, tr("Package", "Paket")))
            r.pack = r.name
            val qt = first(e.optString("initialQuotaText"))
            val ut = first(e.optString("totalUsageText"))
            r.total = first(qt, e.optString("initialQuota"))
            r.used = first(ut, e.optString("totalUsage"))
            val qn = num(e.optString("initialQuota"))
            val un = num(e.optString("totalUsage"))
            if (qn > 0 && !un.isNaN()) r.pct = (un * 100 / qn).roundToInt().coerceAtMost(100)
            val sx = suffix(qt)
            val u = if (sx.isEmpty()) "" else " $sx"
            if (qt.isNotEmpty() && ut.isNotEmpty() && sx == suffix(ut)) {
                val l = num(qt) - num(ut)
                if (!l.isNaN()) r.left = num2(max(0.0, l)) + u
            }
            if (r.left.isEmpty() && e.has("remaining")) r.left = fmt(e.optDouble("remaining")).let { if (it.isEmpty()) "" else it + u }
            r.date = date(e.optString("expiryDate"), true)
            if (unlimited(qt, r.name, e.optString("unitType"), e.optString("usedBonusDesc"))) r.inf()
            r.reconcile()
            return r
        }

        /** 0 data, 1 minutes, 2 SMS. */
        private fun kind(unitType: String): Int {
            val u = unitType.lowercase(Locale.ROOT)
            return when {
                "sms" in u || u == "3" -> 2
                listOf("byte", "gb", "mb", "kb", "data").any { it in u } || u == "2" -> 0
                listOf("dk", "dak", "sec", "san", "min").any { it in u } || u == "1" -> 1
                else -> -1
            }
        }

        /** The server's date as "10 January 2027 00:00"; one it cannot read stays as it is. */
        fun date(raw: String, time: Boolean): String {
            if (!ok(raw)) return ""
            val r = raw.trim()
            if (r.matches(Regex("\\d{12,13}"))) return show(Date(r.toLong()), time)
            for (p in listOf("yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd", "dd.MM.yyyy HH:mm:ss", "dd.MM.yyyy HH:mm", "dd.MM.yyyy", "dd/MM/yyyy HH:mm:ss", "dd/MM/yyyy", "yyyyMMddHHmmss", "yyyyMMdd")) {
                val pos = ParsePosition(0)
                val d = SimpleDateFormat(p, Locale.US).apply { isLenient = false }.parse(r, pos)
                if (d != null && pos.index >= 8) return show(d, time && "HH" in p)
            }
            return r
        }

        private fun show(d: Date, time: Boolean): String {
            val c = Calendar.getInstance().apply { this.time = d }
            val s = c.get(Calendar.DAY_OF_MONTH).toString() + " " + month(c.get(Calendar.MONTH)) + " " + c.get(Calendar.YEAR)
            return if (time) s + String.format(Locale.US, " %02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)) else s
        }

        val KEYS = listOf("data", "dakika", "sms")
        fun label(i: Int) = when (i) { 0 -> tr("Internet", "İnternet"); 1 -> tr("Minutes", "Dakika"); else -> "SMS" }

        /** [serverOrder] false: packages with a limit come before the unlimited ones. */
        fun parse(d: JSONObject, serverOrder: Boolean): List<TtRow> {
            val out = ArrayList<TtRow>()
            val post = d.optString("_t") == "post"
            val res = d.optJSONArray("result")
            val pk = d.optJSONArray("packages")
            for (i in 0..2) {
                val u = d.optJSONObject(KEYS[i]) ?: JSONObject()
                val um = listOf("2", "1", "3")[i]
                val r = TtRow(KEYS[i], label(i))
                if (post) {
                    val g = dbl(u, "granted_units", "grantedUnits")
                    val a = dbl(u, "applied_units", "appliedUnits")
                    val m = dbl(u, "remaing", "remaining")
                    r.left = first(u.optString("remaingText"), fmt(m))
                    r.total = first(u.optString("granted_unitsText"), u.optString("grantedUnitsText"), fmt(g))
                    r.used = first(u.optString("applied_unitsText"), u.optString("appliedUnitsText"), fmt(a))
                    if (g > 0 && !a.isNaN()) r.pct = (a * 100 / g).roundToInt()
                    else if (g > 0 && !m.isNaN()) r.pct = ((g - m) * 100 / g).roundToInt()
                    if (res != null) for (k in 0 until res.length()) {
                        val o = res.optJSONObject(k) ?: continue
                        if (o.optString("chargedQuantityUmcode") != um) continue
                        if (r.pack.isEmpty()) r.pack = first(o.optString("rpeDes"), o.optString("packageType"))
                        if (r.date.isEmpty()) r.date = date(o.optString("endDate"), true)
                        val p = postPack(o, KEYS[i], um)
                        if (ok(p.total) || ok(p.used) || ok(p.left)) r.packs.add(p)
                    }
                } else {
                    val q = u.optString("initialQuota")
                    val us = u.optString("totalUsage")
                    r.left = first(u.optString("reaming"))
                    r.total = first(u.optString("initialQuotaText"), q)
                    r.used = first(u.optString("totalUsageText"), us)
                    val qn = num(q)
                    val un = num(us)
                    if (qn > 0 && !un.isNaN()) r.pct = (un * 100 / qn).roundToInt()
                    if (pk != null) for (k in 0 until pk.length()) {
                        val o = pk.optJSONObject(k) ?: continue
                        val l = o.optJSONArray("packageList") ?: continue
                        for (z in 0 until l.length()) {
                            val e = l.optJSONObject(z) ?: continue
                            if (kind(e.optString("unitType")) != i) continue
                            if (r.date.isEmpty()) { r.pack = first(o.optString("packageName")); r.date = date(e.optString("expiryDate"), true) }
                            val p = prePack(e, o.optString("packageName"), KEYS[i])
                            if (ok(p.total) || ok(p.used) || ok(p.left)) r.packs.add(p)
                        }
                    }
                    if (r.pack.isEmpty() && pk != null) r.pack = first(pk.optJSONObject(0)?.optString("packageName").orEmpty())
                }
                if (!serverOrder) {
                    r.packs.sortBy { it.unl }
                    r.packs.firstOrNull()?.takeIf { !it.unl }?.let { r.pack = it.pack; r.date = it.date }
                }
                val anyInf = r.packs.any { it.unl }
                val ln = num(r.left)
                // with an unlimited package the whole is unlimited too, unless there is internet left to count; a warning must not say "used up"
                if (anyInf && (r.packs.all { it.unl } || i > 0 || r.left.isEmpty() || ln == 0.0)) r.inf()
                r.reconcile()
                if (r.left.isEmpty() && r.total.isEmpty() && r.pct < 0 && r.packs.isEmpty()) continue
                r.pct = r.pct.coerceIn(-1, 100)
                out.add(r)
            }
            return out
        }
    }
}
