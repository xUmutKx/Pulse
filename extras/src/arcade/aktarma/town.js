'use strict';
/* Interchange: the town itself, with no picture in it. Streets are links between neighbouring cells, metro lines are lists of stations; a person going somewhere takes whichever way is the quickest now. */
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e,clamp=(v,a,b)=>v<a?a:v>b?b:v;
const CARV=2.5,WALKV=1.25,TRAINV=4,GAP=.44,REACH=2.45,SEATS=8,CAP=6,WEEK=77,LINES=5;
let C=CITY.ist,GW=28,GH=18,N=GW*GH;
/** What is kept: the run. Cars, trains and people on the way are made anew when it is opened again. */
let S=null;
// worked out from S
let adj=[],bld=[],wet=null,wood=null,stAt=[],Q=new Map,cars=[],trains=[],walkers=[],J=[],field=new Map,hops=new Map,netV=0,roadV=0,shore=[];
let on={};/* what the page wants to hear of: score, fail, week, say, built */
const call=(k,...a)=>on[k]&&on[k](...a),cell=(x,y)=>y*GW+x,cx=k=>k%GW+.5,cy=k=>(k/GW|0)+.5,ek=(a,b)=>a<b?a*N+b:b*N+a;
let sd=1;const rnd=()=>{sd=(sd+0x6D2B79F5)|0;let x=Math.imul(sd^sd>>>15,1|sd);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296},pick=l=>l[rnd()*l.length|0];

// ---------------------------------------------------------------- the ground
function round(l){const o=[],n=l.length;for(let i=0;i<n;i++){const a=l[(i+n-1)%n],b=l[i],c=l[(i+1)%n],d=l[(i+2)%n];for(let j=0;j<6;j++){const u=j/6,v=u*u,w=v*u,q=k=>.5*(2*b[k]+(c[k]-a[k])*u+(2*a[k]-5*b[k]+4*c[k]-d[k])*v+(3*b[k]-a[k]-3*c[k]+d[k])*w);o.push([q(0),q(1)])}}return o}
const inside=(p,x,y)=>{let r=false;for(let i=0,j=p.length-1;i<p.length;j=i++){const a=p[i],b=p[j];if(a[1]>y!==b[1]>y&&x<(b[0]-a[0])*(y-a[1])/(b[1]-a[1])+a[0])r=!r}return r};
const isWet=(x,y)=>shore.some(p=>inside(p,x,y));
function ground(id){C=CITY[id];GW=C.w;GH=C.h;N=GW*GH;shore=C.water.map(round);wet=new Uint8Array(N);wood=new Uint8Array(N);const w=C.wood.map(round);
  for(let k=0;k<N;k++){const x=cx(k),y=cy(k);let n=0;for(const[a,b]of[[0,0],[-.3,-.3],[.3,-.3],[-.3,.3],[.3,.3]])n+=isWet(x+a,y+b)?1:0;wet[k]=n>2?2:n?1:0;wood[k]=w.some(p=>inside(p,x,y))?1:0}}
/** Is there water between two points? */
const far=(x,y,X,Y)=>{const n=Math.ceil(Math.hypot(X-x,Y-y)/.3);for(let i=0;i<=n;i++)if(isWet(x+(X-x)*i/n,y+(Y-y)*i/n))return true;return false};

// ---------------------------------------------------------------- a run
const LEVEL=()=>typeof Plus==='undefined'?1:Plus.level;
function fresh(id,seed){ground(id);S={v:1,city:id,seed,t:0,week:1,n:0,rail:0,own:{road:24,station:4,train:2,line:2,cross:2},links:[],homes:[],places:[],stns:[],lines:[],id:1,nh:5,np:20,rs:seed,lv:LEVEL()};sd=seed;
  while(S.lines.length<LINES)S.lines.push({st:[],loop:false,n:0});wake();
  const m=[(C.from[0]+C.from[2])/2,(C.from[1]+C.from[3])/2];let p=null;for(let i=0;i<400&&!p;i++){const x=Math.round(m[0]-1+(rnd()-.5)*4),y=Math.round(m[1]-1+(rnd()-.5)*3);if(free2(x,y))p=put('place',x,y,0)}
  for(let i=0;i<2;i++)home(0,p);p.pins=2;for(const o of[...S.homes,...S.places])o.born=-9;S.rs=sd}
