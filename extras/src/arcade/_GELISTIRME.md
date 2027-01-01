# HTML oyunları geliştirme rehberi

Bu dosya, Pulse'taki HTML oyunlarını başka bir yerde geliştirip geri koymak için. Bir yapay zekâya oyunla birlikte bunu da ver.

## Adımlar

1. Oyunun geliştirme zip'ini indir: `https://raw.githubusercontent.com/xUmutKx/Pulse/games/dev/<oyun>.zip`
   (örnek: `.../games/dev/yumurcak.zip`). İçinde oyunun klasörü, ortak dosyalar ve bu rehber var.
2. Zip'i aç. Klasör düzenini bozma: ortak dosyalar (`_g3.js` gibi) oyun klasörünün **yanında** durur.
3. Dene: zip'i açtığın yerde `python3 -m http.server` çalıştır, `http://localhost:8000/<oyun>/` adresini aç.
4. Yalnız `<oyun>/` klasörünün içini değiştir.
5. Klasörü depoda aynı yere koy: `extras/src/arcade/<oyun>/`, `main` dalı.
6. "Games" iş akışı paketi kendisi hazırlar. Game Hub'da oyunun yanında "Güncelle" çıkar. Yeni APK gerekmez.

Yepyeni bir oyunun Game Hub'da görünmesi için uygulamaya da eklenmesi gerekir; o iş yeni APK ister.

## Bozulmaması gerekenler

- **Klasör adı** (`<oyun>`) değişmez, giriş dosyası `index.html` kalır.
- **Kayıt adı** değişmez: `Kit.setup({id:'...'})` ve `localStorage` anahtarları. Değişirse oyuncunun kaydı kaybolmuş görünür. Kayıtları silme.
- Kaydın biçimi değişecekse eski kayıt da okunmalı: eksik alan için varsayılan ver.
- `<script src="../_....js"></script>` satırları **birebir** kalır. Paketleyici bu satırı arar ve dosyanın içini sayfaya koyar.
- Ortak dosyaları (`_` ile başlayanlar) değiştirme; değişirse onu kullanan bütün oyunlar etkilenir.
- Masa oyunlarının zip'inde `salon/people.bin` de var (masadaki yüzler); ona da dokunma.
- Adı `_` ile başlayan dosyalar ve `tools` klasörü oyuna konmaz.

## Kurallar

- İnternetten dosya çekme: resim, yazı tipi, ses, kütüphane oyunun klasöründe olsun. Oyun çevrimdışı açılır.
- `toDataURL`, `getImageData`, `toBlob` kullanma: bazı tarayıcılar boş resim döndürür. Hazır resim koy ya da `_pics.js` kullan.
- Dil: İngilizce varsayılan, Türkçe ikinci. Her yazı `t('English','Türkçe')` ile.
- Görünüm: oyunun kendi çizimi. Emoji yok. Başka oyunun adı, logosu, karakteri, metni, müziği, görseli kopyalanmaz.
- Telefon: dik ve yatay ekran, dokunmatik, en az 44 px düğme, çentik için `env(safe-area-inset-*)`. Klavye ve fare de çalışsın.
- Hız: hareket yokken çizim dursun, arka planda ses sussun, her karede yeni nesne üretme.
- İyi bir oyunda bulunsun: kısa öğretici, zorluk seçimi, ilerleme kaydı, kaydı dışa ve içe aktarma, ses ayarı, duraklatma, hedefler.
- Gerçek kişi, adres, e-posta, anahtar koyma: depo herkese açık.

## Ortak dosyalar

| Dosya | Ne işe yarar |
|---|---|
| `_g3.js` | Küçük 3B motor, `t()` çeviri ve `Kit` (menü, düğmeler, kayıt, ses) |
| `_guide.js` | Oynarken öğreten rehber; adımlar oyunun `guide.js` dosyasında |
| `_table.js` | Kart ve taş oyunlarının masası, oyuncular, kartlar (`_g3.js` ister) |
| `_fig.js` | Kodla yapılan figürler, düşen ve çarpan parçalar (`_g3.js` ister) |
| `_pics.js` | Tuvali geri okumadan resim gösterme |
| `_plus.js` | Zorluk seçimi, kalıcı hedefler, kaydı yazı olarak taşıma (hiçbir şey istemez) |
| `_flat.js` | Masa oyunlarının gerçek 2D çizimi: kameranın yerine 2D tuval (`_table.js` ister); oyunun kendi parçaları `flat.js` dosyasında |
| `_coach.js` | Hamleyi açıklayan öğretmen (`_table.js` ister) |
| `_pad.js` | Oyun kontrolcüsü ve tuşu olmayan oyunlarda ok tuşlarıyla imleç. Sayfaya `_lang.js` satırından hemen sonra konur; düğmeler dosyanın içindeki `MAPS` tablosunda ya da oyunda `Pad.map({...})` ile. Kontrolcüyü kendi okuyan oyunda durur |
| `_net.js`, `_online.js` | Kodla girilen çevrimiçi oda. Masanın kuralı değişirse sürümü (`WIRE`) de artırılır |

`Kit` kısaca: `Kit.setup({id,name,about,accent,frame,start,leave,buttons,keys})` başlatır, `Kit.keep` kayıttır, `Kit.save()` yazar,
`Kit.hud([[değer,'ad']])` üst sayılar, `Kit.say('...')` kısa yazı, `Kit.tone(frekans,süre)` ses, `Kit.over(başlık,metin,yeniden)` bitiş.

## Yapay zekâya verilecek istek

