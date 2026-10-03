import { contentGaps, filterWeekRows, isHttpUrl, mobileWeekView, type EditorialContent, type WeekContentListItem } from '@yonababy/shared';
import { nullableUuid } from './prisma-editorial.store.js';
import { describe, expect, it } from 'vitest';

const row: WeekContentListItem = {
  week: 12,
  title: 'Başlık',
  hasBabyText: true,
  hasMotherText: false,
  sourceCount: 0,
  status: 'draft',
  published: false,
  updatedAt: null,
  empty: false,
};

describe('editorial rules', () => {
  it('filters empty weeks and titles', () => {
    const empty: WeekContentListItem = { ...row, week: 0, title: null, status: null, empty: true };
    expect(filterWeekRows([row, empty], 'baş', 'all').map((item) => item.week)).toEqual([12]);
    expect(filterWeekRows([row, empty], '', 'empty')).toEqual([empty]);
  });

  it('blocks publish without a source and hides unsourced text from mobile', () => {
    const content = sample();
    expect(contentGaps({ ...content, sources: [] })).toContain('En az bir kaynak gerekli.');
    expect(mobileWeekView({ ...content, sources: [] })).toBeNull();
    expect(mobileWeekView({ ...content, status: 'draft' })).toBeNull();
    expect(mobileWeekView(content)?.summary).toBe('Kısa özet');
  });

  it('does not send a blank author id to postgres', () => {
    expect(nullableUuid('')).toBeNull();
    expect(nullableUuid('  ')).toBeNull();
    expect(nullableUuid(null)).toBeNull();
    expect(nullableUuid('bd74bd5b-fa22-49d0-9342-420ead1ab24c')).toBe(
      'bd74bd5b-fa22-49d0-9342-420ead1ab24c',
    );
  });

  it('accepts only http addresses', () => {
    expect(isHttpUrl('https://example.com/kaynak')).toBe(true);
    expect(isHttpUrl('notaurl')).toBe(false);
  });
});

function sample(): EditorialContent {
  return {
    id: '1',
    week: 12,
    title: 'Başlık',
    summary: 'Kısa özet',
    babyDevelopment: 'Bebek notu',
    motherChanges: 'Anne notu',
    notes: '',
    status: 'published',
    version: 1,
    authorId: 'author',
    approvedById: 'approver',
    publishedAt: null,
    reviewedAt: null,
    updatedAt: '2026-10-03T00:00:00.000Z',
    sources: [
      {
        id: 's',
        title: 'Örnek kaynak',
        organization: 'Örnek kurum',
        url: 'https://example.com/kaynak',
        publishedOn: null,
        accessedOn: '2026-10-03',
        sourceType: 'other',
        note: '',
      },
    ],
  };
}
