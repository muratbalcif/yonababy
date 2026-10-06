# Quran Foundation

Quran Foundation yalnız içe aktarma kaynağıdır. Mobil uygulama ve admin arayüzü bu API’yi çağırmaz. Eşitleme NestJS içinde çalışır, ayetler `QuranVerse` tablosuna yazılır, yayınlanmış manevi içerik kendi API’mizden okunur.

## Ortam

Değerler yalnız API sürecindedir. Repoya, `NEXT_PUBLIC_*` alanına ve mobil pakete yazılmaz.

- `QF_CLIENT_ID`
- `QF_CLIENT_SECRET`
- `QF_ENV` — `prelive` veya `production`. Boşsa `prelive`.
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

## Güvenlik

İstemci parolası ve erişim belirteci loglanmaz, API yanıtına konmaz. Belirteç bellekte tutulur, süresi dolmadan yenilenir ve `401` sonrası bir kez istenir.
