'use strict';
/* The thirty seals, the cards, the things on the table, and what the host brings. Costs: w wax (cards melted), a ash; the later acts work theirs out of worth(). */
const SEAL={
 kanat:[2,t('Wing','Kanat'),t('Strikes over the card in front and hits the scale.','Önündeki kartın üstünden geçer, teraziye vurur.')],
 set:[1,t('Tall Neck','Uzun Boyun'),t('Stops cards with a Wing.','Kanatlı kartları durdurur.')],
 agu:[4,t('Venom','Ağu'),t('Whatever it wounds is gone.','Yaraladığı kart kalkar.')],
 catal:[2,t('Fork','Çatal'),t('Strikes the lanes to its left and right, not ahead.','Önüne değil, sağındaki ve solundaki yola vurur.')],
 ucleme:[4,t('Three Ways','Üç Yol'),t('Strikes left, ahead and right.','Sola, öne ve sağa vurur.')],
 diken:[1,t('Thorn','Diken'),t('Whoever strikes it takes 1.','Ona vuran 1 yara alır.')],
 kabuk:[2,t('Shell','Kabuk'),t('The first blow it takes does nothing.','Yediği ilk vuruş boşa gider.')],
 kosucu:[0,t('Runner','Koşucu'),t('Steps to the next lane when its turn ends.','Sırası bitince yan yola geçer.')],
 itici:[1,t('Shove','Omuz'),t('Steps aside at the end of its turn and pushes its neighbours along.','Sırası bitince yana yürür, komşularını da iter.')],
 bekci:[1,t('Watch','Bekçi'),t('Moves in front of any card that lands across an empty lane.','Karşıda boş yola kart gelirse önüne geçer.')],
 tunel:[1,t('Tunnel','Tünel'),t('Rushes to an empty lane to take the blow for you.','Boş yola inen vuruşu gidip kendi karşılar.')],
 dalis:[1,t('Dive','Dalış'),t('Goes under on the other side\'s turn: blows pass over it.','Karşı tarafın sırasında dibe iner, vuruşlar üstünden geçer.')],
 dokuz:[2,t('Nine Lives','Dokuz Can'),t('Melting it does not use it up.','Eritilince eksilmez.')],
 agir:[2,t('Good Tallow','Has Yağ'),t('Counts as 3 wax when melted.','Eritilince 3 mum sayılır.')],
 yuva:[2,t('Nest','Yuva'),t('Brings its young to your hand when it lands.','Masaya konunca yavrusu eline gelir.')],
 yumurta:[2,t('Egg','Yumurta'),t('Leaves an egg in its lane when it falls.','Düşünce yerine yumurta bırakır.')],
 lider:[3,t('Leader','Başbuğ'),t('The cards beside it have +1 strength.','Yanındaki kartların gücü 1 artar.')],
 koku:[2,t('Reek','Koku'),t('The card across has 1 less strength.','Karşısındaki kartın gücü 1 azalır.')],
 gurultu:[-1,t('Din','Şamata'),t('The card across has 1 more strength.','Karşısındaki kartın gücü 1 artar.')],
 buyur:[2,t('Growing','Büyüyen'),t('After one turn on the table it grows up.','Masada bir tur kalınca büyür.')],
 kul:[1,t('Ash Heap','Kül Yığını'),t('Leaves 4 ash (or power, or ink) when it falls.','Düşünce 4 kül (ya da akım, mürekkep) bırakır.')],
 donen:[3,t('Homing','Dönen'),t('Comes back to your hand when it falls.','Düşünce eline döner.')],
 oren:[2,t('Fence','Çit'),t('Puts a fence on both sides when it lands.','Masaya konunca iki yanına çit örer.')],
 kovan:[2,t('Hive','Kovan'),t('Each time it is struck a bee flies to your hand.','Her vuruşta eline bir arı gelir.')],
 yas:[2,t('Mourner','Yasçı'),t('Gains 1 strength whenever a card of yours falls.','Senden kart düştükçe gücü 1 artar.')],
 dirhem:[3,t('Dirhem','Dirhem'),t('Puts 1 weight on your side when it lands.','Masaya konunca senin kefene 1 ağırlık koyar.')],
 isik:[1,t('Warmth','Sıcak'),t('Heals the cards beside it by 1 when your turn ends.','Sıran bitince yanındakileri 1 iyileştirir.')],
 ayaz:[2,t('Frost','Ayaz'),t('Whatever it wounds misses its next strike.','Yaraladığı kart bir sonraki vuruşunu kaçırır.')],
 kuyruk:[1,t('Loose Tail','Kopan Kuyruk'),t('Slips aside from the first blow and leaves its tail.','İlk vuruşta yana kaçar, yerine kuyruğunu bırakır.')],
 ayna:[1,t('Mirror','Ayna'),t('Its strength is that of the card across.','Gücü, karşısındaki kartın gücüdür.')]};
