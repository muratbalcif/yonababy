CREATE TABLE "NotificationSchedule" (
    "id" UUID NOT NULL,
    "time" TEXT NOT NULL,
    "type" TEXT NOT NULL,
    "title" TEXT NOT NULL,
    "body" TEXT NOT NULL,
    "enabled" BOOLEAN NOT NULL DEFAULT true,
    "priority" INTEGER NOT NULL DEFAULT 0,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "NotificationSchedule_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "NotificationSchedule_time_type_key" ON "NotificationSchedule"("time", "type");
CREATE INDEX "NotificationSchedule_enabled_time_idx" ON "NotificationSchedule"("enabled", "time");
CREATE INDEX "Notification_deduplicationKey_idx" ON "Notification"("deduplicationKey");
