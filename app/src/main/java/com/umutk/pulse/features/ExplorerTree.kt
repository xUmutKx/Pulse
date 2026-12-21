package com.umutk.pulse.features

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.Look
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * JSON and XML files as a tree that folds open, and as their text (formatted when the file is one long line): JSON (any size the phone can hold), any XML,
 * Android's binary XML (AndroidManifest.xml and the layouts taken out of an APK, which read as garbage before) and Apple's binary plists.
 * A tap folds a branch open or shut, a long press copies the value; the search finds keys and values anywhere and opens the branch they are in.
 */
internal object ExTree {
    val JSON_EXT = setOf("json", "jsonc", "json5", "geojson", "topojson", "webmanifest", "har", "ipynb", "arb", "babelrc", "eslintrc", "prettierrc", "jsonld", "lottie")
    val XML_EXT = setOf("xml", "plist", "xsd", "xsl", "xslt", "rss", "atom", "kml", "gpx", "tcx", "csproj", "vbproj", "fsproj", "resx", "axml", "fxml", "iml", "pom", "xaml",
        "config", "nuspec", "opf", "ncx", "xliff", "xlf", "tmx", "musicxml", "dae", "fb2", "xmp", "wsdl", "storyboard", "xib", "mobileconfig", "entitlements", "svgz-xml", "xul", "rdf", "owl", "glade", "ui", "qrc", "vcxproj", "props", "targets", "manifest")
    /** The largest file shown as a tree (bigger ones open in the code editor, which reads up to 48 MB). */
    const val MAX = 24L * 1024 * 1024

    /** "json", "xml" or null: how [f] opens in the tree viewer. A file of no known extension that is Android binary XML or a binary plist counts as XML. */
    fun kind(f: File): String? {
        if (!f.isFile || f.length() > MAX) return null
        val e = f.extension.lowercase()
        if (e in JSON_EXT) return "json"
        if (e in XML_EXT) return "xml"
        if ((e.isEmpty() || e in setOf("bin", "dat", "arsc-xml")) && FileDecode.binaryText(f)) return "xml"
        return null
    }

    /** One branch or leaf. type: 0 object, 1 array, 2 string, 3 number, 4 true/false, 5 null, 6 XML element, 7 XML attribute, 8 XML text. */
    class Node(val key: String, val type: Int, val value: String, val kids: List<Node>)

    class Doc(val text: String, val root: Node?, val kind: String, val note: String, val error: String?)

    fun load(f: File, kind: String): Doc {
        val d = FileDecode.read(f, MAX) ?: return Doc("", null, kind, "", tr("Could not read the file", "Dosya okunamadı"))
        val note = when (d.kind) {
            "axml" -> tr("Android binary XML", "Android ikili XML")
            "bplist" -> tr("Binary property list", "İkili plist")
            else -> if (d.charset.equals("UTF-8", true)) "" else d.charset
        }
        return try {
            val root = if (kind == "json") json(org.json.JSONTokener(d.text).nextValue(), "") else xml(d.text)
            // a file written on one line (minified JSON) reads better formatted
            val lines = d.text.count { it == '\n' }
            val text = if (kind == "json" && d.text.length > 400 && lines < d.text.length / 400) pretty(root) else d.text
            Doc(text, root, kind, note, null)
        } catch (e: Throwable) {
            Doc(d.text, null, kind, note, e.message ?: e.javaClass.simpleName)
        }
    }

    private fun num(v: Number): String = if (v is Double && v == Math.rint(v) && Math.abs(v) < 1e15) v.toLong().toString() else v.toString()

    fun json(v: Any?, key: String): Node = when {
        v == null || v == JSONObject.NULL -> Node(key, 5, "null", emptyList())
        v is JSONObject -> Node(key, 0, "", v.keys().asSequence().toList().map { k -> json(v.opt(k), k) })
        v is JSONArray -> Node(key, 1, "", (0 until v.length()).map { json(v.opt(it), it.toString()) })
        v is Boolean -> Node(key, 4, v.toString(), emptyList())
        v is Number -> Node(key, 3, num(v), emptyList())
        else -> Node(key, 2, v.toString(), emptyList())
    }

    private class Build(val tag: String, val attrs: List<Node>) { val kids = ArrayList<Node>() }

