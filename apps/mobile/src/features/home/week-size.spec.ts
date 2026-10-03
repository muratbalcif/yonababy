import { describe, expect, it } from 'vitest';
import { publicWeekSize, visibleWeekSize, weekSizeCardFromView, type StoredWeekSize, type WeekSizeRecord } from '@yonababy/shared';
import { openWeek, settleWeek } from './week-view';
import {
  displayedWeekSize,
  openWeekSize,
  settleWeekSize,
  sizeStateAfterLoad,
  weekSizeAccessibilityLabel,
  weekSizeFallbackCopy,
  weekSizeImageStatus,
  weekSizeLayout,
} from './week-size';

function size(week: number, overrides: Partial<WeekSizeRecord> = {}): WeekSizeRecord {
  return {
    week,
    comparisonName: `test-nesne-${week}`,
    lengthValue: week === 20 ? 16.5 : 8,
    lengthUnit: 'cm',
    lengthMeasurementType: week < 14 ? 'crown_rump' : 'crown_heel',
    weightValue: week === 20 ? 300 : null,
    weightUnit: week === 20 ? 'g' : null,
    imageKey: `test-nesne-${week}`,
    sourceName: 'Test kuruluşu',
    sourceUrl: 'https://example.test/size',
    sourceReviewedAt: '2026-01-15',
    isPublished: true,
    ...overrides,
  };
}

function stored(week: number, overrides: Partial<StoredWeekSize> = {}): StoredWeekSize {
  const record = size(week);
  return {
    week,
    status: 'published',
    comparisonName: record.comparisonName,
    lengthValue: record.lengthValue,
    lengthUnit: record.lengthUnit,
    lengthMeasurementType: record.lengthMeasurementType,
    weightValue: record.weightValue,
    weightUnit: record.weightUnit,
    imageKey: record.imageKey,
    reviewedAt: record.sourceReviewedAt,
    sourceName: record.sourceName,
    sourceUrl: record.sourceUrl,
    ...overrides,
  };
}

function apiSize(week: number, overrides: Partial<StoredWeekSize> = {}) {
  const view = publicWeekSize(stored(week, overrides), week);
  if (!view) {
    throw new Error('test fixture');
  }
  return view;
}

