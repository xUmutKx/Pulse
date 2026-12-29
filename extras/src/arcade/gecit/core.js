/* The Pass: small things everybody uses, the settings and the save. */
const KEY='pulse.gecit';
const OPT={snd:1,mus:1,shake:1,lite:0,lang:'',clock:1,d3:1};
try{Object.assign(OPT,JSON.parse(localStorage.getItem(KEY+'.opt')||'{}'))}catch(e){}
const saveOpt=()=>{try{localStorage.setItem(KEY+'.opt',JSON.stringify(OPT))}catch(e){}};
const TR=()=>((typeof Lang!=='undefined'&&Lang.chosen?'':OPT.lang)||navigator.language||'').toLowerCase().startsWith('tr');
const t=(en,tr)=>TR()?tr:en;
/** a pair [English, Turkish] in the language of the phone */
const L=a=>a==null?'':typeof a==='string'?a:TR()?a[1]:a[0];
const clamp=(v,a,b)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k,smooth=k=>{k=clamp(k,0,1);return k*k*(3-2*k)};
/** numbers that come again from the same seed */
function RNG(seed){let a=seed>>>0;const f=()=>{a=(a+0x6D2B79F5)|0;let q=Math.imul(a^a>>>15,1|a);q=q+Math.imul(q^q>>>7,61|q)^q;return((q^q>>>14)>>>0)/4294967296};
  f.int=(x,y)=>x+Math.floor(f()*(y-x+1));f.pick=l=>l[Math.floor(f()*l.length)];f.ok=p=>f()<p;f.other=(l,not)=>{const m=l.filter(x=>x!==not);return m[Math.floor(f()*m.length)]};
  f.shuffle=l=>{l=l.slice();for(let i=l.length-1;i>0;i--){const j=Math.floor(f()*(i+1));[l[i],l[j]]=[l[j],l[i]]}return l};
  f.weigh=l=>{let s=0;for(const e of l)s+=e[1];let r=f()*s;for(const e of l){r-=e[1];if(r<=0)return e[0]}return l[l.length-1][0]};return f}
const hash=s=>{let h=2166136261;for(const c of String(s)){h^=c.charCodeAt(0);h=Math.imul(h,16777619)}return h>>>0};
const copy=o=>JSON.parse(JSON.stringify(o));
/* upper case as each language does it */
const up=s=>TR()?s.toLocaleUpperCase('tr'):s.toUpperCase();

/* ---------- the save: a tree of mornings, so that any day can be begun again and nothing is lost ---------- */
/* BOOK={v,cur,nodes:{id:{p,day,s}},endings:{},medals:{},best:{}} ; s is the state on that morning, live is the shift in hand */
let BOOK=null;
const newBook=()=>({v:1,cur:null,live:null,n:0,nodes:{},endings:{},medals:{},best:{},story:0,tot:{seen:0,right:0,held:0}});
function goodBook(b){return!!b&&b.v===1&&typeof b.nodes==='object'&&b.nodes!==null}
function setAside(raw){try{let i=1;while(localStorage.getItem(KEY+'.old'+i))i++;localStorage.setItem(KEY+'.old'+i,raw)}catch(e){}}
function readBook(){let raw=null;try{raw=localStorage.getItem(KEY)}catch(e){}if(!raw)return newBook();let b=null;try{b=JSON.parse(raw)}catch(e){}
  if(goodBook(b))return Object.assign(newBook(),b);
  // a save that cannot be read is set aside under a name of its own and kept
  setAside(raw);return newBook()}
function saveBook(){if(!BOOK)return;try{localStorage.setItem(KEY,JSON.stringify(BOOK))}catch(e){}}
const exportBook=()=>'GECIT1:'+btoa(unescape(encodeURIComponent(JSON.stringify(BOOK))));
function importBook(code){let b=null;try{const m=/GECIT1:([A-Za-z0-9+/=\s]+)/.exec(code);b=JSON.parse(decodeURIComponent(escape(atob(m[1].replace(/\s/g,'')))))}catch(e){return false}if(!goodBook(b))return false;
  if(BOOK&&Object.keys(BOOK.nodes).length)setAside(JSON.stringify(BOOK));BOOK=Object.assign(newBook(),b);saveBook();return true}
