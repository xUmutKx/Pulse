/* Under the Fog: the rules, without a screen. S is the whole game; what the screen should know is told through EV. */
let S=null,R=Math.random,EV=()=>{};
const VER=1;
const fresh=()=>({v:VER,seed:(R()*1e9)|0,clock:7.5,coin:40,cog:0,hull:1,col:0,hold:[],shed:[],holes:[],dread:0,main:0,told:0,fl:{},side:{},book:{},bottles:[],known:[],sp:{},dr:{},wk:{},mk:{},photo:{},night:0,shards:0,uses:0,pots:[],town:'kandil',pos:null,marks:[],calm:0,passive:0,tr:0,trawl:0,seen:{},ends:{},done:0,rec:0,play:0,pics:[],st:{fish:0,tw:0,sunk:0,sold:0,hits:0,dredged:0,km:0},uid:1,lampOn:0,chart:'',frost:0});
function newGame(){S=fresh();for(const[id,x,y]of[['eng1',2,5],['rod1',1,1],['lamp1',2,0],['winch1',3,0]])S.hold.push({u:S.uid++,id,x,y,r:id==='rod1'?1:0,a:0});return S}
const hour=()=>S.clock%24,day=()=>Math.floor(S.clock/24)+1,isNight=(h=hour())=>h<6||h>=19.5;
/* ---------- the hold ---------- */
const SHC={};
function cells(id,r=0){const k=id+'/'+(r&3);if(SHC[k])return SHC[k];let c=[];DEF(id).s.split('/').forEach((l,y)=>[...l].forEach((ch,x)=>{if(ch==='x')c.push([x,y])}));for(let i=0;i<(r&3);i++){const h=Math.max(...c.map(p=>p[1]));c=c.map(([x,y])=>[h-y,x])}const mx=Math.min(...c.map(p=>p[0])),my=Math.min(...c.map(p=>p[1]));c=c.map(([x,y])=>[x-mx,y-my]);c.w=Math.max(...c.map(p=>p[0]))+1;c.h=Math.max(...c.map(p=>p[1]))+1;return SHC[k]=c}
const grid=()=>HULLS[S.hull-1].g,inHull=(x,y)=>{const g=grid();return y>=0&&y<g.length&&x>=0&&x<g[0].length&&g[y][x]==='x'};
function occ(skip){const m=new Map();for(const i of S.hold)if(i!==skip)for(const[a,b]of cells(i.id,i.r))m.set((i.x+a)+','+(i.y+b),i);return m}
const holeAt=(x,y)=>S.holes.some(h=>h[0]===x&&h[1]===y);
function fits(id,x,y,r,skip,m=occ(skip)){for(const[a,b]of cells(id,r))if(!inHull(x+a,y+b)||m.has((x+a)+','+(y+b))||holeAt(x+a,y+b))return false;return true}
/* the place that leaves the least waste round it */
function findRoom(id,skip){const m=occ(skip),g=grid();let best=null,bs=-1;for(let r=0;r<4;r++)for(let y=0;y<g.length;y++)for(let x=0;x<g[0].length;x++)if(fits(id,x,y,r,skip,m)){const own=new Set(cells(id,r).map(c=>(x+c[0])+','+(y+c[1])));let s=0;for(const[a,b]of cells(id,r))for(const[p,q]of[[1,0],[-1,0],[0,1],[0,-1]]){const X=x+a+p,Y=y+b+q,k=X+','+Y;if(own.has(k))continue;if(!inHull(X,Y)||m.has(k)||holeAt(X,Y))s++}if(s>bs){bs=s;best={x,y,r}}}return best}
function addItem(id,o={}){const p=findRoom(id);if(!p)return null;const i={u:S.uid++,id,a:0,...o,...p};S.hold.push(i);return i}
const dropItem=i=>{const k=S.hold.indexOf(i);if(k>=0)S.hold.splice(k,1);return k>=0};
const SHEDMAX=40;
function toShed(i){if(S.shed.length>=SHEDMAX&&DEF(i.id).k!=='q')return false;if(!dropItem(i))return false;S.shed.push(i);return true}
function fromShed(i){const p=findRoom(i.id);if(!p)return false;S.shed.splice(S.shed.indexOf(i),1);S.hold.push(Object.assign(i,p));return true}
/* works only if no hole lies under it */
const works=i=>!cells(i.id,i.r).some(([a,b])=>holeAt(i.x+a,i.y+b));
const gearOn=k=>S.hold.filter(i=>GEAR[i.id]&&GEAR[i.id].k===k&&works(i)).map(i=>GEAR[i.id]);
const best=(k,f='v')=>gearOn(k).reduce((a,g)=>!a||g[f]>a[f]?g:a,null);
const topSpeed=()=>{const e=gearOn('eng').map(g=>g.v).sort((a,b)=>b-a);let v=4,k=1;for(const q of e){v+=q*k;k*=.4}return v*(1-Math.min(.3,S.holes.length*.06))};
const rodFor=h=>gearOn('rod').reduce((a,g)=>Math.max(a,g.h[h]||0),0);
const lampNow=()=>best('lamp','r');
const freeCells=()=>grid().join('').split('x').length-1-S.hold.reduce((a,i)=>a+cells(i.id).length,0)-S.holes.length;
/* ---------- fish ---------- */
const state=i=>i.a<34?0:i.a<70?1:2,isFish=i=>!!FI[i.id];
const trophy=i=>isFish(i)&&i.cm>=FI[i.id].lo+(FI[i.id].hi-FI[i.id].lo)*.88;
const TODAY=()=>day();
const wanted=(town,d=TODAY())=>{const l=FISH.filter(f=>TASTE[town]&&(TASTE[town][f[1]]||0)>=1).map(f=>f[0]);const r=rngOf(strHash(town)+d*77+S.seed);return l.length?[pickR(r,l),pickR(r,l)]:[]};
function factor(id,town){const b=FI[id].base||id,d=TODAY();let k=.82+.4*hash2(strHash(b+town),d)+.12*Math.sin(d*.7+strHash(b)%9);k*=(TASTE[town]||{})[FI[id].h]||.9;if(wanted(town).includes(b))k*=1.5;k*=1-((S.mk[town]||{})[b]||0);return k}
function priceOf(i,town){const d=DEF(i.id);if(isFish(i)){const f=FI[i.id],z=(i.cm-f.lo)/(f.hi-f.lo);let p=f.p*(.75+.55*z)*[1,.55,.08][state(i)]*(trophy(i)?1.25:1);if(town==='gulsum')p*=f.tw?1.25:.7;else{p*=factor(i.id,town);if(f.tw)p*=.5}return Math.max(1,Math.round(p))}
  if(d.k==='q')return 0;if(d.k==='t')return Math.round(d.p*(town==='gulsum'?1.35:.85+.3*hash2(strHash(i.id),TODAY())));if(d.k==='g')return Math.round(d.p*.5);return Math.round(d.p*.55)}
