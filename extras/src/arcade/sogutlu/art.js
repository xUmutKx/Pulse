'use strict';
/* Söğütlü: crops in four stages, item pictures, animals and creatures. All drawn from code. */
const AC_={};
const made=(k,f)=>AC_[k]||(AC_[k]=f());
const G_=R('#2f6638','#4f8f3f','#72ad48','#9fce5a','#c8e67a'),SOILD='#33201f';

function cropArt(id,st){return made('c'+id+st,()=>{const c=CROPS[id],p=P(18,26),x=9,b=23,col=ramp5(c.col),g=G_,r=rng(id.length*31+id.charCodeAt(0));
 const fr=(a,y,w=2)=>{p.ell(a,y,w,w,col[2]).set(a-1,y-1,col[4]).set(a+1,y+1,col[1])};
 const lf=(a,y,rx,ry)=>p.ball(a,y,rx,ry,[g[0],g[1],g[2],g[3]],{n:.3,s:r()*99|0});
 if(st===0){for(const q of[[6,22],[11,21],[9,23]])p.rect(q[0],q[1],2,1,'#d8c090');return p.cv()}
 if(st===1){p.vl(9,19,4,g[1]);p.ell(7,19,2.4,1.4,g[3]).ell(11,18,2.4,1.4,g[2]);p.outline(.5);return p.cv()}
 const big=st===3,f=c.form;
 if(f==='root'){for(let i=-2;i<=2;i++){const h=(big?10:6)-Math.abs(i);p.line(x,b-2,x+i*3,b-2-h,g[2+(i&1)],2)}if(big){p.ell(x,b-1,4,2.6,col[2]).hl(x-2,b-3,4,col[3]).set(x-2,b-2,col[4])}}
 else if(f==='blade'){for(let i=-3;i<=3;i++){const h=(big?13:8)-Math.abs(i)*1.4;p.line(x+i*.6,b-1,x+i*2.2,b-h,g[1+(i&1)*2])}if(big){p.ell(x-2,b-1,2,2,col[2]).ell(x+3,b-1,2,2,col[1]).set(x-3,b-2,col[4])}}
 else if(f==='head'){const s=big?1:.65;lf(x-4*s,b-3,4*s,3*s);lf(x+4*s,b-3,4*s,3*s);lf(x,b-6*s,5*s,5*s);if(big){p.ball(x,b-5,4.6,4.2,col,{dit:.2});p.line(x-4,b-3,x-1,b-7,col[1])}}
 else if(f==='flower'){const h=big?13:8;for(const q of big?[[-4,.8],[0,1],[4,.7]]:[[0,1]]){const yy=b-h*q[1];p.line(x+q[0]*.5,b,x+q[0],yy,g[1]);p.ell(x+q[0]*.5+2,b-3,2,1,g[2]);if(big){for(const d of[[0,-2],[-2,0],[2,0],[0,1]])p.ell(x+q[0]+d[0],yy+d[1],1.4,1.4,col[d[1]<0?3:2]);p.set(x+q[0],yy,'#f7d85e')}else p.ell(x+q[0],yy,1.5,2,g[3])}}
 else if(f==='trellis'){p.vl(4,b-(big?18:12),big?18:12,'#8a5a34').vl(13,b-(big?18:12),big?18:12,'#6a4030').hl(4,b-9,10,'#ad7b4a');const n=big?14:8;for(let i=0;i<n;i++){const y=b-2-i*(big?1.2:1.2);lf(x+Math.sin(i*1.7)*4,y,2.6,2)}if(big)for(const q of[[5,11],[12,14],[8,7],[11,19],[6,17]])fr(q[0],q[1],1.6)}
 else if(f==='bushlow'){lf(x-4,b-3,4,3);lf(x+4,b-3,4,3);lf(x,b-5,5,3.6);if(big)for(const q of[[4,21],[9,23],[14,20],[8,17]])fr(q[0],q[1],1.7)}
 else if(f==='bush'){const s=big?1:.7;p.vl(x,b-7,7,g[0]);lf(x-4*s,b-7*s,4*s,4*s);lf(x+4*s,b-6*s,4*s,4*s);lf(x,b-11*s,5*s,4.6*s);if(big)for(const q of[[5,17],[12,18],[9,12],[13,13],[6,11]]){if(id==='patlican'||id.includes('biber')||id==='bamya'){p.rect(q[0],q[1],2,4,col[2]).vl(q[0],q[1],3,col[3]).set(q[0],q[1]-1,g[3])}else fr(q[0],q[1],1.5)}}
 else if(f==='stake'){p.vl(x,b-(big?20:13),big?20:13,'#8a5a34');for(let i=0;i<(big?5:3);i++){const y=b-4-i*3.6;lf(x-3,y,3.2,2.2);lf(x+3,y-1,3.2,2.2)}if(big)for(const q of[[5,17],[12,15],[7,10],[12,8],[10,20]])fr(q[0],q[1],2)}
 else if(f==='vine'){lf(x-5,b-3,4,3);lf(x+5,b-4,4,3);lf(x,b-6,4,3.4);p.line(3,b-1,15,b-2,g[1]);if(big){const wide=id==='karpuz'||id==='balkabagi'||id==='kavun';if(wide){p.ball(x,b-3,6,4.6,col,{dit:.15});if(id==='karpuz')for(let i=-4;i<5;i+=3)p.vl(x+i,b-6,7,col[0]);if(id==='balkabagi')for(const i of[-3,0,3])p.vl(x+i,b-6,7,col[1]);p.rect(x-1,b-9,2,2,'#6a4a2a')}else{p.ell(x-3,b-2,4.6,1.8,col[2]).hl(x-6,b-3,6,col[4]);p.ell(x+4,b-4,3.6,1.6,col[1])}}}
 else if(f==='corn'){const h=big?21:13;p.vl(x,b-h,h,g[1]).vl(x+1,b-h,h,g[2]);for(let i=0;i<4;i++){const y=b-4-i*h/5,d=i&1?1:-1;p.line(x,y,x+d*6,y-3,g[2+(i&1)],2)}if(big){p.ell(x-3,b-11,1.8,4,col[2]).vl(x-4,b-14,6,col[3]);p.ell(x+4,b-14,1.6,3.4,col[1]);p.vl(x,b-h-3,3,'#e8d080')}}
 else if(f==='grain'){for(let i=-4;i<=4;i+=2){const h=(big?15:9)+(i&2?2:0);p.line(x+i*.5,b,x+i,b-h,big?'#c8a040':g[2]);if(big){p.ell(x+i,b-h-1,1.2,3,col[2]).set(x+i-1,b-h-2,col[4])}}}
 else if(f==='stalkhead'){const h=big?14:9;p.vl(x,b-h,h,g[1]).vl(x+1,b-h,h,g[2]);lf(x-5,b-5,4,2.4);lf(x+5,b-7,4,2.4);if(big){if(id==='bruksel')for(let i=0;i<5;i++)fr(x+(i&1?2:-1),b-4-i*2.4,1.5);else p.ball(x+.5,b-h-2,4.2,4.6,col,{ln:.6})}else lf(x,b-h,3,3)}
 else if(f==='sun'){const h=big?18:11;p.vl(x,b-h,h,g[1]).vl(x+1,b-h,h,g[2]);lf(x-4,b-6,3.4,2);lf(x+4,b-9,3.4,2);if(big){for(let i=0;i<10;i++){const a=i*.628;p.ell(x+.5+Math.cos(a)*4.6,b-h-1+Math.sin(a)*4.6,1.6,1.6,col[2+(i&1)])}p.ell(x+.5,b-h-1,3,3,'#5a3420').set(x,b-h-2,'#8a5a34')}else lf(x,b-h,3,3)}
 if(id==='pamuk'&&big)for(const q of[[5,15],[12,17],[9,9]])p.ell(q[0],q[1],2.4,2,'#ffffff').set(q[0]+1,q[1]+1,'#c8d4e8');
 p.outline(.55);return p.cv()})}

