package com.umutk.pulse.features

import com.umutk.pulse.Shell
import com.umutk.pulse.tr
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.umutk.pulse.WinAlert
import com.umutk.pulse.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.AppIcon
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PHead
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private class CompRow(val name: String, val exported: Boolean)
private class ActionRow(val action: String, val component: String)

/** A plain-language function the app can perform, with the icon that stands for it. */
private data class Fn(val label: String, val icon: String)

private val FN_OTHER = Fn("Other actions", "apps")

// Matched against the action string in order, first hit wins. Keep "SENDTO" above "SEND".
private val FN_RULES: List<Pair<String, Fn>> = listOf(
    "SENDTO" to Fn("Messages", "messages"),
    "SMS" to Fn("Messages", "messages"),
    "VIEW" to Fn("Opens links or files", "open"),
    "SEND" to Fn("Shares content", "share"),
    "CAPTURE" to Fn("Camera", "image"),
    "CALL" to Fn("Phone calls", "phone"),
    "DIAL" to Fn("Phone calls", "phone"),
    "PICK" to Fn("Picks files", "openFolder"),
    "GET_CONTENT" to Fn("Picks files", "openFolder"),
    "OPEN_DOCUMENT" to Fn("Picks files", "openFolder"),
    "BOOT" to Fn("Starts at boot", "power"),
    "ALARM" to Fn("Alarms", "clock"),
    "BLUETOOTH" to Fn("Bluetooth", "wifi"),
    "LOCATION" to Fn("Location", "compass"),
    "WIFI" to Fn("Network", "wifi"),
    "CONNECTIVITY" to Fn("Network", "wifi"),
    "PACKAGE" to Fn("App install and removal", "apps"),
    "SCREEN" to Fn("Screen events", "phone"),
    "USER_PRESENT" to Fn("Screen events", "phone"),
    "BATTERY" to Fn("Battery events", "batteryFull"),
    "VOICE" to Fn("Voice", "voice"),
    "ASSIST" to Fn("Voice", "voice"),
    "NOTIFICATION" to Fn("Notifications", "notifications"),
    "SEARCH" to Fn("Search", "search"),
)

private fun fnFor(action: String): Fn =
    FN_RULES.firstOrNull { action.contains(it.first, ignoreCase = true) }?.second ?: FN_OTHER

private class Details(
    val label: String,
    val version: String,
    val isSystem: Boolean,
    val hidden: Boolean,
    val activities: List<CompRow>,
    val services: List<CompRow>,
    val receivers: List<CompRow>,
    val actions: List<ActionRow>,
    val actionsNote: String?,
    val functions: List<Pair<Fn, Int>>,
    val permissions: List<String>,
)

private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
private val COMPONENT_TAGS = setOf("activity", "activity-alias", "service", "receiver")

/** Loads everything the details screen shows. Runs on IO. */
private fun loadDetails(ctx: Context, pkg: String): Details {
    val pm = ctx.packageManager
    val flags = PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
        PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS or PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_UNINSTALLED_PACKAGES
    // a hidden app (pm hide) is found only with MATCH_UNINSTALLED_PACKAGES: its page shows its activities and its uninstall button too
    // an app removed in the meantime (NameNotFoundException) gives an empty page with a note instead of a crash
    val pi = runCatching { pm.getPackageInfo(pkg, flags) }.getOrNull() ?: throw IllegalStateException(tr("App not found: $pkg", "Uygulama bulunamadı: $pkg"))
    val ai = pi.applicationInfo ?: throw IllegalStateException("No application info for $pkg")

    // PackageInfo carries no intent filters, so the action strings come from the manifest itself.
    val manifest = try {
        manifestActions(ctx, pkg) to null
    } catch (e: Exception) {
        emptyList<ActionRow>() to "Could not read the manifest (${e.javaClass.simpleName})"
    }
    val actions = manifest.first.sortedWith(compareBy({ it.action }, { it.component }))

    return Details(
        label = ai.loadLabel(pm).toString(),
        version = pi.versionName ?: "",
        isSystem = ai.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0,
        hidden = runCatching { pm.getPackageInfo(pkg, 0); false }.getOrDefault(true),
        activities = pi.activities.orEmpty().map { CompRow(it.name, it.exported) },
        services = pi.services.orEmpty().map { CompRow(it.name, it.exported) },
        receivers = pi.receivers.orEmpty().map { CompRow(it.name, it.exported) },
        actions = actions,
        actionsNote = manifest.second,
        functions = actions.groupBy { fnFor(it.action) }.map { (fn, list) -> fn to list.size }
            .sortedByDescending { it.second },
        permissions = pi.requestedPermissions.orEmpty().sorted(),
    )
}

