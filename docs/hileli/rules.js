'use strict';
// Loaded Dice: the rules, without a picture. The run S is plain data (it is the save); the screen and the test bots drive it with the same calls.
const r2=v=>Math.round(v*100)/100,clone=o=>JSON.parse(JSON.stringify(o));
const num=v=>{const s=String(r2(v));return TR?s.replace('.',','):s};
// ---------- chance: every stream of luck is its own row of numbers from the seed, so the same seed gives the same shop whatever was thrown
const strH=(()=>{const m=new Map();return s=>{let h=m.get(s);if(h!==undefined)return h;h=2166136261;for(let i=0;i<s.length;i++)h=Math.imul(h^s.charCodeAt(i),16777619);if(m.size<4000)m.set(s,h>>>0);return h>>>0}})();
const mix=(a,b,c)=>{let h=Math.imul(a^Math.imul(b,2654435761),1597334677)^Math.imul(c+1,3812015801);h^=h>>>15;h=Math.imul(h,2246822519);h^=h>>>13;h=Math.imul(h,3266489917);return((h^h>>>16)>>>0)/4294967296};
function rnd(S,k){const n=S.rc[k]=(S.rc[k]||0)+1;return mix(strH(S.seed),strH(k),n)}
const chance=(S,p)=>rnd(S,'luck')<(S.boxes.some(b=>BOX[b.k].flag==='luck'&&!b.off)?2*p:p);
const pickOf=(S,k,l)=>l[rnd(S,k)*l.length|0];
const newSeed=()=>{const a='ABCDEFGHJKLMNPRSTUVYZ23456789';let s='';for(let i=0;i<7;i++)s+=a[Math.random()*a.length|0];return s};
let onNote=null;const note=(S,k,n)=>{S.st[k]=(S.st[k]||0)+n;if(onNote)onNote(k,n)};
// ---------- what the run may use
const LOCK={have:null};// a set of 'box:x' that are still locked, given by the screen; the bots play with everything
const open_=(t_,k)=>!LOCK.have||!LOCK.have.has(t_+':'+k);
const live=b=>!b.off&&!b.out;
const hasFlag=(S,f)=>S.boxes.some(b=>live(b)&&(BOX[b.k].flag===f||srcOf(S.boxes,b)&&BOX[srcOf(S.boxes,b).k].flag===f));
/** The box a copying box stands for, or null. */
function srcOf(l,b){let q=b,n=0;while(q&&BOX[q.k].copy&&n++<9){const i=l.indexOf(q);q=BOX[q.k].copy(l,i)}return q&&q!==b&&!BOX[q.k].copy?q:null}
const dare=S=>S.dare?DARE[S.dare]:null,bd=S=>BOARD[S.board];
const flagD=(S,f)=>!!(S.dare&&DARE[S.dare].flag===f)||bd(S).flag===f;
function mods(S,k){let n=0;for(const r of S.rights)if(RIGHT[r].mod&&RIGHT[r].mod[k])n+=RIGHT[r].mod[k];for(const b of S.boxes)if(live(b)){const q=BOX[b.k].copy?srcOf(S.boxes,b):b;if(q){const m=BOX[q.k].mod;if(m&&m[k])n+=m[k]}}return n}
const slots=S=>Math.max(0,S.base.slot+mods(S,'slot')+S.boxes.filter(b=>b.ed==='night').length);
const tray=S=>S.base.tray+mods(S,'tray');
const debt=S=>-mods(S,'debt');
const right=(S,k)=>S.rights.includes(k);
const bossIs=(S,k)=>!!(S.T&&S.T.boss===k&&!S.T.mute&&!hasFlag(S,'norule'));
const bestFig=S=>{let b='gate',n=-1;for(const f of FIGS)if(f.k!=='step'&&(S.fc[f.k]||0)>n){n=S.fc[f.k]||0;b=f.k}return b};
// ---------- the target of a table
const BASE=[[1000,4000,10000,20000,37000,66000,120000,220000],[1000,4200,11200,23500,45000,82000,152000,285000],[1000,4400,12200,26500,53000,100000,190000,360000]];
function baseOf(S,night){const l=BASE[S.tea>=5?2:S.tea>=2?1:0];if(night<9)return l[Math.max(0,night-1)];let v=l[7],g=2.2;for(let i=9;i<=night;i++){v*=g;g*=1.18}return v}
const nice=v=>{if(v<1000)return Math.round(v/10)*10;const p=10**(Math.floor(Math.log10(v))-2);return Math.round(v/p)*p};
function target(S,table,boss){const x=table===0?1:table===1?1.5:KEEP[boss].x*(right(S,'word2')?.9:1);return nice(baseOf(S,S.night)*x*(bd(S).tx||1)*(dare(S)&&dare(S).tx||1))}
// ---------- a new run
function newRun(o={}){
  const b=BOARD[o.board||'ceviz'],d=o.dare?DARE[o.dare]:null;
  const S={v:1,seed:o.seed||newSeed(),board:d&&d.board||o.board||'ceviz',tea:o.tea||0,dare:o.dare||null,daily:o.daily||null,rc:{},nid:1,night:1,table:0,phase:'pick',coins:4+(b.coins||0)+(d&&d.coins||0),
    base:{roll:4,rer:3,slot:5,tray:2},dice:[],men:[],boxes:[],items:[],rights:[],lv:{},fc:{},st:{},next:{},keep:null,past:[],T:null,shop:null,pack:null,won:0,free:0,best:0,log:[]};
  for(const q of[b.base,d&&d.base])if(q)for(const k in q)S.base[k]+=q[k];S.base.slot=Math.max(0,S.base.slot);S.base.rer=Math.max(0,S.base.rer);if(S.tea>=4)S.base.rer=Math.max(0,S.base.rer-1);
  for(const f of FIGS)S.lv[f.k]=1+(d&&d.lvall||0);if(b.lv)Object.assign(S.lv,b.lv);
  for(const k of(d&&d.dice)||b.dice||['plain','plain','plain'])S.dice.push({k,id:S.nid++});
  const nm=(d&&d.men)||b.men||15;for(let i=0;i<nm;i++)S.men.push({m:d&&d.mats||null,e:null,s:null,id:S.nid++});
  const works=b.works||0;for(let i=0;i<works;i++)S.men[i].m=pickOf(S,'men',MANS);
  const rd=(d&&d.rdice)||b.rdice||0;if(d&&d.rdice)S.dice=[];for(let i=0;i<rd;i++){const q={k:rndDie(S),id:S.nid++};if(d&&d.rdice)S.dice.push(q);else S.dice[i]=q}
  if(b.rights)S.rights.push(...b.rights);if(b.items)for(let i=0;i<b.items;i++)gain(S,{t:'cup',k:rndCup(S)});if(b.darks)gain(S,{t:'trick',k:pickOf(S,'item',DARK.filter(k=>k!=='soul'))});
  if(d&&d.boxes)for(const k of d.boxes)addBox(S,k,1);if(d&&d.rare){const k=rndBox(S,2);addBox(S,k,1)}
  newNight(S);return S}
