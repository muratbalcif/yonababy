ALTER TABLE "Pregnancy" ADD COLUMN "babyName" TEXT;

CREATE TABLE "BabyName" (
    "id" UUID NOT NULL,
    "name" TEXT NOT NULL,
    "normalizedName" TEXT NOT NULL,
    "gender" TEXT NOT NULL,
    "origin" TEXT,
    "meaning" TEXT,
    "description" TEXT,
    "isActive" BOOLEAN NOT NULL DEFAULT false,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "BabyName_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "BabyName_normalizedName_key" ON "BabyName"("normalizedName");
CREATE INDEX "BabyName_isActive_gender_idx" ON "BabyName"("isActive", "gender");

CREATE TABLE "BabyNameTrait" (
    "id" UUID NOT NULL,
    "key" TEXT NOT NULL,
    "name" TEXT NOT NULL,
    "description" TEXT,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "BabyNameTrait_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX "BabyNameTrait_key_key" ON "BabyNameTrait"("key");

CREATE TABLE "BabyNameTraitLink" (
    "babyNameId" UUID NOT NULL,
    "traitId" UUID NOT NULL,

    CONSTRAINT "BabyNameTraitLink_pkey" PRIMARY KEY ("babyNameId","traitId")
);

CREATE TABLE "BabyNameSource" (
    "id" UUID NOT NULL,
    "babyNameId" UUID NOT NULL,
    "sourceName" TEXT NOT NULL,
    "sourceUrl" TEXT,
    "sourceNameId" TEXT,
    "sourceMeaning" TEXT,
    "sourceOrigin" TEXT,
    "sourceGender" TEXT,
    "importedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "BabyNameSource_pkey" PRIMARY KEY ("id")
);

CREATE INDEX "BabyNameSource_babyNameId_sourceName_idx" ON "BabyNameSource"("babyNameId", "sourceName");

CREATE TABLE "BabyNameFavorite" (
    "userId" UUID NOT NULL,
    "babyNameId" UUID NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "BabyNameFavorite_pkey" PRIMARY KEY ("userId","babyNameId")
);

ALTER TABLE "BabyNameTraitLink" ADD CONSTRAINT "BabyNameTraitLink_babyNameId_fkey" FOREIGN KEY ("babyNameId") REFERENCES "BabyName"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "BabyNameTraitLink" ADD CONSTRAINT "BabyNameTraitLink_traitId_fkey" FOREIGN KEY ("traitId") REFERENCES "BabyNameTrait"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "BabyNameSource" ADD CONSTRAINT "BabyNameSource_babyNameId_fkey" FOREIGN KEY ("babyNameId") REFERENCES "BabyName"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "BabyNameFavorite" ADD CONSTRAINT "BabyNameFavorite_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "BabyNameFavorite" ADD CONSTRAINT "BabyNameFavorite_babyNameId_fkey" FOREIGN KEY ("babyNameId") REFERENCES "BabyName"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