/** Two seals on one card that make a third thing. */
const JOIN=[
 ['diken','kabuk',t('Chestnut','Kestane'),t('Thorns do 2, and the shell grows back each turn.','Diken 2 vurur, kabuk her tur yenilenir.')],
 ['kanat','agu',t('Night Needle','Gece İğnesi'),t('+1 weight whenever it reaches the scale.','Teraziye her ulaştığında +1 ağırlık.')],
 ['yuva','yumurta',t('Brood','Kuluçka'),t('The nest brings two.','Yuvadan iki yavru gelir.')],
 ['lider','yas',t('Pack Grief','Sürü Yası'),t('Leads the whole row, not just its neighbours.','Yalnız yanındakileri değil bütün sırayı yönetir.')],
 ['dalis','ayaz',t('Cold Bottom','Dip Soğuğu'),t('While it is under, the card across cannot strike.','Dipteyken karşısındaki kart vuramaz.')],
 ['dokuz','agir',t('Endless Tallow','Bitmez Yağ'),t('Counts as 4 wax, every turn.','Her tur 4 mum sayılır.')],
 ['kosucu','catal',t('Gust','Bora'),t('+1 strength each time it moves.','Her yer değiştirişte gücü 1 artar.')],
 ['isik','dirhem',t("Candle's Share",'Mum Payı'),t('Puts 1 weight on your side at the end of each of your turns.','Her sıranın sonunda kefene 1 ağırlık koyar.')]];
const joined=(s,a,b)=>s.includes(a)&&s.includes(b);
const joinsOf=s=>JOIN.filter(j=>joined(s,j[0],j[1]));

