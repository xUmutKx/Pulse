/* Redoubt: boards, battles in a row, the shop, goals. Plain data in, plain data out; the screens only show it. */
const RUN=(()=>{
const D=typeof DATA!=='undefined'?DATA:require('./data.js'),R_=typeof R!=='undefined'?R:require('./rules.js');
const{T,X,Y,C,step,at,open,dist}=R_;
const ri=(o,n)=>R_.rnd(o)*n|0,pick=(o,l)=>l[ri(o,l.length)],shuf=(o,l)=>{l=l.slice();for(let i=l.length-1;i>0;i--){const j=ri(o,i+1);[l[i],l[j]]=[l[j],l[i]]}return l};
/* calm, steady, hard, merciless */
const DIFF=[{n:['Calm','Sakin'],start:[2,2,3,3],rate:[1,1,1,2],cap:[4,4,5,5],el:[0,0,.1,.2],grid:7,mul:.5},
 {n:['Steady','Dengeli'],start:[2,3,3,3],rate:[1,1,2,2],cap:[4,5,5,6],el:[0,.06,.18,.3],grid:7,mul:1},
 {n:['Hard','Zor'],start:[3,3,3,4],rate:[1,2,2,2],cap:[5,5,6,6],el:[0,.15,.3,.5],grid:6,mul:1.5},
 {n:['Merciless','Amansız'],start:[3,3,4,4],rate:[2,2,2,3],cap:[5,6,7,7],el:[.1,.25,.5,.75],grid:5,mul:2}];

/* ---- a board ---- */
/** sp: {seed, isl, lvl, diff, k: errand, bonus, env, boss, pool, fin} */
function board(sp){
 for(let tr=0;tr<60;tr++){const s=R_.blank();s.r=(sp.seed+tr*7919)>>>0;const I=sp.isl,df=DIFF[sp.diff],lv=Math.min(3,sp.lvl);s.isl=I;s.diff=sp.diff;s.lvl=lv;s.pool=sp.pool.slice();s.rate=df.rate[lv];s.cap=df.cap[lv];s.elite=df.el[lv];s.max=sp.turns||4;s.grid=s.gmax=7;
  const g=(n,f,put)=>{const l=[];for(let c=0;c<64;c++)if(s.ter[c]===T.GROUND&&!keep[c]&&!at(s,c)&&f(c))l.push(c);for(let i=0;i<n&&l.length;i++){const c=l.splice(ri(s,l.length),1)[0];put(c)}};
  const keep={},near=(c,t)=>{for(let d=0;d<4;d++){const q=step(c,d);if(q>=0&&s.ter[q]===t)return 1}return 0};
  const grow=(n,t,f)=>{const l=[];g(1,f||(()=>1),c=>{s.ter[c]=t;l.push(c)});for(let k=0;l.length&&l.length<n&&k<60;k++){const q=step(pick(s,l),ri(s,4));if(q>=0&&s.ter[q]===T.GROUND&&!keep[q]&&(!f||f(q))){s.ter[q]=t;l.push(q)}}};
  const obj={list:[],cells:[],k:sp.k};
  if(sp.k==='wagon'){const x=2+ri(s,4);for(let y=0;y<8;y++){keep[C(x,y)]=1;s.dec[C(x,y)]=8}R_.make(s,'wagon',C(x,0));obj.list.push({k:'wagon',r:sp.r||'star'},{k:'arrive',r:'star'})}
  /* water and holes */
  if(I===0){if(ri(s,3)||sp.k==='dam'){const x=1+ri(s,6);if(sp.k==='dam'){const x2=2+ri(s,4);for(let y=0;y<8;y++)if(ri(s,5)&&y!==3&&y!==4)s.dec[C(x2,y)]=9;const c=C(x2,ri(s,2)*7);R_.make(s,'dam',c);obj.list.push({k:'dam',r:sp.r||'star'})}else grow(4+ri(s,4),T.WATER,c=>X(c)>=2)}}
  if(I===1){grow(3+ri(s,3),T.SAND);grow(4+ri(s,3),T.SAND);if(ri(s,2))grow(2+ri(s,3),T.CHASM,c=>X(c)>=3)}
  if(I===2){grow(4+ri(s,4),T.ICE);grow(3+ri(s,3),T.WATER,c=>X(c)>=2);for(let c=0;c<64;c++)if(s.ter[c]===T.ICE)s.thp[c]=2}
  if(I===3){grow(2+ri(s,3),T.CHASM,c=>X(c)>=3);grow(3,T.WATER,c=>X(c)>=3);for(let c=0;c<64;c++)if(s.ter[c]===T.WATER)s.acid[c]=1;g(3+ri(s,3),()=>1,c=>{s.acid[c]=1})}
  if(I===4){grow(4+ri(s,3),T.LAVA,c=>X(c)>=2);if(sp.fin===2)grow(4,T.CHASM,c=>X(c)>=3);else if(ri(s,2))grow(3,T.LAVA,c=>X(c)>=4)}
  if(sp.env==='belt'){const y=1+ri(s,2),y2=5+ri(s,2);for(let x=0;x<8;x++)for(const[r,d]of[[y,1],[y2,3]]){const c=C(x,r);if(s.ter[c]===T.GROUND&&!keep[c]&&!at(s,c)){s.belt[c]=d+1;s.acid[c]=0;keep[c]=1}}}
  /* the village */
  const hx=c=>X(c)>=1&&X(c)<=6&&!(sp.fin&&X(c)<2);
  if(sp.k==='mill'||sp.k==='boss'||sp.k==='wells')g(sp.k==='wells'?2:1,c=>X(c)>=2&&X(c)<=5&&Y(c)>=1&&Y(c)<=6,c=>{s.ter[c]=T.HOUSE;s.thp[c]=1+(sp.k!=='wells');s.dec[c]=sp.k==='boss'?13:sp.k==='mill'?11:12;obj.cells.push(c);obj.list.push({k:'keep',c,r:obj.list.length?'star':sp.r||'star'})});
  const nh=(sp.fin===2?3:5+ri(s,2))-obj.cells.length;let last=-1;for(let i=0;i<nh;i++)g(1,c=>hx(c)&&(i%2&&last>=0?dist(c,last)===1:!near(c,T.HOUSE))&&!at(s,c),c=>{s.ter[c]=T.HOUSE;s.thp[c]=1+(ri(s,5)<3?1:0);s.dec[c]=ri(s,4);last=c});
  /* rock, wood, sand */
  g(I===4?3:3+ri(s,3),c=>1,c=>{s.ter[c]=T.ROCK;s.thp[c]=2;s.acid[c]=0});
  if(I===0)g(5+ri(s,5),()=>1,c=>{s.ter[c]=T.FOREST});else if(I===1)g(1+ri(s,2),()=>1,c=>{s.ter[c]=T.FOREST});else if(I===2)g(2+ri(s,3),()=>1,c=>{s.ter[c]=T.FOREST});
  /* what the errand needs */
  const fr=(lo,hi)=>c=>X(c)>=lo&&X(c)<=hi&&!s.acid[c]&&!s.belt[c];
  if(sp.k==='cannon')g(1,fr(2,4),c=>{const u=R_.make(s,'cannon',c,{ms:1});obj.list.push({k:'alive',i:u.i,r:sp.r||'star'})});
  if(sp.k==='spare')g(2,fr(2,5),c=>{const u=R_.make(s,'sleeper',c);obj.list.push({k:'alive',i:u.i,r:obj.list.length?'star':sp.r||'star'})});
  if(sp.k==='barrels'){g(2,fr(2,6),c=>{R_.make(s,'barrel',c)});obj.list.push({k:'barrels',n:2,r:sp.r||'star'})}
  if(sp.k==='crates'){g(1,fr(2,5),c=>{s.item[c]=3});obj.list.push({k:'crate',r:'core'})}
  if(sp.fin===2)g(1,c=>X(c)>=2&&X(c)<=4&&Y(c)>=2&&Y(c)<=5,c=>{R_.make(s,'bomb',c);s.hold=1;obj.list.push({k:'bomb'})});
  /* foes */
  const n=df.start[lv]+(sp.fin?1:0);const fc=c=>X(c)>=4+(ri(s,2)&&n<5?1:0)&&!near(c,-1)&&!s.belt[c];
  if(sp.boss)g(1,c=>X(c)>=5,c=>{const u=R_.foe(s,sp.boss,c);if(sp.diff===0)u.hp=u.mx=u.mx-1;if(sp.diff>1){u.hp++;u.mx++}if(lv>1){u.hp++;u.mx++}u.mark=1;obj.list.push({k:'boss',r:'star'})});
  for(let i=0;i<n;i++)g(1,fc,c=>{const q=R_.draw(s);const u=R_.foe(s,q.k,c,q.el);if(sp.k==='hunt'&&!i){if(!u.el&&!u.au){u.hp++;u.mx++}u.mark=1;u.tag=1;obj.list.push({k:'hunt',r:sp.r||'star'})}});
  if(sp.bonus)obj.list.push(Object.assign({r:'star'},sp.bonus));
  if(sp.env&&sp.env!=='none'){s.env={k:sp.env,c:[],n:{bolt:3,rock:4,vent:4,frost:6,sink:2+(sp.fin?1:0)}[sp.env]}}
  s.obj=obj;
  /* a fair board: room to stand, most ground in one piece, everything asked for is there */
  if(deployCells(s).length<8||sp.k!=='none'&&!sp.fin&&!obj.list.length||sp.boss&&!s.u.some(u=>u.ld)||sp.fin===2&&!s.hold)continue;if(sp.k==='wells'&&obj.cells.length<2||sp.k==='spare'&&obj.list.filter(o=>o.k==='alive').length<2)continue;
  let hp=0;for(let c=0;c<64;c++)if(s.ter[c]===T.HOUSE)hp+=s.thp[c];if(hp<(sp.fin===2?3:6))continue;
  const seen={},st=[deployCells(s)[0]];let k=0,all=0;while(st.length){const c=st.pop();if(seen[c])continue;seen[c]=1;k++;for(let d=0;d<4;d++){const q=step(c,d);if(q>=0&&open(s,q)&&!seen[q])st.push(q)}}for(let c=0;c<64;c++)if(open(s,c))all++;if(k<all*.8)continue;
  s.houses=hp;return s}
 return null}
const deployCells=s=>{const l=[];for(let c=0;c<64;c++)if(X(c)<=2&&open(s,c)&&!at(s,c)&&!s.fire[c]&&!s.acid[c]&&!s.belt[c]&&s.item[c]!==3)l.push(c);return l};
/** Where the machines stand unless one says otherwise. */
const autoPlace=s=>{const l=deployCells(s).map(c=>{let h=9;for(let q=0;q<64;q++)if(s.ter[q]===T.HOUSE)h=Math.min(h,dist(c,q));return{c,v:X(c)*1.2-h*.4-Math.abs(Y(c)-3.5)*.25}}).sort((a,b)=>b.v-a.v),o=[];for(const q of l)if(o.every(c=>dist(c,q.c)>1)&&o.length<3)o.push(q.c);for(const q of l)if(o.length<3&&!o.includes(q.c))o.push(q.c);return o};
/** Objective: 'done', 'lost', or 'open'; at the end nothing stays open. */
function goalState(s,o,end){const k=o.k,c=s.sc,E=(ok,lost)=>lost?'lost':end?ok?'done':'lost':ok&&o.k!=='hull'&&o.k!=='grid'&&o.k!=='keep'&&o.k!=='alive'&&o.k!=='wagon'&&o.k!=='bomb'?'done':'open';
 if(k==='keep')return E(1,s.ter[o.c]!==T.HOUSE);if(k==='alive'){const u=R_.byId(s,o.i);return E(1,!u||u.wr||u.dead)}
 if(k==='wagon')return E(1,!s.sc.away&&!s.u.some(u=>u.kind==='wagon'));if(k==='arrive')return E(c.away,!c.away&&!s.u.some(u=>u.kind==='wagon'));
 if(k==='bomb')return E(1,!s.u.some(u=>u.kind==='bomb'));if(k==='dam')return E(c.dam);if(k==='barrels')return E(c.barrel>=o.n);if(k==='crate')return E(c.crate,!c.crate&&!s.item.includes(3));
 if(k==='hunt'||k==='boss')return E(c.marked);if(k==='kill')return E(c.kill>=o.n);if(k==='grid')return E(c.lost<=o.n,c.lost>o.n);if(k==='hull')return E(c.hull<=o.n,c.hull>o.n);if(k==='block')return E(c.block>=o.n);if(k==='rocks')return E(c.rocks>=o.n);if(k==='drown')return E(c.drown>=o.n);return'open'}
const goalNow=(s,o)=>({kill:s.sc.kill,grid:s.sc.lost,hull:s.sc.hull,block:s.sc.block,rocks:s.sc.rocks,drown:s.sc.drown,barrels:s.sc.barrel||0})[o.k];

/* ---- a run ---- */
const pilot=(o,id)=>id?{id,n:P(id).n,x:0,lv:0,pk:[]}:{id:null,n:pick(o,D.FIRST)+' '+pick(o,D.LAST),x:0,lv:0,pk:[],f:100+ri(o,900)};const P=id=>D.P[id];
const PX=p=>{const l=[];if(!p)return l;if(p.id)l.push(D.P[p.id].x);for(const k of p.pk)l.push(D.PERK[k].x);return l};
const sumP=(p,k)=>PX(p).reduce((a,x)=>a+(x[k]||0),0);
const seat=(m)=>({m,p:null,hpUp:0,mvUp:0,w:D.M[m].w.map(id=>({id,on:D.W[id].cost===0?1:0,a:0,b:0}))});
const POOLS=(o,lvl)=>{const l=['clod','root','wisp','spit','lob'],b=shuf(o,l).slice(0,3),x=shuf(o,Object.keys(D.F).filter(k=>!D.F[k].base&&!D.F[k].au&&!D.F[k].ld&&D.F[k].lv<=lvl)).slice(0,lvl?3:2),c=shuf(o,Object.keys(D.F).filter(k=>D.F[k].au&&D.F[k].lv<=lvl)).slice(0,1);return[...b,...b,...x,...c]};
function bonusFor(o,sp){const l=[{k:'kill',n:[5,6,7,8][sp.lvl]-(sp.diff===0?1:0)+(sp.diff>1?1:0)},{k:'grid',n:1},{k:'hull',n:3},{k:'block',n:2+(sp.diff>1)},{k:'rocks',n:2}];if(sp.isl===0||sp.isl===2)l.push({k:'drown',n:1});return pick(o,l)}
/** One island: seven places, a leader. */
function island(run,id,lvl){const o={r:(run.seed^(id+1)*2654435761)>>>0},I=D.ISL[id];const pool=POOLS(o,lvl),kinds=shuf(o,I.kinds.concat(I.kinds.slice(0,1))),envs=shuf(o,I.env.concat(I.env.slice(0,3)));
 const rw=shuf(o,['spring','spring','core','star','star','star','star']);
 const reg=[];for(let i=0;i<7;i++){const sp={seed:(R_.rnd(o)*4294967296)>>>0,isl:id,lvl,diff:run.diff,k:kinds[i%kinds.length],env:envs[i%envs.length],pool,r:rw[i]};if(sp.k==='wagon'&&(sp.env==='belt'||sp.env==='tide'))sp.env='none';if(sp.k==='dam'&&sp.env==='tide')sp.env='none';sp.bonus=bonusFor(o,sp);sp.ppl=700+ri(o,1800);reg.push({sp,done:0})}
 const lead=shuf(o,Object.keys(D.F).filter(k=>D.F[k].ld&&D.F[k].lv<=lvl&&!(run.led||[]).includes(k)))[0]||'father';
 const boss={sp:{seed:(R_.rnd(o)*4294967296)>>>0,isl:id,lvl,diff:run.diff,k:'boss',env:'none',boss:lead,pool,bonus:{k:'grid',n:1},ppl:3200},done:0};
 return{id,lvl,reg,boss,left:4,lead,all:1}}
/** o: {seed, diff, squad (index or list of three machines), pilots:[ids], carry} */
function start(o){const run={v:1,seed:o.seed>>>0,r:(o.seed^0x5bd1e995)>>>0,diff:o.diff,sq:o.squad,mode:o.mode||'run',isl:[],done:[],cur:-1,grid:DIFF[o.diff].grid,gmax:7,stars:0,cores:0,team:[],bag:[],bench:[],ppl:0,kills:0,lost:0,wins:0,perfect:0,led:[],fallen:[],stat:{},phase:'world',fin:0,hist:[]};
 const ms=typeof o.squad==='number'?D.SQ[o.squad].m:o.squad;run.team=ms.map(seat);const first=o.carry?Object.assign({},o.carry):pilot(run,o.pilot||'mira');run.team[0].p=first;run.team[1].p=pilot(run);run.team[2].p=pilot(run);
 run.cores=coreGift(run);for(let i=0;i<4;i++)run.isl.push(null);return run}
const coreGift=run=>run.cores;
/** What a machine has wound up, and what is still free. Cores lie in one chest and may be moved between battles. */
const need=(t,w)=>{const q=D.W[w.id],off=q.cls!=='P'&&q.cls!==D.M[t.m].cls&&!D.M[t.m].w.includes(w.id)?1:0;return q.cost+off};
const used=run=>run.team.reduce((a,t)=>a+t.hpUp+t.mvUp+t.w.reduce((b,w)=>b+(w.on?need(t,w):0)+(w.a?D.W[w.id].a.c:0)+(w.b?D.W[w.id].b.c:0),0),0);
const total=run=>run.cores+run.team.reduce((a,t)=>a+(t.p&&!t.p.gone?sumP(t.p,'core'):0),0);
const free=run=>total(run)-used(run);
/** Turns one switch of a machine on or off: what: 'hp','mv','on','a','b'. */
function wire(run,ti,what,wi){const t=run.team[ti];let q,cost;if(what==='hp'){if(t.hpUp){t.hpUp=0;return true}if(free(run)<1)return false;t.hpUp=1;return true}if(what==='mv'){if(t.mvUp){t.mvUp=0;return true}if(free(run)<1)return false;t.mvUp=1;return true}
 const w=t.w[wi];if(!w)return false;q=D.W[w.id];if(what==='on'){if(w.on){if(need(t,w)===0)return false;w.on=w.a=w.b=0;return true}if(free(run)<need(t,w))return false;w.on=1;return true}
 if(!q[what]||!w.on)return false;if(w[what]){w[what]=0;return true}if(free(run)<q[what].c)return false;w[what]=1;return true}
const settle=run=>{/* nothing may stay wound without a core */for(const t of run.team){for(const w of t.w){if(free(run)>=0)return;w.b=0;if(free(run)>=0)return;w.a=0;if(free(run)>=0)return;if(need(t,w))w.on=0}t.hpUp=0;if(free(run)>=0)return;t.mvUp=0}};
function unit(s,t,c){const m=D.M[t.m],p=t.p,u={i:s.nid++,kind:t.m,s:0,c,hp:0,mx:0,mv:m.mv+t.mvUp+sumP(p,'mv'),fl:m.fl||sumP(p,'fl')?1:0,ar:m.ar||sumP(p,'ar')?1:0,ms:1,st:0,w:t.w.filter(w=>w.on).map(w=>({id:w.id,a:w.a,b:w.b})),q:null};u.mx=u.hp=m.hp+2*t.hpUp+sumP(p,'hp');for(const k of['sprint','shove','sh','after','clear','slip','mender','twice','ghost'])if(sumP(p,k))u[k]=1;if(p)u.pn=p.n;s.u.push(u);return u}
/** The board of a place with the machines on it; [cells] where they stand. Then the ground makes its first plan. */
function muster(run,sp,cells){const s=board(sp);s.grid=run.grid;s.gmax=run.gmax;(cells||autoPlace(s)).forEach((c,i)=>{const u=unit(s,run.team[i],c);u.slot=i});s.pas=pas(run);return s}
function pas(run){const o={};for(const t of run.team)for(const w of t.w)if(w.on&&D.W[w.id].k==='pas'){const q=R_.par(w).pas;for(const k in q)o[k]=Math.max(o[k]||0,q[k])}return o}
const begin=s=>{R_.plan(s);return s};
/** Books the end of a battle; answers what was won. */
function book(run,sp,s){const win=s.over==='win',out={win,list:[],stars:0,cores:0,spring:0,levels:[],fallen:[],lost:s.sc.lost,kill:s.sc.kill};
 run.grid=Math.max(0,s.grid);run.kills+=s.sc.kill;run.lost+=s.sc.lost;for(const k in s.sc)run.stat[k]=k==='best'?Math.max(run.stat[k]||0,s.sc[k]):(run.stat[k]||0)+(+s.sc[k]||0);
 for(const o of s.obj?.list||[]){const st=goalState(s,o,1);const ok=win&&st==='done';out.list.push({o,ok});if(ok&&o.r){if(o.r==='star')out.stars++;else if(o.r==='core')out.cores++;else out.spring++}}
 run.stars+=out.stars;run.cores+=out.cores;run.grid=Math.min(run.gmax,run.grid+out.spring);out.perfect=out.list.every(q=>q.ok);
 const share=s.houses?Math.max(0,1-(s.sc.lost/s.houses)):1;out.ppl=win?Math.round((sp.ppl||0)*share):0;run.ppl+=out.ppl;
 for(const u of s.u)if(u.slot!=null){const t=run.team[u.slot],p=t.p;if(!p)continue;if(u.wr){run.fallen.push(p.n);out.fallen.push(p);t.p=null;continue}if(win){p.x+=((u.xp||0)+1)*(sumP(p,'fast')?2:1);while(p.lv<2&&p.x>=[5,13][p.lv]){p.lv++;const l=Object.keys(D.PERK).filter(k=>!p.pk.includes(k));p.pk.push(pick(run,l));out.levels.push({p,k:p.pk[p.pk.length-1]})}}}
 settle(run);fillSeats(run);
 run.hist.push({k:sp.k,isl:sp.isl,win:win?1:0,kill:s.sc.kill,lost:s.sc.lost});if(win)run.wins++;if(run.grid<=0||!win)run.phase='over';return out}
function fillSeats(run){for(const t of run.team)if(!t.p&&run.bench.length)t.p=run.bench.shift()}
const openIsle=(run,id)=>{run.cur=id;if(!run.isl[id])run.isl[id]=island(run,id,run.done.length);run.phase='isle';const w=run.team.reduce((a,t)=>a+sumP(t.p,'wind'),0);run.grid=Math.min(run.gmax,run.grid+w);return run.isl[id]};
/** After a place: i 0..6, or 'boss'. */
function placeDone(run,i,out){const I=run.isl[run.cur];if(!out.win)return;const q=i==='boss'?I.boss:I.reg[i];q.done=out.perfect?2:1;if(!out.perfect)I.all=0;if(i!=='boss')I.left--;else{run.done.push(run.cur);run.led.push(I.lead);run.stars+=run.team.reduce((a,t)=>a+sumP(t.p,'star'),0);if(I.all)run.perfect++;run.shop=shop(run,I);run.phase='shop'}}
function shop(run,I){const own=run.bag.concat(...run.team.map(t=>t.w.map(w=>w.id)));const l=shuf(run,Object.keys(D.W).filter(k=>D.W[k].v&&!own.includes(k))).slice(0,4);const s={w:l.map(id=>({id,v:D.W[id].v,sold:0})),core:3,cores:2,spring:1,gift:null};if(I.all){const o=[];const used_=run.team.map(t=>t.p&&t.p.id).concat(run.bench.map(p=>p.id));const id=pick(run,Object.keys(D.P).filter(k=>!used_.includes(k)));o.push({k:'pilot',id},{k:'core',n:1},{k:'spring',n:2});s.gift=o}return s}
function buy(run,what,i){const h=run.shop;if(what==='w'){const q=h.w[i];if(!q||q.sold||run.stars<q.v)return false;run.stars-=q.v;q.sold=1;run.bag.push(q.id);return true}
 if(what==='core'){if(h.cores<1||run.stars<h.core)return false;run.stars-=h.core;h.cores--;run.cores++;return true}
 if(what==='spring'){if(run.stars<h.spring||run.grid>=run.gmax)return false;run.stars-=h.spring;run.grid++;return true}
 if(what==='gift'){const g=h.gift&&h.gift[i];if(!g)return false;h.gift=null;if(g.k==='core')run.cores+=g.n;else if(g.k==='spring')run.grid=Math.min(run.gmax,run.grid+g.n);else hire(run,pilot(run,g.id));return true}return false}
function hire(run,p){const t=run.team.find(t=>!t.p);if(t)t.p=p;else run.bench.push(p)}
/** A weapon from the chest onto a machine (two places), or back. */
function equip(run,ti,id){const t=run.team[ti],k=run.bag.indexOf(id);if(k<0||t.w.length>=2)return false;run.bag.splice(k,1);t.w.push({id,on:0,a:0,b:0});if(need(t,{id})===0)t.w[t.w.length-1].on=1;return true}
function unequip(run,ti,wi){const t=run.team[ti],w=t.w[wi];if(!w)return false;t.w.splice(wi,1);run.bag.push(w.id);return true}
const swapPilot=(run,ti,bi)=>{const t=run.team[ti],b=run.bench[bi];if(!b)return false;if(t.p)run.bench[bi]=t.p;else run.bench.splice(bi,1);t.p=b;settle(run);return true};
/** The last two boards. */
function finale(run,n){const o={r:(run.seed^0x77777*n)>>>0};return{seed:(R_.rnd(o)*4294967296)>>>0,isl:4,lvl:Math.max(1,run.done.length-1),diff:run.diff,k:'none',fin:n,env:n===1?'vent':'rock',pool:POOLS(o,Math.max(1,run.done.length-1)),turns:n===1?4:5,ppl:5000}}
const score=run=>Math.round((run.ppl+run.kills*40+run.perfect*2500+(run.won?6000+run.done.length*2500:0))*DIFF[run.diff].mul);
return{DIFF,board,deployCells,autoPlace,goalState,goalNow,start,island,openIsle,placeDone,muster,begin,book,shop,buy,equip,unequip,swapPilot,wire,need,used,total,free,finale,score,pilot,sumP,PX,hire,unit,seat,pick,shuf,ri,settle,pas,POOLS}})();
if(typeof module!=='undefined')module.exports=RUN;
