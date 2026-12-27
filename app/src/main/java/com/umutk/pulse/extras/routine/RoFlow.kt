package com.umutk.pulse.extras.routine

import kotlinx.coroutines.delay
import java.util.Calendar

/** What the steps need from the phone; the tests give their own. */
internal interface Doer {
    /** Does one step; a text for the log when it could not. */
    suspend fun act(b: Block, vars: MutableMap<String, String>): String?
    fun holds(c: Block, vars: Map<String, String>): Boolean
    suspend fun pause(ms: Long) = delay(ms)
}

/** Runs the steps: blocks (if, otherwise, repeat), waiting, stopping. */
internal class Flow(private val doer: Doer, private val vars: MutableMap<String, String>, private val note: (String) -> Unit) {
    /** Returns false when "stop here" was met. */
    suspend fun run(steps: List<Block>): Boolean {
        val end = IntArray(steps.size) { steps.size }; val other = IntArray(steps.size) { -1 }; val back = IntArray(steps.size) { -1 }; val open = ArrayList<Int>()
        steps.forEachIndexed { i, b -> when {
            opens(b) -> open.add(i)
            b.kind == "else" -> open.lastOrNull()?.takeIf { steps[it].kind.startsWith("if:") && other[it] < 0 }?.let { other[it] = i }
            b.kind == "end" -> open.removeLastOrNull()?.let { end[it] = i; back[i] = it; if (other[it] >= 0) end[other[it]] = i }
        } }
        for (o in open) if (other[o] >= 0) end[other[o]] = steps.size
        val left = IntArray(steps.size); var i = 0; var budget = 20_000
        while (i < steps.size) {
            if (--budget < 0) { note("too long"); return false }
            val b = steps[i]
            when {
                b.kind == "stop" -> return false
                b.kind.startsWith("if:") -> i = if (doer.holds(filled(b, vars).copy(kind = b.kind.substring(3)), vars)) i + 1 else if (other[i] >= 0) other[i] + 1 else end[i] + 1
                // reached from the part above it: the other part is passed over
                b.kind == "else" -> i = if (other.contains(i)) end[i] + 1 else i + 1
                b.kind == "repeat" -> { val n = filled(b, vars).i("n", 1); if (n <= 0) i = end[i] + 1 else { left[i] = n; vars["i"] = "1"; i++ } }
                b.kind == "end" -> { val o = back[i]; if (o >= 0 && steps[o].kind == "repeat" && --left[o] > 0) { vars["i"] = "${filled(steps[o], vars).i("n", 1) - left[o] + 1}"; doer.pause(1); i = o + 1 } else i++ }
                b.kind.startsWith("until:") -> { val limit = b.i("limit", 600) * 1000L; var gone = 0L; while (!doer.holds(filled(b, vars).copy(kind = b.kind.substring(6)), vars) && gone < limit) { doer.pause(1000); gone += 1000 }; i++ }
                b.kind == "wait" -> { doer.pause(filled(b, vars).i("sec", 1).coerceIn(0, 86400) * 1000L); i++ }
                b.kind == "set" -> { vars[b.s("name", "x")] = Fill.text(b.s("val"), vars); i++ }
                b.kind == "add" -> { val k = b.s("name", "x"); vars[k] = num((vars[k]?.toDoubleOrNull() ?: 0.0) + (Fill.text(b.s("val", "1"), vars).toDoubleOrNull() ?: 0.0)); i++ }
                else -> { val f = filled(b, vars); val bad = try { doer.act(f, vars) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Throwable) { e.message ?: e.javaClass.simpleName }; if (bad != null) note("${b.kind}: $bad"); i++ }
            }
        }
        return true
    }
    companion object {
        fun opens(b: Block) = b.kind == "repeat" || b.kind.startsWith("if:")
        fun num(d: Double) = if (d == Math.rint(d) && Math.abs(d) < 1e15) d.toLong().toString() else d.toString()
        fun filled(b: Block, vars: Map<String, String>) = if (b.a.values.none { '{' in it }) b else b.copy(a = b.a.mapValues { if (it.key == "name" && b.kind !in setOf("run", "enable")) it.value else if (b.kind == "shell" && it.key == "cmd") Fill.shell(it.value, vars) else Fill.text(it.value, vars) })
        /** How deep each step stands inside the blocks. */
        fun depths(steps: List<Block>): IntArray { var d = 0; return IntArray(steps.size) { i -> val b = steps[i]; if (b.kind == "end") d = maxOf(0, d - 1); val at = if (b.kind == "else") maxOf(0, d - 1) else d; if (opens(b)) d++; at } }
    }
}

