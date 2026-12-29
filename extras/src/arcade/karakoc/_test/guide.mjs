/* A new game with the guide on: pictures of its steps. */
import {open} from './lib.mjs';const L=process.argv[2]||'en-US',P=process.argv[3]||'gd';
const o=await open({port:18779,loc:L}),p=o.pg,w=t=>p.waitForTimeout(t);const txt=()=>p.evaluate(()=>{const g=document.getElementById('gd');return g?g.innerText.replace(/\n/g,' | '):''});
await p.click('[data-k=n]');for(let i=0;i<40&&await p.evaluate(()=>!!busy);i++){await p.evaluate(()=>{const b=veil.querySelector('[data-k=n]')||veil.querySelector('button');b&&b.click()});await w(60)}
await w(1200);console.log(await txt());await o.shot(P+'0');await p.keyboard.press('KeyJ');await w(500);console.log(await txt());await p.keyboard.press('KeyL');await w(500);console.log(await txt());await o.shot(P+'1');
await p.evaluate(()=>{const q=Run.R.room.tied;Run.ME.x=q.x;Run.ME.z=q.z+.4});await w(600);
await p.evaluate(()=>{shut();S=loadSave()||S;S.flags.intro=1;while(S.fol.length<5)Camp.join(Camp.makeFollower());Run.abort();Main.mode='camp';Camp.enter()});let n=2;
for(let i=0;i<26;i++){await w(700);const q=await txt();if(q){console.log(q);if([0,1,3].includes(i%4))await o.shot(P+(n++));await p.evaluate(()=>{const b=document.querySelector('#gd [data-g=ok]')||document.querySelector('#gd [data-g=out]');b&&b.click()})}else await p.evaluate(()=>{if(busy)shut();S.day=3;S.res.soz=4;S.runs=3})}
console.log(await p.evaluate(()=>localStorage['karakoc.guide']),o.errs);await o.close();process.exit(0);
