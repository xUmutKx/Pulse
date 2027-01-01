'use strict';
/* The house and who is in it: a floor of cells, rooms with one door each, visitors who queue, workers who go where they are needed. Draws nothing. */
const W=18,D=12,H=15,NC=W*H,ci=(x,z)=>x+z*W,cx=c=>c%W-W/2+.5,cz=c=>(c/W|0)-6,cellAt=(x,z)=>{const i=Math.floor(x+W/2),j=Math.round(z+6);return i<0||j<0||i>=W||j>=H?-1:ci(i,j)};
const GATE=[8,9],DAYLEN=90;
let S=null,own=new Int16Array(NC),sol=new Uint8Array(NC),doors=new Set(),fields=new Map(),people=[],litter=[],pops=[];
const fresh=()=>({v:1,money:14000,rep:40,day:1,tm:0,cured:0,lost:0,star:0,open:0,tut:0,id:1,rooms:[],staff:[],ill:{},spent:0,got:0});
const ek=(a,b)=>a<b?a*1000+b:b*1000+a,near=(a,b)=>{const d=Math.abs(a-b);return d===W||d===1&&(a/W|0)===(b/W|0)};
const pass=(a,b)=>!sol[b]&&near(a,b)&&(own[a]===own[b]||doors.has(ek(a,b)));
/** A cell of a room's plan, turned [r] quarter turns, on the floor. */
function spot(r,lx,lz){const q=ROOMS[r.k],w=q.w,d=q.d;let x,z;switch(r.r&3){case 0:x=lx;z=lz;break;case 1:x=lz;z=w-1-lx;break;case 2:x=w-1-lx;z=d-1-lz;break;default:x=d-1-lz;z=lx}return ci(r.x+x,r.z+z)}
const sizeOf=r=>{const q=ROOMS[r.k];return r.r&1?[q.d,q.w]:[q.w,q.d]},midOf=r=>{const[w,d]=sizeOf(r);return[r.x+w/2-W/2,r.z+d/2-6.5]};
const cellsOf=r=>{const o=[],[w,d]=sizeOf(r);for(let z=0;z<d;z++)for(let x=0;x<w;x++)o.push(ci(r.x+x,r.z+z));return o};
const STEPS=[W,1,-W,-1];
function dress(r){const q=ROOMS[r.k];r.S=r.V=-1;q.rows.forEach((s,z)=>[...s].forEach((c,x)=>{const p=spot(r,x,z);if(c==='S')r.S=p;if(c==='V')r.V=p}));if(q.thing){r.in=spot(r,0,0);return r}if(q.open){r.out=r.V;return r}r.in=spot(r,q.dr,q.d-1);r.out=r.in+STEPS[r.r&3];return r}
function lay(){own.fill(0);sol.fill(0);doors.clear();fields.clear();for(let i=D*W;i<NC;i++)own[i]=-1;for(const g of GATE)doors.add(ek(ci(g,D-1),ci(g,D)));
  for(const r of S.rooms){dress(r);const q=ROOMS[r.k];q.rows.forEach((s,z)=>[...s].forEach((c,x)=>{const p=spot(r,x,z);if(!q.open&&!q.thing)own[p]=r.id;if(c==='#')sol[p]=1}));if(!q.open&&!q.thing)doors.add(ek(r.in,r.out))}}
function field(to){let f=fields.get(to);if(f)return f;f=new Int16Array(NC).fill(-1);const q=[to];f[to]=0;for(let i=0;i<q.length;i++){const a=q[i];for(const d of STEPS){const b=a+d;if(b<0||b>=NC||f[b]>=0||!near(a,b)||sol[b]||!(own[a]===own[b]||doors.has(ek(a,b))))continue;f[b]=f[a]+1;q.push(b)}}if(fields.size>90)fields.clear();fields.set(to,f);return f}
/** Why [r] can't stand where it is, or '' when it can. */
function bad(r){const[w,d]=sizeOf(r);if(r.x<0||r.z<0||r.x+w>W||r.z+d>D)return t('Inside the walls, please','Duvarların içinde olmalı');lay();for(const c of cellsOf(r))if(own[c]||sol[c]||GATE.some(g=>c===ci(g,D-1)))return t('Something stands there','Orada bir şey var');
  dress(r);if(!ROOMS[r.k].thing&&!ROOMS[r.k].open){const o=r.out;if(o<0||o>=D*W||!near(r.in,o)||own[o]||sol[o])return t('The door needs a free floor in front','Kapının önü boş olmalı')}
  const keep=S.rooms,was=r.id;r.id=r.id||999;S.rooms=[...keep,r];lay();const f=field(ci(GATE[0],D));let no='';for(const q of S.rooms){const k=ROOMS[q.k];if(!k.thing&&(f[q.out]<0||q.S>=0&&f[q.S]<0))no=t('That would shut a way','Yolu kapatıyor')}S.rooms=keep;r.id=was;lay();return no}
