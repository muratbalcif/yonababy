# Ürün Gereksinimleri

## Kullanıcı akışı
1. Kullanıcı tanıtımı görür.
2. Hesap oluşturmadan misafir devam eder veya hesap açar. Hesap, e-posta/parola veya Google ile açılır.
3. Gebelik tarihini ve hesaplama girdilerini kaydeder.
4. Manevi içerik ve bildirim tercihlerini belirler.
5. Ana sayfada gebelik takibi, günlük içerik ve anı alanlarına erişir.

## Fonksiyonel kapsam
- Kimlik: misafir kullanım; e-posta/parola ve Google ile kayıt ve giriş; oturum yenileme; hesap yönetimi; silme talebi. Talep, hesabın silinmesi değildir. Oluşturma, durum izleme ve operasyonel tamamlama ayrıdır. Karar: `docs/14-decisions/DECISIONS.md` yonababy-ID-001, yonababy-ID-002, yonababy-ID-003.
- Gebelik: aktif gebelik kaydı, tarih güncelleme, hafta/gün hesaplama
- Ana sayfa: güncel hafta, ilgili içerik ve günlük içerik
- İçerik: kategori, detay, kaynak, yayın durumu ve favori
- Günlük/Anı: kayıt oluşturma, düzenleme, silme ve medya ilişkilendirme
- Bildirim: cihaz kaydı, tercih ve gönderim kontrolü
- Abonelik: plan görüntüleme, satın alma, doğrulama, durum ve restore
- Yönetim: içerik taslağı, inceleme, onay, yayınlama ve denetim izi

## Ekran envanteri
- Karşılama/onboarding
- Ana sayfa
- Haftalık gebelik
- Manevi içerik
- Günlük içerik
- Anı defteri
- Premium
- Ayarlar ve gizlilik

## Kabul ilkeleri
- Gebelik haftası ve içeriği hesaplanan dönemle tutarlı olmalı.
- Onaysız içerik kullanıcıya sunulmamalı.
- Günlük kayıtları yalnızca sahibince erişilebilir olmalı.
- Premium koşulları satın alma öncesi açıkça görünmeli.
- Bildirimler ölçülü, isteğe bağlı ve kapatılabilir olmalı.
- Premium tanıtımı temel kullanıcı akışını gereksiz kesmemeli.
- E-posta/parola yönteminde parola düz metin saklanmaz. Güvenli hash gerekir. Algoritma ayrıca seçilir.
- Misafir gebelik ve günlük verisi hassastır. Korunması, hesapla ilişkilendirilmesi ve kaybının önlenmesi yazılmadan kimlik dilimi tamamlanmış sayılmaz. İlişkilendirme stratejisi henüz karar değildir.