/** Walks AndroidManifest.xml of the target APK and collects action strings under each component's intent filters. */
private fun manifestActions(ctx: Context, pkg: String): List<ActionRow> {
    val out = mutableListOf<ActionRow>()
    val parser = ctx.createPackageContext(pkg, 0).assets.openXmlResourceParser("AndroidManifest.xml")
    try {
        var component: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name) {
                    in COMPONENT_TAGS -> component = qualify(pkg, parser.getAttributeValue(ANDROID_NS, "name"))
                    "action" -> component?.let { c ->
                        parser.getAttributeValue(ANDROID_NS, "name")?.let { out += ActionRow(it, c) }
                    }
                }
            } else if (event == XmlPullParser.END_TAG && parser.name in COMPONENT_TAGS) {
                component = null
            }
            event = parser.next()
        }
    } finally {
        parser.close()
    }
    return out.distinctBy { it.action to it.component }
}

/**
 * Copies the installed APK to Downloads/Pulse/extract. A split install (app bundle) goes into one .apks zip with
 * base.apk and the splits. Returns the note to show: the saved path or the reason it failed. Runs on IO.
 */
/** Where Extract APK writes: a folder chosen in Settings, by default Downloads/Pulse/extract. */
object ApkExtract {
    private fun prefs(c: Context) = c.getSharedPreferences("p", Context.MODE_PRIVATE)
    fun path(c: Context): String = prefs(c).getString("apkExtractDir", null) ?: File(Downloads.defaultDir(), "Pulse/extract").path
    fun dir(c: Context): File = File(path(c))
    fun set(c: Context, p: String) { prefs(c).edit().putString("apkExtractDir", p).apply() }
}

/** The app's icon as a 512 px PNG in Pictures/Pulse; returns what to tell the person. */
internal fun extractIcon(ctx: Context, pkg: String): String = try {
    val pm = ctx.packageManager
    val label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES)).toString().replace(Regex("[^\\p{L}\\p{N} .-]"), "_").ifBlank { pkg }
    val bmp = (runCatching { pm.getApplicationIcon(pkg) }.getOrNull() ?: pm.getApplicationInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES).loadIcon(pm)).let { androidx.core.graphics.drawable.DrawableCompat.wrap(it) }.let { d ->
        val b = android.graphics.Bitmap.createBitmap(512, 512, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b); d.setBounds(0, 0, 512, 512); d.draw(c); b
    }
    val name = "$label.png"
    if (android.os.Build.VERSION.SDK_INT >= 29) {
        val cv = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, name); put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Pulse")
        }
        val uri = ctx.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)!!
        ctx.contentResolver.openOutputStream(uri)!!.use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        tr("Icon saved: Pictures/Pulse/$name", "Simge kaydedildi: Pictures/Pulse/$name")
    } else {
        val dir = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PICTURES), "Pulse").apply { mkdirs() }
        File(dir, name).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        tr("Icon saved: ${File(dir, name).path}", "Simge kaydedildi: ${File(dir, name).path}")
    }
} catch (e: Exception) { tr("The icon could not be saved: ", "Simge kaydedilemedi: ") + (e.message ?: e.javaClass.simpleName) }

