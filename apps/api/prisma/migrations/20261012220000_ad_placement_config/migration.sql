CREATE TABLE "AdPlacementConfig" (
    "id" TEXT NOT NULL DEFAULT 'default',
    "enabled" BOOLEAN NOT NULL DEFAULT true,
    "interstitialEvery" INTEGER NOT NULL DEFAULT 4,
    "topicRewardedEvery" INTEGER NOT NULL DEFAULT 3,
    "replyRewardedEvery" INTEGER NOT NULL DEFAULT 3,
    "homeNativePosition" INTEGER NOT NULL DEFAULT 2,
    "spiritualNativePosition" INTEGER NOT NULL DEFAULT 2,
    "babyNativePosition" INTEGER NOT NULL DEFAULT 2,
    "forumBannerEvery" INTEGER NOT NULL DEFAULT 3,
    "sessionTimeout" INTEGER NOT NULL DEFAULT 300,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "AdPlacementConfig_pkey" PRIMARY KEY ("id")
);

INSERT INTO "AdPlacementConfig" ("id") VALUES ('default');
