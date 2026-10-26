# Google kimlik ve genel mobil kontrolü — 26 Ekim 2026

Kapsam: API kimlik modülü, Android/iOS Google akışları, hesap değişimi, özel ekran verileri, anı fotoğrafları, bildirimler ve mevcut otomatik kontroller. Üretim hesabı veya veritabanı üzerinde işlem yapılmadı. Anı defterinin görsel tasarımı kullanıcı isteğiyle öneri aşamasındadır: `docs/superpowers/specs/2026-10-26-journal-design.md`.

## Düzeltilen sorunlar

- **Firebase doğrulama:** İptal edilmiş belirteç veya devre dışı Firebase hesabı, süresi henüz bitmemiş ID token ile yeni yonababy oturumu açabiliyordu. `verifyIdToken(idToken, true)` ve doğrudan adaptör testleri eklendi. Bu kontrol sonradan iptal edilen Firebase hesabının mevcut yonababy oturumlarını otomatik sonlandırmaz; bu sınır `FIREBASE_AUTH.md` içinde yazılıdır.
- **Android oturum sınırı:** A hesabının bekleyen isteği, B hesabına geçişten sonra B'nin belirteciyle tekrar gönderilebiliyordu. Yenileme sonucu da B'nin belirteçlerini ezebiliyordu. Korumalı istek ve CAS yenileme artık aynı oturum kimliğini korumak zorundadır; eski oturumun başarı/hata sonucu yeni oturumu değiştiremez.
- **iOS Google kayıt tamamlama:** Başarısız misafir yükseltmesi mevcut misafir oturumu hâlâ dolu olduğu için yanlışlıkla başarılı sayılıyor, bekleyen Google kimliği siliniyordu. Artık yalnız doğrulanmış başarı bu taslağı temizler. Geri dönüş/çıkış bekleyen kimliği temizler; SDK çağrısı başından itibaren kilitlenir ve çıkıştan sonra gelen sonuç atılır.
- **iOS özel veri:** Farklı kullanıcıya geçerken tahlil/doğum çantası ekranları ile hikâye, anı taslağı ve fotoğraf kuyruğu temizlenmiyordu. Kullanıcıya bağlı ekranlar ve açık katmanlar temizlenir; eski asenkron sonuçlar kuşak kontrolüyle elenir. Aynı kullanıcı kimliğini koruyan misafir yükseltmesi veri taşımaz veya bu kayıtları silmez.
- **Bildirim listesi:** Okundu isteğinden önce tutulan indeks, yenileme sonrasında başka satıra işaret edebiliyor veya diziyi aşabiliyordu. Sonuç kimlikle tekrar eşleştirilir; reset/filtre değişiminden eski sonuçlar uygulanmaz. Sayfalama yalnız başarılı yüklemede ilerler.
- **Anı işlemi yarışı:** Kapatılan Android düzenleyicisinin kota/yükleme sonucu yeni taslağın fotoğraf kuyruğunu değiştirebiliyordu. Hem fotoğraf oturumu hem düzenleyici kapsamı doğrulanır. Kayıt sürerken düzenleyiciden çıkınca yükleniyor durumu da sıfırlanır; geç başarı/hata yeni taslağı etkilemez. iOS'ta fotoğraf ve kayıt zinciri de hesap/düzenleyici değişiminden sonra eski detayı yeniden açmaz.
- **Uyumluluk ve gösterim:** Eski iOS kota yanıtındaki `freeAvailable` bilgisi, yeni isteğe bağlı `freePhotoRemaining` yoksa korunur. Android, kota henüz okunmamışken fotoğraf düğmesini ödül gerektiği şeklinde göstermeye başlamaz. Güncel meyve spesifikasyonuna göre son benzetmenin sürdürülmesi iki istemcide hizalandı. Yeni eklenmiş kitap/fotoğraf metinleri yerelleştirme kaynaklarına taşındı.

Google hesabının aynı e-postalı başka hesabı otomatik birleştirmemesi, misafir yükseltmesinin aynı kullanıcı kimliğini koruması, iptal ve hata durumları mevcut kimlik testlerinde kontrol edildi. Yerel Android OAuth web istemci kimliği ve paket, iOS Firebase proje/bundle/ters URL şeması yapılandırmaları birbiriyle uyumlu bulundu.

## Doğrulama

