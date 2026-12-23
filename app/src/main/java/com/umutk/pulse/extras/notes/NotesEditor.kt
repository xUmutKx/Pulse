package com.umutk.pulse.extras.notes

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.umutk.pulse.PIcon
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.umutk.pulse.T
import com.umutk.pulse.bevel
import com.umutk.pulse.pageGutter
import com.umutk.pulse.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * One note open for editing. The toolbar holds the actions, the paper holds the title, the body (raw text, or the
 * markdown-lite view), the links, the attachments and the counts. Each change is saved at once.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun NoteEditor(
    note: Note, notes: List<Note>, onEdit: ((Note) -> Note) -> Unit, onDlg: (NDlg) -> Unit,
    onDuplicate: () -> Unit, onTrash: () -> Unit, onOpenTitle: (String) -> Unit, onSketch: () -> Unit,
    onBack: () -> Unit, rev: Int,
) {
    val ctx = LocalContext.current
    val fg = T.text
    val paper = NotesPrefs.paper(ctx)
    val size = NotesPrefs.fontSize(ctx)
    val plain = paper.id == "auto"
    val surface = if (plain) Color.Transparent else Color(paper.bg)
    val ink = if (plain) fg else Color(paper.ink)
    val inkSub = ink.copy(alpha = .6f)
    val pattern = remember(rev) { NotesPrefs.pattern(ctx) }
    val shape = RoundedCornerShape(if (T.material) 16.dp else T.radius.coerceAtMost(8.dp))
    val edge = if (plain) Modifier else if (T.bevel) Modifier.bevel(false) else Modifier.border(1.dp, T.line, shape)
    val date = remember { SimpleDateFormat("d MMM HH:mm", Locale.getDefault()) }

    var preview by remember(note.id) { mutableStateOf(false) }
    var codeOn by remember(note.id) { mutableStateOf(com.umutk.pulse.extras.code.NoteCodePrefs.get(ctx, note.id) != null) }
    var palette by remember(note.id) { mutableStateOf(false) }
    // the pen: the tool that is on (keyboard: only the text; pen, marker, eraser, lasso: the S Pen draws and a finger scrolls), its settings kept between notes
    var mode by remember(note.id) { mutableStateOf(InkMode.KEYBOARD) }
    var lastDraw by remember { mutableStateOf(InkMode.PEN) }
    var panel by remember(note.id) { mutableStateOf(false) }
    var selected by remember(note.id) { mutableStateOf<Set<Int>>(emptySet()) }
    var penStyle by remember { mutableStateOf(InkPrefs.penStyle(ctx)) }
    var penColor by remember { mutableStateOf(InkPrefs.penColor(ctx)) }
    var penSize by remember { mutableStateOf(InkPrefs.penSize(ctx)) }
    var markerColor by remember { mutableStateOf(InkPrefs.markerColor(ctx)) }
    var markerSize by remember { mutableStateOf(InkPrefs.markerSize(ctx)) }
    var eraserSize by remember { mutableStateOf(InkPrefs.eraserSize(ctx)) }
    var finger by remember { mutableStateOf(InkPrefs.finger(ctx)) }
    var snap by remember { mutableStateOf(InkPrefs.snap(ctx)) }
    var palm by remember { mutableStateOf(InkPrefs.palm(ctx)) }
    // the pen-only ways (a finger scrolls instead of drawing, palm rejection, the pen switching tools by itself) wait until a pen has really touched
    // the screen; on a phone with no pen the note works with a finger: text with the keyboard, drawing with the pen tools
    var penSeen by remember { mutableStateOf(InkPrefs.penSeen(ctx)) }
    val inkUndo = remember(note.id) { mutableStateListOf<String>() }
    val inkRedo = remember(note.id) { mutableStateListOf<String>() }
    val textRedo = remember(note.id) { mutableStateListOf<String>() }
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    // the tools of the note (pin, colour, folder, reminder, lock, photo, sketch, voice, read aloud, checklist) sit behind one plus button
    var more by remember(note.id) { mutableStateOf(false) }
    var aiDialog by remember(note.id) { mutableStateOf(false) }
    var aiPrompt by remember(note.id) { mutableStateOf("") }
    var aiResult by remember(note.id) { mutableStateOf("") }
    var aiBusy by remember(note.id) { mutableStateOf(false) }
    val aiScope = androidx.compose.runtime.rememberCoroutineScope()
    // the text row: a heading, bold, a bullet or a checklist line, added at the end of the note
    var fmt by remember(note.id) { mutableStateOf(false) }
    var recording by remember(note.id) { mutableStateOf(false) }
    var speaking by remember(note.id) { mutableStateOf(false) }
    val undo = remember(note.id) { mutableStateListOf<String>() }
    var lastPush by remember(note.id) { mutableStateOf(0L) }
    val rec = remember(note.id) { NRecorder(ctx) }
    val speaker = remember(note.id) { NSpeaker(ctx) }
    DisposableEffect(note.id) { onDispose { rec.release(); speaker.release() } }
    val canDictate = remember { Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).resolveActivity(ctx.packageManager) != null }

    // a file is linked, not copied: the note shows its name and opens it where it is
    val pickFile = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri ->
        if (uri != null) { val entry = NotesFileLink.make(ctx, uri); onEdit { it.copy(files = it.files + entry) } }
    }
    // where a photo goes: at the cursor (in the text, the default), or under the note like Keep (a setting)
    val insertImageRef = remember(note.id) { arrayOfNulls<(String) -> Unit>(1) }
    fun insertImage(name: String) { insertImageRef[0]?.invoke(name) ?: onEdit { it.copy(files = it.files + name) } }
    val pickImage = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri ->
        val name = uri?.let { NotesMedia.copyIn(ctx, it) }
        if (name != null) insertImage(name)
    }
    val dictate = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val said = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!said.isNullOrBlank()) onEdit { it.copy(body = if (it.body.isBlank()) said else it.body.trimEnd() + "\n" + said) }
    }
    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRecording(ctx, rec) { recording = it }
    }

    // a body change joins the undo history at most once a second, so typing a word is one step
    fun changeBody(v: String) {
        val now = System.currentTimeMillis()
        if (v != note.body && now - lastPush > 800) {
            undo.add(note.body)
            if (undo.size > 40) undo.removeAt(0)
            lastPush = now
            textRedo.clear()
        }
        onEdit { it.copy(body = v) }
    }
    // the ink: every change keeps the earlier picture of the page for undo and redo
    fun editInk(f: (List<InkStroke>) -> List<InkStroke>) {
        val next = NotesInk.encode(f(NotesInk.decode(note.ink)))
        if (next == note.ink) return
        inkUndo.add(note.ink)
        if (inkUndo.size > 60) inkUndo.removeAt(0)
        inkRedo.clear()
        onEdit { it.copy(ink = next) }
    }
    fun undoInk() { val prev = inkUndo.removeLastOrNull() ?: return; inkRedo.add(note.ink); selected = emptySet(); onEdit { it.copy(ink = prev) } }
    fun redoInk() { val nxt = inkRedo.removeLastOrNull() ?: return; inkUndo.add(note.ink); selected = emptySet(); onEdit { it.copy(ink = nxt) } }
    fun undoText() { val prev = undo.removeLastOrNull() ?: return; textRedo.add(note.body); onEdit { it.copy(body = prev) } }
    fun redoText() { val nxt = textRedo.removeLastOrNull() ?: return; undo.add(note.body); onEdit { it.copy(body = nxt) } }
    // a tool of the bar: the tool that is already on opens its settings; a drawing tool puts the keyboard away
    fun pick(m: InkMode) {
        if (m == mode) { panel = m != InkMode.KEYBOARD && !panel; return }
        // a pen or a marker that is picked opens its colours at once, right above the bar
        mode = m; panel = m == InkMode.PEN || m == InkMode.MARKER; selected = emptySet()
        if (m == InkMode.PEN || m == InkMode.MARKER) lastDraw = m
        if (m != InkMode.KEYBOARD) { focus.clearFocus(); keyboard?.hide() }
    }
    // a sum written by hand: a moment after its "=" the answer is written beside it, in the look's own colour (undo takes it away)
    var wrote by remember(note.id) { mutableStateOf(0) }
    LaunchedEffect(wrote) {
        if (wrote == 0 || !NotesPrefs.sums(ctx)) return@LaunchedEffect
        kotlinx.coroutines.delay(450)
        val before = note.ink
        val out = withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching { MathPen.answer(ctx, NotesInk.decode(before), T.accent.toArgb()) }.getOrDefault(emptyList()) }
        if (out.isNotEmpty() && note.ink == before) editInk { it + out }
    }
    val inkOn = mode != InkMode.KEYBOARD
    // what the pen draws now: with the keyboard on, the last pen tool (the S Pen still draws)
    val drawTool = if (mode == InkMode.KEYBOARD) lastDraw else mode
    val penType = PEN_STYLES[penStyle.coerceIn(0, PEN_STYLES.lastIndex)]
    val strokeColor = if (drawTool == InkMode.MARKER) (markerColor and 0x00FFFFFF) or (0x66 shl 24) else if (penColor == 0) ink.toArgb() else penColor
    val strokeWidth = (if (drawTool == InkMode.MARKER) 14f * markerSize else penType.base * penSize) * density
    val strokeKind = if (drawTool == InkMode.MARKER) 1 else 0
    val strokeGain = if (drawTool == InkMode.MARKER) 0f else penType.gain
    val inkList = remember(note.ink) { NotesInk.decode(note.ink) }
    val pageMin = maxOf(520f, (NotesInk.bounds(inkList)?.bottom ?: 0f) / density + 320f).dp
    // the body with its selection, so the text row formats the selected words (or the place of the cursor)
    var bodyField by remember(note.id) { mutableStateOf(TextFieldValue(note.body, TextRange(note.body.length))) }
    LaunchedEffect(note.body) { if (bodyField.text != note.body) bodyField = TextFieldValue(note.body, TextRange(note.body.length)) }
    insertImageRef[0] = { name ->
        if (NotesPrefs.imagesAtEnd(ctx)) onEdit { it.copy(files = it.files + name) }
        else {
            val t = bodyField.text
            val at = bodyField.selection.max.coerceIn(0, t.length)
            val pre = t.substring(0, at).let { if (it.isEmpty() || it.endsWith("\n")) it else it + "\n" }
            val token = "![](" + name + ")\n"
            val next = pre + token + t.substring(at)
            bodyField = TextFieldValue(next, TextRange(pre.length + token.length))
            changeBody(next)
        }
    }
    fun applyFmt(kind: String) {
        val t = bodyField.text
        val lo = minOf(bodyField.selection.min, bodyField.selection.max).coerceIn(0, t.length)
        val hi = maxOf(bodyField.selection.min, bodyField.selection.max).coerceIn(0, t.length)
        val mark = when (kind) { "bold" -> "**"; "italic" -> "*"; "under" -> "__"; "strike" -> "~~"; "mark" -> "=="; else -> "" }
        val (out, selA, selB) = if (mark.isNotEmpty()) {
            when {
                // the selection already sits between the marks: take them off
                lo >= mark.length && hi + mark.length <= t.length && t.substring(lo - mark.length, lo) == mark && t.substring(hi, hi + mark.length) == mark ->
                    Triple(t.substring(0, lo - mark.length) + t.substring(lo, hi) + t.substring(hi + mark.length), lo - mark.length, hi - mark.length)
                lo == hi -> Triple(t.substring(0, lo) + mark + mark + t.substring(hi), lo + mark.length, lo + mark.length)
                else -> Triple(t.substring(0, lo) + mark + t.substring(lo, hi) + mark + t.substring(hi), lo + mark.length, hi + mark.length)
            }
        } else {
            // a line marker goes on every line the selection touches: the same marker again takes it off, another one replaces it
            val ls = t.lastIndexOf('\n', lo - 1) + 1
            val le = t.indexOf('\n', hi).let { if (it < 0) t.length else it }
            val prefix = when (kind) { "heading" -> "## "; "h1" -> "# "; "bullet" -> "- "; "quote" -> "> "; "number" -> "1. "; else -> "[ ] " }
            val any = Regex("^(?:#{1,2} |[-*] \\[[ xX]] |\\[[ xX]] |[-*] |> |\\d+\\. )")
            var k = 0
            val lines = t.substring(ls, le).split("\n").map { l ->
                val had = any.find(l)?.value ?: ""
                val rest = l.removePrefix(had)
                k++
                if (had == prefix || (kind == "number" && had.matches(Regex("\\d+\\. ")))) rest
                else (if (kind == "number") "$k. " else prefix) + rest
            }
            val joined = lines.joinToString("\n")
            Triple(t.substring(0, ls) + joined + t.substring(le), ls + joined.length, ls + joined.length)
        }
        bodyField = TextFieldValue(out, TextRange(selA.coerceIn(0, out.length), selB.coerceIn(0, out.length)))
        changeBody(out)
    }
    fun toggleRecord() {
        if (recording) {
            recording = false
            rec.stop()?.let { name -> onEdit { it.copy(files = it.files + name) } }
            return
        }
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRecording(ctx, rec) { recording = it }
        else micPerm.launch(Manifest.permission.RECORD_AUDIO)
    }
    fun toggleLock() {
        when {
            note.locked -> onEdit { it.copy(locked = false) }
            !NotesPrefs.hasPin(ctx) -> onDlg(NDlg.SetPin(then = { onEdit { it.copy(locked = true) } }))
            else -> onEdit { it.copy(locked = true) }
        }
    }
    fun toggleSpeak() {
        if (speaking) { speaker.stop(); speaking = false }
        else { speaker.speak(listOf(note.title, note.body).filter { it.isNotBlank() }.joinToString(". ")); speaking = true }
    }

    val text = listOf(note.title, note.body).filter { it.isNotBlank() }.joinToString("\n\n")
    val words = note.body.split(Regex("\\s+")).count { it.isNotBlank() }
    val links = NotesStore.linksOf(note.body).distinct()
    val myTitle = NotesStore.titleOf(note)
    val backlinks = notes.filter { other ->
        other.id != note.id && other.trashedAt == 0L && (!other.locked || other.id in NotesPrefs.unlocked) &&
            NotesStore.linksOf(other.body).any { it.equals(myTitle, true) || (note.title.isNotBlank() && it.equals(note.title, true)) }
    }

    Box(Modifier.fillMaxSize().padding(horizontal = pageGutter), contentAlignment = Alignment.TopCenter) {
    Column(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
        // the note's own actions: four icons up here; the rest is in the "+" row below, each with its name
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            NIcon("back", fg, tr("Back", "Geri")) { onBack() }
            Box(Modifier.weight(1f))
            NIcon("pin", if (note.pinned) T.accent else fg, tr("Pin", "Sabitle")) { onEdit { it.copy(pinned = !it.pinned) } }
            NIcon("share", fg, tr("Share", "Paylaş")) { shareNote(ctx, text) }
            NIcon(if (more) "close" else "add", if (more) T.accent else fg, tr("More", "Diğer")) { more = !more }
        }
        // the tools sit under the title row, as in Samsung Notes: pen, marker, eraser, lasso, undo and redo, text, photo, more
        InkBar(
            mode = mode, onMode = { pick(it) },
            canUndo = if (inkOn) inkUndo.isNotEmpty() else undo.isNotEmpty(), canRedo = if (inkOn) inkRedo.isNotEmpty() else textRedo.isNotEmpty(),
            onUndo = { if (inkOn) undoInk() else undoText() }, onRedo = { if (inkOn) redoInk() else redoText() },
            textOn = fmt, onText = { fmt = !fmt }, onPhoto = { pickImage.launch(arrayOf("image/*")) }, moreOn = more, onMore = { more = !more },
            penTint = if (penColor == 0) ink else Color(penColor), markerTint = Color(markerColor),
        )
        // every tool of the note at once, wrapped over a few lines in a floating card: nothing to scroll for
        if (more) androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(18.dp)).background(T.panel.copy(alpha = .97f)).padding(start = 8.dp, top = 8.dp, end = 0.dp, bottom = 0.dp)) {
            NChip(tr("Write with AI", "Yapay zekâyla yaz"), T.accent) { aiDialog = true; aiPrompt = ""; aiResult = "" }
            NChip(tr("Undo", "Geri al"), fg) { undo.removeLastOrNull()?.let { prev -> onEdit { it.copy(body = prev) } } }
            NChip(if (preview) tr("Edit", "Düzenle") else tr("Preview", "Önizleme"), fg) { preview = !preview }
            // code mode: the body is a small code editor (coloured by language), with a button that opens the whole editor
            NChip(tr("Code", "Kod"), if (codeOn) T.accent else fg) { codeOn = !codeOn; com.umutk.pulse.extras.code.NoteCodePrefs.set(ctx, note.id, if (codeOn) "" else null) }
            NChip(tr("Copy", "Kopyala"), fg) { copyNote(ctx, text) }
            NChip(tr("Save as PDF", "PDF olarak kaydet"), fg) { NotesExport.share(ctx, NotesExport.pdf(ctx, note), "application/pdf") }
            NChip(tr("Save as image", "Resim olarak kaydet"), fg) { NotesExport.share(ctx, NotesExport.image(ctx, note), "image/png") }
            NChip(tr("Duplicate", "Çoğalt"), fg) { onDuplicate() }
            NChip(tr("Colour", "Renk"), if (palette) T.accent else fg) { palette = !palette }
            NChip(tr("Folder", "Klasör"), fg) { onDlg(NDlg.Folder(setOf(note.id))) }
            NChip(if (note.remindAt > 0) tr("Reminder set", "Hatırlatma var") else tr("Reminder", "Hatırlatma"), if (note.remindAt > 0) T.accent else fg) { onDlg(NDlg.Remind(setOf(note.id))) }
            NChip(if (note.locked) tr("Unlock", "Kilidi aç") else tr("Lock", "Kilitle"), fg) { toggleLock() }
            NChip(tr("Add a file", "Dosya ekle"), fg) { pickFile.launch(arrayOf("*/*")) }
            NChip(if (recording) tr("Stop recording", "Kaydı durdur") else tr("Record", "Ses kaydet"), if (recording) Color(0xFFE53935) else fg) { toggleRecord() }
            if (canDictate) NChip(tr("Dictate", "Konuşarak yaz"), fg) {
                dictate.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
            }
            NChip(tr("Read aloud", "Sesli oku"), if (speaking) T.accent else fg) { toggleSpeak() }
            NChip(tr("Move to trash", "Çöpe taşı"), fg) { onTrash() }
        }
        if (aiDialog) com.umutk.pulse.WinAlert(
            onDismissRequest = { if (!aiBusy) aiDialog = false },
            title = { Text(tr("Write with Pulse AI", "Pulse AI ile yaz"), color = T.text) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(tr("The draft stays on this device. Choose where to insert it before saving.", "Taslak bu cihazda kalır. Kaydetmeden önce nereye ekleneceğini seçebilirsin."),
                        color = T.sub, fontSize = 12.sp)
                    BasicTextField(
                        value = aiPrompt,
                        onValueChange = { aiPrompt = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp, max = 140.dp).padding(top = 12.dp),
                        textStyle = TextStyle(color = T.text, fontSize = 15.sp),
                        cursorBrush = SolidColor(T.accent),
                        decorationBox = { inner ->
                            Box {
                                if (aiPrompt.isEmpty()) Text(tr("What should this note say?", "Bu notta ne yazsın?"), color = T.sub, fontSize = 15.sp)
                                inner()
                            }
                        },
                    )
                    if (aiBusy) Text(tr("Writing locally…", "Cihazda yazılıyor…"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    if (aiResult.isNotBlank()) Text(aiResult, color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
                }
            },
            confirmButton = {
                com.umutk.pulse.PButton(if (aiResult.isBlank()) tr("Draft", "Taslak oluştur") else tr("Insert at cursor", "İmlece ekle"), compact = true) {
                    if (aiResult.isNotBlank()) {
                        val value = bodyField
                        val start = value.selection.min.coerceIn(0, value.text.length)
                        val end = value.selection.max.coerceIn(start, value.text.length)
                        val prefix = value.text.substring(0, start)
                        val suffix = value.text.substring(end)
                        val draft = aiResult.trim()
                        val separator = if (prefix.isNotEmpty() && !prefix.last().isWhitespace()) " " else ""
                        val inserted = separator + draft
                        val next = prefix + inserted + suffix
                        bodyField = TextFieldValue(next, TextRange(prefix.length + inserted.length))
                        changeBody(next)
                        aiDialog = false
                    } else if (!aiBusy && aiPrompt.isNotBlank()) {
                        aiBusy = true
                        aiScope.launch {
                            val result = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching {
                                    com.umutk.pulse.extras.ai.AiEngine.once(
                                        ctx,
                                        "Write a clear, useful note draft. Match the user's language. Return only the draft text.",
                                        "Current note title: ${note.title}\nCurrent note:\n${note.body.take(4000)}\n\nRequest: ${aiPrompt.trim()}",
                                        512,
                                    )
                                }
                            }
                            aiBusy = false
                            aiResult = result.getOrNull()?.trim().orEmpty()
                            if (result.isFailure) noteToast(ctx, tr("Could not draft: ${result.exceptionOrNull()?.message ?: "AI error"}", "Taslak oluşturulamadı: ${result.exceptionOrNull()?.message ?: "AI hatası"}"))
                            else if (aiResult.isBlank()) noteToast(ctx, tr("Pulse AI needs a chat model in AI > Models", "Pulse AI için AI > Modeller bölümünde sohbet modeli gerekli"))
                        }
                    }
                }
            },
            dismissButton = { com.umutk.pulse.PButton(tr("Cancel", "İptal"), compact = true) { if (!aiBusy) aiDialog = false } },
        )
        if (palette) Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            NSwatchRow(note.color) { v -> onEdit { it.copy(color = v) }; palette = false }
        }

        // the settings of the tool that is on (the pen's types, its size and colours, the eraser's size, whether a finger draws) and what the lasso chose
        androidx.compose.animation.AnimatedVisibility(panel && inkOn, enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { -it / 2 } + androidx.compose.animation.scaleIn(initialScale = .92f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 0f)), exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { -it / 2 }) { InkPanel(
            mode = mode, style = penStyle, onStyle = { penStyle = it; InkPrefs.setPenStyle(ctx, it) },
            color = if (mode == InkMode.MARKER) markerColor else penColor,
            onColor = { c -> if (mode == InkMode.MARKER) { markerColor = c; InkPrefs.setMarkerColor(ctx, c) } else { penColor = c; InkPrefs.setPenColor(ctx, c) } },
            size = when (mode) { InkMode.MARKER -> markerSize; InkMode.ERASER -> eraserSize; else -> penSize },
            onSize = { v -> when (mode) { InkMode.MARKER -> { markerSize = v; InkPrefs.setMarkerSize(ctx, v) }; InkMode.ERASER -> { eraserSize = v; InkPrefs.setEraserSize(ctx, v) }; else -> { penSize = v; InkPrefs.setPenSize(ctx, v) } } },
            finger = finger, onFinger = { finger = it; InkPrefs.setFinger(ctx, it) }, snap = snap, onSnap = { snap = it; InkPrefs.setSnap(ctx, it) }, palm = palm, onPalm = { palm = it; InkPrefs.setPalm(ctx, it) }, penSeen = penSeen,
            onClearAll = { editInk { emptyList() }; selected = emptySet() }, autoColor = ink,
        ) }
        if (mode == InkMode.LASSO && selected.isNotEmpty()) InkSelection(
            count = selected.size,
            onColor = { c ->
                val col = if (c == 0) ink.toArgb() else c
                editInk { l -> l.mapIndexed { i, s -> if (i in selected) s.copy(color = if (s.kind == 1) (col and 0x00FFFFFF) or (0x66 shl 24) else col) else s } }
            },
            onDelete = { val ids = selected; editInk { l -> l.filterIndexed { i, _ -> i !in ids } }; selected = emptySet() },
            onDone = { selected = emptySet() }, autoColor = ink,
        )

        // the paper: title, body, links, attachments and counts scroll together with the ink, which lies over them; the page grows as the pen goes down
        Box(Modifier.fillMaxWidth().weight(1f)) {
        Column(
            Modifier.fillMaxSize().padding(top = 6.dp, bottom = 12.dp)
                .clip(shape).background(surface, shape).then(edge)
                .verticalScroll(rememberScrollState()).padding(14.dp),
        ) {
            Box(Modifier.fillMaxWidth().heightIn(min = pageMin).paperLines(pattern, ink).pointerInput(Unit) {
                // watches without taking anything: a pen touching the page is noted once, and in the keyboard mode it picks the last pen tool
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        val pen = e.changes.any { it.pressed && (it.type == androidx.compose.ui.input.pointer.PointerType.Stylus || it.type == androidx.compose.ui.input.pointer.PointerType.Eraser) }
                        if (pen) {
                            if (!penSeen) { penSeen = true; InkPrefs.setPenSeen(ctx) }
                            if (mode == InkMode.KEYBOARD) pick(lastDraw)
                        }
                    }
                }
            }) {
            Column(Modifier.fillMaxWidth()) {
            NField(note.title, { v -> onEdit { it.copy(title = v) } }, tr("Title", "Başlık"), ink, inkSub, size + 4, true, true, Modifier.fillMaxWidth())
            if (note.remindAt > 0) Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PIconDim("bell", inkSub)
                Spacer(Modifier.width(6.dp))
                Text(date.format(Date(note.remindAt)), color = inkSub, fontSize = 13.sp, modifier = Modifier.weight(1f))
                NIcon("close", inkSub, tr("Remove reminder", "Hatırlatmayı kaldır")) { onEdit { it.copy(remindAt = 0L) } }
            }
            Spacer(Modifier.height(10.dp))
            if (codeOn) com.umutk.pulse.extras.code.NoteCodeBody(note.id, note.body, { changeBody(it) })
            else if (preview) NoteBody(note.body, size, ink, T.accent) { changeBody(it) }
            else if (!NOTE_IMG.containsMatchIn(bodyField.text)) NFieldTV(bodyField, { typed -> val tv = if (NotesPrefs.sums(ctx)) summed(bodyField, typed) else typed; bodyField = tv; if (tv.text != note.body) changeBody(tv.text) }, tr("Write here", "Buraya yaz"), ink, inkSub, size, Modifier.fillMaxWidth().heightIn(min = 180.dp))
            else {
                // pictures sit in the text where they were added: the text around them is written in its own pieces, one body underneath
                val full = bodyField.text
                val segs = remember(full) { noteSegments(full) }
                segs.forEachIndexed { i, sg ->
                    if (sg.img != null) Box(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        ImageRow(ctx, sg.img, ink) {
                            val t = bodyField.text
                            val cut = t.substring(0, sg.start) + t.substring((sg.end + 1).coerceAtMost(t.length))
                            bodyField = TextFieldValue(cut, TextRange(sg.start.coerceAtMost(cut.length)))
                            changeBody(cut); NotesMedia.remove(ctx, sg.img)
                        }
                    } else androidx.compose.runtime.key(i) {
                        val sel = bodyField.selection
                        val local = if (sel.max in sg.start..sg.end) TextRange((sel.start - sg.start).coerceIn(0, sg.end - sg.start), (sel.end - sg.start).coerceIn(0, sg.end - sg.start)) else TextRange(sg.end - sg.start)
                        val comp = bodyField.composition?.takeIf { it.min >= sg.start && it.max <= sg.end }?.let { TextRange(it.start - sg.start, it.end - sg.start) }
                        val last = i == segs.lastIndex
                        NFieldTV(TextFieldValue(full.substring(sg.start, sg.end), local, comp), { tv ->
                            val t = bodyField.text
                            // text typed after a picture on the last line starts a line of its own, so the picture line stays whole
                            val glue = if (sg.start > 0 && sg.start >= t.length && t.last() != '\n' && tv.text.isNotEmpty()) "\n" else ""
                            val at = sg.start.coerceAtMost(t.length) + glue.length
                            val next = t.substring(0, sg.start.coerceAtMost(t.length)) + glue + tv.text + t.substring(sg.end.coerceAtMost(t.length))
                            bodyField = TextFieldValue(next, TextRange(at + tv.selection.start, at + tv.selection.end), tv.composition?.let { TextRange(at + it.start, at + it.end) })
                            if (next != note.body) changeBody(next)
                        }, if (i == 0) tr("Write here", "Buraya yaz") else "", ink, inkSub, size, Modifier.fillMaxWidth().then(if (last) Modifier.heightIn(min = 120.dp) else Modifier))
                    }
                }
            }

            if (links.isNotEmpty()) {
                Text(tr("Links", "Bağlantılar"), color = inkSub, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    links.forEach { l -> Text(l, color = T.accent, fontSize = 14.sp, modifier = Modifier.clickable2 { onOpenTitle(l) }) }
                }
            }
            if (backlinks.isNotEmpty()) {
                Text(tr("Linked from", "Bağlantılı notlar"), color = inkSub, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    backlinks.forEach { b -> Text(NotesStore.titleOf(b).ifBlank { tr("Untitled", "Adsız") }, color = T.accent, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable2 { onOpenTitle(NotesStore.titleOf(b)) }) }
                }
            }
            note.files.forEach { name ->
                Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    if (name.startsWith(NotesFileLink.PREFIX)) FileLinkRow(ctx, name, ink) { onEdit { it.copy(files = it.files - name) } }
                    else if (name.startsWith("au_")) AudioRow(ctx, name, ink) { onEdit { it.copy(files = it.files - name) }; NotesMedia.remove(ctx, name) }
                    else ImageRow(ctx, name, ink) { onEdit { it.copy(files = it.files - name) }; NotesMedia.remove(ctx, name) }
                }
            }
            Text(tr("$words words · ${note.body.length} characters", "$words kelime · ${note.body.length} karakter"), color = inkSub, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp))
            }
            InkLayer(
                modifier = Modifier.matchParentSize(), strokes = inkList, tool = drawTool, penOnly = mode == InkMode.KEYBOARD, finger = finger || !penSeen, palm = palm && penSeen,
                input = mode != InkMode.KEYBOARD,
                color = strokeColor, width = strokeWidth, kind = strokeKind, gain = strokeGain, eraser = 16f * eraserSize * density, snap = snap,
                accent = T.accent, selected = selected,
                onStroke = { st -> editInk { it + st }; if (st.kind == 0) wrote++ },
                onErase = { ids -> editInk { l -> l.filterIndexed { i, _ -> i !in ids } }; selected = emptySet() },
                onSelect = { selected = it },
                onMove = { ids, d -> editInk { l -> l.mapIndexed { i, s -> if (i in ids) NotesInk.moved(s, d) else s } } },
                onPenUsed = { if (mode == InkMode.KEYBOARD) pick(lastDraw) },
                onPenMenu = { if (mode == InkMode.KEYBOARD) pick(lastDraw); panel = true },
            )
            }
        }
        }
        if (fmt) Row(
            Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(22.dp)).background(T.panel.copy(alpha = .9f)).padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            listOf(
                Triple("H", tr("Heading", "Başlık"), "heading"),
                Triple("B", tr("Bold", "Kalın"), "bold"),
                Triple("I", tr("Italic", "İtalik"), "italic"),
                Triple("U", tr("Underline", "Altı çizili"), "under"),
                Triple("S", tr("Strikethrough", "Üstü çizili"), "strike"),
                Triple("▮", tr("Highlight", "Vurgula"), "mark"),
                Triple("•", tr("Bullet", "Madde"), "bullet"),
                Triple("1.", tr("Numbered", "Numaralı"), "number"),
                Triple("☐", tr("Checklist", "Kontrol"), "check"),
                Triple("❝", tr("Quote", "Alıntı"), "quote"),
            ).forEach { (label, desc, kind) ->
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { applyFmt(kind) }.semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
                    Text(label, color = if (kind == "mark") Color(0xFFFFC107) else fg, fontSize = 17.sp,
                        fontWeight = if (label == "B") FontWeight.Bold else FontWeight.SemiBold,
                        fontStyle = if (label == "I") androidx.compose.ui.text.font.FontStyle.Italic else null,
                        textDecoration = when (label) { "U" -> androidx.compose.ui.text.style.TextDecoration.Underline; "S" -> androidx.compose.ui.text.style.TextDecoration.LineThrough; else -> null })
                }
            }
            }
        }
    }
    }
}

