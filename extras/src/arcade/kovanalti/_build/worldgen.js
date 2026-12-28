'use strict';
// Builds world.js: node worldgen.js [seed]. The region map, the rooms, the doors and gates, then each room's ground. Every room is
// explored with the real movement code (reach.js) and repaired until all its doors can be used with the abilities the player has by then.
const fs=require('fs'),path=require('path');const{T,CW,CH,SOLID}=require('../phys.js');const{Reach}=require('./reach.js');
let S=+(process.argv[2]||7);const rnd=()=>{S|=0;S=S+0x6D2B79F5|0;let t=Math.imul(S^S>>>15,1|S);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296};
const ri=(a,b)=>a+Math.floor(rnd()*(b-a+1)),pick=a=>a[Math.floor(rnd()*a.length)],shuf=a=>{for(let i=a.length;i>1;){const j=Math.floor(rnd()*i--);[a[i],a[j]]=[a[j],a[i]]}return a};
const GX=27,GY=16;
const REG=['winter','comb','archive','mould','loam','resin','thorn','queen','cistern'];
const AB={loam:'',comb:'',mould:'d',resin:'dc',cistern:'dca',thorn:'dca',winter:'dcaw',archive:'dcaw',queen:'dcawv'};
const AN={d:'dash',c:'claw',a:'auger',w:'wing',v:'veil'};const abil=s=>{const o={};for(const c of s)o[AN[c]]=1;return o};
// ---------- region map
function regionMap(){const wob=[];for(let i=0;i<9;i++)wob.push([(i%3)*9+4+rnd()*1.6-.8,Math.floor(i/3)*5.33+2.2+rnd()*1.2-.6]);
  const n1=[...Array(8)].map(()=>[rnd()*6,rnd()*6,rnd()*.5+.3]);const m=[];
  for(let y=0;y<GY;y++){m.push([]);for(let x=0;x<GX;x++){let b=-1,bd=1e9;for(let i=0;i<9;i++){const dx=(x-wob[i][0])/1.65,dy=y-wob[i][1];let d=Math.hypot(dx,dy);d+=Math.sin(x*n1[i%8][2]+n1[i%8][0])*.35+Math.sin(y*1.1+n1[(i+3)%8][1])*.3;if(d<bd){bd=d;b=i}}m[y].push(bd>4.3?-1:b)}}return m}
function flood(cells){const k=new Set(cells.map(c=>c+''));const s=[cells[0]+''],v=new Set(s);while(s.length){const[x,y]=s.pop().split(',').map(Number);for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const n=(x+a)+','+(y+b);if(k.has(n)&&!v.has(n)){v.add(n);s.push(n)}}}return v.size===k.size}
// ---------- rooms in a region
const SHAPES=[[2,1,9],[3,1,5],[1,2,5],[2,2,7],[1,3,3],[3,2,4],[2,3,2],[1,1,2],[4,1,2]];
function partition(cells,reg){const free=new Set(cells.map(c=>c+'')),rooms=[];const order=shuf(cells.slice());
  for(const[x,y]of order.sort((a,b)=>a[1]-b[1]||a[0]-b[0])){if(!free.has(x+','+y))continue;
    const fit=[];for(const[w,h,q]of SHAPES){let ok=1;for(let j=0;j<h&&ok;j++)for(let i=0;i<w;i++)if(!free.has((x+i)+','+(y+j))){ok=0;break}if(ok)for(let k=0;k<q;k++)fit.push([w,h])}
    const[w,h]=pick(fit);for(let j=0;j<h;j++)for(let i=0;i<w;i++)free.delete((x+i)+','+(y+j));rooms.push({reg,x,y,w,h,links:[]})}
  return rooms}
function adj(a,b){ // shared edge: {o:'h'|'v', first room is left/top, at: list of world cells}
  if(a.x+a.w===b.x||b.x+b.w===a.x){const L=a.x<b.x?a:b,R=L===a?b:a;const c=[];for(let y=Math.max(a.y,b.y);y<Math.min(a.y+a.h,b.y+b.h);y++)c.push(y);if(c.length)return{o:'h',a:L,b:R,c}}
  if(a.y+a.h===b.y||b.y+b.h===a.y){const U=a.y<b.y?a:b,D=U===a?b:a;const c=[];for(let x=Math.max(a.x,b.x);x<Math.min(a.x+a.w,b.x+b.w);x++)c.push(x);if(c.length)return{o:'v',a:U,b:D,c}}
  return null}
