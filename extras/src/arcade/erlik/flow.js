'use strict';
// climbs, halls, doors, gifts, home and daybreak
const COST={kormos:1,archer:1,beetle:.6,albiz:1.2,thrall:2.6,frog:1.2,drowned:1.6,leech:.6,flower:1.3,wolf:1.4,reaper:1.8,hawk:1,balbal:2.6,cen:2,ox:3.2,guard:2.3,nailer:1.7,hand:1.5,mirror:3.2};
function fadeThen(fn,col){if(G.fadeCb)return;G.fadeCb=fn;G.fadeTo=1;G.fadeCol=col||[.03,0,.06]}
function clearWorld(){G.pet=null;G.foes.length=G.shots.length=G.haz.length=G.parts.length=G.orbs.length=G.npcs.length=G.jars.length=G.bolts.length=0;G.spots=[];G.waves=[];G.use=null;G.red=0;if(G.room){G.room.free_();G.room=null}}
function placePlayer(x,z,yaw){const p=G.p;p.x=x;p.z=z;p.y=0;p.yaw=yaw;p.act=null;p.buf=null;p.dashT=0;p.iv=.35;p.A.a.sp=[0,0,0,0];p.A.a.sv=[0,0,0,0];Cam.tx=x*.6;Cam.tz=z*.6}
let JAR=null;
function jarMesh(){if(JAR)return JAR;const m=new Mesh();m.tube([{p:[0,0,0],rx:.2},{p:[0,.22,0],rx:.33},{p:[0,.5,0],rx:.3},{p:[0,.66,0],rx:.14},{p:[0,.74,0],rx:.2}],{n:10,c:hex('#b86a3a')});m.tube([{p:[0,.3,0],rx:.345},{p:[0,.38,0],rx:.34}],{n:10,c:hex('#e8d0a0'),cap:false});return JAR=m.bake()}

// ---------------- a climb
function newRun(){const keep=SV.keep;SV.runs++;
 G.run={boons:{},coin:mir('coin')*40+(keep==='erlik'?120:0)+((SV.qb||{}).coin||0),extraHp:0,keep,revives:mir('revive')+(keep==='nine'?1:0),rerolls:mir('reroll')+(keep==='suna'?2:0)+((SV.qb||{}).rr||0),evs:[],heat:SV.heat,kills:0,time:0,reg:0,depth:0,cur:null,flags:{}};
 G.p=mkPlayer();calcMods();G.p.max=G.p.hp=maxHp();G.p.dashes=maxDash();G.p.casts=maxCast();
 const g=pick(GKEYS);enterHall({type:'fight',reward:g,reg:0,depth:0,first:1})}
function resumeRun(){const s=SV.run;G.run=s.run;G.p=mkPlayer();calcMods();G.p.max=maxHp();G.p.hp=min(s.hp,G.p.max);G.p.nara=s.nara||0;G.p.dashes=maxDash();G.p.casts=maxCast();enterHall(G.run.cur)}
function saveRun(){if(!G.run||!G.p||G.p.dead){return}SV.run={run:G.run,hp:G.p.hp,nara:G.p.nara};store()}

function doorChoices(reg,depth){if(depth>=3)return[{d:'crown',type:reg===3?'gate':'boss'}];
 const r=G.run,owned=Object.keys(r.boons).filter(id=>BOON[id].s!=='duo'&&r.boons[id].lv<3).length,pool=[];
 const gods=GKEYS.slice().sort(()=>Math.random()-.5);
 pool.push({d:gods[0],type:'fight',w:5},{d:gods[1],type:'fight',w:4},{d:'bowl',type:'fight',w:1.4},{d:'coin',type:'fight',w:1.2},{d:'night',type:'fight',w:1.7},{d:'nail',type:'fight',w:.9},{d:'key',type:'fight',w:.6},{d:'bead',type:'fight',w:.8},{d:'skull',type:'elite',w:1.3});
 if(owned>=2)pool.push({d:'up',type:'fight',w:1.6});
 if(carveLeft().length&&(r.hams||[]).length<2+(reg>1))pool.push({d:'hammer',type:'fight',w:1.5});
 if(!r.curse&&!r.flags['chaos'+reg]&&(reg>0||depth>0))pool.push({d:'chaos',type:'npc',w:1});
 if(depth===2&&!r.flags['champ'+reg])pool.push({d:'crown',type:'champ',w:2.4});
 if(!r.flags['shop'+reg]&&r.coin>=50)pool.push({d:'shop',type:'shop',w:depth===2?5:1.6});
 if(!r.flags['spring'+reg]&&G.p.hp<G.p.max*.75)pool.push({d:'spring',type:'spring',w:1.6});
 if(!r.flags['talk'+reg])pool.push({d:'talk',type:'npc',w:.9});
 if(!r.flags['ev'+reg])pool.push({d:'dice',type:'npc',w:r.flags['evAny']?2.2:3.6});
 const n=Math.random()<.35?3:2,out=[];while(out.length<n&&pool.length){let t_=pool.reduce((a,o)=>a+o.w,0)*Math.random(),i=0;while((t_-=pool[i].w)>0)i++;const o=pool.splice(i,1)[0];if(out.some(q=>q.type!=='fight'&&(q.type===o.type||q.d===o.d)))continue;out.push({d:o.d,type:o.type})}
 if(!out.some(o=>o.type==='fight'||o.type==='elite'))out[0]={d:gods[0],type:'fight'};return out}