private fun startRecording(ctx: Context, rec: NRecorder, onState: (Boolean) -> Unit) {
    if (rec.start()) onState(true) else noteToast(ctx, tr("Recording failed", "Kayıt başarısız"))
}

/** A photo or sketch attachment, drawn at its own proportions; the close button removes it. */
@Composable
private fun ImageRow(ctx: Context, name: String, ink: Color, onRemove: () -> Unit) {
    val bmp = remember(name) { NotesMedia.image(ctx, name) }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { NIcon("close", ink, tr("Remove", "Kaldır")) { onRemove() } }
        if (bmp != null) Image(bmp.asImageBitmap(), name, Modifier.fillMaxWidth().heightIn(max = 280.dp), contentScale = ContentScale.Fit)
        else Text(tr("Missing file", "Dosya yok"), color = ink, fontSize = 13.sp)
    }
}

/** A voice note with play and stop. */
@Composable
private fun AudioRow(ctx: Context, name: String, ink: Color, onRemove: () -> Unit) {
    var playing by remember(name) { mutableStateOf(false) }
    val player = remember(name) { NPlayer(ctx, name) { playing = false } }
    DisposableEffect(name) { onDispose { player.stop() } }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        NIcon(if (playing) "pause" else "play", ink, tr("Play", "Oynat")) { playing = player.toggle() }
        Text(tr("Voice note", "Ses notu"), color = ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
        NIcon("close", ink, tr("Remove", "Kaldır")) { onRemove() }
    }
}

