# Android banner görünümü sahipliği — 27 Ekim 2026

Kullanıcının kaydı `AndroidViewHolder` kurulurken `IllegalStateException: The specified child already has a parent` ile çökmektedir. `SessionAdCache`, Activity başına tek bir `AdView` saklıyordu. Aynı Activity'deki iki banner alanı bu nesneyi iki ayrı Compose ebeveynine eklemeye çalışıyordu. `onRelease` içinde sonradan ebeveynden ayırmak, eşzamanlı alanların kurulmasını korumuyordu.

Banner görünümü artık her `AndroidView.factory` çağrısında oluşturulur ve `onRelease` içinde `destroy()` ile serbest bırakılır. Native reklam verisinin Activity kapsamlı önbelleği korunur. Birim kimlikleri, sıklık ve onay koşulları değişmedi. Bu yaklaşım Compose'un [View sahipliği ve bırakma sözleşmesini](https://developer.android.com/develop/ui/compose/migrate/interoperability-apis/views-in-compose) izler.

## Doğrulama

Pixel 8 Pro emülatörü, Android API 37, yalnız `emulator-5554` hedeflendi. Testler Google debug birimlerini kullanır; testin başarılı olması reklamın ağdan yüklenmesine bağlı değildir.

- `BannerAdLifecycleTest.multipleBannerSlotsCanAttachAtTheSameTime`: düzeltmeden önce kullanıcının aynı exception mesajıyla başarısız; düzeltmeden sonra geçti.
- `BannerAdLifecycleTest.bannerCanBeRemovedAndMountedAgain`: üç kaldırma/yeniden ekleme döngüsü geçti.
- Debug uygulama ve androidTest APK derlemeleri geçti.
- `AdsPolicyTest`: 17 testin 14'ü geçti, aşağıdaki üç test başarısız kaldı. Bu dosya ve reklam politika kodu bu görevde değiştirilmedi.
  - `interstitialOpensOnEveryFourthSession` — mevcut kod üç oturumda bir çalışıyor, test dört bekliyor.
  - `nativePositionFollowsTheSharedSetting` — kapatılmış ayarlar ile mevcut `AdsConfig` sabitleri uyuşmuyor.
  - `invalidSettingsFallBackAndAFailedRefreshKeepsTheCache` — mevcut varsayılan oturum süresi ile testin 300 saniye beklentisi uyuşmuyor.
- `git diff --check` temiz.

Compose cihaz testi altyapısı eklendi. Eski dolaylı Espresso 3.5.0, API 37'de `InputManager.getInstance` hatası verdi; test bağımlılıkları kararlı Espresso 3.7.0 / AndroidX Test runner 1.7.0 / JUnit extension 1.3.0 ile sabitlendi. Bunlar cihaz testi ve debug kapsamındadır.

Çalıştırma (`apps/android` içinde):

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest :app:testDebugUnitTest --tests 'com.yonababy.app.AdsPolicyTest' -Pandroid.testInstrumentationRunnerArguments.class=com.yonababy.app.feature.ads.page.BannerAdLifecycleTest --console=plain
```

Birleşik komut üç politika testi nedeniyle başarısız sonuçlanır; cihaz testi XML sonucu 2 test, 0 hata bildirir. Genel birim paketi ve release küçültme bu dar UI düzeltmesinde çalıştırılmadı. Sonraki adım: gerçek cihazda hafta/sekme geçişlerini ve birden çok forum reklam alanını kontrol etmek; sıklık testlerinin sözleşme ayrımını ayrı işte ele almak.
