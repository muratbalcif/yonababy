import { PrismaPg } from '@prisma/adapter-pg';
import { PrismaClient } from '../generated/prisma/client.js';
import { AccessService } from './access.service.js';
import { PrismaAccessStore } from './prisma-access.store.js';

export async function runBootstrap(databaseUrl: string, email: string): Promise<void> {
  const prisma = new PrismaClient({ adapter: new PrismaPg({ connectionString: databaseUrl }) });
  const service = new AccessService(new PrismaAccessStore(prisma));
  try {
    await service.bootstrapFirst(email);
    console.error('İlk super-admin atandı. E-posta yazılmadı.');
  } finally {
    await prisma.$disconnect();
  }
}
