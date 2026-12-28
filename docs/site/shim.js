/* Put in front of every game's page by the site's build. All the games share one address here, so each gets a storage of its own: what a game writes
   goes under "pulse:<game>:", it sees only its own keys, and clear() empties only those. Nothing the site does ever removes a save. */
(function(){
var id=document.currentScript.getAttribute('data-game'),P='pulse:'+id+':',S;
try{S=window.localStorage;S.getItem('')}catch(e){S=null}
var mem={},base=S||{getItem:function(k){return k in mem?mem[k]:null},setItem:function(k,v){mem[k]=''+v},removeItem:function(k){delete mem[k]},key:function(i){return Object.keys(mem)[i]},get length(){return Object.keys(mem).length}};
function keys(){var r=[];for(var i=0;i<base.length;i++){var k=base.key(i);if(k&&k.indexOf(P)===0)r.push(k.slice(P.length))}return r}
var api={getItem:function(k){return base.getItem(P+k)},setItem:function(k,v){base.setItem(P+k,''+v)},removeItem:function(k){base.removeItem(P+k)},clear:function(){keys().forEach(function(k){base.removeItem(P+k)})},key:function(i){var k=keys()[i];return k===undefined?null:k}};
var box=new Proxy(api,{get:function(t,k){if(k==='length')return keys().length;if(k in t)return t[k];if(typeof k!=='string')return undefined;var v=base.getItem(P+k);return v===null?undefined:v},
 set:function(t,k,v){base.setItem(P+String(k),''+v);return true},deleteProperty:function(t,k){base.removeItem(P+String(k));return true},has:function(t,k){return k in t||base.getItem(P+String(k))!==null},
 ownKeys:function(){return keys()},getOwnPropertyDescriptor:function(t,k){var v=base.getItem(P+String(k));return v===null?undefined:{value:v,writable:true,enumerable:true,configurable:true}}});
try{Object.defineProperty(window,'localStorage',{value:box,configurable:true})}catch(e){}
/* the language chosen on the site is the one the game sees as the browser's */
try{var l=S&&S.getItem('pulse-site:lang');if(l){l=l==='tr'?'tr-TR':'en-US';Object.defineProperty(navigator,'language',{get:function(){return l},configurable:true});Object.defineProperty(navigator,'languages',{get:function(){return [l]},configurable:true})}}catch(e){}
/* the browser is asked not to throw the saves away when the disk is short */
try{navigator.storage&&navigator.storage.persist&&navigator.storage.persist().catch(function(){})}catch(e){}
})();
