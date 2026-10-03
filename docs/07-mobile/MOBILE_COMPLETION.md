# Mobil tamamlama planı

Bu dosya mobil iş sırasını tutar. Faz sınırları `docs/14-decisions/PHASES.md` içindedir. Ürün kararları `docs/14-decisions/DECISIONS.md` içindedir. Admin paneli geliştirmesi bu sıra bitene kadar bekler. Mevcut admin içerik ekranı durur; yeni admin işi bu plandan açılmaz.

Son commit `43632d9` gebelik kapatma ve denetim kaydını içerir. Çalışma ağacı bu plandan önce temizdi. Klinik tarih eklenmedi. Hafta hesabı `packages/shared` içinde ve `Europe/Istanbul` takvim günündedir.

## Envanter

Durumlar kod ve testlere göredir. Gerçek cihaz doğrulaması yoktur.

| Özellik | Durum | Kanıt | Test |
|---|---|---|---|
| Onboarding | Kısmen tamamlandı | `setup-screen.tsx`, `onboarding-screen.tsx`. Tanıtım misafire gider. Tarih ve tercihler sunucuya yazılır. Bildirim izni istenmez | `identity-rules.spec.ts`, `date-picker.spec.ts`. Cihaz yok |
| Misafir kullanım | Kısmen tamamlandı | `guest-intro-screen.tsx`, `sessionDestination`. Yükseltme aynı kullanıcı kimliğini korur. Başarısız yükseltme misafiri silmez | `identity-rules.spec.ts`, API `upgrade-guest` testleri. Cihaz yok |
| E-posta/parola | Kısmen tamamlandı | `credentials-screen.tsx`, `/login`, `/register`. Bağlantı, kimlik ve sunucu hataları ayrılır. İstek sürerken ikinci gönderim kapalıdır | `identity-rules.spec.ts`. Canlı posta yok |
| Google ile giriş | Kısmen tamamlandı | `google-continue.tsx`. Yapılandırma yoksa sahte giriş yoktur. İptal hata durumu açmaz | Kural testleri. Gerçek Google hesabı yok |
| Gebelik tarihi ve hafta | Kısmen tamamlandı | Paylaşılan hesap. Kapatma `close-pregnancy-panel.tsx`. Denetim API’de. Klinik tarih yok | API gebelik testleri ve `close-pregnancy.spec.ts`. Onay ekranı cihazda açılmadı |
| Ana sayfa | Kısmen tamamlandı | `home-screen.tsx`. Aktif hafta veya “Tarihini eklediğinde”. Dört kart metin yer tutucudur | Kapatma kopyası testli. Ekran cihazda doğrulanmadı |
| Haftalık gelişim | Kısmen tamamlandı | `week-screen.tsx`, `week-summary.tsx`. Yalnız yayımlanmış ve kaynaklı not. Boş, çevrimdışı ve sunucu hatası ayrıdır. Tekrar deneme vardır. Önbellek kullanıcı ve haftaya göredir. Boyut kartı nottan bağımsızdır ve yayımlanmış kaynaklı ölçü yoksa gizlenir | `week-view.spec.ts`, `week-size.spec.ts`. Boyut kartı Samsung SM-A536E üzerinde test API ile doğrulandı. Yayımlanmış gelişim notu yok |
| Manevi içerik | Kısmen başladı | Android kütüphanesi `GET /api/v1/content` ile yayımlanmış ve kaynaklı metni okur. Taslak gösterilmez. Favori uç yoktur | `SpiritLibraryTest`, API `content.spec.ts` |
| Anı defteri | Metin kayıtları var | Fotoğraf yok. Medya sağlayıcısı seçilmedi | Liste, oluşturma, ayrıntı, düzenleme, silme |
| Bildirimler | Henüz başlamadı | İzin istenmez. Push sağlayıcısı seçilmedi | Onboarding izni istemez, API testi var |
| Premium | Henüz başlamadı | Ekran yok. Ücretsiz/premium sınırı ve mağaza ürünü karar değil | Yok |
| Profil ve ayarlar | Kısmen tamamlandı | `profile-screen.tsx` görünen ad, çıkış, hesap oluşturma ve Google bağlama. Ayarlar ekranı yok | Yok |
| Hesap silme | Kısmen tamamlandı | `deletion-screen.tsx` talep oluşturur ve iptal eder. Talep silme değildir. Yönetici işleme admin beklerken durur | API kimlik testleri. Cihaz yok |
| Hata ve çevrimdışı | Kısmen tamamlandı | Oturum açılışında ağ yoksa token durur ve tekrar deneme çıkar. Hafta notu, hata veya çevrimdışıyken aynı kullanıcının kayıtlı notunu gösterir | `identity-rules.spec.ts`, `week-view.spec.ts`. Cihaz yok |
| Erişilebilirlik | Kısmen tamamlandı | Karşılama, tarih, sekme ve düğmelerde etiket var. Dinamik yazı boyutu ve ekran okuyucu turu yok | Renk kontrastı `tokens.spec.ts` |
| Android release | Henüz başlamadı | Paket `com.yonababy.app`, sürüm `0.0.0`. EAS ve imza akışı yok | Yok |