const connected=(rs,ok)=>{if(!rs.length)return true;const v=new Set([rs[0]]),s=[rs[0]];while(s.length){const r=s.pop();for(const q of rs)if(!v.has(q)&&ok(r,q)){v.add(q);s.push(q)}}return v.size===rs.length};
const BOSS={loam:['pill','mole'],comb:['drones','chandler'],mould:['puff'],resin:['drip','amber'],cistern:['spider','dragon'],archive:['registrar'],thorn:['mantis'],winter:['cluster'],queen:['guard','queen']};
const INTER=[['loam','comb','h|v',''],['loam','mould','h','d'],['loam','resin','h','c'],['resin','cistern','v','a'],['comb','archive','h','w'],['comb','winter','h','w'],['mould','thorn','v','a'],['thorn','queen','h','v'],['cistern','queen','h','v']];
function tryWorld(){
  const m=regionMap(),by={};REG.forEach((r,i)=>{by[r]=[];for(let y=0;y<GY;y++)for(let x=0;x<GX;x++)if(m[y][x]===i)by[r].push([x,y]);});
  for(const r of REG)if(by[r].length<36||!flood(by[r]))return'reg '+r+by[r].length;
  const all=[];const R={};
  for(const r of REG){R[r]=null;
    for(let k=0;k<260&&!R[r];k++){const rs=partition(by[r],r);const tr=[];const used=new Set();let bad=0;
      const nb=(a)=>rs.filter(b=>b!==a&&adj(a,b));
      for(const bs of BOSS[r]){const c=[];for(const B of rs)if(B.h===1&&B.w>=2&&B.w<=3&&!used.has(B))for(const L of rs)if(L!==B&&!used.has(L)&&L.w*L.h<=(bs==='queen'?3:4)){const e=adj(B,L);if(e&&e.o==='h')for(const Q of rs)if(Q!==B&&Q!==L&&!used.has(Q)){const f=adj(B,Q);if(f&&f.o==='h')c.push([B,L,Q])}}
        shuf(c);let got=0;for(const[B,L,Q]of c){if(bs==='queen'&&!(L.w<=2&&L.h===1))continue;
            if(tr.some(t=>t.Q===B||t.Q===L))continue;const u=new Set([...used,B,L]);if(u.has(Q))continue;const rest=rs.filter(x=>!u.has(x));if(!connected(rest,adj))continue;
            if(bs==='pill'){ // the way up to the comb is behind it
              if(!by.comb.some(([x,y])=>adj(L,{x,y,w:1,h:1})))continue}
            tr.push({bs,B,L,Q});used.add(B);used.add(L);got=1;break}
        if(!got){bad=1;break}}
      if(!bad){R[r]={rs,tr,used}}}
    if(!R[r])return'boss '+r}
  // links between regions
  const links=[];const link=(a,b,gate,from,x)=>{const e=adj(a,b);const l={o:e.o,a:e.a,b:e.b,c:pick(e.c),gate,from:from||null,...x};links.push(l);a.links.push(l);b.links.push(l);return l};
  for(const[p,q,o,g]of INTER){const c=[];for(const a of R[p].rs)for(const b of R[q].rs){const e=adj(a,b);if(!e||!o.includes(e.o))continue;
      if(R[q].used.has(b))continue;if(p==='loam'&&q==='comb'){if(a!==R.loam.tr[0].L)continue}else if(R[p].used.has(a))continue;
      if(e.o==='v'&&e.a.reg!==p)continue; // auger gates go down
      if(a.links.length>1||b.links.length>1)continue;c.push([a,b])}
    if(!c.length)return'inter '+p+q;const[a,b]=pick(c);link(a,b,g,a)
    if(!R[q].entry)R[q].entry=b}
  // the start: a loam room with room to walk
  const sc=R.loam.rs.filter(r=>!R.loam.used.has(r)&&r.h===1&&r.w>=2&&r.links.length===0);if(!sc.length)return'start';R.loam.entry=pick(sc);R.loam.entry.start=1;
  // a tree in each region, then loops, then closed leaves
  for(const r of REG){const{rs,tr,used,entry}=R[r];for(const t of tr){t.B.boss=t.bs;t.L.after=t.bs;link(t.Q,t.B,'',null,{boss:1});link(t.B,t.L,'',null,{boss:1})}
    const rest=rs.filter(x=>!used.has(x));const dep=new Map([[entry,0]]);const fr=[entry];entry.depth=0;
    while(dep.size<rest.length){const a=rnd()<.62?fr[fr.length-1]:pick(fr);const c=rest.filter(b=>!dep.has(b)&&adj(a,b));
      if(!c.length||a.links.length>4){if(c.length&&fr.length===1);else{const i=fr.indexOf(a);fr.splice(i,1);if(!fr.length)return'tree '+r;continue}}
      const hs=c.filter(b=>adj(a,b).o==='h');const b=hs.length&&rnd()<.55?pick(hs):pick(c);dep.set(b,dep.get(a)+1);b.depth=dep.get(b);b.par=a;link(a,b,'',null,{tree:1});fr.push(b)}
    for(const t of tr){t.B.depth=t.Q.depth+1;t.L.depth=t.Q.depth+2}
    let n=0;for(const a of shuf(rest.slice()))for(const b of rest)if(a!==b&&n<4&&a.links.length<4&&b.links.length<4&&!a.links.some(l=>l.a===b||l.b===b)&&adj(a,b)&&Math.abs(a.depth-b.depth)!==1&&rest.indexOf(a)<rest.indexOf(b)){const dd=Math.abs(a.depth-b.depth);const deep=a.depth>b.depth?a:b;link(a,b,dd>=3&&adj(a,b).o==='h'?'L':'',deep);n++}
    // closed leaves: one link, not on anyone's way
    const need=shuf('dcaw'.split('').filter(c=>!AB[r].includes(c)));if(AB[r].includes('w')&&r!=='queen')need.push('v');need.push('b','b');
    for(const b of shuf(rest.slice())){if(!need.length)break;if(b===entry||b.links.length!==1||tr.some(t=>t.Q===b)||b.w*b.h>4)continue;const l=b.links[0];if(!l.tree||l.gate)continue;
      const from=l.a===b?l.b:l.a;const ok=need.findIndex(g=>g==='a'?(l.o==='v'&&l.b===b):l.o==='h');if(ok<0)continue;if(from.links.filter(x=>x.gate&&x.from===from).length>1)continue;
      l.gate=need[ok];l.from=from;b.closed=need[ok];need.splice(ok,1)}
  }
  for(const r of REG)all.push(...R[r].rs);all.forEach((r,i)=>r.id=i);
  // where the hero stands in what order
  return{m,rooms:all,links,R}}
