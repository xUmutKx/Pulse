/* A game controller for every game, and the arrow keys for those that had none. Laid into a page after _lang.js.
   A game is either walked through (p: the stick holds its keys down, the buttons are its keys) or pointed at (the stick moves a pointer, the cross jumps from one button to the next, A presses).
   Menus are always pointed at, also in a game that is walked through. What each button does in which game stands in MAPS; a game can say it itself: Pad.map({...}).
   A game that reads the controller on its own is left alone: navigator.getGamepads tells when it asks.
   MAPS, per folder name:  p 1 = walked through   w the keys of the stick: 'wasd' (also when not said), 'arrows', 'kit' (Kit.stick)   d 'arrows' = the cross sends arrow keys while no menu is open
     r right stick: 'kit' (Kit.look), 'drag' (a finger drawn over the picture), 'wasd'/'arrows' (held keys, to move the map), otherwise it scrolls or moves the pointer slowly
     b {button: 'Code|English|Türkçe'}; Code is a key (Space, KeyE), '#id' an element held down, '~#id' the same with the finger that looks round, M0/M2 a mouse button, K:name a button of Kit, W-/W+ the wheel
     g 1 = the pointer holds on by itself (a mallet, a rod)   k 1 = the arrow keys and Enter move the pointer too   z ()=>[[x,y,w,h]] places on a canvas the cross can jump to
     s what Start sends (Escape)   m a selector: a menu is open while it is seen   n 1 = the game reads the controller itself, only its menus are helped */
