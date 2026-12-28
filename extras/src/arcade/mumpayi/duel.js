'use strict';
/* The game at the table, with nothing drawn: a plain object that can be saved, and moves on it that leave a list of what happened (D.ev). */
/** How far the scale has to go. */
const WIN=7;
const MODES=['wax','volt','ink'];
const has=(c,k)=>c&&c.s.includes(k);
function newDuel({mode,deck,plan,seed,items=[],boss=null,scale=0,start=[]}){const D={mode,s:seed|0,u:1,turn:0,scale,me:[null,null,null,null],foe:[null,null,null,null],q:[null,null,null,null],hand:[],deck:[],side:12,ash:0,res:0,max:0,items:items.slice(),boss,phase:0,plan:copy(plan),pt:0,late:[],dark:-1,lock:-1,press:{l:1,d:1},melted:[],best:null,tired:0,drew:true,over:0,coins:0,ev:[]};
  const r=rngOf(D);D.deck=r.mix(deck.map(copy));
  // the first hand always holds something that can be put down soon
  const cheap=e=>{const c=price(e,mode);return(c.w===undefined?(c.a||c.n||0)<=(c.a?0:2):c.w<=1)};let i=D.deck.findIndex(cheap);if(i>2){const[x]=D.deck.splice(i,1);D.deck.splice(r.i(3),0,x)}keep(D,r);
  if(mode==='volt'){D.max=D.res=1}if(mode==='ink')D.res=3;
  for(let k=0;k<3;k++)take(D);takeSide(D);if(mode!=='wax')take(D);for(const[who,l,id]of start)D[who][l]=mk(D,{id});queue(D);D.turn=1;return D}
const rngOf=D=>Rng(D.s),keep=(D,r)=>{D.s=r.s};
const chance=(D,f)=>{const r=rngOf(D),v=f(r);keep(D,r);return v};
function mk(D,e){const f=facts(e);return{u:D.u++,e,p:f.p,h:f.h,m:f.h,s:f.s,sh:f.s.includes('kabuk')?1:0,tl:f.s.includes('kuyruk')?1:0,age:0}}
const snap=c=>({u:c.u,p:c.p,h:c.h,s:c.s.slice(),e:c.e,sh:c.sh});
const say=(D,k,o={})=>{if(D.ev)D.ev.push(Object.assign({k},o))};
const other=w=>w==='me'?'foe':'me';
const sides=(D,i)=>D.mode==='volt'?[(i+3)%4,(i+1)%4]:[i-1,i+1].filter(x=>x>=0&&x<4);
/** What a card strikes with where it stands. */
function power(D,who,i){const c=D[who][i];if(!c)return 0;let p=c.p;const o=D[other(who)][i],row=D[who];if(has(c,'ayna'))p+=o?o.p:0;
  for(let j=0;j<4;j++)if(j!==i&&has(row[j],'lider')&&(sides(D,i).includes(j)||has(row[j],'yas')))p++;
  if(o){if(has(o,'koku'))p--;if(has(o,'gurultu'))p++}return Math.max(0,p)}
function gain(D,who,n){if(who!=='me')return;if(D.mode==='wax')D.ash=Math.min(30,D.ash+n);else D.res=Math.min(9,D.res+n);say(D,'res')}
const toHand=(D,e)=>{if(D.hand.length>=10)return;const c=mk(D,e);D.hand.push(c);say(D,'draw',{c:snap(c)});return c};
function take(D){if(!D.deck.length)return null;return toHand(D,D.deck.pop())}
function takeSide(D){if(D.side<=0)return null;D.side--;return toHand(D,{id:SIDE[D.mode]})}
/** The draw at the start of a turn. */
function draw(D,side){if(D.drew)return false;if(side?D.side<=0:!D.deck.length)return false;D.drew=true;side?takeSide(D):take(D);return true}
const mustDraw=D=>!D.drew&&(D.deck.length>0||D.side>0);
const waxOf=c=>has(c,'agir')?(has(c,'dokuz')?4:3):1;
const meltable=c=>c&&!['cit','kaya','cam','kuyrukk'].includes(c.e.id);
const costOf=(D,c)=>c.free?{n:0,w:0,a:0}:price(c.e,D.mode);
/** Can this card be put down at all right now (somewhere)? */
function canPlay(D,c){if(c.black)return false;const k=costOf(D,c);if(D.mode==='wax'){if(k.a)return D.ash>=k.a&&D.me.some((x,i)=>!x&&i!==D.lock);let w=0,room=D.me.some((x,i)=>!x&&i!==D.lock);D.me.forEach((x,i)=>{if(meltable(x)){w+=waxOf(x);if(!has(x,'dokuz')&&i!==D.lock)room=true}});return w>=(k.w||0)&&(k.w?room:D.me.some((x,i)=>!x&&i!==D.lock))}
  if(D.res<k.n)return false;return D.mode==='volt'?D.me.some((x,i)=>i!==D.lock):D.me.some((x,i)=>!x&&i!==D.lock)}
