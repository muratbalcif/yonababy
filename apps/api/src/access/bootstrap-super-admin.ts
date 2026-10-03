import 'dotenv/config';
import { bootstrapRefusal } from './bootstrap-guard.js';

const refusal = bootstrapRefusal({
  confirmed: process.env.ACCESS_BOOTSTRAP === 'confirm',
  email: process.env.SUPER_ADMIN_EMAIL ?? '',
  databaseUrl: process.env.DATABASE_URL ?? '',
});

if (refusal) {
  console.error(refusal);
  process.exit(1);
}

const databaseUrl = process.env.DATABASE_URL ?? '';
const email = process.env.SUPER_ADMIN_EMAIL?.trim() ?? '';
const { runBootstrap } = await import('./bootstrap-run.js');
await runBootstrap(databaseUrl, email);
