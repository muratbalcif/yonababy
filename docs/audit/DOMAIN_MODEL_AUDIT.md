# Domain modeli denetimi

Tarih: 2 Ekim 2026. Şema, migration ve ürün dokümanları bu denetimde değiştirilmedi. Migration çalıştırılmadı.

Denetlenen kaynaklar: `AGENTS.md`, `docs/00-product` üzerinden `docs/14-decisions`, `docs/06-api/API_CONTRACT.md`, `docs/10-security/SECURITY_PRIVACY.md`, `apps/api/prisma/schema.prisma`, `apps/api/prisma/migrations/20261002100000_init/migration.sql`, `apps/api/prisma7.config.ts`, `apps/api/src/`, `.cursor/rules/60-content-domain.mdc`, `.cursor/skills/content-review/SKILL.md`, `.cursor/skills/subscription-flow/SKILL.md`.

`apps/api/src/` yalnızca sağlık ucu, yapılandırma ve Prisma altyapısını içerir. Domain sorgusu yoktur.

## A. Mevcut durum

On iki model vardır. Hepsi `docs/05-data/DATABASE_MODEL.md` çekirdek listesindedir. Listede olmayan model eklenmemiştir.

| Model | İş amacı | Zorunlu alanlar | İlişki ve silme |
|---|---|---|---|
| User | Hesap | id, email, status, createdAt | Gebelik, günlük, favori, bildirim tercihi, abonelik ve denetim kaydının sahibidir |
| Pregnancy | Gebelik kaydı | id, userId, dueDate, startDate, status | User, `onDelete: Restrict` |
| Content | Gebelik ve manevi içerik | id, title, body, type, status, version (varsayılan 1) | Kaynak, günlük atama ve favori |
| ContentSource | Kaynak | id, contentId, sourceType, reference | Content, Restrict |
| DailyContent | Günlük içerik ataması | id, contentId, publishDate | Content, Restrict |
| JournalEntry | Özel anı | id, userId, title, body, createdAt; mood isteğe bağlı | User, Restrict |
| JournalMedia | Anı medyası | id, entryId, storageKey | JournalEntry, Restrict |
| Favorite | Favori | id, userId, contentId | User ve Content, Restrict. `(userId, contentId)` benzersiz |
| NotificationPreference | Bildirim tercihi | userId, type, enabled; time isteğe bağlı | Birincil anahtar `(userId, type)`. User, Restrict |
| Subscription | Abonelik hakkı | id, userId, plan, status; expiresAt isteğe bağlı | User, Restrict |
| PurchaseTransaction | Mağaza işlemi | id, subscriptionId, store, transactionId, status | Subscription, Restrict. `(store, transactionId)` benzersiz |
| AuditLog | Yönetim denetimi | id, actorId, action, createdAt | User, Restrict |

Kimlikler UUID ve istemci tarafında üretilir. Migration SQL’de `id` için veritabanı varsayılanı yoktur. Gebelik tarihleri ve `DailyContent.publishDate` takvim günüdür (`DATE`). `createdAt` ve `expiresAt` saat dilimsiz `TIMESTAMP(3)` değeridir.

Tüm yabancı anahtarlar `ON DELETE RESTRICT` ve `ON UPDATE CASCADE` kullanır. İkinci davranış Prisma varsayılanıdır; ürün kuralı değildir.

Benzersiz kısıtlar: e-posta, favori çifti, mağaza ve işlem kimliği. Başka indeks yoktur. Check kısıtı yoktur. Satır düzeyi güvenlik yoktur.

## B. Doküman uyumluluğu

### Uyumlu olanlar

