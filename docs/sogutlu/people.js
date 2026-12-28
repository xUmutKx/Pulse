'use strict';
/* People: small walking figures (4 ways, 4 steps, work poses) and large faces for talks, both from one description */
const SKIN={a:R('#a8694e','#cf9068','#ecb78c','#fad3ab','#ffe8cc'),b:R('#8a5238','#b37650','#d79c70','#ecbd92','#fbdab6'),c:R('#6a3c2c','#8f583c','#b67a54','#d29b72','#ecc09a'),d:R('#b27a68','#d8a08a','#f3c9b0','#fde0cc','#fff1e4')};
/* k: skin, h: hair colour, hs: style, top, bot, skirt, scarf, hat, must, beard, vest, apron, specs, cane, kid, old, fat */
const FOLKART={
 me0:{k:'a',h:'#5a3424',hs:'short',top:'#c8483e',bot:'#3f5072',vest:'#7a5230'},
 me1:{k:'a',h:'#6a3a26',hs:'pony',top:'#c8483e',bot:'#3f5072',vest:'#7a5230',f:1},
 defne:{k:'a',h:'#7a3a22',hs:'pony',top:'#5a8a5a',bot:'#6a5040',apron:'#e8dcc0',f:1},
 yaren:{k:'b',h:'#2c2026',hs:'bob',top:'#d08a3a',bot:'#45566a',vest:'#5a4632',band:'#c8483e',f:1},
 nilufer:{k:'d',h:'#b5803c',hs:'bun',top:'#f0e0c8',bot:'#7a4a6a',skirt:1,specs:1,vest:'#8a5a8a',f:1},
 kerem:{k:'b',h:'#241a20',hs:'spiky',top:'#8a8f9a',bot:'#4a3a3a',apron:'#6a4630',stub:1},
 ozan:{k:'c',h:'#2a1c1c',hs:'curly',top:'#e8c060',bot:'#5a6a4a',vest:'#6a3f5a',must:'#2a1c1c'},
 tuna:{k:'c',h:'#4a3428',hs:'side',top:'#f0ead8',str:'#3f5f86',bot:'#2f4a5a',cap:'#2f4a6a'},
 hacer:{k:'b',h:'#8a8088',hs:'bun',top:'#4f5f8a',bot:'#4a3a5a',skirt:1,vest:'#8a3a4a',specs:0,f:1,old:1},
 rifat:{k:'a',h:'#6a5a50',hs:'bald',top:'#e8e0d0',bot:'#5a4a40',apron:'#5a7a4a',must:'#6a5a50',fat:1,specs:1},
 sidika:{k:'b',h:'#e8e4e4',hs:'none',scarf:'#f4efe6',scarf2:'#c8486a',top:'#6a4a7a',bot:'#4a3a5a',skirt:1,cane:1,old:2,f:1},
 haydar:{k:'c',h:'#9a9298',hs:'bald',top:'#a24a34',bot:'#3a3440',apron:'#5a4030',beard:'#9a9298',must:'#9a9298',fat:1,old:1},
 cemal:{k:'b',h:'#3a2a24',hs:'side',top:'#f0e8da',bot:'#3a3440',vest:'#a23a3a',must:'#3a2a24',bigm:1},
 zehra:{k:'d',h:'#5a3424',hs:'none',scarf:'#e8c878',scarf2:'#c86a3a',top:'#c86a6a',bot:'#6a4a4a',skirt:1,apron:'#fbf4e6',f:1,fat:1},
 veli:{k:'c',h:'#4a3a30',hs:'short',top:'#d8ccb0',bot:'#6a5a44',vest:'#e8e0cc',cap:'#6a4f38',beard:'#4a3a30',cane:1},
 sukru:{k:'a',h:'#4a3830',hs:'short',top:'#4a6a9a',bot:'#34486a',cap:'#34486a',must:'#4a3830',bagk:1},
 lale:{k:'d',h:'#2a2430',hs:'long',top:'#ffffff',bot:'#5a8a8a',skirt:1,vest:'#fafafa',in:'#4fa09a',f:1},
 nizam:{k:'a',h:'#d8d4d4',hs:'side',top:'#4a5a50',bot:'#4a443c',vest:'#6a6248',specs:1,must:'#d8d4d4',old:2,tie:'#8a3a3a'},
 elif:{k:'a',h:'#a8582c',hs:'braid',top:'#e8a83a',bot:'#b8486a',skirt:1,kid:1,f:1},
 memo:{k:'c',h:'#2a1c1a',hs:'spiky',top:'#5a9a7a',bot:'#6a5038',kid:1},
 bekir:{k:'b',h:'#b8b0b0',hs:'bald',top:'#6a6a70',bot:'#4a4038',vest:'#4a3830',beard:'#b8b0b0',hat:'#c8a03a',old:1},
 perihan:{k:'a',h:'#9a3a4a',hs:'bun',top:'#3f7a7a',bot:'#c0884a',skirt:1,scarfn:'#e8c060',f:1},
 salih:{k:'c',h:'#3a2a24',hs:'none',scarf:'#8a4a7a',scarf2:'#e8c060',turb:1,top:'#3f6a7a',bot:'#7a5a3a',beard:'#3a2a24',must:'#3a2a24',vest:'#c08a3a',bagk:1},
 idris:{k:'b',h:'#e0dcd8',hs:'side',top:'#6a7a5a',bot:'#4a443c',vest:'#6a4a34',cap:'#5a4a3c',beard:'#e0dcd8',must:'#e0dcd8',old:2}};
