# Pulse: devam metni (28 Aralık 2026)

Yeni bir oturumda aşağıdaki "Başlangıç promptu"nu, ardından yapılacak oyunun ya da işin kendi promptunu yapıştır.
Her prompt tek başına yeter. Bir oturumda bir ya da iki oyun yaptır; böylece token yetmeden yarım kalmaz.

## Durum (28 Aralık 2026, akşam)
- Çalışma dalı artık `ccr-08391553-4zk6u9` (öncekinin üstünde). `main` hâlâ 2.8.50. 2.8.51 APK'sı derlenmedi, hiçbir şey telefonda denenmedi.
- Kotlin kontrolü `68668f8f0` için geçti; ondan sonra yalnızca web oyunları değişti. En sonda bir kontrol daha yapılacak.
- Sahibinin isteği: farklı oyunlara farklı ajan, hepsi bitince `main`e push. Ajanların ortak kuralları: `docs/devam/OYUN_KURALLARI.md`.
- Token azaldığı için ajanlar yarıda durduruldu. Aşağıdakilerin hiçbiri oyun listesinde değil, paketler de yeniden kurulmadı; uygulama eskisi gibi çalışır.

### İksirhane (`extras/src/arcade/iksir/`): 2B oynanıyor
Bitti: laboratuvar, harita, otların parçalanması, boş raflara iksir dizme, etiket ve fiyat, kayan dolaplar, kasa defteri, pazarlık, 24 tip insan ve replikler,
sekiz komşunun hikâyesi, kasaba (tezgâhlar, pano, çalı toplama), bahçe, kristal mağara, mevsim ve hava, simya makinesi, yatak odası, uyuma.
İlk günün akışı (öğüt, kaynat, şişele, sat, pazarlık, uyu) dik ve yatay ekranda otomatik denendi.
Kalan:
1. **3B görünüm.** 3D düğmesi şimdilik bir şey yapmıyor. Plan: `d3.html` (iframe, `_g3.js` + `_fig.js`) sahneyi çizer, `d3.js` onu yönetir. Kamera düz bakar, ufuk `cam.sy` ile kayar
   (`_g3.js` içine eklendi, denenmedi). 2B yerleşimdeki noktalar 3B yere ışınla çevrilir; böylece dokunma mantığı aynı kalır. Eşya, ot, insan ve makine 3B model olacak, otlar gerçek parçalara ayrılacak.
   İnsan, `People.make` tohumundan kurulacak. Sonra `pot3.html` silinecek.
2. Küçükler: açılan sayfanın üstünde kalan bildirim gizlensin; pazarlıktaki "akçe" yazısı koyu zeminde okunmuyor; İksirhane 5. ve 6. bölümde üç yıldızlı ve üç etkili iksir hedefi elle denensin.
3. `scripts/arcadepack.py` ortak dosyaları yalnızca `index.html` içine koyuyor, `d3.html` için de yapmalı. Yeni kapak, paket, `InlinePack.kt` boyut/SHA/sürüm, sürüm notu ve `WHATS_NEW`.
Deneme araçları: `scripts/iksir/` (`tour.js` ilk günü oynar, `ses.js` ekran görüntüsü alır, `iks_play.js` 140 günü hesaplar, `iks_reach.js` etkilere ulaşılıyor mu bakar). İçlerindeki yolları kendi oturumuna göre düzelt.