function enterHall(cur){clearWorld();const r=G.run;r.cur=cur;r.reg=cur.reg;r.depth=cur.depth;
 if(!cur.seed)cur.seed=1+flr(Math.random()*1e9);
 const boss=cur.type==='boss'||cur.type==='gate';
 if(cur.type==='shop')r.flags['shop'+cur.reg]=1;else if(cur.type==='spring')r.flags['spring'+cur.reg]=1;else if(cur.type==='champ')r.flags['champ'+cur.reg]=1;else if(cur.type==='npc'){r.flags[(cur.reward==='chaos'?'chaos':cur.reward==='dice'?'ev':'talk')+cur.reg]=1;if(cur.reward==='dice'){r.flags.evAny=1;cur.who='V';if(!cur.ev)cur.ev=pickEvent(cur.reg)}}
 if(!cur.doors)cur.doors=cur.type==='gate'?[]:cur.type==='boss'?[{d:'door',type:'fight',next:1}]:doorChoices(cur.reg,cur.depth);
 if(cur.type==='npc'&&!cur.who)cur.who=cur.reward==='chaos'?'K':Math.random()<.5&&SV.wins>=1?'N':'M';
 G.room=new Room(cur.reg,cur.type==='champ'?'elite':cur.type,cur.seed,cur.doors);G.champ=null;G.trapT=4;G.hurtHall=false;G.mode='room';G.cleared=false;Snd.key=cur.reg;Snd.heat=0;
 const R=G.room;placePlayer(R.hx*.5,R.hz*.5,PI*1.25);
 for(const[x,z,s]of R.jars){const b=new Float32Array(IDB);b[3]=x;b[11]=z;const ob={x,z,r:.34,low:true};R.obs.push(ob);G.jars.push({x,z,ob,item:{m:jarMesh(),bones:b,ol:.0013,y:0}})}
 for(const v of R.vents)v.t=2+Math.random()*3;
 calcMods();mkPet();
 if(M.shieldRoom)addShield(M.shieldRoom);if(M.duo_nest)addShield(30);if(M.regenRoom&&!cur.taken)heal(M.regenRoom,true);
 if(cur.done&&cur.type==='gate'){goDawn();return}
 if(cur.done){G.cleared=true}
 else if(boss){const i=cur.reg;Snd.heat=1;G.busy=true;const bs=mkBoss(i);G.boss={i,list:bs,max:bs.reduce((a,f)=>a+f.max,0)};const B0=BOSSES[i],key=B0.k;const seen=SV.seen[key]||0;SV.seen[key]=seen+1;const set=LORD[key].in,lines=set[seen<set.length?seen:flr(Math.random()*set.length)];
   G.waveT=1;UI.banner(L(B0.n));setTimeout(()=>{if(G.room!==R)return;UI.dialog(lines.map(l=>lordLine(key,l)),()=>{G.busy=false})},seen?500:900)}
 else if(cur.type==='fight'||cur.type==='elite'){Snd.heat=1;planWaves(cur);G.waveT=.6}
 else if(cur.type==='champ'){Snd.heat=1;const q=R.spot(1.2,G.p,5),k=pick(REGFOES[cur.reg].filter(k=>COST[k]>=1.4&&!['hand','flower','brood','mender','bellows'].includes(k)));G.champ=mkFoe(k,q[0],q[1],{elite:1,champ:1,delay:1.4});G.waves=[];UI.banner(L(CHAMPS[cur.reg]));Snd.play('roar')}
 else{G.cleared=true;cur.done=true;
   if(cur.type==='shop'){npc('magpie',-.4,-2.8,PI/4);G.spots.push({x:-.8,z:-.8,r:2.4,icon:'shop',label:t('Wares','Tezgâh'),fn:()=>UI.shop()})}
   if(cur.type==='spring'){G.spots.push({x:-1.2,z:-1.2,r:2.4,icon:'spring',label:t('Drink','İç'),fn:()=>{if(cur.taken)return;cur.taken=1;heal(G.p.max*.45);ringFx(-1.2,-1.2,2.4,[.4,1,.9],.7);G.spots.length=0;saveRun()},used:()=>cur.taken})}
   if(cur.type==='npc'&&cur.who==='K'){G.spots.push({x:0,z:0,r:2.2,icon:'chaos',rune:1,label:t('Listen','Dinle'),fn:()=>{if(cur.taken)return;G.busy=true;bargain(cur,()=>{cur.taken=1;G.busy=false;G.spots.length=0;saveRun()})},used:()=>cur.taken})}
   else if(cur.type==='npc'&&cur.who==='V'){const E=evById(cur.ev);if(!cur.taken){if(E.m)npc(E.m,-1,-1.4,PI/4);G.spots.push({x:-1,z:-1.4,r:2.1,icon:E.m?'talk':'dice',rune:!E.m,label:L(E.n),fn:()=>roadEvent(cur),used:()=>cur.taken})}}
   else if(cur.type==='npc'){const who=cur.who;npc(who==='N'?'nine':'magpie',-1,-1.4,PI/4);G.spots.push({x:-1,z:-1.4,r:2,icon:'talk',label:t('Talk','Konuş'),fn:()=>roadTalk(who,cur),used:()=>cur.taken})}}
 UI.hud();saveRun()}