- Varlık adları ve belgede sayılan alanlar şemadadır.
- Favori, kullanıcı ve içerik için tektir. Bu, `docs/04-domain/DOMAIN_RULES.md` ile aynıdır.
- Mağaza işlemi `(store, transactionId)` ile tekrarlanamaz. Bu, idempotent işlem kuralıyla uyumludur.
- Günlük medyası herkese açık URL değil, `storageKey` tutar.
- Paylaşım kolonu yoktur. Aile katılımı MVP dışıdır. Kayıtlar ancak uygulama ayrıca bir paylaşım yolu açarsa dışarı çıkar.
- Satın alma sağlayıcısı, fiyat ve ekran bazında ücretsiz/premium sınırı şemaya sabitlenmemiştir. Bu sınırlar kararda da açık bırakılmıştır.
- Kimlik sağlayıcısı, parola ve harici kullanıcı kimliği eklenmemiştir. Sağlayıcı kararı açıktır.
- Hafta ve gün hesabı tabloda tutulmaz. Hesap, belgede tek domain kuralından üretilir. Bunu şemada saklamamak bu kurala aykırı değildir.

### Uyumlu olmayan veya zorlanmayan noktalar

- `docs/04-domain/DOMAIN_RULES.md` içerik türü, kaynak, inceleyen, onaylayan, sürüm ve yayın tarihinin saklanmasını ister. Kaynak ve sürüm vardır. İnceleyen, onaylayan ve içeriğin yayın tarihi yoktur. `DailyContent.publishDate` günlük atama günüdür; editoryal yayın tarihi değildir.
- Aynı belge sürüm ve onay geçmişinin tutulmasını ister. `Content.version` tek sayıdır. Önceki gövde ve onay geçmişi için kayıt yoktur.
- Manevi içerikte ayet, hadis, dua ve editoryal öneri birbirinden ayrılır. `.cursor/rules/60-content-domain.mdc` orijinal metin, çeviri ve editoryal açıklamanın ayrılmasını ister. Şemada tek `body` ve serbest `type` vardır.
- İçerik kuralı taslak, incelemede, onaylandı, yayınlandı ve arşivlendi adlarını ayırır. `docs/14-decisions/DECISIONS.md` durum enum’unu kapatmaz. Şema serbest metin tutar ve hiçbir kümeyi zorlamaz.
- `GET /api/v1/pregnancy/weeks/{week}` haftalık içerik ister. İçerikte hafta alanı veya hafta ilişkisi yoktur.
- `POST /api/v1/notifications/device` cihaz kaydı ister. Cihaz veya push belirteci varlığı yoktur.
- `docs/10-security/SECURITY_PRIVACY.md` ve `docs/08-admin/ADMIN_SPEC.md` rol tabanlı erişim ister. Rol varlığı veya kullanıcı rolü yoktur.
- Güvenlik belgesi güvenli parola hashleme ister. Sağlayıcı seçilmediği için parolanın yonababy’da durup durmayacağı yazılmamıştır. Şemada parola yoktur.
- `DELETE /api/v1/me` hesap silme talebi ister. Silme, anonimleştirme, saklama süresi ve yedekten silme kararı yoktur. `Restrict`, ilgili satırı olan kullanıcının silinmesini engeller.
- Gebelikte tahmini doğum tarihi ile başlangıç tarihinin ilişkisi doğrulanır. Veritabanında bu ilişkiyi denetleyen kısıt yoktur. Her iki tarih de zorunludur. Girdi türü kolonu yoktur.
- `.cursor/rules/60-content-domain.mdc` başlangıç tarihi türlerinin ayrılmasını ister. Karar kaydı, tarih sınırları ve saat dilimini açık uygulama ayrıntısı sayar. Şema bu ayrımı yapmaz.
- Abonelik durumunun yenileme, iptal, grace period, iade, revoke ve restore ile uyumlu olması gerekir. `status` serbest metindir. Deneme için ayrı alan yoktur. 7 gün, 129 TL ve 999 TL hipotezdir; şema bunları fiyat diye yazmaz. Bu kısım doğrudur.
- Denetim kaydı belgedeki üç alanla sınırlıdır: aktör, aksiyon, zaman. Onayın hangi içeriğe ait olduğu için hedef kimliği yoktur.

## C. Kritik eksikler

Önem sırası, ilk ürün dilimlerini engelleme gücüne göredir.

