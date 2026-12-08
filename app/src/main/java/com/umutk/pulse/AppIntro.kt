package com.umutk.pulse

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The first screen of each standalone app, shown once on its first start so the app says what it is before its page opens:
 * its launcher picture and name, what it does in one line, three things it has, the phone's newest files of its kind (when it
 * works with files), and Start. Drawn in the app's own look (the [PTheme] it runs in).
 */
internal class IntroSpec(val icon: String, val name: String, val line: String, val points: List<Pair<String, String>>, val recent: String? = null)

internal fun introSpec(key: String): IntroSpec? = when (key.substringBefore(':').let { if (key.startsWith("studio:")) key else it }) {
    "music" -> IntroSpec("launch_music", tr("Music player", "Müzik çalar"), tr("Your songs in Poweramp, Winamp, BitChord and more looks.", "Şarkıların Poweramp, Winamp, BitChord ve daha fazla görünümde."),
        listOf("music" to tr("Synced lyrics", "Eş zamanlı sözler"), "tune" to tr("Equalizer, Automix, DJ cuts", "Ekolayzır, Automix, DJ kesmeleri"), "image" to tr("Real canvas and covers", "Gerçek canvas ve kapaklar")), "audio")
    "video" -> IntroSpec("launch_video", tr("Video player", "Video oynatıcı"), tr("Plays every video on the phone.", "Telefondaki her videoyu oynatır."),
        listOf("search" to tr("Subtitles found online", "Altyazılar internetten"), "video" to tr("Mini window", "Mini pencere"), "tune" to tr("Speed, zoom, equalizer", "Hız, yakınlaştırma, ekolayzır")), "video")
    "page", "FilesLauncher", "files" -> IntroSpec("launch_files", tr("Files", "Dosyalar"), tr("Every file and folder on the phone.", "Telefondaki tüm dosya ve klasörler."),
        listOf("search" to tr("Fast search", "Hızlı arama"), "folder" to tr("Tabs and recent files", "Sekmeler ve son dosyalar"), "delete" to tr("Cache cleaner", "Önbellek temizleyici")), "doc")
    "photos", "win" -> IntroSpec("launch_photos", tr("Photos", "Fotoğraflar"), tr("Your pictures and videos.", "Resimlerin ve videoların."),
        listOf("image" to tr("Albums and favourites", "Albümler ve favoriler"), "edit" to tr("Edit in Studio", "Studio'da düzenle"), "search" to tr("Google Lens", "Google Lens")), "image")
    "calendar" -> IntroSpec("launch_calendar", tr("Calendar", "Takvim"), tr("Events and reminders.", "Etkinlikler ve hatırlatıcılar."),
        listOf("calendar" to tr("Day, week, month", "Gün, hafta, ay"), "bell" to tr("Reminders", "Hatırlatıcılar"), "palette" to tr("Its own look", "Kendi görünümü")))
    "contacts" -> IntroSpec("launch_contacts", tr("Contacts", "Kişiler"), tr("Your contacts and groups.", "Kişilerin ve grupların."),
        listOf("users" to tr("Groups", "Gruplar"), "search" to tr("Search", "Arama"), "palette" to tr("Its own look", "Kendi görünümü")))
    "office" -> IntroSpec("launch_office", "Office", tr("Word, Excel, PowerPoint and PDF.", "Word, Excel, PowerPoint ve PDF."),
        listOf("document" to tr("Open and edit", "Aç ve düzenle"), "edit" to tr("PDF tools", "PDF araçları"), "search" to tr("Find in the page", "Sayfada ara")), "doc")
    "browser" -> IntroSpec("launch_browser", tr("Browser", "Tarayıcı"), tr("The web with dark mode and no ads.", "Karanlık mod ve reklamsız web."),
        listOf("globe" to tr("Tabs", "Sekmeler"), "shieldOk" to tr("Ad blocking", "Reklam engelleme"), "palette" to tr("Dark pages", "Koyu sayfalar")))
    "calculator" -> IntroSpec("launch_calc", tr("Calculator", "Hesap makinesi"), tr("Standard, scientific and graphing.", "Standart, bilimsel ve grafik."),
        listOf("calc" to tr("Scientific", "Bilimsel"), "performance" to tr("Graphs, also 3D", "Grafikler, 3D dahil"), "tune" to tr("Converter", "Dönüştürücü")))
    "clock" -> IntroSpec("launch_clock", tr("Clock", "Saat"), tr("Alarms, world clock, stopwatch, timer.", "Alarm, dünya saati, kronometre, zamanlayıcı."),
        listOf("bell" to tr("Alarms", "Alarmlar"), "globe" to tr("World clock", "Dünya saati"), "timer" to tr("Timer", "Zamanlayıcı")))
    "notes" -> IntroSpec("launch_notes", tr("Notes", "Notlar"), tr("Notes and lists.", "Notlar ve listeler."),
        listOf("edit" to tr("Write", "Yaz"), "pin" to tr("Pin", "Sabitle"), "search" to tr("Search", "Ara")))
    "weather" -> IntroSpec("launch_weather", tr("Weather", "Hava durumu"), tr("Today and the days ahead.", "Bugün ve sonraki günler."),
        listOf("globe" to tr("Your places", "Yerlerin"), "thermal" to tr("Hourly", "Saatlik"), "bell" to tr("Warnings", "Uyarılar")))
    "ai" -> IntroSpec("launch_ai", "Pulse AI", tr("An assistant that runs on the phone.", "Telefonda çalışan bir asistan."),
        listOf("messages" to tr("Chat", "Sohbet"), "shieldOk" to tr("Private, on the phone", "Gizli, telefonda"), "document" to tr("Reads your saves", "Kayıtlarını okur")))
    "paint" -> IntroSpec("launch_paint", "Paint", tr("Draw and colour.", "Çiz ve boya."),
        listOf("edit" to tr("Brushes", "Fırçalar"), "palette" to tr("Colours", "Renkler"), "save" to tr("Save", "Kaydet")), "image")
    "terminal" -> IntroSpec("launch_terminal", "Terminal", tr("A shell on the phone.", "Telefonda bir kabuk."),
        listOf("apps" to tr("Commands", "Komutlar"), "history" to tr("History", "Geçmiş"), "settings" to tr("Settings", "Ayarlar")))
    "code" -> IntroSpec("launch_code", tr("Code", "Kod"), tr("A code editor.", "Bir kod düzenleyici."),
        listOf("document" to tr("Files", "Dosyalar"), "palette" to tr("Highlighting", "Renklendirme"), "search" to tr("Find", "Bul")), "doc")
    "ebook" -> IntroSpec("launch_books", tr("Books", "Kitaplar"), tr("Read your e-books.", "E-kitaplarını oku."),
        listOf("document" to "EPUB · PDF", "bookmark" to tr("Bookmarks", "Yer imleri"), "palette" to tr("Reading themes", "Okuma temaları")), "doc")
    "messages" -> IntroSpec("launch_messages", tr("Messages", "Mesajlar"), tr("Your SMS.", "SMS'lerin."),
        listOf("messages" to tr("Conversations", "Sohbetler"), "search" to tr("Search", "Arama"), "shieldOk" to tr("Spam filter", "Spam filtresi")))
    "screenrec" -> IntroSpec("launch_screenrec", tr("Screen recorder", "Ekran kaydı"), tr("Record the screen with sound.", "Ekranı sesle kaydet."),
        listOf("record" to tr("Record", "Kaydet"), "edit" to tr("Draw on the screen", "Ekrana çiz"), "mic" to tr("Microphone", "Mikrofon")), "video")
    "gamehub" -> IntroSpec("launch_gamehub", "Game Hub", tr("Your games in one place.", "Oyunların tek yerde."),
        listOf("apps" to tr("Library", "Kütüphane"), "timer" to tr("Play time", "Oynama süresi"), "image" to tr("Covers", "Kapaklar")))
    "keyboard" -> IntroSpec("launch_keyboard", tr("Keyboard", "Klavye"), tr("Pulse's keyboard.", "Pulse klavyesi."),
        listOf("palette" to tr("Themes", "Temalar"), "edit" to tr("Swipe typing", "Kaydırarak yazma"), "check" to tr("Autocorrect", "Otomatik düzeltme")))
    "palette" -> IntroSpec("launch_palette", "Palette", tr("The colours of a wallpaper.", "Bir duvar kağıdının renkleri."),
        listOf("image" to tr("Pick a picture", "Resim seç"), "palette" to tr("Its colours", "Renkleri"), "share" to tr("Share", "Paylaş")), "image")
    "studio:photo" -> IntroSpec("launch_photocraft", "PhotoCraft", tr("Image editing.", "Görüntü düzenleme."),
        listOf("layers" to tr("Layers, brush, crop", "Katmanlar, fırça, kırpma"), "tune" to tr("Adjustments", "Ayarlamalar"), "image" to tr("Filter Gallery", "Filtre galerisi")), "image")
    "studio:film" -> IntroSpec("launch_filmcraft", "FilmCraft", tr("Video editing, color and sound.", "Video düzenleme, renk ve ses."),
        listOf("video" to tr("Timeline and razor", "Zaman çizelgesi ve jilet"), "palette" to "Lumetri Color", "speak" to "Essential Sound"), "video")
    "studio:sound" -> IntroSpec("launch_soundcraft", "SoundCraft", tr("Recording and audio editing.", "Kayıt ve ses düzenleme."),
        listOf("mic" to tr("Record", "Kaydet"), "music" to tr("Trim and select", "Kırp ve seç"), "tune" to "AudioSuite"), "audio")
    "studio" -> IntroSpec("launch_studio", "Studio", tr("PhotoCraft, FilmCraft and SoundCraft.", "PhotoCraft, FilmCraft ve SoundCraft."),
        listOf("image" to "PhotoCraft", "video" to "FilmCraft", "music" to "SoundCraft"), "image")
    else -> null
}

