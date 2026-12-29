'use strict';
/* The Last Hearth: what is remembered between two nights, the words of the goals, and the two languages. */
const KEY='pulse.ocak',LANG_TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>LANG_TR?r:e,nm=d=>d?LANG_TR?d.tr:d.en:'';
const store={get(k){try{return localStorage.getItem(k)}catch(e){return null}},set(k,v){try{localStorage.setItem(k,v);return true}catch(e){return false}}};
const OPT={sound:1,music:1,shake:1,lite:0,nums:1,side:0};try{Object.assign(OPT,JSON.parse(store.get(KEY+'.opt')||'{}'))}catch(e){}
const saveOpt=()=>store.set(KEY+'.opt',JSON.stringify(OPT));
const set1=l=>Object.fromEntries(l.map(i=>[i,1]));
const fresh=()=>({v:1,gold:0,gtot:0,upg:{},upgoff:{},own:{h:set1(FREE.h),w:set1(FREE.w),c:set1(FREE.c),u:set1(FREE.u),m:set1(FREE.m),x:{},o:{}},done:{},foe:{},best:{},beste:{},wins:{},wh:{},secret:{},evo:{},wl:{},max:{lvl:0,gold:0,curse:0},n:{kill:0,chest:0,light:0,bread:0,die:0,ender:0,runs:0,time:0,daily:0},day:{},sel:{h:'elif',m:'bozkir',len:20,hyper:0,endless:0,curse:0,cups:1},run:null,fresh:{}});
const merge=(a,b)=>{for(const k in b){if(a[k]&&typeof a[k]==='object'&&b[k]&&typeof b[k]==='object'&&!Array.isArray(b[k]))merge(a[k],b[k]);else a[k]=b[k]}return a};
const readable=r=>{try{const s=JSON.parse(r);return s&&s.v===1&&s.own&&typeof s.gold==='number'?s:null}catch(e){return null}};
/* a save that cannot be read is set aside and kept, never written over */
let SV=(()=>{const r=store.get(KEY);if(!r)return fresh();const s=readable(r);if(!s){store.set(KEY+'.old'+(store.get(KEY+'.old')?'.'+Date.now():''),r);return fresh()}return merge(fresh(),s)})();
const save=()=>store.set(KEY,JSON.stringify(SV));
const has=(k,id)=>!!(SV.own[k]&&SV.own[k][id]);
/** The save as one line of letters, and back. */
const packSave=()=>'OCAK1:'+btoa(unescape(encodeURIComponent(JSON.stringify(SV))));
const openSave=s=>{try{s=s.trim().replace(/\s+/g,'');if(!s.startsWith('OCAK1:'))return null;return readable(decodeURIComponent(escape(atob(s.slice(6)))))}catch(e){return null}};
const takeSave=s=>{store.set(KEY+'.before',JSON.stringify(SV));SV=merge(fresh(),s);save()};
const mmss=s=>Math.floor(s/60)+':'+String(Math.floor(s%60)).padStart(2,'0');
const big=n=>{n=Math.round(n);return n>=1e6?(n/1e6).toFixed(n>=1e7?0:1)+'M':n>=1e4?(n/1e3).toFixed(n>=1e5?0:1)+'k':String(n)};
/* ---- goals ---- */
const gkey=g=>g.join('|');const sum=o=>Object.values(o).reduce((a,b)=>a+b,0),cnt=o=>Object.values(o).filter(Boolean).length;
/** How far a goal is: [now, asked]. */
function goalAt(g){const[,,k,a,b]=g,n=SV.n;switch(k){case'surv':return[a?SV.best[a]||0:Math.max(0,...Object.values(SV.best)),b];case'win':return[SV.wins[a]?1:0,1];case'kill':return[n.kill,a];case'foe':return[SV.foe[a]||0,b];case'boss':return[SV.foe[a]?1:0,1];case'lvl':return[SV.max.lvl,a];case'evo':return[a?SV.evo[a]?1:0:cnt(SV.evo)?1:0,1];case'evos':return[cnt(SV.evo),a];case'wl':return[SV.wl[a]?1:0,1];case'gold':return[SV.max.gold,a];case'gtot':return[SV.gtot,a];case'chest':return[n.chest,a];case'light':return[n.light,a];case'bread':return[n.bread,a];case'secret':return[SV.secret[a]?1:0,1];case'wins':return[cnt(SV.wins),a];case'curse':return[SV.max.curse,a];case'end':return[Math.max(0,...Object.values(SV.beste)),a];case'daily':return[n.daily,a];case'dis':return[cnt(SV.foe),a];case'die':return[n.die,a];case'ender':return[n.ender,1];case'heroes':return[cnt(SV.wh),a]}return[0,1]}
function goalText(g){const[,,k,a,b]=g,m=()=>nm(MAP[a]),f=()=>nm(MON[a]),w=()=>nm(WPN[a]);switch(k){
  case'surv':return a?t(`Last ${b} minutes in ${m()}`,`${m()}: ${b} dakika dayan`):t(`Last ${b} minutes`,`${b} dakika dayan`);case'win':return t(`See the dawn in ${m()}`,`${m()}: sabahı gör`);case'kill':return t(`Defeat ${a} creatures`,`${a} yaratık alt et`);case'foe':return t(`Defeat ${b} of: ${f()}`,`${b} ${f()} alt et`);case'boss':return t(`Defeat ${f()}`,`${f()} karşısında kazan`);
  case'lvl':return t(`Reach level ${a}`,`${a}. seviyeye ulaş`);case'evo':return a?t(`Ripen ${w()}`,`${w()} olgunlaştır`):t('Ripen any weapon','Bir silahı olgunlaştır');case'evos':return t(`Ripen ${a} different weapons`,`${a} ayrı silahı olgunlaştır`);case'wl':return t(`Bring ${w()} to level 8`,`${w()}: 8. seviyeye çıkar`);case'gold':return t(`Find ${a} gold in one night`,`Bir gecede ${a} altın bul`);case'gtot':return t(`Find ${a} gold in all`,`Toplam ${a} altın bul`);
  case'chest':return t(`Open ${a} chests`,`${a} sandık aç`);case'light':return t(`Break ${a} lights`,`${a} ışık kır`);case'bread':return t(`Eat ${a} times`,`${a} kez karnını doyur`);case'secret':return t(`Find the secret of ${m()}`,`${m()}: sırrı bul`);case'wins':return t(`See the dawn in ${a} places`,`${a} yerde sabahı gör`);case'curse':return t(`See a dawn under curse ${a}`,`${a}. lanette sabahı gör`);case'end':return t(`Last ${a} minutes without a dawn`,`Sabahsız gecede ${a} dakika dayan`);
  case'daily':return t(`Play the night of the day ${a} times`,`Günün gecesini ${a} kez oyna`);case'dis':return t(`Meet ${a} kinds of creatures`,`${a} çeşit yaratıkla karşılaş`);case'die':return t(`Let the ember go out ${a} times`,`Köz ${a} kez sönsün`);case'ender':return t('Turn the Last Guest away','Son Misafir’i geri çevir');case'heroes':return t(`See the dawn with ${a} people`,`${a} kişiyle sabahı gör`)}return''}