/** Everything that follows from S, made again. */
function wake(){ground(S.city);sd=S.rs;Q=new Map;cars=[];trains=[];walkers=[];J=new Float64Array(N);links();stations();for(const h of S.homes)h.out=0;for(const p of S.places)p.come=0;for(const s of S.stns)s.hall=[];S.lines.forEach((l,i)=>{const n=l.n;l.n=0;l.dep=null;shape(l);for(let j=0;j<n;j++)addTrain(i)})}
function links(){roadV++;adj=Array.from({length:N},()=>[]);for(const e of S.links){const a=e/N|0,b=e%N;adj[a].push(b);adj[b].push(a)}bld=new Array(N).fill(null);for(const h of S.homes)bld[cell(h.x,h.y)]=h;for(const p of S.places)for(let i=0;i<4;i++)bld[cell(p.x+(i&1),p.y+(i>>1))]=p;field.clear()}
function stations(){netV++;stAt=new Array(N).fill(null);for(const s of S.stns)stAt[cell(s.x,s.y)]=s;hops.clear();field.clear()}
const stn=i=>S.stns.find(s=>s.id===i);

// ---------------------------------------------------------------- what is used of what one has
const paved=()=>{let n=0;for(let k=0;k<N;k++)if(adj[k].length&&!bld[k])n++;return n};
/** Bridges: water cells that hang together are one. Tunnels: one for every stretch of line that goes under water. Both are crossings. */
function crossings(){const seen=new Uint8Array(N);let n=0;for(let k=0;k<N;k++)if(wet[k]===2&&adj[k].length&&!seen[k]){n++;const q=[k];seen[k]=1;while(q.length)for(const b of adj[q.pop()])if(wet[b]===2&&!seen[b]){seen[b]=1;q.push(b)}}return n+S.lines.reduce((a,l)=>a+segs(l).reduce((b,s)=>b+(under(s[0],s[1])?1:0),0),0)}
const segs=l=>{const o=[];for(let i=1;i<l.st.length;i++)o.push([stn(l.st[i-1]),stn(l.st[i])]);if(l.loop)o.push([stn(l.st[l.st.length-1]),stn(l.st[0])]);return o};
/** The way of a line between two stations: along the eight directions, with one bend; the same way whichever end one starts from. */
function way(a,b){const f=a.id>b.id,A=f?b:a,B=f?a:b,x=A.x+.5,y=A.y+.5,X=B.x+.5,Y=B.y+.5,dx=X-x,dy=Y-y,m=Math.min(Math.abs(dx),Math.abs(dy)),sx=Math.sign(dx),sy=Math.sign(dy),o=[[x,y]];if(m>0&&Math.abs(dx)!==Math.abs(dy))o.push([X-sx*m,Y-sy*m]);o.push([X,Y]);return f?o.reverse():o}
function under(a,b){const w=way(a,b);for(let i=1;i<w.length;i++){const d=Math.hypot(w[i][0]-w[i-1][0],w[i][1]-w[i-1][1]),n=Math.ceil(d/.2);for(let j=0;j<=n;j++)if(isWet(w[i-1][0]+(w[i][0]-w[i-1][0])*j/n,w[i-1][1]+(w[i][1]-w[i-1][1])*j/n))return true}return false}
const used=()=>({road:paved(),station:S.stns.length,line:S.lines.filter(l=>l.st.length).length,train:S.lines.reduce((a,l)=>a+l.n,0),cross:crossings()});
const left=()=>{const u=used(),o={};for(const k in u)o[k]=S.own[k]-u[k];return o};

