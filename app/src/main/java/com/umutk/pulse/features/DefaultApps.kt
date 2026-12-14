package com.umutk.pulse.features

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.umutk.pulse.AppIcon
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.T
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Default apps, all in one place: the roles of Android 10+ (browser, phone, SMS, home, assistant...) and the "always open with" choices of
 * other links and files (Wi-Fi sign-in page, camera, pictures, PDF, maps, mail...).
 *
 * A role changes at once with root or Shizuku (`cmd role add-role-holder`; an exclusive role drops its old holder). Without them Android's own
 * Default apps screen opens. An "always" choice can be cleared: Pulse's own ones at once (it may clear its own), another app's on its App info page
 * (Open by default). After clearing, a link that can be opened here is opened, so Android asks again with Always / Just once.
 */
object DefaultApps {
    /** A role (by its id) or an intent whose "always" app is the default. [probe] is what the phone is asked to open; [launch] whether it may be opened to choose. */
    class Entry(val id: String, val en: String, val trn: String, val icon: String, val role: String?, val probe: Intent, val launch: Boolean) {
        val name get() = tr(en, trn)
    }

    private fun view(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addCategory(Intent.CATEGORY_BROWSABLE)
    private fun viewType(type: String) = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://com.umutk.pulse.probe/x"), type)
    private fun app(cat: String) = Intent(Intent.ACTION_MAIN).addCategory(cat)

    val ENTRIES = listOf(
        // roles
        Entry("browser", "Browser", "Tarayıcı", "globe", "android.app.role.BROWSER", view("https://example.com"), true),
        Entry("home", "Home screen", "Ana ekran", "home", "android.app.role.HOME", Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), false),
        Entry("dialer", "Phone", "Telefon", "call", "android.app.role.DIALER", Intent(Intent.ACTION_DIAL), true),
        Entry("sms", "Messages (SMS)", "Mesajlar (SMS)", "send", "android.app.role.SMS", Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")), true),
        Entry("assistant", "Digital assistant", "Dijital asistan", "speak", "android.app.role.ASSISTANT", Intent(Intent.ACTION_ASSIST), false),
        Entry("screening", "Caller ID and spam", "Arayan kimliği ve spam", "shieldOk", "android.app.role.CALL_SCREENING", Intent("android.telecom.CallScreeningService"), false),
        Entry("redirect", "Call redirection", "Arama yönlendirme", "call", "android.app.role.CALL_REDIRECTION", Intent("android.telecom.CallRedirectionService"), false),
        Entry("notes", "Notes (stylus)", "Notlar (kalem)", "edit", "android.app.role.NOTES", Intent("android.intent.action.CREATE_NOTE"), false),
        Entry("wallet", "Wallet", "Cüzdan", "coin", "android.app.role.WALLET", Intent("android.service.quickaccesswallet.action.VIEW_WALLET"), false),
        // "always open with" choices
        Entry("captive", "Wi-Fi sign-in page", "Wi-Fi giriş sayfası", "wifi", null, Intent("android.net.conn.CAPTIVE_PORTAL"), false),
        Entry("camera", "Camera", "Kamera", "camera", null, Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE), true),
        Entry("video_cam", "Video camera", "Video kamera", "record", null, Intent(android.provider.MediaStore.ACTION_VIDEO_CAPTURE), true),
        Entry("gallery", "Pictures", "Resimler", "image", null, viewType("image/*"), false),
        Entry("video", "Videos", "Videolar", "video", null, viewType("video/*"), false),
        Entry("audio", "Music files", "Müzik dosyaları", "volume", null, viewType("audio/*"), false),
        Entry("music", "Music player", "Müzik çalar", "play", null, app(Intent.CATEGORY_APP_MUSIC), true),
        Entry("pdf", "PDF", "PDF", "document", null, viewType("application/pdf"), false),
        Entry("text", "Text files", "Metin dosyaları", "document", null, viewType("text/plain"), false),
        Entry("zip", "Archives (zip)", "Arşivler (zip)", "archive", null, viewType("application/zip"), false),
        Entry("apk", "App installer", "Uygulama yükleyici", "apkPackage", null, viewType("application/vnd.android.package-archive"), false),
        Entry("mail", "E-mail", "E-posta", "send", null, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), true),
        Entry("maps", "Maps", "Haritalar", "myLocation", null, Intent(Intent.ACTION_VIEW, Uri.parse("geo:41.0082,28.9784")), true),
        Entry("market", "App store links", "Uygulama mağazası linkleri", "download", null, Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.umutk.pulse")), true),
        Entry("calendar", "Calendar", "Takvim", "calendar", null, app(Intent.CATEGORY_APP_CALENDAR), true),
        Entry("contacts", "Contacts", "Kişiler", "users", null, app(Intent.CATEGORY_APP_CONTACTS), true),
        Entry("calculator", "Calculator", "Hesap makinesi", "calc", null, app(Intent.CATEGORY_APP_CALCULATOR), true),
        Entry("files", "Files", "Dosyalar", "folder", null, app(Intent.CATEGORY_APP_FILES), true),
        Entry("search", "Web search", "Web araması", "search", null, Intent(Intent.ACTION_WEB_SEARCH), true),
    )

