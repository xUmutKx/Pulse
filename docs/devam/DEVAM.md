# Pulse: kalan işler (2.8.32)

Yeni oturum buradan devam eder. Dal: `ccr-bb265349-4k1qwr`, taslak PR #242. Kurallar `CLAUDE.md` içinde. Derleme/sürüm yalnızca kullanıcı "derle" deyince.
Bu klasör (`docs/devam/`) geçicidir: işler bitince sil.

## Bitti, bu dalda (hiçbiri telefonda denenmedi)
- Şarkı sözü: yanlış eşleşme düzeltildi, son çare olarak Musixmatch sayfası. Derleme kontrolü geçti.
- Files: APK'ya dokununca doğrudan kurulum. Derleme kontrolü geçti.
- Şifreler: üst yazı kalktı, anahtar geldi; site + uygulama kaydı birleşiyor; site simgeleri. CTS çarpısı Güvenli Klasör'e dönüyor. Derleme kontrolü geçti (28113583b).
- Oyun: gerçek hava/gökyüzü, canlı uçaklar, zemin, ışık (`StreetSky.kt`, `StreetPlanes.kt`). Tam derleme kontrolü YAPILMADI.
- Harita: radar perdesi, Street View üç yoldan deneme, otobüsler yol boyunca, yol seçenekleri pencere yerine sayfada (`MapVehicles.kt`). Tam derleme kontrolü YAPILMADI, kod gözden geçirilmedi.

## 1. Şifre / passkey / klavye (araştırıldı, kod yazılmadı)
1. Sayı klavyesinde kelime önerisi olmasın. Bak: `PulseKeyboardService.updateSuggestions` (~4476), `KeyboardView.kt:443` (`st.slots`). Kod, pano ve şifre önerileri kalabilir, yalnız kelimeler kalksın.
2. Passkey oluşturulmuyor. Kullanıcıda servis AÇIK, passkey sayısı 0. En olası neden (kanıtlanmadı): `PasskeyActivity.onCreate` içinde `askSystemLock` pencere öne gelmeden soruluyor, Android iptal ediyor, `lock()` bunu sessizce `cancel()` sayıyor.
   Düzeltme: `Authenticator.kt:221 askSystemLock` içinde, ctx bir Activity ise pencere odağını bekle, sonra sor; ilk ~400 ms içinde iptal gelirse bir kez daha sor. Aynı yol `AutofillAuthActivity` ve `KbUnlockActivity` için de geçerli. Hata nedeni ekranda görünsün, sessiz bitmesin.
   Samsung Pass varsayılansa Pulse "diğer seçenekler" altında kalabilir; Pulse'u varsayılan yapma yolu eklenebilir.
3. Şifreler sayfasında görünür bir "Passkeys" bölümü: liste, ayrıntı, silme, ekleme. Passkey'i yalnız site oluşturabilir; "ekle" sitenin passkey sayfasını açar. `VaultScreen.kt` (KINDS, çipler, `VaultParts.kt` ProviderRows).
4. Bitwarden dosyasındaki passkey'ler (`login.fido2Credentials`) içe alınmıyor; `Vault.kt importBitwarden` içine eklenebilir (keyValue PKCS8, rpId, userHandle, credentialId GUID ya da "b64.").
5. Öneri penceresindeki Pulse ikonu çizgi (outline) olsun, material çizgi tarzı, renkli/emoji değil: `PasskeyService.icon()` (şimdi `tcmini_ic_code`), `KbVault.VaultChipView` (`PIcon` "key"/"lock"). Örnek çizgi: `ic_notif_pulse.xml`.
6. Daha çok şifre/hesap göster: `PulseAutofillService` take(8), `PasskeyService` take(8), `KbVault` take(4), `loginSuggestions` take(6), klavyede `setMaxSuggestionCount(4)`.

## 2. Harita ve müzik (ajan yarıda durdu)
- Şehir Hatları vapurları haritada.
- Toplu taşıma için adım adım yol tarifi.
- Müzik çalar klavye açıkken sıkışıyor.
- Street View'un gerçekten açıldığını telefonda doğrula.

## 3. Oyun: dünya (`oyun-dunya.patch`, 1 commit, birleştirilmedi, gözden geçirilmedi)
Gerçek arazi, tarlalar, koruluk, tepeler, arsalar ve yeni nesneler. Kalan: çeşitliliği tamamlamak, Değirmenaltı, uzaktan birden belirme (pop) olmaması, görüş mesafesi ayar satırı.
- `StreetSet.far` zaten var (metre, 150-1500, varsayılan 700, `sg_far`): satır buna yazsın, ikinci alan açma.
- Zemin kimlikleri hazır: FIELD 80, SOIL 81, BEACH 82, GRAVEL 83, MARK 84, TRAIL 85, CROP 88. Ufuktaki tepeler `StreetSky` içinde var, ikincisini ekleme.

## 4. Oyun: araçlar (`oyun-araclar.patch`, 2 commit, birleştirilmedi, gözden geçirilmedi)
Yeni araç gövdeleri, cam, iç mekan; şeritli trafik, ışık, yaya geçidi, durak. İkinci commit yarım: çizime bağlanıyordu. Kalan: otobüse binip gitmek, araçların yönü, iç mekan.
- Çakışma `StreetShader.kt` ve `StreetShapes.kt` içinde: bu daldaki k==20/86 boya kolunu ve kar satırını koru; ajanın vertex parçalarını, `uBoard` ve 70-79 kollarını ekle; `sky(vec3(..))+uLow` sisini `air(vec3(-V.xy,0.0))` yap.
- Cam 70 ile 87 tek geçişte çizilsin (`StreetPlay` `buf()`/`above()`). `skyNow`/`skyPower` yok, `g.air` kullan.

Yamalar: `git am --3way docs/devam/oyun-dunya.patch` (temel 44e7d6757). İki yama birbiriyle de çakışabilir. `render/`: oyunu masaüstünde çizen betikler; yollar eski geçici klasörü gösteriyor, `json` ve `kotlin-stdlib` jar'ları, android.jar ve OSM örneği yeniden indirilmeli.

## 5. Sonunda
Derleme kontrolü (iş akışı 420229085), ardından `.github/notes/2.8.32.md`, `Welcome.kt` WHATS_NEW (İngilizce + Türkçe) ve sürüm 1008 / 2.8.32. Eski sürüm notu varsayılanı 1007 / 2.8.31. Sonra "derle" beklenir.

Çizim betikleri (`render/`) yenilendi: `ck.sh` derler, `run.sh Kit` modelleri, `run.sh Town ad enlem boylam` kasabayı döker, `go ad görünüm@ışık …` resmi çizer (`views.json`; `@"low":1` hafif yol, `@"old":1` eski oyun). Yollar hâlâ geçici klasörü gösteriyor.
