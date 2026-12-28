/* Cold Files: the save. One key, a version number, and nothing already written is ever thrown away:
   a save that cannot be read, or comes from another version, is first copied aside under its own name. */
(function(root){
'use strict';
const KEY='dosyalar',VER=3;
function load(store){const base=()=>({v:VER,snd:1,lang:'',cases:{},ui:null,read:0});let raw=null,note='';
  try{raw=store.getItem(KEY)}catch(e){return{data:base(),note:'blocked',safe:false}}
  if(raw==null)return{data:base(),note,safe:true};
  const aside=tag=>{try{let k=KEY+'.bak-'+tag,n=1;while(store.getItem(k)!=null&&store.getItem(k)!==raw)k=KEY+'.bak-'+tag+'-'+(++n);store.setItem(k,raw);return true}catch(e){return false}};
  let d;try{d=JSON.parse(raw);if(!d||typeof d!=='object'||Array.isArray(d)||(d.cases!=null&&typeof d.cases!=='object'))throw 0}catch(e){const ok=aside('unreadable');return{data:base(),note:'unreadable',safe:ok}}
  const v=d.v||1;let safe=true;
  if(v!==VER){safe=aside('v'+v);note=v>VER?'newer':'older'}
  const data={...base(),...d,v:VER,cases:{...(d.cases||{})}};
  return{data,note,safe}}
function writer(store,data,safe){return()=>{if(!safe)return false;try{store.setItem(KEY,JSON.stringify(data));return true}catch(e){return false}}}
const api={KEY,VER,load,writer};
if(typeof module!=='undefined')module.exports=api;root.ColdSave=api;
})(typeof window!=='undefined'?window:globalThis);
