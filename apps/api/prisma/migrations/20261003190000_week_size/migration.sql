-- Haftalık boyut alanları yalnızca week_size satırlarında kullanılır.
-- Mevcut satırlar null kalır. Gelişim notu sütunları değişmez.
ALTER TABLE "Content" ADD COLUMN "comparisonName" TEXT,
ADD COLUMN "lengthValue" DECIMAL(8,2),
ADD COLUMN "lengthUnit" TEXT,
ADD COLUMN "lengthMeasurementType" TEXT,
ADD COLUMN "weightValue" DECIMAL(8,2),
ADD COLUMN "weightUnit" TEXT,
ADD COLUMN "imageKey" TEXT;

ALTER TABLE "Content" ADD CONSTRAINT "Content_length_unit_check"
CHECK ("lengthUnit" IS NULL OR "lengthUnit" IN ('mm', 'cm'));

ALTER TABLE "Content" ADD CONSTRAINT "Content_length_measurement_check"
CHECK ("lengthMeasurementType" IS NULL OR "lengthMeasurementType" IN ('crown_rump', 'crown_heel'));

ALTER TABLE "Content" ADD CONSTRAINT "Content_length_positive_check"
CHECK ("lengthValue" IS NULL OR "lengthValue" > 0);

ALTER TABLE "Content" ADD CONSTRAINT "Content_weight_unit_check"
CHECK ("weightUnit" IS NULL OR "weightUnit" IN ('g', 'kg'));

ALTER TABLE "Content" ADD CONSTRAINT "Content_weight_pair_check"
CHECK (
  ("weightValue" IS NULL AND "weightUnit" IS NULL)
  OR ("weightValue" IS NOT NULL AND "weightUnit" IS NOT NULL)
);

ALTER TABLE "Content" ADD CONSTRAINT "Content_weight_positive_check"
CHECK ("weightValue" IS NULL OR "weightValue" > 0);

ALTER TABLE "Content" ADD CONSTRAINT "Content_image_key_check"
CHECK (
  "imageKey" IS NULL
  OR ("imageKey" NOT LIKE '%://%' AND "imageKey" NOT LIKE '//%')
);
