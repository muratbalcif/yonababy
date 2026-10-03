# Sistem Mimarisi

## Onaylanmış teknoloji yönü
| Katman | Teknoloji | Sorumluluk |
|---|---|---|
| Mobil | Android: Kotlin + Jetpack Compose. iOS: ayrı native istemci | yonababy-MB-001. Expo kalkar |
| Backend | NestJS, REST API | İş kuralları, yetki ve entegrasyon |
| Veritabanı | PostgreSQL + Prisma | İlişkisel veri ve migration |
| Yönetim paneli | Next.js | İçerik ve operasyon yönetimi |
| Medya | S3 uyumlu nesne depolama | Özel medya |
| Bildirim | FCM/APNs altyapısı | Push bildirimleri |
| API dokümantasyonu | OpenAPI | Sözleşme ve entegrasyon |

## Mimari yaklaşım
İlk sürümde mikroservis yerine modüler monolit kullanılır. Modül sınırları korunur; operasyonel karmaşıklık artırılmadan büyüme sağlanır.

## Backend modülleri
- Identity. Ayrıntı: `docs/03-architecture/IDENTITY.md`.
- Pregnancy
- Content
- Journal
- Subscription
- Notification
- Admin
- Analytics

## Katman sınırları
- Controller/transport katmanı HTTP ve doğrulama sınırıdır.
- Uygulama servisleri kullanım senaryolarını yürütür.
- Domain kuralları framework ve UI bağımlılığı taşımaz.
- Repository/veri erişimi domain iş kurallarını dışarı sızdırmaz.
- Yetkilendirme API tarafında zorunludur; yalnızca mobil arayüze güvenilmez.

## Temel entegrasyonlar
Mağaza satın alma doğrulaması, push servisleri, özel medya depolama, hata/performance izleme. Harici servislerin veri paylaşımı ve saklama koşulları güvenlik dokümanına tabidir.