### Yarım kalan oyunlar (parçalar yazıldı, birleştirilmedi, ekranda görülmedi)
| Oyun | Klasör | Var | Yok |
|---|---|---|---|
| Köz Tacı | `koztac` | kurallar, tahtalar, 3B motor, arazi, minyatürler | hikâye, harita, arayüz, `index.html` |
| Katmer | `katmer` | eski oyun çalışıyor; yeni kurallar, tılsımlar, çizimler ayrı dosyada | yenilerin `index.html` ile bağlanması |
| Mum Payı | `mumpayi` | kartlar, düello, çizimler, yüzler, 3B | oda, arayüz, ses, `index.html` |
| Kovan Altı | `kovanalti` | veri, fizik | çizim, bölümler, arayüz, `index.html` |
| Söğütlü | `sogutlu` | yazı tipi, zemin, evler, insanlar, eşyalar, veri | oyun döngüsü, arayüz, `index.html` |
| Erlik'in Kapısı | `erlik` | veri, 3B motor, modeller, iskelet, dünya | dövüş, bölümler, arayüz, `index.html` |
| Lüfer | `lufer` | çekirdek, balıklar, hikâye, ses, çizim, 3B | dalış ve meyhane ekranları, `index.html` |
| Kara Koç | `karakoc` | veri, çizimler, ses, iskelet, stil, arayüzün başı | oyunun kendisi; `index.html` daha boş |

Sonraki tur: A3 yaratıklar, B5, B6, B9 ile B14 arası, B16, B10 (promptlar aşağıda).
A4'ten kalan: `WHATS_NEW` içinde Punk Store satırı, son Kotlin kontrolü, deneme derlemesi.
Yeni oyun fikirleri: **Kırk Kilit** (Hıdrellez gecesi köy köy kapı açılan bilmece), **Halay Başı** (ritimle büyüyen halay, yerel oyunlar), **Yel Ana** (küçük Anadolu tanrılarıyla köy koruma),
**Nazar** (kötü bakışları cam boncukla geri yansıtma), **Kervankıran** (yıldızlara bakarak kervan yürütme).

---

## Başlangıç promptu (her oturumda önce bu)

```
Pulse reposunda (xUmutKx/Pulse) çalış. Önce CLAUDE.md, DEVAM.md ve YAPILACAKLAR.md dosyalarını oku.
2.8.51 main'e girdiyse güncel main'den devam et, girmediyse ccr-bb265349-4k1qwr dalından devam et.
Türkçe ve kısa cevap ver. Ben "derle" demeden derleme başlatma. İşi yarım bırakma; bitirdiğin her parçayı commit ve push et.
Commitlere Co-Authored-By ya da Generated with satırı koyma.
Oyunlar kendi adımız, çizimimiz, karakterlerimiz ve metnimizle olsun: örnek verdiğim oyunların havasını ve oynanış fikrini al,
adını, logosunu, karakterini, metnini, müziğini ve görselini kopyalama.
Her oyun İngilizce ve Türkçe (t(en,tr)), dik ve yatay ekranda çalışsın, kayıt tutsun, parmakla rahat oynansın, gereksiz açıklama yazısı olmasın.
Ağır oyunlarda orta seviye telefonda 60 kare hedefle; ekran durunca çizimi durdur.
Bitince yatay ve dik ekran görüntüsünü kendin kontrol et, sonra bana göster. Şimdi şu işi yap:
```

## Teknik bilgi (yapana)
- Web oyunları: `extras/src/arcade/<id>/index.html`. Ortak dosyalar `_g3.js` (3B motor), `_table.js` (masa, kartlar, kişiler), `_fig.js` (figürler).
- Yeni oyunu yazdır: `scripts/arcadepack.py` (TABLES), `extras/gamehub/HtmlGames.kt` (TABLES), `extras/maps/StreetArcadeUi.kt` (PLAYS ya da CARDS),
  rafta duracaksa `salon/index.html` (GAMES).
- Kapak: 600x420 `cover.jpg`. Kutu resmi üreticisi `scripts/boxart/` (art.js parçaları çizer, box.py keser, box.js kapağı kurar). Sonra `python3 scripts/salon_boxes.py`.
- Paket: `python3 -I scripts/arcadepack.py --tables`; çıkan boyut ve SHA-256 `InlinePack.kt` içindeki "tables" satırına yazılır.
- Büyük oyunlar için ayrı paket aç, `tables.zip` şişmesin. Her büyük oyun kendi indirilebilir paketi olsun, hedef 15 MB altı.
- VoxelCraft: `extras/src/voxelcraft/`; sonra `python3 -I scripts/voxelpack.py`, boyut, SHA ve sürüm `InlinePack.kt` içinde.
- Gotik misafirler: `scripts/street/render/src/guests.kt` → `salon/people.bin`.

