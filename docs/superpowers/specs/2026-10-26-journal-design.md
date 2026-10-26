# Anı defteri tasarım önerisi

Durum: Kullanıcı önce öneriyi görmek istedi; önizlemede Zaman çizgisi seçildi ve anı oluşturma editörünün geliştirilmesi istendi. Kullanıcı zaman çizgisi ve editörün Android/iOS uygulamasını onayladı (26 Ekim). İnteraktif öneri örnek metinler içerir; hiçbir kullanıcı anısını okumaz veya kaydetmez.

## Mevcut ekran ve amaç

Android ve iOS aynı kişisel anı verisini farklı yoğunlukta gösteriyor. Android'de hatıra kitabı önizlemesi ve yeni anı eylemi üst alanı paylaşıyor. iOS listesinde tarihe ek olarak tekrar eden süs çizimleri bulunuyor; yazma ekranında metin alanından önce çok sayıda kontrol var. Amaç yazmayı ve geçmiş anıları okumayı kolaylaştırmak; mevcut fotoğraf, kayıt, kitap ve sayfalama akışlarını korumak.

## Önerilen seçenek: Sakin günlük

- Beyaz zemin, mevcut fuşya vurgu ve mevcut ortak tipografi. Kompakt geri çubuğu, “Anne Günlüğüm” başlığı ve tek kısa açıklama.
- Yeni anı yazmayı öne çıkaran yumuşak renkli alan. Mevcut hatıra kitabı önizlemesi ikinci bir bağlantı olarak erişilebilir kalır.
- Yüklenmiş anılar ay/tarih sırasıyla gösterilir. Kartta tarih ve varsa kayıtlı gebelik haftası, başlık ve iki satır önizleme bulunur. Duygu isteğe bağlı küçük etikettir.
- Kullanıcının gerçek fotoğrafı varsa küçük kapak; yoksa kayıt türünün sade ikonu. Sıra indeksinden seçilen süs çizimleri ve işlevi olmayan favori simgesi kaldırılır.
- Detayda bir başlık, okunabilir tam metin ve gerçek görseller; düzenleme görünür eylemdir. Silme açık onayla mevcut davranışı sürdürür.

Bu seçeneği öneriyorum: mevcut kart diliyle uyumlu ve hem listeyi taramaya hem yazmaya alan ayırıyor.

## Alternatif: Zaman çizgisi

Tarih solda dar bir sütunda, anılar sağda metin ağırlıklı ilerler. Daha büyük editoryal başlık ve ince ayırıcılar kullanır. Uzun bir kişisel günlük hissi güçlüdür; gerçek fotoğraflar çoğaldığında ve büyük yazı boyutunda kart düzeni kadar esnek değildir. Yeni anı ve kitap bağlantısı aynı şekilde erişilebilir kalır.

## Her iki seçenekte yazma

- Tarih küçük bir native takvim kontrolünden seçilir. API tarih biçimi değişmez.
- Tür seçimi ve isteğe bağlı başlıktan sonra geniş, rahat metin alanı gelir. Mevcut türler ve eski kayıtların türleri korunur; önizlemede temel türler gösterilir.
- İlham ve fotoğraf, yazı alanının altında ikincil eylemlerdir. İlham seçimi metni kendiliğinden değiştirmez.
- Duygu seçimi isteğe bağlıdır; olumlu duygu seçmeye zorlamaz. Kaydet tek ana eylemdir.
- Kaydedilmemiş değişiklik uyarısı, fotoğraf hazırlama/yükleme ve mevcut reklam onayı korunur. Yeni satın alma, API, filtre veya arama özelliği eklenmez.

## Durumlar ve doğrulama

Boş liste ilk anıyı yazmayı önerir. Yükleme/hata/çevrimdışı durumları açıkça ayrılır. Mevcut listeyi etkileyen yenileme hatası kullanıcı verisi kaybolmuş izlenimi vermemelidir. Misafir verisinin aynı misafir hesabına bağlı olduğu mevcut açıklama korunur.

Uygulama aşamasında Android ve iOS aynı içerik hiyerarşisini kullanacak; native bileşenler, en az 44–48 birim dokunma alanı, büyük yazı, ekran okuyucu, klavye, dar ekran, sayfalama ve kaydetmeden geri dönüş kontrol edilecek. Yeni metinlerin tamamı mevcut yerelleştirme kaynaklarına eklenecek. Hesap değiştirme ve bekleyen fotoğraf işlemlerine ilişkin güvenlik düzeltmeleri tasarım onayından bağımsızdır.

## 26 Ekim — yazma editörü önerisi

Zaman çizgisiyle uyumlu, yazı odaklı tek ekran. Üst çubukta kapat, Yeni anı ve Kaydet; altında kompakt tarih ve anı türü. İsteğe bağlı başlık, büyük çerçevesiz yazı alanı ve rahat satır aralığı ekranın çoğunu kaplar. Duygu ve ilham kontrolleri gerekince açılır; fotoğraf eylemi yazının altındaki araç alanında kalır. Sekiz mevcut duygu seçeneği korunur.

Önerilen küçük editör işlevleri: metin geri al/yinele, 4000 UTF-16 karakter sayacı ve kaydetmeden okuma önizlemesi. Yazı biçimlendirme/HTML, yeni veri alanı veya otomatik sunucu kaydı yoktur. İlham yalnız açık Metne ekle eylemiyle mevcut yazının sonuna eklenir; sınırı aşarsa yazı korunur. Tarih native seçim, kayıt ve fotoğraf işlemleri mevcut sözleşmeyle devam eder. Kaydet eylemi klavye açıkken de erişilebilir olmalıdır. Klavye kapatma native araçlarla sağlanır.

İnteraktif editör önerisi örnek yazıyla açılır; gerçek kayıt yapmaz. Geri al/yinele, duygu, ilham ekleme ve okuma önizlemesi yerel olarak denenebilir. Tasarımın native uygulanması kullanıcının önizleme değerlendirmesinden sonraki adımdır.

## Onaylı ana sayfa davranışı

Ana sayfadaki Bugününü yaz eylemi Anı defterim olarak anı listesine gider; yeni düzenleyici kendiliğinden açılmaz. Buradan açılan anı defteri Ana Sayfa sekmesi altında kalır ve geri Ana Sayfa’ya döner. Diğer giriş noktalarının kendi dönüş hedefi korunur.
