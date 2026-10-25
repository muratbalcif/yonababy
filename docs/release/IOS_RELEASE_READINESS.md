# iOS App Store Release Readiness — RC-2

Tarih: 13 Ekim 2026. Bu tur iPhone 17 simülatörü, imzasız iOS Release derlemesi ve watchOS Release simülatör derlemesiyle doğrulandı. Archive başarısız oldu. TestFlight yüklemesi yapılmadı.

Durumlar: PASS, FAIL, BLOCKED, NOT TESTED. Bu turda yeniden çalıştırılmayan eski sonuçlar PASS yazılmaz.

## Özet

TestFlight hazır değil. Apple ile giriş kodu mevcut Firebase oturumuna bağlandı; canlı Apple hesabıyla giriş yok. Geliştirme profili Sign in with Apple capability içermiyor ve bu makinede Apple Distribution kimliği yok. Misafir manevi akışının niyet, dua ve ayet detayları canlı API ile açıldı. Anı defteri anahtarı açılmadı.

## Kimlik

| Madde | Durum | Not |
|---|---|---|
| Sign in with Apple düğmesi | PASS | Giriş ve kayıt ekranında `SignInWithAppleButton`. İptal, başarısızlık, ad eksikliği, misafir yükseltme ve çakışma birim testleri geçti. |
| Firebase Apple kimliği | PASS | Kimlik jetonu ve nonce Firebase `OAuthProvider` ile doğrulanır. API’ye yalnız Firebase ID token gider. Yeni kimlik sistemi eklenmedi. |
| Misafir yükseltmede aynı kullanıcı | PASS | Misafir oturumunda Apple ve Google `POST /api/v1/auth/upgrade-guest` `method: firebase` çağırır. Birim testi kullanıcı kimliğini korur. |
| Canlı Apple girişi | NOT TESTED | Simulatorde Apple hesabı ve Firebase Console Apple sağlayıcısı bu turda doğrulanmadı. |
| Apple Developer capability | BLOCKED | `iOS Team Provisioning Profile: com.yonababy.app` Sign in with Apple içermiyor. Entitlement kaynakta duruyor. Portalda App ID’ye capability eklenmedi. |
| Firebase Console Apple sağlayıcısı | BLOCKED | Proje `yonababy-eb624` üzerinde bu turda açılmadı. Adımlar `docs/10-security/FIREBASE_AUTH.md` içindedir. |
| Google ile eşdeğer oturum | PASS | İkisi de aynı Firebase ucuna gider. Canlı Google girişi bu turda denenmedi. |

## Manevi yolculuk ve misafir

| Madde | Durum | Not |
|---|---|---|
| `testEmptyJourneyStaysEmptyAndFailureDoesNotInventText` | PASS | Bebek durağı yeniden bağlandı. Boş yanıt `Bugün için yayımlanmış bir küçük adım yok.` gösterir. Hata metin uydurmaz. |
| Manevi birim testleri | PASS | `SpiritualJourneyModelTests` ve `SpiritualJourneyRepositoryTests` geçti. Boş sayfa önbelleğe yazılmaz. |
| Misafir oturumu ve tarih | PASS | `LiveUI` planı, iPhone 17. Karşılama, tarih `2026-04-27` ve ana sayfa açıldı. |
| `preferences.spirit` | PASS | Sunucu `spirit` kapalıyken yolculuğu boş döner. Ekranda niyet, dua, ayet, düşünce ve küçük adım geldi. |
| Günlük içerik | PASS | Kart başlıkları canlı yanıtla doldu. Boş içerik cümlesi görünmedi. |
| Niyet detayı | PASS | `d17e0001-0000-4000-8000-000000000011`. Günlük niyet `GET /content/{id}` ile gelmeyince yolculuk kartındaki metin durur; yeni metin yazılmaz. |
| Dua detayı | PASS | `64fd32b9-f00e-4dcb-8e6a-ae8d52ebc916`. Favori ve paylaşım açıldı. |
| Ayet detayı | PASS | `3492bcae-dcb9-4571-8d4b-c56788307450`. |
| Boş içerik önbelleği | PASS | Yeniden açılış `daily_cache` senaryosu geçti. Birim testleri boş sayfayı güne yazmıyor. |
| Anı defteri anahtarı | FAIL | `Anı defteri` anahtarı dokunulunca `value=0` kaldı. Manevi tercihinden ayrıdır. |

## Sürüm ve derleme

| Madde | Durum | Not |
|---|---|---|
| Bundle ID | PASS | `com.yonababy.app`. Saat `com.yonababy.app.watch`. |
| Sürüm | PASS | `1.0` (`1`). Release Info.plist’ten okundu. |
| iOS Release derlemesi | PASS | `generic/platform=iOS`, `CODE_SIGNING_ALLOWED=NO`, **BUILD SUCCEEDED**. Paket imzasızdır. |
| İmzalı iOS Release | FAIL | Aynı profil Sign in with Apple entitlement’ını kabul etmedi. |
| Archive | FAIL | `/tmp/yonababy-rc2.xcarchive` **ARCHIVE FAILED**. Aynı profil hatası. |
| watchOS Release | PASS | `generic/platform=watchOS Simulator`, **BUILD SUCCEEDED**. |
| Release test reklam kimliği | PASS | İmzalanmamış Release ikilisinde `3940256099942544` yok. Info.plist üretim kimliklerini taşıyor. |
| Release debug ayarı | PASS | `SWIFT_ACTIVE_COMPILATION_CONDITIONS` yalnız Debug’ta `DEBUG`. Release paketinde `*.debug.dylib` yok. |
| Dağıtım imzası | BLOCKED | Anahtarlıkta yalnız `Apple Development: MURAT BALCI`. Apple Distribution kimliği yok. App Store Connect bu turda açılmadı. |
| TestFlight yüklemesi | NOT TESTED | Archive oluşmadığı için yüklenmedi. |

## Bu turda yeniden çalıştırılmayanlar

Aşağıdakiler RC-1’de duruyordu. Bu turda yeniden ölçülmediği için PASS değildir.

| Madde | Durum |
|---|---|
| Fiziksel push, APNs teslimi | NOT TESTED |
| Sandbox satın alma, restore, PDF | NOT TESTED |
| Canlı Google girişi | NOT TESTED |
| App Store Connect gizlilik, reklam ve satın alma beyanı | BLOCKED |
| Gizlilik politikası HTTP kontrolü | NOT TESTED |
| Küçük ve büyük iPhone yerleşimi | NOT TESTED |
| Gerçek Apple Watch eşleşmesi | NOT TESTED |

## Kalan TestFlight engelleri

1. Apple Developer’da `com.yonababy.app` için Sign in with Apple capability açılacak. Profil yenilenmeden imzalı derleme ve archive geçmez.
2. Firebase Console’da Apple sağlayıcısı açılacak. Canlı Apple girişi bundan sonra denenecek.
3. Apple Distribution sertifikası ve App Store provisioning profili yok. Archive ve yükleme yapılamaz.
4. App Store Connect’te gizlilik, reklam ve satın alma beyanları yok.
5. Sandbox satın alma, fiziksel push ve canlı Google girişi denenmedi.
6. Anı defteri tercih anahtarı simülatörde açılmadı.

## TestFlight hazır mı?

Hayır.

## App Store hazır mı?

Hayır.
