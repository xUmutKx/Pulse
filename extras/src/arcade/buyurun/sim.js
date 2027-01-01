'use strict';
/* The house and who is in it: a floor of cells, rooms with one door each, visitors who queue, workers who go where they are needed. Draws nothing. */
const W=30,D=20,H=23,NC=W*H,X0=6,Z0=8,ci=(x,z)=>x+z*W,cx=c=>c%W-W/2+.5,cz=c=>(c/W|0)-14,cellAt=(x,z)=>{const i=Math.floor(x+W/2),j=Math.round(z+14);return i<0||j<0||i>=W||j>=H?-1:ci(i,j)};
const GATE=[14,15],DAYLEN=90;
let S=null,own=new Int16Array(NC),sol=new Uint8Array(NC),flat=new Uint8Array(NC),wl=new Uint8Array(NC),calm=new Float32Array(NC),doors=new Set(),fields=new Map(),people=[],litter=[],pops=[],gen=0;
/* Every hospital keeps its own house in the book; the stars of all of them open new rooms. */
let reg='town',book={v:2,at:'town',r:{}};const total=()=>Object.keys(REGS).reduce((a,k)=>a+(k===reg&&S?S.star:book.r[k]?.star||0),0),unlocked=q=>(q.star||0)<=total()||!!q.cures&&RG().ills.flat().includes(q.cures);const RG=()=>REGS[reg];
const fresh=()=>({v:1,g:2,money:RG().money,rep:40,day:1,tm:0,cured:0,lost:0,star:0,open:0,id:1,rooms:[],staff:[],ill:{},spent:0,got:0,look:0});
const ek=(a,b)=>a<b?a*1000+b:b*1000+a,near=(a,b)=>{const d=Math.abs(a-b);return d===W||d===1&&(a/W|0)===(b/W|0)};
const pass=(a,b)=>!sol[b]&&near(a,b)&&(own[a]===own[b]||doors.has(ek(a,b)));
/* A room can be made wider [ex] and deeper [ez] than its plan: bare floor is let in before the wall with the door. */
const PL={};const planR=r=>{const q=ROOMS[r.k],ex=r.ex||0,ez=r.ez||0;if(!ex&&!ez)return q;const y=r.k+ex+'.'+ez;if(PL[y])return PL[y];const rows=q.rows.map(s=>s+'.'.repeat(ex)),l=rows.pop();for(let i=0;i<ez;i++)rows.push('.'.repeat(q.w+ex));rows.push(l);return PL[y]={...q,rows,w:q.w+ex,d:q.d+ez,put:q.put.map(([m,x,z,a])=>[m,x,z===q.d-1?z+ez:z,a])}};
const costOf=r=>{const q=ROOMS[r.k],p=planR(r);return q.c+(p.w*p.d-q.w*q.d)*60};
/** A cell of a room's plan, turned [r] quarter turns, on the floor. */
function spot(r,lx,lz){const q=planR(r),w=q.w,d=q.d;let x,z;switch(r.r&3){case 0:x=lx;z=lz;break;case 1:x=lz;z=w-1-lx;break;case 2:x=w-1-lx;z=d-1-lz;break;default:x=d-1-lz;z=lx}return ci(r.x+x,r.z+z)}
const sizeOf=r=>{const q=planR(r);return r.r&1?[q.d,q.w]:[q.w,q.d]},midOf=r=>{const[w,d]=sizeOf(r);return[r.x+w/2-W/2,r.z+d/2-14.5]};
const cellsOf=r=>{const o=[],[w,d]=sizeOf(r);for(let z=0;z<d;z++)for(let x=0;x<w;x++)o.push(ci(r.x+x,r.z+z));return o};
const STEPS=[W,1,-W,-1];
function dress(r){const q=planR(r);r.S=r.V=-1;if(q.thing){r.in=ci(r.x,r.z);return r}q.rows.forEach((s,z)=>[...s].forEach((c,x)=>{const p=spot(r,x,z);if(c==='S')r.S=p;if(c==='V')r.V=p}));if(q.open){r.out=r.V;return r}r.in=spot(r,q.dr,q.d-1);r.out=r.in+STEPS[r.r&3];return r}
const plots=()=>[[X0,Z0,18,12],...RG().land.map(k=>LAND[k])],owned=c=>own[c]!==-2;
function lay(){gen++;own.fill(-2);sol.fill(1);flat.fill(0);wl.fill(0);doors.clear();fields.clear();for(const[x,z,w,d]of plots())for(let j=z;j<z+d+(z+d===D?H-D:0);j++)for(let i=x;i<x+w;i++){own[ci(i,j)]=j<D?0:-1;sol[ci(i,j)]=0}for(const g of GATE)doors.add(ek(ci(g,D-1),ci(g,D)));
  for(const r of S.rooms){dress(r);const q=planR(r);if(q.flat){flat[r.in]=1;continue}if(q.wall){wl[r.in]|=1<<(r.r&3);continue}q.rows.forEach((s,z)=>[...s].forEach((c,x)=>{const p=spot(r,x,z);if(!q.open&&!q.thing)own[p]=r.id;if(c==='#')sol[p]=1}));if(!q.open&&!q.thing)doors.add(ek(r.in,r.out))}}
