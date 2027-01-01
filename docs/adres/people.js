/* The people: paper puppets, pinned at the joints. One drawing serves for the small one in the street and for the face beside the words. */
'use strict';
const WHO={
  deniz:{n:['Deniz','Deniz'],skin:'#c98f63',hair:'#3a2c28',cut:'curl',hat:'knit',hc:'#e0a62e',coat:'#3f6350',trim:'#2f4c3d',pants:'#4a4250',shoe:'#3a2a22',scarf:'#b8402e',brush:1,age:1,stub:1,nose:1.05},
  yusuf:{n:['Yusuf','Yusuf'],skin:'#a96f48',hair:'#d8d0c2',cut:'short',hat:'flat',hc:'#5a5348',coat:'#6b4a33',trim:'#4d3423',pants:'#39404c',shoe:'#2a2422',beard:'#d8d0c2',age:2,nose:1.25,long:1},
  hacer:{n:['Hacer','Hacer'],skin:'#d6a478',hair:'#5a3626',cut:'bun',hat:'cloth',hc:'#f1e6d0',coat:'#a8462f',trim:'#f1e6d0',apron:'#efe4cc',pants:'#5b3a34',shoe:'#33241f',age:1,nose:.95},
  makbule:{n:['Makbule','Makbule'],skin:'#c48a5e',hair:'#8a8480',cut:'bun',coat:'#2f5f7a',trim:'#e08a2e',vest:'#e08a2e',pants:'#3c3a44',shoe:'#2a2422',glasses:1,age:2,nose:1.1},
  riza:{n:['Rıza','Rıza'],skin:'#cf9a6e',hair:'#2c2422',cut:'bald',coat:'#7d8a5a',trim:'#5f6a42',apron:'#e9dfc6',pants:'#3a3230',shoe:'#2a2020',mous:'#2c2422',age:1,nose:1.2},
  nergis:{n:['Nergis','Nergis'],skin:'#8f5b3c',hair:'#241a1c',cut:'bob',coat:'#7a4a86',trim:'#f0c050',pants:'#3a3348',shoe:'#2a1f26',glasses:2,age:0,nose:.9},
  foto:{n:['Cavit','Cavit'],skin:'#d9ab80',hair:'#b9afa2',cut:'swept',coat:'#3d3a46',trim:'#c8402c',pants:'#2f2c36',shoe:'#1e1a1e',bow:'#c8402c',age:2,nose:1.1},
  clerk:{n:['Sevim','Sevim'],skin:'#d2a077',hair:'#7a3c26',cut:'bob',coat:'#35607a',trim:'#dfe6e0',pants:'#2c3742',shoe:'#201c20',age:1,nose:1},
  ece:{n:['Ece','Ece'],skin:'#b67b52',hair:'#1f1718',cut:'tail',coat:'#2f78b8',trim:'#1f5588',pants:'#2b2f44',shoe:'#e8e2d4',bag:'#e8b23a',age:0,nose:.85,scarf:'#e8b23a'},
  cemal:{n:['Cemal','Cemal'],skin:'#b98258',hair:'#3a2a24',cut:'short',hat:'cap',hc:'#c9a23a',coat:'#c9a23a',trim:'#2c4a78',pants:'#2c4a78',shoe:'#221c1c',mous:'#3a2a24',bag:'#7a4a2a',age:1,nose:1.1},
  halil:{n:['Halil Bey','Halil Bey'],skin:'#dcae88',hair:'#efeae0',cut:'bald',hat:'felt',hc:'#4a3a3a',coat:'#5a4a5c',trim:'#3d3040',pants:'#40383e',shoe:'#241c1c',mous:'#efeae0',glasses:1,cane:1,long:1,age:3,nose:1.3}};
