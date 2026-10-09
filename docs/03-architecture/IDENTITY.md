# Identity mimarisi

Bu belge ürün kararı değildir. Onaylı kararlar `docs/14-decisions/DECISIONS.md` içindeki yonababy-ID-001, yonababy-ID-002 ve yonababy-ID-003 kayıtlarıdır. Aşağıdaki süre, parametre ve bağlama seçimleri geri alınabilir teknik varsayımdır.

## Kapsam

Identity modülü e-posta/parola, Google girişi, misafir oturumu, oturum yenileme, çıkış ve silme talebini karşılar. Yeni hesaplarda bu kimlik bilgileri Firebase Authentication’dadır (yonababy-ID-004). API, doğrulanmış Firebase ID token’ı mevcut access ve refresh çiftiyle değiştirir. Eski parola hash’i durur ve Firebase’e aktarılmaz. Apple girişi eklenmedi.

Google belirteci `google-auth-library` ile doğrulanır. Bu bir kimlik sağlayıcı ürünü değildir. Doğrulama `GoogleIdTokenVerifier` adaptörünün arkasındadır. `GOOGLE_CLIENT_IDS` boşsa doğrulama başarılı sayılmaz.

## Veri

- `User` yonababy kimliğidir. Misafir kayıtta e-posta boştur. E-posta/parola ve doğrulanmış Google hesaplarında e-posta vardır. Bu, “her hesapta e-posta zorunlu mu” sorusunun ürün kararı değildir.
- `IdentityProviderAccount` yöntemi ayırır. `password` satırında hash vardır. `google` satırında sağlayıcı konusu Google `sub` değeridir.
- `RefreshSession.tokenHash` refresh token’ın SHA-256 özetidir. Düz metin refresh token saklanmaz.
- `AccountDeletionRequest` talebi tutar. Kullanıcıya dönen durumlar `pending`, `in_progress`, `completed`, `rejected` ve `cancelled` olabilir. Bu dilimde kullanıcı `pending` talep oluşturur ve kendi bekleyen talebini iptal edebilir. `in_progress`, `completed` ve `rejected` geçişleri yönetici kimliği olmadığı için uç olarak açılmaz. `internalNote` ve `processedBy` kullanıcı yanıtında yoktur. `completed` yazan bir operasyon ucu yoktur.

İlişkili gebelik, günlük ve favori satırları `userId` ile durur. Yükseltme aynı kullanıcı kimliğini korur. Başka kullanıcının satırları taşınmaz.

## Uçlar

Sözleşme `docs/06-api/API_CONTRACT.md` içindedir. Access token yalnızca `Authorization: Bearer` başlığındadır.

`DELETE /api/v1/me` silme talebi oluşturur. Gövde kabul edilmez. Aynı kullanıcının açık talebi varsa aynı kayıt döner. Başka kullanıcı adına talep oluşturulamaz.

## Parola

Algoritma Argon2id’dir. Varsayılan parametreler `ARGON2_MEMORY_KIB=19456`, `ARGON2_TIME_COST=2`, `ARGON2_PARALLELISM=1`. Test ortamı bu değerleri düşürebilir. Üretimde örnek dosyadaki varsayılanlar kullanılmalıdır. Parola düz metin saklanmaz ve loglanmaz.

Parola en az 12 karakterdir, en fazla 128 karakterdir ve harf ile rakam içerir. E-posta ile aynı olamaz. Bilinmeyen kullanıcı ile hatalı parola aynı `invalid_credentials` yanıtını verir. Kayıt çakışması e-posta adresini mesajda tekrarlamaz.

Giriş denemesi e-posta anahtarıyla sınırlanır. Başarılı giriş sayacı temizler. Kayıt, giriş, Google ve misafir uçları ayrıca IP, metot ve yol anahtarıyla sınırlanır. Bu ikinci sayaç başarılı istekleri de sayar. Refresh ve çıkış bu IP sayacında değildir. Sayaç süreç belleğindedir. Birden fazla API kopyasında ortak sayaç yoktur. Redis veya başka bir paylaşılan sayaç bu depoda yoktur ve eklenmedi.

Paylaşılan sayaç için üç seçenek durur. Karar verilmeden kod yazılmaz.

