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

Güncel mobil deneme paleti beyaz zemin ve `#8C306D` marka rengidir. Token kaynağı `apps/mobile/src/theme/tokens.ts` ve Android `YonababyColors`. NUR-DS-001’deki kil kontrast çalışması bu denemenin öncesine aittir. Karşılama ekranı Samsung A53 ve Pixel 8 Pro emülatöründe görüldü. Kart ve sekme bileşenleri henüz bir ekranda görünmedi.

## Tokenlar

| Token | Değer | Kullanım |
|---|---|---|
| `colors.background` | `#FFFFFF` | Ana zemin |
| `colors.surface` | `#FFFFFF` | Yüzey |
| `colors.text` / `colors.textPrimary` | `#30262E` | Gövde metni |
| `colors.muted` / `colors.textSecondary` | `#746A71` | İkincil metin |
| `colors.accent` / `colors.primary` | `#8C306D` | Birincil düğme ve vurgu |
| `colors.accentInk` | `#702457` | Seçili metin ve ikon |
| `colors.accentPressed` / `colors.primaryPressed` | `#A84A89` | Açık marka tonu |
| `colors.accentWash` / `colors.primarySoft` | `#F5E8F1` | Seçili zemin ve ikincil düğme |
| `colors.border` | `#E9DDE5` | Kart ve alan kenarı |
| `colors.leaf` | `#A9B59A` | Karşılama ve ana sayfa illüstrasyonu. Küçük metin için kullanılmaz |
| `colors.leafSoft` | `#EEF2EB` | Yaprak yıkaması. Kart zemini. Metin rengi değil |
| `colors.error` | `#B95768` | Hata metni. Anlam metinle birlikte verilir |
| `colors.warning` | `#C58A45` | Uyarı metni |
| `colors.success` | `#78966B` | Başarı metni |
| `colors.pregnancy` | `#702457` | Gebelik işareti |
| `colors.spiritual` | `#704A6B` | Manevi içerik işareti |
| `typography.title` / `subtitle` / `body` / `helper` | 28 / 22 / 16 / 14 | Başlık, alt başlık, gövde, yardımcı metin |
| `spacing.xs` … `xxl` | 4 / 8 / 16 / 24 / 32 / 48 | Aralık |
| `radius.sm` / `md` / `lg` | 8 / 12 / 20 | Köşe |
| `control.minHeight` | 48 | Dokunma hedefi |
| `icon.md` | 24 | İkon yuvası |
| `layout.compactHeight` | 780 | Bunun altında karşılama illüstrasyonu küçülür |

`primary`, `primaryPressed` ve `primarySoft` sırasıyla `accent`, `accentPressed` ve `accentWash` ile aynı değerdedir. `textPrimary` gövde rengidir. `border` ayrı, açık bir kenar rengidir. Gebelik işareti koyu fuşyadır. Manevi işaret erik tonudur. Karşılama görseli React Native şekillerindendir. Ayrı bir ikon seti yoktur. `colors.leaf` yalnız bu illüstrasyondadır.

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
