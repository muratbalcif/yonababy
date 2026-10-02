export function getPublicApiBaseUrl(): string {
  const value = process.env.NEXT_PUBLIC_API_URL;
  if (!value) {
    return '';
  }
  return value.replace(/\/$/, '');
}
