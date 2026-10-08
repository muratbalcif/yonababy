# Quran Foundation

Quran Foundation yalnız içe aktarma kaynağıdır. Mobil uygulama ve admin arayüzü bu API’yi çağırmaz. Eşitleme NestJS içinde çalışır, ayetler `QuranVerse` tablosuna yazılır, yayınlanmış manevi içerik kendi API’mizden okunur.

## Ortam

Değerler yalnız API sürecindedir. Repoya, `NEXT_PUBLIC_*` alanına ve mobil pakete yazılmaz.

- `QF_CLIENT_ID` — production başlangıcında zorunlu.
- `QF_CLIENT_SECRET` — production başlangıcında zorunlu.
- `QF_ENV` — `prelive` veya `production`. Boşsa `prelive`. Prelive ve production tokenları ayrı önbellektedir. Production `QF_ACCESS_TOKEN` okumaz; access token `client_credentials` ile alınır ve yalnız süreç belleğinde durur.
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

`ayah_key` `sure:ayet` biçimindedir, örneğin `2:286`. Sorgu parametreleri `page`, `limit` ve `language`. `limit` 5’tir ve `has_more` false olana kadar sonraki sayfa okunur. İstek `language=ar` ile gider. `translation_id` ve `translations` bu uçta yoktur.

Kimlik, ayet eşitlemesiyle aynıdır: `client_credentials`, kapsam `content`, başlıklar `x-auth-token` ve `x-client-id`. Belirteç ve istemci parolası yanıta, loga, yönetim paneline ve mobile yazılmaz.

Belgelenmiş cevap alanları: `hadiths[]` içinde `collection`, `bookNumber`, `chapterId`, `hadithNumber`, `name` ve `hadith[]` (`lang`, `chapterNumber`, `chapterTitle`, `body`, `urn`, `grades`). Kök `urn` varsa kimlik odur. Canlı cevapta kök `urn` yoktur; kimlik `collection:bookNumber:hadithNumber` olur. `urn` dil parçasındadır ve Arapça ile İngilizce için farklıdır. Sayfa alanı `has_more`. Canlı `language=ar` ve `language=tr` aynı iki parçayı döner: `lang=ar` ve `lang=en`. `translation_id=77` cevabı değiştirmez. `77`, `/resources/translations` içindeki Diyanet ayet mealidir; hadis çeviri kimliği değildir. Bu uçta `translations`, `translatedText` veya `lang=tr` alanı yoktur. Türkçe parça gelirse `Content.body` ve `textLanguage=tr` yazılır, çeviri kaynağı `Quran Foundation` olur. Parça yoksa `turkishText` boş kalır ve durum sayacı `translationMissing` artar. Elle girilen Türkçe gövde, çevirmen veya çeviri kaynağı eşitlemede değişmez. Derece yalnız kaynak `grades` dizisinden yazılır; yoksa boş kalır. Cevapta ravi yoksa ravi boş kalır. Her ayet bağlantısı `HadithAyahLink` satırıdır. Aynı kimlik sonraki bir ayette tekrar gelirse ilk sure ve ayet numarası değiştirilmez.