function newNight(S){S.table=0;S.keep=rndKeep(S);S.swapped=0;S.posk=[0,1,2].map(()=>rndPos(S));S.favs=[rndFav(S),rndFav(S)];S.phase='pick'}
const rndFav=S=>pickOf(S,'fav',FAVS);
function rndPos(S){const l=(dare(S)&&dare(S).pos)||bd(S).pos||(S.night===1&&S.table===0?['mid','cross','ambush','bridge','race','siege','climb','front','home']:POSK);return pickOf(S,'pos',l)}
function rndKeep(S){const last=S.night%8===0;let l=(last?LASTS:KEEPS.filter(k=>KEEP[k].min<=S.night)).filter(k=>!S.past.includes(k)&&k!==S.keep);if(!l.length){S.past=S.past.filter(k=>(KEEP[k].min===9)!==last);l=(last?LASTS:KEEPS).filter(k=>k!==S.keep)}return pickOf(S,'keep',l)}
// ---------- random things. Rarity 0..3; a box you own does not come again
function rndBox(S,r){if(r===undefined){const x=rnd(S,'box');r=x<.66?0:x<.93?1:2}if(flagD(S,'onlycommon'))r=0;
  for(let q=r;q>=0;q--){const l=BOXES.filter(k=>BOX[k].r===q&&open_('box',k)&&!S.boxes.some(b=>b.k===k)&&!(S.shop&&S.shop.items.some(i=>i&&i.t==='box'&&i.k===k))&&!(S.pack&&S.pack.cards.some(i=>i.k===k)));if(l.length)return pickOf(S,'box',l);if(r===3)break}
  return BOXES.find(k=>BOX[k].r<3&&!S.boxes.some(b=>b.k===k))||null}
const rndEd=(S,m=1)=>{const x=rnd(S,'ed'),q=m*(right(S,'shine')?2:1);return x<.003*q?'night':x<.012*q?'opal':x<.032*q?'hot':x<.07*q?'gilt':null};
const rndCup=S=>pickOf(S,'cup',FIGS.filter(f=>(f.k!=='shut'&&f.k!=='reap'&&f.k!=='alike')||S.fc[f.k]).map(f=>f.k));
const rndTrick=(S,no)=>pickOf(S,'trick',TRICKS.filter(k=>k!==no&&!S.items.some(i=>i.k===k)&&open_('trick',k)));
const rndDark=S=>rnd(S,'dark')<.06?'soul':pickOf(S,'dark',DARK.filter(k=>k!=='soul'&&open_('trick',k)));
const rndDie=S=>{const x=rnd(S,'die');let r=x<.5?0:x<.88?1:2,l=[];for(;r>=0&&!l.length;r--)l=DICE.filter(k=>k!=='plain'&&DIE[k].r===r&&open_('die',k));if(!l.length)l=DICE.filter(k=>k!=='plain');return pickOf(S,'die',l)};
const rndMan=S=>{const m={m:rnd(S,'man')<.85?pickOf(S,'man',MANS):null,e:null,s:null};const x=rnd(S,'man');if(x<.05)m.e='opal';else if(x<.12)m.e='hot';else if(x<.2)m.e='gilt';else if(x<.25)m.e='night';if(!m.m||rnd(S,'man')<.25)m.s=pickOf(S,'man',SEALS);return m};
function addBox(S,k,force){const b={k,id:S.nid++,ed:null};const d=BOX[k];if(d.init!==undefined)b.n=d.init;
  if(!force){b.ed=rndEd(S);const x=rnd(S,'stick');if(S.tea>=3&&x<.2)b.stick=1;else if(S.tea>=6&&x<.4&&!d.init)b.damp=5;else if(S.tea>=7&&x<.6)b.rent=1}if(flagD(S,'alldamp'))b.damp=6;
  S.boxes.push(b);note(S,'boxgot',1);seen(S,'box',k);return b}