const lordLine=(key,l)=>{const X=key==='serp'?{X:['Abra','Abra','#5ae0a8'],Y:['Yutpa','Yutpa','#5ac8e0']}:{X:[BOSSES.find(b=>b.k===key).n[0],BOSSES.find(b=>b.k===key).n[1],'#ff5a4a']};return X[l[0]]?{n:[X[l[0]][0],X[l[0]][1]],c:X[l[0]][2],s:[l[1],l[2]],face:FACEOF[l[0]]&&FACEOF[l[0]][key]}:l};

function planWaves(cur){const reg=cur.reg,depth=cur.depth,pool=REGFOES[reg];G.waves=[];
 if(cur.first){G.waves=[['kormos','kormos','kormos'],['kormos','kormos','archer','beetle']];return}
 const n=2+(depth>=2&&reg>0?1:0)+(cursed('horde')?1:0),budget=3.2+depth*.8+reg*1.1+G.run.heat*.5;
 for(let w=0;w<n;w++){const list=[];let b=budget*(w===0?.85:1),guard=0;while(b>.4&&list.length<9&&guard++<40){const k=pick(pool);if(COST[k]>b+.6)continue;if((k==='flower'||k==='hand'||k==='ox'||k==='mirror'||k==='balbal')&&list.filter(q=>q===k).length>=(k==='flower'||k==='hand'?2:1))continue;if(depth===0&&(k==='thrall'||k==='ox'||k==='mirror'||k==='balbal'))continue;list.push(k);b-=COST[k]}G.waves.push(list)}
 if(cur.type==='elite'){const big=pool.filter(k=>COST[k]>=1.6&&k!=='hand');G.waves=[G.waves[0],['*'+pick(big.length?big:pool),pick(pool),pick(pool)]]}}
function spawnWave(list){const p=G.p;for(let i=0;i<list.length;i++){let k=list[i],elite=false;if(k[0]==='*'){k=k.slice(1);elite=true}const q=G.room.spot(FOES[k].r+.3,p,4.2);mkFoe(k,q[0],q[1],{elite,delay:.85+i*.08})}}