function addRoom(k,x,z,r=0){const o={k,x,z,r,id:S.id++,lv:1,done:0};S.rooms.push(o);lay();wake(o);return o}
const wake=r=>{r.q=[];r.cur=null;r.w=null;r.t=0;r.idle=0;r.who=null};
function sell(r){for(const p of[...r.q,r.cur])if(p){p.room=null;p.st='look';p.seat=null}if(r.w){r.w.room=null;r.w.st='idle'}if(r.who){r.who.seat=null;r.who=null}S.rooms=S.rooms.filter(o=>o!==r);const v=Math.round(ROOMS[r.k].c*.5/10)*10;S.money+=v;lay();for(const p of people){p.to=-1;if(p.st==='seat')p.st='look'}return v}
const kinds=()=>new Set(S.rooms.filter(r=>!ROOMS[r.k].thing).map(r=>r.k)).size,roomsOf=k=>S.rooms.filter(r=>r.k===k);

// ---------------------------------------------------------------- pegs
const SKINS=[0xf0cfa4,0xe3b583,0xc98f5c,0x9a643c,0x7a4a2c],HAIRS=[0x2b211c,0x5a3a22,0x8a5a2c,0xc08a3e,0x9b9a98,0xa8452c],COATS=[0xc8553f,0x3d7fa8,0xe0a63a,0x5d9a5a,0x8a68a8,0xd98aa0,0x4f8f8a,0xb07a4a,0xe6ddc8];
const peg=(x,z)=>({x,z,ry:0,to:-1,nx:x,nz:z,ph:Math.random()*9,sp:2,mv:0,ox:any(-.2,.2),oz:any(-.16,.16)});
const face=()=>({sk:pick(SKINS),hc:pick(HAIRS),hs:Math.random()<.5?0:Math.random()<.8?1:2,co:pick(COATS),bag:Math.random()<.35?pick(COATS):0});
function candidate(role){const tr=pick(TRAITS),sk=Math.random()<.2?3:Math.random()<.55?2:1;return{role,name:pick(NAMES)+' '+pick(LAST),skill:sk,tr:tr[0],pay:Math.round(ROLES[role].pay*(.7+sk*.22)*any(.92,1.1)/5)*5,look:face()}}
function hire(c){const p={...peg(any(-.5,.5),8),...c,kind:'s',id:S.id++,en:100,st:'idle',room:null,xp:0};S.staff.push(p);people.push(p);S.money-=c.pay;return p}
function fire(p){if(p.room){if(p.room.cur){p.room.cur.st='look';p.room.cur.room=null;p.room.cur=null}p.room.w=null}S.staff=S.staff.filter(o=>o!==p);p.st='bye';p.room=null;p.kind='x';go(p,ci(GATE[0],H-1))}
function visitor(){let open=Object.keys(ILLS).filter(i=>!ILLS[i].star||S.star>=ILLS[i].star);/* the first few bring what the house can already cure */if(S.cured<5){const l=open.filter(i=>roomsOf(cureOf(i)).length);open=l.length?l:['fly']}const p={...peg(any(-7,7),any(7.6,8.2)),kind:'v',name:pick(NAMES)+' '+pick(LAST),look:face(),ill:pick(open),mood:78+any(0,18),sure:0,seen:0,st:'look',want:'desk',wait:0,id:S.id++};p.sp=any(1.7,2.2);people.push(p);return p}
const go=(p,c)=>{p.to=c;p.nc=-1};
/** One step of walking; true once there. */
function walk(p,dt){if(p.to<0)return true;const c=cellAt(p.x,p.z);if(c<0){p.x=clamp(p.x,-8.4,8.4);p.z=clamp(p.z,-6,8);return false}const f=field(p.to);if(p.nc<0){if(c===p.to)p.nc=c;else{let b=f[c]<0?1e9:f[c],n=-1;if(f[c]<0){let bd=99;for(let i=0;i<NC;i++)if(f[i]>=0){const d=Math.hypot(cx(i)-p.x,cz(i)-p.z);if(d<bd){bd=d;n=i}}if(n<0){p.to=-1;return true}p.nc=n}else{
    for(const d of STEPS){const q=c+d;if(q>=0&&q<NC&&(pass(c,q)||q===p.to&&near(c,q))&&f[q]>=0&&f[q]<b){b=f[q];n=q}}
    for(const a of[W,-W])for(const e of[1,-1]){const q=c+a+e;if(q>=0&&q<NC&&f[q]>=0&&f[q]<b&&own[q]===own[c]&&pass(c,c+a)&&pass(c,c+e)&&pass(c+a,q)&&pass(c+e,q)){b=f[q];n=q}}if(n<0){p.to=-1;return true}p.nc=n}}}
  const end=p.nc===p.to,tx=cx(p.nc)+(end?0:p.ox),tz=cz(p.nc)+(end?0:p.oz),dx=tx-p.x,dz=tz-p.z,l=Math.hypot(dx,dz),s=p.sp*dt*(p.kind==='s'&&p.en<25?.6:1);p.mv=1;if(l>.02){const a=Math.atan2(dx,dz);p.ry+=turn(a-p.ry)*Math.min(1,dt*10)}if(l<=s+.01){p.x=tx;p.z=tz;p.nc=-1;if(end){p.to=-1;p.mv=0;return true}}else{p.x+=dx/l*s;p.z+=dz/l*s}return false}
