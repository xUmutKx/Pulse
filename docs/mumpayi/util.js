'use strict';
/* Small things every other file leans on. Runs in node too, for the automated player. */
const TR=typeof navigator!=='undefined'&&(navigator.language||'').toLowerCase().startsWith('tr'),t=(en,tr)=>TR?tr:en;
const TAU=Math.PI*2,PI=Math.PI,clamp=(v,a,b)=>v<a?a:v>b?b:v,mix=(a,b,k)=>a+(b-a)*k,smooth=k=>k*k*(3-2*k);
/** A dice cup that can be saved: its whole state is one number. */
function Rng(s){const r=()=>{r.s=(r.s+0x6D2B79F5)|0;let x=Math.imul(r.s^r.s>>>15,1|r.s);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296};
  r.s=s|0;r.i=n=>r()*n|0;r.of=a=>a[r()*a.length|0];r.r=(a,b)=>a+r()*(b-a);
  r.mix=a=>{a=a.slice();for(let i=a.length-1;i>0;i--){const j=r()*(i+1)|0;[a[i],a[j]]=[a[j],a[i]]}return a};return r}
const hash=s=>{let h=2166136261;for(let i=0;i<s.length;i++)h=Math.imul(h^s.charCodeAt(i),16777619);return h|0};
const copy=o=>JSON.parse(JSON.stringify(o));
