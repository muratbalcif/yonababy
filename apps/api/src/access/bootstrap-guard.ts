export function bootstrapRefusal(input: {
  confirmed: boolean;
  email: string;
  databaseUrl: string;
}): string | null {
  const email = input.email.trim();
  const databaseUrl = input.databaseUrl.trim();
  const blocked = databaseUrl.includes(':5432/');
  if (!input.confirmed || !email || !databaseUrl.startsWith('postgresql://') || blocked) {
    return 'İlk super-admin ACCESS_BOOTSTRAP=confirm, SUPER_ADMIN_EMAIL ve açık DATABASE_URL ister. Yerel 5432 kapısı kullanılmaz.';
  }
  return null;
}
