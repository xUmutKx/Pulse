// node _test/play.js [chapters] [sides]  : the whole game is played in the browser with the solver's keys, through the game's own tick()
const {open}=require('./shot.js'),fs=require('fs'),path=require('path');const PR=JSON.parse(fs.readFileSync(path.join(__dirname,'proofs.json')));
(async()=>{const cs=(process.argv[2]||'0,1,2,3,4,5,6,7').split(',').map(Number),sides=(process.argv[3]||'A,B,H').split(',');const x=await open({w:844,h:390,dpr:1,touch:1});await x.p.evaluate(p=>{window.PR=p;window.requestAnimationFrame=()=>0},PR);
let bad=0;for(const c of cs){if(!PR[c])continue;for(const s of sides){const n=PR[c][s].length;const list=s==='H'?[...Array(n).keys()]:[0];for(const h of list){let r=await x.p.evaluate(([c,s,h])=>{window.UN=k=>{const o=[];for(let i=0;i<k.length;i+=2)for(let j=0;j<k[i+1];j++)o.push(k[i]);return o};const P=PR[c][s];closePage();SET.aOpen=1;if(s==='H'){startLevel(c,'A',1);goHidden({to:h,x:S[0],y:S[1]})}else startLevel(c,s,0);
 let n=0,keys=null,ent=null;BOT=()=>{if(R!==ent){ent=R;n=0;const i=LV.side==='H'?h:RI;const q=P[i];keys=UN(q.n||q.k)}return keys[n++]||0};BOT.fast=1;return n},[c,s,h]).catch(e=>String(e));
 let z;for(let i=0;i<400;i++){z=await x.p.evaluate(s=>{const t=performance.now();while(performance.now()-t<400&&PLAY&&!SCREEN&&LV.deaths<3){tick();if(s==='H'&&LV.side==='A'&&!WIPE)return{end:1,d:LV.deaths}}return{end:!PLAY||!!SCREEN||LV.deaths>=3,d:LV.deaths,i:RI,sc:SCREEN,t:LV.t}},s);if(z.end)break}
 if(z.d||!z.end)bad++;console.log('chapter',c+1,s,h,JSON.stringify(z))}}
 const D=await x.p.evaluate(c=>({n:count(chS(c)),t:total(c),jo:chS(c).jo,done:chS(c).done,b:chS(c).bdone}),c);console.log('  kept',JSON.stringify(D))}
console.log('bad',bad,'errors',x.err.slice(0,4));await x.close()})();
