# Firebase Authentication

Yeni e-posta/parola, parola sıfırlama, e-posta doğrulama ve Google girişi Firebase Authentication kullanır. yonababy kullanıcı kimliği ve API oturumu durur. FCM gönderimi bu işle değişmedi.

Bu dosyadaki konsol adımları kodla tamamlanamaz. Bu turda Firebase Console’da sağlayıcı açılmadı, SHA eklenmedi, `google-services.json` yenilenmedi ve gerçek cihazda giriş denenmedi.

## Kodun gördüğü yapılandırma

- Android paket adı `com.yonababy.app`. `apps/android/app/google-services.json` içindeki `package_name` aynıdır.
- Bu dosyadaki `oauth_client` listesi boştur. Google düğmesi, web istemci kimliği yazılmadan hesap açmış gibi davranmaz.
- Web istemci kimliği `apps/android/gradle.properties` içinde `yonababy.googleWebClientId` olarak verilir. Repoya yazılmaz. OAuth istemci sırrı uygulamada yoktur.
- API, Firebase ID token’ı mevcut `FIREBASE_PROJECT_ID`, `FIREBASE_CLIENT_EMAIL` ve `FIREBASE_PRIVATE_KEY` hesabıyla doğrular. Eski `FCM_*` adları da okunur. Bu hesap FCM ile aynı adlı Admin uygulamasını paylaşır. Ayrı bir ikinci kimlik sistemi eklenmedi.

## Firebase Console’da elle yapılacaklar

1. Proje `yonababy-eb624` kalsın. Yeni proje açma.
2. Authentication bölümünde Email/Password sağlayıcısını aç. E-posta bağlantısı (passwordless) gerekmez.
3. Aynı yerde Google sağlayıcısını aç. Destek e-postası seç. Web istemci kimliği otomatik oluşur.
4. Android uygulaması `com.yonababy.app` olarak durmalı. Debug ve release için SHA-1 ve SHA-256 ekle. Bu makinedeki debug anahtarı SHA-1 `50:95:C0:4C:3D:AA:46:48:A0:FC:8E:01:43:A7:23:5D:A6:F6:E1:B5`, SHA-256 `C9:03:3B:FC:C4:B0:43:9C:35:8E:C7:11:DF:9C:F8:F3:1F:A5:6A:23:C6:3F:EB:BD:96:E1:D8:A5:88:B0:88:F7`. Release imza yapılandırması bu makinede boştu; release parmak izi okunmadı. Bu değerler Console’a bu turda yazılmadı.
5. Güncel `google-services.json` dosyasını indirip `apps/android/app/google-services.json` üzerine koy. İndirilen dosyada `oauth_client` boş kalmamalı. İstemci sırrı bu dosyada da olmamalı.
6. Web istemci kimliğini `yonababy.googleWebClientId` olarak yerel Gradle özelliğine yaz. Değeri repoya koyma.
7. Authentication şablonlarında parola sıfırlama ve e-posta doğrulama gönderenini kontrol et. Gönderim bu turda doğrulanmadı.
8. Eski parola hash’lerini Import users ile taşıma. Argon2 özeti Firebase’e otomatik uyumlu kabul edilmez.

## Eski hesaplar

Yeni kayıt Firebase’de açılır ve `POST /api/v1/auth/firebase` ile yonababy kullanıcısına bağlanır. Eski parola hesabı ilk başarılı yerel girişten sonra aynı parolayla Firebase kullanıcısı açılır ve doğrulama e-postası istenir. UID, e-posta doğrulanmadan ve oturum açıkken `POST /api/v1/auth/link-firebase` çağrılmadan bağlanmaz. Aynı e-posta ikinci kullanıcı açmaz ve hesapları birleştirmez.

Misafir, kayıt ekranından e-posta veya Google ile devam ederse aynı kullanıcı kimliği kalır. Gebelik, günlük ve forum satırları bu kimliğe bağlı olduğu için taşınmaz. Giriş ekranından var olan hesaba geçiş misafir verisini o hesaba taşımaz.

## Oturum

Firebase ID token API erişim belirteci değildir. Doğrulama başarılıysa mevcut refresh dönüşü geçerlidir. Çıkış yenileme oturumunu kapatır ve istemcide Firebase oturumunu da kapatır. `DELETE /api/v1/me` silme talebi açar; Firebase kullanıcısını silmez. Google penceresi kapatılırsa bu bir hata olarak gösterilmez.
