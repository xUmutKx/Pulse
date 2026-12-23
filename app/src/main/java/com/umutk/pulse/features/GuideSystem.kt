package com.umutk.pulse.features

/** The guide's entries for the phone itself: monitoring, apps, battery, settings. */
internal fun guideStart() = listOf(
    guide("about", "info", "What Pulse is", "Pulse nedir")
        .does("One app that holds a task manager, a toolbox and many small apps, drawn in the style of Windows 95 to 11, Material or pure black.",
            "Görev yöneticisi, araç kutusu ve birçok küçük uygulamayı tek çatıda toplayan bir uygulama; Windows 95'ten 11'e, Material ya da saf siyah görünümde çizilir.")
        .can("The left menu holds the main pages|The ⋮ menu holds extra apps, widgets and the system font|Works without root; root or Shizuku only add more",
            "Sol menüde ana sayfalar durur|⋮ menüsünde ek uygulamalar, widget'lar ve sistem yazı tipi vardır|Root olmadan çalışır; root ya da Shizuku yalnız daha fazlasını açar")
        .needs("Nothing to start with. Each feature asks for its own permission when you use it.", "Başlamak için hiçbir şey. Her özellik kendi iznini kullanırken ister."),
    guide("root", "shield", "Root and Shizuku", "Root ve Shizuku")
        .does("Root is full control of the phone, which most phones do not have. Shizuku is a free helper app that lends some of that control without root. You do not need either.",
            "Root, çoğu telefonda bulunmayan tam denetimdir. Shizuku ise bu denetimin bir kısmını root olmadan veren ücretsiz bir yardımcı uygulamadır. İkisi de şart değildir.")
        .can("Root: full process list, services, boot start switches, cache trimming, screenshot tool, debloater, silent installs|Shizuku: stopping apps, start-up switches, silent installs, private DNS, system settings|Without either: monitoring, files, downloads, toolkit, widgets and the normal installer",
            "Root: tam işlem listesi, servisler, açılışta başlatma anahtarları, önbellek temizliği, ekran görüntüsü aracı, debloat, sessiz kurulum|Shizuku: uygulama durdurma, açılış anahtarları, sessiz kurulum, özel DNS, sistem ayarları|İkisi olmadan: izleme, dosyalar, indirmeler, araç kutusu, widget'lar ve normal yükleyici"),
    guide("versions", "download", "Versions and updates", "Sürümler ve güncellemeler")
        .does("Pulse is published on GitHub in several packages; a new one installs over the old one.",
            "Pulse GitHub'da birkaç paket halinde yayımlanır; yenisi eskisinin üstüne kurulur.")
        .can("Full: everything, with Pulse AI|Lite: without Pulse AI|Mini: no root, SMS, accessibility services or APK installing, for phones where banking apps complain|32-bit: for older phones|Single apps such as Files, Music or Keyboard on their own|Pulse Watch for Wear OS watches|Pulse looks for a newer version on GitHub by itself",
            "Full: her şey, Pulse AI dahil|Lite: Pulse AI yok|Mini: root, SMS, erişilebilirlik servisi ve APK kurma yok; bankacılık uygulamalarının şikâyet ettiği telefonlar için|32 bit: eski telefonlar için|Files, Music, Keyboard gibi tek başına uygulamalar|Wear OS saatler için Pulse Watch|Pulse yeni sürümü GitHub'da kendisi arar")
        .where("About page, in Settings", "Ayarlar içindeki Hakkında sayfası"),
)

