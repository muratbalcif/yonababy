# Açık kararlar

Tarih: 2 Ekim 2026. Bu belge onay kaydı değildir. Teknik seçenek ve soru listesidir. Varsayılanlar ürün kararı gibi uygulanmaz.

Kaynaklar: `docs/14-decisions/DECISIONS.md`, `docs/audit/DOMAIN_MODEL_AUDIT.md`, `docs/00-product/PRODUCT_BLUEPRINT.md`, `docs/01-business/BUSINESS_MODEL.md`, `docs/02-product/REQUIREMENTS.md`, `docs/03-architecture/SYSTEM_ARCHITECTURE.md`, `docs/04-domain/DOMAIN_RULES.md`, `docs/05-data/DATABASE_MODEL.md`, `docs/06-api/API_CONTRACT.md`, `docs/08-admin/ADMIN_SPEC.md`, `docs/10-security/SECURITY_PRIVACY.md`, `.cursor/rules/60-content-domain.mdc`.

`docs/04-decisions/` ve `docs/02-requirements/` yoktur. Karar kaydı `docs/14-decisions/DECISIONS.md`, gereksinimler `docs/02-product/REQUIREMENTS.md` içindedir.

## 1. Yönetici özeti

Çekirdek yön kapalıdır: Türkiye, Türkçe, gebeliği devam eden anne adayı, ücretsiz temel kullanım, premium abonelik, sunucuda satın alma doğrulaması, modüler monolit ve pnpm workspace. Ayrıntı `docs/14-decisions/DECISIONS.md` içindedir.

Geliştirme, kimlik ürün kararları yazılmadan başlayamazdı. yonababy-ID-001, yonababy-ID-002 ve yonababy-ID-003 onaylandı: `docs/14-decisions/DECISIONS.md`. Google kütüphanesi, token ayrıntıları, misafir verisinin hesapla bağlanması ve silme talebinin operasyonel süresi hâlâ açıktır. Kimlik kodu bu teknik konular yazılmadan başlamaz. Gebelik haftası, içerik yayını ve premium hak sonraki dilimleri ayrıca bekletir.

129 TL, 999 TL ve 7 gün deneme yeniden karar değildir. Test hipotezidir. Ekran bazında ücretsiz/premium sınırı yazılmamıştır.

## 2. Mevcut kararlardan doğrulananlar

Aşağıdakiler açık madde değildir.

- Ürün, pazar, dil ve MVP kapsamı: `docs/00-product/PRODUCT_BLUEPRINT.md`, `docs/14-decisions/DECISIONS.md`.
- Teknoloji ve modüler monolit: `docs/03-architecture/SYSTEM_ARCHITECTURE.md`. Depo düzeni pnpm workspace olarak kapanmıştır.
- Temel kullanım ücretsizdir. İlk gelir premium aboneliktir. Fiyat ve 7 gün deneme hipotezdir. 3, 6 ve 9 aylık paketler araştırma konusudur: `docs/01-business/BUSINESS_MODEL.md`.
- Satın alma sunucuda doğrulanır. İstemci beyanı hak vermez. Aynı mağaza işlemi idempotent işlenir. Yenileme, iptal, grace period, iade, revoke ve restore yönetilir.
- Manevi içerik isteğe bağlı, kaynaklı ve incelenmiş olur. Sağlık içeriği teşhis veya tedavi değildir.
- Hafta ve gün tek domain kuralından üretilir. Mobil ve API farklı sonuç üretmez: `docs/04-domain/DOMAIN_RULES.md`.
- İçerik türü, kaynak, inceleyen, onaylayan, sürüm ve yayın tarihi saklanır. Onaysız içerik mobil kullanıcıya açılmaz: `docs/08-admin/ADMIN_SPEC.md`.
- Günlük ve medya özeldir. Medya herkese açık URL ile sunulmaz.
- Favori, kullanıcı ve içerik için tektir.
- Aile katılımı, yapay zekâ, doğum sonrası, gebelik planlama, basılı ürün ve uzman programları MVP dışıdır.
- KVKK saklama süreleri yayın öncesi uzman incelemesidir. Mühendislik süresi uydurmaz.
- Giriş yöntemleri, misafir kullanım ve silme talebi onaylandı: `docs/14-decisions/DECISIONS.md` yonababy-ID-001, yonababy-ID-002, yonababy-ID-003. Bu belge artık bu üç ürün kararını açık madde saymaz.