private fun introSeen(c: Context, key: String) = c.getSharedPreferences("app_intro", 0).getBoolean(key, false)
internal fun setIntroSeen(c: Context, key: String) = c.getSharedPreferences("app_intro", 0).edit().putBoolean(key, true).apply()

/** A newest file of a kind on the phone: its name, its picture (images and videos) and its uri. */
internal class RecentFile(val name: String, val uri: Uri, val thumb: Bitmap?)

internal fun recentFiles(c: Context, kind: String, n: Int = 8): List<RecentFile> = runCatching {
    val base = when (kind) {
        "image" -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        "video" -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        "audio" -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        else -> MediaStore.Files.getContentUri("external")
    }
    // songs only: call and voice recordings are audio files too, and the newest one was shown as the music player's first "song"
    val sel = if (kind == "doc") "${MediaStore.MediaColumns.MIME_TYPE} LIKE 'application/%'"
        else if (kind == "audio") "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.MediaColumns.DATA} NOT LIKE '%/Call%' AND ${MediaStore.MediaColumns.DATA} NOT LIKE '%/Recordings/%' AND ${MediaStore.MediaColumns.DATA} NOT LIKE '%/Recorder/%'"
        else null
    val out = ArrayList<RecentFile>()
    c.contentResolver.query(base, arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME), sel, null, "${MediaStore.MediaColumns.DATE_MODIFIED} DESC")?.use { cur ->
        while (cur.moveToNext() && out.size < n) {
            val u = android.content.ContentUris.withAppendedId(base, cur.getLong(0))
            val th = if (kind == "audio") (if (android.os.Build.VERSION.SDK_INT >= 29) runCatching { c.contentResolver.loadThumbnail(u, android.util.Size(300, 300), null) }.getOrNull() else null)
            else if (kind == "image" || kind == "video") runCatching {
                if (android.os.Build.VERSION.SDK_INT >= 29) c.contentResolver.loadThumbnail(u, android.util.Size(240, 240), null)
                else @Suppress("DEPRECATION") (if (kind == "image") MediaStore.Images.Thumbnails.getThumbnail(c.contentResolver, cur.getLong(0), MediaStore.Images.Thumbnails.MINI_KIND, null)
                    else MediaStore.Video.Thumbnails.getThumbnail(c.contentResolver, cur.getLong(0), MediaStore.Video.Thumbnails.MINI_KIND, null))
            }.getOrNull() else null
            out += RecentFile(cur.getString(1) ?: "", u, th)
        }
    }
    out
}.getOrDefault(emptyList())

