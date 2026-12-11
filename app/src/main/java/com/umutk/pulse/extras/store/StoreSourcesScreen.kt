package com.umutk.pulse.extras.store

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** The downloads started from the sources: they go on when the page is left; the rows show their progress or what went wrong. */
private object SrcJobs {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val progress = mutableStateMapOf<String, Float>()
    val errors = mutableStateMapOf<String, String>()
    fun run(c: Context, key: String, block: suspend (Context, (Float) -> Unit) -> Unit) {
        if (progress.containsKey(key)) return
        val app = c.applicationContext
        errors.remove(key); progress[key] = 0f
        scope.launch {
            try { block(app) { p -> progress[key] = p } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { errors[key] = e.message ?: tr("Failed", "Başarısız") }
            finally { progress.remove(key) }
        }
    }
}

private suspend fun installFdroid(c: Context, key: String, a: SrcApp, prog: (Float) -> Unit) {
    val r = withContext(Dispatchers.IO) { StoreSources.fdroidResolve(a.id, a.name, a.icon, a.summary) }
    StoreSources.install(c, key, r.apk!!, 0L, prog)
    StoreSources.track(c, StoreSources.Tracked("fdroid", a.id, a.name, r.version, a.id))
}

private suspend fun installGithub(c: Context, key: String, repo: String, name: String, tag: String?, asset: GhAsset?, prog: (Float) -> Unit) {
    val (t, a) = if (tag != null && asset != null) tag to asset else withContext(Dispatchers.IO) {
        val (t2, list) = StoreSources.ghRelease(repo)
        t2 to (StoreSources.ghPick(list) ?: throw java.io.IOException(tr("No APK", "APK yok")))
    }
    StoreSources.install(c, key, a.url, a.size, prog)
    StoreSources.track(c, StoreSources.Tracked("github", repo, name, t, null))
}

/** The row in Extra apps that opens the sources. */
@Composable
internal fun StoreSourcesRow(onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("globe", T.text, 26.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("App sources", "Uygulama kaynakları"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("F-Droid, GitHub, Obtainium, Steam", color = T.sub, fontSize = 12.sp)
        }
    }
}

/** F-Droid, GitHub, Obtainium and a Steam library, one chip each. */
@Composable
fun StoreSourcesScreen(onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var ghOpen by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        StoreHeader(tr("App sources", "Uygulama kaynakları"), onBack)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("F-Droid", "GitHub", "Obtainium", "Steam").forEachIndexed { i, n -> PChip(tab == i, n) { tab = i } }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> FdroidPage()
                1 -> GithubPage(ghOpen) { ghOpen = it }
                2 -> ObtainiumPage(onGithub = { ghOpen = it; tab = 1 })
                else -> SteamPage()
            }
        }
    }
}

/** One app of a source: its icon (or a glyph), name, a line under it and the action at the end. */
@Composable
private fun SrcRow(icon: String?, glyph: String, title: String, sub: String, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    StoreRowShell {
        Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) coil.compose.AsyncImage(icon, null, Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)))
            else Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { PIcon(glyph, T.text, 28.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (sub.isNotBlank()) Text(sub, color = T.sub, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** Install (or Open, in a build that cannot install), a bar while it downloads; [error] goes under the list item through [SrcJobs.errors]. */
@Composable
private fun InstallAction(key: String, page: String, label: String = tr("Install", "Kur"), start: () -> Unit) {
    val ctx = LocalContext.current
    val p = SrcJobs.progress[key]
    if (p != null) Box(Modifier.width(72.dp)) { PProgress(p.takeIf { it > 0f }) }
    else PButton(if (StoreSources.canInstall) label else tr("Open", "Aç"), compact = true) {
        if (StoreSources.canInstall) start() else StoreInstaller.open(ctx, page)
    }
}

@Composable
private fun ErrorLine(key: String) {
    SrcJobs.errors[key]?.let { Text(it, color = androidx.compose.ui.graphics.Color(0xFFC42B1C), fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp)) }
}

private fun LazyListScope.message(text: String?) {
    if (text != null) item { Text(text, color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp)) }
}

// ---------- F-Droid ----------

private val PKG = Regex("""^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$""")

@Composable
private fun FdroidPage() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SrcApp>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    fun search() {
        val term = q.trim()
        if (term.isEmpty() || busy) return
        busy = true; err = null
        scope.launch {
            val r = runCatching { withContext(Dispatchers.IO) { StoreSources.fdroidSearch(term) } }
            // a package name typed as it is: that app first, even when the search does not find it
            val own = if (PKG.matches(term)) listOf(SrcApp("fdroid", term, term, page = "https://f-droid.org/packages/$term/", pkg = term)) else emptyList()
            results = (own + r.getOrDefault(emptyList())).distinctBy { it.id }
            err = r.exceptionOrNull()?.let { (it.message ?: "") .ifEmpty { tr("F-Droid did not answer", "F-Droid yanıt vermedi") } }
                ?: if (results.isEmpty()) tr("Nothing found", "Bir şey bulunamadı") else null
            busy = false
        }
    }
    Column(Modifier.fillMaxSize()) {
        PField(q, { q = it }, tr("Search F-Droid or a package name", "F-Droid'de ara ya da paket adı"), Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), onDone = { search() })
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (busy) item { PProgress(null) }
            message(err)
            if (err != null && q.isNotBlank()) item {
                PButton(tr("Open the search in the browser", "Aramayı tarayıcıda aç"), compact = true) {
                    StoreInstaller.open(ctx, "https://search.f-droid.org/?q=" + java.net.URLEncoder.encode(q.trim(), "UTF-8"))
                }
            }
            items(results, key = { "f:" + it.id }) { a ->
                val key = "fdroid:" + a.id
                Column {
                    SrcRow(a.icon, "download", a.name, a.summary.ifBlank { a.id }, onClick = { StoreInstaller.open(ctx, a.page) }) {
                        if (StoreSources.installedCode(ctx, a.id) != null && !SrcJobs.progress.containsKey(key))
                            PButton(tr("Open", "Aç"), compact = true) { StoreInstaller.launch(ctx, a.id) }
                        else InstallAction(key, a.page) { SrcJobs.run(ctx, key) { c, p -> installFdroid(c, key, a, p) } }
                    }
                    ErrorLine(key)
                }
            }
            trackedSection(ctx, "fdroid")
        }
    }
}

