'use strict';
/* Trees, houses and things of the village, all drawn here */
const SH=mk(24,18,48,88);
const OBC={};
const OB={};
function under(p,cx,cy,rx,ry){for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let x=Math.floor(cx-rx);x<=cx+rx;x++){const a=(x-cx)/rx,b=(y-cy)/ry;if(a*a+b*b<=1&&x>=0&&y>=0&&x<p.w&&y<p.h&&!p.d[y*p.w+x])p.d[y*p.w+x]=SH}return p}
// sprite record: cv, anchor (ax,ay) = the point that stands on the ground
function obj(name,sea=0,v=0){const k=name+'|'+sea+'|'+v;let o=OBC[k];if(o)return o;const f=OB[name];if(!f){console.log('NOOBJ '+name);return obj('rock',sea,0)}o=f(sea,v);o.cv=o.p.cv();o.w=o.p.w;o.h=o.p.h;if(o.ax===undefined)o.ax=o.w>>1;if(o.ay===undefined)o.ay=o.h-2;if(!o.keep)o.p=null;return OBC[k]=o}
const WOOD=R('#40282a','#623d30','#87583a','#ad7b4a','#cfa263'),IRON=R('#23222f','#3d3f50','#626778','#929aa8','#ccd3da'),STONE=R('#3c3642','#5c5560','#807982','#a59f9f','#cbc6bd');
const GLASS=R('#27405e','#3f6a8c','#6a9ab5','#a4cfd8','#e2f6f2');
/* ---------- trees ---------- */
function leaf(p,cx,cy,rx,ry,rp,s,o={}){p.ball(cx,cy,rx,ry,rp,{n:.34,dit:.16,s,lo:o.lo||0,hi:o.hi||1});const n=rx*ry*.5|0,r=rng(s*7+3);for(let i=0;i<n;i++){const a=r()*6.283,q=Math.sqrt(r())*.96,x=cx+Math.cos(a)*q*rx,y=cy+Math.sin(a)*q*ry,l=(-Math.cos(a)*q*.5-Math.sin(a)*q*.7+.75)/1.7;const k=clamp(Math.floor((l+(r()-.35)*.35)*5*(o.hi||1)),0,4);if(p.get(x,y)){p.set(x,y,rp[k]);if(p.get(x+1,y))p.set(x+1,y,rp[k]);if(k<4&&p.get(x,y+1))p.set(x+(i&1),y+1,rp[Math.max(0,k-1)])}}}
function trunk(p,x,y,w,h,rp,lean=0){for(let j=0;j<h;j++){const f=j/h,ww=w+(f>.8?(f-.8)*w*2.4:0)+(f<.15?1:0),cx=x+lean*(1-f);for(let i=Math.round(cx-ww/2);i<Math.round(cx+ww/2);i++){const u=(i-cx)/ww+.5;let k=u<.22?2:u<.5?3:u<.78?2:1;if(h2(i,(y+j)>>2,3)>.72)k=Math.max(0,k-1);if(f<.22)k=Math.max(0,k-1);p.set(i,y+j,rp[k])}}}
const BARK=R('#33222e','#543a38','#785544','#9d7756','#c39e74'),BARKW=R('#4a4450','#777078','#a8a19f','#d3ccc0','#f2ecdc');
const blossom=R('#a85a86','#d584a4','#eeb0c4','#fbd3da','#fff4f2');
function bare(p,x,y,h,w,rp,s,n=5){const r=rng(s);trunk(p,x,y+h*.45,w,h*.55,rp);const br=(x0,y0,a,l,d)=>{const x1=x0+Math.cos(a)*l,y1=y0+Math.sin(a)*l;p.line(x0,y0,x1,y1,rp[d>2?2:d>1?1:1],d>2?3:d>1?2:1);if(d>0)for(let i=0;i<(d>2?3:2);i++)br(lerp(x0,x1,.55+r()*.45),lerp(y0,y1,.55+r()*.45),a+(r()-.5)*1.7,l*(.5+r()*.25),d-1)};
 br(x,y+h*.52,-1.57,h*.2,3);br(x,y+h*.5,-2.25,h*.24,2);br(x,y+h*.5,-.9,h*.24,2)}
