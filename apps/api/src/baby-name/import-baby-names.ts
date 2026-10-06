import 'dotenv/config';
import { PrismaPg } from '@prisma/adapter-pg';
import { babyNameTraits, mapBabyNameTrait, normalizeBabyName, type BabyNameGender } from '@yonababy/shared';
import { PrismaClient } from '../generated/prisma/client.js';

type SourceRow = { name: string; slug: string; gender: BabyNameGender; origin: string | null };
const SOURCE_NAME = 'İsim Analizi';
const BASE_URL = 'https://www.isimanalizi.com.tr';
const INDEX_URL = `${BASE_URL}/bebek-ismi-bulucu`;
const databaseUrl = process.env.DATABASE_URL ?? '';

if (!databaseUrl.includes('127.0.0.1:55432')) {
  console.error('İsim aktarımı yalnız 127.0.0.1:55432 test veritabanına yazılır.');
  process.exit(1);
}
if (process.env.BABY_NAME_IMPORT_ALLOW_NETWORK !== 'true') {
  console.error('Network import kapalı. BABY_NAME_IMPORT_ALLOW_NETWORK=true ile çalıştır.');
  process.exit(1);
}

const delayMs = Math.max(150, Number(process.env.BABY_NAME_IMPORT_DELAY_MS ?? 250));
const maxNames = Math.max(1, Number(process.env.BABY_NAME_IMPORT_MAX ?? 1000));
const report = { discovered: 0, imported: 0, updated: 0, invalid: 0, failed: 0, missingMeanings: 0, missingOrigins: 0, traitLinks: 0 };
const prisma = new PrismaClient({ adapter: new PrismaPg({ connectionString: databaseUrl }) });

try {
  for (const trait of babyNameTraits) {
    await prisma.babyNameTrait.upsert({ where: { key: trait.key }, create: { key: trait.key, name: trait.name }, update: { name: trait.name } });
  }
  const traitIds = new Map((await prisma.babyNameTrait.findMany()).map((t) => [t.key, t.id]));
  const rows = (await discoverNames()).slice(0, maxNames);
  report.discovered = rows.length;

  for (let i = 0; i < rows.length; i += 1) {
    const row = rows[i]!;
    try {
      const detail = await fetchDetail(row);
      if (!detail.meaning) report.missingMeanings += 1;
      if (!detail.origin) report.missingOrigins += 1;

      const existing = await prisma.babyName.findUnique({ where: { normalizedName: normalizeBabyName(row.name) } });
      const saved = existing
        ? await prisma.babyName.update({ where: { id: existing.id }, data: { name: row.name, gender: row.gender, origin: detail.origin, meaning: detail.meaning, description: detail.description, isActive: true } })
        : await prisma.babyName.create({ data: { name: row.name, normalizedName: normalizeBabyName(row.name), gender: row.gender, origin: detail.origin, meaning: detail.meaning, description: detail.description, isActive: true } });

      if (existing) report.updated += 1; else report.imported += 1;

      const sourceUrl = `${BASE_URL}/isim/${row.slug}`;
      const source = await prisma.babyNameSource.findFirst({ where: { babyNameId: saved.id, sourceName: SOURCE_NAME, sourceNameId: row.slug } });
      if (source) {
        await prisma.babyNameSource.update({ where: { id: source.id }, data: { sourceUrl, sourceMeaning: detail.meaning, sourceOrigin: detail.origin, sourceGender: row.gender } });
      } else {
        await prisma.babyNameSource.create({ data: { babyNameId: saved.id, sourceName: SOURCE_NAME, sourceUrl, sourceNameId: row.slug, sourceMeaning: detail.meaning, sourceOrigin: detail.origin, sourceGender: row.gender } });
      }

      for (const rawTrait of detail.traits) {
        const key = mapBabyNameTrait(rawTrait);
        const traitId = key ? traitIds.get(key) : undefined;
        if (!traitId) continue;
        await prisma.babyNameTraitLink.upsert({
          where: { babyNameId_traitId: { babyNameId: saved.id, traitId } },
          create: { babyNameId: saved.id, traitId },
          update: {},
        });
        report.traitLinks += 1;
      }

      if ((i + 1) % 25 === 0) console.log(`İsim import: ${i + 1}/${rows.length}`);
    } catch (error) {
      report.failed += 1;
      console.error(`Detay alınamadı: ${row.name}`, error instanceof Error ? error.message : error);
    }
    await sleep(delayMs);
  }

  console.log(`Source: ${SOURCE_NAME}`);
  console.log(`Discovered: ${report.discovered}`);
  console.log(`Imported: ${report.imported}`);
  console.log(`Updated: ${report.updated}`);
  console.log(`Invalid: ${report.invalid}`);
  console.log(`Failed: ${report.failed}`);
  console.log(`Missing meanings: ${report.missingMeanings}`);
  console.log(`Missing origins: ${report.missingOrigins}`);
  console.log(`Trait links: ${report.traitLinks}`);
} finally {
  await prisma.$disconnect();
}