/** What the things do to the floor round them, to the rooms they stand in, and to the looks of the whole. */
function feel(){calm.fill(0);let sum=0,area=0;for(let c=0;c<NC;c++)if(own[c]>=0)area++;const at={};for(const r of S.rooms){r.deco=0;at[r.id]=r}for(const r of S.rooms){const q=ROOMS[r.k];if(!q.thing)continue;const o=own[r.in];sum+=q.look||0;if(o>0&&at[o])at[o].deco+=q.look||0;const cm=(q.calm||0)+(RG().cold&&WARM[r.k]||0)*2+(RG().hot&&WET[r.k]||0)*2;if(cm){const x=r.x,z=r.z;for(let j=-3;j<=3;j++)for(let i=-3;i<=3;i++){const X=x+i,Z=z+j;if(X<0||Z<0||X>=W||Z>=D||Math.abs(i)+Math.abs(j)>4)continue;const c=ci(X,Z);if(own[c]===o)calm[c]+=cm*.14}}}S.look=Math.round(Math.min(100,sum/area*260))}
const qual=r=>Math.min(3.5,r.lv+Math.min(1.5,(r.deco||0)/12)+Math.min(.5,((r.ex||0)+(r.ez||0))*.12));
function field(to){let f=fields.get(to);if(f)return f;f=new Int16Array(NC).fill(-1);const q=[to];f[to]=0;for(let i=0;i<q.length;i++){const a=q[i];for(const d of STEPS){const b=a+d;if(b<0||b>=NC||f[b]>=0||!near(a,b)||sol[b]||!(own[a]===own[b]||doors.has(ek(a,b))))continue;f[b]=f[a]+1;q.push(b)}}if(fields.size>90)fields.clear();fields.set(to,f);return f}
/** Is there a wall behind a thing hung at cell [c], turned [r]? */
const backed=(c,r)=>{const b=c-STEPS[r&3];return!(b>=0&&b<NC&&near(c,b))||own[b]!==own[c]&&!doors.has(ek(c,b))};
/** Why [r] can't stand where it is, or '' when it can. What stands is laid out already. */
function bad(r){const[w,d]=sizeOf(r),k=ROOMS[r.k];if(r.x<0||r.z<0||r.x+w>W||r.z+d>D)return t('Inside the walls, please','Duvarların içinde olmalı');const some=t('Something stands there','Orada bir şey var');
  for(const c of cellsOf(r)){if(own[c]===-2)return t('Outside the house','Binanın dışı');if(k.flat){if(flat[c])return some;continue}if(k.wall){if(wl[c]&1<<(r.r&3))return some;if(!backed(c,r.r))return t('It hangs on a wall','Duvara asılır');continue}if(sol[c]||GATE.some(g=>c===ci(g,D-1)))return some;if(!k.thing&&(own[c]||flat[c]||wl[c]))return some;if(k.thing&&own[c]>0&&S.rooms.some(o=>o.id===own[c]&&(c===o.S||c===o.V||c===o.in)))return t('Somebody has to stand there','Orada biri durmalı')}
  if(k.flat||k.wall)return'';dress(r);if(!k.thing&&!k.open){const o=r.out;if(o<0||o>=D*W||!near(r.in,o)||own[o]||sol[o])return t('The door needs a free floor in front','Kapının önü boş olmalı')}
  const keep=S.rooms,was=r.id;r.id=r.id||9999;S.rooms=[...keep,r];lay();const f=field(ci(GATE[0],D));let no='';for(const q of S.rooms){const k=ROOMS[q.k];if(!k.thing&&(f[q.out]<0||q.S>=0&&f[q.S]<0||q.V>=0&&f[q.V]<0))no=t('That would shut a way','Yolu kapatıyor')}S.rooms=keep;r.id=was;lay();return no}
