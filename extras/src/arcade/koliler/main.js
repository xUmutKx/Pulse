/* Every Box: keys, pads, coming and going. */
HUD.make();saveOpt();
const KEYS={};let padWas={},lastKey=0,moving=0;
const vec=()=>[(KEYS.ArrowRight||KEYS.KeyD?1:0)-(KEYS.ArrowLeft||KEYS.KeyA?1:0),(KEYS.ArrowDown||KEYS.KeyS?1:0)-(KEYS.ArrowUp||KEYS.KeyW?1:0)];
function run2(ts){const v=vec();if(!v[0]&&!v[1]||!P||paused()){moving=0;return}Cur.go(v[0],v[1],Math.min(40,ts-(moving||ts)));moving=ts;requestAnimationFrame(run2)}
function back(){if(Photo.on)Photo.stop(1);else if(Replay.on)Replay.stop(1);else if(Veil.name)Veil.esc();else if(HELD)HOLD.drop(1);else if(P&&P.kind!=='view')Pages.pause()}
addEventListener('keydown',e=>{A_.init();if(e.target.tagName==='TEXTAREA'&&e.key!=='Escape')return;if(e.key==='Escape'){e.preventDefault();back();return}
  if(Veil.name){if(['ArrowDown','ArrowRight'].includes(e.key)){e.preventDefault();focusOn(1)}else if(['ArrowUp','ArrowLeft'].includes(e.key)){e.preventDefault();focusOn(-1)}return}if(!P||HOLDING||P.kind==='view')return;
  if(/^Arrow|^Key[WASD]$/.test(e.code)){e.preventDefault();const f=!KEYS[e.code];KEYS[e.code]=1;if(f&&!moving)requestAnimationFrame(run2);return}if(e.repeat)return;
  if(e.code==='Space'||e.key==='Enter'){if(document.activeElement&&document.activeElement.tagName==='BUTTON')document.activeElement.blur();e.preventDefault();Cur.act()}else if(e.code==='KeyR'||e.code==='KeyE')Cur.use();else if(e.code==='KeyB')Cur.box();else if(e.code==='Tab'){e.preventDefault();HUD.go(e.shiftKey?-1:1)}else if(e.code==='KeyL')P.R&&P.light();else if(e.code==='KeyO'&&P.defs.length>1)Pages.over();else if(e.key==='+'||e.key==='-'){const d=devicePixelRatio||1;Cam.zoom(Cam.ts+(e.key==='+'?1:-1)/d,innerWidth/2,innerHeight/2,1);draw()}});
addEventListener('keyup',e=>{delete KEYS[e.code]});addEventListener('blur',()=>{for(const k in KEYS)delete KEYS[k]});
let padT=0,padOn=0;function pads(ts){const g=navigator.getGamepads&&[...navigator.getGamepads()].find(Boolean);if(!g||document.hidden){padOn=0;return}requestAnimationFrame(pads);const dt=Math.min(40,ts-(padT||ts));padT=ts;const hitP=(i,f)=>{const v=g.buttons[i]&&g.buttons[i].pressed;if(v&&!padWas[i])f();padWas[i]=v};let x=g.axes[0]||0,y=g.axes[1]||0;if(Math.hypot(x,y)<.22)x=y=0;
  if(Veil.name){hitP(12,()=>focusOn(-1));hitP(13,()=>focusOn(1));hitP(14,()=>focusOn(-1));hitP(15,()=>focusOn(1));hitP(0,()=>{const a=document.activeElement;if(a&&a.click&&$('#veil').contains(a))a.click();else focusOn(1)});hitP(1,back);hitP(9,back);return}if(!P||HOLDING||P.kind==='view')return;for(const[i,a,b]of[[12,0,-1],[13,0,1],[14,-1,0],[15,1,0]])if(g.buttons[i]&&g.buttons[i].pressed){x+=a;y+=b}
  Cur.go(x,y,dt);hitP(0,()=>Cur.act());hitP(2,()=>Cur.use());hitP(3,()=>Cur.box());hitP(1,()=>HELD?HOLD.drop(1):0);hitP(4,()=>HUD.go(-1));hitP(5,()=>HUD.go(1));hitP(8,()=>P.R&&P.light());hitP(9,back)}
addEventListener('gamepadconnected',()=>{if(!padOn){padOn=1;requestAnimationFrame(pads)}});
addEventListener('resize',sizeUp);addEventListener('orientationchange',()=>setTimeout(sizeUp,200));
document.addEventListener('visibilitychange',()=>{if(document.hidden){save(1);A_.hold(true)}else{A_.hold(false);draw()}});addEventListener('pagehide',()=>save(1));
{const m=Play.prototype.mark;Play.prototype.mark=function(s){m.call(this,s);if(this.kind==='home'&&!this.left&&this.bad&&!this.st.done)this.st.hinted=1}}
sizeUp();Pages.title();document.fonts&&document.fonts.load('24px Koliler').then(()=>draw(),()=>{});
