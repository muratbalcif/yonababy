export const weekDevelopmentType = 'week_development';
export const weekSizeType = 'week_size';

export function publishedContentRow<T extends {
  type: string;
  status: string;
  week: number;
  version: number;
}>(rows: readonly T[], week: number, type: string): T | null {
  return (
    rows
      .filter((row) => row.week === week && row.status === 'published' && row.type === type)
      .sort((left, right) => right.version - left.version)[0] ?? null
  );
}