/* 16 x 16 item pictures */
const ICON_={
 root:(p,a,b)=>{p.ell(8,10,4.5,4,a[2]).set(8,14,a[1]).hl(5,8,4,a[3]).set(6,9,a[4]);for(const i of[-3,0,3])p.line(8,7,8+i,2,G_[2],2)},
 leek:(p,a)=>{p.line(5,13,10,4,a[3],3);p.ell(5,13,2.4,2,a[2]);p.line(10,5,13,1,G_[1],2).line(9,4,9,1,G_[2],2).line(11,6,14,5,G_[2],2)},
 leafy:(p,a)=>{p.ball(8,9,6,5.5,a,{n:.35,s:3});p.line(8,14,8,6,a[4]).line(8,10,5,7,a[4]).line(8,11,11,8,a[4])},
 bulb:(p,a)=>{p.ell(8,10,5,4,a[2]).ell(7,9,2,2,a[4]).vl(8,3,4,a[1]).hl(6,14,4,'#c0a880').vl(9,7,6,a[1])},
 potato:(p,a)=>{p.ball(8,9,6,4.5,a,{n:.2,s:4});p.set(6,8,a[0]).set(10,10,a[0]).set(8,11,a[0])},
 flower:(p,a)=>{p.vl(8,7,8,G_[1]).line(8,11,11,9,G_[2],2);for(const q of[[5,5],[11,5],[8,3],[8,7]])p.ell(q[0],q[1],2.4,2.4,a[2+(q[1]<6?1:0)]);p.ell(8,5,1.4,1.4,'#f7d85e')},
 daisy:(p,a)=>{for(let i=0;i<8;i++){const q=i*.785;p.ell(8+Math.cos(q)*4,8+Math.sin(q)*4,2,2,a[3])}p.ell(8,8,2.4,2.4,'#f7c83a')},
 drop:(p,a)=>{p.line(5,14,9,3,G_[1]).line(9,3,11,4,G_[1]);p.ell(11,7,2.4,3,a[2]).set(10,6,a[4])},
 pod:(p,a)=>{p.line(3,12,12,4,a[2],4);for(const i of[0,3,6])p.ell(5+i,11-i*.9,1.5,1.5,a[4]);p.line(12,4,14,2,G_[1])},
 straw:(p,a)=>{p.poly([[3,6],[13,6],[8,15]],a[2]).ell(8,6,5,2.4,a[2]).hl(5,7,3,a[4]);for(const q of[[6,9],[10,8],[8,11]])p.set(q[0],q[1],'#f7d85e');p.ell(8,4,3.4,1.4,G_[2]).vl(8,2,2,G_[1])},
 artichoke:(p,a)=>{p.ball(8,9,5,5.5,a,{ln:.8});p.vl(8,13,3,G_[0])},
 grain:(p,a)=>{for(const i of[-3,0,3]){p.line(8,15,8+i,7,'#c8a040');p.ell(8+i,5,1.4,3.4,a[2]).set(7+i,4,a[4])}},
 round:(p,a)=>{p.ball(8,9,5.6,5.2,a,{});p.hl(6,4,5,G_[2]).vl(8,2,3,G_[1]).set(6,7,a[4])},
 pepper:(p,a)=>{p.line(5,5,7,10,a[2],4).line(7,10,11,13,a[2],2).set(5,6,a[4]);p.line(6,4,8,2,G_[1],2)},
 aubergine:(p,a)=>{p.ball(9,10,4.4,5,a,{});p.ball(7,7,3,3,a,{});p.ell(7,4,3,1.6,G_[2]).vl(7,1,3,G_[1])},
 long:(p,a)=>{p.line(3,12,11,4,a[2],4);p.line(4,11,10,5,a[4]).line(11,4,13,2,'#6a5a30',2)},
 corn:(p,a)=>{p.ell(8,7,3.6,6,a[2]);for(let y=3;y<13;y+=2)for(let x=6;x<11;x+=2)p.set(x,y,a[3]);p.line(8,15,3,7,G_[2],2).line(8,15,13,7,G_[1],2)},
 watermelon:(p,a)=>{p.ball(8,9,6.4,5.6,a,{});for(const x of[5,8,11])p.vl(x,5,9,a[0])},
 melon:(p,a)=>{p.ball(8,9,6,5.4,a,{ln:.7});p.vl(8,2,3,G_[1])},
 sun:(p,a)=>{for(let i=0;i<10;i++){const q=i*.628;p.ell(8+Math.cos(q)*5,8+Math.sin(q)*5,1.6,1.6,a[2])}p.ell(8,8,3.4,3.4,'#5a3420').set(7,7,'#8a5a34')},
 okra:(p,a)=>{p.poly([[5,4],[10,3],[9,14]],a[2]).vl(8,4,8,a[4]);p.hl(5,3,5,G_[0]).vl(7,1,2,G_[1])},
 cotton:(p,a)=>{p.line(8,15,8,10,'#6a4a34');for(const q of[[5,8],[11,8],[8,5],[8,9]])p.ell(q[0],q[1],2.8,2.8,a[3]);p.set(6,7,a[4])},
 pumpkin:(p,a)=>{p.ball(8,10,6.4,4.8,a,{});for(const x of[5,8,11])p.vl(x,7,7,a[1]);p.rect(7,3,2,3,'#6a4a2a')},
 bunch:(p,a)=>{for(const q of[[6,6],[10,6],[8,8],[5,9],[11,9],[7,11],[9,11],[8,13]])p.ell(q[0],q[1],1.8,1.8,a[2]),p.set(q[0]-1,q[1]-1,a[4]);p.line(8,5,10,1,'#6a4a2a')},
 cabbage:(p,a)=>{p.ball(8,9,6,5.6,a,{});p.line(8,14,5,6,a[1]).line(8,14,11,6,a[1]).line(8,14,8,4,a[4])},
 cauli:(p,a)=>{p.ell(4,11,3,3,G_[1]).ell(12,11,3,3,G_[2]);p.ball(8,8,5,4.4,a,{n:.3,s:2,ln:.7})},
 grainbag:(p,a)=>{p.ell(8,11,5.4,4,'#c8a878');for(let i=0;i<12;i++)p.rect(4+h2(i,1)*7,6+h2(i,2)*4,2,2,a[2+(i%3>0?1:0)])},
 saffron:(p,a)=>{for(const i of[-4,0,4]){p.ell(8+i*.7,7,2,4,a[2])}p.line(8,7,6,2,'#e0502a').line(8,7,10,2,'#e0502a').line(8,7,8,1,'#f08030');p.vl(8,11,4,G_[1])},
 leaf:(p,a)=>{p.poly([[3,13],[4,6],[13,3],[11,10]],a[2]).line(3,14,12,4,a[4])},
 mush:(p,a)=>{p.rect(6,8,4,7,'#efe2c4').vl(9,8,7,'#cdb894');p.ell(8,7,6,3.6,a[2]).hl(4,5,5,a[4]).hl(3,9,10,a[1])},
 herb:(p,a)=>{for(const i of[-4,0,4]){p.line(8,15,8+i,4,G_[1]);for(let k=0;k<3;k++)p.ell(8+i*(1-k*.25)+(k&1?1.5:-1.5),5+k*3,1.5,1,a[2+(k&1)])}},
 berries:(p,a)=>{p.line(8,2,5,8,'#6a4a2a').line(8,2,11,9,'#6a4a2a').ell(10,3,3,1.6,G_[2]);for(const q of[[5,9],[11,10],[8,12],[6,13]])p.ell(q[0],q[1],2,2,a[2]),p.set(q[0]-1,q[1]-1,a[4])},
 nut:(p,a)=>{p.ball(8,9,5,4.6,a,{});p.ell(8,5,3.6,1.6,'#d8b878').set(8,3,'#8a6a44')},
 olive:(p,a)=>{p.ell(6,10,2.8,4,a[2]).ell(11,9,2.6,3.6,a[1]).set(5,8,a[4]);p.line(6,6,9,2,'#6a4a2a').line(11,5,9,2,'#6a4a2a').ell(12,3,2.6,1.2,'#8aa87a')},
 cherry:(p,a)=>{p.ell(5,11,3,3,a[2]).ell(11,12,3,3,a[1]).set(4,10,a[4]);p.line(5,8,9,2,'#4a6a2a').line(11,9,9,2,'#4a6a2a').ell(11,3,2.6,1.4,G_[3])},
 shell:(p,a)=>{p.ball(8,10,6,4.4,a,{});for(const x of[4,7,10])p.line(8,6,x,13,a[1])},
 wood:(p,a)=>{p.line(3,11,11,5,a[2],5);p.line(4,11,12,5,a[1]);p.ell(12.5,6.5,2.6,3,a[4]).set(12,6,a[2])},
 stone:(p,a)=>{p.ball(8,10,6,4.6,a,{n:.25,s:8});p.line(6,8,9,11,a[1])},
 fibre:(p,a)=>{for(let i=-3;i<=3;i++)p.line(8,14,8+i*2,3+Math.abs(i),a[2+(i&1)]);p.hl(5,11,7,'#a87040')},
 drop1:(p,a)=>{p.ell(8,10,4.4,4.4,a[2]).poly([[4.4,9],[8,2],[11.6,9]],a[2]).ell(6.5,9,1.4,2,a[4])},
 hay:(p,a)=>{p.rect(3,6,11,8,a[2]);for(let i=0;i<20;i++)p.hl(2+h2(i,4)*10,5+h2(i,5)*9,3,a[1+(i%3)*1]);p.vl(6,5,10,'#8a4a2a').vl(11,5,10,'#8a4a2a')},
 ore:(p,a)=>{p.ball(8,10,6,4.8,R('#3c3642','#5c5560','#807982','#a59f9f','#cbc6bd'),{n:.3,s:5});for(const q of[[5,8],[10,9],[7,12],[9,6]])p.rect(q[0],q[1],2,2,a[2]),p.set(q[0],q[1],a[4])},
 bar:(p,a)=>{p.poly([[2,12],[5,6],[14,6],[11,12]],a[3]);p.poly([[2,12],[11,12],[11,14],[2,14]],a[1]).poly([[11,12],[14,6],[14,8],[11,14]],a[0]).hl(6,7,6,a[4])},
 gem:(p,a)=>{p.poly([[3,6],[6,3],[10,3],[13,6],[8,14]],a[2]).poly([[6,6],[10,6],[8,13]],a[3]).hl(6,4,4,a[4]).line(3,6,13,6,a[1])},
 egg:(p,a)=>{p.ball(8,9,4.4,5.4,a,{})},
 feather:(p,a)=>{p.ell(9,6,3,5,a[3]).line(4,15,11,3,a[1]).line(7,9,11,9,a[2])},
 milk:(p,a)=>{p.rect(5,6,7,9,a[3]).rect(6,3,5,3,a[2]).rect(6,2,5,2,'#c8483e').vl(5,6,9,a[4]).vl(11,6,9,a[1])},
 wool:(p,a)=>{p.ball(8,9,6,5.4,a,{n:.4,s:6})},
 jar:(p,a)=>{p.rect(4,5,9,10,a[2]).rect(5,3,7,2,'#d8c79a').hl(4,4,9,'#a8834a').vl(5,6,8,a[4]).rect(6,8,5,4,'#f4ead0').rect(7,9,3,2,a[1])},
 dried:(p,a)=>{p.ell(8,11,6,3.4,'#b08c5c');for(const q of[[5,9],[9,8],[11,10],[7,11]])p.ell(q[0],q[1],2.4,1.8,a[1]),p.set(q[0]-1,q[1]-1,a[3])},
 cheese:(p,a)=>{p.poly([[2,9],[13,4],[14,9]],a[3]).rect(2,9,13,4,a[2]).set(5,10,a[1]).set(10,11,a[1]).set(9,7,a[1])},
 butter:(p,a)=>{p.rect(3,8,11,5,a[2]).rect(3,6,11,2,a[4]).vl(13,8,5,a[1]).hl(2,13,13,'#c0c8d8')},
 bowlw:(p,a)=>{p.ell(8,10,6,4,'#b8682e').ell(8,8,6,2.4,a[3]).ell(7,7.6,2,1,a[4])},
 cloth:(p,a)=>{p.rect(3,5,10,9,a[2]).hl(3,5,10,a[4]).hl(3,8,10,a[1]).hl(3,11,10,a[1]).rect(11,5,2,9,a[1])},
 bottle:(p,a)=>{p.rect(5,7,7,8,a[2]).rect(7,3,3,4,a[1]).rect(7,1,3,2,'#c8a060').vl(6,8,6,a[4]).rect(5,10,7,3,'#f4ead0')},
 sack:(p,a)=>{p.ball(8,10,5.4,5,R('#8a6a44','#b08c5c','#d3b480','#ead3a6','#fbecca'),{});p.rect(6,3,5,3,'#d3b480').hl(6,5,5,'#8a4a34').ell(8,10,2.4,2.4,a[2])},
 tin:(p,a)=>{p.rect(4,4,9,11,a[2]).ell(8.5,4,4.4,1.6,'#c8ccd8').vl(5,5,10,a[4]).rect(4,8,9,4,'#f4ead0').ell(8,10,1.6,1.4,a[1])},
 boot:(p,a)=>{p.rect(5,2,5,9,a[2]).rect(5,10,9,4,a[2]).hl(5,14,10,a[0]).vl(6,3,8,a[3]).set(12,11,a[0])},
 paper:(p,a)=>{p.poly([[3,4],[13,3],[12,13],[4,14]],a[3]);for(let y=6;y<12;y+=2)p.hl(5,y,6,a[1])},
 fish:(p,a)=>{p.ell(7,8,5.4,3.6,a[2]).poly([[11,8],[15,4],[15,12]],a[1]).hl(4,6,6,a[1]).hl(4,10,6,a[4]).set(4,7,'#1c1226').set(5,9,a[0]).poly([[6,5],[9,2],[10,5]],a[1])},
 pan:(p,a,b)=>{p.ell(7,10,6.4,4.4,'#3d3f50').ell(7,9,5.2,3.2,a[2]).line(12,7,15,3,'#626778',2);for(const q of[[5,8],[9,10],[7,9]])p.ell(q[0],q[1],1.4,1,b[2])},
 soup:(p,a,b)=>{p.ell(8,10,6.4,4.4,'#e8e0d0').ell(8,9,5.4,2.8,a[2]).ell(6.5,8.6,1.6,.8,a[4]);p.set(9,9,b[2]).set(10,8,b[2]);p.vl(6,2,4,'#c8ccd8').vl(10,1,4,'#c8ccd8')},
 salad:(p,a,b)=>{p.ell(8,11,6.4,3.6,'#f4ead0');for(const q of[[5,8],[8,7],[11,8],[7,10],[10,10]])p.ell(q[0],q[1],2,1.8,(q[0]&1?a:b)[2])},
 pide:(p,a,b)=>{p.ell(8,9,7,3.6,a[2]).ell(8,8.6,5,2,b[2]).set(6,8,a[0]).set(10,9,a[0])},
 wrap:(p,a,b)=>{p.poly([[3,12],[9,3],[14,9],[8,14]],a[2]).line(5,11,11,5,a[4]).line(9,13,12,10,b[2],2)},
 ring:(p,a,b)=>{p.ell(8,9,6,5,a[2]).ell(8,9,2.4,2,0);for(let i=0;i<10;i++)p.set(8+Math.cos(i*.63)*4.2,9+Math.sin(i*.63)*3.4,b[4])},
 pie:(p,a,b)=>{p.ell(8,10,7,4,a[1]).ell(8,9,6,3,a[3]);p.line(4,9,12,7,b[2]).line(5,11,13,9,b[2]).line(6,7,10,12,a[1])},
 bun:(p,a,b)=>{p.ball(8,10,6,4.4,a,{});for(const q of[[6,7],[9,8],[8,6]])p.set(q[0],q[1],b[3])},
 sand:(p,a,b)=>{p.ell(8,7,6.4,3,a[3]).hl(3,9,11,b[2]).hl(3,10,11,G_[2]).ell(8,12,6.4,2.4,a[2])},
 pot:(p,a,b)=>{p.ell(8,11,6,4.4,'#8a4a34').ell(8,8,6,2.4,a[2]).set(6,8,b[3]).set(10,7,b[3]).set(9,9,G_[3]).rect(1,8,2,2,'#8a4a34').rect(13,8,2,2,'#8a4a34')},
 dolma:(p,a,b)=>{for(const q of[[5,9],[11,10],[8,6]])p.ball(q[0],q[1],3.4,3.4,a,{}),p.ell(q[0],q[1]-2,1.6,1,b[3])},
 rolls:(p,a,b)=>{p.ell(8,11,7,3.4,'#e8e0d0');for(const y of[6,9,12])p.rect(4,y,9,2,a[2]).hl(4,y,9,a[4]),p.set(12,y+1,b[2])},
 boat:(p,a,b)=>{p.ball(8,10,7,3.6,a,{});p.ell(8,9,4.6,1.8,b[2]).set(6,8,b[4]).set(10,9,G_[3])},
 fritter:(p,a,b)=>{for(const q of[[5,10],[11,9],[8,12]])p.ball(q[0],q[1],3.4,2.6,a,{ln:.7}),p.set(q[0],q[1],b[2])},
 plate:(p,a,b)=>{p.ell(8,10,7,4.4,'#e8e0d0').ell(8,9.6,5,2.8,a[2]).ell(6,9,1.6,1,b[2]).ell(10,10,1.6,1,b[3])},
 balls:(p,a,b)=>{p.ell(8,12,7,2.8,'#e8e0d0');for(const q of[[5,10],[8,11],[11,10],[6.5,7],[9.5,7],[8,4.5]])p.ball(q[0],q[1],2,2,a,{});p.set(3,11,b[2])},
 glass:(p,a,b)=>{p.poly([[4,3],[12,3],[11,15],[5,15]],'#d8eaf4').poly([[5,6],[11,6],[10,14],[6,14]],a[2]).vl(6,7,6,a[4]).hl(4,3,8,'#ffffff')},
 bowl:(p,a,b)=>{p.ell(8,11,6,4,'#8a5a9a').ell(8,8.6,6,2.6,a[3]).ell(8,8,3,1.2,b[2])},
 cubes:(p,a,b)=>{for(const q of[[2,8],[9,7],[5,3],[7,11]])p.rect(q[0],q[1],5,4,a[2]).hl(q[0],q[1],5,b[4]).vl(q[0]+4,q[1],4,a[1])},
 baklava:(p,a,b)=>{p.poly([[2,10],[8,5],[14,9],[8,14]],a[2]).line(5,8,11,12,a[0]).line(11,7,5,12,a[0]);for(const q of[[8,7],[5,10],[11,10],[8,12]])p.set(q[0],q[1],b[2])},
 cake:(p,a,b)=>{p.rect(3,8,11,6,a[2]).poly([[3,8],[7,5],[14,8]],b[3]).hl(3,11,11,a[0]).ell(8,5,1.4,1.4,'#c8324a')},
 rice:(p,a,b)=>{p.ell(8,11,7,3.6,'#e8e0d0').ball(8,9,5,3.6,a,{ln:.8});p.set(6,8,b[2]).set(10,9,b[2]).set(8,7,G_[2])},
 skewer:(p,a,b)=>{p.line(2,14,14,2,'#c8a060');for(const i of[0,3,6])p.ell(5+i,11-i,2,2,(i%6?b:a)[2])},
 cup:(p,a,b)=>{p.ell(8,13,6,2,'#d8ccb8').rect(5,6,7,7,b[3]).ell(8.5,6,3.4,1.4,a[2]).rect(12,8,2,3,b[2])},
 bread:(p,a,b)=>{p.ball(8,10,7,4.6,a,{});for(const x of[5,8,11])p.line(x,7,x+1,10,b[3])},
 sapling:(p,a)=>{p.rect(5,11,7,4,'#8a5a34').vl(8,5,7,'#6a4a34');p.ball(6,5,3,2.6,a,{}).ball(11,4,3,2.6,a,{})},
 seeds:(p,a)=>{p.rect(3,3,10,12,'#e8d4a8').hl(3,3,10,'#a8834a').hl(3,4,10,'#c8a870').vl(12,3,12,'#b8945a');p.ell(8,10,3,3,a[2]).set(7,9,a[4]);p.hl(6,6,5,G_[1])},
 obj:(p)=>{},
 gubre:(p,a)=>ICON_.sack(p,a),bomb:(p,a)=>{p.ball(8,10,5,5,a,{});p.line(9,5,12,2,'#c8a060').set(13,1,'#ffd860')},
 rope:(p,a)=>{for(const r of[6,3.6])for(let i=0;i<30;i++){const q=i*.21;p.rect(8+Math.cos(q)*r,9+Math.sin(q)*r*.75,2,2,a[2+(i&1)])}},
 worm:(p,a)=>{for(let i=0;i<10;i++)p.ell(3+i,9+Math.sin(i*.9)*3,1.6,1.6,a[2+(i&1)])},
 ringi:(p,a)=>{p.ell(8,10,5,4.6,a[2]).ell(8,10,3,2.6,0).ell(8,4.5,2,2,'#e03a4e').set(7,4,'#ffc0c8')},
 heart:(p,a)=>{p.ell(5,6,3.4,3.2,a[2]).ell(11,6,3.4,3.2,a[2]).poly([[1.8,7],[14.2,7],[8,14.5]],a[2]).set(4,5,a[4]).set(5,4,a[4])},
 coin:(p,a)=>{p.ell(8,8,6,6,a[2]).ell(8,8,4,4,a[3]).vl(8,5,7,a[1]).set(6,5,a[4])},
 tool:(p)=>{}
};
function icon(id){return made('i'+id,()=>{const it=item(id),p=P(16,16),[s,c1,c2]=it.i;
 if(it.q){const cv=mkc(16,16),x=cv.getContext('2d');x.drawImage(icon(base(id)),0,0);const u=P(7,7);u.map('...x.../.xxxxx./..xxx../..x.x..',0,1,{x:STARC[it.q]});u.outline(.85);x.drawImage(u.cv(),0,9);return cv}
 if(s==='obj'){const o=obj(c1==='fence'||c1==='stonefence'?c1:c1.startsWith('p_')?'pebbles':c1,0,c1==='fence'||c1==='stonefence'?10:(c2|0));const cv=mkc(16,16),x=cv.getContext('2d');x.imageSmoothingEnabled=false;
  if(c1.startsWith('p_')){const q=P(16,16),rp=c1==='p_tas'?R('#5a5058','#979088','#cfc7b4'):R('#4e342c','#96643c','#cf9f63');for(let i=0;i<4;i++){const u=i&1?9:2,v=i&2?9:2;q.rect(u,v,6,5,rp[1]).hl(u,v,6,rp[2]).hl(u,v+4,6,rp[0])}return q.cv()}
  const k=Math.min(1,16/Math.max(o.w,o.h));x.drawImage(o.cv,(16-o.w*k)/2,16-o.h*k,o.w*k,o.h*k);return cv}
 (ICON_[s]||ICON_.stone)(p,ramp5(c1),ramp5(c2||c1));p.outline(.6);return p.cv()})}