## Fazların mobil karşılığı

| Faz | Mobil durum |
|---|---|
| 0 | Kapandı. Kapsam ve teknoloji kararı durur |
| 1 | Açık. Yumuşak kil seçildi. Ekranların cihaz doğrulaması yok |
| 2 | Mobil yayın altyapısı yok |
| 3 | Kimlik kodu var. Canlı Google, e-posta sağlayıcısı, misafir saklama süresi ve cihaz testi açık |
| 4 | Hafta hesabı, tek aktif kayıt, nedensiz kapatma ve tarih denetimi kodda. Saat dilimi ve klinik tarih açık. Faz kapanmaz |
| 5 | Android boş kütüphane ekranı var. Yayımlanmış dua, ayet veya kısa içerik yok |
| 6 | Anı defteri yok. Medya sağlayıcısı seçilmedi |
| 7 | Admin beklemeye alındı. Mobil hafta notu yayımlanmış içeriği okur |
| 8 | Premium ekranı yok. Ekran sınırı ve fiyat hipotezi karar değil |
| 9 | Bildirim yok |
| 10 | Güvenlik, erişilebilirlik ve cihaz testi açık |
| 11 | Beta ve release yok |

## Sıra

1. Kimlik ve gebelik akışını uçtan uca tamamla. İlk dilim: çevrimdışı açılışta kayıtlı oturumu koru ve tekrar dene.
2. Haftalık gelişim hata ve çevrimdışı durumunda tekrar deneme.
3. Manevi içerik. Kaynaklı ve yayımlanmış metin olmadan ekran açılmaz.
4. Anı defteri. Medya sağlayıcısı seçilmeden depolama uydurulmaz.
5. Premium. Ekran sınırı ve mağaza ürünü kararından sonra.
6. Bildirimler. İzin, onboarding dışında ve sağlayıcı seçiminden sonra.
7. Profil, ayarlar ve hesap yönetimi. Silme talebi durur. Yönetici işleme admin beklerken açılmaz.
8. Erişilebilirlik, performans ve Android beta. Sürüm `0.0.0` release sayılmaz.

## Açık kararlar

Bunlar varsayımla kapanmaz:

- Kullanıcı saat dilimi ve klinik doğrulanmış doğum tarihi.
- Canlı Google istemci kimliği.
- Parola sıfırlama e-posta sağlayıcısı.
- Misafir saklama süresi.
- Ücretsiz ve premium ekran sınırı, kesin fiyat.
- Anı medyası sağlayıcısı.
- Push sağlayıcı hesabı.
- Manevi metnin uzman incelemesi ve yayını.
- Haftalık not önbelleğinin geçerlilik süresi. Başarılı not, aynı kullanıcı ve hafta için yeni başarılı yanıt gelene kadar durur. Boş yanıt o kaydı siler. Süre seçilmedi.
- Haftalık boy, ağırlık ve benzetme için doğrulanmış kaynak ve yerel illüstrasyon. 0–41 haftanın hiçbiri tamamlanmış sayılmaz. Örnek ölçü yazılmaz.

## Kimlik ve onboarding durumu

| Akış | Kod | Otomatik test | Gerçek cihaz | Harici sağlayıcı |
|---|---|---|---|---|
| Tanıtım ve misafir devam | Tamamlandı | `introDestination` ve `sessionDestination` | Doğrulanmadı | Gerekmez |
| Gebelik tarihi ve tercihler | Tamamlandı | Tarih sınırları `date-picker.spec.ts` | Doğrulanmadı | Gerekmez |
| Misafir yükseltme | Tamamlandı | API `upgrade-guest` testleri. Başarısız istek oturumu değiştirmez | Doğrulanmadı | Gerekmez |
| E-posta/parola | Tamamlandı | Form ve hata ayrımı `identity-rules.spec.ts` | Doğrulanmadı | Canlı e-posta bekliyor |
| Google | Kod var, sahte başarı yok | İptal, hata ve e-posta eşleştirme | Doğrulanmadı | İstemci kimliği bekliyor |
| Çevrimdışı kayıtlı oturum | Tamamlandı | Token tutulur, yeni misafir başlamaz, bırakma onay ister | Doğrulanmadı | Gerekmez |
| Oturum yenileme | Tamamlandı | Süresi dolmuş oturum bir kez yenilenir. Bağlantı hatası yenileme başlatmaz | Doğrulanmadı | Gerekmez |
| Hesap silme talebi | Tamamlandı | API talep testleri | Doğrulanmadı | Yönetici işleme admin beklerken durur |

## Haftalık boyut durumu

