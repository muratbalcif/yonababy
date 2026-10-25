export const HOSPITAL_BAG_STATUSES = ['NOT_STARTED', 'TO_BUY', 'READY', 'PACKED'] as const;
export const HOSPITAL_BAG_PRIORITIES = ['ESSENTIAL', 'RECOMMENDED', 'OPTIONAL'] as const;
export const HOSPITAL_BAG_UNITS = ['piece', 'pair', 'pack', 'small_pack', 'set', 'list', 'as_needed'] as const;

export type HospitalBagStatus = (typeof HOSPITAL_BAG_STATUSES)[number];
export type HospitalBagPriority = (typeof HOSPITAL_BAG_PRIORITIES)[number];
export type HospitalBagUnit = (typeof HOSPITAL_BAG_UNITS)[number];

export const HOSPITAL_BAG_DISCLAIMER_TR =
  'Bu liste genel bir hastane hazırlığı önerisidir. Her hastanenin kabul ettiği malzemeler farklı olabilir. Tıbbi zorunluluk veya hastane kuralı değildir.';
export const HOSPITAL_BAG_DISCLAIMER_EN =
  'This is a general hospital packing suggestion. Accepted items differ by hospital. It is not a medical requirement or a hospital rule.';

const statusSet = new Set<string>(HOSPITAL_BAG_STATUSES);
const prioritySet = new Set<string>(HOSPITAL_BAG_PRIORITIES);
const unitSet = new Set<string>(HOSPITAL_BAG_UNITS);

export function isHospitalBagStatus(value: string): value is HospitalBagStatus {
  return statusSet.has(value);
}

export function isHospitalBagPriority(value: string): value is HospitalBagPriority {
  return prioritySet.has(value);
}

export function isHospitalBagUnit(value: string): value is HospitalBagUnit {
  return unitSet.has(value);
}

export function hospitalBagProgress(items: ReadonlyArray<{ status: string }>): { packedCount: number; totalCount: number } {
  const totalCount = items.length;
  const packedCount = items.filter((item) => item.status === 'PACKED').length;
  return { packedCount, totalCount };
}

export function hospitalBagQuantityLabel(quantity: number, unit: string | null, language: 'tr' | 'en'): string {
  if (unit === 'as_needed') {
    return language === 'en' ? 'As needed' : 'Gerektiği kadar';
  }
  const amount = String(quantity);
  if (language === 'en') {
    if (unit === 'pair') return `${amount} pair`;
    if (unit === 'pack') return `${amount} pack`;
    if (unit === 'small_pack') return `${amount} small pack`;
    if (unit === 'set') return `${amount} set`;
    if (unit === 'list') return `${amount} list`;
    return amount;
  }
  if (unit === 'pair') return `${amount} çift`;
  if (unit === 'pack') return `${amount} paket`;
  if (unit === 'small_pack') return `${amount} küçük paket`;
  if (unit === 'set') return `${amount} takım`;
  if (unit === 'list') return `${amount} liste`;
  return amount;
}

export function cleanHospitalBagNote(value: string | null | undefined): { ok: true; note: string | null } | { ok: false; message: string } {
  if (value == null) return { ok: true, note: null };
  const note = value.trim();
  if (note.length === 0) return { ok: true, note: null };
  if (note.length > 500) return { ok: false, message: 'Not 500 karakteri aşamaz.' };
  return { ok: true, note };
}

export function cleanHospitalBagName(value: string | null | undefined): { ok: true; name: string } | { ok: false; message: string } {
  const name = value?.trim() ?? '';
  if (name.length < 1 || name.length > 80) return { ok: false, message: 'Ürün adı 1 ile 80 karakter arasında olmalıdır.' };
  return { ok: true, name };
}

export function cleanHospitalBagQuantity(value: number | null | undefined): { ok: true; quantity: number } | { ok: false; message: string } {
  if (value == null || !Number.isInteger(value) || value < 0 || value > 99) {
    return { ok: false, message: 'Miktar 0 ile 99 arasında tam sayı olmalıdır.' };
  }
  return { ok: true, quantity: value };
}
