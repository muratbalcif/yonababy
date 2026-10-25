export const DAILY_LIBRARY_CATEGORIES = ['message', 'motivation', 'rest', 'general'] as const;

export type DailyLibraryCategory = (typeof DAILY_LIBRARY_CATEGORIES)[number];

export type DailyLibraryNote = {
  contentId: string;
  slotId: string;
  category: DailyLibraryCategory;
  title: string;
  summary: string;
  body: string;
  publishDate: string;
  weekStart: number;
  weekEnd: number;
  priority: number;
};

const message = [
  ['Küçük bir nefes', 'Bugün her şeyi yetiştirmek zorunda değilsin. Kısa bir oturuş da günü taşıyabilir.'],
  ['Yumuşak tempo', 'Adımların yavaşsa bu bir eksik değildir. Bedenin bugünkü ritmini seçebilirsin.'],
  ['Bir bardak su', 'Suyu hatırlamak küçük bir özen olabilir. Bunu bir görev listesine çevirmene gerek yok.'],
  ['Pencere kenarı', 'Bir dakika dışarı bakmak da ara sayılır. Gözlerini ekrandan ayırmak yeter.'],
  ['Nazik başlangıç', 'Güne her şeyi planlayarak girmek zorunda değilsin. İlk nazik adım da başlangıçtır.'],
  ['Sessiz dakika', 'Sessizlik de bir şey yapmak sayılır. Bir dakika konuşmadan durabilirsin.'],
  ['Rahat bir oturuş', 'Oturuşunu düzeltmek için acele etme. Sana iyi gelen pozisyonu seçebilirsin.'],
  ['Kısa bir yürüyüş', 'Kısa bir yürüyüş, uzun bir program olmak zorunda değil. Kapıya kadar da yeter.'],
  ['Bugünün ölçüsü', 'Dünü bugünün ölçüsü yapmak zorunda değilsin. Bugün ayrı bir gün.'],
  ['Yarım kalan iş', 'Yarım kalan bir iş, günü başarısız yapmaz. Kaldığın yer yarın da durur.'],
  ['Telefonu bırakmak', 'Telefonu bir süre bırakmak da dinlenmektir. Her bildirime hemen dönmen gerekmez.'],
  ['Sıcak bir içecek', 'Sıcak bir içecek, durup nefes almak için küçük bir bahane olabilir.'],
  ['Işığı kısmak', 'Işığı biraz kısmak akşamı yumuşatabilir. Evin her köşesi aydınlık olmak zorunda değil.'],
  ['Yavaş çiğnemek', 'Lokmanı acele etmeden çiğnemek, öğünü bir yarış olmaktan çıkarabilir.'],
  ['Kapıyı kapatmak', 'Kapıyı kısa bir süre kapatmak, kendine yer açmak olabilir. Bunu açıklamak zorunda değilsin.'],
  ['Bir şarkı', 'Sevdiğin bir şarkı, günün temposunu değiştirebilir. Listeyi uzatmana gerek yok.'],
  ['Pencereyi aralamak', 'Temiz hava için pencereyi kısa süre aralamak yeter. Dışarı çıkmak şart değil.'],
  ['Omuzları bırakmak', 'Omuzlarının yukarıda kaldığını fark edersen, onları yavaşça bırakabilirsin.'],
  ['Bugünkü yeter', 'Bugün yetişenler yeter. Listenin sonuna varmak bir zorunluluk değil.'],
  ['Nazik bir cümle', 'Kendine söylediğin cümle bugün daha yumuşak olabilir. Sert bir uyarıya gerek yok.'],
  ['Küçük düzen', 'Tek bir köşeyi toplamak da düzen sayılır. Evin tamamını bitirmek zorunda değilsin.'],
  ['Su sesi', 'Bir bardak suyu yavaş içmek, durmak için küçük bir aralıktır.'],
  ['Akşam ışığı', 'Akşam ışığı değişince tempon da değişebilir. Bunu erken yorulmak diye okumana gerek yok.'],
  ['Kısa not', 'Aklındakini bir cümleyle yazıp bırakabilirsin. Uzun bir günlük tutmak şart değil.'],
  ['Yastığı düzeltmek', 'Yastığını kendine göre düzeltmek, küçük bir konfor olabilir.'],
  ['Ayakkabıyı çıkarmak', 'Ayakkabıyı çıkarıp bir dakika oturmak da günün kapanışı olabilir.'],
  ['Gülümseten bir şey', 'Seni hafifçe gülümseten bir şeyi hatırlamak, günü biraz yumuşatabilir.'],
  ['Beklemeyi seçmek', 'Her şeye hemen cevap vermek zorunda değilsin. Biraz beklemek de bir seçimdir.'],
  ['Sade bir tabak', 'Sade bir öğün de özen olabilir. Sofrayı büyütmek zorunda değilsin.'],
  ['Ellerini ısıtmak', 'Ellerini ılık suda tutmak, bedenine küçük bir merhaba olabilir.'],
  ['Perdeyi aralamak', 'Sabah perdesini aralamak, güne sert bir başlangıç olmadan girebilir.'],
  ['Bir teşekkür', 'Bugün kendine küçük bir şey için teşekkür edebilirsin. Büyük bir başarı aramana gerek yok.'],
  ['Yavaş kapı', 'Kapıdan çıkarken acele etmeyebilirsin. Bir nefes, adımın önünde durabilir.'],
  ['Kısa mesaj', 'Uzun bir konuşma yerine kısa ve nazik bir mesaj da yeter.'],
  ['Masanın kenarı', 'Masanın kenarına bir bardak su koymak, gün içinde hatırlaman için küçük bir işaret olabilir.'],
  ['Günün ortası', 'Günün ortasında durmak, geride kalmak değildir. Tempo yeniden seçilebilir.'],
  ['Rahat kıyafet', 'Sana dar gelen bir kıyafeti değiştirebilirsin. Rahat etmek bir lüks değildir.'],
  ['Kısa bir gülüş', 'Birinin yüzünü kısa bir gülüşle karşılamak, günü biraz hafifletebilir.'],
  ['Penceredeki gün', 'Hava nasıl olursa olsun, günü tek bir cümleyle adlandırmak zorunda değilsin.'],
  ['Yavaş haber', 'Haberleri bir süre ertelemek de mümkün. Her şeyi aynı anda taşımak zorunda değilsin.'],
  ['Bir çiçek', 'Bir yaprağa ya da çiçeğe bakmak, gözlerini dinlendirebilir.'],
  ['Sakin mutfak', 'Mutfakta acele etmeden bir şey hazırlamak da özen sayılır.'],
  ['Bugünün rengi', 'Bugünün rengi dünden farklı olabilir. Bunu bir bozulma diye okumana gerek yok.'],
  ['Kısa veda', 'Günü kapatırken her şeyi tamamlamak zorunda değilsin. Kısa bir veda yeter.'],
  ['Yumuşak battaniye', 'Üzerine ince bir örtü almak, serinliği nazikçe kesebilir.'],
  ['Bir nefes daha', 'Nefesini saymak zorunda değilsin. Bir kez yavaş almak da yeter.'],
  ['Sessiz koridor', 'Koridorda yavaş yürümek, eve sert bir giriş yapmak zorunda olmadığını hatırlatabilir.'],
  ['Küçük hazırlık', 'Yarın için tek bir şeyi hazırlamak yeter. Bütün günü bugünden bitirmek zorunda değilsin.'],
  ['Ilık su', 'Ilık suyla yüzünü yıkamak, günün tozunu nazikçe bırakmak olabilir.'],
  ['Bir satır', 'Bugün hissettiğini tek satırda bırakabilirsin. Açıklamak zorunda değilsin.'],
  ['Kapı eşiği', 'Eşikte bir saniye durmak, içeri ve dışarı arasında küçük bir sınır çizebilir.'],
  ['Yavaş kaşık', 'Çorbanı ya da yoğurdunu yavaş yemek, öğünü aceleden çıkarabilir.'],
  ['Kısa teşekkür', 'Birine kısa bir teşekkür etmek, günün sertliğini azaltabilir.'],
  ['Pencere pervazı', 'Pencere pervazına bırakılmış bir bardak, durmak için küçük bir yer olabilir.'],
  ['Bugünlük bu kadar', 'Bugünlük bu kadar demek de mümkün. Listeyi yarına bırakabilirsin.'],
  ['Nazik ışık', 'Gözüne sert gelen ışığı azaltmak, akşamı daha kolay kılabilir.'],
  ['Bir fincan', 'Fincanı iki elle tutmak, bir dakika başka hiçbir şey yapmamak için yeter.'],
  ['Sade selam', 'Kendine sade bir selam verebilirsin. Uzun bir konuşmaya gerek yok.'],
  ['Yavaş merdiven', 'Merdiveni acele etmeden inmek de bir seçimdir. Her adımın hızlı olması gerekmez.'],
  ['Kısa mola', 'İki iş arasında bir dakika boş bırakmak, günü sıkışık hissettirmek zorunda değildir.'],
  ['Akşam sofrası', 'Sofrada acele etmeden oturmak, akşamı biraz genişletebilir.'],
  ['Bir gülümseme', 'Aynada kendine kısa bir gülümseme, günü sert başlatmak zorunda olmadığını hatırlatabilir.'],
  ['Yarın da var', 'Bitmeyen işler yarın da durur. Bu gece hepsini kapatmak zorunda değilsin.'],
] as const;

