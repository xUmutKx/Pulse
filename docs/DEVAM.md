# Devam notu: Maps sokak oyunu (sonraki sürüm 2.8.46, versionCode 1022)

Dal: `ccr-08391553-4zk6u9`. Son yayımlanan sürüm 2.8.45 (71deb188e). Bu daldaki iş **yarım**: yayımlanmadı, tam Kotlin denetimi (CI) yapılmadı, telefonda denenmedi.
Önce `CLAUDE.md` okunur; oradaki kurallar geçerlidir. Kod: `app/src/main/java/com/umutk/pulse/extras/maps/`.

## İstenenler (sahibin isteği, özet)
1. Yüklenen karakter dosyasındaki model, kıyafet, saç ve yüz oyuna girsin; gotik kız varsayılan olsun; çok sayıda karakter olsun. Eskiler tümden kalkmasın, yenilerle bir arada dursun.
2. Saç daha iyi ve gerçekçi, beden doğal biçimli, etek bel kısmında dar olsun.
3. Tıp (Namık Kemal), ODTÜ mimarlık ve öbür fakülteler çok boş ve tek derslik: içi ve dışı çeşitlensin.
4. Sağ üstteki scooter/kaykay düğmesi kalksın.
5. "Eski oyun" yalnız CRT süzgeciydi; gerçekten daha iyi bir grafik motoru ve tarz istendi.
6. Uzaktaki şeyler çizilsin, birden belirmesin.
7. Markette ürüne dokununca bir yere gitmesin.
8. İzometrik görünüm: hem dokunarak yürüme hem joystick.
9. Ağır dosyalar APK'ya girmesin, indirilsin.
10. Mobilya kataloğu (150 tür × 10 tarz) evlere girsin; evler çok çeşitli olsun; ev ve kafe sandalyeleri farklı olsun; döşeme menüsünde de bulunsun.
11. Daha çok ve daha iyi motosiklet tasarımı.
12. Binalar ayrıntılı ve birbirinden farklı, ışık güzel, gökyüzü/skybox daha iyi, mekân tasarımları daha iyi.
13. Kasma olmasın.
14. Hepsi bitince derle ve yayımla (sahibi bunu istedi: "derle aga").

## Biten (bu dalda)
- **Karakter (1, 2):** `StreetDoll.kt` (dosyayı okur, bedeni/yüzü biçimler, kıyafeti ve saçı kurar; 4 ayrıntı düzeyi; `SETS` 19 kadın, `MEN` 7 erkek, `chance()` sokaktakiler). `SDoll` `SWear.doll` alanında metin olarak saklanır. Varsayılan `StreetSet.START` = Gotik; güncellemeden sonra herkese bir kez verilir (`sg_doll`).
  - Shader: tür 130–137 (ten, kumaş, saç, dantel, metal, etek, yüz, göz), `uJoint/uJointY` (eklemler), `uMk[9]` (boyalar), doku birimi 12 (`dolls.jpg`). Uzva bağlılık `aT.z = tür − 0.45*(1−ağırlık)` ile taşınır.
  - Kalabalık: `Wardrobe`, `COUNT`'tan büyük görünümlerde `StreetDoll.chance` kullanır. İş kıyafetliler ve çocuklar eski bedende.
  - Gardırop: `StreetDollUi.kt` + `StreetCloset.kt` (karakter, kıyafet, yüz, saç, takı, üst, alt; kaydırıcılar). Eski insanlar ve hayvanlar ilk sekmede duruyor.
- **4:** düğme kaldırıldı, telefonda "Kaykay" uygulaması oldu.
- **7:** rafa dokununca yürümez.
- **8:** `set.iso`, `StreetPlay.camera/peek`, shader'da `uRoof` (odada tavan ve öndeki duvar) ve `uPeek` (sokakta oyuncunun önü açılır). Ayarlar > Görünüm ve telefondaki Görünüm. **Hiç çizdirilip bakılmadı.**
- **5 (kısmen):** eski görünüm silindi, yerine `set.tone`: Doğal, Film, Sıcak, Canlı, Çizgi (POST_FS sonu). **Hiç çizdirilip bakılmadı.**

Bakılanlar: karakter gardıropta çizdirildi (iyi), 40 sokak insanı küçük resimde çizdirildi (iyi). Yürüme, oturma, yüzme, sokaktaki kalabalık, izometrik ve tarzlar çizdirilmedi. Compose dosyalarının yalnız yazımı denetlendi; oyun dosyaları bilgisayarda derlendi.

## Görülen kusurlar
- Erkeklerde (`erkek` biçimi) omuzlarda ten kıyafetin içinden çıkıyor (beyaz lekeler), kargo/kot üstünde koyu delikler var. Çözüm: kıyafeti normali boyunca 2–4 mm dışarı almak ya da LOD 1–3'te kaplanan ten üçgenlerini daha geniş gizlemek.
- Bacak teni fazla kırmızı (`dskin`, body dokusu); biraz doygunluk düşürülmeli.
- Saç uçlarında hâlâ sert tel görünümü var; daha yumuşak kenar ve daha az çizgi iyi olur.
- Dudak ortadaki parlama az, göz akı biraz fazla açık.
- Fazla koyu kumaşlarda biçim zor seçiliyor.