function figure(a,dir,pose){// 24 x 36, feet at y 33, centre x 12
 const p=P(24,36),S=SKIN[a.k],H=ramp5(a.h),T3=ramp5(a.top),B=ramp5(a.bot),V=a.vest?ramp5(a.vest):0,A=a.apron?ramp5(a.apron):0,kid=a.kid?1:0;
 const walk=pose<4?pose:0,st=walk===1?1:walk===3?-1:0,up=(walk===1||walk===3)?-1:0;const G=33,legH=kid?6:9,torH=kid?7:9;const hip=G-legH+up,sh=hip-torH,F=a.fat?1:0;const SHOE=R('#2a1c24','#4a3230','#6a4a3a');const ty=sh;
 const act=pose>=4?pose-3:0;// 1 arms up, 2 arms forward
 const head=(hx,hy)=>{const front=dir===0,back=dir===1,side=dir===2;const hw=5;
  if(a.hs==='long'&&!back){p.rect(hx-5,hy+3,10,10,H[1]);p.vl(hx-5,hy+4,9,H[2])}if(a.hs==='pony'&&side)p.rect(hx-8,hy+3,3,4,H[2]).rect(hx-8,hy+6,2,5,H[1]);if(a.hs==='braid'&&!side){p.rect(hx-6,hy+7,2,7,H[2]).rect(hx+4,hy+7,2,7,H[1]).set(hx-6,hy+13,'#e05a78').set(hx+5,hy+13,'#e05a78')}
  for(let y=0;y<10;y++){const w=y===0?3:y===1?4:y>8?3:y>7?4:5;for(let x=-w;x<w;x++)p.set(hx+x,hy+y,S[x>2?1:x>=w-1&&side?3:y<2?3:x<-2?3:3])}
  p.hl(hx-3,hy+9,6,S[1]);
  if(front){const e=hy+5;p.rect(hx-3,e,1,2,'#2a1a24').rect(hx+2,e,1,2,'#2a1a24');p.set(hx-4,e+2,mix(S[2],'#e8705a',.45)).set(hx+3,e+2,mix(S[2],'#e8705a',.45));p.set(hx-1,e+2,S[1]);if(!a.must&&!a.beard)p.hl(hx-1,hy+8,2,a.f?C('#c25048'):S[0]);if(a.old>1)p.set(hx-3,e+2,S[1]).set(hx+2,e+2,S[1]);
   p.hl(hx-4,e-2,2,H[1]).hl(hx+2,e-2,2,H[1]);
   if(a.beard){const b=ramp5(a.beard);p.rect(hx-4,hy+7,8,3,b[2]).hl(hx-3,hy+10,6,b[1]).hl(hx-1,hy+8,2,S[0]);p.vl(hx-5,hy+5,3,b[2]).vl(hx+4,hy+5,3,b[1])}if(a.must){const m=C(a.must);p.hl(hx-2,hy+7,4,m);if(a.bigm)p.set(hx-3,hy+7,m).set(hx+2,hy+7,m).set(hx-4,hy+6,m).set(hx+3,hy+6,m)}if(a.stub)p.hl(hx-3,hy+9,6,mix(S[1],a.h,.4));
   if(a.specs){p.hl(hx-4,e-1,3,'#4a3a4a').hl(hx+1,e-1,3,'#4a3a4a').set(hx-1,e,'#4a3a4a').set(hx,e,'#4a3a4a').set(hx-4,e+1,'#e8f4f4').set(hx+3,e+1,'#e8f4f4')}}
  if(side){const e=hy+5;p.rect(hx+2,e,1,2,'#2a1a24').set(hx+5,e+1,S[2]).set(hx+5,e+2,S[1]);p.set(hx+2,e+3,mix(S[2],'#e8705a',.4));p.hl(hx+2,e-2,2,H[1]);if(!a.beard)p.hl(hx+3,hy+8,2,S[0]);p.rect(hx-1,e,2,2,S[1]);if(a.beard){const b=ramp5(a.beard);p.rect(hx-1,hy+7,6,3,b[2]).hl(hx,hy+10,4,b[1])}if(a.must)p.hl(hx+2,hy+7,3,C(a.must));if(a.specs)p.hl(hx,e-1,5,'#4a3a4a').set(hx+4,e+1,'#4a3a4a')}
  // hair
  const hs=a.hs,cap=(y1,all)=>{for(let y=-1;y<y1;y++){const w=y<0?3:y===0?4:y===1?5:5;for(let x=-w;x<w;x++)p.set(hx+x,hy+y,H[y<0?3:(x<-1&&y<2)?3:x>2?1:2])}};
  if(a.scarf){const c=ramp5(a.scarf),d=C(a.scarf2);for(let y=-1;y<(back?11:side?10:11);y++)for(let x=-6;x<6;x++){const r=y<1?4-(-1-y):y>8?5:6;if(Math.abs(x+.5)>r)continue;const face=front?(Math.abs(x+.5)<3.6&&y>2&&y<9):side?(x>0&&y>2&&y<9):false;if(face)continue;p.set(hx+x,hy+y,((x+20)%4===1&&(y+4)%4===1)?d:c[x<-2?3:x>2?1:2])}if(a.turb){for(let y=-3;y<3;y++)for(let x=-6;x<6;x++)if(Math.abs(x+.5)<6-(y<-1?2:0))p.set(hx+x,hy+y,((x+y*2)%5===0)?d:c[x<0?3:2]);if(!back)for(let y=3;y<11;y++)for(let x=-6;x<6;x++)if(p.get(hx+x,hy+y)&&(front?Math.abs(x+.5)>4.6:x<-2))p.set(hx+x,hy+y,y>8?C(a.top):S[2])}}
  else if(hs==='bald'){if(back){p.rect(hx-5,hy+4,10,4,H[2])}else if(front){p.rect(hx-5,hy+4,1,4,H[2]).rect(hx+4,hy+4,1,4,H[1])}else p.rect(hx-5,hy+4,4,4,H[2])}
  else if(hs!=='none'){
   if(back){cap(8);p.hl(hx-4,hy+8,8,H[1]);if(hs==='long')p.rect(hx-5,hy+6,10,8,H[2]).vl(hx-3,hy+6,8,H[1]).vl(hx+1,hy+5,9,H[1]);if(hs==='pony')p.rect(hx-1,hy+5,3,9,H[3]).vl(hx+1,hy+5,9,H[1]).hl(hx-1,hy+5,3,'#c8483e');if(hs==='bun')p.ell(hx-.5,hy,3,2.4,H[3]);if(hs==='bob')p.rect(hx-6,hy+3,12,6,H[2]).hl(hx-5,hy+8,10,H[1])}
   else if(front){cap(3);p.vl(hx-5,hy+2,4,H[2]).vl(hx+4,hy+2,4,H[1]);if(hs==='side'){p.hl(hx-4,hy+3,5,H[3])}if(hs==='short')p.hl(hx-4,hy+3,3,H[2]).hl(hx+1,hy+3,3,H[1]);if(hs==='spiky')for(let i=-4;i<5;i+=2)p.vl(hx+i,hy-3+(i&2?1:0),3,H[3]);if(hs==='curly'){for(let i=0;i<7;i++)p.ell(hx-5+i*1.7,hy+(i%2?-1:0),1.8,1.6,H[i<3?3:2]);p.ell(hx-5,hy+3,1.4,2,H[2]).ell(hx+4.5,hy+3,1.4,2,H[1])}if(hs==='bob'){p.rect(hx-6,hy+2,2,7,H[2]).rect(hx+4,hy+2,2,7,H[1]).hl(hx-4,hy+3,8,H[2])}if(hs==='long'){p.rect(hx-6,hy+2,2,11,H[2]).rect(hx+4,hy+2,2,11,H[1]);p.hl(hx-4,hy+3,4,H[3])}if(hs==='bun'){p.ell(hx-.5,hy-2,2.8,2.2,H[3]);p.hl(hx-4,hy+3,2,H[2]).hl(hx+2,hy+3,2,H[2])}if(hs==='pony'||hs==='braid')p.hl(hx-4,hy+3,5,H[3])}
   else{cap(3);p.rect(hx-5,hy+2,4,5,H[2]);p.rect(hx-1,hy+3,1,2,H[1]);if(hs==='bob')p.rect(hx-6,hy+2,6,7,H[2]);if(hs==='long')p.rect(hx-6,hy+2,5,12,H[2]);if(hs==='bun')p.ell(hx-5,hy,2.6,2.6,H[3]);if(hs==='spiky')for(let i=-4;i<5;i+=2)p.vl(hx+i,hy-3,3,H[3]);if(hs==='curly')for(let i=0;i<6;i++)p.ell(hx-5+i*1.8,hy+(i%2?-1:0),1.8,1.8,H[2]);if(hs==='braid')p.rect(hx-6,hy+7,2,7,H[2]).set(hx-6,hy+13,'#e05a78')}}
  if(a.band)p.hl(hx-5,hy+2,10,a.band);if(a.scarfn){p.hl(hx-4,hy+10,8,a.scarfn)}
  if(a.cap){const c=ramp5(a.cap);p.rect(hx-5,hy-1,10,3,c[2]).rect(hx-4,hy-2,8,1,c[3]);if(front)p.hl(hx-5,hy+2,10,c[1]);if(side)p.rect(hx+1,hy+2,6,1,c[1]).hl(hx-5,hy+2,6,c[2])}
  if(a.hat){const c=ramp5(a.hat);p.ell(hx-.5,hy,5.4,3.4,c[2]).hl(hx-7,hy+2,14,c[1]).hl(hx-4,hy-2,4,c[4]);if(front)p.rect(hx-1,hy-1,2,2,'#fff6cc')}};
 const cx=12;
 if(dir<2){// front, back
  const lx=cx-4-F,rx=cx+1+F;
  if(a.skirt){p.rect(lx+1,G-3,2,3,S[1]).rect(rx+1,G-3,2,3,S[1]);p.rect(lx+(st>0?0:0),G-1-(st>0?1:0),4,2,SHOE[1]).rect(rx,G-1-(st<0?1:0),4,2,SHOE[1]);const h0=hip-1,h=G-h0-2;for(let j=0;j<h;j++){const w=4+F+j*.36;for(let x=Math.round(-w);x<w;x++)p.set(cx+x+(j>h-4?st*.8:0),h0+j,B[x<-2?3:x>2?1:(((x+9)%3===0)?1:2)])}p.hl(cx-6-F,h0+h-1,12+F*2,B[1])}
  else{for(const[x,s]of[[lx,st>0?1:0],[rx,st<0?1:0]]){p.rect(x,hip-1,4,legH-1-s*2,B[2]).vl(x,hip-1,legH-1-s*2,x===lx?B[3]:B[2]).vl(x+3,hip-1,legH-1-s*2,B[1]);p.rect(x,G-2-s*2,4,2,SHOE[1]).hl(x,G-2-s*2,4,SHOE[2]);if(s)p.rect(x,G-2-s*2,4,1,B[0])}p.rect(lx,hip-1,(rx+4)-lx,2,B[2])}
  // arms
  const arm=(x,d,l)=>{const y=ty+1;if(act===1){p.rect(x+(l?1:0),y-6,2,7,T3[l?3:1]).rect(x+(l?1:0),y-8,2,2,S[2])}else if(act===2){p.rect(x,y,3,5,T3[l?2:1]).rect(x+(l?1:-1),y+4,3,2,S[2])}else{p.rect(x,y+(d<0?0:0),3,torH-2-(d>0?1:0),T3[l?3:1]).vl(x+(l?2:0),y+1,torH-3,T3[l?1:0]);p.rect(x+(l?0:1),y+torH-2-(d>0?1:0),2,2,S[l?3:2])}};
  arm(cx-7-F,-st,1);arm(cx+4+F,st,0);
  for(let j=0;j<torH;j++){const w=(j===0?4:5)+F*(j>2?1:.5);for(let x=-Math.floor(w);x<w;x++)p.set(cx+x,ty+j,a.str&&j%3===1?C(a.str):T3[x<-2?3:x>2?1:2])}
  if(V&&dir===0){p.rect(cx-5-F,ty+1,3+F,torH-1,V[2]).rect(cx+2,ty+1,3+F,torH-1,V[1]).vl(cx-5-F,ty+1,torH-1,V[3]);if(a.in)p.rect(cx-2,ty+1,4,torH-2,a.in)}if(V&&dir===1)p.rect(cx-5-F,ty+1,10+F*2,torH-1,V[2]).vl(cx-5-F,ty+1,torH-1,V[3]).vl(cx+4+F,ty+1,torH-1,V[1]);
  if(a.tie&&dir===0)p.vl(cx,ty+1,5,a.tie).vl(cx-1,ty+1,3,a.tie);if(A){if(dir===0){p.rect(cx-3-F,ty+2,6+F*2,torH-1,A[3]);p.rect(cx-4-F,ty+6-kid,8+F*2,legH-1,A[2]).vl(cx-4-F,ty+6,legH-1,A[3]).hl(cx-4-F,ty+6,8+F*2,A[1]);p.rect(cx-2,ty+9,4,2,A[1])}else p.hl(cx-5,ty+6,10,A[2]).rect(cx-1,ty+6,2,4,A[3])}
  if(!A&&!a.skirt)p.hl(cx-4-F,hip-1,8+F*2,'#4a2f2a');if(a.bagk){p.line(cx-4,ty+1,cx+4,hip,'#8a5a34');p.rect(cx+3,hip-2,5,5,'#a87040').hl(cx+3,hip-2,5,'#c89058')}
  if(dir===0)p.rect(cx-2,ty-1,4,2,S[1]);head(cx,ty-10);
 }else{const f=st;
  if(a.skirt){p.rect(cx-1+f*2,G-2,5,2,SHOE[1]).rect(cx-2-f*2,G-2-(st?1:0),4,2,SHOE[0]);const h0=hip-1,h=G-h0-2;for(let j=0;j<h;j++){const w=3.4+F+j*.33;for(let x=Math.round(-w);x<w;x++)p.set(cx+x,h0+j,B[x<-1?1:x>1?3:2])}p.hl(cx-5,h0+h-1,10,B[1])}
  else{const leg=(dx,rp,lift)=>{const n=legH-1;for(let j=0;j<n;j++){const x=cx-2+dx*(j/n)*(1);p.rect(Math.round(x),hip-1+j-(lift&&j>n-2?0:0),4,1,rp[2]);p.set(Math.round(x),hip-1+j,rp[1])}p.rect(Math.round(cx-2+dx),G-2-lift,5,2,SHOE[1]).hl(Math.round(cx-2+dx),G-2-lift,5,SHOE[2])};if(st){leg(-3*st,R('#000000',a.bot,a.bot).map((c,i)=>i?B[1]:c),st>0?1:1);leg(3*st,B,0)}else leg(0,B,0)}
  const bk=()=>{};const ax=cx-1;
  if(st&&!act){p.line(ax-1-st*0,ty+2,ax-1-st*3+0,ty+torH-2,T3[0],2)}
  for(let j=0;j<torH;j++){const w=j===0?3:4;for(let x=-w;x<w+F;x++)p.set(cx+x,ty+j,a.str&&j%3===1?C(a.str):T3[x<-1?1:x>1?3:2])}if(V)p.rect(cx-4,ty+1,6,torH-1,V[2]).vl(cx-4,ty+1,torH-1,V[1]);if(A){p.rect(cx+2,ty+3,2+F,torH+3,A[3]);p.hl(cx-4,ty+6,8,A[2])}if(!A&&!a.skirt)p.hl(cx-4,hip-1,8,'#4a2f2a');if(a.bagk){p.line(cx-3,ty+1,cx+1,hip-2,'#8a5a34');p.rect(cx-5,hip-3,5,5,'#a87040').hl(cx-5,hip-3,5,'#c89058')}
  head(cx,ty-10);
  if(act===1){p.line(ax+1,ty+2,ax+4,ty-4,T3[2],3).rect(ax+5,ty-6,2,2,S[2])}else if(act===2){p.line(ax+1,ty+2,ax+5,ty+4,T3[3],2).line(ax+1,ty+3,ax+5,ty+5,T3[1],2).rect(ax+7,ty+4,2,2,S[3])}else{const e=ax+st*3;p.line(ax,ty+1,e,ty+torH-2,T3[2],3);p.line(ax,ty+1,e,ty+torH-2,T3[3],1);p.rect(e,ty+torH-1,2,2,S[2])}
 }
 if(a.cane&&dir!==1){const x=dir===0?cx+8:cx+8;p.vl(x,hip-3,G-hip+3,WOOD[2]).hl(x-1,hip-4,2,WOOD[3])}
 p.outline(.7);return p}