function sell(i,town){const p=priceOf(i,town);if(!p||!dropItem(i))return 0;S.coin+=p;S.st.sold+=p;if(isFish(i)){const b=FI[i.id].base||i.id,m=S.mk[town]=S.mk[town]||{};m[b]=Math.min(.55,(m[b]||0)+.055)}return p}
const HABT=(h,n)=>h==='a'||h===(n?'n':'d');
const wantFish=()=>{const w={};const f=q=>{for(const n of q.need)if(n.fish)w[n.fish]=1};if(S.told&&MAIN[S.main])f(MAIN[S.main]);for(const q of SIDE)if(S.side[q.id]===1||q.shr&&!S.side[q.id]&&S.seen[q.shr])f(q);return w};
function roll(h,rg,o={}){const n=isNight(),l=FISH.filter(f=>f[1]===h&&HABT(f[2],n)&&(!f[13]||f[13].split(',').includes(rg))),w=wantFish(),W=l.map(f=>(w[f[0]]||w[f[0]+'~']?2.6:1)/Math.pow(f[3],.35));let s=0;for(const v of W)s+=v;let q=R()*s,i=0;while(i<l.length-1&&(q-=W[i])>0)i++;const f=l[i];if(!f)return null;
  let id=f[0];if(FI[id].has){let c=(.015+(n?.07:0)+S.dread/100*.1)*(o.tw||1);if(w[id+'~'])c=c*2.5+.06;if(R()<c)id+='~'}
  const z=clamp(Math.pow(R(),1.5)*.85+(o.q||0)*.3*R(),0,1);return{id,cm:Math.round((FI[id].lo+(FI[id].hi-FI[id].lo)*z)*10)/10}}