internal fun extractApp(ctx: Context, pkg: String): String {
    val pm = ctx.packageManager
    val pi = runCatching { pm.getPackageInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES) }.getOrNull() ?: return tr("App not found", "Uygulama bulunamadı")
    val ai = pi.applicationInfo ?: return "Could not read"
    val splits = ai.splitSourceDirs.orEmpty().toList()
    val files = listOf(File(ai.sourceDir)) + splits.map { File(it) }
    if (files.any { !it.canRead() }) return "Could not read"
    val name = listOf(ai.loadLabel(pm).toString(), pi.versionName.orEmpty())
        .filter { it.isNotBlank() }.joinToString("-").replace(Regex("[^\\p{L}\\p{N} .-]"), "_")
    val dir = ApkExtract.dir(ctx).apply { mkdirs() }
    return try {
        val out = if (splits.isEmpty()) {
            File(dir, "$name.apk").also { files[0].copyTo(it, overwrite = true) }
        } else {
            File(dir, "$name.apks").also { target ->
                ZipOutputStream(target.outputStream().buffered(1 shl 20)).use { zos ->
                    zos.setLevel(0) // APKs are packed already: stored, not squeezed again
                    val buf = ByteArray(1 shl 20)
                    files.forEachIndexed { i, f ->
                        zos.putNextEntry(ZipEntry(if (i == 0) "base.apk" else f.name))
                        f.inputStream().use { ins -> while (true) { val k = ins.read(buf); if (k < 0) break; zos.write(buf, 0, k) } }
                        zos.closeEntry()
                    }
                }
            }
        }
        "Saved to ${out.path}"
    } catch (e: Exception) {
        "Extract failed: ${e.message ?: e.javaClass.simpleName}"
    }
}

private fun qualify(pkg: String, name: String?): String? = when {
    name == null -> null
    name.startsWith(".") -> pkg + name
    !name.contains('.') -> "$pkg.$name"
    else -> name
}

