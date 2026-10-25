CREATE TABLE "SpiritTheme" (
    "id" UUID NOT NULL,
    "slug" TEXT NOT NULL,
    "label" TEXT NOT NULL,
    "kind" TEXT NOT NULL,
    "active" BOOLEAN NOT NULL DEFAULT true,

    CONSTRAINT "SpiritTheme_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "SpiritTheme_slug_key" ON "SpiritTheme"("slug");

CREATE TABLE "SpiritMeta" (
    "contentId" UUID NOT NULL,
    "lineageId" UUID NOT NULL,
    "arabicText" TEXT,
    "transliteration" TEXT,
    "mealSource" TEXT,
    "surahName" TEXT,
    "surahNumber" INTEGER,
    "ayahNumber" INTEGER,
    "weekStart" INTEGER,
    "weekEnd" INTEGER,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "themeId" UUID,

    CONSTRAINT "SpiritMeta_pkey" PRIMARY KEY ("contentId")
);

CREATE INDEX "SpiritMeta_lineageId_idx" ON "SpiritMeta"("lineageId");

CREATE TABLE "ContentView" (
    "userId" UUID NOT NULL,
    "contentId" UUID NOT NULL,
    "seenAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "ContentView_pkey" PRIMARY KEY ("userId", "contentId")
);

ALTER TABLE "SpiritMeta" ADD CONSTRAINT "SpiritMeta_contentId_fkey" FOREIGN KEY ("contentId") REFERENCES "Content"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "SpiritMeta" ADD CONSTRAINT "SpiritMeta_themeId_fkey" FOREIGN KEY ("themeId") REFERENCES "SpiritTheme"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "ContentView" ADD CONSTRAINT "ContentView_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "ContentView" ADD CONSTRAINT "ContentView_contentId_fkey" FOREIGN KEY ("contentId") REFERENCES "Content"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

INSERT INTO "SpiritTheme" ("id", "slug", "label", "kind", "active") VALUES
    ('66666666-0000-4000-8000-000000000001', 'huzur', 'Huzur ve sükûnet', 'dua', true),
    ('66666666-0000-4000-8000-000000000002', 'sukur', 'Şükür', 'dua', true),
    ('66666666-0000-4000-8000-000000000003', 'sabir', 'Sabır', 'dua', true),
    ('66666666-0000-4000-8000-000000000004', 'anne-bebek', 'Anne ve bebek için dua', 'dua', true),
    ('66666666-0000-4000-8000-000000000005', 'gebelik', 'Sağlıklı bir gebelik süreci', 'dua', true),
    ('66666666-0000-4000-8000-000000000006', 'dogum-hazirlik', 'Doğum öncesi manevi hazırlık', 'dua', true),
    ('66666666-0000-4000-8000-000000000007', 'aile', 'Aile ve sevdiklerimiz için dualar', 'dua', true);
