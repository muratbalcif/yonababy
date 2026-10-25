ALTER TABLE "NotificationDelivery" ADD COLUMN "attemptCount" INTEGER NOT NULL DEFAULT 0;
ALTER TABLE "NotificationDelivery" ADD COLUMN "nextRetryAt" TIMESTAMP(3);
ALTER TABLE "NotificationDelivery" ADD COLUMN "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE "NotificationDelivery" RENAME COLUMN "errorCode" TO "lastErrorCode";
ALTER TABLE "NotificationDelivery" RENAME COLUMN "errorMessage" TO "lastErrorMessage";
DROP INDEX IF EXISTS "NotificationDelivery_status_idx";
CREATE UNIQUE INDEX "NotificationDelivery_notificationId_deviceId_key" ON "NotificationDelivery"("notificationId", "deviceId");
CREATE INDEX "NotificationDelivery_status_nextRetryAt_idx" ON "NotificationDelivery"("status", "nextRetryAt");
