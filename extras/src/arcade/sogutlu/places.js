'use strict';
/* Söğütlü: indoors, the forest and the island. */
/* ---------- a room: wall, floor and a door mat ---------- */
const FLOORS={plank:(x,y)=>{const row=y>>3,m=y&7,sh=(row*13)%32;let k=m===0?3:m===7?0:2+(h2(row,(x+sh)>>5,7)>.55?1:0);if(((x+sh)&31)===0&&m<7)k=0;if(k>1&&vn(x/7,y,3)>.74)k--;return MAT.plank[k]},
 dark:(x,y)=>dk(FLOORS.plank(x,y),.28),tile:(x,y)=>{const a=((x>>3)+(y>>3))&1,e=(x&7)===0||(y&7)===0;return e?C('#b8a88c'):C(a?'#e6d8ba':'#d0bc96')},blue:(x,y)=>{const a=((x>>3)+(y>>3))&1,e=(x&7)===0||(y&7)===0;return e?C('#9ab0b8'):C(a?'#e8eef0':'#a8c8d0')},
 stone:(x,y)=>stone(x,y,MAT.cob,13,10,21,.08),earth:(x,y)=>{const n=vn(x/12,y/8,5)+(BAY[(y&3)*4+(x&3)]-.5)*.14;return MAT.path[n<.35?1:n>.68?3:2]},
 straw:(x,y)=>{const n=h2(x>>2,y,4);return n>.8?THATCH[3]:n>.62?THATCH[2]:FLOORS.earth(x,y)}};
function paintRoom(M){const W=M.w*16,H=M.h*16,p=P(W,H),q=M.room,rp=q.wall==='tas'?STONE:PLAS[q.wall||'ak'],fl=FLOORS[q.floor||'plank'];
 for(let y=0;y<H;y++)for(let x=0;x<W;x++){const c=M.ter[(y>>4)*M.w+(x>>4)];if(c===T_.VOID)p.set(x,y,'#0d0a14');else if(c===T_.WALL){const j=y-16;let v;if(q.wall==='tas')v=stone(x,j,STONE,11,8,9,.1);else{const n=vn(x/9,j/7,8)*.7+vn(x/3,j/3,8)*.3;v=rp[n<.3?2:n>.66?4:3];if(q.pat&&((x>>3)+(j>>3))%2===0&&(x&7)===3&&(j&7)===3)v=C(q.pat)}if(j<5)v=dk(v,.34-j*.05);if(j>19&&q.wall!=='tas'){v=WOOD[(x&7)===0?0:(x&7)===1?3:2];if(j===20)v=WOOD[4];if(j>29)v=WOOD[0]}p.set(x,y,v)}
  else{let v=fl(x,y);if(y<48+7)v=dk(v,.3-(y-48)*.035);if((x>>4)===1&&(x&15)<3)v=dk(v,.2);p.set(x,y,v)}}
 p.rect(16,13,W-32,3,WOOD[1]).hl(16,13,W-32,WOOD[3]);for(const x of[13,W-16])p.rect(x,13,3,H-26,WOOD[1]).vl(x,13,H-26,WOOD[2]);p.rect(13,H-16,W-26,3,WOOD[1]).hl(13,H-16,W-26,WOOD[3]);
 const d=q.door*16;p.rect(d,H-16,32,8,WOOD[2]).hl(d,H-16,32,WOOD[3]);p.rect(d+3,H-27,26,10,'#8a4a3a').rect(d+5,H-25,22,6,'#c8824a').hl(d+3,H-22,26,'#8a4a3a');
 for(const c of q.rugs||[]){const o=obj('carpet',1,c[2]);const s=o.cv.getContext('2d').getImageData(0,0,o.w,o.h),u=new Uint32Array(s.data.buffer);for(let j=0;j<o.h;j++)for(let i=0;i<o.w;i++)if(u[j*o.w+i])p.set(c[0]*16+i,c[1]*16+j,u[j*o.w+i])}
 return{cv:p.cv(),shore:[],W,H}}