let onSeen=null;const seen=(S,t_,k)=>{if(onSeen)onSeen(t_,k)};
/** Puts a cup or trick in a pocket, if there is one free. */
function gain(S,it){if(!it.k||S.items.length>=tray(S))return false;S.items.push(it);seen(S,it.t,it.k);return true}
const boxCost=(S,k,ed)=>price(S,BOX[k].c+(ed?EDS[ed].c:0));
const price=(S,c)=>Math.max(1,Math.round(c*(right(S,'off2')?.5:right(S,'off')?.75:1)));
const sellOf=(S,b)=>Math.max(1,Math.floor((BOX[b.k].c+(b.ed?EDS[b.ed].c:0))*(right(S,'off2')?.5:right(S,'off')?.75:1)/2))+(b.sell||0);
// ---------- a table
const nDice=S=>S.dice.length+mods(S,'dice');
function startTable(S){
  const boss=S.table===2?S.keep:null,men=S.men.length,T=S.T={boss,mute:0,target:target(S,S.table,S.keep),score:0,turn:0,rolls:0,rer:0,rused:0,hits:0,hurt:0,pos:new Array(men).fill(0),own:new Array(26).fill(0),kp:new Array(26).fill(0),kbar:0,koff:0,dice:[],plays:0,bonus:null,moves:[],undo:[],kd:[],once:{},dmem:{},xd:[],place:S.posk[S.table]};
  for(let i=0;i<mods(S,'dice');i++)T.xd.push({k:'plain',id:-1-i});
  T.rolls=Math.max(1,S.base.roll+mods(S,'roll')+(S.next.roll||0)-(boss==='short'?1:0));if(boss==='zend')T.rolls=Math.min(3,T.rolls);T.rer=boss==='norer'?0:Math.max(0,S.base.rer+mods(S,'rer')+(S.next.rer||0));S.next.roll=S.next.rer=0;
  const p=POS[S.posk[S.table]],spots=[];for(const k in p[1])for(let i=0;i<p[1][k];i++)spots.push(+k);
  while(spots.length>men)spots.splice(rnd(S,'deal')*spots.length|0,1);while(spots.length<men)spots.push(6);
  // which checker stands where is dealt every time
  const o=spots.slice();for(let i=o.length-1;i>0;i--){const j=rnd(S,'deal')*(i+1)|0;[o[i],o[j]]=[o[j],o[i]]}
  o.forEach((v,i)=>T.pos[i]=v);let k=0;for(const q in p[2])for(let i=0;i<p[2][q];i++){T.kp[+q]++;k++}
  while(k>men){const l=[];T.kp.forEach((c,i)=>{if(c>1)l.push(i)});if(!l.length)break;T.kp[l[rnd(S,'deal')*l.length|0]]--;k--}
  // a small shake, so that no two tables are quite the same
  for(let n=0;n<3;n++){const a=1+(rnd(S,'deal')*22|0),b=a+1+(rnd(S,'deal')*3|0);if(b<25&&T.kp[a]&&!o.includes(b)&&(T.kp[a]!==2)){T.kp[a]--;T.kp[b]++}}
  const bar=(flagD(S,'barstart')?3:0)+(boss==='zthief'?2:0);if(bar){const l=T.pos.map((v,i)=>[v,i]).sort((a,b)=>b[0]-a[0]).slice(0,bar);for(const q of l)T.pos[q[1]]=25}
  count(S);S.phase='play';for(const b of S.boxes.slice())if(S.boxes.includes(b))hook(S,b,'start');throwDice(S)}
/** A moment of the run for one box, copies included. */
function hook(S,b,h,x){if(!live(b))return 0;const q=BOX[b.k].copy?srcOf(S.boxes,b):b;if(!q)return 0;const f=BOX[q.k][h];if(!f)return 0;if(q!==b&&h!=='start'&&h!=='won')return 0;return f(S,q===b?b:q,x)||0}
const wt=(S,i)=>S.men[i].m==='twin'&&!bossIs(S,'plain')?2:1;
function count(S){const T=S.T;T.own.fill(0);for(let i=0;i<T.pos.length;i++)if(T.pos[i]>=0)T.own[T.pos[i]]+=T.pos[i]>0&&T.pos[i]<25?wt(S,i):1}
const allDice=S=>S.dice.concat(S.T.xd);
const faceOf=(S,q,d)=>{const f=DIE[q.k].f;return f[rnd(S,'throw')*6|0]};
function settle(S){const T=S.T,l=T.dice,q=allDice(S);if(hasFlag(S,'six'))l.forEach((d,j)=>{if(d.f===1&&!DIE[q[j].k].late)d.f=6});l.forEach((d,j)=>{const D=DIE[q[j].k];if(D.late)d.f=D.late(l.map((e,i)=>DIE[q[i].k].late&&i!==j&&i!==0?{f:0}:e),j)||1})}
function throwDice(S){const T=S.T;T.turn++;T.rolls--;T.plays=0;T.bonus=null;T.moves=[];T.undo=[];const old=T.dice;T.dice=allDice(S).map((q,j)=>{const D=DIE[q.k];let f;if(D.ice&&old[j]&&old[j].f)f=old[j].f;else if(D.seq){q.c=((q.c||0)%6)+1;f=7-q.c}else f=faceOf(S,q);return{f,u:0}});settle(S);
  if(bossIs(S,'take')&&T.dice.length>2){let b=0;T.dice.forEach((d,i)=>{if(d.f>T.dice[b].f)b=i});T.dice[b].gone=1;T.dice[b].u=1}
  if(bossIs(S,'hide')&&T.dice.length>2)T.dice[rnd(S,'boss')*T.dice.length|0].hid=1;
  const nk=bossIs(S,'zthief')?3:bossIs(S,'quick')||flagD(S,'kfast')?2:1;T.kd=[];for(let i=0;i<nk;i++)T.kd.push(1+(rnd(S,'kd')*6|0));T.kdark=bossIs(S,'dark')||flagD(S,'alldark')?1:0;
  for(const b of S.boxes)b.off=0;if(S.boxes.length){if(bossIs(S,'left'))S.boxes[0].off=1;const n=bossIs(S,'mute')?1:bossIs(S,'zmute')?2:0;for(let i=0;i<n;i++){const l=S.boxes.filter(b=>!b.off);if(l.length)pickOf(S,'boss',l).off=1}}
  T.lockp=0;if(bossIs(S,'lock')){let b=1;for(let p=1;p<25;p++)if(T.own[p]>=T.own[b])b=p;if(T.own[b]>1)T.lockp=b}
  note(S,'throw',1)}
function reroll(S,l){const T=S.T;l=l.filter(j=>T.dice[j]&&!T.dice[j].u&&!T.dice[j].gone);if(!l.length||T.rer<1||T.moves.length)return false;const q=allDice(S);T.rer--;T.rused++;
  for(const j of l){const D=DIE[q[j].k];if(D.seq){q[j].c=(q[j].c%6)+1;T.dice[j].f=7-q[j].c}else T.dice[j].f=faceOf(S,q[j])}settle(S);note(S,'reroll',1);for(const b of S.boxes)hook(S,b,'rer',l.length);return true}
