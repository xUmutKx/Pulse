package com.umutk.pulse

import androidx.compose.animation.core.animateFloat
import android.Manifest
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface CtScreen {
    class Detail(val id: Long) : CtScreen
    class Edit(val id: Long, val seed: CtDetail?) : CtScreen
    class Group(val id: Long) : CtScreen
    class Custom(val id: Long) : CtScreen
    object Settings : CtScreen
    object Stats : CtScreen
    class History(val number: String, val name: String) : CtScreen
    object Dupes : CtScreen
}

/** Pending request from an incoming intent; CtRoot / CtMain / CtKeypad consume it. */
internal var ctInUri by mutableStateOf<Uri?>(null)
internal var ctInDial by mutableStateOf<String?>(null)
internal var ctInInsert by mutableStateOf<CtDetail?>(null)
internal var ctCover by mutableStateOf(false) // a pushed screen is on top of the list
internal var ctPick by mutableStateOf(false)
/** The page to open on (3 keypad, 4 recents, 1 favourites), set by the Phone icon and by a missed call's notification; -1 none. */
internal var ctInTab by mutableStateOf(-1)

internal fun ctHandle(i: Intent?) {
    ctPick = false
    i ?: return
    if (i.getBooleanExtra("wa", false)) { i.removeExtra("wa"); CtWaJob.asked = true; return }
    if (i.action == Intent.ACTION_MAIN && i.component?.className?.endsWith("PhoneLauncher") == true) ctInTab = CtPhone.start
    if (i.action == Intent.ACTION_VIEW && i.type == android.provider.CallLog.Calls.CONTENT_TYPE) { ctInTab = 4; return }
    if (i.action == Intent.ACTION_VIEW && i.data?.scheme == "tel") { ctInDial = i.data?.schemeSpecificPart?.let { Uri.decode(it) } ?: ""; return }
    when (i.action) {
        // a tap on a contact's picture in WhatsApp, Beeper and other apps sends QUICK_CONTACT with the same contact link
        Intent.ACTION_VIEW, Intent.ACTION_EDIT, "android.provider.action.QUICK_CONTACT", "com.android.contacts.action.QUICK_CONTACT" -> ctInUri = i.data
        Intent.ACTION_DIAL -> ctInDial = i.data?.schemeSpecificPart?.let { Uri.decode(it) } ?: ""
        Intent.ACTION_PICK -> ctPick = true
        Intent.ACTION_INSERT, Intent.ACTION_INSERT_OR_EDIT -> {
                        val nm = i.getStringExtra(android.provider.ContactsContract.Intents.Insert.NAME).orEmpty().trim()
            val ph = i.getStringExtra(android.provider.ContactsContract.Intents.Insert.PHONE).orEmpty(); val em = i.getStringExtra(android.provider.ContactsContract.Intents.Insert.EMAIL).orEmpty()
            ctInInsert = CtDetail(0, emptyList(), nm, nm.substringBeforeLast(' ', nm), if (' ' in nm) nm.substringAfterLast(' ') else "", i.getStringExtra(android.provider.ContactsContract.Intents.Insert.COMPANY).orEmpty(), false, null,
                if (ph.isBlank()) emptyList() else listOf(CtField(2, ph)), if (em.isBlank()) emptyList() else listOf(CtField(1, em)), emptyList(), "", i.getStringExtra(android.provider.ContactsContract.Intents.Insert.NOTES).orEmpty(), emptySet())
        }
    }
}

/**
 * Contact id behind a URI sent by another app (dialer "info", share sheets): a contact, a lookup link (contacts/lookup/key/id)
 * or one data row (data/id, which holds the contact id). 0 when none of them resolves.
 */
private fun ctIdOf(ctx: Context, u: Uri): Long = runCatching {
    val cr = ctx.contentResolver
    val seg = u.pathSegments
    when {
        "lookup" in seg -> android.provider.ContactsContract.Contacts.lookupContact(cr, u)?.let { android.content.ContentUris.parseId(it) } ?: 0L
        seg.firstOrNull() == "data" && u.authority == android.provider.ContactsContract.AUTHORITY ->
            cr.query(u, arrayOf(android.provider.ContactsContract.Data.CONTACT_ID), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else 0L } ?: 0L
        // a raw contact (one account's part of a person): its own number is not the person's
        seg.firstOrNull() == "raw_contacts" && u.authority == android.provider.ContactsContract.AUTHORITY ->
            cr.query(u, arrayOf(android.provider.ContactsContract.RawContacts.CONTACT_ID), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else 0L } ?: 0L
        else -> cr.query(u, arrayOf("_id"), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else 0L } ?: 0L
    }
}.getOrDefault(0L)

private val ctRadius get() = if (T.material) 14.dp else T.radius
internal val ctAcc get() = Look.accent.copy(alpha = 1f)

private val ctL get() = CtPrefs.look
private val LocalCtFg = compositionLocalOf<Color?> { null }

private fun ctKey(v: androidx.compose.ui.graphics.vector.ImageVector): String = when (v) {
    Icons.Outlined.Person, Icons.Outlined.PersonOff, Icons.Outlined.Contacts -> "person"
    Icons.Outlined.StarOutline -> "star"; Icons.Outlined.Star -> "starOn"
    Icons.Outlined.Groups, Icons.Outlined.Group -> "users"; Icons.Outlined.GroupAdd, Icons.Outlined.Add -> "add"
    Icons.Outlined.Search -> "search"; Icons.Outlined.MoreVert -> "more"; Icons.Outlined.Close -> "close"; Icons.Outlined.Check -> "check"
    Icons.Outlined.Edit -> "edit"; Icons.Outlined.Share -> "share"; Icons.Outlined.Delete -> "delete"; Icons.Outlined.SelectAll -> "check"
    Icons.Outlined.Call -> "phone"; Icons.Outlined.Sms, Icons.Outlined.Chat -> "chat"; Icons.Outlined.Email -> "mail"; Icons.Outlined.Place -> "globe"
    Icons.Outlined.Cake -> "calendar"; Icons.Outlined.EditNote -> "notes"; Icons.Outlined.PhotoCamera -> "image"
    Icons.Outlined.MergeType -> "dupes"; Icons.Outlined.Settings -> "settings"; Icons.Outlined.FileDownload -> "download"
    Icons.Outlined.FileUpload -> "upload"; Icons.Outlined.Palette -> "palette"; Icons.Outlined.DarkMode -> "light"
    Icons.Outlined.SortByAlpha -> "sortName"; Icons.AutoMirrored.Outlined.ArrowBack -> "back"
    Icons.Outlined.Info -> "info"; Icons.Outlined.Dialpad -> "gridView"; Icons.Outlined.History -> "history"; Icons.Outlined.Animation -> "flash"
    Icons.Outlined.Language -> "globe"; Icons.Outlined.Backspace -> "back"; Icons.Outlined.CallMade -> "up"; Icons.Outlined.CallReceived -> "down"; Icons.Outlined.CallMissed -> "error"
    Icons.Outlined.Tune -> "settings"; Icons.Outlined.Wallpaper, Icons.Outlined.Videocam -> "image"; Icons.Outlined.Badge -> "person"
    else -> "info"
}

/** Long-press selection of list rows (export selected). */
private val ctSel = mutableStateListOf<Long>()
private fun ctToggle(id: Long) { if (!ctSel.remove(id)) ctSel.add(id) }

/** Material look: the Material icon as before; every other look: the look's own icon pack through PIcon. */
@Composable
private fun CtGlyph(v: androidx.compose.ui.graphics.vector.ImageVector, cd: String?, modifier: Modifier = Modifier, tint: Color = Color.Unspecified) {
    val c = if (tint != Color.Unspecified) tint else LocalCtFg.current ?: androidx.compose.material3.LocalContentColor.current
    if (T.material) androidx.compose.material3.Icon(v, cd, modifier, c) else PIcon(ctKey(v), c, 24.dp, modifier)
}

@Composable
private fun CtIcon(v: androidx.compose.ui.graphics.vector.ImageVector, tint: Color = Color.Unspecified, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val c = if (tint != Color.Unspecified) tint else LocalCtFg.current ?: T.text
    if (onClick == null) CtGlyph(v, null, tint = c)
    else IconButton(onClick, modifier) { CtGlyph(v, null, tint = c) }
}

/** Recycle-bin button: the look's own bin, tilted open around its bottom-left hinge by [angle]. */
@Composable
private fun CtBinButton(angle: Float, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(40.dp)) {
        BinIcon(LocalCtFg.current ?: T.text, 24.dp, Modifier.graphicsLayer { rotationZ = angle; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 1f) })
    }
}

/** Era chrome of the title strip: Win95 navy, XP/Messenger blue, Win7 Aero glass, Win10 flat accent. Null: plain. */
private fun ctBar(): Brush? = when (ctL) {
    "win95" -> Brush.horizontalGradient(listOf(Color(0xFF000080), Color(0xFF1084D0)))
    "xp" -> Brush.verticalGradient(listOf(Color(0xFF8DBBF0), Color(0xFF4C86D8), Color(0xFF2C62BC)))
    "win7" -> Brush.verticalGradient(listOf(Color(0xFFF2F8FE), Color(0xFFC4DAF1), Color(0xFFB0CBE8)))
    "win10" -> SolidColor(ctAcc)
    else -> null
}
private fun ctBarFg(): Color = when (ctL) { "win95", "xp" -> Color.White; "win10" -> onAccent(ctAcc); else -> T.text }

internal class CtSearch(val can: Boolean, val open: Boolean, val q: String, val onQ: (String) -> Unit, val onOpen: (Boolean) -> Unit, val onGo: () -> Unit)

private fun ctFieldShape(): androidx.compose.ui.graphics.Shape = when (ctL) {
    "win95", "win10" -> androidx.compose.ui.graphics.RectangleShape
    "xp", "win7" -> RoundedCornerShape(2.dp)
    "win11" -> RoundedCornerShape(8.dp)
    else -> RoundedCornerShape(if (T.material) 24.dp else ctRadius)
}

@Composable
internal fun CtTopBar(title: String, onBack: (() -> Unit)?, search: CtSearch? = null, big: Boolean = false, actions: @Composable RowScope.() -> Unit = {}) {
    val bar = ctBar()
    val fg = if (bar != null) ctBarFg() else null
    CompositionLocalProvider(LocalCtFg provides fg) {
        Column(Modifier.fillMaxWidth().then(if (bar != null) Modifier.background(bar) else Modifier)) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().height(if (T.material) 56.dp else 44.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                val open = search?.open == true
                val frac by androidx.compose.animation.core.animateFloatAsState(if (open) 1f else 0f, androidx.compose.animation.core.tween(200), label = "ctSearch")
                if (search != null && search.can) CtIcon(if (open) Icons.AutoMirrored.Outlined.ArrowBack else Icons.Outlined.Search) { search.onOpen(!open) }
                else if (onBack != null) CtIcon(Icons.AutoMirrored.Outlined.ArrowBack, onClick = onBack) else Spacer(Modifier.width(if (big) 20.dp else 12.dp))
                if (frac < .99f) Text(title, color = fg ?: T.text, fontSize = if (big) 26.sp else if (T.material) 20.sp else 17.sp, fontWeight = if (big || ctL == "win95") FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight((1f - frac).coerceAtLeast(.0001f)).graphicsLayer { alpha = 1f - frac })
                if (search != null && frac > .01f) {
                    val fr = remember { androidx.compose.ui.focus.FocusRequester() }
                    LaunchedEffect(open) { if (open) runCatching { fr.requestFocus() } }
                    val onBar = bar != null
                    Row(Modifier.weight(frac.coerceAtLeast(.0001f)).padding(end = 8.dp).height(40.dp).clip(ctFieldShape()).background(if (onBar) Color.White else T.panel)
                        .then(if (T.material && !onBar) Modifier else Modifier.border(1.dp, T.line, ctFieldShape())).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.text.BasicTextField(search.q, search.onQ, Modifier.weight(1f).focusRequester(fr), singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = if (onBar) Color.Black else T.text, fontSize = 16.sp), cursorBrush = SolidColor(ctAcc),
                            keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { search.onGo() }),
                            decorationBox = { inner -> Box { if (search.q.isEmpty()) Text(ctr("Search", "Ara"), color = if (onBar) Color.Gray else T.sub, fontSize = 16.sp); inner() } })
                        if (search.q.isNotEmpty()) IconButton({ search.onQ("") }, Modifier.size(40.dp)) { CtGlyph(Icons.Outlined.Close, null, tint = if (onBar) Color.Gray else T.sub) }
                    }
                }
                if (frac < .01f) actions()
            }
            if (ctL == "win7" || ctL == "xp") Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF7F9DB9)))
            if (ctL == "win11") Box(Modifier.fillMaxWidth().height(1.dp).background(T.line))
        }
    }
}

private fun ctAvShape(): androidx.compose.ui.graphics.Shape = when (ctL) {
    "win95", "win10" -> RoundedCornerShape(0.dp); "xp" -> RoundedCornerShape(2.dp); "win7" -> RoundedCornerShape(4.dp); else -> CircleShape
}

