ALTER TABLE "SpiritMeta" ADD COLUMN "turkishTranslationStatus" TEXT NOT NULL DEFAULT 'NONE';
ALTER TABLE "SpiritMeta" ADD COLUMN "turkishTranslatedAt" TIMESTAMP(3);
ALTER TABLE "SpiritMeta" ADD COLUMN "turkishReviewedAt" TIMESTAMP(3);
ALTER TABLE "SpiritMeta" ADD COLUMN "turkishReviewedBy" UUID;
ALTER TABLE "SpiritMeta" ADD COLUMN "translationVersion" INTEGER NOT NULL DEFAULT 0;
ALTER TABLE "SpiritMeta" ADD COLUMN "sourceHash" TEXT;
ALTER TABLE "SpiritMeta" ADD COLUMN "turkishTranslationModel" TEXT;
ALTER TABLE "SpiritMeta" ADD COLUMN "previousTurkishText" TEXT;
ALTER TABLE "SpiritMeta" ADD COLUMN "turkishTranslationWarnings" TEXT;

CREATE INDEX "SpiritMeta_turkishTranslationStatus_idx" ON "SpiritMeta"("turkishTranslationStatus");

CREATE TABLE "HadithTranslationJob" (
    "id" UUID NOT NULL,
    "status" TEXT NOT NULL,
    "total" INTEGER NOT NULL DEFAULT 0,
    "processed" INTEGER NOT NULL DEFAULT 0,
    "translated" INTEGER NOT NULL DEFAULT 0,
    "skipped" INTEGER NOT NULL DEFAULT 0,
    "failed" INTEGER NOT NULL DEFAULT 0,
    "retryCount" INTEGER NOT NULL DEFAULT 0,
    "batchSize" INTEGER NOT NULL DEFAULT 25,
    "concurrency" INTEGER NOT NULL DEFAULT 2,
    "itemLimit" INTEGER NOT NULL DEFAULT 500,
    "totalInputTokens" INTEGER NOT NULL DEFAULT 0,
    "totalOutputTokens" INTEGER NOT NULL DEFAULT 0,
    "estimatedCost" DOUBLE PRECISION NOT NULL DEFAULT 0,
    "startedAt" TIMESTAMP(3),
    "finishedAt" TIMESTAMP(3),
    "lastError" TEXT,
    "targetId" UUID,
    "createdBy" UUID NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "HadithTranslationJob_pkey" PRIMARY KEY ("id")
);

CREATE INDEX "HadithTranslationJob_status_updatedAt_idx" ON "HadithTranslationJob"("status", "updatedAt");

CREATE UNIQUE INDEX "HadithTranslationJob_single_active" ON "HadithTranslationJob" ((1)) WHERE "status" IN ('QUEUED', 'RUNNING');
