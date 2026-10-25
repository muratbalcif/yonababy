CREATE TABLE "NotificationScheduleRun" (
  "id" UUID NOT NULL,
  "scheduleId" UUID NOT NULL,
  "scheduleDate" TEXT NOT NULL,
  "scheduledTime" TEXT NOT NULL,
  "startedAt" TIMESTAMP(3) NOT NULL,
  "finishedAt" TIMESTAMP(3) NOT NULL,
  "status" TEXT NOT NULL,
  "sent" INTEGER NOT NULL DEFAULT 0,
  "failed" INTEGER NOT NULL DEFAULT 0,
  "skipped" INTEGER NOT NULL DEFAULT 0,
  "duplicate" INTEGER NOT NULL DEFAULT 0,
  "skipReasons" JSONB NOT NULL,
  "error" TEXT,
  CONSTRAINT "NotificationScheduleRun_pkey" PRIMARY KEY ("id")
);
CREATE INDEX "NotificationScheduleRun_scheduleId_startedAt_idx" ON "NotificationScheduleRun"("scheduleId","startedAt");
CREATE INDEX "NotificationScheduleRun_scheduleDate_status_idx" ON "NotificationScheduleRun"("scheduleDate","status");
ALTER TABLE "NotificationScheduleRun" ADD CONSTRAINT "NotificationScheduleRun_scheduleId_fkey" FOREIGN KEY ("scheduleId") REFERENCES "NotificationSchedule"("id") ON DELETE CASCADE ON UPDATE CASCADE;
