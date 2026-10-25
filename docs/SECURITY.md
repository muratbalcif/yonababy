# Güvenlik ve Mahremiyet

> Erken özettir. Kanonik kaynak: `docs/10-security/SECURITY_PRIVACY.md`. Çelişide kanonik kaynak esas alınır.

## Korunacak veri
Hesap bilgileri, gebelik tarihleri, günlük/notlar, bildirim tercihleri, satın alma referansları ve yönetim kayıtları.

## Asgari kontroller
- TLS ve güvenli oturum yönetimi
- Sunucu tarafı doğrulama ve yetkilendirme
- Kaynak sahipliği kontrolü ve IDOR testleri
- Rate limiting ve kötüye kullanım koruması
- Secret yönetimi ve ortam ayrımı
- Hassas veriyi log/analytics/crash raporlarından dışlama
- Yönetim işlemleri için rol bazlı erişim ve denetim izi
- Yedekleme, geri yükleme ve saklama politikası
- Hesap silme ve veri dışa aktarma akışları
- Bağımlılık ve güvenlik güncellemeleri

## KVKK ve mağaza gereksinimleri
Veri sorumluluğu, işleme amaçları, hukuki dayanak, aydınlatma, açık rıza gerekliliği, saklama süresi, yurt dışına aktarım ve kullanıcı hakları uzman/hukuk incelemesiyle netleştirilmelidir. Bu doküman hukuki görüş değildir.

## Analitik
Yalnızca ürün kararları için gerekli, mümkün olduğunca toplulaştırılmış olaylar ölçülür. Günlük metni, dini tercih çıkarımı veya gereksiz sağlık ayrıntısı analitik olayı olarak gönderilmez.
