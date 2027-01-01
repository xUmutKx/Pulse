/* All Hours: what can be built, who wants to live and work in it, and what the landlady asks for. */
const TRK=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TRK?r:e;
const CELL=40,FH=72,COLS=12,LIFT=5,STAIR=6,LOW=-3;
/** g group, w width in cells, cost, hrs to build, at: up (floors), low (basement), any, street (ground floor); pw and wt: power and water while somebody is in. */
const ROOMS={
 off2:{g:'off',w:2,cost:900,hrs:3,at:'up',n:t('One-desk office','Tek masalı ofis'),d:t('Two people and one telephone.','İki kişi, bir telefon.'),pw:2,wt:.5},
 off3:{g:'off',w:3,cost:1500,hrs:4,at:'up',n:t('Drawing office','Çizim ofisi'),d:t('Room for big tables and bigger ideas.','Büyük masalara, daha büyük fikirlere yer var.'),pw:3,wt:1},
 off5:{g:'off',w:5,cost:3200,hrs:6,at:'up',n:t('Whole-wing bureau','Boydan boya büro'),d:t('One firm, half a storey.','Tek firma, yarım kat.'),pw:6,wt:2},
 flat2:{g:'flat',w:2,cost:800,hrs:3,at:'up',n:t('Bedsit','Tek oda'),d:t('A bed, a stove, a view.','Bir yatak, bir ocak, bir manzara.'),pw:1.5,wt:1.5},
 flat3:{g:'flat',w:3,cost:1400,hrs:4,at:'up',n:t('Family flat','Aile dairesi'),d:t('Three rooms in the space of two.','İki odalık yerde üç oda.'),pw:2.5,wt:3},
 flat5:{g:'flat',w:5,cost:3400,hrs:6,at:'up',n:t('Grand flat','Büyük daire'),d:t('For people who own a piano.','Piyanosu olanlar için.'),pw:4,wt:5},
 tea:{g:'shop',w:3,cost:1300,hrs:4,at:'street',n:t('Tea house','Çay ocağı'),d:t('Offices come at noon, the street all day.','Ofisler öğlen, sokak bütün gün gelir.'),pw:2,wt:3,open:[7,22],pay:11,up:60},
 grocer:{g:'shop',w:3,cost:1200,hrs:4,at:'street',n:t('Grocer','Bakkal'),d:t('Families stop here on the way up.','Aileler eve çıkarken uğrar.'),pw:3,wt:.5,open:[8,21],pay:12,up:60},
 barber:{g:'shop',w:2,cost:900,hrs:3,at:'street',n:t('Barber','Berber'),d:t('Hears everything that happens upstairs.','Yukarıda ne olursa duyar.'),pw:1.5,wt:2,open:[9,20],pay:13,up:40},
 clean:{g:'work',w:2,cost:700,hrs:2,at:'any',n:t("Cleaners' room",'Temizlik odası'),d:t('Keeps ten more rooms clean.','On odayı daha temiz tutar.'),pw:.5,wt:1,open:[5,9],up:70},
 power:{g:'work',w:3,cost:1400,hrs:4,at:'low',n:t('Transformer','Trafo'),d:t('Power +18','Elektrik +18'),up:60,cap:18},
 pump:{g:'work',w:2,cost:1000,hrs:3,at:'low',n:t('Water pump','Su pompası'),d:t('Water +18','Su +18'),up:45,cap:18},
 motor:{g:'work',w:3,cost:2200,hrs:5,at:'low',n:t('Lift motor','Asansör motoru'),d:t('The lift goes faster and holds five more.','Asansör hızlanır, beş kişi daha alır.'),up:60},
 fuse:{g:'old',w:2,cost:0,hrs:0,at:'low',n:t('Old fuse board','Eski sigorta panosu'),d:t('Came with the cellar. Power 10.','Bodrumdan çıktı. Elektrik 10.'),cap:10,up:0},
 tap:{g:'old',w:2,cost:0,hrs:0,at:'low',n:t('Old hand pump','Eski tulumba'),d:t('Came with the cellar. Water 10.','Bodrumdan çıktı. Su 10.'),cap:10,up:0}};
