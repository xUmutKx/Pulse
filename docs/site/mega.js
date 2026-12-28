/* The page of the built-in games opened on one of them: ?g=voxel. The page's own list stays hidden, and leaving the game goes back to the shelf. */
/* VoxelCraft asks this for its words, as it does in the app */
if(!window.tr)window.tr=function(e,t){return /^tr/i.test(navigator.language||'')?t:e};
(function(){
var g=new URLSearchParams(location.search).get('g');if(!g)return;
var st=document.createElement('style');st.textContent='#hubScreen{visibility:hidden!important}';document.head.appendChild(st);
var on=false,BIG=/*BIG*/[];
function away(){if(parent!==window){try{parent.postMessage({pulse:'close'},location.origin)}catch(e){}}else location.href='../games/'}
/* a 3D game that could not start says so, and does not simply jump back */
var t0=Date.now();function gl(){try{var c=document.createElement('canvas');return !!(c.getContext('webgl2')||c.getContext('webgl'))}catch(e){return false}}
function no(){var d=document.createElement('div');d.style.cssText='position:fixed;inset:0;z-index:99999;background:#0a1430;color:#fff;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:24px;padding:24px;text-align:center;font:600 22px/1.4 system-ui,sans-serif';d.innerHTML='<p style="max-width:22em;margin:0"></p><button style="min-height:56px;padding:0 28px;border:0;border-radius:14px;background:#2e7bff;color:#fff;font:700 19px system-ui,sans-serif"></button>';d.firstChild.textContent=tr('This game is in 3D, and this browser has 3D graphics (WebGL) switched off.','Bu oyun 3 boyutlu, bu tarayıcıda ise 3B çizim (WebGL) kapalı.');d.lastChild.textContent=tr('Back to the games','Oyunlara dön');d.lastChild.onclick=away;document.body.appendChild(d)}
var b=window.AndroidBridge||{};b.hubShown=function(){if(on)setTimeout(Date.now()-t0<9e3&&!gl()?no:away,0)};if(!b.vibrate)b.vibrate=function(n){try{navigator.vibrate(n)}catch(e){}};window.AndroidBridge=b;
var n=0,t=setInterval(function(){try{
 if(typeof MINIS==='undefined'||typeof launchAAA!=='function'){if(++n>200)clearInterval(t);return}
 clearInterval(t);
 if(BIG.indexOf(g)>=0)launchAAA(g);else{var m=MINIS.find(function(x){return x.id===g})||(window.MINI_OLD&&MINI_OLD[g]);if(!m){away();return}hubOpen(m)}
 on=true}catch(e){clearInterval(t);console.error(e)}},60);
})();
