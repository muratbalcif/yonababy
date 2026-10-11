import type { HospitalBagPriority, HospitalBagUnit } from '@yonababy/shared';

export type HospitalBagCategorySeed = {
  code: string;
  nameTr: string;
  nameEn: string;
  descriptionTr: string;
  descriptionEn: string;
  sortOrder: number;
};

export type HospitalBagItemSeed = {
  categoryCode: string;
  code: string;
  nameTr: string;
  nameEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  quantity: number;
  unit: HospitalBagUnit;
  priority: HospitalBagPriority;
  sortOrder: number;
};

const suggestionTr = 'Genel hazırlık önerisidir. Hastanenin kabul ettiği malzemeler farklı olabilir.';
const suggestionEn = 'A general packing suggestion. Accepted items differ by hospital.';

export const hospitalBagCategories: HospitalBagCategorySeed[] = [
  {
    code: 'MOTHER',
    nameTr: 'Anne için',
    nameEn: 'For Mother',
    descriptionTr: suggestionTr,
    descriptionEn: suggestionEn,
    sortOrder: 10,
  },
  {
    code: 'BABY',
    nameTr: 'Bebek için',
    nameEn: 'For Baby',
    descriptionTr: 'Yenidoğan bakımı hastanenin önerisine göre değişir. Uyku için yastık veya kalın gevşek örtü bu listede yoktur.',
    descriptionEn: 'Newborn care follows the hospital’s guidance. Pillows and thick loose covers are not on this list.',
    sortOrder: 20,
  },
  {
    code: 'DOCUMENTS',
    nameTr: 'Belgeler',
    nameEn: 'Documents',
    descriptionTr: 'Hastane, sigorta ve yatış işlemlerinin istediği belgeler farklı olabilir. Listeyi hastaneyle karşılaştırın.',
    descriptionEn: 'Hospitals, insurers, and admission desks may ask for different papers. Compare this list with the hospital.',
    sortOrder: 30,
  },
  {
    code: 'COMPANION',
    nameTr: 'Refakatçi için',
    nameEn: 'For Companion',
    descriptionTr: suggestionTr,
    descriptionEn: suggestionEn,
    sortOrder: 40,
  },
];

type Draft = {
  code: string;
  nameTr: string;
  nameEn: string;
  quantity: number;
  unit: HospitalBagUnit;
  priority: HospitalBagPriority;
  descriptionTr?: string;
  descriptionEn?: string;
};

function listed(categoryCode: string, rows: Draft[]): HospitalBagItemSeed[] {
  return rows.map((row, index) => ({
    categoryCode,
    code: row.code,
    nameTr: row.nameTr,
    nameEn: row.nameEn,
    descriptionTr: row.descriptionTr ?? null,
    descriptionEn: row.descriptionEn ?? null,
    quantity: row.quantity,
    unit: row.unit,
    priority: row.priority,
    sortOrder: (index + 1) * 10,
  }));
}

const snackTr = 'Atıştırmalık, hastanenin doğum öncesi açlık ve anestezi talimatına uygun olmalıdır. Hastane personeli onaylamadan doğum sırasında yiyecek önerilmez.';
const snackEn = 'Snacks should follow the hospital’s fasting and anesthesia instructions. Food during labor is not suggested unless hospital staff agrees.';

