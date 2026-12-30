/* The launcher's Linux desktops on the website (LinuxLauncherLook.kt and its kin): Kali on Xfce, Kali on Plasma, Ubuntu, Debian (GNOME) and Linux Mint,
   each with its panel, its menu and its window buttons (linux.css); a short line about every app, shown in the menus;
   and apps as modules: a file in _site/desk/mods/ that calls OS.mod({...}) adds an app, one file or many (mods/index.json lists them). */
(function(){
'use strict';
var o=OS,$=o.$,$$=o.$$,S=o.S,T=o.T,L=o.L,esc=o.esc,g=o.g,ic=o.ic,A=o.APP,D=document;
/* ---- the logos, drawn simply (the real ones are trademarks) */
var LOGO={
 kali:'<svg class="logo lxl" viewBox="0 0 24 24"><path fill="currentColor" d="M3 15c3-6 9-9 17-8-4 1-6 2-8 4 3 0 6 1 9 3-4-1-7-1-10 0 2 1 3 3 3 6-2-2-4-4-7-4-2 0-3 .5-4 1z"/></svg>',
 kde:'<svg class="logo lxl" viewBox="0 0 24 24"><path fill="currentColor" d="M5 4h2.6v7.2L14 4h3.4l-6.6 7.2L17.8 20h-3.4l-5.6-7.2-1.2 1.3V20H5z"/></svg>',
 ubuntu:'<svg class="logo lxl" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10" fill="#e95420"/><circle cx="12" cy="12" r="4.6" fill="none" stroke="#fff" stroke-width="1.8"/><circle cx="17.4" cy="12" r="1.9" fill="#fff"/><circle cx="9.3" cy="7.3" r="1.9" fill="#fff"/><circle cx="9.3" cy="16.7" r="1.9" fill="#fff"/></svg>',
 debian:'<svg class="logo lxl" viewBox="0 0 24 24"><path fill="none" stroke="#d70a53" stroke-width="2.2" stroke-linecap="round" d="M15 19c-5 1-9-2-9-7s3.5-8 7.5-8S20 7 19.5 10.5 16 15 13 14s-3-4-1-5 3 0 3 1"/></svg>',
 mint:'<svg class="logo lxl" viewBox="0 0 24 24"><path fill="#86be43" d="M3 4h4v10a3 3 0 0 0 3 3h7a3 3 0 0 0 3-3V9a3 3 0 0 0-3-3h-6v8h-2V4h8a5 5 0 0 1 5 5v5a5 5 0 0 1-5 5H10a5 5 0 0 1-5-5V6H3z"/></svg>'};
window.LXLOGO=function(l){return l==='ubuntu'||l==='debian'?'<em class="lxact">'+L('Activities','Etkinlikler')+'</em>':LOGO[l]||LOGO.kali};
/* ---- a line about each app (as Pulse's own pages say it) */
var INTRO={pc:['The drives and folders','Sürücüler ve klasörler'],bin:['What was deleted, until it is emptied','Silinenler, boşaltılana kadar'],files:['Folders, uploads, a folder of your computer or a cloud drive','Klasörler, yüklemeler, bilgisayarındaki klasör ya da bulut'],
 settings:['Looks, wallpaper, sound and language','Görünüm, duvar kâğıdı, ses ve dil'],control:['Every setting in groups, the classic way','Bütün ayarlar gruplar halinde, eski usul'],taskmgr:['What runs, how fast and how much','Ne çalışıyor, ne hızda, ne kadar'],terminal:['A shell with real commands','Gerçek komutlarla bir kabuk'],
 notepad:['Plain text, kept here','Düz metin, burada saklanır'],paint:['Draw, fill and save a picture','Çiz, boya, resmi kaydet'],calc:['Standard and scientific','Standart ve bilimsel'],games:['Every game of Pulse, in the browser','Pulse\'un bütün oyunları tarayıcıda'],maps:['Streets, transit lines and routes','Sokaklar, toplu taşıma hatları ve rotalar'],
 music:['Your songs with lyrics and skins','Şarkıların, sözleri ve kaplamalarıyla'],video:['Films with subtitles','Altyazılı filmler'],ytx:['Videos without ads, in the background too','Reklamsız videolar, arka planda da'],photos:['Pictures by date, with an editor','Tarihe göre resimler, düzenleyiciyle'],camera:['Photo, video and codes','Fotoğraf, video ve kodlar'],
 browser:['Tabs, a desktop mode and no ads','Sekmeler, masaüstü modu, reklamsız'],keyboard:['A keyboard of its own with themes','Temalı, kendine ait bir klavye'],messages:['Ask about Pulse','Pulse hakkında sor'],contacts:['People, calls and a recap','Kişiler, aramalar ve özet'],calendar:['Days, holidays and plans','Günler, bayramlar ve planlar'],
 clock:['Alarms, timers and world time','Alarmlar, zamanlayıcılar ve dünya saati'],weather:['The weather as a drawn scene','Çizilmiş bir manzarayla hava durumu'],notes:['Quick notes and lists','Hızlı notlar ve listeler'],office:['Documents, sheets and slides','Belgeler, tablolar ve sunular'],code:['An editor for code','Kod için bir düzenleyici'],
 books:['E-books with a reading look','Okuma görünümüyle e-kitaplar'],ai:['A model that runs on the phone','Telefonda çalışan bir model'],studio:['Make music and sound','Müzik ve ses yap'],photocraft:['Layers and effects for pictures','Resimler için katmanlar ve efektler'],filmcraft:['Cut and join videos','Videoları kes ve birleştir'],
 soundcraft:['Edit sound','Sesi düzenle'],noise:['Rain, waves and white noise','Yağmur, dalga ve beyaz gürültü'],voice:['Record your voice','Sesini kaydet'],screenrec:['Record the screen','Ekranı kaydet'],gym:['Steps, sleep and workouts','Adım, uyku ve antrenman'],store:['Apps from many sources, updated','Birçok kaynaktan uygulamalar, güncel'],
 share:['Send files to a nearby device','Yakındaki cihaza dosya gönder'],notifhist:['Every notification, kept','Her bildirim saklanır'],cts:['Circle anything to search it','Bir şeyi daire içine al, ara'],island:['A live island over the camera','Kameranın etrafında canlı ada'],cover:['Covers the screen, apps keep running','Ekranı kapatır, uygulamalar çalışır'],
 blackout:['Hides what you choose','Seçtiğini gizler'],palette:['Colours of the system','Sistemin renkleri'],toolkit:['Small tools of the system','Sistemin küçük araçları'],tempmail:['An address for a few minutes','Birkaç dakikalık bir adres'],bookmarks:['Links in folders','Klasörlerde bağlantılar'],setedit:['Hidden settings of Android','Android\'in gizli ayarları'],
 applock:['A lock for each app','Her uygulamaya kilit'],buds:['Earbuds, watch and devices','Kulaklık, saat ve cihazlar'],netlab:['Speed, Wi-Fi and hotspot','Hız, Wi-Fi ve erişim noktası'],installer:['Install APKs and bundles','APK ve paket kur'],cleaner:['Make room on the phone','Telefonda yer aç'],battery:['Battery health and use','Pil sağlığı ve kullanımı'],get:['Get Pulse for Android','Android için Pulse\'u al']};
o.INTRO=INTRO;function intro(id){var m=MODS[id];return T(m&&m.intro||INTRO[id]||['',''])}
/* ---- apps as modules */
var MODS={};
o.mod=function(m){if(!m||!m.id)return;MODS[m.id]=m;A[m.id]={size:m.size||[760,520],draw:m.draw,title:m.title,icon:m.icon,many:m.many,arg:m.arg};
 if(!o.AP[m.id]){o.AP[m.id]={id:m.id,n:m.n||[m.id,m.id],c:m.cat||'prod'};window.APPS.push([m.id,(m.n||[m.id])[0],(m.n||[m.id,m.id])[1]||m.id,'',m.cat||'prod'])}
 if(m.glyph)o.GLY[m.id]=m.glyph;o.redraw&&o.redraw()};
fetch(new URL('_site/desk/mods/index.json?t='+Date.now(),D.baseURI),{cache:'no-cache'}).then(function(r){return r.ok?r.json():[]}).then(function(l){(l||[]).forEach(function(f){if(!/^[a-z0-9_-]+\.js$/.test(f))return;var s=D.createElement('script');s.src=new URL('_site/desk/mods/'+f+'?t='+(Date.now()/36e5|0),D.baseURI).href;D.body.appendChild(s)})}).catch(function(){});

/* ---- the menus */
function apps(){return Object.keys(o.AP).filter(function(id){return id!=='bin'}).map(function(id){return o.AP[id]}).sort(function(a,b){return o.name(a.id).localeCompare(o.name(b.id))})}
function row(a){return'<button class="lxa" data-do="open:'+a.id+'" data-app="'+a.id+'" title="'+esc(intro(a.id))+'">'+ic(a.id,28)+'<span><b>'+esc(o.name(a.id))+'</b><small>'+esc(intro(a.id))+'</small></span></button>'}
function tile(a){return'<button class="lxt" data-do="open:'+a.id+'" data-app="'+a.id+'" title="'+esc(intro(a.id))+'">'+ic(a.id,56)+'<b>'+esc(o.name(a.id))+'</b></button>'}
function search(e,list,draw){var q=$('.lxs input',e);if(!q)return;setTimeout(function(){if(!o.phone())q.focus()},60);q.addEventListener('input',function(){var s=q.value.trim().toLowerCase();draw(s?list.filter(function(a){return(o.name(a.id)+' '+intro(a.id)+' '+a.id).toLowerCase().indexOf(s)>=0}):list)});
 q.addEventListener('keydown',function(ev){ev.stopPropagation();if(ev.key==='Enter'){var b=$('[data-do^="open:"]',e);if(b)b.click()}})}
/* Whisker (Kali on Xfce), Kickoff (Plasma) and the Mint menu: groups at one side, the apps at the other, a line about the one under the pointer */
function menu(cls,b){var l=apps(),cat='all',e=o.fly('start lxm '+cls,'<div class="lxs">'+g('search')+'<input type="search" placeholder="'+L('Search','Ara')+'"></div><div class="lxb"><nav class="lxc"><button data-c="all" class="on">'+g('apps')+'<span>'+L('All applications','Tüm uygulamalar')+'</span></button><button data-c="fav">'+g('star')+'<span>'+L('Favourites','Sık kullanılanlar')+'</span></button>'+
  Object.keys(o.CAT).map(function(k){return'<button data-c="'+k+'">'+g({prod:'document',media:'music',games:'games',maps:'location',talk:'chat',sys:'settings'}[k]||'apps')+'<span>'+T(o.CAT[k])+'</span></button>'}).join('')+'</nav><div class="lxl2 scr"></div></div><div class="lxf"><span class="lxd"></span><button data-do="open:settings" title="'+o.name('settings')+'">'+g('settings')+'</button><button data-do="pmenu" title="'+L('Power','Güç')+'">'+g('power')+'</button></div>',b);if(!e)return;
 var box=$('.lxl2',e),d=$('.lxd',e),FAV=['files','browser','terminal','music','photos','settings','games','maps'];
 function draw(x){box.innerHTML=x.map(row).join('')||'<p class="lxn">'+L('Nothing found','Bulunamadı')+'</p>'}
 function pick(){draw(cat==='all'?l:cat==='fav'?l.filter(function(a){return FAV.indexOf(a.id)>=0}):l.filter(function(a){return a.c===cat}))}
 pick();$$('.lxc button',e).forEach(function(x){x.onclick=x.onmouseenter=function(ev){if(ev.type==='mouseenter'&&D.documentElement.classList.contains('touch'))return;cat=x.dataset.c;$$('.lxc button',e).forEach(function(y){y.classList.toggle('on',y===x)});pick()}});
 e.addEventListener('mouseover',function(ev){var a=ev.target.closest('[data-app]');d.textContent=a?intro(a.dataset.app):''});search(e,l,draw)}
/* GNOME (Ubuntu, Debian): the overview with every app in a grid */
function grid(b){var l=apps(),e=o.fly('start lxg','<div class="lxs">'+g('search')+'<input type="search" placeholder="'+L('Type to search','Aramak için yaz')+'"></div><div class="lxw"></div><div class="lxgr scr"></div><div class="lxd"></div>',b,'fd');if(!e)return;
 var box=$('.lxgr',e),d=$('.lxd',e);$('.lxw',e).innerHTML=o.wins().filter(function(w){return!w.min}).slice(0,6).map(function(w){return'<button class="lxwin" data-do="task:'+esc(w.key)+'">'+ic(w.id,22)+'<b>'+esc(o.title(w))+'</b></button>'}).join('');
 function draw(x){box.innerHTML=x.map(tile).join('')||'<p class="lxn">'+L('Nothing found','Bulunamadı')+'</p>'}draw(l);
 e.addEventListener('mouseover',function(ev){var a=ev.target.closest('[data-app]');d.textContent=a?intro(a.dataset.app):''});
 e.addEventListener('click',function(ev){if(ev.target===e||ev.target===box)o.closeAll()});search(e,l,draw)}
o.START.kali=function(b){menu('whisker',b)};o.START.kde=function(b){menu('kickoff',b)};o.START.mint=function(b){menu('mintm',b)};o.START.ubuntu=function(b){grid(b)};o.START.debian=function(b){grid(b)};
if(o.LX[S.look])o.redraw();
})();
