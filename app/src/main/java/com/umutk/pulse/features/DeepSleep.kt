package com.umutk.pulse.features

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.AppIcon
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PCheck
import com.umutk.pulse.PHead
import com.umutk.pulse.PIcon
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Deep sleep for system apps that cannot be removed safely but keep waking in the background (Samsung's and Google's extras).
 * An app put to sleep may not run in the background (app op RUN_ANY_IN_BACKGROUND / RUN_IN_BACKGROUND ignore), sits in the "restricted" standby
 * bucket and is stopped; opened by hand it works as before. Only a fixed list of apps known to be safe is offered (no Play services, no phone,
 * messages, keyboard, launcher or system UI). Every change is written down and can be undone one by one or all at once.
 */
object DeepSleep {
    private const val SP = "deep_sleep"

    /** Package to why it is safe to sleep it. */
    val SAFE: Map<String, String> = linkedMapOf(
        // Samsung
        "com.samsung.android.bixby.agent" to "Bixby Voice",
        "com.samsung.android.bixby.wakeup" to "Bixby wake-up",
        "com.samsung.android.visionintelligence" to "Bixby Vision",
        "com.samsung.android.bixbyvision.framework" to "Bixby Vision framework",
        "com.samsung.android.app.spage" to "Samsung Free",
        "com.samsung.android.app.routines" to "Modes and Routines",
        "com.samsung.android.game.gamehome" to "Game Launcher",
        "com.samsung.android.game.gametools" to "Game Booster",
        "com.samsung.android.ardrawing" to "AR Doodle",
        "com.samsung.android.aremoji" to "AR Emoji",
        "com.samsung.android.aremojieditor" to "AR Emoji editor",
        "com.samsung.android.app.tips" to "Tips",
        "com.samsung.android.voc" to "Samsung Members",
        "com.samsung.android.da.daagent" to "Dual Messenger agent",
        "com.samsung.android.kidsinstaller" to "Kids",
        "com.samsung.android.app.watchmanager" to "Galaxy Wearable",
        "com.samsung.android.oneconnect" to "SmartThings",
        "com.samsung.android.service.peoplestripe" to "People edge",
        "com.samsung.android.stickercenter" to "Sticker center",
        "com.samsung.android.smartswitchassistant" to "Smart Switch agent",
        "com.sec.android.easyMover" to "Smart Switch",
        "com.sec.android.app.sbrowser" to "Samsung Internet",
        "com.samsung.android.app.sharelive" to "Quick Share",
        "com.samsung.android.forest" to "Digital Wellbeing (Samsung)",
        "com.samsung.android.mdx" to "Link to Windows service",
        "com.samsung.android.scloud" to "Samsung Cloud",
        "com.samsung.android.spay" to "Samsung Pay / Wallet",
        "com.samsung.android.samsungpass" to "Samsung Pass",
        "com.samsung.android.authfw" to "Samsung authentication",
        "com.samsung.android.app.updatecenter" to "Update center",
        "com.samsung.android.mobileservice" to "Samsung Experience Service",
        "com.samsung.android.app.reminder" to "Reminder",
        "com.samsung.android.calendar" to "Samsung Calendar",
        "com.samsung.android.app.notes" to "Samsung Notes",
        "com.samsung.android.email.provider" to "Samsung Email",
        "com.samsung.android.themestore" to "Galaxy Themes",
        "com.sec.android.app.samsungapps" to "Galaxy Store",
        // Google
        "com.google.android.youtube" to "YouTube",
        "com.google.android.apps.youtube.music" to "YouTube Music",
        "com.google.android.apps.maps" to "Maps",
        "com.google.android.apps.photos" to "Photos",
        "com.google.android.apps.docs" to "Drive",
        "com.google.android.gm" to "Gmail",
        "com.google.android.apps.tachyon" to "Meet",
        "com.google.android.videos" to "Play Films",
        "com.google.android.apps.wellbeing" to "Digital Wellbeing",
        "com.google.android.apps.subscriptions.red" to "Google One",
        "com.google.android.feedback" to "Feedback",
        "com.google.android.apps.magazines" to "News",
        "com.google.ar.core" to "AR services",
        "com.google.android.apps.googleassistant" to "Assistant",
        "com.google.android.apps.podcasts" to "Podcasts",
        "com.google.android.apps.walletnfcrel" to "Wallet",
        "com.google.android.apps.fitness" to "Fit",
        "com.google.android.keep" to "Keep",
        "com.google.android.calendar" to "Google Calendar",
        "com.google.android.apps.chromecast.app" to "Home",
        "com.google.android.projection.gearhead" to "Android Auto",
        "com.android.chrome" to "Chrome",
        // others often preinstalled
        "com.facebook.appmanager" to "Facebook app manager",
        "com.facebook.services" to "Facebook services",
        "com.facebook.system" to "Facebook installer",
        "com.microsoft.skydrive" to "OneDrive",
        "com.netflix.partner.activation" to "Netflix activation",
    )