- API’nin önündeki tek giriş noktası, kimlik uçlarına IP başına limit koyar. Hesap anahtarını görmez. Ek servis gerekmez. Birden fazla giriş noktası varsa limit bölünür.
- Postgres tablosu mevcut veritabanını kullanır. Ek servis yoktur. Her deneme yazma üretir. Kimlik veritabanı kesilince limit de kesilir.
- Redis veya eşdeğeri IP ve e-posta anahtarını kopyalar arasında paylaşır. Ayrı servis, ağ, yedekleme ve sır yönetimi ekler. Maliyet ve operasyon kararı olmadan bağımlılık eklenmez.

## Firebase

`POST /api/v1/auth/firebase` anonimdir. Gövde `idToken` ve yeni hesapta `displayName` taşır. UID `IdentityProviderAccount.provider = firebase` satırına yazılır. Google ile açılan Firebase kullanıcısında ek `google` satırının konusu `firebase:{uid}` olur; bu, eski Google `sub` değeriyle karışmaz. Ad yoksa ve UID kayıtlı değilse `409 registration_required` döner, kullanıcı açılmaz. Aynı e-posta başka kullanıcıdaysa `409 google_account_not_linked` döner ve ikinci kullanıcı açılmaz. Misafir `method: firebase` ile aynı kullanıcıya yükselir. Başka e-posta veya UID `upgrade_rejected` olur. Oturum açıkken `POST /api/v1/auth/link-firebase` yalnızca doğrulanmış ve bu hesabın e-postasıyla aynı olan UID’yi bağlar. Çıkış yonababy yenileme oturumunu kapatır ve istemci Firebase oturumunu da kapatır. Silme talebi Firebase kullanıcısını silmez. Ayrıntılı konsol adımları `docs/10-security/FIREBASE_AUTH.md` içindedir. FCM gönderim yolu değişmedi.

## Google

Backend issuer, audience, imza ve süreyi kütüphane doğrulamasına ek olarak issuer kontrolüyle ele alır. E-posta doğrulanmamışsa hesap açılmaz veya bağlanmaz. Eşleşme önce Google `sub` değerine bakar. Aynı e-posta başka kullanıcıdaysa hesaplar birleştirilmez.

## Misafir

Misafir sunucuda `User` satırıdır. Oturumu kayıtlı kullanıcıyla aynı access ve refresh token modelindedir. Yükseltme, e-posta/parola veya Google kimliğini bu satıra ekler. İşlem tek transaction içindedir. Aynı kimlik bilgisiyle tekrar çağrı yeni kullanıcı açmaz.

E-posta veya Google konusu başka kullanıcıya aitse yükseltme reddedilir. Misafir oturumundan var olan bir hesaba giriş, misafir verisini o hesaba taşımaz. Veri silinmez. Bu taşıma ürün kararı olarak seçilmemiştir.

Misafir verisinin saklama süresi ve otomatik temizleme uygulanmaz. Karar yoktur.

## Oturum

Analiz dokümanında access ve refresh süresi yoktur. Varsayılanlar `AUTH_ACCESS_TOKEN_TTL_SECONDS=900` ve `AUTH_REFRESH_TOKEN_TTL_SECONDS=2592000`. Refresh kullanıldığında eski kayıt iptal edilir ve yenisinin kimliği `replacedById` alanına yazılır. İptal edilmiş ve yerine yenisi üretilmiş bir refresh tekrar kullanılırsa o kullanıcının açık oturumları iptal edilir. Çıkış, sunulan refresh kaydını iptal eder. Access token, bağlı oturum iptal edilmişse kabul edilmez.

Mobil native tarafta tokenlar `expo-secure-store` içindedir. AsyncStorage kullanılmaz. Web dışa aktarımı ürün istemcisi değildir. Tokenlar orada kalıcı yazılmaz.

## Silme talebi

Talep oluşturma, durumun okunması ve operasyonel tamamlama ayrıdır. Bu dilim yalnızca oluşturma ve sahibinin kendi talebini görmesini yapar. Hesap, gebelik, günlük ve yedek silinmez. Anonimleştirme yoktur. Operasyonel süre ve saklama süresi uygulanmaz. Bunlar KVKK incelemesine bağlı operasyonel konulardır.

## Test

Kimlik testleri bellek içi kimlik deposu ve sahte Google doğrulayıcı kullanır. Gerçek Google hesabı ve gerçek kullanıcı verisi gerekmez. `GOOGLE_CLIENT_IDS` boşken gerçek doğrulayıcı başarılı sonuç üretmez.

`YONABABY_TEST_DATABASE_URL` verilirse `identity.postgres.e2e-spec.ts` aynı HTTP akışını Prisma deposuyla çalıştırır. Bu adres yoksa dosya atlanır ve PostgreSQL doğrulaması yapılmış sayılmaz.

