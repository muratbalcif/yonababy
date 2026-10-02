# Tasarım ve Deneyim İlkeleri

## Marka deneyimi
yonababy; sade, erişilebilir, modern, güven veren, sıcak ve yargılamayan bir deneyim sunar.

## İçerik hiyerarşisi
- Gebelik takibi ve manevi içerik birbirinden net biçimde ayrılır.
- Ana sayfada bilgi yoğunluğu sınırlıdır.
- Birincil eylemler belirgin olmalıdır.
- Kaynak ve uyarılar kolay erişilebilir olmalıdır.

## Etkileşim
- Premium tanıtımı kullanıcı akışını kesintiye uğratmaz.
- Bildirimler varsayılan olarak ölçülü ve kolay kapatılabilir olur.
- Günlük ve duygu kayıtları paylaşım için varsayılan olarak kapalıdır.
- Manevi içerik kullanıcıya zorunlu görev veya suçluluk hissi yüklemez.

## Erişilebilirlik
Kontrast, ekran okuyucu, dinamik yazı boyutu, anlaşılır hata mesajları ve dokunma hedefleri tasarımın parçasıdır.

Görsel yön NUR-DS-001 ile yumuşak kil olarak seçildi. Token kaynağı `apps/mobile/src/theme/tokens.ts`. Başlangıçtaki beş renk aynen durur. Kontrast hesabı, kilin küçük metin ve krem üstünde kenar olarak kullanılmaması gerektiğini gösterdi. Bu kullanım kuralı kararın kendisini değiştirmez. Karşılama ekranı Samsung A53 ve Pixel 8 Pro emülatöründe görüldü. Kart ve sekme bileşenleri henüz bir ekranda görünmedi.

## Tokenlar

| Token | Değer | Kullanım |
|---|---|---|
| `colors.background` | `#FAF5F1` | Krem zemin |
| `colors.surface` | `#FFFFFF` | Yüzey |
| `colors.text` / `colors.textPrimary` | `#302B2A` | Gövde ve birincil düğme yazısı |
| `colors.muted` / `colors.textSecondary` | `#71635F` | İkincil metin ve devre dışı yazı |
| `colors.accent` / `colors.primary` | `#C78370` | Yalnız dolgu. Küçük metin ve krem üstü kenar değil |
| `colors.accentInk` | `#A36B5C` | İkon, odak ve ikincil kenar |
| `colors.accentPressed` / `colors.primaryPressed` | `#CE9281` | Birincil düğmenin basılı dolgusu |
| `colors.accentWash` / `colors.primarySoft` | `#F3E6E1` | Basılı ikincil zemin ve bilgi kartı |
| `colors.border` | `#71635F` | Alan ve devre dışı kenar. `colors.muted` ile aynıdır |
| `colors.leaf` | `#A9B59A` | Karşılama ve ana sayfa illüstrasyonu. Küçük metin için kullanılmaz |
| `colors.leafSoft` | `#F0F2ED` | Yaprak yıkaması. Kart zemini. Metin rengi değil |
| `colors.error` | `#8C2F2F` | Hata metni. Anlam metinle birlikte verilir |
| `colors.warning` | `#7A4B12` | Uyarı metni |
| `colors.success` | `#215C45` | Başarı metni |
| `colors.pregnancy` | `#A36B5C` | Gebelik işareti |
| `colors.spiritual` | `#6E4C6A` | Manevi içerik işareti |
| `typography.title` / `subtitle` / `body` / `helper` | 28 / 22 / 16 / 14 | Başlık, alt başlık, gövde, yardımcı metin |
| `spacing.xs` … `xxl` | 4 / 8 / 16 / 24 / 32 / 48 | Aralık |
| `radius.sm` / `md` / `lg` | 8 / 12 / 20 | Köşe |
| `control.minHeight` | 48 | Dokunma hedefi |
| `icon.md` | 24 | İkon yuvası |
| `layout.compactHeight` | 780 | Bunun altında karşılama illüstrasyonu küçülür |

`accentInk` ve durum renkleri, seçilen paletin kontrast kontrolünden türetildi. `primary`, `primaryPressed` ve `primarySoft` yeni renk değildir; sırasıyla `accent`, `accentPressed` ve `accentWash` ile aynı değerdedir. `textPrimary` gövde rengidir. `textSecondary` ve `border` ikincil metin rengidir. Gebelik işareti kil mürekkebidir. Manevi işaret erik tonudur. İkisi içerik ekranlarında henüz kullanılmıyor. Karşılama görseli React Native şekillerindendir. Ayrı bir ikon seti yoktur. `colors.leaf` yalnız bu illüstrasyondadır.

`spacing` 4, 8, 16, 24, 32 ve 48 değerlerindedir. `radius` 8, 12 ve 20 değerlerindedir. `typography` başlık 28, alt başlık 22, gövde ve etiket 16, yardımcı metin 14 punto ve karşılık gelen satır yüksekliklerini taşır. `control.minHeight` 48, `icon.md` 24’tür. `elevation.soft` yalnız vurgulu kart içindir; karşılama gölge kullanmaz. `layout.compactHeight` 780’dir. Bunun altındaki yükseklikte karşılama illüstrasyonu küçülür.

## Bileşenler

Ortak bileşenler `apps/mobile/src/components/ui` altındadır. Kimlik ekranları bunları `auth-ui.tsx` üzerinden kullanır. İkinci bir düğme veya alan uygulaması yoktur.

| Bileşen | Durum |
|---|---|
| `Button` | Primary, secondary, tertiary, destructive, disabled, loading ve isteğe bağlı ikon. `ActionButton` bunu sarar. Mevcut ekranlar primary, secondary ve destructive kullanır. Tertiary ve ikon henüz bir ekranda durmaz |
| `Field` | Etiket, odak, hata, yardımcı metin ve parola göster/gizle. Giriş, kayıt, profil ve parola sıfırlamada durur |
| `InlineError`, `InlineNote` | Ekran düzeyi hata ve bilgi |
| `Heading`, `Subtitle`, `Body`, `Helper`, `Label` | Tipografi. Mevcut ekran başlıkları `Screen` içindeki `Title` ile durur; bu yeni metin bileşenlerine taşınmadı |
| `Card` | Standart, bilgi (`primarySoft`), vurgulu (`elevation.soft`) ve isteğe bağlı ikon. Henüz bir ekrana konmadı |
| `TabBar` | Aktif ve pasif görünüm, ikon yuvası ve etiket. `dock` ana sayfanın altındadır. Keşfet, anı ve manevi sekmeleri henüz bir ekrana gitmez. Profil mevcut profil ekranını açar |
| `BrandMark`, `TextLink`, `AuthFooter` | Kimlik ekranlarına özel |

Olmayanlar: Chip, modal, bottom sheet, dialog, boş durum, ilerleme ve tarih seçici. İkon kütüphanesi yoktur; ikon yuvası çağıranın verdiği görünümü alır.
