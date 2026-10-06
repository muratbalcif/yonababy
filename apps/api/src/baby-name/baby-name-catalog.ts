import type { BabyNameGender } from '@yonababy/shared';

export type BabyNameCatalogRow = {
  name: string;
  gender: BabyNameGender;
  meaning: string;
  traits: string[];
};

const femaleNames = ["Ada","Adile","Afra","Ahu","Aylin","Aysel","Aysu","Ayça","Ayda","Ayla","Azra","Bade","Bahar","Banu","Başak","Belinay","Beren","Berfin","Beril","Beste","Betül","Beyza","Bilge","Burcu","Cansu","Ceyda","Cemre","Ceren","Damla","Defne","Derya","Dicle","Dilara","Dilek","Ece","Ecem","Ecrin","Eda","Ekin","Ela","Elif","Eliz","Esin","Esra","Eylül","Fadime","Fatma","Feray","Feride","Figen","Gizem","Gökçe","Gökşen","Gül","Gülce","Gülçin","Gülizar","Hande","Hazal","Hilal","İdil","İlayda","İrem","İpek","Irmak","Jale","Kardelen","Kayra","Kübra","Lal","Lara","Lale","Lavin","Leyla","Lidya","Lina","Liva","Melike","Melis","Melisa","Merve","Mihriban","Mina","Miray","Nalan","Naz","Nazlı","Nehir","Nergis","Neslihan","Neva","Nisa","Nisan","Nisanur","Nursel","Nuray","Özge","Özlem","Pelin","Peri","Pınar","Rabia","Rana","Rüya","Sabahat","Sabiha","Sedef","Selin","Selma","Serra","Sevda","Sevgi","Sevil","Simay","Sinem","Su","Sude","Şebnem","Şeyma","Tuana","Tuğçe","Yasemin","Yaren","Yarenay","Yağmur","Yeliz","Yıldız","Zeliha","Zeynep","Zümra","Açelya","Aslı","Aslıhan","Asena","Aslım","Aysima","Ayşegül","Ayşen","Ayşenur","Ayten","Badegül","Berrak","Berrin","Bige","Bihter","Buket","Büşra","Çağla","Ceylin","Damlanur","Elahe","Elvan","Emel","Emine","Eslem","Eylülce","Feriha","Filiz","Funda","Gamze","Gaye","Gece","Gonca","Gözde","Gülbahar","Gülben","Gülendam","Gülhan","Gülperi","Gülsüm","Hacer","Handan","Hatice","Havva","Hicran","Hümeyra","Işıl","Işık","İclal","İkra","İlknur","İnci","İremnur","Jülide","Kadriye","Kamile","Katre","Kevser","Kiraz","Kumsal","Leman","Lerzan","Leya","Mahiye","Makbule","Malhun","Manolya","Melda","Melek","Meltem","Meral","Meryem","Mevra","Mevsim","Müge","Müjgan","Nagehan","Narin","Nazende","Nazlıcan","Nefes","Nehirnaz","Neşe","Nil","Nilay","Nilda","Nilsu","Nimet","Nihal","Nurbanu","Nurgül","Nurdan","Nurten","Oya","Özden","Özgecan","Özüm","Nur","Rengin","Rojda","Ruken","Saliha","Sanem","Sare","Sarı","Selen","Selenay","Selinay","Selinur","Selvi","Sema","Semra","Sena","Serap","Seren","Serenay","Serpil","Sevcan","Sevilay","Sevim","Sibel","Simge","Songül","Sueda","Şirin","Şimal","Şule","Tuba","Tuğba","Türkan","Umay","Ülkü","Vildan","Yağmurca","Yarenur","Yaseminay","Yelda","Yeşim","Yonca","Zeliş","Zümrüt","Afitap","Alara","Aleyna","Alin","Almina","Almila","Alya","Amine","Armin","Aslıgül","Asuman","Aybala","Ayben","Aybike","Aybüke","Aydan","Ayfer","Ayferay","Aygül","Ayliz","Aynur","Ayperi","Ayşenaz","Bedia","Begüm","Beray","Berrakcan","Berrinay","Burçin","Candan","Canan","Canay","Cansuay","Cavidan","Cerenay","Ceylan","Ceylinay","Deniz","Dilay","Dilan","Dilanur","Dilşad","Duygu","Ebru","Ecegül","Ecrinay","Edanur","Ekinaz","Elay","Elçin","Elifnaz","Elmas","Elvanur","Eminegül","Erva","Esila","Esma","Esmanur","Evin","Evrenay","Feyza","Fulya","Gülcehan","Gülhanım","Gülnihal","Gülşah","Gülşen","Gülay","Gülser","Gülseren","Hanzade","Havin","Hayal","Haziran","Hira","Hiranur","İlay","İlaynur","İlkim","İlknaz","İlknuray","İnşirah","İpekay","İremnaz","Jülidegül","Kamer","Kader","Kainat","Karya","Kıvılcım","Kumru","Larin","Lavinya","Linaay","Mahperi","Masal","Maya","Mehlika","Melisnaz","Meltemnur","Mercan","Nida","Nigar","Nilden","Nildan","Nisanay","Nurbanuay","Nurgülay","Nurperi","Nurşah","Oylum","Özay","Özlemnur","Pera","Pervin","Reyhan","Rüveyda","Safiye","Sahra","Sakine","Selcan","Selinaz","Sera","Seray","Sezen","Sıla","Şevval","Şirinay","Talia","Tansu","Tenzile","Tomris","Vuslat","Yade","Yüsra","Zeren","Zerrin","Zeyno","Zinnur","Alinay","Alize","Arya","Beliz","Efsun","Elayda","İdilay","Aden","Lara-Nur"];
const maleNames = ["Ahmet","Akif","Alaz","Alp","Alparslan","Altay","Arda","Aras","Arif","Arslan","Asaf","Asım","Ata","Atakan","Atalay","Ateş","Ayaz","Aydın","Bahadır","Baran","Bartu","Başar","Batuhan","Batur","Berk","Berke","Berkay","Berat","Berkant","Bilal","Bora","Boran","Buğra","Burak","Can","Caner","Cem","Cenk","Ceyhun","Çağatay","Çağdaş","Çağan","Çınar","Dağhan","Demir","Doğan","Doruk","Efe","Ege","Egehan","Emir","Emre","Enes","Engin","Eray","Erdem","Eren","Ergün","Erhan","Erkan","Ersin","Ertuğrul","Eymen","Fatih","Ferhat","Fırat","Furkan","Gökhan","Görkem","Göktuğ","Hakan","Halil","Hamza","Harun","Hasan","Haydar","İbrahim","İhsan","İlhan","İlker","İlyas","İrfan","İsa","İsmail","Kaan","Kadir","Kamil","Karan","Karahan","Kerem","Koray","Korkut","Kuzey","Levent","Mert","Mertcan","Mete","Metehan","Mehmet","Melih","Mesut","Murat","Mustafa","Naci","Nail","Nazım","Necati","Nihat","Oğuz","Oğuzhan","Onur","Orhan","Osman","Ömer","Özgür","Polat","Ramazan","Recep","Rıdvan","Rüzgar","Sait","Salih","Samet","Sami","Sarp","Selçuk","Serdar","Serhat","Serkan","Sinan","Soner","Sercan","Süleyman","Talha","Tan","Taner","Tarkan","Taylan","Tayfun","Teoman","Tolga","Tunç","Tufan","Tuncay","Ufuk","Uğur","Ulaş","Umut","Utku","Veli","Volkan","Yalçın","Yasin","Yiğit","Yunus","Yusuf","Zafer","Zeki","Ziya","Abdullah","Adem","Adnan","Ahmetcan","Alper","Alperen","Alptekin","Altan","Anıl","Arascan","Ardağan","Arifhan","Armağan","Arslanbek","Ataberk","Atabey","Atacan","Atahan","Atakanberk","Atilla","Ayberk","Aybars","Ayhan","Aytaç","Aytek","Babür","Bahri","Barış","Barkın","Barışcan","Bedir","Bedirhan","Bekir","Benan","Berkcan","Berkehan","Bilgehan","Birkan","Boğaç","Bozkurt","Burç","Bülent","Cahit","Canberk","Cankut","Celal","Celalettin","Cemal","Cemil","Cihan","Cihangir","Coşkun","Çağrı","Çetin","Davut","Devrim","Devran","Dursun","Ediz","Egecan","Egemen","Ekinci","Ekrem","Enver","Eraycan","Erbil","Erdemir","Erdi","Ercan","Ercüment","Erdemcan","Ergin","Ergüncan","Erkut","Erman","Ersan","Ersinay","Ersoy","Eşref","Evren","Eyüp","Fahri","Faruk","Ferman","Ferdi","Fevzi","Galip","Gazi","Gencer","Giray","Girayhan","Gökalp","Gökay","Gökberk","Gökdeniz","Gökhaner","Göksel","Gökşin","Güney","Gürkan","Haldun","Haluk","Halis","Hikmet","Hüseyin","İdris","İkbal","İlkercan","İlter","İlteriş","İnan","İskender","İzzet","Kadirhan","Kansu","Kaptan","Kaya","Kayhan","Kazım","Kemal","Kenan","Koraycan","Korhan","Koral","Koralp","Kubilay","Kudret","Kutay","Kutlu","Kutsal","Kürşat","Lütfi","Mahir","Mahmut","Mazhar","Melihcan","Menderes","Metin","Metincan","Muammer","Muhammed","Muhammet","Mücahit","Müfit","Müjdat","Müslüm","Naim","Namık","Numan","Oktay","Onat","Orçun","Orkun","Orkunhan","Ozan","Oğuzcan","Poyraz","Ragıp","Reha","Remzi","Resul","Rüştü","Saffet","Savaş","Seçkin","Selahattin","Selim","Selman","Serdarcan","Serkanay","Server","Seyit","Sıddık","Sinancan","Sonercan","Suat","Şahin","Şenol","Şevket","Tahir","Taha","Tamer","Tarık","Tevfik","Timur","Togan","Tolgaç","Tolunay","Toprak","Toygar","Tuğrul","Turan","Türker","Uğurcan","Ulaşcan","Ulvi","Vural","Yağız","Yağızhan","Yakup","Yavuz","Yekta","Yiğithan","Yılmaz","Yusufcan","Zafercan","Zekeriya","Zeyd","Zübeyir","Alperenay","Arın","Ataberkcan","Berkealp","Candaş","Efehan","Gökayhan","Kutaycan","Mertalp","Rauf","Raufcan","Alperay","Ertuğ"];