const motivation = [
  ['Yavaş da ilerlemek', 'Tempo düştüğünde geride kalmış sayılmazsın. Bugün yapabildiğin kadarını yapmak yeter.'],
  ['Küçük adım', 'Büyük bir plan yerine tek bir küçük adım seçebilirsin. O adım da ilerlemeye dahildir.'],
  ['Yeniden başlamak', 'Ara verdiysen kaldığın yerden devam edebilirsin. Baştan kusursuz olman gerekmez.'],
  ['Bugünkü cesaret', 'Cesaret her zaman büyük görünmek zorunda değil. Nazikçe devam etmek de cesarettir.'],
  ['Eksik gün', 'Eksik hissettiren bir gün, emeğini silmez. Yarın başka bir ritim getirebilir.'],
  ['Kıyas yok', 'Başka birinin günü senin ölçün olmak zorunda değil. Kendi tempon geçerli.'],
  ['Bir iş bitti', 'Bugün bitirdiğin tek bir işi de görebilirsin. Görünmeyenleri saymamak zorunda değilsin.'],
  ['Dayanmak değil', 'Her anı dişini sıkarak taşımak zorunda değilsin. Ara vermek de güçtür.'],
  ['Sakin karar', 'Bugün büyük bir karar vermek zorunda değilsin. Küçük ve sakin bir seçim yeter.'],
  ['Geri dönmek', 'Ertelediğin bir şeye yumuşakça dönebilirsin. Geç kaldım diye bırakmak zorunda değilsin.'],
  ['İçinden gelen', 'Bugün içinden geleni yapmak, listedekini zorlamak zorunda değildir.'],
  ['Yarım yeter', 'Bir işi yarım bırakmak, onu değersiz yapmaz. Devamı için yer kalır.'],
  ['Sessiz ilerleme', 'İlerleme her zaman görünür olmak zorunda değil. Sessiz bir gün de sayılır.'],
  ['Kendi ölçün', 'Dünkü halin bugünkü hedefin olmak zorunda değil. Ölçüyü bugüne göre seçebilirsin.'],
  ['Nazik ısrar', 'Israr etmek, kendine sert davranmak değildir. Nazikçe sürdürmek de mümkündür.'],
  ['Bir deneme', 'Mükemmel olmasa da bir kez denemek, hiç denememiş olmaktan farklıdır.'],
  ['Toparlanmak', 'Dağınık bir sabah, günün tamamını belirlemez. Ortadan da toparlanabilirsin.'],
  ['Küçük gurur', 'Bugün başardığın küçük bir şeyi küçümsemeden durabilirsin.'],
  ['Yeni cümle', 'Kendine bugün yeni ve daha yumuşak bir cümle seçebilirsin.'],
  ['Devam etmek', 'Hevesin azaldığı yerde de kısa bir devam mümkündür. Uzun bir maraton şart değil.'],
  ['Ertelenen iş', 'Ertelenen iş suç değildir. Bugün ona küçük bir yer ayırabilir ya da bırakabilirsin.'],
  ['Sakin omuz', 'Yükün bir kısmını bugün yere bırakabilirsin. Hepsini aynı anda taşımak zorunda değilsin.'],
  ['Bir satırlık hedef', 'Hedefin bir satırı geçmeyebilir. O satır da yön gösterir.'],
  ['Tekrar denemek', 'Aynı şeyi yeniden denemek geri gitmek değildir. Alışmak zaman alabilir.'],
  ['Görünmeyen emek', 'Kimse görmese de gösterdiğin özen durur. Onu küçültmek zorunda değilsin.'],
  ['Yumuşak hedef', 'Hedefi küçültmek vazgeçmek değildir. Bugüne sığanı seçebilirsin.'],
  ['Sabah yarım', 'Sabah yarım kaldıysa öğleden sonra yeni bir başlangıç olabilir.'],
  ['Kendi sıran', 'Herkesle aynı sırada olmak zorunda değilsin. Senin sıran da geçerli.'],
  ['Bir tamam', 'Bugün bir şeyi tamamladıysan, onu günün tek işi olarak da bırakabilirsin.'],
  ['Nazik ayna', 'Aynada aradığın şey kusur olmak zorunda değil. Bugün yorgun görünmek de insanidir.'],
  ['Kısa cesaret', 'Zor gelen bir işe beş dakika bakmak da cesaret sayılır. Bitirmek şart değil.'],
  ['Yeniden seçmek', 'Sabah seçtiğin planı öğlen değiştirebilirsin. Plan sana hizmet eder.'],
  ['Sakin liste', 'Listedeki her madde eşit ağırlıkta olmak zorunda değil. Birini öne alabilirsin.'],
  ['İç ses', 'İçinden gelen yavaşla sesini bugün duyabilirsin. Onu tembellik diye adlandırmak zorunda değilsin.'],
  ['Bir adım geri', 'Bir adım geri çekilmek, yolu kaybetmek değildir. Bakışını genişletebilir.'],
  ['Bugün de sayılır', 'Sıradan görünen bir gün de gebeliğinin bir günüdür. Onu küçültmene gerek yok.'],
  ['Yumuşak inat', 'Bırakmak istediğin bir alışkanlığa bugün sert değil, yumuşak bakabilirsin.'],
  ['Küçük evet', 'Kendine küçük bir evet demek, büyük bir söz vermek değildir.'],
  ['Tempo seçimi', 'Hızlanmak tek seçenek değildir. Bugünün temposunu sen seçebilirsin.'],
  ['Eski heves', 'Eski hevesin bugün yoksa, yerine küçük bir merak koyabilirsin.'],
  ['Bir kişiye', 'Bir kişiye nazik davranmak, günü biraz düzene sokabilir. O kişi sen de olabilirsin.'],
  ['Sakin bitiş', 'Günü büyük bir kapanışla bitirmek zorunda değilsin. Sakin bir bitiş de tamamdır.'],
  ['Yarım kalem', 'Yarım bıraktığın bir not, yarın devam edebilir. Sayfayı yırtmana gerek yok.'],
  ['Kendi alkışın', 'Kimse fark etmese de bugün durduğun yeri sen görebilirsin.'],
  ['Yeniden nefes', 'Zor bir andan sonra yeniden nefes almak, devam etmenin bir yoludur.'],
  ['Çekmece düzeni', 'Bir çekmeceyi düzeltmek, kontrolün sende olduğunu hatırlatabilir.'],
  ['Bugünkü pay', 'Her gün aynı payı vermek zorunda değilsin. Bugünkü payın da yeter.'],
  ['Sade hedef', 'Hedefi sadeleştirmek, onu önemsiz yapmak değildir.'],
  ['Kısa bir tebessüm', 'Zor bir günün içinde kısa bir gülümsemeye yer kalabilir.'],
  ['Kaldığın yer', 'Kaldığın yer kaybolmaz. Oradan devam etmek yeni bir başlangıçtır.'],
  ['Nazik sınır', 'Bugün bir şeye nazikçe hayır demek de ilerlemektir.'],
  ['Sakin gurur', 'Küçük bir işi bitirdiğinde bunu sessizce fark edebilirsin.'],
  ['Yarınki sen', 'Yarınki halin bugünü telafi etmek zorunda değil. Bugün kendi halinde kalabilir.'],
  ['Bir deneme daha', 'Olmayan bir denemeden sonra bir kez daha bakmak, inat değil merak olabilir.'],
  ['İçeriden tempo', 'Dışarıdaki tempo senin tempon olmak zorunda değil.'],
  ['Kısa söz', 'Kendine verdiğin söz bir cümleyi geçmeyebilir. Kısa sözler de tutulur.'],
  ['Günün ortasında', 'Günün ortasında yön değiştirmek dağınıklık değildir. Yeni bir seçimdir.'],
  ['Yumuşak sırt', 'Sırtını bir yere yaslamak, yükü bir anlığına paylaşmak olabilir.'],
  ['Bugün görünen', 'Bugün görünen yorgunluk, emeğinin yok olduğu anlamına gelmez.'],
  ['Bir ışık', 'Günün bir yerinde küçük bir açıklık bırakabilirsin. Her saat dolu olmak zorunda değil.'],
  ['Sakin evet', 'İçinden gelen küçük bir evet, büyük bir planın yerini tutabilir.'],
  ['Kendi sıran var', 'Geç kalmış hissetsen de sıran bitmiş değildir. Bugün de o sıranın içindedir.'],
  ['Nazik devam', 'Devam etmek, hızlanmak değildir. Nazikçe sürmek de bir yoldur.'],
] as const;

