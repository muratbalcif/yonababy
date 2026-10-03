import { describe, expect, it } from 'vitest';
import { bootstrapRefusal } from './bootstrap-guard.js';

const message = 'İlk super-admin ACCESS_BOOTSTRAP=confirm, SUPER_ADMIN_EMAIL ve açık DATABASE_URL ister. Yerel 5432 kapısı kullanılmaz.';

describe('bootstrap guard', () => {
  it('refuses port 5432, a missing confirmation and a missing email', () => {
    expect(bootstrapRefusal({
      confirmed: true,
      email: 'not-used@example.com',
      databaseUrl: 'postgresql://yonababy:yonababy@127.0.0.1:5432/yonababy',
    })).toBe(message);
    expect(bootstrapRefusal({
      confirmed: false,
      email: 'not-used@example.com',
      databaseUrl: 'postgresql://yonababy:yonababy@127.0.0.1:55432/yonababy',
    })).toBe(message);
    expect(bootstrapRefusal({
      confirmed: true,
      email: ' ',
      databaseUrl: 'postgresql://yonababy:yonababy@127.0.0.1:55432/yonababy',
    })).toBe(message);
  });

  it('allows a confirmed test database without assigning a role', () => {
    expect(bootstrapRefusal({
      confirmed: true,
      email: 'not-used@example.com',
      databaseUrl: 'postgresql://yonababy:yonababy@127.0.0.1:55432/yonababy',
    })).toBeNull();
  });
});
