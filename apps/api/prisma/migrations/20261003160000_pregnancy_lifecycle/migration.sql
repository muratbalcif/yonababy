-- Kapanmış gebelik silinmez. Neden alanı yoktur.
-- Kullanıcı başına tek aktif satır veritabanında zorlanır.
ALTER TABLE "Pregnancy" ADD COLUMN "closedAt" TIMESTAMP(3);

CREATE UNIQUE INDEX "Pregnancy_one_active_per_user"
ON "Pregnancy" ("userId")
WHERE "status" = 'active';
