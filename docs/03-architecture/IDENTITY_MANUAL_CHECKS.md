# Identity manuel kontroller

Bu belge Faz 1.1 için operasyon adımıdır. Ürün kararı değildir. Adımlar bu ortamda Google istemci kimliği ve bağlı Android cihaz olmadığı için çalıştırılmadı.

## Veritabanı hedefi

`apps/api/.env` yoktur. `arifunal-pg`, `rotawide-pg-fwd` ve `gezgin-postgres` yonababy veritabanı değildir. Onlara migration uygulanmaz.

İzole deneme konteyneri:

```bash
docker run -d --name yonababy-pg-test \
  -e POSTGRES_USER=yonababy \
  -e POSTGRES_PASSWORD=yonababy \
  -e POSTGRES_DB=yonababy \
  -p 55432:5432 postgres:16-alpine
```

Boş olmayan bir veritabanında önce `pg_dump` alınır. Migration dosyalarında geri alan SQL yoktur. Geri dönüş, bu yedeğin geri yüklenmesidir.

## Google kurulumu

Backend `GOOGLE_CLIENT_IDS` virgülle ayrılmış audience listesidir. Örnek ad `apps/api/.env.example` içindedir. Boşsa `POST /api/v1/auth/google` `503 identity_not_configured` döner. Bu boş yapılandırma otomatik testte doğrulanır. Canlı Google hesabıyla giriş bu listede yoktur ve kimlik dosyası repoya konmaz.

Mobil adlar `apps/mobile/.env.example` içindedir:

- `EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID` ID token audience değeridir. Aynı değer API listesinde de durur.
- `EXPO_PUBLIC_GOOGLE_ANDROID_CLIENT_ID` Android’de web kimliğiyle birlikte gerekir.
- `EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID` iOS’ta web kimliğiyle birlikte gerekir. iOS’ta Google sunulursa mağaza kuralı Apple girişi gerektirebilir. Apple girişi onaylı değildir.

Android OAuth istemcisi:

1. Paket adı `com.yonababy.app` olur.
2. Hata ayıklama SHA-1 değeri, debug anahtar deposundan alınır:

```bash
keytool -list -v \
  -keystore ~/.android/debug.keystore \
  -alias androiddebugkey \
  -storepass android \
  -keypass android
```

3. Yayın SHA-1 değeri, yükleme anahtarının veya Play Console uygulama imza sertifikasının parmak izidir. Debug izi yayın istemcisinde çalışmaz.
4. Yönlendirme şeması `yonababy`dir.

Kimlikler boşken düğme yerine “Google girişi yapılandırılmadı. Sahte giriş yapılmaz.” yazılır.

Canlı giriş ancak kimlikler yazıldıktan sonra yapılır:

1. API listesine mobil istemcinin üreteceği audience değerlerinin hepsini yaz.
2. Uygulamayı yeniden başlat. “Google ile devam et” görünür.
3. Hesap seçimini iptal et. Oturum açılmaz.
4. Doğrulanmış yeni bir Google hesabıyla devam et. Hesap açılır. Aynı `sub` ile ikinci deneme aynı kullanıcıya girer.
5. Doğrulanmamış e-posta `google_email_unverified` olur.
6. Aynı e-posta ile parola hesabı varsa otomatik birleşme olmaz. Yanıt `google_account_not_linked` olur.

Durum: canlı giriş çalıştırılmadı.

## Android cihaz

`adb devices` boşsa aşağıdaki senaryolar çalıştırılmış sayılmaz. Her satırın durumu bu ortamda çalıştırılmadı. SecureStore web dışa aktarımında kullanılmaz. Anahtarlar `yonababy.accessToken` ve `yonababy.refreshToken`dir.

Ortak hazırlık: `EXPO_PUBLIC_API_URL` cihazın erişeceği API adresidir. `localhost` cihazdan API’ye gitmez.

1. Misafir devam. Karşılama ekranında misafir olarak devam et. Ana ekran açılır ve kullanıcı durumu `guest` olur.
2. E-posta ile kayıt. Kayıt ekranında geçerli e-posta ve en az 12 karakterli harf+rakam parola yaz. Hesap açılır. Misafir oturumu varsa aynı kullanıcı kimliği kalır.
3. E-posta ile giriş. Çıkıştan sonra aynı e-posta ve parola ile gir. Aynı kullanıcı açılır. Yanlış parola ile olmayan hesap aynı hatayı verir.
4. Uygulama yeniden açıldığında oturum. Uygulamayı kapatıp aç. Ana ekran, yeni giriş istemeden açılır.
5. Google ile giriş. Kimlikler doluysa yukarıdaki canlı Google adımlarını aynı cihazda tekrarla. Kimlikler boşsa düğme sahte başarı üretmez. Bu adım kimlik yokken geçilmiş sayılmaz.
6. Refresh token yenileme. Geçici olarak `AUTH_ACCESS_TOKEN_TTL_SECONDS` değerini kısalt, API’yi yeniden başlat ve süresi dolmuş access token ile korumalı ekranı aç. İstek yenilenir. Eski refresh ikinci kez `401` verir.
7. Çıkış. Çıkıştan sonra karşılama ekranı gelir. Eski access token `GET /api/v1/me` için `401` olur.
8. Hesap bağlama. Parola hesabı açıkken Google bağlama ekranına gir. Google e-postası hesap e-postasıyla aynı ve doğrulanmışsa bağlanır. Farklı e-posta `link_rejected` olur ve hesap birleşmez.
9. Hesap silme talebi oluşturma. Silme ekranında talep oluştur. Durum `pending` görünür. Kullanıcı satırı silinmez.
10. Silme talebini iptal etme. Durum `pending` iken “Talebi iptal et”e bas. Talep açık listeden düşer. `in_progress` sonrası bu düğme iptal edemez. Yönetici durumu değiştiren uç yoktur.
11. İnternet kesintisi ve yeniden bağlantı. Oturum açıkken ağı kapat ve uygulamayı yeniden aç. Kayıtlı token silinmez. Ekranda bağlantı hatası görünür. Ağı açıp uygulamayı yeniden başlatınca aynı oturum gelir. Ağ kapalıyken çıkış, sunucu oturumunu iptal edemeyebilir.
12. SecureStore. Native uygulamada tokenlar `yonababy.accessToken` ve `yonababy.refreshToken` anahtarlarındadır. Uygulama kapanınca bellekten değil bu depodan okunur. Web dışa aktarımında token kalıcı yazılmaz. Anahtar değerleri loga yazılmaz.
