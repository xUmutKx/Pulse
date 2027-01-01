/* Coal & Bone: the hill. Made from a number, always the same for that number (GENV: never change what an old number makes, give new hills a new one). */
'use strict';
const GENV=2;
/** Hills of the first kind were 129 wide; a save made in one keeps it. */
const setGen=g=>{WW=g<2?129:257;MID=WW>>1};
/* kinds of cell */
const AIR=0,ROCK=1,HARD=2,BED=3,LOOSE=4,LAVA=5,WATER=6,GAS=7,BRICK=8,GLASS=9;
const SOLID=[0,1,1,1,1,0,0,0,1,1];
let W=null;
const cell=(x,y)=>y*WW+x,inW=(x,y)=>x>=0&&y>=0&&x<WW&&y<WH;
const tAt=(x,y)=>y<0?AIR:inW(x,y)?W.t[y*WW+x]:BED,solid=(x,y)=>SOLID[tAt(x,y)];
function makeWorld(seed,gen=GENV){setGen(gen);
  const r=RNG(seed),nA=Noise(seed^0x51),nB=Noise(seed^0xa2),nC=Noise(seed^0x3c3),n=WW*WH,t=new Uint8Array(n),o=new Uint8Array(n),b=new Uint8Array(n);
  const w={seed,gen,t,o,b,obj:[],at:new Map(),t0:null,o0:null,ver:1};
  // lands
  for(let y=0;y<WH;y++)for(let x=0;x<WW;x++){const i=cell(x,y),yy=y+nA.f(x*.045,y*.03,2)*11,sd=x-MID+nB.f(x*.03+9,y*.05,2)*7<0?-1:1;let q=0;for(let k=0;k<BIO.length;k++){const B=BIO[k];if(yy>=B.a&&(B.s===0||B.s===sd))q=k}b[i]=q;t[i]=ROCK}
  // hollows: long galleries in most lands, round halls in some
  for(let y=5;y<WH-4;y++)for(let x=1;x<WW-1;x++){const i=cell(x,y),k=BIO[b[i]].k,d=Math.abs(x-MID);if(d<3)continue;const v=Math.abs(nA.f(x*.055,y*.085+40,3)),h=nB.f(x*.06+70,y*.075,3),open={loam:.02,coal:.032,fungus:.055,ice:.04,candy:.05,bone:.06,sunken:.05,crystal:.055,lava:.05,clock:.035,storm:.05,star:.06,heart:.055}[k];
    if(v<open*Math.min(1,y/30)||h>(k==='fungus'||k==='crystal'||k==='star'?.34:.4)&&y>16)t[i]=AIR;
    else{const m=nC.f(x*.11,y*.11,2);if(m>.36)t[i]=HARD;else if(m<-.42&&y>8)t[i]=LOOSE}}
  // edges and floor
  for(let y=0;y<WH;y++){for(const x of[0,WW-1])t[cell(x,y)]=BED;if(h2(1,y,seed)<.5)t[cell(1,y)]=BED;if(h2(2,y,seed)<.5)t[cell(WW-2,y)]=BED}
  for(let x=0;x<WW;x++)for(let y=WH-3;y<WH;y++)if(y>WH-3||h2(x,y,seed)<.6)t[cell(x,y)]=BED;
  // liquids and gas lie in the hollows
  for(let y=6;y<WH-3;y++)for(let x=1;x<WW-1;x++){const i=cell(x,y);if(t[i]!==AIR)continue;const k=BIO[b[i]].k,q=nC.f(x*.05+33,y*.06,2);
    if(k==='lava'&&q>-.02||k==='heart'&&q>.24||k==='star'&&q>.42)t[i]=LAVA;else if(k==='sunken'&&q>-.16||k==='ice'&&q>.34||k==='candy'&&q>.4)t[i]=WATER;else if(k==='coal'&&q>.22||k==='fungus'&&q>.36)t[i]=GAS}
  // what hangs in the air comes to rest
  for(let p=0;p<3;p++)for(let y=WH-5;y>5;y--)for(let x=1;x<WW-1;x++){const i=cell(x,y);if((t[i]===LAVA||t[i]===WATER)&&t[i+WW]===AIR){let j=i;while(t[j+WW]===AIR)j+=WW;t[j]=t[i];t[i]=AIR}}
  // veins
  EL.forEach((e,ei)=>{e.b.forEach((B,bi)=>{const L=BIO[B],area=(L.z-L.a)*(gen<2?L.s?60:122:L.s?124:250),cnt=Math.round(area/1000*e.f*(bi?.38:1)*.58);for(let c=0;c<cnt;c++){let x=L.s<0?r.i(2,MID-3):L.s>0?r.i(MID+3,WW-3):r.i(2,WW-3),y=clamp(r.i(L.a,L.z-1),e.t>1&&L.a<20?16:2,WH-4);if(L.k==='loam'&&y<6&&r.c(.5))y+=8;let len=e.sh==='gem'||e.f<7?r.i(2,5):r.i(5,11);for(let k=0;k<len*2&&len>0;k++){if(inW(x,y)){const i=cell(x,y);if((t[i]===ROCK||t[i]===HARD||t[i]===LOOSE)&&b[i]===B&&!o[i]){o[i]=ei+1;if(t[i]===LOOSE)t[i]=ROCK;len--}}x+=r.i(-1,1);y+=r.i(-1,1);x=clamp(x,2,WW-3);y=clamp(y,1,WH-4)}}})});
  // rooms
  const room=(x0,y0,rw,rh,f)=>{if(x0<3||x0+rw>WW-3||x0<MID+4&&x0+rw>MID-4)return false;for(const q of w.obj)if(q.x>x0-3&&q.x<x0+rw+3&&q.y>y0-3&&q.y<y0+rh+3)return false;for(let y=y0;y<y0+rh;y++)for(let x=x0;x<x0+rw;x++){const i=cell(x,y),ed=x===x0||x===x0+rw-1||y===y0||y===y0+rh-1;o[i]=0;t[i]=ed?BRICK:AIR}const s=r.c(.5)?x0:x0+rw-1;t[cell(s,y0+rh-2)]=AIR;if(rh>4)t[cell(s,y0+rh-3)]=AIR;f(x0,y0,rw,rh);return true};
  const put=(k,x,y,q)=>{const ob={id:w.obj.length,k,x,y,...q};w.obj.push(ob);return ob};
  // each land has chests, cages with somebody in them, and old rooms with relics
  BIO.forEach((B,bi)=>{const n_=Math.round((B.z-B.a)*(B.s?1:2)/13*(gen<2?1:1.6));let made=0;for(let tr=0;tr<400&&made<n_;tr++){const rw=r.i(6,9),rh=r.i(4,6),x=B.s<0?r.i(4,MID-4-rw):B.s>0?r.i(MID+4,WW-4-rw):r.i(4,WW-4-rw),y=r.i(Math.max(B.a+3,9),B.z-rh-3);if(b[cell(x,y)]!==bi)continue;const kind=made%4===3?'cage':made%3===1?'relic':'chest';if(room(x,y,rw,rh,()=>{const fx=x+1+r.i(1,rw-4),fy=y+rh-2;if(kind==='cage')put('cage',fx,fy,{b:bi});else if(kind==='relic')put('relic',fx,fy,{b:bi});else put('chest',fx,fy,{b:bi,q:r.c(.18)?3:r.c(.3)?2:1});if(r.c(.5))put('chest',fx+1+(fx+1>=x+rw-1?-2:0),fy,{b:bi,q:1})}))made++}});
  // relics in the order they are found deeper and deeper
  const RL=w.obj.filter(q=>q.k==='relic').sort((a,c)=>a.y-c.y);RL.forEach((q,i)=>{if(i<RELIC.length)q.r=i;else{q.k='chest';q.q=3}});
  // the four seals
  const H=BIO[BI.heart];[[.16,.25],[.84,.3],[.24,.78],[.76,.82]].forEach(([fx,fy],i)=>{const cx=Math.round(WW*fx),cy=Math.round(lerp(H.a+6,H.z-10,fy));for(let y=-4;y<5;y++)for(let x=-5;x<6;x++)if(x*x/25+y*y/16<1&&inW(cx+x,cy+y)){t[cell(cx+x,cy+y)]=AIR;o[cell(cx+x,cy+y)]=0}for(let x=-2;x<3;x++)t[cell(cx+x,cy+3)]=BRICK;put('seal',cx,cy+2,{b:BI.heart,n:i})});
  // glowing things on walls and floors
  for(let y=4;y<WH-4;y++)for(let x=2;x<WW-2;x++){const i=cell(x,y);if(t[i]===AIR&&SOLID[t[i+WW]]&&h2(x,y,seed+5)<.13&&!w.obj.some(q=>q.y===y&&Math.abs(q.x-x)<1))w.at.set(i,1+Math.floor(h2(y,x,seed)*3))}
  // the shaft and the first gallery
  for(let y=0;y<5;y++)for(let x=MID-1;x<MID+2;x++){t[cell(x,y)]=AIR;o[cell(x,y)]=0}for(let x=MID-5;x<MID+6;x++){t[cell(x,3)]=AIR;t[cell(x,4)]=AIR;o[cell(x,3)]=o[cell(x,4)]=0;if(!o[cell(x,5)])t[cell(x,5)]=ROCK}
  for(const[x,y,s]of[[MID-6,4,'Cl'],[MID-7,4,'Cl'],[MID-7,3,'Cl'],[MID+6,4,'Fl'],[MID+7,4,'Fl'],[MID+7,5,'Fl'],[MID-8,5,'C'],[MID-9,5,'C']]){t[cell(x,y)]=ROCK;o[cell(x,y)]=EI[s]+1}
  for(let y=0;y<WH-3;y++){t[cell(MID,y)]=y<5?AIR:t[cell(MID,y)]}
  w.t0=t.slice();w.o0=o.slice();w.fog=new Uint8Array(n);w.lit=new Map();w.hurt=new Map();w.active=new Set();w.objAt=new Map();for(const q of w.obj)w.objAt.set(cell(q.x,q.y),q);
  return w}