/* id: [name, strength, health, wax, ash, seals, r rarity (0 common, 1 rare, 2 cannot be offered), extra] */
const CARD={
 cira:[t('Kindling','Çıra'),0,1,0,0,[],2,{art:'pervane'}],
 bit:[t('Moth','Güve'),0,2,0,0,[],2,{art:'guve'}],
 harf:[t('Lead Letter','Kurşun Harf'),0,2,0,0,[],2,{art:'kursunharf'}],
 tavsan:[t('Hare','Tavşan'),0,2,0,0,['kosucu'],0],
 fare:[t('Field Mouse','Tarla Faresi'),1,1,0,2,['yuva'],0,{kid:'fare'}],
 kirpi:[t('Hedgehog','Kirpi'),1,2,1,0,['diken'],2,{talk:'kirpi'}],
 saksagan:[t('Magpie','Saksağan'),1,1,1,0,['kanat'],2,{talk:'saksagan'}],
 kaplumbaga:[t('Tortoise','Kaplumbağa'),1,4,1,0,['kabuk'],2,{talk:'kaplumbaga'}],
 kostebek:[t('Mole','Köstebek'),0,4,1,0,['tunel'],0],
 tilki:[t('Fox','Tilki'),2,2,1,0,['kosucu'],0],
 cakal:[t('Jackal','Çakal'),2,1,0,4,[],0],
 kurt:[t('Wolf','Kurt'),3,2,2,0,[],0],
 kurtyavru:[t('Wolf Cub','Kurt Yavrusu'),1,1,1,0,['buyur'],0,{art:'cakal',grow:'kurt'}],
 ayi:[t('Bear','Ayı'),4,6,3,0,[],0],
 karakulak:[t('Caracal','Karakulak'),2,3,2,0,['bekci'],0],
 domuz:[t('Boar','Yaban Domuzu'),2,4,2,0,['itici'],0],
 geyik:[t('Stag','Geyik'),2,4,2,0,['catal','kosucu'],0],
 kuzu:[t('Lamb','Kuzu'),0,2,1,0,['buyur','agir'],0,{grow:'koc'}],
 koc:[t('Ram','Koç'),2,3,1,0,['agir'],0],
 keci:[t('Goat','Keçi'),0,1,1,0,['agir'],0],
 kangal:[t('Shepherd Dog','Kangal'),2,3,2,0,['bekci','diken'],0],
 kedi:[t('Cat','Kedi'),0,1,1,0,['dokuz'],0],
 esek:[t('Donkey','Eşek'),1,5,1,0,['gurultu'],0],
 at:[t('Horse','At'),3,3,2,0,['kosucu'],0],
 manda:[t('Water Buffalo','Manda'),2,7,3,0,['dalis'],0],
 porsuk:[t('Badger','Porsuk'),2,3,0,6,['tunel'],0],
 susamuru:[t('Otter','Su Samuru'),1,2,1,0,['dalis'],0],
 sincap:[t('Squirrel','Sincap'),1,1,0,1,['yuva'],0,{kid:'cira'}],
 yarasa:[t('Bat','Yarasa'),1,1,0,3,['kanat'],0],
 baykus:[t('Owl','Baykuş'),2,3,2,0,['kanat','set'],0],
 karga:[t('Crow','Karga'),2,2,2,0,['kanat'],0],
 leylek:[t('Stork','Leylek'),1,3,1,0,['set','yuva'],0,{kid:'kurbaga'}],
 kartal:[t('Eagle','Kartal'),3,2,3,0,['kanat','bekci'],1],
 keklik:[t('Partridge','Keklik'),1,2,1,0,['yumurta'],0,{egg:'keklik'}],
 horoz:[t('Rooster','Horoz'),1,2,1,0,['lider'],0],
 kaz:[t('Goose','Kaz'),1,3,1,0,['gurultu','yumurta'],0],
 sulun:[t('Pheasant','Sülün'),1,1,0,3,['kuyruk','kanat'],0],
 yilan:[t('Viper','Engerek'),1,1,2,0,['agu'],0],
 kertenkele:[t('Lizard','Kertenkele'),1,2,0,2,['kuyruk'],0],
 kurbaga:[t('Tree Frog','Ağaç Kurbağası'),1,2,1,0,['set'],0],
 alabalik:[t('Trout','Alabalık'),2,1,1,0,['dalis'],0],
 yayin:[t('Catfish','Yayın'),3,4,3,0,['dalis','koku'],1],
 ari:[t('Bee','Arı'),1,1,0,0,['kanat'],2],
 kovan:[t('Hollow Hive','Karakovan'),0,3,1,0,['kovan'],0,{art:'ari'}],
 orumcek:[t('Spider','Örümcek'),1,2,0,5,['set','agu'],1],
 akrep:[t('Scorpion','Akrep'),1,1,0,4,['agu','diken'],0],
 atesbocegi:[t('Firefly','Ateş Böceği'),0,2,1,0,['isik','kanat'],0],
 karinca:[t('Ant','Karınca'),1,2,1,0,['itici'],0],
 basbug:[t('Ant Queen','Karınca Beyi'),1,3,2,0,['lider','yuva'],1,{art:'karinca',kid:'karinca'}],
 salyangoz:[t('Snail','Salyangoz'),1,2,0,2,['kabuk'],0],
 leskargasi:[t('Rook','Ekin Kargası'),1,2,0,4,['yas','kanat'],0,{art:'karga'}],
 kokarca:[t('Polecat Badger','Kokar Porsuk'),1,3,1,0,['koku'],0,{art:'porsuk'}],
 sahmeran:[t('Queen of Serpents','Şahmeran'),2,5,3,0,['agu','lider'],1],
 tepegoz:[t('Tepegöz','Tepegöz'),6,6,4,0,['gurultu'],1],
 simurg:[t('Simurgh','Simurg'),3,3,3,0,['kanat','donen'],1],
 karabasan:[t('The Night Weight','Karabasan'),1,3,0,6,['koku','ayaz'],1],
 keloglan:[t('Baldy Boy','Keloğlan'),1,2,1,0,['ayna','dokuz'],1],
 devanasi:[t("Giants' Mother",'Dev Anası'),3,6,3,0,['yuva'],1,{kid:'tepegozcuk'}],
 tepegozcuk:[t('One-Eyed Boy','Tek Göz Oğlan'),2,2,1,0,['buyur'],2,{art:'tepegoz',grow:'tepegoz'}],
 tulpar:[t('Tulpar','Tulpar'),3,3,3,0,['kanat','kosucu'],1],
 yolcu:[t('Old Traveller','Yolcu Dede'),1,3,2,0,['isik','dirhem'],1],
 korkuluk:[t('Scarecrow','Korkuluk'),0,4,0,2,['set','koku'],0],
 nazar:[t('Eye Bead','Göz Boncuğu'),0,3,1,0,['ayna','kabuk'],1],
 cinar:[t('Old Plane Tree','Ulu Çınar'),0,8,2,0,['set','isik'],1],
 kuyu:[t('Well','Kuyu'),0,3,1,0,['kul','ayaz'],0],
 sandik:[t('Dowry Chest','Çeyiz Sandığı'),0,3,1,0,['yuva','dirhem'],1,{kid:'?'}],
 ocak:[t('Hearth Spirit','Ocak İyesi'),1,3,0,5,['isik','kul'],0],
 mum:[t('The Candle','Mum'),0,3,1,0,['isik'],1,{art:'mumcard'}],
 kup:[t('Forty Thieves\' Jar','Kırk Harami Küpü'),1,4,2,0,['yuva','kabuk'],1,{kid:'kedi'}],
 degirmen:[t('Mill','Değirmen'),1,5,2,0,['itici','ucleme'],1],
 besik:[t('Cradle','Beşik'),0,2,0,1,['yuva','yas'],0,{kid:'kurtyavru'}],
 suiyesi:[t('Water Spirit','Su İyesi'),2,3,2,0,['dalis','ayaz'],1],
 huma:[t('Huma Bird','Hüma Kuşu'),1,2,2,0,['kanat','dirhem'],1],
 guve:[t('Clothes Moth','Yünlük Güvesi'),1,1,0,1,['kanat','gurultu'],0],
 cirak:[t('Apprentice','Çırak'),1,3,1,0,['yas','set'],0],
 kursunharf:[t('Live Type','Canlı Harf'),1,1,1,0,['yuva'],0,{kid:'harf'}],
 valiz:[t("The Surveyor's Case",'Memurun Valizi'),0,4,1,0,['yumurta','dirhem'],1,{egg:'kirpi'}],
 yumurta:[t('Egg','Yumurta'),0,2,0,0,['buyur'],2,{art:'keklik',grow:'keklik'}],
 kuyrukk:[t('Tail','Kuyruk'),0,2,0,0,[],2,{art:'kertenkele'}],
 cit:[t('Fence','Çit'),0,3,0,0,[],2,{art:'korkuluk'}],
 kaya:[t('Boulder','Kaya'),0,5,0,0,[],2,{art:'keci'}],
 cam:[t('Pine','Çam'),0,3,0,0,['set'],2,{art:'cinar'}],
 bos:[t('Misprint','Hatalı Baskı'),2,3,1,0,[],2,{art:'bos'}]};
