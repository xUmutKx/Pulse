package com.umutk.pulse.extras.store

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PField
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.pageGutter
import com.umutk.pulse.tr
import com.umutk.pulse.features.DlState
import com.umutk.pulse.features.DlTask
import com.umutk.pulse.features.Downloads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

/**
 * Pulse Core's "Extra apps" page (Pulse Core has no extra apps inside): each app of Pulse, what it is, what it does, its screenshots, and a Download button that fetches
 * its APK from Pulse's releases and hands it to the system installer. An app that is installed shows Open (or Update when a newer one is out).
 */
object PulseAppsRemote {
    /** What a release holds for one app: its version and its download address and size. */
    data class Build(val version: String, val url: String, val size: Long)

    private const val API = "https://api.github.com/repos/xUmutKx/Pulse/releases?per_page=100&page="
    private const val RAW = "https://raw.githubusercontent.com/xUmutKx/Pulse/main/docs/apps/"
    @Volatile var builds: Map<String, List<Build>>? = null

    fun packageOf(id: String) = "com.umutk.pulse.$id"

    /** The GitHub page of the release that holds [build] (…/releases/tag/<tag>), or the list of all releases when there is no build. */
    fun releasePage(build: Build?): String {
        val u = build?.url ?: return "https://github.com/xUmutKx/Pulse/releases"
        val i = u.indexOf("/releases/download/")
        if (i < 0) return "https://github.com/xUmutKx/Pulse/releases"
        val tag = u.substring(i + "/releases/download/".length).substringBefore('/')
        return u.substring(0, i) + "/releases/tag/" + tag
    }

    internal fun compareVersions(left: String, right: String): Int {
        val a = left.split('.').map { it.toIntOrNull() ?: 0 }
        val b = right.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val diff = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
            if (diff != 0) return diff
        }
        return 0
    }

    /** All published builds of each app, newest first; GitHub orders releases by recency, not version number. */
    fun fetch(): Map<String, List<Build>>? = runCatching {
        val out = HashMap<String, MutableMap<String, Build>>()
        for (page in 1..10) {
            val c = java.net.URL(API + page).openConnection() as java.net.HttpURLConnection
            c.connectTimeout = 10_000
            c.readTimeout = 15_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "Pulse")
            val rel = try {
                if (c.responseCode !in 200..299) return null
                JSONArray(c.inputStream.use { String(it.readBytes()) })
            } finally {
                c.disconnect()
            }
            if (rel.length() == 0) break
            for (i in 0 until rel.length()) {
                val release = rel.getJSONObject(i)
                if (release.optBoolean("draft")) continue
                val assets = release.optJSONArray("assets") ?: continue
                for (k in 0 until assets.length()) {
                    val asset = assets.getJSONObject(k)
                    val match = Regex("^Pulse-([a-z0-9]+)-(\\d+(?:\\.\\d+)+)\\.apk$")
                        .matchEntire(asset.optString("name")) ?: continue
                    val build = Build(match.groupValues[2], asset.optString("browser_download_url"), asset.optLong("size"))
                    if (build.url.startsWith("https://")) {
                        val versions = out.getOrPut(match.groupValues[1]) { LinkedHashMap() }
                        if (build.version !in versions) versions[build.version] = build
                    }
                }
            }
        }
        out.mapValues { (_, versions) -> versions.values.sortedWith { a, b -> compareVersions(b.version, a.version) } }
            .also { builds = it }
    }.getOrNull()

    /** The screenshots of [id]: the names listed in docs/apps/<id>/shots.txt of the repository, as picture addresses (none when the file is not there). */
    fun shots(id: String): List<String> = runCatching {
        val c = java.net.URL(RAW + id + "/shots.txt").openConnection() as java.net.HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000
        if (c.responseCode !in 200..299) return emptyList()
        c.inputStream.use { String(it.readBytes()) }.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.map { RAW + id + "/" + it }
    }.getOrDefault(emptyList())

    fun installedVersion(c: Context, id: String): String? = runCatching { c.packageManager.getPackageInfo(packageOf(id), 0).versionName }.getOrNull()

    fun newer(remote: String, local: String): Boolean {
        return compareVersions(remote, local) > 0
    }

}