internal fun guideTasks() = listOf(
    guide("processes", "processes", "Processes", "İşlemler", "page:processes")
        .does("A task-manager list of the apps and background processes that are running now.", "Şu an çalışan uygulama ve arka plan işlemlerinin görev yöneticisi listesi.")
        .can("Shows CPU and memory for each|Groups apps and processes|Ends a task", "Her biri için CPU ve bellek gösterir|Uygulama ve işlemleri gruplar|Görevi sonlandırır")
        .needs("Seeing works without root; ending other apps needs root or Shizuku.", "Görmek root istemez; başka uygulamaları kapatmak root ya da Shizuku ister.")
        .where("Left menu > Processes", "Sol menü > Processes"),
    guide("performance", "performance", "Performance", "Performans", "page:performance")
        .does("Live graphs of how hard the phone is working right now.", "Telefonun şu an ne kadar çalıştığını gösteren canlı grafikler.")
        .can("Processor, memory, storage, network, graphics, battery and temperature|The numbers behind each graph|Says so when Android hides a reading",
            "İşlemci, bellek, depolama, ağ, grafik, pil ve sıcaklık|Her grafiğin arkasındaki sayılar|Android bir değeri gizliyorsa belirtir")
        .where("Left menu > Performance", "Sol menü > Performance"),
    guide("history", "history", "App history", "Uygulama geçmişi", "page:history")
        .does("How long you used each app and how often you unlocked the phone.", "Her uygulamayı ne kadar kullandığınız ve telefonu kaç kez açtığınız.")
        .can("Time on screen per app today|Unlock count|Notification count|List or pie chart", "Bugün uygulama başına ekran süresi|Kilit açma sayısı|Bildirim sayısı|Liste ya da pasta grafiği")
        .needs("The Usage access permission, given in Android's settings.", "Android ayarlarından verilen Kullanım erişimi izni.")
        .where("Left menu > App history, or Device > Security", "Sol menü > App history ya da Device > Güvenlik"),
    guide("startup", "startup", "Startup apps", "Başlangıç uygulamaları", "page:startup")
        .does("Apps that start by themselves when the phone is switched on.", "Telefon açılınca kendiliğinden başlayan uygulamalar.")
        .can("Lists them|Switches an app's boot start off and on", "Onları listeler|Bir uygulamanın açılışta başlamasını kapatıp açar")
        .needs("Switching needs root or Shizuku.", "Açıp kapatmak root ya da Shizuku ister.")
        .where("Left menu > Startup apps", "Sol menü > Startup apps"),
    guide("details", "details", "Details", "Ayrıntılar", "page:details")
        .does("The technical table behind Processes, one row per process.", "İşlemler sayfasının arkasındaki teknik tablo; her işlem bir satır.")
        .can("Process number, user, CPU, memory, priority and parent|Sorting and filtering", "İşlem numarası, kullanıcı, CPU, bellek, öncelik ve üst işlem|Sıralama ve süzme")
        .where("Left menu > Details", "Sol menü > Details"),
    guide("services", "services", "Services", "Servisler", "page:services")
        .does("Services are the parts of apps that can keep working in the background.", "Servisler, uygulamaların arka planda çalışmayı sürdürebilen parçalarıdır.")
        .can("Services running now|Which apps keep them alive", "Şu an çalışan servisler|Onları hangi uygulamaların ayakta tuttuğu")
        .needs("Root to read the running services.", "Çalışan servisleri okumak için root.")
        .where("Left menu > Services", "Sol menü > Services"),
    guide("monitor", "bell", "Monitor and alerts", "İzleme ve uyarılar", "page:settings")
        .does("Keeps measuring while Pulse is closed and warns you.", "Pulse kapalıyken de ölçmeyi sürdürür ve sizi uyarır.")
        .can("Numbers floating over other apps|A live notification|Alerts for temperature, battery and memory limits you choose|A background check restarts it, and running downloads, if Android stops them",
            "Diğer uygulamaların üstünde yüzen sayılar|Canlı bildirim|Seçtiğiniz sıcaklık, pil ve bellek sınırları için uyarılar|Android durdurursa arka plan denetimi onu ve süren indirmeleri yeniden başlatır")
        .needs("Display over other apps for floating numbers; notifications for alerts.", "Yüzen sayılar için diğer uygulamaların üzerinde gösterme, uyarılar için bildirim izni.")
        .where("Settings > Monitor and alerts", "Ayarlar > Monitor and alerts"),
    guide("analyzer", "speed", "Battery and performance analyzer", "Pil ve performans incelemesi", "tool:bguse")
        .does("Helps find why the phone or Pulse feels slow or drains the battery.", "Telefonun ya da Pulse'un neden yavaşladığını veya pil yediğini bulmaya yardım eder.")
        .can("What wakes the phone for Pulse|Slow and frozen frames per screen|Android's own battery record with root or Shizuku|A background report",
            "Telefonu Pulse için neyin uyandırdığı|Ekran başına yavaş ve donan kareler|Root ya da Shizuku ile Android'in kendi pil kaydı|Arka plan raporu")
        .where("Settings > Functions", "Ayarlar > İşlevler"),
    guide("crashlog", "info", "Crash log", "Çökme kaydı", "tool:crashlog")
        .does("A record of the times Pulse closed by mistake, with phone details, useful when reporting a problem.", "Pulse'un hata verip kapandığı anların telefon bilgileriyle kaydı; sorun bildirirken işe yarar.")
        .can("Filters for crashes, not responding and memory|An optional bug report on the next start, off unless you switch it on; nothing is sent by itself",
            "Çökme, yanıt vermeme ve bellek süzgeçleri|İsteğe bağlı olarak sonraki açılışta hata raporu; siz açmadıkça kapalıdır, kendiliğinden hiçbir şey gönderilmez")
        .where("Settings", "Ayarlar"),
)

