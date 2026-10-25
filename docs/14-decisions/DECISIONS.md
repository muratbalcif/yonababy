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
| Mobil | Android: Kotlin + Jetpack Compose. iOS: ayrı native istemci | Onaylandı. yonababy-MB-001. Expo kalkar |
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
| Aile katılımı | Geniş aile yok. Yalnız tek davetli eş | Onaylandı. yonababy-CP-001 |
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
| Gebelik yaşam döngüsü | Kullanıcı başına tek aktif kayıt. Kapatma nedensizdir ve geri alınamaz | Onaylandı. yonababy-PG-001 |
| Günlük içerik seçimi | Kullanıcı ve İstanbul günü başına tek ana atama. Aynı gün değişmez | Onaylandı. yonababy-DL-001 |
| Forum | Devam eden gebelik için rumuzlu topluluk. Misafir okur, hesap yazar | Onaylandı. yonababy-FR-001 |
| Yetki | Rol ve izin ayrıdır. Super-admin bütün izinleri kapsar | Onaylandı. yonababy-AU-001 |

### yonababy-CP-001 — Tek eş paylaşımı

- Durum: Onaylandı
- Karar: Bir gebelik profiline en fazla bir eş bağlanır. Davet ve kabul olmadan erişim yoktur. Paylaşım açıkken gebelik haftası, günlük içerik, yayımlanmış gelişim, anılar ve ortak hatırlatmalar görünür. E-posta, parola, oturum ve hesap ayarları paylaşılmaz. Anne, kardeş ve diğer yakınlar eklenmez. Ayrı izin listesi yoktur.
- Gerekçe: Kullanıcı, geniş aile katılımı yerine tek eşle tam gebelik paylaşımını seçti.

### yonababy-FR-001 — Forum

- Durum: Onaylandı
- Karar: Forum MVP kapsamındadır. Kategori, konu listesi ve konu ayrıntısı belirteç olmadan okunur. Misafir oturumu da salt okunurdur. Konu, yanıt, beğeni ve şikâyet hesap ve rumuz ister. E-posta, görünen ad ve gebelik bilgisi forumda görünmez. Kategoriler devam eden gebeliğe aittir. Lohusalık ve bebek bakımı bu kararla açılmaz. Kaydetme, takip, arama, push, iç içe yanıt ve rozet yoktur.
- Gerekçe: Kullanıcı, ilk forum dilimini bu sınırlarla onayladı.

### yonababy-AU-001 — Merkezi yetki ve super-admin

- Durum: Onaylandı
- Karar: Roller izinlerden ayrıdır. `forum.view` moderasyonu okur. `forum.moderate` gizler, geri açar, şikâyeti sonuçlandırır ve görüntülemeyi de kapsar. `forum.category.manage` kategoriyi yönetir. `permissions.manage` rol atar. `super-admin` izin satırına bağlanmadan bütün mevcut ve sonraki izinleri kapsar. Yazan onaylayamaz ve onaylayan yayımlayamaz kuralları diğer personel için durur; `super-admin` kendi yazdığını onaylayabilir ve onayladığını yayımlayabilir. Kaynak ve tamamlık koşulları super-admin için de durur. Halka açık kayıt veya profil bu rolü veremez. Son super-admin ve kendi rolünü kaldırma durur. Hesap silme tamamlanınca forum satırları kalır, rumuz ve görünen ad anonimleşir.
- Gerekçe: Kullanıcı, forum moderasyonu ve yetki devrini tek merkezden istedi.
- Bağlı kararlar: yonababy-FR-001, yonababy-ID-003. İçerik yetkisi forum yetkisi vermez.

## Açık kalan uygulama ayrıntıları
Bunlar ürün vizyonunu yeniden açmaz. Faz 0 kapanış şartı değildir. Hedef faz `docs/14-decisions/PHASES.md` içindedir.
- Kullanıcı bazlı saat dilimi ve klinik doğrulanmış doğum tarihi. Faz 4. 0–293 gün ve `Europe/Istanbul` yonababy-PG-001 ile sabittir.
- Ücretsiz/premium özelliklerin ekran bazında kesin sınırı. Faz 8. Premium’un MVP’de olması bu kayıtta kapalıdır.
- Fiyat ve paketlerin kullanıcı testi sonucu. Faz 8. Tablodaki 129 TL, 999 TL ve 7 gün hipotezdir.
- İçerik danışmanlarının/inceleyicilerin operasyonel seçimi. Faz 7. Yetki satırı gerçek kullanıcıya bağlanır; kişi ataması bu kayıtla seçilmiş değildir.
- KVKK ve mağaza koşullarına ilişkin yayın öncesi uzman görüşü. Faz 10.
- ERD, OpenAPI şemaları, indeksler, hata kodları ve dağıtım sağlayıcılarının uygulama ayrıntıları. Dağıtım Faz 2 ve Faz 11.