// ---------- GitHub ----------

@Composable
private fun GithubPage(open: String?, setOpen: (String?) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SrcApp>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    if (open != null) { ReleasePage(open) { setOpen(null) }; return }
    fun go() {
        val term = q.trim()
        if (term.isEmpty() || busy) return
        StoreSources.ghRepo(term)?.let { setOpen(it); return }
        busy = true; err = null
        scope.launch {
            val r = runCatching { withContext(Dispatchers.IO) { StoreSources.ghSearch(term) } }
            results = r.getOrDefault(emptyList())
            err = r.exceptionOrNull()?.let { it.message ?: tr("GitHub did not answer", "GitHub yanıt vermedi") } ?: if (results.isEmpty()) tr("Nothing found", "Bir şey bulunamadı") else null
            busy = false
        }
    }
    Column(Modifier.fillMaxSize()) {
        PField(q, { q = it }, tr("owner/repo, a GitHub address or a search", "sahip/depo, bir GitHub adresi ya da arama"), Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), onDone = { go() })
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (busy) item { PProgress(null) }
            message(err)
            items(results, key = { "g:" + it.id }) { a ->
                SrcRow(a.icon, "code", a.id, a.summary, onClick = { setOpen(a.id) })
            }
            trackedSection(ctx, "github") { setOpen(it) }
        }
    }
}

/** A project's newest release: its APKs, the one that fits this phone first; the project page and Obtainium beside them. */
@Composable
private fun ReleasePage(repo: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler { onBack() }
    var tag by remember(repo) { mutableStateOf<String?>(null) }
    var list by remember(repo) { mutableStateOf<List<GhAsset>>(emptyList()) }
    var err by remember(repo) { mutableStateOf<String?>(null) }
    LaunchedEffect(repo) {
        runCatching { withContext(Dispatchers.IO) { StoreSources.ghRelease(repo) } }
            .onSuccess { (t, l) -> val best = StoreSources.ghPick(l); tag = t; list = listOfNotNull(best) + l.filter { it != best } }
            .onFailure { err = it.message ?: tr("GitHub did not answer", "GitHub yanıt vermedi") }
    }
    val page = "https://github.com/$repo"
    val name = repo.substringAfter('/')
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
                Column(Modifier.weight(1f)) {
                    Text(repo, color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    tag?.let { Text(it, color = T.sub, fontSize = 12.sp) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(tr("Project page", "Proje sayfası"), compact = true) { StoreInstaller.open(ctx, page) }
                if (StoreSources.obtainiumPkg(ctx) != null) PButton(tr("Add to Obtainium", "Obtainium'a ekle"), compact = true) { StoreSources.toObtainium(ctx, page) }
            }
        }
        if (tag == null && err == null) item { PProgress(null) }
        message(err)
        items(list, key = { it.url }) { a ->
            val key = "github:$repo:" + a.name
            Column {
                SrcRow(null, "download", a.name, formatMb(a.size) + if (a == list.firstOrNull()) "  ·  " + tr("fits this phone", "bu telefona uygun") else "") {
                    InstallAction(key, page) { val t = tag; SrcJobs.run(ctx, key) { c, p -> installGithub(c, key, repo, name, t, a, p) } }
                }
                ErrorLine(key)
            }
        }
    }
}

