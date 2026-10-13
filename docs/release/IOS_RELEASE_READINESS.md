# iOS App Store Release Readiness — RC-1

Tarih: 13 Ekim 2026. Denetim bu çalışma klasöründeki native SwiftUI istemcisinde yapıldı. Archive, TestFlight yüklemesi ve App Store yayını çalıştırılmadı.

Durumlar: PASS, FAIL, BLOCKED, NOT TESTED. P0 yayını engeller. P1 yayın öncesi düzeltilmeli. P2 sonraki sürüme bırakılabilir.

## Özet

TestFlight ve App Store hazır değil. Release simülatör derlemesi ve watchOS Release derlemesi geçti. Google ile hesap açma dururken Sign in with Apple yok. Fiziksel cihazda push, satın alma, Google giriş ve reklam denenmedi. Dağıtım imzası ve App Store Connect adımları bu ortamda doğrulanmadı.

## Aşama 1 — Teknik denetim

| Madde | Durum | Öncelik | Not |
|---|---|---|---|
| Bundle ID `com.yonababy.app` | PASS | — | Saat `com.yonababy.app.watch`, widget `com.yonababy.app.watch.widgets`. Firebase `BUNDLE_ID` aynı. |
| Deployment target | PASS | — | iOS 17.0, watchOS 10.0. Yalnız dikey iPhone. |
| Sürüm 1.0 (1) | PASS | P2 | İlk yükleme için uygun. Her yeni yüklemede build numarası artmalı. |
| Release imzalama ve provisioning | NOT TESTED | P0 | `DEVELOPMENT_TEAM` `4GJ9A7QFDT`, Automatic. Distribution profili, archive ve upload yok. |
| Release derleme ayarı | PASS | — | iPhone simülatörü Release **BUILD SUCCEEDED**. Debug, birim test derlemesiyle geçti. |
| Entitlements | PASS | — | Debug `aps-environment=development`, Release `production`. Saat ve widget `group.com.yonababy.app`. |
| Firebase ve Google Sign-In | NOT TESTED | P0 | Yapılandırma dosyası ve URL şeması duruyor. Bu turda cihazda giriş denenmedi. |
| APNs / FCM | NOT TESTED | P0 | Release entitlement production. `IS_GCM_ENABLED` açık. Fiziksel push yok. |
| AdMob Release kimlikleri | PASS | — | Release Info.plist üretim uygulama ve birim kimliklerini taşıyor. Örnek `3940256099942544` bu pakette yok. |
| AdMob simülatör | PASS | — | Simülatör derlemesi kodda test birimine döner. App Store aygıt ikilisi bu kola girmez. |
| StoreKit 2 | NOT TESTED | P0 | Satın alma, iptal, pending, doğrulama ve restore kodda var. Sandbox satın alma yok. |
| ATS | PASS | — | Özel ATS istisnası yok. API `https://api.yonababy.com`. |
| Privacy manifest | PASS | — | `PrivacyInfo.xcprivacy` Release paketine girdi. UserDefaults nedeni `CA92.1`. |
| iPhone boyutları | NOT TESTED | P1 | Küçük ve büyük ekran bu turda açılmadı. |
| Apple Watch | PASS | P1 | Release watchOS simülatör **BUILD SUCCEEDED**. Widget gömülü doğrulandı. Eşleşme ve gerçek saat NOT TESTED. |
| Kullanılmayan izin | PASS | — | Fotoğraf seçici sistem seçicisi. Ayrı fotoğraf, kamera veya konum izni istenmiyor. |
| Şifreleme beyanı | PASS | — | `ITSAppUsesNonExemptEncryption` false. Yalnız standart HTTPS. |
| Crash, force unwrap, concurrency | NOT TESTED | P1 | `fatalError`, `try!` ve `as!` taraması boş. Instruments ve crash raporu yok. |

## Aşama 2 — Kullanıcı akışları

Bu turda simülatörde uçtan uca gezinti yapılmadı. Aşağıdaki satırlar kod incelemesi ve birim testidir.