Analiz kaydı şunları kapatmaz; yeni karar üretilmedi:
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

Açık teknik konular: access ve refresh token ayrıntıları, e-postanın her hesap için zorunlu olup olmadığı. iOS’ta üçüncü taraf girişin mağaza kurallarına etkisi ayrıca incelenmeden Apple girişi eklenmez. Apple girişi bu kararda yoktur. Yeni hesaplarda parola ve Google sağlayıcısı yonababy-ID-004 ile Firebase Authentication oldu.

### yonababy-ID-004 — Firebase Authentication

- Durum: Onaylandı
- Karar: Yeni e-posta/parola kaydı, girişi, parola sıfırlama, e-posta doğrulama ve Google ile giriş Firebase Authentication üzerinden yapılır. yonababy kullanıcı kimliği ve API oturumu ayrı kalır. Firebase ID token, Firebase Admin SDK ile doğrulandıktan sonra mevcut access ve refresh token çiftiyle değiştirilir.
- Gerekçe: Kullanıcı, kimlik sağlayıcısı olarak Firebase Authentication’ı ve Google ile e-posta akışlarının tamamlanmasını istedi.
- Teknik etkiler: `IdentityProviderAccount` içine `firebase` sağlayıcısı yazılır. Şema değişmez. Eski parola hash’i Firebase’e aktarılmaz. Eski parola hesabı, doğru parolayla bir kez girişten sonra Firebase hesabı açılır; UID ancak e-posta doğrulandıktan ve oturum açıkken bağlanır. Aynı e-posta tek başına birleştirme gerekçesi değildir.
- Güvenlik ve veri gizliliği etkileri: OAuth istemci sırrı uygulamaya yazılmaz. Web istemci kimliği genel yapılandırmadır. Misafir yükseltmesi aynı kullanıcı kimliğini korur. Başka kullanıcıya ait e-posta veya UID yükseltmeyi ve birleştirmeyi reddeder.
- Bağlı kararlar: yonababy-ID-001, yonababy-ID-002. Konsol adımları `docs/10-security/FIREBASE_AUTH.md` içindedir.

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

## Onaylanan gebelik kararı

### yonababy-PG-001 — Gebelik yaşam döngüsü ve tarih denetimi

- Durum: Onaylandı
- Karar: Bir kullanıcının aynı anda en fazla bir aktif gebeliği olur. Geçmiş kayıtlar kalır. Kapatma neden istemez, kaydı silmez ve yeniden açmaz. Yeni gebelik ayrı kayıttır. `startDate` ile `dueDate` arasındaki 280 gün, 0–293 gün aralığı ve `Europe/Istanbul` takvim günü değişmez.
- Gerekçe: Kullanıcı, kapanış nedenini ve klinik doğrulanmış tarihi toplamadan yaşam döngüsünü ve tarih değişikliği denetimini istedi.
- Teknik etkiler: Aktif kayıt PostgreSQL kısmi benzersiz indeksiyle zorlanır. Kapanış zamanı `closedAt` alanındadır. Tarih değişikliği ve kapatma `AuditLog` notuna yapılandırılmış tarih veya durum bilgisi yazar. Aynı tarih yeniden kaydedilirse denetim yazılmaz. Hesaplama `packages/shared` içindedir.
- Güvenlik ve veri gizliliği etkileri: Yalnız kaydın sahibi kapatır veya tarihi değiştirir. Misafir yükseltmesi kullanıcı kimliğini değiştirmez. Denetim notu tıbbi öykü veya kapanış nedeni taşımaz.
- Bağlı kararlar: yonababy-ID-002. Açık kalanlar: kullanıcı saat dilimi ve klinik doğrulanmış doğum tarihi. Doğum sonrası modülü bu kararla açılmaz.

## Onaylanan mobil karar

### yonababy-MB-001 — Native mobil istemciler

- Durum: Onaylandı
- Karar: Android istemcisi Kotlin ve Jetpack Compose ile yazılır. iOS ayrı bir native istemcidir ve bu kararla birlikte yazılmaz. React Native ve Expo mobil istemci olarak kalmaz.
- Gerekçe: Kullanıcı, Expo’nun kalkmasını ve iOS’un ayrıca native yazılmasını onayladı.
- Teknik etkiler: Uygulama kimliği `com.yonababy.app` iki mağazada da durur. Android kodu `apps/android` altında Gradle ile durur. iOS dili Swift, arayüzü SwiftUI olarak seçildi. İlk kabuk `apps/ios` altındadır; karşılama, ana sayfa ve mevcut API okuması açılır, diğer özellikler sonraki işte yazılır. Yeni iOS ekranları Model, View, ViewModel ve repository olarak ayrılır; ana sayfa ve Bebeğim bu ayrımı kullanır. `apps/mobile` içindeki Expo ağacı, Android istemcisi mevcut akışları açana kadar referans olarak durur ve ardından silinir. API, admin ve `packages/shared` pnpm workspace içinde kalır. Hafta ve gün hesabı `packages/shared` ile API yanıtında kalır; native istemci bu hesabı yeniden yazmaz.
- Güvenlik ve veri gizliliği etkileri: Kimlik, gebelik ve günlük kuralları istemci değişince gevşemez. Oturum belirteci cihazda güvenli depoda durur. Satın alma doğrulaması sunucuda kalır.
- Bağlı kararlar: yonababy-ID-001, yonababy-ID-002, yonababy-PG-001, NUR-DS-001. Faz 0 bu değişiklikle yeniden açılmaz.

