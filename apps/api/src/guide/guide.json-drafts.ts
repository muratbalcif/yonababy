import { existsSync, readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { isPlainText } from '@yonababy/shared';
import { readingMinutes } from './guide.copy.js';

const slugPattern = /^[a-z0-9-]{2,80}$/;

export type GuideJsonArticle = {
  slug: string;
  categorySlug: string;
  titleTr: string;
  summaryTr: string;
  bodyTr: string;
  minPregnancyDay: number;
  maxPregnancyDay: number;
  readingMinutes: number;
  sortOrder: number;
  sourceTitle: string;
  publisher: string;
  sourceUrl: string;
  publicationYear: number;
  publicationNumber: string;
  sourcePageStart: number;
  sourcePageEnd: number;
  verifiedAt: string;
};

type RawArticle = {
  slug?: unknown;
  locale?: unknown;
  category?: unknown;
  title?: unknown;
  summary?: unknown;
  bodyMarkdown?: unknown;
  minPregnancyDay?: unknown;
  maxPregnancyDay?: unknown;
  status?: unknown;
  source?: {
    title?: unknown;
    publisher?: unknown;
    publicationYear?: unknown;
    publicationNumber?: unknown;
    url?: unknown;
    printedPageStart?: unknown;
    printedPageEnd?: unknown;
  };
};

const categories: Record<string, { slug: string; titleTr: string; titleEn: string; description: string; sortOrder: number }> = {
  'Gebelik Takibi': {
    slug: 'gebelik-takibi',
    titleTr: 'Gebelik Takibi',
    titleEn: 'Pregnancy follow-up',
    description: 'Dört temel izlem ve ilk muayenede nelerin konuşulduğu.',
    sortOrder: 10,
  },
  'Tahliller ve Taramalar': {
    slug: 'tahliller-ve-taramalar',
    titleTr: 'Tahliller ve Taramalar',
    titleEn: 'Tests and screening',
    description: 'Kan, idrar ve taramaların rehberde yazılan yeri.',
    sortOrder: 20,
  },
  'Anne Sağlığı': {
    slug: 'anne-sagligi',
    titleTr: 'Anne Sağlığı',
    titleEn: 'Maternal health',
    description: 'Tansiyon, anemi ve gecikmeden bildirilmesi yazılan belirtiler.',
    sortOrder: 30,
  },
  'Beslenme ve Destekler': {
    slug: 'beslenme-ve-destekler',
    titleTr: 'Beslenme ve Destekler',
    titleEn: 'Nutrition and supplements',
    description: 'Kilo aralığı, demir ve D vitamini hakkında genel bilgi.',
    sortOrder: 40,
  },
  'Koruyucu Sağlık': {
    slug: 'koruyucu-saglik',
    titleTr: 'Koruyucu Sağlık',
    titleEn: 'Preventive care',
    description: 'Bağışıklama danışmanlığının rehberdeki yeri.',
    sortOrder: 55,
  },
  'Doğuma Hazırlık': {
    slug: 'doguma-hazirlik',
    titleTr: 'Doğuma Hazırlık',
    titleEn: 'Birth preparation',
    description: 'Son trimester izlemleri ve hekim görüşmesine hazırlık.',
    sortOrder: 60,
  },
};

export function guideJsonCategories() {
  return Object.values(categories);
}

export function parseGuideJsonArticles(raw: string, verifiedAt: string): { articles: GuideJsonArticle[]; errors: string[] } {
  const parsed = JSON.parse(raw) as { articles?: RawArticle[] };
  const articles: GuideJsonArticle[] = [];
  const errors: string[] = [];
  const rows = parsed.articles ?? [];
  rows.forEach((row, index) => {
    const slug = typeof row.slug === 'string' ? row.slug : `row-${index + 1}`;
    const problem = problemFor(row);
    if (problem) {
      errors.push(`${slug}: ${problem}`);
      return;
    }
    const category = categories[row.category as string];
    const source = row.source;
    const bodyTr = plainBody(row.bodyMarkdown as string);
    articles.push({
      slug,
      categorySlug: category.slug,
      titleTr: (row.title as string).trim(),
      summaryTr: (row.summary as string).trim(),
      bodyTr,
      minPregnancyDay: row.minPregnancyDay as number,
      maxPregnancyDay: row.maxPregnancyDay as number,
      readingMinutes: readingMinutes(bodyTr),
      sortOrder: 100 + index,
      sourceTitle: (source?.title as string).trim(),
      publisher: (source?.publisher as string).trim(),
      sourceUrl: (source?.url as string).trim(),
      publicationYear: source?.publicationYear as number,
      publicationNumber: String(source?.publicationNumber).trim(),
      sourcePageStart: source?.printedPageStart as number,
      sourcePageEnd: source?.printedPageEnd as number,
      verifiedAt,
    });
  });
  return { articles, errors };
}

export function loadGuideJsonArticles(filePath: string, verifiedAt: string) {
  return parseGuideJsonArticles(readFileSync(filePath, 'utf8'), verifiedAt);
}

export function guideJsonFile(): string {
  const candidates = [
    resolve(process.cwd(), '../../docs/yonababy_gebelik_rehberi_2026_taslak_makaleler.json'),
    resolve(import.meta.dirname, '../../../../docs/yonababy_gebelik_rehberi_2026_taslak_makaleler.json'),
    resolve(import.meta.dirname, '../../../../../docs/yonababy_gebelik_rehberi_2026_taslak_makaleler.json'),
  ];
  const found = candidates.find((item) => existsSync(item));
  if (!found) {
    throw new Error('Taslak JSON bulunamadı.');
  }
  return found;
}

function problemFor(row: RawArticle): string | null {
  if (row.locale !== 'tr') return 'Yalnız Türkçe taslak alınır.';
  if (row.status !== 'DRAFT') return 'Dosyadaki durum DRAFT olmalıdır.';
  if (typeof row.slug !== 'string' || !slugPattern.test(row.slug)) return 'Slug geçersiz.';
  if (typeof row.category !== 'string' || !categories[row.category]) return 'Kategori eşleşmedi.';
  if (typeof row.title !== 'string' || typeof row.summary !== 'string' || typeof row.bodyMarkdown !== 'string') return 'Başlık, özet veya metin eksik.';
  const body = plainBody(row.bodyMarkdown);
  if (!isPlainText(row.title) || !isPlainText(row.summary) || !isPlainText(body)) return 'Metin düz yazı olmalıdır.';
  if (!Number.isInteger(row.minPregnancyDay) || !Number.isInteger(row.maxPregnancyDay)) return 'Gebelik günü tam sayı olmalıdır.';
  if ((row.minPregnancyDay as number) < 0 || (row.maxPregnancyDay as number) > 293 || (row.minPregnancyDay as number) > (row.maxPregnancyDay as number)) {
    return 'Gebelik günü aralığı geçersiz.';
  }
  const source = row.source;
  if (!source || typeof source.title !== 'string' || typeof source.publisher !== 'string' || typeof source.url !== 'string') return 'Kaynak eksik.';
  if (!source.url.startsWith('https://')) return 'Kaynak adresi https olmalıdır.';
  if (source.publicationYear !== 2026) return 'Yayın yılı korunamadı.';
  if (source.publicationNumber !== 1402 && source.publicationNumber !== '1402') return 'Yayın numarası eksik.';
  if (!Number.isInteger(source.printedPageStart) || !Number.isInteger(source.printedPageEnd) || (source.printedPageStart as number) < 1 || (source.printedPageEnd as number) < (source.printedPageStart as number)) {
    return 'Sayfa aralığı geçersiz.';
  }
  return null;
}

function plainBody(markdown: string): string {
  return markdown
    .split('\n')
    .map((line) => (line.startsWith('> ') ? line.slice(2) : line))
    .join('\n')
    .trim();
}