function updateRoom(dt){const R=G.room,cur=G.run.cur,p=G.p;G.run.time+=dt;
 if(!G.cleared){
  trapTick(dt);
  for(const v of R.vents){v.t-=dt;if(v.t<=0){v.t=4.5+Math.random()*2;const col=cur.reg===0?[1,.5,.15]:cur.reg===1?[.6,1,.3]:cur.reg===2?[1,.9,.4]:[.5,.6,1];addHaz({shape:'disc',x:v.x,z:v.z,r:1.3,wind:1.15,dmg:9+cur.reg*2,col,keep:true,fire:h=>burst(h.x,.2,h.z,14,col,S.flame,6,.3)})}}
  if(cur.type==='champ'){if(!G.foes.some(f=>f.alive)){G.champ=null;clearedHall()}}
  else if(cur.type==='fight'||cur.type==='elite'){const alive=G.foes.some(f=>f.alive);if(!alive){G.waveT-=dt;if(G.waveT<=0){if(G.waves.length){spawnWave(G.waves.shift());G.waveT=.5}else clearedHall()}}}
  else if(G.boss&&!G.foes.some(f=>f.alive&&f.boss)&&!p.dead){for(const f of G.foes)if(f.alive)killFoe(f,0);G.haz=G.haz.filter(h=>h.side==='heal');G.shots.length=0;clearedHall()}}
 // walking through a door
 if(G.cleared&&!G.busy&&!p.dead)for(const s of R.slots){if(!s.d)continue;const dx=p.x-s.x,dz=p.z-s.z;if(hyp(dx,dz)<1.15){const d=s.d;G.busy=true;Snd.play('door');fadeThen(()=>{G.busy=false;if(d.next)enterHall({type:'fight',reward:pick(GKEYS),reg:cur.reg+1,depth:0});else enterHall({type:d.type,reward:d.d,reg:cur.reg,depth:cur.depth+1})});break}}}

function clearedHall(){const cur=G.run.cur,p=G.p;G.cleared=true;cur.done=true;if(!G.hurtHall)tally('clean');curseStep();
 if(cur.type==='boss'||cur.type==='gate'){const k=BOSSES[cur.reg].k;SV.seen['fell_'+k]=(SV.seen['fell_'+k]||0)+1;tally('lord_'+p.w);if(cur.type==='gate'&&G.run.heat>=3)tally('oath3')}
 if(cur.type==='boss'||cur.type==='gate')qProg('lord',cur.reg);else{qFind(cur.reg);if(!G.hurtHall)qProg('clean')}
 if(cur.type==='champ'){SV.nail+=1;G.run.coin+=50;cur.reward='skull'}Snd.heat=0;Snd.play('gift');for(const f of G.foes)if(f.alive)f.alive=false;
 G.haz=G.haz.filter(h=>h.side==='heal');G.shots=G.shots.filter(s=>s.side==='p');
 if(cur.type==='boss'||cur.type==='gate'){const B0=BOSSES[cur.reg],o=LORD[B0.k].out;SV.night+=6+cur.reg*3;SV.bead+=1;SV.nail+=1;if(cur.reg>=1)SV.key+=1;G.run.coin+=60;
  if(mir('heal'))heal(p.max*.15*mir('heal'));store();G.busy=true;const boss=G.boss;G.boss=null;
  setTimeout(()=>{if(G.run&&G.run.cur===cur)UI.dialog([lordLine(B0.k,pick(o))],()=>{G.busy=false;UI.toast(`${svg('night')} +${6+cur.reg*3} ${svg('bead')} +1 ${svg('nail')} +1${cur.reg>=1?` ${svg('key')} +1`:''}`);
    if(cur.type==='gate'){G.busy=true;cur.done=false;fadeThen(()=>goDawn(),[1,.86,.7])}else{heal(p.max*.2);G.orbs.push({k:'mote',x:0,z:0,t:0});saveRun()}})},1400)}
 else if(!cur.taken&&cur.reward){const q={x:0,z:0};G.room.clampIn(q,.6);G.spots.push({x:q.x,z:q.z,r:1.1,icon:cur.reward==='skull'?'star':cur.reward,label:t('Take','Al'),orb:1,auto:1,fn:()=>takeReward(cur)})}
 saveRun()}

