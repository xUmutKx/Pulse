'use strict';
/* What is kept: the best of every difficulty, settings, and whether the lesson was done. Older or foreign saves are read field by field and never thrown away. */
const KEY='tuzbiber',Save={d:{v:1,best:{},stars:{},rounds:0,dishes:0,lesson:0,mode:'normal',snd:1,mus:1,left:0,players:1,mate:0,nick:'',place:'ferry',chef:0,view:0,keys:1},
  read(o){const d=this.d;if(!o||typeof o!=='object')return false;for(const k in d){const v=o[k];if(v===undefined)continue;if(typeof v!==typeof d[k])continue;if(k==='best'||k==='stars'){for(const m in MODES)if(Number.isFinite(v[m]))d[k][m]=Math.max(d[k][m]||0,v[m])}else if(k==='place'){if(PLACES[v])d.place=v}else if(k==='mode'){if(MODES[v])d.mode=v}else if(k==='chef')d.chef=Math.max(0,Math.min(CHEFS.length-1,v|0));else if(k==='players')d.players=Math.max(1,Math.min(4,v|0||1));else if(typeof v!=='number'||Number.isFinite(v))d[k]=v}return true},
  load(){let raw=null;try{raw=localStorage.getItem(KEY);if(raw)this.read(JSON.parse(raw))}catch(e){try{if(raw)localStorage.setItem(KEY+'.old',raw)}catch(_){}}},
  put(){try{localStorage.setItem(KEY,JSON.stringify(this.d))}catch(e){}},
  out(){return'TB1:'+btoa(JSON.stringify(this.d))},
  in(t){try{const m=/^\s*TB1:([A-Za-z0-9+/=\s]+)$/.exec(t);if(!m||!this.read(JSON.parse(atob(m[1].replace(/\s/g,'')))))return false;this.put();return true}catch(e){return false}}};
Save.load();