function play(D,u,lane,melts=[]){const h=D.hand.findIndex(c=>c.u===u);if(h<0||D.over||lane===D.lock)return false;const c=D.hand[h],k=costOf(D,c);if(c.black)return false;
  if(D.mode==='wax'){if(k.a){if(D.ash<k.a||D.me[lane])return false;D.ash-=k.a;say(D,'res')}
    else{const need=k.w||0;let w=0;for(const i of melts){if(!meltable(D.me[i]))return false;w+=waxOf(D.me[i])}if(w<need)return false;if(D.me[lane]&&!(melts.includes(lane)&&!has(D.me[lane],'dokuz')))return false;if(need)for(const i of melts)melt(D,i);if(D.me[lane])return false}}
  else{if(D.res<k.n)return false;const old=D.me[lane];if(old&&D.mode!=='volt')return false;D.res-=k.n;if(old){D.res=Math.min(9,D.res+Math.floor(costOf(D,old).n/2));say(D,'over',{u:old.u});D.me[lane]=null}say(D,'res')}
  D.hand.splice(D.hand.indexOf(c),1);if(!D.best||worth(facts(c.e))>worth(facts(D.best)))D.best=c.e;land(D,'me',lane,c);return true}
function melt(D,i){const c=D.me[i];D.melted.push(c.e);say(D,'melt',{l:i,u:c.u,stay:has(c,'dokuz')});if(!has(c,'dokuz'))fall(D,'me',i,true)}
function land(D,who,l,c){D[who][l]=c;c.age=0;say(D,'land',{who,l,c:snap(c)});const o=other(who);
  if(!D[o][l])for(let j=0;j<4;j++){const g=D[o][j];if(j!==l&&has(g,'bekci')&&!D[who][j]){step(D,o,j,l);break}}
  const f=c.e.id==='?'?{}:extra(c.e.id),kid=f.kid||(c.e.sw&&extra(c.e.sw).kid)||'fare';
  if(has(c,'yuva')&&!(D.quiet)){const n=has(c,'yumurta')?2:1;for(let i=0;i<n;i++){const id=kid==='?'?chance(D,r=>r.of(['fare','tavsan','kedi','ari','karga','kurbaga','keci'])):kid;if(who==='me'){const k=toHand(D,{id,x:['yuva']});if(k){k.free=1}}else{const e=[0,1,2,3].filter(q=>!D.q[q]);if(e.length&&i<1)put(D,chance(D,r=>r.of(e)),{id,x:['yuva']})}}}
  if(has(c,'oren'))for(const j of sides(D,l))if(!D[who][j]&&j!==D.lock){D[who][j]=mk(D,{id:'cit'});say(D,'land',{who,l:j,c:snap(D[who][j])})}
  if(has(c,'dirhem'))weigh(D,who,1);
  for(const j of joinsOf(c.s))say(D,'join',{u:c.u,j:JOIN.indexOf(j)})}
function step(D,who,a,b){const c=D[who][a];D[who][a]=null;D[who][b]=c;if(has(c,'kosucu')&&has(c,'catal'))c.p++;say(D,'move',{who,a,b,c:snap(c)})}
function weigh(D,who,n){D.scale+=who==='me'?n:-n;say(D,'scale',{v:D.scale,who,n})}
function fall(D,who,i,melted){const c=D[who][i];if(!c)return;D[who][i]=null;say(D,'die',{who,l:i,u:c.u,melted:!!melted});
  if(who==='me'||D.mode==='ink')gain(D,'me',has(c,'kul')&&who==='me'?4:1);
  D[who].forEach(x=>{if(has(x,'yas')){x.p++;say(D,'stat',{c:snap(x)})}});
  if(has(c,'donen')){if(who==='me'){const e=copy(c.e);toHand(D,e)}else if(!D.q[i]&&!c.e.back)put(D,i,Object.assign({},c.e,{back:1}))}
  if(has(c,'yumurta')&&!D[who][i]&&!melted){const id=extra(c.e.id).egg;const e=mk(D,id&&id!==c.e.id?{id,x:['yumurta']}:{id:'yumurta'});D[who][i]=e;say(D,'land',{who,l:i,c:snap(e)})}}
