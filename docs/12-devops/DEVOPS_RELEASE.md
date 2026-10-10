# DevOps ve Yayın Süreci

## Ortamlar
Geliştirme, test/beta ve üretim ortamları birbirinden ayrılır. Üretim sırları kaynak kodda tutulmaz.

## Dağıtım ilkeleri
- Backend ve admin için tekrarlanabilir build/deploy süreci
- Veritabanı değişiklikleri Prisma migration ile sürümlenir.
- Migration öncesi yedekleme ve geri dönüş planı değerlendirilir.
- Mobil sürümleme ve mağaza yayın adımları kayıt altına alınır.
- Test/beta kanalı üzerinden kritik akışlar doğrulanır.

## İzleme
Kritik hata, performans, API sağlığı ve satın alma hataları izlenir. Analitik sistemine günlük metni, fotoğraf veya gereksiz hassas veri gönderilmez.

## Tanıtım sitesi
Herkese açık site `apps/web` içindedir ve admin ile aynı Next.js sürecine alınmaz. Kök `.dockerignore` `apps/api` ve `apps/admin` dizinlerini dışlamaz; tanıtım imajı `apps/web/Dockerfile.dockerignore` ile Android ve mobile kaynaklarını bağlama almaz. Yerelde `3002` portudur. Üretimde `docker-compose.web.yml` yalnız `127.0.0.1:3002` dinler. `/opt/yonababy/app/docker-compose.production.yml` ve `/opt/yonababy/deploy.sh` bu depoda yoktur; onlar değiştirilmeden API ve admin yerinde kalır.

`yonababy.com` ve `www.yonababy.com` için DNS kaydı yoktur. `admin.yonababy.com` ile `api.yonababy.com` `92.205.186.186` adresine gider ve nginx yanıtlar. Apex kaydı, sertifika ve nginx reload bu turda yapılmadı. `apps/web/nginx.conf` sertifika satırı içermez; canlı admin bloğundaki `ssl_certificate` satırları kopyalanmadan yüklenmez.

Google Play adresi `https://play.google.com/store/apps/details?id=com.yonababy.app` olarak tanıtım sayfasındaki indirme bağlantılarındadır. Gizlilik alanları boşsa sayfa doldurulacak yazar. `apps/web/.env.production` commit edilmez.

## Yayın öncesi kontrol
KVKK ve içerik incelemeleri, mağaza koşulları, satın alma doğrulaması, hesap silme, destek kanalı ve olay müdahale hazırlığı kontrol edilir.
