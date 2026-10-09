# NUR — Kimlik açık işleri

> Eski başlık bu işi Faz 1 sayıyordu. Resmi sırada kimlik Faz 3’tür. Üretim, VPS ve yedek provası Faz 11’dir. Veri işleme envanteri ve güvenlik testleri Faz 10’dadır. Faz sınırları: `docs/14-decisions/PHASES.md`.

**Belge türü:** Proje takip ve karar kaydı
**Faz:** Faz 3 — Kimlik ve kullanıcı yönetimi
**Durum:** AÇIK
**Kapanış kararı:** Üretim ve operasyon kabul kriterleri doğrulanmadı.

## 1. Genel durum

Kimlik modülünün mevcut kodu korunacaktır. Bu kayıt, eksik üretim entegrasyonlarını ve operasyonel gereksinimleri tamamlamak için hazırlanmıştır.

| Alan                       | Mevcut durum                            | Kapanış koşulu                                |
| -------------------------- | --------------------------------------- | --------------------------------------------- |
| E-posta/parola             | Kod ve otomatik testler mevcut          | Gerçek ortam uçtan uca test                   |
| Misafir oturumu            | Kod ve izole PostgreSQL testleri mevcut | Android cihaz testi                           |
| Refresh token              | Otomatik testler geçti                  | Gerçek cihazda oturum ve yenileme testi       |
| Profil                     | Kod mevcut                              | Gerçek ortamda profil akışı testi             |
| Hesap silme talebi         | Kullanıcı tarafı mevcut                 | Yönetici operasyonu ve gerçek ortam testi     |
| Google girişi              | Kod mevcut, canlı yapılandırma yok      | Gerçek Google hesabıyla test                  |
| Veritabanı                 | İzole test ortamı doğrulandı            | Hedef DB seçimi, yedek ve kontrollü migration |
| Parola sıfırlama           | Token akışı lokal testte var            | Cloudflare bağlı; üretim gönderimi açılmadı. Android sıfırlaması Firebase’te |
| Yönetici operasyonu        | Eksik                                   | Rol, yetki ve silme talebi işleme akışı       |
| Rate limit                 | Süreç belleğinde                        | Dağıtık ortam kararı ve doğrulama             |
| Misafir saklama politikası | Karar bekliyor                          | Ürün politikası ve uygulama                   |

## 2. Açık teknik işler

### T-01 — Hedef veritabanının belirlenmesi

**Durum:** Bekliyor
**Öncelik:** Kritik
**Bağımlılık:** Ürün/altyapı kararı

Yapılacaklar:

- NUR için kullanılacak hedef PostgreSQL ortamını belirle.
- Bağlantı bilgilerini güvenli şekilde yapılandır.
- Şema ve migration geçmişini incele.
- Migration öncesi yedek al ve geri yüklenebilirliğini doğrula.
- Migration planını hazırla.
- Yetkili onay olmadan migration uygulama.

**Kabul kriterleri:**

- Hedef ortam açıkça tanımlanmış olmalı.
- Yedek doğrulaması kayıt altına alınmalı.
- Migration sırası ve beklenen şema değişiklikleri onaylanmalı.
- Migration sonrası kontrol planı hazırlanmalı.

**Kanıt:** Yedek doğrulama kaydı, migration çıktısı ve şema karşılaştırması.

### T-02 — Google kimlik doğrulama entegrasyonu

**Durum:** Bekliyor
**Öncelik:** Yüksek
**Bağımlılık:** Google Cloud yapılandırması

Yapılacaklar:

- Google Cloud projesini belirle.
- Android istemci kimliğini ve imza parmak izlerini yapılandır.
- Gerekli mobil istemci kimliklerini ve API audience listesini ayarla.
- Gerçek Google hesabıyla kayıt, giriş ve hesap bağlama senaryolarını test et.
- Hatalı, süresi dolmuş ve yanlış audience içeren tokenları test et.

**Kabul kriterleri:**

- Gerçek Google girişi başarılı olmalı.
- Doğrulanmamış e-posta ve geçersiz token reddedilmeli.
- Mevcut hesaba otomatik ve izinsiz hesap birleşmesi olmamalı.
- Hata yanıtlarında hassas belirteç bulunmamalı.

**Kanıt:** Yapılandırma kontrolü ve hassas bilgi içermeyen test sonuçları.

### T-03 — Android fiziksel cihaz testleri

**Durum:** Bekliyor
**Öncelik:** Yüksek
**Bağımlılık:** Bağlı Android cihaz ve test ortamı

Test senaryoları:

