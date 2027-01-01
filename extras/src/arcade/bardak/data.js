/* One More Glass: everything that can be had, met and read. Every pair is [English, Turkish]. Nothing here draws or counts. */
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e,pick=p=>TR?p[1]:p[0];

/* the helpers: cost of the first, glasses a second, name, name for many, a line, and the four betterments (at 1, 10, 25, 50 of them, each doubles) */
const HELP=[
 {id:'spoon',cost:12,rate:.15,n:['Stirring spoon','Karıştıran kaşık'],m:['Spoons','Kaşıklar'],d:['Stirs by itself. Nobody asked it to.','Kendi kendine karıştırır. Kimse rica etmedi.'],
  up:[['Longer handle','Uzun sap'],['Two at a time','Çifte kaşık'],['Silver plating','Gümüş kaplama'],['The jazz wrist','Caz bileği']]},
 {id:'pot',cost:130,rate:1.2,n:["Aunt's teapot",'Teyzenin demliği'],m:['Teapots','Demlikler'],d:['Has not been empty since 1974.',"1974'ten beri hiç boşalmadı."],
  up:[['A lid that stays on','Düşmeyen kapak'],['One more pot on top','Üstüne bir demlik daha'],['Descaled at last','Nihayet kireci çözüldü'],["The neighbour's recipe",'Komşunun tarifi']]},
 {id:'garden',cost:1500,rate:9,n:['Tea garden','Çay bahçesi'],m:['Tea gardens','Çay bahçeleri'],d:['Chairs, a plane tree and plenty of time.','Sandalye, çınar ağacı ve bol vakit.'],
  up:[['Tablecloth clips','Örtü mandalı'],['A string of lamps','Bir dizi ampul'],['Swans on the pond','Havuza kuğu'],['A waiter with six arms','Altı kollu garson']]},
 {id:'ferry',cost:18e3,rate:65,n:['Ferry buffet','Vapur büfesi'],m:['Ferries','Vapurlar'],d:['Twenty minutes across, three glasses each.','Karşıya yirmi dakika, adam başı üç bardak.'],
  up:[['Window seats','Cam kenarı'],['Simit on the side','Yanına simit'],['Loyalty card for gulls','Martılara sadakat kartı'],['Three more decks','Üç kat güverte']]},
 {id:'hill',cost:23e4,rate:480,n:['Tea hill','Çay yamacı'],m:['Tea hills','Çay yamaçları'],d:['Steep, in both senses.','Çıkması yokuş, inmesi çay.'],
  up:[['Sharper shears','Keskin makas'],['Cable lift','Teleferik sepeti'],['Morning fog, bottled','Şişelenmiş sabah sisi'],['A steeper slope','Daha dik yamaç']]},
 {id:'train',cost:32e5,rate:3900,n:['Samovar train','Semaver treni'],m:['Trains','Trenler'],d:['Everything with a boiler is a samovar at heart.','Kazanı olan her şey biraz semaverdir.'],
  up:[['Dining car','Yemekli vagon'],['Glasses that do not rattle','Tıngırdamayan bardak'],['Night express','Gece ekspresi'],['Rails through the kitchen','Mutfaktan geçen ray']]},
 {id:'cloud',cost:46e6,rate:33e3,n:['Cloud wringer','Bulut sıkacağı'],m:['Wringers','Sıkacaklar'],d:['Fresh water, straight from the source.','Su taze, tam kaynağından.'],
  up:[['Clothes pegs','Çamaşır mandalı'],['A softer roller','Yumuşak merdane'],['Thunder to bring it to the boil','Kaynatmak için gök gürültüsü'],['A reserved storm','Ayırtılmış fırtına']]},
 {id:'light',cost:7e8,rate:29e4,n:['Samovar lighthouse','Semaver feneri'],m:['Lighthouses','Fenerler'],d:['Ships steer by its steam.','Gemiler dumanına bakıp yön buluyor.'],
  up:[['Glowing coals','Kor ateş'],['A foghorn that whistles','Islık çalan sis düdüğü'],['A second lens','İkinci mercek'],['A keeper who never sleeps','Uyku nedir bilmeyen bekçi']]}];
const GROW=1.14,STEP=[1,10,25,50],PRICE=[9,70,900,16e3];