// ---------------------------------------------------------------- streets
const near=(a,b)=>Math.abs(a%GW-b%GW)<=1&&Math.abs((a/GW|0)-(b/GW|0))<=1&&a!==b,has=(a,b)=>adj[a]&&adj[a].includes(b);
/** One step of street; gives '' when it lies there, or why it cannot. */
function pave(a,b){if(!near(a,b)||has(a,b))return'';if(bld[a]&&bld[b])return'two';const ax=a%GW,ay=a/GW|0,bx=b%GW,by=b/GW|0;if(ax!==bx&&ay!==by&&has(cell(ax,by),cell(bx,ay)))return'x';
  const n=(!bld[a]&&!adj[a].length?1:0)+(!bld[b]&&!adj[b].length?1:0);if(n>S.own.road-paved())return'road';S.links.push(ek(a,b));links();if(crossings()>S.own.cross){S.links.pop();links();return'cross'}call('built');return''}
function lift(k){if(!adj[k].length)return false;S.links=S.links.filter(e=>(e/N|0)!==k&&e%N!==k);links();for(const[q,l]of Q){const a=q/N|0,b=q%N;if(!has(a,b)){for(const c of l)gone(c);Q.delete(q)}}return true}
function gone(c){c.dead=1;if(c.back){if(c.free)c.home.out--}else{if(c.st)c.home.out--;else c.home.out--;c.place.come--}}

/** From [from] over the streets to everywhere: how long and by which cell. Houses are ends, never a way through. */
function spread(from,jam){const d=new Float64Array(N).fill(1e9),p=new Int16Array(N).fill(-1),h=[];const push=(c,k)=>{let i=h.push([c,k])-1;while(i){const j=i-1>>1;if(h[j][0]<=h[i][0])break;const z=h[i];h[i]=h[j];h[j]=z;i=j}},pop=()=>{const r=h[0],l=h.pop();if(h.length){h[0]=l;let i=0;for(;;){let j=i*2+1;if(j>=h.length)break;if(j+1<h.length&&h[j+1][0]<h[j][0])j++;if(h[i][0]<=h[j][0])break;const z=h[i];h[i]=h[j];h[j]=z;i=j}}return r};
  for(const k of from){d[k]=0;push(0,k)}while(h.length){const[c,k]=pop();if(c>d[k]||bld[k]&&c>0)continue;for(const b of adj[k]){const v=c+(k%GW!==b%GW&&(k/GW|0)!==(b/GW|0)?1.414:1)/CARV+(adj[b].length>2?.22:0)+(jam?(Q.get(b*N+k)||[]).length*.55:0);if(v<d[b]){d[b]=v;p[b]=k;push(v,b)}}}return{d,p}}
const trail=(f,k)=>{const o=[k];while(f.p[k]>=0)o.push(k=f.p[k]);return o};

