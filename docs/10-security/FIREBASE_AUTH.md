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
4. Android uygulaması `com.yonababy.app` olarak durmalı. Debug ve release için SHA-1 ve SHA-256 ekle. Bu makinedeki debug anahtarı SHA-1 `50:95:C0:4C:3D:AA:46:48:A0:FC:8E:01:43:A7:23:5D:A6:F6:E1:B5`, SHA-256 `C9:03:3B:FC:C4:B0:43:9C:35:8E:C7:11:DF:9C:F8:F3:1F:A5:6A:23:C6:3F:EB:BD:96:E1:D8:A5:88:B0:88:F7`. Release anahtarı `apps/yonababy.jks`, takma ad `yonababy`; SHA-1 `0C:54:A2:1D:5F:2B:7B:02:4B:BF:41:09:51:06:86:92:D0:16:3C:4A`, SHA-256 `99:A5:27:6A:AA:33:BA:D0:C8:B7:FD:F0:A4:2B:A3:CF:56:5D:FF:6E:3E:C2:AF:1D:A2:21:5F:05:99:72:8E:38`. Parola `apps/android/keystore.properties` içindedir. Play App Signing açılırsa Play Console’daki uygulama imza sertifikasının SHA değerleri de eklenir. Bu değerler Console’a bu turda yazılmadı.
5. Güncel `google-services.json` dosyasını indirip `apps/android/app/google-services.json` üzerine koy. İndirilen dosyada `oauth_client` boş kalmamalı. İstemci sırrı bu dosyada da olmamalı.
6. Web istemci kimliğini `yonababy.googleWebClientId` olarak yerel Gradle özelliğine yaz. Değeri repoya koyma.
7. Authentication şablonlarında parola sıfırlama ve e-posta doğrulama gönderenini kontrol et. Bu mailler Firebase’de kalır ve Cloudflare Email Service’e taşınmaz. Uygulama `sendPasswordResetEmail` çağırır ve özel action URL vermez; bağlantı Firebase’in varsayılan işleyicisidir. Kayıtlı olmayan veya kapatılmış adres, gönderilmiş iletinin aynı metnini görür. Sağlayıcı, gönderen veya domain hatasının kodu loglanır; e-posta adresi loglanmaz. Şablon, sağlayıcı ve domain bu turda Console’da doğrulanmadı. Gönderim bu turda doğrulanmadı.
8. Eski parola hash’lerini Import users ile taşıma. Argon2 özeti Firebase’e otomatik uyumlu kabul edilmez.

## Eski hesaplar

Yeni kayıt Firebase’de açılır ve `POST /api/v1/auth/firebase` ile yonababy kullanıcısına bağlanır. Eski parola hesabı ilk başarılı yerel girişten sonra aynı parolayla Firebase kullanıcısı açılır ve doğrulama e-postası istenir. UID, e-posta doğrulanmadan ve oturum açıkken `POST /api/v1/auth/link-firebase` çağrılmadan bağlanmaz. Aynı e-posta ikinci kullanıcı açmaz ve hesapları birleştirmez.

Misafir, kayıt ekranından e-posta, Google veya Apple ile devam ederse aynı kullanıcı kimliği kalır. Apple ve Google, Firebase Authentication üzerinden aynı `POST /api/v1/auth/firebase` oturumuna gider. Misafir oturumu varken ikisi de `POST /api/v1/auth/upgrade-guest` ve `method: firebase` kullanır; yeni kullanıcı açılmaz. Gebelik, günlük ve forum satırları bu kimliğe bağlı olduğu için taşınmaz. Giriş ekranından var olan hesaba geçiş misafir verisini o hesaba taşımaz. Apple kimlik jetonu ve nonce API’ye gitmez; Firebase ID token gider. Apple adı ve e-postası yalnız ilk yetkilendirmede gelir. Ad yoksa istemci ad uydurmaz ve misafir yükseltmesini çağırmaz.

## Apple ile giriş — elle yapılacaklar

Bu adımlar kodla tamamlanamaz. Bu turda Apple Developer ve Firebase Console’da işaretlenmedi ve gerçek Apple hesabıyla giriş denenmedi.

1. Apple Developer’da App ID `com.yonababy.app` için Sign in with Apple capability açık olsun. Saat ve widget hedeflerine ekleme.
2. Xcode Automatic imza, bu capability’yi provisioning profile’a yazabilsin. Distribution profili bu turda doğrulanmadı.
3. Firebase Console, proje `yonababy-eb624`, Authentication bölümünde Apple sağlayıcısını aç. Hizmet kimliği, takım kimliği, anahtar kimliği ve Apple özel anahtarı Console’un istediği alanlara girilir. Bu anahtar repoya yazılmaz.
4. iOS uygulaması `com.yonababy.app` Firebase’de durmalı. Apple düğmesi Firebase ID token üretmeden yonababy oturumu açmış sayılmaz.

## Oturum

Firebase ID token API erişim belirteci değildir. Doğrulama başarılıysa mevcut refresh dönüşü geçerlidir. Çıkış yenileme oturumunu kapatır ve istemcide Firebase oturumunu da kapatır. `DELETE /api/v1/me` silme talebi açar; Firebase kullanıcısını silmez. Google penceresi kapatılırsa bu bir hata olarak gösterilmez.

API, Firebase ID token doğrulamasında iptal kontrolünü açar (`verifyIdToken(idToken, true)`). Firebase'de iptal edilmiş belirteç veya devre dışı bırakılmış kullanıcı yeni yonababy oturumu açamaz; bu kontrol Firebase Auth'a ek istek gerektirir. Daha önce açılmış yonababy access ve refresh oturumları Firebase'deki sonraki iptal veya devre dışı bırakma işleminden otomatik etkilenmez. Bu oturumların iptali mevcut yonababy oturum yaşam döngüsüne bağlıdır.