Yeni kayıt `draft` olur ve `verifiedAt` boş kalır. Mobil katalog `hadis` için `published`, `verifiedAt` ve `turkishTranslationStatus=APPROVED` ister. Türkçe metin Quran Foundation İngilizce parçasından Google Cloud Translation ile üretilir. Kaynak dil normalde `en`, hedef `tr` olur ve kaynak `GOOGLE_TRANSLATION` yazılır. İngilizce parça boşsa Arapça metin `ar` kaynaklı `GOOGLE_TRANSLATION_FALLBACK` olarak çevrilir. Google çevirisi `REVIEW_REQUIRED` kalır; onay, `verifiedAt` ve yayın otomatik açılmaz. `POST /api/v1/admin/quran/hadith/translation/approve` `content.approve` ile inceleme bekleyen Türkçe çevirilerin tümünü `APPROVED` yapar; `verifiedAt` ve yayın açılmaz. Normal çeviri işi yalnız `turkishTranslationStatus=NONE` kayıtları seçer. `FAILED` ve `REJECTED` kayıtlar bu işe girmez. `POST /api/v1/admin/quran/hadith/translation/retry-failed` yalnız `FAILED` kayıtları `NONE` yapar; `content.edit` ister. Sonraki normal iş bu `NONE` kayıtları alır. Tek kayıt yeniden çevirisi `POST /api/v1/admin/quran/hadith/:id/translation/retranslate` ile kuyruğa alınır. `REVIEW_REQUIRED` ve `APPROVED` kayıtlar normal işte Google’a gitmez. İşin `total` alanı veritabanındaki bütün hadisler değil, seçilen bekleyen kayıtlardır. Onaylı, doğrulanmış ve `MANUAL` çeviri yeniden yazılmaz. Çeviri işi `HadithTranslationJob` kaydıdır ve Quran Foundation eşitlemesinden ayrıdır. Her hadis için ayrı Google isteği gider ve eşzamanlılık 1’dir. `POST /api/v1/admin/quran/hadith/translation/sync` `202` döner. Durum yanıtı `fallback` sayısını içerir. İkinci çalışan iş `409` ve `translation_sync_already_running` döner. Eşitleme tema, hafta, öncelik, amaç, çevirmen, doğrulama, yayın durumu ve yayın tarihini değiştirmez. Günlük `SpiritDailyAssignment` yazılmaz. Kategori mevcut `SpiritTheme` kaydıdır; eşitleme tema atamaz.

`429` yanıtı belgede “Too many requests” olarak geçer. Sayısal kota belgede yoktur.

Yönetim: `GET/PATCH /api/v1/admin/quran/hadith`, `GET /api/v1/admin/quran/hadith/status`, `POST /api/v1/admin/quran/hadith/sync`, `POST /api/v1/admin/quran/hadith/:id/sync`. Liste `content.view`, eşitleme `content.edit` ister. Yayın mevcut manevi durum geçişiyle yapılır.

Toplu eşitleme HTTP isteğinin içinde bitmez. `POST /api/v1/admin/quran/hadith/sync` bir `HadithSyncJob` açar ve `202` ile `{ success: true, jobId, status: "QUEUED" }` döner. Aynı anda ikinci `QUEUED` veya `RUNNING` iş `409` ve kod `sync_already_running` döner. İş, ayetleri 50’lik parçalar ve 3 eşzamanlı istek ile okur; her başarılı hadis kendi satırına yazılır. `429` için bekleme 500 ms ve 1 s, `5xx` için 200 ms ve 400 ms’dir; kalıcı `4xx` tekrarlanmaz. İkinci yetki hatası işi `FAILED` yapar. Üç dakikadan eski `RUNNING` iş, süreç yeniden açılınca `FAILED` olur. İlerleme `GET /api/v1/admin/quran/hadith/status` yanıtındadır. Tek hadis eşitlemesi istek içinde kalır ve aynı belirteç yöneticisini kullanır. Doğrulama `POST /api/v1/admin/quran/hadith/:id/verify` ve `content.approve` ister. Yayın ve yayından kaldırma `POST /api/v1/admin/quran/hadith/:id/publication` ve `content.publish` ister. `POST /api/v1/admin/quran/hadith/publish` aynı koşullarla toplu yayınlar: durum `approved`, çeviri `APPROVED`, `verifiedAt` dolu ve en az bir kaynak. Taslak veya çevirisi onaylanmamış hadis yayına çıkmaz.

`20261008120000_hadith_provider`, `20261008140000_hadith_sync_job` ve `20261008153000_hadith_verification` migration’ları bu turda veritabanına uygulanmadı.

## Güvenlik

İstemci parolası, access token, `Authorization` başlığı ve kimlik yanıtındaki gizli alanlar loglanmaz. Hata satırı HTTP durumu, sağlayıcı kodu, `requestId`, uç ve güvenli mesajı içerir. Belirteç süreç belleğinde durur; PostgreSQL’e yazılmaz. Süre bitiminden 60 saniye önce yenilenir. `401`, `invalid_access_token` veya `invalid_token` aynı isteği bir kez yeniden dener; ikinci yetki hatasında durur. `403`, `429` ve `500` token yenilemez. Aynı anda gelen istekler tek token çağrısını bekler. Eski isteğin önbelleği silmesi, o sırada alınmış yeni belirteci silmez. Token yenilemesi başarısız olursa eşitleme hata ile biter; yazılmış ayet ve hadis satırları silinmez.