    fun xml(text: String): Node {
        val p = android.util.Xml.newPullParser()
        runCatching { p.setFeature("http://xmlpull.org/v1/doc/features.html#relaxed", true) }
        p.setInput(java.io.StringReader(text))
        val stack = ArrayList<Build>().apply { add(Build("", emptyList())) }
        var ev = p.eventType
        while (ev != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            when (ev) {
                org.xmlpull.v1.XmlPullParser.START_TAG -> stack += Build(p.name, (0 until p.attributeCount).map { i ->
                    Node((p.getAttributePrefix(i)?.let { "$it:" } ?: "") + p.getAttributeName(i), 7, p.getAttributeValue(i).orEmpty(), emptyList())
                })
                org.xmlpull.v1.XmlPullParser.END_TAG -> if (stack.size > 1) {
                    val b = stack.removeAt(stack.lastIndex)
                    stack.last().kids += element(b)
                }
                org.xmlpull.v1.XmlPullParser.TEXT -> p.text?.trim()?.takeIf { it.isNotEmpty() }?.let { stack.last().kids += Node("", 8, it, emptyList()) }
            }
            ev = p.next()
        }
        while (stack.size > 1) { val b = stack.removeAt(stack.lastIndex); stack.last().kids += element(b) }
        return Node("", 6, "", stack.first().kids)
    }

    private val NAMES = listOf("android:name", "name", "id", "android:id", "key", "type", "android:value", "value", "title", "label", "android:label")

    private fun element(b: Build): Node {
        // a line that says which one it is: its name (or id, key ...) or its only text
        val sum = NAMES.firstNotNullOfOrNull { n -> b.attrs.firstOrNull { it.key == n }?.value }
            ?: b.kids.singleOrNull()?.takeIf { it.type == 8 }?.value ?: ""
        return Node(b.tag, 6, sum.take(120), b.attrs + b.kids)
    }

    private fun q(s: String) = buildString {
        append('"')
        for (c in s) when (c) { '"' -> append("\\\""); '\\' -> append("\\\\"); '\n' -> append("\\n"); '\r' -> append("\\r"); '\t' -> append("\\t"); else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c) }
        append('"')
    }

    /** JSON text of [n], two spaces per level (the order of the keys is kept). */
    fun pretty(n: Node): String = StringBuilder().also { pr(n, 0, it) }.toString()

    private fun pr(n: Node, d: Int, sb: StringBuilder) {
        fun ind(k: Int) { repeat(k) { sb.append("  ") } }
        when (n.type) {
            0, 1 -> {
                val obj = n.type == 0
                if (n.kids.isEmpty()) { sb.append(if (obj) "{}" else "[]"); return }
                sb.append(if (obj) "{\n" else "[\n")
                n.kids.forEachIndexed { i, k ->
                    ind(d + 1); if (obj) sb.append(q(k.key)).append(": ")
                    pr(k, d + 1, sb); if (i < n.kids.lastIndex) sb.append(','); sb.append('\n')
                }
                ind(d); sb.append(if (obj) "}" else "]")
            }
            2 -> sb.append(q(n.value))
            else -> sb.append(n.value)
        }
    }

    /** The text a long press copies: a leaf's value, a branch's JSON (or XML element as a line). */
    fun copyText(n: Node): String = when (n.type) {
        0, 1 -> pretty(n)
        6 -> "<" + n.key + n.kids.filter { it.type == 7 }.joinToString("") { " " + it.key + "=\"" + it.value + "\"" } + ">"
        else -> n.value
    }

    class Row(val n: Node, val depth: Int, val path: String)

    /** The rows on screen: the root's own children and every branch that is open. */
    fun rows(root: Node, open: Set<String>): List<Row> {
        val out = ArrayList<Row>()
        fun walk(n: Node, depth: Int, path: String) {
            out += Row(n, depth, path)
            if (path in open) n.kids.forEachIndexed { i, k -> walk(k, depth + 1, "$path/$i") }
        }
        root.kids.forEachIndexed { i, k -> walk(k, 0, "$i") }
        return out
    }

    /** Up to [limit] places whose key or value holds [q], with the keys that lead there. */
    fun find(root: Node, q: String, limit: Int = 400): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        fun walk(n: Node, path: String, label: String) {
            if (out.size >= limit) return
            val here = if (label.isEmpty()) n.key else if (n.key.isEmpty()) label else "$label › ${n.key}"
            if (n.key.contains(q, true) || (n.value.isNotEmpty() && n.type != 6 && n.value.contains(q, true))) out += path to (here + (if (n.type in 2..5 || n.type == 7 || n.type == 8) " = " + n.value.take(80) else ""))
            n.kids.forEachIndexed { i, k -> walk(k, "$path/$i", here) }
        }
        root.kids.forEachIndexed { i, k -> walk(k, "$i", "") }
        return out
    }

    fun count(n: Node): Int = 1 + n.kids.sumOf { count(it) }
}