const nameOf=e=>e.n||(e.sw?t(CARD[e.id][0]+'-'+CARD[e.sw][0],CARD[e.id][0]+'-'+CARD[e.sw][0]):CARD[e.id][0]);
const extra=id=>CARD[id]&&CARD[id][7]||{};
/** What an owned card comes to: a plain row of numbers. An entry is {id, p,h extra, s extra seals, x seals taken away, sw sewn half, own drawing…}. */
function facts(e){let b=CARD[e.id]||CARD.bos,p=b[1],h=b[2],w=b[3],a=b[4],s=b[5].slice();
  if(e.sw){const q=CARD[e.sw];p=Math.max(p,q[1])+(Math.min(p,q[1])>1?1:0);h=Math.max(h,q[2])+Math.ceil(Math.min(h,q[2])/2);if(a&&q[4]||!w&&!q[3]){a=Math.max(a,q[4]);w=0}else{w=Math.max(w,q[3]);a=0}for(const k of q[5])if(!s.includes(k))s.push(k)}
  if(e.f){[p,h,w,a]=e.f;s=[]}
  p+=e.p||0;h+=e.h||0;for(const k of e.s||[])if(!s.includes(k))s.push(k);if(e.x)s=s.filter(k=>!e.x.includes(k));return{p:Math.max(0,p),h:Math.max(1,h),w,a,s}}
