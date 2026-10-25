export type GuideWindow = {
  slug: string;
  minPregnancyDay: number | null;
  maxPregnancyDay: number | null;
  sortOrder: number;
};

const DANGER_SLUG = 'gebelikte-dikkat-belirtileri';

export function containsPregnancyDay(day: number | null, min: number | null, max: number | null): boolean {
  if (day == null || min == null || max == null) {
    return false;
  }
  return day >= min && day <= max;
}

function width(item: GuideWindow): number {
  if (item.minPregnancyDay == null || item.maxPregnancyDay == null) {
    return Number.MAX_SAFE_INTEGER;
  }
  return item.maxPregnancyDay - item.minPregnancyDay;
}

export function rankForPregnancyDay<T extends GuideWindow>(day: number | null, articles: T[]): Array<T & { forYourWeek: boolean }> {
  if (day == null) {
    return [...articles]
      .sort((left, right) => left.sortOrder - right.sortOrder)
      .slice(0, 5)
      .map((item) => ({ ...item, forYourWeek: false }));
  }
  const matched = articles
    .filter((item) => containsPregnancyDay(day, item.minPregnancyDay, item.maxPregnancyDay))
    .sort((left, right) => width(left) - width(right) || left.sortOrder - right.sortOrder);
  const picked = matched.slice(0, 4);
  const danger = articles.find((item) => item.slug === DANGER_SLUG);
  if (danger && !picked.some((item) => item.slug === danger.slug)) {
    picked.push(danger);
  }
  return picked.map((item) => ({
    ...item,
    forYourWeek: containsPregnancyDay(day, item.minPregnancyDay, item.maxPregnancyDay),
  }));
}
