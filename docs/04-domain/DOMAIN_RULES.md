# Alan Kuralları

## Gebelik
- MVP, devam eden gebeliğin takibine odaklanır.
- Hafta ve gün, tek hesapla üretilir. Girdi son adet tarihi veya tahmini doğum tarihidir. Seçilmeyen tarih 280 günle türetilir. Yaş, son adet tarihinden bugüne tamamlanan hafta ve kalan gündür. Doğuma kalan gün, tahmini doğum tarihinden bugüne kalan gündür. Trimester grupları 0–13, 14–27 ve 28–41. haftalardır; bu gruplama tıbbi değerlendirme değildir. Bugün `Europe/Istanbul` takvim günüdür. 0 günden 293 güne kadar (41 hafta 6 gün) devam eden gebelik sayılır. Bunun dışındaki tarihler reddedilir. Doktorun 280 günden farklı doğruladığı doğum tarihi açık karardır ve bu hesapla uydurulmaz.
- Kullanıcı başına aynı anda en fazla bir aktif gebelik vardır. Bu kural PostgreSQL kısmi benzersiz indeksiyle tutulur. Aktif kayıt kapatılınca silinmez, kapanış zamanı yazılır ve yeniden açılmaz. Kapanış nedeni sorulmaz. Yeni gebelik ayrı satırdır. Tarih aynı kalırsa denetim kaydı yazılmaz. Değişen tarih ve kapatma, aktör ve hedef kayıtla denetlenir. Doğum bildirimi aynı satıra doğum tarihi yazar, kaydı kapatır ve anıları silmez. Aynı tarih ve isimle tekrar yeni satır açmaz. Yanlış doğum bildirimi yalnız doğum tarihi olan satırı yeniden aktif eder. Doğum tarihi olmayan kapanış yeniden açılmaz. Anı kitabının tam PDF’i tek seferlik mağaza satın almasıdır; premium abonelik değildir. Önizleme mevcut anı listesinden gelir. Satın alma hakkı `StoryBookPurchase` satırındadır ve PDF üretimi başarısız olunca silinmez. PDF, okunabilen anı fotoğraflarını metnin altına oranını koruyarak koyar; okunamayan görsel atlanır, anı ve `JournalMedia` kaydı silinmez. Doğum geri alma ve düzeltme bu satırı silmez.
- Gebelik tarihi ve içerik tercihleri misafir kullanıcının sunucu kimliğine yazılır. Hesap oluşturma aynı kimliği koruduğu için kayıtlar hesapta kalır. Cihazdaki kopya, son başarılı sunucu yanıtının önbelleğidir.
- Yönetici bir bildirim türünü kapatırsa o tür kimseye gitmez. Tür açıksa kullanıcının kendi tercihi geçerlidir. Tercih satırı yoksa anahtar açıktır; kullanıcı kapatınca kapalı kalır. Güvenlik ve hesap, kullanıcı tarafından kapatılamaz; yönetici türü kapatırsa onlar da gitmez. Geçersiz FCM jetonu yönetim ayarıyla açık tutulamaz. İşletim sistemi bildirim izni yönetim panelinden değişmez.
- İçerik tercihleri gebelik gelişimi, manevi içerik, sağlıklı yaşam ve anı defteri hatırlatmasıdır. Varsayılan olarak ilk üçü açık, anı hatırlatması kapalıdır. Bu kayıt onboarding sırasında sistem bildirim penceresini açmaz ve bildirim kurmaz. Gebelik kurulumu bitince NUR kendi açıklama ekranını gösterebilir; sistem izni yalnız «Bildirimleri Aç» ile istenir. «Şimdilik Değil» ana sayfaya döner. Günlük bildirim ayrı tercihtir; kapalıyken içerik uygulamada kalır. İzin reddedilirse uygulama kullanılmaya devam eder ve bir sonraki açılışta sistem penceresi yeniden çıkmaz. Günlük kategori tercihleri bildirim kaydından ayrıdır. Kayıt yoksa kategori açıktır. Hepsi kapalıysa zorla açılmaz; ana alanda genel veya varsayılan içerik kalır.
- Kesin tarih sınırları, geçersiz girişler ve saat dilimi davranışı testlerle sabitlenir; bunlar ürün kapsamını değiştiren yeni kararlar değil, uygulama doğruluk ayrıntılarıdır.