// ---------------------------------------------------------------- lines
function shape(l){l.seg=segs(l).map(([a,b])=>{const w=way(a,b),c=[0];for(let i=1;i<w.length;i++)c.push(c[i-1]+Math.hypot(w[i][0]-w[i-1][0],w[i][1]-w[i-1][1]));return{w,c,len:c[c.length-1]}});l.len=l.seg.reduce((a,s)=>a+s.len,0);hops.clear();netV++}
function along(s,f,o){let i=1;while(i<s.c.length-1&&s.c[i]<f)i++;const u=clamp((f-s.c[i-1])/(s.c[i]-s.c[i-1]||1),0,1),a=s.w[i-1],b=s.w[i];o.x=a[0]+(b[0]-a[0])*u;o.y=a[1]+(b[1]-a[1])*u;o.dx=b[0]-a[0];o.dy=b[1]-a[1]}
function addTrain(i){const l=S.lines[i];if(l.st.length<2)return false;l.n++;const n=l.st.length,a=(l.n-1)*Math.max(1,n>>1)%n;const q={l,i:!l.loop&&a===n-1?n-2:a,dir:1,f:0,hold:.4,in:[],x:0,y:0,dx:1,dy:0};trains.push(q);seat(q);hops.clear();return true}
function dropTrain(l){const i=trains.findIndex(q=>q.l===l);if(i<0)return;const q=trains[i],s=stn(l.st[q.i])||S.stns[0];for(const r of q.in)s?(r.s=s,s.hall.push(r)):lose(r);trains.splice(i,1);l.n--;hops.clear()}
/** After a line has changed: its trains find their place on it again. */
function redraw(l){if(l.st.length<2){while(l.n)dropTrain(l);l.st=[];l.loop=false}if(l.st.length<3)l.loop=false;shape(l);for(const q of trains)if(q.l===l){q.i=Math.min(q.i,l.st.length-1);if(!l.loop){if(q.i===l.st.length-1)q.dir=-1;if(!q.i)q.dir=1}q.f=Math.min(q.f,segOf(q).len);seat(q)}}
const segOf=q=>{const n=q.l.seg.length;return q.l.seg[((q.dir>0?q.i:q.i-1)%n+n)%n]};
function build(k){if(stAt[k]||bld[k])return'taken';if(wet[k])return'water';if(S.stns.length>=S.own.station)return'station';S.stns.push({id:S.id++,x:k%GW,y:k/GW|0,hall:[]});stations();call('built');return''}
function raze(s){for(const r of s.hall)lose(r);for(const w of walkers)if(w.s===s&&w.to==='s'){w.gone=1;lose(w)}s.hall=[];for(const l of S.lines){const i=l.st.indexOf(s.id);if(i>=0){l.st.splice(i,1)}}S.stns.splice(S.stns.indexOf(s),1);stations();for(const l of S.lines)redraw(l)}
/** Joins two stations on line [i]: starts it, makes it longer, closes it. Gives '' or why not. */
function join(i,a,b){const l=S.lines[i];if(a===b)return'same';const was=[l.st.slice(),l.loop],e=l.st.length-1;
  if(e<0){if(S.lines.filter(q=>q.st.length).length>=S.own.line)return'line';l.st=[a.id,b.id]}else if(l.loop)return'loop';
  else{let x=a.id,y=b.id;if(x!==l.st[0]&&x!==l.st[e]){const z=x;x=y;y=z}if(x!==l.st[0]&&x!==l.st[e])return'end';const head=x===l.st[0]&&x!==l.st[e];if(l.st.includes(y)){if(e>1&&(y===l.st[0]||y===l.st[e]))l.loop=true;else return'on'}else head?l.st.unshift(y):l.st.push(y);if(head&&!l.loop)for(const q of trains)if(q.l===l)q.i++}
  if(crossings()>S.own.cross){if(l.st[0]!==was[0][0])for(const q of trains)if(q.l===l)q.i--;l.st=was[0];l.loop=was[1];return'cross'}redraw(l);if(!l.n&&used().train<S.own.train)addTrain(i);call('built');return''}
function between(i,j,s){const l=S.lines[i];if(l.st.includes(s.id))return'on';l.st.splice(j+1,0,s.id);if(crossings()>S.own.cross){l.st.splice(j+1,1);return'cross'}for(const q of trains)if(q.l===l&&q.i>j)q.i++;redraw(l);return''}
/** How one gets to a place by metro, from every station that leads there: which line, where to get off, how long. */
function hop(p){let m=hops.get(p.id);if(m)return m;m=new Map;const px=p.x+1,py=p.y+1,d=new Map,done=new Set;for(const s of S.stns){const r=Math.hypot(s.x+.5-px,s.y+.5-py);if(r<=REACH){d.set(s.id,r/WALKV);m.set(s.id,{c:r/WALKV,l:null})}}
  for(;;){let u=null,c=1e9;for(const[k,v]of d)if(!done.has(k)&&v<c){c=v;u=k}if(u===null)break;done.add(u);for(const l of S.lines){if(!l.n)continue;const i=l.st.indexOf(u);if(i<0)continue;const wait=Math.min(14,l.len/(TRAINV*l.n))*.6+1;for(let j=0;j<l.st.length;j++){if(j===i||done.has(l.st[j]))continue;let a=0,b=0;const lo=Math.min(i,j),hi=Math.max(i,j);for(let q=0;q<l.seg.length;q++)(q>=lo&&q<hi)?a+=l.seg[q].len+2:b+=l.seg[q].len+2;const v=c+wait+(l.loop?Math.min(a,b):a)/TRAINV;if(!(d.get(l.st[j])<=v)){d.set(l.st[j],v);m.set(l.st[j],{c:v,l,off:u})}}}}
  hops.set(p.id,m);return m}

