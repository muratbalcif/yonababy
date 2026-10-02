-- Haftalık gelişim notu mevcut Content satırına bağlanır. Yeni tablo açılmaz.
ALTER TABLE "Content" ADD COLUMN "week" INTEGER,
ADD COLUMN "summary" TEXT,
ADD COLUMN "babyDevelopment" TEXT,
ADD COLUMN "motherChanges" TEXT,
ADD COLUMN "reviewedAt" TIMESTAMP(3);

CREATE INDEX "Content_week_status_idx" ON "Content"("week", "status");

ALTER TABLE "ContentSource" ADD COLUMN "title" TEXT,
ADD COLUMN "url" TEXT,
ADD COLUMN "organization" TEXT;
