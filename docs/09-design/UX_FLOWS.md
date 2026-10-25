# Mobil UX akışları

Faz 1 envanteridir. İş mantığı içermez. Figma veya başka bir görsel prototip dosyası depoda yoktur. Karşılama, giriş ve kayıt yumuşak kil düzenindedir. Ana sayfa gebelik kartı, manevi kartı ve anı kartıdır. Anı ekranı yoktur. Manevi kart boş kütüphaneye gider.

## Ekran durumu

| Ekran | Durum |
|---|---|
| Açılış ve oturum kontrolü | Var. `SessionLoading` |
| Tanıtım slaytları | Var. Üç slayt. Atla ve son adım misafir devamına gider. Hesap oluşturma ayrı bağlantıdır. İçerik ve anı bu slaytlarda açılmaz |
| Misafir, giriş, kayıt, Google | Var. `/`, `/login`, `/register` |
| Parola sıfırlama isteği | Var. `/forgot-password`. Onay ekranı yok |
| Gebelik başlangıç tarihi | Misafir ve kayıtlı kullanıcı için tarih ekranı var. Son adet veya tahmini doğum seçilir. Aralık dışındaki tarihler reddedilir. Kayıt sunucudadır. Aktif gebelik kapatılınca silinmez |
| İçerik tercihleri | Ekranı var. Seçim sunucudaki kullanıcıya yazılır |
| Bildirim tercihleri | Ayrı izin ekranı yok. Anı hatırlatma tercihi saklanır. Bildirim kurulmaz ve izin istenmez |
| Ana sayfa | Var. Selamlama, gebelik kartı, günlük içerik, ilerleme, manevi kartı, anı kartı ve topluluk kartı. Günlük kart boşsa uydurma metin göstermez. Hafta sunucudandır. Çubuk 293 günlük ölçektedir; sağdaki sayı haftayı 41’e oranlar. Boyut cümlesi yalnız API `size` doluysa görünür. Anı kartı defteri açar. Topluluk kartı forumu açar. Hatırlatma kapalı olsa da defter açılır. Kalp profili açar. Oturum açıkken altta beş sekme durur: Ana Sayfa, Gebelik, İçerikler, Topluluk, Profil |
| Gebelik haftası, haftalık gelişim | Hafta, gün ve ilerleme ana sayfada. Hafta ekranında önceki, sonraki ve güncel hafta. Yayımlanmış kaynaklı not yoksa boş durum gösterilir ve tekrar denenmez. Bağlantı ve sunucu hatalarında tekrar deneme vardır. Kayıtlı not varsa o gösterilir. Boyut kartı nottan bağımsızdır ve `GET /api/v1/pregnancy/weeks/{week}` içindeki `size` alanını kullanır. `size` null ise kart gizlenir. Gebelik haftası bilinmiyorsa boyut gösterilmez. Not okunmaya devam eder. Kapatılmış gebelik güncel hafta sayılmaz |
| Manevi içerik, günlük içerik | Manevi yolculuk yayımlanmış ve kaynaklı metni `GET /api/v1/content` ile okur. Taslak gösterilmez. Kayıt yoksa boş durum kalır. Günlük öneri yalnız o günün `DailyContent` kaydı varsa görünür. Favori hâlâ yerel ve boştur |
| Anı defteri | Var. Liste, oluşturma, ayrıntı, düzenleme ve onaylı silme. Fotoğraf yok. Favoriler ayrıdır |
| Topluluk | Var. Ana sayfa kartından ve Topluluk sekmesinden açılır. Kategoriler, son konular, konu, yanıt, rumuz, beğeni ve şikâyet. Bilgi metni API `notice` alanındadır. Misafir okur. Yazma hesabı ve rumuzu ister. Forumun kendi geri yığını durur |
| Profil | Var. Yalnız görünen ad |
| Ayarlar ve gizlilik | Yok. Silme talebi ayrı ekran |
| Hesap bağlama, silme talebi | Var |

Manevi içerik, anı, premium ve bildirim ekranları sonraki mobil işlerdir. Gebelik haftası ekranı vardır.

## Akışlar

İlk açılışta oturum okunur. Oturum yoksa karşılama açılır. Misafir devam, kayıt veya Google aynı kullanıcı oturumunu ana sayfaya taşır. Giriş `/login` üzerindedir. Kayıtlı oturum uygulamayı ana sayfada açar. Ağ yokken kayıtlı token silinmez. Karşılama, bağlantı mesajı ve tekrar denemeyi gösterir. Yeni misafir, kayıt veya giriş bu oturum tutulurken başlamaz. Kullanıcı kayıtlı oturumu onayladıktan sonra bırakırsa cihazdaki token silinir. Sunucu hesabı silinmez.

Ana sayfa selamlama, gebelik kartı, iki kısa kart ve topluluk kartıdır. Hafta sunucudan gelir. Çubuk, hafta ve günü 293 güne oranlar. Sağdaki yazı haftayı 41’e böler. Kartlarda tıbbi veya manevi metin yoktur. Manevi kart boş kütüphaneye gider. Anı kartı defteri açar. Topluluk kartı forumu açar. Kalp profili açar. Tarih değiştirme, gebelik kapatma ve oturum bırakma kartın altındadır. Oturum açıkken alt menü Ana Sayfa, Gebelik, İçerikler, Topluluk ve Profil sekmeleridir. Gebelik sekmesi mevcut hafta özetini, İçerikler sekmesi manevi yolculuk, günün içeriği ve anı defterini açar. Karşılama, giriş, kayıt ve tarih ekranında alt menü yoktur. Keşfet sekmesi yoktur.

Geri, Stack üzerinden çalışır. Giriş ve kayıtta ayrıca “Geri” bağlantısı vardır. Karşılama tek ekrandır. “Yolculuğa başla” üç tanıtım slaytına gider. “Atla” ve son slayt misafir devamını açar. Hesap oluşturma slaytta ayrı bağlantıdır. Çevrimdışı kayıtlı oturum, onay olmadan bırakılmaz. Bırakma yalnızca cihazdaki oturumu siler. “Misafir olarak devam et” kısa bir açıklama ekranına gider, ardından misafir oturumu açılır. Onboarding’i bitmemiş misafir tarih, içerik tercihi ve tamam adımlarını görür. Bitmiş misafir ana sayfaya gider. Kayıtlı oturum ana sayfaya gider. Çıkış karşılama ekranına döner. Seçilen tarih ve tercihler sunucudaki kullanıcıya yazılır. Hafta ve gün hesaplanır. Bildirim izni istenmez. Giriş başarısı ana sayfaya döner. Boş anı, boş içerik ve boş favori ekranı yoktur. İzin reddi için bildirim veya medya diyaloğu yoktur.

## Prototip listesi

Tıklanabilir prototip için öncelik sırası:

1. Karşılama, giriş, kayıt, misafir ve ana sayfa. Geçişler bugün kodda vardır.
2. Gebelik tarihi, ardından hafta özeti. Kodda vardır. Cihazda bu tur doğrulanmadı.
3. Ana sayfadan haftalık gelişim ve boş manevi yolculuk kodda vardır. Günlük içerik, anı ve favorilere gidiş yoktur. Yayımlanmış manevi metin yoktur.
4. Profil, ayarlar, bildirim tercihi ve çıkış. Profil ve çıkış vardır.

## Kullanılabilirlik

Gerçek kullanıcı testi yapılmadı. İlk senaryo adayı: karşılama, misafir devam, ana sayfanın ne sunduğunu anlama, çıkış. İkinci aday: kayıt, hata mesajını okuma, geri dönme. Bu senaryolar uygulanmış sayılmaz.