const GROUPS=[['off',t('Offices','Ofisler')],['flat',t('Flats','Daireler')],['shop',t('Shops','Dükkânlar')],['work',t('Works','Hizmetler')]];
/* who: k the room they want, n [en,tr], l a line about them, p how many, in: hours they are in, loud [from,to,how much], rent a day, want, prop: what stands in their room */
const W=(k,id,en,tr,le,lt,p,inn,loud,rent,want,prop)=>({k,id,n:t(en,tr),l:t(le,lt),p,in:inn,loud,rent,want,prop});
const WHO=[
 W('off2','brolly','Ozan & Daughter, Umbrellas','Ozan ve Kızı, Şemsiye','Repairs only. They do not sell to people who look dry.','Yalnız tamir. Islanmamış kimseye satış yok.',2,[9,18],null,230,['low'],'brolly'),
 W('off2','typing','Tick-Tack Typing Bureau','Tık Tık Daktilo Bürosu','Ninety words a minute, all of them loud.','Dakikada doksan kelime, hepsi gürültülü.',2,[8,17],[8,17,2],270,['tea'],'type'),
 W('off2','lost','Department of Lost Letters','Kayıp Mektuplar Dairesi','They read slowly and sigh often.','Yavaş okurlar, sık iç çekerler.',2,[9,17],null,240,['quiet'],'post'),
 W('off2','eye','N. Kestane, Detective','N. Kestane, Dedektif','By appointment, after dark, with the lamp low.','Randevuyla, hava kararınca, lamba kısık.',1,[19,3],null,260,['tea'],'hat'),
 W('off2','button','Nacre Button Importers','Sedef Düğme İthalat','Four thousand samples. Please do not sneeze.','Dört bin örnek. Lütfen hapşırmayın.',2,[9,18],null,220,['clean'],'frames'),
 W('off2','clockm','Night Clock Repairs','Gece Saat Tamiri','Clocks tell the truth only when the street is asleep.','Saatler ancak sokak uyurken doğruyu söyler.',1,[21,5],[22,4,1],250,['quiet'],'clocks'),
 W('off2','weather','The Almanac of Small Weather','Küçük Havalar Almanağı','Forecasts for one street at a time.','Her seferinde tek bir sokağın hava durumu.',2,[7,16],null,270,['high'],'scope'),
 W('off2','stamp','Rubber Stamps While You Wait','Beklerken Kaşe','Thump. Next. Thump. Next.','Pat. Sıradaki. Pat. Sıradaki.',1,[9,19],[9,19,2],250,['low'],'post'),
 W('off3','accord','Evening School of Accordion','Akşam Akordeon Okulu','Beginners only. They stay beginners.','Yalnız yeni başlayanlar. Hep öyle kalırlar.',3,[16,22],[16,22,3],480,['low'],'horn'),
 W('off3','maps','Map Drawers, All Islands','Harita Çizim, Bütün Adalar','One loud noise and there is a new island.','Bir gürültü olsa haritaya yeni bir ada eklenir.',3,[9,18],null,420,['quiet','high'],'map'),
 W('off3','advert','Bright Side Advertising','Parlak Yüz Reklamcılık','Nine slogans a day, eight of them about soap.','Günde dokuz slogan, sekizi sabun için.',3,[10,20],[14,18,1],440,['tea'],'frames'),
 W('off3','cross','The Crossword Desk','Bulmaca Masası','Seven letters, "wants silence".','Yedi harf, "sessizlik ister".',3,[8,16],null,410,['quiet','tea'],'frames'),
 W('off3','radio','Valve & Wire, Radio Repair','Lamba ve Tel, Radyo Tamiri','Everything works, all at once.','Her şey çalışır, hepsi birden.',2,[10,19],[10,19,2],430,['low'],'radio'),
 W('off3','paper','The Midnight Gazette','Gece Yarısı Gazetesi','Tomorrow\'s news, printed tonight, above somebody\'s bed.','Yarının haberi bu gece, birinin yatağının üstünde basılır.',3,[19,4],[23,4,3],520,['tea'],'press'),
 W('off5','airship','Airship Booking Office','Zeplin Bilet Gişesi','The airship has not come yet. Bookings are excellent.','Zeplin daha gelmedi. Satışlar çok iyi.',4,[9,19],null,920,['high'],'ship'),
 W('off5','ency','Encyclopaedia, Volume K','Ansiklopedi, K Cildi','Eleven years in. They have reached "kettle".','On bir yıl oldu. "Kedi" maddesine geldiler.',4,[8,18],null,880,['quiet','clean'],'map'),
 W('off5','exch','Night Telephone Exchange','Gece Santrali','Forty lines and every secret in the city.','Kırk hat, şehrin bütün sırları.',4,[20,6],[20,6,1],960,['tea','lift'],'radio'),
 W('flat2','baker','Halim, Night Baker','Halim, Gece Fırıncısı','Leaves at nine at night, sleeps through your afternoon.','Akşam dokuzda çıkar, öğlen mışıl mışıl uyur.',1,[7,21],null,210,['quiet'],'cake'),
 W('flat2','keeper','A Retired Lighthouse Keeper','Emekli Fener Bekçisi','Switches the lamp on and off all evening. Habit.','Bütün akşam lambayı açıp kapar. Alışkanlık.',1,[15,10],null,230,['high'],'scope'),
 W('flat2','trumpet','Student of the Trumpet','Trompet Öğrencisi','Knows one song. Nearly.','Bir şarkı biliyor. Neredeyse.',1,[17,8],[18,22,3],250,['grocer'],'horn'),
 W('flat2','tram','Driver of the First Tram','İlk Tramvayın Vatmanı','In bed at eight. Out at four. Ding.','Sekizde yatar. Dörtte çıkar. Çın.',1,[14,4],null,210,['quiet','low'],'tram'),
 W('flat2','chess','Two Chess Widowers','İki Satranç Dulu','The same game since spring.','Bahardan beri aynı oyun.',2,[13,11],null,220,['tea'],'chess'),
 W('flat2','poet','A Poet, Paid by the Line','Satır Başı Ücretli Şair','Writes very short lines.','Çok kısa satırlar yazar.',1,[12,9],null,215,['quiet','high'],'frames'),
 W('flat2','nurse','A Nurse on Nights','Gececi Hemşire','Comes home with the milk.','Sütçüyle birlikte eve gelir.',1,[8,19],null,225,['quiet','lift'],'plants'),
 W('flat2','dance','A Tap Dancer Between Shows','Turne Arası Step Dansçısı','Practises. You will know when.','Çalışıyor. Çalıştığını anlarsın.',1,[22,15],[11,14,3],260,['barber'],'hat'),
 W('flat3','twins','A Family with Twins','İkizli Aile','Both of them are called once and neither comes.','İkisi de bir kez çağrılır, ikisi de gelmez.',4,[16,8],[17,20,2],380,['grocer','low'],'toys'),
 W('flat3','sisters','Two Sisters Who Do Not Speak','Konuşmayan İki Kız Kardeş','Very quiet neighbours. Very.','Çok sessiz komşular. Çok.',2,[14,10],null,370,['quiet','tea'],'plants'),
 W('flat3','parrot','A Couple and Their Parrot','Bir Çift ve Papağanları','It repeats what it hears through the wall.','Duvardan duyduğunu tekrar eder.',2,[18,8],[7,8,2],360,['grocer'],'parrot'),
 W('flat3','fish','Anglers of the Early Boat','Sabah Vapuru Balıkçıları','Home by noon, asleep by six, always a cat behind them.','Öğlen evde, altıda yatakta, peşlerinde hep bir kedi.',3,[12,4],null,365,['low','grocer'],'fish'),
 W('flat3','cinema','The Projectionist\'s Family','Makinistin Ailesi','The last show ends at one. Then supper.','Son seans birde biter. Sonra yemek.',3,[1,17],null,380,['grocer','quiet'],'film'),
 W('flat3','botan','A Botanist and Ninety Pots','Bir Botanikçi ve Doksan Saksı','Talks to them. They want the top floor.','Saksılarla konuşur. Onlar üst katı ister.',2,[15,9],null,390,['high'],'plants'),
 W('flat5','opera','An Opera Singer, Resting','Dinlenen Opera Sanatçısı','Resting is done aloud, from seven to ten.','Dinlenme yediden ona, yüksek sesle yapılır.',3,[14,11],[19,22,3],820,['high','clean'],'piano'),
 W('flat5','ambass','Consul of a Very Small Island','Çok Küçük Bir Adanın Konsolosu','The island is 40 steps long. The dinners are longer.','Ada kırk adım. Yemekler daha uzun.',3,[17,10],null,860,['high','lift'],'ship'),
 W('flat5','invent','A Retired Inventor','Emekli Mucit','Invented the quiet doorbell. Nobody came.','Sessiz kapı zilini icat etti. Kimse gelmedi.',2,[11,9],[14,17,1],790,['clean','grocer'],'clocks')];