| Akış | Durum | Öncelik | Android farkı |
|---|---|---|---|
| Onboarding, giriş, kayıt | NOT TESTED | P0 | iOS e-posta ve Google sunuyor. Apple ile giriş yok. |
| Gebelik tarihi | NOT TESTED | P0 | — |
| Ana sayfa | NOT TESTED | P1 | — |
| Bebek gelişimi | NOT TESTED | P1 | — |
| Manevi Yolculuk | NOT TESTED | P0 | Niyet kartı artık `Devamını oku` ile detayı açar. Misafir ekranı bu turda simülatörde yeniden açılmadı. |
| Hadis ve ayet ham işaret | PASS | P0 | `SpiritReadingText` birim testleri geçti. Saat metni de aynı temizliği kullanır. `WatchFaceTests` içindeki ham işaret iddiası geçti. |
| Favoriler | NOT TESTED | P1 | — |
| Zikirmatik | NOT TESTED | P2 | — |
| Anı defteri ve fotoğraf | NOT TESTED | P1 | — |
| Bugün düşün | PASS | P1 | iOS, Android gibi tam metni açar. Anı defteri bu karttan açılmaz. |
| Anı kitabı PDF | NOT TESTED | P0 | Fiyat, ürün yüklüyse mağaza `displayPrice` değerine çekilir. Sandbox satın alma yok. |
| Forum | NOT TESTED | P1 | — |
| Bildirim ve deep link | NOT TESTED | P0 | `nur` şeması duruyor. Push teslimi yok. |
| Eş daveti | NOT TESTED | P1 | iOS’ta davet ekranı var. Gönderim ve kabul denenmedi. |
| Profil, çıkış, hesap silme | NOT TESTED | P0 | Kayıtlı hesapta silme talebi düğmesi duruyor. Talep oluşturma denenmedi. |

Bilinen birim test kırığı, bu turda düzeltilmedi: `SpiritualJourneyModelTests.testEmptyJourneyStaysEmptyAndFailureDoesNotInventText`. Bebek durağı kapalı olduğu için boş yolculuk cümlesi gelmiyor. Seçilen 42 testten 41’i geçti.

## Aşama 3 — Reklam ve ödeme

| Madde | Durum | Öncelik | Not |
|---|---|---|---|
| Release paketinde test reklam kimliği | PASS | P0 | Üretim kimlikleri pakette. |
| Reklam sıklığı | NOT TESTED | P1 | Yerleşimler `AdPlacementConfig` ile okunuyor. Canlı gösterim yok. |
| ATT | PASS | P1 | `ATTrackingManager` yok. İzleme manifestte kapalı. Kişiselleştirilmiş reklam açılırsa ATT ve kullanım metni gerekir. |
| StoreKit fiyatı | PASS | P1 | Mağaza fiyatı gelirse düğme onu kullanır. Ürün yoksa sunucu etiketi veya `19,90 TL` kalır. |
| Satın alma yaşam döngüsü | NOT TESTED | P0 | Sandbox iptal, pending, restore ve PDF yok. |

## Aşama 4 — Apple uyumluluğu

| Madde | Durum | Öncelik | Not |
|---|---|---|---|
| Privacy manifest | PASS | — | Pakette doğrulandı. |
| ATT | PASS | — | Şu veri akışında istenmiyor. |
| Gizlilik politikası | PASS | — | `https://yonababy.com/gizlilik-politikasi` 200 döndü. Metnin hukuki yeterliliği incelenmedi. |
| Hesap silme | NOT TESTED | P0 | Uygulama içi talep var. App Store Connect URL’si ayrıca girilmeli. |
| Sign in with Apple | FAIL | P0 | Google ile giriş hesap oluşturuyor. Backend sağlayıcıları parola, Google ve Firebase. Apple kimliği yok. Muafiyet varsayılmadı. |
| Satın alma beyanı | BLOCKED | P0 | Ürün App Store Connect’te bu turda doğrulanmadı. |
| Reklam beyanı | BLOCKED | P0 | Connect reklam soruları işaretlenmedi. |
| Gizlilik beslenme etiketleri | BLOCKED | P0 | Manifest taslak envanterdir. Connect formu elle onaylanmalı. |
| Ekran görüntüsü ve mağaza metni | NOT TESTED | P1 | Mağaza varlıkları bu turda yok. |

