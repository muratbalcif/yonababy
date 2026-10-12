import { GUIDE_NOTICE, GUIDE_NUMBER, GUIDE_PUBLISHER, GUIDE_TITLE, GUIDE_URL, GUIDE_VERIFIED_ON, GUIDE_YEAR, readingMinutes } from './guide.copy.js';

export type GuideDraftSource = {
  sourceTitle: string;
  publisher: string;
  sourceUrl: string;
  publicationYear: number;
  publicationNumber: string;
  sourcePageStart: number;
  sourcePageEnd: number;
  verifiedAt: string;
};

export type GuideDraft = {
  slug: string;
  categorySlug: string;
  titleTr: string;
  summaryTr: string;
  bodyTr: string;
  minPregnancyDay: number | null;
  maxPregnancyDay: number | null;
  readingMinutes: number;
  sortOrder: number;
  sources: GuideDraftSource[];
};

const source = (start: number, end: number): GuideDraftSource => ({
  sourceTitle: GUIDE_TITLE,
  publisher: GUIDE_PUBLISHER,
  sourceUrl: GUIDE_URL,
  publicationYear: GUIDE_YEAR,
  publicationNumber: GUIDE_NUMBER,
  sourcePageStart: start,
  sourcePageEnd: end,
  verifiedAt: GUIDE_VERIFIED_ON,
});

function span(startWeek: number, endWeek: number): { minPregnancyDay: number; maxPregnancyDay: number } {
  return { minPregnancyDay: startWeek * 7, maxPregnancyDay: endWeek * 7 + 6 };
}

function draft(
  input: Omit<GuideDraft, 'readingMinutes' | 'bodyTr' | 'sources'> & {
    body: string;
    more?: string;
    pages: Array<[number, number]>;
    questions: string[];
  },
): GuideDraft {
  const closing = 'Sayfadaki aralık, bu cümlenin dayandığı rehber bölümüdür. Aralık dışında kalan bir öneri bu yazıya sonradan eklenmez.';
  const bodyTr = [input.body.trim(), input.more?.trim() ?? '', closing, '## Doktoruna sorabileceğin sorular', ...input.questions.map((item) => `- ${item}`), GUIDE_NOTICE].filter((part) => part !== '').join('\n\n');
  return {
    slug: input.slug,
    categorySlug: input.categorySlug,
    titleTr: input.titleTr,
    summaryTr: `${input.summaryTr} Bu kayıt taslak kalır ve uzman incelemesi bitmeden mobil listede yer almaz.`,
    bodyTr,
    minPregnancyDay: input.minPregnancyDay,
    maxPregnancyDay: input.maxPregnancyDay,
    readingMinutes: readingMinutes(bodyTr),
    sortOrder: input.sortOrder,
    sources: input.pages.map(([start, end]) => source(start, end)),
  };
}

const first = span(0, 14);
const second = span(18, 24);
const third = span(28, 32);
const fourth = span(36, 38);
const throughBirth = span(0, 38);
const glucose = span(0, 28);
const rh = span(0, 28);
const iron = span(16, 38);
const vitamin = span(12, 38);
const late = span(28, 38);

export const GUIDE_CATEGORIES = [
  { slug: 'gebelik-takibi', titleTr: 'Gebelik Takibi', titleEn: 'Pregnancy follow-up', description: 'Dört temel izlem ve ilk muayenede nelerin konuşulduğu.', sortOrder: 10 },
  { slug: 'tahliller-ve-taramalar', titleTr: 'Tahliller ve Taramalar', titleEn: 'Tests and screening', description: 'Kan, idrar ve taramaların rehberde yazılan yeri.', sortOrder: 20 },
  { slug: 'anne-sagligi', titleTr: 'Anne Sağlığı', titleEn: 'Maternal health', description: 'Tansiyon, anemi ve gecikmeden bildirilmesi yazılan belirtiler.', sortOrder: 30 },
  { slug: 'beslenme-ve-destekler', titleTr: 'Beslenme ve Destekler', titleEn: 'Nutrition and supplements', description: 'Kilo aralığı, demir ve D vitamini hakkında genel bilgi.', sortOrder: 40 },
  { slug: 'asilar-ve-koruyucu-saglik', titleTr: 'Aşılar ve Koruyucu Sağlık', titleEn: 'Vaccines and preventive care', description: 'Bağışıklama ve ağız-diş sağlığı akışının özeti.', sortOrder: 50 },
  { slug: 'doguma-hazirlik', titleTr: 'Doğuma Hazırlık', titleEn: 'Birth preparation', description: 'Son trimester izlemleri ve hekim görüşmesine hazırlık.', sortOrder: 60 },
] as const;

