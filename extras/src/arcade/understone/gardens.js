'use strict';
/* Under the Stone: four gardens of six beds, the long summer, the queens, and the beasts that walk there. Read before the game itself. */
const tr_=(navigator.language||'').toLowerCase().startsWith('tr'),gt=(e,r)=>tr_?r:e;
/* goal: pop ants, store food, nest all nests, beast every beast marked, time live so long, sugar bring so many grains.
   beasts [kind, how many, marked], aph leaves with aphids, pits of the ant lion, bird how often, water ponds that never dry, hole a second door may be dug, limit seconds */
const LEVELS=[
  {n:gt('The flower bed','Çiçek tarhı'),seed:11,foe:0,food:7,goal:'pop',need:120,rain:0},
  {n:gt('First rain','İlk yağmur'),seed:23,foe:0,food:8,goal:'store',need:300,rain:80},
  {n:gt('The red nest','Kızıl yuva'),seed:37,foe:1,food:9,goal:'nest',rain:0},
  {n:gt('The spider','Örümcek'),seed:52,foe:0,food:8,goal:'beast',beasts:[['spider',1,1]],rain:95},
  {n:gt('Between two','İkisinin arası'),seed:68,foe:2,food:11,goal:'nest',rain:110},
  {n:gt('Shining back','Parlak sırt'),seed:81,foe:0,food:5,goal:'beast',beasts:[['beetle',2,1]],rain:0,aph:1},
  {n:gt('Green milk','Yeşil süt'),seed:101,foe:0,food:3,aph:4,goal:'store',need:420,rain:0,pal:1},
  {n:gt('Sugar on the step','Basamakta şeker'),seed:112,foe:1,food:6,goal:'sugar',need:160,rain:0,pal:1,sweet:1},
  {n:gt('Funnels','Huniler'),seed:125,foe:0,food:8,pits:7,goal:'pop',need:220,rain:90,pal:1},
  {n:gt('The long one','Uzun olan'),seed:139,foe:0,food:8,goal:'beast',beasts:[['centi',2,1]],rain:0,pal:1,hole:1},
  {n:gt('Two doors','İki kapı'),seed:144,foe:1,food:9,aph:2,goal:'nest',rain:100,pal:1,hole:1},
  {n:gt('Harvest','Hasat'),seed:158,foe:1,food:9,aph:3,bird:48,goal:'store',need:420,rain:0,pal:1,hole:1},
  {n:gt('Wet feet','Islak ayaklar'),seed:203,foe:0,food:8,water:5,goal:'pop',need:240,rain:70,pal:2,hole:1},
  {n:gt('The shadow','Gölge'),seed:214,foe:0,food:9,water:3,bird:26,goal:'time',need:240,rain:0,pal:2,hole:1},
  {n:gt('Other shore','Öbür kıyı'),seed:227,foe:1,food:9,water:5,aph:2,goal:'nest',rain:90,pal:2,hole:1},
  {n:gt('Thieves with wings','Kanatlı hırsızlar'),seed:238,foe:0,food:9,water:3,goal:'beast',beasts:[['wasp',5,1]],rain:0,pal:2,hole:1},
  {n:gt('Reeds','Sazlar'),seed:246,foe:2,food:10,water:4,beasts:[['spider',1]],goal:'nest',rain:110,pal:2,hole:1},
  {n:gt('The toad','Kurbağa'),seed:259,foe:0,food:10,water:3,goal:'beast',beasts:[['toad',1,1],['wasp',2]],rain:100,pal:2,hole:1},
  {n:gt('By lamp light','Lamba ışığında'),seed:301,foe:0,food:7,aph:2,pits:4,goal:'pop',need:300,rain:0,pal:3,hole:1},
  {n:gt('Clay pots','Toprak saksılar'),seed:313,foe:1,food:8,beasts:[['centi',1]],goal:'sugar',need:220,rain:0,pal:3,hole:1,sweet:1},
  {n:gt('The dripping pipe','Damlayan boru'),seed:327,foe:1,food:9,aph:2,goal:'nest',rain:45,pal:3,hole:1},
  {n:gt('Night watch','Gece nöbeti'),seed:334,foe:2,food:9,beasts:[['centi',1],['wasp',2]],goal:'time',need:360,rain:0,pal:3,hole:1},
  {n:gt('Three crowns','Üç taç'),seed:348,foe:3,food:12,aph:3,goal:'nest',rain:120,pal:3,hole:1},
  {n:gt('She who prays','Dua eden'),seed:352,foe:0,food:11,aph:3,goal:'beast',beasts:[['mantis',1,1],['beetle',1]],rain:90,pal:3,hole:1},
  {n:gt('Long summer','Uzun yaz'),seed:0,foe:2,food:12,goal:'none',rain:100,aph:2,hole:1,bird:80}];
