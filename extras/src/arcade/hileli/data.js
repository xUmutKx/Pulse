'use strict';
// Loaded Dice: what there is in the game. Figures, matchboxes, dice, checkers, cups, tricks, rights, keepers, boards, teas, challenges.
var TR=typeof navigator!=='undefined'&&(navigator.language||'').toLowerCase().startsWith('tr');
var t=(e,r)=>TR?r:e;
// ---------- figures: what a turn can score. p pips, h heat; lp, lh are added by every level
const FIGS=[
 ['step','Step','Adım','A checker moves: its number in pips','Bir pul yürür: zarı kadar sayı',0,0,3,0],
 ['hit','Hit','Kırma','Hit a lone keeper checker','Ocakçının açık pulunu kır',15,2,10,1],
 ['gate','Gate','Kapı','Make a point with two checkers','İki pulla bir kapı al',10,1,9,1],
 ['tower','Tower','Kule','Land on three or more of your own','Kendi üç pulunun üstüne kon',15,1,12,1],
 ['back','Comeback','Giriş','Come in from the bar','Kırık pulunu oyuna sok',20,2,12,1],
 ['off','Bear-off','Toplama','Take a checker off the board','Bir pulunu topla',15,1,10,1],
 ['flee','Escape','Kaçış','Leave the keeper’s home','Ocakçının evinden çık',15,1,10,1],
 ['twice','Doubles','Çift','Play two dice of the same number: four moves','Aynı iki zarı oyna: dört hamle',10,1,12,1],
 ['run','Runner','Koşu','One checker makes every move','Bütün hamleleri tek pul yapar',15,1,12,1],
 ['gate2','Two Gates','Çifte Kapı','Two gates in a turn','Bir elde iki kapı',25,3,16,2],
 ['hit2','Two Hits','Çifte Kırma','Two hits in a turn','Bir elde iki kırma',25,3,18,2],
 ['raid','Raid','Baskın','Hit, then make the gate on that point','Kır, aynı haneyi kapı yap',30,3,18,2],
 ['tidy','Tidy','Derli Toplu','No lone checker is left','Açık pul kalmaz',15,1,10,1],
 ['bridge','Bridge','Köprü','Three gates side by side','Yan yana üç kapı',15,1,12,1],
 ['wall','Wall','Duvar','Four or five gates side by side','Yan yana dört ya da beş kapı',35,3,18,2],
 ['prime','Great Wall','Sur','Six gates side by side','Yan yana altı kapı',90,8,35,4],
 ['alike','All Alike','Hepsi Bir','Every die thrown shows the same','Atılan bütün zarlar aynı',50,5,25,3],
 ['reap','Harvest','Hasat','Three or more borne off in a turn','Bir elde üç ya da daha çok toplama',40,4,20,2],
 ['shut','House Shut','Kapalı Ev','Gates on all six points of your home','Evindeki altı hane de kapı',120,10,45,5]
].map(a=>({k:a[0],n:t(a[1],a[2]),d:t(a[3],a[4]),p:a[5],h:a[6],lp:a[7],lh:a[8]}));
const FIG={};FIGS.forEach(f=>FIG[f.k]=f);
const RARE=[t('Common','Sıradan'),t('Uncommon','Seyrek'),t('Rare','Nadir'),t('Legend','Efsane')];
// ---------- matchboxes. Hooks: move (every move that counts), fig (a figure is scored), end (the turn's end), again (how many more times a move counts),
// start, won, hurt, rer, shop, sold, use, pass (moments of the run), mod (numbers the engine reads), flag (rules the engine reads)
const BOX={},BOXES=[];
const B=(k,c,r,n,tr,d,dt,o)=>{BOX[k]={k,c,r,n:t(n,tr),d:t(d,dt),...o};BOXES.push(k)};
const onf=(l,f)=>({fig:(E,b,k)=>{if(l.includes(k))f(E,b)}});
// common
B('horoz',4,0,'Rooster','Horoz','+5 heat','+5 ateş',{end:E=>E.H(5)});
B('vapur',4,0,'Ferry','Vapur','+50 pips','+50 sayı',{end:E=>E.P(50)});
B('cakmak',5,0,'Flint','Çakmaktaşı','Each Hit: +6 heat','Her Kırma: +6 ateş',onf(['hit'],E=>E.H(6)));
B('kilit',5,0,'Padlock','Asma Kilit','Each Gate: +5 heat','Her Kapı: +5 ateş',onf(['gate'],E=>E.H(5)));
B('anahtar',4,0,'Key','Anahtar','Each Gate: +45 pips','Her Kapı: +45 sayı',onf(['gate'],E=>E.P(45)));
B('yumruk',4,0,'Fist','Yumruk','Each Hit: +60 pips','Her Kırma: +60 sayı',onf(['hit'],E=>E.P(60)));
B('kurt',5,0,'Lone Wolf','Yalnız Kurt','+3 heat for each lone checker of yours','Her açık pulun için +3 ateş',{end:E=>E.bl&&E.H(3*E.bl)});
B('kiraz',5,0,'Cherries','Kiraz','Doubles: +12 heat','Çift: +12 ateş',onf(['twice'],E=>E.H(12)));
B('pabuc',5,0,'Old Slipper','Eski Pabuç','Each 1 or 2 played: +5 heat','Oynanan her 1 ve 2: +5 ateş',{move:(E,b,m)=>{if(m.v<3)E.H(5)}});
B('deve',5,0,'Camel','Deve','Each 5 or 6 played: +30 pips','Oynanan her 5 ve 6: +30 sayı',{move:(E,b,m)=>{if(m.v>4)E.P(30)}});
B('tavsan',5,0,'Hare','Tavşan','Runner: +12 heat','Koşu: +12 ateş',onf(['run'],E=>E.H(12)));
B('semsiye',5,0,'Umbrella','Şemsiye','No lone checker left: +9 heat','Açık pul kalmazsa +9 ateş',{end:E=>{if(!E.bl)E.H(9)}});
B('cay',5,0,'First Glass','İlk Çay','First roll of a table: +16 heat','Masanın ilk atışı: +16 ateş',{end:E=>{if(E.T.turn===1)E.H(16)}});
B('sandik',4,0,'Chest','Sandık','Each Tower: +70 pips','Her Kule: +70 sayı',onf(['tower'],E=>E.P(70)));
B('sepet',5,0,'Basket','Sepet','Each Bear-off: +7 heat and +10 pips','Her Toplama: +7 ateş, +10 sayı',onf(['off'],E=>{E.H(7);E.P(10)}));
B('balik',5,0,'Leaping Fish','Sıçrayan Balık','Each Comeback: +18 heat. The keeper hits more often','Her Giriş: +18 ateş. Ocakçı daha çok kırar',{fig:(E,b,k)=>{if(k==='back')E.H(18)},flag:'bait'});
B('merdiven',5,0,'Ladder','Merdiven','+2 heat for each gate you hold','Elindeki her kapı için +2 ateş',{end:E=>E.g&&E.H(2*E.g)});
B('terazi',5,0,'Scales','Terazi','Each odd number played: +4 heat','Oynanan her tek sayı: +4 ateş',{move:(E,b,m)=>{if(m.v&1)E.H(4)}});
B('zil',4,0,'Bell','Çıngırak','Each even number played: +28 pips','Oynanan her çift sayı: +28 sayı',{move:(E,b,m)=>{if(!(m.v&1))E.P(28)}});
B('bakkal',5,0,'Grocer’s Scoop','Bakkal Küreği','+4 coins after each table','Her masadan sonra +4 kuruş',{won:()=>4});
B('kese',5,0,'Purse','Kese','+3 pips for each coin you have','Her kuruşun için +3 sayı',{end:E=>{const n=Math.max(0,E.S.coins+E.c);if(n)E.P(3*n)}});
B('kedi',4,0,'Sleeping Cat','Uyuyan Kedi','Sells for 3 more after each table. +3 heat','Her masada satışı 3 artar. +3 ateş',{end:E=>E.H(3),won:(S,b)=>{b.sell=(b.sell||0)+3;return 0}});
B('davul',5,0,'Drum','Davul','+6 heat for each roll already played at this table','Bu masada oynanan her atış için +6 ateş',{end:E=>{if(E.T.turn>1)E.H(6*(E.T.turn-1))}});
B('saat',5,0,'Pocket Watch','Köstekli Saat','Last roll: +24 heat','Son atış: +24 ateş',{end:E=>{if(!E.T.rolls)E.H(24)}});
B('yelpaze',5,0,'Fan','Yelpaze','+4 heat for each re-roll left','Kalan her tekrar için +4 ateş',{end:E=>{if(E.T.rer)E.H(4*E.T.rer)}});
B('sapka',5,0,'Empty Hat','Boş Şapka','No re-roll left: +16 heat','Tekrar kalmadıysa +16 ateş',{end:E=>{if(!E.T.rer)E.H(16)}});
B('ip',5,0,'Clothes Line','Çamaşır İpi','Bridge, Wall, Great Wall: +12 heat','Köprü, Duvar, Sur: +12 ateş',onf(['bridge','wall','prime'],E=>E.H(12)));
B('soba',4,0,'Stove','Soba','+10 pips for each checker in your home','Evindeki her pul için +10 sayı',{end:E=>{const n=E.T.pos.filter(p=>p>0&&p<7).length;if(n)E.P(10*n)}});
B('serce',4,0,'Sparrow','Serçe','Each move that ends in your home: +28 pips','Evinde biten her hamle: +28 sayı',{move:(E,b,m)=>{if(m.to>0&&m.to<7)E.P(28)}});
B('bisiklet',4,0,'Bicycle','Bisiklet','Each move: +18 pips','Her hamle: +18 sayı',{move:E=>E.P(18)});
B('mum',5,0,'Candle','Mum','+24 heat, 2 less after each turn','+24 ateş, her elden sonra 2 azalır',{init:24,end:(E,b)=>E.H(b.n),after:(S,b)=>(b.n-=2)<=0,now:b=>'+'+b.n+t(' heat',' ateş')});
B('lokum',5,0,'Turkish Delight','Lokum','+160 pips, 10 less after each turn','+160 sayı, her elden sonra 10 azalır',{init:160,end:(E,b)=>E.P(b.n),after:(S,b)=>(b.n-=10)<=0,now:b=>'+'+b.n+t(' pips',' sayı')});
B('fare',5,0,'Mouse','Fare','Each Hit: +2 coins','Her Kırma: +2 kuruş',onf(['hit'],E=>E.C(2)));
B('kuyu',5,0,'Well','Kuyu','+8 heat for each keeper checker on the bar','Kırıkta bekleyen her ocakçı pulu: +8 ateş',{end:E=>{if(E.T.kbar)E.H(8*E.T.kbar)}});
B('radyo',5,0,'Radio','Radyo','+3 heat for each matchbox you own','Her kibrit kutusu için +3 ateş',{end:E=>E.H(3*E.boxes.length)});
B('corap',5,0,'Odd Sock','Tek Çorap','+8 heat for each empty box space','Her boş kutu yeri için +8 ateş',{end:E=>{const n=Math.max(0,slots(E.S)-E.boxes.length);if(n)E.H(8*n)}});
B('limon',5,0,'Lemon','Limon','Dice left unplayed add their numbers as heat','Oynanmayan zarların sayısı ateşe eklenir',{end:E=>{let n=0;E.T.dice.forEach(d=>{if(!d.u)n+=d.f});if(n)E.H(n)}});
B('cini',5,0,'Blue Tile','Çini','Landing on an even point: +12 pips, +2 heat','Çift numaralı haneye konmak: +12 sayı, +2 ateş',{move:(E,b,m)=>{if(m.to>0&&!(m.to&1)){E.P(12);E.H(2)}}});
B('nal',5,0,'Horseshoe','At Nalı','1 in 3: +30 heat','3’te 1: +30 ateş',{end:E=>{if(E.luck(1/3))E.H(30)}});
B('pusula',4,0,'Compass','Pusula','Each Escape: +60 pips, +6 heat','Her Kaçış: +60 sayı, +6 ateş',onf(['flee'],E=>{E.P(60);E.H(6)}));
B('yama',5,0,'Patch','Yama','Each plain checker that moves: +4 heat','Yürüyen her sade pul: +4 ateş',{move:(E,b,m)=>{if(!E.S.men[m.i].m)E.H(4)}});
B('tilki',4,0,'Fox','Tilki','+1 re-roll at every table. +2 heat','Her masada +1 tekrar. +2 ateş',{mod:{rer:1},end:E=>E.H(2)});
B('zarf',4,0,'Envelope','Zarf','1 in 2 after a table: a coffee cup','Masadan sonra 2’de 1: bir kahve fincanı',{won:(S,b)=>{if(chance(S,.5))gain(S,{t:'cup',k:rndCup(S)});return 0}});
B('kaplumbaga',5,0,'Tortoise','Kaplumbağa','Two moves or fewer: +50 pips, +6 heat','İki ya da daha az hamle: +50 sayı, +6 ateş',{end:E=>{if(E.n<3){E.P(50);E.H(6)}}});
B('incir',5,0,'Fig Tree','İncir Ağacı','+6 heat for each stack of four or more','Dört ve üstü her yığın için +6 ateş',{end:E=>{const n=E.T.own.filter((c,i)=>i>0&&i<25&&c>3).length;if(n)E.H(6*n)}});
B('gazete',5,0,'Newspaper','Gazete','+2 heat for each table won in this run','Bu oyunda alınan her masa için +2 ateş',{end:E=>{if(E.S.st.won)E.H(2*E.S.st.won)},now:(b,S)=>'+'+2*(S.st.won||0)+t(' heat',' ateş')});
B('dugme',5,0,'Button Box','Düğme Kutusu','+3 heat for each different figure in the turn','Eldeki her farklı şekil için +3 ateş',{end:E=>{const n=Object.keys(E.figs).length;if(n)E.H(3*n)}});
B('supurge',4,0,'Broom','Süpürge','Tidy: +90 pips','Derli Toplu: +90 sayı',onf(['tidy'],E=>E.P(90)));
B('tavuk',4,0,'Hen','Tavuk','1 in 3 after each turn: +3 coins','Her elden sonra 3’te 1: +3 kuruş',{end:E=>{if(E.luck(1/3))E.C(3)}});
B('minder',4,0,'Cushion','Minder','Unplayed dice: +25 pips each','Oynanmayan her zar: +25 sayı',{end:E=>{const n=E.T.dice.filter(d=>!d.u).length;if(n)E.P(25*n)}});
// uncommon
B('kizil',7,1,'Red Flame','Kızıl Alev','If you hit in the turn: ×2 heat','Elde kırma varsa: ×2 ateş',{end:E=>{if(E.hits)E.X(2)}});
B('kemer',7,1,'Stone Arch','Taş Kemer','If you made a gate: ×1.6 heat','Elde kapı aldıysan: ×1.6 ateş',{end:E=>{if(E.gates)E.X(1.6)}});
B('ikizler',7,1,'Twins','İkizler','Doubles: ×2 heat','Çift: ×2 ateş',{end:E=>{if(E.figs.twice)E.X(2)}});
B('mendil',7,1,'Handkerchief','Mendil','No lone checker left: ×1.75 heat','Açık pul kalmazsa: ×1.75 ateş',{end:E=>{if(!E.bl)E.X(1.75)}});
B('ayna',7,1,'Hand Mirror','El Aynası','The first move counts twice more','İlk hamle iki kez daha sayılır',{again:(E,b,m,j)=>j===0?2:0});
B('yanki',7,1,'Echo','Yankı','The last move counts twice more','Son hamle iki kez daha sayılır',{again:(E,b,m,j)=>j===E.n-1?2:0});
B('karinca',7,1,'Ant','Karınca','1, 2 and 3 count once more','1, 2 ve 3 bir kez daha sayılır',{again:(E,b,m)=>m.v<4?1:0});
B('kartal',7,1,'Eagle','Kartal','Gains +1 heat with every hit','Her kırmada +1 ateş kazanır',{init:2,fig:(E,b,k)=>{if(k==='hit')E.add(b,1)},end:(E,b)=>E.H(b.n),now:b=>'+'+b.n+t(' heat',' ateş')});
B('duvarci',6,1,'Mason','Duvarcı','Gains +10 pips with every gate','Her kapıda +10 sayı kazanır',{init:20,fig:(E,b,k)=>{if(k==='gate')E.add(b,10)},end:(E,b)=>E.P(b.n),now:b=>'+'+b.n+t(' pips',' sayı')});
B('sarmasik',7,1,'Ivy','Sarmaşık','Gains +2 heat with every Doubles','Her Çiftte +2 ateş kazanır',{init:3,fig:(E,b,k)=>{if(k==='twice')E.add(b,2)},end:(E,b)=>E.H(b.n),now:b=>'+'+b.n+t(' heat',' ateş')});
B('degirmen',7,1,'Windmill','Yel Değirmeni','Gains +2 heat with every bear-off','Her toplamada +2 ateş kazanır',{init:3,fig:(E,b,k)=>{if(k==='off')E.add(b,2)},end:(E,b)=>E.H(b.n),now:b=>'+'+b.n+t(' heat',' ateş')});
B('falci',7,1,'Fortune Teller','Falcı','×0.1 heat more for each cup drunk in this run','Bu oyunda içilen her fincan için ateşe ×0.1',{end:E=>{if(E.S.st.cup)E.X(1+.1*E.S.st.cup)},now:(b,S)=>'×'+num(1+.1*(S.st.cup||0))});
B('gelincik',6,1,'Poppy','Gelincik','Gains +4 heat for each table where nobody hit you','Kimse seni kırmadan biten her masada +4 ateş',{init:4,end:(E,b)=>E.H(b.n),won:(S,b)=>{if(!S.T.hurt)b.n+=4;return 0},now:b=>'+'+b.n+t(' heat',' ateş')});
B('sapan',6,1,'Slingshot','Sapan','+3 heat with every re-roll. Empties after the night’s last table','Her tekrarda +3 ateş. Gecenin son masasından sonra boşalır',{init:3,rer:(S,b)=>{b.n+=3},end:(E,b)=>E.H(b.n),won:(S,b)=>{if(S.table===2)b.n=3;return 0},now:b=>'+'+b.n+t(' heat',' ateş')});
B('koprucu',6,1,'Plank','Kalas','Gates side by side may skip one point. +4 heat','Yan yana kapılarda bir hane boş olabilir. +4 ateş',{flag:'gap',end:E=>E.H(4)});
B('kafes',7,1,'Bird Cage','Kuş Kafesi','×1.4 heat for each keeper checker on the bar','Kırıkta bekleyen her ocakçı pulu: ×1.4 ateş',{end:E=>{for(let i=0;i<E.T.kbar;i++)E.X(1.4)}});
B('ekmek',7,1,'Bread','Ekmek','+1 roll at every table','Her masada +1 atış',{mod:{roll:1}});
B('kalkan',6,1,'Shield','Kalkan','The keeper cannot hit you in your home. +6 heat','Ocakçı evindeki pulunu kıramaz. +6 ateş',{flag:'homesafe',end:E=>E.H(6)});
B('sunger',6,1,'Sponge','Sünger','Each time you are hit: +3 coins and +4 heat for good','Her kırılışında +3 kuruş ve kalıcı +4 ateş',{init:4,hurt:(S,b)=>{S.coins+=3;b.n+=4},end:(E,b)=>E.H(b.n),now:b=>'+'+b.n+t(' heat',' ateş')});
B('hazine',7,1,'Coin Jar','Para Kavanozu','+3 heat for every 5 coins','Her 5 kuruş için +3 ateş',{end:E=>{const n=Math.floor(Math.max(0,E.S.coins+E.c)/5);if(n)E.H(3*n)},now:(b,S)=>'+'+3*Math.floor(Math.max(0,S.coins)/5)+t(' heat',' ateş')});
B('raf',6,1,'Shelf','Duvar Rafı','+1 pocket. +8 heat for each cup or trick you hold','+1 cep. Taşıdığın her fincan ve hile: +8 ateş',{mod:{tray:1},end:E=>{if(E.S.items.length)E.H(8*E.S.items.length)}});
B('eskici',7,1,'Junk Cart','Eskici Arabası','Gains ×0.2 heat with each thing sold','Satılan her şeyde ×0.2 ateş kazanır',{init:1.2,sold:(S,b)=>{b.n=r2(b.n+.2)},end:(E,b)=>E.X(b.n),now:b=>'×'+num(b.n)});
B('kumsaati',7,1,'Hourglass','Kum Saati','Last roll: ×3 heat','Son atış: ×3 ateş',{end:E=>{if(!E.T.rolls)E.X(3)}});
B('gunes',7,1,'Sunrise','Gündoğumu','First roll of a table: ×2.5 heat','Masanın ilk atışı: ×2.5 ateş',{end:E=>{if(E.T.turn===1)E.X(2.5)}});
B('camci',6,1,'Glazier','Camcı','Glass never breaks. Each glass thing you own: +5 heat','Cam hiç kırılmaz. Her cam eşyan: +5 ateş',{flag:'noglass',end:E=>{const n=E.S.men.filter(m=>m.m==='glass').length+E.S.dice.filter(d=>d.k==='glass').length;E.H(4+5*n)}});
B('yonca',6,1,'Clover','Yonca','All chances are doubled. +5 heat','Bütün şanslar iki katı. +5 ateş',{flag:'luck',end:E=>E.H(5)});
B('mozaik',7,1,'Mosaic','Mozaik','+3 heat for each worked checker you own','Her işlemeli pulun için +3 ateş',{end:E=>{const n=E.S.men.filter(m=>m.m).length;if(n)E.H(3*n)},now:(b,S)=>'+'+3*S.men.filter(m=>m.m).length+t(' heat',' ateş')});
B('torba',7,1,'Marble Bag','Bilye Torbası','×1.25 heat for each special die you own','Her özel zarın için ×1.25 ateş',{end:E=>{const n=E.S.dice.filter(d=>d.k!=='plain').length;if(n)E.X(r2(1.25**n))}});
B('kilic',7,1,'Wooden Sword','Tahta Kılıç','At the keeper’s own table: ×2.5 heat','Ocakçının kendi masasında: ×2.5 ateş',{end:E=>{if(E.S.table===2)E.X(2.5)}});
B('kapici',5,1,'Doorman','Kapıcı','Sell it to silence the keeper’s rule. +4 heat','Sat, ocakçının kuralı sussun. +4 ateş',{end:E=>E.H(4),gone:S=>{if(S.T&&S.T.boss)S.T.mute=1}});
B('isporta',6,1,'Tray Seller','İşporta','The first two refreshes of every shop are free. +4 heat','Her tezgâhta ilk iki yenileme bedava. +4 ateş',{mod:{free:2},end:E=>E.H(4)});
B('veresiye',6,1,'Tab Book','Veresiye Defteri','You may owe up to 20 coins. +7 heat','20 kuruşa kadar borçlanabilirsin. +7 ateş',{mod:{debt:20},end:E=>E.H(7)});
B('hasatci',7,1,'Sickle','Orak','+6 heat for each checker already borne off','Toplanmış her pul için +6 ateş',{end:E=>{const n=E.T.own[0];if(n)E.H(6*n)}});
B('basamak',7,1,'Staircase','Basamak','Three dice in a row, like 3 4 5: ×2.5 heat','Sıralı üç zar, 3 4 5 gibi: ×2.5 ateş',{end:E=>{const f=new Set(E.T.dice.map(d=>d.f));for(const v of f)if(f.has(v+1)&&f.has(v+2)){E.X(2.5);return}}});
B('mahalle',7,1,'The Quarter','Mahalle','×1.2 heat for each common matchbox','Her sıradan kutu için ×1.2 ateş',{end:E=>{const n=E.boxes.filter(q=>!BOX[q.k].r).length;if(n)E.X(r2(1.2**n))}});
B('zincir',7,1,'Chain','Zincir','Each turn in a row with a gate: ×0.25 heat more','Arka arkaya kapı alınan her el: ateşe ×0.25',{init:1,end:(E,b)=>{if(E.gates)E.add(b,.25);else E.set(b,1);if(b.n>1)E.X(b.n)},now:b=>'×'+num(b.n)});
B('yolcu',6,1,'Traveller','Yolcu','Gains ×0.4 heat with each table passed by','Pas geçilen her masada ×0.4 ateş kazanır',{init:1.2,pass:(S,b)=>{b.n=r2(b.n+.4)},end:(E,b)=>E.X(b.n),now:b=>'×'+num(b.n)});
B('bekci',6,1,'Night Watchman','Gece Bekçisi','A hit gives one re-roll back. +4 heat','Kırınca bir tekrar geri gelir. +4 ateş',{end:E=>{E.H(4);if(E.hits)E.later(S=>{S.T.rer++})}});
B('sabir',7,1,'Prayer Beads','Tespih','No re-roll used at this table: ×1.75 heat','Bu masada tekrar kullanmadıysan: ×1.75 ateş',{end:E=>{if(!E.T.rused)E.X(1.75)}});
B('ucurtma',7,1,'Kite','Uçurtma','Every move after the second: ×1.3 heat','İkinciden sonraki her hamle: ×1.3 ateş',{move:(E,b,m)=>{if(E.j>1)E.X(1.3)}});
B('hancer',7,1,'Penknife','Çakı','Raid: ×3 heat. Hit: +3 heat','Baskın: ×3 ateş. Kırma: +3 ateş',{fig:(E,b,k)=>{if(k==='hit')E.H(3);if(k==='raid')E.X(3)}});
B('minare',7,1,'Pigeon Tower','Güvercin Kulesi','×1.35 heat for each stack of four or more','Dört ve üstü her yığın: ×1.35 ateş',{end:E=>{E.T.own.forEach((c,i)=>{if(i>0&&i<25&&c>3)E.X(1.35)})}});
B('gozluk',6,1,'Spectacles','Gözlük','A 6 may be played as 1, a 1 as 6. +5 heat','6’lar 1, 1’ler 6 gibi oynanabilir. +5 ateş',{flag:'flip',end:E=>E.H(5)});
B('yagmur',6,1,'Rain','Yağmur','After Doubles the keeper waits. +6 heat','Çiftten sonra ocakçı bekler. +6 ateş',{flag:'rain',end:E=>E.H(6)});
B('simitci',6,1,'Simit Seller','Simitçi','Each table begins with a trick, if there is room','Yer varsa her masa bir hileyle başlar',{start:(S,b)=>{gain(S,{t:'trick',k:rndTrick(S)})},end:E=>E.H(2)});
B('kapan',6,1,'Mousetrap','Fare Kapanı','Each Gate: +1 coin, +2 heat','Her Kapı: +1 kuruş, +2 ateş',onf(['gate'],E=>{E.C(1);E.H(2)}));
B('manti',7,1,'Dumpling Pot','Mantı Tenceresi','If pips pass 100: +18 heat','Sayı 100’ü geçerse: +18 ateş',{end:E=>{if(E.p>100)E.H(18)}});
// rare
B('golge',10,2,'Shadow','Gölge','Does what the box on its right does','Sağındaki kutu ne yaparsa onu yapar',{copy:(l,i)=>l[i+1]});
B('fener',10,2,'Lantern','Fener','Does what the first box on the left does','En soldaki kutu ne yaparsa onu yapar',{copy:(l,i)=>i?l[0]:null});
B('fincan',9,2,'Deep Cup','Derin Hokka','+1 plain die in every throw','Her atışta +1 düz zar',{mod:{dice:1}});
B('ucayak',10,2,'Trivet','Sacayağı','You may play three dice','Üç zar oynayabilirsin',{mod:{play:1}});
B('tekkale',8,2,'Stilts','Tahta Bacak','A lone checker counts as a gate in rows. +5 heat','Sıralarda açık pul da kapı sayılır. +5 ateş',{flag:'solo',end:E=>E.H(5)});
B('hoca',9,2,'Tall Hat','Uzun Külah','Every cup raises two levels','Her fincan iki kademe yükseltir',{flag:'cup2',end:E=>E.H(3)});
B('sahin',9,2,'Falcon','Şahin','×0.4 heat more for each hit at this table','Bu masadaki her kırma için ateşe ×0.4',{end:E=>{const n=E.T.hits+E.hits;if(n)E.X(r2(1+.4*n))}});
B('perde',9,2,'Curtain','Perde','Last roll: every move counts twice more','Son atış: her hamle iki kez daha sayılır',{again:E=>E.T.rolls?0:2});
B('dokuzcan',8,2,'Nine Lives','Dokuz Can','Saves you once if you have a quarter of the target, then burns','Hedefin dörtte biri varsa bir kez kurtarır, sonra yanar',{flag:'save',end:E=>E.H(4)});
B('tektas',9,2,'Solitaire','Tektaş','One move only: ×4 heat','Yalnız bir hamle: ×4 ateş',{end:E=>{if(E.n===1)E.X(4)}});
B('demet',9,2,'Bouquet','Demet','×0.2 heat more for each different figure in the turn','Eldeki her farklı şekil için ateşe ×0.2',{end:E=>{const n=Object.keys(E.figs).length;if(n)E.X(r2(1+.2*n))}});
B('demlik',9,2,'Teapot','Demlik','A tenth of the pips is added to the heat','Sayının onda biri ateşe eklenir',{end:E=>{const n=Math.floor(E.p/10);if(n)E.H(n)}});
B('kuyumcu',9,2,'Goldsmith','Kuyumcu','×1.2 heat for each worked checker standing in a gate','Kapıda duran her işlemeli pul: ×1.2 ateş',{end:E=>{let n=0;E.T.pos.forEach((p,i)=>{if(p>0&&p<25&&E.S.men[i].m&&E.T.own[p]>1)n++});if(n)E.X(r2(1.2**n))}});
B('hisar',9,2,'Fortress','Hisar','Bridge: ×2, Wall: ×3, Great Wall: ×5 heat','Köprü: ×2, Duvar: ×3, Sur: ×5 ateş',{end:E=>{const f=E.figs;if(f.prime)E.X(5);else if(f.wall)E.X(3);else if(f.bridge)E.X(2)}});
B('tac',10,2,'Tin Crown','Teneke Taç','Gains ×0.5 heat for each keeper beaten','Yenilen her ocakçı için ×0.5 ateş kazanır',{init:1.5,won:(S,b)=>{if(S.table===2)b.n=r2(b.n+.5);return 0},end:(E,b)=>E.X(b.n),now:b=>'×'+num(b.n)});
B('firtina',9,2,'Storm','Fırtına','Doubles give six moves instead of four','Çift, dört yerine altı hamle verir',{mod:{dbl:2}});
B('sis',8,2,'Fog','Sis','After a hit the keeper waits. +8 heat','Kırdıktan sonra ocakçı bekler. +8 ateş',{flag:'fog',end:E=>E.H(8)});
B('cark',9,2,'Wheel','Çark','Every 4th turn: ×5 heat','Her 4. el: ×5 ateş',{end:E=>{if(E.S.st.turn%4===3)E.X(5)},now:(b,S)=>{const n=3-(S.st.turn||0)%4;return n?n+t(' to go',' el var'):t('Now','Şimdi')}});
B('yangin',8,2,'House Fire','Yangın','Each table burns the box on its right and takes three times its price as heat','Her masada sağındaki kutuyu yakar, fiyatının üç katı ateş alır',{init:5,start:(S,b)=>{const i=S.boxes.indexOf(b),q=S.boxes[i+1];if(q&&!q.stick){b.n+=3*sellOf(S,q)*2;S.boxes.splice(i+1,1);note(S,'burnt',1)}},end:(E,b)=>E.H(b.n),now:b=>'+'+b.n+t(' heat',' ateş')});
B('kasa',8,2,'Crate','Tahta Kasa','Each table begins with a new common box, if there is room','Yer varsa her masa yeni bir sıradan kutuyla başlar',{start:(S,b)=>{if(S.boxes.length<slots(S)){const k=rndBox(S,0);if(k)addBox(S,k)}},end:E=>E.H(6)});
B('uyku',9,2,'Pillow','Yastık','Each die left unplayed: ×1.5 heat','Oynanmayan her zar: ×1.5 ateş',{end:E=>{E.T.dice.forEach(d=>{if(!d.u)E.X(1.5)})}});
B('pervane',9,2,'Moth','Pervane','If heat passes 40: ×2','Ateş 40’ı geçerse: ×2',{end:E=>{if(E.h>40)E.X(2)}});
B('sesbes',9,2,'High Collar','Kolalı Yaka','Each 6 played: ×1.4 heat','Oynanan her 6: ×1.4 ateş',{move:(E,b,m)=>{if(m.v===6)E.X(1.4)}});
B('pire',9,2,'Flea','Pire','Each 1 played: ×1.75 heat','Oynanan her 1: ×1.75 ateş',{move:(E,b,m)=>{if(m.v===1)E.X(1.75)}});
B('koc',9,2,'Ram','Koç','You may hit the keeper’s gates of two. Hit: +4 heat','Ocakçının iki pullu kapıları kırılabilir. Kırma: +4 ateş',{flag:'ram',fig:(E,b,k)=>{if(k==='hit')E.H(4)}});
// legends
B('anka',20,3,'Phoenix','Anka','Gains ×0.1 heat with every re-roll','Her tekrarda ×0.1 ateş kazanır',{init:2,rer:(S,b)=>{b.n=r2(b.n+.1)},end:(E,b)=>E.X(b.n),now:b=>'×'+num(b.n)});
B('sahmeran',20,3,'Shahmaran','Şahmeran','×0.5 heat more for each gate you hold','Elindeki her kapı için ateşe ×0.5',{end:E=>{if(E.g)E.X(1+.5*E.g)}});
B('tepegoz',20,3,'One-Eyed Giant','Tepegöz','Every 1 thrown turns into a 6. Each 6 played: ×1.5 heat','Atılan her 1, 6’ya döner. Oynanan her 6: ×1.5 ateş',{flag:'six',move:(E,b,m)=>{if(m.v===6)E.X(1.5)}});
B('simurg',20,3,'Thirty Birds','Otuz Kuş','Every move counts twice more','Her hamle iki kez daha sayılır',{again:()=>2});
B('keloglan',20,3,'Bald Boy','Keloğlan','Each plain checker that moves: ×1.4 heat','Yürüyen her sade pul: ×1.4 ateş',{move:(E,b,m)=>{if(!E.S.men[m.i].m)E.X(1.4)}});
B('esek',20,3,'Backward Donkey','Ters Eşek','+2 rolls, +2 re-rolls, ×1.5 heat','+2 atış, +2 tekrar, ×1.5 ateş',{mod:{roll:2,rer:2},end:E=>E.X(1.5)});
B('perdeci',20,3,'Shadow Player','Hayalî','The keeper’s rule never works. ×2 heat','Ocakçının kuralı hiç işlemez. ×2 ateş',{flag:'norule',end:E=>E.X(2)});
B('ejder',20,3,'Seven Heads','Yedi Başlı','×1.25 heat for each matchbox you own','Her kibrit kutusu için ×1.25 ateş',{end:E=>E.X(r2(1.25**E.boxes.length))});
// ---------- finishes of a box or a checker
const EDS={gilt:{n:t('Gilded','Yaldızlı'),d:t('+50 pips','+50 sayı'),c:2,do:E=>E.P(50)},hot:{n:t('Glowing','Kor'),d:t('+10 heat','+10 ateş'),c:3,do:E=>E.H(10)},opal:{n:t('Opal','Opal'),d:t('×1.5 heat','×1.5 ateş'),c:5,do:E=>E.X(1.5)},
 night:{n:t('Moonlit','Mehtaplı'),d:t('Takes no box space','Kutu yeri kaplamaz'),dm:t('Moving it gives a re-roll back, once a turn','Yürüyünce bir tekrar geri verir, elde bir kez'),c:5}};
