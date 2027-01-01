const mk=require('./play.js'),fs=require('fs'),assert=require('assert');(async()=>{
{const lang=process.argv[2],w=+process.argv[3],h=+process.argv[4];const a=await mk({w,h,lang}),G=a.g,d=a.w.document;a.w.__.Room.draw=()=>{};a.run(.2);
 a.el('play').click();assert(G.playing);const wait=async ms=>{for(let i=0;i<ms/100;i++){a.run(.2);await new Promise(r=>setTimeout(r,100))}};await wait(900);assert(a.el('gd'),'guide on');const say=()=>a.el('gd')&&a.el('gd').textContent;const steps=[say()];
 const tapN=async(n,g=.2)=>{for(let i=0;i<n;i++){G.press(a.W/2,a.H*.6);a.run(g)}};
 await wait(400);steps.push(say());await tapN(7);await wait(300);steps.push(say());await tapN(14);await wait(300);steps.push(say());a.run(1);d.querySelector('#list .it').click();await wait(300);steps.push(say());const ok=d.querySelector('#gd [data-g=ok]');if(ok)ok.click();await wait(300);
 console.log(lang,w,steps.filter(Boolean).map(x=>x.slice(0,26)),'spoons',G.S.h[0],'taps',G.S.taps);
 // the whole crowd, three rounds
 G.S.h=[20,20,20,20,20,20,20,20];G.S.n=1e13;G.S.all=1e13;G.S.cps=G.base();a.run(.5);const seen=new Set();for(let i=0;i<24;i++){G.Guest.come();a.run(.3);const b=a.el('guest');assert(!b.hidden);b.querySelector('button').click();seen.add(b.querySelectorAll('p')[0].textContent);if(i===0)console.log(b.textContent);a.run(6)}console.log('lines',seen.size,'of 18, guests',G.S.g,'luck',JSON.stringify(G.Luck),a.el('luck').textContent);
 // everything in the cupboard
 G.S.taps=5000;G.S.n=1e18;G.S.all=1e18;let k=0;for(;;){const u=G.offered();if(!u.length)break;a.el('t1').click();d.querySelector('#list .it').click();k++;if(k>80)throw 'loop'}console.log('upgrades',Object.keys(G.S.u).length,'/',G.UPS.length,d.getElementById('none')&&'empty ok');
 a.el('t0').click();a.el('amt').click();d.querySelectorAll('#list .it')[3].click();a.el('amt').click();d.querySelectorAll('#list .it')[7].click();console.log(G.S.h.join());
 // secrets
 G.Room.day=250;a.run(1);const P=(x,y)=>{const[u,v]=G.Room.toS(x,y);G.press(u,v)};const t0=G.S.taps;for(let i=0;i<3;i++)P(318,122);for(let i=0;i<10;i++)P(772,650);P(630,670);assert(G.S.laid===1);G.Guest.come();assert(!G.Guest.g);P(380,374);assert(G.S.laid===0);assert(G.S.taps===t0);a.run(310,null,1);a.run(3);console.log('goals',G.Plus.count,['x1','x2','x3','x4'].map(x=>G.Plus.has(x)).join());
 // menu, save, away
 a.el('bm').click();assert(!a.el('veil').hidden);const st=a.el('veil').textContent;if(w===390)console.log(st);a.el('mgo').click();G.save();const keep=Object.fromEntries(Object.keys(a.w.localStorage).map(k=>[k,a.w.localStorage.getItem(k)]));const o=JSON.parse(keep.bardak);o.last-=3*3600e3;keep.bardak=JSON.stringify(o);
 const b=await mk({w,h,lang,save:keep});b.w.__.Room.draw=()=>{};b.run(.1);b.el('play').click();console.log(b.el('veil').textContent);assert(!b.el('veil').hidden);b.el('ago').click();assert.deepStrictEqual([...b.g.S.h],[...G.S.h]);b.run(1);b.skip(600);b.run(1);console.log('sleep:',b.g.page,b.el('veil').textContent.slice(0,60));
 for(const bad of['{"v":1,"n":"x","h":[3]}','garbage','{"v":9}']){const c=await mk({w,h,lang,save:{bardak:bad}});c.w.__.Room.draw=()=>{};c.run(.2);c.el('play').click();c.run(.2);assert(c.errs.length===0);if(bad!==('{"v":1,"n":"x","h":[3]}'))assert(c.w.localStorage.getItem('bardak.aside')===bad);else assert(c.g.S.h[0]===3)}
 console.log('errors',a.errs,b.errs)}
process.exit()})().catch(e=>{console.error(e);process.exit(1)})
