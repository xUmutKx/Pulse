'use strict';
/* Quill Hill: what there is. The field is W by H; on an upright screen x and y change places, so nothing here knows how the phone is held. */
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e;
const W=840,H=520,PW=23;
const ROAD0=[[-34,92],[40,90],[140,84],[228,118],[250,214],[196,286],[108,330],[92,410],[168,452],[286,436],[352,368],[352,262],[360,152],[448,84],[566,92],[622,172],[572,252],[500,318],[520,412],[626,440],[704,384],[716,292],[760,222],[846,206]];
/* things that stand on the field: kind, x, y, room they take */
const STAND0=[['pond',706,104,66],['tree',36,214,24],['tree',60,262,20],['tree',292,40,22],['tree',432,470,22],['tree',800,470,26],['tree',762,436,18],['shroom',300,312,17],['shroom',470,190,16],['rock',150,196,17],['rock',642,310,15],['tree',238,498,18],['bush',424,300,14],['bush',20,470,16],['tree',500,24,18],['bush',606,24,14]];
/* the fields: the hill itself and two more, each its own road */
const MAPS=[{n:t('The Hill','Tepe'),road:ROAD0,stand:STAND0},
 {n:t('Plane Trees','Çınaraltı'),road:[[-34,440],[60,440],[160,420],[220,340],[200,250],[130,180],[120,100],[200,50],[320,60],[380,140],[360,240],[380,340],[460,420],[560,430],[640,380],[650,290],[600,210],[620,120],[700,70],[790,90],[846,140]],
  stand:[['pond',290,456,56],['tree',40,300,24],['tree',66,80,22],['tree',460,250,26],['tree',500,120,22],['tree',762,476,24],['tree',726,226,22],['tree',262,166,20],['tree',812,300,18],['rock',540,320,16],['rock',100,500,14],['shroom',440,36,16],['shroom',800,380,15],['tree',30,180,18],['rock',720,320,15]]},
 {n:t('Creekside','Dere Boyu'),road:[[-34,260],[80,250],[170,150],[260,80],[350,120],[380,230],[340,340],[380,440],[480,470],[560,400],[560,290],[600,180],[680,110],[760,150],[780,260],[740,360],[790,440],[846,460]],
  stand:[['pond',200,420,60],['pond',540,48,50],['tree',60,120,24],['tree',470,300,22],['tree',480,200,20],['tree',660,250,22],['tree',820,40,22],['tree',290,500,20],['tree',650,480,24],['rock',262,222,17],['shroom',120,360,16],['shroom',700,430,15],['tree',40,460,22],['rock',820,330,14]]}];
let ROAD=ROAD0,STAND=STAND0;

/* the balloons of the fair. v: pace, to: what comes out, a: apples taken, r: size */
const KIND=[null,
 {n:t('Vanilla','Vanilya'),v:58,c:'#f6e7c4',r:15,a:1,to:[]},
 {n:t('Pear','Armut'),v:70,c:'#f0803a',r:16,a:2,to:[1]},
 {n:t('Heart','Kalp'),v:84,c:'#1fa39a',r:17,a:3,to:[2]},
 {n:t('Twist','Burgu'),v:94,c:'#9a4fb0',r:18,a:4,to:[3]},
 {n:t('Star','Yıldız'),v:146,c:'#f7c425',r:18,a:5,to:[4]},
 {n:t('Foil','Folyo'),v:66,c:'#b4c2cc',r:19,a:9,to:[4,4],foil:1},
 {n:t('Basket','Sepetli'),v:46,c:'#e2483d',r:27,a:30,hp:14,to:[6,5,5]},
 {n:t('The Fair Airship','Panayır Zeplini'),v:21,c:'#d9473c',r:46,a:999,hp:380,to:[7,7,6,6,5,5,5],boss:1}];
/* rounds: [kind, how many, seconds between, seconds before they start, veiled] */
const ROUNDS=[
 [[1,14,.95,0]],
 [[1,24,.6,0]],
 [[1,12,.6,0],[2,8,.9,4]],
 [[2,18,.7,0]],
 [[2,12,.5,0],[3,8,.9,5]],
 [[1,40,.22,0],[3,8,.8,6]],
 [[3,18,.6,0]],
 [[2,20,.3,0],[3,14,.5,5]],
 [[2,10,.8,0,1],[3,16,.5,5]],
 [[4,16,.7,0]],
 [[3,26,.35,0],[4,10,.6,7]],
 [[5,12,.8,0]],
 [[6,5,1.6,0],[3,20,.35,4]],
 [[4,24,.4,0],[4,8,.7,8,1]],
 [[5,20,.45,0]],
 [[6,14,.8,0],[2,30,.2,6]],
 [[7,2,5,0],[4,20,.4,3]],
 [[4,36,.24,0],[6,10,.7,7]],
 [[7,5,3,0],[5,14,.5,5,1]],
 [[8,1,1,0],[5,14,.9,8],[6,8,1.2,18]]];