function addRoom(k,x,z,r=0,ex=0,ez=0){const o={k,x,z,r,id:S.id++,lv:1,done:0};if(ex)o.ex=ex;if(ez)o.ez=ez;S.rooms.push(o);lay();feel();wake(o);return o}
const wake=r=>{r.q=[];r.cur=null;r.w=null;r.t=0;r.idle=0;r.who=null};
/** Whoever was in or on it looks for something else. */
function clear(r){for(const p of[...r.q,r.cur])if(p){p.room=null;p.st='look';if(p.seat){p.seat.who=null;p.seat=null}}if(r.w){r.w.room=null;r.w.st='idle'}if(r.who){r.who.seat=null;r.who=null}for(const p of S.staff)if(p.st==='rest'||p.st==='learn')p.st='idle'}
const inside=r=>ROOMS[r.k].thing||ROOMS[r.k].open?[]:S.rooms.filter(o=>o!==r&&own[o.in]===r.id);
/** Takes it off the floor. What stood in it, and what hung on its walls, is given back too; [keep] leaves the money to the caller. */
function sell(r,keep){const kids=inside(r);clear(r);S.rooms=S.rooms.filter(o=>o!==r&&!kids.includes(o));lay();let v=Math.round(costOf(r)*.5/10)*10;for(const o of kids){if(o.who){o.who.seat=null}v+=ROOMS[o.k].c}for(const o of S.rooms.filter(o=>ROOMS[o.k].wall&&!backed(o.in,o.r))){v+=ROOMS[o.k].c;S.rooms=S.rooms.filter(q=>q!==o)}lay();feel();for(const p of people){p.to=-1;p.nc=-1}if(!keep)S.money+=v;return v}
const kinds=()=>new Set(S.rooms.filter(r=>!ROOMS[r.k].thing).map(r=>r.k)).size,roomsOf=k=>S.rooms.filter(r=>r.k===k);

