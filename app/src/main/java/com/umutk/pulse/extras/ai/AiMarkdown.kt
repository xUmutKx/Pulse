package com.umutk.pulse.extras.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/** Text cleaned for the bubble: no return characters, no run of empty lines, no spaces at the ends. */
internal fun cleanAnswer(s: String): String = s.replace("\r", "").replace(Regex("\n{3,}"), "\n\n").trim()

private sealed class MdBlock {
    class Para(val lines: List<String>) : MdBlock()
    class Head(val level: Int, val text: String) : MdBlock()
    /** A list: each item with its depth (0 top) and its mark ("3." for a numbered step, "" for a bullet). */
    class Bullet(val items: List<Triple<Int, String, String>>, val ordered: Boolean) : MdBlock()
    class Code(val lang: String, val code: String) : MdBlock()
    class Quote(val lines: List<String>) : MdBlock()
    class Table(val rows: List<List<String>>) : MdBlock()
    object Rule : MdBlock()
}

private val NUM = Regex("""(\d+)[.)]\s+(.*)""")
private fun isItem(t: String) = t.startsWith("- ") || t.startsWith("* ") || t.startsWith("+ ") || t.startsWith("• ") || NUM.matches(t)
private fun cells(l: String) = l.trim().trim('|').split('|').map { it.trim() }

/** A small Markdown reader: headings, bullet and numbered lists (nested too), fenced code, quotes, tables, rules, bold, italic and inline code. Anything else is text. */
private fun parseMd(src: String): List<MdBlock> {
    val out = mutableListOf<MdBlock>()
    val lines = cleanAnswer(src).lines()
    var i = 0
    val para = mutableListOf<String>()
    fun flush() { if (para.isNotEmpty()) { out += MdBlock.Para(para.toList()); para.clear() } }
    while (i < lines.size) {
        val l = lines[i]; val t = l.trimStart()
        when {
            t.startsWith("```") || t.startsWith("~~~") -> {
                flush()
                val fence = t.take(3)
                val lang = t.drop(3).trim()
                val code = StringBuilder(); i++
                // a block still being written (no closing fence yet) shows as code all the same
                while (i < lines.size && !lines[i].trimStart().startsWith(fence)) { code.append(lines[i]).append('\n'); i++ }
                out += MdBlock.Code(lang, code.toString().trimEnd('\n'))
                i++; continue
            }
            t.isEmpty() -> flush()
            t.startsWith("#") && t.trimStart('#').startsWith(" ") -> {
                flush(); val level = t.takeWhile { it == '#' }.length.coerceIn(1, 3)
                out += MdBlock.Head(level, t.trimStart('#').trim().trimEnd('#').trim())
            }
            t.matches(Regex("""(-{3,}|\*{3,}|_{3,})""")) -> { flush(); out += MdBlock.Rule }
            t.startsWith(">") -> {
                flush(); val q = mutableListOf<String>()
                while (i < lines.size && lines[i].trimStart().startsWith(">")) { q += lines[i].trimStart().removePrefix(">").trimStart(); i++ }
                out += MdBlock.Quote(q); continue
            }
            t.startsWith("|") && t.count { it == '|' } >= 2 -> {
                flush(); val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trimStart().startsWith("|")) {
                    val r = cells(lines[i])
                    // the line under the head (|---|:---:|) only draws the table's lines
                    if (!r.all { it.matches(Regex(""":?-{2,}:?""")) || it.isEmpty() }) rows += r
                    i++
                }
                out += MdBlock.Table(rows); continue
            }
            isItem(t) -> {
                flush()
                val ordered = NUM.matches(t)
                val items = mutableListOf<Triple<Int, String, String>>()
                while (i < lines.size) {
                    val raw = lines[i]; val u = raw.trimStart()
                    if (u.isEmpty()) {
                        // one empty line between items keeps the list together
                        if (i + 1 < lines.size && isItem(lines[i + 1].trimStart())) { i++; continue } else break
                    }
                    val depth = ((raw.length - u.length) / 2).coerceAtMost(3)
                    val m = NUM.matchEntire(u)
                    when {
                        m != null -> items += Triple(depth, m.groupValues[1] + ".", m.groupValues[2])
                        isItem(u) -> items += Triple(depth, "", u.substring(2))
                        depth > 0 && items.isNotEmpty() -> { val (d, k, b) = items.removeAt(items.size - 1); items += Triple(d, k, b + " " + u) }
                        else -> break
                    }
                    i++
                }
                out += MdBlock.Bullet(items, ordered)
                continue
            }
            else -> para += l
        }
        i++
    }
    flush()
    return out
}