const pop=(x,y,z,s,c)=>{if(pops.length<24)pops.push({x,y,z,s,c,t:0})},earn=(n,p)=>{S.money+=n;if(n>0)S.got+=n;if(p)pop(p.x,1.2,p.z,(n>0?'+':'')+n,n>0?'up':'dn')};
const rep=n=>S.rep=clamp(S.rep+n,0,100);

// ---------------------------------------------------------------- where a visitor goes next
function nextWant(p){const c=cureOf(p.ill);if(!p.desk)return'desk';if(p.sure>=72||p.seen>=3&&p.sure>=55)return c;if(p.seen>=1&&roomsOf('horn').length)return'horn';return'gp'}
function leave(p,how){p.st='bye';p.how=how;if(p.room){p.room.q=p.room.q.filter(o=>o!==p);if(p.room.cur===p)p.room.cur=null;p.room=null}if(p.seat){p.seat.who=null;p.seat=null}go(p,ci(pick([2,5,12,15]),H-1))}
function lookFor(p){p.want=nextWant(p);const l=roomsOf(p.want);p.none=!l.length;if(!l.length)return;const r=l.reduce((a,b)=>b.q.length+(b.cur?1:0)<a.q.length+(a.cur?1:0)?b:a);p.room=r;r.q.push(p);p.st='wait';sit(p)}
function sit(p){const free=S.rooms.filter(r=>r.k==='bench'&&!r.who&&field(spot(r,0,0))[cellAt(p.x,p.z)]>=0);if(free.length){const o=p.room?p.room.out:ci(8,8);free.sort((a,b)=>field(o)[nb(a)]-field(o)[nb(b)]);const b=free[0];b.who=p;p.seat=b;go(p,spot(b,0,0));return}
  const o=p.room?p.room.out:ci(8,9),f=field(o),c=[];for(let i=0;i<D*W;i++)if(!own[i]&&!sol[i]&&f[i]>0&&f[i]<5&&!S.rooms.some(r=>r.out===i))c.push(i);if(c.length)go(p,pick(c))}
