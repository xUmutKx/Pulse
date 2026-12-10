package com.umutk.pulse.extras.music

import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import com.umutk.pulse.extras.ui.FlatSection
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import com.umutk.pulse.extras.music.stats.MusicStats
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.SetPickDialog
import com.umutk.pulse.extras.music.poweramp.LineChoice
import com.umutk.pulse.extras.music.poweramp.PlayerBgPicker
import com.umutk.pulse.extras.music.poweramp.PowerampLineAction
import com.umutk.pulse.extras.ui.SettingsSection
import com.umutk.pulse.extras.ui.SliderRow
import com.umutk.pulse.extras.ui.SwitchRow
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import kotlinx.coroutines.launch

/** Which player's own section is shown. */
enum class SettingsFor { MATERIAL, POWERAMP, WINAMP, WMP }

/**
 * Settings shared by every player (sound, library, playback, lyrics) plus the section of the player that is active
 * (Poweramp: skin gallery, Winamp: skin strip). Every change is saved at once and pushed to the engine.
 */
@Composable
fun MusicSettingsSections(engine: MusicPlayerEngine, which: SettingsFor, onRescan: suspend () -> Unit, extra: @Composable () -> Unit = {}, onCat: (Boolean) -> Unit = {}, catContent: @Composable (String) -> Unit = {}) {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    // the settings are grouped like Poweramp's: a list of categories with icons, each opening its own rows
    var cat by remember { mutableStateOf("") }
    // every category opens with its groups closed (the groups of one category must not keep the open state of the one before)
    com.umutk.pulse.extras.ui.SectionReset.epoch = remember(cat) { com.umutk.pulse.extras.ui.SectionReset.next() }
    // a search over every setting of every category: the matching rows are listed (each switch and slider whose name holds the text)
    var q by remember { mutableStateOf("") }
    androidx.activity.compose.BackHandler(cat.isNotEmpty() || q.isNotEmpty()) { if (cat.isNotEmpty()) cat = "" else q = "" }
    androidx.compose.runtime.LaunchedEffect(cat) { onCat(cat.isNotEmpty()) }
    if (cat.isEmpty()) {
        com.umutk.pulse.PField(q, { q = it }, tr("Search settings", "Ayarlarda ara"), Modifier.fillMaxWidth().padding(bottom = 6.dp))
        val qq = q.trim()
        if (qq.isEmpty()) { SettingsIndex(which) { cat = it }; extra(); return }
        // the categories whose name matches first, then every matching setting
        SettingsIndex(which, qq) { cat = it }
        androidx.compose.runtime.CompositionLocalProvider(com.umutk.pulse.extras.ui.LocalSetQuery provides qq) {
            settingCats(which).forEach { k -> key(k.key) { MusicSettingsBody(engine, which, onRescan, k.key, searching = true) } }
        }
        return
    }
    SettingsCategoryHeader(cat) { cat = "" }
    catContent(cat)
    MusicSettingsBody(engine, which, onRescan, cat, searching = false)
}