// ---------- checkers: thirteen materials and nine seals
const MAN={},MANS=[];const M_=(k,n,tr,d,dt,o={})=>{MAN[k]={k,n:t(n,tr),d:t(d,dt),...o};MANS.push(k)};
M_('copper','Copper','Bakır','+35 pips when it moves','Yürüyünce +35 sayı',{move:E=>E.P(35)});
M_('ember','Ember','Köz','+5 heat when it moves','Yürüyünce +5 ateş',{move:E=>E.H(5)});
M_('glass','Glass','Cam','×2 heat when it moves. 1 in 5 it cracks and turns plain','Yürüyünce ×2 ateş. 5’te 1 çatlar, sade pul olur',{move:(E,m)=>{E.X(2);if(!E.flag.noglass&&E.luck(.2))E.crack(m.i)}});
M_('steel','Steel','Çelik','×1.4 heat while it rests in a gate','Kapıda dinlenirken ×1.4 ateş',{rest:(E,i,g)=>{if(g)E.X(1.4)}});
M_('gold','Gold','Altın','2 coins if it stands in a gate when the table ends','Masa biterken kapıdaysa 2 kuruş',{won:(S,i,g)=>g?2:0});
M_('lead','Lead','Kurşun','The keeper cannot hit it. +15 pips when it moves','Ocakçı onu kıramaz. Yürüyünce +15 sayı',{move:E=>E.P(15)});
M_('amber','Amber','Kehribar','When it moves, 1 in 4: +25 heat, 1 in 12: +15 coins','Yürüyünce 4’te 1 +25 ateş, 12’de 1 +15 kuruş',{move:E=>{if(E.luck(.25))E.H(25);if(E.luck(1/12))E.C(15)}});
M_('feather','Feather','Tüy','It may go one point further. +3 heat when it moves','Bir hane fazla gidebilir. Yürüyünce +3 ateş',{move:E=>E.H(3)});
M_('twin','Double-decker','Çift Katlı','Counts as two checkers: a gate on its own','İki pul sayılır: tek başına kapıdır',{});
M_('ghost','Ghost','Hayalet','It lands on keeper gates and hits one. +4 heat when it moves','Ocakçının kapısına konar, birini kırar. Yürüyünce +4 ateş',{move:E=>E.H(4)});
M_('pearl','Pearl','Sedef','When it moves: +2 heat for each gate you hold','Yürüyünce elindeki her kapı için +2 ateş',{move:E=>{if(E.g)E.H(2*E.g)}});
M_('pepper','Pepper','Biber','When it moves: heat by the number of the die','Yürüyünce zarın sayısı kadar ateş',{move:(E,m)=>E.H(m.v)});
M_('clay','Clay','Toprak','+10 pips when it moves, and 5 more for good','Yürüyünce +10 sayı, her seferinde kalıcı 5 fazlası',{move:(E,m)=>{const q=E.S.men[m.i];E.P(10+(q.g||0));E.later(()=>{q.g=(q.g||0)+5})}});
const SEAL={},SEALS=[];const S_=(k,n,tr,d,dt)=>{SEAL[k]={k,n:t(n,tr),d:t(d,dt)};SEALS.push(k)};
S_('red','Red Seal','Kırmızı Mühür','Its move counts once more','Hamlesi bir kez daha sayılır');
S_('coin','Coin Seal','Para Mührü','2 coins when it moves','Yürüyünce 2 kuruş');
S_('blue','Blue Seal','Mavi Mühür','In your home when the table ends: a coffee cup','Masa biterken evindeyse bir kahve fincanı');
S_('violet','Violet Seal','Mor Mühür','When it is hit: a trick','Kırılınca bir hile');
S_('green','Green Seal','Yeşil Mühür','When it hits: a re-roll','Kırınca bir tekrar');
S_('black','Black Seal','Kara Mühür','Standing alone at the end: ×1.5 heat','El sonunda tek başına duruyorsa ×1.5 ateş');
S_('white','White Seal','Beyaz Mühür','After it is borne off it comes back to your sixth point','Toplanınca altıncı hanene geri gelir');
S_('moon','Moon Seal','Ay Mührü','When it makes a gate, 1 in 5: Gate goes up a level','Kapı alınca 5’te 1: Kapı bir kademe yükselir');
S_('star','Star Seal','Yıldız Mührü','When it bears off: ×1.5 heat','Toplanınca ×1.5 ateş');
// ---------- dice
const DIE={},DICE=[];const D_=(k,c,r,n,tr,d,dt,o={})=>{DIE[k]={k,c,r,n:t(n,tr),d:t(d,dt),f:[1,2,3,4,5,6],...o};DICE.push(k)};
D_('plain',2,0,'Plain Die','Düz Zar','An honest die','Dürüst bir zar');
D_('low',4,0,'Light Die','Hafif Zar','Only 1, 2 and 3. +4 heat when played','Yalnız 1, 2, 3. Oynanınca +4 ateş',{f:[1,1,2,2,3,3],play:E=>E.H(4)});
D_('high',4,0,'Heavy Die','Ağır Zar','Only 4, 5 and 6. +10 pips when played','Yalnız 4, 5, 6. Oynanınca +10 sayı',{f:[4,4,5,5,6,6],play:E=>E.P(10)});
D_('sixes',6,1,'Loaded Die','Hileli Zar','Four sides of six','Dört yüzü altı',{f:[3,5,6,6,6,6],play:E=>E.H(3)});
D_('aces',6,1,'Ace Die','Yek Zarı','Four sides of one. A 1 gives +8 heat','Dört yüzü bir. Her 1 +8 ateş',{f:[1,1,1,1,3,6],play:(E,m)=>{if(m.v===1)E.H(8)}});
D_('odd',4,0,'Odd Die','Tek Zar','Only 1, 3 and 5. +4 heat when played','Yalnız 1, 3, 5. Oynanınca +4 ateş',{f:[1,1,3,3,5,5],play:E=>E.H(4)});
D_('even',4,0,'Even Die','Çift Zar','Only 2, 4 and 6. +25 pips when played','Yalnız 2, 4, 6. Oynanınca +25 sayı',{f:[2,2,4,4,6,6],play:E=>E.P(25)});
D_('glass',6,1,'Glass Die','Cam Zar','×2 heat when played. 1 in 6 it breaks and a plain die comes','Oynanınca ×2 ateş. 6’da 1 kırılır, yerine düz zar gelir',{play:(E,m)=>{E.X(2);if(!E.flag.noglass&&E.luck(1/6))E.shatter(m.d)}});
D_('burn',5,1,'Burning Die','Yanan Zar','+14 heat when played, costs a coin','Oynanınca +14 ateş, bir kuruşa mal olur',{play:E=>{E.H(14);E.C(-1)}});
D_('blank',6,1,'Blank Die','Boş Zar','Shows whatever the first die shows','İlk zar ne gösterirse onu gösterir',{late:(l,j)=>j?l[0].f:l[1]?l[1].f:1,play:E=>E.H(2)});
D_('magnet',6,1,'Magnet Die','Mıknatıs Zar','Jumps to the highest number on the table','Masadaki en büyük sayıya döner',{late:(l,j)=>Math.max(1,...l.filter((d,i)=>i!==j).map(d=>d.f)),play:E=>E.P(15)});
D_('copper',4,0,'Copper Die','Bakır Zar','+40 pips when played','Oynanınca +40 sayı',{play:E=>E.P(40)});
D_('ember',4,0,'Ember Die','Köz Zar','+6 heat when played','Oynanınca +6 ateş',{play:E=>E.H(6)});
D_('gold',5,0,'Gold Die','Altın Zar','+2 coins when played','Oynanınca +2 kuruş',{play:E=>E.C(2)});
D_('steel',6,1,'Steel Die','Çelik Zar','×1.75 heat when left unplayed','Oynanmazsa ×1.75 ateş',{held:E=>E.X(1.75)});
D_('velvet',4,0,'Velvet Die','Kadife Zar','+60 pips when left unplayed','Oynanmazsa +60 sayı',{held:E=>E.P(60)});
D_('clay',5,1,'Clay Die','Toprak Zar','+10 pips when played, and 6 more for good','Oynanınca +10 sayı, her seferinde kalıcı 6 fazlası',{play:(E,m)=>{const q=E.S.dice[m.d];E.P(10+(q.g||0));E.later(()=>{q.g=(q.g||0)+6})}});
D_('pepper',5,1,'Pepper Die','Biberli Zar','Heat by twice its number when played','Oynanınca sayısının iki katı ateş',{play:(E,m)=>E.H(2*m.v)});
D_('giant',5,0,'Giant Die','Koca Zar','Its number counts six times in pips','Sayısı altı kat sayı yazar',{play:(E,m)=>E.P(5*m.v)});
D_('feather',5,1,'Feather Die','Tüy Zar','May be played one lower. +3 heat','Bir eksiği de oynanır. +3 ateş',{alt:v=>v>1?[v-1]:[],play:E=>E.H(3)});
D_('long',5,1,'Long Die','Uzun Zar','7, 8 and 9','7, 8 ve 9',{f:[7,7,8,8,9,9],play:E=>E.P(20)});
D_('back',5,1,'Backward Die','Ters Zar','Its checker walks backwards. +8 heat','Pulu geri geri yürütür. +8 ateş',{rev:1,play:E=>E.H(8)});
D_('ice',5,1,'Frozen Die','Buz Zar','Keeps its number until you re-roll it. +4 heat','Yeniden atana kadar sayısını korur. +4 ateş',{ice:1,play:E=>E.H(4)});
D_('sleeve',8,2,'Sleeve Die','Yen Zarı','1 to 3. Playing it does not count as one of your two','1’den 3’e. Oynamak iki hakkından yemez',{f:[1,1,2,2,3,3],free:1});
D_('count',4,0,'Counting Die','Sayan Zar','6, 5, 4, 3, 2, 1 in this order, then again. +3 heat','Sırayla 6, 5, 4, 3, 2, 1, sonra baştan. +3 ateş',{seq:1,play:E=>E.H(3)});
D_('thief',5,1,'Thief Die','Hırsız Zar','A hit with it: +5 coins','Onunla kırınca +5 kuruş',{play:(E,m)=>{if(m.hit)E.C(5);E.H(2)}});
D_('hammer',7,2,'Hammer Die','Çekiç Zar','Hits gates of two as well. A hit with it: ×1.75 heat','İki pullu kapıyı da kırar. Onunla kırınca ×1.75 ateş',{ram:1,play:(E,m)=>{if(m.hit)E.X(1.75)}});
D_('mason',6,1,'Mason’s Die','Duvarcı Zarı','A gate made with it: ×1.75 heat','Onunla kapı alınca ×1.75 ateş',{play:(E,m)=>{if(m.gate)E.X(1.75)}});
D_('lucky',6,1,'Lucky Die','Uğurlu Zar','When played, 1 in 3: +30 heat','Oynanınca 3’te 1: +30 ateş',{play:E=>{if(E.luck(1/3))E.H(30)}});
D_('moon',6,1,'Moon Die','Ay Zarı','When left unplayed, 1 in 5: a coffee cup','Oynanmazsa 5’te 1: bir kahve fincanı',{held:E=>{E.H(4);if(E.luck(.2))E.later(S=>gain(S,{t:'cup',k:rndCup(S)}))}});
D_('cube',8,2,'Doubling Cube','Vido Zarı','×2 heat if it shows an even number and is played','Çift gelir ve oynanırsa ×2 ateş',{play:(E,m)=>{if(!(E.T.dice[m.d].f&1))E.X(2)}});
D_('twin',8,2,'Twin Die','İkiz Zar','Its move counts once more','Hamlesi bir kez daha sayılır',{again:1});
D_('ladder',5,1,'Climbing Die','Tırmanan Zar','+3 heat, 3 more each time it is played at this table','+3 ateş, bu masada her oynanışında 3 fazlası',{play:(E,m)=>{const d=E.T.dmem;E.H(3+3*(d[m.d]||0));E.later(S=>{d[m.d]=(d[m.d]||0)+1})}});
// ---------- tricks: one-use cards. men, dice, box: how many must be chosen
const TRICK={},TRICKS=[];const T_=(k,n,tr,d,dt,o={})=>{TRICK[k]={k,c:3,n:t(n,tr),d:t(d,dt),...o};TRICKS.push(k)};
const paint=(k,n,tr,q)=>{const s=(q>1?t('Up to '+q+' checkers become ','En çok '+q+' pul '):t('One checker becomes ','Bir pul '))+MAN[k].n+t('',' olur')+'. '+MAN[k].d;T_('m_'+k,n,tr,s,s,{men:q,mat:k,use:(S,m)=>m.forEach(i=>{S.men[i].m=k;S.men[i].g=0})})};
paint('copper','Coppersmith','Bakırcı',3);paint('ember','Tongs','Maşa',3);paint('glass','Glassblower','Cam Üfleyici',1);paint('steel','Anvil','Örs',1);paint('gold','Gold Leaf','Altın Varak',2);paint('lead','Plumb Line','Şakul',2);
paint('amber','Old Resin','Reçine',2);paint('feather','Quill','Tüy Kalem',2);paint('twin','Glue Pot','Tutkal',1);paint('ghost','White Sheet','Beyaz Çarşaf',2);paint('pearl','Oyster','İstiridye',2);paint('pepper','Pepper Mill','Biber Değirmeni',2);paint('clay','Potter’s Wheel','Çömlekçi Çarkı',2);
T_('cups','Sugar Bowl','Şekerlik','Two coffee cups','İki kahve fincanı',{room:1,use:S=>{for(let i=0;i<2;i++)gain(S,{t:'cup',k:rndCup(S)})}});
T_('tricks','Two Sleeves','Çift Yen','Two other tricks','İki başka hile',{room:1,use:S=>{for(let i=0;i<2;i++)gain(S,{t:'trick',k:rndTrick(S,'tricks')})}});
T_('money','Double Bottom','Çift Dip','Doubles your coins, 20 at most','Kuruşlarını ikiye katlar, en çok 20',{use:S=>{S.coins+=Math.min(20,Math.max(0,S.coins))}});
T_('worth','Pawn Ticket','Rehin Fişi','Coins worth all your boxes, 40 at most','Kutularının değeri kadar kuruş, en çok 40',{use:S=>{S.coins+=Math.min(40,S.boxes.reduce((n,b)=>n+sellOf(S,b),0))}});
T_('box','Strike a Light','Kibrit Çak','A random matchbox','Rastgele bir kibrit kutusu',{slot:1,use:S=>{const k=rndBox(S);if(k)addBox(S,k)}});
T_('finish','Varnish','Cila','1 in 3: a box gets a finish','3’te 1: bir kutu cila kazanır',{can:S=>S.boxes.some(b=>!b.ed),use:S=>{const l=S.boxes.filter(b=>!b.ed);if(l.length&&chance(S,1/3)){const b=l[rnd(S,'fin')*l.length|0],r=rnd(S,'fin');b.ed=r<.5?'gilt':r<.85?'hot':'opal';return true}return 'miss'}});
T_('die','File','Törpü','One die becomes a random special die','Bir zar rastgele özel bir zar olur',{dice:1,use:(S,m,d)=>{S.dice[d[0]]={k:rndDie(S),id:S.nid++}}});
T_('dcopy','Mould','Kalıp','The first die chosen becomes a copy of the second','Seçilen ilk zar ikincinin kopyası olur',{dice:2,exact:1,use:(S,m,d)=>{S.dice[d[0]]={...S.dice[d[1]],id:S.nid++}}});
T_('mcopy','Tracing Paper','Aydınger','The first checker chosen becomes a copy of the second','Seçilen ilk pul ikincinin kopyası olur',{men:2,exact:1,use:(S,m)=>{S.men[m[0]]={...S.men[m[1]],id:S.nid++}}});
for(const[k,n,tr]of[['red','Red Wax','Kırmızı Balmumu'],['coin','Coin Press','Para Presi'],['blue','Blue Ink','Mavi Mürekkep'],['green','Green Stamp','Yeşil Damga'],['white','Chalk','Tebeşir'],['black','Soot','İs']])
 T_('s_'+k,n,tr,'One checker gets the '+SEAL[k].n+'. '+SEAL[k].d,'Bir pul '+SEAL[k].n+' kazanır. '+SEAL[k].d,{men:1,seal:k,use:(S,m)=>{S.men[m[0]].s=k}});
