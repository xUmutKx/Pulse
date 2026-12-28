/* The page of the built-in games opened on one of them: ?g=voxel. The page's own list stays hidden, and leaving the game goes back to the shelf. */
/* VoxelCraft asks this for its words, as it does in the app */
if(!window.tr)window.tr=function(e,t){return /^tr/i.test(navigator.language||'')?t:e};
(function(){
var g=new URLSearchParams(location.search).get('g');if(!g)return;
var st=document.createElement('style');st.textContent='#hubScreen{visibility:hidden!important}';document.head.appendChild(st);
var on=false,BIG=/*BIG*/[];
function away(){if(parent!==window){try{parent.postMessage({pulse:'close'},location.origin)}catch(e){}}else location.href='../games/'}
var b=window.AndroidBridge||{};b.hubShown=function(){if(on)setTimeout(away,0)};if(!b.vibrate)b.vibrate=function(n){try{navigator.vibrate(n)}catch(e){}};window.AndroidBridge=b;
var n=0,t=setInterval(function(){try{
 if(typeof MINIS==='undefined'||typeof launchAAA!=='function'){if(++n>200)clearInterval(t);return}
 clearInterval(t);
 if(BIG.indexOf(g)>=0)launchAAA(g);else{var m=MINIS.find(function(x){return x.id===g})||(window.MINI_OLD&&MINI_OLD[g]);if(!m){away();return}hubOpen(m)}
 on=true}catch(e){clearInterval(t);console.error(e)}},60);
})();
