'use strict';
/* Shapes made in code. A Sculpt holds the corners of one body; every shape takes the colour, surface and bone that are set at that moment. bake() darkens what lies in folds and corners. */
const hex=c=>typeof c==='number'?[(c>>16&255)/255,(c>>8&255)/255,(c&255)/255]:c,shadeC=(c,k)=>{c=hex(c);return c.map(v=>clamp(v*k,0,1))},mixC=(a,b,k)=>{a=hex(a);b=hex(b);return a.map((v,i)=>mix(v,b[i],k))};
class Sculpt{constructor(q=1){this.q=q;this.P=[];this.N=[];this.C=[];this.M=[];this.B=[];this.I=[];this.m=[1,0,0,0,0,1,0,0,0,0,1,0];this.st=[];this.c=[.7,.7,.7];this.l=0;this.g=.1;this.e=0;this.t=0;this.a=0;this.b=0;this.w=0;this.sw=0;this.blk=0;this.R=rng(9)}
  n(k,min=3){return Math.max(min,Math.round(k*this.q))}
  /** colour, surface, gloss, own light */
  ink(c,l='plain',g=.1,e=0){this.c=hex(c);this.l=LY[l]??0;this.g=g;this.e=e;return this}
  dye(t=1){this.t=t;return this}
  bone(a,b=0,w=0){this.a=a;this.b=b;this.w=w;return this}
  sway(k){this.sw=k;return this}
  push(){this.st.push(this.m.slice());return this}pop(){this.m=this.st.pop();return this}
  mul(b){const a=this.m,o=new Array(12);for(let r=0;r<3;r++){const x=a[r*4],y=a[r*4+1],z=a[r*4+2];o[r*4]=x*b[0]+y*b[4]+z*b[8];o[r*4+1]=x*b[1]+y*b[5]+z*b[9];o[r*4+2]=x*b[2]+y*b[6]+z*b[10];o[r*4+3]=x*b[3]+y*b[7]+z*b[11]+a[r*4+3]}this.m=o;return this}
  at(x,y,z){return this.mul([1,0,0,x,0,1,0,y,0,0,1,z])}
  rx(a){const c=Math.cos(a),s=Math.sin(a);return this.mul([1,0,0,0,0,c,-s,0,0,s,c,0])}ry(a){const c=Math.cos(a),s=Math.sin(a);return this.mul([c,0,s,0,0,1,0,0,-s,0,c,0])}rz(a){const c=Math.cos(a),s=Math.sin(a);return this.mul([c,-s,0,0,s,c,0,0,0,0,1,0])}
  size(x,y=x,z=x){return this.mul([x,0,0,0,0,y,0,0,0,0,z,0])}
  /** Something drawn and the place it stands on given back. */
  in(f){this.push();f(this);return this.pop()}
  /** The same on both sides (x against -x): f(this, side). */
  both(f){for(const s of[1,-1]){this.push();if(s<0)this.size(-1,1,1);f(this,s);this.pop()}return this}
  vert(x,y,z,nx,ny,nz,o){const m=this.m;this.P.push(m[0]*x+m[1]*y+m[2]*z+m[3],m[4]*x+m[5]*y+m[6]*z+m[7],m[8]*x+m[9]*y+m[10]*z+m[11]);
    // normals through the stack by its cofactors, so that stretched shapes stay right
    const c0=m[5]*m[10]-m[6]*m[9],c1=m[6]*m[8]-m[4]*m[10],c2=m[4]*m[9]-m[5]*m[8],c3=m[2]*m[9]-m[1]*m[10],c4=m[0]*m[10]-m[2]*m[8],c5=m[1]*m[8]-m[0]*m[9],c6=m[1]*m[6]-m[2]*m[5],c7=m[2]*m[4]-m[0]*m[6],c8=m[0]*m[5]-m[1]*m[4],d=m[0]*c0+m[1]*c1+m[2]*c2<0?-1:1;let X=(c0*nx+c1*ny+c2*nz)*d,Y=(c3*nx+c4*ny+c5*nz)*d,Z=(c6*nx+c7*ny+c8*nz)*d;const l=Math.hypot(X,Y,Z)||1;this.N.push(X/l,Y/l,Z/l);
    const c=o&&o.c||this.c;this.C.push(c[0],c[1],c[2],1);this.M.push(o&&o.l!=null?o.l:this.l,o&&o.g!=null?o.g:this.g,o&&o.e!=null?o.e:this.e,this.t);const a=o&&o.a!=null?o.a:this.a,b=o&&o.b!=null?o.b:this.b,w=o&&o.w!=null?o.w:this.w;this.B.push(a,b,w,this.sw);return this.P.length/3-1}
  get flip(){const m=this.m;return m[0]*(m[5]*m[10]-m[6]*m[9])-m[1]*(m[4]*m[10]-m[6]*m[8])+m[2]*(m[4]*m[9]-m[5]*m[8])<0}
  tri(a,b,c){this.flip?this.I.push(a,c,b):this.I.push(a,b,c)}
  /** A sheet of nu by nv corners from f(i,j)=[x,y,z,opts]; seen from the side where u runs right and v runs up. */
  sheet(nu,nv,f,o={}){const g=[],W=o.wrap,nn=W?nu:nu+1;for(let j=0;j<=nv;j++)for(let i=0;i<nn;i++)g.push(f(i,j));const N=new Float32Array(g.length*3),id=(i,j)=>j*nn+(W?i%nu:i),add=(a,b,c)=>{const A=g[a],B=g[b],C=g[c],ux=B[0]-A[0],uy=B[1]-A[1],uz=B[2]-A[2],vx=C[0]-A[0],vy=C[1]-A[1],vz=C[2]-A[2],x=uy*vz-uz*vy,y=uz*vx-ux*vz,z=ux*vy-uy*vx;for(const q of[a,b,c]){N[q*3]+=x;N[q*3+1]+=y;N[q*3+2]+=z}};
    const T=[];for(let j=0;j<nv;j++)for(let i=0;i<nu;i++){const a=id(i,j),b=id(i+1,j),c=id(i+1,j+1),d=id(i,j+1);T.push([a,b,c],[a,c,d])}for(const q of T)add(...q);
    if(o.flat){for(const[a,b,c]of T){const A=g[a],B=g[b],C=g[c],n=[(B[1]-A[1])*(C[2]-A[2])-(B[2]-A[2])*(C[1]-A[1]),(B[2]-A[2])*(C[0]-A[0])-(B[0]-A[0])*(C[2]-A[2]),(B[0]-A[0])*(C[1]-A[1])-(B[1]-A[1])*(C[0]-A[0])],l=Math.hypot(...n);if(l<1e-9)continue;const q=[A,B,C].map(v=>this.vert(v[0],v[1],v[2],n[0]/l,n[1]/l,n[2]/l,v[3]));this.tri(...q)}return this}
    const b0=this.P.length/3;g.forEach((v,i)=>{let x=N[i*3],y=N[i*3+1],z=N[i*3+2],l=Math.hypot(x,y,z);if(l<1e-9){x=0;y=j0(v)?1:-1;z=0;l=1}this.vert(v[0],v[1],v[2],x/l,y/l,z/l,v[3])});function j0(){return true}
    for(const[a,b,c]of T){const A=g[a],B=g[b],C=g[c];if((A[0]===B[0]&&A[1]===B[1]&&A[2]===B[2])||(C[0]===B[0]&&C[1]===B[1]&&C[2]===B[2])||(A[0]===C[0]&&A[1]===C[1]&&A[2]===C[2]))continue;this.tri(b0+a,b0+b,b0+c)}
    if(o.two){const b1=this.P.length/3;g.forEach((v,i)=>{const x=N[i*3],y=N[i*3+1],z=N[i*3+2],l=Math.hypot(x,y,z)||1;this.vert(v[0],v[1],v[2],-x/l,-y/l,-z/l,v[3])});for(const[a,b,c]of T)this.tri(b1+a,b1+c,b1+b)}return this}
  /** A skin drawn over rings: [x,y,z, side radius, front radius, {c,a,b,w,...}]. sq 1 round .. 3 boxy; the ends are closed. */
  loft(r,o={}){if(this.blk)o={...o,n:4,min:4,rot:PI/4,sq:99,flat:1,soft:0};const nu=this.blk?4:this.n(o.n||10,o.min||4),sq=o.sq||1,L=r.length,T=r.map((p,i)=>{const a=r[Math.max(0,i-1)],b=r[Math.min(L-1,i+1)],d=[b[0]-a[0],b[1]-a[1],b[2]-a[2]],l=Math.hypot(...d)||1;return d.map(v=>v/l)});
    // side and front of each ring, carried along without a twist
    let s=o.side||(Math.abs(T[0][0])>.9?[0,0,1]:[1,0,0]);const fr=T.map(t=>{const k=s[0]*t[0]+s[1]*t[1]+s[2]*t[2];s=[s[0]-t[0]*k,s[1]-t[1]*k,s[2]-t[2]*k];const l=Math.hypot(...s)||1;s=s.map(v=>v/l);return[s,[s[1]*t[2]-s[2]*t[1],s[2]*t[0]-s[0]*t[2],s[0]*t[1]-s[1]*t[0]]]});
    const pw=v=>Math.sign(v)*Math.pow(Math.abs(v),1/sq),rot=o.rot||0,R=[...r];if(o.cap!==0){R.unshift([...r[0]]);R[0][3]=R[0][4]=0;R.push([...r[L-1]]);R[R.length-1][3]=R[R.length-1][4]=0}const ix=i=>o.cap!==0?clamp(i-1,0,L-1):i;
    if(o.cap!==0&&!o.soft){// closed with an edge: the lid is a sheet of its own
      this.sheet(nu,L-1,(i,j)=>ring(r[j],j,i),{wrap:1,flat:o.flat});for(const e of[0,L-1]){const c=r[e];if(c[3]<.004&&c[4]<.004)continue;const t=T[e],k=e?1:-1,b=this.P.length/3,q=c[5];this.vert(c[0],c[1],c[2],t[0]*k,t[1]*k,t[2]*k,q);for(let i=0;i<nu;i++){const p=ring(c,e,i);this.vert(p[0],p[1],p[2],t[0]*k,t[1]*k,t[2]*k,q)}for(let i=0;i<nu;i++){const a=b+1+i,d=b+1+(i+1)%nu;e?this.tri(b,a,d):this.tri(b,d,a)}}return this}
    const self=this;function ring(c,j,i){const a=i/nu*TAU+rot,[S,F]=fr[j],u=pw(Math.cos(a))*c[3],v=-pw(Math.sin(a))*(c[4]??c[3]);return[c[0]+S[0]*u+F[0]*v,c[1]+S[1]*u+F[1]*v,c[2]+S[2]*u+F[2]*v,c[5]]}
    return this.sheet(nu,R.length-1,(i,j)=>ring(R[j],ix(j),i),{wrap:1,flat:o.flat})}
  ball(x,y=x,z=x,o={}){if(this.blk){const u=-Math.cos(PI*(o.from??0))*y,v=-Math.cos(PI*(o.to??1))*y,k=.94;return this.in(()=>{this.at(0,(u+v)/2,0);this.box(x*2*k,(v-u)*(o.from||o.to?1:k),z*2*k,Math.min(x,y,z)>.05?.008:0)})}const nu=this.n(o.n||10,5),nv=this.n(o.m||7,3),a0=o.from??0,a1=o.to??1;return this.sheet(nu,nv,(i,j)=>{const a=-i/nu*TAU,b=PI*(1-mix(a0,a1,j/nv)),s=Math.sin(b);let k=1;if(o.bump)k+=o.bump*Math.sin(i%nu*5.3+j*7.1);return[Math.cos(a)*s*x*k,Math.cos(b)*y*k,Math.sin(a)*s*z*k,o.o]},{wrap:1,flat:o.flat,two:o.two})}
  /** A box about its middle with its edges cut by e; tx,tz narrow its top. */
  box(w,h,d,e=.0,tx=1,tz=tx){const x=w/2,y=h/2,z=d/2;if(this.q<.62)e=0;const F=(a,b,c,d)=>{const u=[b[0]-a[0],b[1]-a[1],b[2]-a[2]],v=[c[0]-a[0],c[1]-a[1],c[2]-a[2]],n=[u[1]*v[2]-u[2]*v[1],u[2]*v[0]-u[0]*v[2],u[0]*v[1]-u[1]*v[0]],l=Math.hypot(...n)||1,q=[a,b,c,d].filter(Boolean).map(p=>this.vert(p[0],p[1],p[2],n[0]/l,n[1]/l,n[2]/l));this.tri(q[0],q[1],q[2]);if(q[3]!=null)this.tri(q[0],q[2],q[3])};
    const p=(sx,sy,sz,k)=>{const X=sy>0?x*tx:x,Z=sy>0?z*tz:z;return[sx*(X-(k===0?0:e)),sy*(y-(k===1?0:e)),sz*(Z-(k===2?0:e))]},S=[-1,1];
    for(const s of S){const q=s>0;let a=[p(s,-1,1,0),p(s,-1,-1,0),p(s,1,-1,0),p(s,1,1,0)];F(...(q?a:a.reverse()));a=[p(-1,s,1,1),p(1,s,1,1),p(1,s,-1,1),p(-1,s,-1,1)];F(...(q?a:a.reverse()));a=[p(-1,-1,s,2),p(1,-1,s,2),p(1,1,s,2),p(-1,1,s,2)];F(...(q?a:a.reverse()))}
    if(e>0){for(const a of S)for(const b of S){let q=[p(a,-1,b,0),p(a,-1,b,2),p(a,1,b,2),p(a,1,b,0)];F(...(a*b>0?q.reverse():q));q=[p(-1,a,b,1),p(1,a,b,1),p(1,a,b,2),p(-1,a,b,2)];F(...(a*b>0?q.reverse():q));q=[p(a,b,-1,0),p(a,b,1,0),p(a,b,1,1),p(a,b,-1,1)];F(...(a*b>0?q.reverse():q));for(const c of S){q=[p(a,b,c,0),p(a,b,c,1),p(a,b,c,2)];F(...(a*b*c>0?q:q.reverse()))}}}return this}
  /** A round post from y=0 up: profile [[r,y],...] turned about Y. */
  spin(pr,o={}){return this.loft(pr.map(p=>[0,p[1],0,p[0],p[0],p[2]]),{n:o.n||10,...o})}
  rod(a,b,r,q=r,n=6,o={}){return this.loft([[...a,r,r],[...b,q,q]],{n,...o})}
  /** A flat outline [[x,y],..] (going left round) with a thickness, standing in the xy plane. */
  cut(o,d,k=0){const z=d/2,n=o.length,cx=o.reduce((s,p)=>s+p[0],0)/n,cy=o.reduce((s,p)=>s+p[1],0)/n;for(const s of[1,-1]){const b=this.vert(cx,cy,s*(z+k),0,0,s),q=o.map(p=>this.vert(p[0],p[1],s*z,0,0,s));for(let i=0;i<n;i++)s>0?this.tri(b,q[i],q[(i+1)%n]):this.tri(b,q[(i+1)%n],q[i])}for(let i=0;i<n;i++){const a=o[i],b=o[(i+1)%n],x=b[1]-a[1],y=a[0]-b[0],l=Math.hypot(x,y)||1,q=[[a[0],a[1],z],[a[0],a[1],-z],[b[0],b[1],-z],[b[0],b[1],z]].map(p=>this.vert(p[0],p[1],p[2],x/l,y/l,0));this.tri(q[0],q[1],q[2]);this.tri(q[0],q[2],q[3])}return this}
  /** One blade or cloth seen from both sides. */
  leaf(a,b,c,d){return this.sheet(1,1,(i,j)=>j?(i?c:d):(i?b:a),{two:1})}
  /** Darkens the corners that see little sky. */
  bake(o={}){const P=this.P,N=this.N,n=P.length/3;if(!n)return this;let a=[1e9,1e9,1e9],b=[-1e9,-1e9,-1e9];for(let i=0;i<n*3;i+=3)for(let k=0;k<3;k++){a[k]=Math.min(a[k],P[i+k]);b[k]=Math.max(b[k],P[i+k])}const G=o.g||(this.q>.8?46:26),s=Math.max(b[0]-a[0],b[1]-a[1],b[2]-a[2],.01)/(G-3),d=[0,1,2].map(k=>Math.ceil((b[k]-a[k])/s)+3),V=new Uint8Array(d[0]*d[1]*d[2]),at=(x,y,z)=>{const i=((x-a[0])/s+1.5)|0,j=((y-a[1])/s+1.5)|0,k=((z-a[2])/s+1.5)|0;return i<0||j<0||k<0||i>=d[0]||j>=d[1]||k>=d[2]?-1:(k*d[1]+j)*d[0]+i};
    const I=this.I;for(let t=0;t<I.length;t+=3){const A=I[t]*3,B=I[t+1]*3,C=I[t+2]*3,l=Math.max(Math.hypot(P[A]-P[B],P[A+1]-P[B+1],P[A+2]-P[B+2]),Math.hypot(P[A]-P[C],P[A+1]-P[C+1],P[A+2]-P[C+2])),m=Math.min(24,Math.ceil(l/s*1.3)+1);for(let u=0;u<=m;u++)for(let v=0;v<=m-u;v++){const x=u/m,y=v/m,z=1-x-y,q=at(P[A]*z+P[B]*x+P[C]*y,P[A+1]*z+P[B+1]*x+P[C+1]*y,P[A+2]*z+P[B+2]*x+P[C+2]*y);if(q>=0)V[q]=1}}
    const D=Sculpt.D,gr=o.ground!==false,k=o.k??1;for(let i=0;i<n;i++){const x=P[i*3],y=P[i*3+1],z=P[i*3+2],nx=N[i*3],ny=N[i*3+1],nz=N[i*3+2];let oc=0,w=0;for(const e of D){const c=e[0]*nx+e[1]*ny+e[2]*nz;if(c<.15)continue;w+=c;for(let r=G>40?3:2;r<(G>40?12:8);r+=G>40?1.5:1){const Y=y+ny*s*.9+e[1]*s*r;if(gr&&Y<a[1]-s*.2){oc+=c*.55*(1-r/(G>40?14:9));break}const q=at(x+nx*s*.9+e[0]*s*r,Y,z+nz*s*.9+e[2]*s*r);if(q<0)break;if(V[q]){oc+=c*(1-r/(G>40?15:10));break}}}this.C[i*4+3]*=clamp(1-oc/w*.95*k,.16,1)}return this}
  done(){const n=this.P.length/3,v=new ArrayBuffer(n*28),f=new Float32Array(v),b=new Int8Array(v),u=new Uint8Array(v);let r=0,top=0;for(let i=0;i<n;i++){const o=i*28;f[i*7]=this.P[i*3];f[i*7+1]=this.P[i*3+1];f[i*7+2]=this.P[i*3+2];r=Math.max(r,Math.hypot(this.P[i*3],this.P[i*3+2]));top=Math.max(top,this.P[i*3+1]);for(let k=0;k<3;k++)b[o+12+k]=clamp(this.N[i*3+k]*127,-127,127);b[o+15]=clamp(this.B[i*4+3]*127,0,127);for(let k=0;k<4;k++)u[o+16+k]=clamp(this.C[i*4+k]*255,0,255);u[o+20]=this.M[i*4];for(let k=1;k<4;k++)u[o+20+k]=clamp(this.M[i*4+k]*255,0,255);u[o+24]=this.B[i*4];u[o+25]=this.B[i*4+1];u[o+26]=clamp(this.B[i*4+2]*255,0,255)}return{v,i:n>65535?new Uint32Array(this.I):new Uint16Array(this.I),r,top,n}}}
Sculpt.D=(()=>{const o=[];for(let i=0;i<22;i++){const y=1-(i+.5)/22*2,r=Math.sqrt(1-y*y),a=i*2.39996;o.push([Math.cos(a)*r,y,Math.sin(a)*r])}return o})();
