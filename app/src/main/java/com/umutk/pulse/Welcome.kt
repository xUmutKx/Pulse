package com.umutk.pulse

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.clickable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The launcher icon as a bitmap. It is an adaptive-icon XML, which Compose's painterResource and imageResource
 * cannot load (that crashed the first start), so it is drawn through the Android Drawable instead.
 */
@Composable
fun rememberLauncherLogo(): ImageBitmap {
    val ctx = LocalContext.current
    return remember(ctx) { ContextCompat.getDrawable(ctx, R.mipmap.ic_launcher)!!.toBitmap(288, 288).asImageBitmap() }
}

/** Shown once, after the splash, on the first start: what Pulse does, what it is built from, and its size. */
/** The installed version name: the welcome (with what is new) shows again after every update. */
fun appVersionName(c: android.content.Context): String =
    runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName.orEmpty() }.getOrDefault("")

@Composable
fun Welcome(onDone: () -> Unit) {
    val ctx = LocalContext.current
    fun finish() {
        ctx.getSharedPreferences("p", android.content.Context.MODE_PRIVATE).edit().putBoolean("welcomed", true).putString("seen_version", appVersionName(ctx)).apply()
        // the one Shizuku question: only when it runs and Pulse has no root to fall back on; never on later starts
        Shell.refreshShizuku()
        if (Shell.root != true && Shell.shizuku == 1) Shell.askShizuku(ctx)
        onDone()
    }
    Column(Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = pageGutter).padding(top = 40.dp, bottom = 24.dp)) {
        Image(rememberLauncherLogo(), null, Modifier.size(72.dp))
        Text(tr("Welcome to Pulse", "Pulse'a hoş geldin"), color = T.text, fontSize = 28.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 12.dp))
        Text(tr("A task manager for Android that looks like the Windows one, with tools for the rest of the phone.",
            "Windows'a benzeyen bir Android görev yöneticisi, telefonun geri kalanı için araçlarla birlikte."),
            color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))

        // prominent disclosure for the Accessibility API: shown on the first start of every version, before any of its services is switched on
        // one switch per Accessibility service: it shows whether the service is on; a tap opens Accessibility settings, where Android turns it on or off
        val accLifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
        var accTick by remember { mutableIntStateOf(0) }
        androidx.compose.runtime.DisposableEffect(accLifecycle) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) accTick++ }
            accLifecycle.addObserver(observer)
            onDispose { accLifecycle.removeObserver(observer) }
        }
        WelcomeCard(tr("Accessibility", "Erişilebilirlik")) {
            WelcomeLine(tr("Pulse uses the Accessibility service for four features. Each one is switched on in Accessibility settings:",
                "Pulse dört özellik için Erişilebilirlik servisini kullanır. Her biri Erişilebilirlik ayarlarında açılır:"))
            WelcomeLine(tr("None of them is required: you can press Start below and turn them on later.", "Hiçbiri şart değil: aşağıdaki Başla'ya basıp sonra da açabilirsin."))
            for (s in ACCESS_ROWS) {
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(tr(s.titleEn, s.titleTr), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(tr(s.descEn, s.descTr), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                    PSwitch(accessOn(ctx, s.cls, accTick), { v ->
                        // on: switched on in the background with root / Shizuku / the grant (the settings open only without them); off: the settings page
                        if (v) com.umutk.pulse.features.A11yRepair.enableOrOpen(ctx, s.cls) { accTick++ } else openAccessibilitySettings(ctx)
                    })
                }
            }
            WelcomeLine(tr("Pulse reads only what it needs on this phone. Nothing from the screen is sent off the device.",
                "Pulse yalnızca bu telefonda ihtiyacı olanı okur. Ekrandaki hiçbir şey cihazdan dışarı gönderilmez."))
        }

        WelcomeCard(tr("What's new", "Yenilikler")) {
            WelcomeLine(tr("Emoji suggestions show one exact match in the rightmost slot, keeping word suggestions visible in portrait and landscape. GIF is grouped with the emoji categories.",
                "Emoji önerileri dikey ve yatay düzende kelime önerilerini koruyup en sağda tek tam eşleşme gösterir. GIF, emoji kategorilerine eklendi."))
            WelcomeLine(tr("The iOS keyboard has a gradient board and softly raised keys. QWERTY, T9, PC, gamepad, one-handed and split layouts each have a preview; tool order is easier to see and change.",
                "iOS klavyede degradeli zemin ve yumuşak kabartmalı tuşlar var. QWERTY, T9, PC, gamepad, tek elle ve bölünmüş düzenlerin ayrı önizlemesi bulunur; araç sırası daha kolay görülüp değiştirilebilir."))
            WelcomeLine(tr("The Love chat theme now uses red and pink outgoing bubbles; other message themes are unchanged.",
                "Aşk sohbet teması artık kırmızı ve pembe giden mesaj balonları kullanıyor; diğer temalar değişmedi."))
            WelcomeLine(tr("Hold the space bar to open system Circle to Search, Google Lens, or the installed CircleToSearch app; sliding still moves the cursor.",
                "Sistem Circle to Search'ü, Google Lens'i veya yüklü CircleToSearch uygulamasını açmak için boşluk tuşunu basılı tut; kaydırmak imleci hareket ettirmeye devam eder."))
            WelcomeLine(tr("The Windows 11 glass look no longer crashes an extra app while its window blur is starting.",
                "Windows 11 cam görünümü, pencere bulanıklığı başlarken ek uygulamanın çökmesine neden olmaz."))
            WelcomeLine(tr("Pull a video down for a black cinema view without rotating the phone; swipe up to return. Pinch or swipe the centre in fullscreen to zoom up to 500%, with brightness and volume on the sides.",
                "Telefonu döndürmeden siyah sinema görünümü için videoyu aşağı çek; dönmek için yukarı kaydır. Tam ekranda yakınlaştırmayı %500'e kadar parmakla veya ortada kaydırarak ayarla; parlaklık ve ses yanlarda."))
            WelcomeLine(tr("Office PDFs zoom around your fingers; Recents avoid duplicate files, and large text previews render only visible chunks.",
                "Office PDF'leri parmakların etrafında yakınlaşır; Son kullanılanlar yinelenen dosyaları göstermez, büyük metin önizlemeleri yalnızca görünen bölümleri işler."))
        }

        WelcomeCard(tr("Built from open source", "Açık kaynak parçalar")) {
            WelcomeLine(tr("Universal Dependencies treebanks (Turkish BOUN, Kenet and Penn, English EWT), CC BY-SA 4.0: the word pairs of the keyboard.",
                "Universal Dependencies ağaç bankaları (Türkçe BOUN, Kenet ve Penn, İngilizce EWT), CC BY-SA 4.0: klavyenin kelime çiftleri."))
            WelcomeLine(tr("FrequencyWords by hermitdave, CC BY-SA 4.0: the word lists of the keyboard.", "hermitdave'in FrequencyWords listesi, CC BY-SA 4.0: klavyenin kelime listeleri."))
            WelcomeLine(tr("Shizuku API, MIT licence (RikkaW).", "Shizuku API, MIT lisansı (RikkaW)."))
            WelcomeLine(tr("Microsoft Fluent System Icons, MIT licence: the outline icons of the Windows themes.",
                "Microsoft Fluent System Icons, MIT lisansı: Windows temalarındaki çizgi ikonlar."))
            WelcomeLine(tr("Windows XP icon pack by Matt Pettit, CC0 public domain dedication.",
                "Matt Pettit'in Windows XP ikon paketi, CC0 kamu malı adanmışlığı."))
            WelcomeLine(tr("Licence texts are in About, and in the repository's README.",
                "Lisans metinleri Hakkında bölümünde ve deponun README dosyasında."))
        }

        WelcomeCard(tr("Size and permissions", "Boyut ve izinler")) {
            WelcomeLine(tr("The app is about 44 MB, for arm64 phones with Android 10 or newer.",
                "Uygulama yaklaşık 44 MB, Android 10 veya üstü arm64 telefonlar için."))
            WelcomeLine(tr("Features that need a permission ask for it when you use them, and you can say no.",
                "İzin gerektiren özellikler, kullanırken izin ister; hayır diyebilirsin."))
            WelcomeLine(tr("Root and Shizuku are optional. Without them, Pulse shows less, and says so.",
                "Root ve Shizuku isteğe bağlı. Yoksa Pulse daha az bilgi gösterir ve bunu söyler."))
        }

        Spacer(Modifier.height(20.dp))
        PButton(tr("Start", "Başla"), Modifier.fillMaxWidth()) { finish() }
    }
}

