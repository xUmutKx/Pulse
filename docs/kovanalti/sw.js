/* One game kept on the phone, so that it opens without the internet. The build (docs/site/build.py) writes one of these beside every game, with the
   game's own files and what they hold; a new version fetches only the files that changed. Nothing is kept until somebody asks for it (shim.js). */
var N='pulse-app:kovanalti',V='a2bf7a9858',L={"../_guide.js":"9a84dfcb4f","../_lang.js":"077f0d4bc7","../_site/app.js":"4f1f2a36c8","../_site/icon.png":"2be593b705","../_site/icons/kovanalti.png":"36c713b92a","app-tr.webmanifest":"b95964a7e3","app.webmanifest":"cb735cb540","art.js":"b3ddfd4088","beasts.js":"dbb9957ef2","data.js":"aa3753d7e7","game.js":"70b9275c4d","guide.js":"a58df60eae","index.html":"9f30676e64","more.js":"0d2271699b","phys.js":"29c07b6479","story.js":"6c0721f2d3","ui.js":"6686a171c0","uikit.js":"eb1d2795a8","world.js":"2cff900a0e"};
var at=function(u){return new URL(u,self.registration.scope).href},key=function(u){return at(u)+'?h='+L[u]};
self.addEventListener('install',function(e){e.waitUntil(caches.open(N).then(function(c){var U=Object.keys(L),done=0,next=0,sum=U.length;
 var say=function(){return self.clients.matchAll({includeUncontrolled:true,type:'window'}).then(function(w){w.forEach(function(q){q.postMessage({app:'kovanalti',done:done,of:sum})})})};
 var one=function(){var u=U[next++];if(!u)return Promise.resolve();return c.match(key(u)).then(function(r){return r||fetch(at(u),{cache:'no-cache'}).then(function(a){if(!a.ok)throw Error(u+' '+a.status);return c.put(key(u),a)})}).then(function(){done++;if(done%4===0||done===sum)say();return one()})};
 return Promise.all([one(),one(),one(),one(),one(),one()])}).then(function(){return self.skipWaiting()}))});
self.addEventListener('activate',function(e){e.waitUntil(caches.open(N).then(function(c){var keep={};Object.keys(L).forEach(function(u){keep[key(u)]=1});
 return c.keys().then(function(k){return Promise.all(k.map(function(r){return keep[r.url]?0:c.delete(r)}))})}).then(function(){return self.clients.claim()}))});
var M={};Object.keys(L).forEach(function(u){M[at(u)]=u});
self.addEventListener('fetch',function(e){var q=e.request;if(q.method!=='GET')return;var u=new URL(q.url);if(u.origin!==location.origin)return;var p=u.origin+u.pathname;if(p.slice(-1)==='/')p+='index.html';var f=M[p];if(!f)return;
 e.respondWith(caches.open(N).then(function(c){return c.match(key(f))}).then(function(r){if(!r)return fetch(q);var g=q.headers.get('range');if(!g)return r;
  /* sounds and films are asked for in pieces */
  return r.arrayBuffer().then(function(b){var m=/bytes=(\d*)-(\d*)/.exec(g),s=m&&m[1]?+m[1]:0,t=m&&m[2]?Math.min(+m[2],b.byteLength-1):b.byteLength-1;return new Response(b.slice(s,t+1),{status:206,headers:{'Content-Type':r.headers.get('Content-Type')||'','Content-Range':'bytes '+s+'-'+t+'/'+b.byteLength,'Content-Length':t-s+1}})})}))});
