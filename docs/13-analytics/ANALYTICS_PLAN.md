# Analitik Planı

Analitik, ürün kullanımını ve ticari doğrulamayı ölçmek için kullanılır. Günlük metni, fotoğraf, gebelik notu veya gereksiz hassas veri olay parametresi olarak gönderilmez.

## Olaylar
| Olay | Tetiklenme | Amaç |
|---|---|---|
| onboarding_started | Kurulum başlar | Başlangıç hacmi |
| onboarding_completed | Kurulum tamamlanır | Kurulum dönüşümü |
| home_viewed | Ana sayfa açılır | Temel kullanım |
| pregnancy_week_viewed | Hafta içeriği açılır | Gebelik modülü kullanımı |
| spiritual_content_viewed | Manevi içerik açılır | İçerik etkileşimi |
| content_favorited | İçerik favorilenir | İçerik değeri |
| journal_entry_created | Anı kaydı oluşur | Anı alanı kullanımı |
| paywall_viewed | Premium ekranı açılır | Satın alma ilgisi |
| purchase_started | Satın alma başlar | Satın alma hunisi |
| purchase_completed | Satın alma tamamlanır | Dönüşüm |
| subscription_canceled | Abonelik iptal edilir | Abonelik kaybı |

## Pilot metrikleri
Onboarding tamamlama, ilk gün gebelik modülüne erişim, 7/30 günlük geri dönüş, manevi içerik görüntüleme/favori, anı kaydı oluşturma, bildirim kapatma, premium dönüşümü, iptal, hata ve memnuniyet.

Kullanıcıyla ilişkilendirme ve saklama süreleri gizlilik tasarımına göre sınırlandırılır.

## Android
Ölçüm Firebase Analytics ile gider. Ayrı bir ölçüm sistemi yoktur. Toplama manifestte kapalıdır ve gizlilik ekranındaki Kullanım ölçümü açılmadan olay gönderilmez. Reklam onayı bu anahtarın yerine geçmez. Otomatik ekran raporu kapalıdır; `screen_view` yalnız rota değişince bir kez yazılır.

Gönderilen olaylar: `screen_view`, `onboarding_started`, `onboarding_completed`, `guest_continued`, `sign_up_started`, `sign_up_completed`, `login_completed`, `pregnancy_setup_completed`, `home_viewed`, `pregnancy_week_viewed`, `daily_content_viewed`, `spiritual_journey_opened`, `content_favorited`, `journal_entry_created`, `dhikr_session_started`, `dhikr_session_completed`, `community_opened`, `forum_category_selected`, `forum_topic_created`, `forum_reply_created`, `search_performed`, `notification_opened`, `flow_failed`.

`premium_screen_viewed`, `subscription_started` ve `subscription_completed` tanımlıdır. Abonelik ekranı olmadığı için gönderilmez.

Parametreler ekran adı, ekran sınıfı, akış, sonuç nedeni, kayıt türü, tarih kaynağı (`last_period` veya `due`) ve hedef türüyle sınırlıdır. E-posta, ad, telefon, jeton, parola, mesaj, forum metni, arama metni, gebelik tarihi, hafta numarası ve kullanıcı kimliği gönderilmez. Misafir ile kayıtlı kullanıcı ayrımı yalnız `guest` veya `member` kullanıcı özelliğidir.

DebugView için ölçüm açıkken `adb shell setprop debug.firebase.analytics.app com.yonababy.app` gerekir. Bu komut bu turda çalıştırılmadı.

## Yönetim
`GET /api/v1/admin/analytics` raporu GA4 Data API’den okur. `analytics.view` ister. `GA4_PROPERTY_ID` sayısal özellik kimliğidir. Servis hesabı mevcut `FIREBASE_CLIENT_EMAIL` ve `FIREBASE_PRIVATE_KEY` çiftidir; dosya yolu `GOOGLE_APPLICATION_CREDENTIALS` yedektir. Kimlik istemciye yazılmaz. Eksik yapılandırmada sayı üretilmez. Başarılı cevap 15 dakika önbellekte kalır.
