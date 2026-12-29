/* Every Box: where a thing may stand, where it belongs, and the solver that proves that every box can be emptied. */
const Rules=(()=>{
const GAP=.35;
/** which shape a thing takes on a place, or null if it cannot be there */
function form(t,s){if(s.k==='wall')return t.wall||t.onhook?'wall':null;if(s.k==='hook')return t.hook||t.onhook?'hook':null;if(s.k==='hang')return t.hook?(s.t[0]==='rod'?'rod':'hook'):null;const z=size(t.id,'',0);if(z[2]>s.h){if(t.lay&&size(t.id,'lay',0)[2]<=s.h)return'lay';return null}return''}
const draws=f=>f==='rod'||f==='hook'?'hook':f;
/** turn and size of a thing on a place */
function fit(t,s,r){const f=form(t,s);if(f===null)return null;let q=r;if(f==='wall'||f==='hook')q=s.r;else if(f==='rod')q=(s.r+(r&2?3:1))&3;const z=size(t.id,draws(f),q);return{f,r:q,w:z[0],d:z[1],h:z[2],b:z[3]}}
const box=(i)=>({x0:i.x-i.w/2+GAP,x1:i.x+i.w/2-GAP,y0:i.y-i.d/2+GAP,y1:i.y+i.d/2-GAP,z0:i.z+GAP,z1:i.z+i.h-GAP});
/** pos on a place from two numbers: along and across (or up, on a wall) */
function put(s,q,a,b){const o={w:q.w,d:q.d,h:q.h,f:q.f,r:q.r,s:s.id};
  if(s.k==='wall'){if(s.s==='r'){o.x=a;o.y=q.b+.4;o.z=b}else{o.x=q.b+.4;o.y=a;o.z=b}
    }else if(s.k==='hook'){const off=q.b+1.6;if(s.r===1){o.y=s.y;o.x=Math.max(s.x-1,off)}else{o.x=s.x;o.y=Math.max(s.y-1,off)}o.z=s.z-q.h}
  else if(s.k==='hang'){if(s.r===1){o.y=a;o.x=s.x+s.w/2}else{o.x=a;o.y=s.y+s.d/2}o.z=s.z-q.h}
  else{o.x=a;o.y=b;o.z=s.z}return o}
/** the range of those two numbers: [a0,a1,b0,b1], or null */
function range(s,q,big){const e=.6;let R;if(s.k==='wall'){const w=s.s==='r'?q.w:q.d;R=[s.u+w/2,s.u+s.l-w/2,s.z0,s.z1-q.h]}else if(s.k==='hook'){if(q.h>s.h+.5)return null;return[0,0,0,0]}
  else if(s.k==='hang'){if(q.h>s.h)return null;const w=s.r===1?q.d:q.w,a=s.r===1?s.y:s.x,l=s.r===1?s.d:s.w;R=[a+w/2-e,a+l-w/2+e,0,0]}
  else R=[s.x+q.w/2-e,s.x+s.w-q.w/2+e,s.y+q.d/2-e,s.y+s.d-q.d/2+e];
  if(R[0]>R[1]+.01){return null}if(R[2]>R[3]+.01)return null;return R}
const hitB=(a,b)=>a.x0<b.x1&&b.x0<a.x1&&a.y0<b.y1&&b.y0<a.y1&&a.z0<b.z1&&b.z0<a.z1;
/** is it free there? list: what already stands in the room (things with s,x,y,z,w,d,h,mat,g) */
function free(R,s,o,t,list,skip){const a=box(o),mat=!!t.mat;for(const p of R.solid){if(s.f!==undefined&&p.f===s.f)continue;if(mat&&p.z>2)continue;if(a.x0<p.x+p.w&&p.x<a.x1&&a.y0<p.y+p.d&&p.y<a.y1&&a.z0<p.z+p.h&&p.z<a.z1)return false}
  if(o.x-o.w/2<-1||o.y-o.d/2<-1||o.x+o.w/2>R.W+1||o.y+o.d/2>R.D+1)return false;
  if(R.boxes)for(const b of R.boxes)if(!mat&&hitB(a,b))return false;
  for(const i of list){if(!i||i===skip||i.out)continue;if(!!T[i.id].mat!==mat)continue;const q=i;if(mat){if(i.s===o.s&&a.x0<q.x+q.w/2&&q.x-q.w/2<a.x1&&a.y0<q.y+q.d/2&&q.y-q.d/2<a.y1)return false;continue}
    // what lies in a closed drawer is not in the way, but two in one drawer are
    if(i.s!==o.s){const si=R.byId[i.s];if(si&&si.dr||s.dr)continue}
    if(hitB(a,box(q)))return false}return true}
/** what a thing may stand on: places, and the tops of things */
function tops(R,t,list,skip){const o=[];for(const i of list){if(!i||i===skip||i.out)continue;const p=T[i.id],s=R.byId[i.s];if(!s||s.k||i.f==='lay'||t.mat)continue;const kid=list.some(c=>c&&c!==skip&&c.on===i.n);if(p.st&&p.st===t.st&&i.f===''){if(kid)continue;const z=i.z+(p.sh||2)*(p.k||1);o.push({kind:'st',i,s,x:i.x,y:i.y,z})}
    else if(p.flat&&i.f===''&&!p.mat)o.push({kind:'flat',i,s,z:i.z+i.h})}return o}
function onTop(R,t,r,k,list,skip){const z=size(t.id,'',r),i=k.i,p={f:'',r,w:z[0],d:z[1],h:z[2],s:i.s,z:k.z,on:i.n};if(p.z+p.h>k.s.z+k.s.h)return null;
  if(k.kind==='st'){let n=1,q=i;while(q&&q.on!=null){q=list.find(e=>e&&e.n===q.on);n++}if(n>7)return null;return[p,[i.x,i.x,i.y,i.y]]}
  if(p.w>i.w+1||p.d>i.d+1)return null;return[p,[Math.min(i.x,i.x-i.w/2+p.w/2),Math.max(i.x,i.x+i.w/2-p.w/2),Math.min(i.y,i.y-i.d/2+p.d/2),Math.max(i.y,i.y+i.d/2-p.d/2)]]}
/** the names of the place where a thing stands */
function tags(R,i,list){const s=R.byId[i.s];if(!s)return[];let q=i;while(q.on!=null){const p=list.find(e=>e&&e.n===q.on);if(!p)break;q=p}return s.id==='floor'?s.t.concat(R.zones(q.x,q.y)):s.t}
const okOf=i=>i.only||T[i.id].ok;
/** 1 the thing belongs there */
function right(R,i,list){const g=tags(R,i,list),ok=okOf(i);return g.some(q=>ok.includes(q))}
/** the free place nearest to a point on the picture */
function seek(R,i,px,py,r,list,o={}){const t=T[i.id];let best=null;const lim=o.lim||30;const under=R.at(px,py);
  const test=(s,q,Rg,mk,bonus)=>{const inv=(o)=>{const p=R.px(o.x,o.y,o.z);return Math.hypot(p[0]-px,p[1]-py)};
    let a,b;const sx=px-R.OX,sy=py-R.OY;if(s.k==='wall'){a=s.s==='r'?sx+(q.b+.4):-sx+(q.b+.4);const dep=(a+q.b+.4)/2;b=(dep-sy)/KZ}else if(s.k==='hang'){const c=s.r===1?s.x+s.w/2:s.y+s.d/2;a=s.r===1?c-sx:sx+c;b=0}else if(s.k==='hook'){a=b=0}else{const v=2*(sy+q.z0*KZ);a=(v+sx)/2;b=(v-sx)/2}
    a=Math.max(Rg[0],Math.min(Rg[1],a));b=Math.max(Rg[2],Math.min(Rg[3],b));const c0=mk(a,b);let d=inv(c0)+bonus;if(d>lim||best&&d>=best.c)return;
    if(free(R,s,c0,t,list,i)){best={c:d,o:c0,s};return}
    // look round it
    const st=1.5;let hit=null,hc=1e9;for(let n=1;n<=12;n++){if(hit&&n*st*.7>hc)break;for(let k=-n;k<=n;k++)for(const[u,v]of n?[[k,-n],[k,n],[-n,k],[n,k]]:[[0,0]]){const A=a+u*st,B=b+v*st;if(A<Rg[0]||A>Rg[1]||B<Rg[2]||B>Rg[3])continue;const c=mk(A,B),e=inv(c)+bonus;if(e<hc&&e<=lim&&(!best||e<best.c)&&free(R,s,c,t,list,i)){hc=e;hit=c}}if(s.k==='hook')break}
    if(hit)best={c:hc,o:hit,s}};
  for(const s of R.surf){if(!R.isOpen(s))continue;const q=fit(t,s,r);if(!q)continue;const Rg=range(s,q);if(!Rg)continue;q.z0=s.z;let b=0;if(under&&!s.k&&Math.abs(under.z-s.z)<1.6&&under.x>s.x-2&&under.x<s.x+s.w+2&&under.y>s.y-2&&under.y<s.y+s.d+2)b=-7;if(s.g)b-=3;if(o.belong&&okOf(i).some(g=>s.t.includes(g)))b-=2;
    test(s,q,Rg,(a,c)=>put(s,q,a,c),b)}
  for(const k of tops(R,t,list,i)){if(!R.isOpen(k.s))continue;const e=onTop(R,t,r,k,list,i);if(!e)continue;const[p,Rg]=e;test({...k.s,k:0},{...p,z0:p.z},Rg,(a,b)=>({...p,x:a,y:b}),k.kind==='st'?-8:-7)}
  return best}
/* ---- the solver ---- */
const rnd=s=>()=>{s|=0;s=s+0x6D2B79F5|0;let t=Math.imul(s^s>>>15,1|s);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296};
/** puts every thing of items where it belongs. rooms: Room objects; items: {id,only,n,room}. Gives what found no place. */
function solve(rooms,items,o={}){const R=rnd(o.seed||1),lists=o.lists||rooms.map(()=>[]);const all=[];
  const cand=items.map(i=>{const t=T[i.id],c=[];rooms.forEach((M,ri)=>{if(o.stay&&ri!==i.room)return;for(const s of M.surf){if(s.ng)continue;const zone=s.id==='floor';if(!okOf(i).some(g=>s.t.includes(g)||zone&&(M.def.zone||[]).some(z=>z[0]===g)))continue;for(const r of[0,1]){const q=fit(t,s,r);if(!q)continue;const Rg=range(s,q);if(!Rg)continue;c.push({ri,s,q,Rg,zone:zone&&!okOf(i).some(g=>s.t.includes(g))});if(s.k==='wall'||s.k==='hook')break}}});return c});
  const vol=i=>{const z=size(i.id,'',0);return z[0]*z[1]*(T[i.id].mat?3:1)};
  let best=null;for(let tr=0;tr<(o.tries||14);tr++){const L=lists.map(l=>l.slice()),left=[];
    const ord=items.map((i,k)=>({i,k,v:(T[i.id].mat?-1e6:0)-vol(i)*(1+R()*.5*(tr>0))-(tr?0:0)+(new Set(cand[k].map(c=>c.s.id)).size)*22})).sort((a,b)=>a.v-b.v);
    if(best)for(const n of best.left){const e=ord.findIndex(q=>q.i.n===n.n);if(e>=0)ord.unshift(...ord.splice(e,1))}
    for(const{i,k}of ord){const t=T[i.id];let done=false;const cs=cand[k].map(c=>({c,w:(c.ri===i.room?0:60)+(o.nice?okOf(i).findIndex(g=>c.s.t.includes(g)||g==='door')*3:0)+R()*18+(c.s.t.some(g=>['kc','table','desk','sini'].includes(g))?14:0)+(c.s.dr?-6:0)})).sort((a,b)=>a.w-b.w);
      // on its own kind first: cups in cups, plates on plates
      if(t.st&&!T[i.id].hook&&(tr||o.stack)||t.st==='plate'||t.st==='bowl')for(let ri=0;ri<rooms.length&&!done;ri++)for(const kx of tops(rooms[ri],t,L[ri])){if(kx.kind!=='st')continue;const e=onTop(rooms[ri],t,0,kx,L[ri]);if(!e)continue;const p={...i,...e[0],x:e[1][0],y:e[1][2]};if(free(rooms[ri],kx.s,p,t,L[ri])&&right(rooms[ri],p,[...L[ri],p])){L[ri].push(p);done=true;break}}
      for(const{c}of cs){if(done)break;const[a0,a1,b0,b1]=c.Rg,st=o.step||1.5,back=c.s.r!==-1;const M=rooms[c.ri];
        const A=[],B=[];for(let a=a0;a<=a1+.01;a+=st)A.push(a);for(let b=b0;b<=b1+.01;b+=st)B.push(b);if(c.s.k==='wall'&&o.nice){B.sort((p,q)=>Math.abs(p-60)-Math.abs(q-60))}if(c.s.id==='floor'&&!c.zone&&T[i.id].mat){A.sort((p,q)=>Math.abs(p-M.W*.55)-Math.abs(q-M.W*.55));B.sort((p,q)=>Math.abs(p-M.D*.6)-Math.abs(q-M.D*.6))}
        out:for(const b of B)for(const a of A){const p={...i,...put(c.s,c.q,a,b)};if(c.zone&&!right(M,p,[p]))continue;if(free(M,c.s,p,t,L[c.ri])){L[c.ri].push(p);done=true;break out}}}
      if(!done)left.push(i)}
    if(!best||left.length<best.left.length)best={left,lists:L};if(!left.length)break}
  return best}
/** the things of a home: [{id,n,room,pre,only}] */
function items(h){const o=[];h.rooms.forEach((r,ri)=>{for(const[k,l]of[['pre',r.pre],['box',r.box]])if(l)for(const w of l.trim().split(/\s+/)){const m=/^(\w+?)(?:\*(\d))?(?:=(.+))?$/.exec(w);for(let i=0;i<(+m[2]||1);i++){const e={id:m[1],n:o.length,room:ri};if(k==='pre')e.pre=1;if(m[3])e.only=m[3].split('+');o.push(e)}}});return o}
return{form,fit,put,range,free,tops,onTop,tags,right,seek,solve,items,draws,box,hitB,rnd,okOf}})();
if(typeof module!=='undefined')module.exports={Rules};
