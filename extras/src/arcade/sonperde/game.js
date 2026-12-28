/* Son Perde: the order of a night. Where you go, what you find there, what is kept when you fall. */
const KEY='pulse.sonperde';
const VER=2,freshSave=()=>({v:VER,thread:0,stitch:{},pattern:{},joints:{},words:{},scrap:{},talk:{},boss:{},meet:{},falls:0,wins:0,done:0,wick:0,best:0,runs:0,kills:0,time:0,seenIntro:0,daily:{},run:null,mid:null,far:0});
const Store={get(k){try{return localStorage.getItem(k)}catch(e){return null}},set(k,v){try{localStorage.setItem(k,v);return true}catch(e){return false}}};
/* a save that cannot be read is never written over: it is laid aside under its own name, and the first page says so */
let ASIDE=0,FULL=0;
function loadSave(){const raw=Store.get(KEY);let s=null;if(raw){try{s=JSON.parse(raw)}catch(e){}if(!s||typeof s!=='object'||!(s.v>=1)||s.v>VER){let i=1;while(Store.get(KEY+'.aside'+i)&&Store.get(KEY+'.aside'+i)!==raw)i++;Store.set(KEY+'.aside'+i,raw);ASIDE=1;s=null}}
 /* 1 to 2: the middle of a place is kept too */
 if(s&&s.v<2){s.mid=null;s.v=2}S=Object.assign(freshSave(),s||{});for(const k in freshSave())if(S[k]===undefined)S[k]=freshSave()[k];return S}