/* the other betterments: id, group, cost, name, what it does, when it is offered */
const MORE=[
 ['t1','hand',90,['Warm hands','Sıcak eller'],['Your own pouring counts double.','Kendi doldurduğun iki katı sayılır.'],s=>s.taps>=20],
 ['t2','hand',1800,['Tray balance','Tepsi dengesi'],['Your own pouring counts double.','Kendi doldurduğun iki katı sayılır.'],s=>s.taps>=120],
 ['t3','hand',4e4,["Host's honour",'Ev sahibi gururu'],['Each pour also brings 1% of what you make in a second.','Her dolduruş, saniyede ürettiğinin %1’ini de getirir.'],s=>s.taps>=300],
 ['t4','hand',9e5,['Two trays','İki tepsi'],['Your own pouring counts double.','Kendi doldurduğun iki katı sayılır.'],s=>s.taps>=700],
 ['t5','hand',25e6,['"No, please, sit"','"Yok yok, sen otur"'],['Each pour brings 2% more of a second.','Her dolduruş, saniyenin %2’sini daha getirir.'],s=>s.taps>=1200],
 ['t6','hand',2e9,['The heaped glass','Tepeleme bardak'],['Each pour brings 3% more of a second.','Her dolduruş, saniyenin %3’ünü daha getirir.'],s=>s.taps>=2000],
 ['b1','brew',700,['Oak coals','Meşe kömürü'],['The glass cools more slowly.','Bardak daha yavaş soğur.'],s=>s.all>400],
 ['b2','brew',7e4,['A wider belly','Daha geniş göbek'],['The perfect red is easier to hold.','Tavşan kanını tutturmak kolaylaşır.'],s=>s.all>4e4],
 ['b3','brew',6e6,['The inherited samovar','Miras semaver'],['Perfect red can grow to ×4.','Tavşan kanı ×4’e kadar büyür.'],s=>s.all>3e6],
 ['g1','guest',6e3,['A bell on the door','Kapıya çan'],['Guests come more often.','Misafir daha sık gelir.'],s=>s.g>=1],
 ['g2','guest',45e4,['One more stool','Bir tabure daha'],['Guests wait twice as long.','Misafir iki kat uzun bekler.'],s=>s.g>=4],
 ['g3','guest',4e7,['The good doormat','Hoş geldin paspası'],['What a guest brings lasts half as long again.','Misafirin getirdiği yarı yarıya uzun sürer.'],s=>s.g>=9],
 ['a1','away',12e3,['Thermos','Termos'],['The tea house works for 16 hours without you (8 before).','Çayevi sensiz 16 saat çalışır (önce 8’di).'],s=>s.all>5e3],
 ['a2','away',15e5,['A cousin for the night shift','Gececi kuzen'],['Without you it works at 75% (50% before).','Sen yokken %75 hızla çalışır (önce %50’ydi).'],s=>s.all>6e5],
 ['a3','away',3e8,['The key under the mat','Paspasın altındaki anahtar'],['Without you: 48 hours, at full speed.','Sen yokken 48 saat, tam hızla.'],s=>s.all>1e8],
 ['l1','link',3e4,['A spoon for every saucer','Her tabağa bir kaşık'],['Each tea garden makes the spoons 6% better.','Her çay bahçesi kaşıkları %6 iyileştirir.'],s=>s.h[2]>=5&&s.h[0]>=10],
 ['l2','link',5e6,['The harbour contract','Liman anlaşması'],['Each tea hill makes the ferries 4% better.','Her çay yamacı vapurları %4 iyileştirir.'],s=>s.h[4]>=5&&s.h[3]>=10],
 ['l3','link',8e7,['A station on the slope','Yamaçta istasyon'],['Each train makes the tea hills 4% better.','Her tren çay yamaçlarını %4 iyileştirir.'],s=>s.h[5]>=5&&s.h[4]>=10],
 ['l4','link',3e10,['The steam exchange','Buhar takası'],['Each lighthouse makes the trains 4% better.','Her fener trenleri %4 iyileştirir.'],s=>s.h[7]>=5&&s.h[5]>=10]];