1. Kimlik sağlayıcısı seçilmemiştir. Kayıt, giriş ve token yenileme bu olmadan yazılamaz.
2. Hesap silme ve anonimleştirme prosedürü yoktur. `Restrict` ile `DELETE /api/v1/me` bir kullanıcıya bağlı satır varken tamamlanamaz.
3. Gebelik girdi türü, hafta sınırları ve saat dilimi yazılmamıştır. Her iki tarihin zorunlu olması, henüz kilitlenmemiş girdi modelini daraltır.
4. Bir kullanıcının aynı anda kaç gebelik kaydı tutacağı kapalı değildir. Şema birden fazla kayda izin verir ve tek aktif kayıt zorlamaz. Sözleşmedeki “aktif gebelik” bu yüzden tanımsızdır.
5. Haftalık içeriğin hangi haftaya ait olduğu saklanmaz. Hafta ucu içerik seçemez.
6. İnceleyen, onaylayan, yayın tarihi ve sürüm geçmişi yoktur. Onaysız içeriğin mobil kullanıcıya kapalı kalması veritabanında zorlanamaz.
7. Abonelik durum kümesi zorlanmaz. Sunucu entitlement’ı ancak geçerli durumlar yazılırsa güvenilir olur.
8. Yönetim rolü saklanmaz. İçerik onayı için RBAC kurulamaz.
9. Push cihaz kaydı için varlık yoktur. Bildirim dilimini engeller. Kimlik dilimini engellemez.
10. Misafir akış gereksinim metninde geçer, karar tablosunda yoktur. Onboarding bunu varsayamaz.

## D. Teknik riskler

### Veri bütünlüğü

- Serbest `status` ve `type` yazımları, yayında olmayan içeriğin mobil sorguya karışmasına izin verir. Koruma bugün yalnızca gelecekteki API kodundadır.
- `version` artarsa eski gövde yok olur. Yayınlanmış metin sessizce değişebilir.
- Bir kullanıcının birden fazla `Subscription` satırı olabilir. Hangisinin premium hakkı verdiği şemada tanımlı değildir.
- `expiresAt` boş kalabilir. Süresi dolmuş ile hiç doğrulanmamış kayıt birbirinden ayrılmaz.
- Gebelik tarihlerinde sıra veya aralık kontrolü yoktur. Hesap kuralı yazılmadan bu kasıtlıdır. Yanlış çift yine de saklanabilir.
- `mood` ve bildirim `time` için sözlük yoktur. Serbest metin, aynı anlamı farklı yazar.

### Güvenlik ve gizlilik

- Sahiplik kolonları vardır. Sahiplik kontrolü şemada değil, API’de olmalıdır. Henüz bu sorgular yoktur.
- Gebelik, günlük gövdesi ve medya anahtarı hassastır. Şema bunları ayrı bir şifreleme veya maskeleme ile korumaz. Güvenlik belgesi saklama şifrelemesini ister. Yöntem seçilmemiştir.
- `AuditLog` gövde taşımaz. Bu, günlük metninin denetime kopyalanmaması için uygundur. Hedef kaydı olmadığı için onay izi zayıftır.
- E-posta benzersizdir ve zorunludur. Sağlayıcı e-postasız veya gizli e-posta kullanırsa bu kolon kimlik modeli haline gelir. Sağlayıcı kararı bunu henüz onaylamaz.
- `prisma7.config.ts`, `DATABASE_URL` boşsa yerel bir yer tutucu URL kullanır. Bu URL bir sır değildir. Ortam değişkeni unutulursa migration yanlış yerel sunucuya gidebilir. API süreci bu yedeği okumaz.

### Performans

Ürün sorguları yazılmadığı için indeks eklenmedi. Karar kaydı indeksleri açık uygulama ayrıntısı sayar. Yabancı anahtarların çoğu PostgreSQL tarafından otomatik indekslenmez. Kullanıcıya göre gebelik, günlük ve abonelik okumaları tablo büyüdükçe seq scan olur. Bu, iskelet için kabul edilebilir bir boşluktur. Üretim yükü varsayımıyla indeks eklemek bu denetimin dışında kalır.

### Migration