/** A named action in the "more" row: the words show what it does, so no icon has to be guessed. */
@Composable
private fun NChip(label: String, tint: Color, onClick: () -> Unit) {
    Box(Modifier.padding(end = 8.dp, bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(T.bg.copy(alpha = .9f)).clickable { onClick() }.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(label, color = tint, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/** A Material icon of the note editor: the same round touch target as the others. */
@Composable
private fun MIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, tint: Color, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { onClick() }.semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(icon, desc, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** The body field: its text and its selection, so the text row can format what is selected. */
@Composable
private fun NFieldTV(value: TextFieldValue, onChange: (TextFieldValue) -> Unit, hint: String, ink: Color, sub: Color, size: Int, modifier: Modifier) {
    BasicTextField(
        value, onChange, modifier,
        textStyle = TextStyle(color = ink, fontSize = size.sp, lineHeight = (size * 1.45f).sp),
        cursorBrush = SolidColor(T.accent),
        // the note is written as it looks: styles shown, their marks hidden (the stored text keeps them)
        visualTransformation = androidx.compose.runtime.remember(size, T.accent) { NoteLiveStyle(size, T.accent) },
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.TopStart) {
                if (value.text.isEmpty()) Text(hint, color = sub, fontSize = size.sp)
                inner()
            }
        },
    )
}

/** A field in the paper's own ink; the hint shows while it is empty. */
@Composable
private fun NField(value: String, onChange: (String) -> Unit, hint: String, ink: Color, sub: Color, size: Int, single: Boolean, bold: Boolean, modifier: Modifier) {
    BasicTextField(
        value, onChange, modifier,
        singleLine = single,
        textStyle = TextStyle(color = ink, fontSize = size.sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal),
        cursorBrush = SolidColor(T.accent),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.TopStart) {
                if (value.isEmpty()) Text(hint, color = sub, fontSize = size.sp)
                inner()
            }
        },
    )
}

@Composable
private fun PIconDim(key: String, tint: Color) = com.umutk.pulse.PIcon(key, tint, 16.dp)

/** An "=" just typed after a sum gets its answer: "12*5=" becomes "12*5=60". */
private fun summed(old: TextFieldValue, new: TextFieldValue): TextFieldValue {
    val at = new.selection.start
    if (new.text.length != old.text.length + 1 || !new.selection.collapsed || at < 4 || new.text[at - 1] != '=') return new
    val ans = com.umutk.pulse.extras.keyboard.KbCalc.answerFor(new.text.substring(0, at - 1).trimEnd())?.substringAfter('=')?.trim() ?: return new
    val put = if (new.text[at - 2] == ' ') " $ans" else ans
    return TextFieldValue(new.text.substring(0, at) + put + new.text.substring(at), TextRange(at + put.length))
}

/** Clickable without the ripple, for the link words. */
private fun Modifier.clickable2(onClick: () -> Unit): Modifier =
    this.then(Modifier.pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) })

