/* Coal & Bone: what is kept between blows. The store, the men, what is known, what is built, what comes next. */
'use strict';
let G=null,P={};
const SAVEV=1;
function newGame(seed,diff){seed=seed>>>0||(Math.random()*4e9>>>0);W=makeWorld(seed);
  G={v:SAVEV,seed,diff:diff??1,night:1,tod:0,phase:'day',coin:30,inv:{},seen:{},mined:{},made:{pick1:1,lamp1:1,bag1:1,boot1:1},stock:{flintknife:1,sling:1,leather:1,stoneshell:6,cracker:2},kit:{pick:'pick1',lamp:'lamp1',bag:'bag1',boot:'boot1'},
    men:[],mid:1,wait:0,b:{head:1,wall:1,forge:1,hut:1,lift:1,clinic:0,cabin:0,yard:0,mortar:0,kitchen:0,lab:0},tw:[null,null,null,null,null,null],st:0,hpL:0,hpR:0,core:0,
    m:{x:MID*TS+8,y:4*TS-2+8,hp:100,bag:{},f:1},work:[],goal:0,rel:{},seals:0,fl:{},said:{},stats:{blocks:0,kills:0,shells:0,freed:0,meals:0,chests:0,lost:0,time:0,deep:0,nights:0,crit:0},done:{},hop:[],use:'cracker',sh:'stoneshell',meal:null,order:null,offer:[],grave:null,look:{h:0,c:0,s:0},ng:0,bosses:0,log:[]};
  for(let i=0;i<3;i++)hire(1,i===2?1:i?1:-1);G.men[0].wep='flintknife';G.stock.flintknife=0;G.men[1].wep='sling';G.stock.sling=0;G.men[0].q='steady';
  W.shaft=0;cutShaft(CAMP.lift.v[0]+2);tally();mendAll();newDay();G.tod=11;return G}
/* ---- what is known ---- */
const labK=()=>1-.11*CAMP.lab.v[G.b.lab];
const needFor=(e,i)=>Math.round(masterAt(e,i)*labK());
function stepOf(i){const n=G.mined[i]||0,e=EL[i];return n>=needFor(e,2)?3:n>=needFor(e,1)?2:n>=needFor(e,0)?1:0}
/** Adds up everything that helps for good: what is known, relics, the meal of the night. */
function tally(){P={};const add=(k,v)=>{P[k]=(P[k]||0)+v};for(const e of EL){const s=stepOf(e.i);if(s)add(e.p,e.v*s)}for(const r of RELIC)if(G.rel[r.k])add(r.p,r.v);if(G.meal){const m=MK[G.meal];add(m.w==='regen'?'mealregen':m.w,m.v*100)}if(G.ng)add('all',G.ng*10);for(const k in FUND)if(fundL(k))add(FUND[k].p,FUND[k].v*fundL(k));return P}
/* ---- coin alone ---- */
const fundL=k=>G.fund&&G.fund[k]||0,fundCoin=k=>Math.round(900*Math.pow(1.55,fundL(k))/50)*50,fundOpen=()=>G.b.head>=5||G.fund;
function fund(k){if(!FUND[k]||!fundOpen()||fundL(k)>=FUNDMAX||G.coin<fundCoin(k))return false;G.coin-=fundCoin(k);G.fund=G.fund||{};G.fund[k]=fundL(k)+1;tally();tell('built',k);return true}
const pc=k=>1+((P[k]||0)+(P.all||0))/100;
const harm=k=>1+((P[k]||0)+(P.dmg||0)+(P.all||0))/100;
/* ---- the digger ---- */
const kit=k=>MK[G.kit[k]];
const bagMax=()=>kit('bag').v+(P.bag||0),bagN=()=>{let n=0;for(const k in G.m.bag)n+=G.m.bag[k];return n};
const hpMax=()=>100+(P.hp||0)+G.bosses*6;
const has=k=>!!G.made[k];
/* ---- the store ---- */
const hv=i=>G.inv[i]||0,can=c=>c.every(([i,n])=>hv(i)>=n),pay=c=>c.forEach(([i,n])=>{G.inv[i]-=n}),give=(i,n)=>{G.inv[i]=(G.inv[i]||0)+n;if(!G.seen[i])see(i)};
function see(i){if(G.seen[i])return;G.seen[i]=G.night;tell('seen',i)}
const price=i=>{const e=EL[i];return Math.max(1,Math.round(Math.pow(1.5,e.t-1)*(1+9/e.f)*(1+.12*G.b.lab)))};
function sell(i,n){n=Math.min(n,hv(i));if(n<=0)return 0;G.inv[i]-=n;const c=Math.round(n*price(i)*pc('coin'));G.coin+=c;tell('coin',c);return c}
/** Empties the bag into the store. */
function unload(){let n=0;for(const k in G.m.bag){const q=G.m.bag[k];if(!q)continue;n+=q;G.inv[k]=(G.inv[k]||0)+q}if(n){G.m.bag={};tell('unload',n);checkGoal()}return n}
/* ---- making ---- */
const known=m=>m.s<=CAMP.forge.v[G.b.forge-1];
/** Shown once every part of it has been seen, or one step ahead of the forge. */
const shown=m=>m.cs.length&&(m.cs.filter(([i])=>G.seen[i]).length>=Math.min(m.cs.length,Math.max(1,m.cs.length-1)));
const once=m=>m.g==='pick'||m.g==='lamp'||m.g==='bag'||m.g==='boot'||m.g==='suit';
function craft(k){const m=MK[k];if(!m||!known(m)||!can(m.cs)||once(m)&&G.made[k])return false;if(m.g==='meal'&&!G.b.kitchen)return false;pay(m.cs);G.made[k]=(G.made[k]||0)+1;
  if(once(m)){if(m.g!=='suit'&&MK[G.kit[m.g]].v<m.v)G.kit[m.g]=k}else{G.stock[k]=(G.stock[k]||0)+(m.many||1);if(m.g==='bomb'&&!(G.stock[G.use]>0))G.use=k;if(m.g==='shell'&&!(G.stock[G.sh]>0))G.sh=k}
  tell('made',k);checkGoal();return true}
