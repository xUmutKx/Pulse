package com.umutk.pulse.features

/** The guide's entries for files, network, security and the home screen. */
internal fun guideStorage() = listOf(
    guide("files", "folder", "Files", "Dosyalar", "app:FilesLauncher")
        .does("The file manager: see, move and tidy the files on the phone.", "Dosya yöneticisi: telefondaki dosyaları görün, taşıyın, düzenleyin.")
        .can("List, grid and column views with previews|Copy, move, rename many at once, zip, share|Opens and makes zip and 7z archives, opens rar and tar|Fast search of the whole phone|Locked private folder, hidden files|Cleanup suggestions, large and duplicate files|Its own file picker for other apps|Cloud folders and servers (Connect)",
            "Önizlemeli liste, ızgara ve sütun görünümleri|Kopyalama, taşıma, toplu yeniden adlandırma, zip, paylaşma|Zip ve 7z arşivi açar ve oluşturur, rar ve tar açar|Tüm telefonda hızlı arama|Kilitli özel klasör, gizli dosyalar|Temizlik önerileri, büyük ve yinelenen dosyalar|Diğer uygulamalar için kendi dosya seçicisi|Bulut klasörleri ve sunucular (Connect)")
        .needs("All files access (Android 11 and later). Root only for system folders.", "Tüm dosyalara erişim izni (Android 11 ve sonrası). Root yalnız sistem klasörleri için.")
        .where("Left menu > Files, or Extra apps > Files", "Sol menü > Files ya da Ekstra uygulamalar > Dosyalar"),
    guide("recycle", "recycle", "Recycle bin", "Geri dönüşüm kutusu", "page:recycle")
        .does("A safety net for deleted files. It is off until you switch it on; while it is off, deleting is permanent.", "Silinen dosyalar için güvenlik ağı. Siz açana kadar kapalıdır; kapalıyken silme kalıcıdır.")
        .can("Keeps deleted files for 30 days and remembers where they were|Restore, delete for good, empty the bin", "Silinen dosyaları 30 gün saklar ve eski yerini hatırlar|Geri yükleme, kalıcı silme, kutuyu boşaltma")
        .where("Switch in the Files settings; the bin opens from Files or the left menu", "Anahtarı Files ayarlarında; kutu Files'tan ya da sol menüden açılır"),
    guide("folders", "sizes", "Folder sizes and file types", "Klasör boyutları ve dosya türleri", "tool:folders")
        .does("Shows where your storage space went. It only reads; nothing is deleted.", "Depolama alanınızın nereye gittiğini gösterir. Yalnız okur, hiçbir şey silmez.")
        .can("Every folder's size, biggest first|A chart by file type: pictures, video, audio, documents, apps", "Her klasörün boyutu, büyükten küçüğe|Dosya türüne göre grafik: resim, video, ses, belge, uygulama")
        .needs("All files access.", "Tüm dosyalara erişim izni.")
        .where("Device > Storage", "Device > Storage"),
    guide("cache", "clean", "Cache cleaner", "Önbellek temizleyici", "tool:cache")
        .does("Frees space by removing temporary data that apps can rebuild.", "Uygulamaların yeniden oluşturabileceği geçici verileri silerek yer açar.")
        .can("Finds app caches and junk; scanning alone deletes nothing|Never clears contacts, dialer or messaging caches", "Uygulama önbelleklerini ve artıkları bulur; yalnız taramak hiçbir şey silmez|Kişiler, arama ve mesajlaşma önbelleklerine dokunmaz")
        .needs("Root or Shizuku to clear everything at once, or the accessibility service to do it app by app.", "Hepsini birden temizlemek için root ya da Shizuku; tek tek temizlemek için erişilebilirlik servisi.")
        .where("Device > Storage", "Device > Storage"),
    guide("duplicates", "copy", "Duplicate files", "Yinelenen dosyalar", "tool:duplicates")
        .does("Finds files with the same content so you can delete the extra copies.", "İçeriği aynı dosyaları bulur; fazla kopyaları silebilirsiniz.")
        .needs("All files access.", "Tüm dosyalara erişim izni.")
        .where("Files menu > Duplicate files", "Files menüsü > Yinelenen dosyalar"),
    guide("mediatools", "video", "Media tools and converter", "Medya araçları ve dönüştürücü", "tool:mediatools")
        .does("Makes pictures, videos and music smaller or turns them into another format.", "Resim, video ve müzikleri küçültür ya da başka biçime çevirir.")
        .can("Compress with one strength setting|Make and edit GIFs|Cut video or audio, keep only the sound|Convert files; join PDFs", "Tek güç ayarıyla sıkıştırma|GIF yapma ve düzenleme|Video ya da ses kesme, yalnız sesi alma|Dosya dönüştürme; PDF birleştirme")
        .needs("Access to your files. Results are saved in Download/Pulse.", "Dosyalarınıza erişim. Sonuçlar Download/Pulse klasörüne kaydedilir.")
        .where("Files menu > Media tools and converter", "Files menüsü > Medya araçları ve dönüştürücü"),
    guide("downloads", "download", "Downloads", "İndirmeler", "tool:downloads")
        .does("Downloads files from web addresses and keeps going in the background.", "Web adreslerinden dosya indirir ve arka planda sürdürür.")
        .can("Several connections at once when the server allows|Speed limit, pause, resume, notifications|Finds links on a page", "Sunucu izin verirse birden çok bağlantı|Hız sınırı, duraklatma, devam ettirme, bildirim|Sayfadaki bağlantıları bulur")
        .needs("Internet.", "İnternet.")
        .where("Left menu > Downloads", "Sol menü > Downloads"),
    guide("databackup", "disk", "Backup of Pulse", "Pulse yedeği", "page:settings")
        .does("Saves Pulse's settings and files in one zip file, so they can be brought back.", "Pulse ayarlarını ve dosyalarını tek zip dosyasına kaydeder; geri yüklenebilir.")
        .can("Export and import|Weekly automatic backup; old ones are removed, the newest two stay", "Dışa ve içe aktarma|Haftalık otomatik yedek; eskiler silinir, en yeni ikisi kalır")
        .where("Settings > General > Data", "Ayarlar > General > Veri"),
)

