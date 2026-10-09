import Link from 'next/link';
import {
  privacyContactEmail,
  privacyControllerAddress,
  privacyControllerName,
  privacyEffectiveDate,
  privacyHostingName,
  privacyTransferBasis,
} from '@/site/site-config';
function Gap({ children }: { children: string }) {
  return <strong className="yb-gap">{children}</strong>;
}

function Filled({ value, missing }: { value: string; missing: string }) {
  if (!value) {
    return <Gap>{missing}</Gap>;
  }
  return <span>{value}</span>;
}

export function PrivacyPage() {
  return (
    <div className="yb">
      <a className="yb-skip" href="#icerik">
        İçeriğe geç
      </a>
      <header className="yb-top">
        <Link className="yb-brand" href="/">
          <svg width="28" height="28" viewBox="0 0 108 108" aria-hidden="true">
            <circle cx="54" cy="54" r="46" fill="#F5E8F1" />
            <circle cx="54" cy="54" r="26" fill="#8C306D" />
          </svg>
          yonababy
        </Link>
        <Link className="yb-button yb-button-quiet" href="/">
          Ana sayfa
        </Link>
      </header>
      <main className="yb-legal" id="icerik">
        <p className="yb-kicker">Taslak</p>
        <h1>Gizlilik Politikası</h1>
        <p className="yb-lede">
          Bu metin yonababy uygulamasının ve tanıtım sitesinin işlediği verileri, kodda görülen davranışa göre açıklar.
          Veri sorumlusu bilgisi ve hukuki dayanak doldurulmadan yürürlüğe girmez.
        </p>
        <p>
          Son güncelleme:{' '}
          <Filled value={privacyEffectiveDate} missing="Yürürlük tarihi doldurulacak" />
        </p>

        <section className="yb-review" aria-label="Doldurulacak alanlar">
          <h2>Doldurulacak alanlar</h2>
          <p>Aşağıdaki bilgiler repoda yoktur. Sayfa bunları uydurmaz.</p>
          <ul>
            <li>
              Veri sorumlusu: <Filled value={privacyControllerName} missing="Unvan doldurulacak" />
            </li>
            <li>
              Adres: <Filled value={privacyControllerAddress} missing="Adres doldurulacak" />
            </li>
            <li>
              İletişim:{' '}
              {privacyContactEmail ? (
                <a href={`mailto:${privacyContactEmail}`}>{privacyContactEmail}</a>
              ) : (
                <Gap>İletişim e-postası doldurulacak</Gap>
              )}
            </li>
            <li>
              Barındırma hizmeti: <Filled value={privacyHostingName} missing="Hizmet sağlayıcı adı doldurulacak" />
            </li>
            <li>
              Yurt dışı aktarım dayanağı:{' '}
              <Filled value={privacyTransferBasis} missing="Aktarım mekanizması doldurulacak" />
            </li>
          </ul>
        </section>

        <section aria-labelledby="kapsam">
          <h2 id="kapsam">1. Giriş ve kapsam</h2>
          <p>
            Bu taslak, yonababy Android uygulamasını ve bu tanıtım sitesini kapsar. yonababy gebelik takibi, haftalık
            ve günlük içerik, isteğe bağlı manevi içerik, anı günlüğü, forum ve bildirim sunar. Sağlık hizmeti veya
            dinî otorite değildir.
          </p>
          <p>
            Tanıtım sitesi hesap açmaz ve gebelik veya anı kaydı toplamaz. Uygulama verisi yonababy API’sine gider.
            Veri sorumlusu{' '}
            <Filled value={privacyControllerName} missing="unvan doldurulacak" />
            , adresi{' '}
            <Filled value={privacyControllerAddress} missing="adres doldurulacak" />
            .
          </p>
        </section>

        <section aria-labelledby="bilgiler">
          <h2 id="bilgiler">2. İşlenen bilgiler</h2>
          <p>Uygulama, kullanılan özelliğe göre şunları işleyebilir:</p>
          <ul>
            <li>Hesap: e-posta, görünen ad, hesap durumu ve e-posta doğrulama durumu. Parola düz metin olarak saklanmaz; özeti tutulur.</li>
            <li>Misafir oturumu: e-posta olmadan açılabilir. Misafir daha sonra aynı hesapta kayıt olabilir.</li>
            <li>Oturum: yenileme belirtecinin özeti. Çıkışta ilgili oturum kapatılır.</li>
            <li>Gebelik: başlangıç tarihi, tahmini doğum tarihi, durum ve isteğe bağlı bebek adı.</li>
            <li>Anı günlüğü: başlık, metin, tarih, gebelik haftası ve günü, duygu ve kayıt türü. Bu sürümde fotoğraf yazılmaz.</li>
            <li>Forum: rumuz, konu, yanıt, beğeni, şikâyet ve takip. Konu listesinde e-posta ve gebelik haftası gösterilmez.</li>
            <li>
              İsteğe bağlı eş paylaşımı: davet edilen e-posta, davet notu, davet belirtecinin özeti ve paylaşılan gebelik kaydı.
              Davet e-postası, gönderim açıldığında gider. Gönderim kapalıysa veya başarısızsa davet kodu yalnız davet edene döner. Üretim gönderimi bu metinde açık sayılmaz.
            </li>
            <li>Bildirim: cihaz jetonu, platform, kurulum kimliği, tercih ve gelen kutu kaydı.</li>
            <li>İsteğe bağlı kişisel hatırlatma, favori içerik ve favori bebek adı hesaba bağlanır.</li>
            <li>İsteğe bağlı kullanım ölçümü açıksa ekran ve işlem adları. Ad, e-posta, gebelik tarihi ve yazılan metin bu ölçüme konmaz.</li>
          </ul>
          <p>Telefon rehberi, konum ve sağlık cihazı verisi bu sürümde toplanmaz.</p>
        </section>

        <section aria-labelledby="firebase">
          <h2 id="firebase">3. Google ve Firebase Authentication</h2>
          <p>
            Yeni e-posta ve parola hesabı, parola sıfırlama, e-posta doğrulama ve Google ile giriş Firebase
            Authentication üzerinden gider. Google penceresi Google hesabını seçtirir. API, Firebase kimlik jetonunu
            doğrular ve bunu yonababy hesabıyla ilişkilendirir. Bu jeton, API erişim belirteci değildir.
          </p>
          <p>
            Aynı e-posta ikinci bir kullanıcı açmaz ve hesapları kendiliğinden birleştirmez. Eski parola özeti Firebase’e
            içe aktarılmaz. Çıkış, yonababy yenileme oturumunu ve istemcideki Firebase oturumunu kapatır. Hesap silme
            talebi Firebase kullanıcısını silmez.
          </p>
        </section>

        <section aria-labelledby="gebelik">
          <h2 id="gebelik">4. Gebelik ve kullanıcının girdiği bilgiler</h2>
          <p>
            Gebelik tarihleri hafta ve gün hesabı, haftalık gelişim ve günlük içerik seçimi için kullanılır. Bebek adı
            profilde ve bebeğe notta kullanılabilir. Anı günlüğü düşünce, mektup ve duygu kaydı için saklanır; kayıtlar
            hesaba bağlıdır ve başka kullanıcıya açılmaz.
          </p>
          <p>
            Manevi içerik isteğe bağlıdır. Favori, seçilen içeriği hesaba bağlar. Bu bilgiler teşhis veya tedavi kararı
            üretmek için kullanılmaz.
          </p>
        </section>

        <section aria-labelledby="forum">
          <h2 id="forum">5. Forum ve topluluk</h2>
          <p>
            Konular belirteç olmadan okunabilir. Yazmak hesap ve rumuz ister. Konu, yanıt, beğeni, şikâyet ve takip
            rumuzla ilişkilidir. Rumuz başkası tarafından kullanılamaz.
          </p>
          <p>
            Hesap silme tamamlanınca forum konusu ve yanıtı silinmez. Görünen ad ve rumuz «Eski üye» yapılır, profil
            görseli temizlenir. Böylece yazı durur, önceki rumuz kalkar.
          </p>
        </section>

        <section aria-labelledby="bildirim">
          <h2 id="bildirim">6. Bildirimler</h2>
          <p>
            Anlık bildirim Firebase Cloud Messaging ile gider. Cihaz jetonu, izin verildikten sonra sunucuya yazılır.
            Bildirim iznini işletim sistemi yönetir. Uygulama içi tür anahtarları kullanıcı kapatınca kapalı kalır.
            Güvenlik ve hesap bildirimleri bu anahtarların dışında tutulur.
          </p>
          <p>
            Çıkışta cihaz jetonu pasifleşir. Bildirim kayıtları, yapılandırılmış saklama günü dolunca iş sırasında
            silinir. Varsayılan süre 90 gündür. Bu süre gebelik, anı veya hesap kaydına uygulanmaz.
          </p>
        </section>

        <section aria-labelledby="reklam">
          <h2 id="reklam">7. Reklamlar ve analiz</h2>
          <p>
            Android istemcisinde Google AdMob vardır. Reklam, Google’ın kullanıcı mesajlaşma platformu ile alınan onaya
            bağlıdır. Yaş sorulmaz. Reklam kodu kitleyi yetişkin kabul eder. Premium hesapta reklam gösterilmemesi
            kodda durur; satın alma akışının tamamlandığı bu metinde iddia edilmez.
          </p>
          <p>
            Kullanım ölçümü Firebase Analytics ile gider ve kapalı başlar. Gizlilik ekranında açılınca ekran adı, işlem
            adı ve misafir veya üye ayrımı gidebilir. Gebelik tarihi, hafta numarası, e-posta, ad ve yazılan metin
            olay parametresi değildir. Yönetim paneli, ölçüm yapılandırılmışsa GA4 özetini okur; bu özet kişisel kayıt
            döndürmez.
          </p>
          <p>Ayrı bir reklam veya analiz ağı bu uygulamada yoktur.</p>
        </section>

        <section aria-labelledby="amac">
          <h2 id="amac">8. Verilerin işlenme amaçları</h2>
          <ul>
            <li>Hesap açma, giriş, oturum ve parola sıfırlama.</li>
            <li>Gebelik haftası, günlük içerik ve anı günlüğü.</li>
            <li>Forumda rumuzlu yazışma, beğeni, şikâyet ve takip.</li>
            <li>Bildirim tercihi ve cihaz jetonu ile iletim.</li>
            <li>Hesabın kötüye kullanımına karşı oturum ve erişim kontrolü.</li>
            <li>Açık ölçüm ve reklam onayı varsa ürün kullanımı ile reklam gösterimi.</li>
            <li>Silme talebinin kaydı ve tamamlanması.</li>
          </ul>
        </section>

        <section aria-labelledby="hukuk">
          <h2 id="hukuk">9. Hukuki sebepler</h2>
          <p>
            Bu bölüm hukuk görüşü değildir. KVKK madde 5 ve madde 6 dayanağını veri sorumlusu seçmeden metin yürürlüğe
            girmez.
          </p>
          <ul>
            <li>
              Hesap, oturum ve güvenlikte sözleşme veya meşru menfaat adayı vardır. Hangisinin seçileceği
              doldurulmamıştır.
            </li>
            <li>
              Gebelik tarihi, hafta ve anı metni özel nitelikli sağlık verisi sayılabilir. Bu halde açık rıza veya
              kanundaki başka bir özel şart aranır. Uygulama ayrı bir açık rıza metni göstermez. Bu boşluk hukuk
              incelemesi ister.
            </li>
            <li>
              Kullanım ölçümü kapalı başlar ve kullanıcı açar. Reklam, Google onay akışına bağlıdır. Bu iki işlem rıza
              adayıdır. Rıza metninin KVKK şartlarını karşılayıp karşılamadığı incelenmedi.
            </li>
            <li>Bildirim izni işletim sistemindedir. Uygulama içi kapatma ayrıca durur.</li>
          </ul>
        </section>

        <section aria-labelledby="paylasim">
          <h2 id="paylasim">10. Verilerin paylaşılması</h2>
          <p>Veri, özelliğin çalışması için şu hizmetlere gidebilir:</p>
          <ul>
            <li>
              yonababy API ve PostgreSQL veritabanı. Barındıran:{' '}
              <Filled value={privacyHostingName} missing="hizmet sağlayıcı adı doldurulacak" />.
            </li>
            <li>Google Firebase Authentication: e-posta, Google kimliği ve doğrulama.</li>
            <li>Firebase Cloud Messaging: cihaz jetonu ve bildirim iletisi.</li>
            <li>Firebase Analytics ve GA4: yalnız kullanım ölçümü açıksa, kişisel metin olmadan.</li>
            <li>Google AdMob: reklam gösterimi ve reklam onayı.</li>
          </ul>
          <p>
            Forum yazısı diğer kullanıcılara rumuzla görünür. Anı ve gebelik kaydı herkese açık adresle paylaşılmaz.
            Satış için bir veri pazarı yoktur.
          </p>
          <p>
            Google hizmetleri yurt dışında işleme yapabilir. Aktarım dayanağı:{' '}
            <Filled value={privacyTransferBasis} missing="aktarım mekanizması doldurulacak" />.
          </p>
        </section>

        <section aria-labelledby="saklama">
          <h2 id="saklama">11. Saklama ve güvenlik</h2>
          <p>
            Hesap, gebelik ve anı için sabit bir silme süresi yazılmamıştır. Bildirim kaydı varsayılan olarak 90 gün
            sonra iş sırasında silinir. Parola sıfırlama ve yenileme oturumunun süresi kodda sınırlıdır; bu süreler
            politika tarihi olarak ayrıca yayımlanmamıştır.
          </p>
          <p>
            Parola ve yenileme belirteci özet olarak durur. API isteği hesabın kendi kaydını ayırır. Yönetici yetkisi
            rol ile sınırlıdır. Bu tedbirler mutlak güvenlik vaadi değildir. Disk şifrelemesi ve yurt içi saklama bu
            metinde doğrulanmış bir iddia olarak yazılmaz.
          </p>
        </section>

        <section aria-labelledby="haklar">
          <h2 id="haklar">12. Kullanıcı hakları</h2>
          <p>
            KVKK madde 11 kapsamındaki erişim, düzeltme, silme, işlemenin kısıtlanması, itiraz ve zararın giderilmesi
            hakları veri sorumlusuna başvurularak kullanılır. Başvuru adresi{' '}
            {privacyContactEmail ? (
              <a href={`mailto:${privacyContactEmail}`}>{privacyContactEmail}</a>
            ) : (
              <Gap>iletişim e-postası doldurulacak</Gap>
            )}
            . E-posta tanımlanmadan bu sayfadan başvuru gönderilmez.
          </p>
          <p>
            Uygulamada görünen ad güncellenebilir. E-posta bu sürümde değiştirilmez. Veri dışa aktarma ekranı yoktur.
          </p>
        </section>

        <section aria-labelledby="silme">
          <h2 id="silme">13. Hesabın silinmesi</h2>
          <p>
            Uygulamadaki silme, hesabı o anda yok etmez. DELETE /api/v1/me bir silme talebi açar. Aynı açık talep
            varsa yenisi açılmaz.
          </p>
          <p>
            Talep tamamlanınca açık talep kapanır. Görünen ad ve forum rumuzu «Eski üye» olur, profil görseli
            temizlenir, konu ve yanıt durur. Bu adım e-postayı, gebelik kaydını, anı metnini, oturumu, cihaz jetonunu,
            favoriyi, hatırlatmayı ve eş paylaşımını silmez. Firebase kullanıcısı da silinmez. Yasal
            olarak tutulacak kayıtların listesi{' '}
            <Gap>saklama listesi doldurulacak</Gap>.
          </p>
        </section>

        <section aria-labelledby="cocuk">
          <h2 id="cocuk">14. Çocukların gizliliği</h2>
          <p>
            yonababy, gebeliği devam eden yetişkinler içindir. Doğum tarihi veya yaş toplanmaz. Yaş kapısı yoktur.
            Reklam kodu buna rağmen kitleyi yetişkin sayar. Uygulama çocuklara yöneltilmez. Çocuklara ait bir hesap
            modeli yoktur. Bu kabulün yaş doğrulaması olmadan yeterli olup olmadığı hukuk incelemesi ister.
          </p>
        </section>

        <section aria-labelledby="degisiklik">
          <h2 id="degisiklik">15. Politika değişiklikleri</h2>
          <p>
            Güncel metin bu sayfadadır. Yürürlük tarihi{' '}
            <Filled value={privacyEffectiveDate} missing="yürürlük tarihi doldurulacak" />
            . Tarih değişmeden metin yayında sayılmaz. Değişiklik, bu sayfadaki tarihin güncellenmesiyle duyurulur.
            Ayrı bir e-posta duyurusu bu sürümde yoktur.
          </p>
        </section>

        <section aria-labelledby="iletisim">
          <h2 id="iletisim">16. İletişim</h2>
          <p>
            Gizlilik talepleri{' '}
            {privacyContactEmail ? (
              <a href={`mailto:${privacyContactEmail}`}>{privacyContactEmail}</a>
            ) : (
              <Gap>iletişim e-postası doldurulacak</Gap>
            )}{' '}
            adresine yazılır. Veri sorumlusu{' '}
            <Filled value={privacyControllerName} missing="unvan doldurulacak" />
            .
          </p>
        </section>
      </main>
      <footer className="yb-wrap yb-foot">
        <Link className="yb-brand" href="/">
          Ana sayfaya dön
        </Link>
        <p>Bu sayfa yayın taslağıdır. Hukuki inceleme tamamlanmadan kişisel veri metni olarak kullanılmaz.</p>
      </footer>
    </div>
  );
}