/** Sold back for half. */
function melt(k){const m=MK[k];if(!(G.stock[k]>0)||once(m))return false;G.stock[k]--;for(const[i,n]of m.cs)G.inv[i]=(G.inv[i]||0)+Math.floor(n/2/(m.many||1));tell('melt',k);return true}
function serve(k){const m=MK[k];if(!m||m.g!=='meal'||!(G.stock[k]>0)||G.meal)return false;G.stock[k]--;G.meal=k;G.stats.meals++;tally();tell('meal',k);checkGoal();return true}
/* ---- building ---- */
const bMax=k=>CAMP[k].cs.length+(CAMP[k].v.length>CAMP[k].cs.length&&['head','wall','forge','hut','lift'].includes(k)?1:0);
const bCoin=k=>{const l=G.b[k];return Math.round(16*Math.pow(1.95,l)*(k==='head'||k==='forge'?1.15:1))};
const bNext=k=>{const l=G.b[k],first=['head','wall','forge','hut','lift'].includes(k)?l-1:l;return CAMP[k].cs[first]||null};
/** The headframe leads: nothing stands more than one step above it. */
const bCap=k=>k==='head'||k==='lift'||G.b[k]<=G.b.head;
const canB=k=>{const c=bNext(k);return!!c&&can(c)&&G.coin>=bCoin(k)&&bCap(k)};
function build(k){if(!canB(k))return false;pay(bNext(k));G.coin-=bCoin(k);G.b[k]++;if(k==='lift')cutShaft(CAMP.lift.v[G.b.lift-1]+2);if(k==='wall'){G.hpL=wallMax();G.hpR=wallMax()}if(k==='head')G.core=coreMax();tally();tell('built',k);checkGoal();return true}
const wallMax=()=>CAMP.wall.v[G.b.wall-1]*pc('wall'),coreMax=()=>CAMP.head.v[G.b.head-1]*pc('wall');
function mendAll(){G.hpL=G.hpR=wallMax();G.core=coreMax()}
const twSlots=()=>CAMP.yard.v[G.b.yard];
const twCost=(k,l)=>TOW[k].cs.map(([i,n])=>[i,Math.round(n*(1+l*.75))]),twCoin=(k,l)=>Math.round(40*Math.pow(1.62,TOW[k].s-1)*(1+l));
function raise(i,k){if(i>=twSlots()||G.tw[i])return false;const q=TOW[k];if(q.s>G.b.forge||!can(q.cs)||G.coin<twCoin(k,0))return false;pay(q.cs);G.coin-=twCoin(k,0);G.tw[i]={k,l:1};tell('built','tower');checkGoal();return true}
function twUp(i){const q=G.tw[i];if(!q||q.l>=5)return false;const c=twCost(q.k,q.l);if(!can(c)||G.coin<twCoin(q.k,q.l))return false;pay(c);G.coin-=twCoin(q.k,q.l);q.l++;tell('built','tower');return true}
function twDown(i){const q=G.tw[i];if(!q)return false;for(const[e,n]of TOW[q.k].cs)G.inv[e]=(G.inv[e]||0)+Math.floor(n*.6);G.tw[i]=null;return true}
/* ---- the men ---- */
const beds=()=>CAMP.hut.v[G.b.hut-1];
const hireCoin=()=>Math.round(30*Math.pow(1.55,Math.max(0,G.men.length-3)));
function hire(free,side){if(G.men.length>=beds())return null;if(!free){if(G.coin<hireCoin())return null;G.coin-=hireCoin()}const used=new Set(G.men.map(m=>m.n)),names=NAMES.map((_,i)=>i).filter(i=>!used.has(i)),L=G.men.filter(m=>m.side<0).length;
  const m={id:G.mid++,n:pick(names.length?names:[0]),lk:ri(0,9999),lv:Math.max(1,free===2?Math.floor(G.night*.28):1),xp:0,hp:1,wep:null,arm:null,cha:null,side:side||(L*2<=G.men.length?-1:1),q:pick(Object.keys(QUIRK)),out:0,k:0};
  m.hp=manHp(m);m.x=m.side*18;m.y=0;m.cd=0;m.an=rnd()*9;m.act='idle';G.men.push(m);tell('hired',m);checkGoal();return m}