const rest = [
  ['Kısa bir ara', 'Gözlerini bir dakika kapatmak da dinlenmektir. Bunu ertelemene gerek yok.'],
  ['Ayaklarını uzatmak', 'Ayaklarını kısa süre uzatmak, bedenine dur izni vermek olabilir.'],
  ['Sessiz oda', 'Odayı bir süre sessiz bırakmak, zihninin de yavaşlamasına yer açabilir.'],
  ['Yastığa dönmek', 'Öğleden sonra kısa bir uzanış, günü bölmek değil toparlamak olabilir.'],
  ['Ekranı kapatmak', 'Ekranı bir süre kapatmak, gözlerine küçük bir izin sayılır.'],
  ['Loş akşam', 'Akşam ışığını azaltmak, uykuya giden yolu biraz yumuşatabilir.'],
  ['Yavaş duş', 'Ilık bir duşu acele etmeden almak, günün gürültüsünü bırakmanın bir yolu olabilir.'],
  ['Battaniyenin altı', 'İnce bir örtünün altında bir dakika durmak da moladır.'],
  ['Nefesi uzatmak', 'Nefesini saymana gerek yok. Bir kez daha yavaş vermek yeter.'],
  ['Kulaklığı çıkarmak', 'Sesleri bir süre kapatmak, başını dinlendirebilir.'],
  ['Karanlık dakika', 'Perdeyi kısa süre kapatıp karanlıkta oturmak, gözlerini yumuşatabilir.'],
  ['Sırtını dayamak', 'Sırtını destekleyen bir yere yaslanmak, oturuşu daha kolay kılabilir.'],
  ['Eller kucağında', 'Ellerini bir dakika kucağına bırakmak, bir sonraki işe hemen geçmemek olabilir.'],
  ['Çayı bitirmek', 'Çayı ayakta değil, oturarak bitirmek küçük bir mola sayılır.'],
  ['Erken ara', 'Yorulmayı beklemeden ara verebilirsin. Mola, tükenince hak edilen bir şey değildir.'],
  ['Sessiz müzik', 'Alçak sesli bir müzik, odayı sert bir sessizlik olmadan sakinleştirebilir.'],
  ['Yastık arası', 'Dizlerinin arasına bir yastık almak, yan yatışı rahatlatabilir.'],
  ['Gözleri dinlendirmek', 'Uzağa bakmak, ekrana bakmaktan farklı bir dinlenmedir.'],
  ['Akşam sınırı', 'Akşam bir saatten sonra yeni iş açmamayı seçebilirsin.'],
  ['Yavaş soyunmak', 'Günün kıyafetini acele etmeden değiştirmek, eve dönüşü yumuşatabilir.'],
  ['Kısa uzanış', 'On dakika uzanmak, bütün öğleden sonrayı iptal etmek değildir.'],
  ['Serin oda', 'Odayı biraz serin tutmak, uykuya geçişi kolaylaştırabilir.'],
  ['Ağırlığı bırakmak', 'Çantanı kapının yanına bırakmak, yükü içeri taşımamak olabilir.'],
  ['Sakin nefes', 'Omuzların inerken nefesin de yavaşlayabilir. Bunu zorlamana gerek yok.'],
  ['Kitabı kapatmak', 'Sayfayı yarıda kapatıp bırakmak da dinlenmektir.'],
  ['Penceresiz dakika', 'Bir dakika hiçbir yere bakmadan oturabilirsin.'],
  ['Yavaş çay', 'Çayın demlenmesini beklemek, aceleye küçük bir ara koyabilir.'],
  ['Ayak tabanı', 'Ayak tabanını yere yaslamak, otururken bedenini hatırlamanın bir yolu olabilir.'],
  ['Erken ışık', 'Sabah ışığını bir anda açmak yerine perdeyi yavaş aralayabilirsin.'],
  ['Sessiz kahvaltı', 'Kahvaltıyı konuşmadan yemek, güne daha sakin girmek olabilir.'],
  ['Yastık yüksekliği', 'Yastık yüksekliğini kendine göre değiştirmek, boynunu zorlamamak için küçük bir ayar olabilir.'],
  ['Kısa karanlık', 'Öğle arasında gözlerini kapatmak, uyumak zorunda olduğun anlamına gelmez.'],
  ['Telefon başka odada', 'Telefonu başka bir odada bırakmak, molayı gerçekten mola yapabilir.'],
  ['Yavaş akşam', 'Akşam yemeğinden sonra hemen bir işe geçmeyebilirsin.'],
  ['Sırt arası', 'Sırtının arkasına ince bir destek koymak, sandalyeyi daha katlanılır kılabilir.'],
  ['Bir şarkılık', 'Tek bir sakin şarkı, uzun bir dinlenme listesinin yerini tutabilir.'],
  ['Elleri bırakmak', 'Bir şey tutmayan eller, bir dakika işsiz kalabilir. Bu bir kayıp değildir.'],
  ['Kapalı perde', 'Öğleden sonra perdeyi hafif kapatmak, odayı dinlenmeye daha yakın kılabilir.'],
  ['Yavaş su', 'Suyu acele yutmadan içmek de küçük bir yavaşlamadır.'],
  ['Kanepe köşesi', 'Kanepe köşesinde ayaklarını toplamak, kısa bir sığınma olabilir.'],
  ['Sesini kısmak', 'Evin sesini biraz kısmak, sinir sistemine küçük bir iyilik olabilir.'],
  ['Erken yatış', 'Her zamankinden biraz erken uzanmak, yarını çalmak değildir.'],
  ['Göz bandı yok', 'Karanlık bir oda için özel bir şey gerekmez. Işığı azaltmak yeter.'],
  ['Nefes ve omuz', 'Omzun indiğini fark etmek, nefesin açıldığı yer olabilir.'],
  ['Kısa banyo', 'Kısa ve ılık bir banyo, günü yıkayıp bırakmanın sade bir yolu olabilir.'],
  ['Yastığa söz', 'Yastığa döndüğünde günün listesini orada bırakabilirsin.'],
  ['Sakin mutfak ışığı', 'Mutfakta tek bir ışığı açık bırakmak, akşamı daha yumuşak kılabilir.'],
  ['Ayakları yukarı', 'Ayaklarını kısa süre bir mindere koymak, onları taşımaya ara vermek olabilir.'],
  ['Bir dakika duvar', 'Sırtını duvara verip bir dakika durmak, sandalyeye geçmeden de mola olabilir.'],
  ['Kulaksız yürüyüş', 'Kısa bir yürüyüşte kulaklığı çıkarmak, sesleri azaltmanın bir yolu olabilir.'],
  ['Yavaş kapanış', 'Işıkları sırayla kapatmak, günü bir anda kesmek zorunda olmadığını hatırlatabilir.'],
  ['Çayı yudumlamak', 'Çayı yudumlayarak içmek, molayı uzatmadan da yavaşlatabilir.'],
  ['Gözleri ovuşturmamak', 'Gözlerin yorulduysa ovuşturmak yerine kısa süre kapatmak daha nazik olabilir.'],
  ['Sessiz on dakika', 'On dakikayı boş bırakmak, verimsiz bir aralık değildir.'],
  ['Yorganın kıyısı', 'Yorganın kıyısına geçmek, günü resmen kapatmanın küçük bir işareti olabilir.'],
  ['Alçak lamba', 'Tavan ışığı yerine alçak bir lamba, akşamı daha dinlendirici kılabilir.'],
  ['Bir esneme', 'Nazik bir esneme, bedeni zorlayan bir egzersiz olmak zorunda değildir.'],
  ['Kapıyı aralık bırakmak', 'Odanın kapısını aralık bırakmak, hem sessizlik hem açıklık bırakabilir.'],
  ['Yavaş pilav', 'Sıcak bir kaseyi acele etmeden yemek, akşamı sakinleştirebilir.'],
  ['Başını dayamak', 'Başını koltuğun kenarına dayamak, bir dakika hiçbir şeyi taşımamak olabilir.'],
  ['Erken perde', 'Akşam perdesini biraz erken kapatmak, dışarının temposunu içeride bırakabilir.'],
  ['Susmak da olur', 'Bir süre hiçbir şeyi anlatmamak da dinlenmektir.'],
] as const;