// ---------------------------------------------------------------- pegs
const SKINS=[0xf0cfa4,0xe3b583,0xc98f5c,0x9a643c,0x7a4a2c],HAIRS=[0x2b211c,0x5a3a22,0x8a5a2c,0xc08a3e,0x9b9a98,0xa8452c],COATS=[0xc8553f,0x3d7fa8,0xe0a63a,0x5d9a5a,0x8a68a8,0xd98aa0,0x4f8f8a,0xb07a4a,0xe6ddc8];
const peg=(x,z)=>({x,z,ry:0,to:-1,nx:x,nz:z,ph:Math.random()*9,sp:2,mv:0,ox:any(-.2,.2),oz:any(-.16,.16)});
const face=()=>({sk:pick(SKINS),hc:pick(HAIRS),hs:Math.random()<.5?0:Math.random()<.8?1:2,co:pick(COATS),bag:Math.random()<.35?pick(COATS):0});
function candidate(role){const tr=pick(TRAITS),sk=Math.random()<.2?3:Math.random()<.55?2:1;return{role,name:pick(NAMES)+' '+pick(LAST),skill:sk,tr:tr[0],pay:Math.round(ROLES[role].pay*(.7+sk*.22)*any(.92,1.1)/5)*5,look:face()}}
function hire(c){const p={...peg(any(-.5,.5),8),...c,kind:'s',id:S.id++,en:100,st:'idle',room:null,xp:0};S.staff.push(p);people.push(p);S.money-=c.pay;return p}
function fire(p){if(p.room){if(p.room.cur){p.room.cur.st='look';p.room.cur.room=null;p.room.cur=null}p.room.w=null}S.staff=S.staff.filter(o=>o!==p);p.st='bye';p.room=null;p.kind='x';go(p,ci(GATE[0],H-1))}
function visitor(){let open=RG().ills.slice(0,S.star+1).flat();/* the first few bring what the house can already cure */if(S.cured<5){const l=open.filter(i=>roomsOf(cureOf(i)).length);open=l.length?l:[open[0]]}const p={...peg(any(-7,7),any(7.3,8)),kind:'v',name:pick(NAMES)+' '+pick(LAST),look:face(),ill:pick(open),also:S.star>1&&Math.random()<.16?pick(open):null,mood:74+any(0,16)+S.look*.1,need:Math.random()<.45,sure:0,seen:0,st:'look',want:'desk',wait:0,id:S.id++};p.sp=any(1.7,2.2);if(p.also===p.ill)p.also=null;people.push(p);return p}
const go=(p,c)=>{p.to=c;p.nc=-1};
/** One step of walking; true once there. */
function walk(p,dt){if(p.to<0)return true;const c=cellAt(p.x,p.z);if(c<0){p.x=clamp(p.x,-14.4,14.4);p.z=clamp(p.z,-14,8);return false}const f=field(p.to);if(p.nc<0){if(c===p.to)p.nc=c;else{let b=f[c]<0?1e9:f[c],n=-1;if(f[c]<0){let bd=99;for(let i=0;i<NC;i++)if(f[i]>=0){const d=Math.hypot(cx(i)-p.x,cz(i)-p.z);if(d<bd){bd=d;n=i}}if(n<0){p.to=-1;return true}p.nc=n}else{
    for(const d of STEPS){const q=c+d;if(q>=0&&q<NC&&(pass(c,q)||q===p.to&&near(c,q))&&f[q]>=0&&f[q]<b){b=f[q];n=q}}
    for(const a of[W,-W])for(const e of[1,-1]){const q=c+a+e;if(q>=0&&q<NC&&f[q]>=0&&f[q]<b&&own[q]===own[c]&&pass(c,c+a)&&pass(c,c+e)&&pass(c+a,q)&&pass(c+e,q)){b=f[q];n=q}}if(n<0){p.to=-1;return true}p.nc=n}}}
  const end=p.nc===p.to,tx=cx(p.nc)+(end?0:p.ox),tz=cz(p.nc)+(end?0:p.oz),dx=tx-p.x,dz=tz-p.z,l=Math.hypot(dx,dz),s=p.sp*dt*(p.kind==='s'&&p.en<25?.6:1);p.mv=1;if(l>.02){const a=Math.atan2(dx,dz);p.ry+=turn(a-p.ry)*Math.min(1,dt*10)}if(l<=s+.01){p.x=tx;p.z=tz;p.nc=-1;if(end){p.to=-1;p.mv=0;return true}}else{p.x+=dx/l*s;p.z+=dz/l*s}return false}
const pop=(x,y,z,s,c)=>{if(pops.length<24)pops.push({x,y,z,s,c,t:0})},earn=(n,p)=>{S.money+=n;if(n>0)S.got+=n;if(p)pop(p.x,1.2,p.z,(n>0?'+':'')+n,n>0?'up':'dn')};
const rep=n=>S.rep=clamp(S.rep+n,0,100);

// ---------------------------------------------------------------- where a visitor goes next
function nextWant(p){if(!p.ill)return'shop';const c=cureOf(p.ill);if(!p.desk)return'desk';if(p.need&&p.seen&&roomsOf('wc').length)return'wc';if(p.sure>=72||p.seen>=3&&p.sure>=55)return c;if(p.seen>=1&&roomsOf('horn').length)return'horn';return'gp'}
function leave(p,how){p.st='bye';p.how=how;if(p.room){p.room.q=p.room.q.filter(o=>o!==p);if(p.room.cur===p)p.room.cur=null;p.room=null}if(p.seat){p.seat.who=null;p.seat=null}go(p,ci(X0+pick([2,5,12,15]),H-1))}
function lookFor(p){p.want=nextWant(p);const l=roomsOf(p.want);p.none=!l.length;if(!l.length)return;const ql=r=>r.q.length+(r.cur?1:0)+(r.broke?20:0),r=l.reduce((a,b)=>ql(b)<ql(a)?b:a);p.room=r;r.q.push(p);p.st='wait';sit(p)}
function sit(p){const free=S.rooms.filter(r=>ROOMS[r.k].seat&&!r.who&&!own[r.in]&&field(spot(r,0,0))[cellAt(p.x,p.z)]>=0);if(free.length){const o=p.room?p.room.out:ci(14,16);free.sort((a,b)=>field(o)[nb(a)]-field(o)[nb(b)]);const b=free[0];b.who=p;p.seat=b;go(p,spot(b,0,0));return}
  const o=p.room?p.room.out:ci(14,17),f=field(o),c=[];for(let i=0;i<D*W;i++)if(!own[i]&&!sol[i]&&f[i]>0&&f[i]<5&&!S.rooms.some(r=>r.out===i))c.push(i);if(c.length)go(p,pick(c))}
