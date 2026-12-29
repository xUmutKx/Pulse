/* plays every home from the first box to the last door, through the game's own hands. bot.js [from] [to] */
const[,,a0=0,a1=9]=process.argv;require('./b.js').go(async open=>{const p=await open({d:1});await p.waitForTimeout(1500);await p.evaluate(()=>{for(const k of['first','rooms','marks','key'])Guide.mark(k);OPT.snd=OPT.mus=0;saveOpt();OPT.soft=1});let sec=0;
 for(let h=+a0;h<=+a1;h++){const t0=Date.now();const r=await p.evaluate(async h=>{const nap=n=>new Promise(r=>setTimeout(r,n)),until=async f=>{for(let i=0;i<2000&&!f();i++)await nap(15)};for(let i=0;i<h;i++)S.homes[HOMES[i].k]??={i:{},done:1,log:[]};
  openHome(h);await until(()=>P&&P.R&&P.loading===0);Veil.close();
  // an answer made with what the others left standing
  const all=P.items.filter(i=>!i.pre),lists=P.lists.map(l=>l.map(i=>({...i})));const sol=Rules.solve(P.rooms,all.map(i=>({id:i.id,n:i.n,only:i.only,room:i.room})),{lists,tries:60});if(sol.left.length)return'NO ANSWER '+sol.left.map(i=>i.id);
  const goal=new Map();sol.lists.forEach((l,ri)=>l.forEach(i=>goal.set(i.n,{...i,ri})));let near=0,forced=[],moves=0;
  for(let round=0;round<40&&P.left;round++){for(let q=0;q<P.defs.length;q++){const ri=(q)%P.defs.length;if(P.cur!==ri||P.loading){await P.enter(ri);await until(()=>P.loading===0)}
    const work=[...P.queue[ri].map(i=>[i,'box']),...P.tray.map(i=>[i,'tray'])];for(const[i,from]of work){const g=goal.get(i.n);if(g.ri!==ri||g.on!=null&&P.roomOf(P.byN.get(g.on))!==ri){if(from==='box'){HOLD.take(i,from,5,innerHeight-20,1);HELD.dirty=1;HOLD.drop()}continue}
      const s=P.R.byId[g.s];if(s.g&&!P.R.isOpen(s))P.toggle(P.R.doors.find(d=>d.id===s.g));if(s.ng&&!P.R.isOpen(s))P.toggle(P.R.doors.find(d=>d.id===s.ng));
      if(!HOLD.take(i,from,0,0,1))return'cannot take '+i.id;HELD.r=g.r;const[tx,ty]=P.R.px(g.x,g.y,g.z);let ok=0;for(const[dx,dy]of[[0,0],[0,4],[0,-4],[5,0],[-5,0],[0,9],[0,-9],[9,5],[-9,5],[9,-5],[-9,-5],[14,0],[-14,0]]){const b=Rules.seek(P.R,i,tx+dx,ty+dy,g.r,P.lists[ri],{lim:26});if(b&&b.s.id===g.s){HELD.place=b;ok=1;break}}
      if(ok){const o=HELD.place.o;HELD.place={s:HELD.place.s,o:{...g}};near++}else{forced.push(i.id+'>'+s.t[0]);HELD.place={s,o:{...g}}}HELD.dirty=0;const sk=HOLD.seek;HOLD.drop();moves++}
    }await nap(20)}
  const w=P.wrong().map(q=>q.i.id);if(P.cur!==0){await P.enter(0);await until(()=>P.loading===0)}P.mark(1);const fin=P.fin;let end='-';if(fin){finish();await nap(900);end=Veil.name}save(1);
  return JSON.stringify({home:h+1,moves,near,forced,left:P.left,wrong:w,fin,end,log:P.log.length,bytes:localStorage.koliler.length,sprites:SPR.size})},h);console.log(r,(Date.now()-t0)+'ms');if(!r.includes('"end":"done"'))throw Error('stuck in home '+(h+1));if(h===0||h===6||h===9)await p.shot('bot'+(h+1))}
 const t=await p.evaluate(()=>{const a=FT.slice().sort((x,y)=>x-y);return[Object.keys(S.stick),a[a.length>>1],a[a.length*.95|0]]});console.log(JSON.stringify(t));
 // shut and open again
 const a=await p.evaluate(()=>{save(1);return JSON.stringify(S.homes.h10.i)});await p.reload();await p.waitForTimeout(2500);const b=await p.evaluate(()=>{openHome(9);return new Promise(r=>setTimeout(()=>{P.keep();r(JSON.stringify(P.st.i))},4000))});console.log('same after reopening',a===b);if(a!==b)throw Error('save differs');require('fs').writeFileSync('/tmp/claude-0/-home-user-Pulse/2ae7cffc-bdb0-54fb-91e9-a8e13a0bb9ce/scratchpad/indie/koliler/save.json',await p.evaluate(()=>{Veil.close();save(1);return localStorage.koliler}))})