internal fun guideNetwork() = listOf(
    guide("netusage", "wifi", "Network usage", "Ağ kullanımı", "tool:netusage")
        .does("How much mobile and Wi-Fi data each app used.", "Her uygulamanın ne kadar mobil ve Wi-Fi veri kullandığı.")
        .can("Recent day and month totals with charts", "Grafiklerle günlük ve aylık toplamlar")
        .needs("Usage access.", "Kullanım erişimi izni.")
        .where("Device > Network", "Device > Network"),
    guide("speedtest", "speed", "Speed test", "Hız testi", "tool:speedtest")
        .does("Measures your internet speed.", "İnternet hızınızı ölçer.")
        .can("Ping, jitter, download, upload and provider|History of past tests|A Quick Settings tile", "Ping, dalgalanma, indirme, yükleme ve sağlayıcı|Geçmiş testler|Hızlı Ayarlar karosu")
        .needs("Internet. A test uses some data.", "İnternet. Test bir miktar veri harcar.")
        .where("Device > Network", "Device > Network"),
    guide("netlab", "globe", "Network lab", "Ağ laboratuvarı", "tool:netlab")
        .does("Deeper network tools for finding what is on your Wi-Fi and why it is slow.", "Wi-Fi'nizde ne olduğunu ve neden yavaş olduğunu bulmak için ayrıntılı ağ araçları.")
        .can("Devices on the network and their open ports|Wi-Fi map and channel chart|Service scan, traceroute, WHOIS, Bluetooth LE list, latency under load",
            "Ağdaki cihazlar ve açık bağlantı noktaları|Wi-Fi haritası ve kanal grafiği|Servis taraması, yol izleme, WHOIS, Bluetooth LE listesi, yük altında gecikme")
        .needs("Wi-Fi; location or Bluetooth permission for some scans.", "Wi-Fi; bazı taramalar için konum ya da Bluetooth izni.")
        .where("Device > Network", "Device > Network"),
    guide("dns", "globe", "DNS", "DNS", "tool:dns")
        .does("Changes the phone's Private DNS, the service that looks up web addresses. Some services block ads or add privacy.", "Telefonun Özel DNS'ini (web adreslerini çeviren hizmet) değiştirir. Bazı hizmetler reklam engeller ya da gizlilik katar.")
        .can("Automatic, off or your own host name|A Quick Settings tile", "Otomatik, kapalı ya da kendi sunucu adınız|Hızlı Ayarlar karosu")
        .needs("A permission given once with a computer (ADB), Shizuku or root.", "Bir kez bilgisayardan (ADB), Shizuku ya da root ile verilen izin.")
        .where("Toolkit > DNS and TTL, or its Quick Settings tile", "Araç kutusu > DNS ve TTL ya da Hızlı Ayarlar karosu"),
    guide("portal", "wifi", "Wi-Fi sign-in and hotspot page", "Wi-Fi girişi ve hotspot sayfası", "page:device")
        .does("Signs in to Wi-Fi networks that ask for a name and password on a web page.", "Web sayfasında kullanıcı adı ve şifre isteyen Wi-Fi ağlarına giriş yapar.")
        .can("Types your saved account and presses the button by itself", "Kayıtlı hesabınızı yazar ve düğmeye kendisi basar")
        .where("Device > Network", "Device > Network"),
    guide("share", "share", "LocalSend and Relay", "LocalSend ve Relay", "tool:localsend")
        .does("Sends files and text to nearby phones and computers over Wi-Fi, without the internet.", "Dosya ve metni Wi-Fi üzerinden, internet kullanmadan yakındaki telefon ve bilgisayarlara gönderir.")
        .can("Works with LocalSend devices|Pairs with the Relay desktop app or another phone|What arrives is saved in Download/Pulse/Share|A quick tile",
            "LocalSend cihazlarıyla çalışır|Relay masaüstü uygulaması ya da başka telefonla eşleşir|Gelenler Download/Pulse/Share klasörüne kaydedilir|Hızlı karo")
        .needs("Both devices on the same Wi-Fi.", "İki cihaz aynı Wi-Fi ağında olmalı.")
        .where("Settings > General > Extra apps, or its Quick Settings tile", "Ayarlar > General > Ek uygulamalar ya da Hızlı Ayarlar karosu"),
    guide("push", "bell", "Push without Google", "Google'sız bildirim", "tool:pushnogoogle")
        .does("For phones without Google services: delivers notifications to apps that can use another delivery service (ntfy).", "Google servisleri olmayan telefonlar için: başka bir dağıtım hizmeti (ntfy) kullanabilen uygulamalara bildirim ulaştırır.")
        .needs("Internet, and apps that support it.", "İnternet ve bunu destekleyen uygulamalar.")
        .where("Settings", "Ayarlar"),
)