OB.mese=(sea,v)=>{const W=60,H=70,p=P(W,H),cx=30,rp=v===2&&sea===2?R('#5a2230','#8a2f30','#b8452f','#dc7038','#f0a659'):v===1&&sea<2?ramp5(sea?'#4c8c4a':'#6aa84c'):PAL[sea].tree;
 if(sea===3){bare(p,cx,6,60,7,BARK,11+v);p.outline(.5).snow(1,v)}
 else{trunk(p,cx,40,8,26,BARK);p.line(cx-2,46,cx-10,36,BARK[1],3).line(cx+2,45,cx+11,35,BARK[1],3);
  const c=[[18,32,13,10,.62],[42,32,13,10,.6],[30,35,13,8,.55],[13,24,11,10,.82],[47,23,11,10,.76],[30,24,16,13,.9],[20,14,12,10,1],[39,13,12,10,.95],[29,9,11,7.5,1.05]];
  c.forEach((q,i)=>{const s=v*31+i*5+7;p.ball(q[0]+(i%2?-1:1),q[1]+2.4,q[2],q[3],[rp[0],rp[0],rp[0],rp[1]],{n:.3,s});leaf(p,q[0]+(h2(i,v)-.5)*3,q[1]+(h2(i,v,2)-.5)*2,q[2],q[3],rp,s,{hi:q[4]})});p.outline(.62)}
 return{p:under(p,cx,65,19,4.5),ax:cx,ay:65,base:1,top:1}};
OB.sogut=(sea,v)=>{const W=84,H=84,p=P(W,H),cx=42,rp=sea===0?R('#3b6a3c','#5a8f40','#84b448','#b0d15c','#dcec92'):sea===1?R('#2c5c3e','#437f42','#669f48','#93bf59','#c5de85'):sea===2?R('#7a5a26','#a67c2c','#cda038','#e6c257','#f8e393'):PAL[3].tree;
 trunk(p,cx,42,12,38,BARK,3);p.line(cx-3,50,cx-14,34,BARK[1],4).line(cx+3,49,cx+15,32,BARK[1],4).line(cx,44,cx+2,26,BARK[2],4);
 if(sea===3){const r=rng(5+v);for(let i=0;i<34;i++){const a=i/33*Math.PI,x0=cx+Math.cos(Math.PI-a)*30*(.5+r()*.5),y0=26-Math.sin(a)*17*(.6+r()*.4);p.line(cx+(x0-cx)*.4,34-Math.sin(a)*8,x0,y0,BARK[1]);let x=x0,y=y0;const l=20+r()*24;for(let j=0;j<l;j++){p.set(x,y+j,BARK[j%5<3?2:1]);if(j%6===5)x+=r()>.5?1:-1}}p.outline(.4).snow(.6,2)}
 else{[[24,24,16,13,.62],[60,24,16,13,.6],[42,27,18,12,.55],[17,28,11,12,.7],[67,28,11,12,.66],[30,14,15,11,1],[54,14,15,11,.95],[42,10,15,8.5,1.05]].forEach((q,i)=>{p.ball(q[0],q[1]+2,q[2],q[3],[rp[0],rp[0],rp[1]],{n:.25,s:i+v*9});leaf(p,q[0],q[1],q[2],q[3],rp,i+v*17+2,{hi:q[4]})});
  const r=rng(77+v);for(let l=0;l<3;l++)for(let i=0;i<30;i++){const u=(i+r()*.8)/30,x0=6+u*72,e=Math.abs(u-.5)*2,open=l<1?0:1;let x=x0,y=(l===0?30:l===1?26:22)-Math.cos((u-.5)*3)*8+r()*4;let len=(l===0?24:l===1?30:24)+e*12-r()*14;if(l&&Math.abs(u-.5)<.13)len*=.5;for(let j=0;j<len;j++){const f=j/len,k=clamp((l===0?1:l===1?2:3)+(j%4===0?1:0)-(f>.75?1:0)-(j%7===6?1:0),0,4);p.set(x,y+j,rp[k]);if(j%3===1)p.set(x+(j%2?1:-1),y+j,rp[Math.max(0,k-1)]);if(j%9===8)x+=u<.5?-.6:.6}}p.outline(.6)}
 return{p:under(p,cx,79,28,4.5),ax:cx,ay:79,top:1}};
