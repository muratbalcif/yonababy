# Karar Kaydı

Bu kayıt, yonababy analiz dokümanındaki mevcut kararları ve sonradan netleşen kapsamı bir arada tutar. Aşağıdaki maddeler yeniden karar bekleyen öneriler olarak ele alınmamalıdır.

Kaynak sırası tektir. Onaylı ürün ve teknoloji kararı bu dosyadır. Faz sırası ve Faz 0 kabulü `docs/14-decisions/PHASES.md` içindedir. Numaralı `docs/00`–`docs/15` paketi bu kaydı açıklar. `docs/DECISIONS.md` ve `docs/ROADMAP.md` karar kaynağı değildir. Çelişide bu dosya ve `PHASES.md` geçerlidir.

| Konu | Karar | Durum/not |
|---|---|---|
| Ürün adı | yonababy | Onaylandı |
| Ürün yönü | Bilimsel gebelik takibi + isteğe bağlı doğrulanmış manevi içerik | Temel vizyon |
| İlk pazar | Türkiye | İlk pazar |
| İlk dil | Türkçe | İlk sürüm |
| MVP hedefi | Gebeliği devam eden anne adayları | Gebelik planlama ve doğum sonrası kapsam dışı |
| Mobil | React Native + Expo + TypeScript | Teknoloji yönü |
| Backend | NestJS REST API | Teknoloji yönü |
| Veri tabanı | PostgreSQL + Prisma | Teknoloji yönü |
| Admin | Next.js | İçerik ve operasyon paneli |
| Mimari | Modüler monolit | İlk sürüm; mikroservis değil |
| Ücretsiz/premium | Temel kullanım ücretsiz, gelişmiş değer premium | Gelir kurgusu |
| Gelir önceliği | Premium abonelik | İlk ticari doğrulama |
| Aylık/yıllık fiyat | 129 TL / 999 TL örnek hipotez | Kesin fiyat değil, test edilir |
| Deneme | 7 gün örneği | Koşulları açık ve isteğe bağlı; test konusu |
| Manevi içerik | Kaynaklı, doğrulanmış, isteğe bağlı | Uzman incelemesi |
| Sağlık içeriği | Bilgilendirici; teşhis/tedavi değil | Uzman incelemesi |
| Günlük/medya | Varsayılan özel | Açık paylaşım olmadan paylaşılmaz |
| Yapay zekâ | MVP dışında | Sonraki faz değerlendirmesi |
| Aile katılımı | MVP dışında | Sonraki faz |
| Doğum sonrası/bebek gelişimi | MVP dışında | Sonraki faz |
| Basılı anı ürünü | MVP dışında | Sonraki faz |
| Uzman programları/iş birlikleri | MVP dışında | Sonraki faz |
| Satın alma doğrulama | Sunucu tarafında | Zorunlu teknik ilke |
| Depo düzeni | pnpm workspace monorepo | `apps/mobile`, `apps/api`, `apps/admin`, `packages/shared` |
| Güvenlik/gizlilik | KVKK, veri minimizasyonu, sahiplik kontrolü | Yayın öncesi uzman değerlendirmesi |
| Giriş yöntemleri | E-posta/parola ve Google | Onaylandı. yonababy-ID-001 |
| Misafir kullanım | Hesap açmadan uygulama kullanılabilir | Onaylandı. yonababy-ID-002 |
| Hesap silme | İlk sürümde yalnızca silme talebi | Onaylandı. yonababy-ID-003 |
| Görsel kimlik | Yumuşak kil paleti | Seçildi. NUR-DS-001. Ekranda doğrulama bekliyor |

## Açık kalan uygulama ayrıntıları
Bunlar ürün vizyonunu yeniden açmaz. Faz 0 kapanış şartı değildir. Hedef faz `docs/14-decisions/PHASES.md` içindedir.
- Gebelik tarih hesaplama sınırları, tarih ve saat dilimi davranışı. Faz 4.
- Ücretsiz/premium özelliklerin ekran bazında kesin sınırı. Faz 8. Premium’un MVP’de olması bu kayıtta kapalıdır.
- Fiyat ve paketlerin kullanıcı testi sonucu. Faz 8. Tablodaki 129 TL, 999 TL ve 7 gün hipotezdir.
- İçerik danışmanlarının/inceleyicilerin operasyonel seçimi. Faz 7. Yetki satırı gerçek kullanıcıya bağlanır; kişi ataması bu kayıtla seçilmiş değildir.
- KVKK ve mağaza koşullarına ilişkin yayın öncesi uzman görüşü. Faz 10.
- ERD, OpenAPI şemaları, indeksler, hata kodları ve dağıtım sağlayıcılarının uygulama ayrıntıları. Dağıtım Faz 2 ve Faz 11.

