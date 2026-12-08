package com.umutk.pulse.extras.calculator

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import kotlinx.coroutines.launch
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.features.Calc
import com.umutk.pulse.frame
import com.umutk.pulse.tr

/**
 * Calculator, drawn like the Windows one of the look it is in: Windows 11 and 10 flat keys with the accent "=", Material with round keys,
 * Windows 7 / XP / 95 with the raised grey keys, sunken white display and a menu bar. Standard keys, percent, memory and a history list.
 */
@Composable
fun CalculatorHub(back: () -> Unit) {
    var e by rememberSaveable { mutableStateOf("") }
    var done by rememberSaveable { mutableStateOf(false) }
    var err by remember { mutableStateOf(false) }
    var mem by remember { mutableDoubleStateOf(0.0) }
    var showHistory by remember { mutableStateOf(false) }
    // held turned on its side the calculator opens as the advanced one (the scientific keys); with a wide screen the graph sits beside it
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val landscape = cfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    var mode by rememberSaveable { mutableStateOf(if (landscape) "scientific" else "standard") }
    var menu by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<String>() }
    val ops = "+−×÷"
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var scanNote by remember { mutableStateOf("") }
    var shot by remember { mutableStateOf<java.io.File?>(null) }
    // a photo of a sum (printed or written): the text is read on the phone and the sum goes to the screen, with its result under it
    val shoot = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.TakePicture()) { ok ->
        val f = shot; shot = null
        if (f == null) return@rememberLauncherForActivityResult
        if (!ok) { f.delete(); return@rememberLauncherForActivityResult }
        scanNote = tr("Reading…", "Okunuyor…")
        scope.launch {
            val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeFile(f.path, o)
                    var s = 1; while (o.outWidth / s > 2400 || o.outHeight / s > 2400) s *= 2
                    val bmp = android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = s })
                    // the camera stores an upright photo sideways with a tag: it is turned upright first
                    val deg = when (android.media.ExifInterface(f.path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
                    val up = if (bmp != null && deg != 0f) android.graphics.Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, android.graphics.Matrix().apply { postRotate(deg) }, true) else bmp
                    up?.let { com.umutk.pulse.ai.Ocr.read(ctx, it) }
                }.getOrNull().also { f.delete() }
            }
            val sum = text?.let { com.umutk.pulse.ai.OcrMath.extract(it) }
            if (sum == null) scanNote = tr("No sum found in the photo (without the Play build, Pulse AI needs a vision model)", "Fotoğrafta işlem bulunamadı (Play sürümü dışında Pulse AI'da görüntü modeli gerekir)")
            else { e = sum; done = false; err = false; scanNote = "" }
        }
    }
    fun scan() {
        val uri = runCatching {
            val f = java.io.File(ctx.getExternalFilesDir(null) ?: error("no storage"), "calc-${System.currentTimeMillis()}.jpg")
            shot = f
            androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        }.getOrNull() ?: run { scanNote = tr("No storage for the photo", "Fotoğraf için depolama yok"); return }
        try { shoot.launch(uri) } catch (_: Exception) { shot = null; scanNote = tr("No camera app", "Kamera uygulaması yok") }
    }
    val classic = T.tabs && T.id != "win10"
    // the turn button: the calculator holds the screen sideways or upright while it is open, and lets go when it closes
    val act = remember(ctx) { var c: android.content.Context? = ctx; while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext; c as? android.app.Activity }
    var turned by remember { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(act) { onDispose { if (turned) act?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED } }
    fun rotate() {
        act ?: return
        turned = true
        act.requestedOrientation = if (landscape) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
    }
    // a big screen: the calculator and two panes of the user's choice side by side (three in one)
    val wide = cfg.screenWidthDp >= 900
    var sides by remember { mutableStateOf(CalcSides.get(ctx)) }
    BackHandler { if (showHistory) showHistory = false else if (mode != "standard") mode = "standard" else back() }

    // a sum with brackets goes through the scientific parser, the plain ones through the simple one
    fun ev(x0: String): Double? { val x = com.umutk.pulse.extras.calculator.Sci.tidy(x0); return if ('(' in x || ')' in x) com.umutk.pulse.extras.calculator.Sci.eval(x) else Calc.eval(x) }
    fun num() = e.takeLastWhile { it.isDigit() || it == '.' }
    fun value(): Double? = if (e.isEmpty()) 0.0 else ev(e)
    fun set(v: Double?) { err = v == null; e = v?.let(Calc::show) ?: ""; done = v != null }
    fun press(k: String) {
        err = false
        if (done && (k[0].isDigit() || k == ".")) e = ""
        done = false
        val last = e.lastOrNull()
        when {
            k == "C" -> e = ""
            k == "CE" -> e = e.dropLast(num().length)
            k == "⌫" -> e = e.dropLast(1)
            k == "=" -> if (e.isNotEmpty()) { val v = ev(e); if (v != null) history.add(0, "$e = ${Calc.show(v)}"); set(v) }
            k == "±" -> value()?.let { set(-it) }
            k == "1/x" -> set(value()?.takeIf { it != 0.0 }?.let { 1 / it })
            k == "x²" -> set(value()?.let { it * it })
            k == "√" -> set(value()?.takeIf { it >= 0 }?.let { kotlin.math.sqrt(it) })
            k == "MC" -> mem = 0.0
            k == "MR" -> { e = Calc.show(mem); done = true }
            k == "M+" -> value()?.let { mem += it }
            k == "M−" -> value()?.let { mem -= it }
            e.length >= 40 -> {}
            // the bracket key: closes a bracket that is open, else opens one (a number before it is multiplied)
            k == "( )" -> {
                val open = e.count { it == '(' } - e.count { it == ')' }
                val afterNum = last != null && (last.isDigit() || last == ')' || last == '%')
                e += if (open > 0 && afterNum) ")" else if (afterNum) "×(" else "("
            }
            k in ops -> e = when {
                last == null -> if (k == "−") k else e
                k == "−" && (last == '×' || last == '÷') -> e + k
                last in ops -> e.trimEnd { it in ops }.let { if (it.isEmpty()) (if (k == "−") k else "") else it + k }
                else -> e + k
            }
            k == "%" -> if (last != null && (last.isDigit() || last == '.')) e += "%"
            k == "." -> if ('.' !in num() && last != '%') e += if (num().isEmpty()) "0." else "."
            last == '%' -> {}
            num() == "0" -> e = e.dropLast(1) + k
            else -> e += k
        }
    }
    val preview = if (!done && e.drop(1).any { it in ops || it == '%' || it == '(' }) ev(e.trimEnd { it in ops || it == '(' })?.let(Calc::show) else null
    val round = T.id == "material" || T.id == "amoled"
    val shown = if (err) tr("Error", "Hata") else e.ifEmpty { "0" }

    Row(Modifier.fillMaxSize().background(com.umutk.pulse.pageBg)) {
    Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (classic) 6.dp else 10.dp)) {
        // title row: back, the mode's name, history (standard) and the menu (the other modes and the look of the window)
        if (round && mode == "standard") Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clickable { showHistory = !showHistory }, contentAlignment = Alignment.Center) { PIcon("history", if (showHistory) Look.accent else T.text, 24.dp) }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(44.dp).clickable { mode = "convert"; showHistory = false }, contentAlignment = Alignment.Center) { PIcon("scale", T.text, 24.dp) }
            Box(Modifier.size(44.dp).clickable { mode = "scientific"; showHistory = false }, contentAlignment = Alignment.Center) { PIcon("function", T.text, 24.dp) }
            Box(Modifier.size(44.dp).clickable { mode = "advanced"; showHistory = false }, contentAlignment = Alignment.Center) { PIcon("calc", T.text, 24.dp) }
            Box(Modifier.size(44.dp).clickable { rotate() }, contentAlignment = Alignment.Center) { PIcon("rotate", T.text, 24.dp) }
            Box(Modifier.size(44.dp).clickable { menu = true }, contentAlignment = Alignment.Center) { PIcon("menu", T.text, 24.dp) }
        } else Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { back() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            Text(modeTitle(mode), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (mode == "standard") Box(Modifier.size(40.dp).clickable { showHistory = !showHistory }, contentAlignment = Alignment.Center) { PIcon("history", if (showHistory) Look.accent else T.text, 22.dp) }
            if (mode == "standard") Box(Modifier.size(40.dp).clickable { mode = "advanced"; showHistory = false }, contentAlignment = Alignment.Center) { PIcon("calc", T.text, 22.dp) }
            Box(Modifier.size(40.dp).clickable { rotate() }, contentAlignment = Alignment.Center) { PIcon("rotate", T.text, 22.dp) }
            Box(Modifier.size(40.dp).clickable { menu = true }, contentAlignment = Alignment.Center) { PIcon("menu", T.text, 22.dp) }
        }
        if (menu) CalcMenu(mode, { if (it == "scan") scan() else mode = it; showHistory = false; menu = false }, if (wide) sides else null, { sides = it; CalcSides.set(ctx, it) }) { menu = false }
        // the history floats over the calculator in a window of its own: the display and the keys stay where they are and show below it (a tap outside closes it)
        if (showHistory && mode == "standard") {
            val dens = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.ui.window.Popup(alignment = Alignment.TopCenter, offset = androidx.compose.ui.unit.IntOffset(0, with(dens) { 56.dp.roundToPx() }),
                onDismissRequest = { showHistory = false }, properties = androidx.compose.ui.window.PopupProperties(focusable = true)) {
                Column(Modifier.padding(horizontal = 10.dp).fillMaxWidth().heightIn(max = (cfg.screenHeightDp * .52f).dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).background(T.panel).verticalScroll(rememberScrollState())) {
                    if (history.isEmpty()) Text(tr("No calculations yet", "Henüz işlem yok"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                    history.forEach { h -> Text(h, color = T.text, fontSize = 18.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().clickable { e = h.substringAfter("= "); done = true; showHistory = false }.padding(12.dp)) }
                }
            }
        }
        if (mode != "standard") {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // Back leaves the pane for the plain calculator first, never the whole app
                BackHandler { mode = "standard" }
                when (mode) {
                    // a very wide screen: the keys and the graph side by side
                    "scientific" -> if (landscape && cfg.screenWidthDp >= 1100) androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(.55f).fillMaxSize()) { SciPane(classic) }
                        Box(Modifier.weight(.45f).fillMaxSize()) { GraphPane() }
                    } else SciPane(classic)
                    "graph" -> GraphPane(); "convert" -> ConvertPane(); "advanced" -> AdvancedPane(); else -> ProgrammerPane(classic)
                }
            }
            return@Column
        }
        if (round && landscape) {
            // sideways: two panes, the display (and the last sums) on the left, the keys on the right
            Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) {
                    history.take(3).reversed().forEach { h -> Text(h, color = T.sub.copy(alpha = .7f), fontSize = 14.sp, maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().clickable { e = h.substringAfter("= "); done = true }) }
                    Text(if (scanNote.isNotEmpty()) scanNote else preview?.let { "= " + grouped(it) } ?: " ", color = T.sub, fontSize = 18.sp, maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                    FitLine(grouped(shown), T.text, 56, Modifier.fillMaxWidth().padding(top = 4.dp))
                }
                CalcPad(listOf(listOf("C", "⌫", "%", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("( )", "0", ".", "=")), false, Modifier.weight(1f).fillMaxHeight().padding(vertical = 6.dp), onLong = { k -> if (k == "( )" && e.isNotEmpty()) { e = "(" + e.trim() + ")"; done = false } }) { press(it) }
            }
            Spacer(Modifier.height(8.dp))
            return@Column
        }
        if (round) {
            // the Material calculator: a roomy display (the earlier sum or the answer so far above, the number being typed below) and round keys of a sensible size
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) {
                Text(preview?.let { "= " + grouped(it) } ?: history.firstOrNull() ?: " ", color = T.sub, fontSize = 20.sp, maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                FitLine(grouped(shown), T.text, 64, Modifier.fillMaxWidth().padding(top = 6.dp))
            }
            RoundPad(listOf(listOf("C", "⌫", "%", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("( )", "0", ".", "=")), onLong = { k -> if (k == "( )" && e.isNotEmpty()) { e = "(" + e.trim() + ")"; done = false } }) { press(it) }
            Spacer(Modifier.height(48.dp))
            return@Column
        }
        val rowsL = if (classic) listOf(
            listOf("MC", "MR", "M+", "M−"), listOf("CE", "C", "⌫", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("±", "0", ".", "="),
        ) else listOf(
            listOf("MC", "MR", "M+", "M−"), listOf("%", "CE", "C", "⌫"), listOf("1/x", "x²", "√", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("±", "0", ".", "="),
        )
        if (landscape) {
            // sideways: the display on the left, the keys on the right
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
                    history.take(4).reversed().forEach { h -> Text(h, color = T.sub, fontSize = 13.sp, maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().clickable { e = h.substringAfter("= "); done = true }) }
                    Column(Modifier.fillMaxWidth().then(if (classic) Modifier.background(Color.White).frame(T, raised = false) else Modifier).padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.End) {
                        Text(if (scanNote.isNotEmpty()) scanNote else preview?.let { "= " + grouped(it) } ?: if (mem != 0.0) "M" else " ", color = if (classic) Color.Black else T.sub, fontSize = 16.sp, maxLines = 1)
                        FitLine(grouped(shown), if (classic) Color.Black else T.text, 46, Modifier.fillMaxWidth())
                    }
                }
                CalcPad(rowsL, classic, Modifier.weight(1.2f).fillMaxHeight(), onLong = { k -> if (k == "( )" && e.isNotEmpty()) { e = "(" + e.trim() + ")"; done = false } }) { press(it) }
            }
            Spacer(Modifier.height(8.dp))
            return@Column
        }
        // display
        Column(
            Modifier.fillMaxWidth().then(if (classic) Modifier.background(Color.White).frame(T, raised = false) else Modifier).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(if (scanNote.isNotEmpty()) scanNote else preview?.let { "= " + grouped(it) } ?: if (mem != 0.0) "M" else " ", color = if (classic) Color.Black else T.sub, fontSize = 16.sp, maxLines = 1)
            FitLine(grouped(shown), if (classic) Color.Black else T.text, 46, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(6.dp))
        val rows = if (classic) listOf(
            listOf("MC", "MR", "M+", "M−"), listOf("CE", "C", "⌫", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("±", "0", ".", "="),
        ) else listOf(
            listOf("MC", "MR", "M+", "M−"), listOf("%", "CE", "C", "⌫"), listOf("1/x", "x²", "√", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("±", "0", ".", "="),
        )
        // a long press on the bracket key (or any key of the second row's brackets) puts the whole sum in brackets
        CalcPad(rows, classic, Modifier.weight(1f), onLong = { k -> if (k == "( )" && e.isNotEmpty()) { e = "(" + e.trim() + ")"; done = false } }) { press(it) }
        Spacer(Modifier.height(44.dp))
    }
    // the side panes of the big screen (not beside a pane that is already open full)
    if (wide && mode == "standard") sides.forEach { p ->
        Box(Modifier.width(1.dp).fillMaxHeight().background(T.sub.copy(alpha = .2f)))
        Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 8.dp)) {
            Text(modeTitle(p), color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 10.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (p) {
                    "scientific" -> SciPane(classic); "advanced" -> AdvancedPane(); "graph" -> GraphPane(); "convert" -> ConvertPane(); "programmer" -> ProgrammerPane(classic)
                    else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        if (history.isEmpty()) Text(tr("No calculations yet", "Henüz işlem yok"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                        history.forEach { h -> Text(h, color = T.text, fontSize = 17.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().clickable { e = h.substringAfter("= "); done = true }.padding(10.dp)) }
                    }
                }
            }
        }
    }
    }
}


