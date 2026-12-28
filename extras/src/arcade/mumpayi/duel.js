'use strict';
/* The game at the table, with nothing drawn: a plain object that can be saved, and moves on it that leave a list of what happened (D.ev). */
/** How far the scale has to go, on an ordinary night. */
const WIN=10;
const MODES=['wax','volt','ink'];
const has=(c,k)=>c&&c.s.includes(k);
const ch=(D,k)=>D.c?D.c.includes(k):false;
const FREE=['cira','bit','harf'];
/** How tall the candle stands. */
const WICK=11;
function newDuel({mode,deck,plan,seed,items=[],boss=null,scale=0,start=[],charms=[],air='',heat=0,vials=[],mods=[]}){charms=charms.concat(mods.map(k=>'~'+k));
  const D={mode,s:seed|0,u:1,turn:0,scale,goal:(air==='kisa'||mods.includes('kisakol')?7:air==='uzun'?14:WIN)-(charms.includes('kursun')?2:0),v:vials.slice(),me:[null,null,null,null],foe:[null,null,null,null],q:[null,null,null,null],hand:[],deck:[],side:12,ash:0,res:0,max:0,wax:0,items:items.slice(),c:charms.slice(),air,boss,phase:0,plan:copy(plan),pt:0,late:[],dark:-1,lock:-1,aim:-1,wet:-1,press:{l:1,d:1},melted:[],best:null,tired:0,drew:true,over:0,coins:0,ev:[],
    lit:1,wick:mods.includes('cabuk')?6:Math.max(4,WICK-(heat>1?2:0)+(charms.includes('makara')?4:0)-(charms.includes('kara')?5:0)),moved:false,shaved:false,laid:0,first:true,bead:charms.includes('boncuk'),mail:[],tally:{},n:{melt:0,shave:0,fell:0,lost:0,laid:0}};
  D.tall=D.wick;D.tough=heat>7?1:0;if(charms.includes('cingirak'))D.scale++;if(charms.includes('lanet'))D.scale-=2;if(charms.includes('carik'))D.scale--;if(mods.includes('muskali'))D.scale-=2;if(charms.includes('kara')){if(mode==='wax')D.wax++;}if(charms.includes('kekik'))D.plan.unshift([]);
  const r=rngOf(D);D.lit=1+r.i(2);D.deck=r.mix(deck.map((e,i)=>Object.assign(copy(e),{i})));
  // the first hand always holds something that can be put down soon
  const cheap=e=>{const c=price(e,mode);return(c.w===undefined?(c.a||c.n||0)<=(c.a?0:2):c.w<=1)};let i=D.deck.findIndex(cheap);if(i>2){const[x]=D.deck.splice(i,1);D.deck.splice(r.i(3),0,x)}keep(D,r);
  // the deck is drawn from its end
  D.deck.reverse();
  if(mode==='volt'){D.max=D.res=1}if(mode==='ink')D.res=3;
  for(let k=0;k<3+(charms.includes('corek')?1:0);k++)take(D);takeSide(D);if(mode!=='wax')take(D);for(const[who,l,id]of start)D[who][l]=mk(D,{id});if(charms.includes('saman'))for(const l of[0,3])if(!D.me[l])D.me[l]=mk(D,{id:'cit'});queue(D);D.turn=1;return D}
const rngOf=D=>Rng(D.s),keep=(D,r)=>{D.s=r.s};
const chance=(D,f)=>{const r=rngOf(D),v=f(r);keep(D,r);return v};
function mk(D,e){const f=facts(e);if(ch(D,'~dev')&&e.id!=='cit'){f.p++;f.h++}return{u:D.u++,e,p:f.p,h:f.h,m:f.h,s:f.s,sh:f.s.includes('kabuk')?1:0,tl:f.s.includes('kuyruk')?1:0,age:0}}
const snap=c=>({u:c.u,p:c.p,h:c.h,m:c.m,s:c.s.slice(),e:c.e,sh:c.sh});
const say=(D,k,o={})=>{if(D.ev)D.ev.push(Object.assign({k},o))};
const other=w=>w==='me'?'foe':'me';
const sides=(D,i)=>D.mode==='volt'?[(i+3)%4,(i+1)%4]:[i-1,i+1].filter(x=>x>=0&&x<4);
const rival=(D,id)=>D.boss&&D.boss.id===id;
/** The hosts' tricks may be held off by an old decree. */
const ruled=(D,id)=>rival(D,id)&&!(ch(D,'ferman')&&D.turn<3)&&!(D.hush>=D.turn);
const dives=(D,c)=>has(c,'dalis')&&D.air!=='kuraklik';
/** Whether the candle shows this lane, for this side. */
const litAt=(D,who,i)=>D.wick>0&&(D.lit===i||who==='me'&&(D.sun||ch(D,'mumluk')&&D.lit+1===i)||D[who].some(c=>has(c,'gunes')&&has(c,'isik')));
/** What a card strikes with where it stands. */
function power(D,who,i){const c=D[who][i];if(!c)return 0;let p=c.p;const o=D[other(who)][i],row=D[who];if(has(c,'ayna'))p+=o?o.p:0;
  for(let j=0;j<4;j++)if(j!==i&&has(row[j],'lider')&&(sides(D,i).includes(j)||has(row[j],'yas')))p++;
  if(p>0){const l=litAt(D,who,i),night=has(c,'gece');
    if(l&&!night)p+=who==='me'?(has(c,'gunes')?2:1)+(ch(D,'kulah')?1:0)+(ch(D,'~ruzgarli')?1:0):(has(c,'gunes')?2:0)+(ruled(D,'falci')||ruled(D,'samdanci')?1:0);
    if(night&&!l)p+=D.air==='dolunay'?2:1;
    if(D.wick<=0&&who==='foe')p++;
    if(D.air==='firtina'&&has(c,'kanat'))p--;
    if(who==='me'){if(ch(D,'dis')&&D.me.every(x=>x))p++;if(ch(D,'boynuz')&&c.h>=4)p++;if(ch(D,'tirnak')&&has(c,'kanat'))p++}
    if(o&&has(c,'avci')&&o.h<o.m)p+=2}
  if(o){if(has(o,'koku'))p--;if(has(o,'gurultu'))p++}return Math.max(0,p)}