function room(id,w,h,q,put){ROOMS[id]=Object.assign({id,w,h},q);MAPS['in_'+id]=S=>{const d=typeof w==='function'?w(S):[w,h],M=mapNew(d[0],d[1],id.length*7+3);const dr=q.door===undefined?(d[0]>>1)-1:q.door;M.fill(0,0,d[0],d[1],T_.VOID);M.fill(1,1,d[0]-2,2,T_.WALL);M.fill(1,3,d[0]-2,d[1]-4,T_.FLOOR);M.fill(dr,d[1]-1,2,1,T_.FLOOR);
 M.room=Object.assign({},q,{id,door:dr,rugs:typeof q.rugs==='function'?q.rugs(S):q.rugs});M.exits.push({x:dr,y:d[1]-1,w:2,h:1,out:1});M.spots={start:[dr,d[1]-2]};M.p=(n,x,y,s,act,v,o)=>M.put(n,x,y,Object.assign({s:s===0?0:s||[1,1],act,v:v||0},o||{}));put(M,S);return M}}
const ROOMS={};
const Wn=(M,...xs)=>{for(const x of xs)M.p('window',x,1,0,0,0,{wall:1,dy:4})};
const Wl=(M,n,x,v,act)=>M.p(n,x,1,0,0,v,{wall:1,dy:n==='blackboard'?8:n==='kilim'?12:n==='ayna'?12:4});

room('home',S=>S.house>2?[20,10]:S.house>1?[15,10]:[11,9],0,{door:4,wall:'ak',floor:'plank',from:['farm','home'],rugs:S=>S.house>1?[[4,5,0],[10,6,1]]:[[4,5,0]]},(M,S)=>{const m=S.flags.married;
 M.p(m?'bed2':'bed',m?2:1.6,5,[2,3],'sleep',0);M.p('stove',4,3,[1,1],'cook');M.p('shelf',5.5,3,[2,1],'books',1);M.p('radyo',7,3,[1,1],'radio');M.p('isbench',8.5,3,[2,1],'craft');Wn(M,4,7);M.p('ayna',m?10:3,3,[1,1],'mirror');
 M.p('table',5.5,6,[2,1],0,0);M.p('chair',4,6,[1,1],0);M.p('stool',7,6,[1,1],0);if(S.house<2)M.p('plant',9,7);
 if(S.house>1){M.p('hearth',11.5,3,[2,1],'hearth',0);M.p('sedir',12,8,[3,1],0,0);M.p('plant',13,3);Wl(M,'picture',10,1);M.p('shelf',10,8,[2,1],'books',2)}
 if(S.house>2){Wn(M,15,18);M.p('kose',14,3,[1,1],0,1);Wl(M,'kilim',16,1);if(S.kid)M.p(S.kid.age<14?'besik':'bed',S.kid.age<14?17.5:17.6,S.kid.age<14?4:5,[2,S.kid.age<14?1:3],'kid',3);else M.p('table',17.5,5,[2,1],0,1);M.p('crate',18,8)}
 M.spots.es=[S.house>1?10:7,S.house>1?6:5];M.spots.kid=[15,6]});
