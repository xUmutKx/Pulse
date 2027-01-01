/* Load Bearing (Moloz): small helpers shared by the rules, the drawings and the screens. Runs in node too (_test).
   One unit everywhere is one voxel, 12.5 cm: 8 voxels are a metre, gravity is 78 voxels/s². */
'use strict';
const LANG=typeof navigator!=='undefined'?(navigator.language||''):'en';
let TR=LANG.toLowerCase().startsWith('tr');
const t=(e,r)=>TR?r:e;
const clamp=(v,a,b)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k,TAU=Math.PI*2,smooth=k=>{k=clamp(k,0,1);return k*k*(3-2*k)};
const GRAV=78,M=8;
/** A row of numbers that always comes out the same for one seed. */
function RNG(s){s=s>>>0||1;const f=()=>{s=s+0x6D2B79F5|0;let q=Math.imul(s^s>>>15,1|s);q=q+Math.imul(q^q>>>7,61|q)^q;return((q^q>>>14)>>>0)/4294967296};
  f.i=(a,b)=>a+Math.floor(f()*(b-a+1));f.p=l=>l[Math.floor(f()*l.length)];f.c=p=>f()<p;f.r=(a,b)=>a+f()*(b-a);return f}
const seedOf=s=>{let h=2166136261;s=String(s);for(let i=0;i<s.length;i++)h=Math.imul(h^s.charCodeAt(i),16777619);return h>>>0||7};
const rnd=()=>Math.random(),rr=(a,b)=>a+Math.random()*(b-a),pick=l=>l[Math.floor(Math.random()*l.length)];
const h3=(x,y,z)=>{let h=Math.imul(x,374761393)+Math.imul(y,668265263)+Math.imul(z,1274126177)|0;h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
/** Smooth noise, 0..1. */
const vnoise=(x,y,s)=>{const i=Math.floor(x),j=Math.floor(y);let u=x-i,v=y-j;u=u*u*(3-2*u);v=v*v*(3-2*v);return lerp(lerp(h3(i,j,s),h3(i+1,j,s),u),lerp(h3(i,j+1,s),h3(i+1,j+1,s),u),v)};
const fbm=(x,y,s,o=3)=>{let a=0,m=0,k=1;for(let i=0;i<o;i++){a+=vnoise(x,y,s+i)*k;m+=k;k*=.5;x*=2;y*=2}return a/m};
const hex=c=>{const n=parseInt(c.slice(1),16);return[n>>16,n>>8&255,n&255]};
const now=()=>performance.now();
/* matrices: column-major 4x4 in Float32Array */
const M4={make:()=>{const m=new Float32Array(16);m[0]=m[5]=m[10]=m[15]=1;return m},
  persp(o,f,a,n,r){const k=1/Math.tan(f/2);o.fill(0);o[0]=k/a;o[5]=k;o[10]=(r+n)/(n-r);o[11]=-1;o[14]=2*r*n/(n-r);return o},
  ortho(o,l,r,b,tp,n,f){o.fill(0);o[0]=2/(r-l);o[5]=2/(tp-b);o[10]=-2/(f-n);o[12]=-(r+l)/(r-l);o[13]=-(tp+b)/(tp-b);o[14]=-(f+n)/(f-n);o[15]=1;return o},
  mul(o,a,b){for(let c=0;c<4;c++){const x=b[c*4],y=b[c*4+1],z=b[c*4+2],w=b[c*4+3];for(let r=0;r<4;r++)o[c*4+r]=a[r]*x+a[r+4]*y+a[r+8]*z+a[r+12]*w}return o},
  /** A view from an eye with the three axes right, up and back. */
  view(o,e,r,u,b){o[0]=r[0];o[4]=r[1];o[8]=r[2];o[1]=u[0];o[5]=u[1];o[9]=u[2];o[2]=b[0];o[6]=b[1];o[10]=b[2];o[3]=o[7]=o[11]=0;o[15]=1;
    o[12]=-(r[0]*e[0]+r[1]*e[1]+r[2]*e[2]);o[13]=-(u[0]*e[0]+u[1]*e[1]+u[2]*e[2]);o[14]=-(b[0]*e[0]+b[1]*e[1]+b[2]*e[2]);return o},
  inv(o,m){const a=m,b=new Float64Array(16);b[0]=a[5]*a[10]*a[15]-a[5]*a[11]*a[14]-a[9]*a[6]*a[15]+a[9]*a[7]*a[14]+a[13]*a[6]*a[11]-a[13]*a[7]*a[10];b[4]=-a[4]*a[10]*a[15]+a[4]*a[11]*a[14]+a[8]*a[6]*a[15]-a[8]*a[7]*a[14]-a[12]*a[6]*a[11]+a[12]*a[7]*a[10];b[8]=a[4]*a[9]*a[15]-a[4]*a[11]*a[13]-a[8]*a[5]*a[15]+a[8]*a[7]*a[13]+a[12]*a[5]*a[11]-a[12]*a[7]*a[9];b[12]=-a[4]*a[9]*a[14]+a[4]*a[10]*a[13]+a[8]*a[5]*a[14]-a[8]*a[6]*a[13]-a[12]*a[5]*a[10]+a[12]*a[6]*a[9];
    b[1]=-a[1]*a[10]*a[15]+a[1]*a[11]*a[14]+a[9]*a[2]*a[15]-a[9]*a[3]*a[14]-a[13]*a[2]*a[11]+a[13]*a[3]*a[10];b[5]=a[0]*a[10]*a[15]-a[0]*a[11]*a[14]-a[8]*a[2]*a[15]+a[8]*a[3]*a[14]+a[12]*a[2]*a[11]-a[12]*a[3]*a[10];b[9]=-a[0]*a[9]*a[15]+a[0]*a[11]*a[13]+a[8]*a[1]*a[15]-a[8]*a[3]*a[13]-a[12]*a[1]*a[11]+a[12]*a[3]*a[9];b[13]=a[0]*a[9]*a[14]-a[0]*a[10]*a[13]-a[8]*a[1]*a[14]+a[8]*a[2]*a[13]+a[12]*a[1]*a[10]-a[12]*a[2]*a[9];
    b[2]=a[1]*a[6]*a[15]-a[1]*a[7]*a[14]-a[5]*a[2]*a[15]+a[5]*a[3]*a[14]+a[13]*a[2]*a[7]-a[13]*a[3]*a[6];b[6]=-a[0]*a[6]*a[15]+a[0]*a[7]*a[14]+a[4]*a[2]*a[15]-a[4]*a[3]*a[14]-a[12]*a[2]*a[7]+a[12]*a[3]*a[6];b[10]=a[0]*a[5]*a[15]-a[0]*a[7]*a[13]-a[4]*a[1]*a[15]+a[4]*a[3]*a[13]+a[12]*a[1]*a[7]-a[12]*a[3]*a[5];b[14]=-a[0]*a[5]*a[14]+a[0]*a[6]*a[13]+a[4]*a[1]*a[14]-a[4]*a[2]*a[13]-a[12]*a[1]*a[6]+a[12]*a[2]*a[5];
    b[3]=-a[1]*a[6]*a[11]+a[1]*a[7]*a[10]+a[5]*a[2]*a[11]-a[5]*a[3]*a[10]-a[9]*a[2]*a[7]+a[9]*a[3]*a[6];b[7]=a[0]*a[6]*a[11]-a[0]*a[7]*a[10]-a[4]*a[2]*a[11]+a[4]*a[3]*a[10]+a[8]*a[2]*a[7]-a[8]*a[3]*a[6];b[11]=-a[0]*a[5]*a[11]+a[0]*a[7]*a[9]+a[4]*a[1]*a[11]-a[4]*a[3]*a[9]-a[8]*a[1]*a[7]+a[8]*a[3]*a[5];b[15]=a[0]*a[5]*a[10]-a[0]*a[6]*a[9]-a[4]*a[1]*a[10]+a[4]*a[2]*a[9]+a[8]*a[1]*a[6]-a[8]*a[2]*a[5];
    let d=a[0]*b[0]+a[1]*b[4]+a[2]*b[8]+a[3]*b[12];d=d?1/d:0;for(let i=0;i<16;i++)o[i]=b[i]*d;return o}};
