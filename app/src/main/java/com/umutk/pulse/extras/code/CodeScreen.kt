package com.umutk.pulse.extras.code

import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WrapText
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.AutoAwesome
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** What the toolbar needs of an editor on screen: the view, the folds, and the state of undo, redo and unsaved changes. */
class CodeHandle {
    var ed: CodeEditor? = null
    val folds = PulseCode.Folds()
    var canUndo by mutableStateOf(false)
    var canRedo by mutableStateOf(false)
    var dirty by mutableStateOf(false)
    var lines by mutableStateOf(0)
    /** Our own edits (folding) are not the user's: they do not count as changes. */
    var suppress = false
    var sizeSet = 0f
    fun sync() { ed?.let { canUndo = it.canUndo(); canRedo = it.canRedo(); lines = it.text.lineCount } }
    fun quiet(block: () -> Unit) { suppress = true; try { block() } finally { suppress = false }; sync() }
}

/** The editor view itself: Sora Editor with the TextMate grammar of [lang], in the colours of the look. */
@Composable
fun CodePane(h: CodeHandle, text: String, lang: PulseCode.Lang?, editable: Boolean, wrap: Boolean, textSp: Float, modifier: Modifier = Modifier, bgOverride: androidx.compose.ui.graphics.Color? = null, onText: ((String) -> Unit)? = null, minimap: Boolean = false) {
    val ground = bgOverride ?: T.bg
    val dark = ground.luminance() < .5f
    val bg = ground.toArgb()
    // the view is made once: what it calls on a change must be the latest
    val onTextNow by androidx.compose.runtime.rememberUpdatedState(onText)
    // where the view is (0 top … 1 bottom), for the thumb on the right edge
    var frac by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var long by androidx.compose.runtime.remember { mutableStateOf(false) }
    // the minimap: each line as a thin bar (its indent and length), the part in view as a lighter box, as VS Code draws it
    // per line: runs of (start, length, colour) — the code itself in its syntax colours, drawn small
    var shape by androidx.compose.runtime.remember { mutableStateOf(emptyArray<IntArray>()) }
    var view by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    val reshape = androidx.compose.runtime.remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    fun measure(ed: CodeEditor) {
        val lines = ed.text.toString().split('\n').take(20000)
        shape = Array(lines.size) { i -> miniRuns(lines[i].replace("\t", "    ").take(120)) }
    }
    fun scrollTo(f: Float) {
        val ed = h.ed ?: return
        val y = (f.coerceIn(0f, 1f) * ed.scrollMaxY).toInt()
        ed.scroller.forceFinished(true)
        ed.scroller.startScroll(ed.offsetX, ed.offsetY, 0, y - ed.offsetY, 0)
        ed.invalidate()
        frac = f.coerceIn(0f, 1f)
    }
    Row(modifier) {
    Box(Modifier.weight(1f).fillMaxHeight()) {
    AndroidView(modifier = Modifier.fillMaxSize(), factory = { c ->
        PulseCode.init(c)
        CodeEditor(c).also { ed ->
            h.ed = ed
            ed.setTypefaceText(Typeface.MONOSPACE)
            // the on-screen keyboard always comes up on a tap: the editor kept it down whenever the phone said a hardware keyboard was there
            // (a watch, a remote or a game pad paired over Bluetooth counts as one), so typing was blocked
            ed.setDisableSoftKbdIfHardKbdAvailable(false)
            ed.setSoftKeyboardEnabled(true)
            ed.setLineNumberEnabled(true)
            ed.setBlockLineEnabled(true)
            ed.setScalable(true)
            ed.setTabWidth(4)
            // the minimap is the scroll bar: the editor's own grey bar beside it is hidden
            ed.isVerticalScrollBarEnabled = !minimap
            ed.setText(text)
            ed.subscribeEvent(ContentChangeEvent::class.java) { e, _ ->
                if (!h.suppress && e.action != ContentChangeEvent.ACTION_SET_NEW_TEXT) { h.dirty = true; onTextNow?.invoke(ed.text.toString()) }
                h.sync()
                if (reshape.compareAndSet(false, true)) ed.postDelayed({ reshape.set(false); measure(ed) }, 400)
            }
            // a tap on a fold marker (in the viewer) opens it again
            ed.subscribeEvent(SelectionChangeEvent::class.java) { e, _ ->
                if (!ed.isEditable && h.folds.any && e.cause == SelectionChangeEvent.CAUSE_TAP) {
                    val line = e.left.line
                    ed.post { h.quiet { PulseCode.unfoldLine(ed, h.folds, line) } }
                }
            }
            ed.subscribeEvent(io.github.rosemoe.sora.event.ScrollEvent::class.java) { _, _ ->
                val max = ed.scrollMaxY; long = max > ed.height; frac = if (max > 0) ed.offsetY.toFloat() / max else 0f
                view = if (max + ed.height > 0) ed.height.toFloat() / (max + ed.height) else 1f
            }
            h.sync()
            ed.post { measure(ed) }
        }
    }, update = { ed ->
        // the copy / paste bar and the word suggestions: black with white text in the dark looks (they were grey), white in the light ones
        fun popups(cs: EditorColorScheme) {
            val ground = if (dark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            val ink = if (dark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            cs.setColor(EditorColorScheme.COMPLETION_WND_BACKGROUND, ground)
            cs.setColor(EditorColorScheme.COMPLETION_WND_CORNER, if (dark) 0xFF3A3A3A.toInt() else 0xFFD0D0D0.toInt())
            cs.setColor(EditorColorScheme.COMPLETION_WND_TEXT_PRIMARY, ink)
            cs.setColor(EditorColorScheme.COMPLETION_WND_TEXT_SECONDARY, if (dark) 0xFFAAAAAA.toInt() else 0xFF555555.toInt())
            cs.setColor(EditorColorScheme.COMPLETION_WND_ITEM_CURRENT, if (dark) 0xFF262626.toInt() else 0xFFEAEAEA.toInt())
            cs.setColor(EditorColorScheme.TEXT_ACTION_WINDOW_BACKGROUND, ground)
            cs.setColor(EditorColorScheme.TEXT_ACTION_WINDOW_ICON_COLOR, ink)
        }
        val key = (lang?.scope ?: "") + "|" + dark + "|" + bg
        if (ed.tag != key) {
            ed.tag = key
            val s = PulseCode.scheme(dark)
            s.setColor(EditorColorScheme.WHOLE_BACKGROUND, bg)
            s.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, bg)
            popups(s)
            ed.setColorScheme(s)
            ed.setEditorLanguage(PulseCode.language(lang?.scope))
        }
        // the grammar's theme puts its own grey ground back when it finishes loading: the ground is set again until it holds (AMOLED black)
        fun ground() { val cs = ed.colorScheme; if (cs.getColor(EditorColorScheme.WHOLE_BACKGROUND) != bg || cs.getColor(EditorColorScheme.LINE_NUMBER_BACKGROUND) != bg || cs.getColor(EditorColorScheme.COMPLETION_WND_BACKGROUND) != (if (dark) android.graphics.Color.BLACK else android.graphics.Color.WHITE)) {
            cs.setColor(EditorColorScheme.WHOLE_BACKGROUND, bg); cs.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, bg); popups(cs); ed.invalidate() } }
        ground(); ed.post { ground() }; ed.postDelayed({ ground() }, 400L); ed.postDelayed({ ground() }, 1500L)
        if (ed.isVerticalScrollBarEnabled == minimap) ed.isVerticalScrollBarEnabled = !minimap
        if (ed.isEditable != editable) ed.setEditable(editable)
        if (ed.isWordwrap != wrap) ed.setWordwrap(wrap)
        if (h.sizeSet != textSp) { h.sizeSet = textSp; ed.setTextSize(textSp) }
        ed.post { long = ed.scrollMaxY > ed.height; view = if (ed.scrollMaxY + ed.height > 0) ed.height.toFloat() / (ed.scrollMaxY + ed.height) else 1f }
        // the grammar and the line heights settle a moment later (an html file was measured as short and got no thumb): measured again
        ed.postDelayed({ long = ed.scrollMaxY > ed.height }, 600L)
    }, onRelease = { it.release() })
    // the scroll thumb: held and dragged, the file goes along with it (a long file is crossed in one move). The drag is read on a strip that stays still down the
    // right edge: read on the thumb itself, the thumb moved away under the finger and the drag stalled
    if (long && !minimap) androidx.compose.foundation.layout.BoxWithConstraints(Modifier.align(Alignment.TopEnd).fillMaxHeight().width(28.dp)) {
        val trackPx = with(androidx.compose.ui.platform.LocalDensity.current) { (maxHeight - 56.dp).toPx() }
        val halfPx = with(androidx.compose.ui.platform.LocalDensity.current) { 28.dp.toPx() }
        var dragging by androidx.compose.runtime.remember { mutableStateOf(false) }
        var grab by androidx.compose.runtime.remember { mutableStateOf(false) }
        Box(Modifier.fillMaxSize().pointerInput(trackPx) {
            detectVerticalDragGestures(onDragStart = { o -> grab = kotlin.math.abs(o.y - (frac * trackPx + halfPx)) < halfPx * 1.6f; dragging = grab },
                onDragEnd = { dragging = false }, onDragCancel = { dragging = false }) { ch, dy ->
                if (!grab) return@detectVerticalDragGestures
                ch.consume()
                scrollTo(frac + dy / trackPx)
            }
        })
        Box(Modifier.padding(top = with(androidx.compose.ui.platform.LocalDensity.current) { (frac * trackPx).toDp() }).size(width = 28.dp, height = 56.dp), contentAlignment = Alignment.CenterEnd) {
            Box(Modifier.padding(end = 3.dp).size(width = if (dragging) 8.dp else 5.dp, height = 48.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                .background(if (dragging) Look.accent else T.sub.copy(alpha = .55f)))
        }
    }
    }
    if (minimap) {
        val acc = Look.accent
        androidx.compose.foundation.Canvas(Modifier.width(54.dp).fillMaxHeight().background(androidx.compose.ui.graphics.Color.White.copy(alpha = .03f))
            .pointerInput(Unit) {
                // a tap or a drag puts the middle of the view at that place of the file
                fun go(y: Float) { val v = view.coerceIn(.01f, 1f); scrollTo(if (v >= 1f) 0f else ((y / size.height) - v / 2f) / (1f - v)) }
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent()
                        e.changes.firstOrNull { it.pressed }?.let { go(it.position.y); it.consume() }
                    }
                }
            }) {
            val n = shape.size
            if (n > 0) {
                // two pixels a line, as VS Code; a file longer than the strip is squeezed to fit
                val lh = minOf(2.dp.toPx() * 1.5f, size.height / n)
                val cw = size.width / 90f
                val total = lh * n
                val pal = if (dark) MINI_DARK else MINI_LIGHT
                for (i in 0 until n) {
                    val r = shape[i]; if (r.isEmpty()) continue
                    val y = i * lh
                    var k = 0
                    while (k + 2 < r.size) {
                        val x0 = 4f + r[k] * cw
                        if (x0 < size.width - 2f) drawRect(pal[r[k + 2]].copy(alpha = .9f), androidx.compose.ui.geometry.Offset(x0, y),
                            androidx.compose.ui.geometry.Size((r[k + 1] * cw).coerceAtMost(size.width - 2f - x0).coerceAtLeast(1f), (lh * .75f).coerceAtLeast(1f)))
                        k += 3
                    }
                }
                val vh = (view.coerceIn(0f, 1f) * total).coerceAtLeast(12.dp.toPx())
                val top = frac * (total - vh).coerceAtLeast(0f)
                drawRect(acc.copy(alpha = .16f), androidx.compose.ui.geometry.Offset(0f, top), androidx.compose.ui.geometry.Size(size.width, vh))
                drawRect(acc.copy(alpha = .5f), androidx.compose.ui.geometry.Offset(0f, top), androidx.compose.ui.geometry.Size(2.dp.toPx(), vh))
            }
        }
    }
    }
}

