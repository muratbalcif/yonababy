import { NestFactory } from '@nestjs/core';
import { ConfigService } from '@nestjs/config';
import { DocumentBuilder, SwaggerModule } from '@nestjs/swagger';
import { AppModule } from './app.module.js';
import { configureApp } from './configure-app.js';

async function bootstrap(): Promise<void> {
  const app = await NestFactory.create(AppModule);
  const config = app.get(ConfigService);
  const corsOrigins = String(config.getOrThrow<string>('CORS_ORIGINS')).split(
    ',',
  );
  configureApp(app, corsOrigins);

  if (config.get<string>('SWAGGER_ENABLED') === 'true') {
    const document = SwaggerModule.createDocument(
      app,
      new DocumentBuilder()
        .setTitle('yonababy API')
        .setDescription('yonababy REST API')
        .setVersion('1')
        .build(),
    );
    SwaggerModule.setup('docs', app, document);
  }

  await app.listen(Number(config.getOrThrow<string>('PORT')));
}

await bootstrap();
