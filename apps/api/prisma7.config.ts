// Generate ve migrate diff, DATABASE_URL yokken bu yer tutucuyu kullanır.
// Bu değer bir sır değildir ve API süreci tarafından okunmaz.
// Gerçek migration için DATABASE_URL zorunludur ve 127.0.0.1:55432 test veritabanını göstermelidir.
// Migration klasörü farkı için SHADOW_DATABASE_URL ayrıca verilir. Yer tutucu 5432 portu gölge veritabanı değildir.
import 'dotenv/config';
import { defineConfig } from 'prisma/config';

const databaseUrl =
  process.env.DATABASE_URL ??
  'postgresql://yonababy:yonababy@localhost:5432/yonababy?schema=public';

export default defineConfig({
  schema: 'prisma/schema.prisma',
  migrations: {
    path: 'prisma/migrations',
  },
  datasource: {
    url: databaseUrl,
    ...(process.env.SHADOW_DATABASE_URL ? { shadowDatabaseUrl: process.env.SHADOW_DATABASE_URL } : {}),
  },
});
