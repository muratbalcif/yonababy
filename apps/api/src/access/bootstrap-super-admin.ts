import 'dotenv/config';
import { PrismaPg } from '@prisma/adapter-pg';
import { PrismaClient } from '../generated/prisma/client.js';
import { AccessService } from './access.service.js';
import { PrismaAccessStore } from './prisma-access.store.js';

const email = process.env.SUPER_ADMIN_EMAIL?.trim() ?? '';
const confirmed = process.env.ACCESS_BOOTSTRAP === 'confirm';
const databaseUrl = process.env.DATABASE_URL ?? '';
const blocked = databaseUrl.includes(':5432/');

if (!confirmed || !email || !databaseUrl.startsWith('postgresql://') || blocked) {
  console.error('İlk super-admin ACCESS_BOOTSTRAP=confirm, SUPER_ADMIN_EMAIL ve açık DATABASE_URL ister. Yerel 5432 kapısı kullanılmaz.');
  process.exit(1);
}

const prisma = new PrismaClient({ adapter: new PrismaPg({ connectionString: databaseUrl }) });
const service = new AccessService(new PrismaAccessStore(prisma));

try {
  await service.bootstrapFirst(email);
  console.error('İlk super-admin atandı. E-posta yazılmadı.');
} finally {
  await prisma.$disconnect();
}
