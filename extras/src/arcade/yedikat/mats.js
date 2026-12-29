/* What the blocks are made of: one 64x64 cloth for each stuff, laid without a seam over four blocks, and the torn edges that go over them. */
'use strict';
const MAT={},MASK={},MATW={};
function cloth(st,c,seed,v,dim){const P=new Pix(64,64),R=ramp(c),n1=wrapNoise(seed,8,64),n2=wrapNoise(seed+1,16,64),n3=wrapNoise(seed+2,32,64),r=RNG(seed+9);const each=f=>{for(let y=0;y<64;y++)for(let x=0;x<64;x++){const q=f(x,y);if(q!==undefined&&q!==null)P.tone(x,y,R,q,.4)}};
  const pebble=(n,k)=>{for(let i=0;i<n;i++){const x=r.i(0,63),y=r.i(0,63),a=r.i(1,3);for(let j=0;j<=a;j++)for(let q=0;q<2;q++)P.d[((y+q)&63)*64+((x+j)&63)]=c32(R[q?1:k]);P.d[(y&63)*64+(x&63)]=c32(R[k+1>5?5:k+1])}};
  if(st==='dirt'){each((x,y)=>.32+n1(x,y)*.28+n2(x,y)*.22);pebble(42,3);pebble(26,1)}
  else if(st==='sand'){each((x,y)=>.5+n1(x,y)*.14+n3(x,y)*.1+Math.sin((y*2+Math.sin(x/64*TAU*2)*5)/64*TAU*4)*.05);pebble(14,4)}
  else if(st==='stone'||st==='ore'||st==='gem'||st==='vein'){const f=cellsOf(seed,5,64,1.25);each((x,y)=>{const q=f(x,y),e=q[1]-q[0];if(e<1.1)return .13;return .36+q[2]*.16+(-q[3]*.35-q[4]*.55)*.035+n2(x,y)*.12-(e<2.4?.09:0)});if(st==='vein'){for(let x=0;x<64;x++){const y=32+Math.sin(x/64*TAU)*11+Math.sin(x/64*TAU*3)*4;for(let d=-3;d<=3;d++){const k=1-Math.abs(d)/3.5;const i=((Math.round(y+d)+64)&63)*64+x;P.d[i]=c32(mix(R[2],v,k*(.6+.4*n2(x,y))))}const y2=Math.sin(x/64*TAU*2+2)*7+60;for(let d=-1;d<=1;d++)P.d[((Math.round(y2+d)+64)&63)*64+x]=c32(mix(R[2],v,d?.4:.85))}}}
  else if(st==='ice'||st==='glassy'){each((x,y)=>.5+n1(x,y)*.18+(((x+y*2+n1(x,y)*9|0)&31)<3?.2:0)+(((x-y+n1(y,x)*14|0)&63)<2?-.18:0));if(st==='glassy')each((x,y)=>{const q=(x*3+y*5+n1(x,y)*30|0)&31;return q<2?.95:q<5?.6:undefined})}
  else if(st==='strata')each((x,y)=>{const b=y+n1(x,y)*6,k=Math.floor(b/5)&3;return[.52,.4,.6,.46][k]+(b%5<1?-.14:0)+n3(x,y)*.12});
  else if(st==='bone'){const f=cellsOf(seed,6,64,.8);each((x,y)=>{const q=f(x,y),e=q[1]-q[0];if(e<1.3)return .16;return .5+q[2]*.1+(-q[3]*.4-q[4]*.6)*.05+(q[0]<1.4?-.3:0)})}
  else if(st==='column')each((x,y)=>{const o=(x>>3)*7%16,u=x&7,b=(y+o*3)&31;if(u===0)return .1;if(b===0)return .14;return .36+(u<3?.18:u>5?-.08:.04)+n3(x,y)*.14+(b===1?.12:0)});
  else if(st==='plank')each((x,y)=>{const b=y>>3,u=y&7,o=(b*23)&63,s=(x+o)&31;if(u===7)return .12;if(s===0)return .16;const g=n3(x>>2,y*2+b*7)*.22+n1(x,y+b*9)*.12;if((s===3||s===29)&&u===3)return .14;return .42+g+(u===0?.18:u===6?-.1:0)});
  else if(st==='brick')each((x,y)=>{const b=y>>3,u=y&7,o=b&1?8:0,s=(x+o)&15,k=((x+o)>>4)*7+b*13;if(u===7||s===15)return .1;return .42+((k*37)%11)/11*.13+(u===0||s===0?.2:u===6||s===14?-.12:0)+n3(x,y)*.08});
  else if(st==='thatch')each((x,y)=>{const b=y>>4,u=y&15;return u>13?.14:.36+(((x*7+(y>>2)*3+b*5)%5)/5)*.36+n3(x,y)*.12-u*.012});
  else if(st==='bark')each((x,y)=>{const w=x+Math.sin(y/64*TAU*2+(x>>3))*1.4,u=((w%8)+8)%8;return u<1?.18:.5+n3(x,y>>2)*.26-(u>5?.12:0)});
  else if(st==='leaf'){each((x,y)=>.16+n1(x,y)*.2);for(let i=0;i<150;i++){const x=r.i(0,63),y=r.i(0,63),k=.34+r()*.44;for(let j=-2;j<=2;j++)for(let q=-1;q<=1;q++)if(Math.abs(j)+Math.abs(q)*1.6<2.7){const v=k+(q<0?.16:q>0?-.12:0);P.tone((x+j)&63,(y+q)&63,R,v,.3)}}}
  else if(st==='cloud')each((x,y)=>.66+n1(x,y)*.26-n2(x,y)*.1);
  else if(st==='crystal')each((x,y)=>{const a=(x+y)&15,b=(x-y+64)&15,k=((x+y)>>4)*3+((x-y+64)>>4)*5;return .38+((k*7)%9)/9*.34+(a===0||b===0?.24:0)+(a===1?-.1:0)});
  else if(st==='glass'){for(let y=0;y<64;y++)for(let x=0;x<64;x++){const s=(x+y)&31,e=(x&15)===0||(y&15)===0;P.d[y*64+x]=a32(e?R[4]:s<3||s===6?'#ffffff':c,e?.75:s<3||s===6?.55:.2)}}
  else if(st==='felt'){const m=['...11......11...','..1221....1221..','.122221..122221.','..1221....1221..','...11..33..11...','......3333......','.....333333.....','......3333......','...11..33..11...','..1221....1221..','.122221..122221.','..1221....1221..','...11......11...','................','4444444444444444','................'];each((x,y)=>.42+n3(x,y)*.16);for(let y=0;y<64;y++)for(let x=0;x<64;x++){const q=m[y&15][x&15];if(q!=='.')P.d[y*64+x]=c32({1:'#2a2440',2:'#f0c860',3:'#e8e0d0',4:'#2f6a78'}[q])}}
  else if(st==='dart'){each((x,y)=>{const u=x&15,b=y&15;if(!u||!b||u===15||b===15)return .14;return u>3&&u<12&&b>4&&b<11?(u>5&&u<10&&b>6&&b<9?.02:.22):.5+n3(x,y)*.12})}
  else each((x,y)=>.5+n2(x,y)*.2);
  if(dim)P.map((c,x,y)=>{const a=c>>>24,k=dim;let r=(c&255)*k,g=(c>>8&255)*k,b=(c>>16&255)*k;const m=(r+g+b)/3;r=lerp(r,m,.18)+4;g=lerp(g,m,.18)+3;b=lerp(b,m,.12)+9;return(a<<24|(b|0)<<16|(g|0)<<8|(r|0))>>>0});
  return P}
