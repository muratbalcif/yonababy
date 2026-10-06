# Anne Günlüğü medya

V1'de fotoğraf kapalıdır. Mobil uygulamada fotoğraf ekleme, galeri, kamera veya izin isteği yoktur. Admin paneli anı fotoğrafı göstermez.

Kayıt `JournalEntry` üzerindedir. Fotoğraf ayrı bir albüm değildir; `JournalMedia.entryId` ile bir anıya bağlanır. İleride metin, mektup, duygu ve medya aynı anı zaman çizgisinden “Benim Hamilelik Hikâyem” hatıra kitabına seçilebilir. Bu akış V1'de yoktur.

## Bayrak

`DIARY_PHOTO_ENABLED` ancak `true` ise yükleme kabul edilir. Varsayılan `false` iken şu uçlar 404 döner:

- `GET /api/v1/journal/{id}/media`
- `POST /api/v1/journal/{id}/media`
- `DELETE /api/v1/journal/{id}/media/{mediaId}`

Bayrak yalnız mobil düğmeyi gizlemez. API de reddeder.

## Depolama

Sağlayıcı seçilmedi. `ObjectStorage` şu işlemleri tanımlar: `put`, `delete`, `createSignedUrl`. Çalışan kurulum `UnconfiguredObjectStorage` kullanır ve nesne yazmaz. İleride özel bir S3 uyumlu kova bağlanabilir. Dosya gövdesi PostgreSQL'e yazılmaz.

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
2. `DIARY_PHOTO_ENABLED=true` yalnız API sürecine konur. Görüntü gövdesi için `image/jpeg`, `image/png` ve `image/webp` türlerinde ham gövde ayrıştırıcısı aynı bayrakla eklenir. Ayrıştırıcı V1'de yüklü değildir.
3. Mobil fotoğraf yüzeyi ve izin isteği ancak bu bayrakla ayrıca açılır.