const POOL={skin:['#d9ab80','#c98f63','#b67b52','#8f5b3c','#a96f48','#e0b690'],hair:['#241a1c','#3a2a24','#5a3626','#8a4a26','#8a8480','#d8d0c2'],cut:['short','bob','curl','tail','swept','bun','bald'],coat:['#8a3a3a','#3a5a7a','#5a6a3a','#6a4a6a','#a86a2a','#3a3a46','#7a6a5a','#2a6a66','#b05a3a','#9a8a6a'],pants:['#2f2c36','#3a3f52','#4a3a30','#54504a','#2a3a40']};
const randomWho=r=>{const q=k=>POOL[k][r()*POOL[k].length|0],c=q('coat'),cut=q('cut'),age=r()*3|0,h=age===2&&r()<.6?'#a8a098':q('hair');return{skin:q('skin'),hair:h,cut,coat:c,trim:sh(c,.72),pants:q('pants'),shoe:'#2a2220',age,nose:.85+r()*.4,long:r()<.4,scarf:r()<.5?q('coat'):0,hat:r()<.3?(r()<.5?'knit':'flat'):0,hc:q('coat'),glasses:r()<.2?1:0,bag:r()<.4?q('pants'):0,mous:cut!=='bob'&&cut!=='tail'&&cut!=='bun'&&r()<.35?h:0}};

