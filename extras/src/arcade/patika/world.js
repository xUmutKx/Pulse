/* Patika: a trail and the piece of mountain round it, made from a number. The same number gives the same ground on every phone.
   +z is downhill. W.h is the height of the ground on a net of C metres; decks (ramps, bridges) lie over it. */
'use strict';
const CELL=1.25,NEAR=50;
/** id 0..55; bake: {seed,bells} found beforehand by _test/bake.js, with which every trail is known to be rideable. */
function makeTrail(id,bake){
  const mi=id>>3,lv=id&7,M=MOUNTS[mi],seed=(bake&&bake.seed)||1000+id*77,R=rng(seed),hard=clamp((lv*.1+mi*.09)),sd=seed%997;
  const W={id,mi,lv,M,seed,hard};
  /* ---- the mountain before anybody walked on it ---- */
  const S=M.slope*(1+lv*.022),A=M.rough,ST=M.step;
  const raw=(x,z)=>{let y=-S*z+A*fbm(x/85,z/85,2,sd)+1.5*fbm(x/21,z/21,2,sd+5);
    if(M.terr){const u=y/ST+.9*fbm(x/46,z/46,2,sd+9),f=Math.floor(u),q=u-f,k=M.terr*sstep(-.25,.35,fbm(x/60,z/60,1,sd+13)+.15);y+=ST*(sstep(.6,.97,q)-q)*k}
    return y+.28*fbm(x/4.5,z/4.5,1,sd+21)};
  /** Far off the land falls away at the sides and behind the top, so that it is a mountain and not a slope. */
  let cx=0,zEnd=1;const wide=(x,z)=>{const d=Math.max(0,Math.abs(x-cx)-95),b=Math.max(0,-z-25);return raw(x,z)-d*d*.0035-b*b*.006+Math.max(0,d-150)*.25};
  /* ---- where the trail goes ---- */
  const L=Math.round(430+lv*62+mi*18),n=L+1,X=new Float32Array(n+32),Z=new Float32Array(n+32),T=new Float32Array(n+32),K=new Float32Array(n+32),H=new Float32Array(n+32),B=new Float32Array(n+32),N=n+30;
  {let x=0,z=0,a=0,want=0,left=26,side=R()<.5?1:-1,wob=0,rad=lerp(15,8.5,hard);
    for(let i=0;i<N;i++){X[i]=x;Z[i]=z;T[i]=a;if(left--<=0){const q=R();if(i>n-34){want=0;left=99}else if(q<.52){side=-side;want=side*lerp(.75,1.28,R());left=26+R()*38|0;wob=0}else if(q<.72){want=(R()-.5)*.6;left=18+R()*20|0;wob=0}else{want=side*.25;left=34+R()*20|0;wob=.85}}
      const w=want+(wob?Math.sin(i*.16)*wob:0),d=turnTo(w-a);K[i]=clamp(d*.25,-1/rad,1/rad);a+=K[i];x+=Math.sin(a);z+=Math.cos(a)}}
  let x0=1e9,x1=-1e9;for(let i=0;i<N;i++){x0=Math.min(x0,X[i]);x1=Math.max(x1,X[i])}cx=(x0+x1)/2;zEnd=Z[N-1];
  for(let i=0;i<N;i++){H[i]=raw(X[i],Z[i]);B[i]=lerp(1.75,1.1,hard)*(1+.25*fbm(i/14,1,1,sd+31))}
  const soft=(a,r)=>{const o=new Float32Array(N);for(let i=0;i<N;i++){let s=0,c=0;for(let j=Math.max(0,i-r);j<=Math.min(N-1,i+r);j++){s+=a[j];c++}o[i]=s/c}a.set(o)};
  soft(H,7);soft(H,6);
  const maxS=lerp(.4,.58,hard);for(let i=1;i<N;i++){H[i]=clamp(H[i],H[i-1]-maxS,H[i-1]+.02)}soft(H,2);
  // the top and the camp are level
  for(let i=0;i<9;i++)H[i]=lerp(H[9]+.35,H[i],sstep(5,9,i));for(let i=n-6;i<N;i++)H[i]=lerp(H[i],H[n-6]-.5,sstep(n-6,n+2,i));
  for(let i=0;i<9;i++)B[i]=2.6;for(let i=n-4;i<N;i++)B[i]=lerp(B[i],6,sstep(n-4,n+6,i));
  /* ---- the stream, the gully or the lava: it runs downhill and crosses what it meets ---- */
  const decks=[],streams=[],used=[];const kind=M.liquid,far=(s,d)=>used.every(u=>Math.abs(u-s)>d),note=[];
  const nS=(M.wet>1.4?2:M.wet>.9?1+(R()<.35):R()<M.wet?1:0)+(lv>4&&M.wet>.5?1:0);
  for(let q=0;q<nS;q++){const i=Math.round(lerp(.16,.84,(q+R()*.7)/nS)*n),xr=X[i],zr=Z[i],w=kind==='ice'?3.2+R()*2:1.5+R()*1.1,sz=zr-46-R()*20,ez=Math.min(zEnd+20,zr+70+R()*60),pts=[];for(let z=sz;z<=ez;z+=1){pts.push([xr+9*(fbm(z/34,q*9.7,2,sd+41)-fbm(zr/34,q*9.7,2,sd+41)),z])}streams.push({pts,w,sz,ez,kind,cross:[]})}
  for(const s of streams){for(let i=12;i<n-12;i++){const at=j=>{const p=s.pts[Math.round(Z[j]-s.sz)];return p?X[j]-p[0]:null},a=at(i),b=at(i+1);if(a===null||b===null||a*b>0)continue;const p=s.pts[Math.round(Z[i]-s.sz)],p2=s.pts[Math.min(s.pts.length-1,Math.round(Z[i]-s.sz)+3)],sa=Math.atan2(p2[0]-p[0],p2[1]-p[1]),ca=Math.abs(Math.sin(T[i]-sa));
      const half=clamp((s.w+.9)/Math.max(.3,ca),2.4,7),wild=kind==='lava'||kind==='dry';let how=kind==='ice'?'ice':wild?'bridge':R()<.5?'ford':'bridge';if(how!=='ice'&&ca>.8&&hard>.25&&R()<.4&&far(i,20)&&Math.abs(K[i-6])<.03)how='jump';
      s.cross.push({i,half,how});used.push(i);if(how==='bridge'||how==='jump'){const h=Math.ceil(half)+1,a0=i-h,b0=i+h;
        if(how==='bridge'){for(let j=a0;j<=b0;j++){const q=(j-a0)/(b0-a0);X[j]=lerp(X[a0],X[b0],q);Z[j]=lerp(Z[a0],Z[b0],q)}decks.push({k:'bridge',a:a0,b:b0,w:lerp(1.6,1.1,hard)})}
        else{const a=i-Math.ceil(half)-3;decks.push({k:'ramp',a,b:a+3,w:1.3,up:.62});for(let j=i;j<Math.min(N,i+14);j++)H[j]-=.5*sstep(0,2,j-i)*(1-sstep(8,14,j-i))}}}}
  /* ---- what the trail builders put on it ---- */
  {const bag=[];for(const k in M.mix)for(let i=0;i<M.mix[k];i++)bag.push(k);let s=34+R()*10;const gap=lerp(40,23,hard);
    while(s<n-36){const i=Math.round(s),str=[-4,0,4,8,12].every(d=>Math.abs(K[i+d]||0)<.045);if(far(i,15)){let k=bag[R()*bag.length|0];if((k==='ramp'||k==='drop')&&!str)k=R()<.5?'rocks':'rolls';
        if(k==='ramp'&&H[i]-H[i+10]>.5){const up=lerp(.4,.85,hard*.6+R()*.4);decks.push({k:'ramp',a:i,b:i+3,w:1.25,up});used.push(i);note.push([i,'ramp'])}
        else if(k==='drop'){const D=lerp(.8,2.1,hard*.75+R()*.25);for(let j=Math.max(0,i-18);j<Math.min(N,i+20);j++)H[j]+=j<=i?D*.5*sstep(i-18,i,j):-D*.5*(1-sstep(i+1,i+20,j));used.push(i);note.push([i,'drop',D])}
        else if(k==='rolls'){const m=3+(R()*3|0),w=5+R()*2;for(let j=i;j<i+m*w&&j<N;j++)H[j]+=.3*(1-Math.cos((j-i)/w*TAU))*.5*lerp(.8,1.5,hard);used.push(i+8);note.push([i,'rolls'])}
        else if(k==='log'){used.push(i);note.push([i,'log',R()<.5?1:-1])}
        else if(k==='rocks'){used.push(i);note.push([i,'rocks',R()<.5?1:-1])}}
      s+=gap*(.8+R()*.7)}
    /* every trail has something to fly off: where it runs straight and falls away, and nothing else is near */
    const want=2+(hard*2.2|0);let have=decks.filter(d=>d.k==='ramp').length;for(let t=0;t<260&&have<want;t++){const i=24+(R()*(n-60)|0);if(far(i,10)&&[-5,-1,3,7,11,15].every(d=>Math.abs(K[i+d]||0)<.05)&&H[i]-H[i+10]>.5){decks.push({k:'ramp',a:i,b:i+3,w:1.3,up:lerp(.35,.7,hard*.5+R()*.5)});used.push(i);note.push([i,'ramp']);have++}}}
  /* ---- the net ---- */
  const gx0=Math.floor((x0-NEAR-4)/CELL)*CELL,gz0=Math.floor((-34)/CELL)*CELL,nx=Math.ceil((x1+NEAR+4-gx0)/CELL)+1,nz=Math.ceil((zEnd+34-gz0)/CELL)+1,G=nx*nz;
  const h=new Float32Array(G),dist=new Float32Array(G).fill(99),sumW=new Float32Array(G),sumH=new Float32Array(G),rim=new Float32Array(G).fill(1.5),near=new Uint8Array(G),liq=new Float32Array(G).fill(-1e9),block=new Uint8Array(G),RB=13;
  for(let i=0;i<N;i++){const a=Math.max(0,Math.ceil((X[i]-RB-gx0)/CELL)),b=Math.min(nx-1,Math.floor((X[i]+RB-gx0)/CELL)),c=Math.max(0,Math.ceil((Z[i]-RB-gz0)/CELL)),d=Math.min(nz-1,Math.floor((Z[i]+RB-gz0)/CELL));
    for(let v=c;v<=d;v++)for(let u=a;u<=b;u++){const q=Math.hypot(gx0+u*CELL-X[i],gz0+v*CELL-Z[i]);if(q>=RB)continue;const g=v*nx+u,w=Math.pow(1-q/RB,7);sumW[g]+=w;sumH[g]+=w*H[i];if(q<dist[g]){dist[g]=q;rim[g]=B[i]}}
    if(i%6===0){const r=NEAR/CELL|0,U=Math.round((X[i]-gx0)/CELL),V=Math.round((Z[i]-gz0)/CELL);for(let v=Math.max(0,V-r);v<=Math.min(nz-1,V+r);v++){const k=Math.sqrt(r*r-(v-V)*(v-V))|0;near.fill(1,v*nx+Math.max(0,U-k),v*nx+Math.min(nx-1,U+k)+1)}}}
  for(let v=0;v<nz;v++)for(let u=0;u<nx;u++){const g=v*nx+u;if(!near[g])continue;const x=gx0+u*CELL,z=gz0+v*CELL;let y=wide(x,z);if(dist[g]<RB){const th=sumH[g]/sumW[g],df=Math.abs(th-y),hw=rim[g]+.35,t=sstep(hw,Math.min(RB-.5,hw+2.4+df*1.15),dist[g]);y=lerp(th+.05*Math.min(1,dist[g]/hw)**2,y,t)}h[g]=y}
  const gridH=(x,z)=>{let u=(x-gx0)/CELL,v=(z-gz0)/CELL;if(u<0||v<0||u>=nx-1||v>=nz-1)return wide(x,z);const a=u|0,b=v|0;u-=a;v-=b;const g=b*nx+a;if(!near[g]||!near[g+1]||!near[g+nx]||!near[g+nx+1])return wide(x,z);const p=h[g],q=h[g+1],r=h[g+nx],s=h[g+nx+1];return u+v<1?p+(q-p)*u+(r-p)*v:s+(r-s)*(1-u)+(q-s)*(1-v)};
  /* the bed of the streams is cut when the trail is there, so that a bridge has something under it */
  for(const s of streams){const P=s.pts,y=s.y=new Float32Array(P.length),dp=s.dp=new Float32Array(P.length).fill(kind==='ice'?0:kind==='dry'?1.3:1.05);let low=1e9;for(let i=0;i<P.length;i++){y[i]=gridH(P[i][0],P[i][1])-(kind==='ice'?.1:.3);for(const c of s.cross){const q=Math.hypot(P[i][0]-X[c.i],P[i][1]-Z[c.i]);if(c.how==='ford'&&q<c.half+1.5){dp[i]=.2;y[i]=Math.min(y[i],H[c.i]-.1)}else if(c.how!=='ford'&&c.how!=='ice'&&q<c.half+2)y[i]=Math.min(y[i],H[c.i]-1)}low=y[i]=Math.min(y[i],low)}
    for(const c of s.cross)if(c.how==='ford'){const k=clamp(Math.round(Z[c.i]-s.sz),0,P.length-1);if(H[c.i]-y[k]>.55){c.how='bridge';const q=Math.ceil(c.half)+1;decks.push({k:'bridge',a:c.i-q,b:c.i+q,w:lerp(1.35,.95,hard)});for(let i=0;i<P.length;i++)if(Math.hypot(P[i][0]-X[c.i],P[i][1]-Z[c.i])<c.half+1.5)dp[i]=1}}
    const r=s.w*2.3,wide_=s.cross.filter(c=>c.how==='bridge'||c.how==='jump'),over=(x,z)=>wide_.some(c=>Math.hypot(x-X[c.i],z-Z[c.i])<c.half+.4);for(let i=0;i<P.length;i++){const a=Math.max(0,Math.ceil((P[i][0]-r-gx0)/CELL)),b=Math.min(nx-1,Math.floor((P[i][0]+r-gx0)/CELL)),c=Math.max(0,Math.ceil((P[i][1]-r-gz0)/CELL)),d=Math.min(nz-1,Math.floor((P[i][1]+r-gz0)/CELL));for(let v=c;v<=d;v++)for(let u=a;u<=b;u++){const q=Math.hypot(gx0+u*CELL-P[i][0],gz0+v*CELL-P[i][1])/s.w;if(q>2.3)continue;const g=v*nx+u;if(!near[g])continue;let to=q<1?y[i]-dp[i]*(1-q*q):y[i]+(q-1)*(kind==='ice'?1.1:1.5)*Math.max(.35,dp[i]),top=y[i];if(dist[g]<rim[g]+1.1&&!over(gx0+u*CELL,gz0+v*CELL)){const th=sumH[g]/sumW[g];if(kind==='lava'){if(h[g]<th)h[g]=th;liq[g]=-1e9;block[g]=1;continue}to=Math.max(to,th-.16);top=Math.min(top,th-.02)}if(to<h[g])h[g]=to;if(q<1.25&&kind!=='dry'&&!block[g])liq[g]=Math.max(liq[g],top)}}}
  /* decks get their heights from the ground at their ends */
  for(const d of decks){d.x=X[d.a];d.z=Z[d.a];const ex=X[d.b]-d.x,ez=Z[d.b]-d.z;d.len=Math.hypot(ex,ez);d.yaw=Math.atan2(ex,ez);d.s=Math.sin(d.yaw);d.c=Math.cos(d.yaw);if(d.k==='ramp'){d.y0=gridH(d.x,d.z)-.03;d.y1=Math.max(gridH(X[d.b],Z[d.b]),d.y0-.9)+d.up}else{d.y0=H[d.a]+.05;d.y1=H[d.b]+.05}}
  W.height=gridH;
  /** What is under the wheels at x,z for something at height y: the ground or a deck. */
  W.floor=(x,z,y)=>{let r=gridH(x,z);for(const d of decks){const a=x-d.x,b=z-d.z,f=a*d.s+b*d.c;if(f<-.02||f>d.len+.02)continue;const q=a*d.c-b*d.s;if(q>d.w||q<-d.w)continue;const k=d.y0+(d.y1-d.y0)*clamp(f/d.len);if(k>r&&y>k-.75)r=k}return r};
  W.onDeck=(x,z,y)=>{for(const d of decks){const a=x-d.x,b=z-d.z,f=a*d.s+b*d.c,q=a*d.c-b*d.s;if(f>=0&&f<=d.len&&Math.abs(q)<=d.w&&Math.abs(y-(d.y0+(d.y1-d.y0)*f/d.len))<.5)return d}return null};
  const gi=(x,z)=>{const u=Math.round((x-gx0)/CELL),v=Math.round((z-gz0)/CELL);return u<0||v<0||u>=nx||v>=nz?-1:v*nx+u};
  /** Distance from the middle of the trail (up to 13 m, else 99), and how wide the trail is there. */
  W.off=(x,z)=>{const g=gi(x,z);return g<0?99:dist[g]};W.rim=(x,z)=>{const g=gi(x,z);return g<0?0:rim[g]};
  W.liquid=(x,z)=>{const g=gi(x,z);return g<0?-1e9:liq[g]};W.near=(x,z)=>{const g=gi(x,z);return g>=0&&near[g]===1};
  const slope=(x,z)=>Math.hypot(gridH(x+.9,z)-gridH(x-.9,z),gridH(x,z+.9)-gridH(x,z-.9))/1.8;
  /* ---- what one can run into: cells of 4 metres ---- */
  const cells=new Map(),ck=(x,z)=>(Math.floor(x/4)+2000)*8192+Math.floor(z/4)+500,put=o=>{const r=o.r+.6;for(let a=Math.floor((o.x-r)/4);a<=Math.floor((o.x+r)/4);a++)for(let b=Math.floor((o.z-r)/4);b<=Math.floor((o.z+r)/4);b++){const k=(a+2000)*8192+b+500;let l=cells.get(k);if(!l)cells.set(k,l=[]);l.push(o)}return o};
  W.hits=(x,z)=>cells.get(ck(x,z))||W.none;W.none=[];
  const clear=(x,z,r)=>{for(const o of W.hits(x,z))if(Math.hypot(o.x-x,o.z-z)<o.r+r)return false;return true};
  /* props: kind -> [x,y,z,size,turn,tint]... */
  const props=W.props={},add=(k,x,z,s,yaw=R()*TAU,y=gridH(x,z),tint=R())=>{(props[k]||(props[k]=[])).push([x,y,z,s,yaw,tint])};
  const solid={pine:[.28,7],pineD:[.3,9],pineS:[.28,7],beech:[.3,6],beechR:[.3,6],beechO:[.3,6],birch:[.2,6],mossy:[.42,7],juniper:[.34,2.4],cactus:[.26,2.4],dead:[.22,3.5],deadS:[.22,3.5],poplar:[.25,7],basalt:[1.25,2.6],tower:[2.5,9],towerS:[1.45,5],ice:[.8,1.8]},S0=new Set(['bush','fern']);
  for(const q of note){const i=q[0],rx=Math.cos(T[i]),rz=-Math.sin(T[i]);
    if(q[1]==='log'){const sgn=q[2],w=B[i],l=w*1.3+1.4,m=w*.25*sgn+sgn*.7,x=X[i]+rx*m,z=Z[i]+rz*m,o={k:'log',x,z,r:l/2+.4,ax:rx,az:rz,l:l/2,top:gridH(x,z)+.34};put(o);add('log',x,z,l,T[i]+Math.PI/2,gridH(x,z)+.13)}
    if(q[1]==='rocks'){const sgn=q[2],w=B[i];for(let j=0;j<5+lv*.5;j++){const a=i+(R()*13|0),big=R()<.35,m=(big?sgn*(w*.25+R()*w*.9):(R()*2-1)*w),x=X[a]+Math.cos(T[a])*m,z=Z[a]-Math.sin(T[a])*m,s=big?.42+R()*.25:.13+R()*.12;if(!clear(x,z,s+(big?.5:.1)))continue;const y=gridH(x,z);add('rock',x,z,s,undefined,y);put({k:'rock',x,z,r:s*.95,top:y+s*.78,y})}}}
  const C2=3.1;for(let v=0;v*C2<zEnd+60;v++)for(let u=0;gx0+u*C2<x1+NEAR;u++){const x=gx0+(u+R())*C2,z=gz0+(v+R())*C2;const g=gi(x,z);if(g<0||!near[g])continue;const d=dist[g],lush=sstep(-.35,.5,fbm(x/24,z/24,2,sd+61)),sl=slope(x,z),wet=liq[g]>-1e8||streams.some(s=>{const p=s.pts[Math.round(z-s.sz)];return p&&Math.abs(p[0]-x)<s.w*1.6});let r=R();if(wet)continue;
    for(const[k,w]of M.trees){const p=w*C2*C2*.052*(.35+1.3*lush);if(r<p){const big=solid[k],rad=S0.has(k)?.5:big[0]*1.2;if(sl<(big&&big[0]>1?.7:1.15)&&d>rim[g]+rad+.55+(big&&big[0]>1?1.2:0)&&clear(x,z,rad+.35)&&z>-26&&!(d<13&&z>zEnd-26)){const s=.75+R()*.55;add(k,x,z,s);if(big)put({k:'tree',x,z,r:big[0]*(big[0]>1?s:1),top:gridH(x,z)+big[1]*s})}r=9;break}r-=p}
    if(r<9&&r<M.rocks*.16&&d>rim[g]+1&&sl<1.3){const s=.3+R()**2.5*1.25;if(clear(x,z,s+.3)){const y=gridH(x,z)-s*.15;add(R()<.5?'rock':'rock2',x,z,s,undefined,y);put({k:'rock',x,z,r:s*.92,top:y+s*.8,y})}}}
  /* small things that nothing runs into */
  {const m=M.small;for(let i=0;i<Math.min(5200,G*.03);i++){const x=gx0+R()*(nx-2)*CELL,z=gz0+R()*(nz-2)*CELL,g=gi(x,z);if(g<0||!near[g]||dist[g]<rim[g]*.95||liq[g]>-1e8)continue;if(dist[g]>26&&R()<.6)continue;if(slope(x,z)>1.1)continue;add(m[R()*m.length|0],x,z,.7+R()*.7)}}
  /* a stone row along the rim here and there, so that the trail reads from afar */
  for(let i=14;i<n-10;i+=3+(R()*7|0)){const s=R()<.5?1:-1,w=B[i]+.35+R()*.3,x=X[i]+Math.cos(T[i])*w*s,z=Z[i]-Math.sin(T[i])*w*s;if(clear(x,z,.3)&&W.liquid(x,z)<-1e8)add('rock2',x,z,.1+R()*.12)}
  /* ---- gates, bells and the camp ---- */
  W.gates=[];{let s=0;const every=lerp(92,118,hard);while(s<n-60){s+=every;let b=Math.round(s);for(let d=0;d<18;d++){const c=Math.round(s)+(d&1?d:-d);if(c<n-40&&used.every(u=>c<u-9||c>u+13)&&Math.abs(K[c])<.05){b=c;break}}if(b<n-38)W.gates.push(b);s=b}}
  W.bells=[];{const c=[];for(let j=0;j<900&&c.length<60;j++){const i=20+R()*(n-60)|0,s=R()<.5?1:-1,m=5+R()*8,a=T[i]+s*(.5+R()*.8),x=X[i]+Math.sin(a)*m,z=Z[i]+Math.cos(a)*m,g=gi(x,z);if(g<0||dist[g]<rim[g]+2.6||liq[g]>-1e8||slope(x,z)>.62||!clear(x,z,1.25))continue;let k=-1;for(let q=i+14;q<Math.min(n,i+110);q++)if(Math.hypot(X[q]-x,Z[q]-z)<16&&H[q]<gridH(x,z)-.2){k=q;break}if(k<0)continue;c.push([x,z,i,k])}
    W.bellTry=c;const take=bake&&bake.bells?bake.bells.map(i=>c[i]).filter(Boolean):[0,1,2].map(q=>c.filter(b=>b[2]>=n*q/3&&b[2]<n*(q+1)/3)[0]||c[q]).filter(Boolean);for(const b of take){W.bells.push({x:b[0],z:b[1],y:gridH(b[0],b[1]),i:b[2],to:b[3]})}W.bells.sort((a,b)=>a.i-b.i)}
  {const k=n+14,r=T[n];W.camp={x:X[k]+Math.cos(r)*3.4,z:Z[k]-Math.sin(r)*3.4,yaw:r+2.4,i:n};W.camp.y=gridH(W.camp.x,W.camp.z)}
  /* beasts stand where the land is open */
  W.beasts=[];for(let j=0;j<260&&W.beasts.length<7;j++){const i=30+R()*(n-60)|0,s=R()<.5?1:-1,m=5+R()*9,x=X[i]+Math.cos(T[i])*m*s,z=Z[i]-Math.sin(T[i])*m*s,g=gi(x,z);if(g<0||dist[g]<rim[g]+2||slope(x,z)>.55||liq[g]>-1e8||!clear(x,z,.8)||W.beasts.some(b=>Math.hypot(b.x-x,b.z-z)<9))continue;W.beasts.push({x,z,y:gridH(x,z),yaw:R()*TAU,s:.85+R()*.3,ph:R()*9})}
  Object.assign(W,{L:n-1,N,X,Z,T,K,H,B,decks,streams,note,gx0,gz0,nx,nz,h,dist,rimA:rim,nearA:near,liqA:liq,wide,cx,zEnd,slopeAt:slope,cells,put});
  /** The number of the nearest metre of trail, looked for round [i]. */
  W.along=(x,z,i,r=40)=>{let b=1e9,k=i;for(let j=Math.max(0,i-r);j<=Math.min(N-1,i+r);j++){const d=(X[j]-x)**2+(Z[j]-z)**2;if(d<b){b=d;k=j}}return k};
  return W}
