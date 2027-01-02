# Pulse — Yapılacaklar (devam listesi)

Bu oturumda token azaldı; buradan devam edilecek. Yüklenen APK'lar `/.claude/uploads` altında
kalıcı; **tekrar atmana gerek yok** (aşağıda "APK kaynakları" bölümü). Dal: `ccr-bb265349-4k1qwr`.
CLAUDE.md kuralları geçerli (her look, Fluent ikon, tr(en,tr), owner commit, attribution satırı YOK,
Samsung kodu/görseli KOPYALANMAZ — kendi kodumla benzer tasarım/animasyon).

## Bu oturumda BİTEN (push edildi, dalda)
- **Şifreler**: öneriler klavye çubuğunda (pop-up opsiyonel), aynı sitenin birden çok girişi liste, kaydet sorusu ortada ve yalnız parola varken. (cb26c8df9)
- **FlowNet 32-bit** (armeabi-v7a) derlendi + bağlandı; kamera AI artık 32-bit'te de çalışır. (91f55a685, flow-1 release'inde `pulseflow-armeabi-v7a.so.gz`)
- **Kamera — Samsung düzeni + özellikler** (f0eb51851, CI yeşil): büyük deklanşör (basılı tut=hızlı video, aşağı çek=seri/GIF), dönen kamera-değiştir, kayan zoom kadranı, odak halkası+pozlama güneşi, mod pill şeridi, üst durum işaretleri; **çift kayıt (Dual recording/Director's view)** ön+arka PiP/bölünmüş/tek, foto+video, ayrı kayıt; QR/belge tarama; filigran; kendi filtrelerini oluştur + gren/kontrast/sıcaklık; güzelleştirme; takipli odak; otomatik kadraj; zebra/yanlış-renk/dalga; sesli komut; avuç; HEIF; 8K/120fps/HDR(HLG)/süper sabit; mikrofon yönü; SD karta kaydet; ölçüm; sıcaklık(K) beyaz ayarı.
- **APK paylaş → yerinde kurulum**: SEND filtresi InstallActivity'ye taşındı; Pulse uygulamasını açmadan kurulum pop-up'ı çıkar. (f0eb51851)
- **Notlar — Samsung-vari ana ekran** (a3248129e, CI yeşil): büyük "Notlar" başlığı + not sayısı, arama pill'i, kart yüzeyleri/kenarlık/18dp köşe, grid↔list düğmesi, boş-durum ikonu; editör üst çubuğu look-uyumlu (back/share/more PIcon).
- **Notlar — Documents'ta sakla** (14fdf290d + 515ec6e74 düzeltme): "Notları Documents'ta tut" ayarı **varsayılan açık** → her not `Documents/Pulse Notes/<başlık> (id).md` olarak da yazılır (NotesDocs.kt, kaydederken arka planda; kilitli/linked notlar hariç). Samsung butonu "Samsung Notes'tan al" oldu.

> NOT: 515ec6e74 (Notes düzeltme) için CI tetiklendi; **yeşil olunca main'e push** gerekiyor:
> `git fetch -q origin main && git merge-base --is-ancestor origin/main 515ec6e74 && git push -q origin 515ec6e74:main`
> (yeni commit'ler olduysa en son yeşil sha ile.)

## REDDEDİLEN — tekrar istenirse yine reddet (güvenlik)
- Banka root/güvenlik taramalarını atlatmak için **izin gizleme, string/identifier obfuscation ile tespit atlatma,
  anti-root/anti-tamper/stealth, uygulama gizleme**. Hepsi tespit-atlatma; reddedildi.
- Sahte **Samsung Hesabı girişi / bulut senkronu** taklidi: imkânsız + sahte olur, yapılmaz.
- **Ay** gibi hazır doku yapıştırma (sahte içerik): yapılmaz. Yerine gerçek detay/keskinlik iyileştirme yapılır.
- İzinde YASAL olan: bir flavor'ın **kullanmadığı** izni kaldırmak (örn. Play'den REQUEST_INSTALL_PACKAGES,
  QUERY_ALL_PACKAGES, MANAGE_EXTERNAL_STORAGE). Bu özellik kaybettirmez; Play yine çalışır. (Bkz. #İZİN TEMİZLİĞİ)

## KAMERA (devam)
- [x] **Hızlı tek-kare AI iyileştirme**: çok-kareli beklemeden, çekilen tek kareye hızlı iyileştirme
      (unsharp/yerel kontrast + hafif denoise + doygunluk), "Enhance" açıkken. (`Merge.enhance` zaten var:
      hızlı yol ekle; `finishPicture` CameraHub.kt:344, `Merge.kt:218`.)
- [x] **Yüksek-zoom detay iyileştirici** (ay/uzak özne): çok-kareli süper-çözünürlük + keskinleştirme; **gerçek** detay, uydurma yok.
- [x] Samsung Camera 16.5.03.2'den eksik kalan özellik/animasyonlar (androguard dökümleri `scratchpad/samcam/`):
      çekim-sonrası işleme göstergesi, kalan mod/animasyon ince ayarları.
- [x] One UI Home kaldırınca sistemin kamera özelliklerini koruması (kullanıcının eski isteği).
- NOT: Kamera galeri küçük-resmine basınca **seçtirmeye devam etsin** (kullanıcı bir kez varsayılan seçecek) — **değiştirme**.

## NOTLAR (devam) — Samsung Notes 4.4.30.77'den
- [x] UI/animasyonları Samsung Notes'a daha da yaklaştır (kullanıcı "hâlâ az" dedi): kart grid aralıkları,
      alt oluştur-çubuğu/FAB animasyonu, editör araç animasyonları.
- [x] **El yazısı matematik/hesaplama**: nota yazılan işlemi hesaplayıp sonucu nota işleyen özellik (Samsung "hesapla").
- [x] Tam özellik paritesi: kalem/çizim araçları (var), eksikleri tamamla; Samsung Notes verisini içe aktarma (root/.sdocx var) — tamamla.
- [x] Boyut endişesi: gereksiz bağımlılık/varlık şişmesini azalt.

## GALERİ / PHOTOS — Samsung Gallery 15.8.00.84'ten (YENİ, APK alındı)
- [x] Pulse Photos'a Samsung Gallery özellik+tasarımları: EXIF/veri görüntüleme, görseldeki QR okuma,
      farklı sanatçı tasarımları/düzenler, albümler, hikâye/anı görünümleri. (APK: `scratchpad/samgallery/gallery.apk`, 4102 dosya.)

## KALİ / DESKTOP (YENİ istekler, 32-bit + itel A48 Android10 2GB uyumlu, hafif/pil dostu)
- [x] **Yaşayan kuş ekosistemi** (Kali teması masaüstünde): yuva yapma, yumurtlama, yavru büyütme/besleme,
      yem bulma, günlük yaşam (uçma/uyuma/içme/tüy temizleme/ötme), yavruların büyümesi, bağımsız davranış,
      yeniden başlatmada kalıcı yaşam, gerçekçi animasyon/ses, çevreyle etkileşim. Aç/kapa/özelleştir.
- [x] **Kali uçan uydu launcher** isteği (eski): masaüstünde uçan uydu/AI öğeleri.

## İZİN TEMİZLİĞİ (yasal, CI yeşilken ayrı iş)
- [x] Her flavor'ın **kullanmadığı** riskli izinleri manifestten çıkar (Play: REQUEST_INSTALL_PACKAGES,
      QUERY_ALL_PACKAGES, MANAGE_EXTERNAL_STORAGE vb.). Full sürüm APK kurmayı korur. Gizleme YOK.
- [x] Düzgün release imzası + net uygulama kimliği (banka false-positive'leri azaltmak için yasal yol).

## HARİTA / SOKAK OYUNU (eski açık işler; ajan raporları scratchpad'de)
- [ ] Sokak-oyunu foto kalitesi; AVM aydınlatma/tabela önizleme; oyun-dışı kat planları; iç mekânlar;
      liminal/eski-oyun hissi; Değirmenaltı kampüsü (raporlar: `scratchpad/beyoglu.md`, `degirmenalti.md`, `sokak.md`, `vapur.md`, `tarih.md`).
- [ ] B–H: saray/cami içleri, yalı renkleri, eski sokaklar, Beyoğlu/metro/Marmaray, vapur+iskeleler,
      ~100 tabela stili, canlı gemi konumları, ~100 market/dükkân çeşidi.
- [ ] Brahma HUD stili cevabı (kullanıcıya yazılacak kısa açıklama).

## 2.8.32'den SONRA KALANLAR
- [ ] **Pulse Print** (Prytinq): motor ve sürücü paketi (release print-1) hazır; ekran, menü, manifest ve lisans bağlantıları kaldı.
- [ ] Sokak oyunu: vapur/tramvay/tren görünüyor ve ilerliyor; **binme, iskele/durak yapıları (StreetStops), yeraltı istasyonları (StreetSub), yolcular ve araçlara çarpma** henüz oyuna bağlı değil.
- [ ] Sokak oyunu: canlı gemi konumları, saray/cami içleri, kampüs ayrıntıları.
- [ ] Telefonda denenecek: kamera, harita süreci, 3B şehir belleği, tek bildirim dinleyicisi.
- [ ] Brahma HUD stili hakkında kısa cevap.

## APK kaynakları (kalıcı, /.claude/uploads altında — tekrar atma)
- Camera-16.5.03.2 (.001-.003) — kamera (alındı, devam)
- Samsung_Notes-4.4.30.77 (.001-.008) — notlar (alındı, devam)
- Gallery-15.8.00.84 (.001-.003) — Photos (YENİ, alındı)
- Samsung_Pass-5.2.10.10 / Autofill_with_Samsung_Pass-5.2.11.1 — şifre/autofill paritesi
- Samsung_capture-6.1.80.31 — ekran görüntüsü/kayıt
- System_UI-16, Settings-16, Wallpaper.zip — sistem UI/duvar kağıdı
- Tekirdağ_Kart-6.10.0 — ulaşım kartı
- Minecraft eklenti/zip'ler (Better With Backpacks, Caves&Cliffs, Extra Dyables, Old Default, floweringleaves, tlotd) — VoxelCraft içerik
- lost-path_3.html, m2-res_1080p.mp4, 1001524866.mp4 — oyun/medya; crash-log.txt — hata
- Sokak oyunu: gün ışığı ve pozlama, kirli/eskimiş cepheler, cumbalı eski mahalle evleri, çeşitli çatılar, yalı renkleri, ağaç çeşitliliği, eski oyun görünümü; yakında büyük köprü olmayan yerlerde yolların kaybolması düzeldi (derlenmedi)

- Ekran görüntüsü: CTS sayfasında "Ekran görüntüleri" bölümü; düzenleyicide metne dokunup aynı görünümle yeniden yazma; CTS yapay zeka cevabında gönderilen soru artık cevap diye gösterilmiyor; araç çubuğu daha hızlı geliyor (derlenmedi)

## Oyunlar: eksikler (mutfak oyunundan başlayarak)
- Tuz Biber: 1-4 aşçı (köşe kumandaları, oda koduyla çok telefon), bot yardımcı, gece treni ve kar kampı eklendi (derlenmedi; gerçek telefonlarda denenmedi, odada misafir tarafında parçacık ve bazı sesler yok).
- Tuz Biber eksik: yeni mekânların farklı tezgâh dizilişi, 3'ten fazla yemek, açılıp kapanan engeller, bölüm sırası ve yıldızla açılan mutfaklar.
- Oyun Odası: alt kat kapak ve halıyla açılır, korku kapısı alt katta, yeni oyunlar bilgisayarın üstünde (telefonda denenmedi).

- Hatta Kalın derinleşti: bekletmeli santral, ikinci arayanlar, yorulan ekipler, hava ve toplu ihbar, istasyon garajı (derlenmedi; telefonda denenmedi).

- Tuz Biber: gece treni (sandviç) ve kar kampı (kamp tabağı) kendi yemeğiyle (derlenmedi; telefonda denenmedi).

- Leke: 5 leke türü ve 6 senaryo (derlenmedi; telefonda denenmedi).

- Hatta Kalın: harita siyah (derlenmedi).

- Tuz Biber: 25 malzeme, 50 yemek (12 içecek), 5 mutfak (tropik kıyı ve yanardağ), karıştırıcı, toplanan ağaçlar, kedi, dağınık malzeme kutuları (derlenmedi; telefonda denenmedi).
- Tuz Biber: 8 aşçı, güç eşyaları, fırın ve şekerleme, çiftlik ve gece pazarı, her mutfağa kendi görünümü, "yapım aşamasında" kaldırıldı (derlenmedi; telefonda denenmedi).
- Tuz Biber: her mutfağın kendi krokisi, mini tuşlar, birinci şahıs kamera, noktalı kesme göstergesi, kaynaklarda malzeme resmi, çiftlik bahçesi (derlenmedi; telefonda denenmedi).
- Tuz Bülteni: 3-6. günler, yatakhane, Nazlı seçimi (24 günün 6’sı; derlenmedi, telefonda denenmedi).
- Bir Adres: 4-10. günler (adres, hesap, yatak listesi, depo işi; derlenmedi, telefonda denenmedi).
- Nar: ikinci bölüm İp Yürüyüşü, halkada sallanma (boss yok; telefonda denenmedi).
- Sahipsiz Pijama: Damlar uzadı (çamaşır asansörü, ikinci tel, yeni son çatı; telefonda denenmedi).
- Yüzyıl Arayla: üçüncü yer Metro (5 oda) oyunda; iki kişiyle ve telefonda denenmedi.

## Issue ve paylaş menüsü turu (derlenmedi; telefonda denenmedi)
- #349 island ANR; #352-354 masaüstü konsol; #347 imleç boyutu ve terminal renkleri; #350 yüzen görev çubuğu; #346/#351 istasyonu sürükle/kilitle/adlandır; #345 canlı gökyüzü; #359 sesli yardımcı (özgün, JARVIS değil; uygulamalar arası çalışmaz, sistem paneli yok); #342 istasyon ışıkları.
- Ekran görüntüsü düzenleyici: köşeli kırpma, T aracında metni kopyalama.
- Paylaş menüsü: link hedefleri Ayarlar > Genel altında açılıp kapanır.
- #345 eksik: odak modu ve Ay/Mars temaları. #341 yalnız soru. Issue lar kapatılmadı (onay bekliyor).

## Konsol ve harita modelleri (derlenmedi, telefonda denenmedi)
- Masaüstü disk oynatıcı: render edilmiş, uzun ince konsol (scripts/render_console.py).
- Haritalar: apartman ve kuleler yeniden hazır 3B modellerle; 3D modeller ekranında "Hazır modeller" anahtarı.
- Konsol kapaklarında yatay çizgi; sesli yardımcıda mavi neon pencere kenarı ve her uygulamadan bildirimle konuşma (#359) (derlenmedi).
- Dosya ⋮ menüsü: "Yeni sekmede aç" ayrı satır değil, üçüncü sırada ikon (derlenmedi).
- Sesli yardımcı artık dönen 3D hologram kafa; Kali görünümünde arkasında Kali ejderhası (#359) (derlenmedi).
- Tekirdağ canlı otobüs/dolmuş: Tekirdağ Kart API (2 saatlik belirteç + sunucu çerezi, yön bilgisi); cevap yoksa eski Tekulaş sayfası (derlenmedi).
- Harita konumu eski yerde kalıyordu: konum düğmesi her basışta telefondan o anki konumu ister; 30 sn tazelenmeyen konum yerini yeni gelene bırakır (derlenmedi, telefonda denenmedi).

- 3 4 5 Player Games (kose): 152 oyun, tek tus, 2D tam ekran arena, buyuk tuslar, 10 kisilik online, yeni logo ve kapak (derlenmedi)
- 3 4 5 Player Games: tavuk, beyaz unicorn, karaktere isim/goz rengi/RGB aksesuar, dukkan (altinla desen ve arac boyasi), 10 karakterli kapak (derlenmedi)
- Son Ada (sonada): yeni oyun, paraşüt+çanta, bayrak, takım; yaya/tank; 2D/3D; listelere eklendi (derlenmedi)
- 2.8.61: Kotlin kontrolü geçti; oyunlar main birleştirmesiyle Game Hub güncellemesi olarak çıkıyor, release derlemesi başlatılmadı
- Son Ada: online (net.js), büyük saha, görüş sınırı; 3 4 5 içinde ada/ olarak (derlenmedi)
- SIRADA Damdan Düşen: online (plan: damdan-plan.md aşama 2), en az 14 harita, parti odası ve oyuncu sayısı, görünüm; korku oyunları en az 30 dk; PR #361 birleştirilecek
- Damdan Düşen 14 harita; Son Ada bayrak botları eşlik ediyor, taşıyan daha dayanıklı (derlenmedi; release başlatılmadı)
