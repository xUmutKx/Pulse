'use strict';
/* Thin Air: hands. Thumbs, keys and pads all end in one number of keys for the step (phys.js).
   The buttons stand where the player puts them: a place is kept for upright and for lying screens, as parts of the control field. */
const KEYS=new Set(),PADS={};let KB={left:['ArrowLeft','KeyA'],right:['ArrowRight','KeyD'],up:['ArrowUp','KeyW'],down:['ArrowDown','KeyS'],jump:['Space','KeyC','KeyK'],dash:['KeyX','KeyL'],grab:['KeyZ','ShiftLeft','ShiftRight','KeyJ'],pause:['Escape','KeyP','Enter'],retry:['KeyR']};
const PADDEF={land:{stick:[.125,.7,1],jump:[.915,.76,1],dash:[.79,.84,1],grab:[.9,.46,.8]},port:{stick:[.24,.55,1.05],jump:[.84,.62,1.1],dash:[.62,.76,1.05],grab:[.86,.28,.85]}};
const FING=new Map(),TI={x:0,y:0,sid:null,ox:0,oy:0,swipe:0,swn:0,tap:0};let gripT=false,gripP=0,padPrev={},padDir=0,padOn=0;
const portrait=()=>PH_<DH;
/** The field for the thumbs, in CSS px. */
function field(){const p=portrait(),y=p?PH_/DPR+24:SAFE.t,l=SAFE.l,w=innerWidth-SAFE.l-SAFE.r,h=innerHeight-y-SAFE.b;return{x:l,y,w,h}}
function padPos(k){const f=field(),m=portrait()?'port':'land',d=(SET.pads&&SET.pads[m]&&SET.pads[m][k])||PADDEF[m][k],base=k==='stick'?58:33,r=base*d[2]*Math.min(1.25,Math.max(1,Math.min(innerWidth,innerHeight)/480))*(SET.padSize/100);let x=f.x+d[0]*f.w,y=f.y+d[1]*f.h;x=Math.max(f.x+r+2,Math.min(f.x+f.w-r-2,x));y=Math.max(f.y+r+2,Math.min(f.y+f.h-r-2,y));return{x,y,r}}
const PADK=['jump','dash','grab'];
const touchShown=()=>TOUCH&&PLAY&&!SCREEN&&!TALK&&!padOn;
function hitPad(x,y){let b=null,bd=1e9;for(const k of PADK){const p=padPos(k),d=Math.hypot(x-p.x,y-p.y);if(d<p.r+24&&d/p.r<bd){b=k;bd=d/p.r}}return b}
function pDown(e){if(e.pointerType!=='mouse'){if(!TOUCH){TOUCH=true;resize()}padOn=0}else if(!TOUCH)return;A.wake();if(DEMO){demoEnd();return}if(EDIT){editDown(e);return}if(TALK){talkTap();return}if(!touchShown())return;const x=e.clientX,y=e.clientY,s=padPos('stick'),b=hitPad(x,y);
  if(b){FING.set(e.pointerId,{k:b,x,y});PADS[b]=1;PADS[b+'p']=1;buzz(5);if(b==='grab'&&SET.grab==='tog')gripT=!gripT;return}
  if(TI.sid===null&&(x<innerWidth*.5||Math.hypot(x-s.x,y-s.y)<s.r*1.5)){TI.sid=e.pointerId;if(SET.stick==='float'&&(portrait()?y>PH_/DPR:y>innerHeight*.28)){TI.ox=x;TI.oy=y}else{TI.ox=s.x;TI.oy=s.y}stick(x,y);return}
  if(SET.swipe)FING.set(e.pointerId,{k:'swipe',x,y,t:performance.now()})}
function stick(x,y){let dx=x-TI.ox,dy=y-TI.oy;const r=padPos('stick').r;const m=Math.hypot(dx,dy);if(SET.stick==='float'&&m>r*1.1){const q=(m-r*1.1)/m;TI.ox+=dx*q;TI.oy+=dy*q;dx=x-TI.ox;dy=y-TI.oy}TI.x=dx/r;TI.y=dy/r}
function pMove(e){if(EDIT){editMove(e);return}if(e.pointerId===TI.sid){stick(e.clientX,e.clientY);return}const f=FING.get(e.pointerId);if(!f)return;if(f.k==='swipe'){if(!f.done){const dx=e.clientX-f.x,dy=e.clientY-f.y,m=Math.hypot(dx,dy);if(m>20){f.done=1;TI.swipe=dir8(dx,dy);TI.swn=6}}else{const dx=e.clientX-f.x,dy=e.clientY-f.y;if(Math.hypot(e.clientX-(f.lx??f.x),e.clientY-(f.ly??f.y))<1.2){f.x=e.clientX;f.y=e.clientY;f.done=0}}f.lx=e.clientX;f.ly=e.clientY;return}
  // a thumb may roll from one button to the next
  const b=hitPad(e.clientX,e.clientY);if(b&&b!==f.k){f.k=b;sync();PADS[b]=1;PADS[b+'p']=1}}
