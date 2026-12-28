/* Both pages are written in English with the Turkish beside it (data-tr). The browser's language decides; the switch in the header is remembered, and the games follow it too (shim.js). */
(function(){
var K='pulse-site:lang',s=null;try{s=localStorage.getItem(K)}catch(e){}
var tr=s?s==='tr':/^tr/i.test(navigator.language||''),h=document.documentElement;
function set(){h.lang=tr?'tr':'en';
 document.querySelectorAll('[data-tr]').forEach(function(e){if(e._en===undefined)e._en=e.innerHTML;e.innerHTML=tr?e.getAttribute('data-tr'):e._en});
 document.querySelectorAll('[data-tr-ph]').forEach(function(e){if(!e._ph)e._ph=e.placeholder;e.placeholder=tr?e.getAttribute('data-tr-ph'):e._ph});
 var t=h.getAttribute('data-title-tr');if(t){h._t=h._t||document.title;document.title=tr?t:h._t}
 document.querySelectorAll('[data-lang]').forEach(function(e){e.textContent=tr?'English':'Türkçe';e.setAttribute('lang',tr?'en':'tr')})}
set();document.querySelectorAll('[data-lang]').forEach(function(e){e.addEventListener('click',function(v){v.preventDefault();v.stopPropagation();tr=!tr;try{localStorage.setItem(K,tr?'tr':'en')}catch(e){}set()})});
})();
