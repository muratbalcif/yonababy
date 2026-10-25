ALTER TABLE "ForumTopic" ADD COLUMN "pinned" BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE "ForumTopic" ADD COLUMN "resolved" BOOLEAN NOT NULL DEFAULT false;

CREATE INDEX "ForumTopic_status_pinned_replyCount_likeCount_lastActivityAt_idx"
  ON "ForumTopic"("status", "pinned", "replyCount", "likeCount", "lastActivityAt");

CREATE TABLE "ForumTopicFollow" (
    "id" UUID NOT NULL,
    "userId" UUID NOT NULL,
    "topicId" UUID NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "ForumTopicFollow_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "ForumTopicFollow_userId_topicId_key" ON "ForumTopicFollow"("userId", "topicId");
CREATE INDEX "ForumTopicFollow_userId_createdAt_idx" ON "ForumTopicFollow"("userId", "createdAt");

ALTER TABLE "ForumTopicFollow"
  ADD CONSTRAINT "ForumTopicFollow_userId_fkey"
  FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE CASCADE ON UPDATE CASCADE;

ALTER TABLE "ForumTopicFollow"
  ADD CONSTRAINT "ForumTopicFollow_topicId_fkey"
  FOREIGN KEY ("topicId") REFERENCES "ForumTopic"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- Substring search. Prisma schema does not declare these gin indexes; do not drop them in a later diff.
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX "ForumTopic_title_trgm_idx" ON "ForumTopic" USING gin ("title" gin_trgm_ops);
CREATE INDEX "ForumTopic_body_trgm_idx" ON "ForumTopic" USING gin ("body" gin_trgm_ops);