---

# A. Elde kalan işler

## A1. Köz Tacı (Baldur's Gate / D&D havasında masa oyunu)
```
Köz Tacı oyununu bitir: extras/src/arcade/koztac. rules.js (d20, avantaj, yüzeyler, itme, 6 kahraman, 58 düşman, patron evreleri) ve boards.js (32 tahta) hazır.
Kart oyunu değil, tahta oyunu olacak.
1. Önce sıkışan tahtaları düzelt: tide, heist, kitchen, prison. Bütün tahtaları node ile yapay zekâya karşı üç zorlukta oynat; zorluğu biraz artır.
2. index.html: masanın üstünde 3B tahta; tabanlı minyatürler, tahtaya göre dekor (han, değirmen, bataklık, köprü, orman, kripta, kütüphane, dökümhane, ejder yuvası).
   Gerçekten yuvarlanan 3B d20, hasar sayıları, vurulma sarsıntısı, ateş, buz, yağ ve ağ yüzeyleri, itilince düşme, patronun nereye vuracağının önceden parlaması.
3. Bölgeler arası 3B dünya haritası, partinin piyonu, seçmeli yollar, kamp, dükkân, eşya, seviye atlama ve iki yetenekten birini seçme.
4. story.js: 2-3 saatlik hikâye, altı bölüm, her bölüm başka bir şey göstersin.
   Yedi ocak ateşi sönüyor. Naip Maren közleri toplayıp tacı yeniden dövecek ve ejder Karaköz'e hükmedecek. Gerçek: yedi köz, ejderin yumurtasının ateşi.
   Seçimler: Gorm bağışlanır mı, yaşlı kurtulur mu, cadı Yelda (Boran'ın ablası), Mırna'nın casus olduğunu itiraf etmesi.
   Sonlar: ejderle dövüş ya da ateşi geri verip taca karşı ejderle birlikte savaş.
5. Kahramanlar: Defne (kalkan), Kuzgun (bıçak), Lale (ateş), Selvi (şifa), Boran (balta), Mırna (yay). Partide en çok dört kişi.
6. Kapak, rafa kutu, kayıt, dik ve yatay ekran.
```

## A2. İksirhane büyütme (gönderdiğin yedi görüntüye göre)
```
extras/src/arcade/iksir oyununu büyük bir iksirci dükkânı oyununa çevir. İki görünüm olsun: şimdiki 3B ve ayrıca 2B "eski kitap gravürü".
2B görünüm: sararmış parşömen, kahverengi mürekkeple tarama çizgileri, soluk doğal renkler, sarmaşık desenli çerçeve, sağda sayfa sekmeli envanter. Hepsi kendi çizimimiz (SVG/canvas).
Odalar, yana kaydırılarak geçilir:
1. Laboratuvar: kazan, kepçe, körük, havan. Öğütme düzgün çalışsın; ne kadar ezersen etki o kadar güçlensin. Şarap, su, yağ, sirke gibi farklı tabanlar.
2. İksir haritası: parşömen harita, iksir şişesi ortada. Her ot kendi yolunu çizer, öğütmek yolu uzatır, su ortaya çeker, sıcaklık girdapları döndürür. Kayalara çarpınca iksir bozulur.
3. En az 50 etki (iyileşme, güç, uçma, görünmezlik, uyku, zehir, asit, ateş, buz, şans, aşk, gerçek, taş deri, yavaş düşme, gece görüşü ...). Bir şişede beş etkiye kadar birleşir; güçleri üç kademe.
4. Bahçe: tohum, sulama kabı, büyüme, mantar, kristal ve su altı bitkileri. En az 60 malzeme.
5. Dükkân: müşteri derdini anlatır, isteği doğrudan söylemez. Terazi ve pazarlık küçük oyunu, ün, iyi ve kötü yol.
6. Kötü istekler: biri zehir isterse neden istediğini sez, sat ya da satma. Satıcılar, muhafızlar ve dedikodu buna göre değişir.
7. Simya makinesi: imbik, fırın, borular. Tuzlar ve felsefe taşına giden uzun hedef.
8. Yatak odası ve inşa modu: raf, masa, kafatası, kristal, tablo, şişe koy; gün sonu uyuyarak kayıt.
9. Tarif defteri, şişe şekli, etiket, ikon ve renk seçimi. Tarif kaydedip tek dokunuşla yeniden yapma.
10. Gün, bölüm ve usta olma hedefleri; 6 saatlik ilerleme, sonra serbest dükkân.
```

