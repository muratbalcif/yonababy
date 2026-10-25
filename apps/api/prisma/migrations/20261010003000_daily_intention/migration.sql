ALTER TABLE "SpiritMeta" ADD COLUMN IF NOT EXISTS "publishDate" DATE;

CREATE INDEX IF NOT EXISTS "SpiritMeta_purpose_publishDate_idx" ON "SpiritMeta"("purpose", "publishDate");

CREATE TABLE "DailyIntention" (
    "id" UUID NOT NULL,
    "title" TEXT NOT NULL,
    "text" TEXT NOT NULL,
    "publishDate" DATE,
    "status" TEXT NOT NULL,
    "priority" INTEGER NOT NULL DEFAULT 0,
    "source" TEXT,
    "createdById" UUID,
    "updatedById" UUID,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "DailyIntention_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "DailyIntentionAssignment" (
    "id" UUID NOT NULL,
    "userId" UUID NOT NULL,
    "localDate" DATE NOT NULL,
    "intentionId" UUID NOT NULL,

    CONSTRAINT "DailyIntentionAssignment_pkey" PRIMARY KEY ("id")
);

CREATE INDEX "DailyIntention_status_publishDate_idx" ON "DailyIntention"("status", "publishDate");

CREATE INDEX "DailyIntention_publishDate_idx" ON "DailyIntention"("publishDate");

ALTER TABLE "DailyIntention" ADD CONSTRAINT "DailyIntention_title_text_not_blank" CHECK (btrim("title") <> '' AND btrim("text") <> '');

CREATE UNIQUE INDEX "DailyIntentionAssignment_userId_localDate_key" ON "DailyIntentionAssignment"("userId", "localDate");

ALTER TABLE "DailyIntention" ADD CONSTRAINT "DailyIntention_createdById_fkey" FOREIGN KEY ("createdById") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE "DailyIntention" ADD CONSTRAINT "DailyIntention_updatedById_fkey" FOREIGN KEY ("updatedById") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE "DailyIntentionAssignment" ADD CONSTRAINT "DailyIntentionAssignment_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE "DailyIntentionAssignment" ADD CONSTRAINT "DailyIntentionAssignment_intentionId_fkey" FOREIGN KEY ("intentionId") REFERENCES "DailyIntention"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

INSERT INTO "DailyIntention" ("id", "title", "text", "publishDate", "status", "priority", "source", "createdById", "updatedById", "createdAt", "updatedAt")
SELECT
    c.id,
    btrim(c.title),
    btrim(c.body),
    m."publishDate",
    c.status,
    COALESCE(m.priority, 0),
    (
        SELECT COALESCE(NULLIF(btrim(s.title), ''), NULLIF(btrim(s.reference), ''))
        FROM "ContentSource" s
        WHERE s."contentId" = c.id
        ORDER BY s.id
        LIMIT 1
    ),
    c."authorId",
    NULL,
    COALESCE(m."createdAt", c."updatedAt"),
    c."updatedAt"
FROM "Content" c
JOIN "SpiritMeta" m ON m."contentId" = c.id
WHERE m.purpose = 'intention'
  AND btrim(c.title) <> ''
  AND btrim(c.body) <> ''
  AND btrim(c.status) <> ''
ON CONFLICT ("id") DO NOTHING;
