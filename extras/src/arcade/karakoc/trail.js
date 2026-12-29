'use strict';
/* The road beyond the gate: the map of the night, what stands in a room, rooms of other kinds, the heavy blow, and everything a hit throws up. */
const Trail=(()=>{
const X=()=>{const x=More.X();if(!x.dark)x.dark=[0,0,0,0];if(x.best===undefined)x.best=0;return x};
Object.assign(DB.land[0],{e:['Rake-Hand','Tırmık El']});Object.assign(DB.land[1],{e:['Old Dribble','Salya Baba']});Object.assign(DB.land[2],{e:['The Gnawer','Kemirgen']});Object.assign(DB.land[3],{e:['First Ember','İlk Köz']});
Object.assign(DB.weap,{zincir:{n:['Bell flail','Çıngıraklı topuz'],dmg:13,spd:.44,r:1.8,arc:2.4,kb:3.4,d:['Each blow rings on to another','Her vuruş yanındakine sıçrar'],sp:'bell'},kirmen:{n:['Spindle','Kirmen'],dmg:15,spd:.42,r:2.5,arc:.62,kb:3,d:['Reaches far, runs them through','Uzağa yetişir, dizer geçer'],sp:'lance'}});
Skin.def('heavy',x=>{const{pc,star,ln,el,fi}=ART;pc(x,star(32,32,30,15,8,.2),'#c3202f',{ow:3,cast:3,box:[0,0,64,64]});pc(x,star(32,32,18,8,8,.2),'#ffb347',{ow:2,cast:0,box:[0,0,64,64]});fi(x,el(32,32,5),'#fff')});
Skin.def('map',x=>{const{pc,ln,el,fi}=ART;pc(x,'M6 14L22 8L42 14L58 8V50L42 56L22 50L6 56Z','#f3e6ca',{ow:3,cast:3,box:[0,0,64,64]});ln(x,'M22 8V50M42 14V56','#a98f78',2.4);ln(x,'M14 44Q18 30 30 32Q40 34 48 20','#c3202f',4,{dash:[5,5]});fi(x,el(49,19,4.5),'#c3202f')});

// ---------------------------------------------------------------- the map
const IC=k=>({fight:'i_kemik',loot:'i_'+DB.land[k].m,card:'i_kart',heal:'i_kalp',rescue:'h_sheep',shop:'i_zil',boss:'mark',shrine:'flame',forge:'w_tokmak',chest:'dicebox',bells:'pBell',elite:'skull',trap:'spikes',garden:'i_basak',dress:'i_kumas',camp:'candles',dice:'ask4',pact:'b_sick'});
const IS={elite:.75,trap:.65,chest:.7,dress:1.05,camp:.8,dice:.9,pact:1.3,shrine:1.1,garden:1.05};
const NM={fight:['Foes','Düşman'],loot:['Spoils','Ganimet'],card:['Card','Kart'],heal:['Hearts','Kalp'],rescue:['Someone tied up','Bağlı biri'],shop:['Magpie','Saksağan'],boss:['The keeper of the land','Yerin sahibi'],shrine:['A fire that asks','İsteyen ateş'],forge:['Anvil','Örs'],chest:['Guarded chest','Bekçili sandık'],bells:['Four bells','Dört çan'],elite:['A strong one','Güçlü biri'],trap:['The biting hall','Isıran geçit'],garden:['Wild garden','Yaban bahçe'],dress:['Lost wardrobe','Kayıp dolap'],camp:['Campfire','Kamp ateşi'],dice:['Bone thrower','Aşıkçı'],pact:['A bad bargain','Kötü pazarlık']};
function pickType(k,l,kind,used){const w={fight:5,loot:3,card:3,heal:1.3,rescue:1.4,shop:1.7,shrine:1.3,forge:1.5,chest:1.8,bells:1.2,elite:l>1?2.2:0,trap:1.4,garden:1.6,dress:1.1,camp:1.5,dice:1,pact:1.1};if(kind==='endless'){w.elite=3;w.fight=6}for(const u of used)w[u]=u==='fight'?w[u]*.5:0;let s=0;for(const q in w)s+=w[q];let r=Math.random()*s;for(const q in w)if((r-=w[q])<=0)return q;return'fight'}
function plan(R){const k=R.k,kind=R.kind;if(kind==='tut')return[[{t:'tut',l:[]}]];if(kind==='final')return[[{t:'boss',l:[]}]];
  if(kind==='endless')R.bk=R.sec%2?'s':'g';const total=kind==='endless'?6:(kind==='guard'?6:kind==='dark'?8:7)+(k>1&&kind!=='dark'?1:0),m=[[{t:'fight',l:[]}]];
  for(let i=1;i<total-2;i++){const n=i===1?2:2+irand(2),l=[],used=[];for(let j=0;j<n;j++){const ty=pickType(k,i,kind,used);used.push(ty);l.push({t:ty,l:[]})}m.push(l)}
  // one is always tied up somewhere on the way, and a strong one stands before the great
  const rl=m[Math.min(m.length-1,1+irand(m.length-1))];if(kind!=='endless'&&!m.some(l=>l.some(n=>n.t==='rescue')))rl[irand(rl.length)].t='rescue';
  if(kind!=='guard'&&!m.some(l=>l.some(n=>n.t==='elite'))){const l=m[m.length-1];const n=l.find(n=>n.t!=='rescue')||l[0];n.t='elite'}
  m.push(shuffle(['heal','shop','camp','forge']).slice(0,2).map(t=>({t,l:[]})));m.push([{t:'boss',l:[]}]);
  for(let i=0;i<m.length-1;i++){const a=m[i],b=m[i+1];a.forEach((n,j)=>{const c=a.length<2?(b.length-1)/2:j*(b.length-1)/(a.length-1);if(a.length<2)b.forEach((_,q)=>n.l.push(q));else{n.l.push(Math.round(c));const o=Math.round(c)+(Math.random()<.5?1:-1);if(Math.random()<.72&&b[o])n.l.push(o)}});b.forEach((_,q)=>{if(!a.some(n=>n.l.includes(q))){const j=a.length<2?0:Math.round(q*(a.length-1)/Math.max(1,b.length-1));a[j].l.push(q)}});a.forEach(n=>n.l=[...new Set(n.l)].sort((x,y)=>x-y))}
  return m}
function exits(R){const n=R.map[R.n]&&R.map[R.n][R.at];if(!n)return[];const c=n.l.length,xs=c<2?[0]:c<3?[-2.8,2.8]:[-3.7,0,3.7];return n.l.map((i,j)=>({type:R.map[R.n+1][i].t,i,x:xs[j]}))}
function mapSheet(){const R=Run.R;if(!R||!R.map)return;const m=R.map,L=m.length,wide=innerWidth>innerHeight,pos=(i,j)=>{const u=(i+.5)/L*100,v=(j+1)/(m[i].length+1)*100;return wide?[u,v]:[v,100-u]},ic=IC(R.k);let lines='',nodes='';
  R.way=R.way||[];m.forEach((l,i)=>l.forEach((n,j)=>{const[x,y]=pos(i,j);for(const q of n.l){const[a,b]=pos(i+1,q),went=R.way[i]===j&&R.way[i+1]===q,can=i===R.n&&j===R.at;lines+=`<line x1="${x}" y1="${y}" x2="${a}" y2="${b}" class="${went?'w':can?'c':''}"/>`}
    const st=i<R.n?(R.way[i]===j?'was':'miss'):i===R.n?(j===R.at?'here':'miss'):'';nodes+=`<div class="nd ${st}" style="left:${x}%;top:${y}%">${img(ic[n.t]||'i_kemik')}<small>${T(NM[n.t])}</small></div>`}));
  sheet(T(DB.land[R.k].n)+(R.dark?' · '+t('the other side','öte yüz'):''),`<div class="note mapp ${wide?'wd':''}"><svg viewBox="0 0 100 100" preserveAspectRatio="none">${lines}</svg>${nodes}</div>${R.cards.length?`<div class="row">${R.cards.map(c=>`<span class="cc">${img('@c_'+c)}<small>${T(DB.cards[c].n)}</small></span>`).join('')}</div>`:''}`,{})}

// ---------------------------------------------------------------- what a room is furnished with
function furnish(room,R,rr){const{hw,hh,type}=room;R.way=R.way||[];R.way[R.n]=R.at;
  for(const s of[-1,1]){room.lamps.push({x:s*(hw-.35),z:-hh+.35},{x:s*(hw-.1),z:hh*.45})}
  if(R.kind==='tut')return;
  if(['fight','loot','card','heal','rescue','chest'].includes(type)){const p=[[],[[-2.6,-.4],[2.6,-.4]],[[0,-.6]],[[-3,-1.7],[3,-1.7],[-3,1.3],[3,1.3]],[[-1.4,-1.2],[1.6,.9]],[[-3.4,.2],[0,-1.9],[3.4,.2]]][irand(R.n?6:2)];
    if(!(type==='rescue'||type==='chest'))for(const q of p)room.blocks.push({x:q[0]+(rr()-.5)*.5,z:q[1]+(rr()-.5)*.4,r:.62+rr()*.2})}
  if(type==='boss'&&R.kind!=='final')for(const s of[-1,1])room.blocks.push({x:s*(hw-1.4),z:hh-1.9,r:.6})}
const HEX={kor:{n:['Dull edge','Kör ağız'],d:['You hit a fifth softer','Beşte bir yumuşak vurursun']},hiz:{n:['Restless land','Huzursuz toprak'],d:['Everything here is faster','Buradaki her şey hızlanır']},agir:{n:['Wet wool','Islak yün'],d:['You walk slower','Ağır yürürsün']},dar:{n:['Thin skin','İnce deri'],d:['One heart less','Bir kalp eksik']}};
const QUIET=['trap','garden','dress','camp','dice','pact'];
function setup(room,R,api){const ty=room.type;
  if(ty==='elite'){room.blocks=[];Run.spawnBoss('e');return}
  room.alt={x:0,z:-1.7};if(ty==='garden'){room.alt=null;room.plants=[];const m=['yemis','kok','mantar','basak','papatya'];for(let i=0;i<13;i++){let x,z,n=0;do{x=rand(-room.hw+1,room.hw-1);z=rand(-room.hh+1.2,room.hh-2)}while(room.plants.some(p=>Math.hypot(p.x-x,p.z-z)<1)&&++n<20);room.plants.push({x,z,k:i<4?DB.land[R.k].m:choice(m),hp:1})}}
  if(ty==='trap'){room.alt.z=-room.hh+1.6;room.tt=1}
  api.clear()}
function step(room,dt,R,api){if(room.type==='trap'&&!room.used){room.tt-=dt;if(room.tt<=0){room.tt=.62;const v=Math.random()<.35;room.lanes.push(v?{x:rand(-room.hw+1,room.hw-1),z:-room.hh,a:1.5708,len:room.hh*2,w:.9,d:.95,t:0,dmg:1,thorn:1}:{x:-room.hw,z:clamp(api.ME.z+rand(-2.4,1.2),-room.hh+1,room.hh-1.6),a:0,len:room.hw*2,w:.9,d:.95,t:0,dmg:1,thorn:1})}}}
function cutThings(room,x,z,r,api){for(const p of room.plants||[])if(p.hp&&Math.hypot(p.x-x,p.z-z)<r){p.hp=0;Run.burst(p.x,.4,p.z,6,'petal');SND.play('rip');api.drop(p.x,p.z,p.k,2)}}
function cleared(room,R,api){if(room.type==='elite'){for(let i=0;i<8;i++)api.drop(rand(-1.5,1.5),rand(-2,1),'kemik',2);api.drop(0,-1,'soz',1);api.drop(.6,-1,'kumas',1);room.cardAt={x:0,z:-1.4};R.elites=(R.elites||0)+1}
  if(room.type==='chest'&&Math.random()<.4)api.drop(0,-.5,'soz',1);if(room.type==='fight'&&Math.random()<.10)api.drop(0,-.5,'papatya',2)}
async function visit(room,R,api){room.used=1;const ty=room.type;
  if(ty==='trap'){SND.play('win');for(let i=0;i<7;i++)api.drop(room.alt.x+rand(-1,1),room.alt.z+rand(0,1),choice(['kemik','bez',DB.land[R.k].m]),2);api.drop(room.alt.x,room.alt.z+.4,'soz',1);room.lanes=[];return}
  if(ty==='dress'){const n=2+irand(2);R.loot.kumas=(R.loot.kumas||0)+n;const g=Herd.gift();SND.play('card');await ask(T(NM.dress),`<p>${t('Everything in it fits somebody.','İçindeki her şey birine oluyor.')}</p><p>${img('i_kumas','style="width:34px;display:inline;vertical-align:middle"')} ${n}${g?` · <b>${g}</b>`:''}</p>`,[{k:1,n:t('Take it','Al'),go:1}]);hudDirty=true;return}
  if(ty==='camp'){const c=More.comp,k=await ask(T(NM.camp),`<p>${t('Somebody left in the middle of supper.','Biri yemeğin ortasında kalkıp gitmiş.')}</p>`,[{k:'h',ic:'i_kalp',n:t('Sleep a little','Biraz uyu'),d:t('two hearts','iki kalp'),go:1},{k:'i',ic:'@c_dolu',n:t('Grind ink','Mürekkep ez'),d:t('full ink, hits a tenth harder','mürekkep dolar, onda bir sert vurursun')},...(c?[{k:'c',ic:'h_'+c.f.sp,n:t('Talk','Dertleş'),d:t('your companion learns','yoldaşın gelişir')}]:[])]);if(k==='h')api.heal(2);if(k==='i'){R.ink=100;R.up=(R.up||0)+.5}if(k==='c'){More.grow(c.f,18);Camp.addFaith(c.f,12)}SND.play('heart');return}
  if(ty==='dice'){const r=await Places.dice(irand(4),{run:1});if(r==='win'){R.loot.kumas=(R.loot.kumas||0)+1;await api.cardPick()}return}
  if(ty==='pact'){const l=shuffle(Object.keys(HEX).filter(h=>!R.hex[h])).slice(0,2),k=await ask(T(NM.pact),`<p>${t('Two cards. The price is written small.','İki kart. Bedeli küçük harflerle yazılı.')}</p>`,[...l.map(h=>({k:h,ic:'b_sick',n:T(HEX[h].n),d:T(HEX[h].d)})),{k:'',n:t('Walk on','Geç git')}]);if(!k)return;R.hex[k]=1;if(k==='dar'){R.max=Math.max(1,R.max-1);R.hp=Math.min(R.hp,R.max)}SND.play('curse');await api.cardPick();await api.cardPick()}}
const PIC={trap:['dicebox',1],dress:['wardrobe',.9],camp:['candles',1.2],pact:['blk3',.7],dice:['dicebox',.8]};

// ---------------------------------------------------------------- set out, fall, go on
function runStart(R){const x=X();R.max+=Doc.boon('kalp')+(Doc.on('d2','a')?Math.min(2,Herd.stones()/4|0):0)+Herd.horn('kalp');R.hp=R.max;R.ink=Math.min(100,R.ink+Doc.boon('hokka')*15);R.gifts=(x.moon?2:0)+Herd.horn('kart');x.moon=0;if(R.kind==='endless')R.heat=0;Herd.runStart(R)}
const power=R=>Herd.charmMul();
/** Whoever has beaten you keeps a scratch from it: each lost fight takes a fifteenth off a keeper not yet beaten, six times at most. */
const tkey=R=>R.kind+(R.kind==='final'?R.fin:R.k),fresh_=R=>!R.dark&&(R.kind==='guard'?!S.guard.includes(R.k):R.kind==='spirit'?!S.spirit.includes(R.k):R.kind==='final'&&!S.ended);
const worn=R=>fresh_(R)?1-Math.min(6,(X().tries||{})[tkey(R)]||0)/15:1;
function fell(R){if(R.kind==='endless')record(R);const b=R.room&&R.room.boss;if(b&&b.boss!=='e'&&fresh_(R)){const x=X();x.tries=x.tries||{};x.tries[tkey(R)]=(x.tries[tkey(R)]||0)+1}}
function record(R){const x=X();x.best=Math.max(x.best,R.depth);x.endruns=(x.endruns||0)+1}
async function afterBoss(R,api,H){const x=X();
  if(R.kind==='dark'){const first=!x.dark[R.k];x.dark[R.k]++;R.loot.kiymik=(R.loot.kiymik||0)+(first?5:3);R.loot.kumas=(R.loot.kumas||0)+3;R.loot.kemik=(R.loot.kemik||0)+30;R.loot.soz=(R.loot.soz||0)+1;if(first)More.find();await ask(T(DB.land[R.k].s),`<p>${t('The other side of the land goes quiet.','Yerin öte yüzü sustu.')}</p><p>${H.lootLine(1)}</p>`,[{k:1,n:t('Home','Obaya'),go:1}]);H.takeHome(1);H.home();return}
  record(R);R.loot.kiymik=(R.loot.kiymik||0)+1+(R.sec>>1);R.loot.kemik=(R.loot.kemik||0)+15;R.loot.soz=(R.loot.soz||0)+1;
  const go=await ask(t('The slope goes on','Yokuş sürüyor'),`<p>${t('Rooms climbed: ','Çıkılan oda: ')}<b>${R.depth}</b> · ${t('best ','en iyi ')}${x.best}</p><p>${H.lootLine(1)}</p>`,[{k:1,n:t('Climb on','Çıkmaya devam'),go:1},{k:0,n:t('Turn home','Eve dön')}]);
  if(!go){H.takeHome(1);H.home();return}
  R.sec++;R.heat=(1+(R.heat||0))*(1.24+R.sec*.03)-1;R.k=(R.k+1+irand(2))%4;R.way=[];R.n=-1;R.at=0;R.over=0;R.map=plan(R);R.total=R.map.length;R.used=0;Run.stage(R.k);R.hp=Math.min(R.max,R.hp+1);Run.go('fight')}

// ---------------------------------------------------------------- the heavy blow: every weapon has one
const heavyCost=R=>18*(R.cards.includes('ofke')?.7:1);
function heavy(R,api){const ME=api.ME,w=DB.weap[R.weapon],n=api.nearest(9),a=n?Math.atan2(n.z-ME.z,n.x-ME.x):ME.face>0?0:3.14159,room=R.room,p=w.dmg*DB_POW(),hit=(e,d,kb,cr)=>{const dx=e.x-ME.x,dz=e.z-ME.z,l=Math.hypot(dx,dz)||1;api.hurtFoe(e,d,dx/l*kb,dz/l*kb,1,cr)},near=(r,f)=>{for(const e of api.foes().slice())if(Math.hypot(e.x-ME.x,e.z-ME.z)<r+e.r)f(e)};
  ME.ang=a;if(Math.abs(Math.cos(a))>.15)ME.face=Math.cos(a)>0?1:-1;ME.atk={t:.06,d:.5,hit:1,reach:w.r*1.5,w:{...w,arc:3},c:2};ME.cd=.55;ME.comboT=0;ME.sq=-.3;ME.inv=Math.max(ME.inv,.3);Run.shake(.22);SND.play('heavy');R.stop=.06;
  const ln_=(len,wd,d)=>{for(const e of api.foes().slice()){const dx=e.x-ME.x,dz=e.z-ME.z,u=dx*Math.cos(a)+dz*Math.sin(a),v=Math.abs(-dx*Math.sin(a)+dz*Math.cos(a));if(u>-.4&&u<len+e.r&&v<wd+e.r)hit(e,d,5,1)}};
  switch(w.sp){
    case'snip':ln_(3.2,.8,p*3.6);api.shot(ME.x,ME.z,a,15,'bBlade',{me:1,dmg:p*1.2,life:.35,pierce:1,spin:20});break;
    case'pull':near(5,e=>{if(!e.boss){e.x=lerp(e.x,ME.x+Math.cos(a)*1.3,.75);e.z=lerp(e.z,ME.z+Math.sin(a)*1.3,.75);e.frz=1.1}hit(e,p*1.6,0)});api.ring(ME.x,ME.z,5);break;
    case'slam':near(3.1,e=>{hit(e,p*1.7,9);if(!e.boss)e.frz=.8});api.ring(ME.x,ME.z,3.2);SND.play('boom');break;
    case'reap':ME.spinT=.75;near(2.1,e=>hit(e,p*1.5,3));break;
    case'stab':for(let i=-3;i<=3;i++)api.shot(ME.x,ME.z,a+i*.13,13,'bBone',{me:1,dmg:p*1.5,life:.8,fly:1});break;
    case'fan':near(3.4,e=>hit(e,p*1.2,14));room.shots=room.shots.filter(s=>s.me);for(let i=-2;i<=2;i++)api.shot(ME.x,ME.z,a+i*.3,11,'bBlade',{me:1,dmg:p*1.3,life:.8,pierce:1,spin:14});break;
    case'bell':near(3,e=>{hit(e,p*1.8,4);e.frz=e.boss?.4:1.4});api.ring(ME.x,ME.z,1.6);api.ring(ME.x,ME.z,3);SND.play('bigbell');break;
    case'lance':ln_(8,.45,p*2.6);api.shot(ME.x,ME.z,a,19,'bBlade',{me:1,dmg:p,life:.5,pierce:1,fly:1});break}
  room.rays=room.rays||[];room.rays.push({x:ME.x,z:ME.z,a,t:0,sp:w.sp})}
const DB_POW=()=>1+(Run.R.up||0)*.22;

// ---------------------------------------------------------------- what a hit throws up
function num(room,e,d,crit){if(opt.nums===0||d<1.5)return;if(room.nums.length>22)room.nums.shift();room.nums.push({x:e.x+rand(-.25,.25),y:e.boss?1.9:1.2,z:e.z+.3,s:String(Math.round(d)),c:crit,t:0,vx:rand(-.6,.6)})}
function star(room,x,y,z,s){room.stars=room.stars||[];if(room.stars.length<14)room.stars.push({x,y,z:z+.25,s,r:rand(0,6),t:0})}
const INK=[[.36,.05,.14],[.12,.3,.34],[.62,.55,.68],[.75,.22,.06]];
function fall(room,e,R){room.dying.push({e,t:0,d:e.boss?1.5:.34});if(room.decals.length>34)room.decals.shift();for(let i=0;i<(e.boss?6:1);i++)room.decals.push({x:e.x+(i?rand(-2,2):0),z:e.z+(i?rand(-1.2,1.2):0),s:(e.boss?1.3:.75)*rand(.8,1.3),r:rand(0,6),t:0});
  const P=room.parts;for(let i=0;i<(e.boss?8:2)&&P.length<100;i++)P.push({x:e.x,y:.8,z:e.z,vx:(i%2?1:-1)*rand(1.5,3.5),vy:rand(3,5.5),vz:rand(-1,1),s:'half1',sc:e.boss?1.2:.62,life:.95,r:rand(0,6)})}
function fx(room,dt,R){for(const l of['nums','dying','stars','rays'])if(room[l])for(let i=room[l].length-1;i>=0;i--){const q=room[l][i];q.t+=dt;if(q.t>(q.d||(l==='nums'?.75:l==='rays'?.35:.2)))room[l].splice(i,1)}
  for(const d of room.decals)d.t+=dt;const ME=Run.ME;if(ME.ghost){for(const g of ME.ghost)g.t+=dt;ME.ghost=ME.ghost.filter(g=>g.t<.24)}
  if(ME.spinT>0){ME.spinT-=dt;ME.sT=(ME.sT||0)+dt;ME.ang+=dt*18;if(ME.sT>.16){ME.sT=0;const w=DB.weap[R.weapon];for(const e of Run.api.foes().slice())if(Math.hypot(e.x-ME.x,e.z-ME.z)<2.2+e.r)Run.api.hurtFoe(e,w.dmg*DB_POW()*.8,0,0,1);SND.play('swing')}}}
function bar(f){if(!(f.hb>0)||f.hp<=0||f.elite&&0)return;const w=.62*(f.big||1),y=1.35*(f.big||1)+(f.y||0);G.plate(f.x-w/2,y,f.z+.1,0,-.1,{ns:1,full:1,nf:1,k:.4});G.part('lane',mat(-.03,0,0,w/2+.03,.24),{t:[.07,.02,.1],ns:1});G.part('lane',mat(0,0,0,w/2*clamp(f.hp/f.max,0,1),.14),{t:[1,.35,.3],ns:1})}
const mote=[];
function back(room,T_,R){if(G.lite)return;const k=R.k,c=G.cam;while(mote.length<34)mote.push({x:rand(-8,8),y:rand(0,4.5),z:rand(-6,6),p:rand(0,6.3),v:rand(.6,1.4)});
  for(const m of mote){if(k===3){m.y+=.018*m.v;if(m.y>4.8){m.y=0;m.x=rand(-8,8)}}else{m.y-=(k===1?-.003:.007)*m.v;if(m.y<0||m.y>4.8){m.y=k===1?0:4.6;m.x=rand(-8,8)}}const x=c.x+m.x+Math.sin(T_*.7+m.p)*.4;G.plate(x,m.y,c.z+m.z,0,-.1,{ns:1,nf:1,full:1,k:.6});
    if(k===0)G.part('petal',mat(0,0,T_*m.v+m.p,.8),{t:[1,.4,.42],a:.8,ns:1});else if(k===2)G.part('blob',mat(0,0,0,.16*m.v),{t:[1,.98,.9],a:.55,ns:1});else G.part('blob',mat(0,0,0,k===3?.2:.26),{add:1,t:k===1?[.3,1,.7]:[1,.42,.1],a:.5+.5*Math.sin(T_*3+m.p*4),ns:1})}
  for(let i=0;i<4;i++){const x=((i*5.1+T_*.22*(i%2?1:-1)+40)%20)-10;G.plate(x,.2,-room.hh+.2+i*1.1*(i%2?3:1),0,-.2,{ns:1,nf:1,full:1,k:.5});G.part('fog',mat(0,.35,0,1.6,1),{t:[[.8,.3,.42],[.25,.7,.72],[.95,.88,.8],[.6,.2,.14]][k],a:R.dark?.34:.22,ns:1})}
  if(!room.shaft)room.shaft=[rand(-4,-1),rand(1,4)];for(const x of room.shaft){G.plate(x,0,-room.hh*.35,0,-.1,{ns:1,nf:1,full:1,k:-.5});G.part('shaft',mat(0,-.2,-.22,1.5,1.5),{add:1,t:R.dark?[.25,.3,.7]:[[1,.55,.4],[.3,.8,.8],[1,.9,.7],[1,.4,.2]][k],a:.16+.05*Math.sin(T_*.6+x),ns:1})}
  for(const l of room.lamps){G.plate(l.x,0,l.z,0,-.16);G.part('lampR',mat(0,0,Math.sin(T_*1.2+l.x)*.02,.85))}}
function under(room,T_,R){for(const d of room.decals)G.lay('splat',d.x,d.z,{r:d.r,sx:d.s*Math.min(1,.4+d.t*8),sz:d.s*.8*Math.min(1,.4+d.t*8),t:INK[R.k],a:.62*Math.max(.35,1-d.t*.04)});
  for(const b of room.blocks){G.plate(b.x,0,b.z+b.r*.4,0,-.16);const near=Run.ME.z<b.z&&Math.abs(Run.ME.x-b.x)<1&&Run.ME.z>b.z-2;G.part('blk'+R.k,mat(0,0,0,b.r*1.35),near?{a:.6}:undefined);G.lay('blob',b.x,b.z+.1,{sx:b.r*3.4,sz:b.r*1.9,t:[.04,0,.07],a:.5,gl:1})}
  for(const p of room.plants||[]){if(!p.hp)continue;G.plate(p.x,0,p.z,0,-.16,{ns:1});G.part('fern',mat(0,0,Math.sin(T_*1.6+p.x)*.06,.8),{t:[.5,.85,.5]});G.plate(p.x,.3,p.z+.05,0,-.16);G.part('i_'+p.k,mat(0,0,Math.sin(T_*1.6+p.x)*.1,.85))}
  const a=room.alt,q=PIC[room.type];if(a&&q&&!More.ROOMS.includes(room.type)){G.plate(a.x,0,a.z,0,-.16);G.part(q[0],mat(0,0,0,q[1]));if(room.type==='dice'&&!room.used)RIG.fol({id:3,n:5,sp:'fox',coat:3,rank:0,tr:[],lk:{h:'sarik',r:5,m:''}},{x:a.x+1.2,z:a.z-.1,t:T_,pose:'sit',yaw:3.3});
    if(room.type==='camp'){for(let i=0;i<3;i++)G.part('flame',mat(-.3+i*.3,.1,0,.7,.7+Math.sin(T_*11+i*2)*.14),{gl:1.4,ns:1});G.glow(a.x,.5,a.z+.1,1.6,[1,.5,.2],.5)}
    if(!room.used&&room.cleared)G.lay('ring',a.x,a.z+.1,{sx:1.2,sz:.75,r:T_,t:[1,.85,.5],a:.7,gl:1.2})}}
function over(room,T_,R){
  for(const q of room.dying){const e=q.e,k=q.t/q.d;if(e.boss){const o={...e,yaw:e._y||0,s:(e.boss==='s'?.9:e.boss==='e'?1.95:1)*(1-k*.25),fl:.5+.5*Math.sin(q.t*50),a:1-Math.max(0,k-.6)*2.5,y:0,sq:k*.35,rot:Math.sin(q.t*38)*.05,roll:0,tint:undefined};(e.boss==='e'?RIG.E[e.i][[1,2,0,1][e.i]]:(e.boss==='g'?RIG.Gd:RIG.Sp)[e.i])(o);G.glow(e.x,1.6,e.z+.2,2+k*3,[1,.7,.4],(1-k)*.8)}
    else RIG.E[R.k][e.spr]({x:e.x,y:0,z:e.z,yaw:e._y||0,t:e.t,mv:0,k:0,fl:1-k,sq:.25+k*.9,roll:e.roll,a:1-k*.9,s:(e.big||1)*(1+k*.2),tint:e.tint||e.hue})}
  for(const s of room.stars||[]){const k=s.t/.2;G.plate(s.x,s.y,s.z,0,-.1,{ns:1,full:1,nf:1,k:.3});G.part('hitstar',mat(0,0,s.r,s.s*(.35+k*.65)),{a:1-k*k,ns:1})}
  for(const q of room.rays||[]){const k=q.t/.35;if(q.sp==='snip'||q.sp==='lance')G.lay('lane',q.x,q.z,{r:q.a,sx:q.sp==='lance'?4.2:1.8,sz:(1-k)*(q.sp==='lance'?1.5:2.6),t:[1,.9,.7],a:(1-k)*.9,gl:1.3,y:.5});else for(let i=0;i<2;i++)G.lay('slash2',q.x,q.z,{r:q.a+k*7+i*3.14,sx:1.5+k,sz:1.4+k,t:[1,.6,.35],a:(1-k)*.8,gl:1.3,y:.55})}
  for(const n of room.nums){const k=n.t/.75,sc=(n.c?.62:.42)*(k<.15?.6+k*3.6:1.14-k*.2);G.plate(n.x+n.vx*n.t,n.y+k*1-(k*k)*.4,n.z,0,-.1,{ns:1,full:1,nf:1,k:3});const w=.27*sc*1.1;for(let i=0;i<n.s.length;i++)G.part('n'+n.s[i],mat((i-(n.s.length-1)/2)*w,0,0,sc),{a:k>.7?1-(k-.7)*3.3:1,t:n.c?[1,.62,.2]:[1,1,1],ns:1})}
  if(!G.lite)for(let i=0;i<4;i++){const x=-6.6+i*4.4+(i%2)*.7;G.plate(x,-.4,room.hh+2.9,0,-.16,{ns:1,k:4});G.part('fgdark',mat(0,-.5,Math.sin(T_*.6+i)*.01,1.15,.8),{t:[[1.6,.8,1],[.8,1.3,1.6],[1.5,1.3,1.5],[1.5,.7,.7]][R.k],a:.95,ns:1})}}
return{X,plan,exits,mapSheet,furnish,setup,QUIET,step,cutThings,cleared,visit,afterBoss,fell,runStart,power,worn,heavy,heavyCost,num,star,fall,fx,bar,back,under,over,IC,IS,NM,HEX}
})();