/** The lift's shaft goes down to row d: three wide, clean. */
function cutShaft(d){for(let y=0;y<=Math.min(d,WH-5);y++)for(let x=MID-1;x<MID+2;x++){const i=cell(x,y);if(W.t[i]!==AIR||W.o[i]){W.t[i]=AIR;W.o[i]=0;touch(x,y)}}W.shaft=d}
const touch=(x,y)=>{W.ver++;tell('cell',x,y);for(const[a,b]of[[0,0],[1,0],[-1,0],[0,-1],[0,1]]){const q=tAt(x+a,y+b);if(q===LAVA||q===WATER||q===LOOSE||q===GAS)W.active.add(cell(x+a,y+b))}};
const setT=(x,y,v)=>{if(!inW(x,y))return;W.t[cell(x,y)]=v;touch(x,y)};
/** Hardness of a cell: 1..9, 99 never. */
function hard(x,y){const k=tAt(x,y);if(k===BED)return 99;const i=cell(x,y),B=BIO[W.b[i]].t,o=W.o[i];if(k===LOOSE&&!o)return 1;/* what fell behind him can always be cleared, with any pick */return o?Math.max(EL[o-1].t,k===HARD?B:0):k===GLASS?3:B}
/** How much work a cell is. */
function toil(x,y){const k=tAt(x,y),h=hard(x,y);return(k===HARD?2.1:k===LOOSE?.5:k===BRICK?1.5:1)*Math.pow(1.42,h-1)*(W.o[cell(x,y)]?1.35:1)}
/** Loose stone, lava and water move, a few cells at a time. */
let flowT=0;
function flow(dt){flowT+=dt;if(flowT<.13)return;flowT=0;if(!W.active.size)return;const L=[...W.active].sort((a,b)=>b-a).slice(0,260);for(const i of L){W.active.delete(i);const x=i%WW,y=i/WW|0,k=W.t[i];
    if(k===LOOSE){if(y+1<WH&&!SOLID[W.t[i+WW]]){const h=W.hurt.get(-i)||0;if(h<4){W.hurt.set(-i,h+1);W.active.add(i);if(h===0)tell('creak',x,y);continue}W.hurt.delete(-i);W.t[i]=W.t[i+WW]===AIR?AIR:W.t[i+WW];W.t[i+WW]=LOOSE;W.active.add(i+WW);touch(x,y);touch(x,y+1);tell('fall',x,y+1)}else W.hurt.delete(-i)}
    else if(k===LAVA||k===WATER){const go=j=>{W.t[j]=k;W.t[i]=AIR;const X=j%WW,Y=j/WW|0;touch(x,y);touch(X,Y);W.active.add(j)};const mix=j=>{const q=W.t[j];return(q===LAVA||q===WATER)&&q!==k};
      for(const j of[i+WW,i-1,i+1,i-WW])if(mix(j)){W.t[j]=GLASS;W.t[i]=AIR;touch(j%WW,j/WW|0);touch(x,y);tell('steam',x,y)}
      if(W.t[i]!==k)continue;if(x>=MID-1&&x<=MID+1&&y<=W.shaft){W.t[i]=AIR;touch(x,y);continue}
      if(W.t[i+WW]===AIR||W.t[i+WW]===GAS)go(i+WW);else{const s=h2(x,y,W.ver)<.5?-1:1;let ok=0;for(const d of[s,-s])for(let n=1;n<5&&!ok;n++){if(W.t[i+d*n]!==AIR)break;if(W.t[i+d*n+WW]===AIR){go(i+d);ok=1}}}}
  }}