    fun rolesWork() = android.os.Build.VERSION.SDK_INT >= 29

    /** Whether the role exists on this phone (Notes and Wallet are Android 14). */
    fun roleAvailable(c: Context, role: String): Boolean = rolesWork() && runCatching {
        c.getSystemService(android.app.role.RoleManager::class.java)?.isRoleAvailable(role) == true
    }.getOrDefault(false)

    /** The apps that can take this entry (by package, one row each). */
    fun candidates(c: Context, e: Entry): List<String> {
        val pm = c.packageManager
        val acts = runCatching { pm.queryIntentActivities(e.probe, PackageManager.MATCH_ALL).map { it.activityInfo.packageName } }.getOrDefault(emptyList())
        val svcs = runCatching { pm.queryIntentServices(e.probe, PackageManager.MATCH_ALL).map { it.serviceInfo.packageName } }.getOrDefault(emptyList())
        // the assistant role also goes to apps with a voice interaction service
        val voice = if (e.id == "assistant") runCatching { pm.queryIntentServices(Intent("android.service.voice.VoiceInteractionService"), 0).map { it.serviceInfo.packageName } }.getOrDefault(emptyList()) else emptyList()
        return (acts + svcs + voice).filter { it != "android" }.distinct()
    }

    /** The app that opens this now: the role holder, the "always" app, or null when Android asks (or nothing can). */
    fun holder(c: Context, e: Entry): String? {
        if (e.role != null && rolesWork()) {
            if (Privilege.mode != Privilege.Mode.None) {
                val out = Privilege.run("cmd role get-role-holders --user 0 ${e.role}").text.trim()
                if (out.isNotEmpty() && !out.contains("Exception") && !out.contains(' ')) return out.split(';').first()
                if (out.isEmpty()) return null
            }
            if (runCatching { c.getSystemService(android.app.role.RoleManager::class.java)?.isRoleHeld(e.role) == true }.getOrDefault(false)) return c.packageName
        }
        val r = runCatching { c.packageManager.resolveActivity(e.probe, PackageManager.MATCH_DEFAULT_ONLY) }.getOrNull() ?: return null
        val p = r.activityInfo?.packageName ?: return null
        // the system's "Open with" sheet answers when there is no default
        if (p == "android" || r.activityInfo.name.endsWith("ResolverActivity")) return null
        return p
    }

    /** Makes [pkg] the role's holder (root or Shizuku). True when the phone reports it afterwards. */
    fun setRole(c: Context, role: String, pkg: String): Boolean {
        if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
        if (Privilege.mode == Privilege.Mode.None) return false
        Privilege.run("cmd role add-role-holder --user 0 $role $pkg 0")
        return Privilege.run("cmd role get-role-holders --user 0 $role").text.contains(pkg)
    }

