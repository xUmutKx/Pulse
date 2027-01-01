/* Made to Measure: keeping. What cannot be read is put aside, never thrown away. */
'use strict';
const KEY='ismarlama.v1',LS={get(k){try{return localStorage.getItem(k)}catch(e){return null}},set(k,v){try{localStorage.setItem(k,v);return true}catch(e){return false}}};
const fresh=()=>({v:1,ways:{},leads:{},runs:0,opt:{diff:1,gfx:'auto',vol:.8,mus:.6,sound:1,sens:1,inv:0}}),fill=s=>{const f=fresh(),o=Object.assign(f,s);o.opt=Object.assign(fresh().opt,s.opt||{});return o};
let SV=fresh();{const s=LS.get(KEY);if(s)try{const o=JSON.parse(s);if(!o||o.v!==1||typeof o.ways!=='object')throw 0;SV=fill(o)}catch(e){LS.set(KEY+'.old',s)}}
const keep=()=>LS.set(KEY,JSON.stringify(SV)),OPT=SV.opt;
const Carry={out:()=>'TERZI1:'+btoa(unescape(encodeURIComponent(JSON.stringify(SV)))),take(x){const m=/TERZI1:([A-Za-z0-9+/=\s]+)/.exec(x||'');if(!m)return false;let o;try{o=JSON.parse(decodeURIComponent(escape(atob(m[1].replace(/\s/g,'')))))}catch(e){return false}if(!o||o.v!==1||typeof o.ways!=='object')return false;LS.set(KEY+'.before',JSON.stringify(SV));return LS.set(KEY,JSON.stringify(fill(o)))}};
