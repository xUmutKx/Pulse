/* Lüfer: fingers, keys and the clock. */
const cv=$('c'),stick=$('stick');
const INPUT={x:0,y:0,reel:false,joy:null,keys:{},reelId:null,boost:false,boostId:null,clear(){this.x=this.y=0;this.reel=false;this.boost=false;this.joy=null;this.keys={};stick.hidden=true}};
const inDive=()=>SC&&!SC.quay&&SC.surface;
let downAt=null;
cv.addEventListener('pointerdown',e=>{e.preventDefault();A.init();if(!SC||SC.paused||!veil.hidden&&!veil.classList.contains('hub'))return;
  if(inDive()){if(!INPUT.joy&&(e.clientX<innerWidth*(innerWidth>innerHeight?.45:.6))&&e.clientY>innerHeight*.3){INPUT.joy={id:e.pointerId,x:e.clientX,y:e.clientY,t:performance.now(),moved:false};stick.style.left=e.clientX+'px';stick.style.top=e.clientY+'px';stick.hidden=false;stick.firstChild.style.transform='';try{cv.setPointerCapture(e.pointerId)}catch(_){}return}}
  downAt={id:e.pointerId,x:e.clientX,y:e.clientY}});
cv.addEventListener('pointermove',e=>{const j=INPUT.joy;if(!j||j.id!==e.pointerId)return;let dx=e.clientX-j.x,dy=e.clientY-j.y;const d=Math.hypot(dx,dy);if(d>10)j.moved=true;if(d>52){dx*=52/d;dy*=52/d}stick.firstChild.style.transform='translate('+dx+'px,'+dy+'px)';const k=d<8?0:1;INPUT.x=dx/52*k;INPUT.y=-dy/52*k});
const up=e=>{const j=INPUT.joy;if(j&&j.id===e.pointerId){INPUT.joy=null;INPUT.x=INPUT.y=0;stick.hidden=true;if(!j.moved&&performance.now()-j.t<260&&SC&&SC.tap&&e.type==='pointerup')SC.tap(j.x,j.y);return}
  if(downAt&&downAt.id===e.pointerId){const d=Math.hypot(e.clientX-downAt.x,e.clientY-downAt.y);downAt=null;if(d<24&&e.type==='pointerup'&&SC&&!SC.paused&&SC.tap)SC.tap(e.clientX,e.clientY)}};
cv.addEventListener('pointerup',up);cv.addEventListener('pointercancel',up);
hud.addEventListener('pointerdown',e=>{const b=e.target.closest('[data-h]');if(!b||!SC||SC.paused)return;e.preventDefault();A.init();const a=b.dataset.h;
  if(a==='pause'){pauseMenu();return}if(a==='closeup'){SC.close&&SC.close();return}
  if(!inDive())return;if(a==='fire'){if(SC.hook){INPUT.reel=true;INPUT.reelId=e.pointerId}else SC.fire()}else if(a==='net')SC.netThrow();else if(a==='photo')SC.photo();else if(a==='up')SC.surface();else if(a==='tip')SC.cycleTip();else if(a==='item')SC.useItem(b.dataset.i);else if(a==='boost'){INPUT.boost=true;INPUT.boostId=e.pointerId}});
