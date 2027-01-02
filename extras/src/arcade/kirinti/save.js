/* Crumbs: keeping. Nothing is ever thrown away: what cannot be read, and what is begun anew, is put aside first. */
'use strict';
const KEY='kirinti.v1',LS={get(k){try{return localStorage.getItem(k)}catch(e){return null}},set(k,v){try{localStorage.setItem(k,v);return true}catch(e){return false}}};
const nought=()=>{const o={};for(const k in ITEMS)o[k]=0;return o};
const fresh=()=>({v:1,inv:nought(),got:nought(),made:nought(),built:{kiln:0,bench:0,mint:0,well:0,lamp:0},skill:{},star:0,level:1,xp:0,power:60,pick:1,eaten:0,aim:0,land:[0],obj:[],works:[],x:0,y:0,time:0,broke:0,done:0,sound:1,music:1});
const fill=s=>{const f=fresh(),o=Object.assign({},f,s);for(const k of['inv','got','made','built']){o[k]=Object.assign({},f[k]);for(const q in f[k])if(s[k]&&isFinite(+s[k][q]))o[k][q]=+s[k][q]}for(const k of['obj','works','land'])if(!Array.isArray(o[k]))o[k]=f[k];o.land=[...new Set([0,...o.land.filter(i=>LANDS[i])])];o.obj=o.obj.filter(q=>q&&THINGS[q.k]&&isFinite(q.x)&&isFinite(q.y));o.works=o.works.filter(q=>q&&WORKS[q.k]&&isFinite(q.x)&&isFinite(q.y)).map(q=>({...q,q:Array.isArray(q.q)?q.q.filter(j=>j&&WORKS[q.k].make[j.r]&&j.n>0):[],p:+q.p||0}));const k={};for(const q in o.skill||{})if(SKILLS[q])k[q]=1;o.skill=k;o.pick=Math.max(1,Math.min(4,o.pick|0));return o};
const sound=s=>s&&s.v===1&&s.inv&&Array.isArray(s.land);
let S=null;const Keep={any:()=>{try{return sound(JSON.parse(LS.get(KEY)))}catch(e){return false}},
  read(){const s=LS.get(KEY);if(!s)return null;try{const o=JSON.parse(s);if(!sound(o))throw 0;return fill(o)}catch(e){LS.set(KEY+'.old',s);return null}},
  write(){return S&&LS.set(KEY,JSON.stringify(S))},aside(){const s=LS.get(KEY);if(s)LS.set(KEY+'.before',s)},
  out(){return'KIRINTI1:'+btoa(unescape(encodeURIComponent(JSON.stringify(S||Keep.read()||fresh()))))},
  take(c){const m=/KIRINTI1:([A-Za-z0-9+/=\s]+)/.exec(c||'');if(!m)return null;try{const o=JSON.parse(decodeURIComponent(escape(atob(m[1].replace(/\s/g,'')))));if(!sound(o))return null;Keep.aside();return fill(o)}catch(e){return null}}};