- Tek migration, şema ile aynı tabloları, aynı kısıtları ve aynı `Restrict` davranışını üretir. Ek veya eksik tablo görülmedi.
- Adı `20261002100000_init` şeklindedir. Geri alma dosyası yoktur. Boş bir veritabanında ileri uygulama dışında veri taşımaz.
- Uygulanmamıştır. Başka projelere ait PostgreSQL süreçleri bu denetimde kullanılmadı.
- Üretimde yalnızca boş bir yonababy veritabanına uygulanabilir. Dolu bir şemada aynı tablo adları varsa komut başarısız olur. Veri kaybı, mevcut tablolar silinmediği sürece bu dosyadan gelmez.
- UUID varsayılanı veritabanında olmadığı için Prisma dışı ekler kimlik vermek zorundadır.

## E. Karar gerektiren konular

Aşağıdakiler karar kaydında kapanmamıştır veya belgeler birbiriyle çelişir. Bu rapor seçim yapmaz.

### Kimlik sağlayıcısı

- Eksik karar: sağlayıcının kim olduğu.
- Neden gerekli: kayıt, giriş, yenileme ve parola hashlemenin yonababy’da mı sağlayıcıda mı duracağı buna bağlıdır.
- Teknik etki: harici kullanıcı kimliği, hesap birleştirme ve token doğrulama sınırı yazılamaz.
- Karar verilmezse: kimlik dilimi ya sahte bir sağlayıcıya kilitlenir ya da başlamaz.

### Parolanın saklanıp saklanmayacağı

- Eksik karar: güvenlik belgesi hashleme ister. Sağlayıcı belgesi bunu sağlayıcıya bırakabilir.
- Neden gerekli: parola kolonu ancak yonababy parola tutacaksa meşrudur.
- Teknik etki: harici sağlayıcıda hash kolonu gereksiz ve risklidir. Yerel parolada kolon ve hash zorunlu olur.
- Karar verilmezse: ya parola şemaya erken girer ya da güvenlik maddesi uygulanamaz.

### Harici kimlik ve hesap bağlama

- Eksik karar: sağlayıcı kullanıcı kimliğinin saklanması ve bir kişinin birden fazla giriş yöntemi.
- Neden gerekli: belgeler bunu tanımlamaz. Yalnızca birden fazla yöntem seçilirse bağlama gerekir.
- Teknik etki: e-posta tek anahtar kalırsa gizli veya değişen e-posta hesapları çakışır.
- Karar verilmezse: ilk sağlayıcı e-postaya kilitlenir. İkinci yöntem sonra veri taşır.

### Hesap silme, anonimleştirme, saklama ve yedek

- Eksik karar: silme talebinin fiziksel silme mi anonimleştirme mi olduğu, saklama süreleri ve yedekten silme.
- Neden gerekli: `docs/05-data/DATABASE_MODEL.md` ve KVKK maddesi prosedür ister. Süreler uzman incelemesine bırakılmıştır.
- Teknik etki: `Restrict` bugün silmeyi durdurur. Denetim satırı olan kullanıcı da silinemez.
- Karar verilmezse: `DELETE /api/v1/me` ya hata verir ya da denetim ve yedek kopyayı unutarak veri siler.

### Misafir devam

- Eksik karar: gereksinim ve test metninde geçer. Karar tablosunda satırı yoktur.
- Neden gerekli: misafir kaydı, e-posta zorunluluğu ile çelişir.
- Teknik etki: anonim kullanıcı modeli veya zorunlu hesap.
- Karar verilmezse: onboarding yanlışlıkla misafir hesap açar.

### Gebelik girdi türü, sınırlar ve saat dilimi

- Eksik karar: hangi tarihin girildiği, geçerli aralık ve günün hangi saat diliminde bittiği.
- Neden gerekli: hafta ve gün tek kuraldan üretilecek. Kuralın girdileri yazılmamış.
- Teknik etki: `dueDate` ve `startDate` ikisi de zorunlu. Tek girdi ile kayıt açılamaz. `DATE` saat taşımaz. “Bugün” yine saat dilimine bağlıdır.
- Karar verilmezse: hafta hesabı klinik sonuç gibi davranır veya her iki tarih uydurulur.

### Eşzamanlı gebelik sayısı ve kaydın sonlanması

