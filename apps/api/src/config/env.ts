export type NodeEnv = 'development' | 'test' | 'production';

export type ApiEnv = {
  nodeEnv: NodeEnv;
  port: number;
  databaseUrl: string;
  corsOrigins: string[];
  swaggerEnabled: boolean;
  authAccessTokenSecret: string;
  authAccessTokenTtlSeconds: number;
  authRefreshTokenTtlSeconds: number;
  googleClientIds: string[];
  argon2MemoryKib: number;
  argon2TimeCost: number;
  argon2Parallelism: number;
  loginMaxAttempts: number;
  loginWindowSeconds: number;
  authIpMaxAttempts: number;
  authIpWindowSeconds: number;
  passwordResetTtlSeconds: number;
};

export function readApiEnv(source: Record<string, unknown>): ApiEnv {
  const nodeEnv = readNodeEnv(source.NODE_ENV);
  const port = readPort(source.PORT);
  const databaseUrl = readDatabaseUrl(source.DATABASE_URL);
  const corsOrigins = readCorsOrigins(source.CORS_ORIGINS, nodeEnv);
  const swaggerEnabled = readSwaggerEnabled(nodeEnv, source.SWAGGER_ENABLED);
  const authAccessTokenSecret = readAuthSecret(
    nodeEnv,
    source.AUTH_ACCESS_TOKEN_SECRET,
  );
  const authAccessTokenTtlSeconds = readPositiveInt(
    source.AUTH_ACCESS_TOKEN_TTL_SECONDS,
    900,
    'AUTH_ACCESS_TOKEN_TTL_SECONDS',
  );
  const authRefreshTokenTtlSeconds = readPositiveInt(
    source.AUTH_REFRESH_TOKEN_TTL_SECONDS,
    2_592_000,
    'AUTH_REFRESH_TOKEN_TTL_SECONDS',
  );
  const googleClientIds = readGoogleClientIds(source.GOOGLE_CLIENT_IDS);
  const argon2MemoryKib = readPositiveInt(
    source.ARGON2_MEMORY_KIB,
    19_456,
    'ARGON2_MEMORY_KIB',
  );
  const argon2TimeCost = readPositiveInt(
    source.ARGON2_TIME_COST,
    2,
    'ARGON2_TIME_COST',
  );
  const argon2Parallelism = readPositiveInt(
    source.ARGON2_PARALLELISM,
    1,
    'ARGON2_PARALLELISM',
  );
  const loginMaxAttempts = readPositiveInt(
    source.LOGIN_MAX_ATTEMPTS,
    5,
    'LOGIN_MAX_ATTEMPTS',
  );
  const loginWindowSeconds = readPositiveInt(
    source.LOGIN_WINDOW_SECONDS,
    900,
    'LOGIN_WINDOW_SECONDS',
  );
  const authIpMaxAttempts = readPositiveInt(
    source.AUTH_IP_MAX_ATTEMPTS,
    30,
    'AUTH_IP_MAX_ATTEMPTS',
  );
  const authIpWindowSeconds = readPositiveInt(
    source.AUTH_IP_WINDOW_SECONDS,
    900,
    'AUTH_IP_WINDOW_SECONDS',
  );
  const passwordResetTtlSeconds = readPositiveInt(
    source.PASSWORD_RESET_TTL_SECONDS,
    1_800,
    'PASSWORD_RESET_TTL_SECONDS',
  );

  return {
    nodeEnv,
    port,
    databaseUrl,
    corsOrigins,
    swaggerEnabled,
    authAccessTokenSecret,
    authAccessTokenTtlSeconds,
    authRefreshTokenTtlSeconds,
    googleClientIds,
    argon2MemoryKib,
    argon2TimeCost,
    argon2Parallelism,
    loginMaxAttempts,
    loginWindowSeconds,
    authIpMaxAttempts,
    authIpWindowSeconds,
    passwordResetTtlSeconds,
  };
}

