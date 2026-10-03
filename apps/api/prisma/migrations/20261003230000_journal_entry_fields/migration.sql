ALTER TABLE "JournalEntry" ALTER COLUMN "title" DROP NOT NULL;
ALTER TABLE "JournalEntry" ADD COLUMN "entryDate" DATE;
UPDATE "JournalEntry" SET "entryDate" = ("createdAt" AT TIME ZONE 'UTC')::date WHERE "entryDate" IS NULL;
ALTER TABLE "JournalEntry" ALTER COLUMN "entryDate" SET NOT NULL;
ALTER TABLE "JournalEntry" ADD COLUMN "pregnancyWeek" INTEGER;
ALTER TABLE "JournalEntry" ADD COLUMN "entryType" TEXT NOT NULL DEFAULT 'note';
ALTER TABLE "JournalEntry" ADD COLUMN "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP;
CREATE INDEX "JournalEntry_userId_entryDate_idx" ON "JournalEntry"("userId", "entryDate");