@Composable
fun PulseAppsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var builds by remember { mutableStateOf(PulseAppsRemote.builds) }
    var failed by remember { mutableStateOf(false) }
    var rev by remember { mutableIntStateOf(0) }
    val downloads by Downloads.tasks.collectAsState()
    val shots = remember { mutableStateMapOf<String, List<String>>() }
    val selectedVersions = remember { mutableStateMapOf<String, String>() }
    val expandedMajorVersions = remember { mutableStateMapOf<String, Boolean>() }
    var query by rememberSaveable { mutableStateOf("") }
    var versionQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { if (builds == null) { builds = withContext(Dispatchers.IO) { PulseAppsRemote.fetch() }; failed = builds == null } }
    // back from the installer: the rows are read again
    val lc = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lc) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) rev++ }
        lc.addObserver(o); onDispose { lc.removeObserver(o) }
    }
    BackHandler(enabled = open != null) { open = null }
    fun get(app: PulseApp, build: PulseAppsRemote.Build) {
        Downloads.add(ctx, build.url, "Pulse-${app.id}-${build.version}", into = File(ctx.filesDir, "apps"))
    }
    val all = PulseAppsCatalog.all
    val shown = remember(query) { val q = query.trim(); if (q.isEmpty()) all else all.filter { it.name.contains(q, true) || it.about.contains(q, true) } }
    val detail = all.firstOrNull { it.id == open }
    LaunchedEffect(open) {
        versionQuery = ""
        open?.let { id -> if (!shots.containsKey(id)) shots[id] = withContext(Dispatchers.IO) { PulseAppsRemote.shots(id) } }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = pageGutter, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { if (open != null) open = null else onBack() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            Text(detail?.name ?: tr("Extra apps", "Ekstra uygulamalar"), color = T.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        if (failed) Text(tr("Could not reach the list of apps. Check the connection.", "Uygulama listesine ulaşılamadı. Bağlantıyı kontrol et."), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = pageGutter, vertical = 6.dp))
        else if (builds == null) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = pageGutter, vertical = 6.dp).height(3.dp), color = Look.accent)
        LazyColumn(Modifier.weight(1f).padding(horizontal = pageGutter), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (detail != null) item {
                val appBuilds = builds?.get(detail.id).orEmpty()
                val selected = appBuilds.firstOrNull { it.version == selectedVersions[detail.id] } ?: appBuilds.firstOrNull()
                AppCard(
                    detail, appBuilds, selected, downloads, rev, expanded = true,
                    shots = shots[detail.id].orEmpty(), query = versionQuery, onQuery = { versionQuery = it },
                    isMajorExpanded = { major ->
                        expandedMajorVersions["${detail.id}:$major"]
                            ?: false
                    },
                    onToggleMajor = { major ->
                        val key = "${detail.id}:$major"
                        expandedMajorVersions[key] = !(expandedMajorVersions[key] ?: false)
                    },
                    onSelectVersion = { selectedVersions[detail.id] = it },
                    onOpen = {}, onGet = { selected?.let { get(detail, it) } }
                )
            } else {
                item { Text(tr("Every app of Pulse as an app of its own. Download the ones you want; each installs beside Pulse.", "Pulse'un her uygulaması ayrı bir uygulama olarak. İstediğini indir; her biri Pulse'un yanına kurulur."), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp)) }
                items(shown, key = { it.id }) { app ->
                    val appBuilds = builds?.get(app.id).orEmpty()
                    AppCard(
                        app, appBuilds, appBuilds.firstOrNull(), downloads, rev, expanded = false,
                        shots = emptyList(), query = "", onQuery = {}, isMajorExpanded = { false },
                        onToggleMajor = {}, onSelectVersion = {}, onOpen = { open = app.id },
                        onGet = { appBuilds.firstOrNull()?.let { get(app, it) } }
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AppCard(
    app: PulseApp,
    builds: List<PulseAppsRemote.Build>,
    selectedBuild: PulseAppsRemote.Build?,
    downloads: List<DlTask>,
    rev: Int,
    expanded: Boolean,
    shots: List<String>,
    query: String,
    onQuery: (String) -> Unit,
    isMajorExpanded: (String) -> Boolean,
    onToggleMajor: (String) -> Unit,
    onSelectVersion: (String) -> Unit,
    onOpen: () -> Unit,
    onGet: () -> Unit,
) {
    val ctx = LocalContext.current
    val have = remember(rev, app.id) { PulseAppsRemote.installedVersion(ctx, app.id) }
    val latest = builds.firstOrNull()
    val update = have != null && latest != null && PulseAppsRemote.newer(latest.version, have)
    val selectedTask = selectedBuild?.let { build -> downloads.firstOrNull { it.url == build.url } }
    PCard(Modifier.fillMaxWidth().then(if (expanded) Modifier else Modifier.clickable { onOpen() })) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // the app's own launcher picture, the one the installed APK shows on the home screen
            val own = launchIconOf(app.id)
            if (app.id == "gamehub") androidx.compose.foundation.Image(androidx.compose.runtime.remember { com.umutk.pulse.extras.gamehub.GameHubIcon.picture() }, app.name, Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
            else if (own != null) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(own), app.name, Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
            else Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Look.accent.copy(alpha = .18f)), contentAlignment = Alignment.Center) { PIcon("apps", Look.accent, 24.dp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(app.name, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tr(app.about, app.aboutTr), color = T.sub, fontSize = 12.sp, maxLines = if (expanded) 6 else 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (expanded) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    app.features.forEach { (en, trk) ->
                        Text("•  " + tr(en, trk), color = T.text, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
                    }
                    Text(
                        tr("Installed", "Kurulu") + ": " + (have ?: tr("Not installed", "Kurulu değil")),
                        color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp)
                    )
                    Text(
                        tr("Latest", "En yeni") + ": " + (latest?.version?.let { "v$it" } ?: "—"),
                        color = T.sub, fontSize = 11.sp
                    )
                }
                Column(Modifier.weight(1f)) {
                    PField(query, onQuery, tr("Search versions", "Sürüm ara"), Modifier.fillMaxWidth())
                    val filtered = remember(builds, query) {
                        val q = query.trim()
                        if (q.isEmpty()) builds else builds.filter { it.version.contains(q, ignoreCase = true) }
                    }
                    val groups = filtered.groupBy { it.version.substringBeforeLast('.', it.version) }
                    Column(Modifier.height(180.dp).verticalScroll(rememberScrollState())) {
                        if (filtered.isEmpty()) {
                            Text(tr("No matching versions", "Eşleşen sürüm yok"), color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(6.dp))
                        }
                        groups.forEach { (major, versions) ->
                            val expandedGroup = isMajorExpanded(major) || query.isNotBlank()
                            Text(
                                (if (expandedGroup) "▾ " else "▸ ") + "v$major (${versions.size})",
                                Modifier.fillMaxWidth().clickable { onToggleMajor(major) }.padding(vertical = 5.dp),
                                color = Look.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                            )
                            if (expandedGroup) versions.forEach { build ->
                                Text(
                                    (if (selectedBuild?.version == build.version) "● " else "○ ") + "v${build.version}",
                                    Modifier.fillMaxWidth().clickable { onSelectVersion(build.version) }.padding(start = 8.dp, top = 3.dp, bottom = 3.dp),
                                    color = if (selectedBuild?.version == build.version) Look.accent else T.text,
                                    fontSize = 11.sp, maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            if (shots.isNotEmpty()) LazyRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shots) { u -> coil.compose.AsyncImage(u, null, Modifier.height(220.dp).width(130.dp).clip(RoundedCornerShape(12.dp)).background(T.panel), contentScale = ContentScale.Crop) }
            }
            // the apps have no repositories of their own (github.com/xUmutKx/Pulse-<App> does not exist): the link is the release that holds the chosen APK
            val page = PulseAppsRemote.releasePage(selectedBuild)
            Text(tr("Release page: ", "Sürüm sayfası: ") + page.removePrefix("https://"), color = Look.accent, fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp).clickable { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(page)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } })
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                selectedBuild?.let { "v${it.version} · ${(it.size / 1048576).coerceAtLeast(1)} MB" }
                    ?: (have?.let { tr("Installed $it", "Kurulu $it") } ?: ""),
                color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(1f)
            )
            when {
                selectedBuild == null -> PButton(tr("Unavailable", "Kullanılamıyor"), compact = true) {}
                selectedTask != null -> DownloadTaskAction(selectedTask)
                have != null && !update && selectedBuild == latest -> PButton(tr("Open", "Aç"), compact = true) {
                    ctx.packageManager.getLaunchIntentForPackage(PulseAppsRemote.packageOf(app.id))?.let { launch ->
                        runCatching { ctx.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
                else -> PButton(
                    if (update && selectedBuild == latest) tr("Update", "Güncelle") else tr("Install version", "Sürümü kur"),
                    compact = true, onClick = onGet
                )
            }
        }
    }
}

@Composable
private fun DownloadTaskAction(task: DlTask) {
    val state by task.state.collectAsState()
    val done by task.done.collectAsState()
    val total by task.total.collectAsState()
    val ctx = LocalContext.current
    when (state) {
        DlState.RUNNING -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LinearProgressIndicator(
                progress = { if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f },
                Modifier.width(54.dp).height(4.dp), color = Look.accent
            )
            PButton(tr("Cancel", "İptal"), compact = true) { Downloads.remove(task) }
        }
        DlState.PAUSED -> PButton(tr("Resume", "Sürdür"), compact = true) { Downloads.resume(task) }
        DlState.DONE -> PButton(tr("Install", "Kur"), compact = true) { Downloads.openFile(ctx, task.file) }
        DlState.FAILED -> PButton(tr("Retry", "Yeniden dene"), compact = true) { Downloads.resume(task) }
    }
}

/** The launcher picture of each app's own APK (the icon of its launcher entry in the manifest). */
private fun launchIconOf(id: String): Int? = when (id) {
    "files" -> com.umutk.pulse.R.drawable.launch_files; "calendar" -> com.umutk.pulse.R.drawable.launch_calendar; "contacts" -> com.umutk.pulse.R.drawable.launch_contacts
    "photos" -> com.umutk.pulse.R.drawable.launch_photos; "ytx" -> com.umutk.pulse.R.drawable.launch_ytx; "island" -> com.umutk.pulse.R.drawable.launch_island
    "music" -> com.umutk.pulse.R.drawable.launch_music; "video" -> com.umutk.pulse.R.drawable.launch_video; "whitenoise" -> com.umutk.pulse.R.drawable.launch_noise
    "voice" -> com.umutk.pulse.R.drawable.launch_voice; "notes" -> com.umutk.pulse.R.drawable.launch_notes; "bookmarks" -> com.umutk.pulse.R.drawable.launch_bookmarks; "paint" -> com.umutk.pulse.R.drawable.launch_paint
    "browser" -> com.umutk.pulse.R.drawable.launch_browser; "office" -> com.umutk.pulse.R.drawable.launch_office; "code" -> com.umutk.pulse.R.drawable.launch_code
    "terminal" -> com.umutk.pulse.R.drawable.launch_terminal; "calculator" -> com.umutk.pulse.R.drawable.launch_calc; "clock" -> com.umutk.pulse.R.drawable.launch_clock
    "ebook" -> com.umutk.pulse.R.drawable.launch_books; "tempmail" -> com.umutk.pulse.R.drawable.launch_tempmail; "ucuzbul" -> com.umutk.pulse.R.drawable.launch_ucuzbul; "keyboard" -> com.umutk.pulse.R.drawable.launch_keyboard
    "ai" -> com.umutk.pulse.R.drawable.launch_ai; "weather" -> com.umutk.pulse.R.drawable.launch_weather; "messages" -> com.umutk.pulse.R.drawable.launch_messages
    "screenrec" -> com.umutk.pulse.R.drawable.launch_screenrec; "notifhist" -> com.umutk.pulse.R.drawable.launch_notifhist; "extrastore" -> com.umutk.pulse.R.drawable.launch_store
    "localsend" -> com.umutk.pulse.R.drawable.launch_localsend; "palette" -> com.umutk.pulse.R.drawable.launch_palette; "gamehub" -> com.umutk.pulse.R.drawable.launch_gamehub
    "health" -> com.umutk.pulse.R.drawable.launch_health; "blackout" -> com.umutk.pulse.R.drawable.launch_blackout; "panels" -> com.umutk.pulse.R.drawable.launch_panels; "camera" -> com.umutk.pulse.R.drawable.launch_camera; "maps" -> com.umutk.pulse.R.drawable.launch_maps; "launcher" -> com.umutk.pulse.R.drawable.ic_ti_11
    else -> null
}
