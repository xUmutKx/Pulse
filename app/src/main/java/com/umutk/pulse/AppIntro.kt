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
import androidx.compose.ui.zIndex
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
 * its launcher picture and name, what it does in one line, six things it has (floating cards, each with a short detail), the
 * permissions it still needs (asked right there), the phone's newest files of its kind (when it works with files), and Start.
 * Drawn in the app's own look (the [PTheme] it runs in).
 */
internal class IntroPoint(val icon: String, val title: String, val sub: String)
internal class IntroSpec(val icon: String, val name: String, val line: String, val points: List<IntroPoint>, val recent: String? = null, val perms: String? = null)

private fun pt(icon: String, en: String, trk: String, enSub: String, trSub: String) = IntroPoint(icon, tr(en, trk), tr(enSub, trSub))

internal fun introSpec(key: String): IntroSpec? = when (key.substringBefore(':').let { if (key.startsWith("studio:")) key else it }) {
    "music" -> IntroSpec("launch_music", tr("Music player", "Müzik çalar"), tr("Your songs in Poweramp, Winamp, BitChord and more looks.", "Şarkıların Poweramp, Winamp, BitChord ve daha fazla görünümde."), listOf(
        pt("music", "Synced lyrics", "Eş zamanlı sözler", "Word by word, on the lock screen too", "Kelime kelime, kilit ekranında da"),
        pt("tune", "Equalizer and crossfade", "Ekolayzır ve geçiş", "Bands, presets, smooth song changes", "Bantlar, hazır ayarlar, yumuşak geçiş"),
        pt("image", "Canvas and covers", "Canvas ve kapaklar", "Moving covers, drawn covers when none", "Hareketli kapaklar, yoksa çizilmiş kapak"),
        pt("palette", "Player skins", "Oynatıcı görünümleri", "Poweramp, Winamp, BitChord, Material", "Poweramp, Winamp, BitChord, Material"),
        pt("globe", "Online music", "Çevrimiçi müzik", "YouTube Music, mixes made for you", "YouTube Music, sana özel karışımlar"),
        pt("download", "Lossless", "Kayıpsız", "Hi-Res search and download from addons", "Eklentilerden Hi-Res arama ve indirme")), "audio", "music")
    "video" -> IntroSpec("launch_video", tr("Video player", "Video oynatıcı"), tr("Plays every video on the phone.", "Telefondaki her videoyu oynatır."), listOf(
        pt("search", "Online subtitles", "Çevrimiçi altyazı", "Found and loaded inside the player", "Oynatıcının içinde bulunur ve yüklenir"),
        pt("video", "Mini window", "Mini pencere", "Keeps playing over other apps", "Diğer uygulamaların üstünde oynar"),
        pt("tune", "Speed and zoom", "Hız ve yakınlaştırma", "Pinch, fit, fill, any speed", "Sıkıştır, sığdır, doldur, her hız"),
        pt("touch", "Gestures", "Hareketler", "Brightness, volume and seeking by swipe", "Kaydırarak parlaklık, ses ve ileri sarma"),
        pt("volume", "Equalizer", "Ekolayzır", "Louder dialogue, fuller sound", "Daha net konuşma, dolgun ses"),
        pt("lock", "Lock", "Kilit", "Hide the player behind your fingerprint", "Oynatıcıyı parmak izinle kilitle")), "video", "video")
    "page", "FilesLauncher", "files" -> IntroSpec("launch_files", tr("Files", "Dosyalar"), tr("Every file and folder on the phone.", "Telefondaki tüm dosya ve klasörler."), listOf(
        pt("search", "Fast search", "Hızlı arama", "Names and the text inside documents", "Adlar ve belgelerin içindeki yazı"),
        pt("folder", "Tabs and recents", "Sekmeler ve sonlar", "Several folders open, last files first", "Birden çok klasör, son dosyalar önde"),
        pt("lock", "Locked folders", "Kilitli klasörler", "Fingerprint, hidden from galleries", "Parmak izi, galerilerden gizli"),
        pt("zip", "Archives", "Arşivler", "Zip, 7z, RAR: open, extract, compress", "Zip, 7z, RAR: aç, çıkar, sıkıştır"),
        pt("eyeOff", "Hide", "Gizle", "From Pulse, from galleries or every app", "Pulse'tan, galerilerden ya da her uygulamadan"),
        pt("clean", "Cleaner", "Temizleyici", "Caches, big files and duplicates", "Önbellek, büyük dosyalar ve kopyalar")), "doc", "files")
    "photos", "win" -> IntroSpec("launch_photos", tr("Photos", "Fotoğraflar"), tr("Your pictures and videos.", "Resimlerin ve videoların."), listOf(
        pt("image", "Albums", "Albümler", "Camera, screenshots, every folder", "Kamera, ekran görüntüleri, her klasör"),
        pt("heart", "Favourites", "Favoriler", "The ones you love, one tap away", "Sevdiklerin bir dokunuş uzakta"),
        pt("edit", "Edit in Studio", "Studio'da düzenle", "Crop, layers, filters, colour", "Kırp, katmanlar, filtreler, renk"),
        pt("search", "Google Lens", "Google Lens", "Search what is in a picture", "Resimdekini ara"),
        pt("calendar", "By date", "Tarihe göre", "Days and months at a glance", "Günler ve aylar bir bakışta"),
        pt("share", "Share", "Paylaş", "Send several at once", "Birden çoğunu birlikte gönder")), "image", "photos")
    "calendar" -> IntroSpec("launch_calendar", tr("Calendar", "Takvim"), tr("Events and reminders.", "Etkinlikler ve hatırlatıcılar."), listOf(
        pt("calendar", "Day, week, month", "Gün, hafta, ay", "Swipe between views", "Görünümler arasında kaydır"),
        pt("bell", "Reminders", "Hatırlatıcılar", "On time, with snooze", "Tam vaktinde, ertelemeli"),
        pt("users", "Your accounts", "Hesapların", "Google and the phone's calendars", "Google ve telefonun takvimleri"),
        pt("history", "Repeats", "Tekrarlar", "Daily, weekly, yearly events", "Günlük, haftalık, yıllık etkinlikler"),
        pt("search", "Search", "Arama", "Find any event", "Her etkinliği bul"),
        pt("palette", "Its own look", "Kendi görünümü", "Windows or Material, your choice", "Windows ya da Material, sen seç")), null, "calendar")
    "contacts" -> IntroSpec("launch_contacts", tr("Contacts", "Kişiler"), tr("Your contacts and groups.", "Kişilerin ve grupların."), listOf(
        pt("users", "Groups", "Gruplar", "Family, work, friends", "Aile, iş, arkadaşlar"),
        pt("search", "Search", "Arama", "Names, numbers and e-mails", "Ad, numara ve e-posta"),
        pt("call", "Call and history", "Arama ve geçmiş", "Call from the card, see the log", "Karttan ara, kaydı gör"),
        pt("pin", "Favourites", "Favoriler", "The people you call most on top", "En çok aradıkların üstte"),
        pt("qr", "Share as QR", "QR ile paylaş", "A contact in one scan", "Tek taramada kişi"),
        pt("palette", "Its own look", "Kendi görünümü", "Windows or Material, your choice", "Windows ya da Material, sen seç")), null, "contacts")
    "office" -> IntroSpec("launch_office", "Office", tr("Word, Excel, PowerPoint and PDF.", "Word, Excel, PowerPoint ve PDF."), listOf(
        pt("document", "Open and edit", "Aç ve düzenle", "Documents, sheets and slides", "Belgeler, tablolar ve slaytlar"),
        pt("edit", "PDF tools", "PDF araçları", "Merge, split, sign, compress", "Birleştir, böl, imzala, sıkıştır"),
        pt("search", "Find in the page", "Sayfada ara", "Every match highlighted", "Her eşleşme işaretli"),
        pt("palette", "Dark pages", "Koyu sayfalar", "Easy on the eyes at night", "Gece gözü yormaz"),
        pt("video", "Picture in picture", "Pencere içinde pencere", "Keep reading over other apps", "Diğer uygulamaların üstünde oku"),
        pt("convert", "Convert", "Dönüştür", "Save as PDF and more", "PDF ve fazlası olarak kaydet")), "doc", "office")
    "browser" -> IntroSpec("launch_browser", tr("Browser", "Tarayıcı"), tr("The web with dark mode and no ads.", "Karanlık mod ve reklamsız web."), listOf(
        pt("globe", "Tabs", "Sekmeler", "Many pages, one swipe apart", "Bir kaydırma uzakta birçok sayfa"),
        pt("shieldOk", "Ad blocking", "Reklam engelleme", "Fewer trackers, faster pages", "Daha az izleyici, daha hızlı sayfalar"),
        pt("palette", "Dark pages", "Koyu sayfalar", "Every site in dark", "Her site karanlık"),
        pt("download", "Downloads", "İndirmeler", "With Pulse's download manager", "Pulse indirme yöneticisiyle"),
        pt("bookmark", "Bookmarks", "Yer imleri", "Your sites saved", "Sitelerin kayıtlı"),
        pt("eyeOff", "Private tabs", "Gizli sekmeler", "Nothing kept after you close", "Kapatınca hiçbir şey kalmaz")), null, "browser")
    "calculator" -> IntroSpec("launch_calc", tr("Calculator", "Hesap makinesi"), tr("Standard, scientific and graphing.", "Standart, bilimsel ve grafik."), listOf(
        pt("calc", "Scientific", "Bilimsel", "Functions, powers, roots", "Fonksiyonlar, üsler, kökler"),
        pt("performance", "Graphs, also 3D", "Grafikler, 3D dahil", "Draw and turn any function", "Her fonksiyonu çiz ve döndür"),
        pt("convert", "Converter", "Dönüştürücü", "Units and currencies", "Birimler ve para birimleri"),
        pt("history", "History", "Geçmiş", "Every result kept", "Her sonuç saklanır"),
        pt("function", "Programmer", "Programcı", "Hex, binary, bit logic", "Hex, ikilik, bit mantığı"),
        pt("palette", "Looks", "Görünümler", "Windows and Material calculators", "Windows ve Material hesap makineleri")))
    "clock" -> IntroSpec("launch_clock", tr("Clock", "Saat"), tr("Alarms, world clock, stopwatch, timer.", "Alarm, dünya saati, kronometre, zamanlayıcı."), listOf(
        pt("bell", "Alarms", "Alarmlar", "Ring on the minute, gentle wake", "Tam dakikasında, yumuşak uyanış"),
        pt("globe", "World clock", "Dünya saati", "Every city you need", "İhtiyacın olan her şehir"),
        pt("timer", "Timers", "Zamanlayıcılar", "Several at once", "Aynı anda birkaç tane"),
        pt("stopwatch", "Stopwatch", "Kronometre", "Laps and splits", "Turlar ve ara süreler"),
        pt("calendar", "Repeats", "Tekrarlar", "Weekdays, weekends, any day", "Hafta içi, sonu, istediğin gün"),
        pt("palette", "Looks", "Görünümler", "Windows and Material clocks", "Windows ve Material saatleri")), null, "clock")
    "notes" -> IntroSpec("launch_notes", tr("Notes", "Notlar"), tr("Notes and lists.", "Notlar ve listeler."), listOf(
        pt("edit", "Write", "Yaz", "Notes, lists and checklists", "Notlar, listeler ve yapılacaklar"),
        pt("pin", "Pin", "Sabitle", "The important ones on top", "Önemliler en üstte"),
        pt("search", "Search", "Ara", "Every word of every note", "Her notun her kelimesi"),
        pt("bell", "Reminders", "Hatırlatıcılar", "A note that rings on time", "Vaktinde çalan not"),
        pt("palette", "Colours", "Renkler", "A colour for each note", "Her nota bir renk"),
        pt("lock", "Lock", "Kilit", "Private notes behind your fingerprint", "Parmak izinin arkasında gizli notlar")), null, "notes")
    "weather" -> IntroSpec("launch_weather", tr("Weather", "Hava durumu"), tr("Today and the days ahead.", "Bugün ve sonraki günler."), listOf(
        pt("globe", "Your places", "Yerlerin", "Where you are and anywhere else", "Bulunduğun yer ve her yer"),
        pt("thermal", "Hourly", "Saatlik", "The next hours in detail", "Sonraki saatler ayrıntılı"),
        pt("calendar", "Ten days", "On gün", "The days ahead", "Önümüzdeki günler"),
        pt("bell", "Warnings", "Uyarılar", "Storms, heat and frost", "Fırtına, sıcak ve don"),
        pt("light", "Sun and moon", "Güneş ve ay", "Sunrise, sunset, moon phase", "Gün doğumu, batımı, ay evresi"),
        pt("apps", "Widgets", "Widget'lar", "Weather on the home screen", "Ana ekranda hava durumu")), null, "weather")
    "ai" -> IntroSpec("launch_ai", "Pulse AI", tr("An assistant that runs on the phone.", "Telefonda çalışan bir asistan."), listOf(
        pt("messages", "Chat", "Sohbet", "Ask anything, follow up", "Her şeyi sor, devam et"),
        pt("shieldOk", "Private", "Gizli", "Runs on the phone, nothing sent", "Telefonda çalışır, hiçbir şey gitmez"),
        pt("document", "Reads your saves", "Kayıtlarını okur", "Notes and documents as context", "Notlar ve belgeler bağlam olarak"),
        pt("mic", "Voice", "Ses", "Speak instead of typing", "Yazmak yerine konuş"),
        pt("image", "Pictures", "Resimler", "Ask about a photo", "Bir fotoğrafı sor"),
        pt("download", "Models", "Modeller", "Pick the model that fits the phone", "Telefona uyan modeli seç")), null, "ai")
    "paint" -> IntroSpec("launch_paint", "Paint", tr("Draw and colour.", "Çiz ve boya."), listOf(
        pt("edit", "Brushes", "Fırçalar", "Pencil, marker, spray", "Kalem, keçeli, sprey"),
        pt("palette", "Colours", "Renkler", "Any colour, picked from the picture", "Her renk, resimden de seçilir"),
        pt("image", "Shapes", "Şekiller", "Lines, boxes, circles", "Çizgiler, kutular, daireler"),
        pt("undo", "Undo", "Geri al", "Step back as far as you want", "İstediğin kadar geri git"),
        pt("rotate", "Rotate and resize", "Döndür ve boyutlandır", "The canvas fits what you draw", "Tuval çizdiğine uyar"),
        pt("save", "Save", "Kaydet", "PNG and JPG to the gallery", "Galeriye PNG ve JPG")), "image", "paint")
    "terminal" -> IntroSpec("launch_terminal", "Terminal", tr("A shell on the phone.", "Telefonda bir kabuk."), listOf(
        pt("apps", "Commands", "Komutlar", "Every shell command", "Her kabuk komutu"),
        pt("shieldOk", "Root and Shizuku", "Root ve Shizuku", "Run with more rights when you have them", "Varsa daha fazla yetkiyle çalıştır"),
        pt("history", "History", "Geçmiş", "Earlier commands one tap away", "Önceki komutlar bir dokunuşta"),
        pt("keyboard", "Extra keys", "Ek tuşlar", "Ctrl, Tab, arrows", "Ctrl, Tab, oklar"),
        pt("copy", "Copy output", "Çıktıyı kopyala", "Select and share the text", "Yazıyı seç ve paylaş"),
        pt("settings", "Settings", "Ayarlar", "Font, size, colours", "Yazı tipi, boyut, renkler")), null, "terminal")
    "code" -> IntroSpec("launch_code", tr("Code", "Kod"), tr("A code editor.", "Bir kod düzenleyici."), listOf(
        pt("document", "Files", "Dosyalar", "Open any text or code file", "Her yazı ya da kod dosyasını aç"),
        pt("palette", "Highlighting", "Renklendirme", "Dozens of languages", "Onlarca dil"),
        pt("search", "Find and replace", "Bul ve değiştir", "Words and patterns", "Kelimeler ve kalıplar"),
        pt("undo", "Undo", "Geri al", "Every change can go back", "Her değişiklik geri alınır"),
        pt("keyboard", "Code keys", "Kod tuşları", "Brackets and symbols over the keyboard", "Klavyenin üstünde parantez ve simgeler"),
        pt("save", "Save", "Kaydet", "Straight back to the file", "Doğrudan dosyaya")), "doc", "code")
    "ebook" -> IntroSpec("launch_books", tr("Books", "Kitaplar"), tr("Read your e-books.", "E-kitaplarını oku."), listOf(
        pt("document", "EPUB and PDF", "EPUB ve PDF", "Your books in one shelf", "Kitapların tek rafta"),
        pt("bookmark", "Bookmarks", "Yer imleri", "Back where you left", "Kaldığın yere dön"),
        pt("palette", "Reading themes", "Okuma temaları", "Paper, sepia, night", "Kağıt, sepya, gece"),
        pt("height", "Text size", "Yazı boyutu", "Fonts and spacing", "Yazı tipleri ve aralık"),
        pt("search", "Search", "Ara", "Any word in the book", "Kitaptaki her kelime"),
        pt("speak", "Read aloud", "Sesli oku", "The phone reads to you", "Telefon sana okur")), "doc", "ebook")
    "messages" -> IntroSpec("launch_messages", tr("Messages", "Mesajlar"), tr("Your SMS.", "SMS'lerin."), listOf(
        pt("messages", "Conversations", "Sohbetler", "Every chat in bubbles", "Her sohbet balonlarda"),
        pt("search", "Search", "Arama", "Any word, any person", "Her kelime, her kişi"),
        pt("shieldOk", "Spam filter", "Spam filtresi", "Junk kept away", "Gereksizler uzakta"),
        pt("pin", "Pin", "Sabitle", "Important chats on top", "Önemli sohbetler üstte"),
        pt("clipboard", "Codes", "Kodlar", "One-time codes copied in a tap", "Tek kullanımlık kodlar tek dokunuşta"),
        pt("palette", "Looks", "Görünümler", "Windows or Material", "Windows ya da Material")), null, "messages")
    "screenrec" -> IntroSpec("launch_screenrec", tr("Screen recorder", "Ekran kaydı"), tr("Record the screen with sound.", "Ekranı sesle kaydet."), listOf(
        pt("record", "Record", "Kaydet", "Full quality, any length", "Tam kalite, her uzunluk"),
        pt("mic", "Sound", "Ses", "Phone sound and microphone", "Telefon sesi ve mikrofon"),
        pt("edit", "Draw on the screen", "Ekrana çiz", "Pens, colours, eraser", "Kalemler, renkler, silgi"),
        pt("touch", "Show touches", "Dokunuşları göster", "Every tap visible", "Her dokunuş görünür"),
        pt("pause", "Pause", "Duraklat", "Stop and go on in one file", "Tek dosyada dur ve devam et"),
        pt("share", "Share", "Paylaş", "Send the video right away", "Videoyu hemen gönder")), "video", "screenrec")
    "gamehub" -> IntroSpec("launch_gamehub", "Game Hub", tr("Your games in one place.", "Oyunların tek yerde."), listOf(
        pt("apps", "Library", "Kütüphane", "Every game on one shelf", "Her oyun tek rafta"),
        pt("timer", "Play time", "Oynama süresi", "Hours for each game", "Her oyun için saatler"),
        pt("image", "Box covers", "Kutu kapakları", "Your games as boxed copies", "Oyunların kutulu kopyalar gibi"),
        pt("performance", "Game menu", "Oyun menüsü", "FPS, do not disturb, screenshots", "FPS, rahatsız etme, ekran görüntüsü"),
        pt("eyeOff", "Hide games", "Oyunları gizle", "Off the home screen", "Ana ekrandan kaldır"),
        pt("flash", "Boost", "Hızlandır", "Close what slows the game", "Oyunu yavaşlatanı kapat")), null, "gamehub")
    "keyboard" -> IntroSpec("launch_keyboard", tr("Keyboard", "Klavye"), tr("Pulse's keyboard.", "Pulse klavyesi."), listOf(
        pt("palette", "Themes", "Temalar", "Windows, iOS, Material and more", "Windows, iOS, Material ve fazlası"),
        pt("edit", "Swipe typing", "Kaydırarak yazma", "Draw words with one finger", "Kelimeleri tek parmakla çiz"),
        pt("check", "Autocorrect", "Otomatik düzeltme", "Suggestions as you type", "Yazarken öneriler"),
        pt("clipboard", "Clipboard", "Pano", "Text, pictures and pinned clips", "Yazı, resim ve sabitlenmiş kesitler"),
        pt("emoji", "Emoji and GIF", "Emoji ve GIF", "Search by word", "Kelimeyle ara"),
        pt("mic", "Voice typing", "Sesle yazma", "Speak and it writes", "Konuş, o yazsın")), null, "keyboard")
    "palette" -> IntroSpec("launch_palette", "Palette", tr("The colours of a wallpaper.", "Bir duvar kağıdının renkleri."), listOf(
        pt("image", "Pick a picture", "Resim seç", "Any photo or wallpaper", "Her fotoğraf ya da duvar kağıdı"),
        pt("palette", "Its colours", "Renkleri", "The main tones, ready to use", "Ana tonlar, kullanıma hazır"),
        pt("copy", "Copy codes", "Kodları kopyala", "HEX and RGB in a tap", "Tek dokunuşta HEX ve RGB"),
        pt("apps", "Icon packs", "İkon paketleri", "Icons in those colours", "O renklerde ikonlar"),
        pt("download", "Wallpapers", "Duvar kağıtları", "4K pictures to download", "İndirilecek 4K resimler"),
        pt("share", "Share", "Paylaş", "Send the palette", "Paleti gönder")), "image", "palette")
    "studio:photo" -> IntroSpec("launch_photocraft", "PhotoCraft", tr("Image editing.", "Görüntü düzenleme."), listOf(
        pt("layers", "Layers", "Katmanlar", "Blend modes, masks, opacity", "Karışım modları, maskeler, opaklık"),
        pt("edit", "Brush and crop", "Fırça ve kırpma", "Paint, erase, straighten", "Boya, sil, düzelt"),
        pt("tune", "Adjustments", "Ayarlamalar", "Levels, curves, colour", "Düzeyler, eğriler, renk"),
        pt("image", "Filter Gallery", "Filtre galerisi", "Dozens of effects", "Onlarca efekt"),
        pt("undo", "History", "Geçmiş", "Every step can go back", "Her adım geri alınır"),
        pt("save", "Export", "Dışa aktar", "PNG, JPG, the project file", "PNG, JPG, proje dosyası")), "image", "paint")
    "studio:film" -> IntroSpec("launch_filmcraft", "FilmCraft", tr("Video editing, color and sound.", "Video düzenleme, renk ve ses."), listOf(
        pt("video", "Timeline", "Zaman çizelgesi", "Tracks, razor, trim", "Kanallar, jilet, kırpma"),
        pt("palette", "Lumetri Color", "Lumetri Color", "Grade every clip", "Her klibi renklendir"),
        pt("speak", "Essential Sound", "Essential Sound", "Dialogue, music, ambience", "Konuşma, müzik, ortam"),
        pt("layers", "Titles", "Başlıklar", "Text over the picture", "Resmin üstünde yazı"),
        pt("speed", "Speed", "Hız", "Slow motion and fast forward", "Ağır çekim ve hızlı"),
        pt("save", "Export", "Dışa aktar", "MP4 in the size you want", "İstediğin boyutta MP4")), "video", "paint")
    "studio:sound" -> IntroSpec("launch_soundcraft", "SoundCraft", tr("Recording and audio editing.", "Kayıt ve ses düzenleme."), listOf(
        pt("mic", "Record", "Kaydet", "Clean takes, many tracks", "Temiz kayıtlar, çok kanal"),
        pt("music", "Trim and select", "Kırp ve seç", "Cut to the sample", "Örneğine kadar kes"),
        pt("tune", "AudioSuite", "AudioSuite", "EQ, reverb, compressor", "EQ, yankı, sıkıştırıcı"),
        pt("volume", "Levels", "Seviyeler", "Fades and gain", "Geçişler ve kazanç"),
        pt("undo", "Undo", "Geri al", "Every edit can go back", "Her düzenleme geri alınır"),
        pt("save", "Export", "Dışa aktar", "WAV, MP3, M4A", "WAV, MP3, M4A")), "audio", "voice")
    "studio" -> IntroSpec("launch_studio", "Studio", tr("PhotoCraft, FilmCraft and SoundCraft.", "PhotoCraft, FilmCraft ve SoundCraft."), listOf(
        pt("image", "PhotoCraft", "PhotoCraft", "Layers, brushes, filters", "Katmanlar, fırçalar, filtreler"),
        pt("video", "FilmCraft", "FilmCraft", "Timeline, colour, sound", "Zaman çizelgesi, renk, ses"),
        pt("music", "SoundCraft", "SoundCraft", "Record and edit audio", "Ses kaydet ve düzenle"),
        pt("folder", "Projects", "Projeler", "Pick up where you left", "Kaldığın yerden devam"),
        pt("undo", "History", "Geçmiş", "Every step can go back", "Her adım geri alınır"),
        pt("save", "Export", "Dışa aktar", "Straight to the gallery", "Doğrudan galeriye")), "image", "paint")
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
    // a short rise of the icon, then the cards float in one after another
    val rise = remember { Animatable(0f) }
    val rest = remember { Animatable(0f) }
    LaunchedEffect(Unit) { launch { rise.animateTo(1f, tween(520)) }; kotlinx.coroutines.delay(160); rest.animateTo(1f, tween(900)) }
    val t by androidx.compose.animation.core.rememberInfiniteTransition(label = "float").animateFloat(0f, 6.2832f,
        androidx.compose.animation.core.infiniteRepeatable(tween(9000, easing = androidx.compose.animation.core.LinearEasing)), label = "t")
    // it closes by itself after 10 s
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(10_000); start() }
    // always opaque and over everything of the app (a see-through look let the app's own screen show through it)
    val solid = if (th.bg.alpha >= 1f) th.bg else androidx.compose.ui.graphics.lerp(if (th.dark) Color.Black else Color.White, th.bg.copy(alpha = 1f), th.bg.alpha)
    Box(Modifier.fillMaxSize().zIndex(100f).background(solid).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}) {
        // soft glows of the app's colour drifting behind everything
        IntroGlows(th, t)
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 520.dp).fillMaxWidth().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(top = 12.dp).size(112.dp).graphicsLayer {
                alpha = rise.value; scaleX = .8f + .2f * rise.value; scaleY = scaleX; translationY = (1 - rise.value) * 40f + kotlin.math.sin(t) * 6f * density
                shadowElevation = 24f * rise.value; shape = RoundedCornerShape(26.dp); clip = true
            }, contentAlignment = Alignment.Center) {
                if (s.icon == "launch_gamehub") Image(remember { com.umutk.pulse.extras.gamehub.GameHubIcon.picture() }, null, Modifier.size(112.dp), contentScale = ContentScale.Fit)
            else if (icon != 0) Image(painterResource(icon), null, Modifier.size(112.dp), contentScale = ContentScale.Fit)
            }
            Text(s.name, color = th.text, fontSize = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 18.dp).graphicsLayer { alpha = rest.value })
            Text(s.line, color = th.sub, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp).graphicsLayer { alpha = rest.value })
            Spacer(Modifier.height(22.dp))
            // the features as cards in two staggered columns, each one bobbing on its own rhythm
            s.points.chunked(2).forEachIndexed { row, pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEachIndexed { col, pnt ->
                        val k = row * 2 + col
                        val shown = ((rest.value * (s.points.size + 2)) - k).coerceIn(0f, 1f)
                        FloatCard(pnt, th, Modifier.weight(1f).padding(top = if (col == 1) 22.dp else 0.dp, bottom = 12.dp).graphicsLayer {
                            alpha = shown; translationY = (1 - shown) * 60f + kotlin.math.sin(t + k * 1.1f) * 5f * density
                            translationX = kotlin.math.cos(t * .7f + k) * 2.5f * density
                            rotationZ = (if (col == 0) -1.2f else 1.2f) + kotlin.math.sin(t + k) * .8f
                        })
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            // what the app still needs from the phone, asked right here
            s.perms?.let { IntroPerms(it, th, Modifier.graphicsLayer { alpha = rest.value }) }
            if (recent.isNotEmpty()) Column(Modifier.graphicsLayer { alpha = rest.value }) {
                Text(tr("Recent", "Son dosyalar"), color = th.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp))
                if (recent.any { it.thumb != null }) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    recent.forEachIndexed { i, f ->
                        Box(Modifier.size(88.dp).graphicsLayer { translationY = kotlin.math.sin(t * 1.3f + i) * 3f * density; rotationZ = kotlin.math.sin(t + i * .9f) * 2f; shadowElevation = 10f; shape = RoundedCornerShape(th.radius.coerceAtLeast(10.dp)); clip = true }
                            .background(th.panel).clickable { onRecent(f.uri) }) {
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
            Spacer(Modifier.height(26.dp))
            Box(Modifier.fillMaxWidth().height(52.dp).graphicsLayer { alpha = rest.value; shadowElevation = 12f; shape = RoundedCornerShape(th.radius.coerceAtLeast(14.dp)); clip = true }
                .background(th.accent).clickable { start() }, contentAlignment = Alignment.Center) {
                Text(tr("Start", "Başla"), color = if (th.accent.luminance() > .55f) Color.Black else Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Two or three soft circles of the look's accent, drifting slowly behind the intro. */
@Composable
private fun IntroGlows(th: PTheme, t: Float) {
    val a = th.accent
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        listOf(Triple(.15f, .12f, .55f), Triple(.9f, .38f, .45f), Triple(.3f, .85f, .5f)).forEachIndexed { i, (x, y, r) ->
            val cx = w * x + kotlin.math.sin(t + i * 2f) * w * .05f; val cy = h * y + kotlin.math.cos(t * .8f + i) * h * .03f
            drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(a.copy(alpha = if (th.dark) .22f else .16f), Color.Transparent), androidx.compose.ui.geometry.Offset(cx, cy), w * r), w * r, androidx.compose.ui.geometry.Offset(cx, cy))
        }
    }
}

/** One feature: its icon in a tinted circle, a title and a short line, on a raised card of the look. */
@Composable
private fun FloatCard(p: IntroPoint, th: PTheme, modifier: Modifier) {
    val shape = RoundedCornerShape(th.radius.coerceAtLeast(16.dp))
    Column(modifier.graphicsLayer { shadowElevation = 14f; this.shape = shape; clip = false }.clip(shape).background(th.panel).border(1.dp, th.line.copy(alpha = .5f), shape).padding(14.dp)) {
        Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(th.accent.copy(alpha = .16f)), contentAlignment = Alignment.Center) { PIcon(p.icon, th.accent, 22.dp) }
        Text(p.title, color = th.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, modifier = Modifier.padding(top = 10.dp))
        Text(p.sub, color = th.sub, fontSize = 12.sp, maxLines = 3, modifier = Modifier.padding(top = 3.dp))
    }
}

/**
 * The permissions the app [id] still needs (the rows of [StandaloneSetup.items]), each with its reason and an allow button; a row leaves once it is given,
 * and the block is gone when nothing is left. A permission refused twice opens the app's settings page instead.
 */
@Composable
private fun IntroPerms(id: String, th: PTheme, modifier: Modifier = Modifier, panel: Color = th.panel, ink: Color = th.text, sub: Color = th.sub, line: Color = th.line) {
    val ctx = LocalContext.current
    val act = ctx as? android.app.Activity
    var tick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val lc = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lc) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) tick++ }
        lc.addObserver(o); onDispose { lc.removeObserver(o) }
    }
    var asked by remember { mutableStateOf<StandaloneSetup.Item?>(null) }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { res ->
        tick++
        val it0 = asked; asked = null
        if (it0 != null && res.values.any { !it } && act != null && it0.perms.none { p -> androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(act, p) })
            runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    val items = remember(id) { StandaloneSetup.items(id) }
    val missing = remember(tick, items) {
        items.filter { item -> !(item.granted?.let { g -> runCatching { g(ctx) }.getOrDefault(false) }
            ?: (item.perms.isEmpty() || item.perms.all { androidx.core.content.ContextCompat.checkSelfPermission(ctx, it) == android.content.pm.PackageManager.PERMISSION_GRANTED })) }
    }
    if (missing.isEmpty()) return
    val shape = RoundedCornerShape(th.radius.coerceAtLeast(16.dp))
    Column(modifier.fillMaxWidth().padding(top = 8.dp).clip(shape).background(panel).border(1.dp, line.copy(alpha = .5f), shape).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PIcon("shieldOk", th.accent, 20.dp)
            Text(tr("Permissions", "İzinler"), color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
        }
        missing.forEach { item ->
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(androidx.compose.foundation.shape.CircleShape).background(th.accent.copy(alpha = .14f)), contentAlignment = Alignment.Center) { PIcon(item.icon, th.accent, 18.dp) }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(item.title, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(item.why, color = sub, fontSize = 12.sp)
                }
                Text(tr("Allow", "İzin ver"), color = if (th.accent.luminance() > .55f) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(16.dp)).background(th.accent).clickable {
                        if (item.perms.isNotEmpty()) { asked = item; launcher.launch(item.perms.toTypedArray()) } else item.open?.invoke(ctx)
                    }.padding(horizontal = 14.dp, vertical = 7.dp))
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
            if (s.icon == "launch_gamehub") Image(remember { com.umutk.pulse.extras.gamehub.GameHubIcon.picture() }, null, Modifier.size(96.dp).clip(RoundedCornerShape(22.dp)), contentScale = ContentScale.Fit)
            else if (icon != 0) Image(painterResource(icon), null, Modifier.size(96.dp).clip(RoundedCornerShape(22.dp)), contentScale = ContentScale.Fit)
            Text(s.name, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
            Text(s.line, color = Color.White.copy(alpha = .7f), fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp).widthIn(max = 320.dp))
            // the features as frosted chips that float with the covers
            Column(Modifier.padding(top = 18.dp).widthIn(max = 380.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                s.points.chunked(2).forEachIndexed { row, pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        pair.forEachIndexed { col, p ->
                            val k = row * 2 + col
                            Row(Modifier.graphicsLayer { translationY = kotlin.math.sin(t * 1.4f + k) * 4f * density; rotationZ = kotlin.math.sin(t + k * 1.3f) * 1.5f }
                                .clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .12f)).border(1.dp, Color.White.copy(alpha = .18f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                PIcon(p.icon, Color.White, 16.dp)
                                Text(p.title, color = Color.White, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }
            }
            s.perms?.let { IntroPerms(it, th, Modifier.widthIn(max = 420.dp).padding(top = 10.dp), Color.Black.copy(alpha = .55f), Color.White, Color.White.copy(alpha = .7f), Color.White.copy(alpha = .25f)) }
        }
        Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp).widthIn(max = 420.dp).fillMaxWidth().height(52.dp)
            .graphicsLayer { alpha = rise.value }.clip(RoundedCornerShape(26.dp)).background(th.accent).clickable { start() }, contentAlignment = Alignment.Center) {
            Text(tr("Start", "Başla"), color = if (th.accent.luminance() > .55f) Color.Black else Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
