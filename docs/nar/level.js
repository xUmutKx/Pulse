'use strict';
/* Nar, stage one: the roofs of Lantern Quarter, in both nights. T is the side of a square, in points.
   Squares: # both nights, o only the old night, n only the new night; - = ~ beams that hold from above (both, old, new); t a branch of the tree that was planted; s thorns. */
const T=16,LW=213,LH=20;
const MAP=Array.from({length:LH},()=>new Array(LW).fill(' ')),BLD=[],ENTS=[],HINTS=[],SEEDS=[];
const ARENA={a:188*16,z:206*16,y:12*16};
/** Puts stage n into MAP, BLD, ENTS, HINTS and SEEDS, which stay the same lists all along. */
let STAGE=0,GOAL=0;
function build(n){if(n===STAGE)return;STAGE=n;for(const r of MAP)r.fill(' ');BLD.length=ENTS.length=HINTS.length=SEEDS.length=0;GOAL=0;
  const b=(a,z,y,st)=>{for(let x=a;x<=z;x++)for(let j=y;j<LH;j++)MAP[j][x]='#';BLD.push({x:a,w:z-a+1,y,st})};
  const put=(a,z,y,c,y2=y)=>{for(let j=y;j<=y2;j++)for(let x=a;x<=z;x++)MAP[j][x]=c};
  /** era: 0 old night, 1 new night, 2 both */
  const e=(k,x,y,era=2,o)=>ENTS.push({k,x:x*T+8,y:y*T+(k==='lan'||k==='moth'?8:T),era,...o});
  const h=(a,z,key,en,tr)=>HINTS.push({a:a*T,z:z*T,key,en,tr}),s=(x,y,era=2)=>SEEDS.push({x:x*T+8,y:y*T+8,era});
  // walk, jump
  b(0,12,13,0);b(13,18,12,1);b(19,21,15,2);b(22,30,13,0);h(1,8,'move','Walk','Yürü');h(9,22,'jump','Jump: hold it to go higher','Zıpla: basılı tutarsan daha yükseğe');s(8,11);s(20,13);
  // cut
  e('paper',27,12);h(23,28,'cut','Cut the screen','Perdeyi kes');b(31,44,12,1);e('guard',39,11,0,{a:35,z:43});h(32,43,'cut','Cut before the lamp comes down','Fener inmeden kes');s(42,9);
  // strike in the air, jump again; first over a floor
  b(45,50,16,2);put(45,46,14,'-');put(50,50,14,'-');e('lan',48,9);h(43,51,'ring','In the air, cut the lamp. Then jump again!','Havadayken feneri kes. Sonra yeniden zıpla!');s(48,7);b(51,57,13,0);e('tea',54,12);
  e('lan',60,9);e('lan',64,9);h(57,68,'ring','Cut, jump, cut, jump','Kes, zıpla, kes, zıpla');s(62,7);b(68,76,13,1);e('gate',72,12);h(69,74,'','Same roof, three hundred years later','Aynı çatı, üç yüz yıl sonrası');
  // the new night
  e('moth',79,9,1);h(76,81,'ring','Moths ring too','Pervaneler de çınlar');s(79,7,1);b(82,90,12,0);put(85,86,11,'s');e('guard',89,11,1,{a:88,z:90});b(91,96,10,1);s(94,7);put(99,100,10,'-');e('moth',102,7,1);s(102,5,1);b(105,112,11,2);e('tea',106,10);e('coin',110,10);
  // turning the night by hand
  b(113,121,11,0);put(115,116,5,'n',10);h(112,117,'turn','This wall stands only in the new night. Turn the night!','Bu duvar yalnız yeni gecede var. Geceyi çevir!');put(119,120,5,'o',10);s(117,10);h(117,121,'turn','And this one only in the old','Bu da yalnız eskisinde');
  b(122,128,14,2);put(122,122,12,'-');put(123,124,11,'~');put(126,127,10,'=');h(121,130,'turn','Jump, and turn the night in the air','Zıpla, geceyi havada çevir');b(129,131,11,1);s(125,8);
  put(134,136,11,'=');put(139,141,10,'~');s(137,7);b(144,156,11,0);e('tea',146,10);
  // what is planted in the old night has grown in the new
  e('soil',150,10);h(147,156,'soil','Cut the soil in the old night to plant a seed, then turn the night','Eski gecede toprağı kes, tohum ekilsin. Sonra geceyi çevir');
  put(151,154,9,'t');put(147,149,7,'t');put(151,155,5,'t');s(148,5,1);b(157,166,4,2);e('archer',164,3,0);e('guard',163,3,1,{a:160,z:165});
  b(167,173,7,1);s(170,4);b(174,180,10,0);e('guard',177,9,0,{a:175,z:180});e('archer',179,9,1);b(181,187,12,1);e('tea',183,11);
  // the drummer
  b(188,205,12,2);put(192,194,9,'-');put(199,201,9,'-');b(206,212,5,0);e('boss',202,11);
  if(n!==1){for(const r of MAP)r.fill(' ');BLD.length=ENTS.length=HINTS.length=SEEDS.length=0;rope()}
  /* stage two: Rope Walk. Gaps too wide to jump; cut a hook in the air to hang from it, swing, and let go with a jump. */
  function rope(){const hk=(x,y,era=2)=>e('hook',x,y,era);
    b(0,11,13,0);e('tea',5,13);b(12,23,13,1);hk(17,7);h(9,22,'hook','Jump, then cut the ring: you hang. Jump to let go','Zıpla, sonra halkayı kes: asılırsın. Bırakmak için zıpla');s(17,9);
    hk(28,7);h(22,27,'hook','Too far to jump. Swing over','Atlanmayacak kadar uzak. Sallanıp geç');s(28,9);b(33,42,13,2);
    hk(47,7);hk(55,7);s(51,8);b(61,70,13,0);e('tea',64,13);
    hk(75,7,0);hk(83,7,1);h(68,78,'turn','One ring is old, one is new. Turn the night while you fly','Bir halka eski, biri yeni. Uçarken geceyi çevir');s(79,7);b(88,100,13,1);e('guard',96,12,2,{a:92,z:99});
    hk(105,6);e('moth',110,8,2);b(113,122,11,2);e('tea',116,11);s(105,8);
    hk(128,5,1);hk(136,5);s(132,6);b(141,150,12,0);e('archer',148,11,2);
    hk(155,6,0);hk(163,6,0);s(159,7,0);b(168,212,13,1);e('guard',180,12,0,{a:174,z:186});e('guard',190,12,1,{a:186,z:194});s(186,9);GOAL=200*T}
}
build(1);
