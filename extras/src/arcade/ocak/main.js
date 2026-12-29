'use strict';
/* The Last Hearth: the thumb, the keys, the pad, and the beat that moves everything. */
let G=null,LED=null,paused=true,dead=0,scene=null,raf=0,lastF=0,slowN=0,tHud=0,tTally=0,tSave=0;
const cvs=$('c'),IN={x:0,y:0,id:null,ox:0,oy:0,k:{}};
const DPR=()=>Math.min(3,devicePixelRatio||1);
function fit(){VIEW.lite=!!OPT.lite||UI.slow;VIEW.size(cvs,DPR());if(G){G.vw=VIEW.w;G.vh=VIEW.h}if(scene){scene.vw=VIEW.w;scene.vh=VIEW.h}wake()}
/* ---- a night ---- */
const setOpt=()=>{VIEW.lite=!!OPT.lite||UI.slow;VIEW.shake=!!OPT.shake;VIEW.numbers=!!OPT.nums;AU.vol()};
function begin(o){sceneOn(false);G=Sim({...o,vw:VIEW.w,vh:VIEW.h});LED={by:{}};SV.run=null;enter()}
function enter(){VIEW.reset();VIEW.map(G.map);dead=0;UI.inrun=1;UI.last=[];UI.banning=0;hudMake();hudStep();close();AU.tune(G.map.mus,MAPL.indexOf(G.o.map)+3);tTally=tSave=0;paused=false;UI.sure='';shout(nm(G.map));wake()}
function resume(){const r=SV.run;if(!r)return;let g=null;try{g=Sim.load(r.d)}catch(e){}if(!g){store.set(KEY+'.oldrun',JSON.stringify(r));SV.run=null;save();toast(t('This night cannot be read any more.','Bu gece artık okunamıyor.'));go('title');return}sceneOn(false);G=g;G.vw=VIEW.w;G.vh=VIEW.h;LED=r.L;enter();if(!G.ask)pause()}
function keep(){if(G&&!G.over&&LED){tally(G,LED);SV.run={d:G.dump(),L:LED}}save()}
function close(){veil.hidden=true;veil.className='';veil.innerHTML='';UI.page=''}
function pause(){if(!G||G.over||!veil.hidden)return;paused=true;IN.x=IN.y=0;IN.id=null;stick(0);UI.sure='';go('pause');keep();AU.heat(0,0)}
function unpause(){if(G.ask){ask();return}close();paused=false;wake()}
function ask(){UI.banning=0;IN.id=null;stick(0);const k=G.ask.k;go(k);if(k==='cup')AU.play('mark')}
function answered(){AU.play('ui');if(G.ask){if(G.ask.k==='level'&&UI.page==='level')again();else ask()}else if(G.pend>0){/* the next level asks at once */G.step(0,0,0);if(G.ask)ask();else{close();wake()}}else{close();wake()}}
function finish(){paused=true;tally(G,LED);const l=checkGoals();UI.last=l;SV.run=null;save();hud.hidden=true;UI.inrun=0;go('end');if(l.length)AU.play('unlock')}
function home(){G=null;LED=null;UI.inrun=0;hud.hidden=true;AU.tune([1,76],2);AU.heat(0,0);go('title')}
/* ---- the picture behind the title: people round the last fire ---- */
function sceneOn(v){if(!v){if(scene){scene=null;if(!G)wake()}return}if(scene||!GFX.ok)return;scene=makeScene();wake()}
function makeScene(){const s=Sim({hero:SV.sel.h,map:'bozkir',len:20,have:{w:new Set(),c:new Set()},cupl:[],seed:5,vw:VIEW.w,vh:VIEW.h});s.w=[];s.lights=[];s.marks=[];VIEW.reset();VIEW.map(MAP.bozkir);return s}
function drawScene(dt){VIEW.camp(scene,dt)}
/* ---- the beat ---- */
const wake=()=>{if(!raf&&!document.hidden){lastF=0;raf=requestAnimationFrame(frame)}};
let STAT={n:0,ms:0,max:0,q:0};
function frame(now){raf=0;const dt=lastF?Math.min(.1,(now-lastF)/1000):.016;lastF=now;pad();
  if(G&&!paused&&veil.hidden){const T0=performance.now();let x=IN.x,y=IN.y;const k=IN.k;if(k.l||k.r||k.u||k.d){x=(k.r?1:0)-(k.l?1:0);y=(k.d?1:0)-(k.u?1:0);const m=Math.hypot(x,y)||1;x/=m;y/=m}
    if(!G.over){const n=dt>.036?2:1;for(let i=0;i<n&&!G.ask&&!G.over;i++)G.step(Math.min(.034,dt/n),x,y)}else dead+=dt;
    if(G.ev.length){for(const e of G.ev)hear(e);VIEW.events(G,G.ev);G.ev.length=0}
    VIEW.draw(G,dt,{nohero:G.over&&!G.win&&dead>.25});if(G.over&&!G.win&&dead-dt<=.25&&dead>.25)VIEW.burst(G.x,G.y-10,50,HEX(0xff9030),150,1.2,2.4,160);
    /* a phone that cannot follow for five seconds draws half as fine from then on */slowN=dt>.031?slowN+dt:Math.max(0,slowN-dt*2);if(slowN>5&&!UI.slow&&!OPT.lite){UI.slow=true;fit()}
    if((tHud-=dt)<=0){tHud=.12;hudStep();AU.heat(Math.min(1,G.foes.length/150),G.foes.some(f=>f.boss))}if((tTally-=dt)<=0){tTally=2;tally(G,LED);gave(checkGoals())}if((tSave-=dt)<=0){if(!G.over)keep();tSave=15}
    const ms=performance.now()-T0;STAT.n++;STAT.ms+=ms;STAT.max=Math.max(STAT.max,ms);STAT.q=GFX.quads;
    if(G.ask)ask();else if(G.over&&dead>(G.win?1.6:1.7)){finish();return}raf=requestAnimationFrame(frame);return}
  if(scene&&UI.page==='title'){/* thirty a second is enough here */sceneT+=dt;if(sceneT>.031){drawScene(sceneT);sceneT=0}raf=requestAnimationFrame(frame);return}
  if(padOn)raf=requestAnimationFrame(frame);else if(G&&!veil.hidden&&!G.over)VIEW.draw(G,0)}