@Composable
internal fun WelcomeCard(title: String, content: @Composable () -> Unit) {
    PCard(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Text(title, color = Look.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
internal fun WelcomeLine(text: String) {
    Text("•  $text", color = T.text, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
}

/** One Accessibility service of Pulse: its class, and the title and short description shown beside its switch. */
private class AccessRow(val cls: String, val titleEn: String, val titleTr: String, val descEn: String, val descTr: String)

private val ACCESS_ROWS = listOf(
    AccessRow("com.umutk.pulse.applock.LockService", "App Lock", "Uygulama kilidi",
        "Sees which app is in front, to lock it. Reads no content.", "Hangi uygulamanın önde olduğunu görür, kilitlemek için. İçerik okumaz."),
    AccessRow("com.umutk.pulse.features.CoverAccessibilityService", "Screen cover", "Ekran kapağı",
        "Draws over other apps. Reads no screen content.", "Diğer uygulamaların üstüne çizer. Ekran içeriğini okumaz."),
    AccessRow("com.umutk.pulse.extras.blackout.AppWatch", "BlackOut", "BlackOut",
        "Sees the app in front, to change its colors.", "Önde olan uygulamaya göre renkleri değiştirir."),
    AccessRow("com.umutk.pulse.extras.panels.PanelsService", "Panels", "Paneller",
        "Draws the edge panels, the edge handles and the gesture bar over apps; reads only which app is in front.", "Kenar panellerini, tutamaçları ve hareket çubuğunu uygulamaların üstüne çizer; yalnızca önde olan uygulamayı okur."),
    AccessRow("com.umutk.pulse.extras.keyboard.AccessKeyboardService", "Keyboard anywhere", "Her yerde klavye",
        "Shows a movable keyboard over apps; it writes into a focused text field or lets you copy text where there is none.", "Uygulamaların üstünde taşınabilir klavye açar; seçili alana yazar, alan yoksa metni kopyalamanı sağlar."),
)

/** True when the Accessibility service [cls] of this app is on (Android keeps the list in a secure setting; reading it needs no permission). */
private fun accessOn(c: android.content.Context, cls: String, @Suppress("UNUSED_PARAMETER") tick: Int): Boolean =
    runCatching {
        android.provider.Settings.Secure.getString(c.contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            .orEmpty().split(':').any { it.equals("${c.packageName}/$cls", ignoreCase = true) }
    }.getOrDefault(false)

/** Opens Accessibility settings, where the user turns a Pulse service on or off. Android does not let an app switch them itself. */
private fun openAccessibilitySettings(c: android.content.Context) {
    c.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** The first screen: the terms and privacy note (the person accepts them once), and what root and Shizuku are for. Pulse works without either. */
@Composable
fun SetupScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    var accepted by remember { mutableStateOf(false) }
    // step 1: the terms and permissions; step 2: which apps to use (each one picked gets its own icon on the home screen)
    var step by remember { mutableIntStateOf(1) }
    var diag by remember { mutableStateOf(com.umutk.pulse.features.PulseDiag.defaultOn(ctx)) }
    fun finish() {
        com.umutk.pulse.features.PulseDiag.setOn(ctx, diag)
        ctx.getSharedPreferences("p", android.content.Context.MODE_PRIVATE).edit()
            .putLong("terms_accepted_at", System.currentTimeMillis()).putString("terms_version", "1").apply()
        step = 2
    }
    if (step == 2) {
        SetupAppsStep {
            ctx.getSharedPreferences("p", android.content.Context.MODE_PRIVATE).edit().putBoolean("setup_done", true).apply()
            onDone()
        }
        return
    }
    Column(Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = pageGutter).padding(top = 40.dp, bottom = 24.dp)) {
        Image(rememberLauncherLogo(), null, Modifier.size(72.dp))
        Text(tr("Set up Pulse", "Pulse'u kur"), color = T.text, fontSize = 28.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 12.dp))
        Text(tr("Two things before you start.", "Başlamadan önce iki şey."), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
        // the one thing that is required, said plainly: everything else can be skipped and given later
        Text(tr("Only accepting the terms is required. Every permission below is optional: skip any of them, Pulse asks again when a feature needs it.",
            "Sadece koşulları kabul etmek gereklidir. Aşağıdaki izinlerin hepsi isteğe bağlıdır: istediğini atla, bir özellik gerektirdiğinde Pulse yeniden sorar."),
            color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
        WelcomeCard(tr("Terms and privacy", "Koşullar ve gizlilik")) {
            WelcomeLine(tr("Pulse keeps your files, music and settings on this phone. Nothing is sent to us.",
                "Pulse dosyalarını, müziğini ve ayarlarını bu telefonda tutar. Bize hiçbir şey gönderilmez."))
            WelcomeLine(tr("The Play version shows ads from Google AdMob. Google may use an advertising ID for them, and you can change that in your phone's settings.",
                "Play sürümü Google AdMob reklamları gösterir. Google bunlar için bir reklam kimliği kullanabilir; bunu telefonunuzun ayarlarından değiştirebilirsiniz."))
            WelcomeLine(tr("The terms of use and the privacy notice are in About.", "Kullanım koşulları ve gizlilik bildirimi Hakkında bölümünde."))
            // the whole line is the switch (a big target), not only the small box
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PCheck(accepted, { accepted = it })
                Text(tr("I have read and accept the terms and the privacy notice", "Koşulları ve gizlilik bildirimini okudum, kabul ediyorum"),
                    color = T.text, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
        PermissionsCard()
        // the analyzer and the crash log: kept only on this phone, and only when allowed here (Settings > Monitor changes it later)
        WelcomeCard(tr("Help improve Pulse", "Pulse'u geliştirmeye yardım et")) {
            Row(Modifier.fillMaxWidth().clickable { diag = !diag }, verticalAlignment = Alignment.CenterVertically) {
                PCheck(diag, { diag = it })
                Text(tr("Keep battery, performance and crash records on this phone. Nothing is sent.",
                    "Pil, performans ve çökme kayıtları bu telefonda tutulsun. Hiçbir şey gönderilmez."),
                    color = T.text, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
        WelcomeCard(tr("Root and Shizuku (optional)", "Root ve Shizuku (isteğe bağlı)")) {
            WelcomeLine(tr("Some tools need root or Shizuku: hiding games, Debloat, and keeping Pulse as the default keyboard.",
                "Bazı araçlar root veya Shizuku ister: oyunları gizlemek, Debloat ve Pulse'u varsayılan klavye olarak tutmak."))
            WelcomeLine(tr("Pulse works without either. Those tools just stay off until you give access in their settings.",
                "Pulse ikisi olmadan da çalışır. Bu araçlar, ayarlarından erişim verene kadar kapalı kalır."))
        }
        Box(Modifier.fillMaxWidth().padding(top = 18.dp), contentAlignment = Alignment.Center) {
            // always one button that works: it accepts the terms (when not ticked yet) and goes on; permissions are never needed to continue
            PButton(tr("Continue", "Devam"), onClick = { accepted = true; finish() })
        }
    }
}

/** The apps of step 2: launcher entry, the look's icon key, the name. */
private class SetupApp(val alias: String, val icon: String, val en: String, val tr: String)

private val SETUP_APPS = listOf(
    SetupApp("FilesLauncher", "extraFiles", "Files", "Dosyalar"),
    SetupApp("PhotosLauncher", "extraPhotos", "Photos", "Fotoğraflar"),
    SetupApp("MusicLauncher", "extraMusic", "Music player", "Müzik çalar"),
    SetupApp("VideoLauncher", "extraVideo", "Video player", "Video oynatıcı"),
    SetupApp("YtxLauncher", "extraVideo", "YTXTube", "YTXTube"),
    SetupApp("CameraLauncher", "camera", "Camera", "Kamera"),
    SetupApp("MapsLauncher", "location", "Maps", "Haritalar"),
    SetupApp("CalendarLauncher", "extraCalendar", "Calendar", "Takvim"),
    SetupApp("ContactsLauncher", "extraContacts", "Contacts", "Kişiler"),
    SetupApp("MessagesLauncher", "extraMessages", "Messages", "Mesajlar"),
    SetupApp("NotesLauncher", "extraNotes", "Notes", "Notlar"),
    SetupApp("VoiceLauncher", "extraVoice", "Voice recorder", "Ses kaydedici"),
    SetupApp("WeatherLauncher", "extraWeather", "Weather", "Hava durumu"),
    SetupApp("ClockLauncher", "extraClock", "Clock", "Saat"),
    SetupApp("CalculatorLauncher", "extraCalculator", "Calculator", "Hesap makinesi"),
    SetupApp("KeyboardLauncher", "extraKeyboard", "Keyboard", "Klavye"),
    SetupApp("CtsLauncher", "search", "Circle to Search", "Aramaya Çember"),
    SetupApp("GameHubLauncher", "extraGameHub", "Game Hub", "Oyun Merkezi"),
    SetupApp("ScreenRecLauncher", "extraScreenRec", "Screen recorder", "Ekran kaydı"),
    SetupApp("PaintLauncher", "extraPaint", "Paint", "Paint"),
    SetupApp("UcuzBulLauncher", "tag", "Ucuz Bul", "Ucuz Bul"),
    SetupApp("RotaBulLauncher", "compass", "Rota Bul", "Rota Bul"),
    SetupApp("RoutineLauncher", "bolt", "Routines", "Rutinler"),
)

/** Step 2 of the setup: the apps to use. A picked app's icon is put in Android's launcher; the others stay inside Pulse (they can be switched on later in Settings). */
@Composable
private fun SetupAppsStep(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val picked = remember { mutableStateMapOf<String, Boolean>() }
    Column(Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = pageGutter).padding(top = 40.dp, bottom = 24.dp)) {
        Text(tr("Step 2 of 2", "Adım 2 / 2"), color = T.sub, fontSize = 13.sp)
        Text(tr("Which apps do you want to use?", "Hangi uygulamaları kullanmak istersin?"), color = T.text, fontSize = 26.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 6.dp))
        Text(tr("Each one you pick gets its own icon on your home screen. You can change this any time in Settings.", "Seçtiğin her uygulama ana ekranında kendi ikonunu alır. İstediğin zaman Ayarlar'dan değiştirebilirsin."), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PChip(false, tr("All", "Tümü")) { SETUP_APPS.forEach { picked[it.alias] = true } }
            PChip(false, tr("None", "Hiçbiri")) { SETUP_APPS.forEach { picked[it.alias] = false } }
        }
        SETUP_APPS.forEach { a ->
            Row(Modifier.fillMaxWidth().clickable { picked[a.alias] = !(picked[a.alias] ?: false) }.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                PCheck(picked[a.alias] ?: false, { picked[a.alias] = it })
                Box(Modifier.padding(start = 8.dp).size(28.dp), contentAlignment = Alignment.Center) { PIcon(a.icon, Look.accent, 22.dp) }
                Text(tr(a.en, a.tr), color = T.text, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp))
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 22.dp), contentAlignment = Alignment.Center) {
            PButton(tr("Done", "Bitti"), onClick = {
                SETUP_APPS.forEach { a -> runCatching { com.umutk.pulse.extras.store.LauncherGlass.setShown(ctx, a.alias, picked[a.alias] ?: false) } }
                onDone()
            })
        }
    }
}

/** One permission group and the feature it serves. Nothing is asked until the box is ticked; a group left empty is skipped. */
private class PermItem(val title: String, val why: String, val perms: List<String>, val optional: Boolean, val icon: String = "info")

private fun permItems(): List<PermItem> = listOf(
    PermItem(tr("Files and music", "Dosyalar ve müzik"), tr("Shows your music, photos and videos.", "Müziğini, fotoğraflarını ve videolarını gösterir."),
        if (Build.VERSION.SDK_INT >= 33) listOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_IMAGES)
        else listOf(Manifest.permission.READ_EXTERNAL_STORAGE), optional = false, icon = "music"),
    PermItem(tr("Notifications", "Bildirimler"), tr("Music controls and download progress.", "Müzik kontrolleri ve indirme durumu."),
        if (Build.VERSION.SDK_INT >= 33) listOf(Manifest.permission.POST_NOTIFICATIONS) else emptyList(), optional = true, icon = "bell"),
    PermItem(tr("Contacts", "Kişiler"), tr("The Pulse contacts list.", "Pulse kişi listesi."), listOf(Manifest.permission.READ_CONTACTS), optional = true, icon = "users"),
    PermItem(tr("Calendar", "Takvim"), tr("The Pulse calendar.", "Pulse takvimi."), listOf(Manifest.permission.READ_CALENDAR), optional = true, icon = "calendar"),
    PermItem(tr("Phone calls", "Telefon aramaları"), tr("Call from Pulse contacts and the call history.", "Pulse kişilerinden arama yapma ve arama geçmişi."),
        listOf(Manifest.permission.CALL_PHONE, Manifest.permission.READ_CALL_LOG), optional = true, icon = "call"),
    PermItem(tr("Messages", "Mesajlar"), tr("Read and send text messages from Pulse.", "Pulse'tan kısa mesaj okuma ve gönderme."),
        listOf(Manifest.permission.READ_SMS, Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS), optional = true, icon = "messages"),
)

@Composable
private fun PermissionsCard() {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var asked by remember { mutableStateOf<PermItem?>(null) }
    val act = ctx as? android.app.Activity
    // after two refusals Android no longer shows its question: the app's own settings page opens instead, so the button never seems dead
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        tick++
        val it0 = asked; asked = null
        if (it0 != null && res.values.any { !it } && act != null && it0.perms.none { p -> androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(act, p) }) openAppSettings(ctx)
    }
    WelcomeCard(tr("Permissions", "İzinler")) {
        WelcomeLine(tr("All optional. Each one is for one feature: give the ones you want now, the rest when you need them.",
            "Hepsi isteğe bağlı. Her biri tek bir özellik için: istediklerini şimdi ver, kalanlarını gerektiğinde."))
        permItems().forEach { item ->
            val granted = remember(tick, item.title) { item.perms.isEmpty() || item.perms.all { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED } }
            val ask = { if (!granted && item.perms.isNotEmpty()) { asked = item; launcher.launch(item.perms.toTypedArray()) } }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PCheck(granted, { wanted -> if (wanted) ask() })
                Box(Modifier.padding(start = 8.dp).size(28.dp), contentAlignment = Alignment.Center) { PIcon(item.icon, Look.accent, 22.dp) }
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(item.title, color = T.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(item.why + " " + (if (item.optional) tr("Optional.", "İsteğe bağlı.") else tr("Recommended, not required.", "Önerilir, şart değil.")), color = T.sub, fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * The notes of the current version, shown once after an update, grouped by app: an app's icon and name, then its changes under it.
 * This list is written again for every release (it was left at an old version before, so an old note showed after an update).
 */
private val WHATS_NEW: List<Triple<String, String, List<String>>> = listOf(
    Triple("games", "Game Hub", listOf(
        tr("Willow Creek: a pixel farm with a village, animals, fishing, a sixty-floor mine and a mill to bring back.", "Söğütlü: köyü, hayvanları, balığı, altmış katlı madeni ve canlandırılacak değirmeniyle piksel çiftlik."),
        tr("Ember Crown: a die-rolling tale with your own hero and companions.", "Köz Tacı: kendi kahramanın ve yoldaşlarınla zarlı bir masal."),
        tr("A Share of the Candle: cards across a kilim in a dark 3D room (2D if you like), flasks, charms and a story with five endings.", "Mum Payı: karanlık 3B odada kilim üstünde kart (istersen 2B), şişeler, nişanlar ve beş sonlu bir hikâye."),
        tr("Black Ram: a camp of loyal animals by day, old spirits by night.", "Kara Koç: gündüz sadık hayvanlardan bir kamp, gece eski ruhlar."),
        tr("Lüfer: dive by day, run a fish house by night.", "Lüfer: gündüz dal, gece balık lokantasını işlet."),
        tr("Erlik's Gate: fight your way up out of the underworld.", "Erlik'in Kapısı: yeraltından yukarı savaşarak çık."),
        tr("Son Perde: a shadow play that starts again every night.", "Son Perde: her gece yeniden başlayan bir gölge oyunu."),
        tr("Under the Hive: a little bee explores 170 rooms under an old comb.", "Kovan Altı: küçük bir arı eski bir peteğin altındaki 170 odayı keşfeder."),
        tr("Cold Files: ten cases to solve from a phone, the papers and questioning.", "Kapanmamış Dosyalar: telefon, evrak ve sorguyla çözülecek on dosya."),
        tr("Game saves can be exported and imported.", "Oyun kayıtları dışa ve içe aktarılabiliyor."),
        tr("Imp Hunt: 116 creatures to find, catch and fight. They walk the street game too.", "Yumurcak Avı: bulunacak, yakalanacak, savaşacak 116 yaratık. Sokak oyununda da geziyorlar."),
        tr("Oba: a strategy game with villagers, four ages, one to three rivals.", "Oba: köylülü strateji oyunu, dört çağ, bir ile üç arası rakip."),
        tr("Potion House: six rooms, 52 effects, a map to brew on, 2D or 3D.", "İksirhane: altı oda, 52 etki, haritada iksir pişirme, 2B ya da 3B."),
        tr("Katmer: 120 charms, fifteen decks, a hand of the day, and a lesson that is played.", "Katmer: 120 uğur, on beş deste, günün eli ve oynayarak öğreten ders."),
        tr("Hush Word: tell the word without the five that are locked.", "Yasak Kelime: beş yasağı söylemeden kelimeyi anlat."),
        tr("Air hockey and table football.", "Hava hokeyi ve langırt."),
        tr("Tombala: two to twelve, numbers draw themselves.", "Tombala: 2-12 kişi, sayılar kendi çekiliyor."),
        tr("Online tables: send a link, everybody plays on their own phone.", "Online masalar: bağlantıyı gönder, herkes kendi telefonundan oynasın."),
        tr("Last Shell moved behind an old theatre's stage.", "Son Fişek eski bir tiyatronun kulisine taşındı."),
        tr("Hands at the table hold, reach and move.", "Masadakilerin elleri tutuyor, uzanıyor, oynatıyor."),
        tr("Games room: a neon library of every game.", "Oyun odası: bütün oyunların olduğu neon kütüphane."),
        tr("Two people at one table over Wi-Fi, a browser or Bluetooth.", "Wi-Fi, tarayıcı ya da Bluetooth ile aynı masada iki kişi."),
        tr("Deeds: fuller Istanbul, Paris, London, New York, Tokyo and countries.", "Tapu: dolu dolu İstanbul, Paris, Londra, New York, Tokyo ve ülkeler."),
        tr("Last Spoon: four more ways to play.", "Son Kaşık: dört yeni oynanış."),
        tr("Games room: boxes on a bookcase, and a door out to a terrace and a town.", "Oyun odası: kitaplıkta kutular, terasa ve şehre açılan kapı."),
        tr("Willow Frogs: a balance game for one to four.", "Söğüt Kurbağaları: bir ile dört kişilik denge oyunu."),
        tr("101 Okey and chess: lessons, and a coach that says why a move was good or not.", "101 Okey ve satranç: dersler ve hamlenin neden iyi ya da kötü olduğunu söyleyen koç."),
        tr("Games explain themselves the first time they are opened.", "Oyunlar ilk açılışta nasıl oynandığını gösterir."),
        tr("Chess: seven styles, thirteen materials, pieces that fight.", "Satranç: yedi stil, on üç malzeme, dövüşen taşlar."),
        tr("VoxelCraft: the old arm is back, tools sit in the fist.", "VoxelCraft: eski kol geri geldi, aletler yumrukta duruyor."),
    )),
    Triple("location", tr("Maps", "Haritalar"), listOf(
        tr("On its side: search and route at the left, the map in all the rest. Swipe the column away for the whole map.", "Yatayda: arama ve rota solda, geri kalan her yer harita. Paneli sola kaydırınca harita tam ekran olur."),
        tr("Your place has a thin ring instead of a blue sheet over the map.", "Konumda haritayı kaplayan mavi leke yerine ince halka."),
        tr("Touch the little person to pick the street view: Google or the game. Mapillary is in the settings.", "Küçük adama dokun, sokak görünümünü seç: Google ya da oyun. Mapillary ayarlarda."),
        tr("A whole address is found, with its quarter, building and door.", "Mahallesi, apartmanı ve kapı numarasıyla tam adres bulunuyor."),
        tr("Street View: earlier years, and a small map that shows where you look.", "Sokak Görünümü: geçmiş yıllar ve nereye baktığını gösteren küçük harita."),
        tr("The location button looks again when the place is old.", "Konum eskiyse düğme yeniden arıyor."),
        tr("Street game: a bazaar and couriers in Değirmenaltı, a campus with a seven-floor hospital, twin faculties and a festival hall.", "Sokak oyunu: Değirmenaltı'nda çarşı ve kuryeler; yedi katlı hastanesi, ikiz fakülteleri ve şenlik salonuyla kampüs."),
        tr("Street game: students' halls with rooms to walk into.", "Sokak oyunu: odalarına kadar gezilen öğrenci yurtları."),
        tr("An open bus line has a simpler bar.", "Açık otobüs hattının çubuğu sadeleşti."),
        tr("Street game: a corner for Ferhan Şensoy in the theatre of 1885.", "Sokak oyunu: Ses Tiyatrosu 1885'te Ferhan Şensoy köşesi."),
        tr("A turn card that draws the road; a shared route picture of your own.", "Yolu çizen dönüş kartı; kendine göre rota paylaşım resmi."),
        tr("Street game: detailed people everywhere, creatures caught on the spot.", "Sokak oyunu: herkes detaylı modellerden, yaratıklar olduğu yerde yakalanıyor."),
        tr("Street game: cash machines, fountains, steps, fuller shops.", "Sokak oyunu: ATM'ler, çeşmeler, merdivenler, dolu dükkânlar."),
        tr("Buses are called live only while they are; the others are grey, with the time last seen.", "Otobüse yalnız konumu yeniyse canlı deniyor; eskisi gri, son görülme saatiyle."),
    )),
    Triple("camera", tr("Camera", "Kamera"), listOf(
        tr("Front camera: a soft light that grows with the dark.", "Ön kamera: karanlığa göre artan yumuşak ışık."),
        tr("A black screen while a video is recorded.", "Video çekilirken siyah ekran."),
        tr("Lighter on the processor.", "İşlemciyi daha az yoruyor."),
    )),
    Triple("keyboard", tr("Keyboard", "Klavye"), listOf(
        tr("Far fewer right words are changed.", "Doğru yazılan kelimeler çok daha az değişiyor."),
    )),
    Triple("music", tr("Music", "Müzik"), listOf(
        tr("Opening the search brings the keyboard up.", "Arama açılınca klavye kendiliğinden geliyor."),
    )),
    Triple("image", tr("Photos", "Fotoğraflar"), listOf(
        tr("Merging albums takes effect at once.", "Albüm birleştirme hemen görünüyor."),
        tr("Smart search is on by itself.", "Akıllı arama kendiliğinden açık."),
    )),
    Triple("bolt", tr("Routines", "Rutinler"), listOf(
        tr("Alarm ranges, root, server and Pulse AI steps.", "Alarm aralığı, root, sunucu ve Pulse AI adımları."),
    )),
    Triple("folder", tr("Files", "Dosyalar"), listOf(
        tr("New folder in the place picker.", "Yer seçicide yeni klasör."),
        tr("APKs of system apps and the SD card open safely.", "Sistem uygulaması ve SD kart APK'ları sorunsuz açılıyor."),
    )),
    Triple("convert", tr("Converter", "Dönüştürücü"), listOf(
        tr("Quality, size and a large preview.", "Kalite, boyut ve büyük önizleme."),
    )),
    Triple("store", "Punk Store", listOf(
        tr("Readable messages in every colour, dates on reviews.", "Her renkte okunan mesajlar, yorumlarda tarih."),
    )),
    Triple("panel", tr("Edge panel", "Kenar paneli"), listOf(
        tr("The long-press menu is as wide as its lines.", "Uzun basınca açılan menü satırları kadar geniş."),
    )),
    Triple("lock", "App Lock", listOf(
        tr("A locked app is black in recents and while it opens.", "Kilitli uygulama son uygulamalarda ve açılırken siyah."),
    )),
    Triple("clock", tr("Clock", "Saat"), listOf(
        tr("Several named timers, alarms every 2 or 3 weeks, five widgets, seven languages.", "Adlı birden çok zamanlayıcı, 2-3 haftada bir alarm, beş widget, yedi dil."),
    )),
)

/** After an update: what is new in this version, nothing to set up again (permissions and terms were done on the first start). */
@Composable
fun WhatsNew(onDone: () -> Unit) {
    val ctx = LocalContext.current
    fun finish() { ctx.getSharedPreferences("p", android.content.Context.MODE_PRIVATE).edit().putBoolean("welcomed", true).putString("seen_version", appVersionName(ctx)).apply(); onDone() }
    Column(Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = pageGutter).padding(top = 40.dp, bottom = 24.dp)) {
        Image(rememberLauncherLogo(), null, Modifier.size(72.dp))
        Text(tr("Pulse is updated", "Pulse güncellendi"), color = T.text, fontSize = 28.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 12.dp))
        Text(tr("Version ", "Sürüm ") + appVersionName(ctx), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
        WelcomeCard(tr("What's new", "Yenilikler")) {
            WHATS_NEW.forEach { (ic, name, lines) ->
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { PIcon(ic, Look.accent, 22.dp) }
                    Text(name, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
                }
                lines.forEach { line ->
                    Row(Modifier.fillMaxWidth().padding(start = 38.dp, top = 4.dp), verticalAlignment = Alignment.Top) {
                        Text("•", color = T.sub, fontSize = 13.sp)
                        Text(line, color = T.text, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(start = 6.dp))
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 18.dp), contentAlignment = Alignment.Center) { PButton(tr("Continue", "Devam"), onClick = { finish() }) }
    }
}


/** The app's own page in Android settings (Permissions is one tap from there). */
private fun openAppSettings(c: android.content.Context) {
    runCatching {
        c.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + c.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        android.widget.Toast.makeText(c, tr("Open Permissions there and allow it", "Orada İzinler'e girip izin ver"), android.widget.Toast.LENGTH_LONG).show()
    }
}