function gain(D,who,n){if(who!=='me')return;if(D.mode==='wax')D.ash=Math.min(30,D.ash+n);else D.res=Math.min(9,D.res+n);say(D,'res')}
const toHand=(D,e)=>{if(D.hand.length>=10)return;const c=mk(D,e);if(e.id==='akguve')c.free=1;if(has(c,'kanat')&&ch(D,'toz')){c.h++;c.m++}D.hand.push(c);say(D,'draw',{c:snap(c)});return c};
function take(D){if(!D.deck.length)return null;return toHand(D,D.deck.pop())}
const sideCard=D=>{const e={id:SIDE[D.mode]};if(ch(D,'hirka'))e.h=1;if(ch(D,'kozlu'))e.p=1;return e};
function takeSide(D){if(D.side<=0)return null;D.side--;return toHand(D,sideCard(D))}
/** The draw at the start of a turn. */
function draw(D,side){if(D.drew)return false;if(side?D.side<=0:!D.deck.length)return false;D.drew=true;side?takeSide(D):take(D);return true}
const mustDraw=D=>!D.drew&&(D.deck.length>0||D.side>0);
const waxOf=c=>has(c,'agir')?(has(c,'dokuz')?4:3):1;
const meltable=c=>c&&!['cit','kaya','cam','kuyrukk'].includes(c.e.id);
const costOf=(D,c)=>c.free||D.first&&ch(D,'carik')?{n:0,w:0,a:0}:price(c.e,D.mode);
/** Slides the candle to another lane, once a turn. */
function shine(D,l){if(D.moved||D.over||D.wick<=0||l===D.lit||l<0||l>3)return false;D.moved=true;D.lit=l;say(D,'lit',{l});return true}
const shaveCost=D=>ch(D,'fitil')?2:3;
const canShave=D=>!D.shaved&&!D.over&&D.wick>shaveCost(D);
/** Cuts a share off the candle: one wax, or one power, or one ink. */
function shave(D){if(!canShave(D))return false;D.shaved=true;D.wick-=shaveCost(D);D.n.shave++;if(D.mode==='wax')D.wax++;else D.res=Math.min(9,D.res+1);say(D,'shave');say(D,'res');return true}
/** Can this card be put down at all right now (somewhere)? */
function canPlay(D,c){if(c.black)return false;const k=costOf(D,c),open=D.me.some((x,i)=>!x&&i!==D.lock);if(D.mode==='wax'){if(k.a)return D.ash>=k.a&&open;let w=D.wax,room=open;D.me.forEach((x,i)=>{if(meltable(x)){w+=waxOf(x);if(!has(x,'dokuz')&&i!==D.lock)room=true}});return w>=(k.w||0)&&(k.w?room:open)}
  if(D.res<(k.n||0))return false;return D.mode==='volt'?D.me.some((x,i)=>i!==D.lock):open}
function play(D,u,lane,melts=[]){const h=D.hand.findIndex(c=>c.u===u);if(h<0||D.over||lane===D.lock)return false;const c=D.hand[h],k=costOf(D,c);if(c.black)return false;let gifts=0;
  if(D.mode==='wax'){if(k.a){if(D.ash<k.a||D.me[lane])return false;D.ash-=k.a;say(D,'res')}
    else{const need=k.w||0;let w=0;for(const i of melts){if(!meltable(D.me[i]))return false;w+=waxOf(D.me[i])}const own=Math.min(D.wax,Math.max(0,need-w));if(w+own<need)return false;if(D.me[lane]&&!(melts.includes(lane)&&!has(D.me[lane],'dokuz')))return false;D.wax-=own;if(need)for(const i of melts){if(has(D.me[i],'bagis'))gifts++;melt(D,i)}if(own)say(D,'res');if(D.me[lane])return false}}
  else{if(D.res<(k.n||0))return false;const old=D.me[lane];if(old&&D.mode!=='volt')return false;D.res-=k.n||0;if(old){D.res=Math.min(9,D.res+Math.floor((costOf(D,old).n||0)/2));if(has(old,'bagis'))gifts++;say(D,'over',{u:old.u});D.me[lane]=null}say(D,'res')}
  D.hand.splice(D.hand.indexOf(c),1);if(!D.best||worth(facts(c.e))>worth(facts(D.best)))D.best=c.e;
  if(gifts){c.p+=gifts;c.h+=gifts;c.m+=gifts}
  if(ch(D,'kilim')&&(lane===0||lane===3)){c.h++;c.m++}
  const first=D.first;if(first){D.first=false;if(ch(D,'nal')&&!has(c,'kabuk')){c.s.push('kabuk');c.sh=1}}
  D.laid++;D.n.laid++;if(ch(D,'zincir')&&c.e.id!=='cit'){c.p++;if(c.h>1){c.h--;c.m--}}if(ch(D,'ceviz')&&D.turn===1){c.h+=2;c.m+=2}if(ch(D,'cekic')&&D.n.laid%5===0){c.p+=2;c.h+=2;c.m+=2}
  land(D,'me',lane,c);if(ch(D,'yelpaze')&&D.laid===3){weigh(D,'me',1);verdict(D)}
  if(first&&ch(D,'kirik')&&!FREE.includes(c.e.id)){const e=copy(c.e);delete e.i;e.pale=1;e.h=(e.h||0)-1;toHand(D,e)}
  if(ruled(D,'kolcu')&&D.laid>2){say(D,'rule');weigh(D,'foe',1);verdict(D)}
  return true}