## Forum
- Forum kullanıcı yazısıdır. Teşhis, tedavi veya doğrulanmış tıbbi bilgi değildir. Sabit metin: “Bu alandaki yazılar kullanıcı deneyimidir. Teşhis, tedavi veya doğrulanmış tıbbi bilgi değildir. Acil bir belirti için sağlık kuruluşuna başvur.”
- Misafir oturumu okur. Yazma, beğeni ve şikâyet hesap ve rumuz ister. Konu takibi hesap ister, rumuz istemez. Rumuz `displayName` değildir. E-posta ve gebelik tarihi yanıtta yoktur.
- Takip kaydı yalnız çağıran kullanıcıya aittir. Aynı konu bir kez takip edilir. Takipten çıkmak konuyu veya yanıtları silmez. Gizli ve silinmiş konular takip listesine girmez. Takip bildirimi, kullanıcı bu türü kapatmadıysa gelen kutusuna yazılır.
- Popüler sıra sunucudadır: yanıt sayısı, sonra beğeni sayısı, sonra son hareket. Sabit konular her iki sırada da üsttedir. Sabitleme ve çözüldü işareti `forum.moderate` ister.
- Kategori pasife alınır, silinmez. Pasif kategoriye yeni konu açılmaz. Eski görünür konular okunur.
- Gizli konu başkasına kapalıdır. Sahibi durumunu görür. Silinen konu herkese kapanır. Yanıt satırları durur.
- Eş paylaşımı forum kimliğini değiştirmez.

## İçerik türleri
- Gebelik/bilgilendirici sağlık içeriği
- Manevi içerik
- Günlük içerik ataması
- Kaynak ve editoryal referans

## İçerik güvenilirliği
- Ayet, hadis, dua ve editoryal manevi öneri birbirinden ayrılır.
- Kaynağı doğrulanamayan dini içerik yayımlanmaz.
- Tıbbi içerik uzman incelemesinden geçer.
- Haftalık gelişim içeriğinin durumları: `draft`, `review_requested`, `in_review`, `revision_requested`, `approved`, `published`, `archived`. Yazan onaylayamaz. Onaylayan yayımlayamaz. `super-admin` bu ayrımı aşar; kaynak ve tamamlık koşulları durur. Yayımlanmış satır yerinde değişmez; düzenleme yeni taslak sürüm açar.
- İçerik türü, kaynak, yazan, onaylayan, sürüm ve yayın tarihi saklanır. Mobil uygulama notu ancak `published` durumdaysa, özet, bebek ve anne metni ve en az bir kaynak varken görür. Kaynak adresinin biçimi, bilimsel doğrulama değildir. Örnek tıbbi metin yayımlanmaz.
- İçerik kişisel tıbbi öneri veya bağlayıcı dinî hüküm gibi sunulmaz.
- Doğuma hazırlıkta dua, ayet ve zikir `dogum-hazirlik` kategorisindeki yayımlanmış kayıtlardır. Niyet kartı günün `DailyIntention` kaydıdır. Tıbbi doğum önerisi değildir. Üçüncü trimesterde ana sayfada kısa kart olarak durur.
- Niyet `DailyIntention` kaydıdır. Yayın günü boşsa genel havuz adayıdır; doluysa yalnız o İstanbul gününde seçilir. Gebelik haftası niyet seçimini daraltmaz. Aynı günde birden fazla yayımlanmış niyet varsa seçim kullanıcı ve gün için sabittir. Yeni İstanbul gününde havuzda başka uygun kayıt varsa son 7 günün ataması tekrarlanmaz. Öncelik tek başına havuzun geri kalanını kapatmaz. Dua, ayet ve tefekkür kendi havuzundan seçilir. Gebelik haftasına oturan bant, haftası boş veya 0–41 olan genel kayıttan önce gelir. Tema tercihi aynı günün kilitli durağını değiştirmez. Yenileme aynı niyet metnini yeniden döndürmez. Mobil liste yayımlanmış, başlıklı ve metinli niyeti görür. Ayet, dua ve diğer duraklar `Content` üzerinde kalır ve yalnızca `published`, başlıklı, gövdeli ve en az bir kaynaklı satırı görür. Ayet ayrıca sure, ayet numarası, Arapça metin ve meal kaynağı olmadan görünmez. Meal tek yorum diye sunulmaz. Haftalık not ve boyut bu listede değildir. Günün manevi kartı, o günün ana ataması aynı kuralları geçerse görünür. Taslak ayet yayımlanmış sayılmaz. Ayrı bir reddedildi durumu yoktur; geri gönderme `revision_requested` olur. Yayımlanmış metin yerinde değişmez; düzenleme yeni taslak sürüm açar. Okuma geçmişi kullanıcı başına son 30 kayıttır. Favori misafir dahil sunucu kullanıcısına yazılır.
- Haftalık boyut karşılaştırması `type = week_size` satırıdır ve gelişim notundan ayrı okunur. Boy santimetreye, ağırlık grama çevrilerek sunulur. Baş-popo (`crown_rump`) ile baş-topuk (`crown_heel`) aynı ölçüm değildir. Benzetme tıbbi ölçüm değildir. Zorunlu alan geçersizse yanıtta `size` null olur. Geçersiz ağırlık yalnızca ağırlığı düşürür. `reviewedAt` inceleme tarihidir. Kaynağa erişim tarihi `ContentSource.accessedOn` alanındadır. Doğrulanmış ölçü kataloğu yoktur.

