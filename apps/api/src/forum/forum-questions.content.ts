export const FORUM_QUESTION_NEW_CATEGORIES = [
  {
    id: 'f17e0002-0000-4000-8000-000000000001',
    slug: 'uyku-ve-yorgunluk',
    name: 'Uyku ve yorgunluk',
    description: 'Uyku, yorgunluk ve dinlenme deneyimleri.',
    sortOrder: 45,
  },
  {
    id: 'f17e0002-0000-4000-8000-000000000002',
    slug: 'anne-deneyimleri',
    name: 'Anne deneyimleri',
    description: 'Gebelikte paylaşılan kişisel deneyimler.',
    sortOrder: 55,
  },
] as const;

const groups = [
  ['belirtiler', [
    'İlk gebelik belirtileriniz nelerdi?',
    'Mide bulantılarınız ne zaman azaldı?',
    'Gebelikte kasık ağrısı yaşayan var mı?',
    'Hamilelikte aşırı yorgunlukla nasıl baş ediyorsunuz?',
    'Koku hassasiyetiniz ne zaman başladı?',
  ]],
  ['gebelik-haftalari', [
    'Bebeğinizin ilk hareketlerini kaçıncı haftada hissettiniz?',
    'İlk ultrason deneyiminiz nasıldı?',
    'Bebeğinizin cinsiyetini kaçıncı haftada öğrendiniz?',
    'Bebeğinize isim seçerken nelere dikkat ettiniz?',
    'Bebeğinizin hareketlerini en çok ne zaman hissediyorsunuz?',
  ]],
  ['beslenme-ve-gunluk-yasam', [
    'Hamilelikte en çok hangi yiyeceği aşerdiniz?',
    'Sabah bulantılarında hangi yiyecekler size iyi geldi?',
    'Gebelikte günlük beslenme rutininiz nasıl?',
    'Hamilelikte su içmeyi nasıl alışkanlık haline getirdiniz?',
    'Gebelikte en sevdiğiniz sağlıklı atıştırmalık nedir?',
  ]],
  ['uyku-ve-yorgunluk', [
    'Hamilelikte rahat uyumak için neler yapıyorsunuz?',
    'Gece sık uyanma sorunu yaşayan var mı?',
    'Gündüz yorgunluğunuzla nasıl baş ediyorsunuz?',
    'Gebelik yastığı kullananlar memnun mu?',
    'Hamilelikte uyku düzeniniz nasıl değişti?',
  ]],
  ['anne-deneyimleri', [
    'Hamile olduğunuzu eşinize nasıl söylediniz?',
    'Doğum çantanıza neler koydunuz?',
    'Normal doğum veya sezaryen deneyiminizi paylaşır mısınız?',
    'İlk kez anne olacaklara en önemli tavsiyeniz nedir?',
    'Bebek alışverişinde gereksiz bulduğunuz ürünler neler?',
  ]],
  ['duygular', [
    'Hamilelikte duygusal değişimlerle nasıl baş ediyorsunuz?',
    'Doğum korkusunu azaltmak için neler yaptınız?',
    'Kendinizi kaygılı hissettiğinizde size ne iyi geliyor?',
    'Eşinizin gebelik sürecindeki desteği nasıl?',
    'Hamileliğinizin en mutlu anı hangisiydi?',
  ]],
] as const;

export type ForumQuestionSeed = {
  id: string;
  slug: string;
  question: string;
  sortOrder: number;
};

export const FORUM_QUESTION_SEEDS: ForumQuestionSeed[] = groups.flatMap(([slug, questions], group) =>
  questions.map((question, index) => ({
    id: `f17e0001-0000-4000-8000-${String(group * 5 + index + 1).padStart(12, '0')}`,
    slug,
    question,
    sortOrder: group * 10 + index + 1,
  })),
);

export function planForumQuestions(existing: {
  categoryIds: ReadonlyMap<string, string>;
  templateIds: ReadonlySet<string>;
}) {
  const categories = FORUM_QUESTION_NEW_CATEGORIES.filter((category) => !existing.categoryIds.has(category.slug));
  const known = new Map(existing.categoryIds);
  for (const category of categories) {
    known.set(category.slug, category.id);
  }
  const templates = [];
  const skipped: string[] = [];
  const missing: string[] = [];
  for (const seed of FORUM_QUESTION_SEEDS) {
    if (existing.templateIds.has(seed.id)) {
      skipped.push(seed.id);
      continue;
    }
    const categoryId = known.get(seed.slug);
    if (!categoryId) {
      missing.push(seed.slug);
      continue;
    }
    templates.push({
      id: seed.id,
      categoryId,
      question: seed.question,
      description: null,
      sortOrder: seed.sortOrder,
    });
  }
  return { categories, templates, skipped, missing: [...new Set(missing)] };
}
