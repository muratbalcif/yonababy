ALTER TABLE "Pregnancy" ADD COLUMN "setupCompletedAt" TIMESTAMP(3),
ADD COLUMN "spouseReminderDueAt" TIMESTAMP(3),
ADD COLUMN "spouseReminderStatus" TEXT,
ADD COLUMN "spouseReminderSentAt" TIMESTAMP(3),
ADD COLUMN "spouseReminderSkipReason" TEXT,
ADD COLUMN "spouseReminderClaimedAt" TIMESTAMP(3);

CREATE INDEX "Pregnancy_spouseReminderStatus_spouseReminderDueAt_idx" ON "Pregnancy"("spouseReminderStatus", "spouseReminderDueAt");

ALTER TABLE "NotificationSystemConfig" ADD COLUMN "spouseInviteDelayHours" INTEGER NOT NULL DEFAULT 24;