/* who looks in: name, coat, and three visits' worth of words */
const GUEST=[
 {id:'post',n:['Nevin, with the post','Postacı Nevin'],say:[['"A letter for the hill. It only says: well done."','"Yamaca mektup var. İçinde yalnız eline sağlık yazıyor."'],['"Somebody has posted you a teaspoon. No sender."','"Biri sana çay kaşığı yollamış. Gönderen yok."'],['"Another spoon. So now you own a pair, and a mystery."','"Bir kaşık daha. Artık bir çiftin ve bir sırrın var."']]},
 {id:'cap',n:['Captain Rıza','Kaptan Rıza'],say:[['"I only came ashore for one glass."','"Karaya tek bardak için çıktım."'],['"I said that eleven glasses ago."','"O dediğim on bir bardak önceydi."'],['"The ferry has left. It does that."','"Vapur kalkmış. Hep yapar."']]},
 {id:'teach',n:['Suna, the teacher','Suna Öğretmen'],say:[['"Sit up straight. You too, teapot."','"Dik otur. Sen de, demlik."'],['"Nine out of ten. This tea could try harder."','"On üzerinden dokuz. Bu çay isterse daha iyisini yapar."'],['"Ten. Do not tell the others."','"On verdim. Ötekilere söyleme."']]},
 {id:'cat',n:['Poyraz, the cat','Kedi Poyraz'],say:[['Looks at the glass, then at you, then at the glass.','Bardağa bakıyor, sana bakıyor, yine bardağa bakıyor.'],['Has paid with a button.','Hesabı bir düğmeyle ödedi.'],['Has brought a friend. It is the same cat.','Arkadaşını getirmiş. Aynı kedi.']]},
 {id:'star',n:['Halim, who counts stars','Yıldız sayan Halim'],say:[['"Saturn has a saucer. You knew that."','"Satürn’ün çay tabağı var. Biliyordun."'],['"I was counting the stars. I lost my place at the sugar."','"Yıldızları sayıyordum. Şekerde şaşırdım."'],['"There is steam on the Moon. Try to look surprised."','"Ay’da buhar var. Biraz şaşırmış gibi yap."']]},
 {id:'lost',n:['Somebody with a suitcase','Bavullu biri'],say:[['"Excuse me, which way is the station?"','"Affedersiniz, istasyon ne tarafta?"'],['"Yes, the station. Right after this glass."','"Evet, istasyon. Şu bardaktan hemen sonra."'],['"I live here now. Which way is the bathroom?"','"Artık burada yaşıyorum. Lavabo ne tarafta?"']]}];
/* what serving a guest may bring */
const GIFT={order:['A big order','Büyük sipariş'],crowd:['Everyone is here','Herkes burada'],hands:['Quick hands','Hızlı eller'],friend:['A friend of the house','Evin dostu']};