function melt(D,i){const c=D.me[i];if(!FREE.includes(c.e.id))D.melted.push(c.e);D.n.melt++;say(D,'melt',{l:i,u:c.u,stay:has(c,'dokuz')});if(!has(c,'dokuz'))fall(D,'me',i,true)}
function land(D,who,l,c){D[who][l]=c;c.age=0;
  if(who==='foe'&&!c.seen){c.seen=1;if(ch(D,'cam')&&c.h>2){c.h--;c.m--}if(D.tough){c.h++;c.m++}if(rival(D,'kuyumcu')){c.h++;c.m++}if(ruled(D,'kahya')&&!D.shelled){D.shelled=1;if(!has(c,'kabuk'))c.s.push('kabuk');c.sh=1}}
  say(D,'land',{who,l,c:snap(c)});const o=other(who);
  if(!D[o][l])for(let j=0;j<4;j++){const g=D[o][j];if(j!==l&&has(g,'bekci')&&!D[who][j]){step(D,o,j,l);break}}
  const f=c.e.id==='?'?{}:extra(c.e.id),kid=f.kid||(c.e.sw&&extra(c.e.sw).kid)||'fare';
  if(has(c,'yuva')&&!(D.quiet)){const n=has(c,'yumurta')?2:1;for(let i=0;i<n;i++){const id=kid==='?'?chance(D,r=>r.of(['fare','tavsan','kedi','ari','karga','kurbaga','keci','kardelen','ibrik'])):kid;if(who==='me'){const k=toHand(D,{id,x:['yuva']});if(k){k.free=1}}else{const e=[0,1,2,3].filter(q=>!D.q[q]);if(e.length&&i<1)put(D,chance(D,r=>r.of(e)),{id,x:['yuva']})}}}
  if(has(c,'cagri')&&who==='me')for(let i=0;i<(has(c,'yuva')?2:1);i++)take(D);
  if(has(c,'oren'))for(const j of sides(D,l))if(!D[who][j]&&j!==D.lock){D[who][j]=mk(D,{id:'cit'});say(D,'land',{who,l:j,c:snap(D[who][j])})}
  if(has(c,'dirhem'))weigh(D,who,1);if(has(c,'bedel')&&!has(c,'donen'))weigh(D,o,1);
  for(const j of joinsOf(c.s))say(D,'join',{u:c.u,j:JOIN.indexOf(j)});
  const w=D[o][l];if(has(w,'pusu')&&D[who][l]===c){say(D,'strike',{who:o,i:l,j:l,u:w.u,n:1});hit(D,who,l,has(w,'diken')?2:1,{c:w},true)}
  if(who==='foe'&&ruled(D,'ikizler')&&D.turn%2===0&&!c.twin&&!D.foe[3-l]&&D.foe[l]===c){const e=copy(c.e),t2=mk(D,e);t2.twin=1;t2.seen=1;say(D,'rule');D.foe[3-l]=t2;say(D,'land',{who,l:3-l,c:snap(t2)})}}
function step(D,who,a,b){const c=D[who][a];D[who][a]=null;D[who][b]=c;if(has(c,'kosucu')&&has(c,'catal'))c.p++;say(D,'move',{who,a,b,c:snap(c)})}
function weigh(D,who,n){D.scale+=who==='me'?n:-n;say(D,'scale',{v:D.scale,who,n})}
function fall(D,who,i,melted){const c=D[who][i];if(!c)return;D[who][i]=null;say(D,'die',{who,l:i,u:c.u,melted:!!melted});
  if(who==='me'){gain(D,'me',(has(c,'kul')?4:1)+(ch(D,'kavak')?1:0));if(!melted){D.n.lost++;if(ch(D,'tuy')&&!D.tuy&&!FREE.includes(c.e.id)&&c.e.id!=='cit'&&!has(c,'donen')&&!c.e.pale){D.tuy=1;toHand(D,copy(c.e))}if(ch(D,'kukurt')&&D.foe[i]){say(D,'burn',{who:'foe',l:i});hit(D,'foe',i,1,null,true)}}}
  else{D.n.fell++;if(D.mode==='ink')gain(D,'me',1);if(ch(D,'orak'))gain(D,'me',1);if(D.air==='panayir'||rival(D,'kuyumcu'))D.coins++}
  D[who].forEach(x=>{if(has(x,'yas')){x.p++;say(D,'stat',{c:snap(x)})}});
  if(has(c,'donen')){if(who==='me'){const e=copy(c.e);toHand(D,e)}else if(!D.q[i]&&!c.e.back)put(D,i,Object.assign({},c.e,{back:1}))}
  if(has(c,'yumurta')&&!D[who][i]&&!melted){const id=extra(c.e.id).egg;const e=mk(D,id&&id!==c.e.id?{id,x:['yumurta']}:{id:'yumurta'});D[who][i]=e;say(D,'land',{who,l:i,c:snap(e)})}
  if(who==='foe'&&ruled(D,'arici')&&c.e.id!=='ari'){const e=[0,1,2,3].filter(q=>!D.q[q]);if(e.length){say(D,'rule');put(D,e.includes(i)?i:e[0],{id:'ari'})}}
  if(who==='foe'&&ruled(D,'ciltci'))for(const j of sides(D,i)){const x=D.foe[j];if(x){x.p++;x.h++;x.m++;say(D,'stat',{c:snap(x)})}}
  if(has(c,'kor')&&!melted&&D[other(who)][i]){say(D,'burn',{who:other(who),l:i});hit(D,other(who),i,has(c,'yumurta')?3:2,null,true)}}
