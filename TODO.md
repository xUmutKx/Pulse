# Yapılacak

## Haritalar
- yapıldı (derlenmedi, haritaya bağlandı, ayarda açılıp kapanır): İstanbul raylı sistem haritası (metro, Marmaray, tramvay, füniküler, metrobüs hatları ve istasyonları). Veri ve planlayıcı `maps-rail` dalında (MapRail.kt), haritaya bağlanmadı ve derlenmedi.
- yapılacak: Hatta dokununca durakları göster; durakta en fazla 3 hat, kalanı açılır liste.
- yapıldı (derlenmedi; İstanbul içinde Transitous, yoksa kendi planlayıcı): Çoklu aktarmalı toplu taşıma rotası (yürü, metrobüs, Marmaray, metro, otobüs aktarmalı; RAPTOR tarzı algoritma). Önce Transitous, yoksa kendi planlayıcı.
- yapılacak: Kite (MatteoFX1/kite-maps) görünümü: AMOLED siyah sade harita ve beyaz (açık) görünüm.
- yapıldı (derlenmedi): Harita stili seçicisini sadeleştir (Beyaz, Karanlık/AMOLED, Uydu, Google); Kite görünümü varsayılan.
- yapıldı (derlenmedi): Bina kaynağı varsayılanı Kite'ın (OpenFreeMap) binaları, Pulse bina dokuları seçenek olarak kalsın.
- yapılacak: Yer ayrıntısı: anahtarsız fotoğraf, yorum, saatler (Kite'ın yöntemi), bizde yoksa buradan.
- yapılacak: Navigasyonu daha akıcı yap (kare kare kayma, imleç ekranın altında, hıza göre yakınlaştırma).
- Krediler: egdmte/marmaroty (AGPL-3), MatteoFX1/kite-maps (GPL-3).

## Punk Store, kamera, launcher
- yapılacak: Helper for Morphe'yi Punk Store'a göm (50 MB ayrı uygulama olmadan APKMirror'dan doğrudan indirme). Plan: rushiranpise/helper-for-morphe (GPL-3.0) adımları: paket adıyla arama, uygulama sayfası, en yeni kararlı sürüm, telefona uygun varyant (APK, ABI, nodpi), indirme düğmesi, `#download-link` mağazanın kendi indirme kuyruğuna (tarayıcı user agent, referer, çerez). Aynısı ayrı PunkStore uygulamasına da.
- yapılacak: Kamera gece fotoğrafı modunda yıldız haritası: telefonun baktığı yöndeki yıldızlar, takımyıldızlar, gezegenler (pusula, eğim, konum, saat).
- yapılacak: Ubuntu ve Debian launcher görünümlerine resmi duvar kâğıdı (erişilebilir ve lisansı doğrulanmış kaynak bulununca; bkz. extras/linux/CREDITS.md).

## Kenar paneli (Toolkit)
- Yapıldı (derlendi, telefonda denenmedi): araçlar Pulse'u açmadan küçük pencerede açılır; el feneri, ses modu, ekran yönü panelde çalışır; ekran görüntüsü, güç menüsü, yüzen klavye, QR okuyucu doğrudan çalışır; çoklu araç ekleme; ızgara/kart/liste görünümü; 3D çevirme animasyonları; 8 topu turuncu/beyaz.
- yapılacak: Telefonda dene: araç penceresi her uygulamanın üstünde açılıyor mu, anahtarların açık/kapalı rengi doğru mu.
- yapılacak: "Renkli yazı" tahmini 8 topunun cevabıydı; başka bir yazıysa onu da turuncu/beyaz yap.
- yapılacak: Kalan araçların da panelde canlı karosu olsun (su, sayaç ölçerleri, kronometre/zamanlayıcı süresi).

## Eski büyük liste (kullanıcının 17 maddesi, 2026-12-17)
Bu oturumda yapılanlar "yapıldı (derlenmedi)" diye işaretli; geri kalan her madde yapılacak ya da önceki işte yapıldıysa telefonda doğrulanacak.

1. Launcher: 4 Linux görünümü (Kali, Debian, Ubuntu, Mint) — pencere süslemeleri, pencere listesi, yeni dikey duvar kâğıtları ve önizlemeler yapıldı (derlenmedi). yapılacak: başlat menülerini dağıtımla birebir karşılaştır; önizlemedeki düz renkli ikonlar gerçek ikonlarla değişecek.
2. YTX: yapılacak/kontrol: cam efektleri varsayılan kapalı; video yüklenmezse başka kaynağa geçiş; tam ekranda üst çubuktaki tuhaf öğeler; tam ekrandan dönünce yenilemeden düzgün tam ekran; kasma (CPU).
3. Terminal ve klavye: Pulse'un kendi pkg/apt'i (Termux uygulaması yok) yapıldı (derlenmedi). yapılacak/kontrol: Ctrl+A tümünü seç, doğrudan kopyalama, ayarlanabilir dead zone.
4. Txt: yapılacak/kontrol: kaydırma çubuğu; çok büyük dosyalar; yeni dosya Files'ta görünsün; "kaydedildi" bildirimi.
5. Files: yapıldı (derlenmedi): APK dokununca doğrudan kurulum, her dosya türü açılır, toplu çıkarma menüsü, kopyala tuşu basılı tutunca menü (kopyala, kes, şuraya kopyala/taşı, çoğalt, yol/ad), arşivde ve listede eski küçük resim hatası, hızlı paralel zip/APK çıkarma, kalan süre sağda. yapılacak/kontrol: momentum kaydırma; silme; çift çöp popup'ı; her dosyada 3 nokta; X'li yapıştır çubuğu; klasör kopyalama.
6. Kilitli klasör: yapılacak/kontrol: bir alana 5 dokunuşla açılma; basılı tutup "kilitle"; kilitli dosyalar galeride gizli; basit şifre.
7. Music: karaoke (vokal azalt/artır, ton) yapıldı (derlenmedi). yapılacak/kontrol: play karışık çalmayı sormadan; lyrics paylaşımı o anki satırdan; blur + 5 düz renk; lyrics düzenlemeleri gerçek LRC/etikete; kapaklar dosyaya.
8. CTS: yapıldı (derlenmedi): foto seçince kapanma, AI düğmesi, korumalı uygulamada siyah ekran (root screencap, yoksa canlı uygulama altta), PiP engeli, basılı tutup açılınca kapanınca arkada kalmama. yapılacak/kontrol: serbest çizimle metin seçimi; dokununca alan seçimi; kare seçim; sayfayı kaydırıp kopyalama (uzun ekran görüntüsü).
9. Yapay zeka: yapılacak/kontrol: Gemma 4 E2B/E4B (görsel, ses, video, metin), isteğe bağlı sansürsüz model, Edge Gallery modelleri, GPU > CPU, NPU varsa; quantization; bağlam sıkıştırma; uzun kod.
10. Model dosyaları: yapılacak/kontrol: belirli indirme klasörü; eski modeller oraya otomatik taşınsın; silerken açılacak yer uyarısı.
11. Maps: yapıldı (derlenmedi): apartman çatıları, kaleler, şehre göre favoriler, Adana ve 9 büyükşehirde OSM'den tüm hatlar (metro önce). yapılacak: yukarıdaki "Haritalar" bölümü (Marmaray, raylı harita, aktarmalı rota, Kite, beyaz harita, mekan fotoğraf/yorum, navigasyon).
12. Galeri: yapılacak/kontrol: bilgi paneli açıkken fotoğraflar arasında kaydırma.
13. Takvim: yapılacak/kontrol: Türk özel günleri.
14. Morphe helper gömülü + Store widget'ı ana ekrana geri: yapılacak (yukarıda plan var).
15. Kamera: yıldız izi (1 saat → 12 sn video) mevcut; ayarlar vurgusu beyaz yapıldı (derlenmedi). Pulse'ta Material You zaten varsayılan kapalı, mod "sistem". yapılacak/kontrol: kameranın açık modda açık tema göstermesi.
16. Canvas: yapılacak/kontrol: alttaki yazıların bazı arka planlarda okunmaması.
17. Kenar paneli: yukarıdaki "Kenar paneli" bölümüne bakın.

## Son oturum (durum)

2026-12-17 oturumu: hepsi main'e pushlandı, telefonda denenmedi. Derleme kontrolü en sonda tek sefer yapıldı (sonuç aşağıda).

Yapıldı:
- Files: silme root/Shizuku'ya düşüyor, "silinemedi" sadece gerçekten kalanları sayıyor; çöpe taşırken soru yok (tek popup); sütun görünümünde her dosyada ⋮; yapıştır çubuğunda ✕; klasör kendi içine yapıştırılamıyor, klasör kopyalama düzeldi; kaydırma momentumu bozulmuyor; yeni dosya/klasör parlıyor.
- Music: boş kuyrukta Oynat kütüphaneyi karışık çalıyor; söz paylaşımı çalan satırla açılıyor, bulanık ve 5 düz renk; FLAC'a söz ve kapak yazma.
- CTS: ekran görüntüsü çubuğunda "metni kopyala" (uzun görüntü dilim dilim OCR). Serbest çizimle seçim ve kare seçim zaten vardı.
- Klavye: e-posta alanında en çok kullanılan adres başta, diğerleri arkasında. Terminal Ctrl+A, dead zone, takvim özel günleri önceden yapılmıştı.
- YTX: "Bunu mu demek istediniz" / düzeltilmiş arama satırı. Geçmiş ve yorumlar zaten vardı.
- Kenar paneli: su, kronometre, zamanlayıcı canlı kutuları; sayaç/su/kronometre menüden sıfırlanıyor.
- Pulse AI: eski klasördeki modeller tek model klasörüne taşınıyor; silmeden önce onay ve boşalacak alan.
- Haritalar: stil listesi Beyaz, Karanlık (AMOLED), Uydu, Google; gerisi "Diğer" altında; varsayılan siyah/beyaz sade görünüm ve OpenFreeMap binaları. İstanbul raylı sistem haritası ve aktarmalı rota.
- Zaten vardı: Supernova çekmeceden ana ekrana sürükleme, Punk Store widget'ları, model klasörü.

Kalan (yapılacak, cihazda deneme veya daha fazla ayrıntı gerekiyor):
- Haritalar: hatta dokununca duraklar listesi, mekan fotoğraf/yorum (Kite yöntemi), akıcı navigasyon, cami kubbeleri, yakınlaştırma momentumu.
- YTX: kasma (CPU), tam ekran çubuğu tuhaflıkları.
- Supernova Material ikon ayarı, kenar paneli kapanma sorunu, GameHub (siteler, sadece logolu yükleme, kapak seçenekleri).
- Morphe helper Punk Store'a gömülü, kamera yıldız haritası, Ubuntu/Debian duvar kâğıtları, Gemma 4 ve diğer yapay zeka maddeleri, 8-ball renkli yazı.
- Derlenirken: notlar ve WHATS_NEW, sonra build.

## Web sitesi (masaüstü)
- yapıldı: Dosya Gezgini (Windows 11 görünümü, tarayıcıda kalan gerçek dosyalar, yükleme, sürükle bırak, sağ tık / uzun basma menüsü, Geri Dönüşüm Kutusu), bilgisayardan klasör ve WebDAV bağlama, görüntüleyici (resim, video, ses, PDF, metin, HTML uygulama), oturum geri gelir, klavye pencereleri kaydırmaz, Linux masaüstleri (Kali Xfce/Plasma, Ubuntu, Debian, Mint), uygulama tanıtım satırları, modüller (docs/site/desk/mods: Dönüştür, Sağlık ve spor, Yükleyici, Cihaz yöneticisi). Site main'e gidince kendisi çıkıyor; .github/workflows/sitetest.yml Chrome'da dener.
- yapılacak: Masaüstü klasöründeki dosyalar masaüstünde simge olarak görünsün; Gezgin'de sekmeler; dosyaları kenar çubuğundaki klasörlere sürükleyip taşıma.
- yapılacak: Uygulamaları Pulse'takiyle birebir yap (şu an çoğu küçük bir sürüm); her biri mods/ altında ayrı dosya olarak, index.json'a eklenerek.
- yapılacak: Linux masaüstlerinin uygulamaları (Kali araç menüsü, Plasma ayarları, GNOME Dosyalar) sitede kendi görünümleriyle; Kali'de E17 görünümü.
- yapılacak: Google Drive bağlama (bir OAuth istemci kimliği gerekir; WebDAV ve bilgisayardaki klasör çalışıyor).

## Küçük güncellemeler
- yapıldı: classes2.dex eksik olunca Android sadece classes.dex'i okuyordu (2.8.55 güncelleme 8 açılmadı). scripts/livepatch.py artık bütün numaraları koyuyor, Live.kt boşluğu APK'dan dolduruyor, her güncelleme live.yml'de emülatörde açılıp deneniyor (scripts/livetest.sh), bozuk 3/5/6/8 geri çekildi.
- yapılacak: Bir sonraki tam APK'da launcher'ın klavye açılınca pencereleri kaydırması (LauncherActivity adjustResize) incelenmeli; bu AndroidManifest değişikliği küçük güncelleme ile gitmez.
- yapılacak: Küçük güncelleme yolu bozuk: Live #9 ve #10'da full/lite/mini emülatörde açılmadı (classes4.dex "Out-of-order method_ids", VerifyError e7.y; mini'de WorkManager AbstractMethodError), yalnız 32bit açıldı. Yayın yapılmadı (try adımı durdurdu). -applymapping ile R8 çıktısı APK'nın koduyla uyuşmuyor; düzelene kadar değişiklikler tam APK ile gider.
- yapıldı (derlenmedi): Kenar paneli: açık erişilebilirlik servisleri hatırlanır, çökme döngüsünden sonra Android'in kapattıkları yeniden açılır (A11yRepair.restore).

