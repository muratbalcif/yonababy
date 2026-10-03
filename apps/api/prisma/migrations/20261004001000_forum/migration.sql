CREATE TABLE "ForumCategory" (
    "id" UUID NOT NULL,
    "slug" TEXT NOT NULL,
    "name" TEXT NOT NULL,
    "description" TEXT,
    "sortOrder" INTEGER NOT NULL,
    "active" BOOLEAN NOT NULL DEFAULT true,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "ForumCategory_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "ForumProfile" (
    "userId" UUID NOT NULL,
    "nickname" TEXT NOT NULL,
    "nicknameKey" TEXT NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "ForumProfile_pkey" PRIMARY KEY ("userId")
);

CREATE TABLE "ForumTopic" (
    "id" UUID NOT NULL,
    "categoryId" UUID NOT NULL,
    "authorUserId" UUID NOT NULL,
    "title" TEXT NOT NULL,
    "body" TEXT NOT NULL,
    "status" TEXT NOT NULL DEFAULT 'visible',
    "replyCount" INTEGER NOT NULL DEFAULT 0,
    "likeCount" INTEGER NOT NULL DEFAULT 0,
    "lastActivityAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "ForumTopic_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "ForumReply" (
    "id" UUID NOT NULL,
    "topicId" UUID NOT NULL,
    "authorUserId" UUID NOT NULL,
    "body" TEXT NOT NULL,
    "status" TEXT NOT NULL DEFAULT 'visible',
    "likeCount" INTEGER NOT NULL DEFAULT 0,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "ForumReply_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "ForumLike" (
    "id" UUID NOT NULL,
    "userId" UUID NOT NULL,
    "targetType" TEXT NOT NULL,
    "targetId" UUID NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "ForumLike_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "ForumReport" (
    "id" UUID NOT NULL,
    "reporterUserId" UUID NOT NULL,
    "targetType" TEXT NOT NULL,
    "targetId" UUID NOT NULL,
    "reason" TEXT NOT NULL,
    "note" TEXT,
    "status" TEXT NOT NULL DEFAULT 'open',
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "ForumReport_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "ForumCategory_slug_key" ON "ForumCategory"("slug");
CREATE INDEX "ForumCategory_active_sortOrder_idx" ON "ForumCategory"("active", "sortOrder");
CREATE UNIQUE INDEX "ForumProfile_nicknameKey_key" ON "ForumProfile"("nicknameKey");
CREATE INDEX "ForumTopic_status_lastActivityAt_idx" ON "ForumTopic"("status", "lastActivityAt");
CREATE INDEX "ForumTopic_categoryId_status_lastActivityAt_idx" ON "ForumTopic"("categoryId", "status", "lastActivityAt");
CREATE INDEX "ForumTopic_authorUserId_createdAt_idx" ON "ForumTopic"("authorUserId", "createdAt");
CREATE INDEX "ForumReply_topicId_status_createdAt_idx" ON "ForumReply"("topicId", "status", "createdAt");
CREATE INDEX "ForumReply_authorUserId_createdAt_idx" ON "ForumReply"("authorUserId", "createdAt");
CREATE UNIQUE INDEX "ForumLike_userId_targetType_targetId_key" ON "ForumLike"("userId", "targetType", "targetId");
CREATE INDEX "ForumLike_targetType_targetId_idx" ON "ForumLike"("targetType", "targetId");
CREATE UNIQUE INDEX "ForumReport_reporterUserId_targetType_targetId_key" ON "ForumReport"("reporterUserId", "targetType", "targetId");
CREATE INDEX "ForumReport_status_createdAt_idx" ON "ForumReport"("status", "createdAt");

ALTER TABLE "ForumProfile" ADD CONSTRAINT "ForumProfile_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "ForumTopic" ADD CONSTRAINT "ForumTopic_categoryId_fkey" FOREIGN KEY ("categoryId") REFERENCES "ForumCategory"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "ForumTopic" ADD CONSTRAINT "ForumTopic_authorUserId_fkey" FOREIGN KEY ("authorUserId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "ForumReply" ADD CONSTRAINT "ForumReply_topicId_fkey" FOREIGN KEY ("topicId") REFERENCES "ForumTopic"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "ForumReply" ADD CONSTRAINT "ForumReply_authorUserId_fkey" FOREIGN KEY ("authorUserId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "ForumLike" ADD CONSTRAINT "ForumLike_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "ForumReport" ADD CONSTRAINT "ForumReport_reporterUserId_fkey" FOREIGN KEY ("reporterUserId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

INSERT INTO "ForumCategory" ("id", "slug", "name", "description", "sortOrder", "active", "createdAt", "updatedAt")
VALUES
    ('66666666-0000-4000-8000-000000000001', 'gebelik-haftalari', 'Gebelik Haftaları', 'Haftalara dair kullanıcı deneyimleri.', 1, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('66666666-0000-4000-8000-000000000002', 'belirtiler', 'Belirtiler', 'Kullanıcıların paylaştığı belirtiler. Tıbbi değerlendirme değildir.', 2, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('66666666-0000-4000-8000-000000000003', 'beslenme-ve-gunluk-yasam', 'Beslenme ve Günlük Yaşam', 'Günlük yaşama dair deneyimler.', 3, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('66666666-0000-4000-8000-000000000004', 'doktor-kontrolleri', 'Doktor Kontrolleri', 'Kontrol randevularına dair deneyimler.', 4, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('66666666-0000-4000-8000-000000000005', 'doguma-hazirlik', 'Doğuma Hazırlık', 'Doğuma hazırlık deneyimleri.', 5, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('66666666-0000-4000-8000-000000000006', 'duygular', 'Duygular', 'Gebelik sürecindeki duygular.', 6, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('66666666-0000-4000-8000-000000000007', 'genel-sohbet', 'Genel Sohbet', 'Gebelik sürecine dair genel sohbet.', 7, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT ("slug") DO NOTHING;
