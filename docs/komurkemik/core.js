/* Coal & Bone: small helpers. Nothing here or in data, world, mine, battle and camp needs a page, so the rules also run in node (_test). */
'use strict';
const LANG=typeof navigator!=='undefined'?(navigator.language||''):'en';
const TR=LANG.toLowerCase().startsWith('tr');
const t=(e,r)=>TR?r:e;
/** 'English|Türkçe' */
const tt=s=>{if(!s)return'';const i=s.indexOf('|');return i<0?s:TR?s.slice(i+1):s.slice(0,i)};
const clamp=(v,a,b)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k,sgn=v=>v<0?-1:v>0?1:0,hyp=(x,y)=>Math.sqrt(x*x+y*y),TAU=Math.PI*2;
function RNG(s){s=s>>>0||1;const f=()=>{s=s+0x6D2B79F5|0;let q=Math.imul(s^s>>>15,1|s);q=q+Math.imul(q^q>>>7,61|q)^q;return((q^q>>>14)>>>0)/4294967296};
  f.i=(a,b)=>a+Math.floor(f()*(b-a+1));f.p=l=>l[Math.floor(f()*l.length)];f.c=p=>f()<p;f.r=(a,b)=>a+f()*(b-a);return f}
const rnd=()=>Math.random(),ri=(a,b)=>a+Math.floor(Math.random()*(b-a+1)),rr=(a,b)=>a+Math.random()*(b-a),pick=l=>l[Math.floor(Math.random()*l.length)],chance=p=>Math.random()<p;
const h2=(x,y,s)=>{let h=Math.imul(x,374761393)+Math.imul(y,668265263)+Math.imul(s|0,1274126177)|0;h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
/** Smooth noise, -1..1. */
function Noise(seed){const r=RNG(seed),n=new Float32Array(65536);for(let i=0;i<65536;i++)n[i]=r()*2-1;
  const at=(x,y)=>{const i=Math.floor(x),j=Math.floor(y);let u=x-i,v=y-j;u=u*u*(3-2*u);v=v*v*(3-2*v);const a=(j&255)<<8,b=(j+1&255)<<8,c=i&255,d=i+1&255,p=n[a|c],q=n[b|c];return(p+(n[a|d]-p)*u)*(1-v)+(q+(n[b|d]-q)*u)*v};
  at.f=(x,y,o)=>{let s=0,a=1,m=0;for(let i=0;i<o;i++){s+=at(x,y)*a;m+=a;a*=.5;x=x*2+17.3;y=y*2+5.7}return s/m};return at}
const hex=c=>{if(c.length===4)c='#'+c[1]+c[1]+c[2]+c[2]+c[3]+c[3];const n=parseInt(c.slice(1),16);return[n>>16,n>>8&255,n&255]};
const hx=(r,g,b)=>'#'+(1<<24|clamp(r|0,0,255)<<16|clamp(g|0,0,255)<<8|clamp(b|0,0,255)).toString(16).slice(1);
const mixc=(a,b,k)=>{const p=hex(a),q=hex(b);return hx(lerp(p[0],q[0],k),lerp(p[1],q[1],k),lerp(p[2],q[2],k))};
/** What the rules tell the page (sounds, words, sparks). In node nobody listens. */
const ON={};const tell=(k,...a)=>{const f=ON[k];if(f)f(...a)};
const fmt=n=>{n=Math.floor(n);return n<10000?''+n:n<1e6?(n/1e3).toFixed(n<1e5?1:0).replace('.0','')+'k':(n/1e6).toFixed(1).replace('.0','')+'M'};