// ---------------------------------------------------------------- the town grows
const free1=(x,y)=>{if(x<0||y<0||x>=GW||y>=GH)return false;const k=cell(x,y);return!wet[k]&&!wood[k]&&!bld[k]&&!adj[k].length&&!stAt[k]};
const free2=(x,y)=>{for(let j=-1;j<3;j++)for(let i=-1;i<3;i++){const e=i<0||j<0||i>1||j>1;if(!e&&!free1(x+i,y+j))return false;if(e&&x+i>=0&&y+j>=0&&x+i<GW&&y+j<GH&&bld[cell(x+i,y+j)])return false}return true};
function put(k,x,y,c){const o=k==='home'?{id:S.id++,x,y,c,out:0,born:S.t}:{id:S.id++,x,y,c,pins:0,come:0,next:3,heat:0,born:S.t};S[k+'s'].push(o);links();hops.clear();if(!S.show)call('new',k,o);return o}
/** How far the town reaches now. */
function bound(w=S.week+S.t%WEEK/WEEK-1){const u=clamp(w/6.5,0,1),f=C.from,g=C.to;return f.map((v,i)=>v+(g[i]-v)*u)}
function spot(f,n=60,sc){const b=bound(Math.floor(S.t/WEEK)),e=f===free2?2.9:1.95;let best=null,m=-1e9;for(let i=0;i<n;i++){const x=Math.ceil(b[0]+rnd()*(b[2]-b[0]-e)),y=Math.ceil(b[1]+rnd()*(b[3]-b[1]-e));if(!f(x,y))continue;const v=sc(x,y);if(v>m){m=v;best=[x,y]}}return best}
function home(c,near0){const same=S.homes.filter(h=>h.c===c),pl=S.places.filter(p=>p.c===c);const at=spot(free1,70,(x,y)=>{let v=rnd()*2;for(const p of pl){const d=Math.hypot(p.x+1-x-.5,p.y+1-y-.5);if(d<3.2)v-=9;if(near0&&d>5)v-=d;if((near0||S.t<45)&&far(x+.5,y+.5,p.x+1,p.y+1))v-=S.t<WEEK*1.5?30:3}let d=9;for(const h of same)d=Math.min(d,Math.hypot(h.x-x,h.y-y));if(same.length&&!near0)v-=d*.45;for(const q of S.homes)if(Math.abs(q.x-x)+Math.abs(q.y-y)===1&&q.c!==c)v-=1;
  let o=0;for(let j=-1;j<2;j++)for(let i=-1;i<2;i++)if((i||j)&&x+i>=0&&y+j>=0&&x+i<GW&&y+j<GH&&!bld[cell(x+i,y+j)]&&!wet[cell(x+i,y+j)])o++;if(o<4)v-=8;return v});if(at)put('home',at[0],at[1],c);return at}
function place(){const have=[...new Set(S.places.map(p=>p.c))],lim=[1,2,3,3,4,5][Math.min(5,Math.floor(S.t/WEEK+.75))];let c=have.length<lim?have.length:pick(have);if(S.places.length>=15)return;const hs=S.homes.filter(h=>h.c===c);
  const at=spot(free2,90,(x,y)=>{let v=rnd()*3;for(const p of S.places){const d=Math.hypot(p.x-x,p.y-y);if(d<4)v-=(4-d)*2}let d=12;for(const h of hs)d=Math.min(d,Math.hypot(h.x-x,h.y-y));if(d<3.4)v-=9;return v});if(!at)return;const p=put('place',at[0],at[1],c);p.next=hs.length?8:14;if(hs.length<2){home(c,p);home(c,p)}}
function grow(dt){S.nh-=dt;S.np-=dt;const w=S.t/WEEK;
  if(S.np<=0){place();S.np=Math.max(24,43-w*2.6)}
  if(S.nh<=0){S.nh=Math.max(4.2,8.5-w*.5);if(S.homes.length<56){let b=null,m=-9;for(const c of new Set(S.places.map(p=>p.c))){const v=S.places.filter(p=>p.c===c).length*(2.6+w*.16)-S.homes.filter(h=>h.c===c).length;if(v>m){m=v;b=c}}if(b!==null&&m>-.6)home(b)}}}