function rollRar(bonus=0){const l=1+pct('luck'),r=Math.random();let v=r<.025*l?3:r<.11*l?2:r<.34*l?1:0;return min(3,v+bonus)}
function giftChoices(god,bonus=0){const r=G.run,have=r.boons,slotOf={};for(const id in have)if(SLOTN[BOON[id].s]&&['atk','spec','cast','dash','nara'].includes(BOON[id].s))slotOf[BOON[id].s]=id;
 const gods=new Set(Object.keys(have).map(id=>BOON[id].g)),mine=Object.keys(have).filter(id=>BOON[id].g===god).length,pool=[];
 for(const b of BOONS){if(have[b.id])continue;
  if(b.s==='duo'){if((b.g===god||b.g2===god)&&gods.has(b.g)&&gods.has(b.g2))pool.push({b,w:1.1+pct('luck')});continue}
  if(b.g!==god)continue;if(b.s==='leg'){if(mine>=3)pool.push({b,w:.5+pct('luck')});continue}
  if(b.s==='p'){pool.push({b,w:1});continue}
  const cur=slotOf[b.s];if(cur&&BOON[cur].g===god)continue;pool.push({b,w:cur?.7:2.6})}
 const out=[];while(out.length<3&&pool.length){let x=pool.reduce((a,o)=>a+o.w,0)*Math.random(),i=0;while((x-=pool[i].w)>0)i++;const b=pool.splice(i,1)[0].b,old=slotOf[b.s];out.push({b,rar:b.s==='duo'||b.s==='leg'?0:rollRar(bonus),old:old||null})}
 return out}
function addBoon(c){const r=G.run;if(c.b.s==='duo')tally('duo');if(c.b.s==='leg')tally('leg');if(c.old)delete r.boons[c.old];r.boons[c.b.id]={lv:1,rar:c.rar};const before=G.p.max;calcMods();if(c.b.k==='maxHp')G.p.hp+=G.p.max-before;if(c.b.k==='dashN')G.p.dashes=maxDash();if(c.b.k==='castN')G.p.casts=maxCast();Snd.play('gift');ringFx(G.p.x,G.p.z,2,GODS[c.b.g].c,.6);qProg('gifts',Object.keys(r.boons).length);check()}
function offerGift(god,done,bonus=0){UI.boons(god,giftChoices(god,bonus),c=>{addBoon(c);done()},()=>giftChoices(god,bonus))}
const upList=()=>Object.keys(G.run.boons).filter(id=>BOON[id].s!=='duo'&&BOON[id].s!=='leg'&&G.run.boons[id].lv<3&&BOON[id].k!=='revive').sort(()=>Math.random()-.5).slice(0,3);

function takeReward(cur){const k=cur.reward,p=G.p,done=()=>{cur.taken=1;G.spots=G.spots.filter(s=>!s.orb);G.busy=false;saveRun();UI.hud()};
 const meta=(f,n,ic)=>{SV[f]+=n;store();UI.toast(`${svg(ic)} +${n}`);Snd.play('coin');done()};
 if(cur.taken)return;G.busy=true;In.atk=false;
 if(GODS[k])offerGift(k,done);
 else if(k==='skull')offerGift(pick(GKEYS),done,1);
 else if(k==='up'){const l=upList();if(l.length)UI.upgrade(l,id=>{G.run.boons[id].lv++;calcMods();Snd.play('gift');done()});else meta('night',3,'night')}
 else if(k==='hammer'){if(carveLeft().length)carveMenu(done);else meta('nail',2,'nail')}
 else if(k==='bowl'){G.run.extraHp+=25;calcMods();heal(25);UI.toast(`${svg('bowl')} +25`);done()}
 else if(k==='coin'){const n=Math.round(80*(1+pct('coinUp')));G.run.coin+=n;UI.toast(`${svg('coin')} +${n}`);Snd.play('coin');done()}
 else if(k==='night')meta('night',3+cur.reg,'night');else if(k==='nail')meta('nail',1+(cur.reg>1),'nail');else if(k==='key')meta('key',1,'key');else if(k==='bead')meta('bead',1,'bead');else done()}

function roadTalk(who,cur){if(cur.taken)return;G.busy=true;const list=TALK[who],i=SV.talk[who]||0,c_=list[i];
 const lines=c_&&c_.w<=SV.wins&&c_.r<=SV.runs?(SV.talk[who]=i+1,c_.l):who==='M'?[['M','A little something, for a familiar face.','Tanıdık yüze ufak bir şey.']]:[['N','Sit. Warm your hands. Then go.','Otur. Elini ısıt. Sonra git.']];
 UI.dialog(lines,()=>{cur.taken=1;G.busy=false;G.spots.length=0;const n=who==='M'?pick(['night','bead','nail']):pick(['night','key','bead']),v=n==='night'?4:1;SV[n]+=v;heal(G.p.max*.15);UI.toast(`${svg(n)} +${v}`);saveRun()})}