/** A blow on the card in a lane. Gives back what went through it. */
function hit(D,who,l,n,src,thorn){let c=D[who][l];if(!c)return n;
  if(c.tl){const to=sides(D,l).find(j=>!D[who][j]);if(to!==undefined){c.tl=0;step(D,who,l,to);const k=mk(D,{id:'kuyrukk'});D[who][l]=k;say(D,'land',{who,l,c:snap(k)});c=k}}
  if(c.sh){c.sh=0;say(D,'shell',{u:c.u,c:snap(c)});if(src&&!thorn)back(D,who,l,c,src);return 0}
  const v=src&&has(src.c,'agu')&&n>0,was=c.h;c.h-=n;say(D,'hurt',{who,l,u:c.u,n,c:snap(c),v});
  if(src&&has(src.c,'ayaz')&&n>0)c.fz=1;if(has(c,'kovan')&&who==='me')toHand(D,{id:'ari'});
  if(src&&!thorn)back(D,who,l,c,src);
  if(v||c.h<=0){if(D[who][l]===c)fall(D,who,l);return Math.max(0,n-was)}return 0}
function back(D,who,l,c,src){if(!has(c,'diken'))return;const o=other(who),i=D[o].indexOf(src.c);if(i>=0)hit(D,o,i,has(c,'kabuk')?2:1,{c},true)}
function strikes(D,who){const o=other(who);for(let i=0;i<4;i++){const c=D[who][i];if(!c)continue;if(c.fz){c.fz=0;say(D,'miss',{u:c.u});continue}if(i===D.dark&&D.boss){say(D,'miss',{u:c.u,dark:1});continue}if(who==='foe'&&D.halt)continue;
    const across=D[o][i];if(across&&has(across,'dalis')&&has(across,'ayaz')){say(D,'miss',{u:c.u});continue}
    const L=D.mode==='volt'?x=>(x+4)%4:x=>x,to=has(c,'ucleme')?[i-1,i,i+1]:has(c,'catal')?[i-1,i+1]:[i];
    for(const x of to){const j=L(x);if(j<0||j>3||D[who][i]!==c)continue;const p=power(D,who,i);if(p<=0)break;let d=D[o][j];const fly=has(c,'kanat')&&!has(d,'set'),under=d&&has(d,'dalis');
      if(!d&&!has(c,'kanat')){const g=D[o].findIndex(q=>has(q,'tunel'));if(g>=0){step(D,o,g,j);d=D[o][j]}}
      if(!d||fly||under&&!(d&&has(d,'tunel')&&!under)){const n=p+(has(c,'kanat')&&has(c,'agu')?1:0);say(D,'strike',{who,i,j,u:c.u,n,scale:1});weigh(D,who,n)}
      else{say(D,'strike',{who,i,j,u:c.u,n:p});const rest=hit(D,o,j,p,{c});if(rest>0&&who==='me'&&D.q[j]){const q=D.q[j];q.h-=rest;say(D,'hurt',{who:'q',l:j,u:q.u,n:rest,c:snap(q)});if(q.h<=0){D.q[j]=null;say(D,'die',{who:'q',l:j,u:q.u});if(D.mode==='ink')gain(D,'me',1)}}}}
    if(Math.abs(D.scale)>=WIN)return true}return Math.abs(D.scale)>=WIN}
function settle(D,who){const row=D[who];for(let i=0;i<4;i++){const c=row[i];if(!c||c.mv)continue;if(has(c,'kosucu')||has(c,'itici')){const push=has(c,'itici');c.d=c.d||1;let done=false;for(let k=0;k<2&&!done;k++){const to=D.mode==='volt'?(i+c.d+4)%4:i+c.d;if(to>=0&&to<4){if(!row[to]){c.mv=1;step(D,who,i,to);done=true}else if(push){let j=to;const line=[i];while(j>=0&&j<4&&row[j]&&line.length<4){line.push(j);j+=c.d}if(j>=0&&j<4&&!row[j]){c.mv=1;for(const q of line.reverse())step(D,who,q,q+c.d);done=true}}}if(!done)c.d=-c.d}}}
  row.forEach(c=>{if(c)delete c.mv});
  row.forEach((c,i)=>{if(!c)return;if(has(c,'isik')){for(const j of sides(D,i)){const x=row[j];if(x&&x.h<x.m){x.h++;say(D,'heal',{c:snap(x)})}}if(has(c,'dirhem'))weigh(D,who,1)}if(has(c,'diken')&&has(c,'kabuk')&&!c.sh){c.sh=1;say(D,'stat',{c:snap(c)})}})}