// ---------------------------------------------------------------- who goes how
function lose(r){r.home.out--;r.place.come--}
let think=0;
function send(){const ps=S.places.filter(p=>p.pins>p.come).sort((a,b)=>b.heat-a.heat||b.pins-b.come-a.pins+a.come);for(const p of ps){const hs=S.homes.filter(h=>h.c===p.c&&h.out<2);if(!hs.length)continue;const ks=[0,1,2,3].map(i=>cell(p.x+(i&1),p.y+(i>>1))).filter(k=>adj[k].length),f=ks.length?spread(ks,1):null,m=hop(p);
    for(let g=Math.min(2,p.pins-p.come);g--;){let best=1e8,how=null;for(const h of hs){if(h.out>1)continue;const k=cell(h.x,h.y),wait=h.out*.8;if(f&&f.d[k]+wait<best){best=f.d[k]+wait;how={h,f,k}}
        for(const s of S.stns){const e=m.get(s.id);if(!e||!e.l||s.hall.length>15)continue;const c=e.c+Math.max(0,s.hall.length-4)*.8+wait,r=Math.hypot(s.x-h.x,s.y-h.y);if(r<=REACH){if(c+r/WALKV<best){best=c+r/WALKV;how={h,s}}}else if(adj[cell(s.x,s.y)].length){let g2=field.get(s.id);if(!g2)field.set(s.id,g2=spread([cell(s.x,s.y)]));if(c+g2.d[k]+1<best){best=c+g2.d[k]+1;how={h,s,f:g2,k}}}}}
      if(!how||best>70)break;how.h.out++;p.come++;if(how.f)ride(trail(how.f,how.k),{home:how.h,place:p,st:how.s||null});else walkers.push({home:how.h,place:p,s:how.s,to:'s',x:how.h.x+.5,y:how.h.y+.5,c:p.c})}}}
/** A car sets out along [path]. */
function ride(path,o){cars.push({path,i:0,s:.4,v:0,wait:0,in:0,x:cx(path[0]),y:cy(path[0]),dx:0,dy:0,c:o.place.c,...o})}
const lenOf=(a,b)=>a%GW!==b%GW&&(a/GW|0)!==(b/GW|0)?1.41421:1;
function enter(c,s){const a=c.path[c.i],b=c.path[c.i+1],q=a*N+b;let l=Q.get(q);if(!l)Q.set(q,l=[]);const z=l[l.length-1];if(z&&z.s<s+GAP&&!(c.wait>6))return false;c.s=z?Math.min(s,z.s-.08):s;c.q=q;c.in=1;c.wait=0;l.push(c);return true}
function drive(c,dt){if(!c.in){c.wait+=dt;if(!has(c.path[c.i],c.path[c.i+1]))return astray(c);if(!enter(c,.42))return;c.v=.6}
  const l=Q.get(c.q),j=l.indexOf(c),a=c.path[c.i],b=c.path[c.i+1],L=lenOf(a,b),last=c.i===c.path.length-2,end=last&&!(c.st&&!c.back)?L*.55:L;let lim=j>0?Math.min(end,l[j-1].s-GAP):end;c.v=Math.min(CARV,c.v+6*dt);let s=c.s+c.v*dt;if(s>=lim){if(lim>c.s)c.s=lim;if(j===0&&c.s>=end-1e-4){if(last)return arrive(c,l);const n=c.path[c.i+2];if(!has(b,n)){l.splice(j,1);return astray(c,b)}
      c.wait+=dt;if(adj[b].length>2&&J[b]>S.t&&c.wait<6){c.v*=.5;return}const o=c.q,w=c.wait;c.i++;if(enter(c,0)){l.splice(l.indexOf(c),1);if(adj[b].length>2)J[b]=S.t+.3}else{c.i--;c.q=o;c.wait=w;c.v=0}}else c.v*=.4}else c.s=s}
