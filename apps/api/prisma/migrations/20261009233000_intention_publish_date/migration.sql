ALTER TABLE "SpiritMeta" ADD COLUMN "publishDate" DATE;

CREATE INDEX "SpiritMeta_purpose_publishDate_idx" ON "SpiritMeta"("purpose", "publishDate");
