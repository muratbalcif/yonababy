# Veri Modeli

İlk analizde tanımlanan çekirdek varlıklar:

| Varlık | Önemli alanlar | Amaç |
|---|---|---|
| User | id, email, displayName, avatarUrl, status, createdAt, updatedAt | Hesap. E-posta misafir kayıtta boş kalabilir. Parola bu tabloda değildir |
| IdentityProviderAccount | id, userId, provider, providerSubject, passwordHash, emailVerified | E-posta/parola veya Google kimliği. Parola yalnızca hash olarak durur |
| RefreshSession | id, userId, tokenHash, expiresAt, revokedAt, replacedById | Yenileme oturumu. Düz metin refresh token saklanmaz |
| PasswordResetToken | id, userId, tokenHash, expiresAt, usedAt, createdAt | Parola sıfırlama. Düz metin token saklanmaz. Canlı e-posta sağlayıcısı yoktur |
| AccountDeletionRequest | id, userId, status, requestedAt, completedAt, processedAt, processedBy, internalNote | Silme talebi. Durumlar pending, in_progress, completed, rejected, cancelled. internalNote kullanıcıya dönmez |
| Pregnancy | id, userId, dueDate, startDate, status | Aktif gebelik. Aynı kullanıcıda mevcut aktif satır güncellenir |
| UserPreference | userId, key, enabled | İçerik tercihi. Bildirim kaydı değildir |
| Content | id, title, body, type, status, version, week, summary, babyDevelopment, motherChanges, reviewedAt | Gebelik ve manevi içerik. Haftalık not `week` ile bağlanır. İnceleyen kimliği henüz yoktur |
| ContentSource | id, contentId, sourceType, reference, title, url, organization | Kaynak |
| DailyContent | id, contentId, publishDate | Günlük içerik |
| JournalEntry | id, userId, title, body, mood, createdAt | Özel kayıt |
| JournalMedia | id, entryId, storageKey | Anı medyası |
| Favorite | id, userId, contentId | Favori ilişkisi |
| NotificationPreference | userId, type, enabled, time | Bildirim tercihi |
| Subscription | id, userId, plan, status, expiresAt | Abonelik hakkı |
| PurchaseTransaction | id, subscriptionId, store, transactionId, status | Mağaza işlemi |
| AuditLog | id, actorId, action, createdAt | Yönetim denetimi |

## Veri bütünlüğü
- Kullanıcıya ait kayıtlar kullanıcı sahipliğiyle sorgulanır.
- Favori ve mağaza işlem tekrarları benzersiz/idempotent kurallarla korunur.
- İçerik sürüm ve onay geçmişi tutulur.
- Günlük medyası özel depolamada tutulur.
- Hesap silme; veri türü, yedek ve yasal saklama koşullarını dikkate alan prosedürle uygulanır. İlk sürümde `AccountDeletionRequest` yalnızca talep kaydıdır. Satır silinmez. Operasyonel tamamlama, anonimleştirme ve saklama süresi henüz uygulanmaz.

Kimlik tablolarının ayrıntısı `docs/03-architecture/IDENTITY.md` içindedir. Oradaki süre ve bağlama seçimleri ürün kararı değildir.

Bu model çekirdek başlangıç modelidir. Uygulama seviyesinde kolon tipleri, indeksler, ilişkiler ve kısıtlar Prisma şeması ve migration tasarımında ayrıntılandırılır.

## Alan kurallarının veriye yansıması
`docs/04-domain/DOMAIN_RULES.md` içerik türü, kaynak, inceleyen/onaylayan, sürüm ve yayın tarihinin saklanmasını gerektirir. Kaynak `ContentSource` satırındadır. İnceleyen, onaylayan ve yayın tarihi bu tabloda ayrı kolon değildir; yayın modeli kurulurken bu ihtiyaç karşılanır.

`docs/01-business/BUSINESS_MODEL.md` abonelik kaydının yenileme, iptal, grace period, iade, revoke ve restore ile uyumlu olmasını gerektirir. `Subscription.status` bu ayrımları taşıyabilmelidir. Ekran bazında ücretsiz/premium sınırı karar değildir.