@Composable
fun AppDetailsScreen(pkg: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    MonoAccent()
    val scope = rememberCoroutineScope()
    var details by remember(pkg) { mutableStateOf<Details?>(null) }
    var error by remember(pkg) { mutableStateOf<String?>(null) }
    var note by remember(pkg) { mutableStateOf("") }
    var confirmUninstall by remember(pkg) { mutableStateOf(false) }
    // the sections fold away (only the links are open at first); one search filters them all
    // every section starts folded (the links too), so the page opens short; a tap on a title opens it
    var open by androidx.compose.runtime.saveable.rememberSaveable(pkg) { mutableStateOf(emptySet<String>()) }
    // a screen of the app picked to become a gesture or a panel icon: (class, intent action)
    var asGesture by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var q by remember(pkg) { mutableStateOf("") }
    val links by androidx.compose.runtime.produceState(emptyList<Pair<String, Boolean>>(), pkg) { value = withContext(Dispatchers.IO) { appLinks(ctx, pkg) } }

    LaunchedEffect(pkg) {
        withContext(Dispatchers.IO) { runCatching { loadDetails(ctx, pkg) } }
            .onSuccess { details = it }
            .onFailure { error = it.message ?: "Package not found" }
    }

    BackHandler { onBack() }

    val d = details
    // a tap on an activity, service, receiver or intent action runs it; the result is said in the note under the buttons
    fun kindOf(name: String): String = when {
        d?.services?.any { it.name == name } == true -> "service"
        d?.receivers?.any { it.name == name } == true -> "receiver"
        else -> "activity"
    }
    fun runComp(name: String, action: String?) {
        val kind = kindOf(name)
        val intent = (if (action != null) Intent(action) else Intent()).setComponent(android.content.ComponentName(pkg, name))
        note = runCatching {
            when (kind) {
                "service" -> ctx.startService(intent)
                "receiver" -> ctx.sendBroadcast(intent)
                else -> ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            when (kind) {
                "receiver" -> tr("Sent to ${name.substringAfterLast('.')} (it may ignore it)", "${name.substringAfterLast('.')} alıcısına gönderildi (yoksayabilir)")
                else -> tr("Started ${name.substringAfterLast('.')}", "${name.substringAfterLast('.')} başlatıldı")
            }
        }.getOrElse { err ->
            // a component the app keeps private (not exported) is refused to another app: with root or Shizuku the shell starts it (am), as the system's own tools do
            if ((com.umutk.pulse.Shell.root == true || com.umutk.pulse.Shell.shizukuOk()) && (err is SecurityException || (err.message ?: "").contains("not exported"))) {
                val flag = if (action != null) " -a $action" else ""
                val cmd = when (kind) { "service" -> "am startservice$flag -n $pkg/$name"; "receiver" -> "am broadcast$flag -n $pkg/$name"; else -> "am start$flag -n $pkg/$name" }
                val out = runCatching { com.umutk.pulse.Shell.run(cmd).trim() }.getOrDefault("")
                if (out.contains("Error", true) || out.contains("Exception", true)) tr("Could not start it: ", "Başlatılamadı: ") + out.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
                else tr("Started ${name.substringAfterLast('.')} (through the shell)", "${name.substringAfterLast('.')} başlatıldı (kabuk üzerinden)")
            } else tr("Could not start it: ", "Başlatılamadı: ") + (err.message ?: err.javaClass.simpleName)
        }
    }
    val overview by androidx.compose.runtime.produceState<AppOverview?>(null, pkg, StorageTick.n) { value = withContext(Dispatchers.IO) { runCatching { loadOverview(ctx, pkg) }.getOrNull() } }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    var askDebloat by remember(pkg) { mutableStateOf(false) }
    var appOn by remember(pkg) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(overview) { overview?.let { appOn = it.enabled } }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp)) {
        item {
            // the top bar: back, and on the right the system's page, the APK and the hidden app's way back
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("back", com.umutk.pulse.T.text, 22.dp) }
                Text(tr("App info", "Uygulama bilgisi"), color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 6.dp))
                @Composable fun top(icon: String, f: () -> Unit) = Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).clickable(onClick = f), contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon(icon, T.text, 22.dp) }
                if (d != null && d.hidden) top("visibility") { val ok = com.umutk.pulse.extras.gamehub.setGameHidden(ctx, pkg, false, quiet = true); note = if (ok) tr("Shown again", "Yeniden gösterildi") else tr("Root or Shizuku is needed", "Root ya da Shizuku gerekli") }
                top("androidHead") { scope.launch { note = tr("Extracting…", "Çıkarılıyor…"); note = withContext(Dispatchers.IO) { extractApp(ctx, pkg) } } }
            }
            // a tap on the icon saves it as a picture (Pictures/Pulse)
            AppInfoHeader(pkg, d?.label ?: pkg, d?.version ?: "", overview) { scope.launch { note = withContext(Dispatchers.IO) { extractIcon(ctx, pkg) } } }
            if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp)
            error?.let { Text(it, color = T.sub, fontSize = 13.sp) }
        }
        overview?.let { o -> item(key = "overview") {
            Column { AppInfoGroups(ctx, pkg, o, links.size, onLinks = { open = open + "links" }) { open = open + "perm"; scope.launch { listState.animateScrollToItem(listState.layoutInfo.totalItemsCount - 1) } } }
        } }
        if (d != null) item(key = "advTitle") { Text(tr("Advanced", "Gelişmiş"), color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, top = 10.dp)) }

        if (d != null) {
            // the app's links (the web addresses it opens): folded like the rest, with a button to the system's own page for them
            if (links.isNotEmpty() || android.os.Build.VERSION.SDK_INT >= 31) {
                section(tr("Links", "Linkler") + " (${links.size})", "link", "links" in open) { open = if ("links" in open) open - "links" else open + "links" }
                if ("links" in open) {
                    items(links, key = { "ln|" + it.first }) { (host, ok) -> IconCard("globe", host, if (ok) tr("Opens in the app", "Uygulamada açılır") else tr("Opens in the browser", "Tarayıcıda açılır")) }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            PButton(tr("See", "Gör"), compact = true) {
                                runCatching { ctx.startActivity(Intent(if (android.os.Build.VERSION.SDK_INT >= 31) Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS else Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                        }
                    }
                }
            }
            // one search for the functions, activities, services, receivers, actions and permissions below
            item {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.PField(q, { q = it }, tr("Search", "Ara"), Modifier.weight(1f))
                    if (q.isNotEmpty()) Box(Modifier.padding(start = 6.dp).size(36.dp).clickable { q = "" }, contentAlignment = Alignment.Center) { com.umutk.pulse.extras.gamehub.FluentIcon("close", T.sub, 18.dp) }
                }
            }
            fun hit(vararg t: String) = q.isBlank() || t.any { it.contains(q, true) }
            // a search opens every section that has something to show
            fun isOpen(k: String) = k in open || q.isNotBlank()
            fun toggle(k: String) { open = if (k in open) open - k else open + k }
            val fns = d.functions.filter { hit(it.first.label) }
            section("Functions (${fns.size})", "bolt", isOpen("fn")) { toggle("fn") }
            if (isOpen("fn")) {
                if (fns.isEmpty() && d.actionsNote == null) item { Text("None declared", color = T.sub, fontSize = 12.sp) }
                items(fns, key = { "fn|" + it.first.label }) { (fn, n) -> IconCard(fn.icon, fn.label, "$n intent action" + if (n == 1) "" else "s", bold = true) }
            }
            val acts = d.activities.filter { hit(it.name) }
            section("Activities (${acts.size})", "open", isOpen("act")) { toggle("act") }
            if (isOpen("act")) components(acts, "open", onPin = { c -> pinShortcut(ctx, pkg, c.name, null, c.name.substringAfterLast('.')).let { note = it } },
                onGesture = { c -> asGesture = c.name to null }) { runComp(it.name, null) }
            val svcs = d.services.filter { hit(it.name) }
            section("Services (${svcs.size})", "services", isOpen("svc")) { toggle("svc") }
            if (isOpen("svc")) components(svcs, "services") { runComp(it.name, null) }
            val recs = d.receivers.filter { hit(it.name) }
            section("Receivers (${recs.size})", "sensors", isOpen("rec")) { toggle("rec") }
            if (isOpen("rec")) components(recs, "sensors") { runComp(it.name, null) }

            val acs = d.actions.filter { hit(it.action, it.component) }
            section("Intent actions (${acs.size})", "share", isOpen("ia")) { toggle("ia") }
            if (isOpen("ia")) {
                if (d.actionsNote != null) item { Text(d.actionsNote, color = T.sub, fontSize = 12.sp) }
                else if (acs.isEmpty()) item { Text("None declared", color = T.sub, fontSize = 12.sp) }
                items(acs, key = { it.action + "|" + it.component }) { a ->
                    val activity = d.activities.any { it.name == a.component }
                    IconCard(fnFor(a.action).icon, a.action, a.component, onClick = { runComp(a.component, a.action) },
                        onPin = if (activity) ({ note = pinShortcut(ctx, pkg, a.component, a.action, a.action.substringAfterLast('.').lowercase().replaceFirstChar { it.uppercase() }) }) else null,
                        onGesture = if (activity) ({ asGesture = a.component to a.action }) else null)
                }
            }

            val perms = d.permissions.filter { hit(it) }
            section("Permissions (${perms.size})", "lock", isOpen("perm")) { toggle("perm") }
            if (isOpen("perm")) {
                if (perms.isEmpty()) item { Text("None requested", color = T.sub, fontSize = 12.sp) }
                items(perms, key = { "perm|$it" }) { p ->
                    // each permission is a switch: on when granted; a change goes through root or Shizuku (pm grant / revoke), never the system's App info page
                    var rev by remember { androidx.compose.runtime.mutableIntStateOf(0) }
                    val granted = remember(rev) { ctx.packageManager.checkPermission(p, pkg) == android.content.pm.PackageManager.PERMISSION_GRANTED }
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(permName(p), color = T.text, fontSize = 14.sp)
                            Text(p, color = T.sub, fontSize = 11.sp, maxLines = 1)
                        }
                        com.umutk.pulse.PSwitch(granted, { on ->
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    val P = com.umutk.pulse.extras.blackout.Privilege
                                    if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }
                                    if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) false else { P.run("pm ${if (on) "grant" else "revoke"} $pkg $p"); (ctx.packageManager.checkPermission(p, pkg) == android.content.pm.PackageManager.PERMISSION_GRANTED) == on }
                                }
                                if (!ok) note = tr("Not changed: needs root or Shizuku, and only runtime permissions can be switched", "Değişmedi: root ya da Shizuku gerekir ve yalnız çalışma anı izinleri değiştirilebilir")
                                rev++
                            }
                        })
                    }
                }
            }
        }
    }

    AppInfoPill(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp), d != null && !d.isSystem,
        onOpen = {
            val launch = ctx.packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) ctx.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) else note = tr("${d?.label ?: pkg} has no screen to open", "${d?.label ?: pkg} açılacak ekranı yok")
        },
        onUninstall = { confirmUninstall = true },
        onStop = { scope.launch { withContext(Dispatchers.IO) { Shell.run("am force-stop $pkg") }; note = tr("${d?.label ?: pkg} was stopped", "${d?.label ?: pkg} durduruldu") } },
        enabled = appOn, onDisable = { scope.launch {
            val on = appOn != true
            val ok = withContext(Dispatchers.IO) {
                val P = com.umutk.pulse.extras.blackout.Privilege
                if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }
                if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) false else { P.run(if (on) "pm enable $pkg" else "pm disable-user --user 0 $pkg"); runCatching { ctx.packageManager.getApplicationInfo(pkg, android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS).enabled == on }.getOrDefault(false) }
            }
            if (ok) { appOn = on; note = if (on) tr("Enabled", "Etkinleştirildi") else tr("Disabled", "Devre dışı bırakıldı") } else note = tr("Needs root or Shizuku", "Root ya da Shizuku gerekir")
        } },
        onDebloat = if (d != null && d.isSystem) ({ askDebloat = true }) else null)
    }

    asGesture?.let { (cls, action) -> GestureTargetDialog(pkg, cls, action, onDone = { note = it; asGesture = null }) { asGesture = null } }

    // a system app: removed for this user, as the Debloat page does (it can be brought back there); what the list knows about it is said first
    if (askDebloat && d != null) {
        val about by androidx.compose.runtime.produceState<Pair<String, String>?>(null, pkg) { value = withContext(Dispatchers.IO) { runCatching { debloatInfo(ctx, pkg) }.getOrNull() } }
        val go = {
            askDebloat = false
            scope.launch {
                val out = withContext(Dispatchers.IO) { debloatRemove(ctx, pkg) }
                if (out == null) onBack() else note = out
            }
            Unit
        }
        val winBtn = com.umutk.pulse.LocalWindowLook.current.id in com.umutk.pulse.winButtonLooks
        WinAlert(
            onDismissRequest = { askDebloat = false },
            title = { Text("Debloat") },
            text = { Text(d.label + (about?.let { (level, text) -> " · $level" + (if (text.isNotBlank()) "\n\n" + text.take(500) else "") } ?: ""), color = T.sub) },
            confirmButton = { if (winBtn) androidx.compose.material3.TextButton(go) { Text(tr("Remove", "Kaldır")) } else PButton(tr("Remove", "Kaldır"), danger = true, onClick = go) },
            dismissButton = { if (winBtn) androidx.compose.material3.TextButton({ askDebloat = false }) { Text(tr("Cancel", "Vazgeç")) } else PButton(tr("Cancel", "Vazgeç")) { askDebloat = false } },
            warn = true,
        )
    }

    if (confirmUninstall && d != null) {
        val uninstall = {
            confirmUninstall = false
            // root or Shizuku removes it at once; otherwise Android asks. The page closes and the list drops the app when it is gone
            AppUninstall.run(ctx, pkg) { ok -> if (ok) onBack() }
        }
        // the Windows looks frame the button themselves, so they get a plain TextButton inside it
        val winBtn = com.umutk.pulse.LocalWindowLook.current.id in com.umutk.pulse.winButtonLooks
        WinAlert(
            onDismissRequest = { confirmUninstall = false },
            title = { Text("Uninstall") },
            text = { Text(if (com.umutk.pulse.extras.blackout.Privilege.mode != com.umutk.pulse.extras.blackout.Privilege.Mode.None) "Uninstall ${d.label}?" else "Uninstall ${d.label}? The system will ask you to confirm the removal.", color = T.sub) },
            confirmButton = { if (winBtn) androidx.compose.material3.TextButton(uninstall) { Text("Uninstall") } else PButton("Uninstall", danger = true, onClick = uninstall) },
            dismissButton = { if (winBtn) androidx.compose.material3.TextButton({ confirmUninstall = false }) { Text("Cancel") } else PButton("Cancel") { confirmUninstall = false } },
            warn = true,
        )
    }
}