## Parola sıfırlama

Token üretimi, SHA-256 saklama, tek kullanım ve süre kontrolü kodda vardır. `CLOUDFLARE_EMAIL_ENABLED` kapalıyken `EmailSender` yapılandırılmamış sayılır ve `POST /api/v1/auth/password-reset/request` kayıtlı ve kayıtsız adres için aynı `503 email_not_configured` yanıtını verir. Açıkken ve hesap, token ve gönderen adres doluyken kod Cloudflare Email Service ile gider. Herkese açık sıfırlama sayfası yoktur; e-posta tek kullanımlık kodu taşır. Android uygulamasındaki doğrulama ve parola sıfırlama mailleri Firebase Authentication şablonunda kalır. Testler sahte gönderici kullanır. Otomatik tekrar yoktur. Üretim gönderimi bu turda açılmadı.

`PASSWORD_RESET_TTL_SECONDS` varsayılanı 1800 saniyedir. Bu bir ürün kararı değildir. Başarılı onay yeni parolayı yazar ve kullanıcının açık oturumlarını iptal eder. Google ile açılmış ve parola satırı olmayan hesap bu uçla parola kazanmaz.

Oturum açıkken parola değiştirme `POST /api/v1/auth/password` uçudur. Mevcut parola doğrulanır. Yeni parola aynı politikadadır. Başarı diğer yenileme oturumlarını kapatır, bu istemciye yeni çift verir ve `account_password_changed` audit satırı yazar. Not parola veya token içermez. Parola kimliği yoksa 409 `password_unavailable` döner; bu uç parola oluşturmaz. Yanlış mevcut parola 401 `invalid_credentials` olur. Kullanıcıya tüm cihazlardan çıkış diye ayrı bir uç yoktur.

API göndericisi `CloudflareEmailSender`dır. Kurulum `docs/10-security/CLOUDFLARE_EMAIL.md` içindedir. Token repoya yazılmaz. Gönderim kapalıyken canlı gönderim doğrulanmış sayılmaz.

## Misafir saklama

Misafir hesap `User` satırıdır. Yükseltme aynı kimliği parola veya Google ile kalıcı hesaba bağlar. Başka hesabın e-postası veya Google konusu kullanılırsa yükseltme reddedilir ve veri taşınmaz. Saklama süresini belirleyen bir karar veya yapılandırma yoktur. Otomatik silme yoktur. Süre seçilmeden silme işi yazılmaz.

## Yönetici silme operasyonu

Uygulanmadı. Admin uygulamasında kimlik doğrulama ve rol yoktur. Talep listesi açan bir uç eklenmedi.

Rol kararı onaylandıktan sonra önerilen akış:

- Yönetici, mobil kullanıcı oturumundan ayrı kimlikle girer. Kullanıcı access token’ı bu işe yetmez.
- En az bir silme operatörü rolü liste, detay ve durum değişikliğini görür. Başka admin işlerine açılmaz.
- Liste yalnız `pending` ve `in_progress` kayıtları sayfalar. Detay `internalNote` içerir. Bu alan kullanıcı yanıtında kalmaz.
- Durum geçişi `pending` iken `in_progress`, `rejected` veya kullanıcının kendi iptali olabilir. `in_progress` yalnız `completed` veya `rejected` olur. Kullanıcı `pending` dışında iptal edemez.
- `processedBy` işlem yapan yöneticinin kimliği, `processedAt` işlem anıdır. Audit kaydı eylem, aktör ve talep kimliğini tutar. Not düz metin parola veya token içermez.
- `completed` hesap satırını silmez. Anonimleştirme, yedekten kaldırma ve saklama süresi hukuk kararıdır. Bu karar yokken otomatik silme yoktur.

## Manuel doğrulama

Google girişi, fiziksel cihaz ve SecureStore adımları `docs/03-architecture/IDENTITY_MANUAL_CHECKS.md` içindedir. Bu adımlar kimlik bilgisi veya cihaz olmadan geçilmiş sayılmaz.

## Ortam

API örnekleri `apps/api/.env.example` içindedir. Mobil Google istemci kimlikleri `apps/mobile/.env.example` içindedir. Değerler repoya konmaz. iOS’ta Google girişi sunulursa mağaza kuralı Apple girişi gerektirebilir. Bu incelenmeden Apple girişi eklenmez.