// ---------- the ground of a room
const dirOf=(r,l)=>l.o==='h'?(l.a===r?'R':'L'):(l.a===r?'D':'U');
function hiOf(l){return l.hi}
function build(r){r.links.sort((a,b)=>a.o==='h'?b.o==='h'?0:-1:b.o==='h'?1:0);
  const W=r.w*CW,H=r.h*CH,g=[...Array(H)].map(()=>Array(W).fill('.')),K=[...Array(H)].map(()=>new Uint8Array(W));
  const set=(x,y,c)=>{if(x>=0&&y>=0&&x<W&&y<H&&!K[y][x])g[y][x]=c},lock=(x0,y0,x1,y1)=>{for(let y=Math.max(0,y0);y<=Math.min(H-1,y1);y++)for(let x=Math.max(0,x0);x<=Math.min(W-1,x1);x++)K[y][x]=1};
  const box=(x0,y0,x1,y1,c)=>{for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++)set(x,y,c)};
  const reg=r.reg,quiet=r.boss||r.quiet;
  let c=ri(2,4),f=3,wl=2,wr=2;
  const doors=r.links.map(l=>{const s=dirOf(r,l);const d={s,l,to:l.a===r?l.b:l.a};if(l.o==='h'){d.y=l.sill-r.y*CH}else{d.x=l.col-r.x*CW}return d});
  if(r.boss){ // an arena: thick walls, flat floor
    const aw=30,x0=Math.floor((W-aw)/2);box(0,0,W-1,H-1,'#');box(x0,2,x0+aw-1,H-4,'.');
    for(let x=x0;x<x0+aw;x++){const k=Math.abs(x-x0-aw/2+.5)/(aw/2);if(k>.72){set(x,2,'#');if(k>.86)set(x,3,'#')}}
    for(const d of doors){const a=d.s==='L'?0:x0+aw-1,b=d.s==='L'?x0:W-1;box(a,d.y-4,b,d.y-1,'.');const gx=d.s==='L'?x0-1:x0+aw;for(let y=d.y-4;y<d.y;y++)set(gx,y,'G')}
    r.arena=[x0,x0+aw];
    // antechambers before the arena
    for(const d of doors){const w=x0-3;if(w>=5){const a=d.s==='L'?2:W-3-w+2,b=d.s==='L'?w:W-3;box(a,d.y-ri(5,7),b,d.y-1,'.')}}
    lock(0,0,W-1,H-1);r.solidArena=1;return finish()}
  // shell
  for(let x=0;x<W;x++){if(rnd()<.3)c=Math.max(2,Math.min(r.h===1?4:5,c+ri(-1,1)));box(x,0,x,c-1,'#')}
  let hold=ri(3,6);for(let x=0;x<W;x++){if(--hold<0){f=Math.max(3,Math.min(quiet?3:r.h===1?5:6,f+pick([-2,-1,-1,1,1,2])));if(quiet)f=3;hold=ri(4,9)}box(x,H-f,x,H-1,'#')}
  for(let y=0;y<H;y++){if(rnd()<.35)wl=Math.max(2,Math.min(4,wl+ri(-1,1)));if(rnd()<.35)wr=Math.max(2,Math.min(4,wr+ri(-1,1)));box(0,y,wl-1,y,'#');box(W-wr,y,W-1,y,'#')}
  // shelves between stacked cells
  for(let k=1;k<r.h;k++){const y=k*CH-3;for(let i=0;i<r.w;i++){const q=rnd();if(r.w===1){const left=(k+(r.id&1))%2;const n=ri(8,12);if(left)box(2,y,2+n,y+1,'#');else box(W-3-n,y,W-3,y+1,'#')}
      else if(q<.8){const n=ri(9,17),a=i*CW+ri(0,CW-n);box(a,y,a+n,y+ri(1,2),'#')}}}
  // lumps of rock in the air
  if(!quiet&&!r.plain)for(let k=0;k<r.w*r.h*1.6;k++){const n=ri(3,6),x=ri(4,W-5-n),y=ri(5,H-8);let ok=1;for(let j=y-3;j<=y+4&&ok;j++)for(let i=x-2;i<=x+n+1;i++)if(g[j]&&g[j][i]!=='.'){ok=0;break}if(ok){box(x,y,x+n-1,y,'#');if(n>3)box(x+1,y+1,x+n-2,y+1,'#')}}
  // steps in the empty air
  if(r.plain){for(let y=H-6,row=0;y>4;y-=3,row++)for(let x=3+(row%2)*4;x<W-6;x+=8)box(x,y,x+3,y,'-')}
  else if(!quiet||r.h>1)for(let y=5+ri(0,1);y<H-6;y+=4)for(let x=4+ri(0,3);x<W-8;x+=ri(6,9)){if(rnd()<.35)continue;const n=ri(3,5),yy=y+ri(-1,1);let ok=1;for(let j=yy-3;j<=yy+3&&ok;j++)for(let i=x-2;i<=x+n+1;i++)if(!g[j]||g[j][i]!=='.'){ok=0;break}
    if(!ok)continue;const q=rnd();if(q<.3){box(x,yy,x+n-1,yy,'#');if(n>3&&q<.2)box(x+1,yy+1,x+n-2,yy+1,'#')}else box(x,yy,x+n-1,yy,reg==='archive'&&q<.55?'c':'-')}
  // doors and what bars them
  const gated=[];
  for(const d of doors){const l=d.l,mine=l.gate&&l.from===r&&l.gate!=='L';
    if(l.o==='h'){const y=d.y,s=d.s==='L'?1:-1,x0=d.s==='L'?0:W-1,X=k=>x0+s*k;const bx=(a,y0,b,y1,ch)=>box(Math.min(X(a),X(b)),y0,Math.max(X(a),X(b)),y1,ch);
      const lk=(a,y0,b,y1)=>lock(Math.min(X(a),X(b)),y0,Math.max(X(a),X(b)),y1);
      if(mine&&(l.gate==='c'||l.gate==='w')){ // a sealed chimney: in at the foot, the door five and a half tiles up
        const fl=y+6,m=l.gate==='w'?'h':'#';bx(0,fl,12,Math.min(H-1,fl+3),'#');bx(3,y-5,8,fl-1,'.');bx(0,y-5,2,fl-1,'#');for(let j=y;j<fl;j++)bx(2,j,2,j,m);bx(0,y-4,2,y-1,'.');bx(9,Math.max(0,y-7),10,fl-5,'#');for(let j=y-4;j<fl-4;j++)bx(9,j,9,j,m);bx(3,Math.max(0,y-7),8,y-6,'#');bx(9,fl-4,12,fl-1,'.');bx(11,fl-6,12,fl-1,'.');
        lk(0,Math.max(0,y-7),10,Math.min(H-1,fl+3));lk(11,fl-4,12,fl+1);d.g=1}
      else if(mine&&l.gate==='d'){bx(0,y,16,Math.min(H-1,y+2),'#');bx(0,Math.max(0,y-7),16,y-5,'#');bx(0,y-4,16,y-1,'.');bx(5,y,11,y+0,'.');bx(5,y+1,11,y+1,'^');bx(5,y+2,11,y+2,'#');bx(3,y-4,13,y-4,'#');lk(0,Math.max(0,y-7),14,Math.min(H-1,y+2));d.g=1}
      else{const n=ri(4,7);bx(0,y,n,Math.min(H-1,y+(y>H-4?2:1)),'#');bx(0,y-4,n,y-1,'.');
        if(mine&&l.gate==='v')bx(2,y-4,2,y-1,'v');if(mine&&l.gate==='b')bx(1,y-4,2,y-1,'b');if(l.gate==='L')bx(2,y-4,2,y-1,'L');
        bx(0,Math.max(0,y-6),2,y-5,'#');lk(0,Math.max(0,y-6),3,Math.min(H-1,y+1))}}
    else{const x=d.x;if(d.s==='D'){box(x-5,H-3,x+8,H-1,'#');box(x-5,H-8,x+8,H-4,'.');box(x,H-3,x+3,H-1,'.');if(mine&&l.gate==='a'){box(x,H-3,x+3,H-2,'s')}lock(x-4,H-4,x+7,H-1)}
      else{box(x-1,0,x+4,2,'#');box(x,0,x+3,6,'.');lock(x-1,0,x+4,2)}}}
  // the region's own ground
  const top=(x,y)=>g[y]&&g[y][x]==='#'&&!K[y][x]&&y>0&&g[y-1][x]==='.'&&!K[y-1][x];
  const runs=[];for(let y=4;y<H;y++){let a=-1;for(let x=2;x<W-1;x++){const t=x<W-2&&top(x,y);if(t&&a<0)a=x;if(!t&&a>=0){if(x-a>=3)runs.push([a,x-1,y]);a=-1}}}
  shuf(runs);let nq=quiet||r.plain?0:Math.round(r.w*r.h*1.1+.5);
  for(const[a,b,y]of runs){if(nq<=0)break;const n=b-a+1;if(n<6)continue;const k=ri(3,Math.min(n-3,reg==='thorn'?6:5)),x=ri(a+1,b-k);
    const pit=(ch,dp)=>{for(let i=x;i<x+k;i++)for(let j=0;j<dp;j++)if(!g[y+j]||g[y+j][i]!=='#'||K[y+j][i]||y+j>=H-1)return 0;for(let i=x;i<x+k;i++)for(let j=0;j<dp;j++)g[y+j][i]=ch==='^'?(j===dp-1?'^':'.'):ch;return 1};
    let ok=0;const q=rnd();
    if(reg==='mould'&&q<.55){const kk=ri(2,3);for(let i=x;i<x+kk;i++)g[y][i]='m';ok=1}
    else if(reg==='resin'&&q<.55){for(let i=x;i<x+k;i++)g[y][i]='t';ok=1}
    else if(reg==='cistern'&&q<.7)ok=pit('w',2);
    else if(reg==='winter'&&q<.65){for(let i=a;i<=b;i++)g[y][i]='i';ok=1}
    else if(q<(reg==='thorn'?1:reg==='comb'?.45:.75)&&y+2<H)ok=pit('^',2);
    nq-=ok?1:.4}
  if(!r.plain&&(reg==='thorn'||reg==='winter'||reg==='archive'))for(let k=0;k<r.w*r.h*1.5;k++){const x=ri(5,W-8),n=ri(2,4);for(let y=2;y<H-6;y++)if(g[y][x]==='.'){let ok=1;for(let i=x;i<x+n;i++)if(g[y][i]!=='.'||g[y-1][i]!=='#'||K[y][i]||K[y-1][i])ok=0;if(ok&&rnd()<.6)for(let i=x;i<x+n;i++)g[y][i]='^';break}}
  return finish();
  function finish(){ // the rim is rock except where a door goes through it
    const inX=(x,s)=>doors.some(d=>d.s===s&&x>=d.x&&x<=d.x+3),inY=(y,s)=>doors.some(d=>d.s===s&&y>=d.y-4&&y<d.y);
    for(let x=0;x<W;x++){if(!inX(x,'U')&&g[0][x]==='.')g[0][x]='#';if(!inX(x,'D')&&g[H-1][x]==='.')g[H-1][x]='#'}
    for(let y=0;y<H;y++){if(!inY(y,'L')&&g[y][0]==='.')g[y][0]='#';if(!inY(y,'R')&&g[y][W-1]==='.')g[y][W-1]='#'}
    r.g=g;r.K=K;r.doors=doors;return r}
}
// where the hero appears when he comes in by a door
function spawn(r,d){const W=r.w*CW,H=r.h*CH;if(d.s==='L')return[1.4*T,d.y*T-.01];if(d.s==='R')return[(W-1.4)*T,d.y*T-.01];if(d.s==='U')return[(d.x+2)*T,1.6*T];
  return[(d.x-2)*T,(H-3)*T-.01]}
