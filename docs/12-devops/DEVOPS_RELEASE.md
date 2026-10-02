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

## Yayın öncesi kontrol
KVKK ve içerik incelemeleri, mağaza koşulları, satın alma doğrulaması, hesap silme, destek kanalı ve olay müdahale hazırlığı kontrol edilir.