## A3. Sokak ve Yumurcak Avı yaratıkları
```
Sokak oyunundaki yaratıkları (extras/maps/StreetImps.kt) ve Yumurcak Avı'nı güzelleştir: köşeli blok hissini kaldır, her ailenin silueti farklı olsun
(kanatlı, sürünen, zıplayan, yüzen, dört ayaklı). Baldur's Gate / D&D canavar kitabı havasında nadirleri ekle. Bazı marketlerde tasma, yem ve yumurta satılsın.
İlk yaratığı bir satıcı tanıtsın; açıklama yazısı değil, küçük bir sahne olsun.
```

## A4. 2.8.51 kapanışı
```
2.8.51'i kapat: notları (.github/notes/2.8.51.md) ve WHATS_NEW'i son hâliyle karşılaştır, bir kez CI Kotlin kontrolü çalıştır, hataları düzelt,
çalışma dalından bir deneme derlemesi al. Main'e pushlamadan ve release açmadan önce bana sor.
```

---

# B. Yeni oyunlar (her biri ayrı prompt)

## B1. Çiftlik (Stardew Valley havasında): "Söğütlü"
```
Piksel çizim çiftlik oyunu yap: "Söğütlü". Görünüm: 16x16 sıcak piksel sanat, kalın olmayan koyu dış çizgi, mevsime göre değişen palet, akşam lambaları, yağmur ve kar.
- Tarla: çapala, ek, sula, hasat; dört mevsim, 28 günlük aylar, 40 ürün, gübre, sera.
- Hayvanlar, balık tutma küçük oyunu, 60 katlı maden, demirci, mutfak (50 yemek), zanaat.
- 20 köylü: günlük programı, sevdiği hediyeler, kalp sahneleri, evlilik. Bayramlar.
- Hikâye: dededen kalan değirmen ve kuruyan dere; dereyi köy birlikte geri getirir. Hedef 25 saat, sonra serbest.
- Kontrol: solda gezinme, sağda tek akıllı eylem düğmesi. Uyuyunca kayıt.
Kanvas 2D, kendi piksel çizimlerimizi koddan ya da atlas olarak üret.
```

## B2. Karanlık kart kulübesi (Inscryption havasında): "Mum Payı"
```
Karanlık kulübede birinci gözle oynanan kart oyunu yap: "Mum Payı". Görünüm: 3B loş ahşap oda, tek mum ışığı, film greni, düşük çözünürlüklü dokular, karşıda yalnız gözleri görünen ev sahibi.
Kartlar: yıpranmış kâğıt, tek renk mürekkep, hayvan ve Anadolu masalı çizimleri.
- Dört yollu tahta, kurban vererek kart oynama, terazide hasar, işaretlerin (30 mühür) birleşmesi, haritada patika.
- Masadan kalkıp odayı gezme: kasa, saat, dolap bilmeceleri; bazı kartlar konuşur ve ipucu verir.
- Üç perde, her perdede kurallar ve görünüm değişir (kulübe, eski bilgisayar, matbaa). Hikâyede bir dönüş var: kartlardan biri eski oyuncu.
- 8-10 saat, ölümden sonra kendi kartını yapma, bitince sonsuz mod. Kan ve vahşet gösterme, ürperti ışık ve sesle olsun.
```

