# yonababy — Proje Kaynak Dokümantasyonu

Bu paket, yonababy için hazırlanan **2 Ekim 2026 tarihli Ürün Gereksinimleri, Yazılım Mimarisi ve Ticari Analiz Dokümanı v1.1** ile sonradan netleştirilen kapsam kararları esas alınarak düzenlenmiştir.

## Kararların ele alınışı
- **Kararlaştırıldı:** Ürün ve teknik yönelim olarak esas alınır; tekrar karar konusu yapılmaz.
- **Test/optimizasyon konusu:** Ürün kararı değil, kullanıcı araştırması veya ölçümle doğrulanacak parametredir.
- **Uygulama ayrıntısı:** Geliştirme sırasında teknik tasarımda kesinleştirilebilir; ürün kapsamını değiştirmez.

## Kesinleşmiş temel yön
- yonababy: bilimsel gebelik takibi ile isteğe bağlı, kaynaklı ve doğrulanmış manevi içeriği birleştiren mobil ürün.
- İlk pazar Türkiye, ilk dil Türkçe.
- MVP odağı gebeliği devam eden anne adaylarıdır.
- Mobil: React Native + Expo + TypeScript.
- Backend: NestJS REST API; PostgreSQL + Prisma.
- Yönetim paneli: Next.js.
- Gelir önceliği: ücretsiz temel deneyim + premium abonelik.
- Yapay zekâ, aile katılımı, doğum sonrası/bebek gelişimi ve basılı ürünler MVP dışındadır.

## Doküman haritası
- `00-product/PRODUCT_BLUEPRINT.md`: vizyon, hedef kitle, kapsam
- `01-business/BUSINESS_MODEL.md`: gelir modeli ve ticari doğrulama
- `02-product/REQUIREMENTS.md`: fonksiyonel gereksinimler ve akışlar
- `03-architecture/SYSTEM_ARCHITECTURE.md`: mimari ve modül sınırları
- `04-domain/DOMAIN_RULES.md`: gebelik, içerik ve günlük kuralları
- `05-data/DATABASE_MODEL.md`: veri modeli
- `06-api/API_CONTRACT.md`: API yüzeyi ve sözleşme ilkeleri
- `06-api/QURAN_FOUNDATION.md`: Kur’an metninin sunucu eşitlemesi
- `06-api/JOURNAL_MEDIA.md`: Anne günlüğü fotoğrafının kapalı altyapısı
- `07-mobile/MOBILE_SPEC.md`: mobil deneyim
- `07-mobile/MOBILE_COMPLETION.md`: mobil tamamlama sırası. Admin bu sıra bitene kadar bekler
- `08-admin/ADMIN_SPEC.md`: yönetim paneli
- `09-design/DESIGN_SYSTEM.md`: deneyim ve görsel ilkeler
- `09-design/UX_FLOWS.md`: mobil ekran envanteri ve akışlar
- `10-security/SECURITY_PRIVACY.md`: güvenlik ve gizlilik
- `10-security/CLOUDFLARE_EMAIL.md`: API e-posta gönderimi
- `11-testing/TEST_STRATEGY.md`: test yaklaşımı
- `12-devops/DEVOPS_RELEASE.md`: ortamlar ve yayın
- `13-analytics/ANALYTICS_PLAN.md`: ölçüm planı
- `14-decisions/DECISIONS.md`: karar kaydı
- `14-decisions/NUR-DS-001.md`: yumuşak kil görsel kimliği
- `14-decisions/PHASES.md`: resmi faz sırası ve Faz 0 kabulü
- `15-project-memory/MEMORY.md`: kısa proje belleği
- `.cursor/rules/`: Cursor proje kuralları
- `.cursor/skills/`: tekrarlanabilir iş akışları

Bu belgeler ilk analizdeki kararları temel alır. Hukuki/uzman incelemesi gerektiren konular, ürün kararlarıyla karıştırılmadan ayrıca belirtilmiştir.

## Kök özetler
`docs/PRODUCT.md`, `docs/DOMAIN.md`, `docs/ARCHITECTURE.md`, `docs/API.md`, `docs/DATABASE.md`, `docs/DECISIONS.md`, `docs/MONETIZATION.md`, `docs/SECURITY.md` ve `docs/ROADMAP.md` erken özettir. Kapsam, karar ve sözleşme için numaralı paket esas alınır. `docs/MEMORY.md` yalnızca `15-project-memory/MEMORY.md` yönlendirmesidir.