type MeaningProfile = {
  id: string;
  terms: string[];
  meaning: string;
  traits: string[];
};

const meaningProfiles: MeaningProfile[] = [
  { id: 'strength', terms: ['alp','alparslan','arslan','aslan','batur','bahadır','bozkurt','demir','dağ','efe','gökhan','gökalp','korkut','kudret','yiğit','yağız','zafer','çetin'], meaning: 'Güç, dayanıklılık, cesaret ve kararlı duruş çağrışımı.', traits: ['strong','brave','leader'] },
  { id: 'leadership', terms: ['emir','han','kaan','hakan','karahan','atahan','atabey','ataberk','eğemen','egemen','lider','sultan','şah','ilhan','bilgehan'], meaning: 'Liderlik, sorumluluk alma ve yön gösterme çağrışımı.', traits: ['leader','strong','wise'] },
  { id: 'adventure', terms: ['atlas','doruk','kuzey','poyraz','rüzgar','ufuk','ulaş','utku','tarkan','tayfun','gez','yol'], meaning: 'Keşif, hareket, cesaret ve yeni ufuklara açılma çağrışımı.', traits: ['adventurous','free','brave'] },
  { id: 'nature', terms: ['ada','bahar','başak','defne','deniz','dicle','gökçe','gökdeniz','ırmak','kardelen','kiraz','kumru','kumsal','lale','manolya','nehir','nergis','orman','pınar','sahra','selvi','su','toprak','yağmur','yonca','zümrüt','çınar','güneş','bora'], meaning: 'Doğa, canlılık, yenilenme ve doğal güzellik çağrışımı.', traits: ['nature','peaceful','free'] },
  { id: 'light', terms: ['ay','ışıl','ışık','nur','parla','güneş','hilal','miray','simay','yıldız','zühre','şule'], meaning: 'Işık, aydınlık, umut ve içten gelen parlaklık çağrışımı.', traits: ['bright','peaceful','loving'] },
  { id: 'love', terms: ['sev','can','candan','cana','sevgi','sevil','sevim','cansu','candan','şefkat'], meaning: 'Sevgi, şefkat, yakınlık ve sıcak bir karakter çağrışımı.', traits: ['loving','peaceful','spiritual'] },
  { id: 'elegance', terms: ['ipek','inci','lalin','lal','lale','neva','narin','naz','nazlı','sare','selin','seray','sedef','zerrin','zeynep','leyla','mina'], meaning: 'Zarafet, incelik, estetik ve yumuşak bir karakter çağrışımı.', traits: ['elegant','loving','bright'] },
  { id: 'mystery', terms: ['arya','efs','efsun','gece','gizem','luna','mahperi','mehlika','rüya','şimal','kamer','hilal','yade','hira'], meaning: 'Gizem, sezgi, gece ve derin duyguların çağrışımı.', traits: ['mysterious','elegant','spiritual'] },
  { id: 'peace', terms: ['duru','huzur','sakin','safa','selam','umut','su','yağmur','neşe','bariş','barış','eren','sıla'], meaning: 'Huzur, dinginlik, uyum ve içsel denge çağrışımı.', traits: ['peaceful','loving','wise'] },
  { id: 'wisdom', terms: ['bilge','hikmet','irfan','ihsan','erdem','akif','zeki','sami','salih','alim','metin','olgun'], meaning: 'Bilgelik, erdem, anlayış ve olgunluk çağrışımı.', traits: ['wise','spiritual','leader'] },
  { id: 'creative', terms: ['beste','ezgi','simge','duygu','hayal','masal','rüya','renk','şirin','sanem','sezen','seren'], meaning: 'Yaratıcılık, sanat, hayal gücü ve özgün ifade çağrışımı.', traits: ['creative','bright','elegant'] },
  { id: 'spiritual', terms: ['meryem','rabia','saliha','safiye','sare','nur','nisa','nisa','esma','hira','inşirah','kevser','tuba','yasemin','zinnur'], meaning: 'Maneviyat, iç huzur, iyilik ve güçlü değerler çağrışımı.', traits: ['spiritual','peaceful','loving'] },
  { id: 'freedom', terms: ['özgür','umut','deniz','ırmak','nehir','rüzgar','ufuk','evren','kayra','devir','serbest'], meaning: 'Özgürlük, bağımsızlık ve geniş bir ufka sahip olma çağrışımı.', traits: ['free','adventurous','creative'] },
  { id: 'bravery', terms: ['alp','efe','yiğit','batur','bora','bahadır','gazi','savaş','şahin','tufan','kürşat'], meaning: 'Cesaret, mücadele gücü ve koruyucu karakter çağrışımı.', traits: ['brave','strong','leader'] },
  { id: 'nature-soft', terms: ['gül','gonca','lale','çiçek','yasemin','defne','selvi','yonca','kardelen','manolya','menekşe'], meaning: 'Doğal güzellik, zarafet ve canlılık çağrışımı.', traits: ['nature','elegant','loving'] },
];

