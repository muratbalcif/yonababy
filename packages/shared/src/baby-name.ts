export const BABY_NAME_PAGE_SIZE = 20;

export const babyNameTraits = [
  { key: 'strong', name: 'Güçlü' },
  { key: 'adventurous', name: 'Maceracı' },
  { key: 'peaceful', name: 'Huzurlu' },
  { key: 'bright', name: 'Işıltılı' },
  { key: 'free', name: 'Özgür' },
  { key: 'loving', name: 'Sevgi Dolu' },
  { key: 'leader', name: 'Lider' },
  { key: 'mysterious', name: 'Gizemli' },
  { key: 'elegant', name: 'Zarif' },
  { key: 'brave', name: 'Cesur' },
  { key: 'wise', name: 'Bilge' },
  { key: 'creative', name: 'Yaratıcı' },
  { key: 'nature', name: 'Doğa Esintili' },
  { key: 'spiritual', name: 'Manevi' },
] as const;

export type BabyNameTraitKey = (typeof babyNameTraits)[number]['key'];

export type BabyNameGender = 'female' | 'male' | 'unisex' | 'unknown';

const traitAlias = new Map<string, BabyNameTraitKey>([
  ['güçlü', 'strong'],
  ['kuvvetli', 'strong'],
  ['strong', 'strong'],
  ['maceracı', 'adventurous'],
  ['adventurous', 'adventurous'],
  ['huzurlu', 'peaceful'],
  ['sakin', 'peaceful'],
  ['calm', 'peaceful'],
  ['peaceful', 'peaceful'],
  ['ışıltılı', 'bright'],
  ['aydınlık', 'bright'],
  ['bright', 'bright'],
  ['özgür', 'free'],
  ['bağımsız', 'free'],
  ['free', 'free'],
  ['independent', 'free'],
  ['sevgi dolu', 'loving'],
  ['şefkatli', 'loving'],
  ['loving', 'loving'],
  ['compassionate', 'loving'],
  ['lider', 'leader'],
  ['leader', 'leader'],
  ['gizemli', 'mysterious'],
  ['mysterious', 'mysterious'],
  ['zarif', 'elegant'],
  ['elegant', 'elegant'],
  ['cesur', 'brave'],
  ['yiğit', 'brave'],
  ['korkusuz', 'brave'],
  ['brave', 'brave'],
  ['courageous', 'brave'],
  ['bilge', 'wise'],
  ['wise', 'wise'],
  ['yaratıcı', 'creative'],
  ['creative', 'creative'],
  ['doğa esintili', 'nature'],
  ['doğa', 'nature'],
  ['nature', 'nature'],
  ['manevi', 'spiritual'],
  ['spiritual', 'spiritual'],
  ['asil', 'leader'],
  ['noble', 'leader'],
]);

export type BabyNameCandidate = {
  id: string;
  name: string;
  gender: BabyNameGender;
  origin: string | null;
  meaning: string | null;
  traitKeys: string[];
  traitNames: string[];
  favorited: boolean;
};

export function normalizeBabyName(value: string): string {
  return value.normalize('NFC').trim().replace(/\s+/g, ' ').toLocaleLowerCase('tr');
}

const babyNameGenders = new Set<BabyNameGender>(['female', 'male', 'unisex', 'unknown']);

export function prepareAdminBabyName(input: {
  name: string;
  gender: string;
  origin?: string | null;
  meaning?: string | null;
  traits?: string[];
}):
  | { ok: true; name: string; normalized: string; gender: BabyNameGender; origin: string | null; meaning: string | null; traits: BabyNameTraitKey[] }
  | { ok: false; message: string } {
  const name = parseBabyNameInput(input.name);
  if (!name) {
    return { ok: false, message: 'İsim 2-40 harf olabilir.' };
  }
  if (!babyNameGenders.has(input.gender as BabyNameGender)) {
    return { ok: false, message: 'Cinsiyet tanınmıyor.' };
  }
  const origin = input.origin?.normalize('NFC').trim().replace(/\s+/g, ' ') || null;
  if (origin && !/^[\p{L}][\p{L} -]{0,39}$/u.test(origin)) {
    return { ok: false, message: 'Köken boş bırakılabilir.' };
  }
  const meaning = input.meaning?.normalize('NFC').trim().replace(/\s+/g, ' ') || null;
  if (meaning && meaning.length > 280) {
    return { ok: false, message: 'Anlam en fazla 280 karakter olabilir.' };
  }
  const traits = [...new Set((input.traits ?? []).map((trait) => mapBabyNameTrait(trait)).filter((key): key is BabyNameTraitKey => key != null))];
  if ((input.traits ?? []).some((trait) => mapBabyNameTrait(trait) == null)) {
    return { ok: false, message: 'Özellik tanınmıyor.' };
  }
  if (traits.length > 3) {
    return { ok: false, message: 'En fazla 3 özellik seçilebilir.' };
  }
  return { ok: true, name, normalized: normalizeBabyName(name), gender: input.gender as BabyNameGender, origin, meaning, traits };
}

