/* The Pass: the screen, the fingers and the clock of the drawing. Everything is painted on one small canvas that is shown large. */
const cv=document.getElementById('cv'),X=cv.getContext('2d'),safeEl=document.getElementById('safe');
let W=195,H=422,Z=2,LAND_=false,SAFE={t:0,r:0,b:0,l:0},dirty=true,HOT=[],PRESS=null,NOW=0,FINE=0,scroll={y:0,max:0,v:0};
/** The page that is shown: {draw(),tick(dt),down,move,up,key,back} */
let PAGE=null;
function resize(){const d=window.devicePixelRatio||1,w=innerWidth,h=innerHeight,m=w>h?(h<500?h/195:Math.min(h/300,w/400)):(w<500?w/195:w/310),k=Math.max(1,Math.floor(m*d+.02));Z=k/d;W=Math.ceil(w/Z);H=Math.ceil(h/Z);cv.width=W;cv.height=H;cv.style.width=W*Z+'px';cv.style.height=H*Z+'px';LAND_=W>H;X.imageSmoothingEnabled=false;const s=getComputedStyle(safeEl),q=n=>Math.ceil((parseFloat(s['padding'+n])||0)/Z);SAFE={t:q('Top'),r:q('Right'),b:q('Bottom'),l:q('Left')};if(PAGE&&PAGE.fit)PAGE.fit();dirty=true}
addEventListener('resize',resize);
const show=p=>{HOT=[];PRESS=null;scroll={y:0,max:0,v:0};PAGE=p;if(p.fit)p.fit();if(p.enter)p.enter();dirty=true;closeText()};
const hot=(x,y,w,h,fn,o={})=>{HOT.push({x,y,w,h,fn,...o})};
const pressed=id=>PRESS&&PRESS.id===id&&PRESS.in;
/** A button of the world of the game: an enamel plate on two screws. */
function button(id,x,y,w,h,label,fn,o={}){const on=!o.off,dn=pressed(id),c=o.c||(o.go?'#6d251d':o.wood?'#5a4128':'#3a4744');plate(X,x,y+(dn?1:0),w,h,on?c:mixC(c,'#20201e',.6),{down:dn});const col=on?o.tc||'#eadfbd':'#8a8470',iy=y+(dn?1:0);
  if(w>40&&!o.plain){X.fillStyle='#00000055';for(const a of[3,w-5])X.fillRect(x+a,iy+(h>>1),2,2)}let lx=x+w/2,av=w-(o.icon?28:12);if(o.icon){const ic=icon(o.icon);X.globalAlpha=on?1:.45;X.drawImage(ic,label?x+5:x+(w-20)/2|0,iy+(h-18)/2|0);X.globalAlpha=1;lx=label?x+(w+22)/2:lx}
  if(label){const s=L(label),one=textW(s,1)<=av;const ls=one?[s]:wrap(s,av).slice(0,Math.max(1,(h-4)/9|0));const tot=ls.length*9-2,y0=iy+(h-tot)/2+(o.sub?-4:0);ls.forEach((q,i)=>txt(X,q,lx,y0+i*9,col,{a:.5,b:one,sh:'#00000066'}));if(o.sub)txt(X,fitT(L(o.sub),av),lx,y0+ls.length*9+1,on?'#c3b48c':'#77705c',{a:.5})}
  if(o.sel){X.strokeStyle='#d9a441';X.strokeRect(x+.5,iy+.5,w-1,h-1)}if(on)hot(x-(o.pad||0),y-(o.pad||0),w+2*(o.pad||0),h+2*(o.pad||0),()=>{A.play(o.snd||'tap');fn()},{id});else hot(x,y,w,h,()=>A.play('none'),{id:id+'x'})}
