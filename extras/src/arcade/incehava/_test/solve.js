'use strict';
/* The solver: a search over the keys with the game's own physics (phys.js). It knows nothing of how the room was made.
   solve(room,{goal:'exit'|'note',from:state,max}) gives the keys, or null. */
const P=require('../phys.js');const {I,E0,T,key:{L,R,U,D,J,K,G}}=P;
const {X,Y,VX,VY,DASH,GR,STAM,DTM,DEAD,WON,NOTE,CLB,ROPE,COY,PREV,JVT,DRM,WJT}=I;
function field(r,goal){const {w,h}=r,d=new Float32Array(w*h).fill(1e9),q=[];const pass=(x,y)=>{const c=r.cells[y*w+x];return c!==1&&c!==2};
  if(goal==='exit')for(const e of r.x){if(e.s==='U')for(let x=e.a;x<e.b;x++){if(pass(x,0)){d[x]=0;q.push(x)}}else{const x=e.s==='R'?w-1:0;for(let y=Math.max(0,e.a);y<Math.min(h,e.b);y++)if(pass(x,y)){d[y*w+x]=0;q.push(y*w+x)}}}
  else for(const n of r.notes){const x=Math.floor((n.x+6)/T),y=Math.floor((n.y+6)/T);if(x>=0&&y>=0&&x<w&&y<h){d[y*w+x]=0;q.push(y*w+x)}}
  // Dijkstra by buckets of a third
  const B=[];for(const i of q)(B[0]||(B[0]=[])).push(i);for(let b=0;b<B.length;b++){const l=B[b];if(!l)continue;for(let z=0;z<l.length;z++){const i=l[z];if(Math.round(d[i]*3)!==b)continue;const x=i%w,y=(i/w)|0;for(const[a,c,k]of[[1,0,1],[-1,0,1],[0,1,1.2],[0,-1,1],[1,1,1.4],[-1,1,1.4],[1,-1,1.4],[-1,-1,1.4]]){const u=x+a,v=y+c;if(u<0||v<0||u>=w||v>=h||!pass(u,v))continue;if(a&&c&&!pass(u,y)&&!pass(x,v))continue;const sp=r.cells[v*w+u]>3&&r.cells[v*w+u]<8?3:0,n=d[i]+k+sp;if(n<d[v*w+u]-.01){d[v*w+u]=n;const m=Math.round(n*3);(B[m]||(B[m]=[])).push(v*w+u)}}}}
  return d}