## 3. Açık kararlar

### 3.1 Kimlik ve hesap

Ürün kararları onaylandı. Kayıt: `docs/14-decisions/DECISIONS.md`.

- yonababy-ID-001: İlk sürümde e-posta/parola ve Google ile giriş.
- yonababy-ID-002: Hesap açmadan misafir kullanım.
- yonababy-ID-003: İlk sürümde silme yalnızca talep oluşturur. Operasyonel süreç tamamlar. Talep, silme işlemi değildir.

Aşağıdaki tablo ve varsayılanlar bu üç başlık için geçersizdir. Kalan satırlar açıktır.

| Konu | Belgede olan | Eksik |
|---|---|---|
| Google entegrasyonu | Google ile giriş onaylandı | Kütüphane veya ara sağlayıcı seçilmedi |
| E-posta zorunluluğu | E-posta/parola yonababy tarafından yönetilir | Google hesabında e-postanın zorunlu olup olmadığı |
| Uygulama kimliği | yonababy kimliği sağlayıcı kimliğinden ayrı durur | Google konu kimliğinin kolon karşılığı |
| Token | `POST /api/v1/auth/refresh` vardır | Access ve refresh süresi, saklama, döndürme |
| Çıkış | Yazılmamıştır | Tek cihaz ve tüm cihazlar |
| Parola | Düz metin yasak. Güvenli hash gerekir | Algoritma ve parola sıfırlama sağlayıcısı |
| Hesap bağlama | İki giriş yöntemi onaylandı | E-posta hesabı ile Google hesabının bağlanma stratejisi |
| Misafir verisi | Misafir kullanım onaylandı. Veri hassas olabilir | Koruma, hesapla ilişkilendirme ve kaybı önleme stratejisi |
| Silme talebi | Talep oluşturma, izleme ve operasyonel tamamlama ayrıdır | Operasyonel süre ve talepten sonraki saklama süresi |

Eski sağlayıcı karşılaştırması tarihsel seçenek listesidir. Onaylanan kapsam A ile Google’ın birlikte olmasıdır. Apple girişi ve barındırılan kimlik ürünü onaylanmamıştır. iOS mağaza kuralının yalnız Google girişine etkisi açık inceleme konusudur. Apple girişi bu onayın parçası değildir.

#### Sağlayıcı alternatifleri

Maliyetler tarife tahmini değildir. yonababy için ölçülmüş fiyat yoktur.

| Seçenek | Maliyet | Karmaşıklık | Güvenlik sorumluluğu | Mobil | Backend | Bağımlılık |
|---|---|---|---|---|---|---|
| A. E-posta ve parola, hash yonababy API’de | Sağlayıcı aylık ücreti yok. E-posta gönderimi ayrıdır | Orta. Hash, yenileme ve sıfırlama yonababy’da | Parola, oturum ve sıfırlama yonababy’da. KVKK bu veriyi de kapsar | Mağaza sosyal kuralı tetiklenmez | Nest doğrular, refresh kaydı yonababy’da | Düşük |
| B. Apple ve Google, yonababy parola tutmaz | Mağaza geliştirici hesapları. Kimlik başına ek ücret yok | Orta. İki token doğrulaması | Parola yok. Token doğrulama ve konu kimliği yonababy’da. Sağlayıcı hesap verisi incelenir | iOS’ta üçüncü taraf giriş varsa Apple girişi mağaza kuralıdır. Yalnızca Google sunulamaz | Nest, sağlayıcı tokenını doğrular | Orta. İki SDK |
| C. Barındırılan kimlik (Firebase, Supabase, Clerk, Auth0, Cognito veya eşdeğeri) | Ürün ve aylık aktif kullanıcıya göre değişir. Rakam bu belgede yoktur | Düşük başlangıç, yüksek inceleme | Oturum sağlayıcıda. yonababy hâlâ yetki ve silme talep eder. Veri akışı KVKK incelemesine girer | SDK | Sağlayıcı tokenını doğrulayan ince adaptör | Yüksek. Çıkış maliyeti büyük |
| D. A ve B birlikte | A ve B toplamı | Yüksek. Hesap bağlama hemen gerekir | İkisi birden | Sosyal giriş mağaza kuralını açar | Bağlama tablosu şart | Orta veya yüksek |

