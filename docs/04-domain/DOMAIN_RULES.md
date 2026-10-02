# Alan Kuralları

## Gebelik
- MVP, devam eden gebeliğin takibine odaklanır.
- Kullanıcı gebelik tarihi ve hesaplama için gerekli girdileri sağlar.
- Hafta ve gün bilgisi tek bir ortak domain hesaplama kuralından üretilir; mobil ve backend ayrı ayrı farklı hesap yapmaz.
- Tahmini doğum tarihi ve gebelik başlangıç tarihi ilişkisi doğrulanır.
- Tarih değişikliğinde ana sayfa ve haftalık içerik yeniden hesaplanır.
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
- İçerik türü, kaynak, inceleyen/onaylayan, sürüm ve yayın tarihi saklanır.
- İçerik kişisel tıbbi öneri veya bağlayıcı dinî hüküm gibi sunulmaz.

## Günlük ve medya
- Günlük/anı kayıtları varsayılan olarak özeldir.
- Paylaşım varsayılan olarak kapalıdır.
- Medya herkese açık URL ile sunulmaz; erişim kontrollü ve gerektiğinde kısa ömürlü imzalı URL kullanılır.

## Favoriler
Bir kullanıcı ve içerik için tek favori ilişkisi bulunur: `(user_id, content_id)` benzersizdir.
