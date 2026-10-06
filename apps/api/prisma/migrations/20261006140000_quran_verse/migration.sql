CREATE TABLE "QuranVerse" (
    "id" UUID NOT NULL,
    "verseKey" TEXT NOT NULL,
    "chapterNumber" INTEGER NOT NULL,
    "verseNumber" INTEGER NOT NULL,
    "chapterName" TEXT,
    "arabicText" TEXT NOT NULL,
    "translationText" TEXT NOT NULL,
    "translationId" INTEGER NOT NULL,
    "translationName" TEXT NOT NULL,
    "source" TEXT NOT NULL DEFAULT 'quran-foundation',
    "sourceVersion" TEXT,
    "rawPayload" JSONB,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "QuranVerse_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "QuranVerse_verseKey_key" ON "QuranVerse"("verseKey");

CREATE INDEX "QuranVerse_chapterNumber_verseNumber_idx" ON "QuranVerse"("chapterNumber", "verseNumber");

ALTER TABLE "SpiritMeta" ADD COLUMN "quranVerseId" UUID;

CREATE INDEX "SpiritMeta_quranVerseId_idx" ON "SpiritMeta"("quranVerseId");

ALTER TABLE "SpiritMeta" ADD CONSTRAINT "SpiritMeta_quranVerseId_fkey" FOREIGN KEY ("quranVerseId") REFERENCES "QuranVerse"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