/** Bold (**x** or __x__), italic (*x*), strike (~~x~~) and code (`x`) inside one line. */
private fun inlineMd(s: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < s.length) {
        when {
            (s.startsWith("**", i) || s.startsWith("__", i)) && s.indexOf(s.substring(i, i + 2), i + 2) > i + 2 -> {
                val e = s.indexOf(s.substring(i, i + 2), i + 2)
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(inlineMd(s.substring(i + 2, e))) }
                i = e + 2
            }
            s.startsWith("~~", i) && s.indexOf("~~", i + 2) > i + 2 -> {
                val e = s.indexOf("~~", i + 2)
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append(s.substring(i + 2, e)) }
                i = e + 2
            }
            s[i] == '`' && s.indexOf('`', i + 1) > i -> {
                val e = s.indexOf('`', i + 1)
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x2EFFFFFF), color = Color(0xFFFFC799))) { append("\u2009" + s.substring(i + 1, e) + "\u2009") }
                i = e + 1
            }
            s[i] == '*' && i + 1 < s.length && s[i + 1] != ' ' && s.indexOf('*', i + 1) > i + 1 -> {
                val e = s.indexOf('*', i + 1)
                withStyle(SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) { append(s.substring(i + 1, e)) }
                i = e + 1
            }
            else -> { append(s[i]); i++ }
        }
    }
}

/** The file kind [SyntaxColor] colours for a code block's language name. */
private fun extOf(lang: String): String = when (val l = lang.lowercase(java.util.Locale.ROOT).trim()) {
    "kotlin" -> "kt"; "python", "python3", "py" -> "py"; "javascript", "js", "jsx", "node" -> "js"; "typescript", "ts", "tsx" -> "ts"
    "java" -> "java"; "c", "cpp", "c++", "h", "hpp", "cs", "csharp", "c#" -> "cpp"; "bash", "sh", "shell", "zsh", "console", "terminal" -> "sh"
    "json" -> "json"; "html", "xml", "svg" -> "html"; "yaml", "yml" -> "yml"; "sql" -> "sql"; "go", "golang" -> "go"; "rust", "rs" -> "rs"
    "swift" -> "swift"; "php" -> "php"; "ruby", "rb" -> "rb"; "dart" -> "dart"; "gradle", "groovy" -> "gradle"; "css", "scss" -> "css"
    "" , "text", "txt", "plaintext" -> "code"
    else -> l
}

