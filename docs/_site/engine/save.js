
/* ===== Unified save system: one localStorage key for the whole app ===== */
window.MegaSave=(function(){
 const KEY='megaGameSave';
 let data=null;
 function migrateLegacy(){
  let touched=false;
  try{const h=JSON.parse(localStorage.getItem('megaArenaHub')||'null');if(h){data.hub=h;touched=true;}}catch(e){}
  try{const w=JSON.parse(localStorage.getItem('rf3_save_v1')||'null');if(w){data.warband=w;touched=true;}}catch(e){}
  try{const c=JSON.parse(localStorage.getItem('rf3_cosmetics')||'null');if(c){data.warbandCosmetics=c;touched=true;}}catch(e){}
  try{const n=JSON.parse(localStorage.getItem('nebula-voyager-save-v4')||'null');if(n){data.nebula=n;touched=true;}}catch(e){}
  if(touched)data.meta.introShown=true; // returning player already had progress — never show the first-launch intro
  return touched;
 }
 function load(){
  if(data)return data;
  try{const raw=localStorage.getItem(KEY);data=raw?JSON.parse(raw):null;}catch(e){data=null;}
  if(!data){
   data={v:1,meta:{introShown:false},hub:null,warband:null,warbandCosmetics:null,nebula:null};
   if(migrateLegacy())persist();
  }
  if(!data.meta)data.meta={introShown:false};
  return data;
 }
 function persist(){try{localStorage.setItem(KEY,JSON.stringify(data));}catch(e){}}
 function get(ns){load();return data[ns];}
 function set(ns,val){load();data[ns]=val;persist();}
 function meta(){load();return data.meta;}
 function setMeta(patch){load();Object.assign(data.meta,patch);persist();}
 return {get,set,meta,setMeta};
})();
