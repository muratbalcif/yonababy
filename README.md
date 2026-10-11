# yonababy

Gebeliği devam eden anne adayları için bilimsel gebelik takibini, isteğe bağlı ve kaynaklı manevi içerikle birleştiren mobil ürünün teknik iskeletidir. Sağlık hizmeti veya dinî otorite değildir.

Ayrıntılı ürün ve mimari kararlar `docs/` altındadır. Bu depo bir pnpm workspace monoreposudur.

## Teknoloji

- Android: Kotlin, Jetpack Compose, Hilt, Retrofit
- iOS: Swift, SwiftUI, Firebase Auth/Messaging, Google Sign-In
- API: NestJS REST, `/api/v1`
- Veri: PostgreSQL, Prisma
- Admin: Next.js, TypeScript
- Tanıtım sitesi: Next.js, TypeScript
- Ortak tipler: `packages/shared`

## Dizin

```text
apps/android   Native Android ve Wear OS uygulaması
apps/ios       Native iOS ve watchOS uygulaması
apps/api       NestJS API
apps/admin     Next.js yönetim paneli
apps/web       Herkese açık tanıtım sitesi
packages/shared
docs           Ürün ve mimari belgeleri
.cursor        Kurallar ve iş akışları
```

`docs/` ve `.cursor/` depo kökünde durur. Ayrı bir iç klasör oluşturulmadı.

## Gereksinimler

- Node.js 22.12+ veya 24. Prisma 7.10 bu hatları belirtir. İskelet Node.js 26.5 üzerinde de derlendi; kurulumda Prisma destek uyarısı çıkabilir.
- pnpm 11
- PostgreSQL, migration uygulanacaksa

## Kurulum

```bash
pnpm install
cp apps/api/.env.example apps/api/.env
cp apps/admin/.env.example apps/admin/.env.local
cp apps/web/.env.example apps/web/.env.local
```

`.env` dosyaları commit edilmez. Örnek değerler gerçek sır değildir. `AUTH_ACCESS_TOKEN_SECRET` en az 32 karakterdir. Örnekteki `dev-only` değeri üretimde reddedilir. `GOOGLE_CLIENT_IDS` boşsa Google girişi başarılı olmaz.

Android yapılandırması `apps/android/gradle.properties` içindedir. iOS, Xcode ile `apps/ios/Yonababy.xcodeproj` üzerinden açılır. iOS Google/Push kurulumu ve cihaz doğrulaması: `apps/ios/INTEGRATION_CHECKS.md`. Kimlik yokken uygulama sahte Google girişi yapmaz.

API, `DATABASE_URL` olmadan açılmaz. Sağlık ucu veritabanına bağlanıp bağlanmadığını söylemez.

## Çalıştırma

```bash
pnpm dev:api
pnpm dev:admin
pnpm dev:web
```

- API: `http://localhost:3001`
- Sağlık: `GET http://localhost:3001/api/v1/health`
- Swagger: geliştirmede `http://localhost:3001/docs`. Üretimde `SWAGGER_ENABLED=true` olmadan kapalıdır.
- Admin: `http://localhost:3000`
- Tanıtım sitesi: `http://localhost:3002`

## Veritabanı

Şema `apps/api/prisma/schema.prisma` içindedir. Kimlik tabloları `docs/05-data/DATABASE_MODEL.md` ve `docs/03-architecture/IDENTITY.md` ile birlikte okunur.

```bash
pnpm --filter @yonababy/api prisma:migrate
pnpm --filter @yonababy/api prisma:deploy
```

`prisma:migrate` çalışan bir PostgreSQL ve `apps/api/.env` içindeki `DATABASE_URL` ister. `20261002100000_init`, `20261002140000_identity` ve `20261002150000_profile_and_deletion_ops` migration dosyaları üretildi. Bir yonababy veritabanına uygulanmadı. Başka bir projenin veritabanına bağlanılmaz.

## Kontroller

```bash
pnpm lint
pnpm typecheck
pnpm build
pnpm --filter @yonababy/api test
pnpm --filter @yonababy/api test:e2e
```

