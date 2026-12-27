package com.umutk.pulse.extras.routine

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.umutk.pulse.PSwitch
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.ThemedMenu
import com.umutk.pulse.ThemedMenuItem
import com.umutk.pulse.bevel
import com.umutk.pulse.extras.rotabul.REmpty
import com.umutk.pulse.extras.rotabul.RButton
import com.umutk.pulse.extras.rotabul.RCard
import com.umutk.pulse.extras.rotabul.RChip
import com.umutk.pulse.extras.rotabul.RDialog
import com.umutk.pulse.extras.rotabul.RField
import com.umutk.pulse.extras.rotabul.RIcon
import com.umutk.pulse.extras.rotabul.RIconBtn
import com.umutk.pulse.extras.rotabul.RPage
import com.umutk.pulse.extras.rotabul.RRow
import com.umutk.pulse.extras.rotabul.RSection
import com.umutk.pulse.extras.rotabul.RSpin
import com.umutk.pulse.extras.rotabul.RTabs
import com.umutk.pulse.extras.rotabul.Tx
import com.umutk.pulse.extras.rotabul.bad
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal val ROCOLORS = listOf(0xFF3B82F6, 0xFFF59E0B, 0xFF22A35A, 0xFF14A3B8, 0xFF7C6BF0, 0xFFD946A8, 0xFFE5484D, 0xFF8A8F98).map { Color(it) }
internal fun roColor(i: Int) = ROCOLORS[Math.floorMod(i, ROCOLORS.size)]

/** The coloured tile of a routine: round on the phone looks, square on the Windows ones, a raised grey key on 95. */
@Composable
internal fun RoMark(icon: String, color: Int, size: Dp = 44.dp, faint: Boolean = false) {
    val t = T; val c = roColor(color)
    val shape = if (t.material || t.id == "win11") RoundedCornerShape(size / 3.2f) else RoundedCornerShape(t.radius.coerceAtMost(4.dp))
    val m = when { t.bevel -> Modifier.background(Color(0xFFC0C0C0)).bevel(true); t.id == "amoled" -> Modifier.background(Color.Black, shape).border(1.dp, if (faint) c.copy(alpha = .35f) else c, shape); else -> Modifier.background(if (faint) c.copy(alpha = .35f) else c, shape) }
    Box(Modifier.size(size).then(m), contentAlignment = Alignment.Center) { RIcon(icon, if (t.bevel || t.id == "amoled") c else Color.White, size * .52f) }
}

internal sealed class RoPage {
    data class Edit(val r: Routine, val isNew: Boolean) : RoPage()
    data class Shop(val item: RoShop.Item) : RoPage()
    data object Settings : RoPage()
}

/** Routines: when something happens and the conditions hold, the phone does the steps. */
@Composable
fun RoutineHub(back: () -> Unit) {
    val ctx = LocalContext.current
    remember { RoStore.open(ctx); true }
    LaunchedEffect(Unit) { RoEngine.arm(ctx); RoShop.load(ctx) }
    val stack = remember { mutableStateListOf<Pair<Int, RoPage>>() }; var n by remember { mutableIntStateOf(0) }; var tab by remember { mutableIntStateOf(0) }
    fun go(p: RoPage) { n++; stack.add(n to p) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) else back() }
    BackHandler { if (stack.isEmpty() && tab != 0) tab = 0 else pop() }
    val holder = rememberSaveableStateHolder()
    AnimatedContent(stack.lastOrNull(), Modifier.fillMaxSize(), transitionSpec = { (fadeIn(tween(200)) + slideInHorizontally(tween(240)) { it / 8 }) togetherWith fadeOut(tween(120)) }, contentKey = { it?.first ?: 0 }, label = "routines") { e ->
        holder.SaveableStateProvider(e?.first ?: 0) { when (val p = e?.second) {
            null -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) { when (tab) { 0 -> MineTab(::pop, ::go) { tab = 1 }; 1 -> ShopTab(::pop, ::go); else -> LogTab(::pop) } }
                RTabs(listOf("bolt" to tr("Routines", "Rutinler"), "shop" to tr("Store", "Mağaza"), "history" to tr("Log", "Günlük")), tab) { tab = it }
            }
            is RoPage.Edit -> RoEditor(p.r, p.isNew, ::pop)
            is RoPage.Shop -> ShopPage(p.item, ::pop) { stack.removeAt(stack.lastIndex); go(RoPage.Edit(it, true)) }
            RoPage.Settings -> RoSettings(::pop)
        } }
    }
}

