'use strict';
/* The eight places where a guardian waits: one before the last rest of every chapter. arena(c, en) gives the room; en 'D' when she climbs in from below. */
const P=require('../phys.js');require('../boss.js');const G=require('../gen.js');
function base(w,h,fl,en,f){const c=new Uint8Array(w*h),e=[],o={g(a,b,y,k){for(let x=a;x<=b;x++)for(let j=y;j<h;j++)c[j*w+x]=j===y&&k?k:1},s(a,b,y,n){for(let x=a;x<=b;x++)for(let j=y;j<y+n;j++)c[j*w+x]=1},plank(a,b,y){for(let x=a;x<=b;x++)c[y*w+x]=3},thorn(a,b,y){for(let x=a;x<=b;x++)c[y*w+x]=4},drum(x){e.push({k:'s',d:0,x:x*8-4,y:fl*8-6,w:16,h:6})},add(q){e.push(q)},roof(n,s){const r=G.noise(G.rng(s));for(let x=0;x<w;x++){const t=Math.round(n*(.3+Math.pow(Math.abs(x/(w-1)*2-1),3)*1.5)+r(x,2,5)*2);for(let y=0;y<t;y++)c[y*w+x]=1}}};
  f(o);let sx=40,sy=0;let top=0;while(c[top*w+5]!==1&&c[top*w+5]!==2||top<12)top++;if(en==='D'){for(let j=top;j<h;j++)for(let x=4;x<7;x++)c[j*w+x]=j===top?3:0;sx=40}sy=top*8-11;let rt=12;while(c[rt*w+w-1]!==1&&c[rt*w+w-1]!==2)rt++;
  return{w,h,cells:c,e,x:[{s:'R',a:rt-5,b:rt+1}],sx,sy,sf:1,en}}
const F=20,Y=F*8;
const A=[
 en=>({...base(50,24,F,en,o=>{o.g(0,49,F);o.plank(10,15,14);o.plank(34,39,14);o.plank(22,27,13);o.drum(19);o.drum(31)}),boss:{k:'tumbler',x0:0,x1:400,y:Y}}),
 en=>({...base(50,24,F,en,o=>{o.g(0,49,F);o.plank(4,9,14);o.plank(40,45,14);o.plank(11,14,17);o.plank(35,38,17)}),boss:{k:'bell',x0:0,x1:400,y:Y,px:200,py:-2,L:112,hb:[[50,86],[338,86]]}}),
 en=>({...base(50,25,16,en,o=>{o.g(0,49,23);o.thorn(0,49,22);o.g(0,9,16);o.g(17,21,18);o.g(28,32,18);o.g(40,49,16);o.add({k:'r',x:13*8+1,y:-16,w:6,h:112});o.add({k:'r',x:36*8+1,y:-16,w:6,h:112})}),boss:{k:'vulture',x0:2,x1:398,y:176,ya:72,yb:118}}),
 en=>({...base(50,24,F,en,o=>{o.g(0,7,F);o.g(8,41,F,2);o.g(42,49,F);o.plank(8,14,15);o.plank(22,27,14);o.plank(35,41,15);o.roof(3,4)}),boss:{k:'worm',x0:0,x1:400,y:Y}}),
 en=>({...base(50,24,F,en,o=>{o.g(0,49,F);o.plank(13,17,14);o.plank(32,36,14);o.add({k:'u',x:13*8+8,y:Y-72,w:24,h:72,v:150,P:190,on:80,ph:0});o.add({k:'u',x:32*8+8,y:Y-72,w:24,h:72,v:150,P:190,on:80,ph:95});o.roof(4,5)}),boss:{k:'toad',x0:0,x1:400,y:Y,seat:[72,200,328]}}),
 en=>({...base(50,24,F,en,o=>{o.g(0,49,F);o.plank(7,12,15);o.plank(37,42,15);o.plank(22,27,14);o.add({k:'d',x:112,y:64,w:32,h:40});o.add({k:'d',x:256,y:64,w:32,h:40})}),boss:{k:'helmsman',x0:0,x1:400,y:Y,spot:[[72,84],[160,132],[200,76],[240,132],[328,84]]}}),
 en=>({...base(50,24,F,en,o=>{o.g(0,49,F);o.plank(7,12,15);o.plank(20,29,14);o.plank(37,42,15)}),boss:{k:'ayaz',x0:0,x1:400,y:Y,spot:[[76,84],[130,112],[200,76],[270,112],[324,84],[200,136]]}}),
 en=>({...base(50,24,F,en,o=>{o.g(0,49,F);o.plank(7,13,15);o.plank(36,42,15);o.plank(22,27,14)}),dash:2,boss:{k:'cold',x0:0,x1:400,y:Y}})];
const arena=(c,en)=>{const r=A[c](en==='D'?'D':'L');r.g=null;return P.link(r)};
module.exports={arena};
