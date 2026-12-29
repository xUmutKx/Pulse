/* Plays the real page with real pointer events and a fast clock.
   node bot.js [WxH] [en|tr] [mode] [days] [shotPrefix]   mode: good | poor | endless */
const{chromium}=require('/opt/node22/lib/node_modules/playwright');const path=require('path');
const[,,sz='390x844',lang='en',mode='good',days='31',pre='']=process.argv;
const inPage=()=>{Math.imul;window.BOT={log:[],linked:0,links:{},fail:[],n:0};
 const ev=(ty,x,y)=>cv.dispatchEvent(new PointerEvent(ty,{pointerId:1,clientX:x*Z,clientY:y*Z,bubbles:true,cancelable:true}));
 const run=s=>{for(let i=0;i<s*30;i++){NOW+=1/30;if(PAGE.tick)PAGE.tick(1/30);if(PAGE!==PLAY)break}HOT=[];PAGE.draw()};
 const tapAt=(x,y)=>{ev('pointerdown',x,y);ev('pointerup',x,y);HOT=[];PAGE.draw()};
 const tap=id=>{HOT=[];PAGE.draw();const b=HOT.find(b=>b.id===id);if(!b)return false;const n=HOT.length;let q=hit({x:b.x+b.w/2,y:b.y+b.h/2});if(q!==b)BOT.fail.push('covered '+id+' by '+(q&&q.id)+' day '+(G?G.day:S&&S.day));tapAt(b.x+b.w/2,b.y+b.h/2);return true};
 const drag=(x,y,X1,Y1)=>{ev('pointerdown',x,y);for(let i=1;i<=6;i++)ev('pointermove',x+(X1-x)*i/6,y+(Y1-y)*i/6);ev('pointerup',X1,Y1);HOT=[];PAGE.draw()};
 const quiet=()=>{for(let i=0;i<60&&G.bub.length;i++){run(.1);if(!tap('bub'))break}};
 const link=want=>{ // find two facts that contradict, on the real screen
  const F=allFacts(G.T,G.day,G.wanted);let pr=null;for(let i=0;i<F.length&&!pr;i++)for(let j=i+1;j<F.length;j++){const c=compare(F[i],F[j],G.T,G.day);if(c&&c.bad===want){pr=[F[i],F[j]];break}}if(!pr)return'nopair';
  if(!G.lens)tap('tlens');
  for(const f of pr){const src=f.key.split('.')[0];let k=null;if(['rule','cities','seals'].includes(src)){k='book';if(!find('book'))tap('tbook');const pg=bookPages(G.day).pages.findIndex(p=>p.rects.some(r=>r.k===f.key));if(pg<0)return'nopage '+f.key;for(let i=0;i<12&&G.book.p!==pg;i++){const p=find('book'),c=p.cv(),b=c.tabs[c.tabs.length-(G.book.p<pg?1:2)];raise(p);tapAt(BAG.desk.x+p.x+b.x+b.w/2,BAG.desk.y+p.y+b.y+b.h/2)}raise(find('book'))}else if(src==='wanted'){if(!find('want'))tap('twant');raise(find('want'))}else if(src==='pad'){if(!find('pad'))tap('tpad');raise(find('pad'))}
   let s=spots().find(s=>s.f.key===f.key);if(!s)return'nospot '+f.key;if(s.p)raise(s.p);s=spots().find(s=>s.f.key===f.key);
   /* move the paper so that the fact lies free on the desk */
   if(s.p&&(s.y<BAG.desk.y+4||s.y+s.h>BAG.desk.y+BAG.desk.h||s.x<BAG.desk.x||s.x+s.w>BAG.desk.x+BAG.desk.w))drag(clamp(s.x+4,BAG.desk.x+2,BAG.desk.x+BAG.desk.w-3),clamp(s.y+4,BAG.desk.y+3,BAG.desk.y+BAG.desk.h-3),BAG.desk.x+BAG.desk.w/2-10,BAG.desk.y+40);s=spots().find(q=>q.f.key===f.key);if(!s)return'lost '+f.key+' '+(G.papers.map(p=>p.kind+p.x+','+p.y));tapAt(s.x+s.w/2,s.y+s.h/2);const got=G.sel?G.sel.key:G.flash?G.flash.b:null;if(got!==f.key&&!(G.flash&&(G.flash.a===f.key||G.flash.b===f.key)))return'wrong spot '+f.key+' got '+got}
  if(!(G.flash&&G.flash.bad===want))return'no flash '+want+' '+JSON.stringify(G.flash)+pr.map(f=>f.key);BOT.linked++;BOT.links[want.split(':')[0]]=(BOT.links[want.split(':')[0]]||0)+1;for(const k of['tbook','twant','tpad'])if(find(k.slice(1))){raise(find(k.slice(1)));tap(k)}return'ok'};
 BOT.serve=skill=>{const T=G.T;BOT.n++;quiet();run(G.run?4:15);
  if(G.ask){const l=G.ask.o.map((o,i)=>i).filter(i=>!(G.ask.o[i].cost&&G.ask.o[i].cost(G.S)>G.S.money));tap('ask'+l[(BOT.n*7+3)%l.length]);run(.3);quiet()}
  if(G.phase!=='serve')return;if(T.talk){for(let i=0;i<8&&G.phase==='serve';i++){run(.4);const n=G.papers.find(p=>p.d.t==='note'&&!p.read&&!p.out);if(n)tapAt(BAG.desk.x+n.x+20,BAG.desk.y+n.y+20);else tap('tgive')}return}
  const W0=G.wanted,rule=hasRule('search',G.day)&&T.land==='kas';const codes=Object.keys(judge(T,G.day,W0)).filter(c=>c!=='identity');
  for(const c of codes){const r=link(c);if(r!=='ok')BOT.fail.push('day '+G.day+' '+T.name+' '+c+': '+r);run(.2);quiet()}
  if(G.offer.search)if(tap('search')){run(1.3);quiet()}if(G.offer.print)if(tap('print')){run(1.3);quiet()}if(G.lens)tap('tlens');
  const acts=['yes','no','hold'].filter(a=>a!=='hold'||G.day>=CAN.hold);if(G.offer.keep&&verdict(T,'yes',G.day,W0,{...G.st,kept:true})==null&&verdict(T,'yes',G.day,W0,G.st)!=null)tap('keep');
  let a=acts.find(a=>verdict(T,a,G.day,W0,G.st)==null);if(!a){BOT.fail.push('day '+G.day+' no right answer '+T.name+' '+JSON.stringify(codes)+acts.map(a=>verdict(T,a,G.day,W0,G.st)));a='no'}if(Math.random()>skill)a=a==='yes'?'no':'yes';
  if(a==='hold'){if(tap('hold'))return;BOT.fail.push('no hold button '+T.name+JSON.stringify(codes)+' day '+G.day);a='no'}
  if(hasUp('cord'))tap(a==='yes'?'tsy':'tsn');else{if(!G.tray)tap('tstamps');run(.3);tap(a==='yes'?'strue':'sfalse')}run(.8);if(!G.stamped)BOT.fail.push('not stamped '+T.name);
  if(BOT.n%2){const p=target();raise(p);HOT=[];PAGE.draw();const x=clamp(BAG.desk.x+p.x+20,BAG.desk.x+2,BAG.desk.x+BAG.desk.w-4),y=clamp(BAG.desk.y+p.y+12,BAG.desk.y+4,BAG.desk.y+BAG.desk.h-4);drag(x,y,BAG.win.x+BAG.win.w/2,BAG.win.y+BAG.win.h/2)}if(G.phase==='serve')tap('tgive');if(G.phase==='serve')BOT.fail.push('not given '+T.name)};
 BOT.shift=(skill,max=99)=>{let i=0;for(let n=0;n<900&&PAGE===PLAY&&i<max;n++){if(G.phase==='serve'){BOT.serve(skill);i++}else if(G.phase==='empty'&&!G.closed)tap('next');if(G.runner&&!G.runner.hit)tap('light');run(.25);for(const p of G.papers.filter(p=>p.d.t==='cite'))BOT.cites=(BOT.cites||0)+1;if(G.phase==='over')break}return{day:G&&G.day,phase:G&&G.phase}};
 BOT.tap=tap;BOT.run=run};
