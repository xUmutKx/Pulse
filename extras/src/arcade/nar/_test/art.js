'use strict';
/* cover.jpg and promo/1..5.jpg, as png in the folder given: true frames of the game, drawn by the game. node _test/art.js /tmp/out [tr] */
const S=require('./shot.js'),out=process.argv[2]||'/tmp/nart';require('fs').mkdirSync(out,{recursive:true});const R=S.load(undefined,process.argv[3]||'en');
R(`function pic(o){const G=fresh(1);G.tree=1;G.coin=1;G.era=o.n||0;Object.assign(G.p,{f:1,gr:0,vx:1.8,vy:-2,an:8},o.p,{x:o.p.x*T,y:o.p.y*T});if(o.g)o.g(G);FXP.length=0;RINGS.length=0;for(let i=0;i<50;i++){CLK++;fxStep(G)}for(let i=1;i<SCARF.length;i++){SCARF[i].x=G.p.x-G.p.f*(5+i*2.9);SCARF[i].y=G.p.y-13+(o.sc||.9)*i+Math.sin(i*1.1)*1.6}const W=o.w||320,H_=o.h||180,a=new Buf(W,H_),b=new Buf(W,H_);if(o.fx)o.fx(G);for(let i=0;i<5;i++)fxStep2();scene(G,0,a,o.x*T,o.y*T);scene(G,1,b,o.x*T,o.y*T);const c=[hex('#fff0b0'),hex('#ff9a5c')];if(o.cut!==undefined){slant(a,b,o.cut,o.k||.5,c);return a}if(o.r){const q=o.n?[a,b]:[b,a];iris(q[0],q[1],G.p.x-o.x*T,G.p.y-10-o.y*T,o.r,c);return q[0]}return o.n?b:a}
function fxStep2(){for(const f of FXP){f.x+=f.vx;f.y+=f.vy}for(const r of RINGS)r.r+=r.v}`);
const P={
 1:`pic({x:139,y:1.1,cut:172,k:.45,p:{x:149.6,y:9.2,sl:8,sn:1}})`,
 2:`pic({x:53,y:5.2,p:{x:62.3,y:10.1,sl:8,sn:1},g(G){G.ents.filter(e=>e.k==='lan')[2].cool=48},fx(G){wave(64*T+8,9*T+8,FC.gold,6,2.4);puff(64*T+8,9*T+8,14,FC.gold,{v:1.8,g:0})}})`,
 3:`pic({n:1,x:142.5,y:1,p:{x:153.5,y:5,gr:1,vx:0,vy:0}})`,
 4:`pic({x:187,y:3.4,p:{x:194.2,y:9.9,vy:-2},g(G){const b=G.boss;b.on=1;b.x=199*T;b.act='drum';b.t=30;b.t0=48;G.shots.push({k:'wave',x:195.4*T,y:12*T,vx:-1.5,era:0,n:9},{k:'wave',x:203*T,y:12*T,vx:1.5,era:0,n:9})},fx(G){wave(199*T,10.4*T,FC.pale,10,4);puff(197.5*T,12*T,14,FC.dust,{a:-1.57,w:2,v:2})}})`,
 5:`pic({n:1,x:127,y:3.6,r:62,p:{x:137.2,y:8.6,vy:-1},fx(G){puff(G.p.x,G.p.y-10,20,FC.pale,{v:3,g:0})}})`};
for(const k in P)S.png(R(P[k]),out+'/'+k+'.png',4);
S.png(R(`(()=>{const b=pic({w:300,h:210,x:140.3,y:-1.2,cut:150,k:.5,p:{x:149.2,y:10.1,sl:8,sn:1}});logo(b,150,46,6);text(b,t('Two Nights','İki Gece'),150,126,hex('#fff0d8'),{a:.5,n:2,s:hex('#0c0618'),r:RIM});return b})()`),out+'/cover.png',3);
