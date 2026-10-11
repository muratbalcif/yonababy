const GUIDE = 'T.C. Sağlık Bakanlığı Doğum Öncesi Bakım Yönetim Rehberi';
const GUIDE_URL = 'https://hsgm.saglik.gov.tr/depo/birimler/kadin-ve-ureme-sagligi-db/Rehberler/DOB_2026.pdf';
const VERSION = '2026';

export type PrenatalSeed = {
  code: string;
  titleTr: string;
  titleEn: string;
  descriptionTr: string;
  descriptionEn: string;
  startDay: number | null;
  endDay: number | null;
  category: string;
  testKind: string;
  recommendationType: string;
  screeningGroup: string | null;
  sourceName: string;
  sourceUrl: string;
  guidelineVersion: string;
  sortOrder: number;
};

function weekSpan(startWeek: number, endWeek: number): { startDay: number; endDay: number } {
  return { startDay: startWeek * 7, endDay: endWeek * 7 + 6 };
}

const first = weekSpan(0, 14);
const combined = weekSpan(11, 14);
const serum = weekSpan(16, 20);
const anomaly = weekSpan(18, 24);
const glucose = weekSpan(24, 28);
const follow = { startDay: 18 * 7, endDay: 38 * 7 + 6 };
const rh = weekSpan(28, 28);
const birth = weekSpan(36, 38);
const gbs = { startDay: 36 * 7, endDay: 37 * 7 + 6 };