const doorOf=(r,e)=>r.doors.find(d=>d.s===e.s&&(d.s==='L'||d.s==='R'?e.ty>=d.y-5&&e.ty<=d.y:e.tx>=d.x-1&&e.tx<=d.x+4));
// a latched door is open from its own side (and when entered through), shut from the other
function grid(r,open){const g=r.g.map(a=>a.slice());for(const d of r.doors)if(d.l.gate==='L'){const free=open||d.l.from===r,x=d.s==='L'?2:r.w*CW-3;for(let y=d.y-4;y<d.y;y++)g[y][x]=free?'.':'#'}return g.map(a=>a.join(''))}
function explore(r,A,from,stop,lite,open){const R=new Reach(grid(r,open),A,{},lite);for(const d of from)R.from(...spawn(r,d),stop);return R}
function goal(r,d){const W=r.w*CW,H=r.h*CH;if(d.s==='L')return[2.5,d.y];if(d.s==='R')return[W-2.5,d.y];if(d.s==='U')return[d.x+2,4];return[d.x+2,H-3]}
function mend(r,reach,gx,gy){ // one step of platform from the nearest spot we can stand on toward the goal
  const g=r.g,K=r.K,W=g[0].length,H=g.length;let best=null;const tried=r.tried||(r.tried=new Set());
  for(const n of reach.nodes.values()){if(n.c)continue;const x=n.x/T,y=Math.round((n.y+.02)/T);const d=Math.abs(x-gx)*.8+Math.abs(y-gy)*(y>gy?1.5:1);const k=Math.round(x)+'_'+y+'>'+gx+gy;const pen=(tried.get?0:0)+(r.cnt&&r.cnt[k]||0)*4;if(!best||d+pen<best.d)best={d:d+pen,x,y,k}}
  if(!best)return 0;r.cnt=r.cnt||{};r.cnt[best.k]=(r.cnt[best.k]||0)+1;
  const dx=gx-best.x,dy=gy-best.y,s=Math.sign(dx)||pick([-1,1]);
  const n=ri(3,4);let y=best.y+(dy<0?-Math.min(3,Math.max(2,-dy)):dy>2?ri(1,3):0),off=Math.min(Math.abs(dx),ri(2,4));if(rnd()<.25&&dy<-2)off=-ri(1,3);
  let x=Math.round(best.x+s*off-(s<0?n-1:0));x=Math.max(2,Math.min(W-2-n,x));y=Math.max(3,Math.min(H-2,y));
  const ch=r.reg==='archive'&&rnd()<.35?'c':'-';
  if(g[y].slice(x,x+n).every(c=>c==='#')){ // in rock: cut a way
    for(let j=y-3;j<y;j++)for(let i=x;i<x+n;i++)if(g[j]&&!K[j][i]&&j>1&&i>1&&i<W-2)g[j][i]='.';return 1}
  let put=0;for(let i=x;i<x+n;i++){for(let j=y-3;j<y;j++)if(g[j]&&!K[j][i]&&j>2&&i>1&&i<W-2&&g[j][i]!=='.'&&g[j][i]!=='-'&&g[j][i]!=='c')g[j][i]='.';
    if(!K[y][i]&&(g[y][i]==='.'||g[y][i]==='^')){g[y][i]=ch;put=1}}
  return 1}