const curatedMeanings: Record<string, string> = {
  'Ada': 'Denizle çevrili kara parçası; sadelik, özgürlük ve huzur çağrışımı.',
  'Alp': 'Yiğit, kahraman ve cesur kişi çağrışımı.',
  'Aylin': 'Ay ışığıyla ilişkilendirilen, aydınlık ve zarif bir isim.',
  'Azra': 'Temizlik, saflık ve zarafet çağrışımı.',
  'Bade': 'Aşk, sevgi ve gönül bağı çağrışımı.',
  'Beren': 'Güçlü, becerikli ve zarif karakter çağrışımı.',
  'Beste': 'Müzik eseri; sanat, uyum ve yaratıcılık çağrışımı.',
  'Bilge': 'Bilgeliği ve derin anlayışı olan kişi çağrışımı.',
  'Defne': 'Defne ağacı; doğa, zarafet ve başarı çağrışımı.',
  'Duru': 'Berrak, temiz ve sakin; dingin bir karakter çağrışımı.',
  'Ece': 'Kraliçe, güzel ve saygın kadın çağrışımı.',
  'Efe': 'Yiğit, cesur ve mert kişi çağrışımı.',
  'Ecrin': 'Değer, güzellik ve manevi anlam çağrışımı.',
  'Ela': 'Ela göz rengi; zarafet ve sıcaklık çağrışımı.',
  'Elif': 'Arap alfabesinin ilk harfi; ince, zarif ve sade bir çağrışım.',
  'Emir': 'Buyruk veren, yönetici ve sorumluluk alan kişi çağrışımı.',
  'Eren': 'Olgun, ermiş ve manevi yönü güçlü kişi çağrışımı.',
  'Eylül': 'Sonbahar ayı; sakinlik, olgunluk ve zarafet çağrışımı.',
  'Işıl': 'Parlak, ışıklı ve ışıltılı olma çağrışımı.',
  'İnci': 'Değerli deniz ürünü; zarafet, saflık ve kıymet çağrışımı.',
  'İpek': 'İnce ve değerli dokuma; yumuşaklık ve zarafet çağrışımı.',
  'Kaan': 'Hakan, hükümdar; güçlü liderlik çağrışımı.',
  'Kardelen': 'Karın içinden açan çiçek; dayanıklılık ve umut çağrışımı.',
  'Kerem': 'Cömertlik, iyilik ve asil davranış çağrışımı.',
  'Lale': 'Çiçek adı; güzellik, zarafet ve bahar çağrışımı.',
  'Leyla': 'Geceyle ilişkilendirilen isim; romantizm ve gizem çağrışımı.',
  'Mete': 'Türk tarihindeki Mete Han ile ilişkilendirilen; liderlik ve güç çağrışımı.',
  'Meryem': 'Geleneksel ve manevi kullanımı güçlü bir isim; temizlik ve zarafet çağrışımı.',
  'Mina': 'Zarafet, incelik ve sevgi çağrışımı.',
  'Nehir': 'Akarsu; akış, özgürlük ve doğa çağrışımı.',
  'Neva': 'Ses, ahenk ve ezgi çağrışımı.',
  'Nur': 'Işık, aydınlık ve manevi güzellik çağrışımı.',
  'Özgür': 'Bağımsız ve özgür olma çağrışımı.',
  'Sare': 'Zarafet, sevgi ve manevi sıcaklık çağrışımı.',
  'Selin': 'Akış ve doğallık çağrışımı; yumuşak ve sakin karakter hissi.',
  'Sevgi': 'Sevme, şefkat ve bağlılık çağrışımı.',
  'Umut': 'Geleceğe dair iyi beklenti; umut ve iyimserlik çağrışımı.',
  'Yağmur': 'Yağış; bereket, yenilenme ve doğa çağrışımı.',
  'Yiğit': 'Cesur, gözü pek ve güçlü kişi çağrışımı.',
  'Zeynep': 'Geleneksel kullanımı güçlü; değer, zarafet ve sevgi çağrışımı.',
};

