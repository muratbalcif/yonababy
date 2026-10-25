# Native metin kaynakları

Türkçe ana dildir. Bu değişiklik uygulama içi dil seçici eklemez. Sunucudan gelen içerikler kendi yayın ve dil sözleşmelerinde kalır.

## Android

- Ekran metinleri ilgili modülün `src/main/res/values/*.xml` kaynaklarındadır. Mevcut `values-en` çevirileri korunur; yeni anahtarların çevirisi yoksa Android Türkçe varsayılana döner.
- Compose içinde `stringResource` kullanılır. UI dışındaki metinler ortak `localized(key, ...arguments)` sınırından çözülür. Yer tutucular sıralı `%1$s`, `%2$d` biçimindedir.
- `core/watchface` içindeki `LocalizationProvider` uygulama başlamadan kaynak çözümleyicisini kurar. `localization_keep.xml`, adla bulunan metinlerin release kaynak küçültmesinde silinmesini önler.
- JVM testleri `LocalizedStrings.kt` ve aynı Türkçe XML dosyalarını kullanır; kaynak kodda ikinci bir Türkçe kopya yoktur. Bağımsız journal CI akışı da bu dosyaları test kaynaklarına ekler.

## iOS, Watch ve widget

- Ortak kaynak `apps/ios/WatchShared/Localizable.xcstrings` dosyasıdır. Xcode aynı kataloğu üç hedefin paketine derler.
- Swift kodu üretilen `L10n` erişimlerini kullanır. Yeni metni kataloğa ekledikten sonra `python3 apps/ios/Localization/generate_l10n.py` çalıştırılır. Üretilen dosya elle değiştirilmez.
- Parametreli metinler `%1$@` gibi sıralı yer tutucular kullanır. Değişken değerleri çevrilmiş şablona verilir; metin içindeki yüzde işareti formatta `%%` olarak yazılır.
- Uygulama adları her hedefin `InfoPlist.xcstrings` kataloğundadır.

## Kimlik ve görünen etiket

API kodları, enum ağ değerleri, reklam kimlikleri, tarihin taşıma biçimi ve kullanıcıya ait kayıtlar çevrilmez. Zikir hazır adları mevcut kayıt/senkronizasyon kimliklerini korur; görünen adları ayrıca yerelleştirilir. Ay adı olan “Ara” ile arama eylemi ayrı kaynak anahtarlarıdır.

## Kontroller

```sh
python3 -m unittest discover -s scripts -p 'test_mobile_localization.py'
python3 scripts/check-mobile-localization.py
python3 apps/ios/Localization/generate_l10n.py --check
```

CI; eksik anahtarları, tekrar eden Android kaynaklarını, çeviri parametre türlerini, Türkçe iOS kaynaklarını, üretilen erişimlerin güncelliğini ve doğrudan native UI çağrılarındaki sabit metinleri denetler. UI taraması dar bir korumadır; tüm dil sözdiziminin anlamsal çözümleyicisi değildir. Yeni model, hata veya bildirim metinleri de kaynaklara eklenmelidir.

26 Ekim 2026 doğrulaması: iPhone, Watch ve widget simulator derlemeleri başarılı; 233 iOS testi sıfır hata ile çalıştı, mevcut bir opt-in test atlandı. Android debug/release telefon ve debug Wear Kotlin derlemeleri, yayın kaynak optimizasyonu, ortak modülün 30 testi ve Wear'ın 4 testi geçti. Bağımsız JVM journal/isim karşılaştırma akışının 14 testi de geçti. Android uygulama paketinin 331 testinde 12 mevcut başarısızlık var: AdsPolicy (3), JournalPhotoSession (4), ArchitectureRules (2), ApiContract (1), IntroSlides (1), NetworkLogger (1). Önceki kaynakla izole karşılaştırmada aynı test adları ve hata mesajları elde edildi; bu işte ilgili ürün davranışları veya test beklentileri değiştirilmedi.
