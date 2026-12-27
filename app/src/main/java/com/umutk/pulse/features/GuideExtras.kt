package com.umutk.pulse.features

/** The guide's entries for the extra apps (they also open on their own from the launcher). */
internal fun guideExtraBasics() = listOf(
    guide("extraapps", "extraStore", "Extra apps", "Ek uygulamalar", "tool:extrastore")
        .does("Small apps inside Pulse. Each can have its own icon on your phone and its own look (Material by default).", "Pulse'un içindeki küçük uygulamalar. Her birinin telefonda kendi simgesi ve kendi görünümü (varsayılan Material) olabilir.")
        .can("Open them from the Extra apps list|Switch an icon on or off for each|Choose which appear in the ⋮ menu|Download add-on packs",
            "Ek uygulamalar listesinden açın|Her biri için simgeyi açıp kapatın|⋮ menüsünde hangilerinin görüneceğini seçin|Ek paketleri indirin")
        .needs("New installs start with the icons off.", "Yeni kurulumlarda simgeler kapalı başlar.")
        .where("⋮ menu > Extra apps; icon switches in Settings > General > Extra apps", "⋮ menü > Ekstra uygulamalar; simge anahtarları Ayarlar > General > Ek uygulamalar"),
    guide("store", "extraStore", "Pulse Store (packs)", "Pulse Mağaza (paketler)", "tool:extrastore")
        .does("Downloads optional extras so the app itself stays small.", "İsteğe bağlı ekleri indirir; böylece uygulama küçük kalır.")
        .can("Sounds, wallpapers, icon packs, Winamp skins, gym animations, games|Updates and removes them", "Sesler, duvar kâğıtları, simge paketleri, Winamp görünümleri, spor animasyonları, oyunlar|Günceller ve kaldırır")
        .needs("Internet.", "İnternet.")
        .where("⋮ menu > Extra apps", "⋮ menü > Ekstra uygulamalar"),
)

