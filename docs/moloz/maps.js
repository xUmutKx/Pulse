/* Load Bearing: the sites. Each map is built by rules; nothing is copied from anywhere. */
'use strict';
const MAPS={
 yard:{n:['The yard','Şantiye'],env:'morning',make(seed){const B=new Build(384,160,384,seed+3),r=B.r;B.ground('dirt');for(let i=0;i<60;i++)B.path(r.i(0,370),r.i(0,370),r.i(0,370)+8,r.i(0,370)+6,'gravel');B.road(0,300,384,330);B.fence(6,6,378,6,{kind:'mesh',h:16});B.fence(6,6,6,290,{kind:'mesh',h:16});B.fence(378,6,378,290,{kind:'mesh',h:16});
   B.house(40,40,90,64,{floors:1,fh:30,wall:'sheetblue',inner:'0',floor0:'concrete',roof:'gable',roofm:'sheet',rooms:0,use:'work',doors:[[1,.5,26,24]],leaf:0,winw:12});B.house(190,50,70,60,{floors:3,wall:'brickold',use:'office',doors:[[1,.5]]});
   B.cyl(310,GL,80,11,96,'brick',3);B.cyl(310,GL+84,80,12,4,'plwhite',3);B.hollow(290,GL,180,340,GL+26,220,'concrete',3);B.win(300,GL,217,314,GL+18,220,0);for(let i=0;i<5;i++)B.box(150,GL,40+i*18,153,GL+22+i*6,54+i*18,['plaster','wood','brick','concrete','sheetred'][i]);
   B.thing('fuel',60,GL,180).thing('gas',80,GL,184).thing('gas',86,GL,180).thing('fuel',300,GL,160);for(let i=0;i<9;i++)B.thing('crate',100+(i%3)*9,GL+Math.floor(i/3)*8.1,190);B.thing('pallet',150,GL,200).thing('barrel',160,GL,206);B.put('skip',200,GL,180,0);B.tree(30,260).tree(350,262).tree(120,262);
   B.spots.start=[190,GL,262,0];B.cars.push(['dozer',230,GL+1,240,Math.PI/2],['pickup',110,GL+1,240,Math.PI/2],['crane',280,GL+1,262,Math.PI/2]);return B}},
 street:{n:['Back street','Arka sokak'],env:'noon',make(seed){const B=new Build(448,224,384,seed+9);B.ground('grass');B.road(0,200,448,232);B.road(210,0,240,200,{side:10});B.crossing(210,190,240,200);
   B.house(20,110,80,70,{floors:2,wall:'plyellow',roof:'gable',doors:[[1,.5]]});B.house(118,104,80,76,{floors:4,wall:'brick',wall0:'concrete',use:'home',sills:'concrete'});B.house(262,96,96,84,{floors:7,wall:'concrete',inner:'plwhite',use:'office',cols:28,winw:14,gap:5,glass:'glassblue',frame:'steeldark'});B.house(372,120,60,60,{floors:1,wall:'brickyel',use:'shop',doors:[[1,.5,12,18]]});
   B.house(40,250,90,70,{floors:3,wall:'plpink',use:'home',doors:[[0,.5]]});B.house(160,252,70,60,{floors:2,wall:'plblue',roof:'gable',roofm:'roofdark',doors:[[0,.5]]});B.house(290,252,110,80,{floors:2,fh:28,wall:'brickold',use:'store',rooms:0,roof:'flat',doors:[[0,.5,22,22]],leaf:0});
   for(let i=0;i<6;i++)B.tree(24+i*74,346);B.post(150,194,{dir:1}).post(340,194,{dir:1}).post(90,238,{dir:3});B.hedge(20,186,90,190,7);B.thing('fuel',300,GL+.1,270).thing('gas',310,GL+.1,268).thing('boom',340,GL+.1,300);
   const P=[[130,GL+24.2,130],[150,GL+48.2,140],[290,GL+72.2,120],[330,GL+120.2,150],[60,GL+24.2,290],[190,GL+24.2,275]];P.forEach((p,i)=>B.thing(i&1?'trophy':'cash',p[0],p[1],p[2],{tag:'cash',v:150+i*50}));B.thing('core',150,GL+.2,150,{tag:'loot',id:'a',wired:true}).thing('core',320,GL+48.2,150,{tag:'loot',id:'b',wired:true}).thing('ledger',60,GL+24.2,140,{tag:'loot',id:'c'});
   B.spots.start=[226,GL,262,0];B.spots.tower=[262,GL+40,96,358,GL+168,180];B.cars.push(['van',226,GL+1,216,0,'paintyel',{van:true}],['saloon',60,GL+1,208,0],['dumper',360,GL+1,222,Math.PI],['tank',410,GL+1,280,-Math.PI/2]);return B}}
};
const JOBS=[
 {id:'cores',map:'street',kind:'steal',ids:['a','b','c'],n:['Sand in the concrete','Betondaki kum'],d:['Our client says the builder cheats on cement. Bring two wired core samples and the ledger. The first wire starts a 60 second clock, so open your way first.','Müşteri, müteahhidin çimentodan çaldığını söylüyor. Alarmlı iki karot numunesiyle defteri getir. İlk tel süreyi başlatır, önce yolunu aç.']},
 {id:'tower',map:'street',kind:'raze',zone:'tower',goal:.55,van:0,n:['Seven floors','Yedi kat'],d:['The office block has to come down. You need not break it all: find what carries it.','Ofis bloğu inecek. Hepsini kırman gerekmez: onu taşıyanı bul.']}
];
if(typeof module!=='undefined')module.exports=0;
