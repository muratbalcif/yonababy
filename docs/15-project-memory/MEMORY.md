# yonababy — Kısa Proje Belleği

yonababy, Türkiye'deki gebeliği devam eden anne adayları için bilimsel gebelik takibini isteğe bağlı, kaynaklı ve doğrulanmış manevi içerikle birleştiren mobil üründür. Harita: `docs/README.md`. Karar kaydı: `docs/14-decisions/DECISIONS.md`.

## Sabit kapsam
- İlk pazar Türkiye, ilk dil Türkçe.
- MVP: gebelik takibi, haftalık gelişim/bilgilendirme, manevi içerik, günlük içerik, özel anı defteri, favoriler, bildirim tercihleri, premium abonelik, admin paneli.
- MVP dışı: yapay zekâ, aile/partner katılımı, doğum sonrası/bebek gelişimi, gebelik planlama, basılı ürün, uzman programları ve iş birlikleri.

## Teknoloji
React Native + Expo + TypeScript; NestJS REST `/api/v1`; PostgreSQL + Prisma; Next.js admin; modüler monolit. Depo: pnpm workspace (`apps/mobile`, `apps/api`, `apps/admin`, `packages/shared`).

## Ticari model
Temel kullanım ücretsiz, premium ana gelir. 129 TL aylık, 999 TL yıllık ve 7 gün deneme test hipotezidir. Dijital/basılı anı ürünleri sonraki fazdadır.

## Mevcut durum
Ürün adı, paket kapsamı (`@yonababy/*`), uygulama kimliği ve karar kimlikleri yonababy. Identity modülü e-posta/parola, Google belirteci, misafir, yükseltme, açık hesap bağlama, profil, refresh rotasyonu ve silme talebi durumlarını içerir. Talep oluşturma `DELETE /api/v1/me` uçundadır. Yönetici rolü olmadığı için admin talep listesi veri göstermez. Migration dosyaları yalnızca izole `yonababy-pg-test` konteynerine uygulandı. Başka veritabanına uygulanmadı. Google istemci kimliği yoktur. Kimlik akışının cihaz doğrulaması yapılmadı. Haftalık boyut kartı bir Android cihazda test API ile doğrulandı; geçici test kayıtları silindi. Parola sıfırlama token akışı lokal testte sahte e-posta göndericisiyle doğrulanır. Canlı e-posta sağlayıcısı yoktur. Misafir saklama süresi ve yönetici rolü seçilmedi. Otomatik silme ve yetkisiz yönetici ucu yoktur. Çalışma klasörünün adı NUR-Gebelik.

## Sonraki adım
Faz 1 açıktır. Görsel yön NUR-DS-001 yumuşak kildir. Mobil tamamlama sırası `docs/07-mobile/MOBILE_COMPLETION.md` içindedir. Admin geliştirmesi bu sıra bitene kadar bekler. Misafir onboarding ve gebelik haftası 0–41 aynıdır. Aktif gebelik kapatılabilir; kayıt silinmez, neden sorulmaz ve aynı kullanıcıda ikinci aktif satır veritabanında reddedilir (yonababy-PG-001). Faz 4 kapanmaz: kullanıcı saat dilimi ve klinik tarih açıktır. 0–41. haftalar için genel bilgilendirme taslağı vardır; hiçbiri yayımlanmamıştır. Mobil yalnızca `published`, özetli ve kaynaklı notu görür. Ağ yokken kayıtlı oturum silinmez, yeni misafir başlamaz ve oturum bırakma onay ister. Tanıtım slaytları misafir devamına gider. Google yapılandırması yoksa sahte giriş yoktur. Haftalık boyut `Content` üzerinde nullable sütunlardır. Yeni tablo açılmadı. API `size` alanını döndürür. Yayımlanmış ölçü kataloğu yoktur; 0/42 hafta. Kart `size` null ise gizlenir. `timing: unknown` kartı gizler, notu kapatmaz; bu gizleme cihazda denenmedi. Cihaz senaryoları `docs/07-mobile/MOBILE_COMPLETION.md` içindedir. Not ve boyut aynı isteği kullanır. Haftalık gelişim notu kullanıcı ve hafta anahtarıyla saklanır. Boş yayın, eski notu göstermez. Önbellek süresi seçilmedi.
