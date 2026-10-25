import 'dotenv/config';
import { PrismaPg } from '@prisma/adapter-pg';
import { PrismaClient } from '../generated/prisma/client.js';
import { GUIDE_VERIFIED_ON } from './guide.copy.js';
import { guideJsonFile, loadGuideJsonArticles } from './guide.json-drafts.js';
import { seedGuideJsonArticles } from './seed-guide-json.js';
import type { PrismaService } from '../prisma/prisma.service.js';

const databaseUrl = process.env.DATABASE_URL ?? '';
const address = safeAddress(databaseUrl);

if (process.env.NODE_ENV === 'production') {
  throw new Error('Production seed çalıştırılmadı.');
}

if (address !== '127.0.0.1:55432') {
  throw new Error('Gebelik rehberi seed yalnız 127.0.0.1:55432 test veritabanına yazılır.');
}

const file = guideJsonFile();
const parsed = loadGuideJsonArticles(file, GUIDE_VERIFIED_ON);
const prisma = new PrismaClient({ adapter: new PrismaPg({ connectionString: databaseUrl }) });

try {
  const report = await seedGuideJsonArticles(prisma as unknown as PrismaService, parsed.articles, parsed.errors.length);
  console.log(JSON.stringify({ ...report, parseErrors: parsed.errors }));
} finally {
  await prisma.$disconnect();
}

function safeAddress(value: string): string {
  try {
    const url = new URL(value);
    return `${url.hostname}:${url.port}`;
  } catch {
    return '';
  }
}
