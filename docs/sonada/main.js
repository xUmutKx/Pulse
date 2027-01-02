'use strict';
/* Thumbs and keys, the menu, the loop. */
const stickL={id:null,x:0,y:0,dx:0,dy:0},stickR={id:null,x:0,y:0,dx:0,dy:0,t:0,moved:0},me={x:0,y:0,aim:null,fire:false,tap:false},keys=new Set(),mouse={x:0,y:0,down:false};
let paused=false;
const playing=()=>G&&!G.over&&!paused;
flat.addEventListener('pointerdown',e=>{if(!playing())return;e.preventDefault();if(e.pointerType==='mouse'){mouse.down=true;return}const s=e.clientX<W/2?stickL:stickR;if(s.id!==null)return;s.id=e.pointerId;flat.setPointerCapture(e.pointerId);s.x=e.clientX;s.y=e.clientY;s.dx=s.dy=0;s.moved=0;s.t=performance.now()});
addEventListener('pointermove',e=>{mouse.x=e.clientX;mouse.y=e.clientY;for(const s of[stickL,stickR])if(s.id===e.pointerId){let x=(e.clientX-s.x)/48,y=(e.clientY-s.y)/48;const l=hyp(x,y);if(l>1){x/=l;y/=l}s.dx=x;s.dy=y;if(l>.3)s.moved=1}});
const up=e=>{if(e.pointerType==='mouse')mouse.down=false;for(const s of[stickL,stickR])if(s.id===e.pointerId){if(s===stickR&&!s.moved&&performance.now()-s.t<300)me.tap=true;s.id=null;s.dx=s.dy=0}};
addEventListener('pointerup',up);addEventListener('pointercancel',up);
addEventListener('keydown',e=>{if(e.code==='Escape'||e.code==='KeyP'){pause(!paused);return}keys.add(e.code);if(playing()){if(e.code==='KeyH')useMed();const n=['Digit1','Digit2','Digit3','Digit4'].indexOf(e.code);if(n>=0)pickSlot(n)}});
addEventListener('keyup',e=>keys.delete(e.code));addEventListener('blur',()=>{keys.clear();mouse.down=false});
function hands(){const k=(a,b)=>keys.has(a)||keys.has(b)?1:0;let x=k('KeyD','ArrowRight')-k('KeyA','ArrowLeft'),y=k('KeyS','ArrowDown')-k('KeyW','ArrowUp');if(stickL.id!==null){x=stickL.dx;y=stickL.dy}me.x=x;me.y=y;
  if(stickR.id!==null&&hyp(stickR.dx,stickR.dy)>.35){me.aim=Math.atan2(stickR.dy,stickR.dx);me.fire=true}else if(mouse.down&&G){const m=G.tanks[ME];if(D.three&&S3){const p=S3.project(m.x,40,m.y);me.aim=p?Math.atan2((mouse.y-p[1])*1.25,mouse.x-p[0]):m.t}else me.aim=Math.atan2(mouse.y-((m.y-cam.y)*scale+H/2),mouse.x-((m.x-cam.x)*scale+W/2));me.fire=true}else{me.aim=null;me.fire=keys.has('Space')}}
/** The bag: the guns carried, the medicine kits, drawn anew only when they change. */
let bagWas='';
function bag(){const k=G.tanks[ME],now=k.sel+'|'+k.med+'|'+k.inv.map(w=>w.k+w.ammo).join()+(k.boost>0);if(now===bagWas)return;bagWas=now;
  $('bag').innerHTML=[0,1,2,3].map(i=>{const w=i?k.inv[i-1]:{k:'gun'};return`<button data-slot="${i}" aria-pressed="${k.sel===i}"${w?'':' disabled'}>${w?`<i style="color:${GUNS[w.k].c||'#fff'}">${GUNS[w.k].ic}</i><small>${i?w.ammo:'∞'}</small>`:''}</button>`}).join('')+`<button class="med" data-med="1"${k.med?'':' disabled'}><i>✚</i><small>${k.med}</small></button>`}