room('bakkal',11,9,{wall:'sari',floor:'tile',from:['village','shop:bakkal']},M=>{M.p('tezg',5.5,5,[2,1],'counter:bakkal',2);M.p('tezg',3.5,5,[2,1],'counter:bakkal',0);M.p('shelf',2.5,3,[2,1],0,0);M.p('shelf',6.5,3,[2,1],0,2);M.p('shelf',8.6,3,[2,1],0,3);M.p('sack',1,7);M.p('sack',2,7,[1,1],0,1);M.p('cratefruit',8,6,[1,1],0,0);M.p('cratefruit',9,6,[1,1],0,2);M.p('cratefruit',9,7,[1,1],0,1);M.p('barrel',1,5);Wn(M,4.5);M.spots.a=[[4,4],[7,6],[3,6],[5,7]]});
room('kahve',14,10,{wall:'gul',floor:'plank',pat:'#d88a7a',from:['village','shop:kahve'],rugs:[[5,5,0]]},M=>{M.p('tezg',3.5,5,[2,1],'counter:kahve',1);M.p('shelf',2.5,3,[2,1],0,2);M.p('hearth',11.5,3,[2,1],'hearth');Wn(M,5,8);Wl(M,'wallclock',6.5,0);Wl(M,'picture',9.5,0);M.p('table',7.5,7,[2,1],'fal',2);M.p('stool',6,7);M.p('stool',9,7);M.p('table',11.5,6,[2,1],'tavla',2);M.p('stool',10,6);M.p('chair',2,8,[1,1],0);M.p('sedir',7,3,[3,1],0,3);M.spots.a=[[3,4],[10,7],[7,8],[12,7],[9,8],[5,6],[4,8]]});
room('firin',12,9,{wall:'gul',floor:'tile',from:['village','shop:firin']},M=>{M.p('oven',9,4,[3,2],0,0);M.p('tezg',4.5,5,[2,1],'counter:firin',0);M.p('tezg',2.5,5,[2,1],'counter:firin',0);M.p('shelf',2.5,3,[2,1],0,0);M.p('sack',5,3);M.p('sack',6,3,[1,1],0,1);M.p('woodpile',9.5,7,[2,1]);Wn(M,4.5);Wl(M,'kilim',6.5,0);M.spots.a=[[3,4],[7,5],[6,7],[4,7]]});
room('demir',12,9,{wall:'tas',floor:'stone',from:['village','shop:demir']},M=>{M.p('ocak',2,4,[2,2]);M.p('ocak',4,4,[2,2]);M.p('anvil',3,6);M.p('tezg',8.5,5,[2,1],'counter:demir',3);M.p('barrel',10,3);M.p('crate',9,3);M.p('sack',10,7);M.p('woodpile',1.9,7,[2,1]);Wn(M,7);M.spots.a=[[8,4],[4,6],[6,6],[7,7]]});
room('marangoz',12,9,{wall:'yesil',floor:'dark',from:['village','shop:marangoz']},M=>{M.p('isbench',2.5,4,[2,1]);M.p('isbench',2.5,6,[2,1]);M.p('tezg',7.5,5,[2,1],'counter:marangoz',2);M.p('woodpile',9.6,3,[2,1]);M.p('chair',5,3);M.p('stool',6,3);M.p('shelf',7.5,3,[2,1],0,3);M.p('crate',10,7);Wn(M,3,5);M.spots.a=[[7,4],[4,5],[5,7],[9,6]]});
room('doktor',12,9,{wall:'ak',floor:'blue',from:['village','shop:doktor']},M=>{M.p('bed',1.6,5,[2,3],'yatak',1);M.p('bed',4.6,5,[2,3],'yatak',1);M.p('tezg',8.5,5,[2,1],'counter:doktor',2);M.p('shelf',8.5,3,[2,1],0,2);M.p('plant',10,3);M.p('chair',10,7);M.p('chair',9,7);Wn(M,3,6);M.spots.a=[[8,4],[6,6],[6,7],[3,7]]});
room('oda',15,10,{wall:'ak',floor:'plank',pat:'#c8b48c',from:['village','oda'],rugs:[[6,5,3]]},M=>{M.p('tezg',7.5,4,[2,1],'oda',2);M.p('shelf',2.5,3,[2,1],'kayit',1);M.p('shelf',4.5,3,[2,1],'kayit',1);M.p('table',11.5,4,[2,1],'proje',2);Wl(M,'blackboard',11,0);Wl(M,'picture',7,1);Wn(M,1.5,13);M.p('sedir',3,7,[3,1],0,1);M.p('sedir',11,8,[3,1],0,1);M.p('plant',13,3);M.p('plant',1,8);Wl(M,'kilim',5.8,2);Wl(M,'kilim',9,2);M.spots.a=[[8,3],[10,6],[5,6],[7,8],[12,6]]});
room('okul',15,10,{wall:'sari',floor:'plank',from:['village','house:nilufer']},M=>{Wl(M,'blackboard',5,0);M.p('table',5.5,4,[2,1],0,1);for(const y of[6,8])for(const x of[2.5,5.5])M.p('sirabank',x,y,[2,1]);M.p('shelf',1.6,3,[2,1],'kitap',1);for(const[x,y]of[[9.5,4],[12,4],[9.5,7],[12,7]])M.p('vitrin',x,y,[2,1],'muze');Wn(M,8.5,13);Wl(M,'picture',10.8,1);M.p('kose',13,8,[1,1],0,1);M.spots.a=[[4,3],[8,5],[7,7],[4,7],[11,5]]});
room('terzi',11,9,{wall:'mavi',floor:'plank',from:['village','house:perihan'],rugs:[[4,5,2]]},M=>{M.p('tezgah',2,4,[2,1]);M.p('dikis',7.5,4,[2,1]);M.p('shelf',4.5,3,[2,1],0,1);M.p('kose',9,7,[1,1],0,0);M.p('chair',8,6);Wn(M,6.5);Wl(M,'kilim',8.5,1);Wl(M,'kilim',2.5,2);M.spots.a=[[6,5],[4,6],[7,7],[3,7]]});
room('saat',10,8,{wall:'yesil',floor:'dark',from:['village','house:nizam']},M=>{M.p('isbench',2.5,4,[2,1]);for(const x of[2,3.2,4.4])Wl(M,'wallclock',x,0);Wn(M,6);M.p('shelf',7.5,3,[2,1],0,3);M.p('table',7,6,[2,1],0,2);M.p('stool',4,5);Wl(M,'wallclock',8.6,0);M.spots.a=[[4,4],[5,5],[3,6],[5,6]]});
room('nine',12,9,{wall:'mavi',floor:'plank',from:['village','house:sidika'],rugs:[[5,5,2]]},M=>{M.p('hearth',5.5,3,[2,1],'hearth');M.p('bed',1.6,5,[2,3],0,4);M.p('sedir',9,3,[3,1],0,0);M.p('table',6.5,6,[2,1]);M.p('shelf',10,7,[2,1],0,0);M.p('chair',4,6);Wn(M,3.4);Wl(M,'kilim',7.5,0);Wl(M,'picture',9.5,0);M.spots.a=[[8,5],[8,6],[4,5],[6,7]]});
room('posta',10,8,{wall:'sari',floor:'plank',from:['village','house:sukru']},M=>{M.p('tezg',5.5,4,[2,1],0,2);M.p('shelf',2.5,3,[2,1],0,1);M.p('crate',8,3);M.p('crate',8,5);M.p('sack',7,3);Wn(M,5);Wl(M,'picture',7,1);M.p('stool',2,5);M.spots.a=[[5,3],[3,5],[6,6],[4,6]]});
room('vet',12,9,{wall:'yesil',floor:'tile',from:['village','house:defne']},M=>{M.p('tezg',5.5,4,[2,1],0,2);M.p('shelf',2.5,3,[2,1],0,2);M.p('hay',9,4,[2,1]);M.p('nest',9,6,[1,1]);M.p('mama',8,7,[1,1],0,0);M.p('mama',9,7,[1,1],0,1);M.p('chair',2,6);M.p('plant',10,3);Wn(M,4.5,7.5);M.pets=[['kopek',7,6],['kopek',6,7],['kedi',3,7]];M.spots.a=[[5,3],[7,5],[4,6],[3,5]]});
room('ozan',10,8,{wall:'sari',floor:'plank',from:['village','house:ozan'],rugs:[[4,4,0]]},M=>{M.p('bed',1.6,5,[2,3],0,2);M.p('sedir',7,3,[3,1],0,3);M.p('stool',5,5);M.p('shelf',4,3,[2,1],0,1);Wn(M,7);Wl(M,'kilim',5.6,2);M.p('plant',8,6);M.spots.a=[[6,5],[4,6],[5,6],[7,5]]});
room('balik',10,8,{wall:'mavi',floor:'dark',from:['lake','house:tuna']},M=>{M.p('bed',1.6,5,[2,3],0,1);M.p('net',7,3,[2,1]);M.p('barrel',4,3);M.p('barrel',5,3);M.p('table',6,6,[2,1],0,2);Wn(M,3.5);Wl(M,'picture',5,1);M.spots.a=[[4,5],[5,5],[4,6],[7,5]]});
room('coban',9,8,{wall:'tas',floor:'earth',from:['hills','shop:coban']},M=>{M.p('tezg',4.5,5,[2,1],'counter:coban',2);M.p('hay',7,3,[1,1]);M.p('hay',7,6);M.p('bed',1.6,5,[2,3],0,2);M.p('stove',4,3);Wn(M,5.5);M.spots.a=[[5,4],[3,6],[5,6],[6,4]]});
room('maden',10,8,{wall:'tas',floor:'stone',from:['hills','house:bekir']},M=>{M.p('bed',1.6,5,[2,3],0,4);M.p('hearth',5.5,3,[2,1],'hearth');M.p('crate',8,3);M.p('barrel',8,4);M.p('table',6.5,6,[2,1],0,2);M.p('stool',5,6);Wn(M,3.4);Wl(M,'picture',7.5,0);M.spots.a=[[4,5],[4,4],[7,5],[4,6]]});
room('gulizar',10,8,{wall:'yesil',floor:'earth',from:['orman','house:gulizar'],rugs:[[4,4,3]]},M=>{M.p('bed',1.6,5,[2,3],0,2);M.p('kazan',4,3);M.p('shelf',6.5,3,[2,1],0,2);M.p('kurutma',7.5,6,[2,1]);M.p('plant',8,3);M.p('stool',4,5);M.p('kose',8,4,[1,1],0,2);Wn(M,5);M.pets=[['kedi',6,5]];M.spots.a=[[5,4],[5,5],[3,6],[6,6]]});
for(const[id,w,act]of[['kumes',12,'kumes'],['ahir',15,'ahir']])room(id,w,9,{wall:id==='ahir'?'gul':'sari',floor:'straw',from:['farm','barn:'+id]},(M,S)=>{M.p('feeder',3,3,[2,1],'feed:'+act,S.feed[act]?1:0);M.p('nest',6,3,[1,1],'collect:'+act,0);M.p('hay',w-2.5,3,[1,1]);M.p('sack',1,7);Wn(M,4.5,8);if(id==='ahir')M.p('barrel',10,3);M.p('sign',8,3,[1,1],'barnlist:'+act)});
room('mill',15,10,{wall:'tas',floor:'plank',from:['farm','mill']},(M,S)=>{M.p('millstone',7,6,[3,2],'mill',0);M.p('sack',2,4);M.p('sack',3,4,[1,1],0,1);M.p('sack',2,5);M.p('sack',12,4);M.p('sack',13,4);M.p('crate',12,7);M.p('ladderup',10,3,0);M.p('shelf',4.5,3,[2,1],0,1);Wn(M,7,12);M.p('table',11.5,8,[2,1],0,2);M.p('chair',10,8);Wl(M,'picture',5.8,0);M.spots.a=[[5,8],[9,7],[6,8],[4,7]]});