function age(D,who){D[who].forEach((c,i)=>{if(!c)return;c.age++;if(has(c,'buyur')&&c.age>=1){const g=extra(c.e.id).grow;if(g){const f=facts({id:g}),k=facts(c.e),b=facts({id:c.e.id});c.p=c.p-CARD[c.e.id][1]+f.p;c.h=c.h-CARD[c.e.id][2]+f.h;c.m=c.m-CARD[c.e.id][2]+f.h;c.s=[...new Set([...f.s,...c.s.filter(s=>s!=='buyur'&&!b.s.includes(s))])];c.e=Object.assign({},c.e,{id:g});if(has(c,'kabuk'))c.sh=1}else{c.p++;c.h+=2;c.m+=2;c.s=c.s.filter(s=>s!=='buyur')}say(D,'grow',{c:snap(c)})}})}
function put(D,l,e){const c=mk(D,e);D.q[l]=c;say(D,'queue',{l,c:snap(c)});return c}
function queue(D){const now=(D.plan[D.pt++]||[]);D.late.push(...now);while(D.late.length){const e=[0,1,2,3].filter(i=>!D.q[i]);if(!e.length)break;put(D,chance(D,r=>{const f=e.filter(i=>!D.foe[i]);return r.of(f.length?f:e)}),D.late.shift())}if(D.late.length>3)D.late.length=3}
function verdict(D){if(D.over)return true;if(D.scale>=WIN){D.coins+=Math.min(6,D.scale-WIN);if(D.boss&&D.phase<D.boss.sets.length-1){phase(D);return false}D.over=1;say(D,'over_',{win:1});return true}if(D.scale<=-WIN){D.over=-1;say(D,'over_',{win:0});return true}return false}
function phase(D){D.phase++;D.scale=0;D.dark=D.lock=-1;say(D,'phase',{n:D.phase});for(const w of['foe','q'])for(let i=0;i<4;i++)if(D[w][i]){const u=D[w][i].u;D[w][i]=null;say(D,'die',{who:w,l:i,u,quiet:1})}
  D.plan=D.boss.plans[D.phase].map(a=>a.map(copy));D.pt=0;D.late=[];
  if(D.boss.id==='ziya'){D.mode=MODES[D.phase];if(D.mode==='volt'){D.max=4;D.res=4}if(D.mode==='ink')D.res=Math.max(5,D.res);say(D,'mode',{m:D.mode});say(D,'res')}
  if(D.boss.id==='mumcu'&&D.melted.length){const m=chance(D,r=>r.mix(D.melted.filter(e=>!['cira'].includes(e.id)))).slice(0,2);m.forEach((e,i)=>D.plan[i+1]=(D.plan[i+1]||[]).concat(copy(e)))}
  queue(D);say(D,'scale',{v:0,who:'me',n:0})}
/** The host's own rule, once a turn. */
function rule(D){const b=D.boss&&D.boss.id,T=D.turn;if(!b)return;const row=D.foe;
  const strongest=(w)=>{let k=-1;D[w].forEach((c,i)=>{if(c&&(k<0||worth(c)>worth(D[w][k])))k=i});return k};
  if(b==='coban'&&T%2===0){const k=strongest('foe'),to=D.me.findIndex((c,i)=>!c&&!row[i]);if(k>=0&&to>=0&&D.me[k]){say(D,'rule');step(D,'foe',k,to)}}
  if(b==='degirmenci'&&T%2===0){say(D,'rule');for(const w of['me','foe']){const o=D[w].slice();for(let i=0;i<4;i++)D[w][(i+1)%4]=o[i];o.forEach((c,i)=>{if(c)say(D,'move',{who:w,a:i,b:(i+1)%4,c:snap(c)})})}}
  if(b==='mumcu'){D.dark=chance(D,r=>r.i(4));say(D,'dark',{l:D.dark})}
  if(b==='nobetci'){D.lock=chance(D,r=>{const e=[0,1,2,3].filter(i=>i!==D.lock);return r.of(e)});say(D,'lock',{l:D.lock})}
  if(b==='bellek'&&D.best){const e=copy(D.best);D.best=null;const f=[0,1,2,3].filter(i=>!D.q[i]);if(f.length){say(D,'rule');put(D,chance(D,r=>r.of(f)),Object.assign(e,{h:(e.h||0)-1}))}}
  if(b==='dizge'&&T%3===0){say(D,'rule');for(const w of['me','foe'])D[w].forEach((c,i)=>{if(!c||c.p===c.h)return;const p=c.p;c.p=c.h;c.h=p;c.m=Math.max(p,1);if(c.h<=0)fall(D,w,i);else say(D,'stat',{c:snap(c)})})}
  if(b==='mureettip'&&T%2===0){const k=strongest('me'),q=strongest('foe');if(k>=0&&D.me[k].s.length){const c=D.me[k],s=c.s.shift();say(D,'rule');say(D,'stat',{c:snap(c)});if(q>=0&&!row[q].s.includes(s)){row[q].s.push(s);if(s==='kabuk')row[q].sh=1;say(D,'stat',{c:snap(row[q])})}}}
  if(b==='sansur'){D.hand.forEach(c=>delete c.black);if(D.hand.length>1){const c=chance(D,r=>r.of(D.hand));c.black=1;say(D,'black',{u:c.u})}}}
