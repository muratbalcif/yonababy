# Mobil UX akışları

Faz 1 envanteridir. İş mantığı içermez. Figma veya başka bir görsel prototip dosyası depoda yoktur. Karşılama, giriş ve kayıt yumuşak kil düzenindedir. Ana sayfa hâlâ iskelettir.

## Ekran durumu

| Ekran | Durum |
|---|---|
| Açılış ve oturum kontrolü | Var. `SessionLoading` |
| Tanıtım slaytları | Yok. Karşılama tek ekran olarak yenilendi |
| Misafir, giriş, kayıt, Google | Var. `/`, `/login`, `/register` |
| Parola sıfırlama isteği | Var. `/forgot-password`. Onay ekranı yok |
| Gebelik başlangıç tarihi | Yok |
| İçerik tercihleri | Yok |
| Bildirim tercihleri | Yok |
| Ana sayfa | Var. İskelet. Hafta, içerik ve anı yok |
| Gebelik haftası, haftalık gelişim | Yok |
| Manevi içerik, günlük içerik | Yok |
| Anı defteri, favoriler | Yok |
| Profil | Var. Yalnız görünen ad |
| Ayarlar ve gizlilik | Yok. Silme talebi ayrı ekran |
| Hesap bağlama, silme talebi | Var |

Gebelik, içerik, anı, premium ve bildirim ekranları sonraki fazların işidir. Bu tabloda yalnızca yerleri boş olarak durur.

## Akışlar

İlk açılışta oturum okunur. Oturum yoksa karşılama açılır. Misafir devam, kayıt veya Google aynı kullanıcı oturumunu ana sayfaya taşır. Giriş `/login` üzerindedir. Kayıtlı oturum uygulamayı ana sayfada açar. Ağ yokken kayıtlı token silinmez. Kullanıcı karşılama ekranına döner ve bağlantı mesajını görür.

Ana sayfadan profil, hesap bağlama, silme talebi ve çıkışa gidilir. Alt sekme yoktur. Gebelik tarihi adımı yoktur. Ana sayfa, tarih girilmeden açılır.

Geri, Stack üzerinden çalışır. Giriş ve kayıtta ayrıca “Geri” bağlantısı vardır. Karşılama tek ekrandır; slayt yoktur. “Başlayalım” kayda, “Hesabım var, giriş yap” girişe gider. Misafir devam karşılama ve girişte görünür. Google, giriş ve kayıtta durur. Boş anı, boş içerik ve boş favori ekranı yoktur. İzin reddi için bildirim veya medya diyaloğu yoktur.

## Prototip listesi

Tıklanabilir prototip için öncelik sırası:

1. Karşılama, giriş, kayıt, misafir ve ana sayfa. Geçişler bugün kodda vardır.
2. Gebelik tarihi, ardından hafta özeti. Henüz yok.
3. Ana sayfadan haftalık gelişim, günlük içerik, manevi içerik, anı ve favorilere gidiş. Henüz yok.
4. Profil, ayarlar, bildirim tercihi ve çıkış. Profil ve çıkış vardır.

## Kullanılabilirlik

Gerçek kullanıcı testi yapılmadı. İlk senaryo adayı: karşılama, misafir devam, ana sayfanın ne sunduğunu anlama, çıkış. İkinci aday: kayıt, hata mesajını okuma, geri dönme. Bu senaryolar uygulanmış sayılmaz.
