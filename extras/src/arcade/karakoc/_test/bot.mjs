/* Plays the whole game by itself on a fast clock: SIDE=k|f SKILL=0..1 LAZY=0..1 DAYS=n MIN=minutes [SAVE=file] node bot.mjs */
import {open,S as OUT} from './lib.mjs';import fs from 'fs';
const side=process.env.SIDE||'k',skill=+(process.env.SKILL||.8),days=+(process.env.DAYS||120),T0=Date.now(),MAX=(+(process.env.MIN||8))*60e3,tag=process.env.TAG||side;
const o=await open({w:390,h:844,port:+(process.env.PORT||18000+process.pid%4000),init:`
localStorage.getItem('karakoc.guide')||localStorage.setItem('karakoc.guide',JSON.stringify({v:1,seen:{first:1,camp:1,fight:1,map:1,near:1,book:1,bell:1,heavy:1}}));
${process.env.SAVE?`localStorage.getItem('karakoc')||localStorage.setItem('karakoc',${JSON.stringify(fs.readFileSync(process.env.SAVE,'utf8'))});`:''}
window.V={now:1000,raf:[],tm:[],id:1};const rs=window.setTimeout.bind(window);performance.now=()=>V.now;window.requestAnimationFrame=f=>{V.raf.push(f);return V.id++};
window.setTimeout=(f,ms)=>{V.tm.push({t:V.now+(ms||0),f,id:V.id});return V.id++};window.clearTimeout=i=>{V.tm=V.tm.filter(q=>q.id!==i)};window.realWait=ms=>new Promise(r=>rs(r,ms));`});
await o.pg.addScriptTag({path:new URL('./botpage.js',import.meta.url).pathname});
await o.pg.evaluate(([s,k,d,z])=>{BOT.side=s;BOT.skill=k;BOT.days=d;BOT.lazy=z;BOT.go()},[side,skill,days,+(process.env.LAZY||0)]);
let last='',same=0;for(;;){await new Promise(r=>setTimeout(r,4000));const r=await o.pg.evaluate(()=>BOT.report());const l=r.line;if(l!==last)console.log(((Date.now()-T0)/1000|0)+'s '+l);else if(++same%15===0)console.log('  ...',JSON.stringify(r.now),r.fr);last=l;if(r.end||Date.now()-T0>MAX||o.errs.some(e=>e.startsWith('PAGE'))){console.log(JSON.stringify({...r,save:0}));fs.writeFileSync(OUT+'/bot_'+tag+'.json',r.save||'');break}}
console.log('ERR',o.errs.slice(0,6));await o.close();process.exit(0);
