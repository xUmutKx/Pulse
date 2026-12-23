package com.umutk.pulse.features.doctor

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import com.umutk.pulse.AutoBackup
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.CrashReport
import com.umutk.pulse.ListenerAccess
import com.umutk.pulse.MonitorService
import com.umutk.pulse.features.LagReport
import com.umutk.pulse.features.PowerSaver
import com.umutk.pulse.features.PulseDiag
import java.io.File

// The everyday problems, in plain words: what it is, what the phone says now, and the buttons that help.

private val lag = Fix("Lag report", "Kasma raporu", "bug", main = { LagReport.start(it) })
private val appInfo = Fix("Pulse app info", "Pulse uygulama bilgisi", "info", main = { pkgScreen(it, Settings.ACTION_APPLICATION_DETAILS_SETTINGS) })
private val unrestrict = Fix("Battery limits", "Pil kısıtlamaları", "battery", main = { c ->
    openFirst(c, Intent("android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS"), Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${c.packageName}")))
})
private val restartNote = Fix("Restart menu", "Yeniden başlatma menüsü", "power", work = { _ ->
    if (!hasShell()) tx("Hold the power button and choose Restart", "Güç düğmesini basılı tutup Yeniden başlat'ı seç")
    else { com.umutk.pulse.extras.blackout.Privilege.run("svc power reboot"); tx("Restarting", "Yeniden başlatılıyor") }
}, confirmEn = "Restart the phone now? Save your work first.", confirmTr = "Telefon şimdi yeniden başlatılsın mı? Önce işini kaydet.")

private fun writeSetting(c: Context, done: String, write: () -> Unit): String {
    if (!writeOk(c)) {
        pkgScreen(c, "android.settings.action.MANAGE_WRITE_SETTINGS")
        return tx("Allow Pulse to change settings, then press again", "Pulse'a ayar değiştirme izni ver, sonra yine bas")
    }
    write(); return done
}

private fun put(c: Context, key: String, v: Int, en: String, tr: String) = writeSetting(c, tx(en, tr)) { Settings.System.putInt(c.contentResolver, key, v) }

private fun rescanPhotos(c: Context): String {
    val files = listOf(Environment.DIRECTORY_DCIM, Environment.DIRECTORY_PICTURES, Environment.DIRECTORY_DOWNLOADS)
        .flatMap { Environment.getExternalStoragePublicDirectory(it).walkTopDown().maxDepth(3).filter { f: File -> f.isFile }.take(1500).toList() }.map { it.path }
    if (files.isEmpty()) return tx("No files found (is file access allowed?)", "Dosya bulunamadı (dosya erişimi açık mı?)")
    MediaScannerConnection.scanFile(c.applicationContext, files.toTypedArray(), null, null)
    return tx("Looking again at ${files.size} files", "${files.size} dosyaya yeniden bakılıyor")
}

private fun redrawWidgets(c: Context): String {
    val w = placedWidgets(c)
    w.forEach { (name, ids) -> c.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(name).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)) }
    return if (w.isEmpty()) tx("No widget to redraw", "Yenilenecek widget yok") else tx("Widgets redrawn", "Widget'lar yenilendi")
}

private fun torchOff(c: Context): String {
    if (Build.VERSION.SDK_INT < 23) return tx("Android 6 or newer is needed", "Android 6 ya da üstü gerekir")
    val cm = c.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    var done = false
    cm.cameraIdList.forEach { id ->
        if (runCatching { cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }.getOrDefault(false))
            done = runCatching { cm.setTorchMode(id, false) }.isSuccess || done
    }
    return if (done) tx("Torch turned off", "Fener kapatıldı") else tx("The torch could not be reached: close camera apps", "Fenere ulaşılamadı: kamera uygulamalarını kapat")
}

private fun setSaving(c: Context, on: Boolean): String {
    PowerSaver.set(c, "on", on); MonitorService.sync(c)
    if (!on && PowerSaver.active(c)) PowerSaver.restore(c)
    return if (on) tx("Automatic power saving is on (${PowerSaver.level(c)}%)", "Otomatik güç tasarrufu açık (%${PowerSaver.level(c)})") else tx("Automatic power saving is off", "Otomatik güç tasarrufu kapalı")
}

