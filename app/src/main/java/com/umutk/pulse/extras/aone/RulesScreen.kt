package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import com.umutk.pulse.PButton
import com.umutk.pulse.WinAlert
import com.umutk.pulse.PProgress
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Display Assistant + Sound Assistant: uygulama başına kurallar. */
@Composable
fun RulesScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    var apps by remember { mutableStateOf(AppCache.launchable) }
    var q by remember { mutableStateOf("") }
    var onlyRules by remember { mutableStateOf(false) }
    var rules by remember { mutableStateOf(Rules.all(ctx)) }
    var edit by remember { mutableStateOf<AppRow?>(null) }
    var a11y by remember { mutableStateOf(ctx.a11yOn()) }

    LaunchedEffect(Unit) {
        apps = AppCache.load(ctx)
    }
    val list = remember(apps, q, onlyRules, rules) {
        apps.orEmpty().filter { (!onlyRules || it.pkg in rules) && (q.isBlank() || it.label.contains(q, true) || it.pkg.contains(q, true)) }
    }

    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptList("rules"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
        item {
            if (!a11y) NCard(Modifier.padding(bottom = 10.dp)) {
                SettingRow(tl("Servis kapalı"), tl("Kurallar için erişilebilirlik servisi gerekli. Root ile aç."), "Accessibility")
                NButton(tl("Servisi aç"), Modifier.fillMaxWidth()) { su(ENABLE_A11Y); a11y = true }
            }
            AField(q, { q = it }, Modifier.fillMaxWidth(), hint = tl("Uygulama ara…"), singleLine = true, search = true, mono = true)
            SwitchRow("Kuralı olanlar", "${rules.size}", onlyRules, "Rule") { onlyRules = it }
            if (apps == null) PProgress(null)
        }
        items(list, key = { it.pkg }) { a ->
            val r = rules[a.pkg]
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(boxShape(16.dp))
                    .background(Cs.surfaceContainer).clickable { edit = a }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(a.pkg)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(r?.let { summary(it) } ?: a.pkg, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = if (r != null) HotText else Cs.onSurfaceVariant)
                }
            }
        }
    }

    edit?.let { a ->
        RuleDialog(a, Rules.get(ctx, a.pkg), onSave = { nr -> Rules.set(ctx, a.pkg, nr); rules = Rules.all(ctx) }, onDismiss = { edit = null })
    }
}

fun summary(r: Rule) = listOfNotNull(
    r.hz.takeIf { it > 0 }?.let { "$it Hz" },
    r.timeoutSec.takeIf { it > 0 }?.let { "${it}sn" },
    tl("açık tut").takeIf { r.keepOn },
    r.brightMax.takeIf { it >= 0 }?.let { (if (L.en) "brightness" else "parlaklık") + " ≤${it * 100 / 255}%" },
    r.mediaVol.takeIf { it >= 0 }?.let { (if (L.en) "volume " else "ses %") + "$it" + (if (L.en) "%" else "") },
    when (r.rotate) { 0 -> tl("dikey"); 1 -> tl("otomatik döndür"); else -> null },
).joinToString(" · ")

@Composable
fun RuleDialog(a: AppRow, init: Rule, onSave: (Rule) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var r by remember { mutableStateOf(init) }
    val modes = remember {
        (ctx.getSystemService(android.content.Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager)
            .getDisplay(0)?.let { d -> if (android.os.Build.VERSION.SDK_INT >= 23) d.supportedModes.map { it.refreshRate.roundToInt() }.distinct().sorted() else null } ?: listOf(60, 120)
    }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Row(verticalAlignment = Alignment.CenterVertically) { AppIcon(a.pkg); Spacer(Modifier.width(10.dp)); Text(a.label, maxLines = 1) } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ChoiceRow("Yenileme hızı", listOf(-1 to "Varsayılan") + modes.map { it to "$it Hz" }, if (r.hz < 0) -1 else r.hz, "Speed") { r = r.copy(hz = it) }
                ChoiceRow("Ekran zaman aşımı", listOf(-1 to "Varsayılan", 30 to "30 sn", 60 to "1 dk", 300 to "5 dk", 600 to "10 dk", 1800 to "30 dk"), if (r.timeoutSec < 0) -1 else r.timeoutSec, "Timer") { r = r.copy(timeoutSec = it) }
                ChoiceRow("Döndürme", listOf(-1 to "Varsayılan", 0 to "Dikey kilit", 1 to "Otomatik"), if (r.rotate < 0) -1 else r.rotate, "ScreenRotation") { r = r.copy(rotate = it) }
                SwitchRow(tl("Ekranı açık tut"), null, r.keepOn, "WbSunny") { r = r.copy(keepOn = it) }
                SwitchRow(tl("Parlaklık sınırı"), null, r.brightMax >= 0, "BrightnessMedium") { r = r.copy(brightMax = if (it) 180 else -1) }
                if (r.brightMax >= 0) ValueSlider(tl("En fazla"), r.brightMax.toFloat(), 10f..255f, fmt = { "${(it * 100 / 255).roundToInt()}%" }, onChange = { r = r.copy(brightMax = it.roundToInt()) }, onDone = {})
                SwitchRow("Uygulama sesi (medya)", null, r.mediaVol >= 0, "GraphicEq") { r = r.copy(mediaVol = if (it) 50 else -1) }
                if (r.mediaVol >= 0) ValueSlider("Ses", r.mediaVol.toFloat(), 0f..100f, fmt = { "%${it.roundToInt()}" }, onChange = { r = r.copy(mediaVol = it.roundToInt()) }, onDone = {})
            }
        },
        confirmButton = { PButton(tl("KAYDET")) { onSave(r); onDismiss() } },
        dismissButton = { PButton(tl("TEMİZLE")) { onSave(Rule()); onDismiss() } },
    )
}

@Composable
fun AppIcon(pkg: String, size: Int = 36) {
    val ctx = LocalContext.current
    val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, pkg) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val d = ctx.packageManager.getApplicationIcon(pkg)
                val px = (size * ctx.resources.displayMetrics.density).toInt()
                val b = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
                val c = android.graphics.Canvas(b); d.setBounds(0, 0, px, px); d.draw(c)
                b.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(Modifier.size(size.dp).clip(boxShape(10.dp)).background(Cs.surfaceContainerHighest)) {
        bmp?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize()) }
    }
}