internal fun guideApps() = listOf(
    guide("apps", "apps", "Apps (app manager)", "Uygulamalar", "page:apps")
        .does("Every app installed on the phone, with its details and actions.", "Telefonda yüklü her uygulama, ayrıntıları ve işlemleriyle.")
        .can("Search, filter and sort by name, size, install date or last use|Open, force stop, uninstall, save the APK file|An app's page lists its activities, services and permissions|Finds leftovers of removed apps",
            "Ada, boyuta, kurulum tarihine ya da son kullanıma göre arama, süzme, sıralama|Açma, zorla durdurma, kaldırma, APK dosyasını kaydetme|Uygulama sayfası etkinlik, servis ve izinlerini listeler|Kaldırılmış uygulamaların artıklarını bulur")
        .needs("Some actions on system apps need root or Shizuku.", "Sistem uygulamalarındaki bazı işlemler root ya da Shizuku ister.")
        .where("Left menu > Apps", "Sol menü > Apps"),
    guide("debloat", "delete", "Debloat", "Debloat", "page:apps")
        .does("Removes apps that came with the phone and that you do not want. Removing the wrong one can break the phone, so read the label first.",
            "Telefonla gelen ve istemediğiniz uygulamaları kaldırır. Yanlış olanı kaldırmak telefonu bozabilir; önce etiketini okuyun.")
        .can("Each app marked Recommended, Advanced, Expert or Unsafe (Universal Android Debloater list), with a description|Removes for your user only and can reinstall|Undo the last removal",
            "Her uygulama Önerilen, Gelişmiş, Uzman ya da Güvensiz olarak işaretli (Universal Android Debloater listesi) ve açıklamalı|Yalnız sizin kullanıcınız için kaldırır, geri kurabilir|Son kaldırmayı geri alır")
        .needs("Root. The list is downloaded from the internet.", "Root. Liste internetten indirilir.")
        .where("Apps page > Debloat", "Apps sayfası > Debloat"),
    guide("deepsleep", "bell", "Deep sleep and default apps", "Derin uyku ve varsayılan uygulamalar", "page:apps")
        .does("Puts rarely needed preinstalled apps to sleep, and shows which apps open links, calls and files.", "Nadiren gereken hazır uygulamaları uyutur; bağlantı, arama ve dosyaları hangi uygulamaların açtığını gösterir.")
        .can("Deep sleep from a safe list, with a log of every change|A Default apps page", "Güvenli listeden derin uyku, her değişikliğin kaydıyla|Varsayılan uygulamalar sayfası")
        .where("Apps page", "Apps sayfası"),
    guide("installer", "add", "Installer", "Yükleyici", "tool:installer")
        .does("Installs apps from files you downloaded (APK and bundle files).", "İndirdiğiniz dosyalardan uygulama kurar (APK ve paket dosyaları).")
        .can("APK, APKS, APKM, XAPK and zip bundles|Opens straight away when you tap an APK or share it to Pulse|Its own install and uninstall windows|Silent and background modes",
            "APK, APKS, APKM, XAPK ve zip paketleri|Bir APK'ya dokununca ya da Pulse'a paylaşınca hemen açılır|Kendi kurulum ve kaldırma pencereleri|Sessiz ve arka plan modları")
        .needs("Permission to install unknown apps. Root or Shizuku only for silent modes. Not in Pulse Mini.", "Bilinmeyen uygulama yükleme izni. Root ya da Shizuku yalnız sessiz modlar için. Pulse Mini'de yoktur.")
        .where("⋮ menu > Extra apps > APK installer", "⋮ menü > Ekstra uygulamalar > APK yükleyici"),
    guide("goodlock", "gridView", "Good Lock", "Good Lock", "tool:goodlock")
        .does("A helper for Samsung's Good Lock add-on modules.", "Samsung'un Good Lock ek modülleri için yardımcı.")
        .can("Which modules are installed and their versions|Newer versions in Samsung's store", "Hangi modüller kurulu ve sürümleri|Samsung mağazasındaki yeni sürümler")
        .needs("A Samsung phone and internet.", "Samsung telefon ve internet.")
        .where("⋮ menu > Extra apps > Good Lock", "⋮ menü > Ekstra uygulamalar > Good Lock"),
    guide("setedit", "tune", "SetEdit", "SetEdit", "tool:setedit")
        .does("Shows Android's hidden settings values and lets you change them. Change only what you understand.", "Android'in gizli ayar değerlerini gösterir ve değiştirmenize izin verir. Yalnız ne olduğunu bildiğiniz değeri değiştirin.")
        .can("System, secure and global settings|Keeps what you changed so it can be undone", "Sistem, güvenli ve genel ayarlar|Değiştirdiklerinizi saklar, geri alınabilir")
        .needs("Root or Shizuku for most changes.", "Çoğu değişiklik için root ya da Shizuku.")
        .where("Device > SetEdit, or ⋮ menu > Extra apps", "Device > SetEdit ya da ⋮ menü > Ekstra uygulamalar"),
    guide("terminal", "run", "Terminal", "Terminal", "app:TerminalLauncher")
        .does("A screen where you type commands to the phone. For people who know which command they need.", "Telefona komut yazdığınız ekran. Hangi komutu istediğini bilenler içindir.")
        .can("The phone's shell, with root and Shizuku tabs|A Linux tab with full-screen programs, colours, tabs and split view|Ready quick commands and Run in Termux",
            "Root ve Shizuku sekmeleriyle telefon kabuğu|Tam ekran programlar, renkler, sekmeler ve bölünmüş görünümlü Linux sekmesi|Hazır hızlı komutlar ve Termux'ta çalıştırma")
        .needs("Nothing for the plain shell; root or Shizuku for their tabs.", "Düz kabuk için hiçbir şey; kendi sekmeleri için root ya da Shizuku.")
        .where("Left menu > Terminal, or Extra apps > Terminal", "Sol menü > Terminal ya da Ekstra uygulamalar > Terminal"),
)