@Composable
private fun IconCard(icon: String, title: String, subtitle: String, bold: Boolean = false, onClick: (() -> Unit)? = null, onPin: (() -> Unit)? = null, onGesture: (() -> Unit)? = null) {
    PCard(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FluIcon(icon, 20.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = T.text, fontSize = 13.sp, fontWeight = if (bold) FontWeight.SemiBold else null)
                Text(subtitle, color = T.sub, fontSize = 11.sp)
            }
            // put on the home screen as a shortcut (as a shortcut maker does)
            // as a gesture of an edge handle, or an icon on a panel
            if (onGesture != null) Box(Modifier.size(36.dp).clickable(onClick = onGesture), contentAlignment = Alignment.Center) { com.umutk.pulse.extras.gamehub.FluentIcon("touch", T.sub, 18.dp) }
            if (onPin != null) Box(Modifier.size(36.dp).clickable(onClick = onPin), contentAlignment = Alignment.Center) { com.umutk.pulse.extras.gamehub.FluentIcon("home", T.sub, 18.dp) }
        }
    }
}

/** The page's icons: the filled Fluent glyph in its own Fluent colour; with line icons chosen for menus, the thin Fluent outline in the text colour. */
@Composable
private fun FluIcon(key: String, size: androidx.compose.ui.unit.Dp) {
    if (com.umutk.pulse.IconStyle.of(com.umutk.pulse.IconCat.MENU) != "line" && com.umutk.pulse.FluentColor.map.containsKey(key)) com.umutk.pulse.FluentColorGlyph(key, T.text, size)
    else com.umutk.pulse.extras.gamehub.FluentIcon(key, T.text, size)
}

