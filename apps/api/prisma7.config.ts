// Generate ve migrate diff, DATABASE_URL yokken bu yer tutucuyu kullanır.
// Bu değer bir sır değildir ve API süreci tarafından okunmaz.
// Gerçek migration için DATABASE_URL zorunludur.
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
  },
});