Seçenek C içinden bir ürün seçilmedi. Fiyat karşılaştırması sağlayıcı kararıyla birlikte yapılır.

Teknik varsayılan, onay değildir ve yonababy-ID-001 ile çeliştiği için uygulanmaz: ilk dilimde yalnız A. Onaylanan kapsam e-posta/parola ve Google’dır. Barındırılan kimlik ürünü onaylanmamıştır.

Token için belgede süre yoktur. Teknik varsayılan, onay değildir: kısa ömürlü access token, sunucuda hashlenerek saklanan yenilenen refresh token, çıkışta o kaydın iptali, tüm cihazlardan çıkışta kullanıcının bütün refresh kayıtlarının iptali. Süre sorusu bölüm 7’dedir.

Silme için eski varsayılan ürün kararına dönüştü: yonababy-ID-003. İlk dilim talep kaydeder. Satır, operasyonel tamamlama olmadan silinmez. Süre ve saklama hâlâ açıktır.

### 3.2 Gebelik tarihleri

| Konu | Belgede olan | Eksik |
|---|---|---|
| Girdi | Kullanıcı gebelik tarihi ve hesap girdilerini verir. Başlangıç ile tahmini doğum ilişkisi doğrulanır | Hangi tarihin girildiği |
| Son adet veya tahmini doğum | İkisi de alan adıdır ve şemada ikisi de zorunludur. Bu, kilitli girdi kuralı değildir | Tek girdi yeter mi |
| Takvim günü | Şema `DATE` kullanır. Karar kaydı saat dilimini açık bırakır | `DATE` onayı ve günün hangi dilimde bittiği |
| Hafta ve gün | Tek sunucu kuralı. UI ayrı formül uygulamaz | Sınırlar ve numaralandırma |
| Aktif kayıt | API “aktif gebelik” der | Bir mi, çok mu |
| Sonlanma | Doğum sonrası MVP dışıdır | Kayıt nasıl kapanır. Neden kodu yazılmamıştır |
| Tarih değişimi | Ana sayfa ve haftalık içerik yeniden hesaplanır | Eski hafta içeriğinin saklanıp saklanmayacağı |
| Hangi tarihe göre içerik | Hafta ucu vardır. İçerikte hafta alanı yoktur | Atama modeli |

Saat dilimi ve sınırlar yeni ürün kapsamı değildir. Açık uygulama ayrıntısıdır. Yine de kodlanmadan yazılmalıdır.

Teknik seçenekler:

- Girdi A: kullanıcı tür seçer. Son adet, tahmini doğum veya klinik tarih. Seçilmeyen tarih sunucuda türetilir. İlişki sunucuda doğrulanır.
- Girdi B: her iki tarih zorunlu kalır. Tutarlılık kuralı ayrıca yazılır.
- Girdi C: yalnız tahmini doğum alınır. Başlangıç türetilir.

Teknik varsayılan, onay değildir: Girdi A. Şemadaki iki zorunlu tarih, bu seçenek yazılmadan doğru sayılmaz.

Hesabın tek yerde yapılması zaten karardır. Teknik varsayılan, onay değildir: formül yalnızca API’de çalışır. Mobil, dönen hafta ve günü gösterir. Takvim günleri `DATE` kalır. “Bugün” için saat dilimi kullanıcıda veya sabit bir IANA adında saklanır. Aday sabit dilim `Europe/Istanbul`dır. Bu, Türkiye pazarı için teknik öneridir. Onay olmadan kilitlenmez.

Aktif kayıt seçenekleri: tek satır ve yerinde güncelleme; çok satır ve en fazla bir aktif; çok aktif. Teknik varsayılan, onay değildir: çok satır, en fazla bir aktif. Sonlanma nedeni (doğum, kayıp veya başka) bu belgede seçilmez. Soru bölüm 7’dedir.