function sync(){for(const k of PADK){PADS[k]=0}for(const f of FING.values())if(PADK.includes(f.k))PADS[f.k]=1}
function pUp(e){if(EDIT){editUp(e);return}if(e.pointerId===TI.sid){TI.sid=null;TI.x=TI.y=0;return}const f=FING.get(e.pointerId);if(!f)return;FING.delete(e.pointerId);if(f.k==='swipe'&&!f.done&&performance.now()-f.t<220&&SET.tapJump)TI.tap=9;sync()}
function dir8(dx,dy){const a=Math.round(Math.atan2(dy,dx)/(Math.PI/4))&7;return[KY.R,KY.R|KY.D,KY.D,KY.D|KY.L,KY.L,KY.L|KY.U,KY.U,KY.U|KY.R][a]}
function clearInput(){KEYS.clear();FING.clear();sync();for(const k of PADK)PADS[k+'p']=0;TI.sid=null;TI.x=TI.y=0;TI.swipe=0;TI.swn=0;TI.tap=0;gripT=false}
const kd=k=>KB[k].some(c=>KEYS.has(c));
function pads(){const l=navigator.getGamepads?navigator.getGamepads():[];let o={d:0,b:{}};for(const p of l){if(!p||!p.connected)continue;const ax=p.axes[0]||0,ay=p.axes[1]||0,B=i=>p.buttons[i]&&p.buttons[i].pressed;if(Math.hypot(ax,ay)>.4)o.d|=dirA(ax,ay);if(B(14))o.d|=KY.L;if(B(15))o.d|=KY.R;if(B(12))o.d|=KY.U;if(B(13))o.d|=KY.D;o.b.jump|=B(0)||B(3);o.b.dash|=B(2)||B(1);o.b.grab|=B(4)||B(5)||B(6)||B(7);o.b.pause|=B(9);o.b.retry|=B(8);if(o.d||o.b.jump||o.b.dash)padOn=1;o.ok=B(0);o.no=B(1)}return o}
function dirA(x,y){const m=Math.hypot(x,y),ax=Math.abs(x)/m,ay=Math.abs(y)/m;let d=0;if(ax>.38)d|=x>0?KY.R:KY.L;if(ay>(y>0?.62:.46))d|=y>0?KY.D:KY.U;return d}
/** The keys of this step. */
function input(){const p=pads();let k=p.d;if(kd('left'))k|=KY.L;if(kd('right'))k|=KY.R;if(kd('up'))k|=KY.U;if(kd('down'))k|=KY.D;
  if(TI.sid!==null&&Math.hypot(TI.x,TI.y)>.26)k|=dirA(TI.x,TI.y);
  if((k&3)===3)k&=~3;if((k&12)===12)k&=~12;
  if(kd('jump')||PADS.jump||PADS.jumpp||p.b.jump||TI.tap>0)k|=KY.J;PADS.jumpp=0;if(TI.tap>0)TI.tap--;
  if(kd('dash')||PADS.dash||PADS.dashp||p.b.dash)k|=KY.K;PADS.dashp=0;
  const gr=kd('grab')||p.b.grab||PADS.grab;PADS.grabp=0;if(SET.grab==='tog'){if((kd('grab')||p.b.grab)&&!gripP)gripT=!gripT;gripP=kd('grab')||p.b.grab;if(gripT)k|=KY.G}else if(gr)k|=KY.G;
  if((SET.grab==='auto')&&!(k&KY.G))k|=autoGrip(k);
  if(TI.swn>0){k=(k&~15&~KY.K)|TI.swipe|(TI.swn<6?KY.K:0);TI.swn--}
  if(p.b.pause&&!padPrev.pause)setTimeout(pause);if(p.b.retry&&!padPrev.retry)retry();padPrev=p.b;return k}
