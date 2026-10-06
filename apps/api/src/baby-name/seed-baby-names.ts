import 'dotenv/config';
import { PrismaPg } from '@prisma/adapter-pg';
import { babyNameTraits, normalizeBabyName, type BabyNameGender } from '@yonababy/shared';
import { PrismaClient } from '../generated/prisma/client.js';

type SeedRow = {
  name: string;
  gender: BabyNameGender;
  meaning: string;
  traits: string[];
};

const rows: SeedRow[] = [
  { name: 'Alp', gender: 'male', meaning: 'Yiğit, kahraman ve cesur kişi çağrışımı.', traits: ['strong', 'brave', 'leader'] },
  { name: 'Efe', gender: 'male', meaning: 'Yiğit, cesur ve mert kişi çağrışımı.', traits: ['strong', 'brave', 'leader'] },
  { name: 'Mete', gender: 'male', meaning: 'Güçlü liderlik ve tarihî bir hükümdar adı çağrışımı.', traits: ['strong', 'leader', 'wise'] },
  { name: 'Aras', gender: 'male', meaning: 'Güçlü ve akışkan bir doğa çağrışımı yapan isim.', traits: ['strong', 'nature', 'free'] },

  { name: 'Atlas', gender: 'male', meaning: 'Keşif, dünya ve macera çağrışımı.', traits: ['adventurous', 'free', 'brave'] },
  { name: 'Doruk', gender: 'male', meaning: 'Zirveye ulaşma ve keşif çağrışımı.', traits: ['adventurous', 'brave', 'strong'] },
  { name: 'Rüzgar', gender: 'unisex', meaning: 'Özgürlük, hareket ve yolculuk çağrışımı.', traits: ['adventurous', 'free', 'nature'] },
  { name: 'Ege', gender: 'unisex', meaning: 'Deniz, yolculuk ve özgürlük çağrışımı.', traits: ['adventurous', 'free', 'nature'] },

  { name: 'Duru', gender: 'female', meaning: 'Berrak, sakin ve dingin bir karakter çağrışımı.', traits: ['peaceful', 'bright', 'elegant'] },
  { name: 'Eylül', gender: 'female', meaning: 'Sakin, yumuşak ve zarif bir mevsim çağrışımı.', traits: ['peaceful', 'elegant', 'nature'] },
  { name: 'Selin', gender: 'female', meaning: 'Akış ve dinginlik çağrışımı.', traits: ['peaceful', 'nature', 'loving'] },
  { name: 'Nehir', gender: 'female', meaning: 'Akış, doğa ve huzur çağrışımı.', traits: ['peaceful', 'nature', 'free'] },

  { name: 'Aylin', gender: 'female', meaning: 'Ay ışığı ve aydınlık çağrışımı.', traits: ['bright', 'elegant', 'mysterious'] },
  { name: 'Işıl', gender: 'female', meaning: 'Parlaklık, ışık ve canlılık çağrışımı.', traits: ['bright', 'creative', 'loving'] },
  { name: 'Parla', gender: 'female', meaning: 'Parlamak, ışık saçmak ve dikkat çekmek çağrışımı.', traits: ['bright', 'strong', 'creative'] },
  { name: 'Tan', gender: 'unisex', meaning: 'Günün aydınlanması ve yeni başlangıç çağrışımı.', traits: ['bright', 'free', 'nature'] },

  { name: 'Özgür', gender: 'unisex', meaning: 'Bağımsızlık ve özgürlük çağrışımı.', traits: ['free', 'brave', 'adventurous'] },
  { name: 'Irmak', gender: 'unisex', meaning: 'Akış, doğa ve özgürlük çağrışımı.', traits: ['free', 'nature', 'peaceful'] },
  { name: 'Deniz', gender: 'unisex', meaning: 'Genişlik, özgürlük ve doğa çağrışımı.', traits: ['free', 'nature', 'adventurous'] },
  { name: 'Umut', gender: 'unisex', meaning: 'Özgürce ilerleme ve güzel gelecek çağrışımı.', traits: ['free', 'bright', 'loving'] },

  { name: 'Sevgi', gender: 'female', meaning: 'Sevgi, şefkat ve bağlılık çağrışımı.', traits: ['loving', 'peaceful', 'spiritual'] },
  { name: 'İnci', gender: 'female', meaning: 'Değer, zarafet ve sevgi çağrışımı.', traits: ['loving', 'elegant', 'bright'] },
  { name: 'Ada', gender: 'female', meaning: 'Sadelik, doğa ve sıcaklık çağrışımı.', traits: ['loving', 'nature', 'free'] },
  { name: 'Mina', gender: 'female', meaning: 'Zarafet, güzellik ve sevgi çağrışımı.', traits: ['loving', 'elegant', 'creative'] },

  { name: 'Emir', gender: 'male', meaning: 'Yönetme, karar verme ve liderlik çağrışımı.', traits: ['leader', 'strong', 'wise'] },
  { name: 'Han', gender: 'male', meaning: 'Hükümdarlık ve liderlik çağrışımı.', traits: ['leader', 'strong', 'brave'] },
  { name: 'Asil', gender: 'male', meaning: 'Asalet, kararlılık ve liderlik çağrışımı.', traits: ['leader', 'elegant', 'wise'] },
  { name: 'Eren', gender: 'male', meaning: 'Olgunluk, bilgelik ve öncülük çağrışımı.', traits: ['leader', 'wise', 'spiritual'] },

  { name: 'Luna', gender: 'female', meaning: 'Ay ve gece atmosferi çağrışımı.', traits: ['mysterious', 'elegant', 'spiritual'] },
  { name: 'Lalin', gender: 'female', meaning: 'Narinlik, renk ve gizem çağrışımı.', traits: ['mysterious', 'elegant', 'creative'] },
  { name: 'Alaz', gender: 'male', meaning: 'Ateş, güç ve gizem çağrışımı.', traits: ['mysterious', 'strong', 'brave'] },
  { name: 'Arya', gender: 'female', meaning: 'Sanat, zarafet ve gizem çağrışımı.', traits: ['mysterious', 'creative', 'elegant'] },

  { name: 'İpek', gender: 'female', meaning: 'Yumuşaklık, zarafet ve incelik çağrışımı.', traits: ['elegant', 'peaceful', 'loving'] },
  { name: 'Neva', gender: 'female', meaning: 'Nağme, uyum ve zarafet çağrışımı.', traits: ['elegant', 'creative', 'peaceful'] },
  { name: 'Defne', gender: 'female', meaning: 'Doğa, zarafet ve başarı çağrışımı.', traits: ['elegant', 'nature', 'bright'] },
  { name: 'Lal', gender: 'female', meaning: 'Değerli taş, güzellik ve zarafet çağrışımı.', traits: ['elegant', 'mysterious', 'bright'] },

  { name: 'Yiğit', gender: 'male', meaning: 'Cesur, gözü pek ve güçlü kişi çağrışımı.', traits: ['brave', 'strong', 'leader'] },
  { name: 'Korkut', gender: 'male', meaning: 'Güçlü, kararlı ve koruyucu karakter çağrışımı.', traits: ['brave', 'strong', 'wise'] },
  { name: 'Batur', gender: 'male', meaning: 'Kahramanlık ve cesaret çağrışımı.', traits: ['brave', 'strong', 'leader'] },
  { name: 'Bora', gender: 'male', meaning: 'Güçlü doğa olayı ve cesaret çağrışımı.', traits: ['brave', 'nature', 'adventurous'] },

  { name: 'Bilge', gender: 'unisex', meaning: 'Bilgelik, anlayış ve olgunluk çağrışımı.', traits: ['wise', 'peaceful', 'spiritual'] },
  { name: 'Uras', gender: 'male', meaning: 'Şans, güç ve olgunluk çağrışımı.', traits: ['wise', 'strong', 'leader'] },
  { name: 'Derya', gender: 'unisex', meaning: 'Derinlik, genişlik ve bilgelik çağrışımı.', traits: ['wise', 'nature', 'peaceful'] },
  { name: 'İlke', gender: 'female', meaning: 'Değer, prensip ve kararlılık çağrışımı.', traits: ['wise', 'strong', 'leader'] },

  { name: 'Beste', gender: 'female', meaning: 'Müzik, üretkenlik ve sanat çağrışımı.', traits: ['creative', 'elegant', 'loving'] },
  { name: 'Ezgi', gender: 'female', meaning: 'Melodi, sanat ve yaratıcılık çağrışımı.', traits: ['creative', 'bright', 'peaceful'] },
  { name: 'Renk', gender: 'unisex', meaning: 'Renk, ifade ve özgünlük çağrışımı.', traits: ['creative', 'bright', 'free'] },
  { name: 'Düş', gender: 'unisex', meaning: 'Hayal, hayal gücü ve özgünlük çağrışımı.', traits: ['creative', 'mysterious', 'free'] },

  { name: 'Çınar', gender: 'male', meaning: 'Köklülük, güç ve doğa çağrışımı.', traits: ['nature', 'strong', 'wise'] },
  { name: 'Toprak', gender: 'unisex', meaning: 'Kök, doğa ve sağlamlık çağrışımı.', traits: ['nature', 'strong', 'peaceful'] },
  { name: 'Yağmur', gender: 'unisex', meaning: 'Doğa, yenilenme ve huzur çağrışımı.', traits: ['nature', 'peaceful', 'loving'] },
  { name: 'Güneş', gender: 'unisex', meaning: 'Işık, yaşam ve doğa çağrışımı.', traits: ['nature', 'bright', 'strong'] },

  { name: 'Nur', gender: 'female', meaning: 'Işık, aydınlık ve manevi güzellik çağrışımı.', traits: ['spiritual', 'bright', 'peaceful'] },
  { name: 'Meryem', gender: 'female', meaning: 'Maneviyat, zarafet ve bağlılık çağrışımı.', traits: ['spiritual', 'elegant', 'loving'] },
  { name: 'Ecrin', gender: 'female', meaning: 'Değer, güzellik ve manevi anlam çağrışımı.', traits: ['spiritual', 'bright', 'loving'] },
  { name: 'Sare', gender: 'female', meaning: 'Zarafet, sevgi ve manevi sıcaklık çağrışımı.', traits: ['spiritual', 'loving', 'elegant'] },
];