OB.cam=(sea,v)=>{const W=46,H=76,p=P(W,H),cx=23,rp=sea===3?R('#20404a','#2d5a58','#3f7566','#5f9478','#8db594'):sea===2?R('#23443c','#315c44','#45784a','#6a9555','#9ab56c'):R('#1c4238','#285a40','#3a7649','#5c9452','#8db866');trunk(p,cx,60,6,13,BARK);
 for(let i=0;i<5;i++){const y0=48-i*10.5,w=19-i*3.1,h=17;for(let j=0;j<h;j++){const f=j/h,ww=w*(.18+.82*Math.pow(f,.85));for(let x=-ww;x<=ww;x++){const u=x/ww,dr=Math.abs(u)*3.2+vn((x+40)/2.6,i,v+3)*4;if(j>h-dr)continue;let k=u<-.35?3:u<.2?2:1;const q=h2(cx+x>>1,y0+j>>1,v+i);if(q>.78)k++;if(q<.25)k--;if(j<4)k--;if(j>h-dr-2)k=u<0?3:1;p.set(cx+x,y0+j,rp[clamp(k,0,4)])}}}
 p.outline(.55);if(sea===3)p.snow(1.6,v);return{p:under(p,cx,72,15,3.5),ax:cx,ay:72,top:1}};
OB.kavak=(sea,v)=>{const W=30,H=84,p=P(W,H),cx=15,rp=sea===2?R('#8a5f22','#b8862c','#dcae3c','#f0cd5e','#fbe89a'):PAL[sea].tree;trunk(p,cx,20,5,60,BARKW);
 if(sea===3){const r=rng(v+3);for(let i=0;i<26;i++){const y=66-i*2.3,s=i&1?1:-1,l=(4+r()*5)*(1-i/40);p.line(cx,y,cx+s*l*.6,y-l,BARKW[1]);p.line(cx+s*l*.6,y-l,cx+s*l*.7,y-l*1.9,BARKW[1])}p.outline(.55).snow(.5)}
 else{for(let i=0;i<9;i++){const y=60-i*6.4,w=11.5-Math.abs(i-2.4)*1.05;leaf(p,cx+(h2(i,v)-.5)*3,y,Math.max(4,w),7.5,rp,v*13+i,{hi:.72+i*.04})}p.outline(.6)}return{p:under(p,cx,80,11,3.5),ax:cx,ay:80,top:1}};
const FRT={elma:['#d8433a','#9c2430'],kiraz:['#c2203c','#7c1430'],zeytin:['#5c6a3a','#39402c'],incir:['#6a3f72','#43274e'],nar:['#c93a3e','#8a2030'],ceviz:['#86a04a','#5c7434']};
function fruitTree(kind){return(sea,v)=>{// v: 0 sapling 1 young 2 grown 3 with fruit
 const W=48,H=58,p=P(W,H),cx=24,g=kind==='zeytin'?R('#3c5648','#587460','#7d9678','#a7b894','#cfd8b4'):PAL[sea===3&&kind==='zeytin'?1:sea].tree;const ever=kind==='zeytin';
 if(v<2){const h=v?26:13;p.rect(cx-1,54-h,2,h,BARK[2]);p.vl(cx,54-h,h,BARK[1]);if(sea<3||ever){leaf(p,cx,54-h,v?9:5,v?8:5,g,4);if(v)leaf(p,cx-4,48-h,6,5,g,6)}p.outline(.6);return{p:under(p,cx,54,v?8:5,2.4),ax:cx,ay:54}}
 if(sea===3&&!ever){bare(p,cx,6,48,5,BARK,kind.length*7);p.outline(.5).snow(.8)}else{trunk(p,cx,36,6,18,BARK);p.line(cx-1,40,cx-8,32,BARK[1],2).line(cx+1,39,cx+8,31,BARK[1],2);
  const rp=sea===0&&(kind==='kiraz'||kind==='elma')?(kind==='kiraz'?blossom:R('#b77f8c','#dcb0b4','#f2d6d2','#fdf0ea','#ffffff')):g;
  [[14,27,10,8,.7],[34,27,10,8,.66],[24,29,11,7,.6],[13,19,10,9,.9],[35,18,10,9,.85],[24,18,13,10,.95],[24,10,13,8,1.05]].forEach((q,i)=>{p.ball(q[0],q[1]+2,q[2],q[3],[rp[0],rp[0],rp[1]],{n:.25,s:i});leaf(p,q[0],q[1],q[2],q[3],rp,i*3+kind.length,{hi:q[4]})});
  if(v===3)for(const q of[[13,24],[33,26],[22,28],[27,17],[15,15],[36,17],[23,9],[30,31]]){const c=FRT[kind];p.rect(q[0],q[1],3,3,c[0]);p.set(q[0],q[1],lt(c[0],.55));p.set(q[0]+2,q[1]+2,c[1]);p.set(q[0]+1,q[1]-1,g[0]);if(kind==='kiraz'){p.set(q[0]+2,q[1]+1,c[1])}}p.outline(.62)}
 return{p:under(p,cx,54,14,3.6),ax:cx,ay:54,top:1}}}
