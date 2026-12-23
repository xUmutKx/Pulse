package com.umutk.pulse.features

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PCheck
import com.umutk.pulse.PSwitch
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PulsePick
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.extras.ucuzbul.PkIcon
import com.umutk.pulse.extras.ucuzbul.PkRow
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val KINDS = listOf(1, Passkeys.TYPE, 2, 3, 4, 5)
private fun kindName(t: Int) = when (t) { 1 -> tr("Login", "Giriş"); 2 -> tr("Secure note", "Güvenli not"); 3 -> tr("Card", "Kart"); 4 -> tr("Identity", "Kimlik"); Passkeys.TYPE -> "Passkey"; else -> tr("SSH key", "SSH anahtarı") }
private fun kindIcon(t: Int) = when (t) { 1 -> "key"; 2 -> "notes"; 3 -> "coin"; 4 -> "person"; Passkeys.TYPE -> "shield"; else -> "code" }

/** Names of the stored fields, as shown in an entry. */
private fun fieldLabel(k: String): String = when (k) {
    "holder" -> tr("Card holder", "Kart sahibi"); "brand" -> tr("Brand", "Marka"); "number" -> tr("Number", "Numara"); "expMonth" -> tr("Expiry month", "Son kullanma ayı")
    "rpId" -> tr("Site", "Site"); "display" -> tr("Account", "Hesap"); "key" -> tr("Private key", "Özel anahtar")
    "expYear" -> tr("Expiry year", "Son kullanma yılı"); "code" -> tr("Security code", "Güvenlik kodu"); "publicKey" -> tr("Public key", "Açık anahtar")
    "privateKey" -> tr("Private key", "Özel anahtar"); "fingerprint" -> tr("Fingerprint", "Parmak izi")
    else -> if (k.startsWith("f:")) k.removePrefix("f:") else k.replaceFirstChar { it.uppercase() }
}
private fun secretField(k: String) = k in setOf("number", "code", "key", "privateKey", "ssn", "passportNumber", "licenseNumber")