/** The rows of one category (or, while searching, its rows that match the text). */
@Composable
private fun MusicSettingsBody(engine: MusicPlayerEngine, which: SettingsFor, onRescan: suspend () -> Unit, cat: String, searching: Boolean) {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    fun push() = engine.reloadSettings()
    var preamp by remember { mutableIntStateOf(MusicSettings.preamp(c)) }
    var rg by remember { mutableIntStateOf(MusicSettings.replayGain(c)) }
    var rgFb by remember { mutableIntStateOf(MusicSettings.rgFallback(c)) }
    var xfade by remember { mutableIntStateOf(MusicSettings.crossfade(c)) }
    var skipSil by remember { mutableStateOf(MusicSettings.skipSilence(c)) }
    var speed by remember { mutableFloatStateOf(MusicSettings.speed(c)) }
    var pitch by remember { mutableStateOf(MusicSettings.pitchFollows(c)) }
    var bass by remember { mutableIntStateOf(engine.equalizer.bassBoost) }
    var virt by remember { mutableIntStateOf(engine.equalizer.virtualizer) }

    if (cat == "audio") FlatSection(tr("Sound", "Ses")) {
        SliderRow("${tr("Pre-amp", "Ön yükseltici")}  ${if (preamp > 0) "+" else ""}$preamp dB", preamp.toFloat(), -12f..12f) { preamp = it.toInt(); MusicSettings.setPreamp(c, preamp); push() }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(tr("Off", "Kapalı"), "ReplayGain", tr("Album", "Albüm")).forEachIndexed { i, l -> PChip(rg == i, l) { rg = i; MusicSettings.setReplayGain(c, i); push() } }
        }
        if (rg > 0) SliderRow("${tr("Untagged files", "Etiketsiz dosyalar")}  $rgFb dB", rgFb.toFloat(), -15f..0f) { rgFb = it.toInt(); MusicSettings.setRgFallback(c, rgFb); push() }
        FadeCurve(xfade) { xfade = it; MusicSettings.setCrossfade(c, it); push() }
        var soft by remember { mutableStateOf(MusicSettings.softFade(c)) }
        SwitchRow(tr("Fade in and out on play and pause", "Oynat ve duraklatta yumuşak geçiş"), soft) { soft = it; MusicSettings.setSoftFade(c, it) }
        var amix by remember { mutableStateOf(AutoMix.on(c)) }
        SwitchRow(tr("Automix (beat-matched DJ transitions)", "Automix (vuruşa denk DJ geçişleri)"), amix) { amix = it; AutoMix.setOn(c, it); push() }
        SwitchRow(tr("Skip silence", "Sessizliği atla"), skipSil) { skipSil = it; MusicSettings.setSkipSilence(c, it); push() }
        var onl by remember { mutableStateOf(MusicSettings.onlineSearch(c)) }
        SwitchRow(tr("YouTube Music and Spotify in the search (after the songs on the phone)", "Aramada YouTube Music ve Spotify (telefondaki şarkılardan sonra)"), onl) { onl = it; MusicSettings.setOnlineSearch(c, it) }
        var aiLy by remember { mutableStateOf(MusicSettings.aiLyrics(c)) }
        SwitchRow(tr("AI lyrics for songs without lyrics (Pulse AI, on the phone)", "Sözü olmayan şarkılara yapay zekâ ile söz (Pulse AI, telefonda)"), aiLy) { aiLy = it; MusicSettings.setAiLyrics(c, it) }
        SliderRow("${tr("Speed", "Hız")}  ${"%.2f".format(speed)}x", speed, .5f..2f) { speed = (Math.round(it * 20) / 20f); MusicSettings.setSpeed(c, speed); push() }
        SwitchRow(tr("Pitch follows speed", "Ton hızı izler"), pitch) { pitch = it; MusicSettings.setPitchFollows(c, it); push() }
        if (engine.equalizer.bassSupported) SliderRow(tr("Bass boost", "Bas güçlendirme"), bass.toFloat(), 0f..1000f) { bass = it.toInt(); engine.equalizer.setBassBoost(bass); engine.equalizer.save(c) }
        if (engine.equalizer.virtualizerSupported) SliderRow(tr("Virtualizer", "Sanallaştırıcı"), virt.toFloat(), 0f..1000f) { virt = it.toInt(); engine.equalizer.setVirtualizer(virt); engine.equalizer.save(c) }
    }

    var minSec by remember { mutableIntStateOf(MusicSettings.minSeconds(c)) }
    var hidden by remember { mutableStateOf(MusicSettings.showHidden(c)) }
    var excluded by remember { mutableStateOf(MusicSettings.excluded(c).sorted()) }
    var newDir by remember { mutableStateOf("") }
    if (cat == "library") FlatSection(tr("Library", "Kütüphane")) {
        SliderRow("${tr("Shortest track", "En kısa parça")}  $minSec s", minSec.toFloat(), 0f..120f) { minSec = it.toInt(); MusicSettings.setMinSeconds(c, minSec) }
        SwitchRow(tr("Hidden folders", "Gizli klasörler"), hidden) { hidden = it; MusicSettings.setShowHidden(c, it) }
        excluded.forEach { d ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(d, color = T.sub, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                Box(Modifier.size(36.dp).clickable { excluded = excluded - d; MusicSettings.setExcluded(c, excluded.toSet()) }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 18.dp) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).padding(vertical = 6.dp)) {
                if (newDir.isEmpty()) Text("/storage/emulated/0/…", color = T.sub, fontSize = 13.sp)
                BasicTextField(newDir, { newDir = it }, singleLine = true, textStyle = TextStyle(color = T.text, fontSize = 14.sp), cursorBrush = SolidColor(T.text), modifier = Modifier.fillMaxWidth())
            }
            Box(Modifier.size(40.dp).clickable {
                val d = newDir.trim().trimEnd('/')
                if (d.startsWith("/")) { excluded = (excluded + d).distinct().sorted(); MusicSettings.setExcluded(c, excluded.toSet()); newDir = "" }
            }, contentAlignment = Alignment.Center) { PIcon("newfolder", T.text, 22.dp) }
            Box(Modifier.size(40.dp).clickable { scope.launch { onRescan() } }, contentAlignment = Alignment.Center) { PIcon("rotate", T.text, 22.dp) }
        }
    }

    // a Poweramp backup: playlists, ratings, play counts and the cover pictures come in by themselves
    var embedCovers by remember { mutableStateOf(false) }
    var importNote by remember { mutableStateOf("") }
    val doImport: (android.net.Uri) -> Unit = { uri ->
        scope.launch {
            importNote = tr("Reading the backup…", "Yedek okunuyor…")
            if (MusicLibrary.tracks.value.isEmpty()) { importNote = tr("The library is empty: scan the music first, then load the backup", "Kütüphane boş: önce müziği tara, sonra yedeği yükle"); return@launch }
            val r = runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PowerampImport.run(c, uri, MusicLibrary.tracks.value, embedCovers) } }
            importNote = r.getOrNull()?.let { x ->
                tr("${x.playlists} playlists, ${x.ratings} ratings, ${x.plays} play counts, ${x.covers} covers, ${x.artists} artist pictures" + (if (embedCovers) " (${x.embedded} written into files)" else "") +
                    (if (x.missing > 0) "; the rest was saved; ${x.missing} songs of the backup were not found on this phone, e.g. ${x.missingNames.joinToString(", ")}" else ""),
                    "${x.playlists} çalma listesi, ${x.ratings} puan, ${x.plays} dinlenme sayısı, ${x.covers} kapak, ${x.artists} sanatçı resmi" + (if (embedCovers) " (${x.embedded} dosyaya yazıldı)" else "") +
                    (if (x.missing > 0) "; kalanlar kaydedildi; yedekteki ${x.missing} şarkı bu telefonda bulunamadı, örn. ${x.missingNames.joinToString(", ")}" else ""))
            } ?: tr("The backup could not be read", "Yedek okunamadı")
        }
    }
    // the album_art / artist_art folders of Poweramp, picked as a folder: covers by "Artist - Title.jpg", artist pictures by "Artist.jpg"
    val pickPics = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) scope.launch {
            if (MusicLibrary.tracks.value.isEmpty()) { importNote = tr("The library is empty: scan the music first", "Kütüphane boş: önce müziği tara"); return@launch }
            importNote = tr("Reading the pictures…", "Resimler okunuyor…")
            val r = runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PowerampImport.pictures(c, tree, MusicLibrary.tracks.value, embedCovers) } }
            importNote = r.getOrNull()?.let { (cv, ar, em) -> tr("$cv covers, $ar artist pictures" + (if (embedCovers) " ($em written into files)" else "") + (if (PowerampImport.unmatched.isNotEmpty()) "; no song found for e.g. " + PowerampImport.unmatched.joinToString(" | ") else ""),
                "$cv kapak, $ar sanatçı resmi" + (if (embedCovers) " ($em dosyaya yazıldı)" else "") + (if (PowerampImport.unmatched.isNotEmpty()) "; şunlar için şarkı bulunamadı: " + PowerampImport.unmatched.joinToString(" | ") else "")) }
                ?: (tr("The pictures could not be read", "Resimler okunamadı") + (r.exceptionOrNull()?.let { ": " + (it.message ?: it.javaClass.simpleName) } ?: ""))
        }
    }
    val pickBackup = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri -> if (uri != null) doImport(uri) }
    // the backup files found on the phone: the system picker does not always show a file of this unknown kind
    val found by androidx.compose.runtime.produceState(emptyList<java.io.File>(), cat) {
        value = if (cat != "library") emptyList() else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            (java.io.File(c.filesDir, "pa_backups").listFiles()?.filter { it.isFile }.orEmpty()) + runCatching { android.os.Environment.getExternalStorageDirectory().walkTopDown().maxDepth(4).onEnter { !it.name.startsWith(".") || it.name == ".poweramp" }.filter { it.isFile && it.name.endsWith(".poweramp-backup") }.sortedByDescending { it.lastModified() }.take(8).toList() }.getOrDefault(emptyList())
        }
    }
    val exportBackup = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            importNote = tr("Writing the backup…", "Yedek yazılıyor…")
            val r = runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PowerampImport.export(c, uri) } }
            importNote = r.getOrNull()?.let { (l, n) -> tr("Saved: $l playlists, $n songs with a rating or plays", "Kaydedildi: $l çalma listesi, puanlı ya da dinlenmiş $n şarkı") } ?: tr("The backup could not be written", "Yedek yazılamadı")
        }
    }
    // Pulse's own backup: the favourites and the stars; loading one asks before they are added
    var pulseAsk by remember { mutableStateOf<String?>(null) }
    val savePulse = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val r = runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { c.contentResolver.openOutputStream(uri)?.use { it.write(MusicStats.backupJson(c).toByteArray()) } } }
            importNote = if (r.isSuccess) tr("Pulse backup saved", "Pulse yedeği kaydedildi") else tr("The backup could not be written", "Yedek yazılamadı")
        }
    }
    val loadPulse = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val text = runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { c.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } } }.getOrNull()
            if (text == null || !text.contains("pulse_backup")) importNote = tr("This is not a Pulse backup", "Bu bir Pulse yedeği değil")
            else pulseAsk = text
        }
    }
    pulseAsk?.let { json ->
        val (fv, rt) = MusicStats.backupCounts(json)
        WinAlert(
            onDismissRequest = { pulseAsk = null },
            title = { Text(tr("Add them back?", "Geri eklensin mi?"), color = T.text) },
            text = { Text(tr("The backup has $fv favourites and $rt stars. Add them to this phone? What is already set stays.",
                "Yedekte $fv favori ve $rt yıldız var. Bu telefona eklensin mi? Zaten ayarlı olanlar kalır."), color = T.text, fontSize = 14.sp) },
            confirmButton = { PButton(tr("Add", "Ekle"), onClick = { MusicStats.restoreJson(c, json); importNote = tr("Added from the backup", "Yedekten eklendi"); pulseAsk = null }) },
            dismissButton = { PButton(tr("No", "Hayır"), onClick = { pulseAsk = null }) },
        )
    }
    if (cat == "library") FlatSection(tr("Pulse backup", "Pulse yedeği")) {
        Row(Modifier.fillMaxWidth().clickable { savePulse.launch("Pulse-favourites-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + ".json") }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("save", T.text, 22.dp)
            Text(tr("Save favourites and stars", "Favoriler ve yıldızları kaydet"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        }
        Row(Modifier.fillMaxWidth().clickable { loadPulse.launch(arrayOf("application/json", "*/*")) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("download", T.text, 22.dp)
            Text(tr("Load a Pulse backup", "Pulse yedeğini yükle"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        }
    }
    if (cat == "library") FlatSection(tr("Poweramp backup", "Poweramp yedeği")) {
        SwitchRow(tr("Write covers into the songs too (MP3)", "Kapakları şarkıların kendisine de yaz (MP3)"), embedCovers) { embedCovers = it }
        Row(Modifier.fillMaxWidth().clickable { pickBackup.launch(arrayOf("*/*")) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("download", T.text, 22.dp)
            Text(tr("Load a .poweramp-backup", ".poweramp-backup yükle"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        }
        Row(Modifier.fillMaxWidth().clickable { pickPics.launch(null) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("image", T.text, 22.dp)
            Text(tr("Load album_art / artist_art pictures (folder)", "album_art / artist_art resimlerini yükle (klasör)"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        }
        found.forEach { f ->
            Row(Modifier.fillMaxWidth().clickable { doImport(android.net.Uri.fromFile(f)) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("document", T.sub, 20.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(f.name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(f.parent.orEmpty().removePrefix(android.os.Environment.getExternalStorageDirectory().path), color = T.sub, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
        Row(Modifier.fillMaxWidth().clickable { exportBackup.launch("Pulse-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + ".poweramp-backup") }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("save", T.text, 22.dp)
            Text(tr("Save a .poweramp-backup", ".poweramp-backup olarak kaydet"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        }
        // straight from the installed Poweramp (root): all the ratings and play counts and the album_art pictures, no backup file needed
        Row(Modifier.fillMaxWidth().clickable {
            scope.launch {
                if (MusicLibrary.tracks.value.isEmpty()) { importNote = tr("The library is empty: scan the music first", "Kütüphane boş: önce müziği tara"); return@launch }
                importNote = tr("Reading Poweramp…", "Poweramp okunuyor…")
                val r = runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PowerampImport.direct(c, MusicLibrary.tracks.value, embedCovers) } }
                importNote = r.getOrNull()?.let { x ->
                    tr("${x.ratings} ratings, ${x.plays} play counts, ${x.covers} covers",
                        "${x.ratings} puan, ${x.plays} dinlenme sayısı, ${x.covers} kapak") + (if (x.ratings == 0 && x.plays == 0 && PowerampImport.lastError.isNotBlank()) ": " + PowerampImport.lastError else "")
                } ?: tr("Poweramp's data could not be read (needs root and Poweramp installed)", "Poweramp verisi okunamadı (root ve Poweramp gerekir)") + (r.exceptionOrNull()?.let { ": " + (it.message ?: it.javaClass.simpleName) } ?: PowerampImport.lastError.let { if (it.isBlank()) "" else ": $it" })
            }
        }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("phone", T.text, 22.dp)
            Text(tr("Import from Poweramp (root)", "Poweramp'tan doğrudan al (root)"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        }
        if (importNote.isNotEmpty()) Text(importNote, color = T.sub, fontSize = 12.sp)
    }

    var resume by remember { mutableStateOf(MusicSettings.resume(c)) }
    var screenOn by remember { mutableStateOf(MusicSettings.keepScreenOn(c)) }
    var stats by remember { mutableStateOf(MusicSettings.countStats(c)) }
    var nArt by remember { mutableStateOf(MusicSettings.notificationArt(c)) }
    var lyricsFont by remember { mutableIntStateOf(MusicSettings.lyricsFont(c)) }
    var coverSwipe by remember { mutableStateOf(CoverGestures.swipeChangesTrack(c)) }
    var realWave by remember { mutableStateOf(MusicSettings.realWave(c)) }
    var blended by remember { mutableStateOf(com.umutk.pulse.extras.music.poweramp.PowerampPrefs.blended(c)) }
    var twoRows by remember { mutableStateOf(com.umutk.pulse.extras.music.poweramp.PowerampPrefs.twoRows(c)) }
    var wmp12 by remember { mutableStateOf(c.getSharedPreferences("music_hub", android.content.Context.MODE_PRIVATE).getBoolean("wmp12", true)) }
    var blendBlur by remember { mutableStateOf(com.umutk.pulse.extras.music.poweramp.PowerampPrefs.blendBlur(c)) }
    var onlineCovers by remember { mutableStateOf(MusicSettings.onlineCovers(c)) }
    var onlineTags by remember { mutableStateOf(MusicSettings.onlineTags(c)) }
    var btAuto by remember { mutableStateOf(BluetoothAutoplay.enabled(c)) }
    val askBt = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    if (cat in setOf("library", "look", "art", "bt", "misc", "audio")) FlatSection(tr("Playback", "Çalma")) {
        if (cat == "library") SwitchRow(tr("Resume last queue", "Son kuyruğa devam"), resume) { resume = it; MusicSettings.setResume(c, it) }
        if (cat == "library") com.umutk.pulse.features.WebEngineRow()
        if (cat == "look") SwitchRow(tr("Swipe cover to change track", "Kapakta kaydırarak parça değiştir"), coverSwipe) { coverSwipe = it; CoverGestures.setSwipeChangesTrack(c, it) }
        if (cat == "look") SwitchRow(tr("Real waveform on the wave seek bar (analyses each song once)", "Dalga çubuğunda gerçek dalga biçimi (her şarkıyı bir kez çözümler)"), realWave) { realWave = it; MusicSettings.setRealWave(c, it) }
        if (cat == "look") SwitchRow(tr("Blended cover (Poweramp look)", "Karışık kapak (Poweramp görünümü)"), blended) { blended = it; com.umutk.pulse.extras.music.poweramp.PowerampPrefs.setBlended(c, it) }
        if (cat == "look" && blended) SliderRow("${tr("Blur strength (cover and lyrics)", "Bulanıklık gücü (kapak ve sözler)")}  $blendBlur", blendBlur.toFloat(), 10f..90f) { blendBlur = it.toInt(); com.umutk.pulse.extras.music.poweramp.PowerampPrefs.setBlendBlur(c, blendBlur) }
        if (cat == "look") SwitchRow(tr("Windows Media Player 12 look (off: the old WMP 7)", "Windows Media Player 12 görünümü (kapalı: eski WMP 7)"), wmp12) { wmp12 = it; c.getSharedPreferences("music_hub", android.content.Context.MODE_PRIVATE).edit().putBoolean("wmp12", it).apply() }
        if (cat == "look") { var album by remember { mutableStateOf(MusicSettings.showAlbum(c)) }; SwitchRow(tr("Album under the title", "Başlığın altında albüm"), album) { album = it; MusicSettings.setShowAlbum(c, it) } }
        if (cat == "look") SwitchRow(tr("Two rows of buttons (8 icons)", "İki satır düğme (8 simge)"), twoRows) { twoRows = it; com.umutk.pulse.extras.music.poweramp.PowerampPrefs.setTwoRows(c, it) }
        if (cat == "art") SwitchRow(tr("Download missing album art", "Eksik albüm kapaklarını internetten indir"), onlineCovers) {
            onlineCovers = it; MusicSettings.setOnlineCovers(c, it)
            // turning it on looks for the covers that are missing now, not only after the next library scan
            if (it) CoverFetch.backfill(c, MusicLibrary.tracks.value)
        }
        if (cat == "art") CoverRepairSection()
        if (cat == "art") SwitchRow(tr("Download missing tags (album, genre, year)", "Eksik etiketleri indir (albüm, tür, yıl)"), onlineTags) {
            onlineTags = it; MusicSettings.setOnlineTags(c, it)
            if (it) OnlineTags.backfill(c, MusicLibrary.tracks.value)
        }
        if (cat == "bt") SwitchRow(tr("Play when Bluetooth audio connects", "Bluetooth ses cihazı bağlanınca çal"), btAuto) {
            btAuto = it; BluetoothAutoplay.setEnabled(c, it)
            // the receiver lives in the music service, so the switch starts it; BLUETOOTH_CONNECT is needed to read the device class
            if (it) { askBt.launch(Manifest.permission.BLUETOOTH_CONNECT); runCatching { c.startService(Intent(c, MusicPlaybackService::class.java)) } }
        }
        if (cat == "bt") {
            var rw by remember { mutableStateOf(MusicSettings.resumeWired(c)) }
            var pu by remember { mutableStateOf(MusicSettings.pauseOnUnplug(c)) }
            var pd by remember { mutableStateOf(MusicSettings.pauseUsbDac(c)) }
            var rb by remember { mutableStateOf(MusicSettings.respondButtons(c)) }
            var af by remember { mutableStateOf(MusicSettings.audioFocus(c)) }
            SwitchRow(tr("Resume on wired headset", "Kablolu kulaklıkta devam et"), rw) { rw = it; MusicSettings.setResumeWired(c, it); if (it) runCatching { c.startService(Intent(c, MusicPlaybackService::class.java)) } }
            SwitchRow(tr("Pause on headset disconnect", "Kulaklık çıkınca duraklat"), pu) { pu = it; MusicSettings.setPauseOnUnplug(c, it); engine.reloadSettings() }
            SwitchRow(tr("Pause on USB DAC connection", "USB DAC bağlanınca duraklat"), pd) { pd = it; MusicSettings.setPauseUsbDac(c, it); if (it) runCatching { c.startService(Intent(c, MusicPlaybackService::class.java)) } }
            SwitchRow(tr("Audio focus", "Ses odağı"), af) { af = it; MusicSettings.setAudioFocus(c, it); engine.reloadSettings() }
            SwitchRow(tr("Respond to buttons", "Tuşlara yanıt ver"), rb) { rb = it; MusicSettings.setRespondButtons(c, it) }
            var pz by remember { mutableStateOf(MusicSettings.pauseAtZeroVolume(c)) }
            SwitchRow(tr("Pause when the volume is turned to zero", "Ses sıfıra indirilince duraklat"), pz) { pz = it; MusicSettings.setPauseAtZeroVolume(c, it); if (it) runCatching { c.startService(Intent(c, MusicPlaybackService::class.java)) } }
        }
        if (cat == "audio") { var ae by remember { mutableStateOf(MusicSettings.autoEq(c)) }
            SwitchRow(tr("Equalizer by genre", "Türe göre ekolayzır"), ae) { ae = it; MusicSettings.setAutoEq(c, it) } }
        if (cat == "misc") SwitchRow(tr("Keep screen on", "Ekranı açık tut"), screenOn) { screenOn = it; MusicSettings.setKeepScreenOn(c, it) }
        if (cat == "misc") {
            var smart by remember { mutableStateOf(MusicSettings.smartShuffle(c)) }
            var rand by remember { mutableFloatStateOf(MusicSettings.shuffleRandomness(c).toFloat()) }
            SwitchRow(tr("Smart shuffle", "Akıllı karıştırma"), smart) { smart = it; MusicSettings.setSmartShuffle(c, it) }
            if (smart) SliderRow(tr("Less random  ·  More random", "Daha az rastgele  ·  Daha rastgele") + "  ${rand.toInt()}%", rand / 100f, 0f..1f) { rand = it * 100f; MusicSettings.setShuffleRandomness(c, rand.toInt()) }
        }
        if (cat == "library") SwitchRow(tr("Count plays", "Çalmaları say"), stats) { stats = it; MusicSettings.setCountStats(c, it) }
        if (cat == "look") { var lf by remember { mutableStateOf(MusicSettings.lyricsFull(c)) }; SwitchRow(tr("Full screen lyrics", "Tam ekran sözler"), lf) { lf = it; MusicSettings.setLyricsFull(c, it) } }
        if (cat == "look") { var sp by remember { mutableStateOf(MusicSettings.spotiLibrary(c)) }; SwitchRow(tr("Spotify look for the library", "Kütüphane için Spotify görünümü"), sp) { sp = it; MusicSettings.setSpotiLibrary(c, it) } }
        if (cat == "look") { var so by remember { mutableStateOf(MusicSettings.spotiOnline(c)) }; SwitchRow(tr("Spotify look for YouTube Music", "YouTube Music için Spotify görünümü"), so) { so = it; MusicSettings.setSpotiOnline(c, it) } }
        if (cat == "look") { var tone by remember { mutableStateOf(MusicSettings.spotiTone(c)) }
            Text(tr("Spotify look: background", "Spotify görünümü: arka plan"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("blended" to tr("Blended", "Karışık"), "black" to tr("Smoked black", "Füme siyah"), "spotify" to tr("Spotify colours", "Spotify renkleri"), "gray" to tr("Grey", "Gri")).forEach { (id, name) -> com.umutk.pulse.PChip(tone == id, name) { tone = id; MusicSettings.setSpotiTone(c, id) } }
            }
        }
        if (cat == "look") { var vc by remember { mutableStateOf(MusicSettings.videoCanvas(c)) }; SwitchRow(tr("Video canvas", "Video tuvali"), vc) { vc = it; MusicSettings.setVideoCanvas(c, it) } }
        if (cat == "look") ArtCanvasSettings(c)
        if (cat == "look") SliderRow("${tr("Lyrics size in the player", "Oynatıcıdaki söz boyutu")}  $lyricsFont", lyricsFont.toFloat(), 12f..30f) { lyricsFont = it.toInt(); MusicSettings.setLyricsFont(c, lyricsFont) }
        if (cat == "look") { var lk by remember { mutableStateOf(com.umutk.pulse.extras.lyrics.LiveLyrics.lockFont(c)) }
            SwitchRow(tr("Own size for the lock screen lyrics", "Kilit ekranı sözleri için ayrı boyut"), lk > 0) { lk = if (it) lyricsFont.coerceIn(12, 44) else 0; com.umutk.pulse.extras.lyrics.LiveLyrics.setLockFont(c, lk) }
            if (lk > 0) SliderRow("${tr("Lock screen lyrics size", "Kilit ekranı söz boyutu")}  $lk", lk.toFloat(), 12f..44f) { lk = it.toInt(); com.umutk.pulse.extras.lyrics.LiveLyrics.setLockFont(c, lk) } }
        if (cat == "audio") Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("timer", T.sub, 22.dp)
            listOf(0 to tr("Off", "Kapalı"), 15 to "15", 30 to "30", 60 to "60", -1 to tr("Track end", "Parça sonu")).forEach { (m, l) ->
                PChip(false, l) { if (m < 0) engine.setSleep(0, true) else engine.setSleep(m) }
            }
        }
        if (cat == "audio") { var fin by remember { mutableStateOf(MusicSettings.sleepFinishTrack(c)) }
            SwitchRow(tr("Finish the track when the timer runs out", "Süre dolunca parçayı bitir"), fin) { fin = it; MusicSettings.setSleepFinishTrack(c, it) } }
        if (cat == "art") Row(Modifier.clickable {
            val n = com.umutk.pulse.extras.music.poweramp.PowerampCovers.clearAll(c)
            android.widget.Toast.makeText(c, tr("$n covers cleared", "$n kapak silindi"), android.widget.Toast.LENGTH_SHORT).show()
        }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("trash", T.sub, 22.dp); Text(tr("Clear saved covers", "Kaydedilen kapakları temizle"), color = T.text, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp))
        }
        if (cat == "library") Row(Modifier.clickable { com.umutk.pulse.extras.music.stats.MusicStats.clear(c) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("history", T.sub, 22.dp); Text(tr("Reset statistics", "İstatistikleri sıfırla"), color = T.text, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp))
        }
    }

    if (cat == "notif" && !searching) {
        FlatSection(tr("Cover", "Kapak")) {
            SwitchRow(tr("Cover in notification", "Bildirimde kapak"), nArt) { nArt = it; MusicSettings.setNotificationArt(c, it) }
            var auto by remember { mutableStateOf(MusicSettings.autoCovers(c)) }
            SwitchRow(tr("Draw covers for songs without one", "Kapağı olmayan şarkılara kapak çiz"), auto) { auto = it; MusicSettings.setAutoCovers(c, it); forgetAllArt() }
            var people by remember { mutableStateOf(MusicSettings.coverPeople(c)) }
            SwitchRow(tr("People in drawn covers", "Çizilen kapaklarda insanlar"), people) { people = it; MusicSettings.setCoverPeople(c, it); forgetAllArt() }
        }
        com.umutk.pulse.extras.music.notif.NotificationSettingsSection()
    }
    if (cat == "misc" && !searching) com.umutk.pulse.extras.lyrics.LiveLyricsSettingsSection()
    if (cat == "misc") FlatSection(tr("Widgets", "Widget'lar")) {
        var bgMode by remember { mutableStateOf(com.umutk.pulse.extras.music.widgets.WidgetOpts.bg(c)) }
        var artPct by remember { mutableFloatStateOf(com.umutk.pulse.extras.music.widgets.WidgetOpts.artPct(c).toFloat()) }
        Text(tr("Widget background", "Widget arka planı"), color = T.sub, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("none" to tr("Transparent", "Şeffaf"), "black" to tr("Black", "Siyah"), "stars" to tr("Starry (Poweramp)", "Yıldızlı (Poweramp)")).forEach { (k, n) ->
                com.umutk.pulse.PChip(bgMode == k, n) { bgMode = k; com.umutk.pulse.extras.music.widgets.WidgetOpts.setBg(c, k); com.umutk.pulse.extras.music.widgets.WidgetOpts.refresh(c) }
            }
        }
        SliderRow(tr("Cover size", "Kapak boyutu") + "  ${artPct.toInt()}%", (artPct - 30f) / 70f, 0f..1f) {
            artPct = 30f + it * 70f
            com.umutk.pulse.extras.music.widgets.WidgetOpts.setArtPct(c, artPct.toInt()); com.umutk.pulse.extras.music.widgets.WidgetOpts.refresh(c)
        }
        // as in Poweramp's own widget settings: corners, the shadow under the cover, the round cover
        var corners by remember { mutableIntStateOf(com.umutk.pulse.extras.music.widgets.WidgetOpts.corners(c)) }
        var shadow by remember { mutableStateOf(com.umutk.pulse.extras.music.widgets.WidgetOpts.artShadow(c)) }
        var circle by remember { mutableStateOf(com.umutk.pulse.extras.music.widgets.WidgetOpts.artCircle(c)) }
        Text(tr("Corners", "Köşeler"), color = T.sub, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to tr("Square", "Köşeli"), 1 to tr("Rounded", "Yuvarlak köşe"), 2 to tr("Round", "Tam yuvarlak")).forEach { (k, n) ->
                com.umutk.pulse.PChip(corners == k, n) { corners = k; com.umutk.pulse.extras.music.widgets.WidgetOpts.setCorners(c, k); com.umutk.pulse.extras.music.widgets.WidgetOpts.refresh(c) }
            }
        }
        SwitchRow(tr("Cover shadow", "Kapak gölgesi"), shadow) { shadow = it; com.umutk.pulse.extras.music.widgets.WidgetOpts.setArtShadow(c, it); com.umutk.pulse.extras.music.widgets.WidgetOpts.refresh(c) }
        // the rest of the Poweramp widget (text size and place, the cover's side, font, colours, buttons, what is shown) has its own page with a live picture
        com.umutk.pulse.PButton(tr("Text, buttons and layout", "Yazı, düğmeler ve yerleşim"), Modifier.padding(vertical = 6.dp)) {
            runCatching { c.startActivity(android.content.Intent(c, com.umutk.pulse.extras.music.widgets.PowerampWidgetConfig::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        SwitchRow(tr("Round cover", "Yuvarlak kapak"), circle) { circle = it; com.umutk.pulse.extras.music.widgets.WidgetOpts.setArtCircle(c, it); com.umutk.pulse.extras.music.widgets.WidgetOpts.refresh(c) }
    }

    if (cat == "bitchord") FlatSection("BitChord") {
        // BitChord's features in every look: Automix and DJ cuts, the song's real moving art from Apple Music and Spotify, the Spotify library
        var bAmix by remember { mutableStateOf(AutoMix.on(c)) }
        var bCut by remember { mutableStateOf(AutoMix.cut(c)) }
        var bVid by remember { mutableStateOf(MusicSettings.videoCanvas(c)) }
        var bApple by remember { mutableStateOf(ArtCanvas.apple(c)) }
        var bSpot by remember { mutableStateOf(ArtCanvas.spotify(c)) }
        SwitchRow(tr("Automix (beat-matched DJ transitions)", "Automix (vuruşa denk DJ geçişleri)"), bAmix) { bAmix = it; AutoMix.setOn(c, it); push() }
        if (bAmix) SwitchRow(tr("DJ cuts (the next song cuts in on the beat)", "DJ kesmeleri (sonraki şarkı vuruşta girer)"), bCut) { bCut = it; AutoMix.setCut(c, it); push() }
        SwitchRow(tr("Real canvas behind the player", "Oynatıcının arkasında gerçek canvas"), bVid) { bVid = it; MusicSettings.setVideoCanvas(c, it) }
        if (bVid) SwitchRow(tr("Apple Music motion art", "Apple Music hareketli kapak"), bApple) { bApple = it; ArtCanvas.setApple(c, it) }
        if (bVid) SwitchRow("Spotify Canvas", bSpot) { bSpot = it; ArtCanvas.setSpotify(c, it) }
        val lib = MusicLibrary.tracks.value
        com.umutk.pulse.extras.music.looks.SpotifyShelf(lib) { found -> if (found.isNotEmpty()) engine.playQueue(found, 0) }
        if (ArtCanvas.spDc(c).isNotEmpty()) com.umutk.pulse.PButton(tr("Sign out of Spotify", "Spotify'dan çık"), Modifier.padding(vertical = 6.dp)) { ArtCanvas.setSpDc(c, "") }
    }

    if (which == SettingsFor.POWERAMP && cat == "background") FlatSection("Poweramp") {
        // the skin gallery (families on top) lives in the music theme picker of MusicHub
        // the now-playing backdrop; the preview shows both choices (every other page is black)
        PlayerBgPicker(c)
        PowerampLineRow(c)
        com.umutk.pulse.extras.music.poweramp.BottomLabelPicker(c)
    }
}

/** One category of the music settings: icon, name, what is inside. */
private class SetCat(val key: String, val icon: String, val en: String, val trName: String, val enSub: String, val trSub: String)

/** The round background colour of each category's icon, as Poweramp's settings list colours its groups. */
private fun catColor(key: String) = when (key) {
    "bitchord" -> 0xFFB0306A; "look" -> 0xFF7E57C2; "notif" -> 0xFFD81B60; "audio" -> 0xFF1E88E5; "background" -> 0xFF26A69A; "art" -> 0xFFEF6C00; "library" -> 0xFF43A047; "bt" -> 0xFF3949AB; else -> 0xFF6D4C41
}.let { androidx.compose.ui.graphics.Color(it) }

private fun settingCats(which: SettingsFor) = listOfNotNull(
    SetCat("look", "palette", "Look and Feel", "Görünüm", "Player interface, lyrics, notifications", "Oynatıcı arayüzü, sözler, bildirimler"),
    SetCat("notif", "bell", "Notification", "Bildirim", "Buttons shown, cover, a sample notification", "Görünen tuşlar, kapak, örnek bildirim"),
    SetCat("bitchord", "music", "BitChord", "BitChord", "Automix, DJ cuts, Spotify, real canvas", "Automix, DJ kesmeleri, Spotify, gerçek canvas"),
    SetCat("audio", "volume", "Audio", "Ses", "Crossfade, replay gain, speed, sleep timer", "Geçiş, ReplayGain, hız, uyku zamanlayıcı"),
    SetCat("background", "image", "Background", "Arka plan", "Now playing backdrop, details", "Çalan şarkı arka planı, ayrıntılar").takeIf { which == SettingsFor.POWERAMP },
    SetCat("art", "image", "Album Art", "Albüm kapağı", "Download, cache cleanup, Poweramp backup", "İndirme, önbellek temizliği, Poweramp yedeği"),
    SetCat("library", "folder", "Library", "Kütüphane", "Rescan, music folders, queue, statistics", "Yeniden tara, müzik klasörleri, kuyruk, istatistik"),
    SetCat("bt", "sensors", "Headset/Bluetooth", "Kulaklık/Bluetooth", "Resume, pause, buttons and audio focus", "Devam, duraklat, tuşlar ve ses odağı"),
    SetCat("misc", "settings", "Misc", "Çeşitli", "Screen, live lyrics, other tweaks", "Ekran, canlı sözler, diğer ayarlar"),
)

@Composable
private fun SettingsIndex(which: SettingsFor, q: String = "", pick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        settingCats(which).filter { q.isEmpty() || listOf(it.en, it.trName, it.enSub, it.trSub).any { s -> s.contains(q, true) } }.forEach { k ->
            Row(Modifier.fillMaxWidth().clickable { pick(k.key) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(androidx.compose.foundation.shape.CircleShape).background(catColor(k.key)), contentAlignment = Alignment.Center) { PIcon(k.icon, androidx.compose.ui.graphics.Color.White, 24.dp) }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(tr(k.en, k.trName), color = T.text, fontSize = 16.sp)
                    Text(tr(k.enSub, k.trSub), color = T.sub, fontSize = 12.sp)
                }
                PIcon("chevron", T.sub, 16.dp)
            }
        }
    }
}

@Composable
private fun SettingsCategoryHeader(key: String, back: () -> Unit) {
    val k = settingCats(SettingsFor.POWERAMP).firstOrNull { it.key == key }
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clickable(onClick = back), contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
        if (k != null) { Box(Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape).background(catColor(k.key)), contentAlignment = Alignment.Center) { PIcon(k.icon, androidx.compose.ui.graphics.Color.White, 18.dp) }; Text(tr(k.en, k.trName), color = T.text, fontSize = 17.sp, modifier = Modifier.padding(start = 10.dp)) }
    }
}

/** Full-width row: what a long press on the artist / album line of the Poweramp page does. A radio dialog picks it. */
@Composable
private fun PowerampLineRow(c: Context) {
    var cur by remember { mutableStateOf(PowerampLineAction.longPress(c)) }
    var open by remember { mutableStateOf(false) }
    val title = tr("Long press on artist line", "Sanatçı satırına uzun basınca")
    Row(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(cur.label(), color = T.sub, fontSize = 14.sp)
    }
    if (open) SetPickDialog(title, LineChoice.entries.map { it to it.label() }, cur, { cur = it; PowerampLineAction.setLongPress(c, it) }, { open = false })
}

/**
 * The crossfade setting as a graph, and the control itself: drag across it to set the seconds (0 to 12). The old track falls to silence
 * while the new one rises; the band in the middle is as wide as the fade is long, 0 is a plain cut.
 */
@Composable
private fun FadeCurve(seconds: Int, onChange: (Int) -> Unit) {
    val set by androidx.compose.runtime.rememberUpdatedState(onChange)
    fun secAt(x: Float, w: Float): Int = Math.round(x / w * 12f).coerceIn(0, 12)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(tr("Fade between tracks", "Parçalar arası geçiş") + "  " + (if (seconds == 0) tr("off", "kapalı") else "$seconds s"), color = T.text, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        androidx.compose.foundation.Canvas(
            Modifier.fillMaxWidth().height(72.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val d = awaitFirstDown(requireUnconsumed = false)
                        set(secAt(d.position.x, size.width.toFloat()))
                        drag(d.id) { c -> c.consume(); set(secAt(c.position.x, size.width.toFloat())) }
                    }
                },
        ) {
            val w = size.width; val h = size.height
            val mid = w / 2f
            // the band: the fade is as long as the seconds say, out to the left of the middle and in to the right
            val half = (w / 2f) * seconds / 12f
            val top = h * .12f; val bottom = h * .88f
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(T.sub.copy(alpha = .35f), androidx.compose.ui.geometry.Offset(mid, 0f), androidx.compose.ui.geometry.Offset(mid, h), strokeWidth = 1.dp.toPx())
            // full volume before and after the fade
            drawLine(T.sub.copy(alpha = .5f), androidx.compose.ui.geometry.Offset(0f, top), androidx.compose.ui.geometry.Offset(mid - half, top), strokeWidth = 2.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(T.sub.copy(alpha = .5f), androidx.compose.ui.geometry.Offset(mid + half, top), androidx.compose.ui.geometry.Offset(w, top), strokeWidth = 2.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val out = androidx.compose.ui.graphics.Path().apply { moveTo(mid - half, top); lineTo(mid, bottom) }
            val inn = androidx.compose.ui.graphics.Path().apply { moveTo(mid, bottom); lineTo(mid + half, top) }
            drawPath(out, T.sub, style = stroke)
            drawPath(inn, T.text, style = stroke)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(tr("Out", "Çıkış"), color = T.sub, fontSize = 12.sp)
            Text(tr("In", "Giriş"), color = T.sub, fontSize = 12.sp)
        }
    }
}


@Composable
private fun ArtCanvasSettings(c: Context) {
    var ap by remember { mutableStateOf(ArtCanvas.apple(c)) }
    var spc by remember { mutableStateOf(ArtCanvas.spotify(c)) }
    var dc by remember { mutableStateOf(ArtCanvas.spDc(c)) }
    var login by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf(false) }
    Text(tr("Animated artwork", "Hareketli kapak"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    SwitchRow(tr("Apple Music animated artwork", "Apple Music hareketli kapak"), ap) { ap = it; ArtCanvas.setApple(c, it) }
    Text(tr("Shows the animated album artwork of Apple Music behind the player when the album has one", "Albümün Apple Music'te hareketli kapağı varsa oynatıcının arkasında gösterir"), color = T.sub, fontSize = 12.sp)
    SwitchRow(tr("Spotify Canvas", "Spotify Canvas"), spc) { spc = it; ArtCanvas.setSpotify(c, it) }
    Text(tr("Shows the looping video of the track from Spotify. Requires a Spotify token", "Parçanın Spotify'daki döngü videosunu gösterir. Spotify jetonu gerekir"), color = T.sub, fontSize = 12.sp)
    Row(Modifier.fillMaxWidth().clickable { if (dc.isBlank()) login = true else edit = true }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("key", T.sub, 22.dp)
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(tr("Spotify token", "Spotify jetonu"), color = T.text, fontSize = 15.sp)
            Text(if (dc.isBlank()) tr("The sp_dc cookie of Spotify. Spotify lyrics use the same token", "Spotify'ın sp_dc çerezi. Spotify sözleri de aynı jetonu kullanır") else "sp_dc ••••" + dc.takeLast(4), color = T.sub, fontSize = 12.sp)
        }
        PIcon("person", T.sub, 22.dp, Modifier.clickable { login = true })
    }
    if (login) SpotifyLoginDialog { v -> login = false; if (!v.isNullOrBlank()) { dc = v; ArtCanvas.setSpDc(c, v) } }
    if (edit) {
        var t by remember { mutableStateOf(dc) }
        com.umutk.pulse.WinAlert({ edit = false }, title = { Text(tr("Spotify token", "Spotify jetonu")) },
            confirmButton = { Text("OK", Modifier.clickable { dc = t.trim(); ArtCanvas.setSpDc(c, dc); edit = false }) },
            dismissButton = { Text(tr("Cancel", "İptal"), Modifier.clickable { edit = false }) }, text = { Column {
            Text(tr("Paste the sp_dc cookie of open.spotify.com, or sign in", "open.spotify.com'un sp_dc çerezini yapıştır ya da giriş yap"), color = T.sub, fontSize = 12.sp)
            BasicTextField(t, { t = it }, singleLine = true, textStyle = TextStyle(color = T.text, fontSize = 14.sp), cursorBrush = SolidColor(T.text),
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp))
            Row(Modifier.clickable { edit = false; login = true }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("person", T.sub, 20.dp); Text(tr("Sign in to Spotify", "Spotify'a giriş yap"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
            }
        } })
    }
}