/** Edges: for the eight neighbours of a block (bits N1 E2 S4 W8 NE16 SE32 SW64 NW128: set where joined). kind 0 torn, 1 built, 2 soft (walls, cloud, leaves). */
function maskKey(m){if(!(m&1)||!(m&2))m&=~16;if(!(m&4)||!(m&2))m&=~32;if(!(m&4)||!(m&8))m&=~64;if(!(m&1)||!(m&8))m&=~128;return m}
function maskPic(m,kind,v){const P=new Pix(16,16),r=RNG(m*31+kind*977+v*131+5);const jag=()=>{const a=[];let e=kind===2?2:1;for(let i=0;i<16;i++){a.push(e);if(kind!==1){e+=r.i(-1,1);e=clamp(e,kind===2?1:0,kind===2?4:3);if(i>11&&e>1)e--}}a[0]=a[15]=1;return kind===1?a.fill(0):a},n=jag(),e=jag(),s=jag(),w=jag();
  for(let y=0;y<16;y++)for(let x=0;x<16;x++){let d=99,side=0;const t=(q,k)=>{if(q<d){d=q;side=k}};if(!(m&1))t(y-n[x],1);if(!(m&2))t(15-x-e[y],2);if(!(m&4))t(15-y-s[x],3);if(!(m&8))t(x-w[y],4);
    const cr=kind===1?1:3,c=(a,b,k)=>{t(Math.sqrt(a*a+b*b)-cr*.75,k)};if(m&1&&m&2&&!(m&16))c(15-x,y,1);if(m&4&&m&2&&!(m&32))c(15-x,15-y,3);if(m&4&&m&8&&!(m&64))c(x,15-y,3);if(m&1&&m&8&&!(m&128))c(x,y,1);
    if(kind!==1){const rnd2=(a,b)=>{const q=3.2-Math.sqrt((3.2-a)*(3.2-a)+(3.2-b)*(3.2-b));if(a<3.2&&b<3.2)t(q-.9,1)};if(!(m&1)&&!(m&8))rnd2(x-w[y]*.5,y-n[x]*.5);if(!(m&1)&&!(m&2))rnd2(15-x-e[y]*.5,y-n[x]*.5);if(!(m&4)&&!(m&8))rnd2(x-w[y]*.5,15-y-s[x]*.5);if(!(m&4)&&!(m&2))rnd2(15-x-e[y]*.5,15-y-s[x]*.5)}
    if(d<0)continue;let k=1;if(d<1)k=kind===2?.62:.34;else if(d<2)k=side===1?1.42:side===4?1.2:side===3?.62:.74;else if(d<3)k=side===1?1.18:side===3?.76:side===2?.86:1.06;else if(d<5&&side===3)k=.88;const q=clamp(k*127.5|0,0,255);P.d[y*16+x]=(255<<24|q<<16|q<<8|q)>>>0}
  return P}