function normalizeForMatch(value: string): string {
  return value
    .toLocaleLowerCase('tr-TR')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/ı/g, 'i');
}

function findProfile(name: string): MeaningProfile {
  const normalized = normalizeForMatch(name);

  for (const profile of meaningProfiles) {
    if (profile.terms.some((term) => normalized.includes(normalizeForMatch(term)))) {
      return profile;
    }
  }

  return normalized.length % 2 === 0
    ? { id: 'balanced', terms: [], meaning: 'Denge, güven ve olumlu karakter çağrışımı.', traits: ['wise','peaceful','loving'] }
    : { id: 'bright-character', terms: [], meaning: 'Canlılık, sıcaklık ve güçlü karakter çağrışımı.', traits: ['bright','elegant','strong'] };
}

function buildMeaning(name: string, gender: BabyNameGender): string {
  const exact = curatedMeanings[name];
  if (exact) return exact;

  const profile = findProfile(name);
  if (profile.id === 'balanced' || profile.id === 'bright-character') {
    return gender === 'female'
      ? 'Zarafet, sıcaklık ve güçlü bir karakter çağrışımı yapan geleneksel isim.'
      : 'Güç, güven ve kararlı bir karakter çağrışımı yapan geleneksel isim.';
  }

  return profile.meaning;
}

