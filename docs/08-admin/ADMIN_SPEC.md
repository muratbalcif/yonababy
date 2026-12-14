# Yönetim Paneli

## Teknoloji ve amaç
Next.js tabanlı yönetim paneli; içerik editoryal sürecini, rol ve operasyon işlemlerini yönetir. Herkese açık tanıtım ve gizlilik sayfası bu uygulamada yoktur. Onlar `apps/web` içindedir.

## İçerik iş akışı
1. Taslak oluşturma
2. İçerik türünü belirleme
3. Kaynak/telif kontrolü
4. İlgili uzman incelemesi
5. Onay
6. Sürüm ve yayın tarihi kaydı
7. Planlı veya anlık yayın
8. Geri bildirim ve revizyon

## İçerik güvenliği
- Dini ve tıbbi içerik için uygun ayrı inceleme gereklidir.
- Onaysız/taslak içerik mobil kullanıcıya gösterilmez.
- Ayet, hadis, dua ve editoryal manevi öneriler etiketlenir. Yönetim `/content/spirit` altındadır. Bugünün niyeti `/content/intentions` sayfasındadır: liste, arama, durum ve yayın günü süzgeci, taslak, yayın, arşiv ve taslak silme. `content.publish` ile Hazır niyetleri aktar, katalogdaki eksik niyetleri ekler; var olan metni değiştirmez. Tarihi boş yayımlanmış niyet genel havuza girer. Yetkiler `content.view`, `content.edit`, `content.publish` ve `content.archive` dir. Yeni yetki adı açılmaz. Günlük içerik listesinde satıra tıklamak metni modalda açar; yayın ve pasife alma satırdaki düğmelerde kalır.
- Kaynağı doğrulanamayan içerik yayımlanmaz.
- Doğum çantası `/content/hospital-bag` altındadır. `content.view` kataloğu okur, `content.edit` kategori, hazır ürün, hazır liste ve öneriyi yazar. Yeni yetki adı açılmaz. Kullanıcı notu bu sayfada yoktur. Ürünü pasife almak şablonu silmez. Liste üyeliği kullanıcı çantasını silmez.
- Gebelik Rehberi `/content/pregnancy-guide` altındadır. `content.view` okur. `content.edit` taslak ve kategori yazar. İnceleme, onay, yayın ve arşiv mevcut içerik yetkilerini kullanır. Yeni makale taslak başlar. Yazan onaylayamaz, onaylayan yayımlayamaz. Kaynaksız yazı onaylanmaz.
- Tahlil tanımları `/content/prenatal-tests` altındadır. `content.view` okur, `content.edit` gün aralığı, kaynak, rehber sürümü, sıra ve aktif durumu yazar. Kullanıcı dosyası ve kişisel sonuç bu sayfada yoktur.
- Bebek isimleri `/content/baby-names` altındadır. Liste üstünde yeni isim ekleme `/content/baby-names/new` sayfasına gider; düzenleme `/content/baby-names/{id}` sayfasındadır. `content.edit` taslak yazar; kayıt `isActive` false başlar. `content.publish` yayına alır, `content.archive` yayından çeker. Anlam boş bırakılabilir. Tohumla gelen anlam kaynaktan kontrol edilmediği için uygulamada görünmez; editör kaynaklı metni yazıp kaydedince görünür. Yeni yetki adı açılmaz.
- Hadis ekranındaki Türkçe çeviri kartı kapalı başlar. Açılınca çeviri, onay ve durum aynı uçlarda durur.
- Hadis yönetimi `/content/hadith` altındadır. Liste süzülür ve sayfalanır; satır detayı çekmecede açılır. Onay, red, doğrulama, yayın ve yeniden çeviri mevcut uçları kullanır. `Hadislerin hepsini yayınla` yalnız yayın koşullarını karşılayan kayıtları `POST /api/v1/admin/quran/hadith/publish` ile yayına alır. Yeni yetki adı açılmaz.

## Haftalık gelişim
Yönetim ekranları `/content` ve `/content/{hafta}` altındadır. Hafta aralığı mobil hesapla aynıdır: tamamlanan hafta 0–41. Liste boş haftayı “içerik yok” diye gösterir.

Durumlar: taslak, inceleme bekliyor, incelemede, revizyon gerekli, onaylandı, yayımlandı, arşivlendi. Karşılıkları `draft`, `review_requested`, `in_review`, `revision_requested`, `approved`, `published`, `archived`.

