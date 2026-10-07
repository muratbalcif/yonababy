export function relativeTime(value: string): string {
  const minutes = Math.round((Date.now() - new Date(value).getTime()) / 60_000);
  if (minutes < 1) {
    return 'az önce';
  }
  if (minutes < 60) {
    return `${minutes} dk önce`;
  }
  const hours = Math.round(minutes / 60);
  if (hours < 48) {
    return `${hours} sa önce`;
  }
  return new Date(value).toLocaleString('tr-TR');
}