internal fun guideSecurity() = listOf(
    guide("applock", "applock", "App lock", "Uygulama kilidi", "tool:applock")
        .does("Asks for a code or your fingerprint before chosen apps open.", "Seçtiğiniz uygulamalar açılmadan önce kod ya da parmak izi ister.")
        .can("Pattern, PIN or password, with fingerprint|Also covers bubbles and floating windows|Drawn in your look", "Desen, PIN ya da parola; parmak iziyle|Balon ve yüzen pencereleri de kapatır|Seçtiğiniz görünümde çizilir")
        .needs("Accessibility, Usage access and Display over other apps. Not in Pulse Mini.", "Erişilebilirlik, Kullanım erişimi ve diğer uygulamaların üzerinde gösterme. Pulse Mini'de yoktur.")
        .where("Device > Security", "Device > Güvenlik"),
    guide("vault", "key", "Passwords", "Şifreler", "tool:vault")
        .does("A locked safe for your passwords that fills them in for you in apps and websites.", "Şifreleriniz için kilitli bir kasa; uygulama ve sitelerde sizin yerinize doldurur.")
        .can("Logins, secure notes, cards, identities and SSH keys|Passkeys (Android 14 and later), YubiKey by NFC or USB|Import from Samsung Pass, Chrome, Firefox, Bitwarden, 1Password or CSV|Suggestions in the keyboard bar|Works beside another password manager",
            "Girişler, güvenli notlar, kartlar, kimlikler ve SSH anahtarları|Geçiş anahtarları (Android 14 ve sonrası), NFC ya da USB ile YubiKey|Samsung Pass, Chrome, Firefox, Bitwarden, 1Password ya da CSV'den içe aktarma|Klavye çubuğunda öneriler|Başka bir şifre yöneticisiyle birlikte çalışır")
        .needs("A screen lock; choose Pulse as the autofill service to fill automatically.", "Ekran kilidi; otomatik doldurma için Pulse'u otomatik doldurma hizmeti seçin.")
        .where("Device > Security", "Device > Güvenlik"),
    guide("authenticator", "users", "Authenticator", "Doğrulayıcı", "tool:authenticator")
        .does("Makes the 6-digit codes websites ask for as a second step when you sign in.", "Sitelerin giriş sırasında ikinci adım olarak istediği 6 haneli kodları üretir.")
        .can("Live time-based codes|Add one by QR code, picture or link", "Canlı, süreli kodlar|QR kod, resim ya da bağlantıyla ekleme")
        .needs("Camera only to scan a QR code.", "Kamera yalnız QR okutmak için.")
        .where("Device > Security", "Device > Güvenlik"),
    guide("troubleshoot", "shieldOk", "Device troubleshoot", "Cihaz sorun giderme", "tool:troubleshoot")
        .does("A helper for common phone problems, for people who do not know what to check.", "Sık görülen telefon sorunları için, neye bakacağını bilmeyenlere yardımcı.")
        .can("Search a list of problems such as camera, Wi-Fi or battery|Checks that read the current state|Explains what to do", "Kamera, Wi-Fi, pil gibi sorun listesinde arama|Mevcut durumu okuyan kontroller|Ne yapılacağını anlatır")
        .where("⋮ menu > Extra apps > Device troubleshoot", "⋮ menü > Ekstra uygulamalar > Cihaz sorun giderme"),
    guide("blackout", "shield", "BlackOut", "BlackOut", "app:BlackOutLauncher")
        .does("Turns the grey or coloured parts of chosen apps and games to true black, which saves battery on AMOLED screens.", "Seçilen uygulama ve oyunların gri ya da renkli kısımlarını gerçek siyaha çevirir; AMOLED ekranda pil kazandırır.")
        .can("Rules per app|Colour rules and a colour dropper|Deeper black for WhatsApp", "Uygulamaya göre kurallar|Renk kuralları ve damlalık|WhatsApp için daha koyu siyah")
        .needs("Depends on the app: some methods need the LSPosed module, root or Shizuku.", "Uygulamaya göre değişir: bazı yöntemler LSPosed modülü, root ya da Shizuku ister.")
        .where("⋮ menu > Extra apps > BlackOut", "⋮ menü > Ekstra uygulamalar > BlackOut"),
)