- Misafir devam
- E-posta ile kayıt ve giriş
- Google ile giriş
- Uygulama kapatılıp açıldığında oturumun korunması
- Refresh token yenileme
- Çıkış
- Hesap bağlama
- Silme talebi oluşturma
- Silme talebini iptal etme
- Ağ kesintisi ve yeniden bağlantı
- SecureStore verisinin doğru yönetilmesi

**Kabul kriterleri:**

- Her senaryo gerçek cihazda uygulanmalı.
- Başarısız senaryolar hata kaydıyla takip edilmeli.
- Ağ kesintisi nedeniyle geçerli token gereksiz yere silinmemeli.
- Güvenlik gerektiren durumlarda geçersiz oturum temizlenmeli.

**Kanıt:** Senaryo bazlı test sonuçları ve cihaz/uygulama sürümü bilgisi.

### T-04 — Yönetici hesap silme operasyonu

**Durum:** Eksik
**Öncelik:** Kritik
**Bağımlılık:** Yönetici kimliği ve rol kararı

Yapılacaklar:

- Mevcut admin kimlik doğrulamasını incele.
- Yönetici rolü ve yetkilendirme modelini belirle.
- Bekleyen talepleri listeleme ve detay görüntüleme işlevlerini tasarla.
- Talep durumlarını yönetme akışını oluştur.
- İşlemi yapan yöneticiyi ve işlem geçmişini kaydet.
- Silme, anonimleştirme ve yedek politikalarına göre operasyonu tanımla.

**Kabul kriterleri:**

- Yetkisiz kullanıcı talepleri görememeli veya işleyememeli.
- Her işlem denetlenebilir olmalı.
- Talep oluşturulması, silmenin tamamlandığı anlamına gelmemeli.
- `completed` durumunun hangi veri işlemini ifade ettiği açıkça tanımlanmalı.

**Kanıt:** Yetkilendirme testleri, operasyon senaryoları ve audit kayıtları.

### T-05 — Parola sıfırlama

**Durum:** Taslak aşamasında
**Öncelik:** Yüksek
**Bağımlılık:** E-posta sağlayıcısı ve ürün kararları

Yapılacaklar:

- E-posta sağlayıcısını seç.
- Gönderen alan adını yapılandır.
- Token üretimi, hash saklama ve süre politikasını belirle.
- Tek kullanımlık token tüketimini uygula.
- Kullanıcı varlığını açığa çıkarmayan yanıtlar kullan.
- Gönderim hatası ve tekrar deneme davranışını belirle.
- Başarılı parola değişikliğinden sonra oturum politikasını uygula.

**Kabul kriterleri:**

- Token tek kullanımlık ve süre sınırlı olmalı.
- Token veritabanında düz metin saklanmamalı.
- Geçersiz ve süresi dolmuş tokenlar reddedilmeli.
- E-posta gönderim hataları güvenli şekilde ele alınmalı.

**Kanıt:** Birim, entegrasyon ve e-posta teslimat testleri.

### T-06 — Dağıtık rate limit

**Durum:** Karar bekliyor
**Öncelik:** Orta
**Bağımlılık:** Altyapı tercihi

Mevcut süreç içi sayaçların çoklu API örneklerinde ortak çalışmadığı dikkate alınmalı.

Değerlendirilecek seçenekler:

- Ön kapı veya API gateway seviyesinde limit
- PostgreSQL tabanlı ortak sayaç
- Redis tabanlı ortak sayaç

Karar öncesi:

- Trafik hacmi
- Operasyonel maliyet
- Tek hata noktası riski
- Limitlerin IP ve hesap bazlı uygulanması
- Sayaçların sıfırlanması ve süre pencereleri

incelenmeli.

**Kabul kriterleri:**

- Birden fazla API örneğinde ortak limit uygulanmalı.
- Başarısız giriş denemeleri hesap/e-posta bazında izlenmeli.
- IP bazlı koruma ve başarılı istek sayımı politikası açıkça tanımlanmalı.
- Limit aşımı yanıtları tutarlı olmalı.

**Kanıt:** Çoklu API örneğiyle eşzamanlı limit testleri.

### T-07 — Misafir hesap saklama politikası

**Durum:** Karar bekliyor
**Öncelik:** Orta
**Bağımlılık:** Ürün kararı

Belirlenmesi gerekenler:

- Misafir hesabının ne kadar süre saklanacağı
- Uzun süre kullanılmayan hesapların durumu
- Misafir verisinin silinme veya anonimleştirilme koşulları
- Hesap yükseltme sırasında veri koruma kuralları

**Kabul kriterleri:**