Haftalık içerik seçenekleri: içerik satırına hafta numarası; haftası olmayan içerikten ayrı atama tablosu. Manevi içerik her haftaya ait olmayabilir. Teknik varsayılan, onay değildir: ayrı atama. Böylece manevi içerik haftasız kalabilir.

### 3.3 İçerik onay ve yayın

Süreç `docs/08-admin/ADMIN_SPEC.md` içindedir: taslak, tür, kaynak ve telif, uzman incelemesi, onay, sürüm ve yayın tarihi, planlı veya anlık yayın, revizyon. Sağlık ve manevi içerik ayrı incelenir. Kaynağı doğrulanamayan dini içerik yayınlanmaz.

`.cursor/rules/60-content-domain.mdc` beş ad sayar: taslak, incelemede, onaylandı, yayınlandı, arşivlendi. Karar kaydı bu enum’u kapatmaz. Şema serbest metindir.

| Konu | Belgede olan | Eksik |
|---|---|---|
| Durumlar | Kuralda beş ad. Karar kaydında enum kapalı değil | Bu beş ad kilitlenecek mi |
| Taslak ve incelemeye gönderme | Admin sırasında var | Geçişlerin kim tarafından yapılacağı |
| Roller | RBAC ve ayrı inceleme zorunlu. Kişiler seçilmemiş | Rol adları ve atama |
| Yayınlama ve kaldırma | Planlı veya anlık yayın var. Arşiv kuralda var, admin metninde ayrı adım olarak yok | Kaldırma arşiv mi, başka durum mu |
| Sürüm | Geçmiş tutulur. Şema tek sayıdır | Satır mı, anlık kopya mı |
| Kaynak ve telif | Kaynak alanları ve süreç adımı var | Telif sonucu için ayrı kolon yazılmamıştır |
| Uzman incelemesi | Zorunlu | İnceleyen kimliği |
| Manevi kaynak | Türler ayrılır. Orijinal, çeviri ve açıklama ayrılır | Tek `body` bunu taşımaz |
| Yayındaki metnin değişmesi | Geçmiş korunur | Yerinde yazma yasak mı |

Serbest metin, onaysız içeriği veritabanında engellemez. Kontrollü küme, mobil sorgunun yalnız yayınlanmış değeri seçmesini mümkün kılar. Teknik yaklaşım, mevcut kuralın uygulanmasıdır: mobil liste ve detay yalnız yayınlanmış kaydı döner. Taslak ve inceleme admin API’de kalır. Küme kilitlenmeden filtre yazılmaz.

Sürüm seçenekleri: yerinde artan sayı; her revizyonda yeni satır ve tek yayınlanmış satır. Teknik varsayılan, onay değildir: yeni satır. Yayınlanmış gövde yerinde değişmez.

Gövde seçenekleri: tek metin; orijinal, çeviri ve açıklama için ayrı alanlar. Kural ayrımı ister. Veri modeli tek gövde sayar. Teknik varsayılan, onay değildir: üç ayrı alan. Telif, kaynak kaydındaki referansa ek bir sonuç alanı olmadan da süreçte tutulabilir. Ayrı kolon için onay gerekir.

Rol için teknik varsayılan, onay değildir: en az iki yetki, içerik düzenleme ve içerik onaylama. Aynı kişinin kendi taslağını onaylaması engellenir. Kişi ataması operasyon kararı olarak kalır.

### 3.4 Abonelik ve premium

Belgede ayrı ayrı adı geçenler: yenileme, iptal, grace period, iade, revoke, restore, sunucu doğrulaması, idempotent işlem. Deneme hipotezdir. Aktif, süresi dolmuş ve doğrulanmamış işlem denetimde operasyonel ayrım olarak durur. Karar kaydında enum değildir.

Ücretsiz ve premium ekran sınırı yazılmamıştır. Bu belge sınır listesi önermez.

Mağaza seçimi yapılmaz. Belge mobil mağaza kurallarını ister. Bu, hem Apple hem Google’ın MVP’de olabileceği anlamına gelir. Tek mağaza kararı yoktur.

