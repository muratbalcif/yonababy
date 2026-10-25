-- Turkish case fold for forum search. Işık and ışık match; İstanbul and istanbul already matched ILIKE.
-- Prisma cannot model this function. migrate diff ignores functions, so this statement is not dropped by a schema diff.
CREATE OR REPLACE FUNCTION forum_search_fold(value text)
RETURNS text
LANGUAGE sql
IMMUTABLE
PARALLEL SAFE
AS $$
  SELECT lower(value COLLATE "tr-TR-x-icu");
$$;
