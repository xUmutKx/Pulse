package com.umutk.pulse.extras.notes

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PCheck

private val NUM = Regex("^(\\d+)\\. (.*)$")
private val CHECK = Regex("^\\s*(?:[-*] )?\\[( |x|X)] (.*)$")

/** Markdown-lite: "#" and "##" headings, "-" bullets, **bold**, and "[ ]" / "[x]" checklist lines that tick on tap. */
@Composable
fun NoteBody(body: String, size: Int, ink: Color, accent: Color, onBody: (String) -> Unit) {
    val lines = body.split("\n")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEachIndexed { i, raw ->
            val line = raw.trimEnd()
            val check = CHECK.find(line)
            when {
                check != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                    val on = check.groupValues[1] != " "
                    PCheck(on, { onBody(toggle(lines, i)) })
                    Text(mdInline(check.groupValues[2]), color = if (on) ink.copy(alpha = .5f) else ink, fontSize = size.sp)
                }
                line.startsWith("## ") -> Text(mdInline(line.removePrefix("## ")), color = ink, fontSize = (size + 3).sp, fontWeight = FontWeight.SemiBold)
                line.startsWith("# ") -> Text(mdInline(line.removePrefix("# ")), color = ink, fontSize = (size + 7).sp, fontWeight = FontWeight.Bold)
                line.startsWith("- ") || line.startsWith("* ") -> Row {
                    Text("•  ", color = accent, fontSize = size.sp)
                    Text(mdInline(line.drop(2)), color = ink, fontSize = size.sp, modifier = Modifier.weight(1f, fill = false))
                }
                NUM.find(line) != null -> Row {
                    Text(NUM.find(line)!!.groupValues[1] + ".  ", color = accent, fontSize = size.sp)
                    Text(mdInline(NUM.find(line)!!.groupValues[2]), color = ink, fontSize = size.sp, modifier = Modifier.weight(1f, fill = false))
                }
                line.startsWith("> ") -> Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                    Box(Modifier.width(3.dp).fillMaxHeight().background(accent)); Text(mdInline(line.drop(2)), color = ink.copy(alpha = .8f), fontSize = size.sp, modifier = Modifier.padding(start = 8.dp))
                }
                NOTE_IMG.matches(line) -> {
                    val c = androidx.compose.ui.platform.LocalContext.current
                    val name = NOTE_IMG.find(line)!!.groupValues[1]
                    val bmp = androidx.compose.runtime.remember(name) { NotesMedia.image(c, name) }
                    if (bmp != null) androidx.compose.foundation.Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth().heightIn(max = 280.dp), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                }
                line.isBlank() -> Spacer(Modifier.height((size / 2).dp))
                else -> Text(mdInline(line), color = ink, fontSize = size.sp, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** The body with the checkbox on line [index] flipped. */
fun toggle(lines: List<String>, index: Int): String = lines.mapIndexed { j, l ->
    if (j != index) l
    else if (l.contains("[ ]")) l.replaceFirst("[ ]", "[x]")
    else l.replaceFirst(Regex("\\[[xX]]"), "[ ]")
}.joinToString("\n")

/** Inline marks in one line, removed from the text: **bold**, *italic*, __underline__, ~~strike~~, ==highlight==. */
fun mdInline(s: String): AnnotatedString = buildAnnotatedString {
    var bold = false; var ital = false; var under = false; var strike = false; var mark = false
    fun style() = SpanStyle(
        fontWeight = if (bold) FontWeight.Bold else null, fontStyle = if (ital) androidx.compose.ui.text.font.FontStyle.Italic else null,
        textDecoration = when { under && strike -> androidx.compose.ui.text.style.TextDecoration.combine(listOf(androidx.compose.ui.text.style.TextDecoration.Underline, androidx.compose.ui.text.style.TextDecoration.LineThrough)); under -> androidx.compose.ui.text.style.TextDecoration.Underline; strike -> androidx.compose.ui.text.style.TextDecoration.LineThrough; else -> null },
        background = if (mark) Color(0x88FFEB3B) else Color.Unspecified,
    )
    val buf = StringBuilder()
    fun flush() { if (buf.isNotEmpty()) { withStyle(style()) { append(buf.toString()) }; buf.clear() } }
    var i = 0
    while (i < s.length) {
        when {
            s.startsWith("**", i) -> { flush(); bold = !bold; i += 2 }
            s.startsWith("__", i) -> { flush(); under = !under; i += 2 }
            s.startsWith("~~", i) -> { flush(); strike = !strike; i += 2 }
            s.startsWith("==", i) -> { flush(); mark = !mark; i += 2 }
            s[i] == '*' -> { flush(); ital = !ital; i += 1 }
            else -> { buf.append(s[i]); i++ }
        }
    }
    flush()
}

/** The text with every match of [q] in bold accent colour (search highlight). */
fun highlight(text: String, q: String, accent: Color): AnnotatedString {
    if (q.isBlank()) return AnnotatedString(text)
    return buildAnnotatedString {
        var at = 0
        while (true) {
            val hit = text.indexOf(q, at, ignoreCase = true)
            if (hit < 0) { append(text.substring(at)); break }
            append(text.substring(at, hit))
            withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) { append(text.substring(hit, hit + q.length)) }
            at = hit + q.length
        }
    }
}

/**
 * The writing field shows the note as it will look (as Samsung Notes does): bold is bold, a heading is big, a highlight is marked; the marks that make them
 * (**, *, __, ~~, ==, "# ") stay in the text but are drawn almost to nothing, so the field never shows raw symbols. The text and its places do not change.
 */
class NoteLiveStyle(private val size: Int, private val accent: Color) : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: AnnotatedString): androidx.compose.ui.text.input.TransformedText =
        androidx.compose.ui.text.input.TransformedText(noteStyled(text.text, size, accent), androidx.compose.ui.text.input.OffsetMapping.Identity)
    override fun equals(other: Any?) = other is NoteLiveStyle && other.size == size && other.accent == accent
    override fun hashCode() = size * 31 + accent.hashCode()
}

