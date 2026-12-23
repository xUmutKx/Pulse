package com.umutk.pulse.features.doctor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.umutk.pulse.AutoBackup
import com.umutk.pulse.LocalOpenTool
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PField
import com.umutk.pulse.PHead
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A question to answer before something that stops or deletes runs. */
private class Ask(val title: String, val text: String, val yes: String, val run: () -> Unit)

/**
 * Troubleshoot: everyday problems of the phone, of Pulse and of other apps in plain words. An opened problem reads the real state once
 * (and again on coming back from a settings page) and offers buttons. Nothing runs while the page is not looked at.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TroubleshootScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    val scope = rememberCoroutineScope()
    val openTool = LocalOpenTool.current
    val list = rememberLazyListState()
    var query by remember { mutableStateOf("") }
    var opened by remember { mutableStateOf(setOf<TGroup>()) }
    var openId by remember { mutableStateOf<String?>(null) }
    var rev by remember { mutableIntStateOf(0) }
    var findings by remember { mutableStateOf(mapOf<String, Finding>()) }
    var results by remember { mutableStateOf(mapOf<String, String>()) }
    var raw by remember { mutableStateOf(mapOf<String, String>()) }
    var busy by remember { mutableStateOf<String?>(null) }
    var ask by remember { mutableStateOf<Ask?>(null) }
    // the whole-phone check: null until pressed
    var scan by remember { mutableStateOf<List<Pair<Trouble, Finding>>?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<String?>(null) }
    var reportAt by remember { mutableStateOf("") }
    var reporting by remember { mutableStateOf(false) }
    // the app chosen under "One app has a problem"
    var apps by remember { mutableStateOf<List<AppEntry>?>(null) }
    var appQuery by remember { mutableStateOf("") }
    var appPkg by remember { mutableStateOf<String?>(null) }
    var appFinding by remember { mutableStateOf<Finding?>(null) }
    var backups by remember { mutableStateOf<List<AutoBackup.Saved>>(emptyList()) }

    // back from a settings page: read again, so a fixed problem shows as fixed
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val ob = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) rev++ }
        owner.lifecycle.addObserver(ob)
        onDispose { owner.lifecycle.removeObserver(ob) }
    }

    LaunchedEffect(openId, rev) {
        val p = troubles.firstOrNull { it.id == openId } ?: return@LaunchedEffect
        p.check?.let { check ->
            val f = withContext(Dispatchers.IO) { runCatching { check(app) }.getOrElse { Finding(Lv.INFO, tx("Could not be read", "Okunamadı")) } }
            findings = findings + (p.id to f)
        }
        if (p.extra == TExtra.BACKUPS) backups = withContext(Dispatchers.IO) { AutoBackup.list(app) }
        if (p.extra == TExtra.APP && apps == null) apps = withContext(Dispatchers.IO) { launchableApps(app) }
    }
    LaunchedEffect(appPkg, openId, rev) {
        val pkg = appPkg ?: return@LaunchedEffect
        if (openId == "oneapp") appFinding = withContext(Dispatchers.IO) { runCatching { checkApp(app, pkg) }.getOrNull() }
    }

    fun press(key: String, f: Fix) {
        val go: () -> Unit = {
            when {
                f.tool != null -> openTool(f.tool)
                f.main != null -> runCatching { f.main.invoke(ctx) }.onFailure { toast(ctx, tx("This phone has no such screen", "Bu telefonda böyle bir ekran yok")) }
                f.work != null -> {
                    busy = key
                    scope.launch {
                        val msg = withContext(Dispatchers.IO) { runCatching { f.work.invoke(ctx) }.getOrElse { tx("It did not work", "Olmadı") + ": " + (it.message ?: it.javaClass.simpleName) } }
                        results = results + (key to msg)
                        if (msg.isNotEmpty()) toast(ctx, msg)
                        busy = null
                        rev++
                    }
                }
            }
            Unit
        }
        if (f.confirmEn.isEmpty()) go() else ask = Ask(tx(f.en, f.tr), tx(f.confirmEn, f.confirmTr), tx("Continue", "Devam"), go)
    }

    fun openProblem(p: Trouble) {
        query = ""
        opened = opened + p.group
        openId = p.id
        // the row of the problem: the fixed rows above, the headers before its group and the rows of the open groups
        var index = 3
        for (g in TGroup.entries) {
            val members = troubles.filter { it.group == g }
            index++
            if (g == p.group) { index += members.indexOf(p); break }
            if (g in opened) index += members.size
        }
        scope.launch { list.animateScrollToItem(index) }
    }

    ask?.let { a ->
        WinAlert(
            onDismissRequest = { ask = null },
            title = { Text(a.title, color = LocalWindowLook.current.text) },
            text = { Text(a.text, color = LocalWindowLook.current.sub, fontSize = 14.sp) },
            confirmButton = { PButton(a.yes, danger = true) { ask = null; a.run() } },
            dismissButton = { PButton(tx("Cancel", "Vazgeç")) { ask = null } },
            warn = true,
        )
    }

    @Composable fun Buttons(key: String, fixes: List<Fix>) {
        // read again with every change of state, so a button that no longer applies goes away
        val shown = remember(key, rev, fixes.size) { fixes.filter { runCatching { it.show(ctx) }.getOrDefault(false) } }
        if (shown.isEmpty()) return
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            shown.forEach { f ->
                val k = "$key/${f.en}"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PIcon(f.icon, T.sub, 18.dp)
                    Spacer(Modifier.width(4.dp))
                    PButton(if (busy == k) tx("Working…", "Çalışıyor…") else tx(f.en, f.tr)) { if (busy == null) press(k, f) }
                }
            }
        }
        shown.mapNotNull { results["$key/${it.en}"]?.takeIf { m -> m.isNotEmpty() } }.lastOrNull()?.let { Text(it, color = T.sub, fontSize = 12.sp) }
    }

    val q = query.trim().lowercase()
    val words = q.split(' ').filter { it.isNotBlank() }
    val shown = troubles.filter { p -> val hay = (p.en + " " + p.tr + " " + p.keywords).lowercase(); words.all { hay.contains(it) } }
    val groups = TGroup.entries.mapNotNull { g -> shown.filter { it.group == g }.takeIf { it.isNotEmpty() }?.let { g to it } }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), state = list, contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "head") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clickable { back() }, contentAlignment = Alignment.Center) { PIcon("chevron", T.text, 20.dp, Modifier.rotate(90f)) }
                Box(Modifier.weight(1f)) { PHead(tx("Troubleshoot", "Sorun giderme"), guide = "troubleshoot") }
            }
        }
        item(key = "search") {
            PField(query, { query = it }, tx("What is wrong? e.g. slow, battery, sound", "Sorun ne? örn. yavaş, pil, ses"), Modifier.fillMaxWidth())
        }
        item(key = "scan") {
            PCard {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PButton(if (scanning) tx("Checking…", "Kontrol ediliyor…") else tx("Check everything", "Hepsini kontrol et")) {
                        if (!scanning) {
                            scanning = true
                            scope.launch {
                                scan = withContext(Dispatchers.IO) {
                                    troubles.filter { it.quick }.mapNotNull { p -> p.check?.let { c -> runCatching { p to c(app) }.getOrNull() } }.filter { it.second.lv >= Lv.WARN }.sortedByDescending { it.second.lv }
                                }
                                scanning = false
                            }
                        }
                    }
                    PButton(if (reporting) tx("Preparing…", "Hazırlanıyor…") else tx("Make report", "Rapor çıkar")) {
                        if (!reporting) {
                            reporting = true
                            scope.launch {
                                val (text, path) = withContext(Dispatchers.IO) { val t = runCatching { buildReport(app) }.getOrDefault(""); t to if (t.isEmpty()) null else saveReport(app, t) }
                                report = text.ifEmpty { null }
                                reportAt = path ?: tx("Not saved to a file", "Dosyaya kaydedilemedi")
                                reporting = false
                            }
                        }
                    }
                }
                scan?.let { found ->
                    if (found.isEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                        PIcon("check", levelColor(Lv.OK), 18.dp); Spacer(Modifier.width(8.dp))
                        Text(tx("No problem found by the checks", "Kontrollerde sorun bulunmadı"), color = T.text, fontSize = 13.sp)
                    }
                    found.forEach { (p, f) ->
                        Row(Modifier.fillMaxWidth().clickable { openProblem(p) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon(levelIcon(f.lv), levelColor(f.lv), 18.dp); Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(tx(p.en, p.tr), color = T.text, fontSize = 14.sp)
                                Text(f.text, color = T.sub, fontSize = 12.sp, maxLines = 3)
                            }
                            PIcon("chevron", T.sub, 18.dp, Modifier.rotate(-90f))
                        }
                    }
                }
                report?.let { text ->
                    Text(reportAt, color = T.sub, fontSize = 12.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PButton(tx("Copy", "Kopyala")) { copyText(ctx, text); toast(ctx, tx("Copied", "Kopyalandı")) }
                        PButton(tx("Share", "Paylaş")) { shareText(ctx, text) }
                    }
                }
            }
        }
        if (groups.isEmpty()) item(key = "none") {
            Text(tx("Nothing found. Try another word.", "Bulunamadı. Başka bir kelime dene."), color = T.sub, fontSize = 14.sp)
        }
        groups.forEach { (g, members) ->
            // A search opens every matching section, so the hits are visible at once.
            val isOpen = q.isNotEmpty() || g in opened
            item(key = "group-${g.name}") {
                PCard(Modifier.clickable { opened = if (g in opened) opened - g else opened + g }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PIcon(g.icon, Look.accent, 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(tx(g.en, g.tr), Modifier.weight(1f), color = Look.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("${members.size}", color = T.sub, fontSize = 12.sp)
                        Spacer(Modifier.width(8.dp))
                        PIcon("chevron", T.sub, 20.dp, Modifier.rotate(if (isOpen) 180f else 0f))
                    }
                }
            }
            if (isOpen) items(members, key = { "trouble-${it.id}" }) { p ->
                val open = openId == p.id
                PCard {
                    Row(Modifier.fillMaxWidth().clickable { openId = if (open) null else p.id }, verticalAlignment = Alignment.CenterVertically) {
                        val seen = findings[p.id]
                        PIcon(if (seen != null && seen.lv >= Lv.WARN) levelIcon(seen.lv) else g.icon, if (seen != null && seen.lv >= Lv.WARN) levelColor(seen.lv) else T.sub, 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(tx(p.en, p.tr), Modifier.weight(1f), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        PIcon("chevron", T.sub, 18.dp, Modifier.rotate(if (open) 180f else 0f))
                    }
                    if (open) {
                        Text(tx(p.whyEn, p.whyTr), color = T.sub, fontSize = 13.sp)
                        if (p.check != null) FindingRow(findings[p.id])
                        Buttons(p.id, p.fixes)
                        if (p.extra == TExtra.APP) {
                            val pkg = appPkg
                            if (pkg == null) {
                                PField(appQuery, { appQuery = it }, tx("App name", "Uygulama adı"), Modifier.fillMaxWidth())
                                val all = apps
                                if (all == null) Text(tx("Reading…", "Okunuyor…"), color = T.sub, fontSize = 12.sp)
                                else {
                                    val hits = all.filter { it.name.contains(appQuery.trim(), ignoreCase = true) }
                                    hits.take(8).forEach { a ->
                                        Row(Modifier.fillMaxWidth().clickable { appFinding = null; appPkg = a.pkg }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            PIcon("apps", T.sub, 18.dp); Spacer(Modifier.width(8.dp))
                                            Text(a.name, color = T.text, fontSize = 14.sp)
                                        }
                                    }
                                    if (hits.size > 8) Text(tx("${hits.size - 8} more: type the name", "${hits.size - 8} tane daha: adını yaz"), color = T.sub, fontSize = 12.sp)
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(apps?.firstOrNull { it.pkg == pkg }?.name ?: pkg, Modifier.weight(1f), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Box(Modifier.size(36.dp).clickable { appPkg = null }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 18.dp) }
                                }
                                FindingRow(appFinding)
                                Buttons("app:$pkg", remember(pkg) { appFixes(pkg) })
                                PButton(tx("Copy this", "Bunu kopyala")) { copyText(ctx, pkg + "\n" + appFinding?.text.orEmpty()); toast(ctx, tx("Copied", "Kopyalandı")) }
                            }
                        }
                        if (p.extra == TExtra.BACKUPS) backups.forEach { b ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                PIcon("zip", T.sub, 18.dp); Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(b.name, color = T.text, fontSize = 13.sp)
                                    Text("${gb(b.bytes)} · ${date(b.time)}", color = T.sub, fontSize = 11.sp)
                                }
                                Box(Modifier.size(36.dp).clickable {
                                    ask = Ask(tx("Delete backup", "Yedeği sil"), tx("${b.name} is deleted for good.", "${b.name} kalıcı olarak silinir."), tx("Delete", "Sil")) {
                                        scope.launch {
                                            val gone = withContext(Dispatchers.IO) { AutoBackup.delete(app, b) }
                                            if (!gone) toast(ctx, tx("Could not delete", "Silinemedi"))
                                            rev++
                                        }
                                    }
                                }, contentAlignment = Alignment.Center) { PIcon("trash", T.sub, 18.dp) }
                            }
                        }
                        p.details?.let { cmd ->
                            PButton(tx("Technical details", "Teknik ayrıntı")) {
                                scope.launch { val out = withContext(Dispatchers.IO) { TroubleShell.run(cmd) }; raw = raw + (p.id to out) }
                            }
                            raw[p.id]?.let { SelectionContainer { Text(it, color = T.sub, fontSize = 11.sp, fontFamily = FontFamily.Monospace) } }
                        }
                    }
                }
            }
        }
    }
}

private fun levelColor(l: Lv) = when (l) { Lv.OK -> Color(0xFF2EA043); Lv.INFO -> Color(0xFF3B82F6); Lv.WARN -> Color(0xFFD29922); Lv.BAD -> Color(0xFFE5484D) }
private fun levelIcon(l: Lv) = when (l) { Lv.OK -> "check"; Lv.INFO -> "info"; Lv.WARN -> "warning"; Lv.BAD -> "error" }

/** What the phone says now, with its mark. */
@Composable
private fun FindingRow(f: Finding?) {
    if (f == null) { Text(tx("Checking…", "Kontrol ediliyor…"), color = T.sub, fontSize = 13.sp); return }
    Row(verticalAlignment = Alignment.Top) {
        PIcon(levelIcon(f.lv), levelColor(f.lv), 18.dp)
        Spacer(Modifier.width(8.dp))
        SelectionContainer(Modifier.weight(1f)) { Text(f.text, color = T.text, fontSize = 13.sp) }
    }
}