// ---------- moves
const playsMax=S=>2+mods(S,'play');
function dieVals(S,j){const d=S.T.dice[j],D=DIE[allDice(S)[j].k],v=[d.f];if(D.alt)v.push(...D.alt(d.f));if(hasFlag(S,'flip')){if(d.f===6)v.push(1);if(d.f===1)v.push(6)}return v}
/** The dice that may be played now: [{d: index or -1 for a move Doubles gave, v: values, rev, ram}] */
function playable(S){const T=S.T,r=[],q=allDice(S);if(T.bonus&&T.bonus.n>0)r.push({d:T.bonus.d,b:1,v:[T.bonus.v],rev:0,ram:0});
  T.dice.forEach((d,j)=>{if(d.u||d.gone||d.hid)return;const D=DIE[q[j].k];if(T.plays>=playsMax(S)&&!D.free)return;let v=dieVals(S,j);if(bossIs(S,'nosix'))v=v.filter(x=>x!==6);if(v.length)r.push({d:j,b:0,v,rev:D.rev||0,ram:D.ram||0,free:D.free||0})});return r}
function legal(S,only){const T=S.T,out=[],l=playable(S);if(!l.length)return out;const onBar=T.own[25]>0,pl=!bossIs(S,'plain'),ram=hasFlag(S,'ram'),nooff=bossIs(S,'nooff');let far=0;for(let p=25;p>0;p--)if(T.own[p]){far=p;break}
  for(let i=0;i<T.pos.length;i++){const p=T.pos[i];if(p<=0||(only!==undefined&&only!==i)||(onBar&&p!==25)||(T.lockp&&p===T.lockp))continue;const m=pl?S.men[i].m:null;
    for(const q of l){const vs=m==='feather'?[...q.v,...q.v.map(v=>v+1)]:q.v;for(let z=0;z<vs.length;z++){const v=vs[z];if(z&&vs.indexOf(v)<z)continue;let to;
      if(q.rev&&p!==25){to=p+v;if(to>24)continue}else to=p-v;
      if(to<=0){if(nooff||far>6||(to<0&&far>p))continue;to=0;out.push({i,from:p,to:0,d:q.d,b:q.b,v,hit:0});continue}
      const k=T.kp[to];if(k>1&&!(m==='ghost'||((q.ram||ram)&&k===2)))continue;
      out.push({i,from:p,to,d:q.d,b:q.b,v,hit:k===0?0:k===1||m==='ghost'?1:2})}}}
  return out}
const same=(a,b)=>a.i===b.i&&a.to===b.to&&a.d===b.d&&a.b===b.b&&a.v===b.v;
function play(S,m){const T=S.T;T.undo.push({pos:T.pos.slice(),own:T.own.slice(),kp:T.kp.slice(),kbar:T.kbar,plays:T.plays,bonus:T.bonus&&{...T.bonus},u:T.dice.map(d=>({...d})),n:T.moves.length});
  const w=m.to>0?wt(S,m.i):1,was=m.to>0?T.own[m.to]:0;m={...m};if(m.hit){T.kp[m.to]-=m.hit;T.kbar+=m.hit}
  T.pos[m.i]=m.to;count(S);m.gate=m.to>0&&was<2&&T.own[m.to]>1?1:0;m.tower=m.to>0&&was>=3?1:0;m.back=m.from===25?1:0;m.off=m.to===0?1:0;m.flee=m.from>18&&m.from<25&&m.to<19&&m.to>0?1:0;T.moves.push(m);
  if(m.b){T.bonus.n--}else{const d=T.dice[m.d];d.u=1;d.v=m.v;const D=DIE[allDice(S)[m.d].k];if(!D.free)T.plays++;for(const e of T.dice)e.hid=0;
    if(!T.bonus&&T.plays>1){const dbl=T.dice.findIndex((e,j)=>j!==m.d&&e.u&&!e.gone&&e.v===m.v);if(dbl>=0){T.bonus={v:m.v,d:m.d,n:bossIs(S,'single')?0:2+mods(S,'dbl'),on:1}}}}
  return m}