private fun copyText(c: Context, text: String) {
    runCatching { (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Pulse AI", text)) }
}

/** The answer drawn as Markdown, in the chat's colours. Code blocks scroll sideways and have their own copy button. */
@Composable
internal fun AiMarkdown(text: String, color: Color, modifier: Modifier = Modifier) {
    val c = LocalContext.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parseMd(text).forEach { b ->
            when (b) {
                is MdBlock.Head -> Text(inlineMd(b.text), color = color,
                    fontSize = when (b.level) { 1 -> 20.sp; 2 -> 18.sp; else -> 16.sp }, fontWeight = FontWeight.SemiBold)
                is MdBlock.Para -> Text(inlineMd(b.lines.joinToString("\n")), color = color, fontSize = 15.sp, lineHeight = 22.sp)
                is MdBlock.Bullet -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    b.items.forEach { (depth, mark, body) ->
                        Row(Modifier.padding(start = (depth * 16).dp), verticalAlignment = Alignment.Top) {
                            // a numbered step: its number in a small round badge; a bullet: a dot (an open one under another item)
                            if (mark.isNotEmpty()) Box(Modifier.padding(top = 1.dp, end = 10.dp).size(22.dp).clip(RoundedCornerShape(11.dp)).background(color.copy(alpha = .14f)),
                                contentAlignment = Alignment.Center) { Text(mark.dropLast(1), color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                            else Text(if (depth == 0) "•" else "◦", color = color, fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp, end = 10.dp))
                            Text(inlineMd(body), color = color, fontSize = 15.sp, lineHeight = 22.sp)
                        }
                    }
                }
                is MdBlock.Quote -> Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                    Box(Modifier.width(3.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = .35f)))
                    Text(inlineMd(b.lines.joinToString("\n")), color = color.copy(alpha = .8f), fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(start = 10.dp))
                }
                MdBlock.Rule -> Box(Modifier.fillMaxWidth().height(1.dp).background(color.copy(alpha = .18f)))
                is MdBlock.Table -> Row(Modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = .05f)).horizontalScroll(rememberScrollState())) {
                    // one column at a time, so every column is as wide as its widest cell
                    val n = b.rows.maxOfOrNull { it.size } ?: 0
                    for (col in 0 until n) Column {
                        b.rows.forEachIndexed { r, row ->
                            Text(inlineMd(row.getOrElse(col) { "" }), color = color, fontSize = 14.sp, fontWeight = if (r == 0) FontWeight.SemiBold else null,
                                modifier = Modifier.background(if (r == 0) color.copy(alpha = .08f) else Color.Transparent).padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
                is MdBlock.Code -> Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF1E1E1E))) {
                    Row(Modifier.fillMaxWidth().background(Color(0xFF2A2A2A)).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("code", Color(0xFF9A9A9A), 14.dp)
                        Text(b.lang.ifEmpty { "code" }, color = Color(0xFF9A9A9A), fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp).weight(1f))
                        var done by androidx.compose.runtime.remember(b.code) { androidx.compose.runtime.mutableStateOf(false) }
                        Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable { copyText(c, b.code); done = true }.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon(if (done) "check" else "copy", Color(0xFF9A9A9A), 16.dp)
                            Text(if (done) tr("Copied", "Kopyalandı") else tr("Copy", "Kopyala"), color = Color(0xFF9A9A9A), fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                    val colored = androidx.compose.runtime.remember(b.code, b.lang) { com.umutk.pulse.SyntaxColor.color(b.code, extOf(b.lang), true) }
                    androidx.compose.runtime.key(b.code) { SelectionContainer {
                        Text(colored, color = Color(0xFFEDEDED), fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp,
                            softWrap = false, modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp))
                    } }
                }
            }
        }
    }
}

/** The copy button under an answer: the whole answer goes to the clipboard. */
@Composable
internal fun AiCopyRow(text: String) {
    val c = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.clickable { copyText(c, text) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("copy", Color(0xFF9A9A9A), 16.dp)
            Text(tr("Copy", "Kopyala"), color = Color(0xFF9A9A9A), fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
        }
        // keeps the answer in the shared saves (Notes > Saved, CTS, keyboard)
        var kept by androidx.compose.runtime.remember(text) { androidx.compose.runtime.mutableStateOf(false) }
        Row(Modifier.padding(start = 14.dp).clickable(enabled = !kept) { AiSaves.keep(c, text); kept = true }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon(if (kept) "check" else "bookmark", Color(0xFF9A9A9A), 16.dp)
            Text(if (kept) tr("Saved", "Kaydedildi") else tr("Save", "Kaydet"), color = Color(0xFF9A9A9A), fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
        }
    }
}
