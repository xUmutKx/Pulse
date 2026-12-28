/* Son Perde: small things everybody uses. No DOM in here, so the tests can run it alone. */
const TR=(typeof navigator!=='undefined'&&navigator.language||'').startsWith('tr'),t=(en,tr)=>TR?tr:en,L2=a=>TR?a[1]:a[0];
const TAU=Math.PI*2,clamp=(v,a,b)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k,smooth=k=>{k=clamp(k,0,1);return k*k*(3-2*k)},sgn=v=>v<0?-1:1;
const rnd=(a,b)=>a+Math.random()*(b-a),pick=a=>a[Math.random()*a.length|0],near=(v,to,d)=>v<to?Math.min(to,v+d):Math.max(to,v-d);
/* a seeded dice cup: the same seed always deals the same night */
function Dice(seed){let s=seed>>>0||1;const f=()=>{s=s+0x6D2B79F5|0;let q=Math.imul(s^s>>>15,1|s);q=q+Math.imul(q^q>>>7,61|q)^q;return((q^q>>>14)>>>0)/4294967296};f.r=(a,b)=>a+f()*(b-a);f.i=(a,b)=>a+Math.floor(f()*(b-a+1));f.pick=a=>a[Math.floor(f()*a.length)];f.mix=a=>{a=a.slice();for(let i=a.length;i>1;){const j=Math.floor(f()*i--);[a[i],a[j]]=[a[j],a[i]]}return a};f.w=o=>{let n=0;for(const k in o)n+=o[k];n*=f();for(const k in o)if((n-=o[k])<0)return k;return Object.keys(o)[0]};return f}
const hashStr=s=>{let h=2166136261;for(const c of s)h=Math.imul(h^c.charCodeAt(0),16777619);return h>>>0};
const T=32;
