# Anne Günlüğü medya

Fotoğraf uçları `DIARY_PHOTO_ENABLED=false` iken 404 döner. Depolama sağlayıcısı seçilmediği için bayrak açılmaz. iOS ve Android kayıtlı anıda fotoğraf seçebilir; yükleme, özel kova ve bayrak olmadan tamamlanmaz. Admin paneli anı fotoğrafı göstermez.

Kayıt `JournalEntry` üzerindedir. Fotoğraf ayrı bir albüm değildir; `JournalMedia.entryId` ile bir anıya bağlanır. Ultrason da aynı görsel kaydıdır. Anı kitabının PDF’i, nesne deposu bayt döndürürse JPEG ve PNG görselleri ilgili anının altına koyar. WebP bu üretimde atlanır; anının metni kalır. Depo bayt döndürmezse kitap metin olarak kalır ve sahte adres üretilmez.

## Bayrak

`DIARY_PHOTO_ENABLED` ancak `true` ise yükleme kabul edilir. Varsayılan `false` iken şu uçlar 404 döner:

- `GET /api/v1/journal/{id}/media`
- `GET /api/v1/journal/{id}/media/{mediaId}/content`
- `POST /api/v1/journal/{id}/media`
- `DELETE /api/v1/journal/{id}/media/{mediaId}`

Bayrak yalnız mobil düğmeyi gizlemez. API de reddeder.

Kota ve ödül uçları bayraktan ayrıdır:

- `GET /api/v1/journal/photo-allowance?entryId=`
- `POST /api/v1/journal/photo-rewards/challenges`
- `GET /api/v1/journal/photo-rewards/ssv`

İstanbul takvim gününde ilk başarılı fotoğraf ücretsizdir. Sonrakiler, doğrulanmış bir ödüllü reklam hakkı ister. Bir reklam bir fotoğraftır. Aynı `transaction_id` ikinci hak vermez. Bir anıda fotoğraf ve ultrason birlikte en fazla 3 görseldir. Premium kota yoktur. Hak `JournalPhotoDay` ve `JournalPhotoReward` satırındadır; cihaz sayacı kullanılmaz.

`ADMOB_SSV_ENABLED=false` iken challenge 503 `reward_verification_unavailable` döner ve SSV geri çağrısı hak yazmaz. İstemcinin “izledim” demesi hak vermez. Açmak için `ADMOB_SSV_ENABLED=true` ve `ADMOB_SSV_KEYS_URL` (varsayılan `https://www.gstatic.com/admob/reward/verifier-keys.json`) API sürecine konur. AdMob konsolundaki SSV URL’si `GET /api/v1/journal/photo-rewards/ssv` olur. Anahtar ve imza sırrı repoya yazılmaz.

## Depolama

Sağlayıcı seçilmedi. `ObjectStorage` şu işlemleri tanımlar: `put`, `delete`, `createSignedUrl`, `read`. Çalışan kurulum `UnconfiguredObjectStorage` kullanır; nesne yazmaz ve `read` boş döner. İmzalı adres üretilmez. İleride özel bir S3 uyumlu kova bağlanabilir. Dosya gövdesi PostgreSQL'e yazılmaz. PDF üretimi geçici dosyayı kalıcı bir genel dizine yazmaz.

Anahtar sunucuda üretilir. Kullanıcı dosya adı kullanılmaz.

```text
users/{userId}/journal/{entryId}/{mediaId}.jpg
```

İzinli türler `image/jpeg`, `image/png` ve `image/webp` dir. Tür, bayt içeriğinden okunur. `image/heic` kabul edilmez; dönüştürme hattı yoktur. Boyut `DIARY_MEDIA_MAX_BYTES` ile sınırlıdır. JPEG, PNG ve WebP içindeki EXIF bloğu saklanan kopyadan çıkarılır. Genişlik ve yükseklik dosyadan okunur.

## Yetki

Medya, anının `userId` değeri ile oturum kullanıcısı aynıysa okunur. Başka kullanıcı 404 alır. Adres, yetkiden sonra kısa ömürlü imzalı URL olur. Süre `DIARY_MEDIA_URL_TTL_SECONDS` değeridir. Herkese açık CDN adresi üretilmez. Anahtar ve adres loglanmaz, analitiğe yazılmaz.

## Silme

Anı silinince bağlı medya önce `deletedAt` alır, nesne depodan silinir, sonra satır kalkar. Depo silinemezse anı durur ve aynı silme yeniden denenebilir.

## V2'de açmak

1. Özel kova ve `ObjectStorage` gerçeklemesi seçilir. Kimlik repoya yazılmaz.
2. `DIARY_PHOTO_ENABLED=true` yalnız API sürecine konur. Ham gövde ayrıştırıcısı `image/jpeg`, `image/png` ve `image/webp` için yüklüdür. HEIC sunucuda reddedilir; istemci JPEG’e çevirir.
3. `ADMOB_SSV_ENABLED=true` ve AdMob SSV URL’si üretimde bağlanır. Bayrak kapalıyken ödül hakkı yazılmaz.
4. `20261010170000_journal_photo_allowance` migration’ı uygulanır. Bu turda üretim veritabanına uygulanmadı.
