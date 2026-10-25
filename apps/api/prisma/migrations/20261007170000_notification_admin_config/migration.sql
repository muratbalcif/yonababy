CREATE TABLE "NotificationSystemConfig" (
    "id" TEXT NOT NULL DEFAULT 'default',
    "pushEnabled" BOOLEAN NOT NULL DEFAULT true,
    "retryEnabled" BOOLEAN NOT NULL DEFAULT true,
    "maxAttempts" INTEGER NOT NULL DEFAULT 3,
    "retryDelayFirstMinutes" INTEGER NOT NULL DEFAULT 5,
    "retryDelaySecondMinutes" INTEGER NOT NULL DEFAULT 30,
    "quietHoursEnabled" BOOLEAN NOT NULL DEFAULT true,
    "quietHoursStart" TEXT NOT NULL DEFAULT '22:00',
    "quietHoursEnd" TEXT NOT NULL DEFAULT '08:00',
    "securityBypassQuietHours" BOOLEAN NOT NULL DEFAULT true,
    "accountBypassQuietHours" BOOLEAN NOT NULL DEFAULT true,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "NotificationSystemConfig_pkey" PRIMARY KEY ("id"),
    CONSTRAINT "NotificationSystemConfig_maxAttempts_check" CHECK ("maxAttempts" BETWEEN 1 AND 5),
    CONSTRAINT "NotificationSystemConfig_retryDelayFirstMinutes_check" CHECK ("retryDelayFirstMinutes" BETWEEN 1 AND 1440),
    CONSTRAINT "NotificationSystemConfig_retryDelaySecondMinutes_check" CHECK ("retryDelaySecondMinutes" BETWEEN 1 AND 1440)
);

INSERT INTO "NotificationSystemConfig" ("id") VALUES ('default');

CREATE TABLE "NotificationTypeConfig" (
    "type" TEXT NOT NULL,
    "enabled" BOOLEAN NOT NULL DEFAULT true,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "NotificationTypeConfig_pkey" PRIMARY KEY ("type")
);