// ---------- the installed apps of a source, with their updates ----------

private fun LazyListScope.trackedSection(ctx: Context, source: String, onOpen: ((String) -> Unit)? = null) {
    item(key = "tracked-$source") { TrackedList(ctx, source, onOpen) }
}

@Composable
private fun TrackedList(ctx: Context, source: String, onOpen: ((String) -> Unit)?) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf(StoreSources.tracked(ctx).filter { it.source == source }) }
    var newer by remember { mutableStateOf<Set<String>?>(null) }
    var checking by remember { mutableStateOf(false) }
    // a finished install adds a row: read again when a download ends
    val running = SrcJobs.progress.size
    LaunchedEffect(running) { list = StoreSources.tracked(ctx).filter { it.source == source } }
    if (list.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Installed from here", "Buradan kurulanlar"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (checking) Box(Modifier.width(72.dp)) { PProgress(null) }
            else PButton(tr("Check for updates", "Güncellemeleri denetle"), compact = true) {
                checking = true
                scope.launch {
                    val u = withContext(Dispatchers.IO) { StoreSources.updates(ctx) }
                    newer = u.map { it.source + ":" + it.id }.toSet(); checking = false
                }
            }
        }
        newer?.let { n -> if (n.none { it.startsWith("$source:") }) Text(tr("Everything is up to date", "Hepsi güncel"), color = T.sub, fontSize = 12.sp) }
        list.forEach { t ->
            val key = "$source:" + t.id
            val hasNew = newer?.contains(key) == true
            Column {
                SrcRow(null, if (source == "github") "code" else "download", t.name.ifBlank { t.id },
                    listOf(t.id.takeIf { it != t.name }.orEmpty(), t.version).filter { it.isNotBlank() }.joinToString("  ·  "),
                    onClick = onOpen?.let { o -> { o(t.id) } }) {
                    if (hasNew) InstallAction(key, if (source == "github") "https://github.com/${t.id}" else "https://f-droid.org/packages/${t.id}/", tr("Update", "Güncelle")) {
                        SrcJobs.run(ctx, key) { c, p ->
                            if (source == "github") installGithub(c, key, t.id, t.name, null, null, p)
                            else installFdroid(c, key, SrcApp("fdroid", t.id, t.name, pkg = t.id), p)
                        }
                    }
                    Box(Modifier.size(36.dp).clickable { StoreSources.untrack(ctx, t); list = list - t }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 18.dp) }
                }
                ErrorLine(key)
            }
        }
    }
}

// ---------- Obtainium ----------

@Composable
private fun ObtainiumPage(onGithub: (String) -> Unit) {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf(StoreSources.obtainium(ctx)) }
    var err by remember { mutableStateOf<String?>(null) }
    val obt = remember { StoreSources.obtainiumPkg(ctx) }
    val pick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { u ->
        if (u != null) runCatching { StoreSources.readObtainium(ctx, u) }
            .onSuccess { l -> apps = l; StoreSources.saveObtainium(ctx, l); err = if (l.isEmpty()) tr("The list is empty", "Liste boş") else null }
            .onFailure { err = it.message ?: tr("Not an Obtainium export", "Obtainium dışa aktarımı değil") }
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)) {
        item {
            val key = "github:ImranR98/Obtainium"
            Column {
                SrcRow(null, "refresh", "Obtainium", if (obt != null) tr("Installed", "Kurulu") else "ImranR98/Obtainium") {
                    if (obt != null) PButton(tr("Open", "Aç"), compact = true) { StoreInstaller.launch(ctx, obt) }
                    else InstallAction(key, "https://github.com/ImranR98/Obtainium") { SrcJobs.run(ctx, key) { c, p -> installGithub(c, key, "ImranR98/Obtainium", "Obtainium", null, null, p) } }
                }
                ErrorLine(key)
            }
        }
        item {
            PButton(tr("Import an Obtainium export", "Obtainium dışa aktarımını içe al"), compact = true) { pick.launch(arrayOf("application/json", "text/plain", "*/*")) }
        }
        message(err)
        items(apps, key = { "o:" + it.url }) { a ->
            val key = when { a.fdroid != null -> "fdroid:" + a.fdroid; a.repo != null -> "github:" + a.repo; else -> "web:" + a.url }
            val host = runCatching { android.net.Uri.parse(a.url).host.orEmpty().removePrefix("www.") }.getOrDefault("")
            Column {
                SrcRow(null, if (a.repo != null) "code" else "download", a.name, listOf(a.id, host).filter { it.isNotBlank() }.joinToString("  ·  "),
                    onClick = { if (a.repo != null) onGithub(a.repo) else StoreInstaller.open(ctx, a.url) }) {
                    when {
                        a.id.isNotBlank() && StoreSources.installedCode(ctx, a.id) != null && !SrcJobs.progress.containsKey(key) ->
                            PButton(tr("Open", "Aç"), compact = true) { StoreInstaller.launch(ctx, a.id) }
                        a.fdroid != null -> InstallAction(key, a.url) { SrcJobs.run(ctx, key) { c, p -> installFdroid(c, key, SrcApp("fdroid", a.fdroid, a.name, pkg = a.fdroid), p) } }
                        a.repo != null -> InstallAction(key, a.url) { SrcJobs.run(ctx, key) { c, p -> installGithub(c, key, a.repo, a.name, null, null, p) } }
                        else -> PButton(tr("Open", "Aç"), compact = true) { if (obt != null) StoreInstaller.launch(ctx, obt) else StoreInstaller.open(ctx, a.url) }
                    }
                }
                ErrorLine(key)
            }
        }
    }
}

