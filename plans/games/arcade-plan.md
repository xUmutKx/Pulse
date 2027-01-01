# Arcade oyunlarını derinleştirme: durum ve plan (2027-01-01 04:36)

Repo: https://github.com/xUmutKx/Pulse, oyunlar `extras/src/arcade/<id>/`. Hepsi main'de; yarım, gönderilmemiş iş yok.

## Biten 4 oyun
| Oyun | Commit | Eklenen |
|---|---|---|
| reddome | a957d9314 | 6 iniş yeri + serbest, 20 bina, 18 araştırma, keşif gezileri, 20 olay, 20 hedef |
| deeplantern | 5ddaabc66 | 4 su, 20 lamba ve hikâye, işler, fotoğraflar, 7 yeni canlı, 18 hedef |
| hollowkeep | d17c7a5c3 | 15 kat, 5 büyük düşman, 5 silah, 4 büyü, 25 eşya, kamp, 19 hedef |
| understone | b344964e3, 14f7b4b72 | 4 bahçe / 24 bölüm + uzun yaz, 7 hayvan, kuş, karınca aslanı, ikinci kapı, 4 yeni oda, 5 kraliçe, yıldız, 16 hedef |

Dördünde de: üç zorluk, hedef listesi, kaydı yazı olarak taşıma (`_plus.js`), TR/EN, eski kayıtlar açılıyor.

## Denenen ve denenmeyen
- Ekransız tarayıcıda dik ve yatay ekran görüntüsü + botla oynatma yapıldı, sayfa hatası yok.
- understone: 24 bölümün hepsi botla denendi; 3 "Kızıl yuva" (eski bölüm, ayarı değişmedi; bot üç denemenin birinde kazandı) zor; 12 "Hasat" dışında hepsi en az bir kez kazanıldı (bot yavruyu durdurmadığı için 420 besine ulaşmadı; bir insanla bak, gerekirse `need` düşür).
- Gerçek telefonda ve Pulse uygulamasının içinde HİÇBİRİ denenmedi. Son itişin GitHub Actions sonucu beklenmedi.

## Sıradakiler (bu sırayla, biri bitmeden öbürüne geçme)
Tablodaki eksik `_GELISTIRME.md` "Bilinen eksik" sütunundan; fikirler öneridir, önce oyunu oyna ve oku.
1. tidelands: içerik az. Yeni kıyılar/adalar, farklı hedefler, hava ve olaylar.
2. gridkeeper: içerik az. Bölüm dizisi, yeni santral türleri, arıza ve mevsim olayları.
3. dustrally: içerik az, zorluk ve ilerleme kaydı yok. Kupa dizisi, yeni pistler, araçlar, rakipler.
4. emberpass: aynı eksikler. Yeni geçitler, yükseltmeler, hedefler.
5. skymarble: aynı eksikler. Yeni dünyalar ve engeller, bilyeler, yıldız.
6. bughunt: içerik az, zorluk yok. Yeni geceler, böcekler, aletler.
7. hookline: içerik az. Yeni sular, balıklar, takımlar, defter.
8. dusk: içerik az. Yeni yerler, sürü davranışları, görevler.
9. kurbaga: içerik az. Çevrimiçi masa oyunu (`_table`, `_net`); kural değişirse WIRE'ı artır.
10. VoxelCraft (`extras/src/voxelcraft`): CLAUDE.md'deki paket kuralı: `python3 -I scripts/voxelpack.py`, boyut + SHA-256 `HdWalls.fallback` (InlinePack.kt) içindeki "voxelcraft" kaydına, sürümü artır. Paketinde Minecraft'ın kendi dosyaları var, siteye KONMAZ.
11. Klasörde hâlâ ince kalan diğer oyunlar. `incehava` ve yeni yarış/bisiklet oyunlarına dokunma.

## Yöntem
- Oyuna ayrı veri dosyası (`<id>/xxx.js`) + index.html düzenlemeleri + `guide.js`'e "later" ipuçları. Örnek: understone/gardens.js, beasts.js.
- Başlıkta ana betikten önce `<script src="../_plus.js"></script>`; `Plus.setup({id,aims,look,loaded(){...kaydı durdur}})`, `Plus.lvs()`, `Plus.btn()`, `Plus.hit/add/most`, `Plus.level` (0 sakin, 1 normal, 2 zor).
- Diğer ortak `_` dosyalarını değiştirme; kayıt kimliklerini değiştirme; emoji yok; internetten dosya yok; toDataURL/getImageData yok.
- Commit: `xUmutKx <xUmutKx@users.noreply.github.com>`, ek imza satırı yok; biten iş doğrudan main'e. main'e itiş siteyi ve oyun paketini kendisi günceller. Sürüm yalnızca kullanıcı isterse.
- Oyun bitince `_GELISTIRME.md` satırını güncelle (`row.py`).
- Test araçları: `(only in the chat's own folder, not in the repo) tools/` (srv.mjs 8765'te sunucu, lib.mjs sayfa açar, bot.mjs understone botu, push.sh gönderir). Tarayıcı: npm `playwright-core` + `@sparticuz/chromium`.
- Ekran görüntüleri: `(chat folder)/screenshots/pulse/`.