private fun toast(c: Context, t: String) = Toast.makeText(c, t, Toast.LENGTH_SHORT).show()

@Composable
private fun MineTab(back: () -> Unit, go: (RoPage) -> Unit, shop: () -> Unit) {
    val ctx = LocalContext.current; val list by RoStore.list.collectAsState(); val beat by RoEngine.beat.collectAsState()
    var kill by remember { mutableStateOf<Routine?>(null) }; var ask by remember { mutableStateOf(false) }
    if (ask) RoAsk({ ask = false }) { ask = false; go(RoPage.Edit(it.copy(color = list.size), true)) }
    RPage(tr("Routines", "Rutinler"), onBack = back, actions = {
        RIconBtn("wand", tr("Make with Pulse AI", "Pulse AI ile yap")) { ask = true }
        RIconBtn("add", tr("New routine", "Yeni rutin")) { go(RoPage.Edit(Routine(Routine.newId(), "", color = list.size), true)) }
        RIconBtn("settings", tr("Settings", "Ayarlar")) { go(RoPage.Settings) }
    }) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isEmpty()) item { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { REmpty("bolt", tr("No routines yet", "Henüz rutin yok")); RButton(tr("Open the store", "Mağazayı aç"), onClick = shop) } }
            items(list, key = { it.id }) { r ->
                var menu by remember { mutableStateOf(false) }; val runs = remember(beat, r.id) { RoEngine.running[r.id]?.isActive == true }
                RCard(onClick = { go(RoPage.Edit(r, false)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RoMark(r.icon, r.color, faint = !r.on)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Tx(r.name, size = 15, bold = true, lines = 1); Tx(brief(ctx, r), size = 12, color = T.sub, lines = 2) }
                        PSwitch(r.on, { on -> if (on && Kinds.missing(r)) go(RoPage.Edit(r, false)) else RoStore.enable(r.id, on) })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val need = RoAccess.of(r).filter { r.on && !RoAccess.has(ctx, it) && it != "root" }
                        Tx(need.joinToString { RoAccess.name(it) }, Modifier.weight(1f), size = 12, color = bad(), lines = 1)
                        if (runs) { RSpin(16.dp); RIconBtn("stop", tr("Stop", "Durdur"), size = 20.dp) { RoEngine.stop(r.id) } }
                        else RIconBtn("play", tr("Run", "Çalıştır"), size = 20.dp) { RoEngine.fire(ctx, r, tr("By hand", "Elle"), emptyMap(), force = true) }
                        Box { RIconBtn("more", tr("More", "Diğer"), size = 20.dp) { menu = true }
                            ThemedMenu(menu, { menu = false }) {
                                ThemedMenuItem(tr("Home screen shortcut", "Ana ekran kısayolu"), { menu = false; pin(ctx, r) }, "pin")
                                ThemedMenuItem(tr("Duplicate", "Çoğalt"), { menu = false; RoStore.put(r.copy(id = Routine.newId(), name = r.name + " 2", on = false)) }, "copy")
                                ThemedMenuItem(tr("Share", "Paylaş"), { menu = false; runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, RoShop.pack(r)), null)) } }, "share")
                                ThemedMenuItem(tr("Move up", "Yukarı taşı"), { menu = false; RoStore.move(r.id, -1) }, "up")
                                ThemedMenuItem(tr("Move down", "Aşağı taşı"), { menu = false; RoStore.move(r.id, 1) }, "down")
                                ThemedMenuItem(tr("Delete", "Sil"), { menu = false; kill = r }, "delete")
                            } }
                    }
                }
            }
        }
    }
    kill?.let { r -> RDialog(tr("Delete this routine?", "Bu rutin silinsin mi?"), tr("Delete", "Sil"), { RoEngine.stop(r.id); RoStore.remove(r.id); kill = null }, { kill = null }) { Tx(r.name) } }
}