function astray(c,at=c.path[c.i]){/* the street is gone: another way from here, or none */const to=c.path[c.path.length-1],f=spread([to]);if(f.d[at]<1e8&&at!==to&&!bld[at]){c.path=trail(f,at);c.i=0;c.in=0;c.wait=0;return}gone(c)}
function arrive(c,l){l.splice(l.indexOf(c),1);if(c.back){c.dead=1;if(c.free)c.home.out--;return}const at=c.path[c.path.length-1],b=cell(c.home.x,c.home.y);
  if(c.st){if(stAt[at]===c.st){c.st.hall.push({home:c.home,place:c.place,s:c.st,c:c.c})}else lose(c)}else serve(c.place);
  const f=spread([b]);c.back=1;c.free=!c.st;if(f.d[at]>1e8||at===b){c.dead=1;if(c.free)c.home.out--;return}c.path=trail(f,at);c.i=0;c.in=0;c.wait=0}
function serve(p,rail){p.pins=Math.max(0,p.pins-1);p.come--;S.n++;if(rail)S.rail++;call('score',p,rail)}

// ---------------------------------------------------------------- trains
function swap(q){const l=q.l,s=stn(l.st[q.i]);if(!s)return;let n=0;q.in=q.in.filter(r=>{if(r.off!==s.id&&l.st.includes(r.off))return true;n++;call('off',r,l);alight(r,s);return false});
  const e=l.st.length-1;if(!l.loop){if(q.i===0)q.dir=1;if(q.i===e)q.dir=-1}
  s.hall=s.hall.filter(r=>{const h=hop(r.place).get(s.id);if(!h||!h.l){if(h)alight(r,s);else lose(r);return false}if(h.l!==l||q.in.length>=SEATS)return true;const o=l.st.indexOf(h.off);if(!l.loop&&Math.sign(o-q.i)!==q.dir)return true;if(l.loop){const m=l.st.length,d=((o-q.i)*q.dir%m+m)%m;if(d>m/2+.1)return true}r.off=h.off;r.rode=(r.rode||0)+1;q.in.push(r);n++;return false});q.hold=.45+n*.07;
  /* trains of one line keep apart: the next one waits here a little when the last has only just gone */if(l.n>1){const k=s.id*2+(q.dir>0?1:0),d=l.dep||(l.dep={}),gap=Math.min(7,l.len*(l.loop?1:2)/TRAINV/l.n*.75),w=(d[k]||-99)+gap-S.t;if(w>q.hold)q.hold=w;d[k]=S.t+q.hold}}
function alight(r,s){const h=hop(r.place).get(s.id);if(!h)return lose(r);if(h.l){r.s=s;s.hall.push(r);if(r.rode)call('change',r)}else walkers.push({...r,to:'p',s,x:s.x+.5,y:s.y+.5,c:r.place.c})}
function roll(q,dt){if(q.hold>0){q.hold-=dt;return}const g=segOf(q);q.f+=TRAINV*dt;if(q.f>=g.len){const n=q.l.st.length;q.i=((q.i+q.dir)%n+n)%n;q.f=0;swap(q)}seat(q)}
function seat(q){const g=segOf(q),fwd=q.dir>0;along(g,fwd?q.f:g.len-q.f,q);if(!fwd){q.dx=-q.dx;q.dy=-q.dy}}

// ---------------------------------------------------------------- the clock
function step(dt){if(S.over)return;const w=Math.floor(S.t/WEEK);S.t+=dt;if(!S.show)grow(dt);
  const ease=[1.3,1,.82][S.lv??1],hold=[62,40,30][S.lv??1],age=S.t/WEEK;
  for(const p of S.places){p.next-=dt;if(p.next<=0){p.next=Math.max(2.7,8-age*.5)*ease*(.75+rnd()*.5);if(p.pins<12)p.pins++}if(S.show)p.heat=0;else if(p.pins>CAP)p.heat+=dt/hold;else p.heat=Math.max(0,p.heat-dt/11);if(p.heat>=1){S.over=1;call('fail',p);return}}
  think-=dt;if(think<=0){think=.3;send()}
  for(const c of cars)if(!c.dead)drive(c,dt);if(cars.some(c=>c.dead))cars=cars.filter(c=>!c.dead);
  for(const q of trains)roll(q,dt);
  for(const r of walkers){const x=r.to==='s'?r.s.x+.5:r.place.x+1,y=r.to==='s'?r.s.y+.5:r.place.y+1,d=Math.hypot(x-r.x,y-r.y),m=WALKV*dt;if(d<=(r.to==='s'?.1:.75)){r.gone=1;if(r.to==='s')S.stns.includes(r.s)?r.s.hall.push({home:r.home,place:r.place,s:r.s,c:r.c}):lose(r);else{r.home.out--;serve(r.place,true)}}else{r.x+=(x-r.x)/d*m;r.y+=(y-r.y)/d*m}}if(walkers.some(r=>r.gone))walkers=walkers.filter(r=>!r.gone);
  if(!S.show&&Math.floor(S.t/WEEK)>w){S.week++;S.rs=sd;call('week')}}