- Eksik karar: bir kullanıcının bir mi birden fazla mı gebelik kaydı olacağı ve kaydın nasıl sonlanacağı.
- Neden gerekli: gereksinim “aktif gebelik” der. Doğum sonrası modülü MVP dışıdır. Sonlanma durumları yazılmamıştır.
- Teknik etki: şema çoklu kayda açıktır. Aktif olanı seçen kısıt yoktur.
- Karar verilmezse: hafta hesabı yanlış kaydı kullanır.

### İçerik durum kümesi

- Eksik karar: kural beş durum adı sayar. Karar kaydı enum’u kapatmaz.
- Neden gerekli: onaysız içeriğin mobil uca çıkmaması bu küme olmadan veritabanında zorlanamaz.
- Teknik etki: serbest `status` her yazıma izin verir.
- Karar verilmezse: yayın filtresi uygulamada dağılır.

### İnceleyen, onaylayan ve yayın tarihi

- Eksik karar: kişilerin kim olacağı operasyonel olarak açıktır. Bu kişilerin ve yayın tarihinin saklanacağı yer de kolon olarak ayrılmamıştır.
- Neden gerekli: alan kuralı bu bilgilerin saklanmasını ister.
- Teknik etki: onay iddiası denetim metnine sıkışır ve içerikle bağlanamaz.
- Karar verilmezse: içerik yayın dilimi kaynak kontrolünü gösteremez.

### Sürüm geçmişinin şekli

- Eksik karar: geçmişin ayrı satır mı, aynı satırda artan sürüm mü olacağı.
- Neden gerekli: bütünlük maddesi geçmişin tutulmasını ister. Tek sayı geçmiş tutmaz.
- Teknik etki: yayınlanmış gövde yerinde değişir.
- Karar verilmezse: revizyon önceki metni siler.

### Orijinal metin, çeviri ve açıklama

- Eksik karar: kural bunların ayrılmasını ister. Veri modeli tek `body` sayar.
- Neden gerekli: kaynak metin ile editoryal yorum karışmamalıdır.
- Teknik etki: tek kolon bu ayrımı garanti etmez.
- Karar verilmezse: manevi içerik tek metin olarak yayınlanır.

### Haftalık içeriğin haftaya bağlanması

- Eksik karar: hafta numarası içerikte mi, ayrı atamada mı duracak.
- Neden gerekli: hafta ucu belgede vardır. Varlık listesinde hafta alanı yoktur.
- Teknik etki: haftalık gelişim içeriği seçilemez.
- Karar verilmezse: hafta hesabı doğru olsa bile yanlış veya rastgele içerik gelir.

### Premium durumlarının saklanması

- Eksik karar: yenileme, iptal, grace period, iade, revoke, restore ve denemenin durum değerleri.
- Neden gerekli: ticaret belgesi bu ayrımı ister. Ekran sınırı ve kesin fiyat ayrıca açıktır. Onlar bu maddenin yerine geçmez.
- Teknik etki: `plan` ve `status` serbest metindir. Mağaza, metin olarak ayrılabilir. Geçerli mağaza kümesi yazılmamıştır.
- Karar verilmezse: istemci premium’u taklit etmese bile sunucu yanlış duruma hak verir.

### Push belirtecinin yeri

- Eksik karar: cihaz kaydının hangi varlıkta duracağı. Veri modelinde bu varlık yoktur. API envanterinde uç vardır.
- Neden gerekli: bildirim gönderimi belirteç ister.
- Teknik etki: tercih tablosu belirteç değildir.
- Karar verilmezse: belirteç kullanıcı tablosuna veya loga yazılır.

## F. Önerilen şema iyileştirmeleri

Bunlar uygulanmadı. Yeni ürün kuralı değildir. Karar yazılmadan migration açılmamalıdır.

