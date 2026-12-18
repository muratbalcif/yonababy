# API Sözleşmesi

API REST yaklaşımıyla ve `/api/v1` altında sürümlenir. OpenAPI ile endpoint şemaları, doğrulama, yetki, hata kodları, sayfalama, idempotency ve rate limit belgelenir.

## Çekirdek endpoint envanteri
| Metot | Endpoint | Amaç |
|---|---|---|
| POST | `/api/v1/auth/register` | E-posta/parola kaydı. İsteğe bağlı `displayName` ad ve soyadı birlikte tutar |
| POST | `/api/v1/auth/login` | E-posta/parola girişi |
| POST | `/api/v1/auth/google` | Google kimlik belirteciyle giriş. Eski doğrulama yolu durur |
| POST | `/api/v1/auth/firebase` | Firebase ID token. Kayıtlı UID oturum açar. Yeni hesap `displayName` ister. Ad yoksa `409 registration_required` ve kullanıcı açılmaz. Aynı e-posta başka kullanıcıdaysa `409 google_account_not_linked`; birleştirme yapılmaz |
| POST | `/api/v1/auth/link-firebase` | Oturum açıkken doğrulanmış Firebase UID’sini aynı e-postaya bağlar. Doğrulama yoksa veya e-posta farklıysa `409 link_rejected` |
| POST | `/api/v1/auth/guest` | Misafir oturumu |
| POST | `/api/v1/auth/upgrade-guest` | Misafir kaydını aynı kullanıcıya bağlama. `password`, `google` veya `firebase`. Firebase yönteminde `idToken` ve `displayName` gerekir. Aynı kullanıcı kimliği kalır |
| POST | `/api/v1/auth/refresh` | Oturum yenileme |
| POST | `/api/v1/auth/logout` | Geçerli yenileme oturumunu iptal etme. Tüm cihazlar için ayrı uç yoktur |
| POST | `/api/v1/auth/password` | Oturum açıkken mevcut parolayı doğrulayıp parolayı değiştirir. Yalnız parola kimliği olan hesap. Başarıda diğer yenileme oturumları kapanır ve yeni çift döner. Audit `account_password_changed`. Google-only hesap 409 `password_unavailable`. Yanlış mevcut parola 401 `invalid_credentials` |
| POST | `/api/v1/auth/password-reset/request` | Parola sıfırlama isteği. Cloudflare gönderimi kapalıysa 503. Açıkken tek kullanımlık kod e-postada gider. Kayıtlı adres aynı genel yanıtı alır. Android sıfırlama maili Firebase Authentication’da kalır |
| POST | `/api/v1/auth/password-reset/confirm` | Tek kullanımlık sıfırlama tokenı ile yeni parola |
| POST | `/api/v1/auth/link-account` | Oturum açıkken Google hesabını aynı e-postayla bağlama |
| GET | `/api/v1/me` | Kullanıcı bilgisi, `emailVerified`, `hasPassword`, `hasGoogle` ve açık silme talebi. Misafirde `emailVerified` yoktur. `hasPassword` parola özeti olan parola kimliğidir. `hasGoogle` Google kimlik kaydıdır |
| DELETE | `/api/v1/me` | Hesap silme talebi. Kayıt ve erişim hemen silinmez. Açık talep varsa aynı talep döner |
| GET/PATCH | `/api/v1/users/me` | Görünen ad, avatar adresi, `emailVerified`, `hasPassword` ve `hasGoogle`. E-posta değişmez. Ad ve soyad tek `displayName` alanındadır |
| GET | `/api/v1/account-deletion-requests/me` | Açık silme talebi. Talep yoksa gövde JSON `null` |
| POST | `/api/v1/account-deletion-requests/me/cancel` | Bekleyen talebi iptal. Audit eylemi `account_deletion_cancelled`. Açık talep varken yeni satır açılmaz |
| GET/POST | `/api/v1/pregnancy` | Aktif gebelik. Gövde `kind` (`lastPeriod` veya `due`) ve `YYYY-MM-DD` tarih. Yanıt hafta, gün, `totalDays`, `daysRemaining`, `trimester`, `status: active` ve varsa `babyName` içerir. Aktif kayıt yoksa ve doğum tarihi olan kapanış varsa yanıt `status: born`, `birthDate` ve boş hafta alanlarıdır. İkisi de yoksa GET 204 döner. Aktif kayıt varsa tarih aynı satırda güncellenir. Doğum kaydı varken yeni satır 409 döner. Aynı tarihte denetim yazılmaz. Aynı günün günlük ataması bu değişiklikle yenilenmez |
| PATCH | `/api/v1/pregnancy/baby-name` | Aktif gebeliğe `babyName` yazar. Boş değer ismi siler. 2–40 harf. Katalogda olmayan isim de yazılır. Aktif gebelik yoksa 404 `Aktif gebelik yok.` İsim denetim notuna yazılmaz |
| GET | `/api/v1/hospital-bag` | Oturumdaki kullanıcının doğum çantası. Aktif gebelik, yoksa son doğum kaydı. Hazır ürünler sanal `NOT_STARTED` satırla birleşir. `packedCount` yalnız `PACKED` ürünlerdir. Başka kullanıcının notu dönmez |
| GET | `/api/v1/hospital-bag/categories` | Aktif kategoriler |
| POST | `/api/v1/hospital-bag/items` | `templateItemId` ile hazır ürünü idempotent işaretler veya `categoryId` ve `customName` ile özel ürün ekler. Negatif miktar 400 |
| PATCH | `/api/v1/hospital-bag/items/{id}` | Sahibin satırında durum, miktar veya not. Başka kullanıcı 404 |
| DELETE | `/api/v1/hospital-bag/items/{id}` | Özel ürünü siler. Hazır ürünü listeden gizler, şablonu ve önceki durumu silmez |
| POST | `/api/v1/hospital-bag/reset` | Yalnız bu gebeliğin işaretlerini varsayılana çevirir. Başka gebelik durur. İstemci onay sormadan çağırmaz |
| GET | `/api/v1/hospital-bag/lists` | Aktif hazır listeler. `itemCount` paketteki aktif ürün sayısıdır |
| GET | `/api/v1/hospital-bag/lists/{code}` | Paket ürünleri. Miktar, öncelik ve açıklama katalogdan gelir |
| POST | `/api/v1/hospital-bag/lists/{code}` | Seçilen veya bütün ürünleri çantaya ekler. Gövde `itemIds` boşsa paketin tamamı eklenir. `added` ve `alreadyPresent` döner. Mevcut durum ve miktar durur. `PACKED` yeniden `NOT_STARTED` olmaz. İşlem tek transaction’dır |
| GET | `/api/v1/hospital-bag/guides` | Aktif hazırlık önerileri |
| GET/POST/PATCH | `/api/v1/admin/hospital-bag` | Katalog. `content.view` okur, `content.edit` kategori, hazır ürün, liste ve öneri yazar. Kullanıcı notu yoktur. Liste üyeleri `PUT /lists/{id}/items` ile sırayla yazılır |
| GET | `/api/v1/prenatal-tests` | Oturumdaki kullanıcının tahlil ve kontrol planı. Pencere gebelik gününden hesaplanır. Geçmiş pencere eksik tahlil sayılmaz. Başka kullanıcının notu ve dosyası dönmez |
| POST/PATCH/DELETE | `/api/v1/prenatal-tests/items` | Tanım satırını veya özel kontrolü yazar. Randevu silinince hatırlatma da silinir. Başka kullanıcı 404 |
| POST | `/api/v1/prenatal-tests/items/{id}/attachments` | PDF, JPEG veya PNG. En fazla 8 MB. Kısa süreli imzalı adres döner. Herkese açık adres üretilmez |
| GET | `/api/v1/pregnancy-guide/categories` | Aktif kategoriler |
| GET | `/api/v1/pregnancy-guide` | Yayımlanmış yazılar. `category`, `q`, `saved=1`, `offset`. Sayfa 20. Taslak dönmez |
| GET | `/api/v1/pregnancy-guide/suggested` | Gebelik gününe uyan genel yazılar. Kişiye özel tıbbi tavsiye değildir |
| GET | `/api/v1/pregnancy-guide/{slug}` | Yayımlanmış yazı ve kaynaklar. Eşleşen `If-None-Match` 304 döner |
| POST/DELETE | `/api/v1/pregnancy-guide/{slug}/save` | Yalnız yayımlanmış yazıyı kaydeder veya kaydı kaldırır |
| GET/POST/PATCH | `/api/v1/admin/pregnancy-guide` | `content.view` okur. `content.edit` taslak yazar. Yayın `content.publish` ve mevcut editoryal adımları kullanır |
| GET/DELETE | `/api/v1/prenatal-tests/attachments/{id}` | Sahibin dosyasını özel olarak açar veya siler. Başka kullanıcı 404 |
| GET/POST/PATCH | `/api/v1/admin/prenatal-tests` | Tanım kataloğu. `content.view` okur, `content.edit` yazar. Kullanıcı notu ve dosyası yoktur |
| GET | `/api/v1/baby-names/traits` | İsim karakterleri. `key` ve Türkçe `name` |
| GET | `/api/v1/baby-names` | Yalnız `isActive` isimler. `limit` en fazla 20. `cursor`, `gender`, `traits` (en fazla 3), `search`, `seed`, `favorites=true`. `favorites=true` yalnız kullanıcının beğendiği isimleri verir. Özellik seçilince hiç eşleşmeyen isim gelmez. `meaning`, tohumla gelen ve editörün değiştirmediği metinlerde null döner. Cinsiyet gönderilmezse kız, erkek ve unisex birlikte gelir. Sıra eşleşme puanı, sonra oturum tohumudur. Yanıt `items`, `nextCursor`, `hasMore`. Kaydırma imi geçersizse 400 |
| PUT | `/api/v1/baby-names/{id}/favorite` | `{ favorite: boolean }`. Misafir ve hesap aynı kullanıcı satırına yazar. Yayında olmayan isim 404 |
| GET/POST/PATCH | `/api/v1/admin/baby-names` | İsim taslağı. `content.view` listeler, `content.edit` yazar. `GET /{id}` tek kaydı okur. Yeni kayıt yayında değildir. Anlam boşsa null kalır. Aynı normalize isim 409 |
| POST | `/api/v1/admin/baby-names/{id}/publish` ve `/archive` | `content.publish` yayına alır, `content.archive` yayından çeker |
| POST | `/api/v1/pregnancy/close` | Aktif gebeliği neden sormadan kapatır. Gövde yok. Kayıt silinmez ve yeniden açılmaz. Doğum tarihi yazılmaz. Aktif kayıt yoksa 404 `Aktif gebelik yok.` İkinci aktif kayıt 409 `Aktif gebelik zaten var.` |
| POST | `/api/v1/pregnancy/birth` | Doğum bildirimi. Gövde `birthDate` (`YYYY-MM-DD`, zorunlu) ve isteğe bağlı `babyName`. İstanbul gününden sonrası ve gebelik başlangıcından öncesi 400. Aynı kullanıcının aktif satırı, yoksa doğum tarihi olmayan son kapanışı güncellenir; yeni satır açılmaz. Anılar silinmez. Aynı doğum tarihi ve isimle tekrar aynı kaydı döner. Farklı tarih 409 `Doğum kaydı zaten var.` Kayıt yoksa 404 `Aktif gebelik yok.` Misafir ve hesap, gebeliğin sahibi ise aynı ucu kullanır |
| PATCH | `/api/v1/pregnancy/birth` | Doğum tarihi olan kaydın tarihini ve isteğe bağlı ismini düzeltir. Doğrulama POST ile aynıdır. Doğum kaydı yoksa 404 `Doğum kaydı yok.` |
| POST | `/api/v1/pregnancy/birth/undo` | Yalnız doğum tarihi olan kaydı yeniden aktif eder, doğum tarihini ve kapanış zamanını temizler. Anılar silinmez. Doğum tarihi olmayan kapanış açılmaz. Doğum kaydı yoksa 404 `Doğum kaydı yok.` |
| GET | `/api/v1/story-book/purchase` | Anı kitabı satın alma durumu. `entitled`, `stores.appStore`, `stores.play`, `iosProductId`, `androidProductId`, `priceLabel` (`19,90 TL`). Ürün kimliği veya mağaza anahtarı yoksa ilgili mağaza `false` döner ve erişim açılmaz. Gebelik yoksa `entitled` false kalır |
| POST | `/api/v1/story-book/purchase/verify` | Gövde `store` (`app_store` veya `play`), `productId`, `transactionId`, `receipt`. Sunucu mağazadan doğrular. Apple canlı adresi 404 veya 401 dönerse (uygulama yayımlanmadan önce 401 döner) sandbox denenir. Anahtar her iki adreste de 401 dönerse veya üretilemezse, `receipt` içindeki StoreKit imzası Apple kök sertifikasına göre doğrulanır; paket, tek seferlik ürün ve işlem kimliği tutmuyorsa hak verilmez. İade tarihi olan işlem 400 döner ve kayıtlı hakkı kapatır. Anahtar çalışınca mağazanın son işlem kaydı esas alınır. İstemcinin başarılı demesi hak vermez. Aynı mağaza işlemi ikinci kez yeni satır açmaz. Başka hesaba bağlı işlem 409. Mağaza yapılandırılmamışsa 503 `story_book_not_configured` |
| POST | `/api/v1/story-book/purchase/restore` | Gövde `store` ve en fazla 8 `purchases`. Doğrulanan işlem aynı hakkı döner. Hiçbiri doğrulanmazsa 400 |
| GET | `/api/v1/story-book/pdf?title=` | Sahibin anılarından PDF akışı. Başlık en fazla 80 karakter; boşsa `Benim Hamilelik Hikâyem`. Mağaza yapılandırılmışsa doğrulanmış satın alma gerekir; yoksa 403 `story_book_locked`. Mağaza anahtarı yokken sahip kendi kitabını indirebilir; sahte satın alma satırı açılmaz. Dosya herkese açık adreste durmaz. Sahibin okunabilen `JournalMedia` görseli ilgili anının altına konur; okunamayan görsel atlanır. Üretim hatası 500 `story_book_pdf_failed` ve satın alma satırı durur. Anı metni ve fotoğraf kaydı değiştirilmez |
| GET/PATCH | `/api/v1/preferences` | İçerik tercihleri: `growth`, `spirit`, `care`, `journal`. `spiritTheme` boşsa tema seçilmemiştir. Doluysa aktif manevi kategori kısa adıdır. Gönderilmezse kayıtlı tema durur |
| GET | `/api/v1/pregnancy/weeks/{week}` | 0–41. Gövde `week`, `currentWeek`, `timing`, `content`, `size`. Not yalnız `published` `week_development` ve kaynaklıysa doludur. `size` yalnız `published` `week_size` ve zorunlu alanları geçerliyse doludur. Boy `cm`, ağırlık `g` döner. Geçersiz ağırlık `weight` alanını düşürür. Gebelik haftası yoksa `timing` `unknown` kalır ve seçilen haftanın içeriği okunur. Aralık dışı hafta 400 |
| GET | `/api/v1/admin/content/access` | Oturumdaki kullanıcının içerik yetkileri |
| GET/PUT | `/api/v1/admin/content/week-sizes/{week}` | Boy ve ağırlık taslağını okuma ve kaydetme. Boy cm, ağırlık gram. İncelemedeki kayıt 409 döner. `content.view` / `content.edit` |
| POST | `/api/v1/admin/content/week-sizes/{week}/{action}` | `submit`, `review`, `revision` (not gerekir), `approve`, `publish`, `archive`. Yetki ve kişi ayrımı hafta metniyle aynıdır |
| GET | `/api/v1/admin/content/weeks` | 0–41 haftanın durum listesi. `content.view` gerekir |
| GET/PUT | `/api/v1/admin/content/weeks/{week}` | Taslak okuma ve kaydetme. Yayımlanmış satır yerinde değişmez |
| POST | `/api/v1/admin/content/weeks/{week}/submit` | İncelemeye gönderme. `content.edit` |
| POST | `/api/v1/admin/content/weeks/{week}/review` | İncelemeye alma. `content.review` |
| POST | `/api/v1/admin/content/weeks/{week}/revision` | Revizyon isteme. Not gerekir |
| POST | `/api/v1/admin/content/weeks/{week}/comments` | İnceleme yorumu |
| POST | `/api/v1/admin/content/weeks/{week}/approve` | Onay. Yazan onaylayamaz. `super-admin` aşar. `content.approve` |
| POST | `/api/v1/admin/content/weeks/{week}/publish` | Yayın. Onaylayan yayımlayamaz. `super-admin` aşar. Özet, her iki metin ve kaynak zorunlu. `content.publish` |
| POST | `/api/v1/admin/content/weeks/{week}/archive` | Arşiv. `content.archive` |
| GET | `/api/v1/daily` | İstanbul gününün sabit ana ataması. İlk istek seçer, aynı gün sonraki istekler aynı kaydı döner. Tercih veya hafta değişse de o günün ataması durur. `readings` yayımlanmış, günü gelmiş ve hafta penceresine uyan yazılardır. Varsayılan karşılama yuvası bu listede yoktur |
| GET | `/api/v1/daily/notification` | Bildirim ataması. Ana atamadan bağımsızdır. Bildirim kapalıysa `item` null olur. Kapalı kategori seçilmez |
| GET/PATCH | `/api/v1/daily/categories` | Kategori tercihleri. Kayıt yoksa kategori açıktır. `general` tercih değildir. Kapalı kategoriler zorla açılmaz |
| GET | `/api/v1/daily/{id}` | Yayımlanmış ve yayın günü gelmiş günlük ayrıntı. İleri tarih veya taslak 404 `İçerik yok.` Kapalı kategori, sabitlenmiş kaydı veya bildirim bağlantısını gizlemez |
| GET/PATCH | `/api/v1/notifications/preferences` | Kısmi güncelleme. Yanıt `pushEnabled`, `dailyContentEnabled` ve diğer tür alanlarını taşır. `securityEnabled` ve `accountEnabled` her zaman açıktır. Günlük saat `enabled` ve `time` ile durur. Kayıt yoksa tür ve push açıktır. Kullanıcı kapatınca `enabled=false` kalır. Kullanıcı kimliği gövdeden alınmaz |
| GET | `/api/v1/notifications` | Gelen kutusu. `page` varsayılan 1, `limit` varsayılan 20, en fazla 50. `unreadOnly=true` veya `unread=true` yalnız okunmamışları döner. Yanıt `items`, `page`, `limit`, `total`, `hasNext`. Teslim ve yeniden deneme ayrıntısı dönmez |
| GET | `/api/v1/notifications/unread-count` | Okunmamış sayısı. Yalnız sayım |
| PATCH | `/api/v1/notifications/{id}/read` | Tek bildirimi okundu yapar. Başkasının kaydı 404. Yanıt `id`, `isRead`, `readAt` |
| PATCH | `/api/v1/notifications/read-all` | Tümünü okundu yapar. Yanıt `updatedCount` |
| POST | `/api/v1/notifications/devices` | FCM jetonu. Gövde `deviceId`, `fcmToken`, `platform` (`ANDROID` veya `IOS`). Aynı kurulum ve jeton tek satırda güncellenir. Push verisi `type`, `notificationId`, `title`, `body`, `deepLink`, `referenceId` taşır; gezinme `deepLink` ile yapılır |
| DELETE | `/api/v1/notifications/devices/{id}` | Cihazı pasifleştirir. Satır silinmez. Başkasının kaydı 404 |
| POST | `/api/v1/notifications/admin` | `content.publish` ile sistem bildirimi. Gövde `title`, `body`, isteğe bağlı `deepLink`, `userId` veya `week`. Boş metin 400. Yönetim ekranı Bildirimler sayfasındadır |
| GET | `/api/v1/ads/settings` | Reklam yerleşimi. Oturum gerekmez. Eksik veya sınır dışı alan varsayılanına döner. `0` o sıklığı veya yerel yerleşimi kapatır |
| GET/PUT | `/api/v1/admin/ads/settings` | Aynı yerleşim. `content.view` veya `content.publish` okur, `content.publish` yazar. Sıklık ve konum 0–30, oturum zaman aşımı 60–3600 saniyedir. Geçersiz gövde 400 döner ve satır değişmez. Değişiklik `ads.settings_updated` denetimine yazılır |
| GET/PATCH | `/api/v1/admin/notifications/config` | Bildirim sistemi ayarı. `notifications.config.view` okur, `notifications.config.manage` yazar. `maxAttempts` 1–5, gecikmeler 1–1440 dakika. Geçersiz jeton ve Firebase hata sınıfı bu uçtan değişmez. Değişiklik `notification.config_updated` denetimine yazılır |
| GET | `/api/v1/admin/notifications/types` | Tür anahtarları. Kayıt yoksa tür açıktır |
| PATCH | `/api/v1/admin/notifications/types/{type}` | `{ enabled }`. Kapalı tür kimseye gitmez. Denetim `notification.type_updated` |
| GET | `/api/v1/admin/analytics` | GA4 toplam raporu. `range` 7, 30 veya 90. `analytics.view`. Kişisel veri dönmez. `GA4_PROPERTY_ID` veya servis hesabı yoksa `configured: false` ve eksik adlar döner; sayı üretilmez. Başarılı rapor 15 dakika önbellekte kalır |
| GET | `/api/v1/admin/notifications/summary` | Bugünkü gönderim, yeniden deneme, başarısızlık, hata sınıfı ve cihaz sayıları. `notifications.config.view`, `notifications.devices.view` veya `notifications.send` okur. Jeton dönmez |
| GET | `/api/v1/admin/notifications/devices` | Kayıtlı cihazlar. `page` ve `limit` (varsayılan 20, en fazla 100). Platform, durum, kullanıcı, arama ve son görülme süzülür. `notifications.devices.view`. Jeton dönmez |
| GET | `/api/v1/admin/notifications/devices/{id}` | Cihaz ayrıntısı. Jeton maskelenir |
| GET | `/api/v1/admin/notifications/devices/{id}/deliveries` | Cihazın gönderimleri, sayfalı |
| POST | `/api/v1/admin/notifications/send` | `notifications.send`. Hedef cihaz, kullanıcı, seçili cihazlar, platform veya tüm aktif cihazlar. `Idempotency-Key` zorunlu. Tüm aktif cihazlar `confirmAllActive` ister. Bağlantı bilinen `nur://` yoludur. Gönderim mevcut bildirim hattına girer |
| GET | `/api/v1/admin/notifications/history` | Bildirim geçmişi. `notifications.devices.view` veya `notifications.send`. Sayfalı |
| GET | `/api/v1/admin/notifications/schedules` | Gün içi program. `notifications.config.view`. Saat `Europe/Istanbul` ve `HH:mm` |
| POST | `/api/v1/admin/notifications/schedules` | Yeni saat. `notifications.config.manage`. Aynı saat ve tür ikinci kez yazılmaz |
| PATCH | `/api/v1/admin/notifications/schedules/{id}` | Saat, tür, başlık, mesaj, öncelik ve durum |
| PATCH | `/api/v1/admin/notifications/schedules/{id}/toggle` | Aktif ve pasif arasında değiştirir |
| DELETE | `/api/v1/admin/notifications/schedules/{id}` | Program satırını siler. Gönderilmiş bildirim durur |
| POST | `/api/v1/admin/notifications/schedules/{id}/run` | `notifications.send`. Seçilen programı bugün bir kez mevcut bildirim hattından dener |
| POST | `/api/v1/notifications/jobs/run` | `x-notification-job` sırrı eşleşirse günlük işi çalıştırır. Aynı iş, ilk gebelik kurulumundan `spouseInviteDelayHours` sonra `SPOUSE_INVITE_REMINDER` bildiriminin koşullarını bir kez dener. Bağlantı `nur://couple` dir. Ayrı zamanlayıcı yoktur |
| GET/POST | `/api/v1/reminders` | Sahibin kişisel hatırlatmaları. En fazla 30. İstemciden gelen kullanıcı kimliği kabul edilmez |
| GET/PATCH/DELETE | `/api/v1/reminders/{id}` | Ayrıntı, güncelleme ve silme. Başkasının kaydı 404 |
| GET | `/api/v1/couple-sharing` | Eş paylaşım durumu. Misafirde `accountRequired`. Ham token dönmez |
| POST | `/api/v1/couple-sharing/invitations` | Eş daveti. Kod 6 haneli sayıdır ve e-postada Google Play adresi durur. Cloudflare gönderimi açık ve kabul ederse token yanıtta dönmez. Kapalıysa, hata, zaman aşımı veya kalıcı geri dönüş varsa token yanıtta bir kez döner ve loglanmaz |
| GET | `/api/v1/couple-sharing/invitations` | Giden ve gelen davetler. Token yok |
| POST | `/api/v1/couple-sharing/invitations/preview` | Kabul öncesi gebelik özeti. Davet e-postası hesapla eşleşmelidir |
| POST | `/api/v1/couple-sharing/invitations/{id}/accept` | `confirm: true` ve token ile kabul |
| POST | `/api/v1/couple-sharing/invitations/{id}/decline` | Daveti reddeder |
| POST | `/api/v1/couple-sharing/invitations/{id}/revoke` | Sahip daveti iptal eder |
| POST | `/api/v1/couple-sharing/end` | Sahip erişimi keser. Gebelik kayıtları silinmez |
| POST | `/api/v1/couple-sharing/leave` | Eş ayrılır. Eşin hesabı silinmez |
| GET | `/api/v1/couple-sharing/space` | Aktif paylaşımın gebelik, günlük, anı ve ortak hatırlatma görünümü |
| POST/PATCH/DELETE | `/api/v1/couple-sharing/memories` | Ortak anı. Yalnız yazan değiştirir |
| POST/PATCH/DELETE | `/api/v1/couple-sharing/reminders` | Ortak hatırlatma. Yalnız yazan değiştirir |
| GET | `/api/v1/forum/categories` | Açık forum kategorileri, görünür konu sayısı ve sabit bilgi metni. Belirteç gerekmez. Gizli ve silinmiş konular sayılmaz |
| GET | `/api/v1/forum/question-templates` | Aktif hazır sorular. Belirteç gerekmez. İsteğe bağlı `categoryId`. Bunlar forum konusu değildir |
| GET | `/api/v1/forum/question-templates/daily` | İstanbul gününün sorusu. Atama varsa o şablon, yoksa aktif şablonlardan güne sabit seçim. Eski gün dönmez |
| GET | `/api/v1/forum/topics` | Görünür konular. Belirteç gerekmez. `categoryId`, `q`, `sort`, `page`, `limit` en fazla 20. `q` başlık ve metinde, en az 2 karakter, Türkçe harf katlaması `forum_search_fold` ile yapılır (`Işık` ve `ışık`, `İstanbul` ve `istanbul`). `sort=latest` son hareket; `sort=popular` yanıt sayısı, sonra beğeni, sonra son hareket. Sabit konular üstte. Liste `preview` döner, tam gövde dönmez. Gizli ve silinmiş konular dönmez |
| GET | `/api/v1/forum/topics/{id}` | Konu ve yanıtlar. Belirteç gerekmez. Gizli veya silinmiş konu başkasına 404. Sahip gizli konuyu görür. Yanıt `notice` alanındadır |
| POST | `/api/v1/forum/topics` | Hesap ve rumuz. `{ categoryId, title, body }`. `authorUserId` reddedilir. Pasif kategori 409 |
| PATCH/DELETE | `/api/v1/forum/topics/{id}` | Yalnız yazar. Başkası 404. Silme durumu `deleted` yapar, satırı düşürmez |
| GET/POST | `/api/v1/forum/topics/{id}/replies` | Okuma belirteçsiz. Yazma hesap ve rumuz ister. Gizli veya silinmiş konuya yanıt 404. `roots=true` yalnız ana yorumları sayfalar. `parentReplyId` o yorumun alt yanıtlarını sayfalar; başka konunun yorumu 404. Yazma gövdesinde isteğe bağlı `parentReplyId` vardır. Yanıt `parentReplyId`, `targetNickname` ve `replyCount` döner; hedef kullanıcı kimliği dönmez |
| PATCH/DELETE | `/api/v1/forum/replies/{id}` | Yalnız yazar |
| POST/DELETE | `/api/v1/forum/likes` | `{ targetType, targetId }`. İkinci beğeni sayacı artırmaz |
| POST | `/api/v1/forum/reports` | `{ targetType, targetId, reason, note }`. Neden `spam`, `personal`, `insult`, `health`, `other`. Not en fazla 280. Tekrar 409. Herkese açık yanıtta not yoktur |
| POST/DELETE | `/api/v1/forum/topics/{id}/follow` | Hesap takip eder veya bırakır. Misafir 403. Aynı istek yeniden aynı sonucu verir. Gizli veya silinmiş konu 404. Kayıt yalnız çağıranın kendisine yazılır |
| GET | `/api/v1/forum/topics/{id}/follow-status` | Çağıranın bu konuyu takip edip etmediği. Hesap gerekir |
| GET | `/api/v1/forum/following` | Çağıranın takip ettiği görünür konular. `page`, `limit`, isteğe bağlı `q`. Son hareket azalan. Gizli ve silinmiş konular dönmez. Konu silinmez |
| GET | `/api/v1/forum/me` | Hesabın rumuzu, konuları ve yanıtları. E-posta ve gebelik dönmez |
| GET | `/api/v1/forum/me/summary` | Çağıranın rumuzu, silinmemiş konu sayısı, silinmemiş yorum sayısı ve okunmamış `FORUM_REPLY` sayısı. Misafir 403. Başka kullanıcının verisi dönmez |
| GET | `/api/v1/forum/me/topics` | Çağıranın konuları. `page`, `limit`. Silinmiş konu dönmez. Okunmamış konu yorumu `unread` |
| GET | `/api/v1/forum/me/comments` | Çağıranın yorumları. İlgili konu başlığı `topicTitle`. Silinmiş konu veya yorum dönmez |
| GET | `/api/v1/forum/me/replies` | Yorumuna doğrudan verilen yanıtlar. `targetUserId` çağıran, yazar kendisi değil. Konudaki her yeni yorum buraya girmez. Gizli yanıtın gövdesi boş, durumu `hidden`. `read` okunmamış `FORUM_REPLY` bildirimine göre |
| GET | `/api/v1/forum/me/following` | Çağıranın takip ettiği görünür konular. Okunmamış takip bildirimi `unread`. Konu silinmez |
| PUT | `/api/v1/forum/me/profile` | `{ nickname }`. 3–24 karakter, harf ve rakam |
| GET | `/api/v1/forum/admin/reports` | Şikâyet kuyruğu. `forum.view`. İçerik yetkisi yetmez |
| GET | `/api/v1/forum/admin/overview` | Şikâyet, gizli içerik ve kategori sayıları. `forum.view` |
| GET | `/api/v1/forum/admin/reports/{id}` | Şikâyet ayrıntısı. `forum.view`. E-posta dönmez |
| POST | `/api/v1/forum/admin/reports/{id}/start` | `forum.moderate`. Durum `in_review` |
| POST | `/api/v1/forum/admin/reports/{id}/resolve` ve `/reject` | `forum.moderate`. Gerekçe zorunlu |
| GET | `/api/v1/forum/admin/board` | Toplam konu, görünür yorum, bugün açılan konu ve bekleyen şikâyet. `forum.view` |
| GET | `/api/v1/forum/admin/catalog` | Görünür ve gizli konular. Yanıt gövdesi dönmez. `replyCount` yalnız görünür yanıttır. `q`, `categoryId`, `status`, `created`, `reported`, `page`, `limit`. `forum.view` |
| GET | `/api/v1/forum/admin/catalog/{id}` | Konu ve yanıtlar, `createdAt` artan. Varsayılan yalnız görünür yanıt. `includeHidden=true` gizli yanıtı da döner. `forum.view` |
| GET | `/api/v1/forum/admin/catalog/{id}/reports` | Konu veya o konunun yanıtına ait şikâyetler. `targetType`, `targetId`. E-posta dönmez. `forum.view` |
| GET | `/api/v1/forum/admin/topics` ve `/replies` | Gizli içerik. `forum.view` |
| GET | `/api/v1/forum/admin/history` | Forum denetim kayıtları. `forum.view`. Kayıt değiştirilemez |
| GET/POST/PATCH | `/api/v1/forum/admin/categories` | Okuma `forum.view`, yazma `forum.category.manage` |
| GET/POST/PATCH/DELETE | `/api/v1/forum/admin/question-templates` | `forum.question.manage`. Silme pasifleştirir, konuları silmez. `forum.category.manage` bu izni de kapsar |
| GET/PUT/DELETE | `/api/v1/forum/admin/question-templates/daily` | Aynı izin. `from` ve `to` tarih aralığı. `PUT { date, templateId }` o İstanbul gününe bir şablon atar. Gün `YYYY-AA-GG` tarihidir |
| POST | `/api/v1/forum/admin/topics/{id}/hide` ve `/restore` | `forum.moderate`. İsteğe bağlı gerekçe yalnız denetim notuna yazılır |
| POST | `/api/v1/forum/admin/topics/{id}/pin`, `/unpin`, `/resolve`, `/reopen` | `forum.moderate`. Sabit ve çözüldü işaretleri. Yazar ve içerik yetkisi yetmez |
| POST | `/api/v1/forum/admin/replies/{id}/hide` ve `/restore` | `forum.moderate` |
| DELETE | `/api/v1/forum/admin/topics/{id}` ve `/replies/{id}` | `forum.delete`. İsteğe bağlı `reason` denetim notuna yazılır. Durum `deleted` olur, geri alınmaz. Bekleyen şikâyetler `resolved` olur; konu silinince yorumlarının şikâyetleri de kapanır. Yanıt `{ status, closedReports }`. Silinmiş kayıt 404 |
| GET | `/api/v1/admin/access/session` | Çağıranın etkin izinleri. Başkasının rolü dönmez |
| GET/POST/DELETE | `/api/v1/admin/access/users/{id}/roles` | Rol görüntüleme, atama ve kaldırma. `permissions.manage`. Super-admin devri yalnız super-admin |
| GET/PUT | `/api/v1/admin/access/roles` | Roller ve rol izinleri. Super-admin rolüne izin satırı yazılmaz |
| GET | `/api/v1/admin/access/history` | Yetki değişiklikleri. `permissions.manage` |
| POST | `/api/v1/admin/account-deletions/{userId}/complete` | Forum satırlarını tutar, rumuz ve görünen adı anonimleştirir. Yeniden çağrı aynı sonucu verir |
| GET/POST | `/api/v1/admin/content/daily` | Günlük taslak listesi ve oluşturma. `content.view` / `content.edit` |
| PATCH | `/api/v1/admin/content/daily/{id}` | Taslak güncelleme. Yayımlanmış satır yerinde değişmez |
| POST | `/api/v1/admin/content/daily/{id}/publish` | Yayın. Yazan yayımlayamaz. `super-admin` aşar. Sağlık ve manevi kategoride kaynak zorunlu. Aynı gün ve kategoride çakışan yayın 409 |
| POST | `/api/v1/admin/content/daily/{id}/archive` | Pasife alma |
| GET | `/api/v1/home` | Ana sayfa |
| GET | `/api/v1/content/journey` | İstanbul gününe sabit günlük manevi durak. Aynı kullanıcı ve günde kayıtlı seçim değişmez. Yeni günde havuzda başka uygun kayıt varsa son 7 İstanbul gününün ataması tekrarlanmaz. Öncelik adayı havuzdan düşürmez. Niyet `DailyIntention` tablosundan gelir; gebelik haftası filtre değildir. Yayımlanmış kayıtta `publishDate` bugünün İstanbul gününe eşitse yalnız o günün niyetleri seçilir; tarih boşsa genel havuz kullanılır. Geçmiş, gelecek ve taslak seçilmez. Dua, ayet ve tefekkür kendi havuzundadır. Haftası 0–41 olan kayıt genel havuzdadır; dar hafta bandı ondan önce gelir. Yanıt biçimi `purpose=intention` olan manevi duraktır. Manevi tercih kapalıysa duraklar boştur. Bebeğe not, aynı günün `letter` anı kaydıdır |
| GET | `/api/v1/content/journey/refresh?role=&exclude=` | `role`: `intention`, `prayer`, `reading`, `reflection`. `exclude` en fazla 12 içerik kimliğidir. Dua, ayet ve tefekkür, yayımlanmış ve hafta/tema kuralına uyan başka bir içerik döner; havuz bitince önceki içerik yeniden dönebilir ve günün kilitli durağı yazılmaz. Niyet yalnız `DailyIntention` havuzundan başka bir kimlik döner ve günün niyet atamasını günceller. Alternatif yoksa 404 `Yeni içerik alınamadı.` Geçersiz rol 400 |
| GET | `/api/v1/content/birth-preparation` | Niyet, günün `DailyIntention` atamasıdır. Dua, ayet ve zikir `dogum-hazirlik` kategorisindeki yayımlanmış kayıtlardır. Bu çağrı dua, ayet ve zikir gün kilidini yazmaz. Misafir okuyabilir. Manevi tercih kapalıysa duraklar boştur |
| POST | `/api/v1/admin/content/intentions/sync` | `content.publish` ister. Katalogdaki eksik niyetleri `published` olarak ekler. Aynı kimlikteki mevcut metin değişmez. `{ added, skipped, total }` döner |
| GET | `/api/v1/content` | Yayımlanmış manevi liste. İsteğe bağlı `type`, `theme` ve `offset`. Sayfa 20 kayıttır. Taslak, arşiv, haftalık not, kaynaksız satır ve meal kaynağı eksik ayet dönmez. Manevi tercih kapalıysa liste ve `daily` boştur. `daily`, bugünün ana ataması yayımlanmış manevi kayıtsa doludur. Kayıtta `weekStart` ve `weekEnd` gebelik haftası aralığıdır; ikisi de boşsa içerik haftaya özel değildir |
| GET | `/api/v1/content/themes` | Açık tematik kategoriler |
| GET | `/api/v1/content/favorites` | Kullanıcının yayımlanmış favorileri |
| GET | `/api/v1/content/history` | Son 30 okuma |
| GET | `/api/v1/content/{id}` | Yayımlanmış manevi ayrıntı ve kaynak. Kayıt yoksa, taslaksa veya tercih kapalıysa 404 `İçerik yok.` Okuma kaydı yazılır |
| POST/DELETE | `/api/v1/content/{id}/favorite` | Favori. Yalnız yayımlanmış kayıt eklenir. Başka kullanıcının favorisi okunmaz |
| GET/POST | `/api/v1/admin/content/spirit` | Manevi içerik listesi ve taslak oluşturma. `content.view` / `content.edit` |
| GET | `/api/v1/admin/content/spirit/{id}` | Ayrıntı, sürümler ve denetim kayıtları |
| PATCH | `/api/v1/admin/content/spirit/{id}` | Taslak güncelleme. Yayımlanmış satır yeni taslak sürüm açar |
| POST | `/api/v1/admin/content/spirit/{id}/transition` | `submit`, `review`, `revise`, `approve`, `publish`, `archive`. Yazan onaylayamaz. Onaylayan yayımlayamaz. `super-admin` bu ayrımı aşar |
| GET/POST | `/api/v1/admin/content/spirit/themes` | Tematik kategori |
| POST | `/api/v1/admin/quran/sync` | Quran Foundation metnini `QuranVerse` tablosuna yazar. `content.edit`. İkinci çağrı aynı `verseKey` satırını günceller |
| GET | `/api/v1/admin/quran/verses?q=` | Kendi veritabanındaki ayet araması. `content.view`. Mobil bu ucu kullanmaz |
| GET | `/api/v1/journal` | Sahibin anıları. `entryDate` azalan, sonra `createdAt` ve `id`. `page`, `limit` (en fazla 20), `from`, `to`, `type`, `week`. Başka kullanıcının kaydı dönmez |
| POST | `/api/v1/journal` | Anı oluşturur. Günlük ve mektupta not zorunlu. Duygu kaydında duygu seçilir, açıklama boş kalabilir. Tarih boşsa İstanbul bugünü. Hafta ve gün sunucuda hesaplanır. İstemciden gelen kullanıcı kimliği kabul edilmez |
| GET | `/api/v1/journal/{id}` | Sahibin anı ayrıntısı. Başkasının kaydı 404 |
| PATCH | `/api/v1/journal/{id}` | Sahibin anısını günceller. Tarih değişmezse kayıtlı hafta korunur |
| DELETE | `/api/v1/journal/{id}` | Sahibin anısını siler. 204. Bağlı medya önce yumuşak silinir, nesne deposundan kalkınca satır da kalkar |
| GET | `/api/v1/journal/photo-allowance?entryId=` | Günlük ücretsiz hak, bekleyen ödül ve anıdaki 3 görsel sınırı |
| POST | `/api/v1/journal/photo-rewards/challenges` | SSV challenge. `ADMOB_SSV_ENABLED` kapalıyken 503 |
| GET | `/api/v1/journal/photo-rewards/ssv` | AdMob SSV geri çağrısı. Kimlik doğrulaması yok. İmza geçersizse hak yazılmaz |
| GET/POST | `/api/v1/journal/{id}/media` | Sahibin anı fotoğrafı. `DIARY_PHOTO_ENABLED` kapalıyken 404. Başkasının anısı 404. Kota veya 3 sınırı aşılırsa dosya kalmaz |
| GET | `/api/v1/journal/{id}/media/{mediaId}/content` | Sahibin fotoğraf baytı. Kapalıyken, başkasının kaydında ve nesne okunamazsa 404. Herkese açık adres üretilmez |
| DELETE | `/api/v1/journal/{id}/media/{mediaId}` | Sahibin fotoğrafını siler. Kapalıyken ve başkasının kaydında 404 |
| GET | `/api/v1/subscriptions/plans` | Paketler |
| GET | `/api/v1/subscriptions/me` | Abonelik durumu |
| POST | `/api/v1/subscriptions/verify` | Satın alma doğrulama |
| POST | `/api/v1/subscriptions/restore` | Geri yükleme |
| POST | `/api/v1/notifications/devices` | Cihaz bildirimi kaydı |

Forum konu oluşturma gövdesi `{ "categoryId", "title", "body" }` şeklindedir. Ayrıntı yanıtı `notice`, `topic.author.nickname`, `replyCount` ve `likeCount` döner. `notice` metni istemcide ayrıca yazılmaz; `GET /categories` ve konu ayrıntısındaki alan kullanılır.

## API ilkeleri
- DTO ve giriş doğrulaması zorunludur.
- Kullanıcı sahipliği ve rol kontrolü backend'de yapılır.
- Hassas veriler gereksiz yanıtlara eklenmez.
- Standart hata gövdesi `code`, kullanıcıya uygun `message` ve `requestId` içerir.
- Satın alma doğrulaması sunucuda yapılır.
- Sözleşme ve örnekler gerçek implementasyonla senkron tutulur.

Kimlik uçlarında access token `Authorization: Bearer` başlığında taşınır. Query parametresinde token okunmaz. `GET /api/v1/auth/me` ve `POST /api/v1/account/deletion-requests` kullanılmaz. Kullanıcı bilgisi `GET /api/v1/me`, silme talebi `DELETE /api/v1/me` uçundadır. Ayrıntı: `docs/03-architecture/IDENTITY.md`.