function undo(S){const T=S.T,u=T.undo.pop();if(!u)return false;T.pos=u.pos;T.own=u.own;T.kp=u.kp;T.kbar=u.kbar;T.plays=u.plays;T.bonus=u.bonus;T.dice=u.u;T.moves.length=u.n;return true}
// ---------- the count of a turn. dry: nothing in the run changes (the forecast)
const PER=['hit','gate','tower','back','off','flee'];
function evaluate(S,dry,trace){
  const T=S.T,boxes=dry?S.boxes.map(b=>({...b})):S.boxes,mv=T.moves,flag={},cold=bossIs(S,'cold'),plain=bossIs(S,'plain'),half=bossIs(S,'half'),nohit=bossIs(S,'nohit'),nogate=bossIs(S,'nogate'),once=bossIs(S,'once'),lv1=bossIs(S,'zcold'),ban=(dare(S)&&dare(S).ban)||[];
  const src=boxes.map(b=>{if(!live(b))return null;const q=BOX[b.k].copy?srcOf(boxes,b):b;return q&&live(q)?q:null});
  boxes.forEach((b,i)=>{const q=src[i];if(q&&BOX[q.k].flag)flag[BOX[q.k].flag]=1});
  const allD=allDice(S),steps=trace?[]:null,late=[];let who=null,cp=0;
  const E={S,T,dry,boxes,flag,p:0,h:cold?0:1,c:0,figs:{},maybe:0,n:mv.length,j:0,hits:0,gates:0,offs:0,steps,late,
    P(n){E.p=Math.max(0,E.p+n);if(steps)steps.push({w:who,t:'p',n,p:E.p,h:E.h})},H(n){E.h=Math.max(0,r2(E.h+n));if(steps)steps.push({w:who,t:'h',n,p:E.p,h:E.h})},
    X(v){if(cold)v=r2(1+(v-1)/2);E.h=r2(E.h*v);if(steps)steps.push({w:who,t:'x',n:v,p:E.p,h:E.h})},C(n){if(bossIs(S,'coin')&&n>0)n=0;if(!n)return;E.c+=n;if(steps)steps.push({w:who,t:'c',n,p:E.p,h:E.h})},
    luck(p){if(flag.luck)p*=2;if(p>=1)return true;if(dry){E.maybe=1;return false}return rnd(S,'luck')<p},add(b,n){if(!cp)b.n=r2(b.n+n)},set(b,n){if(!cp)b.n=n},later(f){if(!dry)late.push(f)},
    crack(i){if(!dry){late.push(S=>{S.men[i].m=null});if(steps)steps.push({w:who,t:'crack',i})}},shatter(d){if(!dry){late.push(S=>{const q=allDice(S)[d];if(q.k==='glass'){q.k='plain'}});if(steps)steps.push({w:who,t:'shatter',d})}}};
  E.g=0;E.bl=0;for(let p=1;p<25;p++){if(T.own[p]>1)E.g++;else if(T.own[p]===1)E.bl++}E.bl+=T.own[25];
  for(const m of mv){E.hits+=m.hit?1:0;E.gates+=m.gate;E.offs+=m.off}
  const each=(h,...a)=>{for(let i=0;i<boxes.length;i++){const q=src[i];if(!q)continue;const f=BOX[q.k][h];if(f){who=['box',i];cp=q!==boxes[i];f(E,q,...a);cp=0}}};
  const fig=(k,m)=>{const keep=who;who=['fig',k,m?m.i:-1];if((nohit&&(k==='hit'||k==='hit2'||k==='raid'))||(nogate&&(k==='gate'||k==='gate2'))||ban.includes(k)||(once&&T.once[k])){if(steps)steps.push({w:who,t:'no',p:E.p,h:E.h});who=keep;return}
    const f=FIG[k],l=lv1?1:S.lv[k];let p=f.p+f.lp*(l-1),h=f.h+f.lh*(l-1);if(half){p=Math.ceil(p/2);h=Math.ceil(h/2)}E.figs[k]=(E.figs[k]||0)+1;if(steps)steps.push({w:who,t:'fig',k,l,p:E.p,h:E.h});E.p+=p;E.h=r2(E.h+h);if(steps)steps.push({w:who,t:'f2',n:p,m:h,p:E.p,h:E.h});each('fig',k,m);who=keep};
  const small=bossIs(S,'small');
  mv.forEach((m,j)=>{E.j=j;const man=S.men[m.i],D=DIE[allD[m.d].k];let n=1;if(!plain&&man.s==='red')n++;if(D.again&&!m.b)n+=D.again;for(let i=0;i<boxes.length;i++){const q=src[i];if(q&&BOX[q.k].again)n+=BOX[q.k].again(E,q,m,j)}
    for(let r=0;r<n;r++){if(r&&steps)steps.push({w:['man',m.i],t:'again',p:E.p,h:E.h});
      if(!(small&&m.v<3)){who=['die',m.d,m.i];const sl=lv1?1:S.lv.step;E.P(m.v+3*(sl-1));if(!r)E.figs.step=(E.figs.step||0)+1;if(D.play&&!m.b)D.play(E,m);
        if(!plain){who=['man',m.i];if(man.m&&MAN[man.m].move)MAN[man.m].move(E,m);if(man.e&&EDS[man.e].do)EDS[man.e].do(E);if(man.s==='coin')E.C(2);if(man.s==='star'&&m.off)E.X(1.5)}}
      for(const k of PER)if(m[k])fig(k,m);each('move',m)}});
  delete E.figs.step;
  if(mv.length){if(T.bonus&&T.bonus.on)fig('twice');if(mv.length>1&&mv.every(m=>m.i===mv[0].i))fig('run');if(E.gates>1)fig('gate2');if(E.hits>1)fig('hit2');if(mv.some((m,j)=>m.hit&&mv.slice(j).some(q=>q.gate&&q.to===m.to)))fig('raid');if(E.offs>2)fig('reap');if(!E.bl)fig('tidy');
    const row=longRow(S,flag);if(row>5)fig('prime');else if(row>3)fig('wall');else if(row>2)fig('bridge');
    let h6=1;for(let p=1;p<7;p++)if(T.own[p]<2)h6=0;if(h6)fig('shut');if(T.dice.length>2&&T.dice.every(d=>d.f===T.dice[0].f))fig('alike')}
  T.dice.forEach((d,j)=>{if(!d.u){const D=DIE[allD[j].k];if(D.held){who=['die',j,-1];D.held(E)}}});
  if(!plain){const moved=new Set(mv.map(m=>m.i));for(let i=0;i<T.pos.length;i++){const p=T.pos[i];if(p<1||p>24)continue;const q=S.men[i];who=['man',i];if(q.m==='steel'&&!moved.has(i)&&T.own[p]>1)E.X(1.4);if(q.s==='black'&&T.own[p]===1)E.X(1.5)}}
  if(bossIs(S,'blot')&&E.bl){who=['boss'];E.H(-2*E.bl)}if(bossIs(S,'toll')&&mv.length){who=['boss'];E.C(-mv.length)}
  for(let i=0;i<boxes.length;i++){who=['box',i];if(live(boxes[i])){const e=boxes[i].ed;if(e&&EDS[e].do&&e!=='opal')EDS[e].do(E)}const q=src[i];if(q&&BOX[q.k].end){cp=q!==boxes[i];BOX[q.k].end(E,q);cp=0}if(live(boxes[i])&&boxes[i].ed==='opal')E.X(1.5)}
  if(bd(S).flag==='even'){who=['board'];const a=Math.sqrt(Math.max(1,E.p)*Math.max(.01,E.h));E.p=Math.round(a);E.h=r2(a);if(steps)steps.push({w:who,t:'even',p:E.p,h:E.h})}
  E.total=Math.floor(Math.round(E.p)*E.h);if(bossIs(S,'slow')&&T.turn===1)E.total=Math.floor(E.total/2);return E}
