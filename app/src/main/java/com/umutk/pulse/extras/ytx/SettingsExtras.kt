package com.umutk.pulse.extras.ytx

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr

private fun subsTitles() = listOf(
    tr("Subscribe without an account", "Hesapsız abone ol"), tr("New video notifications", "Yeni video bildirimleri"),
    tr("Import subscriptions", "Abonelikleri içe aktar"), tr("Block words", "Kelime engelle"), tr("Blocked words", "Engelli kelimeler"),
    tr("DeArrow titles", "DeArrow başlıkları"), tr("DeArrow thumbnails", "DeArrow küçük resimleri"),
)

/** The words the settings search looks in for this section. */
internal fun subsKeys() = subsTitles()

@Composable
internal fun SubsSettingsContent() {
    var wordsOpen by remember { mutableStateOf(false) }
    val import = rememberImportPicker()
    SettingsSwitchRow(tr("Subscribe without an account", "Hesapsız abone ol"), "", LocalSubs.enabled) { LocalSubs.updateEnabled(it) }
    if (LocalSubs.enabled) {
        SettingsSwitchRow(tr("New video notifications", "Yeni video bildirimleri"), tr("Checked every few hours", "Birkaç saatte bir bakılır"), LocalSubs.notify) { LocalSubs.updateNotify(it) }
        SettingsValueRow("download", tr("Import subscriptions", "Abonelikleri içe aktar"), "NewPipe / Takeout") { import() }
    }
    val rules = BlockWords.current
    SettingsSwitchRow(tr("Block words", "Kelime engelle"), tr("Hides videos by title or channel name", "Videoları başlığa ya da kanal adına göre gizler"), rules.on) { BlockWords.update(it, rules.words) }
    if (rules.on) SettingsValueRow("block", tr("Blocked words", "Engelli kelimeler"), rules.words.size.toString()) { wordsOpen = true }
    SettingsSwitchRow(tr("DeArrow titles", "DeArrow başlıkları"), tr("Less clickbait, from sponsor.ajay.app", "Daha az tık tuzağı, sponsor.ajay.app'ten"), DeArrow.titles) { DeArrow.updateTitles(it) }
    SettingsSwitchRow(tr("DeArrow thumbnails", "DeArrow küçük resimleri"), tr("The thumbnail server gets the video's id", "Küçük resim sunucusu videonun kimliğini görür"), DeArrow.thumbs) { DeArrow.updateThumbs(it) }
    if (wordsOpen) BlockWordsDialog { wordsOpen = false }
}

@Composable
internal fun PlaybackExtraRows() {
    var sleepOpen by remember { mutableStateOf(false) }
    SettingsValueRow("sleep", tr("Sleep timer", "Uyku zamanlayıcı"), SleepTimer.label()) { sleepOpen = true }
    SettingsSwitchRow(tr("Chapters", "Bölümler"), "", PlayerExtras.chapters) { PlayerExtras.updateChapters(it) }
    SettingsSwitchRow(tr("Normal refresh rate while playing", "Oynarken normal yenileme hızı"), tr("Uses less battery", "Daha az pil harcar"), PlayerExtras.calmRefresh) { PlayerExtras.updateCalmRefresh(it) }
    if (sleepOpen) SleepTimerDialog { sleepOpen = false }
}