function solveRoom(r){const A=abil(r.ab);
  // the doors that must be usable among themselves; one behind a stronger gate only has to refuse the weak
  const weak=d=>d.l.gate&&d.l.from===r&&'dcawv'.includes(d.l.gate)&&!r.ab.includes(d.l.gate);
  const free=r.doors.filter(d=>!weak(d));
  const want=(d,from)=>d!==from&&!(d.l.gate==='L'&&d.l.from!==r);
  for(let it=0;it<70;it++){let bad=null;
    for(const f of free){const late=f.l.gate==='L'&&f.l.from!==r;const tg=free.length===1?[f]:free.filter(d=>want(d,f));
      const R=explore(r,A,[f],q=>tg.every(d=>q.exits.some(e=>doorOf(r,e)===d)),1,late);const miss=tg.filter(d=>!R.exits.some(e=>doorOf(r,e)===d));if(R.exits.some(e=>!doorOf(r,e)))return'leak';if(miss.length){bad=[R,miss[0]];break}}
    if(!bad){ // gates: refuse without, let through with the ability, and back again
      for(const d of r.doors)if(weak(d)){const f=free.length?free[0]:null;if(!f)return'nofree';
        const R0=explore(r,A,free);if(R0.exits.some(e=>doorOf(r,e)===d))return'gate open '+d.l.gate;
        const A2=abil(r.ab+(d.l.gate));const go=(from,to)=>{const R=explore(r,A2,[from],q=>q.exits.some(e=>doorOf(r,e)===to),1);return R.exits.some(e=>doorOf(r,e)===to)?0:R};
        let R=go(f,d);if(R){bad=[R,d,1];break}R=go(d,f);if(R){bad=[R,f,1];break}}}
    if(!bad){r.reach=explore(r,A,free,null,1);return''}
    let[R,d,gt]=bad;let[gx,gy]=goal(r,d);if(gt&&weak(d)&&(d.l.gate==='c'||d.l.gate==='w')){gx=d.s==='L'?12:r.w*CW-12;gy=d.y+6}
    if(gt&&weak(d)&&d.l.gate==='d'){gx=d.s==='L'?15:r.w*CW-15;gy=d.y}
    if(!mend(r,R,gx,gy))return'nomend'}
  return'open'}