function longRow(S,flag){const T=S.T,min=flag.solo?1:2;let best=0;for(let p=1;p<25;p++){if(T.own[p]<min)continue;let n=1,q=p;for(;;){if(q+1<25&&T.own[q+1]>=min){q++;n++}else if(flag.gap&&q+2<25&&T.own[q+2]>=min){q+=2;n++}else break}if(n>best)best=n}return best}
// ---------- the keeper's walk: he plays the dice he has shown
function keeperMoves(S,vals,commitIt){const T=S.T,out=[],lead=!bossIs(S,'plain'),safe=hasFlag(S,'homesafe'),bait=hasFlag(S,'bait');
  const shut=p=>{if(T.own[p]>1)return true;if(T.own[p]!==1)return false;if(safe&&p<7)return true;const i=T.pos.indexOf(p);return lead&&S.men[i].m==='lead'};
  for(const v of vals){let best=null,bs=-1e9;const tryIt=(from,to)=>{if(to<25&&shut(to))return;let s=0;if(to>24)s=5;else{if(T.own[to]===1)s+=(bait?200:60)+(25-to);if(T.kp[to]===1)s+=14;if(!T.kp[to]&&T.own[to]!==1)s-=3;s+=(24-from)*.15}if(from&&T.kp[from]===2)s-=8;if(from&&T.kp[from]===1)s+=4;if(s>bs){bs=s;best=[from,to]}};
    if(T.kbar)tryIt(0,v);else{let home=1;for(let p=1;p<19;p++)if(T.kp[p])home=0;for(let p=1;p<25;p++)if(T.kp[p]&&(p+v<25||home))tryIt(p,p+v)}
    if(!best){out.push({v,none:1});continue}const[from,to]=best,o={v,from,to:to>24?26:to,hit:-1};if(from)T.kp[from]--;else T.kbar--;if(to>24)T.koff++;else{if(T.own[to]===1){o.hit=T.pos.indexOf(to);T.pos[o.hit]=25;count(S)}T.kp[to]++}out.push(o)}
  return out}
/** Points on which the shown dice would hit a checker of yours, if they are played now. */
function danger(S){const T=S.T;if(T.kdark)return[];const c={...S,T:{...T,pos:T.pos.slice(),own:T.own.slice(),kp:T.kp.slice()}};return waits(S)?[]:keeperMoves(c,T.kd).filter(k=>k.hit>=0).map(k=>k.to)}
const waits=S=>{const T=S.T;return(hasFlag(S,'fog')&&T.moves.some(m=>m.hit))||(hasFlag(S,'rain')&&!!(T.bonus&&T.bonus.on))};
const mustPlay=S=>bossIs(S,'must')&&legal(S).length>0;
// ---------- the end of a turn: count, then the keeper, then the next throw or the end of the table
function commit(S){const T=S.T;if(mustPlay(S))return null;const E=evaluate(S,false,true),R={E,k:[],end:null,gone:[],before:T.score};
  T.score+=E.total;S.coins=Math.max(debt(S),S.coins+E.c);for(const f of E.late)f(S);T.hits+=E.hits;
  for(const k in E.figs){S.fc[k]=(S.fc[k]||0)+E.figs[k];note(S,'f_'+k,E.figs[k]);if(bossIs(S,'once'))T.once[k]=1}
  note(S,'turn',1);note(S,'move',T.moves.length);S.best=Math.max(S.best,E.total);S.lastHot=E.total;
  const pl=!bossIs(S,'plain');let night=0;for(const m of T.moves){const q=S.men[m.i];if(!pl)continue;if(q.e==='night'&&!night){night=1;T.rer++}if(q.s==='green'&&m.hit)T.rer++;if(q.s==='moon'&&m.gate&&chance(S,.2)){S.lv.gate++;R.moon=1}if(q.s==='white'&&m.off&&T.kp[6]<2&&T.pos[m.i]===0){if(T.kp[6]){T.kp[6]=0;T.kbar++}T.pos[m.i]=6}}
  if(bossIs(S,'drop')){let b=null,bv=-1;for(const k in E.figs){const v=(FIG[k].p+FIG[k].lp*S.lv[k])*(FIG[k].h+FIG[k].lh*S.lv[k]);if(v>bv&&S.lv[k]>1){bv=v;b=k}}if(b){S.lv[b]--;R.drop=b}}
  for(const b of S.boxes.slice())if(live(b)&&BOX[b.k].after&&BOX[b.k].after(S,b)){S.boxes.splice(S.boxes.indexOf(b),1);R.gone.push(b);note(S,'burnt',1)}
  count(S);
  if(T.score>=T.target){R.end='won'}
  else{if(waits(S))R.wait=1;else{R.k=keeperMoves(S,T.kd);for(const k of R.k)if(k.hit>=0)hurt(S,k.hit)}
    if(bossIs(S,'push')&&T.moves.length){const m=T.moves[T.moves.length-1];if(T.pos[m.i]>0&&T.pos[m.i]<25){T.pos[m.i]=25;count(S);R.push=m.i}}
    if(T.rolls<1){const i=S.boxes.findIndex(b=>live(b)&&BOX[b.k].flag==='save');if(i>=0&&T.score>=T.target/4){R.saved=S.boxes[i];S.boxes.splice(i,1);R.end='won'}else R.end='lost'}}
  if(R.end==='won')endTable(S,R);else if(R.end==='lost'){S.phase='lost';note(S,'lost',1)}else throwDice(S);
  return R}
