---
name: subscription-flow
description: yonababy ücretsiz ve premium erişimini, mağaza satın almayı, sunucu tarafı doğrulamayı, restore ve abonelik durumlarını kayıtlı ticari kararla geliştirir. Abonelik, satın alma, entitlement veya restore işlerinde kullan.
---

# Subscription Flow

Bu akış her görevde okunmaz. Abonelik veya satın alma işinde uygulanır.

## Kayıtlı ticari çerçeve
Kaynak: `docs/01-business/BUSINESS_MODEL.md` ve `docs/14-decisions/DECISIONS.md`.

- Temel kullanım ücretsizdir; premium ek değer sunar. İlk gelir odağı premium aboneliktir.
- 129 TL aylık, 999 TL yıllık ve 7 günlük deneme kesin koşul değildir; test hipotezidir.
- 3, 6 veya 9 aylık paketler karar değildir. Analizde araştırma konusu olarak geçer.
- Ekran bazında ücretsiz/premium sınırı kararlaştırılmamıştır; yeni sınır uydurma.
- Paket, fiyat, deneme ve yenileme koşulları satın alma öncesinde açıkça gösterilir.
- Premium hakkı istemci beyanına dayanmaz.
- Dijital veya basılı anı ürünleri, uzman programları ve iş birlikleri MVP geliri değildir.

## Kaynak dokümanlar
- `docs/06-api/API_CONTRACT.md`
- `docs/05-data/DATABASE_MODEL.md`
- `docs/07-mobile/MOBILE_SPEC.md`
- `docs/10-security/SECURITY_PRIVACY.md`
- `docs/11-testing/TEST_STRATEGY.md`

Kök `docs/API.md` ve `docs/MONETIZATION.md` bu akışın sözleşmesi değildir.

## İş akışı

1. **Sözleşmeyi incele**
   - `GET /api/v1/subscriptions/plans`
   - `GET /api/v1/subscriptions/me`
   - `POST /api/v1/subscriptions/verify`
   - `POST /api/v1/subscriptions/restore`
   - Uygulama kodu yoksa sözleşmeyi esas al. Listede olmayan endpoint ekleme.

2. **Planları göster**
   - Plan adı, fiyat, para birimi, dönem ve deneme bilgisini mağaza veya konfigürasyon verisiyle uyumlu sun.
   - Otomatik yenileme ve iptal bilgisini satın alma öncesinde göster.
   - Test hipotezini kesin ticari karar gibi sabitleme.

3. **Satın alma başlat**
   - Mağaza satın alma akışını kullan.
   - İşlem kimliği ve doğrulama verisini backend'e ilet.
   - Makbuz ve token verilerini loglama.

4. **Sunucu tarafında doğrula**
   - Mağaza işlemini sunucuda doğrula.
   - Kullanıcı, ürün, işlem ve abonelik durumunu eşleştir.
   - Tekrarlayan bildirim ve istekleri idempotent işle.
   - Doğrulama başarısızsa premium hakkı verme.

5. **Abonelik durumlarını yönet**
   - Analizde adı geçenler: yenileme, iptal, grace period, iade, revoke, restore. Deneme, kayıtlı hipotezdir.
   - Bu akışta ayrıca aktif, süresi dolmuş ve doğrulanamayan veya bekleyen işlem ayırt edilir.
   - Liste kesin veritabanı enum'u değildir. `Subscription.status` bu ayrımları taşıyabilmelidir.

6. **Restore ve senkronizasyon**
   - Restore, backend doğrulamasıyla tamamlanır.
   - Mağaza bildirimi entitlement durumunu günceller.
   - Arayüz son doğrulanan durumu ve gerekli aksiyonu gösterir.

7. **Test et**
   - Başarılı satın alma, başarısız veya iptal edilen satın alma, tekrarlanan işlem
   - Restore, yenileme, iptal ve süre sonu, iade veya revoke
   - Ağ kesintisi ve gecikmiş mağaza bildirimi
   - Başka kullanıcıya ait işlem
   - İstemcide sahte premium durumu

## Tamamlama çıktısı
- İstemci ve backend akışları
- Durum geçişleri
- Güvenlik ve idempotency kontrolleri
- Test sonuçları
- Mağazada manuel doğrulama gerektiren adımlar