(async()=>{const[w,h]=sz.split('x').map(Number),b=await chromium.launch(),c=await b.newContext({viewport:{width:w,height:h},deviceScaleFactor:1,locale:lang==='tr'?'tr-TR':'en-US'}),p=await c.newPage();const errs=[];p.on('pageerror',e=>errs.push(e.message+(e.stack||'').split('\n').slice(1,4).join('|')));p.on('console',m=>{if(m.type()==='error'||m.type()==='warning')errs.push(m.text())});
 const url='file://'+path.resolve(__dirname,'../index.html');await p.goto(url);await p.waitForTimeout(300);const E=f=>p.evaluate(f),shot=async n=>pre&&await p.screenshot({path:pre+n+'.png'});
 await E(inPage);await E(()=>{Guide.stop();for(let i=0;i<32;i++)Guide.mark('d'+i)});
 if(mode==='endless'){await E(()=>{BOOK.story=1});for(const m of['shift','clean','long'])for(let l=0;l<4;l++){await E(`(()=>{const E=newRun('${m}',LEVELS[${l}][0],${l*7+3});E.lvl=${l};openShift(null,E)})()`);const r=await E(()=>{BOT.shift(.93,60);return{n:BOT.n,f:BOT.fail.length,s:G&&G.run&&G.run.score,over:PAGE!==PLAY}});console.log(m,l,JSON.stringify(r))}console.log(JSON.stringify(await E(()=>[BOT.fail.slice(0,20),BOT.links])),errs);await b.close();return}
 await E(()=>BOT.tap('new'));const skill=mode==='good'?.97:.72;
 for(let d=1;d<=+days;d++){let t0=Date.now();for(let i=0;i<4;i++){await E(()=>{if(PAGE!==PLAY)BOT.tap('ok')});if(await E(()=>PAGE===PLAY))break}
  if(d===3){/* somebody at the window, the page is closed and opened */await E(()=>{BOT.shift(1,2);BOT.tap('next');BOT.run(1.2)});const a=await E(()=>[G.day,G.S.money,G.T&&G.T.name,G.S.shift.i]);await p.reload();await p.waitForTimeout(300);await E(inPage);await E(()=>BOT.tap('go'));await E(()=>{BOT.tap('next');BOT.run(1.2)});const z=await E(()=>[G.day,G.S.money,G.T&&G.T.name,G.S.shift.i]);console.log('reopen',JSON.stringify(a),JSON.stringify(z))}
  const r=await E(`BOT.shift(${skill})`);if(d%6===0)await shot('d'+d);await p.waitForTimeout(900);
  for(let i=0;i<25;i++){const k=await E(()=>{HOT=[];PAGE.draw();const ids=HOT.map(b=>b.id);if(S&&S.end&&!G&&S.phase!=='news')return ids.includes('days')&&ids.includes('t')?'end':'x';const e=ids.filter(i=>/^e\d$/.test(i));if(e.length){BOT.tap(e[(S.day*3)%e.length]);return'e'}if(ids.includes('sleep')){BOT.tap('shop');const u=HOT.filter(b=>/^u[a-z]+$/.test(b.id)&&b.fn);if(u.length&&S.money>70)BOT.tap(u[0].id);BOT.tap('back');BOT.tap('sleep');return'sleep'}if(ids.some(i=>i&&i.startsWith('l'))){BOT.tap(ids.filter(i=>i&&i.startsWith('l'))[0]);return'last'}if(ids.includes('ok'))return S.phase==='news'?'news':(BOT.tap('ok'),'ok');return ids.join()});if(k==='end'||k==='news')break;await p.waitForTimeout(20)}
  const s=await E(()=>({m:S.money,r:S.right,w:S.wrong,end:S.end,day:S.day,f:BOT.fail.length}));console.log(d,JSON.stringify(s),Date.now()-t0+'ms');if(s.end){console.log('ending',s.end);await p.waitForTimeout(400);await shot('end');break}}
 const z=await E(()=>({fail:BOT.fail.slice(0,25),links:BOT.links,linked:BOT.linked,n:BOT.n,nodes:Object.keys(BOOK.nodes).length,size:JSON.stringify(BOOK).length,story:BOOK.story}));console.log(JSON.stringify(z,null,1));console.log('errors',errs.slice(0,8));await b.close()})();
