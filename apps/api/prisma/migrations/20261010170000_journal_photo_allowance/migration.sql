CREATE TABLE "JournalPhotoDay" (
    "userId" UUID NOT NULL,
    "localDate" DATE NOT NULL,
    "freeUsed" BOOLEAN NOT NULL DEFAULT false,

    CONSTRAINT "JournalPhotoDay_pkey" PRIMARY KEY ("userId","localDate")
);

CREATE TABLE "JournalPhotoReward" (
    "id" UUID NOT NULL,
    "userId" UUID NOT NULL,
    "challengeId" UUID NOT NULL,
    "transactionId" TEXT,
    "status" TEXT NOT NULL,
    "mediaId" UUID,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "consumedAt" TIMESTAMP(3),

    CONSTRAINT "JournalPhotoReward_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "JournalPhotoReward_challengeId_key" ON "JournalPhotoReward"("challengeId");

CREATE UNIQUE INDEX "JournalPhotoReward_transactionId_key" ON "JournalPhotoReward"("transactionId");

CREATE INDEX "JournalPhotoReward_userId_status_idx" ON "JournalPhotoReward"("userId", "status");

ALTER TABLE "JournalPhotoDay" ADD CONSTRAINT "JournalPhotoDay_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

ALTER TABLE "JournalPhotoReward" ADD CONSTRAINT "JournalPhotoReward_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
