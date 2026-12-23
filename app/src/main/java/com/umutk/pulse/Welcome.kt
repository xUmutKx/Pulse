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
    Triple("extraMusic", tr("Music", "Müzik"), listOf(
        tr("Play next, repeat a chosen part with two handles, album order without fading, bookmarks, and long songs go on where you left.", "Sıradaki olarak çal, iki tutamaçla bölüm tekrarı, kesintisiz albüm sırası, yer imleri ve uzun parçada kaldığın yerden devam."),
        tr("Most played online songs are kept on the phone; a long \"all songs\" file or video is split into its songs.", "En çok dinlediğin internet şarkıları telefonda saklanıyor; tek parça \"tüm şarkılar\" dosyası veya videosu şarkılarına ayrılıyor."),
        tr("Android Auto, sending to a TV, your own server (WebDAV, SMB, Subsonic), scrobbling and ringtones.", "Android Auto, televizyona gönderme, kendi sunucun (WebDAV, SMB, Subsonic), dinleme kaydı ve zil sesi."),
    )),
    Triple("video", tr("Video", "Video"), listOf(
        tr("A-B repeat, audio delay, two subtitles at once, styled subtitles and night mode.", "A-B tekrarı, ses gecikmesi, aynı anda iki altyazı, biçimli altyazılar ve gece modu."),
        tr("Plays from network shares, sends to a TV, and gets lighter on weak or hot phones.", "Ağ paylaşımlarından oynatıyor, televizyona gönderiyor; zayıf veya ısınan telefonda hafifliyor."),
    )),
    Triple("play", tr("YTXTube", "YTXTube"), listOf(
        tr("Subscription groups, subscriptions without an account with new video notices, chapters and a sleep timer.", "Abonelik grupları, hesapsız abonelik ve yeni video bildirimi, bölümler ve uyku zamanlayıcı."),
        tr("Words can be blocked, and DeArrow titles and thumbnails can be turned on.", "Kelime engelleme ve isteğe bağlı DeArrow başlık ve kapakları."),
    )),
    Triple("folder", tr("Files", "Dosyalar"), listOf(
        tr("Fixed: the storage size showed 274.9 GB on a 256 GB phone, and free space counted other apps' caches.", "Düzeltildi: 256 GB telefonda depolama 274,9 GB görünüyordu ve boş alana diğer uygulamaların önbelleği de sayılıyordu."),
        tr("Fixed: the automatic backup ran without end, filled the storage and made the phone slow.", "Düzeltildi: otomatik yedek bitmeden tekrar tekrar çalışıp depoyu dolduruyor ve telefonu kasıyordu."),
        tr("Tabs, two folders side by side, compare and hash, similar and blurry photos, leftovers of removed apps, and what grew.", "Sekmeler, yan yana iki klasör, karşılaştırma ve hash, benzer ve bulanık fotoğraflar, silinen uygulama kalıntıları ve ne büyüdü."),
        tr("Pulse's temporary files clean themselves, you are warned when storage runs low, and the free space stays current.", "Pulse'un geçici dosyaları kendiliğinden siliniyor, depo dolarken uyarı geliyor, boş alan bilgisi güncel kalıyor."),
    )),
    Triple("bug", tr("Troubleshoot", "Sorun giderme"), listOf(
        tr("Everyday problems in plain words, with real checks, fix buttons and a report you can share.", "Günlük sorunlar sade dille; gerçek kontroller, çözüm düğmeleri ve paylaşılabilir rapor."),
    )),
    Triple("book", tr("Guide", "Rehber"), listOf(
        tr("Every app and main feature is explained, with search.", "Her uygulama ve ana özellik anlatılıyor, arama var."),
    )),
    Triple("apps", tr("App manager", "Uygulama yöneticisi"), listOf(
        tr("Fixed: uninstalling could keep the app's data, so it vanished but no room came free.", "Düzeltildi: kaldırma uygulamanın verisini bırakabiliyordu; uygulama kayboluyor ama yer açılmıyordu."),
        tr("Filter groups open on a press; search and filters stay when you come back from an app.", "Filtre grupları basınca açılıyor; uygulamadan dönünce arama ve filtre yerinde kalıyor."),
    )),
    Triple("shield", tr("Passwords", "Şifreler"), listOf(
        tr("The passkey window is never empty: it shows a screen-lock button, and the last tries can be copied from the new passkey window.", "Passkey penceresi artık boş kalmıyor: ekran kilidi düğmesi çıkıyor; son denemeler yeni passkey penceresinden kopyalanabiliyor."),
    )),
    Triple("phone", tr("Alarms and notifications", "Alarmlar ve bildirimler"), listOf(
        tr("Fixed: notifications came in the phone's language instead of the one chosen in Pulse, and many of them had no Turkish text.", "Düzeltildi: bildirimler Pulse'ta seçilen dil yerine telefonun diliyle geliyordu; birçoğunun Türkçesi de yoktu."),
    )),
    Triple("terminal", tr("Terminal", "Terminal"), listOf(
        tr("envinfo says which environment a command runs in: Android shell, root, Shizuku or Termux, with its programs.", "envinfo, komutun nerede çalıştığını söylüyor: Android kabuğu, root, Shizuku ya da Termux; programlarıyla."),
        tr("The line you type stays above the keyboard.", "Yazdığın satır klavyenin üstünde kalıyor."),
    )),
    Triple("speed", tr("Battery and speed", "Pil ve hız"), listOf(
        tr("Power saving at low battery, a lag report, and less work with the screen off.", "Düşük pilde güç tasarrufu, kasma raporu ve ekran kapalıyken daha az iş."),
        tr("Less memory on weak phones; unused extra apps close themselves.", "Zayıf telefonda daha az bellek; kullanılmayan ek uygulamalar kendiliğinden kapanıyor."),
    )),
    Triple("location", tr("Maps", "Haritalar"), listOf(
        tr("A favourite bus line held down opens beside the other one in its own colour.", "Favori otobüs hattına basılı tutunca ayrı renkle birlikte açılıyor."),
        tr("Street game: it opens again, fewer parked cars and trees, moving traffic.", "Sokak oyunu yeniden açılıyor; daha az park araba ve ağaç, hareketli trafik."),
    )),
    Triple("phone", tr("Launcher", "Launcher"), listOf(
        tr("Linux desktops: pick the satellites' colour, and the desktop's windows get a glowing frame while they fly.", "Linux masaüstleri: uyduların rengi seçiliyor, uydular uçarken masaüstü pencereleri parlak çerçeve alıyor."),
        tr("The desktop bird drinks water.", "Masaüstü kuşu su içiyor."),
        tr("Kali and Linux desktops: a satellite system that follows and opens apps.", "Kali ve Linux masaüstlerinde uygulama açan uydu sistemi."),
    )),
    Triple("search", tr("Screen search", "Ekranda arama"), listOf(
        tr("The AI answer works with the online provider chosen in Pulse AI, so 32-bit and lite builds have it too.", "AI cevabı Pulse AI'da seçili internet sağlayıcısıyla çalışıyor; 32 bit ve lite sürümlerde de var."),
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
