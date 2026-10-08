CREATE TABLE "HadithSyncJob" (
    "id" UUID NOT NULL,
    "status" TEXT NOT NULL,
    "startedAt" TIMESTAMP(3),
    "finishedAt" TIMESTAMP(3),
    "total" INTEGER NOT NULL DEFAULT 0,
    "processed" INTEGER NOT NULL DEFAULT 0,
    "inserted" INTEGER NOT NULL DEFAULT 0,
    "updated" INTEGER NOT NULL DEFAULT 0,
    "unchanged" INTEGER NOT NULL DEFAULT 0,
    "failed" INTEGER NOT NULL DEFAULT 0,
    "currentAyah" TEXT,
    "lastError" TEXT,
    "errorSummary" JSONB,
    "createdBy" UUID NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "HadithSyncJob_pkey" PRIMARY KEY ("id")
);

CREATE INDEX "HadithSyncJob_status_updatedAt_idx" ON "HadithSyncJob"("status", "updatedAt");

CREATE UNIQUE INDEX "HadithSyncJob_single_active" ON "HadithSyncJob" ((1)) WHERE "status" IN ('QUEUED', 'RUNNING');
