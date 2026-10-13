CREATE TABLE "ForumQuestionTemplate" (
    "id" UUID NOT NULL,
    "categoryId" UUID NOT NULL,
    "question" TEXT NOT NULL,
    "description" TEXT,
    "sortOrder" INTEGER NOT NULL DEFAULT 0,
    "isActive" BOOLEAN NOT NULL DEFAULT true,
    "isFeatured" BOOLEAN NOT NULL DEFAULT false,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "ForumQuestionTemplate_pkey" PRIMARY KEY ("id")
);

CREATE INDEX "ForumQuestionTemplate_isActive_categoryId_sortOrder_idx" ON "ForumQuestionTemplate"("isActive", "categoryId", "sortOrder");
CREATE INDEX "ForumQuestionTemplate_categoryId_idx" ON "ForumQuestionTemplate"("categoryId");

ALTER TABLE "ForumQuestionTemplate" ADD CONSTRAINT "ForumQuestionTemplate_categoryId_fkey" FOREIGN KEY ("categoryId") REFERENCES "ForumCategory"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

CREATE TABLE "ForumDailyQuestion" (
    "id" UUID NOT NULL,
    "day" DATE NOT NULL,
    "templateId" UUID NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "ForumDailyQuestion_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "ForumDailyQuestion_day_key" ON "ForumDailyQuestion"("day");
CREATE INDEX "ForumDailyQuestion_templateId_idx" ON "ForumDailyQuestion"("templateId");

ALTER TABLE "ForumDailyQuestion" ADD CONSTRAINT "ForumDailyQuestion_templateId_fkey" FOREIGN KEY ("templateId") REFERENCES "ForumQuestionTemplate"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

INSERT INTO "Role" ("id", "key", "name", "system") VALUES
    ('11111111-0000-4000-8000-000000000006', 'forum-questions', 'Forum hazır sorular', false)
ON CONFLICT ("key") DO NOTHING;

INSERT INTO "RolePermission" ("roleId", "permission") VALUES
    ('11111111-0000-4000-8000-000000000004', 'forum.question.manage'),
    ('11111111-0000-4000-8000-000000000006', 'forum.question.manage')
ON CONFLICT ("roleId", "permission") DO NOTHING;
