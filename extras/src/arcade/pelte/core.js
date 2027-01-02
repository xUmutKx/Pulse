'use strict';
/* Jelly Pasture: sums, chance, noise and the save. */
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e,$=s=>document.querySelector(s),TAU=Math.PI*2,PI=Math.PI;
const clamp=(v,a,b)=>v<a?a:v>b?b:v,mix=(a,b,k)=>a+(b-a)*k,ease=(a,b,k,dt)=>a+(b-a)*(1-Math.exp(-k*dt)),hyp=Math.hypot,sm=(a,b,v)=>{const q=clamp((v-a)/(b-a),0,1);return q*q*(3-2*q)},turn=d=>Math.atan2(Math.sin(d),Math.cos(d)),any=(a,b)=>a+Math.random()*(b-a),pick=l=>l[Math.random()*l.length|0];
const rngOf=s=>()=>{s=(s+0x6D2B79F5)|0;let x=Math.imul(s^s>>>15,1|s);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296};
// smooth noise with a period of 64
const NG=(()=>{const r=rngOf(77);return Float32Array.from({length:4096},r)})();
function vn(x,y){const a=Math.floor(x),b=Math.floor(y);let u=x-a,w=y-b;u=u*u*(3-2*u);w=w*w*(3-2*w);const g=(i,j)=>NG[(i&63)+(j&63)*64];return mix(mix(g(a,b),g(a+1,b),u),mix(g(a,b+1),g(a+1,b+1),u),w)}
const fbm=(x,y)=>vn(x,y)*.53+vn(x*2.03+11,y*2.03+5)*.28+vn(x*4.1+3,y*4.1+17)*.14+vn(x*8.3,y*8.3)*.07;
const lin=c=>[(c>>16&255)/255,(c>>8&255)/255,(c&255)/255].map(v=>Math.pow(v,2.2));
// -------- the save
const KEY='pelte.save',OKEY='pelte.opt';let S=null;
const OPT=(()=>{const d={vol:.8,mus:.5,sens:1,q:0,left:0,inv:0,px:0};try{return{...d,...JSON.parse(localStorage.getItem(OKEY)||'{}')}}catch(e){return d}})();
const saveOpt=()=>{try{localStorage.setItem(OKEY,JSON.stringify(OPT))}catch(e){}};
const FRESH=()=>({v:1,coin:60,day:1,tod:.3,up:{sack:0,reach:0,boot:0},slots:[null,null,null,null],sel:0,plots:[{k:'pen'},null,null,null,null,null],cut:{},seen:{},cross:{},goal:0,n:{take:0,penned:0,fed:0,bead:0,sold:0,built:0,earn:0},objs:null,p:null,min:0,skins:[],wear:{},race:{best:0,runs:0}});
function load(){try{const o=JSON.parse(localStorage.getItem(KEY)||'null');if(o&&o.v)return{...FRESH(),...o,up:{...FRESH().up,...o.up},n:{...FRESH().n,...o.n}}}catch(e){}return null}