/** A linked file in the note: its name and where it lives; a tap opens it, the cross takes the link out (the file stays). */
@Composable
private fun FileLinkRow(ctx: Context, entry: String, ink: Color, onRemove: () -> Unit) {
    val uri = NotesFileLink.uriOf(entry)
    val place = uri?.let { u -> u.path?.takeIf { it.isNotBlank() } ?: u.toString() }.orEmpty()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(T.panel)
            .clickable { NotesFileLink.open(ctx, entry) }.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PIcon("document", T.accent, 22.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(NotesFileLink.nameOf(entry), color = ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(place, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.size(36.dp).clickable { onRemove() }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 16.dp) }
    }
}


/** A picture placed in the text: one line of its own, "![](file)". */
internal val NOTE_IMG = Regex("""(?m)^!\[]\(([^)\s]+)\)$""")

/** A piece of the body: text from [start] to [end], or a picture line ([img] set) from [start] to [end]. */
internal class NoteSeg(val start: Int, val end: Int, val img: String?)

/** The body cut into text pieces and the picture lines between them. */
internal fun noteSegments(t: String): List<NoteSeg> {
    val out = ArrayList<NoteSeg>()
    var from = 0
    for (m in NOTE_IMG.findAll(t)) {
        val ls = m.range.first
        // the text before the picture (its closing line break left out); a picture at the very top still gets an empty piece above it
        if (ls > from) out += NoteSeg(from, ls - 1, null) else if (out.isEmpty()) out += NoteSeg(0, 0, null)
        out += NoteSeg(ls, m.range.last + 1, m.groupValues[1])
        from = (m.range.last + 2).coerceAtMost(t.length)
    }
    out += NoteSeg(from, t.length, null)
    return out
}

/** The notebook lines under the note (ruled, squared or dotted), spaced to the text's line height, in a faint shade of the ink. */
private fun Modifier.paperLines(pattern: String, ink: Color): Modifier = if (pattern == "none") this else drawBehind {
    val step = 28.dp.toPx()
    val c = ink.copy(alpha = if (pattern == "dots") .28f else .13f)
    val w = 1.dp.toPx()
    when (pattern) {
        "lines" -> { var y = step; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), w); y += step } }
        "grid" -> {
            var y = step; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), w); y += step }
            var x = step; while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height), w); x += step }
        }
        "dots" -> { var y = step; while (y < size.height) { var x = step; while (x < size.width) { drawCircle(c, 1.4.dp.toPx(), Offset(x, y)); x += step }; y += step } }
    }
}