/** "Charger · Plugged in → Play a sound, Short message". */
internal fun brief(c: Context, r: Routine): String {
    val a = r.starts.mapNotNull { b -> Kinds.start(b.kind)?.let { k -> k.name + Kinds.line(k, b) { RoPhone.appName(c, it) }.let { if (it.isEmpty()) "" else ": $it" } } }.joinToString(", ").ifEmpty { tr("By hand", "Elle") }
    return a + " → " + r.steps.mapNotNull { Kinds.step(it.kind)?.takeIf { k -> k.id != "end" && k.id != "else" }?.name }.take(3).joinToString(", ") + if (r.steps.size > 3) " …" else ""
}

private fun pin(c: Context, r: Routine) {
    if (android.os.Build.VERSION.SDK_INT < 26) return
    val sm = c.getSystemService(android.content.pm.ShortcutManager::class.java) ?: return; if (!sm.isRequestPinShortcutSupported) return
    val i = Intent(c, RoTap::class.java).setAction(Intent.ACTION_VIEW).setData(android.net.Uri.parse("routine:${r.id}"))
    sm.requestPinShortcut(android.content.pm.ShortcutInfo.Builder(c, "routine_${r.id}").setShortLabel(r.name.ifEmpty { "?" }).setIcon(android.graphics.drawable.Icon.createWithResource(c, R.drawable.launch_routine)).setIntent(i).build(), null)
}

@Composable
private fun ShopTab(back: () -> Unit, go: (RoPage) -> Unit) {
    val all by RoShop.items.collectAsState(); val groups by RoShop.groups.collectAsState(); val mine by RoStore.list.collectAsState()
    var q by remember { mutableStateOf("") }; var g by remember { mutableStateOf("") }
    RPage(tr("Store", "Mağaza"), if (all.isEmpty()) "" else tr("${all.size} routines", "${all.size} rutin"), back) {
        Column(Modifier.padding(horizontal = 12.dp)) {
            RField(q, tr("Search", "Ara"), "search") { q = it }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RChip(tr("All", "Tümü"), on = g.isEmpty()) { g = "" }; groups.forEach { x -> RChip(x.name, on = g == x.id) { g = if (g == x.id) "" else x.id } } }
        }
        val shown = remember(all, q, g) { all.filter { (g.isEmpty() || it.group == g) && (q.isBlank() || it.r.name.contains(q.trim(), true) || it.note.contains(q.trim(), true)) } }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (shown.isEmpty()) item { REmpty("search", tr("Nothing found", "Bulunamadı")) }
            items(shown, key = { it.id }) { x -> RCard(onClick = { go(RoPage.Shop(x)) }) { Row(verticalAlignment = Alignment.CenterVertically) { RoMark(x.r.icon, x.r.color)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Tx(x.r.name, size = 15, bold = true, lines = 1); if (x.note.isNotEmpty()) Tx(x.note, size = 12, color = T.sub, lines = 2) }
                if (mine.any { it.from == x.id }) RIcon("check", T.sub, 18.dp) else if ("root" in RoAccess.of(x.r)) RIcon("shield", T.sub, 18.dp) } } }
        }
    }
}

/** What a ready routine does, step by step, before it is taken. */
@Composable
private fun ShopPage(x: RoShop.Item, back: () -> Unit, edit: (Routine) -> Unit) {
    val ctx = LocalContext.current
    RPage(x.r.name, onBack = back) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
            item { Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) { RoMark(x.r.icon, x.r.color, 60.dp); Tx(x.note, Modifier.padding(start = 14.dp), color = T.sub) } }
            item { RoShown(x.r) }
            val need = RoAccess.of(x.r); if (need.isNotEmpty()) item { RSection(tr("Needs", "Gerekenler")); RCard { need.forEach { RRow(if (RoAccess.has(ctx, it)) "check" else "shield", RoAccess.name(it), trailing = {}) } } }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End) { RButton(tr("Add", "Ekle")) { val r = x.r.copy(id = Routine.newId(), on = true)
            if (Kinds.missing(r) || RoAccess.of(r).any { !RoAccess.has(ctx, it) } || r.starts.any { b -> Kinds.start(b.kind)?.fields?.any { it.optional && b.s(it.key).isEmpty() } == true }) edit(r) else { RoStore.put(r); toast(ctx, tr("Added", "Eklendi")); back() } } }
    }
}

