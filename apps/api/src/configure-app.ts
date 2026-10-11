import type { INestApplication } from '@nestjs/common';
import { Logger, ValidationPipe, VersioningType } from '@nestjs/common';
import { raw, type NextFunction, type Request, type Response } from 'express';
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
  app.use('/api/v1/journal', diaryImageParser(8_388_608));
  app.use('/api/v1/prenatal-tests', prenatalUploadParser(8_388_608));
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

export function prenatalUploadParser(maxBytes: number) {
  const parser = raw({ type: ['image/jpeg', 'image/png', 'application/pdf'], limit: maxBytes });
  return (request: Request, response: Response, next: NextFunction) => {
    if (request.method !== 'POST' || !request.path.endsWith('/attachments')) {
      next();
      return;
    }
    parser(request, response, next);
  };
}

export function diaryImageParser(maxBytes: number) {
  const parser = raw({ type: ['image/jpeg', 'image/png', 'image/webp'], limit: maxBytes });
  return (request: Request, response: Response, next: NextFunction) => {
    if (request.method !== 'POST' || !request.path.endsWith('/media')) {
      next();
      return;
    }
    parser(request, response, next);
  };
}

export function isAllowedOrigin(origin: string | undefined, allowed: readonly string[]): boolean {
  return !origin || allowed.includes(origin);
}