/** Round keys in rows, as large as the width allows (but not taller than 84 dp), sitting at the bottom: the room above is the display's. */
@Composable
private fun RoundPad(rows: List<List<String>>, onLong: (String) -> Unit = {}, onKey: (String) -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 10.dp
        val cols = rows[0].size
        // never taller than 60% of the room: the display above keeps the rest and the rows do not climb over it
        val side = minOf((maxWidth - gap * (cols - 1)) / cols, 84.dp, ((maxHeight - gap * (rows.size - 1)) / rows.size) * .6f)
        // wider than tall (landscape): the keys stretch across the width as pills instead of small squares in the middle
        val keyW = if (maxWidth > maxHeight) minOf((maxWidth - gap * (cols - 1)) / cols, 170.dp) else side
        Column(Modifier.align(Alignment.BottomCenter), verticalArrangement = Arrangement.spacedBy(gap)) {
            rows.forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(gap)) { r.forEach { k -> CalcKey(k, Modifier.size(keyW, side), false, { onLong(k) }) { onKey(k) } } } }
        }
    }
}

/** A grid of keys that fills the room it is given: every row and every key takes an equal share, in the key style of the look. */
@Composable
internal fun CalcPad(rows: List<List<String>>, classic: Boolean, modifier: Modifier = Modifier, onLong: (String) -> Unit = {}, onKey: (String) -> Unit) {
    val gap = if (classic) 4.dp else if (T.id == "win10") 2.dp else if (T.id == "amoled" || T.id == "material") 8.dp else 3.dp
    val round = T.id == "amoled" || T.id == "material"
    if (!round) {
        // Windows looks: keys of a modest height, sitting at the bottom; the room above them is for the display
        androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            val n = rows.size
            val fit = if (constraints.hasBoundedHeight) (maxHeight - gap * (n - 1)) / n else 48.dp
            val rowH = minOf(fit, 58.dp).coerceAtLeast(30.dp)
            Column(Modifier.fillMaxWidth().widthIn(max = if (maxWidth > maxHeight) 900.dp else 520.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth().height(rowH), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { k -> CalcKey(k, Modifier.weight(1f).fillMaxHeight(), classic, { onLong(k) }) { onKey(k) } }
                    }
                }
            }
        }
        return
    }
    Column(modifier.fillMaxWidth().widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { k ->
                    // round keys stay round: a square as big as the cell allows, centred (a stretched circle is a thin pill)
                    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        val side = minOf(maxWidth, maxHeight)
                        CalcKey(k, Modifier.size(side), classic, { onLong(k) }) { onKey(k) }
                    }
                }
            }
        }
    }
}