const FC={};
function fig(id,dir,pose){// dir 0 down 1 up 2 right 3 left
 const k=id+dir+'_'+pose;let c=FC[k];if(c)return c;const a=id==='me'?ME_ART():FOLKART[id];let p=figure(a,dir===3?2:dir,pose);if(dir===3)p=p.flip();return FC[k]=p.cv()}
let ME_ART=()=>FOLKART.me0;
const figReset=()=>{for(const k in FC)if(k.startsWith('me'))delete FC[k];for(const k in FACES)if(k.startsWith('me'))delete FACES[k]};
/* ---------- faces 64 x 64 ---------- */
const FACES={};
function face(id,mood='n'){const k=id+mood;if(FACES[k])return FACES[k];const a=id==='me'?ME_ART():FOLKART[id];const p=P(64,64),S=SKIN[a.k],H=ramp5(a.h),H6=[dk(a.h,.62),...H.slice(1)],T3=ramp5(a.top),V=a.vest?ramp5(a.vest):0,kid=a.kid,F=a.fat?2:0,cx=32,fy=kid?33:30,fw=(kid?13:13.5)+F,fh=kid?14:16.5;
 const hs=a.hs;
 // hair behind
 if(!a.scarf){if(hs==='long'){p.ball(cx,30,18,18,H6,{n:.08,s:2,hi:.7});p.rect(cx-18,30,36,24,H[1]);for(let x=-18;x<18;x++)if((x+40)%4===0)p.vl(cx+x,30,24,H[0])}if(hs==='bob')p.ball(cx,30,18.5,19,H6,{n:.06,s:3,hi:.75});if(hs==='bun')p.ball(cx+3,8,9,8,H,{n:.12,s:4,ln:.4});if(hs==='pony')p.ball(cx+17,22,7,12,H,{n:.14,s:5,ln:.4,hi:.85});if(hs==='braid')for(const s of[-1,1])for(let i=0;i<4;i++)p.ball(cx+s*(16+i*.4),38+i*6,4,4,H,{ln:.4});if(hs==='curly')for(let i=0;i<16;i++)p.ball(cx+Math.cos(i*.42+2.6)*15,24+Math.sin(i*.42+2.6)*15,6,6,H,{n:.2,s:i,ln:.4,hi:.85})}
 // shoulders
 const sy=kid?52:49;for(let y=sy-3;y<64;y++){const w=(kid?17:22+F)*Math.min(1,.62+Math.sqrt((y-sy+3)/15)*.42);for(let x=Math.round(-w);x<w;x++){const u=x/w;let q=u<-.55?3:u<.35?2:u<.75?1:0;if(vn((cx+x)/5,y/4,3)>.68)q=Math.max(0,q-1);p.set(cx+x,y,a.str&&(y%6<2)?C(a.str):T3[q])}}
 p.rect(cx-5,fy+12,10,sy-fy-10,S[1]).rect(cx-5,fy+12,4,sy-fy-11,S[2]);p.ell(cx,sy,7,3.4,S[2]).ell(cx+1,sy-1.4,5,2.4,S[1]);
 if(V){p.poly([[cx-8,sy-2],[cx-20,sy+3],[cx-25,64],[cx-6,64]],V[2]).poly([[cx+8,sy-2],[cx+20,sy+3],[cx+25,64],[cx+6,64]],V[1]);p.line(cx-8,sy-2,cx-6,63,V[3]).line(cx+8,sy-2,cx+6,63,V[0]);if(a.in)p.poly([[cx-6,sy+1],[cx+6,sy+1],[cx+5,64],[cx-5,64]],a.in)}
 if(a.apron){const A=ramp5(a.apron);p.rect(cx-9,56,18,8,A[3]).hl(cx-9,56,18,A[4]).line(cx-9,56,cx-12,49,A[2],2).line(cx+8,56,cx+11,49,A[1],2)}if(a.tie)p.poly([[cx-2,sy+2],[cx+3,sy+2],[cx+4,64],[cx-3,64]],a.tie);if(a.scarfn){const c=ramp5(a.scarfn);p.ell(cx,sy,11,4.4,c[2]).hl(cx-9,sy-2,12,c[4]).hl(cx-8,sy+2,16,c[1]).poly([[cx+4,sy+2],[cx+11,sy+1],[cx+10,62],[cx+5,60]],c[2])}
 if(a.bagk)p.line(cx-17,sy+1,cx+6,63,'#8a5a34',3);
 // head
 for(const s of[-1,1]){p.ell(cx+s*(fw+.6),fy+1,2.6,4,S[s<0?2:1]).set(cx+s*(fw+.6),fy+1,S[0])}
 for(let y=Math.floor(fy-fh);y<=fy+fh;y++)for(let x=-18;x<18;x++){const v=(y-fy)/fh;let w=fw*Math.sqrt(Math.max(0,1-v*v*.96));if(v>.25)w=Math.min(w,fw*(1-(v-.25)*(a.f||kid?.72:.52)));if(Math.abs(x+.5)>w)continue;const u=(x+.5)/fw;let q=u<-.1&&v<.45?3:u<.5?3:u<.78?2:1;if(v>.72)q=Math.min(q,2);if(v>.88)q=1;if(u<-.35&&v<-.1&&v>-.6)q=4;p.set(cx+x,y,S[q])}
 // turn: features sit one pixel left
 const ex=6.2,ey=fy+(kid?3:1),fx=cx-1,sad=mood==='s',hap=mood==='h',ang=mood==='a';const bl=mix(S[2],'#e8604a',a.f||kid?.42:.26);p.ell(fx-9,ey+6,2.8,1.7,bl).ell(fx+9,ey+6,2.6,1.7,bl);
 const iris=C(a.eye||(a.k==='d'?'#4f7a8a':a.k==='c'?'#4a2c20':'#5a3a24'));
 for(const s of[-1,1]){const x=Math.round(fx+s*ex-2.5);if(hap){p.line(x,ey+1,x+2,ey-1,'#2a1a24').line(x+3,ey-1,x+5,ey+1,'#2a1a24').hl(x+1,ey,3,'#2a1a24')}else{p.rect(x,ey-2,6,5,'#fdf6ec').hl(x,ey-3,6,'#2a1a24').hl(x+1,ey+3,4,S[1]);if(a.f)p.set(s<0?x-1:x+6,ey-3,'#2a1a24').set(s<0?x-1:x+6,ey-4,'#2a1a24');p.set(x,ey-2,S[2]).set(x+5,ey-2,S[2]).set(x,ey+2,S[3]).set(x+5,ey+2,S[3]);p.rect(x+1+(s<0?1:0),ey-2,3,5,iris).rect(x+2+(s<0?1:0),ey-1,1,3,'#1c1226').set(x+1+(s<0?1:0),ey-2,'#ffffff');if(sad||ang)p.hl(x,ey-2,6,S[1]);if(a.old)p.hl(x,ey-4,6,S[2]).hl(x+1,ey+4,4,S[1])}
  const by=ey-6-(hap?1:0),bc=(a.hs==='bald'&&a.beard)||a.hs!=='bald'?H[1]:H[1];const i0=s<0?x+5:x,o0=s<0?x-1:x+6;const q0=sad?1:ang?-1:hap?1:0,q1=sad?-1:ang?2:0;p.line(o0,by+q0,i0,by+q1,bc,1);p.line(o0+(s<0?1:-1),by+1+q0,i0,by+1+q1,bc,1);if(!ang)p.set(o0,by+q0,0).set(o0,by+q0+1,bc)}
 // nose
 p.line(fx,ey+2,fx-1,ey+6,S[2]).set(fx+1,ey+6,S[1]).hl(fx-2,ey+7,4,S[1]).set(fx-1,ey+5,S[4]);if(a.old)p.line(fx-6,ey+7,fx-8,ey+10,S[1]).line(fx+5,ey+7,fx+7,ey+10,S[1]);
 const my=ey+(kid?9:11);
 if(a.beard){const b=ramp5(a.beard);for(let y=ey+4;y<fy+fh+5;y++)for(let x=-17;x<17;x++){const v=(y-fy)/fh,w=fw*(v<.4?1.02:1.04-(v-.4)*.62);if(Math.abs(x+.5)>w)continue;const inner=Math.abs(x+1)<8.6-(y-ey-4)*.25&&y<my-3;if(inner||(Math.abs(x+1)<fw-2.5&&y<ey+7))continue;const n=h2(x>>1,y>>1,4);p.set(cx+x,y,b[clamp((x<-4?3:x<6?2:1)+(n>.75?1:n<.25?-1:0),0,4)])}}
 if(hap){p.hl(fx-4,my-1,8,'#7a2a2c').rect(fx-3,my,6,2,'#8a2f30').hl(fx-3,my,6,'#fff6ec').hl(fx-2,my+2,4,'#d8706a')}else if(sad){p.hl(fx-2,my,5,'#8a3f3a').set(fx-3,my+1,'#8a3f3a').set(fx+3,my+1,'#8a3f3a')}else if(ang)p.hl(fx-3,my,6,'#7a2a2c');else{p.hl(fx-3,my,6,a.f?C('#b5443e'):dk(S[0],.15)).set(fx-4,my-1,S[1]).set(fx+3,my-1,S[1]);if(a.f)p.hl(fx-2,my+1,4,'#d8706a');else p.hl(fx-2,my+2,4,S[1])}
 if(a.must){const m=ramp5(a.must),b=a.bigm;for(let i=0;i<(b?9:7);i++){const h=i<2?2:i<5?3:2;for(const s of[-1,1])p.rect(fx+(s<0?-i-1:i),my-3+(b&&i>5?-(i-5):i>4?1:0),1,h,m[s<0?3-(i%3===0?1:0):2-(i%3===0?1:0)])}}
 if(a.stub)p.each((x,y,c)=>y>ey+7&&y<fy+fh&&(c===S[2]||c===S[3]||c===S[1])&&((x+y)&1)?mix(c,a.h,.28):undefined);
 // hair in front
 const top=fy-fh;const cap=(ln,part)=>{for(let y=Math.floor(top-3);y<fy;y++)for(let x=-18;x<18;x++){const v=(y-(fy-2))/(fh+2.5),w=(fw+2.4)*Math.sqrt(Math.max(0,1-v*v));if(Math.abs(x+.5)>w)continue;const l=ln(x);if(y>l)continue;const st=vn((x-part)*.9+(y-top)*.12*Math.sign(x-part),y/9,6);let q=2+(st>.62?1:st<.32?-1:0);const g=(y-top)/fh;if(g>.12&&g<.36&&x<4&&st>.4)q++;if(x>9)q--;p.set(cx+x,y,H[clamp(q,0,4)])}};
 if(a.scarf){const c=ramp5(a.scarf),d=C(a.scarf2),e=dk(a.scarf2,.3);for(let y=Math.floor(top-5);y<sy+7;y++)for(let x=-21;x<21;x++){const v=(y-fy)/(fh+5),w=v>.3?fw+4.5-(v>.95?(v-.95)*16:0):(fw+4.5)*Math.sqrt(Math.max(0,1-(v-.3)*(v-.3)*.72));if(Math.abs(x+.5)>w)continue;const iv=(y-fy-1)/(fh-1.6),iw=(fw-1.4)*Math.sqrt(Math.max(0,1-iv*iv));if(Math.abs(x+1)<iw&&!a.turb)continue;if(a.turb&&y>top+7)continue;let q=x<-12?2:x<6?3:x<13?2:1;if(vn((x+20)/3+y*.1,y/8,5)<.33)q--;let col=c[clamp(q,0,4)];const fxx=((x+40)%9)-4,fyy=((y+((x+40)/9|0)*4)%9)-4;if(Math.abs(fxx)+Math.abs(fyy)<2)col=(fxx===0&&fyy===0)?C('#f7e08a'):d;if(Math.abs(x+1)<iw+1.6&&Math.abs(iv)<1.12&&!a.turb)col=(y&1)?d:e;p.set(cx+x,y,col)}if(a.turb){for(let i=0;i<4;i++)p.line(cx-16,top+5-i*3,cx+15,top+1-i*2,c[1]);p.ell(cx-3,top+1,2.5,2.5,d)}else p.poly([[cx-5,sy+1],[cx+5,sy+1],[cx+8,60],[cx,56],[cx-8,60]],c[2]).line(cx-5,sy+1,cx-8,60,c[1])}
 else if(hs==='bald'){for(const s of[-1,1])for(let y=fy-5;y<fy+5;y++)p.rect(cx+(s<0?-fw-2:fw-1),y,3,1,H[(y&1)+1]);p.ell(cx-5,top+5,4,2.2,S[4])}
 else if(hs!=='none'){const F1={short:x=>top+5+Math.abs(x+3)*.34+((x&3)===0?1.5:0)+(Math.abs(x)>11?9:0),side:x=>top+3+(x+14)*.24+(Math.abs(x)>11?8:0),spiky:x=>top+5+((x+20)%5)*1.2+(Math.abs(x)>11?7:0),curly:x=>top+5+Math.sin(x*1.1)*2+(Math.abs(x)>10?9:0),pony:x=>top+3+Math.max(0,(9-x))*.42+(x>11?8:0)+(x<-11?6:0),bun:x=>top+3+Math.abs(x+1)*.62+(Math.abs(x)>11?5:0),bob:x=>top+8+((x&3)===1?1:0)+(Math.abs(x)>10?14:0),long:x=>top+3+Math.abs(x-3)*.6+(Math.abs(x)>11?16:0),braid:x=>top+4+Math.abs(x+1)*.55+(Math.abs(x)>11?6:0)}[hs];cap(F1,hs==='side'?-8:hs==='long'?3:hs==='pony'?6:-1);
  if(hs==='spiky')for(let i=0;i<7;i++){const x=cx-13+i*4.2;p.poly([[x-3,top+4],[x+(i-3)*.9,top-6-(i%2)*2],[x+4,top+4]],H[i<3?3:2])}if(hs==='curly')for(let i=0;i<9;i++)p.ball(cx-13+i*3.3,top+(i%2?-1:2),4.2,4,H,{n:.15,s:i+3,ln:.5});if(hs==='bob')for(const s of[-1,1])p.rect(cx+(s<0?-17:13),fy-6,4,18,H[s<0?2:1]).vl(cx+(s<0?-16:14),fy-6,18,H[s<0?3:0]);if(hs==='pony')p.rect(cx+12,15,4,4,'#c8483e');if(hs==='braid')p.rect(cx-20,58,6,2,'#e05a78').rect(cx+14,58,6,2,'#e05a78');if(hs==='long')for(const s of[-1,1])p.poly([[cx+s*13,fy-8],[cx+s*17,fy-4],[cx+s*17,56],[cx+s*11,58]],H[s<0?2:1])}
 if(a.band)for(let x=-15;x<15;x++)p.rect(cx+x,top+7-Math.cos(x/11)*3,1,3,ramp5(a.band)[x<-4?3:x<7?2:1]);
 if(a.cap){const c=ramp5(a.cap);p.ball(cx,top+3,fw+3,8,c,{ln:.2});for(let y=top+7;y<top+12;y++)p.hl(cx-fw-3,y,fw*2+6,c[0]);for(let y=top+4;y<top+10;y++)p.rect(cx-fw-2,y,fw*2+4,1,c[y<top+6?3:2]);p.ell(cx-2,top+11,fw+1,2.2,c[1]).hl(cx-fw,top+10,fw*2-4,c[3])}
 if(a.hat){const c=ramp5(a.hat);p.ball(cx,top+4,fw+3,10,c,{});p.ell(cx,top+10,fw+6,2.6,c[1]).hl(cx-fw-4,top+9,fw*2+5,c[3]);p.ell(cx-1,top+3,4,3.6,IRON[1]).ell(cx-1,top+3,2.8,2.4,'#fff0a8')}
 if(a.specs){for(const s of[-1,1]){const x=Math.round(fx+s*ex);for(let i=0;i<30;i++){const q=i/30*6.283;p.set(x+Math.cos(q)*5,ey+Math.sin(q)*4.4,'#5a4038')}p.set(x-2,ey-2,'#ffffff').set(x-3,ey-1,'#ffffff')}p.hl(fx-1,ey,3,'#5a4038').hl(cx-fw-1,ey,3,'#5a4038').hl(cx+fw-3,ey,3,'#5a4038')}
 if(a.f&&!a.kid&&!a.scarf&&!a.old)p.set(cx-fw-1,fy+6,'#f7d85e').set(cx+fw,fy+6,'#e8b83a');
 p.outline(.7);return FACES[k]=p.cv()}