// ---------------- home
function npc(model,x,z,yaw,wp){const a=mkActor(model,wp);const o={model,x,z,yaw,base:yaw,A:a,seed:rnd(9)};G.npcs.push(o);if(G.room)G.room.obs.push({x,z,r:.45,low:true});return o}
function goHome(died){const killer=G.killer;clearWorld();G.boss=null;if(died){SV.deaths++;SV.best=max(SV.best,G.run?G.run.reg*5+G.run.depth+1:0)}const wasRun=!!G.run;G.run=null;SV.run=null;G.champ=null;store();
 G.room=new Room(4,'home',5,[{d:'door'}]);G.mode='home';G.cleared=true;G.busy=false;Snd.key=4;Snd.heat=0;
 if(!G.p)G.p=mkPlayer();else G.p=mkPlayer();calcMods();G.p.max=G.p.hp=maxHp();
 placePlayer(.2,1.2,died||wasRun?0:PI*1.25);G.visit={};
 npc('erlik',1.9,-4.6,.2);npc('sekiz',-3.4,-5,.5,'spear');npc('suna',3.1,-4.4,-.3);npc('tepe',-5.2,3.4,2.2,'ladle');
 if(SV.runs>=1)npc('magpie',3.8,3.8,-2.4);if(SV.wins>=2)npc('nine',-5.8,.8,1.6);
 const who={erlik:'E',sekiz:'K',suna:'S',tepe:'T',magpie:'M',nine:'N'};
 for(const n of G.npcs){const k=who[n.model];G.spots.push({x:n.x,z:n.z,r:1.45,get icon(){return qReady(k)||qOpen(k)?'star':'talk'},label:L(WHO[k].n),fn:()=>homeTalk(k,n),npc:k})}
 G.spots.push({x:6.6,z:-2.4,r:1.6,icon:'mirror',label:t('Mirror','Ayna'),fn:()=>UI.mirror()},
  {x:-4.2,z:-1.2,r:1.5,icon:'up',label:t('Anvil','Örs'),fn:()=>UI.anvil()},
  {x:-2.2,z:-6.6,r:1.6,icon:WEAPONS[SV.weapon].icon,label:t('Weapons','Silahlar'),fn:()=>UI.rack()},
  {x:5,z:-5.4,r:1.4,icon:'book',label:t('Ledger','Defter'),fn:()=>UI.ledger()},
  {x:6.2,z:3.4,r:1.6,icon:'room',label:t('Your corner','Köşen'),fn:()=>UI.decor()},
  {x:-1.8,z:4.6,r:1.4,icon:'paw',label:t('Companions','Yoldaşlar'),fn:()=>petMenu()});
 mkPet();const door=G.room.slots[0];G.spots.push({x:door.x,z:door.z+.8,r:1.3,icon:'door',label:t('Climb','Tırman'),door:1,fn:()=>{G.busy=true;Snd.play('door');fadeThen(()=>{G.busy=false;G.p=null;newRun()})}});
 UI.hud();
 if(died){const set=FELL[killer]&&Math.random()<.7?FELL[killer]:FELL.any;G.busy=true;setTimeout(()=>UI.dialog([pick(set)],()=>{G.busy=false}),600)}
 G.killer=null}
function refreshHome(){const x=G.p.x,z=G.p.z,yaw=G.p.yaw;G.run=null;const visit=G.visit;goHome(false);G.visit=visit;placePlayer(x,z,yaw)}
function homeTalk(k,n){G.busy=true;const p=G.p;p.yaw=Math.atan2(n.x-p.x,n.z-p.z);n.yaw=Math.atan2(p.x-n.x,p.z-n.z);const list=TALK[k],i=SV.talk[k]||0,c_=list[i],end=()=>{G.busy=false;n.yaw=n.base};
 if(!G.visit[k]&&c_&&c_.w<=SV.wins&&c_.r<=SV.runs){G.visit[k]=1;SV.talk[k]=i+1;store();UI.dialog(c_.l,end);return}
 if(qTalk(k,'turn',end))return;
 const key={E:'erlik',K:'sekiz',S:'suna',T:'tepe',M:'magpie',N:'nine'}[k];
 if(!SV.keeps[key]&&SV.bead>0){UI.ask(L(WHO[k].n),t('Give a bead?','Bir boncuk verilsin mi?'),[[t('Give','Ver'),()=>{SV.bead--;SV.keeps[key]=1;SV.keep=key;store();Snd.play('gift');UI.dialog([THANKS[k]],()=>{UI.toast(`${svg('heart')} ${L(KEEPS[key].n)}: ${L(KEEPS[key].d)}`);end()})}],[t('Not now','Sonra'),end]]);return}
 if(!G.visit['q'+k]&&qTalk(k,'offer',end)){G.visit['q'+k]=1;return}
 if(!G.visit['q'+k]&&qTalk(k,'remind',end)){G.visit['q'+k]=1;return}
 const idle=IDLE[k];UI.dialog([idle[flr(Math.random()*idle.length)]],end)}