function spotLeft(s){const d=S.sp[s.id],t=TODAY();if(!d||d.d!==t)return 3+((hash2(s.id*7+3,t+S.seed%997)*4)|0);return d.n}
const spotTake=(s,k=1)=>{const n=spotLeft(s);S.sp[s.id]={d:TODAY(),n:Math.max(0,n-k)}};
/* writes a fish into the almanac; true when it is new */
function note(id,cm){const b=S.book[id],nw=!b;S.book[id]={n:(b?b.n:0)+1,cm:Math.max(b?b.cm:0,cm)};if(nw)EV('new',id);return nw}
const bookN=()=>Object.keys(S.book).length;
function gotFish(f){const i=addItem(f.id,{cm:f.cm});S.st.fish++;if(FI[f.id].tw){S.st.tw++;dreadUp(4)}note(f.id,f.cm);return i}
function habAt(x,z){const h=heightAt(x,z),rg=regionAt(x,z);if(rg==='fen'&&h>-7&&weedAt(x,z)+.4*hash2(x|0,z|0)>.3)return'fen';if(rg==='white'&&h>-9)return'ice';if(rg==='ember'&&h>-7)return'vent';return h>-7?'shore':h>-11?'open':'deep'}
/* the net fills while one sails */
function trawl(dist,x,z){const g=best('net');if(!g||!S.trawl)return null;S.tr+=dist*g.v*.0085;if(S.tr<1)return null;S.tr=0;const h=habAt(x,z);if(!g.h.includes(h))return null;const f=roll(h,regionAt(x,z));if(!f)return null;const i=gotFish(f);return i||'full'}
/* ---------- what lies below ---------- */
const matW=rg=>({plank:5,iron:4,cloth:2.2,brass:rg==='ember'||rg==='white'?2.4:.8,cup:1.6,spoons:rg==='ember'?2:1.1,doll:1,ring:1.3,clock:rg==='teeth'?1.8:.9,mirror:rg==='teeth'?1.2:.5,box:.45,idol:.22,cog:3.2});
function loot(rg,rich){const w={...matW(rg)};if(rich)Object.assign(w,{cog:4.6,idol:1.1,box:1.6,mirror:1.4,brass:w.brass*2,plank:2});const nd=n=>{if(n.it&&w[n.it])w[n.it]*=2.4};if(S.told&&MAIN[S.main])MAIN[S.main].need.forEach(nd);for(const q of SIDE)if(S.side[q.id]===1)q.need.forEach(nd);const h=HULLS[S.hull];if(h)for(const k in h.m)if(countIt(k)<h.m[k])w[k]*=1.8;let s=0;for(const k in w)s+=w[k];let q=R()*s;for(const k in w)if((q-=w[k])<=0)return k;return'plank'}
const pulls=()=>best('winch')?(best('winch').v>1?3:2):0;
const dredgeLeft=d=>{const q=S.dr[d.id];if(!q||S.clock-q.t>60)return pulls();return Math.max(0,q.n)};
const wreckLeft=w=>{const q=S.wk[w.id];return(q==null?4:q)+(questLoot(w.id)?1:0)};
/* a thing of the story that lies here and is looked for now */
function questLoot(p){const f=q=>{for(const n of q.need)if(n.get&&n.p===p&&!S.fl['got_'+n.get])return n.get};if(S.told&&MAIN[S.main]){const r=f(MAIN[S.main]);if(r)return r}for(const q of SIDE)if(S.side[q.id]===1){const r=f(q);if(r)return r}return null}
/* one pull at a dredging ground or wreck: {id, item} or {cog} or {full} */
function pull(o,wreck){let id;if(wreck&&(id=questLoot(o.id))){const i=addItem(id);if(!i)return{id,full:1};S.fl['got_'+id]=1;return{id,item:i,quest:1}}
  if(wreck){const q=S.wk[o.id]??4;if(q<1)return null;S.wk[o.id]=q-1}else{const n=dredgeLeft(o);if(n<1)return null;const old=S.dr[o.id];S.dr[o.id]={t:old&&S.clock-old.t<=60?old.t:S.clock,n:n-1}}
  S.st.dredged++;id=loot(o.rg,wreck);if(id==='cog'){const n=1+(wreck&&R()<.5?1:0);S.cog+=n;return{cog:n}}const i=addItem(id);return i?{id,item:i}:{id,full:1}}
