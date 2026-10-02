# Mobil UX akışları

Faz 1 envanteridir. İş mantığı içermez. Figma veya başka bir görsel prototip dosyası depoda yoktur. Karşılama, giriş ve kayıt yumuşak kil düzenindedir. Ana sayfa hâlâ iskelettir.

## Ekran durumu

| Ekran | Durum |
|---|---|
| Açılış ve oturum kontrolü | Var. `SessionLoading` |
| Tanıtım slaytları | Var. Üç slayt. Atla kayda gider. İçerik ve anı bu slaytlarda açılmaz |
| Misafir, giriş, kayıt, Google | Var. `/`, `/login`, `/register` |
| Parola sıfırlama isteği | Var. `/forgot-password`. Onay ekranı yok |
| Gebelik başlangıç tarihi | Ekranı var. Tarih seçilmez, hafta hesaplanmaz, kayıt tutulmaz |
| İçerik tercihleri | Ekranı var. Seçim saklanmaz |
| Bildirim tercihleri | Ekranı var. Bildirim kurulmaz |
| Ana sayfa | Var. Karşılama dilinde düzen. Hafta sayısı yok; tarih alanı boş |
| Gebelik haftası, haftalık gelişim | Yok |
| Manevi içerik, günlük içerik | Yok |
| Anı defteri, favoriler | Yok |
| Profil | Var. Yalnız görünen ad |
| Ayarlar ve gizlilik | Yok. Silme talebi ayrı ekran |
| Hesap bağlama, silme talebi | Var |

Gebelik, içerik, anı, premium ve bildirim ekranları sonraki fazların işidir. Bu tabloda yalnızca yerleri boş olarak durur.

## Akışlar

İlk açılışta oturum okunur. Oturum yoksa karşılama açılır. Misafir devam, kayıt veya Google aynı kullanıcı oturumunu ana sayfaya taşır. Giriş `/login` üzerindedir. Kayıtlı oturum uygulamayı ana sayfada açar. Ağ yokken kayıtlı token silinmez. Kullanıcı karşılama ekranına döner ve bağlantı mesajını görür.

Ana sayfa karşılama dilindedir: selamlama, boş gebelik haftası alanı, gelişim notu, dört kısa kart ve alt bant. Hafta, gün ve tahmini doğum tarihi hesaplanmaz. Kartlardaki tıbbi veya manevi metin yoktur. Alt şerit Ana Sayfa, Keşfet, Anı Defteri, Manevi ve Profil gösterir. Yalnız Profil mevcut profil ekranına gider. Keşfet, anı ve manevi ekranları yoktur. Çıkış, hesap oluşturma, Google bağlama ve silme talebi profilde durur. Ana sayfada gebelik tarihi sorulmaz.

Geri, Stack üzerinden çalışır. Giriş ve kayıtta ayrıca “Geri” bağlantısı vardır. Karşılama tek ekrandır. “Yolculuğa başla” üç tanıtım slaytına gider; “Atla” ve son slayt kaydı açar. “Misafir olarak devam et” kısa bir açıklama ekranına gider, ardından misafir oturumu açılır. “Giriş yap” girişe gider. Kayıt başarısından sonra tarih, tercih, hatırlatma ve tamam adımları görünür. Bu adımlar hafta hesaplamaz, tercih kaydetmez ve bildirim kurmaz. Giriş başarısı ana sayfaya döner. Boş anı, boş içerik ve boş favori ekranı yoktur. İzin reddi için bildirim veya medya diyaloğu yoktur.

## Prototip listesi

Tıklanabilir prototip için öncelik sırası:

1. Karşılama, giriş, kayıt, misafir ve ana sayfa. Geçişler bugün kodda vardır.
2. Gebelik tarihi, ardından hafta özeti. Henüz yok.
3. Ana sayfadan haftalık gelişim, günlük içerik, manevi içerik, anı ve favorilere gidiş. Henüz yok.
4. Profil, ayarlar, bildirim tercihi ve çıkış. Profil ve çıkış vardır.

## Kullanılabilirlik

Gerçek kullanıcı testi yapılmadı. İlk senaryo adayı: karşılama, misafir devam, ana sayfanın ne sunduğunu anlama, çıkış. İkinci aday: kayıt, hata mesajını okuma, geri dönme. Bu senaryolar uygulanmış sayılmaz.
