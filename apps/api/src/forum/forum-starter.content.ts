import { editorialAccount, type ForumEditorialRole } from './forum-editorial.js';

export const FORUM_STARTER_CATEGORIES = {
  belirtiler: 'Gebelik belirtileri',
  'gebelik-haftalari': 'İlk trimester, ikinci trimester, üçüncü trimester ve bebek gelişimi',
  'beslenme-ve-gunluk-yasam': 'Gebelikte beslenme',
  'doguma-hazirlik': 'Doğum hazırlığı',
  duygular: 'Manevi destek',
  'genel-sohbet': 'Bebek isimleri ile eş ve aile desteği',
  'doktor-kontrolleri': 'Kontrol randevuları',
} as const;

export type ForumStarterCategorySlug = keyof typeof FORUM_STARTER_CATEGORIES;

type SeedReply = { role: ForumEditorialRole; body: string };
type SeedTopic = {
  slug: ForumStarterCategorySlug;
  role: ForumEditorialRole;
  title: string;
  body: string;
  replies: SeedReply[];
};

const topics: SeedTopic[] = [
  {
    slug: 'belirtiler',
    role: 'editor',
    title: 'Bulantı günlerinde günü biraz daha kolaylaştırmak',
    body: 'İlk haftalarda mide hassasiyeti günü ağırlaştırabiliyor. Küçük molalar, hafif yiyecekler ve dinlenme konusunda neler işe yarayabilir? Kendi yolunu paylaşırsan bu sohbet başkasına da eşlik eder.',
    replies: [
      { role: 'guide', body: 'Küçük ve sık öğünler ile oda sıcaklığında su, bazı kişilerde mideyi daha sakin tutabiliyor. Şiddetli veya uzun süren bulantıda sağlık uzmanına danışmak önemli.' },
      { role: 'team', body: 'Kokusu ağır gelen yemekleri bir süreliğine ertelemek de denenen yollardan. Her beden aynı şeye yanıt vermez.' },
      { role: 'editor', body: 'Bu başlık teşhis yeri değil. İşe yarayan küçük bir rutinin varsa, abartmadan yazabilirsin.' },
    ],
  },
  {
    slug: 'belirtiler',
    role: 'guide',
    title: 'Yorgunluk bastırınca tempo nasıl yumuşuyor?',
    body: 'Gebeliğin bazı dönemlerinde uykusuzluk ve halsizlik bir arada gelebiliyor. İş, ev ve dinlenme dengesini nasıl kuruyorsunuz? Ağır bir bitkinlikte bunu normal saymadan sormak da yerinde.',
    replies: [
      { role: 'team', body: 'Kısa bir uzanma, ekranı bir süre kapatmak ve suyu ertelememek günü bölebilir. Yorgunluk nefes darlığı veya baygınlıkla birlikteyse ertelemeyin.' },
      { role: 'editor', body: 'Aynı saatte yatmayı denemek herkese yetmeyebilir. Sizde işe yarayan sakin bir kapanış varsa buraya bırakın.' },
      { role: 'guide', body: 'Öğleden sonra kısa bir ara, geceyi tamamen kurtarmasa da günü taşınır kılabiliyor.' },
    ],
  },
  {
    slug: 'belirtiler',
    role: 'team',
    title: 'Koku hassasiyeti mutfağı nasıl değiştiriyor?',
    body: 'Bir süre önce sevilen bir koku artık ağır gelebilir. Evdeki yemek, temizlik ve dışarıdaki kokularla nasıl anlaşıyorsunuz? Rahatsızlık artarsa bunu kontrolde anlatmak da mümkün.',
    replies: [
      { role: 'editor', body: 'Pencereyi aralamak, yemeği başka bir odada ısıtmak ve kokulu ürünleri azaltmak sık duyulan küçük düzenlemeler.' },
      { role: 'guide', body: 'Hassasiyet tek başına bir hastalık adı değildir. Baş dönmesi veya kusma eşlik ediyorsa sağlık kuruluşuna sorun.' },
      { role: 'team', body: 'Evdeki diğer kişilerin bunu bilmesi, tartışmayı azaltabiliyor. Siz nasıl anlattınız?' },
    ],
  },
  {
    slug: 'belirtiler',
    role: 'editor',
    title: 'Mide yanması akşamları sohbeti açıyor',
    body: 'Özellikle ilerleyen haftalarda yemekten sonra göğüste yanma hissi konuşuluyor. Yatmadan önceki öğün ve yastık yüksekliği hakkında neler deniyorsunuz? Şiddetli ağrıyı burada çözmeyelim.',
    replies: [
      { role: 'guide', body: 'Yemeğin üzerinden biraz zaman geçtikten sonra uzanmak bazı kişilere iyi gelebilir. Sürekli yanma, kusma veya göğüs ağrısı varsa muayene gecikmesin.' },
      { role: 'team', body: 'Baharatı azaltmak her menüde şart diye bir kural yok. Sizin sofranızda ne değişti, onu merak ediyoruz.' },
      { role: 'editor', body: 'İlaç adı veya doz yazmayalım. Karar, sizi izleyen sağlık ekibine kalsın.' },
      { role: 'guide', body: 'Gece kalkıp su içmek de bir rutin olabiliyor. Sizde uyku mu, yanma mı daha önde?' },
    ],
  },
  {
    slug: 'gebelik-haftalari',
    role: 'guide',
    title: 'İlk trimesterde kendinizi daha iyi hissetmek için neler yapıyorsunuz?',
    body: 'Gebeliğin ilk haftaları hem heyecanlı hem de yorucu olabiliyor. Bu dönemde dinlenme, günlük rutin ve beslenme konusunda neler işe yarayabilir? Birlikte konuşalım.',
    replies: [
      { role: 'editor', body: 'Her gebelik farklı ilerliyor. Küçük ve sık öğünler, yeterli sıvı tüketimi ve dinlenme bazı kişilerde yardımcı olabiliyor. Şiddetli veya uzun süren şikâyetlerde sağlık uzmanına danışmak önemli.' },
      { role: 'team', body: 'Takvimi sıkı tutmak zorunda değilsiniz. Bugün yeten kadarını yapmak da bir tempo.' },
      { role: 'guide', body: 'İlk haftalarda belirtiler görünür olmayabilir. Karşılaştırma yerine kendi gününüzü yazın.' },
    ],
  },
  {
    slug: 'gebelik-haftalari',
    role: 'team',
    title: 'On ikinci hafta civarında tempo değişiyor mu?',
    body: 'Birçok kişi bu döneme doğru enerjinin biraz toparlandığını anlatıyor. Sizde böyle bir eşik oldu mu, olmadı mı? Olmaması bir gerilik sayılmaz. Kendi haftanızı kısaca tarif edebilirsiniz.',
    replies: [
      { role: 'editor', body: 'Hafta numarası bir yarış çizgisi değil. Aynı haftadaki iki gebelik de aynı günü yaşamaz.' },
      { role: 'guide', body: 'Kontrol tarihlerinizi buraya yazmak zorunda değilsiniz. Yalnızca günün nasıl aktığını paylaşmak yeterli.' },
    ],
  },
  {
    slug: 'gebelik-haftalari',
    role: 'editor',
    title: 'İkinci trimesterde hareket ve nefes nasıl değişiyor?',
    body: 'Karın büyüdükçe merdiven, yürüyüş ve uyku pozisyonu yeniden kuruluyor. Bu dönemde size iyi gelen bir tempo var mı? Nefes darlığı veya ani şişlik olursa sohbeti bırakıp sağlık kuruluşuna başvurun.',
    replies: [
      { role: 'guide', body: 'Kısa yürüyüşleri günün serin saatine almak sık anlatılan bir düzen. Mesafe hedefi koymak şart değil.' },
      { role: 'team', body: 'Yan yatmak herkese aynı konforu vermeyebilir. Yastıkla denenen bir düzeniniz varsa yazın.' },
      { role: 'editor', body: 'Egzersiz önerisini buradan kişiselleştirmeyelim. Sizi izleyen ekibin sınırı esas.' },
      { role: 'guide', body: 'Bu aylarda kıyafet ve ayakkabı da sohbet konusu olabiliyor. Rahat eden bir seçiminiz var mı?' },
    ],
  },
  {
    slug: 'gebelik-haftalari',
    role: 'guide',
    title: 'Bebek hareketlerini ilk kez nasıl fark ettiniz?',
    body: 'Kimi zaman kelebek, kimi zaman gurultu diye anlatılan o ilk kıpırtı herkeste aynı haftada olmayabiliyor. Siz ne zaman ve nasıl fark ettiniz? Henüz hissetmemek de bu başlığa ait.',
    replies: [
      { role: 'team', body: 'Plasentanın duruşu ve gebelik haftası hissin zamanını değiştirebilir. Tek bir gün herkes için eşik değildir.' },
      { role: 'editor', body: 'Hareketin birden azalması sizi endişelendiriyorsa uygulamadaki yorumu beklemeyin. Sağlık kuruluşuna sorun.' },
      { role: 'guide', body: 'Eşin veya aileden birinin elini koyup beklemesi güzel bir an olabiliyor. Sizde nasıl paylaşıldı?' },
    ],
  },
  {
    slug: 'gebelik-haftalari',
    role: 'team',
    title: 'Üçüncü trimesterde uyku neden bölünüyor?',
    body: 'Sık idrara çıkma, kasıkta çekilme ve aynı pozisyonda kalamamak geceleri bölebiliyor. Uyku düzeniniz bu haftalarda nasıl? Gündüz kısa bir dinlenme işe yarıyor mu, onu da konuşalım.',
    replies: [
      { role: 'editor', body: 'Gece birkaç kez uyanmak bu dönemde sık anlatılır. Baş ağrısı, görme değişikliği veya şiddetli baş ağrısı eşlik ederse aynı gece değerlendirilsin.' },
      { role: 'guide', body: 'Akşam sıvıyı tamamen kesmek herkes için doğru olmayabilir. Kendi dengenizi sağlık ekibinizle konuşun.' },
    ],
  },
  {
    slug: 'gebelik-haftalari',
    role: 'editor',
    title: 'Son haftalarda çanta, yol ve tempo bir arada',
    body: 'Doğum yaklaşırken ev işi, yol süresi ve çanta aynı güne sıkışabiliyor. Son haftaları aceleye getirmeden nasıl bölüyorsunuz? Kesin bir doğum günü vaadi bu başlıkta yok.',
    replies: [
      { role: 'guide', body: 'Çantayı haftalar önce eksik listeyle hazırlamak, son güne bırakmaktan daha sakin gelebilir. Liste kişiden kişiye değişir.' },
      { role: 'team', body: 'Hastaneye gidiş yolunu bir kez gündüz denemek, gece telaşını azaltan pratik bir adım olarak anlatılıyor.' },
      { role: 'editor', body: 'Kasılma, su gelişi veya kanama olduysa buraya yazıp beklemeyin. Doğum biriminize başvurun.' },
    ],
  },
  {
    slug: 'gebelik-haftalari',
    role: 'guide',
    title: 'Haftalık gelişimi nasıl takip ediyorsunuz?',
    body: 'Boy, ağırlık ve hafta notu merak uyandırıyor. Uygulamadaki genel bilgiyle kendi kontrolünüzü nasıl ayırıyorsunuz? Ölçüler bir yarış değil. Sizin takip ritminiz nasıl?',
    replies: [
      { role: 'team', body: 'Genel hafta notu, sizin ultrason sonucunuzun yerine geçmez. İkisini aynı cümlede eşitlemeyelim.' },
      { role: 'editor', body: 'Merak ettiğiniz bir haftayı sorabilirsiniz. Cevap kişisel bir ölçüm sözü olmaz.' },
      { role: 'guide', body: 'Bazı kişiler not tutuyor, bazıları yalnız kontrol gününü bekliyor. İkisi de anlaşılır.' },
      { role: 'team', body: 'Bebeğin cinsiyeti veya adı bu başlıkta zorunlu değil. Gelişimi konuşmak yeterli.' },
    ],
  },
  {
    slug: 'gebelik-haftalari',
    role: 'team',
    title: 'İkiz veya tekil, hafta sohbeti nasıl kurulur?',
    body: 'Çoğul gebelikte tempo ve kontroller daha sık konuşulabiliyor. Tekil gebelikteki bir deneyim herkese ölçü olmasın. Kendi düzeninizi, yargılamadan, nasıl anlatırsınız?',
    replies: [
      { role: 'editor', body: 'Bu alanda tıbbi risk listesi çıkarmayalım. Sık kontrol size önerildiyse gerekçeyi buradan değil, ekibinizden alın.' },
      { role: 'guide', body: 'Dinlenme ihtiyacı daha erken gelebilir. Bunu tembellik diye etiketlemeyelim.' },
    ],
  },
  {
    slug: 'beslenme-ve-gunluk-yasam',
    role: 'editor',
    title: 'Küçük öğünler günü nasıl bölüyor?',
    body: 'Üç büyük öğün yerine gün içine yayılan küçük tabaklar bazı kişilerde daha rahat anlatılıyor. Sizin sofranızda bu düzen var mı? Yasak liste biriktirmeyelim, işe yarayanı konuşalım.',
    replies: [
      { role: 'guide', body: 'Yanınızda kuru bir atıştırmalık bulundurmak, açlık bastırınca acele seçimi azaltabiliyor. Bu bir menü reçetesi değil.' },
      { role: 'team', body: 'Kahvaltıyı hiç sevmeyenler de var. Günün ilk lokmasını öğlene bırakmak size nasıl geliyor?' },
      { role: 'editor', body: 'Kilo hedefi veya kalori sayısı yazmayalım. Bunu izleyen sağlık ekibi konuşsun.' },
    ],
  },
  {
    slug: 'beslenme-ve-gunluk-yasam',
    role: 'guide',
    title: 'Su içmek unutulunca hatırlatma nereden gelsin?',
    body: 'Bulantı varken su bile ağır gelebilir. Gün içinde sıvıyı nasıl böldüğünüzü merak ediyoruz. Çay, ayran veya su; size hangisi daha kolay gidiyor?',
    replies: [
      { role: 'team', body: 'Bardağı gözünüzün önünde tutmak basit bir hatırlatma. Miktarı burada sayıya bağlamayalım.' },
      { role: 'editor', body: 'Çok az idrar, baş dönmesi veya baygınlık varsa sıvı sohbetini bırakıp sağlık kuruluşuna başvurun.' },
      { role: 'guide', body: 'Bardağı küçük tutmak, büyük bir sürahiyi bitirme zorunluluğundan daha kolay gelebilir.' },
    ],
  },
  {
    slug: 'beslenme-ve-gunluk-yasam',
    role: 'team',
    title: 'Dışarıda yemek seçerken nelere dikkat ediyorsunuz?',
    body: 'Misafirlik ve iş yemeği, evdeki düzeni bir anda değiştirebiliyor. Dışarıda kendinize nasıl bir pay bırakıyorsunuz? Utanılacak bir tabak yok. Pratik bir cümleniz varsa yazın.',
    replies: [
      { role: 'editor', body: 'İyi pişmiş yemek ve temiz su, sık hatırlanan genel bir özen. Restoran derecelendirmesi yapmayalım.' },
      { role: 'guide', body: '“Bugün bunu tercih ediyorum” demek, uzun bir açıklamadan daha kolay olabiliyor.' },
      { role: 'team', body: 'Tatlı isteği de bu sofranın parçası. Onu ayrı bir suç gibi anlatmayalım.' },
      { role: 'editor', body: 'Besin zehirlenmesi şüphesinde evde beklemek yerine sağlık kuruluşuna sorun.' },
    ],
  },
  {
    slug: 'beslenme-ve-gunluk-yasam',
    role: 'editor',
    title: 'Tatlı ve tuz isteği gelince sofra nasıl kuruluyor?',
    body: 'Bir dönem tatlı, bir dönem tuzlu istek öne çıkabiliyor. Bunu irade meselesi saymadan nasıl karşılıyorsunuz? Aşırı kısıtlama da serbestlik de bu başlığın konusu değil.',
    replies: [
      { role: 'guide', body: 'İsteği küçük bir porsiyonla karşılamak, bütün günü o düşünceyle geçirmemeye yardım edebiliyor.' },
      { role: 'team', body: 'Evde başkası aynı şeyi yemiyorsa bunu kişisel bir kusur diye okumayın.' },
      { role: 'editor', body: 'Şeker veya tansiyon takibiniz varsa porsiyon kararını buradaki yorumlara bırakmayın.' },
    ],
  },
  {
    slug: 'doguma-hazirlik',
    role: 'guide',
    title: 'Doğum tercihini eşinizle nasıl konuşuyorsunuz?',
    body: 'Hastane, eşlik edecek kişi ve sakinleştiren bir cümle önceden konuşulunca son gün daha anlaşılır olabiliyor. Plan değişebilir. Siz bu konuşmayı hangi haftada açtınız?',
    replies: [
      { role: 'team', body: 'Kısa bir not yeter: kim aranacak, çanta nerede, yol ne kadar. Roman yazmak gerekmiyor.' },
      { role: 'editor', body: 'Doğum şeklini buradan önermeyiz. Bunu sizi izleyen ekip ve sizin koşullarınız belirler.' },
    ],
  },
  {
    slug: 'doguma-hazirlik',
    role: 'team',
    title: 'Hastane çantasını ne zaman hazırlıyorsunuz?',
    body: 'Erken hazırlamak bazılarını rahatlatır, bazılarını acele hissettirir. Siz çantayı hangi haftada, kimle birlikte düşünüyorsunuz? Eksik bir eşya doğumun tek ölçüsü değildir.',
    replies: [
      { role: 'editor', body: 'Kimlik, evrak ve rahat bir kıyafet sık anlatılan başlangıç. Hastanenin kendi listesi varsa o esas alınır.' },
      { role: 'guide', body: 'Bebek tarafını çok erken doldurmak zorunda değilsiniz. Anne ve refakatçi payını da ayırmak işe yarayabiliyor.' },
      { role: 'team', body: 'Listenizi buraya pazar yeri gibi yazmayın. Size iyi gelen bir sırayı paylaşın.' },
    ],
  },
  {
    slug: 'doguma-hazirlik',
    role: 'editor',
    title: 'Doğumun yaklaştığını düşündüren belirtileri nasıl ayırıyorsunuz?',
    body: 'Sırtta toplanma, kasılma veya suyun gelmesi kaygı yaratabiliyor. Bu başlık teşhis koymaz. Sizde “bunu ekibe sorayım” dediğiniz bir eşik var mı? Varsa genel hatlarıyla anlatın.',
    replies: [
      { role: 'guide', body: 'Düzenli ve şiddetlenen kasılma, kanama veya su gelişi bekleme konusu değildir. Doğum biriminizle iletişime geçin.' },
      { role: 'team', body: 'Alıştırma kasılmaları ile doğumun ayrımını uygulama yapamaz. Emin değilseniz sormak yerindedir.' },
      { role: 'editor', body: 'Gece yarısı yazılan bir yorum, sağlık ekibinin yerini tutmaz. Önce arayın, sonra isterseniz deneyimi paylaşın.' },
      { role: 'guide', body: 'Yanınızda birinin telefonunun açık olması pratik bir hazırlık olarak anlatılıyor.' },
    ],
  },
  {
    slug: 'doguma-hazirlik',
    role: 'guide',
    title: 'Doğumda yanında kim olsun istiyorsunuz?',
    body: 'Eş, anne, bir arkadaş ya da yalnız kalmak isteyenler var. Bu tercih değişebilir ve her aile aynı düzeni kurmak zorunda değil. Sizin için eşlik ne anlama geliyor?',
    replies: [
      { role: 'team', body: 'Hastanenin refakat kuralı evdeki plandan önce gelir. Bunu önceden sormak sürprizi azaltır.' },
      { role: 'editor', body: 'Kimseyi suçlu hissettirmeyelim. “Şimdilik bunu istiyorum” demek yeterli bir cümle.' },
    ],
  },
  {
    slug: 'duygular',
    role: 'team',
    title: 'Kaygı geldiğinde günü nasıl yavaşlatıyorsunuz?',
    body: 'Haber okumak, başkasının doğum anlatısı ve gece düşünceleri kaygıyı büyütebiliyor. Sizde işe yarayan kısa bir ara var mı? Ağır ve süren bir bunalma varsa bunu yalnız bu sayfada taşımamak önemli.',
    replies: [
      { role: 'editor', body: 'Bir bardak su, pencere kenarı veya kısa bir yürüyüş bazı kişilerde nefesi yavaşlatabiliyor. Bu bir tedavi değildir.' },
      { role: 'guide', body: 'Uyku, iştah veya günlük iş birden bozulduysa bir sağlık uzmanıyla konuşmak güçlülük sayılır.' },
      { role: 'team', body: 'Başkasının korkutucu hikâyesini burada tekrar etmeyelim. Size iyi gelen sakin bir cümle yeter.' },
    ],
  },
  {
    slug: 'duygular',
    role: 'editor',
    title: 'Kısa bir niyet, günü nasıl karşılayabilir?',
    body: 'Manevi yolculuktaki niyet, hüküm vermeden güne küçük bir yön bırakır. Bugün kendinize hangi yumuşak cümleyi kuruyorsunuz? İnanç biçimi farklı olanlar da bu başlıkta kendi sözüyle durabilir.',
    replies: [
      { role: 'guide', body: '“Bugün acele etmemeyi niyet ediyorum” gibi kısa bir cümle yeter. Uzun bir metin şart değil.' },
      { role: 'team', body: 'Niyet, tıbbi bir sonuç vaat etmez. Günlük hayata eşlik eden sakin bir hatırlatmadır.' },
    ],
  },
  {
    slug: 'duygular',
    role: 'guide',
    title: 'Dua veya ayet okumak size nasıl eşlik ediyor?',
    body: 'Kimi kişi kısa bir dua, kimi kişi bir ayetin mealiyle günü yumuşatıyor. Bu alan dinî hüküm üretmez. Size iyi gelen saygılı bir okuma biçimi varsa, kaynağıyla birlikte paylaşabilirsiniz.',
    replies: [
      { role: 'team', body: 'Arapça metin, meal ve sessiz bir okuma aynı kapıda durabilir. Birini diğerinden üstün saymayalım.' },
      { role: 'editor', body: 'Uydurma hadis veya kesin sevap ölçüsü yazmayalım. Emin olmadığınız metni olduğu gibi aktarmayın.' },
      { role: 'guide', body: 'Okumak istemeyen de bu yolculukta yer alabilir. Zorlamak bu başlığın işi değil.' },
      { role: 'team', body: 'Uygulamadaki yayımlanmış dualar ve ayetler, sohbetin yerine değil yanına konur.' },
    ],
  },
  {
    slug: 'duygular',
    role: 'team',
    title: 'Minnet duyulan küçük bir anı nasıl fark ediyorsunuz?',
    body: 'Büyük bir mucize beklemeden, bir gülüş veya sakin bir öğle de anlatılabilir. Bugün içinden teşekkür geçen küçük bir şey oldu mu? Olmadıysa onu da dürüstçe bırakabilirsiniz.',
    replies: [
      { role: 'editor', body: 'Minnet, zor günü yok saymak değildir. İkisini aynı cümlede taşımak mümkün.' },
      { role: 'guide', body: 'Bir satır yazmak, uzun bir günlük tutmaktan daha kolay başlayabilir.' },
    ],
  },
  {
    slug: 'genel-sohbet',
    role: 'editor',
    title: 'Işık, Deniz, Elif: isim seçerken nelere bakıyorsunuz?',
    body: 'Anlam, ses, aile büyüklerinin hatırası ve sizin kulağınıza yumuşak gelen çağrışım bir arada durabiliyor. Bebek ismini seçerken sizin için vazgeçilmez olan ne? Liste yarışı açmayalım.',
    replies: [
      { role: 'guide', body: 'Anlamını sevdiğiniz bir isim, başkasının listesinde de olabilir. Ortak bir ad, sizin hikâyenizi eksiltmez.' },
      { role: 'team', body: 'Işık gibi yumuşak çağrışımlar kadar kısa ve net adlar da anlatılıyor. Sizde ölçü hangisi?' },
      { role: 'editor', body: 'Uygulamadaki isim kataloğu bir öneri havuzudur. Karar ailenin kalır.' },
    ],
  },
  {
    slug: 'genel-sohbet',
    role: 'guide',
    title: 'Anlamı sevilen isimleri nasıl eleyeceksiniz?',
    body: 'Beğenilen adlar çoğalınca seçmek zorlaşabiliyor. İki veya üç ada indirirken hangi soruyu soruyorsunuz? Eşle aynı adı sevmemek de bu sohbetin doğal bir parçası.',
    replies: [
      { role: 'team', body: 'Yüksek sesle söylemek, kâğıtta güzel duran bir adı eleyebiliyor. Bunu birlikte denemek işe yarayabilir.' },
      { role: 'editor', body: 'Aile büyüklerine sürpriz bırakmak veya erken söylemek, doğru tek bir yol değildir.' },
      { role: 'guide', body: 'Kız, erkek veya henüz bilinmeyen cinsiyet için ayrı listeler tutulabilir. Biri diğerini kapatmak zorunda değil.' },
      { role: 'team', body: 'Alay edilen veya zor yazılan bir adı sevmek de sizin hakkınız. Gerekçenizi kısaca anlatabilirsiniz.' },
    ],
  },
  {
    slug: 'genel-sohbet',
    role: 'team',
    title: 'Eşle günün yorgunluğunu nasıl paylaşıyorsunuz?',
    body: 'Kontrol, ev işi ve duygular tek kişide birikmesin diye küçük bir paylaşım yeterli olabiliyor. Eşiniz veya yanınızdaki kişi bugünü nasıl duyuyor? Yalnız yürüyenler de kendi cümlesini yazabilir.',
    replies: [
      { role: 'editor', body: '“Bugün şunu devralır mısın?” somut bir cümle, uzun bir tartışmadan daha anlaşılır olabiliyor.' },
      { role: 'guide', body: 'Eşin gebeliği birebir hissetmemesi ilgisizlik sayılmak zorunda değil. Anlatmak için sakin bir saat seçmek işe yarayabilir.' },
    ],
  },
  {
    slug: 'genel-sohbet',
    role: 'editor',
    title: 'Aileden gelen tavsiyeyi nasıl karşılıyorsunuz?',
    body: 'Anne, kayınvalide veya bir komşu iyi niyetle çok şey söyleyebiliyor. Sınır koyarken ilişkiyi de korumak mümkün mü? İşe yaramayan bir öğüdü nazikçe nasıl geri çeviriyorsunuz?',
    replies: [
      { role: 'guide', body: '“Bunu doktorumuzla konuştuk, şimdilik böyle ilerliyoruz” bazı evlerde tartışmayı kısaltan bir cümle.' },
      { role: 'team', body: 'Her öğüdü uygulamak zorunda değilsiniz. Teşekkür edip kendi düzeninizde kalmak da bir cevap.' },
      { role: 'editor', body: 'Aile sohbetini teşhis yerine koymayalım. Tıbbi karar başka kapıda.' },
    ],
  },
  {
    slug: 'doktor-kontrolleri',
    role: 'guide',
    title: 'Kontrole giderken soru listeniz nasıl duruyor?',
    body: 'Odada heyecan olunca soru unutulabiliyor. Telefona iki üç cümle yazmak işe yarıyor mu? Sonuçlarınızı buraya yapıştırmayın. Yalnızca sormayı hatırladığınız yolu paylaşın.',
    replies: [
      { role: 'team', body: 'En merak ettiğiniz soruyu listenin başına almak, süre kısalırsa onu kurtarabilir.' },
      { role: 'editor', body: 'Tahlil sonucu yorumlamak bu forumun işi değil. Anlamını size bakan ekip anlatır.' },
      { role: 'guide', body: 'Yanınızda biri not tutuyorsa, konuşma bitince birlikte okumak unutulanı azaltabiliyor.' },
    ],
  },
  {
    slug: 'doktor-kontrolleri',
    role: 'team',
    title: 'Ultrason gününü sakin karşılamak için ne yapıyorsunuz?',
    body: 'Ekrana bakmadan önceki bekleyiş heyecanlı da kaygılı da olabiliyor. O sabah size iyi gelen küçük bir hazırlık var mı? Görüntüyü burada tıbbi olarak okumayalım.',
    replies: [
      { role: 'editor', body: 'Randevu saatinden önce su, tuvalet ve yol süresini düşünmek pratik bir hazırlık olarak anlatılıyor.' },
      { role: 'guide', body: 'Sonucu hemen duymak istemeyen de, eşine aynı anda baktırmak isteyen de olabilir. İkisi de anlaşılır.' },
      { role: 'team', body: 'Beklenenden farklı bir cümle duyarsanız, ikinci soruyu sormak hakkınız. Buradaki yorum onun yerine geçmez.' },
      { role: 'editor', body: 'Sevinçli bir günü paylaşmak isterseniz ölçüsüz bir vaat eklemeden yazabilirsiniz.' },
    ],
  },
];