// ---------- all together
function world(){let w,why={};for(let k=0;k<4000;k++){w=tryWorld();if(typeof w==='object')break;why[w.replace(/\d+/,'')]=(why[w.replace(/\d+/,'')]||0)+1}
  if(typeof w!=='object'){console.log(why);process.exit(1)}
  for(const l of w.links)if(l.o==='h'){const L=l.gate;const bossy=l.a.boss||l.b.boss;
      const base=l.c*CH;if((L==='c'||L==='w'))l.sill=base+CH-3-6+0;else l.sill=base+CH-3-(bossy||L==='d'?0:rnd()<.3?ri(1,4):0)}
  for(const l of w.links)if(l.o==='v'){let lo=6,hi=14;for(const r of[l.a,l.b]){for(const q of r.links)if(q.from===r&&'cwd'.includes(q.gate||'x')){const n=q.gate==='d'?17:14;if(q.a===r){if(l.c===r.x+r.w-1)hi=Math.min(hi,20-n)}else if(l.c===r.x)lo=Math.max(lo,n)}}
      if(lo>hi)hi=lo<=17&&hi>=14?lo+1:hi;if(lo>hi)return world();let k=0;do l.col=l.c*CW+ri(lo,hi);while(k++<40&&[l.a,l.b].some(r=>r.links.some(q=>q!==l&&q.o==='v'&&q.col!==undefined&&Math.abs(q.col-l.col)<6)));if(k>40)return world()}
  for(const r of w.rooms)for(const o of['a','b']){const q=r.links.filter(l=>l[o]===r&&l.o==='h');if(new Set(q.map(l=>l.c)).size<q.length)return world()}
  const tn=w.rooms.filter(r=>r.reg==='comb'&&!r.boss&&!r.after&&!r.closed&&r.depth<=2).sort((a,b)=>b.w*b.h-a.w*a.h)[0];tn.town=1;tn.quiet=1;
  for(const r of w.rooms){r.ab=AB[r.reg];if(r.closed&&'dcawv'.includes(r.closed)&&!r.ab.includes(r.closed))r.ab+=r.closed;if(r.start)r.quiet=0}
  return w}
