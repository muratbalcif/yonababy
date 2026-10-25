ALTER TABLE "SpiritMeta" ADD COLUMN "englishText" TEXT,
ADD COLUMN "chapterNumber" TEXT,
ADD COLUMN "narrator" TEXT,
ADD COLUMN "grade" TEXT,
ADD COLUMN "gradeDetails" JSONB,
ADD COLUMN "turkishTranslator" TEXT,
ADD COLUMN "translationSource" TEXT,
ADD COLUMN "translationNote" TEXT,
ADD COLUMN "verifiedAt" TIMESTAMP(3),
ADD COLUMN "verificationNote" TEXT;

CREATE TABLE "HadithAyahLink" (
    "id" UUID NOT NULL,
    "contentId" UUID NOT NULL,
    "ayahKey" TEXT NOT NULL,
    "source" TEXT,
    "sourceRef" TEXT,
    "quranVerseId" UUID,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "HadithAyahLink_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "HadithAyahLink_contentId_ayahKey_key" ON "HadithAyahLink"("contentId", "ayahKey");
CREATE INDEX "HadithAyahLink_ayahKey_idx" ON "HadithAyahLink"("ayahKey");

ALTER TABLE "HadithAyahLink" ADD CONSTRAINT "HadithAyahLink_contentId_fkey" FOREIGN KEY ("contentId") REFERENCES "Content"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "HadithAyahLink" ADD CONSTRAINT "HadithAyahLink_quranVerseId_fkey" FOREIGN KEY ("quranVerseId") REFERENCES "QuranVerse"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

INSERT INTO "SpiritTheme" ("id", "slug", "label", "kind", "active")
SELECT gen_random_uuid(), seed.slug, seed.label, 'hadis', true
FROM (VALUES
  ('sabir', 'Sabır'),
  ('sukur', 'Şükür'),
  ('dua', 'Dua'),
  ('huzur', 'Huzur'),
  ('merhamet', 'Merhamet'),
  ('aile', 'Aile'),
  ('anne-babalik', 'Anne babalık'),
  ('cocuk', 'Çocuk'),
  ('guzel-ahlak', 'Güzel ahlak'),
  ('ibadet', 'İbadet'),
  ('umut', 'Umut'),
  ('tefekkur', 'Tefekkür'),
  ('sikinti-imtihan', 'Sıkıntı ve imtihan'),
  ('kalp', 'Kalp'),
  ('tovbe', 'Tövbe'),
  ('sevgi', 'Sevgi'),
  ('yardimlasma', 'Yardımlaşma'),
  ('magfiret', 'Mağfiret')
) AS seed(slug, label)
WHERE NOT EXISTS (SELECT 1 FROM "SpiritTheme" WHERE "slug" = seed.slug);
