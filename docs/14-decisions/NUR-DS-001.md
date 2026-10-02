# ADR — NUR Görsel Kimliği: Yumuşak Kil Paleti

**Karar ID:** NUR-DS-001  
**Durum:** Seçildi — uygulama ve erişilebilirlik doğrulaması bekliyor  
**İlgili faz:** Faz 1 — Design System ve UX/UI

## Bağlam

NUR uygulamasının görsel dili sade, sıcak, erişilebilir, güven veren ve yargılamayan bir deneyim sunmalıdır. Gebelik takibi ile manevi içerik birbirinden görsel olarak ayrılmalı; ortak tasarım sistemi ise bütün uygulamada tutarlı kalmalıdır.

Mevcut sıcak nötr taslak paletin yerine, uygulamaya daha belirgin fakat yumuşak bir karakter kazandıracak alternatifler değerlendirilmiştir.

## Karar

NUR'un ana görsel yönü olarak **Yumuşak Kil** seçilmiştir.

Tasarım dili şu ilkeleri izlemelidir:

- Krem ve kırık beyaz ağırlıklı, sakin yüzeyler.
- Yumuşak kil ve gül kurusu tonlarında kontrollü vurgu.
- Okunabilirliği yüksek, koyu ve nötr metin renkleri.
- Hata, uyarı ve başarı renklerinin marka vurgu renginden ayrı tanımlanması.
- Manevi içerik ve gebelik bilgilerinin farklı görsel işaretlerle ayırt edilebilmesi.
- Renk kullanımının erişilebilirlik ve kontrast açısından doğrulanması.

## Başlangıç paleti önerisi

| Rol | Renk | Önerilen değer |
|---|---|---|
| Ana arka plan | Krem | `#FAF5F1` |
| Ana yüzey | Beyaz | `#FFFFFF` |
| Ana metin | Koyu nötr | `#302B2A` |
| Birincil vurgu | Yumuşak kil | `#C78370` |
| İkincil metin | Sıcak gri | `#71635F` |

Bu değerler başlangıç önerisidir. Nihai anlamsal token'lar, kontrast kontrolü ve ekran üzerindeki kullanım değerlendirmesi sonrasında netleştirilecektir.

## Sonuçlar

**Beklenen faydalar**

- NUR'a sıcak, zarif ve ayırt edilebilir bir görsel karakter kazandırmak.
- Gebelik ve manevi içerik alanlarında ortak ama esnek bir tasarım sistemi oluşturmak.
- Bileşenlerin farklı ekranlarda tutarlı görünmesini sağlamak.

**Dikkat edilmesi gerekenler**

- Kil renginin küçük metinlerde ve yoğun bilgi alanlarında kontrastı yetersiz kalabilir.
- Çok fazla sıcak ton kullanımı ekranlar arasındaki görsel ayrımı azaltabilir.
- Renk tek başına durum veya anlam belirtmek için kullanılmamalıdır.

## Kapsam dışı

Bu karar; gebelik hesaplama iş mantığını, manevi içerik kurallarını, abonelik sistemini, bildirim altyapısını veya üretim ortamını değiştirmez.

**Karar sonucu:** Yumuşak kil tasarım yönü seçildi. Faz 1, tasarım sistemi ve ekranlar tamamlanıp doğrulanana kadar açık kalacaktır.

## Uygulama notu

Başlangıçtaki beş değer `apps/mobile/src/theme/tokens.ts` içine alındı. WCAG kontrastı hesaplandı. Ekran görüntüsü, cihaz ve gerçek kullanıcı doğrulaması yapılmadı. Bu not kararın durumunu “doğrulandı” yapmaz.

| Çift | Oran | Sonuç |
|---|---|---|
| `#302B2A` / `#FAF5F1` | 12.89 | Gövde metni |
| `#302B2A` / `#FFFFFF` | 13.96 | Gövde metni |
| `#71635F` / `#FAF5F1` | 5.31 | İkincil metin |
| `#71635F` / `#FFFFFF` | 5.75 | İkincil metin |
| `#C78370` / `#FAF5F1` | 2.81 | Küçük metin ve kenar için yetersiz |
| `#C78370` / `#FFFFFF` | 3.04 | Yalnız büyük şekil |
| `#302B2A` / `#C78370` | 4.59 | Kil dolgu üstünde gövde metni |

Kil dolgu olarak kalır. Küçük metin ve krem üstü kenar için aynı tondan `#A36B5C` kullanılır. Bu değer kremde 4.03 oranındadır. Birincil düğmenin basılı dolgusu `#CE9281` olur. Koyu metin bu dolguda 5.34 oranındadır.

Durum renkleri kilden ayrıdır: hata `#8C2F2F`, uyarı `#7A4B12`, başarı `#215C45`. Üçü de krem ve beyazda gövde metni eşiğini geçer. Gebelik işareti `#A36B5C`, manevi işaret `#6E4C6A`. Bu iki işaret henüz bir içerik ekranında kullanılmıyor.

Hesap `apps/mobile/src/theme/tokens.spec.ts` içindedir.