/** What creeps over from the next stuff: side 0 north, 1 east, 2 south, 3 west. */
function fringePic(side,v){const P=new Pix(16,16),r=RNG(side*77+v*13+3);let e=3;const a=[];for(let i=0;i<16;i++){a.push(e);e=clamp(e+r.i(-2,2),1,6)}a[0]=a[15]=3;for(let i=0;i<16;i++)for(let k=0;k<a[i];k++){const x=side===1?15-k:side===3?k:i,y=side===0?k:side===2?15-k:i,q=k===a[i]-1?92:127;P.d[y*16+x]=(255<<24|q<<16|q<<8|q)>>>0}for(let i=1;i<15;i++)if(r.c(.2)){const k=a[i]+1;const x=side===1?15-k:side===3?k:i,y=side===0?k:side===2?15-k:i;if(x>=0&&y>=0&&x<16&&y<16)P.d[y*16+x]=0xff7f7f7f>>>0}return P}
/** Grass over earth: 16 wide, 22 high (6 stand above). m: bits N1 E2 S4 W8 set where the side is open. */
function grassPic(c,m,v,kind){const P=new Pix(20,22),R=ramp(c),r=RNG(m*7+v*101+seedOf(c));P.ox=2;P.oy=6;const run=(f,top)=>{let e=4;for(let i=0;i<16;i++){e=clamp(e+r.i(-1,1),2,top?7:5);for(let k=0;k<e;k++){const l=top?(k===0?.86:k===1?.7:k===e-1?.18:.46):(k===0?.6:k===e-1?.14:.38);f(i,k,l+(r()-.5)*.14)}}};
  if(m&8)run((i,k,l)=>P.tone(k-1,i,R,l,.2));if(m&2)run((i,k,l)=>P.tone(16-k,i,R,l-.08,.2));if(m&4)run((i,k,l)=>P.tone(i,15-k,R,l-.2,.2));if(m&1){run((i,k,l)=>P.tone(i,k-1,R,l,.2),1);for(let i=0;i<16;i++)if(r.c(.6)){const h=r.i(1,kind==='soft'?2:4),b=r.i(-1,1);for(let k=0;k<h;k++)P.tone(i+(k>1?b:0),-2-k,R,.5+k*.12,.1)}}
  return P}