function dismiss(id){const i=G.men.findIndex(m=>m.id===id);if(i<0||G.men.length<2)return false;strip(G.men[i]);G.men.splice(i,1);return true}
function strip(m){for(const k of['wep','arm','cha'])if(m[k]){G.stock[m[k]]=(G.stock[m[k]]||0)+1;m[k]=null}}
function wear(m,k){const q=MK[k];if(!q||!(G.stock[k]>0))return false;const s=q.g;if(!['wep','arm','cha'].includes(s))return false;if(m[s])G.stock[m[s]]=(G.stock[m[s]]||0)+1;m[s]=k;G.stock[k]--;m.hp=Math.min(manHp(m),Math.max(m.hp,m.out>0?1:m.hp));if(G.phase==='day'&&!(m.out>0))m.hp=manHp(m);tell('wear',k);checkGoal();return true}
function bare(m,s){if(!m[s])return;G.stock[m[s]]=(G.stock[m[s]]||0)+1;m[s]=null}
const wepOf=m=>m.wep?MK[m.wep]:null,clsOf=m=>m.wep?CLS[MK[m.wep].cls]:CLS.fist;
const qk=(m,w)=>m.q&&QUIRK[m.q][1]===w?QUIRK[m.q][2]:0,ch=(m,w)=>m.cha&&MK[m.cha].w===w?MK[m.cha].v:0;
function manHp(m){return Math.round((40+m.lv*7+(m.arm?MK[m.arm].hp:0))*clsOf(m).hp*(1+qk(m,'hp')+ch(m,'hp'))*pc('menhp')*(G&&G.meal&&MK[G.meal].w==='hp'?1+MK[G.meal].v:1))}
function manDmg(m){const w=wepOf(m);return(w?wepDmg(w):CLS.fist.d)*(1+(m.lv-1)*.055)*(1+qk(m,'dmg')+ch(m,'dmg'))}
const manRate=m=>clsOf(m).r/((1+qk(m,'speed')+ch(m,'speed')+(wepOf(m)&&wepOf(m).x==='fast'?.3:0))*pc('speed'));
const manDef=m=>Math.min(.75,((m.arm?MK[m.arm].df:0))*(1+((P.armor||0)+(P.all||0))/100*1.4)+(m.wep&&MK[m.wep].cls==='shield'?.18:0));
const xpFor=l=>Math.round(14*Math.pow(1.3,l-1));
/** A number to sort by: how good he is now. */
const manPow=m=>Math.round(manDmg(m)/manRate(m)*(clsOf(m).pl||1)*2+manHp(m)*.5/(1-manDef(m)));
/** Puts the best of the store on everyone. */
function armAll(){const sc={wep:k=>wepDmg(MK[k])/CLS[MK[k].cls].d*100+(MK[k].cls==='medic'||MK[k].cls==='flag'||MK[k].cls==='wrench'?-30:0),arm:k=>MK[k].hp*(1+MK[k].df),cha:k=>MK[k].s*10+MK[k].v};let n=0;
  for(const s of['wep','arm','cha']){for(const m of[...G.men].sort((a,b)=>b.lv-a.lv)){const own=m[s]?sc[s](m[s]):-99;let b=null,v=own*1.02;for(const k in G.stock)if(G.stock[k]>0&&MK[k]&&MK[k].g===s){const q=sc[s](k);if(q>v){v=q;b=k}}if(b&&wear(m,b))n++}}return n}
