CREATE TABLE "BlogCategory" (
    "id" UUID NOT NULL,
    "slug" TEXT NOT NULL,
    "titleTr" TEXT NOT NULL,
    "titleEn" TEXT NOT NULL,
    "description" TEXT,
    "sortOrder" INTEGER NOT NULL,
    "isActive" BOOLEAN NOT NULL DEFAULT true,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "BlogCategory_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "BlogCategory_slug_key" ON "BlogCategory"("slug");
CREATE INDEX "BlogCategory_isActive_sortOrder_idx" ON "BlogCategory"("isActive", "sortOrder");

CREATE TABLE "BlogArticle" (
    "id" UUID NOT NULL,
    "slug" TEXT NOT NULL,
    "categoryId" UUID NOT NULL,
    "titleTr" TEXT NOT NULL,
    "summaryTr" TEXT NOT NULL,
    "bodyTr" TEXT NOT NULL,
    "coverImageKey" TEXT,
    "minPregnancyDay" INTEGER,
    "maxPregnancyDay" INTEGER,
    "readingMinutes" INTEGER NOT NULL,
    "status" TEXT NOT NULL,
    "version" INTEGER NOT NULL DEFAULT 1,
    "authorId" UUID,
    "publishedAt" TIMESTAMP(3),
    "reviewedAt" TIMESTAMP(3),
    "reviewedById" UUID,
    "sortOrder" INTEGER NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "BlogArticle_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "BlogArticle_slug_key" ON "BlogArticle"("slug");
CREATE INDEX "BlogArticle_status_publishedAt_idx" ON "BlogArticle"("status", "publishedAt");
CREATE INDEX "BlogArticle_categoryId_status_idx" ON "BlogArticle"("categoryId", "status");
CREATE INDEX "BlogArticle_minPregnancyDay_maxPregnancyDay_idx" ON "BlogArticle"("minPregnancyDay", "maxPregnancyDay");

CREATE TABLE "BlogArticleSource" (
    "id" UUID NOT NULL,
    "articleId" UUID NOT NULL,
    "sourceTitle" TEXT NOT NULL,
    "publisher" TEXT NOT NULL,
    "sourceUrl" TEXT NOT NULL,
    "publicationYear" INTEGER NOT NULL,
    "publicationNumber" TEXT NOT NULL,
    "sourcePageStart" INTEGER NOT NULL,
    "sourcePageEnd" INTEGER NOT NULL,
    "verifiedAt" DATE NOT NULL,
    CONSTRAINT "BlogArticleSource_pkey" PRIMARY KEY ("id")
);

CREATE INDEX "BlogArticleSource_articleId_idx" ON "BlogArticleSource"("articleId");

CREATE TABLE "BlogArticleRevision" (
    "id" UUID NOT NULL,
    "articleId" UUID NOT NULL,
    "version" INTEGER NOT NULL,
    "titleTr" TEXT NOT NULL,
    "summaryTr" TEXT NOT NULL,
    "bodyTr" TEXT NOT NULL,
    "status" TEXT NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "BlogArticleRevision_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "BlogArticleRevision_articleId_version_key" ON "BlogArticleRevision"("articleId", "version");

CREATE TABLE "BlogBookmark" (
    "userId" UUID NOT NULL,
    "articleId" UUID NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "BlogBookmark_pkey" PRIMARY KEY ("userId", "articleId")
);

CREATE INDEX "BlogBookmark_userId_createdAt_idx" ON "BlogBookmark"("userId", "createdAt");

ALTER TABLE "BlogArticle" ADD CONSTRAINT "BlogArticle_categoryId_fkey" FOREIGN KEY ("categoryId") REFERENCES "BlogCategory"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "BlogArticle" ADD CONSTRAINT "BlogArticle_authorId_fkey" FOREIGN KEY ("authorId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "BlogArticle" ADD CONSTRAINT "BlogArticle_reviewedById_fkey" FOREIGN KEY ("reviewedById") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "BlogArticleSource" ADD CONSTRAINT "BlogArticleSource_articleId_fkey" FOREIGN KEY ("articleId") REFERENCES "BlogArticle"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "BlogArticleRevision" ADD CONSTRAINT "BlogArticleRevision_articleId_fkey" FOREIGN KEY ("articleId") REFERENCES "BlogArticle"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "BlogBookmark" ADD CONSTRAINT "BlogBookmark_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "BlogBookmark" ADD CONSTRAINT "BlogBookmark_articleId_fkey" FOREIGN KEY ("articleId") REFERENCES "BlogArticle"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