let last=performance.now();
function loop(now){const dt=Math.min(.05,(now-last)/1000);last=now;if(G){if(Online.role==='guest'){if(playing())hands();Online.guest(dt)}else{if(playing()){hands();step(dt,me)}Online.send(dt)}render();bag()}requestAnimationFrame(loop)}
function page(h){$('sheet').innerHTML=h;$('sheet').style.display=h?'flex':'none';$('hud').hidden=!!h||!G}
function start(){Online.leave();ME=0;newGame();shown()}
function shown(){paused=false;bagWas='';cam.x=G.tanks[ME].x;cam.y=G.tanks[ME].y;page('');beep(520,.15,.1)}
const MODES={flag:['⚑',['Flags','Bayrak'],['4 against 4. Take their flag home, three times.','4’e 4. Onların bayrağını üssüne getir, üç kez.']],royale:['☂',['Last One','Son Kalan'],['Parachute in, fill your bag, outlast the closing ring.','Paraşütle in, çantanı doldur, daralan çemberde sona kal.']],team:['⚔',['Team Fight','Takım Savaşı'],['4 against 4. First side to fifteen.','4’e 4. On beşe ilk ulaşan kazanır.']]};
function menu(){Online.leave();ME=0;G=null;page(`<div class="card"><h1>${t('Last Isle','Son Ada')}</h1><div class="modes">${Object.entries(MODES).map(([k,[ic,n,d]])=>`<button data-mode="${k}" aria-pressed="${D.mode===k}"><i>${ic}</i><b>${n[TR?1:0]}</b><small>${d[TR?1:0]}</small></button>`).join('')}</div>
  <div class="maps">${MAPS.map((m,i)=>`<button data-map="${i}" aria-pressed="${D.map===i}"><canvas width="96" height="96" data-pre="${i}"></canvas><b>${m.n[TR?1:0]}</b></button>`).join('')}</div>
  <div class="row"><button class="pill" data-man="1" aria-pressed="${!!D.man}">🏃 ${t('On foot','Yaya')}</button><button class="pill" data-man="0" aria-pressed="${!D.man}">🛡 Tank</button></div>
  <div class="row">${[t('Easy','Kolay'),t('Fair','Orta'),t('Hard','Zor')].map((s,i)=>`<button class="pill" data-level="${i}" aria-pressed="${D.level===i}">${s}</button>`).join('')}</div>
  <div class="row"><button class="pill" data-view="0" aria-pressed="${!D.three}">2D</button><button class="pill" data-view="1" aria-pressed="${!!D.three}">3D</button><button class="pill" data-snd="1" aria-pressed="${!!D.snd}">♪</button></div>
  <div class="row"><button class="go" data-go="1">${t('Start','Başla')}</button><button class="pill" data-look="1">🎨 ${t('Look','Görünüm')}</button><button class="pill" data-online="menu">🌐 Online</button></div>${location.pathname.includes('/ada/')?`<div class="row"><button class="pill" data-up="1">‹ 3 4 5</button></div>`:''}<p>🏆 ${D.wins}/${D.games} · ✸ ${D.kills}</p></div>`);
  document.querySelectorAll('[data-pre]').forEach(c=>{const m=MAPS[+c.dataset.pre],x=c.getContext('2d');gridOf(m).forEach((r,j)=>r.forEach((q,i)=>{x.fillStyle=q==='~'?m.water:q==='#'?m.wall:q==='x'?'#b9793a':q==='*'?m.bush:q==='B'?'#ffe14a':m.ground[0];x.fillRect(i*4,j*4,4,4)}))})}