/** [content] behind the app's first screen, which shows once for [key] (a route or an app name). */
@Composable
fun AppIntroGate(key: String, th: PTheme, onRecent: ((Uri) -> Unit)? = null, content: @Composable () -> Unit) {
    val c = LocalContext.current
    val spec = remember(key) { introSpec(key) }
    var show by remember(key) { mutableStateOf(spec != null && !introSeen(c, key)) }
    Box(Modifier.fillMaxSize()) {
        content()
        if (show && spec != null && key.substringBefore(':') == "music") MusicIntro(spec, th) { setIntroSeen(c, key); show = false }
        else if (show && spec != null) AppIntro(spec, th, onRecent = { u -> setIntroSeen(c, key); show = false; onRecent?.invoke(u) }) { setIntroSeen(c, key); show = false }
    }
}

@Composable
private fun AppIntro(s: IntroSpec, th: PTheme, onRecent: (Uri) -> Unit, start: () -> Unit) {
    val c = LocalContext.current
    androidx.activity.compose.BackHandler { start() }
    val icon = remember(s.icon) { c.resources.getIdentifier(s.icon, "drawable", c.packageName) }
    val recent by produceState<List<RecentFile>>(emptyList(), s.recent) { val k = s.recent ?: return@produceState; value = withContext(Dispatchers.IO) { recentFiles(c, k) } }
    // a short rise of the icon, then the text and rows come in after it
    val rise = remember { Animatable(0f) }
    val rest = remember { Animatable(0f) }
    LaunchedEffect(Unit) { launch { rise.animateTo(1f, tween(420)) }; kotlinx.coroutines.delay(180); rest.animateTo(1f, tween(380)) }
    Box(Modifier.fillMaxSize().background(th.bg).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}.statusBarsPadding().navigationBarsPadding(), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(104.dp).graphicsLayer { alpha = rise.value; scaleX = .8f + .2f * rise.value; scaleY = scaleX; translationY = (1 - rise.value) * 40f }, contentAlignment = Alignment.Center) {
                if (icon != 0) Image(painterResource(icon), null, Modifier.size(104.dp).clip(RoundedCornerShape(24.dp)), contentScale = ContentScale.Fit)
            }
            Column(Modifier.graphicsLayer { alpha = rest.value; translationY = (1 - rest.value) * 24f }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(s.name, color = th.text, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp))
                Text(s.line, color = th.sub, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(24.dp))
                s.points.forEach { (ic, txt) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(th.radius)).background(th.panel).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon(ic, th.accent, 22.dp)
                        Text(txt, color = th.text, fontSize = 15.sp, modifier = Modifier.padding(start = 14.dp))
                    }
                }
                if (recent.isNotEmpty()) {
                    Text(tr("Recent", "Son dosyalar"), color = th.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp))
                    if (recent.any { it.thumb != null }) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        recent.forEach { f ->
                            Box(Modifier.size(84.dp).clip(RoundedCornerShape(th.radius)).background(th.panel).border(1.dp, th.line, RoundedCornerShape(th.radius)).clickable { onRecent(f.uri) }) {
                                f.thumb?.let { Image(remember(it) { it.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                            }
                        }
                    } else recent.take(5).forEach { f ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(th.radius)).clickable { onRecent(f.uri) }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon(if (s.recent == "audio") "music" else "document", th.sub, 18.dp)
                            Text(f.name, color = th.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
                Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(th.radius.coerceAtLeast(12.dp))).background(th.accent).clickable { start() }, contentAlignment = Alignment.Center) {
                    Text(tr("Start", "Başla"), color = if (th.accent.luminance() > .55f) Color.Black else Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun Color.luminance(): Float = .299f * red + .587f * green + .114f * blue


/**
 * The music player's first screen: the phone's own covers float around the screen at random places and angles, drifting slowly,
 * with the player's icon and name in the middle and one Start button. Without covers, softly coloured squares float instead.
 */
@Composable
private fun MusicIntro(s: IntroSpec, th: PTheme, start: () -> Unit) {
    val c = LocalContext.current
    androidx.activity.compose.BackHandler { start() }
    val icon = remember(s.icon) { c.resources.getIdentifier(s.icon, "drawable", c.packageName) }
    val covers by produceState<List<androidx.compose.ui.graphics.ImageBitmap>>(emptyList()) {
        value = withContext(Dispatchers.IO) { recentFiles(c, "audio", 40).mapNotNull { it.thumb }.distinctBy { it.getPixel(it.width / 2, it.height / 2) xor it.getPixel(it.width / 4, it.height / 3) }.take(14).map { it.asImageBitmap() } }
    }
    data class Spot(val x: Float, val y: Float, val rot: Float, val size: Float, val phase: Float, val speed: Float)
    val spots = remember {
        val r = kotlin.random.Random(System.nanoTime())
        // spread over a 4 x 4 grid with jitter, so covers do not pile up; the middle cells stay free for the name
        (0 until 16).filter { it !in setOf(5, 6, 9, 10) }.shuffled(r).map { cell ->
            Spot((cell % 4 + .15f + r.nextFloat() * .7f) / 4f, (cell / 4 + .15f + r.nextFloat() * .7f) / 4f, r.nextFloat() * 50f - 25f, 70f + r.nextFloat() * 60f, r.nextFloat() * 6.28f, .6f + r.nextFloat() * .8f)
        }
    }
    val t by androidx.compose.animation.core.rememberInfiniteTransition(label = "float").animateFloat(0f, 6.2832f,
        androidx.compose.animation.core.infiniteRepeatable(tween(14000, easing = androidx.compose.animation.core.LinearEasing)), label = "t")
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(900)) }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}) {
        val w = maxWidth; val h = maxHeight
        spots.forEachIndexed { i, sp ->
            val img = covers.getOrNull(i % covers.size.coerceAtLeast(1))
            val dx = kotlin.math.sin(t * sp.speed + sp.phase) * 10f
            val dy = kotlin.math.cos(t * sp.speed * .8f + sp.phase) * 14f
            Box(Modifier.offset(w * sp.x - sp.size.dp / 2, h * sp.y - sp.size.dp / 2).size(sp.size.dp)
                .graphicsLayer {
                    translationX = dx * density; translationY = dy * density + (1 - rise.value) * 120f * (if (i % 2 == 0) 1 else -1)
                    rotationZ = sp.rot + kotlin.math.sin(t + sp.phase) * 4f; alpha = rise.value * .9f
                    shadowElevation = 18f; shape = RoundedCornerShape(10.dp); clip = true
                }
                .background(if (img == null) th.accent.copy(alpha = .25f + (i % 4) * .12f) else Color.DarkGray)) {
                if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        // a dark middle so the name reads over the covers
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color.Black.copy(alpha = .85f), Color.Black.copy(alpha = .35f), Color.Transparent))))
        Column(Modifier.align(Alignment.Center).padding(24.dp).graphicsLayer { alpha = rise.value; scaleX = .9f + .1f * rise.value; scaleY = scaleX }, horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != 0) Image(painterResource(icon), null, Modifier.size(96.dp).clip(RoundedCornerShape(22.dp)), contentScale = ContentScale.Fit)
            Text(s.name, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
            Text(s.line, color = Color.White.copy(alpha = .7f), fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp).widthIn(max = 320.dp))
        }
        Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp).widthIn(max = 420.dp).fillMaxWidth().height(52.dp)
            .graphicsLayer { alpha = rise.value }.clip(RoundedCornerShape(26.dp)).background(th.accent).clickable { start() }, contentAlignment = Alignment.Center) {
            Text(tr("Start", "Başla"), color = if (th.accent.luminance() > .55f) Color.Black else Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