/** The keys a phone keyboard hides, above the keyboard while editing. */
@Composable
private fun SymbolBar(h: CodeHandle) {
    val keys = listOf("Tab", "{", "}", "(", ")", "[", "]", "<", ">", ";", ":", "\"", "'", "=", "/", "\\", "#", "$", "_", "-", "+", "*", "&", "|", "!", "?", "@", "%", "~", "`")
    Row(Modifier.fillMaxWidth().background(T.panel).horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp)) {
        keys.forEach { k ->
            Box(Modifier.size(width = if (k == "Tab") 52.dp else 38.dp, height = 40.dp).clickable {
                h.ed?.let { ed -> val t = if (k == "Tab") "    " else k; ed.insertText(t, t.length) }
            }, contentAlignment = Alignment.Center) {
                Text(k, color = T.text, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

/** A tool of the row under the title: an icon, lit while it is on. */
@Composable
private fun ToolIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clickable { onClick() }, contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(icon, null, tint = if (on) Look.accent else T.text, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun TopIcon(name: String, on: Boolean = true, accent: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clickable(enabled = on) { onClick() }, contentAlignment = Alignment.Center) {
        PIcon(name, if (!on) T.sub.copy(alpha = .35f) else if (accent) Look.accent else T.text, 21.dp)
    }
}

/** Where the code of an editor comes from and goes to: a file, or a note. */
class CodeSource(val name: String, val read: suspend () -> String?, val write: suspend (String) -> Boolean, val path: String = "")

/** The code editor of Files for [file] (a tap on a code file, or "Code editor" in a file's menu). */
@Composable
fun CodeEditorDialog(file0: File, startEditing: Boolean = false, onClose: () -> Unit) {
    val ctx = LocalContext.current
    // the file on screen and the open files as tabs (as an editor on a computer); the project panel opens another one in its place
    var file by remember(file0) { mutableStateOf(file0) }
    val open = remember(file0) { androidx.compose.runtime.mutableStateListOf(file0) }
    var project by remember { mutableStateOf(CodeProject.get(ctx)?.takeIf { file0.path.startsWith(it.path) }) }
    val src = remember(file) {
        // big logs and dumps open too (without colours); the saved file is told to the media store, so Files and other apps list it at once
        // read in the file's own encoding (UTF-16, Windows-1254 ...), Android's binary XML and binary plists as readable XML; saved back the same way
        // (a binary file is never written over: its text goes to "name (text).ext" beside it)
        val dec = arrayOfNulls<com.umutk.pulse.features.FileDecode.Decoded>(1)
        CodeSource(file.name, { if (file.length() > 48_000_000L) null else com.umutk.pulse.features.FileDecode.read(file)?.also { dec[0] = it }?.text },
            { body -> runCatching { com.umutk.pulse.features.FileDecode.write(file, body, dec[0]) }.getOrNull()?.also { out -> runCatching { android.media.MediaScannerConnection.scanFile(ctx, arrayOf(out.path), null, null) } } != null }, file.parent.orEmpty())
    }
    val tabs: @Composable () -> Unit = {
        if (open.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            open.toList().forEach { f ->
                val on = f.path == file.path
                Row(Modifier.background(if (on) T.panel else androidx.compose.ui.graphics.Color.Transparent).clickable { file = f }.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(f.name, color = if (on) Look.accent else T.text, fontSize = 13.sp, maxLines = 1)
                    Box(Modifier.size(26.dp).clickable {
                        val i = open.indexOfFirst { it.path == f.path }; open.removeAt(i)
                        if (on) file = open.getOrNull(i.coerceAtMost(open.lastIndex)) ?: run { onClose(); f }
                    }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 14.dp) }
                }
            }
        }
    }
    androidx.compose.runtime.key(file.path) {
        CodeEditorHost(src, startEditing, null, null, onClose, onOpen = { f -> if (open.none { it.path == f.path }) open.add(f); file = f },
            projectRoot = project, onProjectRoot = { r -> project = r; CodeProject.set(ctx, r) }, tabs = tabs)
    }
}

/**
 * The full code editor: the language is found from the name and the first lines (and can be changed), the code is coloured by its TextMate grammar, blocks fold away
 * (while reading; editing puts them back), there is search and replace, undo and redo, a symbol bar, and it saves to its [src]. [forced] is a language chosen before
 * (a note's), [onLang] hears a change of it.
 */
@Composable
fun CodeEditorHost(src: CodeSource, startEditing: Boolean, forced: PulseCode.Lang?, onLang: ((PulseCode.Lang) -> Unit)?, onClose: () -> Unit, onOpen: ((File) -> Unit)? = null, projectRoot: File? = null, onProjectRoot: ((File) -> Unit)? = null, tabs: (@Composable () -> Unit)? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { ctx.getSharedPreferences("pulse_code", 0) }
    val h = remember(src) { CodeHandle() }
    var text by remember(src) { mutableStateOf<String?>(null) }
    var lang by remember(src) { mutableStateOf<PulseCode.Lang?>(forced) }
    var editing by remember(src) { mutableStateOf(startEditing) }
    var wrap by remember { mutableStateOf(prefs.getBoolean("wrap", false)) }
    var size by remember { mutableStateOf(prefs.getFloat("size", 13f)) }
    // the minimap at the right edge (VS Code): on by default
    var mini by remember { mutableStateOf(prefs.getBoolean("minimap", true)) }
    // the tools are always in view (no ⋮ to open them); the ground is AMOLED black by default, the look's colour on request
    val tools = true
    var runHtml by remember { mutableStateOf<String?>(null) }
    var find by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf("") }
    var matches by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    // the project panel (the folder of the file, on the whole left side) and Pulse AI's bar
    var project by remember { mutableStateOf(false) }
    var ai by remember { mutableStateOf(false) }
    // finding one's way: the open strip (see CodeNavBar), the name it is about, more than one declaration of it
    var nav by remember(src) { mutableStateOf(0) }
    var navWord by remember(src) { mutableStateOf("") }
    var navHits by remember(src) { mutableStateOf(emptyList<CodeNav.Hit>()) }

    LaunchedEffect(src) {
        val t = withContext(Dispatchers.IO) { src.read() }
        text = t ?: ""
        if (t == null) note = tr("Too large to open here", "Burada açılamayacak kadar büyük")
        // a big file is shown without colours (the grammar would take long); the rest by name, then by what the first lines say
        if (forced == null) lang = if (t != null && t.length < 1_500_000) PulseCode.detect(src.name, t.take(400)) else null
    }

    fun save(then: () -> Unit = {}) {
        val ed = h.ed ?: return
        scope.launch {
            val body = ed.text.toString()
            val ok = withContext(Dispatchers.IO) { runCatching { src.write(body) }.getOrDefault(false) }
            note = if (ok) tr("Saved", "Kaydedildi") else tr("Could not save", "Kaydedilemedi")
            if (ok) { h.dirty = false; then() }
        }
    }
    fun close() { if (h.dirty) confirm = true else onClose() }
    fun startFind() { find = !find; if (!find) h.ed?.searcher?.stopSearch() }
    fun runFind() {
        val ed = h.ed ?: return
        if (query.isEmpty()) { ed.searcher.stopSearch(); matches = ""; return }
        ed.searcher.search(query, EditorSearcher.SearchOptions(true, false))
        matches = ed.searcher.matchedPositionCount.let { n -> if (n > 0) "${ed.searcher.currentMatchedPositionIndex + 1}/$n" else "0" }
    }

    // a file opened from a place in another one: the editor goes to that line once it is there
    LaunchedEffect(src, text) {
        val j = CodeNav.jump ?: return@LaunchedEffect
        if (text == null || j.first != File(src.path, src.name).path) return@LaunchedEffect
        CodeNav.jump = null
        kotlinx.coroutines.delay(350)
        h.ed?.let { CodeNav.go(it, j.second) }
    }

    // inside a window of the desktop the editor is drawn in that window; anywhere else it takes the whole screen
    val inWin = com.umutk.pulse.extras.launcher.LocalDesktopWin.current != null
    var langMenu by remember { mutableStateOf(false) }
    val body: @Composable () -> Unit = {
        // black, always (no switch for it); in the Windows 11 look the page is see-through like the Terminal
        val ground = if (T.id == "win11") androidx.compose.ui.graphics.Color.Black.copy(alpha = .36f) else androidx.compose.ui.graphics.Color.Black
        val conf = androidx.compose.ui.platform.LocalConfiguration.current
        // sideways the project tree stays beside the editor (as on a computer); upright it slides over the whole left side
        val docked = onOpen != null && conf.screenWidthDp > conf.screenHeightDp
        val here = File(src.path, src.name).path
        val root = projectRoot ?: src.path.takeIf { it.isNotEmpty() }?.let { File(it) }
        LaunchedEffect(docked) { if (docked && root != null) project = true }
        fun pick(f: File) { project = false; if (f.path != here) { if (h.dirty) save { onOpen?.invoke(f) } else onOpen?.invoke(f) } }
        fun unfold() { h.ed?.let { ed -> h.quiet { PulseCode.unfoldAll(ed, h.folds) } } }
        fun strip(mode: Int) { val ed = h.ed ?: return; unfold(); val w = CodeNav.word(ed); if (nav == mode) { nav = 0; return }; if (mode == 3 && w.isEmpty()) { note = tr("No name here", "Burada ad yok"); return }; navWord = w; navHits = emptyList(); if (mode == 3) editing = true; nav = mode }
        /** To where the name under the cursor is declared: in this file, else in the project. */
        fun declaration() { val ed = h.ed ?: return; unfold(); val w = CodeNav.word(ed); if (w.isEmpty()) { note = tr("No name here", "Burada ad yok"); return }; val t = ed.text.toString()
            scope.launch {
                var l = withContext(Dispatchers.Default) { CodeNav.definition(t, w, null) }
                if (l.isEmpty() && root != null && onOpen != null) l = withContext(Dispatchers.IO) { CodeNav.files(root).filter { it.path != here }.flatMap { f -> CodeNav.definition(CodeNav.read(f), w, f) }.take(200) }
                val one = l.singleOrNull()
                when { l.isEmpty() -> note = tr("Not found", "Bulunamadı"); one == null -> { navWord = w; navHits = l; nav = 4 }
                    one.file == null -> CodeNav.go(ed, one); else -> { CodeNav.jump = one.file.path to one; pick(one.file) } }
            } }
        Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize().background(ground).then(if (inWin) Modifier else Modifier.statusBarsPadding().navigationBarsPadding().imePadding())) {
        if (docked && project) ProjectTree(root, here, { pick(it) }, { r -> onProjectRoot?.invoke(r) }, null, Modifier.fillMaxHeight().width((conf.screenWidthDp * .3f).dp))
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                TopIcon("back") { close() }
                if (onOpen != null) TopIcon("menu", accent = project) { project = !project }
                Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(src.name, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // the project (the folder) and the path of the file, then the type found from the name and the first lines
                    if (src.path.isNotEmpty()) {
                        val parts = src.path.trimEnd('/').split('/').filter { it.isNotEmpty() }
                        Text(buildString { append(parts.lastOrNull().orEmpty()); if (parts.size > 1) append("  ·  ").append(parts.dropLast(1).takeLast(3).joinToString("/", prefix = ".../")) },
                            color = Look.accent, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(listOfNotNull(lang?.label, if (h.lines > 0) "${h.lines} " + tr("lines", "satır") else null, if (h.dirty) tr("edited", "değişti") else null).joinToString("  ·  "),
                        color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (editing) { TopIcon("undo", h.canUndo) { h.ed?.undo() }; TopIcon("redo", h.canRedo) { h.ed?.redo() } }
                // the language: one icon that opens the list (the row of language names is gone)
                Box {
                    TopIcon("details") { langMenu = true }
                    androidx.compose.material3.DropdownMenu(langMenu, { langMenu = false }, modifier = Modifier.background(androidx.compose.ui.graphics.Color.Black)) {
                        PulseCode.common.forEach { l -> androidx.compose.material3.DropdownMenuItem(text = { Text(l.label, color = if (lang?.scope == l.scope) Look.accent else androidx.compose.ui.graphics.Color.White) }, onClick = { langMenu = false; lang = l; onLang?.invoke(l) }) }
                    }
                }
                TopIcon("search", accent = find) { startFind() }
                if (editing) TopIcon("save", h.dirty, accent = h.dirty) { save() }
                else TopIcon("edit", text != null) {
                    // editing puts every fold back first, so what is saved is the whole file
                    h.ed?.let { ed -> h.quiet { PulseCode.unfoldAll(ed, h.folds) } }
                    editing = true
                }
                // a page (html, svg, markdown shown as html) runs: it opens in a window as a browser shows it
                if ((lang?.label ?: "").lowercase().let { it.contains("html") || it.contains("svg") } || src.name.substringAfterLast('.').lowercase() in setOf("html", "htm", "svg")) TopIcon("play") { runHtml = h.ed?.text?.toString() ?: text }
            }
            tabs?.invoke()
            if (confirm) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Save the changes?", "Değişiklikler kaydedilsin mi?"), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                PButton(tr("Save", "Kaydet"), compact = true) { confirm = false; save { onClose() } }
                PButton(tr("Discard", "At"), compact = true) { onClose() }
                PButton(tr("Cancel", "Vazgeç"), compact = true) { confirm = false }
            }
            if (tools) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolIcon(androidx.compose.material.icons.Icons.Outlined.AutoAwesome, ai) { ai = !ai; if (ai && !editing) { h.ed?.let { ed -> h.quiet { PulseCode.unfoldAll(ed, h.folds) } }; editing = true } }
                ToolIcon(Icons.Outlined.WrapText, wrap) { wrap = !wrap; prefs.edit().putBoolean("wrap", wrap).apply() }
                ToolIcon(Icons.Outlined.ViewSidebar, mini) { mini = !mini; prefs.edit().putBoolean("minimap", mini).apply() }
                TopIcon("bullets", accent = nav == 1) { strip(1) }
                TopIcon("forward") { declaration() }
                TopIcon("link", accent = nav == 2) { strip(2) }
                TopIcon("rename", accent = nav == 3) { strip(3) }
                if (!editing) {
                    ToolIcon(Icons.Outlined.ExpandLess) { h.ed?.let { ed -> h.quiet { if (!PulseCode.foldAtCursor(ed, h.folds)) note = tr("No block here", "Burada blok yok") } } }
                    ToolIcon(Icons.Outlined.UnfoldLess) { h.ed?.let { ed -> h.quiet { PulseCode.foldAll(ed, h.folds) } } }
                    ToolIcon(Icons.Outlined.UnfoldMore) { h.ed?.let { ed -> h.quiet { PulseCode.unfoldAll(ed, h.folds) } } }
                }
                ToolIcon(Icons.Outlined.ZoomOut) { size = (size - 1f).coerceAtLeast(8f); prefs.edit().putFloat("size", size).apply() }
                ToolIcon(Icons.Outlined.ZoomIn) { size = (size + 1f).coerceAtMost(28f); prefs.edit().putFloat("size", size).apply() }
            }
            if (find) Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PField(query, { query = it; runFind() }, tr("Find", "Ara"), Modifier.weight(1f))
                    Text(matches, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp))
                    Box(Modifier.size(36.dp).clickable { h.ed?.searcher?.gotoPrevious(); runFind() }, contentAlignment = Alignment.Center) { PIcon("chevron", T.text, 20.dp, Modifier.graphicsLayer { rotationZ = -90f }) }
                    Box(Modifier.size(36.dp).clickable { h.ed?.searcher?.gotoNext(); runFind() }, contentAlignment = Alignment.Center) { PIcon("chevron", T.text, 20.dp, Modifier.graphicsLayer { rotationZ = 90f }) }
                }
                if (editing) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PField(replace, { replace = it }, tr("Replace with", "Şununla değiştir"), Modifier.weight(1f))
                    PButton(tr("All", "Hepsi"), compact = true) { h.ed?.searcher?.replaceAll(replace); runFind() }
                }
            }
            if (note.isNotEmpty()) LaunchedEffect(note) { kotlinx.coroutines.delay(1800); note = "" }
            if (note.isNotEmpty()) Text(note, color = Look.accent, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val t = text
                if (t == null) Text(tr("Reading…", "Okunuyor…"), color = T.sub, modifier = Modifier.align(Alignment.Center))
                else CodePane(h, t, lang, editing, wrap, size, Modifier.fillMaxSize(), bgOverride = ground, minimap = mini)
            }
            if (nav != 0) CodeNavBar(h, nav, src.name, root, here, navWord, navHits, editing, if (onOpen != null) ({ f: File -> pick(f) }) else null, { note = it }, { then -> save(then) }) { nav = 0 }
            if (ai) CodeAiBar(h, lang?.label, src.name) { ai = false }
            if (editing) SymbolBar(h)
        }
        }
        // upright: the project panel over the editor; a file picked there opens in the editor (unsaved changes are saved first)
        if (onOpen != null && !docked) ProjectPanel(project, root, here, { pick(it) }, { r -> onProjectRoot?.invoke(r) }) { project = false }
        }
    }
    if (inWin) body() else Dialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false, decorFitsSystemWindows = false)) { body() }
    // the page run: shown as a browser shows it, with its scripts (it may load what it links to from the internet)
    runHtml?.let { html ->
        Dialog(onDismissRequest = { runHtml = null }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            // Back goes through the page's own history first, then back to the editor (never further)
            var web by remember { mutableStateOf<android.webkit.WebView?>(null) }
            // live: the page reloads as the code is typed (a developer preview); dev: the console opens below with the page's logs and errors
            var live by remember { mutableStateOf(false) }
            var dev by remember { mutableStateOf(false) }
            val console = remember { androidx.compose.runtime.mutableStateListOf<String>() }
            var lastLoaded by remember { mutableStateOf(html) }
            androidx.activity.compose.BackHandler { val w = web; if (w != null && w.canGoBack()) w.goBack() else runHtml = null }
            // while live is on, the editor's current text is reloaded whenever it changes (kept light: checked a few times a second)
            LaunchedEffect(live) {
                while (live) {
                    kotlinx.coroutines.delay(600)
                    val cur = h.ed?.text?.toString() ?: text.orEmpty()
                    if (cur != lastLoaded) { lastLoaded = cur; console.clear(); runCatching { web?.loadDataWithBaseURL("https://localhost/", cur, "text/html", "utf-8", null) } }
                }
            }
            Column(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black).statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TopIcon("back") { runHtml = null }
                    Text(src.name, color = androidx.compose.ui.graphics.Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    // reload once from the editor
                    TopIcon("up") { val cur = h.ed?.text?.toString() ?: text.orEmpty(); lastLoaded = cur; console.clear(); runCatching { web?.loadDataWithBaseURL("https://localhost/", cur, "text/html", "utf-8", null) } }
                    // live preview on/off, developer console on/off
                    TopIcon("play", accent = live) { live = !live }
                    TopIcon("toolbox", accent = dev) { dev = !dev; if (!dev) console.clear() }
                }
                AndroidView(modifier = Modifier.weight(1f).fillMaxWidth(), factory = { c ->
                    android.webkit.WebView(c).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        // the viewport the page asks for, zoom, https parts of a page, scripts that alert or log: the page shows whole
                        settings.useWideViewPort = true; settings.loadWithOverviewMode = true
                        settings.setSupportZoom(true); settings.builtInZoomControls = true; settings.displayZoomControls = false
                        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        settings.mediaPlaybackRequiresUserGesture = false
                        // the page's console.log / warnings / errors go to the developer console below; remote debugging (chrome://inspect) is on
                        runCatching { android.webkit.WebView.setWebContentsDebuggingEnabled(true) }
                        webChromeClient = object : android.webkit.WebChromeClient() {
                            override fun onConsoleMessage(m: android.webkit.ConsoleMessage): Boolean {
                                val tag = when (m.messageLevel()) { android.webkit.ConsoleMessage.MessageLevel.ERROR -> "✕"; android.webkit.ConsoleMessage.MessageLevel.WARNING -> "!"; else -> "›" }
                                console.add("$tag ${m.message()}" + (m.lineNumber().let { if (it > 0) "  (:$it)" else "" }))
                                if (console.size > 200) console.removeAt(0)
                                return true
                            }
                        }
                        webViewClient = android.webkit.WebViewClient()
                        loadDataWithBaseURL("https://localhost/", html, "text/html", "utf-8", null)
                        // the back key reaches the dialog even while the page has the focus
                        setOnKeyListener { _, code, ev -> if (code == android.view.KeyEvent.KEYCODE_BACK && ev.action == android.view.KeyEvent.ACTION_UP) { if (canGoBack()) goBack() else runHtml = null; true } else false }
                    }.also { web = it }
                }, onRelease = { it.destroy() })
                // the developer console: the page's logs and errors, newest at the foot
                if (dev) Column(Modifier.fillMaxWidth().heightIn(max = 180.dp).background(androidx.compose.ui.graphics.Color(0xFF101014)).verticalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp)) {
                    if (console.isEmpty()) Text(tr("Console — no output", "Konsol — çıktı yok"), color = androidx.compose.ui.graphics.Color(0xFF6B6B74), fontSize = 12.sp)
                    console.forEach { line ->
                        Text(line, color = if (line.startsWith("✕")) androidx.compose.ui.graphics.Color(0xFFFF6B6B) else if (line.startsWith("!")) androidx.compose.ui.graphics.Color(0xFFF2C94C) else androidx.compose.ui.graphics.Color(0xFFCDD3DC),
                            fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, modifier = Modifier.padding(vertical = 1.dp))
                    }
                }
            }
        }
    }
}


