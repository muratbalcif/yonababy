# API Sözleşmesi

API REST yaklaşımıyla ve `/api/v1` altında sürümlenir. OpenAPI ile endpoint şemaları, doğrulama, yetki, hata kodları, sayfalama, idempotency ve rate limit belgelenir.

## Çekirdek endpoint envanteri
| Metot | Endpoint | Amaç |
|---|---|---|
| POST | `/api/v1/auth/register` | E-posta/parola kaydı |
| POST | `/api/v1/auth/login` | E-posta/parola girişi |
| POST | `/api/v1/auth/google` | Google kimlik belirteciyle giriş |
| POST | `/api/v1/auth/guest` | Misafir oturumu |
| POST | `/api/v1/auth/upgrade-guest` | Misafir kaydını aynı kullanıcıya bağlama |
| POST | `/api/v1/auth/refresh` | Oturum yenileme |
| POST | `/api/v1/auth/logout` | Oturumu iptal etme |
| POST | `/api/v1/auth/password-reset/request` | Parola sıfırlama isteği. E-posta yapılandırılmadıysa 503. Kayıtlı adres aynı genel yanıtı alır |
| POST | `/api/v1/auth/password-reset/confirm` | Tek kullanımlık sıfırlama tokenı ile yeni parola |
| POST | `/api/v1/auth/link-account` | Oturum açıkken Google hesabını aynı e-postayla bağlama |
| GET | `/api/v1/me` | Kullanıcı bilgisi ve açık silme talebi |
| DELETE | `/api/v1/me` | Hesap silme talebi |
| GET | `/api/v1/users/me` | Profil |
| PATCH | `/api/v1/users/me` | Görünen ad ve avatar |
| GET | `/api/v1/account-deletion-requests/me` | Açık silme talebi. Talep yoksa gövde JSON `null` |
| POST | `/api/v1/account-deletion-requests/me/cancel` | Bekleyen talebi iptal |
| GET/POST | `/api/v1/pregnancy` | Aktif gebelik. Gövde `kind` (`lastPeriod` veya `due`) ve `YYYY-MM-DD` tarih. Kayıt yoksa GET 204 döner. Aktif kayıt varsa tarih aynı satırda güncellenir. Yoksa yeni satır açılır. Aynı tarihte denetim yazılmaz |
| POST | `/api/v1/pregnancy/close` | Aktif gebeliği neden sormadan kapatır. Gövde yok. Kayıt silinmez ve yeniden açılmaz. Aktif kayıt yoksa 404 `Aktif gebelik yok.` İkinci aktif kayıt 409 `Aktif gebelik zaten var.` |
| GET/PATCH | `/api/v1/preferences` | İçerik tercihleri: `growth`, `spirit`, `care`, `journal` |
| GET | `/api/v1/pregnancy/weeks/{week}` | 0–41. Gövde `week`, `currentWeek`, `timing`, `content`, `size`. Not yalnız `published` `week_development` ve kaynaklıysa doludur. `size` yalnız `published` `week_size` ve zorunlu alanları geçerliyse doludur. Boy `cm`, ağırlık `g` döner. Geçersiz ağırlık `weight` alanını düşürür. Gebelik haftası yoksa `timing` `unknown` kalır ve seçilen haftanın içeriği okunur. Aralık dışı hafta 400 |
| GET | `/api/v1/admin/content/access` | Oturumdaki kullanıcının içerik yetkileri |
| GET | `/api/v1/admin/content/weeks` | 0–41 haftanın durum listesi. `content.view` gerekir |
| GET/PUT | `/api/v1/admin/content/weeks/{week}` | Taslak okuma ve kaydetme. Yayımlanmış satır yerinde değişmez |
| POST | `/api/v1/admin/content/weeks/{week}/submit` | İncelemeye gönderme. `content.edit` |
| POST | `/api/v1/admin/content/weeks/{week}/review` | İncelemeye alma. `content.review` |
| POST | `/api/v1/admin/content/weeks/{week}/revision` | Revizyon isteme. Not gerekir |
| POST | `/api/v1/admin/content/weeks/{week}/comments` | İnceleme yorumu |
| POST | `/api/v1/admin/content/weeks/{week}/approve` | Onay. Yazan onaylayamaz. `content.approve` |
| POST | `/api/v1/admin/content/weeks/{week}/publish` | Yayın. Onaylayan yayımlayamaz. Özet, her iki metin ve kaynak zorunlu. `content.publish` |
| POST | `/api/v1/admin/content/weeks/{week}/archive` | Arşiv. `content.archive` |
| GET | `/api/v1/home` | Ana sayfa |
| GET | `/api/v1/content` | İçerik listesi |
| GET | `/api/v1/content/{id}` | İçerik detayı |
| POST/DELETE | `/api/v1/content/{id}/favorite` | Favori |
| GET/POST | `/api/v1/journal` | Günlük listeleme/oluşturma |
| PATCH/DELETE | `/api/v1/journal/{id}` | Günlük güncelleme/silme |
| GET | `/api/v1/subscriptions/plans` | Paketler |
| GET | `/api/v1/subscriptions/me` | Abonelik durumu |
| POST | `/api/v1/subscriptions/verify` | Satın alma doğrulama |
| POST | `/api/v1/subscriptions/restore` | Geri yükleme |
| POST | `/api/v1/notifications/device` | Cihaz bildirimi kaydı |

## API ilkeleri
- DTO ve giriş doğrulaması zorunludur.
- Kullanıcı sahipliği ve rol kontrolü backend'de yapılır.
- Hassas veriler gereksiz yanıtlara eklenmez.
- Standart hata gövdesi `code`, kullanıcıya uygun `message` ve `requestId` içerir.
- Satın alma doğrulaması sunucuda yapılır.
- Sözleşme ve örnekler gerçek implementasyonla senkron tutulur.

Kimlik uçlarında access token `Authorization: Bearer` başlığında taşınır. Query parametresinde token okunmaz. `GET /api/v1/auth/me` ve `POST /api/v1/account/deletion-requests` kullanılmaz. Kullanıcı bilgisi `GET /api/v1/me`, silme talebi `DELETE /api/v1/me` uçundadır. Ayrıntı: `docs/03-architecture/IDENTITY.md`.
