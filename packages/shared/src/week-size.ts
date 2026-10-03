import { isHttpUrl } from './editorial.js';
import { isGestationalWeek, parseIsoDate, type WeekTiming } from './pregnancy.js';

export const WEEK_SIZE_MEASUREMENTS = ['crown_rump', 'crown_heel'] as const;

export type WeekSizeMeasurement = (typeof WEEK_SIZE_MEASUREMENTS)[number];

export const WEEK_SIZE_MEASUREMENT_LABELS: Record<WeekSizeMeasurement, string> = {
  crown_rump: 'baş-popo uzunluğu',
  crown_heel: 'baş-topuk uzunluğu',
};

export type WeekSizeLengthUnit = 'mm' | 'cm';
export type WeekSizeWeightUnit = 'g' | 'kg';

export type WeekSizeRecord = {
  week: number;
  comparisonName: string;
  lengthValue: number;
  lengthUnit: WeekSizeLengthUnit;
  lengthMeasurementType: WeekSizeMeasurement;
  weightValue: number | null;
  weightUnit: WeekSizeWeightUnit | null;
  imageKey: string | null;
  sourceName: string;
  sourceUrl: string;
  sourceReviewedAt: string;
  isPublished: boolean;
};

export type StoredWeekSize = {
  week: number;
  status: string;
  comparisonName: string | null;
  lengthValue: number | null;
  lengthUnit: string | null;
  lengthMeasurementType: string | null;
  weightValue: number | null;
  weightUnit: string | null;
  imageKey: string | null;
  reviewedAt: string | null;
  sourceName: string | null;
  sourceUrl: string | null;
};

export type WeekSizeView = {
  comparisonName: string;
  length: {
    value: number;
    unit: 'cm';
    measurementType: WeekSizeMeasurement;
  };
  weight?: {
    value: number;
    unit: 'g';
  };
  source: {
    name: string;
    url: string;
    reviewedAt: string;
  };
  imageKey: string | null;
};

export type WeekSizeCard = {
  week: number;
  comparisonName: string;
  comparisonLine: string;
  lengthLine: string;
  measurementLine: string;
  weightLine: string | null;
  disclaimer: string;
  sourceLine: string;
  imageKey: string | null;
};

export const weekSizeDisclaimer =
  'Değerler ortalama ve temsilidir. Benzetme tıbbi ölçüm veya gelişim değerlendirmesi değildir.';

const lengthUnits: WeekSizeLengthUnit[] = ['mm', 'cm'];
const weightUnits: WeekSizeWeightUnit[] = ['g', 'kg'];

export function publicWeekSize(row: StoredWeekSize | null, week: number): WeekSizeView | null {
  if (row === null || row.week !== week || row.status !== 'published') {
    return null;
  }
  if (!isGestationalWeek(week)) {
    return null;
  }
  const comparisonName = row.comparisonName?.trim() ?? '';
  const sourceName = row.sourceName?.trim() ?? '';
  const sourceUrl = row.sourceUrl?.trim() ?? '';
  const reviewedAt = sourceReviewDate(row.reviewedAt);
  const length = centimeters(row.lengthValue, row.lengthUnit);
  const measurementType = measurement(row.lengthMeasurementType);
  if (!comparisonName || !sourceName || !isHttpUrl(sourceUrl) || !reviewedAt || !length || !measurementType) {
    return null;
  }
  const view: WeekSizeView = {
    comparisonName,
    length: {
      value: length,
      unit: 'cm',
      measurementType,
    },
    source: {
      name: sourceName,
      url: sourceUrl,
      reviewedAt,
    },
    imageKey: localImageKey(row.imageKey),
  };
  const weight = grams(row.weightValue, row.weightUnit);
  if (weight) {
    view.weight = weight;
  }
  return view;
}

export function weekSizeCardFromView(
  view: WeekSizeView | null,
  week: number,
  timing: WeekTiming,
): WeekSizeCard | null {
  if (!view || timing === 'unknown') {
    return null;
  }
  const measurementLabel = WEEK_SIZE_MEASUREMENT_LABELS[view.length.measurementType];
  const other = view.length.measurementType === 'crown_rump' ? 'baş-topuk uzunluğu' : 'baş-popo uzunluğu';
  return {
    week,
    comparisonName: view.comparisonName,
    comparisonLine: `Bebeğin bu hafta ${view.comparisonName} büyüklüğünde.`,
    lengthLine: `Yaklaşık boy: ${formatAmount(view.length.value)} cm`,
    measurementLine: `Ölçüm türü: ${measurementLabel}. ${sentence(other)} değildir.`,
    weightLine: view.weight ? `Yaklaşık ağırlık: ${formatAmount(view.weight.value)} g` : null,
    disclaimer: weekSizeDisclaimer,
    sourceLine: `Kaynak: ${view.source.name}`,
    imageKey: view.imageKey,
  };
}

export function visibleWeekSize(
  record: WeekSizeRecord | null,
  selectedWeek: number,
  timing: WeekTiming,
): WeekSizeCard | null {
  if (timing === 'unknown' || record === null || record.week !== selectedWeek || !record.isPublished) {
    return null;
  }
  return weekSizeCardFromView(publicWeekSize(storedFromRecord(record), selectedWeek), selectedWeek, timing);
}

export function sourceReviewDate(value: string | null): string | null {
  if (!value) {
    return null;
  }
  const trimmed = value.trim();
  if (parseIsoDate(trimmed)) {
    return trimmed;
  }
  const parsed = new Date(trimmed);
  if (Number.isNaN(parsed.getTime())) {
    return null;
  }
  const formatted = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Europe/Istanbul',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).format(parsed);
  return parseIsoDate(formatted) ? formatted : null;
}

function storedFromRecord(record: WeekSizeRecord): StoredWeekSize {
  return {
    week: record.week,
    status: record.isPublished ? 'published' : 'draft',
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
  };
}

function centimeters(value: number | null, unit: string | null): number | null {
  if (value === null || (unit !== 'mm' && unit !== 'cm') || !lengthUnits.includes(unit) || !positive(value)) {
    return null;
  }
  return roundMeasure(unit === 'mm' ? value / 10 : value);
}

function grams(
  value: number | null,
  unit: string | null,
): { value: number; unit: 'g' } | undefined {
  if (value === null && unit === null) {
    return undefined;
  }
  if (value === null || unit === null || !weightUnits.includes(unit as WeekSizeWeightUnit) || !positive(value)) {
    return undefined;
  }
  const weightUnit = unit as WeekSizeWeightUnit;
  const rounded = roundMeasure(weightUnit === 'kg' ? value * 1000 : value);
  if (rounded === null) {
    return undefined;
  }
  return { value: rounded, unit: 'g' };
}

function measurement(value: string | null): WeekSizeMeasurement | null {
  return WEEK_SIZE_MEASUREMENTS.includes(value as WeekSizeMeasurement)
    ? (value as WeekSizeMeasurement)
    : null;
}

function localImageKey(key: string | null): string | null {
  const trimmed = key?.trim() ?? '';
  if (!trimmed || trimmed.includes('://') || trimmed.startsWith('//')) {
    return null;
  }
  return trimmed;
}

function positive(value: number): boolean {
  return Number.isFinite(value) && value > 0;
}

function roundMeasure(value: number): number | null {
  const rounded = Math.round(value * 1000) / 1000;
  return positive(rounded) ? rounded : null;
}

function formatAmount(value: number): string {
  return (Number.isInteger(value) ? String(value) : String(value)).replace('.', ',');
}

function sentence(label: string): string {
  return label.charAt(0).toLocaleUpperCase('tr') + label.slice(1);
}
