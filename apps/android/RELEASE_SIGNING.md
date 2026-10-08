# Release imzası

Bu anahtar, uygulamanın sonraki güncellemelerini aynı `applicationId` ile yüklemek için gerekir. Kaybedilirse mağaza aynı uygulamaya yeni sürüm kabul etmez. Anahtarı parola yöneticisinde ve çevrimdışı bir yedekte tutun. Repoya, sohbete veya loga yazmayın.

## Anahtar üretimi

Makinenizde, deponun dışında:

```bash
keytool -genkeypair -v \
  -keystore "$HOME/yonababy-release.jks" \
  -alias yonababy \
  -keyalg RSA -keysize 2048 -validity 10000
```

`keytool` parolayı sorar. Üretilen dosyayı `apps/android` içine koymayın.

## Gradle’ın okuduğu yer

Öncelik ortam değişkenindedir. Yoksa `apps/android/keystore.properties` okunur. Bu dosya `.gitignore` içindedir. Örnek alan adları `keystore.properties.example` dosyasındadır.

| Alan | Ortam değişkeni |
|---|---|
| `storeFile` | `YONABABY_STORE_FILE` |
| `storePassword` | `YONABABY_STORE_PASSWORD` |
| `keyAlias` | `YONABABY_KEY_ALIAS` |
| `keyPassword` | `YONABABY_KEY_PASSWORD` |

`storeFile`, `apps/android` dizinine göre ya da mutlak yol olabilir.

Bilgi yokken `assembleRelease` imzasız `app-release-unsigned.apk` üretir. Bu dosya mağazaya yüklenmez. Debug imzası değişmez.

Dört alan da doluysa paket `app-release.apk` olur. Doğrulama:

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

## Reklam kimlikleri

Release reklam birimleri `yonababy.admobAndroidAppId`, `yonababy.admobAndroidBannerId`, `yonababy.admobAndroidInterstitialId`, `yonababy.admobAndroidRewardedId` ve `yonababy.admobAndroidNativeId` Gradle özellikleridir. Kaynak koda sabitlenmez. Boşsa release reklam açılmaz. Debug derlemesi Google test kimliğini kullanır.
