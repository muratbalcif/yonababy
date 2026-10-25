# iOS yerelleştirme

`WatchShared/Localizable.xcstrings` uygulama metinlerinin Türkçe kaynak kataloğudur. Xcode'un mevcut `WatchShared` synchronized grubu kataloğu ve `L10n.swift` erişimcilerini iPhone, Watch ve widget hedeflerinin her birine dahil eder. Her hedef kendi bundle kaynağını okur; XCTest içinden çağrıldığında da test bundle'ı yerine uygulama bundle'ı kullanılır. Her hedefin uygulama adı kendi `InfoPlist.xcstrings` dosyasındadır.

Metin eklerken bağlama uygun anlamsal anahtar ve Türkçe `stringUnit` ekleyin. Dinamik değerleri konumlu `%1$@`, `%2$@` parametreleriyle tanımlayın; cümleyi önce birleştirip yerelleştirmeye göndermeyin. Aynı Türkçe sözcük farklı anlamlara geliyorsa ayrı anahtar kullanın; örneğin Aralık kısaltması ile arama eylemi ayrı anahtarlardır.

Erişimcileri üretmek ve güncelliğini denetlemek için:

```sh
python3 apps/ios/Localization/generate_l10n.py
python3 apps/ios/Localization/generate_l10n.py --check
```

`L10n` parametreli erişimcileri `String` alır; sayılar ve diğer değerler çağrı noktasında `String(describing:)` ile önceki gösterim korunarak geçirilir. Kullanıcı verileri format dizgesi olarak değerlendirilmez. Mevcut sayısal `String(format:)` şablonları da katalogdan okunur.

Türkçe kaynak dil korunur; bu değişiklik ek dil veya dil seçici eklemez. Tarih seçiciler, tarih formatlayıcıları ve gösterim amaçlı büyük harf dönüşümleri `L10n.locale` kullanır. Sunucu içeriği, API/wire değerleri, enum kimlikleri, görsel/SF Symbol adları, erişilebilirlik test kimlikleri ve tarih protokolü şablonları çevrilmez. Türkçe içerik normalizasyonu ve eşleştirme kuralları mevcut Türkçe locale ile devam eder. Kaydedilen/senkronlanan zikir adları sabittir; yalnızca `DhikrClockRules.displayName` üzerinden gösterilen hazır adlar yerelleştirilir.

Sistem Photo Picker kullanımı izin açıklaması gerektirmez; mevcut plist dosyalarında `NS*UsageDescription` metni bulunmaz. Gelecekte izin açıklaması eklenirse ilgili hedefin `InfoPlist.xcstrings` kataloğuna eklenmelidir.