async function discoverNames(): Promise<SourceRow[]> {
  const html = await fetchText(INDEX_URL);
  const rows: SourceRow[] = [];
  const seen = new Set<string>();
  const pattern = /<a\\b[^>]*href=["']\\/isim\\/([^"'?#]+)["'][^>]*>([\\s\\S]*?)<\\/a>/gi;

  for (const match of html.matchAll(pattern)) {
    const slug = decodeURIComponent(match[1] ?? '').trim();
    if (!slug || seen.has(slug)) continue;
    const label = stripHtml(match[2] ?? '');
    const name = label.replace(/[♀♂⚥]/gu, '').replace(/(?:·|•)\\s*\\d+\\b/gu, '').trim();
    if (!name || !/^[\\p{L}][\\p{L}'’.- ]{1,39}$/u.test(name)) { report.invalid += 1; continue; }
    const gender = label.includes('♀') ? 'female' : label.includes('♂') ? 'male' : label.includes('⚥') ? 'unisex' : null;
    if (!gender) { report.invalid += 1; continue; }
    seen.add(slug);
    rows.push({ name, slug, gender, origin: /\\b(Türkçe|Arapça|Farsça|İbranice|Yunanca|Latince)\\b/iu.exec(label)?.[1] ?? null });
  }
  return rows;
}

async function fetchDetail(row: SourceRow) {
  const html = await fetchText(`${BASE_URL}/isim/${encodeURIComponent(row.slug)}`);
  const text = stripHtml(html);
  const meaning = extractFaq(text, 'ne anlama gelir') ?? extractMetaDescription(html);
  const origin = extractFaq(text, 'nereden geliyor') ?? row.origin;
  const personality = extractFaq(text, 'nasıl insanlardır');
  return { meaning, origin, description: personality ?? meaning, traits: inferTraits([meaning, personality].filter(Boolean).join(' ')) };
}

function inferTraits(value: string): string[] {
  const text = value.toLocaleLowerCase('tr');
  const aliases: Record<string, string[]> = {
    strong: ['güçlü','kuvvetli','dayanıklı','kararlı','otoriter'],
    adventurous: ['maceracı','keşif','meraklı','yenilikçi','serüven'],
    peaceful: ['huzurlu','sakin','dingin','uyumlu','barışçıl'],
    bright: ['aydınlık','ışık','ışıltılı','neşeli','pozitif','parlak'],
    free: ['özgür','bağımsız'],
    loving: ['sevgi','şefkat','merhamet','koruyucu'],
    leader: ['lider','öncü','yönetici','asil'],
    mysterious: ['gizemli','sezgisel','mistik'],
    elegant: ['zarif','naif','estetik'],
    brave: ['cesur','yiğit','korkusuz','gözüpek'],
    wise: ['bilge','zeki','akıllı','bilgelik'],
    creative: ['yaratıcı','sanatsal','hayal gücü'],
    nature: ['doğa','çiçek','deniz','orman','toprak','su'],
    spiritual: ['manevi','ruhani','inanç'],
  };
  return Object.entries(aliases).filter(([, terms]) => terms.some((term) => text.includes(term))).map(([key]) => key);
}

function extractFaq(text: string, phrase: string): string | null {
  const normalized = text.replace(/\\s+/g, ' ').trim();
  const lower = normalized.toLocaleLowerCase('tr');
  const marker = lower.indexOf(phrase.toLocaleLowerCase('tr'));
  if (marker < 0) return null;
  const questionStart = normalized.lastIndexOf('?', marker);
  const answerStart = questionStart >= 0 ? questionStart + 1 : marker + phrase.length;
  const tail = normalized.slice(answerStart).trim();
  const stops = [' ismi ne anlama gelir?',' ismi nereden geliyor?',' ismi ne zaman yaygınlaştı?',' ismini taşıyanlar nasıl insanlardır?',' ismi caiz mi?',' renk',' benzer isimler',' bebek isimleri',' sık sorulan sorular'];
  const lowerTail = tail.toLocaleLowerCase('tr');
  const end = stops.reduce((best, stop) => { const at = lowerTail.indexOf(stop.toLocaleLowerCase('tr')); return at > 20 && at < best ? at : best; }, tail.length);
  const answer = tail.slice(0, end).trim();
  return answer.length >= 2 && answer.length <= 600 ? answer : null;
}

function extractMetaDescription(html: string): string | null {
  const match = /<meta\\b[^>]*name=["']description["'][^>]*content=["']([^"']+)["'][^>]*>/i.exec(html) ??
    /<meta\\b[^>]*content=["']([^"']+)["'][^>]*name=["']description["'][^>]*>/i.exec(html);
  return match?.[1] ? decodeEntities(match[1]).trim() : null;
}

function stripHtml(value: string): string {
  return decodeEntities(value.replace(/<script[\\s\\S]*?<\\/script>/gi,' ').replace(/<style[\\s\\S]*?<\\/style>/gi,' ').replace(/<[^>]+>/g,' ').replace(/\\s+/g,' ').trim());
}

function decodeEntities(value: string): string {
  return value.replace(/&amp;/g,'&').replace(/&quot;/g,'"').replace(/&#39;|&apos;/g,"'").replace(/&lt;/g,'<').replace(/&gt;/g,'>').replace(/&#x27;/gi,"'").replace(/&#x2F;/gi,'/');
}

async function fetchText(url: string): Promise<string> {
  const response = await fetch(url, { headers: { accept: 'text/html,application/xhtml+xml', 'user-agent': 'YonababyNameImporter/1.0 (+https://github.com/muratbalcif/yonababy)' } });
  if (!response.ok) throw new Error(`HTTP ${response.status} for ${url}`);
  return response.text();
}

function sleep(ms: number) { return new Promise<void>((resolve) => setTimeout(resolve, ms)); }
