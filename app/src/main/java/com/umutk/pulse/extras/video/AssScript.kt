package com.umutk.pulse.extras.video

/*
 * A reader for .ass / .ssa subtitles (Advanced SubStation Alpha): the script's size, its styles and its events. The override tags inside an
 * event are read while drawing (AssRender.kt). Colours are kept as Android ARGB.
 */

internal class AssStyle(
    val font: String = "sans-serif", val size: Float = 18f,
    val primary: Int = 0xFFFFFFFF.toInt(), val secondary: Int = 0xFFFF0000.toInt(), val outline: Int = 0xFF000000.toInt(), val back: Int = 0x80000000.toInt(),
    val bold: Boolean = false, val italic: Boolean = false, val underline: Boolean = false, val strike: Boolean = false,
    val scaleX: Float = 100f, val scaleY: Float = 100f, val spacing: Float = 0f, val angle: Float = 0f,
    val borderStyle: Int = 1, val outlineW: Float = 2f, val shadow: Float = 2f,
    /** numpad alignment: 1..3 bottom, 4..6 middle, 7..9 top */
    val align: Int = 2,
    val ml: Float = 10f, val mr: Float = 10f, val mv: Float = 10f,
)

internal class AssEvent(
    val start: Long, val end: Long, val layer: Int, val style: AssStyle, val styles: Map<String, AssStyle>,
    val ml: Float, val mr: Float, val mv: Float, val effect: String, val text: String, val resX: Float, val resY: Float, val wrap: Int, val order: Int,
) {
    /** changes while it is on screen (moves, fades, transforms, karaoke): it is redrawn every frame */
    val animated: Boolean = text.contains("\\move") || text.contains("\\fad") || text.contains("\\t(") || text.contains("\\k") || text.contains("\\K")

    /** The text as ExoPlayer's own reader shows it (the override blocks taken out). */
    val plain: String get() = text.replace(BRACES, "").replace("\\N", "\n").replace("\\n", "\n").replace("\\h", "\u00A0")

    fun timed(newStart: Long, newEnd: Long) = AssEvent(newStart, newEnd, layer, style, styles, ml, mr, mv, effect, text, resX, resY, wrap, order)

    private companion object { val BRACES = Regex("\\{[^}]*\\}") }
}

/** The header of a script: the size the positions are written for, the wrapping rule and the styles. */
internal class AssHeader(val resX: Float, val resY: Float, val wrap: Int, val styles: Map<String, AssStyle>)