const LONG=LEVELS.length-1,WORLDS=[gt('Flower bed','Çiçek tarhı'),gt('Kitchen garden','Sebze bahçesi'),gt('Pond side','Gölet kıyısı'),gt('Night greenhouse','Gece serası')];
for(const l of LEVELS)l.d={pop:gt('Grow to '+l.need,l.need+' karınca ol'),store:gt('Store '+l.need+' food',l.need+' besin biriktir'),nest:l.foe===1?gt('Take the red nest','Kızıl yuvayı al'):l.foe===2?gt('Take both nests','İki yuvayı da al'):gt('Take all three nests','Üç yuvayı da al'),beast:'',time:gt('Live for '+l.need/60+' minutes',l.need/60+' dakika dayan'),sugar:gt('Bring home '+l.need+' grains of sugar',l.need+' tane şeker getir'),none:gt('No end: as big as it gets','Sonu yok: ne kadar büyürse')}[l.goal];
/* each: strength, pace, how far it sees, bite, pause between bites, how near, what it leaves */
const BEAST={spider:{n:gt('spider','örümcek'),hp:900,v:56,see:190,bite:30,cd:.42,r:26,meat:0},beetle:{n:gt('beetle','böcek'),hp:1500,v:15,see:34,bite:14,cd:.8,r:30,meat:320},centi:{n:gt('centipede','kırkayak'),hp:520,v:60,see:150,bite:24,cd:.3,r:22,meat:160},wasp:{n:gt('wasp','yaban arısı'),hp:130,v:120,see:0,bite:16,cd:.6,r:24,fly:1,meat:40},toad:{n:gt('toad','kurbağa'),hp:1050,v:20,see:115,bite:30,cd:1.9,r:125,tongue:3,meat:500},mantis:{n:gt('mantis','peygamberdevesi'),hp:2900,v:42,see:170,bite:40,cd:.34,r:42,meat:600}};
for(const l of LEVELS)if(l.goal==='beast'){const[k,n]=l.beasts.find(b=>b[2]);l.d=n>1?gt('Bring down '+n+' '+BEAST[k].n+'s',n+' '+BEAST[k].n+' indir'):gt('Bring down the '+BEAST[k].n,BEAST[k].n[0].toUpperCase()+BEAST[k].n.slice(1)+' inecek')}
/* seconds for three stars and for two; the long summer has none */
const PAR=[[150,230],[220,320],[300,460],[260,420],[460,700],[200,320],[240,360],[280,420],[420,600],[320,500],[420,620],[440,660],[360,520],[50,110],[360,560],[420,640],[520,780],[440,680],[440,620],[170,280],[340,520],[120,240],[660,960],[600,860]];
LEVELS.forEach((l,i)=>l.par=PAR[i]);
/* the ground of each garden: earth, patches, grains, grass, what the stones are */
const PALS=[{e:'#8a7049',p:['112,128,62','158,130,86','110,86,56'],g:['#5e4a2e66','#c2a77588','#a68a5a88','#46351f55'],gr:['#6f8c3a','#87a047','#5c7831'],rock:'stone',edge:'#33401d',lush:1},
  {e:'#5c4028',p:['74,50,30','120,86,52','58,40,24'],g:['#3a281866','#8a684088','#6e4e3088','#2a1c1055'],gr:['#7ca63a','#9ac04a','#5f8a2c'],rock:'cabbage',edge:'#2c2014',rows:1,lush:.35},
  {e:'#b8a276',p:['150,140,92','206,186,142','120,128,86'],g:['#8a785266','#e0d0a088','#a8946a88','#6a5a3c55'],gr:['#5f9a5a','#7cb46a','#47804a'],rock:'pebble',edge:'#3c5a50',lush:.8},
  {e:'#4c4a52',p:['62,60,72','84,78,84','40,40,50'],g:['#2a2a3266','#6a667288','#58545f88','#1c1c2455'],gr:['#4a7a5a','#5c9068','#386048'],rock:'pot',edge:'#16181f',tiles:1,night:1,lush:.3}];