// dark tricks: strong, with a price
const DARK=[];const X_=(k,n,tr,d,dt,o)=>{T_(k,n,tr,d,dt,{dark:1,c:4,...o});TRICKS.pop();DARK.push(k)};
X_('soul','Blue Flame','Mavi Alev','A legend','Bir efsane',{slot:1,use:S=>{const k=rndBox(S,3);if(k)addBox(S,k)}});
X_('levels','Coffee Flood','Kahve Seli','Every figure goes up a level','Bütün şekiller bir kademe yükselir',{use:S=>{FIGS.forEach(f=>S.lv[f.k]++)}});
X_('moonbox','Eclipse','Tutulma','A random box becomes Moonlit. One roll fewer from now on','Rastgele bir kutu Mehtaplı olur. Bundan sonra bir atış eksik',{can:S=>S.boxes.some(b=>!b.ed)&&S.base.roll>2,use:S=>{const l=S.boxes.filter(b=>!b.ed);if(!l.length)return 'miss';l[rnd(S,'fin')*l.length|0].ed='night';S.base.roll--}});
X_('opalbox','Oil on Water','Suda Yağ','One box becomes Opal, another one burns','Bir kutu Opal olur, bir başkası yanar',{can:S=>S.boxes.some(b=>!b.ed),use:S=>{const l=S.boxes.filter(b=>!b.ed);if(!l.length)return 'miss';const b=l[rnd(S,'fin')*l.length|0];b.ed='opal';const o=S.boxes.filter(q=>q!==b&&!q.stick);if(o.length)S.boxes.splice(S.boxes.indexOf(o[rnd(S,'fin')*o.length|0]),1)}});
X_('rarebox','Last Match','Son Kibrit','A rare box. Your coins go to zero','Nadir bir kutu. Kuruşların sıfırlanır',{slot:1,use:S=>{const k=rndBox(S,2);if(k)addBox(S,k);S.coins=Math.min(0,S.coins)}});
X_('cast','Cast Iron','Dökme Demir','Every die becomes a copy of the chosen one. One re-roll fewer from now on','Bütün zarlar seçilenin kopyası olur. Bundan sonra bir tekrar eksik',{dice:1,use:(S,m,d)=>{S.dice=S.dice.map(()=>({...S.dice[d[0]],id:S.nid++}));S.base.rer=Math.max(0,S.base.rer-1)}});
X_('bath','Hot Bath','Hamam','Five random plain checkers get random materials','Beş sade pul rastgele işlenir',{can:S=>S.men.some(m=>!m.m),use:S=>{for(let i=0;i<5;i++){const l=S.men.filter(m=>!m.m);if(l.length)l[rnd(S,'men')*l.length|0].m=MANS[rnd(S,'men')*MANS.length|0]}}});
X_('ring','Signet Ring','Yüzük Mührü','Three chosen checkers get random seals','Seçilen üç pul rastgele mühür kazanır',{men:3,use:(S,m)=>m.forEach(i=>{S.men[i].s=SEALS[rnd(S,'men')*SEALS.length|0]})});
X_('double','Carbon Copy','Karbon Kopya','One box is copied, the others burn','Bir kutu kopyalanır, diğerleri yanar',{can:S=>S.boxes.length>0,box:1,use:(S,m,d,b)=>{const q=S.boxes[b],keep=S.boxes.filter(o=>o===q||o.stick);S.boxes=keep;S.boxes.push({...q,id:S.nid++,ed:q.ed==='night'?null:q.ed})}});
// ---------- rights of a regular (vouchers): the second of each pair needs the first
const RIGHT={},RIGHTS=[];const R_=(k,need,n,tr,d,dt,o={})=>{RIGHT[k]={k,need,c:10,n:t(n,tr),d:t(d,dt),...o};RIGHTS.push(k)};
R_('shelf',0,'Second Tray','İkinci Tepsi','+1 thing in the shop','Tezgâhta +1 mal',{mod:{shop:1}});R_('shelf2','shelf','Whole Suitcase','Bütün Bavul','+1 thing more in the shop','Tezgâhta +1 mal daha',{mod:{shop:1}});
R_('off',0,'Regular’s Price','Müdavim Fiyatı','Everything is 25% cheaper','Her şey %25 ucuz');R_('off2','off','Family Price','Akraba Fiyatı','Everything is 50% cheaper','Her şey %50 ucuz');
R_('fresh',0,'Quick Hands','Eli Çabuk','Refresh costs 2 less','Yenileme 2 kuruş ucuz',{mod:{fresh:2}});R_('fresh2','fresh','Bottomless Case','Dipsiz Bavul','Refresh costs 2 less again','Yenileme 2 kuruş daha ucuz',{mod:{fresh:2}});
R_('pocket',0,'Deep Pocket','Derin Cep','+1 pocket for cups and tricks','Fincan ve hileler için +1 cep',{mod:{tray:1}});R_('pocket2','pocket','Coat Lining','Ceket Astarı','+1 pocket more','+1 cep daha',{mod:{tray:1}});
R_('coffee',0,'Coffee on the House','Kahveler Müesseseden','Cups come to the shop twice as often','Tezgâha iki kat fincan gelir');R_('coffee2','coffee','Own Cup','Kendi Fincanın','Every cup parcel holds the cup of your most played figure','Her fincan paketinde en çok yaptığın şeklin fincanı vardır');
R_('sleeve',0,'Wide Sleeves','Bol Yenler','Tricks come to the shop twice as often','Tezgâha iki kat hile gelir');R_('sleeve2','sleeve','Black Lining','Kara Astar','Dark tricks may come to the shop','Tezgâha kara hileler gelebilir');
R_('again',0,'Shaker','Zar Hokkası','+1 re-roll at every table','Her masada +1 tekrar',{mod:{rer:1}});R_('again2','again','Leather Shaker','Deri Hokka','+1 re-roll more','+1 tekrar daha',{mod:{rer:1}});
R_('chair',0,'Own Chair','Kendi Sandalyen','+1 roll at every table','Her masada +1 atış',{mod:{roll:1}});R_('chair2','chair','Window Table','Cam Kenarı','+1 roll more','+1 atış daha',{mod:{roll:1}});
R_('save',0,'Savings Tin','Kumbara','Interest up to 8 coins','Faiz 8 kuruşa kadar',{mod:{int:3}});R_('save2','save','Post Office Book','Cüzdan Defteri','Interest up to 12 coins','Faiz 12 kuruşa kadar',{mod:{int:4}});
R_('shine',0,'Polish Rag','Parlatma Bezi','Finishes come twice as often','Cilalılar iki kat sık gelir');R_('shine2','shine','Wall Shelf','Kibrit Rafı','+1 space for matchboxes','Kibrit kutuları için +1 yer',{mod:{slot:1}});
R_('dicer',0,'Dice Maker','Zarcı','Special dice come to the shop twice as often','Tezgâha iki kat özel zar gelir');R_('dicer2','dicer','Third Sleeve','Üçüncü Yen','+1 plain die in every throw','Her atışta +1 düz zar',{mod:{dice:1}});
R_('word',0,'A Word in the Ear','Kulağa Bir Söz','For 5 coins the night’s keeper changes, once a night','5 kuruşa gecenin ocakçısı değişir, gecede bir kez');R_('word2','word','Old Friend','Eski Dost','Keepers ask for 10% less','Ocakçılar %10 azını ister');
// ---------- keepers. x: target times; the rule is read by the engine under its key
const KEEP={},KEEPS=[],LASTS=[];const K_=(k,min,n,tr,d,dt,o={})=>{KEEP[k]={k,min,x:2,n:t(n,tr),d:t(d,dt),...o};(min===9?LASTS:KEEPS).push(k)};
K_('nohit',1,'Peaceful Rıza','Sulhçu Rıza','Hits score nothing','Kırmalar sayılmaz');
K_('nogate',2,'Doorless Kâzım','Kapısız Kâzım','Gates score nothing','Kapılar sayılmaz');
K_('norer',2,'Stern Sabri','Ters Sabri','No re-rolls','Tekrar yok');
K_('short',1,'Hasty Hulki','Aceleci Hulki','One roll fewer','Bir atış eksik');
K_('nosix',1,'Six-hater Suphi','Şeşsiz Suphi','A 6 cannot be played','6 oynanamaz');
K_('small',1,'Snob Şükrü','Burnu Büyük Şükrü','1 and 2 give nothing when played','1 ve 2 oynanınca hiçbir şey vermez');
K_('toll',1,'Toll-keeper Tahsin','Haraççı Tahsin','Every move costs a coin','Her hamle bir kuruş');
K_('mute',2,'Hush-hush Halit','Sus Payı Halit','A different matchbox is silent each turn','Her elde başka bir kutu susar');
K_('left',3,'Left-handed Cevat','Solak Cevat','Your first matchbox is silent','İlk kibrit kutun susar');
K_('plain',2,'Wiper Vehbi','Bezci Vehbi','Materials and seals do nothing','İşlemeler ve mühürler işlemez');
K_('quick',1,'Two-cup Tevfik','Çift Fincan Tevfik','He plays two dice after every turn','Her elden sonra iki zar oynar');
K_('high',2,'Big-order Bekir','Ağır Sipariş Bekir','Asks for much more','Çok daha fazlasını ister',{x:2.8});
K_('hide',1,'Cup-and-ball Cemal','Hokkabaz Cemal','One die stays under the cup until you play another','Bir zar, başka biri oynanana dek fincanın altında kalır');
K_('once',3,'Seen-it Sadık','Gördüm Onu Sadık','A figure scores only in one turn of the table','Bir şekil masada yalnız bir elde sayılır');
K_('half',1,'Half-pour Hasan','Yarım Doldur Hasan','Figures give half','Şekiller yarısını verir');
K_('fine',1,'Fine-print Fikret','Cezacı Fikret','Each time you are hit: 4 coins gone','Her kırılışında 4 kuruş gider');
K_('lock',3,'Locksmith Lütfi','Çilingir Lütfi','Checkers in your largest stack cannot move','En büyük yığınındaki pullar yürüyemez');
K_('nooff',2,'Stay-a-while Selim','Otur Hele Selim','Nothing can be borne off','Pul toplanamaz');
K_('push',2,'Pushy Pertev','İtekçi Pertev','After each turn he pushes your last moved checker back to the bar','Her elden sonra son oynadığın pulu kırık yapar');
K_('single',2,'Doubles-denier Dursun','Çift Tanımaz Dursun','Doubles give no extra moves','Çift fazladan hamle vermez');
K_('take',2,'Light-fingered Latif','Eli Uzun Latif','He takes away your highest die','En büyük zarını alıp götürür');
K_('drop',4,'Know-better Kenan','Ben Bilirim Kenan','Your best figure of the turn goes down a level','Elin en iyi şekli bir kademe düşer');
K_('slow',1,'Slow-pour Servet','Ağır Demli Servet','The first roll gives half','İlk atış yarısını verir');
K_('blot',1,'Tidy Turgut','Titiz Turgut','Each lone checker takes 2 heat away','Her açık pul 2 ateş götürür');
K_('dark',1,'Poker-face Pakize','Renk Vermez Pakize','He does not show the die he will play','Oynayacağı zarı göstermez',{f:1});
K_('must',2,'By-the-book Behiye','Kitabına Göre Behiye','You may not stop while a die can be played','Oynanacak zar varken duramazsın',{f:1});
K_('cold',3,'Draughty Dürdane','Cereyan Dürdane','Heat starts at zero and × counts half','Ateş sıfırdan başlar, × yarım işler',{f:1});
K_('coin',2,'Miser Mualla','Cimri Mualla','This table gives no coins','Bu masa kuruş vermez',{f:1});
K_('zend',9,'The Clockmaker','Saatçi Usta','Only three rolls, asks for more','Yalnız üç atış, daha çoğunu ister',{x:2.4});
K_('zmute',9,'The Silent Owner','Sessiz Patron','Two matchboxes are silent each turn','Her elde iki kutu susar',{x:2.2});
K_('zhuge',9,'The Landlord','Mal Sahibi','Asks for three times as much','Üç katını ister',{x:4.5});
K_('zcold',9,'The First Lady of Tea','Çayın Hanımı','Figures count as level one','Şekiller birinci kademe sayılır',{x:2,f:1});
K_('zthief',9,'The Old Champion','Eski Şampiyon','He plays three dice, and your checkers begin on the bar','Üç zar oynar, iki pulun kırık başlar',{x:2.2});
// ---------- boards: how a run begins
const BOARD={},BOARDS=[];const A_=(k,n,tr,d,dt,o={})=>{BOARD[k]={k,n:t(n,tr),d:t(d,dt),...o};BOARDS.push(k)};
A_('ceviz','Walnut','Ceviz','+1 re-roll at every table','Her masada +1 tekrar',{base:{rer:1},c:['7a4a26','c98a4a','4a2410','e8c48a']});
A_('zeytin','Olive Wood','Zeytin','+1 roll at every table','Her masada +1 atış',{base:{roll:1},c:['7c6a34','c8b060','3e4a22','eadc9c']});
A_('gul','Rosewood','Gülağacı','Begins with 12 more coins','12 kuruş fazlasıyla başlar',{coins:12,c:['7a2e34','c86a5a','3e1220','f0b89a']});
A_('sedef','Mother-of-pearl','Sedef Kakma','No interest. Each roll left: 2 coins, each re-roll left: 1','Faiz yok. Kalan her atış 2, her tekrar 1 kuruş',{flag:'pearl',c:['2e5a62','8ac8c0','16303c','f0f4e8']});
A_('abanoz','Ebony','Abanoz','+1 space for matchboxes, one roll fewer','Kutular için +1 yer, bir atış eksik',{base:{slot:1,roll:-1},c:['34303e','6a6478','15121c','c8b8a8']});
A_('sandikli','Traveller’s','Yolcu Tavlası','Four dice in every throw, one matchbox space fewer','Her atışta dört zar, kutular için bir yer eksik',{dice:['plain','plain','plain','plain'],base:{slot:-1},c:['8a5a2a','e0a850','2e4a6a','f4dca0']});
A_('carsi','Bazaar','Çarşı İşi','Begins with Second Tray and Quick Hands','İkinci Tepsi ve Eli Çabuk ile başlar',{rights:['shelf','fresh'],c:['8a3a5a','e88aa0','3a2050','f8d0a0']});
A_('kahve','Coffee-stained','Kahve Lekeli','Begins with two cups and Coffee on the House','İki fincan ve Kahveler Müesseseden ile başlar',{rights:['coffee'],items:2,c:['5a3a2a','a87a54','2a1810','e0c4a0']});
A_('yaris','Race Board','Koşu Tavlası','Every table is a race home. Bear-off begins at level 3','Her masa eve koşudur. Toplama 3. kademede başlar',{pos:['race','reap','home','last'],lv:{off:3},c:['2a6a4a','7ac088','123a2a','e8f0b8']});
A_('kavga','Quarrel Board','Kavga Tavlası','Lone checkers everywhere. Hit begins at level 3','Her yer açık pul. Kırma 3. kademede başlar',{pos:['cross','ambush','brawl','front'],lv:{hit:3},c:['8a2a22','e06a3a','3a0e14','f8c070']});
A_('cocuk','Little Board','Çocuk Tavlası','Ten checkers a side. +1 matchbox space','On pulla oynanır. Kutular için +1 yer',{men:10,base:{slot:1},c:['3a6a9a','8ac0e8','1a2e5a','f8e8a8']});
A_('nakis','Painted Board','Nakışlı','Five checkers begin worked','Beş pul işlemeli başlar',{works:5,c:['4a4a8a','9a90d8','201a4a','f0d8f0']});
A_('catlak','Cracked Board','Çatlak Tavla','Begins with three random special dice','Üç rastgele özel zarla başlar',{rdice:3,c:['6a5a4a','a89880','34281e','dccbb0']});
A_('terazili','Balance Board','Dengeli','Pips and heat are evened out. Targets are higher','Sayı ile ateş eşitlenir. Hedefler yüksek',{flag:'even',tx:1.7,c:['5a6a2a','c8d060','8a3a5a','f8f0c0']});
A_('gece','Night Board','Gece Tavlası','Begins with a dark trick. Dark tricks come to the shop','Bir kara hileyle başlar. Tezgâha kara hileler gelir',{flag:'darkshop',darks:1,c:['1e1a3e','5a4a9a','0c0a1e','c0b0f0']});
// ---------- teas: how hard the run is. Each one keeps what the one before it brought
const TEAS=[['Pasha’s Tea','Paşa Çayı','As it is','Olduğu gibi'],['Weak','Açık','The first table of a night pays nothing','Gecenin ilk masası para vermez'],['Brewed','Demli','Targets climb faster','Hedefler daha hızlı büyür'],['Bitter','Acı','Some boxes are glued: they cannot be sold','Bazı kutular yapışık: satılamaz'],
 ['Hot','Kaynar','One re-roll fewer','Bir tekrar eksik'],['Double','Duble','Targets climb faster still','Hedefler daha da hızlı büyür'],['Rabbit’s Blood','Tavşan Kanı','Some boxes are damp: they go out after five tables','Bazı kutular nemli: beş masa sonra söner'],['Tar','Zifir','Some boxes are on hire: 2 coins after each table','Bazı kutular kiralık: her masadan sonra 2 kuruş']].map((a,i)=>({k:i,n:t(a[0],a[1]),d:t(a[2],a[3])}));