const WANT={quiet:t('Quiet while they are in','Evdeyken sessizlik'),high:t('5th floor or higher','5. kat ya da üstü'),low:t('3rd floor or lower','3. kat ya da altı'),tea:t('A tea house downstairs','Aşağıda çay ocağı'),grocer:t('A grocer downstairs','Aşağıda bakkal'),barber:t('A barber downstairs','Aşağıda berber'),clean:t("A cleaners' room",'Temizlik odası'),lift:t('A lift that comes quickly','Çabuk gelen asansör')};
/* what Madame Nezihe, who owns the plot, asks for: done(S) says whether it is done; give money, permit: how many floors may stand */
const JOBS=[
 {id:'first',n:t('Somebody, please','Biri gelsin yeter'),d:t('Build two rooms and let them.','İki oda yap, ikisini de kirala.'),now:S=>[Sim.let(S).length,2],give:1200,say:t('My grandmother kept goats on this plot. I want to see lit windows.','Büyükannem bu arsada keçi beslerdi. Ben ışığı yanan pencere görmek istiyorum.')},
 {id:'tea',n:t('Something hot','Sıcak bir şey'),d:t('Open a tea house on the ground floor.','Zemin kata çay ocağı aç.'),now:S=>[Sim.has(S,'tea'),1],give:900,say:t('A house without tea is a waiting room.','Çayı olmayan ev bekleme odasıdır.')},
 {id:'shift',n:t('The night shift','Gece vardiyası'),d:t('Let a room to somebody who is in at 2 at night and out at 2 in the afternoon.','Gece ikide içeride, öğlen ikide dışarıda olan birine oda ver.'),now:S=>[Sim.let(S).filter(r=>Sim.on(r.w.in,2)&&!Sim.on(r.w.in,14)).length,1],give:1400,permit:7,say:t('By day the lift, the lights and the water are all busy. At night they stand about. Use the night.','Gündüz asansör, ışık, su hep meşgul. Gece boş boş duruyorlar. Geceyi kullan.')},
 {id:'six',n:t('Seven names on the door','Kapıda yedi isim'),d:t('Seven tenants, all of them content.','Yedi kiracı, hepsi hâlinden memnun.'),now:S=>[Sim.let(S).filter(r=>r.mood>=50).length,7],give:2200,permit:10,say:t('I read the bell plates like a novel.','Zil isimlerini roman gibi okuyorum.')},
 {id:'power',n:t('The seven o\'clock kettle','Saat yedi çaydanlığı'),d:t('Two whole days without a shortage, with ten tenants.','On kiracıyla, kesintisiz iki tam gün.'),now:S=>[Sim.let(S).length<10?0:Math.min(2,S.calm),2],give:2600,say:t('Everybody boils water at seven. Count on it.','Yedide herkes su kaynatır. Hesabını ona göre yap.')},
 {id:'top',n:t('The fir on the roof','Çatıdaki çam'),d:t('Ten floors and sixteen tenants.','On kat ve on altı kiracı.'),now:S=>[Math.min(S.floors,10)+Math.min(16,Sim.let(S).length),26],give:4000,permit:14,say:t('When the last beam is up, builders tie a fir tree to it. Mine is waiting in a pot.','Son kiriş konunca ustalar çatıya bir çam bağlar. Benimki saksıda bekliyor.')}];
const AIMS=[['let',t('First bell plate','İlk zil'),t('Let a room','Bir oda kirala')],['clock',t('All hours','Gece gündüz'),t('Somebody is in at every hour of the day','Günün her saatinde evde biri olsun')],['ten',t('Ten bell plates','On zil'),t('Ten tenants at once','Aynı anda on kiracı')],['glad',t('Good house','İyi ev'),t('Eight tenants, all very happy','Sekiz kiracı, hepsi çok mutlu')],['quiet',t('You could hear a pin','İğne düşse duyulur'),t('Three loud tenants and nobody disturbed','Üç gürültülü kiracı, rahatsız olan yok')],['fir',t('Topping out','Son kiriş'),t('Put the fir on the roof','Çatıya çamı dik')]];
