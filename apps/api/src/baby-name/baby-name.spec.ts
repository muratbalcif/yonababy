import { describe, expect, it } from 'vitest';
import {
  babyNameMatchScore,
  mapBabyNameTrait,
  normalizeBabyName,
  pageBabyNames,
  parseBabyNameInput,
  prepareAdminBabyName,
  rankBabyNames,
  type BabyNameCandidate,
} from '@yonababy/shared';

function name(id: string, traits: string[], label = id): BabyNameCandidate {
  return {
    id,
    name: label,
    gender: 'unisex',
    origin: null,
    meaning: null,
    traitKeys: traits,
    traitNames: traits,
    favorited: false,
  };
}

describe('baby name catalog', () => {
  it('normalizes case and spaces without folding Turkish letters', () => {
    expect(normalizeBabyName('  ATLAS  ')).toBe('atlas');
    expect(normalizeBabyName('Şahin')).not.toBe(normalizeBabyName('Sahin'));
    expect(parseBabyNameInput(' Atlas ')).toBe('Atlas');
    expect(parseBabyNameInput('A')).toBeNull();
  });

  it('maps source trait words onto one key', () => {
    expect(mapBabyNameTrait('Cesur')).toBe('brave');
    expect(mapBabyNameTrait('yiğit')).toBe('brave');
    expect(mapBabyNameTrait('courageous')).toBe('brave');
    expect(mapBabyNameTrait('özgür')).toBe('free');
    expect(mapBabyNameTrait('uydurma')).toBeNull();
  });

  it('scores full matches above partial matches', () => {
    expect(babyNameMatchScore(['strong', 'adventurous', 'brave'], ['strong', 'adventurous', 'brave'])).toBe(100);
    expect(babyNameMatchScore(['strong', 'adventurous', 'brave'], ['strong', 'brave'])).toBe(60);
    expect(babyNameMatchScore(['strong', 'adventurous', 'brave'], ['strong'])).toBe(20);
    expect(babyNameMatchScore(['strong'], [])).toBe(0);
  });

  it('pages twenty names with a cursor and does not repeat them', () => {
    const items = Array.from({ length: 45 }, (_, index) => name(`00000000-0000-4000-8000-${String(index).padStart(12, '0')}`, index % 2 === 0 ? ['strong'] : []));
    const ranked = rankBabyNames(items, ['strong'], 'seed-a');
    const first = pageBabyNames(ranked, null, 20);
    const second = pageBabyNames(ranked, first?.nextCursor ?? null, 20);
    expect(first?.items).toHaveLength(20);
    expect(first?.hasMore).toBe(true);
    expect(second?.items).toHaveLength(20);
    const seen = new Set(first?.items.map((item) => item.id));
    expect(second?.items.some((item) => seen.has(item.id))).toBe(false);
    expect(first?.items.every((item) => item.traitKeys.includes('strong'))).toBe(true);
  });

  it('changes order when the seed changes and keeps a seed stable', () => {
    const items = Array.from({ length: 8 }, (_, index) => name(`00000000-0000-4000-8000-${String(index).padStart(12, '0')}`, []));
    const left = rankBabyNames(items, [], 'alpha-seed').map((item) => item.id);
    const right = rankBabyNames(items, [], 'beta-seed9').map((item) => item.id);
    const again = rankBabyNames(items, [], 'alpha-seed').map((item) => item.id);
    expect(left).not.toEqual(right);
    expect(left).toEqual(again);
  });

  it('keeps an admin draft inactive-ready and rejects a fourth trait', () => {
    const draft = prepareAdminBabyName({
      name: '  Atlas ',
      gender: 'male',
      origin: '  ',
      meaning: '',
      traits: ['güçlü', 'maceracı', 'lider'],
    });
    expect(draft.ok).toBe(true);
    if (draft.ok) {
      expect(draft.name).toBe('Atlas');
      expect(draft.meaning).toBeNull();
      expect(draft.origin).toBeNull();
      expect(draft.traits).toEqual(['strong', 'adventurous', 'leader']);
    }
    expect(prepareAdminBabyName({ name: 'Atlas', gender: 'male', traits: ['strong', 'brave', 'wise', 'free'] }).ok).toBe(false);
    expect(prepareAdminBabyName({ name: 'A', gender: 'female' }).ok).toBe(false);
  });
});
