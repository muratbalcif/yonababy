# Android metin kaynakları

- Telefon metinleri: `app/src/main/res/values/strings.xml` ve mevcut özellik XML dosyaları.
- Saat metinleri: `wear/src/main/res/values/strings.xml`.
- Ortak saat/telefon sunum metinleri: `core/watchface/src/main/res/values/core_strings.xml`.
- Türkçe varsayılandır. Mevcut `values-en` çevirileri korunur; çevrilmeyen yeni anahtarlar varsayılan kaynağa düşer.

Compose içinde `stringResource(R.string.anahtar, ...)` kullan. Ekran dışındaki modeller, doğrulamalar ve bildirim akışları `com.yonababy.core.watchface.localization.localized("anahtar", ...)` kullanabilir. Birleştirilmiş cümle yerine sıralı biçim argümanları (`%1$s`, `%2$s`) tanımla. Biçimli yüzde için `%%`, argümansız sabit yüzde için `%` kullan. Metni `const val` veya süreç boyunca saklanan bir koleksiyon içinde çözümleme; hesaplanan getter veya çağrı anında çözümle.

`LocalizationProvider`, uygulama ve Hilt model kurulumu öncesinde Android kaynak çözümleyicisini bağlar. Dinamik anahtarlarla erişilen kaynakların release küçültmede korunması `core/watchface/src/main/res/raw/localization_keep.xml` ile sağlanır. Kimlikler, API/rota anahtarları, depolanan enum değerleri, zikir senkron adları ve log biçimleri çevrilmez. Zikir adı ekranda `dhikrDisplayName` üzerinden gösterilir; kullanıcı tarafından girilen adlar korunur.

Saf JVM testleri Android Context açmaz. `ClasspathStringResolver`, test kaynaklarına bağlanan aynı `strings.xml` ve `core_strings.xml` dosyalarını okur. Başka bir XML kataloğundan `localized` anahtarı kullanılırsa çözümleyicinin kaynak dosya listesine o dosya da eklenmelidir. Testler gerekirse `LocalizedStrings.resolver` için bir `StringResolver` bağlayabilir ve sonunda önceki çözümleyiciyi geri yüklemelidir.

Doğrulama:

```sh
./gradlew :app:compileDebugKotlin :app:compileReleaseKotlin :wear:compileDebugKotlin
./gradlew :core:watchface:testDebugUnitTest :wear:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:optimizeReleaseResources
```

Depo kökünden `python3 scripts/check-mobile-localization.py`, kaynak/biçim argümanları ile doğrudan yazılmış UI metinlerini denetler.
