import { defineConfig } from 'vitest/config';
import tsconfigPaths from 'vite-tsconfig-paths';

export default defineConfig({
  plugins: [tsconfigPaths()],
  test: {
    globals: true,
    root: './',
    include: ['**/*.e2e-spec.ts'],
    env: {
      NODE_ENV: 'test',
      DATABASE_URL: 'postgresql://yonababy:yonababy@localhost:5432/yonababy?schema=public',
      CORS_ORIGINS: 'http://localhost:3000',
      SWAGGER_ENABLED: 'false',
      AUTH_ACCESS_TOKEN_SECRET: 'test-only-access-token-secret-32chars-min',
      AUTH_ACCESS_TOKEN_TTL_SECONDS: '900',
      AUTH_REFRESH_TOKEN_TTL_SECONDS: '2592000',
      GOOGLE_CLIENT_IDS: '',
      ARGON2_MEMORY_KIB: '8192',
      ARGON2_TIME_COST: '1',
      ARGON2_PARALLELISM: '1',
      LOGIN_MAX_ATTEMPTS: '5',
      LOGIN_WINDOW_SECONDS: '900',
      AUTH_IP_MAX_ATTEMPTS: '1000',
      AUTH_IP_WINDOW_SECONDS: '900',
    },
  },
});
