'use strict';
// node check.js : walks the whole of world.js with the real movement code. Starts with no abilities, takes what it can reach, beats the
// bosses it can reach, and goes on until nothing new opens. Every room, item, bench and boss has to be reached, and no visited place may be a trap.
const{T,CW,CH}=require('../phys.js');const{Reach}=require('./reach.js');const W=require('../world.js');
const un=r=>{const s=r.g.replace(/(\d+)(\D)/g,(_,n,c)=>c.repeat(+n)),w=r.w*CW,o=[];for(let i=0;i<s.length;i+=w)o.push(s.slice(i,i+w));return o};
const G=W.rooms.map(un);const spawn=(r,d)=>{const w=r.w*CW,h=r.h*CH;return d[0]==='L'?[1.4*T,d[1]*T-.01]:d[0]==='R'?[(w-1.4)*T,d[1]*T-.01]:d[0]==='U'?[(d[1]+2)*T,1.6*T]:[(d[1]-2)*T,(h-3)*T-.01]};
const door=(r,e)=>r.d.findIndex(d=>d[0]===e.s&&(d[0]==='L'||d[0]==='R'?e.ty>=d[1]-5&&e.ty<=d[1]:e.tx>=d[1]-1&&e.tx<=d[1]+4));
const memo={};let runs=0;
function look(ri,di,A,open){const ab=Object.keys(A).join();const r=W.rooms[ri];const lk=r.d.filter(d=>d[4]==='L').map(d=>open.has(ri+'_'+r.d.indexOf(d))?1:0).join('');const k=ri+'_'+di+'|'+ab+'|'+lk;if(memo[k])return memo[k];
  runs++;const g=G[ri].map(s=>s.split(''));for(const d of r.d)if(d[4]==='L'){const free=d[5]||open.has(ri+'_'+r.d.indexOf(d))||r.d.indexOf(d)===di;const x=d[0]==='L'?2:r.w*CW-3;for(let y=d[1]-4;y<d[1];y++)g[y][x]=free?'.':'#'}
  const R=new Reach(g.map(a=>a.join('')),A,{},1);const s=di<0?[W.start[1]*T,W.start[2]*T-.01]:spawn(r,r.d[di]);R.from(...s);
  const st=[...R.nodes.values()];return memo[k]={ex:[...new Set(R.exits.map(e=>door(r,e)))],ob:r.o.filter(o=>st.some(n=>!n.c&&Math.abs(n.x/T-o[1])<1.3&&Math.abs(n.y/T-o[2])<.6||n.c&&Math.abs(n.x/T-o[1])<1.3&&n.y/T-o[2]<1.2&&n.y/T-o[2]>-.4))}}
const A={},seen=new Set(),got=new Set(),open=new Set(),boss=[],order=[];let grew=1,ent;
while(grew){grew=0;ent=new Set([W.start[0]+'_-1']);const q=[...ent];
  while(q.length){const[ri,di]=q.pop().split('_').map(Number);const r=W.rooms[ri];const v=look(ri,di,A,open);
    if(!seen.has(ri)){seen.add(ri);grew=1;order.push(r.r)}if(r.b&&!boss.includes(r.b)){boss.push(r.b);grew=1;console.log('  boss',r.b,'with',Object.keys(A).join('+')||'nothing','after',seen.size,'rooms')}
    for(const o of v.ob){const k=ri+':'+r.o.indexOf(o);if(!got.has(k)){got.add(k);grew=1;if(o[0]==='gift'){A[o[3]]=1;console.log('* '+o[3],'after',seen.size,'rooms')}}}
    for(const x of v.ex){if(x<0)throw Error('leaves outside a door: room '+ri);const d=r.d[x];if(d[4]==='L'&&d[5]){const k=d[2]+'_'+d[3];if(!open.has(k)){open.add(k);grew=1}}const n=d[2]+'_'+d[3];if(!ent.has(n)){ent.add(n);q.push(n)}}}}
let bad=0;const say=(c,m)=>{if(c){console.log('BAD',m);bad++}};
for(const r of W.rooms){say(!seen.has(r.i),'room '+r.i+' '+r.r+' never reached');r.o.forEach((o,j)=>say(!got.has(r.i+':'+j)&&o[0]!=='drip',o[0]+' '+o[3]+' in room '+r.i+' '+r.r+' never reached'))}
say(boss.length!==14,'bosses '+boss.length);
// no traps: from every door that can be entered at the end, a bench can still be reached; and with the least abilities of each region too
function toBench(A,ents){const rev={};const ok=new Set();for(const e of ents){const[ri,di]=e.split('_').map(Number);const v=look(ri,di,A,open);if(v.ob.some(o=>o[0]==='bench'))ok.add(e);for(const x of v.ex){const d=W.rooms[ri].d[x];(rev[d[2]+'_'+d[3]]=rev[d[2]+'_'+d[3]]||[]).push(e)}}
  const q=[...ok];while(q.length)for(const p of rev[q.pop()]||[])if(!ok.has(p)){ok.add(p);q.push(p)}return ents.filter(e=>!ok.has(e))}
say(toBench(A,[...ent]).length,'traps '+toBench(A,[...ent]).join(' '));
// stage by stage: with each set of abilities, everything that can be entered can also be left
const ST=[{},{dash:1},{dash:1,claw:1},{dash:1,claw:1,auger:1},{dash:1,claw:1,auger:1,wing:1}];
for(const a of ST){const op=new Set(open);const en=new Set([W.start[0]+'_-1']),q=[...en];while(q.length){const[ri,di]=q.pop().split('_').map(Number);const v=look(ri,di,a,op);for(const x of v.ex){const d=W.rooms[ri].d[x],n=d[2]+'_'+d[3];if(!en.has(n)){en.add(n);q.push(n)}}}
  const t=toBench(a,[...en]);console.log('with',Object.keys(a).join('+')||'nothing',':',new Set([...en].map(e=>e.split('_')[0])).size,'rooms, traps',t.length);say(t.length,'traps '+t.join(' '))}
console.log(seen.size+'/'+W.rooms.length,'rooms,',got.size,'things,',boss.length,'boss rooms,',runs,'explorations,',bad?bad+' problems':'all good');process.exit(bad?1:0);
