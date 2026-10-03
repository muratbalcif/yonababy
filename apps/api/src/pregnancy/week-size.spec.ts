import { editorialContentType } from '../editorial/editorial.store.js';
import { publicWeekSize, type StoredWeekSize } from '@yonababy/shared';
import { publishedContentRow, weekDevelopmentType, weekSizeType } from './published-content.js';

function row(overrides: Partial<StoredWeekSize> = {}): StoredWeekSize {
  return {
    week: 20,
    status: 'published',
    comparisonName: 'test-nesne',
    lengthValue: 25,
    lengthUnit: 'cm',
    lengthMeasurementType: 'crown_heel',
    weightValue: 300,
    weightUnit: 'g',
    imageKey: 'week-size-test',
    reviewedAt: '2026-10-01',
    sourceName: 'Test kuruluşu',
    sourceUrl: 'https://example.test/size',
    ...overrides,
  };
}

describe('published week content selection', () => {
  const rows = [
    { type: weekDevelopmentType, status: 'published', week: 20, version: 1, label: 'not' },
    { type: weekSizeType, status: 'published', week: 20, version: 4, label: 'eski-boyut' },
    { type: weekSizeType, status: 'published', week: 20, version: 5, label: 'boyut' },
    { type: weekSizeType, status: 'draft', week: 20, version: 9, label: 'taslak' },
    { type: weekSizeType, status: 'published', week: 21, version: 1, label: 'baska-hafta' },
  ];

  it('reads development and size by type and ignores unpublished rows', () => {
    expect(weekDevelopmentType).toBe(editorialContentType);
    expect(weekDevelopmentType).toBe('week_development');
    expect(publishedContentRow(rows, 20, weekDevelopmentType)?.label).toBe('not');
    expect(publishedContentRow(rows, 20, weekSizeType)?.label).toBe('boyut');
    expect(publishedContentRow(rows, 21, weekDevelopmentType)).toBeNull();
    expect(publishedContentRow(rows, 20, weekSizeType)?.label).not.toBe('taslak');
  });
});

describe('public week size', () => {
  it('returns a normalized size for a published row', () => {
    expect(publicWeekSize(row({ lengthValue: 25, lengthUnit: 'mm', weightValue: 0.3, weightUnit: 'kg' }), 20)).toEqual({
      comparisonName: 'test-nesne',
      length: { value: 2.5, unit: 'cm', measurementType: 'crown_heel' },
      weight: { value: 300, unit: 'g' },
      source: {
        name: 'Test kuruluşu',
        url: 'https://example.test/size',
        reviewedAt: '2026-10-01',
      },
      imageKey: 'week-size-test',
    });
  });

  it('returns null when the row is missing, unpublished, or a required field is invalid', () => {
    expect(publicWeekSize(null, 20)).toBeNull();
    expect(publicWeekSize(row({ status: 'draft' }), 20)).toBeNull();
    expect(publicWeekSize(row({ week: 21 }), 20)).toBeNull();
    expect(publicWeekSize(row({ sourceName: ' ' }), 20)).toBeNull();
    expect(publicWeekSize(row({ sourceUrl: 'not-a-url' }), 20)).toBeNull();
    expect(publicWeekSize(row({ reviewedAt: '32-13-99' }), 20)).toBeNull();
    expect(publicWeekSize(row({ reviewedAt: null }), 20)).toBeNull();
    expect(publicWeekSize(row({ lengthValue: 0 }), 20)).toBeNull();
    expect(publicWeekSize(row({ lengthValue: -4 }), 20)).toBeNull();
    expect(publicWeekSize(row({ lengthMeasurementType: 'crown_to_heel' }), 20)).toBeNull();
    expect(publicWeekSize(row({ comparisonName: '' }), 20)).toBeNull();
  });

  it('drops an invalid weight and keeps the rest of the size', () => {
    const view = publicWeekSize(row({ weightValue: 0, weightUnit: 'g' }), 20);
    expect(view?.length).toEqual({ value: 25, unit: 'cm', measurementType: 'crown_heel' });
    expect(view?.weight).toBeUndefined();
    expect(publicWeekSize(row({ weightValue: null, weightUnit: null }), 20)?.weight).toBeUndefined();
    expect(publicWeekSize(row({ weightValue: 10, weightUnit: null }), 20)?.weight).toBeUndefined();
    expect(publicWeekSize(row({ weightValue: 10, weightUnit: 'lb' }), 20)?.comparisonName).toBe('test-nesne');
  });

  it('uses the Istanbul calendar date from a review timestamp', () => {
    const view = publicWeekSize(row({ reviewedAt: '2026-09-30T21:30:00.000Z' }), 20);
    expect(view?.source.reviewedAt).toBe('2026-10-01');
  });
});