const nb=r=>{const c=spot(r,0,0);for(const d of STEPS)if(c+d>=0&&c+d<D*W&&!sol[c+d]&&!own[c+d]&&near(c,c+d))return c+d;return c};
function served(r){const p=r.cur,w=r.w;r.cur=null;r.done++;if(!p)return;p.room=null;p.st='look';const k=ROOMS[r.k],sk=w?w.skill:1;if(w){w.en=Math.max(0,w.en-(w.tr==='tough'?3:6));w.xp++;if(w.tr==='kind')p.mood=Math.min(100,p.mood+8);if(w.xp===25&&w.skill<3){w.skill++;w.xp=0;say(w.name+t(' learned something',' yeni bir şey öğrendi'))}}
  if(r.k==='desk'){p.desk=1;return}
  if(!k.cures){p.seen++;p.sure=Math.min(100,p.sure+(r.k==='horn'?30:36)+sk*9+r.lv*6+any(0,12));earn(k.pay,p);return}
  earn(k.pay,p);const ok=Math.random()<clamp(p.sure/100*.72+sk*.08+r.lv*.06,0,.98);if(ok){const i=p.ill;p.ill=null;S.cured++;S.ill[i]=(S.ill[i]||0)+1;rep(1.6+(p.mood>60?.5:0));p.mood=100;p.hop=3;leave(p,'ok');ev('cure',p,i)}else{S.lost++;rep(-2.2);p.mood=15;leave(p,'same');ev('fail',p)}}
let ev=()=>{},say=()=>{};
const dur=r=>{const w=r.w;return ROOMS[r.k].dur*(w?(w.tr==='fast'?.78:w.tr==='slow'?1.2:1)*(w.en<25?1.6:1)*(1.12-w.skill*.08):1)*(1-(r.lv-1)*.12)};
function tickV(p,dt){if(p.hop>0)p.hop-=dt;const there=walk(p,dt);if(p.st==='bye'){if(there)p.gone=1;return}
  if(!S.open){p.mood-=dt}
  if(p.st==='look'){p.chk=(p.chk||0)-dt;if(p.chk<=0){p.chk=1;lookFor(p);if(p.none&&there&&Math.random()<.5)sit(p)}}
  if(p.st==='wait'||p.st==='look'){let d=p.seat&&there?.55:1;const c=cellAt(p.x,p.z);for(const r of S.rooms)if(r.k==='plant'||r.k==='kettle'){const g=spot(r,0,0);if(Math.abs(cx(g)-p.x)+Math.abs(cz(g)-p.z)<3)d*=r.k==='plant'?.85:.7}d+=Math.min(1,litter.length*.05);p.mood-=dt*d*(S.cured<5?.5:p.none?2:1);
    if(p.mood<60&&!p.tea&&c>=0){const k=roomsOf('kettle')[0];if(k){p.tea=1;p.mood+=22;earn(12,p)}}
    if(p.mood<=0){rep(-1.8);S.lost++;ev('angry',p);leave(p,'angry')}}
  if(p.st==='in'&&there){p.ry+=turn(faceOf(p.room)-p.ry)*Math.min(1,dt*8);p.ready=1}
  if(p.mv&&p.z<5.4&&Math.random()<dt*.011){const c=cellAt(p.x,p.z);if(c>=0&&!own[c]&&litter.length<30&&!S.rooms.some(r=>r.k==='bin'&&Math.abs(cx(spot(r,0,0))-p.x)+Math.abs(cz(spot(r,0,0))-p.z)<4))litter.push({x:p.x,z:p.z,c,r:any(0,6)})}}
