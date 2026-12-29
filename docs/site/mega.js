/* A built-in game on a page of its own (window.GAME): it starts by itself, and leaving it goes to the games' page. The list these games once lay in is not on the site. */
(function(){
var g=window.GAME,ROOT=new URL('../../',document.baseURI).href,U=/*URLS*/{},BIG=/*BIG*/[],on=false,t0=Date.now(),L=document.getElementById('pload');
function away(){if(parent!==window){try{parent.postMessage({pulse:'close'},location.origin);return}catch(e){}}if(window.PulseApp&&PulseApp.alone)location.reload();else location.href=ROOT+'games/'}
function gl(){try{var c=document.createElement('canvas');return !!(c.getContext('webgl2')||c.getContext('webgl'))}catch(e){return false}}
/* a game that cannot start says why, and does not simply jump back */
function stop(a,b){on=false;if(!L.parentNode)document.body.appendChild(L);L.className='no';L.innerHTML='<p></p><button></button>';L.firstChild.textContent=tr(a,b);L.lastChild.textContent=tr('Back to the games','Oyunlara dön');L.lastChild.onclick=away}
function no3d(){clearInterval(k);stop('This game is in 3D, and this browser has 3D graphics (WebGL) switched off.','Bu oyun 3 boyutlu, bu tarayıcıda ise 3B çizim (WebGL) kapalı.')}
var k,b=window.AndroidBridge||{};b.hubShown=function(){if(on)setTimeout(away,0);else if(!gl())setTimeout(no3d,0)};if(!b.vibrate)b.vibrate=function(n){try{navigator.vibrate(n)}catch(e){}};b.needPack=function(){stop('The game did not load. Is the connection there?','Oyun yüklenemedi. İnternet bağlantın var mı?')};window.AndroidBridge=b;
miniHubBtn.textContent=miniPauseHubBtn.textContent=tr('All games','Bütün oyunlar');bladeExit.textContent=nebulaExit.textContent=tr('Exit','Çık');
window.miniNext=miniNextBtn.onclick=function(){var k=Object.keys(U),n=k[(k.indexOf(g)+1)%k.length];location.href=ROOT+U[n]};
function ready(){return g!=='voxel'||(typeof Voxel!=='undefined'&&Voxel&&(Voxel.ready||Voxel.menu))}
try{if(BIG.indexOf(g)>=0||AAA.some(function(a){return a.id===g}))launchAAA(g);else{var m=MINIS.find(function(x){return x.id===g})||(window.MINI_OLD&&MINI_OLD[g]);if(!m)throw new Error('no game '+g);hubOpen(m)}
k=setInterval(function(){var open=ACT.key||ACT.mod||ACT.mini||['bladeRoot','nebulaRoot','warbandRoot'].some(function(i){var e=document.getElementById(i);return e&&!e.classList.contains('hidden')});
if(open&&ready()){clearInterval(k);on=true;L.remove()}else if(!open&&Date.now()-t0>1500&&(g!=='voxel'||Date.now()-t0>30000)){clearInterval(k);gl()?stop('The game could not start.','Oyun başlayamadı.'):no3d()}},80)}catch(e){console.error(e);stop('The game could not start.','Oyun başlayamadı.')}
})();