const nb=r=>{const c=spot(r,0,0);for(const d of STEPS)if(c+d>=0&&c+d<D*W&&!sol[c+d]&&!own[c+d]&&near(c,c+d))return c+d;return c};
function served(r){const p=r.cur,w=r.w;r.cur=null;r.done++;wears(r);if(!p)return;p.room=null;p.st='look';const k=ROOMS[r.k],sk=w?w.skill:1;if(w){w.en=Math.max(0,w.en-(w.tr==='tough'?3:6));w.xp++;if(w.tr==='kind')p.mood=Math.min(100,p.mood+8);if(w.xp===25&&w.skill<3){w.skill++;w.xp=0;say(w.name+t(' learned something',' yeni bir şey öğrendi'))}}
  if(r.k==='desk'){p.desk=1;return}if(r.k==='wc'){p.need=false;p.mood=Math.min(100,p.mood+14);return}if(r.k==='shop'){earn(Math.round(any(40,110)*(1+S.look/150)),p);p.hop=1;leave(p,'ok');return}
  if(!k.cures){p.seen++;p.sure=Math.min(100,p.sure+(r.k==='horn'?30:36)+sk*9+qual(r)*6+any(0,12));earn(k.pay,p);return}
  earn(Math.round(k.pay*(p.vip||1)*(1+S.look/(RG().vain?90:250))),p);const ok=Math.random()<clamp(p.sure/100*.72+sk*.08+qual(r)*.06,0,.98);if(ok&&p.also){const i=p.ill;p.ill=p.also;p.also=null;p.seen=1;p.sure=45;p.mood=Math.min(100,p.mood+30);S.ill[i]=(S.ill[i]||0)+1;pop(p.x,1.5,p.z,'...','up');return}if(ok){const i=p.ill;p.ill=null;S.cured++;if(p.vip)rep(6);S.ill[i]=(S.ill[i]||0)+1;rep(1.5+(p.mood>60?.4:0)+S.look*.008);p.mood=100;p.hop=3;p.sp=2.2;ev('cure',p,i);if(roomsOf('shop').length&&Math.random()<.75){p.st='look';p.how='ok'}else leave(p,'ok')}else{S.lost++;rep(-2.2);p.mood=15;leave(p,'same');ev('fail',p)}}
let ev=()=>{},say=()=>{};
const dur=r=>{const w=r.w;return ROOMS[r.k].dur*(fx('slow')?1.7:1)*((r.wear||0)>70?1.25:1)*(w?(w.tr==='fast'?.78:w.tr==='slow'?1.2:1)*(w.en<25?1.6:1)*(1.12-w.skill*.08):1)*(1-(qual(r)-1)*.11)};
function tickV(p,dt){if(p.hop>0)p.hop-=dt;const there=walk(p,dt);if(p.st==='bye'){if(there)p.gone=1;return}
  if(!S.open){p.mood-=dt}
  if(p.st==='look'){p.chk=(p.chk||0)-dt;if(p.chk<=0){p.chk=1;lookFor(p);if(p.none&&there&&Math.random()<.5)sit(p)}}
  if(p.st==='wait'||p.st==='look'){const c=cellAt(p.x,p.z);let d=(p.seat&&there?.55:1)*(RG().cold?1.35:1)*(RG().vain?1.5-S.look*.01:1)/(1+Math.max(-.3,c>=0?calm[c]:0))*(fx('bother')?1.6:1)*(S.soft>0?.6:1)*(p.vip?1.5:1);if(p.need&&p.seen&&!roomsOf('wc').length){p.need=false;p.mood-=18;S.nowc=(S.nowc||0)+1}d+=Math.min(1,litter.length*.05);p.mood-=dt*d*(S.cured<5?.5:p.none?2:1);
    if(!p.gum&&p.seen&&Math.random()<dt*.05&&roomsOf('gum').length){p.gum=1;earn(8,p)}if(p.mood<60&&!p.tea&&c>=0){const k=roomsOf('kettle')[0];if(k){p.tea=1;p.mood+=22;earn(12,p)}}
    if(p.mood<=0&&!p.ill){leave(p,'ok')}else if(p.mood<=0){rep(-1.8);S.lost++;ev('angry',p);leave(p,'angry')}}
  if(p.st==='in'&&there){p.ry+=turn(faceOf(p.room)-p.ry)*Math.min(1,dt*8);p.ready=1}
  if(p.mv&&p.z<5.4&&Math.random()<dt*.011){const c=cellAt(p.x,p.z);if(c>=0&&!own[c]&&litter.length<30&&!S.rooms.some(r=>r.k==='bin'&&Math.abs(cx(spot(r,0,0))-p.x)+Math.abs(cz(spot(r,0,0))-p.z)<4))litter.push({x:p.x,z:p.z,c,r:any(0,6)})}}
