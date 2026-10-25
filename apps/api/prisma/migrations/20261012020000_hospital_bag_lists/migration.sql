CREATE TABLE "HospitalBagTemplate" (
    "id" UUID NOT NULL,
    "code" TEXT NOT NULL,
    "titleTr" TEXT NOT NULL,
    "titleEn" TEXT NOT NULL,
    "descriptionTr" TEXT,
    "descriptionEn" TEXT,
    "sortOrder" INTEGER NOT NULL,
    "isActive" BOOLEAN NOT NULL DEFAULT true,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "HospitalBagTemplate_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "HospitalBagTemplateItem" (
    "id" UUID NOT NULL,
    "templateId" UUID NOT NULL,
    "itemId" UUID NOT NULL,
    "sortOrder" INTEGER NOT NULL,

    CONSTRAINT "HospitalBagTemplateItem_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "HospitalBagGuide" (
    "id" UUID NOT NULL,
    "code" TEXT NOT NULL,
    "titleTr" TEXT NOT NULL,
    "titleEn" TEXT NOT NULL,
    "bodyTr" TEXT NOT NULL,
    "bodyEn" TEXT NOT NULL,
    "sortOrder" INTEGER NOT NULL,
    "isActive" BOOLEAN NOT NULL DEFAULT true,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "HospitalBagGuide_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "HospitalBagTemplate_code_key" ON "HospitalBagTemplate"("code");
CREATE INDEX "HospitalBagTemplate_isActive_sortOrder_idx" ON "HospitalBagTemplate"("isActive", "sortOrder");
CREATE UNIQUE INDEX "HospitalBagTemplateItem_templateId_itemId_key" ON "HospitalBagTemplateItem"("templateId", "itemId");
CREATE INDEX "HospitalBagTemplateItem_templateId_sortOrder_idx" ON "HospitalBagTemplateItem"("templateId", "sortOrder");
CREATE UNIQUE INDEX "HospitalBagGuide_code_key" ON "HospitalBagGuide"("code");
CREATE INDEX "HospitalBagGuide_isActive_sortOrder_idx" ON "HospitalBagGuide"("isActive", "sortOrder");

ALTER TABLE "HospitalBagTemplateItem" ADD CONSTRAINT "HospitalBagTemplateItem_templateId_fkey" FOREIGN KEY ("templateId") REFERENCES "HospitalBagTemplate"("id") ON DELETE CASCADE ON UPDATE CASCADE;
ALTER TABLE "HospitalBagTemplateItem" ADD CONSTRAINT "HospitalBagTemplateItem_itemId_fkey" FOREIGN KEY ("itemId") REFERENCES "HospitalBagItem"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
