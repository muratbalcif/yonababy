ALTER TABLE "DailyContent" ADD COLUMN "category" TEXT NOT NULL DEFAULT 'message';
ALTER TABLE "DailyContent" ADD COLUMN "weekStart" INTEGER;
ALTER TABLE "DailyContent" ADD COLUMN "weekEnd" INTEGER;
ALTER TABLE "DailyContent" ADD COLUMN "dayStart" INTEGER;
ALTER TABLE "DailyContent" ADD COLUMN "dayEnd" INTEGER;
ALTER TABLE "DailyContent" ADD COLUMN "priority" INTEGER NOT NULL DEFAULT 0;

CREATE INDEX "DailyContent_publishDate_category_idx" ON "DailyContent"("publishDate", "category");
