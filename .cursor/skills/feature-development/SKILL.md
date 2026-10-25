---
name: feature-development
description: yonababy'da yeni bir özelliği onaylanmış MVP kapsamı, karar kaydı ve mimariye göre analiz eder, uygular ve doğrular. Özellik geliştirme, ekran, API veya veri modeli değişikliğinde kullan.
---

# Feature Development

Bu akış her görevde okunmaz. Yalnızca yeni veya değişen bir ürün özelliğinde uygulanır. Sürekli kurallar `.cursor/rules/` içindedir.

## Amaç
Özelliği onaylanmış kapsama uygun, güvenli, test edilebilir ve kanonik dokümanlarla uyumlu geliştirmek.

## İş akışı

1. **Yalnızca ilgili bağlamı oku**
   - `AGENTS.md`
   - `docs/15-project-memory/MEMORY.md`
   - `docs/14-decisions/DECISIONS.md`
   - Kapsam için `docs/00-product/PRODUCT_BLUEPRINT.md`; akış gerekiyorsa `docs/02-product/REQUIREMENTS.md`
   - Dokunulan yüzeye göre: `docs/03-architecture/SYSTEM_ARCHITECTURE.md`, `docs/04-domain/DOMAIN_RULES.md`, `docs/05-data/DATABASE_MODEL.md`, `docs/06-api/API_CONTRACT.md`, `docs/07-mobile/MOBILE_SPEC.md`, `docs/08-admin/ADMIN_SPEC.md`, `docs/10-security/SECURITY_PRIVACY.md`
   - Bildirim veya ölçüm etkisi varsa `docs/13-analytics/ANALYTICS_PLAN.md`
   - `docs/` kökündeki kısa özetler (`PRODUCT.md`, `API.md`, `DECISIONS.md` ve benzeri) karar kaynağı değildir.

2. **Kapsamı doğrula**
   - İstek MVP içinde mi ve `docs/14-decisions/DECISIONS.md` ile uyumlu mu.
   - MVP dışı konular açık talep olmadan eklenmez: yapay zekâ, aile/partner katılımı, doğum sonrası ve bebek gelişimi, gebelik planlama, basılı ürün, uzman programı, iş birliği.
   - Çelişen talep varsa belirt; kararı sessizce değiştirme. Yeni karar ancak kullanıcı onayıyla `docs/14-decisions/DECISIONS.md` içine yazılır.

3. **Etkileri çıkar**
   - Kullanıcı akışı ve ekranlar
   - Domain kuralları
   - Veri modeli ve migration ihtiyacı
   - `/api/v1` sözleşmesi
   - Yetki, sahiplik ve gizlilik
   - Bildirim veya analitik etkisi
   - Hata, boş durum ve çevrimdışı davranış

4. **Uygulamayı planla**
   - Modüler monolit korunur. Modüller: Identity, Pregnancy, Content, Journal, Subscription, Notification, Admin, Analytics.
   - En küçük yeterli çözüm. Yeni bağımlılık veya mikroservis ekleme.
   - Depo pnpm workspace monoreposudur: `apps/mobile`, `apps/api`, `apps/admin`, `packages/shared`.
   - Ücretsiz/premium ekran sınırını uydurma; bu sınır `docs/14-decisions/DECISIONS.md` içinde açıktır.
   - Değişecek dosyaları ve testleri belirle.

5. **Geliştir**
   - Domain kuralını UI katmanına gömme.
   - Hafta ve gün hesabını mobil ile backend'de birbirinden farklı iki kurala bölme.
   - API girişlerini doğrula. Kullanıcı verisinde sunucu tarafı sahiplik kontrolü uygula.
   - Hassas veriyi log veya analitik olayına ekleme.

6. **Doğrula**
   - İlgili testleri çalıştır. Çalıştırılamayan testi başarılı gösterme.
   - Gerekirse mobil veya admin akışını doğrula.

7. **Dokümantasyonu güncelle**
   - Gerçek davranışla çelişen numaralı `docs/` dosyasını güncelle.
   - Kök özet dosyalarını karar kaydı gibi genişletme.

## Tamamlama çıktısı
- Değişiklik özeti
- Önemli dosyalar
- Testler ve sonuçları
- Bilinen sınırlar
