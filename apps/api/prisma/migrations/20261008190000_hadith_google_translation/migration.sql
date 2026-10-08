ALTER TABLE "SpiritMeta" ADD COLUMN "translationSourceLanguage" TEXT;
ALTER TABLE "SpiritMeta" ADD COLUMN "translationTargetLanguage" TEXT;

ALTER TABLE "HadithTranslationJob" ADD COLUMN "fallback" INTEGER NOT NULL DEFAULT 0;
ALTER TABLE "HadithTranslationJob" ALTER COLUMN "batchSize" SET DEFAULT 50;