/** Remembers what a card of the player's own deck has done. */
function credit(D,src,k){if(!src||src.c.e.i===undefined||src.c.e.pale)return;const q=D.tally[src.c.e.i]=D.tally[src.c.e.i]||{f:0,w:0};q[k]++}
/** A blow on the card in a lane. Gives back what went through it. */
function hit(D,who,l,n,src,thorn){let c=D[who][l];if(!c)return n;
  if(c.tl){const to=sides(D,l).find(j=>!D[who][j]);if(to!==undefined){c.tl=0;step(D,who,l,to);const k=mk(D,{id:'kuyrukk'});D[who][l]=k;say(D,'land',{who,l,c:snap(k)});c=k}}
  if(c.sh){c.sh=0;say(D,'shell',{u:c.u,c:snap(c)});if(src&&!thorn)back(D,who,l,c,src);return 0}
  if(src&&!thorn)for(const j of sides(D,l))if(has(D[who][j],'kalkan'))n-=has(D[who][j],'kabuk')?2:1;
  if(n<=0){say(D,'shell',{u:c.u,c:snap(c)});if(src&&!thorn)back(D,who,l,c,src);return 0}
  if(who==='me'&&!thorn&&c.u===D.mark&&ruled(D,'avcibasi'))n*=2;
  const mine=src&&D.me.includes(src.c),v=src&&has(src.c,'agu')&&!(who==='me'&&ch(D,'tuzluk')),was=c.h;c.h-=n;say(D,'hurt',{who,l,u:c.u,n,c:snap(c),v});
  if(src&&has(src.c,'ayaz'))c.fz=1;if(has(c,'kovan')&&who==='me')toHand(D,{id:'ari'});
  if(src&&has(src.c,'emici')&&src.c.h<src.c.m){src.c.h=has(src.c,'cift')?src.c.m:src.c.h+1;say(D,'heal',{c:snap(src.c)})}
  if(src&&!thorn)back(D,who,l,c,src);
  if(v||c.h<=0){if(D[who][l]===c){fall(D,who,l);if(mine&&who==='foe'){credit(D,src,'f');if(has(src.c,'ugur'))D.coins++;if(ch(D,'nar')){src.c.h++;src.c.m++;say(D,'heal',{c:snap(src.c)})}}}return Math.max(0,n-was)}return 0}
function back(D,who,l,c,src){if(!has(c,'diken'))return;const o=other(who),i=D[o].indexOf(src.c);if(i>=0)hit(D,o,i,(has(c,'kabuk')?2:1)+(who==='me'&&ch(D,'civi')?1:0),{c},true)}
function strikes(D,who){const o=other(who);for(let i=0;i<4;i++){const c=D[who][i];if(!c)continue;if(c.fz){c.fz=0;say(D,'miss',{u:c.u});continue}if(i===D.dark&&D.boss){say(D,'miss',{u:c.u,dark:1});continue}if(D.cry&&c.p===D.cry&&ruled(D,'tellal')||who==='foe'&&D.nap||who==='me'&&i===D.snow&&D.boss){say(D,'miss',{u:c.u});continue}if(D.air==='don'&&!c.age){say(D,'miss',{u:c.u});continue}
    const across=D[o][i];if(across&&dives(D,across)&&has(across,'ayaz')){say(D,'miss',{u:c.u});continue}
    const Lp=D.mode==='volt'?x=>(x+4)%4:x=>x,to=has(c,'ucleme')?[i-1,i,i+1]:has(c,'catal')?[i-1,i+1]:[i];
    for(const x of has(c,'cift')?[...to,...to]:to){const j=Lp(x);if(j<0||j>3||D[who][i]!==c)continue;const p=power(D,who,i);if(p<=0)break;let d=D[o][j];const fly=has(c,'kanat')&&(!has(d,'set')||has(c,'gece')),under=d&&dives(D,d);
      if(!d&&!has(c,'kanat')){const g=D[o].findIndex(q=>has(q,'tunel'));if(g>=0){step(D,o,g,j);d=D[o][j]}}
      if(!d||fly||under){let n=p+(has(c,'kanat')&&has(c,'agu')?1:0);if(who==='me'){if(n>3&&ch(D,'tas'))n++;if(n===1&&ch(D,'gozluk'))n=2;if(D.gild)n+=2}say(D,'strike',{who,i,j,u:c.u,n,scale:1});if(who==='foe'&&D.ward)say(D,'bead',{fog:1});else if(who==='foe'&&D.bead){D.bead=false;say(D,'bead')}else{weigh(D,who,n);if(who==='me')credit(D,{c},'w')}}
      else{say(D,'strike',{who,i,j,u:c.u,n:p});const rest=hit(D,o,j,p,{c});if(rest>0&&who==='me'&&D.q[j]){const q=D.q[j];q.h-=rest;say(D,'hurt',{who:'q',l:j,u:q.u,n:rest,c:snap(q)});if(q.h<=0){D.q[j]=null;say(D,'die',{who:'q',l:j,u:q.u});D.n.fell++;credit(D,{c},'f');if(D.mode==='ink')gain(D,'me',1)}}}
      if(Math.abs(D.scale)>=D.goal)return true}}return Math.abs(D.scale)>=D.goal}
