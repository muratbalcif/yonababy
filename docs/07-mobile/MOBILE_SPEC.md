# Mobil Uygulama Spesifikasyonu

## Teknoloji
Android Kotlin + Jetpack Compose. iOS ayrı native istemci. Ayrıntı: yonababy-MB-001. Expo kalkar.

## Temel gezinme
- Onboarding ve hesap akışı. Tanıtım üç slayttır; her slayt yerel bir çizim gösterir: gelişim, manevi içerik, anı. Kurulumun üçüncü adımı hazır ekranıdır.
- Ana sayfa
- Gebelik haftası detayları
- Manevi/günlük içerik
- Anı defteri
- Topluluk (rumuzlu forum)
- Premium
- Ayarlar ve gizlilik

Oturum açıkken alt menü beş sekmedir: Ana Sayfa, Gebelik, İçerikler, Topluluk ve Profil. Gebelik sekmesi kayıtlı haftanın gelişim ekranını açar. Tarih yoksa özet kalır. Geri, gebelik özetine döner. Ana sayfa bugünün gebelik, gelişim, manevi ve günlük kartlarını gösterir. Günlük keşif kartı yumuşak pembe zemindedir; kategori ve gebelik haftası varsa görünür, başlık ile en fazla iki satır açıklama durur. Tümünü gör yoktur. Kartın tamamı bugünün kaydını açar. Gebelik Rehberi önerisinden en fazla üç yayımlanmış yazı ayrı bölümde durur. Yazı yoksa bu bölüm yer kaplamaz. İçerikler sekmesi manevi yolculuk ekranını açar. Ana ekran bugünün niyet, dua, ayet veya tefekkür duraklarını kısa kart olarak gösterir; kartların altında banner reklam yoktur. İkinci karttan sonra bir yerel reklam durur. Tam metin ayrı ekranda açılır. Bebeğe not aynı ekranda kalır.  Tema seçimi `spiritTheme` tercihine yazılır ve aynı günün durağını değiştirmez. Kaynaksız metin seçilmez. Bebeğe not anı defterine `letter` olarak yazılır. Kaynaksız manevi metin gösterilmez. Kaynaksız mesaj yazılmaz. Kayıt ve misafir yükseltme ad, soyad ve parolanın yeniden yazılmasını ister; ad ile soyad tek `displayName` alanına yazılır. Profil sekmesi görünen ad, gebelik tarihi ve ayarları mevcut uçlarla açar. Hesap ve güvenlik, kayıtlı kullanıcıya e-posta, doğrulama, parola kimliği varsa parola değiştirme ve sıfırlama isteği, Google kimliği varsa bağ durumunu ve silme talebini açar. Misafir yalnız hesap oluşturma, giriş ve oturum kapatmayı görür. Parola sıfırlama onayı uygulamada yoktur. Tüm cihazlardan çıkış düğmesi yoktur. Gebelik tarihi takvimden seçilir. Son adet tarihi ve tahmini doğum tarihi ayrı düğmelerdir. Hafta ve gün `packages/shared` gebelik hesabının döndürdüğü değerdir. Dil ve tema seçimi yoktur. Gizlilik ekranı taslak politikayı https bağlantısıyla açar. Destek adresi yoktur. Karşılama, giriş, kayıt ve gebelik tarihi ekranında alt menü görünmez. Forumun kategori ve konu yığını sekme değişince korunur.

## Ana sayfa
Bugün ekranı kayıtlı gebelik haftasını, yayımlanmış haftalık gelişimin kısa önizlemesini, bugünün yayımlanmış günlük içeriğini, günün manevi durağını, dua varsa duasının mealini ve anne günlüğü girişini gösterir. Android ana sayfa beyaz zeminde hafta kartı, özet, gelişim, günün ayet, dua, düşün ve niyet satırları, yayımlanmış günlük mesaj ve yatay günlük listeyi mevcut uçlardan gösterir. İlerleme çubuğu 40 haftaya sınırlıdır; 40’ı aşan haftada kalan süre sıfırın altına inmez. Hafta sunucudan gelir. Konum, takipçi ve ayrı sağlık, beslenme veya egzersiz ekranı yoktur. Sonraki kontrol yalnız kayıtlı randevu veya kontrol hatırlatması varsa görünür. Ruh hali ana sayfada kaydedilmez; anı ekranındaki duygu kaydı durur. Android anı defteri beyaz zeminde yazılır; liste kapak ya da tür ikonu gösterir ve indeksle seçilen süs görseli yoktur. Fotoğraf hakkı ile ödüllü reklam doğrulaması aynıdır. Android forumda yoruma yanıt iki seviyelidir; alt yanıtlar açılınca sayfalanır. Misafir okur, yazmak için giriş gerekir. Günlük keşif kartı bugünün kaydını mevcut okuma ekranında açar; geri ana sayfaya döner ve Ana Sayfa seçili kalır. `readings` listesi ayrı durur. Listeden açılan kayıt geri listeye döner. Hafta ve gün sunucunun döndürdüğü değerdir. Hafta kartı 2–41. haftanın yerel gelişim çizimini gösterir. Tam metin ilgili ekranda açılır. Bir kartın yüklenememesi diğerlerini kapatmaz. Misafir aynı ekranı görür; giriş penceresi açılmaz. Fotoğraf alanı yoktur. Belirti, anne kilosu ve bardak sayacı yoktur. Temel işlevler ücretsiz kullanıcı tarafından erişilebilir olmalıdır. Topluluk Son listesinde her dört konudan sonra bir yerel reklam durur. Reklam kapalıysa liste yalnız konuları gösterir. Forum okuması misafir oturumuyla açılır. Yazma, beğeni ve şikâyet hesap ve rumuz ister. Topluluk ekranı Son, Kategori, Popüler ve Takip sekmelerini açar. Konu kartında rumuz, kısa önizleme, cevap ve beğeni sayısı durur. Gebelik haftası ve e-posta gösterilmez. Bebeğim sekmesi isim keşfini açar. İsim gebelik kaydındaki `babyName` alanına yazılır. Keşif en fazla 3 karakter ister; cinsiyet zorunlu değildir. İlk sayfa 20 isimdir ve devam imleciyle gelir. Mobil üçüncü taraf isim sitesine istek atmaz. Ana sayfa isim yoksa keşif kartını, isim varsa bebeğin adını gösterir. Anne günlüğü mektubu kayıtlı adı kullanır. Ana sayfada ritüel, randevu, görev ve topluluk kartı yoktur. Gebelik Rehberi önerisi en fazla üç yayımlanmış yazıdır. Ana sayfa bugünün günlük kaydını ister. Arama, popüler sıra ve kategori konu sayısı sunucudan gelir. Takip sekmesi hesabın takip ettiği konuları son harekete göre gösterir. Misafir bu sekmede hesap ister. Konu ayrıntısında takip düğmesi durumuna göre değişir. Sabit ve çözüldü işaretleri gösterilir; bunları değiştirmek moderasyon yetkisidir.