/** The hold that needs no button: pushing towards a wall while falling, or a rope in reach. */
function autoGrip(k){const s=S;if(s[Q.DTM]>0)return 0;if(s[Q.ROPE]===1)return KY.G;if(s[Q.ROPE]<=1&&!s[Q.GR]&&s[Q.VY]>-40)for(const e of R.e)if(e.k==='r'&&PHY.over(e,s[0]+2,s[1],4,9))return KY.G;
  const d=(k&KY.R?1:0)-(k&KY.L?1:0);if(s[Q.CLB])return d===-s[Q.FACE]?0:KY.G;if(!d||s[Q.GR]&&!(k&KY.U)||s[Q.VY]<20&&!s[Q.GR])return 0;return PHY.solid(R,s,s[0]+d,s[1])?KY.G:0}
cv.addEventListener('pointerdown',e=>{e.preventDefault();pDown(e)});cv.addEventListener('pointermove',pMove);for(const q of['pointerup','pointercancel'])cv.addEventListener(q,pUp);cv.addEventListener('contextmenu',e=>e.preventDefault());
addEventListener('keydown',e=>{if(BIND){e.preventDefault();bindKey(e.code);return}if(['ArrowUp','ArrowDown','ArrowLeft','ArrowRight','Space','Tab'].includes(e.code))e.preventDefault();if(e.repeat)return;A.wake();padOn=0;if(SCREEN||!PLAY){uiKey(e.code);return}if(TALK){if(KB.pause.includes(e.code)&&e.code==='Escape')talkEnd(true);else talkTap();return}
  if(DEMO&&!KB.pause.includes(e.code)){demoEnd();return}if(!$('aid').hidden&&e.code==='KeyH'){showWay();return}if(!$('aid').hidden&&e.code==='KeyN'&&FALLS>5){skipRoom();return}if(KB.pause.includes(e.code)){pause();return}if(KB.retry.includes(e.code)){retry();return}KEYS.add(e.code);if(TOUCH&&!matchMedia('(pointer:coarse)').matches){TOUCH=false;resize()}});
addEventListener('keyup',e=>KEYS.delete(e.code));addEventListener('blur',clearInput);
const buzz=n=>{if(SET.buzz&&TOUCH&&navigator.vibrate)try{navigator.vibrate(n)}catch(e){}};
/* ---------- the buttons: carved wood with a woven rim */
const PADIMG={};
function padImg(k,on){const id=k+(on?1:0);if(PADIMG[id])return PADIMG[id];const n=k==='stick'?58:k==='knob'?26:34,p=new Pix(n,n),W=['#2c1628','#6a3a34','#a8683e','#d89a58','#ffe0a0'].map(hex),K=['#c8452e','#f2c25a','#2f8f86','#f0e0b8'].map(hex),c=n/2;
  p.disc(c,c,c-.2,W[0]);if(k==='stick'){p.disc(c,c,c-1.5,(x,y,u,v)=>{const a=Math.atan2(v,u),q=Math.floor((a+Math.PI)/6.283*28);return[K[0],K[0],K[1],K[2]][q&3]});p.disc(c,c,c-5,W[0]);p.disc(c,c,c-6.5,(x,y)=>((x>>1)+(y>>1))&1?hex('#2a1a3c'):hex('#231434'));for(let i=0;i<4;i++){const a=i*Math.PI/2;for(let j=0;j<5;j++)for(let q=-j;q<=j;q++){const r=c-9-j;p.set(c+Math.cos(a)*r-Math.sin(a)*q,c+Math.sin(a)*r+Math.cos(a)*q,W[3])}}}
  else{p.disc(c,c,c-1,(x,y,u,v)=>{const a=Math.atan2(v,u),q=Math.floor((a+Math.PI)/6.283*20);return(q&1?K[k==='jump'?0:k==='dash'?2:k==='grab'?1:1]:K[3])});p.disc(c,c,c-3,W[0]);p.disc(c,c+(on?0:-.6),c-4,(x,y,u,v)=>{const z=vnoise(x*.12,y*.7,3)-.5+(-u-v)*.7;return z>.55?W[3]:z>-.35?W[2]:W[1]});
    const I={jump:['......w......','.....www.....','....wwwww....','...wwwwwww...','..www.w.www..','.ww...w...ww.','......w......','......w......','..w...w...w..','.w..w...w..w.','...w..w..w...'],dash:['.............','ww.....ww....','.www....www..','...www...www.','wwwwwwwwwwwww','...www...www.','.www....www..','ww.....ww....'],grab:['...w.w.w.....','..wwwwwww.w..','..wwwwwww.ww.','..wwwwwwwwww.','.wwwwwwwwwww.','.wwwwwwwwww..','.wwwwwwwww...','..wwwwwww....','...wwwww.....']}[k];if(I){const ox=Math.round(c-6.5),oy=Math.round(c-I.length/2)+(on?1:0);p.art(I,{w:W[0]},ox,oy+1);p.art(I,{w:hex(on?'#ffffff':'#fff0c8')},ox,oy)}}
  return PADIMG[id]=p.out()}