/* past the twentieth the fair goes on by itself, thicker each time */
function roundOf(n){if(n<=ROUNDS.length)return ROUNDS[n-1];const k=n-ROUNDS.length,m=1+k*.14;return[[5,12+k*3|0,Math.max(.14,.5/m),0,k%3===1?1:0],[6,8+k*3|0,Math.max(.16,.8/m),3],[7,2+k,Math.max(.5,2.6/m),5]].concat(k%5===0?[[8,k/5,9,8]]:[])}
const paceOf=n=>n<=20?1:1+(n-20)*.03,toughOf=n=>n<=20?1:1+(n-20)*.16;

/* the hedgehogs. r reach, cd seconds between throws, hit layers taken, go how many balloons one shot goes through; s short line; up: three ways, two steps each */
const CREW={
 pip:{n:t('Quiller','İğneci'),s:t('Throws one of its own quills.','Kendi iğnesini fırlatır.'),c:200,r:112,cd:.92,hit:1,go:2,room:19,key:'1',
  up:[[[t('Long quills','Uzun iğneler'),t('Goes through 2 more','2 balon daha deler'),130,s=>s.go+=2],[t('Bramble quills','Böğürtlen dikeni'),t('Takes 2 layers, goes through 3 more','2 kat alır, 3 balon daha deler'),420,s=>{s.hit++;s.go+=3}]],
   [[t('Quick paws','Çabuk eller'),t('Throws 25% faster','%25 hızlı atar'),110,s=>s.cd*=.75],[t('Both paws','İki elle'),t('Two quills at a time','Bir atışta iki iğne'),340,s=>s.q=2]],
   [[t('Carrots','Havuç'),t('Sees further','Daha uzağı görür'),90,s=>s.r+=26],[t('Spectacles','Gözlük'),t('Sees veiled balloons, and further','Tüllü balonları ve daha uzağı görür'),180,s=>{s.r+=22;s.see=1}]]]},
 pin:{n:t('Pinwheel','Fırıldak'),s:t('Spins and throws quills all around.','Döner, dört yana iğne saçar.'),c:280,r:76,cd:1.25,hit:1,go:1,q:8,room:19,key:'2',
  up:[[[t('Oiled pin','Yağlı mil'),t('Spins 25% faster','%25 hızlı döner'),190,s=>s.cd*=.75],[t('Tail wind','Arkadan rüzgâr'),t('Spins 35% faster still','%35 daha da hızlı'),420,s=>s.cd*=.65]],
   [[t('Long sails','Uzun kanat'),t('Reaches further','Daha uzağa erişir'),130,s=>s.r+=16],[t('Sharp sails','Keskin kanat'),t('Goes through 1 more, reaches further','1 balon daha deler, uzağa erişir'),300,s=>{s.go++;s.r+=10}]],
   [[t('Ten sails','On kanat'),t('Two more quills','İki iğne fazla'),150,s=>s.q=10],[t('Double wheel','Çifte çark'),t('Sixteen quills','On altı iğne'),460,s=>s.q=16]]]},
 ket:{n:t('Jam Cauldron','Reçel Kazanı'),s:t('Lobs boiling jam. Bursts foil too.','Kaynar reçel atar. Folyoyu da patlatır.'),c:520,r:146,cd:1.7,hit:1,go:14,blast:42,room:22,key:'3',
  up:[[[t('Bigger ladle','Büyük kepçe'),t('Wider splash','Daha geniş sıçrar'),280,s=>{s.blast+=12;s.go+=8}],[t('Whole jars','Kavanozla'),t('Takes 2 layers, 3 from baskets','2 kat alır, sepetten 3'),620,s=>{s.hit++;s.big=1}]],
   [[t('High fire','Harlı ateş'),t('Boils 25% faster','%25 hızlı kaynar'),240,s=>s.cd*=.75],[t('Two burners','Çift ocak'),t('Boils 35% faster still','%35 daha da hızlı'),560,s=>s.cd*=.65]],
   [[t('Long arm','Uzun kol'),t('Throws further','Daha uzağa atar'),160,s=>s.r+=30],[t('Sticky plum','Yapışkan erik'),t('What is hit crawls for 3 s','Değdiği 3 sn ağır gider'),380,s=>s.goo=3]]]},
 ice:{n:t('Ice Cream Churn','Dondurmacı'),s:t('Freezes what is near.','Yakındakileri dondurur.'),c:380,r:74,cd:2.5,hit:0,go:40,frz:1.1,room:19,key:'4',
  up:[[[t('More salt','Bol tuz'),t('Frozen for longer','Daha uzun dondurur'),170,s=>s.frz+=.6],[t('Brain freeze','Diş sızlatan'),t('Takes a layer while freezing','Dondururken bir kat alır'),480,s=>s.hit=1]],
   [[t('Fast crank','Hızlı kol'),t('Churns 20% faster','%20 hızlı çevirir'),180,s=>s.cd*=.8],[t('Two cranks','Çift kol'),t('Churns 25% faster still','%25 daha da hızlı'),360,s=>s.cd*=.75]],
   [[t('Cold breath','Soğuk nefes'),t('Reaches further','Daha uzağa erişir'),150,s=>s.r+=16],[t('Long thaw','Geç çözülür'),t('Slow for 2 s after thawing','Çözülünce 2 sn ağır gider'),320,s=>{s.thaw=2;s.r+=8}]]]},
 fly:{n:t('Seedcopter','Tohumkopter'),s:t('Flies on a maple seed. Goes where you point.','Akçaağaç tohumuyla uçar. Gösterdiğin yere gider.'),c:1150,r:96,cd:.62,hit:1,go:3,q:2,sp:150,room:26,key:'5',
  up:[[[t('Four pods','Dört kese'),t('Four quills at a time','Bir atışta dört iğne'),560,s=>s.q=4],[t('Thistle heads','Devedikeni'),t('Takes 2 layers, goes through 3 more','2 kat alır, 3 balon daha deler'),1100,s=>{s.hit++;s.go+=3}]],
   [[t('Long seed','Uzun tohum'),t('Flies 50% faster','%50 hızlı uçar'),300,s=>s.sp*=1.5],[t('Full throttle','Tam gaz'),t('Shoots 35% faster','%35 hızlı atar'),780,s=>s.cd*=.65]],
   [[t('Goggles','Uçuş gözlüğü'),t('Sees veiled balloons','Tüllü balonları görür'),260,s=>s.see=1],[t('Hot quills','Kızgın iğne'),t('Bursts foil','Folyoyu patlatır'),520,s=>s.hot=1]]]},
 vil:{n:t('Village','Köy'),s:t('Helps every hedgehog near it.','Çevresindeki her kirpiye yardım eder.'),c:950,r:118,cd:0,hit:0,go:0,room:30,key:'6',
  up:[[[t('Drums','Davul'),t('Neighbours are 12% faster','Komşular %12 hızlanır'),420,s=>s.drum=.88],[t('Drums and pipe','Davul zurna'),t('Neighbours are 25% faster','Komşular %25 hızlanır'),1050,s=>s.drum=.75]],
   [[t('Watchtower','Gözetleme kulesi'),t('Neighbours see veiled balloons','Komşular tüllüleri görür'),480,s=>s.look=1],[t('Smithy','Demirci'),t('Neighbours’ quills burst foil','Komşu iğneleri folyoyu patlatır'),900,s=>s.forge=1]],
   [[t('Market','Pazar'),t('Everything near is 12% cheaper','Yakında her şey %12 ucuz'),300,s=>s.shop=.88],[t('Apple press','Elma presi'),t('90 coins after every round','Her turdan sonra 90 para'),900,s=>s.pays=90]]]}};
