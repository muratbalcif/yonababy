CREATE TABLE "HospitalBagCategory" (
    "id" UUID NOT NULL,
    "code" TEXT NOT NULL,
    "nameTr" TEXT NOT NULL,
    "nameEn" TEXT NOT NULL,
    "descriptionTr" TEXT,
    "descriptionEn" TEXT,
    "icon" TEXT,
    "sortOrder" INTEGER NOT NULL,
    "isActive" BOOLEAN NOT NULL DEFAULT true,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "HospitalBagCategory_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "HospitalBagItem" (
    "id" UUID NOT NULL,
    "categoryId" UUID NOT NULL,
    "code" TEXT NOT NULL,
    "nameTr" TEXT NOT NULL,
    "nameEn" TEXT NOT NULL,
    "descriptionTr" TEXT,
    "descriptionEn" TEXT,
    "quantity" INTEGER NOT NULL,
    "unit" TEXT,
    "priority" TEXT NOT NULL,
    "sortOrder" INTEGER NOT NULL,
    "isActive" BOOLEAN NOT NULL DEFAULT true,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "HospitalBagItem_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "UserHospitalBagItem" (
    "id" UUID NOT NULL,
    "userId" UUID NOT NULL,
    "pregnancyId" UUID,
    "templateItemId" UUID,
    "categoryId" UUID NOT NULL,
    "customName" TEXT,
    "customQuantity" INTEGER,
    "status" TEXT NOT NULL,
    "note" TEXT,
    "removed" BOOLEAN NOT NULL DEFAULT false,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "UserHospitalBagItem_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "HospitalBagCategory_code_key" ON "HospitalBagCategory"("code");
CREATE INDEX "HospitalBagCategory_isActive_sortOrder_idx" ON "HospitalBagCategory"("isActive", "sortOrder");
CREATE UNIQUE INDEX "HospitalBagItem_code_key" ON "HospitalBagItem"("code");
CREATE INDEX "HospitalBagItem_categoryId_sortOrder_idx" ON "HospitalBagItem"("categoryId", "sortOrder");
CREATE INDEX "HospitalBagItem_isActive_idx" ON "HospitalBagItem"("isActive");
CREATE INDEX "UserHospitalBagItem_userId_pregnancyId_idx" ON "UserHospitalBagItem"("userId", "pregnancyId");
CREATE INDEX "UserHospitalBagItem_userId_templateItemId_idx" ON "UserHospitalBagItem"("userId", "templateItemId");
CREATE INDEX "UserHospitalBagItem_categoryId_idx" ON "UserHospitalBagItem"("categoryId");
CREATE UNIQUE INDEX "UserHospitalBagItem_scope_template_key" ON "UserHospitalBagItem" ("userId", COALESCE("pregnancyId", '00000000-0000-0000-0000-000000000000'::uuid), "templateItemId") WHERE "templateItemId" IS NOT NULL;

ALTER TABLE "HospitalBagItem" ADD CONSTRAINT "HospitalBagItem_categoryId_fkey" FOREIGN KEY ("categoryId") REFERENCES "HospitalBagCategory"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "UserHospitalBagItem" ADD CONSTRAINT "UserHospitalBagItem_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "UserHospitalBagItem" ADD CONSTRAINT "UserHospitalBagItem_pregnancyId_fkey" FOREIGN KEY ("pregnancyId") REFERENCES "Pregnancy"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "UserHospitalBagItem" ADD CONSTRAINT "UserHospitalBagItem_templateItemId_fkey" FOREIGN KEY ("templateItemId") REFERENCES "HospitalBagItem"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "UserHospitalBagItem" ADD CONSTRAINT "UserHospitalBagItem_categoryId_fkey" FOREIGN KEY ("categoryId") REFERENCES "HospitalBagCategory"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE "HospitalBagItem" ADD CONSTRAINT "HospitalBagItem_quantity_check" CHECK ("quantity" >= 0 AND "quantity" <= 99);
ALTER TABLE "HospitalBagItem" ADD CONSTRAINT "HospitalBagItem_priority_check" CHECK ("priority" IN ('ESSENTIAL', 'RECOMMENDED', 'OPTIONAL'));
ALTER TABLE "UserHospitalBagItem" ADD CONSTRAINT "UserHospitalBagItem_status_check" CHECK ("status" IN ('NOT_STARTED', 'TO_BUY', 'READY', 'PACKED'));
ALTER TABLE "UserHospitalBagItem" ADD CONSTRAINT "UserHospitalBagItem_quantity_check" CHECK ("customQuantity" IS NULL OR ("customQuantity" >= 0 AND "customQuantity" <= 99));
ALTER TABLE "UserHospitalBagItem" ADD CONSTRAINT "UserHospitalBagItem_shape_check" CHECK (
    ("templateItemId" IS NOT NULL AND "customName" IS NULL)
    OR ("templateItemId" IS NULL AND "customName" IS NOT NULL AND char_length(btrim("customName")) BETWEEN 1 AND 80)
);
