import type { INestApplication } from '@nestjs/common';
import { ValidationPipe, VersioningType } from '@nestjs/common';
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
  app.enableCors({
    origin(
      origin: string | undefined,
      callback: (error: Error | null, allow?: boolean) => void,
    ) {
      if (isAllowedOrigin(origin, corsOrigins)) {
        callback(null, true);
        return;
      }
      callback(new Error('Origin is not allowed'), false);
    },
    credentials: true,
  });
  app.enableShutdownHooks();
}

export function isAllowedOrigin(origin: string | undefined, allowed: readonly string[]): boolean {
  return !origin || allowed.includes(origin);
}