// ---------- Steam ----------

@Composable
private fun SteamPage() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var profile by rememberSaveable { mutableStateOf(StoreSources.steamProfile(ctx)) }
    var key by rememberSaveable { mutableStateOf(StoreSources.steamKey(ctx)) }
    var showKey by rememberSaveable { mutableStateOf(StoreSources.steamKey(ctx).isNotEmpty()) }
    var games by remember { mutableStateOf(StoreSources.steamCached(ctx)) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var filter by rememberSaveable { mutableStateOf("") }
    fun load() {
        if (profile.isBlank() || busy) return
        busy = true; err = null
        StoreSources.setSteam(ctx, profile, key)
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { StoreSources.steamGames(ctx, profile, key) } }
                .onSuccess { games = it }
                .onFailure { err = it.message ?: tr("Steam did not answer", "Steam yanıt vermedi") }
            busy = false
        }
    }
    val shown = remember(games, filter) {
        val f = filter.trim().lowercase(Locale.ROOT)
        if (f.isEmpty()) games else games.filter { f in it.name.lowercase(Locale.ROOT) }
    }
    Column(Modifier.fillMaxSize()) {
        PField(profile, { profile = it }, tr("Steam profile: name, ID or address", "Steam profili: ad, ID ya da adres"), Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), icon = "users", onDone = { load() })
        if (showKey) PField(key, { key = it }, tr("Web API key (optional)", "Web API anahtarı (isteğe bağlı)"), Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), icon = "key", onDone = { load() })
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PButton(tr("Show library", "Kütüphaneyi göster"), compact = true) { load() }
            if (!showKey) PButton(tr("Web API key", "Web API anahtarı"), compact = true) { showKey = true }
        }
        if (busy) PProgress(null, Modifier.padding(horizontal = 16.dp))
        err?.let { Text(it, color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
        if (games.isNotEmpty()) {
            val hours = games.sumOf { it.minutes } / 60
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("${games.size} games · $hours h", "${games.size} oyun · $hours sa"), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            if (games.size > 12) PField(filter, { filter = it }, tr("Filter", "Süz"), Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp))
            LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.weight(1f).padding(horizontal = 12.dp), contentPadding = PaddingValues(bottom = 24.dp, top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shown, key = { it.appId }) { g -> SteamTile(g) { StoreInstaller.open(ctx, StoreSources.steamPage(g.appId)) } }
                if (shown.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Text(tr("Nothing found", "Bir şey bulunamadı"), color = T.sub, fontSize = 13.sp) }
            }
        }
    }
}

/** A game's library cover (its name behind it when Steam has no cover), the name and the hours under it. */
@Composable
private fun SteamTile(g: SteamGame, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(T.line), contentAlignment = Alignment.Center) {
            Text(g.name, color = T.sub, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(6.dp))
            coil.compose.AsyncImage(StoreSources.steamCover(g.appId), g.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Text(g.name, color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        if (g.minutes > 0) Text(if (g.minutes >= 60) tr("${g.minutes / 60} h", "${g.minutes / 60} sa") else tr("${g.minutes} min", "${g.minutes} dk"), color = T.sub, fontSize = 11.sp)
    }
}
