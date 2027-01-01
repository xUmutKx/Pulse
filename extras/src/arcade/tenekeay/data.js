'use strict';
/* Tin Moon: what can be bought and where it stands. Ground is measured in metres, x to the right, z toward the one who looks; a bay is 14 by 14.
   [p] price, [x,z] where the disc to stand on lies, [need] what has to be there first, [box] what one bumps into: x, z, half width, half depth, height. */
const BAY=14,BZ=-4.2,TILL=5.7,HOP=[-6.2,-2.3],COL=[TILL,-2.1];
const BAYS={home:[0,0],west:[-1,0],south:[0,1],east:[1,0]};
const ITEMS=[
 {id:'g1',n:t('Wind-up grinder','Kurmalı öğütücü'),d:t('Grinds the moon into lumps','Ayı öğütüp parça çıkarır'),p:0,x:-5,z:-2.1,box:[[-5,-6,.75,.6,2.4]],raw:1,every:1.5},
 {id:'g2',n:t('Second grinder','İkinci öğütücü'),d:t('Twice the lumps','İki kat parça'),p:15,x:-3.1,z:-2.1,need:'g1',box:[[-3.1,-6,.75,.6,2.4]],raw:1,every:1.5},
 {id:'rail',n:t('Railing','Korkuluk'),d:t('No more falling off','Artık kenardan düşülmez'),p:25,x:3.2,z:4.6,need:'g2'},
 {id:'wash',n:t('Brush gate','Fırça kapısı'),d:t('Clean lumps: 2 more each','Temiz parça: her biri 2 fazla'),p:60,x:.7,z:-2.1,need:'g2',box:[[.7,-5.1,.4,.16,2.2],[.7,-3.3,.4,.16,2.2]]},
 {id:'glow',n:t('Lamp string','Ampul dizisi'),d:t('Everything earns a tenth more','Her şey onda bir fazla kazandırır'),p:110,x:-3.4,z:4.6,need:'wash',plus:.1},
 {id:'g3',n:t('Third grinder','Üçüncü öğütücü'),d:t('Bites deeper: lumps worth 3','Daha derin kazar: parçası 3'),p:150,x:-1.2,z:-2.1,need:'wash',box:[[-1.2,-6,.75,.6,2.4]],raw:3,every:1.5},
 {id:'west',n:t('West bay','Batı güvertesi'),d:t('A new deck for copper','Bakır için yeni güverte'),p:260,x:-6,z:2.4,need:'g3',bay:1},
 {id:'w1',n:t('Copper drill','Bakır matkabı'),d:t('Copper lumps, worth 6','Bakır parça, değeri 6'),p:320,x:-18.4,z:-2.1,need:'west',box:[[-18.4,-6,.75,.6,2.8]],raw:6,every:1.6},
 {id:'boots',n:t('Spring boots','Yaylı botlar'),d:t('Faster, and a higher jump','Daha hızlı, daha yükseğe'),p:280,x:3.4,z:1.3,need:'west'},
 {id:'press',n:t('Stamping press','Damga presi'),d:t('Stamps lumps into cogs: worth double','Parçayı çarka basar: değeri iki kat'),p:600,x:2.4,z:-2.1,need:'w1',box:[[2.4,-5.1,.5,.16,2.6],[2.4,-3.3,.5,.16,2.6]]},
 {id:'south',n:t('South bay','Güney güvertesi'),d:t('Room to live in','Yaşayacak bir yer'),p:900,x:0,z:5.9,need:'press',bay:1},
 {id:'w2',n:t('Second copper drill','İkinci bakır matkabı'),d:t('Richer copper, worth 10','Daha zengin bakır, değeri 10'),p:1100,x:-15.4,z:-2.1,need:'press',box:[[-15.4,-6,.75,.6,2.8]],raw:10,every:1.6},
 {id:'dog',n:t('Wheelie the tin dog','Teker, teneke köpek'),d:t('Brings fallen star rocks','Düşen yıldız taşlarını getirir'),p:1000,x:3.2,z:10.6,need:'south',box:[[5.2,10.4,.8,.8,1.4]]},
 {id:'house',n:t('Tin house','Teneke ev'),d:t('Well rested: a fifth more','Dinlenmiş eller: beşte bir fazla'),p:1700,x:-3.2,z:13.6,need:'south',box:[[-3.4,16.6,1.7,1.5,2.5]],plus:.2},
 {id:'east',n:t('East bay','Doğu güvertesi'),d:t('A deck for the rocket','Roket için güverte'),p:2600,x:6,z:2.4,need:'house',bay:1},
 {id:'glass',n:t('Star garden','Yıldız bahçesi'),d:t('Tin flowers: a fifth more','Teneke çiçekler: beşte bir fazla'),p:3200,x:2.8,z:13.6,need:'house',box:[[3.2,16.8,1.9,1.9,1.2]],plus:.2},
 {id:'rocket',n:t('Cargo rocket','Kargo roketi'),d:t('Empties the till by itself','Kasayı kendi boşaltır'),p:4200,x:13,z:1,need:'east',box:[[13,-2.6,1.1,1.1,1.1]]},
 {id:'mag',n:t('Great magnet','Büyük mıknatıs'),d:t('Pulls every star rock in','Bütün yıldız taşlarını çeker'),p:5200,x:-16.5,z:1.2,need:'rocket',box:[[-16.5,3.8,.8,.8,3]]},
 {id:'paint',n:t('Paint gate','Boya kapısı'),d:t('Painted cogs: worth double','Boyalı çark: değeri iki kat'),p:7000,x:4,z:-2.1,need:'rocket',box:[[4,-5.1,.42,.16,2.4],[4,-3.3,.42,.16,2.4]]},
 {id:'w3',n:t('Gold drill','Altın matkabı'),d:t('Gold lumps, worth 34','Altın parça, değeri 34'),p:12000,x:-12.4,z:-2.1,need:'paint',box:[[-12.4,-6,.75,.6,2.8]],raw:34,every:1.7},
 {id:'star',n:t('Star beacon','Yıldız feneri'),d:t('So that the others find you','Ötekiler seni bulsun diye'),p:36000,x:17,z:2.6,need:'w3',box:[[17,5,.9,.9,3]]}];
