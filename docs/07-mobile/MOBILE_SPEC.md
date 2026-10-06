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

Oturum açıkken alt menü beş sekmedir: Ana Sayfa, Gebelik, İçerikler, Topluluk ve Profil. Gebelik sekmesi kayıtlı haftanın gelişim ekranını açar. Tarih yoksa özet kalır. Geri, gebelik özetine döner. Ana sayfadaki Sana özel yazılar, yayımlanmış gebelik yazılarını gösterir. Tümü bu yazıların listesini açar. İçerikler sekmesi manevi yolculuk ekranını açar. Ana ekran bugünün niyet, dua, ayet veya tefekkür duraklarını kısa kart olarak gösterir; tam metin ayrı ekranda açılır. Bebeğe not aynı ekranda kalır.  Tema seçimi `spiritTheme` tercihine yazılır ve aynı günün durağını değiştirmez. Kaynaksız metin seçilmez. Bebeğe not anı defterine `letter` olarak yazılır. Kaynaksız manevi metin gösterilmez. Kaynaksız mesaj yazılmaz. Kayıt ve misafir yükseltme ad, soyad ve parolanın yeniden yazılmasını ister; ad ile soyad tek `displayName` alanına yazılır. Profil sekmesi görünen ad, gebelik tarihi ve ayarları mevcut uçlarla açar. Hesap ve güvenlik, kayıtlı kullanıcıya e-posta, doğrulama, parola kimliği varsa parola değiştirme ve sıfırlama isteği, Google kimliği varsa bağ durumunu ve silme talebini açar. Misafir yalnız hesap oluşturma, giriş ve oturum kapatmayı görür. Parola sıfırlama onayı uygulamada yoktur. Tüm cihazlardan çıkış düğmesi yoktur. Gebelik tarihi takvimden seçilir. Son adet tarihi ve tahmini doğum tarihi ayrı düğmelerdir. Hafta ve gün `packages/shared` gebelik hesabının döndürdüğü değerdir. Dil, tema, gizlilik bağlantısı ve destek adresi yoktur. Karşılama, giriş, kayıt ve gebelik tarihi ekranında alt menü görünmez. Forumun kategori ve konu yığını sekme değişince korunur.

## Ana sayfa
Bilgi yoğunluğu sınırlı tutulur. Gebelik haftası, yayımlanmış haftalık ölçü, 2–41. haftanın yerel gelişim çizimi, ilgili gelişim içeriği, günlük içerik, anı alanı ve topluluk kartı sunulur. Çizim tıbbi görüntü değildir. 0 ve 1. haftada çizim yoktur. Ölçü kullanıcıdan alınmaz. Manevi tercih açıksa ana sayfada Manevi Yolculuk kartı durur; günlük atama, dua listesi ve hafta önerisine gider. Ana sayfa ayrıca bugünkü bakım hatırlatmalarını, sıradaki randevu türündeki hatırlatmayı, yedi günlük görevleri ve bugünkü anı notunu mevcut uçlardan gösterir. Belirti, anne kilosu ve bardak sayacı yoktur. Temel işlevler ücretsiz kullanıcı tarafından erişilebilir olmalıdır. Forum okuması misafir oturumuyla açılır. Yazma, beğeni ve şikâyet hesap ve rumuz ister. Topluluk ekranı Son Konular, Kategoriler, Popüler ve Takip sekmelerini açar. Arama, popüler sıra ve kategori konu sayısı sunucudan gelir. Takip sekmesi hesabın takip ettiği konuları son harekete göre gösterir. Misafir bu sekmede hesap ister. Konu ayrıntısında takip düğmesi durumuna göre değişir. Sabit ve çözüldü işaretleri gösterilir; bunları değiştirmek moderasyon yetkisidir.

## İçerik sunumu
Gebelik bilgisi ile manevi içerik görsel ve metinsel olarak ayrıştırılır. Manevi modül tercihe bağlıdır. Kaynak bilgisi içerik detayında görülebilir.

## Günlük/Anı
Kayıt oluşturma, düzenleme, silme ve medya ekleme desteklenir. Kayıtlar varsayılan olarak özeldir; paylaşım için açık kullanıcı eylemi gerekir.

## Bildirimler
Bildirim izni gerekçesiyle birlikte ve ihtiyaç anında istenir. Tercihler kolayca kapatılabilir; düşük sıklık ve kullanıcı kontrolü esastır.

## Premium
Fiyat, dönem, yenileme ve iptal koşulları satın alma öncesinde gösterilir. Satın alma/restore işlemlerinde sunucu doğrulaması esas alınır.

## Kalite
Erişilebilirlik, dinamik yazı boyutu, ekran okuyucu, ağ kesintisi ve sınırlı önbellek davranışı dikkate alınır.
