/* One language for all our games: Turkish or English, changed on any title page or with the flag that stands on the shelf of the Games Room, for every game at once.
   Laid first into every page. The games go on asking navigator.language as they always did; what was chosen is answered in its place.
   In the app each game is a site of its own, so Pulse keeps the choice (PulseSave.lang); from the shelf it also goes along in the address (?lang=tr). */
(()=>{const K='pulse.lang',ok=v=>v==='tr'||v==='en'?v:'',B=window.PulseSave,zone=(()=>{try{return Intl.DateTimeFormat().resolvedOptions().timeZone||''}catch(e){return''}})(),/* nothing chosen: in the app the phone's language; on the web Turkish for who is in Turkey (told by the clock, nobody is asked for an address), English elsewhere */own=(B?(navigator.language||'').toLowerCase().startsWith('tr'):/^(Europe|Asia)\/Istanbul$|^Turkey$/.test(zone))?'tr':'en';let v='';
  try{v=ok((/[?&]lang=(\w\w)/.exec(location.search)||[])[1]);if(!v&&B&&B.lang)v=ok(B.lang());if(!v)v=ok(localStorage.getItem(K))}catch(e){}
  const put=x=>{try{localStorage.setItem(K,x)}catch(e){}try{if(B&&B.setLang)B.setLang(x)}catch(e){}};
  if(v)put(v);{const a=(v||own)==='tr'?'tr-TR':'en-GB';try{Object.defineProperty(navigator,'language',{get:()=>a,configurable:true});Object.defineProperty(navigator,'languages',{get:()=>[a],configurable:true})}catch(e){}}
  const now=v||own,tr=now==='tr';
  const ICON='<svg width="21" height="21" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="m9.56 7.5.06.12 5.3 13a1 1 0 0 1-1.8.87l-.05-.1-1.38-3.4H5.41l-1.5 3.42a1 1 0 0 1-1.2.55l-.11-.04a1 1 0 0 1-.56-1.2l.04-.12 5.7-13a1 1 0 0 1 1.78-.1M19 2a1 1 0 0 1 1 .88V7h1a1 1 0 0 1 1 .88V8a1 1 0 0 1-.88 1H20v7a1 1 0 0 1-.88 1H19a1 1 0 0 1-1-.88V3a1 1 0 0 1 1-1M8.66 10.57 6.28 16h4.6zM11 2h5a1 1 0 0 1 1 .88v3.09a4 4 0 0 1-4 4 1 1 0 1 1 0-2 2 2 0 0 0 2-1.85V4h-4a1 1 0 0 1-.12-2zh5z"/></svg>';
  const L=window.Lang={now,keep(x){put(x);L.now=x;L.chosen=true;document.documentElement.lang=x},chosen:!!v,icon:ICON,code:tr?'TR':'EN',
    /** The other language, at once: the page is read again with it (what was played is saved as when one leaves it). */
    set(x){if(!ok(x)||x===now&&v)return;put(x);const u=new URL(location.href);u.searchParams.delete('lang');L.busy=1;if(u.href!==location.href){history.replaceState(null,'',u.href)}location.reload()},
    turn(){L.set(tr?'en':'tr')},
    html:()=>'<span class="lngs">'+ICON+'<b>'+(tr?'TR':'EN')+'</b></span>',
    name:tr?'English':'Türkçe',
    button(){const b=document.createElement('button');b.type='button';b.className='lng';b.setAttribute('aria-label',L.name);b.title=L.name;b.innerHTML=L.html();b.addEventListener('click',e=>{e.stopPropagation();L.turn()});for(const k of['pointerdown','touchstart','mousedown'])b.addEventListener(k,e=>e.stopPropagation());return b}};
  // on a title page that has no place for it of its own it stands in the corner
  const AT='#veil.op,#veil.title,#veil.low,#veil.hub,#veil.home,#title,#pg.title,#ttl,#hm,#page.clear .title,#page #title,#veil .card.pap h1,#main>h1';
  const seen=e=>{if(!e||e.hidden)return false;const s=getComputedStyle(e),r=e.getBoundingClientRect();return s.display!=='none'&&s.visibility!=='hidden'&&+s.opacity>.3&&r.width>8&&r.height>8};
  let e=null,why=null;L.when=f=>{why=f};
  const look=()=>{if(document.hidden)return;let on=false;try{on=why?!!why():[...document.querySelectorAll(AT)].some(seen)&&!document.querySelector('#lngd')}catch(x){}
    if(on&&!e){e=L.button();e.id='lngc';if(L.left)e.classList.add('l');document.body.append(e)}if(e)e.style.display=on?'':'none'};
  const go=()=>{document.head.insertAdjacentHTML('beforeend','<style>.lngs{display:inline-flex;align-items:center;gap:5px;font-size:13px;letter-spacing:.3px}.lngs svg{display:block;flex:none}#lngc{all:unset;position:fixed;z-index:70;top:calc(10px + env(safe-area-inset-top));right:calc(10px + env(safe-area-inset-right));display:grid;place-items:center;box-sizing:border-box;min-height:40px;padding:0 11px;border-radius:13px;background:#120d14b8;color:#fff;font:700 13px/1 "Segoe UI",Roboto,system-ui,sans-serif;box-shadow:inset 0 0 0 1.500px #ffffff30;cursor:pointer;-webkit-tap-highlight-color:transparent}#lngc.l{right:auto;left:calc(10px + env(safe-area-inset-left))}</style>');document.documentElement.lang=now;look();setInterval(look,350)};
  if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',go);else go()})();
