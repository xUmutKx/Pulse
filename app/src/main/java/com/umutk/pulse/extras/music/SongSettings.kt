package com.umutk.pulse.extras.music

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.umutk.pulse.extras.ui.FlatSection
import com.umutk.pulse.extras.ui.LocalSetQuery
import com.umutk.pulse.extras.ui.SliderRow
import com.umutk.pulse.extras.ui.SwitchRow
import com.umutk.pulse.tr

/** The settings of playing, keeping, sending and serving music, added to the pages of the categories. */
@Composable
internal fun SongSettingsSections(engine: MusicPlayerEngine, cat: String) {
    val c = LocalContext.current
    // the rows that open a window are no switches: they stay out of a search
    val browsing = LocalSetQuery.current.isEmpty()
    if (cat == "audio") FlatSection(tr("Playback", "Çalma")) {
        var album by remember { mutableStateOf(MusicSettings.albumOrder(c)) }
        SwitchRow(tr("Albums in track order, no fade between their songs", "Albümler parça sırasında, şarkıları arasında geçişsiz"), album) { album = it; MusicSettings.setAlbumOrder(c, it) }
        var long by remember { mutableStateOf(MusicSettings.rememberLong(c)) }
        SwitchRow(tr("Long tracks go on where they were left", "Uzun parçalar kaldığı yerden devam eder"), long) { long = it; MusicSettings.setRememberLong(c, it) }
        var split by remember { mutableStateOf(MusicSettings.splitLong(c)) }
        SwitchRow(tr("Show full albums in one file as their songs", "Tek dosyadaki tüm albümü şarkılarıyla göster"), split) { split = it; MusicSettings.setSplitLong(c, it) }
        var battery by remember { mutableStateOf(MusicSettings.batteryPlayback(c)) }
        SwitchRow(tr("Save battery while the screen is off", "Ekran kapalıyken pil tasarrufu"), battery) { battery = it; MusicSettings.setBatteryPlayback(c, it); engine.reloadSettings() }
    }
    if (cat == "misc") FlatSection(tr("Song menu", "Şarkı menüsü")) {
        val edit = com.umutk.pulse.extras.ui.rememberMenuEdit("music")
        for ((key, name) in listOf(
            "ab" to tr("Repeat a part", "Bir bölümü tekrarla"), "marks" to tr("Bookmarks", "Yer imleri"), "split" to tr("Split into songs", "Şarkılara ayır"),
            "ring" to tr("Set as ringtone", "Zil sesi yap"), "cast" to tr("Play on TV or speaker", "TV veya hoparlörde çal"),
        )) SwitchRow(name, key !in edit.hidden) { edit.toggle(key) }
    }
    if (cat == "library") {
        FlatSection(tr("Kept online songs", "Saklanan çevrimiçi şarkılar")) {
            var on by remember { mutableStateOf(OfflineCache.enabled(c)) }
            SwitchRow(tr("Keep played songs on the phone", "Çalınan şarkıları telefonda tut"), on) { on = it; OfflineCache.setEnabled(c, it) }
            var auto by remember { mutableStateOf(OfflineCache.autoOften(c)) }
            SwitchRow(tr("Download the most listened by itself", "En çok dinlenenleri kendiliğinden indir"), auto) { auto = it; OfflineCache.setAutoOften(c, it) }
            var wifi by remember { mutableStateOf(OfflineCache.wifiOnly(c)) }
            SwitchRow(tr("Only on Wi-Fi", "Yalnızca Wi-Fi ile"), wifi) { wifi = it; OfflineCache.setWifiOnly(c, it) }
            var mb by remember { mutableIntStateOf(OfflineCache.limitMb(c)) }
            SliderRow("${tr("Size limit", "Boyut sınırı")}  $mb MB", mb.toFloat(), 100f..4000f) { mb = (it / 100).toInt() * 100; OfflineCache.setLimitMb(c, mb) }
            val rev = OfflineCache.rev.intValue
            val used = remember(rev) { OfflineCache.count(c) to OfflineCache.usedBytes(c) / (1024 * 1024) }
            if (browsing) MenuRow("delete", tr("Delete kept songs", "Saklananları sil"), "${used.first} · ${used.second} MB") { OfflineCache.clear(c) }
        }
        FlatSection(tr("Sources and devices", "Kaynaklar ve cihazlar")) {
            var car by remember { mutableStateOf(MusicSettings.carBrowse(c)) }
            SwitchRow(tr("Library in Android Auto", "Kütüphane Android Auto'da"), car) { car = it; MusicSettings.setCarBrowse(c, it) }
            if (browsing) {
                MenuRow("cloud", tr("My server (WebDAV, SMB, Subsonic)", "Sunucum (WebDAV, SMB, Subsonic)")) { SongMenus.open(null, "servers") }
                MenuRow("wifi", tr("TV or speaker", "TV veya hoparlör"), Caster.device?.name) { SongMenus.open(null, "cast") }
                MenuRow("upload", tr("Scrobbling", "Dinleme kaydı (scrobble)")) { SongMenus.open(null, "scrobble") }
            }
        }
    }
}