private fun LazyListScope.section(title: String, icon: String, expanded: Boolean, onToggle: () -> Unit) {
    item(key = "sec|$title".substringBefore(" (")) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp).clickable(onClick = onToggle).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            FluIcon(icon, 18.dp)
            Spacer(Modifier.width(6.dp))
            // the look's own text colour (white on dark, black on light), not the accent: a dark accent could not be read on a dark page
            // upper case by the language shown, so the Turkish "i" becomes "İ" (Linkler -> LİNKLER), not "I"
            Text(title.uppercase(java.util.Locale.forLanguageTag(tr("en", "tr"))), color = T.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.graphicsLayer { rotationZ = if (expanded) 180f else 0f }) { com.umutk.pulse.extras.gamehub.FluentIcon("chevron", T.sub, 16.dp) }
        }
    }
}

private fun LazyListScope.components(list: List<CompRow>, icon: String, onPin: ((CompRow) -> Unit)? = null, onGesture: ((CompRow) -> Unit)? = null, onRun: (CompRow) -> Unit) {
    if (list.isEmpty()) item { Text("None declared", color = T.sub, fontSize = 12.sp) }
    items(list, key = { "c|" + it.name }) { c ->
        IconCard(icon, c.name.substringAfterLast('.'), c.name + (if (c.exported) " · exported" else " · not exported"), onClick = { onRun(c) }, onPin = onPin?.let { f -> { f(c) } },
            onGesture = onGesture?.let { f -> { f(c) } })
    }
}