export function validateApiEnv(
  config: Record<string, unknown>,
): Record<string, unknown> {
  const env = readApiEnv(config);
  return {
    NODE_ENV: env.nodeEnv,
    PORT: String(env.port),
    DATABASE_URL: env.databaseUrl,
    CORS_ORIGINS: env.corsOrigins.join(','),
    SWAGGER_ENABLED: String(env.swaggerEnabled),
    AUTH_ACCESS_TOKEN_SECRET: env.authAccessTokenSecret,
    AUTH_ACCESS_TOKEN_TTL_SECONDS: String(env.authAccessTokenTtlSeconds),
    AUTH_REFRESH_TOKEN_TTL_SECONDS: String(env.authRefreshTokenTtlSeconds),
    GOOGLE_CLIENT_IDS: env.googleClientIds.join(','),
    ARGON2_MEMORY_KIB: String(env.argon2MemoryKib),
    ARGON2_TIME_COST: String(env.argon2TimeCost),
    ARGON2_PARALLELISM: String(env.argon2Parallelism),
    LOGIN_MAX_ATTEMPTS: String(env.loginMaxAttempts),
    LOGIN_WINDOW_SECONDS: String(env.loginWindowSeconds),
    AUTH_IP_MAX_ATTEMPTS: String(env.authIpMaxAttempts),
    AUTH_IP_WINDOW_SECONDS: String(env.authIpWindowSeconds),
    PASSWORD_RESET_TTL_SECONDS: String(env.passwordResetTtlSeconds),
  };
}

function readNodeEnv(value: unknown): NodeEnv {
  if (value === 'production' || value === 'test' || value === 'development') {
    return value;
  }
  if (value === undefined || value === '') {
    return 'development';
  }
  throw new Error('NODE_ENV must be development, test, or production');
}

function readPort(value: unknown): number {
  const raw = value === undefined || value === '' ? '3001' : String(value);
  const port = Number(raw);
  if (!Number.isInteger(port) || port < 1 || port > 65535) {
    throw new Error('PORT must be an integer between 1 and 65535');
  }
  return port;
}

function readDatabaseUrl(value: unknown): string {
  const url = String(value ?? '');
  if (!url.startsWith('postgresql://') && !url.startsWith('postgres://')) {
    throw new Error('DATABASE_URL must be a PostgreSQL connection URL');
  }
  return url;
}

export function readCorsOrigins(value: unknown, nodeEnv: NodeEnv = 'production'): string[] {
  const developmentDefault = 'http://localhost:3000,http://127.0.0.1:3000,http://localhost:8081';
  const raw =
    value === undefined || value === ''
      ? nodeEnv === 'development'
        ? developmentDefault
        : 'http://localhost:3000,http://localhost:8081'
      : String(value);
  if (raw.trim() === '*') {
    throw new Error('CORS_ORIGINS must list explicit origins');
  }
  const origins = raw
    .split(',')
    .map((origin) => origin.trim())
    .filter((origin) => origin.length > 0);
  if (origins.length === 0 || origins.includes('*')) {
    throw new Error('CORS_ORIGINS must list explicit origins');
  }
  return origins;
}

function readAuthSecret(nodeEnv: NodeEnv, value: unknown): string {
  const secret = String(value ?? '');
  if (secret.length < 32) {
    throw new Error('AUTH_ACCESS_TOKEN_SECRET must be at least 32 characters');
  }
  if (nodeEnv === 'production' && secret.includes('dev-only')) {
    throw new Error('AUTH_ACCESS_TOKEN_SECRET is a development placeholder');
  }
  return secret;
}

function readPositiveInt(
  value: unknown,
  fallback: number,
  name: string,
): number {
  if (value === undefined || value === '') {
    return fallback;
  }
  const parsed = Number(value);
  if (!Number.isInteger(parsed) || parsed < 1) {
    throw new Error(`${name} must be a positive integer`);
  }
  return parsed;
}

function readGoogleClientIds(value: unknown): string[] {
  if (value === undefined || value === '') {
    return [];
  }
  return String(value)
    .split(',')
    .map((item) => item.trim())
    .filter((item) => item.length > 0);
}

function readSwaggerEnabled(nodeEnv: NodeEnv, value: unknown): boolean {
  if (value === 'true' || value === true) {
    return true;
  }
  if (value === 'false' || value === false) {
    return false;
  }
  return nodeEnv !== 'production';
}