internal val troubles: List<Trouble> = listOf(
    // ---- slow, stuck, hot ----
    Trouble("slow", TGroup.SPEED, "The phone is slow or stutters", "Telefon yavaş ya da takılıyor", "telefon yavaş donuyor takılıyor kasıyor kasma lag stutter freeze",
        "Usually full storage, little free memory, heat or battery saver.", "Genelde dolu depolama, az boş bellek, ısınma ya da pil tasarrufu yüzündendir.", ::checkSlow,
        listOf(tool("Close apps", "Uygulamaları kapat", "page:processes", "processes"), tool("Free memory", "Bellek aç", "ram", "memory"), tool("Clear caches", "Önbellek temizle", "cache", "clean"),
            tool("Startup apps", "Başlangıç uygulamaları", "page:startup", "startup"), lag, restartNote)),
    Trouble("cpu", TGroup.SPEED, "High processor use", "İşlemci çok çalışıyor", "cpu işlemci yüksek kullanım ısınma high",
        "An app keeps working in the background. Processes shows which one.", "Bir uygulama arka planda çalışıp duruyor. İşlemler sayfası hangisi olduğunu gösterir.", ::checkCpu,
        listOf(tool("Processes", "İşlemler", "page:processes", "processes"), tool("Background use", "Arka plan kullanımı", "bguse", "history"), lag), details = "top -b -n 1 -m 10", quick = false),
    Trouble("ram", TGroup.SPEED, "Memory is full, apps reload", "Bellek dolu, uygulamalar yeniden açılıyor", "ram bellek dolu hafıza yetmiyor arka planda kapanıyor",
        "Too many apps are kept open for this phone's memory.", "Bu telefonun belleğine göre çok fazla uygulama açık tutuluyor.", ::checkMemory,
        listOf(tool("Free memory", "Bellek aç", "ram", "memory"), tool("Processes", "İşlemler", "page:processes", "processes"), tool("Startup apps", "Başlangıç uygulamaları", "page:startup", "startup"))),
    Trouble("heat", TGroup.SPEED, "The phone gets hot", "Telefon ısınıyor", "telefon ısınıyor sıcak kızıyor ısı hot heat",
        "Games, charging, sun or a busy app heat it. Take the case off and let it rest.", "Oyun, şarj, güneş ya da yoğun bir uygulama ısıtır. Kılıfı çıkar, biraz dinlendir.", ::checkHeat,
        listOf(tool("Temperature graph", "Sıcaklık grafiği", "tempgraph", "thermal"), tool("Processes", "İşlemler", "page:processes", "processes"), screen("Display", "Ekran", Settings.ACTION_DISPLAY_SETTINGS, icon = "palette"))),
    Trouble("restart", TGroup.SPEED, "The phone restarts or freezes by itself", "Telefon kendi kendine kapanıyor ya da donuyor", "kendi kendine kapanıyor yeniden başlıyor donuyor reboot",
        "Heat, a full storage, a bad app or a weak battery can do it.", "Isınma, dolu depolama, bozuk bir uygulama ya da zayıf pil bunu yapabilir.", ::checkRestart,
        listOf(tool("Battery health", "Pil sağlığı", "battery", "battery"), screen("System update", "Sistem güncellemesi", "android.settings.SYSTEM_UPDATE_SETTINGS", icon = "refresh"), restartNote)),

    // ---- battery ----
    Trouble("battery", TGroup.BATTERY, "Battery drains fast", "Pil çabuk bitiyor", "pil bitiyor batarya hızlı boşalıyor şarj az gidiyor drain",
        "Bright screen, weak signal and background apps use the most.", "En çok parlak ekran, zayıf sinyal ve arka plan uygulamaları harcar.", ::checkDrain,
        listOf(screen("Battery use", "Pil kullanımı", Intent.ACTION_POWER_USAGE_SUMMARY, icon = "battery"), screen("Battery saver", "Pil tasarrufu", Settings.ACTION_BATTERY_SAVER_SETTINGS, icon = "bolt"),
            tool("Background use", "Arka plan kullanımı", "bguse", "history"), tool("Processes", "İşlemler", "page:processes", "processes"))),
    Trouble("saving", TGroup.BATTERY, "Make the battery last: power saving", "Pil daha uzun gitsin: güç tasarrufu", "güç tasarrufu otomatik pil tasarruf power saver",
        "Pulse can stop what drains at a low level and put it back on the charger. Full effect needs root or Shizuku; without it you get a reminder.",
        "Pulse pil azalınca harcayanları durdurup şarjda geri açabilir. Tam etki için root veya Shizuku gerekir; yoksa hatırlatma gelir.", ::checkPowerSaving,
        listOf(Fix("Turn automatic on", "Otomatiği aç", "bolt", work = { setSaving(it, true) }, show = { !PowerSaver.enabled(it) }),
            Fix("Turn automatic off", "Otomatiği kapat", "bolt", work = { setSaving(it, false) }, show = { PowerSaver.enabled(it) }),
            Fix("Save power now", "Şimdi tasarruf et", "battery", work = { PowerSaver.start(it); tx("Power saving started", "Güç tasarrufu başladı") },
                confirmEn = "With root or Shizuku this stops your other apps and switches off the things chosen in Settings > Monitor until you charge. Start?",
                confirmTr = "Root veya Shizuku varsa diğer uygulamalar durdurulur ve Ayarlar > Monitör'de seçilenler şarja takana kadar kapanır. Başlatılsın mı?", show = { !PowerSaver.active(it) }),
            Fix("Put everything back", "Her şeyi geri aç", "restore", work = { PowerSaver.restore(it); if (PowerSaver.active(it)) noShell() else tx("Restored", "Geri alındı") }, show = { PowerSaver.active(it) }),
            screen("Android battery saver", "Android pil tasarrufu", Settings.ACTION_BATTERY_SAVER_SETTINGS))),
    Trouble("charge", TGroup.BATTERY, "Charging is slow or does not start", "Şarj yavaş ya da dolmuyor", "şarj yavaş doluyor şarj olmuyor kablo charger",
        "Try another charger and cable, clean the port gently, and do not use the phone while charging.", "Başka şarj aleti ve kablo dene, girişi nazikçe temizle, şarjdayken telefonu kullanma.", ::checkCharge,
        listOf(tool("Charging watts", "Şarj gücü", "chargewatts", "bolt"), screen("Battery settings", "Pil ayarları", Intent.ACTION_POWER_USAGE_SUMMARY, icon = "battery")), quick = false),
    Trouble("health", TGroup.BATTERY, "Is the battery worn out?", "Pil yaşlandı mı?", "pil sağlığı pil yaşlı pil şişmiş döngü health",
        "A swollen battery is dangerous: stop charging and see a repair shop.", "Şişmiş pil tehlikelidir: şarj etmeyi bırak, servise götür.", ::checkBatteryHealth,
        listOf(tool("Battery health", "Pil sağlığı", "battery", "battery"))),

    // ---- storage ----
    Trouble("storage", TGroup.STORAGE, "Storage is almost full", "Depolama neredeyse dolu", "depolama dolu yer kalmadı hafıza doldu analiz storage full",
        "See what takes the space, then delete what you do not need. Nothing is deleted without asking.", "Yeri neyin kapladığına bak, gerekmeyeni sil. Sormadan hiçbir şey silinmez.", ::checkSpace,
        listOf(tool("What takes space", "Yeri ne kaplıyor", "typebreak", "filetypes"), tool("Big folders", "Büyük klasörler", "folders", "folder"), tool("Clear caches", "Önbellek temizle", "cache", "clean"),
            tool("Find copies", "Kopyaları bul", "duplicates", "copy"), tool("Recycle bin", "Geri dönüşüm kutusu", "page:recycle", "trash"), screen("Phone storage", "Telefon depolaması", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, icon = "storage"))),
    Trouble("sudden", TGroup.STORAGE, "Storage filled up suddenly", "Depolama birden doldu", "aniden doldu birden yer kalmadı büyük dosya sudden",
        "Often a long video, a download, chat media or an app that writes too much.", "Genelde uzun bir video, bir indirme, sohbet medyası ya da çok yazan bir uygulamadır.", ::checkSuddenlyFull,
        listOf(tool("Big folders", "Büyük klasörler", "folders", "folder"), tool("What takes space", "Yeri ne kaplıyor", "typebreak", "filetypes"), tool("Find copies", "Kopyaları bul", "duplicates", "copy"),
            screen("Apps by size", "Boyuta göre uygulamalar", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, icon = "apps")), quick = false),
    Trouble("cache", TGroup.STORAGE, "Caches take a lot of space", "Önbellekler çok yer kaplıyor", "önbellek cache temizle junk çöp",
        "Caches are temporary copies. Apps make them again when needed; your data stays.", "Önbellek geçici kopyadır. Uygulama gerekince yeniden oluşturur; verilerin kalır.", ::checkSpace,
        listOf(tool("Cache cleaner", "Önbellek temizleyici", "cache", "clean")), quick = false),
    Trouble("copies", TGroup.STORAGE, "The same files many times", "Aynı dosyalar birkaç kez var", "kopya tekrar aynı dosya duplicate",
        "Pulse compares the contents of files and shows the copies. You choose what goes.", "Pulse dosya içeriklerini karşılaştırıp kopyaları gösterir. Neyin silineceğini sen seçersin.", null,
        listOf(tool("Find copies", "Kopyaları bul", "duplicates", "copy"))),
    Trouble("pulsespace", TGroup.STORAGE, "How much does Pulse keep?", "Pulse ne kadar yer tutuyor?", "pulse klasör download yedek güncelleme raporu yer",
        "Downloads, updates, backups and AI models are kept under Download/Pulse.", "İndirmeler, güncellemeler, yedekler ve AI modelleri Download/Pulse altında durur.", ::checkPulseSpace,
        listOf(tool("Big folders", "Büyük klasörler", "folders", "folder")), quick = false),
    Trouble("bin", TGroup.STORAGE, "Deleted files still take space", "Silinen dosyalar hâlâ yer kaplıyor", "silinen geri dönüşüm çöp kutusu recycle trash geri getir",
        "Deleted files wait in the recycle bin until it is emptied. Restore them there too.", "Silinen dosyalar kutu boşaltılana kadar bekler. Geri getirmek de oradan.", ::checkBin,
        listOf(tool("Recycle bin", "Geri dönüşüm kutusu", "page:recycle", "trash")), quick = false),
    Trouble("backup", TGroup.STORAGE, "Backups of Pulse", "Pulse yedekleri", "yedek backup geri yükle sil otomatik",
        "A copy of Pulse's data, saved weekly. You can make one now or delete old ones.", "Pulse verilerinin haftalık kopyası. Şimdi yedek alabilir ya da eskileri silebilirsin.", ::checkBackups,
        listOf(Fix("Back up now", "Şimdi yedekle", "save", work = { if (AutoBackup.run(it)) tx("Backup saved to Download/Pulse/Backup", "Yedek Download/Pulse/Backup'a kaydedildi") else tx("Backup failed: check free space and file access", "Yedek alınamadı: boş yeri ve dosya erişimini kontrol et") }),
            Fix("Turn weekly backup on", "Haftalık yedeği aç", "check", work = { AutoBackup.setEnabled(it, true); tx("On", "Açıldı") }, show = { !AutoBackup.enabled(it) }),
            Fix("Turn weekly backup off", "Haftalık yedeği kapat", "block", work = { AutoBackup.setEnabled(it, false); tx("Off", "Kapatıldı") }, show = { AutoBackup.enabled(it) })),
        extra = TExtra.BACKUPS),
    Trouble("sdcard", TGroup.STORAGE, "SD card or USB drive not found", "SD kart ya da USB bellek görünmüyor", "sd kart görünmüyor hafıza kartı usb otg",
        "Take it out, clean it and put it back. A card with another format must be formatted (this erases it).", "Çıkar, temizle, yeniden tak. Farklı biçimdeki kartın biçimlendirilmesi gerekir (içini siler).", ::checkSdCard,
        listOf(screen("Storage settings", "Depolama ayarları", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, icon = "sdcard")), quick = false),

    // ---- apps ----
    Trouble("oneapp", TGroup.APPS, "One app has a problem", "Bir uygulamada sorun var", "uygulama açılmıyor çöküyor kapanıyor durdu bildirim gelmiyor kasıyor app crash open",
        "Choose the app. First close it and open again, then clear its cache, then update or reinstall.", "Uygulamayı seç. Önce kapatıp aç, sonra önbelleğini temizle, sonra güncelle ya da yeniden kur.", null,
        extra = TExtra.APP),
    Trouble("install", TGroup.APPS, "An app will not install", "Uygulama kurulmuyor", "uygulama kurulmuyor apk yüklenmiyor kurulum hatası install",
        "Too little space, a blocked source, or a file made for another phone. \"App not installed\" over an old version often means another signature.",
        "Az yer, engelli kaynak ya da başka telefona göre dosya. Eski sürümün üstüne kurulmuyorsa genelde imza farklıdır.", ::checkInstall,
        listOf(Fix("Allow installs", "Kuruluma izin ver", "apkPackage", main = { pkgScreen(it, "android.settings.MANAGE_UNKNOWN_APP_SOURCES") }, show = { Build.VERSION.SDK_INT >= 26 }),
            tool("Free space", "Yer aç", "typebreak", "clean"))),
    Trouble("uninstall", TGroup.APPS, "An app will not uninstall", "Uygulama silinmiyor", "uygulama silinmiyor kaldıramıyorum uninstall",
        "A device admin app must be switched off first. Built-in apps can only be disabled.", "Cihaz yöneticisi olan uygulama önce kapatılmalı. Telefonla gelenler yalnızca devre dışı bırakılır.", ::checkAdmins,
        listOf(screen("Security settings", "Güvenlik ayarları", Settings.ACTION_SECURITY_SETTINGS, icon = "shield"), screen("All apps", "Tüm uygulamalar", Settings.ACTION_APPLICATION_SETTINGS, icon = "apps")), quick = false),
    Trouble("defaults", TGroup.APPS, "Links or files open in the wrong app", "Bağlantı ya da dosya yanlış uygulamada açılıyor", "varsayılan uygulama yanlış açılıyor default browser",
        "Change the default app, or remove the old choice.", "Varsayılan uygulamayı değiştir ya da eski seçimi kaldır.", null,
        listOf(screen("Default apps", "Varsayılan uygulamalar", "android.settings.MANAGE_DEFAULT_APPS_SETTINGS", Settings.ACTION_APPLICATION_SETTINGS, icon = "apps"))),
    Trouble("background", TGroup.APPS, "Apps or music stop in the background", "Uygulamalar ya da müzik arka planda duruyor", "arka plan müzik duruyor ekran kapanınca kapanıyor gecikiyor doze",
        "The phone limits apps to save battery. Allow the app to run unrestricted.", "Telefon pil için uygulamaları kısıtlar. Uygulamaya kısıtlamasız çalışma izni ver.", ::checkBackground,
        listOf(unrestrict, appInfo, tool("Background use", "Arka plan kullanımı", "bguse", "history"))),

    // ---- Pulse itself ----
    Trouble("pulsecrash", TGroup.PULSE, "Pulse crashes or closes", "Pulse çöküyor ya da kapanıyor", "pulse çöküyor kapanıyor hata durdu crash anr dondu",
        "Every crash is written down on this phone. Send the report to get it fixed, and update Pulse.", "Her çökme bu telefona yazılır. Düzeltilmesi için raporu gönder ve Pulse'ı güncelle.", ::checkPulseCrash,
        listOf(tool("Crash log", "Çökme kaydı", "crashlog", "bug"),
            Fix("Copy last crash", "Son çökmeyi kopyala", "copy", work = { c -> val e = crashEntries(c).firstOrNull(); if (e == null) tx("Nothing to copy", "Kopyalanacak bir şey yok") else { copyText(c, e); tx("Copied", "Kopyalandı") } }),
            Fix("Send last crash", "Son çökmeyi gönder", "share", work = { c -> val e = crashEntries(c).firstOrNull(); if (e == null) tx("Nothing to send", "Gönderilecek bir şey yok") else { shareText(c, e); "" } }),
            Fix("Ask me after a crash", "Çökünce bana sor", "bell", work = { CrashReport.setEnabled(it, true); tx("Pulse will offer to send a report", "Pulse rapor göndermeyi önerecek") }, show = { !CrashReport.enabled(it) }),
            appInfo)),
    Trouble("pulseslow", TGroup.PULSE, "Pulse is slow or stutters", "Pulse kasıyor ya da yavaş", "pulse kasıyor yavaş takılıyor donuyor lag rapor",
        "The lag report starts after 6 seconds and measures for 8: be on the slow screen then. It is saved to Download and copied.", "Kasma raporu 6 saniye sonra başlar, 8 saniye ölçer: o sırada yavaş ekranda ol. Download'a kaydedilip kopyalanır.", ::checkPulseSlow,
        listOf(lag, Fix("Turn analyzer on", "Analizciyi aç", "performance", work = { PulseDiag.setOn(it, true); tx("Analyzer on", "Analizci açık") }, show = { !PulseDiag.on(it) }),
            Fix("Copy analyzer report", "Analiz raporunu kopyala", "copy", work = { c -> copyText(c, PulseDiag.text(c, if (BuildConfig.ROOT_ALLOWED) PulseDiag.androidReport(c) else null)); tx("Copied", "Kopyalandı") }),
            tool("Performance", "Performans", "page:performance", "performance")), quick = false),
    Trouble("perms", TGroup.PULSE, "A feature of Pulse does nothing: permissions", "Pulse'ta bir özellik çalışmıyor: izinler", "izin eksik permission erişilebilirlik kullanım bildirim erişimi overlay",
        "Many features need their own permission. Turn on only the ones you use.", "Birçok özellik kendi iznini ister. Yalnızca kullandıklarını aç.", ::checkPermissions,
        listOf(Fix("All files", "Tüm dosyalar", "folder", main = { pkgScreen(it, "android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION") }, show = { !com.umutk.pulse.Compat.isStorageManager() }),
            Fix("Notifications", "Bildirimler", "bell", main = { openAppNotifications(it, it.packageName) }, show = { !notifyOk(it) }),
            Fix("Notification access", "Bildirim erişimi", "bell", main = { ListenerAccess.open(it) }, show = { !ListenerAccess.granted(it) }),
            screen("Usage access", "Kullanım erişimi", Settings.ACTION_USAGE_ACCESS_SETTINGS, icon = "history", show = { !usageAccess(it) }),
            Fix("Display over apps", "Üstte gösterme", "pip", main = { pkgScreen(it, "android.settings.action.MANAGE_OVERLAY_PERMISSION") }, show = { !overlayOk(it) }),
            screen("Accessibility", "Erişilebilirlik", Settings.ACTION_ACCESSIBILITY_SETTINGS, icon = "touch"),
            Fix("System settings", "Sistem ayarları", "settings", main = { pkgScreen(it, "android.settings.action.MANAGE_WRITE_SETTINGS") }, show = { !writeOk(it) }),
            unrestrict)),
    Trouble("widgets", TGroup.PULSE, "A widget is empty or does not update", "Widget boş ya da güncellenmiyor", "widget boş görünmüyor güncellenmiyor ana ekran",
        "Redraw it. If it stays empty, remove it and add it again, and lift battery limits.", "Yenile. Boş kalırsa kaldırıp yeniden ekle ve pil kısıtlamasını kaldır.", ::checkWidgets,
        listOf(Fix("Redraw widgets", "Widget'ları yenile", "refresh", work = ::redrawWidgets), unrestrict, appInfo)),
    Trouble("pulsebattery", TGroup.PULSE, "Pulse uses battery", "Pulse pil harcıyor", "pulse pil harcıyor arka plan uyanma",
        "The analyzer counts what wakes the phone. Turn off the features you do not use.", "Analizci telefonu neyin uyandırdığını sayar. Kullanmadığın özellikleri kapat.", null,
        listOf(Fix("Turn analyzer on", "Analizciyi aç", "performance", work = { PulseDiag.setOn(it, true); tx("Analyzer on. See Settings > Monitor.", "Analizci açık. Ayarlar > Monitör'e bak.") }, show = { !PulseDiag.on(it) }),
            Fix("Copy analyzer report", "Analiz raporunu kopyala", "copy", work = { c -> copyText(c, PulseDiag.text(c, if (BuildConfig.ROOT_ALLOWED) PulseDiag.androidReport(c) else null)); tx("Copied", "Kopyalandı") }),
            screen("Battery use", "Pil kullanımı", Intent.ACTION_POWER_USAGE_SUMMARY, icon = "battery"))),

    // ---- notifications ----
    Trouble("notif", TGroup.NOTIFY, "Notifications are missing or late", "Bildirimler gelmiyor ya da geç geliyor", "bildirim gelmiyor geç geliyor bildirimler yok notification",
        "Do Not Disturb, battery or data saving, or the app's own setting can block them.", "Rahatsız Etme, pil ya da veri tasarrufu veya uygulamanın kendi ayarı engelleyebilir.", ::checkNotify,
        listOf(Fix("Pulse notifications", "Pulse bildirimleri", "bell", main = { openAppNotifications(it, it.packageName) }), unrestrict,
            screen("Do Not Disturb", "Rahatsız Etme", "android.settings.ZEN_MODE_SETTINGS", Settings.ACTION_SOUND_SETTINGS, icon = "bell"))),
    Trouble("dnd", TGroup.NOTIFY, "Do Not Disturb keeps turning on", "Rahatsız Etme açık kalıyor", "rahatsız etme sessiz mod açılıyor dnd",
        "A schedule or an automatic rule turns it on.", "Bir zamanlama ya da otomatik kural açıyor.", ::checkDnd,
        listOf(screen("Do Not Disturb", "Rahatsız Etme", "android.settings.ZEN_MODE_SETTINGS", Settings.ACTION_SOUND_SETTINGS, icon = "bell"))),
    Trouble("popups", TGroup.NOTIFY, "Ads or pop-ups appear", "Reklam ya da açılır pencere çıkıyor", "reklam popup açılır pencere virüs adware",
        "An installed app shows them. Remove recently added apps you do not trust.", "Yüklü bir uygulama gösteriyor. Son eklenen, güvenmediğin uygulamaları kaldır.", ::checkPopups,
        listOf(screen("Apps over other apps", "Üstte gösterebilenler", "android.settings.action.MANAGE_OVERLAY_PERMISSION", icon = "pip"), screen("All apps", "Tüm uygulamalar", Settings.ACTION_APPLICATION_SETTINGS, icon = "apps"),
            screen("Accessibility", "Erişilebilirlik", Settings.ACTION_ACCESSIBILITY_SETTINGS, icon = "touch")), quick = false),

    // ---- sound ----
    Trouble("speaker", TGroup.AUDIO, "No sound or very low sound", "Ses yok ya da çok kısık", "hoparlör ses yok sessiz kısık müzik çalmıyor zil sound",
        "Volume, silent mode or a connected headset or Bluetooth device are the usual reasons.", "Genelde ses seviyesi, sessiz mod ya da bağlı kulaklık veya Bluetooth cihazı yüzündendir.", ::checkSound,
        listOf(Fix("Turn media up", "Medya sesini aç", "volume", work = { c ->
                val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * 2 / 3, AudioManager.FLAG_SHOW_UI); tx("Media volume raised", "Medya sesi yükseltildi")
            }),
            screen("Sound settings", "Ses ayarları", Settings.ACTION_SOUND_SETTINGS, icon = "volume"), screen("Bluetooth", "Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, icon = "wifi"),
            shellFix("Restart sound service", "Ses servisini yeniden başlat", "killall audioserver", "Sound service restarted", "Ses servisi yeniden başlatıldı", "Sound stops for a moment. Continue?", "Ses kısa süre kesilir. Devam edilsin mi?"))),
    Trouble("mic", TGroup.AUDIO, "The microphone does not work", "Mikrofon çalışmıyor", "mikrofon mic ses kaydı sesim gitmiyor duyulmuyor",
        "A permission, the privacy switch or another app using it. Also clean the small hole.", "İzin, gizlilik anahtarı ya da kullanan başka bir uygulama. Küçük deliği de temizle.", ::checkMic,
        listOf(screen("Privacy settings", "Gizlilik ayarları", "android.settings.PRIVACY_SETTINGS", icon = "shield"), appInfo)),

    // ---- network ----
    Trouble("internet", TGroup.NETWORK, "No internet or Wi-Fi keeps dropping", "İnternet yok ya da Wi-Fi kopuyor", "internet yok wifi wi-fi bağlantı kopuyor çekmiyor yavaş",
        "Turn Wi-Fi off and on, restart the router, or forget the network and join again.", "Wi-Fi'yi kapatıp aç, modemi yeniden başlat ya da ağı unutup yeniden bağlan.", ::checkInternet,
        listOf(screen("Internet panel", "İnternet paneli", "android.settings.panel.action.INTERNET_CONNECTIVITY", Settings.ACTION_WIFI_SETTINGS, icon = "wifi"), screen("Wi-Fi", "Wi-Fi", Settings.ACTION_WIFI_SETTINGS, icon = "wifi"),
            shellFix("Restart Wi-Fi", "Wi-Fi'yi yeniden başlat", "svc wifi disable; sleep 3; svc wifi enable", "Wi-Fi restarted", "Wi-Fi yeniden başlatıldı", "Wi-Fi goes off for a few seconds. Continue?", "Wi-Fi birkaç saniye kapanır. Devam edilsin mi?"),
            tool("Speed test", "Hız testi", "speedtest", "speed"), tool("Change DNS", "DNS değiştir", "dns", "globe"), tool("Data usage", "Veri kullanımı", "netusage", "download"))),
    Trouble("bt", TGroup.NETWORK, "Bluetooth will not connect", "Bluetooth bağlanmıyor", "bluetooth bt kulaklık saat araba eşleşmiyor bağlanmıyor",
        "Charge the other device, keep it close and disconnect it from other phones.", "Diğer cihazı şarj et, yakında tut ve başka telefonlardan ayır.", ::checkBluetooth,
        listOf(screen("Bluetooth", "Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, icon = "wifi"),
            shellFix("Restart Bluetooth", "Bluetooth'u yeniden başlat", "svc bluetooth disable; sleep 3; svc bluetooth enable", "Bluetooth restarted", "Bluetooth yeniden başlatıldı", "Connected devices disconnect for a moment. Continue?", "Bağlı cihazlar kısa süre kopar. Devam edilsin mi?"))),
    Trouble("hotspot", TGroup.NETWORK, "Hotspot does not work", "Hotspot açılmıyor", "hotspot taşınabilir erişim noktası modem paylaşım",
        "Mobile data must work first. Some carriers block sharing.", "Önce mobil veri çalışmalı. Bazı operatörler paylaşımı engeller.", ::checkMobileData,
        listOf(screen("Hotspot settings", "Hotspot ayarları", "android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS, icon = "wifi")), quick = false),
    Trouble("nfc", TGroup.NETWORK, "NFC or tap to pay does not work", "NFC ya da temassız ödeme çalışmıyor", "nfc ödeme temassız okuma kart",
        "Turn NFC on, unlock the phone and take a thick case off.", "NFC'yi aç, telefonun kilidini aç, kalın kılıfı çıkar.", ::checkNfc,
        listOf(screen("NFC settings", "NFC ayarları", Settings.ACTION_NFC_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)), quick = false),

    // ---- phone ----
    Trouble("sim", TGroup.PHONE, "No signal, calls fail, SIM not seen", "Sinyal yok, arama düşüyor, SIM görünmüyor", "sim kart yok arama yapamıyorum çekmiyor sinyal calls",
        "Turn airplane mode on and off, or take the SIM out and put it back.", "Uçak modunu açıp kapat ya da SIM'i çıkarıp yeniden tak.", ::checkSim,
        listOf(screen("Mobile network", "Mobil ağ", Settings.ACTION_DATA_ROAMING_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS, icon = "phone"), screen("Airplane mode", "Uçak modu", Settings.ACTION_AIRPLANE_MODE_SETTINGS))),
    Trouble("mobile", TGroup.PHONE, "Mobile data does not work", "Mobil veri çalışmıyor", "mobil veri internet yok 4g 5g data",
        "Check that data is on, the package has not run out, and roaming if abroad.", "Verinin açık olduğunu, paketin bitmediğini, yurt dışındaysan dolaşımı kontrol et.", ::checkMobileData,
        listOf(screen("Mobile network", "Mobil ağ", Settings.ACTION_DATA_ROAMING_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS, icon = "phone"), tool("Data usage", "Veri kullanımı", "netusage", "download"))),
    Trouble("airplane", TGroup.PHONE, "Airplane mode stays on", "Uçak modu açık kalıyor", "uçak modu kapanmıyor airplane",
        "Turn it off in the settings.", "Ayarlardan kapat.", ::checkAirplane,
        listOf(screen("Airplane mode", "Uçak modu", Settings.ACTION_AIRPLANE_MODE_SETTINGS))),

    // ---- keyboard, home screen, touch ----
    Trouble("keyboard", TGroup.INPUT, "Keyboard does not show or is wrong", "Klavye açılmıyor ya da yanlış", "klavye yazı yazamıyorum klavye açılmıyor değişti keyboard",
        "Choose the keyboard again. If it is stuck, restart the phone or clear the keyboard's cache.", "Klavyeyi yeniden seç. Takıldıysa telefonu yeniden başlat ya da klavyenin önbelleğini temizle.", ::checkKeyboard,
        listOf(Fix("Choose keyboard", "Klavye seç", "keyboard", main = { (it.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }),
            screen("Turn keyboards on", "Klavyeleri aç", Settings.ACTION_INPUT_METHOD_SETTINGS, icon = "settings"), tool("Pulse Keyboard", "Pulse Klavye", "keyboard", "keyboard", BuildConfig.APP_KEYBOARD))),
    Trouble("launcher", TGroup.INPUT, "Home screen or launcher problem", "Ana ekran ya da başlatıcı sorunu", "launcher ana ekran başlatıcı simge kayboldu değişti home",
        "Choose your home screen again. If Pulse's one misbehaves, switch to the phone's own for a while.", "Ana ekranını yeniden seç. Pulse'ınki sorunluysa bir süre telefonunkine geç.", ::checkLauncher,
        listOf(screen("Choose home screen", "Ana ekran seç", "android.settings.HOME_SETTINGS", "android.settings.MANAGE_DEFAULT_APPS_SETTINGS", icon = "home"),
            tool("Pulse Launcher", "Pulse Başlatıcı", "launcher", "home", BuildConfig.APP_LAUNCHER), appInfo)),
    Trouble("touch", TGroup.INPUT, "Touch does not respond well", "Dokunmatik iyi çalışmıyor", "dokunmatik ekran dokunmuyor kendi kendine basıyor touch",
        "Clean and dry the screen, remove a bad protector, unplug a bad charger and restart.", "Ekranı sil ve kurula, kötü ekran koruyucuyu çıkar, bozuk şarj aletini çek, yeniden başlat.", null,
        listOf(screen("Accessibility", "Erişilebilirlik", Settings.ACTION_ACCESSIBILITY_SETTINGS, icon = "touch"), restartNote)),
    Trouble("sensor", TGroup.INPUT, "Rotation, compass or proximity wrong", "Döndürme, pusula ya da yakınlık yanlış", "sensör gyro ivme ışık yakınlık pusula",
        "Keep magnets away, move the phone in a figure eight for the compass, and restart.", "Mıknatısı uzak tut, pusula için telefonu sekiz çizerek gezdir, yeniden başlat.", ::checkSensors,
        listOf(restartNote), quick = false),

    // ---- display ----
    Trouble("rotate", TGroup.DISPLAY, "Screen does not rotate", "Ekran dönmüyor", "ekran dönmüyor otomatik döndürme yatay dikey rotate",
        "Auto-rotate may be off.", "Otomatik döndürme kapalı olabilir.", ::checkRotate,
        listOf(Fix("Turn auto-rotate on", "Otomatik döndürmeyi aç", "rotate", work = { put(it, Settings.System.ACCELEROMETER_ROTATION, 1, "Auto-rotate is on", "Otomatik döndürme açıldı") }))),
    Trouble("bright", TGroup.DISPLAY, "Screen is too dark", "Ekran çok karanlık", "ekran karanlık parlaklık kısık brightness",
        "Raise the brightness or turn adaptive brightness on.", "Parlaklığı artır ya da uyarlanabilir parlaklığı aç.", ::checkBright,
        listOf(Fix("Adaptive brightness", "Uyarlanabilir parlaklık", "light", work = { put(it, Settings.System.SCREEN_BRIGHTNESS_MODE, 1, "Adaptive brightness is on", "Uyarlanabilir parlaklık açıldı") }),
            screen("Display", "Ekran", Settings.ACTION_DISPLAY_SETTINGS, icon = "palette"))),
    Trouble("timeout", TGroup.DISPLAY, "Screen turns off too soon", "Ekran çok çabuk kapanıyor", "ekran kapanıyor ekran süresi uyuyor timeout",
        "Make the screen timeout longer.", "Ekran kapanma süresini uzat.", ::checkTimeout,
        listOf(Fix("Set 2 minutes", "2 dakika yap", "clock", work = { put(it, Settings.System.SCREEN_OFF_TIMEOUT, 120_000, "Screen timeout: 2 minutes", "Ekran süresi: 2 dakika") }),
            screen("Display", "Ekran", Settings.ACTION_DISPLAY_SETTINGS, icon = "palette"))),
    Trouble("font", TGroup.DISPLAY, "Text is too small or too big", "Yazılar çok küçük ya da büyük", "yazı boyutu küçük büyük font",
        "The font size or display size setting changed.", "Yazı boyutu ya da görüntü boyutu ayarı değişmiş.", ::checkFont,
        listOf(screen("Display", "Ekran", Settings.ACTION_DISPLAY_SETTINGS, icon = "palette"))),
    Trouble("colours", TGroup.DISPLAY, "Colours look wrong", "Renkler yanlış", "renkler yanlış siyah beyaz ters filtre gri",
        "A colour filter, inversion, bedtime or eye comfort mode may be on.", "Renk filtresi, ters çevirme, uyku ya da göz konforu modu açık olabilir.", ::checkColours,
        listOf(screen("Accessibility", "Erişilebilirlik", Settings.ACTION_ACCESSIBILITY_SETTINGS, icon = "palette"), screen("Display", "Ekran", Settings.ACTION_DISPLAY_SETTINGS, icon = "palette"),
            shellFix("Remove colour filters", "Renk filtrelerini kaldır", "settings put secure accessibility_display_inversion_enabled 0; settings put secure accessibility_display_daltonizer_enabled 0", "Filters removed", "Filtreler kaldırıldı"))),
    Trouble("refresh", TGroup.DISPLAY, "Screen is not smooth or flickers", "Ekran akıcı değil ya da titriyor", "ekran titriyor yanıp sönüyor akıcı hz 120 90",
        "Battery saver and heat lower the screen speed. Flicker that stays is a hardware fault.", "Pil tasarrufu ve ısınma ekran hızını düşürür. Geçmeyen titreme donanım arızasıdır.", ::checkRefresh,
        listOf(screen("Display", "Ekran", Settings.ACTION_DISPLAY_SETTINGS, icon = "palette"))),

    // ---- camera, photos ----
    Trouble("cam", TGroup.CAMERA, "Camera does not work", "Kamera çalışmıyor", "camera kamera bozuldu fotoğraf açılmıyor selfie siyah",
        "Close the camera app and other apps using it, then restart the phone.", "Kamera uygulamasını ve onu kullananları kapat, sonra telefonu yeniden başlat.", ::checkCamera,
        listOf(screen("All apps", "Tüm uygulamalar", Settings.ACTION_APPLICATION_SETTINGS, icon = "apps"),
            shellFix("Restart camera service", "Kamera servisini yeniden başlat", "killall cameraserver", "Camera service restarted", "Kamera servisi yeniden başlatıldı", "Open camera apps will close. Continue?", "Açık kamera uygulamaları kapanır. Devam edilsin mi?"), restartNote)),
    Trouble("torch", TGroup.CAMERA, "The torch stays on", "Fener açık kalıyor", "flash fener el feneri flaş",
        "An app left the light on.", "Bir uygulama ışığı açık bırakmış.", null,
        listOf(Fix("Turn torch off", "Feneri kapat", "flash", work = ::torchOff))),
    Trouble("gallery", TGroup.CAMERA, "Photos are missing from the gallery", "Fotoğraflar galeride yok", "fotoğraf galeride yok resimler görünmüyor video medya",
        "The list of photos is out of date, or they are in a hidden folder or the bin.", "Fotoğraf listesi eskimiş olabilir ya da gizli klasörde veya çöp kutusundalar.", null,
        listOf(Fix("Look again", "Yeniden tara", "refresh", work = ::rescanPhotos), tool("Recycle bin", "Geri dönüşüm kutusu", "page:recycle", "trash"))),
    Trouble("screenshot", TGroup.CAMERA, "Screenshot does not work", "Ekran görüntüsü alınmıyor", "ekran görüntüsü alınmıyor screenshot kaydedilmiyor",
        "Banking, streaming and private tabs block it on purpose. Otherwise storage may be full.", "Banka, yayın ve gizli sekmeler bilerek engeller. Değilse depolama dolu olabilir.", ::checkSpace,
        listOf(tool("Free space", "Yer aç", "typebreak", "clean")), quick = false),

    // ---- time, location ----
    Trouble("time", TGroup.LOCATION, "Wrong time or date", "Saat ya da tarih yanlış", "saat yanlış zaman tarih saat dilimi time",
        "Turn automatic time and time zone on.", "Otomatik saat ve saat dilimini aç.", ::checkTime,
        listOf(screen("Date & time", "Tarih ve saat", Settings.ACTION_DATE_SETTINGS, icon = "clock"))),
    Trouble("gps", TGroup.LOCATION, "Location is wrong or not found", "Konum yanlış ya da bulunamıyor", "gps konum yanlış harita bulamıyor navigasyon",
        "Turn precise location on and go outside.", "Hassas konumu aç ve dışarı çık.", ::checkLocation,
        listOf(screen("Location settings", "Konum ayarları", Settings.ACTION_LOCATION_SOURCE_SETTINGS, icon = "location"))),

    // ---- security, system ----
    Trouble("lock", TGroup.SECURITY, "Fingerprint or screen lock problem", "Parmak izi ya da ekran kilidi sorunu", "parmak izi okuyucu kilit açılmıyor şifre yüz",
        "Delete the fingerprint and add it again.", "Parmak izini silip yeniden ekle.", ::checkLock,
        listOf(screen("Security settings", "Güvenlik ayarları", Settings.ACTION_SECURITY_SETTINGS, icon = "lock"))),
    Trouble("developer", TGroup.SECURITY, "Developer options or USB debugging on", "Geliştirici seçenekleri ya da USB hata ayıklama açık", "geliştirici seçenekleri usb hata ayıklama adb developer",
        "They change how apps behave and some banking apps refuse to open.", "Uygulamaların davranışını değiştirir, bazı banka uygulamaları açılmaz.", ::checkDeveloper,
        listOf(screen("Developer options", "Geliştirici seçenekleri", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, Settings.ACTION_DEVICE_INFO_SETTINGS))),
    Trouble("update", TGroup.SECURITY, "System or app updates fail", "Güncelleme başarısız", "güncelleme yüklenmiyor sistem güncellemesi play store hata update",
        "Free some space, use Wi-Fi, charge above half and try again.", "Yer aç, Wi-Fi kullan, pili yarının üstüne çıkar, yeniden dene.", ::checkUpdate,
        listOf(screen("System update", "Sistem güncellemesi", "android.settings.SYSTEM_UPDATE_SETTINGS", Settings.ACTION_DEVICE_INFO_SETTINGS, icon = "refresh"), screen("Date & time", "Tarih ve saat", Settings.ACTION_DATE_SETTINGS, icon = "clock")), quick = false),
)
