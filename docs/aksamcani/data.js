'use strict';
/* Evenbell: everything there is to build, ride, hire, meet and fear. Words stand as [English, Turkish]. */
const AGEN=[['Age of Bells','Çanlar Çağı'],['Age of Wires','Teller Çağı'],['Age of Light','Işık Çağı']];
const MATN=[['Timber','Kereste'],['Steel','Çelik'],['Alloy','Alaşım']];
/* ---- buildings. g gold, m material, tm seconds of work, need: level of the bell, jobs [role, places], inc gold a day, mt material a day, pow power, mor spirit, cap beds, up: what it becomes in the next age, key: has to be learned first ---- */
const BLD={
 cottage:{a:0,n:['Cottage','Kulübe'],d:['Beds for 4 people','4 kişilik yatak'],g:4,m:0,tm:7,cap:4,up:'flats',c:'home'},
 field:{a:0,n:['Field','Tarla'],d:['Farmers earn gold by day','Çiftçiler gündüz altın kazandırır'],g:5,m:0,tm:7,jobs:['farmer',3],inc:4.5,up:'glasshouse',c:'gold'},
 butts:{a:0,n:['Archery yard','Okçu talimhanesi'],d:['Archers hunt by day and guard by night','Okçular gündüz avlanır, gece nöbet tutar'],g:4,m:0,tm:6,jobs:['guard',6],up:'barracks',c:'war'},
 joiner:{a:0,n:["Joiner's shop",'Marangozhane'],d:['Builders raise and mend everything','Ustalar her şeyi kurar ve onarır'],g:4,m:0,tm:6,jobs:['builder',4],mt:2,up:'depot',c:'work'},
 sawpit:{a:0,n:['Sawpit','Hızar yeri'],d:['Timber every day','Her gün kereste'],g:5,m:0,tm:8,mt:8,up:'steelworks',c:'work'},
 smithy:{a:0,n:['Smithy','Demirci'],d:['Shield bearers hold the line before the wall','Kalkanlılar surun önünde hattı tutar'],g:9,m:4,tm:12,need:2,jobs:['heavy',4],up:'armoury',c:'war'},
 mill:{a:0,n:['Windmill','Yel değirmeni'],d:['Fields beside it give half as much again','Yanındaki tarlalar yarı yarıya çok verir'],g:9,m:5,tm:13,need:2,aura:['field',.5],inc:2,up:'powerhouse',c:'gold'},
 market:{a:0,n:['Market','Pazar'],d:['Gold for every 3 people each day','Her gün 3 kişi başına altın'],g:10,m:5,tm:12,need:2,lim:2,per:1,up:'arcade',c:'gold'},
 tavern:{a:0,n:['Inn','Han'],d:['Lifts spirits. One newcomer every day','Keyif verir. Her gün bir yolcu kalır'],g:9,m:5,tm:12,need:2,mor:10,wan:1,lim:2,up:'cinema',c:'life'},
 stable:{a:0,n:['Stable','Ahır'],d:['Change what you ride. Your breath lasts longer','Bineğini değiştir. Soluğun uzun sürer'],g:8,m:4,tm:10,need:2,lim:1,ride:1,up:'garage',c:'life'},
 statue:{a:0,n:['Stone of names','Adlar taşı'],d:['Spirits rise. The hushed come back faster','Keyif artar. Susturulanlar çabuk döner'],g:8,m:6,tm:10,need:3,mor:12,lim:2,up:'monument',c:'life'},
 chapel:{a:0,n:['Chime house','Çıngırak evi'],d:['Its chimes slow every foe nearby','Çıngırağı yakındaki düşmanı ağırlaştırır'],g:10,m:7,tm:14,need:2,slow:[.35,190],up:'hospital',key:1,c:'war'},
 apiary:{a:0,n:['Apiary','Arılık'],d:['Honey gold that needs no hands','El istemeyen bal altını'],g:7,m:2,tm:8,inc:3.5,lim:3,up:'bank',key:1,c:'gold'},
 fishery:{a:0,n:['Fishery','Balıkçı'],d:['Gold each day, twice as much in a flood','Her gün altın, selde iki katı'],g:6,m:2,tm:8,inc:4,lim:4,land:['reed','port'],up:'derrick',c:'gold'},
 bonfire:{a:0,n:['Great fire','Büyük ateş'],d:['Keeps the cold off the whole side','Soğuğu bütün yakadan uzak tutar'],g:5,m:3,tm:6,warm:420,mor:3,lim:6,land:['snow'],up:'radio',c:'life'},
 pigeon:{a:0,n:['Pigeon loft','Güvercinlik'],d:['Shows tonight’s foes before dusk. +1 newcomer a day','Geceki düşmanı önceden gösterir. Günde +1 yolcu'],g:7,m:3,tm:9,need:2,lim:1,scout:1,wan:1,up:'station',c:'life'},
 watch:{a:0,tw:1,n:['Watchtower','Gözcü kulesi'],d:['Two bows with a long view','Uzağı gören iki yay'],g:6,m:3,tm:9,atk:{k:'arrow',dm:4,cd:1,r:230},up:'nest',c:'war'},
 ballista:{a:0,tw:1,n:['Ballista','Balista'],d:['A bolt that goes through a whole row','Bütün sırayı delip geçen ok'],g:10,m:8,tm:13,need:3,atk:{k:'bolt',dm:16,cd:3.1,r:260,pierce:4},up:'mortar',c:'war'},
 beacon:{a:0,tw:1,n:['Beacon','İşaret ateşi'],d:['Foes in its light are slow and soft','Işığındaki düşman yavaş ve dayanıksızdır'],g:8,m:5,tm:10,need:2,lightr:200,up:'searchlight',key:1,c:'war'},

 flats:{a:1,n:['Tenement','Apartman'],d:['Beds for 8 people','8 kişilik yatak'],g:10,m:3,tm:10,cap:8,up:'pods',c:'home'},
 glasshouse:{a:1,n:['Tractor farm','Traktörlü çiftlik'],d:['Farmers earn twice what they used to','Çiftçiler eskisinin iki katını kazandırır'],g:12,m:3,tm:10,jobs:['farmer',3],inc:10,up:'skyfarm',c:'gold'},
 barracks:{a:1,n:['Barracks','Kışla'],d:['Riflemen guard the walls','Tüfekliler surları korur'],g:10,m:3,tm:9,jobs:['guard',6],up:'range',c:'war'},
 depot:{a:1,n:['Works depot','Şantiye'],d:['Builders with proper tools','Doğru dürüst aletli ustalar'],g:10,m:0,tm:8,jobs:['builder',4],mt:2,up:'hive',c:'work'},
 steelworks:{a:1,n:['Steelworks','Çelikhane'],d:['Steel every day. Needs power','Her gün çelik. Elektrik ister'],g:14,m:0,tm:12,mt:13,pow:-2,mor:-3,up:'press',c:'work'},
 armoury:{a:1,n:['Armoury','Zırhhane'],d:['Troopers hold the line before the wall','Zırhlılar surun önünde hattı tutar'],g:20,m:8,tm:14,need:2,jobs:['heavy',4],up:'exobay',c:'war'},
 powerhouse:{a:1,n:['Power house','Elektrik santrali'],d:['Power for lamps, guns and works','Lambalara, toplara, fabrikalara elektrik'],g:14,m:5,tm:12,pow:8,mor:-3,up:'fusion',c:'work'},
 arcade:{a:1,n:['Covered bazaar','Kapalıçarşı'],d:['Gold for every 2 people each day','Her gün 2 kişi başına altın'],g:20,m:8,tm:13,need:2,lim:2,per:3,pow:-1,up:'skydock',c:'gold'},
 cinema:{a:1,n:['Picture house','Sinema'],d:['Lifts spirits. Two newcomers every day','Keyif verir. Her gün iki yolcu kalır'],g:18,m:7,tm:13,need:2,mor:14,wan:2,lim:2,pow:-1,up:'holopark',c:'life'},
 garage:{a:1,n:['Garage','Garaj'],d:['Change what you ride. Your breath lasts longer','Bineğini değiştir. Soluğun uzun sürer'],g:16,m:6,tm:10,lim:1,ride:1,up:'hangar',c:'life'},
 monument:{a:1,n:['Clock square','Saat meydanı'],d:['Spirits rise. The hushed come back faster','Keyif artar. Susturulanlar çabuk döner'],g:16,m:9,tm:11,need:3,mor:15,lim:2,up:'archive',c:'life'},
 hospital:{a:1,n:['Hospital','Hastane'],d:['Nobody hushed is lost for good. Guards heal','Susturulan kimse yitmez. Nöbetçiler iyileşir'],g:22,m:8,tm:15,need:2,heal:1,lim:2,pow:-1,mor:4,up:'cradle',c:'life'},
 bank:{a:1,n:['Bank','Banka'],d:['Every dawn 8% on your gold, at most 40','Her şafak altınına %8, en çok 40'],g:24,m:8,tm:13,need:2,lim:1,rate:[.08,40],up:'vault',key:1,c:'gold'},
 factory:{a:1,n:['Factory','Fabrika'],d:['Much gold, much smoke. Needs power','Çok altın, çok duman. Elektrik ister'],g:20,m:8,tm:14,need:2,inc:16,pow:-3,mor:-7,lim:4,up:'matter',c:'gold'},
 derrick:{a:1,n:['Oil derrick','Petrol kuyusu'],d:['Gold and a little power out of the ground','Yerden altın, biraz da elektrik'],g:16,m:8,tm:13,inc:9,pow:3,mor:-2,lim:4,land:['dust','port'],up:'well',c:'gold'},
 radio:{a:1,n:['Radio mast','Radyo vericisi'],d:['Shows tonight’s foes. Two newcomers a day','Geceki düşmanı gösterir. Günde iki yolcu'],g:18,m:8,tm:12,lim:1,scout:1,wan:2,pow:-1,warm:420,up:'spire',c:'life'},
 station:{a:1,n:['Railway station','Tren garı'],d:['A goods train every noon: gold, steel or people','Her öğle yük treni: altın, çelik ya da insan'],g:24,m:12,tm:16,need:2,lim:1,train:1,up:'gatepad',c:'gold'},
 tram:{a:1,n:['Tram stop','Tramvay durağı'],d:['Ride at once to any other stop or to the bell','Başka durağa ya da çana bir anda git'],g:10,m:5,tm:8,hop:1,lim:4,pow:-1,up:'gate',key:1,c:'life'},
 nest:{a:1,tw:1,n:['Machine gun nest','Makineli yuvası'],d:['Never stops firing','Hiç susmaz'],g:16,m:7,tm:10,atk:{k:'mg',dm:3.4,cd:.24,r:210},up:'beam',c:'war'},
 mortar:{a:1,tw:1,n:['Mortar pit','Havan mevzisi'],d:['Shells that burst among the crowd','Kalabalığın ortasında patlayan mermi'],g:22,m:12,tm:13,need:2,atk:{k:'shell',dm:20,cd:3.3,r:330,aoe:38,min:70},up:'lance',c:'war'},
 searchlight:{a:1,tw:1,n:['Searchlight','Projektör'],d:['Foes in its beam are slow and soft','Işığındaki düşman yavaş ve dayanıksızdır'],g:16,m:7,tm:10,lightr:280,pow:-1,up:'dome',key:1,c:'war'},

 pods:{a:2,n:['Habitat stack','Yaşam kulesi'],d:['Beds for 14 people','14 kişilik yatak'],g:24,m:6,tm:10,cap:14,pow:-1,c:'home'},
 skyfarm:{a:2,n:['Sky farm','Gök tarlası'],d:['Floors of green under violet lamps','Mor lambalar altında kat kat yeşil'],g:28,m:6,tm:10,jobs:['farmer',3],inc:22,pow:-1,c:'gold'},
 range:{a:2,n:['Ranger hall','Korucu ocağı'],d:['Rangers with beam bows','Işın yaylı korucular'],g:22,m:6,tm:9,jobs:['guard',6],c:'war'},
 hive:{a:2,n:['Drone hive','Dron kovanı'],d:['Drones build and mend, by night as well','Dronlar gece de kurar ve onarır'],g:22,m:0,tm:8,jobs:['builder',4],mt:4,pow:-1,c:'work'},
 press:{a:2,n:['Matter press','Madde presi'],d:['Alloy every day. Needs power','Her gün alaşım. Elektrik ister'],g:30,m:0,tm:11,mt:22,pow:-3,c:'work'},
 exobay:{a:2,n:['Exo bay','Dışiskelet atölyesi'],d:['Walking armour for the front line','Ön hat için yürüyen zırh'],g:44,m:14,tm:14,need:2,jobs:['heavy',4],pow:-1,c:'war'},
 fusion:{a:2,n:['Small sun','Küçük güneş'],d:['A great deal of power','Bol bol elektrik'],g:34,m:12,tm:14,pow:18,c:'work'},
 skydock:{a:2,n:['Sky dock','Gök iskelesi'],d:['Traders from above: gold for every 2 people','Yukarıdan gelen tüccarlar: 2 kişi başına altın'],g:44,m:14,tm:14,need:2,lim:2,per:6,pow:-2,c:'gold'},
 holopark:{a:2,n:['Dream park','Düş parkı'],d:['Lifts spirits. Three newcomers every day','Keyif verir. Her gün üç yolcu kalır'],g:38,m:12,tm:13,need:2,mor:18,wan:3,lim:2,pow:-2,c:'life'},
 hangar:{a:2,n:['Hangar','Hangar'],d:['Change what you ride. Your breath lasts longer','Bineğini değiştir. Soluğun uzun sürer'],g:34,m:10,tm:10,lim:1,ride:1,pow:-1,c:'life'},
 archive:{a:2,n:['Hall of voices','Sesler arşivi'],d:['Spirits rise. The hushed come back faster','Keyif artar. Susturulanlar çabuk döner'],g:34,m:14,tm:12,need:3,mor:20,lim:2,pow:-1,c:'life'},
 cradle:{a:2,n:['Mending dome','Şifa kubbesi'],d:['Nobody is lost for good. Everyone heals','Kimse yitmez. Herkes iyileşir'],g:46,m:14,tm:14,need:2,heal:2,lim:2,pow:-2,mor:6,c:'life'},
 vault:{a:2,n:['Light vault','Işık kasası'],d:['Every dawn 10% on your gold, at most 110','Her şafak altınına %10, en çok 110'],g:50,m:14,tm:13,need:2,lim:1,rate:[.1,110],pow:-1,key:1,c:'gold'},
 matter:{a:2,n:['Silent foundry','Sessiz dökümhane'],d:['Gold without smoke. Hungry for power','Dumansız altın. Elektriğe aç'],g:44,m:14,tm:14,need:2,inc:36,pow:-5,mor:-3,lim:4,c:'gold'},
 well:{a:2,n:['Deep well','Derin kuyu'],d:['Draws gold from the warm deep','Sıcak derinden altın çeker'],g:38,m:12,tm:12,inc:20,pow:4,lim:4,land:['dust','port','sky'],c:'gold'},
 spire:{a:2,n:['Signal spire','İşaret kulesi'],d:['Shows tonight’s foes. Three newcomers a day','Geceki düşmanı gösterir. Günde üç yolcu'],g:38,m:12,tm:12,lim:1,scout:1,wan:3,pow:-1,warm:600,c:'life'},
 gatepad:{a:2,n:['Cargo gate','Yük kapısı'],d:['A delivery every noon: gold, alloy or people','Her öğle teslimat: altın, alaşım ya da insan'],g:50,m:16,tm:15,need:2,lim:1,train:1,pow:-2,c:'gold'},
 gate:{a:2,n:['Step gate','Adım kapısı'],d:['Step at once to any other gate or to the bell','Başka kapıya ya da çana bir adımda geç'],g:22,m:8,tm:8,hop:1,lim:4,pow:-1,key:1,c:'life'},
 steward:{a:2,n:['Steward mind','Kâhya akıl'],d:['Hires, collects and repairs by itself','İşe alır, toplar, onarır; kendiliğinden'],g:55,m:18,tm:16,need:3,lim:1,auto:1,pow:-3,key:1,c:'work'},
 beam:{a:2,tw:1,n:['Beam tower','Işın kulesi'],d:['A thin line that burns without a pause','Durmadan yakan ince bir çizgi'],g:36,m:12,tm:11,atk:{k:'beam',dm:3.6,cd:.12,r:250},pow:-1,c:'war'},
 lance:{a:2,tw:1,n:['Sky lance','Gök mızrağı'],d:['One shot through everything in its way','Önündeki her şeyi delen tek atış'],g:48,m:18,tm:14,need:2,atk:{k:'rail',dm:80,cd:4.2,r:380,pierce:9},pow:-2,c:'war'},
 arc:{a:2,tw:1,n:['Arc coil','Ark bobini'],d:['Lightning that leaps from foe to foe','Düşmandan düşmana sıçrayan yıldırım'],g:42,m:15,tm:12,atk:{k:'arc',dm:15,cd:1.3,r:200,chain:5},pow:-2,c:'war'},
 dome:{a:2,tw:1,n:['Shield dome','Kalkan kubbesi'],d:['Walls nearby mend themselves. Foes are soft','Yakındaki surlar kendini onarır. Düşman dayanıksızdır'],g:44,m:15,tm:12,lightr:240,mend:7,pow:-2,key:1,c:'war'}
};
for(const k in BLD)BLD[k].id=k;
const AGEB=a=>Object.values(BLD).filter(b=>b.a===a);
/* ---- walls: six rings of ground, three walls to an age ---- */
const RING=[185,455,735,1030,1340];
const WALLN=[[['Palisade','Kazık çit'],['Timber wall','Ahşap sur'],['Stone wall','Taş sur']],[['Brick wall','Tuğla sur'],['Concrete wall','Beton sur'],['Steel wall','Çelik sur']],[['Alloy wall','Alaşım sur'],['Mirror wall','Ayna sur'],['Light wall','Işık sur']]];
const WALLHP=[[70,160,330],[300,560,950],[850,1500,2600]],WALLC=[[[3,0],[6,4],[11,9]],[[10,3],[18,8],[30,15]],[[26,6],[44,14],[70,26]]];
const BELLC=[[0,0],[12,0],[24,9],[42,20]],BELLHP=[220,380,600,900];
const BELLN=[[['Campfire bell','Ocakbaşı çanı'],['Village bell','Köy çanı'],['Town bell','Kasaba çanı'],['Great bell','Ulu çan']],[['Works siren','Fabrika düdüğü'],['Clock hall','Saat konağı'],['City hall','Belediye sarayı'],['Capitol tower','Hükümet kulesi']],[['Signal node','İşaret düğümü'],['Light court','Işık avlusu'],['Sky palace','Gök sarayı'],['Crown array','Taç dizisi']]];
/* ---- who fights and works, by age ---- */
const ROLE={idle:['Waiting','Bekleyen'],builder:['Builders','Ustalar'],farmer:['Farmers','Çiftçiler'],guard:['Guards','Nöbetçiler'],heavy:['Front line','Ön hat'],lost:['Hushed','Susturulan']};
const GUARD=[{n:['Archer','Okçu'],dm:3.2,cd:1.5,r:155,hp:12,c:2},{n:['Rifleman','Tüfekli'],dm:8,cd:1.5,r:185,hp:26,c:5},{n:['Ranger','Korucu'],dm:17,cd:1.3,r:205,hp:52,c:11}];
const HEAVY=[{n:['Shield bearer','Kalkanlı'],dm:5,cd:1,hp:42,c:4},{n:['Trooper','Zırhlı'],dm:13,cd:.9,hp:95,c:10},{n:['Exo walker','Dışiskelet'],dm:30,cd:.9,hp:210,c:22}];
const HIREC={builder:[2,5,11],farmer:[2,5,11]};
/* ---- the Hush. w: how much of a night one takes, kind walk/fly/dig, mask of looks g ---- */
const FOE={
 hush:{a:0,n:['Hush','Suskun'],d:['The first and the most. They want every voice.','İlk ve en kalabalık olanlar. Her sesi isterler.'],hp:9,sp:27,dm:3,cd:1.1,w:1},
 mote:{a:0,n:['Mote','Zerre'],d:['Small, quick, steals the gold lying about.','Küçük, hızlı; ortadaki altını çalar.'],hp:5,sp:52,dm:1,cd:1,w:.8,thief:1,fly:10},
 lurch:{a:0,n:['Lurcher','Hantal'],d:['Slow, heavy, and bad for walls.','Yavaş, ağır; surların düşmanı.'],hp:70,sp:16,dm:14,cd:1.7,w:5},
 moth:{a:0,n:['Grey moth','Boz pervane'],d:['Flies over walls and hushes whoever it touches.','Surun üstünden uçar, dokunduğunu susturur.'],hp:12,sp:38,dm:4,cd:1.4,w:2,fly:46},
 burrow:{a:0,n:['Burrower','Kazıcı'],d:['Goes under the first wall it meets.','Karşısına çıkan ilk surun altından geçer.'],hp:24,sp:24,dm:5,cd:1.1,w:2.5,dig:1},
 spitter:{a:0,n:['Spitter','Tüküren'],d:['Throws silence from a distance.','Uzaktan sessizlik fırlatır.'],hp:16,sp:22,dm:5,cd:2.2,w:2.2,rng:110},
 drummer:{a:0,n:['Mute drummer','Dilsiz davulcu'],d:['Others run to a beat nobody hears.','Kimsenin duymadığı vuruşla ötekiler koşar.'],hp:38,sp:22,dm:3,cd:1.3,w:3.5,haste:130},
 bloat:{a:0,n:['Bloat','Şişkin'],d:['Bursts against the wall.','Sura dayanınca patlar.'],hp:20,sp:30,dm:34,cd:.3,w:2.6,boom:34},
 statik:{a:1,n:['Static','Cızırtı'],d:['Guns and lamps near it fall silent.','Yanında toplar ve lambalar susar.'],hp:42,sp:27,dm:7,cd:1.1,w:2.2,jam:120},
 scrap:{a:1,n:['Scrapper','Hurdacı'],d:['Plated. Small shots bounce off.','Zırhlı. Küçük mermiler seker.'],hp:85,sp:21,dm:14,cd:1.3,w:3,arm:4},
 siren:{a:1,n:['Siren','Çağıran'],d:['Calls guards out from behind the wall.','Nöbetçileri surun arkasından çağırır.'],hp:50,sp:22,dm:6,cd:1.5,w:3.2,lure:170},
 hauler:{a:1,n:['Hauler','Taşıyıcı'],d:['Breaks open and lets five more out.','Kırılınca içinden beş tane daha çıkar.'],hp:150,sp:17,dm:20,cd:1.7,w:7,spawn:['hush',5]},
 zeppel:{a:1,n:['Grey balloon','Boz balon'],d:['Drops silence on the town from above.','Kasabaya yukarıdan sessizlik bırakır.'],hp:90,sp:20,dm:26,cd:2.6,w:6,fly:92,bomb:1},
 tar:{a:1,n:['Tarman','Katran'],d:['Leaves a pool that holds your people.','İnsanlarını tutan bir gölcük bırakır.'],hp:60,sp:24,dm:9,cd:1.1,w:2.6,pool:1},
 glitch:{a:2,n:['Glitch','Kırpık'],d:['Is suddenly somewhere else.','Birden başka yerdedir.'],hp:95,sp:30,dm:16,cd:1,w:2.6,blink:1},
 nul:{a:2,n:['Null','Boşluk'],d:['Lights go out around it.','Çevresinde ışıklar söner.'],hp:160,sp:22,dm:18,cd:1.4,w:4,jam:160,dark:1},
 mirror:{a:2,n:['Mirror','Ayna'],d:['Sends every third shot back.','Her üç atıştan birini geri yollar.'],hp:140,sp:25,dm:18,cd:1.1,w:3.6,reflect:3},
 swarm:{a:2,n:['Swarm','Sürü'],d:['Many small ones that count as one.','Bir sayılan pek çok küçük.'],hp:60,sp:48,dm:9,cd:.6,w:1.8,fly:26},
 phantom:{a:2,n:['Phantom','Hayal'],d:['Cannot be seen until light falls on it.','Üstüne ışık düşene dek görünmez.'],hp:110,sp:30,dm:22,cd:1.1,w:3.4,veil:1},
 colossus:{a:2,n:['Colossus','Dev'],d:['A whole street of silence on two legs.','İki ayaklı koca bir sokak sessizlik.'],hp:900,sp:13,dm:110,cd:2.1,w:16}
};
/* ---- the nine leaders ---- */
const BOSS={
 ashen:{n:['The Ashen Ringer','Küllü Zangoç'],d:['It rang this bell before you. It wants it back.','Bu çanı senden önce o çalardı. Geri istiyor.'],hp:520,sp:12,dm:30,cd:1.9,ab:'summon',abT:9,s:['hush',3]},
 toad:{n:['Old Mother Mire','Batak Ana'],d:['The flood is her breath.','Sel, onun soluğudur.'],hp:900,sp:20,dm:45,cd:2.1,ab:'leap',abT:7},
 stag:{n:['The Hollow Stag','Kovuk Geyik'],d:['Winter walks on four legs.','Kış dört ayak üstünde yürür.'],hp:1300,sp:22,dm:50,cd:1.6,ab:'frost',abT:8},
 train:{n:['The Last Express','Son Ekspres'],d:['It left a hundred years ago and never arrived.','Yüz yıl önce kalktı, hiç varmadı.'],hp:2300,sp:52,dm:150,cd:2.4,ab:'train',abT:6,s:['scrap',2]},
 widow:{n:['The Iron Widow','Demir Dul'],d:['A ship without a crew, and every gun is loaded.','Mürettebatsız bir gemi; topların hepsi dolu.'],hp:3300,sp:16,dm:60,cd:2.3,ab:'ship',abT:11,s:['tar',3],water:1},
 worm:{n:['The Dune Mother','Kum Ana'],d:['The desert turns over in its sleep.','Çöl uykusunda dönüyor.'],hp:4300,sp:26,dm:120,cd:2,ab:'burrow',abT:9},
 choir:{n:['The Choir','Koro'],d:['Three mouths that share one silence.','Tek sessizliği paylaşan üç ağız.'],hp:3100,sp:14,dm:80,cd:1.6,ab:'choir',abT:10,s:['glitch',2],fly:30},
 queen:{n:['The Mirror Queen','Ayna Kraliçe'],d:['She wears your face, and wears it better.','Senin yüzünü takmış; sende durduğundan iyi duruyor.'],hp:8800,sp:18,dm:130,cd:1.3,ab:'mirror',abT:10},
 king:{n:['The First Crown','İlk Taç'],d:['The one who struck the names out of the book.','Adları defterden silen kişi.'],hp:14000,sp:11,dm:220,cd:2,ab:'king',abT:8,s:['phantom',2]}
};
/* ---- what one rides ---- */
const MOUNT={
 horse:{a:0,n:['Chestnut horse','Doru at'],d:['Steady and willing','Uysal ve gönüllü'],sp:66,ga:138,st:7,ab:'dash',cd:9},
 buffalo:{a:0,n:['Water buffalo','Manda'],d:['Charges through foes. Floods do not slow it','Düşmanı yarıp geçer. Sel onu yavaşlatmaz'],sp:60,ga:112,st:12,ab:'charge',cd:14,wade:1,dm:18},
 ram:{a:0,n:['Great ram','Koca koç'],d:['Snow is nothing to it. Its leap shakes the ground','Kara aldırmaz. Sıçrayınca yer sarsılır'],sp:68,ga:132,st:9,ab:'stomp',cd:13,dm:14},
 cycle:{a:1,n:['Motorcycle','Motosiklet'],d:['The fastest thing on the road','Yolun en hızlısı'],sp:86,ga:205,st:8,ab:'dash',cd:7},
 truck:{a:1,n:['Supply truck','İkmal kamyonu'],d:['Drops a crate that arms the guards nearby','Yakındaki nöbetçileri donatan sandık bırakır'],sp:78,ga:150,st:16,ab:'crate',cd:30},
 camel:{a:1,n:['Racing camel','Yarış devesi'],d:['Never tires. Sand is its home','Hiç yorulmaz. Kum onun evi'],sp:80,ga:160,st:60,ab:'dash',cd:12},
 strider:{a:2,n:['Strider','Uzunbacak'],d:['Steps over foes and on them','Düşmanın üstünden geçer, üstüne de basar'],sp:88,ga:190,st:12,ab:'stomp',cd:10,dm:70},
 beetle:{a:2,n:['Lantern beetle','Fener böceği'],d:['Its light slows every foe around you','Işığı çevrendeki her düşmanı ağırlaştırır'],sp:84,ga:180,st:14,ab:'flare',cd:13,dm:25,light:150},
 glider:{a:2,n:['Glider','Süzülgen'],d:['Hardly touches the ground','Yere hemen hiç değmez'],sp:105,ga:250,st:11,ab:'dash',cd:6}
};
/* ---- who may ride beside you (three at a time) ---- */
const MATE={
 durdane:{n:['Dürdane','Dürdane'],w:['bell founder','çan ustası'],mod:{wallhp:.2,bellhp:.3}},
 riza:{n:['Rıza','Rıza'],w:['ferryman','kayıkçı'],mod:{wan:1,hunt:.25}},
 yeko:{n:['Yeko','Yeko'],w:['keeper of wolves','kurt bakıcısı'],mod:{rdmg:.3},fight:{k:'wolf',dm:9,cd:1,r:90}},
 makbule:{n:['Makbule','Makbule'],w:['engineer','mühendis'],mod:{build:.4,tower:.15}},
 firuze:{n:['Captain Firuze','Kaptan Firuze'],w:['gunner','topçu'],mod:{bossd:.25},fight:{k:'pistol',dm:22,cd:1.4,r:190}},
 nuri:{n:['Nuri','Nuri'],w:['oil finder','petrol arayıcısı'],mod:{mat:.5,inc:.15}},
 k7:{n:['K-7','K-7'],w:['tram conductor','tramvay biletçisi'],mod:{mend:3,pow:4}},
 lal:{n:['Lâl','Lâl'],w:['sky pilot','gök pilotu'],mod:{gspd:.15},fight:{k:'strafe',dm:55,cd:9,r:320}},
 child:{n:['The Child','Çocuk'],w:['who has no name','adı olmayan'],mod:{foespd:-.12,mor:10}}
};
/* ---- numbers that can be changed by edicts, seals, heirs and friends; how they are said ---- */
const MODN={gdmg:['Guard damage','Nöbetçi hasarı'],grate:['Guard fire rate','Nöbetçi atış hızı'],gr:['Guard range','Nöbetçi menzili'],hhp:['Front line health','Ön hat canı'],hdmg:['Front line damage','Ön hat hasarı'],farm:['Farm income','Tarla geliri'],hunt:['Hunting income','Av geliri'],inc:['Workshop income','İşlik geliri'],trade:['Market income','Pazar geliri'],mat:['Material made','Malzeme üretimi'],wallhp:['Wall strength','Sur dayanımı'],bellhp:['Bell strength','Çan dayanımı'],build:['Building speed','Yapım hızı'],cost:['Building cost','Yapı bedeli'],hire:['Hiring cost','İşe alma bedeli'],tower:['Tower damage','Kule hasarı'],tr:['Tower range','Kule menzili'],speed:['Riding speed','Binek hızı'],stam:['Breath','Soluk'],wan:['Newcomers a day','Günlük yolcu'],mor:['Spirits','Keyif'],foehp:['Foe health','Düşman canı'],foespd:['Foe speed','Düşman hızı'],foen:['Foe numbers','Düşman sayısı'],loot:['Gold per foe','Düşman başına altın'],rdmg:['Your own strikes','Kendi vuruşların'],gspd:['People’s walking speed','Halkın yürüyüş hızı'],cap:['Beds','Yatak'],pow:['Power','Elektrik'],mend:['Walls mend by themselves','Surlar kendini onarır'],bossd:['Damage to leaders','Reislere hasar'],horn:['Hand bell wait','El çanı beklemesi'],luck:['Travellers on the road','Yoldaki yolcular'],night:['Length of night','Gecenin uzunluğu'],start:['Starting gold','Başlangıç altını'],up:['Upgrade cost','Yükseltme bedeli']};
const FLAT={wan:1,mor:1,cap:1,pow:1,mend:1,start:1},BADUP={cost:1,hire:1,foehp:1,foespd:1,foen:1,horn:1,night:1,up:1};
/* ---- edicts: three are laid before you every third dawn. a: from which age, x: only one of these ---- */
const EDICT=[
 {id:'volley',n:['Volley drill','Yaylım talimi'],m:{grate:.2}},{id:'longbow',n:['Long arms','Uzun menzil'],m:{gr:.2}},{id:'sharp',n:['Whetstones','Bileği taşları'],m:{gdmg:.22}},{id:'shields',n:['Broad shields','Geniş kalkanlar'],m:{hhp:.4}},{id:'heavy',n:['Two-handed','Çift elle'],m:{hdmg:.4}},
 {id:'harvest',n:['Third harvest','Üçüncü ürün'],m:{farm:.3}},{id:'forest',n:['Forest rights','Orman hakkı'],m:{hunt:.5}},{id:'guild',n:['Open guilds','Açık loncalar'],m:{inc:.25}},{id:'fair',n:['Weekly fair','Haftalık panayır'],m:{trade:.5}},{id:'axes',n:['Night shift','Gece vardiyası'],m:{mat:.5,mor:-4}},
 {id:'mortarmix',n:['Roman mortar','Horasan harcı'],m:{wallhp:.3}},{id:'plumb',n:['Plumb line','Çekül'],m:{build:.5}},{id:'levy',n:['Common labour','İmece'],m:{cost:-.15}},{id:'bread',n:['Bread and a bed','Ekmek ve yatak'],m:{wan:1,cap:2}},{id:'towers',n:['Towers first','Önce kuleler'],m:{tower:.3}},{id:'lens',n:['Ground glass','Yontma cam'],m:{tr:.15,tower:.1}},
 {id:'road',n:['Paved road','Kaldırım yol'],m:{speed:.15,gspd:.15}},{id:'lungs',n:['Good lungs','Sağlam ciğer'],m:{stam:.6}},{id:'songs',n:['Songs at work','İş türküleri'],m:{mor:12}},{id:'bounty',n:['Bounty','Ödül'],m:{loot:.6}},{id:'fist',n:['Lead from the front','Başı sen çek'],m:{rdmg:.8}},{id:'bellrope',n:['New bell rope','Yeni çan ipi'],m:{horn:-.35}},{id:'watchfires',n:['Watch fires','Nöbet ateşleri'],m:{foespd:-.1}},{id:'open',n:['Open gates','Açık kapılar'],m:{wan:2,foen:.08}},{id:'short',n:['Short nights','Kısa geceler'],m:{night:-.15}},
 {id:'austere',n:['Lean years','Kıtlık düzeni'],m:{cost:-.25,mor:-8}},{id:'warfoot',n:['War footing','Seferberlik'],m:{gdmg:.35,hdmg:.35,farm:-.15}},{id:'glory',n:['Walls of pride','Gurur surları'],m:{wallhp:.5,build:-.15}},{id:'toll',n:['Road toll','Yol parası'],m:{trade:.8,wan:-1}},{id:'dare',n:['Dare the dark','Karanlığa meydan'],m:{foen:.2,loot:1.4}},
 {id:'grid',a:1,n:['Ring main','Halka şebeke'],m:{pow:6}},{id:'line',a:1,n:['Assembly line','Yürüyen bant'],m:{inc:.4,mor:-5}},{id:'union',a:1,n:['Eight hour day','Sekiz saatlik iş günü'],m:{mor:16,inc:-.08}},{id:'rebar',a:1,n:['Steel in the concrete','Betonda demir'],m:{wallhp:.35,mend:2}},{id:'tracer',a:1,n:['Tracer rounds','İzli mermi'],m:{grate:.25,tower:.1}},{id:'credit',a:1,n:['Easy credit','Kolay kredi'],m:{up:-.25}},
 {id:'superc',a:2,n:['Cold wires','Soğuk teller'],m:{pow:12}},{id:'self',a:2,n:['Living alloy','Canlı alaşım'],m:{mend:7}},{id:'focus',a:2,n:['Focused light','Odaklı ışık'],m:{tower:.45}},{id:'lowg',a:2,n:['Light boots','Hafif çizmeler'],m:{gspd:.35,speed:.15}},{id:'echo',a:2,n:['Echo rounds','Yankı atışı'],m:{gdmg:.3,bossd:.2}}
];
/* ---- seals: what lasts for good. [id, branch, price, name, mods, needs] ---- */
const SEAL=[
 ['g1',0,2,['Steady hands','Sakin eller'],{gdmg:.1}],['g2',0,4,['Quick hands','Çabuk eller'],{grate:.12},'g1'],['g3',0,7,['Veterans','Gazi nöbetçiler'],{gdmg:.15,hhp:.2},'g2'],['g4',0,11,['Giant slayers','Dev avcıları'],{bossd:.3},'g3'],
 ['w1',1,2,['Good foundations','Sağlam temel'],{wallhp:.12}],['w2',1,4,['Tower lore','Kule bilgisi'],{tower:.15},'w1'],['w3',1,7,['Old bronze','Eski tunç'],{bellhp:.4,mend:1},'w2'],['w4',1,11,['Long watch','Uzun nöbet'],{tr:.15,tower:.15},'w3'],
 ['e1',2,2,['Seed corn','Tohumluk'],{farm:.12}],['e2',2,3,['Saved gold','Birikmiş altın'],{start:10},'e1'],['e3',2,6,['Fair weights','Doğru terazi'],{inc:.15,trade:.2},'e2'],['e4',2,10,['Thrift','Tutumluluk'],{cost:-.1,up:-.1},'e3'],
 ['p1',3,2,['Known by name','Adıyla bilinen'],{mor:6}],['p2',3,4,['Word of mouth','Ağızdan ağıza'],{wan:1},'p1'],['p3',3,6,['Room for one more','Birine daha yer'],{cap:4},'p2'],['p4',3,10,['Many hands','Çok el'],{build:.35,mat:.25},'p3'],
 ['r1',4,2,['Firm seat','Sıkı oturuş'],{stam:.3}],['r2',4,4,['Heavy bell','Ağır el çanı'],{rdmg:.6,horn:-.2},'r1'],['r3',4,6,['Wind at your back','Arkadan esen rüzgâr'],{speed:.12},'r2'],['r4',4,10,['Crown of all','Herkesin tacı'],{foehp:-.06,loot:.3},'r3']
];
const BRANCH=[['Guards','Nöbetçiler'],['Walls','Surlar'],['Harvest','Hasat'],['People','Halk'],['Ruler','Hükümdar']];
/* ---- heirs: one of three is chosen when an age ends ---- */
const HEIR=[
 {id:'hunter',n:['the Hunter','Avcı'],m:{gr:.12,hunt:.6}},{id:'mason',n:['the Mason','Duvarcı'],m:{wallhp:.25,build:.25}},{id:'miser',n:['the Careful','Hesaplı'],m:{cost:-.12,loot:.3}},{id:'kind',n:['the Kind','Merhametli'],m:{mor:12,wan:1}},{id:'rider',n:['the Rider','Süvari'],m:{speed:.15,stam:.5,rdmg:.5}},{id:'general',n:['the General','Komutan'],m:{gdmg:.15,hdmg:.25,hire:-.2}},{id:'smith',n:['the Smith','Demirci'],m:{tower:.25,mat:.3}},{id:'trader',n:['the Trader','Tüccar'],m:{trade:.6,inc:.15}},{id:'singer',n:['the Singer','Türkücü'],m:{horn:-.4,foespd:-.06,mor:6}}
];
const HEIRN=[['Selvi','Aras','Nazende','Tuna','Feride','Kutlu'],['Mercan','Cevdet','Leman','Refik','Suat','Handan'],['Ilgın','Rüya','Atlas','Umay','Deniz','Evren']];
/* ---- the lands. goals are done in their order; marks: what stands along the road ---- */
const LAND=[
 {id:'meadow',a:0,n:['Meadowmere','Çayırbaşı'],d:['Soft hills, old woods, and the first bell.','Yumuşak tepeler, eski ormanlar ve ilk çan.'],rule:['Only one side is open at first. The other wakes on the fourth night.','Başta yalnız bir yaka açık. Öteki dördüncü gece uyanır.'],hw:1900,foes:['hush',5,'mote',2,'lurch',1],late:4,boss:'ashen',base:4,grow:1.0,start:{gold:14,idle:2,builder:1,guard:1},
  goal:[{k:'pop',n:6},{k:'wall',n:2},{k:'build',b:'field',n:1},{k:'town',n:2},{k:'build',b:'watch',n:2},{k:'close',n:1},{k:'town',n:3},{k:'boss'}],marks:[['stele',-430],['chest',560],['mate:durdane',-900],['well',820],['teach:apiary',-1180],['spring',1240],['ruin',-1540],['stele',1560]],pal:0},
 {id:'reed',a:0,n:['Reedwater','Sazlık'],d:['Half land, half river, and nobody agrees which half.','Yarısı kara, yarısı ırmak; hangi yarısı, kimse anlaşamaz.'],rule:['Every third day the river rises: fields drown, nets are full.','Her üçüncü gün ırmak yükselir: tarlalar boğulur, ağlar dolar.'],hw:2000,foes:['hush',5,'mote',2,'spitter',2,'burrow',1.5,'lurch',1],boss:'toad',base:5.2,grow:1.3,start:{gold:18,idle:2,builder:1,guard:2},
  goal:[{k:'build',b:'fishery',n:2},{k:'wall',n:2},{k:'town',n:2},{k:'site',s:'ferry',n:1},{k:'build',b:'tavern',n:1},{k:'pop',n:20},{k:'close',n:1},{k:'town',n:3},{k:'boss'}],marks:[['ferry',-640],['mate:riza',-1080],['mount:buffalo',980],['stele',540],['teach:chapel',1350],['chest',-1420],['well',-420],['ruin',1620]],pal:1},
 {id:'snow',a:0,n:['Whitefell','Akdoruk'],d:['The bell sounds furthest over snow.','Çanın sesi en uzağa karda gider.'],rule:['Away from a great fire guards shoot slowly. Fields sleep, game is plenty.','Büyük ateşten uzakta nöbetçi yavaş atar. Tarlalar uyur, av boldur.'],hw:2150,foes:['hush',4,'moth',2.5,'lurch',1.6,'bloat',1.5,'drummer',1,'spitter',1],boss:'stag',base:6.5,grow:1.45,start:{gold:22,idle:3,builder:2,guard:2},
  goal:[{k:'build',b:'bonfire',n:2},{k:'town',n:2},{k:'site',s:'pyre',n:2},{k:'build',b:'smithy',n:1},{k:'site',s:'pyre',n:5},{k:'close',n:1},{k:'town',n:4},{k:'boss'}],marks:[['pyre',-560],['pyre',620],['pyre',-1120],['pyre',1180],['pyre',-1650],['mate:yeko',-1400],['mount:ram',1500],['teach:beacon',880],['stele',-860],['chest',1760],['ruin',-1880]],pal:2},
 {id:'copper',a:1,n:['Copperline','Bakırhat'],d:['A century later the road has rails on it.','Yüz yıl sonra yolun üstünde raylar var.'],rule:['Lay the line across the land and trains will run. So will the last one.','Hattı baştan başa döşe, trenler işlesin. Sonuncusu da gelir.'],hw:2200,foes:['hush',5,'statik',2,'scrap',2,'burrow',1.5,'bloat',1.5,'mote',1],boss:'train',base:9,grow:2.1,start:{gold:60,idle:4,builder:2,guard:3},
  goal:[{k:'build',b:'powerhouse',n:1},{k:'site',s:'rail',n:2},{k:'town',n:2},{k:'build',b:'station',n:1},{k:'site',s:'rail',n:6},{k:'build',b:'mortar',n:2},{k:'close',n:1},{k:'town',n:3},{k:'boss'}],marks:[['rail',-390],['rail',390],['rail',-860],['rail',860],['rail',-1480],['rail',1480],['mate:makbule',-1180],['mount:cycle',1180],['teach:tram',-1700],['stele',1700],['chest',-600],['ruin',1950]],pal:3},
 {id:'port',a:1,n:['Smokeport','Dumanlı Liman'],d:['Cranes, gulls, and a tide that carries more than ships.','Vinçler, martılar ve gemiden fazlasını getiren bir gelgit.'],rule:['Boats land inside your walls. Low spirits bring strikes.','Kayıklar surların içine çıkar. Keyif düşerse grev olur.'],hw:2150,foes:['hush',5,'tar',2,'scrap',1.6,'siren',1.4,'zeppel',.9,'statik',1],boss:'widow',raid:1,base:11,grow:2.7,start:{gold:75,idle:4,builder:2,guard:4},
  goal:[{k:'build',b:'factory',n:2},{k:'build',b:'cinema',n:1},{k:'site',s:'gun',n:2},{k:'town',n:3},{k:'pop',n:40},{k:'build',b:'hospital',n:1},{k:'close',n:1},{k:'site',s:'gun',n:4},{k:'boss'}],marks:[['gun',-330],['gun',330],['gun',-890],['gun',890],['mate:firuze',1250],['mount:truck',-1250],['teach:bank',1560],['stele',-1600],['chest',1820],['ruin',-1900]],pal:4},
 {id:'dust',a:1,n:['Dustbowl','Tozluk'],d:['Under the sand there is money. Under the money, something asleep.','Kumun altında para var. Paranın altında uyuyan bir şey.'],rule:['Sandstorms blind towers. Oil pays for everything.','Kum fırtınası kuleleri köreltir. Her şeyin parasını petrol öder.'],hw:2300,foes:['hush',4,'scrap',2,'burrow',2.5,'hauler',.8,'statik',1.5,'zeppel',.8],boss:'worm',base:12,grow:3.1,start:{gold:90,idle:5,builder:2,guard:4},
  goal:[{k:'build',b:'derrick',n:2},{k:'town',n:2},{k:'site',s:'thump',n:1},{k:'build',b:'armoury',n:1},{k:'wall',n:6},{k:'site',s:'thump',n:3},{k:'close',n:1},{k:'town',n:4},{k:'boss'}],marks:[['thump',-700],['thump',760],['thump',-1560],['mate:nuri',1120],['mount:camel',-1050],['teach:searchlight',1500],['oasis',-1300],['stele',560],['chest',-1850],['ruin',2020]],pal:5},
 {id:'neon',a:2,n:['Neon Terraces','Işık Teraslar'],d:['The road is glass now, and it hums.','Yol artık cam ve uğulduyor.'],rule:['The night eats power. When the lamps fail, towers fail.','Gece elektrik yer. Lambalar sönerse kuleler de söner.'],hw:2250,foes:['hush',4,'glitch',2.4,'swarm',2,'nul',1.1,'scrap',1],boss:'choir',base:15,grow:3.5,drain:1,start:{gold:170,idle:6,builder:3,guard:5},
  goal:[{k:'build',b:'fusion',n:1},{k:'town',n:2},{k:'site',s:'relay',n:2},{k:'build',b:'arc',n:2},{k:'pop',n:55},{k:'site',s:'relay',n:4},{k:'close',n:1},{k:'town',n:3},{k:'boss'}],marks:[['relay',-620],['relay',640],['relay',-1400],['relay',1420],['mate:k7',-980],['mount:strider',1180],['teach:gate',-1750],['stele',1700],['chest',880],['ruin',-1950]],pal:6},
 {id:'sky',a:2,n:['Skyreach','Gökada'],d:['They lifted the best part of the land and left the rest.','Toprağın iyi yanını yukarı kaldırdılar, kalanını bıraktılar.'],rule:['Bridges join the islands. What falls, falls a long way.','Adaları köprüler bağlar. Düşen çok uzağa düşer.'],hw:2300,foes:['swarm',2.6,'moth',2,'mirror',2,'glitch',2,'phantom',1,'zeppel',1],boss:'queen',base:17,grow:4,start:{gold:200,idle:6,builder:3,guard:5},
  goal:[{k:'site',s:'bridge',n:2},{k:'town',n:2},{k:'build',b:'beam',n:2},{k:'build',b:'skydock',n:1},{k:'site',s:'bridge',n:4},{k:'pop',n:50},{k:'close',n:1},{k:'town',n:4},{k:'boss'}],marks:[['bridge',-600],['bridge',600],['bridge',-1185],['bridge',1185],['mate:lal',-1450],['mount:glider',1450],['teach:dome',920],['stele',-860],['chest',1750],['ruin',-1950]],pal:7},
 {id:'quiet',a:2,n:['The Quiet End','Sessiz Uç'],d:['Here the road stops, and somebody is waiting.','Yol burada biter ve biri bekliyor.'],rule:['There is no real day. Both ends are awake, and names must be read aloud.','Gerçek gündüz yok. İki uç da uyanık; adlar yüksek sesle okunmalı.'],hw:2400,foes:['hush',4,'phantom',2.2,'nul',1.4,'colossus',.7,'mirror',1.4,'hauler',1,'moth',1.6],boss:'king',base:20,grow:4.6,dusk:1,start:{gold:260,idle:8,builder:3,guard:7},
  goal:[{k:'site',s:'name',n:2},{k:'town',n:3},{k:'build',b:'archive',n:1},{k:'site',s:'name',n:4},{k:'build',b:'lance',n:3},{k:'close',n:1},{k:'site',s:'name',n:6},{k:'town',n:4},{k:'boss'}],marks:[['name',-500],['name',520],['name',-1060],['name',1080],['name',-1640],['name',1660],['mate:child',-820],['mount:beetle',1320],['teach:steward',-1350],['stele',850],['chest',1900],['ruin',-2050]],pal:8}
];
/* ---- what stands along the road: [name, words, gold at age 1, material] ---- */
const MARK={
 stele:{n:['Standing stone','Dikili taş'],d:['Words, half worn away','Yarısı silinmiş sözler'],g:0},chest:{n:['Buried chest','Gömülü sandık'],d:['Somebody was in a hurry','Birinin acelesi varmış'],g:0},
 well:{n:['Wishing well','Dilek kuyusu'],d:['Throw gold, hear what comes back','Altın at, ne döneceğini dinle'],g:3},spring:{n:['Warm spring','Kaplıca'],d:['Opened, it pays every day','Açılırsa her gün kazandırır'],g:9,inc:5},oasis:{n:['Oasis','Vaha'],d:['Opened, it pays every day and lifts spirits','Açılırsa her gün kazandırır, keyif verir'],g:12,inc:6},
 ruin:{n:['Old watch house','Eski karakol'],d:['Mended, it shoots on its own','Onarılırsa kendi başına ateş eder'],g:9,m:5},
 ferry:{n:['Broken ferry','Kırık sal'],d:['Mended, it brings two newcomers a day','Onarılırsa günde iki yolcu getirir'],g:12,m:8},pyre:{n:['Cold pyre','Sönmüş meşale'],d:['Light it, and the pass is watched','Yak, geçit gözlensin'],g:7,m:4},
 rail:{n:['Gap in the line','Hattın kopuğu'],d:['Rails for one more stretch','Bir kesim daha ray'],g:6,m:4},gun:{n:['Shore battery','Kıyı bataryası'],d:['The only gun that reaches the sea','Denize yetişen tek top'],g:10,m:6},thump:{n:['Ground drum','Yer davulu'],d:['Its beat draws what sleeps below','Vuruşu aşağıda uyuyanı çeker'],g:10,m:6},
 relay:{n:['Dead relay','Ölü röle'],d:['Woken, it feeds 5 power','Uyanınca 5 elektrik verir'],g:8,m:4},bridge:{n:['Broken bridge','Kopuk köprü'],d:['Nothing beyond it can be reached','Ötesine geçilmez'],g:8,m:4},name:{n:['Struck-out name','Silinmiş ad'],d:['Read it aloud','Yüksek sesle oku'],g:8,m:3},
 mate:{n:['A campfire','Bir kamp ateşi'],d:['','']},mount:{n:['','']},teach:{n:['Hermit’s hut','Çilehane'],d:['Teaches how to build','Yapmayı öğretir:']}
};
/* ---- mutators of the Long Road ---- */
const MUT=[{id:'fog',n:['Thick fog','Kalın sis'],d:['You see half as far','Yarısı kadar görürsün'],m:{gr:-.15,tr:-.15}},{id:'many',n:['Twice as many','İki kat kalabalık'],m:{foen:.6,foehp:-.2}},{id:'poor',n:['Poor soil','Kıraç toprak'],m:{farm:-.4}},{id:'dear',n:['Dear timber','Pahalı kereste'],m:{cost:.25}},{id:'giants',n:['Giants','Devler'],m:{foehp:.5,foen:-.2}},{id:'longn',n:['Long nights','Uzun geceler'],m:{night:.35}},{id:'sad',n:['Heavy hearts','Ağır yürekler'],m:{mor:-20}},{id:'fast',n:['They run','Koşuyorlar'],m:{foespd:.3}}];
const DIFF=[{n:['Calm','Sakin'],d:['For the view','Manzara için'],m:{foen:-.35,foehp:-.15}},{n:['Plain','Olağan'],d:['As it was meant','Tasarlandığı gibi'],m:{}},{n:['Harsh','Çetin'],d:['Every night counts','Her gece önemli'],m:{foen:.3,foehp:.2}}];
if(typeof module!=='undefined')module.exports={AGEN,MATN,BLD,AGEB,RING,WALLN,WALLHP,WALLC,BELLC,BELLHP,BELLN,ROLE,GUARD,HEAVY,HIREC,FOE,BOSS,MOUNT,MATE,MODN,FLAT,BADUP,EDICT,SEAL,BRANCH,HEIR,HEIRN,LAND,MARK,MUT,DIFF};