// ---------- favours: what passing a table brings
const FAV={},FAVS=[];const F_=(k,n,tr,d,dt,use)=>{FAV[k]={k,n:t(n,tr),d:t(d,dt),use};FAVS.push(k)};
F_('coins','Found Money','Yerde Para','8 coins','8 kuruş',S=>{S.coins+=8});
F_('cups','Two Coffees','İki Kahve','Two coffee cups','İki kahve fincanı',S=>{for(let i=0;i<2;i++)gain(S,{t:'cup',k:rndCup(S)})});
F_('best','Old Habit','Eski Alışkanlık','Your most played figure goes up two levels','En çok yaptığın şekil iki kademe yükselir',S=>{S.lv[bestFig(S)]+=2});
F_('trick','Up the Sleeve','Yende Kalan','Two tricks','İki hile',S=>{for(let i=0;i<2;i++)gain(S,{t:'trick',k:rndTrick(S)})});
F_('die','Borrowed Die','Emanet Zar','A plain die becomes special','Düz bir zar özel olur',S=>{const l=S.dice.filter(d=>d.k==='plain');if(l.length)l[0].k=rndDie(S);else S.coins+=5});
F_('box','Old Matchbox','Eski Kutu','A common box, if there is room','Yer varsa sıradan bir kutu',S=>{const k=rndBox(S,0);if(k&&S.boxes.length<slots(S))addBox(S,k);else S.coins+=5});
F_('men','Turner’s Gift','Tornacının Hediyesi','Two checkers are worked','İki pul işlenir',S=>{for(let i=0;i<2;i++){const l=S.men.filter(m=>!m.m);if(l.length)l[rnd(S,'men')*l.length|0].m=MANS[rnd(S,'men')*MANS.length|0]}});
F_('roll','Extra Glass','Bir Çay Daha','+2 rolls at the next table','Sonraki masada +2 atış',S=>{S.next.roll=(S.next.roll||0)+2});
F_('free','Good Mood','Keyfi Yerinde','The next shop’s things are free, once','Sonraki tezgâhın malları bir kez bedava',S=>{S.next.free=1});
F_('rer','Warm Hands','Isınmış Eller','+3 re-rolls at the next table','Sonraki masada +3 tekrar',S=>{S.next.rer=(S.next.rer||0)+3});
// ---------- challenges
const DARE={},DARES=[];const C_=(k,n,tr,d,dt,o)=>{DARE[k]={k,n:t(n,tr),d:t(d,dt),...o};DARES.push(k)};
C_('omelette','Broken Panes','Kırık Camlar','Every checker is glass','Bütün pullar cam',{mats:'glass',board:'ceviz'});
C_('alone','One Match','Tek Kibrit','Only one matchbox space, begins with a rare box','Tek kutu yeri, nadir bir kutuyla başlar',{base:{slot:-4,rer:1,roll:1},rare:1});
C_('low','Short Legs','Kısa Bacak','Only light dice','Yalnız hafif zarlar',{dice:['low','low','low'],boxes:['karinca']});
C_('blind','Under the Cup','Fincanın Altında','The keeper never shows his die','Ocakçı zarını hiç göstermez',{flag:'alldark',base:{rer:1}});
C_('poor','Empty Purse','Delik Kese','No interest, no coins for rolls left','Faiz yok, kalan atış para etmez',{flag:'nopay',boxes:['fare']});
C_('burning','Fire Sale','Yangından Mal','Boxes burn out after three tables','Kutular üç masada söner',{flag:'alldamp',coins:10});
C_('back','The Wrong Way','Ters Yol','One die always walks backwards','Bir zar hep geri yürütür',{dice:['plain','plain','back'],boxes:['tekkale']});
C_('norer','First Throw','İlk Atış','No re-rolls, ever','Hiç tekrar yok',{base:{rer:-9,roll:1}});
C_('bar','Out in the Rain','Yağmurda Kalan','Three of your checkers begin every table on the bar','Her masaya üç kırık pulla başlanır',{flag:'barstart',boxes:['balik']});
C_('quick','Two Fast Hands','Eli Çabuk İki','The keeper always plays two dice','Ocakçı hep iki zar oynar',{flag:'kfast',boxes:['kalkan']});
C_('lead','Heavy Set','Ağır Takım','Lead checkers, targets a third higher','Kurşun pullar, hedefler üçte bir yüksek',{mats:'lead',tx:1.33});
C_('ghost','Haunted Set','Perili Takım','Ghost checkers, but gates give nothing','Hayalet pullar, ama kapılar sayılmaz',{mats:'ghost',ban:['gate','gate2']});
C_('monk','The Vow','Adak','Matchboxes never come to the shop, begins with three','Tezgâha kutu gelmez, üç kutuyla başlanır',{flag:'noboxes',boxes:['horoz','duvarci','kartal'],lvall:2});
C_('dicey','Dice Only','Yalnız Zar','No matchbox space at all, six random special dice','Hiç kutu yeri yok, altı rastgele özel zar',{base:{slot:-9,play:1,roll:1},rdice:6,lvall:3});
C_('race','Last Tram','Son Tramvay','Every table is a race and there are only three rolls','Her masa koşudur, yalnız üç atış vardır',{pos:['race','reap','home','last'],base:{roll:-1},boxes:['sepet']});
C_('cheap','House of Commons','Sıradanlar','Only common boxes, two more spaces for them','Yalnız sıradan kutular, iki fazla yer',{flag:'onlycommon',base:{slot:2},boxes:['mahalle']});
// ---------- positions a table can begin with. Own checkers by point (24 far, 1 near, 25 bar), the keeper's in the same numbers (he walks from 1 to 24)
const POS={
 open:[t('Opening','Açılış'),{24:2,13:5,8:3,6:5},{1:2,12:5,17:3,19:5}],
 mid:[t('Middle Game','Orta Oyun'),{24:1,18:1,13:3,10:1,8:3,6:4,4:2},{1:1,3:1,5:1,12:3,15:1,17:3,19:4,21:1}],
 cross:[t('Crossfire','Çapraz Ateş'),{22:1,16:1,13:2,11:1,9:1,8:2,6:4,5:1,3:2},{2:1,4:1,7:1,10:1,12:3,14:1,17:2,19:4,23:1}],
 ambush:[t('Ambush','Pusu'),{20:2,15:1,13:3,9:1,8:2,6:4,4:2},{3:1,5:1,7:1,11:1,14:1,17:3,19:4,21:2,24:1}],
 brawl:[t('Brawl','Arbede'),{23:1,21:1,14:1,13:2,10:1,8:2,7:1,6:3,5:1,3:1,2:1},{1:1,4:1,9:1,11:1,12:2,16:1,18:2,19:3,20:1,22:2}],
 front:[t('Front Line','Cephe'),{18:2,15:1,13:2,11:1,9:2,7:1,6:3,5:2,3:1},{2:1,4:1,8:1,10:1,12:2,14:1,17:2,20:3,21:2,24:1}],
 siege:[t('Siege','Kuşatma'),{14:1,11:1,9:2,8:2,7:1,6:3,5:2,4:2,2:1},{1:2,3:1,12:3,15:1,16:1,18:2,19:3,21:2}],
 trap:[t('Shut In','Kapanda'),{24:2,22:1,13:3,10:1,8:2,6:3,5:1,4:2},{2:1,7:1,14:1,16:2,17:2,18:2,20:3,21:2}],
 climb:[t('Long Way','Uzun Yol'),{24:2,23:1,18:2,16:1,13:3,9:1,8:2,6:2,3:1},{4:1,5:1,11:1,12:2,15:1,17:2,19:3,20:2,22:1}],
 bridge:[t('Half a Bridge','Yarım Köprü'),{17:1,13:2,11:1,9:1,8:2,7:2,5:2,4:1,3:2,2:1},{1:1,6:1,10:1,12:2,14:1,16:2,18:2,19:3,22:2}],
 race:[t('Race','Koşu'),{14:1,12:1,11:2,9:1,8:2,7:1,6:3,5:2,3:2},{10:1,13:1,16:1,18:3,19:4,21:3,23:1}],
 home:[t('Nearly Home','Eve Az Kaldı'),{9:1,8:1,7:2,6:3,5:3,4:2,3:2,2:1},{1:1,11:1,16:1,19:4,20:3,21:2,23:2}],
 reap:[t('Bearing Off','Toplama Vakti'),{6:4,5:3,4:3,3:2,2:2,1:1},{13:1,17:2,19:4,20:3,22:3}],
 last:[t('Last Stretch','Son Düzlük'),{8:1,6:3,5:3,4:3,3:3,2:1,1:1},{7:1,10:1,18:3,20:4,21:2,24:2}]};
const POSK=Object.keys(POS);