export const GUIDE_DRAFTS: GuideDraft[] = [
  draft({
    slug: 'gebelikte-ilk-izlem',
    categorySlug: 'gebelik-takibi',
    titleTr: 'Gebelikte ilk izlem: İlk 14 hafta',
    summaryTr: 'İlk izlemin gebeliğin ilk on dört haftasında planlandığını, daha geç fark edilen gebeliğin de ilk izlem sayıldığını anlatır. Muayene, öykü, laboratuvar ve danışmanlığın çerçevesini verir. Sonuç yorumlamaz. Kaynak, 2026 doğum öncesi bakım yönetim rehberinin birinci izlem bölümüdür.',
    ...first,
    sortOrder: 10,
    pages: [[1, 13]],
    questions: [
      'Bu görüşme benim için ilk izlem mi sayılıyor?',
      'Bir sonraki izlem hangi haftalar için planlandı?',
      'Bugün konuşulan testlerden hangisini yaptırmadığım kayda geçti?',
    ],
    body: `## İlk görüşme ne zaman yazılır?
2026 doğum öncesi bakım yönetim rehberi, ilk izlemin gebeliğin ilk on dört haftası içinde yapılmasını ister. On dördüncü haftadan sonra fark edilen bir gebelik de, haftası ne olursa olsun, ilk izlem kabul edilir. Bu durumda ilk izlemin bütün adımları uygulanır ve o haftaya ait izlem adımları da eklenir. Uygulama bunu bir risk puanına çevirmez.

## Görüşmede neler ele alınır?
Rehber, sağlık çalışanından gebenin adıyla karşılanmasını, soru sorabileceğinin söylenmesini ve mahremiyetin korunmasını ister. Öyküde kimlik ve iletişim bilgisi, akraba evliliği, yaşam koşulları, eğitim ve sosyal güvence konuşulabilir. Soy geçmişinde kalıtsal hastalıklar sorulur. Alışkanlıklar arasında sigara, alkol, uyuşturucu ve toprak gibi madde yeme yer alır. Tıbbi öyküde kronik hastalıklar, enfeksiyonlar, aile içi şiddet, kan nakli, talasemi ve spinal musküler atrofi taşıyıcılığı, ameliyatlar, ilaç alerjisi, sürekli ilaçlar, takviyeler ve aşılar vardır. Obstetrik öykü önceki gebeliklerin nasıl bittiğini, doğum kilosunu, erken doğumu ve emzirme süresini içerir. Mevcut gebelikte son adetin ilk günü, adet düzeni ve tahmini doğum tarihi konuşulur. Son adet bilinmiyorsa veya şüpheliyse gebelik yaşı ultrason raporlarıyla belirlenir.

## Yakınmalar ve tehlike işaretleri
Bulantı, kusma, sık idrara çıkma, meme hassasiyeti, kabızlık, mide yanması, nefes darlığı, çarpıntı ve halsizlik gibi yakınmalar sorulur. Vajinal kanama, yüksek ateş, karın ağrısı, baş ağrısı, solunum güçlüğü ve günlük işlerin yapılamaması tehlike işareti olarak ayrıca sorulur. İlaç, takviye ve seyahat öyküsü de ilk görüşmenin parçasıdır.

## Kayıt ve sonraki randevu
Yapılan tarama ve tanı işlemleri sözlü anlatılarak kayda geçer. Önerilip reddedilen işlemler de yazılır. Bir sonraki izlem tarihi belirlenir. Bu yazı o tarihi sizin yerinize seçmez.`,
  }),
  draft({
    slug: 'ikinci-gebelik-izlemi',
    categorySlug: 'gebelik-takibi',
    titleTr: 'İkinci gebelik izlemi',
    summaryTr: 'İkinci izlemin 18 ile 24. haftalar arasında yazıldığını anlatır. Kilo, rahim yüksekliği, kan sayımı, idrar ve anomali taramasının bu penceredeki yerini özetler. Hangi taramanın size uygun olduğuna karar vermez. Kaynak, 2026 rehberinin ikinci izlem bölümüdür.',
    ...second,
    sortOrder: 20,
    pages: [[14, 17], [6, 6]],
    questions: [
      'Bu izlem 18-24. hafta penceresine denk geliyor mu?',
      'Ayrıntılı ultrason bu gebelikte yapıldı mı?',
      'Kombine test yapılmadıysa üçlü veya dörtlü tarama konuşuldu mu?',
    ],
    body: `## Zaman ve süre
Rehber ikinci izlemi gebeliğin 18 ile 24. haftaları arasına yazar. Sağlık çalışanından bu görüşmeye ayrıca zaman ayırmasını ister. İletişim adımları birinci izlemle aynıdır.

## Öykü yeniden okunur
Kişisel bilgiler, soy geçmişi, alışkanlıklar, tıbbi ve obstetrik öykü gözden geçirilir. Sigara, alkol ve madde kullanımı yeniden sorulur. Birinci izlemden sonra çıkan yakınmalar ve tehlike işaretleri konuşulur. Demir ve diğer ilaçların kullanılıp kullanılmadığı kayda geçer. Başlanmış desteklerin sürdüğü kontrol edilir.

## Muayene
Birinci izlemdeki fizik muayene tekrarlanır. Kilo alımı, rehberdeki ideal kilo tablosuna göre değerlendirilir. Venöz tromboemboli formu doldurulur veya gözden geçirilir. Rahim yüksekliği beklenen haftaya göre dört santimetreden fazla büyük veya küçükse sevk yazılır. Bu farkı uygulama ölçmez.

## Laboratuvar ve tarama
Tam idrar tahlili yenilenir. Ketona veya iki artı proteine sevk, bir artı proteine testin tekrarı yazılır. Önceki izlemde idrar kültürü alınmadıysa kültür alınır. Asemptomatik bakteriüri saptanırsa tedavi başlanması rehberde sağlık çalışanına yazılır. Antibiyotik adı bu yazıda yoktur. Önceki kan sonuçları gözden geçirilir ve tam kan sayımı tekrarlanır.

Yüksek risk grubunda olmayan gebelere 24-28. haftalar arasında 50 gram oral glukoz tarama testi konusunda bilgi verilmesi yazılır. Ayrıntı kan şekeri yazısındadır. 18-24. haftalar arasında fetal anomali taraması sağlanır. Ultrasonla anomali taraması yapılamıyorsa nöral tüp defekti için maternal serum AFP bakılması yazılır. Geçirilmiş rahim ameliyatı olanlarda plasenta yerleşimi ve yapışma ayrıca değerlendirilir. Erken doğum öyküsü varsa transvajinal ultrasonla servikal uzunluk bakılması yazılır.

Kromozom taraması isteyen ve ilk izlemde kombine test yaptırmamış gebeye üçlü veya dörtlü test sağlanır. Kombine test yapıldıysa rehber, aynı amaçla üçlü veya dörtlü testin ayrıca yapılmasını yazmaz. İncelenen 2026 metni NIPT adını rutin bir satır olarak kullanmaz. Bu yazı NIPT’yi bakanlık önerisi gibi sunmaz.

## Danışmanlık
Bebek hareketlerinin hissedilmemesi, hızlı kilo alımı ve tehlike işaretleri konuşulur. Ağız ve diş sağlığı eğitimi verilir. Gebe okulu bulunan bir kuruma yönlendirme de bu izlemin parçasıdır. Sevk gerektiren bir durum varsa birinci izlemdeki sevk başlığı yeniden uygulanır.`,
  }),
  draft({
    slug: 'ucuncu-gebelik-izlemi',
    categorySlug: 'gebelik-takibi',
    titleTr: 'Üçüncü gebelik izlemi',
    summaryTr: 'Üçüncü izlemin 28 ile 32. haftalar arasında yazıldığını anlatır. Kan basıncının bu dönemden sonra daha sık ölçülmesi, ödemin yeri ve Rh takibinin koşulunu özetler. Preeklampsi tanısı koymaz. Kaynak, 2026 rehberinin üçüncü izlem bölümüdür.',
    ...third,
    sortOrder: 30,
    pages: [[18, 21]],
    questions: [
      '32. haftadan sonra tansiyonu ne sıklıkla ölçmem istendi?',
      'Ellerde veya göz kapaklarında şişlik olursa kime haber vereceğim?',
      'Rh takibim varsa 28. haftadaki indirekt Coombs planı net mi?',
    ],
    body: `## Zaman
Rehber üçüncü izlemi 28 ile 32. haftalar arasına yerleştirir. Önceki öykü, alışkanlıklar ve ilaçlar yeniden gözden geçirilir. İkinci izlemden sonra çıkan yakınmalar ve tehlike işaretleri sorulur. Demir, diğer ilaçlar ve takviyelerin sürdüğü kayda geçer.

## Muayene ve ödem
Fizik muayene tekrarlanır. Kilo ve venöz tromboemboli riski değerlendirilir. Rahim yüksekliğinin beklenen haftadan dört santimetreden fazla sapması sevk nedeni olarak yazılır. Gebeliğin son aylarında ayaklarda, hidrostatik basınca bağlı ödem görülebileceği belirtilir. Eller ve göz kapakları gibi vücudun üst kısmındaki ödemin preeklampsinin ilk belirtisi olabileceği yazılır. Bu yüzden preeklampsi belirtilerinin sorulması önerilir. Ayaktaki her şişlik tek başına tanı değildir. Üst kısımdaki ödemi hekime bildirin.

## Tansiyon sıklığı
Rehber, 32. haftadan doğuma kadar haftada bir kan basıncı ölçülmesini önerir. Değer 130/80 mmHg üzerindeyse doktora başvurulması yönünde danışmanlık verilir. Ölçümü uygulama yorumlamaz.

## Laboratuvar
Tam idrar tahlili yenilenir. Keton veya iki artı protein sevki, bir artı protein tekrarı yine yazılır. İdrar kültürü alınır ve asemptomatik bakteriüri varsa tedavi başlanması sağlık çalışanına bırakılır. Tam kan sayımı yaptırılır. Rh uygunsuzluğu varsa indirekt Coombs testi sağlanır. Rehber, 28. haftadan itibaren indirekt Coombs negatifse anti-D immünoglobulin yapılabileceğini yazar. Doz ve ürün seçimi bu metinde yoktur. Önceki izlemlerin sonuçları ve plasenta değerlendirmesi, özellikle geçirilmiş rahim ameliyatında, yeniden ele alınır.

## Doğuma yaklaşan konular
Bebek hareketinin hissedilmemesi, hızlı kilo, doğum eylemi, doğumun hangi kuruluşta olacağı, emzirme ve doğum sonrası üreme sağlığı danışmanlığı eklenir. Demir, D vitamini ve gerekiyorsa tetanos bağışıklaması önceki izlemden sürdürülür. Gebe bilgilendirme sınıfı olan bir kuruma yönlendirme de yazılır.`,
  }),
  draft({
    slug: 'dorduncu-gebelik-izlemi',
    categorySlug: 'gebelik-takibi',
    titleTr: 'Dördüncü gebelik izlemi',
    summaryTr: 'Dördüncü izlemin 36 ile 38. haftalar arasında yazıldığını anlatır. Doğum belirtileri, ultrason başlıkları ve hemoglobin için yazılan sevk eşiğini özetler. Doğum şekline karar vermez. Kaynak, 2026 rehberinin dördüncü izlem bölümüdür.',
    ...fourth,
    sortOrder: 40,
    pages: [[22, 25]],
    questions: [
      'Doğumun planlandığı kuruluş ve ulaşım net mi?',
      'Kanama, su gelmesi veya sancı olursa nereye gideceğim?',
      'Son kan sayımım sevk eşiğinin altında mıydı?',
    ],
    body: `## Zaman
Rehber dördüncü izlemi 36 ile 38. haftalar arasına yazar. Öykü, alışkanlıklar, üçüncü izlemden sonraki yakınmalar ve tehlike işaretleri yeniden sorulur. Demir ve diğer desteklerin sürdüğü kontrol edilir.

## Muayene
Fizik muayene, kilo ve venöz tromboemboli formu tekrarlanır. Rahim yüksekliğindeki dört santimetrelik sapma yine sevk nedenidir. Obstetrik ultrasonla fetüs sayısı, kalp atımı, biyometrik ölçüler, plasenta yeri ve amniyotik sıvı değerlendirilmesi yazılır. Geçirilmiş rahim ameliyatında plasenta yapışması ayrıca ele alınır. Üst vücut ödemi ve preeklampsi belirtileri sorulur. 32. haftadan itibaren haftada bir tansiyon ve 130/80 mmHg üzerinde doktora başvuru danışmanlığı sürer. Emzirmeye yönelik meme muayenesi ve önde gelen kısmın belirlenmesi de bu izlemdedir. Uygulama doğum şeklini seçmez.

## Laboratuvar
Tam idrar tahlili yenilenir. Kültür, önceki izlemlerde alınmadıysa alınır. Tam kan sayımı yapılır. Hemoglobin 10 g/dL altında ise anemi yönetimi için uygun kuruluşa sevk yazılır. Bu eşik, ilk izlemdeki 11 g/dL ifadesinden ayrıdır. İkisini de hekim birlikte okur. Sonuç burada anemi tanısına çevrilmez.

## Doğum konuşması
Bebek hareketinin azalması, hızlı kilo, kanama, su gelmesi ve sancı gibi doğum eylemi belirtileri, doğumun yeri, anne sütü ve doğum sonrası üreme sağlığı danışmanlığı verilir. Demir, D vitamini ve gerekiyorsa tetanos şeması sürdürülür. Sonraki randevu kayda geçer.`,
    more: `Kayıt başlığı dördüncü izlemde de durur. Yapılan işlem sözlü anlatılır, reddedilen işlem yazılır ve sonraki tarih randevu kartıyla belirlenir. Doğum şekli bu kartta kilitlenmez. Emzirme muayenesi bir engel aramak içindir, emziremeyeceğiniz hükmü değildir.`,
  }),
  draft({
    slug: 'ilk-muayenede-degerlendirme',
    categorySlug: 'gebelik-takibi',
    titleTr: 'İlk gebelik muayenesinde neler değerlendirilir?',
    summaryTr: 'İlk fizik muayenede boy, kilo, tansiyon, nabız, anemi görünümü ve gebelik haftasıyla rahim büyümesinin uyumunun yazıldığını anlatır. Risk formunun sevk kapısı olduğunu söyler. Formu sizin yerinize doldurmaz. Kaynak, 2026 rehberinin fizik muayene ve risk formu sayfalarıdır.',
    ...first,
    sortOrder: 50,
    pages: [[5, 7], [27, 30]],
    questions: [
      'Bugünkü tansiyon ölçümüm tekrar istendi mi?',
      'Risk formunda evet denen bir başlık var mı ve sevk planı yazıldı mı?',
      '11-14. hafta ultrason ve kombine test bana anlatıldı mı?',
    ],
    body: `## Ölçülenler
Rehber ilk fizik muayenede boy ve kilonun, beden kütle indeksiyle birlikte kaydedilmesini ister. İndeks 18,5 kg/m2 altında veya 30 kg/m2 ve üzerindeyse diyetisyene yönlendirme yazılır. Zayıf ve normal ağırlıktaki gebelerde ayda en fazla iki kilo, kilolu ve obez gebelerde ayda en fazla bir kilo alımı önerildiği cümlesi de bu bölümde durur. Ayrıntılı tablo kilo yazısındadır.

Kan basıncı ölçülür. 140 mmHg sistolik ve/veya 90 mmHg diyastolik ve üzeri, gebelikte yüksek tansiyon kabul edilir. Yüksek değerde en az iki ölçüm ve kadın hastalıkları ve doğum uzmanına sevk yazılır. 130/80 mmHg üzeri değerlerde iki hafta günlük takip önerilir. 160 ve/veya 110 mmHg ve üzerinde ölçüm on beş dakika sonra tekrarlanır. Hâlâ yüksekse rehber, acil obstetrik bakım algoritmasına göre tedavi başlanıp 112 ile sevk edilmesini sağlık çalışanına yazar. Nabız dakikada 60’ın altı veya 100’ün üstü ayrıca değerlendirilir.

## Bakılan diğer bulgular
Anemi görünümü, göğüs ve kalp dinlemesi, pretibial ödem, varis, gebelik haftasıyla rahim büyümesinin uyumu ve semptomatik cinsel yolla bulaşan enfeksiyon bulgusu kayda girer. Fetal kalp atımının dakikada 110-160 aralığında olduğu ve el Doppleri ile 16. haftadan itibaren duyulabileceği yazılır. Döküntü, peteşi, kaşıntı izi ve sarılık gibi tehlike işaretleri de aranır.

## Risk formu
Muayeneden sonra risk değerlendirme formu doldurulur. Formda tıbbi öykü, obstetrik öykü ve mevcut gebelik başlıkları vardır. En az bir başlığa evet denirse gebe, kadın hastalıkları ve doğum uzmanı bulunan bir kuruluşa sevk edilir. Uzmanın önerisine göre izlem birinci veya ikinci basamakta sürer ve izlem sayısı artabilir. Formda risk çıkmaması, sonradan sevk gerektiren bir durum olmayacağı anlamına gelmez. Rehber bunu açıkça hatırlatır.

Preeklampsi için majör ve minör risk listesi de ilk izlemdedir. Majörlerden en az bir veya minörlerden en az iki varsa ve engel yoksa rehber, 12. haftadan itibaren sağlık çalışanının 80-150 mg/gün aspirin başlayabileceğini yazar. Bu aralık kişiye talimat değildir. Aspirin bu uygulamada başlatılmaz.

## Anlatılan taramalar
Rehber, fetal anomali ve kromozom taramaları hakkında bilgilendirme ister ve kromozom anomalilerinin tedavisinin mümkün olmadığını anlatmayı yazar. Adı geçen seçenekler şunlardır: 11-14. haftalarda ense saydamlığı ve kombine test, 16-20. haftalarda maternal serum AFP, kombine test yapılmadıysa 16-20. haftalarda üçlü veya dörtlü test, 18-24. haftalarda anomali ultrasonu, koryon villus örneklemesi veya amniyosentez. İncelenen metin NIPT’yi bu listede saymaz.`,
  }),
  draft({
    slug: 'gebelikte-tam-kan-sayimi',
    categorySlug: 'tahliller-ve-taramalar',
    titleTr: 'Gebelikte tam kan sayımı',
    summaryTr: 'Tam kan sayımının ilk izlemde ve sonraki izlemlerde yenilendiğini anlatır. Hemoglobin ve MCV için rehberde yazılan eşikleri, sevk cümlelerini bozmadan aktarır. Sonucu kansızlık tanısına çevirmez. Kaynak, 2026 rehberinin laboratuvar ve dördüncü izlem sayfalarıdır.',
    ...throughBirth,
    sortOrder: 60,
    pages: [[8, 8], [15, 15], [20, 20], [24, 24]],
    questions: [
      'Son kan sayımım hangi izlemde istendi?',
      'Hemoglobin ve MCV değerlerim hekim tarafından nasıl okundu?',
      'Kontrol için verilen 2-4 haftalık süre bana yazıldı mı?',
    ],
    body: `## Nerede tekrarlanır?
Rehber tam kan sayımını birinci izlemin laboratuvar başlıklarına yazar. İkinci, üçüncü ve dördüncü izlemlerde sayımın yenilenmesi de ayrıca geçer. Tek bir kaçırılmış test, bu yazıda eksik bakım hükmü değildir.

## İlk izlemde yazılan eşikler
Mikrositer anemi, hemoglobin 11 g/dL altında ve MCV 80 fL altında birlikte yazılır. Bu durumda mümkünse ferritin bakılarak demir tedavisine başlanması sağlık çalışanına bırakılır. Ferritin 30 µg/L üzerindeyse diğer anemi nedenlerinin araştırılması yazılır. Kontrol 2-4 hafta sonradır. Hemoglobin yükselmezse sevk edilir. Demir eksikliği olmayan gebede MCV 80 fL altındaysa talasemi taramasına yönlendirme yazılır. Bu sayılar tanı kuralı olarak uygulamaya kopyalanmaz. Laboratuvarın birimini ve hekimin yorumunu sorun.

## Dördüncü izlem
36-38. haftalarda hemoglobin 10 g/dL altında ise anemi yönetimi için sevk yazılır. Bu eşik, ilk izlemdeki 11 g/dL cümlesinden farklıdır. İkisi de rehberde durur. Hangisinin sizin sonucunuza uygulanacağı hekime aittir.

## Acil eşik ayrıdır
Sevk kriterlerinde hemoglobin 7 g/dL ve altı, ciddi anemi bulgularıyla birlikte acil müdahale ve acil sevk nedeni olarak yazılır. Bu belirtiyi sonraki kontrole bırakmayın.

## Bu yazının yapmadığı şey
Kan sayımını evde yorumlamak, demir miligramı seçmek veya talasemi taşıyıcılığına karar vermek bu metnin işi değildir. Akış çizelgesi klinisyen içindir.`,
    more: `Önceki izlemlerin sonuçları sonraki görüşmede yeniden okunur. Eksik kalan sayım, o izlemin laboratuvar cümlesine göre tamamlanır. Farklı laboratuvarların birimleri aynı görünmeyebilir. Çıktıyı kontrole götürün ve hemoglobin ile MCV’nin birlikte mi okunduğunu sorun. Tek başına düşük görünen bir sayıyı bu yazı anemi ilan etmez.`,
  }),
  draft({
    slug: 'gebelikte-idrar-testleri',
    categorySlug: 'tahliller-ve-taramalar',
    titleTr: 'Gebelikte idrar testleri',
    summaryTr: 'Tam idrar tahlilinin dört izlemde yenilendiğini ve protein ile keton için yazılan sevk adımlarını anlatır. Kültürün her izlemde aynı cümleyle yazılmadığını belirtir. İdrar yolu enfeksiyonu tanısı koymaz. Kaynak, 2026 rehberinin laboratuvar başlıklarıdır.',
    ...throughBirth,
    sortOrder: 70,
    pages: [[8, 8], [15, 16], [19, 20], [24, 24]],
    questions: [
      'Son idrar tahlilinde protein veya keton çıktı mı?',
      'Kültür bu gebelikte alındı mı, alınmadıysa neden?',
      'Bir artı protein sonrası tekrar tahlil planlandı mı?',
    ],
    body: `## Tam idrar tahlili
Rehber tam idrar tahlilini birinci izlemde ister. İkinci, üçüncü ve dördüncü izlemlerde tahlilin yenilenmesi yazılır. Ketona veya iki artı proteine sevk, bir artı proteine tahlilin tekrarı dört izlemde de aynı cümleyle durur. Tek artı protein kendi başına sevk hükmü olarak yazılmaz. Tekrarın sonucunu hekim okur.

## Kültür ne zaman yazılır?
Birinci izlem başlığı tam idrar tahlili ve idrar kültürünü birlikte anar. Kültürde asemptomatik bakteriüri saptanırsa tedavi başlanması sağlık çalışanına yazılır. İkinci izlemde kültür, önceki izlemde alınmamışsa alınır. Üçüncü izlem metni kültürün alınmasını yazar. Dördüncü izlemde kültür, önceki izlemlerde alınmamışsa alınır. Bu farklar rehberin kendi bölümlerindedir. Herkese her izlemde otomatik kültür görevi çıkarmak bu yazının işi değildir. Antibiyotik adı ve süresi kaynak metinde doz tablosu olarak yoktur. Tedavi kararı hekime aittir.

## Ne anlama gelmez?
İdrarda protein görmek preeklampsi tanısı değildir. Keton görmek tek başına bir beslenme suçu değildir. İkisi de rehberde sevk veya tekrar kapısıdır. Sonucu uygulama sınıflamaz.`,
    more: `İdrar kültürü ile tam idrar tahlili aynı kap değildir. Kültür, belirti olmasa da bakteri üremesini arar. Rehber buna asemptomatik bakteriüri der ve tedaviyi sağlık çalışanına bırakır. Belirtiniz varsa bunu ayrıca söyleyin. Çünkü semptom, kültürün alınıp alınmayacağı cümlesinden bağımsız olarak muayenenin parçasıdır. Örnek verirken anlatılan temizliği sorun. Yanlış toplanan örnek sonucu değiştirebilir. Bu yazı toplama tarifini uydurmaz. Laboratuvarın verdiği yönerge esastır. Sonuç çıkmadan antibiyotik başlamayın. Başlanmış bir ilaç varsa adını ve gün sayısını bir sonraki izleme götürün.`,
  }),
  draft({
    slug: 'kan-grubu-ve-rh',
    categorySlug: 'tahliller-ve-taramalar',
    titleTr: 'Kan grubu ve Rh değerlendirmesi',
    summaryTr: 'İlk izlemde gebenin ve eşinin kan grubuna bakıldığını anlatır. Anne Rh negatif ve baba Rh pozitifse indirekt Coombs yolunu, 28. haftadaki tekrarı ve pozitif sonuçtaki sevki özetler. Uygunsuzluk tanısı koymaz. Kaynak, 2026 rehberinin kan tetkiki bölümüdür.',
    ...rh,
    sortOrder: 80,
    pages: [[8, 8], [20, 20]],
    questions: [
      'Benim ve eşimin kan grupları kayda geçti mi?',
      'İndirekt Coombs bu gebelikte istendi mi, sonucu neydi?',
      '28. hafta tekrarı veya anti-D planı bana anlatıldı mı?',
    ],
    body: `## İlk izlem
Rehber, gebenin ve eşinin kan grubuna bakılmasını birinci izlemin kan tetkiklerine yazar. Anne Rh negatif ve baba Rh pozitifse indirekt Coombs testinin yapılmasını ister. Sonuç negatif olanlarda testin 28. haftada tekrarlanması, pozitif olanların üst basamağa sevk edilmesi yazılır. Bu koşul yoksa her gebeliğe açık bir ek görev gibi okunmamalıdır.

## 28. hafta
Üçüncü izlemde, Rh uygunsuzluğu varsa indirekt Coombs’un sağlanması yeniden yazılır. Rehber, 28. haftadan itibaren indirekt Coombs negatifse anti-D immünoglobulin yapılabileceğini söyler. Mikrogramsız bir ürün adı veya herkese otomatik iğne bu metinde yoktur. Karar, sonucun negatif olmasına ve hekimin planına bağlıdır.

## Bu yazının sınırı
Kan grubu kartındaki işareti kendiniz Rh hastalığına çevirmeyin. Eşin grubu bilinmiyorsa bunu hekime söyleyin. Rehber eşin grubunu ilk izlemde sorar. Pozitif Coombs sevki geciktirilecek bir not değildir.`,
    more: `Rh negatif olmak tek başına hastalık değildir. Rehberin ek yolu, annenin negatif ve babanın pozitif olmasına bağlıdır. Baba grubu bilinmiyorsa bu yolu kendiniz kapatmayın. İndirekt Coombs, kanda bebeğin kan hücrelerine karşı antikor arayan bir testin adıdır. Sonucu pozitifse üst basamak sevk yazılır. Negatifse 28. haftada tekrar anlatılır. Tekrar negatifse anti-D immünoglobulin yapılabileceği üçüncü izlemde durur. Ürünün dozu, markası ve yapılacağı gün bu paragrafta yoktur. Daha önce dış gebelik, düşük veya kanama sonrası immünoglobulin yapıldıysa bunu hekime söyleyin. Rehber o öyküyü ayrıca doz tablosu olarak yazmaz. Yine de önceki uygulamalar planı değiştirebilir. Karttaki Rh işareti ile laboratuvarın yazdığı sonucu karşılaştırın. İkisi farklıysa yeni bir yorum uydurmayın, çıktıyı birlikte okutun.`,
  }),
  draft({
    slug: 'gebelikte-kan-sekeri',
    categorySlug: 'tahliller-ve-taramalar',
    titleTr: 'Gebelikte kan şekeri değerlendirmesi',
    summaryTr: 'Erken şeker taramasının yalnız yazılan risk ölçütleriyle gündeme geldiğini ve 24-28. haftalardaki taramanın ayrıca anlatıldığını söyler. Rehberdeki iki farklı test cümlesini birlikte aktarır. Diyabet tanısı koymaz. Kaynak, 2026 rehberinin gestasyonel diyabet bölümüdür.',
    ...glucose,
    sortOrder: 90,
    pages: [[9, 10], [16, 16]],
    questions: [
      'Erken tarama ölçütlerinden biri bende var mı?',
      '24-28. haftalar için hangi test konuşuldu: 50, 75 veya 100 gram?',
      'Açlık şekeri veya HbA1c sonucum aşikâr diyabet eşiğinde mi okundu?',
    ],
    body: `## Erken tarama kime yazılır?
Rehber, gestasyonel diyabet açısından risk grubundaysa kan şekerine bakılmasını birinci izleme yazar. Erken tarama tablosu, obeziteyi beden kütle indeksi 25 kg/m2 ve üzeri, Asya kökenli bireylerde 23 kg/m2 ve üzeri diye anar. Buna ek olarak listedeki risklerden en az birinin eşlik etmesi gerekir. Listede birinci derece akrabada diyabet, kardiyovasküler hastalık, 130/80 mmHg ve üzeri tansiyon veya tansiyon ilacı, düşük HDL veya yüksek trigliserid, polikistik over, fiziksel inaktivite, 4000 gram ve üzeri doğum, önceki gestasyonel diyabet ve insülin direnciyle ilişkili klinik durumlar vardır. Ölçüt yoksa erken test herkese açılmaz.

## Eşikler
Açlık kan şekeri 126 mg/dL ve üzeri veya rastgele kan şekeri 200 mg/dL ve üzeri aşikâr diyabet olarak yazılır. HbA1c yüzde 6,5 ve üzeri de aşikâr diyabet kabul edilir. Bu değerlerin altındaysa 75 gram test veya iki basamaklı yol anlatılır. İki basamaklı yolda 50 gram test pozitifse üç saatlik 100 gram test yapılır. Ayrıntı için rehber, riskli gebelik yönetim rehberine gönderir. Test negatifse 24-28. haftalar arasında 75 veya 100 gram testin tekrarlanması yazılır.

## Yüksek risk grubunda olmayanlar
İkinci izlem, yüksek risk grubuna girmeyen gebelere 24-28. haftalar arasında 50 gram oral glukoz tarama testi konusunda bilgi verilmesini yazar. Birinci bölümdeki 75 ve 100 gram cümlesi ile bu 50 gram cümlesi rehberin farklı yerlerindedir. Bu yazı birini silmez. Hangi protokolün kullanılacağı hekimin ve kurumun planıdır.

## Tanı bu uygulamada yok
Tek bir ev ölçümüyle gebelik diyabeti ilan edilmez. Eşikler klinisyenin okuması içindir.`,
  }),
  draft({
    slug: 'gebelikte-tansiyon-takibi',
    categorySlug: 'anne-sagligi',
    titleTr: 'Gebelikte tansiyon takibi',
    summaryTr: 'Gebelikte 140/90 mmHg ve üzerinin yüksek tansiyon kabul edildiğini, 160/110 mmHg değerinin acil yolunu ve 32. haftadan sonra haftalık ölçümü anlatır. Evdeki her sayıyı hastalık ilanı yapmaz. Kaynak, 2026 rehberinin tansiyon ve sevk sayfalarıdır.',
    minPregnancyDay: 0,
    maxPregnancyDay: 293,
    sortOrder: 100,
    pages: [[6, 6], [19, 19], [23, 24], [26, 26]],
    questions: [
      'Son ölçümüm ikinci kez doğrulandı mı?',
      '130/80 üzerindeyse benden istenen takip ne kadar sürüyor?',
      '160 veya 110 ve üzeri bir değer olursa nereye başvuracağım?',
    ],
    body: `## İlk izlemdeki eşikler
Rehber, sistolik 140 mmHg ve/veya diyastolik 90 mmHg ve üzerini gebelikte yüksek tansiyon kabul eder. Yüksek değerde en az iki ölçüm ve kadın hastalıkları ve doğum uzmanına sevk yazılır. Sistolik 130 ve/veya diyastolik 80 mmHg üzeri değerlerde iki hafta günlük tansiyon takibi önerilir. Sistolik 160 ve/veya diyastolik 110 mmHg ve üzerinde ölçüm on beş dakika sonra tekrarlanır. Hâlâ yüksekse acil obstetrik bakım hipertansiyon algoritmasına göre tedavi başlanıp 112 ile sevk edilmesi sağlık çalışanına yazılır. Bu cümle evde ilaç başlama talimatı değildir.

## Son trimester
Üçüncü ve dördüncü izlem, 32. haftadan doğuma kadar haftada bir ölçüm önerir. 130/80 mmHg üzerinde doktora başvurulması danışmanlığı verilir. Haftalık ölçüm, kişiye özel bir hastalık kaydı açmaz. Ölçemediğiniz günü suç gibi okumayın. Ölçebildiğiniz değeri ve nasıl hissettiğinizi kontrole götürün.

## Acil sevk listesindeki tansiyon
Sevk kriterleri, 160 ve/veya 110 mmHg sürüyorsa, 140/90 mmHg preeklampsinin diğer bulgularıyla birlikteyse veya dört saat içinde 140/90 mmHg altına düşürülemiyorsa acil müdahale ve acil sevk ister. Şiddetli baş ağrısı, bulanık veya çift görme bu listeyle birlikte okunmalıdır. Bu belirtilerde sonraki randevuyu beklemeyin.

## Ölçümün sınırı
Tek bir yüksek sayı hemen tanı değildir. Rehber yüksek değerde tekrarı yazar. Bilek ölçerinizin markası veya ev aleti bu rehberde standart diye anılmaz. Cihaz sonucu ile muayene ölçümü farklıysa hekime her ikisini söyleyin.`,
    more: `Ölçüm sırasında konuşulan baş ağrısı, görme değişikliği veya üst vücut şişliği varsa sayıyı yalnız başına bırakmayın. Bu belirtiler sevk listesinde tansiyonla birlikte okunur.`,
  }),
  draft({
    slug: 'gebelikte-anemi',
    categorySlug: 'anne-sagligi',
    titleTr: 'Gebelikte anemi',
    summaryTr: 'Rehberin anemi için yazdığı hemoglobin eşiklerini, ferritin ayrımını ve ciddi anemi sevkinin acil olduğunu anlatır. Demir miligramı vermez. Kansızlık tanısını uygulamaya bırakmaz. Kaynak, 2026 rehberinin kan sayımı, dördüncü izlem ve sevk sayfalarıdır.',
    ...throughBirth,
    sortOrder: 110,
    pages: [[8, 8], [24, 24], [26, 26], [33, 33]],
    questions: [
      'Hemoglobinim 11, 10 veya 7 eşiğinden hangisine yakın okundu?',
      'Ferritin bakıldı mı, bakılmadıysa neden?',
      'Demir eksikliği yoksa talasemi taraması konuşuldu mu?',
    ],
    body: `## İlk izlem
Mikrositer anemi, hemoglobin 11 g/dL altında ve MCV 80 fL altında birlikte tanımlanır. Mümkünse ferritin bakılır ve demir tedavisi başlanır. Ferritin 30 µg/L üzerindeyse diğer nedenler araştırılır. İki ile dört hafta sonra kontrol edilir. Hemoglobin yükselmezse sevk yazılır. Demir eksikliği yokken MCV düşükse talasemi taramasına yönlendirme vardır. Halsizlik tek başına anemi kanıtı değildir. Rehber laboratuvar ister.

## Son izlem
Dördüncü izlemde hemoglobin 10 g/dL altında ise anemi yönetimi için sevk edilir. Bu, ilk eşikten ayrı bir cümledir. İkisini karıştırmayın ve sayıyı kendiniz tanıya çevirmeyin.

## Acil sınır
Hemoglobin 7 g/dL ve altındaki ciddi anemi bulguları, acil tıbbi müdahale ve acil sevk listesindedir. Baygınlık, çok hızlı nabız veya yoğun kanama eşlik ediyorsa 112’yi bekletmeyin.

## Demir çizelgesi
Demir desteği akış çizelgesi klinisyen içindir. Şekildeki tedavi dozu bu yazıya miligram olarak kopyalanmadı. Eksiklik varsa tedavi dozunu hekim seçer. Anemisi olmayan gebede desteğin 16. haftadan itibaren başlanması ayrı yazıdadır.`,
    more: `Anemi ile demir eksikliği her zaman aynı kapı değildir. Ferritin yüksekse rehber başka nedenlerin aranmasını yazar. Talasemi taraması da bu ayrımın parçasıdır. Taşıyıcılık sonucu burada açıklanmaz. Ailede bilinen bir kan hastalığı varsa ilk öyküde söyleyin. Rehber talasemi taşıyıcılığını tıbbi öykü başlığında da sorar. Kontrol tarihi 2-4 hafta olarak yazıldıysa o aralıkta yeniden sayım yapılır. Yükselmeyen hemoglobin sevk nedenidir. Sevki kendiniz ertelemeyin. Dördüncü izlemdeki 10 g/dL cümlesi, ilk izlemdeki 11 g/dL cümlesinin yerine geçmez. Hangi eşiğin size anlatıldığını sorun. Ciddi anemi bulgusu ve 7 g/dL altı değer acil listededir. Bunu demir kutusunu artırmakla çözmeye çalışmayın.`,
  }),
  draft({
    slug: 'gebelikte-kilo-takibi',
    categorySlug: 'beslenme-ve-destekler',
    titleTr: 'Gebelikte kilo takibi',
    summaryTr: 'Gebelik öncesi beden kütle indeksine göre rehberdeki toplam ve haftalık kilo aralıklarını özetler. Diyetisyene yönlendirilen sınırları aktarır. Kilo hedefini kişisel diyet gibi sunmaz. Kaynak, 2026 rehberinin birinci izlem tablosudur.',
    ...throughBirth,
    sortOrder: 120,
    pages: [[5, 6]],
    questions: [
      'Gebelik öncesi boy ve kilom kayda geçti mi?',
      'Hangi indeks grubundayım ve toplam aralık bana nasıl anlatıldı?',
      'Ayda beklenenden hızlı aldıysam sevk veya diyetisyen planı var mı?',
    ],
    body: `## İlk ölçüm
Rehber boy ve kilonun kaydedilmesini ve beden kütle indeksinin hesaplanmasını ister. İndeks 18,5 kg/m2 altında veya 30 kg/m2 ve üzerindeyse diyetisyene yönlendirme yazılır. Risk formunda indeks 30 ve üzeri ile 18 ve altı da sevk başlıkları arasındadır. Formdaki 18 sınırı ile metindeki 18,5 ifadesi birebir aynı sayı değildir. İkisini de hekim okur. Uygulama sizi bir gruba koymaz.

## Aylık cümle
Zayıf ve normal ağırlıktaki gebelerde ayda en fazla iki kilo, kilolu ve obez gebelerde ayda en fazla bir kilo alımı önerilir. Bu tavan, her ay tam o kadar alınması gerektiği anlamına gelmez.

## Tablodaki aralıklar
Rehber, gebelik boyunca alınabilecek toplam kiloyu gebelik öncesi indekse göre şöyle yazar. Zayıf, 18,5 altında: 12,5 ile 18,0 kilo. Normal, 18,5-24,9: 11,5 ile 16,0 kilo. Kilolu, 25,0-29,9: 7,0 ile 11,5 kilo. Obez, 30 ve üzeri: 5,0 ile 9,0 kilo. İkinci ve üçüncü trimesterde haftalık ortalama da tabloda ayrıdır: zayıfta 0,51, normalde 0,42, kiloluda 0,28, obezde 0,22 kilo. Parantez içindeki aralıklar rehberdedir. Tablo ideal aralıktır, ceza listesi değildir.

## Sonraki izlemler
İkinci izlemden itibaren kilo alımı bu tabloya göre değerlendirilir. Hızlı kilo alımı, ikinci izlemden sonra danışmanlık konusu olur. Dört santimetrelik rahim yüksekliği sapması kilo yazısından ayrı bir sevk nedenidir. İkisini karıştırmayın.

## Beslenme danışmanlığı
Sağlıklı beslenme, diyet ve kilo alımı ilk izlemin danışmanlık başlıklarındadır. Bu yazı öğün listesi, kalori veya yasak gıda uydurmaz.`,
    more: `Haftalık ortalama, ikinci ve üçüncü trimester içindir. İlk haftalara geriye dönük hedef çıkarılmaz.`,
  }),
  draft({
    slug: 'demir-destegi',
    categorySlug: 'beslenme-ve-destekler',
    titleTr: 'Demir desteği',
    summaryTr: 'Anemisi olmayan gebede demir desteğinin 16. haftadan itibaren yazıldığını ve eksiklikte tedavi dozunun hekime ait olduğunu anlatır. Miligram uydurmaz. Akışın doğum sonrasını da kapsadığını söyler. Kaynak, 2026 rehberinin ilaç desteği ve demir çizelgesidir.',
    ...iron,
    sortOrder: 130,
    pages: [[10, 10], [16, 16], [33, 33]],
    questions: [
      'Kan sayımım destek ile tedavi dozunu ayırıyor mu?',
      '16. haftadan önce demir başlandıysa bunun nedeni yazıldı mı?',
      'Mide yakınması olursa dozu kendim mi keseyim, hekime mi sorayım?',
    ],
    body: `## İki ayrı yol
Rehber, demir eksikliği anemisi saptanınca tedavi dozunda demir başlanmasını yazar. Demir eksikliği dışındaki anemide sevk ister. Anemisi yoksa 16. gebelik haftasından itibaren demir desteğine başlanmasını söyler. Destek ile tedavi aynı şey değildir. Hangisinin size yazıldığı kan sayımına ve hekime bağlıdır.

## Çizelgenin süresi
Demir desteği akış çizelgesinin başlığı, gebeliğin dördüncü ayından doğum sonu üçüncü ayın sonuna kadar diye okunur. Şekil klinisyen içindir. Şekildeki miligram bu yazıya aktarılmadı. Çünkü doz, eksikliğin olup olmamasına göre değişir ve bu metin tedavi başlatmaz.

## Sonraki izlemler
İkinci, üçüncü ve dördüncü izlemlerde destek başlamamışsa başlanması, başlamışsa sürdürülmesi yazılır. İlaç kullanımı her izlemde sorulur. Bıraktıysanız bunu gizlemeyin. Rehber kaydı ister.

## Folik asit ayrı cümledir
Aynı ilaç bölümünde, gebelik planlayan kadında gebelikten en az bir ay önce 400-800 mikrogram/gün folik asit ve tüm gebelerde 12. haftaya kadar devam yazılır. Nöral tüp defekti açısından yüksek riskli gruplarda gebelikten üç ay önce 4-5 mg/gün yüksek dozun kullanıldığı da rehberdedir. Yüksek risk örnekleri arasında antiepileptik ilaç, önceki nöral tüp defektli gebelik, diyabet ve obezite anılır. Bu dozlar kişiye reçete değildir. Özellikle miligram dozunu kendiniz seçmeyin.

## Ne yapmayın
Başkasının demir kutusunu veya internetteki elementel demir hesabını bu rehberin dozu sanmayın. Mide yanması veya kabızlık olursa hekime söyleyin. Rehber bu yakınmaları danışmanlık konusu olarak da anar.`,
    more: `Çizelge doğumdan sonraki üçüncü ayın sonuna kadar anneyi de kapsar. Doğum olduktan sonra dozu kendiliğinden kesmeyin. Yeni planı hekim söyler.`,
  }),
  draft({
    slug: 'd-vitamini-destegi',
    categorySlug: 'beslenme-ve-destekler',
    titleTr: 'D vitamini desteği',
    summaryTr: 'D vitamininin 12. haftadan itibaren, kan düzeyi bakılmadan, günde 1200 IU tek doz olarak yazıldığını anlatır. Hiperkalsemi bulgusunda sevki hatırlatır. Güneş cümlesini tedavi yerine koymaz. Kaynak, 2026 rehberinin D vitamini akışıdır.',
    ...vitamin,
    sortOrder: 140,
    pages: [[10, 10], [34, 34]],
    questions: [
      '12. haftadan sonra D vitamini başlandı mı?',
      'Kullandığım ürünün dozu 1200 IU tek doz mu?',
      'Hiperkalsemi şüphesi varsa hangi tetkikler için sevk edileceğim?',
    ],
    body: `## Ne zaman ve ne kadar?
Rehber, 12. haftadan itibaren günde tek doz 1200 IU D vitamini başlanmasını yazar. Akış çizelgesi, serum 25 OH D düzeyine bakılmaksızın başlanacağını söyler. Çizelgenin başlığı gebeliğin üçüncü ayından doğum sonu altıncı ayın sonuna kadardır. Hiperkalsemi bulgusu yoksa doğum sonu altıncı ayın sonuna kadar anneye desteğin sürmesi yazılır. Bu süre doğum sonrası bakımı da ilgilendirir. Uygulama doğum sonrası izlem açmaz. Süreyi hekiminizle konuşun.

## Güneş
Rehber, D vitamininin en önemli kaynağının güneş ışığı olduğu konusunda gebenin bilgilendirilmesini ister. Güneş, yazılan preparatın yerine konmuş bir reçete değildir. Yanık oluşturacak süre bu metinde yoktur.

## Hiperkalsemi
Bulgu varsa serum kalsiyum, serum 25 OH D ve spot idrarda kalsiyum için sevk yazılır. Belirtilerin listesi akış metninde tek tek dökülmez. Bilinen bir bulgunuz varsa bunu kendiniz dışlamayın. Sevk kararını hekim verir.

## Sonraki izlemler
Destek başlamamışsa sonraki izlemlerde başlanması, başlamışsa sürdürülmesi yazılır. Başka bir D vitamini veya kalsiyum ürünü kullanıyorsanız toplam dozu hekime söyleyin. Bu yazı ikinci bir ürün eklemez.`,
    more: `1200 IU ifadesi rehberin kendi cümlesidir. Farklı bir ünitede yazılmış ürünü kendiniz bu sayıya çevirmeyin. Eczacının veya hekimin okuduğu kutu esastır. Düzey bakılmadan başlanması, düzeyin hiç ölçülmeyeceği anlamına gelmez. Hiperkalsemi bulgusu varsa kalsiyum, 25 OH D ve idrarda kalsiyum için sevk yazılır. Bulgu yoksa çizelge, doğum sonu altıncı ayın sonuna kadar sürmeyi anlatır. Güneş bilgisi bu dozun yerine konmaz. Cilt tipine göre süre uydurmak bu metnin işi değildir.`,
  }),
  draft({
    slug: 'gebelikte-asilama',
    categorySlug: 'asilar-ve-koruyucu-saglik',
    titleTr: 'Gebelikte aşılama',
    summaryTr: 'Tetanos-difteri şemasının kayda göre değiştiğini, Tdab için 18. haftadan itibaren bir pencere yazıldığını ve grip sezonunda influenza aşısının önerildiğini anlatır. Aşı kartınızın yerine geçmez. Kaynak, 2026 rehberinin bağışıklama şemasıdır.',
    ...vitamin,
    sortOrder: 150,
    pages: [[10, 11], [35, 36], [38, 38]],
    questions: [
      'Tetanos aşı kaydım var mı, primer şema tamam mı?',
      'Tdab dozu 18-32. hafta penceresinde planlandı mı?',
      'Bu sezon influenza aşısı bana önerildi mi?',
    ],
    body: `## Sorulan aşılar
İlk öyküde Tdab, kızamıkçık, hepatit B, influenza ve COVID-19 aşılanması sorulur. Bu yazı COVID-19 için yeni bir takvim uydurmaz. Rehberin ayrıntılı şeması tetanos-difteri ve influenza üzerinedir.

## Tetanos ve difteri
Tetanos bağışıklaması 12. haftadan itibaren yapılabilir. Tdab yapılacaksa 18. haftadan itibaren yapılabilir. Geç fark edilen gebelikte ilk doz yapılır ve takvim sürdürülür. Kayıt yoksa gebe, primer şeması tamamlanmamış kabul edilir. Primer şema erişkinde üç doz Td diye anlatılır. Birinci ile ikinci doz arasında en az dört hafta, ikinci ile üçüncü arasında en az altı ay yazılır.

Kaydı olmayan gebede şekil, birinci dozu 18-24. haftalar arasında Tdab, ikinci dozu 28-32. haftalar arasında Td diye gösterir. Rapel doz, ikinci dozdan altı ay sonra Td’dir. Kayıt varsa son dozun beş yıl ve on yıl içinde olup olmadığına ve toplam dozun beş ve altında olup olmadığına göre tek doz Tdab veya yeni seri ayrılır. Td ile Tdab arasında en az dört hafta bırakılır. Daha önce Td yapılmış olsa bile 18. haftadan sonra, 32. haftanın sonuna kadar bir doz Tdab uygulanabileceği yazılır. Şemayı kart olmadan ezberlemeyin. Kartı veya kayıt olmadığını hekime söyleyin.

## Grip
Rehber, grip sezonunda, Eylül ile Nisan ayları arasında, influenza aşısı yaptırılmasını önermeyi sağlık çalışanına yazar. Sezon dışını herkese zorunlu doz gibi okumayın.

## Hepatit B
HBsAg negatif ve Anti-HBs negatif olup gebelikte enfekte olma riski bulunan gebelere, ikinci veya üçüncü trimesterde 0-1-6 ay şemasıyla hepatit B aşısı yapılabileceği algoritmada yazılır. Risk yoksa herkese otomatik aşı çıkmaz. HBsAg pozitifse enfeksiyon hastalıkları veya gastroenteroloji sevki ve doğumdan sonra bebeğe aşı ile immünoglobulin yolu ayrıdır. Bebek dozu bu gebelik uygulamasının işi değildir. Anneye düşen, sonucun kayda geçmesi ve sevkin anlatılmasıdır.`,
  }),
  draft({
    slug: 'gebelikte-agiz-ve-dis',
    categorySlug: 'asilar-ve-koruyucu-saglik',
    titleTr: 'Gebelikte ağız ve diş sağlığı',
    summaryTr: 'Acil olmayan diş tedavisinin ilk on dört haftada ertelendiğini, 18-24. haftalarda tamamlanabildiğini ve şiddetli ağrı ile şişlikte konsültasyon istendiğini anlatır. Diş hekimi yerine geçmez. Kaynak, 2026 rehberinin ağız ve diş akışıdır.',
    minPregnancyDay: 0,
    maxPregnancyDay: 40 * 7 + 6,
    sortOrder: 160,
    pages: [[11, 11], [16, 17], [39, 39]],
    questions: [
      'Şu anki yakınmam acil mi, ertelenebilir mi?',
      '18-24. haftalar için diş hekimi yönlendirmesi yazıldı mı?',
      'Röntgen veya uzun süren işlem gerekiyorsa kadın doğum konsültasyonu istendi mi?',
    ],
    body: `## İlk on dört hafta
Akış, acil olmayan diş tedavilerinin ertelenmesini yazar. Travma, şiddetli ağrı veya şişlik varsa kadın hastalıkları ve doğum konsültasyonuyla tedavi yapılması ve ağız-diş eğitimi verilmesi bu dönemin istisnasıdır. Ağrıyı “gebelikte diş bakılmaz” diye ertelemeyin. Şiddetli ağrı ve şişlik akışta bekletilen iş değildir.

## 18-24. haftalar
Ertelenen tedavilerin ilgili hekimlere konsültasyonla tamamlanması ve eğitimin verilmesi bu pencereye yazılır. İkinci izlem de ağız ve diş eğitimi ile gerekirse diş hekimine yönlendirme ister. 18-20. haftalar arasında yakınma varsa diş hekimine yönlendirme ayrıca şekildedir.

## 24. haftadan doğuma
Travma, şiddetli ağrı ve şişlik yine konsültasyonla ele alınır. Ertelenebilir tedaviler doğum sonrasına bırakılabilir. Anne ve bebeğin ağız sağlığı eğitimi sürer.

## Ortak dikkat
Akış, röntgen çekim sayısının azaltılmasını, yatar pozisyonda oluşan hipotansiyonun önlenmesini ve uzun süreli tedavilerden kaçınılmasını ortak madde diye yazar. Bu, hiç röntgen çekilmez anlamına tek başına okunmamalıdır. Sayının azaltılması klinisyene yazılır. Baş dönmesi olursa bunu diş hekiminize söyleyin.

## Danışmanlık
İlk izlemin danışmanlık listesinde ağız ve diş sağlığı da vardır. Bu yazı fırçalama süresi, macun markası veya antibiyotik uydurmaz.`,
    more: `Gebelik öncesi muayene akışta ayrı bir kutudur. Gebe kaldıktan sonra o kutuyu kaçırdıysanız bunu diş hekiminize söyleyin. İlk on dört haftada ertelenen iş, ağrı yok diye unutulmaz. 18-24. haftada tamamlanması yazılır. 24. haftadan sonra ertelenebilir iş doğum sonrasına bırakılabilir. Travma, şiddetli ağrı ve şişlik her pencerede konsültasyonla ele alınır. Uzun süre yatar pozisyonda işlem, hipotansiyon uyarısı yüzünden kaçınılacak işlerdendir. Baş dönmesi olursa işlemi sürdürmeyi istemeyin.`,
  }),
  draft({
    slug: 'gebelikte-enfeksiyon-degerlendirmeleri',
    categorySlug: 'tahliller-ve-taramalar',
    titleTr: 'Gebelikte enfeksiyon değerlendirmeleri',
    summaryTr: 'İlk izlemde HBsAg, sifiliz, rubella IgG ve bilgi-onayla HIV testinin yazıldığını anlatır. Hepatit algoritmasındaki sevk kapılarını özetler. Sonuçları hastalık ilanı yapmaz. Kaynak, 2026 rehberinin enfeksiyon ve hepatit bölümüdür.',
    ...first,
    sortOrder: 170,
    pages: [[8, 8], [37, 38]],
    questions: [
      'HBsAg ve Anti-HCV bu gebelikte bakıldı mı?',
      'HIV testi bana anlatıldı mı ve onayım kayda geçti mi?',
      'Pozitif bir sonuç için hangi uzmana sevk yazıldı?',
    ],
    body: `## İlk izlemde adı geçen testler
Rehber, aşılanmış olsa bile HBsAg bakılmasını yazar. Rubella bağışıklığı bilinmeyen gebeye Rubella IgG bakılır. Sifiliz taraması yapılır. HIV testi gebenin bilgi ve onayıyla yapılır. Onay yoksa testi gizlice yapılmış gibi anlatmayın. Reddedilen işlem de kayda geçmelidir. Tiroid hormonları ve serviks taraması aynı sayfada ayrı başlıklardır. Onları enfeksiyon sonucu sanmayın.

## Hepatit algoritması
Şekil, ilk trimesterde veya ilk izlemde HBsAg ve Anti-HCV bakılmasını gösterir. Anti-HCV pozitifse enfeksiyon hastalıkları ve klinik mikrobiyoloji veya gastroenteroloji sevki yazılır. HBsAg pozitifse aynı yönde sevk ve doğumdan sonra yenidoğana hepatit B aşısı ile immünoglobulin yolu anlatılır. HBsAg negatifse Anti-HBs bakılır. O da negatifse ve gebelikte enfekte olma riski varsa aşı önerilebilir. Ayrıntı aşı yazısındadır. Pozitif sonucu bu uygulama yorumlamaz. Sevk gecikmesin.

## Serviks taraması
Serviks kanseri taraması, ulusal kanser tarama programı çerçevesinde yönlendirme diye anılır. HPV bazlı algoritma sağlık çalışanı içindir. Sonuçların kolposkopi veya tekrar süresini kendiniz seçmeyin.

## Öyküdeki diğer enfeksiyonlar
Tüberküloz, brusella, paraziter hastalıklar ve cinsel yolla bulaşan enfeksiyonlar tıbbi öyküde sorulur. Semptomatik bulgu fizik muayenede aranır. İki ölçümde ateşin 38 derece üstü, kötü kokulu akıntı ve rahim hassasiyeti acil sevk listesindedir. Ateşi sonraki izleme bırakmayın.`,
    more: `HIV testi bilgi ve onay ister. Onay vermemeniz kayda geçebilir. Sonucu başkasına okutmak bu uygulamanın işi değildir. Hepatit pozitifliğinde sevk enfeksiyon hastalıkları veya gastroenterolojiyedir. Bebeğe doğumdan sonra yapılacak aşı ve immünoglobulin, annenin sonucunun bilinmesine bağlıdır. Sonucu saklamak o planı geciktirir.`,
  }),
  draft({
    slug: 'gebelikte-dikkat-belirtileri',
    categorySlug: 'anne-sagligi',
    titleTr: 'Gebelikte dikkat edilmesi gereken belirtiler',
    summaryTr: 'Danışmanlıkta sayılan tehlike işaretleri ile acil sevk listesini ayrı ayrı aktarır. Kanama, nöbet, nefes darlığı ve çok yüksek tansiyonu bekletilecek yakınma diye yumuşatmaz. Tanı listesi değildir. Kaynak, 2026 rehberinin danışmanlık ve sevk sayfalarıdır.',
    minPregnancyDay: null,
    maxPregnancyDay: null,
    sortOrder: 180,
    pages: [[11, 12], [26, 26]],
    questions: [
      'Bu belirti için doğum kuruluşuma mı, acile mi gitmeliyim?',
      'Bebek hareketinde azalma için bana anlatılan süre nedir?',
      'Yakınım yokken 112’yi hangi adreste arayacağım?',
    ],
    body: `## Kontrole kadar beklemeyin
Rehber, gebenin tehlike işaretleri konusunda bilgilendirilmesini her izlemde sürdürür. Şiddetli bulantı ve kusma, vajinal kanama, nöbet, şiddetli baş ağrısı, görmede bulanıklık, ateş, günlük işlerin yapılamaması, karın ağrısı, solunum güçlüğü veya sık solunum, yüz-el-bacakta şişme, bebek hareketlerinde azalma, su gelmesi ve nedeni açıklanamayan cilt kaşıntısı bu listenin içindedir. Bunlar sonraki randevunun konusu diye ertelenmez. Aynı gün sağlık kuruluşuna bildirin.

## Acil sevk listesi
Aşağıdaki durumlar rehberde acil müdahale ve acil sevk diye yazılır. Ani veya yoğun kan kaybı, şok belirtileri ve bilinç değişikliği. On beş dakika sonra da süren 160 ve/veya 110 mmHg tansiyon, preeklampsi bulgularıyla 140/90 mmHg veya dört saatte 140/90 mmHg altına indirilemeyen tansiyon. Nöbet. Ciddi karın ağrısı veya akut batın. Solunum güçlüğü ve hızlı solunum. Şiddetli veya sürekli baş ağrısı, bulanık veya çift görme. İki ölçümde 38 derecenin üstünde ateş veya enfeksiyon bulgusu. Rahim hassasiyeti veya kötü kokulu vajinal akıntı. Baldırda ağrı, kızarıklık veya şişme. Nefes darlığı veya göğüs ağrısı. Hemoglobin 7 g/dL ve altında ciddi anemi bulguları. Bu belirtilerde 112’yi veya en yakın acil servisi kullanın. “Biraz bekleyeyim” bu listenin önerisi değildir.

## Ayak şişliği ile üst vücut
Son aylarda ayak ödemi görülebileceği yazılır. Eller ve göz kapaklarındaki ödem ayrıca sorulması istenen bir bulgudur. İkisini aynı önemsiz yakınma sanmayın. Üst kısımdaki şişlikte hekime haber verin.

## Bebek hareketi
İkinci izlemden itibaren hareketin hissedilmemesi danışmanlık konusudur. Risk formunda, 20. haftadan sonra gebenin hareketleri hissetmemesi sevk başlıkları arasındadır. Kaç saatte azalma sayılacağı bu rehber paragrafında tek bir saat olarak yazılmaz. Bunu izleminizde sorun ve anlatılan süreyi not edin. Azalma olduysa anlatılan süreyi kendiniz uzatmayın.

## Aile içi şiddet
Öyküde aile içi şiddet sorulur ve gerektiğinde ilgili birime yönlendirme yazılır. Bu bir karakter sorunu diye çerçevelenmez. Güvenli bir anda sağlık çalışanına söyleyebilirsiniz.`,
  }),
  draft({
    slug: 'son-trimester-kontrolleri',
    categorySlug: 'doguma-hazirlik',
    titleTr: 'Son trimester kontrolleri',
    summaryTr: '28. haftadan sonraki üçüncü ve dördüncü izlemde nelerin eklendiğini bir arada anlatır. Doğum yeri, hareket, tansiyon sıklığı ve emzirme danışmanlığını özetler. Doğum şekli seçmez. Kaynak, 2026 rehberinin son iki izlemidir.',
    ...late,
    sortOrder: 190,
    pages: [[18, 25]],
    questions: [
      '28-32 ve 36-38. hafta randevularım yazıldı mı?',
      'Haftalık tansiyonu nerede ölçtüreceğim?',
      'Doğum kuruluşum ve oraya nasıl gideceğim net mi?',
    ],
    body: `## Hangi izlemler?
Rehber son dönemde iki ayrı izlem yazar. Üçüncü izlem 28-32. haftalar, dördüncü izlem 36-38. haftalar arasındadır. İkisi de önceki öyküyü, alışkanlıkları, yeni yakınmaları ve tehlike işaretlerini yeniden sorar. Demir ve D vitamini sürdürülür. Bu yazı o iki izlemin ortak çerçevesidir. Ayrıntı her izlemin kendi yazısındadır.

## Eklenen muayene
32. haftadan doğuma kadar haftada bir tansiyon ve 130/80 mmHg üzerinde doktora başvuru danışmanlığı ikisinde de vardır. Üst vücut ödemi ve preeklampsi belirtileri sorulur. Rahim yüksekliğindeki dört santimetrelik sapma sevk nedeni olmaya devam eder. Dördüncü izlemde ultrasonla fetüs sayısı, kalp atımı, ölçüler, plasenta ve sıvı değerlendirilir. Meme muayenesi ve önde gelen kısım da bu izlemdedir. Uygulama sezaryen veya normal doğum seçmez.

## Laboratuvar
İdrar tahlili ve kan sayımı yenilenir. Dördüncü izlemde hemoglobin 10 g/dL altı sevk eşiği olarak yazılır. Rh uygunsuzluğunda 28. hafta civarı Coombs ve negatifse anti-D yolu üçüncü izlemdedir. Koşul yoksa herkese açılmaz.

## Konuşulanlar
Doğum eylemi, doğumun yapılacağı kuruluş, emzirme ve doğum sonrası üreme sağlığı danışmanlığı üçüncü izlemde başlar. Dördüncü izlem kanama, su gelmesi ve sancıyı ayrıca sayar. Gebe bilgilendirme sınıfı olan bir kuruma yönlendirme sürer. Çanta hazırlığı tıbbi bir zorunluluk listesi değildir. Belirtileri ve nereye gideceğinizi bilmek bu izlemlerin asıl danışmanlığıdır.`,
    more: `İki izlem arasındaki yeni yakınma bir sonraki karta kalmak zorunda değildir. Kanama, su gelmesi, sancı, nefes darlığı veya hareket azalması olursa anlatılan acil yolu kullanın. Randevu kartı o yolu değiştirmez.`,
  }),
  draft({
    slug: 'dogum-oncesi-hekim-gorusmesi',
    categorySlug: 'doguma-hazirlik',
    titleTr: 'Doğum öncesi hekim görüşmesine hazırlık',
    summaryTr: 'Son izlemlerde hekime sorulması yazılan doğum yeri, belirtiler, emzirme ve ilaçların nasıl toparlanacağını anlatır. Yanınızda götüreceğiniz notları önerir. Doğum planını uygulamanın verdiği karar gibi sunmaz. Kaynak, 2026 rehberinin üçüncü ve dördüncü izlem danışmanlığıdır.',
    ...late,
    sortOrder: 200,
    pages: [[21, 21], [25, 25]],
    questions: [
      'Doğum hangi kuruluşta ve kimlerin olduğu bir ekipte konuşuldu?',
      'Kanama, su gelmesi veya sancıda ilk arayacağım yer neresi?',
      'Kullandığım demir, D vitamini ve diğer ilaçlar listede güncel mi?',
    ],
    body: `## Görüşmenin konusu
Üçüncü izlemden itibaren rehber, doğum eylemi, doğumun yapılacağı kuruluş, emzirme ve doğum sonrası üreme sağlığı danışmanlığını ekler. Dördüncü izlem buna kanama, su gelmesi ve sancıyı katar. Görüşme bir sınav değildir. Anlamadığınız cümleyi yeniden sorun. Rehber, gebenin her aşamada soru sorabileceğinin söylenmesini ilk iletişim adımlarında da ister.

## Yanınıza not alın
Son adet veya tahmini doğum tarihinin kayıtlarda aynı olup olmadığını sorun. Demir, D vitamini ve sürekli ilaçlarınızı kutu adıyla yazın. Bıraktığınız dozu da yazın. Önceki sevklerin gidilip gidilmediği rehberde takip edilir. Gitmediyseniz bunu söyleyin. Tansiyon, kan sayımı ve idrar için size anlatılan son cümleyi bir satır halinde götürün. Sayıyı kendiniz yorumlamayın. “Bana ne söylendi?” diye sorun.

## Sormaya değer başlıklar
Doğum kuruluşunun adresi ve gece ulaşımı. Su gelmesi, kanama veya düzenli sancıda aynı kuruluşa mı gidileceği. Bebek hareketinde size anlatılan haber verme süresi. Emzirme için meme muayenesinde bir engel konuşulup konuşulmadığı. Doğum sonrası üreme sağlığı yönteminin bugünden seçilmek zorunda olmadığı. Rehber danışmanlık ister, o gün yöntem dayatmaz.

## Yanlış beklenti
Bu hazırlık, doğumun gününü veya şeklini kilitlemez. Dördüncü izlemdeki ultrason ve muayene hekimin değerlendirmesidir. Çantadaki eşyalar tıbbi yeterlilik kanıtı değildir. Acil belirti çıkarsa hazırladığınız notu beklemeyin. 112 veya anlatılan acil yolu kullanın.

## Gebe okulu
Rehber, gebe bilgilendirme sınıfı bulunan sağlıklı hayat merkezi veya hastaneye yönlendirmeyi de yazar. Sınıf, hekim görüşmesinin yerine geçmez. İkisini birlikte kullanabilirsiniz.`,
    more: `Notunuz uzun olmak zorunda değildir. Tek cümlelik bir kaygı da görüşmeyi açar.`,
  }),
];