function drawPads(){if(!EDIT&&!touchShown())return;gm.imageSmoothingEnabled=false;const al=portrait()?1:SET.padAlpha/100;const put=(im,x,y,r)=>gm.drawImage(im,Math.round((x-r)*DPR),Math.round((y-r)*DPR),Math.round(r*2*DPR),Math.round(r*2*DPR));const s=padPos('stick'),dm=DEMO?DEMO.last:0,a=!DEMO&&TI.sid!==null,hx=S?(S[0]-CAMX)*SC/DPR:-1e3,hy=S?(S[1]-CAMY)*SC/DPR:-1e3,near=(q,r)=>!portrait()&&!EDIT&&Math.hypot(hx-q.x,hy-q.y)<r+34?.3:1,sa=al*(a||portrait()||EDIT||SET.stick!=='float'?1:.55)*near(a?{x:TI.ox,y:TI.oy}:s,s.r);gm.globalAlpha=sa;const bx=a?TI.ox:s.x,by=a?TI.oy:s.y;put(padImg('stick'),bx,by,s.r);const m=Math.max(1,Math.hypot(TI.x,TI.y));gm.globalAlpha=Math.min(1,sa+(a?.2:0));put(padImg('knob'),bx+(a?TI.x/m*s.r*.55:((dm&KY.R?1:0)-(dm&KY.L?1:0))*s.r*.5),by+(a?TI.y/m*s.r*.55:((dm&KY.D?1:0)-(dm&KY.U?1:0))*s.r*.5),s.r*.46);
  for(const k of PADK){if(k==='grab'&&SET.grab==='auto'&&SET.hideGrab&&!EDIT)continue;const p=padPos(k),on=DEMO?dm&{jump:KY.J,dash:KY.K,grab:KY.G}[k]:PADS[k]||k==='grab'&&gripT;gm.globalAlpha=(on?1:al)*near(p,p.r);put(padImg(k,on),p.x,p.y,p.r*(on?.94:1));if(k==='dash'&&S&&S[Q.DASH]<1){gm.globalAlpha=.45;gm.fillStyle='#120a24';gm.beginPath();gm.arc(p.x*DPR,p.y*DPR,p.r*DPR*.98,0,7);gm.fill()}}
  if(EDIT){gm.globalAlpha=1;const p=padPos(EDIT.k);gm.strokeStyle='#fff0c8';gm.lineWidth=3*DPR;gm.setLineDash([6*DPR,5*DPR]);gm.strokeRect((p.x-p.r-5)*DPR,(p.y-p.r-5)*DPR,(p.r*2+10)*DPR,(p.r*2+10)*DPR);gm.setLineDash([])}gm.globalAlpha=1}
/* ---------- moving the buttons */
let EDIT=null,BIND=null;
function editSet(k,v){const m=portrait()?'port':'land';SET.pads=SET.pads||{};SET.pads[m]=SET.pads[m]||JSON.parse(JSON.stringify(PADDEF[m]));SET.pads[m][k]=v}
const editGet=k=>{const m=portrait()?'port':'land';return((SET.pads&&SET.pads[m]&&SET.pads[m][k])||PADDEF[m][k]).slice()};
function editDown(e){let b=hitPad(e.clientX,e.clientY);const s=padPos('stick');if(!b&&Math.hypot(e.clientX-s.x,e.clientY-s.y)<s.r+10)b='stick';if(!b)return;EDIT.k=b;EDIT.id=e.pointerId;const p=padPos(b);EDIT.dx=p.x-e.clientX;EDIT.dy=p.y-e.clientY;editDraw()}
function editMove(e){if(EDIT.id!==e.pointerId)return;const f=field(),v=editGet(EDIT.k);v[0]=Math.max(0,Math.min(1,(e.clientX+EDIT.dx-f.x)/f.w));v[1]=Math.max(0,Math.min(1,(e.clientY+EDIT.dy-f.y)/f.h));editSet(EDIT.k,v);editDraw()}
function editUp(e){if(EDIT.id===e.pointerId){EDIT.id=null;saveSet()}}
const editDraw=()=>{draw();present()};