const keep=()=>{if(!S)return;if(!Store.set(KEY,JSON.stringify(S))&&!FULL){FULL=1;typeof UI!=='undefined'&&UI.note('full')}};
const words=()=>Object.keys(S.words).length;
const facts=()=>({falls:S.falls,wins:S.wins,boss:S.boss,words:words(),done:S.done});
const GAME={mode:'title',near:null,paused:false,lite:0,
 /* a new night */
 night(o={}){const seed=o.daily?hashStr('perde'+o.daily):(Math.random()*4e9)>>>0;S.runs++;RUN={seed,step:0,hp:100,coin:(S.stitch.kese||0)*120+(S.purse||0),ilmek:0,dye:{al:0,civit:0,zer:0},w:[],s:[],nak:[],flask:2+(S.stitch.sise||0),fmax:2+(S.stitch.sise||0),kills:0,time:0,hits:0,pat:[],wick:o.daily?1:S.wick,daily:o.daily||0,got:{},path:[],offer:null,stub:0};S.purse=0;const k=S.stitch.el||0,mk=(id)=>makeItem(id,Math.min(3,k),1);const R=o.daily?Dice(seed+5):Math.random;const pool=[...START_POOL,...Object.keys(PATTERN).filter(q=>S.pattern[q]===1)];const pk=f=>{const l=pool.filter(f);return l[Math.floor(R()*l.length)]};
  if(k||o.daily){RUN.w=[mk(pk(q=>WEAPON[q]&&!WEAPON[q].far&&!WEAPON[q].guard)),mk(pk(q=>WEAPON[q]&&(WEAPON[q].far||WEAPON[q].guard)))];RUN.s=[mk(pk(q=>SKILL[q])),k>1?mk(pk(q=>SKILL[q]&&q!==RUN.s0)):null]}else{RUN.w=[mk('tahta'),mk('sapan')];RUN.s=[mk('fici'),null]}
  if(RUN.s[1]&&RUN.s[1].id===RUN.s[0].id)RUN.s[1]=null;RUN.hp=maxHpNow();GAME.kulis()},
 resume(){const m=S.mid;RUN=S.run;if(m&&m.boss){if(m.won&&m.boss!=='perdeci'){const jt={davul:'topuk',kantar:'incelme',evran:'fitil'}[m.boss];if(jt)S.joints[jt]=1;RUN.step++;return GAME.kulis()}RUN=S.run=m.run;return GAME.arena(m.boss)}if(m&&m.place&&m.step===RUN.step&&GAME.back(m))return;GAME.kulis(true)},
 /* everything that would hurt to lose, written down: called every few seconds, at each new room, and when the page is put away */
 snap(){if(GAME.mode==='title'||!S||!S.run||!L||!V.h)return;if(GAME.mode==='boss'){if(S.mid&&V.boss&&V.boss.dead)S.mid.won=1;keep();return}if(GAME.mode!=='place'||V.end){if(GAME.mode==='kulis')keep();return}const h=V.h;if(h.st==='dead')return;const g0=L.g0,ch=[];for(let i=0;i<g0.length;i++)if(L.g[i]!==g0[i])ch.push(i,L.g[i]);const s=h.safe||[h.x,h.y];
  S.mid={place:RUN.place,step:RUN.step,sum:L.sum,at:[Math.round(s[0]),Math.round(s[1])],lamp:Math.round(h.lamp),curse:h.curse,ch,seen:[...(L.seen||[])],objs:L.objs.map(o=>{const q={...o};delete q.lgt;delete q.neu;if(q.k==='can'&&q.rung&&!q.done)q.rung=0;return q}),foes:V.foes.filter(f=>!f.dead&&!f.called).map(f=>[f.kind,Math.round(f.hx??f.x),Math.round((f.hy??f.y)+(f.fly?70:0)),Math.round(f.hp),f.elite?1:0]),drops:V.drops.map(d=>({...d}))};keep()},
 back(m){try{GAME.place(m.place,m)}catch(e){console.error(e);return false}return!!L&&L.sum===m.sum&&GAME.mode==='place'},
 /* behind the curtain: before every step of the road */
 kulis(again){GAME.mode='kulis';S.mid=null;clearStage();GAME.saved=null;const st=ROAD[RUN.step],home=RUN.step===0;S.thread+=RUN.ilmek;const got=RUN.ilmek;RUN.ilmek=0;for(const p of RUN.pat){if(S.pattern[p]==null)S.pattern[p]=0}const pats=RUN.pat;RUN.pat=[];
  if(!again){RUN.flask=RUN.fmax=2+(S.stitch.sise||0);RUN.hp=Math.min(maxHpNow(),RUN.hp+maxHpNow()*.4);RUN.stub=0;RUN.offer=(!st.b&&RUN.step>0||home&&S.stitch.nakis)&&RUN.nak.length<3?Dice(RUN.seed+RUN.step*31+7).mix(Object.keys(NAKIS).filter(n=>!RUN.nak.includes(n))).slice(0,4):null}
  L=Build.flatStage('kulis',48,12,{kind:'kulis',bare:1,objs:[{k:'npc',who:'sufle',x:8},{k:'npc',who:'gulsum',x:15.5},{k:'npc',who:'katip',x:24},{k:'npc',who:'koruk',x:32},...(home?[{k:'shop',x:11.5,free:1,it:{id:'sini',r:Math.min(3,S.stitch.el||0),l:1,fx:[]}}]:[]),...(st.p||[st.b]).map((p,i,a)=>({k:'door',to:p,boss:!!st.b,x:a.length>1?39+i*5.4:41.5}))]});
  if(home&&RUN.daily)L.objs=L.objs.filter(o=>o.k!=='shop');const f=L.floor,pr=(n,x,y=f,e={})=>L.props.push({n,x:(8+x)*T,y,fl:1,...e});pr('sandik',4);pr('manken',13);pr('tezgah',18);pr('kitaplik',26.5);pr('ocak',35);for(const x of[2,10,21,29,38,46])pr('torba',x,8*T+T,{hang:1,s:x});for(const x of[6,16,25,33,42])pr('lamba',x,9*T,{hang:1,s:x*2});pr('afis',10,f-120,{wall:1});pr('makaralar',20.5,f-120,{wall:1});pr('afis',30,f-124,{wall:1});
  newHero(L.start[0],L.start[1]);S.run=RUN;S.time+=0;keep();UI.enter('kulis',home);if(got)UI.note('thread',got);for(const p of pats)UI.note('pattern',p);A.music('kulis')},
 go(to,boss){RUN.path.push(to);if(boss)GAME.arena(to);else GAME.place(to)},
 place(id,m){GAME.mode='place';clearStage();RUN.place=id;L=Build.make(id,(RUN.seed+RUN.step*7717+hashStr(id))>>>0,{jar:!!S.stitch.kup,crowd:1+.12*(RUN.wick||0)});L.g0=L.g.slice();{let s=7;for(let i=0;i<L.g.length;i++)s=Math.imul(s^L.g[i],16777619)+i|0;L.sum=s}if(m&&m.sum!==L.sum)return;newHero(...(m?m.at:L.start));
  if(m){for(let i=0;i<m.ch.length;i+=2)L.g[m.ch[i]]=m.ch[i+1];L.objs=m.objs;V.h.lamp=m.lamp;V.h.curse=m.curse||0;V.drops=m.drops;for(const q of m.foes){const f=newFoe(q[0],q[1],q[2],{elite:q[4]});f.hp=Math.min(f.max,q[3])}UI.enter(id);for(const i of m.seen)L.seen.add(i);A.music(id);return}
  for(const q of L.foes)newFoe(q.f,q.x,q.y,{elite:q.elite});
  for(const o of L.objs){if(o.k==='shop'){const far=o.i===2;o.it=rollItem({kind:o.i===0?'w':o.i===1?'s':null,rank:o.i===2?1:0});if(o.i===1&&Math.random()<.35)o.food=1;o.price=Math.round((o.food?38:52+o.it.r*46)*(1+.42*lvlNow()))}if(o.k==='word'){o.place=id;o.new=!S.words[id]&&!!SCENE[id]}if(o.k==='kafes'||o.k==='kapakk')gate(o,true)}
  UI.enter(id);A.music(id);GAME.snap()},
 arena(id){GAME.mode='boss';clearStage();RUN.place=id;S.mid={boss:id,run:JSON.parse(JSON.stringify(RUN))};keep();const w=id==='evran'?40:id==='kantar'?38:36;const pl=id==='davul'?[[4,8,7],[23,8,7]]:id==='kantar'?[[3,8,5],[28,8,5]]:id==='evran'?[[5,8,6],[17,6,6],[29,8,6]]:[[4,8,6],[15,7,6],[26,8,6]];L=Build.flatStage(BOSS[id].set,w,13,{seed:id.length*7+3,pl,sky:id==='davul'||id==='evran'});L.boss=id;newHero(L.start[0]+20,L.start[1]);const f=newBoss(id,(8+w-9)*T,L.floor);f.st='show';f.t=-99;UI.enter(id);A.music('boss');
  const n=S.meet[id]=(S.meet[id]||0)+1,l=BOSS_SAY[id].in;UI.talk(l[Math.min(n,l.length)-1+(n>l.length?0:0)],()=>{f.t=0;A.play('gong')})},
 bossSay(f,i){const l=BOSS_SAY[f.boss].p[i-1];if(l)UI.shout(l)},
 bossDown(f){if(S.mid)S.mid.won=1;const id=f.boss,first=!S.boss[id];S.boss[id]=(S.boss[id]||0)+1;V.slow=1.2;for(let i=0;i<(first?14:9)+RUN.step*2+4*(RUN.wick||0);i++)drop('ilmek',f.x+rnd(-20,20),f.y-60,1);coins(f.x,f.y-60,60+45*RUN.step);if(Math.random()<.75)patternDrop(f.x,f.y-50);
  const jt={davul:'topuk',kantar:'incelme',evran:'fitil'}[id];setTimeout0(()=>{UI.talk([BOSS_SAY[id].out],()=>{if(jt&&!S.joints[jt]){S.joints[jt]=1;keep();UI.joint(jt)}if(id==='perdeci')return GAME.lamp();itemDrop(f.x,L.floor-60,rollItem({rank:2,l:1}));L.objs.push({k:'exit',x:L.x1-90,y:L.floor})})},1.3);keep()},
 /* the lamp */
 lamp(){V.end='win';S.wins++;const tm=Math.round(RUN.time);if(!S.best||tm<S.best)S.best=tm;if(RUN.daily)S.daily[RUN.daily]=Math.min(S.daily[RUN.daily]||1e9,tm);const all=words()>=7;if(S.wick<4&&(RUN.wick||0)>=S.wick&&S.done)S.wickMax=Math.min(4,(RUN.wick||0)+1);const fin=RUN;S.kills+=RUN.kills;S.time+=RUN.time;S.thread+=RUN.ilmek;for(const p of RUN.pat)if(S.pattern[p]==null)S.pattern[p]=0;S.run=null;S.mid=null;
  if(all&&!S.done){UI.talk(END_B,()=>UI.sentence(()=>UI.talk(END_B2,()=>{S.done=1;S.wickMax=1;keep();UI.credits(fin)})))}else if(!all)UI.talk(END_A,()=>{keep();UI.finish(fin,true)});else{keep();UI.finish(fin,true)}},
 fallen(src){S.falls++;S.far=Math.max(S.far,RUN.step);S.kills+=RUN.kills;S.time+=RUN.time;S.purse=Math.min(400,Math.round(RUN.coin*.12*(S.stitch.kese||0)));S.run=null;S.mid=null;keep();const by=src&&src.kind?src.kind:null;setTimeout0(()=>UI.finish(RUN,false,by),1.9)},
 note(k,id){UI.note(k,id)},
 /* what is at hand */
 look(){const h=V.h;let b=null,bd=46;if(h.st!=='dead'&&!V.end)for(const o of L.objs){if(o.used||o.k==='kafes'||o.k==='kapakk'||o.loose)continue;if(o.k==='fitil'&&o.lit||o.k==='can'&&o.rung)continue;const d=Math.abs(o.x-h.x)+Math.abs(o.y-h.y)*.8;if(d<bd){bd=d;b=o}}
  for(const o of L.objs)if(o.k==='delik'&&!o.on&&Math.abs(o.x-h.x)<60&&Math.abs(o.y-h.y)<60){o.on=1;ringFx(o.x,o.y-28,'#ffd766',30);A.play('chime')}GAME.near=b},
 use(){const o=GAME.near,h=V.h;if(!o||h.st==='hurt'||h.st==='dead')return;switch(o.k){
  case'chest':o.used=1;o.open=1;A.play('chest');V.quake(3);coins(o.x,o.y-16,Math.round((18+14*RUN.step)*(1+o.rank*.5)));if(o.curse){h.curse=8;A.play('curse');UI.note('curse',8)}itemDrop(o.x,o.y-26,rollItem({rank:o.rank||0,l:o.curse?1:0}));if(o.rank===2&&!o.curse){for(let i=0;i<5;i++)drop('ilmek',o.x,o.y-20,1);patternDrop(o.x,o.y-20)}break;
  case'item':UI.item(o.it,null,done=>{if(done)L.objs=L.objs.filter(q=>q!==o)});break;
  case'shop':if(o.free){UI.item(o.it,null,done=>{if(done)o.used=1});break}if(o.food){if(RUN.coin<o.price){A.play('no');UI.note('poor',o.price);break}RUN.coin-=o.price;heal(maxHpNow()*.5);o.used=1;A.play('eat');break}UI.item(o.it,o.price,done=>{if(done){o.used=1}});break;
  case'kup':UI.dyes(c=>{o.used=1;RUN.dye[c]++;const m=maxHpNow();heal(m*.16);ringFx(h.x,h.y-24,COLHEX[c],60);A.play('dye');V.flash=.2});break;
  case'word':o.used=1;{const p=o.place,first=!S.words[p]&&!!SCENE[p];if(first){S.words[p]=1;keep();A.play('word');UI.scene(p,true)}else{const i=(S.scrap[p]||0);S.scrap[p]=Math.min(2,i+1);keep();for(let q=0;q<4;q++)drop('ilmek',o.x,o.y-20,1);UI.scene(p,false,i)}}break;
  case'fitil':if(!S.joints.fitil){A.play('no');UI.note('locked','fitil');break}o.lit=1;A.play('lamp');V.flash=.3;{const g=L.objs[o.for];if(g){gate(g,false);g.open=1;A.play('gate')}}break;
  case'can':o.rung=1;A.play('gong');V.quake(6);GAME.trial(o,2);break;
  case'delik':{const l=L.objs.filter(q=>q.k==='delik'&&q.on&&q!==o);if(!l.length){A.play('no');break}UI.travel(o,l,q=>{h.x=q.x;h.y=q.y;h.vx=h.vy=0;V.flash=.3;A.play('turn')});break}
  case'exit':if(V.end)break;A.play('door');UI.curtain(()=>{RUN.step++;GAME.kulis()});break;
  case'door':A.play('door');UI.curtain(()=>GAME.go(o.to,o.boss));break;
  case'npc':UI.npc(o.who);break}},
 /* the bell: they come, twice */
 trial(o,n){const rm=L.rooms.find(r=>r.kind==='can');let left=0;const fs=PLACE[RUN.place].f;for(let i=0;i<3+(RUN.step>3?1:0);i++){const x=clamp(o.x+(i%2?1:-1)*(110+i*36),(rm.X+2)*T,(rm.X+rm.w-2)*T);const f=newFoe(pick(fs.filter(q=>!FOE[q].still&&!FOE[q].ambush)),x,o.y-2,{called:1});f.awake=1;puff(f);left++;f.onfell=()=>{if(--left<=0){if(n>1)setTimeout0(()=>GAME.trial(o,n-1),.8);else{A.play('up');o.done=1;L.objs.push({k:'chest',x:o.x+48,y:o.y,rank:2})}}}}},
 /* talk that has not been said yet */
 say(who){const k=S.talk[who]=S.talk[who]||[],l=TALK[who],f=facts();for(let i=0;i<l.length;i++)if(!k.includes(i)&&(!l[i].c||l[i].c(f))){return{i,lines:l[i].l}}return null},
 said(who,i){S.talk[who].push(i);keep()}};
const maxHpNow=()=>maxHp();
function gate(o,shut){const x=Math.floor(o.x/T),y=Math.floor(o.y/T);for(const q of[x-1,x])for(let k=1;k<4;k++)L.set(q,y-k,shut?(o.k==='kafes'?GATE:GATE+1):0)}
/* the price of the smith */
const forgeCost=it=>Math.round((40+it.l*18)*(1+it.r*.4)),turnCost=it=>Math.round(24+it.l*12);
