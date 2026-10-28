# iOS ortak reklam genişliği — 27 Ekim 2026

Bildirimler ve diğer ekranlarda aralıklı yatay taşma bildirildi. Sorun ortak banner ölçümünde yeniden üretildi: 288 pt genişlikte sunulan UIKit reklam görünümü `adSize` değişiminde 728 pt genişliğe çıktı. Eski kod ayrıca banner genişliğini kendi `bounds.width` değerinden hesaplayıp en az 320 pt kullanıyordu; bu, reklamın içerik için ayrılan alandan geniş olabilmesine neden oluyordu.

## Değişiklik

- `BannerAdView` ve `NativeAdSlot`, genişliği üst görünümün `GeometryReader` ölçüsünden alır. Böylece ekran içindeki banner ile `screenBanner` alt yerleşimi aynı ölçüm sözleşmesini kullanır.
- Bannerın SDK ölçüsü, ayrılan genişlikten hesaplanır; sabit 320 pt alt sınırı kaldırıldı.
- Banner bir UIKit kapsayıcısına dört kenarından sabitlenir. SDK'nin `adSize` değişikliği reklamın sayfayı yeniden genişletmesine izin vermez.
- İki `UIViewRepresentable` da SwiftUI'nin önerdiği genişliği `sizeThatFits` ile uygular. Native reklam metninin yüksekliği sabitlenen yatay genişliğe göre hesaplanır ve genişlik değişiminde güncellenir.
- Birim kimlikleri, sıklık ve onay kapıları değişmedi. Çalışma ağacındaki ekran düzenlemeleri korundu; ekran bazında yeni genişlik yamaları eklenmedi.

Ölçüm yaklaşımı: [Apple UIViewRepresentable sizeThatFits](https://developer.apple.com/documentation/swiftui/uiviewrepresentable/sizethatfits(_:uiview:context:)), [Google banner boyutlandırma](https://developers.google.com/admob/ios/banner).

## Doğrulama

Xcode / iPhone 18 Pro simülatöründe 35 test, 0 hata; `TEST SUCCEEDED`.

- `testBannerKeepsTheProposedWidthAfterItsIntrinsicSizeChanges`: düzeltmeden önce 728 > 288 hatasıyla başarısız; düzeltmeden sonra geçti.
- İlk ortak düzeltme üzerinde geniş ekran denetimi SDK'nin kendi çerçevesini tekrar büyüttüğünü yakaladı. UIKit kapsayıcısı eklendikten sonra bütün kontroller geçti.
- `testAdvertisingScreensStayWithinNarrowAndRegularViewports`: Bildirimler, Ana Sayfa, Bebeğim, Manevi, Profil, Ayarlar, Tercihler, Bildirim Ayarları, Destek, Zikirmatik ve Topluluk; her biri 320/390/430 pt genişlikte. Reklamın ölçüsü bilerek 728 pt'ye değiştirilir; reklam kenarları ve dikey kaydırma içeriği ekran içinde kalmalıdır.
- `testNativeTextStaysWithinItsProposedWidth`: uzun UIKit reklam metni üç genişlikte sınır içinde kalır.
- Bebeğim hafta/geçiş testi, bildirim gün/sahiplik testleri ve reklam kapısı/birim eşleme testleri geçti.
- Bildirimler uzun, sentetik başlık/gövde/bağlantıyla test edildi. 320 ve 430 pt ekran görüntüleri görsel olarak incelendi. Yatay filtre satırının kendi kayması korunur.

Uygulama API çağrıları test transportlarıyla karşılanır. Google test birimleri kullanılır; sonuçlar reklamın ağdan dolmasına bağlı değildir. SDK'nin ölçü değiştirmesi doğrudan tetiklenir. Gerçek iPhone ve canlı reklam kreatifiyle görsel kontrol hâlâ yapılmalıdır.

Xcode testleri tamamladıktan sonra `simctl diagnose` tanılama toplamasında bekledi. Yalnız tanılama alt süreci sonlandırıldığında sonuç paketi başarıyla yazıldı ve xcodebuild 0 döndü. Genel birim paketi, önceki manevi eşzamanlılık testi takılması nedeniyle bu görevde tekrar çalıştırılmadı.