(()=>{'use strict';
const A={},MAPS=A.maps={};
const id=A.id=(()=>{const h=/^arc([a-z0-9]+)\./.exec(location.hostname);if(h)return h[1];const p=location.pathname.replace(/[^/]*$/,'').split('/').filter(Boolean);return p[p.length-1]||''})();
let M={};A.map=m=>{M={...M,...m,b:{...(M.b||{}),...(m.b||{})}};return A};
const tr=()=>window.Lang?Lang.now==='tr':/^tr/i.test(navigator.language||''),t=(e,r)=>tr()?r:e;
const kit=()=>{try{return Kit&&Kit.cfg?Kit:null}catch(e){return null}};
// ---------------------------------------------------------------- who reads the controller
const real=navigator.getGamepads?navigator.getGamepads.bind(navigator):()=>[];let asked=-1e9;
try{Object.defineProperty(navigator,'getGamepads',{value:()=>{asked=performance.now();return real()},configurable:true,writable:true})}catch(e){}
const theirs=()=>performance.now()-asked<1500;
// ---------------------------------------------------------------- keys
const KEY={Space:' ',ShiftLeft:'Shift',ControlLeft:'Control',Equal:'=',Minus:'-',BracketLeft:'[',BracketRight:']',Comma:',',Period:'.'},NUM={Space:32,Enter:13,Escape:27,Tab:9,ShiftLeft:16,ControlLeft:17,Backspace:8,ArrowLeft:37,ArrowUp:38,ArrowRight:39,ArrowDown:40};
const held=new Map();
function key(c,down,rep){const a=document.activeElement;if(down&&a&&a!==document.body&&/^(BUTTON|A|SUMMARY)$/.test(a.tagName))a.blur();
  const k=KEY[c]||(/^(Key|Digit)/.test(c)?c.slice(-1).toLowerCase():c),e=new KeyboardEvent(down?'keydown':'keyup',{code:c,key:k,repeat:!!rep,bubbles:true,cancelable:true,composed:true}),n=NUM[c]||c.slice(-1).charCodeAt(0);
  try{Object.defineProperty(e,'keyCode',{get:()=>n});Object.defineProperty(e,'which',{get:()=>n})}catch(x){}(document.body||document).dispatchEvent(e)}
const hold=(c,on)=>{if(on&&!held.has(c)){held.set(c,performance.now()+320);key(c,1)}else if(!on&&held.delete(c))key(c,0)};
const SETS={wasd:['KeyA','KeyD','KeyW','KeyS'],arrows:['ArrowLeft','ArrowRight','ArrowUp','ArrowDown']};
function four(s,x,y){const k=SETS[s],l=Math.hypot(x,y),on=l>.36,a=on?x/l:0,b=on?y/l:0;hold(k[0],a<-.38);hold(k[1],a>.38);hold(k[2],b<-.38);hold(k[3],b>.38);const n=performance.now();for(const c of k)if(held.has(c)&&n>held.get(c)){held.set(c,n+110);key(c,1,1)}}
const drop4=s=>{for(const c of SETS[s])hold(c,false)};
// ---------------------------------------------------------------- a pointer of our own
const PID=7701,LID=7702,caps={},P=Element.prototype,own=i=>i===PID||i===LID||i===PID+2;
for(const[n,f]of[['setPointerCapture',(e,i)=>{caps[i]=e}],['releasePointerCapture',(e,i)=>{if(caps[i]===e)delete caps[i]}],['hasPointerCapture',(e,i)=>caps[i]===e]]){const o=P[n];if(o)P[n]=function(i){return own(i)?f(this,i):o.call(this,i)}}
const under=(x,y)=>document.elementFromPoint(Math.max(0,Math.min(innerWidth-1,x)),Math.max(0,Math.min(innerHeight-1,y)))||document.documentElement;
function pe(type,el,i,x,y,o={}){const e=new PointerEvent(type,{bubbles:!/enter|leave/.test(type),cancelable:true,composed:true,view:window,pointerId:i,pointerType:o.touch?'touch':'mouse',isPrimary:i!==PID+2,clientX:x,clientY:y,screenX:x,screenY:y,button:o.b??(type==='pointermove'?-1:0),buttons:o.on?(o.b===2?2:1):0,movementX:o.mx||0,movementY:o.my||0,pressure:o.on?.5:0,width:1,height:1});return el.dispatchEvent(e)}
const me=(type,el,x,y,o={})=>el.dispatchEvent(new MouseEvent(type,{bubbles:true,cancelable:true,composed:true,view:window,clientX:x,clientY:y,screenX:x,screenY:y,button:o.b||0,buttons:o.on?(o.b===2?2:1):0,movementX:o.mx||0,movementY:o.my||0,detail:/click|down|up/.test(type)?1:0}));
const C={x:innerWidth/2,y:innerHeight/2,on:false,set:false,d:0,b:0,el:null,over:null,no:0};
const slide=(el,x)=>{const r=el.getBoundingClientRect(),a=+el.min||0,z=el.max===''?100:+el.max,s=+el.step||1,v=a+Math.max(0,Math.min(1,(x-r.left)/(r.width||1)))*(z-a),n=''+(Math.round((v-a)/s)*s+a);if(el.value!==n){el.value=n;el.dispatchEvent(new Event('input',{bubbles:true}))}};
function move(x,y){const ox=C.x,oy=C.y;C.x=Math.max(1,Math.min(innerWidth-2,x));C.y=Math.max(1,Math.min(innerHeight-2,y));const e=caps[PID]||under(C.x,C.y),o={on:C.d,b:C.d?C.b:undefined,mx:C.x-ox,my:C.y-oy};
  if(e!==C.over){if(C.over&&C.over.isConnected){pe('pointerout',C.over,PID,C.x,C.y,{on:C.d});me('mouseout',C.over,C.x,C.y);pe('pointerleave',C.over,PID,C.x,C.y)}C.over=e;pe('pointerover',e,PID,C.x,C.y,{on:C.d});me('mouseover',e,C.x,C.y);pe('pointerenter',e,PID,C.x,C.y)}
  pe('pointermove',e,PID,C.x,C.y,{...o,b:-1});if(!C.no)me('mousemove',e,C.x,C.y,o);if(C.d&&C.el&&C.el.type==='range')slide(C.el,C.x)}
function down(b=0){if(C.d)return;const e=under(C.x,C.y),a=document.activeElement;move(C.x,C.y);C.d=1;C.b=b;C.el=e;if(a&&/^(INPUT|TEXTAREA|SELECT)$/.test(a.tagName)&&a!==e)a.blur();C.no=!pe('pointerdown',e,PID,C.x,C.y,{on:1,b});if(!C.no)me('mousedown',e,C.x,C.y,{on:1,b});
  if(b===2)me('contextmenu',e,C.x,C.y,{b});else if(e.type==='range')slide(e,C.x);paint()}
function up(quiet){if(!C.d)return;const c=caps[PID],e=c||under(C.x,C.y),d=C.el,b=C.b;C.d=0;C.el=null;pe(quiet?'pointercancel':'pointerup',e,PID,C.x,C.y,{b});if(!C.no)me('mouseup',e,C.x,C.y,{b});C.no=0;delete caps[PID];
  if(!quiet&&!b&&d&&d.isConnected){let q=c||e;while(q&&!q.contains(d))q=q.parentElement;if(q){const f=d.closest('input,textarea,select');if(f&&f.type==='range')f.dispatchEvent(new Event('change',{bubbles:true}));else if(f&&f.tagName==='SELECT'&&!f.disabled){f.selectedIndex=(f.selectedIndex+1)%f.options.length;for(const n of['input','change'])f.dispatchEvent(new Event(n,{bubbles:true}))}else{if(f)f.focus();me('click',q,C.x,C.y)}}}
  paint()}
/** A short touch of its own, beside the pointer that holds on. */
const tap2=()=>{const e=under(C.x,C.y),i=PID+2;pe('pointerdown',e,i,C.x,C.y,{on:1,touch:1});setTimeout(()=>{pe('pointerup',caps[i]||e,i,C.x,C.y,{touch:1});delete caps[i]},70)};
// the finger that looks round
const L={on:0,x:0,y:0,el:null,idle:0,keep:0};
const big=()=>{let b=null,a=0;for(const c of document.querySelectorAll('canvas')){const r=c.getBoundingClientRect(),s=r.width*r.height;if(s>a&&getComputedStyle(c).pointerEvents!=='none'&&getComputedStyle(c).visibility!=='hidden'){a=s;b=c}}return b||document.body};
function look(x,y,dt){const l=Math.hypot(x,y);if(l<.14){if(L.on&&!L.keep&&(L.idle+=dt)>.12)lookOff();return}L.idle=0;if(!L.on){L.on=1;L.el=big();L.x=innerWidth*.72;L.y=innerHeight*.42;pe('pointerdown',L.el,LID,L.x,L.y,{on:1,touch:1})}
  const v=(M.v||560)*dt*Math.min(1.1,l),mx=x*v,my=y*v;L.x+=mx;L.y+=my;pe('pointermove',caps[LID]||L.el,LID,L.x,L.y,{on:1,touch:1,mx,my,b:-1})}
function lookOff(){if(!L.on)return;L.on=0;pe('pointercancel',caps[LID]||L.el,LID,L.x,L.y,{touch:1});delete caps[LID]}
// ---------------------------------------------------------------- is a menu open?
let fAt=-1e9,fIs=false;
const SEL='button,a[href],input,select,textarea,summary,[role=button],[onclick],[tabindex="0"]';
const seen=e=>{const r=e.getBoundingClientRect();if(r.width<6||r.height<6)return null;const s=getComputedStyle(e);return s.visibility==='hidden'||s.pointerEvents==='none'||+s.opacity<.05?null:r};
function front(now){if(now-fAt<140)return fIs;fAt=now;if(M.m){fIs=[...document.querySelectorAll(M.m)].some(e=>e.getClientRects().length&&getComputedStyle(e).visibility!=='hidden');if(fIs||M.mm)return fIs}let n=0;
  for(const q of[.5,.3,.7]){let e=under(innerWidth*.5,innerHeight*q);if(/^(CANVAS|HTML|BODY)$/.test(e.tagName))continue;let ok=false;for(;e&&e!==document.body;e=e.parentElement){const r=e.getBoundingClientRect();if(r.width*r.height<innerWidth*innerHeight*.04)continue;if(e.matches(SEL)||[...e.querySelectorAll(SEL)].some(b=>!b.disabled&&seen(b))){ok=!e.querySelector('canvas')||r.width*r.height<innerWidth*innerHeight*.9;break}}if(ok)n++}
  return fIs=n>=2}
// ---------------------------------------------------------------- from one button to the next
function places(){const W=innerWidth,H=innerHeight,l=[],all=document.body.getElementsByTagName('*');const S=new Set(document.querySelectorAll(SEL));if(all.length<5000)for(const e of all){if(S.has(e)||e.namespaceURI!=='http://www.w3.org/1999/xhtml')continue;if(e.onclick||getComputedStyle(e).cursor==='pointer'&&(!e.parentElement||getComputedStyle(e.parentElement).cursor!=='pointer'))S.add(e)}
  for(const e of S){if(e.disabled||e.type==='hidden'||e.closest('#pd-sheet')&&!sheet||e.tagName==='CANVAS')continue;const r=seen(e);if(!r||r.width*r.height>W*H*.6)continue;let p=e.parentElement,inside=false;for(;p;p=p.parentElement)if(S.has(p)){const q=p.getBoundingClientRect();if(q.width*q.height<=W*H*.6&&q.width*q.height<r.width*r.height*6){inside=true;break}}if(inside)continue;
    const x=r.left+r.width/2,y=r.top+r.height/2;if(x>0&&y>0&&x<W&&y<H){const u=under(x,y);if(!(u===e||e.contains(u)||u.contains(e)&&u.tagName==='LABEL')){const v=under(r.left+r.width*.2,r.top+r.height*.5);if(!(v===e||e.contains(v)))continue}}
    else{let s=e.parentElement;for(;s&&s!==document.documentElement;s=s.parentElement){const o=getComputedStyle(s);if(/auto|scroll/.test(o.overflowY)&&s.scrollHeight>s.clientHeight+4||/auto|scroll/.test(o.overflowX)&&s.scrollWidth>s.clientWidth+4)break}if(!s||s===document.documentElement)continue;const q=s.getBoundingClientRect(),u=under(q.left+q.width/2,Math.min(H-2,q.top+q.height/2));if(!s.contains(u))continue}
    l.push({l:r.left,t:r.top,r:r.right,b:r.bottom,e})}
  try{if(M.z)for(const[x,y,w=0,h=0]of M.z()){if(x+w>0&&y+h>0&&x<W&&y<H&&under(x+w/2,y+h/2).tagName==='CANVAS')l.push({l:x,t:y,r:x+w,b:y+h})}}catch(e){}
  try{if(!M.z&&typeof T==='object'&&T&&Array.isArray(T.items)&&T.hit&&T.playing)for(const i of T.items){if(i.hide||i.model)continue;const p=G3.spot(i.x,i.y,i.z);if(!p||p[0]<0||p[1]<0||p[0]>W||p[1]>H||T.hit(p[0],p[1])!==i||under(p[0],p[1]).tagName!=='CANVAS')continue;l.push({l:p[0]-12,t:p[1]-12,r:p[0]+12,b:p[1]+12})}}catch(e){}
  return l}
let at=null;
function jump(dx,dy){const l=places();if(!l.length)return false;let c=at&&at.e&&at.e.isConnected?at.e.getBoundingClientRect():null;c=c&&C.x>=c.left-2&&C.x<=c.right+2&&C.y>=c.top-2&&C.y<=c.bottom+2?{l:c.left,t:c.top,r:c.right,b:c.bottom}:{l:C.x-2,r:C.x+2,t:C.y-2,b:C.y+2};
  let b=null,bs=1e9;for(const q of l){if(C.x>=q.l-1&&C.x<=q.r+1&&C.y>=q.t-1&&C.y<=q.b+1&&C.set)continue;const mx=(q.l+q.r)/2-(c.l+c.r)/2,my=(q.t+q.b)/2-(c.t+c.b)/2,f=mx*dx+my*dy;if(f<4)continue;const gap=Math.max(0,dx>0?q.l-c.r:dx<0?c.l-q.r:dy>0?q.t-c.b:c.t-q.b),side=dx?Math.max(0,q.t-c.b,c.t-q.b):Math.max(0,q.l-c.r,c.l-q.r),off=Math.abs(dx?my:mx);if(!gap&&side>0&&f<side)continue;const s=gap+side*2.6+off*.35+f*.05;if(s<bs){bs=s;b=q}}
  if(!b)return false;go(b);return true}
function go(q){if(q.e){q.e.scrollIntoView({block:'nearest',inline:'nearest'});const r=q.e.getBoundingClientRect();at=q;C.set=true;move(r.left+r.width/2,r.top+r.height/2)}else{at=q;C.set=true;move((q.l+q.r)/2,(q.t+q.b)/2)}paint()}
function first(){const l=places();if(C.set||!l.length)return;let b=null,s=1e9;for(const q of l){const g=q.e&&/\b(go|a|main|primary|nx)\b/.test(q.e.className||'')?-400:0,d=Math.hypot((q.l+q.r)/2-innerWidth/2,(q.t+q.b)/2-innerHeight/2)+g;if(d<s){s=d;b=q}}if(b)go(b)}
// ---------------------------------------------------------------- what is drawn: the pointer, the ring round a button, the page of the buttons
let ui=null,cur,ring;
const DOT='<svg viewBox="0 0 34 40" width="34" height="40"><path d="M5 3.500 29 20.500 17.800 22.700 24 34.500 17.700 37.400 12 25.400 5 33z" fill="#f6ead0" stroke="#17110d" stroke-width="3" stroke-linejoin="round"/><path d="M8 9.500 22.500 19.800 14.500 21.300z" fill="#e0662c"/></svg>';
function build(){if(ui)return;const s=document.createElement('style');s.textContent='#pd-cur,#pd-ring{position:fixed;left:0;top:0;z-index:2147483600;pointer-events:none;margin:0;display:none}#pd-cur svg{display:block;transform-origin:5px 4px;transition:transform .08s;filter:drop-shadow(0 3px 2px #0008)}#pd-cur.d svg{transform:scale(.8)}#pd-ring{border:3px solid #f6ead0;outline:3px solid #17110d;border-radius:12px;box-sizing:border-box}#pd-sheet{position:fixed;inset:0;z-index:2147483500;display:grid;place-items:center;padding:16px;background:#0a0705b8;font:16px/1.35 "Segoe UI",Roboto,system-ui,sans-serif;color:#2a1d12;overflow:auto;text-align:left;letter-spacing:0;text-transform:none}#pd-sheet .p{width:min(680px,100%);box-sizing:border-box;padding:20px 22px 18px;border-radius:6px;border:3px solid #17110d;box-shadow:0 0 0 3px #e0662c inset,0 18px 50px #000a;background:repeating-linear-gradient(93deg,#0000 0 5px,#a9855514 5px 6px),repeating-linear-gradient(2deg,#0000 0 9px,#7a552a10 9px 11px),linear-gradient(160deg,#f8ecd2,#ead7b0)}#pd-sheet h2{all:unset;display:block;font:800 23px/1.15 "Segoe UI",Roboto,system-ui,sans-serif;color:#2a1d12;margin-bottom:12px}#pd-sheet dl{display:grid;grid-template-columns:repeat(auto-fit,minmax(250px,1fr));gap:7px 18px;margin:0}#pd-sheet dl div{display:flex;align-items:center;gap:11px}#pd-sheet dt{flex:none;min-width:52px;height:32px;box-sizing:border-box;padding:0 9px;display:grid;place-items:center;border-radius:16px;background:#2a1d12;color:#f8ecd2;font-weight:800;font-size:14px;box-shadow:inset 0 -3px 0 #0006}#pd-sheet dt.a{background:#3b7d3a}#pd-sheet dt.b{background:#b5392b}#pd-sheet dt.x{background:#2f62a8}#pd-sheet dt.y{background:#c08a16}#pd-sheet dt.a,#pd-sheet dt.b,#pd-sheet dt.x,#pd-sheet dt.y{min-width:32px;width:32px;padding:0;margin:0 10px}#pd-sheet dd{margin:0;font-size:15.500px}#pd-sheet button{all:unset;box-sizing:border-box;cursor:pointer;margin-top:15px;min-height:46px;padding:0 22px;display:inline-grid;place-items:center;border-radius:5px;background:#e0662c;color:#1d0f06;font-weight:800;box-shadow:inset 0 -4px 0 #0003}';
  document.head.append(s);cur=document.createElement('div');cur.id='pd-cur';cur.innerHTML=DOT;ring=document.createElement('div');ring.id='pd-ring';document.documentElement.append(ring,cur);ui=1}
function paint(){if(!ui)return;cur.style.display=C.on?'block':'none';cur.className=C.d?'d':'';cur.style.transform='translate('+(C.x-5)+'px,'+(C.y-4)+'px)';const e=C.on&&at&&at.e&&at.e.isConnected&&at.e,r=e&&e.getBoundingClientRect();if(r&&C.x>=r.left&&C.x<=r.right&&C.y>=r.top&&C.y<=r.bottom){ring.style.display='block';ring.style.width=r.width+10+'px';ring.style.height=r.height+10+'px';ring.style.transform='translate('+(r.left-5)+'px,'+(r.top-5)+'px)'}else ring.style.display='none'}
const show=v=>{if(v)build();if(C.on===v)return;C.on=v;if(!v){up(1);C.set=false;at=null}else if(!C.set)first();paint()};
const NAME={a:'A',b:'B',x:'X',y:'Y',lb:'LB',rb:'RB',lt:'LT',rt:'RT',ls:'L3',rs:'R3',start:'Start',view:'View',up:'▲',down:'▼',left:'◀',right:'▶'};
const say=k=>{const v=M.b&&M.b[k];if(!v)return null;const s=(Array.isArray(v)?v[1]:v).split('|');return s.length>1?tr()?s[2]||s[1]:s[1]:null};
/** What the buttons do here: [button, words]. */
A.list=()=>{const l=[],add=(k,w)=>{if(w)l.push([k,w])};const S=t('Left stick','Sol çubuk'),R=t('Right stick','Sağ çubuk'),X=t('Cross','Yön tuşu');
  if(M.p){add(S,M.ws?t(...M.ws):t('Move','Yürü'));if(M.r==='kit'||M.r==='drag')add(R,M.rs?t(...M.rs):t('Look round','Etrafa bak'))}else{add(S,t('Move the pointer','İmleci oynat'));add(X,M.d==='arrows'?t('Step by step','Adım adım gez'):t('Jump to the next button','Sıradaki düğmeye atla'));if(M.r==='wasd'||M.r==='arrows'||M.r==='drag')add(R,M.rs?t(...M.rs):t('Move the view','Görüntüyü kaydır'));else add(R,t('Scroll','Sayfayı kaydır'))}
  for(const k of['a','b','x','y','lb','rb','lt','rt','up','down','left','right','ls'])add(k,say(k)||(!M.p&&k==='a'?t('Press, hold to drag','Bas, sürüklemek için basılı tut'):!M.p&&k==='b'?t('Back','Geri'):null));
  if(M.p){add(X,t('In menus: next button','Menüde: sıradaki düğme'))}add('start',say('start')||t('Pause','Duraklat'));if(M.p)add('rs',t('Pointer on and off','İmleci aç, kapat'));add('view',t('This page','Bu sayfa'));return l};
let sheet=null;
A.open=()=>{if(sheet)return;build();let v=null;try{v=document.fullscreenElement}catch(e){}sheet=document.createElement('div');sheet.id='pd-sheet';sheet.innerHTML='<div class="p"><h2>'+t('With a controller','Kontrolcüyle')+'</h2><dl>'+A.list().map(([k,w])=>'<div><dt class="'+(NAME[k]?k:'')+'">'+(NAME[k]||k)+'</dt><dd>'+w+'</dd></div>').join('')+'</dl><button type="button">'+t('Got it','Anladım')+'</button></div>';
  for(const e of['pointerdown','pointerup','pointermove','mousedown','mouseup','touchstart','click','wheel'])sheet.addEventListener(e,q=>q.stopPropagation(),{passive:true});sheet.querySelector('button').addEventListener('click',A.shut);(v||document.body).append(sheet);C.set=false;at=null;if(C.on)first()};
A.shut=()=>{if(sheet){sheet.remove();sheet=null;fAt=-1e9;C.set=false;at=null;paint()}};
// ---------------------------------------------------------------- the buttons
const B=['a','b','x','y','lb','rb','lt','rt','view','start','ls','rs','up','down','left','right'],was={},fire={};
const fn=k=>{const v=M.b&&M.b[k];if(!v)return null;if(typeof v==='function')return v;if(Array.isArray(v))return v[0];return v.split('|')[0]};
const mid=()=>[innerWidth/2,innerHeight/2];
function act(f,on){if(typeof f==='function'){try{f(on)}catch(e){}return}
  if(/^~?[#.[]/.test(f)){const lk=f[0]==='~',e=document.querySelector(lk?f.slice(1):f);if(!e)return;const r=e.getBoundingClientRect(),x=r.left+r.width/2,y=r.top+r.height/2,i=lk?LID:PID+2;if(on){if(lk){lookOff();L.on=1;L.keep=1;L.el=e;L.x=x;L.y=y}pe('pointerdown',e,i,x,y,{on:1,touch:1})}else{const q=lk?[L.x,L.y]:[x,y];pe('pointerup',caps[i]||e,i,q[0],q[1],{touch:1});delete caps[i];if(lk){L.on=L.keep=0}else me('click',e,x,y)}return}
  if(f==='M0'||f==='M2'){const e=big(),b=f==='M2'?2:0,[x,y]=C.on?[C.x,C.y]:mid();if(on){pe('pointerdown',e,PID+2,x,y,{on:1,b});me('mousedown',e,x,y,{on:1,b})}else{pe('pointerup',caps[PID+2]||e,PID+2,x,y,{b});me('mouseup',e,x,y,{b});delete caps[PID+2]}return}
  if(f.startsWith('K:')){const K=kit(),n=f.slice(2);if(K){if(on)K.b[n]=K.hit[n]=1;else K.b[n]=0}return}
  if(f==='W-'||f==='W+'){if(on)wheel(f==='W+'?-1:1);return}
  if(f)hold(f,on)}
const wheel=s=>{const[x,y]=C.on?[C.x,C.y]:mid();under(x,y).dispatchEvent(new WheelEvent('wheel',{bubbles:true,cancelable:true,composed:true,clientX:x,clientY:y,deltaY:s*100}))};
function letGo(){for(const k in fire)if(fire[k]){act(fire[k],false);fire[k]=null}for(const c of[...held.keys()])hold(c,false);lookOff();const K=kit();if(K&&M.w==='kit')K.stick.x=K.stick.y=0}
const Esc=()=>{key('Escape',1);key('Escape',0)};
const scroller=()=>{let e=under(C.x,C.y);for(;e&&e!==document.documentElement;e=e.parentElement){const s=getComputedStyle(e);if(/auto|scroll/.test(s.overflowY)&&e.scrollHeight>e.clientHeight+4||/auto|scroll/.test(s.overflowX)&&e.scrollWidth>e.clientWidth+4)return e}return null};
let free=0,mode='',rep=0,rx0='',idle=0,last=0,run=false,pads=0,kb=null;
const dz=v=>Math.abs(v||0)<.16?0:v;
function read(){let g=null;for(const p of real())if(p&&p.connected!==false&&(!g||p.timestamp>g.timestamp))g=p;const s={lx:0,ly:0,rx:0,ry:0,b:{},any:0};if(g){s.lx=dz(g.axes[0]);s.ly=dz(g.axes[1]);s.rx=dz(g.axes[2]);s.ry=dz(g.axes[3]);B.forEach((k,i)=>{const q=g.buttons[i];s.b[k]=!!q&&(q.pressed||q.value>.35)})}
  if(kb)for(const k in kb)if(kb[k]){s.b[k]=true;kb[k]=kb[k]===3?0:2}/* 1 just pressed, 2 seen, 3 let go before it was seen */s.any=s.lx||s.ly||s.rx||s.ry||B.some(k=>s.b[k]);return s}
/** One step of it; called on every frame while there is a controller (or an arrow key is down). */
A.step=(now,dt)=>{const s=read(),hit=k=>s.b[k]&&!was[k],off=k=>!s.b[k]&&was[k],f=front(now);
  if(theirs()&&!M.n||M.n&&!f&&!sheet){if(mode){letGo();show(false);mode=''}if(M.n||!sheet){for(const k of B)was[k]=s.b[k];return}}
  if(s.any)idle=0;else idle+=dt;
  if(sheet&&(hit('b')||hit('view')||hit('start'))){A.shut();for(const k of B)was[k]=s.b[k];return}
  if(hit('view')&&!sheet&&!M.n){if(M.p&&!f){letGo();act(M.s||'Escape',true);act(M.s||'Escape',false)}A.open();for(const k of B)was[k]=s.b[k];return}
  if(M.p&&!f&&!sheet&&hit('rs')&&!fn('rs'))free=free?0:1;if(f)free=0;
  const m=M.p&&!f&&!sheet&&!free?'play':'point';if(m!==mode){letGo();up(1);mode=m;if(m==='play')show(false);C.set=false;at=null;for(const k of B)if(s.b[k])was[k]=true}
  const K=kit();
  if(m==='play'){if(!s.any&&idle>1&&!held.size){for(const k of B)was[k]=s.b[k];if(K&&M.w==='kit'&&(K.stick.x||K.stick.y)&&idle<1.2)K.stick.x=K.stick.y=0;return}
    const cross=!M.dp,x=s.lx||(cross?(s.b.right?1:0)-(s.b.left?1:0):0),y=s.ly||(cross?(s.b.down?1:0)-(s.b.up?1:0):0);if(s.any&&K&&K.wake)K.wake();
    if(M.w==='kit'&&K){const l=Math.hypot(x,y)||1,q=l>1?1/l:1;K.stick.x=x*q;K.stick.y=y*q}else four(M.w||'wasd',x,y);
    if(M.r==='kit'&&K){const v=(M.v||620)*dt;K.look.x+=s.rx*Math.abs(s.rx)*v;K.look.y+=s.ry*Math.abs(s.ry)*v*.8}else if(M.r==='drag')look(s.rx*Math.abs(s.rx),s.ry*Math.abs(s.ry)*.85,dt);else if(SETS[M.r])four(M.r,s.rx,s.ry);
    for(const k of B){if(cross&&/^(up|down|left|right)$/.test(k)||k==='view')continue;if(hit(k)){const q=fn(k)||(k==='start'?M.s||'Escape':null);if(q){fire[k]=q;act(q,true)}}else if(off(k)&&fire[k]){act(fire[k],false);fire[k]=null}}}
  else{if(s.any&&!C.on){show(true);/* the first press only brings it out */if(C.set&&!s.lx&&!s.ly){rx0=((s.b.right?1:0)-(s.b.left?1:0))+','+((s.b.right?1:0)-(s.b.left?1:0)?0:(s.b.down?1:0)-(s.b.up?1:0));rep=now+500;A.slow=false}}if(!C.on){for(const k of B)was[k]=s.b[k];return}if(s.any&&!C.set)first();
    const busy=f||sheet,z=Math.max(.62,Math.min(innerWidth,innerHeight)/760),l=Math.hypot(s.lx,s.ly);if(s.any&&K&&K.wake)K.wake();
    let grab=M.g&&K&&K.on&&!busy;if(l){C.set=true;const v=(M.cv||(grab?1500:1050))*z*Math.pow(Math.min(1,l),1.7)/l*dt;move(C.x+s.lx*v,C.y+s.ly*v);at=null;if(grab&&!C.d)down();paint()}
    const dx=(s.b.right?1:0)-(s.b.left?1:0),dy=dx?0:(s.b.down?1:0)-(s.b.up?1:0),dk=dx+','+dy;
    if(grab&&(dx||dy)){move(C.x+dx*620*z*dt,C.y+((s.b.down?1:0)-(s.b.up?1:0))*620*z*dt);at=null;if(!C.d)down();paint()}
    else if(M.d==='arrows'&&!busy){four('arrows',(s.b.right?1:0)-(s.b.left?1:0),(s.b.down?1:0)-(s.b.up?1:0))}
    else if(dx||dy){if(dk!==rx0){rx0=dk;rep=now+340;A.slow=C.d||!jump(dx,dy)&&!(busy&&places().length)}else if(!A.slow&&now>rep){rep=now+130;if(!jump(dx,dy))rep=now+1e6}if(A.slow){C.set=true;at=null;move(C.x+dx*330*z*dt,C.y+dy*330*z*dt);paint()}}else rx0='';
    if(s.rx||s.ry){const q=scroller();if(q&&!(SETS[M.r]&&!busy)){q.scrollBy(s.rx*900*dt,s.ry*900*dt);paint()}else if(SETS[M.r]&&!busy)four(M.r,s.rx,s.ry);else if(M.r==='drag'&&!busy)look(s.rx*Math.abs(s.rx),s.ry*Math.abs(s.ry),dt);else{move(C.x+s.rx*240*z*dt,C.y+s.ry*240*z*dt);at=null;C.set=true;paint()}}else{if(SETS[M.r])drop4(M.r);if(L.on)look(0,0,dt)}
    if(grab){if(hit('a'))tap2()}else{if(hit('a'))down();if(off('a')&&!C.b)up()}
    for(const k of['b','x','y','lb','rb','lt','rt','start','ls','rs']){if(hit(k)){let q=busy&&k!=='start'?null:fn(k);if(!q){if(k==='b')q='Escape';else if(k==='start'){if(K&&!K.on){const g=document.querySelector('#veil .go')||document.querySelector('#veil button');if(g){g.click();continue}}q=M.s||'Escape'}else if(k==='lt')q='W-';else if(k==='rt')q='W+';else if(k==='x'&&!busy)q='M2'}if(q){fire[k]=q;act(q,true)}}else if(off(k)&&fire[k]){act(fire[k],false);fire[k]=null}else if(s.b[k]&&(fire[k]==='W-'||fire[k]==='W+')&&now>(A.wt||0)){A.wt=now+90;act(fire[k],true)}}}
  for(const k of B)was[k]=s.b[k]};
const loop=now=>{const dt=Math.min(.05,(now-last)/1000||.016);last=now;if(!document.hidden)A.step(now,dt);if(pads>0||kb&&(B.some(k=>kb[k])||B.some(k=>was[k])))requestAnimationFrame(loop);else{run=false;letGo()}};
const go_=()=>{if(!run){run=true;last=performance.now();requestAnimationFrame(loop)}};
const count=()=>{pads=[...real()].filter(p=>p&&p.connected!==false).length;if(pads)go_()};A.count=count;
addEventListener('gamepadconnected',()=>{pads=Math.max(1,[...real()].filter(Boolean).length);go_();setTimeout(()=>{if(theirs()||M.n)return;try{if(localStorage.getItem('pulse.pad'))return;localStorage.setItem('pulse.pad','1')}catch(e){return}A.open()},700)});
addEventListener('gamepaddisconnected',()=>{pads=[...real()].filter(p=>p&&p.connected!==false).length;if(!pads){letGo();show(false);A.shut()}});
// a hand on the mouse or the glass takes over again
for(const n of['pointermove','pointerdown','touchstart'])addEventListener(n,e=>{if(e.isTrusted&&C.on&&(n!=='pointermove'||Math.abs(e.movementX)+Math.abs(e.movementY)>2)){show(false);mode='';kb&&(kb={})}},true);
addEventListener('blur',()=>{letGo();up(1);if(kb)kb={}});
// the arrow keys, Enter and Space as a controller, where the game has no keys of its own
const KB={ArrowLeft:'left',ArrowRight:'right',ArrowUp:'up',ArrowDown:'down',Enter:'a',Space:'a',NumpadEnter:'a'};
for(const n of['keydown','keyup'])addEventListener(n,e=>{if(!M.k||!e.isTrusted||e.ctrlKey||e.metaKey||e.altKey)return;const a=document.activeElement,k=KB[e.code];if(!k||a&&/^(INPUT|TEXTAREA|SELECT)$/.test(a.tagName)||k==='a'&&(!C.on||a&&/^(BUTTON|A|SUMMARY)$/.test(a.tagName)&&a.matches(':focus-visible')&&!C.set))return;if(M.p&&!front(performance.now()))return;e.preventDefault();e.stopImmediatePropagation();if(n==='keydown'&&e.repeat)return;kb=kb||{};kb[k]=n==='keydown'?1:kb[k]===1?3:0;go_()},true);
window.Pad=A;
// ---- walked, driven, flown
MAPS.deeplantern={p:1,w:'kit',r:'kit',ws:['Swim','Yüz'],b:{a:'K:up|Rise|Yüksel',b:'K:down|Dive|Dal',rt:'K:fast|Fast|Hızlan',x:'K:ping|Listen|Dinle',y:'K:cam|Photo|Fotoğraf',lb:'K:flare|Flare|İşaret fişeği'}};
MAPS.hollowkeep={p:1,w:'kit',b:{a:'K:hit|Strike|Vur',x:'K:hit|Strike|Vur',b:'K:dash|Dash|Atıl',y:'K:storm|Storm|Fırtına',rb:'K:drink|Drink|İksir iç'}};
MAPS.bughunt={p:1,w:'kit',r:'kit',b:{rt:'K:fire|Fire|Ateş',a:'K:jump|Jump|Zıpla',b:'K:dash|Dash|Atıl',x:'K:load|Reload|Doldur',y:'K:next|Next weapon|Sıradaki silah'}};
MAPS.dustrally={p:1,w:'kit',ws:['Steer and drive','Yön ver, sür'],b:{rt:'K:boost|Boost|Turbo',a:'K:boost|Boost|Turbo',b:'K:hand|Hand brake|El freni',lt:'K:brake|Brake|Fren'}};
MAPS.skymarble={p:1,w:'kit',r:'kit',ws:['Roll','Yuvarla']};
MAPS.kutualay={p:1,w:'kit',ws:['Left and right','Sola ve sağa']};
MAPS.tenekeay={p:1,w:'kit',b:{a:'K:jump|Jump|Zıpla',lt:'W-|Further off|Uzaklaş',rt:'W+|Closer|Yaklaş'}};
MAPS.acikisik={p:1,r:'drag',b:{a:'KeyE|Use|Kullan',x:'KeyF|Torch|Fener',y:'KeyG|Put the torch down|Feneri bırak',lt:'ShiftLeft|Run|Koş',ls:'ShiftLeft|Run|Koş'}};
MAPS.moloz={p:1,r:'drag',b:{rt:'~#fire|Use the tool|Aleti kullan',lt:'#alt|Second use|İkinci iş',a:'Space|Jump|Zıpla',b:'KeyC|Crouch|Çömel',x:'KeyE|Take, open|Al, aç',y:'KeyB|Tools|Aletler',lb:'KeyQ|Tool before|Önceki alet',rb:'KeyR|Next tool|Sıradaki alet',up:'KeyL|Torch|Fener',ls:'ShiftLeft|Run|Koş'},dp:1};
MAPS.kabukada={p:1,b:{a:'KeyE|Do, put down|Yap, koy',x:'KeyF|Eat|Ye',y:'KeyC|Make|Üret',rb:'KeyB|Build|Kur',lb:'KeyQ|Teach|Öğret'}};
MAPS.komurkemik={p:1,ws:['Walk and dig','Yürü ve kaz'],b:{a:'Space|Throw|At',x:'KeyQ|Next bomb|Sıradaki bomba',y:'KeyR|Next shell|Sıradaki mermi',lb:'KeyZ|Rally left|Sola topla',rb:'KeyX|Rally right|Sağa topla',b:'KeyF|Ring the bell|Çanı çal',rt:'KeyE|Workshop|Atölye',lt:'KeyM|Map|Harita'}};
MAPS.koztac={p:1,r:'drag',rs:['Turn the view','Görüntüyü çevir'],b:{a:'KeyE|Use, speak|Kullan, konuş',b:'Space|Roll|Yuvarlan',x:'KeyJ|Strike|Vur',y:'KeyQ|Potion|İksir',rb:'Tab|Next hero|Sıradaki kahraman',lb:'Digit1|First skill|Birinci yetenek',lt:'Digit2|Second skill|İkinci yetenek',rt:'Digit3|Third skill|Üçüncü yetenek'}};
MAPS.lufer={p:1,w:'arrows',ws:['Swim','Yüz'],b:{a:'Space|Harpoon, reel in|Zıpkın, makara',x:'KeyE|Net|Ağ',y:'KeyQ|Photo|Fotoğraf',rt:'ShiftLeft|Fast|Hızlan',b:'Tab|Next tip|Sıradaki uç',lb:'Digit1|Bait|Yem',rb:'Digit2|Flare|İşaret fişeği',lt:'Digit3|Air bottle|Hava tüpü'}};
MAPS.sayim={p:1,b:{a:'KeyE|Do|Yap',y:'KeyI|Bag|Çanta'}};
MAPS.sogutlu={p:1,b:{a:'KeyE|Do, speak|Yap, konuş',y:'KeyI|Bag|Çanta'}};
MAPS.yuzyil={p:1,r:'drag',b:{a:'KeyE|Use|Kullan',b:'KeyQ|Step back|Geri çekil'}};
MAPS.hookline={p:1,b:{a:'Space|Hold the line|İpe tutun',x:'KeyF|Throw|At'}};
MAPS.dusk={p:1,ws:['The wind','Rüzgâr']};
MAPS.heybe={p:1,b:{x:'KeyR|New goods|Yeni mallar'}};
MAPS.sahte={p:1,b:{a:'KeyE|Do|Yap',x:'KeyR|Report|Bildir',y:'KeyQ|Break|Kır',b:'KeyF|Hop, spoil|Geç, boz',lb:'KeyM|Map|Harita'}};
MAPS.adres={p:1,b:{a:'Space|Do, speak|Yap, konuş'}};
// ---- pointed at, with keys of their own on the other buttons
MAPS.avuc={r:'wasd',b:{x:'Space|Stop the time|Zamanı durdur',y:'KeyX|Speed|Hız',lb:'BracketLeft|Smaller|Küçült',rb:'BracketRight|Larger|Büyüt'}};
MAPS.hane={r:'wasd',rs:['Walk','Yürü'],b:{x:'Space|Stop the time|Zamanı durdur',lb:'KeyQ|Turn left|Sola çevir',rb:'KeyE|Turn right|Sağa çevir',y:'KeyF|Follow|Takip et'}};
MAPS.buyurun={r:'wasd',b:{x:'Space|Stop the time|Zamanı durdur',lb:'KeyQ|Turn left|Sola çevir',rb:'KeyE|Turn right|Sağa çevir',y:'KeyR|Turn the piece|Parçayı çevir',lt:'Minus|Further off|Uzaklaş',rt:'Equal|Closer|Yaklaş'}};
MAPS.kirkgece={r:'wasd',b:{x:'KeyQ|First skill|Birinci yetenek',y:'KeyE|Second skill|İkinci yetenek',rb:'KeyF|Lead the hero|Kahramanı yönet',lb:'Space|Start the wave|Dalgayı başlat'}};
MAPS.zemheri={r:'wasd',b:{x:'Space|Stop the time|Zamanı durdur',y:'KeyB|Build|Kur',lb:'KeyP|People|Halk',rb:'KeyF|Fast|Hızlan',lt:'Minus|Further off|Uzaklaş',rt:'Equal|Closer|Yaklaş'}};
MAPS.gecegunduz={r:'arrows',b:{x:'Space|Stop the time|Zamanı durdur',y:'KeyF|New floor|Yeni kat',lt:'Minus|Further off|Uzaklaş',rt:'Equal|Closer|Yaklaş'}};
MAPS.hatta={r:'wasd',b:{x:'Space|Answer, hang up|Aç, kapat',y:'Tab|Next call|Sıradaki olay',rb:'KeyF|Fast|Hızlan',lt:'Minus|Further off|Uzaklaş',rt:'Equal|Closer|Yaklaş'}};
MAPS.leke={r:'arrows',b:{x:'Space|Stop the time|Zamanı durdur',y:'KeyE|Book|Kitap',lb:'Digit1|Slow|Yavaş',rb:'Digit2|Fast|Hızlı',lt:'Minus|Further off|Uzaklaş',rt:'Equal|Closer|Yaklaş'}};
MAPS.understone={r:'arrows',b:{x:'Space|Stop the time|Zamanı durdur',lb:'Digit1|Go|Git',rb:'Digit2|War|Savaş',y:'Digit4|Rub out|Sil'}};
MAPS.tidelands={r:'arrows',b:{x:'Tab|Next unit|Sıradaki birlik',y:'Enter|End the turn|Turu bitir'}};
MAPS.gridkeeper={b:{x:'Space|Stop the time|Zamanı durdur',y:'KeyL|Lay a line|Hat çek',lb:'Digit1|Slow|Yavaş',rb:'Digit2|Fast|Hızlı'}};
MAPS.aktarma={b:{x:'Space|Stop the time|Zamanı durdur',lb:'Digit1|Road|Yol',rb:'Digit2|Rail|Ray',y:'Digit3|Rub out|Sil'}};
MAPS.brinewell={r:'arrows',b:{x:'Digit1|Listen|Dinle',y:'Digit2|New rig|Yeni kule',lb:'Digit3|Buy a ship|Gemi al',rb:'Space|Shut the gas|Gazı kapat'}};
MAPS.damdan={b:{x:'KeyR|Turn|Çevir',y:'KeyF|Flip|Ters çevir'}};
MAPS.kilim={b:{x:'Space|Stop the time|Zamanı durdur',y:'KeyB|Bag|Heybe',rb:'KeyF|Fast|Hızlan'}};
MAPS.kirkyama={b:{x:'KeyX|Unpick|Sök',y:'Space|Start|Başlat'}};
MAPS.bardak={b:{x:'Space|Pour|Doldur',y:'KeyU|Shop|Dükkân',rb:'KeyG|Serve|Servis'}};
MAPS.katmer={k:1,b:{x:'Enter|Play the hand|Eli oyna',y:'Backspace|Change cards|Kart değiştir'}};
MAPS.mumpayi={b:{x:'KeyD|Draw|Kart çek',y:'KeyS|Draw the other|Öbüründen çek',rb:'Space|Ring the bell|Zili çal'}};
MAPS.dizgi={p:1,w:'arrows',b:{a:'Space|Wait|Bekle',x:'KeyZ|Take back|Geri al',y:'KeyH|Hint|İpucu',lb:'KeyR|Again|Baştan'}};
MAPS.dikentepe={b:{y:'Tab|Next tower|Sıradaki kule'}};
MAPS.tuzbulteni={b:{}};MAPS.ilmek={b:{}};MAPS.kibrit={b:{}};
// ---- pointed at, and nothing else: the arrow keys move the pointer too
for(const g of['pasyans','batak','dama','fisek','kandil','kurbaga','lastspoon','okey','okey101','pisti','satranc','tapu','tavla','tepsi','tombala','yasak','yirmibir','yumurcak','oba','reddome','emberpass','dosyalar','iksir'])MAPS[g]={k:1};
MAPS.bilardo={p:1,w:'arrows',d:'arrows',r:'wasd',ws:['Aim, power','Nişan, güç'],b:{a:'Space|Strike|Vur',x:'KeyX|Spin|Falso',y:'KeyC|Behind the cue|Istakanın arkası',b:'KeyG|Aim line|Nişan çizgisi',lt:'ShiftLeft|Fine|İnce ayar',rt:'ShiftLeft|Fine|İnce ayar'}};MAPS.minigolf={p:1,w:'arrows',d:'arrows',ws:['Aim, power','Nişan, güç'],b:{a:'Space|Strike|Vur',lt:'ShiftLeft|Fine|İnce ayar',rt:'ShiftLeft|Fine|İnce ayar'}};MAPS.hokey={k:1,g:1,b:{}};MAPS.langirt={k:1,g:1,b:{a:'x|Kick|Vur'}};
MAPS.salon={b:{rt:'Space|Draw, throw|Çek, at'}};
M={b:{},...(MAPS[id]||{})};if(!M.b)M.b={};count()})();
