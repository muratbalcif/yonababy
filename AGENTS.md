# yonababy — Proje Hafızası

Kısa giriş. Ayrıntı ilgili `docs/` dosyasındadır. Her görevde tüm dokümanlar ve `.cursor/skills/` yüklenmez.

## Ürün
yonababy, Türkiye'de gebeliği devam eden anne adayları için bilimsel gebelik takibini isteğe bağlı, kaynaklı ve doğrulanmış manevi içerikle birleştiren mobil üründür. Sağlık hizmeti veya dinî otorite değildir. İlk dil Türkçe.

## Onaylanmış teknoloji
- Mobil: Android Kotlin + Jetpack Compose. iOS ayrı native istemci. Expo kalkar. yonababy-MB-001
- API: NestJS REST, `/api/v1`, OpenAPI
- Veri: PostgreSQL + Prisma
- Admin: Next.js + TypeScript
- Medya: S3 uyumlu nesne depolama
- Bildirim: FCM/APNs
- Mimari: modüler monolit

## MVP
Gebelik takibi, haftalık gelişim ve bilgilendirme, isteğe bağlı manevi içerik, günlük içerik, özel anı defteri, favoriler, bildirim tercihleri, ücretsiz temel deneyim, premium abonelik, admin paneli.

MVP dışı: yapay zekâ, aile/partner katılımı, doğum sonrası ve bebek gelişimi, gebelik planlama, basılı ürün, uzman programları ve iş birlikleri.

## Temel kararlar
Ayrıntı: `docs/14-decisions/DECISIONS.md`.

Temel kullanım ücretsizdir; ilk gelir odağı premium aboneliktir. 129 TL aylık, 999 TL yıllık ve 7 gün deneme test hipotezidir. Satın alma sunucuda doğrulanır. Depo düzeni pnpm workspace monoreposudur: `apps/mobile`, `apps/api`, `apps/admin`, `packages/shared`.

## Dokümantasyon
Harita: `docs/README.md`. Yeni geliştirmede yalnızca ilgili dosyalar okunur.

- Kapsam: `docs/00-product/PRODUCT_BLUEPRINT.md`, `docs/02-product/REQUIREMENTS.md`
- Ticari model: `docs/01-business/BUSINESS_MODEL.md`
- Karar: `docs/14-decisions/DECISIONS.md`
- Faz sırası: `docs/14-decisions/PHASES.md`
- Mimari: `docs/03-architecture/SYSTEM_ARCHITECTURE.md`
- Alan: `docs/04-domain/DOMAIN_RULES.md`
- Veri ve API: `docs/05-data/DATABASE_MODEL.md`, `docs/06-api/API_CONTRACT.md`
- Mobil ve admin: `docs/07-mobile/MOBILE_SPEC.md`, `docs/08-admin/ADMIN_SPEC.md`
- Güvenlik: `docs/10-security/SECURITY_PRIVACY.md`
- Bellek: `docs/15-project-memory/MEMORY.md`

`docs/` kökündeki kısa dosyalar erken özettir. Çelişide numaralı paket esas alınır.

## Çalışma
1. İlgili dokümanı ve mevcut kodu incele; olmayan yapı, endpoint veya model uydurma.
2. MVP ve kayıtlı karar dışına çıkma. Çelişkiyi bildir; sessizce değiştirme.
3. Küçük değişiklik yap. Doğrulama, yetki ve testi birlikte ele al.
4. Bitince kısa özet yaz ve `docs/15-project-memory/MEMORY.md` içindeki mevcut durum ile sonraki adımı güncelle.

Sürekli kurallar: `.cursor/rules/`. İş akışları, ilgili işte okunur: `.cursor/skills/feature-development`, `.cursor/skills/content-review`, `.cursor/skills/subscription-flow`.
