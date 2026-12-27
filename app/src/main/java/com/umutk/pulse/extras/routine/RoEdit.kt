package com.umutk.pulse.extras.routine

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSlider
import com.umutk.pulse.T
import com.umutk.pulse.extras.rotabul.REmpty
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
import com.umutk.pulse.extras.rotabul.RToggle
import com.umutk.pulse.extras.rotabul.Tx
import com.umutk.pulse.extras.rotabul.bad
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val keepRoutine = Saver<Routine, String>({ it.json().toString() }, { Routine.of(org.json.JSONObject(it)) })
private val ICONS = listOf("bolt", "clock", "sunny", "sleep", "bell", "home", "apps", "music", "phone", "chat", "battery", "plug", "wifi", "bluetooth", "airplane", "volume", "flash", "light", "location", "timer", "heart", "star", "book", "camera", "mic", "wand", "target", "shield", "code", "globe", "notes", "calendar")

private enum class Part { START, COND, STEP }

/** The pages inside the editor: the routine, the list of blocks to add, and one block. */
@Composable
internal fun RoEditor(first: Routine, isNew: Boolean, close: () -> Unit) {
    val ctx = LocalContext.current
    var r by rememberSaveable(stateSaver = keepRoutine) { mutableStateOf(first) }
    var adding by remember { mutableStateOf<Part?>(null) }; var at by remember { mutableStateOf<Pair<Part, Int>?>(null) }; var look by remember { mutableStateOf(false) }; var leave by remember { mutableStateOf(false) }
    fun listOf(p: Part) = when (p) { Part.START -> r.starts; Part.COND -> r.conds; Part.STEP -> r.steps }
    fun put(p: Part, l: List<Block>) { if (p == Part.STEP && l.size != r.steps.size) shut = emptySet(); r = when (p) { Part.START -> r.copy(starts = l); Part.COND -> r.copy(conds = l); Part.STEP -> r.copy(steps = l) } }
    fun kind(p: Part, b: Block) = when (p) { Part.START -> Kinds.start(b.kind); Part.COND -> Kinds.cond(b.kind); Part.STEP -> Kinds.step(b.kind) }
    fun out() { if (r != first) leave = true else close() }
    val tick = resumed()
    // blocks (if, repeat) whose inside is folded away
    var shut by remember { mutableStateOf(setOf<Int>()) }

    adding?.let { p -> PickBlock(when (p) { Part.START -> tr("When", "Ne zaman"); Part.COND -> tr("Only if", "Yalnız şu durumda"); Part.STEP -> tr("Do", "Yap") }, when (p) { Part.START -> Kinds.starts; Part.COND -> Kinds.conds; Part.STEP -> Kinds.steps }, { adding = null }) { k ->
        val l = listOf(p) + k.fresh(); put(p, if (p == Part.STEP && Flow.opens(k.fresh())) l + Block("end") else l); adding = null; if (k.fields.isNotEmpty() || p == Part.COND) at = p to l.lastIndex }; return }
    at?.let { (p, i) -> val b = listOf(p).getOrNull(i); val k = b?.let { kind(p, it) }; if (b != null && k != null) { BlockPage(k, b, p == Part.COND || b.kind.startsWith("if:") || b.kind.startsWith("until:"), r, { at = null }) { n -> put(p, listOf(p).toMutableList().apply { set(i, n) }) }; return } }

    BackHandler { out() }
    val can = r.name.isNotBlank() && r.steps.isNotEmpty()
    fun save() { val done = r.copy(name = r.name.trim(), on = if (Kinds.missing(r)) false else if (isNew) true else r.on); RoStore.put(done); close() }
    RPage(if (isNew) tr("New routine", "Yeni rutin") else tr("Routine", "Rutin"), onBack = { out() }, actions = { RIconBtn("play", tr("Try it", "Dene"), enabled = r.steps.isNotEmpty()) { RoEngine.fire(ctx, r, tr("Try", "Deneme"), emptyMap(), force = true) }; RIconBtn("save", tr("Save", "Kaydet"), enabled = can) { save() } }) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp)) {
            item { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.clickable { look = true }) { RoMark(r.icon, r.color, 52.dp) }; Box(Modifier.weight(1f).padding(start = 12.dp)) { RField(r.name, tr("Name", "Ad")) { r = r.copy(name = it.take(80)) } } } }
            for (p in Part.values()) {
                item(key = "h$p") { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f)) { RSection(when (p) { Part.START -> tr("When", "Ne zaman"); Part.COND -> tr("Only if", "Yalnız şu durumda"); Part.STEP -> tr("Do", "Yap") }) }; RIconBtn("add", tr("Add", "Ekle")) { adding = p } }
                    if (p == Part.COND && r.conds.size > 1) Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { RChip(tr("All of them", "Hepsi"), on = !r.any) { r = r.copy(any = false) }; RChip(tr("Any of them", "Biri yeter"), on = r.any) { r = r.copy(any = true) } } }
                val l = listOf(p); val deep = if (p == Part.STEP) Flow.depths(l) else IntArray(l.size)
                val gone = BooleanArray(l.size); if (p == Part.STEP) for (o in shut) if (o < l.size && Flow.opens(l[o])) { var x = o + 1; while (x < l.size && (deep[x] > deep[o] || l[x].kind == "else" && deep[x] == deep[o])) { gone[x] = true; x++ }; if (x < l.size && l[x].kind == "end" && deep[x] == deep[o]) gone[x] = true }
                items(l.size, key = { "$p$it" }) { i -> val b = l[i]; val k = kind(p, b) ?: return@items; if (gone[i]) return@items; val folds = p == Part.STEP && Flow.opens(b); val miss = Kinds.missing(k, b)
                    RCard(Modifier.padding(start = (deep[i].coerceAtMost(6) * 18).dp, bottom = 6.dp), onClick = if (k.fields.isEmpty() && p != Part.COND && ':' !in k.id) null else ({ at = p to i })) { Row(verticalAlignment = Alignment.CenterVertically) { RIcon(k.icon, T.text, 22.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Tx(k.name, size = 14, bold = true, lines = 1); val s = Kinds.line(k, b) { RoPhone.appName(ctx, it) }; if (miss.isNotEmpty()) Tx(miss.joinToString { it.label } + " ?", size = 12, color = bad(), lines = 1) else if (s.isNotEmpty()) Tx(s, size = 12, color = T.sub, lines = 2) }
                        if (folds) RIconBtn(if (i in shut) "add" else "subtract", tr("Fold", "Katla"), size = 16.dp, box = 32.dp) { shut = if (i in shut) shut - i else shut + i }
                        if (l.size > 1) { RIconBtn("up", tr("Up", "Yukarı"), size = 16.dp, box = 32.dp, enabled = i > 0) { put(p, l.toMutableList().apply { add(i - 1, removeAt(i)) }) }; RIconBtn("down", tr("Down", "Aşağı"), size = 16.dp, box = 32.dp, enabled = i < l.lastIndex) { put(p, l.toMutableList().apply { add(i + 1, removeAt(i)) }) } }
                        RIconBtn("close", tr("Remove", "Kaldır"), size = 16.dp, box = 32.dp) { put(p, l.toMutableList().apply { removeAt(i) }) } } }
                }
            }
            val need = RoAccess.of(r); if (need.isNotEmpty()) item(key = "need") { RSection(tr("Access", "İzinler")); RCard { need.forEach { k -> androidx.compose.runtime.key(k) { AccessRow(k, tick) } } } }
        }
    }
    if (look) RDialog(tr("Icon", "Simge"), "OK", { look = false }, { look = false }) { LookPick(r) { r = it } }
    if (leave) RDialog(tr("Save the changes?", "Değişiklikler kaydedilsin mi?"), tr("Save", "Kaydet"), { leave = false; save() }, { leave = false }, enabled = can, other = tr("Don't save", "Kaydetme"), onOther = { leave = false; close() }) { if (!can) Tx(tr("A name and a step are needed", "Bir ad ve bir adım gerek"), color = com.umutk.pulse.extras.rotabul.rt().sub) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LookPick(r: Routine, set: (Routine) -> Unit) { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { ROCOLORS.indices.forEach { c -> Box(Modifier.clickable { set(r.copy(color = c)) }) { RoMark(if (Math.floorMod(r.color, ROCOLORS.size) == c) "check" else r.icon, c, 38.dp) } } }
    FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { ICONS.forEach { i -> Box(Modifier.clickable { set(r.copy(icon = i)) }) { RoMark(i, if (r.icon == i) r.color else 7, 38.dp, faint = r.icon != i) } } } }

/** The blocks of one part in their groups, with a search. */
@Composable
private fun PickBlock(title: String, all: List<Kind>, back: () -> Unit, take: (Kind) -> Unit) {
    BackHandler { back() }; var q by remember { mutableStateOf("") }; val shown = all.filter { q.isBlank() || it.name.contains(q.trim(), true) || it.group.contains(q.trim(), true) }.groupBy { it.group }
    // the long lists of the same conditions once more stand closed until they are asked for
    val many = all.size > 30; var open by remember { mutableStateOf(if (many) all.map { it.group }.distinct().take(1).toSet() else all.map { it.group }.toSet()) }
    RPage(title, onBack = back) { Column(Modifier.padding(horizontal = 12.dp)) { RField(q, tr("Search", "Ara"), "search") { q = it } }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp)) { if (shown.isEmpty()) item { REmpty("search", tr("Nothing found", "Bulunamadı")) }
            shown.forEach { (g, l) -> val on = g in open || q.isNotBlank(); item(key = "c$g") { RCard(Modifier.padding(top = 8.dp)) { RRow(l.first().icon, g, "${l.size}", trailing = { RIcon(if (on) "up" else "down", T.sub, 18.dp) }) { open = if (g in open) open - g else open + g }; if (on) l.forEach { k -> RRow(k.icon, k.name, trailing = if ("root" in k.needs) ({ RIcon("shield", T.sub, 16.dp) }) else ({})) { take(k) } } } } } } } }