@Composable
internal fun CtAvatar(photo: String?, name: String, size: Dp, bitmap: Bitmap? = null) {
    val ctx = LocalContext.current
    val bmp by produceState(bitmap?.asImageBitmap(), photo, bitmap) {
        value = when {
            bitmap != null -> bitmap.asImageBitmap()
            photo == null -> null
            else -> withContext(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openInputStream(Uri.parse(photo))?.use { BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull()
            }
        }
    }
    val sh = ctAvShape()
    // the letter tiles are black with a white letter and a thin rim, in every look: no coloured blocks
    val frame = if (ctL == "win7" || ctL == "xp") Modifier.border(1.dp, Color(0xFF7F9DB9), sh) else if (ctL == "win95") Modifier.border(1.dp, T.line)
        else if (bmp == null) Modifier.border(1.dp, Color(0xFF4A4A4A), sh) else Modifier
    Box(Modifier.size(size).clip(sh).background(Color.Black).then(frame), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?", color = Color.White, fontSize = (size.value * .42f).sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CtInput(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, kb: KeyboardType = KeyboardType.Text, single: Boolean = true, words: Boolean = false, trailing: @Composable (() -> Unit)? = null) {
    // the label sits on the top border, left-aligned, and cuts the line behind it; the text starts a little lower inside the box
    var focused by remember { mutableStateOf(false) }
    var labelW by remember { mutableStateOf(0) }
    var labelH by remember { mutableStateOf(0) }
    val border = if (focused) ctAcc else T.line
    val labelX = maxOf(12.dp, ctRadius + 4.dp)
    Box(modifier.padding(top = 8.dp)) {
        Box(Modifier.matchParentSize().drawBehind {
            val sw = (if (focused) 2.dp else 1.dp).toPx()
            val gapStart = labelX.toPx()
            clipRect(gapStart, -sw, gapStart + labelW, sw * 2, androidx.compose.ui.graphics.ClipOp.Difference) {
                drawRoundRect(border, topLeft = Offset(sw / 2, sw / 2), size = Size(size.width - sw, size.height - sw), cornerRadius = CornerRadius(ctRadius.toPx()), style = Stroke(sw))
            }
        })
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = if (trailing != null) 4.dp else 14.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.text.BasicTextField(
                value, onChange, Modifier.weight(1f).onFocusChanged { focused = it.isFocused },
                textStyle = androidx.compose.ui.text.TextStyle(color = T.text, fontSize = 16.sp),
                singleLine = single, cursorBrush = androidx.compose.ui.graphics.SolidColor(ctAcc),
                keyboardOptions = KeyboardOptions(keyboardType = kb, capitalization = if (words) androidx.compose.ui.text.input.KeyboardCapitalization.Words else androidx.compose.ui.text.input.KeyboardCapitalization.None),
            )
            trailing?.invoke()
        }
        Text(label, color = if (focused) ctAcc else T.sub, fontSize = 12.sp, maxLines = 1,
            // its middle exactly on the border line
            modifier = Modifier.align(Alignment.TopStart).offset { androidx.compose.ui.unit.IntOffset(labelX.roundToPx(), -labelH / 2) }.padding(horizontal = 4.dp).onSizeChanged { labelW = it.width; labelH = it.height })
    }
}

private fun Context.toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

// ------------------------------------------------------------------------------------------------------------ root

@Composable
fun CtRoot() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val perms = arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
    fun has() = perms.all { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }
    var ok by remember { mutableStateOf(has()) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { ok = has() }
    LaunchedEffect(Unit) { if (!ok) ask.launch(perms) }
    var list by remember { mutableStateOf<List<CtContact>>(emptyList()) }
    var groups by remember { mutableStateOf<List<CtGroup>>(emptyList()) }
    var members by remember { mutableStateOf<Map<Long, Set<Long>>>(emptyMap()) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(ok, tick) {
        if (ok) {
            // contacts of no account are moved into the phone's own one first, so Samsung's Phone app names them and its Info opens them
            withContext(Dispatchers.IO) { ctMoveToPhoneAccount(ctx) }
            list = withContext(Dispatchers.IO) { ctLoadAll(ctx) }
            val g = withContext(Dispatchers.IO) { ctLoadGroups(ctx) }
            groups = g.first; members = g.second
        }
    }
    val stack = remember { mutableStateListOf<CtScreen>() }
    fun push(s: CtScreen) { stack.add(s) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    BackHandler(stack.isNotEmpty()) { pop() }
    SideEffect { ctCover = stack.isNotEmpty() }
    LaunchedEffect(ctInUri, ok) {
        val u = ctInUri
        if (u != null && ok) {
            ctInUri = null
            val id = withContext(Dispatchers.IO) { ctIdOf(ctx, u) }
            if (id > 0) push(CtScreen.Detail(id))
        }
    }
    LaunchedEffect(ctInInsert) { ctInInsert?.let { ctInInsert = null; push(CtScreen.Edit(0, it)) } }

    var expIds by remember { mutableStateOf<Set<Long>?>(null) }
    val exportL = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.CreateDocument("text/x-vcard")) { uri ->
        if (uri != null) scope.launch {
            val n = withContext(Dispatchers.IO) {
                val all = ctLoadDetails(ctx, expIds)
                runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(ctVcf(all).toByteArray()) }; all.size }.getOrDefault(-1)
            }
            ctx.toast(if (n >= 0) "$n" else ctr("Failed", "Başarısız"))
        }
    }
    val importL = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = withContext(Dispatchers.IO) {
                runCatching {
                    val text = ctx.contentResolver.openInputStream(uri)?.use { String(it.readBytes(), Charsets.UTF_8) } ?: ""
                    ctParseVcf(text).count { ctSave(ctx, it, null, false) }
                }.getOrDefault(-1)
            }
            ctx.toast(if (n >= 0) "$n" else ctr("Failed", "Başarısız")); tick++
        }
    }

    // Text / Icon without a colour read LocalContentColor, which is black outside a Surface: AMOLED / dark would show black on black
    CompositionLocalProvider(LocalContentColor provides T.text) { Box(Modifier.fillMaxSize().background(ctPage)) {
        CtMain(ok, { ask.launch(perms) }, list, groups, members,
            onOpen = { id ->
                val a = ctx as? android.app.Activity
                if (ctPick && a != null) { a.setResult(android.app.Activity.RESULT_OK, Intent().setData(android.content.ContentUris.withAppendedId(android.provider.ContactsContract.Contacts.CONTENT_URI, id)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)); a.finish() }
                else push(CtScreen.Detail(id))
            }, onAdd = { push(CtScreen.Edit(0, null)) }, onGroup = { push(CtScreen.Group(it)) },
            onHistory = { n, t -> push(CtScreen.History(n, t)) }, onStats = { push(CtScreen.Stats) }, onSettings = { push(CtScreen.Settings) }, onDupes = { push(CtScreen.Dupes) },
            onImport = { importL.launch(arrayOf("text/x-vcard", "text/vcard", "text/plain", "*/*")) }, onExport = { expIds = null; exportL.launch("contacts.vcf") },
            onExportSel = { expIds = ctSel.toSet(); ctSel.clear(); exportL.launch("contacts.vcf") },
            onNewGroup = { t -> scope.launch { if (!withContext(Dispatchers.IO) { ctAddGroup(ctx, t) }) ctx.toast(ctr("Failed", "Başarısız")); tick++ } },
            onDeleteSel = { val ids = ctSel.toList(); ctSel.clear(); scope.launch { withContext(Dispatchers.IO) { ids.forEach { ctDelete(ctx, it) } }; ctx.toast("${ids.size}"); tick++ } })
        val s = stack.lastOrNull()
        if (s != null) {
        val fa = remember(s) { androidx.compose.animation.core.Animatable(if (CtPrefs.fade) 0f else 1f) }
        LaunchedEffect(s) { fa.animateTo(1f, androidx.compose.animation.core.tween(180)) }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = fa.value }.background(ctPage).pointerInput(Unit) { detectTapGestures { } }) {
            when (s) {
                is CtScreen.Detail -> CtDetailScreen(s.id, groups, onBack = { pop() }, onEdit = { push(CtScreen.Edit(it, null)) }, onCustom = { push(CtScreen.Custom(it)) }, onChanged = { tick++ })
                is CtScreen.Custom -> CtCustomScreen(s.id, onBack = { pop() }, onChanged = { tick++ })
                is CtScreen.Edit -> CtEditScreen(s.id, s.seed, onBack = { pop() }, onSaved = { tick++; pop() })
                is CtScreen.Group -> CtGroupScreen(groups.firstOrNull { it.id == s.id }, list.filter { it.id in (members[s.id] ?: emptySet()) },
                    onBack = { pop() }, onOpen = { push(CtScreen.Detail(it)) }, onDelete = { scope.launch { withContext(Dispatchers.IO) { ctDeleteGroup(ctx, s.id) }; tick++; pop() } })
                CtScreen.Settings -> CtSettings(onBack = { pop() }, onChanged = { tick++ },
                    onImport = { importL.launch(arrayOf("text/x-vcard", "text/vcard", "text/plain", "*/*")) }, onExport = { expIds = null; exportL.launch("contacts.vcf") },
                    // every contact as one .vcf, handed to the Google Drive app's upload window; shown only when the Drive app is there
                    onDrive = if (com.umutk.pulse.DriveSave.ready(ctx)) ({
                        scope.launch {
                            val name = com.umutk.pulse.DriveSave.dated("contacts", "vcf")
                            val uri = withContext(Dispatchers.IO) { runCatching { com.umutk.pulse.DriveSave.prepare(ctx, name) { o -> o.write(ctVcf(ctLoadDetails(ctx, null)).toByteArray()) } }.getOrNull() }
                            if (uri == null || !com.umutk.pulse.DriveSave.open(ctx, uri, "text/x-vcard", name)) ctx.toast(ctr("Failed", "Başarısız"))
                        }
                    }) else null)
                is CtScreen.History -> CtHistory(s.number, s.name, list, onBack = { pop() }, onOpen = { push(CtScreen.Detail(it)) })
                CtScreen.Stats -> CtStats(list, onBack = { pop() }, onHistory = { n, t -> push(CtScreen.History(n, t)) })
                CtScreen.Dupes -> CtDupes(list, onBack = { pop() }, onMerged = { tick++ })
            }
        }
        }
        CtWaHost { tick++ }
    } }
}

// ------------------------------------------------------------------------------------------------------------ main

@Composable
private fun CtTabs(tab: Int, onTab: (Int) -> Unit) {
    val classic = ctL == "win95" || ctL == "xp" || ctL == "win7"
    Column(Modifier.fillMaxWidth().background(if (classic) ctPage else T.panel).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(if (ctL == "win95") 2.dp else 1.dp).background(T.line))
        Row(Modifier.fillMaxWidth().height(48.dp)) {
            val keys = mapOf(3 to "gridView", 4 to "history", 0 to "person", 1 to "star", 2 to "users")
            listOf(3, 4, 0, 1, 2).forEach { i -> val k = keys[i]!!
                val sel = tab == i
                Box(Modifier.weight(1f).fillMaxHeight().clickable { onTab(i) }
                    .then(if (sel && ctL == "win95") Modifier.border(1.dp, T.text) else if (sel && ctL == "win11") Modifier.padding(6.dp).clip(RoundedCornerShape(8.dp)).background(ctAcc.copy(alpha = .16f)) else if (sel) Modifier.background(ctAcc.copy(alpha = .14f)) else Modifier),
                    contentAlignment = Alignment.Center) {
                    PIcon(if (sel && k == "star") "starOn" else k, if (sel) ctAcc else T.sub, if (ctL == "win95") 18.dp else 24.dp)
                    if (sel && (ctL == "win10" || ctL == "xp" || ctL == "win7")) Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(3.dp).background(ctAcc))
                }
            }
        }
    }
}