/* goals; the ones with a fourth of 1 stay a question mark until they are found */
const AIMS=[
 ['g1',['First round','İlk servis'],['Pour 10 glasses yourself','Kendi elinle 10 bardak doldur'],s=>s.taps>=10],
 ['g2',['Tea hand','Çaycı eli'],['Pour 500 times','500 kez doldur'],s=>s.taps>=500],
 ['g3',['Wrist of iron','Demir bilek'],['Pour 5,000 times','5.000 kez doldur'],s=>s.taps>=5e3],
 ['n1',['A full tray','Dolu tepsi'],['1,000 glasses in all','Toplam 1.000 bardak'],s=>s.all>=1e3],
 ['n2',['The whole street','Bütün sokak'],['100,000 glasses in all','Toplam 100.000 bardak'],s=>s.all>=1e5],
 ['n3',['The whole city','Bütün şehir'],['10 million glasses in all','Toplam 10 milyon bardak'],s=>s.all>=1e7],
 ['n4',['The whole country','Bütün ülke'],['1 billion glasses in all','Toplam 1 milyar bardak'],s=>s.all>=1e9],
 ['n5',['A glass for everybody, twice','Herkese birer bardak, iki kere'],['1 trillion glasses in all','Toplam 1 trilyon bardak'],s=>s.all>=1e12],
 ['r1',['On the boil','Fokur fokur'],['100 a second','Saniyede 100'],s=>s.cps>=100],
 ['r2',['Rolling boil','Taşacak şimdi'],['100,000 a second','Saniyede 100.000'],s=>s.cps>=1e5],
 ['r3',['Nobody is thirsty','Kimse susuz değil'],['100 million a second','Saniyede 100 milyon'],s=>s.cps>=1e8],
 ['h1',['Cutlery drawer','Çatal kaşık çekmecesi'],['50 stirring spoons','50 karıştıran kaşık'],s=>s.h[0]>=50],
 ['h2',['Family reunion','Bütün teyzeler'],['50 teapots','50 demlik'],s=>s.h[1]>=50],
 ['h3',['Shade for everyone','Herkese gölge'],['25 tea gardens','25 çay bahçesi'],s=>s.h[2]>=25],
 ['h4',['A fleet','Filo'],['25 ferries','25 vapur'],s=>s.h[3]>=25],
 ['h5',['Mountain range','Sıradağ'],['25 tea hills','25 çay yamacı'],s=>s.h[4]>=25],
 ['h6',['Timetable','Tarife'],['25 trains','25 tren'],s=>s.h[5]>=25],
 ['h7',['Chance of showers','Yer yer sağanak'],['10 cloud wringers','10 bulut sıkacağı'],s=>s.h[6]>=10],
 ['h8',['The coast is clear','Bütün kıyı aydınlık'],['10 samovar lighthouses','10 semaver feneri'],s=>s.h[7]>=10],
 ['h9',['One of each','Hepsinden birer tane'],['Have every helper','Her yardımcıdan edin'],s=>s.h.every(n=>n>0)],
 ['k1',["Rabbit's blood",'Tavşan kanı'],['Hold the perfect red for 30 seconds','Tavşan kanını 30 saniye tut'],s=>s.best>=30],
 ['k2',['Master of the brew','Dem ustası'],['Hold the perfect red for 2 minutes','Tavşan kanını 2 dakika tut'],s=>s.best>=120],
 ['m1',['Welcome','Hoş geldin'],['Serve a guest','Bir misafire çay ver'],s=>s.g>=1],
 ['m2',['Regulars','Müdavimler'],['Serve 25 guests','25 misafire çay ver'],s=>s.g>=25],
 ['m3',['You know everyone','Herkesi tanıyorsun'],['Serve all six','Altısına da çay ver'],s=>GUEST.every(g=>s.met[g.id])],
 ['x1',['No more, thank you','Ben almayayım'],['Laid the spoon across the glass','Kaşığı bardağın üstüne yatırdın'],s=>s.x.spoon,1],
 ['x2',['Gone cold','Buz gibi olmuş'],['Left the glass alone for five minutes','Bardağı beş dakika unuttun'],s=>s.x.cold,1],
 ['x3',['Nine lives, one saucer','Dokuz can, bir tabak'],['Stroked the sleeping cat ten times','Uyuyan kediyi on kez okşadın'],s=>s.x.cat>=10,1],
 ['x4',['Light sleeper','Uykusu hafif'],['Woke the Moon','Ay’ı uyandırdın'],s=>s.x.moon,1],
 ['x5',['Seven','Yedi'],['Exactly 7 of everything you own','Neyin varsa tam yedi tane'],s=>s.h.filter(n=>n).length>2&&s.h.every(n=>!n||n===7),1]];