| Akış | Kod | Otomatik test | Gerçek cihaz | İçerik |
|---|---|---|---|---|
| Boyut kartı | Tamamlandı. API `size` null ise gizlenir | `week-size.spec.ts` | Samsung SM-A536E. Aşağıdaki senaryolar | 0/42 hafta. Kaynaklı katalog yok. Test kayıtları silindi |
| Ölçü türü ve kaynak kuralı | Tamamlandı | Yayımlanmamış, kaynaksız ve `timing: unknown` gizlenir | `timing: unknown` cihazda denenmedi | Uzman incelemesi yok |
| Görsel | Yerel anahtar ve metin yedeği | Eksik görsel yedeği testli | Çözülemeyen anahtarda tam metin yedeği görüldü | Haftalık illüstrasyon yok |
| Admin yayın | Yazılmadı | Yok | Yok | Alanlar `ADMIN_SPEC.md` içinde. Ekran yok |

## Haftalık boyut cihaz doğrulaması

Samsung SM-A536E, Expo Go, `adb reverse` ile test API (`127.0.0.1:55432`). Taklit API ve yerel ölçü kataloğu kullanılmadı. Geçici `week_size` satırları `test-nesne-cihaz` ve `test-nesne-eksik` adlarıyla, kaynak metni “Test ortami kaydi” olacak şekilde yalnızca test veritabanına yazıldı. Doğrulama bitince kaynak ve içerik satırları silindi. `week_size` sayısı 0. Kullanıcının gebeliği duruyor.

| Senaryo | Sonuç | Nasıl |
|---|---|---|
| Geçerli yanıtta kart | PASS | Test API, 15. hafta |
| Benzetme ve boy | PASS | Test API. “test-nesne-cihaz”, 16,5 cm, baş-topuk |
| Ağırlık varsa | PASS | Test API. 300 g |
| Ağırlık eksik veya geçersiz | PASS (eksik). Geçersiz ağırlık cihazda BLOCKED | Eksik ağırlık 16. haftada gizlendi; boy 2,5 cm kaldı. Geçersiz ağırlık CHECK ile yazılamadı; birim test karşılıyor |
| `size: null` | PASS | Test API, 14. hafta. Kart yok, notun boş hali duruyor |
| `timing: unknown` | BLOCKED | Cihazdaki tek hesapta aktif gebelik var. Kartın gizlenmesi birim testte. API bu durumda `size` döndürmeye devam eder |
| Hafta değişince eski kart yok | PASS | Test API. 16, 15 ve 14. hafta ayrı ayrı bakıldı |
| Not yüklenirken veya hata verince kart bağımsız | PASS | Not yokken kart göründü. API kapalıyken not “Bağlantı yok” oldu, eski kart kalmadı. API açılınca tek istek kartı geri getirdi |
| Görsel anahtarı çözülemezse metin yedeği | PASS | Test API. “Görsel yok. Benzetme metinle gösterilir: test-nesne-cihaz” |
| Küçük ekranda taşma yok | PASS | Genişlik 720 dp’ye indirildi. Metin alt satıra geçti, yatay kaydırma olmadı. Fiziksel boyut 1080x2400’e alındı |
| Ekran okuyucu | PASS | TalkBack düğümü kartın tam etiketini verdi. Ses kaydı alınmadı. TalkBack kapatıldı; Voice Access eski halinde |

Not ve boyut aynı hafta isteğini paylaşır. Çakışan oturum yenilemeleri tek yenilemede birleşir. Bu, yenileme belirtecinin ikinci kullanımında tüm oturumların düşmesini engeller.

## Android’e taşınan akışlar

`apps/android` Hilt ve MVVM ile Expo’da açılmış akışları taşır. `./gradlew test assembleDebug` geçer. Cihaz doğrulaması bu derleme için yapılmadı. Expo ağacı durur.

| Expo akışı | Android |
|---|---|
| Karşılama, çevrimdışı oturum, oturumu bırakma | Var |
| Tanıtım slaytları, misafir devam | Var |
| Giriş, kayıt, misafir yükseltme, parola sıfırlama | Var. Google yapılandırılmadı; sahte giriş yok |
| Kurulum: tarih ve içerik tercihleri | Var. Tarih `YYYY-AA-GG` alanıdır. Takvim ve kayıt öncesi hafta önizlemesi yok |
| Ana sayfa, gebelik kapatma | Var. Gebelik kartı, iki kısa kart ve gelişim düğmesi. İlerleme çubuğu 293 günlük ölçektedir. Anı kartı defteri açar |
| Hafta notu, önbellek, boyut kartı, kaynaklar | Var |
| Profil, silme talebi, hesap bağlama metni | Var. Bağlama API’si çağrılmaz |

Manevi okuma Android’de yayımlanmış kaydı gösterir. Anı defteri metin kaydıdır; fotoğraf yoktur. Favoriler, bildirim ve premium ekranı ayrıdır.

## Sıradaki iş

Android derlemesini bağlı cihazda, test API ile doğrula. Tarih seçici, hafta hesabını istemcide yeniden yazmadan ele alınacak. Expo, bu doğrulama bitene kadar silinmez.