## B3. Yeraltından kaçış (Hades havasında): "Erlik'in Kapısı"
```
İzometrik hızlı dövüş oyunu yap: "Erlik'in Kapısı". Görünüm: el çizimi hissi, kalın siyah gölgeler, keskin ışık kenarları, bölgeye göre doygun iki renk (kızıl, zümrüt, altın).
- Türk mitolojisi: yeraltı beyi Erlik'in kızı yukarı kaçıyor. Ülgen, Umay, Kayra, Ayzıt lütuf verir; hepsi kendi yorumumuz.
- Altı silah, atılma, özel vuruş, büyü; 120 lütuf ve birleşimleri. Oda ödülünü kapıda görüp seçme.
- Dört bölge, dört patron, her kaçışta yeni konuşmalar. Ölünce eve dönüş: ev halkı, yükseltme aynası, odayı döşeme.
- Hikâye 10 başarılı kaçışa yayılır, 300'den çok kısa konuşma. 60 kare, dokunma ve gamepad.
```

## B4. Dalgıç lokantası (Dave the Diver havasında): "Lüfer"
```
Gündüz dalış, gece lokanta oyunu yap: "Lüfer". Görünüm: önde canlı piksel karakterler, arkada yumuşak ışıklı 3B deniz, gün ışığı huzmeleri, kabarcık, derinleştikçe koyulaşan mavi.
- Gündüz: Boğaz'dan başlayan, her dalışta değişen derinlik; zıpkın, ağ, oksijen, taşıma sınırı, 100 balık, batıklar, dev yaratık karşılaşmaları.
- Gece: meyhane; masalara servis, çay ve şerbet doldurma, menü seçimi, garson ve aşçı tutma, lokantayı döşeme.
- Yan işler: balık çiftliği, bahçe, fotoğraf görevleri. Kahraman: emekli kaptan Halil ve sabırsız ortağı Nur.
- Hikâye: denizin altındaki kayıp çan şehri. Yedi bölüm, 15 saat.
```

## B5. Kazı ve inşa (Terraria havasında): "Damar"
```
Yandan görünen kazma, inşa ve dövüş dünyası yap: "Damar". Görünüm: 16 piksel bloklar, katmanlı uzak arka plan, blok başına yumuşak ışık yayılımı, mağarada meşale parıltısı.
- Rastgele dünya: orman, çöl, kar, mantar mağarası, bozkır, gökadalar, yeraltı gölü, lav katı. Üç dünya boyutu.
- 300 eşya, 60 düşman, 10 patron; ilk büyük patrondan sonra dünya zorlaşır.
- Kanca, kanat, binek, sandık, tuzak ve kablo. Ev yapınca gelen 12 köylü.
- Dokunarak kazmada akıllı imleç. Dünya parça parça kaydedilir ve arka planda üretilir.
```

## B6. Soğukta hayatta kalma (The Long Dark havasında): "Ayaz"
```
Sessiz bir kış hayatta kalma oyunu yap: "Ayaz". Atmosfer her şeydir. Görünüm: 3B, suluboya gibi düz renkli gölgeler, az doku, uzun mavi gölgeler, kar tozu, nefes buharı, kuzey ışığı.
- Sıcaklık, açlık, susuzluk, yorgunluk; rüzgâr yönü, ıslak giysi, buz kırılması, ateş yakma, tipi.
- Kaçkar köyleri: terk edilmiş evler, orman kulübesi, teleferik, maden. Kurt ve ayı; çatışmadan kaçınma her zaman mümkün.
- Müzik çok az, rüzgâr ve ayak sesi önde. Ekranda yazı yok denecek kadar az, küçük simgeler.
- Hikâye: elektriğin gittiği gece kaybolan kardeşi arama. Beş bölüm ve serbest hayatta kalma.
```

## B7. Sürü ve tapınak (Cult of the Lamb havasında): "Kara Koç"
```
Şirin ama tekinsiz bir oyun yap: "Kara Koç". Görünüm: kâğıt kesme düz karakterler, 3B sahnede dikilen dekorlar, kalın dış çizgi, mor, kırmızı ve kemik rengi.
- Gündüz obayı yönet: yemek, uyku, temizlik, inanç, törenler, kurallar, isimli sadık hayvanlar.
- Kısa zindan akınları: silah ve lanet kartları, dört bölge, dört eski ruh.
- Kararların sonucu: şefkatli ya da korkuyla yöneten önder. 10 saat, iki son.
```
Not: mesajda bu ad çok karışık yazılmıştı, Cult of the Lamb diye okudum. Başka oyunsa söyle.

