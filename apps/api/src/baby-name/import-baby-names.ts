import 'dotenv/config';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { PrismaPg } from '@prisma/adapter-pg';
import {
  babyNameTraits,
  mapBabyNameTrait,
  normalizeBabyName,
  type BabyNameGender,
} from '@yonababy/shared';
import { PrismaClient } from '../generated/prisma/client.js';

type SourceRow = {
  name?: string;
  gender?: string;
  wikidataId?: string;
  traits?: string[];
  reviewed?: boolean;
};

const genders = new Set<BabyNameGender>(['female', 'male', 'unisex', 'unknown']);

const databaseUrl = process.env.DATABASE_URL ?? '';
if (!databaseUrl.includes('127.0.0.1:55432')) {
  console.error('İsim aktarımı yalnız 127.0.0.1:55432 test veritabanına yazılır.');
  process.exit(1);
}

const report = {
  imported: 0,
  duplicates: 0,
  missingMeanings: 0,
  missingOrigins: 0,
  invalid: 0,
  traits: babyNameTraits.length,
};

const rows = loadRows();
const prisma = new PrismaClient({ adapter: new PrismaPg({ connectionString: databaseUrl }) });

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
  const clean = accept(row);
  if (!clean) {
    report.invalid += 1;
    continue;
  }
  const existing = await prisma.babyName.findUnique({ where: { normalizedName: clean.normalized } });
  if (existing && !row.reviewed) {
    report.duplicates += 1;
    continue;
  }
  const saved = existing
    ? await prisma.babyName.update({
        where: { id: existing.id },
        data: { isActive: row.reviewed === true },
      })
    : await prisma.babyName.create({
        data: {
          name: clean.name,
          normalizedName: clean.normalized,
          gender: clean.gender,
          origin: null,
          meaning: null,
          isActive: row.reviewed === true,
        },
      });
  if (!existing) {
    report.imported += 1;
    report.missingMeanings += 1;
    report.missingOrigins += 1;
  }
  const sourceUrl = `https://www.wikidata.org/wiki/${clean.wikidataId}`;
  const knownSource = await prisma.babyNameSource.findFirst({ where: { babyNameId: saved.id, sourceUrl } });
  if (!knownSource) {
    await prisma.babyNameSource.create({
      data: {
        babyNameId: saved.id,
        sourceName: 'Wikidata',
        sourceUrl,
        sourceNameId: clean.wikidataId,
        sourceMeaning: null,
        sourceOrigin: null,
        sourceGender: clean.gender,
      },
    });
  }
  const keys = [...new Set((row.traits ?? []).map((trait) => mapBabyNameTrait(trait)).filter((key): key is NonNullable<typeof key> => key != null))];
  if (keys.length > 0) {
    const editorial = await prisma.babyNameSource.findFirst({ where: { babyNameId: saved.id, sourceName: 'yonababy-editorial' } });
    if (!editorial) {
      await prisma.babyNameSource.create({
        data: {
          babyNameId: saved.id,
          sourceName: 'yonababy-editorial',
          sourceUrl: null,
          sourceMeaning: null,
          sourceOrigin: null,
          sourceGender: null,
        },
      });
    }
  }
  for (const key of keys) {
    const traitId = traitIds.get(key);
    if (!traitId) continue;
    await prisma.babyNameTraitLink.upsert({
      where: { babyNameId_traitId: { babyNameId: saved.id, traitId } },
      create: { babyNameId: saved.id, traitId },
      update: {},
    });
  }
}

console.log(`Baby names imported: ${report.imported}`);
console.log(`Duplicates skipped: ${report.duplicates}`);
console.log(`Missing meanings: ${report.missingMeanings}`);
console.log(`Missing origins: ${report.missingOrigins}`);
console.log(`Invalid records: ${report.invalid}`);
console.log(`Traits created: ${report.traits}`);
await prisma.$disconnect();

function loadRows(): SourceRow[] {
  const directory = resolve(process.cwd(), 'data/baby-names');
  const wikidata = JSON.parse(readFileSync(resolve(directory, 'wikidata.json'), 'utf8')) as SourceRow[];
  const reviewed = JSON.parse(readFileSync(resolve(directory, 'reviewed.json'), 'utf8')) as SourceRow[];
  return [...wikidata, ...reviewed];
}

function accept(row: SourceRow): { name: string; normalized: string; gender: BabyNameGender; wikidataId: string } | null {
  const name = row.name?.normalize('NFC').trim().replace(/\s+/g, ' ') ?? '';
  const wikidataId = row.wikidataId?.trim() ?? '';
  if (!/^Q\d+$/.test(wikidataId) || !/^[\p{L}][\p{L}'’.\- ]{1,39}$/u.test(name)) {
    return null;
  }
  if (name.includes('(') || name.toLocaleLowerCase('tr').includes('anlam ayrımı')) {
    return null;
  }
  const gender = row.gender ?? '';
  if (!genders.has(gender as BabyNameGender)) {
    return null;
  }
  return { name, normalized: normalizeBabyName(name), gender: gender as BabyNameGender, wikidataId };
}
