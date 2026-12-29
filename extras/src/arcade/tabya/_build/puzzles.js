/* Makes puzzles.js: one-turn boards with a stored answer. node _build/puzzles.js [count] [first seed].
   A board is kept only if the answer was found by search AND a full search over every order of one machine
   (for the harder half: of every two machines, in both orders) finds none, so all of it has to be used. */
const fs=require('fs'),path=require('path');const R=require('../rules.js'),D=require('../data.js'),RUN=require('../run.js'),BOT=require('../_test/bot.js');
const PZ=require('./pack.js');const N=+process.argv[2]||44,out=[],t0=Date.now();let seed=+process.argv[3]||1;
const good=(p,z)=>PZ.check(p,p.s,z);const res=s=>{const z=R.clone(s);R.light=1;R.resolve(z);return z};
function lone(p,n){const ids=p.s.u.filter(u=>u.s===0).map(u=>u.i);if(good(p,res(p.s)))return 0;const first=[];for(const i of ids){const seen=new Set();for(const q of BOT.options(p.s,R.byId(p.s,i))){const h=R.hash(q.s);if(seen.has(h))continue;seen.add(h);if(good(p,res(q.s)))return 1;first.push([i,q.s])}}
 if(n<2)return 2;for(const[i,s]of first)for(const j of ids)if(j!==i){const u=R.byId(s,j);if(!u||u.wr)continue;const seen=new Set();for(const q of BOT.options(s,u)){const h=R.hash(q.s);if(seen.has(h))continue;seen.add(h);if(good(p,res(q.s)))return 2}}return 3}
const byG={safe:0,kill:0,both:0},byS={};
while(out.length<N&&seed<200000){const k=seed++,o={r:k*7919+13};const diff=[0,1,1,2][RUN.ri(o,4)],isl=RUN.ri(o,4),sq=RUN.ri(o,10);if((byS[sq]||0)>=Math.ceil(N/10)+1)continue;const env=RUN.pick(o,['none','none',...D.ISL[isl].env]);
 const run=RUN.start({seed:k,diff,squad:sq,pilot:'mira'});run.team[0].p=null;run.team[1].p=run.team[2].p=null;for(const t of run.team)for(const w of t.w)w.on=1;
 const lvl=RUN.ri(o,3),pool=RUN.POOLS(o,lvl).filter(q=>!D.F[q].egg&&!D.F[q].au);let s;try{s=RUN.muster(run,{seed:k*31,isl,lvl,diff,k:'mill',env,pool})}catch(e){continue}
 s.obj=null;s.nospawn=1;s.sp=[];s.max=99;s.grid=3;s.gmax=3;s.turn=2;s.pas=RUN.pas(run);for(const u of s.u)u.pn='';RUN.begin(s);if(s.over)continue;const foes=s.u.filter(u=>u.s===1);if(foes.length<2||foes.length>4||foes.some(u=>u.egg||u.minor||u.au)||s.u.some(u=>u.s===2))continue;for(const u of s.u)if(u.s===0){u.mvd=u.act=0}
 const f=R.forecast(s);if(f.lost<1)continue;const l=BOT.turn(s,{wide:26});const z=R.clone(s);let ok=l.length>0;for(const a of l)if(!R.act(z,a))ok=false;if(!ok)continue;const e=res(z);const lost=e.sc.lost-s.sc.lost,left=e.u.filter(u=>u.s===1&&!u.dead).length,wr=e.u.some(u=>u.s===0&&u.wr);if(wr)continue;
 const g=left===0&&lost===0?'both':left===0?'kill':lost===0?'safe':null;if(!g)continue;const want=N/3;if(g==='safe'&&byG.safe>want*1.25||g==='both'&&byG.both>want*1.6)continue;if(g==='safe'&&f.lost<2)continue;
 const p={g,s:PZ.un(PZ.pk(s)),a:l};if(R.hash(p.s)!==R.hash(s))throw Error('packing');if(!good(p,e))continue;const hard=out.length>=N/2;const n=lone(p,hard?2:1);if(n<(hard?3:2))continue;
 /* how often blind play would do it */let hit=0;const rn={r:k};for(let i=0;i<1500;i++){let q=p.s;for(const j of RUN.shuf(rn,p.s.u.filter(u=>u.s===0).map(u=>u.i))){const u=R.byId(q,j);if(!u||u.wr)continue;const c=BOT.options===0?[]:null;const rs=[u.c,...(R.canMove(q,u)?R.reach(q,u).keys():[])];const to=RUN.pick(rn,rs);const y=R.clone(q);if(to!==u.c)R.act(y,{a:'m',i:j,c:to});const v=R.byId(y,j);if(v&&!v.wr){const ks=v.w.map((_,m)=>m).filter(m=>R.canUse(y,v,m));if(ks.length){const m=RUN.pick(rn,ks),tg=R.targets(y,v,m);if(tg.length)R.act(y,{a:'w',i:j,s:m,c:RUN.pick(rn,tg)})}}q=y}if(good(p,res(q)))hit++}
 if(hit>30)continue;byG[g]++;byS[sq]=(byS[sq]||0)+1;out.push({g,s:PZ.pk(s),a:l,n,hit,sq});console.log(out.length,'seed',k,g,'squad',sq,'foes',foes.length,'needs',n,'blind',hit+'/1500',((Date.now()-t0)/1000|0)+'s')}
out.sort((a,b)=>a.n-b.n||b.hit-a.hit);
const src=fs.readFileSync(path.join(__dirname,'pack.js'),'utf8').replace(/\nif\(typeof module[\s\S]*$/,'');
fs.writeFileSync(path.join(__dirname,'../puzzles.js'),'/* Redoubt: one-turn boards, made and proved by _build/puzzles.js. n: machines that are needed. */\n'+src.replace(/^\/\*.*\*\/\n/,'')+'\nPUZZLES.l=[\n'+out.map(p=>JSON.stringify({g:p.g,n:p.n,a:p.a,s:p.s})).join(',\n')+'];\nif(typeof module!==\'undefined\')module.exports=PUZZLES;\n');