## Günlük ve medya
- Günlük/anı kayıtları varsayılan olarak özeldir. Anı metni loga yazılmaz. Admin paneli anı okumaz.
- Paylaşım varsayılan olarak kapalıdır. Tek istisna yonababy-CP-001: bir gebeliğe bir eş, davet ve kabul ile bağlanır. Tanıtım slaytı ve tek hatırlatma davet başlatmaz; kabulden önce gebelik verisi paylaşılmaz. Açıkken gebelik haftası, günlük içerik, yayımlanmış gelişim, anılar ve ortak hatırlatmalar görünür. E-posta, parola, oturum ve hesap ayarları görünmez. Eş, sahibin kişisel anısını veya kişisel hatırlatmasını değiştiremez. Paylaşım bitince erişim kesilir; kayıtlar silinmez. Anne, kardeş ve diğer yakınlar eklenmez.
- Medya herkese açık URL ile sunulmaz; erişim kontrollü ve gerektiğinde kısa ömürlü imzalı URL kullanılır. Fotoğraf `JournalEntry` altına `JournalMedia` ile bağlanır. `DIARY_PHOTO_ENABLED` kapalıyken dosya yazılmaz ve fotoğraf uçları 404 döner. Sağlayıcı seçilmedi. İstanbul gününde ilk fotoğraf ücretsizdir; her sonraki fotoğraf doğrulanmış bir ödüllü reklam ister. Premium fotoğraf kotası yoktur. Ayrıntı: `docs/06-api/JOURNAL_MEDIA.md`.
- Günlük ve mektup notu boş olamaz. Duygu kaydında duygu seçilir; açıklama boş kalabilir. Başlık boşsa kayıtta boş kalır; listede ilk satır veya tarih yalnızca görünüm için kullanılır.
- Gebelik haftası ve günü, kayıt anındaki aktif gebeliğin başlangıcı ve anı tarihiyle mevcut hafta hesabından yazılır. Gebelik tarihi sonradan değişirse eski anının haftası ve günü yerinde kalır. Anı tarihi değişirse ikisi yeniden hesaplanır. Gebelik yoksa anı yine kaydedilir ve hafta ile gün boş kalır.
- Misafir anıları sunucu kullanıcı kimliğine yazılır. Hesap yükseltme aynı kimliği korur. Başka bir hesapla giriş anıları taşımaz.
- Kişisel hatırlatma, günlük içerik bildiriminden ayrıdır. Günlük bildirimi kapatmak kişisel hatırlatmayı kapatmaz. Saat, cihazın yerel saatidir; gebelik günü İstanbul'da kalır. Alarm kimliği cihazda durur, sunucuya yazılmaz. Metin tıbbi talimat değildir. Kilit ekranında başlık varsayılan olarak gizlenir. Hesap silme talebi hatırlatma satırını silmez.
- Hesap silme talebi anı satırını silmez. Operasyonel silme ayrıca uygulanır.

## Favoriler
Bir kullanıcı ve içerik için tek favori ilişkisi bulunur: `(user_id, content_id)` benzersizdir.