const IT=Object.fromEntries(ITEMS.map(i=>[i.id,i]));
/** What a lump is worth once it has gone through gate [g]. */
const GATES=[{id:'wash',x:.7,f:v=>v+2,k:1},{id:'press',x:2.4,f:v=>v*2,k:2},{id:'paint',x:4,f:v=>v*2,k:3}];
const fm=n=>n<10000?String(Math.floor(n)):n<1e6?(n/1e3).toFixed(n<1e5?1:0).replace('.0','')+'K':(n/1e6).toFixed(1)+'M';
const COGS='<svg class="cg" viewBox="0 0 24 24" aria-hidden="true"><path fill="currentColor" fill-rule="evenodd" d="M10.300 2h3.400l.5 2.700 1.900.8L18.400 4l2.400 2.400-1.600 2.300.8 1.900 2.600.5v3.400l-2.600.5-.8 1.900 1.600 2.300-2.400 2.400-2.300-1.600-1.900.8-.5 2.600h-3.400l-.5-2.600-1.900-.8-2.300 1.600-2.400-2.400 1.600-2.300-.8-1.900L1.400 14.500v-3.400l2.600-.5.8-1.900L3.200 6.400 5.600 4l2.300 1.500 1.900-.8zM12 8.600a4 4 0 1 0 0 8 4 4 0 0 0 0-8z"/></svg>';
/** What merely stands about: bay, what, x, z, turn. */
const PROPS=[['home','drums',-6,5.9,.4],['home','crate',6.1,5.9,.2],['west','crate',-20,5.8,.5],['west','drums',-9,5.6,2],['west','crate',-18.9,6,.1],['south','drums',-6,8.6,1],['south','crate',6,19.9,.3],['east','drums',19.8,-5.6,.8],['east','crate',8.4,5.8,.2],['east','crate',9.5,6.1,.7]];
