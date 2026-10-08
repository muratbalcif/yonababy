ALTER TABLE "SpiritMeta" ADD COLUMN "provider" TEXT,
ADD COLUMN "providerId" TEXT,
ADD COLUMN "collection" TEXT,
ADD COLUMN "bookNumber" TEXT,
ADD COLUMN "chapterId" TEXT,
ADD COLUMN "chapterTitle" TEXT,
ADD COLUMN "hadithNumber" TEXT,
ADD COLUMN "textLanguage" TEXT,
ADD COLUMN "providerSyncedAt" TIMESTAMP(3);

CREATE UNIQUE INDEX "SpiritMeta_provider_providerId_key" ON "SpiritMeta"("provider", "providerId");
CREATE INDEX "SpiritMeta_surahNumber_ayahNumber_idx" ON "SpiritMeta"("surahNumber", "ayahNumber");