function glyph(s,col){return made('g'+s+col,()=>{const p=P(16,16);(ICON_[s])(p,ramp5(col));p.outline(.6);return p.cv()})}
function iconURL(id){return made('u'+id,()=>(Pics.set('u-'+id,icon(id)),Pics.of('u-'+id)))}

/* farm animals, side view looking right; f = 0..1 step */
function animArt(k,f,sheared){return made('a'+k+f+(sheared?1:0),()=>{const big=k==='inek'||k==='keci'||k==='koyun',p=P(big?30:18,big?24:18),leg=(x,y,h,c)=>p.rect(x,y,2,h,c);
 if(!big){const c=ramp5(k==='tavuk'?'#f4ead8':k==='ordek'?'#c89a5a':'#ffffff'),h=k==='ordek'?ramp5('#2f6a4a'):c,bk=k==='tavuk'?'#e8a030':'#f0862e';
  leg(6+f,13,3,bk);leg(10-f,13,3,bk);p.ball(8,11,5.6,4,c,{});p.poly([[2,7],[5,9],[3,11]],c[1]);const ny=k==='kaz'?3:6;p.line(11,11,12,ny+1,h[3],3);p.ball(12.5,ny,2.8,2.6,h,{});p.rect(14.5,ny,3,2,bk);p.set(13,ny-1,'#1c1226');if(k==='tavuk')p.rect(11,ny-4,3,2,'#d8323a').set(14,ny+2,'#d8323a');p.line(6,11,10,12,c[1])}
 else{const c=ramp5(k==='inek'?'#f4f0ea':k==='keci'?'#b89a78':sheared?'#e0c8b0':'#f8f4ea'),d=k==='koyun'?'#4a3a3a':c[1];
  for(const[x,s]of[[7,f],[10,-f],[18,-f],[21,f]])leg(x+s,16,6,x===10||x===18?c[0]:d),p.rect(x+s,21,2,1,'#3a2a2a');
  if(k==='koyun'&&!sheared)p.ball(15,12,10,7,c,{n:.35,s:4});else p.ball(15,13,10,5.6,c,{});
  if(k==='inek')for(const q of[[10,11,3,3],[18,15,4,2.4],[20,10,2,2]])p.ell(q[0],q[1],q[2],q[3],'#4a3830');
  p.line(5,11,3,17,d,1);const hc=k==='koyun'?ramp5('#5a4844'):c;p.ball(25,9,4.4,4.2,hc,{});p.rect(26,10,4,3,k==='inek'?'#eaa0a0':hc[2]);p.set(26,8,'#1c1226');p.rect(21,6,3,2,hc[1]);if(k!=='koyun')p.line(23,5,22,2,'#e8dcc0',2).line(27,5,28,2,'#e8dcc0',2);if(k==='keci')p.vl(27,13,4,c[4])}
 p.outline(.6);return p.cv()})}

