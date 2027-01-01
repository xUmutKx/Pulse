'use strict';
/* Thin Air: what is kept. One record under 'incehava'; nothing there is ever thrown away: a record this version cannot read, or one a new game replaces, is first set aside under a new name. */
const KEY='incehava',VER=1;
const SETDEF={mus:70,snd:80,shake:1,buzz:1,lite:0,timer:0,lang:-1,grab:'',stick:'float',swipe:1,tapJump:1,hideGrab:0,padSize:100,padAlpha:62,pads:null,zoom:0,scarf:0,coat:0,aSpeed:100,aStam:0,aGod:0,aDash:0,aOpen:0,way:1};
const freshSave=()=>({v:VER,ch:[],told:{},time:0,deaths:0,cur:null,end:0,eb:0,eo:0,en:0,days:{},photos:[],set:{...SETDEF}});
let RAW=null;try{RAW=localStorage.getItem(KEY)}catch(e){}
const parseSave=s=>{try{const v=JSON.parse(s);return v&&v.v===VER&&Array.isArray(v.ch)&&v.set&&typeof v.told==='object'?{...freshSave(),...v,set:{...SETDEF,...v.set}}:null}catch(e){return null}};
let SAVE=RAW===null?null:parseSave(RAW),BADSAVE=RAW!==null&&!SAVE,LOCKED=false,MINE=RAW;
function setAside(s){try{for(let i=1;i<200;i++){const k=KEY+'.yedek'+i,h=localStorage.getItem(k);if(h===s)return true;if(h===null){localStorage.setItem(k,s);return true}}}catch(e){}return false}
if(BADSAVE)LOCKED=!setAside(RAW);
const NEWS=!SAVE;if(!SAVE)SAVE=freshSave();
let SET=SAVE.set,SAVEW=0;
function save(){if(LOCKED)return false;try{const h=localStorage.getItem(KEY);if(h!==MINE&&h!==null){if(!setAside(h)){LOCKED=true;return false}}const s=JSON.stringify(SAVE);localStorage.setItem(KEY,s);MINE=s;SAVEW=0;return true}catch(e){if(!SAVEW&&typeof toast==='function')toast(t('Could not save','Kaydedilemedi'));SAVEW=1;return false}}
const saveSet=()=>save();
const chS=c=>{const d=SAVE.ch[c]||(SAVE.ch[c]={});if(!d.n)Object.assign(d,{n:{},hn:{},found:{},seen:-1,rb:{},rbb:{}});return d};
for(let i=0;i<8;i++)chS(i);
/* the record as text, for another phone: letters only */
function exportText(){const s=unescape(encodeURIComponent(JSON.stringify(SAVE)));let h=0;for(let i=0;i<s.length;i++)h=Math.imul(h^s.charCodeAt(i),16777619)>>>0;return'INCE1.'+h.toString(36)+'.'+btoa(s)}
function importText(x){try{const p=x.trim().split('.');if(p[0]!=='INCE1')return null;const s=atob(p[2]);let h=0;for(let i=0;i<s.length;i++)h=Math.imul(h^s.charCodeAt(i),16777619)>>>0;if(h.toString(36)!==p[1])return null;return parseSave(decodeURIComponent(escape(s)))}catch(e){return null}}
