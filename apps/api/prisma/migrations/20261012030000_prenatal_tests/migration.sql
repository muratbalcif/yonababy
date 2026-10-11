CREATE TABLE "PrenatalTestDefinition" (
    "id" UUID NOT NULL,
    "code" TEXT NOT NULL,
    "titleTr" TEXT NOT NULL,
    "titleEn" TEXT NOT NULL,
    "descriptionTr" TEXT,
    "descriptionEn" TEXT,
    "startDay" INTEGER,
    "endDay" INTEGER,
    "category" TEXT NOT NULL,
    "testKind" TEXT NOT NULL,
    "recommendationType" TEXT NOT NULL,
    "screeningGroup" TEXT,
    "sourceName" TEXT NOT NULL,
    "sourceUrl" TEXT NOT NULL,
    "guidelineVersion" TEXT NOT NULL,
    "isActive" BOOLEAN NOT NULL DEFAULT true,
    "sortOrder" INTEGER NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "PrenatalTestDefinition_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "PrenatalTestDefinition_code_key" ON "PrenatalTestDefinition"("code");
CREATE INDEX "PrenatalTestDefinition_active_sort_idx" ON "PrenatalTestDefinition"("isActive", "sortOrder");

CREATE TABLE "UserPrenatalTest" (
    "id" UUID NOT NULL,
    "userId" UUID NOT NULL,
    "pregnancyId" UUID,
    "definitionId" UUID,
    "customTitle" TEXT,
    "status" TEXT NOT NULL,
    "appointmentAt" TIMESTAMP(3),
    "completedAt" TIMESTAMP(3),
    "doctorName" TEXT,
    "hospitalName" TEXT,
    "notes" TEXT,
    "reminderEnabled" BOOLEAN NOT NULL DEFAULT false,
    "reminderAt" TIMESTAMP(3),
    "reminderSentAt" TIMESTAMP(3),
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "UserPrenatalTest_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "PrenatalTestAttachment" (
    "id" UUID NOT NULL,
    "userTestId" UUID NOT NULL,
    "storageKey" TEXT NOT NULL,
    "originalFileName" TEXT NOT NULL,
    "mimeType" TEXT NOT NULL,
    "size" INTEGER NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "PrenatalTestAttachment_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "PrenatalTestAttachment_storageKey_key" ON "PrenatalTestAttachment"("storageKey");
CREATE INDEX "PrenatalTestAttachment_userTestId_idx" ON "PrenatalTestAttachment"("userTestId");
CREATE INDEX "UserPrenatalTest_user_pregnancy_idx" ON "UserPrenatalTest"("userId", "pregnancyId");
CREATE INDEX "UserPrenatalTest_user_definition_idx" ON "UserPrenatalTest"("userId", "definitionId");
CREATE INDEX "UserPrenatalTest_reminder_idx" ON "UserPrenatalTest"("reminderEnabled", "reminderAt");
CREATE UNIQUE INDEX "UserPrenatalTest_scope_definition_key" ON "UserPrenatalTest" ("userId", COALESCE("pregnancyId", '00000000-0000-0000-0000-000000000000'::uuid), "definitionId") WHERE "definitionId" IS NOT NULL;

ALTER TABLE "UserPrenatalTest" ADD CONSTRAINT "UserPrenatalTest_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "UserPrenatalTest" ADD CONSTRAINT "UserPrenatalTest_pregnancyId_fkey" FOREIGN KEY ("pregnancyId") REFERENCES "Pregnancy"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "UserPrenatalTest" ADD CONSTRAINT "UserPrenatalTest_definitionId_fkey" FOREIGN KEY ("definitionId") REFERENCES "PrenatalTestDefinition"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "PrenatalTestAttachment" ADD CONSTRAINT "PrenatalTestAttachment_userTestId_fkey" FOREIGN KEY ("userTestId") REFERENCES "UserPrenatalTest"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE "PrenatalTestDefinition" ADD CONSTRAINT "PrenatalTestDefinition_day_check" CHECK (
    ("startDay" IS NULL OR "startDay" >= 0) AND ("endDay" IS NULL OR "endDay" >= 0) AND ("startDay" IS NULL OR "endDay" IS NULL OR "startDay" <= "endDay")
);
ALTER TABLE "PrenatalTestDefinition" ADD CONSTRAINT "PrenatalTestDefinition_kind_check" CHECK ("testKind" IN ('VISIT', 'LABORATORY', 'SCREENING', 'IMAGING', 'MONITORING'));
ALTER TABLE "PrenatalTestDefinition" ADD CONSTRAINT "PrenatalTestDefinition_recommendation_check" CHECK ("recommendationType" IN ('ROUTINE', 'OPTIONAL_SCREENING', 'CONDITIONAL', 'DOCTOR_DECISION'));
ALTER TABLE "UserPrenatalTest" ADD CONSTRAINT "UserPrenatalTest_status_check" CHECK ("status" IN ('NOT_PLANNED', 'DOCTOR_RECOMMENDED', 'SCHEDULED', 'COMPLETED', 'RESULT_PENDING', 'NOT_APPLICABLE', 'DECLINED'));
ALTER TABLE "UserPrenatalTest" ADD CONSTRAINT "UserPrenatalTest_shape_check" CHECK (
    ("definitionId" IS NOT NULL AND "customTitle" IS NULL) OR ("definitionId" IS NULL AND "customTitle" IS NOT NULL)
);
ALTER TABLE "UserPrenatalTest" ADD CONSTRAINT "UserPrenatalTest_reminder_check" CHECK (
    ("reminderEnabled" = false AND "reminderAt" IS NULL) OR ("reminderEnabled" = true AND "reminderAt" IS NOT NULL)
);
ALTER TABLE "PrenatalTestAttachment" ADD CONSTRAINT "PrenatalTestAttachment_size_check" CHECK ("size" > 0 AND "size" <= 8388608);