function settle(D,who){const row=D[who];if(D.air!=='kar')for(let i=0;i<4;i++){const c=row[i];if(!c||c.mv||has(c,'agirbas'))continue;if(has(c,'kosucu')||has(c,'itici')){const push=has(c,'itici');c.d=c.d||1;let done=false;for(let k=0;k<2&&!done;k++){const to=D.mode==='volt'?(i+c.d+4)%4:i+c.d;if(to>=0&&to<4){if(!row[to]){c.mv=1;step(D,who,i,to);done=true}else if(push){let j=to;const line=[i];while(j>=0&&j<4&&row[j]&&line.length<4){line.push(j);j+=c.d}if(j>=0&&j<4&&!row[j]&&!line.some(q=>has(row[q],'agirbas'))){c.mv=1;for(const q of line.reverse())step(D,who,q,q+c.d);done=true}}}if(!done)c.d=-c.d}}}
  row.forEach(c=>{if(c)delete c.mv});
  row.forEach((c,i)=>{if(!c)return;if(has(c,'isik')){for(const j of sides(D,i)){const x=row[j];if(x&&x.h<x.m){x.h++;say(D,'heal',{c:snap(x)})}}if(has(c,'dirhem'))weigh(D,who,1)}if(has(c,'diken')&&has(c,'kabuk')&&!c.sh){c.sh=1;say(D,'stat',{c:snap(c)})}})}
function age(D,who){D[who].forEach((c,i)=>{if(!c)return;c.age++;
  if(has(c,'sayar')&&((c.ct||0)<3||has(c,'bekci'))){c.ct=(c.ct||0)+1;c.p++;say(D,'stat',{c:snap(c)})}
  if(has(c,'buyur')&&c.age>=1){const g=extra(c.e.id).grow;if(g){const f=facts({id:g}),k=facts(c.e),b=facts({id:c.e.id});c.p=c.p-CARD[c.e.id][1]+f.p;c.h=c.h-CARD[c.e.id][2]+f.h;c.m=c.m-CARD[c.e.id][2]+f.h;c.s=[...new Set([...f.s,...c.s.filter(s=>s!=='buyur'&&!b.s.includes(s))])];c.e=Object.assign({},c.e,{id:g});if(has(c,'kabuk'))c.sh=1}else{c.p++;c.h+=2;c.m+=2;c.s=c.s.filter(s=>s!=='buyur')}say(D,'grow',{c:snap(c)})}})}
function put(D,l,e){const c=mk(D,e);D.q[l]=c;say(D,'queue',{l,c:snap(c)});return c}
function queue(D){const now=(D.plan[D.pt++]||[]);D.late.push(...now);while(D.late.length){const e=[0,1,2,3].filter(i=>!D.q[i]);if(!e.length)break;put(D,chance(D,r=>{const f=e.filter(i=>!D.foe[i]);return r.of(f.length?f:e)}),D.late.shift())}if(D.late.length>3)D.late.length=3}
function verdict(D){if(D.over)return true;if(D.scale>=D.goal){D.coins+=Math.min(6,D.scale-D.goal);if(D.boss&&D.phase<D.boss.sets.length-1){phase(D);return false}D.over=1;say(D,'over_',{win:1});return true}if(D.scale<=-D.goal){const s=D.v?D.v.indexOf('sondamla'):-1;if(s>=0){D.v.splice(s,1);D.scale=Math.min(0,5-D.goal);say(D,'drink',{id:'sondamla'});say(D,'scale',{v:D.scale,who:'me',n:0});return false}D.over=-1;say(D,'over_',{win:0});return true}return false}
function phase(D){D.phase++;D.scale=0;D.dark=D.lock=D.aim=D.wet=-1;D.wick=Math.min(D.tall,D.wick+4);say(D,'phase',{n:D.phase});for(const w of['foe','q'])for(let i=0;i<4;i++)if(D[w][i]){const u=D[w][i].u;D[w][i]=null;say(D,'die',{who:w,l:i,u,quiet:1})}
  D.plan=D.boss.plans[D.phase].map(a=>a.map(copy));D.pt=0;D.late=[];
  if(D.boss.id==='ziya'){D.mode=MODES[D.phase];if(D.mode==='volt'){D.max=4;D.res=4+D.wax}if(D.mode==='ink')D.res=Math.max(5,D.res);D.wax=0;say(D,'mode',{m:D.mode});say(D,'res')}
  D.mark=0;D.cry=0;D.snow=-1;if(D.boss.id==='mumcu'&&D.melted.length){const m=chance(D,r=>r.mix(D.melted)).slice(0,2);m.forEach((e,i)=>D.plan[i+1]=(D.plan[i+1]||[]).concat(copy(e)))}
  queue(D);say(D,'scale',{v:0,who:'me',n:0})}