/* ---------- fingers ---------- */
let PT=null;const at=e=>({x:e.clientX/Z,y:e.clientY/Z});
const hit=(p)=>{for(let i=HOT.length-1;i>=0;i--){const b=HOT[i];if(p.x>=b.x&&p.x<b.x+b.w&&p.y>=b.y&&p.y<b.y+b.h)return b}return null};
cv.addEventListener('pointerdown',e=>{e.preventDefault();A.init();if(PT)return;const p=at(e);PT={id:e.pointerId,x0:p.x,y0:p.y,x:p.x,y:p.y,t:performance.now(),moved:0,sy:scroll.y};try{cv.setPointerCapture(e.pointerId)}catch(_){}
  if(PAGE.down&&PAGE.down(p,PT)){PT.own=1;dirty=true;return}const b=hit(p);if(b){PRESS={id:b.id,b,in:1};dirty=true}});
cv.addEventListener('pointermove',e=>{if(!PT||PT.id!==e.pointerId)return;const p=at(e);PT.dx=p.x-PT.x;PT.dy=p.y-PT.y;PT.x=p.x;PT.y=p.y;if(Math.hypot(p.x-PT.x0,p.y-PT.y0)>4)PT.moved=1;if(PT.own){PAGE.move&&PAGE.move(p,PT);dirty=true;return}
  if(scroll.max>0&&PT.moved){scroll.y=clamp(PT.sy-(p.y-PT.y0),0,scroll.max);PRESS=null;dirty=true;return}if(PRESS){const b=PRESS.b,i=p.x>=b.x-6&&p.x<b.x+b.w+6&&p.y>=b.y-6&&p.y<b.y+b.h+6;if(i!==!!PRESS.in){PRESS.in=i;dirty=true}}});
const lift=e=>{if(!PT||PT.id!==e.pointerId)return;const q=PT;PT=null;if(q.own){PAGE.up&&PAGE.up({x:q.x,y:q.y},q,e.type==='pointercancel');dirty=true;return}const b=PRESS;PRESS=null;dirty=true;if(b&&b.in&&e.type==='pointerup'&&b.b.fn)b.b.fn({x:q.x,y:q.y})};
cv.addEventListener('pointerup',lift);cv.addEventListener('pointercancel',lift);cv.addEventListener('contextmenu',e=>e.preventDefault());
cv.addEventListener('wheel',e=>{if(scroll.max>0){scroll.y=clamp(scroll.y+e.deltaY/Z,0,scroll.max);dirty=true}},{passive:true});
addEventListener('keydown',e=>{if(textOpen())return;A.init();if(PAGE&&PAGE.key&&PAGE.key(e.code,e)){e.preventDefault();dirty=true;return}
  // the keys walk over the buttons of a page
  if(['Tab','ArrowDown','ArrowUp','ArrowRight','ArrowLeft'].includes(e.code)&&!(PAGE&&PAGE.free)){e.preventDefault();step(e.code==='ArrowUp'||e.code==='ArrowLeft'||e.shiftKey?-1:1)}else if((e.code==='Enter'||e.code==='Space')&&FOCUS){const b=HOT.find(b=>b.id===FOCUS);if(b){e.preventDefault();b.fn({x:b.x+b.w/2,y:b.y+b.h/2});dirty=true}}});
let FOCUS=null;const step=d=>{const l=HOT.filter(b=>b.id&&!String(b.id).endsWith('x'));if(!l.length)return;let i=l.findIndex(b=>b.id===FOCUS);i=i<0?(d>0?0:l.length-1):(i+d+l.length)%l.length;FOCUS=l[i].id;const b=l[i];if(scroll.max&&(b.y<20||b.y+b.h>H-20))scroll.y=clamp(scroll.y+b.y-H/2,0,scroll.max);A.play('pick');dirty=true};
/* a gamepad moves a pointer of its own */
const PAD={x:0,y:0,on:0,b:{}};function padTick(dt){const g=navigator.getGamepads&&[...navigator.getGamepads()].find(g=>g&&g.connected);if(!g)return;const ax=Math.abs(g.axes[0])>.2?g.axes[0]:0,ay=Math.abs(g.axes[1])>.2?g.axes[1]:0,dx=(g.buttons[15]?.pressed?1:0)-(g.buttons[14]?.pressed?1:0),dy=(g.buttons[13]?.pressed?1:0)-(g.buttons[12]?.pressed?1:0),mx=ax+dx,my=ay+dy;if(mx||my){if(!PAD.on){PAD.on=1;PAD.x=W/2;PAD.y=H/2}PAD.x=clamp(PAD.x+mx*dt*130,2,W-3);PAD.y=clamp(PAD.y+my*dt*130,2,H-3);dirty=true;if(PAD.b[0])fire('pointermove')}
  const was=PAD.b,now={};for(const i of[0,1,2,3,5,9])now[i]=!!(g.buttons[i]&&g.buttons[i].pressed);PAD.b=now;if(now[0]&&!was[0])PAD.on=1,fire('pointerdown');if(!now[0]&&was[0])fire('pointerup');for(const[i,k]of[[1,'KeyQ'],[2,'KeyA'],[3,'KeyW'],[5,'KeyF'],[9,'Escape']])if(now[i]&&!was[i])dispatchEvent(new KeyboardEvent('keydown',{code:k}))}