Analiz kaydı şunları kapatmaz; yeni karar üretilmedi:
- Birden fazla eşzamanlı gebelik kaydı.
- Haftalık gelişim durum kodları ve yazan/onaylayan kolonları bu iş için eklendi. Kodlar `docs/08-admin/ADMIN_SPEC.md` içindedir. İnceleyen kişinin kim olacağı hâlâ açık operasyon kararıdır. Örnek tıbbi metin yayımlanmaz.

Kimlik için kapanmamış teknik konular yonababy-ID-001, yonababy-ID-002 ve yonababy-ID-003 altındadır. Bunlar onaylanmış ürün kararı değildir. `docs/03-architecture/IDENTITY.md` içindeki süre, hash parametresi ve hesap bağlama seçimleri geri alınabilir teknik varsayımdır.

## Onaylanan kimlik kararları

### yonababy-ID-001 — Giriş yöntemleri

- Durum: Onaylandı
- Karar: İlk sürümde e-posta/parola ve Google ile giriş desteklenir.
- Gerekçe: Kullanıcı, ilk sürüm kimlik kapsamını bu iki yöntem olarak onayladı.
- Teknik etkiler: Identity modülü her iki yöntemi de karşılar. yonababy kullanıcı kimliği, Google hesap kimliğinden ayrı durur. E-posta/parola yonababy tarafından yönetilir. Parola düz metin saklanamaz. Güvenli parola hash algoritması gerekir. Algoritma adı bu kararda seçilmez.
- Güvenlik ve veri gizliliği etkileri: Parola hash’i hassas kimlik verisidir. Google’dan gelen belirteç ve hesap verisi loglanmaz. Hangi Google kütüphanesinin veya barındırılan kimlik ürününün kullanılacağı onaylanmamıştır.
- Bağlı kararlar: yonababy-ID-002, yonababy-ID-003. Güvenlik satırı: KVKK, veri minimizasyonu, sahiplik kontrolü.

Açık teknik konular: Google OAuth kütüphanesi veya ara sağlayıcı, access ve refresh token ayrıntıları, parola sıfırlama sağlayıcısı, e-posta ile Google hesabının nasıl bağlanacağı, e-postanın her hesap için zorunlu olup olmadığı. iOS’ta üçüncü taraf girişin mağaza kurallarına etkisi ayrıca incelenmeden Apple girişi eklenmez. Apple girişi bu kararda yoktur.

### yonababy-ID-002 — Misafir kullanım

- Durum: Onaylandı
- Karar: Kullanıcılar hesap oluşturmadan misafir olarak uygulamayı kullanabilir.
- Gerekçe: Kullanıcı, hesap açmadan kullanımı ilk sürüme aldı.
- Teknik etkiler: Karşılama akışı misafir devamı ve hesap açmayı birlikte sunar. Misafir gebelik ve günlük verisi tutabilir. Bu verinin korunması, sonradan açılan hesapla ilişkilendirilmesi ve kaybolmaması geliştirme öncesi yazılması gereken gereksinimlerdir. İlişkilendirme stratejisi bu kararda seçilmez.
- Güvenlik ve veri gizliliği etkileri: Misafir gebelik verisi hassas veridir. Hesaplı veriyle aynı minimizasyon ve sahiplik ilkesi geçerlidir. Cihazda veya sunucuda tutmanın şekli ve kayıp riski açık teknik konudur.
- Bağlı kararlar: yonababy-ID-001, yonababy-ID-003. Günlük ve medya varsayılan olarak özeldir.

### yonababy-ID-003 — Hesap silme talebi

- Durum: Onaylandı
- Karar: Hesap silme ilk sürümde yalnızca silme talebi oluşturur. Talep, operasyonel süreçle tamamlanır.
- Gerekçe: Kullanıcı, ilk sürümde fiziksel silme yerine talep kaydını onayladı.
- Teknik etkiler: Talebin oluşturulması, durumunun izlenmesi ve operasyonel tamamlanması ayrı adımlardır. Talep, hesabın silinmesi değildir. `DELETE /api/v1/me` bu kararda talep oluşturma ucu olarak okunur. Tamamlanmamış talep kullanıcı satırını ve bağlı gebelik veya günlük kayıtlarını silmez.
- Güvenlik ve veri gizliliği etkileri: Talep, silinecek veri için niyet kaydıdır. Operasyonel süre ve talepten sonra verinin saklanma süresi onaylanmamıştır. KVKK saklama incelemesi bu süreleri ayrıca belirler.
- Bağlı kararlar: yonababy-ID-001, yonababy-ID-002. Güvenlik satırı: KVKK ve veri minimizasyonu.