/** A head of about 84 by 104, its middle at 0,0, turned a little to the right. [m] mood -1..1, [z] eyes shut. */
function head(g,w,m=.2,z=0){const S=w.skin,H=w.hair,dk=sh(S,.74),li=sh(S,1.25),r=rng(w.coat.charCodeAt(2)*99+w.age),c=w.cut;
  // behind
  if(c==='bob')piece(g,blob([[-44,-34],[-52,4],[-46,44],[-18,54],[20,50],[40,38],[40,0],[30,-46],[-10,-60]]),sh(H,.85));
  if(c==='tail'){piece(g,blob([[-38,-34],[-66,-30],[-78,2],[-70,34],[-60,38],[-60,8],[-50,-6],[-34,-10]]),sh(H,.85));}
  if(c==='bun')piece(g,oval(-34,-48,19,17),sh(H,.9));
  if(c==='curl')piece(g,blob([[-42,-34],[-54,-8],[-46,20],[-30,30],[-20,0],[10,-50]]),sh(H,.85));
  piece(g,box(-16,34,30,34),dk,{sh:2});
  // the far ear is hidden; the near one
  piece(g,oval(-37,6,9,12,-.15),sh(S,.93),{sh:2});ink(g,1.8,rgba(sh(S,.5),.7));arc(g,-41,2,-34,2,-35,11);
  const F=blob([[-36,-36],[-38,6],[-32,34],[-12,51],[10,53],[30,38],[37,8],[34,-34],[6,-52]]);piece(g,F,S,{sh:2.5});
  g.save();g.clip(F);glow(g,-20,20,17,'#c8442e',.24);glow(g,30,18,15,'#c8442e',.26);if(w.stub){g.globalAlpha=.16;g.fillStyle=H;g.fill(blob([[-34,22],[-18,30],[0,30],[14,27],[36,20],[32,48],[4,60],[-26,46]]));g.globalAlpha=1}
  g.fillStyle=rgba(sh(S,.5),.16);g.fillRect(-50,-60,18,130);g.restore();
  // eyes
  const ey=(x,k)=>{if(z){ink(g,2.6);arc(g,x-6*k,-3,x,3,x+6*k,-3);return}g.fillStyle='#fbf3e2';g.beginPath();g.ellipse(x,-3,7.2*k,5.6,0,0,TAU);g.fill();g.fillStyle='#2a1a14';g.beginPath();g.arc(x+2*k,-2.6,4.1,0,TAU);g.fill();g.fillStyle='#fff';g.beginPath();g.arc(x+3.3*k,-4.2,1.2,0,TAU);g.fill();ink(g,2.5);arc(g,x-8*k,-4,x,-12.5,x+8*k,-4)};ey(-10,1);ey(22,.86);
  if(w.age>0){ink(g,1.3,rgba(sh(S,.45),.55));arc(g,-17,6,-10,10,-3,6);arc(g,16,6,22,10,28,6);if(w.age>1){arc(g,-12,-33,4,-37,24,-32);arc(g,-10,-27,6,-31,24,-26);arc(g,-24,2,-28,5,-30,10)}}
  const bc=w.hair==='#efeae0'||w.hair==='#d8d0c2'?'#b8b0a2':sh(H,.8),bt=m<-.2?4:-1;piece(g,cut([[-20,-15+bt*.2],[-4,-19+bt],[-2,-15+bt],[-20,-11]],.4),bc,{sh:1,e:0});piece(g,cut([[14,-16+bt],[30,-16],[31,-12],[14,-12+bt]],.4),bc,{sh:1,e:0});
  // mouth, then what grows over it
  if(w.beard){piece(g,cut([[-37,10],[-30,20],[-12,24],[8,22],[24,22],[37,8],[36,38],[26,58],[18,52],[12,66],[4,56],[-4,66],[-10,54],[-18,60],[-24,46],[-34,40]],1),w.beard,{sh:2});ink(g,1.3,'rgba(90,70,50,.4)');for(let i=0;i<9;i++){const x=-24+i*6.5;line(g,[[x,32+r()*6],[x+1,44+r()*8]])}}
  ink(g,2.8,'#5a2418');arc(g,-3,34-m*1.5,10,34+m*9,22,32.5-m*2.5);
  if(w.mous||w.beard){const q=w.mous||w.beard;piece(g,blob([[-15,31],[-6,24],[8,22],[20,23],[29,30],[20,30],[9,28],[-4,31]]),q,{sh:1.5})}
  const n=w.nose;piece(g,blob([[9,-9],[12,0],[10+12*n,13],[8+9*n,19],[6,18],[4,12]]),li,{sh:2.2,e:.9});g.fillStyle=rgba(sh(S,.5),.4);g.beginPath();g.ellipse(7+6*n,17.5,4,1.7,0,0,TAU);g.fill();
  if(w.glasses){ink(g,2.6,w.glasses>1?'#d8a030':'#33282a');g.beginPath();g.ellipse(-10,-2,13,11.5,0,0,TAU);g.moveTo(36,-2);g.ellipse(23,-2,12,11.5,0,0,TAU);g.moveTo(3,-4);g.lineTo(11,-4);g.moveTo(-23,-4);g.lineTo(-38,-1);g.stroke();g.fillStyle='rgba(255,255,255,.14)';g.beginPath();g.ellipse(-10,-2,12,10.5,0,0,TAU);g.ellipse(23,-2,11,10.5,0,0,TAU);g.fill()}
  // hair in front
  if(c==='short'||c==='swept')piece(g,blob([[-43,6],[-44,-28],[-32,-54],[0,-64],[28,-56],[39,-36],[c==='swept'?10:26,-36],[-6,-34],[-26,-28],[-32,-8]]),H);
  if(c==='bob')piece(g,blob([[-46,30],[-50,-20],[-36,-56],[0,-66],[30,-56],[41,-30],[40,-20],[20,-40],[-4,-38],[-26,-22],[-32,10],[-36,34]]),H);
  if(c==='tail'||c==='bun')piece(g,blob([[-43,0],[-44,-32],[-28,-58],[2,-65],[30,-55],[39,-30],[30,-36],[6,-44],[-18,-36],[-32,-20],[-36,0]]),H);
  if(c==='curl')for(const a of[[-40,-14,11],[-41,-30,12],[-32,-46,13],[-16,-54,13],[2,-57,13],[18,-52,12],[31,-42,11]])piece(g,oval(a[0],a[1],a[2],a[2]*.92),sh(H,.95+r()*.2),{sh:1.5});
  if(c==='bald'){piece(g,blob([[-44,14],[-46,-12],[-38,-26],[-33,-10],[-35,8]]),H,{sh:1.5});ink(g,2,rgba(li,.8));arc(g,-10,-44,4,-49,18,-44)}
  if(w.hat==='knit'){piece(g,blob([[-44,-22],[-45,-46],[-28,-72],[2,-79],[30,-68],[42,-42],[40,-24]]),w.hc);ink(g,1.6,rgba(sh(w.hc,.55),.5));for(let i=-3;i<=3;i++)arc(g,i*11,-32,i*11,-54,i*7.5,-70);piece(g,cut([[-47,-38],[43,-42],[44,-24],[-46,-19]],1),sh(w.hc,.86));ink(g,1.6,rgba(sh(w.hc,.5),.5));for(let x=-42;x<42;x+=7)line(g,[[x,-36-x*.04],[x+1,-22-x*.04]]);piece(g,oval(-2,-80,9,8),sh(w.hc,1.2))}
  if(w.hat==='flat'){piece(g,blob([[-46,-28],[-48,-50],[-22,-68],[16,-68],[42,-52],[44,-34],[0,-36]]),w.hc);piece(g,blob([[8,-42],[36,-44],[60,-32],[56,-26],[30,-30],[6,-32]]),sh(w.hc,.8))}
  if(w.hat==='cap'){piece(g,blob([[-43,-26],[-44,-50],[-20,-70],[14,-70],[38,-52],[40,-32],[0,-32]]),w.hc);piece(g,cut([[-43,-38],[41,-42],[41,-32],[-42,-27]]),'#2c4a78',{sh:1});piece(g,blob([[6,-38],[36,-40],[64,-28],[58,-22],[30,-27],[4,-28]]),'#2c4a78')}
  if(w.hat==='felt'){piece(g,blob([[-34,-36],[-33,-68],[-10,-78],[4,-72],[20,-78],[33,-64],[35,-38]]),w.hc);piece(g,cut([[-35,-48],[35,-50],[36,-38],[-35,-36]]),sh(w.hc,.6),{sh:1});piece(g,blob([[-58,-32],[-30,-41],[30,-43],[58,-36],[40,-28],[-36,-26]]),sh(w.hc,1.1))}
  if(w.hat==='cloth'){piece(g,blob([[-46,0],[-48,-36],[-28,-64],[4,-68],[32,-56],[40,-32],[28,-38],[0,-44],[-24,-36],[-36,-16]]),w.hc);for(const[x,y]of[[-34,-42],[-16,-54],[6,-56],[24,-48],[-40,-20]]){g.fillStyle='#b8402e';g.beginPath();g.arc(x,y,2.4,0,TAU);g.fill()}piece(g,blob([[-44,-8],[-64,-4],[-70,14],[-58,10],[-48,6]]),sh(w.hc,.92),{sh:2})}
  if(w.brush){g.save();g.translate(-40,-10);g.rotate(-1.12);piece(g,box(-26,-2.6,52,5,.3),'#d8a458',{sh:1.5});piece(g,box(20,-4,10,8,.3),'#c8ccd0',{sh:1});piece(g,blob([[30,-5],[44,-3],[50,0],[44,4],[30,5]]),'#b8402e',{sh:1});g.restore()}}
