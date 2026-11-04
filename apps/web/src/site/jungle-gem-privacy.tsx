'use client';

import { useEffect, useState } from 'react';
import './jungle-gem-privacy.css';

type Language = 'tr' | 'en';

export function JungleGemPrivacy({ initialLanguage = 'tr' }: { initialLanguage?: Language }) {
  const [language, setLanguage] = useState<Language>(initialLanguage);

  useEffect(() => {
    document.documentElement.lang = language;
  }, [language]);

  const turkish = language === 'tr';

  return (
    <main className="jg-privacy">
      <header className="jg-privacy__header">
        <h1>Jungle Gem – Block Puzzle</h1>
        <p>
          <strong>Gizlilik Politikası / Privacy Policy</strong>
        </p>
        <p>Son güncelleme / Last updated: 4 Kasım / November 2026</p>
      </header>

      <nav className="jg-privacy__lang" aria-label="Language / Dil">
        <button type="button" aria-pressed={turkish} onClick={() => setLanguage('tr')}>
          Türkçe
        </button>
        <button type="button" aria-pressed={!turkish} onClick={() => setLanguage('en')}>
          English
        </button>
      </nav>

      <section className="jg-privacy__policy" lang="tr" hidden={!turkish}>
        <h2>1. Giriş</h2>
        <p>
          Jungle Gem – Block Puzzle (“Uygulama”), eğlenceli bir blok bulmaca deneyimi sunar. Gizliliğinize önem
          veriyoruz. Bu politika, uygulama kullanılırken hangi bilgilerin işlenebileceğini ve haklarınızı açıklar.
        </p>
        <h2>2. İşlenebilen Bilgiler</h2>
        <p>Temel oyun deneyimi için hesap oluşturulması gerekmez. Şu bilgiler işlenebilir:</p>
        <ul>
          <li>Skorlar, tamamlanan bölümler, yıldızlar ve oyun istatistikleri</li>
          <li>Tema, dil, ses ve diğer oyun tercihleri</li>
          <li>Günlük bulmaca ilerlemesi</li>
          <li>Reklam gösterimi ve etkileşim bilgileri</li>
          <li>
            Kullanılan üçüncü taraf hizmetlere bağlı olarak cihaz bilgileri, reklam tanımlayıcıları ve performans
            verileri
          </li>
        </ul>
        <p>Oyun ilerlemesi ve tercihler cihazda yerel olarak saklanabilir.</p>
        <h2>3. Kullanım Amaçları</h2>
        <p>
          Bilgiler; oyun ilerlemesini kaydetmek, oyun özelliklerini çalıştırmak, performansı iyileştirmek, hataları
          tespit etmek, reklam göstermek ve ölçmek, günlük bulmaca ve isteğe bağlı hatırlatmaları sağlamak için
          kullanılabilir.
        </p>
        <h2>4. Reklam Hizmetleri</h2>
        <p>
          Uygulama Google AdMob üzerinden reklam gösterebilir. Google ve reklam iş ortakları reklam sunumu, ölçümü,
          sahteciliğin önlenmesi ve izin verilen durumlarda kişiselleştirme için cihaz tanımlayıcılarını ve diğer
          verileri işleyebilir. Ayrıntılar:{' '}
          <a href="https://policies.google.com/privacy" rel="noopener noreferrer" target="_blank">
            Google Gizlilik Politikası
          </a>{' '}
          ve{' '}
          <a href="https://support.google.com/admob/answer/6128543" rel="noopener noreferrer" target="_blank">
            AdMob Gizlilik Bilgileri
          </a>
          .
        </p>
        <h2>5. Bildirimler</h2>
        <p>
          Tercih ve cihaz izinlerine bağlı olarak günlük hatırlatma veya bulmaca bildirimleri gönderilebilir.
          Bildirimleri cihaz ayarlarından kapatabilirsiniz.
        </p>
        <h2>6. Veri Saklama ve Güvenlik</h2>
        <p>
          Yerel oyun verileri uygulamanın işlevlerini sağlamak amacıyla tutulur. Üçüncü taraf hizmetlerin işlediği
          veriler kendi saklama ve güvenlik politikalarına tabi olabilir. Makul güvenlik önlemleri uygulanması
          hedeflenir.
        </p>
        <h2>7. Çocukların Gizliliği</h2>
        <p>
          Çocukların gizliliğine önem veriyoruz. Uygulama çocuklara sunuluyorsa ilgili çocuk gizliliği mevzuatı ve
          Google Play politikaları uygulanmalıdır.
        </p>
        <h2>8. Haklarınız</h2>
        <p>
          Geçerli mevzuata göre kişisel verilere erişme, düzeltme, silme veya belirli işlemlere itiraz etme
          haklarınız olabilir. Yerel verilerin bir kısmı uygulama verileri temizlenerek veya uygulama kaldırılarak
          silinebilir; bu işlem üçüncü tarafların daha önce topladığı verileri otomatik silmez.
        </p>
        <h2>9. Değişiklikler</h2>
        <p>
          Uygulama veya yasal gereklilikler değişirse bu politika güncellenebilir. Güncel metin bu sayfada
          yayımlanır.
        </p>
        <h2>10. İletişim</h2>
        <p>
          <strong>Geliştirici:</strong> MZG Labs
          <br />
          <strong>E-posta:</strong> muratbalci269@gmail.com
        </p>
      </section>

      <section className="jg-privacy__policy" lang="en" hidden={turkish}>
        <h2>1. Introduction</h2>
        <p>
          Jungle Gem – Block Puzzle (the “App”) provides an entertaining block puzzle experience. We value your
          privacy. This policy explains what information may be processed when you use the App and what rights you
          may have.
        </p>
        <h2>2. Information We May Process</h2>
        <p>An account is not required for core gameplay. Information that may be processed includes:</p>
        <ul>
          <li>Scores, completed levels, earned stars and gameplay statistics</li>
          <li>Theme, language, audio and other game preferences</li>
          <li>Daily challenge progress</li>
          <li>Advertising impressions and interactions</li>
          <li>Device information, advertising identifiers and performance data, depending on third-party services used</li>
        </ul>
        <p>Game progress and preferences may be stored locally on your device.</p>
        <h2>3. How Information Is Used</h2>
        <p>
          Information may be used to save progress, provide gameplay functionality, improve performance, diagnose
          errors, display and measure ads, and provide daily challenges and optional reminders.
        </p>
        <h2>4. Advertising</h2>
        <p>
          The App may display ads through Google AdMob. Google and advertising partners may process device
          identifiers and other information for ad delivery, measurement, fraud prevention and, where permitted,
          personalization. See the{' '}
          <a href="https://policies.google.com/privacy" rel="noopener noreferrer" target="_blank">
            Google Privacy Policy
          </a>{' '}
          and{' '}
          <a href="https://support.google.com/admob/answer/6128543" rel="noopener noreferrer" target="_blank">
            AdMob Privacy Information
          </a>
          .
        </p>
        <h2>5. Notifications</h2>
        <p>
          The App may send daily reminders or puzzle notifications depending on user preferences and device
          permissions. Notifications can be disabled in device settings.
        </p>
        <h2>6. Data Storage and Security</h2>
        <p>
          Locally stored gameplay information supports App functionality. Data processed by third-party services may
          be subject to their own retention and security policies. Reasonable security measures are intended to
          protect information.
        </p>
        <h2>7. Children&apos;s Privacy</h2>
        <p>
          We recognize the importance of children&apos;s privacy. If the App is offered to children, applicable
          children&apos;s privacy laws and Google Play policies must be followed.
        </p>
        <h2>8. Your Rights</h2>
        <p>
          Depending on applicable law, you may have rights to access, correct, delete or object to certain processing
          of personal information. Some locally stored data may be deleted by clearing App data or uninstalling the
          App; this does not automatically delete data previously collected by third parties.
        </p>
        <h2>9. Changes</h2>
        <p>
          This policy may be updated to reflect changes to the App or legal requirements. The current version will be
          published on this page.
        </p>
        <h2>10. Contact</h2>
        <p>
          <strong>Developer:</strong> MZG Labs
          <br />
          <strong>Email:</strong> muratbalci269@gmail.com
        </p>
      </section>

      <footer className="jg-privacy__footer">Jungle Gem – Block Puzzle © 2026</footer>
    </main>
  );
}