| | Apple App Store | Google Play |
|---|---|---|
| Doğrulama | İmzalı işlem veya App Store Server API | Play Developer API |
| Sunucu bildirimi | App Store Server Notifications | Real-time developer notifications |
| Geri yükleme | Kullanıcının işlemleri sunucuda yeniden doğrulanır | Satın alma tokenı sunucuda doğrulanır |
| yonababy’da ortak olan | İstemci makbuzu hak vermez. İşlem kimliği mağaza ile birlikte benzersizdir | Aynı kural |

Aracı servis (örneğin bir satın alma köprüsü) mimari belgede yoktur. Seçenekler: iki mağazanın kendi API’si ve yonababy entitlement kaydı; ya da aracı. Teknik varsayılan, onay değildir: aracı eklenmez. Doğrulama Nest içindeki mağaza adaptörlerinde kalır. Adaptör, modül sınırını korur. Ürün kararı değildir.

Premium hak, `Subscription` satırının sunucuda okunmasıdır. Geçerli durum kümesi yazılmadan hak verilmez. Ekran sınırı yazılmadan kapı eklenmez.

## 4. Öncelikler

### P0 — kimlik kodunu başlatmayı engelleyen teknik konular

Ürün kararları yonababy-ID-001, yonababy-ID-002 ve yonababy-ID-003 kapandı. Aşağıdakiler onay değildir:

1. Google OAuth kütüphanesi veya ara sağlayıcı.
2. Access ve refresh token ayrıntıları.
3. Parola hash algoritması ve parola sıfırlama sağlayıcısı.
4. E-posta hesabı ile Google hesabının bağlanması. Misafir verisinin hesapla ilişkilendirilmesi ve kaybının önlenmesi.
5. Silme talebinin operasyonel süresi ve talepten sonraki saklama süresi.

### P1 — ilk ürün dilimlerinde gerekir

4. Gebelik girdi türü, takvim günü, saat dilimi ve hafta sınırları.
5. Aktif gebelik sayısı ve sonlanma. Sonlanma nedeni ayrıca sorulur.
6. Haftalık içeriğin haftaya bağlanma şekli.
7. İçerik durum kümesinin kilitlenmesi.
8. Sürüm geçmişinin şekli ve orijinal, çeviri, açıklama ayrımının kolonları.
9. Onay ve düzenleme yetkilerinin ayrılması.
10. Abonelik durum kümesi. Bu, fiyat ve ekran sınırı değildir.
11. Ekran bazında ücretsiz/premium sınırı. Premium kapısından önce gerekir. Kimlik diliminden önce gerekmez.

### P2 — sonraki sürüm veya yayın kapısı

12. E-posta ile Google hesabının bağlanma stratejisi. İkinci giriş yöntemi onaylandı. Strateji açık kalır.
13. Push belirtecinin varlığı. Bildirim diliminden önce açılır. Kimliği engellemez.
14. Fiyat testinin sonucu ve 3, 6, 9 aylık paketlerin akıbeti.
15. KVKK saklama süreleri, yedekten silme ve aydınlatma metinleri. Uzman incelemesi. Mağaza yayınına kadar kapalı kalır. İlk kod dilimini bekleten mühendislik kararı değildir.
16. İndeks seti, denetim kaydına hedef kimliği eklenip eklenmeyeceği, mood sözlüğü ve bildirim saati biçimi.

## 5. Alternatiflerin karşılaştırılması

Kimlik tablosu bölüm 3.1, gebelik girdileri bölüm 3.2, sürüm ve gövde bölüm 3.3, mağaza doğrulaması bölüm 3.4 içindedir.

Ticari etki özeti. Kimlik satırları tarihsel karşılaştırmadır. Onaylanan kapsam yonababy-ID-001 ile e-posta/parola ve Google’dır.