@Composable
private fun CtMain(
    ok: Boolean, onAsk: () -> Unit, list: List<CtContact>, groups: List<CtGroup>, members: Map<Long, Set<Long>>,
    onOpen: (Long) -> Unit, onAdd: () -> Unit, onGroup: (Long) -> Unit, onSettings: () -> Unit, onDupes: () -> Unit,
    onImport: () -> Unit, onExport: () -> Unit, onExportSel: () -> Unit, onNewGroup: (String) -> Unit, onDeleteSel: () -> Unit = {}, onHistory: (String, String) -> Unit = { _, _ -> }, onStats: () -> Unit = {},
) {
    BackHandler(ctSel.isNotEmpty()) { ctSel.clear() }
    var tab by remember { mutableStateOf(0) }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    LaunchedEffect(ctInDial) { if (ctInDial != null) { tab = 3; searching = false; results = false } }
    LaunchedEffect(ctInTab) { if (ctInTab >= 0) { tab = if (ctOne && ctInTab == 1) 0 else ctInTab; ctInTab = -1; searching = false; results = false } }
    BackHandler(ctOne && tab in 1..2 && !searching && !results && !ctCover) { tab = 0 }
    LaunchedEffect(tab) { CtRec.stop() }
    BackHandler(searching && !results && !ctCover) { searching = false; q = "" }
    BackHandler(results && !ctCover) { results = false }
    val canSearch = tab == 0 || tab == 1 || tab == 4
    LaunchedEffect(canSearch) { if (!canSearch) { searching = false; q = "" } }
    var menu by remember { mutableStateOf(false) }
    var newGroup by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    var filter by remember { mutableStateOf(false) }
    if (filter) SetPickDialog(ctr("Show", "Göster"), ctFilters(), CtRec.filter, { CtRec.filter = it }, { filter = false })
    var askDel by remember { mutableStateOf(false) }
    if (askDel) com.umutk.pulse.WinAlert({ askDel = false }, containerColor = T.panel, warn = true,
        title = { Text(ctr("Delete ${ctSel.size} contacts?", "${ctSel.size} kişi silinsin mi?"), color = T.text) },
        confirmButton = { IconButton({ askDel = false; onDeleteSel() }) { CtGlyph(Icons.Outlined.Delete, null, tint = Color(0xFFE5484D)) } },
        dismissButton = { IconButton({ askDel = false }) { CtGlyph(Icons.Outlined.Close, null, tint = T.sub) } })
    Box(Modifier.fillMaxSize()) {
    Scaffold(containerColor = ctPage, contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (ctOne) Unit
            else if (!T.material) CtTabs(tab) { tab = it }
            else NavigationBar(containerColor = T.panel) {
                listOf(3 to Icons.Outlined.Dialpad, 4 to Icons.Outlined.History, 0 to Icons.Outlined.Person, 1 to Icons.Outlined.StarOutline, 2 to Icons.Outlined.Groups).forEach { (i, ic) ->
                    NavigationBarItem(tab == i, { tab = i }, { CtGlyph(ic, null) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = onAccent(ctAcc), indicatorColor = ctAcc, unselectedIconColor = T.sub))
                }
            }
        },
        floatingActionButton = {
            // search sits above the add button, within reach of the thumb
            if (ctOne) Unit
            else if (canSearch && !searching) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallFloatingActionButton({ searching = true }, containerColor = T.panel, contentColor = T.text, shape = RoundedCornerShape(if (T.material) 12.dp else T.radius)) { CtGlyph(Icons.Outlined.Search, null) }
                if (tab < 3) FloatingActionButton({ if (tab == 2) newGroup = true else onAdd() }, containerColor = fabFill(), contentColor = fabMark(), shape = RoundedCornerShape(if (T.material) 18.dp else T.radius)) {
                    CtGlyph(if (tab == 2) Icons.Outlined.GroupAdd else Icons.Outlined.Add, null)
                }
            }
            else if (tab < 3) FloatingActionButton({ if (tab == 2) newGroup = true else onAdd() }, containerColor = fabFill(), contentColor = fabMark(), shape = RoundedCornerShape(if (T.material) 18.dp else T.radius)) {
                CtGlyph(if (tab == 2) Icons.Outlined.GroupAdd else Icons.Outlined.Add, null)
            }
        }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (ctSel.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    CtIcon(Icons.Outlined.Close) { ctSel.clear() }
                    Text("${ctSel.size}", color = T.text, fontSize = 18.sp, modifier = Modifier.weight(1f))
                    // all of the shown list at once, the export, and a delete that asks first
                    CtIcon(Icons.Outlined.SelectAll) { val ids = list.map { it.id }; if (ctSel.size == ids.size) ctSel.clear() else { ctSel.clear(); ctSel.addAll(ids) } }
                    CtIcon(Icons.Outlined.FileUpload) { onExportSel() }
                    CtIcon(Icons.Outlined.Delete) { askDel = true }
                }
            } else CtTopBar(listOf(ctr("Contacts", "Kişiler"), ctr("Favourites", "Favoriler"), ctr("Groups", "Gruplar"), ctr("Keypad", "Tuş takımı"), ctr("Recents", "Son aramalar"))[tab].let { if (!ctOne) it else if (tab == 3) "" else if (tab == 4) ctr("Phone", "Telefon") else it }, null, big = ctOne, search = if (ctOne && !searching) null else CtSearch(canSearch, searching, q, { q = it }, { searching = it; if (!it) q = "" }, { if (q.isNotBlank()) results = true })) {
                if (ctOne) {
                    if (tab in 0..2) CtIcon(Icons.Outlined.Add) { if (tab == 2) newGroup = true else onAdd() }
                    if (tab != 2) CtIcon(Icons.Outlined.Search) { if (tab == 3) tab = 0; searching = true }
                }
                if (tab == 4) IconButton({ filter = true }) { PIcon("filter", if (CtRec.filter != 0) ctAcc else LocalCtFg.current ?: T.text, 24.dp) }
                Box {
                    CtIcon(Icons.Outlined.MoreVert) { menu = true }
                    DropdownMenu(menu, { menu = false }, containerColor = T.panel) {
                        @Composable fun m(k: String, t: String, go: () -> Unit) = DropdownMenuItem({ Text(t, color = T.text) }, { menu = false; go() }, leadingIcon = { PIcon(k, T.sub, 22.dp) })
                        if (tab == 4) {
                            m("delete", ctr("Delete", "Sil")) { CtRec.picking = true }
                            m("prohibited", if (CtPhone.hideBlocked) ctr("Show blocked calls", "Engellenenleri göster") else ctr("Hide blocked calls", "Engellenenleri gizle")) { CtPhone.hideBlocked = !CtPhone.hideBlocked; CtPhone.save(ctx) }
                            m("eyeOff", if (CtPhone.hideOther) ctr("Show calls from other apps", "Diğer uygulamaların aramalarını göster") else ctr("Hide calls from other apps", "Diğer uygulamaların aramalarını gizle")) { CtPhone.hideOther = !CtPhone.hideOther; CtPhone.save(ctx) }
                        }
                        if (tab == 3 || tab == 4) m("histogram", ctr("Recap", "Özet")) { onStats() }
                        if (tab < 3) DropdownMenuItem({ Text(ctr("Import .vcf", "İçe aktar .vcf"), color = T.text) }, { menu = false; onImport() }, leadingIcon = { CtGlyph(Icons.Outlined.FileDownload, null, tint = T.sub) })
                        if (tab < 3) DropdownMenuItem({ Text(ctr("Export .vcf", "Dışa aktar .vcf"), color = T.text) }, { menu = false; onExport() }, leadingIcon = { CtGlyph(Icons.Outlined.FileUpload, null, tint = T.sub) })
                        if (tab < 3) DropdownMenuItem({ Text(ctr("Duplicates", "Yinelenenler"), color = T.text) }, { menu = false; onDupes() }, leadingIcon = { CtGlyph(Icons.Outlined.MergeType, null, tint = T.sub) })
                        DropdownMenuItem({ Text(ctr("Settings", "Ayarlar"), color = T.text) }, { menu = false; onSettings() }, leadingIcon = { CtGlyph(Icons.Outlined.Settings, null, tint = T.sub) })
                    }
                }
            }
            if (!ok) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                FilledTonalIconButton(onAsk, Modifier.size(72.dp)) { CtGlyph(Icons.Outlined.Contacts, null, Modifier.size(32.dp)) }
            } else when (tab) {
                0 -> {
                    CtList(list.filter { ctMatch(it, q) }, onOpen, true, if (ctOne && q.isBlank()) ({ CtContactsTop(list, onOpen) { tab = it } }) else null)
                }
                1 -> CtFavGrid(list.filter { it.starred && ctMatch(it, q) }, onOpen)
                3 -> CtKeypad(list, onOpen)
                4 -> CtRecents(list, onOpen, onHistory, q)
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = ctEnd)) {
                    items(groups, key = { it.id }) { g ->
                        Row(Modifier.fillMaxWidth().clickable { onGroup(g.id) }.padding(16.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).clip(CircleShape).background(ctAcc.copy(alpha = .2f)), contentAlignment = Alignment.Center) { CtGlyph(Icons.Outlined.Group, null, tint = ctAcc) }
                            Spacer(Modifier.width(16.dp))
                            Text(g.title, color = T.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            Text("${members[g.id]?.size ?: 0}", color = T.sub, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
    if (ctOne && !searching && ctSel.isEmpty() && !CtRec.picking) CtPhoneBar(tab, Modifier.align(Alignment.BottomCenter)) { tab = it }
    if (results) CtResults(q, tab, list, onOpen, { results = false })
    }
    if (newGroup) {
        var t by remember { mutableStateOf("") }
        com.umutk.pulse.WinAlert({ newGroup = false }, containerColor = T.panel, 
            text = { CtInput(t, { t = it }, ctr("Group", "Grup")) },
            confirmButton = { IconButton({ if (t.isNotBlank()) onNewGroup(t.trim()); newGroup = false }) { CtGlyph(Icons.Outlined.Check, null, tint = ctAcc) } },
            dismissButton = { IconButton({ newGroup = false }) { CtGlyph(Icons.Outlined.Close, null, tint = T.sub) } })
    }
}

/** Favourites as a 3-column grid of big photos with the name under each: a tap opens the contact. */
@Composable
private fun CtFavGrid(favs: List<CtContact>, onOpen: (Long) -> Unit) {
    if (favs.isEmpty()) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CtGlyph(Icons.Outlined.StarOutline, null, Modifier.size(48.dp), tint = T.sub) }; return }
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Fixed(3), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = ctEnd), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(favs.size, key = { favs[it].id }) { i ->
            val c = favs[i]
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { if (ctSel.isNotEmpty()) ctToggle(c.id) else onOpen(c.id) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                CtAvatar(c.photo, c.display, 76.dp)
                Text(c.label(), color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp))
            }
        }
    }
}

/** Name parts, numbers (digits only) and e-mail. */
internal fun ctMatch(c: CtContact, q: String): Boolean {
    val t = q.trim()
    if (t.isEmpty()) return true
    val d = t.filter(Char::isDigit)
    return c.display.contains(t, true) || c.label().contains(t, true) || c.given.contains(t, true) || c.family.contains(t, true) || c.emails.contains(t, true) ||
        (d.isNotEmpty() && d.length >= t.count { it.isLetterOrDigit() } && c.nums.filter(Char::isDigit).contains(d))
}

private fun ctHl(text: String, q: String): androidx.compose.ui.text.AnnotatedString = androidx.compose.ui.text.buildAnnotatedString {
    val t = q.trim(); val i = if (t.isEmpty()) -1 else text.indexOf(t, ignoreCase = true)
    if (i < 0) { append(text); return@buildAnnotatedString }
    append(text.substring(0, i))
    withStyle(androidx.compose.ui.text.SpanStyle(background = ctAcc.copy(alpha = .35f), fontWeight = FontWeight.SemiBold)) { append(text.substring(i, i + t.length)) }
    append(text.substring(i + t.length))
}

