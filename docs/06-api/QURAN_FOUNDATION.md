# Quran Foundation

Quran Foundation yalnız içe aktarma kaynağıdır. Mobil uygulama ve admin arayüzü bu API’yi çağırmaz. Eşitleme NestJS içinde çalışır, ayetler `QuranVerse` tablosuna yazılır, yayınlanmış manevi içerik kendi API’mizden okunur.

## Ortam

Değerler yalnız API sürecindedir. Repoya, `NEXT_PUBLIC_*` alanına ve mobil pakete yazılmaz.

- `QF_CLIENT_ID`
- `QF_CLIENT_SECRET`
- `QF_ACCESS_TOKEN` — isteğe bağlı başlangıç access token. Boşsa istemci `client_credentials` ile alır. Süre dolunca veya `401` / `invalid_access_token` sonrası yeni access token istenir. Refresh token kullanılmaz.
- `QF_ENV` — `prelive` veya `production`. Boşsa `prelive`. Prelive ve production tokenları ayrı önbellektedir.
- `QF_TRANSLATION_ID` — seçilen mealin Quran Foundation kimliği. Birden fazla Türkçe meal varsa zorunlu.
- `QF_TRANSLATION_LANGUAGE` — varsayılan `tr`.

Prelive veri kümesi tam Kur’an olmayabilir. Üretim eşitlemesi, erişim onayından sonra `QF_ENV=production` ile yapılır.

## Eşitleme

`POST /api/v1/admin/quran/sync` `content.edit` ister. `super-admin` mevcut yetki modeliyle bu izni kapsar.

Akış: bölüm listesi, meal listesi, seçilen meal, ayetler. `verseKey` tek anahtardır. İkinci çalıştırma aynı satırı günceller. Eksik Arapça veya meal yazılmaz. Bölüm isteği yarıda kalırsa daha önce yazılmış satırlar durur.

Arama `GET /api/v1/admin/quran/verses?q=` kendi veritabanındadır.

## Spirit ilişkisi

`SpiritMeta.quranVerseId` isteğe bağlıdır. Dua ve diğer türler bağlanmaz. Yayınlanmış yanıt `quranVerse` alanını doldurur; bağı olmayan kayıtta bu alan `null` olur. Taslak mobil listeye girmez.

Yönetim taslağında tür Ayet iken kayıtlı ayet aranır ve seçilir. Arapça metin elle kopyalanmaz.

## Hadiths by Ayah

Sürüm: Content API **v4** (`content-api-v4`). Resmi doküman: [Hadiths by Ayah 4.0.0](https://api-docs.quran.foundation/docs/content_apis_versioned/4.0.0/hadiths-by-ayah/).

Uç, resmi istemcideki yoldur:

`GET /content/api/v4/hadith_references/by_ayah/{ayah_key}/hadiths`

`ayah_key` `sure:ayet` biçimindedir, örneğin `2:286`. Sorgu parametreleri `page`, `limit` ve `language`. Bu API `limit=10` ister ve `has_more` false olana kadar sonraki sayfayı okur. Dil `QF_TRANSLATION_LANGUAGE` değeridir; boşsa `tr`.

Kimlik, ayet eşitlemesiyle aynıdır: `client_credentials`, kapsam `content`, başlıklar `x-auth-token` ve `x-client-id`. Belirteç ve istemci parolası yanıta, loga, yönetim paneline ve mobile yazılmaz.

Belgelenmiş cevap alanları: `hadiths[]` içinde `urn`, `collection`, `bookNumber`, `chapterId`, `hadithNumber`, `name` ve `hadith[]` (`lang`, `chapterTitle`, `body`). Sayfa alanı `has_more`. `urn` kaynak kimliğidir. `lang=ar` Arapça metindir. `lang=tr` Türkçe metindir. Başka bir dil Türkçe alana yazılmaz. Cevapta ravi, etiket ve gebelik günü yoktur; bunlar boş kalır. Ayet ilişkisi, hadisin döndüğü `ayah_key` ile saklanır. Aynı `urn` sonraki bir ayette tekrar gelirse sure ve ayet numarası değiştirilmez.

Yeni kayıt `draft` olur. Eşitleme tema, hafta, öncelik, amaç, yayın durumu ve yayın tarihini değiştirmez. Günlük `SpiritDailyAssignment` yazılmaz.

`429` yanıtı belgede “Too many requests” olarak geçer. Sayısal kota belgede yoktur.

Yönetim: `GET/PATCH /api/v1/admin/quran/hadith`, `GET /api/v1/admin/quran/hadith/status`, `POST /api/v1/admin/quran/hadith/sync`, `POST /api/v1/admin/quran/hadith/:id/sync`. Liste `content.view`, eşitleme `content.edit` ister. Yayın mevcut manevi durum geçişiyle yapılır.

Toplu eşitleme HTTP isteğinin içinde bitmez. `POST /api/v1/admin/quran/hadith/sync` bir `HadithSyncJob` açar ve `202` ile `{ jobId, status: "QUEUED" }` döner. Aynı anda ikinci `QUEUED` veya `RUNNING` iş `409` ve “Yeni sync zaten çalışıyor.” döner. İş, ayetleri 50’lik parçalar ve 4 eşzamanlı istek ile okur; her başarılı hadis kendi satırına yazılır. `429` için bekleme 500 ms ve 1 s, `5xx` için 200 ms ve 400 ms’dir; kalıcı `4xx` tekrarlanmaz. İkinci yetki hatası işi `FAILED` yapar. Üç dakikadan eski `RUNNING` iş, süreç yeniden açılınca `FAILED` olur. İlerleme `GET /api/v1/admin/quran/hadith/status` yanıtındadır. Tek hadis eşitlemesi istek içinde kalır ve aynı belirteç yöneticisini kullanır.

`20261008120000_hadith_provider` ve `20261008140000_hadith_sync_job` migration’ları bu turda veritabanına uygulanmadı.

## Güvenlik

İstemci parolası ve erişim belirteci loglanmaz, API yanıtına konmaz. Belirteç süreç belleğinde tutulur. Süresi dolmadan yenilenir. `401` veya `code=invalid_access_token` aynı isteği bir kez yeniden dener; ikinci yetki hatasında durur. `403`, `429` ve `500` token yenilemez. Aynı anda gelen istekler tek token çağrısını bekler. Eski isteğin önbelleği silmesi, o sırada alınmış yeni belirteci silmez. Token yenilemesi başarısız olursa eşitleme hata ile biter; yazılmış ayet ve hadis satırları silinmez.
