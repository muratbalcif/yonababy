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

Görsel yön NUR-DS-001 ile yumuşak kil olarak seçildi. Token kaynağı `apps/mobile/src/theme/tokens.ts`. Başlangıçtaki beş renk aynen durur. Kontrast hesabı, kilin küçük metin ve krem üstünde kenar olarak kullanılmaması gerektiğini gösterdi. Bu kullanım kuralı kararın kendisini değiştirmez. Ekran üzerinde görsel doğrulama henüz yapılmadı.

## Tokenlar

| Token | Değer | Kullanım |
|---|---|---|
| `colors.background` | `#FAF5F1` | Krem zemin |
| `colors.surface` | `#FFFFFF` | Yüzey |
| `colors.text` | `#302B2A` | Gövde ve birincil düğme yazısı |
| `colors.muted` | `#71635F` | İkincil metin, devre dışı, alan kenarı |
| `colors.accent` | `#C78370` | Yalnız dolgu. Küçük metin ve krem üstü kenar değil |
| `colors.accentInk` | `#A36B5C` | İkon, odak ve ikincil kenar |
| `colors.accentPressed` | `#CE9281` | Birincil düğmenin basılı dolgusu |
| `colors.error` | `#8C2F2F` | Hata metni. Anlam metinle birlikte verilir |
| `colors.warning` | `#7A4B12` | Uyarı metni |
| `colors.success` | `#215C45` | Başarı metni |
| `colors.pregnancy` | `#A36B5C` | Gebelik işareti |
| `colors.spiritual` | `#6E4C6A` | Manevi içerik işareti |
| `typography.title` / `body` | 28 / 16 | Başlık ve gövde |
| `spacing.md` / `lg` / `xl` | 16 / 24 / 32 | Aralık |
| `radius.md` | 12 | Köşe |
| `control.minHeight` | 48 | Dokunma hedefi |

`accentInk` ve durum renkleri, seçilen paletin kontrast kontrolünden türetildi. Gebelik işareti kil mürekkebidir. Manevi işaret erik tonudur. İkisi ekranlarda henüz kullanılmıyor. İkon seti, illüstrasyon ve yazı ağırlığı tanımlı değildir.

## Bileşenler

`Screen`, `Title`, `ActionButton`, `Field`, `InlineError`, `InlineNote`, `BrandMark`, `TextLink` ve `AuthFooter` yumuşak kil token’larını kullanır. Karşılama, giriş ve kayıt üstten akar. Birincil düğme kil dolguludur. Gönderim sırasında düğme yükleniyor durumuna geçer ve yeniden basılamaz. Parola alanında göster/gizle vardır. Alan hatası ilgili alanın altındadır. Silme talebi tehlike vurgusudur. Ana sayfa düğmeleri ikincil kenarlı düğme olarak durur.

Olmayanlar: Card, Chip, sekme, modal, bottom sheet, dialog, boş durum, ilerleme ve tarih seçici.