/** Full results page: every match with the match highlighted, call / message buttons. Recents tab searches the call log. */
@Composable
private fun CtResults(q: String, tab: Int, all: List<CtContact>, onOpen: (Long) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val call = rememberCtCaller()
    var calls by remember { mutableStateOf<List<CtCall>>(emptyList()) }
    LaunchedEffect(tab) { if (tab == 4) calls = withContext(Dispatchers.IO) { runCatching { ctLoadCalls(ctx) }.getOrDefault(emptyList()) } }
    class Hit(val id: Long?, val title: String, val sub: String, val num: String, val photo: String?)
    val hits = remember(q, tab, all, calls) {
        if (tab == 4) {
            val d = q.filter(Char::isDigit)
            calls.filter { (it.name ?: "").contains(q.trim(), true) || (d.isNotEmpty() && it.number.filter(Char::isDigit).contains(d)) }.map { c ->
                val k = all.firstOrNull { x -> x.nums.split('\n').any { p -> p.filter(Char::isDigit).takeLast(8).let { it.length >= 4 && it == c.number.filter(Char::isDigit).takeLast(8) } } }
                Hit(k?.id, k?.label() ?: c.name ?: c.number, c.number, c.number, k?.photo)
            }
        } else all.filter { (tab != 1 || it.starred) && ctMatch(it, q) }.map { c ->
            val d = q.filter(Char::isDigit)
            val sub = c.emails.lines().firstOrNull { it.contains(q.trim(), true) } ?: c.nums.lines().firstOrNull { d.isNotEmpty() && it.filter(Char::isDigit).contains(d) } ?: c.nums.substringBefore('\n')
            Hit(c.id, c.label(), sub, c.nums.substringBefore('\n').trim(), c.photo)
        }
    }
    Column(Modifier.fillMaxSize().background(ctPage).pointerInput(Unit) { detectTapGestures { } }) {
        CtTopBar(q, onBack)
        if (hits.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CtGlyph(Icons.Outlined.PersonOff, null, Modifier.size(48.dp), tint = T.sub) }
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(hits.size) { i ->
                val h = hits[i]
                Row(Modifier.fillMaxWidth().clickable { h.id?.let(onOpen) }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CtAvatar(h.photo, h.title, 40.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ctHl(h.title, q), color = T.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (h.sub.isNotBlank()) Text(ctHl(h.sub, q), color = T.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (h.num.isNotBlank()) {
                        CtIcon(Icons.Outlined.Sms, T.sub) { runCatching { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(h.num))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                        CtIcon(Icons.Outlined.Call, ctAcc) { call(h.num) }
                    }
                }
            }
        }
    }
}

private sealed interface CtRow { class H(val l: String) : CtRow; class C(val c: CtContact) : CtRow }

private val ctMsnBlue = Color(0xFF1E3C78)

/** Messenger-style buddy list (XP look): blue header with own tile + status, collapsible Favorites / Online / Offline. Status is only a decoration. */
@Composable
private fun CtMsnList(contacts: List<CtContact>, onOpen: (Long) -> Unit) {
    val sorted = remember(contacts, CtPrefs.sortBy, CtPrefs.firstFirst) { ctSorted(contacts) }
    fun st(c: CtContact) = (c.id % 4).toInt()
    val sections = listOf(
        ctr("Favorites", "Favoriler") to sorted.filter { it.starred },
        ctr("Online", "Çevrimiçi") to sorted.filter { !it.starred && st(it) < 3 },
        ctr("Offline", "Çevrimdışı") to sorted.filter { !it.starred && st(it) == 3 })
    val closed = remember { mutableStateListOf<String>() }
    val dot = listOf(Color(0xFF3FB950), Color(0xFFE5484D), Color(0xFFF0A30A), Color(0xFF9AA0A6))
    val word = listOf("", ctr(" (Busy)", " (Meşgul)"), ctr(" (Away)", " (Uzakta)"), "")
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = ctEnd)) {
        item {
            Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFFEAF3FD), Color(0xFFC9DDF5)))).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(3.dp)).border(2.dp, Color(0xFF7F9DB9), RoundedCornerShape(3.dp)).background(Brush.verticalGradient(listOf(Color(0xFF8DBBF0), Color(0xFF2C62BC)))), contentAlignment = Alignment.Center) {
                    PIcon("users", Color.White, 28.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(ctr("Contacts", "Kişiler"), color = ctMsnBlue, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(dot[0]))
                        Text(" " + ctr("Available", "Müsait") + "  ${contacts.size}", color = ctMsnBlue.copy(alpha = .75f), fontSize = 12.sp)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF7F9DB9)))
        }
        sections.forEach { (name, list) ->
            if (list.isEmpty()) return@forEach
            val open = name !in closed
            item(key = "h$name") {
                Row(Modifier.fillMaxWidth().clickable { if (open) closed.add(name) else closed.remove(name) }.padding(start = 10.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (open) "\u25BE " else "\u25B8 ", color = ctMsnBlue, fontSize = 13.sp)
                    Text("$name (${list.size})", color = ctMsnBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (open) items(list, key = { "$name${it.id}" }) { c ->
                val s = if (c.starred) c.id.toInt().and(1) * 2 else st(c)
                Row(Modifier.fillMaxWidth().clickable { onOpen(c.id) }.padding(start = 22.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp)) {
                        CtAvatar(c.photo, c.display, 34.dp)
                        Box(Modifier.align(Alignment.BottomEnd).size(12.dp).clip(CircleShape).background(Color.White).padding(2.dp).clip(CircleShape).background(dot[s]))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(c.label(), color = if (s == 3) T.sub else T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                    Text(word[s], color = T.sub, fontSize = 12.sp, maxLines = 1)
                    Spacer(Modifier.weight(1f))
                    if (c.starred) CtGlyph(Icons.Outlined.Star, null, Modifier.size(14.dp), tint = dot[2])
                }
            }
        }
    }
}

@Composable
private fun CtList(contacts: List<CtContact>, onOpen: (Long) -> Unit, letters: Boolean, top: (@Composable () -> Unit)? = null) {
    val ctx = LocalContext.current
    val call = rememberCtCaller()
    val rows = remember(contacts, CtPrefs.sortBy, CtPrefs.firstFirst) {
        val out = ArrayList<CtRow>(); var last = ""
        for (c in ctSorted(contacts)) { val l = ctLetter(c); if (letters && l != last) { out.add(CtRow.H(l)); last = l }; out.add(CtRow.C(c)) }
        out
    }
    if (rows.isEmpty()) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CtGlyph(Icons.Outlined.PersonOff, null, Modifier.size(48.dp), tint = T.sub) }; return }
    if (ctL == "xp" && letters) { CtMsnList(contacts, onOpen); return }
    val st = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val heads = rows.mapIndexedNotNull { i, r -> if (r is CtRow.H) r.l to i + (if (top != null) 1 else 0) + (if (ctL == "win95" && letters) 1 else 0) else null }
    // a tap opens a small row of actions under the contact (call, message, details); a second tap closes it
    var openRow by remember { mutableStateOf<Long?>(null) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), st, contentPadding = PaddingValues(bottom = ctEnd)) {
            if (top != null) item(key = "top") { top() }
            if (ctL == "win95" && letters) item {
                Row(Modifier.fillMaxWidth().background(ctPage).border(1.dp, T.line).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text(ctr("Name", "Ad"), color = T.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${contacts.size}", color = T.sub, fontSize = 12.sp)
                }
            }
            items(rows.size) { i ->
                val l = ctL
                when (val r = rows[i]) {
                    is CtRow.H -> when (l) {
                        "win10" -> Box(Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp).size(32.dp).background(ctAcc), contentAlignment = Alignment.Center) { Text(r.l, color = onAccent(ctAcc), fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                        "win7" -> Text(r.l, color = Color(0xFF1E395B), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFFF2F8FE), Color(0xFFD5E4F5)))).padding(start = 16.dp, top = 3.dp, bottom = 3.dp))
                        "win95" -> Text(r.l, color = T.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().background(ctPage).padding(start = 8.dp, top = 1.dp, bottom = 1.dp))
                        else -> if (ctOne) Text(r.l, color = T.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 28.dp, top = 16.dp, bottom = 6.dp)) else Text(r.l, color = ctAcc, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 4.dp))
                    }
                    is CtRow.C -> Column(Modifier.fillMaxWidth()) {
                        val small = l == "win95"
                        val deco = if (l == "win11") Modifier.padding(horizontal = 8.dp, vertical = 1.dp).clip(RoundedCornerShape(8.dp)).background(T.panel) else if (ctOne) {
                            // the people of one letter share a card
                            val up = if (i == 0 || rows[i - 1] is CtRow.H) 26.dp else 0.dp; val low = if (i == rows.lastIndex || rows[i + 1] is CtRow.H) 26.dp else 0.dp
                            Modifier.padding(start = 10.dp, end = if (letters) 26.dp else 10.dp).clip(RoundedCornerShape(up, up, low, low))
                        } else Modifier
                        // the row slides with the finger: green with a phone when it goes right (call), blue with a message when it goes left; let go far enough and it does it
                        val off = remember(r.c.id) { androidx.compose.animation.core.Animatable(0f) }
                        val num = r.c.nums.substringBefore('\n').trim()
                        val open = openRow == r.c.id && num.isNotEmpty()
                        val face = if (ctOne) ctCard else if (l == "win11") T.panel else ctPage
                        // the contact and its actions are one surface: the row, a hair line and the actions under it share the row's shape and colour
                        Column(Modifier.fillMaxWidth().then(deco).background(face)) {
                        Box(Modifier.fillMaxWidth()) {
                            val x = off.value
                            if (x != 0f) {
                                val k = (kotlin.math.abs(x) / 160f).coerceIn(0f, 1f)
                                Box(Modifier.matchParentSize().background(if (x > 0) Color(0xFF2E9E4F) else Color(0xFF1E88E5)).padding(horizontal = 24.dp), contentAlignment = if (x > 0) Alignment.CenterStart else Alignment.CenterEnd) {
                                    CtGlyph(if (x > 0) Icons.Outlined.Call else Icons.Outlined.Message, null, Modifier.size((20 + 10 * k).dp).graphicsLayer { alpha = .4f + .6f * k }, tint = Color.White)
                                }
                            }
                            Row(Modifier.fillMaxWidth().graphicsLayer { translationX = off.value }.background(face).then(if (r.c.id in ctSel) Modifier.background(ctAcc.copy(alpha = .18f)) else Modifier)
                                .pointerInput(r.c.id) { detectTapGestures(onLongPress = { ctToggle(r.c.id) }, onTap = { if (ctSel.isNotEmpty()) ctToggle(r.c.id) else if (num.isEmpty()) onOpen(r.c.id) else openRow = if (openRow == r.c.id) null else r.c.id }) }
                                .pointerInput(r.c.id) {
                                    // a full swipe: more than half of the row, so a small slide of the finger never calls or writes
                                    val need = size.width * .55f
                                    // a dead zone: the row does not move until the finger has gone 32 dp sideways, so scrolling the list never shakes the rows
                                    val dead = 32.dp.toPx()
                                    var raw = 0f
                                    detectHorizontalDragGestures(onDragStart = { raw = 0f }, onDragEnd = {
                                        val d = off.value
                                        scope.launch { off.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = .7f, stiffness = 300f)) }
                                        if (num.isNotEmpty() && d > need) call(num)
                                        else if (num.isNotEmpty() && d < -need) runCatching { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(num))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                    }, onDragCancel = { scope.launch { off.animateTo(0f) } }) { change, d ->
                                        raw += d
                                        if (kotlin.math.abs(raw) < dead) return@detectHorizontalDragGestures
                                        change.consume(); scope.launch { off.snapTo(((raw - kotlin.math.sign(raw) * dead) * .85f).coerceIn(-size.width * .7f, size.width * .7f)) }
                                    }
                                }.padding(start = if (small) 8.dp else 16.dp, end = if (letters) 28.dp else 16.dp, top = if (small) 2.dp else 8.dp, bottom = if (small) 2.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                CtAvatar(r.c.photo, r.c.display, if (small) 20.dp else 44.dp)
                                Spacer(Modifier.width(if (small) 8.dp else 16.dp))
                                Text(r.c.label(), color = T.text, fontSize = if (small) 13.sp else 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (r.c.starred && letters) CtGlyph(Icons.Outlined.Star, null, Modifier.size(16.dp), tint = ctAcc)
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(open) {
                            Row(Modifier.fillMaxWidth().padding(start = if (small) 28.dp else 60.dp, end = if (letters) 20.dp else 8.dp, bottom = if (small) 2.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                @Composable fun act(k: String, tint: Color, onClick: () -> Unit) =
                                    Box(Modifier.weight(1f).height(if (small) 28.dp else 44.dp).clip(if (T.material) RoundedCornerShape(22.dp) else RoundedCornerShape(ctRadius)).clickable { openRow = null; onClick() }, contentAlignment = Alignment.Center) { PIcon(k, tint, if (small) 16.dp else 24.dp) }
                                act("phone", if (T.material) CT_GREEN else ctAcc) { call(num) }
                                act("chat", if (T.material) CT_BLUE else ctAcc) { ctWrite(ctx, num) }
                                if (ctCanVideo(ctx)) act("video", ctAcc) { ctVideo(ctx, num) }
                                act("info", T.sub) { onOpen(r.c.id) }
                            }
                        }
                        if (ctOne && i < rows.lastIndex && rows[i + 1] is CtRow.C) Box(Modifier.fillMaxWidth().padding(start = 76.dp, end = 16.dp).height(1.dp).background(T.line.copy(alpha = .35f)))
                        }
                    }
                }
            }
        }
        if (letters && heads.size > 1) {
            var h by remember { mutableStateOf(1) }
            // the letter under the finger, shown big in a bubble beside the bar while it is dragged
            var bubble by remember { mutableStateOf<String?>(null) }
            var bubbleY by remember { mutableStateOf(0f) }
            fun pick(y: Float) { val k = ((y / h) * heads.size).toInt().coerceIn(0, heads.size - 1); bubble = heads[k].first; bubbleY = y.coerceIn(0f, h.toFloat()); scope.launch { st.scrollToItem(heads[k].second) } }
            val dens = androidx.compose.ui.platform.LocalDensity.current
            bubble?.let { b ->
                Box(Modifier.align(Alignment.TopEnd).padding(end = 44.dp).offset { androidx.compose.ui.unit.IntOffset(0, (bubbleY + with(dens) { 8.dp.toPx() } - with(dens) { 32.dp.toPx() }).toInt()) }
                    .size(64.dp).clip(CircleShape).background(ctAcc), contentAlignment = Alignment.Center) {
                    Text(b, color = onAccent(ctAcc), fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Column(Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 8.dp).width(26.dp).onSizeChanged { h = it.height.coerceAtLeast(1) }
                .pointerInput(heads) { detectTapGestures(onPress = { pick(it.y); tryAwaitRelease(); bubble = null }) }
                .pointerInput(heads) { detectVerticalDragGestures(onDragStart = { pick(it.y) }, onDragEnd = { bubble = null }, onDragCancel = { bubble = null }) { c, _ -> pick(c.position.y) } },
                verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                heads.forEach { Text(it.first, color = T.sub, fontSize = 10.sp) }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------------------ detail

@Composable
private fun CtDetailScreen(id: Long, groups: List<CtGroup>, onBack: () -> Unit, onEdit: (Long) -> Unit, onCustom: (Long) -> Unit, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var rev by remember { mutableStateOf(0) }
    var d by remember { mutableStateOf<CtDetail?>(null) }
    LaunchedEffect(id, rev) { d = withContext(Dispatchers.IO) { ctLoadDetails(ctx, setOf(id)).firstOrNull() } }
    var pickGroup by remember { mutableStateOf(false) }
    val binAngle = remember { androidx.compose.animation.core.Animatable(0f) }
    var deleting by remember { mutableStateOf(false) }
    fun go(i: Intent) { runCatching { ctx.startActivity(ctDialerFirst(ctx, i).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    val c = d
    if (c == null) { CtTopBar("", onBack); return }
    val name = CtContact(c.id, c.display, c.given, c.family, c.starred, c.photo, "", c.prefix, c.middle, c.suffix).label()
    val bg = remember(c.lookup, rev) { ctBgAll(ctx)[c.lookup] }
    val st = remember(c.lookup, rev) { ctStyleGet(ctx, c.lookup) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        CtTopBar("", onBack) {
            // 40 dp targets: six icons plus the back button fit a 360 dp phone with room to spare, the bin stays on the right
            val bs = Modifier.size(40.dp)
            CtIcon(if (c.starred) Icons.Outlined.Star else Icons.Outlined.StarOutline, if (c.starred) ctAcc else T.text, bs) { scope.launch { withContext(Dispatchers.IO) { ctSetStar(ctx, id, !c.starred) }; rev++; onChanged() } }
            CtIcon(Icons.Outlined.Tune, modifier = bs) { onCustom(id) }
            CtIcon(Icons.Outlined.Edit, modifier = bs) { onEdit(id) }
            CtIcon(Icons.Outlined.Share, modifier = bs) {
                go(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/x-vcard").putExtra(Intent.EXTRA_TEXT, ctVcf(listOf(c))), null))
            }
            CtBinButton(binAngle.value) {
                if (!deleting) {
                    deleting = true
                    scope.launch {
                        binAngle.animateTo(-25f, androidx.compose.animation.core.tween(250))
                        withContext(Dispatchers.IO) { ctDelete(ctx, id) }
                        onChanged(); onBack()
                    }
                }
            }
        }
        val l = ctL
        val fill = when (l) {
            "xp" -> Modifier.background(Brush.verticalGradient(listOf(Color(0xFFD6E6FA), Color.White)))
            "win7" -> Modifier.background(Brush.verticalGradient(listOf(Color(0xFFCFE3F7), Color(0xFFEEF5FC))))
            "win10" -> Modifier.background(ctAcc)
            "win95" -> Modifier.border(2.dp, T.line)
            "win11" -> Modifier.padding(12.dp, 4.dp).clip(RoundedCornerShape(12.dp)).background(T.panel)
            else -> Modifier
        }
        val hf = if (bg != null) Color.White else if (l == "win10") onAccent(ctAcc) else if (l == "xp" || l == "win7") ctMsnBlue else T.text
        // no call background: the contact photo, blurred and darkened, is the hero
        val heroPhoto by produceState<Bitmap?>(null, c.photo, bg) { value = if (bg == null && c.photo != null) withContext(Dispatchers.IO) { runCatching { ctBestPhoto(ctx, c) }.getOrNull() } else null }
        val hero = bg != null || heroPhoto != null
        // a photo with enough in it is shown whole and sharp across the screen; a tiny one stays a small round, never blown up
        val big = heroPhoto?.takeIf { minOf(it.width, it.height) >= 300 }
        var look by remember { mutableStateOf(false) }
        if (look) heroPhoto?.let { hp -> androidx.compose.ui.window.Dialog({ look = false }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color.Black).clickable { look = false }) { Image(hp.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                // the picture as it is kept (WhatsApp's full one once it was fetched), into the gallery
                Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 22.dp).size(54.dp).clip(CircleShape).background(Color(0x99202226)).clickable { scope.launch { val ok = withContext(Dispatchers.IO) { ctPhotoToGallery(ctx, hp, name) }; ctx.toast(if (ok) ctr("Saved", "Kaydedildi") else ctr("Failed", "Başarısız")) } }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("save", Color.White, 25.dp) } }
        } }
        Box(Modifier.fillMaxWidth()) {
        if (bg != null) { CtBgView(bg, Modifier.matchParentSize()); Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .35f))) }
        else heroPhoto?.let { hp -> val hb = androidx.compose.runtime.remember(hp) { hp.asImageBitmap() }; if (big != null) {
            Image(hb, null, Modifier.matchParentSize().clickable { look = true }, contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(.45f to Color.Transparent, 1f to Color.Black.copy(alpha = .75f))))
        } else { Box(Modifier.matchParentSize().clipToBounds()) { com.umutk.pulse.features.SoftArt(hb, 24.dp, Modifier.fillMaxSize()) }; Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .5f))) } }
        Column(Modifier.fillMaxWidth().then(if (hero) Modifier else fill).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (big != null) Spacer(Modifier.height(300.dp))
            else Box(Modifier.then(if (heroPhoto != null) Modifier.clickable { look = true } else Modifier)) { CtAvatar(c.photo, name, if (l == "win95") 72.dp else 112.dp, heroPhoto) }
            Spacer(Modifier.height(12.dp))
            Text(name, color = if (st.color != 0) Color(st.color) else if (hero) Color.White else hf, fontSize = if (st.size > 0) st.size.sp else if (l == "win95") 18.sp else 24.sp,
                fontWeight = if (st.bold) FontWeight.Bold else FontWeight.SemiBold, fontStyle = if (st.italic) androidx.compose.ui.text.font.FontStyle.Italic else null, fontFamily = ctFont(st.fam))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val p = c.phones.firstOrNull(); val m = c.emails.firstOrNull()
                if (p != null) {
                    CtAction(Icons.Outlined.Call) { go(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(p.value)))) }
                    CtAction(Icons.Outlined.Sms) { go(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(p.value)))) }
                }
                if (m != null) CtAction(Icons.Outlined.Email) { go(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + m.value))) }
                // the chat apps on the phone, straight to this contact (WhatsApp's chat; Beeper with the number)
                if (p != null) {
                    val wa = remember { listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { ctInstalled(ctx, it) } }
                    if (wa != null) CtAction(Icons.Outlined.Chat) { go(Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=" + p.value.filter { it.isDigit() })).setPackage(wa)) }
                    if (remember { ctInstalled(ctx, "com.beeper.android") }) CtAction(Icons.Outlined.Forum) { go(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(p.value))).setPackage("com.beeper.android")) }
                }
                if (groups.isNotEmpty() && c.raws.isNotEmpty()) CtAction(Icons.Outlined.Group) { pickGroup = true }
            }
        }
        }
        CtBgCard(bg, c.lookup, id, onCustom, go = ::go)
        if (c.nick.isNotBlank()) CtInfo(Icons.Outlined.Badge, c.nick, null, null)
        c.phones.forEach { p ->
            CtInfo(Icons.Outlined.Call, p.value, ctTypeLabel(0, p.type), { go(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(p.value)))) }) {
                CtIcon(Icons.Outlined.Sms, ctAcc) { go(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(p.value)))) }
            }
        }
        c.emails.forEach { e -> CtInfo(Icons.Outlined.Email, e.value, ctTypeLabel(1, e.type), { go(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + e.value))) }) }
        c.addrs.forEach { a -> CtInfo(Icons.Outlined.Place, a.value, ctTypeLabel(2, a.type), { go(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(a.value)))) }) }
        if (c.birthday.isNotBlank()) CtInfo(Icons.Outlined.Cake, c.birthday, null, null)
        if (c.note.isNotBlank()) CtInfo(Icons.Outlined.EditNote, c.note, null, null)
        val gs = groups.filter { it.id in c.groups }
        if (gs.isNotEmpty()) CtInfo(Icons.Outlined.Group, gs.joinToString(", ") { it.title }, null, null)
        // the calls with this contact (any of its numbers, matched by the last 8 digits), newest first, when the call log may be read
        val tails = c.phones.map { it.value.filter(Char::isDigit).takeLast(8) }.filter { it.length >= 4 }.toSet()
        val hist by produceState(emptyList<CtCall>(), c.id, tails) {
            value = if (tails.isEmpty() || ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) emptyList()
                else withContext(Dispatchers.IO) { ctLoadCalls(ctx).filter { it.number.filter(Char::isDigit).takeLast(8) in tails }.take(12) }
        }
        if (hist.isNotEmpty()) {
            Text(ctr("Calls", "Aramalar"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 2.dp))
            val fmt = remember { java.text.SimpleDateFormat("d MMM, HH:mm", java.util.Locale.getDefault()) }
            hist.forEach { h ->
                val missed = h.type == 3 || h.type == 5 || h.type == 6
                CtInfo(when (h.type) { 2 -> Icons.Outlined.CallMade; 1 -> Icons.Outlined.CallReceived; else -> Icons.Outlined.CallMissed }, fmt.format(java.util.Date(h.date)),
                    h.number + if (missed) "  ·  " + ctr("missed", "cevapsız") else "", { go(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(h.number)))) })
            }
        }
    }
    if (pickGroup) com.umutk.pulse.WinAlert({ pickGroup = false }, containerColor = T.panel, 
        text = {
            Column {
                groups.forEach { g ->
                    val on = g.id in c.groups
                    Row(Modifier.fillMaxWidth().clickable {
                        scope.launch { withContext(Dispatchers.IO) { ctSetGroup(ctx, c.raws[0], g.id, !on) }; rev++; onChanged() }
                    }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        PCheck(on, { scope.launch { withContext(Dispatchers.IO) { ctSetGroup(ctx, c.raws[0], g.id, it) }; rev++; onChanged() } })
                        Text(g.title, color = T.text)
                    }
                }
            }
        }, confirmButton = { IconButton({ pickGroup = false }) { CtGlyph(Icons.Outlined.Check, null, tint = ctAcc) } })
}