/** Where a screen of the app goes: a gesture of one of the edge handles (Panels), or an icon on a panel of icons. */
@Composable
private fun GestureTargetDialog(pkg: String, cls: String, action: String?, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val P = com.umutk.pulse.extras.panels.PanelsCfg
    androidx.compose.runtime.LaunchedEffect(Unit) { P.load(ctx) }
    val id = com.umutk.pulse.extras.panels.PanelsActions.activityId(pkg, cls, action)
    val short = (action?.substringAfterLast('.') ?: cls.substringAfterLast('.'))
    fun sideName(s: String) = when (s) { "left" -> tr("Left edge", "Sol kenar"); "bottom" -> tr("Bottom edge", "Alt kenar"); else -> tr("Right edge", "Sağ kenar") }
    val gestures = listOf("inward" to tr("Swipe in", "İçeri kaydır"), "along1" to tr("Swipe along (up or left)", "Boyunca (yukarı ya da sola)"),
        "along2" to tr("Swipe along (down or right)", "Boyunca (aşağı ya da sağa)"), "dbl" to tr("Double tap", "Çift dokunma"), "hold" to tr("Touch and hold", "Basılı tut"))
    WinAlert(onDismissRequest = onDismiss, title = { Text(short) }, text = {
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
            val iconPanel = P.panels.firstOrNull { it.type == "items" }
            if (iconPanel != null) Row(Modifier.fillMaxWidth().clickable {
                P.panels = P.panels.map { if (it.id == iconPanel.id) it.copy(items = it.items + com.umutk.pulse.extras.panels.PItem("app", "$pkg/$cls")) else it }
                P.save(ctx); onDone(tr("Added to the panel ", "Panele eklendi: ") + iconPanel.name)
            }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.extras.gamehub.FluentIcon("extraPanels", T.text, 20.dp); Spacer(Modifier.width(10.dp))
                Text(tr("Add to the panel ", "Panele ekle: ") + iconPanel.name, color = T.text, fontSize = 15.sp)
            }
            val on = P.handles.filter { it.on }
            if (on.isEmpty()) Text(tr("No edge handle is on in Panels", "Panels'ta açık kenar tutamacı yok"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
            on.forEach { h ->
                Text(sideName(h.side), color = T.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                gestures.forEach { (g, label) ->
                    val cur = when (g) { "inward" -> h.inward; "along1" -> h.along1; "along2" -> h.along2; "dbl" -> h.dbl; else -> h.hold }
                    Row(Modifier.fillMaxWidth().clickable {
                        P.handles = P.handles.map { x -> if (x.side != h.side) x else when (g) { "inward" -> x.copy(inward = id); "along1" -> x.copy(along1 = id); "along2" -> x.copy(along2 = id); "dbl" -> x.copy(dbl = id); else -> x.copy(hold = id) } }
                        P.save(ctx); onDone(sideName(h.side) + " · " + label)
                    }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.extras.gamehub.FluentIcon("touch", T.text, 18.dp); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(label, color = T.text, fontSize = 14.sp)
                            Text(com.umutk.pulse.extras.panels.PanelsActions.name(cur), color = T.sub, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }, confirmButton = { androidx.compose.material3.TextButton(onDismiss) { Text(tr("Cancel", "İptal"), color = T.sub) } })
}

/** The web addresses [pkg] says it opens, each with whether it opens them now (Android 12+: the system's domain verification). */
private fun appLinks(ctx: Context, pkg: String): List<Pair<String, Boolean>> = runCatching {
    if (android.os.Build.VERSION.SDK_INT < 31) return emptyList()
    val m = ctx.getSystemService(android.content.pm.verify.domain.DomainVerificationManager::class.java) ?: return emptyList()
    val st = m.getDomainVerificationUserState(pkg) ?: return emptyList()
    st.hostToStateMap.map { (h, v) -> h to (v != android.content.pm.verify.domain.DomainVerificationUserState.DOMAIN_STATE_NONE) }.sortedBy { it.first }
}.getOrDefault(emptyList())

/** Puts an activity (with an action, if one is given) on the home screen as a shortcut; returns what to tell the person. */
private fun pinShortcut(ctx: Context, pkg: String, component: String, action: String?, label: String): String = runCatching {
    val sm = ctx.getSystemService(android.content.pm.ShortcutManager::class.java)
    if (sm == null || !sm.isRequestPinShortcutSupported) return tr("The home screen does not take shortcuts", "Ana ekran kısayol kabul etmiyor")
    val intent = Intent(action ?: Intent.ACTION_MAIN).setComponent(android.content.ComponentName(pkg, component)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val icon = runCatching {
        val d = ctx.packageManager.getApplicationIcon(pkg)
        val b = android.graphics.Bitmap.createBitmap(192, 192, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b); d.setBounds(0, 0, 192, 192); d.draw(c)
        android.graphics.drawable.Icon.createWithBitmap(b)
    }.getOrElse { android.graphics.drawable.Icon.createWithResource(ctx, android.R.drawable.sym_def_app_icon) }
    val info = android.content.pm.ShortcutInfo.Builder(ctx, "am:$pkg/$component/${action.orEmpty()}").setShortLabel(label.take(24)).setIcon(icon).setIntent(intent).build()
    sm.requestPinShortcut(info, null)
    tr("Shortcut sent to the home screen", "Kısayol ana ekrana gönderildi")
}.getOrElse { tr("Could not add it: ", "Eklenemedi: ") + (it.message ?: it.javaClass.simpleName) }
