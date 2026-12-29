/* A player that looks one turn ahead: tries orders on copies, asks the forecast, takes the best. */
const R=require('../rules.js'),D=require('../data.js'),RUN=require('../run.js');
const perms=[[0,1,2],[0,2,1],[1,0,2],[1,2,0],[2,0,1],[2,1,0]];
function value(s){const o=R.clone(s);R.resolve(o);let v=0;v+=o.grid*(o.grid<3?34:22);if(o.over==='lose')v-=600;for(const u of o.u){if(u.s===1)v-=u.minor?2:6+u.hp*2.2+(u.ld?6:0)+(u.au?5:0)-(u.fi?2.5:0)-(u.ac?1.5:0)-(u.ic?3:0);else if(u.s===0){if(u.guest)continue;v+=u.wr?-46:u.hp*(u.hp<2?8:4);if(!u.wr){v-=(u.fi?4:0)+(u.ac?5:0)+(u.ic?4:0)}}}
 for(const g of o.obj?o.obj.list:[]){const st=RUN.goalState(o,g,o.over?1:0);v+=st==='done'?16:st==='lost'?-14:0;const n=RUN.goalNow(o,g);if(n&&g.n&&(g.k==='kill'||g.k==='block'||g.k==='rocks'||g.k==='drown'||g.k==='barrels'))v+=10*Math.min(1,n/g.n)}
 v+=o.sc.kill*4;for(const u of o.u)if(u.s===0&&!u.wr&&u.c>=0){let n=9;for(const f of o.u)if(f.s===1)n=Math.min(n,R.dist(u.c,f.c));v-=n*.25;if(s.smoke[u.c])v-=3}
 return v}
/** All that one machine can do now, as lists of orders. */
function options(s,u,rng,few){const out=[];const cells=[u.c];if(R.canMove(s,u))for(const c of R.reach(s,u).keys())cells.push(c);
 for(const c of cells){let q=s,pre=[];if(c!==u.c){q=R.clone(s);if(!R.act(q,{a:'m',i:u.i,c}))continue;pre=[{a:'m',i:u.i,c}]}const v=R.byId(q,u.i);if(!v)continue;let any=0;
  if(!v.wr)for(let k=0;k<v.w.length;k++)if(R.canUse(q,v,k)){for(const g of R.targets(q,v,k)){const w=D.W[v.w[k].id];
    /* a blow at nothing is not worth a try */
    if(w.k!=='wind'&&w.k!=='self'&&w.k!=='leap'&&w.k!=='any'&&w.k!=='beam'){const p=R.par(v.w[k]);if(!R.K[w.k].foot(q,v.c,g,p).some(z=>R.at(q,z))&&!p.around&&!p.wings&&!p.put&&!p.lay&&!R.solid(q,g))continue}
    const z=R.clone(q);if(R.act(z,{a:'w',i:u.i,s:k,c:g})){out.push({s:z,l:[...pre,{a:'w',i:u.i,s:k,c:g}]});any=1}}}
  if(!v.wr&&!v.act&&(v.hp<v.mx||v.fi||v.ac||v.ic)){const z=R.clone(q);if(R.act(z,{a:'r',i:u.i}))out.push({s:z,l:[...pre,{a:'r',i:u.i}]})}
  out.push({s:q,l:pre})}
 return out}
function turn(s,o={}){const wide=o.wide||4;const ids=s.u.filter(u=>u.s===0&&!u.wr&&!u.dead).map(u=>u.i);let beam=[{s,l:[],did:[],v:value(s)}],best=beam[0];
 for(let d=0;d<ids.length;d++){const next=[],seen=new Set();for(const b of beam)for(const i of ids)if(!b.did.includes(i)){const u=R.byId(b.s,i);if(!u||u.wr){next.push({s:b.s,l:b.l,did:[...b.did,i],v:b.v});continue}for(const q of options(b.s,u)){const h=R.hash(q.s)+':'+[...b.did,i].sort();if(seen.has(h))continue;seen.add(h);let v=value(q.s);if(o.dull)v+=(o.rand()-.5)*o.dull;next.push({s:q.s,l:[...b.l,...q.l],did:[...b.did,i],v})}}
  next.sort((a,b)=>b.v-a.v);beam=next.slice(0,wide);if(beam[0]&&beam[0].v>best.v)best=beam[0];if(!beam.length)break}
 return best.l}
