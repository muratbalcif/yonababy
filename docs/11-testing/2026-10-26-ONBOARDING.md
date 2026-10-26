# Onboarding sadeleştirmesi — 26 Ekim 2026

Kullanıcının uzunluk ve görsel oranı geri bildirimiyle Android/iOS tanıtımı dört slayttan üçe indirildi. Gelişim, isteğe bağlı manevi içerik ve özel anı defteri korunur. Eş daveti son ekranda kısa, eylem başlatmayan Profil notudur. Karşılama ve tanıtım açıklamaları kısaltıldı.

Görseller fit ile orantılı gösterilir; crop/fill-width kaldırıldı. Alan normal ekranda yüksekliğin yaklaşık üçte biridir; kısa ekran/büyük yazıda beşte birine ve en fazla 120 birime küçülür. Tanıtım metni gerektiğinde kayar; sayfa sayısı ve İleri/Başla altta kalır. Android eski dördüncü sayfa indeksini geçerli aralığa sınırlar. Karşılama giriş bağlantısı ve kayıtlı oturum kurtarma korunur; kurtarma durumunda Atla gösterilmez.

Android Atla giriş ekranına gitmez; tanıtımın sonu ve Atla mevcut misafir oturumunu açıp kuruluma devam eder. Ek misafir açıklama ekranı tanıtım yolunda tekrarlanmaz. Busy tekrar dokunmayı engeller, hata görünür kalır. Giriş/kayıt ekranlarının diğer misafir girişleri korunur. iOS aynı devam davranışını korur.

## Doğrulama

- Üç sayfa sözleşmesi iki platformda önce başarısız oldu; içerik değişiminden sonra geçti.
- Android odaklı IntroSlides/AllowNotices testleri geçti. Son genel paket 352 test: 341 başarılı, önceki 11 hata. Önceden hatalı IntroSlides testi yeni sözleşmeye göre düzeltildi. Kalanlar: AdsPolicyTest (3), JournalPhotoSessionTest (4), ArchitectureRulesTest (2), ApiContractTest (1), NetworkLoggerTest (1).
- Android release Kotlin derlemesi başarılı: `/tmp/onboarding-android-release.log`.
- iOS genel paket: 248 test, 1 mevcut opt-in atlama, ScreenCaptureTests.testRenderCheckedScreensWithoutProduction içinde PNG kodlama hatası. İlgili FoundationTests ve ScreenCaptureTests yeniden koşuda geçti; ilk paket bütünü başarılı olarak sunulmuyor. Loglar: `/tmp/onboarding-ios-full.log`, `/tmp/onboarding-presentation.log`.
- Yerelleştirme: 1453 Android varsayılan metni, 1010 iOS katalog girdisi; 1007 iOS erişimci güncel.
- Native sunum testi yalnız karşılama ve üç slaytı açar; misafir başlatmaz, tarih kaydetmez. Görsel yüksekliğini ve devam eyleminin görünürlüğünü denetler; iOS 27 iPhone 18 Pro üzerinde **1 UI test, 0 hata**. FoundationTests ve ScreenCaptureTests seçili yeniden koşusu da geçti. Sonuç paketi `/tmp/onboarding-presentation.xcresult`; üç ekran görüntüsü dışa aktarılarak kontrol edildi.

Gerçek cihaz, Android emülatör görünümü ve tüm erişilebilir yazı boyutları bu koşularla tamamlanmış sayılmaz. Sunucu/üretim ayarı veya hesap verisi değiştirilmedi.

## Görsel referansa göre ikinci düzen

Gönderilen örnekteki hiyerarşi uygulandı: sağ üst Atla, üst bölümde büyük çizim, ortalı başlık/kısa açıklama, üç noktalı sayfa göstergesi ve altta kapsül ana düğme. Marka fuşyası ve mevcut çizimler korundu. Çizim kenarları orijinal dosyaları değiştirmeden native iki eksenli alfa geçişiyle beyaz zemine karışır. Android çizimin kendi boyut oranını hesaplar; maske letterbox boşluğuna değil resme uygulanır. iOS maske sığdırılmış görsele uygulanır.

Sayfa göstergesi ekran okuyucuda mevcut konumu bildirir; UI regresyonu göstergenin her sayfada 1, 2, 3 değerini almasını denetler. Yeni gösterge testi önce beklenen yokluk hatasıyla başarısız oldu (`/tmp/onboarding-reference-red.log`). Android odaklı testler ve release derlemesi geçti (`/tmp/onboarding-reference-android.log`). Son genel sonuçlar ve native ekran görüntüsü incelemesi aşağıda kaydedilir.

Son referans doğrulaması: iOS 248 birim testi (1 mevcut atlama, 0 hata) ve 1 native UI testi geçti; `/tmp/onboarding-reference-ios.log`, `/tmp/onboarding-reference-final.xcresult`. Nokta konumu ve görünür ana eylem üç sayfada doğrulandı; dışa aktarılan native ekran görüntüleri incelendi. Android 352 testte önceki 11 hata aynı gruplarda sürer; `/tmp/onboarding-reference-android-full.log`. Referans değişikliği sonrası Kotlin release derlemesi ve odaklı testler başarılı. Yerelleştirme ve diff denetimi geçti.