/** Head and shoulders for the cards; 0,0 is the middle of the head. */
function bust(g,w,m,z){const C=w.coat;piece(g,blob([[-84,150],[-80,96],[-54,70],[-18,60],[22,60],[56,72],[78,100],[82,150]]),C,{sh:5});
  if(w.vest)for(const x of[-46,30])piece(g,box(x,66,16,90),w.vest,{sh:1});
  piece(g,cut([[-30,58],[-2,92],[-20,112],[-46,68]]),w.trim);piece(g,cut([[30,58],[2,92],[20,112],[48,70]]),w.trim);ink(g,2,rgba(sh(C,.5),.6));line(g,[[0,92],[0,150]]);for(const y of[108,130])brad(g,7,y,3.4);
  if(w.apron){piece(g,cut([[-30,92],[32,92],[40,152],[-40,152]]),w.apron)}
  head(g,w,m,z);
  if(w.scarf){piece(g,blob([[-36,46],[-40,62],[-16,76],[16,76],[38,62],[34,48],[14,60],[-14,60]]),w.scarf);piece(g,cut([[8,68],[26,64],[34,112],[28,108],[24,114],[18,109],[13,114]]),sh(w.scarf,.88))}
  if(w.bow){piece(g,cut([[-20,58],[0,66],[20,58],[20,78],[0,70],[-20,78]]),w.bow,{sh:2});piece(g,oval(0,68,5),sh(w.bow,1.2),{sh:1})}}