Metin alanı düz yazıdır. Kaynak adresi yalnızca http veya https biçiminde kontrol edilir. Bu kontrol bilimsel doğrulama değildir.

Yayımlanmış metin kaydedilince yeni taslak sürüm açılır. Mobil uygulama önceki `published` sürümü göstermeye devam eder.

## Haftalık boyut

Boyut, hafta sayfasındaki **Boy ve ağırlık** bölümünden düzenlenir. Gelişim metninden ayrı kaydedilir; aynı durumları, yetkileri ve yazan/onaylayan/yayımlayan ayrımını kullanır. Boy cm, ağırlık gram girilir. Benzetme, boy, kaynak adı ve adresi ile kaynağın kontrol edildiği tarih olmadan incelemeye gönderilemez; ağırlık isteğe bağlıdır. Yayındaki ölçü, yeni taslak yayımlanıncaya kadar durur. Referans aktarımı yalnız taslak açar. Sütunlar `Content` tablosundadır. Kayıt `type = week_size` olur. Gelişim notuyla aynı satırda tutulmaz.

Alanlar: `comparisonName`, `lengthValue`, `lengthUnit` (`mm` veya `cm`), `lengthMeasurementType` (`crown_rump` veya `crown_heel`), `weightValue`, `weightUnit` (`g` veya `kg`, ikisi birlikte boş kalabilir), `imageKey`. Kaynak `ContentSource` satırındadır. İnceleme tarihi `reviewedAt` alanıdır. `accessedOn` erişim tarihidir.

Yayın kuralı: durum `published` olmadan `size` null döner. Kaynak adı, http veya https adresi, inceleme tarihi, pozitif boy ve ölçü türü zorunludur. Biri geçersizse `size` null olur. Geçersiz ağırlık yalnızca `weight` alanını düşürür. API boyu santimetre, ağırlığı gram döndürür. Görsel yerel anahtardır. Dış görsel adresi kullanılmaz. Doğrulanmış ölçü kaydı ve ölçü illüstrasyonu bu depoda yoktur. Haftalık gelişim çizimleri 2–41 için uygulamada yerel dosyadır; ölçü kaydının `imageKey` değeri değildir.

## Yetki ve denetim
- Yetkiler: `content.view`, `content.edit`, `content.review`, `content.approve`, `content.publish`, `content.archive`. Forum için `forum.view`, `forum.moderate`, `forum.delete` ve `forum.category.manage` vardır. Forum ekranı konuları listeler; konu çekmecesinde yanıtlar görünür. Gizlemek ve geri açmak `forum.moderate` ister. Silmek ayrı izindir: `forum.delete`. Silme her yazarın konu ve yorumunda çalışır, satırı düşürmeden durumu `deleted` yapar, panelden geri alınamaz ve bekleyen şikâyetleri kapatır. Hazır rollerin hiçbiri `forum.delete` içermez; `super-admin` kapsar, başka role `permissions.manage` ile eklenir. Bildirim ayarı `notifications.config.view` ve `notifications.config.manage` ister; yönetmek görüntülemeyi de kapsar. Gün içi program aynı ayar yetkisini kullanır. Deneme gönderimi `notifications.send` ister. Cihaz listesi `notifications.devices.view`, hedefli gönderim `notifications.send` ister. Cihazı görmek göndermeyi açmaz. Eski sistem duyurusu `content.publish` ile durur. Reklamlar sayfası aynı içerik yetkisiyle yerleşim sıklığını kaydeder. `permissions.manage` rol atar. İçerik yetkisi forum yetkisi vermez. `super-admin` izin satırı olmadan hepsini kapsar. Menü, `GET /admin/access/session` sonucuna göre gizlenir. `Oturum doğrulanamadı` cevabı erişim belirtecini siler ve giriş ekranını açar. Sunucu aynı izni tekrar kontrol eder.
- Yetki `StaffPermission` satırıdır ve API’de doğrulanır. Giriş yapmak yayın hakkı vermez.
- Örnek veya sahte inceleyen kimliği yoktur. Satır, mevcut bir kullanıcıya elle bağlanır.
- Yazan kişi kendi içeriğini onaylayamaz. Onaylayan kişi aynı içeriği yayımlayamaz. `super-admin` bu ayrımı aşar. Kaynak ve tamamlık koşulları durur.
- Durum değişiklikleri `AuditLog` içine hedef ve not ile yazılır.
- Hesap silme talebi listesi yönetici rolü seçilmediği için kapalı kalır.