/** What has changed since the hill was made: one bit for each opened cell, a list for the rest. */
function packWorld(){const n=WW*WH,d=new Uint8Array(n+7>>3),f=new Uint8Array(n+7>>3),x=[];for(let i=0;i<n;i++){if(W.fog[i])f[i>>3]|=1<<(i&7);if(W.t[i]!==W.t0[i]||W.o[i]!==W.o0[i]){if(W.t[i]===AIR)d[i>>3]|=1<<(i&7);else x.push(i,W.t[i],W.o[i])}}return{s:W.seed,g:W.gen,d:pk(d),f:pk(f),x,sh:W.shaft}}
function openWorld(q){W=makeWorld(q.s,q.g||1);const d=upk(q.d),f=upk(q.f),n=WW*WH;for(let i=0;i<n;i++){if(d[i>>3]>>(i&7)&1){W.t[i]=AIR;W.o[i]=0}if(f[i>>3]>>(i&7)&1)W.fog[i]=1}for(let i=0;i<(q.x||[]).length;i+=3){W.t[q.x[i]]=q.x[i+1];W.o[q.x[i]]=q.x[i+2]}W.shaft=q.sh||0;return W}
/** Bytes as text; rows of nothing are short. */
function pk(u){const o=[];for(let i=0;i<u.length;){const v=u[i];let n=1;if(v===0||v===255){while(n<255&&u[i+n]===v)n++;o.push(v,n)}else o.push(v);i+=n}let s='';for(let i=0;i<o.length;i+=3e4)s+=String.fromCharCode.apply(null,o.slice(i,i+3e4));return btoa(s)}
function upk(s){const b=atob(s),o=new Uint8Array(WW*WH+7>>3);let j=0;for(let i=0;i<b.length;i++){const v=b.charCodeAt(i);if(v===0||v===255){const n=b.charCodeAt(++i);o.fill(v,j,j+n);j+=n}else o[j++]=v}return o}