const GOOD=['kabuk','diken','lider','koku','emici','avci','kalkan','kanat','sayar'];
/** The host's own rule, once a turn. */
function rule(D){const b=D.boss&&D.boss.id,T=D.turn;D.cry=0;D.snow=-1;D.mark=0;if(!b||ch(D,'ferman')&&T<3)return;if(D.hush>=T){D.dark=D.lock=D.aim=D.wet=-1;return}const row=D.foe;
  const strongest=(w,weak,keepers)=>{let k=-1;D[w].forEach((c,i)=>{if(c&&!(keepers&&has(c,'agirbas'))&&(k<0||(weak?worth(c)<worth(D[w][k]):worth(c)>worth(D[w][k]))))k=i});return k};
  if(b==='coban'&&T%2===0){const k=strongest('foe',0,1),to=D.me.findIndex((c,i)=>!c&&!row[i]);if(k>=0&&to>=0&&D.me[k]){say(D,'rule');step(D,'foe',k,to)}}
  if(b==='degirmenci'&&T%2===0){say(D,'rule');for(const w of['me','foe']){const free=[0,1,2,3].filter(i=>!has(D[w][i],'agirbas')),o=free.map(i=>D[w][i]);free.forEach((l,q)=>{const to=free[(q+1)%free.length];D[w][to]=o[q]});o.forEach((c,q)=>{if(c&&free.length>1)say(D,'move',{who:w,a:free[q],b:free[(q+1)%free.length],c:snap(c),turn:1})})}say(D,'turned')}
  if(b==='mumcu'){D.dark=chance(D,r=>r.i(4));say(D,'dark',{l:D.dark})}
  if(b==='nobetci'){D.lock=chance(D,r=>{const e=[0,1,2,3].filter(i=>i!==D.lock);return r.of(e)});say(D,'lock',{l:D.lock})}
  if(b==='bellek'&&D.best){const e=copy(D.best);D.best=null;delete e.i;const f=[0,1,2,3].filter(i=>!D.q[i]);if(f.length){say(D,'rule');put(D,chance(D,r=>r.of(f)),Object.assign(e,{h:(e.h||0)-1}))}}
  if(b==='dizge'&&T%3===0){say(D,'rule');for(const w of['me','foe'])D[w].forEach((c,i)=>{if(!c||c.p===c.h||has(c,'agirbas'))return;const p=c.p;c.p=c.h;c.h=p;c.m=Math.max(p,1);if(c.h<=0)fall(D,w,i);else say(D,'stat',{c:snap(c)})})}
  if(b==='mureettip'&&T%2===0){const k=strongest('me',0,1),q=strongest('foe');if(k>=0&&D.me[k].s.length){const c=D.me[k],s=c.s.shift();say(D,'rule');say(D,'stat',{c:snap(c)});if(q>=0&&!row[q].s.includes(s)){row[q].s.push(s);if(s==='kabuk')row[q].sh=1;say(D,'stat',{c:snap(row[q])})}}}
  if(b==='sansur'){D.hand.forEach(c=>delete c.black);if(D.hand.length>1){const c=chance(D,r=>r.of(D.hand));c.black=1;say(D,'black',{u:c.u})}}
  if(b==='kayikci'){D.wet=T%2?0:3;say(D,'wet',{l:D.wet});const c=D.me[D.wet];if(c&&!dives(D,c)){c.h--;say(D,'hurt',{who:'me',l:D.wet,u:c.u,n:1,c:snap(c)});if(c.h<=0)fall(D,'me',D.wet)}}
  if(b==='postaci'){D.mail=D.mail.filter(m=>{if(m.t>T)return true;const c=toHand(D,m.e);if(c){c.p++;say(D,'post',{back:1})}return false});if(T%3===0&&D.hand.length>1){const c=chance(D,r=>r.of(D.hand));D.hand.splice(D.hand.indexOf(c),1);D.mail.push({e:c.e,t:T+2});say(D,'rule');say(D,'post',{u:c.u})}}
  if(b==='hattat'){const k=strongest('foe');if(k>=0){const c=row[k],s=chance(D,r=>r.of(GOOD));if(!has(c,s)&&c.s.length<5){say(D,'rule');c.s.push(s);if(s==='kabuk')c.sh=1;say(D,'stat',{c:snap(c)})}}}
  if(b==='eskici'&&T%3===0){const k=strongest('me',0,1),q=strongest('foe',1,1);if(k>=0&&q>=0&&worth(D.me[k])>worth(row[q])){say(D,'rule');const a=D.me[k],z=row[q];D.me[k]=z;row[q]=a;a.age=1;z.age=1;say(D,'swap',{a:k,b:q,m:snap(z),f:snap(a)})}}
  if(b==='nisanci'){D.aim=chance(D,r=>{const f=[0,1,2,3].filter(i=>D.me[i]);return r.of(f.length&&r()<.7?f:[0,1,2,3])});say(D,'aim',{l:D.aim})}
  if(b==='tahsildar'&&D.scale>=4){say(D,'rule');weigh(D,'foe',1)}
  if(b==='kazanci'){say(D,'rule');if(T%3===1)row.forEach(c=>{if(c){c.h++;c.m++;say(D,'heal',{c:snap(c)})}});if(T%3===2){const k=strongest('foe');if(k>=0){row[k].p++;say(D,'stat',{c:snap(row[k])})}}if(T%3===0)for(let i=0;i<4;i++)if(D.me[i]&&!FREE.includes(D.me[i].e.id)){say(D,'burn',{who:'me',l:i});hit(D,'me',i,1,null,true)}}
  if(b==='avcibasi'){const k=strongest('me');if(k>=0){D.mark=D.me[k].u;say(D,'aim',{l:k})}}
  if(b==='samdanci'&&D.wick>0){const c=D.me[D.lit];if(c&&!FREE.includes(c.e.id)){say(D,'rule');say(D,'burn',{who:'me',l:D.lit});hit(D,'me',D.lit,1,null,true)}}
  if(b==='tellal'){D.cry=chance(D,r=>{const l=[...D.me,...D.foe].filter(c=>c&&c.p>0&&c.p<6).map(c=>c.p);return l.length&&r()<.75?r.of(l):1+r.i(3)});say(D,'cry',{n:D.cry})}
  if(b==='rasatci'&&T%2===0){say(D,'rule');D.air=chance(D,r=>r.of(['sis','don','firtina','dolunay','kar','kuraklik','cereyan'].filter(a=>a!==D.air)));say(D,'air',{a:D.air})}
  if(b==='kagitci'&&T%3===0){const f=strongest('foe',1,1),m=strongest('me',1,1),k=strongest('foe');if(k>=0&&(f>=0&&f!==k||m>=0)){say(D,'rule');let p=0,h=0;for(const[w,i]of[['foe',f],['me',m]]){if(i<0||w==='foe'&&i===k)continue;const c=D[w][i];p+=c.p;h+=c.h;fall(D,w,i,true)}const c=row[k];if(c){c.p+=Math.min(3,p);c.h+=Math.min(4,h);c.m+=Math.min(4,h);say(D,'stat',{c:snap(c)})}}}
  if(b==='gecit'){D.snow=chance(D,r=>r.i(4));say(D,'snow',{l:D.snow});const c=D.me[D.snow];if(c)hit(D,'me',D.snow,1,null,true)}
  if(b==='saatci'&&T%4===0){say(D,'rule');D.twice=1}}