function takeBottle(b){if(S.bottles.includes(b.id))return null;S.bottles.push(b.id);S.cog++;return LETTERS[S.bottles.length-1]}
/* ---------- pots ---------- */
function setPot(x,z){const i=S.hold.find(q=>q.id==='pot1');if(!i)return false;dropItem(i);S.pots.push({x,z,t:S.clock,w:i.w??4,rg:regionAt(x,z)});return true}
const potN=p=>Math.min(ITEMS.pot1.v,Math.floor((S.clock-p.t)/5));
function liftPot(p){const o=[];for(let n=potN(p);n>0;n--){const s=S.clock,h=hour();if(R()<.5)S.clock=Math.floor(s/24)*24+1;const f=roll('pot',p.rg)||roll('pot','lan');S.clock=s;if(f){const i=gotFish(f);o.push(i||'full');if(!i)break}}p.w--;S.pots.splice(S.pots.indexOf(p),1);if(p.w>0){const i=addItem('pot1',{w:p.w});if(!i)S.pots.push({...p,t:S.clock})}return o}
/* ---------- harm ---------- */
const dreadUp=v=>{S.dread=clamp(S.dread+(S.passive?v*.35:v)*(1-S.calm*.08),0,100)};
function damage(src){if(S.passive)return{soft:1};const p=best('plate');if(p&&R()<p.v){EV('plate');return{plate:1}}S.st.hits++;const g=grid(),l=[];g.forEach((q,y)=>[...q].forEach((c,x)=>{if(c==='x'&&!holeAt(x,y))l.push([x,y])}));const c=l[R()*l.length|0];S.holes.push(c);const it=occ().get(c+'');let lost=null;if(it&&!GEAR[it.id]&&DEF(it.id).k!=='q'){dropItem(it);lost=it}if(S.holes.length>HULLS[S.hull-1].hp){sink();return{sunk:1}}EV('hole',{c,lost,it});return{c,lost,it}}
function sink(){S.st.sunk++;S.hold=S.hold.filter(i=>GEAR[i.id]||DEF(i.id).k==='q');S.holes=[];S.coin=Math.round(S.coin*.88);const h=hour();advance((h<6?6:30)-h+1,{rest:1});S.dread=15;S.pos=null;EV('sunk')}
function patch(){const i=S.hold.find(q=>q.id==='patch');if(!i||!S.holes.length)return false;dropItem(i);S.holes.shift();return true}
const fixCost=()=>S.holes.length*(18+S.hull*9);
function fixAll(){const c=fixCost();if(!c||S.coin<c)return false;S.coin-=c;S.holes=[];return true}
function drink(){const i=S.hold.find(q=>q.id==='tonic');if(!i)return false;dropItem(i);S.dread=Math.max(0,S.dread-45);return true}
/* ---------- time ---------- */
const HPS=1/19;// hours of the day in a second of work
function advance(h,o={}){if(h<=0)return;const n0=isNight(),d0=day(),ice=best('ice')?.33:1;S.clock+=h;for(const i of S.hold)if(isFish(i)&&!i.keep)i.a+=h*ice;for(const i of S.shed)if(isFish(i))i.a+=h*.5;
  if(!o.rest){const nt=isNight(),lamp=lampNow(),gl=S.lampOn&&lamp?lamp.g:.7;if(o.safe)S.dread=Math.max(0,S.dread-h*9);else if(nt){dreadUp(h*8.5/gl);S.night+=h}else S.dread=Math.max(0,S.dread-h*7);if(o.fog)dreadUp(h*2.5);if(o.sar)dreadUp(h*6)}
  if(day()!==d0){for(const t in S.mk)for(const k in S.mk[t]){S.mk[t][k]=Math.max(0,S.mk[t][k]-.16)}EV('day')}if(isNight()!==n0)EV(n0?'dawn':'dusk')}
