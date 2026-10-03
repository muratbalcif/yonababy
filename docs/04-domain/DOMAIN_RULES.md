# Alan Kuralları

## Gebelik
- MVP, devam eden gebeliğin takibine odaklanır.
- Hafta ve gün, tek hesapla üretilir. Girdi son adet tarihi veya tahmini doğum tarihidir. Seçilmeyen tarih 280 günle türetilir. Yaş, son adet tarihinden bugüne tamamlanan hafta ve kalan gündür. Bugün `Europe/Istanbul` takvim günüdür. 0 günden 293 güne kadar (41 hafta 6 gün) devam eden gebelik sayılır. Bunun dışındaki tarihler reddedilir.
- Kullanıcı başına aynı anda en fazla bir aktif gebelik vardır. Bu kural PostgreSQL kısmi benzersiz indeksiyle tutulur. Aktif kayıt kapatılınca silinmez, kapanış zamanı yazılır ve yeniden açılmaz. Kapanış nedeni sorulmaz. Yeni gebelik ayrı satırdır. Tarih aynı kalırsa denetim kaydı yazılmaz. Değişen tarih ve kapatma, aktör ve hedef kayıtla denetlenir.
- Gebelik tarihi ve içerik tercihleri misafir kullanıcının sunucu kimliğine yazılır. Hesap oluşturma aynı kimliği koruduğu için kayıtlar hesapta kalır. Cihazdaki kopya, son başarılı sunucu yanıtının önbelleğidir.
- İçerik tercihleri gebelik gelişimi, manevi içerik, sağlıklı yaşam ve anı defteri hatırlatmasıdır. Varsayılan olarak ilk üçü açık, anı hatırlatması kapalıdır. Bu kayıt bildirim izni istemez ve bildirim kurmaz.
- Kesin tarih sınırları, geçersiz girişler ve saat dilimi davranışı testlerle sabitlenir; bunlar ürün kapsamını değiştiren yeni kararlar değil, uygulama doğruluk ayrıntılarıdır.

## İçerik türleri
- Gebelik/bilgilendirici sağlık içeriği
- Manevi içerik
- Günlük içerik ataması
- Kaynak ve editoryal referans

## İçerik güvenilirliği
- Ayet, hadis, dua ve editoryal manevi öneri birbirinden ayrılır.
- Kaynağı doğrulanamayan dini içerik yayımlanmaz.
- Tıbbi içerik uzman incelemesinden geçer.
- Haftalık gelişim içeriğinin durumları: `draft`, `review_requested`, `in_review`, `revision_requested`, `approved`, `published`, `archived`. Yazan onaylayamaz. Onaylayan yayımlayamaz. Yayımlanmış satır yerinde değişmez; düzenleme yeni taslak sürüm açar.
- İçerik türü, kaynak, yazan, onaylayan, sürüm ve yayın tarihi saklanır. Mobil uygulama notu ancak `published` durumdaysa, özet, bebek ve anne metni ve en az bir kaynak varken görür. Kaynak adresinin biçimi, bilimsel doğrulama değildir. Örnek tıbbi metin yayımlanmaz.
- İçerik kişisel tıbbi öneri veya bağlayıcı dinî hüküm gibi sunulmaz.
- Haftalık boyut karşılaştırması `type = week_size` satırıdır ve gelişim notundan ayrı okunur. Boy santimetreye, ağırlık grama çevrilerek sunulur. Baş-popo (`crown_rump`) ile baş-topuk (`crown_heel`) aynı ölçüm değildir. Benzetme tıbbi ölçüm değildir. Zorunlu alan geçersizse yanıtta `size` null olur. Geçersiz ağırlık yalnızca ağırlığı düşürür. `reviewedAt` inceleme tarihidir. Kaynağa erişim tarihi `ContentSource.accessedOn` alanındadır. Doğrulanmış ölçü kataloğu yoktur.

## Günlük ve medya
- Günlük/anı kayıtları varsayılan olarak özeldir.
- Paylaşım varsayılan olarak kapalıdır.
- Medya herkese açık URL ile sunulmaz; erişim kontrollü ve gerektiğinde kısa ömürlü imzalı URL kullanılır.

## Favoriler
Bir kullanıcı ve içerik için tek favori ilişkisi bulunur: `(user_id, content_id)` benzersizdir.
