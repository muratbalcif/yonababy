import 'dotenv/config';
import { PrismaPg } from '@prisma/adapter-pg';
import { babyNameTraits, normalizeBabyName, type BabyNameGender } from '@yonababy/shared';
import { PrismaClient } from '../generated/prisma/client.js';
import { babyNameCatalog } from './baby-name-catalog.js';
import { BABY_NAME_SEED_SOURCE } from './reviewed-meaning.js';

type SeedRow = {
  name: string;
  gender: BabyNameGender;
  meaning: string | null;
  traits: string[];
};

const rows: SeedRow[] = babyNameCatalog.map((row) => ({
  name: row.name,
  gender: row.gender,
  meaning: row.meaning,
  traits: row.traits,
}));

const databaseUrl = process.env.DATABASE_URL ?? '';
const seedAllowed = process.env.BABY_NAME_SEED_ALLOW === 'true';
const seedEnvironment = process.env.BABY_NAME_SEED_ENV ?? 'local';

if (!seedAllowed) {
  throw new Error('BABY_NAME_SEED_ALLOW=true olmadan seed çalıştırılamaz.');
}

if (seedEnvironment === 'local' && !databaseUrl.includes('127.0.0.1:55432')) {
  throw new Error(
    'Local seed yalnız 127.0.0.1:55432 test veritabanına yazılabilir. Production için BABY_NAME_SEED_ENV=production kullan.',
  );
}

if (seedEnvironment !== 'local' && seedEnvironment !== 'production') {
  throw new Error('BABY_NAME_SEED_ENV yalnız local veya production olabilir.');
}

const prisma = new PrismaClient({
  adapter: new PrismaPg({ connectionString: databaseUrl }),
});

try {
  for (const trait of babyNameTraits) {
    await prisma.babyNameTrait.upsert({
      where: { key: trait.key },
      create: { key: trait.key, name: trait.name },
      update: { name: trait.name },
    });
  }

  const traitIds = new Map(
    (await prisma.babyNameTrait.findMany()).map((trait) => [trait.key, trait.id]),
  );

  for (const row of rows) {
    const saved = await prisma.babyName.upsert({
      where: { normalizedName: normalizeBabyName(row.name) },
      create: {
        name: row.name,
        normalizedName: normalizeBabyName(row.name),
        gender: row.gender,
        meaning: row.meaning,
        description: row.meaning,
        isActive: true,
      },
      update: {
        name: row.name,
        gender: row.gender,
        meaning: row.meaning,
        description: row.meaning,
        isActive: true,
      },
    });

    const sourceName = BABY_NAME_SEED_SOURCE;
    const sourceNameId = normalizeBabyName(row.name);

    const existingSource = await prisma.babyNameSource.findFirst({
      where: {
        babyNameId: saved.id,
        sourceName,
        sourceNameId,
      },
    });

    if (existingSource) {
      await prisma.babyNameSource.update({
        where: { id: existingSource.id },
        data: {
          sourceMeaning: row.meaning,
          sourceGender: row.gender,
        },
      });
    } else {
      await prisma.babyNameSource.create({
        data: {
          babyNameId: saved.id,
          sourceName,
          sourceNameId,
          sourceMeaning: row.meaning,
          sourceGender: row.gender,
        },
      });
    }

    await prisma.babyNameTraitLink.deleteMany({
      where: { babyNameId: saved.id },
    });

    for (const key of row.traits) {
      const traitId = traitIds.get(key);
      if (!traitId) {
        throw new Error(`Bilinmeyen trait: ${key}`);
      }

      await prisma.babyNameTraitLink.upsert({
        where: {
          babyNameId_traitId: {
            babyNameId: saved.id,
            traitId,
          },
        },
        create: {
          babyNameId: saved.id,
          traitId,
        },
        update: {},
      });
    }
  }

  console.log(`NUR baby-name seed tamamlandı: ${rows.length} isim.`);
} finally {
  await prisma.$disconnect();
}

