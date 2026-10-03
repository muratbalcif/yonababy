CREATE TABLE "CoupleSharing" (
    "id" UUID NOT NULL,
    "ownerUserId" UUID NOT NULL,
    "partnerUserId" UUID,
    "pregnancyId" UUID NOT NULL,
    "status" TEXT NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "endedAt" TIMESTAMP(3),
    CONSTRAINT "CoupleSharing_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "CoupleInvitation" (
    "id" UUID NOT NULL,
    "sharingId" UUID NOT NULL,
    "invitedEmail" TEXT NOT NULL,
    "tokenHash" TEXT NOT NULL,
    "message" TEXT,
    "status" TEXT NOT NULL,
    "expiresAt" TIMESTAMP(3) NOT NULL,
    "acceptedAt" TIMESTAMP(3),
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "revokedAt" TIMESTAMP(3),
    CONSTRAINT "CoupleInvitation_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "CoupleMemory" (
    "id" UUID NOT NULL,
    "sharingId" UUID NOT NULL,
    "createdByUserId" UUID NOT NULL,
    "title" TEXT,
    "body" TEXT NOT NULL,
    "memoryDate" DATE NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "CoupleMemory_pkey" PRIMARY KEY ("id")
);

CREATE TABLE "CoupleReminder" (
    "id" UUID NOT NULL,
    "sharingId" UUID NOT NULL,
    "createdByUserId" UUID NOT NULL,
    "title" TEXT NOT NULL,
    "description" TEXT,
    "time" TEXT NOT NULL,
    "recurrenceType" TEXT NOT NULL,
    "recurrenceDays" INTEGER[] NOT NULL,
    "onceDate" DATE,
    "isEnabled" BOOLEAN NOT NULL DEFAULT true,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "CoupleReminder_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "CoupleSharing_one_open_pregnancy" ON "CoupleSharing"("pregnancyId") WHERE "status" IN ('pending', 'active');
CREATE UNIQUE INDEX "CoupleSharing_one_active_partner" ON "CoupleSharing"("partnerUserId") WHERE "status" = 'active' AND "partnerUserId" IS NOT NULL;
CREATE UNIQUE INDEX "CoupleInvitation_tokenHash_key" ON "CoupleInvitation"("tokenHash");
CREATE UNIQUE INDEX "CoupleInvitation_one_pending" ON "CoupleInvitation"("sharingId") WHERE "status" = 'pending';
CREATE INDEX "CoupleSharing_ownerUserId_status_idx" ON "CoupleSharing"("ownerUserId", "status");
CREATE INDEX "CoupleSharing_partnerUserId_status_idx" ON "CoupleSharing"("partnerUserId", "status");
CREATE INDEX "CoupleInvitation_sharingId_status_idx" ON "CoupleInvitation"("sharingId", "status");
CREATE INDEX "CoupleInvitation_invitedEmail_status_idx" ON "CoupleInvitation"("invitedEmail", "status");
CREATE INDEX "CoupleMemory_sharingId_memoryDate_idx" ON "CoupleMemory"("sharingId", "memoryDate");
CREATE INDEX "CoupleReminder_sharingId_isEnabled_idx" ON "CoupleReminder"("sharingId", "isEnabled");

ALTER TABLE "CoupleSharing" ADD CONSTRAINT "CoupleSharing_ownerUserId_fkey" FOREIGN KEY ("ownerUserId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "CoupleSharing" ADD CONSTRAINT "CoupleSharing_partnerUserId_fkey" FOREIGN KEY ("partnerUserId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "CoupleSharing" ADD CONSTRAINT "CoupleSharing_pregnancyId_fkey" FOREIGN KEY ("pregnancyId") REFERENCES "Pregnancy"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "CoupleInvitation" ADD CONSTRAINT "CoupleInvitation_sharingId_fkey" FOREIGN KEY ("sharingId") REFERENCES "CoupleSharing"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "CoupleMemory" ADD CONSTRAINT "CoupleMemory_sharingId_fkey" FOREIGN KEY ("sharingId") REFERENCES "CoupleSharing"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "CoupleMemory" ADD CONSTRAINT "CoupleMemory_createdByUserId_fkey" FOREIGN KEY ("createdByUserId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "CoupleReminder" ADD CONSTRAINT "CoupleReminder_sharingId_fkey" FOREIGN KEY ("sharingId") REFERENCES "CoupleSharing"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "CoupleReminder" ADD CONSTRAINT "CoupleReminder_createdByUserId_fkey" FOREIGN KEY ("createdByUserId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