@Composable
private fun Chevron(open: Boolean, tint: Color) {
    Canvas(Modifier.size(16.dp).rotate(if (open) 90f else 0f)) {
        val w = size.width; val h = size.height
        drawLine(tint, Offset(w * .38f, h * .25f), Offset(w * .66f, h * .5f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(tint, Offset(w * .66f, h * .5f), Offset(w * .38f, h * .75f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
    }
}

/** The tree / text viewer of a JSON or XML file. [onCode] opens the same file in the code editor (to change it). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ExTreeViewer(f: File, kind: String, onClose: () -> Unit, onCode: () -> Unit) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val doc by produceState<ExTree.Doc?>(null, f) { value = withContext(Dispatchers.IO) { ExTree.load(f, kind) } }
    var tab by remember(f) { mutableStateOf(0) }
    var open by remember(f) { mutableStateOf<Set<String>>(emptySet()) }
    var searching by remember(f) { mutableStateOf(false) }
    var query by remember(f) { mutableStateOf("") }
    val list = rememberLazyListState()
    val textList = rememberLazyListState()
    val dark = T.bg.luminance() < .5f
    val cKey = Look.accent
    val cStr = if (dark) Color(0xFF98C379) else Color(0xFF22863A)
    val cNum = if (dark) Color(0xFFD19A66) else Color(0xFFB45F06)
    val cKw = if (dark) Color(0xFFC678DD) else Color(0xFF7B3FB5)
    val cTag = if (dark) Color(0xFF61AFEF) else Color(0xFF0B5CAD)
    // the first level opens by itself (an XML file's root element too)
    LaunchedEffect(doc) {
        val r = doc?.root ?: return@LaunchedEffect
        if (doc?.error == null) open = if (kind == "xml") setOf("0") else r.kids.indices.filter { r.kids[it].kids.size <= 400 }.map { "$it" }.toSet()
        if (r.kids.isEmpty() || doc?.error != null) tab = 1
    }
    val rows = remember(doc, open) { doc?.root?.let { ExTree.rows(it, open) }.orEmpty() }
    var hits by remember(f) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(query, doc) {
        val r = doc?.root
        if (query.isBlank() || r == null) { hits = emptyList(); return@LaunchedEffect }
        delay(180)
        hits = withContext(Dispatchers.Default) { ExTree.find(r, query.trim()) }
    }
    val lines = remember(doc) { doc?.text?.lines().orEmpty() }
    val fr = remember { FocusRequester() }
    BackHandler(searching) { searching = false; query = "" }

    fun copy(s: String) {
        clip.setText(AnnotatedString(s))
        android.widget.Toast.makeText(ctx, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(T.bg)) {
            // the top row: close, the name (and what it is), search, copy, code editor
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clickable { if (searching) { searching = false; query = "" } else onClose() }, contentAlignment = Alignment.Center) { PIcon(if (searching) "back" else "close", T.text, 22.dp) }
                if (searching) {
                    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
                    Box(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                        if (query.isEmpty()) Text(tr("Find a key or value", "Anahtar ya da değer ara"), color = T.sub, fontSize = 15.sp)
                        BasicTextField(query, { query = it }, Modifier.fillMaxWidth().focusRequester(fr), singleLine = true,
                            textStyle = TextStyle(color = T.text, fontSize = 15.sp), cursorBrush = SolidColor(Look.accent))
                    }
                } else Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                    Text(f.name, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val d = doc
                    val sub = listOfNotNull(if (kind == "json") "JSON" else "XML", d?.note?.takeIf { it.isNotEmpty() }, if (lines.isNotEmpty()) "${lines.size} " + tr("lines", "satır") else null).joinToString("  ·  ")
                    Text(sub, color = T.sub, fontSize = 12.sp, maxLines = 1)
                }
                if (!searching && doc?.root != null) Box(Modifier.size(44.dp).clickable { searching = true; tab = 0 }, contentAlignment = Alignment.Center) { PIcon("search", T.text, 22.dp) }
                if (!searching) Box(Modifier.size(44.dp).clickable { doc?.text?.let { copy(it) } }, contentAlignment = Alignment.Center) { PIcon("copy", T.text, 21.dp) }
                if (!searching) Box(Modifier.size(44.dp).clickable { onCode() }, contentAlignment = Alignment.Center) { PIcon("edit", Look.accent, 22.dp) }
            }
            // Tree | Text
            if (!searching) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                listOf(tr("Tree", "Ağaç"), tr("Text", "Metin")).forEachIndexed { i, label ->
                    val on = tab == i
                    Column(Modifier.clickable { tab = i }.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, color = if (on) Look.accent else T.sub, fontSize = 14.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                        Box(Modifier.padding(top = 4.dp).width(28.dp).height(2.dp).background(if (on) Look.accent else Color.Transparent))
                    }
                }
            }
            val d = doc
            when {
                d == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(tr("Reading…", "Okunuyor…"), color = T.sub) }
                searching && query.isNotBlank() -> LazyColumn(Modifier.fillMaxSize()) {
                    if (hits.isEmpty()) item { Text(tr("Nothing found", "Bulunamadı"), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(16.dp)) }
                    itemsIndexed(hits) { _, (path, label) ->
                        Text(label, color = T.text, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().clickable {
                            // open every branch on the way, go back to the tree and scroll to it
                            val parts = path.split('/')
                            val add = (1 until parts.size).map { parts.take(it).joinToString("/") }
                            open = open + add
                            searching = false; query = ""; tab = 0
                            scope.launch {
                                delay(60)
                                val i = ExTree.rows(d.root ?: return@launch, open).indexOfFirst { it.path == path }
                                if (i >= 0) list.scrollToItem((i - 3).coerceAtLeast(0))
                            }
                        }.padding(horizontal = 16.dp, vertical = 10.dp))
                    }
                }
                tab == 0 && d.root != null -> Box(Modifier.fillMaxSize()) {
                  FastScroller(list, Look.accent, Modifier.align(Alignment.CenterEnd).zIndex(1f))
                  LazyColumn(Modifier.fillMaxSize(), state = list) {
                    itemsIndexed(rows, key = { _, r -> r.path }) { _, r ->
                        val n = r.n
                        val isOpen = r.path in open
                        val branch = n.kids.isNotEmpty()
                        Row(Modifier.fillMaxWidth().combinedClickable(onClick = { if (branch) open = if (isOpen) open - r.path else open + r.path }, onLongClick = { copy(ExTree.copyText(n)) })
                            .padding(start = (6 + r.depth * 14).dp, end = 10.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) { if (branch) Chevron(isOpen, T.sub) }
                            val line = buildAnnotatedString {
                                when (n.type) {
                                    6 -> { withStyle(SpanStyle(color = cTag, fontWeight = FontWeight.SemiBold)) { append(n.key) }; if (n.value.isNotEmpty()) withStyle(SpanStyle(color = T.sub)) { append("  " + n.value) } }
                                    7 -> { withStyle(SpanStyle(color = T.sub)) { append(n.key) }; withStyle(SpanStyle(color = T.sub)) { append(" = ") }; withStyle(SpanStyle(color = cStr)) { append(n.value) } }
                                    8 -> withStyle(SpanStyle(color = T.text)) { append(n.value) }
                                    else -> {
                                        if (n.key.isNotEmpty()) { withStyle(SpanStyle(color = if (n.key.all { it.isDigit() }) T.sub else cKey)) { append(n.key) }; withStyle(SpanStyle(color = T.sub)) { append(": ") } }
                                        when (n.type) {
                                            0, 1 -> withStyle(SpanStyle(color = T.sub)) {
                                                append(if (n.type == 0) "{${n.kids.size}}" else "[${n.kids.size}]")
                                                // a closed object shows its first plain values (code: TR · name: Türkiye)
                                                if (!isOpen && n.type == 0) n.kids.filter { it.type in 2..5 }.take(3).takeIf { it.isNotEmpty() }?.let { l -> append("  " + l.joinToString(" · ") { it.key + ": " + it.value }.take(90)) }
                                            }
                                            2 -> withStyle(SpanStyle(color = cStr)) { append(n.value) }
                                            3 -> withStyle(SpanStyle(color = cNum)) { append(n.value) }
                                            else -> withStyle(SpanStyle(color = cKw)) { append(n.value) }
                                        }
                                    }
                                }
                            }
                            Text(line, fontSize = 14.sp, maxLines = if (branch) 1 else 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 2.dp))
                        }
                    }
                  }
                }
                else -> Column(Modifier.fillMaxSize()) {
                    d.error?.let { Text(tr("Could not read it as ", "Şu olarak okunamadı: ") + (if (kind == "json") "JSON" else "XML") + " · " + it, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), maxLines = 3) }
                    val ext = if (kind == "json") "json" else "xml"
                    val digits = lines.size.toString().length
                    Box(Modifier.fillMaxSize()) {
                    FastScroller(textList, Look.accent, Modifier.align(Alignment.CenterEnd).zIndex(1f))
                    LazyColumn(Modifier.fillMaxSize(), state = textList) {
                        itemsIndexed(lines) { i, l ->
                            Row(Modifier.fillMaxWidth().padding(end = 8.dp)) {
                                Text((i + 1).toString().padStart(digits), color = T.sub.copy(alpha = .6f), fontSize = 12.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(start = 8.dp, end = 8.dp))
                                Text(if (l.length > 4000) AnnotatedString(l) else com.umutk.pulse.SyntaxColor.color(l, ext, dark), color = T.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}