internal fun guideDevice() = listOf(
    guide("device", "phone", "Device", "Cihaz", "page:device")
        .does("Everything about the phone in one place.", "Telefonla ilgili her şey tek yerde.")
        .can("System, processor, memory, storage, battery, network, temperature, display, camera and sensors|A network latency test and a short benchmark",
            "Sistem, işlemci, bellek, depolama, pil, ağ, sıcaklık, ekran, kamera ve sensörler|Ağ gecikme testi ve kısa hız testi (benchmark)")
        .where("Left menu > Device", "Sol menü > Device"),
    guide("battery", "battery", "Battery health", "Pil sağlığı", "tool:battery")
        .does("How worn the battery is and how it is being used.", "Pilin ne kadar yıprandığı ve nasıl kullanıldığı.")
        .can("Condition, charge cycles and capacity, as far as the phone reports them|Live current, power and temperature|Battery use by app|Time left, learned from your own use",
            "Telefonun bildirdiği kadarıyla durum, şarj döngüsü ve kapasite|Canlı akım, güç ve sıcaklık|Uygulamaya göre pil kullanımı|Kendi kullanımınızdan öğrenilen kalan süre")
        .where("Device > Battery", "Device > Battery"),
    guide("tempgraph", "thermal", "Temperature graph", "Sıcaklık grafiği", "tool:tempgraph")
        .does("Temperature drawn over time, so heating while charging or gaming is visible.", "Sıcaklığın zamana göre çizimi; şarj ya da oyun sırasındaki ısınma görünür.")
        .can("Sensor and battery temperature", "Sensör ve pil sıcaklığı")
        .where("Device > Thermal", "Device > Thermal"),
    guide("sensors", "sensors", "Sensors", "Sensörler", "page:device")
        .does("Every sensor in the phone with its live reading.", "Telefondaki her sensör, canlı değeriyle.")
        .can("Maker, live value and power use", "Üretici, canlı değer ve güç tüketimi")
        .where("Device > Sensors", "Device > Sensors"),
    guide("buds", "volume", "Device manager (earbuds and watch)", "Cihaz yöneticisi (kulaklık ve saat)", "tool:buds")
        .does("Controls Galaxy Buds and Wear OS watches from Pulse.", "Galaxy Buds ve Wear OS saatleri Pulse'tan yönetir.")
        .can("Buds: battery, noise control, touch controls, equalizer, find my earbuds, pause when taken out|Watch over wireless debugging: install apps, send files, screenshots, app list|Auto play when a car or headset connects",
            "Buds: pil, gürültü denetimi, dokunma ayarları, ekolayzır, kulaklığımı bul, çıkarınca duraklatma|Kablosuz hata ayıklamayla saat: uygulama kurma, dosya gönderme, ekran görüntüsü, uygulama listesi|Araç ya da kulaklık bağlanınca otomatik çalma")
        .needs("Bluetooth permission; wireless debugging switched on for the watch.", "Bluetooth izni; saat için kablosuz hata ayıklamanın açık olması.")
        .where("⋮ menu > Extra apps > Device manager", "⋮ menü > Ekstra uygulamalar > Cihaz yöneticisi"),
    guide("pulsewatch", "clock", "Pulse Watch", "Pulse Watch")
        .does("A separate app for Wear OS watches (version 3 and later).", "Wear OS saatler (3 ve sonrası) için ayrı bir uygulama.")
        .can("Watch faces, stopwatch, timer, heart rate, steps, compass, calculator, notes|Messages, calendar, phone and media remote, games, music, file transfer",
            "Saat yüzleri, kronometre, sayaç, nabız, adım, pusula, hesap makinesi, notlar|Mesajlar, takvim, telefon ve medya kumandası, oyunlar, müzik, dosya aktarımı")
        .needs("A Wear OS watch.", "Wear OS saat.")
        .where("Downloaded as PulseWatch.apk from Pulse's releases", "Pulse sürümlerinden PulseWatch.apk olarak indirilir"),
    guide("health", "heart", "Health", "Sağlık", "app:HealthLauncher")
        .does("Steps, exercise and food in one place. The numbers are estimates, not medical measurements.", "Adım, egzersiz ve yemek tek yerde. Sayılar tahmindir, tıbbi ölçüm değildir.")
        .can("Step counter, distance and calories|Heart rate with a fingertip on the camera and flash|Gym exercises with animations, workout log, rest timer|Body measures and a food diary",
            "Adım sayacı, mesafe ve kalori|Kamera ve flaşın üstüne parmak koyarak nabız|Animasyonlu spor hareketleri, antrenman kaydı, dinlenme sayacı|Vücut ölçüleri ve yemek günlüğü")
        .needs("Activity recognition, camera and location, each only when you turn that part on.", "Hareket algılama, kamera ve konum; her biri yalnız o bölümü açınca.")
        .where("Left menu > Health, or ⋮ menu > Extra apps", "Sol menü > Health ya da ⋮ menü > Ekstra uygulamalar"),
)
