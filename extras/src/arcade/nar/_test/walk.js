'use strict';
/* Can the stage be walked? From each tea stall a search plays the real game's steps until it stands at the next one. node _test/walk.js [level 0..2] */
const fs=require('fs'),vm=require('vm'),path=require('path'),D=path.join(__dirname,'..'),c=vm.createContext({console,navigator:{language:'en'}});for(const f of['pix','level','game'])vm.runInContext(fs.readFileSync(D+'/'+f+'.js','utf8'),c,{filename:f});
const{step,fresh}=vm.runInContext('({step,fresh})',c);
const copy=G=>{const o={...G,p:{...G.p,cut:{...G.p.cut}},ents:G.ents.map(e=>({...e})),shots:G.shots.map(s=>({...s})),open:{...G.open},got:{...G.got},cp:{...G.cp}};o.boss=o.ents.find(e=>e.k==='boss');return o};
const ACT=[];for(const d of['r','l',''])for(const a of['','j','s','x'])ACT.push([d,a]);
const lv=+process.argv[2]||0,st=+process.argv[3]||1;let G=fresh(lv,st>1?{st,cp:{x:24,y:13*16,era:0}}:null);const WANT=st>1?[64*16,116*16,147*16,201*16]:[54*16,106*16,146*16,183*16,189*16+40],out=[];
for(const goal of WANT){const t0=Date.now();let heap=[[0,copy(G),[]]],seen=new Set(),n=0,win=null;const pop=()=>{let b=0;for(let i=1;i<heap.length;i++)if(heap[i][0]<heap[b][0])b=i;const r=heap[b];heap[b]=heap[heap.length-1];heap.pop();return r};
  while(heap.length&&n<400000){const[,S,ks]=pop();n++;if(st>1?(goal===WANT[3]?S.won:goal===WANT[2]?S.p.gr&&S.p.x>142*16:S.cp.x>goal-30):goal===WANT[4]?S.boss.on:S.cp.x>goal-30){win=[S,ks];break}
    for(const[d,a]of ACT){if(a==='x'&&!S.coin)continue;if(a==='s'&&S.p.sc>0)continue;const Z=copy(S),hp=Z.p.hp;let bad=0;for(let i=0;i<7&&!bad;i++){step(Z,{[d]:1,j:a==='j'||(ks.length&&ks[ks.length-1][1]==='j'&&a===''),jp:a==='j'&&i===0,s:a==='s'&&i===0,x:a==='x'&&i===0});if(Z.p.hp<hp||Z.p.dead)bad=1}if(bad)continue;
      const key=[Z.p.x/7|0,Z.p.y/7|0,Z.p.vy/1.2|0,Z.era,Z.p.ring,Z.tree,Z.coin,Z.p.sl>4?1:0,Object.keys(Z.open).length,Z.p.hang?Z.p.hang.i+'.'+(Z.p.hang.a*5|0)+'.'+(Z.p.hang.w*60|0):'',Z.p.fly>0?1:0,Z.p.vx/1|0].join();if(seen.has(key))continue;seen.add(key);const nk=ks.concat([[d,a]]);heap.push([(goal-Z.p.x)/7*1+nk.length*.35-Z.tree*14,Z,nk])}}
  console.log('to',goal/16,win?'ok '+(win[1].length*7/60).toFixed(1)+'s':'NO WAY','nodes',n,Date.now()-t0+'ms',win?'':'best x '+Math.max(...[...seen].map(k=>+k.split(',')[0]*7/16)).toFixed(0));if(!win)process.exit(1);G=win[0];out.push(...win[1])}
fs.writeFileSync(st>1?'/tmp/nar_keys2.json':'/tmp/nar_keys.json',JSON.stringify(out));
