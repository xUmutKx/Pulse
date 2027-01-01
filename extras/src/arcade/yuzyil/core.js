/* A Century Apart: small things everybody needs. Words in two languages, luck that two phones share, keeping. */
'use strict';
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e,tt=p=>Array.isArray(p)?p[TR?1:0]:p,$=i=>document.getElementById(i),
  clamp=(v,a,b)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k,TAU=Math.PI*2,mod=(a,n)=>(a%n+n)%n,range=n=>Array.from({length:n},(_,i)=>i),copy=o=>JSON.parse(JSON.stringify(o)),sum=l=>l.reduce((a,b)=>a+b,0),same=(a,b)=>JSON.stringify(a)===JSON.stringify(b),sgn=v=>v<0?-1:v>0?1:0;
/** Luck from a number: the same on both phones. Whole numbers only go into the riddles, so that no two machines round them differently. */
class Rng{constructor(s){this.s=s>>>0||1}
  u(){let x=this.s=this.s+0x6D2B79F5>>>0;x=Math.imul(x^x>>>15,x|1);x^=x+Math.imul(x^x>>>7,x|61);return(x^x>>>14)>>>0}
  f(){return this.u()/4294967296}int(n){return this.u()%n}to(a,b){return a+this.int(b-a+1)}pick(l){return l[this.int(l.length)]}yes(p=.5){return this.f()<p}
  mix(l){l=l.slice();for(let i=l.length-1;i>0;i--){const j=this.int(i+1);[l[i],l[j]]=[l[j],l[i]]}return l}some(l,n){return this.mix(l).slice(0,n)}sub(k){return new Rng(hash(this.s+':'+k))}}
function hash(s){let h=2166136261;s=String(s);for(let i=0;i<s.length;i++){h^=s.charCodeAt(i);h=Math.imul(h,16777619)}h^=h>>>13;h=Math.imul(h,0x5bd1e995);return(h^h>>>15)>>>0}
/** Numbers as words: one thing and its counted form. */
const esc=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
/* ---- keeping: one key for the journey, one for the settings. Nothing is ever cleared; what cannot be read is put aside */
const KEY='yuzyil.v1',SET='yuzyil.set',FRESH=()=>({v:1,seed:0,ch:0,room:0,st:0,s:null,done:{},best:0,time:0,hints:0,solved:0,flip:0,letters:['',''],lv:1,end:null,rooms:{}});
const Keep={d:FRESH(),set:{snd:.8,mus:.5,sens:1,inv:0,lock:1,q:-1,size:1,nick:'',cb:0,bob:1},
  load(){let s=null;try{s=localStorage.getItem(KEY);if(s)this.take(JSON.parse(s))}catch(e){try{if(s)localStorage.setItem(KEY+'.old',s)}catch(x){}}try{Object.assign(this.set,JSON.parse(localStorage.getItem(SET)||'{}'))}catch(e){}},
  take(o){if(!o||o.v!==1||typeof o!=='object')throw Error('not ours');const f=FRESH();for(const k in f)if(o[k]!==undefined&&(f[k]===null||typeof o[k]===typeof f[k]))f[k]=o[k];this.d=f},
  save(){try{localStorage.setItem(KEY,JSON.stringify(this.d))}catch(e){}},saveSet(){try{localStorage.setItem(SET,JSON.stringify(this.set))}catch(e){}},
  text(){return'YUZYIL1:'+btoa(unescape(encodeURIComponent(JSON.stringify(this.d))))},
  read(s){s=String(s).trim();if(!s.startsWith('YUZYIL1:'))throw Error('not ours');this.take(JSON.parse(decodeURIComponent(escape(atob(s.slice(8).replace(/\s+/g,''))))));this.save()}};
