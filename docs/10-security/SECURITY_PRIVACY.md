# Güvenlik, Gizlilik ve Mevzuat

## Veri yaklaşımı
Gebelik bilgileri, günlük metinleri ve medya kayıtları hassas kabul edilir. Veri minimizasyonu, amaçla sınırlılık ve en az yetki ilkesi uygulanır.

## Zorunlu teknik kontroller
- API seviyesinde sahiplik ve yetki kontrolü
- Güvenli parola hashleme ve güvenli oturum yönetimi. Yeni hesaplar Firebase Authentication kullanır. Uygulama ayrıntısı `docs/03-architecture/IDENTITY.md` ve `docs/10-security/FIREBASE_AUTH.md` içindedir.
- TLS ve uygun saklama şifrelemesi
- Günlük medyası için özel depolama ve kontrollü erişim. V1'de fotoğraf kapalıdır; herkese açık adres üretilmez
- Tahlil sonucu dosyası sahibine aittir. Depolama anahtarı kullanıcıyla başlar, indirme kısa sürelidir ve yönetim kataloğu bu dosyayı açmaz
- Rate limit ve giriş doğrulaması
- Yönetim panelinde RBAC ve audit log
- Yedekleme, geri yükleme ve olay müdahale prosedürü
- Üçüncü taraf SDK ve servislerin veri akışının incelenmesi
- Çökme tanılaması mevcut `yonababy-eb624` Firebase projesindeki Crashlytics’e gider. Yayın derlemesi yığın, sürüm, derleme numarası, platform, ortam, ekran adı, ağ durumu ve kişisel veri içermeyen teknik kullanıcı kimliğini gönderir. E-posta, telefon, ad, belirteç, parola, gebelik tarihi, sağlık metni, günlük ve API gövdesi gönderilmez. Beklenen 400 ve 401 yanıtı çökme değildir. Herkese açık gizlilik taslağı ve mağaza veri güvenliği formları bu akışı henüz yazmaz; yayın öncesi uzman incelemesi gerekir
- Hesap silme ve veri dışa aktarma prosedürü

## KVKK ve yayın öncesi inceleme
Veri işleme amaçları, envanter, hukuki dayanak, gerekli açık rıza, saklama/silme süreleri ve kullanıcı bilgilendirmeleri uzmanla değerlendirilir. Bu doküman hukuki görüş değildir.

## Sağlık ve manevi içerik
yonababy teşhis/tedavi hizmeti veya dinî otorite değildir. Tıbbi içerik uzman incelemesinden geçer. Manevi içerik kaynak, telif ve yorum farklılıkları dikkate alınarak doğrulanır.

## Satın alma güvenliği
Mağaza makbuzu ve abonelik durumu sunucuda doğrulanır. İstemci beyanı tek başına premium erişimi vermez.