const worth=f=>f.p*2+f.h*.8+f.s.reduce((n,k)=>n+SEAL[k][0],0);
/** What it costs under each act's rule. */
function price(e,mode){const f=facts(e);if(mode==='wax')return f.a?{a:f.a}:{w:f.w};if(['cira','bit','harf','ari','yumurta'].includes(e.id)&&!e.f)return{n:0};
  // a card made dearer or cheaper by hand stays so
  const b=e.f?f.w*1.6+f.a*.6:worth(facts({id:e.id,sw:e.sw}))*.46+.3;return{n:clamp(Math.round(b),1,6)}}
const SIDE={wax:'cira',volt:'bit',ink:'harf'};

// ------------------------------------------------------------------ what lies beside the board, one use each
const ITEM={
 dirhem:[t('Brass weight: 1 to your side','Pirinç dirhem: kefene 1 ağırlık')],
 makas:[t('Scissors: cut one of his cards','Makas: onun bir kartını kes')],
 kav:[t('Tinderbox: two kindling','Kav kutusu: iki çıra')],
 kum:[t('Hourglass: his cards miss a turn','Kum saati: kartları bir tur vuramaz')],
 sapan:[t('Slingshot: 2 to one of his cards','Sapan: bir kartına 2 vur')],
 ekmek:[t('Bread: heals all your cards by 2','Ekmek: bütün kartların 2 iyileşir')],
 supurge:[t('Broom: sweeps his waiting cards away','Süpürge: bekleyen kartlarını süpür')],
 kulluk:[t('Ash pan: 5 ash, power or ink','Küllük: 5 kül, akım ya da mürekkep')],
 muska:[t('Paper charm: one of your cards gets a Shell and a Wing','Muska: bir kartına Kabuk ve Kanat')]};
const AIMED={makas:1,sapan:1,muska:2};

// ------------------------------------------------------------------ the host's side: who comes, by act and region
const THEMES={
 a1:[{k:['fare','tavsan','tilki','kedi'],top:'tilki'},{k:['kuzu','koc','kangal','keci'],top:'kangal'},{k:['kurtyavru','cakal','kurt'],top:'kurt'},{k:['keklik','sulun','karga','guve'],top:'karga'}],
 a2:[{k:['kurbaga','susamuru','alabalik','kaz'],top:'manda'},{k:['ari','kovan','karinca','guve'],top:'basbug'},{k:['yilan','kertenkele','akrep','kaplumbaga'],top:'yilan'},{k:['esek','at','domuz','kaya'],top:'at'}],
 a3:[{k:['yarasa','baykus','leskargasi','karabasan'],top:'baykus'},{k:['kurt','cakal','ayi','porsuk'],top:'ayi'},{k:['korkuluk','kuyu','ocak','karga'],top:'karabasan'},{k:['orumcek','akrep','guve','kokarca'],top:'orumcek'}],
 b1:[{k:['guve','ari','atesbocegi','karinca'],top:'basbug'},{k:['fare','kedi','sincap','tilki'],top:'karakulak'},{k:['kostebek','salyangoz','kaplumbaga','kirpi'],top:'porsuk'}],
 b2:[{k:['yarasa','karga','sulun','baykus'],top:'kartal'},{k:['nazar','kuyu','kedi','keloglan'],top:'nazar'},{k:['alabalik','yayin','susamuru','kurbaga'],top:'yayin'}],
 b3:[{k:['karabasan','suiyesi','yarasa','korkuluk'],top:'suiyesi'},{k:['tepegozcuk','domuz','ayi','cakal'],top:'tepegoz'},{k:['akrep','orumcek','yilan','ari'],top:'sahmeran'}],
 c1:[{k:['kursunharf','cirak','harf','karga'],top:'cirak'},{k:['at','esek','kangal','koc'],top:'geyik'},{k:['horoz','kaz','keklik','leylek'],top:'horoz'}],
 c2:[{k:['degirmen','karinca','domuz','kaya'],top:'degirmen'},{k:['kup','kedi','sandik','tilki'],top:'kup'},{k:['mum','atesbocegi','guve','yarasa'],top:'ocak'}],
 c3:[{k:['simurg','karga','huma','baykus'],top:'simurg'},{k:['devanasi','tepegozcuk','ayi','besik'],top:'devanasi'},{k:['tulpar','at','kurt','sahmeran'],top:'tulpar'}]};
