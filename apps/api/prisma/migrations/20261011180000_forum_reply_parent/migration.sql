ALTER TABLE "ForumReply" ADD COLUMN "parentReplyId" UUID;
ALTER TABLE "ForumReply" ADD COLUMN "targetUserId" UUID;
ALTER TABLE "ForumReply" ADD COLUMN "targetNickname" TEXT;

CREATE INDEX "ForumReply_parentReplyId_createdAt_idx" ON "ForumReply"("parentReplyId", "createdAt");

ALTER TABLE "ForumReply"
  ADD CONSTRAINT "ForumReply_parentReplyId_fkey"
  FOREIGN KEY ("parentReplyId") REFERENCES "ForumReply"("id")
  ON DELETE RESTRICT ON UPDATE CASCADE;