/** Preview of the call background with share / save / open-in-Samsung. Samsung and Google keep theirs in private storage: no import, no direct send. */
@Composable
private fun CtBgCard(bg: CtBg?, lookup: String, id: Long, onCustom: (Long) -> Unit, go: (Intent) -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CtBgThumb(bg, 56.dp, Modifier.clickable { onCustom(id) })
            Spacer(Modifier.width(12.dp))
            Text(ctr("Call background", "Arama arka planı"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (bg != null) {
                CtIcon(Icons.Outlined.Share, ctAcc) {
                    val u = ctBgUri(ctx, bg); val mime = if (bg.video) "video/*" else "image/*"
                    go(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).also { it.clipData = android.content.ClipData.newRawUri("", u) }, null))
                }
                CtIcon(Icons.Outlined.SaveAlt, ctAcc) { ctx.toast(if (ctBgToGallery(ctx, bg)) ctr("Saved to gallery", "Galeriye kaydedildi") else ctr("Failed", "Başarısız")) }
            }
            CtIcon(Icons.Outlined.OpenInNew, T.sub) {
                val uri = android.content.ContentUris.withAppendedId(android.provider.ContactsContract.Contacts.CONTENT_URI, id)
                val ok = listOf("com.samsung.android.app.contacts", "com.samsung.android.dialer", "com.samsung.contacts").any { pkg ->
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_EDIT).setDataAndType(uri, android.provider.ContactsContract.Contacts.CONTENT_ITEM_TYPE).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
                }
                if (!ok) ctx.toast(ctr("Samsung Contacts not found", "Samsung Kişiler yok"))
            }
        }
    }
}

@Composable
private fun CtAction(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val w10 = ctL == "win10"
    Box(Modifier.size(56.dp).clip(RoundedCornerShape(ctRadius + 4.dp)).background(if (w10) Color.White.copy(alpha = .25f) else ctAcc.copy(alpha = .16f)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        CtGlyph(icon, null, tint = if (w10) onAccent(ctAcc) else ctAcc)
    }
}

@Composable
private fun CtInfo(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, sub: String?, onClick: (() -> Unit)?, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        CtGlyph(icon, null, tint = T.sub)
        Spacer(Modifier.width(24.dp))
        Column(Modifier.weight(1f)) {
            Text(text, color = T.text, fontSize = 16.sp)
            if (sub != null) Text(sub, color = T.sub, fontSize = 13.sp)
        }
        trailing?.invoke()
    }
}

// ------------------------------------------------------------------------------------------------------------ edit

@Composable
private fun CtMulti(kind: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, items: SnapshotStateList<CtField>) {
    val kb = when (kind) { 0 -> KeyboardType.Phone; 1 -> KeyboardType.Email; else -> KeyboardType.Text }
    items.forEachIndexed { i, f ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            CtGlyph(icon, null, tint = if (i == 0) T.sub else Color.Transparent)
            Spacer(Modifier.width(12.dp))
            CtInput(f.value, { items[i] = f.copy(value = it) }, label, Modifier.weight(1f), kb, single = kind != 2, words = kind == 2)
            Spacer(Modifier.width(6.dp))
            Box(Modifier.clip(RoundedCornerShape(ctRadius)).border(1.dp, T.line, RoundedCornerShape(ctRadius)).clickable {
                val ts = ctTypes(kind); items[i] = f.copy(type = ts[(ts.indexOf(f.type) + 1) % ts.size])
            }.padding(8.dp, 6.dp)) { Text(ctTypeLabel(kind, f.type), color = T.text, fontSize = 12.sp) }
            IconButton({ items.removeAt(i) }) { CtGlyph(Icons.Outlined.Close, null, tint = T.sub) }
        }
    }
    TextButton({ items.add(CtField(ctTypes(kind)[0], "")) }) { CtGlyph(Icons.Outlined.Add, null, tint = ctAcc); Spacer(Modifier.width(4.dp)); Text(label, color = ctAcc) }
}

@Composable
private fun CtEditScreen(id: Long, seed: CtDetail?, onBack: () -> Unit, onSaved: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var base by remember { mutableStateOf<CtDetail?>(seed) }
    var ready by remember { mutableStateOf(id == 0L) }
    LaunchedEffect(id) { if (id != 0L) { base = withContext(Dispatchers.IO) { ctLoadDetails(ctx, setOf(id)).firstOrNull() }; ready = true } }
    if (!ready) { CtTopBar("", onBack); return }
    val b = base
    var given by remember { mutableStateOf(b?.given ?: "") }
    var family by remember { mutableStateOf(b?.family ?: "") }
    var prefix by remember { mutableStateOf(b?.prefix ?: "") }
    var middle by remember { mutableStateOf(b?.middle ?: "") }
    var suffix by remember { mutableStateOf(b?.suffix ?: "") }
    var nick by remember { mutableStateOf(b?.nick ?: "") }
    var org by remember { mutableStateOf(b?.org ?: "") }
    var bday by remember { mutableStateOf(b?.birthday ?: "") }
    var note by remember { mutableStateOf(b?.note ?: "") }
    val phones = remember { mutableStateListOf<CtField>().apply { addAll(b?.phones ?: listOf(CtField(2, ""))) } }
    val emails = remember { mutableStateListOf<CtField>().apply { addAll(b?.emails ?: emptyList()) } }
    val addrs = remember { mutableStateListOf<CtField>().apply { addAll(b?.addrs ?: emptyList()) } }
    var newPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var clearPhoto by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.GetContent()) { u ->
        if (u != null) scope.launch { newPhoto = withContext(Dispatchers.IO) { ctPhotoBitmap(ctx, u) }; clearPhoto = false }
    }
    val can = given.isNotBlank() || family.isNotBlank() || prefix.isNotBlank() || middle.isNotBlank() || suffix.isNotBlank() || phones.any { it.value.isNotBlank() } || emails.any { it.value.isNotBlank() }
    Column(Modifier.fillMaxSize().imePadding()) {
        CtTopBar(if (id == 0L) ctr("New", "Yeni") else ctr("Edit", "Düzenle"), onBack) {
            IconButton({
                val d = CtDetail(id, b?.raws ?: emptyList(), "", given.trim(), family.trim(), org.trim(), b?.starred ?: false, null,
                    phones.toList(), emails.toList(), addrs.toList(), bday.trim(), note.trim(), emptySet(), prefix.trim(), middle.trim(), suffix.trim(), nick.trim())
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { ctSave(ctx, d, newPhoto?.let { ctJpeg(it) }, clearPhoto) }
                    if (ok) onSaved() else ctx.toast(ctr("Failed", "Başarısız"))
                }
            }, enabled = can) { CtGlyph(Icons.Outlined.Check, null, tint = if (can) ctAcc else T.sub) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clickable { pick.launch("image/*") }) {
                    CtAvatar(if (clearPhoto) null else b?.photo, (given + family).ifBlank { "+" }, 96.dp, newPhoto)
                    Box(Modifier.align(Alignment.BottomEnd).size(30.dp).clip(CircleShape).background(ctAcc), contentAlignment = Alignment.Center) { CtGlyph(Icons.Outlined.PhotoCamera, null, Modifier.size(16.dp), tint = onAccent(ctAcc)) }
                }
                if (newPhoto != null || (b?.photo != null && !clearPhoto)) IconButton({ newPhoto = null; clearPhoto = true }) { CtGlyph(Icons.Outlined.Delete, null, tint = T.sub) }
            }
            // an extra name field shows when its switch is on or the contact already has a value
            // name fields: one framed box each, label above, same as the phone field
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (CtPrefs.showPrefix || !b?.prefix.isNullOrBlank()) CtInput(prefix, { prefix = it }, ctr("Name prefix", "Ön ek"), Modifier.fillMaxWidth(), words = true)
                CtInput(given, { given = it }, ctr("First name", "Ad"), Modifier.fillMaxWidth(), words = true)
                if (CtPrefs.showMiddle || !b?.middle.isNullOrBlank()) CtInput(middle, { middle = it }, ctr("Middle name", "İkinci ad"), Modifier.fillMaxWidth(), words = true)
                CtInput(family, { family = it }, ctr("Surname", "Soyad"), Modifier.fillMaxWidth(), words = true)
                if (CtPrefs.showSuffix || !b?.suffix.isNullOrBlank()) CtInput(suffix, { suffix = it }, ctr("Name suffix", "Son ek"), Modifier.fillMaxWidth(), words = true)
            }
            if (CtPrefs.showNick || !b?.nick.isNullOrBlank()) CtInput(nick, { nick = it }, ctr("Nickname", "Takma ad"), Modifier.fillMaxWidth(), words = true)
            if (!b?.lookup.isNullOrBlank()) CtBgRow(b!!.lookup)
            CtMulti(0, Icons.Outlined.Call, ctr("Phone", "Telefon"), phones)
            CtMulti(1, Icons.Outlined.Email, ctr("Email", "E-posta"), emails)
            CtMulti(2, Icons.Outlined.Place, ctr("Address", "Adres"), addrs)
            CtInput(bday, { bday = it }, ctr("Birthday", "Doğum günü"), Modifier.fillMaxWidth(), trailing = {
                IconButton({
                    val p = bday.split('-').mapNotNull { it.toIntOrNull() }
                    val (y, m, dd) = if (p.size == 3) Triple(p[0], p[1] - 1, p[2]) else Triple(1990, 0, 1)
                    DatePickerDialog(ctx, { _, yy, mm, d2 -> bday = "%04d-%02d-%02d".format(yy, mm + 1, d2) }, y, m, dd).show()
                }) { CtGlyph(Icons.Outlined.Cake, null, tint = ctAcc) }
            })
            CtInput(note, { note = it }, ctr("Notes", "Not"), Modifier.fillMaxWidth(), single = false)
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ------------------------------------------------------------------------------------------------------------ call background