export function parseBabyNameInput(value: string): string | null {
  const clean = value.normalize('NFC').trim().replace(/\s+/g, ' ');
  if (clean.length < 2 || clean.length > 40) {
    return null;
  }
  if (!/^[\p{L}][\p{L}'’.\- ]*$/u.test(clean)) {
    return null;
  }
  return clean;
}

export function mapBabyNameTrait(raw: string): BabyNameTraitKey | null {
  const key = raw.normalize('NFC').trim().toLocaleLowerCase('tr');
  return traitAlias.get(key) ?? null;
}

export function babyNameTraitName(key: string): string | null {
  return babyNameTraits.find((trait) => trait.key === key)?.name ?? null;
}

export function babyNameMatchScore(selected: string[], traits: string[]): number {
  if (selected.length === 0) {
    return 0;
  }
  const wanted = new Set(selected);
  const matched = new Set(traits.filter((key) => wanted.has(key))).size;
  if (matched === 0) {
    return 0;
  }
  if (matched >= selected.length) {
    return 100;
  }
  return 20 + Math.round((80 * (matched - 1)) / (selected.length - 1));
}

export function babyNameCallout(traitNames: string[]): string | null {
  if (traitNames.length === 0) {
    return null;
  }
  if (traitNames.length === 1) {
    return `${traitNames[0]} bir karakter çağrışımı.`;
  }
  const head = traitNames.slice(0, -1).join(', ');
  const last = traitNames[traitNames.length - 1]?.toLocaleLowerCase('tr') ?? '';
  return `${head} ve ${last} bir karakter çağrışımı.`;
}

export function babyNameTie(seed: string, id: string): string {
  let hash = 2166136261;
  const text = `${seed}\u0000${id}`;
  for (let index = 0; index < text.length; index += 1) {
    hash ^= text.charCodeAt(index);
    hash = Math.imul(hash, 16777619);
  }
  return (hash >>> 0).toString(16).padStart(8, '0');
}

export type RankedBabyName = BabyNameCandidate & { score: number; tie: string };

export function rankBabyNames(items: BabyNameCandidate[], selected: string[], seed: string): RankedBabyName[] {
  return items
    .map((item) => ({ ...item, score: babyNameMatchScore(selected, item.traitKeys), tie: babyNameTie(seed, item.id) }))
    .sort((left, right) => right.score - left.score || left.tie.localeCompare(right.tie) || left.id.localeCompare(right.id));
}

export function encodeBabyNameCursor(item: RankedBabyName): string {
  return `${item.score}.${item.tie}.${item.id}`;
}

export function decodeBabyNameCursor(cursor: string): { score: number; tie: string; id: string } | null {
  const match = /^(\d+)\.([0-9a-f]{8})\.([0-9a-f-]{36})$/i.exec(cursor);
  if (!match) {
    return null;
  }
  return { score: Number(match[1]), tie: match[2] ?? '', id: match[3] ?? '' };
}

export function pageBabyNames(ranked: RankedBabyName[], cursor: string | null, limit = BABY_NAME_PAGE_SIZE) {
  const size = Math.min(Math.max(limit, 1), BABY_NAME_PAGE_SIZE);
  let start = 0;
  if (cursor) {
    const point = decodeBabyNameCursor(cursor);
    if (!point) {
      return null;
    }
    start = ranked.findIndex((item) => item.score === point.score && item.tie === point.tie && item.id === point.id);
    if (start < 0) {
      return null;
    }
    start += 1;
  }
  const slice = ranked.slice(start, start + size);
  const next = ranked[start + size];
  return {
    items: slice.map(({ score: _score, tie: _tie, ...item }) => item),
    nextCursor: next ? encodeBabyNameCursor(ranked[start + size - 1]!) : null,
    hasMore: Boolean(next),
  };
}
