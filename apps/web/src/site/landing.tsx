import Image from 'next/image';
import Link from 'next/link';
import { playStoreUrl, screenSlots } from '@/site/site-config';
const features = [
  { index: '01', title: 'Gebelik takibi', body: 'Gebelik haftanı ve bebeğinin gelişimini takip et.' },
  { index: '02', title: 'Günlük gelişim', body: 'Her hafta ve gün için hazırlanan içeriklerle yolculuğunu keşfet.' },
  { index: '03', title: 'Anı günlüğü', body: 'Bu özel döneme ait düşüncelerini ve değerli anlarını sakla.' },
  { index: '04', title: 'Manevi yolculuk', body: 'Günlük ayet, dua ve düşünme içerikleriyle kendine küçük bir alan aç.' },
];

function StoreLink({ label, quiet = false }: { label: string; quiet?: boolean }) {
  const className = quiet ? 'yb-button yb-button-quiet' : 'yb-button';
  if (!playStoreUrl) {
    return (
      <span className={className} aria-disabled="true">
        {label}
        <span className="yb-sr"> Mağaza bağlantısı henüz tanımlı değil.</span>
      </span>
    );
  }
  return (
    <a className={className} href={playStoreUrl}>
      {label}
    </a>
  );
}

export function LandingPage() {
  const year = new Date().getFullYear();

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
        <nav className="yb-nav" aria-label="Sayfa bölümleri">
          <a href="#ozellikler">Özellikler</a>
          <a href="#yolculuk">Yolculuğun</a>
          <Link href="/gizlilik-politikasi">Gizlilik</Link>
        </nav>
        <span className="yb-cta">
          <StoreLink label="Google Play'den indir" />
        </span>
      </header>
      <main id="icerik">
        <section className="yb-wrap yb-hero" aria-labelledby="hero-title">
          <div>
            <p className="yb-kicker">Gebelik boyunca</p>
            <h1 id="hero-title">
              Bir mucize büyüyor.
              <br />
              Her anı değerli.
            </h1>
            <p className="yb-lede">
              Bebeğinin gelişimini takip et, güzel anılarını biriktir ve bu özel yolculukta kendine zaman ayır.
            </p>
            <div className="yb-actions">
              <StoreLink label="Google Play'den indir" />
              <a className="yb-button yb-button-quiet" href="#ozellikler">
                Yonababy&apos;yi keşfet
              </a>
            </div>
          </div>
          <figure className="yb-hero-visual">
            <Image
              src="/site/hero.jpg"
              alt="Yonababy karşılama çizimi: gebeliğini tutan bir anne adayı"
              width={765}
              height={1100}
              priority
              sizes="(min-width: 900px) 460px, 100vw"
            />
          </figure>
        </section>

        <section className="yb-story" aria-labelledby="story-title">
          <div>
            <h2 id="story-title">Her hafta yeni bir hikâye.</h2>
            <p>İlk heyecandan minik hareketlere kadar, bu yolculuğun her anı sana özel.</p>
          </div>
          <Image
            src="/site/story.jpg"
            alt="Yonababy manevi çizimi: pencerede ay, tespih ve fener"
            width={833}
            height={1200}
            sizes="(min-width: 900px) 520px, 100vw"
          />
        </section>

        <section className="yb-wrap yb-block" id="ozellikler" aria-labelledby="features-title">
          <h2 id="features-title">Bu yolculukta yanında olanlar</h2>
          <div className="yb-features">
            {features.map((feature) => (
              <article className="yb-feature" key={feature.index}>
                <span>{feature.index}</span>
                <h3>{feature.title}</h3>
                <p>{feature.body}</p>
              </article>
            ))}
          </div>
        </section>

        <section className="yb-wrap yb-block" id="yolculuk" aria-labelledby="journey-title">
          <h2 id="journey-title">Senin yolculuğun, senin anların.</h2>
          <div className="yb-screens">
            {screenSlots.map((slot) => (
              <figure className="yb-phone" key={slot.id}>
                <div className="yb-phone-frame">
                  {slot.image ? (
                    <Image
                      src={slot.image}
                      alt={slot.alt}
                      width={slot.width}
                      height={slot.height}
                      sizes="(min-width: 900px) 250px, (min-width: 720px) 45vw, 100vw"
                    />
                  ) : (
                    <p className="yb-phone-empty">Ekran görüntüsü eklenecek</p>
                  )}
                </div>
                <figcaption>
                  {slot.title}
                  <span>{slot.detail}</span>
                </figcaption>
              </figure>
            ))}
          </div>
        </section>

        <section className="yb-close" aria-labelledby="close-title">
          <h2 id="close-title">Bu güzel yolculukta yalnız değilsin.</h2>
          <p>Yonababy ile her haftayı keşfet, anılarını biriktir ve yolculuğuna kendi ritminde devam et.</p>
          <div className="yb-actions">
            <StoreLink label="Google Play'den indir" />
          </div>
          {playStoreUrl ? null : <p className="yb-note">Google Play adresi henüz tanımlı değil.</p>}
        </section>
      </main>
      <footer className="yb-wrap yb-foot" id="gizlilik">
        <Link className="yb-brand" href="/">
          yonababy
        </Link>
        <p>Gebelik takibi ve isteğe bağlı manevi içerik. Sağlık hizmeti veya dinî otorite değildir.</p>
        <p>
          <Link href="/gizlilik-politikasi">Gizlilik Politikası</Link>
        </p>
        <p>{year}</p>
      </footer>
    </div>
  );
}
