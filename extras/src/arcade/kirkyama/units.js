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
 {id:'bolster',n:['Bolster','Yastık Dev'],d:['A giant stuffed with six pillows. Its rolling pin clears a row.','Altı yastıkla doldurulmuş dev. Oklavası bir sırayı siler.'],cost:900,s:2.15,hp:680,v:2.1,r:3.2,hold:'two',len:2.6,hit:60,push:20,cd:2.1,wide:1,mass:5}
];
const UI={};UNITS.forEach((u,i)=>UI[u.id]=i);
/* Fifteen set fights, easy to hard: [unit, x, z] of the other side, and the buttons you may spend. */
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
 {n:["The giant's court",'Devin sarayı'],b:4600,foe:[['bolster',9,-6],['bolster',9,6],...[-8,0,8].map(z=>['cushion',18,z]),...[-7.5,-4.5,-1.5,1.5,4.5,7.5].map(z=>['guard',5,z])]}
];
