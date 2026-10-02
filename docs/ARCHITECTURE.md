# Teknik Mimari

> Erken özettir. Kanonik kaynak: `docs/03-architecture/SYSTEM_ARCHITECTURE.md`. Çelişide kanonik kaynak esas alınır.
>
> Çelişki: bu özetteki modül adları (Auth, Users, WeeklyContent, SpiritualContent, Audit) analizdeki modül listesinden farklıdır. Analiz modülleri Identity, Pregnancy, Content, Journal, Subscription, Notification, Admin, Analytics. "Monorepo tercihi açık" ifadesi depo düzeni içindir; modüler monolit kararı bunu kapatmaz.

## Hedef bileşenler
- Mobil istemci: Expo / React Native / TypeScript
- Backend: NestJS REST API
- Veritabanı: PostgreSQL
- ORM: Prisma
- Admin: Next.js / TypeScript
- Bildirim: FCM/APNs adaptörü
- Medya: S3 uyumlu nesne depolama
- Gözlemlenebilirlik: hassas veri içermeyen hata ve performans ölçümleri

## Sorumluluklar
- Mobil: sunum, yerel durum, API istemcisi, izin ve bildirim tercihleri
- API: kimlik, yetki, doğrulama, iş kuralları, abonelik doğrulaması
- DB: kalıcı veri ve ilişkisel bütünlük
- Admin: içerik ve operasyon iş akışı
- Bildirim adaptörü: sağlayıcı ayrıntılarını iş kurallarından ayırma

## Tasarım kuralları
- İş kuralları UI bileşenlerine gömülmez.
- Tarih/hafta hesapları tek ortak domain fonksiyonunda tanımlanır.
- API sözleşmeleri versiyonlama ve geriye uyumluluk ihtiyacı gözetilerek değiştirilir.
- Harici sağlayıcılar adapter/interface arkasında tutulur.
- Asenkron işler idempotent tasarlanır.
- Dağıtım, ortamlar ve monorepo tercihi kesin karar verilene kadar açık konudur.

## Önerilen modüller
Auth, Users, Pregnancy, WeeklyContent, SpiritualContent, Journal, Notifications, Subscription, Admin/Content, Audit.

## Geliştirme ortamı
Ortam değişkenleri `.env.example` içinde örnek isimlerle belgelenir; gerçek sırlar commit edilmez. Yerel kurulum komutları proje iskeleti oluşturulduğunda buraya eklenir.
