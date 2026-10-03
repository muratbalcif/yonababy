# yonababy — Kısa Proje Belleği

yonababy, Türkiye'deki gebeliği devam eden anne adayları için bilimsel gebelik takibini isteğe bağlı, kaynaklı ve doğrulanmış manevi içerikle birleştiren mobil üründür. Harita: `docs/README.md`. Karar kaydı: `docs/14-decisions/DECISIONS.md`.

## Sabit kapsam
- İlk pazar Türkiye, ilk dil Türkçe.
- MVP: gebelik takibi, haftalık gelişim/bilgilendirme, manevi içerik, günlük içerik, özel anı defteri, favoriler, bildirim tercihleri, premium abonelik, admin paneli.
- MVP dışı: yapay zekâ, geniş aile katılımı, doğum sonrası/bebek gelişimi, gebelik planlama, basılı ürün, uzman programları ve iş birlikleri. Tek eş paylaşımı yonababy-CP-001 ile ayrıdır.

## Teknoloji
Android Kotlin + Jetpack Compose; iOS ayrı native istemci (yonababy-MB-001). NestJS REST `/api/v1`; PostgreSQL + Prisma; Next.js admin; modüler monolit. API, admin ve `packages/shared` pnpm workspace içindedir. Expo, Android istemcisi mevcut akışları açınca silinir.

## Ticari model
Temel kullanım ücretsiz, premium ana gelir. 129 TL aylık, 999 TL yıllık ve 7 gün deneme test hipotezidir. Dijital/basılı anı ürünleri sonraki fazdadır.

## Mevcut durum
Ürün adı, paket kapsamı (`@yonababy/*`), uygulama kimliği ve karar kimlikleri yonababy. Identity modülü e-posta/parola, Google belirteci, misafir, yükseltme, açık hesap bağlama, profil, refresh rotasyonu ve silme talebi durumlarını içerir. Talep oluşturma `DELETE /api/v1/me` uçundadır. Yönetici rolü olmadığı için admin talep listesi veri göstermez. Migration dosyaları yalnızca izole `yonababy-pg-test` konteynerine uygulandı. Başka veritabanına uygulanmadı. Google istemci kimliği yoktur. Kimlik akışının cihaz doğrulaması yapılmadı. Haftalık boyut kartı bir Android cihazda test API ile doğrulandı; geçici test kayıtları silindi. Parola sıfırlama token akışı lokal testte sahte e-posta göndericisiyle doğrulanır. Canlı e-posta sağlayıcısı yoktur. Misafir saklama süresi ve yönetici rolü seçilmedi. Otomatik silme ve yetkisiz yönetici ucu yoktur. Çalışma klasörünün adı NUR-Gebelik.

## Analiz taslağından kalan iş
NUR analiz taslağı 1.1, 3 Ekim 2026’da kod ve faz kaydıyla karşılaştırıldı. Bu turda kod yazılmadı. Marka yonababy ve mobil istemci Android’dir. Basılı ürün, aile, doğum sonrası, uzman programı, iş birliği ve yapay zekâ MVP dışıdır.

Sıra, henüz açılmamış modüller içindir. Faz 1 açıktır ve bu sıranın önündedir.

1. Faz 5, manevi kütüphane. Okuma uçları `published` ve kaynaklı `ayet`, `hadis`, `dua`, `editorial`, `zikir` döner. Taslak ve haftalık not gizlenir. Günlük öneri yalnız `DailyContent` kaydı varsa gelir. Favori, ses ve faz kapanışı yoktur.
2. Faz 6, anı defteri. Liste, oluşturma, düzenleme, silme, fotoğraf ve imzalı medya. Ana sayfa kartı ekran açmaz. Favori uçları da yok.
3. Faz 8, premium. Paket, fiyat, deneme, satın alma, sunucu doğrulama, geri yükleme, iptal, iade ve grace. Ücretsiz ve premium ekran sınırı yazılmadı.
4. Faz 9, bildirim. Tür, saat, cihaz kaydı ve push. İzin istenmez.
5. Faz 2, 10 ve 11. CI/CD, üretim, TLS, izleme, saklama sürelerinin işletilmesi, yedek geri yükleme provası, performans ölçümü ve OpenAPI dosyası.

Kısmen duranlar bu sıraya eklenmedi: canlı e-posta ve Google, takvim, yayımlanmış haftalık not, `GET /api/v1/home`, silme talebinin işletilmesi, veri dışa aktarma, genel hız sınırı, indirilmiş içerik kütüphanesi, analitik gönderimi, kullanıcı saat dilimi ve klinik tarih. Prisma modelleri durur; bu uçların denetleyicisi yoktur.