export const PRENATAL_CATALOG: PrenatalSeed[] = [
  item('FIRST_VISIT', 'İlk gebelik muayenesi', 'First pregnancy visit', 'Gebeliğin ilk 14 haftasında yapılması yazılan ilk izlemdir. Daha geç fark edilen gebelikte de ilk izlem sayılır. Tanı veya risk skoru değildir.', 'The guide schedules the first visit within the first 14 weeks. A later first contact is still the first visit.', first, 'visit', 'VISIT', 'ROUTINE', null, 10),
  item('CBC', 'Tam kan sayımı', 'Complete blood count', 'İlk izlemde bakılması yazılan laboratuvar başlığıdır. Sonuç uygulama tarafından yorumlanmaz.', 'A laboratory heading listed for the first visit. The app does not interpret the result.', first, 'blood', 'LABORATORY', 'ROUTINE', null, 20),
  item('BLOOD_GROUP', 'Kan grubu ve Rh değerlendirmesi', 'Blood group and Rh', 'İlk izlemde gebenin ve eşinin kan grubuna bakılması yazılır. Anne Rh negatif ve baba Rh pozitifse indirekt Coombs hekim planına girer. Bu kayıt uyumsuzluk tanısı koymaz.', 'The first visit includes blood groups. Further Rh follow-up depends on those results and the clinician.', first, 'blood', 'LABORATORY', 'ROUTINE', null, 30),
  item('URINE', 'Tam idrar tetkiki ve uygun durumlarda idrar kültürü', 'Urinalysis and culture when indicated', 'İlk izlemde tam idrar tetkiki yazılır. Kültür, önceki izlemde alınmadıysa veya hekim uygun görürse eklenir. Herkese otomatik kültür görevi değildir.', 'Urinalysis is listed for the first visit. Culture is added when it was not done before or the clinician asks for it.', first, 'urine', 'LABORATORY', 'CONDITIONAL', null, 40),
  item('INFECTION', 'Enfeksiyon taramaları', 'Infection screening', 'Rehber ilk izlemde HBsAg ve, gebenin bilgi ve onayıyla, HIV testini yazar. Onay ve kapsam hekime aittir. Sonuç burada yorumlanmaz.', 'The guide lists HBsAg and, with the person’s information and consent, HIV testing at the first visit.', first, 'infection', 'LABORATORY', 'ROUTINE', null, 50),
  item('COMBINED', 'İkili kombine tarama', 'Combined screening', '11-14. haftalarda anlatılan bir tarama seçeneğidir. NIPT, üçlü veya dörtlü tarama ile birlikte zorunlu bir paket değildir. Yaptırmamak eksik bakım hükmü doğurmaz.', 'A screening option described for weeks 11–14. It is not a required package with the other screening choices.', combined, 'screening', 'SCREENING', 'OPTIONAL_SCREENING', 'ANEUPLOIDY', 60),
  item('NIPT', 'NIPT', 'NIPT', 'Hücre dışı DNA taraması bir seçenektir. Bu rehber metninde her gebelik için ayrı bir zorunlu satır olarak yer almaz. Aynı tarama grubundaki diğer testlerin yerine veya yanında hekim planına göre durur.', 'Cell-free DNA screening is an option. This guide text does not list it as a separate required task for every pregnancy.', { startDay: 10 * 7, endDay: 20 * 7 + 6 }, 'screening', 'SCREENING', 'OPTIONAL_SCREENING', 'ANEUPLOIDY', 70),
  item('TRIPLE', 'Üçlü tarama', 'Triple screening', '16-20. haftalarda, kombine test yapılmadıysa sunulan tarama seçeneğidir. Kombine test yapıldıysa rehber üçlü veya dörtlü testin ayrıca yapılmasını yazmaz.', 'Offered at 16–20 weeks if combined screening was not done. It is not an extra required test after combined screening.', serum, 'screening', 'SCREENING', 'OPTIONAL_SCREENING', 'ANEUPLOIDY', 80),
  item('QUAD', 'Dörtlü tarama', 'Quad screening', 'Üçlü tarama ile aynı pencerede bir seçenektir. Üçlü ve dörtlü test birlikte zorunlu değildir.', 'An alternative in the same window as triple screening. The two are not both required.', serum, 'screening', 'SCREENING', 'OPTIONAL_SCREENING', 'ANEUPLOIDY', 90),
  item('AFP', 'Maternal serum AFP değerlendirmesi', 'Maternal serum AFP', 'Nöral tüp taraması için anılır. Ayrıntılı ultrason yapılabiliyorsa rehber, AFP’yi onun yerine zorunlu ikinci bir görev olarak yazmaz.', 'Mentioned for neural-tube screening. The guide does not add it as a second required task when a detailed ultrasound is done.', { startDay: 16 * 7, endDay: 24 * 7 + 6 }, 'screening', 'SCREENING', 'OPTIONAL_SCREENING', 'NEURAL_TUBE', 100),
  item('ANOMALY_US', 'Ayrıntılı ultrason', 'Detailed ultrasound', '18-24. haftalarda fetal anomali taraması için yazılan görüntülemedir. Uygulama görüntüyü yorumlamaz.', 'Imaging listed for fetal anomaly screening at 18–24 weeks. The app does not read the scan.', anomaly, 'ultrasound', 'IMAGING', 'ROUTINE', null, 110),
  item('GLUCOSE', 'Gebelik diyabeti taraması / OGTT', 'Gestational diabetes screening', '24-28. haftalarda anlatılır. 50 g, 75 g veya 100 g yöntemi hekimin protokolüne bağlıdır. Erken test yalnız rehberdeki risk ölçütleri varsa gündeme gelir. Sonuç burada tanıya çevrilmez.', 'Described for weeks 24–28. The method follows the clinician’s protocol. An earlier test is only for the guide’s risk criteria.', glucose, 'glucose', 'LABORATORY', 'CONDITIONAL', 'GLUCOSE', 120),
  item('FOLLOW_UP_LABS', 'Gebelik takip kan ve idrar kontrolleri', 'Follow-up blood and urine checks', '18-24, 28-32 ve 36-38. hafta izlemlerinde kan sayımı ve idrarın yeniden bakılması yazılır. Tek bir kaçırılmış test hükmü değildir.', 'Repeat blood count and urinalysis are written into the later visits. This is not a single missed-test ruling.', follow, 'follow_up', 'LABORATORY', 'ROUTINE', null, 130),
  item('RH_FOLLOW', 'Rh uygunsuzluğuna yönelik ek kontroller', 'Extra Rh follow-up', 'Anne Rh negatif, baba Rh pozitif ve ilk indirekt Coombs negatifse 28. haftada tekrarı yazılır. Bu koşul yoksa herkese açık bir görev değildir.', 'A 28-week repeat is described only for the stated Rh pattern. It is not a task for every pregnancy.', rh, 'rh', 'LABORATORY', 'CONDITIONAL', null, 140),
  item('GROWTH', 'Fetal büyüme değerlendirmeleri', 'Fetal growth checks', 'İzlemlerde rahim yüksekliği ile haftanın uyumuna bakılması yazılır. Ek ultrason hekim kararıdır. Büyüme burada sınıflanmaz.', 'Visits include a fundal-height check. Extra ultrasound is the clinician’s decision.', follow, 'growth', 'MONITORING', 'ROUTINE', null, 150),
  item('NST', 'NST', 'Non-stress test', 'Her gebelik için rutin bir satır değildir. İstenip istenmeyeceği ve zamanı hekime aittir.', 'Not a routine line for every pregnancy. Whether and when to do it belongs to the clinician.', { startDay: 28 * 7, endDay: 41 * 7 + 6 }, 'monitoring', 'MONITORING', 'DOCTOR_DECISION', null, 160),
  item('GBS', 'GBS taraması', 'GBS screening', '2026 rehberinin dört izlem listesinde her gebelik için ayrı bir GBS kültürü satırı görülmedi. Yerel protokol veya hekim isterse 36-37. haftalar sık kullanılan penceredir. Zorunlu görev olarak gösterilmez.', 'The four-visit list reviewed here does not set a universal GBS culture. Follow the local protocol or the clinician.', gbs, 'infection', 'LABORATORY', 'DOCTOR_DECISION', null, 170),
  item('BIRTH_REVIEW', 'Doğum öncesi değerlendirme', 'Pre-birth review', '36-38. haftalardaki dördüncü izlemdir. Doğum şekli veya risk kararı uygulama tarafından verilmez.', 'The fourth visit, at 36–38 weeks. The app does not decide the birth plan.', birth, 'visit', 'VISIT', 'ROUTINE', null, 180),
];

function item(
  code: string,
  titleTr: string,
  titleEn: string,
  descriptionTr: string,
  descriptionEn: string,
  days: { startDay: number; endDay: number },
  category: string,
  testKind: string,
  recommendationType: string,
  screeningGroup: string | null,
  sortOrder: number,
): PrenatalSeed {
  return {
    code,
    titleTr,
    titleEn,
    descriptionTr,
    descriptionEn,
    startDay: days.startDay,
    endDay: days.endDay,
    category,
    testKind,
    recommendationType,
    screeningGroup,
    sourceName: GUIDE,
    sourceUrl: GUIDE_URL,
    guidelineVersion: VERSION,
    sortOrder,
  };
}
