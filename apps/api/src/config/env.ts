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
  notificationJobs: boolean;
  notificationJobSecret: string;
  notificationRetentionDays: number;
  fcmProjectId: string;
  fcmClientEmail: string;
  fcmPrivateKey: string;
  ga4PropertyId: string;
  googleApplicationCredentials: string;
  cloudflareAccountId: string;
  cloudflareEmailApiToken: string;
  cloudflareEmailFrom: string;
  cloudflareEmailEnabled: boolean;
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
  requireProductionQuranCredentials(nodeEnv, source);
  requireProductionCloudflareEmail(nodeEnv, source);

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
    notificationJobs: source.NOTIFICATION_JOBS === 'true' || (nodeEnv === 'production' && source.NOTIFICATION_JOBS == null),
    notificationJobSecret: readOptionalString(source.NOTIFICATION_JOB_SECRET),
    notificationRetentionDays: readRetentionDays(source.NOTIFICATION_RETENTION_DAYS),
    fcmProjectId: readOptionalString(source.FIREBASE_PROJECT_ID) || readOptionalString(source.FCM_PROJECT_ID),
    fcmClientEmail: readOptionalString(source.FIREBASE_CLIENT_EMAIL) || readOptionalString(source.FCM_CLIENT_EMAIL),
    fcmPrivateKey: (readOptionalString(source.FIREBASE_PRIVATE_KEY) || readOptionalString(source.FCM_PRIVATE_KEY)).replace(/\\n/g, '\n'),
    ga4PropertyId: readGa4PropertyId(source.GA4_PROPERTY_ID),
    googleApplicationCredentials: readOptionalString(source.GOOGLE_APPLICATION_CREDENTIALS),
    cloudflareAccountId: readOptionalString(source.CLOUDFLARE_ACCOUNT_ID),
    cloudflareEmailApiToken: readOptionalString(source.CLOUDFLARE_EMAIL_API_TOKEN),
    cloudflareEmailFrom: readOptionalString(source.CLOUDFLARE_EMAIL_FROM),
    cloudflareEmailEnabled: source.CLOUDFLARE_EMAIL_ENABLED === 'true',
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
    NOTIFICATION_JOBS: String(env.notificationJobs),
    NOTIFICATION_JOB_SECRET: env.notificationJobSecret,
    NOTIFICATION_RETENTION_DAYS: String(env.notificationRetentionDays),
    FCM_PROJECT_ID: env.fcmProjectId,
    FCM_CLIENT_EMAIL: env.fcmClientEmail,
    FCM_PRIVATE_KEY: env.fcmPrivateKey,
    GA4_PROPERTY_ID: env.ga4PropertyId,
    GOOGLE_APPLICATION_CREDENTIALS: env.googleApplicationCredentials,
    CLOUDFLARE_ACCOUNT_ID: env.cloudflareAccountId,
    CLOUDFLARE_EMAIL_API_TOKEN: env.cloudflareEmailApiToken,
    CLOUDFLARE_EMAIL_FROM: env.cloudflareEmailFrom,
    CLOUDFLARE_EMAIL_ENABLED: String(env.cloudflareEmailEnabled),
  };
}

function readRetentionDays(value: unknown): number {
  const days = readPositiveInt(value, 90, 'NOTIFICATION_RETENTION_DAYS');
  if (days > 3650) {
    throw new Error('NOTIFICATION_RETENTION_DAYS must be at most 3650');
  }
  return days;
}

function requireProductionCloudflareEmail(nodeEnv: NodeEnv, source: Record<string, unknown>): void {
  if (nodeEnv !== 'production' || source.CLOUDFLARE_EMAIL_ENABLED !== 'true') {
    return;
  }
  if (!readOptionalString(source.CLOUDFLARE_ACCOUNT_ID)) {
    throw new Error('CLOUDFLARE_ACCOUNT_ID is required when CLOUDFLARE_EMAIL_ENABLED is true');
  }
  if (!readOptionalString(source.CLOUDFLARE_EMAIL_API_TOKEN)) {
    throw new Error('CLOUDFLARE_EMAIL_API_TOKEN is required when CLOUDFLARE_EMAIL_ENABLED is true');
  }
  if (!readOptionalString(source.CLOUDFLARE_EMAIL_FROM)) {
    throw new Error('CLOUDFLARE_EMAIL_FROM is required when CLOUDFLARE_EMAIL_ENABLED is true');
  }
}

function requireProductionQuranCredentials(nodeEnv: NodeEnv, source: Record<string, unknown>): void {
  if (nodeEnv !== 'production') {
    return;
  }
  if (!readOptionalString(source.QF_CLIENT_ID)) {
    throw new Error('QF_CLIENT_ID is required in production');
  }
  if (!readOptionalString(source.QF_CLIENT_SECRET)) {
    throw new Error('QF_CLIENT_SECRET is required in production');
  }
}

function readGa4PropertyId(value: unknown): string {
  const id = readOptionalString(value);
  if (!id) {
    return '';
  }
  if (!/^\d{4,20}$/.test(id)) {
    throw new Error('GA4_PROPERTY_ID must be a numeric property id');
  }
  return id;
}

function readOptionalString(value: unknown): string {
  return typeof value === 'string' ? value.trim() : '';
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
  const adminOrigin = 'https://admin.yonababy.com';
  if (!origins.includes(adminOrigin)) {
    origins.push(adminOrigin);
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
