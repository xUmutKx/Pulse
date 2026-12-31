/* A game as an app of its own: kept on the phone, on the home screen, with the whole screen and without the internet. Comes after shim.js on every game's page. */
(function(){
var s=document.currentScript,at=s.getAttribute('data-at'),name=JSON.parse(s.getAttribute('data-name')),mb=s.getAttribute('data-mb'),icon=s.getAttribute('data-icon'),id=s.getAttribute('data-id'),dir=new URL(at,document.baseURI).href;
if(window.top!==window||!('serviceWorker' in navigator))return;
var tr=navigator.language==='tr-TR',T=function(a,b){return tr?b:a},alone=matchMedia('(display-mode:fullscreen),(display-mode:standalone)').matches&&!document.fullscreenElement||navigator.standalone===true||/[?&]app\b/.test(location.search),ask=null,W=null;
var man=document.createElement('link');man.rel='manifest';man.href=dir+(tr?'app-tr':'app')+'.webmanifest';document.head.appendChild(man);
[['apple-touch-icon',icon]].forEach(function(l){var e=document.createElement('link');e.rel=l[0];e.href=l[1];document.head.appendChild(e)});
[['apple-mobile-web-app-capable','yes'],['mobile-web-app-capable','yes'],['apple-mobile-web-app-title',name[tr?1:0]],['apple-mobile-web-app-status-bar-style','black-translucent']].forEach(function(m){var e=document.createElement('meta');e.name=m[0];e.content=m[1];document.head.appendChild(e)});
var reg=function(){return navigator.serviceWorker.register(dir+'sw.js',{scope:dir})};
window.PulseApp={alone:alone,have:false,open:open};
navigator.serviceWorker.getRegistration(dir).then(function(r){if(r&&r.scope===dir&&r.active){PulseApp.have=true;r.update().catch(function(){});mark()}else if(alone)reg().catch(function(){})});
/* a kept game that was changed on the site: the new files are fetched as it opens, and once they are in, the page is read again from them (else the old one stays until the next visit) */
if(navigator.serviceWorker.controller){var again=0;navigator.serviceWorker.addEventListener('controllerchange',function(){if(again++)return;try{sessionStorage.setItem('pulse-app-new',id)}catch(e){}location.reload()})}
addEventListener('beforeinstallprompt',function(e){e.preventDefault();ask=e;mark()});addEventListener('appinstalled',function(){ask=null;reg().catch(function(){});if(W)state('home')});
navigator.serviceWorker.addEventListener('message',function(e){var d=e.data;if(d&&d.app===id&&W&&W.bar){W.bar.style.width=d.done/d.of*100+'%';if(d.done>=d.of)setTimeout(function(){PulseApp.have=true;state(W.st==='home'?'home':'kept')},400)}});
function mark(){if(PulseApp.draw)PulseApp.draw()}
var A='all:initial;display:block;font:15px/1.45 system-ui,sans-serif;color:#eef1f8;';
function el(t,css,txt){var e=document.createElement(t);e.setAttribute('style',A+css);if(txt)e.textContent=txt;return e}
function btn(txt,on,f){var b=el('button','text-align:center;cursor:pointer;height:48px;border-radius:14px;font-weight:650;margin-top:10px;width:100%;box-sizing:border-box;'+(on?'background:#f4f6fb;color:#10131c':'background:rgba(255,255,255,.1)'),txt);b.type='button';b.onclick=f;return b}
function shut(){if(W){W.remove();W=null}}
function open(){shut();W=el('div','position:fixed;inset:0;z-index:2147483600;background:rgba(4,6,12,.66);display:flex;align-items:center;justify-content:center;padding:18px');W.addEventListener('click',function(e){e.stopPropagation();if(e.target===W)shut()});
 ['pointerdown','mousedown','touchstart','touchmove','pointerup','mouseup','touchend','keydown','wheel'].forEach(function(n){W.addEventListener(n,function(e){e.stopPropagation()})});
 var c=W.card=el('div','box-sizing:border-box;width:min(340px,100%);max-height:100%;overflow:auto;border-radius:26px;background:#171a24;padding:22px;box-shadow:0 24px 70px #000a,0 0 0 1px rgba(255,255,255,.09);text-align:center');W.appendChild(c);document.body.appendChild(W);state(PulseApp.have?'kept':'new')}
function state(st){var c=W.card;W.st=st;while(c.firstChild)c.removeChild(c.firstChild);var i=el('img','width:104px;height:104px;border-radius:26px;margin:0 auto 14px;box-shadow:0 8px 24px #0008');i.src=icon;i.alt='';c.appendChild(i);c.appendChild(el('div','font-size:21px;font-weight:750;text-align:center',name[tr?1:0]));
 c.appendChild(el('div','text-align:center;color:#a9b1c4;margin:4px 0 12px',{'new':mb+' MB · '+T('works without the internet','internetsiz açılır'),load:mb+' MB',kept:T('On this device, opens without the internet','Bu cihazda, internetsiz açılır'),home:T('On your home screen','Ana ekranında'),off:T('It could not be fetched. Is the internet on?','İndirilemedi. İnternet açık mı?')}[st]));
 var get=function(){var p=ask;ask=null;W.home=!!p;state('load');reg().then(function(r){var w=r.installing||r.waiting;if(!w&&r.active){PulseApp.have=true;state('kept');return}if(w)w.addEventListener('statechange',function(){if(w.state==='redundant'&&!PulseApp.have&&W)state('off');if(w.state==='activated'){PulseApp.have=true;if(W&&W.st==='load')state('kept')}})}).catch(function(){if(W)state('off')});if(p)p.prompt().catch(function(){})};
 if(st==='load'){var r=el('div','height:8px;border-radius:4px;background:rgba(255,255,255,.12);overflow:hidden;margin:16px 0 6px');W.bar=el('div','height:100%;width:3%;background:#7fd0a0;transition:width .25s');r.appendChild(W.bar);c.appendChild(r)}
 if(st==='new'||st==='off')c.appendChild(btn(T('Install','İndir'),1,get));
 if(st==='kept'){if(ask)c.appendChild(btn(T('Add to home screen','Ana ekrana ekle'),1,function(){var p=ask;ask=null;p.prompt().catch(function(){})}));
  else if(!alone)c.appendChild(el('div','text-align:center;color:#cfd5e4;font-size:14px',/iP(hone|ad|od)/.test(navigator.userAgent)?T('Share › Add to Home Screen','Paylaş › Ana Ekrana Ekle'):T('Browser menu › Add to home screen','Tarayıcı menüsü › Ana ekrana ekle')));
  c.appendChild(btn(T('Remove from this device','Bu cihazdan kaldır'),0,function(){navigator.serviceWorker.getRegistration(dir).then(function(r){return r&&r.unregister()}).then(function(){return caches.delete('pulse-app:'+id)}).then(function(){PulseApp.have=false;mark();shut()})}))}
 if(st!=='load')c.appendChild(btn(T('Close','Kapat'),0,shut));mark()}
if(/[?&]get\b/.test(location.search)){history.replaceState(null,'',location.pathname);document.readyState==='loading'?document.addEventListener('DOMContentLoaded',open):open()}
/* in an app of its own there is no shelf to go back to */
if(alone){var css=document.createElement('style');css.textContent='#shl,#shelfb{display:none!important}';document.head.appendChild(css)}
})();