const general = [
  ['Bugünün ritmi', 'Bedenin bugün dünden farklı hissedebilir. Bunu bir yarış gibi okumadan kendi temponu seçebilirsin.'],
  ['Aynı gün değil', 'Her gün aynı hissetmek zorunda değilsin. Değişen bir gün de olağandır.'],
  ['Küçük yer', 'Bugün kendine küçük bir yer ayırmak, bütün programı değiştirmek değildir.'],
  ['Sade haber', 'Bugün hakkında tek bir sade cümle yeter. Uzun bir açıklama şart değil.'],
  ['Ev içi tempo', 'Evin temposu senin temponla aynı olmak zorunda değil. İkisinin arasını seçebilirsin.'],
  ['Bir tercih', 'Bugün iki şeyden birini seçmek, diğerini reddetmek değildir.'],
  ['Yarın durur', 'Yarına kalan işler yerinde durur. Bu gece onların hepsine yer açmak zorunda değilsin.'],
  ['Günün adı', 'Bugünü verimli ya da verimsiz diye adlandırmak zorunda değilsin.'],
  ['Kapıdan içerisi', 'İçeri girdiğinde dışarının hızını kapıda bırakabilirsin.'],
  ['Bir pencere', 'Günün içinde boş bir pencere bırakmak, planı bozmak değildir.'],
  ['Sakin masa', 'Masanı tamamen boşaltmak zorunda değilsin. Bir köşesi sakin olsa da olur.'],
  ['Bugünkü beden', 'Bedenin bugün daha ağır ya da daha hafif hissedebilir. Bunu hemen bir anlama bağlamak zorunda değilsin.'],
  ['Kısa yol', 'Her işin uzun yolu olmak zorunda değil. Kısa ve yeterli olanı seçebilirsin.'],
  ['Bir kişiye yer', 'Bugün bir kişiye ayırdığın kısa zaman da bağ kurmaktır.'],
  ['Akşam notu', 'Akşam tek bir not bırakıp günü kapatabilirsin.'],
  ['Evin sesi', 'Evin sesi bugün fazla geliyorsa, bir odayı kısa süre daha sakin tutabilirsin.'],
  ['Liste dışı', 'Listede olmayan bir şey de günün parçası olabilir. Her şeyi maddeye dökmek zorunda değilsin.'],
  ['Yumuşak sınır', 'Bugün bir ricaya yumuşak bir sınır koyabilirsin.'],
  ['Aynı tempoda değil', 'Sabahın temposu akşama taşınmak zorunda değil.'],
  ['Bir kap su', 'Bir kap suyu görünür bir yere koymak, günün sade bir hatırlatması olabilir.'],
  ['Günün ortası boş', 'Öğleni dolu bırakmamak da bir düzen olabilir.'],
  ['Sade karşılama', 'Güne uzun bir planla değil, sade bir karşılama ile başlayabilirsin.'],
  ['Küçük değişiklik', 'Bir şeyi biraz değiştirmek, her şeyi yeniden kurmak değildir.'],
  ['Bugün burada', 'Bugün burada olman, görünür bir iş bitirmesen de günün içindesin demektir.'],
  ['Kapalı sekme', 'Açık işlerden birini kapatmak, zihinde yer açabilir.'],
  ['Yavaş cevap', 'Her mesaja aynı hızda dönmek zorunda değilsin.'],
  ['Bir köşe', 'Evin bir köşesini bugünkü yerin ilan edebilirsin. Orası kısa bir durak olabilir.'],
  ['Günün son ışığı', 'Son ışıkta yeni bir iş açmamayı seçebilirsin.'],
  ['Sade sofra', 'Sofrada bir şey eksikse gün eksik sayılmaz.'],
  ['Kısa dışarı', 'Dışarıya kısa çıkmak, uzun bir plan gerektirmez.'],
  ['Bugünün havası', 'Hava değişince ruh halin de değişebilir. Bunu hemen düzeltmeye çalışman gerekmez.'],
  ['Bir eşya', 'Seni rahatlatan bir eşyayı yakına almak, günü biraz tanıdık kılabilir.'],
  ['Yarım sohbet', 'Sohbeti yarıda nazikçe bırakmak da mümkün.'],
  ['Sabah yarısı', 'Sabahın yarısı da gün sayılır. Kalanını aynı hızda tamamlamak zorunda değilsin.'],
  ['Kendi odan', 'Kısa süre kendi odanda kalmak, uzaklaşmak değil dinlenmek olabilir.'],
  ['Bir çizgi', 'Bugün ile yarın arasına ince bir çizgi çekebilirsin. Gece o çizginin bu tarafında kalabilir.'],
  ['Sade selamlaşma', 'Uzun bir hal hatır yerine sade bir selam da yeter.'],
  ['Günün rengi değişir', 'Öğleden sonra renk değişebilir. Sabahki hissin akşam da sürmek zorunda değil.'],
  ['Bir pencere açık', 'Bir pencere açık kalsın. Günün havası içeri küçük bir yol bulsun.'],
  ['Listeyi katlamak', 'Listeyi katlayıp bırakmak, onu yok saymak değildir.'],
  ['Bugünlük misafir', 'Yorgunluk bugün misafir olabilir. Onu hemen kapı dışarı etmek zorunda değilsin.'],
  ['Kısa yolculuk', 'Bir odadan diğerine yavaş geçmek de küçük bir yolculuktur.'],
  ['Akşam ekmeği', 'Akşam sade bir ekmek de sofrayı kurar. Ziyafet olmak zorunda değil.'],
  ['Bir mum yok', 'Akşamı yumuşatmak için özel bir şey gerekmez. Işığı azaltmak yeter.'],
  ['Günün payı', 'Bugün herkese aynı payı vermek zorunda değilsin. Sana kalan pay da durur.'],
  ['Sakin eşik', 'Eşikte ayakkabını çıkarırken günün bir kısmını da dışarıda bırakabilirsin.'],
  ['Bir satırlık gün', 'Günü bir satırda özetleyebilirsin. Daha uzunu şart değil.'],
  ['Yarınki liste', 'Yarının listesini bu gece kapatmak zorunda değilsin.'],
  ['Küçük mutfak', 'Küçük bir mutfak işi, bütün evi düzene sokmak zorunda değildir.'],
  ['Bugün duran', 'Bugün yerinde duran şeyler de bir düzendir. Her şeyin hareket etmesi gerekmez.'],
  ['Nazik kapanış', 'Günü sert bir hükümle değil, nazik bir kapanışla bırakabilirsin.'],
  ['Bir bardak daha', 'Bir bardak su daha, günün sade bir devamı olabilir.'],
  ['Penceredeki akşam', 'Akşam penceresine bakmak, günü bitirmenin sessiz bir yolu olabilir.'],
  ['Sade niyet', 'Yarın için sade bir niyet yeter. Uzun bir kararname gerekmez.'],
  ['Bugünün boşluğu', 'Boş görünen bir saat, kayıp bir saat olmak zorunda değil.'],
  ['Kısa ev işi', 'Tek bir ev işi seçip diğerlerini bırakmak da bir plandır.'],
  ['Yavaş selam', 'Gün biterken kendine yavaş bir selam verebilirsin.'],
  ['Bir ışık kalsın', 'Gece bir ışık kalsın. Her şeyi aynı anda karartmak zorunda değilsin.'],
  ['Günün kenarı', 'Günün kenarında duran küçük şeyler de bugüne dahildir.'],
  ['Sakin yarın', 'Yarını sakin bir cümleyle karşılayabilirsin. Bu gece onu çözmek zorunda değilsin.'],
  ['Bugün de bitti', 'Bugün de bitti. Eksik kalanlar, yarının kapısını kapatmaz.'],
  ['Nazik eşik', 'Yarınki eşiğe bugünden yük bırakmadan bakabilirsin.'],
] as const;

