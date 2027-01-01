'use strict';
/* The five fields. Each has its road, its hills, its things, and the light of three hours: dusk (between the nights), night, and storm or whatever else it brings. */
const SIEGES={};const nrm3=v=>{const l=Math.hypot(...v);return v.map(x=>x/l)};
SIEGES.harvest={id:'harvest',n:['Harvest Road','Hasat Yolu'],d:['Wheat, a mill and one road. The dead come up from the old crypt.','Buğday, bir değirmen ve tek yol. Ölüler eski mezarlıktan çıkar.'],rule:['One road, two hills. A good place to learn.','Tek yol, iki tepe. Öğrenmek için iyi bir yer.'],seed:5,size:[64,44],cash:650,
 lay:['grass','road','dirt','rock'],glo:[.05,.12,.05,.15],
 roads:[[[-33,-13],[-27,-12.5],[-21,-10],[-19,-3],[-22,4],[-19,11.5],[-11,14],[-4,10],[-3.5,2],[-4,-6],[1,-12.5],[9,-13],[13.5,-7],[11,0],[8,7],[12,13.5],[20,13],[24,7],[25.5,1],[31,-1]]],
 high:[{x:-12,z:3.5,r:[4.2,4.6],h:2.2},{x:4,z:-1.5,r:[3.4,5],h:2.1},{x:19,z:-1,r:[3.2,4.6],h:2.3},{x:-29,z:1,r:[3.6,4.2],h:2.2},{x:17.5,z:-17,r:[5,2.6],h:2.1}],
 tint(x,y,z,n,rd,cl,L){const a=L.fbm(x*.11+20,z*.11),g=mixC(0x8a9a48,0xb0a452,smooth(.35,.7,a)),d=mixC(g,0x9a7e58,rd);const wheat=WHEAT(x,z)?mixC(0xa8905a,0xb89c58,n):null;const c=wheat&&rd<.2?wheat:d;return mixC(c,0x94887a,cl)},
 mix(x,y,z,n,d){return Math.max(smooth(.60,.72,n)*.8,WHEAT(x,z)?.9:0)},
 dress(L,put){const R=L.R,S=(...a)=>DRESS.scatter(L,put,...a),row=(...a)=>DRESS.row(L,put,...a);
  put('arch',-31.5,-13,{a:PI/2});put('crypt',-29.5,-19.5,{a:.35});for(const[x,z]of[[-26,-17],[-23.5,-18],[-21,-16.5],[-25,-20.5],[-22,-20],[-19,-19],[-28,-8.5],[-25,-7.5],[-30,-7.5]])put('grave',x,z,{a:(R()-.5)*.7,roll:(R()-.5)*.25});
  row('wall',[[-32,-16.5],[-27.5,-16.5]],2.1);row('wall',[[-32,-10],[-28,-9.8]],2.1);put('deadtree',-18,-14.5,{s:1.3});put('deadtree',-32,-5.5,{s:1.1,a:2});put('deadtree',-25.5,-22.5,{s:1.4,a:1});
  put('gate',30.5,-1,{a:-PI/2});for(const z of[6,8.2,10.4,-8,-10.2,-12.4])put('pal',30.8,z+(z>0?-.5:.5),{a:PI/2});put('tower',28.5,13,{a:.3});put('tent',25.5,-9.5,{a:.5});put('tent',28.3,-13.5,{a:-.3});put('camp',25.2,-13);put('crate',22.8,-12.2,{a:.3});put('crate',23.5,-13.2,{a:.9,s:.8});put('barrel',22.3,-10.8);put('bags',27.2,3.2,{a:PI/2});put('bags',27.2,-4.6,{a:PI/2});put('spikes',28.5,5.2,{a:-PI/2});put('spikes',28.5,-6.5,{a:-PI/2});
  put('house',-10.5,-16,{a:.25});put('barn',-2.5,-19,{a:-.2});put('well',-6.6,-13.2);put('mill',24.5,18.2,{a:-2.7});put('house',2.5,18.6,{a:PI-.3});put('stack',-14.8,-10.5);put('stack',-17,-20,{s:.85});put('cart',-6.5,-9.2,{a:1.2});put('scarecrow',-27,14.5,{a:.8});put('scarecrow',16.5,7.5,{a:-.6});
  put('hay',-13.8,-7.5,{a:.5});put('hay',-12.3,-8.2,{a:1.4});put('hay',5.8,14.6,{a:.3});put('hay',15.8,18.5,{a:2});put('hay',-31,18,{a:.2});put('sign',-16.8,-7.5,{a:.6});put('sign',23,10.5,{a:-1.8});put('log',-7,18.5,{a:.4});put('stump',-1,15.8);put('barrel',-7.6,-17.4);put('barrel',-7,-16.6);put('crate',1.6,-16.4,{a:.4});
  for(const[x,z,a]of[[-24,-9.2,0],[-15.6,-3,PI],[-25,7.5,0],[-14.3,10.8,2],[-7.2,6.2,PI],[-.4,-7.5,0],[5,-15.4,1.5],[16.8,-9.5,0],[14.5,3.2,0],[5,9.5,PI],[16,10.6,1.6],[21,2.6,PI],[27.4,-3.4,0]])put('lamp',x,z,{a});
  row('fence',[[-32,8.5],[-25.5,8.8]],2.1);row('fence',[[-32,21],[-20,21],[-14.5,17.5]],2.1);row('fence',[[-16,-12.2],[-16,-21]],2.1,{gap:(x,z)=>z<-16&&z>-18.5});row('fence',[[1.5,15.3],[8.5,16.5]],2.1);row('fence',[[17,16.2],[19.5,20.5]],2.1);row('wall',[[6.5,-16.5],[12.5,-16.8]],2.1);row('fence',[[17,-11.5],[20,-13]],2.1);
  S('oak',9,{out:4,keep:4,s:[.85,1.3],r:.6});S('oak',34,{out:-1,keep:5,s:[1,1.6]});S('poplar',26,{out:0,keep:4,s:[.9,1.4]});S('pine',40,{out:-3,keep:6,s:[1,1.9]});for(const[x,z]of[[-3,21],[-14,-20.5],[9.5,20.5],[20.5,-20],[-20.5,18.5]])put('oak',x,z,{s:1.1,a:R()*6});
  S('bush',46,{keep:3,c:[0xffffff,0xe8e0a0,0xd8ffd0],s:[.7,1.3]});S('rock1',16,{keep:2.8,s:[.5,1.1]});S('rock2',7,{out:1,keep:4,s:[.7,1.3]});
  const wb=[-33,11,-15,22];S('wheat',900,{box:wb,keep:2.3,test:(x,z)=>WHEAT(x,z),s:[.9,1.25],r:0});S('wheat',330,{box:[13,3,20,12],keep:2.2,test:(x,z)=>WHEAT(x,z),s:[.9,1.2],r:0});
  const gc=[0xb4c060,0xc8c468,0x9cb050,0xd8c870];S('tuft',1500,{keep:1.9,c:gc,s:[.7,1.5],r:0,test:(x,z)=>!WHEAT(x,z)});S('flower',190,{keep:2.1,c:[0xffe07a,0xffffff,0xe85a4a,0xb8a0ff],s:[.8,1.3],r:0,test:(x,z)=>!WHEAT(x,z)});
  L.movers=[{n:'sails',x:24.5-Math.sin(.44)*1.72,y:L.at(24.5,18.2)+5.2,z:18.2-Math.cos(.44)*1.72,a:-2.7-PI/2,w:.45}]},
 gate:[30,-1],cam:[0,1,44],
 env:{sun:nrm3([-.50,.66,.56]),
  dusk:{sunC:[2.7,1.55,.85],ambU:[.52,.50,.70],ambD:[.34,.25,.22],fog:[.80,.54,.42,.0085],skyA:[.22,.28,.52],skyB:[.98,.62,.40],exp:.62,night:0,lamp:.55},
  night:{sunC:[.42,.58,1.02],ambU:[.17,.23,.43],ambD:[.09,.10,.17],fog:[.08,.12,.24,.011],skyA:[.02,.035,.11],skyB:[.09,.14,.28],exp:1.0,night:1,lamp:1.25},
  dawn:{sunC:[2.9,2.0,1.3],ambU:[.60,.62,.80],ambD:[.40,.34,.30],fog:[.92,.74,.62,.006],skyA:[.32,.46,.74],skyB:[1,.80,.60],exp:.62,night:0,lamp:.2}},
 nights:NIGHTS('harvest',{k:1,pay:1}),mus:0,part:'leaf'};
function WHEAT(x,z){return(x>-33&&x<-16&&z>13.6-.35*(x+33)*-.02&&z<20.5&&!(x>-29&&x<-25&&z<16))||(x>13.6&&x<18.8&&z>5&&z<11&&x+z<27.5)}