internal fun guideExtraMedia() = listOf(
    guide("music", "music", "Music player", "Müzik çalar", "route:music")
        .does("Plays the music on your phone and online.", "Telefondaki ve internetteki müziği çalar.")
        .can("Looks: Material, Poweramp, Winamp, Windows Media Player, Spotify style, BitChord, Lyrics|Albums, artists, folders, playlists, equalizer, sleep timer|Synced lyrics and karaoke|YouTube Music, Spotify and internet radio|Covers, tags and a year recap|Home-screen widgets",
            "Görünümler: Material, Poweramp, Winamp, Windows Media Player, Spotify tarzı, BitChord, Sözler|Albüm, sanatçı, klasör, çalma listesi, ekolayzır, uyku sayacı|Eşzamanlı sözler ve karaoke|YouTube Music, Spotify ve internet radyosu|Kapaklar, etiketler ve yıl özeti|Ana ekran widget'ları")
        .needs("Access to audio files; internet and an account only for the online parts.", "Ses dosyalarına erişim; internet ve hesap yalnız çevrim içi kısımlar için.")
        .where("⋮ menu > Extra apps > Music player", "⋮ menü > Ekstra uygulamalar > Müzik çalar"),
    guide("video", "video", "Video player", "Video oynatıcı", "route:video")
        .does("Plays video files.", "Video dosyalarını oynatır.")
        .can("Searches subtitles online from inside the player|Small floating window|Skip intros|Brightness and volume by swiping|Several looks",
            "Altyazıyı oynatıcının içinden internette arar|Küçük yüzen pencere|Giriş atlama|Kaydırarak parlaklık ve ses|Birkaç görünüm")
        .needs("Access to your videos; internet for subtitles.", "Videolarınıza erişim; altyazı için internet.")
        .where("⋮ menu > Extra apps > Video", "⋮ menü > Ekstra uygulamalar > Video"),
    guide("ytx", "play", "YTXTube", "YTXTube", "app:YtxLauncher")
        .does("Watches YouTube and YouTube Music without ads.", "YouTube ve YouTube Music'i reklamsız izletir.")
        .can("Shorts, background play, picture-in-picture|Downloads videos and music|Skips sponsor parts|Captions, comments, live chat",
            "Shorts, arka planda oynatma, küçük pencere|Video ve müzik indirme|Sponsor bölümlerini atlama|Altyazı, yorum, canlı sohbet")
        .needs("Internet. Signing in is optional, for your subscriptions.", "İnternet. Abonelikleriniz için giriş isteğe bağlıdır.")
        .where("⋮ menu > Extra apps > YTXTube", "⋮ menü > Ekstra uygulamalar > YTXTube"),
    guide("photos", "image", "Photos", "Fotoğraflar", "app:PhotosLauncher")
        .does("The gallery for your pictures and videos.", "Resim ve videolarınızın galerisi.")
        .can("Albums, timeline and stories|Search by what is in a picture|Picture details, QR codes read from a picture|Edit and share|Can be your default gallery",
            "Albümler, zaman çizelgesi ve hikâyeler|Resmin içindekine göre arama|Resim ayrıntıları, resimdeki QR kodu okuma|Düzenleme ve paylaşma|Varsayılan galeri olabilir")
        .needs("Access to photos and videos.", "Fotoğraf ve videolara erişim.")
        .where("⋮ menu > Extra apps > Photos", "⋮ menü > Ekstra uygulamalar > Fotoğraflar"),
    guide("camera", "camera", "Camera", "Kamera", "app:CameraLauncher")
        .does("A camera app in the layout of Samsung's camera.", "Samsung kamerası düzeninde kamera uygulaması.")
        .can("Photo, video, Pro controls, night, HDR, motion photo|Front and back recording together|Filters, watermark, document and QR scanning|Automatic touch-up you can turn off",
            "Fotoğraf, video, Pro ayarları, gece, HDR, hareketli fotoğraf|Ön ve arka kameradan birlikte kayıt|Filtre, filigran, belge ve QR tarama|Kapatılabilen otomatik iyileştirme")
        .needs("Camera and microphone; what works depends on the phone's cameras.", "Kamera ve mikrofon; nelerin çalışacağı telefonun kameralarına bağlı.")
        .where("⋮ menu > Extra apps > Camera", "⋮ menü > Ekstra uygulamalar > Kamera"),
    guide("studio", "video", "Studio", "Stüdyo", "tool:studio")
        .does("Editors for pictures, video and sound.", "Resim, video ve ses düzenleyicileri.")
        .can("PhotoCraft: layers, brushes, adjustments, background removal|FilmCraft: cut and join clips, effects, titles|SoundCraft: four tracks, fades, recording",
            "PhotoCraft: katmanlar, fırçalar, ayarlar, arka plan silme|FilmCraft: klip kesme ve birleştirme, efekt, yazı|SoundCraft: dört kanal, yumuşak geçiş, kayıt")
        .where("⋮ menu > Extra apps > Studio", "⋮ menü > Ekstra uygulamalar > Stüdyo"),
    guide("whitenoise", "volume", "White noise", "Beyaz gürültü", "app:WhiteNoiseLauncher")
        .does("Calm sounds to mix for sleep or focus.", "Uyku ya da odaklanma için karıştırılan sakin sesler.")
        .can("Rain, nature, city, animal sounds and more, each with its own level|Save your own mixes|Timer that fades out|Plays in the background",
            "Yağmur, doğa, şehir, hayvan sesleri ve daha fazlası; her biri kendi seviyesiyle|Kendi karışımınızı kaydetme|Yavaşça kısan zamanlayıcı|Arka planda çalar")
        .needs("Extra sounds are a download.", "Ek sesler indirilir.")
        .where("Switch it on in Settings > General > Extra apps", "Ayarlar > General > Ek uygulamalar'dan açın"),
    guide("voice", "mic", "Voice recorder", "Ses kaydedici", "app:VoiceLauncher")
        .does("Records sound with the microphone.", "Mikrofonla ses kaydeder.")
        .can("Play back, trim, rename, share|Recordings are saved in Recordings", "Dinleme, kırpma, ad değiştirme, paylaşma|Kayıtlar Recordings klasörüne kaydedilir")
        .needs("Microphone.", "Mikrofon izni.")
        .where("⋮ menu > Extra apps > Voice", "⋮ menü > Ekstra uygulamalar > Ses kaydı"),
    guide("screenrec", "record", "Screen recorder", "Ekran kaydı", "app:ScreenRecLauncher")
        .does("Records what happens on the screen.", "Ekranda olanları kaydeder.")
        .can("With sound|Small control over the screen|Quick Settings tile", "Sesli|Ekranda küçük denetim|Hızlı Ayarlar karosu")
        .needs("Android asks your consent each time it starts.", "Android her başlatmada onayınızı ister.")
        .where("⋮ menu > Extra apps > Screen recorder", "⋮ menü > Ekstra uygulamalar > Ekran kaydı"),
    guide("gamehub", "phone", "Game Hub", "Game Hub", "app:GameHubLauncher")
        .does("A shelf for your games, plus built-in games.", "Oyunlarınız için raf ve hazır oyunlar.")
        .can("3D box shelf, CD rack or grid|Play time per game|Menu over the running game|Hides games from launchers|VoxelCraft, mini games, chess against a bot or a friend",
            "3B kutu rafı, CD rafı ya da ızgara|Oyun başına süre|Çalışan oyunun üstünde menü|Oyunları başlatıcılardan gizleme|VoxelCraft, mini oyunlar, bota ya da arkadaşa karşı satranç")
        .needs("Usage access for play time, display over other apps for the in-game menu, Shizuku or root to hide games.", "Süre için kullanım erişimi, oyun içi menü için üstte gösterme, oyun gizlemek için Shizuku ya da root.")
        .where("⋮ menu > Extra apps > Game Hub", "⋮ menü > Ekstra uygulamalar > Game Hub"),
)