## Onaylanan bildirim yönetimi

### yonababy-NT-001 — FCM sınıfı ve operasyon ayarı

- Karar: Firebase hata sınıfı kodda kalır. Geçersiz jeton cihazı pasifleştirir ve bu kural yönetimden kapatılamaz. `INVALID_ARGUMENT` yük hatası yeniden denenmez ve cihazı kapatmaz; jetonun geçersiz olduğu mesajla kesinleşirse cihaz pasifleşir. Deneme tavanı 1–5, gecikmeler 1–1440 dakika, tür anahtarı ve sessiz saat yönetim panelinden değişir. Yönetici türü kapatırsa o tür kimseye gitmez. Kullanıcı tercihi ancak tür açıkken uygulanır.
- Gerekçe: Operasyon gecikmeyi değiştirebilmeli, bozuk jeton veya bozuk istek yeniden denemeyle çoğalmamalı.
- Etkilenen alanlar: Bildirim, yönetim, güvenlik.

### yonababy-NT-002 — Yönetici cihaz gönderimi

- Karar: Yönetici, kayıtlı cihazı görür ve bildirimi cihaz, kullanıcı, seçili cihazlar, platform veya tüm aktif cihazlar için gönderir. Gönderim mevcut bildirim, teslim ve FCM hattına girer. Yönetici türü kapalıysa gönderilmez. `SECURITY` ve `ACCOUNT` dışında kullanıcı tercihi de geçerlidir. Bağlantı bilinen `nur://` yoludur. Jeton yönetim isteğinde ve denetim notunda yer almaz.
- Gerekçe: Hedef seçimi operasyon işidir; teslim kuralı tek yerde kalmalıdır.
- Etkilenen alanlar: Bildirim, yönetim, güvenlik.

### yonababy-NT-003 — Gün içi bildirim saati

- Karar: Yönetici, gün içinde birden fazla `HH:mm` saati tanımlar. Saat `Europe/Istanbul` takvimidir. Tür mevcut bildirim türüdür; yeni tür açılmaz. Gönderim mevcut `publish` hattına girer. Aynı program, kullanıcı ve gün yuvası `deduplicationKey` ile bir kez yazılır. Sessiz saat, geçersiz jeton ve yeniden deneme bu hatta kalır. Kullanıcıya özel saat yoktur.
- Gerekçe: Gün içi saat operasyon işidir. Teslim kuralı ikinci bir FCM yolu açmamalıdır.
- Etkilenen alanlar: Bildirim, yönetim.

## Onaylanan günlük içerik kararı

### yonababy-DL-001 — Günlük içerik seçimi

- Durum: Onaylandı
- Karar: Her kullanıcı için `Europe/Istanbul` takvim gününde tek ana günlük içerik atanır ve o gün değişmez. Gebelik veya kategori tercihi aynı gün atamayı bozmaz. Seçim sırası: hafta ve günü kapsayan tercih edilen kategori, sınır konmamış tercih edilen kategori, genel kategori, sabit varsayılan kayıt. Son 7 günde gösterilen kayıt, alternatifi varken yeniden seçilmez. Sıra öncelik, en eski gösterim ve kimliktir. Bildirim ataması ana atamadan ayrıdır ve kapalı kategoriden seçilmez. Tüm kategoriler kapalıysa genel ve varsayılan içerik ana alanda kalır; tercihler zorla açılmaz.
- Gerekçe: Kullanıcı bu sırayı P0 günlük içerik politikası olarak onayladı.
- Teknik etkiler: Atama `DailyAssignment` satırında kullanıcı, tarih ve amaç için tektir. Misafir sunucudaki kullanıcıdır; ayrı yerel kimlik açılmaz. Hesap yükseltmesi aynı kimliği koruduğu için atama taşınır. Kullanıcı saat dilimi Faz 4’te açıktır; günlük günü İstanbul takvimidir.
- Güvenlik ve veri gizliliği etkileri: Varsayılan metin teşhis, tedavi veya dinî hüküm değildir. Sağlık ve manevi yayın hâlâ kaynak ister.
- Bağlı kararlar: yonababy-ID-002, yonababy-PG-001.
