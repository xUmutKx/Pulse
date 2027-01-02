'use strict';
/* Patchwork War: who can be put on the quilt. Everything here is ours: dolls sewn from rags, armed from a sewing box.
   s size, hp, v walking pace, r reach, cost in buttons, hold how the arms carry it, len length of what is held, hit what a blow does, push how hard it shoves. */
const UNITS=[
 {id:'patch',n:['Mitten','Yumruk'],d:['Runs in and punches. Cheap, so bring many.','Koşar, yumruklar. Ucuz; çok al.'],cost:60,s:1,hp:70,v:3.5,r:1.05,hold:'fist',len:.12,hit:15,push:5.5,cd:.75},
 {id:'needle',n:['Needler','İğneci'],d:['A long needle that keeps others away.','Uzun iğnesiyle kimseyi yaklaştırmaz.'],cost:110,s:1,hp:85,v:2.9,r:2.5,hold:'pike',len:2.1,hit:38,push:7,cd:1.05},
 {id:'guard',n:['Button guard','Düğmeci'],d:['Hides behind a coat button. Hard to tear.','Palto düğmesinin ardına saklanır. Zor yırtılır.'],cost:150,s:1.06,hp:210,v:2.4,r:1.25,hold:'shield',len:.75,hit:19,push:9,cd:1.05,block:.6},
 {id:'shears',n:['Shears','Makasçı'],d:['Half a pair of scissors, swung in wide circles.','Yarım makası geniş savurur.'],cost:250,s:1.1,hp:130,v:3,r:1.9,hold:'two',len:1.55,hit:44,push:11,cd:1.35,wide:1},
 {id:'sling',n:['Slinger','Sapancı'],d:['Throws buttons from far off.','Uzaktan düğme fırlatır.'],cost:140,s:.95,hp:60,v:2.9,r:13,hold:'throw',len:.35,hit:33,push:6,cd:1.35,shot:'button'},
 {id:'cushion',n:['Cushioneer','İğnedenlikçi'],d:['Lobs a pincushion that bursts and sends everyone flying.','Patlayan iğnedenlik atar, herkesi havaya uçurur.'],cost:460,s:1.12,hp:90,v:2,r:16,hold:'mortar',len:.9,hit:60,push:15,cd:3.4,shot:'bomb'},
 {id:'tailor',n:['Tailor','Terzi'],d:['Sews torn friends back together, four times.','Yırtılan dostunu yeniden diker, dört kez.'],cost:260,s:1,hp:80,v:3,r:1.3,hold:'wand',len:.6,hit:7,push:4,cd:1,sew:4},
 {id:'bolster',n:['Bolster','Yastık Dev'],d:['A giant stuffed with six pillows. Its rolling pin clears a row.','Altı yastıkla doldurulmuş dev. Oklavası bir sırayı siler.'],cost:900,s:2.15,hp:680,v:2.1,r:3.2,hold:'two',len:2.6,hit:60,push:20,cd:2.1,wide:1,mass:5},
 /* the knights: felt armour, a castle of thimbles */
 {id:'squire',g:1,n:['Squire','Silahtar'],d:['A tin shield and a short sword. Holds the line.','Teneke kalkan, kısa kılıç. Safı tutar.'],cost:95,s:1,hp:125,v:2.8,r:1.2,hold:'shield',len:.75,hit:17,push:7,cd:.95,block:.45},
 {id:'lancer',g:1,n:['Lancer','Mızraklı'],d:['Runs in behind a long lance and knocks over the first row.','Uzun mızrağıyla koşar, ilk sırayı devirir.'],cost:170,s:1.02,hp:115,v:3.5,r:2.7,hold:'pike',len:2.5,hit:40,push:15,cd:1.25},
 {id:'xbow',g:1,n:['Crossbowman','Arbaletçi'],d:['Slow to load, a bolt that goes far and hits hard.','Yavaş kurar; oku uzağa gider, sert vurur.'],cost:180,s:.98,hp:70,v:2.7,r:16,hold:'throw',len:.4,hit:44,push:8,cd:2,shot:'bolt'},
 {id:'paladin',g:1,n:['Paladin','Paladin'],d:['Heavy armour and a big sword. Tears a path.','Ağır zırh, büyük kılıç. Önünü açar.'],cost:430,s:1.18,hp:280,v:2.5,r:1.9,hold:'two',len:1.6,hit:52,push:13,cd:1.35,wide:1},
 /* the angels: white felt, gold thread */
 {id:'cherub',g:2,n:['Cherub','Küçük melek'],d:['Small and quick. Shoots little gold arrows.','Küçük ve çabuk. Altın oklar atar.'],cost:120,s:.82,hp:50,v:3.9,r:12,hold:'throw',len:.35,hit:22,push:4,cd:1.05,shot:'bolt'},
 {id:'seraph',g:2,n:['Seraph','Seraf'],d:['A light spear. Slips past one blow in five.','Hafif mızrak. Beş darbeden birini atlatır.'],cost:150,s:1,hp:90,v:4,r:2.2,hold:'pike',len:2,hit:33,push:8,cd:1,dodge:.2},
 {id:'guardian',g:2,n:['Guardian angel','Koruyucu melek'],d:['Mends every friend nearby a little, all the time, and sews three back.','Yakındaki herkesi hep biraz onarır, üç kişiyi geri diker.'],cost:310,s:1.02,hp:110,v:3,r:1.3,hold:'wand',len:.7,hit:8,push:4,cd:1,sew:3,aura:5},
 {id:'archangel',g:2,n:['Archangel','Başmelek'],d:['A giant with a flaming sword. Nothing stands near it long.','Alevli kılıçlı bir dev. Yanında kimse uzun duramaz.'],cost:820,s:1.8,hp:560,v:2.6,r:2.9,hold:'two',len:2.3,hit:66,push:18,cd:1.8,wide:1,mass:3.5},
 /* the devils: red felt, black horns */
 {id:'imp',g:3,n:['Imp','Cin'],d:['Tiny, fast and cheap. Its claws set cloth smouldering.','Küçücük, hızlı, ucuz. Pençesi kumaşı için için yakar.'],cost:45,s:.78,hp:42,v:4.7,r:.95,hold:'fist',len:.1,hit:10,push:3.5,cd:.55,burn:4},
 {id:'fork',g:3,n:['Pitchfork','Yabalı'],d:['A three-pronged fork, hot at the tips.','Üç dişli yaba, uçları kızgın.'],cost:130,s:1,hp:95,v:3,r:2.1,hold:'pike',len:1.9,hit:28,push:8,cd:1.05,burn:6},
 {id:'spitter',g:3,n:['Fire spitter','Ateş tüküren'],d:['Lobs a burning ball. Everything near it catches.','Yanan bir top fırlatır; çevresindeki her şey tutuşur.'],cost:380,s:1.05,hp:80,v:2.2,r:14,hold:'mortar',len:.8,hit:44,push:11,cd:3,shot:'bomb',burn:5},
 {id:'lord',g:3,n:['Devil lord','Şeytan bey'],d:['A horned giant. Every swing leaves fire behind.','Boynuzlu bir dev. Her savuruşu ardında ateş bırakır.'],cost:860,s:1.9,hp:600,v:2.2,r:3,hold:'two',len:2.4,hit:62,push:18,cd:2,wide:1,mass:4,burn:8},
 /* ancient Egypt: linen, gold and lapis */
 {id:'mummy',g:4,n:['Mummy','Mumya'],d:['Slow and hard to tear. Stands up once more after it falls.','Yavaş, zor yırtılır. Düşünce bir kez daha kalkar.'],cost:85,s:1,hp:140,v:2,r:1.05,hold:'fist',len:.12,hit:14,push:5,cd:.9,rise:1},
 {id:'khopesh',g:4,n:['Khopesh guard','Hopeşli muhafız'],d:['A hooked sword swung wide.','Kancalı kılıcını geniş savurur.'],cost:140,s:1,hp:100,v:3.1,r:1.5,hold:'two',len:1,hit:30,push:9,cd:.95,wide:1},
 {id:'archer',g:4,n:['Archer','Okçu'],d:['A reed bow. Many arrows, not so heavy.','Kamış yay. Çok ok, pek ağır değil.'],cost:130,s:.95,hp:60,v:2.9,r:15,hold:'throw',len:.35,hit:28,push:5,cd:1.45,shot:'bolt'},
 {id:'pharaoh',g:4,n:['Pharaoh','Firavun'],d:['Wakes the fallen: sews five back, mummies first.','Düşenleri uyandırır: beş kişiyi geri diker.'],cost:350,s:1.05,hp:120,v:2.7,r:1.3,hold:'wand',len:.8,hit:9,push:4,cd:1,sew:5},
 /* the samurai: indigo cotton, lacquer */
 {id:'ashigaru',g:5,n:['Ashigaru','Aşigaru'],d:['A long spear and a straw hat. Cheap, in rows.','Uzun mızrak, hasır şapka. Ucuz; sıra sıra gelir.'],cost:100,s:1,hp:80,v:3,r:2.4,hold:'pike',len:2.3,hit:31,push:7,cd:1.05},
 {id:'samurai',g:5,n:['Samurai','Samuray'],d:['A quick blade. Cuts twice while others cut once.','Çabuk kılıç. Başkası bir keser, o iki.'],cost:260,s:1.04,hp:140,v:3.4,r:1.5,hold:'two',len:1.3,hit:42,push:9,cd:.8},
 {id:'yumi',g:5,n:['Bowman','Yaylı'],d:['A tall bow. Shoots farther than anyone.','Uzun yay. Herkesten uzağa atar.'],cost:160,s:.98,hp:62,v:2.8,r:19,hold:'throw',len:.4,hit:32,push:6,cd:1.6,shot:'bolt'},
 {id:'ninja',g:5,n:['Ninja','Ninja'],d:['Black felt, very fast. Slips past one blow in three.','Kara keçe, çok hızlı. Üç darbeden birini atlatır.'],cost:170,s:.92,hp:60,v:5,r:.9,hold:'two',len:.55,hit:24,push:5,cd:.6,dodge:.35},
 /* the north: wool, fur and round shields */
 {id:'shieldm',g:6,n:['Shieldmaiden','Kalkanlı kız'],d:['A round painted shield and an axe. Stands where she is put.','Boyalı yuvarlak kalkan ve balta. Nereye konsa orada durur.'],cost:120,s:1,hp:135,v:2.9,r:1.25,hold:'shield',len:.8,hit:20,push:8,cd:1,block:.5},
 {id:'berserk',g:6,n:['Berserker','Öfkeli savaşçı'],d:['Two axes, no shirt, no fear. Hits harder as it tears.','İki balta, gömlek yok, korku yok. Yırtıldıkça sertleşir.'],cost:200,s:1.06,hp:120,v:3.9,r:1.4,hold:'two',len:.9,hit:34,push:10,cd:.75,wide:1,rage:1},
 {id:'thrower',g:6,n:['Axe thrower','Balta atan'],d:['Throws hand axes, not far, very hard.','El baltası fırlatır: uzağa değil, çok sert.'],cost:150,s:1,hp:85,v:3,r:10,hold:'throw',len:.4,hit:40,push:10,cd:1.5,shot:'bolt'},
 {id:'jarl',g:6,n:['Jarl','Jarl'],d:['A giant in a fur cloak with a great axe.','Kürk pelerinli, koca baltalı bir dev.'],cost:800,s:1.75,hp:560,v:2.5,r:2.7,hold:'two',len:2,hit:64,push:19,cd:1.9,wide:1,mass:3.5},
 /* Rome and Rhodes: red wool, bronze and tall shields */
 {id:'legion',g:7,n:['Legionary','Lejyoner'],d:['A tall shield and a short sword. Many together are a wall.','Uzun kalkan, kısa kılıç. Çoğu bir arada duvar olur.'],cost:130,s:1,hp:150,v:2.6,r:1.2,hold:'shield',len:.65,hit:19,push:7,cd:.9,block:.6},
 {id:'pilum',g:7,n:['Javelin man','Cirit atan'],d:['Throws a heavy javelin that knocks the target down.','Hedefini deviren ağır bir cirit atar.'],cost:160,s:1,hp:90,v:2.9,r:13,hold:'throw',len:.4,hit:36,push:16,cd:1.8,shot:'bolt'},
 {id:'centurion',g:7,n:['Centurion','Yüzbaşı'],d:['A crested helmet and a long sword. Keeps his men in line.','Sorguçlu miğfer, uzun kılıç. Adamlarını safta tutar.'],cost:340,s:1.1,hp:220,v:2.9,r:1.7,hold:'two',len:1.3,hit:46,push:12,cd:1.1,wide:1},
 {id:'colossus',g:7,n:['Colossus','Rodos Devi'],d:['A bronze giant from the harbour. Slow, huge, hard to tear.','Limandan gelen tunç bir dev. Yavaş, kocaman, zor yırtılır.'],cost:980,s:2.05,hp:820,v:1.8,r:3.4,hold:'pike',len:3,hit:70,push:22,cd:2.3,mass:5.5}
];
const GROUPS=[['Sewing box','Dikiş kutusu'],['Knights','Şövalyeler'],['Angels','Melekler'],['Devils','Şeytanlar'],['Ancient Egypt','Antik Mısır'],['Samurai','Samuraylar'],['The North','Kuzeyliler'],['Rome and Rhodes','Roma ve Rodos']];
UNITS.forEach(u=>{u.g=u.g||0});
const UI={};UNITS.forEach((u,i)=>UI[u.id]=i);
/* The campaign: the fifteen of the sewing box, then three for each group; ch is the chapter. [unit, x, z] of the other side, and the buttons you may spend. */
const FIGHTS=[
 {n:['Crowded pocket','Kalabalık cep'],b:700,foe:[...Array(12)].map((_,i)=>['patch',5+(i%3)*1.5,-5+Math.floor(i/3)*3.2])},
 {n:['Wall of buttons','Düğme duvarı'],b:1600,foe:[...[-6,-3.6,-1.2,1.2,3.6,6].map(z=>['guard',6,z]),...[-5,-2,2,5].map(z=>['sling',12,z])]},
 {n:['Bedtime for the giant','Devin uykusu'],b:1800,foe:[['bolster',8,0],['tailor',14,-3],['tailor',14,3],['needle',6,-4],['needle',6,4],['needle',7,-6],['needle',7,6]]}
 ,{n:['Snipers on the pillow','Yastıktaki nişancılar'],b:1400,foe:[...[-8,-5,-2,2,5,8].map(z=>['sling',15,z]),...[-2,2].map(z=>['guard',7,z])]},
 {n:['The needle hedge','İğne çiti'],b:1500,foe:[-9,-7,-5,-3,-1,1,3,5,7,9].map(z=>['needle',6,z])},
 {n:['Sewn back again','Yine dikildiler'],b:1700,foe:[...[...Array(14)].map((_,i)=>['patch',5+(i%2)*1.6,-9+i*1.4]),['tailor',11,-4],['tailor',11,0],['tailor',11,4]]},
 {n:['Pincushion guns','İğnedenlik topları'],b:2400,foe:[...[-5,5].map(z=>['cushion',17,z]),...[-7.5,-4.5,-1.5,1.5,4.5,7.5].map(z=>['guard',7,z])]},
 {n:['Scissor gang','Makas çetesi'],b:2000,foe:[-7.5,-4.5,-1.5,1.5,4.5,7.5].map(z=>['shears',7,z])},
 {n:['Caught in a pincer','Kıskaçta'],b:1500,foe:[...[...Array(10)].map((_,i)=>['patch',2+(i%5)*1.6,(i<5?-1:1)*(11+Math.floor(i%5/2))]),['needle',6,-9],['needle',6,9],['needle',8,-10],['needle',8,10]]},
 {n:['The slow march','Ağır yürüyüş'],b:2200,foe:[...[...Array(10)].map((_,i)=>['guard',6+(i>4?2:0),-6+(i%5)*3]),['tailor',12,-2],['tailor',12,2]]},
 {n:['Rain of buttons','Düğme yağmuru'],b:1800,foe:[...Array(12)].map((_,i)=>['sling',13+(i%3)*2.5,-11+Math.floor(i/3)*7+(i%3)])},
 {n:['Two giants','İki dev'],b:2600,foe:[['bolster',8,-5],['bolster',8,5],['tailor',14,-2],['tailor',14,2]]},
 {n:['Everything in the box','Kutudaki her şey'],b:3400,foe:[['patch',5,-8],['patch',5,8],['needle',6,-4],['needle',6,4],['guard',6,-1],['guard',6,1],['shears',8,-6],['shears',8,6],['sling',14,-5],['sling',14,5],['cushion',17,0],['tailor',12,0],['bolster',9,0]]},
 {n:['Forty mittens','Kırk yumruk'],b:2600,foe:[...Array(40)].map((_,i)=>['patch',5+(i%4)*1.5,-14+Math.floor(i/4)*3.1])},
 {n:["The giant's court",'Devin sarayı'],b:4600,foe:[['bolster',9,-6],['bolster',9,6],...[-8,0,8].map(z=>['cushion',18,z]),...[-7.5,-4.5,-1.5,1.5,4.5,7.5].map(z=>['guard',5,z])]},
 {ch:1,n:['Castle gate','Kale kapısı'],b:1100,foe:[...[-6,-3,0,3,6].map(z=>['squire',6,z]),...[-4,0,4].map(z=>['xbow',13,z])]},
 {ch:1,n:['The charge','Hücum'],b:1900,foe:[...[-7,-3.5,0,3.5,7].map(z=>['lancer',7,z]),...[-2,2].map(z=>['paladin',11,z]),...[-5,5].map(z=>['squire',5,z])]},
 {ch:1,n:['Round table','Yuvarlak masa'],b:3000,foe:[...[-6,-2,2,6].map(z=>['paladin',8,z]),...[-6,-2,2,6].map(z=>['xbow',15,z]),['tailor',12,0]]},
 {ch:2,n:['Cloud pillow','Bulut yastık'],b:1100,foe:[...[-7,-3.5,0,3.5,7].map(z=>['cherub',13,z]),...[-3,0,3].map(z=>['seraph',6,z])]},
 {ch:2,n:['Choir','Koro'],b:1800,foe:[...[-8,-4,0,4,8].map(z=>['seraph',6,z]),...[-3,3].map(z=>['guardian',12,z]),...[-5,0,5].map(z=>['cherub',15,z])]},
 {ch:2,n:['The archangel','Başmelek'],b:2000,foe:[['archangel',9,0],...[-3,3].map(z=>['guardian',14,z]),...[-6,6].map(z=>['seraph',6,z]),...[-8,8].map(z=>['cherub',16,z])]},
 {ch:3,n:['A swarm of imps','Cin sürüsü'],b:1300,foe:[...[...Array(24)].map((_,i)=>['imp',5+(i%4)*1.4,-10+Math.floor(i/4)*4])]},
 {ch:3,n:['The hot cellar','Sıcak bodrum'],b:2300,foe:[...[-6,-3,0,3,6].map(z=>['fork',6,z]),...[-4,4].map(z=>['spitter',16,z]),...[-8,-6,6,8].map(z=>['imp',4,z])]},
 {ch:3,n:['Lord of the boiler','Kazanın beyi'],b:2300,foe:[['lord',9,0],...[-6,0,6].map(z=>['spitter',17,z]),...[-9,-7,-5,5,7,9].map(z=>['imp',5,z])]},
 {ch:4,n:['The tomb wakes','Mezar uyanıyor'],b:1600,foe:[...[...Array(12)].map((_,i)=>['mummy',5+(i%2)*1.6,-9+Math.floor(i/2)*3.5]),...[-3,3].map(z=>['archer',14,z])]},
 {ch:4,n:['Sand and reeds','Kum ve kamış'],b:1300,foe:[...[-6,-3,0,3,6].map(z=>['khopesh',6,z]),...[-6,-2,2,6].map(z=>['archer',14,z])]},
 {ch:4,n:["The pharaoh's sleep",'Firavunun uykusu'],b:1600,foe:[['pharaoh',13,0],...[-8,-5,-2,2,5,8].map(z=>['mummy',5,z]),...[-4,0,4].map(z=>['khopesh',8,z]),...[-6,6].map(z=>['archer',15,z])]},
 {ch:5,n:['Spears in rows','Sıra sıra mızrak'],b:1100,foe:[...[-9,-6,-3,0,3,6,9].map(z=>['ashigaru',6,z]),...[-3,3].map(z=>['yumi',15,z])]},
 {ch:5,n:['Night visit','Gece ziyareti'],b:1600,foe:[...[-9,-6,-3,0,3,6,9].map(z=>['ninja',4,z]),...[-2,2].map(z=>['yumi',16,z])]},
 {ch:5,n:['The tea house','Çay evi'],b:2100,foe:[...[-6,-2,2,6].map(z=>['samurai',7,z]),...[-9,9].map(z=>['ashigaru',6,z]),...[-6,0,6].map(z=>['yumi',15,z]),...[-10,10].map(z=>['ninja',10,z])]},
 {ch:6,n:['Shield wall','Kalkan duvarı'],b:1100,foe:[...[-7.5,-4.5,-1.5,1.5,4.5,7.5].map(z=>['shieldm',6,z]),...[-3,3].map(z=>['thrower',11,z])]},
 {ch:6,n:['Berserk','Gözü dönmüşler'],b:1300,foe:[...[-7,-3.5,0,3.5,7].map(z=>['berserk',6,z]),...[-4,4].map(z=>['thrower',11,z])]},
 {ch:6,n:["The jarl's hall",'Jarlın salonu'],b:2000,foe:[['jarl',9,0],...[-6,-3,3,6].map(z=>['shieldm',6,z]),...[-8,8].map(z=>['berserk',8,z]),...[-4,4].map(z=>['thrower',12,z])]},
 {ch:7,n:['The tortoise','Kaplumbağa düzeni'],b:1800,foe:[...[...Array(9)].map((_,i)=>['legion',6+Math.floor(i/3)*1.6,-3+(i%3)*3]),...[-6,6].map(z=>['pilum',12,z])]},
 {ch:7,n:['Legion on the march','Yürüyen lejyon'],b:1800,foe:[...[-7.5,-4.5,-1.5,1.5,4.5,7.5].map(z=>['legion',6,z]),...[0].map(z=>['centurion',9,z]),...[-5,-2,2,5].map(z=>['pilum',13,z])]},
 {ch:7,n:['The Colossus of the harbour','Limanın Devi'],b:2500,foe:[['colossus',10,0],...[-6,-3,3,6].map(z=>['legion',6,z]),...[-5,5].map(z=>['centurion',9,z]),...[-3,3].map(z=>['pilum',14,z])]}
];

const CHAPTERS=GROUPS.map(g=>g);FIGHTS.forEach(f=>{f.ch=f.ch||0});