## Doğuma hazırlık
Üçüncü trimester doğuma hazırlık içeriği ana sayfa kartı olarak açılmaz. Ekran mevcut manevi ayrıntıyı kullanır. İçerik `dogum-hazirlik` kategorisinden gelir. Tıbbi doğum önerisi yazılmaz. Doğum Çantam ana sayfa, profildeki gebelik yolculuğu ve doğuma hazırlık ekranından açılır. Açıldığı sekme seçili kalır. İlerleme yalnız çantaya konan ürünlerdendir. Liste genel bir hazırlık önerisidir.

## Tahlil ve kontroller
Tahlil ve Kontrollerim ana sayfadaki Yaklaşan Kontroller ve profildeki Sağlık Takvimim satırından açılır. Bebeğim ekranında bu bağlantı yoktur. Açıldığı sekme seçili kalır. Liste sunucudaki gebelik günü pencerelerini kullanır. İkili, NIPT, üçlü ve dörtlü tarama birbirinin yerine geçen seçeneklerdir. Uygulama sonucu yorumlamaz.

## Doğum çantası
Android ve iOS aynı `GET /api/v1/hospital-bag` yanıtını kullanır. Ekranın iç sekmeleri Çantam, Hazır Listeler ve Önerilerdir. Alt menü değişmez; açıldığı sekme seçili kalır. Misafir de sunucu kullanıcısıdır; hesap bağlanınca aynı kullanıcı kimliği ve işaretler kalır. Başarısız kayıt önceki durumu ekranda bırakır.

## Gebelik Rehberi
Android ve iOS yayımlanmış yazıları `GET /api/v1/pregnancy-guide` ile okur. Liste tek dikey kaydırmadadır. Kategoriler yatay kayan tek satır çiplerdir. Ana sayfa aynı hesabın `suggested` listesinden en fazla üç yazıyı gösterir; ilki öne çıkan kart, sonrakiler satırdır. Kapak yalnız `https` adresiyse görünür. Tümünü gör listeyi açar. Kart yazı detayına gider. Ana Sayfa'dan açılınca sekme değişmez. Yazı detayında başlık bir kez durur, tarih Türkçe yazılır, kaydet ve paylaş üst çubuktadır. Detaydan geri listeye döner; kategori ve kaydırma durur. Liste geri ana sayfaya döner. Görünür her üç yazıdan sonra, arkada başka yazı varsa native reklam durur. Reklam yüklenmezse boşluk kalmaz. Reklam kapısı yaş, onay ve birim hazırlığını kullanır. Topluluk listesinde her üç sorudan sonra banner durur. Geçiş reklamı her dördüncü girişte açılır. Debug derlemesi Google örnek uygulama kimliğini ve örnek birimleri kullanır. Tahlil satırı ve doğum çantası aynı Gebelik Rehberi ekranını açar. Bebeğim ekranında tahlil ve haftalık yazı bağlantısı yoktur. Gelişim kartından sonra bir yerel reklam durur. Hafta önerisi sunucudaki gebelik gününü kullanır ve kişiye özel tavsiye değildir. Önceden açılmış yazı ağ kesilince yerelde kalır. Taslak listede yoktur. Günlük keşif bu listeden ayrıdır. Ana sayfada doğuma hazırlık kartı ve küçük iyilik kartı yoktur.

## İçerik sunumu
Gebelik bilgisi ile manevi içerik görsel ve metinsel olarak ayrıştırılır. Manevi modül tercihe bağlıdır. Kaynak bilgisi içerik detayında görülebilir.

## Günlük/Anı
Kayıt oluşturma, düzenleme, silme ve medya ekleme desteklenir. V1 ekranı günlük, bebeğe mektup ve duygu seçer. Fotoğraf alanı kapalıdır. Kayıtlar varsayılan olarak özeldir; paylaşım için açık kullanıcı eylemi gerekir.

## Bildirimler
Bildirim izni gerekçesiyle birlikte ve ihtiyaç anında istenir. Tercihler kolayca kapatılabilir; düşük sıklık ve kullanıcı kontrolü esastır.

## Premium
Fiyat, dönem, yenileme ve iptal koşulları satın alma öncesinde gösterilir. Satın alma/restore işlemlerinde sunucu doğrulaması esas alınır.

## Kalite
Erişilebilirlik, dinamik yazı boyutu, ekran okuyucu, ağ kesintisi ve sınırlı önbellek davranışı dikkate alınır.
