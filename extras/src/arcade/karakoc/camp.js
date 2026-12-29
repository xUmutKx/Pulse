'use strict';
/* The camp: the herd that stayed, what they need, and what the bell remembers. */
const Camp=(()=>{
const DAY=170,PILE=300,RX=12.8,RZ=9.2;
const SPOT={bell:{x:0,z:-1.9,r:1.4},pot:{x:-3.8,z:1.4,r:1},gate:{x:0,z:-8.7,r:1.9},keep:{x:2.7,z:-7.4,r:.8},tent:{x:4.8,z:-3.6,r:1.6},mag:{x:9,z:-.9,r:1.1}};
const NODES=[];
[[-10,-4],[-11.4,-1],[-10.3,3.4],[-8,6.4],[10.4,-5],[11.3,2],[9.4,5.6],[-7.2,-6.8],[7.6,-7]].forEach((p,i)=>NODES.push({id:'t'+i,k:'tree',x:p[0],z:p[1],v:'tree'+(1+i%3),r:.6}));
[[11,-2.8],[-12,1.2],[7.4,7.4]].forEach((p,i)=>NODES.push({id:'r'+i,k:'rock',x:p[0],z:p[1],r:.7}));
[[-5,7.6],[4.6,7.8],[-11.6,-5.6],[11.6,4.4]].forEach((p,i)=>NODES.push({id:'b'+i,k:'bush',x:p[0],z:p[1],r:.6}));
const me={x:0,z:2,face:1,t:0,mv:0,act:0,cd:0};
/** [eye.at]: a place the lesson looks at instead of the ram. */
const eye={at:null};
let dt_=0,T_=0,taleT=0,dance=0,quiet=0,place=null,target=null,saveT=0,decor=null,sermonT=0;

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
function addFaith(f,v){if(v>0&&trait(f,'kusku'))v*=.6;if(v>0&&trait(f,'yufka'))v*=1.5;if(v>0)v*=f.faith>85?.3:f.faith>65?.6:1;f.faith=clamp(f.faith+v,0,100)}
const lean=v=>{if(v*S.lean>0)v*=1-Math.abs(S.lean)/115;S.lean=clamp(S.lean+v,-100,100)};
function devote(v){S.dev+=v;const need=devNeed();if(S.dev>=need){S.dev-=need;S.pts++;say(t('The bell remembers something.','Çan bir şey hatırladı.'),3);SND.play('bell',.2)}hudDirty=true}
const devNeed=()=>18+(S.tree.length+S.pts)*12;

// ---------------------------------------------------------------- what a follower does next
const goTo=(f,x,z,pose,dur,done,tool)=>{f._tx=x+rand(-.15,.15);f._tz=z+rand(-.1,.1);f._pose=pose;f._dur=dur;f._done=done;f._tool=tool;f._st='walk';f._job=1};
const around=(b,r)=>{const a=rand(0,6.28),q=b.r||DB.bld[b.type].r;return[b.x+Math.cos(a)*(r||q+.45),b.z+Math.abs(Math.sin(a))*(r||q+.35)]};
const speed=f=>More.speed(f)*(trait(f,'calis')?1.25:1)*(node('imece')?1.2:1)*(law('kase','f')?1.2:1)*(1+f.rank*.1)*(f.sick?.6:1)*Herd.speed(f)*(f.pep===S.day?1.4:1);
const bedOf=f=>{let i=S.fol.indexOf(f);for(const b of S.bld){if(b.built<1||!DB.bld[b.type].cap)continue;const c=DB.bld[b.type].cap;if(i<c)return b;i-=c}return null};
function plotWork(f){for(const b of S.bld){if(b.type!=='tarla'||b.built<1||b.claim&&b.claim!==f.id&&S.fol.some(o=>o.id===b.claim&&o._job))continue;if(!b.crop||b.grow>=1||!b.wet)return b}return null}
function harvest(b){Tale.X().harv++;const n=3+(node('bereket')?1:0);gain(b.crop,n);b.crop=null;b.grow=0;b.wet=0}
const nextCrop=()=>['yemis','kok','mantar','basak'].sort((a,b)=>S.res[a]-S.res[b])[0];
function bestRecipe(){const l=Object.entries(DB.rec).filter(([k,r])=>k!=='toy'&&can(r.c)).sort((a,b)=>b[1].q[0]-a[1].q[0]);return l[0]&&l[0][0]}
function cook(id){const r=DB.rec[id];pay(r.c);S.meals.push({r:id,n:Herd.bowls(r)});S.flags.cooked=1;Tale.X().cooks++;More.mark('cook',id);SND.play('pop')}
function eat(f){const m=S.meals.sort((a,b)=>DB.rec[b.r].q[0]-DB.rec[a.r].q[0])[0];if(!m)return;const r=DB.rec[m.r];if(--m.n<=0)S.meals.shift();f.hun=clamp(f.hun+r.q[0],0,100);addFaith(f,Herd.ate(f,m.r,r));if(!trait(f,'demir')&&!Herd.safe(m.r)&&Math.random()<r.s*(trait(f,'hasta')?2:1))Herd.sicken(f)}
function addMess(x,z){if(S.mess.length<14)S.mess.push({x:x+rand(-.4,.4),z:z+rand(-.3,.3),k:Math.random()<.5?'pellet':'mess2'})}

function decide(f){f._job=0;const bed=bedOf(f),sickWorks=law('hasta','f');
  if(f.faith<=0&&!f.oath&&!law('can','k')){f.low++;if(f.low>2){goTo(f,SPOT.gate.x,SPOT.gate.z+.6,'idle',.1,()=>leave(f,t('{a} has walked away.','{a} çekip gitti.')));return}}else f.low=0;
  if(dance>0){const a=f.id*2.4;goTo(f,SPOT.pot.x+Math.cos(a)*(2+f.id%3*.5),SPOT.pot.z+Math.sin(a)*1.6,'dance',2.5);return}
  if(sermonT>0){const i=S.fol.indexOf(f),row=i/6|0;goTo(f,SPOT.bell.x+(i%6-2.5)*.95,SPOT.bell.z+2.4+row*.9,'pray',3);return}
  if(f.hun<45&&servings()){const p=around(SPOT.pot,1.25);goTo(f,p[0],p[1],'eat',3,()=>eat(f));return}
  // nobody starves beside a cold pot: the hungriest boils grass, for better or worse
  if(f.hun<28&&!servings()){const p=around(SPOT.pot,1.2);goTo(f,p[0],p[1],'work',3.5,()=>{if(!servings())cook('bulamac')},'tSpoon');return}
  if(night()&&!S.awake&&!((trait(f,'gece')||Doc.on('w4','a')&&f.id%3===0&&!f.kid)&&f.rest>40)){if(bed){const i=S.fol.indexOf(f)%3;goTo(f,bed.x+(DB.bld[bed.type].cap>1?(i-1)*.7:0),bed.z+(DB.bld[bed.type].cap>1?DB.bld[bed.type].r*.7:0),'sleep',4,()=>{f.rest=clamp(f.rest+9,0,100);Herd.think(f,'soft')})}else goTo(f,SPOT.pot.x+Math.cos(f.id*1.7)*2.4,SPOT.pot.z+Math.abs(Math.sin(f.id*1.7))*1.8+.4,'sleep',4,()=>{f.rest=clamp(f.rest+5,0,100);addFaith(f,-.4);Herd.think(f,'rough')});return}
  if(f.sick&&!sickWorks){const h=bld('sifa')[0];if(h){const p=around(h,h.r+.2);goTo(f,p[0],p[1],'sick',5)}else goTo(f,f.x+rand(-.5,.5),f.z+rand(-.5,.5),'sick',5);return}
  if(f.rest<18&&!S.awake){if(bed)goTo(f,bed.x,bed.z+.2,'sleep',6,()=>f.rest=clamp(f.rest+25,0,100));else goTo(f,f.x,f.z,'sleep',6,()=>f.rest=clamp(f.rest+15,0,100));return}
  if(Herd.first(f,goTo))return;
  if(f.faith<28&&quiet<=0){const s=bld('dinle')[0];if(s&&Math.random()<.6){const p=around(s);goTo(f,p[0],p[1],'sit',5,()=>addFaith(f,law('homur','k')?12:8));return}if(Math.random()<.4){const p=around(SPOT.pot,1.8);goTo(f,p[0],p[1],'grr',4,()=>{if(!law('homur','f'))for(const o of S.fol)if(o!==f&&dist(o,f)<2.5)addFaith(o,trait(f,'dedi')?-4:-1.5);if(law('homur','k'))addFaith(f,5)});return}}
  const elder=f.old&&law('yasli','k');
  if(!elder&&f.hun>12&&!(Doc.on('w4','b')&&S.day%5===0)){const sp=speed(f),j=f.job;
    if(j==='dua'){const i=f.id%7;goTo(f,SPOT.bell.x+(i-3)*.6,SPOT.bell.z+1.6+(i%2)*.5,'pray',5/sp,()=>devote((f.faith/55+.45)*(law('ad','f')?1.3:1)*(1+f.rank*.25)*2));return}
    if(j==='odun'&&S.res.odun<PILE){const b=choice(bld('odunluk')),n=b?null:choice(NODES.filter(n=>n.k==='tree'&&free(n)));if(b||n){const p=around(b||n);goTo(f,p[0],p[1],'work',(b?7:12)/sp,()=>gain('odun',b?2:1),'tAxe');return}}
    if(j==='tas'&&S.res.tas<PILE){const b=choice(bld('ocak')),n=b?null:choice(NODES.filter(n=>n.k==='rock'));if(b||n){const p=around(b||n);goTo(f,p[0],p[1],'work',(b?9:14)/sp,()=>gain('tas',1),'tHoe');return}}
    if(j==='bez'&&has('tezgah')){const p=around(bld('tezgah')[0]);goTo(f,p[0],p[1],'work',14/sp,()=>gain('bez',1),'tSpoon');return}
    if(j==='tarla'){const b=plotWork(f);if(b){b.claim=f.id;goTo(f,b.x,b.z+.5,'work',3/sp,()=>{if(!b.crop){b.crop=nextCrop();b.grow=0;b.wet=0}else if(b.grow>=1)harvest(b);else b.wet=1;b.claim=0},'tHoe');return}}
    if(j==='temiz'&&S.mess.length||trait(f,'titiz')&&S.mess.length>2){const m=S.mess.slice().sort((a,b)=>dist(a,f)-dist(b,f))[0];goTo(f,m.x,m.z+.2,'work',2.4/sp,()=>{const i=S.mess.indexOf(m);if(i>=0)S.mess.splice(i,1)},'tBroom');return}
    if(j==='asci'){const r=servings()<S.fol.length+2&&bestRecipe();if(r){const p=around(SPOT.pot,1.15);goTo(f,p[0],p[1],'work',5/sp,()=>{if(can(DB.rec[r].c))cook(r)},'tSpoon');return}}
    if(j==='bal'&&has('kovan')){const p=around(bld('kovan')[0]);goTo(f,p[0],p[1],'work',16/sp,()=>gain('bal',1),'tSpoon');return}
    const u=S.bld.find(b=>b.built<1);if(u){const p=around(u);goTo(f,p[0],p[1],'work',2,()=>{u.built=Math.min(1,u.built+2*sp/u.need);if(u.built>=1){SND.play('build')}},'tHoe');return}
    if(!j&&Doc.on('w3','b')){const m=choice(S.mess);if(m)goTo(f,m.x,m.z+.2,'work',2.4/sp,()=>{const i=S.mess.indexOf(m);if(i>=0)S.mess.splice(i,1)},'tBroom');else goTo(f,SPOT.bell.x+rand(-2,2),SPOT.bell.z+2,'pray',5/sp,()=>devote(1));return}}
  if(Herd.idle(f,goTo))return;
  // nothing to do: stroll, sit, chat
  const a=rand(0,6.28),r=rand(2,7);goTo(f,clamp(Math.cos(a)*r*1.3,-10,10),clamp(Math.sin(a)*r,-6,7),Math.random()<.3?'sit':'idle',rand(2,5),()=>{if(Math.random()<(trait(f,'pasak')?.45:.18)&&!night()){if(has('hela')&&Math.random()<.85)return;addMess(f.x,f.z)}})}

function follow(f,dt){
  const sleeping=f._st==='do'&&f._pose==='sleep';
  if(S.empty<S.day)f.hun=clamp(f.hun-dt*.23*Herd.hunger(f)*(trait(f,'obur')?1.5:trait(f,'kanaat')?.6:1)*(More.perk(f,'tok')?.65:1)*(law('kase','k')?.75:1),0,100);
  f.rest=clamp(f.rest+dt*(sleeping?(bedOf(f)?1.6:.6):-.3*Herd.tire(f)*(trait(f,'uyku')?1.5:1)),0,100);Herd.follow(f,dt);
  let d=(.045+Math.min(10,S.day)*.003)*(trait(f,'inan')?.5:1)*(1-bld('bayrak').length*.06)*(S.mess.length>4?1.8:1)*(f.hun<20?3:1)*Herd.fade(f);if(quiet>0)d=0;addFaith(f,-d*dt);
  if(trait(f,'nese')&&Math.random()<dt*.05)for(const o of S.fol)if(o!==f&&dist(o,f)<3)addFaith(o,1);
  if(f.sick){f.sickT=(f.sickT||0)+dt*(has('sifa')?2:1)*(law('hasta','k')?2:1);if(f.sickT>110){f.sick=0;f.sickT=0}}else if(S.mess.length>5&&Math.random()<dt*.001*S.mess.length*(trait(f,'hasta')?2:1)*(Doc.on('t3','a')?1.5:1))Herd.sicken(f);
  if(f.hun<=0){f.starve=(f.starve||0)+dt;if(f.starve>100){f.starve=0;if(f.faith<30&&!f.oath&&!law('can','k')){leave(f,t('{a} left to look for supper.','{a} akşam yemeği aramaya gitti.'));return}Herd.sicken(f)}}
  if(!f._st)decide(f);
  if(f._st==='walk'){const dx=f._tx-f.x,dz=f._tz-f.z,l=Math.hypot(dx,dz),v=(f.old?.9:1.5)*(f.sick?.6:1)*(S.awake?1.15:1)*(dance>0?1.6:1);if(l<v*dt+.02){f.x=f._tx;f.z=f._tz;f._st='do';f._left=f._dur}else{f.x+=dx/l*v*dt;f.z+=dz/l*v*dt;f._face=dx<0?-1:1}f._stuck=(f._stuck||0)+dt;if(f._stuck>25){f._st='';f._stuck=0}}
  else if(f._st==='do'){f._stuck=0;f._left-=dt;if(f._left<=0){f._st='';if(f._done){f._done();if(f._job&&f._pose!=='sleep'&&f._pose!=='sit')More.grow(f,.6*Herd.grown(f))}}else if(night()&&!S.awake&&f._pose!=='sleep'&&f._left>4)f._st=''}
}

// ---------------------------------------------------------------- the days
function newDay(){S.day++;S.tod=0;S.awake=0;S.riteN=0;
  if(law('gece','k'))faithAll(8);if(law('gece','f'))for(const f of S.fol)f.rest=100;if(has('dilek'))faithAll(5);if(has('heykel'))faithAll(4);
  if(S.spare[0]==='k')gain('yemis',3);
  for(const f of S.fol.slice()){f.age++;if(!f.old&&f.age>f.life){f.old=1;say(t('{a} has grown old.','{a} yaşlandı.').replace('{a}',nameOf(f)),3)}
    if(f.old&&law('yasli','f')){gain('kemik',6);leave(f,t('{a} took the high road.','{a} yukarı yola gitti.'));continue}
    if(f.old&&law('yasli','k'))faithAll(1.5);
    if(f.old&&f.age>f.life+7){Herd.die(f);continue}}
  if(S.fol.length<3&&S.runs&&Math.random()<.6){join(makeFollower());say(t('A traveller wandered in.','Bir yolcu obaya sığındı.'),3)}
  if(!S.lawQ&&S.fol.length>=2&&S.day>=S.lawDay){const l=DB.laws.filter(l=>!S.laws[l.id]);if(l.length){S.lawQ=choice(l).id;S.lawDay=S.day+2;say(t('A question waits at the bell.','Çanda bir soru bekliyor.'),3)}}
  Herd.newDay();SND.play('bell',.12);save();hudDirty=true}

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
  const x=More.talkPart(f,()=>folkSheet(f,line)),listen=Doc.on('h3','a')&&Herd.X().ear!==S.day;see(f);
  panel(`<div class="card p"><h2>${nameOf(f)}${f.old?' · '+t('elder','yaşlı'):f.kid?' · '+t('little one','küçük'):''}</h2><p><i>“${line}”</i></p>${x.html}<div class="ths">${f.sick&&f.ill?`<span class="th dn">${img('b_sick')}${T(Herd.ILL[f.ill][0])}: ${T(Herd.ILL[f.ill][1])}</span>`:''}${Herd.thoughts(f)}</div>${bar(t('Faith','İnanç'),f.faith,'#c08fce')}${bar(t('Fed','Tokluk'),f.hun,'#ffb347')}${bar(t('Rest','Dinçlik'),f.rest,'#f3e6ca')}${Herd.bondLine(f)}<p class="dim">${T(Herd.SPN[f.sp])}${f.rank?' · '+t('rank ','rütbe ')+f.rank:''} · ${f.tr.map(k=>`<b>${T(DB.traits[k].n)}</b> (${T(DB.traits[k].d).toLowerCase()})`).join(', ')}</p>${f.kid?'':jobButtons(f)}<div class="row">${x.foot}${f.sick&&(S.res.papatya||0)>0?`<button class="btn go" data-k="p">${img('i_papatya')} ${t('Give chamomile','Papatya ver')}</button>`:''}${listen?`<button class="btn go" data-k="e">${t('Listen','Dinle')}</button>`:''}${f.blessed!==S.day?`<button class="btn" data-k="b">${t('Bless','Okşa')}</button>`:''}<button class="btn" data-k="l">${t('Looks','Kılık')}</button><button class="btn go" data-k="x">${t('Done','Tamam')}</button></div></div>`,
    {...x.on,x:shut,p:()=>{pay({papatya:1});Herd.cure(f);folkSheet(f,line)},e:()=>{Herd.X().ear=S.day;addFaith(f,22);Herd.think(f,'heard');S.tod=Math.min(.95,S.tod+.03);SND.play('heart');folkSheet(f,line)},l:()=>Herd.look(f,()=>folkSheet(f,line)),j:v=>{if(f.job!==v&&f.job&&Doc.on('w3','a')){addFaith(f,-6);Herd.think(f,'moved')}f.job=v;f._st='';S.flags.jobbed=1;folkSheet(f,line)},b:()=>{f.blessed=S.day;addFaith(f,Doc.on('h4','b')?5:10);f._pose='cheer';f._st='do';f._left=2;SND.play('heart');folkSheet(f,line)}},{cls:'low side'})}
/** The camera goes to somebody and leaves room for the sheet. */
function see(f){const wide=innerWidth>innerHeight,d=(G.cam.d||16)*.5,v=Math.tan(G.cam.fov/2)*d;eye.at=wide?{x:f.x+v*G.aspect*.5,z:f.z-.5}:{x:f.x,z:f.z+v*.62};eye.near=1}
const pip=(v,c)=>`<u class="pip"><s style="width:${clamp(v,0,100)}%;background:${c}"></s></u>`,tint=f=>{const c=COAT[f.coat%COAT.length];return`background:rgb(${c.map(v=>Math.min(210,v*120|0)).join()})`};
function herdSheet(){if(!S.fol.length){sheet(t('The herd','Sürü'),`<p>${t('Nobody yet. Somebody is waiting beyond the gate.','Henüz kimse yok. Kapının ardında bekleyenler var.')}</p>`,{});return}
  sheet(t('The herd','Sürü')+` · ${S.fol.length}`,S.fol.map(f=>`<div class="it"><button class="face" data-k="f" data-v="${f.id}" style="${tint(f)}">${img('h_'+f.sp)}</button><div><b>${nameOf(f)}</b> <small>${t('faith','inanç')} ${f.faith|0} · ${t('fed','tok')} ${f.hun|0}${f.sick?' · '+t('sick','hasta'):''}${f.old?' · '+t('old','yaşlı'):''}</small>${pip(f.faith,'#c08fce')}${pip(f.hun,'#ffb347')}</div><button class="btn" data-k="j" data-v="${f.id}" ${f.kid?'disabled':''}>${f.job?T(DB.jobs[f.job].n):t('Free','Boş')} ${img('@down')}</button></div>`).join(''),
    {f:v=>{shut();folkSheet(S.fol.find(f=>f.id==v))},j:v=>{const f=S.fol.find(f=>f.id==v),l=['',...jobsFor().map(a=>a[0])];f.job=l[(l.indexOf(f.job)+1)%l.length];f._st='';S.flags.jobbed=1;const y=veil.firstChild.scrollTop;herdSheet();veil.firstChild.scrollTop=y}})}
const RIC=(k,r)=>{const l=Object.entries(r.c).sort((a,b)=>b[1]-a[1])[0];return l?'i_'+l[0]:'grass'};
function potSheet(){sheet(t('The pot','Kazan')+` · ${servings()} ${t('bowls','kâse')}`,Object.entries(DB.rec).filter(([k])=>k!=='toy').map(([k,r])=>`<div class="it">${img(RIC(k,r))}<div><b>${T(r.n)}</b><small>${T(r.d)} · ${Herd.bowls(r)} ${t('bowls','kâse')}${Herd.fxLine(r)}</small><small>${Object.keys(r.c).length?costHTML(r.c):t('costs nothing','bedava')}</small></div><button class="btn go" data-k="c" data-v="${k}" ${can(r.c)?'':'disabled'}>${t('Cook','Pişir')}</button></div>`).join(''),
  {c:v=>{cook(v);const y=veil.firstChild.scrollTop;potSheet();veil.firstChild.scrollTop=y}})}

let bTab='uyku';const GIC={uyku:'bed',is:'woodlot',soz:'bellpost',sus:'lamp',dek:'totem'};
const pic=k=>BPIC[k]||DB.bld[k].pic||k;
function buildSheet(tab){if(typeof tab==='string')bTab=tab;const l=Object.entries(DB.bld).filter(([k,b])=>b.g===bTab);
  sheet(t('Build','Yapı')+(bTab==='dek'||bTab==='sus'?` · ${t('beauty','güzellik')} ${Herd.beauty()}`:''),`<div class="row tabs">${Object.keys(GIC).map(k=>`<button class="btn ${bTab===k?'on':''}" data-k="t" data-v="${k}">${img(GIC[k])}</button>`).join('')}</div><h2 class="sec">${T(DB.grp[bTab])}</h2><div class="shop">${l.map(([k,b])=>{const locked=b.t&&!node(b.t),n=S.bld.filter(x=>x.type===k).length,full=b.max&&n>=b.max||b.be&&S.bld.length>150;return`<button class="ware ${locked?'shut':''}" data-k="b" data-v="${k}" ${locked||full||!can(b.c)?'disabled':''}>${img(locked?'@lock':pic(k))}<b>${T(b.n)}${n?` · ${n}`:''}</b><small>${locked?t('The bell has not remembered it yet','Çan henüz hatırlamadı'):full?t('Full','Dolu'):T(b.d)}</small><small>${costHTML(b.c)}</small></button>`}).join('')}</div>`,
  {t:buildSheet,b:v=>{shut();place={type:v,x:me.x,z:clamp(me.z+1.6,-RZ,RZ),fl:0};snap()}})}
function fits(x,z,type){const r=DB.bld[type].r;if((x/RX)**2+(z/RZ)**2>1)return false;const near=(o,rr)=>Math.hypot(o.x-x,o.z-z)<r+rr;
  if(DB.bld[type].flat)return!Object.values(SPOT).some(s=>near(s,s.r*.6));
  if(near(Tale.NINE_SPOT,.8)||Object.values(SPOT).some(s=>near(s,s.r))||NODES.some(n=>near(n,n.r*.7)))return false;return!S.bld.some(b=>b!==(place&&place.mv)&&!DB.bld[b.type].flat&&near(b,DB.bld[b.type].r*.8))}
/** Things stand on a grid of half steps. */
const snap=()=>{place.gx=Math.round(place.x*2)/2;place.gz=Math.round(place.z*2)/2};
let finger=null;
const drag=(x,y,up)=>{if(!place||busy)return finger=null,false;finger=up?null:[x,y];return true};
function doPlace(){const b=DB.bld[place.type],x=place.gx,z=place.gz;if(!fits(x,z,place.type)||!place.mv&&!can(b.c)){SND.play('bad');return}
  if(place.mv){Object.assign(place.mv,{x,z,fl:place.fl});place=null;SND.play('build');save();return}
  pay(b.c);const sum=Object.values(b.c).reduce((a,n)=>a+n,0);
  S.bld.push({type:place.type,x,z,fl:place.fl,built:b.be?1:0,need:2+sum*.28,grow:0});SND.play('build');if(b.g==='uyku')S.flags.bed=1;if(place.type==='tarla')S.flags.field=1;hudDirty=true;save();
  // a row of the same is laid without asking again
  if(b.be&&can(b.c)||place.type==='tarla'&&can(b.c)&&S.bld.filter(q=>q.type==='tarla').length<b.max){place.x+=Math.max(.5,b.r*1.8);snap()}else place=null}
function bldSheet(b){const d=DB.bld[b.type],bd=Herd.X().buried;if(b.type==='misyon'){Herd.tripSheet();const r=veil.querySelector('.row:last-child');if(r)r.insertAdjacentHTML('afterbegin',`<button class="btn" id="mv">${t('Move','Taşı')}</button>`),$('mv').onclick=()=>move(b);return}
  sheet(T(d.n),`<p>${T(d.d)}</p>${b.type==='mezar'&&bd.length?`<div class="ths">${bd.slice(-9).map(n=>`<span class="th">${img('h_'+n.sp)}${T(DB.names[n.n%DB.names.length])}</span>`).join('')}</div>`:''}`,
  {m:()=>move(b),r:()=>{S.bld.splice(S.bld.indexOf(b),1);for(const[k,n]of Object.entries(d.c))gain(k,n>>1);shut()},o:Herd.orderSheet,q:()=>{quiet=60;shut();say(t('Not a grumble to be heard.','Çıt çıkmıyor.'));lean(-6)}},
  `${b.type==='tahta'?`<button class="btn" data-k="q">${t('Hang the board','Tahtayı as')}</button>`:''}${b.type==='ilan'?`<button class="btn go" data-k="o">${t('Read','Oku')}</button>`:''}<button class="btn" data-k="m">${t('Move','Taşı')}</button><button class="btn" data-k="r">${t('Take down','Sök')}<small>${t('half comes back','yarısı geri')}</small></button><button class="btn go" data-k="x">${t('Close','Kapat')}</button>`)}
function move(b){shut();place={type:b.type,x:b.x,z:b.z,fl:b.fl||0,mv:b};snap()}
function plotSheet(b){sheet(t('What shall grow?','Ne ekilsin?'),`<div class="row">${['yemis','kok','mantar','basak'].map(k=>`<button class="btn" data-k="p" data-v="${k}">${img('i_'+k,'style="width:36px;margin:auto"')}${T(DB.res[k])}</button>`).join('')}</div>`,{p:v=>{b.crop=v;b.grow=0;b.wet=1;SND.play('pop');shut()}})}

// ---------------------------------------------------------------- the bell
function bellSheet(){const riteMax=law('can','f')?2:1;const q=S.lawQ&&DB.laws.find(l=>l.id===S.lawQ);
  const whole=S.spirit.length>=4&&!S.ended;
  sheet(t('The bell','Çan'),`${bar(t('Devotion','Adanmışlık'),S.dev/devNeed()*100,'#ffb347')}<p class="dim">${t('Followers who pray fill it.','Dua edenler doldurur.')}</p>${q?`<p><b>${T(q.q)}</b></p>`:''}`,
   {k:()=>Doc.sheet(bellSheet),s:sermon,r:()=>riteSheet(),m:treeSheet,l:()=>lawAsk(q),e:()=>{shut();Main.ending()}},
   `${S.sermon||S.res.soz||Object.keys(Doc.X().doc).length?`<button class="btn ${Doc.ready()?'go':''}" data-k="k">${t('The Book','Kitap')}</button>`:''}${whole?`<button class="btn go" data-k="e">${t('The bell is whole','Çan tamam')}</button>`:''}${q?`<button class="btn go" data-k="l">${t('Answer','Cevapla')}</button>`:''}<button class="btn ${S.sermon!==S.day&&S.fol.length?'go':''}" data-k="s" ${S.sermon===S.day||!S.fol.length?'disabled':''}>${t('Sermon','Vaaz')}</button><button class="btn" data-k="r" ${(S.riteN||0)>=riteMax||!S.fol.length?'disabled':''}>${t('Rites','Törenler')}</button><button class="btn" data-k="m">${t('Memory','Hafıza')}${S.pts?` (${S.pts})`:''}</button><button class="btn" data-k="x">${t('Close','Kapat')}</button>`)}
async function sermon(){shut();const v=await ask(t('What about?','Ne üzerine?'),'',[{k:'h',ic:'b_hrt',n:t('Each other','Birbirimiz'),d:t('more faith, warmer talk','çok inanç, sıcak sohbet'),go:1},{k:'w',ic:'tHoe',n:t('Work','İş'),d:t('a quarter faster until morning','sabaha kadar dörtte bir hızlı')},{k:'r',ic:'mark',n:t('The road','Yol'),d:t("hit an eighth harder on today's night out",'bugünkü akında sekizde bir sert vur')},{k:'',n:t('Later','Sonra')}],{close:null});if(!v)return;
  const x=Herd.X();S.sermon=S.day;Tale.X().serm++;sermonT=9;for(const f of S.fol)f._st='';SND.play('bigbell');Herd.ceremony('serm');
  const line=choice(S.lean<-20?DB.sermonF:DB.sermon);await talk([[[B_[0],B_[1]],line]]);say(t('The herd listens.','Sürü dinliyor.'),2.5);if(v==='w')x.zeal=S.day;if(v==='r')x.zealR=S.day;if(v==='h')lean(2);
  for(const f of S.fol){addFaith(f,(trait(f,'kulak')?18:9)*(v==='h'?1.4:.8));Herd.think(f,'serm');if(v==='h')for(const o of S.fol)if(o.id>f.id&&Math.random()<.12)Herd.tie(f,o,6)}devote(6+S.fol.length*3);S.flags.sermon=1;if(S.sermN===undefined)S.sermN=0;if(++S.sermN%4===1)gain('soz',1);save();await Doc.learn(3+S.fol.length*.6)}
function treeSheet(){const open=(k,n)=>!node(k)&&(!n.p||node(n.p));const l=Object.entries(DB.tree).sort((a,b)=>a[1].y-b[1].y||a[1].x-b[1].x);
  sheet(t('What the bell remembers','Çanın hatırladıkları')+` · ${S.pts}`,`<div class="tree">${l.map(([k,n])=>`<button class="${node(k)?'got':open(k,n)?(S.pts?'can':''):'shut'}" data-k="n" data-v="${k}">${img(TPIC[k])}<b>${T(n.n)}</b><small>${T(n.d)}</small></button>`).join('')}</div>`,
   {n:v=>{const n=DB.tree[v];if(S.pts&&open(v,n)){S.pts--;S.tree.push(v);SND.play('win');treeSheet()}else SND.play('bad')},b:bellSheet},`<button class="btn" data-k="b">${t('Back','Geri')}</button>`)}
async function lawAsk(q){shut();const k=await ask(T(q.q),'',['k','f'].map(k=>({k,n:T(q[k].n),d:T(q[k].d)})));S.laws[q.id]=k;S.lawQ=null;lean(k==='k'?10:-10);SND.play('bell',.2);save();hudDirty=true}
const RPIC={toy:'b_hun',ates:'flame',ad:'aCap',yas:'grave',bos:'pot',uykusuz:'candles',geri:'mark',korku:'pBell',dugun:'hangbells',yagmur:'well',gures:'crate',dolunay:'i_kart',acma:'deadfold'};
/** A big herd wants a big rite. */
const riteC=r=>Object.fromEntries(Object.entries(r.c).map(([k,n])=>[k,Math.round(n*(1+Math.max(0,S.fol.length-6)*.09))]));
function riteSheet(){const l=Object.entries(DB.rites);sheet(t('Rites','Törenler'),l.map(([k,r])=>{if(k==='acma'&&!Doc.on('d3','a')||k==='toy'&&Doc.on('t4','b'))return'';const free=k==='toy'&&Doc.on('t4','a'),wait=(S.cd[k]||0)-S.day,off=wait>0||!free&&!can(riteC(r))||r.ok&&!r.ok()||k==='yas'&&!S.mourn||k==='geri'&&S.fol.length<2;return`<div class="it">${img(RPIC[k]||'flame')}<div><b>${T(r.n)}</b><small>${T(r.d)}</small><small>${free?'':costHTML(riteC(r))}${wait>0?t(`in ${wait} days`,`${wait} gün sonra`):''}</small></div><button class="btn go" data-k="r" data-v="${k}" ${off?'disabled':''}>${t('Hold','Yap')}</button></div>`}).join(''),
  {r:v=>{const r=DB.rites[v];if(r.who)sheet(T(r.n),S.fol.filter(f=>v!=='ad'||f.rank<4).map(f=>`<div class="it"><div><b>${nameOf(f)}</b> <small>${t('rank','rütbe')} ${f.rank} · ${t('faith','inanç')} ${f.faith|0}</small></div><button class="btn go" data-k="w" data-v="${f.id}">${t('This one','Bu')}</button></div>`).join(''),{w:id=>rite(v,S.fol.find(f=>f.id==id))});else rite(v)},b:bellSheet},`<button class="btn" data-k="b">${t('Back','Geri')}</button>`)}
function rite(k,who){const r=DB.rites[k];shut();More.mark('rite');Tale.X().rites++;Herd.ceremony(k);if(!(k==='toy'&&Doc.on('t4','a')))pay(riteC(r));Herd.rite(k);if(k==='dugun'||k==='acma')dance=8;S.cd[k]=S.day+r.cd;S.riteN=(S.riteN||0)+1;lean(r.l*4);SND.play('bigbell');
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
async function gateSheet(tab){tab=tab==='p'?'p':'l';const rows=DB.land.map((l,k)=>{if(!open(k))return'';const done=beaten(k),g=S.guard.includes(k),need=needFor(k),ok=S.fol.length>=need;
  const free=k===0&&!S.fol.length&&!g,shut_=g&&!Tale.spiritOpen(k),dk=Trail.X().dark[k];
  return`<div class="it w">${img('i_'+l.m)}<div><b>${T(l.n)}</b><small>${done?t('The quarter of the tongue is yours','Dil parçası sende'):g?T(l.s)+' '+T(l.hold):t('Gatehouse guarded by ','Bekçisi: ')+T(l.g)}</small><small>${done?(dk?t('the other side: ','öte yüz: ')+dk+'×':''):shut_?t('Its gate opens later in the tale','Kapısı masalın ilerisinde açılır'):ok||free?'':t(`${need} souls needed`,`${need} can gerek`)}</small></div>${g||done?`<button class="btn" data-k="a" data-v="${k}">${t('Scout','Akın')}<small>${t('bring souls','can topla')}</small></button>`:''}${done?`<button class="btn go" data-k="d" data-v="${k}">${t('Other side','Öte yüz')}<small>${t('harder','daha sert')}</small></button>`:`<button class="btn go" data-k="g" data-v="${k}" ${(ok||free)&&!shut_?'':'disabled'}>${g?T(l.s).split(' ')[0]:t('Go','Gir')}</button>`}</div>`}).join('')+(S.spirit.length>=4?`<div class="it">${img('mark')}<div><b>${t('The Endless Slope','Bitmeyen Yokuş')}</b><small>${t('It climbs until you do not','Sen durana kadar çıkar')} · ${t('best ','en iyi ')}${Trail.X().best}</small></div><button class="btn go" data-k="e">${t('Climb','Tırman')}</button></div>`:'')+More.winterRow();
  const go=(k,q)=>{shut();save();Run.start(k,q)};
  sheet(T(K_),`<div class="row tabs"><button class="btn ${tab==='l'?'on':''}" data-k="t" data-v="l">${t('Lands','Ülkeler')}</button><button class="btn ${tab==='p'?'on':''}" data-k="t" data-v="p">${t('Near by','Yakınlar')}</button></div><p><i>“${T(choice(DB.keeper))}”</i></p>${tab==='l'?rows:Places.rows()}`,{t:gateSheet,h:()=>{More.winter();gateSheet()},g:v=>go(+v),a:v=>go(+v,'guard'),d:v=>go(+v,'dark'),e:()=>go(irand(4),'endless'),p:v=>{shut();save();Places.go(v)}})}
function tentSheet(){const cl=Object.entries(DB.cloak).map(([k,c])=>{const owned=S.cloaks.includes(k),loom=node('tezgah');return`<div class="it">${img('i_bez')}<div><b>${T(c.n)}</b><small>${T(c.d)}</small>${owned?'':`<small>${loom?costHTML(c.c):t('Needs the loom','Tezgâh ister')}</small>`}</div><button class="btn ${S.cloak===k?'on':'go'}" data-k="c" data-v="${k}" ${!owned&&(!loom||!can(c.c))?'disabled':''}>${S.cloak===k?t('Worn','Üstünde'):owned?t('Wear','Giy'):t('Sew','Dik')}</button></div>`}).join('');
  sheet(t('Your tent','Çadırın'),cl,{o:()=>Herd.hornSheet(tentSheet),y:()=>More.relicSheet(tentSheet),d:()=>More.book('ach',tentSheet),c:v=>{if(!S.cloaks.includes(v)){pay(DB.cloak[v].c);S.cloaks.push(v);SND.play('card')}S.cloak=v;tentSheet()},z:()=>{shut();say(t('You sleep.','Uyudun.'));for(const f of S.fol){f.rest=100;if(S.empty<S.day)f.hun=clamp(f.hun-20,0,100)}for(const b of S.bld)if(b.type==='tarla'&&b.wet)b.grow=Math.min(1,b.grow+.5);newDay()}},
   `${S.tod>.55?`<button class="btn" data-k="z">${t('Sleep till morning','Sabaha kadar uyu')}</button>`:''}${S.res.kiymik||Object.keys(Herd.X().horns).length?`<button class="btn" data-k="o">${t('Horns','Boynuz')}</button>`:''}<button class="btn" data-k="y">${t('Keepsakes','Yadigârlar')}</button><button class="btn" data-k="d">${t('Notebook','Defter')}</button><button class="btn go" data-k="x">${t('Close','Kapat')}</button>`)}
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
  More.findSpot(look);Tale.findSpot(look);Herd.findSpot(look);
  for(const n of NODES)if(free(n))look(n,n.r,n.k,n.k==='tree'?'i_odun':n.k==='rock'?'i_tas':'i_yemis',n.k==='tree'?t('Chop','Kes'):n.k==='rock'?t('Break','Kır'):t('Pick','Topla'));
  for(const b of S.bld){if(b.built<1)look(b,DB.bld[b.type].r,'site','tHoe',t('Raise','Dik'));else if(b.type==='tarla')look(b,.55,'plot',b.crop?'i_'+b.crop:'sprout',!b.crop?t('Sow','Ek'):b.grow>=1?t('Reap','Biç'):b.wet?t('Field','Tarla'):t('Water','Sula'));else if(DB.bld[b.type].be||b.type==='kilim'||b.type==='bayrak'||b.type==='fener'){const d=Math.hypot(b.x-me.x,b.z-me.z)+.55;if(!best&&d<1.3||best&&best.k==='bld'&&d<bd){bd=d;best={k:'bld',o:b,ic:pic(b.type),label:T(DB.bld[b.type].n)}}}else look(b,DB.bld[b.type].r*.6,'bld',pic(b.type),T(DB.bld[b.type].n))}
  return best}
const BPIC={dosek:'bed',yurt:'yurt',tarla:'plot',odunluk:'woodlot',ocak:'quarry',hela:'hela',sifa:'heal',ambar:'store',tezgah:'loom',kule:'tower',dilek:'wish',dinle:'listen',tahta:'stocks',mezar:'grave',fener:'lamp',bayrak:'bunt',kilim:'rug',heykel:'statue'};
const TPIC={hela:'hela',odunluk:'woodlot',yurt:'yurt',ocak:'quarry',sifa:'heal',dilek:'wish',ambar:'store',tezgah:'loom',dinle:'listen',kule:'tower',bereket:'@t_bereket',mezar:'grave',imece:'@t_imece',ikikart:'@t_ikikart',heykel:'statue'};
const HOLD={tree:1,rock:1,site:1,bush:1,mess:1};
function use(c){const o=c.o;me.act=.28;
  if(c.k==='fol')folkSheet(o);else if(c.k==='pot')potSheet();else if(c.k==='bell')bellSheet();else if(c.k==='gate')gateSheet();else if(c.k==='tent')tentSheet();else if(c.k==='mag')magSheet();else if(c.k==='pond')More.cast(false);else if(c.k==='nine')Tale.nine();else if(c.k==='bld')bldSheet(o);else if(c.k==='body')Herd.bodySheet(o);
  else if(c.k==='mess'){const i=S.mess.indexOf(o);if(i>=0){S.mess.splice(i,1);SND.play('swing');devote(.3)}}
  else if(c.k==='tree'||c.k==='rock'){o.hits=(o.hits||0)+1;o.shake=.25;SND.play(c.k==='tree'?'chop':'mine');if(o.hits>=(c.k==='tree'?3:4)){o.hits=0;gain(c.k==='tree'?'odun':'tas',(c.k==='tree'?4:3)*(Doc.on('h4','a')?2:1));S.cut[o.id]=S.day;S.flags.wood=1;SND.play('pick')}}
  else if(c.k==='bush'){S.cut[o.id]=S.day;gain('yemis',3);gain(choice(['kok','mantar','papatya']),2);SND.play('pick')}
  else if(c.k==='site'){o.built=Math.min(1,o.built+1.1/o.need*(Doc.on('h4','a')?4:2));SND.play('chop');if(o.built>=1)SND.play('build')}
  else if(c.k==='plot'){if(!o.crop)plotSheet(o);else if(o.grow>=1){harvest(o);SND.play('pick')}else if(!o.wet){o.wet=1;SND.play('pop')}else say(T(DB.res[o.crop])+' · %'+(o.grow*100|0))}}

// ---------------------------------------------------------------- the next thing to do
function goal(){const g=DB.goal,n=S.fol.length;
  if(S.lawQ)return T(g.law);if(Herd.X().bodies.length)return t('Somebody has to be laid to rest.','Birinin toprağa verilmesi gerek.');if(S.fol.some(f=>f.hun<35)&&!servings())return T(g.cook);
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
function update(dt){T_+=dt;dt_=dt;let[ax,ay,m]=axis();if(eye.near){eye.near=0;eye.at=null}if(place){place.x=clamp(place.x+ax*5*dt,-RX,RX);place.z=clamp(place.z+ay*5*dt,-RZ,RZ);m=ax=ay=0}me.cd-=dt;me.act=Math.max(0,me.act-dt);
  me.mv=lerp(me.mv,m>.15?1:0,Math.min(1,dt*10));if(m>.1){const v=3.9;me.x+=ax*v*dt;me.z+=ay*v*dt;if(Math.abs(ax)>.2)me.face=ax<0?-1:1;me.t+=dt;if((me.step=(me.step||0)+dt)>.28){me.step=0;SND.play('step')}}else me.t+=dt*.4;
  const e=Math.hypot(me.x/RX,me.z/RZ);if(e>1){me.x/=e;me.z/=e}
  for(const s of[SPOT.bell,SPOT.pot,SPOT.tent,SPOT.pond]){const dx=me.x-s.x,dz=me.z-s.z,d=Math.hypot(dx,dz),R=s.r*.65;if(d<R&&d>.001){me.x=s.x+dx/d*R;me.z=s.z+dz/d*R}}
  S.tod+=dt/DAY;if(S.tod>=1)newDay();
  SND.music(night()?'night':'camp');
  if(dance>0)dance-=dt;if(quiet>0)quiet-=dt;if(sermonT>0)sermonT-=dt;
  for(const f of S.fol.slice())follow(f,dt);
  More.campUpdate(dt);if((taleT+=dt)>.7){taleT=0;Tale.update()}
  for(const b of S.bld)if(b.type==='tarla'&&b.crop&&b.wet)b.grow=Math.min(1,b.grow+dt/(DAY*.45)*Herd.crops());
  for(const n of NODES)if(n.shake>0)n.shake-=dt;
  if(S.fol.length){S.evT-=dt;if(S.evT<=0&&!night()){S.evT=rand(80,130);happening();return}}
  if((saveT+=dt)>6){saveT=0;save()}
  // the buttons
  if(place){if(finger){const p=G.pick(finger[0],finger[1]-34);if(p){place.x=clamp(p[0],-RX,RX);place.z=clamp(p[1]===undefined?p[2]:p[p.length-1],-RZ,RZ)}}snap();setButton(0,'@check',t('Set','Koy'),!fits(place.gx,place.gz,place.type));setButton(1,'@cross',t('Done','Bitir'));setButton(2,'@flip',t('Turn','Çevir'));setButton(3,'','',true);$('b3').hidden=true;
    if(took(0))doPlace();if(took(1))place=null;if(took(2)&&place)place.fl=place.fl?0:1;return}
  $('b3').hidden=true;
  $('b2').hidden=false;target=find();setButton(0,target?target.ic:'b_ask',target?target.label:'',!target);setButton(1,'@hammer',t('Build','Yapı'));setButton(2,'h_sheep',t('Herd','Sürü')+' '+S.fol.length);
  if(took(0)&&target){use(target);me.cd=.34}else if(In.b[0]&&target&&HOLD[target.k]&&me.cd<=0){use(target);me.cd=.34}
  if(took(1))buildSheet();if(took(2))herdSheet()}

// ---------------------------------------------------------------- the stage
function scenery(){if(decor)return decor;const r=ART.rng(9),d=[],GR=[[.42,.74,.5],[.55,.86,.52],[.32,.6,.5]];
  for(let i=0;i<12;i++)d.push(['hill'+(1+i%3),-22+i*4+r()*2,-12-(i%3)*1.4,1.5+r()*.5]);
  for(let i=0;i<9;i++)d.push([i%3?'column':'totem',-15+i*3.7+r(),-11.2-r()*.8,1+r()*.5]);
  for(let i=0;i<46;i++){const s=i%2?1:-1,x=s*(13.4+r()*4),z=-10+i*.45+r();d.push(['tree'+(1+i%3),x,z,.8+r()*.5])}
  for(let i=0;i<22;i++){const x=-16+i*1.55+r();if(Math.abs(x)>2.6)d.push([i%4===1?'tree1':'tree3',x,-10-r()*1.2,.75+r()*.45])}
  for(let i=0;i<9;i++)d.push(['leafy',-17+i*4.2,11.2+r()*.3,1.15]);
  for(let i=0;i<7;i++){const x=-11.5+i*1.6;d.push(['fence',x<-2?x:x+14,-8.8+r()*.3,1])}
  for(const s of[-1,1])d.push(['flag',s*2.7,-8.2,1],['flag',s*4.4,-8.5,.85],['candles',s*1.5,-7.7,.8],['skull',s*2.1,-7.55,.7]);
  for(const q of[['crate',6.5,-4.9,.9],['barrel',7.3,-4.6,.9],['barrel',-5.5,.6,.8],['crate',-5.6,1.8,.8],['skull',-12.3,-2.8,1],['skull',12.3,3.2,1],['column',-12.6,5.6,1],['column',12.5,-6.6,1.1],['stringl',-5.6,-8.4,1.1],['stringl',5.9,-8.4,1.1],['shroom',-9.3,-7.4,1],['shroom',10.4,7,1.1],['shroom',-12.4,4.4,.9],['totem',-12.7,-6.6,1]])d.push(q);
  for(let i=0;i<8;i++){const a=i/8*6.283+.39;d.push(['candles',Math.cos(a)*3.75,Math.sin(a)*3.05,.55])}
  for(let i=0;i<420;i++){const x=(r()-.5)*28,z=(r()-.5)*20,e=x*x/14/14+z*z/10/10,q=r();if(e>1.1||Math.hypot(x,z*1.24)<4.1||Math.abs(x)<1.1&&z<0||Math.abs(z+.8)<.9&&Math.abs(x)<9)continue;const edge=e>.55;
    if(q<.10)d.push(['flower',x,z,.7+r()*.5,[[1,1,1],[1.2,.9,.5],[.9,.7,1.2]][i%3]]);else if(q<(edge?.26:.13))d.push(['fern',x,z,.6+r()*.55,GR[i%3]]);else if(q<(edge?.30:.14))d.push(['shroom',x,z,.5+r()*.35]);else if(q<(edge?.33:.15))d.push(['rock',x,z,.22+r()*.2]);else d.push(['grass',x,z,.75+r()*.6,GR[i%3]])}
  return decor=d}
/** Small wild things give way to what has been built. */
let wildN=-1,wild=null;const LOW={grass:1,flower:1,fern:1,shroom:1,rock:1,candles:1,crate:1,barrel:1,skull:1};
function shown(){const k=S.bld.length+(place?1e4:0)+S.bld.reduce((a,b)=>a+b.x*7+b.z*13,0);if(k===wildN)return wild;wildN=k;return wild=scenery().filter(q=>!LOW[q[0]]||!S.bld.some(b=>Math.hypot(b.x-q[1],b.z-q[2])<DB.bld[b.type].r*1.05+(b.type==='tarla'?.35:.15))&&!(Math.hypot(More.POND.x-q[1],(More.POND.z-q[2])*1.3)<2))}
/** The sky's mood, the same for everyone on the same day: 0 clear, 1 rain, 2 mist, 3 blossom, 4 wind. */
const weather=()=>S.day<3?3:[0,1,3,2,0,4,3,1,0,2,4,3][(S.day*7+3)%12];
const air=[];
function skyThings(k){if(G.lite)return;const w=weather(),c=G.cam,n=w===1?70:w===2?10:30;while(air.length<n)air.push({x:rand(-11,11),y:rand(0,7),z:rand(-8,7),p:rand(0,6.3),v:rand(.7,1.3)});air.length=Math.min(air.length,n);
  for(const a of air){if(w===1){a.y-=.26*a.v;if(a.y<0){a.y=7;a.x=rand(-11,11)}G.plate(c.x+a.x,a.y,c.z+a.z,0,-.1,{ns:1,nf:1,full:1,k:2});G.part('lane',mat(0,0,1.5,.16,.05),{t:[.7,.8,1],a:.42,ns:1})}
    else if(k>.5){const fl=.5+.5*Math.sin(T_*2.2+a.p*3);G.plate(c.x+a.x+Math.sin(T_*.5+a.p)*.7,.4+a.y*.3+Math.sin(T_*.8+a.p)*.2,c.z+a.z,0,-.1,{ns:1,nf:1,full:1});G.part('blob',mat(0,0,0,.24),{add:1,t:[1,.9,.4],a:fl*.9,ns:1})}
    else{a.y-=.008*a.v;a.x+=(w===4?.05:.012)*a.v;if(a.y<0){a.y=6.5;a.x=rand(-11,11)}if(a.x>11)a.x=-11;G.plate(c.x+a.x+Math.sin(T_+a.p)*.4,a.y,c.z+a.z,0,-.1,{ns:1,nf:1,k:1});G.part('petal',mat(0,0,T_*1.4*a.v+a.p,.85),{t:[[1,.45,.4],[1,.82,.7],[.95,.6,.9]][a.p*7%3|0],a:.9,ns:1})}}
  const f=w===2?.5:k*.22+.10;for(let i=0;i<(w===2?9:5);i++){const x=((i*5.3+T_*(.12+i%3*.05))%30)-15;G.plate(x,.35,-7.6+i*(w===2?2:3.4),0,-.2,{ns:1,nf:1,full:1,k:.6});G.part('fog',mat(0,.3,0,1.7,1.1),{t:k>.5?[.45,.5,.8]:[.85,.8,.95],a:f,ns:1})}}
function lights(n){const L=G.env.lights,F=1+Math.sin(T_*9)*.04+Math.sin(T_*23)*.03;
  const lamp=(x,y,z,r,c,i,g)=>{L.push({x,z,r,c,i});if(g)G.glow(x,y,z,g,c,i*.55)};
  lamp(SPOT.pot.x,.45,SPOT.pot.z+.1,3.6*F,[1,.56,.2],.35+n*.8,1.5*F);
  if(n>.12){lamp(SPOT.tent.x,.8,SPOT.tent.z+.9,3.2,[1,.5,.22],.75*n,1.3);L.push({x:SPOT.bell.x,z:SPOT.bell.z+.9,r:3.4,c:[1,.62,.34],i:.6*n});L.push({x:me.x,z:me.z,r:2.8,c:[.85,.7,.8],i:.5*n});lamp(SPOT.gate.x,.9,SPOT.gate.z+.5,3.4,[.95,.2,.2],.75*n,1.9);
    for(const s of[-1,1])lamp(s*1.5,.5,-7.6,1.8,[1,.6,.25],.6*n,.5);for(let i=0;i<8;i+=2){const a=i/8*6.283+.39;lamp(Math.cos(a)*3.75,.4,Math.sin(a)*3.05,1.5,[1,.62,.28],.55*n,.45)}
    for(const b of S.bld){if(b.built<1)continue;const l=DB.bld[b.type].li;if(l)lamp(b.x+(l[2]||0),l[0],b.z+.1,l[1]*F,[1,.62,.28],.95*n,l[1]*.36)}}}
function env(){const t=S.tod,e=G.env,k=t<.08?1-t/.08:t<.6?0:t<.76?(t-.6)/.16:1,dusk=Math.max(0,1-Math.abs(t-.64)/.12),w=weather();
  const mix=(a,b)=>a.map((v,i)=>lerp(v,b[i],k));
  e.amb=mix(w===1?[.86,.92,1.02]:w===2?[1,1.01,1.04]:[1.2,1.12,1],[.36,.38,.66]);e.amb[1]-=dusk*.18;e.amb[2]-=dusk*.26;e.amb[0]+=dusk*.06;
  e.sky0=mix(w===1?[.44,.46,.58]:[.92,.58,.5],[.16,.14,.36]);e.sky1=mix(w===1?[.2,.2,.34]:[.4,.22,.46],[.04,.03,.12]);e.sky0[0]+=dusk*.2;e.sky0[1]-=dusk*.1;
  e.fog=mix([.44,.32,.5],[.10,.09,.25]);e.rim=mix([1,.86,.6],[.45,.55,1]);e.rk=lerp(.5,.42,k);e.bounce=mix([.5,.62,.5],[.45,.5,.8]);
  e.night=k;e.shade=lerp(.42,.3,k);e.sx=lerp(-.55,.6,clamp(t/.7,0,1));e.sz=.32;return k}
function drawBld(b){const d=DB.bld[b.type],k=b.built;
  if(k<1){G.plate(b.x,0,b.z,0,-.16);G.part('scaf',mat(0,0,0,clamp(d.r,.6,1.2)));G.plate(b.x,1.25,b.z+.02,0,-.1,{ns:1,full:1,nf:1});G.part('lane',mat(-.5,0,0,.5,.14),{t:[.1,.05,.15],ns:1});G.part('lane',mat(-.5,0,0,.5*Math.max(.02,k),.14),{t:[1,.8,.3],ns:1});return}
  if(d.flat&&d.be){G.lay(d.pic,b.x,b.z,{sx:.8,sz:.8,r:b.fl?1.57:0});return}
  if(b.type==='dosek'){G.lay('bed',b.x,b.z,{});G.plate(b.x-.55,0,b.z-.3,0,-.16);G.part('bedpost',mat(0,0,0,.8));return}
  if(b.type==='kilim'){G.lay('rug',b.x,b.z,{sx:.8});return}
  if(b.type==='tarla'){G.lay('plot',b.x,b.z,{});if(b.wet)G.lay('wet',b.x,b.z,{});if(b.crop){for(let i=0;i<4;i++){const x=b.x+(i%2?.3:-.3),z=b.z+(i>1?.22:-.22);G.plate(x,0,z,0,-.16,{ns:1});if(b.grow<.45)G.part('sprout',mat(0,0,0,.6+b.grow));else G.part('crop_'+b.crop,mat(0,0,Math.sin(T_*2+i)*.04,.28+b.grow*.36))}}
    if(b.crop&&b.grow>=1)RIG.bub(b.x,b.z,1.1,'up',T_);return}
  const S_={yurt:'yurt',odunluk:'woodlot',ocak:'quarry',hela:'hela',sifa:'heal',ambar:'store',tezgah:'loom',kule:'tower',dilek:'wish',dinle:'listen',tahta:'stocks',mezar:'grave',fener:'lamp',bayrak:'bunt',heykel:'statue'}[b.type]||d.pic,m=mat(0,0,b.type==='bayrak'||b.type==='flag'?Math.sin(T_*1.5+b.x)*.015:0,d.s||(b.type==='mezar'?.7:b.type==='tahta'?.8:1));if(b.fl){m[0]*=-1;m[1]*=-1}
  G.plate(b.x,0,b.z,0,-.16);G.part(S_,m,d.tint?{t:d.tint}:undefined);if(b.type==='mezar'&&Doc.on('d1','a')){G.part('i_papatya',mat(.32,0,0,.5));G.part('i_papatya',mat(-.34,0,.2,.42))}}
function draw(){const k=env(),c=G.cam;eye.k=lerp(eye.k||0,eye.near?1:0,.12);if(busy&&eye.near)T_+=.03;frame(c,lerp(.92,.5,eye.k));const see_=eye.at||place;const hw=Math.tan(c.fov/2)*c.d*G.aspect;c.x=lerp(c.x,clamp((see_||me).x,-Math.max(0,14-hw),Math.max(0,14-hw)),.12);c.z=lerp(c.z,clamp((see_||me).z-.4,-6,eye.near?11:5),.12);c.y=.5;c.yaw=0;c.sh=0;
  G.begin();lights(k);skyThings(k);
  const cw=hw+3.4;
  for(const[n,x,z,s,tn]of shown()){if(Math.abs(x-c.x)>cw+(n[0]==='h'?9:n==='leafy'?2:0)+Math.max(0,-z)*.35)continue;const tuft=n==='grass'||n==='flower'||n==='fern';G.plate(x,0,z,0,-.16,{ns:tuft||n==='leafy'||n[0]==='h'});G.part(n,mat(0,0,n[0]==='t'?Math.sin(T_*.8+x)*.012:tuft?Math.sin(T_*1.4+x*2+z)*.07:0,s),tn?{t:tn}:undefined)}
  G.plate(SPOT.gate.x,0,SPOT.gate.z-.1,0,-.14);G.part('gatedark',mat(0,0,0,1));G.plate(SPOT.gate.x,0,SPOT.gate.z,0,-.14);G.part('gate',mat(0,0,0,1));
  RIG.tor({x:SPOT.keep.x,z:SPOT.keep.z,t:T_,yaw:me.x<SPOT.keep.x?3.14:0});
  G.plate(SPOT.bell.x,0,SPOT.bell.z,0,-.14);G.part('bellpost',mat(0,0,0,1));
  G.plate(SPOT.pot.x,0,SPOT.pot.z,0,-.16);G.part('pot',mat(0,0,0,.85));for(let i=0;i<3;i++)G.part('flame',mat(-.3+i*.3,.02,0,.55,.55+Math.sin(T_*11+i*2)*.12),{gl:1.3,ns:1});for(let i=0;i<3;i++){const p=(T_*.35+i/3)%1;G.part('smoke',mat(Math.sin(p*6+i)*.2,1.4+p*1.4,0,.4+p*.6),{a:.5*(1-p),ns:1})}
  G.plate(SPOT.tent.x,0,SPOT.tent.z,0,-.16);G.part('ptent',mat(0,0,0,1));
  if(S.runs)RIG.mag({x:SPOT.mag.x,z:SPOT.mag.z,t:T_});
  for(const n of NODES){const sh=n.shake>0?Math.sin(n.shake*60)*.05:0;G.plate(n.x,0,n.z,0,-.16);if(!free(n)){G.part(n.k==='tree'?'stump':n.k==='rock'?'rock':'bush',mat(0,0,0,n.k==='rock'?.45:n.k==='bush'?.6:1));continue}
    if(n.k==='tree')G.part(n.v,mat(0,0,sh+Math.sin(T_*.8+n.x)*.012,.85));else if(n.k==='rock')G.part('rock',mat(sh,0,0,1.1));else{G.part('bush',mat(0,0,0,1));G.part('berries',mat(0,.3,0,1))}}
  for(const b of S.bld)if(!(place&&place.mv===b))drawBld(b);
  More.drawPond(T_);Tale.drawNine(T_);Herd.draw(T_,busy?0:dt_);
  for(const m of S.mess)G.lay(m.k,m.x,m.z,{});
  for(const f of S.fol){const still=f._st!=='walk',pose=still?(f._pose==='idle'?'':f._pose):'';
    RIG.fol(f,{x:f.x,z:f.z,t:T_,mv:still?0:1,pose,tool:f._tool&&pose==='work'?f._tool:null,yaw:f._yw=lerp(f._yw===undefined?-.25:f._yw,(f._face||1)<0?3.35:-.25,.2),blink:(T_+f.id)%4<.12});
    const want=More.bubble(f),ic=f.sick?'sick':quiet<=0&&f.faith<28?'grr':f.hun<30?'hun':pose==='sleep'?'zz':want;if(ic&&(ic===want&&ic!=='note'||ic==='note'&&Math.floor(T_/2+f.id)%4===0||ic!==want&&Math.floor(T_/2+f.id)%3!==0))RIG.bub(f.x,f.z,1.55,ic,T_+f.id);
    G.lay('blob',f.x,f.z,{sx:.8,sz:.4,t:[.08,0,.12],a:.4,gl:1})}
  if(S.lawQ)RIG.bub(SPOT.bell.x,SPOT.bell.z,3.4,'ask',T_);
  if(S.pts&&!S.lawQ)RIG.bub(SPOT.bell.x,SPOT.bell.z,3.4,'up',T_);
  G.lay('blob',me.x,me.z,{sx:1,sz:.5,t:[.08,0,.12],a:.45,gl:1});
  RIG.ram({x:me.x,z:me.z,t:me.t,mv:me.mv,yaw:me.yw=lerp(me.yw===undefined?-.3:me.yw,me.face<0?3.44:-.3,.22),lag:me.mv*.4,cloak:S.cloak,lean:S.lean/100,blink:T_%3.3<.1,nod:me.act>0?Math.sin(me.act*22)*.12:0});
  if(target&&!place&&!busy){const o=target.o;G.lay('sel',o.x,o.z,{sx:target.k==='gate'?2:target.k==='pond'?2.2:target.k==='fol'||target.k==='mess'?.7:1.2,r:T_,a:.75,t:[1,.85,.5],gl:1.2})}
  if(place){const x=place.gx,z=place.gz,ok=fits(x,z,place.type),d=DB.bld[place.type],r=d.r,gt={t:ok?[.7,1,.7]:[1,.4,.4],a:.28,gl:1.2};for(let i=-4;i<=4;i++){G.lay('lane',x-2,z+i*.5,{...gt,sx:2,sz:.05});G.lay('lane',x+i*.5,z-2,{...gt,r:1.5708,sx:2,sz:.05})}
    G.lay('ring',x,z,{sx:Math.max(.4,r)*1.05,sz:Math.max(.4,r)*.8,t:ok?[.6,1,.6]:[1,.3,.3],a:.8,gl:1.2});const g={type:place.type,x,z,built:1,fl:place.fl};drawBld(g)}
  G.end()}
function enter(){for(const f of S.fol)if(!(Math.abs(f.x)<99)||!(Math.abs(f.z)<99)){f.x=rand(-3,3);f.z=rand(1,4)}Herd.X();eye.at=null;eye.near=0;G.page(1,ART.camp.list());for(const k in ICONS)delete ICONS[k];G.ground(ART.camp.ground());btnCache.fill('');me.x=0;me.z=-5.8;G.cam.x=0;G.cam.z=-5;for(const f of S.fol)f._st='';place=null;hudDirty=true}
return{see,drag,placing:()=>!!place,eye,enter,scenery,get T_(){return T_},spot:n=>SPOT[n],update,draw,goal,me,join,makeFollower,addFaith,faithAll,newDay,nameOf,has,node,SPOT,NODES,lean,devNeed,servings,bellSheet,herdSheet,buildSheet,potSheet,gateSheet,folkSheet,happening}
})();
