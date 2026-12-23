# Pulse: performans, depolama ve eksik özellik raporu

23.12.2026. "Var / yok" bilgisi koddaki aramaya dayanır, cihazda denenmedi. Diğer uygulamaların bilgisi web aramasından (çoğu ikinci el kaynak).

## 1. Az önce bulunan arıza (düzeltildi, yeni APK gerekiyor)

Otomatik haftalık yedek, Pulse'un içindeki Linux/terminal programlarını ve klasör bağlantılarını da zip'e alıyordu; bitmeyince damga yazılmıyor, klavye her kapanışta bir yenisini sıraya sokuyordu (296 bekleyen iş, bir çekirdek sürekli dolu). Yeni hâli: tek iş, günde en çok bir deneme, bağlantılar izlenmez, programlar ve modeller dışarıda, en çok 500 MB, 2 GB'tan az boş yer varsa çalışmaz.

## 2. Zaten olanlar (yeniden yapılmayacak)

- Dosyalar: kopya bulucu, büyük dosyalar, boş klasörler, temizlik kuralları, önbellek temizleyici, depolama analizi, çöp kutusu, SMB / SFTP / FTP / WebDAV / Drive.
- Müzik: ReplayGain, sessizliği atlama, yumuşak geçiş, uyku zamanlayıcı, hız / perde.
- Video: kaldığı yerden devam, altyazı gecikmesi, pencere içinde pencere.
- YouTube (YTX): SponsorBlock, beğenmeme sayısı.
- Sistem: güç koruma modu, kasma raporu, arka plana geçince bellekten resim bırakma.

## 3. Eksikler ve öneriler (öncelik sırasıyla)

### Depolama koruması
1. **"Pulse ne kadar yer tutuyor" ekranı**: yedekler, resim önbelleği, Linux, indirilen modeller, çevrimdışı harita; her satırda boyut ve sil. Bugünkü sorunu kendin görürdün. Küçük iş, en yararlısı.
2. **Önbellek tavanı**: resim önbelleği her süreç için ayrı ve her biri 300 MB'a kadar büyüyebiliyor. Ortak tavan ve boş yer azalınca kırpma.
3. **Depo doluyor uyarısı**: boş yer eşiğin altına inince bildirim, o hafta en çok büyüyen klasörlerle.
4. **Kalıntı bulucu**: kaldırılmış uygulamaların Android/media ve kök klasör artıkları ([SD Maid SE](https://sdmse.darken.eu/)'deki CorpseFinder).
5. **Kurulmuş APK'ları temizle**: zaten kurulu sürümün APK dosyaları.
6. **Benzer fotoğraf bulucu** (birebir olmayan kopyalar).

### Performans, 1–2 GB RAM
Android'in [Go edition](https://developer.android.com/guide/topics/androidgo/optimize) ve [bellek](https://developer.android.com/guide/topics/androidgo/optimize-memory) rehberleri: arka plana geçince önbelleği bırak, küçük resimleri RGB_565 çöz, ağır işleri aynı anda başlatma.
1. **Hafif mod (tek anahtar)**: RAM azsa bulanıklık, animasyon, canlı duvar kağıdı, uydular ve ses görselleştirici kapanır. Şu an kontrol birkaç özellikte dağınık.
2. **Tek ağır iş sırası**: yedek, fotoğraf tarama, kapak onarma, sözlük kurma aynı anda çalışmasın; şarjda ve ekran kapalıyken çalışsın.
3. **Süreç bekçisi**: bir Pulse süreci uzun süre yüksek işlemci yerse bildir ve kasma raporunu kendiliğinden hazırla.
4. **Boşta süreç kapatma**: kullanılmayan ek uygulama süreçleri.

Not: 1 GB RAM'li telefonda tüm özelliklerin birlikte akıcı çalışacağını söyleyemem; o sınıf için ayrı küçük paket (fossLite) daha gerçekçi.

### Müzik
[Musicolet ve Poweramp](https://www.androidauthority.com/best-music-players-android-208990/) ile karşılaştırınca: birden çok kayıtlı sıra, çıkışa göre ayrı ekolayzer (kulaklık / hoparlör), A-B tekrarı.

### Video
[mpv-android](https://f-droid.org/repository/browse/?fdid=is.xyz.mpv) ve [VLC](https://gadgets.beebom.com/guides/best-android-video-players) tarafında: A-B tekrarı, kare kare ilerleme, altyazı görünüm ayarlarının zenginliği (hangilerinin eksik olduğu cihazda tek tek bakılmalı).

### YouTube istemcisi
[LibreTube](https://f-droid.org/packages/com.github.libretube/) ve [PipePipe](https://f-droid.org/packages/InfinityLoop1309.NewPipeEnhanced/): DeArrow (tıklama tuzağı olmayan başlık ve kapak), abonelik grupları. İkisi de yok, ikisi de küçük iş.

### Dosya yöneticisi
[Solid Explorer / MiXplorer](https://sourceforge.net/software/file-managers/android): şifreli kasa (Dosyalar içinde doğrulanmadı), arşiv biçimi desteği zaten var.

## 4. Önerdiğim sıra

1. Pulse yer kullanımı ekranı ve önbellek tavanı
2. Hafif mod ve tek ağır iş sırası
3. Depo uyarısı, kalıntı ve APK temizliği
4. DeArrow, abonelik grupları, A-B tekrarı, çıkışa göre ekolayzer