/** What a new week offers: one hand for the streets, one for the rails. */
function offer(){const w=S.week,o=left();const A=[{road:13,cross:1},{road:18}],B=[{road:6,station:2,train:1},{road:4,station:2,line:1,train:1},{road:6,station:3,train:1}];
  const a=o.cross<1||w%2===0?A[0]:A[1];let b=S.own.line<LINES&&w%3===2?B[1]:w%3===1?B[2]:B[0];if(o.cross<1)b.cross=1;return[a,b]}
function take(b){for(const k in b)S.own[k]+=b[k];S.rs=sd}
const pack=()=>{const o=JSON.parse(JSON.stringify(S,(k,v)=>k==='hall'||k==='seg'||k==='dep'||k==='come'||k==='out'?undefined:v));return o};

/** The town on the title page, and a hand that lays streets by itself (for it and for the trials). */
function demo(id){fresh(id,7);S.show=1;S.homes=[];S.places=[];S.own={road:999,station:99,train:99,line:9,cross:99};const w=C.show,by=(x,y,f)=>{for(let r=0;r<5;r++)for(let j=-r;j<=r;j++)for(let i=-r;i<=r;i++)if(Math.max(Math.abs(i),Math.abs(j))===r&&f(x+i,y+j))return[x+i,y+j];return null},a=[];for(const p of w.places){const q=by(p[0],p[1],free2);if(q)put('place',...q,p[2])}for(const h of w.homes){const q=by(h[0],h[1],free1);if(q)put('home',...q,h[2])}for(const s of w.stns){const q=by(s[0],s[1],free1);build(cell(...q));a.push(S.stns[S.stns.length-1])}w.lines.forEach((l,i)=>{for(let j=1;j<l.length;j++)join(i,a[l[j-1]],a[l[j]]);if(S.lines[i].n<2)addTrain(i)});S.homes.forEach((h,i)=>{if(i%3||!S.stns.some(s=>Math.hypot(s.x-h.x,s.y-h.y)<REACH))auto(h)});for(const p of S.places){p.pins=3;p.next=1+rnd()*5}S.own.road=paved()}
function auto(h,dry){const s=cell(h.x,h.y),goal=new Set;for(const p of S.places)if(p.c===h.c)for(let i=0;i<4;i++)goal.add(cell(p.x+(i&1),p.y+(i>>1)));const d=new Float64Array(N).fill(1e9),p=new Int16Array(N).fill(-1),open=new Set([s]);d[s]=0;let e=-1;while(open.size){let k=-1,m=1e9;for(const q of open)if(d[q]<m){m=d[q];k=q}open.delete(k);if(goal.has(k)){e=k;break}if(bld[k]&&k!==s)continue;for(let j=-1;j<2;j++)for(let i=-1;i<2;i++){const x=k%GW+i,y=(k/GW|0)+j;if(!i&&!j||x<0||y<0||x>=GW||y>=GH)continue;const b=cell(x,y);if(wet[b]&&!(wet[b]<2)&&!adj[b].length&&dry!==0)continue;if(bld[b]&&!goal.has(b)||bld[k]&&bld[b])continue;const l=(i&&j?1.45:1)*(has(k,b)?.12:adj[b].length?.55:1),v=d[k]+l;if(v<d[b]){d[b]=v;p[b]=k;open.add(b)}}}if(e<0)return false;while(p[e]>=0){const r=pave(p[e],e);if(r)return false;e=p[e]}return true}