const XN={hyper:['Hurry','Telaş','s:c_carik'],curse:['Curse','Lanet','s:c_karatas'],daily:['Night of the day','Günün gecesi','s:i_moon']};
/** What a goal gives: [name, picture]. */
function prize(g){const[k,p]=g;return k==='h'?[nm(HERO[p]),'h:'+p]:k==='w'?[nm(WPN[p]),'s:w_'+p]:k==='c'?[nm(CHM[p]),'s:c_'+p]:k==='u'?[nm(CUP[p]),'s:u_'+p]:k==='m'?[nm(MAP[p]),'s:l_'+MAP[p].light]:k==='o'?[t('The cups','Fincanlar'),'s:u_yol']:k==='x'?[t(XN[p][0],XN[p][1]),XN[p][2]]:[p+' '+t('gold','altın'),'s:bag']}
/** Gives what has been earned; answers the goals that were just reached. */
function checkGoals(){const out=[];for(const g of GOAL){const k=gkey(g);if(SV.done[k])continue;const[a,b]=goalAt(g);if(a<b)continue;SV.done[k]=1;out.push(g);if(g[0]==='g'){SV.gold+=g[1];SV.gtot+=g[1]}else{SV.own[g[0]]=SV.own[g[0]]||{};SV.own[g[0]][g[1]]=1;SV.fresh[g[0]+g[1]]=1}}return out}
const howTo=(k,id)=>{const g=GOAL.find(g=>g[0]===k&&g[1]===id);return g?goalText(g):''};
/** Writes down what a night has brought since the last time: may be called as often as one likes. */
function tally(G,L){const by=G.by,o=G.o;for(const k in by)if(k!=='all'){const d=by[k]-(L.by[k]||0);if(d>0){SV.foe[k]=(SV.foe[k]||0)+d;SV.n.kill+=d;L.by[k]=by[k]}}
  const d=(k,v,f)=>{const q=v-(L[k]||0);if(q>0){f(q);L[k]=v}};d('gold',Math.floor(G.gold),q=>{SV.gold+=q;SV.gtot+=q});d('chest',G.chests,q=>SV.n.chest+=q);d('light',G.brk,q=>SV.n.light+=q);d('bread',G.bread,q=>SV.n.bread+=q);d('t',G.t,q=>SV.n.time+=q);
  SV.max.lvl=Math.max(SV.max.lvl,G.lvl);SV.max.gold=Math.max(SV.max.gold,Math.floor(G.gold));const m=Math.floor(G.wm*100)/100;if(o.endless)SV.beste[o.map]=Math.max(SV.beste[o.map]||0,G.t/60);SV.best[o.map]=Math.max(SV.best[o.map]||0,Math.min(20,m));for(const e of G.evos)SV.evo[e]=1;for(const w of G.w)if(w.lv>=8)SV.wl[w.id]=1;if(G.secret)SV.secret[o.map]=1;
  if(G.win&&!L.win){L.win=1;SV.wins[o.map]=(SV.wins[o.map]||0)+1;SV.wh[o.hero]=1;SV.max.curse=Math.max(SV.max.curse,o.curse||0)}if(G.ender===2&&!L.en){L.en=1;SV.n.ender++}
  if(G.over&&!L.end){L.end=1;SV.n.runs++;if(!G.win)SV.n.die++;if(o.daily){const q=SV.day[o.daily]||0;if(!q)SV.n.daily++;SV.day[o.daily]=Math.max(q,Math.round(G.t*10+G.kills))}}}