/** Copies [text]; the clipboard is emptied again after half a minute. */
internal fun vaultCopy(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Pulse", text))
    Handler(Looper.getMainLooper()).postDelayed({ runCatching { if (Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip() else cm.setPrimaryClip(ClipData.newPlainText("", "")) } }, 30_000L)
}

/**
 * The password vault: logins, cards, identities, secure notes and SSH keys, the Bitwarden JSON import, and the switch that makes Pulse the phone's
 * autofill service. Opens behind the same screen-lock prompt as the Authenticator when that is on.
 */
/** A search to start the password list with, set by the page that opens it (App info: the app's package or name). */
object VaultOpen { @Volatile var query = "" }

@Composable
fun VaultScreen(back: () -> Unit) {
    BackHandler { back() }
    val ctx = LocalContext.current
    // opened from an app's own page: the list starts filtered to that app's logins
    val startQuery = remember { VaultOpen.query.also { VaultOpen.query = "" } }
    val scope = rememberCoroutineScope()
    var unlocked by remember { mutableStateOf(!AuthPrefs.biometric(ctx)) }
    LaunchedEffect(Unit) { if (!unlocked) askSystemLock(ctx, { unlocked = true }, {}) }
    if (!unlocked) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            PIcon("lock", T.sub, 40.dp)
            PButton(tr("Unlock", "Kilidi aç"), Modifier.padding(top = 16.dp)) { askSystemLock(ctx, { unlocked = true }, {}) }
        }
        return
    }
    var entries by remember { mutableStateOf<List<VItem>>(emptyList()) }
    var kind by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf(startQuery) }
    var open by remember { mutableStateOf<VItem?>(null) }
    var editing by remember { mutableStateOf<VItem?>(null) }
    var msg by remember { mutableStateOf("") }
    var rev by remember { mutableStateOf(0) }
    // coming back from the phone's settings: what is on there is read again
    val life = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(life) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) rev++ }
        life.addObserver(o); onDispose { life.removeObserver(o) }
    }
    var sources by remember { mutableStateOf(false) }
    var sealed by remember { mutableStateOf<Pair<ByteArray, String>?>(null) }
    var locked by remember { mutableStateOf(AuthPrefs.biometric(ctx)) }
    LaunchedEffect(rev) { entries = withContext(Dispatchers.IO) { runCatching { VaultStore.tidy(ctx) }; VaultStore.all(ctx) } }
    val autofillOn = remember(rev) {
        Build.VERSION.SDK_INT >= 26 && runCatching { ctx.getSystemService(android.view.autofill.AutofillManager::class.java)?.hasEnabledAutofillServices() == true }.getOrDefault(false)
    }
    // a phone without Play services: Google sign-in in the other apps is set up from here (microG)
    val noGoogle = remember { BuildConfig.APP_CORE && (!MicroG.ready(ctx) || PushNoGoogle.microG(ctx)) }
    var saveCards by remember { mutableStateOf(AutofillPrefs.saveCards(ctx)) }
    var inWindow by remember { mutableStateOf(AutofillPrefs.popup(ctx)) }
    var inBar by remember { com.umutk.pulse.extras.keyboard.KeyboardPrefs.load(ctx); mutableStateOf(com.umutk.pulse.extras.keyboard.KeyboardPrefs.inlineAutofill) }
    /** Any file of passwords; Samsung's asks for the password it was sealed with. */
    fun bring(b: ByteArray, name: String, password: String?) {
        scope.launch {
            msg = tr("Importing…", "İçe aktarılıyor…")
            val r = withContext(Dispatchers.IO) { runCatching { VaultImport.any(ctx, b, name, password) } }
            if (r.exceptionOrNull() is VaultImport.NeedsPassword) { msg = ""; sealed = b to name; return@launch }
            val x = r.getOrElse { ImportResult(false, tr("The file could not be read", "Dosya okunamadı")) }
            if (x.ok) sealed = null
            msg = if (!x.ok) x.message else listOf(x.logins to tr("logins", "giriş"), x.cards to tr("cards", "kart"), x.identities to tr("identities", "kimlik"), x.notes to tr("notes", "not"), x.ssh to tr("SSH keys", "SSH anahtarı"), x.passkeys to "passkey", x.skipped to tr("already here", "zaten vardı"))
                .filter { it.first > 0 }.joinToString(" · ") { "${it.first} ${it.second}" }.ifEmpty { tr("Nothing new", "Yeni bir şey yok") }
            rev++
        }
    }
    val pick = rememberLauncherForActivityResult(PulsePick.OpenDocument()) { u ->
        if (u != null) scope.launch {
            val name = u.lastPathSegment.orEmpty()
            val b = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(u)!!.use { it.readBytes() } }.getOrNull() }
            if (b == null) msg = tr("The file could not be read", "Dosya okunamadı") else bring(b, name, null)
        }
    }
    val counts = KINDS.associateWith { k -> entries.count { it.type == k } }
    val apart = Build.VERSION.SDK_INT >= 34 && kind == 0 && query.isBlank()
    val recent = if (kind == 0 && query.isBlank()) entries.filter { it.type != Passkeys.TYPE }.sortedByDescending { it.updated }.take(5) else emptyList()
    var many by remember { mutableStateOf(setOf<String>()) }
    val shown = entries.filter { (kind == 0 || it.type == kind) && !(apart && it.type == Passkeys.TYPE) && (query.isBlank() || it.name.contains(query, true) || it.user.contains(query, true) || it.uris.any { u -> u.contains(query, true) }) }
        .sortedBy { it.name.lowercase() }
    // the logins of one site stand together under it
    fun siteOf(v: VItem) = if (v.type != 1) "id:" + v.id else v.uris.firstNotNullOfOrNull { VaultStore.hostOf(it)?.takeIf { h -> VaultLink.site(h) != null }?.let { h -> VaultLink.site(h) } } ?: v.uris.firstNotNullOfOrNull { VaultStore.packageOf(it) } ?: ("id:" + v.id)
    val groups = remember(shown.map { it.id }) { shown.groupBy { siteOf(it) }.toList() }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // what was saved last is the first thing on the page
        if (recent.isNotEmpty()) item {
            PCard {
                Text(tr("Recent", "Son kaydedilenler"), color = T.sub, fontSize = 12.sp)
                recent.forEach { v -> VaultRow(v, android.text.format.DateUtils.getRelativeTimeSpanString(v.updated, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS, android.text.format.DateUtils.FORMAT_ABBREV_RELATIVE).toString()) { open = v } }
            }
        }
        item {
            PCard {
                // the phone's one autofill service: on when it is Pulse (the phone answers only for the app that asks)
                val pickFill = {
                    if (autofillOn) { runCatching { ctx.getSystemService(android.view.autofill.AutofillManager::class.java)?.disableAutofillServices() }; rev++ }
                    else runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE, Uri.parse("package:${ctx.packageName}"))) }.onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                    Unit
                }
                if (Build.VERSION.SDK_INT >= 26) Row(Modifier.fillMaxWidth().clickable { pickFill() }.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("shieldOk", T.accent, 22.dp)
                    Text(tr("Autofill", "Otomatik doldurma"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                    PSwitch(autofillOn, { pickFill() })
                }
                if (autofillOn && Build.VERSION.SDK_INT >= 30) {
                    // where the suggestions stand: the keyboard's bar, Android's window over the page, or both
                    Row(Modifier.fillMaxWidth().clickable { inBar = !inBar; barTo(ctx, inBar) }.padding(top = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("keyboard", T.sub, 22.dp)
                        Text(tr("Suggest in the keyboard", "Klavyede öner"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                        PSwitch(inBar, { inBar = it; barTo(ctx, it) })
                    }
                    Row(Modifier.fillMaxWidth().clickable { inWindow = !inWindow; AutofillPrefs.setPopup(ctx, inWindow) }.padding(top = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("window", T.sub, 22.dp)
                        Text(tr("Suggest in a pop-up", "Açılır pencerede öner"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                        PSwitch(inWindow, { inWindow = it; AutofillPrefs.setPopup(ctx, it) })
                    }
                }
                if (Build.VERSION.SDK_INT >= 34) ProviderRows(rev) { rev++ }
                Row(Modifier.fillMaxWidth().clickable { locked = !locked; AuthPrefs.setBiometric(ctx, locked) }.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PkIcon(R.drawable.vault_ic_finger, T.text, 22.dp)
                    Text(tr("Face, finger or screen lock", "Yüz, parmak izi ya da ekran kilidi"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                    PSwitch(locked, { locked = it; AuthPrefs.setBiometric(ctx, it) })
                }
                // a card typed in a payment form is offered to the vault only when the person turns this on
                Row(Modifier.fillMaxWidth().clickable { saveCards = !saveCards; AutofillPrefs.setSaveCards(ctx, saveCards) }.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("coin", T.sub, 22.dp)
                    Text(tr("Offer to save card numbers", "Kart numaralarını kaydetmeyi sor"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                    PSwitch(saveCards, { saveCards = it; AutofillPrefs.setSaveCards(ctx, it) })
                }
            }
        }
        if (noGoogle) item { com.umutk.pulse.PCard { GoogleSignInRows() } }
        if (Build.VERSION.SDK_INT >= 34) item { PasskeyPart(entries.filter { it.type == Passkeys.TYPE }) { open = it } }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.weight(1f).clickable { sources = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("upload", T.accent, 22.dp, Modifier.padding(end = 8.dp)); Text(tr("Import", "İçe aktar"), color = T.text, fontSize = 14.sp)
                }
                Row(Modifier.weight(1f).clickable { editing = VItem(type = 1) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("add", T.accent, 22.dp, Modifier.padding(end = 8.dp)); Text(tr("New login", "Yeni giriş"), color = T.text, fontSize = 14.sp)
                }
            }
            if (msg.isNotEmpty()) Text(msg, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PChip(kind == 0, tr("All", "Hepsi") + " ${entries.size}") { kind = 0 }
                KINDS.forEach { k -> PChip(kind == k, kindName(k) + " ${counts[k] ?: 0}") { kind = k } }
            }
        }
        item { PField(query, { query = it }, tr("Search", "Ara"), Modifier.fillMaxWidth()) }
        groups.forEach { (site, l) ->
            if (l.size == 1) item(key = l[0].id) { VaultRow(l[0]) { open = l[0] } }
            else {
                item(key = "g:$site") {
                    Row(Modifier.fillMaxWidth().clickable { many = if (site in many) many - site else many + site }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.layout.Box(Modifier.padding(end = 12.dp)) { VaultMark(l[0]) }
                        Column(Modifier.weight(1f)) {
                            Text(l[0].name.ifBlank { site }, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(l.map { it.user }.filter { it.isNotBlank() }.joinToString(", "), color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("${l.size}", color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp))
                        PIcon(if (site in many) "chevronUp" else "chevronDown", T.sub, 16.dp)
                    }
                }
                if (site in many) items(l, key = { it.id }) { v -> androidx.compose.foundation.layout.Box(Modifier.padding(start = 34.dp)) { VaultRow(v) { open = v } } }
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 16.dp)) }
    }

    if (sources) SourcesDialog({ sources = false }) { sources = false; pick.launch(arrayOf("*/*")) }
    sealed?.let { (b, n) ->
        var pw by remember(b) { mutableStateOf("") }
        WinAlert({ sealed = null; msg = "" }, title = { Text("Samsung Pass", color = T.text) }, text = {
            Column {
                com.umutk.pulse.extras.ucuzbul.PkField(pw, { pw = it }, tr("Password of the file", "Dosyanın şifresi"), Modifier.fillMaxWidth(), androidx.compose.ui.text.input.KeyboardType.Password, password = true) { bring(b, n, pw) }
                if (msg.isNotEmpty()) Text(msg, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }, confirmButton = { PButton(tr("Open", "Aç")) { bring(b, n, pw) } }, dismissButton = { PButton(tr("Cancel", "İptal")) { sealed = null; msg = "" } }, iconKey = "lock")
    }
    open?.let { v -> ItemDialog(v, onClose = { open = null }, onEdit = { editing = v; open = null }, onDelete = { VaultStore.delete(ctx, v.id); open = null; rev++ },
        onNotes = { t -> v.notes = t; v.updated = System.currentTimeMillis(); VaultStore.upsert(ctx, v); rev++ }) }
    editing?.let { v -> EditDialog(v, onClose = { editing = null }) { VaultStore.upsert(ctx, it); editing = null; rev++ } }
}

/** The keyboard's own switch, set from the vault. */
private fun barTo(c: Context, on: Boolean) { com.umutk.pulse.extras.keyboard.KeyboardPrefs.inlineAutofill = on; com.umutk.pulse.extras.keyboard.KeyboardPrefs.save(c) }

/** The site's own icon, its first letter when it has none; the kind's icon for a card, a note … */
@Composable
private fun VaultMark(v: VItem) {
    if (v.type != 1 && v.type != Passkeys.TYPE) { PIcon(kindIcon(v.type), T.sub, 22.dp); return }
    VaultIcon(v) { androidx.compose.foundation.Image(remember(v.id, v.name) { VaultIcons.letter(v).asImageBitmap() }, null, Modifier.size(22.dp)) }
}

@Composable
private fun VaultRow(v: VItem, end: String = "", onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Box(Modifier.padding(end = 12.dp)) { VaultMark(v) }
        Column(Modifier.weight(1f)) {
            Text(v.name.ifBlank { "-" }, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = when (v.type) { 1, Passkeys.TYPE -> v.user; 3 -> v.fields["number"]?.takeLast(4)?.let { n -> "•••• $n" }.orEmpty(); else -> v.folder }
            if (sub.isNotBlank()) Text(sub, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (end.isNotEmpty()) Text(end, color = T.sub, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun ItemDialog(v: VItem, onClose: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, onNotes: (String) -> Unit = {}) {
    val ctx = LocalContext.current
    var shown by remember { mutableStateOf(setOf<String>()) }
    var sure by remember { mutableStateOf(false) }
    @Composable fun line(label: String, value: String, secret: Boolean, key: String) {
        if (value.isBlank()) return
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, color = T.sub, fontSize = 11.sp)
                val hide = secret && key !in shown
                Text(if (hide) "••••••••" else value, color = T.text, fontSize = 14.sp, fontFamily = if (secret) FontFamily.Monospace else FontFamily.Default, maxLines = if (key == "privateKey") 6 else if (key == "notes") Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis)
            }
            if (secret) PIcon(if (key in shown) "eyeOff" else "eyeOn", T.accent, 20.dp, Modifier.clickable { shown = if (key in shown) shown - key else shown + key }.padding(8.dp))
            PIcon("copy", T.accent, 20.dp, Modifier.clickable { vaultCopy(ctx, value) }.padding(8.dp))
        }
    }
    WinAlert(
        onDismissRequest = onClose,
        title = { Text(v.name.ifBlank { kindName(v.type) }, color = T.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * .6f).dp).verticalScroll(rememberScrollState())) {
                if (v.type == 1) { line(tr("User name", "Kullanıcı adı"), v.user, false, "user"); line(tr("Password", "Şifre"), v.pass, true, "pass") }
                v.uris.forEachIndexed { i, u -> line(if (i == 0) tr("Address", "Adres") else "", u, false, "uri$i") }
                v.fields.filter { it.key !in setOf("credId", "userHandle") }.forEach { (k, f) -> line(fieldLabel(k), f, secretField(k), k) }
                v.uris.firstOrNull { VaultStore.hostOf(it) != null }?.let { u -> PkRow("globe", tr("Open the site", "Siteyi aç")) { openSite(ctx, u) } }
                if (v.totp.isNotBlank()) LiveCode(v.totp)
                line(tr("Authenticator key", "Doğrulayıcı anahtarı"), v.totp, true, "totp")
                if (v.notes.isNotBlank()) {
                    // the note as text, or as a checklist: each line a box, a ticked line struck through (kept in the note as "[x] ")
                    var list by remember { mutableStateOf(v.notes.lines().any { it.startsWith("[x] ") || it.startsWith("[ ] ") }) }
                    var notes by remember { mutableStateOf(v.notes) }
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Notes", "Notlar"), color = T.sub, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        PIcon(if (list) "document" else "check", T.accent, 20.dp, Modifier.clickable { list = !list }.padding(8.dp))
                        PIcon("copy", T.accent, 20.dp, Modifier.clickable { vaultCopy(ctx, notes) }.padding(8.dp))
                    }
                    if (!list) androidx.compose.foundation.text.selection.SelectionContainer { Text(notes, color = T.text, fontSize = 14.sp) }
                    else notes.lines().forEachIndexed { i, raw ->
                        if (raw.isBlank()) return@forEachIndexed
                        val done = raw.startsWith("[x] ")
                        val body = raw.removePrefix("[x] ").removePrefix("[ ] ")
                        Row(Modifier.fillMaxWidth().clickable {
                            val ls = notes.lines().toMutableList(); ls[i] = (if (done) "[ ] " else "[x] ") + body
                            notes = ls.joinToString("\n"); onNotes(notes)
                        }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            PCheck(done, { on -> val ls = notes.lines().toMutableList(); ls[i] = (if (on) "[x] " else "[ ] ") + body; notes = ls.joinToString("\n"); onNotes(notes) })
                            Text(body, color = if (done) T.sub else T.text, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp),
                                textDecoration = if (done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
                        }
                    }
                }
                if (v.folder.isNotBlank()) line(tr("Folder", "Klasör"), v.folder, false, "folder")
                if (sure) Text(tr("Delete this entry?", "Bu kayıt silinsin mi?"), color = T.text, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            }
        },
        confirmButton = { PButton(if (sure) tr("Delete", "Sil") else tr("Edit", "Düzenle"), danger = sure) { if (sure) onDelete() else onEdit() } },
        dismissButton = { Row { PButton(if (sure) tr("Keep", "Kalsın") else tr("Delete", "Sil"), compact = true) { sure = !sure }; PButton(tr("Close", "Kapat"), compact = true, modifier = Modifier.padding(start = 8.dp)) { onClose() } } },
    )
}

@Composable
private fun EditDialog(v: VItem, onClose: () -> Unit, onSave: (VItem) -> Unit) {
    var name by remember { mutableStateOf(v.name) }
    var user by remember { mutableStateOf(v.user) }
    var pass by remember { mutableStateOf(v.pass) }
    var uri by remember { mutableStateOf(v.uris.firstOrNull().orEmpty()) }
    var notes by remember { mutableStateOf(v.notes) }
    var totp by remember { mutableStateOf(v.totp) }
    var scan by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val photo = rememberLauncherForActivityResult(PulsePick.OpenDocument()) { u -> if (u != null) decodeQr(ctx, u)?.takeIf { it.startsWith("otpauth://", true) }?.let { totp = it } }
    if (scan) QrScanDialog({ t -> scan = false; if (t.startsWith("otpauth://", true)) { totp = t; parseOtpauth(t)?.let { a -> if (name.isBlank()) name = a.issuer; if (user.isBlank()) user = a.name } } }, { scan = false; photo.launch(arrayOf("image/*")) }) { scan = false }
    WinAlert(
        onDismissRequest = onClose,
        title = { Text(if (v.name.isBlank() && v.pass.isBlank()) tr("New login", "Yeni giriş") else tr("Edit", "Düzenle"), color = T.text) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PField(name, { name = it }, tr("Name", "Ad"), Modifier.fillMaxWidth())
                if (v.type == 1) {
                    PField(user, { user = it }, tr("User name", "Kullanıcı adı"), Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PField(pass, { pass = it }, tr("Password", "Şifre"), Modifier.weight(1f))
                        PIcon("dice", T.accent, 24.dp, Modifier.clickable { pass = strongPassword() }.padding(start = 10.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PField(totp, { totp = it.trim() }, tr("2FA key", "2FA anahtarı"), Modifier.weight(1f))
                        PkIcon(R.drawable.vault_ic_qr, T.accent, 24.dp, Modifier.clickable { scan = true })
                    }
                    if (totp.isNotBlank()) LiveCode(totp)
                    PField(uri, { uri = it }, tr("Address or app (https://… or androidapp://package)", "Adres ya da uygulama (https://… ya da androidapp://paket)"), Modifier.fillMaxWidth())
                }
                PField(notes, { notes = it }, tr("Notes", "Notlar"), Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            PButton(tr("Save", "Kaydet")) {
                v.name = name.trim(); v.notes = notes
                if (v.type == 1) { v.user = user.trim(); v.pass = pass; v.totp = totp; v.uris = (listOf(uri.trim()).filter { it.isNotEmpty() } + v.uris.drop(1)).distinct() }
                onSave(v)
            }
        },
        dismissButton = { PButton(tr("Cancel", "İptal"), onClick = onClose) },
    )
}