const THANKS={E:['E','...I have things like this. Not from you.','...Bende bunlardan çok. Senden yok. Al şunu da sen.'],K:['K','Sentiment. Fine. Wear this, it saved my arm.','Duygusallık. Peki. Tak şunu, kolumu kurtarmıştı.'],S:['S','Nobody gives the scribe anything. Here, mark your place.','Yazıcıya kimse bir şey vermez. Al, yerini işaretle.'],T:['T','For me? Take my small spoon. The big one stays.','Bana mı? Küçük kaşığım senin. Büyük bende kalır.'],M:['M','A bead! A feather. Now we are nearly friends.','Boncuk! Al bir tüy. Neredeyse dost olduk.'],N:['N','Hold out your wrist. Red keeps you.','Bileğini uzat. Al rengi seni korur.']};
const IDLE={E:[['E','Go, if you are going.','Gideceksen git.'],['E','The door does not open for pacing.','Kapı volta atana açılmaz.'],['E','Mind your feet on the stairs.','Merdivende önüne bak.']],K:[['K','Third strike. Back into it.','Üçüncü vuruş. Sırtını ver.'],['K','Weapons are on the rack. Excuses are not.','Silahlar askıda. Bahaneler değil.'],['K','Keep moving.','Durma.']],S:[['S','The ledger is on the desk if you care to look.','Bakmak istersen defter masada.'],['S','I spell your name correctly. Somebody has to.','Adını doğru yazıyorum. Biri yazmalı.']],T:[['T','Stirring. Do not talk. Burns.','Karıştırıyorum. Konuşma. Tutar.'],['T','Soup later. Fight now.','Çorba sonra. Kavga şimdi.']],M:[['M','Shiny day. For me.','Parlak bir gün. Benim için.'],['M','I saw nothing. For a price I saw more.','Hiçbir şey görmedim. Parasıyla daha çok görürüm.']],N:[['N','The fire is fine. So are you.','Ateş iyi. Sen de iyisin.']]};

// ---------------- daybreak
function goDawn(){const r=G.run;clearWorld();G.room=new Room(5,'dawn',11,[]);G.mode='dawn';G.cleared=true;G.busy=false;Snd.key=5;Snd.heat=0;G.run=r;calcMods();G.p.dead=0;placePlayer(4.6,4.2,PI*1.25);
 const i=SV.wins;if(i>=2)npc(i>=6&&i!==8?'mirror':'nine',-1,-.9,PI/4);if(i===9){npc('erlik',-.2,1.8,2.2);npc('tepe',2.2,-.8,-.5,'ladle')}
 G.spots.push({x:.4,z:.2,r:2.3,auto:1,icon:'spring',label:t('Sit','Otur'),fn:()=>{G.spots.length=0;G.busy=true;const lines=i<DAWN.length?DAWN[i]:pick(DAWNAFTER);UI.dialog(lines,()=>{fadeThen(()=>{const run=G.run;SV.wins++;qProg('dawn');SV.night+=12;SV.bead+=2;SV.key+=1;SV.run=null;store();G.run=run;UI.summary(run,()=>{G.run=run;goHome(false)})},[.02,0,.05])},true)}});mkPet();UI.hud()}
function updateDawn(){if(Math.random()<.18)part({x:G.p.x+rnd(-9,9),y:7,z:G.p.z+rnd(-9,9),vy:-rnd(.5,1.1),vx:rnd(-.3,.3),life:7,s:rnd(.04,.09),spr:S.glow,col:[1,.95,.9]})}

