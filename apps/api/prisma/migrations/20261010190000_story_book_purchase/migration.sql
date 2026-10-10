-- Tek seferlik anı kitabı satın alması. Gebelik ve anı satırları değişmez.
CREATE TABLE "StoryBookPurchase" (
    "id" UUID NOT NULL,
    "userId" UUID NOT NULL,
    "pregnancyId" UUID NOT NULL,
    "store" TEXT NOT NULL,
    "productId" TEXT NOT NULL,
    "transactionId" TEXT NOT NULL,
    "status" TEXT NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "StoryBookPurchase_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "StoryBookPurchase_store_transactionId_key" ON "StoryBookPurchase"("store", "transactionId");
CREATE INDEX "StoryBookPurchase_userId_pregnancyId_idx" ON "StoryBookPurchase"("userId", "pregnancyId");

ALTER TABLE "StoryBookPurchase" ADD CONSTRAINT "StoryBookPurchase_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "StoryBookPurchase" ADD CONSTRAINT "StoryBookPurchase_pregnancyId_fkey" FOREIGN KEY ("pregnancyId") REFERENCES "Pregnancy"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