/** Which way the visitor of a room looks: at what stands beside, or at the desk. */
const faceOf=r=>{if(!r)return 0;const a=r.V,[mx,mz]=midOf(r);if(r.S<0)return Math.atan2(cx(spot(r,0,0))-cx(a),.01);return ROOMS[r.k].open?Math.atan2(mx-cx(a),mz-cz(a)):Math.atan2(cx(r.S)-cx(a),cz(r.S)-cz(a))};
function tickS(p,dt){const there=walk(p,dt);if(p.st==='work'){const r=p.room;if(!r){p.st='idle';return}if(there){p.at=1;p.ry+=turn(Math.atan2(cx(r.V)-p.x,cz(r.V)-p.z)-p.ry)*Math.min(1,dt*8);p.en=Math.max(0,p.en-dt*(p.tr==='tough'?.12:.3)*(RG().hot?1.8:1))}return}
  if(p.st==='rest'){if(there){p.en=Math.min(100,p.en+dt*(p.tr==='tire'?16:9));if(p.en>=100){p.st='idle'}}return}
  if(p.st==='learn'){if(there&&(p.xp+=dt*(p.keen?1.1:.35))>=25&&p.skill<3){p.xp=0;p.skill++;p.keen=0;p.st='idle';say(p.name+t(' learned something',' yeni bir şey öğrendi'))}if(p.skill>2||!roomsOf('study').length||p.en<35)p.st='idle';return}
  if(p.st==='sweep'){if(there){litter=litter.filter(l=>l!==p.job);p.job=null;p.st='idle';p.en=Math.max(0,p.en-2)}return}
  if(p.st==='mend'){const r=S.rooms.find(r=>r.id===p.job);if(!r||!r.broke){p.st='idle';return}if(there){p.mv=0;p.fix-=dt*(1+p.skill*.4);p.ry+=Math.sin(p.fix*9)*.05;if(p.fix<=0){r.broke=0;r.wear=0;p.st='idle';p.en=Math.max(0,p.en-9);p.xp+=5;const[x,z]=midOf(r);pop(x,1.3,z,'✓','up')}}return}
  const q=roomsOf('tea')[0];if(q&&p.en<(p.tr==='tire'?60:40)){p.st='rest';const fr=cellsOf(q).filter(c=>!sol[c]&&c!==q.in);go(p,pick(fr));return}
  if(p.role==='care'){const b=S.rooms.filter(r=>(r.broke||r.wear>60&&!r.cur&&!r.q.length)&&!S.staff.some(o=>o!==p&&o.st==='mend'&&o.job===r.id)).sort((a,b)=>(b.broke|0)-(a.broke|0))[0];if(b){b.broke=b.broke||2;p.job=b.id;p.fix=b.broke===2?3:7;p.st='mend';go(p,b.V);return}const l=litter.find(l=>!S.staff.some(o=>o!==p&&o.job===l)&&field(l.c)[cellAt(p.x,p.z)]>=0);if(l){p.job=l;p.st='sweep';go(p,l.c);return}}
  if(p.skill<3&&there&&roomsOf('study').length&&(p.keen||Math.random()<dt*.3)){const q=roomsOf('study')[0];p.st='learn';go(p,pick(cellsOf(q).filter(c=>!sol[c]&&c!==q.in)));return}
  if(there){p.rest=(p.rest||any(1,4))-dt;if(p.rest<=0){p.rest=0;const f=field(ci(14,18)),c=[];for(let i=0;i<D*W;i++)if(!own[i]&&!sol[i]&&f[i]>=0&&f[i]<12)c.push(i);if(c.length)go(p,pick(c))}}}