internal fun guideExtraEveryday() = listOf(
    guide("keyboard", "keyboard", "Keyboard", "Klavye", "app:KeyboardLauncher")
        .does("Pulse's own keyboard for typing in any app.", "Her uygulamada yazmak için Pulse'un klavyesi.")
        .can("Swipe typing, autocorrect that learns, Turkish support|Themes, effects, sounds|Clipboard history, one-time codes, emoji and stickers|Translation, dictionary, calculator|Voice typing",
            "Kaydırarak yazma, öğrenen otomatik düzeltme, Türkçe desteği|Temalar, efektler, sesler|Pano geçmişi, tek kullanımlık kodlar, emoji ve çıkartma|Çeviri, sözlük, hesap makinesi|Sesle yazma")
        .needs("Switch it on and choose it in Android's keyboard settings.", "Android klavye ayarlarında açıp seçin.")
        .where("⋮ menu > Extra apps > Keyboard", "⋮ menü > Ekstra uygulamalar > Klavye"),
    guide("messages", "chat", "Messages", "Mesajlar", "app:MessagesLauncher")
        .does("Reads and sends SMS and MMS.", "SMS ve MMS okur ve gönderir.")
        .can("Can be your default messages app|Copy a code or reply from the notification|Chat themes, spam blocking, backup to text",
            "Varsayılan mesaj uygulaması olabilir|Bildirimden kod kopyalama ya da yanıtlama|Sohbet temaları, istenmeyen engelleme, metne yedek")
        .needs("SMS permission. Not in the Mini and no-SMS versions.", "SMS izni. Mini ve SMS'siz sürümlerde yoktur.")
        .where("⋮ menu > Extra apps > Messages", "⋮ menü > Ekstra uygulamalar > Mesajlar"),
    guide("contacts", "person", "Contacts", "Kişiler", "app:ContactsLauncher")
        .does("Your contacts and call history.", "Kişileriniz ve arama geçmişiniz.")
        .can("Search and edit|WhatsApp actions and photos|Call backgrounds on Samsung (root)|A contacts widget",
            "Arama ve düzenleme|WhatsApp işlemleri ve fotoğrafları|Samsung'da arama arka planı (root)|Kişiler widget'ı")
        .needs("Contacts and call log permissions.", "Kişiler ve arama kaydı izinleri.")
        .where("⋮ menu > Extra apps > Contacts", "⋮ menü > Ekstra uygulamalar > Kişiler"),
    guide("calendar", "calendar", "Calendar", "Takvim", "app:CalendarLauncher")
        .does("Your calendar with events and reminders.", "Etkinlik ve hatırlatmalarla takviminiz.")
        .can("Month, week and day views|Holidays and Turkey's special days", "Ay, hafta ve gün görünümü|Tatiller ve Türkiye'nin özel günleri")
        .needs("Calendar permission.", "Takvim izni.")
        .where("⋮ menu > Extra apps > Calendar", "⋮ menü > Ekstra uygulamalar > Takvim"),
    guide("clock", "clock", "Clock", "Saat", "app:ClockLauncher")
        .does("Alarms and timing.", "Alarm ve zaman tutma.")
        .can("Alarms with a wake-up check|Timer, stopwatch, world clock, Pomodoro", "Uyanıklık kontrollü alarmlar|Sayaç, kronometre, dünya saati, Pomodoro")
        .needs("Notification and alarm permissions.", "Bildirim ve alarm izinleri.")
        .where("⋮ menu > Extra apps > Clock", "⋮ menü > Ekstra uygulamalar > Saat"),
    guide("weather", "weather", "Weather", "Hava durumu", "app:WeatherLauncher")
        .does("The forecast for your places.", "Kayıtlı yerleriniz için hava tahmini.")
        .can("Hourly and daily, combined from several sources|Alerts for storms, heavy rain or snow|Weather map, sun and moon|Widgets|Keeps the last forecast when offline",
            "Birkaç kaynaktan birleşik saatlik ve günlük tahmin|Fırtına, sağanak ve yoğun kar uyarıları|Hava haritası, güneş ve ay|Widget'lar|Çevrimdışıyken son tahmin")
        .needs("Internet; location only for the weather where you are.", "İnternet; konum yalnız bulunduğunuz yerin havası için.")
        .where("⋮ menu > Extra apps > Weather", "⋮ menü > Ekstra uygulamalar > Hava durumu"),
    guide("maps", "location", "Maps", "Haritalar", "app:MapsLauncher")
        .does("A map with routes and voice directions.", "Rotalı ve sesli yol tarifli harita.")
        .can("3D buildings, satellite, street view|Public transport with live buses|Offline areas|Place hours, menu and reviews|A street game",
            "3B binalar, uydu, sokak görünümü|Canlı otobüslü toplu taşıma|Çevrimdışı bölgeler|Mekân saatleri, menü ve yorumlar|Sokak oyunu")
        .needs("Internet; location to show where you are. The map engine downloads once on first use.", "İnternet; yerinizi göstermek için konum. Harita motoru ilk açılışta bir kez iner.")
        .where("⋮ menu > Extra apps > Maps", "⋮ menü > Ekstra uygulamalar > Haritalar"),
    guide("calculator", "calc", "Calculator", "Hesap makinesi", "app:CalculatorLauncher")
        .does("A calculator, from simple sums to graphs.", "Basit toplamadan grafiğe hesap makinesi.")
        .can("Standard and scientific, history|Graphs, unit converter|Loan and tip calculators", "Standart ve bilimsel, geçmiş|Grafik, birim dönüştürücü|Kredi ve bahşiş hesabı")
        .where("⋮ menu > Extra apps > Calculator", "⋮ menü > Ekstra uygulamalar > Hesap makinesi"),
    guide("cts", "search", "Circle to Search", "Circle to Search", "app:CtsLauncher")
        .does("Circle anything on the screen to search it, read its text or translate it.", "Ekrandaki bir şeyi daire içine alıp aratın, yazısını okutun ya da çevirin.")
        .can("Web and picture search|AI answer|Text reading and live translation|QR and barcodes",
            "Web ve resim araması|Yapay zekâ yanıtı|Yazı okuma ve canlı çeviri|QR ve barkod")
        .needs("Set as the phone's assistant or use its accessibility service; internet. Not in Pulse Mini.", "Telefonun asistanı yapılır ya da erişilebilirlik servisi kullanılır; internet. Pulse Mini'de yoktur.")
        .where("⋮ menu > Extra apps > Circle to Search", "⋮ menü > Ekstra uygulamalar > Circle to Search"),
    guide("notifhist", "history", "Notification history", "Bildirim geçmişi", "app:NotifHistLauncher")
        .does("Keeps notifications so you can read one you dismissed.", "Bildirimleri saklar; kapattığınızı sonra okuyabilirsiniz.")
        .can("Grouped by day, searchable, per app|Saves nothing until you switch it on", "Güne göre gruplu, aranabilir, uygulamaya göre|Siz açana kadar hiçbir şey kaydetmez")
        .needs("Notification access.", "Bildirim erişimi.")
        .where("Settings > Functions, or Settings > General > Extra apps", "Ayarlar > İşlevler ya da Ayarlar > General > Ek uygulamalar"),
)