const databaseUrl = process.env.DATABASE_URL ?? '';
if (!databaseUrl.includes('127.0.0.1:55432')) {
  throw new Error('Seed yalnız 127.0.0.1:55432 test veritabanına yazılabilir.');
}
if (process.env.BABY_NAME_SEED_ALLOW !== 'true') {
  throw new Error('BABY_NAME_SEED_ALLOW=true olmadan seed çalıştırılamaz.');
}

const prisma = new PrismaClient({ adapter: new PrismaPg({ connectionString: databaseUrl }) });

try {
  for (const trait of babyNameTraits) {
    await prisma.babyNameTrait.upsert({
      where: { key: trait.key },
      create: { key: trait.key, name: trait.name },
      update: { name: trait.name },
    });
  }

  const traitIds = new Map((await prisma.babyNameTrait.findMany()).map((trait) => [trait.key, trait.id]));

  for (const row of rows) {
    const saved = await prisma.babyName.upsert({
      where: { normalizedName: normalizeBabyName(row.name) },
      create: {
        name: row.name,
        normalizedName: normalizeBabyName(row.name),
        gender: row.gender,
        meaning: row.meaning,
        description: row.meaning,
        isActive: true,
      },
      update: {
        name: row.name,
        gender: row.gender,
        meaning: row.meaning,
        description: row.meaning,
        isActive: true,
      },
    });

    await prisma.babyNameSource.upsert({
      where: {
        id: saved.id,
      },
      create: {
        babyNameId: saved.id,
        sourceName: 'NUR trait seed',
        sourceNameId: normalizeBabyName(row.name),
        sourceMeaning: row.meaning,
        sourceGender: row.gender,
      },
      update: {},
    }).catch(async () => {
      const existing = await prisma.babyNameSource.findFirst({
        where: { babyNameId: saved.id, sourceName: 'NUR trait seed', sourceNameId: normalizeBabyName(row.name) },
      });
      if (!existing) {
        await prisma.babyNameSource.create({
          data: {
            babyNameId: saved.id,
            sourceName: 'NUR trait seed',
            sourceNameId: normalizeBabyName(row.name),
            sourceMeaning: row.meaning,
            sourceGender: row.gender,
          },
        });
      }
    });

    for (const key of row.traits) {
      const traitId = traitIds.get(key);
      if (!traitId) throw new Error(`Bilinmeyen trait: ${key}`);
      await prisma.babyNameTraitLink.upsert({
        where: { babyNameId_traitId: { babyNameId: saved.id, traitId } },
        create: { babyNameId: saved.id, traitId },
        update: {},
      });
    }
  }

  console.log(`NUR baby-name seed tamamlandı: ${rows.length} isim.`);
} finally {
  await prisma.$disconnect();
}