function endTurn(D){if(D.over)return;D.ev=D.ev||[];const back0=D.phase;say(D,'end');const idle=!D.laid;if(ch(D,'abajur')&&!D.moved&&D.wick>0&&D.me[D.lit]){const c=D.me[D.lit];c.h++;c.m++;say(D,'heal',{c:snap(c)})}strikes(D,'me');D.gild=D.sun=0;if(verdict(D))return;
  if(D.phase===back0){settle(D,'me');if(verdict(D))return}
  if(D.phase===back0){say(D,'foe');D.shelled=0;age(D,'foe');if(!D.hold)for(let i=0;i<4;i++)if(D.q[i]&&!D.foe[i]){const c=D.q[i];D.q[i]=null;land(D,'foe',i,c)}
    D.hold=0;strikes(D,'foe');if(D.twice&&Math.abs(D.scale)<D.goal)strikes(D,'foe');D.twice=D.nap=D.ward=0;
    if(D.aim>=0&&D.me[D.aim]){say(D,'shot',{l:D.aim});hit(D,'me',D.aim,2,null,true)}
    if(verdict(D))return;settle(D,'foe');if(verdict(D))return;queue(D)}
  burnDown(D);D.turn++;D.moved=D.shaved=false;D.laid=0;rule(D);if(verdict(D))return;age(D,'me');
  if(D.air==='deprem'&&D.turn%3===0){say(D,'quake');for(const w of['me','foe'])D[w].forEach((c,i)=>{if(c&&c.h>1){c.h--;say(D,'hurt',{who:w,l:i,u:c.u,n:1,c:snap(c)})}})}
  if(ch(D,'tespih')&&D.turn%3===0)D.me.forEach(c=>{if(c&&c.h<c.m){c.h++;say(D,'heal',{c:snap(c)})}});
  if(D.mode==='volt'){D.max=Math.min(6,D.max+1);D.res=Math.max(D.res>D.max?D.max:0,D.max);say(D,'res')}
  if(D.mode==='ink'){D.res=Math.min(9,D.res+2);say(D,'res');const p=D.press,c=D.me[p.l];say(D,'press',{l:p.l,on:!!c});if(c&&!c.e.pale&&!['harf','cit','kuyrukk','yumurta','akguve'].includes(c.e.id)){const e=copy(c.e);delete e.i;toHand(D,Object.assign(e,{pale:1,h:(c.e.h||0)-1}))}if(p.l+p.d<0||p.l+p.d>3)p.d=-p.d;p.l+=p.d}
  D.drew=false;if(ch(D,'kara')||idle&&ch(D,'zil')){const n=(ch(D,'kara')?1:0)+(idle&&ch(D,'zil')?2:0);if(D.mode==='wax')D.wax+=n;else D.res=Math.min(9,D.res+n);say(D,'res')}if(D.air==='bereket')take(D);if(ch(D,'lanet'))take(D);if(ch(D,'~cabuk'))take(D);if(ch(D,'yumak')&&D.turn%3===0)take(D);if(!D.deck.length&&!D.side){D.tired++;say(D,'tired');weigh(D,'foe',D.tired);if(verdict(D))return}say(D,'you')}
function burnDown(D){if(D.wick>0){D.wick=Math.max(0,D.wick-(ruled(D,'ufurukcu')||ruled(D,'gecit')?2:1));say(D,'burnt',{v:D.wick});if(!D.wick)say(D,'out')}
  if((D.air==='cereyan'||ch(D,'~ruzgarli'))&&D.wick>0){D.lit=(D.lit+1)%4;say(D,'lit',{l:D.lit,wind:1})}}