const letGo=e=>{if(e.pointerId===INPUT.boostId){INPUT.boost=false;INPUT.boostId=null}if(e.pointerId===INPUT.reelId){INPUT.reel=false;INPUT.reelId=null}};
addEventListener('pointerup',letGo);addEventListener('pointercancel',letGo);
hud.addEventListener('contextmenu',e=>e.preventDefault());cv.addEventListener('contextmenu',e=>e.preventDefault());
const KEYS={KeyA:[-1,0],ArrowLeft:[-1,0],KeyD:[1,0],ArrowRight:[1,0],KeyW:[0,1],ArrowUp:[0,1],KeyS:[0,-1],ArrowDown:[0,-1]};
const keyMove=()=>{let x=0,y=0;for(const k in INPUT.keys)if(INPUT.keys[k]&&KEYS[k]){x+=KEYS[k][0];y+=KEYS[k][1]}INPUT.x=clamp(x,-1,1);INPUT.y=clamp(y,-1,1)};
addEventListener('keydown',e=>{A.init();if(!dlg.hidden){if(e.code==='Space'||e.code==='Enter'){e.preventDefault();advance()}else if(e.code==='Escape')skipTalk();return}
  if(e.code==='Escape'){if(SC&&SC.paused)resume();else if(SC)pauseMenu();return}
  if(!inDive()||SC.paused||!veil.hidden)return;if(KEYS[e.code]){e.preventDefault();INPUT.keys[e.code]=1;keyMove()}else if(e.repeat)return;else if(e.code==='Space'){e.preventDefault();if(SC.hook)INPUT.reel=true;else SC.fire()}else if(e.code==='KeyE')SC.netThrow();else if(e.code==='KeyQ')SC.photo();else if(e.code.startsWith('Shift'))INPUT.boost=true;else if(e.code==='Tab'){e.preventDefault();SC.cycleTip()}else if(e.code==='Digit1')SC.useItem('bait');else if(e.code==='Digit2')SC.useItem('flare');else if(e.code==='Digit3')SC.useItem('bottle')});
addEventListener('keyup',e=>{if(KEYS[e.code]){INPUT.keys[e.code]=0;keyMove()}if(e.code==='Space')INPUT.reel=false;if(e.code.startsWith('Shift'))INPUT.boost=false});
document.addEventListener('visibilitychange',()=>{if(document.hidden){A.hold(true);INPUT.clear();if(SC&&!SC.quay&&!SC.paused)pauseMenu()}else A.hold(false)});
addEventListener('blur',()=>INPUT.clear());
// whatever has happened is written when the game is left, and every so often
document.addEventListener('visibilitychange',()=>{if(document.hidden)save()});addEventListener('pagehide',save);setInterval(save,20000);
/* size: sharpness gives way if the phone cannot keep up */
let quality=1,slowFor=0,frames=0;
function resize(){const dpr=Math.min(2,devicePixelRatio||1);G.resize(Math.round(innerWidth*dpr),Math.round(innerHeight*dpr),quality*Math.min(1,1400/Math.max(innerWidth*dpr,innerHeight*dpr)));ov.width=Math.round(innerWidth*dpr);ov.height=Math.round(innerHeight*dpr)}
addEventListener('resize',resize);
let last=0,acc=0;
function loop(now){requestAnimationFrame(loop);const raw=(now-last)/1000||0;last=now;if(document.hidden||!G.ok||!SC)return;const dt=Math.min(.05,Math.max(0,raw));
  const calm=!SC.quay?SC.paused||!dlg.hidden:false;acc+=dt;
  /* a still screen is drawn slowly, to spare the battery */
  const lazy=SC.paused||(SC.quay&&!veil.hidden&&ui.page!=='hub'&&ui.page!=='title');if(lazy&&acc<.2)return;
  if(!calm)SC.update(lazy?acc:dt);acc=0;if(SC)SC.draw();
  if(!SC.quay&&!SC.paused&&raw<.3){frames++;if(raw>.024)slowFor++;if(frames>=120){if(slowFor>70&&quality>.6){quality-=.15;resize()}frames=slowFor=0}}}
G.onrestore=()=>{S=S||load();setScene(quayScene);if(S)hub();else title()};
A.muted=!OPT.sound;
if(G.init(cv)){resize();title();requestAnimationFrame(loop)}
else{veil.hidden=false;veil.className='mid';veil.innerHTML='<div class="card p"><p>'+t('This phone’s web view has no WebGL 2.','Bu telefonun web görünümünde WebGL 2 yok.')+'</p></div>'}