/* queens: what the whole nest is like */
const QUEENS=[{n:gt('Black garden queen','Kara bahçe kraliçesi'),d:gt('Good at everything','Her işte iyi'),s:0},{n:gt('Runner queen','Koşucu kraliçe'),d:gt('22% quicker, 40 less room','%22 daha hızlı, 40 daha az yer'),s:8,v:1.22,cap:-40},{n:gt('Queen of jaws','Çeneli kraliçe'),d:gt('Bites 35% harder, broods 15% slower','%35 sert ısırır, %15 yavaş yavrular'),s:18,bite:1.35,brood:.85},{n:gt('Mother of many','Kalabalığın anası'),d:gt('Broods 35% faster, bites 15% softer','%35 hızlı yavrular, %15 yumuşak ısırır'),s:32,bite:.85,brood:1.35},{n:gt('Queen of the deep','Derinlerin kraliçesi'),d:gt('Rain does no harm, 60 food at the start','Yağmur işlemez, başta 60 besin fazla'),s:48,dry:1,food:60}];
const AIMS=[['w0',gt('The flower bed is ours','Çiçek tarhı bizim'),gt('Win all six beds','Altı tarhı da al')],['w1',gt('The kitchen garden is ours','Sebze bahçesi bizim'),gt('Win all six beds','Altı tarhı da al')],['w2',gt('The pond side is ours','Gölet kıyısı bizim'),gt('Win all six beds','Altı tarhı da al')],['w3',gt('The greenhouse is ours','Sera bizim'),gt('Win all six beds','Altı tarhı da al')],
  ['s24',gt('Shine','Parıltı'),gt('24 stars','24 yıldız'),24],['s72',gt('All the sky','Bütün gökyüzü'),gt('All 72 stars','72 yıldızın hepsi'),72],['p400',gt('A people','Bir halk'),gt('400 ants at once','Aynı anda 400 karınca')],['p700',gt('The ground moves','Yer kıpırdıyor'),gt('700 ants at once','Aynı anda 700 karınca')],['none',gt('Not one left behind','Tek kayıp yok'),gt('Win a bed losing fewer than five','Beşten az kayıpla kazan')],['food',gt('Ten thousand crumbs','On bin kırıntı'),gt('Carry 10 000 food home in all','Toplam 10 000 besin taşı'),10000],
  ['bird',gt('Shoo','Kışt'),gt('Chase the bird away ten times','Kuşu on kez kovala'),10],['dry',gt('Dry feet','Kuru ayaklar'),gt('Have everyone inside when the rain begins','Yağmur başlarken herkes içeride olsun')],['lion',gt('Lion hunters','Aslan avcıları'),gt('Dig out ten ant lions','On karınca aslanını kaz çıkar'),10],['long',gt('Ten long minutes','On uzun dakika'),gt('Live ten minutes in the long summer','Uzun yazda on dakika yaşa')],['hard',gt('Poor soil','Verimsiz toprak'),gt('Win ten beds on hard','Zorda on tarh kazan'),10],['quick',gt('All uphill','Hep yokuş'),gt('Win with every queen','Her kraliçeyle kazan'),5]];
