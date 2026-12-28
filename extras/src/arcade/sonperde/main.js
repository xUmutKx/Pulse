/* Son Perde: fingers, keys and the clock. */
const cv=$('c'),stickEl=$('stick');stickEl.querySelector('img').src=SKIN.ring;stickEl.querySelector('i').style.backgroundImage='url('+SKIN.knob+')';for(const i of document.querySelectorAll('#cur i'))i.style.backgroundImage='url('+SKIN.cur+')';
let joy=null;const PAD={};
const live=()=>GAME.mode!=='title'&&!GAME.paused&&veil.hidden&&dlg.hidden;
cv.addEventListener('pointerdown',e=>{e.preventDefault();A.init();if(!live()||joy)return;if(e.clientX<innerWidth*(innerWidth>innerHeight?.46:.55)&&e.clientY>innerHeight*.2){joy={id:e.pointerId,x:e.clientX,y:e.clientY};stickEl.style.left=e.clientX+'px';stickEl.style.top=e.clientY+'px';stickEl.hidden=false;knob(0,0);try{cv.setPointerCapture(e.pointerId)}catch(_){}}});
const knob=(x,y)=>stickEl.querySelector('i').style.transform='translate('+x+'px,'+y+'px)';
cv.addEventListener('pointermove',e=>{if(!joy||joy.id!==e.pointerId)return;let dx=e.clientX-joy.x,dy=e.clientY-joy.y;const d=Math.hypot(dx,dy);if(d>46){/* the ring follows a thumb that wanders */const k=(d-46)/d;joy.x+=dx*k;joy.y+=dy*k;stickEl.style.left=joy.x+'px';stickEl.style.top=joy.y+'px';dx*=46/d;dy*=46/d}knob(dx,dy);IN.x=Math.abs(dx)<9?0:clamp(dx/34,-1,1);IN.y=Math.abs(dy)<22?0:clamp(dy/40,-1,1)});
const joyUp=e=>{if(joy&&joy.id===e.pointerId){joy=null;IN.x=IN.y=0;stickEl.hidden=true}};cv.addEventListener('pointerup',joyUp);cv.addEventListener('pointercancel',joyUp);
const held={};
$('hud').addEventListener('pointerdown',e=>{const b=e.target.closest('[data-b]');if(!b)return;e.preventDefault();A.init();const k=b.dataset.b;if(k==='pause'){if(live())UI.pause();return}if(!live())return;b.classList.add('dn');held[e.pointerId]=[k,b];if(k==='use'){GAME.use();return}IN.press(k);IN.hold[k]=1});
const letGo=e=>{const q=held[e.pointerId];if(!q)return;delete held[e.pointerId];q[1].classList.remove('dn');if(!Object.values(held).some(o=>o[0]===q[0]))IN.hold[q[0]]=0};addEventListener('pointerup',letGo);addEventListener('pointercancel',letGo);
for(const el of[cv,$('hud')])el.addEventListener('contextmenu',e=>e.preventDefault());
const KM={Space:'jump',KeyK:'b',KeyJ:'a',KeyL:'dodge',ShiftLeft:'dodge',ShiftRight:'dodge',KeyU:'s1',KeyI:'s2',KeyQ:'sip',KeyF:'lamp',KeyX:'a',KeyC:'b',KeyZ:'dodge'},DK={KeyA:[-1,0],ArrowLeft:[-1,0],KeyD:[1,0],ArrowRight:[1,0],KeyW:[0,-1],ArrowUp:[0,-1],KeyS:[0,1],ArrowDown:[0,1]};const keys={};
const aim=()=>{let x=0,y=0;for(const k in keys)if(keys[k]&&DK[k]){x+=DK[k][0];y+=DK[k][1]}IN.x=clamp(x,-1,1);IN.y=clamp(y,-1,1)};
function back(){if(!dlg.hidden){endTalk();return}if(!veil.hidden){if(UI.esc)UI.esc();return}if(GAME.mode!=='title'&&!GAME.paused)UI.pause()}
addEventListener('keydown',e=>{A.init();if(e.code==='Escape'){back();return}if(!dlg.hidden){if(['Space','Enter','KeyE','KeyJ'].includes(e.code)&&!e.repeat){e.preventDefault();advanceTalk()}return}if(!live())return;if(DK[e.code]){e.preventDefault();keys[e.code]=1;aim();return}if(e.repeat)return;if(e.code==='KeyE'||e.code==='Enter'){GAME.use();return}if(e.code==='KeyP'||e.code==='KeyM'||e.code==='Tab'){e.preventDefault();UI.pause();return}const k=KM[e.code];if(k){e.preventDefault();IN.press(k);IN.hold[k]=1}});
addEventListener('keyup',e=>{if(DK[e.code]){keys[e.code]=0;if(live())aim()}const k=KM[e.code];if(k)IN.hold[k]=0});
/* a gamepad, if there is one */
const GP={0:'jump',1:'dodge',2:'a',3:'b',4:'s1',5:'s2',6:'sip',7:'lamp'};
function pad(){const g=navigator.getGamepads&&[...navigator.getGamepads()].find(Boolean);if(!g)return;const x=Math.abs(g.axes[0])>.3?g.axes[0]:(g.buttons[15]?.pressed?1:0)-(g.buttons[14]?.pressed?1:0),y=Math.abs(g.axes[1])>.4?g.axes[1]:(g.buttons[13]?.pressed?1:0)-(g.buttons[12]?.pressed?1:0);const any=x||y;if(any||PAD.any){IN.x=x;IN.y=y}PAD.any=any;g.buttons.forEach((b,i)=>{if(b.pressed&&!PAD[i]){PAD[i]=1;if(!dlg.hidden){if(i===0)advanceTalk();return}if(i===9)return back();if(i===2&&GAME.near&&live()){GAME.use();return}if(GP[i]&&live()){IN.press(GP[i]);IN.hold[GP[i]]=1}}else if(!b.pressed&&PAD[i]){PAD[i]=0;if(GP[i])IN.hold[GP[i]]=0}})}
addEventListener('pagehide',()=>GAME.snap());document.addEventListener('visibilitychange',()=>{if(document.hidden){GAME.snap();A.hold(true);IN.clear();for(const k in keys)keys[k]=0;if(live())UI.pause()}else A.hold(false)});
addEventListener('blur',()=>{for(const k in keys)keys[k]=0;IN.clear()});
/* sharpness gives way before smoothness does */
let quality=1,slow=0,frames=0;
function resize(){const d=Math.min(2.2,devicePixelRatio||1),w=innerWidth*d,h=innerHeight*d;G.resize(Math.round(w),Math.round(h),quality*Math.min(1,1500/Math.max(w,h)));if(L&&GAME.mode!=='title')UI.place()}
addEventListener('resize',resize);
let snapT=5,last=0,acc=0,idle=0,mapT=0,raf=0;
function loop(now){raf=requestAnimationFrame(loop);const raw=Math.min(.25,(now-last)/1000||0);last=now;if(document.hidden||!G.ok||!L)return;A.sched();pad();const still=GAME.paused||!veil.hidden;idle+=raw;
 /* a still picture is drawn ten times a second, to spare the battery */
 if(still&&!$('cur').classList.contains('on')&&idle<.1)return;const dt=still?0:Math.min(.05,raw);idle=0;
 if(!still){acc+=dt;let n=0;while(acc>=1/120&&n<6){const s=Math.min(acc,1/60);beat(s);acc-=s;n++;if(GAME.mode==='title')IN.clear()}if(GAME.mode!=='title'){GAME.look();const h=V.h;for(let i=0;i<L.rooms.length;i++){const r=L.rooms[i];if(h.x/T>=r.X&&h.x/T<r.X+r.w&&h.y/T>r.Y&&h.y/T<=r.Y+r.h+1){if(!L.seen.has(i)){L.seen.add(i);snapT=1}break}}if((snapT-=dt)<0){snapT=5;GAME.snap()}if((mapT-=dt)<0){mapT=.25;drawMap($('map'))}}}
 D.frame(still?.1:dt);if(!still)UI.hud();
 if(!still&&raw<.2){frames++;if(raw>.021)slow++;if(frames>=150){if(slow>85&&quality>.55){quality-=.12;resize()}frames=slow=0}}}
G.onrestore=()=>{D.bake();if(L)D.stage()};
liteSets();loadSave();A.set('sound',!!OPT.sound);A.set('music',!!OPT.music);
if(G.init(cv))FONT_OK.then(()=>{D.bake();resize();UI.toTitle();requestAnimationFrame(loop)});
else{veil.hidden=false;veil.innerHTML='<div class="pan w1"><p>'+t('This phone’s web view has no WebGL 2.','Bu telefonun web görünümünde WebGL 2 yok.')+'</p></div>'}