export const hospitalBagItems: HospitalBagItemSeed[] = [
  ...listed('MOTHER', [
    { code: 'mother-gown', nameTr: 'Önden açılabilen gecelik', nameEn: 'Front-opening nightgown', quantity: 2, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'mother-pajama', nameTr: 'Rahat pijama takımı', nameEn: 'Comfortable pajama set', quantity: 1, unit: 'set', priority: 'RECOMMENDED' },
    { code: 'mother-robe', nameTr: 'Sabahlık veya hırka', nameEn: 'Robe or cardigan', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'mother-slippers', nameTr: 'Kaymaz terlik', nameEn: 'Non-slip slippers', quantity: 1, unit: 'pair', priority: 'ESSENTIAL' },
    { code: 'mother-shower-slippers', nameTr: 'Duş terliği', nameEn: 'Shower slippers', quantity: 1, unit: 'pair', priority: 'OPTIONAL' },
    { code: 'mother-underwear', nameTr: 'Pamuklu iç çamaşırı', nameEn: 'Cotton underwear', quantity: 4, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'mother-pads', nameTr: 'Lohusa pedi veya doğum sonrası hijyen pedi', nameEn: 'Postpartum pads', quantity: 1, unit: 'pack', priority: 'ESSENTIAL' },
    { code: 'mother-nursing-bra', nameTr: 'Emzirme sütyeni', nameEn: 'Nursing bra', quantity: 2, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'mother-nursing-pads', nameTr: 'Göğüs pedi', nameEn: 'Nursing pads', quantity: 1, unit: 'pack', priority: 'OPTIONAL' },
    { code: 'mother-going-home', nameTr: 'Rahat hastane çıkış kıyafeti', nameEn: 'Comfortable going-home outfit', quantity: 1, unit: 'set', priority: 'ESSENTIAL' },
    { code: 'mother-socks', nameTr: 'Çorap', nameEn: 'Socks', quantity: 2, unit: 'pair', priority: 'RECOMMENDED' },
    { code: 'mother-toothbrush', nameTr: 'Diş fırçası', nameEn: 'Toothbrush', quantity: 1, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'mother-toothpaste', nameTr: 'Diş macunu', nameEn: 'Toothpaste', quantity: 1, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'mother-hairbrush', nameTr: 'Saç fırçası veya tarak', nameEn: 'Hairbrush or comb', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'mother-hair-tie', nameTr: 'Saç tokası', nameEn: 'Hair tie', quantity: 2, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'mother-lip-balm', nameTr: 'Dudak nemlendiricisi', nameEn: 'Lip balm', quantity: 1, unit: 'piece', priority: 'OPTIONAL' },
    { code: 'mother-soap', nameTr: 'Kokusuz duş jeli veya sabun', nameEn: 'Unscented shower gel or soap', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'mother-shampoo', nameTr: 'Şampuan', nameEn: 'Shampoo', quantity: 1, unit: 'piece', priority: 'OPTIONAL' },
    { code: 'mother-deodorant', nameTr: 'Deodorant', nameEn: 'Deodorant', quantity: 1, unit: 'piece', priority: 'OPTIONAL' },
    { code: 'mother-towel', nameTr: 'Havlu', nameEn: 'Towel', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'mother-face-towel', nameTr: 'Yüz havlusu', nameEn: 'Face towel', quantity: 1, unit: 'piece', priority: 'OPTIONAL' },
    { code: 'mother-laundry-bag', nameTr: 'Kirli çamaşır torbası', nameEn: 'Laundry bag', quantity: 2, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'mother-water-bottle', nameTr: 'Su matarası', nameEn: 'Water bottle', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'mother-phone', nameTr: 'Telefon', nameEn: 'Phone', quantity: 1, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'mother-charger', nameTr: 'Telefon şarj cihazı', nameEn: 'Phone charger', quantity: 1, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'mother-cable', nameTr: 'Uzun şarj kablosu', nameEn: 'Long charging cable', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'mother-medication-list', nameTr: 'Düzenli kullanılan ilaçların listesi', nameEn: 'List of regular medicines', quantity: 1, unit: 'list', priority: 'ESSENTIAL' },
    { code: 'mother-personal-medication', nameTr: 'Doktorun önerdiği kişisel ilaç ve malzemeler', nameEn: 'Personal medicines suggested by the clinician', quantity: 0, unit: 'as_needed', priority: 'RECOMMENDED' },
    { code: 'mother-glasses', nameTr: 'Gözlük veya lens malzemeleri', nameEn: 'Glasses or contact lens supplies', quantity: 0, unit: 'as_needed', priority: 'OPTIONAL' },
    { code: 'mother-snack', nameTr: 'Hafif atıştırmalık', nameEn: 'Light snack', quantity: 0, unit: 'as_needed', priority: 'OPTIONAL', descriptionTr: snackTr, descriptionEn: snackEn },
  ]),
  ...listed('BABY', [
    { code: 'baby-bodysuit', nameTr: 'Yenidoğan zıbın', nameEn: 'Newborn bodysuit', quantity: 4, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'baby-sleeper', nameTr: 'Yenidoğan tulum', nameEn: 'Newborn sleeper', quantity: 4, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'baby-going-home', nameTr: 'Bebek hastane çıkış takımı', nameEn: 'Baby going-home outfit', quantity: 1, unit: 'set', priority: 'RECOMMENDED' },
    { code: 'baby-hat', nameTr: 'Yenidoğan şapka', nameEn: 'Newborn hat', quantity: 2, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'baby-socks', nameTr: 'Bebek çorabı', nameEn: 'Baby socks', quantity: 3, unit: 'pair', priority: 'RECOMMENDED' },
    { code: 'baby-cardigan', nameTr: 'Mevsime uygun hırka', nameEn: 'Seasonal cardigan', quantity: 1, unit: 'piece', priority: 'OPTIONAL' },
    { code: 'baby-muslin', nameTr: 'Müslin örtü', nameEn: 'Muslin cloth', quantity: 2, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'baby-blanket', nameTr: 'İnce bebek battaniyesi', nameEn: 'Light baby blanket', quantity: 1, unit: 'piece', priority: 'RECOMMENDED', descriptionTr: 'İnce bir katmandır. Kalın gevşek örtü veya yastık bu listenin parçası değildir.', descriptionEn: 'A light layer. A thick loose cover or pillow is not part of this list.' },
    { code: 'baby-burp-cloth', nameTr: 'Ağız ve omuz bezi', nameEn: 'Burp cloth', quantity: 4, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'baby-diaper', nameTr: 'Yenidoğan bebek bezi', nameEn: 'Newborn diapers', quantity: 1, unit: 'small_pack', priority: 'ESSENTIAL' },
    { code: 'baby-cotton', nameTr: 'Parfümsüz pamuk veya hastaneye uygun temizlik malzemesi', nameEn: 'Unscented cotton or hospital-suitable cleansing supplies', quantity: 1, unit: 'pack', priority: 'RECOMMENDED' },
    { code: 'baby-changing-mat', nameTr: 'Bebek alt değiştirme örtüsü', nameEn: 'Changing mat', quantity: 2, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'baby-laundry-bag', nameTr: 'Kirli kıyafet poşeti', nameEn: 'Dirty-clothes bag', quantity: 2, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'baby-spare-outfit', nameTr: 'Bebek için yedek kıyafet seti', nameEn: 'Spare baby outfit', quantity: 2, unit: 'set', priority: 'RECOMMENDED' },
    { code: 'baby-car-seat', nameTr: 'Eve dönüş için uygun oto koltuğu', nameEn: 'Suitable car seat for the ride home', quantity: 1, unit: 'piece', priority: 'ESSENTIAL', descriptionTr: 'Araçla dönüşte bebek kucakta değil, uygun oto koltuğunda oturmalıdır.', descriptionEn: 'For a car ride home, the baby sits in a suitable car seat rather than on a lap.' },
    { code: 'baby-outer-layer', nameTr: 'Mevsime uygun dış katman', nameEn: 'Seasonal outer layer', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'baby-pacifier', nameTr: 'Emzik', nameEn: 'Pacifier', quantity: 1, unit: 'piece', priority: 'OPTIONAL', descriptionTr: 'Emzik herkes için gerekli değildir. Hastanenin beslenme önerisi esas alınır.', descriptionEn: 'A pacifier is not needed for everyone. Follow the hospital’s feeding guidance.' },
    { code: 'baby-bottle', nameTr: 'Biberon', nameEn: 'Bottle', quantity: 1, unit: 'piece', priority: 'OPTIONAL', descriptionTr: 'Biberon, mama ve diğer beslenme malzemeleri herkes için gerekli değildir.', descriptionEn: 'A bottle, formula, and other feeding supplies are not needed for everyone.' },
    { code: 'baby-nail-care', nameTr: 'Bebek tırnak bakım ürünü', nameEn: 'Baby nail care item', quantity: 1, unit: 'piece', priority: 'OPTIONAL' },
  ]),
  ...listed('DOCUMENTS', [
    { code: 'documents-id', nameTr: 'Anne kimlik kartı', nameEn: 'Mother’s identity card', quantity: 1, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'documents-admission', nameTr: 'Hastane kayıt veya yatış evrakları', nameEn: 'Hospital registration or admission papers', quantity: 1, unit: 'set', priority: 'ESSENTIAL' },
    { code: 'documents-file', nameTr: 'Gebelik takip dosyası', nameEn: 'Pregnancy records', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'documents-ultrasound', nameTr: 'Son ultrason raporları', nameEn: 'Recent ultrasound reports', quantity: 1, unit: 'set', priority: 'RECOMMENDED' },
    { code: 'documents-labs', nameTr: 'Son laboratuvar ve tetkik sonuçları', nameEn: 'Recent laboratory and test results', quantity: 1, unit: 'set', priority: 'RECOMMENDED' },
    { code: 'documents-blood-type', nameTr: 'Kan grubu bilgisi', nameEn: 'Blood type information', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'documents-medication-allergy', nameTr: 'Kullanılan ilaç ve alerji bilgileri', nameEn: 'Medicine and allergy information', quantity: 1, unit: 'list', priority: 'ESSENTIAL' },
    { code: 'documents-birth-plan', nameTr: 'Hekimin verdiği doğum planı veya talimatlar', nameEn: 'Birth plan or instructions from the clinician', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'documents-insurance', nameTr: 'Özel sağlık sigortası veya tamamlayıcı sigorta bilgileri', nameEn: 'Private or complementary insurance information', quantity: 1, unit: 'piece', priority: 'OPTIONAL' },
    { code: 'documents-extra', nameTr: 'Hastanenin istediği ek belgeler', nameEn: 'Extra papers the hospital asks for', quantity: 0, unit: 'as_needed', priority: 'RECOMMENDED' },
    { code: 'documents-companion-id', nameTr: 'Refakatçi kimliği', nameEn: 'Companion identity card', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'documents-emergency', nameTr: 'Acil iletişim numaraları', nameEn: 'Emergency contact numbers', quantity: 1, unit: 'list', priority: 'RECOMMENDED' },
  ]),
  ...listed('COMPANION', [
    { code: 'companion-phone', nameTr: 'Telefon', nameEn: 'Phone', quantity: 1, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'companion-charger', nameTr: 'Telefon şarj cihazı', nameEn: 'Phone charger', quantity: 1, unit: 'piece', priority: 'ESSENTIAL' },
    { code: 'companion-clothes', nameTr: 'Yedek kıyafet', nameEn: 'Change of clothes', quantity: 1, unit: 'set', priority: 'RECOMMENDED' },
    { code: 'companion-shoes', nameTr: 'Rahat ayakkabı veya terlik', nameEn: 'Comfortable shoes or slippers', quantity: 1, unit: 'pair', priority: 'RECOMMENDED' },
    { code: 'companion-toiletries', nameTr: 'Kişisel bakım malzemeleri', nameEn: 'Personal care items', quantity: 1, unit: 'set', priority: 'RECOMMENDED' },
    { code: 'companion-bottle', nameTr: 'Su matarası', nameEn: 'Water bottle', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'companion-snack', nameTr: 'Atıştırmalık', nameEn: 'Snack', quantity: 0, unit: 'as_needed', priority: 'OPTIONAL' },
    { code: 'companion-wallet', nameTr: 'Cüzdan ve ödeme araçları', nameEn: 'Wallet and payment methods', quantity: 1, unit: 'piece', priority: 'RECOMMENDED' },
    { code: 'companion-contacts', nameTr: 'Hastane ve yakınların telefon numaraları', nameEn: 'Phone numbers for the hospital and family', quantity: 1, unit: 'list', priority: 'RECOMMENDED' },
    { code: 'companion-power-bank', nameTr: 'Taşınabilir şarj cihazı', nameEn: 'Portable charger', quantity: 1, unit: 'piece', priority: 'OPTIONAL' },
  ]),
];
