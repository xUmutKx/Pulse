'use strict';
/* Lays the baked rooms, the rooms of rest and the order of the chapters into rooms.js; the solver's keys go to proofs.json. */
const fs=require('fs'),path=require('path'),P=require('../phys.js'),G=require('../gen.js'),{solve}=require('./solve.js'),{rle}=require('./bake.js');const D=path.join(__dirname,'baked');
const L=[],PR=[],FIRST=require('./first.js');
/** The first nine rooms of the climb are set by hand (first.js). */
const byHand=(r,i)=>{const q=solve(r,{max:200000});if(!q)throw Error('first '+i);let n;if(r.notes.length){const a=solve(r,{goal:'note',max:200000}),b=solve(r,{from:a.end,max:200000});n=rle(a.keys.concat(b.keys))}return{r:{w:r.w,h:r.h,g:G.pack(r),e:r.e.map(o=>({k:o.k,x:o.x,y:o.y,w:o.w,h:o.h})),x:r.x,sx:r.sx,sy:r.sy,sf:r.sf,en:r.en,v:2},s:0,k:rle(q.keys),n,f:q.keys.length,q:q.keys.length}};
/** A room of rest: soft ground, a place to sit, somebody to talk to. */
function calm(c,k,en,rnd){const w=[62,54,58,54,66][k],h=23+(en==='D'?3:0),g=new Uint8Array(w*h);let y=16;const H=[];for(let x=0;x<w;x++){if(x>8&&x<w-9&&x%6===0&&Math.abs(x-w*.5)>9)y=Math.max(13,Math.min(18,y+Math.floor(rnd()*3)-1));H.push(y)}
  for(let x=0;x<w;x++)for(let j=H[x];j<h;j++)g[j*w+x]=1;
  if(c===3)for(let x=0;x<w;x++)if(G.rng(x>>3)()>.5)g[H[x]*w+x]=2;
  let sx,sy,x,sf=1;const E=[];const mid=Math.floor(w*.5);
  if(en==='D'){const a=5;for(let j=H[a];j<h;j++)for(let i=a;i<a+3;i++)g[j*w+i]=0;for(let i=a;i<a+3;i++)g[H[a]*w+i]=3;for(let i=a-2;i<a+6;i++)for(let j=0;j<h;j++){if(i>=a&&i<a+3)continue;if(j>=H[a])g[j*w+i]=1;else g[j*w+i]=0}sx=(a+1)*8;sy=H[a]*8-11}
  else if(en==='R'){sx=(w-4)*8;sy=H[w-3]*8-11;sf=-1}else{sx=20;sy=H[2]*8-11}
  const ex=en==='R'?'L':'R',e0=ex==='R'?H[w-1]:H[0];x=[{s:ex,a:e0-5,b:e0+1}];
  E.push({k:'P',id:c+'.'+k,x:mid*8,y:H[mid]*8,w:8,h:0});
  const r={w,h,g:null,cells:g,e:E,x,sx,sy,sf,en:en==='R'?'R':en,dash:c===7?2:1};P.link(r);const q=solve(r,{});if(!q)throw Error('calm '+c+k);
  return{r:{w,h,g:G.pack(r),e:E.map(o=>({k:o.k,id:o.id,x:o.x,y:o.y,w:o.w,h:o.h})),x,sx,sy,sf,en:r.en,dash:r.dash>1?2:undefined,calm:k+1},k:rle(q.keys),q:q.keys.length,f:q.keys.length}}
/** The guardian's room before the last rest (arena.js), with the keys of a fight that was won (duel.js); they are kept in baked/g.json as long as they still win. */
require('../boss.js');const{arena}=require('./arena.js'),{duel}=require('./duel.js'),GF=path.join(D,'g.json'),GK=fs.existsSync(GF)?JSON.parse(fs.readFileSync(GF)):{};
function guard(c,en){const r=arena(c,en==='D'?'D':'L'),id=c+r.en,un=k=>{const o=[];for(let i=0;i<k.length;i+=2)for(let j=0;j<k[i+1];j++)o.push(k[i]);return o};let K=null;
  if(GK[id]){const s=P.fresh(r);for(const k of un(GK[id])){P.step(r,s,k);if(s[P.I.WON]||s[P.I.DEAD])break}if(s[P.I.WON])K=GK[id]}
  for(let sd=1;!K&&sd<30;sd++){const q=duel(c,{seed:sd*7,en:r.en});if(q.won)K=rle(q.keys)}if(!K)throw Error('guard '+c);GK[id]=K;fs.writeFileSync(GF,JSON.stringify(GK));console.log('guardian',c+1,r.en,un(K).length/60|0,'s');
  return{r:{w:r.w,h:r.h,g:G.pack(r),e:r.e.map(o=>{const q={...o};delete q.i;delete q.cx;delete q.cy;delete q.s;return q}),x:r.x,sx:r.sx,sy:r.sy,sf:r.sf,en:r.en,dash:r.dash,boss:r.boss,v:2},k:K}}
const slim=z=>{const r={...z.r};delete r.seq;for(const e of r.e){delete e.i;delete e.cx;delete e.cy;delete e.s}return r};
let n=0,notes=0,joints=0,sec=0,hid=0;
for(let c=0;c<8;c++){const f=path.join(D,c+'.json');if(!fs.existsSync(f))continue;const j=JSON.parse(fs.readFileSync(f)),rnd=G.rng(900+c),A=[],PA=[];let k=0,en='L';if(c===0)FIRST.forEach((r,i)=>j.A[i]=byHand(r,i));
  j.A.forEach((z,i)=>{if(i%9===0){const m=calm(c,k,en,rnd);A.push({...m.r,s:k});PA.push({k:m.k});k++}A.push({...slim(z),s:z.s,sq:z.q});PA.push({k:z.k,n:z.n});const q=z.r.x[0].s;en=q==='U'?'D':q==='L'?'R':'L';if(z.r.e.some(e=>e.k==='n'))notes++;n++;sec+=z.f/60});
  {const b=guard(c,en);A.push({...b.r,s:3});PA.push({k:b.k});en='L'}
  const m=calm(c,4,en,rnd);A.push({...m.r,s:3});PA.push({k:m.k});
  for(const z of j.H){notes+=z.r.e.filter(e=>e.k==='n'&&!e.jo).length;joints+=z.r.e.some(e=>e.jo)?1:0;hid++}
  L[c]={A,H:j.H.map(slim),B:j.B.map(z=>({...slim(z),s:z.s,sq:z.q}))};PR[c]={A:PA,H:j.H.map(z=>({k:z.k})),B:j.B.map(z=>({k:z.k}))}}
fs.writeFileSync(path.join(__dirname,'../rooms.js'),"'use strict';\n/* Baked by _test/bake.js and _test/pack.js: every room was finished by the solver with the physics of phys.js. */\nconst ROOMS="+JSON.stringify(L)+";\nif(typeof module!=='undefined')module.exports=ROOMS;\n");
fs.writeFileSync(path.join(__dirname,'proofs.json'),JSON.stringify(PR));
console.log('climb rooms',n,'notes',notes,'joints',joints,'hidden',hid,'script seconds',sec|0,'rooms.js',fs.statSync(path.join(__dirname,'../rooms.js')).size);