const dayKey=()=>{const d=new Date();return d.getFullYear()*10000+(d.getMonth()+1)*100+d.getDate()};
/** The night of the day: the same for everybody, whatever they own. */
const daily=()=>{const k=dayKey(),u={};for(const q of UPG)if(q[0]!=='cu')u[q[0]]=Math.round(q[5]*.6);return{hero:HEROL[hsh(k%9973,7,1)*30|0],map:MAPL[hsh(k%9973,9,2)*MAPL.length|0],seed:k,len:10,upg:u,upgoff:{},have:{w:new Set(WPNL),c:new Set(CHML)},cups:true,cupl:CUPL.slice(),curse:0,daily:k}};
const runOpts=()=>{const s=SV.sel,only=k=>Object.keys(SV.own[k]).filter(i=>SV.own[k][i]);return{hero:s.h,map:s.m,len:s.endless?20:s.len,upg:{...SV.upg},upgoff:{...SV.upgoff},have:{w:new Set(only('w')),c:new Set(only('c'))},cups:!!(has('o','cups')&&s.cups),cupl:only('u'),curse:has('x','curse')?s.curse:0,hyper:!!(has('x','hyper')&&s.hyper),endless:!!(s.endless&&SV.wins[s.m]),seed:(Math.random()*1e9|0)+1,lite:!!OPT.lite}};
const refund=()=>{let n=0;for(const u of UPG)for(let i=0;i<(SV.upg[u[0]]||0);i++)n+=upCost(u,i);SV.gold+=n;SV.upg={};SV.upgoff={};return n};
