/* Made to Measure: numbers, noise, matrices. Nothing here touches the page. */
'use strict';
const TAU=Math.PI*2,clamp=(v,a=0,b=1)=>v<a?a:v>b?b:v,lerp=(a,b,t)=>a+(b-a)*t,sstep=(a,b,v)=>{v=clamp((v-a)/(b-a));return v*v*(3-2*v)},wrap=a=>Math.atan2(Math.sin(a),Math.cos(a)),damp=(a,b,k,dt)=>a+(b-a)*(1-Math.exp(-k*dt)),dampA=(a,b,k,dt)=>a+wrap(b-a)*(1-Math.exp(-k*dt));
const rng=s=>{s=s>>>0||1;return()=>{s=s+0x6D2B79F5|0;let t=Math.imul(s^s>>>15,1|s);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}};
const hex=h=>[(h>>16&255)/255,(h>>8&255)/255,(h&255)/255],lin=h=>hex(h).map(v=>Math.pow(v,2.2));
const M4={id:()=>new Float32Array([1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1]),
  mul(a,b,o=new Float32Array(16)){for(let c=0;c<4;c++)for(let r=0;r<4;r++)o[c*4+r]=a[r]*b[c*4]+a[4+r]*b[c*4+1]+a[8+r]*b[c*4+2]+a[12+r]*b[c*4+3];return o},
  persp(f,a,n,z){const t=1/Math.tan(f/2);return new Float32Array([t/a,0,0,0,0,t,0,0,0,0,(z+n)/(n-z),-1,0,0,2*z*n/(n-z),0])},
  ortho(l,r,b,t,n,f){return new Float32Array([2/(r-l),0,0,0,0,2/(t-b),0,0,0,0,-2/(f-n),0,-(r+l)/(r-l),-(t+b)/(t-b),-(f+n)/(f-n),1])},
  look(e,c,u=[0,1,0]){const z=V3.norm(V3.sub(e,c)),x=V3.norm(V3.cross(u,z)),y=V3.cross(z,x);return new Float32Array([x[0],y[0],z[0],0,x[1],y[1],z[1],0,x[2],y[2],z[2],0,-V3.dot(x,e),-V3.dot(y,e),-V3.dot(z,e),1])},
  /** A thing at p, turned by yaw (0 looks along +z), tipped by pitch about its own x. */
  put(p,yaw=0,pitch=0,s=1,roll=0){const c=Math.cos(yaw),n=Math.sin(yaw),cp=Math.cos(pitch),sp=Math.sin(pitch),cr=Math.cos(roll),sr=Math.sin(roll);const X=[c,0,-n],Y=[n*sp,cp,c*sp],Z=[n*cp,-sp,c*cp],a=[0,1,2].map(i=>X[i]*cr+Y[i]*sr),b=[0,1,2].map(i=>Y[i]*cr-X[i]*sr);return new Float32Array([a[0]*s,a[1]*s,a[2]*s,0,b[0]*s,b[1]*s,b[2]*s,0,Z[0]*s,Z[1]*s,Z[2]*s,0,p[0],p[1],p[2],1])},
  pj(m,v){const w=m[3]*v[0]+m[7]*v[1]+m[11]*v[2]+m[15];return[(m[0]*v[0]+m[4]*v[1]+m[8]*v[2]+m[12])/w,(m[1]*v[0]+m[5]*v[1]+m[9]*v[2]+m[13])/w,w]}};
const V3={add:(a,b)=>[a[0]+b[0],a[1]+b[1],a[2]+b[2]],sub:(a,b)=>[a[0]-b[0],a[1]-b[1],a[2]-b[2]],mul:(a,s)=>[a[0]*s,a[1]*s,a[2]*s],dot:(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2],cross:(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]],len:a=>Math.hypot(a[0],a[1],a[2]),norm(a){const l=Math.hypot(a[0],a[1],a[2])||1;return[a[0]/l,a[1]/l,a[2]/l]},mix:(a,b,t)=>[lerp(a[0],b[0],t),lerp(a[1],b[1],t),lerp(a[2],b[2],t)]};
const TRK=()=>(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TRK()?r:e,pick=a=>Array.isArray(a)?t(a[0],a[1]):a;
