'use strict';
/* The camp: the herd that stayed, what they need, and what the bell remembers. */
const Camp=(()=>{
const DAY=170,RX=12.8,RZ=9.2;
const SPOT={bell:{x:0,z:-1.9,r:1.4},pot:{x:-3.8,z:1.4,r:1},gate:{x:0,z:-8.7,r:1.9},keep:{x:2.7,z:-7.4,r:.8},tent:{x:4.8,z:-3.6,r:1.6},mag:{x:9,z:-.9,r:1.1}};
const NODES=[];
[[-10,-4],[-11.4,-1],[-10.3,3.4],[-8,6.4],[10.4,-5],[11.3,2],[9.4,5.6],[-7.2,-6.8],[7.6,-7]].forEach((p,i)=>NODES.push({id:'t'+i,k:'tree',x:p[0],z:p[1],v:'tree'+(1+i%3),r:.6}));
[[11,-2.8],[-12,1.2],[7.4,7.4]].forEach((p,i)=>NODES.push({id:'r'+i,k:'rock',x:p[0],z:p[1],r:.7}));
[[-5,7.6],[4.6,7.8],[-11.6,-5.6],[11.6,4.4]].forEach((p,i)=>NODES.push({id:'b'+i,k:'bush',x:p[0],z:p[1],r:.6}));
const me={x:0,z:2,face:1,t:0,mv:0,act:0,cd:0};
/** [eye.at]: a place the lesson looks at instead of the ram. */
const eye={at:null};
let T_=0,taleT=0,dance=0,quiet=0,place=null,target=null,saveT=0,decor=null,sermonT=0;

const bld=id=>S.bld.filter(b=>b.type===id&&b.built>=1);
const has=id=>bld(id).length>0;
const node=id=>S.tree.includes(id);
const nameOf=f=>T(DB.names[f.n%DB.names.length]);
const trait=(f,k)=>f.tr.includes(k);
const law=(id,v)=>S.laws[id]===v;
const night=()=>S.tod>.74||S.tod<.04;
const free=n=>!n||S.cut[n.id]!==S.day;
const servings=()=>S.meals.reduce((a,m)=>a+m.n,0);
const maxFolk=20;

function makeFollower(x,z){const used=new Set(S.fol.map(f=>f.n));let n=irand(DB.names.length);while(used.has(n))n=(n+1)%DB.names.length;const keys=Object.keys(DB.traits),a=choice(keys);let b=choice(keys);while(b===a)b=choice(keys);
  return{id:S.nid++,n,sp:choice(SPEC),coat:irand(COAT.length),tr:[a,b],rank:0,faith:law('yabanci','k')?85:60,hun:75,rest:80,sick:0,job:'',x:x===undefined?SPOT.gate.x+rand(-1,1):x,z:z===undefined?SPOT.gate.z+2:z,age:0,life:irand(12)+18,old:0,talked:0,blessed:0,oath:law('yabanci','f')?1:0,low:0}}
function join(f){if(S.fol.length>=maxFolk){gain('kemik',5);return false}f.x=SPOT.gate.x+rand(-1.2,1.2);f.z=SPOT.gate.z+rand(1.6,2.6);S.fol.push(f);hudDirty=true;return true}
function leave(f,why){S.fol.splice(S.fol.indexOf(f),1);S.gone.push(f.n);if(why){say(why.replace('{a}',nameOf(f)),3);SND.play('bad')}hudDirty=true}
const faithAll=v=>{for(const f of S.fol)addFaith(f,v)};
function addFaith(f,v){if(v>0&&trait(f,'kusku'))v*=.6;if(v>0&&trait(f,'yufka'))v*=1.5;f.faith=clamp(f.faith+v,0,100)}
const lean=v=>{S.lean=clamp(S.lean+v,-100,100)};
function devote(v){S.dev+=v;const need=devNeed();if(S.dev>=need){S.dev-=need;S.pts++;say(t('The bell remembers something.','Çan bir şey hatırladı.'),3);SND.play('bell',.2)}hudDirty=true}
const devNeed=()=>18+(S.tree.length+S.pts)*12;

// ---------------------------------------------------------------- what a follower does next
const goTo=(f,x,z,pose,dur,done,tool)=>{f._tx=x+rand(-.15,.15);f._tz=z+rand(-.1,.1);f._pose=pose;f._dur=dur;f._done=done;f._tool=tool;f._st='walk';f._job=1};
const around=(b,r)=>{const a=rand(0,6.28);return[b.x+Math.cos(a)*(r||b.r+.45),b.z+Math.abs(Math.sin(a))*(r||b.r+.35)]};
const speed=f=>More.speed(f)*(trait(f,'calis')?1.25:1)*(node('imece')?1.2:1)*(law('kase','f')?1.2:1)*(1+f.rank*.1)*(f.sick?.6:1);
const bedOf=f=>{let i=S.fol.indexOf(f);for(const b of S.bld){if(b.built<1||!DB.bld[b.type].cap)continue;const c=DB.bld[b.type].cap;if(i<c)return b;i-=c}return null};
function plotWork(f){for(const b of S.bld){if(b.type!=='tarla'||b.built<1||b.claim&&b.claim!==f.id&&S.fol.some(o=>o.id===b.claim&&o._job))continue;if(!b.crop||b.grow>=1||!b.wet)return b}return null}
function harvest(b){Tale.X().harv++;const n=3+(node('bereket')?1:0);gain(b.crop,n);b.crop=null;b.grow=0;b.wet=0}
const nextCrop=()=>['yemis','kok','mantar','basak'].sort((a,b)=>S.res[a]-S.res[b])[0];
function bestRecipe(){const l=Object.entries(DB.rec).filter(([k,r])=>k!=='toy'&&can(r.c)).sort((a,b)=>b[1].q[0]-a[1].q[0]);return l[0]&&l[0][0]}
function cook(id){const r=DB.rec[id];pay(r.c);S.meals.push({r:id,n:r.k*2});S.flags.cooked=1;Tale.X().cooks++;More.mark('cook',id);SND.play('pop')}
function eat(f){const m=S.meals.sort((a,b)=>DB.rec[b.r].q[0]-DB.rec[a.r].q[0])[0];if(!m)return;const r=DB.rec[m.r];if(--m.n<=0)S.meals.shift();f.hun=clamp(f.hun+r.q[0],0,100);addFaith(f,r.q[1]);if(!trait(f,'demir')&&Math.random()<r.s*(trait(f,'hasta')?2:1))f.sick=1,f.sickT=0}
function addMess(x,z){if(S.mess.length<14)S.mess.push({x:x+rand(-.4,.4),z:z+rand(-.3,.3),k:Math.random()<.5?'pellet':'mess2'})}

function decide(f){f._job=0;const bed=bedOf(f),sickWorks=law('hasta','f');
  if(f.faith<=0&&!f.oath&&!law('can','k')){f.low++;if(f.low>2){goTo(f,SPOT.gate.x,SPOT.gate.z+.6,'idle',.1,()=>leave(f,t('{a} has walked away.','{a} çekip gitti.')));return}}else f.low=0;
  if(dance>0){const a=f.id*2.4;goTo(f,SPOT.pot.x+Math.cos(a)*(2+f.id%3*.5),SPOT.pot.z+Math.sin(a)*1.6,'dance',2.5);return}
  if(sermonT>0){const i=S.fol.indexOf(f),row=i/6|0;goTo(f,SPOT.bell.x+(i%6-2.5)*.95,SPOT.bell.z+2.4+row*.9,'pray',3);return}
  if(f.hun<45&&servings()){const p=around(SPOT.pot,1.25);goTo(f,p[0],p[1],'eat',3,()=>eat(f));return}
  // nobody starves beside a cold pot: the hungriest boils grass, for better or worse
  if(f.hun<28&&!servings()){const p=around(SPOT.pot,1.2);goTo(f,p[0],p[1],'work',3.5,()=>{if(!servings())cook('bulamac')},'tSpoon');return}
  if(night()&&!S.awake&&!(trait(f,'gece')&&f.rest>40)){if(bed){const i=S.fol.indexOf(f)%3;goTo(f,bed.x+(DB.bld[bed.type].cap>1?(i-1)*.7:0),bed.z+(DB.bld[bed.type].cap>1?DB.bld[bed.type].r*.7:0),'sleep',4,()=>f.rest=clamp(f.rest+9,0,100))}else goTo(f,SPOT.pot.x+Math.cos(f.id*1.7)*2.4,SPOT.pot.z+Math.abs(Math.sin(f.id*1.7))*1.8+.4,'sleep',4,()=>{f.rest=clamp(f.rest+5,0,100);addFaith(f,-.4)});return}
  if(f.sick&&!sickWorks){const h=bld('sifa')[0];if(h){const p=around(h,h.r+.2);goTo(f,p[0],p[1],'sick',5)}else goTo(f,f.x+rand(-.5,.5),f.z+rand(-.5,.5),'sick',5);return}
  if(f.rest<18&&!S.awake){if(bed)goTo(f,bed.x,bed.z+.2,'sleep',6,()=>f.rest=clamp(f.rest+25,0,100));else goTo(f,f.x,f.z,'sleep',6,()=>f.rest=clamp(f.rest+15,0,100));return}
  if(f.faith<28&&quiet<=0){const s=bld('dinle')[0];if(s&&Math.random()<.6){const p=around(s);goTo(f,p[0],p[1],'sit',5,()=>addFaith(f,law('homur','k')?12:8));return}if(Math.random()<.4){const p=around(SPOT.pot,1.8);goTo(f,p[0],p[1],'grr',4,()=>{if(!law('homur','f'))for(const o of S.fol)if(o!==f&&dist(o,f)<2.5)addFaith(o,trait(f,'dedi')?-4:-1.5);if(law('homur','k'))addFaith(f,5)});return}}
  const elder=f.old&&law('yasli','k');
  if(!elder&&f.hun>12){const sp=speed(f),j=f.job;
    if(j==='dua'){const i=f.id%7;goTo(f,SPOT.bell.x+(i-3)*.6,SPOT.bell.z+1.6+(i%2)*.5,'pray',5/sp,()=>devote((f.faith/55+.45)*(law('ad','f')?1.3:1)*(1+f.rank*.25)*2));return}
    if(j==='odun'){const b=choice(bld('odunluk')),n=b?null:choice(NODES.filter(n=>n.k==='tree'&&free(n)));if(b||n){const p=around(b||n);goTo(f,p[0],p[1],'work',(b?7:12)/sp,()=>gain('odun',b?2:1),'tAxe');return}}
    if(j==='tas'){const b=choice(bld('ocak')),n=b?null:choice(NODES.filter(n=>n.k==='rock'));if(b||n){const p=around(b||n);goTo(f,p[0],p[1],'work',(b?9:14)/sp,()=>gain('tas',1),'tHoe');return}}
    if(j==='bez'&&has('tezgah')){const p=around(bld('tezgah')[0]);goTo(f,p[0],p[1],'work',14/sp,()=>gain('bez',1),'tSpoon');return}
    if(j==='tarla'){const b=plotWork(f);if(b){b.claim=f.id;goTo(f,b.x,b.z+.5,'work',3/sp,()=>{if(!b.crop){b.crop=nextCrop();b.grow=0;b.wet=0}else if(b.grow>=1)harvest(b);else b.wet=1;b.claim=0},'tHoe');return}}
    if(j==='temiz'&&S.mess.length||trait(f,'titiz')&&S.mess.length>2){const m=S.mess.slice().sort((a,b)=>dist(a,f)-dist(b,f))[0];goTo(f,m.x,m.z+.2,'work',2.4/sp,()=>{const i=S.mess.indexOf(m);if(i>=0)S.mess.splice(i,1)},'tBroom');return}
    if(j==='asci'){const r=servings()<S.fol.length+2&&bestRecipe();if(r){const p=around(SPOT.pot,1.15);goTo(f,p[0],p[1],'work',5/sp,()=>{if(can(DB.rec[r].c))cook(r)},'tSpoon');return}}
    const u=S.bld.find(b=>b.built<1);if(u){const p=around(u);goTo(f,p[0],p[1],'work',2,()=>{u.built=Math.min(1,u.built+2*sp/u.need);if(u.built>=1){SND.play('build')}},'tHoe');return}}
  // nothing to do: stroll, sit, chat
  const a=rand(0,6.28),r=rand(2,7);goTo(f,clamp(Math.cos(a)*r*1.3,-10,10),clamp(Math.sin(a)*r,-6,7),Math.random()<.3?'sit':'idle',rand(2,5),()=>{if(Math.random()<(trait(f,'pasak')?.45:.18)&&!night()){if(has('hela')&&Math.random()<.85)return;addMess(f.x,f.z)}})}

function follow(f,dt){
  const sleeping=f._st==='do'&&f._pose==='sleep';
  if(S.empty<S.day)f.hun=clamp(f.hun-dt*.23*(trait(f,'obur')?1.5:trait(f,'kanaat')?.6:1)*(More.perk(f,'tok')?.65:1)*(law('kase','k')?.75:1),0,100);
  f.rest=clamp(f.rest+dt*(sleeping?(bedOf(f)?1.6:.6):-.3*(trait(f,'uyku')?1.5:1)),0,100);
  let d=.04*(trait(f,'inan')?.5:1)*(1-bld('bayrak').length*.06)*(S.mess.length>4?1.8:1)*(f.hun<20?3:1);if(quiet>0)d=0;addFaith(f,-d*dt);
  if(trait(f,'nese')&&Math.random()<dt*.05)for(const o of S.fol)if(o!==f&&dist(o,f)<3)addFaith(o,1);
  if(f.sick){f.sickT=(f.sickT||0)+dt*(has('sifa')?2:1)*(law('hasta','k')?2:1);if(f.sickT>110){f.sick=0;f.sickT=0}}else if(S.mess.length>5&&Math.random()<dt*.001*S.mess.length*(trait(f,'hasta')?2:1))f.sick=1;
  if(f.hun<=0){f.starve=(f.starve||0)+dt;if(f.starve>100){f.starve=0;if(f.faith<30&&!f.oath&&!law('can','k')){leave(f,t('{a} left to look for supper.','{a} akşam yemeği aramaya gitti.'));return}f.sick=1}}
  if(!f._st)decide(f);
  if(f._st==='walk'){const dx=f._tx-f.x,dz=f._tz-f.z,l=Math.hypot(dx,dz),v=(f.old?.9:1.5)*(f.sick?.6:1)*(S.awake?1.15:1)*(dance>0?1.6:1);if(l<v*dt+.02){f.x=f._tx;f.z=f._tz;f._st='do';f._left=f._dur}else{f.x+=dx/l*v*dt;f.z+=dz/l*v*dt;f._face=dx<0?-1:1}f._stuck=(f._stuck||0)+dt;if(f._stuck>25){f._st='';f._stuck=0}}
  else if(f._st==='do'){f._stuck=0;f._left-=dt;if(f._left<=0){f._st='';if(f._done){f._done();if(f._job&&f._pose!=='sleep'&&f._pose!=='sit')More.grow(f,.6)}}else if(night()&&!S.awake&&f._pose!=='sleep'&&f._left>4)f._st=''}
}

// ---------------------------------------------------------------- the days
function newDay(){S.day++;S.tod=0;S.awake=0;S.riteN=0;
  if(law('gece','k'))faithAll(8);if(law('gece','f'))for(const f of S.fol)f.rest=100;if(has('dilek'))faithAll(5);if(has('heykel'))faithAll(4);
  if(S.spare[0]==='k')gain('yemis',3);
  for(const f of S.fol.slice()){f.age++;if(!f.old&&f.age>f.life){f.old=1;say(t('{a} has grown old.','{a} yaşlandı.').replace('{a}',nameOf(f)),3)}
    if(f.old&&law('yasli','f')){gain('kemik',6);leave(f,t('{a} took the high road.','{a} yukarı yola gitti.'));continue}
    if(f.old&&law('yasli','k'))faithAll(1.5);
    if(f.old&&f.age>f.life+7){S.mourn++;leave(f,t('{a} did not wake up.','{a} bu sabah uyanmadı.'));if(has('mezar'))gain('kemik',2)}}
  if(S.fol.length<3&&S.runs&&Math.random()<.6){join(makeFollower());say(t('A traveller wandered in.','Bir yolcu obaya sığındı.'),3)}
  if(!S.lawQ&&S.fol.length>=2&&S.day>=S.lawDay){const l=DB.laws.filter(l=>!S.laws[l.id]);if(l.length){S.lawQ=choice(l).id;S.lawDay=S.day+2;say(t('A question waits at the bell.','Çanda bir soru bekliyor.'),3)}}
  SND.play('bell',.12);save();hudDirty=true}

// ---------------------------------------------------------------- the happenings
async function happening(){const pool=DB.ev.filter(e=>S.fol.length>=(e.q[0].includes('{b}')?2:1)&&e.id!==S.lastEv);if(!pool.length)return;const e=choice(pool);S.lastEv=e.id;
  const l=shuffle(S.fol.slice()),a=l[0],b=l[1]||l[0],fill=s=>T(s).replace(/\{a\}/g,nameOf(a)).replace(/\{b\}/g,nameOf(b));
  SND.play('page');const cost=c=>c?' · '+Object.entries(c).map(([k,n])=>n+' '+T(DB.res[k])).join(', '):'';
  const k=await ask(nameOf(a),`<p>${fill(e.q)}</p>`,['a','b'].map(k=>({k,n:fill(e[k].n),d:e[k].c?cost(e[k].c).slice(3):'',off:e[k].c&&!can(e[k].c)})));
  const o=e[k];if(o.c)pay(o.c);lean(o.l*3);
  for(const[key,v]of Object.entries(o.e||{})){if(key==='f1')addFaith(a,v);else if(key==='f2')addFaith(b,v);else if(key==='fall')faithAll(v);else if(key==='dev')devote(v);else if(key==='rec'){for(let i=0;i<v;i++)join(makeFollower())}else if(key==='meal'){if(v>0)S.meals.push({r:'bulamac',n:v});else if(S.meals.length&&--S.meals[0].n<=0)S.meals.shift()}else if(key==='temiz')S.mess=[];else if(key==='rest')a.rest=clamp(a.rest+v,0,100);else if(DB.res[key])gain(key,v)}
  await talk([[null,[fill(o.r),fill(o.r)]]]);hudDirty=true}

// ---------------------------------------------------------------- sheets
const bar=(n,v,c)=>`<div class="bar"><em>${n}</em><i><s style="width:${clamp(v,0,100)}%;background:${c}"></s></i></div>`;
const jobsFor=()=>Object.entries(DB.jobs).filter(([k,j])=>!j.b||has(j.b));
function jobButtons(f){return`<div class="row">${jobsFor().map(([k,j])=>`<button class="btn ${f.job===k?'on':''}" style="min-width:0;padding:7px 10px" data-k="j" data-v="${k}">${T(j.n)}</button>`).join('')}<button class="btn ${f.job?'':'on'}" style="min-width:0;padding:7px 10px" data-k="j" data-v="">${t('Free','Boş')}</button></div>`}
const mood=f=>f.sick?'sick':f.hun<30?'hun':f.rest<25?'tired':f.faith<30?'grr':night()?'night':S.mess.length>5?'dirt':S.lean>40&&Math.random()<.6?'kind':S.lean<-40&&Math.random()<.6?'fear':'ok';
function folkSheet(f,line){if(line===undefined){line=T(choice(DB.chat[mood(f)]));SND.play('say',f.id);
    if(f.talked!==S.day){f.talked=S.day;S.flags.talked=1;addFaith(f,8*(law('ad','k')?1.5:law('ad','f')?.5:1));devote(1)}}
  const sp=t(f.sp,{sheep:'koyun',goat:'keçi',hare:'tavşan',fox:'tilki',hog:'kirpi',bear:'ayı',cat:'kedi',owl:'baykuş',crow:'karga',badger:'porsuk',deer:'geyik',mole:'köstebek'}[f.sp]);
  const x=More.talkPart(f,()=>folkSheet(f,line));
  sheet(nameOf(f)+(f.old?' · '+t('elder','yaşlı'):''),`<p><i>“${line}”</i></p>${x.html}<p class="dim">${sp}${f.rank?' · '+t('rank ','rütbe ')+f.rank:''} · ${f.tr.map(k=>`<b>${T(DB.traits[k].n)}</b> (${T(DB.traits[k].d).toLowerCase()})`).join(', ')}</p>${bar(t('Faith','İnanç'),f.faith,'#c08fce')}${bar(t('Fed','Tokluk'),f.hun,'#ffb347')}${bar(t('Rest','Dinçlik'),f.rest,'#f3e6ca')}${jobButtons(f)}`,
    {...x.on,j:v=>{f.job=v;f._st='';S.flags.jobbed=1;folkSheet(f,line)},b:()=>{f.blessed=S.day;addFaith(f,10);SND.play('heart');folkSheet(f,line)}},`${x.foot}${f.blessed!==S.day?`<button class="btn" data-k="b">${t('Bless','Okşa')}</button>`:''}<button class="btn go" data-k="x">${t('Done','Tamam')}</button>`)}
function herdSheet(){if(!S.fol.length){sheet(t('The herd','Sürü'),`<p>${t('Nobody yet. Somebody is waiting beyond the gate.','Henüz kimse yok. Kapının ardında bekleyenler var.')}</p>`,{});return}
  sheet(t('The herd','Sürü')+` · ${S.fol.length}`,S.fol.map(f=>`<div class="it"><div><b>${nameOf(f)}</b> <small>${t('faith','inanç')} ${f.faith|0} · ${t('fed','tok')} ${f.hun|0}${f.sick?' · '+t('sick','hasta'):''}${f.old?' · '+t('old','yaşlı'):''}</small></div><button class="btn" data-k="j" data-v="${f.id}">${f.job?T(DB.jobs[f.job].n):t('Free','Boş')} ${img('@down')}</button></div>`).join(''),
    {j:v=>{const f=S.fol.find(f=>f.id==v),l=['',...jobsFor().map(a=>a[0])];f.job=l[(l.indexOf(f.job)+1)%l.length];f._st='';S.flags.jobbed=1;const y=veil.firstChild.scrollTop;herdSheet();veil.firstChild.scrollTop=y}})}
function potSheet(){sheet(t('The pot','Kazan')+` · ${servings()} ${t('bowls','kâse')}`,Object.entries(DB.rec).filter(([k])=>k!=='toy').map(([k,r])=>`<div class="it">${img('b_hun')}<div><b>${T(r.n)}</b><small>${T(r.d)} · ${r.k*2} ${t('bowls','kâse')}</small><small>${Object.keys(r.c).length?costHTML(r.c):t('costs nothing','bedava')}</small></div><button class="btn go" data-k="c" data-v="${k}" ${can(r.c)?'':'disabled'}>${t('Cook','Pişir')}</button></div>`).join(''),
  {c:v=>{cook(v);const y=veil.firstChild.scrollTop;potSheet();veil.firstChild.scrollTop=y}})}

function buildSheet(){const g={};for(const[k,b]of Object.entries(DB.bld)){(g[b.g]=g[b.g]||[]).push([k,b])}
  sheet(t('Build','Yapı'),Object.entries(g).map(([gk,l])=>`<h2>${T(DB.grp[gk])}</h2>`+l.map(([k,b])=>{const locked=b.t&&!node(b.t),full=b.max&&S.bld.filter(x=>x.type===k).length>=b.max;return`<div class="it">${img(BPIC[k])}<div><b>${T(b.n)}</b><small>${locked?t('The bell has not remembered it yet','Çan henüz hatırlamadı'):T(b.d)}</small><small>${costHTML(b.c)}</small></div><button class="btn go" data-k="b" data-v="${k}" ${locked||full||!can(b.c)?'disabled':''}>${full?t('Full','Dolu'):t('Place','Koy')}</button></div>`}).join('')).join(''),
  {b:v=>{shut();place={type:v,x:me.x,z:me.z+1.6}}})}
function fits(x,z,type){const r=DB.bld[type].r;if((x/RX)**2+(z/RZ)**2>1)return false;const near=(o,rr)=>Math.hypot(o.x-x,o.z-z)<r+rr;
  if(near(Tale.NINE_SPOT,.8)||Object.values(SPOT).some(s=>near(s,s.r))||NODES.some(n=>near(n,n.r*.7)))return false;return!S.bld.some(b=>near(b,DB.bld[b.type].r*.8))}
function doPlace(){const b=DB.bld[place.type];if(!fits(place.x,place.z,place.type)||!can(b.c)){SND.play('bad');return}pay(b.c);const sum=Object.values(b.c).reduce((a,n)=>a+n,0);
  S.bld.push({type:place.type,x:+place.x.toFixed(2),z:+place.z.toFixed(2),built:0,need:2+sum*.28,grow:0});SND.play('build');if(b.g==='uyku')S.flags.bed=1;if(place.type==='tarla')S.flags.field=1;place=null;hudDirty=true;save()}
function bldSheet(b){const d=DB.bld[b.type];sheet(T(d.n),`<p>${T(d.d)}</p>${b.type==='mezar'&&S.gone.length?`<p class="dim">${S.gone.slice(-12).map(n=>T(DB.names[n%DB.names.length])).join(', ')}</p>`:''}`,
  {r:()=>{S.bld.splice(S.bld.indexOf(b),1);for(const[k,n]of Object.entries(d.c))gain(k,n>>1);shut()},q:()=>{quiet=60;shut();say(t('Not a grumble to be heard.','Çıt çıkmıyor.'));lean(-6)}},
  `${b.type==='tahta'?`<button class="btn" data-k="q">${t('Hang the board','Tahtayı as')}</button>`:''}<button class="btn" data-k="r">${t('Take down','Sök')}<small>${t('half comes back','yarısı geri')}</small></button><button class="btn go" data-k="x">${t('Close','Kapat')}</button>`)}
function plotSheet(b){sheet(t('What shall grow?','Ne ekilsin?'),`<div class="row">${['yemis','kok','mantar','basak'].map(k=>`<button class="btn" data-k="p" data-v="${k}">${img('i_'+k,'style="width:36px;margin:auto"')}${T(DB.res[k])}</button>`).join('')}</div>`,{p:v=>{b.crop=v;b.grow=0;b.wet=1;SND.play('pop');shut()}})}

// ---------------------------------------------------------------- the bell
function bellSheet(){const riteMax=law('can','f')?2:1;const q=S.lawQ&&DB.laws.find(l=>l.id===S.lawQ);
  const whole=S.spirit.length>=4&&!S.ended;
  sheet(t('The bell','Çan'),`${bar(t('Devotion','Adanmışlık'),S.dev/devNeed()*100,'#ffb347')}<p class="dim">${t('Followers who pray fill it.','Dua edenler doldurur.')}</p>${q?`<p><b>${T(q.q)}</b></p>`:''}`,
   {s:sermon,r:riteSheet,m:treeSheet,l:()=>lawAsk(q),e:()=>{shut();Main.ending()}},
   `${whole?`<button class="btn go" data-k="e">${t('The bell is whole','Çan tamam')}</button>`:''}${q?`<button class="btn go" data-k="l">${t('Answer','Cevapla')}</button>`:''}<button class="btn ${S.sermon!==S.day&&S.fol.length?'go':''}" data-k="s" ${S.sermon===S.day||!S.fol.length?'disabled':''}>${t('Sermon','Vaaz')}</button><button class="btn" data-k="r" ${(S.riteN||0)>=riteMax||!S.fol.length?'disabled':''}>${t('Rites','Törenler')}</button><button class="btn" data-k="m">${t('Memory','Hafıza')}${S.pts?` (${S.pts})`:''}</button><button class="btn" data-k="x">${t('Close','Kapat')}</button>`)}
async function sermon(){S.sermon=S.day;Tale.X().serm++;shut();sermonT=9;for(const f of S.fol)f._st='';SND.play('bigbell');
  const line=choice(S.lean<-20?DB.sermonF:DB.sermon);await talk([[[B_[0],B_[1]],line]]);say(t('The herd listens.','Sürü dinliyor.'),2.5);
  for(const f of S.fol){addFaith(f,(trait(f,'kulak')?18:9));f.blessed=f.blessed}devote(6+S.fol.length*3);S.flags.sermon=1;save()}
function treeSheet(){const open=(k,n)=>!node(k)&&(!n.p||node(n.p));const l=Object.entries(DB.tree).sort((a,b)=>a[1].y-b[1].y||a[1].x-b[1].x);
  sheet(t('What the bell remembers','Çanın hatırladıkları')+` · ${S.pts}`,`<div class="tree">${l.map(([k,n])=>`<button class="${node(k)?'got':open(k,n)?(S.pts?'can':''):'shut'}" data-k="n" data-v="${k}">${img(TPIC[k])}<b>${T(n.n)}</b><small>${T(n.d)}</small></button>`).join('')}</div>`,
   {n:v=>{const n=DB.tree[v];if(S.pts&&open(v,n)){S.pts--;S.tree.push(v);SND.play('win');treeSheet()}else SND.play('bad')},b:bellSheet},`<button class="btn" data-k="b">${t('Back','Geri')}</button>`)}
async function lawAsk(q){shut();const k=await ask(T(q.q),'',['k','f'].map(k=>({k,n:T(q[k].n),d:T(q[k].d)})));S.laws[q.id]=k;S.lawQ=null;lean(k==='k'?10:-10);SND.play('bell',.2);save();hudDirty=true}
function riteSheet(){const l=Object.entries(DB.rites);sheet(t('Rites','Törenler'),l.map(([k,r])=>{const wait=(S.cd[k]||0)-S.day,off=wait>0||!can(r.c)||k==='yas'&&!S.mourn||k==='geri'&&S.fol.length<2;return`<div class="it"><div><b>${T(r.n)}</b><small>${T(r.d)}</small><small>${costHTML(r.c)}${wait>0?t(`in ${wait} days`,`${wait} gün sonra`):''}</small></div><button class="btn go" data-k="r" data-v="${k}" ${off?'disabled':''}>${t('Hold','Yap')}</button></div>`}).join(''),
  {r:v=>{const r=DB.rites[v];if(r.who)sheet(T(r.n),S.fol.filter(f=>v!=='ad'||f.rank<4).map(f=>`<div class="it"><div><b>${nameOf(f)}</b> <small>${t('rank','rütbe')} ${f.rank} · ${t('faith','inanç')} ${f.faith|0}</small></div><button class="btn go" data-k="w" data-v="${f.id}">${t('This one','Bu')}</button></div>`).join(''),{w:id=>rite(v,S.fol.find(f=>f.id==id))});else rite(v)},b:bellSheet},`<button class="btn" data-k="b">${t('Back','Geri')}</button>`)}
function rite(k,who){const r=DB.rites[k];shut();More.mark('rite');Tale.X().rites++;pay(r.c);S.cd[k]=S.day+r.cd;S.riteN=(S.riteN||0)+1;lean(r.l*4);SND.play('bigbell');
  if(k==='toy'){for(const f of S.fol)f.hun=100;faithAll(20);dance=10}
  if(k==='ates'){faithAll(16);dance=12}
  if(k==='ad'&&who){who.rank=Math.min(4,who.rank+1);addFaith(who,30);devote(6);dance=4;say(nameOf(who)+' · '+t('rank ','rütbe ')+who.rank,2.5)}
  if(k==='yas'){faithAll(6+S.mourn*6);S.mourn=0;sermonT=8}
  if(k==='bos'){S.empty=S.day+1;faithAll(-8)}
  if(k==='uykusuz')S.awake=1;
  if(k==='geri'&&who){S.gift=Math.min(3,(S.gift||0)+1);gain('kemik',8);leave(who,t('{a} walked up the mountain.','{a} dağa yürüdü.'));faithAll(-8)}
  if(k==='korku'){quiet=120;for(const f of S.fol)f.faith=Math.max(f.faith,45)}
  for(const f of S.fol)f._st='';save()}

// ---------------------------------------------------------------- the gate, the tent, the magpie
const beaten=k=>S.spirit.includes(k);
const open=k=>k===0||beaten(k-1);
function needFor(k){return S.guard.includes(k)?DB.land[k].boss:DB.land[k].need}
async function gateSheet(){const rows=DB.land.map((l,k)=>{if(!open(k))return'';const done=beaten(k),g=S.guard.includes(k),need=needFor(k),ok=S.fol.length>=need;
  const free=k===0&&!S.fol.length&&!g,shut_=g&&!Tale.spiritOpen(k);
  return`<div class="it">${img('i_'+l.m)}<div><b>${T(l.n)}</b><small>${done?t('The quarter of the tongue is yours','Dil parçası sende'):g?T(l.s)+' '+T(l.hold):t('Gatehouse guarded by ','Bekçisi: ')+T(l.g)}</small><small>${done?'':shut_?t('Its gate opens later in the tale','Kapısı masalın ilerisinde açılır'):ok||free?'':t(`${need} souls needed`,`${need} can gerek`)}</small></div>${g||done?`<button class="btn" data-k="a" data-v="${k}">${t('Scout','Akın')}<small>${t('bring souls','can topla')}</small></button>`:''}${done?'':`<button class="btn go" data-k="g" data-v="${k}" ${(ok||free)&&!shut_?'':'disabled'}>${g?T(l.s).split(' ')[0]:t('Go','Gir')}</button>`}</div>`}).join('');
  sheet(T(K_),`<p><i>“${T(choice(DB.keeper))}”</i></p>${rows}${More.winterRow()}`,{h:()=>{More.winter();gateSheet()},g:v=>{shut();save();Run.start(+v)},a:v=>{shut();save();Run.start(+v,'guard')}})}
function tentSheet(){const cl=Object.entries(DB.cloak).map(([k,c])=>{const owned=S.cloaks.includes(k),loom=node('tezgah');return`<div class="it"><div><b>${T(c.n)}</b><small>${T(c.d)}</small>${owned?'':`<small>${loom?costHTML(c.c):t('Needs the loom','Tezgâh ister')}</small>`}</div><button class="btn ${S.cloak===k?'on':'go'}" data-k="c" data-v="${k}" ${!owned&&(!loom||!can(c.c))?'disabled':''}>${S.cloak===k?t('Worn','Üstünde'):owned?t('Wear','Giy'):t('Sew','Dik')}</button></div>`}).join('');
  sheet(t('Your tent','Çadırın'),cl,{y:()=>More.relicSheet(tentSheet),d:()=>More.book('ach',tentSheet),c:v=>{if(!S.cloaks.includes(v)){pay(DB.cloak[v].c);S.cloaks.push(v);SND.play('card')}S.cloak=v;tentSheet()},z:()=>{shut();say(t('You sleep.','Uyudun.'));for(const f of S.fol){f.rest=100;if(S.empty<S.day)f.hun=clamp(f.hun-20,0,100)}for(const b of S.bld)if(b.type==='tarla'&&b.wet)b.grow=Math.min(1,b.grow+.5);newDay()}},
   `${S.tod>.55?`<button class="btn" data-k="z">${t('Sleep till morning','Sabaha kadar uyu')}</button>`:''}<button class="btn" data-k="y">${t('Keepsakes','Yadigârlar')}</button><button class="btn" data-k="d">${t('Notebook','Defter')}</button><button class="btn go" data-k="x">${t('Close','Kapat')}</button>`)}
function magSheet(){const goods=[['bez',2,6],['odun',5,3],['tas',5,4],['yemis',5,3],['mantar',4,4],['basak',4,4],['kok',4,3]];
  const sells=[['orak','w',30,S.guard.includes(1)],['yelpaze','w',45,S.guard.includes(2)],['diken','c',25,true],['kat','c',30,S.guard.includes(0)],['yun','c',40,S.guard.includes(1)],['bicak','c',45,S.guard.includes(2)]].filter(g=>g[3]&&!(g[1]==='w'?S.weps:S.curses).includes(g[0]));
  sheet(T(M_),`<p><i>“${T(choice(DB.mag))}”</i></p>${sells.map(g=>{const d=(g[1]==='w'?DB.weap:DB.curse)[g[0]];return`<div class="it">${img(g[1]==='w'?'w_'+g[0]:'@u_'+g[0])}<div><b>${T(d.n)}</b><small>${T(d.d)}</small><small>${costHTML({kemik:g[2]})}</small></div><button class="btn go" data-k="w" data-v="${g[0]},${g[1]},${g[2]}" ${can({kemik:g[2]})?'':'disabled'}>${t('Buy','Al')}</button></div>`}).join('')}${goods.map(g=>`<div class="it">${img('i_'+g[0])}<div><b>${g[1]} ${T(DB.res[g[0]])}</b><small>${costHTML({kemik:g[2]})}</small></div><button class="btn" data-k="b" data-v="${g[0]},${g[1]},${g[2]}" ${can({kemik:g[2]})?'':'disabled'}>${t('Buy','Al')}</button></div>`).join('')}`,
   {w:v=>{const[id,k,p]=v.split(',');pay({kemik:+p});(k==='w'?S.weps:S.curses).push(id);SND.play('pick');magSheet()},b:v=>{const[k,n,p]=v.split(',');pay({kemik:+p});gain(k,+n);SND.play('pick');const y=veil.firstChild.scrollTop;magSheet();veil.firstChild.scrollTop=y}})}

// ---------------------------------------------------------------- what is in front of the ram
function find(){let best=null,bd=1e9;const look=(o,r,k,ic,label)=>{const d=Math.hypot(o.x-me.x,o.z-me.z)-r;if(d<bd&&d<1){bd=d;best={k,o,ic,label}}};
  for(const f of S.fol)look(f,.25,'fol','b_hrt',nameOf(f));
  for(const m of S.mess)look(m,0,'mess','b_sick',t('Sweep','Süpür'));
  look(SPOT.pot,1,'pot','b_hun',t('Cook','Pişir'));look(SPOT.bell,1.3,'bell','i_zil',t('Bell','Çan'));
  look(SPOT.gate,1.9,'gate','mark',t('Gate','Kapı'));look(SPOT.keep,.8,'gate','mark',t('Gate','Kapı'));look(SPOT.tent,1.5,'tent','i_bez',t('Tent','Çadır'));
  if(S.runs)look(SPOT.mag,1,'mag','i_kemik',t('Trade','Takas'));
  More.findSpot(look);Tale.findSpot(look);
  for(const n of NODES)if(free(n))look(n,n.r,n.k,n.k==='tree'?'i_odun':n.k==='rock'?'i_tas':'i_yemis',n.k==='tree'?t('Chop','Kes'):n.k==='rock'?t('Break','Kır'):t('Pick','Topla'));
  for(const b of S.bld){if(b.built<1)look(b,DB.bld[b.type].r,'site','tHoe',t('Raise','Dik'));else if(b.type==='tarla')look(b,.55,'plot',b.crop?'i_'+b.crop:'sprout',!b.crop?t('Sow','Ek'):b.grow>=1?t('Reap','Biç'):b.wet?t('Field','Tarla'):t('Water','Sula'));else look(b,DB.bld[b.type].r*.6,'bld',BPIC[b.type],T(DB.bld[b.type].n))}
  return best}
const BPIC={dosek:'bed',yurt:'yurt',tarla:'plot',odunluk:'woodlot',ocak:'quarry',hela:'hela',sifa:'heal',ambar:'store',tezgah:'loom',kule:'tower',dilek:'wish',dinle:'listen',tahta:'stocks',mezar:'grave',fener:'lamp',bayrak:'bunt',kilim:'rug',heykel:'statue'};
const TPIC={hela:'hela',odunluk:'woodlot',yurt:'yurt',ocak:'quarry',sifa:'heal',dilek:'wish',ambar:'store',tezgah:'loom',dinle:'listen',kule:'tower',bereket:'@t_bereket',mezar:'grave',imece:'@t_imece',ikikart:'@t_ikikart',heykel:'statue'};
const HOLD={tree:1,rock:1,site:1,bush:1,mess:1};
function use(c){const o=c.o;me.act=.28;
  if(c.k==='fol')folkSheet(o);else if(c.k==='pot')potSheet();else if(c.k==='bell')bellSheet();else if(c.k==='gate')gateSheet();else if(c.k==='tent')tentSheet();else if(c.k==='mag')magSheet();else if(c.k==='pond')More.cast();else if(c.k==='nine')Tale.nine();else if(c.k==='bld')bldSheet(o);
  else if(c.k==='mess'){const i=S.mess.indexOf(o);if(i>=0){S.mess.splice(i,1);SND.play('swing');devote(.3)}}
  else if(c.k==='tree'||c.k==='rock'){o.hits=(o.hits||0)+1;o.shake=.25;SND.play(c.k==='tree'?'chop':'mine');if(o.hits>=(c.k==='tree'?3:4)){o.hits=0;gain(c.k==='tree'?'odun':'tas',c.k==='tree'?4:3);S.cut[o.id]=S.day;S.flags.wood=1;SND.play('pick')}}
  else if(c.k==='bush'){S.cut[o.id]=S.day;gain('yemis',3);gain(Math.random()<.5?'kok':'mantar',2);SND.play('pick')}
  else if(c.k==='site'){o.built=Math.min(1,o.built+1.1/o.need*2);SND.play('chop');if(o.built>=1)SND.play('build')}
  else if(c.k==='plot'){if(!o.crop)plotSheet(o);else if(o.grow>=1){harvest(o);SND.play('pick')}else if(!o.wet){o.wet=1;SND.play('pop')}else say(T(DB.res[o.crop])+' · %'+(o.grow*100|0))}}

// ---------------------------------------------------------------- the next thing to do
function goal(){const g=DB.goal,n=S.fol.length;
  if(S.lawQ)return T(g.law);if(S.fol.some(f=>f.hun<35)&&!servings())return T(g.cook);
  const tale=Tale.goal();if(tale)return`<b>${tale.head}</b><br>${tale.text}`;
  if(S.spirit.length>=4&&!S.ended)return T(g.end);
  if(S.lawQ)return T(g.law);
  if(!n)return T(g.run);
  const hungry=S.fol.some(f=>f.hun<50);if(hungry&&!servings())return T(g.cook);
  if(!S.flags.talked)return T(g.talk).replace('{a}',nameOf(S.fol[0]));
  if(!S.bld.some(b=>DB.bld[b.type].cap))return S.res.odun<4?T(g.wood):T(g.bed);
  const idle=S.fol.find(f=>!f.job&&!f.old);if(idle&&!S.flags.jobbed)return T(g.job).replace('{a}',nameOf(idle));
  if(!S.flags.sermon)return T(g.sermon);
  if(!S.bld.some(b=>b.type==='tarla'))return T(g.field);
  for(let k=0;k<4;k++)if(open(k)&&!beaten(k)){const need=needFor(k);if(n<need)return T(g.folk).replace('{n}',need);return S.guard.includes(k)?T(g.spirit).replace('{s}',T(DB.land[k].s)):T(g.run)}
  return T(g.sermon)}

// ---------------------------------------------------------------- a step of the clock
function update(dt){T_+=dt;const[ax,ay,m]=axis();me.cd-=dt;me.act=Math.max(0,me.act-dt);
  me.mv=lerp(me.mv,m>.15?1:0,Math.min(1,dt*10));if(m>.1){const v=3.9;me.x+=ax*v*dt;me.z+=ay*v*dt;if(Math.abs(ax)>.2)me.face=ax<0?-1:1;me.t+=dt;if((me.step=(me.step||0)+dt)>.28){me.step=0;SND.play('step')}}else me.t+=dt*.4;
  const e=Math.hypot(me.x/RX,me.z/RZ);if(e>1){me.x/=e;me.z/=e}
  for(const s of[SPOT.bell,SPOT.pot,SPOT.tent,SPOT.pond]){const dx=me.x-s.x,dz=me.z-s.z,d=Math.hypot(dx,dz),R=s.r*.65;if(d<R&&d>.001){me.x=s.x+dx/d*R;me.z=s.z+dz/d*R}}
  S.tod+=dt/DAY;if(S.tod>=1)newDay();
  SND.music(night()?'night':'camp');
  if(dance>0)dance-=dt;if(quiet>0)quiet-=dt;if(sermonT>0)sermonT-=dt;
  for(const f of S.fol.slice())follow(f,dt);
  More.campUpdate(dt);if((taleT+=dt)>.7){taleT=0;Tale.update()}
  for(const b of S.bld)if(b.type==='tarla'&&b.crop&&b.wet)b.grow=Math.min(1,b.grow+dt/(DAY*.45));
  for(const n of NODES)if(n.shake>0)n.shake-=dt;
  if(S.fol.length){S.evT-=dt;if(S.evT<=0&&!night()){S.evT=rand(80,130);happening();return}}
  if((saveT+=dt)>6){saveT=0;save()}
  // the buttons
  if(place){const b=DB.bld[place.type];place.x=clamp(me.x+me.face*.2,-RX,RX);place.z=me.z+b.r+.7;setButton(0,'mark',t('Set','Koy'),!fits(place.x,place.z,place.type));setButton(1,'@cross',t('Cancel','Vazgeç'));setButton(2,'','',true);$('b2').hidden=true;
    if(took(0))doPlace();if(took(1))place=null;took(2);return}
  $('b2').hidden=false;target=find();setButton(0,target?target.ic:'b_ask',target?target.label:'',!target);setButton(1,'@hammer',t('Build','Yapı'));setButton(2,'h_sheep',t('Herd','Sürü')+' '+S.fol.length);
  if(took(0)&&target){use(target);me.cd=.34}else if(In.b[0]&&target&&HOLD[target.k]&&me.cd<=0){use(target);me.cd=.34}
  if(took(1))buildSheet();if(took(2))herdSheet()}

// ---------------------------------------------------------------- the stage
function scenery(){if(decor)return decor;const r=ART.rng(9),d=[];
  for(let i=0;i<12;i++)d.push(['hill'+(1+i%3),-22+i*4+r()*2,-11-(i%3)*1.2,1.5+r()*.5]);
  for(let i=0;i<30;i++){const s=i%2?1:-1,x=s*(13.6+r()*3),z=-9+i*.66+r();d.push(['tree'+(1+i%3),x,z,.8+r()*.4])}
  for(let i=0;i<14;i++){const x=-15+i*2.3+r();if(Math.abs(x)>3)d.push(['tree3',x,-10.2-r(),.8+r()*.4])}
  for(let i=0;i<10;i++)d.push(['fgrass',-17+i*3.8,10.9+r()*.4,1.1]);
  for(let i=0;i<7;i++){const x=-11.5+i*1.6;d.push(['fence',x<-2?x:x+14,-8.6+r()*.3,1])}
  for(let i=0;i<150;i++){const x=(r()-.5)*27,z=(r()-.5)*19,e=x*x/13+z*z/9;if(e<1.3||Math.abs(x)<1.1&&z<0||Math.abs(z+.8)<.9&&Math.abs(x)<9)continue;d.push([r()<.2?'flower':'grass',x,z,(r()<.2?.7:.5)+r()*.4])}
  return decor=d}
function lights(n){const L=G.env.lights;L.push({x:SPOT.pot.x,z:SPOT.pot.z,r:3.4+Math.sin(T_*9)*.08,c:[1,.6,.25],i:.35+n*.7});
  if(n>.15){L.push({x:SPOT.tent.x,z:SPOT.tent.z+.8,r:3,c:[1,.55,.3],i:.7*n});L.push({x:SPOT.bell.x,z:SPOT.bell.z+.6,r:3,c:[.7,.45,.9],i:.55*n});L.push({x:me.x,z:me.z,r:2.6,c:[.85,.7,.8],i:.5*n});L.push({x:SPOT.gate.x,z:SPOT.gate.z+1,r:3,c:[.9,.3,.25],i:.6*n});
    for(const b of bld('fener'))L.push({x:b.x,z:b.z,r:3.2,c:[1,.7,.35],i:.95*n})}}
function env(){const t=S.tod,e=G.env,k=t<.08?1-t/.08:t<.6?0:t<.76?(t-.6)/.16:1,dusk=Math.max(0,1-Math.abs(t-.64)/.12);
  const mix=(a,b)=>a.map((v,i)=>lerp(v,b[i],k));
  e.amb=mix([1.04,.99,1],[.46,.4,.66]);e.amb[1]-=dusk*.14;e.amb[2]-=dusk*.18;
  e.sky0=mix([.66,.36,.56],[.2,.08,.3]);e.sky1=mix([.3,.14,.36],[.07,.02,.12]);e.sky0[0]+=dusk*.25;e.sky0[1]+=dusk*.04;
  e.fog=mix([.42,.22,.46],[.12,.05,.2]);e.night=k;e.shade=lerp(.42,.3,k);e.sx=lerp(-.55,.6,clamp(t/.7,0,1));e.sz=.32;return k}
function drawBld(b){const d=DB.bld[b.type],k=b.built;
  if(k<1){G.plate(b.x,0,b.z,0,-.16);G.part('scaf',mat(0,0,0,clamp(d.r,.6,1.2)));G.plate(b.x,1.25,b.z+.02,0,-.1,{ns:1,full:1,nf:1});G.part('lane',mat(-.5,0,0,.5,.14),{t:[.1,.05,.15],ns:1});G.part('lane',mat(-.5,0,0,.5*Math.max(.02,k),.14),{t:[1,.8,.3],ns:1});return}
  if(b.type==='dosek'){G.lay('bed',b.x,b.z,{});G.plate(b.x-.55,0,b.z-.3,0,-.16);G.part('bedpost',mat(0,0,0,.8));return}
  if(b.type==='kilim'){G.lay('rug',b.x,b.z,{sx:.8});return}
  if(b.type==='tarla'){G.lay('plot',b.x,b.z,{});if(b.wet)G.lay('wet',b.x,b.z,{});if(b.crop){for(let i=0;i<4;i++){const x=b.x+(i%2?.3:-.3),z=b.z+(i>1?.22:-.22);G.plate(x,0,z,0,-.16,{ns:1});if(b.grow<.45)G.part('sprout',mat(0,0,0,.6+b.grow));else G.part('crop_'+b.crop,mat(0,0,Math.sin(T_*2+i)*.04,.28+b.grow*.36))}}
    if(b.crop&&b.grow>=1)RIG.bub(b.x,b.z,1.1,'up',T_);return}
  const S_={yurt:'yurt',odunluk:'woodlot',ocak:'quarry',hela:'hela',sifa:'heal',ambar:'store',tezgah:'loom',kule:'tower',dilek:'wish',dinle:'listen',tahta:'stocks',mezar:'grave',fener:'lamp',bayrak:'bunt',heykel:'statue'}[b.type];
  G.plate(b.x,0,b.z,0,-.16);G.part(S_,mat(0,0,b.type==='bayrak'?Math.sin(T_*1.5+b.x)*.015:0,b.type==='mezar'?.7:b.type==='tahta'?.8:1))}
function draw(){const k=env(),c=G.cam;frame(c);const hw=Math.tan(c.fov/2)*c.d*G.aspect;c.x=lerp(c.x,clamp((eye.at||me).x,-Math.max(0,14-hw),Math.max(0,14-hw)),.12);c.z=lerp(c.z,clamp((eye.at||me).z-.4,-6,5),.12);c.y=.5;c.yaw=0;c.sh=0;
  G.begin();lights(k);
  for(const[n,x,z,s]of scenery()){const tuft=n==='grass'||n==='flower';G.plate(x,0,z,0,-.16,{ns:tuft||n==='fgrass'||n[0]==='h'});G.part(n,mat(0,0,n[0]==='t'?Math.sin(T_*.8+x)*.012:tuft?Math.sin(T_*1.4+x*2+z)*.07:0,s),n==='grass'?{t:[.66,.46,.72]}:undefined)}
  G.plate(SPOT.gate.x,0,SPOT.gate.z-.1,0,-.14);G.part('gatedark',mat(0,0,0,1));G.plate(SPOT.gate.x,0,SPOT.gate.z,0,-.14);G.part('gate',mat(0,0,0,1));
  RIG.tor({x:SPOT.keep.x,z:SPOT.keep.z,t:T_,yaw:me.x<SPOT.keep.x?3.14:0});
  G.plate(SPOT.bell.x,0,SPOT.bell.z,0,-.14);G.part('bellpost',mat(0,0,0,1));
  G.plate(SPOT.pot.x,0,SPOT.pot.z,0,-.16);G.part('pot',mat(0,0,0,.85));for(let i=0;i<3;i++)G.part('flame',mat(-.3+i*.3,.02,0,.55,.55+Math.sin(T_*11+i*2)*.12),{gl:1.3,ns:1});for(let i=0;i<3;i++){const p=(T_*.35+i/3)%1;G.part('smoke',mat(Math.sin(p*6+i)*.2,1.4+p*1.4,0,.4+p*.6),{a:.5*(1-p),ns:1})}
  G.plate(SPOT.tent.x,0,SPOT.tent.z,0,-.16);G.part('ptent',mat(0,0,0,1));
  if(S.runs)RIG.mag({x:SPOT.mag.x,z:SPOT.mag.z,t:T_});
  for(const n of NODES){const sh=n.shake>0?Math.sin(n.shake*60)*.05:0;G.plate(n.x,0,n.z,0,-.16);if(!free(n)){G.part(n.k==='tree'?'stump':n.k==='rock'?'rock':'bush',mat(0,0,0,n.k==='rock'?.45:n.k==='bush'?.6:1));continue}
    if(n.k==='tree')G.part(n.v,mat(0,0,sh+Math.sin(T_*.8+n.x)*.012,.85));else if(n.k==='rock')G.part('rock',mat(sh,0,0,1.1));else{G.part('bush',mat(0,0,0,1));G.part('berries',mat(0,.3,0,1))}}
  for(const b of S.bld)drawBld(b);
  More.drawPond(T_);Tale.drawNine(T_);
  for(const m of S.mess)G.lay(m.k,m.x,m.z,{});
  for(const f of S.fol){const still=f._st!=='walk',pose=still?(f._pose==='idle'?'':f._pose):'';
    RIG.fol(f,{x:f.x,z:f.z,t:T_,mv:still?0:1,pose,tool:f._tool&&pose==='work'?f._tool:null,yaw:(f._face||1)<0?.25:-.25,blink:(T_+f.id)%4<.12});
    const want=More.bubble(f),ic=f.sick?'sick':quiet<=0&&f.faith<28?'grr':f.hun<30?'hun':pose==='sleep'?'zz':want;if(ic&&(ic===want&&ic!=='note'||ic==='note'&&Math.floor(T_/2+f.id)%4===0||ic!==want&&Math.floor(T_/2+f.id)%3!==0))RIG.bub(f.x,f.z,1.55,ic,T_+f.id);
    G.lay('blob',f.x,f.z,{sx:.8,sz:.4,t:[.08,0,.12],a:.4,gl:1})}
  if(S.lawQ)RIG.bub(SPOT.bell.x,SPOT.bell.z,3.4,'ask',T_);
  if(S.pts&&!S.lawQ)RIG.bub(SPOT.bell.x,SPOT.bell.z,3.4,'up',T_);
  G.lay('blob',me.x,me.z,{sx:1,sz:.5,t:[.08,0,.12],a:.45,gl:1});
  RIG.ram({x:me.x,z:me.z,t:me.t,mv:me.mv,yaw:me.face<0?.3:-.3,cloak:S.cloak,lean:S.lean/100,blink:T_%3.3<.1,nod:me.act>0?Math.sin(me.act*22)*.12:0});
  if(target&&!place&&!busy){const o=target.o;G.lay('sel',o.x,o.z,{sx:target.k==='gate'?2:target.k==='pond'?2.2:target.k==='fol'||target.k==='mess'?.7:1.2,r:T_,a:.75,t:[1,.85,.5],gl:1.2})}
  if(place){const ok=fits(place.x,place.z,place.type),r=DB.bld[place.type].r;G.lay('ring',place.x,place.z,{sx:r*1.05,sz:r*.8,t:ok?[.6,1,.6]:[1,.3,.3],a:.8,gl:1.2});G.plate(place.x,0,place.z,0,-.16,{ns:1});G.part('scaf',mat(0,0,0,clamp(r,.6,1.2)),{a:.6,ns:1})}
  G.end()}
function enter(){G.page(1,ART.camp.list());for(const k in ICONS)delete ICONS[k];G.ground(ART.camp.ground());btnCache.fill('');me.x=0;me.z=-5.8;G.cam.x=0;G.cam.z=-5;for(const f of S.fol)f._st='';place=null;hudDirty=true}
return{eye,enter,update,draw,goal,me,join,makeFollower,addFaith,faithAll,newDay,nameOf,has,node,SPOT,NODES,lean,devNeed,servings,bellSheet,herdSheet,buildSheet,potSheet,gateSheet,folkSheet,happening}
})();
