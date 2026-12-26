package com.umutk.pulse.extras.keyboard

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.runtime.LaunchedEffect
import com.umutk.pulse.extras.keyboard.KeyboardEffects.keyWash
import com.umutk.pulse.extras.keyboard.KeyboardEffects.boardWash
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.ExtraLookRow
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PDialog
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import androidx.compose.material3.Icon
import com.umutk.pulse.PSlider
import com.umutk.pulse.PSwitch
import com.umutk.pulse.Look
import com.umutk.pulse.T
import com.umutk.pulse.pageGutter
import com.umutk.pulse.tr
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Pulse keyboard's settings: set-up, a live picture of the keyboard, themes (with a custom one), size, typing and the learned words. */
/**
 * The keyboard's settings. In the AMOLED look a touch stays on pure black: the ripple is a faint white (8% at most), never the grey wash of the default;
 * the other looks keep their own press.
 */
@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
fun KeyboardSettings(back: () -> Unit) {
    if (T.id == "amoled") {
        val soft = remember { androidx.compose.material3.RippleConfiguration(color = Color.White.copy(alpha = .5f)) }
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalRippleConfiguration provides soft) { KeyboardSettingsBody(back) }
    } else KeyboardSettingsBody(back)
}

@Composable
private fun KeyboardSettingsBody(back: () -> Unit) {
    val ctx = LocalContext.current
    // each section is a page of its own: back leaves the page first, then the settings
    BackHandler { if (KbPage.cur != null) KbPage.cur = null else back() }
    // the settings start fresh every time they are opened: no section left open and no old search text from the last visit
    remember { KbPage.cur = null; KbFind.q = ""; 0 }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { KbPage.cur = null; KbFind.q = "" } }
    // read once when the page opens: read again on every redraw it put back what a slider was just moved to (and the preview and tones did not follow)
    remember { KeyboardPrefs.load(ctx); KeyboardThemes.loadSystem(ctx); 0 }
    val save = { KeyboardPrefs.saveLater(ctx) }
    val st = remember { KbState().also { it.slots = listOf("to", "the", "that"); it.lang = KeyboardPrefs.langNow() } }
    var test by remember { mutableStateOf("") }
    var askReset by remember { mutableStateOf(false) }
    var askForget by remember { mutableStateOf(false) }
    var learned by remember { mutableStateOf(KeyboardDictionary.learnedCount()) }
    val dark = (ctx.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
    st.dark = dark

    val acts = remember { PreviewKbActions(st) }
    // the picked press effect plays on a few keys of the preview by itself, so it is seen without typing
    LaunchedEffect(KeyboardPrefs.pressFx, KeyboardPrefs.fxColor) {
        if (KeyboardPrefs.pressFx <= 0) return@LaunchedEffect
        kotlinx.coroutines.delay(300)
        repeat(4) {
            st.letterRects.values.randomOrNull()?.let { r -> if (st.bursts.size > 4) st.bursts.removeAt(0); st.bursts.add(KbBurst(r, System.nanoTime() / 1_000_000)) }
            kotlinx.coroutines.delay(380)
        }
    }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var rev by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf<String?>(null) }
    // the live keyboard at the bottom is shown only when asked for (the button at the top), so it does not take the room of the settings
    var showKb by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var dataNote by remember { mutableStateOf("") }
    var shortcutName by remember { mutableStateOf("") }
    var shortcutText by remember { mutableStateOf("") }
    var shortcutEntries by remember { mutableStateOf(KeyShortcuts.all(ctx)) }
    var cornerKeyText by remember { mutableStateOf("a") }
    var cornerDirection by remember { mutableStateOf("ne") }
    var cornerValue by remember { mutableStateOf("") }
    var cornerNote by remember { mutableStateOf("") }
    val homeScroll = rememberScrollState()
    // a category always opens at its top; only the list of categories keeps its place
    val sectionScroll = remember(KbPage.cur) { androidx.compose.foundation.ScrollState(0) }
    val exportData = androidx.activity.compose.rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            val n = withContext(Dispatchers.IO) { runCatching { KeyboardBackup.export(ctx, uri, KbBackupPw.pw) }.getOrDefault(-1) }
            dataNote = if (n >= 0) tr("Saved ($n files)", "Kaydedildi ($n dosya)") else tr("Could not save", "Kaydedilemedi")
        }
    }
    val importData = androidx.activity.compose.rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = withContext(Dispatchers.IO) { runCatching { KeyboardBackup.import(ctx, uri, KbBackupPw.pw) }.getOrDefault(-1) }
            dataNote = if (n == -2) tr("Wrong or missing password", "Şifre yanlış ya da boş") else if (n >= 0) tr("Loaded ($n files)", "Yüklendi ($n dosya)") else tr("This is not a keyboard backup", "Bu bir klavye yedeği değil")
            learned = KeyboardDictionary.learnedCount(); rev++
        }
    }
    // the keyboard stays at the bottom, as it does on the phone, so every change shows at once
    Column(Modifier.fillMaxSize()) {
    val pageScroll = if (KbPage.cur == null) homeScroll else sectionScroll
    Column(Modifier.weight(1f).verticalScroll(pageScroll).padding(horizontal = pageGutter)) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { if (KbPage.cur != null) KbPage.cur = null else back() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 20.dp) }
            Text(KbPage.cur ?: tr("Keyboard", "Klavye"), color = T.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.size(40.dp).clickable { showKb = !showKb }, contentAlignment = Alignment.Center) { PIcon("keyboard", if (showKb) T.accent else T.text, 22.dp) }
        }
        val home = KbPage.cur == null
        if (home) ExtraLookRow()

        // set-up: switch the keyboard on, then pick it
        if (home) PCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(tr("Turn on", "Etkinleştir"), Modifier.weight(1f)) { ctx.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                PButton(tr("Choose", "Seç"), Modifier.weight(1f)) { (ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }
            }
            Spacer(Modifier.height(8.dp))
            PField(test, { test = it }, tr("Try it here", "Burada dene"), Modifier.fillMaxWidth())
            // keeps Pulse Keyboard the default after Pulse is force-stopped (set back through root or Shizuku when Pulse opens)
            var keepDefault by remember { mutableStateOf(KeyboardDefault.keep(ctx)) }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Keep Pulse as the keyboard", "Pulse'u klavye olarak tut"), color = T.text, fontSize = 15.sp)
                    Text(tr("Needs root or Shizuku", "Root ya da Shizuku gerekir"), color = T.sub, fontSize = 12.sp)
                }
                KbSwitch(keepDefault, { on ->
                    keepDefault = on
                    KeyboardDefault.setKeep(ctx, on)
                    if (on) Thread { runCatching { KeyboardDefault.restore(ctx.applicationContext) } }.start()
                })
            }
        }

        // themes
        // search the settings: the sections open and only the matching switches show
        if (home) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PField(KbFind.q, { KbFind.q = it }, tr("Search settings", "Ayarlarda ara"), Modifier.weight(1f).padding(vertical = 6.dp))
        }
        // the features that matter most, all in one place: pick what you want (each one is also in its own section below)
        KbSection("tune", tr("Pick your features", "Özelliklerini seç")) {
            Switch(tr("Suggestions", "Öneriler"), tr("The bar above the keys offers words", "Tuşların üstündeki çubuk kelime önerir"), KeyboardPrefs.suggestions) { KeyboardPrefs.suggestions = it; save() }
            Switch(tr("Autocorrect", "Otomatik düzeltme"), tr("Words are corrected to the middle suggestion as you type", "Yazdıkça kelime ortadaki öneriye düzeltilir"), KeyboardPrefs.autocorrect) { KeyboardPrefs.autocorrect = it; save() }
            Switch(tr("Learn from what I type", "Yazdıklarımdan öğren"), tr("New words and names are kept on the phone", "Yeni kelimeler ve isimler telefonda tutulur"), KeyboardPrefs.learn) { KeyboardPrefs.learn = it; save() }
            Switch(tr("Capital at the start of a sentence", "Cümle başında büyük harf"), "", KeyboardPrefs.autoCap) { KeyboardPrefs.autoCap = it; save() }
            Switch(tr("Emoji suggestions", "Emoji önerileri"), tr("A word can offer its emoji", "Kelime kendi emojisini önerebilir"), KeyboardPrefs.emojiPredictions) { KeyboardPrefs.emojiPredictions = it; save() }
            Switch(tr("Mark a possible slip", "Olası yazım hatasını işaretle"), tr("A small grey dot on a word you typed that looks like a kept mistake", "Yazdığın kelime kalmış bir hataya benziyorsa küçük gri nokta"), KeyboardPrefs.slipMark) { KeyboardPrefs.slipMark = it; save() }
            Switch(tr("Block Circle to Search", "Circle to Search'ü engelle"), tr("The phone's own one is off while the keyboard is up (root or Shizuku)", "Klavye açıkken telefonun kendi aracı kapalı (root ya da Shizuku)"), KeyboardPrefs.blockCts) { KeyboardPrefs.blockCts = it; save(); if (!it) CtsGuard.repair(ctx) }
            val assistantChoices = remember(ctx.packageManager) {
                KeyboardAssistant.choices(ctx) + KeyboardAssistant.Choice(KeyboardAssistant.NONE, "Off", null)
            }
            // the same choices for the space bar and the Win key (Pulse's own Circle to Search by default)
            listOf(
                Triple(tr("Hold the space bar", "Boşluk tuşunu basılı tut"), { KeyboardPrefs.spaceAssistant }, { v: String -> KeyboardPrefs.spaceAssistant = v }),
                Triple(tr("Hold the Win key", "Win tuşunu basılı tut"), { KeyboardPrefs.winAction }, { v: String -> KeyboardPrefs.winAction = v }),
            ).forEach { (title, cur, put) ->
                Text(title, color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                assistantChoices.forEach { choice ->
                    val selected = cur() == choice.id
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (selected) T.accent.copy(alpha = .14f) else Color.Transparent)
                            .clickable { put(choice.id); save() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (choice.icon != null) {
                            val icon = remember(choice.id) { runCatching { choice.icon.toBitmap(64, 64).asImageBitmap() }.getOrNull() }
                            if (icon != null) Image(icon, null, Modifier.size(24.dp))
                        } else {
                            PIcon(if (choice.id == KeyboardAssistant.NONE) "close" else "search", if (selected) T.accent else T.sub, 22.dp)
                        }
                        Text(
                            when (choice.id) {
                                KeyboardAssistant.PULSE -> "Circle to Search"
                                KeyboardAssistant.SYSTEM -> tr("The phone's Circle to Search", "Telefonun Circle to Search'ü")
                                KeyboardAssistant.NONE -> tr("Off", "Kapalı")
                                else -> choice.label
                            },
                            color = if (selected) T.accent else T.text,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f).padding(start = 10.dp),
                        )
                        if (selected) PIcon("check", T.accent, 18.dp)
                    }
                }
            }
            Switch(tr("Number row", "Sayı satırı"), "", KeyboardPrefs.numberRow) { KeyboardPrefs.numberRow = it; save() }
            Switch(tr("Symbols on long press", "Basılı tutunca semboller"), "", KeyboardPrefs.longPressSymbols) { KeyboardPrefs.longPressSymbols = it; save() }
            Switch(tr("Key pop-ups", "Tuş balonları"), "", KeyboardPrefs.keyPopups) { KeyboardPrefs.keyPopups = it; save() }
            KeyShrinkEditor { save() }
            Switch(tr("Vibration", "Titreşim"), "", KeyboardPrefs.haptic) { KeyboardPrefs.haptic = it; save() }
            Switch(tr("Key sound", "Tuş sesi"), "", KeyboardPrefs.sound) { KeyboardPrefs.sound = it; save() }
        }
        KbSection("palette", tr("Theme", "Tema")) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KeyboardThemes.ids.forEach { id -> ThemeTile(id, dark, KeyboardPrefs.theme == id) { KeyboardPrefs.theme = id; save() } }
            }
            // Google Keyboard: its tone and the key borders
            // the colour of these settings' switches (Material and AMOLED looks)
            SwitchColorRow(save)
            // SwiftKey, Samsung, Google Keyboard and Material: their white form, even in dark mode
            if (KeyboardPrefs.theme in KeyboardThemes.lightIds) {
                Switch(tr("Light", "Açık"), "", KeyboardPrefs.lightKeys) { KeyboardPrefs.lightKeys = it; save() }
            }
            // Material: the phone's own (wallpaper) colours, Android 12+
            if (KeyboardPrefs.theme == "material" && android.os.Build.VERSION.SDK_INT >= 31) {
                Switch(tr("Dynamic colour", "Dinamik renk"), "", KeyboardPrefs.gbTone == "system") { KeyboardPrefs.gbTone = if (it) "system" else "material"; KeyboardThemes.loadSystem(ctx); save() }
            }
            if (KeyboardPrefs.theme == "gboard") {
                Text(tr("Tone", "Ton"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system" to tr("System colours", "Sistem renkleri"), "teal" to tr("Teal grey", "Yeşilimsi gri"), "smoke" to tr("Smoke", "Duman"), "black" to tr("Black", "Siyah"), "material" to "Material").forEach { (k, n) ->
                        PChip(KeyboardPrefs.gbTone == k, n) { KeyboardPrefs.gbTone = k; if (k == "system") KeyboardThemes.loadSystem(ctx); save() }
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PChip(KeyboardPrefs.gbBorders, tr("Key borders", "Tuş kenarları")) { KeyboardPrefs.gbBorders = !KeyboardPrefs.gbBorders; save() }
                    PChip(KeyboardPrefs.gbGlass, tr("See-through", "Şeffaf")) { KeyboardPrefs.gbGlass = !KeyboardPrefs.gbGlass; save() }
                }
            }
            // key shape and icon family over the theme (the theme's own by default)
            Text(tr("Key corners", "Tuş köşeleri") + ": " + (if (KeyboardPrefs.keyRadius < 0) tr("Theme", "Tema") else "${KeyboardPrefs.keyRadius}"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(-1 to tr("Theme", "Tema"), 0 to tr("Square", "Kare"), 4 to tr("Soft", "Yumuşak"), 10 to tr("Round", "Yuvarlak"), 24 to tr("Pill", "Hap")).forEach { (r, n) ->
                    PChip(KeyboardPrefs.keyRadius == r, n) { KeyboardPrefs.keyRadius = r; save() }
                }
            }
            Text(tr("Emoji board look", "Emoji tahtası görünümü"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf("same") + KeyboardThemes.ids.filter { it != "custom" }).forEach { id ->
                    PChip(KeyboardPrefs.emojiTheme == id, if (id == "same") tr("Same", "Aynı") else KeyboardThemes.name(id)) { KeyboardPrefs.emojiTheme = id; save() }
                }
            }
            Text(tr("Icons", "Simgeler"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("theme" to tr("Theme", "Tema"), "outlined" to tr("Outlined", "Çizgi"), "filled" to tr("Filled", "Dolu"), "rounded" to tr("Rounded", "Yuvarlak"), "sharp" to tr("Sharp", "Keskin")).forEach { (k, n) ->
                    PChip(KeyboardPrefs.keyIcons == k, n) { KeyboardPrefs.keyIcons = k; save() }
                }
            }
            // a theme copied from a screenshot of another keyboard: its colours go into the Custom theme
            val pickShot = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { u ->
                if (u != null) KbThemeCopy.read(ctx, u)?.let { c ->
                    KeyboardPrefs.cBg = c.bg; KeyboardPrefs.cKey = c.key; KeyboardPrefs.cSpecial = c.special; KeyboardPrefs.cText = c.text; KeyboardPrefs.cAccent = c.accent; KeyboardPrefs.cMenu = c.bg
                    KeyboardPrefs.theme = "custom"; save()
                }
            }
            PButton(tr("Copy a theme from a screenshot", "Ekran görüntüsünden tema kopyala"), compact = true, modifier = Modifier.padding(top = 8.dp)) { runCatching { pickShot.launch(arrayOf("image/*")) } }
            if (KeyboardPrefs.theme == "custom") {
                ColorEditor(tr("Background", "Arka plan"), KeyboardPrefs.cBg) { KeyboardPrefs.cBg = it; save() }
                ColorEditor(tr("Keys", "Tuşlar"), KeyboardPrefs.cKey) { KeyboardPrefs.cKey = it; save() }
                ColorEditor(tr("Special keys", "Özel tuşlar"), KeyboardPrefs.cSpecial) { KeyboardPrefs.cSpecial = it; save() }
                ColorEditor(tr("Letters", "Harfler"), KeyboardPrefs.cText) { KeyboardPrefs.cText = it; save() }
                ColorEditor(tr("Accent", "Vurgu"), KeyboardPrefs.cAccent) { KeyboardPrefs.cAccent = it; save() }
                ColorEditor(tr("Toolbar menu", "Araç çubuğu menüsü"), KeyboardPrefs.cMenu) { KeyboardPrefs.cMenu = it; save() }
                KbSlide("Corners", "Köşeler", "${KeyboardPrefs.cRadius}") { PSlider(KeyboardPrefs.cRadius / 24f, { KeyboardPrefs.cRadius = (it * 24).roundToInt() }, 0f..1f, onDone = { save() }) }
            }
            Spacer(Modifier.height(8.dp))
            PButton(tr("Reset theme", "Temayı sıfırla"), compact = true) { KeyboardPrefs.resetTheme(ctx) }
        }

        // languages and keys
        KbSection("language", tr("Languages", "Diller")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KeyboardLayouts.all.forEach { l ->
                    PChip(KeyboardPrefs.langList().first() == l.code, l.name) {
                        // the chosen layout is the one that shows; the other language still helps with corrections
                        val other = KeyboardLayouts.all.first { it.code != l.code }.code
                        KeyboardPrefs.langs = "${l.code},$other"; st.lang = l.code; save()
                        scope.launch { withContext(Dispatchers.IO) { KeyboardLayouts.all.forEach { x -> if (!KeyboardDictionary.hasList(ctx, x.code)) KeyboardDictionary.download(ctx, x.code) } }; rev++ }
                    }
                }
            }
            Text(tr("The chosen language shows its keys; both languages correct and suggest together. A language without a word list downloads one.", "Seçili dilin tuşları görünür; iki dil birlikte düzeltir ve öneri verir. Sözlüğü olmayan dil kendi sözlüğünü indirir."), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            // the spell dictionaries, downloaded like Termux's hunspell packages: a word they hold is never "corrected"
            Text(tr("Spell dictionaries", "Yazım sözlükleri"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp))
            Text(tr("Hunspell word lists (Turkish: Harun Reşit Zafer, MIT; English: SCOWL). Words they hold, with their endings, are known and left as typed.", "Hunspell kelime listeleri (Türkçe: Harun Reşit Zafer, MIT; İngilizce: SCOWL). İçlerindeki kelimeler, ekleriyle birlikte, bilinir ve yazıldığı gibi kalır."), color = T.sub, fontSize = 12.sp)
            KeyboardLayouts.all.forEach { l ->
                var busy by remember(l.code) { mutableStateOf(false) }
                val have = remember(rev, busy) { KeyboardDictionary.hasSpell(ctx, l.code) }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(l.name + "  " + when { busy -> tr("downloading …", "indiriliyor …"); have -> KeyboardDictionary.spellCount(l.code).takeIf { it > 0 }?.let { tr("$it words", "$it kelime") } ?: tr("downloaded", "indirildi"); else -> tr("not downloaded", "indirilmedi") },
                        color = T.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    if (!busy) PButton(if (have) tr("Update", "Güncelle") else tr("Download", "İndir"), compact = true) {
                        busy = true
                        scope.launch {
                            val n = withContext(Dispatchers.IO) { KeyboardDictionary.downloadSpell(ctx, l.code) }
                            busy = false; rev++
                            android.widget.Toast.makeText(ctx, if (n > 0) tr("$n words ready", "$n kelime hazır") else tr("Could not download; check the connection", "İndirilemedi; bağlantıyı kontrol edin"), android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                    if (have && !busy) PButton(tr("Remove", "Kaldır"), compact = true) { KeyboardDictionary.removeSpell(ctx, l.code); rev++ }
                }
            }
            LayoutsBlock(save)
            Switch(tr("Number row", "Sayı satırı"), "", KeyboardPrefs.numberRow) { KeyboardPrefs.numberRow = it; save() }
            Switch(tr("Key bar", "Tuş çubuğu"), tr("Fn (F1 to F12), Shift, arrows, Home, End, Page up and down, Esc, Tab, select all, copy, paste", "Fn (F1-F12), Shift, oklar, Home, End, Page up ve down, Esc, Tab, tümünü seç, kopyala, yapıştır"), KeyboardPrefs.arrows) { KeyboardPrefs.arrows = it; save() }
            Text(tr("Key beside ?123", "?123 yanındaki tuş"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("menu" to tr("Menu (⋮)", "Menü (⋮)"), "emoji" to "Emoji", "none" to tr("None", "Yok")).forEach { (k, n) -> PChip(KeyboardPrefs.bottomKey == k, n) { KeyboardPrefs.bottomKey = k; save() } }
            }
            // what a long press on the comma, the period and that key does; the key shows a small icon of it
            listOf(
                Triple(tr("Long press on the comma", "Virgüle uzun basınca"), { KeyboardPrefs.commaHold }, { v: String -> KeyboardPrefs.commaHold = v }),
                Triple(tr("Long press on the period", "Noktaya uzun basınca"), { KeyboardPrefs.periodHold }, { v: String -> KeyboardPrefs.periodHold = v }),
                Triple(tr("Long press on the key beside ?123", "?123 yanındaki tuşa uzun basınca"), { KeyboardPrefs.bottomHold }, { v: String -> KeyboardPrefs.bottomHold = v }),
            ).forEach { (label, get, set) ->
                Text(label, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExtraKeys.hold.forEach { (k, n) -> PChip(get() == k, if (k == "none") tr("None", "Yok") else n) { set(k); save() } }
                }
                // a small key with what its long press does: the action's icon and its name, both change with the choice
                val chosen = get()
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(T.text.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                        Text(label.substringAfter(" ").substringBefore(" ").take(3), color = T.text, fontSize = 13.sp)
                    }
                    if (chosen != "none") Icon(com.umutk.pulse.extras.keyboard.toolIcon(keyboardThemeNow(), chosen), null, tint = T.text, modifier = Modifier.size(20.dp))
                    Text(ExtraKeys.hold.firstOrNull { it.first == chosen }?.second ?: tr("None", "Yok"), color = T.text, fontSize = 13.sp)
                }
            }
            Text(tr("Split keyboard", "Bölünmüş klavye"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to tr("Together", "Bitişik"), true to tr("Split", "Bölünmüş")).forEach { (split, label) ->
                    LayoutPreviewTile(label, KeyboardPrefs.split == split, "qwerty", split = split, th = KeyboardThemes.of(KeyboardPrefs.theme, dark)) {
                        KeyboardPrefs.split = split
                        save()
                    }
                }
            }
            if (KeyboardPrefs.split) {
                KbSlide("Gap", "Boşluk", "${KeyboardPrefs.splitGap / 10f}") { PSlider((KeyboardPrefs.splitGap - 5) / 45f, { KeyboardPrefs.splitGap = 5 + (it * 45).roundToInt() }, 0f..1f, onDone = { save() }) }
            }
            Switch(tr("Direction keys", "Yön tuşları"), tr("Nine big keys: drag a key towards a character to type it", "Dokunun veya bir karaktere doğru kaydırın: dokuz büyük tuş"), KeyboardPrefs.dirLayout) { KeyboardPrefs.dirLayout = it; save() }
            Switch(tr("Extra button", "Ek tuş"), tr("A compact bottom row with a Shift key at the left", "Solda Shift tuşu olan, daha sıkışık alt satır"), KeyboardPrefs.bottomShift) { KeyboardPrefs.bottomShift = it; save() }
            // the accessibility keyboard: over any app, switched on here; turning it on sends the phone to its accessibility settings when Pulse is not on there yet
            val accCtx = LocalContext.current
            var accOn by remember { mutableStateOf(AccessKeyboard.on(accCtx)) }
            Switch(tr("Keyboard anywhere", "Her yerde klavye"), tr("Opens above any app, even without a text box; keeps typed text available to copy. Enable Pulse's Accessibility service when asked.", "Yazı kutusu olmasa da tüm uygulamaların üzerinde açılır; yazılan metni kopyalamak için saklar. Sorulduğunda Pulse Erişilebilirlik hizmetini etkinleştir."), accOn) {
                accOn = it
                AccessKeyboard.setOn(accCtx, it)
                if (it && !AccessKeyboard.serviceEnabled(accCtx)) com.umutk.pulse.features.A11yRepair.enableOrOpen(accCtx, "com.umutk.pulse.extras.keyboard.AccessKeyboardService")
            }
            var keepAccessButton by remember { mutableStateOf(AccessKeyboard.keepButtonVisible(accCtx)) }
            Switch(tr("Keep floating keyboard button visible", "Yüzen klavye düğmesini göster"), tr("Off by default; when on, the small button stays after closing the keyboard.", "Varsayılan olarak kapalıdır; açılırsa klavyeyi kapattıktan sonra küçük düğme kalır."), keepAccessButton) {
                keepAccessButton = it
                AccessKeyboard.setKeepButtonVisible(accCtx, it)
                AccessKeyboard.clearButtonSuppression(accCtx)
                AccessKeyboardService.instance?.refreshBubbleVisibility()
            }
            var keysApp by remember { mutableStateOf(AccessKeyboard.keysToApp(accCtx)) }
            Switch(tr("Keys to the app in front", "Tuşlar öndeki uygulamaya"), tr("With no text box, the floating keys press real keys (games, remote desktop). Needs Shizuku or root.", "Yazı kutusu yokken yüzen tuşlar gerçek tuşa basar (oyunlar, uzak masaüstü). Shizuku veya root gerekir."), keysApp) {
                keysApp = it; AccessKeyboard.setKeysToApp(accCtx, it)
            }
            Switch(tr("Large key text", "Büyük tuş yazısı"), "", KeyboardPrefs.largeText) { KeyboardPrefs.largeText = it; save() }
            Switch(tr("Key pop-ups", "Tuş balonları"), "", KeyboardPrefs.keyPopups) { KeyboardPrefs.keyPopups = it; save() }
            Switch(tr("Long-press symbols", "Uzun basınca semboller"), tr("Accents and digits", "Aksanlar ve rakamlar"), KeyboardPrefs.longPressSymbols) { KeyboardPrefs.longPressSymbols = it; save() }
            var holdKey by remember { mutableStateOf("") }
            var holdText by remember { mutableStateOf("") }
            var holdNote by remember { mutableStateOf("") }
            Text(tr("Custom long-press shortcuts", "Özel basılı tutma kısayolları"), color = T.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
            Text(tr("Hold Q to type @ by default. Add another letter and its shortcut here.", "Q tuşunu basılı tutunca varsayılan olarak @ yazılır. Buradan başka bir harf ve kısayol ekle."),
                color = T.sub, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PField(holdKey, { holdKey = it.filter(Char::isLetter).take(1).lowercase() }, tr("Key", "Tuş"), Modifier.weight(1f))
                PField(holdText, { holdText = it.filterNot { c -> c == '\n' || c == '\t' }.take(12); holdNote = "" }, tr("Text", "Metin"), Modifier.weight(2f))
            }
            if (holdNote.isNotEmpty()) Text(holdNote, color = T.sub, fontSize = 12.sp)
            PButton(tr("Add shortcut", "Kısayol ekle"), compact = true, modifier = Modifier.padding(top = 6.dp)) {
                val key = holdKey.lowercase()
                val value = holdText.trim()
                if (key.length != 1 || value.isEmpty()) {
                    holdNote = tr("Enter one letter and a shortcut.", "Bir harf ve kısayol gir.")
                } else {
                    KeyboardPrefs.keyHoldShortcuts = KeyboardPrefs.keyHoldShortcuts + (key to value)
                    save()
                    holdKey = ""; holdText = ""; holdNote = ""
                }
            }
            KeyboardPrefs.keyHoldShortcuts.toSortedMap().forEach { (key, value) ->
                Row(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(10.dp)).background(T.panel).padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(key.uppercase(), color = T.text, fontSize = 14.sp)
                    Text(value, color = T.sub, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1)
                    Box(Modifier.clickable { KeyboardPrefs.keyHoldShortcuts = KeyboardPrefs.keyHoldShortcuts - key; save() }.padding(6.dp), contentAlignment = Alignment.Center) {
                        PIcon("close", T.sub, 16.dp)
                    }
                }
            }
            Switch(tr("Language on the space key", "Boşluk tuşunda dil adı"), "", KeyboardPrefs.spaceLabel) { KeyboardPrefs.spaceLabel = it; save() }
        }

        // swipes, extra keys and the toolbar
        KbSection("numpad", tr("Number pad", "Sayı paneli")) {
            Switch(tr("Clipboard, quick auth and passwords on 1 2 3", "1 2 3 tuşlarında pano, hızlı doğrulama ve şifreler"), "", KeyboardPrefs.numPadTools) { KeyboardPrefs.numPadTools = it; save() }
            Title(tr("Bottom right key", "Sağ alt tuş"))
            val opts = listOf("enter", "=", ",", "/", "%", "-", "*")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                opts.forEach { o ->
                    val on = KeyboardPrefs.numEnter == o
                    Box(Modifier.size(56.dp, 48.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (on) T.accent else T.sub.copy(alpha = .12f))
                        .clickable { KeyboardPrefs.numEnter = o; save() },
                        contentAlignment = Alignment.Center) {
                        Text(if (o == "enter") "↵" else o, color = if (on) T.bg else T.text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // the preview: the bottom row of the number pad as it will look
            Title(tr("Preview", "Önizleme"))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("*", "#", KeyboardPrefs.numEnter).forEach { k ->
                    Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(10.dp)).background(T.sub.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
                        Text(if (k == "enter") "↵" else k, color = T.text, fontSize = 18.sp)
                    }
                }
            }
        }
        KbSection("keyboard", tr("Shortcuts", "Kısayollar")) {
            Text(tr("Type a short name to offer its saved text. Names cannot contain spaces.", "Kaydedilen metni önermek için kısa adını yaz. Adlarda boşluk olmaz."), color = T.sub, fontSize = 12.sp)
            PField(shortcutName, { shortcutName = it.filterNot { c -> c.isWhitespace() } }, tr("Shortcut name", "Kısayol adı"), Modifier.fillMaxWidth().padding(top = 8.dp))
            PField(shortcutText, { shortcutText = it }, tr("Text to insert", "Eklenecek metin"), Modifier.fillMaxWidth().padding(top = 6.dp))
            Text(tr("Use {date}, {time}, or {clip} for the current date, time, or copied text.", "{date}, {time} veya {clip} kullanarak tarihi, saati ya da kopyalanan metni ekle."), color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
            PButton(tr("Save shortcut", "Kısayolu kaydet"), compact = true, modifier = Modifier.padding(top = 8.dp)) {
                val name = shortcutName.trim().lowercase(KeyboardLayouts.lang(KeyboardPrefs.langList().first()).locale)
                if (name.isNotEmpty() && shortcutText.isNotEmpty()) {
                    KeyShortcuts.put(ctx, name, shortcutText)
                    shortcutEntries = KeyShortcuts.all(ctx)
                    shortcutName = ""; shortcutText = ""
                }
            }
            shortcutEntries.toSortedMap().forEach { (name, value) ->
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp)).background(T.panel).clickable { shortcutName = name; shortcutText = value }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(value, color = T.sub, fontSize = 12.sp, maxLines = 2)
                    }
                    Text(tr("Delete", "Sil"), color = T.sub, fontSize = 12.sp, modifier = Modifier.clickable {
                        KeyShortcuts.remove(ctx, name)
                        shortcutEntries = KeyShortcuts.all(ctx)
                        if (shortcutName == name) { shortcutName = ""; shortcutText = "" }
                    }.padding(8.dp))
                }
            }
        }

        KbSection("gesture", tr("Swipe typing", "Kaydırarak yazma")) {
            Switch(tr("Swipe typing", "Kaydırarak yazma"), tr("Slide over the letters to type a whole word", "Bir kelimeyi yazmak için harflerin üzerinden kaydır"), KeyboardPrefs.glide) { KeyboardPrefs.glide = it; save() }
            GlideTypingGuide()
            Text(tr("Keep your finger on the keyboard and glide from letter to letter; lift it when the word is complete.", "Parmağını klavyede tutup harften harfe kaydır; kelime bitince kaldır."),
                color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
        }

        KbSection("touch", tr("Swipe shortcuts", "Kaydırma kısayolları")) {
            Switch(tr("Flick up for the symbol", "Yukarı kaydırınca sembol"), tr("A short flick up on a key types its first long-press character", "Tuşu kısaca yukarı kaydırmak uzun basış karakterini yazar"), KeyboardPrefs.flick) { KeyboardPrefs.flick = it; save() }
            Switch(tr("Corner swipes", "Köşe kaydırmaları"), tr("Swipe a letter toward a corner for the symbol or key written there (Esc, Tab, Copy ...). Turns swipe typing off", "Harfi köşesine kaydırınca orada yazan sembol ya da tuş çalışır (Esc, Tab, Kopyala ...). Kaydırarak yazmayı kapatır"), KeyboardPrefs.corners) { KeyboardPrefs.corners = it; save() }
            if (KeyboardPrefs.corners) Switch(tr("Symbols on the corners", "Köşelerde semboller"), tr("The small labels around each letter", "Her harfin çevresindeki küçük yazılar"), KeyboardPrefs.cornerHints) { KeyboardPrefs.cornerHints = it; save() }
            Text(tr("Assign your own result to a key and swipe direction. Use @copy, @paste, or another key action for commands.", "Bir tuş ve kaydırma yönü için kendi sonucunu ata. Komutlar için @copy, @paste veya başka bir tuş işlemi kullan."), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            // the keyboard itself to pick the key: a tap opens that key big, with its eight directions around it (what each one gives now)
            val rowsK = listOf("1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm")
            Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(T.sub.copy(alpha = .08f)).padding(4.dp)) {
                rowsK.forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = ((10 - row.length) * 8).dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        row.forEach { ch ->
                            val on = cornerKeyText == ch.toString()
                            val has = KeyCorners.of(ch.toString())?.slots?.isNotEmpty() == true
                            Box(Modifier.weight(1f).padding(vertical = 2.dp).height(34.dp).clip(RoundedCornerShape(6.dp))
                                .background(if (on) T.accent else T.panel).clickable { cornerKeyText = ch.toString(); cornerNote = "" }, contentAlignment = Alignment.Center) {
                                Text(ch.toString(), color = if (on) T.bg else T.text, fontSize = 15.sp)
                                // a dot: the key has corner swipes
                                if (has) Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(4.dp).clip(RoundedCornerShape(2.dp)).background(if (on) T.bg else T.accent))
                            }
                        }
                    }
                }
            }
            if (cornerKeyText.length == 1) {
                val cc = KeyCorners.of(cornerKeyText)
                val grid = listOf(listOf("nw", "n", "ne"), listOf("w", "", "e"), listOf("sw", "s", "se"))
                fun now(d: String) = when (d) { "nw" -> cc?.nw; "n" -> cc?.n; "ne" -> cc?.ne; "w" -> cc?.w; "e" -> cc?.e; "sw" -> cc?.sw; "s" -> cc?.s; "se" -> cc?.se; else -> null }.orEmpty()
                val arrow = mapOf("nw" to 45f, "n" to 90f, "ne" to 135f, "w" to 0f, "e" to 180f, "sw" to 315f, "s" to 270f, "se" to 225f)
                // the key, big: its letter in the middle, the eight directions around it
                Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                    Column(Modifier.size(216.dp).clip(RoundedCornerShape(22.dp)).background(T.panel).border(1.dp, T.sub.copy(alpha = .25f), RoundedCornerShape(22.dp)).padding(6.dp)) {
                        grid.forEach { r ->
                            Row(Modifier.weight(1f)) {
                                r.forEach { d ->
                                    Box(Modifier.weight(1f).fillMaxHeight().padding(3.dp).clip(RoundedCornerShape(12.dp))
                                        .then(if (d.isEmpty()) Modifier else Modifier.background(if (cornerDirection == d) T.accent else T.sub.copy(alpha = .10f)).clickable { cornerDirection = d; cornerValue = now(d); cornerNote = "" }),
                                        contentAlignment = Alignment.Center) {
                                        if (d.isEmpty()) Text(cornerKeyText, color = T.text, fontSize = 34.sp, fontWeight = FontWeight.Medium)
                                        else {
                                            val v = now(d); val sel = cornerDirection == d
                                            if (v.isNotEmpty()) Text(KeyCorners.show(v), color = if (sel) T.bg else T.text, fontSize = if (KeyCorners.show(v).length > 2) 11.sp else 16.sp, maxLines = 1)
                                            else PIcon("back", (if (sel) T.bg else T.sub).copy(alpha = .6f), 14.dp, Modifier.graphicsLayer(rotationZ = arrow[d] ?: 0f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                PField(cornerValue, { cornerValue = it; cornerNote = "" }, tr("Text or @action", "Metin veya @işlem"), Modifier.fillMaxWidth().padding(top = 8.dp))
            }
            if (cornerNote.isNotEmpty()) Text(cornerNote, color = T.sub, fontSize = 12.sp)
            PButton(tr("Add swipe shortcut", "Kaydırma kısayolu ekle"), compact = true, modifier = Modifier.padding(top = 6.dp)) {
                val value = cornerValue.trim()
                val action = value.removePrefix("@")
                val validKey = cornerKeyText.length == 1 && cornerKeyText[0].isLetterOrDigit()
                val validValue = value.isNotEmpty() && (!value.startsWith("@") || ExtraKeys.all.any { it.id == action })
                if (!validKey || !validValue) {
                    cornerNote = tr("Enter one letter or number and valid text or an @action.", "Bir harf veya rakam ile geçerli metin ya da @işlem gir.")
                } else {
                    KeyboardPrefs.cornerShortcuts = KeyboardPrefs.cornerShortcuts + ("${cornerKeyText}:$cornerDirection" to value)
                    if (cornerKeyText[0].isLetter()) KeyboardPrefs.corners = true
                    save()
                    cornerValue = ""
                    cornerNote = ""
                }
            }
            KeyboardPrefs.cornerShortcuts.toSortedMap().forEach { (id, value) ->
                val key = id.substringBefore(':')
                val direction = id.substringAfter(':')
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp)).background(T.panel).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$key ${direction.uppercase()}", color = T.text, fontSize = 14.sp)
                    Text(value, color = T.sub, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1)
                    Box(Modifier.clickable {
                        KeyboardPrefs.cornerShortcuts = KeyboardPrefs.cornerShortcuts - id
                        save()
                    }.padding(6.dp), contentAlignment = Alignment.Center) { PIcon("close", T.sub, 16.dp) }
                }
            }
            Switch(tr("Shift + key", "Shift + tuş"), tr("Hold Shift with one finger and tap a key with another: its extra character is typed (/ @ ...)", "Bir parmağınla Shift'i basılı tut, diğeriyle bir tuşa dokun: tuşun ek karakteri yazılır (/ @ ...)"), KeyboardPrefs.holdShiftSymbols) { KeyboardPrefs.holdShiftSymbols = it; save() }
            Switch(tr("Circle and round trip", "Daire ve gidiş-dönüş"), tr("A circle on a letter types its capital, out and back types its accent. Turns swipe typing off", "Harfte daire büyük harfini, gidip dönmek aksanlısını yazar. Kaydırarak yazmayı kapatır"), KeyboardPrefs.circleGestures) { KeyboardPrefs.circleGestures = it; save() }
            Title(tr("Number-key swipe shortcuts", "Sayı tuşu kaydırma kısayolları"))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KeyCorners.NUM_PRESETS.forEach { pr ->
                    val on = KeyboardPrefs.numCorners == pr
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) T.accent else T.sub.copy(alpha = .12f)).clickable { KeyboardPrefs.numCorners = pr; save() }.padding(horizontal = 14.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(when (pr) { "phone" -> tr("Old phone letters", "Eski telefon harfleri"); "edit" -> tr("Edit functions", "Düzenleme işlevleri"); "symbols" -> tr("Symbols", "Semboller"); "math" -> tr("Maths", "Matematik"); else -> tr("Off", "Kapalı") }, color = if (on) T.bg else T.text, fontSize = 14.sp)
                    }
                }
            }
        }

        KbSection("keyboard", tr("Keys and rows", "Tuşlar ve satırlar")) {
            // the layout kind: letters as on a computer or a phone, an old phone keypad, or the PC one with Esc, Ctrl, arrows and F keys
            Text(tr("Layout type", "Düzen türü"), color = T.sub, fontSize = 12.sp)
            val kind = if (KeyboardPrefs.ringPad) "ring" else if (KeyboardPrefs.multiTap) "phone" else if (KeyboardPrefs.arrows) "pc" else "qwerty"
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple("qwerty", "QWERTY", kind == "qwerty"),
                    Triple("phone", tr("Phone (T9)", "Telefon (T9)"), kind == "phone"),
                    Triple("ring", tr("Ring keypad", "Halka tuşlar"), kind == "ring"),
                    Triple("pc", "PC", kind == "pc"),
                    Triple("gamepad", tr("Gamepad", "Gamepad"), false),
                ).forEach { (k, label, selected) ->
                    LayoutPreviewTile(label, selected, k, th = KeyboardThemes.of(KeyboardPrefs.theme, dark), onClick = {
                        if (k == "gamepad") { st.panel = "gamepad"; showKb = true }
                        else {
                            KeyboardPrefs.multiTap = k == "phone"; KeyboardPrefs.ringPad = k == "ring"; KeyboardPrefs.arrows = k == "pc"
                            if (k == "pc") KeyboardPrefs.proRow = true
                            save()
                        }
                    })
                }
            }
            Switch(tr("Files in the bar", "Çubukta dosyalar"), tr("Five letters of a file's name offer that file at the right of the bar", "Bir dosya adının beş harfi yazılınca o dosya çubuğun sağında önerilir"), KeyboardPrefs.fileSuggest) { KeyboardPrefs.fileSuggest = it; save() }
            Switch(tr("Phone keypad (multi-tap)", "Telefon tuş takımı (çoklu basış)"), tr("Letters on nine digit keys, as on an old phone", "Harfler dokuz rakam tuşunda, eski telefonlardaki gibi"), KeyboardPrefs.multiTap) { KeyboardPrefs.multiTap = it; if (it) KeyboardPrefs.ringPad = false; save() }
            if (KeyboardPrefs.ringPad) Switch(tr("Extra key row with the ring keypad", "Halka tuşlarda ek tuş satırı"), tr("Esc, Ctrl, Tab, Alt …", "Esc, Ctrl, Tab, Alt …"), KeyboardPrefs.ringExtra) { KeyboardPrefs.ringExtra = it; save() }
            Switch(tr("Animations", "Animasyonlar"), "", KeyboardPrefs.anim) { KeyboardPrefs.anim = it; save() }
            Switch(tr("Smooth mode", "Akıcı mod"), tr("No animations, effects, RGB light or neural weighing", "Animasyon, efekt, RGB ışık ve sinirsel tartım yok"), KeyboardPrefs.smooth) { KeyboardPrefs.smooth = it; save() }
            Switch(tr("Reduce effects while video plays", "Video oynarken efektleri azalt"), tr("Automatically quiets keyboard effects while video playback is active", "Video oynatılırken klavye efektlerini otomatik azaltır"), KeyboardPrefs.autoSmoothVideo) { KeyboardPrefs.autoSmoothVideo = it; save() }
            // (the Samsung look has its own switch, off until it is asked for)
            if (KeyboardPrefs.theme == "samsung") Switch(tr("Extra key row (Samsung look)", "Ek tuş satırı (Samsung görünümü)"), tr("Esc, Tab, Ctrl, Alt, Win, arrows", "Esc, Tab, Ctrl, Alt, Win, oklar"), KeyboardPrefs.samProRow) { KeyboardPrefs.samProRow = it; save() }
            Switch(tr("Extra key row", "Ek tuş satırı"), tr("Esc, Tab, Ctrl, Alt, Win, arrows, F-keys", "Esc, Tab, Ctrl, Alt, Win, oklar, F tuşları"), KeyboardPrefs.proRow) { KeyboardPrefs.proRow = it; save() }
            // Termux's two rows in one press: ESC / - HOME ↑ END PGUP over TAB CTRL ALT ← ↓ → PGDN, above the keys as Termux has them
            PButton(tr("Termux keys (two rows)", "Termux tuşları (iki satır)"), compact = true, modifier = Modifier.padding(vertical = 4.dp)) {
                KeyboardPrefs.proRow = true; KeyboardPrefs.proRow2 = true; KeyboardPrefs.proBottom = false; KeyboardPrefs.proIcons = false
                KeyboardPrefs.proKeys = ExtraKeys.TERMUX_1; KeyboardPrefs.proKeys2 = ExtraKeys.TERMUX_2; save()
            }
            if (KeyboardPrefs.proRow) {
                Switch(tr("Under the space row", "Boşluk satırının altında"), "", KeyboardPrefs.proBottom) { KeyboardPrefs.proBottom = it; save() }
                Switch(tr("Icons on the keys", "Tuşlarda ikon"), "", KeyboardPrefs.proIcons) { KeyboardPrefs.proIcons = it; save() }
                ItemPicker(ExtraKeys.all.map { it.id to it.label }, KeyboardPrefs.proKeys) { KeyboardPrefs.proKeys = it; save() }
                Switch(tr("Second extra row", "İkinci ek satır"), tr("Fn, Home, End, Page keys, editing keys", "Fn, Home, End, Page tuşları, düzenleme tuşları"), KeyboardPrefs.proRow2) { KeyboardPrefs.proRow2 = it; save() }
                if (KeyboardPrefs.proRow2) ItemPicker(ExtraKeys.all.map { it.id to it.label }, KeyboardPrefs.proKeys2) { KeyboardPrefs.proKeys2 = it; save() }
            }
            Switch(tr("Tool keys row", "Araç tuşları satırı"), tr("Select all, copy, undo, redo …", "Tümünü seç, kopyala, geri al, yinele …"), KeyboardPrefs.editRow) { KeyboardPrefs.editRow = it; save() }
            if (KeyboardPrefs.editRow) {
                Switch(tr("Above the keys", "Tuşların üstünde"), "", KeyboardPrefs.editAt == "top") { KeyboardPrefs.editAt = if (it) "top" else "bottom"; save() }
                ItemPicker(ExtraKeys.toolbar, KeyboardPrefs.editKeys, previewIcons = true) { KeyboardPrefs.editKeys = it; save() }
            }
            Text(tr("Toolbar", "Araç çubuğu"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            ItemPicker(ExtraKeys.toolbar, KeyboardPrefs.toolbarItems) { KeyboardPrefs.toolbarItems = it; KeyboardPrefs.menuItems = KeyboardPrefs.menuItems.split(',').filter { id -> id !in it.split(',') }.joinToString(","); save() }
            Text(tr("Menu (the three dots)", "Menü (üç nokta)"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            ItemPicker(ExtraKeys.menu, KeyboardPrefs.menuItems, previewIcons = true) { KeyboardPrefs.menuItems = it; KeyboardPrefs.toolbarItems = KeyboardPrefs.toolbarItems.split(',').filter { id -> id !in it.split(',') }.joinToString(","); save() }
        }

        // turned sideways: the keyboard's own height and rows there, with both keyboards drawn as they will look
        KbSection("rotate", tr("Landscape", "Yatay")) {
            OrientPreview(false, dark)
            Spacer(Modifier.height(8.dp))
            OrientPreview(true, dark)
            KbSlide("Height", "Yükseklik", "${KeyboardPrefs.landHeightPct}%") { PSlider((KeyboardPrefs.landHeightPct - 70) / 180f, { KeyboardPrefs.landHeightPct = 70 + (it * 180).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Suggestion bar", "Öneri çubuğu", "${KeyboardPrefs.landBarPct}%") { PSlider((KeyboardPrefs.landBarPct - 60) / 100f, { KeyboardPrefs.landBarPct = 60 + (it * 100).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Bottom space", "Alt boşluk", "${KeyboardPrefs.landBottomPad} dp") { PSlider(KeyboardPrefs.landBottomPad / 60f, { KeyboardPrefs.landBottomPad = (it * 60).roundToInt() }, 0f..1f, onDone = { save() }) }
            Switch(tr("Ctrl and Alt beside the middle row", "Orta satırın yanında Ctrl ve Alt"), "", KeyboardPrefs.landMods) { KeyboardPrefs.landMods = it; save() }
            Switch(tr("Extra key row", "Ek tuş satırı"), tr("Esc, Tab, Ctrl, Alt, Win, arrows, F-keys", "Esc, Tab, Ctrl, Alt, Win, oklar, F tuşları"), KeyboardPrefs.landProRow) { KeyboardPrefs.landProRow = it; save() }
            Switch(tr("Number row", "Sayı satırı"), "", KeyboardPrefs.landNumberRow) { KeyboardPrefs.landNumberRow = it; save() }
            // a tablet's wide keyboard: a tool at each side of the keys
            if (androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= 600) {
                val sides = listOf("notes" to tr("Notes and drawing", "Not ve çizim"), "calc" to tr("Calculator", "Hesap makinesi"), "numpad" to tr("Number pad", "Sayı tuşları"), "tools" to tr("Toolkit (dice, coin, counter)", "Araç kutusu (zar, yazı tura, sayaç)"), "none" to tr("None", "Yok"))
                SideToolRow(tr("Left side", "Sol taraf"), sides, KeyboardPrefs.sideLeft) { KeyboardPrefs.sideLeft = it; save() }
                SideToolRow(tr("Right side", "Sağ taraf"), sides, KeyboardPrefs.sideRight) { KeyboardPrefs.sideRight = it; save() }
                // how the wide keyboard looks with the sides chosen
                SidePreview(KeyboardPrefs.sideLeft, KeyboardPrefs.sideRight, sides)
            }
        }

        // size
        KbSection("sizes", tr("Size", "Boyut")) {
            KbSlide("Height", "Yükseklik", "${KeyboardPrefs.heightPct}%") { PSlider((KeyboardPrefs.heightPct - 70) / 180f, { KeyboardPrefs.heightPct = 70 + (it * 180).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Suggestion bar", "Öneri çubuğu", "${KeyboardPrefs.barPct}%") { PSlider((KeyboardPrefs.barPct - 60) / 100f, { KeyboardPrefs.barPct = 60 + (it * 100).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Bottom space", "Alt boşluk", "${KeyboardPrefs.bottomPad} dp") { PSlider(KeyboardPrefs.bottomPad / 60f, { KeyboardPrefs.bottomPad = (it * 60).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Gamepad size", "Gamepad boyutu", "${KeyboardPrefs.padScale}%") { PSlider((KeyboardPrefs.padScale - 60) / 90f, { KeyboardPrefs.padScale = 60 + (it * 90).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Gamepad dead zone", "Gamepad ölü bölge", "${KeyboardPrefs.padDead}%") { PSlider((KeyboardPrefs.padDead - 5) / 45f, { KeyboardPrefs.padDead = 5 + (it * 45).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Gamepad sticks height", "Gamepad joystick yüksekliği", "${KeyboardPrefs.padLift}") { PSlider(KeyboardPrefs.padLift / 40f, { KeyboardPrefs.padLift = (it * 40).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Side space, portrait", "Yan boşluk, dikey", "${KeyboardPrefs.sidePad} dp") { PSlider(KeyboardPrefs.sidePad / 400f, { KeyboardPrefs.sidePad = (it * 400).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Side space, landscape", "Yan boşluk, yatay", "${KeyboardPrefs.landSidePad} dp") { PSlider(KeyboardPrefs.landSidePad / 200f, { KeyboardPrefs.landSidePad = (it * 200).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Camera cut-out room, landscape", "Kamera çentiği payı, yatay", "${KeyboardPrefs.landCutPct}%") { PSlider(KeyboardPrefs.landCutPct / 100f, { KeyboardPrefs.landCutPct = (it * 100).roundToInt() }, 0f..1f, onDone = { save() }) }
            Switch(tr("Compact layout", "Derli toplu düzen"), tr("Keys close together, the keyboard narrower and in the middle, like a tablet's own keyboard", "Tuşlar bitişik, klavye daha dar ve ortada (tabletin kendi klavyesi gibi)"), KeyboardPrefs.compact) { KeyboardPrefs.compact = it; save() }
            if (KeyboardPrefs.compact) {
                KbSlide("Keyboard width", "Klavye genişliği", "${KeyboardPrefs.compactPct}%") { PSlider((KeyboardPrefs.compactPct - 40) / 60f, { KeyboardPrefs.compactPct = 40 + (it * 60).roundToInt() }, 0f..1f, onDone = { save() }) }
            }
            Switch(tr("Emoji page uses the full width", "Emoji sayfası tüm genişliği kullanır"), tr("The side space only narrows the keys; the emoji page, the symbols and text art fill the screen", "Yan boşluk yalnızca tuşları daraltır; emoji, sembol ve metin sanatı sayfası ekranı doldurur"), KeyboardPrefs.emojiFull) { KeyboardPrefs.emojiFull = it; save() }
            Switch(tr("Keys on the left, emoji on the right", "Tuşlar solda, emoji sağda"), tr("On a wide screen the emoji page and the keys sit side by side: off puts the emoji on the left, on puts them on the right", "Geniş ekranda emoji sayfası ve tuşlar yan yana durur: kapalıyken emoji solda, açıkken sağda olur"), KeyboardPrefs.emojiRight) { KeyboardPrefs.emojiRight = it; save() }
            KbSlide("Space between keys", "Tuşlar arası boşluk", "${KeyboardPrefs.keyGap} dp") { PSlider(KeyboardPrefs.keyGap / 8f, { KeyboardPrefs.keyGap = (it * 8).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("?123 key narrower", "?123 tuşu daha dar", "${KeyboardPrefs.modeShrink}%") { PSlider(KeyboardPrefs.modeShrink / 40f, { KeyboardPrefs.modeShrink = (it * 40).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Comma key narrower", "Virgül tuşu daha dar", "${KeyboardPrefs.commaShrink}%") { PSlider(KeyboardPrefs.commaShrink / 40f, { KeyboardPrefs.commaShrink = (it * 40).roundToInt() }, 0f..1f, onDone = { save() }) }
            Text(tr("The space bar gets the room these keys leave.", "Space tuşu bu tuşların bıraktığı yeri alır."), color = T.sub, fontSize = 11.sp)
            Text(tr("One-handed layout", "Tek elle kullanım"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "off" to tr("Full width", "Tam genişlik"),
                    "left" to tr("Left hand", "Sol el"),
                    "right" to tr("Right hand", "Sağ el"),
                ).forEach { (hand, label) ->
                    LayoutPreviewTile(
                        label, KeyboardPrefs.oneHand == hand, "qwerty", oneHand = hand,
                        th = KeyboardThemes.of(KeyboardPrefs.theme, dark),
                    ) { KeyboardPrefs.oneHand = hand; save() }
                }
            }
        }

        // typing
        KbSection("edit", tr("Typing", "Yazım")) {
            Switch(tr("Quick auth in the top bar", "Hızlı kimlik üst çubukta"), tr("Off: it sits in the ⋮ menu", "Kapalı: ⋮ menüsünde durur"), "auth" in KeyboardPrefs.toolbarItems.split(',')) { top ->
                val tb = KeyboardPrefs.toolbarItems.split(',').filter { it.isNotBlank() && it != "auth" }.toMutableList()
                val mn = KeyboardPrefs.menuItems.split(',').filter { it.isNotBlank() && it != "auth" }.toMutableList()
                if (top) tb.add(minOf(tb.indexOf("clip") + 1, tb.size).coerceAtLeast(0), "auth") else mn.add("auth")
                KeyboardPrefs.toolbarItems = tb.joinToString(","); KeyboardPrefs.menuItems = mn.joinToString(","); save()
            }
            Switch(tr("Quick auth: fingerprint first", "Hızlı kimlik: önce parmak izi"), tr("Off: the codes show at once", "Kapalı: kodlar hemen görünür"), KeyboardPrefs.authLock) { KeyboardPrefs.authLock = it; save() }
            if (com.umutk.pulse.extras.ai.aiSupported && com.umutk.pulse.ai.stt.Whisper.available && com.umutk.pulse.extras.ai.Transcriber.whisperModel(ctx) == null) {
                // no Whisper yet: one tap fetches the small Whisper model (60 MB, in Pulse's own downloader; it shows on the Downloads page)
                val m = com.umutk.pulse.extras.ai.SPEECH_MODELS[0]
                val pr by androidx.compose.runtime.produceState(-1f, ctx) { while (true) { value = com.umutk.pulse.extras.ai.Store.progress(ctx, m); kotlinx.coroutines.delay(800) } }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(T.sub.copy(alpha = .12f)).clickable { if (pr < 0f) { com.umutk.pulse.extras.ai.Store.download(ctx, m); com.umutk.pulse.extras.ai.Store.setActive(ctx, "speech", m.id) } }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (pr < 0f) tr("Get Whisper (60 MB), for offline voice typing", "Whisper indir (60 MB), çevrimdışı sesle yazma") else tr("Downloading the speech model: ${(pr * 100).toInt()}%", "Ses modeli iniyor: %${(pr * 100).toInt()}"), color = T.text, fontSize = 14.sp)
                }
            }
            Switch(tr("Offline voice typing", "Çevrimdışı sesle yazma"), tr("Whisper or Gemma on the phone. Off: the phone's speech engines first; the model takes over when none answers", "Telefondaki Whisper ya da Gemma. Kapalı: önce telefonun ses motorları; hiçbiri cevap vermezse model devralır"), KeyboardPrefs.voiceWhisper) { KeyboardPrefs.voiceWhisper = it; save() }
            if (KeyboardPrefs.voiceWhisper && com.umutk.pulse.extras.ai.aiSupported && !com.umutk.pulse.extras.ai.Transcriber.dictates(ctx)) {
                // no model that hears yet: Pulse AI's model page (Gemma 4 E2B hears)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(T.sub.copy(alpha = .12f)).clickable { com.umutk.pulse.launchExtra(ctx, "com.umutk.pulse.ExtraToolActivity", "ai") }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Get Gemma 4 in Pulse AI", "Pulse AI'da Gemma 4'ü indir"), color = T.text, fontSize = 14.sp)
                }
            }
            Switch(tr("Hybrid correction", "Hibrit düzeltme"), tr("Adds WM Keyboard's rules: acronyms and codes are left alone, a held-down letter (helllo) and a missed space (twowords) are mended", "WM Keyboard'ın kurallarını ekler: kısaltmalara ve kodlara dokunmaz, basılı kalan harfi (merhabaaa) ve unutulan boşluğu (ikikelime) düzeltir"), KeyboardPrefs.hybridFix) { KeyboardPrefs.hybridFix = it; save() }
            // one-time codes: the bar shows a fresh SMS code by itself; the keyboard reads the newest SMS for it (the SMS permission)
            val smsAsk = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { }
            Switch(tr("SMS codes in the bar", "SMS kodları çubukta"), tr("A code from the last two minutes (an SMS, a notification or a copied code) stands in the middle of the bar like a word", "Son iki dakikada gelen kod (SMS, bildirim ya da kopyalanan kod) çubuğun ortasında kelime gibi durur"), KeyboardPrefs.otpOn) {
                KeyboardPrefs.otpOn = it; save()
                if (it && androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_SMS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    runCatching { smsAsk.launch(arrayOf(android.Manifest.permission.READ_SMS, android.Manifest.permission.RECEIVE_SMS)) }
            }
            if (KeyboardPrefs.otpOn && androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_SMS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(T.sub.copy(alpha = .12f))
                    .clickable { runCatching { smsAsk.launch(arrayOf(android.Manifest.permission.READ_SMS, android.Manifest.permission.RECEIVE_SMS)) } }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Allow reading SMS for the codes", "Kodlar için SMS okuma izni ver"), color = T.text, fontSize = 14.sp)
                }
            Switch(tr("Clean copied links", "Kopyalanan linkleri temizle"), tr("Trackers (utm, fbclid, gclid, si …) are taken out of a copied link", "Kopyalanan linkten izleyiciler (utm, fbclid, gclid, si …) çıkarılır"), KeyboardPrefs.cleanLinks) { KeyboardPrefs.cleanLinks = it; save() }
            Switch(tr("Quick paste from every folder", "Her klasörden hızlı yapıştır"), tr("New pictures and files of any folder wait in the bar", "Herhangi bir klasördeki yeni resim ve dosyalar çubukta bekler"), KeyboardPrefs.pasteAllFolders) { KeyboardPrefs.pasteAllFolders = it; save() }
            if (com.umutk.pulse.BuildConfig.ROOT_ALLOWED) Switch(tr("Secure Folder screenshots (root)", "Güvenli Klasör ekran görüntüleri (root)"),
                tr("New screenshots taken in Secure Folder wait in the bar and go into the clipboard too. Looked at only when the keyboard opens, never in the background. Root only reads them; nothing on the phone is changed", "Güvenli Klasör'de çekilen yeni ekran görüntüleri de çubukta bekler ve panoya girer. Yalnızca klavye açılınca bakılır, arka planda çalışmaz. Root yalnızca okur, telefonda hiçbir şey değişmez"),
                KeyboardPrefs.secureShots) { KeyboardPrefs.secureShots = it; save() }
            Switch(tr("Calculator and units: = answers", "Hesap makinesi ve birimler: = yanıtlar"), tr("12*5= gives the answer; 10 km to mi= converts (length, weight, temperature, area, volume, speed, time, data)", "12*5= sonucu verir; 10 km to mi= çevirir (uzunluk, ağırlık, sıcaklık, alan, hacim, hız, zaman, veri)"), KeyboardPrefs.calcEquals) { KeyboardPrefs.calcEquals = it; save() }
            // GIF search: the user's own Tenor key (empty: no GIF button)
            PField(KeyboardPrefs.gifKey, { KeyboardPrefs.gifKey = it.trim(); save() }, tr("Tenor key for GIF search (optional)", "GIF araması için Tenor anahtarı (isteğe bağlı)"), Modifier.fillMaxWidth().padding(vertical = 4.dp))
            Switch(tr("Suggestions", "Öneriler"), tr("Three words above the keys", "Tuşların üstünde üç kelime"), KeyboardPrefs.suggestions) { KeyboardPrefs.suggestions = it; save() }
            Switch(tr("Tool icons", "Araç simgeleri"), tr("The button at the left of the bar that opens the row of tool icons", "Çubuğun solundaki, araç simgeleri sırasını açan düğme"), KeyboardPrefs.barTools) { KeyboardPrefs.barTools = it; save() }
            Switch(tr("Correct when typing pauses", "Yazarken durunca düzelt"), tr("A word that can only be a slip is mended without a space (so a message sent with the app's own button is corrected too)", "Ancak hata olabilecek kelime boşluk olmadan düzeltilir (uygulamanın kendi gönder tuşuyla da düzeltilmiş gider)"), KeyboardPrefs.pauseFix) { KeyboardPrefs.pauseFix = it; save() }
            Switch(tr("Highlight a corrected word", "Düzeltilen kelimeyi vurgula"), tr("The phone's own blue highlight flashes on the word that was just corrected", "Az önce düzeltilen kelimede telefonun kendi mavi vurgusu yanıp söner"), KeyboardPrefs.fixFlash) { KeyboardPrefs.fixFlash = it; save() }
            Switch(tr("Grey behind a corrected word", "Düzeltilen kelimenin arkası gri"), tr("A soft grey behind the word for a moment", "Kelimenin arkası bir an açık gri olur"), KeyboardPrefs.fixSelect) { KeyboardPrefs.fixSelect = it; save() }
            Switch(tr("Autocorrect", "Otomatik düzeltme"), tr("Words are corrected to the middle suggestion as you type", "Yazdıkça kelime ortadaki öneriye düzeltilir"), KeyboardPrefs.autocorrect) { KeyboardPrefs.autocorrect = it; save() }
            // after an automatic correction the person can undo it; how many undos make the keyboard leave that word alone for good
            Text(tr("Leave a word alone after I undo its correction", "Düzeltmesini geri alınca kelimeyi bırak") + ": ${KeyboardPrefs.undoToKeep}×", color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to tr("1 time", "1 kez"), 2 to tr("2 times (default)", "2 kez (varsayılan)")).forEach { (n, label) -> PChip(KeyboardPrefs.undoToKeep == n, label) { KeyboardPrefs.undoToKeep = n; save() } }
            }
            Switch(tr("Neural correction", "Sinir ağı düzeltmesi"), tr("Corrections are weighed by the sentence, on the phone", "Düzeltmeler cümleye göre tartılır, telefonda"), KeyboardPrefs.neural) { KeyboardPrefs.neural = it; save() }
            Text("${tr("Strength", "Güç")}: " + listOf(tr("Modest", "Ölçülü"), tr("Normal", "Normal"), tr("Aggressive", "Sert"), tr("Very aggressive", "Çok sert"))[KeyboardPrefs.autoLevel.coerceIn(0, 3)], color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            PSlider(KeyboardPrefs.autoLevel / 3f, { KeyboardPrefs.autoLevel = (it * 3).roundToInt() }, 0f..1f, onDone = { save() })
            KbSlide("Correct on its own from", "Kendiliğinden düzelt, benzerlik", "${KeyboardPrefs.autoRatio}%") { PSlider((KeyboardPrefs.autoRatio - 50) / 50f, { KeyboardPrefs.autoRatio = 50 + (it * 50).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Dictionary match", "Sözlük eşleşmesi", "${KeyboardPrefs.dictMatch}%") { PSlider((KeyboardPrefs.dictMatch - 50) / 50f, { KeyboardPrefs.dictMatch = 50 + (it * 50).roundToInt() }, 0f..1f, onDone = { save() }) }
            Switch(tr("Split words typed together", "Bitişik yazılan kelimeleri ayır"), tr("A missed space between two words is put in; a word with endings (baksana) stays whole", "İki kelime arasındaki unutulan boşluk eklenir; ekli kelime (baksana) bölünmez"), KeyboardPrefs.splitOn) { KeyboardPrefs.splitOn = it; save() }
            if (KeyboardPrefs.splitOn) {
                KbSlide("Shortest split part", "Ayrılan en kısa parça", "${KeyboardPrefs.splitMin} ${tr("letters", "harf")}") { PSlider((KeyboardPrefs.splitMin - 2) / 6f, { KeyboardPrefs.splitMin = 2 + (it * 6).roundToInt() }, 0f..1f, onDone = { save() }) }
            }
            Switch(tr("Comma inside a word is a slip", "Kelime içindeki virgül hatadır"), tr("A comma typed straight before a letter is taken out and the word goes on", "Harften hemen önce yazılan virgül silinir, kelime devam eder"), KeyboardPrefs.commaSlip) { KeyboardPrefs.commaSlip = it; save() }
            Text(tr("Keep clipboard items for", "Pano öğeleri şu kadar saklansın"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Switch(tr("Update longer copied text", "Daha uzun kopyalanan metni güncelle"),
                tr("When a copied text extends an existing clipboard entry, replace it instead of adding a near-duplicate. On by default.", "Kopyalanan metin panodaki bir kaydın devamıysa benzer bir kayıt eklemek yerine güncelle. Varsayılan olarak açık."),
                KeyboardPrefs.mergeClipPrefixes) { KeyboardPrefs.mergeClipPrefixes = it; save() }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to tr("1 hour", "1 saat"), 3 to tr("3 hours", "3 saat"), 24 to tr("1 day", "1 gün"), 168 to tr("1 week", "1 hafta"), 0 to tr("Never delete", "Hiç silme")).forEach { (h, label) ->
                    val on = KeyboardPrefs.clipHours == h
                    Text(label, color = if (on) Color.White else T.text, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) Look.accent else T.panel).clickable { KeyboardPrefs.clipHours = h; save() }.padding(vertical = 8.dp, horizontal = 2.dp))
                }
            }
            Switch(tr("Limit the number of clipboard items", "Pano öğe sayısını sınırla"), tr("Off: nothing is dropped for being too many. On: only this many unpinned items stay, the oldest go first", "Kapalı: çok diye hiçbir şey silinmez. Açık: sabitlenmemiş öğelerden yalnızca bu kadarı kalır, en eskiler gider"), KeyboardPrefs.clipLimitOn) { KeyboardPrefs.clipLimitOn = it; save() }
            if (KeyboardPrefs.clipLimitOn) {
                KbSlide("Items kept", "Saklanan öğe", "${KeyboardPrefs.clipLimit}") { PSlider(((KeyboardPrefs.clipLimit - 100) / 19900f).coerceIn(0f, 1f), { KeyboardPrefs.clipLimit = (100 + (it * 199).roundToInt() * 100).coerceIn(100, 20000) }, 0f..1f, onDone = { save() }) }
            }
            Switch(tr("Password manager in the bar", "Parola yöneticisi çubukta"), tr("The system autofill suggestions show in the bar; off, they come as the system's own pop-up", "Sistem otomatik doldurma önerileri çubukta görünür; kapalıysa sistemin kendi açılır penceresi çıkar"), KeyboardPrefs.inlineAutofill) { KeyboardPrefs.inlineAutofill = it; save() }
            Switch(tr("Pin button in the bar", "Çubukta sabitleme tuşu"), tr("The copied item or photo in the bar gets a pin: pinned ones stay in the clipboard and in the bar", "Çubuktaki kopyalanan öğe ya da fotoğrafta sabitleme tuşu olur: sabitlenenler panoda ve çubukta kalır"), KeyboardPrefs.quickPinBtn) { KeyboardPrefs.quickPinBtn = it; save() }
            Switch(tr("Quick prediction insert", "Hızlı tahmin ekleme"), tr("Space puts in the middle prediction, even before the next word is started", "Boşluk, yeni kelime başlamadan da ortadaki tahmini ekler"), KeyboardPrefs.quickPrediction) { KeyboardPrefs.quickPrediction = it; save() }
            Switch(tr("Quick period", "Hızlı nokta"), tr("Double tap on space puts in a period", "Boşluğa çift dokunuş nokta koyar"), KeyboardPrefs.quickPeriod) { KeyboardPrefs.quickPeriod = it; save() }
            Switch(tr("Auto capitalise", "Otomatik büyük harf"), tr("Capital letter at the start of a sentence", "Cümle başında büyük harf"), KeyboardPrefs.autoCap) { KeyboardPrefs.autoCap = it; save() }
            Switch(tr("Auto space", "Otomatik boşluk"), tr("A space after , ; : ! ?", "Virgül, noktalı virgül, iki nokta, ünlem ve sorudan sonra boşluk"), KeyboardPrefs.autoSpace) { KeyboardPrefs.autoSpace = it; save() }
            Switch(tr("Cursor control", "İmleç denetimi"), tr("Hold space and slide to move the cursor (sensitivity, dead zone)", "Boşluğa basılı tutup kaydırınca imleç gider (hassasiyet, ölü bölge)"), KeyboardPrefs.cursorControl) { KeyboardPrefs.cursorControl = it; save() }
            if (KeyboardPrefs.cursorControl) {
                KbSlide("Cursor sensitivity", "İmleç hassasiyeti", "${KeyboardPrefs.cursorSens}%") { PSlider((KeyboardPrefs.cursorSens - 50) / 150f, { KeyboardPrefs.cursorSens = 50 + (it * 150).roundToInt() }, 0f..1f, onDone = { save() }) }
            }
            // the dead zones, always in sight (they were hidden under Cursor control and could not be found)
            KbSlide("Space bar dead zone", "Boşluk tuşu ölü bölge", "${KeyboardPrefs.spaceDead} dp") { PSlider((KeyboardPrefs.spaceDead - 4) / 56f, { KeyboardPrefs.spaceDead = 4 + (it * 56).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Key swipe dead zone", "Tuş kaydırma ölü bölge", "${KeyboardPrefs.keyDead} dp") { PSlider((KeyboardPrefs.keyDead - 8) / 52f, { KeyboardPrefs.keyDead = 8 + (it * 52).roundToInt() }, 0f..1f, onDone = { save() }) }
            // how long a key is held before its long press, and the strip of the emoji key that belongs to the Ctrl under it
            val sysHold = android.view.ViewConfiguration.getLongPressTimeout()
            KbSlide("Long press time (key hold)", "Uzun basma süresi (tuşa basılı tutma)", "${if (KeyboardPrefs.holdMs == 0) sysHold else KeyboardPrefs.holdMs} ms") {
                PSlider(((if (KeyboardPrefs.holdMs == 0) sysHold else KeyboardPrefs.holdMs) - 120) / 780f, { KeyboardPrefs.holdMs = (120 + (it * 780).roundToInt()) / 10 * 10 }, 0f..1f, onDone = { save() })
            }
            KbSlide("Emoji key: lower part is Ctrl", "Emoji tuşu: alt kısmı Ctrl", "${KeyboardPrefs.emojiCtrl}%") {
                PSlider(KeyboardPrefs.emojiCtrl / 50f, { KeyboardPrefs.emojiCtrl = (it * 50).roundToInt() }, 0f..1f, onDone = { save() })
            }
            Switch(tr("Quick delete", "Hızlı silme"), tr("Slide from the delete key to select and delete text", "Silme tuşundan kaydırarak seç ve sil"), KeyboardPrefs.quickDelete) { KeyboardPrefs.quickDelete = it; save() }
            Switch(tr("Emoji predictions", "Emoji tahminleri"), tr("Emoji on the suggestion bar", "Öneri çubuğunda emoji"), KeyboardPrefs.emojiPredictions) { KeyboardPrefs.emojiPredictions = it; save() }
            Switch(tr("Detect the language of a sentence", "Cümlenin dilini algıla"), tr("The words of the sentence decide: a single English word does not switch the keyboard", "Cümlenin kelimeleri belirler: tek bir İngilizce kelime klavyeyi değiştirmez"), KeyboardPrefs.autoLang) { KeyboardPrefs.autoLang = it; save() }
            // the e-mail key (put it on the bar, in the menu, or on a long press): the domain it types after "@"
            PField(KeyboardPrefs.emailDomain, { KeyboardPrefs.emailDomain = it.trim(); save() }, tr("E-mail key adds (e.g. gmail.com)", "E-posta tuşu ekler (örn. gmail.com)"), Modifier.fillMaxWidth().padding(vertical = 6.dp))
            // what the keyboard learns from typing (never in password, e-mail and address fields)
            Text(tr("Learning", "Öğrenme"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to tr("Words", "Kelimeler"), 2 to tr("Sentences", "Cümleler"), 3 to tr("Both", "İkisi"), 0 to tr("Off", "Kapalı")).forEach { (m, n) ->
                    PChip(KeyboardPrefs.learnMode == m, n) { KeyboardPrefs.learnMode = m; KeyboardPrefs.learn = m != 0; save() }
                }
            }
            Text(when (KeyboardPrefs.learnMode) {
                1 -> tr("Learns the words, names and corrections you confirm.", "Kelimeleri, özel isimleri ve onayladığın düzeltmeleri öğrenir.")
                2 -> tr("Learns which words follow each other and your usual phrases.", "Hangi kelimenin hangisini izlediğini ve sık kullandığın ifadeleri öğrenir.")
                3 -> tr("Learns both the words and how they follow each other.", "Hem kelimeleri hem birbirini izleyişlerini öğrenir.")
                else -> tr("Nothing new is saved.", "Yeni hiçbir şey kaydedilmez.")
            }, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
        }

        // feel
        KbSection("effects", tr("Effects", "Efektler")) {
            // every option shows what it does: a small keyboard with the colour wash, a key with its colour effect, a key pressed over and over with its motion, a sound that plays on a tap
            @Composable fun chips(title: String, names: List<Pair<String, String>>, cur: Int, set: (Int) -> Unit, preview: @Composable (Int) -> Unit) {
                Text(title, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    names.forEachIndexed { i, n ->
                        val on = cur == i
                        val sh = RoundedCornerShape(14.dp)
                        Column(Modifier.clip(sh).background(if (on) T.accent.copy(alpha = .18f) else T.text.copy(alpha = .05f)).border(if (on) 2.dp else 1.dp, if (on) T.accent else T.text.copy(alpha = .12f), sh)
                            .clickable { set(i); save() }.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            preview(i)
                            Text(tr(n.first, n.second), color = if (on) T.text else T.sub, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            val keyFill = Color(0xFF2A2B31)
            val cornerPx = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.toPx() }
            chips(tr("Keyboard colour effect", "Klavye renk efekti"), KeyboardEffects.boardNames, KeyboardPrefs.boardFx, { KeyboardPrefs.boardFx = it }) { i ->
                Box(Modifier.size(width = 84.dp, height = 50.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF15161B)).boardWash(i), contentAlignment = Alignment.Center) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(2) { Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(5) { Box(Modifier.size(width = 12.dp, height = 12.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = .2f))) } } }
                    }
                }
            }
            chips(tr("Key colour effect", "Tuş renk efekti"), KeyboardEffects.keyNames, KeyboardPrefs.keyFx, { KeyboardPrefs.keyFx = it }) { i ->
                Box(Modifier.size(width = 52.dp, height = 46.dp).clip(RoundedCornerShape(8.dp)).background(keyFill).keyWash(i, T.accent, cornerPx), contentAlignment = Alignment.Center) {
                    Text("A", color = Color.White, fontSize = 17.sp)
                }
            }
            chips(tr("Key motion effect", "Tuş hareket efekti"), KeyboardEffects.motionNames, KeyboardPrefs.motionFx, { KeyboardPrefs.motionFx = it }) { i ->
                var down by remember { mutableStateOf(false) }
                LaunchedEffect(i) { while (true) { kotlinx.coroutines.delay(750); down = true; kotlinx.coroutines.delay(280); down = false } }
                // the same press size and spring as the real key
                val pressed = when (i) { 1 -> 1.1f; 2 -> .86f; 3 -> .9f; else -> .93f }
                val sc by androidx.compose.animation.core.animateFloatAsState(if (down) pressed else 1f,
                    if (i == 3) androidx.compose.animation.core.spring(dampingRatio = .35f, stiffness = 600f) else androidx.compose.animation.core.tween(70), label = "fxm")
                Box(Modifier.size(width = 52.dp, height = 46.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = 44.dp, height = 40.dp).graphicsLayer { scaleX = sc; scaleY = sc }.clip(RoundedCornerShape(8.dp)).background(keyFill), contentAlignment = Alignment.Center) {
                        Text("A", color = Color.White, fontSize = 17.sp)
                    }
                }
            }
            // the key-press effects, in three rows: around the key (with None first), across the keyboard, the dark styles; each preview plays its effect over and over
            @Composable fun pressPreview(kind: Int) {
                val p = remember(kind) { androidx.compose.animation.core.Animatable(0f) }
                LaunchedEffect(kind) {
                    while (kind > 0) {
                        p.snapTo(0f)
                        p.animateTo(1f, androidx.compose.animation.core.tween(KeyboardEffects.pressMs(kind).toInt(), easing = androidx.compose.animation.core.LinearEasing))
                        kotlinx.coroutines.delay(450)
                    }
                }
                val accent = KeyboardEffects.fxTint(KeyboardPrefs.fxColor, T.accent, (System.nanoTime() / 1_000_000).toInt())
                androidx.compose.foundation.Canvas(Modifier.size(width = 84.dp, height = 50.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF15161B))) {
                    val kw = size.width * .26f; val kh = size.height * .44f
                    val key = androidx.compose.ui.geometry.Rect(androidx.compose.ui.geometry.Offset((size.width - kw) / 2f, (size.height - kh) / 2f), androidx.compose.ui.geometry.Size(kw, kh))
                    drawRoundRect(keyFill, key.topLeft, key.size, androidx.compose.ui.geometry.CornerRadius(cornerPx * .6f))
                    if (kind > 0) with(KeyboardEffects) { drawPress(kind, key, p.value, accent, 7) }
                }
            }
            val pf = KeyboardPrefs.pressFx
            // every key-press effect in two rows that scroll together with one swipe
            Text(tr("Key press effect", "Tuşa basınca efekt"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Column(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 until 10, 10 until KeyboardEffects.pressNames.size).forEach { range ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        range.forEach { i ->
                            val on = KeyboardPrefs.pressFx == i
                            val sh = RoundedCornerShape(14.dp)
                            Column(Modifier.clip(sh).background(if (on) T.accent.copy(alpha = .18f) else T.text.copy(alpha = .05f)).border(if (on) 2.dp else 1.dp, if (on) T.accent else T.text.copy(alpha = .12f), sh)
                                .clickable { KeyboardPrefs.pressFx = i; save() }.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                pressPreview(i)
                                Text(tr(KeyboardEffects.pressNames[i].first, KeyboardEffects.pressNames[i].second), color = if (on) T.text else T.sub, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            }
            // the colour of the effects (neon, or RGB: a new hue with every press) and how long they last
            chips(tr("Effect colour", "Efekt rengi"), KeyboardEffects.colorNames, KeyboardPrefs.fxColor, { KeyboardPrefs.fxColor = it; save() }) { i ->
                Box(Modifier.size(width = 52.dp, height = 46.dp).clip(RoundedCornerShape(8.dp)).background(if (i == 4) Color(0xFF15161B) else KeyboardEffects.fxTint(i, T.accent, 0)), contentAlignment = Alignment.Center) {
                    if (i == 4) Box(Modifier.size(width = 40.dp, height = 8.dp).clip(RoundedCornerShape(4.dp)).background(androidx.compose.ui.graphics.Brush.horizontalGradient(List(7) { Color.hsv(it * 55f, .85f, 1f) })))
                }
            }
            // a picture behind the keys: the phone's picker gives a copy (its first frame for a GIF), darkened by the slider
            val ctxPic = LocalContext.current
            val picPick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.GetContent()) { uri ->
                if (uri != null) runCatching {
                    val f = java.io.File(ctxPic.filesDir, "kb_picture.img")
                    ctxPic.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                    KeyboardPrefs.bgPath = f.absolutePath; save()
                }
            }
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Keyboard picture", "Klavye resmi"), color = T.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(tr("Choose", "Seç"), color = T.accent, fontSize = 14.sp, modifier = Modifier.clickable { picPick.launch("image/*") }.padding(8.dp))
                if (KeyboardPrefs.bgPath.isNotEmpty()) Text(tr("Remove", "Kaldır"), color = T.sub, fontSize = 14.sp, modifier = Modifier.clickable { KeyboardPrefs.bgPath = ""; save() }.padding(8.dp))
            }
            // the space bar's own picture and the small figure walking on it
            val spacePick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.GetContent()) { uri ->
                if (uri != null) runCatching {
                    val f = java.io.File(ctxPic.filesDir, "kb_space.img")
                    ctxPic.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                    KeyboardPrefs.spacePic = ""; KeyboardPrefs.spacePic = f.absolutePath; save()
                }
            }
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Space bar picture", "Boşluk tuşu resmi"), color = T.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(tr("Choose", "Seç"), color = T.accent, fontSize = 14.sp, modifier = Modifier.clickable { spacePick.launch("image/*") }.padding(8.dp))
                if (KeyboardPrefs.spacePic.isNotEmpty()) Text(tr("Remove", "Kaldır"), color = T.sub, fontSize = 14.sp, modifier = Modifier.clickable { KeyboardPrefs.spacePic = ""; save() }.padding(8.dp))
            }
            Text(tr("On the space bar", "Boşluk tuşunda"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("", "🐈", "🐕", "🐢", "🦆", "🐧", "🚗", "🚀", "👾", "🦖", "🐌", "⭐").forEach { e ->
                    val on = KeyboardPrefs.spaceWalker == e
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(if (on) T.accent.copy(alpha = .25f) else T.text.copy(alpha = .06f)).clickable { KeyboardPrefs.spaceWalker = e; save() }, contentAlignment = Alignment.Center) {
                        if (e.isEmpty()) PIcon("close", T.sub, 18.dp) else Text(e, fontSize = 20.sp)
                    }
                }
            }
            // the person's own figure: any emoji or letters typed, or a picture from the gallery; and a switch to turn it round when it walks backwards
            run {
                var own by remember { mutableStateOf(if (KeyboardPrefs.spaceWalker in listOf("", "🐈", "🐕", "🐢", "🦆", "🐧", "🚗", "🚀", "👾", "🦖", "🐌", "⭐")) "" else KeyboardPrefs.spaceWalker) }
                val walkPick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.GetContent()) { uri ->
                    if (uri != null) runCatching {
                        val f = java.io.File(ctxPic.filesDir, "kb_walker.img")
                        ctxPic.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                        KeyboardPrefs.spaceWalkerPic = ""; KeyboardPrefs.spaceWalkerPic = f.absolutePath; save()
                    }
                }
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.PField(own, { v -> own = v.take(4); KeyboardPrefs.spaceWalker = own; save() }, tr("Your own: an emoji or letters", "Kendin: bir emoji ya da harfler"), Modifier.weight(1f))
                    Text(tr("Picture", "Resim"), color = T.accent, fontSize = 14.sp, modifier = Modifier.clickable { walkPick.launch("image/*") }.padding(8.dp))
                    if (KeyboardPrefs.spaceWalkerPic.isNotEmpty()) Text(tr("Remove", "Kaldır"), color = T.sub, fontSize = 14.sp, modifier = Modifier.clickable { KeyboardPrefs.spaceWalkerPic = ""; save() }.padding(8.dp))
                }
                Switch(tr("Turn it round", "Ters çevir"), tr("If the figure walks backwards, switch this", "Figür geri geri yürüyorsa bunu aç"), KeyboardPrefs.spaceFlip) { KeyboardPrefs.spaceFlip = it; save() }
            }
            CapEditor(ctxPic) { save() }
            if (KeyboardPrefs.bgPath.isNotEmpty()) {
                KbSlide("Picture darkness", "Resim karartma", "${KeyboardPrefs.bgDim}%") { PSlider(KeyboardPrefs.bgDim / 100f, { KeyboardPrefs.bgDim = (it * 100).roundToInt() }, 0f..1f, onDone = { save() }) }
            }
            // the free colour: any red, green and blue
            if (KeyboardPrefs.fxColor == 5) {
                val cc = KeyboardPrefs.fxCustom
                listOf(Triple(tr("Red", "Kırmızı"), 16, Color(0xFFFF5252)), Triple(tr("Green", "Yeşil"), 8, Color(0xFF52FF7A)), Triple(tr("Blue", "Mavi"), 0, Color(0xFF5290FF))).forEach { (name, shift, tint) ->
                    val v = (cc shr shift) and 0xFF
                    Text("$name: $v", color = tint, fontSize = 12.sp)
                    PSlider(v / 255f, { x -> KeyboardPrefs.fxCustom = (cc and (0xFF shl shift).inv()) or ((x * 255).roundToInt() shl shift) or (0xFF shl 24) }, 0f..1f, onDone = { save() })
                }
            }
            KbSlide("Effect length", "Efekt süresi", "${KeyboardPrefs.fxSpeed}%") { PSlider((KeyboardPrefs.fxSpeed - 40) / 260f, { KeyboardPrefs.fxSpeed = 40 + (it * 260).roundToInt() }, 0f..1f, onDone = { save() }) }
            // the person's own touch sound (a short .ogg, .mp3 or .wav) and font for the key labels
            val pickSound = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { u ->
                if (u != null) runCatching { ctx.contentResolver.openInputStream(u)!!.use { i -> java.io.File(ctx.filesDir, "kb_sound").outputStream().use { o -> i.copyTo(o) } }
                    KeyboardEffects.loadOwn(ctx); KeyboardPrefs.soundKind = KeyboardEffects.OWN_SOUND; KeyboardPrefs.sound = true; save() }
            }
            val pickFont = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { u ->
                if (u != null) { KbFont.pick(ctx, u); KeyboardPrefs.fontRev++; save() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                PButton(tr("Touch sound from a file", "Dosyadan dokunma sesi"), compact = true) { runCatching { pickSound.launch(arrayOf("audio/*")) } }
                PButton(tr("Key font from a file", "Dosyadan tuş yazı tipi"), compact = true) { runCatching { pickFont.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream", "*/*")) } }
                if (KbFont.family != null) PButton(tr("Default font", "Varsayılan yazı tipi"), compact = true) { KbFont.clear(ctx); KeyboardPrefs.fontRev++; save() }
            }
            chips(tr("Touch sound", "Dokunma sesi"), KeyboardEffects.soundNames, KeyboardPrefs.soundKind, { KeyboardPrefs.soundKind = it; KeyboardPrefs.sound = true; KeyboardEffects.play(it) }) { _ ->
                Box(Modifier.size(width = 52.dp, height = 46.dp).clip(RoundedCornerShape(8.dp)).background(keyFill), contentAlignment = Alignment.Center) { PIcon("volume", Color.White, 22.dp) }
            }
        }
        KbSection("vibrate", tr("Feel", "His")) {
            Switch(tr("Vibrate on keypress", "Tuşta titreşim"), "", KeyboardPrefs.haptic) { KeyboardPrefs.haptic = it; save() }
            if (KeyboardPrefs.haptic) {
                KbSlide("Vibration strength", "Titreşim gücü", "${KeyboardPrefs.hapticMs}") { PSlider((KeyboardPrefs.hapticMs - 1) / 39f, { KeyboardPrefs.hapticMs = 1 + (it * 39).roundToInt() }, 0f..1f, onDone = { save() }) }
                VibeTestButton()
            }
            KbSlide("Brightness", "Parlaklık", "${KeyboardPrefs.bright}%") { PSlider((KeyboardPrefs.bright - 5) / 95f, { KeyboardPrefs.bright = 5 + (it * 95).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Brightness of the space row and extra keys", "Boşluk satırı ve ek tuşların parlaklığı", "${KeyboardPrefs.bottomBright}%") { PSlider((KeyboardPrefs.bottomBright - 5) / 95f, { KeyboardPrefs.bottomBright = 5 + (it * 95).roundToInt() }, 0f..1f, onDone = { save() }) }
            KbSlide("Brightness of the top bar", "Üst çubuğun parlaklığı", "${KeyboardPrefs.topBright}%") { PSlider((KeyboardPrefs.topBright - 5) / 95f, { KeyboardPrefs.topBright = 5 + (it * 95).roundToInt() }, 0f..1f, onDone = { save() }) }
            Text(tr("Darken", "Karartma"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to tr("Off", "Kapalı"), 1 to tr("Whole keyboard", "Tüm klavye"), 2 to tr("Top", "Üst"), 3 to tr("Bottom", "Alt"), 4 to tr("Left", "Sol"), 5 to tr("Right", "Sağ")).forEach { (v, n) -> PChip(KeyboardPrefs.shade == v, n) { KeyboardPrefs.shade = v; save() } }
            }
            if (KeyboardPrefs.shade != 0) KbSlide("Darkness", "Koyuluk", "${KeyboardPrefs.shadeDark}%") { PSlider((KeyboardPrefs.shadeDark - 5) / 90f, { KeyboardPrefs.shadeDark = 5 + (it * 90).roundToInt() }, 0f..1f, onDone = { save() }) }
            if (KeyboardPrefs.shade > 1) KbSlide("Size of the dark part", "Karanlık bölümün boyu", "${KeyboardPrefs.shadeSize}%") { PSlider((KeyboardPrefs.shadeSize - 10) / 90f, { KeyboardPrefs.shadeSize = 10 + (it * 90).roundToInt() }, 0f..1f, onDone = { save() }) }
            Text(tr("Moving colour light", "Hareketli renk ışığı"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to tr("Off", "Kapalı"), 1 to tr("Around the keyboard", "Klavyenin çevresi"), 2 to tr("Around every key", "Her tuşun çevresi"), 3 to tr("Chasing light", "Dönen ışık")).forEach { (v, n) -> PChip(KeyboardPrefs.rgb == v, n) { KeyboardPrefs.rgb = v; save() } }
            }
            if (KeyboardPrefs.rgb > 0) {
                KbSlide("Speed of the colour light", "Renk ışığının hızı", "${KeyboardPrefs.rgbSpeed}%") { PSlider((KeyboardPrefs.rgbSpeed - 25) / 275f, { KeyboardPrefs.rgbSpeed = 25 + (it * 275).roundToInt() }, 0f..1f, onDone = { save() }) }
            }
            Switch(tr("Sound on keypress", "Tuşta ses"), "", KeyboardPrefs.sound) { KeyboardPrefs.sound = it; save() }
        }

        // typing practice: a word is shown, it is typed, and every slip is learned as a typo of that word
        KbSection("school", tr("Train autocorrect", "Otomatik düzeltmeyi eğit")) {
            var target by remember { mutableStateOf(KeyboardDictionary.practiceWord(KeyboardPrefs.langList().first()) ?: "") }
            var typed by remember { mutableStateOf("") }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                if (target.isEmpty()) {
                    val l = KeyboardPrefs.langList().first()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { KeyboardDictionary.load(ctx, l) }
                    target = KeyboardDictionary.practiceWord(l) ?: ""
                }
            }
            androidx.compose.runtime.DisposableEffect(Unit) { KeyboardPrefs.practicing = true; onDispose { KeyboardPrefs.practicing = false } }
            var right by remember { mutableIntStateOf(0) }
            var slips by remember { mutableIntStateOf(0) }
            Text(target.ifEmpty { tr("The word list is loading", "Kelime listesi yükleniyor") }, color = T.text, fontSize = 26.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 6.dp))
            val next = {
                val t = typed.trim().lowercase()
                if (t.isNotEmpty() && target.isNotEmpty()) {
                    if (t == target.lowercase()) right++ else { slips++; KeyboardDictionary.learnTypo(ctx, t, target.lowercase()) }
                    learned = KeyboardDictionary.learnedCount()
                }
                typed = ""
                target = KeyboardDictionary.practiceWord(KeyboardPrefs.langList().first()) ?: target
            }
            PField(typed, { typed = it; if (it.endsWith(" ") || it.endsWith("\n")) next() }, tr("Type the word", "Kelimeyi yaz"), Modifier.fillMaxWidth(), onDone = { next() })
            Text("$right ✓   $slips ✗", color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            // a correction written by hand: the wrong word and the right one
            Text(tr("Teach a correction", "Bir düzeltme öğret"), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
            var wrongW by remember { mutableStateOf("") }
            var rightW by remember { mutableStateOf("") }
            var taught by remember { mutableStateOf("") }
            PField(wrongW, { wrongW = it }, tr("Wrong word", "Yanlış kelime"), Modifier.fillMaxWidth())
            PField(rightW, { rightW = it }, tr("Right word", "Doğrusu"), Modifier.fillMaxWidth().padding(top = 6.dp))
            PButton(tr("Add", "Ekle"), Modifier.padding(top = 8.dp)) {
                if (wrongW.isNotBlank() && rightW.isNotBlank()) {
                    KeyboardDictionary.teach(ctx, wrongW, rightW); taught = "${wrongW.trim()} → ${rightW.trim()}"; wrongW = ""; rightW = ""; learned = KeyboardDictionary.learnedCount()
                }
            }
            if (taught.isNotEmpty()) Text(tr("Added: ", "Eklendi: ") + taught, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }

        // the learned words: look at them, forget one, add one by hand (a word added is never "corrected"), copy the list out and read one in
        KbSection("book", tr("Learned words", "Öğrenilen kelimeler")) {
            remember { KeyboardDictionary.ensureUser(ctx) }
            var addW by remember { mutableStateOf("") }
            var q by remember { mutableStateOf("") }
            var lnote by remember { mutableStateOf("") }
            val all = remember(learned, rev) { KeyboardDictionary.userWords() }
            val shownW = remember(all, q) { all.filter { q.isBlank() || it.first.contains(q.trim().lowercase()) }.take(120) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PField(addW, { addW = it }, tr("Add a word", "Kelime ekle"), Modifier.weight(1f))
                PButton(tr("Add", "Ekle"), compact = true) { if (addW.trim().length >= 2) { KeyboardDictionary.addUser(ctx, addW); addW = ""; learned = KeyboardDictionary.learnedCount(); rev++ } }
            }
            PField(q, { q = it }, tr("Search the ${all.size} words", "${all.size} kelimede ara"), Modifier.fillMaxWidth().padding(top = 6.dp))
            Column(Modifier.fillMaxWidth().heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                shownW.forEach { (w, n) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(w, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text("$n", color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(end = 10.dp))
                        Box(Modifier.size(32.dp).clickable { KeyboardDictionary.removeUser(ctx, w); learned = KeyboardDictionary.learnedCount(); rev++ }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 18.dp) }
                    }
                }
                if (shownW.isEmpty()) Text(tr("Nothing here yet", "Henüz yok"), color = T.sub, fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                PButton(tr("Copy the list", "Listeyi kopyala"), compact = true) {
                    (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("words", KeyboardDictionary.exportUser()))
                    lnote = tr("${all.size} words copied", "${all.size} kelime kopyalandı")
                }
                // a dictionary file of another keyboard (Gboard's zip, a word list of HeliBoard, FUTO or SwiftKey, a CSV)
                val pickDict = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { u ->
                    if (u != null) { val r = KbDictImport.import(ctx, u); learned = KeyboardDictionary.learnedCount(); rev++
                        lnote = if (r == null) tr("This file could not be read", "Bu dosya okunamadı") else tr("${r.words} words and ${r.shortcuts} shortcuts taken", "${r.words} kelime ve ${r.shortcuts} kısayol alındı") }
                }
                PButton(tr("Import a file", "Dosyadan al"), compact = true) { runCatching { pickDict.launch(arrayOf("*/*")) } }
                PButton(tr("Paste a list", "Liste yapıştır"), compact = true) {
                    val t = (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
                    val n = KeyboardDictionary.importText(ctx, t); learned = KeyboardDictionary.learnedCount(); rev++
                    lnote = tr("$n words taken", "$n kelime alındı")
                }
            }
            if (lnote.isNotEmpty()) Text(lnote, color = T.sub, fontSize = 12.sp)
        }

        // the e-mail addresses the bar offers from their first letters in any field: the ones typed or copied are kept by themselves, and one can be added by hand here
        // what the keyboard keeps about the user, in one place: e-mail addresses, numbers typed often, blocked suggestions
        KbSection("person", tr("Personal data", "Kişisel veriler")) {
            Text(tr("E-mail addresses", "E-posta adresleri"), color = T.sub, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
            val sp = remember { ctx.getSharedPreferences("pulse_kb_emails", android.content.Context.MODE_PRIVATE) }
            var mails by remember { mutableStateOf(sp.getString("list", "").orEmpty().split('\n').filter { it.isNotBlank() }) }
            var addM by remember { mutableStateOf("") }
            fun saveMails(l: List<String>) { mails = l; sp.edit().putString("list", l.joinToString("\n")).apply() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PField(addM, { addM = it }, tr("Add an address", "Adres ekle"), Modifier.weight(1f))
                PButton(tr("Add", "Ekle"), compact = true) {
                    val m = addM.trim().lowercase()
                    if (Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$").matches(m)) { saveMails((listOf(m) + mails.filter { it != m }).take(12)); addM = "" }
                }
            }
            mails.forEach { m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(m, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Box(Modifier.size(32.dp).clickable { saveMails(mails.filter { it != m }) }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 18.dp) }
                }
            }
            if (mails.isEmpty()) Text(tr("Nothing here yet", "Henüz yok"), color = T.sub, fontSize = 13.sp)
            // numbers typed again and again (a phone number, an ID number): kept on the phone only and offered from their first digits (typed twice before, or added here)
            Text(tr("Numbers I type often", "Sık yazdığım sayılar"), color = T.sub, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
            var nums by remember { mutableStateOf(KbNumbers.all(ctx).filter { it.value >= KbNumbers.KEEP_AT }.map { it.key to it.value }.sortedByDescending { it.second }) }
            var addN by remember { mutableStateOf("") }
            var on by remember { mutableStateOf(KeyboardPrefs.rememberNumbers) }
            fun reload() { nums = KbNumbers.all(ctx).filter { it.value >= KbNumbers.KEEP_AT }.map { it.key to it.value }.sortedByDescending { it.second } }
            Row(Modifier.fillMaxWidth().clickable { on = !on; KeyboardPrefs.rememberNumbers = on; save() }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Remember numbers", "Sayıları hatırla"), color = T.text, fontSize = 15.sp)
                    Text(tr("A number of 7 or more digits typed twice is offered from its first two digits. Kept on the phone only, sealed with the phone's key; never from password fields, never card numbers.",
                        "7 ve üzeri haneli bir sayı iki kez yazılınca ilk iki hanesinden önerilir. Yalnızca telefonda, şifreli tutulur; şifre alanlarından ve kart numaralarından asla."), color = T.sub, fontSize = 12.sp)
                }
                KbSwitch(on, { on = it; KeyboardPrefs.rememberNumbers = it; save() })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PField(addN, { addN = it.filter { c -> c.isDigit() }.take(19) }, tr("Add a number", "Sayı ekle"), Modifier.weight(1f))
                PButton(tr("Add", "Ekle"), compact = true) { if (addN.length in 7..19) { KbNumbers.save(ctx, KbNumbers.all(ctx) + (addN to 99)); addN = ""; reload() } }
            }
            nums.forEach { (n, count) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(n, color = T.text, fontSize = 14.sp, maxLines = 1, modifier = Modifier.weight(1f))
                    Box(Modifier.size(32.dp).clickable { KbNumbers.save(ctx, KbNumbers.all(ctx) - n); reload() }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 18.dp) }
                }
            }
            if (nums.isEmpty()) Text(tr("Nothing here yet", "Henüz yok"), color = T.sub, fontSize = 13.sp)
            else PButton(tr("Forget all", "Hepsini unut"), danger = true) { KbNumbers.clear(ctx); reload() }
            // the suggestions blocked from the bar (a word, a name or an e-mail address held and blocked): a tap brings one back
            Text(tr("Blocked suggestions", "Engellenen öneriler"), color = T.sub, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
            var blocked by remember { mutableStateOf(KeyboardDictionary.bannedList(ctx)) }
            var blockedQ by remember { mutableStateOf("") }
            if (blocked.isEmpty()) Text(tr("None", "Yok"), color = T.sub, fontSize = 13.sp)
            else {
                if (blocked.size > 6) PField(blockedQ, { blockedQ = it }, tr("Search", "Ara"), Modifier.fillMaxWidth().padding(bottom = 4.dp))
                val shown = if (blockedQ.isBlank()) blocked else blocked.filter { it.contains(blockedQ.trim(), ignoreCase = true) }
                if (shown.isEmpty()) Text("—", color = T.sub, fontSize = 13.sp)
                // two columns: each word with its restore button
                shown.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { w ->
                            Row(Modifier.weight(1f).padding(vertical = 2.dp).clip(RoundedCornerShape(8.dp)).background(T.text.copy(alpha = .06f)).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(w, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Box(Modifier.size(36.dp).clickable { KeyboardDictionary.unban(ctx, w); blocked = KeyboardDictionary.bannedList(ctx) }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("restore", T.accent, 18.dp) }
                            }
                        }
                        if (pair.size == 1) Box(Modifier.weight(1f))
                    }
                }
            }
        }

        // statistics: what the keyboard has learned and where the fingers land
        KbSection("speed", tr("Speed test", "Hız testi")) { KbSpeedTest() }
        // the keyboard's battery and performance card moved to Pulse's settings (System, beside the battery report)
        KbSection("tune", tr("Statistics", "İstatistik")) {
            remember { KeyboardDictionary.ensureUser(ctx) }
            val st2 = remember(learned, rev) { KeyboardDictionary.stats().toMap() }
            @Composable fun row(label: String, v: Int?) = Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(label, color = T.sub, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text("${v ?: 0}", color = T.text, fontSize = 13.sp)
            }
            // the figures that are measured, nothing made up: how many of the automatic corrections were kept (every way a correction was taken back counts: the undo,
            // a backspace into the word, a word retyped), how often it corrected, and what it knows. (There was a "learned" percentage made of four rings that were full
            // after a few thousand words, so it always read about 99; it is gone.)
            val words = KbStats.get(ctx, "words"); val fixes = KbStats.get(ctx, "fixes"); val undone = KbStats.get(ctx, "undone")
            val reversed = maxOf(undone, KeyboardDictionary.rejectTotal()).coerceAtMost(fixes)
            val kept: Float? = if (fixes < 20) null else ((fixes - reversed).toFloat() / fixes).coerceIn(0f, 1f)
            val per100 = if (words > 0) fixes * 100f / words else 0f
            @Composable fun line(label: String, v: String) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(1f)); Text(v, color = T.text, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatRing(kept ?: 0f, 120.dp, 12.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (kept == null) "–" else "${(kept * 100).toInt()}%", color = T.text, fontSize = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Text(tr("corrections kept", "düzeltme kalıyor"), color = T.sub, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
                Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    line(tr("Corrections per 100 words", "100 kelimede düzeltme"), "%.1f".format(java.util.Locale.US, per100))
                    line(tr("Taken back", "Geri alınan"), "$reversed")
                    line(tr("Words it knows", "Bildiği kelime"), "${st2["words"] ?: 0}")
                    line(tr("Slips it fixes", "Düzelttiği hata"), "${st2["typos"] ?: 0}")
                }
            }
            if (kept == null) Text(tr("The percentage appears after 20 corrections.", "Yüzde 20 düzeltmeden sonra çıkar."), color = T.sub, fontSize = 11.sp)
            // the numbers as tiles
            val tiles = listOf(tr("Words written", "Yazılan kelime") to words, tr("Corrections", "Düzeltme") to fixes, tr("Taken back", "Geri alınan") to reversed,
                tr("Letters", "Harf") to (st2["letters"] ?: 0), tr("Learned words", "Öğrenilen kelime") to (st2["words"] ?: 0), tr("Learned typos", "Öğrenilen hata") to (st2["typos"] ?: 0))
            tiles.chunked(3).forEach { line ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    line.forEach { (l, v) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(T.accent.copy(alpha = .10f)).padding(10.dp)) {
                            Text(if (v >= 10000) "${v / 1000}k" else "$v", color = T.text, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                            Text(l, color = T.sub, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
            // the last two weeks: words written each day, the corrections drawn over them
            val dw = remember(rev) { KbStats.days(ctx, "words") }; val df = remember(rev) { KbStats.days(ctx, "fixes") }
            Text(tr("Last 14 days", "Son 14 gün"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
            val top = (dw.maxOrNull() ?: 0).coerceAtLeast(1)
            Row(Modifier.fillMaxWidth().height(70.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                dw.forEachIndexed { i, v ->
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.fillMaxWidth().fillMaxHeight((v.toFloat() / top).coerceIn(.02f, 1f)).clip(RoundedCornerShape(3.dp)).background(T.accent.copy(alpha = .35f)))
                        Box(Modifier.fillMaxWidth().fillMaxHeight((df[i].toFloat() / top).coerceIn(0f, 1f)).clip(RoundedCornerShape(3.dp)).background(T.accent))
                    }
                }
            }
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(T.accent.copy(alpha = .35f))); Text(" " + tr("words", "kelime") + "   ", color = T.sub, fontSize = 11.sp)
                Box(Modifier.size(10.dp).background(T.accent)); Text(" " + tr("corrections", "düzeltme"), color = T.sub, fontSize = 11.sp)
            }
            // a few of the slips it learned from you
            val slips = remember(rev) { KeyboardDictionary.someTypos(6) }
            if (slips.isNotEmpty()) {
                Text(tr("Slips it learned", "Öğrendiği hatalar"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                slips.forEach { (a, b) -> Row(Modifier.padding(vertical = 1.dp)) { Text(a, color = T.sub, fontSize = 13.sp, modifier = Modifier.width(110.dp)); Text("→  $b", color = T.text, fontSize = 13.sp) } }
            }
            if (KeyboardPrefs.neural) Text(tr("Neural model: Turkish and English, on the phone", "Sinir ağı modeli: Türkçe ve İngilizce, telefonda"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Text(tr("Where you type", "Nerelere basıyorsunuz"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
            // the heat map: each key coloured by how often it was typed
            val rowsK = listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç")
            val most = rowsK.flatMap { it.toList() }.maxOfOrNull { KeyboardDictionary.keyCount(it) }?.coerceAtLeast(1) ?: 1
            rowsK.forEach { r ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    r.forEach { ch ->
                        val f = KeyboardDictionary.keyCount(ch).toFloat() / most
                        Box(Modifier.padding(1.5.dp).size(width = 27.dp, height = 34.dp).clip(RoundedCornerShape(5.dp)).background(T.accent.copy(alpha = .08f + .8f * f)), contentAlignment = Alignment.Center) {
                            Text(ch.toString(), color = if (f > .5f) com.umutk.pulse.onAccent(T.accent) else T.text, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // data
        KbSection("save", tr("Data", "Veri")) {
            // what the keyboard keeps on the phone, and a way to clear it
            var sizeRev by remember { mutableIntStateOf(0) }
            val sizes = remember(sizeRev) {
                fun len(f: java.io.File): Long = if (f.isDirectory) (f.listFiles()?.sumOf { len(it) } ?: 0L) else f.length()
                listOf(len(java.io.File(ctx.filesDir, "clips")), len(java.io.File(ctx.filesDir, "kbd")))
            }
            fun mb(n: Long) = android.text.format.Formatter.formatShortFileSize(ctx, n)
            Text(tr("Clipboard pictures: ", "Pano resimleri: ") + mb(sizes[0]) + "\n" + tr("Word lists: ", "Sözlükler: ") + mb(sizes[1]), color = T.sub, fontSize = 13.sp)
            Row(Modifier.padding(top = 6.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(tr("Clear clipboard", "Panoyu temizle"), compact = true, danger = true) { ClipStore.clear(ctx); sizeRev++ }
            }
            Text("${tr("Learned words", "Öğrenilen kelimeler")}: $learned", color = T.sub, fontSize = 13.sp)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(tr("Forget words", "Kelimeleri unut"), compact = true, danger = true) { askForget = true }
                PButton(tr("Factory settings", "Fabrika ayarları"), compact = true, danger = true) { askReset = true }
            }
            // everything the keyboard knows about the person in one file, and back (locked with a password when one is written)
            PField(KbBackupPw.pw, { KbBackupPw.pw = it }, tr("Backup password (optional)", "Yedek şifresi (isteğe bağlı)"), Modifier.fillMaxWidth().padding(top = 8.dp))
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(tr("Export data", "Veriyi dışa aktar"), compact = true) { exportData.launch("Pulse-keyboard-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + ".zip") }
                PButton(tr("Import data", "Veriyi içe aktar"), compact = true) { importData.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
            }
            if (dataNote.isNotEmpty()) Text(dataNote, color = T.sub, fontSize = 12.sp)
            // the words SwiftKey learned, read with root from its own data folder
            var skNote by remember { mutableStateOf("") }
            PButton(tr("Take SwiftKey's words (root)", "SwiftKey kelimelerini al (root)"), compact = true) {
                skNote = tr("Reading…", "Okunuyor…")
                scope.launch {
                    val r = withContext(Dispatchers.IO) { SwiftKeyImport.run(ctx) }
                    skNote = if (r != null) tr("${r.words} words taken from ${r.files} files", "${r.files} dosyadan ${r.words} kelime alındı") else tr("Could not read SwiftKey: ", "SwiftKey okunamadı: ") + SwiftKeyImport.lastError
                    learned = KeyboardDictionary.learnedCount()
                }
            }
            if (skNote.isNotEmpty()) Text(skNote, color = T.sub, fontSize = 12.sp)
            Text(tr("Word lists from FrequencyWords (OpenSubtitles), CC BY-SA 4.0.", "Sözlükler: FrequencyWords (OpenSubtitles), CC BY-SA 4.0."), color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
    if (showKb) {
        // pulled down by the grip (or anywhere above the keys) it slides away and closes
        var pull by remember { mutableFloatStateOf(0f) }
        Column(Modifier.fillMaxWidth().graphicsLayer { translationY = pull; alpha = 1f - (pull / 900f).coerceIn(0f, .6f) }.clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))) {
            Box(
                Modifier.fillMaxWidth().height(22.dp).background(T.panel).pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (pull > 120.dp.toPx()) showKb = false; pull = 0f },
                        onDragCancel = { pull = 0f },
                    ) { change, dy -> change.consume(); pull = (pull + dy).coerceAtLeast(0f) }
                },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(T.sub.copy(alpha = .6f))) }
            KeyboardView(st, acts)
        }
    }
    }
    if (askForget) PDialog(tr("Forget the learned words?", "Öğrenilen kelimeler unutulsun mu?"), "", tr("Forget", "Unut"), { KeyboardDictionary.forgetUser(ctx); learned = 0; askForget = false }, { askForget = false })
    if (askReset) PDialog(tr("Back to factory settings?", "Fabrika ayarlarına dönülsün mü?"), tr("Theme, size, typing options and learned words are reset.", "Tema, boyut, yazım seçenekleri ve öğrenilen kelimeler sıfırlanır."), tr("Reset", "Sıfırla"), { KeyboardPrefs.factoryReset(ctx); learned = 0; askReset = false }, { askReset = false })
}

/**
 * The keyboard itself as it is drawn upright ([land] false) or turned sideways, made small enough for the page: the real keyboard, laid out for that screen
 * (the long side of this screen as its width when sideways), so every setting shows at once.
 */
@Composable
private fun OrientPreview(land: Boolean, dark: Boolean) {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val long = maxOf(cfg.screenWidthDp, cfg.screenHeightDp); val short = minOf(cfg.screenWidthDp, cfg.screenHeightDp)
    val c2 = remember(cfg, land) { android.content.res.Configuration(cfg).apply {
        orientation = if (land) android.content.res.Configuration.ORIENTATION_LANDSCAPE else android.content.res.Configuration.ORIENTATION_PORTRAIT
        screenWidthDp = if (land) long else short; screenHeightDp = if (land) short else long
    } }
    val st = remember { KbState().also { it.slots = listOf("to", "the", "that"); it.lang = KeyboardPrefs.langNow() } }
    st.dark = dark
    val acts = remember { PreviewKbActions(st) }
    val dens = androidx.compose.ui.platform.LocalDensity.current.density
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
        // the screen's outline, upright or sideways
        Box(Modifier.size(if (land) 20.dp else 12.dp, if (land) 12.dp else 20.dp).border(1.5.dp, T.sub, RoundedCornerShape(3.dp)))
        Text(if (land) tr("Landscape", "Yatay") else tr("Portrait", "Dikey"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
    }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalConfiguration provides c2) {
        androidx.compose.ui.layout.Layout({ KeyboardView(st, acts) }, Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))) { ms, cs ->
            val w = (c2.screenWidthDp * dens).roundToInt().coerceAtLeast(1)
            val p = ms.first().measure(androidx.compose.ui.unit.Constraints.fixedWidth(w))
            // (upright it is never drawn wider than half the page on a wide screen: it keeps the shape of the phone held upright)
            val sc = minOf(cs.maxWidth.toFloat() / w, 1f)
            layout(cs.maxWidth, (p.height * sc).roundToInt()) {
                p.placeWithLayer(((cs.maxWidth - w * sc) / 2f).roundToInt(), 0) { scaleX = sc; scaleY = sc; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f) }
            }
        }
    }
}

/** A card of the settings that opens and closes from its header (icon, title, chevron). */
/** The text of the settings search (WM Keyboard's settings search): sections open and only the switches that match show. */
private object KbBackupPw { var pw by androidx.compose.runtime.mutableStateOf("") }
private object KbFind { var q by androidx.compose.runtime.mutableStateOf("") }

/** The page of the keyboard settings that is open (a section's title), or null for the list of sections. */
internal object KbPage { var cur by androidx.compose.runtime.mutableStateOf<String?>(null) }

/**
 * A section of the keyboard settings, as a page of its own: on the list it is one row (its icon, its name, a chevron) that opens it; open, only it shows.
 * While searching, every section shows what matches (a section whose name matches shows all of it).
 */
@Composable
private fun KbSection(icon: String, title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val q = KbFind.q.trim()
    when {
        q.isNotEmpty() -> {
            // the section is composed out of sight: its switches whose title matches the search report themselves, and only those are shown
            val hits = ArrayList<KbSearchHit>()
            androidx.compose.runtime.CompositionLocalProvider(LocalKbSearchHits provides hits) {
                Box(Modifier.size(0.dp).clipToBounds()) { Column(Modifier.requiredWidth(360.dp)) { content() } }
            }
            val titleHit = found(title, q)
            if (titleHit || hits.isNotEmpty()) PCard(Modifier.padding(vertical = 5.dp)) {
                Row(Modifier.fillMaxWidth().clickable { KbFind.q = ""; KbPage.cur = title }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon(icon, T.accent, 22.dp)
                    Text(title, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                    PIcon("chevron", T.sub, 18.dp, Modifier.graphicsLayer { rotationZ = -90f })
                }
                hits.distinctBy { it.title }.forEach { h ->
                    if (h.row != null) {
                        Text("${h.title}: ${h.sub}", color = T.text, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
                        h.row.invoke()
                        return@forEach
                    }
                    var v by remember(h.title) { mutableStateOf(h.on) }
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(h.title, color = T.text, fontSize = 15.sp)
                            if (h.sub.isNotEmpty()) Text(h.sub, color = T.sub, fontSize = 12.sp)
                        }
                        KbSwitch(v, { v = it; h.onChange(it) })
                    }
                }
            }
        }
        KbPage.cur == title -> Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { content() }
        KbPage.cur != null -> {}
        else -> Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).background(T.panel).clickable { KbPage.cur = title }.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            PIcon(icon, T.accent, 22.dp)
            Text(title, color = T.text, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        }
    }
}

@Composable
private fun GlideTypingGuide() {
    val letters = listOf("s", "w", "i", "p", "e")
    BoxWithConstraints(Modifier.fillMaxWidth().height(52.dp).padding(vertical = 4.dp)) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val step = size.width / letters.size
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(step * .5f, size.height * .58f)
                for (i in 1 until letters.size) lineTo(step * (i + .5f), size.height * if (i % 2 == 0) .42f else .58f)
            }
            drawPath(path, T.accent, style = androidx.compose.ui.graphics.drawscope.Stroke(width = with(density) { 3.dp.toPx() }, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            letters.forEach { letter ->
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                        .background(T.panel.copy(alpha = .94f)).border(1.dp, T.accent.copy(alpha = .7f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text(letter, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
            }
        }
    }
}

/** True inside a section whose own name matches the search: all its settings show, not only the matching ones. */
private val LocalKbSectionHit = androidx.compose.runtime.compositionLocalOf { false }

/** A switch whose title matches the settings search, collected while its section is composed out of sight. */
private class KbSearchHit(val title: String, val sub: String, val on: Boolean, val row: (@Composable () -> Unit)? = null, val onChange: (Boolean) -> Unit = {})
/** Letters without their marks, spaces and case: "deadzone" finds "Dead zone", "olu bolge" finds "Ölü bölge". */
private fun plain(s: String) = buildString { s.lowercase(java.util.Locale.ROOT).forEach { c -> when (c) { ' ', '-', '\u0307' -> {}; 'ı' -> append('i'); 'ö' -> append('o'); 'ü' -> append('u'); 'ş' -> append('s'); 'ç' -> append('c'); 'ğ' -> append('g'); else -> append(c) } } }
private fun found(text: String, q: String): Boolean {
    val t = plain(text); val k = plain(q); if (k in t) return true
    // a slip in what is looked for ("sead zone") still finds it
    if (k.length < 5) return false
    val most = if (k.length >= 9) 2 else 1
    var row = IntArray(t.length + 1)
    for (i in k.indices) { val next = IntArray(t.length + 1); next[0] = i + 1; for (j in 1..t.length) next[j] = minOf(next[j - 1] + 1, row[j] + 1, row[j - 1] + if (k[i] == t[j - 1]) 0 else 1); row = next }
    return row.min() <= most
}

/** A named slider with its value; the settings search finds it by its English or its Turkish name and shows the slider itself. */
@Composable
private fun KbSlide(en: String, trk: String, value: String, slider: @Composable () -> Unit) {
    val q = KbFind.q.trim()
    val name = tr(en, trk)
    LocalKbSearchHits.current?.let { hits -> if (q.isNotEmpty() && (found(en, q) || found(trk, q)) && hits.none { it.title == name }) hits += KbSearchHit(name, value, false, row = slider); return }
    Text("$name: $value", color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    slider()
}
private val LocalKbSearchHits = androidx.compose.runtime.compositionLocalOf<ArrayList<KbSearchHit>?> { null }

@Composable
private fun SidePreview(l: String, r: String, names: List<Pair<String, String>>) {
    @Composable fun RowScope.Part(kind: String) {
        if (kind == "none") return
        Box(Modifier.weight(.24f).fillMaxHeight().padding(2.dp).clip(RoundedCornerShape(6.dp)).background(T.sub.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
            Text(names.firstOrNull { it.first == kind }?.second.orEmpty().substringBefore(" ("), color = T.text, fontSize = 10.sp, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
    Row(Modifier.fillMaxWidth().height(70.dp).padding(vertical = 6.dp).clip(RoundedCornerShape(8.dp)).background(T.sub.copy(alpha = .08f)).padding(3.dp)) {
        Part(l)
        Column(Modifier.weight(1f).fillMaxHeight().padding(2.dp), verticalArrangement = Arrangement.SpaceEvenly) {
            repeat(4) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) { repeat(10) { Box(Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(2.dp)).background(T.sub.copy(alpha = .35f))) } } }
        }
        Part(r)
    }
}

@Composable
private fun SideToolRow(title: String, options: List<Pair<String, String>>, current: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(options.firstOrNull { it.first == current }?.second.orEmpty(), color = T.sub, fontSize = 13.sp)
    }
    if (open) com.umutk.pulse.WinAlert(onDismissRequest = { open = false }, title = { Text(title) }, text = {
        Column { options.forEach { (k, name) ->
            Row(Modifier.fillMaxWidth().clickable { onPick(k); open = false }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.PRadio(k == current, { onPick(k); open = false }); Text(name, color = T.text, modifier = Modifier.padding(start = 8.dp))
            }
        } }
    }, confirmButton = {})
}

@Composable
private fun Title(text: String) {
    Text(text, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun Switch(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val q = KbFind.q.trim()
    // while searching, a switch only reports itself when its own title matches (the section shows the matches); nothing is drawn here
    LocalKbSearchHits.current?.let { hits -> if (q.isNotEmpty() && (found(title, q) || found(sub, q)) && hits.none { it.title == title }) hits += KbSearchHit(title, sub, on, onChange = onChange); return }
    if (q.isNotEmpty() && !title.contains(q, true)) return
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = T.text, fontSize = 15.sp)
            if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 12.sp)
        }
        KbSwitch(on, onChange)
    }
}

/**
 * The switches of these settings. Material and AMOLED: a full Material 3 switch (its own track, outline and thumb, never squeezed) in the chosen switch colour,
 * white by default; the Windows and other looks keep their own toggle.
 */
@Composable
private fun KbSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    val t = T
    if (!(t.material || t.id == "amoled")) { PSwitch(on, onChange); return }
    val acc = if (KeyboardPrefs.switchAccent == 0) Look.accent.copy(alpha = 1f) else Color(KeyboardPrefs.switchAccent)
    val light = acc.luminance() > .6f
    val bgDark = t.bg.luminance() < .5f
    androidx.compose.material3.Switch(
        checked = on, onCheckedChange = onChange,
        modifier = Modifier.padding(start = 4.dp).requiredSize(52.dp, 32.dp),
        colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedTrackColor = acc, checkedThumbColor = if (light) Color.Black else Color.White, checkedIconColor = acc,
            // a white track on a light page gets a thin outline, so it is still seen
            checkedBorderColor = if (light && !bgDark) t.sub else acc,
            uncheckedTrackColor = if (bgDark) Color.Black else t.bg, uncheckedThumbColor = t.sub, uncheckedBorderColor = t.sub,
        ),
    )
}

/** The colour of the switches above: white, the look's accent, or one of a few colours. */
@Composable
private fun SwitchColorRow(save: () -> Unit) {
    if (!(T.material || T.id == "amoled")) return
    Text(tr("Switch colour", "Anahtar rengi"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(0xFFFFFFFF.toInt(), 0, 0xFF4A8FFF.toInt(), 0xFF34C759.toInt(), 0xFFB388FF.toInt(), 0xFFFF9F0A.toInt(), 0xFFFF5C8A.toInt()).forEach { v ->
            val c = if (v == 0) Look.accent.copy(alpha = 1f) else Color(v)
            val picked = KeyboardPrefs.switchAccent == v
            Box(Modifier.size(32.dp).clip(CircleShape).background(c).border(if (picked) 3.dp else 1.dp, if (picked) T.text else T.sub.copy(alpha = .5f), CircleShape)
                .clickable { KeyboardPrefs.switchAccent = v; save() }, contentAlignment = Alignment.Center) {
                if (v == 0) PIcon("palette", if (c.luminance() > .6f) Color.Black else Color.White, 16.dp)
                else if (picked) PIcon("check", if (c.luminance() > .6f) Color.Black else Color.White, 16.dp)
            }
        }
    }
}

/** A picture of a theme as the keyboard really draws it: its ground and three rows of lettered keys, the shift and delete keys in its special colour, the accent on the action key. */
@Composable
private fun ThemeTile(id: String, dark: Boolean, picked: Boolean, onClick: () -> Unit) {
    val th = KeyboardThemes.of(id, dark)
    val background = if (th.ios) {
        val colors = if (dark) {
            listOf(Color(0xFF263451), Color(0xFF46385F), Color(0xFF354D75))
        } else {
            listOf(Color(0xFFFFD978), Color(0xFFEAF2CF), Color(0xFFCBE8D1))
        }
        Modifier.background(Brush.horizontalGradient(colors))
    } else {
        Modifier.background(th.bg)
    }
    // the Turkish Q keyboard when the app speaks Turkish, the English one otherwise
    val rows = if (tr("en", "tr") == "tr") listOf("qwertyuıopğü", "asdfghjklşi", "⇧zxcvbnmöç⌫") else listOf("qwertyuiop", "asdfghjkl", "⇧zxcvbnm⌫")
    Column(Modifier.width(150.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(8.dp))
            .then(background)
            .border(2.dp, if (picked) T.text else T.sub.copy(alpha = .25f), RoundedCornerShape(8.dp)).padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (th.ios) {
                Row(Modifier.fillMaxWidth().height(11.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    listOf("kids", "boys", "girls").forEach { Text(it, color = th.text, fontSize = 6.sp, maxLines = 1) }
                }
            }
            rows.forEachIndexed { r, keys ->
                Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (r == 1) 6.dp else 0.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    keys.forEachIndexed { i, ch ->
                        val special = ch == '⇧' || ch == '⌫'
                        val action = r == 2 && i == keys.lastIndex
                        Box(Modifier.weight(if (special) 1.4f else 1f).fillMaxSize().clip(RoundedCornerShape((th.radius / 3).dp))
                            .background(if (action && !th.ios) th.accent else if (special || action) th.special else th.key), contentAlignment = Alignment.Center) {
                            Text(ch.toString(), color = if (action && !th.ios) th.onAccent else if (special || action) th.specialText else th.text, fontSize = 8.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        Text(KeyboardThemes.name(id), color = T.text, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun LayoutPreviewTile(
    title: String,
    selected: Boolean,
    kind: String,
    oneHand: String = "off",
    split: Boolean = false,
    th: KbTheme,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    val background = if (th.ios) {
        val colors = if (th.bg.red < .3f) {
            listOf(Color(0xFF263451), Color(0xFF46385F), Color(0xFF354D75))
        } else {
            listOf(Color(0xFFFFD978), Color(0xFFEAF2CF), Color(0xFFCBE8D1))
        }
        Modifier.background(Brush.horizontalGradient(colors))
    } else {
        Modifier.background(th.bg)
    }
    Column(
        Modifier.width(126.dp).clip(shape)
            .background(T.panel)
            .border(2.dp, if (selected) T.accent else T.sub.copy(alpha = .2f), shape)
            .clickable(onClick = onClick).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(7.dp))
                .then(background)
                .padding(3.dp),
        ) {
            if (kind == "gamepad") {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("▲", color = th.text, fontSize = 8.sp, lineHeight = 8.sp)
                        Text("◀ ● ▶", color = th.text, fontSize = 8.sp, lineHeight = 9.sp)
                        Text("▼", color = th.text, fontSize = 8.sp, lineHeight = 8.sp)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Y   A", color = th.text, fontSize = 8.sp, lineHeight = 12.sp)
                        Text("X   B", color = th.text, fontSize = 8.sp, lineHeight = 12.sp)
                    }
                }
            } else {
                val rows = when (kind) {
                    "phone" -> listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#"))
                    "ring" -> listOf(listOf("·1·", "·2·", "·3·"), listOf("·4·", "·5·", "·6·"), listOf("·7·", "·8·", "·9·"), listOf("⇧", "·0·", "⌫"))
                    "pc" -> listOf(listOf("Esc", "F1", "F2", "F3"), "qwertyuiop".map { it.toString() }, "asdfghjkl".map { it.toString() }, "zxcvbnm".map { it.toString() })
                    else -> listOf("qwertyuiop".map { it.toString() }, "asdfghjkl".map { it.toString() }, "zxcvbnm".map { it.toString() })
                }
                val width = if (oneHand == "off") 1f else .78f
                val alignment = when (oneHand) {
                    "left" -> Alignment.CenterStart
                    "right" -> Alignment.CenterEnd
                    else -> Alignment.Center
                }
                Column(
                    Modifier.align(alignment).fillMaxWidth(width),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    rows.forEach { row ->
                        val half = row.size / 2
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            row.take(if (split) half else row.size).forEach { label ->
                                Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(2.dp)).background(th.key), contentAlignment = Alignment.Center) {
                                    Text(label, color = th.text, fontSize = 5.sp, maxLines = 1)
                                }
                            }
                            if (split) {
                                Spacer(Modifier.width(8.dp))
                                row.drop(half).forEach { label ->
                                    Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(2.dp)).background(th.key), contentAlignment = Alignment.Center) {
                                        Text(label, color = th.text, fontSize = 5.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(title, color = if (selected) T.accent else T.text, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
    }
}

/** One colour of the custom theme: its swatch and the hue, saturation and brightness sliders. */
@Composable
private fun ColorEditor(label: String, argb: Int, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(argb, it) }
    Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)).background(Color(argb)).border(1.dp, T.sub.copy(alpha = .5f), RoundedCornerShape(6.dp)))
        Text(label, color = T.text, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
        Text("#%06X".format(argb and 0xFFFFFF), color = T.sub, fontSize = 12.sp)
    }
    if (open) {
        fun put(h: Float = hsv[0], s: Float = hsv[1], v: Float = hsv[2]) = onChange(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)) or 0xFF000000.toInt())
        PSlider(hsv[0] / 360f, { put(h = it * 360f) }, 0f..1f, onDone = {})
        PSlider(hsv[1], { put(s = it) }, 0f..1f, onDone = {})
        PSlider(hsv[2], { put(v = it) }, 0f..1f, onDone = {})
    }
}

/**
 * The selected keys in display order; drag vertically or use the arrows to reorder them.
 */
@Composable
private fun ItemPicker(all: List<Pair<String, String>>, csv: String, previewIcons: Boolean = false, onChange: (String) -> Unit) {
    val chosen = csv.split(',').filter { id -> all.any { it.first == id } }
    val cur by androidx.compose.runtime.rememberUpdatedState(chosen)
    val push by androidx.compose.runtime.rememberUpdatedState(onChange)
    var drag by remember { mutableStateOf<String?>(null) }
    var off by remember { mutableFloatStateOf(0f) }
    fun name(id: String) = all.firstOrNull { it.first == id }?.second ?: id
    // drawn as the row looks on the keyboard: one line of keys; hold a key and slide it sideways to move it, × takes it out
    val fits = chosen.size <= 10
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp))
            .background(T.text.copy(alpha = .06f)).padding(4.dp)
            .then(if (fits) Modifier else Modifier.horizontalScroll(rememberScrollState())),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        chosen.forEach { id ->
            val dragging = drag == id
            key(id) {
                var kw by remember { mutableFloatStateOf(1f) }
                Box(
                    Modifier.then(if (fits) Modifier.weight(1f) else Modifier.width(52.dp)).height(48.dp)
                        .onSizeChanged { kw = it.width.toFloat() }
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer { translationX = if (dragging) off else 0f; alpha = if (dragging) .8f else 1f; scaleX = if (dragging) 1.12f else 1f; scaleY = if (dragging) 1.12f else 1f }
                        .clip(RoundedCornerShape(6.dp)).background(if (dragging) T.accent.copy(alpha = .35f) else T.text.copy(alpha = .14f))
                        .pointerInput(id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { drag = id; off = 0f },
                                onDragEnd = { drag = null; off = 0f }, onDragCancel = { drag = null; off = 0f },
                            ) { change, d ->
                                change.consume(); off += d.x
                                val h = kw + 3.dp.toPx()
                                val l = cur; val i = l.indexOf(id)
                                if (off > h * .55f && i < l.lastIndex) { push(l.toMutableList().also { it.add(i + 1, it.removeAt(i)) }.joinToString(",")); off -= h }
                                else if (off < -h * .55f && i > 0) { push(l.toMutableList().also { it.add(i - 1, it.removeAt(i)) }.joinToString(",")); off += h }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (previewIcons) Icon(toolIcon(keyboardThemeNow(), id), null, tint = T.text, modifier = Modifier.size(20.dp))
                    else Text(name(id), color = T.text, fontSize = 11.sp, maxLines = 1, softWrap = false, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 2.dp))
                    Box(Modifier.align(Alignment.TopEnd).size(16.dp).clickable { push((chosen - id).joinToString(",")) }, contentAlignment = Alignment.Center) {
                        Text("×", color = Color(0xFFC42B1C), fontSize = 11.sp)
                    }
                }
            }
        }
        if (chosen.isEmpty()) Text("—", color = T.sub, modifier = Modifier.padding(8.dp))
    }
    val rest = all.filter { it.first !in chosen }
    if (rest.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        rest.forEach { (id, n) ->
            if (previewIcons) {
                Row(
                    Modifier.clip(RoundedCornerShape(18.dp)).background(T.panel)
                        .clickable { push((chosen + id).joinToString(",")) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(toolIcon(keyboardThemeNow(), id), null, tint = T.sub, modifier = Modifier.size(16.dp))
                    Text("+ $n", color = T.text, fontSize = 12.sp, modifier = Modifier.padding(start = 5.dp))
                }
            } else {
                PChip(false, "+ $n") { push((chosen + id).joinToString(",")) }
            }
        }
    }
}

/** The keyboard's theme as the settings draw it: the one the keyboard uses now. */
private fun keyboardThemeNow(): KbTheme = KeyboardThemes.of(KeyboardPrefs.theme, true)

/** Hold to feel the vibration at the chosen strength; it stops when the finger leaves the button. */
@Composable
private fun VibeTestButton() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Box(
        Modifier.padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(T.panel)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    vibeStart(ctx, KeyboardPrefs.hapticMs)
                    try { awaitRelease() } finally { vibeStop(ctx) }
                })
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(tr("Hold to test the vibration", "Titreşimi denemek için basılı tut"), color = T.text, fontSize = 13.sp)
    }
}

/** Keeps the phone vibrating until stopped: the chosen strength where the phone can set it, else the default strength. */
private fun vibeStart(c: Context, ms: Int) {
    val vib = c.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator ?: return
    if (!vib.hasVibrator()) return
    if (android.os.Build.VERSION.SDK_INT >= 26) {
        val amp = if (vib.hasAmplitudeControl()) (12 + ms * 5).coerceAtMost(255) else android.os.VibrationEffect.DEFAULT_AMPLITUDE
        vib.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0L, 60_000L), intArrayOf(0, amp), -1))
    } else {
        @Suppress("DEPRECATION") vib.vibrate(60_000L)
    }
}

private fun vibeStop(c: Context) {
    (c.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator)?.cancel()
}


/** A ring that fills to [f] (0..1) in the accent, with [content] in its middle. */
@Composable
private fun StatRing(f: Float, size: androidx.compose.ui.unit.Dp, stroke: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    val anim by androidx.compose.animation.core.animateFloatAsState(f, androidx.compose.animation.core.tween(900), label = "ring")
    val acc = T.accent
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val st = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val tl = androidx.compose.ui.geometry.Offset(w / 2, w / 2); val sz = androidx.compose.ui.geometry.Size(this.size.width - w, this.size.height - w)
            drawArc(acc.copy(alpha = .15f), -90f, 360f, false, tl, sz, style = st)
            drawArc(acc, -90f, 360f * anim, false, tl, sz, style = st)
        }
        content()
    }
}


/**
 * The caps of the person's own: pick a key, give it a colour (a swatch or red, green and blue) or a picture, or take a ready set (Rainbow, Sunset, Ocean, Candy, Forest, Mono, Neon)
 * that colours every key at once.
 */
@Composable
private fun CapEditor(ctx: android.content.Context, save: () -> Unit) {
    var sel by remember { mutableStateOf("a") }
    val rows = listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç")
    val own = KeyboardPrefs.capColors[sel]
    val swatches = listOf(0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF00ACC1, 0xFF1E88E5, 0xFF5E35B1, 0xFFD81B60, 0xFF6D4C41, 0xFF546E7A, 0xFF263238, 0xFFFFFFFF).map { it.toInt() }
    fun setColor(v: Int?) { KeyboardPrefs.capColors = if (v == null) KeyboardPrefs.capColors - sel else KeyboardPrefs.capColors + (sel to v); save() }
    val capPick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.GetContent()) { uri ->
        if (uri != null) runCatching {
            val f = java.io.File(ctx.filesDir, "kb_cap_" + sel.hashCode() + ".img")
            ctx.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
            KeyboardPrefs.capPics = KeyboardPrefs.capPics - sel; KeyboardPrefs.capPics = KeyboardPrefs.capPics + (sel to f.absolutePath); save()
        }
    }
    fun mixC(a: Int, b: Int, t: Float) = androidx.compose.ui.graphics.lerp(Color(a), Color(b), t.coerceIn(0f, 1f)).toArgb()
    // ready sets: each paints all the letters by their place on the board, and the special keys with the set's first colour
    val presets: List<Pair<String, (Int, Int, Int) -> Int>> = listOf(
        "Rainbow" to { r, c, _ -> Color.hsv((c * 31f + r * 20f) % 360f, .62f, .55f).toArgb() },
        "Sunset" to { r, c, n -> mixC(0xFFB5446E.toInt(), 0xFFF2994A.toInt(), (c.toFloat() / n + r * .15f)) },
        "Ocean" to { r, c, n -> mixC(0xFF0F4C75.toInt(), 0xFF1B9AAA.toInt(), (c.toFloat() / n + r * .1f)) },
        "Candy" to { r, c, _ -> if ((r + c) % 2 == 0) 0xFFD94F94.toInt() else 0xFF3FA7C9.toInt() },
        "Forest" to { r, c, n -> mixC(0xFF1B4332.toInt(), 0xFF52B788.toInt(), (c.toFloat() / n + r * .1f)) },
        "Mono" to { r, c, _ -> if ((r + c) % 2 == 0) 0xFF2B2B33.toInt() else 0xFF3C3C48.toInt() },
        "Neon" to { r, c, _ -> if ((r + c) % 2 == 0) 0xFF0A3D4D.toInt() else 0xFF4D0A3D.toInt() },
    )
    Text(tr("Key caps", "Tuş kapakları"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        presets.forEach { (name, f) ->
            Text(name, color = T.text, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(T.text.copy(alpha = .08f)).clickable {
                val m = HashMap<String, Int>()
                rows.forEachIndexed { r, row -> row.forEachIndexed { c, ch -> m[ch.toString()] = f(r, c, row.length) } }
                val special = f(0, 0, 1); m["space"] = special; m["enter"] = special; m["shift"] = special; m["delete"] = special
                KeyboardPrefs.capColors = m; save()
            }.padding(horizontal = 12.dp, vertical = 8.dp))
        }
        Text(tr("Clear all", "Hepsini temizle"), color = T.sub, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { KeyboardPrefs.capColors = emptyMap(); KeyboardPrefs.capPics = emptyMap(); save() }.padding(horizontal = 12.dp, vertical = 8.dp))
    }
    // the board in small: a tap picks the key to dress
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        (rows + listOf("")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                if (row.isEmpty()) listOf("shift", "space", "enter", "delete").forEach { key -> CapChip(key, sel == key, KeyboardPrefs.capColors[key], wide = key == "space") { sel = key } }
                else row.forEach { ch -> CapChip(ch.toString(), sel == ch.toString(), KeyboardPrefs.capColors[ch.toString()]) { sel = ch.toString() } }
            }
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        swatches.forEach { c -> Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(Color(c)).border(if (own == c) 2.dp else 1.dp, if (own == c) T.accent else T.text.copy(alpha = .2f), RoundedCornerShape(8.dp)).clickable { setColor(c) }) }
    }
    val cur = own ?: 0xFF303038.toInt()
    listOf(Triple(tr("Red", "Kırmızı"), 16, Color(0xFFFF5252)), Triple(tr("Green", "Yeşil"), 8, Color(0xFF52FF7A)), Triple(tr("Blue", "Mavi"), 0, Color(0xFF5290FF))).forEach { (name, shift, _) ->
        Text("$name: ${(cur shr shift) and 255}", color = T.sub, fontSize = 12.sp)
        PSlider(((cur shr shift) and 255) / 255f, { v -> setColor((0xFF shl 24) or ((cur and (255 shl shift).inv()) or ((v * 255f).roundToInt().coerceIn(0, 255) shl shift))) }, 0f..1f, onDone = { })
    }
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Picture on this key", "Bu tuşta resim"), color = T.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(tr("Choose", "Seç"), color = T.accent, fontSize = 14.sp, modifier = Modifier.clickable { capPick.launch("image/*") }.padding(8.dp))
        if (KeyboardPrefs.capPics.containsKey(sel)) Text(tr("Remove", "Kaldır"), color = T.sub, fontSize = 14.sp, modifier = Modifier.clickable { KeyboardPrefs.capPics = KeyboardPrefs.capPics - sel; save() }.padding(8.dp))
        if (own != null) Text(tr("Colour off", "Rengi kaldır"), color = T.sub, fontSize = 14.sp, modifier = Modifier.clickable { setColor(null) }.padding(8.dp))
    }
}

@Composable
private fun CapChip(label: String, selected: Boolean, color: Int?, wide: Boolean = false, onClick: () -> Unit) {
    val sh = RoundedCornerShape(6.dp)
    Box(Modifier.size(width = if (wide) 84.dp else 26.dp, height = 30.dp).clip(sh).background(color?.let { Color(it) } ?: T.text.copy(alpha = .08f)).border(if (selected) 2.dp else 1.dp, if (selected) T.accent else T.text.copy(alpha = .15f), sh).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(if (label.length == 1) label else label.take(3), color = if (color != null && Color(color).luminance() > .55f) Color.Black else T.text, fontSize = if (label.length == 1) 13.sp else 10.sp, maxLines = 1)
    }
}

/** The person's own letter layouts: pick one, make a new one, edit, import a layout file, share one. */
@Composable
private fun LayoutsBlock(save: () -> Unit) {
    val ctx = LocalContext.current
    var rev by remember { mutableStateOf(0) }
    val base = KeyboardPrefs.langList().first()
    val list = remember(rev, KeyboardPrefs.layoutRev) { KbCustomLayouts.all(ctx).filter { it.base == base } }
    val active = remember(rev, KeyboardPrefs.layoutRev) { KbCustomLayouts.activeId(ctx, base) }
    val presets = if (base == "tr") listOf(
        Triple("Turkish F", "fgğıodrnhpqw\nuieaütkmlyş\njövcçzsbx", base),
    ) else listOf(
        Triple("AZERTY", "azertyuiop\nqsdfghjklm\nwxcvbn", base),
        Triple("QWERTZ", "qwertzuiop\nasdfghjkl\nyxcvbnm", base),
        Triple("Dvorak", "pyfgcrl\naoeuidhtns\nqjkxbmwvz", base),
        Triple("Colemak", "qwfpgjluy\narstdhneio\nzxcvbkm", base),
    )
    var editId by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri ->
        if (uri != null) {
            val t = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull().orEmpty()
            val l = KbCustomLayouts.parse(t, uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Layout")
            if (l == null) note = tr("No letter rows found in that file", "Dosyada harf satırı bulunamadı")
            else { KbCustomLayouts.save(ctx, null, l.name, l.base, l.rows); note = tr("Imported: ", "İçe aktarıldı: ") + l.name; rev++; save() }
        }
    }
    Text(tr("Letter layout", "Harf düzeni"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PChip(active == null, tr("Standard", "Standart")) { KbCustomLayouts.use(ctx, base, null); rev++; save() }
        list.forEach { l -> PChip(active == l.id, l.name) { KbCustomLayouts.use(ctx, base, l.id); rev++; save() } }
        presets.forEach { (presetName, rows, presetBase) ->
            val saved = list.firstOrNull { it.name == presetName }
            PChip(saved != null && active == saved.id, presetName) {
                val layout = saved ?: KbCustomLayouts.save(ctx, null, presetName, presetBase, rows.lines())
                KbCustomLayouts.use(ctx, presetBase, layout.id)
                rev++
                save()
            }
        }
        PChip(false, "+ " + tr("New", "Yeni")) { editId = null; name = ""; text = KeyboardLayouts.lang(base).rows.joinToString("\n"); editing = true }
        PChip(false, tr("Import", "İçe aktar")) { pick.launch(arrayOf("text/*", "application/octet-stream")) }
    }
    val cur = list.firstOrNull { it.id == active }
    if (cur != null && !editing) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PChip(false, tr("Edit", "Düzenle")) { editId = cur.id; name = cur.name; text = cur.rows.joinToString("\n"); editing = true }
        PChip(false, tr("Share", "Paylaş")) {
            runCatching { ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, KbCustomLayouts.export(cur)), null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        PChip(false, tr("Delete", "Sil")) { KbCustomLayouts.delete(ctx, cur.id); rev++; save() }
    }
    if (editing) {
        PField(name, { name = it }, tr("Layout name", "Düzen adı"), Modifier.fillMaxWidth())
        PField(text, { text = it }, tr("One row of letters per line", "Her satıra bir harf sırası"), Modifier.fillMaxWidth())
        // the keys as they will look
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            text.lines().filter { it.isNotBlank() }.take(5).forEach { r ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    KbCustomLayouts.keysOf(r).take(14).forEach { k ->
                        Box(Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(5.dp)).background(T.text.copy(alpha = .12f)), contentAlignment = Alignment.Center) { Text(k, color = T.text, fontSize = 12.sp) }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Save", "Kaydet"), compact = true) {
                val rows = text.lines().filter { it.isNotBlank() }
                if (rows.isEmpty() || rows.any { KbCustomLayouts.keysOf(it).size > 14 }) note = tr("Up to 14 keys a row, at least one row", "Satır başına en çok 14 tuş, en az bir satır")
                else { KbCustomLayouts.save(ctx, editId, name, base, rows); editing = false; note = ""; rev++; save() }
            }
            PButton(tr("Cancel", "Vazgeç"), compact = true) { editing = false; note = "" }
        }
    }
    if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp)
}

/** What the keyboard costs: memory, processor time, how long the suggestion bar and a field opening take, and the battery lines Android keeps. */
@Composable
internal fun KbPerfCard() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf<List<KbPerf.Row>>(emptyList()) }
    var battery by remember { mutableStateOf<String?>(null) }
    var mem by remember { mutableIntStateOf(0) }
    var cpu by remember { mutableStateOf(0f) }
    LaunchedEffect(tick) {
        rows = KbPerf.rows(ctx); mem = KbPerf.memoryMb(); cpu = KbPerf.cpuSeconds()
        battery = withContext(Dispatchers.IO) { KbPerf.batteryLines(ctx) }
    }
    val names = mapOf("bar" to tr("Suggestion bar", "Öneri çubuğu"), "open" to tr("Field opens", "Alan açılışı"))
    @Composable fun line(a: String, b: String) = Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(a, color = T.sub, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(b, color = T.text, fontSize = 13.sp)
    }
    line(tr("Memory", "Bellek"), "$mem MB")
    line(tr("Processor time", "İşlemci süresi"), "%.1f s".format(java.util.Locale.US, cpu))
    rows.forEach { r ->
        line(names[r.what] ?: r.what, "%.1f ms  ·  max %d  ·  >16 ms: %d/%d".format(java.util.Locale.US, r.avg, r.worst, r.slow, r.n))
    }
    Text(battery ?: tr("Battery lines need root or Shizuku", "Pil satırları için root veya Shizuku gerekir"), color = T.sub, fontSize = 11.sp,
        fontFamily = if (battery != null) androidx.compose.ui.text.font.FontFamily.Monospace else null, modifier = Modifier.padding(top = 6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
        PButton(tr("Refresh", "Yenile")) { tick++ }
        PButton(tr("Reset", "Sıfırla")) { KbPerf.reset(ctx); tick++ }
    }
}


/** Narrowed keys: each letter with how much of its two side edges belongs to the keys beside it (0 = its whole width). */
@androidx.compose.runtime.Composable
private fun KeyShrinkEditor(save: () -> Unit) {
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.fillMaxWidth()) {
        Row(androidx.compose.ui.Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            com.umutk.pulse.PIcon("touch", com.umutk.pulse.T.sub, 20.dp)
            androidx.compose.material3.Text(tr("Key touch areas", "Tuş dokunma alanları"), color = com.umutk.pulse.T.text, fontSize = 15.sp, modifier = androidx.compose.ui.Modifier.weight(1f).padding(start = 12.dp))
            androidx.compose.material3.Text(KeyboardPrefs.keyShrink.filterValues { it > 0 }.keys.joinToString(" "), color = com.umutk.pulse.T.sub, fontSize = 13.sp)
            com.umutk.pulse.PIcon("chevron", com.umutk.pulse.T.sub, 20.dp, androidx.compose.ui.Modifier.graphicsLayer { rotationZ = if (open) 180f else 0f })
        }
        if (open) {
            KeyboardPrefs.keyShrink.toSortedMap().forEach { (k, v) ->
                val vv = KeyboardPrefs.keyShrinkV[k] ?: 0
                Row(androidx.compose.ui.Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    androidx.compose.material3.Text(k, color = com.umutk.pulse.T.text, fontSize = 18.sp, modifier = androidx.compose.ui.Modifier.width(32.dp))
                    androidx.compose.material3.Text("↔ %$v   ↕ %$vv", color = com.umutk.pulse.T.sub, fontSize = 13.sp, modifier = androidx.compose.ui.Modifier.weight(1f))
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(36.dp).clickable { KeyboardPrefs.keyShrink = KeyboardPrefs.keyShrink - k; KeyboardPrefs.keyShrinkV = KeyboardPrefs.keyShrinkV - k; save() }, contentAlignment = androidx.compose.ui.Alignment.Center) { com.umutk.pulse.PIcon("close", com.umutk.pulse.T.sub, 18.dp) }
                }
                KeyShrinkPreview(k, v, vv)
            }
            androidx.compose.runtime.LaunchedEffect(KeyboardPrefs.keyShrink, KeyboardPrefs.keyShrinkV) { kotlinx.coroutines.delay(400); save() }
            var add by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                androidx.compose.material3.OutlinedTextField(add, { add = it.takeLast(1).lowercase() }, singleLine = true, modifier = androidx.compose.ui.Modifier.width(80.dp))
                androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.width(8.dp))
                com.umutk.pulse.PButton(tr("Add", "Ekle")) { if (add.isNotBlank() && add[0].isLetter()) { KeyboardPrefs.keyShrink = KeyboardPrefs.keyShrink + (add to 25); add = ""; save() } }
            }
        }
    }
}

/** The key among its neighbours (left, right, above, below): the parts of the key that belong to a neighbour are drawn in that neighbour's colour, live as the sliders move. */
@androidx.compose.runtime.Composable
private fun KeyShrinkPreview(k: String, pct: Int, pctV: Int = 0) {
    val rows = listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç")
    val ri = rows.indexOfFirst { k in it }.takeIf { it >= 0 } ?: return
    val row = rows[ri]
    val i = row.indexOf(k)
    val left = row.getOrNull(i - 1)?.toString(); val right = row.getOrNull(i + 1)?.toString()
    // above and below: the letter at the same place in the next rows (rows are shifted half a key, the nearest is taken)
    fun near(r: String?): String? = r?.let { it.getOrNull(((i + .5f) * it.length / row.length).toInt().coerceIn(0, it.length - 1))?.toString() }
    val up = near(rows.getOrNull(ri - 1)); val down = near(rows.getOrNull(ri + 1))
    val ink = com.umutk.pulse.T.text; val sub = com.umutk.pulse.T.sub
    val cL = Color(0xFF4F8EF7); val cR = Color(0xFFF7A24F); val cU = Color(0xFF55C27A); val cD = Color(0xFFC76BE0); val keyBg = sub.copy(alpha = .14f)
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
    val f = (pct / 100f).coerceIn(0f, .45f); val fv = (pctV / 100f).coerceIn(0f, .45f)
    @androidx.compose.runtime.Composable
    fun cell(label: String?, tint: Color?, m: androidx.compose.ui.Modifier) = androidx.compose.foundation.layout.Box(m.fillMaxHeight().clip(shape).background(if (label == null) Color.Transparent else (tint?.copy(alpha = .30f) ?: keyBg)), contentAlignment = androidx.compose.ui.Alignment.Center) {
        if (label != null) androidx.compose.material3.Text(label, color = ink, fontSize = 15.sp)
    }
    androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.fillMaxWidth().padding(start = 32.dp, end = 44.dp, top = 2.dp, bottom = 8.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
        if (up != null) Row(androidx.compose.ui.Modifier.fillMaxWidth().height(30.dp)) {
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.weight(1f)); cell(up, if (fv > 0f) cU else null, androidx.compose.ui.Modifier.weight(1f).padding(horizontal = 2.dp)); androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.weight(1f))
        }
        Row(androidx.compose.ui.Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
            cell(left, if (left != null) cL else null, androidx.compose.ui.Modifier.weight(1f))
            // the key's edges are dragged in or out: the part between the finger and the nearest edge goes to that neighbour
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.weight(1f).fillMaxHeight().clip(shape).background(keyBg).pointerInput(k) {
                var axisH = true
                fun setAt(p: androidx.compose.ui.geometry.Offset) {
                    val w = size.width.toFloat().coerceAtLeast(1f); val h = size.height.toFloat().coerceAtLeast(1f)
                    if (axisH) { val d = minOf(p.x, w - p.x).coerceAtLeast(0f) / w; KeyboardPrefs.keyShrink = KeyboardPrefs.keyShrink + (k to (d * 100).toInt().coerceIn(0, 45)) }
                    else { val d = minOf(p.y, h - p.y).coerceAtLeast(0f) / h; KeyboardPrefs.keyShrinkV = KeyboardPrefs.keyShrinkV + (k to (d * 100).toInt().coerceIn(0, 45)) }
                }
                detectDragGestures(onDragStart = { p ->
                    val w = size.width.toFloat(); val h = size.height.toFloat()
                    // the edge the finger starts nearest to (as a share of the key's own size) picks the axis
                    axisH = minOf(p.x, w - p.x) / w <= minOf(p.y, h - p.y) / h
                }) { c, _ -> c.consume(); setAt(c.position) }
            }) {
                Row(androidx.compose.ui.Modifier.fillMaxSize()) {
                    if (left != null && f > 0f) androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.weight(f).fillMaxHeight().background(cL.copy(alpha = .30f)))
                    androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.weight((1f - (if (left != null) f else 0f) - (if (right != null) f else 0f)).coerceAtLeast(.1f)).fillMaxHeight()) {
                        if (up != null && fv > 0f) androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxWidth().weight(fv).background(cU.copy(alpha = .30f)))
                        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxWidth().weight((1f - (if (up != null) fv else 0f) - (if (down != null) fv else 0f)).coerceAtLeast(.1f)), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            androidx.compose.material3.Text(k, color = ink, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                        }
                        if (down != null && fv > 0f) androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxWidth().weight(fv).background(cD.copy(alpha = .30f)))
                    }
                    if (right != null && f > 0f) androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.weight(f).fillMaxHeight().background(cR.copy(alpha = .30f)))
                }
            }
            cell(right, if (right != null) cR else null, androidx.compose.ui.Modifier.weight(1f))
        }
        if (down != null) Row(androidx.compose.ui.Modifier.fillMaxWidth().height(30.dp)) {
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.weight(1f)); cell(down, if (fv > 0f) cD else null, androidx.compose.ui.Modifier.weight(1f).padding(horizontal = 2.dp)); androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.weight(1f))
        }
    }
}