- Saklama süresi ve istisnalar belgelenmeli.
- Otomatik temizleme uygulanacaksa güvenli ve denetlenebilir olmalı.
- Başka hesaba veri taşıma veya hesap birleştirme izinsiz gerçekleşmemeli.

**Kanıt:** Onaylı ürün politikası ve varsa otomatik temizleme testleri.

## 3. Ürün ve operasyon karar kaydı

| Karar ID | Konu                                       | Karar                                       | Durum    |
| -------- | ------------------------------------------ | ------------------------------------------- | -------- |
| D-01     | Hedef veritabanı                           | Seçilecek                                   | Bekliyor |
| D-02     | Google Cloud projesi ve istemci kimlikleri | Yapılandırılacak                            | Bekliyor |
| D-03     | E-posta sağlayıcısı                        | Seçilecek                                   | Bekliyor |
| D-04     | Parola sıfırlama token süresi              | Belirlenecek                                | Bekliyor |
| D-05     | E-posta tekrar deneme politikası           | Belirlenecek                                | Bekliyor |
| D-06     | Hesap silme ve anonimleştirme              | Veri yaşam döngüsü politikası oluşturulacak | Bekliyor |
| D-07     | Yedeklerden veri kaldırma                  | Saklama ve yedek politikası belirlenecek    | Bekliyor |
| D-08     | Yönetici rolü                              | Yetkili kullanıcılar belirlenecek           | Bekliyor |
| D-09     | Ortak rate limit altyapısı                 | Seçenekler değerlendirilecek                | Bekliyor |
| D-10     | Misafir hesap saklama süresi               | Belirlenecek                                | Bekliyor |

## 4. Son kabul testleri

| Test grubu                 | Sonuç          | Kanıt        | Durum  |
| -------------------------- | -------------- | ------------ | ------ |
| API lint, typecheck, build | Geçti          | Önceki rapor | Mevcut |
| API birim testleri         | 6 geçti        | Bu tur   | Mevcut |
| API bellek içi e2e         | 16 geçti       | Bu tur   | Mevcut |
| İzole PostgreSQL e2e       | 6 geçti        | Önceki rapor | Mevcut |
| Mobil lint ve typecheck    | Geçti          | Önceki rapor | Mevcut |
| Mobil testler              | 5 geçti        | Önceki rapor | Mevcut |
| Admin lint ve typecheck    | Geçti          | Önceki rapor | Mevcut |
| Gerçek Google girişi       | Çalıştırılmadı | Yok          | Açık   |
| Fiziksel Android testleri  | Çalıştırılmadı | Yok          | Açık   |
| Hedef veritabanı migration | Uygulanmadı    | Yok          | Açık   |
| Yönetici silme operasyonu  | Mevcut değil   | Yok          | Açık   |
| Parola sıfırlama           | Lokal token testleri | Sahte gönderici | Açık, canlı posta yok |
| Dağıtık rate limit         | Doğrulanmadı   | Yok          | Açık   |

## 5. Faz 1 kapanış koşulları

Faz 1 aşağıdaki koşullar tamamlanmadan kapatılmayacaktır:

- [ ] Hedef veritabanı seçildi.
- [ ] Yedekleme ve geri yükleme doğrulandı.
- [ ] Migration kontrollü şekilde uygulandı ve sonrası doğrulandı.
- [ ] Gerçek Google girişi test edildi.
- [ ] Android fiziksel cihaz senaryoları tamamlandı.
- [ ] Yönetici kimliği ve rolü tanımlandı.
- [ ] Silme talebi operasyonel olarak işlenebiliyor.
- [ ] Silme ve anonimleştirme politikası onaylandı.
- [ ] Parola sıfırlama akışı tamamlandı veya ürünün zorunlu kapsamı dışında olduğu açıkça onaylandı.
- [ ] Dağıtık rate limit kararı ve gerekli korumalar doğrulandı.
- [ ] Misafir saklama politikası belgelendi.
- [ ] Tüm zorunlu testlerin kanıtları kaydedildi.
- [ ] Açık kritik güvenlik ve operasyon engeli kalmadı.

## 6. Güncel karar

**Faz 1: AÇIK**

Kimlik modülünün kodu korunacak ve sonraki ürün geliştirmeleri bu mevcut sözleşmeler üzerinden ilerleyecek. Üretim kapanışının tamamlanması, gerçek ortam doğrulamalarına ve bekleyen ürün/operasyon kararlarına bağlıdır.

Bu kayıtta henüz sorumlu kişiler ve hedef tarihler belirlenmemiştir. Bunlar proje ekibi tarafından atanmalıdır.
