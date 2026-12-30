/* Files that are really kept, and the rest that makes the page work like a computer:
   - the Explorer of Windows 11: folders and files kept in this browser (IndexedDB), a folder of this computer (Chrome and Edge), a WebDAV drive;
     pictures, films, sounds, texts, PDFs and web apps (.html) open in windows of their own; menus on the right button and on a long press;
   - the windows that were open come back where they were when the page is opened again;
   - the keyboard of a phone lies over the windows and moves none of them;
   - Ctrl+Shift+Esc opens the Task Manager. */
(function(){
'use strict';
var o=OS,$=o.$,$$=o.$$,S=o.S,T=o.T,L=o.L,esc=o.esc,g=o.g,ic=o.ic,A=o.APP,D=document,H=D.documentElement;
function touch(){return H.classList.contains('touch')}
function on(b,q,ev,f,opt){b.addEventListener(ev,function(e){var t=e.target.closest(q);if(t&&b.contains(t))f(t,e)},opt)}

/* ======================================================= the store in this browser */
var DBP=null;
function db(){return DBP||(DBP=new Promise(function(ok,no){var r=indexedDB.open('pulse-fs',1);
 r.onupgradeneeded=function(){var d=r.result;d.createObjectStore('n',{keyPath:'id'}).createIndex('p','p');d.createObjectStore('m',{keyPath:'id'})};
 r.onsuccess=function(){ok(r.result)};r.onerror=function(){no(r.error)}}))}
function tx(st,mode,f){return db().then(function(d){return new Promise(function(ok,no){var t=d.transaction(st,mode),q=f(t.objectStore(st)),res;if(q)q.onsuccess=function(){res=q.result};t.oncomplete=function(){ok(res)};t.onerror=t.onabort=function(){no(t.error)}})})}
var N={get:function(id){return tx('n','readonly',function(s){return s.get(id)})},put:function(n){return tx('n','readwrite',function(s){return s.put(n)})},
 del:function(id){return tx('n','readwrite',function(s){return s.delete(id)})},kids:function(p){return tx('n','readonly',function(s){return s.index('p').getAll(p)})},
 all:function(){return tx('n','readonly',function(s){return s.getAll()})}};
var M={all:function(){return tx('m','readonly',function(s){return s.getAll()})},put:function(m){return tx('m','readwrite',function(s){return s.put(m)})},del:function(id){return tx('m','readwrite',function(s){return s.delete(id)})}};
function uid(){return Date.now().toString(36)+Math.random().toString(36).slice(2,8)}
try{navigator.storage&&navigator.storage.persist&&navigator.storage.persist()}catch(e){}

var TOP=[['desk','desktop',['Desktop','Masaüstü'],'laptop'],['down','down',['Downloads','İndirilenler'],'download'],['docs','docs',['Documents','Belgeler'],'document'],['pics','pics',['Pictures','Resimler'],'image'],['tunes','tunes',['Music','Müzik'],'music'],['vids','vids',['Videos','Videolar'],'video']];
function topName(id){var t=TOP.filter(function(x){return x[0]===id})[0];return t?T(t[2]):null}
var seeded=null;
function seed(){if(seeded)return seeded;return seeded=N.get('docs').then(function(have){if(have)return;var now=Date.now(),l=[];
 TOP.forEach(function(t,i){l.push({id:t[0],p:'home',n:t[0],k:'dir',m:now-i})});
 l.push({id:uid(),p:'docs',n:L('Read me','Beni oku')+'.txt',k:'file',t:'text/plain',m:now,b:new Blob([L('Hello.\n\nThese files are kept in this browser: they stay when the page is closed, and nothing of them leaves this computer.\nDrop files from your computer here, or press Upload. A folder of this computer or a WebDAV drive can be connected in This PC.\n','Merhaba.\n\nBu dosyalar bu tarayıcıda duruyor: sayfa kapanınca da kalır, hiçbiri bu bilgisayardan çıkmaz.\nBilgisayarından dosyaları buraya bırak ya da Yükle\'ye bas. Bu bilgisayardan bir klasör ya da bir WebDAV sürücüsü Bu bilgisayar\'dan bağlanır.\n')],{type:'text/plain'})});
 l.push({id:uid(),p:'docs',n:L('Shopping list','Alışveriş listesi')+'.txt',k:'file',t:'text/plain',m:now-1,b:new Blob([L('Bread\nTea\nLemons\nA charger that works\n','Ekmek\nÇay\nLimon\nÇalışan bir şarj aleti\n')],{type:'text/plain'})});
 [['w11a','Bloom'],['w11b','Bloom light'],['w10a','Windows 10'],['w7a','Harmony'],['xpa','Bliss']].forEach(function(w,i){l.push({id:uid(),p:'pics',n:w[1]+'.webp',k:'file',t:'image/webp',m:now-10-i,u:o.A+'walls/'+w[0]+'-l.webp',th:o.A+'walls/'+w[0]+'-s.webp',s:400000})});
 return Promise.all(l.map(N.put))})}

/* ======================================================= places: this browser, a folder of this computer, a WebDAV drive
   A place is a string: home, gallery, pc, bin, l:<folder id>, f:<mount>:<path>, d:<mount>:<path>. An item is {key, n, k: dir|file, t, s, m, th}. */
var MOUNTS=[],mready=M.all().then(function(l){MOUNTS=l||[]}).catch(function(){});
function mount(id){return MOUNTS.filter(function(m){return m.id===id})[0]}
function split(at){var i=at.indexOf(':'),j=at.indexOf(':',i+1);return{pv:at.slice(0,i),mid:at.slice(i+1,j<0?undefined:j),path:j<0?'/':at.slice(j+1)||'/'}}
function join(p,n){return(p.slice(-1)==='/'?p:p+'/')+n}
function parent(p){var s=p.replace(/\/+$/,'');return s.slice(0,s.lastIndexOf('/')+1)||'/'}
var EXT={jpg:'image/jpeg',jpeg:'image/jpeg',png:'image/png',gif:'image/gif',webp:'image/webp',avif:'image/avif',bmp:'image/bmp',svg:'image/svg+xml',heic:'image/heic',
 mp4:'video/mp4',webm:'video/webm',mkv:'video/x-matroska',mov:'video/quicktime',m4v:'video/mp4',ogv:'video/ogg',
 mp3:'audio/mpeg',m4a:'audio/mp4',ogg:'audio/ogg',oga:'audio/ogg',opus:'audio/ogg',wav:'audio/wav',flac:'audio/flac',aac:'audio/aac',mid:'audio/midi',
 txt:'text/plain',md:'text/markdown',log:'text/plain',csv:'text/csv',json:'application/json',js:'text/javascript',css:'text/css',xml:'text/xml',ini:'text/plain',kt:'text/plain',java:'text/plain',py:'text/plain',sh:'text/plain',yml:'text/plain',yaml:'text/plain',
 html:'text/html',htm:'text/html',pdf:'application/pdf',zip:'application/zip',apk:'application/vnd.android.package-archive',doc:'application/msword',docx:'application/vnd.openxmlformats-officedocument.wordprocessingml.document',xlsx:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',pptx:'application/vnd.openxmlformats-officedocument.presentationml.presentation'};
function ext(n){var m=/\.([a-z0-9]+)$/i.exec(n||'');return m?m[1].toLowerCase():''}
function mime(n,t){return t&&t!=='application/octet-stream'?t:EXT[ext(n)]||'application/octet-stream'}
function kind(it){if(it.k==='dir')return'dir';var t=mime(it.n,it.t);return/^image\//.test(t)?'img':/^video\//.test(t)?'vid':/^audio\//.test(t)?'snd':t==='text/html'?'html':t==='application/pdf'?'pdf':/^text\/|json|xml/.test(t)?'txt':/zip|rar|7z/.test(t)?'zip':t.indexOf('android')>=0?'apk':/officedocument|msword/.test(t)?'office':'file'}
var KIND={dir:['File folder','Dosya klasörü'],img:['Picture','Resim'],vid:['Video','Video'],snd:['Sound','Ses'],txt:['Text document','Metin belgesi'],html:['Web app','Web uygulaması'],pdf:['PDF document','PDF belgesi'],zip:['Compressed folder','Sıkıştırılmış klasör'],apk:['Android app','Android uygulaması'],office:['Office document','Office belgesi'],file:['File','Dosya']};
var KIC={dir:'folder',img:'photos',vid:'video',snd:'music',txt:'notepad',html:'browser',pdf:'office',zip:'files',apk:'get',office:'office',file:'notepad'};

var PV={
 l:{
  list:function(at){var id=at.slice(2);return seed().then(function(){return N.kids(id)}).then(function(l){return(l||[]).map(function(n){return{key:'n:'+n.id,id:n.id,n:id==='home'?topName(n.id)||n.n:n.n,k:n.k,t:n.t,s:n.b?n.b.size:n.s||0,m:n.m,th:n.th,u:n.u}})})},
  read:function(key){return N.get(key.slice(2)).then(function(n){if(!n)throw Error('gone');if(n.b)return n.b;return fetch(n.u).then(function(r){return r.blob()})})},
  mkdir:function(at,name){var n={id:uid(),p:at.slice(2),n:name,k:'dir',m:Date.now()};return N.put(n).then(function(){return'n:'+n.id})},
  write:function(at,name,blob,key){if(key&&key.slice(0,2)==='n:')return N.get(key.slice(2)).then(function(n){n.b=blob;n.t=blob.type||n.t;n.m=Date.now();delete n.u;return N.put(n)}).then(function(){return key});
   var n={id:uid(),p:at.slice(2),n:name,k:'file',t:mime(name,blob.type),m:Date.now(),b:blob};return N.put(n).then(function(){return'n:'+n.id})},
  rename:function(it,name){return N.get(it.id).then(function(n){n.n=name;return N.put(n)})},
  del:function(it){return N.get(it.id).then(function(n){n.was=n.p;n.p='$bin';n.gone=Date.now();return N.put(n)})},
  move:function(it,at){return N.get(it.id).then(function(n){n.p=at.slice(2);return N.put(n)})},
  can:true},
 f:{
  dir:function(at){var s=split(at),m=mount(s.mid);if(!m)return Promise.reject(Error(L('not connected','bağlı değil')));
   return perm(m.h).then(function(){var parts=s.path.split('/').filter(Boolean),h=Promise.resolve(m.h);parts.forEach(function(p){h=h.then(function(d){return d.getDirectoryHandle(p)})});return h})},
  list:function(at){var s=split(at);return PV.f.dir(at).then(function(d){var out=[],it=d.entries();function next(){return it.next().then(function(r){if(r.done)return out;var n=r.value[0],h=r.value[1];
   if(h.kind==='directory'){out.push({key:'f:'+s.mid+':'+join(s.path,n),n:n,k:'dir',m:0,s:0});return next()}
   return h.getFile().then(function(f){out.push({key:'f:'+s.mid+':'+join(s.path,n),n:n,k:'file',t:f.type,s:f.size,m:f.lastModified});return next()},function(){return next()})})}return next()})},
  read:function(key){var s=split(key),d=parent(s.path),n=s.path.slice(d.length);return PV.f.dir('f:'+s.mid+':'+d).then(function(h){return h.getFileHandle(n)}).then(function(h){return h.getFile()})},
  mkdir:function(at,name){return PV.f.dir(at).then(function(d){return d.getDirectoryHandle(name,{create:true})}).then(function(){var s=split(at);return'f:'+s.mid+':'+join(s.path,name)})},
  write:function(at,name,blob,key){var s=key?split(key):null;if(s){at='f:'+s.mid+':'+parent(s.path);name=s.path.slice(parent(s.path).length)}
   return PV.f.dir(at).then(function(d){return d.getFileHandle(name,{create:true})}).then(function(h){return h.createWritable()}).then(function(w){return w.write(blob).then(function(){return w.close()})}).then(function(){var q=split(at);return'f:'+q.mid+':'+join(q.path,name)})},
  rename:function(it,name){var s=split(it.key),d=parent(s.path),old=s.path.slice(d.length);return PV.f.dir('f:'+s.mid+':'+d).then(function(h){return(it.k==='dir'?h.getDirectoryHandle(old):h.getFileHandle(old)).then(function(x){if(x.move)return x.move(name);throw Error(L('this browser cannot rename here','bu tarayıcı burada ad değiştiremiyor'))})})},
  del:function(it){var s=split(it.key),d=parent(s.path),n=s.path.slice(d.length);return PV.f.dir('f:'+s.mid+':'+d).then(function(h){return h.removeEntry(n,{recursive:true})})},
  can:true},
 d:{
  req:function(m,method,path,body,hd){var h=hd||{};if(m.user)h.Authorization='Basic '+btoa(unescape(encodeURIComponent(m.user+':'+(m.pass||''))));
   return fetch(m.url.replace(/\/+$/,'')+path.split('/').map(encodeURIComponent).join('/'),{method:method,headers:h,body:body}).then(function(r){if(!r.ok&&r.status!==207)throw Error(r.status+' '+r.statusText);return r})},
  list:function(at){var s=split(at),m=mount(s.mid);if(!m)return Promise.reject(Error(L('not connected','bağlı değil')));
   return PV.d.req(m,'PROPFIND',s.path.slice(-1)==='/'?s.path:s.path+'/',null,{Depth:'1'}).then(function(r){return r.text()}).then(function(x){var doc=new DOMParser().parseFromString(x,'application/xml'),out=[],base=new URL(m.url).pathname.replace(/\/+$/,'');
    [].slice.call(doc.getElementsByTagNameNS('DAV:','response')).forEach(function(r,i){var href=decodeURIComponent((r.getElementsByTagNameNS('DAV:','href')[0]||{}).textContent||''),p=href.replace(/^https?:\/\/[^/]+/,'');if(p.indexOf(base)===0)p=p.slice(base.length);
     var dir=r.getElementsByTagNameNS('DAV:','collection').length>0,nm=p.replace(/\/+$/,'').split('/').pop();if(!nm||p.replace(/\/+$/,'')===s.path.replace(/\/+$/,''))return;
     var tx=function(t){var e=r.getElementsByTagNameNS('DAV:',t)[0];return e?e.textContent:''};out.push({key:'d:'+s.mid+':'+p.replace(/\/+$/,''),n:nm,k:dir?'dir':'file',t:tx('getcontenttype'),s:+tx('getcontentlength')||0,m:Date.parse(tx('getlastmodified'))||0})});return out})},
  read:function(key){var s=split(key);return PV.d.req(mount(s.mid),'GET',s.path).then(function(r){return r.blob()})},
  mkdir:function(at,name){var s=split(at),p=join(s.path,name);return PV.d.req(mount(s.mid),'MKCOL',p).then(function(){return'd:'+s.mid+':'+p})},
  write:function(at,name,blob,key){var s=split(key||at),p=key?s.path:join(s.path,name);return PV.d.req(mount(s.mid),'PUT',p,blob,{'Content-Type':blob.type||'application/octet-stream'}).then(function(){return'd:'+s.mid+':'+p})},
  rename:function(it,name){var s=split(it.key),m=mount(s.mid),to=m.url.replace(/\/+$/,'')+join(parent(s.path),name).split('/').map(encodeURIComponent).join('/');return PV.d.req(m,'MOVE',s.path,null,{Destination:to,Overwrite:'F'})},
  del:function(it){var s=split(it.key);return PV.d.req(mount(s.mid),'DELETE',s.path)},
  can:true}};
function pv(at){return PV[at.slice(0,1)]&&at[1]===':'?PV[at.slice(0,1)]:null}
function pvKey(key){return key.slice(0,2)==='n:'?PV.l:PV[key[0]]}
function perm(h){if(!h.queryPermission)return Promise.resolve();return h.queryPermission({mode:'readwrite'}).then(function(s){if(s==='granted')return;return h.requestPermission({mode:'readwrite'}).then(function(s){if(s!=='granted')throw Error(L('access was not given','izin verilmedi'))})})}
function readKey(key){return pvKey(key).read(key)}

/* ======================================================= recent files and pins */
function recent(){return o.jget('fxrec',[])}
function addRecent(key,n){var l=recent().filter(function(r){return r[0]!==key});l.unshift([key,n,Date.now()]);o.put('fxrec',JSON.stringify(l.slice(0,24)))}

/* ======================================================= the viewer: pictures, films, sound, texts, PDFs and web apps */
var URLS={};function urlOf(key,b){if(URLS[key])URL.revokeObjectURL(URLS[key]);return URLS[key]=URL.createObjectURL(b)}
var SIB={};/* the files beside an opened one, for next and back */
A.fview={size:[860,580],many:true,arg:1,quiet:true,title:function(a){return(a||'').split('|')[1]||L('Viewer','Görüntüleyici')},icon:function(a){return KIC[kind({n:(a||'').split('|')[1]||''})]||'photos'},
 draw:function(b,a,w){var key=(a||'').split('|')[0],n=(a||'').split('|')[1]||'',k=kind({n:n});b.classList.add('fxv');b.innerHTML='<div class="fxv-in"><p class="fxv-msg">'+L('Opening…','Açılıyor…')+'</p></div>';var box=$('.fxv-in',b);
  readKey(key).then(function(blob){var u=urlOf(key,blob),t=mime(n,blob.type);addRecent(key,n);
   if(k==='img'){var z=1,dx=0,dy=0;box.innerHTML='<div class="fxv-img"><img alt="" src="'+u+'"></div><div class="fxv-bar">'+(SIB[key]?'<button data-v="prev" title="'+L('Back','Önceki')+'">'+g('back')+'</button><button data-v="next" title="'+L('Next','Sonraki')+'">'+g('forward')+'</button><i class="v"></i>':'')+'<button data-v="out">'+g('zoomIn')+'−</button><button data-v="in">'+g('zoomIn')+'+</button><button data-v="rot">'+g('rotate')+'</button><button data-v="wall">'+g('image')+'<span>'+L('Set as wallpaper','Duvar kâğıdı yap')+'</span></button><button data-v="dl">'+g('download')+'</button></div>';
    var im=$('img',box),rot=0;function set(){im.style.transform='translate('+dx+'px,'+dy+'px) scale('+z+') rotate('+rot+'deg)'}
    $('.fxv-img',box).addEventListener('wheel',function(e){e.preventDefault();z=Math.max(.2,Math.min(8,z*(e.deltaY<0?1.12:1/1.12)));set()},{passive:false});
    var pts={},pd=0,pz=1;$('.fxv-img',box).addEventListener('pointerdown',function(e){pts[e.pointerId]=[e.clientX,e.clientY];var k2=Object.keys(pts);if(k2.length===2){var p=pts[k2[0]],q=pts[k2[1]];pd=Math.hypot(p[0]-q[0],p[1]-q[1]);pz=z}e.currentTarget.setPointerCapture(e.pointerId)});
    $('.fxv-img',box).addEventListener('pointermove',function(e){var p0=pts[e.pointerId];if(!p0)return;var k2=Object.keys(pts);if(k2.length===2){pts[e.pointerId]=[e.clientX,e.clientY];var p=pts[k2[0]],q=pts[k2[1]];z=Math.max(.2,Math.min(8,pz*Math.hypot(p[0]-q[0],p[1]-q[1])/(pd||1)));set()}else if(z>1){dx+=e.clientX-p0[0];dy+=e.clientY-p0[1];pts[e.pointerId]=[e.clientX,e.clientY];set()}});
    var up=function(e){delete pts[e.pointerId]};$('.fxv-img',box).addEventListener('pointerup',up);$('.fxv-img',box).addEventListener('pointercancel',up);
    $('.fxv-img',box).addEventListener('dblclick',function(){z=z>1?1:2.5;dx=dy=0;set()});
    on(box,'[data-v]','click',function(x){var v=x.dataset.v;if(v==='in'){z=Math.min(8,z*1.25);set()}else if(v==='out'){z=Math.max(.2,z/1.25);dx=dy=0;set()}else if(v==='rot'){rot=(rot+90)%360;set()}else if(v==='dl')save(blob,n);else if(v==='wall')toWall(blob);else step(w,key,v==='next'?1:-1)})}
   else if(k==='vid'||k==='snd'){box.innerHTML=k==='vid'?'<video class="fxv-med" controls autoplay playsinline src="'+u+'"></video>':'<div class="fxv-snd">'+ic('music',96)+'<b>'+esc(n)+'</b><audio controls autoplay src="'+u+'"></audio></div>';var me=$('video,audio',box);w.off.push(function(){try{me.pause()}catch(e){}})}
   else if(k==='pdf'){box.innerHTML='<iframe class="fxv-frame" src="'+u+'" title="'+esc(n)+'"></iframe>'}
   else if(k==='html'){box.innerHTML='<div class="fxv-bar top"><button data-v="run" class="on">'+g('play')+'<span>'+L('Run','Çalıştır')+'</span></button><button data-v="src">'+g('code')+'<span>'+L('Source','Kaynak')+'</span></button><span class="sp"></span><button data-v="dl">'+g('download')+'</button></div><div class="fxv-body"></div>';
    var body=$('.fxv-body',box);function run(){body.innerHTML='<iframe class="fxv-frame" sandbox="allow-scripts allow-forms allow-pointer-lock allow-popups allow-modals allow-downloads" src="'+urlOf(key,new Blob([blob],{type:'text/html'}))+'" title="'+esc(n)+'"></iframe>'}
    run();on(box,'[data-v]','click',function(x){var v=x.dataset.v;$$('[data-v]',box).forEach(function(y){y.classList.toggle('on',y===x&&v!=='dl')});if(v==='run')run();else if(v==='src')blob.text().then(function(s){body.innerHTML='';body.appendChild(editor(s,key,n,w,function(nb){blob=nb}))});else save(blob,n)})}
   else if(k==='txt'||blob.size<2e6&&/^text\//.test(t)){blob.text().then(function(s){box.innerHTML='';box.appendChild(editor(s,key,n,w))})}
   else{box.innerHTML='<div class="fxv-snd">'+ic(KIC[k]||'files',96)+'<b>'+esc(n)+'</b><p>'+T(KIND[k])+' · '+size(blob.size)+'</p><button class="fxb pri" data-v="dl">'+g('download')+'<span>'+L('Save to this computer','Bu bilgisayara kaydet')+'</span></button></div>';on(box,'[data-v]','click',function(){save(blob,n)})}
  }).catch(function(e){box.innerHTML='<p class="fxv-msg">'+esc(L('It could not be opened: ','Açılamadı: ')+(e&&e.message||e))+'</p>'})}};
function step(w,key,d){var l=SIB[key];if(!l)return;var i=l.map(function(x){return x[0]}).indexOf(key),j=(i+d+l.length)%l.length,nx=l[j];SIB[nx[0]]=l;w.arg=nx[0]+'|'+nx[1];o.draw(w)}
function editor(s,key,n,w,cb){var d=D.createElement('div');d.className='fxv-ed';d.innerHTML='<div class="fxv-bar top"><button data-e="save">'+g('save')+'<span>'+L('Save','Kaydet')+'</span></button><button data-e="dl">'+g('download')+'</button><span class="sp"></span><span class="fxv-st"></span></div><textarea spellcheck="false"></textarea>';
 var t=$('textarea',d),st=$('.fxv-st',d),dirty=false;t.value=s;function c(){st.textContent=(dirty?'● ':'')+t.value.length+' '+L('characters','karakter')}c();
 t.addEventListener('input',function(){dirty=true;c()});t.addEventListener('keydown',function(e){e.stopPropagation();if((e.ctrlKey||e.metaKey)&&e.key.toLowerCase()==='s'){e.preventDefault();sv()}if(e.key==='Tab'){e.preventDefault();t.setRangeText('\t',t.selectionStart,t.selectionEnd,'end')}});
 function sv(){var nb=new Blob([t.value],{type:mime(n)});var p=pvKey(key);p.write(null,n,nb,key).then(function(){dirty=false;c();if(cb)cb(nb);st.textContent=L('Saved','Kaydedildi');setTimeout(c,1400);bump()},function(e){st.textContent=L('Not saved: ','Kaydedilmedi: ')+(e.message||e)})}
 on(d,'[data-e]','click',function(x){if(x.dataset.e==='save')sv();else save(new Blob([t.value],{type:'text/plain'}),n)});return d}
function save(blob,n){var a=D.createElement('a'),u=URL.createObjectURL(blob);a.href=u;a.download=n;D.body.appendChild(a);a.click();a.remove();setTimeout(function(){URL.revokeObjectURL(u)},4000)}
function toWall(blob){var r=new FileReader();r.onload=function(){var im=new Image();im.onload=function(){var k=Math.min(1,2560/Math.max(im.width,im.height)),c=D.createElement('canvas');c.width=Math.round(im.width*k);c.height=Math.round(im.height*k);c.getContext('2d').drawImage(im,0,0,c.width,c.height);var u=c.toDataURL('image/jpeg',.86);try{o.own(u);o.setWall('own')}catch(e){}};im.src=r.result};r.readAsDataURL(blob)}
function size(s){return s>=1e9?(s/1e9).toFixed(1)+' GB':s>=1e6?(s/1e6).toFixed(1)+' MB':s>=1e3?Math.round(s/1e3)+' KB':s?s+' B':''}
function when(t){if(!t)return'';var d=new Date(t);return d.toLocaleDateString(S.lang==='tr'?'tr-TR':'en-US',{day:'2-digit',month:'2-digit',year:'numeric'})+' '+d.toLocaleTimeString(S.lang==='tr'?'tr-TR':'en-US',{hour:'2-digit',minute:'2-digit',hour12:false})}

function rmLocal(id){return N.kids(id).then(function(k){return Promise.all((k||[]).map(function(x){return rmLocal(x.id)}))}).then(function(){return N.del(id)})}
var PROPS={};
A.fprops={size:[420,440],many:true,arg:1,quiet:true,title:function(a){var p=PROPS[a];return p?(p.l.length===1?p.l[0].n:p.l.length+' '+L('items','öğe'))+' · '+L('Properties','Özellikler'):L('Properties','Özellikler')},icon:function(){return'files'},
 draw:function(b,a){var p=PROPS[a];if(!p){b.innerHTML='';return}var one=p.l.length===1?p.l[0]:null,k=one?kind(one):'file',tot=p.l.reduce(function(s,x){return s+(x.s||0)},0);b.classList.add('fxp');
  b.innerHTML='<div class="fxp-top">'+ic(one?KIC[k]||'files':'files',48)+'<b>'+esc(one?one.n:p.l.length+' '+L('items','öğe'))+'</b></div><dl><dt>'+L('Type','Tür')+'</dt><dd>'+(one?T(KIND[k]):L('Several kinds','Birkaç tür'))+'</dd><dt>'+L('Where','Konum')+'</dt><dd>'+esc(p.at)+'</dd>'+(tot?'<dt>'+L('Size','Boyut')+'</dt><dd>'+size(tot)+' ('+tot.toLocaleString()+' '+L('bytes','bayt')+')</dd>':'')+(one&&one.m?'<dt>'+L('Date modified','Değiştirme tarihi')+'</dt><dd>'+when(one.m)+'</dd>':'')+(one&&one.t?'<dt>MIME</dt><dd>'+esc(one.t)+'</dd>':'')+'</dl>'}};
/* every open Explorer draws again when files change */
var EXPS=[];function bump(){EXPS.forEach(function(f){f()})}

/* ======================================================= the Explorer */
var CLIP=null;
function norm(a){if(typeof a!=='string'||!a)return a;if(TOP.some(function(t){return t[0]===a}))return'l:'+a;if(a==='gm'||a==='prog')return'home';return a}
function explorer(home){return{size:[960,600],arg:1,
 title:function(a,w){var at=w&&w.at||norm(a)||home;return placeName(at)},
 icon:function(a,w){var at=w&&w.at||norm(a)||home;return at==='pc'?'pc':at==='bin'?'bin':'files'},
 draw:function(b,arg,w){
  var at=w.at=w.at||norm(arg)||home,back=w.back=w.back||[],fwd=w.fwd=w.fwd||[],items=[],sel={},last=-1,view=o.get('fxv','d'),sortK=o.get('fxs','n'),asc=o.get('fxa','1')==='1',pane=o.get('fxp','0')==='1',busy=0;
  b.classList.add('fx');
  b.innerHTML='<div class="fx-nav"><button data-n="back" title="'+L('Back','Geri')+'">'+g('back')+'</button><button data-n="fwd" title="'+L('Forward','İleri')+'">'+g('forward')+'</button><button data-n="up" title="'+L('Up','Yukarı')+'">'+g('up')+'</button><button data-n="ref" title="'+L('Refresh','Yenile')+'">'+g('refresh')+'</button>'+
   '<div class="fx-addr"><span class="fx-crumb"></span></div><label class="fx-find">'+g('search')+'<input type="search" placeholder="'+L('Search','Ara')+'"></label></div>'+
   '<div class="fx-cmd"><button data-c="new" class="dd">'+g('add')+'<span>'+L('New','Yeni')+'</span>'+g('down')+'</button><button data-c="up">'+g('upload')+'<span>'+L('Upload','Yükle')+'</span></button><i class="v"></i>'+
   '<button data-c="cut" title="'+L('Cut','Kes')+'">'+g('cut')+'</button><button data-c="copy" title="'+L('Copy','Kopyala')+'">'+g('copy')+'</button><button data-c="paste" title="'+L('Paste','Yapıştır')+'">'+g('paste')+'</button><button data-c="ren" title="'+L('Rename','Yeniden adlandır')+'">'+g('rename')+'</button><button data-c="dl" title="'+L('Save to this computer','Bu bilgisayara kaydet')+'">'+g('share')+'</button><button data-c="del" title="'+L('Delete','Sil')+'">'+g('trash')+'</button><i class="v"></i>'+
   '<button data-c="sort" class="dd">'+g('sort')+'<span>'+L('Sort','Sırala')+'</span>'+g('down')+'</button><button data-c="view" class="dd">'+g('listView')+'<span>'+L('View','Görünüm')+'</span>'+g('down')+'</button><span class="sp"></span><button data-c="pane" title="'+L('Details','Ayrıntılar')+'">'+g('details')+'<span>'+L('Details','Ayrıntılar')+'</span></button></div>'+
   '<div class="fx-lay"><nav class="fx-side"></nav><div class="fx-main" tabindex="0"></div><aside class="fx-pane"></aside></div><div class="fx-stat"><span class="a"></span><span class="b"></span></div>'+
   '<input type="file" multiple hidden class="fx-file"><input type="file" multiple hidden webkitdirectory class="fx-dir">';
  var main=$('.fx-main',b),side=$('.fx-side',b),q=$('.fx-find input',b),stat=$('.fx-stat',b),pn=$('.fx-pane',b);
  b.classList.toggle('pane',pane);
  function can(){return!!pv(at)}
  function go(to,keepFwd){if(to===at)return draw();back.push(at);if(!keepFwd)fwd.length=0;at=w.at=to;q.value='';draw()}
  function upOf(p){if(p==='home'||p==='gallery'||p==='pc'||p==='bin')return Promise.resolve(p==='pc'?'home':'pc');if(p[0]==='l'){if(p==='l:home')return Promise.resolve('pc');return N.get(p.slice(2)).then(function(n){return n&&n.p&&n.p!=='$bin'?'l:'+n.p:'l:home'})}var s=split(p);return Promise.resolve(s.path==='/'?'pc':p[0]+':'+s.mid+':'+parent(s.path))}
  function sideHTML(){var h='<button data-g="home">'+g('home')+'<span>'+L('Home','Giriş')+'</span></button><button data-g="gallery">'+g('image')+'<span>'+L('Gallery','Galeri')+'</span></button><hr>'+
    TOP.map(function(t){return'<button data-g="l:'+t[0]+'">'+g(t[3])+'<span>'+T(t[2])+'</span></button>'}).join('')+'<hr><button data-g="pc">'+g('laptop')+'<span>'+o.name('pc')+'</span></button>'+
    MOUNTS.map(function(m){return'<button data-g="'+m.k+':'+m.id+':/">'+g(m.k==='f'?'storage':'cloud')+'<span>'+esc(m.n)+'</span></button>'}).join('')+
    '<button data-g="+">'+g('link')+'<span>'+L('Connect storage','Depolama bağla')+'</span></button><hr><button data-g="bin">'+g('trash')+'<span>'+o.name('bin')+'</span></button>';
   side.innerHTML=h;$$('[data-g]',side).forEach(function(x){x.classList.toggle('on',x.dataset.g===at||at.indexOf(x.dataset.g)===0&&x.dataset.g.length>4&&x.dataset.g!=='l:home')})}
  function crumbs(){var c=[];if(at==='home'||at==='gallery'||at==='bin'||at==='pc'){c=[[at,placeName(at)]]}
   else if(at[0]==='l'){c=[['pc',o.name('pc')]];var me=at;(function walk(id,acc,k){if(k>12||id==='home'||id==='$bin'||!id){acc.reverse().forEach(function(x){c.push(x)});if(me===at)paint()}else N.get(id).then(function(n){acc.push(['l:'+id,n?topName(id)||n.n:'?']);walk(n&&n.p,acc,k+1)})})(at.slice(2),[],0);if(at!=='l:home')return;c.push([at,placeName(at)])}
   else{var s=split(at),m=mount(s.mid),p='/';c=[['pc',o.name('pc')],[at[0]+':'+s.mid+':/',m?m.n:'?']];s.path.split('/').filter(Boolean).forEach(function(x){p=join(p,x);c.push([at[0]+':'+s.mid+':'+p,x])})}
   paint();function paint(){$('.fx-crumb',b).innerHTML=c.map(function(x,i){return(i?g('chevron'):'')+'<button data-g="'+esc(x[0])+'">'+(i?'':ic(at==='bin'?'bin':at==='pc'?'pc':'files',16))+esc(x[1])+'</button>'}).join('')}}
  function sorted(l){var f=function(a){return sortK==='m'?a.m||0:sortK==='s'?a.s||0:sortK==='t'?T(KIND[kind(a)]):(a.n||'').toLowerCase()};return l.slice().sort(function(a,c){if(a.k!==c.k)return a.k==='dir'?-1:1;var x=f(a),y=f(c);return(x<y?-1:x>y?1:0)*(asc?1:-1)})}
  function thumb(it,big){var k=kind(it);if(k==='img'&&(it.th||it.u))return'<img src="'+esc(it.th||it.u)+'" alt="" loading="lazy">';if(k==='img'&&big&&it.key.slice(0,2)==='n:')return'<img data-lz="'+esc(it.key)+'" alt="">';if(k==='vid'&&big)return'<span class="fx-vi">'+ic('video',48)+g('play')+'</span>';return ic(KIC[k]||'notepad',big?48:20)}
  function row(it,i){var k=kind(it),on=sel[it.key]?' on':'';if(view==='d')return'<div class="fx-it r'+on+'" data-i="'+i+'" tabindex="-1"><span class="c n">'+thumb(it,false)+'<b>'+esc(it.n)+'</b></span><span class="c">'+when(it.m)+'</span><span class="c">'+T(KIND[k])+'</span><span class="c s">'+(it.k==='dir'?'':size(it.s))+'</span></div>';
   return'<div class="fx-it t'+on+'" data-i="'+i+'" tabindex="-1"><span class="fx-th">'+thumb(it,true)+'</span><b>'+esc(it.n)+'</b>'+(view==='t'?'<small>'+T(KIND[k])+(it.k==='dir'?'':' · '+size(it.s))+'</small>':'')+'</div>'}
  function listHTML(l,empty){if(!l.length)return'<p class="fx-empty">'+(q.value?L('Nothing matches.','Eşleşen bir şey yok.'):empty||L('This folder is empty.','Bu klasör boş.'))+'</p>';
   return(view==='d'?'<div class="fx-hd"><button data-s="n">'+L('Name','Ad')+'</button><button data-s="m">'+L('Date modified','Değiştirme tarihi')+'</button><button data-s="t">'+L('Type','Tür')+'</button><button data-s="s">'+L('Size','Boyut')+'</button></div>':'')+'<div class="fx-list v-'+view+'">'+l.map(row).join('')+'</div>'}
  function lazy(){$$('img[data-lz]',main).forEach(function(im){var k=im.dataset.lz;im.removeAttribute('data-lz');readKey(k).then(function(bl){im.src=urlOf('th:'+k,bl)}).catch(function(){})})}
  function filter(l){var s=q.value.trim().toLowerCase();return s?l.filter(function(x){return(x.n||'').toLowerCase().indexOf(s)>=0}):l}
  function draw(){var my=++busy;sel={};last=-1;sideHTML();crumbs();o.head(w);$('[data-n=back]',b).disabled=!back.length;$('[data-n=fwd]',b).disabled=!fwd.length;
   $$('.fx-cmd [data-c]',b).forEach(function(x){if(/new|up|paste/.test(x.dataset.c))x.disabled=!can()});
   main.classList.toggle('home',at==='home'||at==='pc');
   if(at==='home'){var r=recent();items=r.map(function(x){return{key:x[0],n:x[1],k:'file',m:x[2],s:0}});
    main.innerHTML='<h3 class="fx-h">'+L('Quick access','Hızlı erişim')+'</h3><div class="fx-qa">'+TOP.map(function(t){return'<button class="fx-q" data-g="l:'+t[0]+'">'+ic('folder',40)+'<b>'+T(t[2])+'</b><small>'+L('In this browser','Bu tarayıcıda')+'</small></button>'}).join('')+'</div><h3 class="fx-h">'+L('Recent','Son kullanılanlar')+'</h3>'+listHTML(filter(items),L('Files you open show here.','Açtığın dosyalar burada görünür.'));stats();return}
   if(at==='pc'){items=[];var est=navigator.storage&&navigator.storage.estimate?navigator.storage.estimate():Promise.resolve({});est.then(function(e){if(my!==busy)return;var u=e.usage||0,qt=e.quota||0;
    main.innerHTML='<h3 class="fx-h">'+L('Drives','Sürücüler')+'</h3><div class="fx-drv"><button class="fx-d" data-g="l:home">'+ic('drive',44)+'<span><b>'+L('This browser (C:)','Bu tarayıcı (C:)')+'</b><i class="mb"><i style="width:'+(qt?Math.max(2,Math.round(u/qt*100)):2)+'%"></i></i><small>'+(qt?size(qt-u)+' '+L('free of','boş, toplam')+' '+size(qt):L('kept in this browser','bu tarayıcıda duruyor'))+'</small></span></button>'+
     MOUNTS.map(function(m,i){return'<button class="fx-d" data-g="'+m.k+':'+m.id+':/" data-m="'+esc(m.id)+'">'+ic(i%2?'drive2':'drive',44)+'<span><b>'+esc(m.n)+' ('+String.fromCharCode(68+i)+':)</b><small>'+(m.k==='f'?L('Folder of this computer','Bu bilgisayardaki klasör'):'WebDAV · '+esc(m.url.replace(/^https?:\/\//,'')))+'</small></span></button>'}).join('')+
     '<button class="fx-d add" data-g="+">'+g('add')+'<span><b>'+L('Connect storage','Depolama bağla')+'</b><small>'+L('A folder of this computer, Nextcloud, a NAS','Bu bilgisayardan klasör, Nextcloud, NAS')+'</small></span></button></div>'+
     '<h3 class="fx-h">'+L('Folders','Klasörler')+'</h3><div class="fx-qa">'+TOP.map(function(t){return'<button class="fx-q" data-g="l:'+t[0]+'">'+ic('folder',40)+'<b>'+T(t[2])+'</b></button>'}).join('')+'</div>';stats()});return}
   if(at==='gallery'){main.innerHTML='<p class="fx-empty">…</p>';seed().then(N.all).then(function(all){if(my!==busy)return;items=sorted((all||[]).filter(function(n){return n.k==='file'&&n.p!=='$bin'&&/img|vid/.test(kind(n))}).map(function(n){return{key:'n:'+n.id,id:n.id,n:n.n,k:'file',t:n.t,s:n.b?n.b.size:n.s,m:n.m,th:n.th,u:n.u}})).sort(function(a,c){return(c.m||0)-(a.m||0)});
    var vw=view;view='g';main.innerHTML=listHTML(filter(items),L('Pictures and videos you add show here.','Eklediğin resimler ve videolar burada görünür.'));view=vw;lazy();stats()});return}
   if(at==='bin'){main.innerHTML='<p class="fx-empty">…</p>';N.kids('$bin').then(function(l){if(my!==busy)return;items=sorted((l||[]).map(function(n){return{key:'n:'+n.id,id:n.id,n:n.n,k:n.k,t:n.t,s:n.b?n.b.size:n.s,m:n.gone,was:n.was}}));main.innerHTML=listHTML(filter(items),L('The Recycle Bin is empty.','Geri Dönüşüm Kutusu boş.'));o.head(w);stats()});return}
   var p=pv(at);if(!p){main.innerHTML='<p class="fx-empty">?</p>';return}
   main.innerHTML='<p class="fx-empty">…</p>';
   mready.then(function(){return p.list(at)}).then(function(l){if(my!==busy)return;items=sorted(l);main.innerHTML=listHTML(filter(items));lazy();stats()},function(e){if(my!==busy)return;items=[];
    main.innerHTML='<div class="fx-empty"><p>'+esc(L('This place could not be opened: ','Burası açılamadı: ')+(e&&e.message||e))+'</p>'+(at[0]==='f'?'<button class="fxb pri" data-g="'+esc(at)+'">'+L('Allow access','İzin ver')+'</button>':'')+'</div>';stats()})}
  function list(){return filter(items)}
  function chosen(){var l=list();return l.filter(function(x){return sel[x.key]})}
  function stats(){var c=chosen(),n=list().length;$('.a',stat).textContent=n+' '+L(n===1?'item':'items','öğe');$('.b',stat).textContent=c.length?c.length+' '+L('selected','seçili')+(c.length===1&&c[0].s?'  '+size(c[0].s):''):'';paneDraw(c)}
  function paneDraw(c){if(!pane)return;var it=c[0];if(!it){pn.innerHTML='<p class="fx-empty">'+L('Pick a file to see its details.','Ayrıntıları görmek için bir dosya seç.')+'</p>';return}
   var k=kind(it);pn.innerHTML='<div class="fx-pv">'+(k==='img'?'<img alt="">':k==='vid'?'<video muted playsinline controls></video>':ic(KIC[k]||'files',72))+'</div><b>'+esc(it.n)+'</b><dl><dt>'+L('Type','Tür')+'</dt><dd>'+T(KIND[k])+'</dd>'+(it.s?'<dt>'+L('Size','Boyut')+'</dt><dd>'+size(it.s)+'</dd>':'')+(it.m?'<dt>'+L('Date modified','Değiştirme tarihi')+'</dt><dd>'+when(it.m)+'</dd>':'')+'<dt>'+L('Where','Konum')+'</dt><dd>'+esc(placeName(at))+'</dd></dl>';
   var el=$('img,video',pn);if(el&&it.k!=='dir'){if(it.th||it.u)el.src=it.th||it.u;else readKey(it.key).then(function(bl){el.src=urlOf('pv:'+it.key,bl)}).catch(function(){})}}
  function mark(){$$('.fx-it',main).forEach(function(e){var it=list()[+e.dataset.i];e.classList.toggle('on',!!(it&&sel[it.key]))});stats()}
  function pick(i,e){var l=list(),it=l[i];if(!it)return;if(e&&(e.shiftKey)&&last>=0){var a=Math.min(last,i),c=Math.max(last,i);if(!e.ctrlKey&&!e.metaKey)sel={};for(var j=a;j<=c;j++)sel[l[j].key]=1}else if(e&&(e.ctrlKey||e.metaKey||b.classList.contains('selm'))){if(sel[it.key])delete sel[it.key];else sel[it.key]=1;last=i}else{sel={};sel[it.key]=1;last=i}mark()}
  function openIt(it){if(!it)return;if(at==='bin')return;if(it.k==='dir')return go(it.key.slice(0,2)==='n:'?'l:'+it.key.slice(2):it.key);
   var l=list().filter(function(x){return x.k==='file'&&kind(x)===kind(it)}).map(function(x){return[x.key,x.n]});if(l.length>1)SIB[it.key]=l;o.open('fview',it.key+'|'+it.n)}
  function err(e){$('.b',stat).textContent=L('Not done: ','Olmadı: ')+String(e&&e.message||e)}
  function uniq(name){var have={};items.forEach(function(x){have[x.n.toLowerCase()]=1});if(!have[name.toLowerCase()])return name;var m=/^(.*?)(\.[^.]*)?$/.exec(name),i=2;while(have[(m[1]+' ('+i+')'+(m[2]||'')).toLowerCase()])i++;return m[1]+' ('+i+')'+(m[2]||'')}
  function newFolder(){var p=pv(at);if(!p)return;p.mkdir(at,uniq(L('New folder','Yeni klasör'))).then(function(key){return refreshThen(key,true)}).catch(err)}
  function newText(){var p=pv(at);if(!p)return;p.write(at,uniq(L('New text document','Yeni metin belgesi')+'.txt'),new Blob([''],{type:'text/plain'})).then(function(key){return refreshThen(key,true)}).catch(err)}
  function refreshThen(key,ren){draw();if(!key)return;var t=setInterval(function(){var l=list(),i=l.map(function(x){return x.key}).indexOf(key);if(i>=0){clearInterval(t);sel={};sel[key]=1;mark();if(ren)rename()}},60);setTimeout(function(){clearInterval(t)},3000);bump()}
  function put(files,dest){var p=pv(dest||at);if(!p)return err(L('Files cannot be put here.','Buraya dosya konamaz.'));var l=[].slice.call(files||[]);if(!l.length)return;var done=0;$('.b',stat).textContent=L('Copying…','Kopyalanıyor…')+' 0/'+l.length;
   var chain=Promise.resolve();l.forEach(function(f){chain=chain.then(function(){var rel=(f.webkitRelativePath||'').split('/').slice(0,-1),tgt=Promise.resolve(dest||at);rel.forEach(function(dn){tgt=tgt.then(function(t){return pv(t).list(t).then(function(kids){var x=kids.filter(function(k){return k.k==='dir'&&k.n===dn})[0];return x?(x.key.slice(0,2)==='n:'?'l:'+x.key.slice(2):x.key):pv(t).mkdir(t,dn).then(function(k){return k.slice(0,2)==='n:'?'l:'+k.slice(2):k})})})});
    return tgt.then(function(t){return pv(t).write(t,f.name,f)}).then(function(){done++;$('.b',stat).textContent=L('Copying…','Kopyalanıyor…')+' '+done+'/'+l.length})})});
   return chain.then(function(){draw();bump()},err)}
  function rename(){var c=chosen();if(c.length!==1||!can())return;var it=c[0],e=$('.fx-it.on b',main);if(!e)return;e.contentEditable='true';e.classList.add('ed');e.focus();var r=D.createRange(),dot=it.k==='dir'?-1:it.n.lastIndexOf('.');r.setStart(e.firstChild||e,0);r.setEnd(e.firstChild||e,dot>0?dot:(e.textContent||'').length);var s=D.getSelection();s.removeAllRanges();s.addRange(r);
   var done=false;e.onkeydown=function(ev){ev.stopPropagation();if(ev.key==='Enter'){ev.preventDefault();e.blur()}if(ev.key==='Escape'){done=true;e.textContent=it.n;e.blur()}};
   e.onblur=function(){e.contentEditable='false';e.classList.remove('ed');var n=(e.textContent||'').trim().replace(/[\\/:*?"<>|]/g,'');if(done||!n||n===it.n){e.textContent=it.n;return}pvKey(it.key).rename(it,n).then(function(){draw();bump()},function(x){e.textContent=it.n;err(x)})}}
  function del(){var c=chosen();if(!c.length)return;if(at==='bin')return gone(c);var p=pvKey(c[0].key);if(at[0]!=='l'&&!confirm(L('Delete for good? ','Kalıcı olarak silinsin mi? ')+c.map(function(x){return x.n}).join(', ')))return;
   Promise.all(c.map(function(x){return pvKey(x.key).del(x)})).then(function(){draw();bump()},err)}
  function gone(c){if(!confirm(L('Delete for good?','Kalıcı olarak silinsin mi?')))return;Promise.all(c.map(function(x){return rmLocal(x.id)})).then(function(){draw();bump()},err)}
  function restore(c){Promise.all(c.map(function(x){return N.get(x.id).then(function(n){n.p=n.was||'docs';delete n.was;delete n.gone;return N.put(n)})})).then(function(){draw();bump()},err)}
  function empty(){N.kids('$bin').then(function(l){if(!l||!l.length)return;gone(l.map(function(n){return{id:n.id}}))})}
  function clip(mode){var c=chosen();if(!c.length)return;CLIP={mode:mode,from:at,items:c};$('.b',stat).textContent=c.length+' '+(mode==='cut'?L('cut','kesildi'):L('copied','kopyalandı'))}
  function copyTree(it,dest){var sp=pvKey(it.key),dp=pv(dest);if(it.k!=='dir')return readKey(it.key).then(function(bl){return dp.write(dest,uniqIn(it.n),bl)});
   return dp.mkdir(dest,uniqIn(it.n)).then(function(nk){var nd=nk.slice(0,2)==='n:'?'l:'+nk.slice(2):nk,src=it.key.slice(0,2)==='n:'?'l:'+it.key.slice(2):it.key;return pv(src).list(src).then(function(kids){var ch=Promise.resolve();(kids||[]).forEach(function(k){ch=ch.then(function(){return copyTree(k,nd)})});return ch})})}
  function uniqIn(n){return CLIP&&CLIP.from===at?uniq(n):n}
  function paste(){if(!CLIP||!can())return;var c=CLIP;$('.b',stat).textContent=L('Copying…','Kopyalanıyor…');var ch=Promise.resolve();
   c.items.forEach(function(it){ch=ch.then(function(){if(c.mode==='cut'&&it.key.slice(0,2)==='n:'&&at[0]==='l')return PV.l.move(it,at);return copyTree(it,at).then(function(){if(c.mode==='cut'&&c.from!==at){var p=pvKey(it.key);return p===PV.l?rmLocal(it.id):p.del(it)}})})});
   ch.then(function(){if(c.mode==='cut')CLIP=null;draw();bump()},err)}
  function dl(){chosen().filter(function(x){return x.k==='file'}).forEach(function(it){readKey(it.key).then(function(bl){save(bl,it.n)}).catch(err)})}
  function props(){var c=chosen();if(!c.length)return;var id=uid();PROPS[id]={l:c,at:placeName(at)};o.open('fprops',id)}
  function setView(v){view=v;o.put('fxv',v);draw()}
  function setSort(k){if(sortK===k)asc=!asc;else{sortK=k;asc=true}o.put('fxs',sortK);o.put('fxa',asc?'1':'0');items=sorted(items);main.innerHTML=at==='home'||at==='pc'?main.innerHTML:listHTML(filter(items));lazy();stats()}
  /* ---- menus */
  var ACT={};function mn(list,r){ACT={};var n=0;o.menu(list.map(function(x){if(!x)return 0;var id='a'+(n++);ACT[id]=x[2];return[x[0],x[1],'fxa:'+id,x[3]]}),r,w)}
  o.DO.fxa=function(id){var f=ACT[id];ACT={};if(f)setTimeout(f,0)};
  function itemMenu(r){var c=chosen(),one=c.length===1?c[0]:null,k=one?kind(one):'';
   if(at==='bin')return mn([['restore',['Restore','Geri yükle'],function(){restore(c)}],0,['delete',['Delete for good','Kalıcı olarak sil'],function(){gone(c)}]],r);
   var l=[['open',['Open','Aç'],function(){openIt(one||c[0])}]];
   if(one&&one.k!=='dir'&&k==='img')l.push(['image',['Set as wallpaper','Duvar kâğıdı yap'],function(){readKey(one.key).then(toWall)}]);
   if(one&&one.k==='dir'&&at!=='gallery')l.push(['openFolder',['Open in new window','Yeni pencerede aç'],function(){var t=one.key.slice(0,2)==='n:'?'l:'+one.key.slice(2):one.key;o.open('files',t)}]);
   l.push(0,['cut',['Cut','Kes'],function(){clip('cut')}],['copy',['Copy','Kopyala'],function(){clip('copy')}]);
   if(can()&&one)l.push(['rename',['Rename','Yeniden adlandır'],rename]);
   l.push(['download',['Save to this computer','Bu bilgisayara kaydet'],dl],['delete',['Delete','Sil'],del],0,['properties',['Properties','Özellikler'],props]);mn(l,r)}
  function placeMenu(r){if(at==='bin')return mn([['delete',['Empty the Recycle Bin','Geri Dönüşüm Kutusunu boşalt'],empty],['refresh',['Refresh','Yenile'],draw]],r);
   var l=[['gridView',['View','Görünüm'],function(){viewMenu(r)}],['sort',['Sort by','Sırala'],function(){sortMenu(r)}],['refresh',['Refresh','Yenile'],draw]];
   if(can()){l.push(0,['paste',['Paste','Yapıştır'],paste,0],0,['newfolder',['New folder','Yeni klasör'],newFolder],['newfile',['New text document','Yeni metin belgesi'],newText],['upload',['Upload files','Dosya yükle'],function(){$('.fx-file',b).click()}],['upload',['Upload a folder','Klasör yükle'],function(){$('.fx-dir',b).click()}])}
   l.push(0,['selectAll',['Select all','Tümünü seç'],function(){list().forEach(function(x){sel[x.key]=1});mark()}]);mn(l,r)}
  function viewMenu(r){mn([['tiles',['Large icons','Büyük simgeler'],function(){setView('g')},view==='g'],['gridView',['Tiles','Döşemeler'],function(){setView('t')},view==='t'],['details',['Details','Ayrıntılar'],function(){setView('d')},view==='d'],0,['details',['Details pane','Ayrıntılar bölmesi'],function(){pane=!pane;o.put('fxp',pane?'1':'0');b.classList.toggle('pane',pane);stats()},pane]],r)}
  function sortMenu(r){mn([['sortName',['Name','Ad'],function(){setSort('n')},sortK==='n'],['clock',['Date modified','Değiştirme tarihi'],function(){setSort('m')},sortK==='m'],['document',['Type','Tür'],function(){setSort('t')},sortK==='t'],['storage',['Size','Boyut'],function(){setSort('s')},sortK==='s'],0,['up',['Ascending','Artan'],function(){asc=true;setSort(sortK);asc=true},asc],['down',['Descending','Azalan'],function(){asc=false;o.put('fxa','0');items=sorted(items);main.innerHTML=listHTML(filter(items));lazy();stats()},!asc]],r)}
  function newMenu(r){mn([['newfolder',['Folder','Klasör'],newFolder],['newfile',['Text document','Metin belgesi'],newText]],r)}
  function rectOf(e){return{left:e.clientX,top:e.clientY,right:e.clientX,bottom:e.clientY,width:0,height:0}}
  function rectEl(x){var q=x.getBoundingClientRect();return{left:q.left,top:q.top,right:q.right,bottom:q.bottom,width:q.width,height:q.height}}
  function menuAt(e){var it=e.target.closest('.fx-it');if(it){var i=+it.dataset.i,l2=list();if(!sel[l2[i].key])pick(i);itemMenu(rectOf(e))}else if(e.target.closest('.fx-main')){sel={};mark();placeMenu(rectOf(e))}}
  /* ---- the events */
  b.addEventListener('contextmenu',function(e){if(e.target.closest('input,textarea,[contenteditable=true],iframe,video,audio'))return;if(!e.target.closest('.fx-main'))return;e.preventDefault();e.stopPropagation();if(touch()&&e.pointerType!=='mouse'&&!e.button)return;menuAt(e)});
  var lp=null,lpd=null,longHit=false;main.addEventListener('pointerdown',function(e){if(e.pointerType==='mouse')return;lpd=[e.clientX,e.clientY];longHit=false;clearTimeout(lp);lp=setTimeout(function(){lp=null;longHit=true;if(navigator.vibrate)try{navigator.vibrate(12)}catch(x){}menuAt(e)},500)});
  main.addEventListener('pointermove',function(e){if(lp&&lpd&&Math.abs(e.clientX-lpd[0])+Math.abs(e.clientY-lpd[1])>10){clearTimeout(lp);lp=null}});
  ['pointerup','pointercancel'].forEach(function(t){main.addEventListener(t,function(){clearTimeout(lp);lp=null})});
  on(main,'.fx-it','click',function(t,e){if(longHit){longHit=false;return}var i=+t.dataset.i;if(touch()&&!b.classList.contains('selm')&&!e.ctrlKey&&!e.shiftKey){return openIt(list()[i])}pick(i,e)});
  on(main,'.fx-it','dblclick',function(t){if(!touch())openIt(list()[+t.dataset.i])});
  main.addEventListener('click',function(e){if(longHit){longHit=false;return}if(!e.target.closest('.fx-it,[data-g],[data-s],button')){sel={};mark()}});
  on(b,'[data-g]','click',function(x){var t=x.dataset.g;if(t==='+')return connect(function(){draw();bump()});go(t)});
  on(main,'[data-s]','click',function(x){setSort(x.dataset.s)});
  on(b,'[data-n]','click',function(x){var n=x.dataset.n;if(n==='back'&&back.length){fwd.push(at);at=w.at=back.pop();draw()}else if(n==='fwd'&&fwd.length){back.push(at);at=w.at=fwd.pop();draw()}else if(n==='up')upOf(at).then(go);else draw()});
  on(b,'.fx-cmd [data-c]','click',function(x,e){var c=x.dataset.c,r=rectEl(x);if(c==='new')newMenu(r);else if(c==='up')$('.fx-file',b).click();else if(c==='cut'||c==='copy')clip(c);else if(c==='paste')paste();else if(c==='ren')rename();else if(c==='dl')dl();else if(c==='del')del();else if(c==='sort')sortMenu(r);else if(c==='view')viewMenu(r);else if(c==='pane'){pane=!pane;o.put('fxp',pane?'1':'0');b.classList.toggle('pane',pane);stats()}});
  $('.fx-file',b).onchange=function(){put(this.files);this.value=''};$('.fx-dir',b).onchange=function(){put(this.files);this.value=''};
  q.addEventListener('input',function(){if(at==='pc')return;sel={};main.innerHTML=(at==='home'?'':'')+listHTML(filter(items));lazy();stats()});q.addEventListener('keydown',function(e){e.stopPropagation()});
  b.addEventListener('dragover',function(e){if(!can())return;if([].indexOf.call(e.dataTransfer.types||[],'Files')<0)return;e.preventDefault();b.classList.add('drop')});
  b.addEventListener('dragleave',function(e){if(!b.contains(e.relatedTarget))b.classList.remove('drop')});
  b.addEventListener('drop',function(e){b.classList.remove('drop');if(!can())return;e.preventDefault();put(e.dataTransfer.files)});
  b.addEventListener('paste',function(e){if(!can()||e.target.closest('input,textarea,[contenteditable=true]'))return;var f=e.clipboardData&&e.clipboardData.files;if(f&&f.length){e.preventDefault();put(f)}});
  main.addEventListener('keydown',function(e){var k=e.key,c=e.ctrlKey||e.metaKey,l=list();if(k==='Delete')del();else if(k==='F2')rename();else if(k==='Enter'){var x=chosen()[0];if(x)openIt(x)}else if(k==='Backspace'||e.altKey&&k==='ArrowLeft'){e.preventDefault();if(back.length){fwd.push(at);at=w.at=back.pop();draw()}}
   else if(c&&k==='a'){e.preventDefault();l.forEach(function(x){sel[x.key]=1});mark()}else if(c&&k==='c')clip('copy');else if(c&&k==='x')clip('cut');else if(c&&k==='v')paste();
   else if(/^Arrow(Up|Down|Left|Right)$/.test(k)&&l.length){e.preventDefault();var cols=view==='d'?1:Math.max(1,Math.floor(main.clientWidth/($('.fx-it',main)||{offsetWidth:100}).offsetWidth));var d={ArrowUp:-cols,ArrowDown:cols,ArrowLeft:-1,ArrowRight:1}[k];pick(Math.max(0,Math.min(l.length-1,(last<0?0:last+d))),e.shiftKey?e:null)}});
  function onEx(){if(b.isConnected)draw()}EXPS.push(onEx);w.off.push(function(){EXPS=EXPS.filter(function(f){return f!==onEx})});
  draw()}}}
function placeName(at){if(at==='home')return L('Home','Giriş');if(at==='gallery')return L('Gallery','Galeri');if(at==='pc')return o.name('pc');if(at==='bin')return o.name('bin');
 if(at[0]==='l'){var id=at.slice(2);return id==='home'?L('This browser (C:)','Bu tarayıcı (C:)'):topName(id)||NAMES[id]||L('Folder','Klasör')}
 var s=split(at),m=mount(s.mid);return s.path==='/'?m?m.n:'?':s.path.replace(/\/+$/,'').split('/').pop()}
var NAMES={};N.all&&seed().then(N.all).then(function(l){(l||[]).forEach(function(n){if(n.k==='dir')NAMES[n.id]=n.n})}).catch(function(){});
var _put=N.put;N.put=function(n){if(n&&n.k==='dir')NAMES[n.id]=n.n;return _put(n)};

/* connecting a place: a folder of this computer, or WebDAV */
function connect(done){var fsa=!!window.showDirectoryPicker,w=o.open('fconnect');if(w)w.done=done}
A.fconnect={size:[520,470],quiet:true,title:function(){return L('Connect storage','Depolama bağla')},icon:function(){return'files'},draw:function(b,a,w){var fsa=!!window.showDirectoryPicker;b.classList.add('fxc');
 b.innerHTML='<div class="fxc-in"><button class="fxc-o" data-k="f"'+(fsa?'':' disabled')+'>'+ic('drive',40)+'<span><b>'+L('A folder of this computer','Bu bilgisayardan bir klasör')+'</b><small>'+(fsa?L('Its files open and are saved right there','Dosyaları orada açılır ve oraya kaydedilir'):L('Chrome or Edge on a computer can do this','Bunu bilgisayardaki Chrome ya da Edge yapabiliyor'))+'</small></span></button>'+
  '<div class="fxc-o dav">'+ic('drive2',40)+'<span><b>'+L('A WebDAV drive','Bir WebDAV sürücüsü')+'</b><small>Nextcloud, ownCloud, NAS, Koofr</small><input data-f="n" placeholder="'+L('Name','Ad')+'"><input data-f="url" type="url" placeholder="https://cloud.example.com/remote.php/dav/files/me/"><input data-f="user" autocomplete="username" placeholder="'+L('User name','Kullanıcı adı')+'"><input data-f="pass" type="password" autocomplete="current-password" placeholder="'+L('Password or app password','Parola ya da uygulama parolası')+'"><small class="fxc-st">'+L('Kept in this browser only.','Yalnızca bu tarayıcıda tutulur.')+'</small><button class="fxb pri" data-k="d">'+g('link')+'<span>'+L('Connect','Bağlan')+'</span></button></span></div>'+
  (MOUNTS.length?'<h4>'+L('Connected','Bağlı')+'</h4>'+MOUNTS.map(function(m){return'<div class="fxc-m">'+g(m.k==='f'?'storage':'cloud')+'<b>'+esc(m.n)+'</b><button data-rm="'+esc(m.id)+'">'+L('Disconnect','Bağlantıyı kes')+'</button></div>'}).join(''):'')+'</div>';
 var st=$('.fxc-st',b);function fin(){if(w.done)w.done();bump();o.close(w)}
 on(b,'[data-k]','click',function(x){if(x.dataset.k==='f'){window.showDirectoryPicker({mode:'readwrite'}).then(function(h){var m={id:uid(),k:'f',n:h.name,h:h};return M.put(m).then(function(){MOUNTS.push(m);fin()})}).catch(function(e){if(e&&e.name!=='AbortError')st.textContent=e.message})}
  else{var v={};$$('[data-f]',b).forEach(function(i){v[i.dataset.f]=i.value.trim()});if(!/^https:\/\//.test(v.url)){st.textContent=L('The address starts with https://','Adres https:// ile başlar');return}
   var m={id:uid(),k:'d',n:v.n||new URL(v.url).hostname,url:v.url,user:v.user,pass:v.pass};st.textContent=L('Connecting…','Bağlanıyor…');MOUNTS.push(m);
   PV.d.list('d:'+m.id+':/').then(function(){return M.put(m).then(fin)},function(e){MOUNTS=MOUNTS.filter(function(x){return x!==m});st.textContent=L('No answer from it: ','Yanıt gelmedi: ')+(e.message||e)+'. '+L('The server must allow this site (CORS).','Sunucu bu siteye izin vermeli (CORS).')})}});
 on(b,'[data-rm]','click',function(x){var id=x.dataset.rm;M.del(id).then(function(){MOUNTS=MOUNTS.filter(function(m){return m.id!==id});o.draw(w);bump()})});
 $$('input',b).forEach(function(i){i.addEventListener('keydown',function(e){e.stopPropagation()})})}};

A.files=explorer('home');A.pc=explorer('pc');A.bin=explorer('bin');A.files.many=true;A.pc.many=true;
/* pictures that the old pretend disk gave by name ("@w11a") still open in Photos, as before */

/* ======================================================= the session: the windows come back as they were */
var SK='session';
function snap(){try{var l=o.wins().filter(function(w){return w.id!=='fconnect'&&w.id!=='hi'}).sort(function(a,b){return a.z-b.z}).map(function(w){var a=w.id==='files'||w.id==='pc'||w.id==='bin'?w.at||w.arg:w.arg;
  return{id:w.id,a:typeof a==='string'||typeof a==='number'?a:null,x:Math.round(w.x),y:Math.round(w.y),w:Math.round(w.w),h:Math.round(w.h),max:!!w.max,min:!!w.min,old:w.old||null}});o.put(SK,JSON.stringify({t:Date.now(),l:l,look:S.look}))}catch(e){}}
var hello=o.hello;o.hello=function(){var s=o.jget(SK,null),ok=false;
 if(s&&s.l&&s.l.length&&!new URLSearchParams(location.search).get('open')){var ar=o.area();s.l.forEach(function(x){if(!A[x.id]&&!o.AP[x.id])return;try{var w=o.open(x.id,x.a===null?undefined:x.a,{x:Math.max(0,Math.min(x.x,ar.w-80)),y:Math.max(0,Math.min(x.y,ar.h-40)),w:Math.min(x.w,ar.w),h:Math.min(x.h,ar.h),max:x.max});if(w){if((x.id==='files'||x.id==='pc'||x.id==='bin')&&typeof x.a==='string'&&x.a!==w.at){w.at=x.a;o.draw(w)}if(x.old)w.old=x.old;ok=true;if(x.min&&o.DO.cmin)o.DO.cmin(w.key)}}catch(e){}})}
 if(!ok)hello();setInterval(snap,2000)};
addEventListener('pagehide',snap);D.addEventListener('visibilitychange',function(){if(D.hidden)snap()});

/* ======================================================= the phone's keyboard lies over the windows */
var base={w:innerWidth,h:innerHeight},pinned=false;
function editing(){var a=D.activeElement;return!!a&&(a.tagName==='INPUT'||a.tagName==='TEXTAREA'||a.isContentEditable||a.tagName==='IFRAME')}
addEventListener('resize',function(){var os=$('#os');if(!os)return;
 if(innerWidth===base.w&&innerHeight<base.h-90&&(editing()||touch())){if(!pinned){pinned=true;os.style.height=base.h+'px';os.style.bottom='auto';H.classList.add('kbd')}return}
 if(pinned){pinned=false;os.style.height='';os.style.bottom='';H.classList.remove('kbd')}
 base={w:innerWidth,h:innerHeight}},true);
if(window.visualViewport)visualViewport.addEventListener('resize',function(){if(pinned&&visualViewport.height>=base.h-40){var os=$('#os');pinned=false;os.style.height='';os.style.bottom='';H.classList.remove('kbd')}});

/* ======================================================= keys of a computer */
addEventListener('keydown',function(e){if(e.ctrlKey&&e.shiftKey&&(e.key==='Escape'||e.key==='Esc')){e.preventDefault();o.open('taskmgr')}
 else if(e.metaKey&&!e.ctrlKey&&e.key.toLowerCase()==='e'){e.preventDefault();o.open('files')}});
})();