    fun slept(c: Context): Set<String> = c.getSharedPreferences(SP, 0).getStringSet("on", emptySet()).orEmpty()
    fun log(c: Context): List<String> = c.getSharedPreferences(SP, 0).getString("log", "").orEmpty().lines().filter { it.isNotBlank() }

    private fun note(c: Context, line: String) {
        val sp = c.getSharedPreferences(SP, 0)
        val t = java.text.SimpleDateFormat("dd.MM HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        val l = (listOf("$t  $line") + log(c)).take(60)
        sp.edit().putString("log", l.joinToString("\n")).apply()
    }

    /** What Samsung's camera works with: the camera, its picture processing, filters, motion photos, Camera Assistant and the gallery it opens. */
    val CAMERA = listOf("com.sec.android.app.camera", "com.samsung.android.globalpostprocmgr", "com.samsung.android.provider.filterprovider", "com.samsung.android.motionphoto.app",
        "com.samsung.android.app.cameraassistant", "com.sec.android.gallery3d", "com.samsung.aimodelprovider.objectremovalmodels")
    /** The parts of [CAMERA] on this phone that are turned off or asleep. */
    fun cameraOff(c: Context): List<String> = CAMERA.filter { p -> runCatching { !c.packageManager.getApplicationInfo(p, 0).enabled || isAsleep(c, p) }.getOrDefault(false) }
    /** Turns those parts on again; what is still off after it. */
    fun cameraOn(c: Context): List<String> { cameraOff(c).forEach { p -> Shell.run("pm enable $p"); if (isAsleep(c, p)) set(c, p, false) }; return cameraOff(c) }

    /** Never offered, even in "all apps": the phone would break without them. */
    private val NEVER = CAMERA.toSet() + setOf("android", "com.android.systemui", "com.android.phone", "com.android.settings", "com.google.android.gms", "com.google.android.gsf",
        "com.android.vending", "com.android.providers.telephony", "com.android.server.telecom", "com.samsung.android.incallui", "com.android.bluetooth",
        "com.android.nfc", "com.android.networkstack", "com.google.android.networkstack", "com.android.shell", "com.sec.android.app.launcher",
        "com.google.android.apps.nexuslauncher", "com.android.launcher3", "com.samsung.android.honeyboard", "com.google.android.inputmethod.latin",
        "com.android.inputmethod.latin", "com.android.permissioncontroller", "com.google.android.permissioncontroller", "com.android.packageinstaller",
        "com.google.android.packageinstaller", "com.android.externalstorage", "com.android.providers.media", "com.google.android.providers.media.module",
        "com.android.providers.downloads", "com.android.providers.contacts", "com.android.providers.settings", "com.samsung.android.messaging",
        "com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.dialer", "com.google.android.dialer", "com.android.dialer",
        "com.samsung.android.biometrics.app.setting", "com.android.se", "com.android.location.fused", "com.samsung.android.providers.context")

    /** Every app of the phone (with a name), the safe list first; the phone's vital parts and Pulse are left out. */
    fun all(c: Context): List<String> {
        val pm = c.packageManager
        @Suppress("DEPRECATION") val apps = pm.getInstalledApplications(0)
        return apps.map { it.packageName }.filter { it !in NEVER && it != c.packageName }
    }

    fun label(c: Context, pkg: String): String = SAFE[pkg] ?: runCatching { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)

    /** The list as text: each app, its package and whether it sleeps; written to Download/Pulse and returned for sharing. */
    fun export(c: Context, pkgs: List<String>): Pair<java.io.File?, String> {
        val text = buildString {
            appendLine("# Pulse deep sleep · " + java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date()))
            appendLine("state\tname\tpackage")
            pkgs.forEach { p -> appendLine((if (isAsleep(c, p)) "sleep" else "awake") + "\t" + label(c, p) + "\t" + p) }
            val l = log(c); if (l.isNotEmpty()) { appendLine(); appendLine("# changes"); l.forEach { appendLine(it) } }
        }
        val f = runCatching {
            val dir = java.io.File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "Pulse").apply { mkdirs() }
            java.io.File(dir, "deep_sleep_apps.tsv").apply { writeText(text) }
        }.getOrNull()
        return f to text
    }

    /** The apps of [SAFE] that are on this phone. */
    fun installed(c: Context): List<String> = SAFE.keys.filter { runCatching { c.packageManager.getApplicationInfo(it, 0); true }.getOrDefault(false) }

    /** True when Android says the app may not run in the background now. */
    fun isAsleep(c: Context, pkg: String): Boolean = runCatching {
        val ai = c.packageManager.getApplicationInfo(pkg, 0)
        val ops = c.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        @Suppress("DEPRECATION") ops.checkOpNoThrow("android:run_any_in_background", ai.uid, pkg) != android.app.AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    /** Puts [pkg] to sleep or wakes it. True when the read-back agrees. Needs root or Shizuku. */
    fun set(c: Context, pkg: String, sleep: Boolean): Boolean {
        val cmd = if (sleep) "cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore; cmd appops set $pkg RUN_IN_BACKGROUND ignore; am set-standby-bucket $pkg restricted; am force-stop $pkg"
            else "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow; cmd appops set $pkg RUN_IN_BACKGROUND allow; am set-standby-bucket $pkg active"
        Shell.run(cmd)
        val ok = isAsleep(c, pkg) == sleep
        if (ok) {
            val sp = c.getSharedPreferences(SP, 0)
            val now = slept(c).let { if (sleep) it + pkg else it - pkg }
            sp.edit().putStringSet("on", now).apply()
            note(c, (if (sleep) "Sleep  " else "Wake   ") + (SAFE[pkg] ?: pkg))
        }
        return ok
    }
}

