/* The kitchen: what there is to swallow, where it lies, what stands in the way. */
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e;
/* id, name, size that counts when it is swallowed, how wide it stands in the way, how many, how it is scattered: near = round the start, all = anywhere, [x,z,spread] = a heap there */
const KINDS=[
 ['poppy','Poppy seed','Haşhaş',.17,.17,70,[['near',20,80],[-10,-60,26,15],['all',0,15]]],
 ['sesame','Sesame','Susam',.24,.22,80,[['near',26,85],[30,-40,30,20],['all',0,15]]],
 ['sugar','Sugar grain','Şeker tanesi',.28,.28,60,[['near',34,60],[-100,-60,20,30]]],
 ['rice','Grain of rice','Pirinç',.36,.34,90,[['near',46,80],[-140,-20,16,35],['all',0,15]]],
 ['lentil','Red lentil','Kırmızı mercimek',.4,.4,80,[['near',54,55],[-25,-50,16,40],['all',0,15]]],
 ['crumb','Breadcrumb','Ekmek kırıntısı',.45,.45,80,[['near',56,60],[-40,60,40,35],['all',0,15]]],
 ['pepper','Peppercorn','Karabiber',.56,.5,50,[['near',62,40],[40,-62,18,20],['all',0,10]]],
 ['ant','Ant','Karınca',.78,.7,0,[]],
 ['chick','Chickpea','Nohut',.74,.72,64,[['near',66,30],[-128,-62,15,40],['all',0,10]]],
 ['pseed','Pumpkin seed','Kabak çekirdeği',.86,.8,40,[['near',80,20],[20,40,20,18],['all',0,10]]],
 ['raisin','Raisin','Kuru üzüm',.96,.85,36,[['near',80,20],[70,-60,14,14],['all',0,10]]],
 ['button','Button','Düğme',1.12,1.1,16,[[-165,70,20,8],['all',0,8]]],
 ['bean','White bean','Kuru fasulye',1.25,1,46,[['near',110,8],[-60,0,15,28],['all',0,10]]],
 ['hazel','Hazelnut','Fındık',1.42,1.1,30,[[60,20,20,16],['all',0,14]]],
 ['cube','Sugar cube','Küp şeker',1.55,1.3,18,[[-20,26,14,9],['all',0,9]]],
 ['cherry','Cherries','Kiraz',1.8,1.9,18,[[110,-50,18,8],['all',0,10]]],
 ['olive','Olive','Zeytin',1.75,1.3,24,[[-90,30,16,12],['all',0,12]]],
 ['cap','Bottle cap','Gazoz kapağı',1.95,1.8,14,[['all',0,14]]],
 ['thimble','Thimble','Yüksük',2.2,1.7,5,[[-165,70,22,3],['all',0,2]]],
 ['walnut','Walnut','Ceviz',2.6,2.4,20,[[130,40,20,10],['all',0,10]]],
 ['cork','Cork','Mantar tıpa',2.7,1.5,9,[['all',0,9]]],
 ['spool','Spool of thread','Makara',3.1,2,7,[[-165,70,20,5],['all',0,2]]],
 ['matches','Matchbox','Kibrit kutusu',3.3,2.8,7,[['all',0,7]]],
 ['peg','Clothes peg','Mandal',3.5,2.2,12,[[-150,110,18,7],['all',0,5]]],
 ['biscuit','Biscuit','Bisküvi',3.6,3.3,13,[[-30,110,22,8],['all',0,5]]],
 ['garlic','Garlic','Sarımsak',3.8,2.8,9,[[100,90,20,5],['all',0,4]]],
 ['egg','Egg','Yumurta',4.3,3.5,8,[[30,-20,16,5],['all',0,3]]],
 ['top','Spinning top','Topaç',4.5,3.4,4,[['all',0,4]]],
 ['mouse','Mouse','Fare',4.7,3,0,[]],
 ['tglass','Glass of tea','Bir bardak çay',5,4.6,9,[[-60,90,24,5],['all',0,4]]],
 ['lemon','Lemon','Limon',5.1,4,9,[[90,110,20,6],['all',0,3]]],
 ['tomato','Tomato','Domates',5.5,4.5,10,[[100,70,22,6],['all',0,4]]],
 ['onion','Onion','Soğan',5.8,4.5,9,[[150,70,20,5],['all',0,4]]],
 ['spoon','Wooden spoon','Tahta kaşık',6.2,4,5,[['all',0,5]]],
 ['cezve','Coffee pot','Cezve',6.8,4.4,4,[['all',0,4]]],
 ['simit','Simit','Simit',7.4,6.9,7,[[-120,120,24,3],['all',0,4]]],
 ['jar','Jar of jam','Reçel kavanozu',8,5,6,[[110,-72,16,2],['all',0,4]]],
 ['eggplant','Aubergine','Patlıcan',8.2,6,6,[[140,100,24,3],['all',0,3]]],
 ['slipper','Slipper','Terlik',9.2,7,0,[]],
 ['bowl','Bowl','Kâse',9.8,9.5,4,[['all',0,4]]],
 ['bread','Loaf of bread','Ekmek',10.8,9,4,[['all',0,4]]],
 ['teapot','Teapot','Çaydanlık',11.6,9.5,3,[['all',0,3]]],
 ['pan','Frying pan','Tava',12.6,13.2,3,[['all',0,3]]],
 ['pumpkin','Pumpkin','Bal kabağı',14.6,14.6,3,[[150,110,20,2],['all',0,1]]],
 ['melon','Watermelon','Karpuz',15.4,14.5,3,[[120,130,24,2],['all',0,1]]],
 ['pot','Big pot','Tencere',16.2,15.4,2,[['all',0,2]]],
 ['robot','Robot vacuum','Robot süpürge',17,16.5,0,[]],
 ['crate','Crate of greens','Sebze kasası',18.4,17.5,0,[]],
 ['basket','Cat\u2019s basket','Kedinin sepeti',19.5,20,0,[]],
 ['stool','Stool','Tabure',20.5,14,0,[]],
 ['broom','Broom','Süpürge',21.5,14,0,[]],
 ['bin','Bin','Çöp kovası',22.5,16,0,[]],
 ['gas','Gas bottle','Tüp',24,15.6,0,[]],
 ['sack','Sack of flour','Un çuvalı',25.5,17,0,[]],
 ['chair','Chair','Sandalye',29,20,0,[]],
 ['table','The table, still laid','Kurulu sofra',37,58,0,[]]
].map(([id,en,tr,s,cr,n,put],i)=>({id,name:t(en,tr),s,cr,n,put,i})),KIND=Object.fromEntries(KINDS.map(k=>[k.id,k]));
const FIT=1.1;/* one has to be this much bigger than a thing to swallow it */
/* things with a place of their own: kind, x, z, turn */
const SET=[['table',-45,62,0],['chair',-82,112,3.3],['chair',-10,8,.25],['chair',28,66,-1.45],['stool',66,118,.4],['stool',-172,-78,.9],['crate',160,20,.18],['crate',96,140,-.3],['gas',186,-84,0],['bin',-188,92,0],['sack',-186,140,.25],['sack',-148,152,-.15],['broom',188,140,-1.2],['basket',142,-36,0],['slipper',172,64,1.3],['slipper',176,84,1.75],['pot',40,-82,.4],['teapot',-112,-86,2.4],['slipper',-96,146,.6]];
const HOUSE={x0:-209,x1:204,z0:-108,z1:172,start:[-60,-98],
  /* what never gives way: boxes x0 z0 x1 z1 and how high */
  walls:[[-212,-172,100,-109,90],[117,-172,183,-102,190],[-212,-58,-188,54,70]],
  /* legs: while the thing above is too big, only its legs are in the way */
  legs:{table:[[-50,-29],[50,-29],[-50,29],[50,29]],chair:[[-17,-17],[17,-17],[-17,16],[17,16]],stool:[[-12,-8],[12,-8],[-12,8],[12,8]]},legR:{table:3.4,chair:2.2,stool:1.7},
  tall:{table:[58,37,77],chair:[20,22,92],stool:[15,11,32],sack:[17,13,52],gas:[16,16,43],bin:[17,17,48],broom:[17,8,70],crate:[18,13,20]},
  /* where it is warm, and the draught of the fridge */
  warm:[{x:-38,z:-84,r:9,k:1},{x:75,z:-88,r:30,k:1.25},{x:-172,z:0,r:34,k:1},{x:-108,z:-66,r:11,k:.9},{x:62,z:44,r:13,k:.9},{x:30,z:128,r:20,k:.9}],cold:[150,-78,1,46],hole:[201,-20],nest:[-96,-107]};
