import { hospitalBagItems } from './hospital-bag.catalog.js';

export type HospitalBagPackSeed = {
  code: string;
  titleTr: string;
  titleEn: string;
  descriptionTr: string;
  descriptionEn: string;
  sortOrder: number;
  categories: string[];
};

export type HospitalBagGuideSeed = {
  code: string;
  titleTr: string;
  titleEn: string;
  bodyTr: string;
  bodyEn: string;
  sortOrder: number;
};

export const hospitalBagPacks: HospitalBagPackSeed[] = [
  {
    code: 'MOTHER_BAG',
    titleTr: 'Anne Hastane Çantası',
    titleEn: 'Mother’s hospital bag',
    descriptionTr: 'Anne için sık hazırlanan eşyalar. Hastanenin kabul ettiği malzemeler farklı olabilir.',
    descriptionEn: 'Items often packed for the mother. Accepted supplies differ by hospital.',
    sortOrder: 10,
    categories: ['MOTHER'],
  },
  {
    code: 'BABY_BAG',
    titleTr: 'Bebek Hastane Çantası',
    titleEn: 'Baby’s hospital bag',
    descriptionTr: 'Bebek için sık hazırlanan eşyalar. Yenidoğan bakımı hastanenin önerisine göre değişir.',
    descriptionEn: 'Items often packed for the baby. Newborn care follows the hospital’s guidance.',
    sortOrder: 20,
    categories: ['BABY'],
  },
  {
    code: 'DOCUMENTS_BAG',
    titleTr: 'Belgeler ve Evraklar',
    titleEn: 'Papers and documents',
    descriptionTr: 'Yatışta sık istenen belgeler. Hastane ek evrak isteyebilir.',
    descriptionEn: 'Papers often asked for at admission. The hospital may ask for more.',
    sortOrder: 30,
    categories: ['DOCUMENTS'],
  },
  {
    code: 'COMPANION_BAG',
    titleTr: 'Refakatçi Çantası',
    titleEn: 'Companion bag',
    descriptionTr: 'Refakatçi için sık hazırlanan eşyalar. Hastanenin refakatçi kuralları farklı olabilir.',
    descriptionEn: 'Items often packed for a companion. Companion rules differ by hospital.',
    sortOrder: 40,
    categories: ['COMPANION'],
  },
  {
    code: 'FULL_BAG',
    titleTr: 'Tam Doğum Çantası',
    titleEn: 'Complete hospital bag',
    descriptionTr: 'Anne, bebek, belge ve refakatçi listeleri bir arada. Bu bir zorunluluk listesi değildir.',
    descriptionEn: 'Mother, baby, papers, and companion lists together. This is not a required list.',
    sortOrder: 50,
    categories: ['MOTHER', 'BABY', 'DOCUMENTS', 'COMPANION'],
  },
];

export function packItemCodes(categories: readonly string[]): string[] {
  return hospitalBagItems.filter((item) => categories.includes(item.categoryCode)).map((item) => item.code);
}

export const hospitalBagGuides: HospitalBagGuideSeed[] = [
  {
    code: 'when-to-pack',
    titleTr: 'Doğum çantası ne zaman hazırlanabilir?',
    titleEn: 'When can the hospital bag be packed?',
    bodyTr: 'Birçok kişi çantayı son haftalardan önce, sakin bir günde hazırlamayı tercih eder. Zamanlama kişiden kişiye değişir. Bu bir zorunluluk değildir.',
    bodyEn: 'Many people pack the bag on a calm day before the last weeks. Timing differs from person to person. This is not a requirement.',
    sortOrder: 10,
  },
  {
    code: 'mother-layout',
    titleTr: 'Anne için çanta düzeni',
    titleEn: 'Arranging the mother’s bag',
    bodyTr: 'Sık kullanılan eşyaları üst gözde tutmak aramayı azaltabilir. Düzen bir öneridir. Hastanenin kabul ettiği malzemeler farklı olabilir.',
    bodyEn: 'Keeping often used items in the top pocket can make them easier to find. The arrangement is a suggestion. Accepted supplies differ by hospital.',
    sortOrder: 20,
  },
  {
    code: 'baby-clothes',
    titleTr: 'Bebek için kıyafet seçimi',
    titleEn: 'Choosing clothes for the baby',
    bodyTr: 'Mevsime uygun, kolay giyilen katmanlar seçilebilir. Kalın gevşek örtü veya yastık bu listenin parçası değildir. Hastanenin yenidoğan önerisi esas alınır.',
    bodyEn: 'Seasonal layers that are easy to put on can be chosen. A thick loose cover or pillow is not part of this list. Follow the hospital’s newborn guidance.',
    sortOrder: 30,
  },
  {
    code: 'papers',
    titleTr: 'Hastaneye götürülecek belgeler',
    titleEn: 'Papers to take to the hospital',
    bodyTr: 'Kimlik, yatış evrakı ve gebelik dosyası sık istenen belgeler arasındadır. Hastane ek belge isteyebilir. Listeyi hastaneyle karşılaştırmak yerinde olur.',
    bodyEn: 'Identity, admission papers, and pregnancy records are often requested. The hospital may ask for more. Comparing the list with the hospital is useful.',
    sortOrder: 40,
  },
  {
    code: 'hospital-supplies',
    titleTr: 'Hastanenin sağladığı malzemeler',
    titleEn: 'Supplies the hospital provides',
    bodyTr: 'Bazı hastaneler ped, bebek bezi veya temel bakım malzemesini kendisi sağlar. Aynı eşyayı ikinci kez almak zorunda değilsiniz. Kabul edilen malzemeyi hastaneden öğrenmek yararlı olabilir.',
    bodyEn: 'Some hospitals provide pads, diapers, or basic care supplies. You do not have to pack the same item twice. Asking the hospital what it accepts can help.',
    sortOrder: 50,
  },
  {
    code: 'companion-prep',
    titleTr: 'Refakatçinin hazırlığı',
    titleEn: 'Preparing as a companion',
    bodyTr: 'Yedek kıyafet, şarj ve iletişim numaraları işe yarayabilir. Hastanenin refakatçi kuralları farklı olabilir.',
    bodyEn: 'A change of clothes, a charger, and contact numbers can be useful. Companion rules differ by hospital.',
    sortOrder: 60,
  },
  {
    code: 'season',
    titleTr: 'Mevsime göre ihtiyaçlar',
    titleEn: 'Needs by season',
    bodyTr: 'Sıcak veya soğuk günlerde katman sayısı değişebilir. Bu bir hava tahmini veya tıbbi talimat değildir.',
    bodyEn: 'The number of layers can change on warm or cold days. This is not a weather forecast or a medical instruction.',
    sortOrder: 70,
  },
];