/** The three parts of a routine as plain rows. */
@Composable
internal fun RoShown(r: Routine) { val ctx = LocalContext.current; val name = { p: String -> RoPhone.appName(ctx, p) }
    Column {
        if (r.starts.isNotEmpty()) { RSection(tr("When", "Ne zaman")); RCard { r.starts.forEach { b -> Kinds.start(b.kind)?.let { RRow(it.icon, it.name, Kinds.line(it, b, name), trailing = {}) } } } }
        if (r.conds.isNotEmpty()) { RSection(tr("Only if", "Yalnız şu durumda")); RCard { r.conds.forEach { b -> Kinds.cond(b.kind)?.let { RRow(it.icon, it.name, Kinds.line(it, b, name), trailing = {}) } } } }
        RSection(tr("Do", "Yap")); val deep = Flow.depths(r.steps); RCard { r.steps.forEachIndexed { i, b -> Kinds.step(b.kind)?.let { Row(Modifier.padding(start = (deep[i].coerceAtMost(6) * 18).dp)) { RRow(it.icon, it.name, Kinds.line(it, b, name), trailing = {}) } } } }
    } }

@Composable
private fun LogTab(back: () -> Unit) {
    val log by RoStore.log.collectAsState(); val f = remember { SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault()) }
    RPage(tr("Log", "Günlük"), onBack = back, actions = { if (log.isNotEmpty()) RIconBtn("delete", tr("Clear", "Temizle")) { RoStore.clearLog() } }) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
            if (log.isEmpty()) item { REmpty("history", tr("Nothing has run yet", "Henüz çalışan yok")) } else items(log) { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { RIcon(if (e.bad.isEmpty()) "check" else "warning", if (e.bad.isEmpty()) T.sub else bad(), 18.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) { Tx(e.name, size = 14, lines = 1); Tx(f.format(Date(e.at)) + (if (e.why.isEmpty()) "" else " · " + e.why), size = 12, color = T.sub, lines = 1); if (e.bad.isNotEmpty()) Tx(e.bad, size = 12, color = bad(), lines = 3) } } } } } }