const ROOMK=['counter','oven','fridge','walls','heater','door','rug','mat'];
/** Lays everything out, always the same way. */
function layHouse(){const r=rs(20270101),out=[],add=(k,x,z,a)=>{out.push({k,x,z,a,y:0,s:1})};for(const[k,x,z,a]of SET)add(KIND[k],x,z,a);
  const G=()=>(r()+r()+r()-1.5)/1.5,boxed=(x,z,m)=>x<HOUSE.x0+m||x>HOUSE.x1-m||z<HOUSE.z0+m||z>HOUSE.z1-m||HOUSE.walls.some(b=>x>b[0]-m&&x<b[2]+m&&z>b[1]-m&&z<b[3]+m);
  for(const k of[...KINDS].reverse())for(const[w,a,b,c]of k.put){const n=c??b;for(let i=0;i<n;i++)for(let tr=0;tr<40;tr++){let x,z;if(w==='near'){const d=2.6+Math.pow(r(),1.25)*a,q=r()*6.283;x=HOUSE.start[0]+Math.cos(q)*d;z=HOUSE.start[1]+Math.abs(Math.sin(q))*d*.8}else if(w==='all'){x=-200+r()*396;z=-104+r()*268}else{x=w+G()*b;z=a+G()*b}
    if(boxed(x,z,k.cr+.6))continue;if(Math.hypot(x-HOUSE.start[0],z-HOUSE.start[1])<k.cr+k.s*2.6+1.5)continue;const big=k.s>1.1;
    if(out.some(o=>{const L=HOUSE.legs[o.k.id],d=Math.hypot(x-o.x,z-o.z);if(L&&k.s<(o.k.id==='table'?9:5)){const c=Math.cos(o.a),s=Math.sin(o.a);return L.some(([u,v])=>Math.hypot(x-o.x-(u*c+v*s),z-o.z-(-u*s+v*c))<k.cr+HOUSE.legR[o.k.id]+.5)}return d<(k.cr+o.k.cr)*(big?1.12:1.02)}))continue;
    add(k,x,z,r()*6.283);break}}
  out.forEach((o,i)=>o.n=i);return out}