- A, sosyal giriş beklemez. Edinim sürtünmesi daha yüksek olabilir. Üçüncü taraf kimlik verisi eklemez.
- B, mobil alışkanlığa yakındır. Hesap bağlama ve mağaza kuralı hemen gelir.
- C, süreyi kısaltır. Aylık maliyet ve veri işleyen bağımlılığı artar. KVKK incelemesi genişler.
- Ücretsiz/premium sınırını şimdi seçmek, hipotez testi yerine sabit paket ilan etmek olur. Bu, `docs/01-business/BUSINESS_MODEL.md` ile çelişir.
- Gebelikte tek aktif kayıt, “aktif gebelik” ucunu uygulanabilir kılar. Çok aktif kayıt, haftanın hangi gebeliğe ait olduğunu belirsiz bırakır.

## 6. Önerilen teknik varsayılanlar

Gebelik, içerik ve abonelik maddeleri onay değildir. Kimlik maddeleri 1, 4 ve 5, `docs/14-decisions/DECISIONS.md` içinde yonababy-ID-001, yonababy-ID-003 ve yonababy-ID-002 olarak kapanmıştır. Kalan kimlik ayrıntıları onay değildir.

1. Onaylandı: yonababy-ID-001. E-posta/parola ve Google. Hash yonababy API’de gerekir. Algoritma ve Google kütüphanesi seçilmedi. Barındırılan kimlik ürünü yok.
2. yonababy kullanıcı kimliği sağlayıcı kimliğinden ayrı durur. Google konu kimliğinin alanı yazılmadı.
3. Çıkış, refresh kaydını iptal eder. Tüm cihazlardan çıkış, kullanıcının bütün refresh kayıtlarını iptal eder. Süre sorusu yanıtsızdır.
4. Onaylandı: yonababy-ID-003. Silme ucu talep kaydeder. Satır, operasyonel tamamlama olmadan silinmez. Süre ve saklama yanıtsızdır.
5. Onaylandı: yonababy-ID-002. Misafir akış ilk dilimdedir. İlişkilendirme stratejisi yanıtsızdır.
6. Gebelik girdisi tür seçerek tek tarihten türetilir. Hafta ve gün yalnız API’de hesaplanır. Mobil sonucu gösterir.
7. En fazla bir aktif gebelik. Geçmiş satır tutulabilir. Sonlanma nedeni yanıtsızdır.
8. Haftalık atama, içerik tablosundan ayrıdır.
9. İçerik durumu, kuraldaki beş adla sınırlanır. Mobil sorgu yalnız yayınlanmış kaydı döner.
10. Revizyon yeni satırdır. Orijinal, çeviri ve açıklama ayrı durur.
11. Düzenleme ve onay yetkisi ayrılır.
12. Abonelik durumu, belgede adı geçen yenileme, iptal, grace period, iade, revoke ve restore ayrımını taşır. Ekran sınırı ve fiyat eklenmez.
13. Mağaza doğrulaması aracısız, iki adaptörle yapılır.

## 7. Kullanıcıdan yanıt bekleyen sorular

1. Yanıtlandı: yonababy-ID-001. İlk sürümde e-posta/parola ve Google vardır. Apple ve barındırılan kimlik ürünü yoktur.
2. Yanıtlandı, algoritma hariç: e-posta/parola yonababy’da yönetilir. Düz metin yasaktır. Güvenli hash gerekir. Algoritma seçilmedi.
3. E-posta her hesap için zorunlu olsun mu? Google hesabı için de yanıt bekler.
4. Access token ve refresh token ömürleri ne olsun?
5. Tüm cihazlardan çıkış ilk dilimde olsun mu?
6. Yanıtlandı: yonababy-ID-003. İlk sürümde yalnızca silme talebi. Operasyonel süre ve saklama süresi hâlâ sorudur.
7. Yanıtlandı: yonababy-ID-002. Misafir kullanım ilk dilimdedir. Verinin nasıl korunacağı ve hesapla nasıl bağlanacağı hâlâ sorudur.
8. Gebelik girdisi son adet, tahmini doğum ve klinik tarih arasından seçilebilsin mi, yoksa ikisi de mi zorunlu kalsın?
9. “Bugün” hesabı `Europe/Istanbul` mı olsun, yoksa kullanıcı saat dilimi mi saklansın?
10. Kullanıcının aynı anda en fazla bir aktif gebeliği mi olsun?
11. Gebelik sonlanma nedeni ilk sürümde saklansın mı? Saklanacaksa hangi nedenler? Doğum sonrası modülü MVP dışındadır. Neden listesi bu yüzden ayrıca onay ister.
12. İçerik durumları taslak, incelemede, onaylandı, yayınlandı ve arşivlendi olarak kilitlensin mi?
13. Yayınlanmış metin yerinde değişmesin, her revizyon yeni satır mı olsun?
14. Orijinal metin, çeviri ve editoryal açıklama ayrı alanlar mı olsun?
15. İçerik düzenleme ve onay yetkisi ayrı mı olsun? Aynı kişi kendi taslağını onaylayabilsin mi?
16. Abonelik kaydı yenileme, iptal, grace period, iade, revoke ve restore değerlerini ayrı taşısın mı? Aktif, süresi dolmuş ve doğrulanmamış işlem bu kümeye eklensin mi?
17. Satın alma doğrulaması aracısız iki mağaza adaptörü mü olsun?
18. Ücretsiz ve premium ekran sınırı bu turda yanıtsız mı kalsın? Sınır listesi bu belgede üretilmeyecektir.