/** Plays a battle to its end. Checks on the way that the forecast says exactly what comes. */
function battle(s,o={}){RUN.begin(s);let t=0;while(!s.over&&t++<20){const l=turn(s,o);for(const a of l)if(!R.act(s,a))throw new Error('refused '+JSON.stringify(a));
  const f=R.forecast(s),q=R.clone(s);R.resolve(q);if(R.hash(f.s)!==R.hash(q)||f.lost!==s.grid-q.grid)throw new Error('forecast differs');R.act(s,{a:'e'});if(!s.over){for(const k of['grid','turn'])if(f.s[k]!==s[k])throw new Error('forecast differs '+k)}check(s)}if(!s.over)throw new Error('no end');return s}
function check(s){const seen={};for(const u of s.u){if(u.dead)throw new Error('dead left');if(u.c<0)continue;if(seen[u.c])throw new Error('two on one square '+u.kind+' '+seen[u.c]);seen[u.c]=u.kind;if(R.solid(s,u.c))throw new Error('inside a wall '+u.kind+JSON.stringify(u));if(!u.fl&&!u.ms&&s.ter[u.c]!==0&&!R.open(s,u.c))throw new Error('stands on '+s.ter[u.c]+' '+u.kind);if(!u.wr&&u.hp<=0)throw new Error('no health '+u.kind)}if(s.grid<0)throw new Error('grid')}
/** Spends stars and cores the plain way. */
function spend(run){let again=1;while(again){again=0;if(run.grid<=3&&RUN.buy(run,'spring'))again=1;else if(run.shop.gift){const g=run.shop.gift;RUN.buy(run,'gift',run.grid<=3?2:1);again=1}else if(run.stars>=3&&RUN.buy(run,'core'))again=1;else if(run.grid<6&&RUN.buy(run,'spring'))again=1}}
function tune(run){for(let k=0;k<9&&RUN.free(run)>0;k++){let did=0;for(const wh of['a','b'])for(let i=0;i<3&&!did;i++)for(let w=0;w<run.team[i].w.length&&!did;w++)if(!run.team[i].w[w][wh]&&RUN.wire(run,i,wh,w))did=1;for(let i=0;i<3&&!did;i++)if(!run.team[i].hpUp&&RUN.wire(run,i,'hp'))did=1;if(!did)break}}
/** A whole run over [n] islands and the finale. */
function play(o){const run=RUN.start(o);const n=o.isles||2,order=RUN.shuf({r:o.seed+5},[0,1,2,3]).slice(0,n);const log=[];
 const fight=sp=>{const s=RUN.muster(run,sp);battle(s,o);const out=RUN.book(run,sp,s);log.push([sp.k,sp.env,out.win?1:0,s.sc.lost,out.stars,run.grid,out.fallen.length]);return out};
 for(const id of order){const I=RUN.openIsle(run,id);const l=RUN.shuf({r:o.seed+id},[0,1,2,3,4,5,6]).slice(0,4);for(const i of[...l,'boss']){tune(run);const out=fight(i==='boss'?I.boss.sp:I.reg[i].sp);if(!out.win)return{run,log,won:0};RUN.placeDone(run,i,out)}spend(run)}
 for(const k of[1,2]){tune(run);const out=fight(RUN.finale(run,k));if(!out.win)return{run,log,won:0,fin:k}}
 run.won=1;return{run,log,won:1}}
module.exports={turn,battle,play,value,options,check};
if(require.main===module){const[a,b,c,w]=process.argv.slice(2).map(Number);const N=a||4;for(let df=0;df<4;df++){if(b>=0&&df!==b&&process.argv[3]!=='x')continue;let won=0,t0=Date.now(),depth=0;for(let i=0;i<N;i++){const q=play({seed:1000+i*77,diff:df,squad:i%10,wide:w||3,isles:c||2});won+=q.won;depth+=q.log.length;if(process.env.V)console.log(i%10,q.won,q.log.map(l=>l[0][0]+l[3]+(l[6]?'x':'')).join(' '),'g',q.run.grid,'c',q.run.cores)}console.log('diff',df,'won',won+'/'+N,'battles',(depth/N).toFixed(1),((Date.now()-t0)/N/1000).toFixed(1)+'s/run')}}