/** Which way the visitor of a room looks: at what stands beside, or at the desk. */
const faceOf=r=>{if(!r)return 0;const a=r.V,[mx,mz]=midOf(r);return ROOMS[r.k].open?Math.atan2(mx-cx(a),mz-cz(a)):Math.atan2(cx(r.S)-cx(a),cz(r.S)-cz(a))};
function tickS(p,dt){const there=walk(p,dt);if(p.st==='work'){const r=p.room;if(!r){p.st='idle';return}if(there){p.at=1;p.ry+=turn(Math.atan2(cx(r.V)-p.x,cz(r.V)-p.z)-p.ry)*Math.min(1,dt*8);p.en=Math.max(0,p.en-dt*(p.tr==='tough'?.12:.3))}return}
  if(p.st==='rest'){if(there){p.en=Math.min(100,p.en+dt*(p.tr==='tire'?16:9));if(p.en>=100){p.st='idle'}}return}
  if(p.st==='sweep'){if(there){litter=litter.filter(l=>l!==p.job);p.job=null;p.st='idle';p.en=Math.max(0,p.en-2)}return}
  const q=roomsOf('tea')[0];if(q&&p.en<(p.tr==='tire'?60:40)){p.st='rest';const fr=cellsOf(q).filter(c=>!sol[c]&&c!==q.in);go(p,pick(fr));return}
  if(p.role==='care'){const l=litter.find(l=>!S.staff.some(o=>o!==p&&o.job===l)&&field(l.c)[cellAt(p.x,p.z)]>=0);if(l){p.job=l;p.st='sweep';go(p,l.c);return}}
  if(there){p.rest=(p.rest||any(1,4))-dt;if(p.rest<=0){p.rest=0;const f=field(ci(8,10)),c=[];for(let i=0;i<D*W;i++)if(!own[i]&&!sol[i]&&f[i]>=0&&f[i]<12)c.push(i);if(c.length)go(p,pick(c))}}}
function tickR(r,dt){const k=ROOMS[r.k];if(k.thing||k.rest)return;r.dry=!r.w&&(r.q.length||r.cur)?(r.dry||0)+dt:0;if(!r.w){if(r.q.length||r.k==='desk'||r.cur){const l=S.staff.filter(p=>p.role===k.role&&(p.st==='idle'));if(l.length){const f=field(r.S),p=l.reduce((a,b)=>(f[cellAt(b.x,b.z)]??99)<(f[cellAt(a.x,a.z)]??99)?b:a);p.st='work';p.at=0;p.room=r;r.w=p;go(p,r.S)}}return}
  const w=r.w;if(!r.cur){const need=roomsOf('tea').length&&w.en<(w.tr==='tire'?50:30);if(need||!r.q.length&&r.k!=='desk'&&(r.idle+=dt)>5){w.st='idle';w.room=null;r.w=null;r.idle=0;return}if(r.q.length&&w.at){r.idle=0;const p=r.cur=r.q.shift();if(p.seat){p.seat.who=null;p.seat=null}p.st='in';p.ready=0;p.room=r;r.t=r.full=dur(r);go(p,r.V)}}
  else if(r.cur.ready&&w.at){r.t-=dt;if(r.t<=0)served(r)}}
let spawn=3;
function tick(dt){S.tm+=dt;if(S.tm>=DAYLEN){S.tm-=DAYLEN;S.day++;const pay=S.staff.reduce((a,p)=>a+p.pay,0);S.money-=pay;ev('day',pay)}
  if(S.open){spawn-=dt;const n=people.filter(p=>p.kind==='v'&&p.st!=='bye').length;if(spawn<=0&&n<26){visitor();spawn=clamp(13-S.rep*.09-S.star,3.2,13)*any(.7,1.3)}}
  for(const r of S.rooms)tickR(r,dt);for(const p of people){const m=p.mv;p.mv=0;if(p.kind==='v')tickV(p,dt);else if(p.kind==='s')tickS(p,dt);else if(walk(p,dt))p.gone=1;if(p.mv)p.ph+=dt*11;else if(m)p.ph=0}people=people.filter(p=>!p.gone);
  const st=STARS[S.star];if(st&&st.a.every(([k,n])=>have(k)>=n)){S.star++;S.money+=st.g;ev('star',st.g)}}
const have=k=>k==='kinds'?kinds():Math.floor(S[k]);
/** What is kept: the house and its workers. Visitors come anew. */
const pack=()=>({...S,rooms:S.rooms.map(({k,x,z,r,id,lv,done})=>({k,x,z,r,id,lv,done})),staff:S.staff.map(({role,name,skill,tr,pay,look,id,en,xp})=>({role,name,skill,tr,pay,look,id,en,xp}))});
function unpack(o){S={...fresh(),...o};S.rooms=(S.rooms||[]).filter(r=>ROOMS[r.k]);S.rooms.forEach(wake);people=[];litter=[];pops=[];S.staff=(S.staff||[]).filter(p=>ROLES[p.role]).map(c=>({...peg(any(-3,3),any(3,5)),...c,kind:'s',st:'idle',room:null}));people.push(...S.staff);lay()}
