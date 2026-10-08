import type { INestApplication } from '@nestjs/common';
import { Logger, ValidationPipe, VersioningType } from '@nestjs/common';
import { ApiExceptionFilter } from './common/api-exception.filter.js';
import { RequestLoggingInterceptor } from './common/request-logging.interceptor.js';
import { requestIdMiddleware } from './common/request-id.middleware.js';

export function configureApp(
  app: INestApplication,
  corsOrigins: string[],
): void {
  app.setGlobalPrefix('api');
  app.enableVersioning({
    type: VersioningType.URI,
    defaultVersion: '1',
  });
  app.use(requestIdMiddleware);
  app.useGlobalPipes(
    new ValidationPipe({
      whitelist: true,
      forbidNonWhitelisted: true,
      transform: true,
    }),
  );
  app.useGlobalFilters(new ApiExceptionFilter());
  app.useGlobalInterceptors(new RequestLoggingInterceptor());
  const rejectedOrigins = new Set<string>();
  const corsLog = new Logger('Cors');
  app.enableCors({
    origin(
      origin: string | undefined,
      callback: (error: Error | null, allow?: boolean) => void,
    ) {
      if (isAllowedOrigin(origin, corsOrigins)) {
        callback(null, true);
        return;
      }
      if (origin && !rejectedOrigins.has(origin)) {
        rejectedOrigins.add(origin);
        corsLog.warn(`Origin is not allowed: ${origin}`);
      }
      callback(null, false);
    },
    credentials: true,
  });
  app.enableShutdownHooks();
}

export function isAllowedOrigin(origin: string | undefined, allowed: readonly string[]): boolean {
  return !origin || allowed.includes(origin);
}