## Sonraki adım
Tek eş paylaşımı eklendi. Faz kapanmadı. E-posta sağlayıcısı olmadığı için davet kodu bir kez davet edene döner. Kişisel hatırlatma yerel alarmla eklendi. Günlük bildirim ayrıdır. Faz 9 kapanmaz. Anı defteri metin kaydı eklendi. Fotoğraf ve medya sağlayıcısı yok. Faz 6 kapanmaz. Admin anı okumaz. P0 günlük içerik modülü 3 Ekim 2026 doğrulamasında kapanmadı. API uçları, misafir seçimi ve seçim testleri geçti. Test veritabanında tek personel olduğu için yazarın kendi kaydını yayımlaması 403 döndü; yayımlanmış yeni içeriğin ana sayfaya düşmesi bu yüzden doğrulanmadı. Bildirim senaryoları fiziksel cihazda ve emülatörde çalıştırılmadı. Faz 1 ve Faz 9 açık kalır.

Test veritabanı `127.0.0.1:55432` migration sırası `20261002100000_init` ile başlar ve `20261003240000_couple_sharing` ile biter. Arada kimlik, profil, parola sıfırlama, tercih, hafta, editoryal akış, gebelik yaşam döngüsü, boyut, günlük pencere, günlük atama, manevi kütüphane, anı alanları ve hatırlatma vardır. Üretim veritabanına uygulanmadı.

Açık faz Faz 1’dir. Gebelik haftası tek hesapla `packages/shared` içindedir. Faz 5 kapanmaz. Manevi kütüphane `Content` üzerindedir; ayet meal kaynağı ve kaynak olmadan görünmez. Günlük ana içerik yonababy-DL-001 ile kullanıcı ve İstanbul gününe sabitlenir. Bildirim ataması ayrıdır ve ikinci bir manevi alarm yoktur. Varsayılan karşılama metni tıbbi veya dinî hüküm değildir. Push sağlayıcısı yoktur. Faz 9 kapanmaz. Mobil karar yonababy-MB-001 ile değişti. Android istemcisi `apps/android` altında Hilt ve MVVM ile Expo’daki mevcut akışları açar: karşılama, çevrimdışı oturum, tanıtım, misafir, giriş, kayıt, misafir yükseltme, parola sıfırlama, üç adımlı kurulum, ana sayfa, gebelik kapatma, hafta notu ve boyut kartı, profil, silme talebi. Google yapılandırılmadığı için sahte giriş yoktur. Hafta hesabı API’de kalır. Ana sayfa selamlama, gebelik kartı, iki kısa kart ve gelişim düğmesidir. İlerleme çubuğu 293 günlük ölçektedir; karttaki kesir haftayı 41’e oranlar. Anı kartı defteri açar. Manevi yolculuk ekranları hafta önerisi, kategori, boş dua/ayet/yazı, zikir sayacı, favori ve okuma ayarını açar. Yayımlanmış metin yoktur. Test veritabanında Saffat 37/100, İnşirah 94/5 ve Rum 30/21 özgün metinleri `draft` durumundadır; meal, editoryal yorum ve kolaj görselleri yazılmadı. Yerel içerik hesabı `editor@yonababy.app` altı içerik yetkisine sahiptir. Parola depoya yazılmadı. Yazan onaylayamaz, onaylayan yayımlayamaz. Yazarı boş taslak kaydı boş kimlik yazmaz; kaydeden kişi yazar olur. Kurulum tarihi `YYYY-AA-GG` metnidir; takvim ve yerel hafta önizlemesi yoktur. Expo ağacı durur; cihaz doğrulaması bu derleme için yapılmadı.  Faz 1 açıktır. Görsel yön NUR-DS-001 yumuşak kildir. Mobil tamamlama sırası `docs/07-mobile/MOBILE_COMPLETION.md` içindedir. Admin geliştirmesi bu sıra bitene kadar bekler. Misafir onboarding ve gebelik haftası 0–41 aynıdır. Aktif gebelik kapatılabilir; kayıt silinmez, neden sorulmaz ve aynı kullanıcıda ikinci aktif satır veritabanında reddedilir (yonababy-PG-001). Faz 4 kapanmaz: kullanıcı saat dilimi ve klinik tarih açıktır. 0–41. haftalar için genel bilgilendirme taslağı vardır; hiçbiri yayımlanmamıştır. Mobil yalnızca `published`, özetli ve kaynaklı notu görür. Ağ yokken kayıtlı oturum silinmez, yeni misafir başlamaz ve oturum bırakma onay ister. Tanıtım slaytları misafir devamına gider. Google yapılandırması yoksa sahte giriş yoktur. Haftalık boyut `Content` üzerinde nullable sütunlardır. Yeni tablo açılmadı. API `size` alanını döndürür. Yayımlanmış ölçü kataloğu yoktur; 0/42 hafta. Kart `size` null ise gizlenir. `timing: unknown` kartı gizler, notu kapatmaz; bu gizleme cihazda denenmedi. Cihaz senaryoları `docs/07-mobile/MOBILE_COMPLETION.md` içindedir. Not ve boyut aynı isteği kullanır. Haftalık gelişim notu kullanıcı ve hafta anahtarıyla saklanır. Boş yayın, eski notu göstermez. Önbellek süresi seçilmedi.
