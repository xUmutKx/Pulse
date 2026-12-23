# Pulse: performans, depolama ve eksik özellik raporu

23.12.2026. Dört alt ajan taradı: müzik oynatıcılar, dosya yöneticileri ve temizleyiciler, video ve YouTube uygulamaları, Pulse'un işlemci / RAM / pil kullanımı. Bulgular kod okumaya dayanır; hiçbiri cihazda ölçülmedi. İş boyu: K küçük, O orta, B büyük.

## 1. Düzeltilen arıza (yeni APK gerekiyor)

Haftalık otomatik yedek Linux programlarını ve klasör bağlantılarını da zip'liyor, bitmiyor, klavye her kapanışta bir yenisini sıraya sokuyordu (296 bekleyen iş). Artık tek iş, günde en çok bir deneme, en çok 500 MB, 2 GB'tan az boş yerde çalışmıyor.

## 2. Hâlâ depo dolduranlar

Pulse'un kendi önbelleğini süpüren bir şey yok (temizleyici Pulse'u atlıyor). Açılışta yaş ve boyut sınırlı tek bir süpürge 1–5'i çözer.

| # | Ne birikiyor | Yer | İş |
|---|---|---|---|
| 1 | Studio / FilmCraft dışa aktarımlarının kopyası (büyük olasılıkla en büyüğü) | StudioMedia.kt:207, StudioPhoto.kt:502 | K |
| 2 | Medya araçlarının geçici kopyaları | MediaTools.kt:123, CutTab.kt:61 | K |
| 3 | Açılan ve uzaktan indirilen dosyaların tam kopyası | FilesActivity.kt:71, RemotePage.kt:126 | K |
| 4 | Arşivden çıkarılanlar (`cache/arc`, `arcthumb`) | ExplorerArchive.kt, ExplorerArcThumb.kt:47 | K |
| 5 | Sınırsız küçük resim ve paylaşım önbellekleri | FilePreview.kt:67, ImageViewer.kt:306, LyricsShare.kt:195 | K |
| 6 | Çöp kutusu yalnız sayfası açılınca boşalıyor, boyut sınırı yok | RecycleBin.kt:78 | K |
| 7 | Boyama geri alma dosyaları (1,5 GB'a kadar kalabiliyor) | PixelUndo.kt:133 | K |
| 8 | Yedekler (2–3 tane, her biri 500 MB'a kadar); APK, kayıt, harita da giriyor | DataBackup.kt:26 | K |
| 9 | Eski Poweramp yedekleri, indirilen Pulse APK'ları | PowerampImport.kt:34, PulseApps.kt:170 | K |
| 10 | Şarkı başına kapak videosu (İndirilenler/Pulse/Data) | ArtCanvas.kt:190 | K |

Yan hata: çöp kutusunda eski yer doluysa "geri yükle" `/restored/...` gibi geçersiz bir yola yazmaya çalışıyor (RecycleBin.kt:91).

Veri kaybı riski: Linux ortamını silerken, içinde telefonun klasörüne bağlantı varsa hedefin içi de silinebilir (LinuxEnv.kt:212, TermPkg.kt:83). Olasılık düşük, sonucu ağır.

## 3. İşlemci, pil, RAM

| # | Sorun | Yer | İş |
|---|---|---|---|
| 1 | Ada (island) ekran kapalıyken de 200–700 ms'de bir yokluyor | IslandService.kt:134 | K |
| 2 | Boş bir işlev için 3 saniyede bir yeni iş parçacığı | ai/cc/Overlay.kt:435 | K |
| 3 | Yüzen şarkı sözü 400 ms'de bir, müzik yokken de | LyricsOverlay.kt:251 | K |
| 4 | Pulse öndeyken "bellek azaldı" uyarısı yok sayılıyor | PulseApp.kt:191 | K |
| 5 | Resim önbellekleri sabit boyutlu (32 + 24 + 24 MB…), az RAM'de küçülmüyor | FilePreview.kt:39 ve diğerleri | O |
| 6 | Depolama sayfası aynı anda dört tam tarama başlatıyor, çıkınca durmuyor | Guardians.kt:393 | O |
| 7 | Her Dosyalar açılışında tüm depoyu gezen yeni iş parçacığı | FilesActivity.kt:97 | K |
| 8 | Maskot animasyonu ekran kapalıyken sürüyor | ai/cc/Buddy.kt:523 | K |
| 9 | Ses analizi (FFT) görselleştirici yokken de çalışıyor | music/MusicLevels | K |
| 10 | Her süreç için ayrı 300 MB resim disk önbelleği | PulseApp.kt:49 | K |
| 11 | Uzun listede her olayda tüm sıra yeniden kuruluyor ve dosyaya yazılıyor | MusicPlayerEngine.kt | K–O |

## 4. Müzik (diğer oynatıcılarda var, Pulse'ta yok)

- **K:** her görünümde "sıradaki olarak çal"; aynı albümde yumuşak geçişi kapatma (gapless bozuluyor); sistem ekolayzerine bağlanma; A-B tekrarı.
- **O:** Android Auto ve sesli arama; birden çok kayıtlı sıra; uzun parçada konum ve yer imi; disk / parça no ve albüm sanatçısı; çevrimiçi şarkı önbelleği; scrobbling; CUE; klasör ağacı; USB DAC.
- **B:** parametrik EQ ve kulaklık profilleri; Cast / DLNA; kendi sunucun (Subsonic, Jellyfin, WebDAV).

Kaynaklar: [Auxio](https://raw.githubusercontent.com/OxygenCobalt/Auxio/dev/README.md), [Gramophone](https://raw.githubusercontent.com/FoedusProgramme/Gramophone/beta/readme.md), [Metrolist](https://github.com/MetrolistGroup/Metrolist), [Symfonium](https://symfonium.app/), [Poweramp](https://powerampapp.com/).

## 5. Video ve YouTube

- **K:** video oynarken en yüksek ekran hızını zorlamamak (YtxActivity.kt:310); az RAM'de tampon ve küçük resim sınırı; YTX'te uyku zamanlayıcı; A-B tekrarı.
- **O:** ekran kapalıyken ses offload (pil); bölümler (chapters); kelimeyle engelleme ve Shorts gizleme; DeArrow; abonelik grupları; yeni video bildirimi; gece modu / diyalog güçlendirme; iki altyazı; ses gecikmesi; güç tasarrufu ve ısınma modu.
- **B:** Google hesabı olmadan abonelik; Chromecast / DLNA; yerel oynatıcıda ağ paylaşımları; tam ASS altyazı.
- AC3 / DTS seçenekleri şu an işe yaramıyor olabilir: FFmpeg ses çözücüsü bağımlılığı yok (VideoPlayer.kt:226).

Kaynaklar: [NewPipe](https://github.com/TeamNewPipe/NewPipe/blob/dev/doc/README.md), [PipePipe](https://github.com/InfinityLoop1308/PipePipe), [LibreTube](https://github.com/libre-tube/LibreTube), [Just Player](https://github.com/moneytoo/Player), [Next Player](https://github.com/anilbeesetti/nextplayer), [mpv-android](https://github.com/mpv-android/mpv-android), [Media3 pil rehberi](https://developer.android.com/media/media3/exoplayer/battery-consumption).

## 6. Dosyalar ve temizlik

- **Zaten var:** kopya bulucu, büyük dosyalar, boş klasörler, temizlik kuralları, depolama analizi, çöp kutusu, SMB / SFTP / FTP / WebDAV / Drive.
- **K:** temizleyicide hariç tutma listesi; kullanılmayan uygulama önerisi; eski ekran görüntüleri; regex ile toplu ad değiştirme.
- **O:** "son taramadan beri ne büyüdü" (bugünkü sorunu anında gösterirdi); zamanlı temizlik; benzer ve bulanık fotoğraf; dosya içinde arama; klasör sekmeleri; chmod; PC'den erişim (FTP / web sunucusu).
- **B:** çift panel.

Kaynaklar: [SD Maid SE](https://github.com/d4rken-org/sdmaid-se), [Total Commander](https://www.ghisler.com/android.htm), [Material Files](https://github.com/zhanghai/MaterialFiles), [Amaze](https://github.com/TeamAmaze/AmazeFileManager), [Files by Google](https://support.google.com/files/answer/9848742).

## 7. Önerilen sıra

1. Önbellek süpürgesi, çöp kutusunun açılışta boşalması, yedekten APK / kayıt / harita çıkarma (bölüm 2)
2. Ekran kapalıyken duran döngüler ve 3 saniyelik boş iş (bölüm 3, 1–3 ve 8)
3. Az RAM paketi: önbellek boyutları, bellek uyarısı, depolama sayfasında tek tarama
4. "Ne büyüdü" görünümü ve Pulse'un kendi yer kullanımı ekranı
5. Küçük özellikler: sıradaki olarak çal, A-B, uyku zamanlayıcı, DeArrow

1 GB RAM'li telefonda bütün özelliklerin birlikte akıcı çalışacağı söylenemez; o sınıf için küçük paket (fossLite) daha gerçekçi.