const published = Date.parse('2026-10-01T08:00:00.000Z');

export type ForumStarterReply = {
  id: string;
  topicId: string;
  authorUserId: string;
  nickname: string;
  body: string;
  createdAt: string;
};

export type ForumStarterTopic = {
  id: string;
  slug: ForumStarterCategorySlug;
  categoryLabel: string;
  authorUserId: string;
  nickname: string;
  title: string;
  body: string;
  createdAt: string;
  replies: ForumStarterReply[];
};

function seedId(prefix: string, index: number) {
  return `${prefix}-${index.toString(16).padStart(12, '0')}`;
}

export const FORUM_STARTER_TOPICS: ForumStarterTopic[] = topics.map((topic, topicIndex) => {
  const author = editorialAccount(topic.role);
  const id = seedId('f0ed1000-0000-4000-8000', topicIndex + 1);
  const created = new Date(published + topicIndex * 60 * 60 * 1000).toISOString();
  return {
    id,
    slug: topic.slug,
    categoryLabel: FORUM_STARTER_CATEGORIES[topic.slug],
    authorUserId: author.id,
    nickname: author.nickname,
    title: topic.title,
    body: topic.body,
    createdAt: created,
    replies: topic.replies.map((reply, replyIndex) => {
      const voice = editorialAccount(reply.role);
      return {
        id: seedId('f0ed2000-0000-4000-8000', topicIndex * 10 + replyIndex + 1),
        topicId: id,
        authorUserId: voice.id,
        nickname: voice.nickname,
        body: reply.body,
        createdAt: new Date(published + topicIndex * 60 * 60 * 1000 + (replyIndex + 1) * 60 * 1000).toISOString(),
      };
    }),
  };
});