internal fun guideExtraWork() = listOf(
    guide("office", "office", "Office", "Office", "app:OfficeLauncher")
        .does("Opens and edits Word, Excel, PowerPoint and PDF files.", "Word, Excel, PowerPoint ve PDF dosyalarını açar ve düzenler.")
        .can("PDF join, split, rotate, pen|Scan a document with the camera|Convert to PDF and other formats on the phone|Find and replace, templates",
            "PDF birleştirme, ayırma, döndürme, kalem|Kamerayla belge tarama|Telefonda PDF ve diğer biçimlere dönüştürme|Bul ve değiştir, şablonlar")
        .needs("Access to the files you open.", "Açtığınız dosyalara erişim.")
        .where("Left menu > Office, or Extra apps", "Sol menü > Office ya da Ekstra uygulamalar"),
    guide("notes", "notes", "Notes", "Notlar", "app:NotesLauncher")
        .does("Write notes, lists and drawings.", "Not, liste ve çizim yazın.")
        .can("Formatted text and lists, photos, drawing, S Pen|Answers a sum at its = sign|Locked notes|A copy of each unlocked note in Documents/Pulse Notes, can be turned off",
            "Biçimli metin ve liste, fotoğraf, çizim, S Pen|= işaretinde işlemin sonucunu verir|Kilitli notlar|Kilitsiz her notun Documents/Pulse Notes'ta kopyası, kapatılabilir")
        .where("⋮ menu > Extra apps > Notes", "⋮ menü > Ekstra uygulamalar > Notlar"),
    guide("ai", "star", "Pulse AI", "Pulse AI", "app:AiLauncher")
        .does("A chat assistant that runs on the phone itself; your text does not leave it.", "Telefonun içinde çalışan sohbet asistanı; yazdıklarınız dışarı çıkmaz.")
        .can("Chat, speech to text, reads text in pictures|Helps in the keyboard, Code and Circle to Search", "Sohbet, konuşmadan metne, resimdeki yazıyı okuma|Klavye, Code ve Circle to Search içinde yardım")
        .needs("A large model download once and enough memory. Not in lite and Mini.", "Bir kez büyük bir model indirme ve yeterli bellek. Lite ve Mini'de yoktur.")
        .where("⋮ menu > Extra apps > Pulse AI", "⋮ menü > Ekstra uygulamalar > Pulse AI"),
    guide("ebook", "book", "Books", "Kitaplar", "app:EbookLauncher")
        .does("Reads e-books and plays audiobooks and podcasts.", "E-kitap okur, sesli kitap ve podcast çalar.")
        .can("EPUB, TXT, PDF with bookmarks and themes|Free books from Project Gutenberg|Shelves, collections, reading statistics",
            "Yer imi ve temalı EPUB, TXT, PDF|Project Gutenberg'den ücretsiz kitap|Raf, koleksiyon, okuma istatistiği")
        .needs("Access to your files; internet for free books and podcasts.", "Dosyalarınıza erişim; ücretsiz kitap ve podcast için internet.")
        .where("⋮ menu > Extra apps > Books", "⋮ menü > Ekstra uygulamalar > Kitaplar"),
    guide("browser", "globe", "Browser", "Tarayıcı", "app:BrowserLauncher")
        .does("A small web browser.", "Küçük bir web tarayıcısı.")
        .can("Tabs, private tab, downloads|Dark mode and ad blocking", "Sekmeler, gizli sekme, indirme|Karanlık mod ve reklam engelleme")
        .needs("Internet.", "İnternet.")
        .where("⋮ menu > Extra apps > Browser", "⋮ menü > Ekstra uygulamalar > Tarayıcı"),
    guide("bookmarks", "bookmark", "Bookmarks", "Yer imleri", "app:BookmarksLauncher")
        .does("Keeps your saved links in one place.", "Kayıtlı bağlantılarınızı tek yerde tutar.")
        .can("Folders, tags and search|Reminders|Import and export browser bookmarks", "Klasör, etiket ve arama|Hatırlatma|Tarayıcı yer imlerini içe ve dışa aktarma")
        .where("⋮ menu > Extra apps > Bookmarks", "⋮ menü > Ekstra uygulamalar > Yer imleri"),
    guide("paint", "palette", "Paint", "Paint", "app:PaintLauncher")
        .does("A simple drawing app like Windows Paint.", "Windows Paint benzeri basit çizim uygulaması.")
        .can("Brushes and colours; opens and saves pictures", "Fırça ve renkler; resim açar ve kaydeder")
        .where("⋮ menu > Extra apps > Paint", "⋮ menü > Ekstra uygulamalar > Paint"),
    guide("artcraft", "palette", "ArtCraft", "ArtCraft", "app:ArtCraftLauncher")
        .does("Downloads, installs and updates the separate ArtCraft drawing apps.", "Ayrı ArtCraft çizim uygulamalarını indirir, kurar ve günceller.")
        .needs("Internet and permission to install apps.", "İnternet ve uygulama kurma izni.")
        .where("⋮ menu > Extra apps > ArtCraft", "⋮ menü > Ekstra uygulamalar > ArtCraft"),
    guide("code", "code", "Code", "Kod", "app:CodeLauncher")
        .does("An editor for people who write program code.", "Program kodu yazanlar için düzenleyici.")
        .can("Colours for many languages, folding, project from a folder or zip|HTML preview|Pulse AI can edit code", "Birçok dilde renklendirme, katlama, klasörden ya da zipten proje|HTML önizleme|Pulse AI kod düzenleyebilir")
        .where("⋮ menu > Extra apps > Code", "⋮ menü > Ekstra uygulamalar > Kod"),
    guide("punk", "extraStore", "Punk Store", "Punk Store", "app:PunkLauncher")
        .does("An app and game store that brings F-Droid, Google Play and Steam together.", "F-Droid, Google Play ve Steam'i bir araya getiren uygulama ve oyun mağazası.")
        .can("Search, download and update apps|Automatic updates in the background|Widgets", "Uygulama arama, indirme, güncelleme|Arka planda otomatik güncelleme|Widget'lar")
        .needs("Internet and permission to install apps; Android 8 or later. A Steam account is optional.", "İnternet ve uygulama kurma izni; Android 8 ve sonrası. Steam hesabı isteğe bağlı.")
        .where("⋮ menu > Extra apps > Punk Store", "⋮ menü > Ekstra uygulamalar > Punk Store"),
    guide("tempmail", "send", "TempMail", "TempMail", "tool:tempmail")
        .does("Gives you a throw-away e-mail address, for sites you do not trust with your own.", "Kendi adresinizi vermek istemediğiniz siteler için tek kullanımlık e-posta adresi verir.")
        .can("New address at once|Read the mail that arrives", "Anında yeni adres|Gelen postayı okuma")
        .needs("Internet.", "İnternet.")
        .where("The Open button here", "Buradaki Aç düğmesi"),
    guide("ucuzbul", "tag", "Ucuz Bul", "Ucuz Bul", "app:UcuzBulLauncher")
        .does("Compares prices in Turkish shops, groceries and food orders.", "Türkiye'deki mağaza, market ve yemek siparişi fiyatlarını karşılaştırır.")
        .can("One search in many shops|Follows a product and tells when its price falls", "Tek aramada birçok mağaza|Ürünü izler, fiyat düşünce haber verir")
        .needs("Internet.", "İnternet.")
        .where("⋮ menu > Extra apps > TR apps (a row hidden at first; the eye button shows hidden rows)", "⋮ menü > Ekstra uygulamalar > TR apps (başta gizli bir satır; göz düğmesi gizlileri gösterir)"),
    guide("routines", "bolt", "Routines", "Rutinler", "app:RoutineLauncher")
        .does("When something happens, the phone does the steps you chose.", "Bir şey olunca telefon seçtiğin adımları yapar.")
        .can("Triggers, conditions, steps, variables, repeats|A store of ready routines|Home screen shortcuts, share and backup", "Tetikleyici, koşul, adım, değişken, tekrar|Hazır rutin mağazası|Ana ekran kısayolu, paylaşma ve yedek")
        .needs("Each routine asks only for the access it uses; a few steps need root or Shizuku.", "Her rutin yalnız kullandığı izni ister; birkaç adım root ya da Shizuku ister.")
        .where("⋮ menu > Extra apps", "⋮ menü > Ekstra uygulamalar"),
    guide("rotabul", "compass", "Rota Bul", "Rota Bul", "app:RotaBulLauncher")
        .does("Searches flights, buses and hotels together.", "Uçak, otobüs ve oteli birlikte arar.")
        .can("Price calendar and price alarms|Tickets and passengers", "Fiyat takvimi ve fiyat alarmı|Biletler ve yolcular")
        .needs("Internet.", "İnternet.")
        .where("⋮ menu > Extra apps > TR apps (a row hidden at first; the eye button shows hidden rows)", "⋮ menü > Ekstra uygulamalar > TR apps (başta gizli bir satır; göz düğmesi gizlileri gösterir)"),
    guide("ttlite", "speed", "TT Lite", "TT Lite", "app:TtLiteLauncher")
        .does("Shows Türk Telekom usage, packages and bills. Unofficial.", "Türk Telekom kullanım, paket ve faturalarını gösterir. Resmî değildir.")
        .can("Four widgets and usage warnings", "Dört widget ve kullanım uyarıları")
        .needs("A Türk Telekom line to sign in with, and internet.", "Giriş için Türk Telekom hattı ve internet.")
        .where("⋮ menu > Extra apps > TR apps (a row hidden at first; the eye button shows hidden rows)", "⋮ menü > Ekstra uygulamalar > TR apps (başta gizli bir satır; göz düğmesi gizlileri gösterir)"),
    guide("tcmini", "flag", "TC mini", "TC mini", "app:TcMiniLauncher")
        .does("The everyday e-Devlet pages, light and quick. Unofficial.", "Günlük e-Devlet sayfaları, hafif ve hızlı. Resmî değildir.")
        .can("Favourites, e-Nabız health records, MüzeKart|Reads the SMS sign-in code for you", "Sık kullanılanlar, e-Nabız sağlık kayıtları, MüzeKart|SMS giriş kodunu sizin yerinize okur")
        .needs("Your own e-Devlet sign-in and internet.", "Kendi e-Devlet girişiniz ve internet.")
        .where("⋮ menu > Extra apps > TR apps (a row hidden at first; the eye button shows hidden rows)", "⋮ menü > Ekstra uygulamalar > TR apps (başta gizli bir satır; göz düğmesi gizlileri gösterir)"),
)
