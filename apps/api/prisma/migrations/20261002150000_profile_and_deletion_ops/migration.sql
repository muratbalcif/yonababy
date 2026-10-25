-- AlterTable
ALTER TABLE "User" ADD COLUMN "displayName" TEXT;
ALTER TABLE "User" ADD COLUMN "avatarUrl" TEXT;
ALTER TABLE "User" ADD COLUMN "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP;

-- AlterTable
ALTER TABLE "AccountDeletionRequest" ADD COLUMN "processedAt" TIMESTAMP(3);
ALTER TABLE "AccountDeletionRequest" ADD COLUMN "processedBy" UUID;
ALTER TABLE "AccountDeletionRequest" ADD COLUMN "internalNote" TEXT;