| Kontrol | Sonuç |
|---|---|
| iOS telefon + gömülü Watch/widget derlemesi ve tüm `YonababyTests` | 242 test, 0 hata, 1 mevcut opt-in atlama |
| Android RefreshCoordinator / CredentialFlows / JournalPhotoConsent / JournalEditorConcurrency / WeekFruit | 32 test, 0 hata |
| Android genel birim paketi | 341 test, 329 geçti, aşağıdaki 12 test başarısız |
| API identity + ads | 44 test, 0 hata |
| API genel birim paketi | 408 test, 397 geçti, aşağıdaki 11 test başarısız |
| API TypeScript kontrolü | Geçti; reklam testindeki nullable `upsert` taklidi geçerli sözleşmeye düzeltildi |
| Kimlik HTTP testleri | 11 geçti; PostgreSQL değişkeni olmadığı için 7 test atlandı |
| Native kaynak anahtarı/parametre/UI metni kontrolü | Geçti; 1440 Android varsayılan metni, 996 iOS katalog girdisi |
| Kontrol betiğinin regresyonları, iOS erişimci üreticisi, diff denetimi | Geçti |

Hata öncesi testler; Firebase adaptörünün iptal denetimi, iOS Google/hesap temizliği, bildirim satırı, eski kota uyumluluğu ve Android fotoğraf/kayıt yarışı için beklenen şekilde başarısız oldu. Düzeltme sonrası ilgili testler geçti. Fotoğraf testlerinin taklitleri güncel hesap kotasını ve sunucudan doğrulanmış ödül bakiyesini yansıtır; yalnız istemcinin “reklam bitti” sonucu seçim hakkı sağlamaz. Bir iOS testinin sabit `guest-watch` örneğini önceki çalışmanın disk kaydından okuması da test örneği temizliğiyle giderildi.

Yerel loglar: `/tmp/yonababy-review-ios-complete.log`, `/tmp/yonababy-review-android-critical.log`, `/tmp/yonababy-review-android-complete.log`, `/tmp/yonababy-review-identity.log`, `/tmp/yonababy-review-api-full.log`, `/tmp/yonababy-review-api-typecheck.log`.

## Açık kalan test ve doğrulamalar

Android'de kalan 12 başarısız test: `AdsPolicyTest` (3; sıra/sıklık/zaman aşımı varsayımları), `JournalPhotoSessionTest` (4; eski ödül/yükleme ve hata metni beklentileri), `ArchitectureRulesTest` (2; mevcut ekran/ViewModel katman bağımlılıkları), `ApiContractTest` (1; uç envanteri), `IntroSlidesTest` (1; tanıtım beklentisi), `NetworkLoggerTest` (1; hata metni). Bunlar bu turdaki kritik akışların başarılı sonucundan ayrı tutuldu; paket bütünü başarılı sayılmıyor.

API'de kalan 11 başarısız test: `journal-photo.spec.ts` (8; günlük/eski kota varsayımları ve yeni lifetime SSV örneğinin doğrulama yapılandırması), `daily-intention.db.spec.ts` (2; `127.0.0.1:55432` test PostgreSQL'i erişilemiyor), `story-book.spec.ts` (1; eski PDF kapanış metni). Üretim davranışını bu beklentilere uydurmak için kota veya SSV güvenliği değiştirilmedi.

Gerçek Google hesabıyla Android/iOS cihaz girişi, Play imza SHA kayıtları ve dağıtılmış Firebase/OAuth ayarları bu kod/test incelemesiyle doğrulanmış sayılmaz. Üretim ayarları değiştirilmedi.

Android'de uygulama hesabının ilk kez kurulmasını yalnız Firebase `isNewUser` bayrağından çıkarmak yeterli değildir: API yanıtı kaybolduktan sonraki giriş veya yarım bırakılan tarih kurulumu ayrı ele alınmalıdır. Ancak API'nin “gebelik yok” yanıtı, gebeliği bilinçli kapatmış kullanıcıyı da kapsar. Bu turda geri dönen herkesi zorla tarih ekranına göndererek bu davranış bozulmadı; güvenilir uygulama-kurulum göstergesi sözleşmede ayrıca netleştirilmeli. iOS'ta Google ad göndermediğinde mevcut hesap için de ad tamamlama sorulabilmesi ayrı bir kullanılabilirlik noktasıdır.