    /** Takes the role from every holder (Android asks again, or uses nothing). */
    fun clearRole(role: String): Boolean {
        if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
        if (Privilege.mode == Privilege.Mode.None) return false
        Privilege.run("cmd role clear-role-holders --user 0 $role 0")
        return true
    }

    /** Clears Pulse's own "always" choices (every one of them: Android keeps them per app). */
    fun clearOwn(c: Context) { runCatching { c.packageManager.clearPackagePreferredActivities(c.packageName) } }

    fun label(c: Context, pkg: String?): String = if (pkg == null) tr("Ask every time", "Her seferinde sor") else runCatching {
        c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    fun openSystemDefaults(c: Context) {
        val tries = listOf(Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS), Intent(android.provider.Settings.ACTION_SETTINGS))
        tries.firstOrNull { i -> runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
    }

    fun openAppInfo(c: Context, pkg: String) {
        runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Opens the entry's link so Android shows "Always / Just once" (only when nothing is the default). */
    fun askAndroid(c: Context, e: Entry): Boolean = e.launch && runCatching { c.startActivity(Intent(e.probe).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}

/** The Default apps page of the App manager. */
@Composable
fun DefaultAppsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler { onBack() }
    var rev by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<DefaultApps.Entry?>(null) }
    var priv by remember { mutableStateOf(Privilege.mode != Privilege.Mode.None) }
    // the entries this phone has, with their current app (read off the main thread: role holders come from a shell)
    var rows by remember { mutableStateOf<List<Pair<DefaultApps.Entry, String?>>?>(null) }
    LaunchedEffect(rev) {
        rows = withContext(Dispatchers.IO) {
            if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
            priv = Privilege.mode != Privilege.Mode.None
            DefaultApps.ENTRIES.filter { e -> e.role == null || DefaultApps.roleAvailable(ctx, e.role) }
                .filter { e -> DefaultApps.candidates(ctx, e).isNotEmpty() }
                .map { e -> e to DefaultApps.holder(ctx, e) }
        }
    }
    // coming back from Android's screens: read again
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycle) {
        val ob = androidx.lifecycle.LifecycleEventObserver { _, ev -> if (ev == androidx.lifecycle.Lifecycle.Event.ON_RESUME) rev++ }
        lifecycle.addObserver(ob); onDispose { lifecycle.removeObserver(ob) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            Text(tr("Default apps", "Varsayılan uygulamalar"), color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.size(40.dp).clickable { DefaultApps.openSystemDefaults(ctx) }, contentAlignment = Alignment.Center) { PIcon("settings", T.sub, 20.dp) }
        }
        Text(if (priv) tr("Root or Shizuku: a tap changes the app at once.", "Root ya da Shizuku: dokununca uygulama hemen değişir.")
            else tr("Without root or Shizuku, roles open Android's Default apps; an \"always\" choice can still be cleared.", "Root ya da Shizuku olmadan roller Android'in Varsayılan uygulamalar ekranını açar; \"her zaman\" seçimi yine de temizlenebilir."),
            color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
        if (note.isNotEmpty()) Text(note, color = T.accent, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
        val list = rows
        if (list == null) Text(tr("Reading…", "Okunuyor…"), color = T.sub, fontSize = 13.sp)
        else LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            val roles = list.filter { it.first.role != null }
            val others = list.filter { it.first.role == null }
            if (roles.isNotEmpty()) item(key = "h_roles") { Text(tr("Roles", "Roller"), color = T.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) }
            items(roles, key = { it.first.id }) { (e, h) -> DefRow(e, h) { open = e } }
            if (others.isNotEmpty()) item(key = "h_open") { Text(tr("Opens with", "Şununla açılır"), color = T.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)) }
            items(others, key = { it.first.id }) { (e, h) -> DefRow(e, h) { open = e } }
        }
    }

    open?.let { e ->
        val cur = rows?.firstOrNull { it.first.id == e.id }?.second
        val cands = remember(e) { DefaultApps.candidates(ctx, e) }
        fun done(msg: String) { note = msg; open = null; rev++ }
        Dialog(onDismissRequest = { open = null }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius)).background(T.panel).padding(vertical = 12.dp)) {
                Text(e.name, color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
                Text(tr("Now: ", "Şu an: ") + DefaultApps.label(ctx, cur), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp))
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()).padding(top = 6.dp)) {
                    cands.forEach { pkg ->
                        val pick = {
                            if (e.role != null) {
                                if (priv) scope.launch {
                                    val ok = withContext(Dispatchers.IO) { DefaultApps.setRole(ctx, e.role, pkg) }
                                    done(if (ok) tr("${e.name}: ${DefaultApps.label(ctx, pkg)}", "${e.name}: ${DefaultApps.label(ctx, pkg)}") else tr("The phone did not take it.", "Telefon kabul etmedi."))
                                } else { DefaultApps.openSystemDefaults(ctx); open = null }
                            } else if (pkg != cur) {
                                // an "always" app is set by Android's own sheet: clear the old one, then open the link so Android asks
                                if (cur == ctx.packageName) DefaultApps.clearOwn(ctx)
                                if (cur != null && cur != ctx.packageName) { DefaultApps.openAppInfo(ctx, cur); done(tr("Clear \"Open by default\" of ${DefaultApps.label(ctx, cur)}, then choose ${DefaultApps.label(ctx, pkg)} with Always.", "${DefaultApps.label(ctx, cur)} için \"Varsayılan olarak aç\"ı temizleyin, sonra Her zaman ile ${DefaultApps.label(ctx, pkg)} seçin.")) }
                                else if (DefaultApps.askAndroid(ctx, e)) done(tr("Pick ${DefaultApps.label(ctx, pkg)} and Always.", "${DefaultApps.label(ctx, pkg)} ve Her zaman'ı seçin."))
                                else done(tr("Cleared. Android asks next time; pick ${DefaultApps.label(ctx, pkg)} with Always.", "Temizlendi. Android bir dahaki sefere sorar; Her zaman ile ${DefaultApps.label(ctx, pkg)} seçin."))
                            } else open = null
                        }
                        Row(Modifier.fillMaxWidth().clickable { pick() }.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            PRadio(pkg == cur) { pick() }
                            Spacer(Modifier.width(6.dp))
                            AppIcon(pkg, 28.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(DefaultApps.label(ctx, pkg), color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // clearing: a role loses its holder (root or Shizuku); an "always" app is forgotten (Pulse's own at once, another app on its App info page)
                    if (cur != null) PButton(tr("Clear default", "Varsayılanı temizle"), compact = true) {
                        when {
                            e.role != null && priv -> scope.launch { withContext(Dispatchers.IO) { DefaultApps.clearRole(e.role) }; done(tr("${e.name}: cleared", "${e.name}: temizlendi")) }
                            e.role != null -> { DefaultApps.openSystemDefaults(ctx); open = null }
                            cur == ctx.packageName -> { DefaultApps.clearOwn(ctx); done(tr("Pulse is no longer the default here; Android asks next time.", "Pulse artık burada varsayılan değil; Android bir dahaki sefere sorar.")) }
                            else -> { DefaultApps.openAppInfo(ctx, cur); done(tr("Tap \"Open by default\" > Clear defaults.", "\"Varsayılan olarak aç\" > Varsayılanları temizle'ye dokunun.")) }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    PButton(tr("Close", "Kapat"), compact = true) { open = null }
                }
            }
        }
    }
}

@Composable
private fun DefRow(e: DefaultApps.Entry, holder: String?, onClick: () -> Unit) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(T.accent.copy(alpha = .12f)), contentAlignment = Alignment.Center) { PIcon(e.icon, T.accent, 20.dp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(e.name, color = T.text, fontSize = 15.sp)
            Text(DefaultApps.label(ctx, holder), color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (holder != null) AppIcon(holder, 26.dp)
        Spacer(Modifier.width(6.dp))
        PIcon("chevron", T.sub, 18.dp, Modifier.padding(start = 2.dp))
    }
}
