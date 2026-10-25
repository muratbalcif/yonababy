# API Taslağı

> Erken özettir. Kanonik sözleşme: `docs/06-api/API_CONTRACT.md` (`/api/v1`). Bu dosyadaki yollar (`/journal-entries`, `/subscription/verify`, `/content/weeks/:week` ve benzeri) uygulanmaz.

Bu liste başlangıç sözleşme taslağıdır; gerçek endpoint'ler kodla birlikte kesinleştirilir.

## Örnek kaynaklar
- `POST /auth/...` — kimlik doğrulama akışları
- `GET /me` — oturum açmış kullanıcı profili
- `GET /pregnancy/current` — aktif gebelik özeti
- `POST /pregnancy` — gebelik verisi oluşturma/güncelleme
- `GET /content/weeks/:week` — haftalık içerik
- `GET /spiritual-content` — filtrelenmiş manevi içerikler
- `GET /journal-entries` — kullanıcının günlük kayıtları
- `POST /journal-entries` — kayıt oluşturma
- `PATCH /journal-entries/:id` — sahiplik doğrulamalı güncelleme
- `DELETE /journal-entries/:id` — sahiplik doğrulamalı silme
- `GET /subscription` — sunucuda doğrulanmış abonelik durumu
- `POST /subscription/verify` — mağaza satın alımını doğrulama
- `PATCH /notification-preferences` — bildirim tercihleri

## Sözleşme ilkeleri
- İstek ve yanıt şemaları açıkça tanımlanır.
- Hata yanıtları tutarlı ve hassas veri içermeyen yapıdadır.
- Liste uçları sayfalama ve filtreleme kurallarını belirtir.
- Yetki kontrolleri her kaynak için uygulanır.
- Örnek yanıtlar gerçek sözleşmeyle eşleşmeden istemciye kopyalanmaz.