/** Still image or looping muted video, scaled to fill (centre crop). */
@Composable
internal fun CtBgView(bg: CtBg, modifier: Modifier) {
    val ctx = LocalContext.current
    if (!bg.video) {
        val img by produceState<Bitmap?>(null, bg.path) { value = withContext(Dispatchers.IO) { ctBgThumb(ctx, bg) } }
        Box(modifier.background(Color.Black)) { img?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
        return
    }
    val player = remember(bg.path) { arrayOfNulls<android.media.MediaPlayer>(1) }
    DisposableEffect(bg.path) { onDispose { runCatching { player[0]?.release() }; player[0] = null } }
    AndroidView({ c ->
        android.view.TextureView(c).apply {
            fun fit(mp: android.media.MediaPlayer, w: Int, h: Int) {
                if (mp.videoWidth <= 0 || mp.videoHeight <= 0 || w <= 0 || h <= 0) return
                val va = mp.videoWidth.toFloat() / mp.videoHeight; val ta = w.toFloat() / h
                setTransform(android.graphics.Matrix().apply { setScale(if (va > ta) va / ta else 1f, if (va > ta) 1f else ta / va, w / 2f, h / 2f) })
            }
            surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                    runCatching {
                        val mp = android.media.MediaPlayer()
                        player[0] = mp
                        mp.setDataSource(bg.path); mp.setSurface(android.view.Surface(st)); mp.isLooping = true; mp.setVolume(0f, 0f)
                        mp.setOnPreparedListener { fit(it, width, height); it.start() }
                        mp.prepareAsync()
                    }
                }
                override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) { player[0]?.let { fit(it, w, h) } }
                override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean { runCatching { player[0]?.release() }; player[0] = null; return true }
                override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) {}
            }
        }
    }, modifier.background(Color.Black))
}

@Composable
private fun CtBgThumb(bg: CtBg?, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val img by produceState<Bitmap?>(null, bg?.path) { value = bg?.let { withContext(Dispatchers.IO) { ctBgThumb(ctx, it) } } }
    Box(modifier.size(size).clip(RoundedCornerShape(ctRadius)).background(T.panel).border(1.dp, T.line, RoundedCornerShape(ctRadius)), contentAlignment = Alignment.Center) {
        val b = img
        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else CtGlyph(Icons.Outlined.Wallpaper, null, tint = T.sub)
        if (bg?.video == true) CtGlyph(Icons.Outlined.Videocam, null, Modifier.align(Alignment.BottomEnd).padding(2.dp).size(18.dp), tint = Color.White)
    }
}

/** Call background of one contact: preview, pick a photo or video, remove. Saved at once. */
@Composable
private fun CtBgRow(lookup: String, onChange: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var rev by remember { mutableStateOf(0) }
    val bg = remember(lookup, rev) { ctBgAll(ctx)[lookup] }
    val pick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.PickVisualMedia()) { u ->
        if (u != null) scope.launch {
            if (!withContext(Dispatchers.IO) { ctBgSet(ctx, lookup, u) }) ctx.toast(ctr("Failed", "Başarısız"))
            rev++; onChange()
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CtGlyph(Icons.Outlined.Wallpaper, null, tint = T.sub)
        Spacer(Modifier.width(12.dp))
        CtBgThumb(bg, 64.dp, Modifier.clickable { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) })
        Spacer(Modifier.weight(1f))
        if (bg != null) IconButton({ ctBgClear(ctx, lookup); rev++; onChange() }) { CtGlyph(Icons.Outlined.Delete, null, tint = T.sub) }
    }
}

// ------------------------------------------------------------------------------------------------------------ customise

private fun ctFont(i: Int): androidx.compose.ui.text.font.FontFamily? = when (i) {
    1 -> androidx.compose.ui.text.font.FontFamily.Serif; 2 -> androidx.compose.ui.text.font.FontFamily.Monospace; 3 -> androidx.compose.ui.text.font.FontFamily.Cursive
    4 -> androidx.compose.ui.text.font.FontFamily(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL)); else -> null
}

