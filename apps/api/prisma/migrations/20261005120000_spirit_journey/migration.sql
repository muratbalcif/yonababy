ALTER TABLE "SpiritMeta" ADD COLUMN "purpose" TEXT;
ALTER TABLE "SpiritMeta" ADD COLUMN "priority" INTEGER NOT NULL DEFAULT 0;

CREATE TABLE "SpiritDailyAssignment" (
    "id" UUID NOT NULL,
    "userId" UUID NOT NULL,
    "localDate" DATE NOT NULL,
    "role" TEXT NOT NULL,
    "contentId" UUID NOT NULL,

    CONSTRAINT "SpiritDailyAssignment_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "SpiritDailyAssignment_userId_localDate_role_key" ON "SpiritDailyAssignment"("userId", "localDate", "role");

ALTER TABLE "SpiritDailyAssignment" ADD CONSTRAINT "SpiritDailyAssignment_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "SpiritDailyAssignment" ADD CONSTRAINT "SpiritDailyAssignment_contentId_fkey" FOREIGN KEY ("contentId") REFERENCES "Content"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