/** {name} in a text becomes what the variable holds; {random:1-6} a number. An unknown one stays as it is. */
internal object Fill {
    private val re = Regex("\\{([^{}\\s]{1,40})\\}"); private val dice = Regex("random:(-?\\d{1,9})-(-?\\d{1,9})")
    private fun roll(k: String): String? = dice.matchEntire(k)?.let { r -> val a = r.groupValues[1].toInt(); val b = r.groupValues[2].toInt(); (minOf(a, b)..maxOf(a, b)).random().toString() }
    fun text(t: String, vars: Map<String, String>): String = re.replace(t) { m -> val k = m.groupValues[1]; vars[k] ?: roll(k) ?: m.value }

    /** For a shell command: a value becomes a shell variable set in front, so the text of a message can never run as a command. */
    fun shell(t: String, vars: Map<String, String>): String { val used = LinkedHashMap<String, String>()
        val body = re.replace(t) { m -> val k = m.groupValues[1]; val v = vars[k]; if (v == null) roll(k) ?: m.value else { val n = "RV_" + k.map { c -> if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9') c.toString() else "_${c.code}_" }.joinToString(""); used[n] = v; "\${$n}" } }
        return used.entries.joinToString("") { (n, v) -> n + "='" + v.replace("\u0000", "").replace("'", "'\\''") + "'; " } + body }
}

/** Clock arithmetic of the time triggers. */
internal object When {
    fun mins(t: String): Int { val p = t.split(':'); return ((p.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (p.getOrNull(1)?.toIntOrNull() ?: 0)).coerceIn(0, 1439) }
    /** 1 Monday … 7 Sunday. */
    fun day(c: Calendar) = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1
    fun on(days: String, c: Calendar) = days.isEmpty() || day(c).toString() in days
    /** The minutes of the day from one time to another, [min] apart; at most 48. */
    fun steps(b: Block): List<Int> { val from = mins(b.s("from", "07:00")); var till = mins(b.s("till", "07:30")); if (till < from) till += 1440; return (from..till step b.i("min", 10).coerceAtLeast(1)).take(48).map { it % 1440 } }
    fun between(now: Int, from: Int, till: Int) = if (from <= till) now in from..till else now >= from || now <= till
    private fun at(base: Calendar, add: Int, min: Int) = (base.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 12); add(Calendar.DAY_OF_YEAR, add); set(Calendar.HOUR_OF_DAY, min / 60); set(Calendar.MINUTE, min % 60); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }

    /** The next moment a time trigger is due after [now]; 0 when never. [sun]: the minute of the day of sunrise or sunset on a day, null when the place is not known. */
    fun next(b: Block, now: Long, sun: (Calendar, Boolean) -> Int? = { _, _ -> null }): Long {
        val c = Calendar.getInstance().apply { timeInMillis = now }; val days = b.s("days", "1234567")
        for (d in -1..8) {
            val day = at(c, d, 0); if (!on(days, day)) continue
            when (b.kind) {
                "time" -> at(c, d, mins(b.s("at", "08:00"))).timeInMillis.let { if (it > now) return it }
                "sun" -> { val m = sun(day, b.s("which") == "rise") ?: return 0L; at(c, d, 0).apply { add(Calendar.MINUTE, m + b.i("shift")) }.timeInMillis.let { if (it > now) return it } }
                "every" -> { val from = mins(b.s("from", "00:00")); var till = mins(b.s("till", "23:59")); if (till < from) till += 1440; val step = b.i("min", 30).coerceAtLeast(1)
                    val zero = at(c, d, from).timeInMillis; val gone = if (now < zero) 0 else ((now - zero) / 60000L / step + 1).toInt()
                    if (from + gone * step <= till) return zero + gone * step * 60000L }
            }
        }
        return 0L
    }

    /** Sunrise or sunset as a minute of the phone's day; null where the sun does not rise or set. */
    fun sun(day: Calendar, rise: Boolean, lat: Double, lon: Double): Int? {
        val n = day.get(Calendar.DAY_OF_YEAR); val g = 2 * Math.PI / 365 * (n - 1 + 0.5)
        val eq = 229.18 * (0.000075 + 0.001868 * Math.cos(g) - 0.032077 * Math.sin(g) - 0.014615 * Math.cos(2 * g) - 0.040849 * Math.sin(2 * g))
        val dec = 0.006918 - 0.399912 * Math.cos(g) + 0.070257 * Math.sin(g) - 0.006758 * Math.cos(2 * g) + 0.000907 * Math.sin(2 * g) - 0.002697 * Math.cos(3 * g) + 0.00148 * Math.sin(3 * g)
        val la = Math.toRadians(lat); val h = (Math.cos(Math.toRadians(90.833)) - Math.sin(la) * Math.sin(dec)) / (Math.cos(la) * Math.cos(dec)); if (h < -1 || h > 1) return null
        val ha = Math.toDegrees(Math.acos(h)); val utc = 720 - 4 * (lon + if (rise) ha else -ha) - eq
        return Math.floorMod(Math.round(utc + day.timeZone.getOffset(day.timeInMillis) / 60000.0), 1440L).toInt()
    }
}