/** The small one: baked once in parts, then moved at its pins. Feet stand at 0. */
const PB=2.4;
function bake(w){if(w.sp)return w.sp;const part=(x,y,a,b,f)=>{const c=mk(a*PB,b*PB),g=c.getContext('2d'),k=Art.k;Art.k=PB;g.scale(PB,PB);g.translate(x,y);f(g);Art.k=k;return{c,x,y,a,b}},lg=w.long?-26:-37;
  const leg=f=>part(9,5,26,52,g=>{piece(g,cut([[-5.5,-2],[5.5,-2],[4.5,37],[-4.5,37]],.5),sh(w.pants,f),{sh:1.5,e:.8});piece(g,blob([[-6,35],[6,35],[14,40],[14,44],[-6,44],[-7,40]]),sh(w.shoe,f),{sh:1.2,e:.8})});
  const arm=f=>part(8,6,20,48,g=>{piece(g,cut([[-5,-3],[5,-3],[4.5,31],[-4,31]],.5),sh(w.coat,f),{sh:1.5,e:.8});piece(g,box(-5,26,10,5,.3),sh(w.trim,f),{sh:0,e:0});piece(g,oval(.5,34,4.6,5),sh(w.skin,f),{sh:1,e:.6})});
  return w.sp={legF:leg(1),legB:leg(.72),armF:arm(1.06),armB:arm(.74),head:part(28,32,60,64,g=>{g.scale(.37,.37);Art.k=PB*.37;head(g,w,.15)}),lid:part(28,32,60,64,g=>{g.scale(.37,.37);Art.k=PB*.37;head(g,w,0,1)}),
    body:part(26,94,54,76,g=>{if(w.bag&&!w.cane)piece(g,blob([[-24,-80],[-12,-84],[-10,-52],[-22,-50],[-26,-62]]),w.bag,{sh:1.5,e:.8});piece(g,cut([[-13,-88],[11,-88],[15,-70],[17,lg],[-17,lg],[-15,-70]],.8),w.coat,{sh:2,e:.9});ink(g,1,rgba(sh(w.coat,.5),.7));line(g,[[3,-84],[4,lg+1]]);if(w.vest)piece(g,box(-15,-64,31,7,.4),w.vest,{sh:0,e:.5});if(w.apron)piece(g,cut([[-4,-76],[13,-76],[16,lg+2],[-8,lg+2]],.5),w.apron,{sh:1,e:.6});piece(g,box(-16,lg-4,33,4,.4),w.trim,{sh:0,e:0});if(w.scarf){piece(g,blob([[-13,-92],[13,-92],[15,-84],[0,-80],[-14,-84]]),w.scarf,{sh:1.2,e:.6});piece(g,cut([[-10,-85],[-3,-84],[-5,-66],[-12,-68]],.4),sh(w.scarf,.86),{sh:1,e:.5})}})}}
const put=(g,p,x,y,a)=>{g.save();g.translate(x,y);if(a)g.rotate(a);g.drawImage(p.c,-p.x,-p.y,p.a,p.b);g.restore()};
/** [q]: x, y, dir, pose, ph (the step), paper (what is on the back), cart. */
function puppet(g,w,q){const s=bake(w),p=q.pose||'stand',ph=q.ph||0,b=p==='walk'?Math.abs(Math.sin(ph))*2.2:Math.sin((q.tm||0)*1.7)*.5;g.save();g.translate(q.x,q.y);
  g.fillStyle='rgba(18,8,10,.3)';g.beginPath();g.ellipse(2,1,p==='sleep'?58:22,5,0,0,TAU);g.fill();g.scale((q.dir||1)*(q.s||1),q.s||1);
  if(p==='sleep'){g.translate(58,-11);g.rotate(-Math.PI/2);put(g,s.legB,-4,-42,.1);put(g,s.legF,4,-42,-.14);put(g,s.body,0,0);put(g,s.lid,2,-106,.1);put(g,s.armF,-2,-82,-.5);g.restore();return}
  if(p==='sit'){g.translate(0,24);put(g,s.armB,8,-81,-.6);put(g,s.legB,5,-41,-1.5);put(g,s.body,0,0);put(g,s.legF,-3,-38,-1.36);put(g,s.head,2,-105+b,q.nod||.03);put(g,s.armF,-9,-81,-.95);brad(g,-9,-81,1.6);g.restore();return}
  const wk=p==='walk'?Math.sin(ph)*.52:0,bend=p==='bend'?.85:0;
  put(g,s.legB,5,-42,-wk);put(g,s.legF,-4,-42,wk);g.translate(0,-42-b);if(bend)g.rotate(bend);g.translate(0,42);
  put(g,s.armB,9,-81,p==='bend'?-1.5:p==='wave'?.1:wk*.8-.06);
  if(q.paper>0){const n=Math.min(7,Math.ceil(q.paper/2.4));for(let i=0;i<n;i++){g.fillStyle=i%2?'#b88a58':'#a87c4c';g.fillRect(-22-i*2.6,-92-(i%3)*3,3,44+(i*7%11));g.fillStyle='#e0b47c';g.fillRect(-22-i*2.6,-92-(i%3)*3,.9,44+(i*7%11))}ink(g,1.3,'#efe0c0');line(g,[[-10,-78],[-22-n*2.6,-72]]);line(g,[[-12,-58],[-22-n*2.6,-58]])}
  put(g,s.body,0,0);put(g,s.head,2,-105,(p==='walk'?Math.sin(ph*2)*.03:Math.sin((q.tm||0)*.9)*.02)-bend*.3);
  put(g,s.armF,-9,-81,p==='wave'?2.55+Math.sin((q.tm||0)*12)*.22:p==='bend'?-1.35:p==='ask'?-1.1:-wk*.9+.05);brad(g,-9,-81,1.7);
  if(w.cane){ink(g,2.4,'#7a4a26');line(g,[[14,-46],[20-wk*12,0]])}
  g.restore()}