function homeDecor(R,P,C){const d=SV.decor,z0=-R.hz,x0=-R.hx,H_=hex;
 if(d.banner)for(const x of[-7.4,-4.6,2.2,7.2]){P.box([x,3.0,z0+.36],.8,1.8,.06,{c:H_('#d8203c')});P.plate([[-.4,0],[.4,0],[0,-.45]],.06,{p:[x,2.1,z0+.36],c:H_('#d8203c')});star(P,[x,3.2,z0+.42],.24,{c:K.gold})}
 if(d.lamp)for(const[x,z]of[[-3.2,2.6],[3.6,2.6],[0,-5.8]]){P.tube([{p:[x,3.9,z],rx:.012},{p:[x,3.1,z],rx:.012}],{n:4,c:K.diron});P.ball([x,2.9,z],.2,.24,.2,{c:H_('#ffcf6a'),m:255});P.ball([x,3.16,z],.24,.06,.24,{c:K.dgold,m:60})}
 if(d.kilim){const c=['#c82840','#f0d8a0','#1c8a7a','#c82840'];for(let i=0;i<4;i++)P.box([0,.012+i*.004,1],4.6-i*.8,.01,3.2-i*.62,{c:H_(c[i])});for(let i=-5;i<=5;i++)P.box([i*.4,.03,2.5],.16,.01,.16,{rot:[0,PI/4,0],c:H_('#f0d8a0')})}
 if(d.cat){const x=1.2,z=3.6;P.ball([x,.22,z],.2,.2,.3,{c:H_('#1c1226')});P.ball([x,.46,z+.22],.14,.13,.13,{c:H_('#1c1226')});for(const g of[-1,1]){P.tube([{p:[x+g*.08,.55,z+.22],rx:.05},{p:[x+g*.1,.68,z+.22],rx:.003}],{n:4,c:H_('#1c1226')});P.ball([x+g*.05,.47,z+.345],.022,.026,.012,{c:H_('#d8ff50'),m:255})}P.tube([{p:[x,.12,z-.28],rx:.05},{p:[x+.3,.1,z-.4],rx:.045},{p:[x+.46,.3,z-.2],rx:.02}],{n:6,c:H_('#1c1226')})}
 if(d.kopuz){const x=-6.6,y=2.3,z=z0+.45;P.ball([x,y,z],.34,.46,.12,{c:H_('#8a4a20'),n:12});P.ball([x,y,z+.1],.24,.32,.04,{c:H_('#f0dcb0')});P.box([x,y+.82,z],.09,.9,.07,{c:H_('#5a3020')});P.box([x,y+1.3,z],.2,.16,.09,{c:H_('#5a3020')});for(const g of[-1,1])P.box([x+g*.03,y+.4,z+.14],.008,1.5,.008,{c:K.white,m:255})}
 if(d.tree){const x=8,z=1;P.tube([{p:[x,0,z],rx:.36},{p:[x,.42,z],rx:.44}],{n:10,c:H_('#8a4a20')});P.tube([{p:[x,.4,z],rx:.09},{p:[x+.08,1.1,z],rx:.06},{p:[x-.05,1.8,z],rx:.03}],{n:6,c:K.grey});for(let i=0;i<18;i++){const a=i*2.4,h=1.1+i*.055;P.ball([x+cos(a)*.34*(1.6-h*.6),h,z+sin(a)*.34*(1.6-h*.6)],.13,.07,.13,{n:6,r:4,c:H_(i&1?'#cfe8f0':'#9ad0c8')})}R.obst(x,z,.45)}
 if(d.bed){const x=7.6,z=4.4;P.box([x,.25,z],1.3,.4,2.3,{c:H_('#5a3020')});P.box([x,.52,z],1.2,.18,2.2,{c:K.white});P.box([x,.62,z+.34],1.24,.12,1.5,{c:H_('#c82840')});P.box([x,.68,z-.8],.8,.16,.45,{c:K.bone});for(let i=0;i<3;i++)P.box([x,.69,z+i*.5-.1],1.25,.02,.12,{c:K.gold});R.obst(x,z-.6,.75);R.obst(x,z+.6,.75)}
 if(d.sun){const x=6.2,y=3.1,z=z0+.4;P.ball([x,y,z],.42,.42,.08,{c:K.gold,m:60,n:20});for(let i=0;i<12;i++){const a=i/12*TAU;P.tube([{p:[x+cos(a)*.44,y+sin(a)*.44,z],rx:.06},{p:[x+cos(a)*(i&1?.68:.84),y+sin(a)*(i&1?.68:.84),z],rx:.003}],{n:5,c:K.gold,m:60})}P.ball([x,y,z+.07],.22,.22,.04,{c:H_('#fff0a0'),m:255});R.lights.push({x,y,z:z+1,r:4,c:[.8,.6,.2],f:3})}}