/** Per-contact customise screen: live preview card (call background, photo, name in the chosen style) plus background, photo, font, size, bold / italic, colour. */
@Composable
private fun CtCustomScreen(id: Long, onBack: () -> Unit, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var rev by remember { mutableStateOf(0) }
    var d by remember { mutableStateOf<CtDetail?>(null) }
    LaunchedEffect(id, rev) { d = withContext(Dispatchers.IO) { ctLoadDetails(ctx, setOf(id)).firstOrNull() } }
    val c = d
    if (c == null) { CtTopBar("", onBack); return }
    var st by remember(c.lookup) { mutableStateOf(ctStyleGet(ctx, c.lookup)) }
    var bgRev by remember { mutableStateOf(0) }
    val bg = remember(c.lookup, bgRev) { ctBgAll(ctx)[c.lookup] }
    fun upd(n: CtStyle) { st = n; ctStyleSet(ctx, c.lookup, n); onChanged() }
    fun photo(b: Bitmap?) = scope.launch {
        val ok = withContext(Dispatchers.IO) { ctSetPhoto(ctx, c.raws, b?.let { ctJpeg(ctSquare(it)) }) }
        if (!ok) ctx.toast(ctr("Failed", "Başarısız")); rev++; onChanged()
    }
    val pick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.GetContent()) { u -> if (u != null) scope.launch { photo(withContext(Dispatchers.IO) { ctPhotoBitmap(ctx, u) }) } }
    val shoot = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { b -> if (b != null) photo(b) }
    val name = CtContact(c.id, c.display, c.given, c.family, c.starred, c.photo, "", c.prefix, c.middle, c.suffix).label()
    Column(Modifier.fillMaxSize()) {
        CtTopBar(ctr("Call background", "Arama arka planı"), onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // preview drawn as the incoming call screen: background, photo, name in the chosen style, number, answer / decline
            val ink = if (bg != null) Color.White else T.text
            Box(Modifier.fillMaxWidth().height(400.dp).clip(RoundedCornerShape(ctRadius + 6.dp)).background(T.panel)) {
                if (bg != null) { CtBgView(bg, Modifier.matchParentSize()); Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .35f))) }
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.weight(1f))
                    CtAvatar(c.photo, name, 96.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(name, color = if (st.color != 0) Color(st.color) else ink, fontSize = (if (st.size > 0) st.size else 24).sp, maxLines = 2, textAlign = TextAlign.Center,
                        fontWeight = if (st.bold) FontWeight.Bold else FontWeight.SemiBold, fontStyle = if (st.italic) androidx.compose.ui.text.font.FontStyle.Italic else null, fontFamily = ctFont(st.fam))
                    c.phones.firstOrNull()?.let { Text(it.value, color = ink.copy(alpha = .8f), fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp)) }
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(60.dp).clip(CircleShape).background(Color(0xFFE5484D)), contentAlignment = Alignment.Center) { CtGlyph(Icons.Outlined.CallEnd, null, tint = Color.White) }
                        Box(Modifier.size(60.dp).clip(CircleShape).background(Color(0xFF3FB950)), contentAlignment = Alignment.Center) { CtGlyph(Icons.Outlined.Call, null, tint = Color.White) }
                    }
                }
            }
            if (c.lookup.isNotBlank()) CtBgRow(c.lookup) { bgRev++ }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CtGlyph(Icons.Outlined.PhotoCamera, null, tint = T.sub)
                Spacer(Modifier.weight(1f))
                IconButton({ pick.launch("image/*") }) { CtGlyph(Icons.Outlined.Image, null, tint = ctAcc) }
                IconButton({ shoot.launch(null) }) { CtGlyph(Icons.Outlined.PhotoCamera, null, tint = ctAcc) }
                if (c.photo != null) IconButton({ photo(null) }) { CtGlyph(Icons.Outlined.Delete, null, tint = T.sub) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                CtGlyph(Icons.Outlined.TextFields, null, tint = T.sub)
                listOf("Sans", "Serif", "Mono", "Script", "Narrow").forEachIndexed { i, n ->
                    Box(Modifier.clip(RoundedCornerShape(ctRadius)).background(if (st.fam == i) ctAcc else Color.Transparent).border(1.dp, if (st.fam == i) ctAcc else T.line, RoundedCornerShape(ctRadius))
                        .clickable { upd(CtStyle(i, st.size, st.bold, st.italic, st.color)) }.padding(14.dp, 8.dp)) {
                        Text(n, color = if (st.fam == i) onAccent(ctAcc) else T.text, fontSize = 14.sp, fontFamily = ctFont(i))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                CtGlyph(Icons.Outlined.FormatSize, null, tint = T.sub)
                Slider((if (st.size > 0) st.size else 24).toFloat(), { upd(CtStyle(st.fam, it.toInt(), st.bold, st.italic, st.color)) }, Modifier.weight(1f).padding(horizontal = 12.dp), valueRange = 16f..40f,
                    colors = SliderDefaults.colors(thumbColor = ctAcc, activeTrackColor = ctAcc, inactiveTrackColor = T.line))
                IconButton({ upd(CtStyle(st.fam, st.size, !st.bold, st.italic, st.color)) }) { CtGlyph(Icons.Outlined.FormatBold, null, tint = if (st.bold) ctAcc else T.sub) }
                IconButton({ upd(CtStyle(st.fam, st.size, st.bold, !st.italic, st.color)) }) { CtGlyph(Icons.Outlined.FormatItalic, null, tint = if (st.italic) ctAcc else T.sub) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                CtGlyph(Icons.Outlined.Palette, null, tint = T.sub)
                listOf(0L, 0xFFFFFFFF, 0xFF000000, 0xFFE5484D, 0xFFF0A30A, 0xFF3FB950, 0xFF2D7FF9, 0xFF8E4EC6, 0xFFFF6BA6).forEach { col ->
                    val v = col.toInt()
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (v == 0) T.panel else Color(v)).border(if (st.color == v) 3.dp else 1.dp, if (st.color == v) ctAcc else T.line, CircleShape)
                        .clickable { upd(CtStyle(st.fam, st.size, st.bold, st.italic, v)) }, contentAlignment = Alignment.Center) { if (v == 0) CtGlyph(Icons.Outlined.Close, null, Modifier.size(16.dp), tint = T.sub) }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------------------ group, duplicates

@Composable
private fun CtGroupScreen(g: CtGroup?, members: List<CtContact>, onBack: () -> Unit, onOpen: (Long) -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        CtTopBar(g?.title ?: "", onBack) { CtIcon(Icons.Outlined.Delete, onClick = onDelete) }
        CtList(members, onOpen, false)
    }
}

@Composable
private fun CtDupes(all: List<CtContact>, onBack: () -> Unit, onMerged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val groups = remember(all) { ctDuplicates(all) }
    Column(Modifier.fillMaxSize()) {
        CtTopBar(ctr("Duplicates", "Yinelenenler"), onBack)
        if (groups.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CtGlyph(Icons.Outlined.Check, null, Modifier.size(48.dp), tint = T.sub) }
        else LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(groups) { g ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(ctRadius)).background(T.panel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { g.forEach { Text(it.label(), color = T.text, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
                    IconButton({ scope.launch { val r = withContext(Dispatchers.IO) { ctMerge(ctx, g.map { it.id }) }; if (!r) ctx.toast(ctr("Failed", "Başarısız")); onMerged() } }) { CtGlyph(Icons.Outlined.MergeType, null, tint = ctAcc) }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------------------ settings

@Composable
private fun CtSettings(onBack: () -> Unit, onImport: () -> Unit, onExport: () -> Unit, onChanged: () -> Unit = {}, onDrive: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    fun save() = CtPrefs.save(ctx)
    val matYou = CtPrefs.look == "material" && Build.VERSION.SDK_INT >= 31
    var dlg by remember { mutableStateOf("") }
    var waWho by remember { mutableStateOf(0) }
    val noteAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { CtWaJob.find(ctx, waWho) }
    fun waRun(who: Int) {
        waWho = who
        // the progress is shown in a notice once the window is hidden
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) noteAsk.launch(Manifest.permission.POST_NOTIFICATIONS)
        else CtWaJob.find(ctx, who)
    }
    Column(Modifier.fillMaxSize()) {
        CtTopBar(ctr("Settings", "Ayarlar"), onBack)
        val setSc = rememberScrollState()
        Column(Modifier.weight(1f).verticalScroll(setSc).navigationBarsPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val lookNames = mapOf("material" to "Material", "oneui" to "Samsung", "coloros" to "ColorOS", "win11" to "Windows 11", "win10" to "Windows 10", "win7" to "Windows 7", "xp" to "Windows XP", "win95" to "Windows 95")
            val nameOpts = listOf(true to "Ada Lovelace", false to "Lovelace Ada")
            val sortOpts = listOf("first" to ctr("First name", "Ad"), "last" to ctr("Surname", "Soyad"))
            CtSetGroup(ctr("Appearance", "Görünüm"), "palette", true) {
                CtGo("palette", ctr("Look", "Görünüm"), lookNames[CtPrefs.look]) { dlg = "look" }
                if (matYou) CtSwitch("image", "Material You", CtPrefs.dynamic) { CtPrefs.dynamic = it; save() }
                if (!(matYou && CtPrefs.dynamic) && !CtPrefs.amoled && CtPrefs.look in listOf("material", "win11", "win10"))
                    SetRow({ PIcon("palette", T.sub, 24.dp) }, ctr("Accent", "Vurgu"), null, { dlg = "accent" }) { accentsFor(T.material).getOrNull(CtPrefs.accent)?.let { ColorDot(it) } }
                if (CtPrefs.look == "material") {
                    CtSwitch("light", "AMOLED", CtPrefs.amoled) { CtPrefs.amoled = it; save() }
                    if (T.dark) CtSwitch("details", ctr("Grey cards", "Gri kartlar"), CtPrefs.grey) { CtPrefs.grey = it; save() }
                }
                if (T.material) CtSwitch("listView", ctr("Floating bar", "Yüzen çubuk"), CtPhone.three) { CtPhone.three = it; CtPhone.save(ctx) }
                CtSwitch("flash", ctr("Fade", "Solma"), CtPrefs.fade) { CtPrefs.fade = it; save() }
            }
            CtSetGroup(ctr("Contacts", "Kişiler"), "person", false) {
                CtGo("person", ctr("Name order", "Ad sırası"), nameOpts.first { it.first == CtPrefs.firstFirst }.second) { dlg = "order" }
                CtGo("sortName", ctr("Sort by", "Sırala"), sortOpts.first { it.first == CtPrefs.sortBy }.second) { dlg = "sort" }
                CtGo("save", ctr("Save new contacts to", "Yeni kişileri kaydet"), CtPrefs.saveTo.takeIf { it.contains('|') }?.substringAfter('|') ?: ctr("Phone", "Telefon")) { dlg = "saveTo" }
                fun on(vararg v: Pair<Boolean, String>) = v.filter { it.first }.joinToString(", ") { it.second }.ifEmpty { ctr("None", "Yok") }
                val pre = ctr("Prefix", "Ön ek"); val mid = ctr("Middle name", "İkinci ad"); val suf = ctr("Suffix", "Son ek"); val nick = ctr("Nickname", "Takma ad")
                CtGo("edit", ctr("Extra fields when editing", "Düzenlerken ek alanlar"), on(CtPrefs.showPrefix to pre, CtPrefs.showMiddle to mid, CtPrefs.showSuffix to suf, CtPrefs.showNick to nick)) { dlg = "nmEdit" }
                CtGo("eyeOn", ctr("Shown in names", "Adlarda gösterilen"), on(CtPrefs.dispPrefix to pre, CtPrefs.dispMiddle to mid, CtPrefs.dispSuffix to suf)) { dlg = "nmShow" }
            }
            if (ctWaInstalled(ctx)) CtSetGroup(ctr("Photos", "Fotoğraflar"), "image", false) {
                val st = CtWaJob.step
                CtGo("chat", ctr("WhatsApp photos", "WhatsApp fotoğrafları"), when {
                    CtWaJob.busy -> if (st.total > 0) "${st.done} / ${st.total}" else "…"
                    CtWaJob.phase == CtWaJob.PICK -> ctr("${CtWaJob.picks.size} found", "${CtWaJob.picks.size} bulundu")
                    else -> "Root"
                }) { if (CtWaJob.phase == CtWaJob.IDLE) dlg = "wa" else CtWaJob.hidden = false }
            }
            CtSetGroup(ctr("Import and export", "İçe ve dışa aktarma"), "save", false) {
                CtGo("download", ctr("Import .vcf", "İçe aktar .vcf"), null) { onImport() }
                CtGo("upload", ctr("Export .vcf", "Dışa aktar .vcf"), null) { onExport() }
                onDrive?.let { d -> CtGo("cloud", ctr("Save to Google Drive", "Google Drive'a kaydet"), null) { d() } }
            }
            if (Build.VERSION.SDK_INT >= 23) CtPhoneRows { dlg = it }
            CtSetGroup(ctr("Call backgrounds", "Arama arka planları"), "image", false) {
            var bgRev by remember { mutableStateOf(0) }
            var editBg by remember { mutableStateOf<String?>(null) }
            val ents by produceState(emptyList<Triple<String, String, CtBg>>(), bgRev) { value = withContext(Dispatchers.IO) { ctBgContacts(ctx) } }
            val bgSc = rememberScrollState()
            Row(Modifier.horizontalScroll(bgSc), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (ents.isEmpty()) CtGlyph(Icons.Outlined.Wallpaper, null, tint = T.sub)
                ents.forEach { (k, n, b) ->
                    Column(Modifier.width(72.dp).clickable { editBg = k }, horizontalAlignment = Alignment.CenterHorizontally) {
                        CtBgThumb(b, 72.dp)
                        Text(n, color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            // the real incoming-call screen belongs to the system dialer
            if (!CtPhone.isDefault(ctx)) Text(ctr("Shown in Pulse Contacts only. The phone app draws the real call screen.", "Yalnızca Pulse Kişiler'de görünür. Gerçek arama ekranını telefon uygulaması çizer."), color = T.sub, fontSize = 12.sp)
            editBg?.let { k -> com.umutk.pulse.WinAlert({ editBg = null; bgRev++ }, containerColor = T.panel, text = { CtBgRow(k) { bgRev++ } },
                confirmButton = { IconButton({ editBg = null; bgRev++ }) { CtGlyph(Icons.Outlined.Check, null, tint = ctAcc) } }) }
            }
            CtSetGroup(ctr("App", "Uygulama"), "apps", false) {
                CtGo("globe", ctr("Language", "Dil"), if (CtPrefs.lang == "tr") "Türkçe" else "English") { dlg = "lang" }
                com.umutk.pulse.ExtraDefaultRow("ContactsLauncher")
            }
        }
    }
    when (dlg) {
        "look" -> SetLookDialog(ctr("Look", "Görünüm"), CtPrefs.looks, CtPrefs.look, { lookNames0[it] ?: it }, { CtPrefs.look = it; save() }) { dlg = "" }
        "accent" -> SetColorDialog(ctr("Accent", "Vurgu"), accentsFor(T.material), CtPrefs.accent, { CtPrefs.accent = it; save() }) { dlg = "" }
        "lang" -> SetPickDialog(ctr("Language", "Dil"), listOf("en" to "English", "tr" to "Türkçe"), CtPrefs.lang, { CtPrefs.lang = it; save() }, { dlg = "" })
        "order" -> SetPickDialog(ctr("Name order", "Ad sırası"), listOf(true to "Ada Lovelace", false to "Lovelace Ada"), CtPrefs.firstFirst, { CtPrefs.firstFirst = it; save() }, { dlg = "" })
        "sort" -> SetPickDialog(ctr("Sort by", "Sırala"), listOf("first" to ctr("First name", "Ad"), "last" to ctr("Surname", "Soyad")), CtPrefs.sortBy, { CtPrefs.sortBy = it; save() }, { dlg = "" })
        "wa" -> SetPickDialog(ctr("WhatsApp photos", "WhatsApp fotoğrafları"),
            listOf(0 to ctr("Contacts without a photo", "Fotoğrafı olmayan kişiler"), 1 to ctr("Contacts with a photo (save again)", "Fotoğrafı olan kişiler (yeniden kaydet)"), 2 to ctr("All contacts", "Tüm kişiler")),
            null as Int?, { waRun(it ?: 0) }, { dlg = "" })
        "nmEdit" -> CtChecks(ctr("Extra fields when editing", "Düzenlerken ek alanlar"), listOf(
            Triple(ctr("Prefix", "Ön ek"), CtPrefs.showPrefix) { v: Boolean -> CtPrefs.showPrefix = v }, Triple(ctr("Middle name", "İkinci ad"), CtPrefs.showMiddle) { v: Boolean -> CtPrefs.showMiddle = v },
            Triple(ctr("Suffix", "Son ek"), CtPrefs.showSuffix) { v: Boolean -> CtPrefs.showSuffix = v }, Triple(ctr("Nickname", "Takma ad"), CtPrefs.showNick) { v: Boolean -> CtPrefs.showNick = v }), { save() }) { dlg = "" }
        "nmShow" -> CtChecks(ctr("Shown in names", "Adlarda gösterilen"), listOf(
            Triple(ctr("Prefix", "Ön ek"), CtPrefs.dispPrefix) { v: Boolean -> CtPrefs.dispPrefix = v }, Triple(ctr("Middle name", "İkinci ad"), CtPrefs.dispMiddle) { v: Boolean -> CtPrefs.dispMiddle = v },
            Triple(ctr("Suffix", "Son ek"), CtPrefs.dispSuffix) { v: Boolean -> CtPrefs.dispSuffix = v }), { save() }) { dlg = "" }
        "phSize" -> SetPickDialog(ctr("Key size", "Tuş boyutu"), listOf(0 to ctr("Small", "Küçük"), 1 to ctr("Normal", "Normal"), 2 to ctr("Large", "Büyük")), CtPhone.size, { CtPhone.size = it; CtPhone.save(ctx) }, { dlg = "" })
        "phSpeed" -> CtSpeedDialog { dlg = "" }
        "phWords" -> CtLinesDialog(ctr("Decline messages", "Reddetme mesajları"), (0..3).map { "${it + 1}" to CtPhone.replies.getOrElse(it) { "" } }, KeyboardType.Text, { CtPhone.replies = it; CtPhone.save(ctx) }) { dlg = "" }
        "phStart" -> SetPickDialog(ctr("Opens on", "Açılış"), listOf(3 to ctr("Keypad", "Tuş takımı"), 4 to ctr("Recents", "Son aramalar"), 1 to if (ctOne) ctr("Contacts", "Kişiler") else ctr("Favourites", "Favoriler")), CtPhone.start, { CtPhone.start = it; CtPhone.save(ctx) }, { dlg = "" })
        "saveTo" -> {
            val accs = remember { ctAccounts(ctx) }
            SetPickDialog(ctr("Save new contacts to", "Yeni kişileri kaydet"), listOf("" to ctr("Phone", "Telefon")) + accs.map { (t, n) -> "$t|$n" to (if (t == "com.google") "Google · $n" else n) }, CtPrefs.saveTo, { CtPrefs.saveTo = it; save() }, { dlg = "" })
        }
    }
}

@Composable
internal fun CtWaDialog(busy: Boolean, step: CtWaStep, log: List<Pair<String, Int>>, res: CtWaResult?, onStop: () -> Unit, onHide: () -> Unit, onClose: () -> Unit) {
    if (!busy && res == null) return
    val stateName = { st: Int -> when (st) { 0 -> ctr("added", "eklendi"); 1 -> ctr("replaced", "değiştirildi"); 2 -> ctr("had a photo", "fotoğrafı vardı"); else -> ctr("failed", "yazılamadı") } }
    val stateCol = { st: Int -> when (st) { 0, 1 -> ctAcc; 2 -> T.sub; else -> Color(0xFFE5534B) } }
    com.umutk.pulse.WinAlert({ if (busy) onHide() else onClose() }, containerColor = T.panel, title = { Text(ctr("WhatsApp photos", "WhatsApp fotoğrafları")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (busy) {
                    val frac = if (step.total > 0) step.done.toFloat() / step.total else -1f
                    Text(if (step.total < 0) ctr("Reading pictures", "Resimler okunuyor") + if (step.done > 0) " · ${step.done}" else ""
                        else (if (step.full) ctr("Full pictures", "Tam boy resimler") + " · " else "") + "${step.done} / ${step.total}", color = T.text)
                    // the bar: full width, filled to how far the run is (sliding while the pictures are read)
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(T.sub.copy(alpha = .25f))) {
                        if (frac >= 0f) Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(ctAcc))
                        else {
                            val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "wa")
                            val x by t.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween<Float>(1100)), label = "wa")
                            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                                Box(Modifier.padding(start = maxWidth * (x * .7f)).width(maxWidth * .3f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(ctAcc))
                            }
                        }
                    }
                }
                else if (res != null) when (res.error) {
                    "root" -> Text(ctr("Root access is needed to read WhatsApp's pictures.", "WhatsApp resimlerini okumak için root gerekli."), color = T.text)
                    "whatsapp" -> Text(ctr("WhatsApp is not installed.", "WhatsApp yüklü değil."), color = T.text)
                    "none" -> Text(ctr("No profile pictures found in WhatsApp.", "WhatsApp'ta profil resmi bulunamadı."), color = T.text)
                    "fail" -> Text(ctr("The contacts could not be read. Try again.", "Kişiler okunamadı. Tekrar dene."), color = T.text)
                    else -> {
                        val lines = listOf(
                            res.added to ctr("added", "eklendi"), res.replaced to ctr("replaced", "değiştirildi"),
                            res.kept to ctr("already had a photo", "zaten fotoğrafı vardı"), res.failed to ctr("failed", "yazılamadı"),
                            res.unmatched to ctr("not in contacts", "kişilerde yok"))
                        Text("${res.found} " + ctr("pictures in WhatsApp", "WhatsApp resmi"), color = T.sub, fontSize = 13.sp)
                        lines.filter { it.first > 0 || it === lines[0] }.forEach { (n, l) -> Text("$n $l", color = T.text) }
                    }
                }
                // every contact as it is done, newest on top
                val rows = if (busy) log else res?.names.orEmpty()
                if (rows.isNotEmpty()) LazyColumn(Modifier.fillMaxWidth().heightIn(max = 260.dp)) {
                    items(rows.size) { i ->
                        val (n, st) = rows[i]
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(n, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(stateName(st), color = stateCol(st), fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { if (busy) com.umutk.pulse.PButton(ctr("Hide", "Gizle")) { onHide() } else IconButton(onClose) { CtGlyph(Icons.Outlined.Check, null, tint = ctAcc) } },
        dismissButton = { if (busy) IconButton(onStop) { CtGlyph(Icons.Outlined.Close, null, tint = T.sub) } })
}

private val lookNames0 = mapOf("material" to "Material", "oneui" to "Samsung", "coloros" to "ColorOS", "win11" to "Windows 11", "win10" to "Windows 10", "win7" to "Windows 7", "xp" to "Windows XP", "win95" to "Windows 95")

/** A few short lines to fill in, each with its own label. */
@Composable
private fun CtLinesDialog(title: String, lines: List<Pair<String, String>>, kb: KeyboardType, onSave: (List<String>) -> Unit, onClose: () -> Unit) {
    val v = remember { mutableStateListOf<String>().also { l -> lines.forEach { l += it.second } } }
    com.umutk.pulse.WinAlert(onClose, containerColor = T.panel, title = { Text(title, color = T.text) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) { lines.forEachIndexed { i, (l, _) -> CtInput(v[i], { v[i] = it }, l, Modifier.fillMaxWidth(), kb = kb) } } },
        confirmButton = { IconButton({ onSave(v.toList()); onClose() }) { CtGlyph(Icons.Outlined.Check, null, tint = ctAcc) } },
        dismissButton = { IconButton(onClose) { CtGlyph(Icons.Outlined.Close, null, tint = T.sub) } })
}

@Composable
private fun CtSpeedDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    CtLinesDialog(ctr("Speed dial", "Hızlı arama"), (2..9).map { "$it" to CtPhone.speed[it].orEmpty() }, KeyboardType.Phone,
        { l -> CtPhone.speed = l.mapIndexedNotNull { i, x -> x.trim().takeIf { it.isNotEmpty() }?.let { i + 2 to it } }.toMap(); CtPhone.save(ctx) }, onClose)
}

/** Settings > Phone: Pulse as the phone app and the call screen's choices, all off at first. */
@Composable
private fun CtPhoneRows(pick: (String) -> Unit) {
    val ctx = LocalContext.current
    var mine by remember { mutableStateOf(CtPhone.isDefault(ctx)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { mine = CtPhone.isDefault(ctx) }
    fun set(f: () -> Unit) { f(); CtPhone.save(ctx) }
    fun open(i: Intent?) { if (i == null || runCatching { ctx.startActivity(i) }.isFailure) ctx.toast(ctr("Failed", "Başarısız")) }
    CtSetGroup(ctr("Calls", "Aramalar"), "phone", true) {
        CtGo("phone", ctr("Phone app", "Telefon uygulaması"), if (mine) "Pulse" else ctr("Another app", "Başka uygulama")) {
            val i = if (mine) Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS) else CtPhone.askIntent(ctx)
            if (i == null || runCatching { ask.launch(i) }.isFailure) ctx.toast(ctr("Failed", "Başarısız"))
        }
        CtGo("openWith", ctr("Opens on", "Açılış"), when (CtPhone.start) { 4 -> ctr("Recents", "Son aramalar"); 1 -> if (ctOne) ctr("Contacts", "Kişiler") else ctr("Favourites", "Favoriler"); else -> ctr("Keypad", "Tuş takımı") }) { pick("phStart") }
        CtSwitch("question", ctr("Ask before calling", "Aramadan önce sor"), CtPhone.confirm) { set { CtPhone.confirm = it } }
        CtSwitch("move", ctr("Swipe to answer", "Kaydırarak yanıtla"), CtPhone.swipe) { set { CtPhone.swipe = it } }
        CtSwitch("person", ctr("Full screen photo", "Tam ekran fotoğraf"), CtPhone.fullPhoto) { set { CtPhone.fullPhoto = it } }
        CtSwitch("volume", ctr("Speaker on from the start", "Hoparlörle başla"), CtPhone.speaker) { set { CtPhone.speaker = it } }
        CtSwitch("vibrate", ctr("Vibrate when answered", "Yanıtlanınca titret"), CtPhone.buzz) { set { CtPhone.buzz = it } }
        CtSwitch("rotate", ctr("Turn over to silence", "Ters çevirince sustur"), CtPhone.flip) { set { CtPhone.flip = it } }
        CtGo("chat", ctr("Decline messages", "Reddetme mesajları"), null) { pick("phWords") }
        CtGo("bell", ctr("Ringtone and vibration", "Zil sesi ve titreşim"), null) { open(Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)) }
        CtGo("settings", ctr("Forwarding, waiting and SIM", "Yönlendirme, bekletme ve SIM"), null) { open(Intent(android.telecom.TelecomManager.ACTION_SHOW_CALL_SETTINGS)) }
    }
    CtSetGroup(ctr("Keypad", "Tuş takımı"), "dialpad", false) {
        CtGo("sizes", ctr("Key size", "Tuş boyutu"), listOf(ctr("Small", "Küçük"), ctr("Normal", "Normal"), ctr("Large", "Büyük"))[CtPhone.size.coerceIn(0, 2)]) { pick("phSize") }
        CtSwitch("music", ctr("Tones", "Tuş sesleri"), CtPhone.tones) { set { CtPhone.tones = it } }
        CtGo("speed", ctr("Speed dial", "Hızlı arama"), null) { pick("phSpeed") }
    }
    CtSetGroup(ctr("Recents", "Son aramalar"), "recent", false) {
        CtSwitch("dupes", ctr("Group calls", "Aramaları grupla"), CtPhone.group) { set { CtPhone.group = it } }
        CtSwitch("info", ctr("Number and length", "Numara ve süre"), CtPhone.details) { set { CtPhone.details = it } }
    }
    CtSetGroup(ctr("Blocking", "Engelleme"), "prohibited", false) {
        if (mine && Build.VERSION.SDK_INT >= 24) CtGo("prohibited", ctr("Blocked numbers", "Engellenen numaralar"), null) { open((ctx.getSystemService(Context.TELECOM_SERVICE) as android.telecom.TelecomManager).createManageBlockedNumbersIntent()) }
        CtSwitch("bell", ctr("Silence unknown numbers", "Bilinmeyen numaraları sustur"), CtPhone.quietUnknown) { set { CtPhone.quietUnknown = it } }
    }
}

/** One group of the settings: on one card in the Material look, on a plain panel with the look's corners in the others. */
@Composable
private fun CtSetGroup(title: String, icon: String, open: Boolean, c: @Composable ColumnScope.() -> Unit) {
    val sh = RoundedCornerShape(if (T.material) 24.dp else ctRadius)
    Column(Modifier.fillMaxWidth().clip(sh).background(ctCard).border(1.dp, if (T.material) T.line.copy(alpha = .45f) else T.line, sh).padding(horizontal = 16.dp, vertical = 4.dp)) {
        SetSection(title, { PIcon(icon, ctAcc, 24.dp) }, open, c)
    }
}
@Composable private fun CtGo(icon: String, title: String, value: String?, f: () -> Unit) = SetRow({ PIcon(icon, T.sub, 24.dp) }, title, value, f)
@Composable internal fun CtSwitch(icon: String, title: String, on: Boolean, f: (Boolean) -> Unit) = SetSwitchRow({ PIcon(icon, T.sub, 24.dp) }, title, on, f)

/** Several choices at once, the look's own check boxes. */
@Composable
private fun CtChecks(title: String, items: List<Triple<String, Boolean, (Boolean) -> Unit>>, save: () -> Unit, onClose: () -> Unit) {
    com.umutk.pulse.WinAlert(onClose, containerColor = T.panel, title = { Text(title) }, text = {
        Column { items.forEach { (t, on, f) -> Row(Modifier.fillMaxWidth().clickable { f(!on); save() }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            PCheck(on, { f(it); save() }); Text(t, color = T.text, modifier = Modifier.padding(start = 12.dp)) } } }
    }, confirmButton = { IconButton(onClose) { CtGlyph(Icons.Outlined.Check, null, tint = ctAcc) } })
}

// ------------------------------------------------------------------------------------------------------------ keypad, recents

/** ACTION_CALL when CALL_PHONE is granted (asked once on first use), the dialer otherwise. */
@Composable
internal fun rememberCtCaller(): (String) -> Unit {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf("") }
    fun dial(n: String) {
        val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        runCatching { ctx.startActivity(ctDialerFirst(ctx, Intent(if (granted) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(n)))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { dial(pending) }
    fun go(n: String) {
        pending = n
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) dial(n) else ask.launch(Manifest.permission.CALL_PHONE)
    }
    var sure by remember { mutableStateOf<String?>(null) }
    sure?.let { n -> com.umutk.pulse.WinAlert({ sure = null }, containerColor = T.panel, text = { Text(n, color = T.text, fontSize = 20.sp) },
        confirmButton = { IconButton({ sure = null; go(n) }) { CtGlyph(Icons.Outlined.Call, null, tint = ctAcc) } },
        dismissButton = { IconButton({ sure = null }) { CtGlyph(Icons.Outlined.Close, null, tint = T.sub) } }) }
    return { n -> if (CtPhone.confirm) sure = n else go(n) }
}

private const val CT_T9 = "22233344455566677778889999"
/** Letters to phone digits (a-z plus Turkish ç ğ ı ö ş ü); everything else is dropped. */
private fun ctT9(s: String): String = buildString {
    for (ch in s.lowercase()) when {
        ch in 'a'..'z' -> append(CT_T9[ch - 'a'])
        ch == 'ç' -> append('2'); ch == 'ğ' || ch == 'ı' -> append('4'); ch == 'ö' -> append('6'); ch == 'ş' -> append('7'); ch == 'ü' -> append('8')
        ch.isDigit() -> append(ch)
    }
}

@Composable
private fun CtKeypad(contacts: List<CtContact>, onOpen: (Long) -> Unit) {
    val ctx = LocalContext.current
    val call = rememberCtCaller()
    var n by remember { mutableStateOf("") }
    LaunchedEffect(ctInDial) { ctInDial?.let { n = it; ctInDial = null } }
    val sug = remember(n, contacts) {
        if (n.isEmpty()) emptyList() else contacts.filter { c -> ctT9(c.display).contains(n) || c.nums.split('\n').any { p -> p.filter(Char::isDigit).contains(n) } }.take(4)
    }
    Column(Modifier.fillMaxSize().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).fillMaxWidth()) {
            sug.forEach { c ->
                Row(Modifier.fillMaxWidth().clickable { onOpen(c.id) }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    CtAvatar(c.photo, c.display, 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.label(), color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(c.nums.substringBefore('\n'), color = T.sub, fontSize = 12.sp, maxLines = 1)
                    }
                    CtIcon(Icons.Outlined.Call, ctAcc) { c.nums.substringBefore('\n').trim().takeIf { it.isNotEmpty() }?.let(call) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (n.isNotEmpty()) CtIcon(Icons.Outlined.Add) { runCatching { ctx.startActivity(Intent(Intent.ACTION_INSERT, android.provider.ContactsContract.Contacts.CONTENT_URI).putExtra(android.provider.ContactsContract.Intents.Insert.PHONE, n).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            }
            Text(n, color = T.text, fontSize = 28.sp, maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f))
            Box(Modifier.size(48.dp).pointerInput(Unit) { detectTapGestures(onTap = { n = n.dropLast(1) }, onLongPress = { n = "" }) }, contentAlignment = Alignment.Center) {
                if (n.isNotEmpty()) CtGlyph(Icons.Outlined.Backspace, null, tint = T.sub)
            }
        }
        val tone = remember { arrayOfNulls<android.media.ToneGenerator>(1) }
        DisposableEffect(Unit) { onDispose { runCatching { tone[0]?.release() }; tone[0] = null } }
        fun beep(k: Char) {
            if (!CtPhone.tones) return
            runCatching { (tone[0] ?: android.media.ToneGenerator(android.media.AudioManager.STREAM_DTMF, 70).also { tone[0] = it }).startTone(if (k == '*') android.media.ToneGenerator.TONE_DTMF_S else if (k == '#') android.media.ToneGenerator.TONE_DTMF_P else android.media.ToneGenerator.TONE_DTMF_0 + (k - '0'), 120) }
        }
        fun put(k: Char) { beep(k); n += k; if (k == '#' && CtPhone.code(ctx, n)) n = "" }
        val keyH = when (CtPhone.size) { 0 -> 50.dp; 2 -> 72.dp; else -> 60.dp } + if (ctOne) 8.dp else 0.dp
        var speed by remember { mutableStateOf(false) }
        if (speed) CtSpeedDialog { speed = false }
        val subs = mapOf('2' to "ABC", '3' to "DEF", '4' to "GHI", '5' to "JKL", '6' to "MNO", '7' to "PQRS", '8' to "TUV", '9' to "WXYZ", '0' to "+")
        listOf("123", "456", "789", "*0#").forEach { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                row.forEach { k ->
                    Column(Modifier.weight(1f).height(keyH).pointerInput(k) {
                        detectTapGestures(onTap = { put(k) }, onLongPress = {
                            if (k == '0') n += "+" else if (k == '1' && n.isEmpty()) runCatching { ctx.startActivity(Intent(if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.parse("voicemail:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } else if (n.isEmpty() && k in '2'..'9') { val to = CtPhone.speed[k - '0']; if (to != null) call(to) else speed = true } else put(k) })
                    }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("$k", color = T.text, fontSize = ((if (CtPhone.size == 2) 32 else if (CtPhone.size == 0) 22 else 26) + if (ctOne) 5 else 0).sp)
                        if (k == '1') PIcon("voicemail", T.sub, 14.dp) else Text(subs[k] ?: " ", color = T.sub, fontSize = if (ctOne) 12.sp else 10.sp)
                    }
                }
            }
        }
        // with nothing typed the button brings the last dialled number back
        Box(Modifier.padding(top = 12.dp, bottom = if (ctOne) 104.dp else 12.dp).size(64.dp).clip(if (T.material) CircleShape else RoundedCornerShape(T.radius)).background(if (n.isEmpty() && ctOne) Color(0xFFA8A8AA) else CT_GREEN).clickable {
            if (n.isNotEmpty()) call(n)
            else if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED) ctLoadCalls(ctx, 50).firstOrNull { it.type == 2 }?.let { n = it.number }
        }, contentAlignment = Alignment.Center) { PIcon("phFill", Color.White, 30.dp) }
    }
}

internal fun ctInstalled(ctx: android.content.Context, pkg: String) = runCatching { ctx.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)

/** A call or dial goes to the phone's dialer, never back into Pulse Contacts (which also answers "dial"): the switch between the two apps works both ways. */
internal fun ctDialerFirst(ctx: android.content.Context, i: Intent): Intent {
    if (i.action != Intent.ACTION_DIAL) return i
    if (i.`package` != null || i.component != null) return i
    // Pulse is the phone app itself: the call is made here
    if (CtPhone.isDefault(ctx)) return if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) Intent(i).setAction(Intent.ACTION_CALL)
        else i.setClass(ctx, ContactsActivity::class.java)
    val d = runCatching { (ctx.getSystemService(android.content.Context.TELECOM_SERVICE) as android.telecom.TelecomManager).defaultDialerPackage }.getOrNull()
    val pick = d?.takeIf { it != ctx.packageName }
        ?: ctx.packageManager.queryIntentActivities(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")), 0).map { it.activityInfo.packageName }.firstOrNull { it != ctx.packageName }
    return if (pick != null) i.setPackage(pick) else i
}