const DOG={};
function dog(g,q){if(!DOG.b){const k=Art.k;Art.k=PB;const part=(x,y,a,b,f)=>{const c=mk(a*PB,b*PB),h=c.getContext('2d');h.scale(PB,PB);h.translate(x,y);f(h);return{c,x,y,a,b}},C='#c08a4e';
    DOG.b=part(30,40,62,34,h=>{piece(h,blob([[-24,-32],[-26,-20],[-18,-13],[4,-14],[20,-13],[25,-24],[18,-34],[0,-31]]),C,{sh:1.5,e:.8});piece(h,blob([[-16,-32],[-4,-32],[-2,-22],[-12,-20]]),'#8a5a30',{sh:0,e:0})});
    DOG.l=part(5,3,10,22,h=>piece(h,cut([[-3.4,-1],[3.4,-1],[2.6,15],[-3.4,15]],.3),sh(C,.92),{sh:1,e:.6}));DOG.m=part(5,3,10,22,h=>piece(h,cut([[-3.4,-1],[3.4,-1],[2.6,15],[-3.4,15]],.3),sh(C,.68),{sh:1,e:.6}));
    DOG.t=part(20,16,24,20,h=>piece(h,blob([[1,2],[-8,-2],[-16,-12],[-13,-13],[-5,-7],[2,-3]]),C,{sh:1,e:.6}));
    DOG.h=part(18,18,40,36,h=>{piece(h,blob([[-11,-10],[-12,4],[-2,9],[10,8],[20,5],[20,0],[9,-4],[4,-12],[-5,-14]]),C,{sh:1.5,e:.8});piece(h,blob([[7,-1],[20,0],[20,5],[10,8],[5,5]]),'#f0dcb8',{sh:0,e:0});piece(h,blob([[-10,-13],[-3,-13],[-5,0],[-11,5],[-15,0]]),'#7a4c28',{sh:1.2,e:.6});h.fillStyle='#241410';h.beginPath();h.arc(5,-4,1.7,0,TAU);h.arc(19.5,.6,2.5,0,TAU);h.fill()});Art.k=k}
  const w=q.pose==='walk'?Math.sin(q.ph)*.6:0;g.save();g.translate(q.x,q.y);g.fillStyle='rgba(18,8,10,.28)';g.beginPath();g.ellipse(0,0,24,4,0,0,TAU);g.fill();g.scale(q.dir||1,1);const wag=Math.sin((q.tm||0)*(q.glad?15:5))*.25;
  if(q.pose==='lie'){g.translate(0,13);put(g,DOG.t,-22,-26,wag+.5);put(g,DOG.b,0,0);put(g,DOG.h,22,-22,.35)}
  else if(q.pose==='sit'){g.translate(0,0);put(g,DOG.t,-15,-8,wag);put(g,DOG.m,12,-17);g.save();g.translate(6,-16);g.rotate(-.75);put(g,DOG.b,-4,22);g.restore();put(g,DOG.l,8,-17);put(g,DOG.h,17,-42,0)}
  else{put(g,DOG.m,-12,-16,-w);put(g,DOG.m,16,-16,w);put(g,DOG.t,-22,-29,wag);put(g,DOG.b,0,0);put(g,DOG.l,-16,-16,w);put(g,DOG.l,12,-16,-w);put(g,DOG.h,24,-36+Math.abs(w)*1.5,0)}
  g.restore()}