@Composable
private fun RoSettings(back: () -> Unit) {
    val ctx = LocalContext.current; val list by RoStore.list.collectAsState(); var open by remember { mutableStateOf("access") }; val tick = resumed()
    var came by remember { mutableStateOf<List<Routine>>(emptyList()) }; var varsNow by remember { mutableIntStateOf(0) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u -> if (u != null) toast(ctx, if (runCatching { ctx.contentResolver.openOutputStream(u)!!.use { o -> o.write(org.json.JSONArray(list.map { org.json.JSONObject(RoShop.pack(it)) }).toString(1).toByteArray()) } }.isSuccess) tr("Saved", "Kaydedildi") else tr("Could not save", "Kaydedilemedi")) }
    fun read(t: String) { val l = if (t.trimStart().startsWith("[")) runCatching { org.json.JSONArray(t).let { a -> (0 until minOf(a.length(), 500)).mapNotNull { a.optJSONObject(it)?.let { o -> RoShop.unpack(o.toString()) } } } }.getOrDefault(emptyList()) else listOfNotNull(RoShop.unpack(t)); if (l.isEmpty()) toast(ctx, tr("No routine in it", "İçinde rutin yok")) else came = l }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) read(runCatching { ctx.contentResolver.openInputStream(u)!!.use { it.readBytes() }.toString(Charsets.UTF_8) }.getOrDefault("")) }
    @Composable fun part(id: String, icon: String, title: String, body: @Composable ColumnScope.() -> Unit) { RCard(Modifier.padding(bottom = 10.dp)) { RRow(icon, title, trailing = { RIcon(if (open == id) "up" else "down", T.sub, 18.dp) }) { open = if (open == id) "" else id }; if (open == id) body() } }
    RPage(tr("Settings", "Ayarlar"), onBack = back) { LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
        item { part("access", "shield", tr("Access", "İzinler")) { listOf("alarm", "post", "notes", "usage", "dnd", "write", "over", "place", "bt", "smsin", "callout", "root").forEach { k -> AccessRow(k, tick) } } }
        item { part("vars", "code", tr("Variables", "Değişkenler")) { val v = remember(varsNow, tick) { RoStore.vars.toSortedMap().toList() }; if (v.isEmpty()) Tx(tr("None", "Yok"), Modifier.padding(8.dp), color = T.sub)
            v.forEach { (k, x) -> RRow("code", k, x.take(200), trailing = { RIconBtn("delete", tr("Delete", "Sil"), size = 18.dp) { RoStore.vars.remove(k); RoStore.keepVars(); varsNow++ } }) } } }
        item { part("move", "save", tr("Backup", "Yedek")) { RRow("save", tr("Save all to a file", "Hepsini dosyaya kaydet")) { runCatching { save.launch("routines.json") } }; RRow("open", tr("Take from a file", "Dosyadan al")) { runCatching { load.launch(arrayOf("*/*")) } }
            RRow("clipboard", tr("Take from the clipboard", "Panodan al")) { read((ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()) } } }
    } }
    if (came.isNotEmpty()) RDialog(tr("Add these routines?", "Bu rutinler eklensin mi?"), tr("Add", "Ekle"), { came.forEach { RoStore.put(it) }; came = emptyList(); toast(ctx, tr("Added, switched off", "Eklendi, kapalı durumda")) }, { came = emptyList() }) { came.forEach { r -> Tx(r.name, Modifier.padding(top = 8.dp), bold = true, color = com.umutk.pulse.extras.rotabul.rt().text); Tx(brief(ctx, r), size = 12, color = com.umutk.pulse.extras.rotabul.rt().sub) } }
}

/** Counts up each time the page is in front again, so an access given in the settings shows at once. */
@Composable
internal fun resumed(): Int { var n by remember { mutableIntStateOf(0) }; val o = LocalLifecycleOwner.current
    DisposableEffect(o) { val l = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) n++ }; o.lifecycle.addObserver(l); onDispose { o.lifecycle.removeObserver(l) } }; return n }

/** One access: there or not, and a tap gives it. */
@Composable
internal fun AccessRow(k: String, tick: Int) { val ctx = LocalContext.current; var again by remember { mutableIntStateOf(0) }; var has by remember { mutableStateOf(RoAccess.has(ctx, k)) }
    LaunchedEffect(tick, again) { if (k == "root" && again > 0) withContext(Dispatchers.IO) { com.umutk.pulse.extras.blackout.Privilege.detect() }; has = RoAccess.has(ctx, k); if (has && k != "root") RoEngine.arm(ctx) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { again++; if (!RoAccess.has(ctx, k)) runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${ctx.packageName}"))) } }
    RRow(if (has) "check" else "shield", RoAccess.name(k), trailing = if (has) ({ Tx(tr("On", "Açık"), size = 12, color = T.sub) }) else null, onClick = if (has) null else ({
        val p = RoAccess.perms(k)
        when { p.isNotEmpty() -> ask.launch((if (k == "smsin") p + RoAccess.perms("smsout") else p).toTypedArray()); k == "notes" -> com.umutk.pulse.ListenerAccess.open(ctx)
            k == "root" -> { if (com.umutk.pulse.extras.blackout.Privilege.shizukuRunning()) com.umutk.pulse.extras.blackout.Privilege.requestShizuku(); again++ }
            else -> RoAccess.page(ctx, k)?.let { i -> runCatching { ctx.startActivity(i) }.onFailure { runCatching { ctx.startActivity(Intent(i.action)) } } } }
        Unit })) }
