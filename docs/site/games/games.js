/* The games' page: one game is chosen, its scene (and a short film of it) fills the screen, its cover is the big one in the row. Arrow keys, Enter and a game pad work as on a console. */
(function(){
var D=window.PULSE,G=D.games,$=function(s){return document.querySelector(s)},K='pulse-site:lang',st=null;try{st=localStorage.getItem(K)}catch(e){}
var tr=st==='tr',A='../_site/';
var T={find:['Search','Ara'],app:['The app','Uygulama'],app2:['The Pulse app','Pulse uygulaması'],play:['Play','Oyna'],get:['Install','İndir'],copy:['Copy link','Linki kopyala'],copied:['Copied','Kopyalandı'],all:['All the games','Bütün oyunlar'],none:['No game by that name.','Bu adda bir oyun yok.'],save:['No ads, no account. What you play is saved in this browser.','Reklam yok, hesap yok. Oyunların bu tarayıcıda kayıtlı kalır.'],priv:['Privacy','Gizlilik'],wip:['In the making','Yapım aşamasında'],fix:['Being repaired','Onarılıyor'],every:['All','Hepsi'],more:['Show all','Hepsini göster'],q:['Search '+(G.length+D.minis.length)+' games',(G.length+D.minis.length)+' oyunda ara'],mini:['Mini games','Mini oyunlar']};
var R={big:['Big games','Büyük oyunlar'],table:['Table games','Masa oyunları'],short:['Short games','Kısa oyunlar'],arcade:['Arcade','Atari salonu']};
var N={rpg:['Role playing','Rol yapma'],act:['Action','Aksiyon'],card:['Cards','Kart'],table:['Table','Masa'],strat:['Strategy','Strateji'],puz:['Puzzle','Bulmaca'],calm:['Calm','Sakin'],race:['Racing','Yarış']};
var t=function(p){return p[tr?1:0]},esc=function(s){return s.replace(/[&<>"]/g,function(c){return'&#'+c.charCodeAt(0)+';'})};
function cover(g){var s=g.v?(tr&&g.v[1]||g.v[0]):'';return'<span class="cv" style="--c:'+g.c+'">'+(s||g.s?'<img src="'+(s?'../'+s:A+'art/'+g.id+'-s.jpg')+'" alt="" loading="lazy" decoding="async">':'')+(s?'':'<span class="nm">'+esc(t(g.t))+'</span>')+(g.w?'<em>'+t(g.w===2?T.fix:T.wip)+'</em>':'')+'</span>'}
var F=G.filter(function(g){return g.g==='big'&&g.s}).slice(0,10);var phone=function(){return matchMedia('(max-width:760px)').matches},row='big',cur=null,sw={},film,quiet=matchMedia('(prefers-reduced-motion:reduce)').matches||(navigator.connection&&navigator.connection.saveData);
function layer(g){var B=$('#bg');B.querySelectorAll('.on').forEach(function(e){e.classList.remove('on')});B.querySelectorAll('video').forEach(function(v){v.remove()});clearTimeout(film);
 function img(src,cls,pos){var i=B.querySelector('[data-k="'+cls+g.id+(tr?1:0)+'"]');if(!i){i=new Image();i.dataset.k=cls+g.id+(tr?1:0);i.alt='';i.className=cls;i.src=src;if(pos)i.style.objectPosition=pos;B.appendChild(i);i.offsetWidth}i.classList.add('on')}
 if(g.s)img(A+'art/'+g.id+'.jpg','',g.p);else if(g.v){var c='../'+(tr&&g.v[1]||g.v[0]);img(c,'blur');img(c,'box')}
 if(g.f&&!quiet)film=setTimeout(function(){var v=document.createElement('video');v.muted=v.loop=v.playsInline=true;v.src=A+'clips/'+g.id+'.mp4';v.style.objectPosition=g.p||'';v.onplaying=function(){v.classList.add('on')};B.appendChild(v);v.play().catch(function(){v.remove()})},500)}
function pick(id,opt){var g=G.find(function(x){return x.id===id});if(!g)return;cur=g;opt=opt||{};row=g.g;var s=document.documentElement.style;s.setProperty('--c',g.c);s.setProperty('--c2',g.d2);
 ['#tag','#title','#line'].forEach(function(q){var e=$(q);e.style.animation='none';e.offsetWidth;e.style.animation=''});$('#tag').textContent=t(N[g.k]);$('#title').textContent=t(g.t);$('#line').textContent=t(g.d);$('#play').href='../'+g.u;$('#get').href='../'+g.u+'?get';$('#get').textContent=t(T.get);$('#copy').textContent=t(T.copy);layer(g);
 document.querySelectorAll('.row').forEach(function(r){r.classList.toggle('on',r.dataset.r===row)});document.querySelectorAll('#tabs a').forEach(function(a){a.classList.toggle('on',a.dataset.r===row)});
 document.querySelectorAll('.swiper-slide').forEach(function(e){e.classList.toggle('on',e.dataset.id===id)});
 [].forEach.call($('#dots').children,function(d,n){d.classList.toggle('on',F[n]===g)});
 var w=sw[row],i=G.filter(function(x){return x.g===row}).indexOf(g);if(w){w.update();if(!opt.still)w.slideTo(Math.max(0,i-(phone()?1:0)))}
 if(opt.up&&scrollY>40)scrollTo({top:0,behavior:'smooth'});if(!opt.first)try{history.replaceState(null,'','#'+id)}catch(e){}}
function build(){document.documentElement.lang=tr?'tr':'en';document.title=tr?'Pulse Oyunları: tarayıcıda oyna':'Pulse Games: play in the browser';
 document.querySelectorAll('[data-t]').forEach(function(e){e.textContent=t(T[e.dataset.t])});$('#lang').textContent=tr?'English':'Türkçe';$('#lang').lang=tr?'en':'tr';
 $('#tabs').innerHTML=Object.keys(R).map(function(r){return'<a href="#" data-r="'+r+'">'+t(R[r])+'</a>'}).join('')+'<a href="#mh">Mini</a>';
 $('#rows').innerHTML=Object.keys(R).map(function(r){return'<div class="row" data-r="'+r+'"><h2>'+t(R[r])+'</h2><div class="swiper"><div class="swiper-wrapper">'+G.filter(function(g){return g.g===r}).map(function(g,n){return'<a class="swiper-slide" style="--i:'+Math.min(n,9)+'" data-id="'+g.id+'" href="../'+g.u+'">'+cover(g)+'<b>'+esc(t(g.t))+'</b></a>'}).join('')+'</div></div></div>'}).join('');
 document.querySelectorAll('.row').forEach(function(r){if(!phone())sw[r.dataset.r]=new Swiper(r.querySelector('.swiper'),{slidesPerView:'auto',spaceBetween:20,threshold:6,observer:true,observeParents:true})});
 $('#q').placeholder=t(T.q);$('#q').setAttribute('aria-label',t(T.find));
 $('#chips').innerHTML='<button type="button" data-k="" class="on">'+t(T.every)+'</button>'+Object.keys(N).map(function(k){return'<button type="button" data-k="'+k+'">'+t(N[k])+'</button>'}).join('');
 $('#dots').innerHTML=F.map(function(){return'<i></i>'}).join('');$('#grid').innerHTML=G.map(function(g){return'<a href="../'+g.u+'" data-k="'+g.k+'" data-n="'+esc((g.t[0]+' '+g.t[1]+' '+g.id).toLowerCase())+'">'+cover(g)+'<b>'+esc(t(g.t))+'</b></a>'}).join('');
 $('#mh').textContent=t(T.mini);$('#minis').innerHTML=D.minis.map(function(m){return'<li data-n="'+esc(m[1].toLowerCase())+'"><a href="../mini/'+m[0]+'/">'+esc(m[1])+'</a></li>'}).join('');$('#more').textContent=t(T.more);filter()}
var kind='';function filter(){var q=$('#q').value.trim().toLowerCase(),n=0,m=0;document.querySelectorAll('#grid a').forEach(function(a){var y=(!kind||a.dataset.k===kind)&&(!q||a.dataset.n.indexOf(q)>=0);a.hidden=!y;n+=y});
 document.querySelectorAll('#minis li').forEach(function(a){var y=!kind&&(!q||a.dataset.n.indexOf(q)>=0);a.hidden=!y;m+=y});$('#grid').classList.toggle('idle',!q&&!kind);$('#minis').classList.toggle('cut',!q&&!open);$('#more').hidden=!!q||open||!!kind;$('#mh').hidden=!m;$('#none').hidden=n+m>0}
var open=false;$('#more').onclick=function(){open=true;filter()};$('#q').oninput=filter;
$('#chips').onclick=function(e){var b=e.target.closest('button');if(!b)return;kind=b.dataset.k;$('#chips').querySelectorAll('button').forEach(function(x){x.classList.toggle('on',x===b)});filter()};
$('#rows').onclick=function(e){var a=e.target.closest('.swiper-slide');if(!a||e.ctrlKey||e.metaKey||phone())return;if(cur&&a.dataset.id===cur.id)return;e.preventDefault();pick(a.dataset.id,{up:1,still:phone()})};
$('#tabs').onclick=function(e){var a=e.target.closest('[data-r]');if(!a)return;e.preventDefault();if(phone()){document.querySelector('.row[data-r="'+a.dataset.r+'"]').scrollIntoView({behavior:'smooth'});return}pick(G.find(function(g){return g.g===a.dataset.r}).id)};
$('#copy').onclick=function(){var u=new URL('../'+cur.u,location.href).href;(navigator.clipboard?navigator.clipboard.writeText(u):Promise.reject()).then(function(){$('#copy').textContent=t(T.copied)},function(){prompt(t(T.copy),u)})};
$('#lang').onclick=function(){tr=!tr;try{localStorage.setItem(K,tr?'tr':'en')}catch(e){}var id=cur.id;build();pick(id)};
function step(n){var L=G.filter(function(g){return g.g===row}),i=L.indexOf(cur)+n;if(L[i])pick(L[i].id)}function shelf(n){var k=Object.keys(R),i=k.indexOf(row)+n;if(k[i])pick(G.find(function(g){return g.g===k[i]}).id)}
addEventListener('keydown',function(e){if(e.target.tagName==='INPUT'||scrollY>innerHeight*.5)return;if(e.key==='ArrowRight')step(1);else if(e.key==='ArrowLeft')step(-1);else if(e.key==='Enter'&&(document.activeElement===document.body||!document.activeElement))$('#play').click();else return;e.preventDefault()});
var held={},pads=0;function pad(){var p=[].slice.call(navigator.getGamepads()).filter(Boolean)[0];if(p&&!document.hidden){var x=p.axes[0]||0,b=function(i){return p.buttons[i]&&p.buttons[i].pressed},n={l:b(14)||x<-.6,r:b(15)||x>.6,u:b(4),d:b(5),a:b(0)};for(var k in n)if(n[k]&&!held[k]){if(k==='l')step(-1);if(k==='r')step(1);if(k==='u')shelf(-1);if(k==='d')shelf(1);if(k==='a')$('#play').click()}held=n}if(pads)requestAnimationFrame(pad)}
addEventListener('gamepadconnected',function(){if(!pads++)pad()});addEventListener('gamepaddisconnected',function(){pads--});
/* upright, the picture on top is swiped from game to game, and moves on by itself until it is touched */
var X=null,auto=!quiet;function turn(n){var i=F.indexOf(cur);pick(F[(i+n+F.length)%F.length].id)}
$('.info').addEventListener('touchstart',function(e){X=[e.touches[0].clientX,e.touches[0].clientY];auto=false},{passive:true});$('.info').addEventListener('touchend',function(e){if(!X||!phone())return;var x=e.changedTouches[0].clientX-X[0],y=e.changedTouches[0].clientY-X[1];X=null;if(Math.abs(x)>40&&Math.abs(x)>Math.abs(y)*1.4)turn(x<0?1:-1)},{passive:true});
setInterval(function(){if(auto&&phone()&&!document.hidden&&scrollY<innerHeight*.3)turn(1)},8000);
var was=phone();addEventListener('resize',function(){if(phone()!==was){was=phone();var id=cur.id;for(var k in sw)sw[k].destroy(true,true);sw={};build();pick(id,{first:1})}});
build();var h=location.hash.slice(1);pick(G.some(function(g){return g.id===h})?h:G[0].id,{first:1});
})();