private fun modeTitle(m: String) = when (m) {
    "scientific" -> tr("Scientific", "Bilimsel"); "graph" -> tr("Graphing", "Grafik"); "convert" -> tr("Converter", "Dönüştürücü")
    "programmer" -> tr("Programmer", "Programcı"); "advanced" -> tr("Advanced", "Gelişmiş"); "history" -> tr("History", "Geçmiş"); else -> tr("Calculator", "Hesap makinesi")
}

/** The menu: the modes, and the look of the calculator (Windows 11 / 10 / 7 / XP / 95, Material, AMOLED). */
@Composable
private fun CalcMenu(mode: String, onMode: (String) -> Unit, sides: List<String>?, onSides: (List<String>) -> Unit, onClose: () -> Unit) {
    var look by remember { mutableStateOf(false) }
    val c = com.umutk.pulse.LocalExtraLook.current
    if (look && c != null) com.umutk.pulse.SetLookDialog(tr("Look", "Görünüm"), com.umutk.pulse.ExtraToolLook.ids, c.id, { com.umutk.pulse.ExtraToolLook.name(it) }, { c.set(it) }) { look = false; onClose() }
    else com.umutk.pulse.WinAlert(onDismissRequest = onClose, title = { Text(tr("Calculator", "Hesap makinesi")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf("standard" to "calc", "scientific" to "function", "advanced" to "calc", "graph" to "performance", "convert" to "scale", "programmer" to "terminal", "scan" to "image").forEach { (m, icon) ->
                    Row(Modifier.fillMaxWidth().clickable { onMode(m) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon(icon, if (m == mode) Look.accent else T.text, 22.dp)
                        Spacer(Modifier.size(12.dp))
                        Text(if (m == "scan") tr("Sum from a photo", "Fotoğraftan işlem") else modeTitle(m), color = if (m == mode) Look.accent else T.text, fontSize = 16.sp)
                    }
                }
                // a big screen: the two panes beside the calculator, picked here (two at most)
                if (sides != null) {
                    Text(tr("Beside the calculator", "Hesap makinesinin yanında"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    CalcSides.ALL.forEach { p ->
                        val on = p in sides
                        Row(Modifier.fillMaxWidth().clickable { onSides(if (on) sides - p else (sides + p).takeLast(2)) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.umutk.pulse.PCheck(on, { _ -> onSides(if (on) sides - p else (sides + p).takeLast(2)) })
                            Spacer(Modifier.size(10.dp))
                            Text(modeTitle(p), color = T.text, fontSize = 15.sp)
                        }
                    }
                }
                if (c != null) Row(Modifier.fillMaxWidth().clickable { look = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("palette", T.text, 22.dp); Spacer(Modifier.size(12.dp)); Text(tr("Look", "Görünüm"), color = T.text, fontSize = 16.sp)
                }
            }
        },
        confirmButton = { com.umutk.pulse.PButton(tr("Close", "Kapat"), onClick = onClose) })
}

/** One key in the look of the window: every Windows look has its own key, Material and AMOLED have round ones. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal fun CalcKey(k: String, modifier: Modifier, classic: Boolean, onLong: () -> Unit = {}, onClick: () -> Unit) {
    val equals = k == "="
    val digit = k.length == 1 && (k[0].isDigit() || k == "." || k == "±")
    val op = k in setOf("÷", "×", "−", "+")
    val mem = k.startsWith("M")
    val acc = Look.accent
    val id = T.id
    val round = id == "amoled" || id == "material"
    val shape: androidx.compose.ui.graphics.Shape = when {
        round -> androidx.compose.foundation.shape.CircleShape
        id == "win11" -> RoundedCornerShape(6.dp)
        id == "win7" || id == "xp" -> RoundedCornerShape(3.dp)
        else -> RoundedCornerShape(0.dp)
    }
    // fill: a brush for the glossy Windows 7 and XP keys, a colour for the rest
    val brush: androidx.compose.ui.graphics.Brush = when (id) {
        "win7" -> androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE9EEF5), Color(0xFFD3DCE8), Color(0xFFE1E8F1)))
        "xp" -> androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF5F4EA), Color(0xFFECE9D8), Color(0xFFD6D0C0)))
        else -> {
            val c = when {
                id == "win95" -> Color(0xFFC0C0C0)
                id == "amoled" -> when { equals -> acc; op -> Color(0xFF1F1F1F); else -> Color(0xFF151515) }
                equals -> acc
                digit -> T.text.copy(alpha = .10f).compositeOver(T.panel)
                mem -> Color.Transparent
                else -> T.text.copy(alpha = .05f).compositeOver(T.panel)
            }
            androidx.compose.ui.graphics.SolidColor(c)
        }
    }
    val ink = when {
        equals -> com.umutk.pulse.onAccent(acc)
        id == "win95" || id == "win7" -> if (op || k in setOf("C", "CE", "⌫")) Color(0xFFB00000) else if (mem) Color(0xFFB00000) else Color.Black
        id == "xp" -> if (op || k in setOf("C", "CE", "⌫", "±") || mem) Color(0xFFCC0000) else Color(0xFF0A246A)
        round && k in setOf("C", "CE", "⌫") -> Color(0xFFEF5350)
        id == "amoled" -> if (op) Color(0xFFFFB74D) else if (mem) Color(0xFF9E9E9E) else Color.White
        mem -> T.sub
        else -> T.text
    }
    val border = when (id) { "win7" -> Color(0xFF8C99AD); "xp" -> Color(0xFF003C74); "amoled" -> Color(0xFF2A2A2A); else -> null }
    // a press shrinks the key a little and lightens it; it springs back on release
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val press by androidx.compose.animation.core.animateFloatAsState(if (pressed) 1f else 0f, androidx.compose.animation.core.tween(if (pressed) 60 else 160), label = "key")
    Box(
        modifier.fillMaxWidth().graphicsLayer { val sc = 1f - .08f * press; scaleX = sc; scaleY = sc }.clip(shape).background(brush)
            .then(if (id == "win95") Modifier.frame(T, raised = true) else if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .combinedClickable(interactionSource = src, indication = null, onLongClick = onLong, onClick = onClick)
            .drawWithContent { drawContent(); if (press > 0f) drawRect(Color.White.copy(alpha = .22f * press)) },
        contentAlignment = Alignment.Center,
    ) { Text(k, color = ink, fontSize = if (mem) 14.sp else if (round) 26.sp else 20.sp, fontWeight = if (digit || id == "xp") FontWeight.SemiBold else FontWeight.Normal) }
}

private fun Color.compositeOverBg(): Color = compositeOver(T.panel)


/**
 * Numbers as people write them: groups of three (2.450.000 in Turkish, 2,450,000 in English) and the decimal sign of the language.
 * Only for the screen; what is typed and worked out keeps its plain form.
 */
internal fun grouped(s: String): String {
    val turkish = java.util.Locale.getDefault().language == "tr"
    val sep = if (turkish) '.' else ','; val dec = if (turkish) "," else "."
    return Regex("""(\d+)(\.\d*)?""").replace(s) { m ->
        val int = m.groupValues[1]
        val g = if (int.length <= 3) int else int.reversed().chunked(3).joinToString(sep.toString()).reversed()
        g + m.groupValues[2].let { if (it.isEmpty()) "" else dec + it.drop(1) }
    }
}

/** One line that always fits: the text shrinks (down to 18 sp) instead of breaking onto a second line over the first. */
@Composable
private fun FitLine(text: String, color: Color, maxSp: Int, modifier: Modifier) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier, contentAlignment = Alignment.CenterEnd) {
        val tm = androidx.compose.ui.text.rememberTextMeasurer()
        val width = constraints.maxWidth
        val size = remember(text, width) {
            var sp = maxSp
            while (sp > 18 && tm.measure(text, androidx.compose.ui.text.TextStyle(fontSize = sp.sp, fontWeight = FontWeight.Light), maxLines = 1, softWrap = false).size.width > width) sp -= 2
            sp
        }
        Text(text, color = color, fontSize = size.sp, fontWeight = FontWeight.Light, maxLines = 1, softWrap = false, textAlign = TextAlign.End)
    }
}
