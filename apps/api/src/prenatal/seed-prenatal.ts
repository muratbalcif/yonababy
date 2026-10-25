import type { PrismaService } from '../prisma/prisma.service.js';
import { PRENATAL_CATALOG } from './prenatal.catalog.js';

export async function seedPrenatal(prisma: PrismaService): Promise<{ definitions: number }> {
  if (process.env.NODE_ENV === 'production') return { definitions: 0 };
  return prisma.$transaction(async (tx) => {
    for (const item of PRENATAL_CATALOG) {
      await tx.prenatalTestDefinition.upsert({
        where: { code: item.code },
        create: item,
        update: {},
      });
    }
    return { definitions: PRENATAL_CATALOG.length };
  });
}
