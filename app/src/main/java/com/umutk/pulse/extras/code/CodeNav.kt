package com.umutk.pulse.extras.code

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import io.github.rosemoe.sora.widget.CodeEditor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Finding one's way in code, by its words: what a file declares, where a name comes from, where it is used, and giving it another name everywhere. */
object CodeNav {
    /** A place in the code: the file (null: the open one), the line from 0, the column, what the line says. */
    class Hit(val file: File?, val line: Int, val col: Int, val text: String, val depth: Int = 0)

    /** The place to go to once that file is open. */
    var jump: Pair<String, Hit>? = null

    private const val NAME = "([A-Za-z_\$][\\w\$]*)"
    /** What starts a declaration in the usual languages; the name is the first group that is there. */
    private val DECL = listOf(
        Regex("^\\s*(?:(?:export|default|public|private|protected|internal|static|final|abstract|open|override|sealed|data|enum|inline|async|suspend|partial|virtual|pub(?:\\([a-z]+\\))?|unsafe|annotation|value|companion|local|declare)\\s+)*(?:class|interface|object|struct|enum|trait|impl|type|typealias|namespace|module|record|union|protocol|extension|mod)\\s+$NAME"),
        Regex("^\\s*(?:(?:export|default|public|private|protected|internal|static|final|abstract|open|override|inline|async|suspend|operator|infix|tailrec|pub(?:\\([a-z]+\\))?|unsafe|local|extern|const)\\s+)*(?:fun|function\\*?|def|fn|func|sub|proc)\\s+(?:<[^>]*>\\s*)?(?:\\([^)]*\\)\\s*)?(?:[\\w.<>?]+\\.)?$NAME\\s*[<(:{]?"),
        Regex("^\\s*(?:export\\s+)?(?:const|let|var)\\s+$NAME\\s*=\\s*(?:async\\s*)?(?:function|\\([^)]*\\)\\s*=>|\\w+\\s*=>)"),
        // C, Java and their kin: a type, a name and arguments with a body on the same line or the next
        Regex("^\\s*(?:(?:public|private|protected|internal|static|final|abstract|virtual|override|inline|async|synchronized|extern|const|unsigned)\\s+)*(?!return\\b|else\\b|new\\b|throw\\b|case\\b|await\\b)[A-Za-z_][\\w:<>,\\[\\]*&? ]*[\\s*&]+$NAME\\s*\\([^;]*\\)\\s*(?:const\\s*)?(?:throws\\s+[\\w., ]+)?\\{?\\s*$"))
    private val FIELD = Regex("^\\s*(?:(?:export|public|private|protected|internal|static|final|override|lateinit|readonly|const|abstract|open|pub)\\s+)*(?:val|var|let|const|define|#define)\\s+(?:mut\\s+)?$NAME")
    private val ASSIGN = Regex("^\\s*$NAME\\s*(?::\\s*[\\w\\[\\], .|]+)?\\s*=(?!=)")
    private val HEAD = Regex("^(#{1,6})\\s+(.+)$"); private val HTML = Regex("<(?:h[1-6]|section|main|nav|header|footer|form|script|style|template|body|head)\\b[^>]*>|\\bid=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE); private val CSS = Regex("^\\s*([.#@:a-zA-Z*][^{};]*?)\\s*\\{")
    private val WORDS = setOf("if", "for", "while", "switch", "catch", "when", "return", "else", "do", "try", "sizeof", "synchronized")

    private fun declared(l: String): String? { for (r in DECL) { val n = r.find(l)?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() } ?: continue; if (n !in WORDS) return n }; return null }
    private fun comment(l: String) = l.trimStart().let { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") || it.startsWith("--") }

    /** What the file is made of, in its order. */
    fun outline(text: String, name: String): List<Hit> { val e = name.substringAfterLast('.').lowercase(); val out = ArrayList<Hit>(); var fence = false; val lines = text.lineSequence()
        for ((i, l) in lines.withIndex()) { if (out.size >= 2000) break; if (l.length > 400) continue
            when (e) {
                "md", "markdown" -> { if (l.startsWith("```")) fence = !fence; if (!fence) HEAD.find(l)?.let { out += Hit(null, i, 0, it.groupValues[2], it.groupValues[1].length - 1) } }
                "html", "htm", "xml", "svg" -> HTML.find(l)?.let { out += Hit(null, i, it.range.first, it.groupValues[1].let { id -> if (id.isEmpty()) l.trim().take(60) else "#$id" }) } ?: declared(l)?.let { out += Hit(null, i, 0, it, 1) }
                "css", "scss", "less" -> CSS.find(l)?.let { out += Hit(null, i, 0, it.groupValues[1].trim(), l.takeWhile { c -> c.isWhitespace() }.length / 2) }
                else -> if (!comment(l)) declared(l)?.let { out += Hit(null, i, l.indexOf(it), l.trim().trimEnd('{').trim().take(90), (l.takeWhile { c -> c == ' ' || c == '\t' }.fold(0) { n, c -> n + (if (c == '\t') 4 else 1) } / 4).coerceAtMost(6)) } } }
        return out }

    /** The name the cursor stands in. */
    fun word(ed: CodeEditor): String { val c = ed.cursor; val l = ed.text.getLineString(c.leftLine); var a = c.leftColumn.coerceIn(0, l.length); var b = a; fun ok(ch: Char) = ch.isLetterOrDigit() || ch == '_' || ch == '$'
        while (a > 0 && ok(l[a - 1])) a--; while (b < l.length && ok(l[b])) b++; return l.substring(a, b) }

    private fun whole(w: String) = Regex("(?<![\\w\$])" + Regex.escape(w) + "(?![\\w\$])")
    fun uses(text: String, w: String, file: File?, max: Int = 400): List<Hit> { if (w.isEmpty()) return emptyList(); val out = ArrayList<Hit>(); val r = whole(w); for ((i, l) in text.lineSequence().withIndex()) { if (w !in l) continue; r.find(l)?.let { out += Hit(file, i, it.range.first, l.trim().take(120)) }; if (out.size >= max) break }; return out }

    /** The lines that declare [w]: functions and types first, else the variables. */
    fun definition(text: String, w: String, file: File?): List<Hit> { val hard = ArrayList<Hit>(); val soft = ArrayList<Hit>()
        for ((i, l) in text.lineSequence().withIndex()) { if (w !in l || l.length > 2000 || comment(l)) continue; val h by lazy { Hit(file, i, l.indexOf(w), l.trim().take(120)) }; if (declared(l) == w) hard += h else if (FIELD.find(l)?.groupValues?.get(1) == w || ASSIGN.find(l)?.groupValues?.get(1) == w) soft += h }
        return hard.ifEmpty { soft.take(1) } }

    private val TEXT = setOf("kt", "kts", "java", "py", "js", "mjs", "cjs", "ts", "tsx", "jsx", "c", "h", "cc", "cpp", "hpp", "cs", "go", "rs", "swift", "dart", "php", "rb", "lua", "sh", "bash", "pl", "scala", "groovy", "gradle", "html", "htm", "css", "scss", "less", "xml", "json", "yml", "yaml", "toml", "md", "txt", "sql", "vue", "svelte", "glsl", "wgsl", "r", "m", "mm", "zig", "properties", "ini", "cfg", "smali")
    /** The code files of a project; no build folders, nothing very large. */
    fun files(root: File, max: Int = 4000): List<File> = root.walkTopDown().onEnter { it == root || !it.name.startsWith(".") && it.name !in CODE_SKIP }.filter { it.isFile && it.extension.lowercase() in TEXT && it.length() < 700_000 }.take(max).toList()
    fun read(f: File): String = runCatching { f.readText() }.getOrDefault("")

    /** Another name for [w] in the open editor, as one step that Undo takes back. Returns how many there were. */
    fun rename(ed: CodeEditor, w: String, to: String): Int { val r = whole(w); val t = ed.text; var n = 0; t.beginBatchEdit(); try { for (i in t.lineCount - 1 downTo 0) { val l = t.getLineString(i); if (w !in l) continue; for (m in r.findAll(l).toList().asReversed()) { t.replace(i, m.range.first, i, m.range.last + 1, to); n++ } } } finally { t.endBatchEdit() }; return n }
    fun rename(f: File, w: String, to: String): Int = runCatching { val t = f.readText(); var n = 0; val o = whole(w).replace(t) { n++; to }; if (n > 0) { val tmp = File(f.path + ".pulse-tmp"); tmp.writeText(o); if (!tmp.renameTo(f)) { f.writeText(o); tmp.delete() } }; n }.getOrDefault(0)
    fun valid(s: String) = s.isNotEmpty() && (s[0].isLetter() || s[0] == '_' || s[0] == '$') && s.all { it.isLetterOrDigit() || it == '_' || it == '$' }

    /** Puts the cursor on a place and brings it into view. */
    fun go(ed: CodeEditor, h: Hit) { val l = h.line.coerceIn(0, (ed.text.lineCount - 1).coerceAtLeast(0)); val c = h.col.coerceIn(0, ed.text.getColumnCount(l)); ed.setSelection(l, c); ed.ensurePositionVisible(l, c); ed.requestFocus() }
}
internal val CODE_SKIP = setOf("build", "node_modules", ".git", ".gradle", ".idea", "__pycache__", "target", ".dart_tool", "dist", "venv")

/** The strip under the editor: what is in the file, where a name comes from and is used, or its new name. [mode]: 1 the file's parts, 2 where it is used, 3 another name, 4 more than one declaration. */
@Composable
fun CodeNavBar(h: CodeHandle, mode: Int, name: String, root: File?, here: String, first: String, found: List<CodeNav.Hit>, editing: Boolean, onOpen: ((File) -> Unit)?, onNote: (String) -> Unit, onSave: (() -> Unit) -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var q by remember(mode, first) { mutableStateOf(if (mode == 1) "" else first) }
    var list by remember(mode, first) { mutableStateOf(found) }
    var busy by remember { mutableStateOf(false) }
    val now = { h.ed?.text?.toString().orEmpty() }
    LaunchedEffect(mode, q, h.lines) {
        if (mode == 1) { val t = now(); val all = withContext(Dispatchers.Default) { CodeNav.outline(t, name) }; list = if (q.isBlank()) all else all.filter { it.text.contains(q, true) } }
        if (mode == 2) { delay(250); val w = q.trim(); if (w.isEmpty()) { list = emptyList(); return@LaunchedEffect }; busy = true; val t = now()
            list = withContext(Dispatchers.IO) { val out = ArrayList(CodeNav.uses(t, w, null)); if (root != null && w.length > 1) for (f in CodeNav.files(root)) { if (out.size >= 1000) break; if (f.path != here) out += CodeNav.uses(CodeNav.read(f), w, f, 60) }; out }; busy = false }
    }
    fun rename(all: Boolean) { val ed = h.ed ?: return; val to = q.trim(); if (!CodeNav.valid(to) || to == first || busy) return; busy = true
        val n = CodeNav.rename(ed, first, to)
        if (!all || root == null) { busy = false; onNote("$n"); onClose() }
        else onSave { scope.launch { val m = withContext(Dispatchers.IO) { CodeNav.files(root).filter { it.path != here }.sumOf { CodeNav.rename(it, first, to) } }; busy = false; onNote("${n + m}"); onClose() } } }
    Column(Modifier.fillMaxWidth().background(T.panel).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (mode == 4) Text(first, color = T.text, fontSize = 14.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            else PField(q, { q = it }, if (mode == 3) tr("New name", "Yeni ad") else tr("Search", "Ara"), Modifier.weight(1f), icon = if (mode == 3) "rename" else "search", onDone = { if (mode == 3) rename(false) })
            if (mode == 3 && editing) { PButton(tr("File", "Dosya"), compact = true) { rename(false) }; if (root != null && onOpen != null) PButton(tr("Project", "Proje"), compact = true) { rename(true) } }
            if (mode == 2) Text(if (busy) "…" else "${list.size}", color = T.sub, fontSize = 12.sp)
            Box(Modifier.size(36.dp).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 18.dp) }
        }
        if (mode != 3) LazyColumn(Modifier.fillMaxWidth().heightIn(max = 230.dp).padding(top = 4.dp)) {
            items(list) { hit ->
                Row(Modifier.fillMaxWidth().clickable {
                    val f = hit.file; val ed = h.ed
                    if (f == null || f.path == here) ed?.let { CodeNav.go(it, hit) } else if (onOpen != null) { CodeNav.jump = f.path to hit; onOpen(f) }
                }.padding(vertical = 6.dp).padding(start = (hit.depth * 12).dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(hit.text, color = T.text, fontSize = 13.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text((hit.file?.name?.plus(":") ?: "") + (hit.line + 1), color = T.sub, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