/* mine creatures: 0 mud, 1 beetle, 2 bat, 3 glow cap, 4 ember, 5 the sleeper under the hill */
function monArt(k,f){return made('m'+k+f,()=>{const boss=k===5,p=P(boss?48:20,boss?44:20),eye=(x,y)=>p.rect(x,y,2,2,'#fff6cc').set(x+1,y+1,'#1c1226');
 if(k===0){p.ball(10,13-f,7+f,5+f*.6,R('#3a2a24','#5a3f30','#7a5a40','#9a7a54','#c0a070'),{n:.12,s:3});eye(6,11-f);eye(12,11-f)}
 else if(k===1){const c=R('#1c2c34','#2c4a52','#4a6a6a','#6a9a90','#a8d0c0');for(const x of[4,9,14])p.line(x,14,x-2+f*3,18,'#1c1226');p.ball(9,11,7,5.4,c,{});p.vl(9,6,10,c[0]);p.ball(15,12,3.4,3,c,{});eye(16,10);p.line(17,9,19,6,c[1])}
 else if(k===2){const c=R('#2a1c38','#43305a','#5a4a6a','#7a6a90','#a898c0');const u=f?3:9;p.poly([[10,9],[0,u],[3,11],[6,10],[8,13]],c[2]).poly([[10,9],[19,u],[17,11],[14,10],[12,13]],c[1]);p.ball(10,10,3.8,4.4,c,{});p.poly([[7,7],[7,3],[10,6]],c[2]).poly([[13,7],[13,3],[10,6]],c[2]);eye(8,8);eye(11,8)}
 else if(k===3){p.rect(7,11,6,7,'#e8f0d8').vl(12,11,7,'#b8c8a8');p.ball(10,9-f,8,5,R('#1f5a58','#2f8a78','#4ac0a0','#8ae8c0','#d8fff0'),{});for(const q of[[6,7],[13,8],[10,5]])p.set(q[0],q[1]-f,'#ffffff');eye(7,13);eye(11,13)}
 else if(k===4){const c=R('#5a1a1a','#a8321a','#f06a2a','#ffa83a','#ffe890');p.ball(10,13,6,5.4,c,{n:.3,s:f+1});p.poly([[5,11],[7,2+f*2],[10,8],[13,1+f*3],[15,11]],c[2]).poly([[8,11],[10,5],[13,11]],c[4]);eye(6,12);eye(12,12)}
 else{const c=R('#2a2630','#4a4450','#6d6672','#928a94','#bab4bc');p.rect(8,34,10,9,c[1]).rect(30,34,10,9,c[1]);p.ball(24,24-f,16,14,c,{n:.2,s:9});p.ball(7,26-f*2,6,8,c,{n:.2,s:2});p.ball(41,26+f*2-2,6,8,c,{n:.2,s:5});p.ball(24,11-f,8,7,c,{n:.15,s:4});p.rect(19,10-f,3,2,'#6ae0ff').rect(27,10-f,3,2,'#6ae0ff');p.poly([[20,22],[24,17],[28,22],[24,31]],'#4a9ae0').poly([[22,22],[24,19],[26,22]],'#c0f0ff');for(let i=0;i<14;i++)p.rect(10+h2(i,7)*28,14+h2(i,8)*22,2,1,'#5a8a4a')}
 p.outline(.65);return p.cv()})}
