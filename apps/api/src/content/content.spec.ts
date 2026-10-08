import { arabicScriptIssues, publicSpiritItem, spiritActorBlock, spiritContentGaps, type SpiritCatalogRow } from '@yonababy/shared';

const source = {
  title: 'Kur\'an',
  url: 'https://quran.com/94/5',
  organization: 'Quran.com',
  reference: 'İnşirah 94/5',
};

function row(overrides: Partial<SpiritCatalogRow> = {}): SpiritCatalogRow {
  return {
    id: '33333333-0000-4000-8000-000000000094',
    type: 'ayet',
    status: 'published',
    title: 'İnşirah 94/5',
    summary: '',
    body: 'فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا',
    sources: [source],
    ...overrides,
  };
}

describe('public spirit item', () => {
  it('returns a published sourced prayer and a complete verse', () => {
    const prayer = publicSpiritItem(row({ type: 'dua', body: 'Kısa bir dua metni.' }));
    expect(prayer?.type).toBe('dua');
    expect(prayer?.sources[0]?.title).toBe('Kur\'an');
    expect(publicSpiritItem(row())).toBeNull();
    const verse = publicSpiritItem(row({
      body: 'Zorlukla beraber bir kolaylık vardır.',
      arabicText: 'فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا',
      mealSource: 'Diyanet İşleri Başkanlığı meali',
      surahName: 'İnşirah',
      surahNumber: 94,
      ayahNumber: 5,
    }));
    expect(verse?.mealSource).toBe('Diyanet İşleri Başkanlığı meali');
    expect(verse?.surahNumber).toBe(94);
    expect(verse?.weekStart).toBeNull();
    expect(publicSpiritItem(row({
      type: 'dua',
      body: 'Kısa bir dua metni.',
      weekStart: 20,
      weekEnd: 22,
    }))?.weekEnd).toBe(22);
  });

  it('returns a linked quran verse and hides an unpublished one', () => {
    const quranVerse = {
      verseKey: '94:5',
      chapterNumber: 94,
      verseNumber: 5,
      chapterName: 'İnşirah',
      arabicText: 'فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا',
      translationText: 'Şüphesiz güçlükle beraber bir kolaylık vardır.',
      translationName: 'Elmalılı Hamdi Yazır',
      source: 'quran-foundation',
    };
    const published = publicSpiritItem(row({
      body: 'Kısa bir duruş.',
      quranVerse,
    }));
    expect(published?.quranVerse?.verseKey).toBe('94:5');
    expect(published?.arabicText).toContain('يُسْرًا');
    expect(published?.mealSource).toBe('Elmalılı Hamdi Yazır');
    expect(publicSpiritItem(row({ type: 'dua', body: 'Kısa bir dua metni.', quranVerse: null }))?.quranVerse).toBeNull();
    expect(publicSpiritItem(row({ status: 'draft', body: 'Kısa bir duruş.', quranVerse }))).toBeNull();
  });

  it('hides drafts, week notes, blank text and sourceless rows', () => {
    expect(publicSpiritItem(row({ status: 'draft' }))).toBeNull();
    expect(publicSpiritItem(row({ type: 'week_development' }))).toBeNull();
    expect(publicSpiritItem(row({ body: '  ' }))).toBeNull();
    expect(publicSpiritItem(row({ sources: [{ title: ' ', url: null, organization: null, reference: ' ' }] }))).toBeNull();
  });

  it('rejects broken arabic, self approval and publishing by the approver', () => {
    expect(arabicScriptIssues('latin only')).toMatch(/Arapça/);
    expect(arabicScriptIssues('بِسْمِ')).toBeNull();
    expect(arabicScriptIssues('<p>بِسْمِ اللَّهِ</p>')).toBeNull();
    expect(spiritContentGaps({
      type: 'dua',
      title: 'Dua',
      body: 'Kısa bir dua metni.',
      summary: '',
      arabicText: '<p>بِسْمِ اللَّهِ</p>',
      mealSource: '',
      surahName: '',
      surahNumber: null,
      ayahNumber: null,
      sources: [{ title: 'Kaynak', reference: '1', url: '' }],
    })).not.toContain('Arapça metin bozuk veya işaret içeriyor.');
    expect(arabicScriptIssues('ب\uFFFD')).toMatch(/bozuk/);
    expect(spiritContentGaps({
      type: 'ayet',
      title: 'Sure',
      body: 'Meal',
      summary: '',
      arabicText: '',
      mealSource: '',
      surahName: '',
      surahNumber: null,
      ayahNumber: null,
      sources: [{ title: 'Kur\'an', reference: '1/1', url: '' }],
    }).length).toBeGreaterThan(0);
    expect(spiritActorBlock('approve', 'author', 'author', null)).toMatch(/onaylayamaz/);
    expect(spiritActorBlock('publish', 'editor', 'author', 'editor')).toMatch(/yayımlayamaz/);
    expect(spiritActorBlock('publish', 'publisher', 'author', 'editor')).toBeNull();
    expect(spiritActorBlock('approve', 'author', 'author', null, true)).toBeNull();
    expect(spiritActorBlock('publish', 'editor', 'author', 'editor', true)).toBeNull();
    expect(spiritActorBlock('publish', 'editor', 'author', null, true)).toBeNull();
  });
});