/** A thing from the table's edge. [l] is the lane it is aimed at. */
function use(D,i,l){const k=D.items[i];if(!k||D.over)return false;if(AIMED[k]===1&&!D.foe[l])return false;if(AIMED[k]===2&&!D.me[l])return false;
  if(k==='yular'){const to=sides(D,l).find(j=>!D.foe[j]);if(to===undefined)return false;D.items.splice(i,1);say(D,'item',{id:k,l});step(D,'foe',l,to);return true}
  D.items.splice(i,1);say(D,'item',{id:k,l});
  if(k==='dirhem')weigh(D,'me',1);if(k==='makas'){const c=D.foe[l];c.s=[];c.sh=c.tl=0;say(D,'stat',{c:snap(c)});hit(D,'foe',l,1,null,true)}if(k==='sapan')hit(D,'foe',l,2,null,true);if(k==='kav'){D.side+=2;takeSide(D);takeSide(D)}
  if(k==='kum')for(const j of[l,...sides(D,l)]){const c=D.foe[j];if(c){c.fz=1;say(D,'frost',{l:j})}}
  if(k==='ekmek')D.me.forEach(c=>{if(c){c.h+=2;c.m=Math.max(c.m,c.h);say(D,'heal',{c:snap(c)})}});if(k==='supurge')for(let j=0;j<4;j++)if(D.q[j]){const u=D.q[j].u;D.q[j]=null;say(D,'die',{who:'q',l:j,u,quiet:1})}
  if(k==='kulluk')gain(D,'me',5);if(k==='muska'){const c=D.me[l];for(const s of['kabuk','kanat'])if(!has(c,s))c.s.push(s);c.sh=1;say(D,'stat',{c:snap(c)})}
  if(k==='kibrit'){D.wick+=5;D.tall=Math.max(D.tall,D.wick);say(D,'burnt',{v:D.wick})}if(k==='mektup'){take(D);take(D)}if(k==='cay'){const c=D.me[l];if(!has(c,'cift'))c.s.push('cift');say(D,'stat',{c:snap(c)})}if(k==='tuz'){const c=D.foe[l];c.p=Math.max(0,c.p-2);say(D,'stat',{c:snap(c)})}
  verdict(D);return true}
/** Pours out a flask. [l] is the lane it is meant for. */
function drink(D,i,l){const k=D.v[i],aim=k&&VIAL[k][2];if(!k||D.over||aim===3)return false;if(aim===1&&!D.foe[l]||aim===2&&!D.me[l])return false;D.v.splice(i,1);say(D,'drink',{id:k,l});const c=aim===2?D.me[l]:null,stat=()=>say(D,'stat',{c:snap(c)});
  if(k==='sifa')D.me.forEach(x=>{if(x){x.m++;x.h=x.m;say(D,'heal',{c:snap(x)})}});if(k==='guc'){c.p+=2;stat()}if(k==='can'){c.h+=4;c.m+=4;stat()}if(k==='uyku'){D.nap=1;for(let j=0;j<4;j++)if(D.foe[j])say(D,'frost',{l:j})}
  if(k==='nefes')for(let j=0;j<3;j++)take(D);if(k==='baldiran')hit(D,'foe',l,4,null,true);if(k==='arizehri'){if(!has(c,'agu'))c.s.push('agu');c.p++;stat()}if(k==='kezzap')for(let j=0;j<4;j++)if(D.foe[j]){say(D,'burn',{who:'foe',l:j});hit(D,'foe',j,1,null,true)}
  if(k==='atessuyu'){const n=sides(D,l);say(D,'burn',{who:'foe',l});hit(D,'foe',l,3,null,true);for(const j of n)if(D.foe[j]){say(D,'burn',{who:'foe',l:j});hit(D,'foe',j,1,null,true)}}
  if(k==='mumyagi'){if(D.mode==='wax')D.wax+=2;else D.res=Math.min(9,D.res+3);say(D,'res')}if(k==='civa'){const e=copy(c.e);delete e.i;e.pale=1;const h=toHand(D,e);if(h)h.free=1}
  if(k==='altinsuyu')D.gild=1;if(k==='buz')D.hold=1;if(k==='buhar')D.ward=1;if(k==='unutma'){D.hush=D.turn+1;D.dark=D.lock=D.aim=D.wet=D.snow=-1;D.cry=D.mark=0;D.hand.forEach(x=>delete x.black)}
  if(k==='gunisigi'){D.sun=1;D.wick+=3;D.tall=Math.max(D.tall,D.wick);say(D,'burnt',{v:D.wick})}
  if(ch(D,'huni'))take(D);verdict(D);return true}
/** Where the scale would stand if the bell rang now: after my blows, and after his. */
function foresee(D){const Q=copy(Object.assign({},D,{ev:[],plan:[],melted:[]}));Q.quiet=1;const p=Q.phase;if(Q.boss)Q.boss=Object.assign({},Q.boss,{sets:[0]}),Q.phase=0;strikes(Q,'me');Q.gild=Q.sun=0;const a=Q.scale;if(a>=Q.goal)return{a,b:a};settle(Q,'me');age(Q,'foe');if(!Q.hold)for(let i=0;i<4;i++)if(Q.q[i]&&!Q.foe[i]){const c=Q.q[i];Q.q[i]=null;land(Q,'foe',i,c)}strikes(Q,'foe');if(Q.twice)strikes(Q,'foe');return{a,b:Q.scale}}
/** What the host brings: a list of cards for every turn. [L] is how hard, 1 to 30 and beyond. */
function makePlan(r,L,pool,top,len=16){const plan=[],ids=pool.map(id=>[id,worth(facts({id}))]).sort((a,b)=>a[1]-b[1]);let c=6+L*.42;const rate=3.4+L*.32;let saw=0;
  for(let i=0;i<len;i++){const now=[];let n=0;while(n<2){let can=ids.filter(q=>q[1]<=c+.6);if(!can.length||r()<.12)break;const q=r()<.55?can[can.length-1]:r.of(can);now.push({id:q[0]});c-=Math.max(1.6,q[1]);n++;if(c<2)break}
    if(top&&i>=3&&i%4===3&&(!saw||L>12)){now.push({id:top});saw++;c-=2}c=Math.min(c+rate*(i>7?1.35:1),9+L*.55);plan.push(now)}
  if(!plan[0].length)plan[0].push({id:ids[0][0]});return plan}
