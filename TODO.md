# Yapılacak

## Haritalar
- yapılacak: İstanbul raylı sistem haritası (metro, Marmaray, tramvay, füniküler, metrobüs hatları ve istasyonları). Veri ve planlayıcı `maps-rail` dalında (MapRail.kt), haritaya bağlanmadı ve derlenmedi.
- yapılacak: Hatta dokununca durakları göster; durakta en fazla 3 hat, kalanı açılır liste.
- yapılacak: Çoklu aktarmalı toplu taşıma rotası (yürü, metrobüs, Marmaray, metro, otobüs aktarmalı; RAPTOR tarzı algoritma). Önce Transitous, yoksa kendi planlayıcı.
- yapılacak: Kite (MatteoFX1/kite-maps) görünümü: AMOLED siyah sade harita ve beyaz (açık) görünüm.
- yapılacak: Harita stili seçicisini sadeleştir (Beyaz, Karanlık/AMOLED, Uydu, Google); Kite görünümü varsayılan.
- yapılacak: Bina kaynağı varsayılanı Kite'ın (OpenFreeMap) binaları, Pulse bina dokuları seçenek olarak kalsın.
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
