import { careDrafts } from './daily-journey-care.js';
import { growthDrafts } from './daily-journey-growth.js';
import { spiritDrafts } from './daily-journey-spirit.js';
import { dailyJourneyLibrary, spreadWeeks, type DailyJourneyDraft } from './daily-journey.js';

const bands = {
  early: [1, 13],
  mid: [14, 27],
  late: [28, 40],
} as const;

export function journeyDrafts(): { growth: DailyJourneyDraft[]; care: DailyJourneyDraft[]; spirit: DailyJourneyDraft[] } {
  return {
    growth: growthDrafts,
    care: assignBand(careDrafts),
    spirit: assignBand(spiritDrafts),
  };
}

export function journeyNotes() {
  return dailyJourneyLibrary(journeyDrafts());
}

function assignBand(rows: Array<{ band: keyof typeof bands; title: string; body: string }>): DailyJourneyDraft[] {
  const grouped = {
    early: rows.filter((row) => row.band === 'early'),
    mid: rows.filter((row) => row.band === 'mid'),
    late: rows.filter((row) => row.band === 'late'),
  };
  return (['early', 'mid', 'late'] as const).flatMap((band) => {
    const [start, end] = bands[band];
    const weeks = spreadWeeks(start, end, grouped[band].length);
    return grouped[band].map((row, index) => ({
      week: weeks[index] ?? start,
      title: row.title,
      body: row.body,
    }));
  });
}
