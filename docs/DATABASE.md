# Veri Modeli Taslağı

> Erken özettir. Kanonik model: `docs/05-data/DATABASE_MODEL.md`. Çelişide kanonik model esas alınır.
>
> Çelişki: bu özette `WeeklyContent` ve `SpiritualContent` ayrı varlıklardır. Analiz gebelik ve manevi içeriği `Content` altında, kaynağı `ContentSource` olarak tutar. `ContentReview` analiz tablosunda ayrı varlık değildir; inceleyen/onaylayan ihtiyacı alan kurallarındadır ve kolon karşılığı henüz ayrılmamıştır.

> Nihai şema değildir. Uygulama öncesi ilişkiler, saklama ve indeksler doğrulanmalıdır.

## Önerilen varlıklar
- `User`: kimlik sağlayıcı bağlantısı, e-posta/telefon gibi gerekli hesap alanları
- `UserProfile`: görünen ad, dil, saat dilimi ve tercihleri
- `Pregnancy`: kullanıcı, başlangıç tarihi türü/değeri, durum ve tahmini tarih
- `WeeklyContent`: hafta, dil, başlık, gövde, yayın durumu ve sürüm
- `SpiritualContent`: tür, metin, çeviri, kaynak, inceleme durumu ve sürüm
- `JournalEntry`: kullanıcı, tarih, başlık, içerik, oluşturma/güncelleme zamanı
- `NotificationPreference`: kanal, kategori, sıklık ve izin durumu
- `Subscription`: mağaza/sağlayıcı, ürün, durum, geçerlilik ve doğrulama referansı
- `ContentReview`: içerik, inceleyen, karar, not ve zaman
- `AuditLog`: kritik yönetim ve güvenlik olayları; hassas içerik taşımamalı

## Kurallar
- Tüm kullanıcıya bağlı kayıtlarda sahiplik kontrolü yapılır.
- Tarih alanlarının `date` mi `timestamp` mi olduğu kullanım anlamına göre seçilir.
- Abonelik webhook olayları tekrar gelebileceği için idempotency anahtarı/olay kimliği tutulur.
- Günlük içerikleri varsayılan olarak gereksiz kopyalanmaz ve loglanmaz.
- Silme, anonimleştirme ve yedeklerden silinme politikası ayrıca kararlaştırılır.

## Açık kararlar
Kimlik sağlayıcısı, çoklu gebelik desteği, hesap silme stratejisi, içerik yerelleştirme modeli ve abonelik sağlayıcılarının kesin kapsamı.
