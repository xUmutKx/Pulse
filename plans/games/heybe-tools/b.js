// the lesson and the bag, done by hand
const open=require('./h.js'),assert=require('assert');(async()=>{const p=await open({w:390,h:844,lang:'en'}),$t=()=>{const e=p.w.document.querySelector('#gd');return e?e.textContent:''},wait=async s=>{for(let i=0;i<60;i++){p.step(6);await p.tick(60);if($t().includes(s))return}throw Error('no step: '+s+' / '+$t())};
 const off=i=>p.ev(`(()=>{const b=V.plan.off[${i}];return[b.x+b.w/2,b.y+b.h/2-10]})()`),cell=(q,x,y)=>p.ev(`(()=>{const b=V.plan.pouch[${q}],c=V.plan.c;return[b.x+(${x}+.5)*c,b.y+pouchY(${q})+(${y}+.5)*c]})()`);
 const mv=(a,b,lift=[0,0])=>p.drag(a[0],a[1],b[0]-lift[0],b[1]-lift[1]);const L=()=>p.ev('-Math.min(46,V.plan.c*(.5+span("whet",0)[1]*.25))'),L1=()=>p.ev('-Math.min(46,V.plan.c*.75)');
 p.click('[data-a=new]');await wait('All you could not sell');
 let c=cell(0,0,0);c[1]+=p.ev('V.plan.c/2');mv(off(0),c,[0,L()]);assert.equal(p.ev('G.bag.items.length'),2);assert.equal(p.ev('G.money'),10);await wait('Gold thread');p.shot('/home/claude/t/out/les.png');
 p.w.document.querySelector('#gd button:last-child').click();await wait('Two pouches');mv(off(2),cell(1,1,0),[0,L1()]);assert.equal(p.ev('G.bag.items[2].p'),1);assert.equal(p.ev('G.money'),0);await wait('Two alike');
 // too dear
 mv(off(1),cell(1,0,1));assert.equal(p.ev('G.bag.items.length'),3);
 // merge, sell, turn
 p.ev(`G.money=50;G.offers[1]={id:'bell',g:0,r:0,$:10};V.dirty=1`);p.step(3);mv(off(1),cell(1,1,0),[0,L1()]);assert.equal(p.ev(`G.bag.items.find(i=>i.id==='bell').g`),1);assert.equal(p.ev('G.money'),40);
 const s=p.ev(`(()=>{const b=V.plan.sell;return[b.x+b.w/2,b.y+b.h/2]})()`);mv(cell(1,1,0),s);assert(!p.ev(`G.bag.items.some(i=>i.id==='bell')`));assert(p.ev('G.money')>45);
 const q=cell(0,1,0);for(let i=0;i<2;i++){p.P('pointerdown',...q);p.P('pointerup',...q);p.step(2)}assert.equal(p.ev(`G.bag.items.find(i=>i.id==='sling').r`),1,'turned '+p.ev('JSON.stringify(G.bag.items)'));
 // floor, and kept with the run
 const f=p.ev(`(()=>{const b=V.plan.loose[1];return[b.x+b.w/2,b.y+b.h/2]})()`);p.ev(`G.offers[2]={id:'oil',g:0,r:0,$:5};V.dirty=1`);p.step(2);mv(off(2),f);assert.equal(p.ev('G.bag.loose.length'),1);assert.equal(JSON.parse(p.w.localStorage.heybe).run.bag.loose.length,1);
 const g=p.ev(`[V.plan.go.x+40,V.plan.go.y+20]`);p.P('pointerdown',...g);p.P('pointerup',...g);p.step(3);assert.equal(p.ev('G.on'),'fight');await wait('Only walk');
 p.P('pointerdown',100,600);p.P('pointermove',150,600);for(let i=0;i<20;i++){p.step(8);await p.tick(40)}assert(p.ev('G.me.x')>770);p.P('pointerup',150,600);assert.equal(p.ev('G.mx'),0);await wait('Buttons are money');
 // to the end of the wave, then shop, then the death page
 p.ev('G.left=.5');p.step(150);assert.equal(p.ev('G.on'),'bag');assert.equal(p.ev('G.wave'),1);p.ev('go();V.hold=0');p.step(5);p.ev('hurt(99)');p.step(130);assert.equal(p.ev('G.on'),'over');assert(!p.w.document.getElementById('veil').hidden);assert(!JSON.parse(p.w.localStorage.heybe).run);console.log(p.w.document.getElementById('card').textContent);
 p.click('[data-a=home]');console.log(p.w.document.getElementById('title').textContent,p.errs);process.exit()})().catch(e=>{console.error(e);process.exit(1)});