## Yapılacaklar, sırayla
1. Yukarıdaki kusurlar; yürüyen, oturan ve yüzen karakteri çizdirip bakmak (`do=walkers`, `do=folk`), izometrik ve tarzlara bakmak (`main.kt`'ye `iso=1`, `tone=n` eklemek gerekir: `g.set.iso`, `g.set.tone`).
2. Web'den kıyafet alma (`StreetBuy.kt:66`, `worn(...)`) yalnız eski alanları değiştiriyor; `wear.doll` doluyken en yakın `SCloth`'a çevrilmeli.
3. Mobilya: katalog dosyası depoda yok, sahibinden yeniden istenmeli (`mobilya-katalogu.html`). Sayfanın kodunda `window.__={thumb:` yerine `window.__={ku:ku,Yu:Yu,thumb:` yazılır; `ku(tür, tarz, {})` parçayı üç boyutlu grup olarak verir, ağ adları malzemedir (w, w2, m, acc, f, stn, gl …). `scripts/street/furniture/ex.js sayfa.html ham.bin` hepsini döker (yaklaşık 10 dk, birkaç yüz MB). Sonra kaynaştır + meshoptimizer ile parça başına ~700 üçgen, int16 (×8000), tür/tarz başına malzeme adları, `furn.bin`. Eksen: oyun (x, −z, y); arka taraf +e. Oyunda `SFurn` listesine (StreetFurnish/StreetFurnishMore), `StreetHomes`'a (eve göre bir tarz) ve kafelere bağlanır.
4. Fakülteler: `StreetCampus.kt` (`make`, `room(kind…)`), `StreetHospital.kt`, `StreetHalls.kt`: koridor, amfi, laboratuvar, anatomi, stüdyo, maket atölyesi, kütüphane, kantin, sergi; dış cephe için `StreetFronts/StreetModern/StreetShell`.
5. Binalar, ışık, gökyüzü (`StreetShader.SKY`, `SLight`), uzak çizim (`StreetPlay.sees`, `tier`, `far`, `horizon`), belirmeyi azaltma (`uFade`).
6. Motosikletler: `StreetVehicles.kt`, `StreetShapes.RIDES`, `StreetKerb` (duranlar), telefonda Garaj listesi.
7. Kasma: `pace`, `thrift`; ayrıntı düzeyi sayıları `conv.mjs` içinde `CAP`.
8. Yayım: aşağıda.

## Yayımlama
1. `python3 -I scripts/srcpack.py streetart` boyut ve SHA-256 yazar; `HdWalls.fallback` (`extras/store/InlinePack.kt`, "streetart") içine konur ve sürümü **1.1.0** yapılır. **Bu yapılmadan yayımlanırsa telefonlarda yeni karakter dosyası olmaz, eski insanlar görünür.** `extras/src/streetart` içine `dolls.bin` ve `dolls.jpg` kondu; paket henüz yeniden yapılmadı.
2. `app/build.gradle.kts` 2.8.46 / 1022, `.github/notes/2.8.46.md`, `WHATS_NEW` (Welcome.kt, EN+TR; uygulamaya göre). Karakter tabanı MakeHuman (CC0) diye anılır.
3. Tek Kotlin denetimi: `scripts/street/render/kc.sh`. Hatasızsa `main`'e gönderilir ve `build.yml` `inputs[release]=true` ile başlatılır.

## Araçlar (`scripts/street/`)
- `doll/conv.mjs`, `dec.mjs`, `tex.js`: karakter dosyasından `dolls.bin` ve atlas üretir (yalnız ayrıntı sayıları değişecekse gerekir; sayfadan çıkarılmış `bin`, `man.json`, `k.js`, `i0–i3.jpg` ister; meshoptimizer gerekir).
- `render/`: oyunu bilgisayarda çizen düzen. `ck2.sh` derler, `go.sh enlem boylam ad seçenek=değer…` PNG verir, `d.sh ad closet set yaw` karakteri çizer (`snaps=dolls`, `snaps=chance` küçük resimler). Yollar eski oturumun geçici klasörünü (`S=…`) gösterir: başta `S`'yi değiştir; Kotlin derleyici, stdlib, coroutines ve org.json jar'ları `$S/kc` içine, `stubs/` dosyaları `$S/g/src` içine konur, klasör `$S/rp` olur. Birkaç dış veri dosyası (`list_m.txt`) yalnız market denemesi içindir.

## Uyulan sınırlar
Mağaza sitelerinden ürün fotoğrafı kopyalanmaz; marka/logo ve korunan karakter kullanılmaz; gizli anahtar gömülmez; gerçek kişilerin fotoğrafları depoya konmaz; karakterler kurmaca yetişkindir ve her zaman giyiniktir. Alt ajan kullanılmaz, commit'ler sahibin adıyla ve ek satırsız atılır.
## Durum (26 Aralık 2026, dal `ccr-bb265349-4k1qwr`)
Sürüm 2.8.46 hazırlandı: `streetart` 1.1.0, `arcade` 1.2.0, notlar ve WHATS_NEW yazıldı. Kıyafet alma yeni karaktere giyiliyor. Yayım için sahibin onayı gerekir. Telefonda denenmedi.

## Street game speed (done)
- Own process: `StreetActivity` (`:street`, ExtraTool.kt), opened by MapsHub; `MapStreet.View` over the map only when that is refused.
- `StreetWorld.load(part = true)` makes a small first piece (half the reach, a third of the corners); `SWorld.part` asks for all of it at once afterwards.
- The builder thread has a normal rank (the lowest one is kept on the slow cores), the ground is cut by up to 4 threads, `baseline-prof.txt` has the maps package.
- Buffers, shop boards (`nextSigns`, `signStep`) and shadows (`dimTex`, 4 parts) go over in frames of their own.
- Time it on the computer: `scripts/street/render/src/time.kt` (`Time lat lon far`), render with `whole=1` to wait for the full town.