## B8. Böcek krallığı (Hollow Knight havasında): "Kovan Altı"
```
El çizimi görünen 2B keşif ve dövüş oyunu yap: "Kovan Altı". Görünüm: siluet ön planlar, sisli mavi gri katmanlar, tek vurgulu ışık, ince çizgili küçük böcekler, yağan toz.
- Birbirine bağlı 9 bölge, haritayı haritacıdan alma, bankta kayıt, çift zıplama, duvara tutunma, atılma, yerden geçme.
- İğne kılıç, ruh toplayıp iyileşme ya da büyü, 30 tılsım ve yuva sınırı, 15 patron, düşünce gölgeni geri alma.
- Hikâye sözle değil mekânla anlatılır: arıların unuttuğu eski kraliçe. Üç son, 15 saat.
- Dokunma kontrolü çok hassas olsun: 50 ms giriş tamponu, kenar toleransı.
```

## B9. Jöle çiftliği (Slime Rancher havasında): "Pıtırcık Yaylası"
```
Birinci gözle neşeli bir çiftlik yap: "Pıtırcık Yaylası". Görünüm: parlak pastel 3B, yarı saydam esneyen jöleler, yuvarlak kayalar, gün batımı gökleri, yıldızlı gece.
- Çekip fırlatan alet, 20 jöle türü, melezler, sevdikleri yem, topladıkları taşlar ve değişen borsa.
- Ağıl, kümes, bahçe, gölet, otomatik besleyici. Yanlış karışımda huysuz jöleler.
- Beş bölge, gizli kapılar, eski yayla sahibinin mektupları. Şiddet yok. 12 saat.
Fizik hafif olsun, orta telefonda aynı anda 60 jöle.
```

## B10. Yıkılabilir soygun (Teardown havasında): "Moloz"
```
Her şeyi kırılabilen voxel dünyada soygun bulmacası yap: "Moloz". Görünüm: küçük küpler, yumuşak gölge ve yansıma, toz, ıslak zemin.
- Önce sınırsız hazırlık: duvar delme, araçla yol açma, kalas dizme. Sonra ilk hedef alınınca 60 saniyede hepsini toplayıp kaçma.
- Balyoz, boya, kaynak, ip, vinç, araçlar, yangın ve duman. 8 harita, 30 görev.
- Hikâye: iflas eden yıkım firması ve birbirine düşman müşteriler, e-postalarla anlatılır.
WebGL2 ile parça parça voxel; önce tek haritayla hız denemesi yap, sonra büyüt.
```
Not: mesajdaki ad okunmuyordu, Teardown diye okudum.

## B11. Deniz altı gezegeni (Subnautica havasında): "Derin Mavi"
```
Yabancı bir okyanusta hayatta kalma oyunu yap: "Derin Mavi". Görünüm: 3B, ışık huzmeleri, ışıldayan bitkiler, derinliğe göre renk ve sis, uzaktaki büyük siluetler.
- Oksijen, su, yemek; tarayıp tarif öğrenme, modül modül deniz üssü, küçük denizaltı, sonra büyük denizaltı.
- 10 bölge, 0-1200 metre. 50 canlı; çoğu zararsız, birkaçından kaçmak gerekir. Gerilim sesle verilir.
- Hikâye: düşen gemi, telsiz mesajları, gezegenin hastalığı ve eski bir uygarlık. 15 saat, tek güçlü son.
```

