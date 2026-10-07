ALTER TABLE "Notification" ADD COLUMN "source" TEXT NOT NULL DEFAULT 'USER_EVENT';
ALTER TABLE "Notification" ADD COLUMN "createdById" UUID;

CREATE INDEX "Notification_source_createdAt_idx" ON "Notification"("source", "createdAt");
CREATE INDEX "Notification_createdById_createdAt_idx" ON "Notification"("createdById", "createdAt");

ALTER TABLE "Notification" ADD CONSTRAINT "Notification_createdById_fkey" FOREIGN KEY ("createdById") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

CREATE TABLE "AdminNotificationSend" (
    "id" UUID NOT NULL,
    "actorId" UUID NOT NULL,
    "idempotencyKey" TEXT NOT NULL,
    "result" JSONB NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "AdminNotificationSend_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "AdminNotificationSend_actorId_idempotencyKey_key" ON "AdminNotificationSend"("actorId", "idempotencyKey");

ALTER TABLE "AdminNotificationSend" ADD CONSTRAINT "AdminNotificationSend_actorId_fkey" FOREIGN KEY ("actorId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