const ORDER=['pip','pin','ket','ice','fly','vil'];
const AIM=[t('First','İlk'),t('Last','Son'),t('Strong','Güçlü'),t('Near','Yakın')],FLY=[t('Hunt','Avlan'),t('Follow finger','Parmağı izle'),t('Hold','Bekle')];
const LEVEL=[{a:150,m:800,v:.9,c:.92},{a:100,m:650,v:1,c:1},{a:50,m:600,v:1.1,c:1.1}];
const AIMS=[['first',t('First pop','İlk patlama'),t('Burst a balloon','Bir balon patlat'),1],['pop5',t('Loud evening','Gürültülü akşam'),t('Burst 5000 balloons','5000 balon patlat'),5000],['crew',t('Full table','Dolu sofra'),t('Have all six kinds at once','Altı çeşidi bir arada kur'),1],['top',t('Well trained','Eğitimli'),t('Take a hedgehog as far as it goes','Bir kirpiyi sonuna kadar geliştir'),1],['r10',t('Halfway','Yarı yol'),t('See round 10 through','10. turu bitir'),1],['ship',t('Fair is over','Panayır bitti'),t('Bring the airship down','Zeplini düşür'),1],['clean',t('Not one apple','Tek elma bile yok'),t('Win without losing an apple','Hiç elma vermeden kazan'),1],['r30',t('All night long','Bütün gece'),t('Reach round 30','30. tura ulaş'),1]];