/** Lumps of ore, laid over rock. */
function orePic(v,k,isGem){const P=new Pix(16,16),r=RNG(k*57+seedOf(v)),n=isGem?3:r.i(4,5);for(let i=0;i<n;i++){const x=r.i(2,12),y=r.i(2,12);if(isGem){const h=r.i(2,3);P.poly([[x,y-h],[x+2,y-1],[x+1,y+h],[x-1,y+h],[x-2,y-1]],v,(s,q)=>.95-s*.5-q*.2)}else P.ell(x,y,r.r(1.4,2.7),r.r(1.2,2),v,{k:.08})}P.out(mix(v,'#120c1c',.78));if(!isGem)for(let i=0;i<3;i++){const x=r.i(1,14),y=r.i(1,14);if(!P.at(x,y))P.p(x,y,mix(v,'#201828',.35))}return P}
function makeMats(){
  TL.forEach(q=>{if(q.s&&!q.door||q.k==='spike'){let base=q.st==='ore'||q.st==='gem'?q.c==='#66527a'?'blight':q.c==='#44404e'?'basalt':'stone':q.st==='grass'?q.base:null;if(q.k==='spike')return;if(base)q.host=T[base];else MAT[q.id]=lay(cloth(q.st,q.c,q.id*17+3,q.v));if(q.host&&q.v)q.over=[0,1,2,3].map(k=>lay(orePic(q.v,k,q.st==='gem')));if(q.grass)q.skin=Array.from({length:16},(_,m)=>m?[0,1,2].map(v=>lay(grassPic(q.c,m,v,q.k==='gblight'?'soft':''))):null)}});
  WL.forEach(q=>{if(q.id)MATW[q.id]=lay(cloth(q.st,q.c,q.id*29+400,0,q.clear?0:.44))});
  for(let kind=0;kind<3;kind++){const M=MASK[kind]={};for(let m=0;m<256;m++){if(maskKey(m)!==m)continue;M[m]=[];for(let v=0;v<(kind===1?1:3);v++)M[m].push(lay(maskPic(m,kind,v)))}}
  MASK.fr=[0,1,2,3].map(s=>[0,1,2].map(v=>lay(fringePic(s,v))));MASK.full=lay(pic(16,16,p=>p.d.fill(0xff7f7f7f)));
  MASK.white=lay(pic(4,4,p=>p.d.fill(0xffffffff)));MASK.glow=lay(pic(64,64,p=>{for(let y=0;y<64;y++)for(let x=0;x<64;x++){const d=hyp(x-31.5,y-31.5)/32,a=clamp(1-d,0,1);p.d[y*64+x]=a32('#ffffff',a*a)}}));
  TL.forEach(q=>{q.kindM=q.st==='cloud'||q.st==='leaf'?2:q.made||q.st==='dart'?1:0;q.nat=q.s&&!q.made&&!q.door&&q.st!=='dart';q.pri={sand:5,dirt:4,grass:4,leaf:1,cloud:0,strata:3,stone:2,ore:2,gem:2,ice:3,bone:1,column:1,bark:0,vein:2,glassy:1,crystal:1}[q.st]||0})}