private val HIDE = SpanStyle(color = Color.Transparent, fontSize = 1.sp, letterSpacing = 0.sp)

internal fun noteStyled(t: String, size: Int, accent: Color): AnnotatedString = androidx.compose.ui.text.AnnotatedString.Builder(t).apply {
    var at = 0
    for (line in t.split("\n")) {
        val end = at + line.length
        when {
            line.startsWith("## ") -> { addStyle(HIDE, at, at + 3); addStyle(SpanStyle(fontSize = (size + 3).sp, fontWeight = FontWeight.SemiBold), at + 3, end) }
            line.startsWith("# ") -> { addStyle(HIDE, at, at + 2); addStyle(SpanStyle(fontSize = (size + 7).sp, fontWeight = FontWeight.Bold), at + 2, end) }
            line.startsWith("> ") -> { addStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold), at, at + 1); addStyle(SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), at + 2, end) }
            line.startsWith("- ") || line.startsWith("* ") -> addStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold), at, at + 1)
            else -> NUM.find(line)?.let { m -> addStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold), at, at + m.groupValues[1].length + 1) }
        }
        CHECK.find(line)?.let { m ->
            val box = line.indexOf('[')
            if (box >= 0) addStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold), at + box, at + box + 3)
            if (m.groupValues[1] != " ") addStyle(SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough, color = Color.Gray), at + box + 4, end)
        }
        // inline marks: each pair styles what lies between it; the marks themselves are hidden
        val open = HashMap<String, Int>()
        var i = 0
        while (i < line.length) {
            val mk = when {
                line.startsWith("**", i) -> "**"; line.startsWith("__", i) -> "__"; line.startsWith("~~", i) -> "~~"; line.startsWith("==", i) -> "=="
                line[i] == '*' -> "*"; else -> null
            }
            if (mk == null) { i++; continue }
            val st = open.remove(mk)
            if (st == null) open[mk] = i
            else {
                val style = when (mk) {
                    "**" -> SpanStyle(fontWeight = FontWeight.Bold)
                    "*" -> SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                    "__" -> SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
                    "~~" -> SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)
                    else -> SpanStyle(background = Color(0x88FFEB3B))
                }
                addStyle(HIDE, at + st, at + st + mk.length)
                addStyle(style, at + st + mk.length, at + i)
                addStyle(HIDE, at + i, at + i + mk.length)
            }
            i += mk.length
        }
        at = end + 1
    }
}.toAnnotatedString()
