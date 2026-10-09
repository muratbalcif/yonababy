# Cloudflare Email Service

API’nin kendi gönderdiği e-postalar Cloudflare Email Service REST API kullanır. Varsayılan `CLOUDFLARE_EMAIL_ENABLED=false` olduğu için geliştirme, test ve mevcut üretim bu turda posta göndermez. Bu dosya kurulumu anlatır. Cloudflare hesabında işlem yapılmadı ve üretim gizli anahtarı yazılmadı.

## Hangi postalar buradan gider

- Eş daveti. Kod 6 haneli rastgele sayıdır. E-posta `https://play.google.com/store/apps/details?id=com.yonababy.app` adresini içerir. Gönderim kapalıysa, istek hata verirse, zaman aşımına düşerse veya adres `permanent_bounces` listesindeyse davet kodu bir kez davet edenin yanıtında döner. Cloudflare adresi `delivered` veya `queued` listesine alırsa kod yanıtta dönmez.
- `POST /api/v1/auth/password-reset/request`. Gönderim kapalıyken 503 döner. Açıkken e-posta tek kullanımlık kodu taşır. Herkese açık bir sıfırlama sayfası yoktur.

`delivered` ve `queued`, Cloudflare’ın iletiyi kabul ettiği anlamına gelir. Gelen kutusuna ulaştığı anlamına gelmez. `permanent_bounces` başarısızlıktır. İstek 10 saniye içinde yanıt vermezse zaman aşımı sayılır. Otomatik tekrar yoktur.

## Firebase’de kalan postalar

Android uygulamasındaki e-posta doğrulama ve parola sıfırlama Firebase Authentication şablonlarıyla gider. Bu akış Cloudflare’a taşınmadı. Ayrıntı `FIREBASE_AUTH.md` içindedir.

## Ortam değişkenleri

Değerler yalnız API sürecindedir. `apps/api/.env.example` boş token gösterir. Gerçek token repoya, imaja ve loga yazılmaz.

```dotenv
CLOUDFLARE_ACCOUNT_ID=
CLOUDFLARE_EMAIL_API_TOKEN=
CLOUDFLARE_EMAIL_FROM=noreply@yonababy.com
CLOUDFLARE_EMAIL_ENABLED=false
```

Üretimde `CLOUDFLARE_EMAIL_ENABLED=true` iken hesap kimliği, API tokenı veya gönderen adres boşsa süreç anlaşılır bir yapılandırma hatasıyla açılmaz. Geliştirme ve testte eksik ayar gönderimi kapalı bırakır. `NODE_ENV=test` iken gerçek istek atılmaz.

## Cloudflare tarafında yapılacaklar

1. Gönderen alan adı Cloudflare DNS üzerinde olmalıdır. Alan adı başka bir DNS sağlayıcısındayken Email Service gönderimi açılmaz.
2. Cloudflare panosunda Compute > Email Service > Email Sending > Onboard Domain adımıyla alan adı eklenir. Bu adım geri dönüş için MX, SPF için TXT, DKIM için TXT ve `_dmarc` üzerinde DMARC TXT kayıtlarını yazar. Kayıtlar panelde görünmeden gönderen adres kullanılmaz.
3. `CLOUDFLARE_EMAIL_FROM` bu alan adında bir adrestir. Örnek `noreply@yonababy.com`.
4. API tokenı Account API token olarak oluşturulur. En düşük yetki **Email Sending: Edit**dir. Token repoya konmaz.
5. Dört değişken API ortamına yazılır. Gönderim, alan adı kayıtları ve gönderen adres doğrulanmadan `CLOUDFLARE_EMAIL_ENABLED=true` yapılmaz.

İstek `POST https://api.cloudflare.com/client/v4/accounts/{CLOUDFLARE_ACCOUNT_ID}/email/sending/send` adresine gider. Yetki başlığı `Authorization: Bearer` ve gövde `to`, `from`, `subject`, `html`, `text` alanlarını taşır.