function endTurn(D){if(D.over)return;D.ev=D.ev||[];const back0=D.phase;say(D,'end');strikes(D,'me');if(verdict(D))return;
  if(D.phase===back0){settle(D,'me');if(verdict(D))return}
  if(D.phase===back0){say(D,'foe');age(D,'foe');for(let i=0;i<4;i++)if(D.q[i]&&!D.foe[i]){const c=D.q[i];D.q[i]=null;land(D,'foe',i,c)}
    strikes(D,'foe');D.halt=0;if(verdict(D))return;settle(D,'foe');if(verdict(D))return;queue(D)}
  D.turn++;rule(D);if(verdict(D))return;age(D,'me');
  if(D.mode==='volt'){D.max=Math.min(6,D.max+1);D.res=Math.max(D.res>D.max?D.max:0,D.max);say(D,'res')}
  if(D.mode==='ink'){D.res=Math.min(9,D.res+2);say(D,'res');const p=D.press,c=D.me[p.l];say(D,'press',{l:p.l,on:!!c});if(c&&!c.e.pale&&!['harf','cit','kuyrukk','yumurta'].includes(c.e.id))toHand(D,Object.assign(copy(c.e),{pale:1,h:(c.e.h||0)-1}));if(p.l+p.d<0||p.l+p.d>3)p.d=-p.d;p.l+=p.d}
  D.drew=false;if(!D.deck.length&&!D.side){D.tired++;say(D,'tired');weigh(D,'foe',D.tired);if(verdict(D))return}say(D,'you')}
/** A thing from the table's edge. [l] is the lane it is aimed at. */
function use(D,i,l){const k=D.items[i];if(!k||D.over)return false;if(AIMED[k]===1&&!D.foe[l])return false;if(AIMED[k]===2&&!D.me[l])return false;D.items.splice(i,1);say(D,'item',{id:k,l});
  if(k==='dirhem')weigh(D,'me',1);if(k==='makas')fall(D,'foe',l);if(k==='sapan')hit(D,'foe',l,2);if(k==='kav'){D.side+=2;takeSide(D);takeSide(D)}if(k==='kum')D.halt=1;
  if(k==='ekmek')D.me.forEach(c=>{if(c){c.h+=2;c.m=Math.max(c.m,c.h);say(D,'heal',{c:snap(c)})}});if(k==='supurge')for(let j=0;j<4;j++)if(D.q[j]){const u=D.q[j].u;D.q[j]=null;say(D,'die',{who:'q',l:j,u,quiet:1})}
  if(k==='kulluk')gain(D,'me',5);if(k==='muska'){const c=D.me[l];for(const s of['kabuk','kanat'])if(!has(c,s))c.s.push(s);c.sh=1;say(D,'stat',{c:snap(c)})}verdict(D);return true}
/** What the host brings: a list of cards for every turn. [L] is how hard, 1 to 30 and beyond. */
function makePlan(r,L,pool,top,len=16){const plan=[],ids=pool.map(id=>[id,worth(facts({id}))]).sort((a,b)=>a[1]-b[1]);let c=6+L*.42;const rate=3.4+L*.32;let saw=0;
  for(let i=0;i<len;i++){const now=[];let n=0;while(n<2){let can=ids.filter(q=>q[1]<=c+.6);if(!can.length||r()<.12)break;const q=r()<.55?can[can.length-1]:r.of(can);now.push({id:q[0]});c-=Math.max(1.6,q[1]);n++;if(c<2)break}
    if(top&&i>=3&&i%4===3&&(!saw||L>12)){now.push({id:top});saw++;c-=2}c=Math.min(c+rate*(i>7?1.35:1),9+L*.55);plan.push(now)}
  if(!plan[0].length)plan[0].push({id:ids[0][0]});return plan}
if(typeof module!=='undefined')module.exports=1;