const BOSS=[
 {id:'coban',act:0,mask:'coban',n:t('The Shepherd','Çoban'),rule:t('Every second turn he whistles and his strongest goes where you are open.','İki turda bir ıslık çalar: en güçlüsü açık yoluna geçer.'),sets:[['kuzu','kangal','koc','kangal'],['kangal','kurt','koc','kurt']]},
 {id:'degirmenci',act:0,mask:'degirmenci',n:t('The Miller','Değirmenci'),rule:t('Every second turn the stone turns: every card on the table moves one lane right.','İki turda bir taş döner: masadaki her kart bir yol sağa kayar.'),sets:[['karinca','esek','kaya','fare','domuz'],['degirmen','domuz','esek','at']]},
 {id:'mumcu',act:0,mask:'mumcu',n:t('The Chandler','Mumcu'),rule:t('One lane goes dark each turn: cards in it cannot strike. What you melted sits on his side.','Her tur bir yol karanlıkta kalır, oradaki kart vuramaz. Erittiklerin onun tarafında oturur.'),sets:[['guve','yarasa','baykus','karga'],['karabasan','baykus','kurt','ayi'],['karabasan','ayi','mum','kartal']]},
 {id:'nobetci',act:1,mask:'nobetci',n:t('The Night Watch','Gece Nöbetçisi'),rule:t('He locks one lane each turn: nothing can be put there.','Her tur bir yolu kilitler: oraya kart konmaz.'),sets:[['kangal','baykus','kedi','karakulak'],['karakulak','kangal','kartal','baykus']]},
 {id:'bellek',act:1,mask:'bellek',n:t('The Memory','Bellek'),rule:t('It remembers: the strongest card you put down each turn comes back on its side.','Hatırlar: her tur koyduğun en güçlü kart onun tarafında da belirir.'),sets:[['nazar','guve','kedi'],['nazar','keloglan','karabasan','yayin']]},
 {id:'dizge',act:1,mask:'dizge',n:t('The System','Dizge'),rule:t('Every third turn it swaps strength and health on the whole table.','Üç turda bir masadaki bütün güç ve canları yer değiştirir.'),sets:[['salyangoz','kaplumbaga','yarasa','esek'],['cinar','kostebek','manda','esek'],['tepegoz','yayin','sahmeran']]},
 {id:'mureettip',act:2,mask:'murettip',n:t('The Typesetter','Mürettip'),rule:t('Every second turn he takes a seal off your strongest card and sets it on his.','İki turda bir en güçlü kartından bir mühür söker, kendininkine dizer.'),sets:[['kursunharf','cirak','harf','horoz'],['cirak','sandik','horoz','geyik']]},
 {id:'sansur',act:2,mask:'sansur',n:t('The Censor','Sansürcü'),rule:t('He blacks out one card in your hand each turn. It cannot be played until he forgets it.','Her tur elindeki bir kartı karalar. Unutana kadar oynanmaz.'),sets:[['karga','orumcek','yilan','karabasan'],['yilan','sahmeran','karabasan','ayi']]},
 {id:'ziya',act:2,mask:'ziya',n:'Ziya',rule:t('All three nights at one table: the rule changes each time you beat him.','Üç gece tek masada: her yenilgisinde kural değişir.'),sets:[['kurt','baykus','guve','ayi'],['nazar','yayin','kartal','keloglan'],['simurg','bos','tepegoz','tulpar','bos']]}];
const STARTERS=[['kirpi','kedi','tilki','fare','kurt','tavsan','kurbaga'],['kirpi','guve','esek','karga','susamuru','kurtyavru','at'],['kirpi','cirak','kursunharf','karga','horoz','domuz','leylek']];