function hurt(S,i){const T=S.T;T.hurt++;note(S,'hurt',1);if(bossIs(S,'fine'))S.coins=Math.max(debt(S),S.coins-4);if(S.men[i].s==='violet'&&!bossIs(S,'plain'))gain(S,{t:'trick',k:rndTrick(S)});for(const b of S.boxes)hook(S,b,'hurt',i)}
function endTable(S,R){const T=S.T,pay=[],pearl=flagD(S,'pearl'),nopay=flagD(S,'nopay'),dry=bossIs(S,'coin');
  if(S.tea>=1&&S.table===0)pay.push(['table',0]);else pay.push(['table',[3,4,5][S.table]]);
  if(!nopay&&T.rolls)pay.push(['rolls',T.rolls,T.rolls]);if(pearl&&T.rer>1)pay.push(['rer',T.rer>>1,T.rer]);
  const cap=5+mods(S,'int');if(!nopay&&!pearl){const n=Math.min(cap,Math.floor(Math.max(0,S.coins)/5));if(n)pay.push(['int',n])}
  for(const b of S.boxes.slice()){const n=hook(S,b,'won');if(n)pay.push(['box',n,b.k])}
  let g=0;if(!bossIs(S,'plain'))T.pos.forEach((p,i)=>{const q=S.men[i],gt=p>0&&p<25&&T.own[p]>1;if(q.m==='gold'&&gt)g+=2;if(q.s==='blue'&&p>0&&p<7)gain(S,{t:'cup',k:bestFig(S)})});if(g)pay.push(['gold',g]);
  const rent=S.boxes.filter(b=>b.rent).length;if(rent)pay.push(['rent',-rent]);
  S.pay=dry?[['none',0]]:pay;S.pay0=S.pay.reduce((n,p)=>n+p[1],0);
  for(const b of S.boxes.slice())if(b.damp&&--b.damp<=0){S.boxes.splice(S.boxes.indexOf(b),1);if(R)R.gone.push(b)}
  note(S,'won',1);if(S.table===2){note(S,'keepers',1);S.past.push(S.keep);if(onSeen)onSeen('keep',S.keep)}if(!T.hurt)note(S,'nohurt',1);if(T.turn===1)note(S,'oneroll',1);
  for(const b of S.boxes)b.off=0;S.phase='pay'}
function cashOut(S){if(S.phase!=='pay')return;S.coins=Math.max(debt(S),S.coins+S.pay0);S.pay=null;S.T=null;if(S.table===2&&S.night===8&&!S.won){S.won=1;S.phase='won';note(S,'wins',1);return}toShop(S)}
function toShop(S){S.phase='shop';if(S.table===2||!S.rgt)S.rgt=rndRight(S);const L=S.next.free;S.next.free=0;S.shop={items:[],packs:[],n:0,free:L?1:0};stock(S);const pk=[];while(pk.length<2){const p=rndPack(S);pk.push(p)}if(S.night===1&&S.table===0&&!flagD(S,'noboxes'))pk[0]={t:'box',z:0};S.shop.packs=pk}
function goOn(S){S.shop=null;S.pack=null;if(S.table<2){S.table++;S.phase='pick'}else{S.night++;note(S,'night',0);newNight(S)}}
const rndRight=S=>{const l=RIGHTS.filter(k=>!right(S,k)&&(!RIGHT[k].need||right(S,RIGHT[k].need))&&open_('right',k));return l.length?pickOf(S,'right',l):null};
const PACKS={box:{n:t('Matchbox Parcel','Kibrit Paketi'),d:[2,1]},cup:{n:t('Cup Tray','Fincan Tepsisi'),d:[3,1]},trick:{n:t('Trick Envelope','Hile Zarfı'),d:[3,1]},die:{n:t('Dice Pouch','Zar Kesesi'),d:[2,1]},man:{n:t('Checker Tin','Pul Kutusu'),d:[3,1]},dark:{n:t('Dark Envelope','Kara Zarf'),d:[2,1]}};
const PSIZE=[t('','') ,t('Big ','Büyük '),t('Huge ','Koca ')];
function rndPack(S){const x=rnd(S,'pack');let k=x<.2?'box':x<.44?'cup':x<.66?'trick':x<.8?'die':x<.95?'man':'dark';if(k==='box'&&flagD(S,'noboxes'))k='cup';const y=rnd(S,'pack');return{t:k,z:y<.62?0:y<.9?1:2}}
const packCost=(S,p)=>price(S,[4,6,8][p.z]),packN=p=>PACKS[p.t].d[0]+(p.z?2:0)+(p.t==='box'&&p.z?-1:0),packPick=p=>p.z===2?2:1;
function stock(S){const n=2+mods(S,'shop'),l=S.shop.items=[];for(let i=0;i<n;i++){const wb=flagD(S,'noboxes')?0:20,wc=right(S,'coffee')?8:4,wt_=right(S,'sleeve')?8:4,wd=right(S,'dicer')?5:2.5;let x=rnd(S,'shop')*(wb+wc+wt_+wd),it;
  if((x-=wb)<0){const k=rndBox(S);if(!k)continue;it={t:'box',k,ed:rndEd(S)};const y=rnd(S,'stick');if(S.tea>=3&&y<.2)it.stick=1;else if(S.tea>=6&&y<.4&&!BOX[k].init)it.damp=5;else if(S.tea>=7&&y<.6)it.rent=1}else if((x-=wc)<0)it={t:'cup',k:rndCup(S)};else if((x-=wt_)<0){const dk=(right(S,'sleeve2')||flagD(S,'darkshop'))&&rnd(S,'shop')<.25;it={t:'trick',k:dk?rndDark(S):rndTrick(S)}}else it={t:'die',k:rndDie(S)};seen(S,it.t,it.k);l.push(it)}}
function costOf(S,it){if(S.shop&&S.shop.free)return 0;if(it.t==='box')return boxCost(S,it.k,it.ed);if(it.t==='cup')return price(S,3);if(it.t==='trick')return price(S,TRICK[it.k].c);if(it.t==='die')return price(S,DIE[it.k].c)}
const freshCost=S=>S.shop.n<mods(S,'free')?0:Math.max(0,5-mods(S,'fresh')+Math.max(0,S.shop.n-mods(S,'free')));
const canPay=(S,c)=>S.coins-c>=debt(S);
function refresh(S){const c=freshCost(S);if(!canPay(S,c))return false;S.coins-=c;S.shop.n++;S.shop.free=0;note(S,'fresh',1);stock(S);return true}
/** Buys the i-th thing. A die needs the place it goes to (at). Answers true, or why not. */
function buy(S,i,at){const it=S.shop.items[i];if(!it)return'none';const c=costOf(S,it);if(!canPay(S,c))return'coins';if(it.t==='box'&&S.boxes.length>=slots(S)+(it.ed==='night'?1:0))return'room';if((it.t==='cup'||it.t==='trick')&&S.items.length>=tray(S))return'room';if(it.t==='die'&&at===undefined)return'where';
  S.coins-=c;S.shop.items[i]=null;note(S,'spent',c);take(S,it,at);return true}
