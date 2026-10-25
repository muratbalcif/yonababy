import type { Metadata } from 'next';

export const metadata: Metadata = {
  title: '2048: Sayı Bulmaca Oyunu — Gizlilik Politikası',
  description: '2048 oyununun kişisel veriler, global sıralama ve reklamlar hakkındaki gizlilik politikası.',
  robots: { index: false, follow: false },
};

const sections = [
  { title: '1. Genel Bilgilendirme', body: '2048: Sayı Bulmaca Oyunu, kullanıcı gizliliğine önem verir. Bu politika, uygulamanın kullanımı sırasında işlenebilen bilgileri, işleme amaçlarını ve kullanıcı haklarını açıklar. Kişisel verilerin işlenmesinde 6698 sayılı Kişisel Verilerin Korunması Kanunu (KVKK) ve uygulanabilir diğer mevzuat dikkate alınır.' },
  { title: '2. İşlenen Bilgiler', body: 'Oyun puanları, en yüksek skor, oynanan oyun sayısı, hamleler, oyun modları, başarımlar ve ilerleme bilgileri işlenebilir. Global sıralama için oyuncuya atanan benzersiz kimlik, takma ad, puan, sıralama ve skor doğrulaması için oturum ve hamle kayıtları kullanılabilir. Global sıralamadaki takma ad ve puan diğer oyuncular tarafından görülebilir.' },
  { title: '3. Kullanım Amaçları', body: 'Bilgiler oyun ilerlemesini saklamak, istatistikleri göstermek, global liderlik tablosunu oluşturmak, skorları doğrulamak, hileli işlemleri önlemek, ödüllü reklam işlevlerini sunmak, teknik sorunları çözmek ve güvenliği geliştirmek amacıyla işlenebilir.' },
  { title: '4. Saklama', body: 'Oyun ilerlemesi ve bazı istatistikler cihazda yerel olarak saklanabilir. Global sıralama verileri Cloudflare altyapısında işlenebilir. Veriler, işleme amacı ve uygulanabilir yasal yükümlülükler için gerekli süre boyunca tutulur; şartları oluştuğunda silinir, yok edilir veya anonimleştirilir.' },
  { title: '5. Reklamlar ve Üçüncü Taraf Hizmetler', body: 'Reklamların etkin olduğu sürümlerde Google AdMob üzerinden isteğe bağlı ödüllü reklamlar sunulabilir. Google ve iş ortakları reklam sunumu, ölçüm ve kötüye kullanımı önleme amaçlarıyla cihaz tanımlayıcıları, IP adresi, teknik veriler ve reklam etkileşimlerini işleyebilir. Reklam ödülleri ilgili reklam sağlayıcısının doğrulama mekanizmalarıyla kontrol edilebilir. Global sıralama altyapısında Cloudflare kullanılmaktadır.' },
  { title: '6. Çocukların Gizliliği', body: 'Uygulama bir sayı bulmaca oyunudur. Çocuklara yönelik veri işleme ve reklam gösteriminde uygulanabilir mevzuat ve uygulama mağazalarının ilgili kuralları dikkate alınır. Hukuki şartlar bulunmadan çocuklara ait kişisel veri işlendiğinin tespit edilmesi durumunda gerekli silme işlemleri yapılır.' },
  { title: '7. Güvenlik', body: 'Bilgileri korumak amacıyla güvenli bağlantılar, sunucu tarafında skor doğrulaması ve yetkisiz erişimi önlemeye yönelik uygun teknik ve idari tedbirler uygulanır. İnternet üzerinden veri aktarımının tamamen risksiz olduğu garanti edilemez.' },
  { title: '8. KVKK Kapsamındaki Haklar', body: 'KVKK madde 11 kapsamında, uygulanabilir olduğu ölçüde kişisel verilerinizin işlenip işlenmediğini öğrenme, bilgi talep etme, işlenme amacını ve aktarılan üçüncü kişileri öğrenme, eksik veya yanlış verilerin düzeltilmesini isteme, yasal şartlarda silme veya yok edilmesini isteme ve kanunda belirtilen diğer hakları kullanabilirsiniz. Taleplerinizi aşağıdaki e-posta adresine gönderebilirsiniz.' },
  { title: '9. Uluslararası Aktarım', body: 'Kullanılan altyapı ve hizmet sağlayıcılarının sistemleri farklı ülkelerde bulunabilir. Kişisel verilerin yurt dışına aktarılmasında KVKK ve uygulanabilir diğer mevzuatın gerektirdiği şartlar dikkate alınır.' },
  { title: '10. Değişiklikler', body: 'Bu politika uygulama özellikleri, hizmet sağlayıcılar veya yasal gereklilikler değiştiğinde güncellenebilir. Güncel metin bu sayfada yayımlanır.' },
];

export default function Game2048PrivacyPage() {
  return (
    <main style={{ minHeight: '100vh', background: '#f8f7f4', color: '#24303b', padding: '48px 20px', fontFamily: 'system-ui, sans-serif' }}>
      <article style={{ maxWidth: 780, margin: '0 auto', background: '#fff', borderRadius: 24, padding: 'clamp(24px, 5vw, 56px)', boxShadow: '0 10px 45px rgba(20,30,40,.06)' }}>
        <p style={{ color: '#0f766e', fontWeight: 700, letterSpacing: 1, fontSize: 13 }}>2048 · GİZLİLİK</p>
        <h1 style={{ fontSize: 'clamp(30px, 5vw, 44px)', lineHeight: 1.15, margin: '12px 0' }}>Gizlilik Politikası</h1>
        <p style={{ color: '#65717d', lineHeight: 1.8 }}>2048: Sayı Bulmaca Oyunu<br />Son güncelleme: 15 Ekim 2026</p>
        <hr style={{ border: 0, borderTop: '1px solid #e5e7eb', margin: '30px 0' }} />
        {sections.map(section => (
          <section key={section.title} style={{ marginBottom: 28 }}>
            <h2 style={{ fontSize: 21, marginBottom: 10 }}>{section.title}</h2>
            <p style={{ lineHeight: 1.85, color: '#475569', margin: 0 }}>{section.body}</p>
          </section>
        ))}
        <section style={{ marginBottom: 28 }}>
          <h2 style={{ fontSize: 21 }}>11. Hizmet Sağlayıcıların Politikaları</h2>
          <p style={{ lineHeight: 1.9 }}><a href="https://policies.google.com/privacy" rel="noopener noreferrer" target="_blank">Google Gizlilik Politikası</a><br /><a href="https://www.cloudflare.com/privacypolicy/" rel="noopener noreferrer" target="_blank">Cloudflare Gizlilik Politikası</a></p>
        </section>
        <section>
          <h2 style={{ fontSize: 21 }}>12. İletişim ve Veri Silme Talepleri</h2>
          <p style={{ lineHeight: 1.85, color: '#475569' }}>Veri sorumlusu: BALANCETECH Bilişim Danışmanlık Ltd. Şti.<br />E-posta: <a href="mailto:muratbalci269@gmail.com">muratbalci269@gmail.com</a></p>
        </section>
      </article>
    </main>
  );
}