/* ---------- the forest west of the farm ---------- */
MAPS.orman=S=>{const M=mapNew(46,36,61),F=S.flags,pj=S.proj||{};
 M.fill(0,0,46,6,1,'lev');M.fill(0,0,12,12,1,'lev');M.fill(9,11,2,1,T_.STAIR);M.fill(9,11,2,1,0,'lev');
 M.fill(24,16,22,3,T_.PATH);M.fill(22,10,3,18,T_.PATH);M.fill(10,12,3,3,T_.PATH);M.fill(10,14,13,2,T_.PATH);M.fill(22,26,12,2,T_.PATH);
 M.fill(4,23,12,8,T_.WATER);M.fill(6,22,7,1,T_.WATER);M.fill(3,22,3,1,T_.SAND);M.fill(16,24,2,6,T_.SAND);M.fill(10,26,8,2,T_.PLANK);
 if(pj.kaplica){M.fill(36,22,5,3,T_.WATER);M.hot=[36,22,5,3]}else M.fill(36,22,5,3,T_.BED);
 M.fill(28,8,6,4,T_.DEEP);M.fill(14,18,6,3,T_.DEEP);
 border(M,[[45,15,1,5]]);
 addHouse(M,'h_gul',31,14,'house:gulizar');M.put('pot',28,14,{s:[1,1],v:1});M.put('kurutma',35,15,{s:[2,1]});
 M.put('mushroomring',16,20,{act:'halka',s:[1,1]});M.put('gravestone',5,9,{s:[1,1],act:'eskitas'});M.put('sutun',3,9,{s:[1,1]});M.put('sutun',7,9,{s:[1,1],v:1});
 deco(M,'sicaktas',[[35,22],[41,23,1],[36,26],[40,26,1]],{s:[2,1]});if(pj.kaplica){M.put('sign',34,25,{act:'kaplica',s:[1,1]});M.put('bench',38.5,21,{s:[2,1]});deco(M,'fener',[[35,21,1],[42,21]],{s:[1,1],lamp:1})}else M.put('sign',34,25,{act:'kaplica',s:[1,1]});
 if(pj.vagon)M.put('vagon',27,20,{act:'vagon',s:[2,1]});
 trees(M,[[19,8],[27,7],[37,8],[40,12],[42,8],[18,12],[14,10],[27,13],[38,17],[42,14],[20,17],[19,23],[27,23],[31,20],[29,29],[34,30],[39,29],[42,26],[42,32],[25,31],[20,31],[31,24],[3,16],[5,19],[8,17],[3,33],[12,20]]);
 trees(M,[[35,11],[24,8],[38,13],[17,6],[8,20],[33,33],[27,33]],'cam');deco(M,'bush',[[26,21,1],[33,17,1],[20,20],[13,17,1],[40,20],[28,25,1]],{s:[1,1]});deco(M,'tallgrass',[[25,12],[17,17,1],[30,22,2],[14,22],[37,31,1]]);deco(M,'reed',[[3,24],[15,31,1],[16,23]]);deco(M,'lily',[[7,25],[12,29,1],[6,28]]);deco(M,'flowers',[[21,24,1],[29,16,2],[37,19],[11,16,3]]);
 M.exit(45,14,1,6,'farm',1,16);M.spots={start:[43,17],gul:[29,17],hole:[[17,21],[30,31],[41,17],[26,29]]};M.field=0;M.stumps=[[18,26],[25,24],[37,27],[12,9],[40,18],[21,29]];return M};