function over(){if(!G||!G.over)return;const k=G.tanks[ME],w={win:G.over.team===k.team,place:k.place||1};page(`<div class="card"><h1 style="color:${w.win?'#ffe14a':'#ff7a6a'}">${w.win?t('You won!','Kazandın!'):t('Defeated','Yenildin')}</h1><p class="big">${G.mode==='royale'?'#'+w.place:G.score[0]+' : '+G.score[1]}</p><p>✸ ${k.kills} · ☠ ${k.deaths}</p><div class="row">${Online.role==='guest'?'':`<button class="go" data-${Online.role?'online="cast"':'go="1"'}>${t('Again','Bir daha')}</button>`}<button class="pill" data-menu="1">${t('Menu','Menü')}</button></div></div>`);beep(w.win?880:160,.4,.12,w.win?'square':'sawtooth')}
/* one's own look: colour (free-for-all only; teams keep their colour), hat, skin */
function look(){const HN=[t('Cap','Şapka'),t('Helmet','Miğfer'),t('Beret','Bere'),t('Crown','Taç'),t('Bandana','Bandana')];
  page(`<div class="card"><h1>${t('Look','Görünüm')}</h1><p>${t('Colour (when everyone is for themselves)','Renk (herkes kendi için oynarken)')}</p><div class="row">${[-1,...SWATCH.keys()].map(i=>`<button class="pill" data-lc="${i}" aria-pressed="${D.col===i}" style="min-width:42px;${i>=0?'background:'+SWATCH[i]+';color:#17131f':''}">${i<0?t('Any','Fark etmez'):'●'}</button>`).join('')}</div>
  <p>${t('Hat','Başlık')}</p><div class="row">${HN.map((n,i)=>`<button class="pill" data-lh="${i}" aria-pressed="${(D.hat|0)===i}">${n}</button>`).join('')}</div><p>${t('Skin','Ten')}</p><div class="row">${SKIN.map((c,i)=>`<button class="pill" data-ls="${i}" aria-pressed="${(D.skin|0)===i}" style="min-width:42px;background:${c}">&nbsp;</button>`).join('')}</div><div class="row"><button class="go" data-menu="1">${t('Done','Tamam')}</button></div></div>`);
}
function pause(on){if(!G||G.over)return;paused=on;if(Online.role){page(on?`<div class="card"><h1>${Net.show(Online.code)}</h1><div class="row"><button class="go" data-resume="1">${t('Carry on','Devam')}</button><button class="pill" data-menu="1">${t('Leave','Çık')}</button></div></div>`:'');return}page(on?`<div class="card"><h1>${t('Paused','Mola')}</h1><div class="row"><button class="go" data-resume="1">${t('Carry on','Devam')}</button><button class="pill" data-view="${D.three?0:1}">${D.three?'2D':'3D'}</button><button class="pill" data-menu="1">${t('Menu','Menü')}</button></div></div>`:'')}
document.addEventListener('visibilitychange',()=>{if(document.hidden&&playing())pause(true)});
document.addEventListener('click',e=>{const b=e.target.closest('button');if(!b)return;const d=b.dataset;
  if(d.slot){if(G)pickSlot(+d.slot);return}if(d.med){if(G)useMed();return}
  beep(600,.04,.05);
  if(d.online){Online.act(d.online);return}if(d.look){look();return}if(d.lc!==undefined||d.lh!==undefined||d.ls!==undefined){if(d.lc!==undefined)D.col=+d.lc;if(d.lh!==undefined)D.hat=+d.lh;if(d.ls!==undefined)D.skin=+d.ls;save();look();return}if(d.up){location.href='../index.html';return}
  if(b.id==='bPause'){pause(true);return}if(d.resume){paused=false;page('');return}
  if(d.mode){D.mode=d.mode}else if(d.man!==undefined){D.man=+d.man}else if(d.map){D.map=+d.map}else if(d.level){D.level=+d.level}else if(d.view!==undefined){D.three=+d.view;save();if(paused){pause(true);return}}else if(d.snd){D.snd^=1}else if(d.go){start();return}else if(d.menu){menu();return}else return;
  save();menu()});
/* a guest's choice of gun and use of a kit travel to the host, who has the say */
function pickSlot(n){const k=G.tanks[ME];if(n&&!k.inv[n-1])return;k.sel=n;k.in.sel=n}
function useMed(){if(Online.role==='guest')Online.meds++;else heal(G.tanks[ME])}
D.map=cl(D.map|0,0,MAPS.length-1);fit();menu();requestAnimationFrame(loop);