const banks = { message, motivation, rest, general } as const;

export function dailyLibrary(): DailyLibraryNote[] {
  const notes: DailyLibraryNote[] = [];
  for (const category of DAILY_LIBRARY_CATEGORIES) {
    banks[category].forEach((pair, index) => {
      const sequence = notes.length;
      const week = index % 42;
      notes.push({
        contentId: libraryId('8000', sequence + 1),
        slotId: libraryId('8001', sequence + 1),
        category,
        title: pair[0],
        summary: firstSentence(pair[1]),
        body: pair[1],
        publishDate: libraryDate(sequence),
        weekStart: week,
        weekEnd: week,
        priority: 1,
      });
    });
  }
  return notes;
}

export function dailyLibrarySql(notes = dailyLibrary()): string {
  const content = notes.map((note) => `(
    '${note.contentId}',
    '${sqlText(note.title)}',
    '${sqlText(note.body)}',
    'daily',
    'published',
    1,
    '${sqlText(note.summary)}',
    TIMESTAMP '2026-01-01T00:00:00Z',
    TIMESTAMP '2026-01-01T00:00:00Z'
  )`).join(',\n');
  const slots = notes.map((note) => `(
    '${note.slotId}',
    '${note.contentId}',
    DATE '${note.publishDate}',
    '${note.category}',
    ${note.weekStart},
    ${note.weekEnd},
    ${note.priority}
  )`).join(',\n');
  return `INSERT INTO "Content" ("id", "title", "body", "type", "status", "version", "summary", "publishedAt", "updatedAt")
VALUES
${content}
ON CONFLICT ("id") DO NOTHING;

INSERT INTO "DailyContent" ("id", "contentId", "publishDate", "category", "weekStart", "weekEnd", "priority")
VALUES
${slots}
ON CONFLICT ("id") DO NOTHING;
`;
}

function libraryId(group: '8000' | '8001', sequence: number): string {
  return `66666666-0000-4000-${group}-${sequence.toString(16).padStart(12, '0')}`;
}

function libraryDate(sequence: number): string {
  const date = new Date(Date.UTC(2025, 0, 1) + sequence * 86_400_000);
  return date.toISOString().slice(0, 10);
}

function firstSentence(body: string): string {
  const cut = body.split('. ')[0] ?? body;
  return cut.endsWith('.') ? cut : `${cut}.`;
}

function sqlText(value: string): string {
  return value.replaceAll("'", "''");
}