for(const k in FRT)OB['f_'+k]=fruitTree(k);
OB.sapling=(sea,v)=>{const p=P(20,26),g=PAL[sea].tree;p.rect(9,12,2,12,BARK[2]);if(sea<3){leaf(p,10,9,6,6,g,v+2);leaf(p,7,13,4,3,g,v+5)}else p.line(9,14,5,8,BARK[2]).line(10,12,14,6,BARK[2]);p.outline(.6);return{p:under(p,10,23,5,2),ax:10,ay:23}};
OB.stump=(sea,v)=>{const p=P(22,18);trunk(p,11,6,11,9,BARK);p.ell(11,6,5.5,3,BARK[4]);p.ell(11,6,3.6,1.8,BARK[3]);p.ell(11,6,1.6,.8,BARK[4]);p.outline(.55);if(sea===3)p.snow(.6);return{p:under(p,11,14,8,2.5),ax:11,ay:14}};
OB.bigstump=(sea)=>{const p=P(40,34);trunk(p,20,12,24,15,BARK);p.ell(20,12,12,5.5,BARK[4]).ell(20,12,9.5,4.2,BARK[3]).ell(20,12,7,3,BARK[4]).ell(20,12,4,1.6,BARK[3]);for(let i=0;i<5;i++)p.ell(10+i*2,24-i%2,2,1.4,PAL[1].tree[2+i%2]);p.outline(.55);if(sea===3)p.snow(.8);return{p:under(p,20,27,17,4),ax:20,ay:27}};
OB.bigrock=(sea)=>{const p=P(40,36);rockShape(p,20,19,17,12,STONE,8);p.outline(.6);if(sea===3)p.snow(1);return{p:under(p,20,30,18,4),ax:20,ay:29}};
OB.log=(sea)=>{const p=P(34,22);for(let x=3;x<27;x++)for(let y=6;y<16;y++){let k=y<8?4:y<10?3:y<13?2:1;if(h2(x>>2,y,2)>.7)k=Math.max(0,k-1);p.set(x,y,BARK[k])}p.ell(27,11,4,5,BARK[4]).ell(27,11,2.8,3.6,BARK[3]).ell(27,11,1.2,1.6,BARK[4]);p.line(10,6,8,2,BARK[2],2);p.outline(.55);if(sea===3)p.snow(.7);return{p:under(p,16,16,15,3),ax:16,ay:16}};
OB.bush=(sea,v)=>{const p=P(28,22),g=sea===3?R('#4e6a68','#6b8780','#8fa79a','#b9cbbd','#eef5f2'):PAL[sea].tree;[[9,13,7,6,.75],[19,13,7,6,.7],[14,10,8,7,1]].forEach((q,i)=>leaf(p,q[0],q[1],q[2],q[3],g,v*5+i+1,{hi:q[4]}));if(v%3===1&&sea<3)for(const q of[[8,10],[14,7],[19,11],[12,14],[22,14]]){const c=sea===2?'#c43a3a':sea===1?'#5a4a9a':'#fbd3da';p.rect(q[0],q[1],2,2,c);p.set(q[0],q[1],lt(c,.5))}p.outline(.62);if(sea===3)p.snow(1,v);return{p:under(p,14,18,11,2.6),ax:14,ay:18}};
function rockShape(p,cx,cy,rx,ry,rp,s){p.ball(cx,cy,rx,ry,rp,{n:.18,s,lo:.06,hi:.98});p.each((x,y,c)=>{const v=vor(x+s*40,y,rx*.8,ry*.8,s);if(v[0]<.1)return dk(c,.3);const q=v[2]+v[3];if(q<-.35)return lt(c,.14);if(q>.4)return dk(c,.14)})}
OB.rock=(sea,v)=>{const p=P(20,18);if(v%3===0)rockShape(p,10,10,7,5.5,STONE,v+2);else if(v%3===1){rockShape(p,7,11,5,4,STONE,v+4);rockShape(p,13,9,5,5.5,STONE,v+5)}else rockShape(p,10,9,6,6.5,STONE,v+9);p.outline(.62);if(sea===3)p.snow(.7,v);return{p:under(p,10,14,8,2.4),ax:10,ay:14}};
OB.pebbles=(sea,v)=>{const p=P(16,12);const r=rng(v+2);for(let i=0;i<3;i++)rockShape(p,3+i*5,5+r()*3,2+r(),1.6+r()*.7,STONE,i+v);p.outline(.55);return{p,ax:8,ay:9,flat:1}};
OB.weed=(sea,v)=>{const p=P(18,18),g=sea===3?R('#7a6a55','#9a8868','#bda988'):sea===2?R('#6a5a2c','#94803a','#c0a850'):R('#2f6638','#4f8f3f','#83b650');const r=rng(v*3+1);for(let i=0;i<9;i++){const x=9+(i-4)*1.1,a=(i-4)*.26+(r()-.5)*.3,l=6+r()*6;for(let j=0;j<l;j++)p.set(x+a*j*.9,15-j,g[j<2?0:j<l-2?1:2])}p.outline(.55);return{p,ax:9,ay:15}};
OB.tallgrass=(sea,v)=>{const p=P(18,16),g=PAL[sea].g;for(let i=0;i<14;i++){const x=1+i*1.2,l=5+h2(i,v)*7,a=(h2(i,v,3)-.5)*.5;for(let j=0;j<l;j++)p.set(x+a*j,14-j,g[j<2?0:j<l*.6?1:j<l-1?2:4])}return{p,ax:9,ay:14}};
OB.reed=(sea,v)=>{const p=P(18,28),g=sea===3?R('#8a7a5e','#a89570','#cbb88e'):R('#3a6a42','#5a8f48','#8fb85a');for(let i=0;i<7;i++){const x=3+i*2,l=13+h2(i,v)*10,a=(h2(i,v,2)-.5)*.22;for(let j=0;j<l;j++)p.set(x+a*j,26-j,g[j<4?0:j<l*.7?1:2]);if(i%2)p.rect(x+a*l-1,26-l-3,2,5,WOOD[1]).set(x+a*l-1,26-l-3,WOOD[3])}p.outline(.6);return{p,ax:9,ay:26}};
OB.lily=(sea,v)=>{const p=P(16,12),g=R('#2c6a4a','#3f8a52','#6aae60');p.ell(8,6,6,3.6,g[0]).ell(8,5.5,5.4,3,g[1]).ell(6.5,4.8,2.6,1.2,g[2]);p.line(8,6,13,3,g[0]);if(v%2&&sea<2){p.rect(8,2,4,3,'#f4b6cc').rect(9,1,2,2,'#fff0f4').set(9,3,'#f7d85e')}return{p,ax:8,ay:6,flat:1}};
OB.flowers=(sea,v)=>{const p=P(18,16);const c=[['#e05a78','#f49ab0'],['#f2c84a','#fdeb9a'],['#8a7ae0','#c0b6f6'],['#f5f0ea','#ffffff']][v%4];const r=rng(v+9);for(let i=0;i<6;i++){const x=2+r()*12,y=4+r()*8;p.vl(x+1,y+2,4,'#3f7f3f');p.rect(x,y,3,2,c[0]);p.set(x+1,y-1,c[1]).set(x+1,y,sea===3?'#ffffff':'#fff2a8').set(x+1,y+2,c[0])}p.outline(.5);return{p,ax:9,ay:14}};
OB.mushroomring=()=>{const p=P(26,16);for(let i=0;i<7;i++){const a=i/7*6.28,x=13+Math.cos(a)*9,y=9+Math.sin(a)*4;p.rect(x,y,2,3,'#efe2c4');p.rect(x-1,y-2,4,2,'#c5493a');p.set(x,y-2,'#ffe9d8')}p.outline(.55);return{p,ax:13,ay:13}};
