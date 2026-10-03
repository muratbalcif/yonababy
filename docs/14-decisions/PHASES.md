# Resmi faz sırası

Bu dosya faz sınırlarının kaynağıdır. Ürün ve teknoloji kararları `docs/14-decisions/DECISIONS.md` içindedir. MVP listesi `docs/00-product/PRODUCT_BLUEPRINT.md` içindedir. Faz numarası bir özelliği MVP dışına çıkarmaz.

| Faz | Ad | Bu fazda kapanır |
|---|---|---|
| 0 | Ürün kapsamı ve teknik kararlar | Ürün tanımı, hedef kullanıcı, değer önerisi, MVP ve MVP dışı, temel akış, teknoloji, mimari, depo, geliştirme standartları, faz modeli, Faz 0 kabul listesi |
| 1 | Tasarım sistemi ve UX/UI | Görsel dil ve ekran deneyimi |
| 2 | Proje altyapısı ve DevOps | CI/CD, beta ve üretim ortamlarının kurulması, dağıtım altyapısı, DevOps araçları |
| 3 | Kimlik ve kullanıcı yönetimi | Misafir bağlama stratejisi, parola sıfırlama sağlayıcısı, gerçek Google doğrulaması, hesaplı kullanıcı davranışı, kimlik cihaz testleri |
| 4 | Gebelik takip modülü | Tarih sınırları, çoklu gebelik kaydı, hafta hesabının sınır durumları |
| 5 | Manevi içerik modülü | Kaynaklı manevi içerik kütüphanesi |
| 6 | Anı defteri | Medya sağlayıcısının seçimi ve entegrasyonu |
| 7 | Admin paneli ve içerik operasyonları | Admin rol modeli, içerik durum sözlüğü, inceleyen modeli, yayın ve onay |
| 8 | Premium ve abonelik | Ücretsiz ve premium ekran sınırı, kesin paket ve fiyat, deneme süresi |
| 9 | Bildirimler ve kişiselleştirme | Push sağlayıcı hesabı, tercih kuralları, zamanlama |
| 10 | Güvenlik, test ve kalite | Veri işleme envanteri, gizlilik ve saklama, güvenlik testleri, IDOR, rate limit doğrulaması, cihaz testleri, performans, çevrimdışı davranış, mağaza satın alma testleri |
| 11 | Beta, lansman ve büyüme | VPS, üretim dağıtımı, üretim veritabanı, üretim yedek provası, beta ve lansman |

Sonraki fazların ayrıntılı kabul listesi o faz açıldığında yazılır. Bu, Faz 0’ı açık bırakmaz.

Faz 1 açıktır. Görsel yön `docs/14-decisions/NUR-DS-001.md` ile seçildi. Tasarım sistemi ve ekranlar doğrulanana kadar bu faz kapanmaz.

Admin paneli geliştirmesi, mobil uygulama tamamlanana kadar bekler. Mevcut içerik ekranı durur; yeni admin işi açılmaz. Mobil sıra `docs/07-mobile/MOBILE_COMPLETION.md` içindedir.

## Faz 0’da bilinçli olarak kapanmayan konular

- Premium MVP’dedir. Kesin ekran sınırı, fiyat ve deneme süresi Faz 8’dedir. 129 TL, 999 TL ve 7 gün hipotez olarak durur. Yeni fiyat üretilmedi.
- Gebelik takibi MVP’dedir. Tek aktif kayıt, nedensiz kapatma ve 0–293 gün ile `Europe/Istanbul` yonababy-PG-001 ile kararlaştı. Kullanıcı saat dilimi ve klinik doğrulanmış tarih Faz 4’te açıktır. Bu faz kapanmaz.
- CI, üretim ortamı, canlı Google, e-posta sağlayıcısı, fiziksel cihaz, admin operasyonu, güvenlik testi ve saklama politikasının uygulanması Faz 0 şartı değildir.

## Faz 0 kabulü

| Kriter | Durum | Kanıt |
|---|---|---|
| Ürün tanımı | Karşılandı | `docs/00-product/PRODUCT_BLUEPRINT.md` vizyon ve ürün sınırları. `docs/14-decisions/DECISIONS.md` ürün yönü |
| Hedef kullanıcı | Karşılandı | Blueprint: gebeliği devam eden anne adayı. Karar kaydı: ilk pazar Türkiye, ilk dil Türkçe |
| Temel değer önerisi | Karşılandı | Bilimsel gebelik takibi ve isteğe bağlı, kaynaklı manevi içerik. Sağlık hizmeti veya dinî otorite değil |
| MVP kapsamı | Karşılandı | Blueprint MVP listesi, dokuz madde |
| MVP dışı kapsam | Karşılandı | Blueprint ve karar kaydı: yapay zekâ, aile, doğum sonrası, gebelik planlama, basılı ürün, uzman programları |
| Temel kullanıcı akışları | Karşılandı | `docs/02-product/REQUIREMENTS.md` kullanıcı akışı |
| Teknoloji kararları | Karşılandı | Kapanışta React Native + Expo idi. Güncel mobil karar yonababy-MB-001. Backend, veri ve admin aynı kaldı |
| Mimari kararları | Karşılandı | Karar kaydı: modüler monolit. `docs/03-architecture/SYSTEM_ARCHITECTURE.md` |
| Repository standardı | Karşılandı | Karar kaydı depo düzeni. Kök `pnpm-workspace.yaml`: `apps/*`, `packages/*`. ESLint, Prettier, `.cursor/rules/` |
| Faz sınırları | Karşılandı | Bu dosyadaki tablo |
| Karar kayıtlarının kaynak hiyerarşisi | Karşılandı | `docs/14-decisions/DECISIONS.md` giriş paragrafı. `docs/DECISIONS.md` yalnızca yönlendirir |

Faz 0 kabulü bu tabloyla kapanır. CI, üretim, canlı Google, canlı e-posta, fiziksel cihaz, admin operasyonu, pentest ve saklama politikasının işletilmesi bu tabloda yoktur. Mobil istemci sonradan yonababy-MB-001 ile değişti. Bu fazı yeniden açmaz.
