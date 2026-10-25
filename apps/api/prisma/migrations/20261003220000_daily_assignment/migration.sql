CREATE TABLE "DailyAssignment" (
    "id" UUID NOT NULL,
    "userId" UUID NOT NULL,
    "localDate" DATE NOT NULL,
    "purpose" TEXT NOT NULL,
    "slotId" UUID NOT NULL,

    CONSTRAINT "DailyAssignment_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "DailyAssignment_userId_localDate_purpose_key" ON "DailyAssignment"("userId", "localDate", "purpose");

ALTER TABLE "DailyAssignment" ADD CONSTRAINT "DailyAssignment_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "DailyAssignment" ADD CONSTRAINT "DailyAssignment_slotId_fkey" FOREIGN KEY ("slotId") REFERENCES "DailyContent"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

INSERT INTO "Content" ("id", "title", "body", "type", "status", "version", "summary", "publishedAt", "updatedAt")
VALUES (
    '55555555-0000-4000-8000-000000000010',
    'Bugünün notu',
    'Bugün için ayrıca bir yayın seçilmedi. Gebelik haftan ana sayfada duruyor.',
    'daily',
    'published',
    1,
    'Genel karşılama',
    TIMESTAMP '2020-01-01T00:00:00Z',
    TIMESTAMP '2020-01-01T00:00:00Z'
);

INSERT INTO "DailyContent" ("id", "contentId", "publishDate", "category", "priority")
VALUES (
    '55555555-0000-4000-8000-000000000001',
    '55555555-0000-4000-8000-000000000010',
    DATE '2020-01-01',
    'general',
    0
);
