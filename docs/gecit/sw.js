/* One game kept on the phone, so that it opens without the internet. The build (docs/site/build.py) writes one of these beside every game, with the
   game's own files and what they hold; a new version fetches only the files that changed. Nothing is kept until somebody asks for it (shim.js). */
var N='pulse-app:gecit',V='45afe6fa5f',L={"../_guide.js":"9a84dfcb4f","../_lang.js":"077f0d4bc7","../_site/app.js":"4f1f2a36c8","../_site/icon.png":"2be593b705","../_site/icons/gecit.png":"3d89cb4d16","app-tr.webmanifest":"ce8e608482","app.webmanifest":"3f40be1a83","audio.js":"b10f36b62b","core.js":"0e91adc29f","engine.js":"09e3b7876d","face.js":"1e05afe317","guide.js":"9e9bf258f2","index.html":"436853bcc2","pages.js":"c927742f15","papers.js":"4bdd0d9e30","pix.js":"823d43c2fa","play.js":"db341c41ae","rules.js":"4df380b0a7","say.js":"80d49d8033","scene.js":"e7b85bd6c7","tale.js":"a507019409","ui.js":"8b13e8e7f4"};
var at=function(u){return new URL(u,self.registration.scope).href},key=function(u){return at(u)+'?h='+L[u]};
self.addEventListener('install',function(e){e.waitUntil(caches.open(N).then(function(c){var U=Object.keys(L),done=0,next=0,sum=U.length;
 var say=function(){return self.clients.matchAll({includeUncontrolled:true,type:'window'}).then(function(w){w.forEach(function(q){q.postMessage({app:'gecit',done:done,of:sum})})})};
 var one=function(){var u=U[next++];if(!u)return Promise.resolve();return c.match(key(u)).then(function(r){return r||fetch(at(u),{cache:'no-cache'}).then(function(a){if(!a.ok)throw Error(u+' '+a.status);return c.put(key(u),a)})}).then(function(){done++;if(done%4===0||done===sum)say();return one()})};
 return Promise.all([one(),one(),one(),one(),one(),one()])}).then(function(){return self.skipWaiting()}))});
self.addEventListener('activate',function(e){e.waitUntil(caches.open(N).then(function(c){var keep={};Object.keys(L).forEach(function(u){keep[key(u)]=1});
 return c.keys().then(function(k){return Promise.all(k.map(function(r){return keep[r.url]?0:c.delete(r)}))})}).then(function(){return self.clients.claim()}))});
var M={};Object.keys(L).forEach(function(u){M[at(u)]=u});
self.addEventListener('fetch',function(e){var q=e.request;if(q.method!=='GET')return;var u=new URL(q.url);if(u.origin!==location.origin)return;var p=u.origin+u.pathname;if(p.slice(-1)==='/')p+='index.html';var f=M[p];if(!f)return;
 e.respondWith(caches.open(N).then(function(c){return c.match(key(f))}).then(function(r){if(!r)return fetch(q);var g=q.headers.get('range');if(!g)return r;
  /* sounds and films are asked for in pieces */
  return r.arrayBuffer().then(function(b){var m=/bytes=(\d*)-(\d*)/.exec(g),s=m&&m[1]?+m[1]:0,t=m&&m[2]?Math.min(+m[2],b.byteLength-1):b.byteLength-1;return new Response(b.slice(s,t+1),{status:206,headers:{'Content-Type':r.headers.get('Content-Type')||'','Content-Range':'bytes '+s+'-'+t+'/'+b.byteLength,'Content-Length':t-s+1}})})}))});
