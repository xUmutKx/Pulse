'use strict';
/* A hand on glass: how likely is it that a person gets from each ledge of a room to the next one?
   From every ledge several ways are planned (solve.js, each a little different); each is tried many times with a thumb's errors: every press and every turn of the stick comes up to some frames early or late.
   The surest way counts, as a person finds it by and by. node _test/hand.js <chapter> [side] [error in frames] [from] [to]  gives for every room the chance of each hop and the falls to be expected (with a place to begin again at every second ledge). */
const P=require('../phys.js'),G=require('../gen.js'),{solve,field}=require('./solve.js');const I=P.I;
const gauss=r=>{let a=0;for(let i=0;i<6;i++)a+=r();return(a-3)/.707};
function runs(keys){const o=[];for(const k of keys){const l=o[o.length-1];if(l&&l[0]===k)l[1]++;else o.push([k,1])}return o}
/** The plan as a hand plays it: each change of each key moves by its own error. */
function shaky(keys,err,rnd){const n=keys.length,out=new Array(n+12).fill(0);for(const b of[1,2,4,8,16,32,64]){let on=-1;for(let i=0;i<=n;i++){const v=i<n&&(keys[i]&b);if(v&&on<0)on=i;else if(!v&&on>=0){let a=on===0?0:Math.round(on+gauss(rnd)*err),z=i>=n?n+12:Math.round(i+gauss(rnd)*err);a=Math.max(0,a);z=Math.max(a+2,z);for(let j=a;j<z&&j<out.length;j++)out[j]|=b;on=-1}}}for(let i=0;i<out.length;i++){if((out[i]&3)===3)out[i]&=~3;if((out[i]&12)===12)out[i]&=~12}return out}
/** Keys up to the first firm landing behind the start. */
function hop(r,s0,keys){const s=s0.slice();let air=0,i=0;for(;i<keys.length;i++){P.step(r,s,keys[i]);if(s[I.DEAD])return null;if(s[I.WON])return{n:i+1,end:s,won:1};if(!s[I.GR])air++;else if(air>3){return{n:i+1,end:s}}}return null}
function room(r,o={}){const err=o.err??2.4,T=o.tries||14,rnd=G.rng(o.seed||7),d=field(r,'exit'),D=s=>{let x=Math.max(0,Math.min(r.w-1,(s[0]+4)>>3)),y=Math.max(0,Math.min(r.h-1,(s[1]+6)>>3));return d[y*r.w+x]};
  let s=P.fresh(r),hops=[],guard=0;while(guard++<40){let best=null;const V=[{},{w:1.2},{w:2.4},{jit:.25,seed:3},{jit:.25,seed:4},{jit:.5,seed:5},{jit:.5,seed:6}];for(const v of V){const q=solve(r,{from:s,max:o.max||40000,...v});if(!q)continue;const h=hop(r,s,q.keys);if(!h)continue;const ks=q.keys.slice(0,h.n),d1=h.won?0:D(h.end);let ok=0;for(let t=0;t<T;t++){const c=s.slice(),k=shaky(ks,err,rnd);let air=0,good=0;const last=ks[ks.length-1]&3;for(let i=0;i<k.length+70;i++){P.step(r,c,i<k.length?k[i]:0);if(c[I.DEAD])break;if(c[I.WON]){good=1;break}if(!c[I.GR])air++;else if(air>3){good=D(c)<=d1+5||D(c)<D(s)-3;break}}if(good)ok++}
      const p=ok/T;if(!best||p>best.p+.001||(p===best.p&&h.n<best.n))best={p,n:h.n,end:h.end,won:h.won,at:[s[0],s[1]]}}
    if(!best)return{hops,lost:1,at:[s[0],s[1]]};hops.push(best);if(best.won)break;const c=best.end.slice();for(let i=0;i<14&&c[I.GR];i++){P.step(r,c,0)}s=c[I.DEAD]||!c[I.GR]?best.end:c;if(hops.length>30)break}
  // falls with a beginning again at every second ledge: of a pair of hops, and of the whole room without one
  let f=0,whole=1;for(let i=0;i<hops.length;i+=2){const p=Math.max(.02,hops[i].p)*Math.max(.02,(hops[i+1]||{p:1}).p);f+=1/p-1}for(const h of hops)whole*=Math.max(.02,h.p);return{hops,f,all:1/whole-1}}
const ready=q=>{const r=JSON.parse(JSON.stringify(q));r.cells=G.unpack(r.g,r.w,r.h);return P.link(r)};
module.exports={room,ready,shaky,hop};
if(require.main===module){const R=require('../rooms.js'),c=+process.argv[2]||0,sd=process.argv[3]||'A',err=+(process.argv[4]||2.4),a=+process.argv[5]||0,b=+(process.argv[6]||999);let F=0,N=0,W=0;R[c][sd].forEach((q,i)=>{if(q.calm||i<a||i>b)return;const z=room(ready(q),{err});F+=z.f||0;N++;W+=Math.min(99,z.all||0);console.log('ch'+(c+1)+sd,i,'falls',(z.f??-1).toFixed(1),'without rests',(z.all??-1).toFixed(0),z.lost?'LOST '+z.at:'',z.hops.map(h=>Math.round(h.p*100)).join(' '))});console.log('chapter',c+1,sd,'rooms',N,'falls a room',(F/N).toFixed(1),'without rests',(W/N).toFixed(1))}