// the minimap's colours: plain, keyword, string, number, comment, call
private val MINI_DARK = listOf(0xFFB8C0CC, 0xFFFF7B72, 0xFFA5D6A7, 0xFF79C0FF, 0xFF6E7681, 0xFFFFD580).map { androidx.compose.ui.graphics.Color(it) }
private val MINI_LIGHT = listOf(0xFF57606A, 0xFFCF222E, 0xFF116329, 0xFF0550AE, 0xFFA0A7B0, 0xFF8250DF).map { androidx.compose.ui.graphics.Color(it) }
private val MINI_KW = Regex("\\b(function|var|let|const|return|if|else|for|while|do|switch|case|break|continue|new|class|extends|import|export|from|this|true|false|null|undefined|typeof|try|catch|finally|throw|async|await|fun|val|private|public|static|void|int|def|package|object|when|in|of|override|internal|is|as)\\b")
private val MINI_TOK = Regex("(//.*|/\\*.*?\\*/|<!--.*?-->)|(\"(?:\\\\.|[^\"])*\"|'(?:\\\\.|[^'])*'|`[^`]*`)|(\\b\\d+(?:\\.\\d+)?\\b)|(\\b[A-Za-z_]\\w*(?=\\())")

/** One line of the minimap: runs of (start, length, colour index) for each word, spaces left out, coloured roughly as the code is. */
private fun miniRuns(line: String): IntArray {
    if (line.isBlank()) return IntArray(0)
    val col = IntArray(line.length)
    MINI_KW.findAll(line).forEach { m -> for (k in m.range) col[k] = 1 }
    MINI_TOK.findAll(line).forEach { m -> val c = when { m.groups[1] != null -> 4; m.groups[2] != null -> 2; m.groups[3] != null -> 3; else -> 5 }; for (k in m.range) col[k] = c }
    val out = ArrayList<Int>()
    var x = 0
    while (x < line.length) {
        if (line[x] == ' ') { x++; continue }
        var e = x; while (e < line.length && line[e] != ' ' && col[e] == col[x]) e++
        out.add(x); out.add(e - x); out.add(col[x]); x = e
    }
    return out.toIntArray()
}