function take(S,it,at){if(it.t==='box'){const b=addBox(S,it.k,1);b.ed=it.ed||null;for(const q of['stick','damp','rent'])if(it[q])b[q]=it[q]}else if(it.t==='cup'||it.t==='trick')gain(S,{t:it.t,k:it.k});else if(it.t==='die'){S.dice[at]={k:it.k,id:S.nid++};seen(S,'die',it.k)}else if(it.t==='man'){S.men[at]={m:it.m,e:it.e,s:it.s,id:S.nid++}}}
function buyRight(S){const c=price(S,10);if(!S.rgt||!canPay(S,c))return false;S.coins-=c;S.rights.push(S.rgt);seen(S,'right',S.rgt);note(S,'rights',1);S.rgt=null;S.rgtdone=1;return true}
function openPack(S,i){const p=S.shop.packs[i];if(!p)return false;const c=S.shop.free?0:packCost(S,p);if(!canPay(S,c))return false;S.coins-=c;S.shop.packs[i]=null;note(S,'packs',1);const n=packN(p),l=[];S.pack={t:p.t,z:p.z,pick:packPick(p),cards:l};
  for(let q=0;q<n;q++){let it;if(p.t==='box'){const k=rndBox(S);if(!k)continue;it={t:'box',k,ed:rndEd(S,2)}}else if(p.t==='cup'){let k=rndCup(S),z=0;while(l.some(o=>o.k===k)&&z++<20)k=rndCup(S);it={t:'cup',k:q===0&&right(S,'coffee2')?bestFig(S):k}}else if(p.t==='trick'){let k=rndTrick(S),z=0;while(l.some(o=>o.k===k)&&z++<20)k=rndTrick(S);if(rnd(S,'dark')<.03)k=rndDark(S);it={t:'trick',k}}else if(p.t==='dark'){let k=rndDark(S),z=0;while(l.some(o=>o.k===k)&&z++<20)k=rndDark(S);it={t:'trick',k}}else if(p.t==='die')it={t:'die',k:rndDie(S)};else it={t:'man',...rndMan(S)};if(it.k)seen(S,it.t,it.k);l.push(it)}
  return true}
const packUse=it=>it.t==='cup'||it.t==='trick';
/** Takes a card out of the open parcel. Cups and tricks are used at once: sel as in use(). at: which die or checker is replaced. */
function takePack(S,i,at,sel){const K=S.pack,it=K&&K.cards[i];if(!it||K.pick<1)return false;if(it.t==='box'){if(S.boxes.length>=slots(S)+(it.ed==='night'?1:0))return false;take(S,it)}else if(packUse(it)){if(useThing(S,it,sel)!==true)return false}else{if(at===undefined)return false;take(S,it,at)}K.cards.splice(i,1);K.pick--;if(!K.pick||!K.cards.length)S.pack=null;return true}
const skipPack=S=>{S.pack=null};
/** Can this trick be used now? '' or the reason. sel {men,dice,box} */
function cannot(S,it,sel){if(it.t==='cup')return'';const D=TRICK[it.k];sel=sel||{};if(D.slot&&S.boxes.length>=slots(S))return'room';if(D.can&&!D.can(S))return'now';const m=sel.men||[],d=sel.dice||[];if(D.men&&(m.length<(D.exact?D.men:1)||m.length>D.men))return'men';if(D.dice&&d.length!==D.dice)return'dice';if(D.box&&sel.box===undefined)return'box';return''}
function useThing(S,it,sel){const no=cannot(S,it,sel);if(no)return no;if(it.t==='cup'){S.lv[it.k]+=hasFlag(S,'cup2')?2:1;note(S,'cup',1);S.last={t:'cup',k:it.k};return true}const D=TRICK[it.k];sel=sel||{};S.miss=0;const r=D.use(S,sel.men||[],sel.dice||[],sel.box);if(r==='miss')S.miss=1;note(S,'trick',1);if(D.dark)note(S,'dark',1);if(S.T)count(S);return true}
function use(S,i,sel){const it=S.items[i];if(!it)return'none';if(S.T&&S.T.moves.length&&it.t!=='cup')return'moved';const no=cannot(S,it,sel);if(no)return no;S.items.splice(i,1);const r=useThing(S,it,sel);if(r!==true)S.items.splice(i,0,it);return r}
function sellBox(S,i){const b=S.boxes[i];if(!b||b.stick)return false;S.coins+=sellOf(S,b);S.boxes.splice(i,1);if(BOX[b.k].gone)BOX[b.k].gone(S);note(S,'sold',1);for(const q of S.boxes)hook(S,q,'sold');return true}
function sellItem(S,i){if(!S.items[i])return false;S.items.splice(i,1);S.coins+=1;note(S,'sold',1);for(const q of S.boxes)hook(S,q,'sold');return true}
function passTable(S){if(S.table>1||S.phase!=='pick')return null;const f=S.favs[S.table];FAV[f].use(S);note(S,'pass',1);for(const b of S.boxes)hook(S,b,'pass');S.table++;return f}
function swapKeeper(S){if(!right(S,'word')||S.swapped||!canPay(S,5))return false;S.coins-=5;S.swapped=1;S.keep=rndKeep(S);return true}
function endless(S){S.phase='shop';S.free=1;toShop(S)}
/** A box fits a turn how well: its worth on turns already played, for the bots and for nothing else. */
const canStop=S=>!mustPlay(S);
/** A save read from outside: is it a run this build can go on with? */
function sound(S){try{return!!S&&S.v===1&&typeof S.seed==='string'&&!!BOARD[S.board]&&S.boxes.every(b=>BOX[b.k])&&S.dice.length>0&&S.dice.every(d=>DIE[d.k])&&S.men.every(m=>!m.m||MAN[m.m])&&S.items.every(i=>i.t==='cup'?FIG[i.k]:TRICK[i.k])&&['pick','play','pay','shop','won','lost'].includes(S.phase)&&(S.phase!=='play'||S.T&&S.T.pos.length===S.men.length)&&(!S.keep||KEEP[S.keep])}catch(e){return false}}
