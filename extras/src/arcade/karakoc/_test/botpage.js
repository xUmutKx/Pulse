window.BOT=(()=>{
const B={side:'k',skill:.8,days:100,log:[],stat:{runs:0,falls:0,wins:0,hits:0,panels:0,ends:[],visits:0,built:0,rites:0,dice:0,fish:0,rooms:{}},end:null,stuck:0};
Camp.draw=Run.draw=Places.draw=()=>{};G.begin=G.end=()=>{};
const wild={};for(const k of['plate','part','lay','glow','ground'])G[k]=()=>{};
const rnd=n=>Math.random()*n|0;
async function frame(n){for(let q=0;q<(n||1);q++){V.now+=45;for(let i=0;i<V.tm.length;i++)if(V.tm[i].t<=V.now){const t=V.tm.splice(i--,1)[0];t.f()}const r=V.raf;V.raf=[];for(const f of r)f(V.now);await null;await null;await null;if(++B.fr%600===0)await realWait(0)}}
B.fr=0;
const Q=s=>[...veil.querySelectorAll(s)].filter(e=>!e.disabled);
const click=e=>{if(e)e.click()};
/** Whatever sheet is open is answered in a sensible way. */
async function panel(){let same=0,last='';while(busy){B.stat.panels++;const h=veil.innerHTML;same=h===last?same+1:0;last=h;if(same>25){B.end='STUCK panel: '+veil.innerText.slice(0,200);return}
  if($('talk')){click(Q('[data-k=n]')[0]);await frame(1);continue}
  if($('fz')){const b=Q('[data-k=h]')[0],z=parseFloat($('fz').style.left),w=parseFloat($('fz').style.width),m=parseFloat(($('fm').style.left||'').replace(/^calc\(/,''));if(m>=z&&m<=z+w){b.dispatchEvent(new PointerEvent('pointerdown'));B.stat.fish++}await frame(1);same=0;if(++B.fz>900){click(Q('[data-k=x]')[0])}continue}B.fz=0;
  if(veil.querySelector('.dice')){const k=Q('[data-k=k]')[0],r=Q('[data-k=r]')[0];const pot=k?parseInt(k.textContent.replace(/\D/g,''))||0:0;if(k&&pot>=12)click(k);else if(r)click(r);same=0;await frame(2);continue}
  if($('bh')){if(!B.seq){B.seq=1}click(Q('[data-k=x]')[0]);await frame(2);continue}
  const c=Q('.tarot');if(c.length){click(c[rnd(c.length)]);await frame(1);continue}
  const a=Q('[data-k^=a]').filter(e=>/^a\d+$/.test(e.dataset.k));if(a.length){let e=B.pick&&B.pick(a,veil.innerText);if(!e){const n=B.side==='k'?0:Math.min(1,a.length-1);e=/\?/.test('')?a[0]:a[n]}B.pick=null;click(e||a[0]);await frame(1);continue}
  const x=Q('[data-k=x]')[0]||Q('[data-k=c]')[0]||Q('[data-k=n]')[0]||Q('[data-k=b]')[0]||Q('.btn')[0];if(!x){B.end='STUCK no button: '+veil.innerText.slice(0,200);return}click(x);await frame(1)}}
const open=async(f)=>{f();await frame(1)};const use=k=>{const e=Q(k)[0];if(e){e.click();return true}return false};
const near=(x,z)=>{Camp.me.x=x;Camp.me.z=z};
async function act(x,z,n){near(x,z);for(let i=0;i<(n||1);i++){In.hit[0]=1;await frame(9);if(busy)return}}
const can_=(k,n)=>(S.res[k]||0)>=n;
async function build(tab,type){const d=DB.bld[type];if(!can(d.c)||d.t&&!Camp.node(d.t)||d.max&&S.bld.filter(b=>b.type===type).length>=d.max)return false;await open(()=>Camp.buildSheet(tab));if(!use(`[data-v=${type}]`)){await panel();return false}const n=S.bld.length;
  for(let i=0;i<40&&S.bld.length===n&&Camp.placing();i++){await panel();G.pick=()=>[Math.random()*20-10,Math.random()*13-5];Camp.drag(1,1);await frame(1);In.hit[0]=1;await frame(1)}Camp.drag(0,0,1);while(Camp.placing()){await panel();In.hit[1]=1;await frame(1)}if(S.bld.length>n)B.stat.built+=S.bld.length-n;return S.bld.length>n}
const cnt=t=>S.bld.filter(b=>b.type===t).length;
async function campDay(){B.at='camp';if(B.lazy&&Math.random()<B.lazy)return;
  // laws, words, pages
  if(S.lawQ){await open(Camp.bellSheet);use('[data-k=l]');await frame(1);await panel()}
  if(S.sermon!==S.day&&S.fol.length){await open(Camp.bellSheet);use('[data-k=s]');await frame(1);await panel()}
  while(S.pts){await open(Camp.bellSheet);use('[data-k=m]');await frame(1);const e=Q('.can');const want=['hela','odunluk','yurt','sifa'];const p=S.pts;if(e.length)click(e.find(q=>want.includes(q.dataset.v))||e[0]);await frame(1);while(busy&&use('[data-k=b]'))await frame(1);await panel();if(S.pts===p)break}
  if(Doc.ready()){await open(()=>Doc.sheet(()=>shut(),Doc.B[rnd(4)].k));const l=Q('.leaf');if(l.length){click(l[B.side==='k'?rnd(l.length):l.length-1]);await frame(1);B.pick=a=>a[0];await panel()}else await panel()}
  // hands
  const F=S.fol.filter(f=>!f.kid),jobs=['tarla','asci','dua','odun','tarla','tas','temiz','dua','hekim','bez','mezarci','odun','dua','bal'];F.forEach((f,i)=>{const j=jobs[i%jobs.length];f.job=DB.jobs[j].b&&!Camp.has(DB.jobs[j].b)?'dua':j});
  for(const f of S.fol.slice()){if(Math.random()<.6||f.wish||f.sick){await open(()=>Camp.folkSheet(f));use('[data-k=g]');await frame(1);if(f.sick&&busy)use('[data-k=p]');if(busy&&f.blessed!==S.day)use('.side [data-k=b]');if(busy&&More.PERKS&&Q('[data-k=h]').length)use('[data-k=h]');await frame(1);await panel()}}
  if(Herd.X().bodies.length&&Math.random()<.5){await open(()=>Herd.bodySheet(Herd.X().bodies[0]));use('[data-k=b]');await panel()}
  // gather, sweep
  for(const n of Camp.NODES){if(S.cut[n.id]===S.day)continue;await act(n.x*.96,n.z*.96+.3,n.k==='bush'?1:5);await panel()}
  for(const m of S.mess.slice(0,4)){await act(m.x,m.z,1);await panel()}
  for(const b of S.bld.slice())if(b.type==='tarla'){if(!b.crop||b.grow>=1||!b.wet){near(b.x,b.z+.2);In.hit[0]=1;await frame(8);if(busy){const p=Q('[data-k=p]');if(p.length)click(p[rnd(p.length)]);await panel()}}}else if(b.built<1)await act(b.x,b.z+DB.bld[b.type].r,8),await panel();
  // the pot
  for(let i=0;i<5&&Camp.servings()<S.fol.length*1.6;i++){await open(Camp.potSheet);const c=Q('[data-k=c]').filter(e=>e.dataset.v!=='bulamac'),n=S.meals.length;if(c.length)click(c[c.length-1-rnd(Math.min(3,c.length))]);await panel();if(!c.length)break}
  // buildings
  const caps=S.bld.reduce((a,b)=>a+(DB.bld[b.type].cap||0),0);
  if(caps<S.fol.length)await build('uyku',Camp.node('yurt')&&can(DB.bld.yurt.c)?'yurt':'dosek');
  if(cnt('tarla')<Math.min(8,2+S.fol.length/2))await build('is','tarla');if(cnt('fener')<2)await build('sus','fener');
  for(const[g,k,m]of[['is','odunluk',1],['is','hela',1],['uyku','sifa',1],['is','ocak',1],['is','tezgah',1],['soz','misyon',1],['soz','ilan',1],['uyku','cayevi',1],['soz','mezar',2],['uyku','besik',1],['soz','dilek',1],['is','kovan',1],['is','kuyu',1]])if(cnt(k)<m&&can(DB.bld[k].c)){await build(g,k);await panel()}
  if((S.res.odun||0)>40&&S.bld.length<110)await build('dek',['flag','totem','topiary','flowerbed','skull','column','path','fern'][rnd(8)]);
  for(const f of S.fol)if(f.wish&&f.wish.k==='deco')await build('dek',f.wish.r);
  // rites
  if(S.fol.length>2){await open(Camp.bellSheet);if(use('[data-k=r]')){await frame(1);const r=Q('[data-k=r]').filter(e=>B.side==='k'?!['bos','geri','korku','uykusuz'].includes(e.dataset.v):e.dataset.v!=='geri'||S.fol.length>13);if(r.length&&Math.random()<.8){B.stat.rites++;click(r.find(e=>e.dataset.v==='ad')||r[rnd(r.length)]);await frame(1);use('[data-k=w]')}}await frame(1);await panel()}
  if(Camp.has('misyon')&&Herd.X().away.length<2&&S.fol.length>7){await open(Herd.tripSheet);use('[data-k=w]');await frame(1);const g=Q('[data-k=g]');if(g.length)click(g[rnd(g.length)]);await panel()}
  if(Camp.has('ilan')){await open(Herd.orderSheet);use('[data-k=g]');await panel()}
  if(Math.random()<.4||S.fol.some(f=>f.wish&&f.wish.k==='fish')){for(let i=0;i<2;i++){await open(()=>More.cast(false));B.fz=0;await panel()}}
  // hat wishes
  for(const f of S.fol)if(f.wish&&f.wish.k==='hat'&&(S.res.kumas||0)>=2){await open(()=>Herd.look(f,()=>shut()));const l=Q('.sw');click(l[rnd(l.length)]);await frame(1);use('[data-k=x]');await panel()}
  if(Math.random()<.5){const ks=Object.keys(Places.D).filter(k=>Places.D[k].ok());if(ks.length)await place(ks[rnd(ks.length)])}
  if(S.res.kiymik>3){await open(()=>Herd.hornSheet(()=>shut()));use('[data-k=c]');await panel()}}
async function place(k){B.at='place '+k;B.stat.visits++;save();Places.go(k);await frame(2);await panel();for(const s of shuffle(Places.D[k].s.slice()).slice(0,2)){Places.me.x=s.x;Places.me.z=s.z+.3;await frame(3);In.hit[0]=1;await frame(2);if(k==='masa'){B.pick=a=>a[1]||a[0];B.stat.dice++}if(k==='pazar'){const b=Q('[data-k=b],[data-k=r]');if(b.length&&Math.random()<.5)click(b[rnd(b.length)])}await panel()}
  In.hit[1]=1;await frame(3);await panel();if(Main.mode!=='camp')B.end='STUCK place '+k}
/** What to do beyond the gate next: the tale's own order. */
function want(){const x=Tale.X();for(let k=0;k<4;k++){if(k&&!S.spirit.includes(k-1))break;const need=S.guard.includes(k)?DB.land[k].boss:DB.land[k].need;
    if(!S.guard.includes(k)){return S.fol.length>=need||k===0?[k]:[Math.max(0,k-1),'guard']}
    if(!S.spirit.includes(k)){if(x.marks[k]<3||!Tale.spiritOpen(k)||S.fol.length<need)return[k,'guard'];return[k]}}return null}
async function night(){B.at='night';B.stat.runs++;const w=want();B.d0=S.day;B.pick=a=>a[rnd(a.length-1)];Run.start(...(w||(Math.random()<.4?[rnd(4),'dark']:[rnd(4),'endless'])));B.kind=(w||['?','extra']).join();
  for(let i=0;i<3&&!Run.R;i++){await frame(1);if($('veil').innerHTML.includes('data-k="c"')&&Q('[data-k=c]').length){click(Q('[data-k=c]')[0]);await frame(1)}else await panel()}
  await fight()}
let lastRoom=null,roomT=0;
async function fight(){B.h0=0;let g=0;while(Main.mode==='run'&&!B.end){if(busy){B.pick=B.runPick;await panel();continue}const R=Run.R;if(!R||!R.room){await frame(1);continue}const r=R.room,ME=Run.ME;
    if(r!==lastRoom){lastRoom=r;roomT=0;B.stat.rooms[r.type]=(B.stat.rooms[r.type]||0)+1;B.door=null}if(++roomT>9000){B.end=`STUCK room ${r.type} kind ${R.kind} land ${R.k} cleared ${r.cleared} en ${r.en.length} waves ${r.waves.length} me ${ME.x.toFixed(1)},${ME.z.toFixed(1)} `+JSON.stringify({blocks:r.blocks.map(b=>[b.x,b.z,b.r]),haz:r.haz.map(b=>[b.x,b.z,b.r]),card:r.cardAt,doors:r.doors.map(d=>[d.x,d.type]),hh:r.hh});return}
    let gx=0,gz=0,tx=null,tz=null;const foes=[...r.en,...(r.boss&&!r.boss.dead?[r.boss]:[])].sort((a,b)=>Math.hypot(a.x-ME.x,a.z-ME.z)-Math.hypot(b.x-ME.x,b.z-ME.z));In.b[0]=0;
    if(foes.length){const e=foes[0],d=Math.hypot(e.x-ME.x,e.z-ME.z)-e.r,w=DB.weap[R.weapon];if(d>w.r*.7){tx=e.x;tz=e.z}else{In.b[0]=1;if(d<w.r*.25){gx=ME.x-e.x;gz=ME.z-e.z}}if(d<w.r+.3)In.b[0]=1;
      if(R.ink>=DB.curse[R.curse].c&&Math.random()<.03)In.hit[1]=1;if(R.ink>=30&&d<2&&Math.random()<.02)In.hit[3]=1;
      let dan=0;for(const z of r.zones)if(!z.me&&!z.wave&&z.t<z.d&&z.d-z.t<.35&&Math.hypot(z.x-ME.x,z.z-ME.z)<z.r+.2){dan=1;gx=ME.x-z.x;gz=ME.z-z.z;tx=null}for(const z of r.zones)if(z.wave&&Math.abs(Math.hypot(z.x-ME.x,z.z-ME.z)-z.r)<1.1)dan=1;
      for(const l of r.lanes)if(l.d-l.t<.35){const dx=ME.x-l.x,dz=ME.z-l.z,v=-dx*Math.sin(l.a)+dz*Math.cos(l.a),u=dx*Math.cos(l.a)+dz*Math.sin(l.a);if(u>-1&&u<l.len&&Math.abs(v)<l.w/2+.5){dan=1;tx=null;const s=v>=0?1:-1;gx=-Math.sin(l.a)*s;gz=Math.cos(l.a)*s}}
      for(const s of r.shots)if(!s.me){const d=Math.hypot(s.x-ME.x,s.z-ME.z);if(d<1.5&&(ME.x-s.x)*s.vx+(ME.z-s.z)*s.vz>0){dan=1;tx=null;gx=-s.vz;gz=s.vx}}
      for(const e of foes)if((e.st==='dash'||e.st==='wind'&&e.k>.75)&&Math.hypot(e.x-ME.x,e.z-ME.z)<2.6){dan=1;tx=null;gx=-(ME.z-e.z);gz=ME.x-e.x}
      if(dan&&Math.random()<B.skill*.32&&ME.rcd<=0)In.hit[2]=1}
    else if(r.cleared){const t=r.tied&&!r.tied.free?r.tied:r.cardAt||(r.alt&&!r.used?r.alt:null)||(r.post&&!r.post.read?r.post:null)||(r.mag&&!r.shopped&&Math.random()<1?r.mag:null);
      if(r.plants&&r.plants.some(p=>p.hp)&&roomT<700){const p=r.plants.find(p=>p.hp);tx=p.x;tz=p.z;if(Math.hypot(p.x-ME.x,p.z-ME.z)<1.3)In.b[0]=1}
      else if(t){tx=t.x;tz=t.z;if(t===r.mag&&Math.hypot(t.x-ME.x,t.z-ME.z)<1.8){r.shopped=1;In.hit[0]=1}}else if(r.doors.length){B.door=B.door||r.doors.find(d=>d.type==='rescue'&&S.fol.length<18)||r.doors[rnd(r.doors.length)];tx=B.door.x;tz=-r.hh}}
    for(const h of r.haz)if(tx!==null){const d=Math.hypot(ME.x-h.x,(ME.z-h.z)*1.4);if(d<h.r+.45){gx=(ME.x-h.x);gz=(ME.z-h.z)*1.4;const a=Math.atan2(tz-ME.z,tx-ME.x);gx+=Math.cos(a+1.2);gz+=Math.sin(a+1.2);tx=null}}
    if(tx!==null){gx=tx-ME.x;gz=tz-ME.z;for(const b of r.blocks){const d=Math.hypot(b.x-ME.x,b.z-ME.z);if(d<b.r+.6&&(b.x-ME.x)*gx+(b.z-ME.z)*gz>0){const s=b.id||(b.id=1);const q=gx;gx=-gz*s;gz=q*s}}}
    if(roomT>1200&&roomT%200<60){const a=(roomT/200|0)*2.4;gx=Math.cos(a);gz=Math.sin(a)}const l=Math.hypot(gx,gz);if(l>.1){In.x=gx/l;In.y=gz/l}else In.x=In.y=0;await frame(1)}
  In.x=In.y=0;In.b[0]=0;await frame(2);await panel()}
B.runPick=(a,txt)=>null;
B.go=async()=>{try{if(loadSave()&&loadSave().flags.intro){use('[data-k=c]')}else{use('[data-k=n]');await frame(2);await panel();await fight()}await frame(3);const n0=Run.takeCount;
  let day=0;const g0=S.runs;while(!B.end&&S.day<=B.days){await panel();if(S.day!==day){day=S.day;await campDay();B.line()}
    if(Main.mode==='camp'&&S.spirit.length>=4&&!S.ended){B.kind='final';B.stat.fin=(B.stat.fin||0)+1;if(B.side==='k'&&S.lean<=-15||B.side==='f'&&S.lean>=15){B.stat.badLean=S.lean;S.lean=0}Main.ending();await frame(1);B.pick=a=>a[B.side==='k'?0:a.length-2];await panel1();const w=Q('[data-k^=a]');B.pick=a=>a[rnd(a.length)];await frame(1);await toRun();await fight();for(let i=0;i<60&&Main.mode==='end';i++){await panel();await frame(2)}if(S.ended){B.stat.ends.push([S.ended,S.day,S.runs]);B.days=Math.min(B.days,S.day+8)}}
    else if(S.tod<.5&&Main.mode==='camp'&&S.ranD!==S.day){S.ranD=S.day;const f0=S.falls||0;await night();B.line()}
    await frame(40);for(const f of S.fol)if(!(Math.abs(f.x)<30&&Math.abs(f.z)<30)){B.end='BAD POSITION '+JSON.stringify(f).slice(0,300)}}
  B.end=B.end||'done'}catch(e){B.end='ERR '+e.stack}};
async function panel1(){await panel()}
async function toRun(){for(let i=0;i<8&&Main.mode!=='run';i++){await panel();await frame(1)}}
B.line=()=>{const x=S.x||{};B.last=`d${S.day} runs${S.runs} fol${S.fol.length} faith${S.fol.length?(S.fol.reduce((a,f)=>a+f.faith,0)/S.fol.length|0):0} hun${S.fol.length?(S.fol.reduce((a,f)=>a+f.hun,0)/S.fol.length|0):0} sick${S.fol.filter(f=>f.sick).length} gone${S.gone.length} bur${(x.buried||[]).length} ch${x.ch} g${S.guard} s${S.spirit} lean${S.lean|0} pages${Object.keys(x.doc||{}).length} bone${S.res.kemik|0} wood${S.res.odun|0} soz${S.res.soz|0} dec${Herd.beauty()} last:${B.kind}`};
B.report=()=>({line:B.last||'',end:B.end,stat:B.stat,res:S.res,save:localStorage.karakoc,fr:B.fr,now:B.end?undefined:{paused:Main.paused,gd:Guide.busy,tod:S&&S.tod,day:S&&S.day,hid:document.hidden,placing:Camp.placing(),at:B.at,room:Main.mode==='run'&&Run.R&&Run.R.room?[Run.R.room.type,roomT,Run.R.room.cleared,Run.R.room.en.length,Run.ME.x|0,Run.ME.z|0]:0,mode:Main.mode,busy,txt:busy?veil.innerText.slice(0,120):''}});
const of=Trail.fell;Trail.fell=R=>{B.stat.falls++;B.stat.fellAt=(B.stat.fellAt||[]).concat(R.kind+R.k+':'+R.n);of(R)};
return B})();