let sceneT=0;
const CRY={boss:e=>nm(MON[e[1]]),dawn:()=>t('Dawn','Şafak'),ring:()=>t('Surrounded','Kuşatıldın'),secret:()=>t('A secret','Bir sır'),revive:()=>t('Once more','Bir kez daha')};
function hear(e){const k=e[0];if(k==='n')AU.play('die');else AU.play(k);if(CRY[k])shout(CRY[k](e),k);if((k==='hurt'&&e[1]>9||k==='boss'||k==='revive')&&OPT.shake&&navigator.vibrate)try{navigator.vibrate(k==='hurt'?18:60)}catch(x){}}
/* ---- thumb ---- */
const st=$('stick');function stick(v){st.hidden=!v}
cvs.addEventListener('pointerdown',e=>{AU.init();UI.keys=0;if(IN.id!=null||paused||!G)return;IN.id=e.pointerId;try{cvs.setPointerCapture(e.pointerId)}catch(x){}IN.ox=e.clientX;IN.oy=e.clientY;IN.x=IN.y=0;st.style.left=IN.ox+'px';st.style.top=IN.oy+'px';st.firstChild.style.transform='';stick(1)});
cvs.addEventListener('pointermove',e=>{if(e.pointerId!==IN.id)return;let dx=e.clientX-IN.ox,dy=e.clientY-IN.oy,m=Math.hypot(dx,dy);const R=46;if(m>R*1.5){/* the ring follows a thumb that runs away */const q=(m-R*1.5)/m;IN.ox+=dx*q;IN.oy+=dy*q;st.style.left=IN.ox+'px';st.style.top=IN.oy+'px';dx=e.clientX-IN.ox;dy=e.clientY-IN.oy;m=R*1.5}if(m<7){IN.x=IN.y=0}else{const v=Math.min(1,m/26);IN.x=dx/m*v;IN.y=dy/m*v}const c=Math.min(1,R/(m||1));st.firstChild.style.transform=`translate(${dx*c}px,${dy*c}px)`});
const up=e=>{if(e.pointerId===IN.id){IN.id=null;IN.x=IN.y=0;stick(0)}};cvs.addEventListener('pointerup',up);cvs.addEventListener('pointercancel',up);
/* ---- keys ---- */
const KEYS={KeyA:'l',ArrowLeft:'l',KeyD:'r',ArrowRight:'r',KeyW:'u',ArrowUp:'u',KeyS:'d',ArrowDown:'d'};
const back=()=>{if(!veil.hidden){const p=UI.page.split(':')[0];if(p==='pause')unpause();else if(p==='end')act('home');else if(p==='level'||p==='cup'||p==='chest')return;else{const b=veil.querySelector('header .sq');if(b)b.click()}}else if(G&&!G.over)pause()};
addEventListener('keydown',e=>{if(e.target.tagName==='TEXTAREA')return;AU.init();const k=KEYS[e.code];if(!veil.hidden){UI.keys=1;if(e.code.startsWith('Digit')){const b=veil.querySelectorAll('.pick')[+e.code[5]-1];if(b)b.click()}else if(k&&!e.code.startsWith('Key')||k&&!Guide.busy){move(k==='l'?-1:k==='r'?1:0,k==='u'?-1:k==='d'?1:0);e.preventDefault()}}else if(k){IN.k[k]=1;UI.keys=1;e.preventDefault()}if((e.code==='Escape'||e.code==='KeyP')&&!e.repeat&&!Guide.busy)back()});
addEventListener('keyup',e=>{const k=KEYS[e.code];if(k)IN.k[k]=0});addEventListener('blur',()=>{IN.k={}});
/* ---- pad ---- */
let padOn=false,pb={},pm=0;addEventListener('gamepadconnected',()=>{padOn=true;wake()});addEventListener('gamepaddisconnected',()=>{padOn=false});
function pad(){if(!padOn)return;const p=[...navigator.getGamepads()].find(q=>q);if(!p)return;const ax=p.axes[0]||0,ay=p.axes[1]||0,d=i=>p.buttons[i]&&p.buttons[i].pressed,x=(d(15)?1:0)-(d(14)?1:0)||(Math.abs(ax)>.25?ax:0),y=(d(13)?1:0)-(d(12)?1:0)||(Math.abs(ay)>.25?ay:0);const tap=i=>{const v=d(i),r=v&&!pb[i];pb[i]=v;return r};if(IN.id==null){IN.x=x;IN.y=y;const m=Math.hypot(x,y);if(m>1){IN.x/=m;IN.y/=m}}const a=tap(0),b=tap(1),s=tap(9);if(!veil.hidden){const n=performance.now();if((x||y)&&n>pm){pm=n+190;UI.keys=1;if(Math.abs(x)>Math.abs(y))move(Math.sign(x),0);else move(0,Math.sign(y))}if(!x&&!y)pm=0;if(a&&document.activeElement&&document.activeElement.click)document.activeElement.click()}if(b&&!veil.hidden||s)back()}
/* ---- buttons ---- */
function sure(k){if(UI.sure===k){UI.sure='';return true}UI.sure=k;again();return false}
function act(a){const[k,v,w]=a.split(':');if(k!=='refund'&&k!=='giveup'&&k!=='paste')UI.sure='';const s=SV.sel;switch(k){
  case'go':if(v==='title'&&UI.page==='title')return;go(v,w);break;case'resume':resume();return;case'hero':UI.hero=v;if(has('h',v)){s.h=v;save()}again();break;case'map':if(has('m',v)){s.m=v;delete SV.fresh['m'+v];save();again()}else AU.play('no');break;
  case'len':if(!s.endless)s.len=s.len===20?10:20;save();again();break;case'endless':s.endless=s.endless?0:1;save();again();break;case'hyper':s.hyper=s.hyper?0:1;save();again();break;case'curse':s.curse=(s.curse+1)%6;save();again();break;case'cups':s.cups=s.cups?0:1;save();again();break;
  case'start':case'retry':UI.hero='';AU.play('ui');begin(runOpts());return;case'daily':begin(daily());return;
  case'up':UI.up=v;again();break;case'buy':{const u=UPG.find(q=>q[0]===(UI.up||'mi')),n=SV.upg[u[0]]||0,c=upCost(u,n);if(n<u[5]&&SV.gold>=c){SV.gold-=c;SV.upg[u[0]]=n+1;save();AU.play('buy');again()}else AU.play('no');return}case'upoff':{const u=UI.up||'mi';if(SV.upgoff[u])delete SV.upgoff[u];else SV.upgoff[u]=1;save();again();break}case'refund':if(sure('refund')){refund();save();again()}break;
  case'foe':UI.foe=v;again();break;case'opt':OPT[v]=OPT[v]?0:1;saveOpt();setOpt();if(v==='lite')fit();AU.init();again();break;
  case'copy':{const e=$('sv');e.value=packSave();e.select();let ok=false;try{ok=document.execCommand('copy')}catch(x){}if(!ok&&navigator.clipboard)navigator.clipboard.writeText(e.value).catch(()=>{});$('svm').textContent=t('Copied','Kopyalandı');break}
  case'paste':{const x=$('sv').value,q=openSave(x);if(!q){$('svm').textContent=t('This is not a save of this game.','Bu, bu oyunun kaydı değil.');AU.play('no');return}if(!sure('paste')){$('sv').value=x;return}takeSave(q);toast(t('Loaded','Yüklendi'));go('title');break}
  case'pick':{const i=+v;if(G.ask&&G.ask.k==='level'&&UI.banning){G.choose('ban'+i);UI.banning=0;answered();return}G.choose(i);answered();return}case'reroll':case'skip':G.choose(k);answered();return;case'ban':UI.banning=UI.banning?0:1;again();break;
  case'chest':if(!UI.open){UI.spinEnd();AU.play('prize');return}G.choose(0);answered();return;
  case'pause':pause();break;case'back':unpause();break;case'pset':go('settings');break;case'leave':keep();home();break;case'giveup':if(sure('giveup')){close();paused=false;G.ask=null;G.pend=0;G.win?G.finish():(G.hp=0,G.finish());wake()}break;case'home':home();break}
  AU.play('ui')}