describe('week size card', () => {
  it('shows an API size and hides a null size', () => {
    const card = weekSizeCardFromView(apiSize(8), 8, 'current');
    expect(card?.comparisonLine).toContain('test-nesne-8');
    expect(card?.lengthLine).toBe('Yaklaşık boy: 8 cm');
    expect(weekSizeCardFromView(null, 8, 'current')).toBeNull();
    const settled = settleWeekSize(openWeekSize(8), 1, 8, {
      timing: 'current',
      view: null,
      knownImages: new Set(),
    });
    expect(settled.phase).toBe('hidden');
  });

  it('omits only the weight when the API weight is invalid', () => {
    const view = publicWeekSize(stored(8, { weightValue: -1, weightUnit: 'g' }), 8);
    expect(view?.weight).toBeUndefined();
    expect(view?.length.value).toBe(8);
    expect(weekSizeCardFromView(view, 8, 'current')?.weightLine).toBeNull();
    expect(weekSizeCardFromView(view, 8, 'current')?.comparisonLine).toContain('test-nesne-8');
  });

  it('shows the comparison, length, weight, and measurement for the selected week', () => {
    const early = visibleWeekSize(size(8), 8, 'current');
    const later = visibleWeekSize(size(20), 20, 'future');
    expect(early?.comparisonLine).toBe('Bebeğin bu hafta test-nesne-8 büyüklüğünde.');
    expect(early?.lengthLine).toBe('Yaklaşık boy: 8 cm');
    expect(early?.weightLine).toBeNull();
    expect(early?.measurementLine).toContain('baş-popo uzunluğu');
    expect(early?.measurementLine).toContain('Baş-topuk uzunluğu değildir.');
    expect(later?.comparisonLine).toContain('test-nesne-20');
    expect(later?.lengthLine).toBe('Yaklaşık boy: 16,5 cm');
    expect(later?.weightLine).toBe('Yaklaşık ağırlık: 300 g');
    expect(later?.measurementLine).toContain('baş-topuk uzunluğu');
    expect(later?.measurementLine).toContain('Baş-popo uzunluğu değildir.');
    expect(early?.measurementLine).not.toBe(later?.measurementLine);
  });

  it('hides unpublished, unsourced, and mismatched records', () => {
    expect(visibleWeekSize(size(8, { isPublished: false }), 8, 'current')).toBeNull();
    expect(visibleWeekSize(size(8, { sourceName: ' ' }), 8, 'current')).toBeNull();
    expect(visibleWeekSize(size(8, { sourceUrl: '' }), 8, 'current')).toBeNull();
    expect(visibleWeekSize(size(8, { sourceReviewedAt: '' }), 8, 'current')).toBeNull();
    expect(visibleWeekSize(size(8), 9, 'current')).toBeNull();
    expect(visibleWeekSize(size(8, { weightValue: 10, weightUnit: null }), 8, 'current')?.weightLine).toBeNull();
    expect(visibleWeekSize(size(8, { weightValue: 10, weightUnit: null }), 8, 'current')?.lengthLine).toBe('Yaklaşık boy: 8 cm');
  });

  it('does not show a week-specific card when timing is unknown', () => {
    expect(visibleWeekSize(size(8), 8, 'unknown')).toBeNull();
    const ready = settleWeekSize(openWeekSize(8), 1, 8, {
      timing: 'current',
      view: apiSize(8),
      knownImages: new Set(),
    });
    expect(displayedWeekSize(ready, 8, 'unknown').phase).toBe('hidden');
    expect(displayedWeekSize(ready, 8, 'unknown').card).toBeNull();
  });

  it('drops the previous week while the next week is still loading', () => {
    const ready = settleWeekSize(openWeekSize(8), 1, 8, {
      timing: 'current',
      view: apiSize(8),
      knownImages: new Set(['test-nesne-8']),
    });
    const stale = settleWeekSize(ready, 1, 20, {
      timing: 'future',
      view: apiSize(20),
      knownImages: new Set(),
    });
    expect(stale.card?.week).toBe(8);
    const next = displayedWeekSize(ready, 20, 'future');
    expect(next.phase).toBe('loading');
    expect(next.card).toBeNull();
  });

  it('uses a text fallback when the local image is missing and rejects a remote address', () => {
    const missing = settleWeekSize(openWeekSize(8), 1, 8, {
      timing: 'current',
      view: apiSize(8, { imageKey: 'yok' }),
      knownImages: new Set(),
    });
    expect(missing.imageStatus).toBe('fallback');
    expect(weekSizeFallbackCopy('test-nesne-cihaz')).toBe(
      'Görsel yok. Benzetme metinle gösterilir: test-nesne-cihaz',
    );
    expect(weekSizeImageStatus('https://images.example/fruit.png', new Set(['https://images.example/fruit.png']))).toBe('fallback');
    const remote = visibleWeekSize(size(8, { imageKey: 'https://images.example/fruit.png' }), 8, 'current');
    expect(remote?.imageKey).toBeNull();
    const known = settleWeekSize(openWeekSize(8), 1, 8, {
      timing: 'current',
      view: apiSize(8),
      knownImages: new Set(['test-nesne-8']),
    });
    expect(known.imageStatus).toBe('shown');
  });

  it('names the comparison for a screen reader and keeps a narrow layout in one column', () => {
    const card = visibleWeekSize(size(20), 20, 'past');
    expect(card).not.toBeNull();
    if (!card) {
      return;
    }
    const label = weekSizeAccessibilityLabel(card, 'fallback');
    expect(label).toContain('test-nesne-20');
    expect(label).toContain('Yaklaşık boy: 16,5 cm');
    expect(label).toContain('baş-topuk uzunluğu');
    expect(label).toContain('görseli yok');
    expect(label).toContain('tıbbi ölçüm');
    expect(weekSizeLayout(320)).toEqual({ imageSize: 72, stacked: true });
    expect(weekSizeLayout(390).imageSize).toBeGreaterThan(72);
    expect(weekSizeLayout(390).stacked).toBe(false);
  });

  it('keeps the size card when the development note fails', () => {
    const note = settleWeek(openWeek(8), 1, 8, { type: 'error', cached: null });
    const sizeState = settleWeekSize(openWeekSize(8), 1, 8, {
      timing: 'current',
      view: apiSize(8),
      knownImages: new Set(),
    });
    expect(note.phase).toBe('error');
    expect(note.content).toBeNull();
    expect(sizeState.phase).toBe('ready');
    expect(sizeState.card?.week).toBe(8);
  });

  it('keeps a ready size when the shared week request fails and clears it when the week changes', () => {
    const ready = settleWeekSize(openWeekSize(15), 1, 15, {
      timing: 'current',
      view: apiSize(15),
      knownImages: new Set(),
    });
    const kept = sizeStateAfterLoad(ready, 15, 2, {
      timing: 'current',
      view: null,
      failed: true,
      knownImages: new Set(),
    });
    expect(kept).toBe(ready);
    const nextWeek = sizeStateAfterLoad(ready, 16, 2, {
      timing: 'current',
      view: null,
      failed: true,
      knownImages: new Set(),
    });
    expect(nextWeek.week).toBe(16);
    expect(nextWeek.phase).toBe('hidden');
    expect(nextWeek.card).toBeNull();
  });
});