### Veri envanteri (Connect formu için)

Uygulama işlevi için, kullanıcıya bağlı, izleme kapalı:

- E-posta adresi
- Ad
- Sağlık: gebelik tarihi ve haftası
- Fotoğraf veya video: anı görselleri
- Diğer kullanıcı içeriği: anı, forum, zikir adı
- Cihaz kimliği: bildirim jetonu

Reklam SDK’sı kendi manifestini ekler. Analytics plist’te kapalı (`IS_ANALYTICS_ENABLED` false). Kişiselleştirilmiş reklam veya çapraz uygulama izleme açılırsa envanter ve ATT yeniden yazılır.

## Aşama 5 — Çalıştırılan testler

- Debug birim testleri, iPhone 17 Pro simülatörü: 42 test, 1 başarısız (`testEmptyJourneyStaysEmptyAndFailureDoesNotInventText`). Hadis temizliği, saat metni ve seçilen diğer sınıflar geçti.
- iOS Release simülatör derlemesi: **BUILD SUCCEEDED**.
- watchOS Release simülatör derlemesi: **BUILD SUCCEEDED**.
- Gizlilik politikası adresi: HTTP 200.
- Fiziksel iPhone, push, satın alma, Google giriş, reklam doluluğu, TestFlight ve archive: NOT TESTED.

## Değiştirilen dosyalar

- `apps/ios/Yonababy/Features/SpiritualJourney/Views/SpiritualJourneyView.swift`
- `apps/ios/Yonababy/Features/Watch/WatchPhoneRelay.swift`
- `apps/ios/Yonababy/Features/Birth/StoryPurchase.swift`
- `apps/ios/Yonababy/Features/Birth/StoryViewModel.swift`
- `apps/ios/Yonababy/Info.plist`
- `apps/ios/Yonababy/PrivacyInfo.xcprivacy`
- `apps/ios/YonababyTests/WatchFaceTests.swift`
- `docs/15-project-memory/MEMORY.md`
- `docs/release/IOS_RELEASE_READINESS.md`

## Kalan engeller

1. P0: Sign in with Apple, Google ile giriş dururken yok. Backend sağlayıcısı da yok.
2. P0: Archive, distribution imzası ve TestFlight yüklemesi yok.
3. P0: Sandbox satın alma, restore ve PDF erişimi denenmedi.
4. P0: Fiziksel push ve Google giriş denenmedi.
5. P0: App Store Connect gizlilik, reklam ve satın alma beyanları yapılmadı.
6. P1: Misafir Manevi Yolculuk akışı bu turda simülatörde yeniden açılmadı.
7. P1: Önceden duran boş yolculuk birim testi kırmızı.
8. P2: SKAdNetwork listesi tek kimlik. Reklam doluluğu için Google listesi ayrıca eklenmeli.

## TestFlight hazır mı?

Hayır.

## App Store hazır mı?

Hayır.

## Apple Developer / App Store Connect üzerinde manuel işlemler

- Distribution sertifikası ve App Store provisioning profillerini `com.yonababy.app`, `com.yonababy.app.watch` ve widget için doğrula.
- Push capability ve APNs anahtarını production ortamında bağla.
- Sign in with Apple capability ekle. Backend Apple kimliğini doğrulamadan düğme koyma.
- Anı kitabı ürününü, fiyatı ve sandbox test kullanıcısını oluştur. Sunucudaki Apple IAP anahtarlarının üretimde durduğunu ayrıca doğrula.
- Gizlilik beslenme etiketlerini yukarıdaki envanterle işaretle.
- Reklam içerdiğini ve hesap silme URL’sini (`https://yonababy.com/gizlilik-politikasi` veya uygulama içi akış) beyan et.
- Ekran görüntüsü, açıklama ve yaş derecesini gir.
- Archive al, build numarasını yükselt ve TestFlight’a yükle. İç test geçmeden yayınlama.
