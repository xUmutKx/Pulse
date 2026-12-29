/* The cover and the scene, drawn by the game itself: SHOTS=/folder node art.mjs, then scaled to size. */
import {open} from './lib.mjs';import fs from 'fs';const sv=fs.readFileSync(new URL('./oldsave.json',import.meta.url),'utf8');
const seen=`localStorage.setItem('karakoc',${JSON.stringify(sv)});localStorage.setItem('karakoc.guide',JSON.stringify({v:1,seen:{first:1,camp:1,fight:1,map:1,near:1,book:1,bell:1,heavy:1}}))`;
let o=await open({port:18780,w:1200,h:840,init:seen}),p=o.pg;
await p.addStyleTag({content:'#veil,#top,#pad,#say,#boss{display:none!important}#cv{position:fixed;left:0;right:0;bottom:30px;text-align:center;font:800 168px/1 KKHead,serif;color:#fdeccb;letter-spacing:4px;text-shadow:0 7px 0 #b3202c,0 13px 0 #2a0a1c,0 16px 34px #000}'});
await p.evaluate(()=>{const f=frame;frame=(c,n)=>{f(c,.74);};const d=document.createElement('div');d.id='cv';d.textContent='BLACK RAM';document.body.append(d);G.quality=1});
await p.evaluate(()=>{const b=G.begin;G.begin=()=>{G.cam.z=-1.05;b()}});await p.waitForTimeout(2500);await o.shot('cover_big');await o.close();
o=await open({port:18781,w:1440,h:720,init:seen});p=o.pg;await p.click('[data-k=c]');await p.addStyleTag({content:'#veil,#top,#pad,#say,#boss{display:none!important}'});
await p.evaluate(()=>{S.tod=.68;S.evT=9999;G.quality=1;const hs=['cicek','takke','','mum','hasir','mantar','maske','bere'];for(let i=0;i<9;i++)Camp.join(Camp.makeFollower());S.fol.forEach((f,i)=>{f.lk={h:hs[i%8],r:1+i%8,m:''};f.job=['odun','dua','tas','asci'][i%4]});
 for(const[t,x,z]of[['fener',-3,-3.4],['fener',3,3.2],['flowerbed',-5.8,3.4],['totem',6.8,1.4],['topiary',5.6,3.6],['flag',-7,-1.5],['yurt',7.4,-3.6],['tarla',-6.4,.6],['skull',2,-4.6],['column',-2.6,3.6]])if(DB.bld[t])S.bld.push({type:t,x,z,built:1,id:900+S.bld.length,crop:t==='tarla'?'mantar':null,grow:.8,wet:1})});
await p.waitForTimeout(6000);for(let i=0;i<3;i++){await p.evaluate(i=>{Camp.me.x=[.9,-1.5,2.6][i];Camp.me.z=[.6,1.4,.4][i]},i);await p.waitForTimeout(3000);await o.shot('scene'+i)}
console.log(o.errs);await o.close();process.exit(0);
