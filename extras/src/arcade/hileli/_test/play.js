// Plays the game in the browser as a finger does: only touches, on what the screen offers. node play.js [w] [h] [lang] [runs] [first] ; first=1 begins without having met the guide.
const B=require('./browser.js');const [,,w=390,h=844,lang='en-US',runs=2,first=0]=process.argv;
(async()=>{const x=await B();const p=await x.mk(+w,+h,lang,1);await p.evaluate(f=>{if(!f)P0.teach={done:1};P0.opt.speed=4;P0.opt.lite=1},+first);
 const tap=async id=>{const c=await p.evaluate(id=>{const h=HITS.find(q=>q.id===id);return h?[h.x+h.w/2,h.y+h.h/2]:null},id);if(!c)return false;const u=await p.evaluate(()=>SAFE.u);await p.touchscreen.tap(c[0]*u,c[1]*u);return true};
 let sc=0,idle=0,last='',seen={},n=0,t0=Date.now(),bad=0;const rnd=a=>a[Math.random()*a.length|0];
 for(let r=0;r<+runs;r++){await p.evaluate(()=>{const i=HITS.find(q=>q.id==='mn1')&&S?1:0;window.__m='mn'+i});await tap(await p.evaluate(()=>__m));await p.waitForTimeout(350);await tap('start');await p.waitForTimeout(500);let over=false,steps=0;
  while(!over&&Date.now()-t0<(+process.env.MS||55000)){steps++;n++;
   const s=await p.evaluate(()=>{const o={ids:HITS.map(q=>q.id),busy:busy||0,ph:S&&S.phase,tch:!!Tch.on,pg:PG.length,sel,pack:!!(S&&S.pack),n:S&&S.night,tb:S&&S.table,tip:tip&&tip.k,mv:S&&S.T&&S.T.moves.length,sc:S&&S.T&&S.T.score,co:S&&S.coins};
     if(o.ph==='play'&&!o.busy&&!o.pg&&!view){const l=legal(S);let best=null,bv=-1;for(const m of l){play(S,m);const v=evaluate(S,true).total-danger(S).length*6;undo(S);if(v>bv){bv=v;best=m}}o.best=best&&{i:best.i,to:best.to,p:S.T.pos[best.i],d:best.d};o.fore=S.T.moves.length?evaluate(S,true).total:0}return o});
   const key=JSON.stringify([s.ph,s.n,s.tb,s.mv,s.sc,s.co,s.pg,s.tip,s.tch,s.sel,s.ids.length]);if(key===last&&!s.busy){if(++idle>25){console.log('STUCK',key,s.ids.join(' ').slice(0,400));await p.screenshot({path:(process.env.OUT||'/tmp')+'/stuck.png'});bad++;over=true;break}}else idle=0;last=key;
   if(s.busy){await p.waitForTimeout(60);continue}
   seen[s.ph]=(seen[s.ph]||0)+1;
   if(s.tch){if(s.ids.includes('tcn')){await tap('tcn');await p.waitForTimeout(120);continue}const c=await p.evaluate(()=>{const r=Tch.on&&Tch.on.at&&Tch.on.at();if(!r)return null;if(HITS.find(q=>q.id==='ok'&&Math.abs(q.x-SAFE.l-r[0])<9&&q.w===r[2]))return'ok';return sel!==null&&S.T.pos[sel]<9?'pt5':S.T.moves.length?'pt6':'pt8'});if(c)await tap(c);await p.waitForTimeout(120);continue}
   if(s.pg){const c=s.ids.filter(q=>/^(pm|pd|pb)\d/.test(q));if(c.length&&idle<8){await tap(rnd(c));if(s.ids.includes('pko'))await tap('pko')}else await tap('x');await p.waitForTimeout(90);continue}
   if(s.pack){if(s.tip&&s.ids.includes('tb0')&&idle<6)await tap('tb0');else{const c=s.ids.filter(q=>/^pq/.test(q));if(c.length&&idle<6)await tap(rnd(c));else await tap('pskip')}await p.waitForTimeout(120);continue}
   if(s.ph==='pick'){await tap('sit');await p.waitForTimeout(150);continue}
   if(s.ph==='pay'){await tap('take');await p.waitForTimeout(150);continue}
   if(s.ph!=='shop')sc=0;if(s.ph==='shop'){if(++sc>14){await p.evaluate(()=>{tip=null});await p.waitForTimeout(120);await tap('go');await p.waitForTimeout(130);continue}if(s.tip&&s.ids.includes('tb0')&&Math.random()<.8){await tap('tb0');await p.waitForTimeout(100);if(Math.random()<.4)await p.evaluate(()=>{tip=null});continue}const c=s.ids.filter(q=>/^(sh|pa|rg)/.test(q)),it=s.ids.filter(q=>/^it/.test(q));if(steps%9&&c.length&&s.co>3)await tap(rnd(c));else if(it.length&&steps%9===4)await tap(rnd(it));else{await p.evaluate(()=>{tip=null});await p.waitForTimeout(40);await tap('go')}await p.waitForTimeout(130);continue}
   if(s.ph==='play'){if(s.tip){await p.evaluate(()=>{tip=null})}
     if(s.best&&idle<12){if(s.sel===null||await p.evaluate(b=>S.T.pos[sel]!==b,s.best.p))await tap('pt'+s.best.p);await p.waitForTimeout(70);if(await p.evaluate(()=>sel!==null))await tap('pt'+Math.max(0,s.best.to));await p.waitForTimeout(140)}else{await tap('ok');await p.waitForTimeout(200)}continue}
   if(s.ph==='lost'||s.ph==='won'){console.log('run',r,s.ph,'night',s.n,'table',s.tb+1,'steps',steps);over=true;await p.waitForTimeout(200);await tap('newr');await p.waitForTimeout(300)}
  }}
 console.log(JSON.stringify(seen),'taps',n,(Date.now()-t0)/1000+'s','errors',x.errs.length);console.log([...new Set(x.errs)].slice(0,8).join('\n'));await x.close();process.exitCode=bad||x.errs.length?1:0})().catch(e=>{console.error(e);process.exit(2)});
