/* Patika: numbers, noise and matrices. Nothing here touches the page. */
'use strict';
const TAU=Math.PI*2,clamp=(v,a=0,b=1)=>v<a?a:v>b?b:v,lerp=(a,b,t)=>a+(b-a)*t,sstep=(a,b,v)=>{v=clamp((v-a)/(b-a));return v*v*(3-2*v)},turnTo=a=>Math.atan2(Math.sin(a),Math.cos(a)),damp=(a,b,k,dt)=>a+(b-a)*(1-Math.exp(-k*dt));
/** The same numbers from the same seed, always. */
const rng=s=>{s=s>>>0||1;return()=>{s=s+0x6D2B79F5|0;let t=Math.imul(s^s>>>15,1|s);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}};
/** A sheet of chance, read round and round: quicker than reckoning a hash at every corner of every cell. */
const HASH=(()=>{const r=rng(90125),a=new Float32Array(65536);for(let i=0;i<65536;i++)a[i]=r();return a})();
const hash2=(x,y,s=0)=>HASH[(x+s*37&255)|((y+s*91&255)<<8)];
const noise2=(x,y,s=0)=>{const X=Math.floor(x),Y=Math.floor(y);let u=x-X,v=y-Y;u=u*u*(3-2*u);v=v*v*(3-2*v);const i=X+s*37&255,j=(Y+s*91&255)<<8,i2=i+1&255,j2=j+256&65535,a=HASH[i|j],b=HASH[i2|j],c=HASH[i|j2],d=HASH[i2|j2];return a+(b-a)*u+(c-a)*v+(a-b-c+d)*u*v};
/** -1..1 */
const fbm=(x,y,o=3,s=0)=>{let r=0,a=.5,n=0;for(let i=0;i<o;i++){r+=a*(noise2(x,y,s+i*17)*2-1);n+=a;x=x*2.03+5.1;y=y*2.03-3.7;a*=.5}return r/n};
const hex=h=>[h>>16&255,h>>8&255,h&255],mixc=(a,b,t)=>[lerp(a[0],b[0],t),lerp(a[1],b[1],t),lerp(a[2],b[2],t)],lin=c=>c.map(v=>Math.pow(v/255,2.2));
/* matrices lie in columns, as WebGL takes them */
const M4={id:()=>new Float32Array([1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1]),
  mul(a,b,o=new Float32Array(16)){for(let c=0;c<4;c++)for(let r=0;r<4;r++)o[c*4+r]=a[r]*b[c*4]+a[4+r]*b[c*4+1]+a[8+r]*b[c*4+2]+a[12+r]*b[c*4+3];return o},
  persp(f,a,n,z){const t=1/Math.tan(f/2);return new Float32Array([t/a,0,0,0,0,t,0,0,0,0,(z+n)/(n-z),-1,0,0,2*z*n/(n-z),0])},
  ortho(l,r,b,t,n,f){return new Float32Array([2/(r-l),0,0,0,0,2/(t-b),0,0,0,0,-2/(f-n),0,-(r+l)/(r-l),-(t+b)/(t-b),-(f+n)/(f-n),1])},
  look(e,c,u=[0,1,0]){let z=V3.norm(V3.sub(e,c)),x=V3.norm(V3.cross(u,z)),y=V3.cross(z,x);return new Float32Array([x[0],y[0],z[0],0,x[1],y[1],z[1],0,x[2],y[2],z[2],0,-V3.dot(x,e),-V3.dot(y,e),-V3.dot(z,e),1])},
  /** From three axes and a place. */
  axes:(x,y,z,p)=>new Float32Array([x[0],x[1],x[2],0,y[0],y[1],y[2],0,z[0],z[1],z[2],0,p[0],p[1],p[2],1]),
  trs(p,yaw=0,pitch=0,roll=0,s=1){const cy=Math.cos(yaw),sy=Math.sin(yaw),cp=Math.cos(pitch),sp=Math.sin(pitch),cr=Math.cos(roll),sr=Math.sin(roll);
    // yaw about y (0 looks along +z), then pitch (nose up is positive), then roll to the right
    const f=[sy*cp,sp,cy*cp],r0=[cy,0,-sy],u0=[-sy*sp,cp,-cy*sp],x=[r0[0]*cr+u0[0]*sr,r0[1]*cr+u0[1]*sr,r0[2]*cr+u0[2]*sr],y=[u0[0]*cr-r0[0]*sr,u0[1]*cr-r0[1]*sr,u0[2]*cr-r0[2]*sr];
    return M4.axes(V3.mul(x,s),V3.mul(y,s),V3.mul(f,s),p)},
  pt:(m,v)=>[m[0]*v[0]+m[4]*v[1]+m[8]*v[2]+m[12],m[1]*v[0]+m[5]*v[1]+m[9]*v[2]+m[13],m[2]*v[0]+m[6]*v[1]+m[10]*v[2]+m[14]],
  pj(m,v){const w=m[3]*v[0]+m[7]*v[1]+m[11]*v[2]+m[15];return[(m[0]*v[0]+m[4]*v[1]+m[8]*v[2]+m[12])/w,(m[1]*v[0]+m[5]*v[1]+m[9]*v[2]+m[13])/w,w]}};
const V3={add:(a,b)=>[a[0]+b[0],a[1]+b[1],a[2]+b[2]],sub:(a,b)=>[a[0]-b[0],a[1]-b[1],a[2]-b[2]],mul:(a,s)=>[a[0]*s,a[1]*s,a[2]*s],dot:(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2],cross:(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]],len:a=>Math.hypot(a[0],a[1],a[2]),norm(a){const l=Math.hypot(a[0],a[1],a[2])||1;return[a[0]/l,a[1]/l,a[2]/l]},mix:(a,b,t)=>[lerp(a[0],b[0],t),lerp(a[1],b[1],t),lerp(a[2],b[2],t)]};
const TRK=()=>(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TRK()?r:e,pick=a=>Array.isArray(a)?t(a[0],a[1]):a;
