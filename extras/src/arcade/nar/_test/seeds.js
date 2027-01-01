'use strict';
/* Can every seed be reached? From the tea stall before it, a search until it is picked up. node _test/seeds.js */
const S=require('./shot.js'),R=S.load(['pix','level','game']),{step,fresh,SEEDS}=R('({step,fresh,SEEDS})');
const copy=G=>{const o={...G,p:{...G.p,cut:{...G.p.cut}},ents:G.ents.map(e=>({...e})),shots:G.shots.map(s=>({...s})),open:{...G.open},got:{...G.got},cp:{...G.cp}};o.boss=o.ents.find(e=>e.k==='boss');return o};
const CP=[[1.5,13,0,0],[53.6,13,0,0],[105.6,11,1,1],[145.6,11,0,1],[182.6,12,0,1]],bad=[];
SEEDS.forEach((s,i)=>{let q=0;CP.forEach((c,j)=>{if(c[0]*16<s.x+20)q=j});const c=CP[q],G=fresh(1,{coin:c[3],cp:{x:c[0]*16,y:c[1]*16,era:c[2]}}),t0=Date.now();const H=[];H[0]=[[G,0]];let n=0,ok=0,low=0;const seen=new Set();const put=(f,v)=>{f=Math.max(0,f|0);(H[f]=H[f]||[]).push(v);if(f<low)low=f};
  while(Date.now()-t0<6000&&!ok){while(low<H.length&&!(H[low]&&H[low].length))low++;if(low>=H.length)break;const[A,d]=H[low].pop();n++;for(const a of['r','l',''])for(const b of['','j','s','x']){if(b==='x'&&!A.coin||b==='s'&&A.p.sc>0)continue;const Z=copy(A),hp=Z.p.hp;let die=0;for(let k=0;k<7&&!die;k++){step(Z,{[a]:1,j:b==='j'||b==='',jp:b==='j'&&!k,s:b==='s'&&!k,x:b==='x'&&!k});if(Z.p.hp<hp)die=1}if(die)continue;if(Z.got[i]){ok=1;break}const key=[Z.p.x/7|0,Z.p.y/7|0,Z.p.vy/1.2|0,Z.era,Z.p.ring,Z.tree].join();if(seen.has(key))continue;seen.add(key);put(Math.abs(Z.p.x-s.x)/5+Math.abs(Z.p.y-s.y)/9+d*.4-Z.tree*10+20,[Z,d+1])}}
  if(!ok)bad.push(i+' at '+s.x/16+','+s.y/16+' nodes '+n)});
console.log(bad.length?'NOT REACHED: '+bad.join('; '):'all '+SEEDS.length+' seeds can be reached');