function tickR(r,dt){const k=ROOMS[r.k];if(k.thing||k.rest||k.learn)return;if(r.broke&&!r.cur)return;if(k.self){if(!r.cur){if(r.q.length){const p=r.cur=r.q.shift();if(p.seat){p.seat.who=null;p.seat=null}p.st='in';p.ready=0;p.room=r;r.t=r.full=k.dur;go(p,r.V)}}else if(r.cur.ready&&(r.t-=dt)<=0)served(r);return}r.dry=!r.w&&(r.q.length||r.cur)?(r.dry||0)+dt:0;if(!r.w){if(r.q.length||r.k==='desk'||r.cur){const l=S.staff.filter(p=>p.role===k.role&&((p.st==='idle'||p.st==='learn')&&(!p.post||p.post===r.id||!S.rooms.some(o=>o.id===p.post))));if(l.length){const f=field(r.S),p=l.find(o=>o.post===r.id)||l.reduce((a,b)=>(f[cellAt(b.x,b.z)]??99)<(f[cellAt(a.x,a.z)]??99)?b:a);p.st='work';p.at=0;p.room=r;r.w=p;go(p,r.S)}}return}
  const w=r.w;if(!r.cur){const need=roomsOf('tea').length&&w.en<(w.tr==='tire'?50:30);if(need||!r.q.length&&r.k!=='desk'&&(r.idle+=dt)>5){w.st='idle';w.room=null;r.w=null;r.idle=0;return}if(r.q.length&&w.at){r.idle=0;const p=r.cur=r.q.shift();if(p.seat){p.seat.who=null;p.seat=null}p.st='in';p.ready=0;p.room=r;r.t=r.full=dur(r);go(p,r.V)}}
  else if(r.cur.ready&&w.at){r.t-=dt;if(r.t<=0)served(r)}}
let spawn=3;
function tick(dt){S.tm+=dt;if(S.tm>=DAYLEN){S.tm-=DAYLEN;S.day++;const pay=S.staff.reduce((a,p)=>a+p.pay,0);S.money-=pay;dayEnd();ev('day',pay)}life(dt);
  if(S.open){spawn-=dt;const n=people.filter(p=>p.kind==='v'&&p.st!=='bye').length;if(spawn<=0&&n<26+6*RG().land.length){visitor();spawn=clamp(13-S.rep*.09-S.star,2.6,13)*any(.7,1.3);if(fx('rush'))spawn*=.5;if(RG().wave)spawn*=S.tm%30<11?.42:2.4}}
  for(const r of S.rooms)tickR(r,dt);for(const p of people){const m=p.mv;p.mv=0;if(p.kind==='v')tickV(p,dt);else if(p.kind==='s')tickS(p,dt);else if(p.kind==='i')watch(p,dt);else if(walk(p,dt))p.gone=1;if(p.mv)p.ph+=dt*11;else if(m)p.ph=0}people=people.filter(p=>!p.gone);
  const st=RG().stars[S.star];if(st&&st.every(([k,n])=>have(k)>=n)){const g=PRIZE[S.star];S.star++;S.money+=g;ev('star',g)}}
const have=k=>k==='kinds'?kinds():Math.floor(S[k]);
/** What is kept: the house and its workers. Visitors come anew. */
const pack=()=>({...S,rooms:S.rooms.map(({k,x,z,r,id,lv,done,ex,ez,wear,broke})=>({k,x,z,r,id,lv,done,ex,ez,wear,broke})),staff:S.staff.map(({role,name,skill,tr,pay,look,id,en,xp,post,keen,sour})=>({role,name,skill,tr,pay,look,id,en,xp,post,keen,sour}))});
function unpack(o){S={...fresh(),g:o?0:2,...o};S.rooms=(S.rooms||[]).filter(r=>ROOMS[r.k]);if(S.g!==2){/* the first version had a smaller desk */S.g=2;for(const r of S.rooms){r.x+=X0;r.z+=Z0}}S.rooms.forEach(wake);people=[];litter=[];pops=[];cat=null;watcher=null;S.staff=(S.staff||[]).filter(p=>ROLES[p.role]).map(c=>({...peg(any(-3,3),any(3,5)),...c,kind:'s',st:'idle',room:null}));people.push(...S.staff);lay();feel()}