@Composable
fun DeepSleepScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<String>>(emptyList()) }
    var asleep by remember { mutableStateOf<Set<String>>(emptySet()) }
    var picked by remember { mutableStateOf<Set<String>>(emptySet()) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var log by remember { mutableStateOf(DeepSleep.log(ctx)) }
    var showLog by remember { mutableStateOf(false) }
    // "all": every app of the phone to choose by hand (the safe list stays first and marked); off: only the safe list
    var everyApp by remember { mutableStateOf(false) }
    var names by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var q by remember { mutableStateOf("") }
    fun reload() = scope.launch {
        val (a, s) = withContext(Dispatchers.IO) { (if (everyApp) DeepSleep.all(ctx) else DeepSleep.installed(ctx)).let { l -> l to l.filter { DeepSleep.isAsleep(ctx, it) }.toSet() } }
        names = withContext(Dispatchers.IO) { a.associateWith { DeepSleep.label(ctx, it) } }
        apps = a.sortedWith(compareBy({ it !in s }, { it !in DeepSleep.SAFE }, { names[it]?.lowercase() })); asleep = s; log = DeepSleep.log(ctx)
    }
    LaunchedEffect(everyApp) { reload() }
    fun apply(pkgs: Collection<String>, sleep: Boolean) {
        if (pkgs.isEmpty() || busy) return
        busy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) { pkgs.count { DeepSleep.set(ctx, it, sleep) } }
            note = if (ok == 0) tr("Nothing changed: needs root or Shizuku", "Değişmedi: root veya Shizuku gerekli")
                else if (sleep) tr("$ok apps sleeping", "$ok uygulama uyuyor") else tr("$ok apps awake", "$ok uygulama uyandı")
            picked = emptySet(); busy = false; reload()
        }
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clickable { onBack() }.padding(10.dp)) { PIcon("back", T.text, 22.dp) }
                Box(Modifier.weight(1f)) { PHead(tr("Deep sleep", "Derin uyku"), tr("${asleep.size} of ${apps.size} sleeping", "${apps.size} uygulamadan ${asleep.size} tanesi uyuyor")) }
                Box(Modifier.clickable { everyApp = !everyApp }.padding(10.dp)) { PIcon("apps", if (everyApp) Look.accent else T.text, 22.dp) }
                // export: the list with each app's state, saved to Download/Pulse and offered to share
                Box(Modifier.clickable {
                    scope.launch {
                        val (f, text) = withContext(Dispatchers.IO) { DeepSleep.export(ctx, apps) }
                        note = f?.let { tr("Saved: Download/Pulse/${it.name}", "Kaydedildi: Download/Pulse/${it.name}") } ?: ""
                        runCatching { ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(android.content.Intent.EXTRA_SUBJECT, "Pulse deep sleep").putExtra(android.content.Intent.EXTRA_TEXT, text), null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }.padding(10.dp)) { PIcon("share", T.text, 22.dp) }
                Box(Modifier.clickable { showLog = !showLog }.padding(10.dp)) { PIcon("history", if (showLog) Look.accent else T.text, 22.dp) }
            }
        }
        if (everyApp) item { com.umutk.pulse.PField(q, { q = it }, tr("Search", "Ara"), Modifier.fillMaxWidth()) }
        if (note.isNotEmpty()) item { Text(note, color = Look.accent, fontSize = 12.sp) }
        // what was changed, newest first
        if (showLog) item {
            PCard {
                if (log.isEmpty()) Text(tr("No changes yet", "Henüz değişiklik yok"), color = T.sub, fontSize = 13.sp)
                log.forEach { Text(it, color = T.text, fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(tr("Sleep", "Uyut"), Modifier.weight(1f)) { apply(picked.filter { it !in asleep }, true) }
                PButton(tr("Wake", "Uyandır"), Modifier.weight(1f)) { apply(picked.filter { it in asleep }, false) }
                PButton(tr("Wake all", "Hepsini uyandır"), Modifier.weight(1f)) { apply(asleep, false) }
            }
        }
        items(apps.filter { q.isBlank() || it.contains(q, true) || names[it].orEmpty().contains(q, true) }, key = { it }) { pkg ->
            val on = pkg in picked
            val zz = pkg in asleep
            Row(Modifier.fillMaxWidth().clickable { picked = if (on) picked - pkg else picked + pkg }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PCheck(on, { picked = if (it) picked + pkg else picked - pkg })
                Spacer(Modifier.width(6.dp))
                AppIcon(pkg, 32.dp)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(names[pkg] ?: DeepSleep.SAFE[pkg] ?: pkg, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(pkg, color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // the apps of the safe list carry a small shield in "all apps"
                if (everyApp && pkg in DeepSleep.SAFE) PIcon("shieldOk", T.sub, 16.dp)
                if (zz) PIcon("sleep", Look.accent, 20.dp)
            }
        }
        item { Spacer(Modifier.padding(bottom = 24.dp)) }
    }
}
