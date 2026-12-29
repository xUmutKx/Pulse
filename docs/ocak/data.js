'use strict';
/* The Last Hearth: weapons, charms, cups, upgrades and goals. Only numbers and words, no drawing. */
/* W(id, names, evolved names, charm that ripens it, way of working, base, seven steps, evolved base, words, evolved words)
   dm blow, cd rest, n how many, ar size, sp speed, du lasting, pi goes through, kb push */
const WPN={},WPNL=[];
const W=(id,en,tr,ee,et,ch,beh,b,lv,ev,le,lt,xe,xt)=>{const P=s=>Object.fromEntries((s||'').split(' ').filter(Boolean).map(q=>{const m=/^([a-z]+)(-?[\d.]+)$/.exec(q);return[m[1],+m[2]]}));WPN[id]={id,en,tr,ee,et,ch,beh,b:{dm:10,cd:1.5,n:1,ar:1,sp:1,du:1,pi:1,kb:1,...P(b)},lv:lv.split(',').map(P),ev:P(ev),le,lt,xe,xt};WPNL.push(id)};
W('sapan','Ember Sling','Köz Sapanı','Dragon’s Breath','Ejder Nefesi','koruk','sling','dm15 cd1.15 n1 pi1','n1,dm4 ar.1,n1,pi1 dm3,cd-.15,n1 dm3,pi1 dm5','dm20 cd.13 n1 pi5 ar1.3','Throws a coal at whoever is nearest.','En yakındakine köz fırlatır.','An unbroken stream of fire.','Kesilmeyen bir ateş akışı.');
W('orak','Sickle','Orak','Harvest Moon','Hasat Ayı','bilegi','sweep','dm12 cd1.4 n1 kb1.6','n1,dm5,ar.12 dm4,dm5,ar.12 dm5,cd-.2,dm8','dm34 cd.95 n1 ar1.35','Cuts a wide arc before you, then behind.','Önünü, sonra arkanı genişçe biçer.','A full circle that gives life back.','Tam bir çember, can da verir.');
W('balta','Woodman’s Axe','Baltacı Baltası','Ulgen’s Axes','Ülgen’in Baltaları','koc','lob','dm22 cd2.6 n1 pi4','n1,dm12,pi2,n1,dm12,pi2 cd-.3,n1 dm10','dm52 cd2.3 n8 pi99 ar1.5','Goes up, comes down, minds nothing between.','Havaya çıkar, iner, aradakine bakmaz.','Axes in eight directions, through everything.','Sekiz yana, her şeyin içinden geçen baltalar.');
W('nazar','Evil-Eye Beads','Nazar Boncuğu','A Thousand Eyes','Bin Göz','kilim','orbit','dm17 cd5.4 n1 du3 kb2','n1,ar.2 sp.25,du.6 dm4,n1,ar.2 sp.25,du.7 dm5,n1','dm26 cd0 n6 ar1.3 sp1.4','Blue beads that circle you.','Çevrende dönen mavi boncuklar.','They never stop circling.','Artık hiç durmadan döner.');
W('tutsu','Wild Rue Smoke','Üzerlik Tütsüsü','Breath of Umay','Umay’ın Nefesi','ayran','aura','dm4.5 cd.5 kb.6','ar.3 dm1,dm2,ar.18 dm1,dm2,ar.18 dm2,dm2,ar.2 dm3','dm20 cd.4 ar1.9 kb.8','Smoke round you that nothing evil likes.','Etrafında kötülüğün sevmediği duman.','The dead inside it feed your ember.','İçinde ölen közünü besler.');
W('tuz','Salt Circle','Tuz Çemberi','Salt Lake','Tuz Gölü','miknatis','zone','dm6 cd4.2 n1 du2.2 kb0','n1 ar.15,dm4 du.4,n1 ar.15,dm4 du.3,n1 ar.15,dm5 du.3,n1 dm5','dm26 cd3.2 n4 du3.6 ar1.6','White rings on the ground that burn.','Yerde yakan beyaz halkalar.','The rings grow and follow you.','Halkalar büyür ve peşinden gelir.');
W('simsek','Sky Arrow','Gök Oku','Wrath of the Sky','Gök Gazabı','tilki','bolt','dm19 cd3.4 n2 kb.4','n1,ar.3 dm8,n1,dm10,ar.4 dm10,n1,n1 dm12','dm62 cd2.5 n6 ar1.7','Lightning finds somebody. Not you.','Yıldırım birini bulur. Seni değil.','Every arrow falls twice.','Her ok iki kere düşer.');
W('bicak','Hunter’s Knives','Avcı Bıçakları','Storm of Blades','Bıçak Yağmuru','okcu','knife','dm11 cd1.05 n1 pi1 kb.5','n1,n1 dm3,n1,pi1,n1 dm3,pi1,n1 dm4','dm17 cd.09 n1 pi3','Fast knives, ahead of you or at the nearest.','Önüne ya da en yakına hızlı bıçaklar.','Thrown without a pause.','Ara vermeden atılır.');
W('hilal','Iron Crescent','Demir Hilal','Twin Moons','İkiz Ay','kese','boom','dm13 cd2.3 n1 pi99 kb.6','dm5,ar.12 sp.25,n1,dm6,ar.12 sp.2,n1,dm8','dm30 cd1.6 n4 ar1.7','Flies out and comes home.','Gider ve eve döner.','Larger, more, and they like seams.','Daha büyük, daha çok, dikişi bulur.');
W('davul','Big Drum','Davul','Heart of the Earth','Yerin Yüreği','kece','ring','dm14 cd3.1 kb3','ar.15 dm3,dm6,cd-.3,ar.15 dm4,dm7,cd-.4,ar.2 dm8','dm50 cd1.5 ar1.75 kb3','A beat that pushes all of them back.','Hepsini geri iten bir vuruş.','The ground answers and holds them.','Yer cevap verir, onları tutar.');
W('kurt','Grey Wolf','Boz Kurt','The Pack','Sürü','kavurma','wolf','dm15 cd.55 n1 sp1 kb.6','dm5,sp.2,n1,dm6,sp.2 dm3,n1,dm9','dm30 cd.4 n5 sp1.5 ar1.3','A spirit wolf hunts beside you.','Yanında bir ruh kurt avlanır.','He called the others.','Ötekileri çağırdı.');
W('semaver','Samovar','Semaver','Boiling Over','Taşkın Semaver','masal','cone','dm10 cd3 n1 du1.1 kb.5','ar.15 dm1,du.3,dm2,n1,ar.15 dm2,du.3,dm4','dm12 cd1.5 n4 du1.4 ar1.45','Steam at whoever is nearest. They slow down in it.','En yakındakine buhar. İçinde yavaşlarlar.','It boils over on every side.','Her yana birden taşar.');
W('tas','Millstone','Değirmen Taşı','Avalanche','Kaya Göçü','carik','bounce','dm14 cd4.6 n1 du3 pi99 kb1.5','dm6,sp.2 du.4,n1,dm7,ar.2 du.4,n1,dm10','dm42 cd3 n3 du4.4 ar1.8 sp1.3','Rolls, and turns back at the edge of sight.','Yuvarlanır, görüşün kenarından döner.','Great stones that break in splinters.','Çarptıkça parça saçan koca taşlar.');
W('muska','Paper Charms','Muska','Forty Charms','Kırk Muska','tespih','home','dm13.5 cd2.5 n2 pi1 kb.4','n1,dm4,pi1,n1,dm4,pi1,n1 dm5','dm20 cd.9 n8 pi4','Folded words that look for a wearer.','Taşıyacak birini arayan katlı sözler.','Forty of them, and they do not give up.','Kırkı birden, hiç vazgeçmeden.');
W('can','Frost Bell','Ayaz Çanı','Deep Winter','Zemheri','kursun','frost','dm8 cd4.8 du1.6 kb0','ar.15 du.3,dm5,cd-.5,ar.2 du.3,dm6,cd-.6,ar.2 du.5 dm6','dm34 cd2.8 du2.8 ar1.9','One ring, and they stand still.','Bir çalar, donup kalırlar.','The whole field holds its breath.','Bütün ova soluğunu tutar.');
W('anka','Phoenix','Zümrüdüanka','From the Ashes','Küllerinden','kul','bird','dm12 cd6 n1 du3.6 kb.2','dm4,du.6,ar.2 dm3,cd-.8,dm6,du.8,ar.2 dm8','dm30 cd0 n2 du4 ar1.5','Circles above and drops fire.','Tepende döner, ateş bırakır.','Two of them, and they stay.','İki tane olurlar ve gitmezler.');
W('iz','Ember Trail','Kor İzi','Road of Fire','Ateş Yolu','carik','trail','dm9 cd.2 du1.8 kb0','dm2,ar.2,du.5,dm3,ar.2,du.6,dm5 ar.1','dm17 cd.14 du3.6 ar1.7','Where you walked keeps burning.','Geçtiğin yer yanmaya devam eder.','Nobody follows you twice.','Kimse ikinci kez peşinden gelmez.');
W('ceviz','Walnut Bombs','Ceviz Bombası','Powder Keg','Barut Fıçısı','koc','mine','dm20 cd2.8 n1 du6 kb1.2','n1,dm8,ar.15,n1,dm10,ar.15 cd-.3,n1 dm10','dm64 cd2 n4 du7 ar1.7','Dropped behind you. Wait for it.','Arkana bırakılır. Biraz bekle.','Each blast leaves three more.','Her patlama üç tane daha bırakır.');
W('ayna','Sun Mirror','Güneş Aynası','Noon','Öğle Güneşi','koruk','beam','dm9 cd4.6 n1 du2.4 kb.2','dm2,ar.15,n1,dm3,du.6,ar.15 dm3,n1 dm3','dm17 cd0 n4 ar1.35','A ray of the last noon sweeps round.','Son öğlenin ışığı çevrede döner.','The sun stands still above you.','Güneş tepende durur.');
W('tel','Copper Wire','Bakır Tel','Thundernet','Yıldırım Ağı','tilki','chain','dm19 cd1.9 n1 pi3 kb.2','pi1,dm4,pi2,dm5,n1,pi2 dm3,dm9','dm30 cd1 n3 pi9','A spark that jumps from one to the next.','Birinden ötekine atlayan kıvılcım.','The whole net is alive.','Bütün ağ canlanır.');
W('korkuluk','Straw Guard','Saman Bekçi','Field Army','Tarla Ordusu','kilim','turret','dm9 cd6 n1 du5 pi1 kb.6','dm3,du1,n1,dm4,sp.3,du1.5,n1 dm4','dm20 cd4 n4 du8 pi3 sp1.8','Stands where you put it and throws.','Koyduğun yerde durur, atar.','A field of them.','Tarla dolusu.');
W('hortum','Dust Whirl','Toz Hortumu','Great Storm','Büyük Fırtına','kurtdisi','torn','dm5.5 cd5 n1 du3.4 pi99 kb0','dm2,du.5,ar.2,n1,dm3,du.6 ar.15,n1 dm3','dm15 cd3.6 n3 du5 ar1.9','Wanders about and gathers them up.','Dolaşır, onları toplar.','It pulls in half the steppe.','Bozkırın yarısını içine çeker.');
W('yagmur','Arrow Rain','Ok Yağmuru','Black Sky','Kara Gök','okcu','rain','dm12 cd3.8 n5 kb.3','n2,dm4,ar.15,n3,dm5,cd-.5,n4 dm4','dm26 cd1.7 n20 ar1.6','Falls where they stand thickest.','En kalabalık yere yağar.','The day goes dark with arrows.','Gün oktan kararır.');
W('nara','Shepherd’s Cry','Çoban Narası','The Mountain Answers','Dağın Cevabı','tokmak','wave','dm17 cd2.9 n1 pi99 kb2.6','dm5,ar.2,cd-.3,dm6,ar.2,cd-.3,n1 dm7','dm44 cd1.8 n4 ar1.6','A shout that rolls over the nearest.','En yakındakinin üstünden geçen bir haykırış.','The echo comes from four sides.','Yankı dört yandan gelir.');
W('cirit','Javelin','Cirit','Sky Spear','Gök Mızrağı','bilegi','spear','dm26 cd2.4 n1 pi6 kb.8','dm8,pi2,n1,dm10,cd-.3,pi4,dm14','dm84 cd1.4 n3 pi99 ar1.6','One straight throw at the farthest.','En uzaktakine dümdüz bir atış.','Lightning rides on it.','Yıldırım ona binip gelir.');
W('golge','Shadow Puppet','Gölge Kuklası','The Shadow Play','Gölge Oyunu','karatas','pupp','dm15 cd1.1 n1 ar1 kb1','dm5,ar.15,cd-.15,dm6,ar.15,cd-.15,n1 dm5','dm34 cd.6 n3 ar1.4','Your shadow steps out and fights.','Gölgen perdeden çıkar, dövüşür.','The whole company is on stage.','Bütün takım sahnede.');
W('asik','Knucklebones','Aşık Kemiği','Loaded Bones','Hileli Aşık','kese','dice','dm6 cd1.7 n1 pi3 kb.7','pi1,dm2,n1,pi2,dm2,n1,pi3 dm2','dm12 cd.9 n4 pi12','Leaps from head to head. One to six times the blow.','Kafadan kafaya sıçrar. Vuruşu bir ile altı kat arası.','Always a five or a six.','Hep beş ya da altı gelir.');
W('ari','Beehive','Arı Kovanı','The Queen’s Swarm','Ana Arı','tespih','bees','dm8 cd2.6 n4 du3 pi2 kb.1','n1,dm1.5,n2,du.6,dm2,n2,n2 dm2','dm9 cd.9 n9 du4 pi6','Small, many, and cross.','Küçük, kalabalık ve öfkeli.','The queen came along.','Ana arı da geldi.');
W('kement','Lasso','Kement','The Iron Noose','Demir Kement','kurtdisi','whip','dm21 cd1.9 n1 kb-1','dm5,ar.12,n1,dm6,cd-.2,ar.15,dm10','dm46 cd1.1 n3 ar1.4','A long crack that drags them near and stuns.','Uzun bir şaklama. Çeker ve sersemletir.','It goes all the way round.','Dört dönerek dolaşır.');
W('nar','Pomegranate','Nar','A Thousand and One Seeds','Bin Bir Tane','diken','seed','dm8 cd2.4 n1 pi1 kb.4','dm2,n1,pi1,dm3,n1,dm3,n1 pi1','dm17 cd1.5 n4 pi3','Bursts, and the seeds fly.','Patlar, taneleri uçuşur.','The seeds burst as well.','Taneler de patlar.');
/* C(id, names, what it gives for each of five levels, words) */
const CHM={},CHML=[];
const C_=(id,en,tr,st,le,lt)=>{CHM[id]={id,en,tr,st,le,lt};CHML.push(id)};
C_('bilegi','Whetstone','Bileği Taşı',{mi:.1},'Harder blows','Daha sert vuruş');
C_('koruk','Bellows','Körük',{cd:.07},'Shorter rests','Daha kısa bekleyiş');
C_('koc','Ram’s Horn','Koç Boynuzu',{ar:.1},'Everything wider','Her şey daha geniş');
C_('kilim','Kilim Knot','Kilim Düğümü',{du:.1},'Everything lasts longer','Her şey daha uzun sürer');
C_('okcu','Archer’s Ring','Okçu Yüzüğü',{ps:.12},'Faster shots','Daha hızlı atışlar');
C_('tespih','Amber Beads','Kehribar Tespih',{am:.4},'More of everything thrown','Atılan her şeyden daha çok');
C_('kece','Felt Coat','Keçe Yelek',{ht:1},'Less harm from each blow','Her darbeden daha az yara');
C_('kavurma','Roast Meat','Kavurma',{hpm:.12},'More life','Daha çok can');
C_('ayran','Ayran','Ayran',{rg:.25},'Wounds close by themselves','Yaralar kendiliğinden kapanır');
C_('carik','Goat-Hide Shoes','Çarık',{mv:.07},'Faster feet','Daha hızlı ayaklar');
C_('miknatis','Lodestone','Mıknatıs Taşı',{mg:.35},'Sparks come from farther','Kıvılcımlar uzaktan gelir');
C_('tilki','Fox Tail','Tilki Kuyruğu',{lu:.12},'More luck','Daha çok şans');
C_('kese','Coin Purse','Kese',{gd:.15},'More gold','Daha çok altın');
C_('masal','Book of Tales','Masal Kitabı',{gr:.08},'Learn faster','Daha çabuk öğren');
C_('karatas','Black Pebble','Kara Taş',{cu:.1,mi:.04},'The night grows worse, and richer','Gece kötüleşir, ama bereketlenir');
C_('kul','Pinch of Ash','Bir Tutam Kül',{rv:.4},'Get up once more (at levels 3 and 5)','Bir kez daha kalk (3. ve 5. seviyede)');
C_('tokmak','Drumstick','Tokmak',{kb:.25,mi:.03},'Push them farther','Daha uzağa it');
C_('kurtdisi','Wolf Tooth','Kurt Dişi',{cr:.06},'Double blows now and then','Arada iki kat vuruş');
C_('diken','Camel Thorn','Deve Dikeni',{th:6,ht:.4},'Whoever touches you is hurt','Sana dokunanın canı yanar');
C_('kursun','Molten Lead','Kurşun',{sh:1},'Swallows a blow every so often','Arada bir darbeyi yutar');
/* The cups: what the coffee grounds show. One is read before the road, others on the way. */
const CUP={},CUPL=[];
const U=(id,en,tr,st,sp,le,lt)=>{CUP[id]={id,en,tr,st,sp,le,lt};CUPL.push(id)};
U('yol','The Road','Yol',{mv:.15,mi:.1},null,'Faster feet and harder blows.','Daha hızlı ayaklar, daha sert vuruş.');
U('kus','The Bird','Kuş',{ps:.3,am:1,mi:-.1},null,'One more of everything, a little lighter.','Her şeyden bir fazla, biraz daha hafif.');
U('balik','The Fish','Balık',{},'fish','Every eighth spark is a coin as well.','Her sekizinci kıvılcım altın da getirir.');
U('yilan','The Snake','Yılan',{},'venom','Every blow stings again a second later.','Her vuruş bir saniye sonra yeniden yakar.');
U('dag','The Mountain','Dağ',{ht:3,hp:40,mv:-.1},null,'Slow and very hard to move.','Ağır ve yerinden oynamaz.');
U('kalp','The Heart','Kalp',{rg:.8},'bread','Wounds close, and food does twice the good.','Yaralar kapanır, yemek iki kat iyi gelir.');
U('anahtar','The Key','Anahtar',{},'key','Chests hold two things more.','Sandıklardan iki şey fazla çıkar.');
U('goz','The Eye','Göz',{cr:.2},null,'One blow in five does double.','Beş vuruştan biri iki kat yakar.');
U('ay','The Moon','Ay',{},'moon','Every fifty seconds everything stands still.','Elli saniyede bir her şey durur.');
U('gunes','The Sun','Güneş',{},'sun','Every twenty seconds light bursts from you.','Yirmi saniyede bir senden ışık taşar.');
U('gemi','The Ship','Gemi',{mg:.3},'ship','Every forty seconds all sparks come to you.','Kırk saniyede bir bütün kıvılcımlar sana gelir.');
U('kapi','The Door','Kapı',{rv:1},null,'There is one more way back.','Bir dönüş yolu daha var.');
U('kilic','The Sword','Kılıç',{mi:.4,ht:-2},null,'Much harder blows, thinner skin.','Çok daha sert vuruş, daha ince deri.');
U('saat','The Hourglass','Kum Saati',{cd:.14,du:.2},null,'Shorter rests, longer work.','Kısa bekleyiş, uzun iş.');
U('kedi','The Cat','Kedi',{lu:.3,rr:4,bn:2},null,'Luck, and four more second thoughts.','Şans ve dört kez daha fikir değiştirme.');
U('kurt','The Wolf','Kurt',{},'pack','Every hundred kills harden your blows, to two fifths.','Her yüz can vuruşunu sertleştirir, beşte ikiye kadar.');
U('bos','The Empty Cup','Boş Fincan',{cu:.3,gd:.5,gr:.25},null,'A worse night, and much more to take home.','Daha kötü bir gece, eve daha çok götürülecek.');
U('cam','The Glass','Cam',{mi:1,hpm:-.5},null,'Twice the blow, half the life.','İki kat vuruş, yarı can.');
/* What gold buys at the hearth: [id, names, stat, each step, steps, first price, words] */
const UPG=[
['mi','Strength','Kuvvet','mi',.05,5,120,'Blow','Vuruş'],['hp','Life','Can','hpm',.08,5,100,'Life','Can'],['ht','Hide','Deri','ht',1,3,350,'Armour','Zırh'],['rg','Healing','Şifa','rg',.12,5,110,'Healing','İyileşme'],
['cd','Haste','Tezlik','cd',.025,3,420,'Rest','Bekleyiş'],['ar','Reach','Kulaç','ar',.05,3,220,'Size','Genişlik'],['ps','Sling Arm','Atıcı Kol','ps',.08,3,160,'Shot speed','Atış hızı'],['du','Patience','Sabır','du',.08,3,180,'Lasting','Süre'],
['am','One More','Bir Fazla','am',1,1,3500,'Number','Sayı'],['mv','Feet','Ayak','mv',.04,3,160,'Walk','Yürüyüş'],['mg','Pull','Çekim','mg',.2,3,140,'Reach for sparks','Kıvılcım çekimi'],['lu','Luck','Şans','lu',.08,3,300,'Luck','Şans'],
['gr','Wit','Akıl','gr',.03,5,240,'Learning','Öğrenme'],['gd','Greed','Tamah','gd',.1,5,150,'Gold','Altın'],['rv','Return','Dönüş','rv',1,1,2600,'Return','Dönüş'],['rr','Second Thought','Vazgeçiş','rr',1,5,240,'Reroll','Yenileme'],
['sk','Let It Go','Boş Ver','sk',1,3,90,'Skip','Geçme'],['bn','Never Again','Bir Daha Asla','bn',1,5,180,'Banish','Sürgün'],['cu','Black Night','Kara Gece','cu',.1,5,300,'Curse','Lanet']];
const upCost=(u,n)=>Math.round(u[6]*(1+n*.9)*(1+n*.12)/10)*10;
/* Goals: [prize kind, prize, what is asked, ...]. The words are made from the parts. */
const GOAL=[
['w','can','surv',0,5],['o','cups','surv','bozkir',6],['m','han','surv','bozkir',8],['m','mezar','surv','han',8],['m','kar','surv','mezar',8],['m','saz','win','bozkir'],['m','koy','surv','kar',10],['m','orman','surv','saz',10],['m','maden','surv','koy',10],
['m','hamam','win','han'],['m','tuz','surv','orman',12],['m','batik','win','kar'],['m','nar','surv','hamam',12],['m','peri','win','koy'],['m','kale','win','orman'],['m','erlik','wins',7],
['h','ozan','wl','davul'],['h','sati','kill',1000],['h','bozan','surv',0,7],['h','umaynine','wl','nazar'],['h','hamdi','gold',400],['h','tolun','evo','simsek'],['h','asya','foe','cakal',400],['h','kel','gtot',3000],['h','riza','win','han'],
['h','sitki','lvl',35],['h','ayse','surv','kar',12],['h','sahin','foe','kuzgun',600],['h','alev','wl','iz'],['h','temel','wl','ceviz'],['h','safiye','win','peri'],['h','rustem','win','maden'],['h','hatice','foe','korkuluk',500],['h','devran','win','tuz'],
['h','aybike','wl','yagmur'],['h','dursun','surv','saz',14],['h','yagiz','foe','atli',300],['h','nusret','die',8],['h','murtaza','chest',40],['h','fadime','foe','esekarisi',500],['h','kutlu','wl','kement'],['h','nargul','win','nar'],['h','salman','secret','tuz'],
['h','gullu','secret','kar'],['h','cirak','ender',1],
['w','hilal','gtot',800],['w','kurt','foe','yarasa',800],['w','semaver','bread',15],['w','tas','surv','han',10],['w','muska','lvl',25],['w','anka','evos',2],['w','iz','light',80],['w','ayna','surv','peri',8],['w','tel','surv','maden',8],['w','korkuluk','surv','koy',6],
['w','hortum','surv','tuz',8],['w','yagmur','kill',4000],['w','nara','surv','orman',8],['w','cirit','boss','alkarisi'],['w','golge','secret','koy'],['w','asik','chest',12],['w','ari','surv','nar',8],['w','kement','foe','atli',60],['w','nar','surv','nar',12],
['c','tespih','lvl',20],['c','kese','gold',250],['c','masal','evo',0],['c','karatas','boss','kapikara'],['c','kul','die',3],['c','tokmak','wl','balta'],['c','kurtdisi','foe','cakal',150],['c','diken','surv','saz',6],['c','kursun','surv','kar',6],
['u','anahtar','chest',25],['u','ay','surv','kar',16],['u','gunes','win','peri'],['u','gemi','secret','batik'],['u','kapi','secret','kale'],['u','kilic','boss','tepegoz'],['u','saat','secret','han'],['u','kurt','kill',15000],['u','bos','secret','mezar'],['u','cam','curse',2],['u','kedi','foe','karakedi',400],['u','goz','foe','kemgoz',200],
['x','hyper','boss','gulyabani'],['x','curse','wins',2],['x','daily','surv',0,10],['g',500,'dis',50],['g',1500,'dis',100],['g',1000,'evos',10],['g',3000,'evos',20],['g',1000,'wins',5],['g',4000,'wins',15],['g',800,'kill',30000],['g',2500,'kill',100000],['g',2000,'end',30],['g',1500,'curse',5],['g',600,'daily',5],['g',1000,'secret','erlik'],['g',1200,'heroes',10],['g',4000,'heroes',25]];
const FREE={h:['elif','kadir','zumre'],w:['sapan','orak','balta','nazar','tutsu','tuz','simsek','bicak','davul','ceviz'],c:['bilegi','koruk','koc','kilim','okcu','kece','kavurma','ayran','carik','miknatis','tilki'],u:['yol','kus','balik','yilan','dag','kalp'],m:['bozkir']};