class Heap{constructor(){this.k=[];this.v=[]}push(k,v){const a=this.k,b=this.v;let i=a.length;a.push(k);b.push(v);while(i){const p=(i-1)>>1;if(a[p]<=k)break;a[i]=a[p];b[i]=b[p];i=p}a[i]=k;b[i]=v}pop(){const a=this.k,b=this.v,r=b[0],k=a.pop(),v=b.pop(),n=a.length;if(n){let i=0;for(;;){let c=2*i+1;if(c>=n)break;if(c+1<n&&a[c+1]<a[c])c++;if(a[c]>=k)break;a[i]=a[c];b[i]=b[c];i=c}a[i]=k;b[i]=v}return r}get n(){return this.k.length}}
const DIRS=[R,L,U,D,R|U,L|U,R|D,L|D];
function solve(r,o={}){const goal=o.goal||'exit',max=o.max||400000,W=o.w||1.7,A=o.assist,jit=o.jit||0;let jn=(o.seed||1)*7919;const jr=()=>{jn=Math.imul(jn^jn>>>15,1|jn)+0x6D2B79F5|0;return((jn^jn>>>14)>>>0)/4294967296};const d=field(r,goal),w=r.w,h=r.h;
  const timed=r.e.some(e=>'MTxfu'.includes(e.k)&&(e.k!=='u'||e.P))||r.wind&&r.wind.P;let ents=r.e.filter(e=>'cbBkoig'.includes(e.k));
  const H=s=>{let x=Math.floor((s[X]+4)/T),y=Math.floor((s[Y]+6)/T);x=x<0?0:x>=w?w-1:x;const over=y<0?-y:0;y=y<0?0:y>=h?h-1:y;let v=d[y*w+x];if(v>1e8){v=1e9;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const u=x+a,q=y+b;if(u>=0&&q>=0&&u<w&&q<h)v=Math.min(v,d[q*w+u]+1)}if(v>1e8)v=400}return (v+over)*T/2.1};
  const key=s=>{let k=(s[X]>>2)+'|'+(s[Y]>>2)+'|'+Math.round(s[VX]/70)+'|'+Math.round(s[VY]/60)+'|'+s[DASH]+(s[GR]?'g':'')+(s[CLB]?'c':'')+(s[ROPE]===1?'r':'')+(s[DRM]?'m':'')+(s[DTM]>0?'d'+Math.round(s[I.DX]*2)+Math.round(s[I.DY]*2):'')+(s[JVT]>0?'j':'')+(s[STAM]/36|0);for(const e of ents){const a=s[e.s];if(e.k==='B'?a:e.k==='b'?a:e.k==='i'?a&&a<1000:a)k+=','+e.i+(e.k==='B'||e.k==='b'?':'+(a>>4):e.k==='c'?(a<100?'x':'y'):e.k==='i'?':'+(a>>3):'')}if(timed)k+='t'+(s[I.T]>>4);return k};
  const st=[],par=[],act=[],len=[];const heap=new Heap();const s0=o.from?o.from.slice():P.fresh(r);if(o.from)s0[NOTE]=s0[NOTE];st.push(s0);par.push(-1);act.push(null);len.push(0);heap.push(H(s0)*W,0);const seen=new Set([key(s0)]);
  const acts=[];for(const m of[R,L,0]){acts.push([m,m,5],[m,m|J,5,1],[m|J,m|J,8]);acts.push([m|G,m|G|J,5,1])}acts.push([U|G,U|G,8],[D|G,D|G,8],[G|R,G|R,4],[G|L,G|L,4],[R|U|G,R|U|G,8],[L|U|G,L|U|G,8],[D,D,8],[0,0,16]);for(const k of DIRS)acts.push([k,k|K,9,2]);
  let n=0;while(heap.n&&n<max){const i=heap.pop(),s=st[i];st[i]=null;if(!s)continue;n++;
    for(const a of acts){if(a[3]===2&&(s[DASH]<1||s[DTM]>0))continue;if((a[0]&G)&&!a[3]&&!(a[0]&(L|R))&&!s[CLB]&&s[ROPE]!==1&&!(a[0]&U))continue;
      const c=s.slice();let k=0,f=0,fin=0;const seq=[];for(;f<a[2];f++){k=f===0&&(a[3])?a[0]:a[1];P.step(r,c,o.map?o.map(r,c,k):k,A);seq.push(k);if(c[DEAD])break;if(goal==='note'?c[NOTE]:c[WON]){fin=1;break}}
      if(c[DEAD])continue;if(goal==='note'&&c[WON])continue;
      if(fin){const out=[seq];let q=i;while(q>=0&&act[q]){out.push(act[q]);q=par[q]}return{keys:out.reverse().flat(),n,end:c}}
      const kk=key(c);if(seen.has(kk))continue;seen.add(kk);const g=len[i]+a[2];if(g>(o.long||2400))continue;st.push(c);par.push(i);act.push(seq);len.push(g);heap.push((g+W*H(c))*(jit?1+jit*jr():1),st.length-1)}}
  return null}
module.exports={solve,field};
if(require.main===module){const GEN=require('../gen.js');const all=process.argv[2].split(',');let ok=0,n=0;for(let s=1;n<(+process.argv[3]||20);s++){const b=GEN.build(s,{n:[5,7],beats:Object.fromEntries(all.map(x=>[x,1])),diff:.5,way:process.argv[4]||'R',enter:process.argv[4]&&process.argv[4]!=='R'?'D':'L',exit:process.argv[4]==='U'?'U':'R'});if(!b)continue;n++;const t=Date.now(),q=solve(b.room,{});if(q)ok++;console.log(s,b.seq.join(' '),'script',b.fr.length,'solver',q?q.keys.length:'-','nodes',q?q.n:'max',Date.now()-t+'ms')}console.log(ok+'/'+n)}