## 8. Bağımlılık

- Soru 2, soru 1’e bağlıdır. Barındırılan veya sosyal girişte yonababy parolası gerekmez.
- Soru 3, sosyal girişte gizli e-posta ile çatışabilir. Yalnız A seçilirse e-posta zorunlu kalabilir.
- Soru 5 ve 6, refresh kaydı ve silme talebi modeline bağlıdır. Sağlayıcı seçilmeden yazılmaz.
- Soru 7 yanıtlandı. Misafir varsa e-posta her hesap için zorunlu olmayabilir. Soru 3 bu yüzden açıktır.
- Soru 8, 9 ve 10 hafta hesabını birlikte kilitler. Biri eksikse Pregnancy dilimi başlayamaz.
- Soru 11, soru 10’a bağlıdır. Tek satırlık modelde sonlanma nedeni yerinde durum olur. Çok satırda geçmiş kalır.
- Soru 12, mobil yayın filtresini kilitler.
- Soru 13 ve 14, içerik şemasını birlikte değiştirir. Ayrı migration konusu olur. Bu belgede migration yazılmaz.
- Soru 15, admin dilimini bekletir. Kimlik dilimini bekletmez.
- Soru 16, premium hak dilimini bekletir. Soru 17 adaptör sayısını bekletir. Soru 18 kapı dilimini bekletir. Üçü birbirinin yerine geçmez.
- P2 KVKK süreleri, yonababy-ID-003 kapsamındaki fiziksel silmeyi ve talepten sonraki saklamayı yayın gününe kadar bekletir.

## 9. Kararlardan sonraki geliştirme sırası

P0 yanıtları `docs/14-decisions/DECISIONS.md` içine işlenmeden kod yazılmaz. Bu dosya o kaydın yerine geçmez.

1. Kimlik kodu, yonababy-ID-001, yonababy-ID-002 ve yonababy-ID-003 yazıldıktan sonra da şu teknik konular kapanmadan başlamaz: Google kütüphanesi, token ayrıntıları, hash algoritması, parola sıfırlama, e-posta ile Google bağlama, misafir verisinin korunması ve ilişkilendirilmesi, silme talebinin süresi ve saklama.
2. Gebelik: girdi, saat dilimi, tek aktif kayıt ve hafta kuralı netleşince kayıt ve sunucu hesabı. Mobil yalnız sonucu gösterir.
3. İçerik iskeleti: durum kümesi, revizyon, gövde ayrımı ve yetki netleşince admin taslak ve yayın. Mobil yalnız yayınlanmış kaydı alır.
4. Haftalık atama, soru 8–10 ile birlikte netleşince hafta ucu.
5. Abonelik: durum kümesi ve adaptör kararı netleşince doğrulama ve restore. Ekran sınırı yokken kapı eklenmez.
6. Bildirim cihazı ve KVKK yayın kapısı, P2 maddeleri kapanınca.

Şema bu sırada, ilgili karar yazıldıktan sonra değiştirilir. Bu görevde değiştirilmedi.