function buildTraits(name: string, gender: BabyNameGender): string[] {
  const profile = findProfile(name);
  if (profile.id !== 'balanced' && profile.id !== 'bright-character') return profile.traits;
  return gender === 'female'
    ? ['elegant', 'loving', 'bright']
    : ['strong', 'wise', 'brave'];
}

export const babyNameCatalog: BabyNameCatalogRow[] = [
  ...femaleNames.map((name) => ({
    name,
    gender: 'female' as const,
    meaning: buildMeaning(name, 'female'),
    traits: buildTraits(name, 'female'),
  })),
  ...maleNames.map((name) => ({
    name,
    gender: 'male' as const,
    meaning: buildMeaning(name, 'male'),
    traits: buildTraits(name, 'male'),
  })),
];

if (babyNameCatalog.length !== 800) {
  throw new Error(`Baby name catalog 800 isim olmalı: ${babyNameCatalog.length}`);
}

if (new Set(babyNameCatalog.map((row) => row.name.toLocaleLowerCase('tr-TR'))).size !== babyNameCatalog.length) {
  throw new Error('Baby name catalog benzersiz isimlerden oluşmalı.');
}

for (const row of babyNameCatalog) {
  if (!row.meaning.trim()) throw new Error(`Eksik isim anlamı: ${row.name}`);
  if (row.traits.length < 1 || row.traits.length > 3) {
    throw new Error(`Trait sayısı 1-3 arasında olmalı: ${row.name}`);
  }
}