/* the paper: [when, line] */
const NEWS=[
 [s=>s.all<60,['A table, a tray, one glass. It is a start.','Bir masa, bir tepsi, bir bardak. Başlangıç işte.']],
 [s=>s.all<400,['Passer-by says: "I will only stay for one."','Yoldan geçen biri: "Bir bardak içip kalkacağım."']],
 [s=>s.all<400,['The street smells of tea. The street is not complaining.','Sokak çay kokuyor. Sokağın şikâyeti yok.']],
 [s=>s.h[0]>0,['Spoon seen stirring an empty glass. "Practice", it says.','Kaşık boş bardağı karıştırırken görüldü. "Alıştırma" dedi.']],
 [s=>s.h[0]>=10,['Spoons form a choir. They know one note.','Kaşıklar koro kurdu. Bildikleri tek bir nota var.']],
 [s=>s.h[1]>0,['Aunt asks whether you have eaten.','Teyze soruyor: yemek yedin mi?']],
 [s=>s.h[1]>=10,['Ten aunts ask whether you have eaten.','On teyze soruyor: yemek yedin mi?']],
 [s=>s.h[2]>0,['Plane tree gives shade to a table it likes.','Çınar, sevdiği masaya gölge veriyor.']],
 [s=>s.h[2]>=10,['Wobbly table steadied with a folded newspaper. This one.','Sallanan masa katlanmış gazeteyle sabitlendi. Bu gazeteyle.']],
 [s=>s.h[3]>0,['Gull arrested with half a simit. Denies the other half.','Martı yarım simitle yakalandı. Öbür yarısını inkâr ediyor.']],
 [s=>s.h[3]>=10,['Passengers refuse to get off: "The other side has no tea."','Yolcular inmiyor: "Karşıda çay yok."']],
 [s=>s.h[4]>0,['Fog arrives on the slope, asks for a glass, stays the week.','Sis yamaca geldi, bir bardak istedi, hafta boyu kaldı.']],
 [s=>s.h[4]>=10,['New hill found behind the old hill. It is also tea.','Eski yamacın ardında yeni yamaç bulundu. O da çay.']],
 [s=>s.h[5]>0,['Train arrives early. Driver: "It was boiling."','Tren erken geldi. Makinist: "Kaynıyordu."']],
 [s=>s.h[5]>=10,['Next station: milk. Nobody gets off.','Gelecek istasyon: süt. İnen yok.']],
 [s=>s.h[6]>0,['Weather: dry, wrung out, folded.','Hava durumu: kuru, sıkılmış, katlanmış.']],
 [s=>s.h[7]>0,['Ship follows the smell of tea, misses its harbour, does not mind.','Gemi çay kokusunu izledi, limanı kaçırdı, üzülmedi.']],
 [s=>s.h[7]>=5,['Astronauts report a warm light. It wants two sugars.','Astronotlar sıcak bir ışık gördü. İki şekerli istiyormuş.']],
 [s=>s.g>=3,['Guest counts as furniture after the fourth glass, court rules.','Mahkeme kararı: dördüncü bardaktan sonra misafir eşyadan sayılır.']],
 [s=>s.g>=8,['Man with suitcase still asking for the station.','Bavullu kişi hâlâ istasyonu soruyor.']],
 [s=>s.best>=20,["Experts agree on the colour. First time they agree on anything.",'Uzmanlar renkte anlaştı. Anlaştıkları ilk konu bu.']],
 [s=>s.all>1e5,['Sugar cube: "I feel I am dissolving."','Küp şeker: "Eriyip gidiyorum galiba."']],
 [s=>s.all>1e6,['Coffee declines to comment.','Kahve yorum yapmadı.']],
 [s=>s.all>1e8,['Sea level unchanged. Tea level up.','Deniz seviyesi aynı. Çay seviyesi yükseldi.']],
 [s=>s.all>1e10,['"Just one more glass", says everyone, everywhere, at once.','Herkes, her yerde, aynı anda: "Hadi bir bardak daha."']],
 [s=>s.all>500,['Did you know: a spoon laid across the glass means something.','Biliyor muydunuz: bardağın üstüne yatırılan kaşığın bir anlamı var.']],
 [s=>s.all>5e3,['The Moon asks not to be disturbed.','Ay rahatsız edilmek istemiyor.']]];

/* big numbers by name */
const BIG=TR?['','bin','milyon','milyar','trilyon','katrilyon','kentilyon','sekstilyon','septilyon','oktilyon','nonilyon','desilyon']:['','thousand','million','billion','trillion','quadrillion','quintillion','sextillion','septillion','octillion','nonillion','decillion'];
const LOC=TR?'tr-TR':'en-GB',NF0=new Intl.NumberFormat(LOC,{maximumFractionDigits:0}),NF1=new Intl.NumberFormat(LOC,{maximumFractionDigits:1}),NFS=new Intl.NumberFormat(LOC,{maximumFractionDigits:2}),NF2=new Intl.NumberFormat(LOC,{maximumFractionDigits:2,minimumFractionDigits:2});
/** A number as it is read: 847, 12,480, 3.42 million. [f] keeps a tenth while it is small. */
const fmt=(n,f)=>{if(n<1e6)return f&&n<100?(n<10?NFS.format(Math.floor(n*100+1e-6)/100):NF1.format(Math.floor(n*10+1e-6)/10)):NF0.format(Math.floor(n+1e-6));let i=Math.floor(Math.log10(n)/3+1e-9);if(i>=BIG.length)return n.toExponential(2).replace('+','');const q=Math.floor(n/10**(3*i)*100+1e-6)/100;return NF2.format(q)+' '+BIG[i]};