## B12. Hastane (Two Point Hospital havasında): "Şifa Bizde"
```
Komik hastane yönetimi yap: "Şifa Bizde". Görünüm: izometrik 3B, yuvarlak hatlı kil gibi karakterler, sıcak renkler, abartılı animasyon.
- Oda çiz, eşya koy, doktor, hemşire, görevli tut; kuyruk, moral, temizlik, para.
- 40 uydurma komik hastalık ve makineleri (kafası ampul olan, müziğe dönüşen ...). 12 hastane, yıldız hedefleri, salgın ve ziyaretçi olayları.
- Hoparlör duyuruları ve radyo metinleri yazıyla.
```

## B13. Kampüs (Two Point Campus havasında): "Yurt ve Kürsü"
```
B12'nin motorunu kullanarak kampüs yönetimi yap: "Yurt ve Kürsü". Öğrenciler isimli; ders, arkadaşlık, aşk, kulüp ve şenlik ister.
15 garip bölüm (robotik, şövalyelik, aşçılık, casusluk, büyücülük ...), yurt, kütüphane, bahçe düzeni, yıl döngüsü, 10 kampüs.
```

## B14. Müze (Two Point Museum havasında): "Vitrin"
```
Aynı motorla müze yönetimi yap: "Vitrin". Keşif ekibi gönder, parça getir (fosil, hayaletli eşya, uzay taşı, batık), sergi düzenle, süsle, bilgi panosu koy.
Ziyaretçi coşkusu, bağış kutusu, tur rehberi, hırsızlar, restorasyon küçük oyunu. 8 müze, 120 parça.
B12, B13 ve B14 tek pakette ortak motorla dursun.
```

## B15. Katmer'i büyütme (Balatro havasında olan kendi oyunumuz)
```
extras/src/arcade/katmer var, yeniden yazma; büyüt. 26 uğuru 120'ye çıkar, 15 deste, 8 zorluk basamağı, gezegen yerine "yemek" kartlarıyla el yükseltme, kart baskıları
(yaldız, cam, taş), günün eli, koleksiyon defteri. Görünüm: hafif bombeli ekran, dönen boya fonu, sallanan kartlar, büyüyen sayaç ve alev. Kumar parası ve gerçek para yok.
```

## B16. Taverna kavgası (Paint the Town Red havasında): "Panayır Kavgası"
```
Birinci gözle fizikli kavga oyunu yap: "Panayır Kavgası". Görünüm: iri voxel karakterler. Kan yok: vurulunca renkli boya ve konfeti sıçrar, parçalar oyuncak gibi dağılıp sersemler.
- Sandalye, tepsi, balon, tava; masa ve raf devirme. Meyhane, disko, korsan gemisi, panayır, uzay istasyonu.
- 40 kişiye kadar kalabalık, birbirine de girişir. Kısa hikâye modu: 5 kat, her katta başka bir kavga ustası ve yetenekler.
```

---

# C. Sıra önerisi
1. A4 (2.8.51'i çıkar), 2. A2 İksirhane, 3. A1 Köz Tacı, 4. A3 yaratıklar.
5. Sonra hafif olanlar: B15, B2, B8. 6. Orta: B1, B3, B4, B7. 7. Ağır 3B: B9, B6, B11, B12-B14, B5, B16, B10.

# D. Her oyun için bitti sayılma listesi
- [ ] Baştan sona oynanabiliyor; otomatik deneme sıkışmadan bitiriyor
- [ ] Hikâye metinleri iki dilde tam
- [ ] Kayıt, devam ve yeni oyun çalışıyor
- [ ] Dik, yatay ve tablet ekranı görüldü
- [ ] Ses kapatılabiliyor, geri tuşu duraklatıyor
- [ ] Orta telefonda takılmıyor, ısıtmıyor
- [ ] Kapak, raf, liste ve sokak oyunu kayıtları yapıldı
- [ ] Paket boyutu ve SHA yazıldı
- [ ] Notlar, WHATS_NEW ve YAPILACAKLAR güncellendi

# E. Senin kararını bekleyenler
- main'e push ve 2.8.51 yayını.
- Yapılmış ama açık duran GitHub issue'larını kapatma.
- thearcadeshelf.com'dan gelen yaklaşık 80 oyunu çıkarma (lisansları dağıtmaya izin vermiyor).
