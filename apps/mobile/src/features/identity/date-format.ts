const months = [
  'Ocak',
  'Şubat',
  'Mart',
  'Nisan',
  'Mayıs',
  'Haziran',
  'Temmuz',
  'Ağustos',
  'Eylül',
  'Ekim',
  'Kasım',
  'Aralık',
] as const;

export type ChosenDate = {
  year: number;
  month: number;
  day: number;
};

export function formatChosenDate(date: ChosenDate) {
  return `${date.day} ${months[date.month - 1]} ${date.year}`;
}

export function daysInMonth(year: number, month: number) {
  return new Date(year, month, 0).getDate();
}

export function mondayOffset(year: number, month: number) {
  const sundayFirst = new Date(year, month - 1, 1).getDay();
  return (sundayFirst + 6) % 7;
}

export function isAfterDate(date: ChosenDate, limit: ChosenDate) {
  if (date.year !== limit.year) {
    return date.year > limit.year;
  }
  if (date.month !== limit.month) {
    return date.month > limit.month;
  }
  return date.day > limit.day;
}