> Ekte bir HTML oyunu, ortak dosyaları ve `_GELISTIRME.md` var. Önce rehberi oku. Yalnız `<oyun>/` klasörünü değiştir.
> Şunları geliştir: … Kayıt adını, `../_*.js` satırlarını ve klasör düzenini koru. Tarayıcıda dik ve yatay dene,
> konsolda hata kalmasın. Bana yalnız `<oyun>/` klasörünün son hâlini zip olarak ver.

## Oyunlar

"Bilinen eksik" sütunu koda metin aramasıyla çıkarıldı, tek tek oynanarak değil. Boş olması eksik yok demek değildir.

| Klasör | Ad | Kod dosyası | Ortak dosyalar | Bilinen eksik |
|---|---|---|---|---|
| `batak` | Batak | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` | zorluk seçimi yok |
| `bughunt` | Bug Hunt: Night Shift | 2 | `_g3.js` `_guide.js` | içerik az, zorluk seçimi yok |
| `dama` | Dama | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` | zorluk seçimi yok |
| `deeplantern` | Deep Lantern | 3 | `_g3.js` `_plus.js` `_guide.js` |  |
| `dosyalar` | Cold Files | 20 | `_pics.js` `_guide.js` |  |
| `dusk` | Ten Thousand Wings | 2 | `_guide.js` | içerik az |
| `dustrally` | Dust Rally | 2 | `_g3.js` `_guide.js` | içerik az, zorluk seçimi yok, ilerleme kaydı yok |
| `emberpass` | Ember Pass | 2 | `_g3.js` `_guide.js` | içerik az, zorluk seçimi yok, ilerleme kaydı yok |
| `erlik` | Erlik's Gate | 18 | `_pics.js` `_guide.js` |  |
| `fisek` | Son Fişek | 2 | `_g3.js` `_table.js` `_fig.js` `_net.js` `_online.js` `_guide.js` |  |
| `gecit` | The Pass | 21 | `_guide.js` |  |
| `gridkeeper` | Gridkeeper | 2 | `_guide.js` | içerik az |
| `hileli` | Loaded Dice | 26 | – | kayıt dışa aktarma yok |
| `hokey` | Air Hockey | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` |  |
| `hollowkeep` | Hollow Keep | 3 | `_g3.js` `_plus.js` `_guide.js` |  |
| `hookline` | Hookline | 2 | `_guide.js` | içerik az |
| `iksir` | Potion House | 14 | `_pics.js` `_guide.js` |  |
| `incehava` | Thin Air | 36 | `_guide.js` |  |
| `kandil` | Kandil | 2 | `_g3.js` `_table.js` `_guide.js` |  |
| `karakoc` | Black Ram | 23 | `_pics.js` `_guide.js` | kayıt dışa aktarma yok |
| `katmer` | Katmer | 7 | `_guide.js` |  |
| `koliler` | Every Box | 38 | `_guide.js` |  |
| `kovanalti` | Kovan Altı | 18 | `_guide.js` |  |
| `koztac` | Ember Crown | 20 | `_pics.js` `_guide.js` |  |
| `kurbaga` | Willow Frogs | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` | içerik az |
| `langirt` | Table Football | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` |  |
| `lastspoon` | Last Spoon | 2 | `_g3.js` `_pics.js` `_table.js` `_net.js` `_online.js` `_guide.js` |  |
| `lufer` | Lüfer | 19 | `_pics.js` `_guide.js` |  |
| `mumpayi` | A Share of the Candle | 28 | – |  |
| `oba` | Oba: From Tent to Throne | 2 | `_pics.js` `_g3.js` `_guide.js` |  |
| `ocak` | The Last Hearth | 26 | `_guide.js` |  |
| `okey101` | 101 Okey | 1 | `_g3.js` `_table.js` `_coach.js` `_net.js` `_online.js` | zorluk seçimi yok |
| `patika` | Patika: Seven Mountains | 16 | `_lang.js` `_guide.js` | gerçek telefonda denenmedi |
| `pisti` | Pişti | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` | zorluk seçimi yok |
| `reddome` | Red Dome | 3 | `_g3.js` `_plus.js` `_guide.js` |  |
| `salon` | Games Room | 6 | `_g3.js` `_table.js` `_guide.js` `_net.js` `_online.js` |  |
| `satranc` | Chess | 1 | `_g3.js` `_table.js` `_coach.js` `_net.js` `_online.js` |  |
| `sisalti` | Under the Fog | 22 | `_guide.js` |  |
| `skymarble` | Sky Marble | 2 | `_g3.js` `_guide.js` | içerik az, zorluk seçimi yok, ilerleme kaydı yok |
| `sogutlu` | Söğütlü | 26 | `_pics.js` `_guide.js` |  |
| `sonperde` | Son Perde | 33 | `_pics.js` `_guide.js` |  |
| `tabya` | Redoubt | 28 | `_guide.js` |  |
| `tapu` | Tapu | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` | zorluk seçimi yok |
| `tavla` | Tavla | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` | zorluk seçimi yok |
| `tepsi` | Steady Tray | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` | zorluk seçimi yok |
| `tidelands` | Tidelands | 2 | `_guide.js` | içerik az |
| `tombala` | Tombala | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` | zorluk seçimi yok |
| `understone` | Under the Stone | 5 | `_plus.js` `_guide.js` |  |
| `yasak` | Hush Word | 2 | `_net.js` `_online.js` `_guide.js` |  |
| `yedikat` | Seven Deep | 36 | `_guide.js` |  |
| `yirmibir` | Twenty-One | 2 | `_g3.js` `_table.js` `_net.js` `_online.js` `_guide.js` | zorluk seçimi yok |
| `yumurcak` | Imp Hunt | 2 | `_pics.js` `_g3.js` `_guide.js` | kayıt dışa aktarma yok, çevrimiçi savaş yok |
| `yuzyil` | A Century Apart | 14 | `_net.js` | bölümler ekleniyor |
