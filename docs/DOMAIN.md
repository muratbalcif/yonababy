# Alan Kuralları

> Erken özettir. Kanonik kaynak: `docs/04-domain/DOMAIN_RULES.md`. Çelişide kanonik kaynak esas alınır.
>
> Açık nokta: başlangıç tarihi türleri (son adet, tahmini doğum, klinik tarih) bu özette önerilir. Karar kaydında tarih sınırları henüz kilitli değildir. Durum adları (taslak, incelemede, onaylandı, yayınlandı, arşivlendi) `.cursor/rules/60-content-domain.mdc` ile aynıdır; analiz ayrı bir "reddedildi" durumu tanımlamaz.

## Gebelik zaman çizelgesi
- Uygulama başlangıç verisini kullanıcıdan açıkça alır.
- Başlangıç tarihinin anlamı (son adet tarihi, tahmini doğum tarihi veya klinik olarak belirlenmiş tarih) veri modelinde ayrı belirtilmelidir.
- Gebelik haftası hesabı tek bir domain fonksiyonunda yapılır ve sınır durumları test edilir.
- Sonuç yaklaşık bilgilendirme olarak sunulur; klinik tarihle farklılık olabileceği belirtilir.
- Tarih hesaplarında saat dilimi ve gün başlangıcı kaynaklı bir günlük kayma oluşmamalıdır.

## İçerik türleri
- Haftalık gebelik bilgilendirmesi
- Manevi içerik: ayet, dua, hadis veya açıklama
- Günlük öneri/bilgi
- Editoryal duyuru

## İçerik yaşam döngüsü
Taslak → incelemede → onaylandı → yayınlandı → arşivlendi.
Yayınlanmış içerik değişiklikleri sürümlenmeli; geçmiş kayıt sessizce değiştirilmemelidir.

## Manevi içerik
- Kaynak ve kaynak türü zorunlu alan olarak değerlendirilir.
- Orijinal metin, çeviri ve editoryal açıklama birbirinden ayrılır.
- Doğrulama ve onay kaydı tutulur.
- Kullanıcıya kişisel dini hüküm veya gebelik sonucu hakkında kesin vaat verilmez.

## Günlük
- Kullanıcı yalnızca kendi kayıtlarını okuyup değiştirebilir.
- Günlük içeriği hassas veridir; analitik ve loglara gönderilmez.
- Silme ve dışa aktarma davranışı ürün ve hukuki gereksinimlerle netleştirilir.
