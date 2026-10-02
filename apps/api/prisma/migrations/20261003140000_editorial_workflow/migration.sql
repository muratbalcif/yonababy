-- Haftalık içerik incelemesi mevcut Content satırında kalır.
-- Yetki gerçek kullanıcıya bağlanır. Örnek inceleyen eklenmez.
ALTER TABLE "Content" ADD COLUMN "authorId" UUID,
ADD COLUMN "approvedById" UUID,
ADD COLUMN "publishedAt" TIMESTAMP(3),
ADD COLUMN "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP;

ALTER TABLE "Content" ADD CONSTRAINT "Content_authorId_fkey"
FOREIGN KEY ("authorId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "Content" ADD CONSTRAINT "Content_approvedById_fkey"
FOREIGN KEY ("approvedById") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE "ContentSource" ADD COLUMN "publishedOn" DATE,
ADD COLUMN "accessedOn" DATE;

CREATE TABLE "StaffPermission" (
    "userId" UUID NOT NULL,
    "permission" TEXT NOT NULL,
    CONSTRAINT "StaffPermission_pkey" PRIMARY KEY ("userId","permission")
);

ALTER TABLE "StaffPermission" ADD CONSTRAINT "StaffPermission_userId_fkey"
FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE "AuditLog" ADD COLUMN "targetType" TEXT,
ADD COLUMN "targetId" TEXT,
ADD COLUMN "note" TEXT;
