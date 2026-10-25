# Native mobil yerelleştirme

Kullanıcı isteği: iOS ve Android'de kullanıcıya görünen sabit metinler kaynak dosyalarından gelsin. Türkçe mevcut metinler ve davranış korunur. Yeni dil seçici veya API değişikliği yoktur. Teknik kimlikler, rotalar, enum ağ değerleri ve reklam kimlikleri çevrilecek metin değildir.

## Uygulama

1. Android: mevcut `res/values/strings.xml` anahtarlarını yeniden kullan; kalan ekran, doğrulama, hata, bildirim ve erişilebilirlik metinlerini parametreli kaynaklara taşı. UI dışı kod ve JVM testleri aynı kaynakları çözsün. Release kaynak küçültmesi dinamik anahtarları silmesin. Wear kaynakları ayrı doğrulansın.
2. iOS: Türkçe kaynak dilinde native String Catalog ve ortak tipli `L10n` erişimi ekle. Telefon, saat ve widget paketleri doğru kataloğu içersin. SwiftUI metinleri, kopya katalogları, hata ve bildirimler, erişilebilirlik ve değişkenli cümleleri taşı. Ağ enum değerlerini koru.
3. Kaynak doğrulaması: eksik/tekrar eden anahtarlar, çeviri biçim parametreleri ve kaynak referansları için bağımlılıksız kontrol ekle. Android'in bağımsız JVM CI akışına ortak çözümleyici ve Türkçe kaynakları ekle.
4. İki platformu derle; mevcut ilgili testleri ve bağımsız kod incelemesini tamamla. Mobil spesifikasyonu ve proje belleğini doğrulanan sonuca göre güncelle.

## Doğrulama

- Android debug/release Kotlin derlemesi, Wear derlemesi ve mevcut JVM testleri.
- iOS/Watch/widget simulator derlemesi ve mevcut testler (mevcut araç zinciri olanaklarıyla).
- Türkçe varsayılan, biçim argümanları, kaynak anahtarı bütünlüğü; yeni çeviri eksikliğinde Türkçe fallback.
- Teknik sabitler veya kayıtlı kullanıcı verileri değiştirilmez.
