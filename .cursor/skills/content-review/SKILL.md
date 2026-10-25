---
name: content-review
description: yonababy gebelik, sağlık veya manevi içerik taslaklarını kaynak, uzman incelemesi, dil ve yayın durumuna göre kontrol eder. İçerik taslağı, kaynak kontrolü, onay veya yayın işlerinde kullan.
---

# Content Review

Bu akış her görevde okunmaz. İçerik taslağı, kaynak kontrolü veya yayın kararı işinde uygulanır. Uzman onayının yerine geçmez.

## Amaç
İçeriğin türüne uygun incelemeden geçmesi, kaynağın saklanması ve kullanıcıya yargılamayan bir dille sunulması.

## Kaynak dokümanlar
- `docs/04-domain/DOMAIN_RULES.md`
- `docs/08-admin/ADMIN_SPEC.md`
- `docs/10-security/SECURITY_PRIVACY.md`
- Durum adları: `.cursor/rules/60-content-domain.mdc`

## İş akışı

1. **İçerik türünü belirle**
   - Gebelik veya bilgilendirici sağlık içeriği
   - Ayet, hadis, dua veya editoryal manevi öneri; bunlar birbirinden ayrıdır
   - Günlük içerik
   - Analizde tanımlı olmayan tür ekleme.

2. **Kaynak ve hakları kontrol et**
   - Kaynak, referans ve mümkünse özgün metin bilgisini kaydet.
   - Çeviri ve alıntılarda telif koşullarını kontrol et.
   - Kaynağı doğrulanamayan dinî içeriği yayıma hazır işaretleme.
   - Kaynak metni ile editoryal yorumu birbirinden ayır.

3. **Uzman incelemesini belirle**
   - Sağlık içeriğini ilgili sağlık uzmanının incelemesine yönlendir.
   - Dinî kaynak veya yorum içeren içeriği uygun yetkinlikte bir inceleyiciye yönlendir.
   - İnceleme yoksa onaylanmış gösterme.
   - İnceleyicinin kim olduğu operasyonel olarak seçilmemiştir (`docs/14-decisions/DECISIONS.md`).

4. **Dil ve güvenlik kontrolü yap**
   - Teşhis, tedavi veya kişiye özel tıbbi öneri iddiası bulunmamalı.
   - Bağlayıcı dinî hüküm veya yonababy'nın dinî otorite olduğu izlenimi bulunmamalı.
   - Korkutucu, suçluluk oluşturan, yargılayıcı veya zorlayıcı ifadeleri düzelt.
   - Gerektiğinde uzman desteğine başvurma yönlendirmesi ekle.

5. **Yayın metaverisini hazırla**
   Alan kuralları şunların saklanmasını gerektirir: içerik türü, kaynak/referans, inceleyen, onaylayan, sürüm, yayın tarihi, yayın durumu.

6. **Yayın durumunu doğrula**
   - Durumlar: taslak, incelemede, onaylandı, yayınlandı, arşivlendi.
   - Admin sırası: taslak, tür, kaynak/telif, uzman incelemesi, onay, sürüm ve yayın tarihi, planlı veya anlık yayın, geri bildirim ve revizyon.
   - Taslak ve incelemede içerik son kullanıcıya açılmaz.
   - Revizyonda önceki sürüm ve onay geçmişi korunur.
   - Ayrı bir "reddedildi" durumu dokümanlarda tanımlı değildir. Uygun değilse içerik revizyonda veya taslakta kalır.

## Tamamlama çıktısı
- İçerik türü
- Kaynak ve telif durumu
- Gerekli uzman incelemesi
- Dil ve güvenlik düzeltmeleri
- Eksik metaveri
- Önerilen durum
