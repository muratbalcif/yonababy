ALTER TABLE "JournalMedia" ADD COLUMN "mimeType" TEXT;
ALTER TABLE "JournalMedia" ADD COLUMN "sizeBytes" INTEGER;
ALTER TABLE "JournalMedia" ADD COLUMN "width" INTEGER;
ALTER TABLE "JournalMedia" ADD COLUMN "height" INTEGER;
ALTER TABLE "JournalMedia" ADD COLUMN "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE "JournalMedia" ADD COLUMN "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE "JournalMedia" ADD COLUMN "deletedAt" TIMESTAMP(3);

CREATE UNIQUE INDEX "JournalMedia_storageKey_key" ON "JournalMedia"("storageKey");

CREATE INDEX "JournalMedia_entryId_idx" ON "JournalMedia"("entryId");
