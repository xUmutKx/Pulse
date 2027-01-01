/* Patika: keeping. One record for everything and a small one for the best ride of each trail. Nothing is ever thrown away: what cannot be read is put aside. */
'use strict';
const KEY='patika.v1',LS={get(k){try{return localStorage.getItem(k)}catch(e){return null}},set(k,v){try{localStorage.setItem(k,v);return true}catch(e){return false}}};
const fresh=()=>({v:1,got:{},bike:'goat',paint:{},shirt:0,m:0,falls:0,bells:0,km:0,runs:0,opt:{diff:1,auto:-1,steer:'stick',js:1,sens:1,vol:.8,mus:.6,sound:1,ghost:1,gfx:'auto',open:0,map:1,cam:1,km:1}});
const fill=s=>{const f=fresh(),o=Object.assign(f,s);o.opt=Object.assign(fresh().opt,s.opt||{});if(s.opt&&!s.opt.js)o.opt.steer='stick';for(const k in o.got)if(!(+k>=0&&+k<TOTAL))delete o.got[k];if(!BIKES.some(b=>b.k===o.bike))o.bike='goat';return o};
let SV=fresh();{const s=LS.get(KEY);if(s){try{const o=JSON.parse(s);if(!o||o.v!==1||typeof o.got!=='object')throw 0;SV=fill(o)}catch(e){LS.set(KEY+'.old',s)}}}
const keep=()=>LS.set(KEY,JSON.stringify(SV)),OPT=SV.opt;
/** got[id]: f finished, t best time in hundredths, c fewest falls, b bells as bits, n night. */
const gotOf=id=>SV.got[id]||(SV.got[id]={}),aimT=(id,d=OPT.diff)=>Math.round(BAKE[id].t*EASY[d].t),mayFall=id=>(id&7)/3|0;
const medals=(id,g=SV.got[id]||{})=>[!!g.f,!!g.a,!!g.cl,g.b===7,!!g.n],starsOf=id=>medals(id).filter(Boolean).length,starsIn=m=>{let n=0;for(let i=0;i<8;i++)n+=starsOf(m*8+i);return n},stars=()=>{let n=0;for(let i=0;i<7;i++)n+=starsIn(i);return n},bellsGot=()=>{let n=0;for(const k in SV.got)for(let i=0;i<3;i++)n+=SV.got[k].b>>i&1;return n};
const mountOpen=m=>OPT.open||stars()>=MOUNTS[m].need,trailOpen=id=>OPT.open||mountOpen(id>>3)&&((id&7)<2||!!(SV.got[id-1]&&SV.got[id-1].f)||!!(SV.got[id-2]&&SV.got[id-2].f)),bikeOpen=b=>OPT.open||stars()>=b.need,nightOpen=id=>OPT.open||medals(id).slice(0,4).filter(Boolean).length>=3;
const clock=h=>{const s=h/100;return(s/60|0)+':'+(s%60<10?'0':'')+(s%60).toFixed(1)};
/* the best ride, for the shadow rider: five places a second, in decimetres, as steps from the one before */
const Ghost={put(id,l){LS.set('patika.g.'+id,l.join(','))},get(id){const s=LS.get('patika.g.'+id);if(!s)return null;const a=s.split(',').map(Number);if(a.length<8||a.some(v=>!isFinite(v)))return null;const o=[];let x=0,y=0,z=0;for(let i=0;i+3<a.length;i+=4){x+=a[i];y+=a[i+1];z+=a[i+2];o.push([x/10,y/10,z/10,a[i+3]/100])}return o},pack(p){const o=[];let a=[0,0,0];for(const q of p){const r=[Math.round(q[0]*10),Math.round(q[1]*10),Math.round(q[2]*10)];o.push(r[0]-a[0],r[1]-a[1],r[2]-a[2],Math.round(q[3]*100));a=r}return o}};
const Carry={out(){const g={};for(let i=0;i<TOTAL;i++){const s=LS.get('patika.g.'+i);if(s)g[i]=s}return'PATIKA1:'+btoa(unescape(encodeURIComponent(JSON.stringify({s:SV,g}))))},
  /** Only a whole and sound code is taken; what was there before is put aside first. */
  take(t){const m=/PATIKA1:([A-Za-z0-9+/=\s]+)/.exec(t||'');if(!m)return false;let o;try{o=JSON.parse(decodeURIComponent(escape(atob(m[1].replace(/\s/g,'')))))}catch(e){return false}if(!o||!o.s||o.s.v!==1||typeof o.s.got!=='object')return false;LS.set(KEY+'.before',JSON.stringify(SV));if(!LS.set(KEY,JSON.stringify(fill(o.s))))return false;for(const k in o.g||{})if(+k>=0&&+k<TOTAL&&/^[-\d,]+$/.test(o.g[k]))LS.set('patika.g.'+k,o.g[k]);return true}};