/** "&HAABBGGRR" (or "&HBBGGRR", or a plain number) to ARGB; the file's alpha 00 is solid. */
internal fun assColor(v: String): Int {
    val t = v.trim().trimEnd('&')
    val n = if (t.startsWith("&H", true) || t.startsWith("H", true)) t.substring(t.indexOf('H', ignoreCase = true) + 1).toLongOrNull(16) else t.toLongOrNull()
    val x = n ?: return 0xFFFFFFFF.toInt()
    val a = 255 - ((x shr 24) and 0xFF).toInt()
    val b = ((x shr 16) and 0xFF).toInt(); val g = ((x shr 8) and 0xFF).toInt(); val r = (x and 0xFF).toInt()
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

/** SSA's old alignment numbers (1-3 bottom, 5-7 top, 9-11 middle) as numpad ones. */
internal fun ssaAlign(a: Int): Int = when {
    a >= 9 -> a - 5
    a >= 5 -> a + 2
    else -> a
}.coerceIn(1, 9)

private val DEFAULT_STYLE_FORMAT = listOf("name", "fontname", "fontsize", "primarycolour", "secondarycolour", "outlinecolour", "backcolour", "bold", "italic",
    "underline", "strikeout", "scalex", "scaley", "spacing", "angle", "borderstyle", "outline", "shadow", "alignment", "marginl", "marginr", "marginv", "encoding")
private val DEFAULT_EVENT_FORMAT = listOf("layer", "start", "end", "style", "name", "marginl", "marginr", "marginv", "effect", "text")
private val TIME = Regex("""(\d+):(\d{1,2}):(\d{1,2})[.:](\d{1,2})""")

private fun assTime(s: String): Long? {
    val m = TIME.find(s.trim()) ?: return null
    val g = m.groupValues
    return ((g[1].toLong() * 60 + g[2].toLong()) * 60 + g[3].toLong()) * 1000 + g[4].padEnd(2, '0').take(2).toLong() * 10
}

private class Parsed(val header: AssHeader, val events: List<AssEvent>)

/**
 * Reads [text]. [header] is used for the styles and the size when the text holds events only (an MKV sample), and [eventFormat]
 * names the fields of the Dialogue lines when the text has no Format line of its own.
 */
private fun parse(text: String, header: AssHeader?, eventFormat: List<String>?): Parsed {
    var resX = header?.resX ?: 0f
    var resY = header?.resY ?: 0f
    var wrap = header?.wrap ?: 0
    val styles = LinkedHashMap<String, AssStyle>()
    header?.styles?.let { styles.putAll(it) }
    val events = ArrayList<AssEvent>()
    var section = if (eventFormat != null) "events" else ""
    var styleFmt = DEFAULT_STYLE_FORMAT
    var evFmt = eventFormat ?: DEFAULT_EVENT_FORMAT
    var v4old = false
    for (raw in text.lineSequence()) {
        val line = raw.trim().removePrefix("\uFEFF")
        if (line.startsWith("[")) {
            section = line.trim('[', ']').lowercase()
            if (section == "v4 styles") v4old = true
            continue
        }
        val colon = line.indexOf(':')
        if (colon <= 0 || line.startsWith(";")) continue
        val key = line.substring(0, colon).trim().lowercase()
        val value = line.substring(colon + 1).trimStart()
        when {
            key == "playresx" -> value.trim().toFloatOrNull()?.let { resX = it }
            key == "playresy" -> value.trim().toFloatOrNull()?.let { resY = it }
            key == "wrapstyle" -> value.trim().toIntOrNull()?.let { wrap = it }
            key == "format" && section.endsWith("styles") -> styleFmt = value.split(',').map { it.trim().lowercase() }
            key == "format" -> evFmt = value.split(',').map { it.trim().lowercase() }
            key == "style" -> {
                val p = value.split(',')
                fun f(n: String) = styleFmt.indexOf(n).let { i -> if (i in p.indices) p[i].trim() else null }
                fun num(n: String, d: Float) = f(n)?.toFloatOrNull() ?: d
                fun flag(n: String) = (f(n)?.toIntOrNull() ?: 0) != 0
                val name = f("name") ?: continue
                val al = f("alignment")?.toIntOrNull() ?: 2
                styles[name] = AssStyle(
                    font = f("fontname").orEmpty().ifBlank { "sans-serif" }, size = num("fontsize", 18f),
                    primary = f("primarycolour")?.let(::assColor) ?: 0xFFFFFFFF.toInt(),
                    secondary = f("secondarycolour")?.let(::assColor) ?: 0xFFFF0000.toInt(),
                    outline = (f("outlinecolour") ?: f("tertiarycolour"))?.let(::assColor) ?: 0xFF000000.toInt(),
                    back = f("backcolour")?.let(::assColor) ?: 0x80000000.toInt(),
                    bold = flag("bold"), italic = flag("italic"), underline = flag("underline"), strike = flag("strikeout"),
                    scaleX = num("scalex", 100f), scaleY = num("scaley", 100f), spacing = num("spacing", 0f), angle = num("angle", 0f),
                    borderStyle = f("borderstyle")?.toIntOrNull() ?: 1, outlineW = num("outline", 2f), shadow = num("shadow", 2f),
                    align = if (v4old) ssaAlign(al) else al.coerceIn(1, 9),
                    ml = num("marginl", 10f), mr = num("marginr", 10f), mv = num("marginv", 10f),
                )
            }
            key == "dialogue" && (section == "events" || section.isEmpty()) -> {
                val p = value.split(',', limit = evFmt.size)
                if (p.size < evFmt.size) continue
                fun f(n: String) = evFmt.indexOf(n).let { i -> if (i >= 0) p[i] else null }
                val start = f("start")?.let(::assTime) ?: continue
                val end = f("end")?.let(::assTime) ?: continue
                val name = f("style")?.trim()?.removePrefix("*").orEmpty()
                val st = styles[name] ?: styles["Default"] ?: AssStyle()
                fun m(n: String, d: Float) = f(n)?.trim()?.toFloatOrNull()?.takeIf { it != 0f } ?: d
                events += AssEvent(start, end, f("layer")?.trim()?.toIntOrNull() ?: 0, st, styles, m("marginl", st.ml), m("marginr", st.mr), m("marginv", st.mv),
                    f("effect").orEmpty(), f("text").orEmpty(), 0f, 0f, 0, events.size)
            }
        }
    }
    if (resX <= 0f && resY <= 0f) { resX = 384f; resY = 288f }
    else if (resX <= 0f) resX = resY * 4f / 3f
    else if (resY <= 0f) resY = resX * 3f / 4f
    val h = AssHeader(resX, resY, wrap, styles)
    // the size and the wrapping rule are known only after the whole text was read
    return Parsed(h, events.map { AssEvent(it.start, it.end, it.layer, it.style, styles, it.ml, it.mr, it.mv, it.effect, it.text, resX, resY, wrap, it.order) })
}

/** The header of a script given as text (an MKV track's private data). */
internal fun parseAssHeader(text: String): AssHeader = parse(text, null, null).header

/** The events in an MKV subtitle sample; [format] is the track's Format line. */
internal fun parseAssSample(text: String, header: AssHeader?, format: String?): List<AssEvent> =
    parse(text, header, format?.substringAfter("Format:")?.split(',')?.map { it.trim().lowercase() }).events

/** A whole subtitle file: every event, sorted by its start, with a fast look-up by time. */
internal class AssScript private constructor(private val events: List<AssEvent>) {
    private val longest = events.maxOfOrNull { it.end - it.start } ?: 0L
    val size get() = events.size

    /** The events on screen at [t]. */
    fun active(t: Long): List<AssEvent> {
        var lo = 0; var hi = events.size - 1; var idx = -1
        while (lo <= hi) { val mid = (lo + hi) ushr 1; if (events[mid].start <= t) { idx = mid; lo = mid + 1 } else hi = mid - 1 }
        val out = ArrayList<AssEvent>()
        var i = idx
        while (i >= 0 && events[i].start >= t - longest) { if (t < events[i].end) out.add(events[i]); i-- }
        out.reverse()
        return out
    }

    companion object {
        fun of(text: String): AssScript? {
            if (!text.contains("Dialogue:")) return null
            val list = parse(text, null, null).events.sortedBy { it.start }
            return if (list.isEmpty()) null else AssScript(list)
        }
    }
}