function sleepTo(to=6){const h=hour();let d=to-h;if(d<=0)d+=24;advance(d,{rest:1});S.dread=Math.max(0,S.dread-d*11);EV('slept',d);return d}
/* the weather of a quarter of a day, the same for everybody who asks */
function weatherAt(clock,rg){const q=Math.floor(clock/6),v=hash2(q*13+strHash(rg)%991,S.seed%9973+q),fog={lan:.13,fen:.3,teeth:.16,white:.18,ember:.12,sar:1}[rg],st={lan:.07,fen:.05,teeth:.13,white:.15,ember:.1,sar:0}[rg];if(clock<30)return v<.5?'clear':'over';if(rg==='sar')return'fog';if(v<st)return'storm';if(v<st+fog)return'fog';if(v<st+fog+.17)return'rain';return v<.66?'over':'clear'}
/* ---------- shops ---------- */
const stockOf=t=>(SOLD[t]||[]).filter(k=>!GEAR[k].c||S.known.includes(k));
function buy(id){const d=DEF(id);if(S.coin<d.p)return'coin';if(!addItem(id)){if(S.shed.length>=SHEDMAX)return'room';S.shed.push({u:S.uid++,id,a:0,x:0,y:0,r:0});S.coin-=d.p;return'shed'}S.coin-=d.p;return'ok'}
function learn(id){const g=GEAR[id];if(!g.c||S.known.includes(id)||S.cog<g.c)return false;S.cog-=g.c;S.known.push(id);return true}
const countIt=id=>S.hold.filter(i=>i.id===id).length,allIt=id=>countIt(id)+S.shed.filter(i=>i.id===id).length;
function takeIt(id,n,shed){for(let k=0;k<n;k++){let i=S.hold.find(q=>q.id===id);if(i)dropItem(i);else if(shed&&(i=S.shed.find(q=>q.id===id)))S.shed.splice(S.shed.indexOf(i),1)}}
const canHull=()=>{const h=HULLS[S.hull];return!!h&&S.coin>=h.p&&Object.keys(h.m).every(k=>allIt(k)>=h.m[k])};
/* a bigger hull: everything finds a new place, what does not goes ashore */
function growHull(){if(!canHull())return false;const h=HULLS[S.hull];S.coin-=h.p;for(const k in h.m)takeIt(k,h.m[k],1);S.hull++;S.holes=[];repack();return true}
function repack(){const l=S.hold.slice().sort((a,b)=>cells(b.id).length-cells(a.id).length);S.hold=[];const rest=[];for(const i of l){const p=findRoom(i.id);if(p)S.hold.push(Object.assign(i,p));else rest.push(i)}S.shed.push(...rest);return rest.length}
/* tidies the hold; false and unchanged if that would leave something out */
function tidy(){const old=S.hold.map(i=>({i,x:i.x,y:i.y,r:i.r})),keep=S.hold,l=keep.slice().sort((a,b)=>cells(b.id).length-cells(a.id).length||(a.id<b.id?-1:1));S.hold=[];for(const i of l){const p=findRoom(i.id);if(!p){for(const o of old)Object.assign(o.i,{x:o.x,y:o.y,r:o.r});S.hold=keep;return false}S.hold.push(Object.assign(i,p))}return true}
/* ---------- the tale and the errands ---------- */
const okFish=i=>isFish(i)&&state(i)<2;
function nHave(n,q){if(n.fish)return S.hold.filter(i=>i.id===n.fish&&okFish(i)).length;if(n.any)return S.hold.filter(i=>okFish(i)&&FI[i.id].h===n.any).length;if(n.tw)return S.hold.filter(i=>okFish(i)&&FI[i.id].tw).length;if(n.it)return allIt(n.it);if(n.get)return allIt(n.get);if(n.enc)return S.fl['enc_'+n.enc]?1:0;if(n.photo)return S.photo[n.photo]?1:0;if(n.night)return Math.floor(S.night-(S.fl['n_'+(q&&q.id)]||0));if(n.book)return bookN();if(n.bottles)return S.bottles.length;if(n.hull)return S.hull;return 0}
const nWant=n=>n.night||n.book||n.bottles||n.hull||n.n||1;
const met=q=>q.need.every(n=>nHave(n,q)>=nWant(n));
function pay(q){for(const n of q.need){const take=f=>{const l=S.hold.filter(f).sort((a,b)=>priceOf(a,'kandil')-priceOf(b,'kandil'));for(let k=0;k<nWant(n);k++)dropItem(l[k])};if(n.fish)take(i=>i.id===n.fish&&okFish(i));else if(n.any)take(i=>okFish(i)&&FI[i.id].h===n.any);else if(n.tw)take(i=>okFish(i)&&FI[i.id].tw);else if(n.it)takeIt(n.it,n.n,1);else if(n.get)takeIt(n.get,1,1)}}
function give(id){if(!addItem(id))S.shed.push({u:S.uid++,id,a:0,x:0,y:0,r:0})}
function reward(r){if(r.coin)S.coin+=r.coin;if(r.cog)S.cog+=r.cog;if(r.item)r.item.forEach(give);if(r.shard!=null)S.shards=Math.max(S.shards,r.shard+1);if(r.calm)S.calm+=r.calm}
const sideOpen=q=>!S.side[q.id]&&S.main>=q.m&&(!q.shr||true);
/* what somebody has to say now: [{t:'main'|'mainend'|'side'|'sideend', q}] */
function talks(who){const o=[],q=MAIN[S.main];if(q&&!S.told&&q.at===who)o.push({t:'main',q});if(q&&S.told&&q.to===who&&met(q))o.push({t:'mainend',q});for(const s of SIDE){if(s.shr)continue;if(S.side[s.id]===1&&(s.to||s.at)===who&&met(s))o.push({t:'sideend',q:s});else if(sideOpen(s)&&s.at===who&&S.main>0)o.push({t:'side',q:s})}return o}
function begin(e){const q=e.q;if(q.give)q.give.forEach(give);if(e.t==='main')S.told=1;else{S.side[q.id]=1;if(q.need.some(n=>n.night))S.fl['n_'+q.id]=S.night}EV('quest',q)}
function finish(e){const q=e.q;if(!met(q))return false;pay(q);reward(q.rew);if(e.t==='mainend'){S.main++;S.told=0}else S.side[q.id]=2;EV('questend',q);return true}
const shrineQ=p=>SIDE.find(q=>q.shr===p&&S.side[q.id]!==2);
const encDone=r=>{S.fl['enc_'+r]=1;EV('enc',r)};
const encOpen=r=>{const q=MAIN[S.main];return!!(q&&S.told&&q.need.some(n=>n.enc===r)&&!S.fl['enc_'+r]&&q.need.every(n=>n.enc||!n.it||S.main!==12||nHave(n)>=nWant(n)))};
const sideDone=()=>SIDE.filter(q=>S.side[q.id]===2).length;
/* ---------- the tongue ---------- */
function canPower(i){return S.shards>i&&!(i===4&&S.holes.length>=HULLS[S.hull-1].hp)}
function usePower(i){S.uses++;if(i===0){const f=S.hold.filter(okFish).sort((a,b)=>priceOf(a,'kandil')-priceOf(b,'kandil'))[0];if(f)f.a=99;else dreadUp(10)}else if(i===2){advance(6,{rest:1});dreadUp(15)}else if(i===3)dreadUp(22);else if(i===4){const p=S.passive;const g=S.hold.filter(q=>GEAR[q.id]&&GEAR[q.id].k==='plate');g.forEach(dropItem);S.passive=0;damage('toll');S.passive=p;S.hold.push(...g)}}
/* a photograph of something the errands ask for */
const shoot=k=>{if(!S.photo[k]){S.photo[k]=1;EV('photo',k)}};
/* ---------- the save ---------- */
const pack=()=>JSON.stringify(S);
function unpack(s){const o=JSON.parse(s);if(!o||typeof o!=='object'||!Array.isArray(o.hold)||typeof o.clock!=='number')throw Error('save');if(o.v>VER)throw Error('newer');const f=fresh(),n=Object.assign(f,o);n.st=Object.assign(fresh().st,o.st);n.v=VER;n.hold=n.hold.filter(i=>DEF(i.id));n.shed=n.shed.filter(i=>DEF(i.id));return n}