internal fun guideHome() = listOf(
    guide("settings", "settings", "Settings and looks", "Ayarlar ve görünümler", "page:settings")
        .does("Changes how Pulse looks and behaves.", "Pulse'un görünüşünü ve davranışını değiştirir.")
        .can("Looks: Windows 95, XP, 7, 10, 11, Material, AMOLED, One UI, ColorOS|Accent colour, wallpaper, transparency|Language, start page, pages shown, text size|Searchable",
            "Görünümler: Windows 95, XP, 7, 10, 11, Material, AMOLED, One UI, ColorOS|Vurgu rengi, duvar kâğıdı, şeffaflık|Dil, açılış sayfası, gösterilen sayfalar, yazı boyutu|Aranabilir")
        .where("Left menu > Settings", "Sol menü > Settings"),
    guide("fonts", "edit", "System font", "Sistem yazı tipi", "tool:fonts")
        .does("Changes the font of the whole phone without root.", "Telefonun yazı tipini root olmadan değiştirir.")
        .can("Builds a small font package and installs it; you then pick it in Android's font settings. System files are not touched. Some phone makers do not list such packs.",
            "Küçük bir yazı tipi paketi üretip kurar; sonra Android'in yazı tipi ayarlarından seçersiniz. Sistem dosyalarına dokunulmaz. Bazı üreticiler bu paketleri listelemez.")
        .needs("Permission to install apps.", "Uygulama kurma izni.")
        .where("⋮ menu > System font", "⋮ menü > System font"),
    guide("widgets", "gridView", "Widgets", "Widget'lar")
        .does("Small live panels for your phone's home screen.", "Telefonun ana ekranı için küçük canlı paneller.")
        .can("Battery, memory, storage, network, temperature, clocks, weather, downloads, photo frame, contacts, sticky note, music players|In many looks|A page that previews each one",
            "Pil, bellek, depolama, ağ, sıcaklık, saat, hava, indirme, fotoğraf çerçevesi, kişiler, yapışkan not, müzik çalarlar|Birçok görünümde|Her birini önizleyen sayfa")
        .where("⋮ menu > Widgets, or your home screen's widget list", "⋮ menü > Widgets ya da ana ekranın widget listesi"),
    guide("stickynote", "edit", "Sticky notes", "Yapışkan notlar")
        .does("A paper note on the home screen that you can write on at once.", "Ana ekranda üstüne hemen yazabildiğiniz kâğıt not.")
        .can("Several colours|Windows 7 style editor", "Birkaç renk|Windows 7 tarzı düzenleyici")
        .where("Add it from your home screen's widget list", "Ana ekranın widget listesinden ekleyin"),
    guide("launcher", "apps", "Pulse Launcher", "Pulse Ana ekran", "tool:launcher")
        .does("Replaces your phone's home screen. You can try it without making it the default.", "Telefonun ana ekranının yerine geçer. Varsayılan yapmadan da deneyebilirsiniz.")
        .can("Windows desktops with windows, taskbar and Start menu|Linux styles (Kali, Ubuntu, Debian, Mint)|A clean Material home with dock and app drawer|Folders, icon swipes, live wallpaper, lock screen widgets",
            "Pencereli, görev çubuklu, Başlat menülü Windows masaüstleri|Linux tarzları (Kali, Ubuntu, Debian, Mint)|Dock ve uygulama çekmeceli sade Material ana ekran|Klasörler, simge kaydırmaları, canlı duvar kâğıdı, kilit ekranı widget'ları")
        .needs("Set as the default home app in Android if you want to keep it.", "Kalıcı kullanmak için Android'de varsayılan ana ekran yapılır.")
        .where("⋮ menu > Extra apps > Launcher", "⋮ menü > Ekstra uygulamalar > Ana ekran"),
    guide("panels", "apps", "Panels", "Paneller", "app:PanelsLauncher")
        .does("A side panel that slides in over any app, and Pulse's own gesture bar and recent apps.", "Her uygulamanın üstüne kayan yan panel ile Pulse'un hareket çubuğu ve son uygulamaları.")
        .can("Apps, contacts, tools, music and widgets on the edge|Floating dot that opens the panel", "Kenarda uygulamalar, kişiler, araçlar, müzik ve widget'lar|Paneli açan yüzen nokta")
        .needs("Accessibility for gestures and Usage access for recent apps.", "Hareketler için erişilebilirlik, son uygulamalar için kullanım erişimi.")
        .where("⋮ menu > Extra apps > Panels", "⋮ menü > Ekstra uygulamalar > Paneller"),
    guide("island", "phone", "Island", "Ada", "app:IslandLauncher")
        .does("A small pill around the front camera that shows what is happening.", "Ön kameranın çevresinde olan biteni gösteren küçük bir hap.")
        .can("Calls, music, timers, one-time codes, downloads, navigation, battery|Lyrics for any player|A switch for each source",
            "Arama, müzik, sayaç, tek kullanımlık kod, indirme, navigasyon, pil|Her çalar için şarkı sözü|Her kaynak için ayrı anahtar")
        .needs("Display over other apps and notification access.", "Diğer uygulamaların üzerinde gösterme ve bildirim erişimi.")
        .where("⋮ menu > Extra apps > Island", "⋮ menü > Ekstra uygulamalar > Ada"),
    guide("cover", "lock", "Screen cover and StandBy", "Ekran kapağı ve StandBy", "tool:cover")
        .does("A black screen over everything, like an always-on display.", "Her şeyin üstünde siyah ekran; sürekli açık ekran gibi.")
        .can("Clock, date, battery and your own text in many styles|Full-screen widgets while charging (StandBy)|Charging animations",
            "Birçok stilde saat, tarih, pil ve kendi yazınız|Şarjda tam ekran widget'lar (StandBy)|Şarj animasyonları")
        .needs("Display over other apps.", "Diğer uygulamaların üzerinde gösterme izni.")
        .where("Toolkit > Screen cover, or its Quick Settings tile", "Araç kutusu > Ekran kapağı ya da Hızlı Ayarlar karosu"),
    guide("livewall", "image", "Live wallpaper", "Canlı duvar kâğıdı", "tool:livewall")
        .does("Puts a moving picture behind your home screen.", "Ana ekranın arkasına hareketli görüntü koyar.")
        .where("Settings", "Ayarlar"),
    guide("palette", "palette", "Palette", "Palette", "app:PaletteLauncher")
        .does("Takes colours from a picture and dresses the phone with them.", "Bir resimden renk alıp telefonu onlarla giydirir.")
        .can("Live wallpaper, icon packs in your colours, colour widgets and automations|Saved colours can be used as Pulse's accent", "Canlı duvar kâğıdı, renklerinizde simge paketleri, renk widget'ları ve otomasyonlar|Kaydedilen renkler Pulse'un vurgu rengi olabilir")
        .where("⋮ menu > Extra apps > Palette", "⋮ menü > Ekstra uygulamalar > Palette"),
    guide("toolkit", "wrench", "Toolkit", "Araç kutusu", "tool:toolkit")
        .does("A drawer of small everyday tools.", "Küçük günlük araçların çekmecesi.")
        .can("Measure: compass, level, altimeter, light and sound meter, magnetometer|Sky: satellites, sun path, tides, Earth|Time: stopwatch, timer, floating timer|Screen: screen test, resolution, rotation, big text|Fun: dice, coin, wheel, 8 ball|Also flashlight, clipboard, counter, water, finder, meal menu, auto clicker, motion cues, tone generator",
            "Ölçüm: pusula, su terazisi, altimetre, ışık ve ses ölçer, manyetometre|Gökyüzü: uydular, güneş yolu, gelgit, Dünya|Zaman: kronometre, sayaç, yüzen sayaç|Ekran: ekran testi, çözünürlük, yön, büyük yazı|Eğlence: zar, yazı tura, çark, 8 topu|Ayrıca fener, pano, sayaç, su, bulucu, yemek menüsü, otomatik tıklayıcı, hareket noktaları, ton üreteci")
        .needs("Some tools need sensors the phone may not have; screenshot and sensors off need root.", "Bazı araçlar telefonda olmayabilecek sensör ister; ekran görüntüsü ve sensör kapatma root ister.")
        .where("⋮ menu > Extra apps > Toolkit", "⋮ menü > Ekstra uygulamalar > Araç kutusu"),
    guide("qr", "qr", "QR and barcode reader", "QR ve barkod okuyucu", "tool:qr")
        .does("Reads QR codes and shop barcodes.", "QR kodları ve ürün barkodlarını okur.")
        .can("Also small, pale or blurry codes|A Quick Settings tile", "Küçük, soluk ya da bulanık kodlar da|Hızlı Ayarlar karosu")
        .needs("Camera.", "Kamera izni.")
        .where("Toolkit > QR reader", "Araç kutusu > QR okuyucu"),
    guide("songsearch", "music", "Song search", "Şarkı bulma", "tool:toolkit")
        .does("Listens to the music playing nearby and tells you its name.", "Çevrede çalan müziği dinleyip adını söyler.")
        .needs("Microphone and internet.", "Mikrofon ve internet.")
        .where("Toolkit > Song search, or its Quick Settings tile", "Araç kutusu > Şarkı bul ya da Hızlı Ayarlar karosu"),
)