const fire=ty=>cv.dispatchEvent(new PointerEvent(ty,{pointerId:77,clientX:PAD.x*Z,clientY:PAD.y*Z,bubbles:true,cancelable:true}));
/* ---------- a field for the save code: the only thing that is not painted ---------- */
let TBOX=null;const textOpen=()=>!!TBOX;function closeText(){if(TBOX){TBOX.remove();TBOX=null}}
function openText(val,ro){closeText();const a=document.createElement('textarea');a.value=val;a.readOnly=!!ro;a.spellcheck=false;a.id='tx';document.body.append(a);TBOX=a;if(!ro)a.focus();return a}
const placeText=(x,y,w,h)=>{if(TBOX)TBOX.style.cssText=`left:${x*Z}px;top:${y*Z}px;width:${w*Z}px;height:${h*Z}px`};
/* ---------- small words that come and go ---------- */
let NOTE=null;const toast=(s,ic)=>{NOTE={s:L(s),t:NOW,ic};dirty=true};
function drawToast(){if(!NOTE)return;const k=NOW-NOTE.t;if(k>2.8){NOTE=null;return}const w=Math.min(W-16,190),ls=wrap(NOTE.s,w-(NOTE.ic?34:14)),h=Math.max(NOTE.ic?24:0,ls.length*10+9),up_=PAGE.low?H-h-44-SAFE.t:0,y=Math.round(up_+SAFE.t+6-(k<.15?(1-k/.15)*30:k>2.6?(k-2.6)*150:0)),x=(W-w)/2|0;plate(X,x,y,w,h,'#4a3121');if(NOTE.ic)X.drawImage(icon(NOTE.ic),x+6,y+(h-18)/2|0);ls.forEach((q,i)=>txt(X,q,x+(NOTE.ic?30:w/2),y+5+i*10+(NOTE.ic&&ls.length<2?3:0),'#eadfbd',{a:NOTE.ic?0:.5}));dirty=true}
/* ---------- the loop: nothing is painted when nothing moves ---------- */
let last=0,acc=0,frameMs=0;const TICK=.0833;
function loop(ms){requestAnimationFrame(loop);const dt=Math.min(.1,(ms-last)/1000||0);last=ms;if(document.hidden||!PAGE)return;NOW+=dt;padTick(dt);if(PAGE.tick)PAGE.tick(dt);acc+=dt;if(acc>TICK){acc%=TICK;if(PAGE.live&&!(PAGE.still&&PAGE.still()))dirty=true}
  if(dirty){dirty=false;const t0=performance.now();HOT=[];X.globalAlpha=1;PAGE.draw();drawToast();if(FOCUS){const b=HOT.find(b=>b.id===FOCUS);if(b){X.strokeStyle='#f0d68a';X.strokeRect(b.x+.5,b.y+.5,b.w-1,b.h-1)}}if(PAD.on){X.drawImage(icon('give'),PAD.x-2,PAD.y-2)}frameMs=lerp(frameMs||1,performance.now()-t0,.1)}}
document.addEventListener('visibilitychange',()=>{A.hold(document.hidden);if(document.hidden&&PAGE&&PAGE.leave)PAGE.leave();dirty=true});
addEventListener('pagehide',()=>{if(PAGE&&PAGE.leave)PAGE.leave()});
