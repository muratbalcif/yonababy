ALTER TABLE "PushDevice" ADD COLUMN "installationId" TEXT;
CREATE UNIQUE INDEX "PushDevice_userId_installationId_key" ON "PushDevice"("userId", "installationId");
UPDATE "PushDevice" SET "platform" = 'ANDROID' WHERE lower("platform") = 'android';
UPDATE "PushDevice" SET "platform" = 'IOS' WHERE lower("platform") = 'ios';

ALTER TABLE "Notification" ADD COLUMN "deduplicationKey" TEXT;
UPDATE "Notification" SET "deduplicationKey" = "type" || ':' || "referenceId" WHERE "deduplicationKey" IS NULL;
ALTER TABLE "Notification" ALTER COLUMN "deduplicationKey" SET NOT NULL;
DROP INDEX "Notification_userId_type_referenceId_key";
CREATE UNIQUE INDEX "Notification_userId_deduplicationKey_key" ON "Notification"("userId", "deduplicationKey");

ALTER TABLE "NotificationDelivery" ADD COLUMN "errorCode" TEXT;
ALTER TABLE "NotificationDelivery" ADD COLUMN "errorMessage" TEXT;
ALTER TABLE "NotificationDelivery" ADD COLUMN "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP;
UPDATE "NotificationDelivery" SET "errorMessage" = "error" WHERE "error" IS NOT NULL;
ALTER TABLE "NotificationDelivery" DROP COLUMN "error";
ALTER TABLE "NotificationDelivery" ALTER COLUMN "provider" SET DEFAULT 'FCM';
CREATE INDEX "NotificationDelivery_status_idx" ON "NotificationDelivery"("status");