private val TOLD = listOf("time", "date", "day", "battery", "wifi", "app", "title", "text", "from", "random:1-6")

/** How one block is set. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockPage(k: Kind, b: Block, canNot: Boolean, r: Routine, back: () -> Unit, set: (Block) -> Unit) {
    val ctx = LocalContext.current; BackHandler { back() }; var pick by remember { mutableStateOf<Field?>(null) }; var last by remember { mutableStateOf<String?>(null) }
    fun put(key: String, v: String) = set(b.copy(a = b.a + (key to v)))
    pick?.let { f -> AppPick(back = { pick = null }) { put(f.key, it); pick = null }; return }
    RPage(k.name, onBack = back, actions = { RIconBtn("check", tr("Done", "Tamam"), onClick = back) }) { Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp)) {
        if (canNot) RCard(Modifier.padding(bottom = 10.dp)) { RToggle("swapCalls", tr("The opposite", "Tersi"), on = b.b("not")) { put("not", if (it) "1" else "") } }
        for (f in k.fields) { if (k.id == "bright" && f.key == "pct" && b.s("mode") == "auto") continue; val v = b.a[f.key].orEmpty()
            when (f.type) {
                "choice" -> RCard(Modifier.padding(bottom = 10.dp)) { Tx(f.label, size = 12, color = T.sub); f.options.forEach { (id, name) -> Row(Modifier.fillMaxWidth().clickable { put(f.key, id) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { PRadio(v.ifEmpty { f.def } == id) { put(f.key, id) }; Tx(name, Modifier.padding(start = 10.dp), size = 15) } } }
                "bool" -> RCard(Modifier.padding(bottom = 10.dp)) { RToggle("shield", f.label, on = v == "1") { put(f.key, if (it) "1" else "") } }
                "app" -> RCard(Modifier.padding(bottom = 10.dp)) { RRow("apps", f.label, if (v.isEmpty()) (if (f.optional) tr("Any", "Herhangi") else "") else RoPhone.appName(ctx, v), trailing = if (f.optional && v.isNotEmpty()) ({ RIconBtn("close", tr("Remove", "Kaldır"), size = 16.dp) { put(f.key, "") } }) else null) { pick = f } }
                "days" -> Column(Modifier.padding(bottom = 10.dp)) { Tx(f.label, size = 12, color = T.sub); FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ('1'..'7').forEach { d -> RChip(Kinds.dayText("$d"), on = d in v) { val n = if (d in v) v.filter { it != d } else (v + d).toList().sorted().joinToString(""); if (n.isNotEmpty()) put(f.key, n) } } } }
                "time" -> TimeBox(f.label, v.ifEmpty { f.def }) { put(f.key, it) }
                "num" -> { val n = v.toDoubleOrNull()?.toFloat() ?: f.def.toFloatOrNull() ?: 0f; Column(Modifier.padding(bottom = 10.dp)) { Row(verticalAlignment = Alignment.Bottom) { Box(Modifier.weight(1f)) { RField(v, f.label, kb = if (f.min < 0) KeyboardType.Text else KeyboardType.Number) { t -> put(f.key, t.filter { it.isDigit() || it == '-' || it == '{' || it == '}' || it.isLetter() }.take(30)) } }; if (f.unit.isNotEmpty()) Tx(f.unit, Modifier.padding(start = 8.dp, bottom = 18.dp), color = T.sub) }
                    if (f.max - f.min <= 360) PSlider(n.coerceIn(f.min.toFloat(), f.max.toFloat()), { put(f.key, "${Math.round(it)}") }, f.min.toFloat()..f.max.toFloat()) {} } }
                else -> if (k.id in setOf("run", "enable")) RCard(Modifier.padding(bottom = 10.dp)) { Tx(f.label, size = 12, color = T.sub); val l = RoStore.list.value.filter { it.id != r.id }; if (l.isEmpty()) Tx(tr("No other routine", "Başka rutin yok"), Modifier.padding(vertical = 8.dp)); l.forEach { x -> Row(Modifier.fillMaxWidth().clickable { put(f.key, x.name) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { PRadio(v == x.name) { put(f.key, x.name) }; Tx(x.name, Modifier.padding(start = 10.dp), size = 15) } } }
                    else { RField(v, f.label, multi = f.type == "long") { last = f.key; put(f.key, it) }; if (f.type == "text" && f.key == "ssid") RPageNow(RoPhone.ssid(ctx)) { put(f.key, it) }; if (f.type == "text" && k.id == "bt" && f.key == "name") Paired(ctx) { put(f.key, it) } }
            } }
        // the values a text can hold: a tap puts one into the text that was written last
        val into = k.fields.filter { (it.type == "text" || it.type == "long") && it.key !in setOf("name", "ssid", "file") }; if (into.isNotEmpty() && Kinds.step(k.id) != null && k.id !in setOf("run", "enable")) { val own = r.steps.mapNotNull { s -> s.s("name").takeIf { it.isNotEmpty() && s.kind in setOf("set", "add", "http", "shell", "ai", "ping") } }.distinct()
            Tx(tr("Values", "Değerler"), Modifier.padding(top = 8.dp), size = 12, color = T.sub); FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { (own + TOLD).forEach { n -> RChip("{$n}") { val key = last?.takeIf { l -> into.any { it.key == l } } ?: into.last().key; put(key, b.a[key].orEmpty() + "{$n}") } } } }
    } }
}

@Composable private fun RPageNow(name: String, take: (String) -> Unit) { if (name.isNotEmpty()) RChip(name, "wifi") { take(name) } }
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Paired(c: Context, take: (String) -> Unit) { val l = remember { runCatching { @Suppress("DEPRECATION", "MissingPermission") android.bluetooth.BluetoothAdapter.getDefaultAdapter()?.bondedDevices?.mapNotNull { it.name } }.getOrNull().orEmpty() }; if (l.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { l.forEach { n -> RChip(n, "bluetooth") { take(n) } } } }

/** Hours and minutes, each with its own steps up and down. */
@Composable
private fun TimeBox(label: String, v: String, set: (String) -> Unit) { val m = When.mins(v); fun put(x: Int) { val t = Math.floorMod(x, 1440); set("%02d:%02d".format(java.util.Locale.US, t / 60, t % 60)) }
    RCard(Modifier.padding(bottom = 10.dp)) { Tx(label, size = 12, color = T.sub); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        @Composable fun part(n: Int, up: () -> Unit, down: () -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally) { RIconBtn("up", tr("Later", "İleri"), onClick = up); Tx("%02d".format(java.util.Locale.US, n), Modifier.width(56.dp), size = 30, bold = true, center = true); RIconBtn("down", tr("Earlier", "Geri"), onClick = down) }
        part(m / 60, { put(m + 60) }, { put(m - 60) }); Tx(":", size = 30, bold = true); part(m % 60 / 10 * 10 + m % 10, { put(m / 60 * 60 + (m % 60 / 5 * 5 + 5) % 60) }, { put(m / 60 * 60 + (m % 60 + 59) % 60) }) } } }

@Composable
private fun AppPick(back: () -> Unit, take: (String) -> Unit) { val ctx = LocalContext.current; BackHandler { back() }; var q by remember { mutableStateOf("") }; var all by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    LaunchedEffect(Unit) { all = withContext(Dispatchers.IO) { val pm = ctx.packageManager; pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).map { it.activityInfo.packageName }.distinct().map { it to RoPhone.appName(ctx, it) }.sortedBy { it.second.lowercase() } } }
    RPage(tr("App", "Uygulama"), onBack = back) { Column(Modifier.padding(horizontal = 12.dp)) { RField(q, tr("Search", "Ara"), "search") { q = it } }; val l = all
        if (l == null) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { RSpin(28.dp) } else LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp)) { items(l.filter { q.isBlank() || it.second.contains(q.trim(), true) }, key = { it.first }) { (p, n) -> Row(Modifier.fillMaxWidth().clickable { take(p) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { com.umutk.pulse.extras.blackout.AppIcon(p, 36); Tx(n, Modifier.padding(start = 14.dp), size = 15, lines = 1) } } } } }