- İçerik türü, alan kuralındaki ayrımı taşıyacak şekilde saklanmalıdır. Serbest metin bu ayrımı zorlamaz. Değer kümesi kuraldaki türlerle sınırlı kalmalıdır. Yeni tür eklenmez.
- İnceleyen, onaylayan ve editoryal yayın tarihi, alan kuralı saklanmalarını istediği için içerik kaydına bağlanmalıdır. Kişilerin kim olacağı ayrıca seçilmeden isim uydurulmaz.
- Sürüm geçmişi, tek sayının üzerine yazılması yerine önceki gövdeyi tutmalıdır. Tutma şekli E bölümündeki karar olmadan seçilmez.
- Haftalık içerik bağı, API’deki hafta ucu ile varlık listesi uzlaştırılmadan eklenmez.
- Abonelik `status` değeri, belgede adı geçen durumları ayırt edebilmelidir. Ekran bazında premium sınırı ve fiyat hipotezleri bu iyileştirmeye dahil edilmez.
- `(store, transactionId)` benzersizliği kalmalıdır. Mağaza bildirim olayının ayrı kimliği belgede ayrı varlık olarak yoktur. Yeni olay tablosu açılmaz.
- Aşağıdaki indeksler sorgu yazıldığında ve karar kaydındaki indeks maddesi kapanınca değerlendirilir. Şimdi eklenmez:
  - `Pregnancy.userId`, `JournalEntry.userId`, `Subscription.userId`: kullanıcının kendi kayıtları.
  - `JournalMedia.entryId`: anı medyası.
  - `DailyContent.publishDate`: günün içeriği.
  - `Content` üzerinde yayın durumu ve tür: yayındaki liste. Hafta kolonu yokken hafta indeksi kurulamaz.
  - Favori ve mağaza işlemi benzersiz indeksleri bu okumaların bir kısmını karşılar.
  - `AuditLog.actorId` ve `createdAt`: yönetim izi. Hedef kimliği olmadığı için içerik bazlı arama yine zayıf kalır.
- Silme davranışı `Restrict` olarak kalmalıdır. Cascade veya SetNull, silme prosedürü yazılmadan seçilmez.
- Paylaşım kolonu eklenmez. Aile katılımı MVP dışıdır. Varsayılan gizlilik, herkese açık URL olmaması ile korunur.

## G. İlk ürün dilimi için hazırlık

Identity diliminden önce:

- Kimlik sağlayıcısı seçilir.
- Parolanın yonababy’da hashlenip hashlenmeyeceği yazılır.
- E-postanın zorunlu hesap anahtarı olup olmadığı yazılır.
- Misafir akış ya kapsam dışı bırakılır ya da karar tablosuna alınır.
- Hesap silme talebinin ilk dilimde gerçekten silme mi, yalnızca talep kaydı mı olduğu yazılır. Prosedür yokken fiziksel silme yapılmaz.
- Kayıt, giriş ve yenileme kodu bu maddeler kapanmadan yazılmaz.

Pregnancy diliminden önce, Identity maddelerine ek olarak:

- Girdi türü, zorunlu tarih kümesi, geçerli aralık ve saat dilimi yazılır.
- Aktif gebelik sayısı ve sonlanma yazılır.
- Hafta ve gün kuralı, mobil ile API’nin ayrı formül kullanmayacağı şekilde tek yerde tanımlanır.
- Haftalık içeriğin haftaya nasıl bağlanacağı yazılır. Bu bağ yokken hafta ucu sahte içerik döndürmez.

İçerik yayın diliminden önce inceleme alanları, durum kümesi ve sürüm geçmişi yazılır. Abonelik diliminden önce durum kümesi yazılır. Ücretsiz ve premium ekran sınırı ile kesin fiyat bu dilimlerin ön koşulu değildir. Sınır uydurulmaz.

## H. Sonuç

Şema, çekirdek varlık listesinin iskeletidir. Geliştirmeye, o listenin birebir karşılığı olarak hazırdır. Ürün dilimine hazır değildir.

Identity, sağlayıcı ve silme prosedürü yazılmadan başlayamaz. Pregnancy, tarih kuralı, aktif kayıt ve hafta-içerik bağı yazılmadan başlayamaz. İçerik yayını, onay kaydı ve durum kümesi yazılmadan mobil kullanıcıya açılamaz. Abonelik satırı tutulabilir. Belgedeki durum ayrımı zorlanmadan premium hak verilemez.

Migration dosyası şema ile uyumludur ve uygulanmamıştır. yonababy veritabanı hazır olana kadar çalıştırılmaz.
