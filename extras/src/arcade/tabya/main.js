/* Redoubt: fingers, keys, pad and the clock. */
const cv=$('#cv');STAGE.init(cv);
function applyOpt(){A.O.sound=OPT.sound;A.O.music=OPT.music;A.set();STAGE.lite=!!OPT.lite;STAGE.speed=OPT.speed;STAGE.V.shake=!!OPT.shake}
/* letters stand on whole pixels of the glass */
function letters(){const d=devicePixelRatio||1,w=Math.min(innerWidth,innerHeight);const want=w>=600?16:w<350?13.4:14.67;let k=Math.max(1,Math.round(want*d/11));if(d<1.4)k=1.5;document.documentElement.style.setProperty('--fs',(11*k/d).toFixed(3)+'px')}
letters();applyOpt();
let dn=null;cv.addEventListener('pointerdown',e=>{e.preventDefault();A.init();dn={x:e.clientX,y:e.clientY,id:e.pointerId}});cv.addEventListener('pointerup',e=>{if(!dn||dn.id!==e.pointerId)return;const d=Math.hypot(e.clientX-dn.x,e.clientY-dn.y);dn=null;if(d<26&&BATTLE.on){STAGE.V.cur=-1;BATTLE.tapCell(e.clientX,e.clientY)}});cv.addEventListener('pointercancel',()=>dn=null);cv.addEventListener('contextmenu',e=>e.preventDefault());
addEventListener('pointerdown',()=>A.init(),true);
/* a mouse shows what it is over */
cv.addEventListener('pointermove',e=>{if(e.pointerType==='mouse'&&BATTLE.on&&!STAGE.busy)STAGE.V.cur=STAGE.pick(e.clientX,e.clientY)});cv.addEventListener('pointerleave',()=>STAGE.V.cur=-1);
const goBack=()=>{const a=$('#ask');if(!a.hidden){const b=[...a.querySelectorAll('[data-n]')][0];if(b)b.click();return}if(BATTLE.on&&!$('#game').hidden){if(!BATTLE.key('back'))BATTLE.pause();return}SCREENS.back()};
const KEYS={ArrowUp:'up',ArrowDown:'down',ArrowLeft:'left',ArrowRight:'right',Enter:'ok',Space:'ok',Tab:'next',Digit1:'1',Digit2:'2',Digit3:'3',Digit4:'4',KeyQ:'q',KeyW:'w',KeyR:'r',KeyU:'u',KeyZ:'z',KeyE:'e'};
addEventListener('keydown',e=>{A.init();if(e.target.tagName==='TEXTAREA')return;if(e.code==='Escape'||e.code==='Backspace'){e.preventDefault();goBack();return}const k=KEYS[e.code];if(!k)return;if(BATTLE.on&&!$('#game').hidden&&$('#ask').hidden){if(document.activeElement&&document.activeElement!==document.body)document.activeElement.blur();e.preventDefault();BATTLE.key(k)}});
/* pad: read only while one is there */
let pads=0,held={};addEventListener('gamepadconnected',()=>pads++);addEventListener('gamepaddisconnected',()=>pads=Math.max(0,pads-1));
function pad(){const g=[...navigator.getGamepads()].find(Boolean);if(!g)return;const b=i=>g.buttons[i]&&g.buttons[i].pressed,x=g.axes[0]||0,y=g.axes[1]||0;const m={up:b(12)||y<-.6,down:b(13)||y>.6,left:b(14)||x<-.6,right:b(15)||x>.6,ok:b(0),back:b(1),q:b(2),w:b(3),next:b(5),r:b(4),u:b(6),e:b(7),menu:b(9)};for(const k in m){if(m[k]&&!held[k]){if(k==='menu'||k==='back')goBack();else if(BATTLE.on&&$('#ask').hidden)BATTLE.key(k);else{const l=$$('#ask:not([hidden]) button,#page:not([hidden]) button').filter(q=>!q.disabled);const d=($('#ask').hidden?l:l.filter(q=>q.closest('#ask')));let i=d.indexOf(document.activeElement);if(k==='ok'&&i>=0)d[i].click();else if(k==='down'||k==='right')d[(i+1)%d.length]?.focus();else if(k==='up'||k==='left')d[(i-1+d.length)%d.length]?.focus()}}held[k]=m[k]}}
let rz=0;const resized=()=>{clearTimeout(rz);rz=setTimeout(()=>{letters();if(BATTLE.on&&!$('#game').hidden){BATTLE.fit()}else if(SCREENS.now==='title')SCREENS.title();else STAGE.resize({x:0,y:0,w:innerWidth,h:innerHeight})},80)};addEventListener('resize',resized);
document.addEventListener('visibilitychange',()=>{if(document.hidden){A.hold(true);if(!noSave){BATTLE.keep();saveBook();saveRun()}}else A.hold(false)});addEventListener('pagehide',()=>{if(!noSave){BATTLE.keep();saveBook();saveRun()}});
/* the clock: a still page is not drawn at all, a quiet board slowly */
let last=0,acc=0,fps=[];function loop(n){requestAnimationFrame(loop);const dt=Math.min(.05,(n-last)/1000||0);last=n;if(document.hidden)return;if(pads)pad();const page=!$('#page').hidden,covered=page&&SCREENS.now!=='title';if(covered)return;if(!$('#ask').hidden&&!STAGE.busy)return;acc+=dt;const quiet=STAGE.still;if(acc<(OPT.lite?(quiet?.12:.03):quiet?.032:0))return;const a=performance.now();STAGE.tick(acc);acc=0;STAGE.draw();fps.push(performance.now()-a);if(fps.length>240)fps.shift()}
SCREENS.title();requestAnimationFrame(loop);