/* ---- hired diggers ---- */
const workMax=()=>CAMP.cabin.v[G.b.cabin],workCoin=()=>Math.round(60*Math.pow(2.1,G.work.length));
const workRate=i=>{const e=EL[i];return(2+e.f*.36)*(1+.12*G.b.cabin)*(1+(P.dig||0)/200)};
const workOk=i=>G.seen[i]&&BIO[EL[i].b[0]].a<=CAMP.lift.v[G.b.lift-1]+14;
function addWork(i){if(G.work.length>=workMax()||G.coin<workCoin()||!workOk(i))return false;G.coin-=workCoin();G.work.push({e:i,a:0});tell('hired',null);return true}
/* ---- the trader of the day, and what he asks for ---- */
function newDay(){const L=EL.filter(e=>G.seen[e.i]||e.t<=Math.max(1,G.b.forge));G.offer=[];for(let i=0;i<4&&L.length;i++){const e=L.splice(ri(0,L.length-1),1)[0];G.offer.push({e:e.i,n:clamp(Math.round(e.f*.8),4,12),c:Math.round(price(e.i)*clamp(Math.round(e.f*.8),4,12)*3.2)})}
  const S=Object.keys(G.seen).map(Number).filter(i=>workOk(i));if(S.length){const e=EL[pick(S)],n=clamp(Math.round(e.f*rr(1.6,2.6)),8,40);G.order={e:e.i,n,c:Math.round(price(e.i)*n*3),done:0}}}
function buyOffer(i){const o=G.offer[i];if(!o||G.coin<o.c)return false;G.coin-=o.c;give(o.e,o.n);G.offer.splice(i,1);tell('coin',-o.c);return true}
function fillOrder(){const o=G.order;if(!o||o.done||hv(o.e)<o.n)return false;G.inv[o.e]-=o.n;const c=Math.round(o.c*pc('coin'));G.coin+=c;o.done=1;tell('coin',c);return true}
/* ---- what to do next ---- */
function met(q){switch(q[0]){case'el':return(G.mined[q[1]]||0)>=q[2];case'made':return q.slice(1).every(k=>G.made[k]||G.stock[k]>0);case'armed':return G.men.filter(m=>m.wep).length>=q[1]+(q[1]===1?2:0)||q[1]===1&&G.fl.gave;case'night':return G.night>=q[1];case'b':return G.b[q[1]]>=q[2];case'seen':return Object.keys(G.seen).length>=q[1];
    case'tower':return G.tw.filter(Boolean).length>=q[1];case'boss':return G.bosses>=q[1];case'stat':return G.stats[q[1]]>=q[2];case'bio':return!!G.said['b_'+q[1]];case'master':return EL.filter(e=>stepOf(e.i)).length>=q[1];case'men':return G.men.length>=q[1];case'relics':return Object.keys(G.rel).length>=q[1];case'seals':return G.seals>=q[1];case'flag':return!!G.fl[q[1]]}return false}
/** How far along: [now, wanted] */
function far(q){const c=Object.keys;switch(q[0]){case'el':return[G.mined[q[1]]||0,q[2]];case'armed':return[G.men.filter(m=>m.wep).length,q[1]===1?3:q[1]];case'night':return[G.night,q[1]];case'b':return[G.b[q[1]],q[2]];case'seen':return[c(G.seen).length,q[1]];case'tower':return[G.tw.filter(Boolean).length,q[1]];case'boss':return[G.bosses,q[1]];case'stat':return[G.stats[q[1]],q[2]];case'master':return[EL.filter(e=>stepOf(e.i)).length,q[1]];case'men':return[G.men.length,q[1]];case'relics':return[c(G.rel).length,q[1]];case'seals':return[G.seals,q[1]]}return[met(q)?1:0,1]}
/** Four goals stand open at a time; a goal once met is paid at once. */
function open4(){const r=[];for(let i=0;i<GOALS.length&&r.length<4;i++)if(!G.done[i])r.push(i);return r}
function checkGoal(){for(let p=0;p<8;p++){let any=0;for(const i of open4())if(met(GOALS[i].q)){G.done[i]=1;any=1;for(const[e,n]of GOALS[i].r)give(e,n);G.coin+=GOALS[i].c;tell('goal',i)}if(!any)return}}
function say(k){if(G.said[k]||!SAY[k])return;G.said[k]=1;G.log.push(k);tell('say',k)}