const doorsOf=r=>r.links.map(l=>{const s=dirOf(r,l),d={s,l,to:l.a===r?l.b:l.a};if(l.o==='h')d.y=l.sill-r.y*CH;else d.x=l.col-r.x*CW;return d});
module.exports={world,build,solveRoom,setSeed:v=>{S=v},doorsOf};
if(require.main===module){
  const seed=S,t0=Date.now(),w=world(),part=process.argv[3],N=4;
  if(part!==undefined){ // one of the helpers: its share of the rooms
    const res=[],C=path.join(require('os').tmpdir(),'kovan-rooms');fs.mkdirSync(C,{recursive:true});
    for(const r of w.rooms)if(r.id%N===+part){const f=path.join(C,seed+'_'+r.id+'.json');if(fs.existsSync(f)){res.push(JSON.parse(fs.readFileSync(f)));continue}
      let e='x',k=0;const t1=Date.now();for(;k<90&&e;k++){S=seed*7919+r.id*104729+k*31;r.cnt=null;r.plain=k>=2;build(r);e=solveRoom(r);if(k>=8)break}
      console.log('  room',r.id,r.reg,r.w+'x'+r.h,e?'FAIL':'ok','tries',k,Math.round((Date.now()-t1)/1000)+'s');
      if(!e)fs.writeFileSync(f,JSON.stringify({id:r.id,e,g:r.g,nodes:[...r.reach.nodes.values()]}));
      if(e)console.log('room',r.id,r.reg,r.w+'x'+r.h,r.boss||'',r.links.map(l=>dirOf(r,l)+l.gate+(l.from===r?'!':'')).join(' '),e);res.push({id:r.id,e,g:r.g,nodes:e?[]:[...r.reach.nodes.values()]})}
    process.send(res,()=>process.exit(0))}
  else{const cnt={};w.rooms.forEach(r=>cnt[r.reg]=(cnt[r.reg]||0)+1);console.log('rooms',w.rooms.length,JSON.stringify(cnt),'links',w.links.length);
    let left=N,fails=0;for(let k=0;k<N;k++)require('child_process').fork(__filename,[seed,k]).on('message',res=>{for(const q of res){const r=w.rooms[q.id];r.g=q.g;r.reach={nodes:new Map(q.nodes.map((n,i)=>[i,n]))};if(q.e)fails++}
      if(!--left){console.log('fails',fails,Math.round((Date.now()-t0)/1000)+'s');if(fails)process.exit(1);
        for(const r of w.rooms){r.doors=doorsOf(r);if(r.boss){const W=r.w*CW,x0=Math.floor((W-30)/2);r.arena=[x0,x0+30]}}
        S=seed+99;require('./place.js').place(w,{rnd,ri,pick,shuf,dirOf,spawn,CW,CH,T,SOLID,AB})}})}}