/* ---------- the island in the lake: warm ground, old stones ---------- */
MAPS.ada=S=>{const M=mapNew(36,28,71);M.fill(0,0,36,28,T_.WATER);M.fill(6,5,24,17,T_.SAND);M.fill(8,4,18,2,T_.SAND);M.fill(8,7,20,13,T_.GRASS);M.fill(10,6,14,1,T_.GRASS);
 M.fill(9,7,9,3,1,'lev');M.fill(9,7,9,3,T_.GRASS);M.fill(13,9,2,1,T_.STAIR);M.fill(13,9,2,1,0,'lev');
 M.fill(17,20,2,5,T_.PLANK);M.fill(15,24,6,1,T_.PLANK);M.fill(17,12,2,8,T_.PATH);
 M.put('boat',21.5,24,{s:0,act:0});M.put('oltayer',20,21,{act:'kayik',s:[1,1]});
 M.put('sutun',10,8,{s:[1,1]});M.put('sutun',12,8,{s:[1,1],v:1});M.put('sutun',16,8,{s:[1,1]});M.put('hazine',14,7,{act:'adasandik',s:[1,1],v:S.flags.adasandik?1:0});
 trees(M,[[25,9],[27,13],[8,15],[27,18]],'sogut');trees(M,[[22,8],[9,19]],'kavak');deco(M,'bush',[[8,12,1],[24,11],[12,19,1]],{s:[1,1]});deco(M,'flowers',[[16,13,1],[22,18,2],[10,13,3],[26,16]]);deco(M,'reed',[[6,21],[29,6,1],[29,21]]);deco(M,'lily',[[4,8],[32,12,1],[31,20]]);deco(M,'bigrock',[[7,6],[28,20]],{s:[2,1]});
 M.spots={start:[17,21]};M.field=[19,11,24,16];M.warm=1;return M};