document.addEventListener('click',e=>{const b=e.target.closest('[data-a]');if(!b||b.disabled)return;AU.init();if(e.detail)UI.keys=0;act(b.dataset.a)});
/* ---- the page goes away and comes back ---- */
document.addEventListener('visibilitychange',()=>{if(document.hidden){if(G&&!G.over&&veil.hidden)pause();keep();AU.hold(true)}else{AU.hold(false);lastF=0;wake()}});
addEventListener('pagehide',keep);addEventListener('resize',fit);document.addEventListener('contextmenu',e=>e.preventDefault());document.addEventListener('gesturestart',e=>e.preventDefault());
cvs.addEventListener('webglcontextlost',e=>{e.preventDefault()});cvs.addEventListener('webglcontextrestored',()=>{GFX.start(cvs);VIEW.again();fit()});
(async()=>{let ok=false;try{ok=GFX.start(cvs)}catch(e){console.error(e)}try{await Promise.race([document.fonts.load('20px Hearth'),new Promise(r=>setTimeout(r,1200))])}catch(e){}setOpt();fit();if(!ok){veil.hidden=false;veil.innerHTML='<p class="card frame">'+t('This device cannot draw the night (no WebGL).','Bu cihaz geceyi çizemiyor (WebGL yok).')+'</p>';return}gave(checkGoals());home()})();
